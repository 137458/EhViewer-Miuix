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


class AndroidGradleConfigurationTest(unittest.TestCase):
    @staticmethod
    def write_fixture(root: Path, *, desktop_include: bool = False, app_body: str | None = None):
        settings = root / "settings.gradle.kts"
        settings.write_text(
            """android {
    compileSdk = 37
    minSdk = 33
    targetSdk = 37
}
include(\":app\")
include(\":benchmark\")
include(\":core:common\")
include(\":core:data\")
include(\":core:i18n\")
include(\":core:shell\")
include(\":core:ui\")
""" + ('include(":desktop")\n' if desktop_include else ""),
            encoding="utf-8",
        )
        app = root / "app" / "build.gradle.kts"
        app.parent.mkdir(parents=True, exist_ok=True)
        app.write_text(
            app_body
            or """android {
    compileSdk = 37
    compileSdkMinor = 2
}
""",
            encoding="utf-8",
        )

    def test_current_android_only_gradle_shape_passes(self):
        with tempfile.TemporaryDirectory() as temp_dir:
            root = Path(temp_dir)
            self.write_fixture(root)

            findings = VERIFY.validate_android_gradle_configuration(root)

        self.assertEqual([], findings)

    def test_settings_desktop_project_include_is_rejected(self):
        with tempfile.TemporaryDirectory() as temp_dir:
            root = Path(temp_dir)
            self.write_fixture(root, desktop_include=True)

            findings = VERIFY.validate_android_gradle_configuration(root)

        self.assertTrue(any("desktop" in finding.message for finding in findings), findings)

    def test_settings_multiline_desktop_project_include_is_rejected(self):
        with tempfile.TemporaryDirectory() as temp_dir:
            root = Path(temp_dir)
            self.write_fixture(root)
            settings = root / "settings.gradle.kts"
            settings.write_text(
                settings.read_text(encoding="utf-8")
                + 'include(\n    ":desktop",\n)\n',
                encoding="utf-8",
            )

            findings = VERIFY.validate_android_gradle_configuration(root)

        self.assertTrue(any("desktop" in finding.message for finding in findings), findings)

    def test_app_desktop_target_is_rejected(self):
        with tempfile.TemporaryDirectory() as temp_dir:
            root = Path(temp_dir)
            self.write_fixture(
                root,
                app_body='''android {
    compileSdk = 37
    compileSdkMinor = 2
}
kotlin {
    jvm("desktop")
}
''',
            )

            findings = VERIFY.validate_android_gradle_configuration(root)

        self.assertTrue(any("desktop" in finding.message for finding in findings), findings)

    def test_app_compile_sdk_minor_and_target_sdk_must_be_valid(self):
        with tempfile.TemporaryDirectory() as temp_dir:
            root = Path(temp_dir)
            self.write_fixture(
                root,
                app_body="""android {
    compileSdk = 37
    targetSdk = 36
}
""",
            )

            findings = VERIFY.validate_android_gradle_configuration(root)

        self.assertTrue(any("compileSdkMinor" in finding.message for finding in findings), findings)
        self.assertTrue(any("targetSdk" in finding.message for finding in findings), findings)


