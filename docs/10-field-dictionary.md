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

`log.*`、`service.*`、`ecs.*`、`host.*`、`process.*`、`thread.*`、`agent.*`、`observer.*`、`cloud.*`、`container.*`、`orchestrator.*`、`event.*`、`error.*`、`trace.*`、`span.*`、`transaction.*`、`request.id`、`message`、`@timestamp`、`application.logging.*`。

业务错误码由 `StructuredLogger.error` 写入 `error.code`。

## 3. 高基数控制

允许作为检索字段但不宜聚合：request ID、trace ID、订单 ID、用户 ID。禁止把完整 URL query、异常消息、SQL、堆栈、文件内容设为聚合维度。平台模板应对高基数字段关闭不必要的 eager global ordinals，并限制 dashboard 聚合。

## 4. 字段变更流程

提交字段名、类型、示例、数据分类、基数、产生速率、保留期和负责人。平台先更新注册表、schema、采集转换和索引模板，再允许业务发布。
