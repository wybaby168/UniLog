# Changelog

## 1.0.0 - 2026-07-29

- Initial enterprise release.
- Published as the UniLog open-source framework under Apache License 2.0.
- Java 8 / Spring Boot 2.7 and Java 17+ / Spring Boot 3.5 and 4.1 compatibility lines.
- Logback and Log4j2 starters with matching ECS JSON output.
- Structured application, access, and audit logging APIs.
- Six-month retention templates, operations examples, policy-as-code, and demo services.
- Added complete integration and configuration documentation.
- Fixed MDC test coverage to use a functional MDC backend.
- Added the Spring MVC compile contract required by automatic access logging.
- Guaranteed NDJSON stdout by disabling the Spring banner in production modes and encoding
  exception stack traces on one physical line.
