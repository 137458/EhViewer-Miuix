package com.ehviewer.core.ui.component

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back

class UiIconTest {
    @Test
    fun `vector variant retains its image vector`() {
        val vector = ImageVector.Builder(
            name = "test",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).build()

        val icon = UiIcon.Vector(vector)

        assertSame(vector, icon.imageVector)
    }

    @Test
    fun `symbol variant keeps the library default weight`() {
        val symbol = MiuixIcons.Symbol.Back

        val icon = UiIcon.Symbol(symbol)

        assertSame(symbol, icon.symbol)
        assertEquals(symbol.defaultWeight, icon.weight)
    }

    @Test
    fun `symbol variant retains an explicit weight`() {
        val symbol = MiuixIcons.Symbol.Back
        val requestedWeight = symbol.maxWeight

        val icon = UiIcon.Symbol(symbol, weight = requestedWeight)

        assertSame(symbol, icon.symbol)
        assertEquals(requestedWeight, icon.weight)
    }
}
