package com.ehviewer.core.ui.component

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class SquircleShapeTest {
    @Test
    fun `disabled Miuix squircle setting resolves to rounded shape`() {
        assertEquals(
            RoundedCornerShape(8.dp),
            resolveEhSquircleShape(cornerRadius = 8.dp, squircleEnabled = false),
        )
    }

    @Test
    fun `enabled Miuix squircle setting resolves to squircle shape`() {
        assertEquals(
            SquircleShape(16.dp),
            resolveEhSquircleShape(cornerRadius = 16.dp, squircleEnabled = true),
        )
    }
}
