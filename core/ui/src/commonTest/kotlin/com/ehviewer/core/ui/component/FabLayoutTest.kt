package com.ehviewer.core.ui.component

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FabLayoutTest {
    @Test
    fun expandedControlsAreInactiveWhenFabIsHiddenOrCollapsed() {
        assertEquals(
            false,
            fabExpansionActive(hidden = true, expanded = true),
            "Hidden FAB cannot keep expanded controls active",
        )
        assertEquals(false, fabExpansionActive(hidden = true, expanded = false))
        assertEquals(false, fabExpansionActive(hidden = false, expanded = false))
        assertEquals(true, fabExpansionActive(hidden = false, expanded = true))
    }

    @Test
    fun primaryButtonIsAbsentWhileHiddenAndWhenItsAppearAnimationReachesZero() {
        assertFalse(fabPrimaryVisible(hidden = true, appearProgress = 1f))
        assertFalse(fabPrimaryVisible(hidden = true, appearProgress = 0f))
        assertFalse(fabPrimaryVisible(hidden = false, appearProgress = 0f))
        assertTrue(fabPrimaryVisible(hidden = false, appearProgress = 0.01f))
        assertTrue(fabPrimaryVisible(hidden = false, appearProgress = 1f))
    }
}
