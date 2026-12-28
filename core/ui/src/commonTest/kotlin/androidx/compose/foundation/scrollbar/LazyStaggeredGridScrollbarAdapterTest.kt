package androidx.compose.foundation.scrollbar

import kotlin.test.Test
import kotlin.test.assertEquals

class LazyStaggeredGridScrollbarAdapterTest {

    @Test
    fun `scroll delta uses real content metrics and clamps to range`() {
        assertEquals(
            1463f,
            staggeredGridScrollbarScrollDelta(
                currentOffset = 137,
                targetOffset = 1800.0,
                contentSize = 2000,
                viewportSize = 400,
            ),
        )
        assertEquals(
            -137f,
            staggeredGridScrollbarScrollDelta(
                currentOffset = 137,
                targetOffset = -1.0,
                contentSize = 2000,
                viewportSize = 400,
            ),
        )
        assertEquals(
            1463f,
            staggeredGridScrollbarScrollDelta(
                currentOffset = 137,
                targetOffset = 5000.0,
                contentSize = 2000,
                viewportSize = 400,
            ),
        )
    }

    @Test
    fun `content shorter than viewport has no scroll range`() {
        assertEquals(
            -120f,
            staggeredGridScrollbarScrollDelta(
                currentOffset = 120,
                targetOffset = 500.0,
                contentSize = 300,
                viewportSize = 400,
            ),
        )
    }
}
