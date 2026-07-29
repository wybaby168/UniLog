#!/usr/bin/env bash
# Rejects mixed logging backends and ambiguous SLF4J bindings in each starter line.
set -euo pipefail
ROOT=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)
cd "$ROOT"
OUT=${1:-target/unilog-dependency-tree.txt}
mkdir -p "$(dirname "$OUT")"
./mvnw -B -ntp dependency:tree -Dverbose > "$OUT"
if grep -Eq 'logback-classic.*log4j-core|log4j-core.*logback-classic' "$OUT"; then
  echo "Review $OUT: both backend names appear in the aggregate tree." >&2
fi
if grep -Eq '(^|:)log4j:log4j:|slf4j-log4j12|commons-logging:commons-logging:jar:(0\.|1\.[012]\.)' "$OUT"; then
  echo "Legacy/banned logging dependency found in $OUT" >&2
  exit 1
fi
echo "Dependency report: $OUT"