class MiuixComponentUsageTest(unittest.TestCase):
    def test_declared_glass_artifact_must_have_a_source_consumer(self):
        with tempfile.TemporaryDirectory() as temp_dir:
            root = Path(temp_dir)
            catalog = root / "gradle" / "libs.versions.toml"
            catalog.parent.mkdir(parents=True)
            catalog.write_text(
                '[versions]\nmiuix = "0.9.5-rc06"\n\n'
                '[libraries]\n'
                'miuix-glass = { module = "top.yukonga.miuix.kmp:miuix-glass", version.ref = "miuix" }\n',
                encoding="utf-8",
            )
            build_file = root / "core" / "ui" / "build.gradle.kts"
            build_file.parent.mkdir(parents=True)
            build_file.write_text(
                "implementation(libs.miuix.glass)\n",
                encoding="utf-8",
            )

            findings = VERIFY.validate_repository(root)

        self.assertTrue(
            any("miuix-glass" in finding.message and "source" in finding.message for finding in findings),
            findings,
        )

    def test_non_android_kotlin_file_cannot_satisfy_source_consumer(self):
        with tempfile.TemporaryDirectory() as temp_dir:
            root = Path(temp_dir)
            catalog = root / "gradle" / "libs.versions.toml"
            catalog.parent.mkdir(parents=True)
            catalog.write_text(
                '[versions]\nmiuix = "0.9.5-rc06"\n\n'
                '[libraries]\n'
                'miuix-glass = { module = "top.yukonga.miuix.kmp:miuix-glass", version.ref = "miuix" }\n',
                encoding="utf-8",
            )
            build_file = root / "core" / "ui" / "build.gradle.kts"
            build_file.parent.mkdir(parents=True)
            build_file.write_text(
                "implementation(libs.miuix.glass)\n",
                encoding="utf-8",
            )
            fake_source = root / "docs" / "Example.kt"
            fake_source.parent.mkdir(parents=True)
            fake_source.write_text(
                "import top.yukonga.miuix.kmp.glass.GlassDialog\n",
                encoding="utf-8",
            )

            findings = VERIFY.validate_repository(root)

        self.assertTrue(
            any("miuix-glass" in finding.message and "source" in finding.message for finding in findings),
            findings,
        )

    def test_non_android_gradle_file_cannot_satisfy_gradle_consumer(self):
        with tempfile.TemporaryDirectory() as temp_dir:
            root = Path(temp_dir)
            catalog = root / "gradle" / "libs.versions.toml"
            catalog.parent.mkdir(parents=True)
            catalog.write_text(
                '[versions]\nmiuix = "0.9.5-rc06"\n\n'
                '[libraries]\n'
                'miuix-glass = { module = "top.yukonga.miuix.kmp:miuix-glass", version.ref = "miuix" }\n',
                encoding="utf-8",
            )
            fake_build = root / "tools" / "build.gradle.kts"
            fake_build.parent.mkdir(parents=True)
            fake_build.write_text(
                "implementation(libs.miuix.glass)\n",
                encoding="utf-8",
            )
            source = root / "core" / "ui" / "src" / "commonMain" / "kotlin" / "Glass.kt"
            source.parent.mkdir(parents=True)
            source.write_text(
                "import top.yukonga.miuix.kmp.glass.GlassDialog\n",
                encoding="utf-8",
            )

            findings = VERIFY.validate_repository(root)

        self.assertTrue(
            any("miuix-glass" in finding.message and "Gradle" in finding.message for finding in findings),
            findings,
        )

    def test_component_usage_matrix_records_android_module_and_paths(self):
        with tempfile.TemporaryDirectory() as temp_dir:
            root = Path(temp_dir)
            catalog = root / "gradle" / "libs.versions.toml"
            catalog.parent.mkdir(parents=True)
            catalog.write_text(
                '[versions]\nmiuix = "0.9.5-rc06"\n\n'
                '[libraries]\n'
                'miuix-glass = { module = "top.yukonga.miuix.kmp:miuix-glass", version.ref = "miuix" }\n',
                encoding="utf-8",
            )
            build_file = root / "core" / "ui" / "build.gradle.kts"
            build_file.parent.mkdir(parents=True)
            build_file.write_text(
                "implementation(libs.miuix.glass)\n",
                encoding="utf-8",
            )
            source = root / "core" / "ui" / "src" / "commonMain" / "kotlin" / "Glass.kt"
            source.parent.mkdir(parents=True)
            source.write_text(
                "import top.yukonga.miuix.kmp.glass.GlassDialog\n",
                encoding="utf-8",
            )

            matrix = VERIFY.collect_component_usage(root, {
                "libraries": {
                    "miuix-glass": {
                        "module": "top.yukonga.miuix.kmp:miuix-glass",
                    },
                },
            })

        usage = matrix["miuix-glass"]
        self.assertEqual({"core/ui"}, set(usage.gradle_consumers))
        self.assertEqual({"core/ui"}, set(usage.source_consumers))
        self.assertEqual((build_file,), usage.gradle_consumers["core/ui"])
        self.assertEqual((source,), usage.source_consumers["core/ui"])

    def test_comments_cannot_satisfy_component_usage(self):
        with tempfile.TemporaryDirectory() as temp_dir:
            root = Path(temp_dir)
            catalog = root / "gradle" / "libs.versions.toml"
            catalog.parent.mkdir(parents=True)
            catalog.write_text(
                '[versions]\nmiuix = "0.9.5-rc06"\n\n'
                '[libraries]\n'
                'miuix-glass = { module = "top.yukonga.miuix.kmp:miuix-glass", version.ref = "miuix" }\n',
                encoding="utf-8",
            )
            build_file = root / "core" / "ui" / "build.gradle.kts"
            build_file.parent.mkdir(parents=True)
            build_file.write_text(
                "// implementation(libs.miuix.glass)\n",
                encoding="utf-8",
            )
            source = root / "core" / "ui" / "src" / "commonMain" / "kotlin" / "Glass.kt"
            source.parent.mkdir(parents=True)
            source.write_text(
                "// import top.yukonga.miuix.kmp.glass.GlassDialog\n",
                encoding="utf-8",
            )

            findings = VERIFY.validate_repository(root)

        self.assertTrue(
            any("miuix-glass" in finding.message and "Gradle" in finding.message for finding in findings),
            findings,
        )
        self.assertTrue(
            any("miuix-glass" in finding.message and "source" in finding.message for finding in findings),
            findings,
        )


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
            gradle_consumer = root / "core" / "ui" / "build.gradle.kts"
            gradle_consumer.parent.mkdir(parents=True)
            gradle_consumer.write_text("implementation(libs.miuix.ui)\n", encoding="utf-8")
            source_consumer = root / "core" / "ui" / "src" / "commonMain" / "kotlin" / "Miuix.kt"
            source_consumer.parent.mkdir(parents=True)
            source_consumer.write_text("import top.yukonga.miuix.kmp.basic.Text\n", encoding="utf-8")
            sources = {
                "app/src/test/kotlin/TestScreen.kt": "import top.yukonga.miuix.kmp.blur.isRuntimeShaderSupported\n",
                "app/src/androidTest/kotlin/AndroidTestScreen.kt": (
                    "Icon(imageVector = MiuixIcons.Symbol.Back, contentDescription = null)\n"
                ),
                "benchmark/src/main/java/BenchmarkScreen.kt": (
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

    def test_source_scan_ignores_desktop_and_jvm_source_sets(self):
        with tempfile.TemporaryDirectory() as temp_dir:
            root = Path(temp_dir)
            source = root / "core" / "ui" / "src" / "desktopMain" / "kotlin" / "Example.kt"
            source.parent.mkdir(parents=True)
            source.write_text(
                "import top.yukonga.miuix.kmp.icon.extended.MiuixIcons\n",
                encoding="utf-8",
            )

            findings = VERIFY.scan_sources([root / "core"])

        self.assertEqual([], findings)

    def test_coui_references_are_rejected_in_shared_modules(self):
        with tempfile.TemporaryDirectory() as temp_dir:
            root = Path(temp_dir)
            leaked = root / "core" / "ui" / "src" / "commonMain" / "kotlin" / "Leaked.kt"
            leaked.parent.mkdir(parents=True)
            leaked.write_text(
                "import com.itos.coui.layout.Scaffold\n",
                encoding="utf-8",
            )

            findings = VERIFY.scan_coui_boundary(root)

        self.assertEqual(1, len(findings))
        self.assertEqual("Leaked.kt", findings[0].path.name)
        self.assertIn("app Android sources", findings[0].message)

    def test_coui_references_are_allowed_in_app_sources(self):
        with tempfile.TemporaryDirectory() as temp_dir:
            root = Path(temp_dir)
            allowed = root / "app" / "src" / "main" / "kotlin" / "Preview.kt"
            allowed.parent.mkdir(parents=True)
            allowed.write_text(
                "import com.itos.coui.layout.Scaffold\n",
                encoding="utf-8",
            )

            findings = VERIFY.scan_coui_boundary(root)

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
