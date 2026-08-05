# Spring Boot 4.1 + Logback 接入

本页只适用于 Java 17+、Spring Boot 4.1 和 Logback。完整可运行工程位于
`examples/java17-boot4-logback-demo`。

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

Starter 名称中的 `boot3` 表示 Jakarta Servlet 兼容线；该兼容线同时支持 Spring Boot 4，
不是让项目降级到 Boot 3。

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

`lombok.config` 与 `pom.xml` 同级：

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

构建中增加 `org.projectlombok:lombok` 可选依赖，IDE 开启 annotation processing，
类上使用 `lombok.CustomLog`。

## 5. 接入业务日志和审计

复制[业务日志目录、身份和审计模板](04g-business-catalog-and-lombok.md)。公共审计动作优先
使用 `StandardAuditAction`；业务事件、业务字段和错误码放进应用自己的目录。

## 6. 启动验证

```bash
./mvnw -q dependency:tree \
  -Dincludes=ch.qos.logback:*,org.apache.logging.log4j:*,org.slf4j:*
./mvnw spring-boot:run
```

确认只有 Logback；验证 application、access 和具体 audit 事件可以通过
`request.id`、`trace.id` 与稳定 `user.id` 关联。
