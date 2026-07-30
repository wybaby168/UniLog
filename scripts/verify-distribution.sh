#!/usr/bin/env bash
# Runs all offline architecture, documentation, schema, security, and bytecode gates.
set -euo pipefail
ROOT=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)
cd "$ROOT"
python3 -m py_compile tools/*.py
python3 tools/check-architecture.py
python3 tools/validate-file-documentation.py
python3 tools/validate-package.py .
python3 tools/validate-ndjson.py --schema schema/unilog-event.schema.json schema/samples
python3 tools/scan-sensitive-logging.py examples --fail-on error
if command -v javac >/dev/null 2>&1; then
  tools/static-compatibility-compile.sh
fi
echo "Offline distribution verification passed."
