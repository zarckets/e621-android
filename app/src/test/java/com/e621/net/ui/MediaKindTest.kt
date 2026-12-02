package com.e621.net.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaKindTest {

    @Test
    fun `api extension wins over url`() {
        val post = PostUi(id = 1, fileExt = "GIF", fileUrl = "https://cdn/x.webm")
        assertTrue(post.isGifPost)
        assertFalse(post.isVideoPost)
    }

    @Test
    fun `falls back to url extension ignoring query`() {
        val webm = PostUi(id = 1, fileUrl = "https://cdn.example/x.webm?not=ext.gif")
        val decoy = PostUi(id = 2, fileUrl = "https://cdn.example/x.weba?fake=.webm")
        assertTrue(webm.isVideoPost)
        assertFalse(decoy.isVideoPost)
    }

    @Test
    fun `extensionless urls are treated as images`() {
        val post = PostUi(id = 1, fileUrl = "https://cdn.example/file")
        assertFalse(post.isVideoPost)
        assertFalse(post.isGifPost)
    }

    @Test
    fun `effective extension is normalized or null`() {
        assertEquals("webm", PostUi(id = 1, fileExt = "WebM").effectiveFileExt)
        assertNull(PostUi(id = 2).effectiveFileExt)

        assertNull(PostUi(id = 3, fileUrl = "https://cdn.example/a.b.cdefg").effectiveFileExt)
    }
}
