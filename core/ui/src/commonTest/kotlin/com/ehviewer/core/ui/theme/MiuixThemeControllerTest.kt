package com.ehviewer.core.ui.theme

import kotlin.test.Test
import kotlin.test.assertEquals
import top.yukonga.miuix.kmp.theme.ColorSchemeMode

class MiuixThemeControllerTest {
    @Test
    fun `system dynamic colors match the resolved app mode except for amoled dark`() {
        assertEquals(ColorSchemeMode.MonetLight, resolveColorSchemeMode(useDarkTheme = false, isAmoled = false))
        assertEquals(ColorSchemeMode.MonetLight, resolveColorSchemeMode(useDarkTheme = false, isAmoled = true))
        assertEquals(ColorSchemeMode.MonetDark, resolveColorSchemeMode(useDarkTheme = true, isAmoled = false))
        assertEquals(ColorSchemeMode.Dark, resolveColorSchemeMode(useDarkTheme = true, isAmoled = true))
    }
}
