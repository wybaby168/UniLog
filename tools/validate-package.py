#!/usr/bin/env python3
"""Offline structural and policy validation for the unified logging source distribution."""
from __future__ import annotations

import argparse
import csv
import json
import sys
import xml.etree.ElementTree as ET
from pathlib import Path
from typing import Callable

REQUIRED_MODULES = {
    "unified-logging-core",
    "unified-logging-spring-boot2-autoconfigure",
    "unified-logging-spring-boot3-autoconfigure",
    "unified-logging-spring-boot2-starter-logback",
    "unified-logging-spring-boot2-starter-log4j2",
    "unified-logging-spring-boot3-starter-logback",
    "unified-logging-spring-boot3-starter-log4j2",
    "unified-logging-bom",
    "examples",
}
EXCLUDED_SCAN_DIRS = {".git", "target", "__pycache__"}

class Checks:
    def __init__(self) -> None:
        self.passed: list[str] = []
        self.failed: list[str] = []

    def check(self, name: str, condition: bool, detail: str = "") -> None:
        if condition:
            self.passed.append(name)
        else:
            self.failed.append(f"{name}{': ' + detail if detail else ''}")

    def run(self, name: str, action: Callable[[], None]) -> None:
        try:
            action()
        except Exception as exc:  # validation must report every category
            self.failed.append(f"{name}: {exc}")
        else:
            self.passed.append(name)


def text(path: Path) -> str:
    return path.read_text(encoding="utf-8")


def parse_root_modules(root: Path) -> set[str]:
    tree = ET.parse(root / "pom.xml")
    ns = {"m": "http://maven.apache.org/POM/4.0.0"}
    return {node.text.strip() for node in tree.findall("m:modules/m:module", ns) if node.text}


