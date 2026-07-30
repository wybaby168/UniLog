# UniLog 1.x 到 2.x 迁移指南

2.x 是一次命名空间和模块边界标准化版本。日志字段合同仍保持 `unilog.schema_version=1.0`，但 Maven 坐标、Java 包、配置前缀、资源路径和运维模板发生了不兼容变更。

## 1. Maven 坐标

```text
旧：com.company.platform:unified-logging-*
新：dev.flyfish:unilog-*
```

建议先在父 POM 导入 `dev.flyfish:unilog-bom`，再删除业务项目中对子模块版本的单独声明。

## 2. Java 包名

```text
旧：com.company.platform.logging...
新：dev.flyfish.unilog...
```

常用业务 API 位于：

```java
import dev.flyfish.unilog.api.AuditEvent;
import dev.flyfish.unilog.api.AuditLogger;
import dev.flyfish.unilog.api.LogFields;
import dev.flyfish.unilog.api.LogOutcome;
import dev.flyfish.unilog.api.StructuredLogger;
import dev.flyfish.unilog.api.StructuredLoggerFactory;
```

迁移时禁止用 IDE 自动产生内联完全限定类名；应统一整理为显式 import。

## 3. Spring 配置前缀

```yaml
# 旧
company:
  logging:
    mode: console

# 新
flyfish:
  unilog:
    mode: console
```

环境变量同步改为 `FLYFISH_UNILOG_*`，例如：

```text
FLYFISH_UNILOG_MODE
FLYFISH_UNILOG_ENVIRONMENT
FLYFISH_UNILOG_FILE_BASE_DIR
FLYFISH_UNILOG_NODE_NAME
```

## 4. 日志配置资源

```text
旧：classpath:unified-logging/<backend>/<mode>.xml
新：classpath:unilog/<backend>/<mode>.xml
```

如果业务项目设置了 `logging.config`，默认不会被 UniLog 覆盖。迁移验收时应确认最终生效的配置文件，并按治理要求决定是否设置 `flyfish.unilog.force-config=true`。

## 5. 本地日志目录与采集模板

官方样例根目录改为 `/var/log/unilog`，Filebeat、Fluent Bit、systemd 和 Kubernetes 模板均使用 UniLog 命名。升级时应同步修改目录权限、采集游标数据库、索引模式和监控告警，避免新旧路径双写或重复采集。

## 6. 推荐迁移顺序

1. 在测试环境导入 BOM 和对应 Starter。
2. 批量迁移 Java import、配置前缀和环境变量。
3. 删除旧的 Logback/Log4j2 绑定和重复 ECS 依赖。
4. 执行 `bash scripts/check-dependency-tree.sh`，确认每个应用只有一个 SLF4J 后端。
5. 对 application、access、audit 各生成至少一条日志，校验字段类型、单行 NDJSON 和索引路由。
6. 并行观察一个完整滚动周期后停止旧采集路径。
7. 在生产发布前执行 Java 8、Java 17+ 和六示例门禁。

## 7. 回滚

回滚必须成组处理依赖、配置前缀和采集路径，不能只回滚应用 JAR。保留期内应避免对同一活动文件同时使用应用内滚动和 logrotate 重命名，以免出现句柄悬空或日志丢失。
