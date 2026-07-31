#!/usr/bin/env python3
"""Enforce UniLog package boundaries and Java source architecture without Maven."""
from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
PRODUCTION_GLOBS = (
    "unilog-*/src/main/java/**/*.java",
    "examples/*/src/main/java/**/*.java",
)
PACKAGE_PATTERN = re.compile(r"^package\s+([A-Za-z_][\w.]*)\s*;", re.MULTILINE)
IMPORT_PATTERN = re.compile(r"^import\s+(static\s+)?([A-Za-z_][\w.*]*)\s*;", re.MULTILINE)
INLINE_FQCN_PATTERN = re.compile(
    r"\b(?:[a-z_][A-Za-z0-9_]*\.){2,}[A-Z_$][A-Za-z0-9_$]*(?:\.[A-Z_$][A-Za-z0-9_$]*)*\b"
)


def source_files() -> list[Path]:
    paths: set[Path] = set()
    for pattern in PRODUCTION_GLOBS:
        paths.update(ROOT.glob(pattern))
    return sorted(paths)


def strip_comments_and_literals(source: str) -> str:
    """Return Java code with comments and literals replaced by whitespace, preserving newlines."""
    output: list[str] = []
    index = 0
    state = "code"
    while index < len(source):
        char = source[index]
        next_char = source[index + 1] if index + 1 < len(source) else ""
        if state == "code":
            if char == "/" and next_char == "/":
                output.extend((" ", " "))
                index += 2
                state = "line-comment"
                continue
            if char == "/" and next_char == "*":
                output.extend((" ", " "))
                index += 2
                state = "block-comment"
                continue
            if char == '"':
                output.append(" ")
                index += 1
                state = "string"
                continue
            if char == "'":
                output.append(" ")
                index += 1
                state = "character"
                continue
            output.append(char)
            index += 1
            continue
        if state == "line-comment":
            if char == "\n":
                output.append("\n")
                state = "code"
            else:
                output.append(" ")
            index += 1
            continue
        if state == "block-comment":
            if char == "*" and next_char == "/":
                output.extend((" ", " "))
                index += 2
                state = "code"
            else:
                output.append("\n" if char == "\n" else " ")
                index += 1
            continue
        if state in {"string", "character"}:
            quote = '"' if state == "string" else "'"
            if char == "\\":
                output.append(" ")
                if next_char:
                    output.append("\n" if next_char == "\n" else " ")
                    index += 2
                else:
                    index += 1
                continue
            output.append("\n" if char == "\n" else " ")
            index += 1
            if char == quote:
                state = "code"
            continue
    return "".join(output)


def expected_package(path: Path) -> str:
    java_root = next(parent for parent in path.parents if parent.name == "java")
    return ".".join(path.parent.relative_to(java_root).parts)


def normalized_adapter(path: Path) -> str:
    source = path.read_text(encoding="utf-8")
    source = source.replace("spring.boot2", "spring.bootX")
    source = source.replace("spring.boot3", "spring.bootX")
    source = source.replace("javax.servlet", "jakarta.servlet")
    source = source.replace("import org.springframework.context.annotation.Configuration;\n", "")
    source = source.replace("import org.springframework.boot.autoconfigure.AutoConfigureAfter;\n", "")
    source = source.replace("import org.springframework.boot.autoconfigure.AutoConfiguration;\n", "")
    source = source.replace(
        "@Configuration(proxyBeanMethods = false)\n@AutoConfigureAfter(UniLogAutoConfiguration.class)",
        "@UniLogGenerationConfiguration(after = UniLogAutoConfiguration.class)",
    )
    source = source.replace(
        "@AutoConfiguration(after = UniLogAutoConfiguration.class)",
        "@UniLogGenerationConfiguration(after = UniLogAutoConfiguration.class)",
    )
    source = source.replace(
        "@Configuration(proxyBeanMethods = false)",
        "@UniLogGenerationConfiguration",
    )
    source = source.replace("@AutoConfiguration", "@UniLogGenerationConfiguration")
    return source


