# UniLog 2.0.0 验证报告

生成日期：2026-07-30
发布分支：`release/unilog-2.0.0`
交付类型：UniLog 2.0 开源统一日志框架升级

## 1. 本环境已执行的门禁

执行命令：

```bash
PYTHONPATH=/private/tmp/unilog-python-deps bash scripts/verify-distribution.sh
JAVA_HOME=/Library/Java/JavaVirtualMachines/graalvm-21.jdk/Contents/Home \
  ./mvnw -B -ntp -Prelease clean verify
JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-1.8.jdk/Contents/Home \
  bash scripts/build-legacy-java8.sh
bash scripts/check-dependency-tree.sh
JAVA8_HOME=/Library/Java/JavaVirtualMachines/jdk-1.8.jdk/Contents/Home \
JAVA17_HOME=/Library/Java/JavaVirtualMachines/graalvm-21.jdk/Contents/Home \
  bash scripts/smoke-examples.sh
git diff --check
```

最终结果：

- 更新包 `SHA256SUMS`：**全部通过**，补丁、Git Bundle、源码包和说明文件均未损坏。
- 架构规则检查：**91 个生产 Java 文件全部通过**。
- 文件文档检查：**188 个可注释文件全部通过**。
- 包结构、Maven 模块、XML、JSON、YAML、Schema、滚动策略、双后端配置和示例约束：**80 项通过，0 项失败**。
- 3 条 NDJSON 样例全部通过 JSON Schema 校验。
- 示例源码敏感日志扫描：**0 个问题**。
- JDK 21 完整 Maven Reactor：**18/18 模块构建成功，54 个测试通过，0 失败，0 错误**。
- 原生 JDK 8 构建：**9/9 模块构建成功**，两个 Java 8 示例上下文测试通过。
- 六套示例启动、HTTP 调用及 NDJSON 校验：**全部通过**。
- `git diff --check`：通过，无尾随空格和补丁空白错误。
- Logback、Log4j2 的 `local`、`console`、`file`、`both` 共 8 套配置均通过 XML 与关键语义检查。
- Maven Central 发布配置：**11 个公开组件均生成源码包、Javadoc 包及 GPG 签名**，6 个示例和聚合模块明确排除。

## 2. Java 兼容性结果

离线门禁使用 JDK 21 的 `javac --release` 编译真实生产源码，并使用最小兼容 API 契约验证字节码目标：

| 模块 | 目标 Java | 编译结果 | class major |
|---|---:|---|---:|
| `unilog-core` | 8 | 67 个 class 通过 | 52 |
| `unilog-logback-support` | 8 | 通过 | 52 |
| `unilog-log4j2-support` | 8 | 通过 | 52 |
| Spring Boot 2 适配层 | 8 | 10 个 class 通过 | 52 |
| Spring Boot 3/4 适配层 | 17 | 9 个 class 通过 | 61 |

同时执行了真实核心实现的离线行为契约，覆盖：

- Request ID、Trace ID、Span ID 校验；
- 自定义 Request ID 策略异常时安全回退；
- 日志字段脱敏、URI 最小化和受控 MDC 导出；
- `MdcScope` 安装、嵌套与原值恢复；
- 访问事件不可变校验；
- 可信代理 CIDR 与转发链解析；
- `StructuredLogger` 的 Java 8 API 调用路径。
- 审计强制 actor、成功/失败结果、操作描述、事件 ID 与原始发生时间；
- 原始 session 的单向引用、用户/IP/session MDC 作用域与访问事件传播；
- append-only 存储自动装配、不可变记录与失败传播。

## 3. 架构与安全门禁

当前规则会拒绝：

- 非 `dev.flyfish.unilog` 的 Java 包；
- Java 包声明与目录不一致；
- Java 通配符导入；
- Java 可执行语句中的内联完全限定类名；
- 生产代码中的 `System.out`、`System.err` 和 `printStackTrace()`；
- `unilog-core` 对 Spring、Servlet、Logback 或 Log4j2 的反向依赖；
- Spring Boot 2 混入 `jakarta.servlet`，或 Spring Boot 3/4 混入 `javax.servlet`；
- Boot 2 与 Boot 3/4 适配逻辑无说明的行为漂移；
- 缺少 SPDX 许可证头、顶层类型 Javadoc、包级说明或配置文件用途注释；
- 任意 MDC 全量输出、敏感字段样例和多物理行生产 JSON。

