package com.e621.net.ui.components

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpressiveComponentTest {

    @Test
    fun `counts below a thousand are not abbreviated`() {
        assertEquals("0", formatCount(0))
        assertEquals("7", formatCount(7))
        assertEquals("999", formatCount(999))
    }

    @Test
    fun `counts get compacted once they get long`() {
        assertEquals("1.5k", formatCount(1_500))
        assertEquals("9.9k", formatCount(9_900))
        assertEquals("12k", formatCount(12_345))
        assertEquals("999k", formatCount(999_400))
        assertEquals("1.5m", formatCount(1_500_000))
    }

    @Test
    fun `negative counts keep their sign`() {
        assertEquals("-42", formatCount(-42))
        assertEquals("-1.5k", formatCount(-1_500))
    }

    @Test
    fun `spoiler mask uses the block glyph and clamps its length`() {
        val mask = spoilerMask("short")
        assertEquals(DTextParser.SPOILER_MASK.repeat(5), mask)
        assertEquals(4, spoilerMask("abc").length)
        assertEquals(24, spoilerMask("x".repeat(200)).length)
        assertTrue(mask.all { character -> character.toString() == DTextParser.SPOILER_MASK })
    }
    @Test
    fun `spoiler mask ignores surrounding whitespace`() {
        assertEquals(spoilerMask("abcd"), spoilerMask("  abcd  "))
    }

    @Test
    fun `bento leading and trailing cells mirror each other`() {
        val shapes = com.e621.net.ui.theme.E6ShapesDefaults
        val leading = bentoShapeFor(BentoCellPosition.Leading, BentoOrder.First, shapes)
        val trailing = bentoShapeFor(BentoCellPosition.Trailing, BentoOrder.Last, shapes)
        assertEquals(shapes.bentoPrimary, leading)
        assertEquals(shapes.bentoSecondary, trailing)
    }

    @Test
    fun `bento solo cell uses the primary composite`() {
        val shapes = com.e621.net.ui.theme.E6ShapesDefaults
        assertEquals(
            shapes.bentoPrimary,
            bentoShapeFor(BentoCellPosition.Solo, BentoOrder.First, shapes)
        )
        assertEquals(
            shapes.bentoSecondary,
            bentoShapeFor(BentoCellPosition.Solo, BentoOrder.Last, shapes)
        )
    }

    @Test
    fun `bento middle cells stay compact`() {
        val shapes = com.e621.net.ui.theme.E6ShapesDefaults
        assertEquals(
            shapes.bentoCellCompact,
            bentoShapeFor(BentoCellPosition.RowMiddle, BentoOrder.Middle, shapes)
        )
    }

    @Test
    fun `pan is clamped to the scaled bounds`() {
        val bounds = clampPan(Offset(500f, 500f), containerWidth = 100, containerHeight = 200, scale = 2f)
        assertEquals(50f, bounds.x, 0.01f)
        assertEquals(100f, bounds.y, 0.01f)
    }

    @Test
    fun `pan is pinned to the centre when not zoomed`() {
        val bounds = clampPan(Offset(120f, -80f), containerWidth = 100, containerHeight = 200, scale = 1f)
        assertEquals(Offset.Zero, bounds)
    }

    @Test
    fun `hi-res swap only happens when a hi-res model exists`() {
        assertFalse(resolveHiResUsage(current = false, scale = 3f, hasHiRes = false))
    }

    @Test
    fun `hi-res swap uses a threshold to start and then stays put`() {
        assertFalse(resolveHiResUsage(current = false, scale = 1.2f, hasHiRes = true))
        assertTrue(resolveHiResUsage(current = false, scale = 1.3f, hasHiRes = true))

        assertTrue(resolveHiResUsage(current = true, scale = 1.06f, hasHiRes = true))
        assertTrue(resolveHiResUsage(current = true, scale = 1.05f, hasHiRes = true))
        assertTrue(resolveHiResUsage(current = true, scale = 1f, hasHiRes = true))
    }

    @Test
    fun `dock hides only after the scroll threshold is crossed`() {
        assertEquals(
            DockVisibility.Visible,
            resolveDockVisibility(DockVisibility.Visible, deltaY = 8f)
        )
        assertEquals(
            DockVisibility.Hidden,
            resolveDockVisibility(DockVisibility.Visible, deltaY = 40f)
        )
    }

    @Test
    fun `dock returns as soon as the user scrolls up past half the threshold`() {

        assertEquals(
            DockVisibility.Hidden,
            resolveDockVisibility(DockVisibility.Hidden, deltaY = -8f)
        )
        assertEquals(
            DockVisibility.Visible,
            resolveDockVisibility(DockVisibility.Hidden, deltaY = -20f)
        )
    }

    @Test
    fun `dock stays hidden while scrolling further down`() {
        assertEquals(
            DockVisibility.Hidden,
            resolveDockVisibility(DockVisibility.Hidden, deltaY = 60f)
        )
    }

    @Test
    fun `playback time is formatted as m ss`() {
        assertEquals("0:00", formatPlaybackTime(0L))
        assertEquals("0:00", formatPlaybackTime(-5L))
        assertEquals("0:07", formatPlaybackTime(7_400L))
        assertEquals("1:05", formatPlaybackTime(65_000L))
        assertEquals("1:02:03", formatPlaybackTime(3_723_000L))
    }

    @Test
    fun `seek targets never go negative or past the duration`() {
        assertEquals(0L, resolveSeekTarget(position = 3_000L, duration = 60_000L, delta = -10_000L))
        assertEquals(60_000L, resolveSeekTarget(position = 55_000L, duration = 60_000L, delta = 10_000L))
        assertEquals(15_000L, resolveSeekTarget(position = 5_000L, duration = 60_000L, delta = 10_000L))
    }

    @Test
    fun `seek tolerates an unknown duration`() {
        assertEquals(15_000L, resolveSeekTarget(position = 5_000L, duration = -1L, delta = 10_000L))
        assertEquals(0L, resolveSeekTarget(position = 3_000L, duration = -1L, delta = -10_000L))
    }

    @Test
    fun `preview aspect ratio falls back to square when dimensions are unknown`() {
        assertEquals(1f, previewAspectRatio(com.e621.net.ui.PostUi(id = 1)), 0.001f)
        assertEquals(
            1.5f,
            previewAspectRatio(com.e621.net.ui.PostUi(id = 1, width = 1500, height = 1000)),
            0.001f
        )
    }

    @Test
    fun `rating shorthands are the single letters used by compact pills`() {
        assertEquals("S", com.e621.net.ui.Rating.SAFE.shorthand)
        assertEquals("Q", com.e621.net.ui.Rating.QUESTIONABLE.shorthand)
        assertEquals("E", com.e621.net.ui.Rating.EXPLICIT.shorthand)
    }
}
