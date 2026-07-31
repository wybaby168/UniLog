# UniLog 接入指南

本文面向需要把现有 Spring Boot 服务接入 UniLog 的开发与运维人员。按照本文完成后，
应用应具备统一的业务日志、HTTP 访问日志、审计日志、请求关联、敏感字段保护和生产输出格式。

## 1. 接入前准备

### 1.1 确认运行基线

| 运行环境 | 选择的 Starter |
|---|---|
| Java 8 + Spring Boot 2.7 + Logback | `unilog-spring-boot2-starter-logback` |
| Java 8 + Spring Boot 2.7 + Log4j2 | `unilog-spring-boot2-starter-log4j2` |
| Java 17+ + Spring Boot 3/4 + Logback | `unilog-spring-boot3-starter-logback` |
| Java 17+ + Spring Boot 3/4 + Log4j2 | `unilog-spring-boot3-starter-log4j2` |

不要同时引入 Logback 和 Log4j2。UniLog 启动时会检测日志后端，发现双后端或没有后端时
直接失败，避免应用带着不确定的日志配置进入生产。

自动 HTTP access 日志仅适配 Spring MVC Servlet 栈。WebFlux、Spring Cloud Gateway、
消息消费、批处理和定时任务可以使用统一业务与审计 API，但需要在各自处理边界显式记录事件。

### 1.2 从 Maven Central 使用 UniLog

UniLog 2.x 已使用 `dev.flyfish` 正式坐标发布到 Maven Central。平台团队应统一管理
版本策略；业务团队不应自行修改坐标或混用不同版本的 BOM 与 Starter。

Maven 默认可直接解析 Maven Central，无需增加仓库配置。受管网络可以将中央仓库代理到
企业制品库，但应保持 `dev.flyfish` 坐标与原始签名不变。

以下示例统一使用正式版本 `2.1.0`。

## 2. Maven 接入

### 2.1 导入 BOM

在业务项目的 `dependencyManagement` 中导入 UniLog BOM，由平台统一管理所有模块版本：

```xml
<dependencyManagement>
  <dependencies>
    <dependency>
      <groupId>dev.flyfish</groupId>
      <artifactId>unilog-bom</artifactId>
      <version>2.1.0</version>
      <type>pom</type>
      <scope>import</scope>
    </dependency>
  </dependencies>
</dependencyManagement>
```

业务项目只声明一个与运行基线匹配的 Starter，不再填写版本。

### 2.2 Logback 项目

Spring Boot 2.7：

```xml
<dependency>
  <groupId>dev.flyfish</groupId>
  <artifactId>unilog-spring-boot2-starter-logback</artifactId>
</dependency>
```

Spring Boot 3 或 4：

```xml
<dependency>
  <groupId>dev.flyfish</groupId>
  <artifactId>unilog-spring-boot3-starter-logback</artifactId>
</dependency>
```

Logback 是 Spring Boot Web Starter 的默认后端，通常不需要额外排除依赖。

### 2.3 Log4j2 项目

使用 Log4j2 时，必须从**每个**会传递默认日志 Starter 的 Spring Boot Starter 中排除
`spring-boot-starter-logging`。例如：

```xml
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-web</artifactId>
  <exclusions>
    <exclusion>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-logging</artifactId>
    </exclusion>
  </exclusions>
</dependency>

<dependency>
  <groupId>dev.flyfish</groupId>
  <artifactId>unilog-spring-boot3-starter-log4j2</artifactId>
</dependency>
```

Java 8 / Spring Boot 2.7 项目把最后一个 artifactId 改为
`unilog-spring-boot2-starter-log4j2`。

引入多个 Spring Boot Starter 时，应逐个检查依赖树，不能只在 `starter-web` 上排除后就
假设默认 Logback 已完全移除：

```bash
./mvnw -q dependency:tree \
  -Dincludes=ch.qos.logback:*,org.apache.logging.log4j:*,org.slf4j:*
```

## 3. Gradle 接入

Spring Boot 3/4 + Logback：

```groovy
dependencies {
    implementation platform("dev.flyfish:unilog-bom:2.1.0")
    implementation "dev.flyfish:unilog-spring-boot3-starter-logback"
}
```

Spring Boot 3/4 + Log4j2：

