# 日志输出标准

## 1. 编码与封装

- UTF-8。
- 生产每个事件恰好一行 JSON，换行符是事件分隔符；禁止 pretty-print。
- 时间由编码器生成 `@timestamp`，使用 ISO-8601 UTC。
- 日志消息 `message` 使用稳定事件名，例如 `order.created`，不要把自然语言详情塞进消息。
- 动态值进入结构化字段，不拼接到事件名。
- 本地 `local` 模式可使用文本，但测试和生产采集只能验证 JSON 模式。

## 2. 三类数据集

| 数据集 | logger | 用途 | 默认可靠性 |
|---|---|---|---|
| `<service>.application` | 普通 logger | 启停、业务状态、依赖失败、异常 | 有界异步，不丢弃 |
| `<service>.access` | `UNILOG_ACCESS` | 每个 HTTP 请求一个完成事件 | 有界异步，不丢弃 |
| `<service>.audit` | `UNILOG_AUDIT` | 谁在何时对什么执行了什么 | 同步、立即刷新 |

三类日志不得通过复制同一个事件混写。访问日志不附带完整异常堆栈；异常堆栈在统一异常边界记录一次，并用 `request.id`/`trace.id` 关联。

## 3. 必需字段

所有事件至少应具备：

- `@timestamp`
- `log.level`
- `log.logger`
- `message`
- `service.name`
- `service.version`
- `service.environment`
- `service.node.name`
- `event.dataset`
- `unilog.schema_version`

业务事件还应有 `event.action`；可判断结果时应有 `event.outcome`。

## 4. 事件命名

格式：`domain.object.action` 或 `object.action`，全部小写，使用英文名词和过去式/明确动作，例如：

- `order.created`
- `payment.authorized`
- `inventory.reservation.failed`
- `cache.refresh.completed`
- `permission.granted`

禁止：

- `处理成功`
- `step1`
- `doSomething`
- `order.created.123456`
- 把用户 ID、订单号、异常消息写进事件名

业务系统应使用实现 `LogEventName` 的领域枚举集中维护事件名，使用实现
`LogErrorCode` 的枚举维护错误码。框架内置 `StandardAuditAction` 仅用于认证、权限、
重要数据、安全策略等跨系统标准审计动作；订单、支付等业务动作仍归业务目录所有。

## 5. 请求日志

框架默认在请求完成后输出一个事件：

- `event.action=http.server.request`
- `event.duration`：纳秒
- `http.request.method`
- `http.response.status_code`
- `http.route`：MVC 模板路由，若可获得
- `url.path`：不含 query
- `client.address`：默认取直接对端
- `request.id`
- `trace.id`、`span.id`：已有链路时写入

仅当可信入口已经清理伪造头时，才能启用 `trust-forwarded-headers`。默认排除健康检查、Prometheus 和 favicon。

## 6. 类型说明

为同时兼容 SLF4J 1.7 和 2.x，业务扩展字段通过 MDC 传输，原始 JSON 中 MDC 值可能是字符串。随包 Filebeat 配置会把以下字段转换为规范类型：

- `event.duration` → long
- `http.response.status_code` → integer
- `application.performance.slow` → boolean

业务新增数值字段必须同步更新采集转换和字段字典，不能依靠搜索平台自动猜测类型。
