# Spring Boot 4.1 + Log4j2 接入

本页只适用于 Java 17+、Spring Boot 4.1 和 Log4j2。完整可运行工程位于
`examples/java17-boot4-log4j2-demo`。

## 1. Maven：修改根目录 `pom.xml`

```xml
<dependencyManagement>
  <dependencies>
    <dependency>
      <groupId>dev.flyfish</groupId>
      <artifactId>unilog-bom</artifactId>
      <version>2.2.0</version>
      <type>pom</type>
      <scope>import</scope>
    </dependency>
  </dependencies>
</dependencyManagement>
```

Spring Boot 4 Web MVC Starter 名称是 `spring-boot-starter-webmvc`。排除其默认 Logback：

```xml
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-webmvc</artifactId>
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

Starter 名称中的 `boot3` 代表 Jakarta Servlet 兼容线，也用于 Spring Boot 4。

## 2. Gradle：修改根目录 `build.gradle`

```groovy
configurations.configureEach {
    exclude group: "org.springframework.boot", module: "spring-boot-starter-logging"
}

dependencies {
    implementation platform("dev.flyfish:unilog-bom:2.2.0")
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

```properties
config.stopBubbling = true
lombok.log.custom.declaration = dev.flyfish.unilog.api.StructuredLogger dev.flyfish.unilog.api.UniLogs.getLogger(TYPE)(TOPIC)
```

增加 `org.projectlombok:lombok` 可选依赖并开启 annotation processing 后，类上使用
`lombok.CustomLog`。

## 5. 接入业务代码

按[业务日志目录、身份和审计模板](04g-business-catalog-and-lombok.md)集中事件名、字段名
和错误码，接入 `UniLogIdentityProvider`，只在具体审计事件选择业务快照。

## 6. 启动验证

```bash
./mvnw -q dependency:tree \
  -Dincludes=ch.qos.logback:*,org.apache.logging.log4j:*,org.slf4j:*
./mvnw spring-boot:run
```

依赖树不得出现 `logback-classic`，必须只有一个 Log4j2 SLF4J 实现。检查生产输出为
单行 JSON，认证请求包含稳定 `user.id`。
