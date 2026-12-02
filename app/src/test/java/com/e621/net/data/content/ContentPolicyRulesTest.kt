package com.e621.net.data.content

import com.e621.net.ui.PostUi
import com.e621.net.ui.Rating
import com.e621.net.ui.TagCategory
import com.e621.net.ui.TagUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentPolicyRulesTest {

    private fun post(
        id: Int = 1,
        rating: Rating = Rating.SAFE,
        tags: List<String> = emptyList(),
        ext: String? = "png"
    ) = PostUi(
        id = id,
        rating = rating,
        fileExt = ext,
        tags = tags.map { TagUi(name = it, category = TagCategory.GENERAL) }
    )

    @Test
    fun `simple blacklist entries are excluded and sent to the server`() {
        val policy = ContentPolicySnapshot(blacklist = listOf("gore"))
        assertFalse(policy.allows(post(tags = listOf("gore"))))
        assertTrue(policy.allows(post(tags = listOf("fluff"))))

        val query = policy.buildQueryTags("canine")
        assertTrue(query!!.contains("-gore"))
    }

    @Test
    fun `blacklist entries are normalized`() {
        val policy = ContentPolicySnapshot(blacklist = listOf("  Red Fox  ", "UPPER_CASE"))
        assertFalse(policy.allows(post(tags = listOf("red_fox"))))
        assertFalse(policy.allows(post(tags = listOf("upper_case"))))
        assertTrue(policy.allows(post(tags = listOf("red_fox_tail"))))
    }

    @Test
    fun `negated and metatag entries never reach the server`() {

        val policy = ContentPolicySnapshot(
            isLoggedIn = true,
            blacklist = listOf("-gore", "~scat", "rating:e", "  ")
        )
        val query = policy.buildQueryTags(null).orEmpty()

        assertTrue(query.contains("-gore"))
        assertFalse(query.contains("--gore"))
        assertTrue(query.contains("-scat"))
        assertFalse(query.contains("-~scat"))

        assertFalse(query.contains("rating:e"))

        assertFalse(policy.allows(post(tags = listOf("gore"))))
        assertFalse(policy.allows(post(tags = listOf("scat"))))
    }

    @Test
    fun `wildcard star matches any suffix`() {

        val policy = ContentPolicySnapshot(isLoggedIn = true, blacklist = listOf("young_*"))
        assertFalse(policy.allows(post(tags = listOf("young_anthro"))))
        assertFalse(policy.allows(post(tags = listOf("young_"))))
        assertTrue(policy.allows(post(tags = listOf("young"))))
        assertTrue(policy.allows(post(tags = listOf("old_young_thing"))))

        val query = policy.buildQueryTags(null)
        assertTrue(query == null || !query.contains("young_*"))
    }

    @Test
    fun `question mark matches exactly one character`() {
        val policy = ContentPolicySnapshot(isLoggedIn = true, blacklist = listOf("scat?"))
        assertFalse(policy.allows(post(tags = listOf("scats"))))
        assertTrue(policy.allows(post(tags = listOf("scat"))))
        assertTrue(policy.allows(post(tags = listOf("scatss"))))
    }

    @Test
    fun `wildcard patterns escape regex metacharacters`() {
        val policy = ContentPolicySnapshot(blacklist = listOf("a.b*"))
        assertFalse(policy.allows(post(tags = listOf("a.b" + "c"))))

        assertTrue(policy.allows(post(tags = listOf("axbc"))))
    }

    @Test
    fun `comment lines and blanks are ignored`() {
        val policy = ContentPolicySnapshot(isLoggedIn = true, blacklist = listOf("# a note", "", "   "))
        assertTrue(policy.allows(post(tags = listOf("anything"))))
        assertNull(policy.buildQueryTags(null))
    }

    @Test
    fun `safe mode filters the client and the query`() {
        val policy = ContentPolicySnapshot(safeMode = true)
        assertTrue(policy.allows(post(rating = Rating.SAFE)))
        assertFalse(policy.allows(post(rating = Rating.QUESTIONABLE)))
        assertFalse(policy.allows(post(rating = Rating.EXPLICIT)))

        val query = policy.buildQueryTags(null)!!
        assertTrue(query.contains("rating:s"))
    }

    @Test
    fun `rating filters map onto the right rating query`() {
        assertTrue(
            ContentPolicySnapshot(ratingFilter = "safe_questionable")
                .buildQueryTags(null)!!.contains("-rating:e")
        )
        assertTrue(
            ContentPolicySnapshot(ratingFilter = "explicit_only")
                .buildQueryTags(null)!!.contains("rating:e")
        )
    }

    @Test
    fun `rating filter also filters locally`() {
        val policy = ContentPolicySnapshot(ratingFilter = "safe_questionable")
        assertTrue(policy.allows(post(rating = Rating.QUESTIONABLE)))
        assertFalse(policy.allows(post(rating = Rating.EXPLICIT)))
    }

    @Test
    fun `media toggles filter locally and in the query`() {
        val policy = ContentPolicySnapshot(showGifs = false, showVideos = false)
        assertFalse(policy.allows(post(ext = "gif")))
        assertFalse(policy.allows(post(ext = "webm")))
        assertTrue(policy.allows(post(ext = "png")))

        val query = policy.buildQueryTags(null)!!
        assertTrue(query.contains("-type:gif"))
        assertTrue(query.contains("-type:webm"))
    }

    @Test
    fun `anonymous users lose restricted tags locally and in the query`() {
        val policy = ContentPolicySnapshot(isLoggedIn = false)
        assertFalse(policy.allows(post(tags = listOf("young"))))
        assertFalse(policy.allows(post(tags = listOf("cub"))))

        val query = policy.buildQueryTags(null)!!
        assertTrue(query.contains("-young"))
        assertTrue(query.contains("-cub"))
    }

    @Test
    fun `signed-in users can see tags that are blocked anonymously`() {
        val policy = ContentPolicySnapshot(isLoggedIn = true)
        assertTrue(policy.allows(post(tags = listOf("young"))))
        assertFalse(policy.buildQueryTags(null)?.contains("-young") == true)
    }

    @Test
    fun `requested tags come first and are preserved`() {
        val policy = ContentPolicySnapshot(isLoggedIn = true)
        assertNull(policy.buildQueryTags("   "))
        assertEquals("canine solo", policy.buildQueryTags("canine solo"))
    }

    @Test
    fun `anonymous query always carries the safeguarding exclusions`() {
        val query = ContentPolicySnapshot(isLoggedIn = false).buildQueryTags(null)
        assertTrue(query!!.startsWith("-young"))
        assertTrue(query.contains("-cub"))
    }

    @Test
    fun `additional blacklist entries are merged without duplicates`() {
        val policy = ContentPolicySnapshot(blacklist = listOf("gore")).withAdditionalBlacklist(
            listOf("gore", "scat")
        )
        assertEquals(listOf("gore", "scat"), policy.blacklist)
    }

    @Test
    fun `empty additional blacklist returns the same snapshot`() {
        val policy = ContentPolicySnapshot(blacklist = listOf("gore"))
        assertEquals(policy, policy.withAdditionalBlacklist(emptyList()))
    }

    @Test
    fun `filter removes blocked posts and keeps the rest in order`() {
        val policy = ContentPolicySnapshot(blacklist = listOf("gore"), ratingFilter = "safe_only")
        val posts = listOf(
            post(id = 1, tags = listOf("gore")),
            post(id = 2),
            post(id = 3, rating = Rating.EXPLICIT),
            post(id = 4, tags = listOf("fluff"))
        )
        assertEquals(listOf(2, 4), policy.filter(posts).map { it.id })
    }
}
