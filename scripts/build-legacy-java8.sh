#!/usr/bin/env bash
# Verifies Java 8 core, Spring Boot 2.7 adapters, starters, and executable examples.
set -euo pipefail
ROOT=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)
cd "$ROOT"
MAJOR=$(java -version 2>&1 | awk -F[\".] '/version/ {print ($2=="1" ? $3 : $2); exit}')
if [[ "$MAJOR" != "8" ]]; then
  echo "This gate must run with a real Java 8 runtime; detected Java $MAJOR" >&2
  exit 2
fi
MODULES="unilog-core,unilog-spring-boot2-autoconfigure,unilog-spring-boot2-starter-logback,unilog-spring-boot2-starter-log4j2,examples/java8-logback-demo,examples/java8-log4j2-demo"
./mvnw -B -ntp -pl "$MODULES" -am clean verify "$@"
