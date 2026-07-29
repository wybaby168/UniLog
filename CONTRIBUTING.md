# Contributing

Changes must preserve both compatibility lines and the schema contract.

1. Add or modify fields in `schema/field-registry.csv` first.
2. Keep `unified-logging-core` Java 8 compatible and backend-neutral.
3. Mirror Servlet-related behavior in Boot 2 (`javax`) and Boot 3/4 (`jakarta`).
4. Mirror output semantics in all Logback and Log4j2 modes.
5. Add tests and run `scripts/verify-distribution.sh`, the Java 8 gate, and the Java 17+ gate.
6. Breaking field/type changes require a schema-major proposal, migration period, and query compatibility plan.

Never commit credentials, production log samples, private keys, or real personal information.
