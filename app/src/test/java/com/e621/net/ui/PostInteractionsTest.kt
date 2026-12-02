package com.e621.net.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PostInteractionsTest {

    @Test
    fun voteTransitionsUpdateScoreByVoteDelta() {
        val transitions = listOf(
            Triple(0, 1, 1),
            Triple(0, -1, -1),
            Triple(1, 1, -1),
            Triple(-1, -1, 1),
            Triple(1, -1, -2),
            Triple(-1, 1, 2)
        )

        transitions.forEach { (currentVote, requestedVote, expectedDelta) ->
            val original = PostUi(id = 1, score = 10, userVote = currentVote)
            val updated = original.toggleVote(requestedVote)

            assertEquals(10 + expectedDelta, updated.score)
            assertEquals(
                if (currentVote == requestedVote) 0 else requestedVote,
                updated.userVote
            )
        }
    }

    @Test
    fun favoriteToggleUpdatesCountAndNeverGoesNegative() {
        val added = PostUi(id = 1, favCount = 4).toggleFavorite()
        assertTrue(added.isFavorited)
        assertEquals(5, added.favCount)

        val removed = added.toggleFavorite()
        assertFalse(removed.isFavorited)
        assertEquals(4, removed.favCount)

        val clamped = PostUi(id = 2, favCount = 0, isFavorited = true).toggleFavorite()
        assertEquals(0, clamped.favCount)
    }
}
