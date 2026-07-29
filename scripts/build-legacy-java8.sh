#!/usr/bin/env bash
set -euo pipefail
ROOT=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)
cd "$ROOT"
MAJOR=$(java -version 2>&1 | awk -F[\".] '/version/ {print ($2=="1" ? $3 : $2); exit}')
if [[ "$MAJOR" != "8" ]]; then
  echo "This gate must run with a real Java 8 runtime; detected Java $MAJOR" >&2
  exit 2
fi
MODULES="unified-logging-core,unified-logging-spring-boot2-autoconfigure,unified-logging-spring-boot2-starter-logback,unified-logging-spring-boot2-starter-log4j2,examples/java8-logback-demo,examples/java8-log4j2-demo"
./mvnw -B -ntp -pl "$MODULES" -am clean verify "$@"
