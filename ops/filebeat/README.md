# Filebeat reference

The template parses one JSON object per line, expands dotted ECS keys, converts duration/status types, and routes the three file channels to separate data-stream names. Install the supplied Elastic pipeline/template/ILM before starting ingestion. Store API keys in the Filebeat keystore; never put them in this YAML.

For Kubernetes stdout, use the platform's container-log integration and decode the JSON inside the runtime `message/log` envelope. Do not also enable file mode for the same pod.
