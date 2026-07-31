# 字段字典与命名空间

机器可读注册表位于 `schema/field-registry.csv`。

## 1. 命名原则

- 优先复用 ECS 字段；
- 公司扩展使用 `application.*`；
- 业务域字段使用 `business.<domain>.*`；
- 标签使用低基数字段，禁止把用户 ID/订单号作为动态字段名；
- 全部小写，点分层级；
- 字段类型一经发布不得改变。

## 2. 框架保留空间

业务 `LogFields` 禁止写入：

`log.*`、`service.*`、`ecs.*`、`host.*`、`process.*`、`thread.*`、`agent.*`、`observer.*`、`cloud.*`、`container.*`、`orchestrator.*`、`event.*`、`error.*`、`trace.*`、`span.*`、`transaction.*`、`request.id`、`message`、`@timestamp`、`unilog.*`。

业务错误码由 `StructuredLogger.error` 写入 `error.code`。

业务代码应通过实现 `LogFieldName` 的领域枚举引用字段。`CommonLogField` 提供租户、
操作、资源、组件、模块、渠道和角色等跨业务通用键；订单号、支付单号等领域键必须放在
各自业务目录中。字符串重载仅用于兼容存量代码。

## 3. 高基数控制

允许作为检索字段但不宜聚合：request ID、trace ID、订单 ID、用户 ID。禁止把完整 URL query、异常消息、SQL、堆栈、文件内容设为聚合维度。平台模板应对高基数字段关闭不必要的 eager global ordinals，并限制 dashboard 聚合。

## 4. 字段变更流程

提交字段名、类型、示例、数据分类、基数、产生速率、保留期和负责人。平台先更新注册表、schema、采集转换和索引模板，再允许业务发布。

## 5. 审计关联字段

- `event.id`：审计事件幂等键，贯穿本地日志与不可变存储；
- `event.created`：事件原始发生时间；`@timestamp` 仍可能表示日志后端发布时间；
- `audit.actor.type` / `audit.actor.id`：强制操作者分类和稳定非秘密标识；
- `audit.description`：强制、单行、限长且不含敏感原文的操作描述；
- `user.id`：已认证普通用户或管理员的稳定非敏感标识；
- `client.address`：经过可信代理策略解析的来源地址；
- `session.reference`：`sha256:<64 hex>` 形式的单向 session 关联引用。
- `audit.request.business.*` / `audit.request.application.*` / `audit.request.labels.*`：
  具体业务审计事件显式选择的请求快照；未选择时不产生；
- `audit.response.business.*` / `audit.response.application.*` / `audit.response.labels.*`：
  具体业务审计事件显式选择的响应快照；未选择时不产生。

access 不允许使用上述快照命名空间，也不会读取原始请求/响应 Body。
