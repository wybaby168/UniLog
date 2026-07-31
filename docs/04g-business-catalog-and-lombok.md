# 业务日志目录、Lombok 与审计接入

本页是六条 Spring Boot 接入路线共享的业务代码模板。目标是让调用点只选择类型安全的
事件、字段和错误码，不再重复硬编码字符串。

## 1. 推荐项目结构

`lombok.config` 放在应用仓库根目录；业务日志目录放在业务源码包：

```text
order-service/
├── lombok.config
├── pom.xml
└── src/
    └── main/
        ├── java/com/acme/order/logging/
        │   └── OrderLogCatalog.java
        └── resources/
            └── application.yml
```

多模块项目如果根目录已有 `lombok.config`，保留一份即可；其中
`config.stopBubbling = true` 会让 Lombok 在该目录停止继续向父目录寻找配置。

## 2. 建立应用自己的日志目录

框架提供三个极小接口：

- `LogEventName`：稳定事件名；
- `LogFieldName`：结构化字段名；
- `LogErrorCode`：稳定错误码。

应用用枚举实现接口，字符串只在目录中定义一次：

```java
package com.acme.order.logging;

import dev.flyfish.unilog.api.LogErrorCode;
import dev.flyfish.unilog.api.LogEventName;
import dev.flyfish.unilog.api.LogFieldName;

public final class OrderLogCatalog {
    private OrderLogCatalog() {
    }

    public enum Event implements LogEventName {
        ORDER_CREATED("order.created"),
        ORDER_VALIDATION_COMPLETED("order.validation.completed"),
        ORDER_CREATION_FAILED("order.creation.failed");

        private final String value;

        Event(String value) {
            this.value = value;
        }

        @Override
        public String value() {
            return value;
        }
    }

    public enum Field implements LogFieldName {
        ORDER_ID("business.order.id"),
        APPROVAL_LEVEL("business.approval.level"),
        ORDER_STATUS("business.order.status");

        private final String value;

        Field(String value) {
            this.value = value;
        }

        @Override
        public String value() {
            return value;
        }
    }

    public enum Error implements LogErrorCode {
        ORDER_CREATION_FAILED("ORDER-1007");

        private final String value;

        Error(String value) {
            this.value = value;
        }

        @Override
        public String value() {
            return value;
        }
    }
}
```

建议每个业务域维护一个目录，例如 `OrderLogCatalog`、`PaymentLogCatalog`，不要建立一个
无限增长的全公司 `Constants` 类。

## 3. 使用 Lombok `@CustomLog`

根目录 `lombok.config`：

```properties
config.stopBubbling = true
lombok.log.custom.declaration = dev.flyfish.unilog.api.StructuredLogger dev.flyfish.unilog.api.UniLogs.getLogger(TYPE)(TOPIC)
```

业务代码：

```java
package com.acme.order.service;

import com.acme.order.logging.OrderLogCatalog;
import dev.flyfish.unilog.api.CommonLogField;
import dev.flyfish.unilog.api.LogFields;
import dev.flyfish.unilog.api.LogOutcome;
import lombok.CustomLog;

@CustomLog
public class OrderService {
    public void create(String orderId) {
        log.info(
            OrderLogCatalog.Event.ORDER_CREATED,
            LogOutcome.SUCCESS,
            LogFields.of(
                OrderLogCatalog.Field.ORDER_ID, orderId,
                CommonLogField.LABELS_CHANNEL, "web"
            )
        );
    }
}
```

`CommonLogField` 只包含跨业务通用字段，例如租户、操作、资源、组件、模块、渠道和角色。
订单号、支付单号等领域字段仍由应用目录维护。

异常在统一处理边界记录一次：

```java
log.error(
    OrderLogCatalog.Event.ORDER_CREATION_FAILED,
    OrderLogCatalog.Error.ORDER_CREATION_FAILED,
    LogFields.of(OrderLogCatalog.Field.ORDER_ID, orderId),
    exception
);
```

