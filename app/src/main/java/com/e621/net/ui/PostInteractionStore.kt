package com.e621.net.ui

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PostInteractionState(
    val score: Int,
    val userVote: Int,
    val isFavorited: Boolean,
    val favoriteCount: Int
) {
    fun applyTo(post: PostUi): PostUi = post.copy(
        score = score,
        userVote = userVote,
        isFavorited = isFavorited,
        favCount = favoriteCount
    )

    companion object {
        fun from(post: PostUi): PostInteractionState = PostInteractionState(
            score = post.score,
            userVote = post.userVote,
            isFavorited = post.isFavorited,
            favoriteCount = post.favCount
        )
    }
}

@Singleton
class PostInteractionStore @Inject constructor() {
    private val lock = Any()
    private val latest = LinkedHashMap<Int, PostInteractionState>(MAX_ENTRIES, 0.75f, true)

    private val latestPosts = LinkedHashMap<Int, PostUi>(MAX_ENTRIES, 0.75f, true)

    private val _states = MutableStateFlow<Map<Int, PostInteractionState>>(emptyMap())
    val states: StateFlow<Map<Int, PostInteractionState>> = _states.asStateFlow()

    fun publish(post: PostUi) {
        synchronized(lock) {
            latest[post.id] = PostInteractionState.from(post)
            latestPosts[post.id] = post
            while (latest.size > MAX_ENTRIES) {

                val oldest = latest.entries.iterator()
                if (!oldest.hasNext()) break
                val entry = oldest.next()
                oldest.remove()
                latestPosts.remove(entry.key)
            }
            _states.value = latest.toMap()
        }
    }

    fun merge(post: PostUi): PostUi = synchronized(lock) {
        latest[post.id]?.applyTo(post) ?: post
    }

    fun merge(posts: List<PostUi>): List<PostUi> = synchronized(lock) {
        posts.map { post -> latest[post.id]?.applyTo(post) ?: post }
    }

    fun favoritedSnapshotsMissingFrom(presentIds: Set<Int>): List<PostUi> = synchronized(lock) {
        latest
            .filterValues { state -> state.isFavorited }
            .keys
            .toList()
            .asReversed()
            .mapNotNull { id -> latestPosts[id]?.takeIf { it.id !in presentIds } }
    }

    fun clear() {
        synchronized(lock) {
            latest.clear()
            latestPosts.clear()
            _states.value = emptyMap()
        }
    }

    private companion object {
        const val MAX_ENTRIES = 500
    }
}
