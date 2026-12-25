package com.hippo.ehviewer.ui.coui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.itos.coui.theme.CouiColorScheme
import com.itos.coui.theme.CouiTheme as CouiKitTheme
import com.itos.coui.theme.CouiTypography
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.TextStyles

internal fun resolveCouiDarkTheme(mode: ColorSchemeMode?, systemDark: Boolean): Boolean = when (mode) {
    null -> systemDark
    ColorSchemeMode.System, ColorSchemeMode.MonetSystem -> systemDark
    ColorSchemeMode.Light, ColorSchemeMode.MonetLight -> false
    ColorSchemeMode.Dark, ColorSchemeMode.MonetDark -> true
}

/**
 * Adapts the existing Miuix palette to COUI for an isolated Android route.
 *
 * The app still owns the root theme. COUI only receives a local copy of the same
 * semantic colors, so introducing a COUI page cannot change the rest of the app.
 */
internal fun couiColorSchemeOf(colors: Colors, isDark: Boolean): CouiColorScheme {
    val accentOnSurface = if (isDark) colors.onPrimaryVariant else colors.primary
    return CouiColorScheme(
        accent = colors.primary,
        onAccent = colors.onPrimary,
        surface = colors.surface,
        container = colors.surfaceContainer,
        onSurface = colors.onSurface,
        onSurfaceVariant = colors.onSurfaceVariantSummary,
        outlineVariant = colors.dividerLine,
        accentOnSurface = accentOnSurface,
        menuSurface = colors.surfaceContainer,
        checkboxAccent = colors.primary,
        menuCheckboxAccent = accentOnSurface,
        background = colors.background,
        card = if (isDark) colors.surfaceContainerHigh else colors.surfaceContainer,
        controlAccentOverride = resolveCouiControlAccent(colors.primary),
    )
}

internal fun resolveCouiControlAccent(accent: Color): Color {
    if (accent.luminance() <= COUI_CONTROL_ACCENT_MAX_LUMINANCE) return Color.Unspecified
    var low = 0f
    var high = 1f
    repeat(8) {
        val mid = (low + high) * 0.5f
        if (lerp(accent, Color.Black, mid).luminance() > COUI_CONTROL_ACCENT_TARGET_LUMINANCE) {
            low = mid
        } else {
            high = mid
        }
    }
    return lerp(accent, Color.Black, high)
}

internal fun resolveCouiMaterialTint(mode: ColorSchemeMode?, surface: Color): Color = if (mode == ColorSchemeMode.Dark) Color.Transparent else surface

@Composable
fun EhCouiTheme(content: @Composable () -> Unit) {
    val colors = MiuixTheme.colorScheme
    val colorSchemeMode = MiuixTheme.colorSchemeMode
    val isDark = resolveCouiDarkTheme(colorSchemeMode, isSystemInDarkTheme())
    val textStyles = MiuixTheme.textStyles
    val colorScheme = remember(colors, isDark) { couiColorSchemeOf(colors, isDark) }
    val typography = remember(textStyles) {
        CouiTypography(
            body = textStyles.body1,
            label = textStyles.footnote1,
            menuItem = textStyles.body2,
            chipLabelFontFamily = textStyles.body2.fontFamily,
            dialogTitleFontFamily = textStyles.title4.fontFamily,
            dialogMessageFontFamily = textStyles.body2.fontFamily,
            dialogButtonFontFamily = textStyles.body1.fontFamily,
            dialogInputFontFamily = textStyles.body1.fontFamily,
            dialogCounterFontFamily = textStyles.footnote1.fontFamily,
        )
    }
    CouiKitTheme(
        darkTheme = isDark,
        colorScheme = colorScheme,
        typography = typography,
        materialTint = resolveCouiMaterialTint(colorSchemeMode, colors.surface),
        content = content,
    )
}

private const val COUI_CONTROL_ACCENT_MAX_LUMINANCE = 0.36f
private const val COUI_CONTROL_ACCENT_TARGET_LUMINANCE = 0.28f
