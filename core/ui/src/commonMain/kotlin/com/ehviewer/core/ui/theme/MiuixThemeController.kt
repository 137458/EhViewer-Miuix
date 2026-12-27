package com.ehviewer.core.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import top.yukonga.miuix.kmp.theme.ThemeController

// 常规明暗模式使用平台 Monet 色板；AMOLED 深色保留显式纯黑色板。
@Composable
fun rememberMiuixThemeController(useDarkTheme: Boolean, isAmoled: Boolean): ThemeController = remember(useDarkTheme, isAmoled) {
    resolveMiuixThemeSpec(useDarkTheme, isAmoled).toThemeController()
}
