package com.ehviewer.core.ui.component

import kotlin.test.Test
import kotlin.test.assertEquals

class RollingNumberTest {
    @Test
    fun formatsIntBoundariesAsUnsignedDigits() {
        assertEquals("2147483648", rollingNumberDigits(Int.MIN_VALUE))
        assertEquals("2147483647", rollingNumberDigits(Int.MAX_VALUE))
        assertEquals("123", rollingNumberDigits(-123))
        assertEquals("123", rollingNumberDigits(123))
    }

    @Test
    fun clampsLengthPaddingWhenTheRequestedWidthIsTooSmall() {
        assertEquals(2, rollingNumberPaddingCount(length = 5, digitCount = 3, isNegative = false))
        assertEquals(1, rollingNumberPaddingCount(length = 5, digitCount = 3, isNegative = true))
        assertEquals(0, rollingNumberPaddingCount(length = 2, digitCount = 3, isNegative = false))
        assertEquals(0, rollingNumberPaddingCount(length = 3, digitCount = 3, isNegative = true))
        assertEquals(0, rollingNumberPaddingCount(length = Int.MIN_VALUE, digitCount = 3, isNegative = false))
        assertEquals(0, rollingNumberPaddingCount(length = Int.MIN_VALUE, digitCount = 10, isNegative = true))
        assertEquals(0, rollingNumberPaddingCount(length = Int.MAX_VALUE, digitCount = Int.MAX_VALUE, isNegative = true))
    }
}
