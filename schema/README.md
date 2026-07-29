# Schema contract

`unified-logging-event.schema.json` checks the common envelope. `field-registry.csv` is the authoritative company field-registration seed. Samples intentionally contain no production data.

Validate samples or generated logs:

```bash
python3 tools/validate-ndjson.py --schema schema/unified-logging-event.schema.json schema/samples/*.ndjson
```

The schema permits numeric access fields as either native numbers or digit strings because the shared Java 8/17 API transports MDC values as strings; centralized ingestion must normalize them before indexing.
