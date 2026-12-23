package com.ehviewer.desktop

import com.ehviewer.core.database.client.GalleryDetailPageLinksParser

internal object DesktopOfflineGalleryState {
    fun completePageLinks(
        gid: Long,
        pageCount: Int,
        localPages: Map<Int, *>,
    ): List<GalleryDetailPageLinksParser.PageLink>? {
        val effectiveCount = if (pageCount > 0) {
            pageCount
        } else {
            localPages.keys.maxOrNull()?.takeIf { max -> max > 0 && (1..max).all { it in localPages } } ?: return null
        }
        if ((1..effectiveCount).any { it !in localPages }) return null
        return (1..effectiveCount).map { page ->
            GalleryDetailPageLinksParser.PageLink(
                page = page,
                pToken = "",
                pageUrl = "offline://$gid/$page",
            )
        }
    }
}
