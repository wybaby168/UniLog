# UniLog 交付验证报告

验证日期：2026-07-29

交付版本：1.0.0

交付类型：GitHub 开源源码仓库

## 1. 验证结论

UniLog 已完成源码结构、策略、Schema、敏感日志、字节码目标、Maven 全量构建、真实
JDK 8 构建和六套示例端到端验证。16 个 Maven 模块全部构建成功，23 项单元/上下文测试
全部通过。

发布前发现并修复了两个会阻断公开 CI 的原始问题：

1. `unified-logging-core` 的 MDC 测试使用了不支持 MDC 的 `slf4j-simple` 测试后端，
   已改为仅在测试作用域使用 Logback；
2. Spring Boot 2/3 自动配置模块使用 `HandlerMapping`，但缺少 `spring-webmvc`
   编译依赖，已在两个兼容模块中补齐可选依赖。
3. JSON 模式仍会输出 Spring Boot Banner，且两个后端的异常堆栈数组跨越多行，
   已在生产模式关闭 Banner 并把堆栈编码为单行 JSON 字符串。

## 2. 已执行的验证

### 2.1 离线结构与策略检查

执行：

```bash
PYTHONPATH=/private/tmp/unilog-python-deps \
  bash scripts/verify-distribution.sh
```

结果：

- **71 项通过，0 项失败**；
- POM、XML、JSON 和 YAML 全部可解析；
- 3 条 NDJSON 样例全部通过 JSON Schema；
- 示例敏感日志规则扫描为 0 个问题；
- 8 套 Logback/Log4j2 配置通过关键语义检查；
- Elasticsearch ILM 与 OpenSearch ISM 均包含 186 天删除策略；
- Legacy 自动配置只使用 `javax.servlet`；
- Modern 自动配置只使用 `jakarta.servlet`；
- Boot 2 目标 class major 为 52（Java 8）；
- Boot 3/4 目标 class major 为 61（Java 17）。

验证器已排除 `.git`、`target` 和 `__pycache__` 等生成目录，因此在干净源码树和本地构建后
都能得到一致结果。

### 2.2 Maven 全量构建

执行：

```bash
./mvnw -B -ntp clean verify
```

结果：**BUILD SUCCESS**。

| 范围 | 结果 |
|---|---|
| Maven Reactor | 16/16 模块成功 |
| 测试 | 23 项通过，0 失败，0 错误，0 跳过 |
| Core | 编译、MDC/脱敏/字段/审计/Request ID/结构化日志测试通过 |
| Boot 2 AutoConfigure | Java 8 目标编译与上下文测试通过 |
| Boot 3/4 AutoConfigure | Java 17 目标编译与上下文测试通过 |
| 4 个 Starter | Logback/Log4j2 配置测试通过 |
| 6 个示例 | Boot 2.7、3.5、4.1 应用上下文测试通过 |

最终 Maven 全量构建运行在 JDK 21，使用真实 Spring Boot、Logback、Log4j2、SLF4J 和
Elastic ECS Logging 依赖。Java 8 与 Java 17 模块分别按 `target 8` 和 `target 17`
交叉编译。

### 2.3 真实 JDK 8 构建

执行：

```bash
JAVA_HOME=/path/to/jdk8 bash scripts/build-legacy-java8.sh
```

结果：**BUILD SUCCESS**。Core、Boot 2 自动配置、两个 Boot 2 Starter 与两个 Java 8
示例共 7 个 Reactor 模块全部使用 Java `1.8.0_441` 完成编译和测试。

### 2.4 六示例端到端冒烟

执行：

```bash
JAVA8_HOME=/path/to/jdk8 \
JAVA17_HOME=/path/to/jdk21 \
bash scripts/smoke-examples.sh
```

结果：

| 示例 | 运行时 | 后端 | NDJSON 事件 | 结果 |
|---|---|---|---:|---|
| `java8-logback-demo` | JDK 8 | Logback | 25 | 通过 |
| `java8-log4j2-demo` | JDK 8 | Log4j2 | 25 | 通过 |
| `java17-logback-demo` | JDK 21 | Logback | 27 | 通过 |
| `java17-log4j2-demo` | JDK 21 | Log4j2 | 27 | 通过 |
| `java17-boot4-logback-demo` | JDK 21 | Logback | 26 | 通过 |
| `java17-boot4-log4j2-demo` | JDK 21 | Log4j2 | 26 | 通过 |

每个示例都实际启动 Web 服务，并验证健康检查、成功业务事件、异步上下文、审计事件、
失败异常和 access 事件。所有 stdout 非空行均可解析为单个 JSON 对象。

### 2.5 公开发布安全检查

公开仓库发布前执行了：

- 私钥头、GitHub Token、AWS Access Key、Google API Key、Slack Token 特征扫描；
- 仓库自带的敏感日志调用扫描；
- Maven `target`、运行日志和 Python 缓存忽略规则检查。

未发现真实凭据、私钥或个人敏感数据。运维模板中的
`${ELASTICSEARCH_API_KEY}` 是环境变量占位符，不包含真实值。

## 3. 覆盖矩阵

| Java | Spring Boot | Logback | Log4j2 | 示例端口 |
|---:|---:|---|---|---:|
| 8 | 2.7.18 | `java8-logback-demo` | `java8-log4j2-demo` | 8081 / 8082 |
| 17+ | 3.5.16 | `java17-logback-demo` | `java17-log4j2-demo` | 8083 / 8084 |
| 17+ | 4.1.0 | `java17-boot4-logback-demo` | `java17-boot4-log4j2-demo` | 8085 / 8086 |

## 4. CI 与生产验证边界

公开仓库的 GitHub Actions 已配置：

- JDK 8 构建 Legacy 线；
- JDK 17 构建 Modern 线；
- JDK 21 作为 Spring Boot 4 哨兵构建；
- JDK 21 执行离线结构、Schema 和策略检查。

本地已完成真实 JDK 8 构建与 JDK 8/21 六示例冒烟，后续发布仍应由 CI 重复这些门禁。
生产使用方还需在自己的部署环境完成：

1. Filebeat/Fluent Bit 到 Elasticsearch/OpenSearch 的真实链路验证；
2. 时间滚动、大小滚动、容量清理、异常关闭恢复和磁盘不足演练；
3. 网关、代理、Trace 和线程池上下文关联验证；
4. 审计索引分权、不可变归档和恢复演练；
5. 按真实峰值计算并验证 `totalSizeCap`。

## 5. 最终状态

当前仓库达到公开发布条件：源码完整、Apache-2.0 许可明确、介绍与接入文档完整、公开发布
安全检查通过、全量 Maven 构建通过，并具备多 JDK GitHub Actions 持续验证门禁。
