# 文件注释与文档策略

## 1. 原则

注释用于解释职责、约束、原因和安全边界，不重复代码字面行为。所有可安全承载注释的源文件和配置文件都应包含文件级用途说明；公共 Java API 还必须说明参数、返回值、异常和线程语义。

## 2. 必须具备的说明

- Java：SPDX 许可证头、顶层类型 Javadoc、生产包 `package-info.java`。
- Maven POM：XML 声明后的模块用途注释，并提供清晰的 `name`/`description`。
- Shell/Python：可移植 shebang 和文件用途说明；Python 还需模块 docstring。
- YAML、Gradle、Fluent Bit、systemd、CI：首部用途注释。
- Logback/Log4j2 XML：XML 声明后的模式和后端说明。
- Markdown：标题即文档用途，不追加无意义的“本文件用于……”模板句。

## 3. 不允许普通注释的格式

标准 JSON、NDJSON、CSV、Java Service Provider 文件、Spring `AutoConfiguration.imports` 等格式不支持或不应嵌入自由注释。此类文件通过以下方式说明：

1. JSON Schema 的 `title`、`description` 和字段描述；
2. 同目录 README 或专题文档；
3. 文件名、目录名和字段注册表；
4. 自动校验器和验收样例。

不得为了满足形式要求写入会破坏标准解析器的伪注释字段。

## 4. 自动门禁

`tools/validate-file-documentation.py` 检查所有可注释文件。新增文件若属于特殊机器协议，应先在本策略中记录原因，再调整门禁，禁止直接加入静默忽略列表。
