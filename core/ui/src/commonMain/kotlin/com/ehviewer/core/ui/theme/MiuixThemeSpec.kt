package com.ehviewer.core.ui.theme

import androidx.compose.ui.graphics.Color
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

internal data class MiuixThemeSpec(
    val colorSchemeMode: ColorSchemeMode,
    val lightColors: Colors,
    val amoledDarkColors: Colors?,
) {
    fun toThemeController(): ThemeController = ThemeController(
        colorSchemeMode = colorSchemeMode,
        lightColors = lightColors,
        darkColors = amoledDarkColors ?: darkColorScheme(),
    )
}

internal fun resolveMiuixThemeSpec(useDarkTheme: Boolean, isAmoled: Boolean): MiuixThemeSpec = MiuixThemeSpec(
    colorSchemeMode = when {
        useDarkTheme && isAmoled -> ColorSchemeMode.Dark
        useDarkTheme -> ColorSchemeMode.MonetDark
        else -> ColorSchemeMode.MonetLight
    },
    lightColors = lightColorScheme(
        background = Color(0xFFF6F7F9),
        surface = Color(0xFFF6F7F9),
        surfaceContainer = Color.White,
        surfaceContainerHigh = Color(0xFFF0F1F4),
        surfaceContainerHighest = Color(0xFFE5E7EB),
        onBackground = Color(0xFF191919),
        onSurface = Color(0xFF191919),
        onSurfaceContainer = Color(0xFF191919),
        onSurfaceVariantSummary = Color(0xFF666666),
        onSurfaceSecondary = Color(0xFF888888),
    ),
    amoledDarkColors = if (isAmoled) {
        darkColorScheme(
            background = Color.Black,
            surface = Color.Black,
            surfaceVariant = Color(0xFF121212),
            surfaceContainer = Color.Black,
            surfaceContainerHigh = Color(0xFF1E1E1E),
            surfaceContainerHighest = Color(0xFF2C2C2C),
            onBackground = Color(0xFFF3F4F6),
            onSurface = Color(0xFFF3F4F6),
            onSurfaceContainer = Color(0xFFF3F4F6),
            onSurfaceVariantSummary = Color(0xFF9CA3AF),
            onSurfaceSecondary = Color(0xFF9CA3AF),
        )
    } else {
        null
    },
)
