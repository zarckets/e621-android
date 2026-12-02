package com.e621.net.data.content

import com.e621.net.ui.PostUi
import com.e621.net.ui.Rating
import com.e621.net.ui.TagUi
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentPolicySnapshotTest {
    @Test
    fun safeQuestionableUsesValidQueryAndRejectsExplicitLocally() {
        val policy = ContentPolicySnapshot(ratingFilter = "safe_questionable", isLoggedIn = true)

        assertTrue("-rating:e" in policy.buildQueryTags("order:hot").orEmpty())
        assertFalse("rating:<=q" in policy.buildQueryTags("order:hot").orEmpty())
        assertTrue(policy.allows(post(rating = Rating.QUESTIONABLE)))
        assertFalse(policy.allows(post(rating = Rating.EXPLICIT)))
    }

    @Test
    fun mediaAndBlacklistAreEnforcedOnReturnedPosts() {
        val policy = ContentPolicySnapshot(
            showImages = false,
            showVideos = true,
            showGifs = false,
            isLoggedIn = true,
            blacklist = listOf("blocked_tag")
        )

        assertTrue(policy.allows(post(fileUrl = "https://cdn.test/file.webm")))
        assertFalse(policy.allows(post(fileUrl = "https://cdn.test/file.gif?x=1")))
        assertFalse(policy.allows(post(fileUrl = "https://cdn.test/file.jpg")))
        assertFalse(policy.allows(post(fileUrl = "https://cdn.test/file.webm", tags = listOf("blocked_tag"))))
    }

    @Test
    fun wildcardBlacklistEntriesMatchClientSideAndStayOffTheServerQuery() {
        val policy = ContentPolicySnapshot(blacklist = listOf("bad_*"))

        assertFalse(policy.allows(post(tags = listOf("bad_thing"))))
        assertTrue(policy.allows(post(tags = listOf("good_thing"))))
        assertFalse("-bad_*" in policy.buildQueryTags("order:hot").orEmpty())
        assertFalse("-bad_thing" in policy.buildQueryTags("order:hot").orEmpty())
    }

    @Test
    fun anonymousSafetyTagsAreRejectedEvenIfApiReturnsThem() {
        val anonymous = ContentPolicySnapshot(isLoggedIn = false)
        val authenticated = ContentPolicySnapshot(isLoggedIn = true)
        val post = post(tags = listOf("cub"))

        assertFalse(anonymous.allows(post))
        assertTrue(authenticated.allows(post))
    }

    private fun post(
        rating: Rating = Rating.SAFE,
        fileUrl: String = "https://cdn.test/file.jpg",
        tags: List<String> = emptyList()
    ) = PostUi(
        id = 1,
        rating = rating,
        fileUrl = fileUrl,
        tags = tags.map { TagUi(it) }
    )
}