```groovy
configurations.configureEach {
    exclude group: "org.springframework.boot", module: "spring-boot-starter-logging"
}

dependencies {
    implementation platform("dev.flyfish:unilog-bom:2.1.0")
    implementation "dev.flyfish:unilog-spring-boot3-starter-log4j2"
}
```

Java 8 / Spring Boot 2.7 项目使用对应的 `spring-boot2` Starter。仓库的
`samples/maven` 和 `samples/gradle` 提供了四种组合的最小依赖片段。

## 4. 最小配置

应用至少要提供稳定的服务名和明确的生产输出模式：

```yaml
spring:
  application:
    name: order-service

flyfish:
  unilog:
    mode: console
    backend: auto
    environment: prod
    service-version: ${APP_VERSION:unknown}
    node-name: ${HOSTNAME:unknown-node}
    retention-days: 186
```

### 4.1 按部署环境选择模式

| 模式 | 输出 | 推荐场景 |
|---|---|---|
| `local` | 可读文本 stdout | 本地开发和单元测试 |
| `console` | 单行 ECS JSON stdout | Kubernetes、Docker、云原生生产环境 |
| `file` | 三类滚动 ECS JSON 文件 | 虚机、物理机、纯内网部署 |
| `both` | JSON stdout + JSON 文件 | 迁移观察期，长期使用会产生双份成本 |
| `auto` | 开发 profile 为 `local`，其余为 `console` | 默认行为；生产仍建议显式配置 |

`auto` 在 `local`、`dev`、`development`、`test` profile 下选择文本输出，其他 profile
选择 JSON stdout。生产显式设置 `console` 或 `file` 可以避免 profile 命名差异导致歧义。

| 配置 | 默认值 | 说明 |
|---|---:|---|
| `flyfish.unilog.mode` | `AUTO` | `LOCAL/CONSOLE/FILE/BOTH/AUTO` |
| `flyfish.unilog.backend` | `AUTO` | 检测并强制单后端 |
| `flyfish.unilog.environment` | 首个 profile | `service.environment` |
| `flyfish.unilog.service-version` | `unknown` | 发布版本 |
| `flyfish.unilog.node-name` | 主机名 | 实例标识及默认目录组成部分 |
| `flyfish.unilog.root-level` | `INFO` | 根级别 |
| `flyfish.unilog.retention-days` | `186` | 本地历史窗口；容量上限可能更早删除 |
| `flyfish.unilog.force-config` | `false` | 是否覆盖业务显式 `logging.config` |
| `flyfish.unilog.file.base-dir` | `./logs/<service>/<node>` | 文件模式根目录 |
| `flyfish.unilog.async.application-queue-size` | `8192` | 应用队列 |
| `flyfish.unilog.async.access-queue-size` | `16384` | 访问队列 |
| `flyfish.unilog.access.enabled` | `true` | 自动 HTTP 访问日志 |
| `flyfish.unilog.access.request-id-header` | `X-Request-ID` | 请求关联头 |
| `flyfish.unilog.access.trust-forwarded-headers` | `false` | 仅可信反向代理后开启 |
| `flyfish.unilog.access.include-user-agent` | `false` | User-Agent 可能含隐私，默认关闭 |
| `flyfish.unilog.security.max-value-length` | `8192` | 单字段上限 |
| `flyfish.unilog.security.max-field-count` | `64` | 单事件扩展字段上限 |

### 4.2 容器生产模板

```yaml
spring:
  application:
    name: order-service

flyfish:
  unilog:
    mode: console
    environment: ${DEPLOY_ENV:prod}
    service-version: ${APP_VERSION:unknown}
    node-name: ${HOSTNAME:unknown-node}
    access:
      enabled: true
      trust-forwarded-headers: false
      include-user-agent: false
```

容器中不要把节点本地磁盘当作 186 天留存介质。应使用 `ops/filebeat` 或
`ops/fluent-bit` 的模板采集 stdout，并在 Elasticsearch/OpenSearch 配置生命周期。

### 4.3 虚机或物理机模板

