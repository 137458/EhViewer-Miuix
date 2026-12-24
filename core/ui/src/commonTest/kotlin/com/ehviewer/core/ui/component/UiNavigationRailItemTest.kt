package com.ehviewer.core.ui.component

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UiNavigationRailItemTest {
    @Test
    fun hidesLabelWhenRailIsCollapsed() {
        assertFalse(shouldShowNavigationRailLabel(expanded = false))
    }

    @Test
    fun showsLabelWhenRailIsExpanded() {
        assertTrue(shouldShowNavigationRailLabel(expanded = true))
    }
}
