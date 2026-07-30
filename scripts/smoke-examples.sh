#!/usr/bin/env bash
# Starts every reference application and validates health and structured log output.
set -euo pipefail
ROOT=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)
cd "$ROOT"

: "${JAVA17_HOME:=${JAVA_HOME:-}}"
JAVA17=${JAVA17_HOME:+$JAVA17_HOME/bin/java}
JAVA17=${JAVA17:-$(command -v java)}
JAVA8=${JAVA8_HOME:+$JAVA8_HOME/bin/java}
if [[ -z "${JAVA8:-}" || ! -x "$JAVA8" ]]; then
  echo "JAVA8_HOME is required for the two Java 8 runtime smoke tests." >&2
  exit 2
fi
if [[ ! -x "$JAVA17" ]]; then
  echo "JAVA17_HOME or a Java 17+ java on PATH is required." >&2
  exit 2
fi
java_major() {
  "$1" -version 2>&1 | awk -F[\".] '/version/ {print ($2=="1" ? $3 : $2); exit}'
}
if [[ "$(java_major "$JAVA8")" != "8" ]]; then
  echo "JAVA8_HOME does not point to Java 8." >&2
  exit 2
fi
if (( $(java_major "$JAVA17") < 17 )); then
  echo "JAVA17_HOME does not point to Java 17+." >&2
  exit 2
fi

./mvnw -B -ntp -DskipTests package
TMP=$(mktemp -d)
trap 'jobs -pr | xargs -r kill 2>/dev/null || true; rm -rf "$TMP"' EXIT

run_demo() {
  local module=$1 port=$2 java_cmd=$3
  local jar
  jar=$(find "examples/$module/target" -maxdepth 1 -type f -name '*.jar' ! -name '*.original' | head -1)
  [[ -n "$jar" ]] || { echo "No runnable JAR for $module" >&2; return 1; }
  local out="$TMP/$module.ndjson"
  "$java_cmd" -jar "$jar" --flyfish.unilog.mode=console >"$out" 2>&1 &
  local pid=$!
  local ready=0
  for _ in $(seq 1 90); do
    if curl -fsS "http://127.0.0.1:$port/actuator/health" >/dev/null 2>&1; then ready=1; break; fi
    if ! kill -0 "$pid" 2>/dev/null; then break; fi
    sleep 1
  done
  if [[ "$ready" != 1 ]]; then
    cat "$out" >&2
    kill "$pid" 2>/dev/null || true
    wait "$pid" 2>/dev/null || true
    return 1
  fi
  curl -fsS -X POST "http://127.0.0.1:$port/demo/orders/smoke" >/dev/null
  curl -fsS "http://127.0.0.1:$port/demo/async/smoke" >/dev/null
  curl -fsS -X POST "http://127.0.0.1:$port/demo/permissions/smoke-user" >/dev/null
  local failure_status
  failure_status=$(curl -sS -X POST -o /dev/null -w '%{http_code}' \
    "http://127.0.0.1:$port/demo/orders/smoke/fail")
  if [[ "$failure_status" != "500" ]]; then
    echo "$module failure endpoint returned HTTP $failure_status, expected 500" >&2
    return 1
  fi
  kill "$pid" 2>/dev/null || true
  wait "$pid" 2>/dev/null || true
  python3 - "$out" <<'PY'
import json,re,sys
p=sys.argv[1]; seen=0; audit_seen=0
for n,line in enumerate(open(p,encoding='utf-8'),1):
    line=line.strip()
    if not line: continue
    try: obj=json.loads(line)
    except Exception as e: raise SystemExit(f'{p}:{n}: not JSON: {e}: {line[:200]}')
    if obj.get('unilog.schema_version')=='1.0':
        seen+=1
        if str(obj.get('event.dataset','')).endswith('.audit'):
            required=(
                'event.id','event.created','event.action','event.outcome',
                'audit.actor.type','audit.actor.id','audit.description',
            )
            missing=[key for key in required if obj.get(key) in (None,'')]
            if missing:
                raise SystemExit(f'{p}:{n}: audit event missing {missing}')
            if obj['event.outcome'] not in ('success','failure'):
                raise SystemExit(f'{p}:{n}: invalid audit outcome {obj["event.outcome"]!r}')
            session=obj.get('session.reference')
            if session is not None and not re.fullmatch(r'sha256:[0-9a-f]{64}',str(session)):
                raise SystemExit(f'{p}:{n}: unsafe session reference')
            audit_seen+=1
if not seen: raise SystemExit(f'{p}: no unified JSON events')
if not audit_seen: raise SystemExit(f'{p}: no compliant audit event')
print(f'OK {p} unified_events={seen} audit_events={audit_seen}')
PY
}

run_demo java8-logback-demo 8081 "$JAVA8"
run_demo java8-log4j2-demo 8082 "$JAVA8"
run_demo java17-logback-demo 8083 "$JAVA17"
run_demo java17-log4j2-demo 8084 "$JAVA17"
run_demo java17-boot4-logback-demo 8085 "$JAVA17"
run_demo java17-boot4-log4j2-demo 8086 "$JAVA17"