```yaml
flyfish:
  unilog:
    mode: file
    environment: prod
    file:
      base-dir: /var/log/company/order-service/${HOSTNAME:unknown-node}
      application:
        max-file-size: 100MB
        total-size-cap: 20GB
      access:
        max-file-size: 200MB
        total-size-cap: 40GB
      audit:
        max-file-size: 100MB
        total-size-cap: 20GB
    retention-days: 186
```

目录必须在应用启动前创建并授予最小写权限。systemd 参考位于 `ops/systemd`。UniLog
已经负责活动文件的滚动，禁止再让 logrotate 重命名同一活动文件。

全部配置项、默认值、优先级和完整 YAML 见
[完整配置参考](13-configuration-reference.md)。

## 5. 记录业务事件

### 5.1 注入 Logger

UniLog 提供后端无关的 `StructuredLogger`。业务类通过工厂按类创建 Logger：

```java
import dev.flyfish.unilog.api.LogFields;
import dev.flyfish.unilog.api.LogOutcome;
import dev.flyfish.unilog.api.StructuredLogger;
import dev.flyfish.unilog.api.StructuredLoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class OrderService {
    private final StructuredLogger log;

    public OrderService(StructuredLoggerFactory factory) {
        this.log = factory.getLogger(OrderService.class);
    }
}
```

如果项目已经使用 Lombok，可在应用仓库根目录加入：

```properties
config.stopBubbling = true
lombok.log.custom.declaration = dev.flyfish.unilog.api.StructuredLogger dev.flyfish.unilog.api.UniLogs.getLogger(TYPE)(TOPIC)
```

随后使用 Lombok 官方 `@CustomLog`，无需手写字段：

```java
import lombok.CustomLog;

@CustomLog
@Service
public class OrderService {
    public void create(String orderId) {
        log.info(
            "order.created",
            LogOutcome.SUCCESS,
            LogFields.of("business.order.id", orderId)
        );
    }
}
```

UniLog 的构建会真实编译这一用法。标准 Java 注解处理器不能向既有类注入字段，因此框架
不提供一个无法在 javac、ECJ 和 IDE 间保证一致的独立 `@UniLog` 注解。

### 5.2 成功事件

事件名使用稳定的小写点分格式，不要把订单号、用户 ID 等动态值拼入事件名：

```java
log.info(
    "order.created",
    LogOutcome.SUCCESS,
    LogFields.of(
        "business.order.id", orderId,
        "business.channel", "web"
    )
);
```

正确的事件名是 `order.created`，动态数据放入字段。这样可以稳定聚合、告警和统计，
也能避免事件名成为高基数字段。

### 5.3 失败与异常

异常只在能够决定处理结果的边界记录一次。中间层如果继续抛出异常，不要重复打印堆栈：

```java
try {
    repository.save(order);
} catch (DuplicateKeyException exception) {
    log.error(
        "order.creation.failed",
        "ORDER-1007",
        LogFields.of("business.order.id", orderId),
        exception
    );
    throw exception;
}
```

错误码应稳定、可检索，并由业务域维护命名空间。不要把完整异常消息、请求正文或 SQL
参数复制成扩展字段。

### 5.4 字段约束

- 业务扩展字段使用 `business.*` 命名空间。
- 不要覆盖 `@timestamp`、`service.*`、`event.*`、`trace.*`、`http.*` 等框架字段。
- 不记录 Authorization、Cookie、令牌、密码、身份证、银行卡和原始请求/响应正文。
- 字段值使用字符串、数字、布尔值、枚举、UUID、时间等简单类型。
- 未明确支持的对象不会调用任意 `toString()`，而会记录受控的对象类型占位符。
- 新增公司级公共字段前先更新 `schema/field-registry.csv` 并经过平台评审。

更完整的事件名、日志级别和字段规范见
[日志输出标准](02-log-standard.md)、
[日志级别与粒度](03-level-and-granularity.md)和
[字段字典](10-field-dictionary.md)。

## 6. 记录审计事件

`AuditLogger` 是独立、同步并立即刷新的审计通道。它适用于登录失败、异常操作、权限变更、
重要数据修改、敏感数据访问和资金操作等需要回答“谁在何时从哪里对什么做了什么、结果如何”
的事件。actor、成功/失败结果和受控描述是强制字段；事件 ID 与发生时间默认自动生成。

