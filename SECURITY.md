# Security Policy

## Supported versions

Security fixes are provided for the latest released minor version. Older versions may be asked to
upgrade before a fix is backported.

## Reporting a vulnerability

Do not disclose suspected secret leakage, authentication bypasses, log-forging vulnerabilities, or
other security issues in a public GitHub Issue.

Use the repository's **Security → Report a vulnerability** flow to open a private report. Include:

- the affected module and version;
- a minimal reproduction or proof of concept;
- the expected and actual behavior;
- the security impact and required preconditions;
- whether credentials, personal data, or production logs may have been exposed.

Maintainers will acknowledge a complete report, investigate it privately, and coordinate a fix and
disclosure. Do not include real credentials or production personal data in the report.

## Scope

UniLog provides preventive controls, not a guarantee that arbitrary exception messages or
application-supplied text are free of sensitive data. Applications remain responsible for data
classification and for never placing credentials or regulated payloads in log arguments.
