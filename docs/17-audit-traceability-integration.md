# 审计追溯与不可变存储接入

本文给出 UniLog 审计能力的生产接入合同。目标是让每个关键操作都能回答：
何时发生、由谁从哪里发起、执行了什么、影响了什么、结果如何，以及证据是否已进入
独立的不可变存储。

## 1. 能力与责任边界

| 能力 | UniLog 提供 | 接入系统负责 |
|---|---|---|
| 强制审计字段 | 构建时校验事件 ID、时间、actor、action、description、success/failure | 在所有关键操作终态调用审计 API |
| 请求关联 | 自动生成/校验 `request.id`，复用 Trace，上下文 API 输出用户、IP、session 引用 | 在认证完成后绑定稳定用户 ID 与现有 session |
| 隐私保护 | session 立即单向 SHA-256；字段限长、单行化、敏感键掩码 | 不把手机号、证件号、登录凭据、正文写入描述或扩展字段 |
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
AuditEvent event = AuditEvent.builder("permission.granted")
    .category("iam")
    .type("change")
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
auditLogger.log(AuditEvent.builder("authentication.failed")
    .category("authentication")
    .type("denied")
    .outcome(LogOutcome.FAILURE)
    .actor("anonymous", "unauthenticated")
    .sourceAddress(resolvedClientAddress)
    .description("Authentication rejected")
    .reason("invalid_credentials")
    .build());
```

## 4. 安全请求上下文

认证完成后，用业务系统的稳定、非敏感用户 ID 创建 `AuditContext`。来源地址必须来自
UniLog 注入的 `ClientAddressResolver`，不能直接信任公网传入的 `Forwarded` 或
`X-Forwarded-For`。只传入现有高熵 session ID，日志中只保留
`sha256:<64 hex>` 引用。

```java
String sourceAddress = clientAddressResolver.resolve(
    request.getRemoteAddr(),
    request.getHeader("Forwarded"),
    request.getHeader("X-Forwarded-For")
);

AuditContext.Builder contextBuilder = AuditContext.builder("user", stableUserId)
    .sourceAddress(sourceAddress);
HttpSession session = request.getSession(false);
if (session != null) {
    contextBuilder.sessionId(session.getId());
}
AuditContext auditContext = contextBuilder.build();

request.setAttribute(UniLogHttpAttributes.AUDIT_CONTEXT, auditContext);
try (MdcScope ignored = auditContext.openScope()) {
    filterChain.doFilter(request, response);
}
```

Boot 3/4 使用 `jakarta.servlet.http.HttpSession`，Boot 2.7 使用
`javax.servlet.http.HttpSession`。该绑定逻辑应位于认证成功之后，并包裹后续业务调用。
作用域内的应用日志会带上 `request.id`、`user.id`、`client.address` 和
`session.reference`；UniLog access Filter 会从请求属性读取同一个不可变上下文，
使最终 access 事件保留用户与 session 关联字段。作用域必须在同一线程关闭；异步任务还应
使用 `MdcContextSnapshot` 传播。

不要用手机号、邮箱、姓名、身份证或低熵业务值代替 session ID。SHA-256 引用用于关联，
不是对低熵个人数据的匿名化保证。

## 5. 接入不可变审计存储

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

## 6. 失败与事务策略

当配置了 `AppendOnlyAuditSink`，UniLog 会同时尝试本地同步通道和不可变存储。任一发布
失败都会在两次尝试结束后抛给调用方，且不会静默降级。

- 权限、资金、安全策略等强合规操作应 fail-closed：没有不可变存储确认就不确认操作成功；
- 已提交且无法回滚的操作应进入明确的恢复/补偿流程，保留原 `event.id` 幂等重试；
- 适配器应设置有界超时，不能无限阻塞业务线程；
- 不要捕获异常后只打印普通日志并继续，这会形成不可追溯的成功操作。

事件应在业务结果确定的边界记录一次。失败路径也必须记录 `FAILURE`，不要只记录成功操作。

## 7. 上线验收

- 缺少 actor、outcome 或 description 的事件在测试中构建失败；
- 普通用户、管理员、匿名失败请求和系统任务都能定位 actor；
- 同一请求的 application、access、audit 事件可由 request/trace/user/session 引用关联；
- 原始 session、Cookie、Authorization 和个人敏感数据不出现在日志或不可变存储；
- 不可变存储不可用时，关键业务按既定 fail-closed 或恢复策略执行；
- 重复提交同一 `event.id` 不产生不一致记录；
- 独立权限、查询/导出审计、180 天以上留存、对象锁和恢复演练均已验证。
