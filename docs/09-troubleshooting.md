# 故障排查

## 启动提示同时存在 Logback 和 Log4j2

执行依赖树，寻找任何未排除的 `spring-boot-starter-logging`。Actuator、Web、Batch、Security 等 starter 都可能经 `spring-boot-starter` 带回默认后端。Log4j2 项目需逐个排除。

## 没有 JSON 输出

检查：

1. `flyfish.unilog.mode` 是否为 `console/file/both`；`local` 按设计输出 APP/HTTP/AUDIT 紧凑文本；
2. 是否存在业务自定义 `logging.config`；
3. 是否错误设置 `force-config=false`；
4. ECS encoder/layout 是否在 classpath；
5. 启动参数是否覆盖 `logging.config`。

## 本地控制台全是 JSON，难以直接排查

将本地运行脚本中的 `flyfish.unilog.mode` 或 `FLYFISH_UNILOG_MODE` 改为 `local`。
`console` 是面向容器日志采集的生产 ECS NDJSON 模式，不是本地友好模式。
不要通过修改业务日志调用来解决展示问题。

## 文件没有滚动

- 时间滚动使用 UTC；本地时区午夜不是触发点；
- 大小必须达到配置值；
- Log4j2 清理动作在 rollover 时执行；
- 目录权限和活动文件写入者必须正确；
- 不要让外部 logrotate 操作活动文件。

## 186 天以前就被删除

总容量上限优先保护磁盘。运行容量计算器并提高 cap，或把集中平台作为长期留存。检查是否存在主机清理脚本、临时盘策略或集群 ILM/ISM 更短策略。

## 访问日志重复

检查是否同时启用了容器/服务器自带 access log、网关 access log 和本框架 access log。不同层可以各自保留，但必须使用不同数据集和职责；同一 JVM 请求完成事件不应注册两次 filter。

## trace.id 缺失

确认 tracing 库已把 ID 放入 MDC；检查过滤器顺序、异步传播、采样策略。即使无 trace，也应有 `request.id`。

## 数值字段在索引中是 keyword

确认采集端转换处理器和索引模板已先发布，删除/迁移已产生错误映射的测试索引。不要在生产原地把同一字段从 keyword 改为 long。

## 日志导致请求延迟

队列满时默认阻塞以避免丢弃。检查磁盘、采集端、日志风暴和队列容量；优先减少无价值日志，而不是改成静默丢弃。审计通道不可异步化规避问题。
