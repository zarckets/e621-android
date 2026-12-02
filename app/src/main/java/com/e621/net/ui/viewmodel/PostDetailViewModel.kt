package com.e621.net.ui.viewmodel

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.e621.net.data.api.E621Api
import com.e621.net.data.api.ApiError
import com.e621.net.data.api.toApiError
import com.e621.net.data.api.toUserMessage
import com.e621.net.data.content.ContentBlockedException
import com.e621.net.data.content.ContentPolicy
import com.e621.net.data.content.ContentPolicySnapshot
import com.e621.net.data.local.WatchedTagDao
import com.e621.net.data.local.WatchedTagEntity
import com.e621.net.data.local.WatchedTagWorker
import com.e621.net.data.local.normalizeWatchedTag
import com.e621.net.data.repository.PostRepository
import com.e621.net.data.repository.PoolRepository
import com.e621.net.diagnostics.DiagnosticLogger
import com.e621.net.ui.PostInteractionStore
import com.e621.net.ui.PostUi
import com.e621.net.ui.toggleFavorite
import com.e621.net.ui.toggleVote
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class PostDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val postRepo: PostRepository,
    private val poolRepo: PoolRepository,
    private val api: E621Api,
    private val contentPolicy: ContentPolicy,
    private val watchedTagDao: WatchedTagDao,
    private val interactionStore: PostInteractionStore,
    private val app: Application
) : ViewModel() {

    private val postId: Int = savedStateHandle.get<Int>("postId") ?: 0

    private val _post = MutableStateFlow<PostUi?>(null)
    val post: StateFlow<PostUi?> = _post.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _isFavorited = MutableStateFlow(false)
    val isFavorited: StateFlow<Boolean> = _isFavorited.asStateFlow()

    private val _userVote = MutableStateFlow(0)
    val userVote: StateFlow<Int> = _userVote.asStateFlow()

    val watchedArtists: StateFlow<Set<String>> = watchedTagDao.observeAll()
        .map { entries -> entries.mapTo(linkedSetOf()) { it.tag } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val _watchOperations = MutableStateFlow<Set<String>>(emptySet())
    val watchOperations: StateFlow<Set<String>> = _watchOperations.asStateFlow()

    private val _watchMessage = MutableStateFlow<String?>(null)
    val watchMessage: StateFlow<String?> = _watchMessage.asStateFlow()

    private val _poolNames = MutableStateFlow<Map<Int, String>>(emptyMap())
    val poolNames: StateFlow<Map<Int, String>> = _poolNames.asStateFlow()

    private var votePending = false
    private var favoritePending = false
    private var policyBlocked = false
    private var lastPolicy: ContentPolicySnapshot? = null

    init {
        viewModelScope.launch {
            interactionStore.states
                .map { states -> states[postId] }
                .distinctUntilChanged()
                .collect { interaction ->
                    val current = _post.value ?: return@collect
                    if (interaction != null) applyPost(interaction.applyTo(current), publish = false)
                }
        }
        viewModelScope.launch {
            contentPolicy.snapshots.collect { policy ->
                val policyChanged = lastPolicy?.let { it != policy } == true
                lastPolicy = policy

                val current = _post.value
                when {
                    current != null && !policy.allows(current) -> blockPostForPolicy()
                    policyBlocked && policyChanged && !_loading.value -> loadPost()
                }
            }
        }
        loadPost()
    }

    fun loadPost() {
        _loading.value = true
        _error.value = null
        viewModelScope.launch {
            postRepo.getPost(postId).fold(
                onSuccess = { loaded ->
                    val merged = interactionStore.merge(loaded)
                    if (contentPolicy.current().allows(merged)) {
                        policyBlocked = false
                        applyPost(merged)
                        if (merged.poolIds.isNotEmpty()) loadPoolNames(merged.poolIds)
                    } else {
                        blockPostForPolicy()
                    }
                },
                onFailure = { failure ->
                    if (failure is ContentBlockedException) {
                        policyBlocked = true
                        clearDisplayedPost()
                    }
                    _error.value = if (failure is ContentBlockedException) {
                        POLICY_BLOCKED_MESSAGE
                    } else {
                        when (val error = failure.toApiError()) {
                            ApiError.Unauthorized, ApiError.Forbidden ->
                                "This post requires an account to view."

                            is ApiError.ClientError -> if (error.code == 404) {
                                "Post not found or deleted."
                            } else {
                                error.toUserMessage()
                            }

                            else -> error.toUserMessage()
                        }
                    }
                }
            )
            _loading.value = false
        }
    }

    fun toggleVote(score: Int) {
        if (votePending) return
        val previous = _post.value ?: return
        val updated = previous.toggleVote(score)
        votePending = true
        applyPost(updated)
        viewModelScope.launch {
            postRepo.votePost(postId, updated.userVote).onFailure { throwable ->
                val current = _post.value
                if (current == null) {
                    interactionStore.publish(
                        interactionStore.merge(previous).copy(
                            score = previous.score,
                            userVote = previous.userVote
                        )
                    )
                } else if (current.userVote == updated.userVote) {

                    applyPost(
                        current.copy(score = previous.score, userVote = previous.userVote)
                    )
                }
                DiagnosticLogger.w("PostDetail", "Vote update failed for post=$postId", throwable)
            }
            votePending = false
        }
    }

    fun toggleFavorite() {
        if (favoritePending) return
        val previous = _post.value ?: return
        val updated = previous.toggleFavorite()
        favoritePending = true
        applyPost(updated)
        viewModelScope.launch {
            val result = if (updated.isFavorited) {
                postRepo.addFavorite(postId)
            } else {
                postRepo.removeFavorite(postId)
            }
            result.onFailure { throwable ->
                val current = _post.value
                if (current == null) {
                    interactionStore.publish(
                        interactionStore.merge(previous).copy(
                            favCount = previous.favCount,
                            isFavorited = previous.isFavorited
                        )
                    )
                } else if (current.isFavorited == updated.isFavorited) {
                    applyPost(
                        current.copy(
                            favCount = previous.favCount,
                            isFavorited = previous.isFavorited
                        )
                    )
                }
                DiagnosticLogger.w(
                    "PostDetail",
                    "Favorite update failed for post=$postId",
                    throwable
                )
            }
            favoritePending = false
        }
    }

    fun subscribeArtist(artist: String) {
        val tag = normalizeWatchedTag(artist)
        if (tag.isBlank() || !beginWatchOperation(tag)) return

        viewModelScope.launch {
            try {
                if (watchedTagDao.getByTag(tag) != null) {
                    _watchMessage.value = "Already watching $tag"
                    return@launch
                }

                val latestPostId = api.getPosts(tags = tag, limit = 1).maxOfOrNull { it.id }
                val inserted = watchedTagDao.insert(
                    WatchedTagEntity(tag = tag, lastPostId = latestPostId)
                )
                if (inserted == -1L) {
                    _watchMessage.value = "Already watching $tag"
                    return@launch
                }

                try {
                    WatchedTagWorker.schedule(app)
                } catch (failure: Exception) {
                    watchedTagDao.delete(tag)
                    throw failure
                }
                _watchMessage.value = "Subscribed to $tag"
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _watchMessage.value =
                    "Could not subscribe to $tag. Check your connection and try again."
            } finally {
                endWatchOperation(tag)
            }
        }
    }

    fun unsubscribeArtist(artist: String) {
        val tag = normalizeWatchedTag(artist)
        if (tag.isBlank() || !beginWatchOperation(tag)) return

        viewModelScope.launch {
            try {
                if (watchedTagDao.delete(tag) > 0) {
                    if (watchedTagDao.count() == 0) WatchedTagWorker.cancel(app)
                    _watchMessage.value = "Unsubscribed from $tag"
                }
            } finally {
                endWatchOperation(tag)
            }
        }
    }

    fun notificationPermissionDenied() {
        _watchMessage.value = "Notification permission is required to subscribe."
    }

    fun clearWatchMessage() {
        _watchMessage.value = null
    }

    private fun loadPoolNames(poolIds: List<Int>) {
        if (_poolNames.value.keys.containsAll(poolIds)) return
        viewModelScope.launch {
            poolRepo.poolsByIds(poolIds).onSuccess { pools ->
                if (pools.isNotEmpty()) {
                    _poolNames.value = pools.associate { it.id to it.name }
                }
            }
        }
    }

    private fun beginWatchOperation(tag: String): Boolean {
        if (tag in _watchOperations.value) return false
        _watchOperations.value = _watchOperations.value + tag
        return true
    }

    private fun endWatchOperation(tag: String) {
        _watchOperations.value = _watchOperations.value - tag
    }

    private fun applyPost(post: PostUi, publish: Boolean = true) {
        _post.value = post
        _isFavorited.value = post.isFavorited
        _userVote.value = post.userVote
        if (publish) interactionStore.publish(post)
    }

    private fun blockPostForPolicy() {
        policyBlocked = true
        clearDisplayedPost()
        _error.value = POLICY_BLOCKED_MESSAGE
    }

    private fun clearDisplayedPost() {
        _post.value = null
        _isFavorited.value = false
        _userVote.value = 0
    }

    private companion object {
        const val POLICY_BLOCKED_MESSAGE = "This post is hidden by your content settings."
    }
}
