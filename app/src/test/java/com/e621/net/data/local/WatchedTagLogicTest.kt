package com.e621.net.data.local

import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchedTagLogicTest {

    @Test
    fun `tag normalization is locale stable and collapses whitespace`() {
        assertEquals("mixed_case_tag", normalizeWatchedTag("  MiXeD\tCase  Tag  "))
    }

    @Test
    fun `full page newer than cursor continues from oldest raw id`() {
        assertEquals(
            "b101",
            nextWatchedTagPage(
                postIds = listOf(105, 103, 101),
                previousPostId = 100,
                pageSize = 3
            )
        )
    }

    @Test
    fun `paging stops once cursor is reached or page is short`() {
        assertNull(
            nextWatchedTagPage(
                postIds = listOf(105, 100, 99),
                previousPostId = 100,
                pageSize = 3
            )
        )
        assertNull(
            nextWatchedTagPage(
                postIds = listOf(105, 104),
                previousPostId = 100,
                pageSize = 3
            )
        )
    }

    @Test
    fun `only transient failures request a retry`() {
        assertTrue(isTransientWatchedTagFailure(IOException("offline")))
        assertTrue(
            isTransientWatchedTagFailure(
                IllegalStateException("wrapped", IOException("offline"))
            )
        )
        assertFalse(isTransientWatchedTagFailure(IllegalArgumentException("bad tag")))
    }
}
