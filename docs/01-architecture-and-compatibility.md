# 架构与兼容性

## 1. 分层

```text
业务代码
  └─ SLF4J + StructuredLogger/AuditLogger
        └─ unified-logging-core（Java 8 字节码）
              ├─ Boot 2 自动配置（Java 8、javax.servlet）
              └─ Boot 3/4 自动配置（Java 17、jakarta.servlet）
                    ├─ Logback + ECS Encoder
                    └─ Log4j2 + ECS Layout
                          └─ stdout / rolling file
                                └─ Filebeat / Fluent Bit
                                      └─ Elasticsearch / OpenSearch / SIEM / 对象归档
```

## 2. 为什么核心编译为 Java 8

共享核心只使用 Java 8 语言与 JDK API，并仅调用 SLF4J 1.7 的基础方法。SLF4J 2.x 保留这些基础签名，因此同一个核心 JAR 可运行在 Boot 2 的 SLF4J 1.7 和 Boot 3/4 的 SLF4J 2.x 上。禁止在共享核心中引入 SLF4J 2 Fluent API、记录类、虚拟线程 API 或 `jakarta.*`。

## 3. 兼容矩阵

| 项目 | Legacy 线 | Modern 线 |
|---|---|---|
| Java 编译目标 | 8 / class 52 | 17 / class 61 |
| Spring Boot | 2.7.18 | 3.5.16、4.1.0 |
| Servlet | `javax.servlet` | `jakarta.servlet` |
| SLF4J | 1.7.x | 2.x |
| Logback | Boot BOM 管理 | Boot BOM 管理 |
| Log4j2 | Boot BOM 管理 | Boot BOM 管理 |
| ECS 适配 | Elastic ECS Logging Java 1.8.0 | 同左 |
| 格式与字段 | 完全一致 | 完全一致 |

## 4. 后端选择规则

- 项目必须只有一个后端。
- `company.logging.backend=auto` 时，框架检查 `logback-classic` 与 `log4j-core`。
- 同时存在或都不存在时启动失败，防止绑定顺序造成环境漂移。
- 显式指定 `logback`/`log4j2` 时仍会校验对应核心类是否真实存在。
- 业务模块不得直接依赖 `logback-classic`、`log4j-core` 或调用其 API；后端依赖只允许出现在应用装配层。

## 5. Boot 4 策略

Modern 自动配置以 Boot 3.5 API 编译，只使用 Boot 3/4 均保留的公共 SPI：`EnvironmentPostProcessor`、条件自动配置、配置属性、Servlet Filter 注册。包中提供 Boot 4.1 示例作为兼容哨兵。后续 Boot 4 升级必须先运行该示例和完整日志验收，再升级公司 BOM。

## 6. Java 8 线治理

Java 8 线的目的不是鼓励新项目继续使用 Java 8，而是让存量系统立即获得一致格式、脱敏、追踪关联和留存治理。公司应维护：

- 明确的系统清单、责任人和迁移期限；
- 限定的 Boot 2.7 补丁/商业支持来源；
- 独立漏洞扫描和例外审批；
- 禁止新增 Java 8 项目；
- 逐步迁移到 Java 17+ 与 Modern starter。
