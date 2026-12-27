package com.hippo.ehviewer.ui.coui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

class CouiArchitectureTest {
    @Test
    fun `COUI screens do not reuse Miuix or Material controls`() {
        val root = repositoryRoot()
        val sourceRoot = root.resolve("app/src/main/kotlin/com/hippo/ehviewer/ui/coui")
        val forbidden = sourceRoot.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .filterNot { it.name == "EhCouiTheme.kt" }
            .flatMap { file ->
                file.readLines().asSequence()
                    .filter {
                        "top.yukonga.miuix" in it ||
                            "androidx.compose.material3" in it ||
                            "ui.main.NavigationIcon" in it
                    }
                    .map { "${file.relativeTo(root)}: $it" }
            }
            .toList()

        assertTrue(
            forbidden.isEmpty(),
            "Only EhCouiTheme may bridge to Miuix; COUI screens must use COUI controls: $forbidden",
        )
    }

    @Test
    fun `COUI imports stay inside the Android pilot package`() {
        val root = repositoryRoot()
        val sourceRoot = root.resolve("app/src/main/kotlin")
        val forbidden = sourceRoot.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .filterNot { it.relativeTo(sourceRoot).path.replace('\\', '/').startsWith("com/hippo/ehviewer/ui/coui/") }
            .flatMap { file ->
                file.readLines().asSequence()
                    .filter { "com.itos.coui" in it }
                    .map { "${file.relativeTo(root)}: $it" }
            }
            .toList()

        assertTrue(
            forbidden.isEmpty(),
            "COUI imports must remain in app/src/main/kotlin/com/hippo/ehviewer/ui/coui: $forbidden",
        )
    }

    @Test
    fun `COUI catalog and repository stay pinned to the tested artifact`() {
        val root = repositoryRoot()
        val catalog = root.resolve("gradle/libs.versions.toml").readText()
        val settings = root.resolve("settings.gradle.kts").readText()

        assertTrue(
            Regex("""(?m)^coui = "a57f766b0b34b6970829d4fc2ccfb708499b3f39"$""").containsMatchIn(catalog),
            "The COUI version must remain pinned to the audited upstream main commit.",
        )
        assertTrue(
            """coui = { module = "com.github.itoseo.coui-kit:coui", version.ref = "coui" }""" in catalog,
            "COUI must be declared through the version catalog.",
        )
        assertTrue(
            """includeGroup("com.github.itoseo.coui-kit")""" in settings,
            "JitPack must be limited to the COUI group.",
        )
    }

    private fun repositoryRoot(): File {
        val workingDirectory = File(System.getProperty("user.dir") ?: ".")
        return sequenceOf(workingDirectory, workingDirectory.parentFile)
            .filterNotNull()
            .firstOrNull { it.resolve("gradle/libs.versions.toml").isFile }
            ?: error("Unable to locate the repository root from ${workingDirectory.absolutePath}")
    }
}
