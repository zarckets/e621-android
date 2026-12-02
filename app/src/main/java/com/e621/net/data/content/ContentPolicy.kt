package com.e621.net.data.content

import com.e621.net.data.local.AuthDataStore
import com.e621.net.data.local.BlacklistDataStore
import com.e621.net.ui.PostUi
import com.e621.net.ui.Rating
import com.e621.net.ui.effectiveFileExt
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first

class ContentBlockedException(postId: Int) : Exception(
    "Post $postId is hidden by your content settings."
)

data class ContentPolicySnapshot(
    val ratingFilter: String = "all",
    val showImages: Boolean = true,
    val showVideos: Boolean = true,
    val showGifs: Boolean = true,
    val safeMode: Boolean = false,
    val isLoggedIn: Boolean = false,
    val blacklist: List<String> = emptyList()
) {
    fun filter(posts: List<PostUi>): List<PostUi> {
        val blockedMatchers = normalizedBlacklist().map(::tagMatcher)
        return posts.filter { allows(it, blockedMatchers) }
    }

    fun allows(post: PostUi): Boolean = allows(post, normalizedBlacklist().map(::tagMatcher))

    private fun allows(post: PostUi, blockedMatchers: List<(String) -> Boolean>): Boolean {
        if (!allowsRating(post.rating) || !allowsMedia(post.effectiveFileExt)) return false

        val postTags = post.tags.asSequence().map { normalizeTag(it.name) }.toHashSet()
        if (!isLoggedIn && postTags.any { it in ANONYMOUS_BLOCKED_TAGS }) return false

        return blockedMatchers.none { matcher -> postTags.any(matcher) }
    }

    fun buildQueryTags(requestedTags: String?): String? = buildList {        requestedTags?.trim()?.takeIf(String::isNotEmpty)?.let(::add)

        when {
            safeMode || ratingFilter.equals("safe_only", ignoreCase = true) -> add("rating:s")
            ratingFilter.equals("safe_questionable", ignoreCase = true) -> add("-rating:e")
            ratingFilter.equals("explicit_only", ignoreCase = true) -> add("rating:e")
        }

        if (!showImages) add("-type:jpg -type:png -type:webp -type:swf")
        if (!showVideos) add("-type:webm -type:mp4 -type:mov -type:m4v")
        if (!showGifs) add("-type:gif")

        if (!isLoggedIn) {
            add(ANONYMOUS_BLOCKED_TAGS.joinToString(" ") { "-$it" })
        }

        normalizedBlacklist()
            .filter(SIMPLE_TAG::matches)
            .forEach { add("-$it") }
    }.joinToString(" ").ifBlank { null }

    fun withAdditionalBlacklist(entries: List<String>): ContentPolicySnapshot {
        if (entries.isEmpty()) return this
        return copy(blacklist = (blacklist + entries).distinct())
    }

    fun allowsDiscoveryTag(name: String): Boolean {
        val restrictive = safeMode ||
            ratingFilter.equals("safe_only", ignoreCase = true) ||
            ratingFilter.equals("safe_questionable", ignoreCase = true)
        if (!restrictive) return true
        return normalizeTag(name) !in EXPLICIT_DISCOVERY_TAGS
    }

    fun allowsRating(rating: Rating): Boolean = when {
        safeMode || ratingFilter.equals("safe_only", ignoreCase = true) -> rating == Rating.SAFE
        ratingFilter.equals("safe_questionable", ignoreCase = true) -> rating != Rating.EXPLICIT
        ratingFilter.equals("explicit_only", ignoreCase = true) -> rating == Rating.EXPLICIT
        else -> true
    }

    private fun allowsMedia(extension: String?): Boolean = when (extension) {
        "gif" -> showGifs
        "webm", "mp4", "mov", "m4v" -> showVideos
        else -> showImages
    }

    private fun normalizedBlacklist(): Set<String> = blacklist.asSequence()
        .mapNotNull(::normalizeBlacklistEntry)
        .toSet()

    private companion object {
        val SIMPLE_TAG = Regex("[a-z0-9_~.'-]+")

        val EXPLICIT_DISCOVERY_TAGS = setOf(
            "genitals", "penis", "vagina", "pussy", "clitoris", "testicles", "scrotum", "anus",
            "ass", "breasts", "nipples", "erection", "sex", "vaginal_sex", "anal_sex", "oral_sex",
            "group_sex", "penis_in_pussy", "penetration", "cum", "semen", "ejaculation", "orgasm",
            "masturbation", "fingering", "dildo", "vibrator", "sex_toy", "bukkake", "facial",
            "aroused", "nude", "presenting", "spread_legs", "bondage", "bdsm", "fetish", "explicit"
        )

        val ANONYMOUS_BLOCKED_TAGS = setOf(
            "young",
            "young_anthro",
            "young_human",
            "young_feral",
            "young_taur",
            "young_solo",
            "young_female",
            "young_male",
            "loli",
            "shota",
            "cub",
            "toddler",
            "child",
            "baby"
        )

        fun normalizeTag(value: String): String = value.trim().lowercase().replace(' ', '_')

        fun normalizeBlacklistEntry(raw: String): String? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || trimmed.startsWith('#')) return null
            val cleaned = trimmed.removePrefix("-").removePrefix("~").trim()
            if (cleaned.isEmpty()) return null
            val normalized = normalizeTag(cleaned)
            if (normalized.isEmpty() || ':' in normalized) return null
            return normalized
        }

        fun tagMatcher(pattern: String): (String) -> Boolean {
            if ('*' !in pattern && '?' !in pattern) return { it == pattern }
            val builder = StringBuilder("^")
            pattern.forEach { ch ->
                when (ch) {
                    '*' -> builder.append(".*")
                    '?' -> builder.append('.')
                    else -> builder.append(Regex.escape(ch.toString()))
                }
            }
            builder.append('$')
            val regex = Regex(builder.toString())
            return { regex.matches(it) }
        }
    }
}

private data class ContentPreferences(
    val ratingFilter: String,
    val showImages: Boolean,
    val showVideos: Boolean,
    val showGifs: Boolean,
    val safeMode: Boolean
)

@Singleton
class ContentPolicy @Inject constructor(
    authDataStore: AuthDataStore,
    blacklistDataStore: BlacklistDataStore
) {
    private val contentPreferences: Flow<ContentPreferences> = combine(
        authDataStore.ratingFilter,
        authDataStore.showImages,
        authDataStore.showVideos,
        authDataStore.showGifs,
        authDataStore.safeMode
    ) { ratingFilter, showImages, showVideos, showGifs, safeMode ->
        ContentPreferences(ratingFilter, showImages, showVideos, showGifs, safeMode)
    }

    val snapshots: Flow<ContentPolicySnapshot> = combine(
        contentPreferences,
        authDataStore.username,
        authDataStore.hasApiKey,
        blacklistDataStore.tagsFlow
    ) { preferences, username, hasApiKey, blacklist ->
        ContentPolicySnapshot(
            ratingFilter = preferences.ratingFilter,
            showImages = preferences.showImages,
            showVideos = preferences.showVideos,
            showGifs = preferences.showGifs,
            safeMode = preferences.safeMode,
            isLoggedIn = username.isNotBlank() && hasApiKey,
            blacklist = blacklist
        )
    }.distinctUntilChanged()

    suspend fun current(): ContentPolicySnapshot = snapshots.first()
}
