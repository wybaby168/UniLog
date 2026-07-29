# 存量项目迁移指南

## 1. 盘点

在变更前保存：依赖树、现有日志 XML、日志目录、采集配置、日均 GB、峰值 EPS、索引模板、告警、审计清单和敏感字段例外。

## 2. 依赖收敛

- Logback：保留 Spring Boot 默认后端，引入对应 Logback starter；
- Log4j2：从所有 Boot starter 排除 `spring-boot-starter-logging`，只保留 `spring-boot-starter-log4j2`；
- 移除 Log4j 1.x、`slf4j-log4j12`、重复桥接和直接后端 API；
- 执行 `mvn dependency:tree`，确认单 provider、单后端。

## 3. 渐进切换

1. 首先引入 starter，但保留现有 `logging.config`，`force-config=false`；
2. 把业务调用迁移到稳定事件名和结构化字段；
3. 接入访问日志并验证无重复；
4. 迁移审计事件；
5. 在测试环境切到统一配置；
6. 用 `both` 短时对比旧/新采集，但避免双重计费；
7. 生产切换后删除旧 XML、旧 logrotate 和重复采集。

## 4. Java 8 到 Java 17+

业务调用 API 位于 Java 8 字节码核心，迁移时通常只需把 starter 从 Boot2 线替换为 Boot3 线。Servlet 自定义扩展需从 `javax.servlet` 改为 `jakarta.servlet`。迁移后重新验证 MDC、异步、异常堆栈、依赖后端与 Boot 4 哨兵示例。

## 5. 回滚

- 保留上一版 BOM/starter；
- 先回滚应用，不删除新索引和字段；
- 确认不会同时采集两份；
- schema 类型冲突时新建版本化数据流，不在原字段上强改类型；
- 审计链路不得因回滚关闭。
