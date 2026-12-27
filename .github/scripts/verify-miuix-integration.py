"""Guard the centralized Miuix version and retired import namespaces."""

import argparse
from dataclasses import dataclass
from pathlib import Path
import re
import sys
import tomllib
from typing import Any

MIUIX_GROUP = "top.yukonga.miuix.kmp"
MIUIX_COMPONENT_PACKAGES = {
    "miuix-ui": ("top.yukonga.miuix.kmp.basic.", "top.yukonga.miuix.kmp.layout.", "top.yukonga.miuix.kmp.theme.", "top.yukonga.miuix.kmp.window."),
    "miuix-preference": ("top.yukonga.miuix.kmp.preference.",),
    "miuix-icons-symbol": ("top.yukonga.miuix.kmp.icon.symbol.",),
    "miuix-blur": ("top.yukonga.miuix.kmp.blur.",),
    "miuix-material": ("top.yukonga.miuix.kmp.material.",),
    "miuix-glass": ("top.yukonga.miuix.kmp.glass.",),
}
RETIRED_NAMESPACES = (
    "top.yukonga.miuix.kmp.icon.extended",
    "top.yukonga.miuix.kmp.blur.isRuntimeShaderSupported",
)
COUI_NAMESPACE = "com.itos.coui."
IMAGE_VECTOR_SYMBOL = re.compile(r"imageVector\s*=\s*MiuixIcons\.Symbol\.")
ANDROID_TOP_LEVEL_MODULES = ("app", "benchmark")


def _is_non_android_source(path: Path) -> bool:
    return any(part.lower().startswith(("desktop", "jvm")) for part in path.parts)


def _read_code_text(path: Path) -> str:
    text = re.sub(r"/\*.*?\*/", "", path.read_text(encoding="utf-8"), flags=re.DOTALL)
    return "\n".join(line.split("//", 1)[0] for line in text.splitlines())


@dataclass(frozen=True)
class Finding:
    path: Path
    line: int
    message: str


@dataclass(frozen=True)
class ComponentUsage:
    gradle_consumers: dict[str, tuple[Path, ...]]
    source_consumers: dict[str, tuple[Path, ...]]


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
            if {"build", "generated"}.intersection(path.parts) or _is_non_android_source(path):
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


def _android_module_root(root: Path, path: Path) -> Path | None:
    """Return the Android project module containing *path*, excluding Desktop and tooling files."""
    try:
        relative = path.resolve().relative_to(root.resolve())
    except ValueError:
        return None

    parts = relative.parts
    if not parts:
        return None
    if parts[0] in ANDROID_TOP_LEVEL_MODULES:
        module = root / parts[0]
    elif parts[0] == "core" and len(parts) >= 2:
        module = root / "core" / parts[1]
    else:
        return None
    return module if (module / "build.gradle.kts").is_file() else None


def _android_module_build_files(root: Path) -> list[Path]:
    files = []
    for module_name in ANDROID_TOP_LEVEL_MODULES:
        path = root / module_name / "build.gradle.kts"
        if path.is_file():
            files.append(path)
    core = root / "core"
    if core.is_dir():
        files.extend(sorted(core.glob("*/build.gradle.kts")))
    return files


def _android_module_source_files(root: Path) -> list[Path]:
    modules = []
    for build_file in _android_module_build_files(root):
        module = build_file.parent
        modules.extend(
            path
            for path in module.rglob("*.kt")
            if not {"build", "generated", ".gradle", ".git"}.intersection(path.parts)
            and not _is_non_android_source(path)
        )
    return sorted(modules)


def _assignment_lines(text: str, name: str) -> list[tuple[int, str]]:
    """Return line numbers and values for direct Kotlin assignments."""
    pattern = re.compile(rf"^\s*{re.escape(name)}\s*=\s*(.+?)\s*$")
    return [
        (line_number, match.group(1).strip())
        for line_number, line in enumerate(text.splitlines(), 1)
        if (match := pattern.match(line))
    ]


def _require_assignment(
    path: Path,
    text: str,
    name: str,
    expected: str,
    *,
    optional: bool = False,
) -> list[Finding]:
    assignments = _assignment_lines(text, name)
    if not assignments:
        if optional:
            return []
        return [Finding(path=path, line=1, message=f"{path.name} must set {name} = {expected}")]

    findings = []
    for line_number, value in assignments:
        if value != expected:
            findings.append(
                Finding(
                    path=path,
                    line=line_number,
                    message=f"{path.name} must set {name} = {expected} (found {value})",
                )
            )
    return findings


def _token_lines(text: str, token: str) -> list[int]:
    pattern = re.compile(rf"\b{re.escape(token)}\b")
    return [
        line_number
        for line_number, line in enumerate(text.splitlines(), 1)
        if pattern.search(line)
    ]


