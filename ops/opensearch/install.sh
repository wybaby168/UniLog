#!/usr/bin/env bash
# Installs the UniLog lifecycle, ingest pipeline, and index template into OpenSearch.
set -euo pipefail
: "${OPENSEARCH_URL:?set OPENSEARCH_URL}"
: "${OPENSEARCH_USER:?set OPENSEARCH_USER}"
: "${OPENSEARCH_PASSWORD:?set OPENSEARCH_PASSWORD through a secret manager}"
ROOT=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
CURL=(curl --fail --silent --show-error -u "$OPENSEARCH_USER:$OPENSEARCH_PASSWORD" -H 'Content-Type: application/json')
"${CURL[@]}" -X PUT "$OPENSEARCH_URL/_plugins/_ism/policies/unilog-186d" --data-binary "@$ROOT/ism-186-days.json"
"${CURL[@]}" -X PUT "$OPENSEARCH_URL/_index_template/unilog" --data-binary "@$ROOT/index-template.json"
echo "OpenSearch unified logging assets installed."
