# Contributing

Changes must preserve both compatibility lines, the ECS field contract, and the fail-open/fail-closed semantics documented by each adapter.

## Required workflow

1. Add or modify structured fields in `schema/field-registry.csv` first, then update the JSON Schema, samples, encoders, mappings, and documentation.
2. Keep `unilog-core`, `unilog-logback-support`, and `unilog-log4j2-support` Java 8 compatible.
3. Keep `unilog-core` independent from Spring, Servlet, Logback, and Log4j2.
4. Mirror Servlet behavior in Boot 2 (`javax.servlet`) and Boot 3/4 (`jakarta.servlet`).
5. Use packages under `dev.flyfish.unilog`, explicit imports, no wildcard imports, and no inline fully qualified class names in Java statements.
6. Add focused unit or offline contract tests for every behavior change.
7. Run `bash scripts/verify-distribution.sh`, the Java 8 build, the Java 17+ build, dependency-tree checks, and the relevant example smoke tests.
8. Explain compatibility, security, operational, and rollback impact in the pull request.

Breaking field or type changes require a schema-major proposal, a query compatibility plan, and a migration window. Never commit credentials, production log samples, private keys, tokens, or real personal information.