def main() -> int:
    failures: list[str] = []
    files = source_files()
    for path in files:
        relative = path.relative_to(ROOT)
        source = path.read_text(encoding="utf-8")
        package_match = PACKAGE_PATTERN.search(source)
        if not package_match:
            failures.append(f"{relative}: missing package declaration")
            continue
        package_name = package_match.group(1)
        if not package_name.startswith("dev.flyfish.unilog"):
            failures.append(f"{relative}: package must start with dev.flyfish.unilog")
        expected = expected_package(path)
        if package_name != expected:
            failures.append(f"{relative}: package {package_name} does not match path {expected}")

        imports = [match.group(2) for match in IMPORT_PATTERN.finditer(source)]
        wildcard_imports = [value for value in imports if value.endswith(".*")]
        if wildcard_imports:
            failures.append(f"{relative}: wildcard imports are forbidden: {wildcard_imports}")

        executable = strip_comments_and_literals(source)
        executable = PACKAGE_PATTERN.sub("", executable)
        executable = IMPORT_PATTERN.sub("", executable)
        fqcn = INLINE_FQCN_PATTERN.search(executable)
        if fqcn:
            line = executable.count("\n", 0, fqcn.start()) + 1
            failures.append(
                f"{relative}:{line}: inline fully qualified class name is forbidden: {fqcn.group(0)}"
            )
        for forbidden in ("System.out", "System.err", ".printStackTrace("):
            if forbidden in executable:
                failures.append(f"{relative}: production code must not use {forbidden}")

        relative_text = relative.as_posix()
        if relative_text.startswith("unilog-core/src/main/java/"):
            forbidden_import_prefixes = (
                "org.springframework.",
                "javax.servlet.",
                "jakarta.servlet.",
                "ch.qos.logback.",
                "org.apache.logging.log4j.",
            )
            for imported in imports:
                if imported.startswith(forbidden_import_prefixes):
                    failures.append(f"{relative}: core depends on adapter API {imported}")
        if relative_text.startswith("unilog-spring-boot2-autoconfigure/"):
            if any(value.startswith("jakarta.servlet.") for value in imports):
                failures.append(f"{relative}: Boot 2 adapter must use javax.servlet")
        if relative_text.startswith("unilog-spring-boot3-autoconfigure/"):
            if any(value.startswith("javax.servlet.") for value in imports):
                failures.append(f"{relative}: Boot 3/4 adapter must use jakarta.servlet")

    production_packages = {
        expected_package(path)
        for path in files
        if "/src/main/java/" in path.as_posix()
    }
    for package_name in sorted(production_packages):
        candidate = ROOT / Path(*package_name.split("."))
        matching_roots = [
            path.parent
            for path in files
            if expected_package(path) == package_name
        ]
        for directory in sorted(set(matching_roots)):
            if not (directory / "package-info.java").is_file():
                failures.append(
                    f"{directory.relative_to(ROOT)}: production package is missing package-info.java"
                )
                break

    mirrored = (
        "UniLogAccessFilter.java",
        "UniLogAutoConfiguration.java",
        "UniLogCorrelationFilter.java",
        "UniLogEnvironmentPostProcessor.java",
        "UniLogHttpAutoConfiguration.java",
        "UniLogIdentityAutoConfiguration.java",
        "UniLogIdentityFilter.java",
        "UniLogProperties.java",
    )
    boot2_root = ROOT / "unilog-spring-boot2-autoconfigure/src/main/java/dev/flyfish/unilog/spring/boot2"
    boot3_root = ROOT / "unilog-spring-boot3-autoconfigure/src/main/java/dev/flyfish/unilog/spring/boot3"
    for name in mirrored:
        boot2 = boot2_root / name
        boot3 = boot3_root / name
        if not boot2.is_file() or not boot3.is_file():
            failures.append(f"Spring adapter parity: missing {name}")
        elif normalized_adapter(boot2) != normalized_adapter(boot3):
            failures.append(f"Spring adapter parity: Boot 2 and Boot 3 differ unexpectedly in {name}")

    if failures:
        for failure in failures:
            print(f"FAIL {failure}", file=sys.stderr)
        print(f"SUMMARY files={len(files)} failures={len(failures)}", file=sys.stderr)
        return 1
    print(f"Architecture checks passed for {len(files)} production Java files.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
