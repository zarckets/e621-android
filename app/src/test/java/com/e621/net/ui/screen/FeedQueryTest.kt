package com.e621.net.ui.screen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class FeedQueryTest {
    @Test
    fun timeRangeAddsDateMetatagWithoutReplacingSort() {
        val tags = buildFeedTags(
            sortOrder = "score",
            timeRange = "week",
            initialTags = "fox"
        )

        assertEquals("order:score date:week fox", tags)
        assertFalse("order:week" in tags)
    }
}
