package com.hippo.ehviewer.ui.coui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.hippo.ehviewer.ui.coui.theme.couiColorSchemeOf
import com.hippo.ehviewer.ui.coui.theme.resolveCouiDarkTheme
import com.hippo.ehviewer.ui.coui.theme.resolveCouiMaterialTint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

class EhCouiThemeTest {
    @Test
    fun `COUI follows explicit light and dark Miuix modes`() {
        assertMode(false, ColorSchemeMode.Light, true)
        assertMode(true, ColorSchemeMode.Dark, false)
        assertMode(false, ColorSchemeMode.MonetLight, true)
        assertMode(true, ColorSchemeMode.MonetDark, false)
    }

    @Test
    fun `COUI follows system darkness for automatic Miuix modes`() {
        assertMode(true, ColorSchemeMode.System, true)
        assertMode(false, ColorSchemeMode.System, false)
        assertMode(true, ColorSchemeMode.MonetSystem, true)
        assertMode(false, ColorSchemeMode.MonetSystem, false)
    }

    @Test
    fun `COUI falls back to system darkness when Miuix mode is absent`() {
        assertEquals(true, resolveCouiDarkTheme(null, systemDark = true))
        assertEquals(false, resolveCouiDarkTheme(null, systemDark = false))
    }

    @Test
    fun `COUI solid controls use the Miuix accent color`() {
        val accent = Color(0xFF345678)
        val miuixColors = lightColorScheme(primary = accent)

        assertEquals(accent, couiColorSchemeOf(miuixColors, isDark = false).controlAccent)
    }

    @Test
    fun `COUI maps semantic accent colors from Miuix`() {
        val accent = Color(0xFF345678)
        val lightColors = lightColorScheme(primary = accent)
        val darkColors = darkColorScheme(primary = accent)
        val lightScheme = couiColorSchemeOf(lightColors, isDark = false)
        val darkScheme = couiColorSchemeOf(darkColors, isDark = true)

        assertEquals(accent, lightScheme.accentOnSurface)
        assertEquals(accent, lightScheme.menuCheckboxAccent)
        assertEquals(darkColors.onPrimaryVariant, darkScheme.accentOnSurface)
        assertEquals(darkColors.onPrimaryVariant, darkScheme.menuCheckboxAccent)
    }

    @Test
    fun `COUI solid controls keep white foreground contrast on pale accents`() {
        val paleAccents = listOf(Color(0xFFA8C7FA), Color(0xFFFFD966))

        for (accent in paleAccents) {
            val scheme = couiColorSchemeOf(darkColorScheme(primary = accent), isDark = true)

            assertEquals(accent, scheme.accent)
            assertTrue(
                scheme.controlAccent.luminance() <= 0.28f,
                "controlAccent=${scheme.controlAccent} must be dark enough for a white foreground",
            )
            assertNotEquals(accent, scheme.controlAccent)
        }
    }

    @Test
    fun `COUI materials inherit Monet surface tint but not static AMOLED dark tint`() {
        val surface = Color(0xFF202A36)

        assertEquals(surface, resolveCouiMaterialTint(ColorSchemeMode.MonetLight, surface))
        assertEquals(surface, resolveCouiMaterialTint(ColorSchemeMode.MonetDark, surface))
        assertEquals(surface, resolveCouiMaterialTint(ColorSchemeMode.MonetSystem, surface))
        assertEquals(Color.Transparent, resolveCouiMaterialTint(ColorSchemeMode.Dark, surface))
    }

    private fun assertMode(expectedDark: Boolean, mode: ColorSchemeMode, systemDark: Boolean) {
        val actualDark = resolveCouiDarkTheme(mode, systemDark)
        assertEquals(expectedDark, actualDark, "mode=$mode systemDark=$systemDark expected=$expectedDark actual=$actualDark")
    }
}
