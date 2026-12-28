package androidx.compose.foundation.scrollbar

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/**
 * Returns the relative scroll distance needed to reach [targetOffset].
 *
 * Staggered grids expose their real shortest-lane content metrics through
 * [androidx.compose.foundation.ScrollIndicatorState]. Keeping the clamp and
 * subtraction in one pure helper makes the adapter independent of any
 * fictional row/index mapping.
 */
internal fun staggeredGridScrollbarScrollDelta(
    currentOffset: Int,
    targetOffset: Double,
    contentSize: Int,
    viewportSize: Int,
): Float {
    val maxOffset = (contentSize - viewportSize).coerceAtLeast(0).toDouble()
    return (targetOffset.coerceIn(0.0, maxOffset) - currentOffset).toFloat()
}

internal class LazyStaggeredGridScrollbarAdapter(
    private val scrollState: LazyStaggeredGridState,
) : ScrollbarAdapter {

    private val scrollIndicatorState
        get() = scrollState.scrollIndicatorState

    override val scrollOffset: Double
        get() = scrollIndicatorState?.scrollOffset?.toDouble() ?: 0.0

    override val contentSize: Double
        get() = scrollIndicatorState?.contentSize?.toDouble() ?: 0.0

    override val viewportSize: Double
        get() = scrollIndicatorState?.viewportSize?.toDouble() ?: 0.0

    override suspend fun scrollTo(scrollOffset: Double) {
        val indicator = scrollIndicatorState ?: return
        val delta = staggeredGridScrollbarScrollDelta(
            currentOffset = indicator.scrollOffset,
            targetOffset = scrollOffset,
            contentSize = indicator.contentSize,
            viewportSize = indicator.viewportSize,
        )
        if (delta != 0f) {
            scrollState.scrollBy(delta)
        }
    }
}

@Composable
fun rememberScrollbarAdapter(
    scrollState: LazyStaggeredGridState,
    @Suppress("UNUSED_PARAMETER") laneCount: Int,
    @Suppress("UNUSED_PARAMETER") fullLineItemIndices: Set<Int>,
): ScrollbarAdapter = remember(scrollState) {
    // The state-owned ScrollIndicatorState already accounts for lanes, item
    // heights, spacing, padding, and full-line items from the actual layout.
    LazyStaggeredGridScrollbarAdapter(scrollState)
}
