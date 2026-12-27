package com.ehviewer.core.database.dao

import kotlin.test.Test
import kotlin.test.assertEquals

class LikePatternTest {
    @Test
    fun escapesSqlLikeWildcardsAndEscapeCharacter() {
        assertEquals("""name\_50\%\\folder""", escapeLikeLiteral("name_50%\\folder"))
    }

    @Test
    fun leavesOrdinaryTextUnchanged() {
        assertEquals("Gallery needle", escapeLikeLiteral("Gallery needle"))
    }
}
