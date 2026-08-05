# UniLog 完整配置参考

本文列出 UniLog 2.0 的 Spring Boot 配置。属性前缀统一为
`flyfish.unilog`，Spring Boot 2 与 Spring Boot 3/4 的含义一致。

## 1. 配置优先级与回退

UniLog 遵循 Spring Boot 的外部化配置优先级，因此命令行参数、JVM 系统属性、环境变量、
profile 配置和基础配置文件可以覆盖同名属性。环境变量使用 Spring Boot 的宽松绑定形式，
例如：

```bash
export FLYFISH_UNILOG_MODE=console
export FLYFISH_UNILOG_ENVIRONMENT=prod
export FLYFISH_UNILOG_SERVICE_VERSION=2026.07.30
```

以下属性有额外回退逻辑：

| 属性 | 回退顺序 |
|---|---|
| `service-version` | `flyfish.unilog.service-version` → `info.app.version` → `unknown` |
| `environment` | `flyfish.unilog.environment` → 首个激活 profile → `default` |
| `node-name` | `flyfish.unilog.node-name` → `HOSTNAME` → `COMPUTERNAME` → `unknown-node` |
| `root-level` | `flyfish.unilog.root-level` → `logging.level.root` → `INFO` |
| `file.base-dir` | 显式值 → `./logs/<service-name>/<node-name>` |

`spring.application.name` 用于 `service.name` 和默认文件目录。未配置时为
`unknown-service`，生产环境不应接受这个回退值。

如果业务应用已经显式设置 `logging.config`，UniLog 默认保留业务配置。只有
`flyfish.unilog.force-config=true` 时，才会用内置模板覆盖它。

## 2. 基础配置

| 配置项 | 类型 | 默认值 | 说明 |
|---|---|---:|---|
| `flyfish.unilog.mode` | 枚举 | `AUTO` | `LOCAL`、`CONSOLE`、`FILE`、`BOTH` 或 `AUTO` |
| `flyfish.unilog.backend` | 枚举 | `AUTO` | `LOGBACK`、`LOG4J2` 或自动检测 |
| `flyfish.unilog.environment` | 字符串 | 首个 profile | 写入 `service.environment` 的稳定环境名 |
| `flyfish.unilog.service-version` | 字符串 | `unknown` | 部署版本，建议使用构建号或发布版本 |
| `flyfish.unilog.node-name` | 字符串 | 主机名 | 实例标识，也是默认日志目录的一部分 |
| `flyfish.unilog.root-level` | 字符串 | `INFO` | 根日志级别 |
| `flyfish.unilog.retention-days` | 正整数 | `186` | 本地归档时间窗口，最大 `3650` |
| `flyfish.unilog.force-config` | 布尔值 | `false` | 是否覆盖业务显式 `logging.config` |

### 2.1 输出模式

| `mode` | 控制台 | 文件 | 格式 | 用途 |
|---|---|---|---|---|
| `LOCAL` | 是 | 否 | 可读文本 | 本地开发、单元测试 |
| `CONSOLE` | 是 | 否 | ECS JSON | 容器生产环境 |
| `FILE` | 否 | 是 | ECS JSON | 虚机、物理机 |
| `BOTH` | 是 | 是 | ECS JSON | 迁移观察期 |
| `AUTO` | 取决于 profile | 否 | 文本或 ECS JSON | 自动选择 |

`AUTO` 在 `local`、`dev`、`development`、`test` profile 下等价于 `LOCAL`，
其他 profile 等价于 `CONSOLE`。

为保证 stdout 的 NDJSON 纯度，`CONSOLE`、`FILE` 和 `BOTH` 模式会自动关闭 Spring Boot
ASCII Banner；`LOCAL` 模式保留开发者可读的默认行为。

#### LOCAL 人工排障视图

`LOCAL` 不是简化版 JSON，而是面向开发者的紧凑文本展示层。Logback 与
Log4j2 使用同一语义，并将三类事件分开展示：

```text
22:43:01.126 INFO  oac-data HTTP GET /data/users -> 200 47ms success req=7a4991c8...
22:26:59.714 AUDIT oac-auth authentication.succeeded success user=U-100 req=28f34a91... - User authentication succeeded
22:27:33.402 ERROR oac-data APP d.f.o.d.UserService - user.load.failed failure error=DATA-1007 req=5323bb6e...
```

- `APP` 保留级别、服务名、logger、事件名、结果、错误码、用户和 Request ID；
- `HTTP` 直接展示 method、path、status、毫秒耗时、结果、用户和 Request ID；
- `AUDIT` 直接展示 action、outcome、actor、target、Request ID 和审计描述；
- 异常首行保持紧凑，后续仍输出完整堆栈，不牺牲排障信息。

本地脚本应显式选择 `local`，而不是 `console`：

```yaml
flyfish:
  unilog:
    mode: local
```

