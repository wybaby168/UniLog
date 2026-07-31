# UniLog 快速接入导航

本页只负责帮你选对接入路线。选定后进入对应的独立指南，页面中不会再混入其他
Spring Boot 版本或日志后端的配置。

## 1. 用两个问题选路线

1. 项目使用 Spring Boot 2、3 还是 4？
2. 当前日志后端是默认 Logback，还是已经统一为 Log4j2？

| 运行基线 | 日志后端 | 独立接入指南 | 完整示例 |
|---|---|---|---|
| Java 8 + Spring Boot 2.7 | Logback | [Boot 2 + Logback](04a-spring-boot-2-logback.md) | `examples/java8-logback-demo` |
| Java 8 + Spring Boot 2.7 | Log4j2 | [Boot 2 + Log4j2](04b-spring-boot-2-log4j2.md) | `examples/java8-log4j2-demo` |
| Java 17+ + Spring Boot 3.5 | Logback | [Boot 3 + Logback](04c-spring-boot-3-logback.md) | `examples/java17-logback-demo` |
| Java 17+ + Spring Boot 3.5 | Log4j2 | [Boot 3 + Log4j2](04d-spring-boot-3-log4j2.md) | `examples/java17-log4j2-demo` |
| Java 17+ + Spring Boot 4.1 | Logback | [Boot 4 + Logback](04e-spring-boot-4-logback.md) | `examples/java17-boot4-logback-demo` |
| Java 17+ + Spring Boot 4.1 | Log4j2 | [Boot 4 + Log4j2](04f-spring-boot-4-log4j2.md) | `examples/java17-boot4-log4j2-demo` |

如果不确定后端，运行：

```bash
./mvnw -q dependency:tree \
  -Dincludes=ch.qos.logback:*,org.apache.logging.log4j:*,org.slf4j:*
```

只允许存在一套 SLF4J 实现。UniLog 启动时检测到 Logback 与 Log4j2 同时存在，或两者
都不存在，会直接阻止应用启动。

## 2. 每条路线会完成什么

每个独立指南都按实际文件位置给出以下步骤：

1. 在 `pom.xml` 或 `build.gradle` 导入 BOM 和唯一 Starter；
2. 在 `src/main/resources/application.yml` 配置服务名和输出模式；
3. 可选：在与 `pom.xml` 同级的根目录创建 `lombok.config`；
4. 建立业务自己的事件、字段和错误码目录；
5. 接入稳定用户 ID 与具体业务审计；
6. 执行依赖树、启动和 JSON 输出检查。

公共业务代码和常量目录的完整模板见
[业务日志目录、Lombok 与审计接入](04g-business-catalog-and-lombok.md)。

## 3. 版本和坐标规则

当前功能版本为 `2.2.0`，统一使用：

```text
groupId: dev.flyfish
BOM:     unilog-bom
version: 2.2.0
```

业务项目只在 BOM 写一次版本；Starter 不单独填写版本。不要混用不同版本的 BOM、
`unilog-core`、自动配置模块或 Starter。

## 4. 自动能力边界

- Spring MVC Servlet 请求会自动生成 access 事件；access 只记录 method、path、status、
  duration、request/trace/user/client 等元数据，不抓请求体或响应体。
- 注册一个 `UniLogIdentityProvider` Bean 后，稳定用户 ID 会传播到 application、access
  和关联的 audit 事件。
- 只有具体 `AuditEvent` 显式调用 `requestFields` / `responseFields`，才会保留经过审批
  和脱敏的业务请求、响应字段。
- WebFlux、Spring Cloud Gateway、自定义 Netty、消息消费和批处理可以使用核心业务与
  审计 API，但不会自动生成 Servlet access 事件。

生产完整配置、留存与安全要求分别见[配置参考](13-configuration-reference.md)、
[运维与留存](05-operations-and-retention.md)和
[审计追溯接入](17-audit-traceability-integration.md)。
