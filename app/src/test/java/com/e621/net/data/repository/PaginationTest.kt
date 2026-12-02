package com.e621.net.data.repository

import com.e621.net.ui.PostUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaginationTest {

    @Test
    fun `the first page carries no page parameter`() {
        assertNull(PageCursor.First.param)
        assertEquals(1, PageCursor.First.numericPage)
        assertFalse(PageCursor.First.usingCursor)
    }

    @Test
    fun `shallow pages stay numeric`() {
        val second = nextPageCursor(PageCursor.First, lastPostId = 900_000)
        assertEquals("2", second?.param)
        assertEquals(2, second?.numericPage)
        assertFalse(second!!.usingCursor)
    }

    @Test
    fun `pagination switches to a cursor at the numeric cap`() {
        val atCap = PageCursor(param = MAX_NUMERIC_PAGE.toString(), numericPage = MAX_NUMERIC_PAGE, usingCursor = false)
        val next = nextPageCursor(atCap, lastPostId = 123_456)
        assertEquals("b123456", next?.param)
        assertNull(next?.numericPage)
        assertTrue(next!!.usingCursor)
    }

    @Test
    fun `just below the cap still uses numbers`() {
        val belowCap = PageCursor(
            param = (MAX_NUMERIC_PAGE - 1).toString(),
            numericPage = MAX_NUMERIC_PAGE - 1,
            usingCursor = false
        )
        val next = nextPageCursor(belowCap, lastPostId = 42)
        assertEquals(MAX_NUMERIC_PAGE.toString(), next?.param)
        assertFalse(next!!.usingCursor)
    }

    @Test
    fun `cursor mode keeps walking older posts`() {
        val cursorPage = cursorPageBefore(500_000)
        assertEquals("b500000", cursorPage.param)
        val next = nextPageCursor(cursorPage, lastPostId = 499_000)
        assertEquals("b499000", next?.param)
        assertTrue(next!!.usingCursor)
    }

    @Test
    fun `pagination stops when there is no id to anchor on`() {
        val atCap = PageCursor(param = MAX_NUMERIC_PAGE.toString(), numericPage = MAX_NUMERIC_PAGE, usingCursor = false)
        assertNull(nextPageCursor(atCap, lastPostId = null))
    }

    @Test
    fun `cursor fallback needs an anchor id`() {
        assertNull(cursorFallback(null))
        assertEquals("b777", cursorFallback(777)?.param)
        assertTrue(cursorFallback(777)!!.usingCursor)
    }

    @Test
    fun `cursor helpers build e621 compatible parameters`() {
        assertEquals("b10", cursorBefore(10))
        assertEquals("a10", cursorAfter(10))
    }

    @Test
    fun `dedupe keeps the first occurrence in order`() {
        val posts = listOf(
            PostUi(id = 3),
            PostUi(id = 1),
            PostUi(id = 3),
            PostUi(id = 2),
            PostUi(id = 1)
        )
        assertEquals(listOf(3, 1, 2), posts.dedupeById(PostUi::id).map { it.id })
    }

    @Test
    fun `dedupe tolerates short lists`() {
        assertEquals(emptyList<PostUi>(), emptyList<PostUi>().dedupeById(PostUi::id))
        val single = listOf(PostUi(id = 5))
        assertEquals(single, single.dedupeById(PostUi::id))
    }

    @Test
    fun `page size stays inside the api limit`() {
        assertTrue(DEFAULT_PAGE_SIZE in 1..320)
        assertEquals(750, MAX_NUMERIC_PAGE)
    }
}