```java
import dev.flyfish.unilog.api.AuditEvent;
import dev.flyfish.unilog.api.AuditLogger;
import dev.flyfish.unilog.api.LogOutcome;

auditLogger.log(
    AuditEvent.builder("permission.granted")
        .category("iam")
        .type("change")
        .outcome(LogOutcome.SUCCESS)
        .actor("user", operatorId)
        .target("role", "finance-admin")
        .description("Grant finance-admin role")
        .reason(ticketNo)
        .changeSummary("grant role finance-admin")
        .requestFields(LogFields.of(
            "business.role.id", requestedRoleId
        ))
        .responseFields(LogFields.of(
            "business.permission.changed", true
        ))
        .build()
);
```

`requestFields` 和 `responseFields` 只属于这一条具体业务审计事件。未调用时字段为空；
access 不记录正文，框架也不安装全局请求/响应 Body 抓取器。调用方只能选择
`business.*`、`application.*`、`labels.*` 标量，随后仍会经过长度、数量、单行化和
敏感键掩码。身份证、手机号、Authorization、Cookie、令牌和原始报文不得作为快照字段。

互联网应用注册一个 `UniLogIdentityProvider` Bean 后，UniLog 会在认证链之后解析稳定
用户 ID，把 `user.id`、可信来源 IP、单向 session 引用和受控业务身份字段放入当前
application 日志，并让最终 access 事件读取同一不可变上下文：

```java
@Bean
UniLogIdentityProvider uniLogIdentityProvider(CurrentUserAccessor users) {
    return request -> users.currentUser()
        .map(user -> AuditContext.builder(
                user.isAdministrator() ? "admin" : "user",
                user.getStableUserId()
            )
            .sessionId(user.getSessionId())
            .field("business.tenant.id", user.getTenantId())
            .build())
        .orElse(null);
}
```

Provider 不应读取密码、令牌或原始 Body。可信来源 IP 由 UniLog HTTP 适配器覆盖，不能由
业务代码伪造。具体审计事件可从
`UniLogHttpAttributes.AUDIT_CONTEXT` 请求属性取得上下文并调用 `.context(auditContext)`，
从而复用同一用户、IP、session 与业务身份字段。

本地同步写入只能提高进程侧可靠性，不等于不可抵赖。提供一个
`AppendOnlyAuditSink` Spring Bean 后，UniLog 会自动把安全处理后的 `AuditRecord`
同步交给 WORM、对象锁或账本适配器，失败会抛给调用方。完整代码、失败策略和验收要求见
[审计追溯与不可变存储接入](17-audit-traceability-integration.md)。

## 7. HTTP 访问日志

Spring MVC 应用引入 Starter 后会自动注册访问日志 Filter，默认记录：

- 请求方法、路径、协议和状态码；
- 处理耗时；
- `request.id`、`trace.id`、`span.id`；
- 经安全策略处理的客户端地址；
- 失败结果和异常边界。

默认排除健康检查、Prometheus 和 favicon：

```yaml
flyfish:
  unilog:
    access:
      enabled: true
      request-id-header: X-Request-ID
      response-request-id-header: true
      excluded-paths:
        - /actuator/health
        - /actuator/health/**
        - /actuator/prometheus
        - /favicon.ico
```

只有当应用部署在可信反向代理之后，且代理会清除客户端伪造的转发头时，才可以启用：

```yaml
flyfish:
  unilog:
    access:
      trust-forwarded-headers: true
```

User-Agent 可能包含设备和隐私信息，默认不记录。UniLog 也不会记录请求体、响应体、
完整查询串、Cookie 或认证凭据。业务审计所需的请求/响应快照必须由具体
`AuditEvent.requestFields` / `responseFields` 显式选择，不能从 access 反推正文。

## 8. 请求与 Trace 关联

访问 Filter 会读取或生成 `X-Request-ID`，把它放入 MDC，并默认回写到响应头。
UniLog 同时桥接常见的 `traceId`、`spanId` 与 ECS 字段 `trace.id`、`span.id`。

接入后应验证同一次请求的 access 日志与业务日志拥有相同的 `request.id` 和 `trace.id`。
如果未接入 Micrometer Tracing 或其他 Trace 方案，`trace.id` 可以为空，但
`request.id` 仍可用于单服务内关联。