或：

```bash
export FLYFISH_UNILOG_MODE=local
```

`CONSOLE`、`FILE` 和 `BOTH` 的 ECS JSON 编码、字段、三通道路由和安全白名单均不受
`LOCAL` 展示层影响。HTTP 毫秒耗时是由 ECS `event.duration` 派生的本地展示值，
不会作为额外字段进入生产 JSON。因此本地可读性的提升不会破坏日志平台解析、
审计或原始字段完整性。

### 2.2 日志后端

`backend=AUTO` 会根据 classpath 检测 Logback 或 Log4j2。生产通常保持 `AUTO` 即可，
因为 Starter 已经决定后端。显式配置主要用于诊断或平台约束：

```yaml
flyfish:
  unilog:
    backend: logback
```

以下情况会使应用启动失败：

- classpath 中同时存在 Logback 和 Log4j2；
- classpath 中没有受支持的后端；
- 配置的后端与实际依赖不一致。

## 3. 文件与滚动配置

| 配置项 | 默认值 | 说明 |
|---|---:|---|
| `flyfish.unilog.file.base-dir` | `./logs/<service>/<node>` | 当前文件与归档文件的共同根目录 |
| `flyfish.unilog.file.application.max-file-size` | `100MB` | application 单个归档分片上限 |
| `flyfish.unilog.file.application.total-size-cap` | `20GB` | application 归档总容量上限 |
| `flyfish.unilog.file.access.max-file-size` | `200MB` | access 单个归档分片上限 |
| `flyfish.unilog.file.access.total-size-cap` | `40GB` | access 归档总容量上限 |
| `flyfish.unilog.file.audit.max-file-size` | `100MB` | audit 单个归档分片上限 |
| `flyfish.unilog.file.audit.total-size-cap` | `20GB` | audit 归档总容量上限 |

`FILE` 或 `BOTH` 模式的目录结构：

```text
<base-dir>/
├── current/
│   ├── application.json
│   ├── access.json
│   └── audit.json
└── archive/
    ├── application/application-2026-07-29-0.json.gz
    ├── access/access-2026-07-29-0.json.gz
    └── audit/audit-2026-07-29-0.json.gz
```

三个通道都按 UTC 日期和文件大小双触发滚动，并对历史文件进行 GZIP 压缩。

`retention-days` 和 `total-size-cap` 同时生效，先触发的条件优先。也就是说，容量上限
不足时，日志会早于 186 天删除。容量规划可使用：

```bash
python3 tools/capacity-calculator.py \
  --events-per-second 100 \
  --avg-bytes 1200 \
  --days 186
```

严格留存不能只依赖应用节点本地文件，必须同时配置集中平台生命周期和归档存储。

## 4. 异步队列

| 配置项 | 类型 | 默认值 | 说明 |
|---|---|---:|---|
| `flyfish.unilog.async.application-queue-size` | 正整数 | `8192` | application 有界异步队列长度 |
| `flyfish.unilog.async.access-queue-size` | 正整数 | `16384` | access 有界异步队列长度 |

application 与 access 使用有界异步输出；队列满时阻塞生产线程，不静默丢弃。
audit 保持同步和立即刷新，不使用异步队列。

队列不是越大越好。增大队列会提高短时突发吸收能力，但也会增加内存占用、故障时未落盘事件
数量和最长排空时间。调整前应压测峰值吞吐，并监控队列饱和和日志调用延迟。

## 5. HTTP access 配置

| 配置项 | 类型 | 默认值 | 说明 |
|---|---|---:|---|
| `flyfish.unilog.access.enabled` | 布尔值 | `true` | 是否注册 Spring MVC 访问日志 Filter |
| `flyfish.unilog.access.request-id-header` | 字符串 | `X-Request-ID` | 读取请求关联 ID 的请求头 |
| `flyfish.unilog.access.response-request-id-header` | 布尔值 | `true` | 是否把 Request ID 写回响应头 |
| `flyfish.unilog.access.trust-forwarded-headers` | 布尔值 | `false` | 是否信任反向代理转发头 |
| `flyfish.unilog.access.trusted-proxy-cidrs` | 字符串列表 | 空 | 允许提供转发头的直连代理 IPv4/IPv6 CIDR |
| `flyfish.unilog.access.max-forwarded-header-length` | 正整数 | `8192` | 单个 `Forwarded` 或 `X-Forwarded-For` 头最大字符数 |
| `flyfish.unilog.access.max-forwarded-hops` | 正整数 | `32` | 转发链允许解析的最大地址数量 |
| `flyfish.unilog.access.include-user-agent` | 布尔值 | `false` | 是否记录 User-Agent |
| `flyfish.unilog.access.filter-order` | 整数 | `-2147483548` | Servlet Filter 顺序 |
| `flyfish.unilog.access.excluded-paths` | 字符串列表 | 见下方 | 不生成 access 事件的路径模式 |

