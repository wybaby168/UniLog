# Logging policy as code

- `semgrep/java-logging.yml`: preferred source scanner.
- `maven/enforcer-snippet.xml`: dependency convergence and banned legacy logging libraries.
- `tools/scan-sensitive-logging.py`: dependency-free fallback scanner.

Apply these rules to business source roots. Framework adapter modules are the only approved locations for direct backend APIs/configuration. Start in reporting mode, tune documented false positives, then block new violations. Existing exceptions require owner and expiry.
