package com.e621.net.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.e621.net.data.api.ApiOperation
import com.e621.net.data.api.toApiError
import com.e621.net.data.api.toUserMessage
import com.e621.net.data.content.ContentPolicy
import com.e621.net.data.local.RecentSearchDataStore
import com.e621.net.data.repository.PostRepository
import com.e621.net.data.repository.TagRepository
import com.e621.net.ui.PostUi
import com.e621.net.ui.PostInteractionStore
import com.e621.net.ui.TagUi
import com.e621.net.ui.toggleFavorite
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val tagRepo: TagRepository,
    private val postRepo: PostRepository,
    private val contentPolicy: ContentPolicy,
    private val interactionStore: PostInteractionStore,
    private val recentSearches: RecentSearchDataStore
) : ViewModel() {

    val recentQueries: StateFlow<List<String>> = recentSearches.queriesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private var tagSearchJob: Job? = null
    private var postSearchJob: Job? = null
    private var tagSearchGeneration = 0
    private var postSearchGeneration = 0
    private var popularTagsLoaded = false
    private var allPopularTags: List<TagUi> = emptyList()
    private val pendingFavorites = mutableSetOf<Int>()

    private val _inputQuery = MutableStateFlow("")
    val inputQuery: StateFlow<String> = _inputQuery.asStateFlow()

    private val _submittedQuery = MutableStateFlow("")
    val submittedQuery: StateFlow<String> = _submittedQuery.asStateFlow()

    private val _sortOrder = MutableStateFlow(DEFAULT_SORT)
    val sortOrder: StateFlow<String> = _sortOrder.asStateFlow()

    private val _suggestions = MutableStateFlow<List<TagUi>>(emptyList())
    val suggestions: StateFlow<List<TagUi>> = _suggestions.asStateFlow()

    private val _popularTags = MutableStateFlow<List<TagUi>>(emptyList())
    val popularTags: StateFlow<List<TagUi>> = _popularTags.asStateFlow()

    private val _searchResults = MutableStateFlow<List<PostUi>>(emptyList())
    val searchResults: StateFlow<List<PostUi>> = _searchResults.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _searchingPosts = MutableStateFlow(false)
    val searchingPosts: StateFlow<Boolean> = _searchingPosts.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _suggestionError = MutableStateFlow<String?>(null)
    val suggestionError: StateFlow<String?> = _suggestionError.asStateFlow()

    init {
        loadPopularTags()
        viewModelScope.launch {
            interactionStore.states.collect { states ->
                _searchResults.value = _searchResults.value.map { states[it.id]?.applyTo(it) ?: it }
            }
        }
        viewModelScope.launch {
            var previousPolicy = contentPolicy.current()
            contentPolicy.snapshots.collect { policy ->
                _searchResults.value = policy.filter(_searchResults.value)

                if (allPopularTags.isNotEmpty()) {
                    _popularTags.value = allPopularTags.filter { policy.allowsDiscoveryTag(it.name) }
                }
                if (
                    policy != previousPolicy &&
                    _submittedQuery.value.isNotBlank() &&
                    _inputQuery.value.trim() == _submittedQuery.value
                ) {
                    runPostSearch(_submittedQuery.value, _sortOrder.value)
                }
                previousPolicy = policy
            }
        }
    }

    fun initialize(initialQuery: String) {
        if (initialQuery.isBlank() || initialQuery == _submittedQuery.value) return
        _inputQuery.value = initialQuery
        submitSearch()
    }

    fun updateQuery(query: String) {
        _inputQuery.value = query
        _error.value = null
        if (query.trim() != _submittedQuery.value) {
            postSearchGeneration += 1
            postSearchJob?.cancel()
            _submittedQuery.value = ""
            _searchingPosts.value = false
            _searchResults.value = emptyList()
        }
        searchTags(query)
    }

    fun searchTags(query: String) {
        tagSearchGeneration += 1
        val generation = tagSearchGeneration
        tagSearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _suggestions.value = emptyList()
            _suggestionError.value = null
            _loading.value = false
            return
        }

        _loading.value = true
        _suggestionError.value = null
        tagSearchJob = viewModelScope.launch {
            try {
                delay(TAG_SEARCH_DEBOUNCE_MS)
                tagRepo.searchTags(trimmed).fold(
                    onSuccess = {
                        if (generation == tagSearchGeneration) {
                            val policy = contentPolicy.current()
                            _suggestions.value = it.filter { tag ->
                                policy.allowsDiscoveryTag(tag.name)
                            }
                        }
                    },
                    onFailure = {
                        if (generation == tagSearchGeneration) {
                            _suggestions.value = emptyList()
                            _suggestionError.value = friendlyError(it, "Couldn't load suggestions")
                        }
                    }
                )
            } finally {
                if (generation == tagSearchGeneration) _loading.value = false
            }
        }
    }

    fun submitSearch() {
        val query = _inputQuery.value.trim()
        if (query.isBlank()) {
            clearPostSearch()
            return
        }
        _inputQuery.value = query
        runPostSearch(query, _sortOrder.value)
    }

    fun selectSuggestion(tag: String) {
        _inputQuery.value = tag
        _suggestions.value = emptyList()
        runPostSearch(tag, _sortOrder.value)
    }

    fun appendTag(tag: String) {
        val clean = tag.trim()
        if (clean.isBlank()) return
        val current = _inputQuery.value.trim()
        val combined = if (current.isBlank()) clean else "$current $clean"
        _inputQuery.value = combined
        _suggestions.value = emptyList()
        runPostSearch(combined, _sortOrder.value)
    }

    fun removeRecent(query: String) {
        viewModelScope.launch { recentSearches.remove(query) }
    }

    fun toggleFavorite(postId: Int) {
        if (!pendingFavorites.add(postId)) return
        val original = _searchResults.value.firstOrNull { it.id == postId } ?: run {
            pendingFavorites.remove(postId)
            return
        }
        val optimistic = original.toggleFavorite()
        _searchResults.value = _searchResults.value.map { post ->
            if (post.id == postId) optimistic else post
        }
        interactionStore.publish(optimistic)

        viewModelScope.launch {
            val result = if (optimistic.isFavorited) {
                postRepo.addFavorite(postId)
            } else {
                postRepo.removeFavorite(postId)
            }
            result.onFailure { throwable ->
                _searchResults.value = _searchResults.value.map { post ->
                    if (post.id == postId && post.isFavorited == optimistic.isFavorited) {
                        original
                    } else {
                        post
                    }
                }
                interactionStore.publish(original)
                _error.value = throwable.toApiError().toUserMessage(ApiOperation.Favorite)
            }
            pendingFavorites.remove(postId)
        }
    }

    fun setSort(sort: String) {
        if (sort == _sortOrder.value) return
        _sortOrder.value = sort
        val query = _inputQuery.value.trim()
        if (query.isNotBlank()) runPostSearch(query, sort)
    }

    fun searchPosts(query: String) = searchPostsWithSort(query, DEFAULT_SORT)

    fun searchPostsWithSort(query: String, sort: String) {
        _inputQuery.value = query
        _sortOrder.value = sort
        if (query.isNotBlank()) runPostSearch(query.trim(), sort) else clearPostSearch()
    }

    fun retry() {
        val query = _submittedQuery.value
        when {
            query.isNotBlank() -> runPostSearch(query, _sortOrder.value)
            _inputQuery.value.isBlank() -> loadPopularTags()
            else -> searchTags(_inputQuery.value)
        }
    }

    private fun runPostSearch(query: String, sort: String) {
        tagSearchGeneration += 1
        tagSearchJob?.cancel()
        postSearchGeneration += 1
        val generation = postSearchGeneration
        postSearchJob?.cancel()
        _submittedQuery.value = query
        _searchingPosts.value = true
        _loading.value = false
        _error.value = null
        _suggestionError.value = null
        _suggestions.value = emptyList()
        _searchResults.value = emptyList()

        postSearchJob = viewModelScope.launch {
            try {
                val policy = contentPolicy.current()
                postRepo.getPostsPage(
                    tags = "order:$sort $query",
                    limit = SEARCH_LIMIT,
                    policy = policy
                ).fold(
                    onSuccess = {
                        if (generation == postSearchGeneration) {
                            _searchResults.value = interactionStore.merge(it.posts)

                            recentSearches.add(query)
                        }
                    },
                    onFailure = {
                        if (generation == postSearchGeneration) {
                            _error.value = friendlyError(it, "Search failed")
                        }
                    }
                )
            } finally {
                if (generation == postSearchGeneration) _searchingPosts.value = false
            }
        }
    }

    private fun clearPostSearch() {
        postSearchGeneration += 1
        postSearchJob?.cancel()
        _submittedQuery.value = ""
        _searchResults.value = emptyList()
        _searchingPosts.value = false
        _error.value = null
    }

    fun loadPopularTags() {
        if (popularTagsLoaded) return
        popularTagsLoaded = true
        viewModelScope.launch {
            tagRepo.getPopularTags().fold(
                onSuccess = { tags ->
                    allPopularTags = tags
                    val policy = contentPolicy.current()
                    _popularTags.value = tags.filter { policy.allowsDiscoveryTag(it.name) }
                },
                onFailure = {
                    popularTagsLoaded = false
                    _error.value = friendlyError(it, "Couldn't load popular tags")
                }
            )
        }
    }

    private fun friendlyError(throwable: Throwable, fallback: String): String =
        throwable.toApiError().toUserMessage().ifBlank { fallback }

    fun clearRecentSearches() {
        viewModelScope.launch { recentSearches.clear() }
    }

    private companion object {
        const val DEFAULT_SORT = "id_desc"
        const val SEARCH_LIMIT = 80
        const val TAG_SEARCH_DEBOUNCE_MS = 250L
    }
}
