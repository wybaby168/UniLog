# 代码架构与工程约定

## 1. 架构目标

UniLog 采用“稳定核心 + 可替换端口 + 技术适配器”的分层方式。核心模块必须保持 Java 8 字节码并且不依赖 Spring、Servlet、Logback 或 Log4j2；Spring Boot、Servlet 和具体日志后端只存在于独立适配模块中。这样可以让同一套业务日志 API 同时服务 Java 8 / Spring Boot 2.7 与 Java 17+ / Spring Boot 3、4。

## 2. 包边界

| 包 | 职责 | 业务项目是否建议直接依赖 |
|---|---|---|
| `dev.flyfish.unilog.api` | 稳定业务 API、事件值对象、发布端口 | 是 |
| `dev.flyfish.unilog.config` | 与框架无关的配置模型 | 仅扩展时 |
| `dev.flyfish.unilog.context` | MDC 生命周期和异步上下文传播 | 仅异步扩展时 |
| `dev.flyfish.unilog.security` | 脱敏、关联标识和 MDC 输出策略 | 仅扩展时 |
| `dev.flyfish.unilog.http` | 传输无关的客户端地址与失败处理策略 | 仅扩展时 |
| `dev.flyfish.unilog.bootstrap` | Spring 初始化前的日志系统解析 | 否 |
| `dev.flyfish.unilog.spring.boot2` | Boot 2 / `javax.servlet` 适配 | 否 |
| `dev.flyfish.unilog.spring.boot3` | Boot 3/4 / `jakarta.servlet` 适配 | 否 |
| `dev.flyfish.unilog.logback` | Logback ECS 编码适配 | 否 |
| `dev.flyfish.unilog.log4j2` | Log4j2 ECS MDC 适配 | 否 |
| `dev.flyfish.unilog.internal` | 非兼容承诺的内部常量和校验 | 禁止 |

## 3. 采用的设计模式

- **端口与适配器**：`AccessLogPublisher` 是传输层依赖的发布端口，Servlet 过滤器不依赖具体 SLF4J 发布实现。
- **策略模式**：`LogSanitizer`、`RequestIdGenerator`、`ClientAddressResolver`、`AccessLogFailureHandler` 均可通过 Spring Bean 替换。
- **不可变值对象与 Builder**：访问事件、审计事件和结构化字段在写日志前完成一次性校验。
- **模板与组合**：Logback、Log4j2 共享字段语义和滚动约束，但分别使用各自原生配置，不用反射伪造统一后端。
- **显式失败策略**：业务日志按调用方语义失败；访问日志在请求完成边界 fail-open；审计日志同步写入且不进入普通异步队列。

## 4. Java 代码规则

1. 所有 Java 包必须以 `dev.flyfish.unilog` 开头，示例代码同样遵守。
2. Java 语句中禁止内联完全限定类名，必须通过显式 `import` 引入；禁止通配符导入。
3. 生产代码禁止 `System.out`、`System.err` 和 `printStackTrace()`。
4. `unilog-core` 禁止导入 Spring、Servlet、Logback、Log4j2。
5. Boot 2 只能使用 `javax.servlet`；Boot 3/4 只能使用 `jakarta.servlet`。
6. 新增字段先登记 `schema/field-registry.csv`，再修改 Schema、样例、编码器和文档。
7. 每个生产包必须有 `package-info.java`；每个顶层类型必须说明职责、线程语义、安全边界或兼容约束。
8. 公共 API 变更需要说明二进制兼容性、字段兼容性以及 Java 8/17 双线影响。

上述规则由 `tools/check-architecture.py` 和 `tools/validate-file-documentation.py` 在离线门禁及 CI 中执行。

## 5. Spring Boot 双线维护规则

Boot 2 与 Boot 3/4 的业务行为必须镜像；允许差异仅包括：

- `javax.servlet` 与 `jakarta.servlet`；
- Boot 2 的 `@Configuration` / `@AutoConfigureAfter` 与 Boot 3/4 的 `@AutoConfiguration`；
- Spring Boot 2 的 `spring.factories` 与现代 `AutoConfiguration.imports` 元数据。

修改任一 Servlet 过滤器或自动配置时，必须同步修改另一条线并运行架构镜像检查。

## 6. 完全限定类名规则的边界

“禁止完全限定类名”针对 Java 源码语句。Logback XML 的 `class="..."` 和 Log4j2 的 `mdcSerializer="..."` 是日志框架的插件实例化协议，没有 Java `import` 机制，必须保留类全名。服务提供者文件和 Spring 自动配置元数据同样按各自协议保存类全名，不属于 Java 源码违规。
