package com.e621.net.ui.screen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenLogicTest {

    @Test
    fun `feed query always carries the order`() {
        assertEquals("order:hot", buildFeedTags("hot", null, ""))
    }

    @Test
    fun `feed query adds a date window only when one is set`() {
        assertEquals("order:score date:week", buildFeedTags("score", "week", ""))
        assertEquals("order:score", buildFeedTags("score", "", ""))
        assertEquals("order:score", buildFeedTags("score", "   ", ""))
    }

    @Test
    fun `feed query appends user tags last`() {
        assertEquals("order:hot date:day canine", buildFeedTags("hot", "day", " canine "))
    }

    @Test
    fun `sort and time labels resolve, unknown keys fall back`() {
        assertEquals("Hot", sortLabel("hot"))
        assertEquals("Favs", sortLabel("favcount"))
        assertEquals("Hot", sortLabel("nonsense"))
        assertEquals("Week", timeRangeLabel("week"))
        assertNull(timeRangeLabel(""))
        assertNull(timeRangeLabel("   "))
    }

    @Test
    fun `pool progress label is one based and clamped`() {
        assertEquals("1 / 5", poolProgressLabel(0, 5))
        assertEquals("5 / 5", poolProgressLabel(4, 5))
        assertEquals("1", poolProgressLabel(0, 0))
        assertEquals("3", poolProgressLabel(2, 0))
    }

    @Test
    fun `reader scrubber maps fractions to pages`() {
        assertEquals(0, poolPageForFraction(0f, 10))
        assertEquals(9, poolPageForFraction(1f, 10))
        assertEquals(4, poolPageForFraction(0.44f, 10))
        assertEquals(0, poolPageForFraction(0.9f, 1))

        assertEquals(0, poolPageForFraction(-3f, 10))
        assertEquals(9, poolPageForFraction(7f, 10))
    }

    @Test
    fun `file summary combines resolution and extension`() {
        assertEquals("1920×1080 · WEBM", fileSummary(1920, 1080, "webm"))
        assertEquals("640×480", fileSummary(640, 480, null))
        assertEquals("PNG", fileSummary(0, 0, "png"))
        assertEquals("Unknown file", fileSummary(0, 0, null))
    }

    @Test
    fun `search sort options expose stable keys`() {
        val keys = searchSortOptions.map { it.first }

        assertEquals(listOf("id_desc", "score", "favcount"), keys)
        assertEquals(searchSortOptions.size, keys.distinct().size)
    }

    @Test
    fun `comment timestamps degrade gracefully`() {
        assertEquals("", formatCommentTime(""))

        assertEquals("not-a-date", formatCommentTime("not-a-date"))
    }

    @Test
    fun `comment timestamps render relative buckets`() {
        val now = java.time.Instant.now()
        fun ago(seconds: Long) = java.time.OffsetDateTime.ofInstant(
            now.minusSeconds(seconds),
            java.time.ZoneOffset.UTC
        ).toString()

        assertEquals("just now", formatCommentTime(ago(10)))
        assertTrue(formatCommentTime(ago(120)).endsWith("min ago"))
        assertTrue(formatCommentTime(ago(7_200)).endsWith("hr ago"))
        assertTrue(formatCommentTime(ago(172_800)).endsWith("d ago"))
        assertTrue(formatCommentTime(ago(5_184_000)).endsWith("mo ago"))
        assertTrue(formatCommentTime(ago(63_072_000)).endsWith("yr ago"))
    }
}
