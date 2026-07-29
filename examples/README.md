# 示例工程

| 模块 | Java | Spring Boot | 后端 | 默认端口 |
|---|---:|---:|---|---:|
| java8-logback-demo | 8 | 2.7.18 | Logback | 8081 |
| java8-log4j2-demo | 8 | 2.7.18 | Log4j2 | 8082 |
| java17-logback-demo | 17 | 3.5.16 | Logback | 8083 |
| java17-log4j2-demo | 17 | 3.5.16 | Log4j2 | 8084 |
| java17-boot4-logback-demo | 17 | 4.1.0 | Logback | 8085 |
| java17-boot4-log4j2-demo | 17 | 4.1.0 | Log4j2 | 8086 |

启动任一模块后执行：

```bash
curl -X POST http://localhost:8081/demo/orders/O-1001
curl -X POST http://localhost:8081/demo/orders/O-1001/fail
curl -X POST http://localhost:8081/demo/permissions/U-1001
curl http://localhost:8081/demo/async/O-1002
```

将 `LOG_MODE` 设置为 `console` 可检查 ECS JSON，设置为 `file` 可检查滚动文件。
