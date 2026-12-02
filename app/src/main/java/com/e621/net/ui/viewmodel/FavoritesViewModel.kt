package com.e621.net.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.e621.net.data.content.ContentPolicy
import com.e621.net.data.content.ContentPolicySnapshot
import com.e621.net.data.api.ApiOperation
import com.e621.net.data.api.ApiError
import com.e621.net.data.api.isPageDepthRejection
import com.e621.net.data.api.toApiError
import com.e621.net.data.api.toUserMessage
import com.e621.net.data.local.PostPageCache
import com.e621.net.data.repository.DEFAULT_PAGE_SIZE
import com.e621.net.data.repository.FavoritesRepository
import com.e621.net.data.repository.PageCursor
import com.e621.net.data.repository.PostRepository
import com.e621.net.data.repository.cursorFallback
import com.e621.net.data.repository.nextPageCursor
import com.e621.net.ui.PostUi
import com.e621.net.ui.PostInteractionStore
import com.e621.net.ui.toggleFavorite
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val favRepo: FavoritesRepository,
    private val postRepo: PostRepository,
    private val contentPolicy: ContentPolicy,
    private val interactionStore: PostInteractionStore,
    private val pageCache: PostPageCache
) : ViewModel() {

    private val _posts = MutableStateFlow<List<PostUi>>(emptyList())
    val posts: StateFlow<List<PostUi>> = _posts.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _loadingMore = MutableStateFlow(false)
    val loadingMore: StateFlow<Boolean> = _loadingMore.asStateFlow()

    private val _hasMore = MutableStateFlow(true)
    val hasMore: StateFlow<Boolean> = _hasMore.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _loadMoreError = MutableStateFlow<String?>(null)
    val loadMoreError: StateFlow<String?> = _loadMoreError.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private var cursor: PageCursor = PageCursor.First
    private var requestGeneration = 0
    private var requestJob: Job? = null
    private var loadMoreJob: Job? = null
    private var hasLoaded = false

    private val removedByInteraction = mutableMapOf<Int, Pair<Int, PostUi>>()
    private val pendingFavorites = mutableSetOf<Int>()

    init {
        viewModelScope.launch {
            interactionStore.states.collect { states ->
                val updated = ArrayList<PostUi>(_posts.value.size)
                _posts.value.forEachIndexed { index, post ->
                    when (val state = states[post.id]) {
                        null -> updated.add(post)
                        else -> if (state.isFavorited) {
                            updated.add(state.applyTo(post))
                        } else {
                            removedByInteraction[post.id] = index to post
                        }
                    }
                }
                if (removedByInteraction.isNotEmpty()) {
                    val presentIds = updated.asSequence().map(PostUi::id).toHashSet()
                    val iterator = removedByInteraction.entries.iterator()
                    while (iterator.hasNext()) {
                        val (id, entry) = iterator.next()
                        val (index, original) = entry
                        val state = states[id]
                        if (state != null && state.isFavorited && id !in presentIds) {
                            updated.add(index.coerceIn(0, updated.size), state.applyTo(original))
                            iterator.remove()
                        }
                    }
                }

                _posts.value = withInteractionAdditions(updated)
            }
        }
        viewModelScope.launch {
            var previousPolicy = contentPolicy.current()
            contentPolicy.snapshots.collect { policy ->
                _posts.value = policy.filter(_posts.value)
                if (policy != previousPolicy && hasLoaded) startFirstPage(isRefresh = false)
                previousPolicy = policy
            }
        }
    }

    fun loadFavorites() = startFirstPage(isRefresh = false)

    fun refresh() {
        if (_isRefreshing.value) return
        startFirstPage(isRefresh = true)
    }

    fun toggleFavorite(postId: Int) {
        if (!pendingFavorites.add(postId)) return
        val original = _posts.value.firstOrNull { it.id == postId } ?: run {
            pendingFavorites.remove(postId)
            return
        }
        val optimistic = original.toggleFavorite()
        interactionStore.publish(optimistic)

        viewModelScope.launch {
            val result = if (optimistic.isFavorited) {
                postRepo.addFavorite(postId)
            } else {
                postRepo.removeFavorite(postId)
            }
            result.onFailure { interactionStore.publish(original) }
            pendingFavorites.remove(postId)
        }
    }

    private fun startFirstPage(isRefresh: Boolean) {
        requestGeneration += 1
        val generation = requestGeneration
        requestJob?.cancel()
        loadMoreJob?.cancel()
        removedByInteraction.clear()
        cursor = PageCursor.First
        _hasMore.value = true
        _loadingMore.value = false
        _loadMoreError.value = null
        _error.value = null
        _loading.value = false
        _isRefreshing.value = false
        if (isRefresh) _isRefreshing.value = true else _loading.value = true
        hasLoaded = true

        requestJob = viewModelScope.launch {
            try {
                val policy = contentPolicy.current()
                val cacheKey = pageCache.keyOf("favorites")

                if (!isRefresh && _posts.value.isEmpty()) {
                    val cached = pageCache.read(cacheKey)
                    if (cached != null && generation == requestGeneration) {
                        val visible = mergeFavoritePosts(policy.filter(cached))
                        if (visible.isNotEmpty()) _posts.value = visible
                    }
                }

                fetchVisibleBatch(PageCursor.First, policy, emptySet()).fold(
                    onSuccess = { batch ->
                        if (generation != requestGeneration) return@fold
                        _posts.value = withInteractionAdditions(mergeFavoritePosts(batch.posts))
                        cursor = batch.lastCursor
                        _hasMore.value = batch.hasMore
                        pageCache.write(cacheKey, batch.posts)
                    },
                    onFailure = { throwable ->
                        if (generation == requestGeneration) {
                            _error.value = favoritesError(throwable, ApiOperation.LoadFirstPage)
                        }
                    }
                )
            } finally {
                if (generation == requestGeneration) {
                    _loading.value = false
                    _isRefreshing.value = false
                }
            }
        }
    }

    fun loadNextPage() {
        if (_loadingMore.value || !_hasMore.value || _loading.value || _isRefreshing.value) return

        val generation = requestGeneration
        val startCursor = nextPageCursor(cursor, _posts.value.lastOrNull()?.id)
        if (startCursor == null) {
            _hasMore.value = false
            return
        }
        val existingIds = _posts.value.asSequence().map(PostUi::id).toHashSet()
        _loadingMore.value = true
        _loadMoreError.value = null

        loadMoreJob = viewModelScope.launch {
            try {
                val policy = contentPolicy.current()
                fetchVisibleBatch(startCursor, policy, existingIds).fold(
                    onSuccess = { batch ->
                        if (generation != requestGeneration) return@fold
                        val mergedPosts = mergeFavoritePosts(batch.posts)
                        _posts.value = _posts.value + mergedPosts
                        cursor = batch.lastCursor
                        _hasMore.value = batch.hasMore
                        if (mergedPosts.isEmpty() && batch.hasMore) {
                            _loadMoreError.value = "The next pages only contained filtered posts."
                        }
                    },
                    onFailure = { throwable ->
                        if (generation == requestGeneration) {
                            _loadMoreError.value =
                                favoritesError(throwable, ApiOperation.LoadMore)
                        }
                    }
                )
            } finally {
                if (generation == requestGeneration) _loadingMore.value = false
            }
        }
    }

    private suspend fun fetchVisibleBatch(
        startCursor: PageCursor,
        policy: ContentPolicySnapshot,
        existingIds: Set<Int>
    ): Result<VisibleBatch> {
        var current = startCursor
        var pagesScanned = 0
        var hasMore = true

        var oldestSeenId: Int? = null

        while (hasMore && pagesScanned < MAX_AUTOMATIC_PAGE_SCAN) {
            val pageResult = favRepo.getFavoritesPage(
                page = current.param,
                limit = PAGE_SIZE,
                policy = policy
            )
            val failure = pageResult.exceptionOrNull()
            if (failure != null) {

                val error = failure.toApiError()
                val fallback = if (!current.usingCursor && error.isPageDepthRejection()) {
                    cursorFallback(oldestSeenId ?: existingIds.minOrNull())
                } else {
                    null
                }
                if (fallback == null) return Result.failure(failure)
                current = fallback
                continue
            }
            val page = pageResult.getOrThrow()
            oldestSeenId = page.rawOldestId ?: oldestSeenId

            val visible = page.posts.filter { it.id !in existingIds }
            hasMore = page.rawCount >= PAGE_SIZE
            pagesScanned += 1

            if (visible.isNotEmpty() || !hasMore) {
                return Result.success(VisibleBatch(visible, current, hasMore))
            }

            val advanced = nextPageCursor(current, page.rawOldestId)
                ?: return Result.success(VisibleBatch(emptyList(), current, hasMore = false))
            current = advanced
        }

        return Result.success(VisibleBatch(emptyList(), current, hasMore))
    }

    private fun favoritesError(throwable: Throwable, operation: ApiOperation): String {
        val error = throwable.toApiError()
        return when {
            error is ApiError.Unauthorized ||
                error is ApiError.Forbidden ||
                (error is ApiError.ClientError && error.code == 404) ->
                "Sign in to e621 to see your favorites."

            else -> error.toUserMessage(operation)
        }
    }

    private fun mergeFavoritePosts(posts: List<PostUi>): List<PostUi> {        val states = interactionStore.states.value
        return posts.mapNotNull { post ->
            val state = states[post.id]
            when {
                state == null -> post
                !state.isFavorited -> null
                else -> state.applyTo(post)
            }
        }
    }

    private fun withInteractionAdditions(posts: List<PostUi>): List<PostUi> {
        val presentIds = posts.asSequence().map(PostUi::id).toHashSet()
        val additions = interactionStore.favoritedSnapshotsMissingFrom(presentIds)
        return if (additions.isEmpty()) posts else additions + posts
    }

    private data class VisibleBatch(
        val posts: List<PostUi>,
        val lastCursor: PageCursor,
        val hasMore: Boolean
    )

    private companion object {
        const val PAGE_SIZE = DEFAULT_PAGE_SIZE
        const val MAX_AUTOMATIC_PAGE_SCAN = 5
    }
}
