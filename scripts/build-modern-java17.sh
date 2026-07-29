#!/usr/bin/env bash
set -euo pipefail
ROOT=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)
cd "$ROOT"
MAJOR=$(java -version 2>&1 | awk -F[\".] '/version/ {print ($2=="1" ? $3 : $2); exit}')
if (( MAJOR < 17 )); then
  echo "Modern gate requires Java 17+; detected Java $MAJOR" >&2
  exit 2
fi
./mvnw -B -ntp clean verify "$@"
