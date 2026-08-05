# Changelog

## Unreleased

## 2.2.1 - 2026-08-05

- Reworked `LOCAL` output into compact APP, HTTP, and AUDIT views with matching Logback and
  Log4j2 semantics, including HTTP status, millisecond duration, outcome, user, and request ID.
- Kept production ECS JSON unchanged and added backend-level regression tests for the real local
  configuration resources on Java 8 and newer runtimes.

## 2.2.0 - 2026-07-31

- Added type-safe `LogEventName`, `LogFieldName`, and `LogErrorCode` contracts while preserving
  every existing string-based logging overload.
- Added governed `CommonLogField`, `StandardAuditAction`, `AuditActorType`, `AuditCategory`, and
  `AuditType` catalogs for common integration and audit scenarios.
- Reworked all six runnable examples to keep business log identifiers in an application-owned
  catalog instead of repeating event, field, and error-code strings at call sites.
- Split the mixed integration guide into six framework/backend-specific runbooks plus a shared
  practical guide for root-level `lombok.config`, `@CustomLog`, stable user identity, and explicit
  business audit snapshots.

## 2.1.0 - 2026-07-31

- Added `UniLogIdentityProvider` with Spring Boot 2 and 3/4 Servlet auto-configuration so stable
  authenticated user IDs and governed business identity fields propagate into application and
  access logs after the security chain.
- Kept access logging metadata-only and added opt-in `AuditEvent.requestFields` /
  `responseFields` snapshots for specific business audit events.
- Applied namespace allowlisting, scalar-only serialization, cardinality limits, sensitive-key
  redaction, and immutable append-only delivery to explicit audit snapshots.
- Added Lombok `@CustomLog` integration through `UniLogs`, repository configuration, and a real
  annotation-processing compatibility test.
- Added identity filter ordering configuration, async/error redispatch support, trusted source-IP
  replacement, Boot 2/3 parity gates, schema samples, API references, and production integration
  documentation.

## 2.0.0 - 2026-07-30

- Standardized all Maven coordinates under `dev.flyfish` and all Java packages under `dev.flyfish.unilog`.
- Split the core, Logback, Log4j2, Spring Boot 2, and Spring Boot 3/4 adapter boundaries.
- Added governed MDC export for both logging backends instead of serializing arbitrary MDC content.
- Added trusted-proxy CIDR parsing, bounded forwarding chains, validated correlation identifiers, guarded custom request-ID strategies, and fail-open access publication.
- Separated request correlation from exactly-once access completion accounting for synchronous and asynchronous Servlet requests.
- Added architecture, file-documentation, dependency-tree, schema, sensitive-data, and Java bytecode compatibility gates.
- Added Java 8, Spring Boot 3.5, and Spring Boot 4.1 reference applications for both Logback and Log4j2.
- Standardized operational templates, configuration prefix, resource paths, service names, and six-month retention examples.
- Enforced traceable audit identity, occurrence time, actor, outcome, and controlled descriptions.
- Added safe authenticated user, trusted client-address, and one-way session correlation context for application and access logs.
- Added auto-configured append-only audit storage integration with immutable records and explicit failure propagation.

## 1.0.0 - 2026-07-29

- Initial enterprise release.
- Published as the UniLog open-source framework under Apache License 2.0.
- Added Java 8 / Spring Boot 2.7 and Java 17+ / Spring Boot 3.5 and 4.1 compatibility lines.
- Added Logback and Log4j2 starters with matching ECS JSON output.
- Added structured application, access, and audit logging APIs.
- Added six-month retention templates, operations examples, policy-as-code, and demo services.
- Added complete integration and configuration documentation.
- Fixed MDC test coverage to use a functional MDC backend.
- Added the Spring MVC compile contract required by automatic access logging.
- Guaranteed NDJSON stdout by disabling the Spring banner in production modes and encoding
  exception stack traces on one physical line.
