package com.e621.net.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuickActionTest {

    private val threshold = 56f

    @Test
    fun `a drag under the threshold is not an action`() {
        assertNull(resolveQuickAction(10f, 0f, threshold))
        assertNull(resolveQuickAction(0f, -30f, threshold))
        assertNull(resolveQuickAction(40f, 40f, threshold))
    }

    @Test
    fun `the dominant axis decides the action`() {
        assertEquals(QuickAction.Like, resolveQuickAction(-200f, 10f, threshold))
        assertEquals(QuickAction.Download, resolveQuickAction(200f, 10f, threshold))
        assertEquals(QuickAction.Share, resolveQuickAction(10f, -200f, threshold))
        assertEquals(QuickAction.Open, resolveQuickAction(10f, 200f, threshold))
    }

    @Test
    fun `a diagonal drag goes to the larger component`() {
        assertEquals(QuickAction.Download, resolveQuickAction(120f, -80f, threshold))

        assertEquals(QuickAction.Open, resolveQuickAction(-80f, 120f, threshold))
        assertEquals(QuickAction.Like, resolveQuickAction(-90f, 70f, threshold))
    }

    @Test
    fun `exactly at the threshold counts`() {
        assertEquals(QuickAction.Like, resolveQuickAction(-threshold, 0f, threshold))
        assertEquals(QuickAction.Open, resolveQuickAction(0f, threshold, threshold))
    }
}
