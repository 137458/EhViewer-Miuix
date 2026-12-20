package com.hippo.ehviewer

import kotlin.test.Test
import kotlin.test.assertNotEquals

class EhDBImportNameTest {
    @Test
    fun importDatabaseNamesAreUniqueWhenImportsStartInTheSameMillisecond() {
        assertNotEquals(importDatabaseFileName(1234L, 1L), importDatabaseFileName(1234L, 2L))
    }
}