def validate_android_gradle_configuration(root: Path) -> list[Finding]:
    """Ensure the checked-in Gradle graph remains Android-only."""
    findings = []
    settings = root / "settings.gradle.kts"
    if settings.is_file():
        text = _read_code_text(settings)
        include_pattern = re.compile(r"\binclude\s*\((.*?)\)", re.DOTALL)
        desktop_path_pattern = re.compile(r"[\"']:?desktop(?::[^\"']*)?[\"']")
        for include in include_pattern.finditer(text):
            if desktop_path_pattern.search(include.group(1)):
                findings.append(
                    Finding(
                        path=settings,
                        line=text.count("\n", 0, include.start()) + 1,
                        message="settings.gradle.kts must not include a desktop project",
                    )
                )
        findings.extend(_require_assignment(settings, text, "compileSdk", "37"))
        findings.extend(_require_assignment(settings, text, "minSdk", "33"))
        findings.extend(_require_assignment(settings, text, "targetSdk", "37"))

    app = root / "app" / "build.gradle.kts"
    if app.is_file():
        text = _read_code_text(app)
        findings.extend(_require_assignment(app, text, "compileSdk", "37"))
        findings.extend(_require_assignment(app, text, "compileSdkMinor", "2"))
        findings.extend(_require_assignment(app, text, "targetSdk", "37", optional=True))

    module_build_files = [
        app,
        *sorted((root / "core").glob("*/build.gradle.kts")),
        root / "benchmark" / "build.gradle.kts",
    ]
    for path in module_build_files:
        if not path.is_file():
            continue
        text = _read_code_text(path)
        for token, message in (
            ("desktopMain", "Android modules must not reference desktopMain"),
            ("desktopTest", "Android modules must not reference desktopTest"),
            ("kspDesktop", "Android modules must not reference kspDesktop"),
        ):
            findings.extend(
                Finding(path=path, line=line_number, message=message)
                for line_number in _token_lines(text, token)
            )
        pattern = re.compile(r"\bjvm\s*\(\s*[\"']desktop[\"']\s*\)")
        findings.extend(
            Finding(path=path, line=line_number, message="Android modules must not declare jvm(\"desktop\")")
            for line_number, line in enumerate(text.splitlines(), 1)
            if pattern.search(line)
        )

    return findings


def collect_component_usage(root: Path, catalog: dict[str, Any]) -> dict[str, ComponentUsage]:
    """Build a per-component matrix of Android Gradle and source consumers."""
    gradle_files = _android_module_build_files(root)
    source_files = _android_module_source_files(root)
    matrix = {}

    for alias, package_fragments in MIUIX_COMPONENT_PACKAGES.items():
        library = catalog.get("libraries", {}).get(alias)
        if not isinstance(library, dict):
            continue
        accessor = alias.replace("-", ".")
        gradle_consumers: dict[str, list[Path]] = {}
        for path in gradle_files:
            if f"libs.{accessor}" not in _read_code_text(path):
                continue
            module = _android_module_root(root, path)
            if module is not None:
                module_name = module.relative_to(root).as_posix()
                gradle_consumers.setdefault(module_name, []).append(path)

        source_consumers: dict[str, list[Path]] = {}
        for path in source_files:
            if not any(fragment in _read_code_text(path) for fragment in package_fragments):
                continue
            module = _android_module_root(root, path)
            if module is not None:
                module_name = module.relative_to(root).as_posix()
                source_consumers.setdefault(module_name, []).append(path)

        matrix[alias] = ComponentUsage(
            gradle_consumers={module: tuple(paths) for module, paths in gradle_consumers.items()},
            source_consumers={module: tuple(paths) for module, paths in source_consumers.items()},
        )
    return matrix


def validate_component_usage(root: Path, catalog: dict[str, Any]) -> list[Finding]:
    catalog_path = root / "gradle" / "libs.versions.toml"
    findings = []
    matrix = collect_component_usage(root, catalog)

    for alias, usage in matrix.items():
        if not usage.gradle_consumers:
            findings.append(
                Finding(
                    path=catalog_path,
                    line=1,
                    message=f"{alias} has no Gradle consumer in Android modules",
                )
            )
        if not usage.source_consumers:
            findings.append(
                Finding(
                    path=catalog_path,
                    line=1,
                    message=f"{alias} has no source consumer in Android modules",
                )
            )
    return findings


def scan_coui_boundary(root: Path) -> list[Finding]:
    """COUI is an Android app dependency and must not leak into shared modules."""
    findings = []
    for path in sorted((root / "core", root / "benchmark")):
        if not path.exists():
            continue
        for source in sorted(path.rglob("*")):
            if not source.is_file() or source.suffix not in {".kt", ".kts"}:
                continue
            if {"build", "generated"}.intersection(source.parts) or _is_non_android_source(source):
                continue
            for line_number, line in enumerate(source.read_text(encoding="utf-8").splitlines(), 1):
                if COUI_NAMESPACE in line:
                    findings.append(
                        Finding(
                            path=source,
                            line=line_number,
                            message="COUI references must stay in app Android sources",
                        )
                    )
    return findings


def validate_repository(root: Path) -> list[Finding]:
    catalog_path = root / "gradle" / "libs.versions.toml"
    with catalog_path.open("rb") as catalog_file:
        catalog = tomllib.load(catalog_file)
        catalog_findings = validate_catalog(catalog)

    findings = [
        Finding(path=catalog_path, line=1, message=message)
        for message in catalog_findings
    ]
    findings.extend(validate_component_usage(root, catalog))
    findings.extend(validate_android_gradle_configuration(root))
    source_roots = [
        root / "app" / "src" / "main",
        root / "app" / "src" / "test",
        root / "app" / "src" / "androidTest",
        root / "core",
        root / "benchmark" / "src",
    ]
    findings.extend(scan_sources(source_roots))
    findings.extend(scan_coui_boundary(root))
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