字符串重载仍然保留，已有 2.x 代码无需一次性改造；新代码优先使用类型安全重载。

## 4. 不使用 Lombok

```java
import dev.flyfish.unilog.api.StructuredLogger;
import dev.flyfish.unilog.api.StructuredLoggerFactory;

public class OrderService {
    private final StructuredLogger log;

    public OrderService(StructuredLoggerFactory loggerFactory) {
        this.log = loggerFactory.getLogger(OrderService.class);
    }
}
```

两种方式生成的是同一个 `StructuredLogger`，功能和输出完全一致。

## 5. 接入稳定用户 ID

应用只需提供一个 `UniLogIdentityProvider` Bean。示例中的 `CurrentUserAccessor` 代表
企业现有的 Spring Security 用户上下文：

```java
import dev.flyfish.unilog.api.AuditActorType;
import dev.flyfish.unilog.api.AuditContext;
import dev.flyfish.unilog.api.CommonLogField;
import dev.flyfish.unilog.api.UniLogIdentityProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class UniLogIdentityConfiguration {
    @Bean
    UniLogIdentityProvider uniLogIdentityProvider(CurrentUserAccessor users) {
        return request -> users.currentUser()
            .map(user -> AuditContext.builder(
                    user.isAdministrator()
                        ? AuditActorType.ADMIN
                        : AuditActorType.USER,
                    user.getStableUserId()
                )
                .sessionId(user.getSessionId())
                .field(CommonLogField.BUSINESS_TENANT_ID, user.getTenantId())
                .build())
            .orElse(null);
    }
}
```

返回 `null` 表示匿名请求。用户 ID 必须是稳定、非敏感的内部标识；不要使用手机号、邮箱、
姓名或身份证。原始 session 只用于生成单向引用，不会原样输出。

## 6. 记录具体业务审计

框架内置 `StandardAuditAction`、`AuditActorType`、`AuditCategory` 和 `AuditType`。
标准权限、认证、重要数据与安全策略动作直接复用；领域动作使用应用自己的
`LogEventName`。

```java
auditLogger.log(AuditEvent.builder(StandardAuditAction.PERMISSION_GRANTED)
    .outcome(LogOutcome.SUCCESS)
    .context(auditContext)
    .target("role", roleId)
    .description("Grant finance role")
    .reason(ticketNo)
    .changeSummary("role absent -> granted")
    .fields(LogFields.of(CommonLogField.LABELS_ROLE, "finance"))
    .build());
```

只有具体业务审计需要留证时，才显式选择请求和响应字段：

```java
auditLogger.log(AuditEvent.builder(OrderLogCatalog.Event.ORDER_CREATED)
    .category(AuditCategory.DATABASE)
    .type(AuditType.CREATION)
    .outcome(LogOutcome.SUCCESS)
    .context(auditContext)
    .target("order", orderId)
    .description("Create order")
    .requestFields(LogFields.of(
        OrderLogCatalog.Field.ORDER_ID, orderId,
        OrderLogCatalog.Field.APPROVAL_LEVEL, approvalLevel
    ))
    .responseFields(LogFields.of(
        OrderLogCatalog.Field.ORDER_STATUS, result.getStatus()
    ))
    .build());
```

access 日志不会抓取 Body。上述快照只输出明确选择、经过数据分级和脱敏审批的标量字段；
令牌、Cookie、密码、证件号、完整手机号和原始报文仍禁止进入日志。

## 7. 接入完成检查

- 调用点不再出现重复事件名、字段名和错误码字符串；
- 新增业务事件必须先修改对应领域目录，代码评审能看到目录变化；
- application、access 和 audit 可通过 `request.id`、`trace.id`、`user.id` 关联；
- 未显式选择快照的审计事件没有 `audit.request.*` 或 `audit.response.*`；
- 依赖树只有一个日志后端，生产每行输出完整 JSON。
