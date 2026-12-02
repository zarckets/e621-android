package com.e621.net.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LoadMoreEffectTest {

    @Test
    fun triggersOnlyInsidePrefetchWindow() {
        assertFalse(isNearEnd(totalItems = 100, lastVisibleIndex = 90, prefetchDistance = 8))
        assertTrue(isNearEnd(totalItems = 100, lastVisibleIndex = 92, prefetchDistance = 8))
        assertTrue(isNearEnd(totalItems = 100, lastVisibleIndex = 99, prefetchDistance = 8))
    }

    @Test
    fun rejectsEmptyOrInvisibleListsAndHandlesShortLists() {
        assertFalse(isNearEnd(totalItems = 0, lastVisibleIndex = 0))
        assertFalse(isNearEnd(totalItems = 20, lastVisibleIndex = -1))
        assertTrue(isNearEnd(totalItems = 3, lastVisibleIndex = 0, prefetchDistance = 8))
    }
}
