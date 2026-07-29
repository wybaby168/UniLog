#!/usr/bin/env bash
set -euo pipefail
: "${ELASTICSEARCH_URL:?set ELASTICSEARCH_URL}"
: "${ELASTICSEARCH_API_KEY:?set ELASTICSEARCH_API_KEY}"
ROOT=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
CURL=(curl --fail --silent --show-error -H "Authorization: ApiKey $ELASTICSEARCH_API_KEY" -H 'Content-Type: application/json')
"${CURL[@]}" -X PUT "$ELASTICSEARCH_URL/_ilm/policy/unified-logging-186d" --data-binary "@$ROOT/ilm-186-days.json"
"${CURL[@]}" -X PUT "$ELASTICSEARCH_URL/_ingest/pipeline/unified-logging-normalize" --data-binary "@$ROOT/ingest-pipeline.json"
"${CURL[@]}" -X PUT "$ELASTICSEARCH_URL/_component_template/unified-logging-mappings" --data-binary "@$ROOT/component-template-mappings.json"
"${CURL[@]}" -X PUT "$ELASTICSEARCH_URL/_index_template/unified-logging" --data-binary "@$ROOT/index-template.json"
echo "Elastic unified logging assets installed."
