# 日志安全、隐私与审计

## 1. 禁止记录

- 密码、短信验证码、PIN、CVV；
- Access Token、Refresh Token、API Key、Authorization；
- Cookie、Session ID、私钥、数据库连接口令；
- 完整身份证、银行卡、手机号、邮箱、家庭地址（确需时应脱敏/令牌化）；
- 原始 HTTP 请求/响应正文和文件内容；
- SQL 全参数、支付报文、第三方回调原文；
- 任何未经过分类和审批的个人敏感信息。

框架会按字段名自动掩码常见秘密，但这是兜底，不是允许先记录再脱敏的理由。

## 2. 防日志注入

`LogSanitizer` 把 CR、LF、TAB、Unicode 行分隔符和控制字符替换为空格，并限制单值长度。入站 `request.id` 只接受 8–128 位安全字符，否则重新生成，防止伪造多行日志和污染检索。

## 3. 对象序列化

默认不调用未知对象 `toString()`，只输出 `[object:ClassName]`。原因是实体 `toString()` 可能带出密码、懒加载数据或巨大集合。需要记录的字段应显式拆成有限标量。

## 4. 审计事件最小字段

- `event.id`
- `event.created`
- `event.action`
- `event.category`
- `event.outcome`
- `audit.actor.type`
- `audit.actor.id`
- `audit.description`
- `user.id`（已认证普通用户或管理员）
- `client.address`（有网络来源时）
- `session.reference`（已有 session 时，只允许单向引用）
- `audit.target.type` / `audit.target.id`（存在目标资源时成对填写）
- `audit.reason` / `audit.change_summary`（适用时）
- `request.id` / `trace.id`（有请求上下文时）

`AuditEvent` 在构建时强制校验 actor、成功/失败结果和描述，并自动生成事件 ID 与发生时间。
`change_summary` 是受控摘要，不是完整 before/after JSON。高敏变更详情存入受控业务审计库，
日志仅记录引用 ID。

access 日志始终只记录访问元数据。只有具体业务 `AuditEvent` 显式调用
`requestFields` / `responseFields` 时，才会产生 `audit.request.*` /
`audit.response.*` 字段；未调用时命名空间不存在。快照只能由业务逐字段选择受控标量，
仍禁止原始 Body 和个人敏感信息。

## 5. 审计可靠性边界

同步 + immediate flush 能降低进程崩溃时的队列丢失，但不能保证：

- 每条都执行磁盘 `fsync`；
- 主机管理员无法删除；
- 文件未被离线篡改；
- 主机损坏后仍可恢复。

因此正式审计链路必须：独立索引、最小权限、传输加密、不可变归档、时间同步、访问审计和定期完整性验证。
应用可实现 `AppendOnlyAuditSink`，把不可修改的 `AuditRecord` 同步送入对象锁/WORM/账本。
适配器失败会向调用方传播，便于关键操作 fail-closed 或进入显式恢复流程。完整接入见
[审计追溯与不可变存储接入](17-audit-traceability-integration.md)。

## 6. 权限

- 开发人员只读本服务非生产日志；
- 生产应用日志按团队授权；
- 审计日志与安全日志仅授予审计/安全角色；
- 查询与导出本身必须留审计记录；
- 日志服务账号只允许追加，不允许删除生命周期策略；
- 删除权限仅由平台自动生命周期服务持有。