默认排除路径：

```yaml
flyfish:
  unilog:
    access:
      excluded-paths:
        - /actuator/health
        - /actuator/health/**
        - /actuator/prometheus
        - /favicon.ico
```

只有满足以下全部条件时才启用 `trust-forwarded-headers`：

1. 应用只接受可信代理或网关的流量；
2. 代理会清除客户端自行提供的 `Forwarded`、`X-Forwarded-*` 头；
3. 代理重新写入可信的客户端与协议信息；
4. 网络边界阻止客户端绕过代理直连应用。

User-Agent 可能包含设备标识和隐私信息，除非有明确用途与数据治理依据，否则保持关闭。

## 6. 用户与业务身份解析

| 配置项 | 类型 | 默认值 | 说明 |
|---|---|---:|---|
| `flyfish.unilog.identity.enabled` | 布尔值 | `true` | 存在 `UniLogIdentityProvider` Bean 时启用身份传播 |
| `flyfish.unilog.identity.filter-order` | 整数 | `-50` | 身份 Filter 顺序，默认位于 Spring Security 标准链之后 |

没有 `UniLogIdentityProvider` Bean 时不会注册身份 Filter，也不会猜测或记录 Principal。
自定义安全 Filter 晚于 `-50` 时，应把本配置调得更晚，保证 Provider 只能看到认证完成后的
身份。关闭 access 不会关闭身份传播；两者职责独立。

## 7. 安全限制

| 配置项 | 类型 | 默认值 | 说明 |
|---|---|---:|---|
| `flyfish.unilog.security.max-value-length` | 正整数 | `8192` | 单个扩展字段清洗后的最大字符数 |
| `flyfish.unilog.security.max-field-count` | 正整数 | `64` | 单个事件允许的扩展字段数量 |

UniLog 会中和 CR、LF 等控制字符，并根据敏感键片段自动掩码。安全限制是最后一道保护，
不能替代业务侧的数据最小化。以下内容默认禁止进入日志：

- 密码、令牌、Authorization、Cookie、私钥和密钥；
- 身份证、银行卡、完整手机号等原始个人敏感信息；
- 原始请求体、原始响应体、文件内容和完整查询串；
- 未脱敏 SQL 参数和第三方接口凭据。

具体业务审计事件可以通过 `requestFields` / `responseFields` 选择经过审批的标量快照，
但 access 永远不抓 Body，敏感数据禁令仍然有效。

## 8. 完整 YAML 模板

下面的配置展示所有可配置项。不要机械复制到生产；未调整的配置保留默认值更容易管理。

```yaml
spring:
  application:
    name: order-service

flyfish:
  unilog:
    mode: console
    backend: auto
    environment: ${DEPLOY_ENV:prod}
    service-version: ${APP_VERSION:unknown}
    node-name: ${HOSTNAME:unknown-node}
    root-level: INFO
    retention-days: 186
    force-config: false

    file:
      base-dir: /var/log/company/order-service/${HOSTNAME:unknown-node}
      application:
        max-file-size: 100MB
        total-size-cap: 20GB
      access:
        max-file-size: 200MB
        total-size-cap: 40GB
      audit:
        max-file-size: 100MB
        total-size-cap: 20GB

    async:
      application-queue-size: 8192
      access-queue-size: 16384

    access:
      enabled: true
      request-id-header: X-Request-ID
      response-request-id-header: true
      trust-forwarded-headers: false
      trusted-proxy-cidrs:
        - 10.0.0.0/8
        - 2001:db8:1234::/48
      max-forwarded-header-length: 8192
      max-forwarded-hops: 32
      include-user-agent: false
      filter-order: -2147483548
      excluded-paths:
        - /actuator/health
        - /actuator/health/**
        - /actuator/prometheus
        - /favicon.ico

    identity:
      enabled: true
      filter-order: -50

    security:
      max-value-length: 8192
      max-field-count: 64
```

## 9. 配置生效检查

接入后依次验证：

1. 启动日志没有双后端或后端缺失错误；
2. `local` 模式为可读文本，`console` 模式每行都是完整 JSON；
3. JSON 中的 `service.name`、`service.version`、`service.environment` 和
   `service.node.name` 与部署信息一致；
4. `file` 模式的实际目录、滚动分片和容量上限与配置一致；
5. 显式 `logging.config` 存在时，确认是否有意保留业务配置；
6. access 排除路径、Request ID 响应头和代理头信任策略符合预期；
7. 敏感字段被掩码，超长字段和过多字段受到限制；
8. 集中平台中三个数据集的字段类型、权限和生命周期正确。

接入步骤见[接入指南](04-integration-guide.md)，生产发布门禁见
[生产验收清单](12-acceptance-checklist.md)。
