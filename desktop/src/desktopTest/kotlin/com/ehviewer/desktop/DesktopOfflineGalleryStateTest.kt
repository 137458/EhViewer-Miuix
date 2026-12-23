package com.ehviewer.desktop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DesktopOfflineGalleryStateTest {
    @Test
    fun completeLocalGalleryProvidesOrderedOfflinePages() {
        val links = DesktopOfflineGalleryState.completePageLinks(
            gid = 42L,
            pageCount = 3,
            localPages = mapOf(3 to "page-3.jpg", 1 to "page-1.jpg", 2 to "page-2.jpg"),
        )

        assertEquals(listOf(1, 2, 3), links?.map { it.page })
        assertEquals(listOf("offline://42/1", "offline://42/2", "offline://42/3"), links?.map { it.pageUrl })
    }

    @Test
    fun partialLocalGalleryDoesNotReplaceOnlinePageLinks() {
        assertNull(
            DesktopOfflineGalleryState.completePageLinks(
                gid = 42L,
                pageCount = 3,
                localPages = mapOf(1 to "page-1.jpg", 3 to "page-3.jpg"),
            ),
        )
    }

    @Test
    fun unknownPageCountUsesAContiguousLocalSequence() {
        val links = DesktopOfflineGalleryState.completePageLinks(
            gid = 42L,
            pageCount = 0,
            localPages = mapOf(1 to "page-1.jpg", 2 to "page-2.jpg"),
        )

        assertEquals(listOf(1, 2), links?.map { it.page })
    }
}
