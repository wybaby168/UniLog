# UniLog 2.2.1 验证报告

生成日期：2026-08-05
发布分支：`release/2.2.1`
交付类型：UniLog 2.2.1 本地可读日志补丁版本

## 1. 本环境已执行的门禁

执行命令：

```bash
env PATH=/private/tmp/unilog-verify-venv/bin:$PATH \
  bash scripts/verify-distribution.sh
JAVA_HOME=/Library/Java/JavaVirtualMachines/graalvm-21.jdk/Contents/Home \
  ./mvnw -B -ntp clean verify
JAVA_HOME=/Library/Java/JavaVirtualMachines/graalvm-21.jdk/Contents/Home \
  ./mvnw -B -ntp -Prelease -Dgpg.skip=true -DskipTests clean verify
JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-1.8.jdk/Contents/Home \
  bash scripts/build-legacy-java8.sh
JAVA8_HOME=/Library/Java/JavaVirtualMachines/jdk-1.8.jdk/Contents/Home \
JAVA17_HOME=/Library/Java/JavaVirtualMachines/graalvm-21.jdk/Contents/Home \
  bash scripts/smoke-examples.sh
cd website && npm test
git diff --check
```

最终结果：

- **112 个生产 Java 文件**和 **213 个可注释文件**通过架构与文档检查；包结构、
  Maven 模块、XML、JSON、YAML、Schema、滚动策略、双后端配置和示例约束：
  **80 项通过，0 项失败**。
- 3 条 NDJSON 样例全部通过 JSON Schema 校验。
- 示例源码敏感日志扫描：**0 个问题**。
- JDK 21 完整 Maven Reactor：**18/18 模块构建成功，71 项测试通过**；其中核心
  **49 项**，Logback 与 Log4j2 真实 LOCAL 配置各 **1 项**，Boot 2 与 Boot 3/4
  自动配置各 **5 项**。
- 原生 JDK 8 Legacy Reactor：**9/9 模块构建成功**，核心、Boot 2 两 Starter 与两个
  Java 8 示例均在 `1.8.0_441` 上通过。
- Release profile（本机 GPG 真实签名）：**18/18 模块成功**，全部公开组件均生成
  主构件、源码包、Javadoc 包和有效签名。
- 官网生产构建及 3 个渲染回归测试：**全部通过**。
- 六套示例完成真实 HTTP 冒烟；每套都产生 application、access、audit 和异常事件，
  审计强制字段与单行 JSON 校验通过。
- `git diff --check`：通过，无尾随空格和补丁空白错误。
- Logback、Log4j2 的 `local`、`console`、`file`、`both` 共 8 套配置均通过 XML 与关键语义检查。
- Maven Central 发布配置：**11 个公开组件**，6 个示例和聚合模块明确排除；本机发布
  预检已使用固定发布密钥完成签名，正式上传在签名标签落到主分支后执行。

## 2. Java 兼容性结果

离线门禁使用 JDK 21 的 `javac --release` 编译真实生产源码，并使用最小兼容 API 契约验证字节码目标：

| 模块 | 目标 Java | 编译结果 | class major |
|---|---:|---|---:|
| `unilog-core` | 8 | 79 个 class 通过 | 52 |
| `unilog-logback-support` | 8 | 通过 | 52 |
| `unilog-log4j2-support` | 8 | 通过 | 52 |
| Spring Boot 2 适配层 | 8 | 12 个 class 通过 | 52 |
| Spring Boot 3/4 适配层 | 17 | 11 个 class 通过 | 61 |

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
- `UniLogIdentityProvider` 每请求最多解析一次，受信任来源 IP 覆盖业务提供值；
- 用户 ID、session 引用与受控业务身份字段在 application、access、audit 间关联；
- access 事件严格只记录元数据，不抓取请求或响应正文；
- 只有具体 `AuditEvent` 显式调用 `requestFields` / `responseFields` 才产生经过字段级
  分级、脱敏和白名单约束的业务快照；
- Lombok `@CustomLog` 真实注解处理器生成 `StructuredLogger log` 并通过编译及运行测试。
- `LogEventName`、`LogFieldName`、`LogErrorCode` 类型安全目录重载在 Java 8 与
  Java 17+ 运行时均保持一致；
- `StandardAuditAction` 全量动作都能构建合法 ECS category/type，公共 actor、字段和
  审计分类枚举仍经过原有运行时校验。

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
| 完整 `clean verify` | 21 | 18/18 模块成功 |
| Release profile（本机 GPG 真实签名） | 21 | 18/18 模块、sources、Javadoc、签名成功 |
| Legacy Reactor | 8u441 | 9/9 Legacy 模块成功 |
| 官网生产构建与渲染测试 | Node.js | 构建成功，3/3 测试通过 |
| Java 8 + Boot 2 + Logback | 8u441 | 真实框架上下文测试通过 |
| Java 8 + Boot 2 + Log4j2 | 8u441 | 真实框架上下文测试通过 |
| Java 17 + Boot 3 + Logback | 21 | 真实框架上下文测试通过 |
| Java 17 + Boot 3 + Log4j2 | 21 | 真实框架上下文测试通过 |
| Java 17 + Boot 4 + Logback | 21 | 真实框架上下文测试通过 |
| Java 17 + Boot 4 + Log4j2 | 21 | 真实框架上下文测试通过 |
| 六套 HTTP/NDJSON 冒烟 | 8u441 / 21 | 6/6 健康、业务、异步、审计、异常路径通过 |

此前 2.0.0 验证过程中发现并修正了两个真实依赖问题：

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

该发布分支已达到**类型安全业务日志目录、标准审计常量、用户身份自动传播、access
元数据最小化、具体业务审计按事件显式选择请求/响应字段、Lombok 根目录实操配置、
六条独立框架接入路线、Java 8/17 字节码目标、双日志后端、Central 发布构件与六套
示例端到端验证完整**的发布状态。滚动压力、集中采集和真实 WORM 供应商适配仍应在
实际部署环境中完成验收。
