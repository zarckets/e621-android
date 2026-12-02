package com.e621.net.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.e621.net.data.content.ContentPolicy
import com.e621.net.data.content.ContentPolicySnapshot
import com.e621.net.data.api.ApiOperation
import com.e621.net.data.api.isPageDepthRejection
import com.e621.net.data.api.toApiError
import com.e621.net.data.api.toUserMessage
import com.e621.net.data.repository.PageCursor
import com.e621.net.data.repository.AvatarRepository
import com.e621.net.data.repository.PostRepository
import com.e621.net.data.repository.cursorFallback
import com.e621.net.data.repository.nextPageCursor
import com.e621.net.data.repository.UserRepository
import com.e621.net.ui.PostInteractionStore
import com.e621.net.ui.PostUi
import com.e621.net.ui.UserUi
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
class AuthorViewModel @Inject constructor(
    private val postRepo: PostRepository,
    private val userRepo: UserRepository,
    private val avatarRepo: AvatarRepository,
    private val contentPolicy: ContentPolicy,
    private val interactionStore: PostInteractionStore
) : ViewModel() {

    private val _user = MutableStateFlow<UserUi?>(null)
    val user: StateFlow<UserUi?> = _user.asStateFlow()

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
    private val _sortOrder = MutableStateFlow("id_desc")
    val sortOrder: StateFlow<String> = _sortOrder.asStateFlow()

    private var authorName = ""
    private var cursor: PageCursor = PageCursor.First
    private var requestGeneration = 0
    private var userGeneration = 0
    private var requestJob: Job? = null
    private var loadMoreJob: Job? = null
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
                if (policy != previousPolicy && authorName.isNotBlank()) {
                    loadAuthor(authorName, _sortOrder.value, force = true)
                }
                previousPolicy = policy
            }
        }
    }

    fun loadAuthor(name: String, sort: String? = null, force: Boolean = false) {
        val requestedSort = sort ?: _sortOrder.value
        if (!force && name == authorName && requestedSort == _sortOrder.value &&
            _posts.value.isNotEmpty() && _error.value == null
        ) return

        if (name != authorName) {
            _posts.value = emptyList()
            _user.value = null
        }

        authorName = name
        _sortOrder.value = requestedSort
        userGeneration += 1
        val userGen = userGeneration
        viewModelScope.launch {

            val fetched = userRepo.getCurrentUser(name).getOrNull()
            if (userGen != userGeneration) return@launch
            _user.value = fetched?.let { user ->

                if (user.avatarUrl.isNullOrBlank()) {
                    user.copy(avatarUrl = avatarRepo.avatarUrlFor(user.id))
                } else {
                    user
                }
            }
        }
        startFirstPage(isRefresh = false)
    }

    fun setSortOrder(sort: String) {
        if (sort != _sortOrder.value && authorName.isNotBlank()) loadAuthor(authorName, sort, force = true)
    }

    fun refresh() {
        if (!_isRefreshing.value && authorName.isNotBlank()) startFirstPage(isRefresh = true)
    }

    fun toggleFavorite(postId: Int) {
        if (!pendingFavorites.add(postId)) return
        val original = _posts.value.firstOrNull { it.id == postId } ?: run {
            pendingFavorites.remove(postId)
            return
        }
        val optimistic = original.toggleFavorite()
        _posts.value = _posts.value.map { post -> if (post.id == postId) optimistic else post }
        interactionStore.publish(optimistic)

        viewModelScope.launch {
            val result = if (optimistic.isFavorited) {
                postRepo.addFavorite(postId)
            } else {
                postRepo.removeFavorite(postId)
            }
            result.onFailure {
                _posts.value = _posts.value.map { post ->
                    if (post.id == postId && post.isFavorited == optimistic.isFavorited) {
                        original
                    } else {
                        post
                    }
                }
                interactionStore.publish(original)
            }
            pendingFavorites.remove(postId)
        }
    }

    private fun startFirstPage(isRefresh: Boolean) {
        requestGeneration += 1
        val generation = requestGeneration
        requestJob?.cancel()
        loadMoreJob?.cancel()
        cursor = PageCursor.First
        _hasMore.value = true
        _loadingMore.value = false
        _loadMoreError.value = null
        _error.value = null
        _loading.value = false
        _isRefreshing.value = false
        if (isRefresh) _isRefreshing.value = true else _loading.value = true

        requestJob = viewModelScope.launch {
            try {
                val policy = contentPolicy.current()
                fetchVisibleBatch(PageCursor.First, policy, emptySet()).fold(
                    onSuccess = { batch ->
                        if (generation != requestGeneration) return@fold
                        _posts.value = interactionStore.merge(batch.posts)
                        cursor = batch.lastCursor
                        _hasMore.value = batch.hasMore
                    },
                    onFailure = {
                        if (generation == requestGeneration) {
                            _error.value = it.toApiError().toUserMessage(ApiOperation.LoadFirstPage)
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
        val existingIds = _posts.value.asSequence().map(PostUi::id).toHashSet()
        val startCursor = nextPageCursor(cursor, _posts.value.lastOrNull()?.id) ?: run {
            _hasMore.value = false
            return
        }
        _loadingMore.value = true
        _loadMoreError.value = null
        loadMoreJob = viewModelScope.launch {
            try {
                val policy = contentPolicy.current()
                fetchVisibleBatch(startCursor, policy, existingIds).fold(
                    onSuccess = { batch ->
                        if (generation != requestGeneration) return@fold
                        _posts.value = _posts.value + interactionStore.merge(batch.posts)
                        cursor = batch.lastCursor
                        _hasMore.value = batch.hasMore
                        if (batch.posts.isEmpty() && batch.hasMore) {
                            _loadMoreError.value = "The next pages only contained filtered posts."
                        }
                    },
                    onFailure = {
                        if (generation == requestGeneration) {
                            _loadMoreError.value = it.toApiError().toUserMessage(ApiOperation.LoadMore)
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
        var scans = 0
        var hasMore = true

        var oldestSeenId: Int? = null
        while (hasMore && scans < MAX_AUTOMATIC_PAGE_SCAN) {
            val pageResult = postRepo.getPostsPage(
                tags = "$authorName order:${_sortOrder.value}",
                page = current.param,
                limit = PAGE_SIZE,
                policy = policy
            )
            val failure = pageResult.exceptionOrNull()
            if (failure != null) {

                val error = failure.toApiError()
                val fallback = if (!current.usingCursor && error.isPageDepthRejection()) {
                    cursorFallback(listOfNotNull(existingIds.minOrNull(), oldestSeenId).minOrNull())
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
            scans += 1
            if (visible.isNotEmpty() || !hasMore) {
                return Result.success(VisibleBatch(visible, current, hasMore))
            }

            val advanced = nextPageCursor(current, page.rawOldestId)
                ?: return Result.success(VisibleBatch(emptyList(), current, hasMore = false))
            current = advanced
        }
        return Result.success(VisibleBatch(emptyList(), current, hasMore))
    }

    private data class VisibleBatch(
        val posts: List<PostUi>,
        val lastCursor: PageCursor,
        val hasMore: Boolean
    )

    private companion object {
        const val PAGE_SIZE = 100
        const val MAX_AUTOMATIC_PAGE_SCAN = 5
    }
}
