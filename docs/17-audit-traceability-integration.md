# 审计追溯与不可变存储接入

本文给出 UniLog 审计能力的生产接入合同。目标是让每个关键操作都能回答：
何时发生、由谁从哪里发起、执行了什么、影响了什么、结果如何，以及证据是否已进入
独立的不可变存储。

## 1. 能力与责任边界

| 能力 | UniLog 提供 | 接入系统负责 |
|---|---|---|
| 强制审计字段 | 构建时校验事件 ID、时间、actor、action、description、success/failure | 在所有关键操作终态调用审计 API |
| 请求关联 | 自动生成/校验 `request.id`，复用 Trace，通过 `UniLogIdentityProvider` 输出用户、IP、session 引用 | 在认证完成后解析稳定用户 ID 与现有 session |
| 业务审计快照 | 只在具体 `AuditEvent` 显式选择请求/响应字段；access 不抓正文 | 对快照逐字段分级、审批和最小化，不传原始报文 |
| 隐私保护 | session 立即单向 SHA-256；字段限长、单行化、敏感键掩码 | 不把手机号、证件号、登录凭据或原始正文写入描述和快照 |
| 防篡改出口 | `AppendOnlyAuditSink`、不可变 `AuditRecord`、失败向调用方传播 | 对接 WORM、对象锁或账本；配置只追加凭据、180 天以上留存与访问审计 |

本地同步 audit 文件是第二份可用性证据，不等于防篡改。只有
`AppendOnlyAuditSink` 已连接到独立控制的不可变系统，并完成权限、留存和恢复验证后，
才能把链路认定为满足不可变审计要求。

## 2. 必须覆盖的事件

至少建立下列审计事件目录，并把成功与失败都映射到稳定的 `event.action`：

- 登录失败、账号锁定、MFA 失败和异常认证；
- 普通用户和管理员的权限授予、回收、角色或策略变更；
- 关键配置、密钥引用和安全策略变更；
- 重要数据的创建、修改、删除、导入、导出和批量操作；
- 敏感数据查询、越权尝试、风控拦截和异常操作；
- 审计日志本身的查询、导出、授权和生命周期策略变更。

`event.action` 不得包含用户 ID、资源 ID 或自然语言。动态内容进入受控字段。

## 3. 强制字段合同

`AuditEvent.build()` 会拒绝缺少以下内容的事件：

- 自动生成或调用方提供的 `event.id`；
- 自动记录或调用方提供的 `event.created`；
- 稳定的 `event.action`；
- `event.outcome=success|failure`；
- `audit.actor.type` 与 `audit.actor.id`；
- 非敏感、单行且限长的 `audit.description`。

目标资源只有在适用时填写，但 `audit.target.type` 与 `audit.target.id` 必须成对出现。
`reason` 和 `changeSummary` 是受控摘要，不是请求正文、完整 before/after 对象或 SQL 参数。

```java
AuditEvent event = AuditEvent.builder(StandardAuditAction.PERMISSION_GRANTED)
    .outcome(LogOutcome.SUCCESS)
    .context(auditContext)
    .target("role", "finance-admin")
    .description("Grant finance-admin role")
    .reason(ticketNo)
    .changeSummary("role absent -> granted")
    .build();

auditLogger.log(event);
```

登录失败时没有已认证用户，可以使用受控的匿名 actor，并依赖可信来源 IP、request ID
和可用的 Trace 继续关联。不要把用户输入的账号、手机号或邮箱直接作为 actor ID：

```java
auditLogger.log(AuditEvent.builder(StandardAuditAction.AUTHENTICATION_FAILED)
    .outcome(LogOutcome.FAILURE)
    .actor(AuditActorType.ANONYMOUS, "unauthenticated")
    .sourceAddress(resolvedClientAddress)
    .description("Authentication rejected")
    .reason("invalid_credentials")
    .build());
```

## 4. 安全请求上下文

认证完成后，用业务系统的稳定、非敏感用户 ID 创建 `AuditContext`。Spring MVC 应用
注册一个 `UniLogIdentityProvider` Bean；UniLog 默认以 `-50` 顺序在 Spring Security
标准 Filter 链之后执行。自定义安全链更晚时，调整
`flyfish.unilog.identity.filter-order`。

```java
@Bean
UniLogIdentityProvider uniLogIdentityProvider(CurrentUserAccessor users) {
    return request -> users.currentUser()
        .map(user -> AuditContext.builder(
                user.isAdministrator() ? AuditActorType.ADMIN : AuditActorType.USER,
                user.getStableUserId()
            )
            .sessionId(user.getSessionId())
            .field(CommonLogField.BUSINESS_TENANT_ID, user.getTenantId())
            .build())
        .orElse(null);
}
```

Provider 返回 `null` 表示匿名请求。它可以读取受信任的 Spring Security
`Authentication` 或公司的用户上下文，但不应读取原始 Body、Authorization 或 Cookie。
UniLog 会使用可信代理策略重新解析并覆盖 `client.address`，防止业务 Provider 伪造来源。
作用域内的应用日志会带上 `request.id`、`user.id`、`client.address`、
`session.reference` 和受控业务身份字段；最终 access 事件读取同一个不可变上下文。
Provider 在同一 Servlet 请求中至多解析一次，async/error 再分派只重开作用域。

