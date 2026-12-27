package com.ehviewer.core.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.darkColorScheme

class MiuixThemeSpecTest {
    @Test
    fun lightThemeUsesMonetLightAndTheSharedLightPalette() {
        val spec = resolveMiuixThemeSpec(useDarkTheme = false, isAmoled = false)

        assertEquals(ColorSchemeMode.MonetLight, spec.colorSchemeMode)
        assertEquals(Color(0xFFF6F7F9), spec.lightColors.background)
        assertEquals(Color.White, spec.lightColors.surfaceContainer)
        assertNull(spec.amoledDarkColors)
    }

    @Test
    fun normalDarkThemeUsesMonetDarkWithoutOverridingMiuixDarkPalette() {
        val spec = resolveMiuixThemeSpec(useDarkTheme = true, isAmoled = false)

        assertEquals(ColorSchemeMode.MonetDark, spec.colorSchemeMode)
        assertNull(spec.amoledDarkColors)
        val expectedDarkColors = darkColorScheme()
        val actualDarkColors = spec.toThemeController().darkColors
        assertEquals(expectedDarkColors.background, actualDarkColors.background)
        assertEquals(expectedDarkColors.surface, actualDarkColors.surface)
        assertEquals(expectedDarkColors.surfaceContainer, actualDarkColors.surfaceContainer)
        assertEquals(expectedDarkColors.primary, actualDarkColors.primary)
    }

    @Test
    fun amoledDarkThemeUsesExplicitBlackPalette() {
        val spec = resolveMiuixThemeSpec(useDarkTheme = true, isAmoled = true)
        val darkColors = assertNotNull(spec.amoledDarkColors)

        assertEquals(ColorSchemeMode.Dark, spec.colorSchemeMode)
        assertEquals(Color.Black, darkColors.background)
        assertEquals(Color.Black, darkColors.surface)
        assertEquals(Color(0xFF121212), darkColors.surfaceVariant)
        assertEquals(Color(0xFFF3F4F6), darkColors.onBackground)
    }

    @Test
    fun amoledDoesNotChangeLightThemeModeOrLightPalette() {
        val normal = resolveMiuixThemeSpec(useDarkTheme = false, isAmoled = false)
        val amoled = resolveMiuixThemeSpec(useDarkTheme = false, isAmoled = true)

        assertEquals(ColorSchemeMode.MonetLight, amoled.colorSchemeMode)
        assertEquals(normal.lightColors.background, amoled.lightColors.background)
        assertEquals(normal.lightColors.surface, amoled.lightColors.surface)
        assertEquals(normal.lightColors.surfaceContainer, amoled.lightColors.surfaceContainer)
        assertEquals(normal.lightColors.primary, amoled.lightColors.primary)
        assertNotNull(amoled.amoledDarkColors)
    }

    @Test
    fun controllerUsesTheResolvedModeAndExplicitColorSchemes() {
        val spec = resolveMiuixThemeSpec(useDarkTheme = true, isAmoled = true)
        val controller: ThemeController = spec.toThemeController()

        assertEquals(ColorSchemeMode.Dark, controller.colorSchemeMode)
        assertEquals(spec.lightColors, controller.lightColors)
        assertEquals(spec.amoledDarkColors, controller.darkColors)
    }
}
