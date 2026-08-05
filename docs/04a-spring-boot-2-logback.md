# Spring Boot 2.7 + Logback 接入

本页只适用于 Java 8、Spring Boot 2.7 和 Logback。完整可运行工程位于
`examples/java8-logback-demo`。

## 1. Maven：修改根目录 `pom.xml`

在 `dependencyManagement` 导入 BOM：

```xml
<dependencyManagement>
  <dependencies>
    <dependency>
      <groupId>dev.flyfish</groupId>
      <artifactId>unilog-bom</artifactId>
      <version>2.2.1</version>
      <type>pom</type>
      <scope>import</scope>
    </dependency>
  </dependencies>
</dependencyManagement>
```

在 `dependencies` 增加唯一的 UniLog Starter：

```xml
<dependency>
  <groupId>dev.flyfish</groupId>
  <artifactId>unilog-spring-boot2-starter-logback</artifactId>
</dependency>
```

Logback 是 Spring Boot 2 Web Starter 的默认后端，不需要额外引入
`logback-classic`。

## 2. Gradle：修改根目录 `build.gradle`

```groovy
dependencies {
    implementation platform("dev.flyfish:unilog-bom:2.2.1")
    implementation "dev.flyfish:unilog-spring-boot2-starter-logback"
}
```

## 3. 新建 `src/main/resources/application.yml`

```yaml
spring:
  application:
    name: order-service

flyfish:
  unilog:
    mode: console
    environment: ${DEPLOY_ENV:prod}
    service-version: ${APP_VERSION:unknown}
    node-name: ${HOSTNAME:unknown-node}
    retention-days: 186
```

容器生产使用 `console`；虚机落盘使用 `file` 并配置安全的绝对目录。开发环境可使用
`local`。

## 4. 可选：在项目根目录启用 Lombok 日志字段

`lombok.config` 与 `pom.xml` 同级，不放在 `src/main/resources`：

```text
order-service/
├── lombok.config
├── pom.xml
└── src/
    └── main/
        ├── java/
        └── resources/
            └── application.yml
```

文件内容：

```properties
config.stopBubbling = true
lombok.log.custom.declaration = dev.flyfish.unilog.api.StructuredLogger dev.flyfish.unilog.api.UniLogs.getLogger(TYPE)(TOPIC)
```

`pom.xml` 还需有 Lombok：

```xml
<dependency>
  <groupId>org.projectlombok</groupId>
  <artifactId>lombok</artifactId>
  <optional>true</optional>
</dependency>
```

然后可在类上使用 Lombok 官方 `@CustomLog`：

```java
import lombok.CustomLog;

@CustomLog
public class OrderService {
}
```

不使用 Lombok 时，构造器注入 `StructuredLoggerFactory` 即可。

## 5. 建立业务日志目录并开始记录

不要在业务调用点重复写 `"order.created"` 或 `"business.order.id"`。复制
[业务日志目录模板](04g-business-catalog-and-lombok.md)，把事件、字段和错误码集中到
应用自己的 `OrderLogCatalog`。

## 6. 启动前检查

```bash
./mvnw -q dependency:tree \
  -Dincludes=ch.qos.logback:*,org.apache.logging.log4j:*,org.slf4j:*
./mvnw spring-boot:run
```

检查启动输出没有双后端错误；`console` 模式下每行应为完整 JSON，并包含
`service.name=order-service`、`event.dataset` 和 `request.id`。
