package com.ehviewer.desktop

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okio.Path
import okio.Path.Companion.toPath

internal class DesktopDownloadLocations(
    private val load: () -> String,
    private val save: (String) -> Unit,
    private val fallbackRoot: () -> Path,
) {
    fun rootFor(gid: Long): Path = decode(load())[gid]?.takeIf(String::isNotBlank)?.toPath()
        ?: fallbackRoot()

    fun remember(gid: Long, root: Path) {
        val roots = decode(load())
        val value = root.normalized().toString()
        if (roots[gid] != value) save(json.encodeToString(roots + (gid to value)))
    }

    fun forget(gid: Long) {
        val roots = decode(load())
        if (gid in roots) save(json.encodeToString(roots - gid))
    }

    private fun decode(raw: String): Map<Long, String> = if (raw.isBlank()) {
        emptyMap()
    } else {
        runCatching { json.decodeFromString<Map<Long, String>>(raw) }
            .getOrDefault(emptyMap())
            .filterValues(String::isNotBlank)
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        fun settings(fallbackRoot: () -> Path) = DesktopDownloadLocations(
            load = { DesktopSettings.downloadRoots.value },
            save = { DesktopSettings.downloadRoots.value = it },
            fallbackRoot = fallbackRoot,
        )
    }
}
