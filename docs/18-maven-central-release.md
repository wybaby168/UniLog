# Maven Central 发布指南

UniLog 使用 `dev.flyfish` 命名空间和 Central Publisher Portal 发布正式版本。本指南定义
可发布模块、签名身份、发布门禁和失败处理，避免把示例应用或未验证构件推入不可变仓库。

## 1. 正式发布内容

`2.2.1` 发布包含 11 个 Maven Central 组件：

| 组件 | 用途 |
|---|---|
| `unilog-parent` | 统一父 POM 与发布元数据 |
| `unilog-bom` | 业务应用统一版本入口 |
| `unilog-core` | 后端无关 API、上下文、安全与审计模型 |
| `unilog-logback-support` | Logback ECS 与安全 MDC 支持 |
| `unilog-log4j2-support` | Log4j2 ECS 与安全 MDC 支持 |
| `unilog-spring-boot2-autoconfigure` | Spring Boot 2.7 自动配置 |
| `unilog-spring-boot3-autoconfigure` | Spring Boot 3/4 自动配置 |
| `unilog-spring-boot2-starter-logback` | Boot 2 + Logback Starter |
| `unilog-spring-boot2-starter-log4j2` | Boot 2 + Log4j2 Starter |
| `unilog-spring-boot3-starter-logback` | Boot 3/4 + Logback Starter |
| `unilog-spring-boot3-starter-log4j2` | Boot 3/4 + Log4j2 Starter |

`unilog-examples` 和六个可执行 Demo 只用于源码验证，不是供业务依赖的库，Central 插件会按
artifactId 明确排除它们。

## 2. Central 必需合同

发布配置集中在根 `pom.xml` 的 `release` profile：

- 每个库组件附带 `-sources.jar` 和 `-javadoc.jar`；
- POM 包含项目名称、说明、官网、Apache 2.0、开发者与 SCM；
- POM、JAR、sources 和 Javadoc 全部使用 GPG 签名；
- Central 插件生成完整校验和，上传、验证、自动发布并等待 `published`；
- 发布签名固定为 `361C 52A3 F6B5 CA75 D8B7  9C08 44BF 9601 A5D2 26FA`。

私钥、口令和 Central 用户令牌只能放在本机密钥环、Maven `settings.xml` 或 GitHub
Actions Secret 中，禁止写入仓库。

## 3. 本地签名预检

以下命令执行正式构建、源码/Javadoc 生成和 GPG 签名，但不会进入 Maven 的 `deploy`
阶段，因此不会上传：

```bash
JAVA_HOME=/path/to/jdk21 \
  ./mvnw -B -ntp -Prelease clean verify
```

发布前至少检查：

```bash
unzip -l target/central-publishing/central-bundle.zip
gpg --verify unilog-core/target/unilog-core-2.2.1.jar.asc \
  unilog-core/target/unilog-core-2.2.1.jar
```

每个 JAR 组件都必须具有主 JAR、sources、Javadoc、POM 及对应签名。正式 `deploy`
阶段由 Central 插件组装 bundle，并按 artifactId 排除全部示例组件。

## 4. 正式发布

正式发布只能从与 POM 版本一致的 Git 标签运行。例如 `2.2.1` 必须使用 `v2.2.1`：

```bash
git tag -s v2.2.1 -m "UniLog 2.2.1"
git push origin v2.2.1
```

标签推送后，GitHub Actions 会自动启动 `Maven Central Release`。也可在故障恢复时从
Actions 页面以同一标签手工重跑。工作流会重新执行离线策略、JDK 8 Legacy 构建、
JDK 21 全量构建，然后使用受保护的 Secret 完成：

```bash
./mvnw -B -ntp -Prelease clean deploy
```

需要配置的仓库 Secret：

- `CENTRAL_USERNAME`
- `CENTRAL_PASSWORD`
- `GPG_PRIVATE_KEY`
- `GPG_PASSPHRASE`

Central 凭据对应 Maven server id `central`。发布命令会等待 Portal 返回 `published`，
任何上传、验证或发布失败都会使工作流失败。

## 5. 发布后验证

Portal 显示发布完成后，依次验证：

1. [UniLog BOM 2.2.1](https://central.sonatype.com/artifact/dev.flyfish/unilog-bom/2.2.1)
   与 10 个配套组件均可检索；
2. `repo1.maven.org` 中每个组件具有 POM、主 JAR、sources、Javadoc、签名与校验和；
3. 在空 Maven 本地仓库中导入 BOM，并分别解析四个 Starter；
4. 官网、README、Changelog 与 GitHub Release 均指向同一版本和标签；
5. 签名验证结果对应本文记录的指纹。

Maven Central 的正式坐标不可删除、覆盖或重新发布。若 `2.2.1` 存在问题，只能修复后发布
新的 `2.2.2`，不得尝试替换已经公开的文件。
