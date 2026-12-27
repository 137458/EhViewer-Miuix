package com.hippo.ehviewer.ui.screen

import com.hippo.ehviewer.client.EhUtils
import com.hippo.ehviewer.client.data.ListUrlBuilder
import com.hippo.ehviewer.ui.main.AdvanceTable
import com.hippo.ehviewer.ui.main.AdvancedSearchOption
import kotlin.test.Test
import kotlin.test.assertEquals

class GalleryListFilterStateTest {

    @Test
    fun searchFiltersAreSupportedOnlyByModesThatIncludeThemInRequests() {
        assertEquals(true, ListUrlBuilder(mode = ListUrlBuilder.MODE_NORMAL).supportsSearchFilters)
        assertEquals(true, ListUrlBuilder(mode = ListUrlBuilder.MODE_SUBSCRIPTION).supportsSearchFilters)
        assertEquals(false, ListUrlBuilder(mode = ListUrlBuilder.MODE_UPLOADER).supportsSearchFilters)
        assertEquals(false, ListUrlBuilder(mode = ListUrlBuilder.MODE_TAG).supportsSearchFilters)
        assertEquals(false, ListUrlBuilder(mode = ListUrlBuilder.MODE_WHATS_HOT).supportsSearchFilters)
        assertEquals(false, ListUrlBuilder(mode = ListUrlBuilder.MODE_IMAGE_SEARCH).supportsSearchFilters)
        assertEquals(false, ListUrlBuilder(mode = ListUrlBuilder.MODE_TOPLIST).supportsSearchFilters)
    }

    @Test
    fun advancedSearchOptionFromUrlBuilder_restoresSavedSearchFilters() {
        val builder = ListUrlBuilder().apply {
            advanceSearch = AdvanceTable.SH or AdvanceTable.SFU
            minRating = 4
            pageFrom = 20
            pageTo = 100
        }

        assertEquals(
            AdvancedSearchOption(
                advanceSearch = AdvanceTable.SH or AdvanceTable.SFU,
                minRating = 4,
                fromPage = 20,
                toPage = 100,
            ),
            builder.toAdvancedSearchOption(),
        )
    }

    @Test
    fun advancedSearchOptionFromUrlBuilder_clearsUnsetSentinelValues() {
        assertEquals(AdvancedSearchOption(), ListUrlBuilder().toAdvancedSearchOption())
    }

    @Test
    fun applyingSearchFilters_resetsPagingAndSynchronizesAllFields() {
        val original = ListUrlBuilder(keyword = "cats").apply {
            setIndex("7")
        }
        val advanced = AdvancedSearchOption(
            advanceSearch = AdvanceTable.SH or AdvanceTable.SFU,
            minRating = 4,
            fromPage = 20,
            toPage = 100,
        )

        val updated = original.withSearchFilters(
            category = EhUtils.MANGA,
            language = 2,
            advancedOption = advanced,
        )

        assertEquals(
            ListUrlBuilder(
                category = EhUtils.MANGA,
                keyword = "cats",
                language = 2,
                advanceSearch = advanced.advanceSearch,
                minRating = advanced.minRating,
                pageFrom = advanced.fromPage,
                pageTo = advanced.toPage,
            ),
            updated,
        )
    }

    @Test
    fun applyingSearchFilters_replacesPreviousAdvancedSearchValues() {
        val original = ListUrlBuilder().apply {
            advanceSearch = AdvanceTable.STO
            minRating = 5
            pageFrom = 30
            pageTo = 60
        }

        val updated = original.withSearchFilters(
            category = EhUtils.ALL_CATEGORY,
            language = -1,
            advancedOption = AdvancedSearchOption(),
        )

        assertEquals(
            ListUrlBuilder(
                category = EhUtils.ALL_CATEGORY,
                advanceSearch = 0,
                minRating = 0,
                pageFrom = 0,
                pageTo = 0,
            ),
            updated,
        )
    }

    @Test
    fun applyingSearchFilters_doesNotMutateModesThatIgnoreSearchFilters() {
        val original = ListUrlBuilder(mode = ListUrlBuilder.MODE_UPLOADER, keyword = "artist").apply {
            setIndex("3")
        }

        val updated = original.withSearchFilters(
            category = EhUtils.MANGA,
            language = 2,
            advancedOption = AdvancedSearchOption(minRating = 4),
        )

        assertEquals(original, updated)
    }
}
