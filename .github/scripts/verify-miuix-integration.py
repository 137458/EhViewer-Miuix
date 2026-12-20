"""Guard the centralized Miuix version and retired import namespaces."""

import argparse
from dataclasses import dataclass
from pathlib import Path
import re
import sys
import tomllib
from typing import Any

MIUIX_GROUP = "top.yukonga.miuix.kmp"
RETIRED_NAMESPACES = (
    "top.yukonga.miuix.kmp.icon.extended",
    "top.yukonga.miuix.kmp.blur.isRuntimeShaderSupported",
)
IMAGE_VECTOR_SYMBOL = re.compile(r"imageVector\s*=\s*MiuixIcons\.Symbol\.")


@dataclass(frozen=True)
class Finding:
    path: Path
    line: int
    message: str


def validate_catalog(catalog: dict[str, Any]) -> list[str]:
    findings = []
    miuix_version = catalog.get("versions", {}).get("miuix")
    if not isinstance(miuix_version, str) or not miuix_version.strip():
        findings.append("versions.miuix must define the shared Miuix version")
        return findings

    miuix_libraries = [
        (alias, library)
        for alias, library in catalog.get("libraries", {}).items()
        if isinstance(library, dict)
        and isinstance(library.get("module"), str)
        and library["module"].startswith(f"{MIUIX_GROUP}:")
    ]
    if not miuix_libraries:
        findings.append(f"no libraries reference {MIUIX_GROUP}")

    for alias, library in miuix_libraries:
        version = library.get("version")
        if not isinstance(version, dict) or version.get("ref") != "miuix":
            findings.append(f"{alias} must use version.ref = miuix")
    return findings


def scan_sources(roots: list[Path]) -> list[Finding]:
    findings = []
    for root in roots:
        if not root.exists():
            continue
        for path in sorted(root.rglob("*")):
            if not path.is_file() or path.suffix not in {".kt", ".kts"}:
                continue
            if {"build", "generated"}.intersection(path.parts):
                continue
            for line_number, line in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
                for retired_namespace in RETIRED_NAMESPACES:
                    if retired_namespace in line:
                        findings.append(
                            Finding(
                                path=path,
                                line=line_number,
                                message=f"retired Miuix namespace: {retired_namespace}",
                            )
                        )
                if IMAGE_VECTOR_SYMBOL.search(line):
                    findings.append(
                        Finding(
                            path=path,
                            line=line_number,
                            message="render Miuix VariableSymbol with UiIconRenderer",
                        )
                    )
    return findings


def validate_repository(root: Path) -> list[Finding]:
    catalog_path = root / "gradle" / "libs.versions.toml"
    with catalog_path.open("rb") as catalog_file:
        catalog_findings = validate_catalog(tomllib.load(catalog_file))

    findings = [
        Finding(path=catalog_path, line=1, message=message)
        for message in catalog_findings
    ]
    source_roots = [
        root / "app" / "src" / "main",
        root / "app" / "src" / "test",
        root / "app" / "src" / "androidTest",
        root / "core",
        root / "desktop" / "src",
        root / "benchmark" / "src",
    ]
    findings.extend(scan_sources(source_roots))
    return findings


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("root", nargs="?", type=Path, default=Path.cwd())
    root = parser.parse_args().root.resolve()
    findings = validate_repository(root)
    if findings:
        for finding in findings:
            try:
                path = finding.path.relative_to(root)
            except ValueError:
                path = finding.path
            print(f"{path}:{finding.line}: {finding.message}")
        return 1

    print("Miuix catalog versions and source namespaces are consistent.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
