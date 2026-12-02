package com.e621.net.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.e621.net.data.api.ApiOperation
import com.e621.net.data.api.isPageDepthRejection
import com.e621.net.data.api.toApiError
import com.e621.net.data.api.toUserMessage
import com.e621.net.data.content.ContentPolicy
import com.e621.net.data.local.PostPageCache
import com.e621.net.data.repository.DEFAULT_PAGE_SIZE
import com.e621.net.data.repository.PageCursor
import com.e621.net.data.repository.PostRepository
import com.e621.net.data.repository.cursorFallback
import com.e621.net.data.repository.MAX_NUMERIC_PAGE
import com.e621.net.data.repository.nextPageCursor
import com.e621.net.diagnostics.DiagnosticLogger
import com.e621.net.ui.PostInteractionStore
import com.e621.net.ui.PostUi
import com.e621.net.ui.toggleFavorite
import com.e621.net.ui.toggleVote
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FeedViewModel @Inject constructor(
    private val postRepo: PostRepository,
    private val contentPolicy: ContentPolicy,
    private val interactionStore: PostInteractionStore,
    private val pageCache: PostPageCache
) : ViewModel() {

    val blacklist: StateFlow<List<String>> = contentPolicy.snapshots.map { it.blacklist }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptyList()
    )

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

    private var currentTags: String = DEFAULT_TAGS
    private var cursor: PageCursor = PageCursor.First
    private var requestGeneration = 0
    private var firstPageJob: Job? = null
    private var loadMoreJob: Job? = null
    private var hasRequestedPosts = false
    private val pendingVotes = mutableSetOf<Int>()
    private val pendingFavorites = mutableSetOf<Int>()

    init {
        viewModelScope.launch {
            interactionStore.states.collect { states ->
                _posts.value = _posts.value.map { states[it.id]?.applyTo(it) ?: it }
            }
        }
        viewModelScope.launch {
            var previousPolicy = contentPolicy.current()
            contentPolicy.snapshots.collect { policy ->

                _posts.value = policy.filter(_posts.value)
                if (policy != previousPolicy && hasRequestedPosts) {
                    loadPosts(currentTags, force = true)
                }
                previousPolicy = policy
            }
        }
    }

    fun loadPosts(tags: String, force: Boolean = false) {
        if (!force && tags == currentTags && _posts.value.isNotEmpty() && _error.value == null) return

        hasRequestedPosts = true
        requestGeneration += 1
        val generation = requestGeneration
        firstPageJob?.cancel()
        loadMoreJob?.cancel()
        cursor = PageCursor.First
        currentTags = tags
        _hasMore.value = true
        _loadingMore.value = false
        _isRefreshing.value = false
        _loading.value = true
        _error.value = null
        _loadMoreError.value = null

        firstPageJob = viewModelScope.launch {
            try {
                val policy = contentPolicy.current()
                val cacheKey = pageCache.keyOf("feed", tags)

                if (_posts.value.isEmpty()) {
                    val cached = pageCache.read(cacheKey)
                    if (cached != null && generation == requestGeneration) {
                        val visible = interactionStore.merge(policy.filter(cached))
                        if (visible.isNotEmpty()) _posts.value = visible
                    }
                }

                postRepo.getPostsPage(
                    tags = tags,
                    limit = PAGE_SIZE,
                    policy = policy
                ).fold(
                    onSuccess = { result ->
                        if (generation != requestGeneration) return@fold
                        _posts.value = interactionStore.merge(result.posts)
                        _hasMore.value = result.rawCount >= PAGE_SIZE
                        pageCache.write(cacheKey, result.posts)
                    },
                    onFailure = { throwable ->
                        if (generation == requestGeneration) {
                            _error.value = throwable.toApiError().toUserMessage(ApiOperation.LoadFirstPage)
                        }
                    }
                )
            } finally {
                if (generation == requestGeneration) _loading.value = false
            }
        }
    }

    fun refresh() {
        if (_isRefreshing.value) return
        requestGeneration += 1
        val generation = requestGeneration
        val tags = currentTags
        firstPageJob?.cancel()
        loadMoreJob?.cancel()
        cursor = PageCursor.First
        _hasMore.value = true
        _loadingMore.value = false
        _loading.value = false
        _isRefreshing.value = true
        _error.value = null
        _loadMoreError.value = null

        firstPageJob = viewModelScope.launch {
            try {
                val policy = contentPolicy.current()
                postRepo.getPostsPage(
                    tags = tags,
                    limit = PAGE_SIZE,
                    policy = policy
                ).fold(
                    onSuccess = { result ->
                        if (generation != requestGeneration) return@fold
                        _posts.value = interactionStore.merge(result.posts)
                        _hasMore.value = result.rawCount >= PAGE_SIZE
                        pageCache.write(pageCache.keyOf("feed", tags), result.posts)
                    },
                    onFailure = { throwable ->
                        if (generation == requestGeneration) {
                            _error.value = throwable.toApiError().toUserMessage(ApiOperation.LoadFirstPage)
                        }
                    }
                )
            } finally {
                if (generation == requestGeneration) _isRefreshing.value = false
            }
        }
    }

    fun loadNextPage() {
        if (_loadingMore.value || !_hasMore.value || _loading.value || _isRefreshing.value) return

        val generation = requestGeneration
        val tags = currentTags
        val anchor = _posts.value.lastOrNull()?.id
        val initial = nextPageCursor(cursor, anchor)
        if (initial == null) {

            _hasMore.value = false
            return
        }
        var requested: PageCursor = initial

        _loadingMore.value = true
        _loadMoreError.value = null

        loadMoreJob = viewModelScope.launch {
            try {
                var scans = 0
                while (scans < MAX_FILTER_SCAN) {
                    val policy = contentPolicy.current()
                    val result = postRepo.getPostsPage(
                        tags = tags,
                        page = requested.param,
                        limit = PAGE_SIZE,
                        policy = policy
                    )
                    if (generation != requestGeneration) return@launch

                    val page = result.getOrNull()
                    if (page != null) {
                        val existingIds = _posts.value.asSequence().map { it.id }.toHashSet()
                        val uniqueNew = interactionStore.merge(page.posts)
                            .filter { it.id !in existingIds }
                        _posts.value = _posts.value + uniqueNew
                        cursor = requested
                        _hasMore.value = page.rawCount >= PAGE_SIZE

                        if (uniqueNew.isNotEmpty() || !_hasMore.value) return@launch

                        scans += 1
                        requested = nextPageCursor(requested, page.rawOldestId) ?: run {
                            _hasMore.value = false
                            return@launch
                        }
                        continue
                    }

                    val failure = result.exceptionOrNull() ?: return@launch
                    val error = failure.toApiError()

                    val fallback = if (!requested.usingCursor && error.isPageDepthRejection()) {
                        cursorFallback(_posts.value.lastOrNull()?.id)
                    } else {
                        null
                    }
                    if (fallback == null) {
                        _loadMoreError.value = error.toUserMessage(ApiOperation.LoadMore)
                        return@launch
                    }
                    requested = fallback
                    cursor = fallback
                }

                _loadMoreError.value = "Only filtered posts in the next pages."
            } finally {
                if (generation == requestGeneration) _loadingMore.value = false
            }
        }
    }

    fun toggleVote(postId: Int, requestedVote: Int = 1) {
        if (!pendingVotes.add(postId)) return
        val original = _posts.value.firstOrNull { it.id == postId } ?: run {
            pendingVotes.remove(postId)
            return
        }
        val optimistic = original.toggleVote(requestedVote)
        replacePost(optimistic)
        interactionStore.publish(optimistic)

        viewModelScope.launch {
            postRepo.votePost(postId, optimistic.userVote).onFailure { throwable ->
                replacePostFields(postId) { current ->
                    if (current.userVote == optimistic.userVote) {
                        current.copy(score = original.score, userVote = original.userVote)
                    } else {
                        current
                    }
                }
                _posts.value.firstOrNull { it.id == postId }?.let(interactionStore::publish)
                _error.value = throwable.toApiError().toUserMessage(ApiOperation.Vote)
                DiagnosticLogger.w("Feed", "Vote update failed for post=$postId", throwable)
            }
            pendingVotes.remove(postId)
        }
    }

    fun toggleFavorite(postId: Int) {
        if (!pendingFavorites.add(postId)) return
        val original = _posts.value.firstOrNull { it.id == postId } ?: run {
            pendingFavorites.remove(postId)
            return
        }
        val optimistic = original.toggleFavorite()
        replacePost(optimistic)
        interactionStore.publish(optimistic)

        viewModelScope.launch {
            val result = if (optimistic.isFavorited) {
                postRepo.addFavorite(postId)
            } else {
                postRepo.removeFavorite(postId)
            }
            result.onFailure { throwable ->
                replacePostFields(postId) { current ->
                    if (current.isFavorited == optimistic.isFavorited) {
                        current.copy(
                            isFavorited = original.isFavorited,
                            favCount = original.favCount
                        )
                    } else {
                        current
                    }
                }
                _posts.value.firstOrNull { it.id == postId }?.let(interactionStore::publish)
                _error.value = throwable.toApiError().toUserMessage(ApiOperation.Favorite)
                DiagnosticLogger.w("Feed", "Favorite update failed for post=$postId", throwable)
            }
            pendingFavorites.remove(postId)
        }
    }

    fun clearError() {
        _error.value = null
    }

    private fun replacePost(updated: PostUi) {
        replacePostFields(updated.id) { updated }
    }

    private inline fun replacePostFields(postId: Int, transform: (PostUi) -> PostUi) {
        _posts.value = _posts.value.map { post ->
            if (post.id == postId) transform(post) else post
        }
    }

    companion object {
        private const val DEFAULT_TAGS = "order:hot"
        private const val PAGE_SIZE = DEFAULT_PAGE_SIZE

        private const val MAX_FILTER_SCAN = 4
    }
}
