# 生产验收清单

## A. 依赖与兼容

- [ ] 按 Java/Boot 版本选择正确 starter。
- [ ] 依赖树只有一个 SLF4J provider 和一个日志后端。
- [ ] Java 8 构件 class major=52；Modern 构件 class major=61。
- [ ] Logback 与 Log4j2 各至少完成一个目标环境启动测试。
- [ ] Modern 线完成公司目标 Boot 3/Boot 4 版本测试。

## B. 格式与字段

- [ ] 生产每行均为合法 JSON，无多行堆栈。
- [ ] 必需 ECS 字段完整。
- [ ] service name/version/environment/node 正确。
- [ ] `event.dataset` 正确区分 application/access/audit。
- [ ] status、duration、boolean 在中心索引中类型正确。
- [ ] 稳定事件名不包含 ID、中文动态句子或异常消息。
- [ ] 新字段已登记且索引模板已先发布。

## C. 关联与异步

- [ ] 响应包含有效 `X-Request-ID`。
- [ ] 入站恶意 request ID 被替换。
- [ ] trace/span 与 APM 一致。
- [ ] `@Async`/线程池配置 `MdcTaskDecorator`。
- [ ] 自建线程和消息消费边界上下文不串线、不泄漏。

## D. 日志级别与异常

- [ ] 同一异常只输出一次完整堆栈。
- [ ] 4xx 不被当作应用 ERROR 洪泛。
- [ ] ERROR 都有稳定错误码或明确事件动作。
- [ ] DEBUG/TRACE 在生产默认关闭。
- [ ] 健康检查和 Prometheus 不产生访问噪声。

## E. 安全

- [ ] 运行敏感日志静态扫描。
- [ ] 实测 Authorization、Cookie、password、token 均被掩码或不记录。
- [ ] 请求/响应正文默认不记录。
- [ ] CR/LF 注入不会产生伪造行。
- [ ] 日志目录和中心索引权限满足最小权限。
- [ ] 日志查询和导出有审计。
- [ ] 审计事件缺少 actor、结果或描述时构建失败。
- [ ] 原始 session 不出现在 application、access、audit 或不可变存储中。

## F. 滚动与可靠性

- [ ] 按天和按大小均能触发滚动。
- [ ] 历史文件 GZIP 可解压且逐行 JSON 合法。
- [ ] 重启后历史清理执行。
- [ ] 总容量上限已按真实日志量计算，足以覆盖 186 天或已由中心兜底。
- [ ] 磁盘不可写时按设计 fail fast。
- [ ] 异步队列压力测试无静默丢弃。
- [ ] 优雅关闭后队列完成刷新。
- [ ] 审计通道不经过异步 appender。
- [ ] 不可变审计适配器失败时，关键操作按 fail-closed 或恢复策略执行。

## G. 集中平台

- [ ] Filebeat/Fluent Bit JSON 解析与 dotted key 展开开启。
- [ ] 解析错误进入隔离索引并告警。
- [ ] Elasticsearch ILM/OpenSearch ISM 删除时间为 186 天或更长。
- [ ] 最老可查时间有持续监控。
- [ ] 审计索引独立 RBAC 与不可变归档已验证。
- [ ] 不可变存储按 `event.id` 幂等追加，禁止覆盖，并完成对象锁与恢复抽检。
- [ ] 仪表盘、错误码告警、5xx、慢请求和采集延迟告警可用。

## H. 回滚

- [ ] 保留上一版 starter/BOM。
- [ ] 配置可切回 local/console/file，但回滚不会形成双重采集。
- [ ] 字段破坏性变更有双写和查询兼容期。
- [ ] 发生日志风暴时有降级预案，但不得关闭审计和关键错误。
