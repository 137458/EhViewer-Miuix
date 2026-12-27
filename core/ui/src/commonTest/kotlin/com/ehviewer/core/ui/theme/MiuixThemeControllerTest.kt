package com.ehviewer.core.ui.theme

import kotlin.test.Test
import kotlin.test.assertEquals
import top.yukonga.miuix.kmp.theme.ColorSchemeMode

class MiuixThemeControllerTest {
    @Test
    fun `system dynamic colors match the resolved app mode except for amoled dark`() {
        assertEquals(ColorSchemeMode.MonetLight, resolveMiuixThemeSpec(useDarkTheme = false, isAmoled = false).colorSchemeMode)
        assertEquals(ColorSchemeMode.MonetLight, resolveMiuixThemeSpec(useDarkTheme = false, isAmoled = true).colorSchemeMode)
        assertEquals(ColorSchemeMode.MonetDark, resolveMiuixThemeSpec(useDarkTheme = true, isAmoled = false).colorSchemeMode)
        assertEquals(ColorSchemeMode.Dark, resolveMiuixThemeSpec(useDarkTheme = true, isAmoled = true).colorSchemeMode)
    }
}