## 4. 覆盖矩阵

| Java | Spring Boot | Logback | Log4j2 | 示例端口 |
|---:|---:|---|---|---|
| 8 | 2.7.18 | `java8-logback-demo` | `java8-log4j2-demo` | 8081 / 8082 |
| 17+ | 3.5.16 | `java17-logback-demo` | `java17-log4j2-demo` | 8083 / 8084 |
| 17+ | 4.1.0 | `java17-boot4-logback-demo` | `java17-boot4-log4j2-demo` | 8085 / 8086 |

## 5. 真实依赖与运行时验证

本次不只执行离线契约编译，还使用真实 Maven 依赖完成了跨版本验证：

| 验证项 | JDK | 结果 |
|---|---:|---|
| 完整 `clean verify` | 21 | 18/18 模块成功，54 个测试通过 |
| Legacy Reactor | 8u441 | 9/9 模块成功 |
| Java 8 + Boot 2 + Logback | 8u441 | 启动、HTTP、25 行 NDJSON 通过 |
| Java 8 + Boot 2 + Log4j2 | 8u441 | 启动、HTTP、25 行 NDJSON 通过 |
| Java 17 + Boot 3 + Logback | 21 | 启动、HTTP、27 行 NDJSON 通过 |
| Java 17 + Boot 3 + Log4j2 | 21 | 启动、HTTP、27 行 NDJSON 通过 |
| Java 17 + Boot 4 + Logback | 21 | 启动、HTTP、26 行 NDJSON 通过 |
| Java 17 + Boot 4 + Log4j2 | 21 | 启动、HTTP、26 行 NDJSON 通过 |

验证过程中发现并修正了两个真实依赖问题：

- ECS Logging 版本由 `1.7.0` 调整为 `1.8.0`，以匹配 MDC 序列化扩展 API；
- Boot 2/3 自动配置使用 `spring-webmvc` 可选依赖，确保 `HandlerMapping` 编译契约完整。
- 依赖树门禁允许 Spring Framework 7 官方引入的 Commons Logging `1.3.x`，仍拒绝
  `1.0`—`1.2`、Log4j 1.x 与 `slf4j-log4j12`。

本地验证不替代 GitHub Actions。PR 仍需由公开仓库 CI 复跑相同门禁，滚动压力、
集中采集链路与不可变归档属于部署环境验收项。

## 6. 合并与上线前验收

1. GitHub Actions 的 Legacy、Modern、Boot 4 sentinel 和离线策略任务必须全部通过。
2. 使用真实 Java 8 启动两个 Legacy 示例，不能只用高版本 JDK 交叉编译代替。
3. 分别验证 Logback 与 Log4j2 的按天、按大小、启动清理、容量清理和异常关闭恢复。
4. 将真实日志送入 Filebeat/Fluent Bit 和 Elasticsearch/OpenSearch，验证字段类型、索引模板及 186 天 ILM/ISM。
5. 在公司的反向代理链路中验证可信代理 CIDR、`Forwarded`、`X-Forwarded-For` 和伪造头失败关闭。
6. 实现并注入 `AppendOnlyAuditSink`，验证独立索引、最小权限、幂等追加、失败传播、
   检索审计和 WORM/对象锁归档。
7. 根据真实峰值计算 `totalSizeCap`，确认本地容量不会意外缩短留存；严格留存以中心平台为准。

## 7. 结论

该发布分支已达到**命名空间统一、模块边界清晰、Java 8/17 字节码目标可验证、
双日志后端配置一致、强制审计字段与安全请求上下文可执行、append-only 存储入口稳定、
真实依赖构建、Central 签名产物与六套示例验证完整**的发布状态。滚动压力、集中采集和真实 WORM
供应商适配仍应在实际部署环境中完成验收。
