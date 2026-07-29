# 可观测性平台集成

## 1. 职责边界

- 日志：离散事件、错误上下文、审计事实；
- 指标：速率、延迟、容量、SLO；
- Trace：跨服务调用链；
- Profile：CPU/内存热点。

不要用高频日志代替指标。框架通过 `trace.id`、`span.id`、`request.id` 完成互相跳转。

## 2. Trace 关联

框架读取 MDC 中常见的 `trace.id/traceId/trace_id` 与 `span.id/spanId/span_id`，统一输出 ECS 名称。Micrometer Tracing/OpenTelemetry 的 MDC 注入必须在访问过滤器执行期间可见。实际接入要验证：

- 同一请求 application/access 的 trace ID 一致；
- 异步和消息链路显式传播；
- 采样关闭时仍有 request ID；
- 不接受外部任意 trace 字段覆盖内部可信上下文。

## 3. 采集样例

- `ops/filebeat/filebeat.yml`：文件模式 NDJSON、字段展开与类型转换；
- `ops/fluent-bit/fluent-bit.conf`：文件/容器 JSON 解析基础模板；
- `ops/elastic`：ILM、组件模板与数据流模板；
- `ops/opensearch`：ISM 与索引模板。

这些文件是公司化模板，部署前必须替换地址、凭据、证书、namespace 和索引命名，不应直接携带明文密码。

## 4. 类型

共享核心为了兼容 SLF4J 1.7，以 MDC 字符串传递扩展值。采集端将以下字段转换：

- `event.duration`: long；
- `http.response.status_code`: integer；
- 业务登记的计数/金额/布尔字段：按字段注册表转换。

先发布模板，再发布产生新字段的应用。禁止依赖动态映射猜测同名字段类型。

## 5. 解析失败隔离

解析失败事件不得静默丢弃。采集端应增加 `error.message`/`tags: [parse_failure]`，送入隔离数据流，并对失败率告警。原始行仅限受控人员访问，避免解析失败绕过脱敏权限。
