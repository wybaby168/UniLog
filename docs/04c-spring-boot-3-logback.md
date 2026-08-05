# Spring Boot 3.5 + Logback 接入

本页只适用于 Java 17+、Spring Boot 3.5 和 Logback。完整可运行工程位于
`examples/java17-logback-demo`。

## 1. Maven：修改根目录 `pom.xml`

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

<dependencies>
  <dependency>
    <groupId>dev.flyfish</groupId>
    <artifactId>unilog-spring-boot3-starter-logback</artifactId>
  </dependency>
</dependencies>
```

不要额外声明 `logback-classic`；版本由 Spring Boot 管理。

## 2. Gradle：修改根目录 `build.gradle`

```groovy
dependencies {
    implementation platform("dev.flyfish:unilog-bom:2.2.1")
    implementation "dev.flyfish:unilog-spring-boot3-starter-logback"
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

## 4. 可选：根目录启用 Lombok

`lombok.config` 必须与构建文件同级：

```text
order-service/
├── lombok.config
├── pom.xml
└── src/main/
    ├── java/
    └── resources/application.yml
```

```properties
config.stopBubbling = true
lombok.log.custom.declaration = dev.flyfish.unilog.api.StructuredLogger dev.flyfish.unilog.api.UniLogs.getLogger(TYPE)(TOPIC)
```

`pom.xml` 增加：

```xml
<dependency>
  <groupId>org.projectlombok</groupId>
  <artifactId>lombok</artifactId>
  <optional>true</optional>
</dependency>
```

重载 IDE 项目并启用 annotation processing，然后使用：

```java
import lombok.CustomLog;

@CustomLog
public class OrderService {
}
```

## 5. 接入业务日志和用户 ID

复制[业务日志目录、身份和审计模板](04g-business-catalog-and-lombok.md)。业务事件使用
应用自己的 `LogEventName`，公共字段使用 `CommonLogField`，用户身份通过一个
`UniLogIdentityProvider` Bean 接入。

## 6. 启动验证

```bash
./mvnw -q dependency:tree \
  -Dincludes=ch.qos.logback:*,org.apache.logging.log4j:*,org.slf4j:*
./mvnw spring-boot:run
```

确认只有 Logback 后端；请求一次业务接口后，application 与 access 事件应共享
`request.id`，认证请求还应包含稳定的 `user.id`。