def source_files(root: Path, pattern: str) -> list[Path]:
    """Return source-distribution files while excluding generated build output."""
    return sorted(
        path for path in root.rglob(pattern)
        if not EXCLUDED_SCAN_DIRS.intersection(path.relative_to(root).parts)
    )


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("root", nargs="?", default=".")
    args = parser.parse_args()
    root = Path(args.root).resolve()
    checks = Checks()

    required_files = [
        "README.md", "pom.xml", "LICENSE", "SECURITY.md", "VALIDATION_REPORT.md",
        "schema/unified-logging-event.schema.json", "schema/field-registry.csv",
        "tools/validate-ndjson.py", "tools/scan-sensitive-logging.py",
        "scripts/build-all.sh", "scripts/smoke-examples.sh",
        "ops/elastic/ilm-186-days.json", "ops/opensearch/ism-186-days.json",
        ".github/workflows/ci.yml",
    ]
    missing = [rel for rel in required_files if not (root / rel).is_file()]
    checks.check("required files", not missing, ", ".join(missing))

    try:
        modules = parse_root_modules(root)
        checks.check("root Maven modules", REQUIRED_MODULES <= modules,
                     f"missing={sorted(REQUIRED_MODULES - modules)}")
    except Exception as exc:
        checks.failed.append(f"root Maven modules: {exc}")

    xml_files = source_files(root, "*.xml")
    for path in xml_files:
        checks.run(f"XML {path.relative_to(root)}", lambda p=path: ET.parse(p))
    for path in source_files(root, "*.json"):
        checks.run(f"JSON {path.relative_to(root)}", lambda p=path: json.loads(text(p)))
    try:
        import yaml  # type: ignore
    except ImportError:
        pass
    else:
        for path in source_files(root, "*.yml") + source_files(root, "*.yaml"):
            checks.run(f"YAML {path.relative_to(root)}", lambda p=path: yaml.safe_load(text(p)))

    configs = root / "unified-logging-core/src/main/resources/unified-logging"
    logback = [configs / "logback" / f"{mode}.xml" for mode in ("local", "console", "file", "both")]
    log4j2 = [configs / "log4j2" / f"{mode}.xml" for mode in ("local", "console", "file", "both")]
    checks.check("eight backend configurations", all(p.is_file() for p in logback + log4j2))

    for mode in ("file", "both"):
        lb = text(configs / "logback" / f"{mode}.xml")
        required = ("SizeAndTimeBasedRollingPolicy", ".json.gz", "<maxHistory>${RETENTION_DAYS}</maxHistory>",
                    "<totalSizeCap>", "<cleanHistoryOnStart>true</cleanHistoryOnStart>",
                    "<discardingThreshold>0</discardingThreshold>", "<neverBlock>false</neverBlock>",
                    '<appender name="AUDIT_FILE"', "<immediateFlush>true</immediateFlush>", "UTC")
        checks.check(f"Logback {mode} rolling/reliability", all(token in lb for token in required))

        l4 = text(configs / "log4j2" / f"{mode}.xml")
        required4 = ("RollingRandomAccessFile", ".json.gz", "TimeBasedTriggeringPolicy",
                     "SizeBasedTriggeringPolicy", "IfLastModified", "IfAccumulatedFileSize",
                     'blocking="true"', 'name="AUDIT_FILE"', 'immediateFlush="true"', "{UTC}")
        checks.check(f"Log4j2 {mode} rolling/reliability", all(token in l4 for token in required4))

    all_prod = "\n".join(text(p) for p in [configs / b / m for b in ("logback", "log4j2") for m in ("console.xml", "file.xml", "both.xml")])
    checks.check("three ECS datasets", all(suffix in all_prod for suffix in (".application", ".access", ".audit")))
    checks.check("schema version emitted", "application.logging.schema_version" in all_prod)

    core_java = "\n".join(text(p) for p in (root / "unified-logging-core/src/main/java").rglob("*.java"))
    checks.check("core backend-neutral", all(token not in core_java for token in
                 ("import ch.qos.logback", "import org.apache.logging.log4j", "import javax.servlet", "import jakarta.servlet")))
    checks.check("core avoids newer Java syntax", " record " not in core_java and "sealed " not in core_java)

    boot2_java = "\n".join(text(p) for p in (root / "unified-logging-spring-boot2-autoconfigure/src/main/java").rglob("*.java"))
    boot3_java = "\n".join(text(p) for p in (root / "unified-logging-spring-boot3-autoconfigure/src/main/java").rglob("*.java"))
    checks.check("Boot 2 uses javax", "javax.servlet" in boot2_java and "jakarta.servlet" not in boot2_java)
    checks.check("Boot 3/4 uses jakarta", "jakarta.servlet" in boot3_java and "javax.servlet" not in boot3_java)

    parent = text(root / "pom.xml")
    checks.check("version baselines", all(token in parent for token in
                 ("<spring-boot2.version>2.7.18", "<spring-boot3.version>3.5.16", "<spring-boot4.version>4.1.0", "<ecs-logging.version>1.8.0")))
    checks.check("no duplicate global JPMS module name", "Automatic-Module-Name" not in parent)

    for name in ("java8-log4j2-demo", "java17-log4j2-demo", "java17-boot4-log4j2-demo"):
        pom = text(root / "examples" / name / "pom.xml")
        checks.check(f"{name} excludes default Logback", pom.count("spring-boot-starter-logging") >= 2)

    ilm = json.loads(text(root / "ops/elastic/ilm-186-days.json"))
    ism = json.loads(text(root / "ops/opensearch/ism-186-days.json"))
    checks.check("Elasticsearch 186-day delete", ilm["policy"]["phases"]["delete"]["min_age"] == "186d")
    ism_text = json.dumps(ism)
    checks.check("OpenSearch 186-day delete", '"min_index_age": "186d"' in ism_text)

    try:
        with (root / "schema/field-registry.csv").open(encoding="utf-8", newline="") as handle:
            rows = list(csv.DictReader(handle))
        fields = {row["field"] for row in rows}
        checks.check("field registry common envelope", {"@timestamp", "event.dataset", "request.id", "error.code"} <= fields)
    except Exception as exc:
        checks.failed.append(f"field registry: {exc}")

    try:
        import jsonschema  # type: ignore
        schema = json.loads(text(root / "schema/unified-logging-event.schema.json"))
        validator = jsonschema.Draft202012Validator(schema)
        count = 0
        for sample in sorted((root / "schema/samples").glob("*.ndjson")):
            for line in text(sample).splitlines():
                if line.strip():
                    validator.validate(json.loads(line))
                    count += 1
        checks.check("schema samples", count >= 3)
    except Exception as exc:
        checks.failed.append(f"schema samples: {exc}")

    for name in checks.passed:
        print(f"PASS {name}")
    for failure in checks.failed:
        print(f"FAIL {failure}", file=sys.stderr)
    print(f"SUMMARY pass={len(checks.passed)} fail={len(checks.failed)}")
    return 1 if checks.failed else 0


if __name__ == "__main__":
    raise SystemExit(main())
