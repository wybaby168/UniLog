#!/usr/bin/env python3
"""Dependency-free minimum Java logging policy scanner for CI fallback use."""
from __future__ import annotations

import argparse
import re
import sys
from dataclasses import dataclass
from pathlib import Path
from typing import Iterable

@dataclass(frozen=True)
class Rule:
    rule_id: str
    severity: str
    pattern: re.Pattern[str]
    message: str

RULES = (
    Rule("no-system-out", "ERROR", re.compile(r"\bSystem\.(?:out|err)\."), "use the unified logger"),
    Rule("no-print-stack-trace", "ERROR", re.compile(r"\.printStackTrace\s*\("), "log once at a handling boundary"),
    Rule("no-direct-logback", "ERROR", re.compile(r"^\s*import\s+ch\.qos\.logback\.", re.M), "business code must not import Logback"),
    Rule("no-direct-log4j2", "ERROR", re.compile(r"^\s*import\s+org\.apache\.logging\.log4j\.", re.M), "business code must use SLF4J/unified API"),
    Rule("secret-near-log", "ERROR", re.compile(
        r"(?is)(?:log|logger)\.(?:trace|debug|info|warn|error)\s*\([^;]{0,600}"
        r"(?:password|passwd|authorization|access[_-]?token|refresh[_-]?token|cookie|api[_-]?key|secret|private[_-]?key)"
    ), "possible secret-bearing value near a log call"),
    Rule("request-body-near-log", "WARNING", re.compile(
        r"(?is)(?:log|logger)\.(?:trace|debug|info|warn|error)\s*\([^;]{0,600}"
        r"(?:requestBody|responseBody|getInputStream|getReader)"
    ), "do not log complete HTTP bodies"),
    Rule("concatenated-log", "WARNING", re.compile(
        r"(?m)(?:log|logger)\.(?:trace|debug|info|warn|error)\s*\([^\n;]*\+[^\n;]*\)"
    ), "prefer stable event names and structured fields over concatenation"),
)


def java_files(paths: Iterable[str], excludes: tuple[str, ...]) -> Iterable[Path]:
    for raw in paths:
        path = Path(raw)
        candidates = path.rglob("*.java") if path.is_dir() else (path,)
        for candidate in candidates:
            text = candidate.as_posix()
            if candidate.is_file() and not any(pattern in text for pattern in excludes):
                yield candidate


def line_number(text: str, offset: int) -> int:
    return text.count("\n", 0, offset) + 1


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("paths", nargs="+", help="Java files or directories")
    parser.add_argument("--exclude", action="append", default=["/target/"], help="substring to exclude")
    parser.add_argument("--fail-on", choices=("warning", "error"), default="error")
    args = parser.parse_args()

    findings: list[tuple[str, str, Path, int, str]] = []
    for path in java_files(args.paths, tuple(args.exclude)):
        try:
            text = path.read_text(encoding="utf-8")
        except (OSError, UnicodeError) as exc:
            print(f"ERROR cannot read {path}: {exc}", file=sys.stderr)
            return 2
        for rule in RULES:
            for match in rule.pattern.finditer(text):
                findings.append((rule.severity, rule.rule_id, path, line_number(text, match.start()), rule.message))

    for severity, rule_id, path, line, message in findings:
        print(f"{severity} {rule_id} {path}:{line}: {message}")
    threshold = {"warning": 1, "error": 2}[args.fail_on]
    failed = any({"WARNING": 1, "ERROR": 2}[severity] >= threshold for severity, *_ in findings)
    print(f"findings={len(findings)} status={'FAILED' if failed else 'OK'}")
    return 1 if failed else 0


if __name__ == "__main__":
    raise SystemExit(main())