不要用手机号、邮箱、姓名、身份证或低熵业务值代替 session ID。SHA-256 引用用于关联，
不是对低熵个人数据的匿名化保证。

具体审计事件需要同一身份时，从请求属性读取：

```java
AuditContext auditContext = (AuditContext) request.getAttribute(
    UniLogHttpAttributes.AUDIT_CONTEXT
);
```

非 Servlet、消息消费和批处理场景仍可手工构建 `AuditContext` 并用 `openScope()` 包裹
处理边界。

## 5. 只为具体业务审计记录请求与响应

access 事件只含 method、path、route、status、duration、request/trace/user/client 等
访问元数据，永远不含请求或响应正文。UniLog 也不安装全局 ContentCaching 包装器。

只有确需留证的具体 `AuditEvent` 才显式选择业务请求和响应快照：

```java
auditLogger.log(AuditEvent.builder(OrderLogCatalog.Event.ORDER_APPROVED)
    .category(AuditCategory.DATABASE)
    .type(AuditType.CHANGE)
    .outcome(LogOutcome.SUCCESS)
    .context(auditContext)
    .target("order", orderId)
    .description("Approve order")
    .requestFields(LogFields.of(
        OrderLogCatalog.Field.ORDER_ID, command.getOrderId(),
        OrderLogCatalog.Field.APPROVAL_LEVEL, command.getApprovalLevel()
    ))
    .responseFields(LogFields.of(
        OrderLogCatalog.Field.ORDER_STATUS, result.getStatus(),
        OrderLogCatalog.Field.APPROVAL_CHANGED, result.isChanged()
    ))
    .build());
```

输出字段分别为：

- `audit.request.business.order.id`
- `audit.request.business.approval.level`
- `audit.response.business.order.status`
- `audit.response.business.approval.changed`

未调用 `requestFields` / `responseFields` 时，这两个命名空间完全不存在。字段只接受
`business.*`、`application.*`、`labels.*` 白名单键和简单标量；敏感键仍会输出
`[REDACTED]`，未知对象不会执行任意序列化。所谓“完整业务快照”是经过审批的业务字段集合，
不是原始 HTTP Body。证件号、手机号、姓名、地址、令牌、Cookie、文件和第三方报文原文仍
禁止进入日志。

## 6. 接入不可变审计存储

业务应用只需提供一个 Spring Bean，Boot 2、3、4 自动装配都会把它连接到
`AuditLogger`：

```java
@Bean
AppendOnlyAuditSink appendOnlyAuditSink(ImmutableAuditStore store) {
    return record -> store.putIfAbsent(
        record.getEventId(),
        record.getOccurredAt(),
        record.asMap()
    );
}
```

`ImmutableAuditStore` 代表企业已有的对象锁、WORM 或账本客户端。适配器必须满足：

1. 以 `AuditRecord.getEventId()` 作为幂等键，重试不能产生多份不同证据；
2. 只接受新增，不提供覆盖和删除路径；
3. 只有收到持久化确认后才返回，超时、拒绝或确认不明必须抛出运行时异常；
4. 使用 TLS、短期凭据和只追加权限，存储管理员与应用管理员职责分离；
5. 留存期不少于 180 天，锁定策略变更、查询和导出本身也必须审计；
6. 定期验证最老可查日期、对象锁状态、恢复能力和抽样完整性。

生产启动/就绪策略可检查 `auditLogger.isAppendOnlySinkConfigured()`，防止漏配 Bean；
该方法只证明适配器已连接，不代表远端存储健康，仍需独立探针和真实写入监控。

`AuditRecord.asMap()` 是不可修改、按插入顺序排列且已经安全处理的字符串字段快照；
其中 `@timestamp` 使用事件原始发生时间。适配器不得重新加入请求正文、令牌或原始 session。

## 7. 失败与事务策略

当配置了 `AppendOnlyAuditSink`，UniLog 会同时尝试本地同步通道和不可变存储。任一发布
失败都会在两次尝试结束后抛给调用方，且不会静默降级。

- 权限、资金、安全策略等强合规操作应 fail-closed：没有不可变存储确认就不确认操作成功；
- 已提交且无法回滚的操作应进入明确的恢复/补偿流程，保留原 `event.id` 幂等重试；
- 适配器应设置有界超时，不能无限阻塞业务线程；
- 不要捕获异常后只打印普通日志并继续，这会形成不可追溯的成功操作。

事件应在业务结果确定的边界记录一次。失败路径也必须记录 `FAILURE`，不要只记录成功操作。

## 8. 上线验收

- 缺少 actor、outcome 或 description 的事件在测试中构建失败；
- 普通用户、管理员、匿名失败请求和系统任务都能定位 actor；
- 同一请求的 application、access、audit 事件可由 request/trace/user/session 引用关联；
- 原始 session、Cookie、Authorization 和个人敏感数据不出现在日志或不可变存储；
- 未显式配置快照的审计事件没有 `audit.request.*` / `audit.response.*` 字段；
- access 事件始终没有请求/响应 Body，显式审计快照能够按敏感键规则掩码；
- 不可变存储不可用时，关键业务按既定 fail-closed 或恢复策略执行；
- 重复提交同一 `event.id` 不产生不一致记录；
- 独立权限、查询/导出审计、180 天以上留存、对象锁和恢复演练均已验证。
