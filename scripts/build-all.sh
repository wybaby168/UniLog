#!/usr/bin/env bash
# Runs the complete Maven reactor verification for every UniLog module and example.
set -euo pipefail
ROOT=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)
cd "$ROOT"
python3 tools/validate-package.py .
./mvnw -B -ntp clean verify "$@"
