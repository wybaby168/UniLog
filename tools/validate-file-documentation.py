#!/usr/bin/env python3
"""Verify documentation headers for source and configuration files that support comments."""
from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SKIP_PARTS = {
    ".git",
    ".next",
    ".wrangler",
    "dist",
    "node_modules",
    "target",
    "__pycache__",
    ".idea",
    ".vscode",
}
JAVA_TYPE = re.compile(
    r"^\s*(?:public\s+)?(?:final\s+|abstract\s+)?(?:class|interface|enum|@interface)\s+[A-Za-z_$]",
    re.MULTILINE,
)


def files() -> list[Path]:
    return sorted(
        path for path in ROOT.rglob("*")
        if path.is_file() and not any(part in SKIP_PARTS for part in path.parts)
    )


def has_java_type_javadoc(text: str, path: Path) -> bool:
    if path.name == "package-info.java":
        package_index = text.find("package ")
        return package_index > 0 and "/**" in text[:package_index] and "*/" in text[:package_index]
    match = JAVA_TYPE.search(text)
    if match is None:
        return False
    prefix = text[:match.start()]
    comment_start = prefix.rfind("/**")
    comment_end = prefix.rfind("*/")
    return comment_start >= 0 and comment_end > comment_start


def first_meaningful_line(text: str) -> str:
    for line in text.splitlines():
        stripped = line.strip()
        if stripped:
            return stripped
    return ""


def main() -> int:
    failures: list[str] = []
    checked = 0
    for path in files():
        relative = path.relative_to(ROOT)
        suffix = path.suffix.lower()
        supported_suffixes = {
            ".conf",
            ".editorconfig",
            ".gradle",
            ".java",
            ".properties",
            ".py",
            ".sh",
            ".xml",
            ".yaml",
            ".yml",
        }
        supported_names = {"Jenkinsfile", ".gitignore", "mvnw", "mvnw.cmd"}
        if suffix not in supported_suffixes and path.name not in supported_names:
            continue
        text = path.read_text(encoding="utf-8", errors="strict")
        if suffix == ".java":
            checked += 1
            if "SPDX-License-Identifier: Apache-2.0" not in text[:600]:
                failures.append(f"{relative}: missing SPDX license header")
            if not has_java_type_javadoc(text, path):
                failures.append(f"{relative}: top-level Java type is missing Javadoc")
            continue
        if path.name == "pom.xml":
            checked += 1
            declaration_end = text.find("?>")
            project_start = text.find("<project")
            between = text[declaration_end + 2:project_start] if declaration_end >= 0 else text[:project_start]
            if "<!--" not in between:
                failures.append(f"{relative}: POM is missing a top-level purpose comment")
            continue
        if suffix == ".py":
            checked += 1
            if not text.startswith("#!/usr/bin/env python3"):
                failures.append(f"{relative}: Python tool is missing a portable shebang")
            first_lines = "\n".join(text.splitlines()[:8])
            if '"""' not in first_lines:
                failures.append(f"{relative}: Python tool is missing a module docstring")
            continue
        if suffix == ".sh":
            checked += 1
            lines = text.splitlines()
            if not lines or not lines[0].startswith("#!"):
                failures.append(f"{relative}: shell script is missing a shebang")
            if not any(line.lstrip().startswith("#") and not line.startswith("#!") for line in lines[1:8]):
                failures.append(f"{relative}: shell script is missing a purpose comment")
            continue
        if suffix in {".yml", ".yaml", ".conf", ".gradle", ".properties", ".editorconfig"} \
                or path.name in {"Jenkinsfile", ".gitignore", "mvnw", "mvnw.cmd"}:
            checked += 1
            first = first_meaningful_line(text)
            if suffix in {".yml", ".yaml", ".conf", ".gradle", ".properties", ".editorconfig"} \
                    or path.name in {"Jenkinsfile", ".gitignore"}:
                if not first.startswith(('#', '//', ';')):
                    failures.append(f"{relative}: file is missing a leading purpose comment")
            continue
        if suffix == ".xml" and path.name != "pom.xml":
            checked += 1
            start = text[:500]
            if "<!--" not in start:
                failures.append(f"{relative}: XML file is missing a leading purpose comment")

    if failures:
        for failure in failures:
            print(f"FAIL {failure}", file=sys.stderr)
        print(f"SUMMARY checked={checked} failures={len(failures)}", file=sys.stderr)
        return 1
    print(f"File documentation checks passed for {checked} comment-capable files.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
