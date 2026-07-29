#!/usr/bin/env python3
"""Validate newline-delimited JSON logs and the common unified logging envelope."""
from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path
from typing import Any, Dict, Iterable, Optional

REQUIRED = (
    "@timestamp", "log.level", "log.logger", "message", "service.name",
    "service.version", "service.environment", "service.node.name",
    "event.dataset", "application.logging.schema_version",
)


def load_schema(path: Optional[Path]) -> Optional[Dict[str, Any]]:
    if path is None:
        return None
    return json.loads(path.read_text(encoding="utf-8"))


def iter_files(values: Iterable[str]) -> Iterable[Path]:
    for value in values:
        path = Path(value)
        if path.is_dir():
            yield from sorted(path.rglob("*.ndjson"))
        else:
            yield path


def validate_record(record: Any, source: str, schema: Optional[Dict[str, Any]]) -> list[str]:
    errors: list[str] = []
    if not isinstance(record, dict):
        return [f"{source}: record must be a JSON object"]
    for field in REQUIRED:
        if field not in record or record[field] is None or record[field] == "":
            errors.append(f"{source}: missing required field {field}")
    dataset = record.get("event.dataset")
    if isinstance(dataset, str) and not dataset.endswith((".application", ".access", ".audit")):
        errors.append(f"{source}: unsupported event.dataset {dataset!r}")
    if record.get("application.logging.schema_version") != "1.0":
        errors.append(f"{source}: schema version must be '1.0'")

    if schema is not None:
        try:
            import jsonschema  # type: ignore
        except ImportError:
            errors.append(f"{source}: jsonschema is required when --schema is used")
        else:
            try:
                jsonschema.Draft202012Validator(schema).validate(record)
            except jsonschema.ValidationError as exc:
                location = ".".join(str(x) for x in exc.absolute_path)
                errors.append(f"{source}: schema error at {location or '<root>'}: {exc.message}")
    return errors


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("paths", nargs="+", help="NDJSON files or directories")
    parser.add_argument("--schema", type=Path, help="JSON Schema for each record")
    parser.add_argument("--allow-empty", action="store_true")
    args = parser.parse_args()

    try:
        schema = load_schema(args.schema)
    except (OSError, json.JSONDecodeError) as exc:
        print(f"schema error: {exc}", file=sys.stderr)
        return 2

    total = 0
    failures: list[str] = []
    for path in iter_files(args.paths):
        if not path.is_file():
            failures.append(f"{path}: file not found")
            continue
        try:
            with path.open("r", encoding="utf-8") as handle:
                for line_no, raw in enumerate(handle, 1):
                    line = raw.rstrip("\n")
                    if not line.strip():
                        continue
                    total += 1
                    try:
                        record = json.loads(line)
                    except json.JSONDecodeError as exc:
                        failures.append(f"{path}:{line_no}: invalid JSON: {exc.msg}")
                        continue
                    failures.extend(validate_record(record, f"{path}:{line_no}", schema))
        except (OSError, UnicodeError) as exc:
            failures.append(f"{path}: {exc}")

    if total == 0 and not args.allow_empty:
        failures.append("no NDJSON records found")
    if failures:
        for failure in failures:
            print(f"ERROR {failure}", file=sys.stderr)
        print(f"FAILED records={total} errors={len(failures)}", file=sys.stderr)
        return 1
    print(f"OK records={total}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
