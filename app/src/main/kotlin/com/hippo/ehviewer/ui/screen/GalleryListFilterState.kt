package com.hippo.ehviewer.ui.screen

import com.hippo.ehviewer.client.data.ListUrlBuilder
import com.hippo.ehviewer.ui.main.AdvancedSearchOption

internal fun ListUrlBuilder.toAdvancedSearchOption(): AdvancedSearchOption = AdvancedSearchOption(
    advanceSearch = advanceSearch.coerceAtLeast(0),
    minRating = minRating.coerceAtLeast(0),
    fromPage = pageFrom.coerceAtLeast(0),
    toPage = pageTo.coerceAtLeast(0),
)

internal val ListUrlBuilder.supportsSearchFilters: Boolean
    get() = mode == ListUrlBuilder.MODE_NORMAL || mode == ListUrlBuilder.MODE_SUBSCRIPTION

/**
 * Builds the next list request from the visible search filters.
 * A filter change is a new query, so any paging cursor must be discarded.
 */
internal fun ListUrlBuilder.withSearchFilters(
    category: Int,
    language: Int,
    advancedOption: AdvancedSearchOption,
): ListUrlBuilder = if (supportsSearchFilters) {
    copy().apply {
        setRange(0)
        this.category = category
        this.language = language
        advanceSearch = advancedOption.advanceSearch
        minRating = advancedOption.minRating
        pageFrom = advancedOption.fromPage
        pageTo = advancedOption.toPage
    }
} else {
    this
}
