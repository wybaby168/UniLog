# Spring Boot 3.5 + Log4j2 接入

本页只适用于 Java 17+、Spring Boot 3.5 和 Log4j2。完整可运行工程位于
`examples/java17-log4j2-demo`。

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
```

从每个 Spring Boot Starter 排除默认 Logback，再增加 UniLog Log4j2 Starter：

```xml
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-web</artifactId>
  <exclusions>
    <exclusion>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-logging</artifactId>
    </exclusion>
  </exclusions>
</dependency>

<dependency>
  <groupId>dev.flyfish</groupId>
  <artifactId>unilog-spring-boot3-starter-log4j2</artifactId>
</dependency>
```

## 2. Gradle：修改根目录 `build.gradle`

```groovy
configurations.configureEach {
    exclude group: "org.springframework.boot", module: "spring-boot-starter-logging"
}

dependencies {
    implementation platform("dev.flyfish:unilog-bom:2.2.1")
    implementation "dev.flyfish:unilog-spring-boot3-starter-log4j2"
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

```text
order-service/
├── lombok.config
├── pom.xml
└── src/main/
    ├── java/
    └── resources/application.yml
```

`lombok.config`：

```properties
config.stopBubbling = true
lombok.log.custom.declaration = dev.flyfish.unilog.api.StructuredLogger dev.flyfish.unilog.api.UniLogs.getLogger(TYPE)(TOPIC)
```

Maven 增加可选 Lombok 依赖后，类上使用 `lombok.CustomLog`。此配置只生成
`StructuredLogger log` 字段，不改变 Log4j2 后端选择。

## 5. 接入业务代码

按[业务日志目录、身份和审计模板](04g-business-catalog-and-lombok.md)集中事件名、字段名
和错误码；只有具体审计事件显式选择请求、响应快照。

## 6. 启动验证

```bash
./mvnw -q dependency:tree \
  -Dincludes=ch.qos.logback:*,org.apache.logging.log4j:*,org.slf4j:*
./mvnw spring-boot:run
```

依赖树不得含 `logback-classic`。请求业务接口后检查单行 JSON、`request.id`、
`event.dataset` 和认证用户的 `user.id`。
