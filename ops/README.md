# Operations assets

These are reviewed starting points, not embedded credentials or a universal cluster topology.

- `filebeat`: file-mode NDJSON parsing and type conversion.
- `fluent-bit`: filesystem-buffered tail/parser baseline.
- `kubernetes`: stdout-mode application environment example.
- `systemd`: directory permissions and service environment example.
- `elastic`: 186-day ILM, normalization pipeline, component/index templates.
- `opensearch`: 186-day ISM and index template.

Install lifecycle and mapping assets before applications emit a new schema. Validate in a non-production cluster, including rollover/deletion simulation and least-privilege credentials.
