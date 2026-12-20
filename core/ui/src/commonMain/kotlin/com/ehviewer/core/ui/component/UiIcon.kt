package com.ehviewer.core.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.theme.LocalContentColor

sealed interface UiIcon {
    data class Vector(val imageVector: ImageVector) : UiIcon

    data class Symbol(
        val symbol: VariableSymbol,
        val weight: Float = symbol.defaultWeight,
    ) : UiIcon
}

@Composable
fun UiIconRenderer(
    icon: UiIcon,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    when (icon) {
        is UiIcon.Vector -> top.yukonga.miuix.kmp.basic.Icon(
            imageVector = icon.imageVector,
            contentDescription = contentDescription,
            modifier = modifier,
            tint = tint,
        )
        is UiIcon.Symbol -> MiuixSymbolIcon(
            symbol = icon.symbol,
            contentDescription = contentDescription,
            modifier = modifier,
            tint = tint,
            weight = icon.weight,
        )
    }
}
