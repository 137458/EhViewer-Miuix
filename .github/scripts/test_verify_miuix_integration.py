import importlib.util
import sys
import tempfile
import unittest
from pathlib import Path

SCRIPT = Path(__file__).with_name("verify-miuix-integration.py")
SPEC = importlib.util.spec_from_file_location("verify_miuix_integration", SCRIPT)
VERIFY = importlib.util.module_from_spec(SPEC)
sys.modules[SPEC.name] = VERIFY
SPEC.loader.exec_module(VERIFY)


class MiuixCatalogTest(unittest.TestCase):
    def test_catalog_uses_one_version_for_all_miuix_artifacts(self):
        catalog = {
            "versions": {"miuix": "0.9.5-rc06"},
            "libraries": {
                "miuix-ui": {
                    "module": "top.yukonga.miuix.kmp:miuix-ui",
                    "version": {"ref": "miuix"},
                },
                "miuix-material": {
                    "module": "top.yukonga.miuix.kmp:miuix-material",
                    "version": {"ref": "miuix"},
                },
            },
        }

        self.assertEqual([], VERIFY.validate_catalog(catalog))

    def test_catalog_rejects_miuix_artifact_with_independent_version(self):
        catalog = {
            "versions": {"miuix": "0.9.5-rc06"},
            "libraries": {
                "miuix-ui": {
                    "module": "top.yukonga.miuix.kmp:miuix-ui",
                    "version": "0.9.4",
                },
            },
        }

        findings = VERIFY.validate_catalog(catalog)

        self.assertEqual(1, len(findings))
        self.assertIn("miuix-ui", findings[0])


class MiuixSourceScanTest(unittest.TestCase):
    def test_repository_scan_includes_test_android_test_and_benchmark_sources(self):
        with tempfile.TemporaryDirectory() as temp_dir:
            root = Path(temp_dir)
            catalog = root / "gradle" / "libs.versions.toml"
            catalog.parent.mkdir(parents=True)
            catalog.write_text(
                '[versions]\nmiuix = "0.9.5-rc06"\n\n'
                '[libraries]\nmiuix-ui = { module = "top.yukonga.miuix.kmp:miuix-ui", version.ref = "miuix" }\n',
                encoding="utf-8",
            )
            sources = {
                "app/src/test/kotlin/TestScreen.kt": "import top.yukonga.miuix.kmp.blur.isRuntimeShaderSupported\n",
                "app/src/androidTest/kotlin/AndroidTestScreen.kt": (
                    "Icon(imageVector = MiuixIcons.Symbol.Back, contentDescription = null)\n"
                ),
                "benchmark/src/jvmMain/kotlin/BenchmarkScreen.kt": (
                    "import top.yukonga.miuix.kmp.icon.extended.MiuixIcons\n"
                ),
            }
            for relative_path, contents in sources.items():
                source = root / relative_path
                source.parent.mkdir(parents=True, exist_ok=True)
                source.write_text(contents, encoding="utf-8")

            findings = VERIFY.validate_repository(root)
            found_paths = {finding.path.relative_to(root).as_posix() for finding in findings}

        self.assertEqual(set(sources), found_paths)

    def test_source_scan_reports_retired_imports_with_location(self):
        with tempfile.TemporaryDirectory() as temp_dir:
            source = Path(temp_dir) / "Example.kt"
            source.write_text(
                "import top.yukonga.miuix.kmp.blur.isRuntimeShaderSupported\n",
                encoding="utf-8",
            )

            findings = VERIFY.scan_sources([Path(temp_dir)])

        self.assertEqual(1, len(findings))
        self.assertEqual("Example.kt", findings[0].path.name)
        self.assertEqual(1, findings[0].line)

    def test_source_scan_ignores_current_miuix_packages(self):
        with tempfile.TemporaryDirectory() as temp_dir:
            source = Path(temp_dir) / "Example.kt"
            source.write_text(
                "import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported\n"
                "MiuixSymbolIcon(MiuixIcons.Symbol.Back, contentDescription = null)\n",
                encoding="utf-8",
            )

            findings = VERIFY.scan_sources([Path(temp_dir)])

        self.assertEqual([], findings)

    def test_source_scan_rejects_symbols_passed_as_image_vectors(self):
        with tempfile.TemporaryDirectory() as temp_dir:
            source = Path(temp_dir) / "Example.kt"
            source.write_text(
                "Icon(imageVector = MiuixIcons.Symbol.Back, contentDescription = null)\n",
                encoding="utf-8",
            )

            findings = VERIFY.scan_sources([Path(temp_dir)])

        self.assertEqual(1, len(findings))
        self.assertIn("UiIconRenderer", findings[0].message)


if __name__ == "__main__":
    unittest.main()
