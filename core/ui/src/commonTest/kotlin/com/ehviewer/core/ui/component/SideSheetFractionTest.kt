package com.ehviewer.core.ui.component

import kotlin.test.Test
import kotlin.test.assertEquals

class SideSheetFractionTest {
    @Test
    fun `zero width anchor range resolves to closed fraction`() {
        assertEquals(0f, calculateSideSheetFraction(0f, 0f, Float.NaN))
    }

    @Test
    fun `fraction is clamped to anchor range`() {
        assertEquals(0f, calculateSideSheetFraction(100f, 0f, 120f))
        assertEquals(1f, calculateSideSheetFraction(100f, 0f, -20f))
        assertEquals(0.5f, calculateSideSheetFraction(100f, 0f, 50f))
    }
}