不要直接信任来自公网的任意 Trace 或 Request ID。边界网关应限制长度和字符集，并在需要时
重新生成。

## 9. 异步与线程池上下文

MDC 不会自动跨普通线程池传播。提交任务前捕获快照：

```java
MdcContextSnapshot snapshot = MdcContextSnapshot.capture();
executor.execute(snapshot.wrap(() -> service.run()));
```

Spring `ThreadPoolTaskExecutor` 推荐配置 `TaskDecorator`：

```java
executor.setTaskDecorator(
    runnable -> MdcContextSnapshot.capture().wrap(runnable)
);
```

消息消费端应从可信消息头提取 Trace/Request ID，在单条消息的处理作用域内写入 MDC，
并在 `finally` 中清除。不得让线程池复用上一条消息的上下文。

## 10. 与现有日志代码共存

UniLog 不禁止第三方库继续通过 SLF4J 输出日志。迁移期可以保留少量原有
`org.slf4j.Logger` 调用，但新增业务事件应使用 `StructuredLogger`，否则无法保证
事件名、结果、错误码和扩展字段合同。

默认情况下，如果业务项目显式设置了 `logging.config`，UniLog 不会覆盖它，便于渐进迁移。
这也意味着统一 JSON、三通道和滚动策略可能没有生效。完成兼容验证后可删除业务自定义配置，
或由平台强制启用：

```yaml
flyfish:
  unilog:
    force-config: true
```

业务确需扩展日志配置时，应复制对应的 UniLog 模板，保留三通道、ECS 字段、异步与滚动合同，
并走平台评审。

## 11. 接入验证

### 11.1 依赖检查

- 依赖树中只有一个日志后端；
- 只引入一个 UniLog Starter；
- BOM 与 Starter 来自同一发布版本；
- Java 8 项目没有误用 Boot 3 模块；
- Java 17+ 项目没有误用 Boot 2 模块。

仓库提供自动检查：

```bash
bash scripts/check-dependency-tree.sh
```

### 11.2 本地启动检查

使用 `local` 模式启动，确认应用无双后端错误且日志可读：

```bash
./mvnw spring-boot:run \
  -Dspring-boot.run.arguments=--flyfish.unilog.mode=local
```

再使用生产格式启动，调用一个成功接口和一个失败接口：

```bash
./mvnw spring-boot:run \
  -Dspring-boot.run.arguments=--flyfish.unilog.mode=console
```

确认每条 JSON 独占一行，至少包含服务、事件、级别与关联字段，且异常堆栈仍位于单个 JSON
事件中。

### 11.3 仓库示例

`examples` 提供六套完整服务，覆盖 Java 8/17、Spring Boot 2/3/4 和 Logback/Log4j2：

```bash
bash scripts/smoke-examples.sh
```

也可以启动单个示例后执行：

```bash
curl -X POST http://localhost:8083/demo/orders/O-1001
curl -X POST http://localhost:8083/demo/orders/O-1001/fail
curl -X POST http://localhost:8083/demo/permissions/U-1001
curl http://localhost:8083/demo/async/O-1002
```

### 11.4 上线验收

上线前至少完成以下检查：

- 成功、失败、异常、访问和审计事件均可检索；
- 同一请求的 access 与 application 事件能够通过 ID 关联；
- 生产样例中没有令牌、密码、Cookie、个人敏感信息或请求正文；
- 文件模式的权限、滚动、压缩、磁盘上限和采集位置正确；
- 集中平台完成字段类型映射、解析失败隔离和 186 天生命周期；
- 审计索引与普通日志分权；
- 异步队列饱和、磁盘不足、采集停滞都有监控和处理预案。

完整清单见[生产验收清单](12-acceptance-checklist.md)。

## 12. 回滚方案

接入前保留原日志依赖和配置的可恢复版本。出现兼容问题时：

1. 回滚业务版本或移除 UniLog Starter；
2. 恢复原日志后端依赖与 `logging.config`；
3. 保留已产生的日志文件，不直接删除故障证据；
4. 根据启动错误、依赖树和有效配置定位原因；
5. 修复后重新执行依赖、格式、安全、滚动与采集验收。

常见双后端、JSON 未生效、滚动异常、Trace 缺失和延迟问题见
[故障排查](09-troubleshooting.md)。
