# Spring Boot 2.7 + Log4j2 接入

本页只适用于 Java 8、Spring Boot 2.7 和 Log4j2。完整可运行工程位于
`examples/java8-log4j2-demo`。

## 1. Maven：修改根目录 `pom.xml`

导入 BOM：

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

从每个会传递默认日志的 Spring Boot Starter 排除 Logback。例如：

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
  <artifactId>unilog-spring-boot2-starter-log4j2</artifactId>
</dependency>
```

## 2. Gradle：修改根目录 `build.gradle`

```groovy
configurations.configureEach {
    exclude group: "org.springframework.boot", module: "spring-boot-starter-logging"
}

dependencies {
    implementation platform("dev.flyfish:unilog-bom:2.2.0")
    implementation "dev.flyfish:unilog-spring-boot2-starter-log4j2"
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

## 4. 可选：在项目根目录启用 Lombok

位置必须与 `pom.xml` 或 `build.gradle` 同级：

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

Maven 增加：

```xml
<dependency>
  <groupId>org.projectlombok</groupId>
  <artifactId>lombok</artifactId>
  <optional>true</optional>
</dependency>
```

类上使用 `import lombok.CustomLog;` 和 `@CustomLog`。不使用 Lombok 时注入
`StructuredLoggerFactory`。

## 5. 建立统一业务目录

按[业务日志目录模板](04g-business-catalog-and-lombok.md)集中维护事件、字段和错误码；
具体审计优先使用 `StandardAuditAction`、`AuditActorType`、`AuditCategory` 和
`AuditType`，避免硬编码。

## 6. 启动前检查

```bash
./mvnw -q dependency:tree \
  -Dincludes=ch.qos.logback:*,org.apache.logging.log4j:*,org.slf4j:*
./mvnw spring-boot:run
```

依赖树中不得出现 `logback-classic`，必须存在唯一 Log4j2 SLF4J 实现。`console`
模式下检查每一行都是完整 JSON。
