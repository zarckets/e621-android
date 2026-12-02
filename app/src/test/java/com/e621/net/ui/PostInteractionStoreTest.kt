package com.e621.net.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class PostInteractionStoreTest {
    @Test
    fun `published interaction fields merge into another post copy`() {
        val store = PostInteractionStore()
        store.publish(
            PostUi(id = 42, score = 11, userVote = 1, isFavorited = true, favCount = 8)
        )

        val merged = store.merge(
            PostUi(id = 42, description = "fresh details", score = 2, favCount = 3)
        )

        assertEquals("fresh details", merged.description)
        assertEquals(11, merged.score)
        assertEquals(1, merged.userVote)
        assertEquals(8, merged.favCount)
        assertEquals(true, merged.isFavorited)
    }

    @Test
    fun `clear stops applying old account state`() {
        val store = PostInteractionStore()
        store.publish(PostUi(id = 7, isFavorited = true))
        store.clear()

        assertFalse(store.merge(PostUi(id = 7)).isFavorited)
    }

    @Test
    fun `a post favorited in the app is offered as a full row for the favorites list`() {
        val store = PostInteractionStore()
        store.publish(PostUi(id = 99, artist = "someone", isFavorited = true))

        val additions = store.favoritedSnapshotsMissingFrom(presentIds = setOf(1, 2))

        assertEquals(1, additions.size)
        assertEquals(99, additions.first().id)
        assertEquals("someone", additions.first().artist)
    }

    @Test
    fun `favorited rows already in the list are not offered twice`() {
        val store = PostInteractionStore()
        store.publish(PostUi(id = 99, isFavorited = true))

        assertEquals(0, store.favoritedSnapshotsMissingFrom(presentIds = setOf(99)).size)
    }

    @Test
    fun `unfavoriting removes the post from the additions`() {
        val store = PostInteractionStore()
        store.publish(PostUi(id = 99, isFavorited = true))
        store.publish(PostUi(id = 99, isFavorited = false))

        assertEquals(0, store.favoritedSnapshotsMissingFrom(presentIds = emptySet()).size)
    }
}
