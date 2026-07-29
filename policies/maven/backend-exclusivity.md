# Single-backend dependency rule

Maven Enforcer cannot express “exactly one of Logback or Log4j2” with the built-in banned-dependencies rule alone. Enforce it in three layers:

1. company archetype/BOM chooses one starter;
2. `BackendDetector` fails startup if both or neither backend core is present;
3. CI inspects `mvn dependency:tree` for `logback-classic`, `log4j-core`, SLF4J providers and legacy bridges.

For Log4j2 applications, exclude `spring-boot-starter-logging` from every Boot starter that brings it transitively, including Actuator.
