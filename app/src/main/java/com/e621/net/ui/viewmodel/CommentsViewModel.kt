package com.e621.net.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.e621.net.data.api.ApiOperation
import com.e621.net.data.api.toApiError
import com.e621.net.data.api.toUserMessage
import com.e621.net.data.repository.AvatarRepository
import com.e621.net.data.repository.CommentRepository
import com.e621.net.ui.CommentUi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import javax.inject.Inject

sealed interface CommentPostEvent {
    val body: String

    data class Success(override val body: String) : CommentPostEvent
    data class Failure(override val body: String, val message: String) : CommentPostEvent
}

@HiltViewModel
class CommentsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val commentRepo: CommentRepository,
    private val avatarRepo: AvatarRepository
) : ViewModel() {

    private val postId: Int = savedStateHandle.get<Int>("postId") ?: 0

    private val _comments = MutableStateFlow<List<CommentUi>>(emptyList())
    val comments: StateFlow<List<CommentUi>> = _comments

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _avatars = MutableStateFlow<Map<Int, String>>(emptyMap())
    val avatars: StateFlow<Map<Int, String>> = _avatars.asStateFlow()

    private val _posting = MutableStateFlow(false)
    val posting: StateFlow<Boolean> = _posting.asStateFlow()

    private val _postEvents = MutableSharedFlow<CommentPostEvent>(
        extraBufferCapacity = 8,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val postEvents: SharedFlow<CommentPostEvent> = _postEvents.asSharedFlow()

    init { loadComments() }

    fun loadComments() {
        _loading.value = true
        _error.value = null
        viewModelScope.launch {
            commentRepo.getComments(postId).fold(
                onSuccess = {
                    _comments.value = it
                    resolveAvatars(it)
                },
                onFailure = { _error.value = it.toApiError().toUserMessage(ApiOperation.Generic) }
            )
            _loading.value = false
        }
    }

    private fun resolveAvatars(comments: List<CommentUi>) {
        val ids = comments.asSequence()
            .map { it.creatorId }
            .filter { it > 0 }
            .distinct()
            .toList()
        if (ids.isEmpty()) return

        viewModelScope.launch {
            val gate = Semaphore(4)
            coroutineScope {
                ids.forEach { id ->
                    if (_avatars.value.containsKey(id)) return@forEach
                    launch {
                        gate.withPermit {
                            val url = avatarRepo.avatarUrlFor(id) ?: return@withPermit
                            _avatars.update { it + (id to url) }
                        }
                    }
                }
            }
        }
    }

    fun postComment(body: String) {
        val submittedBody = body.trim()
        if (submittedBody.isEmpty() || _posting.value) return

        _posting.value = true
        viewModelScope.launch {
            try {
                commentRepo.createComment(postId, submittedBody).fold(
                    onSuccess = {
                        _postEvents.tryEmit(CommentPostEvent.Success(submittedBody))
                        loadComments()
                    },
                    onFailure = { throwable ->
                        _postEvents.tryEmit(
                            CommentPostEvent.Failure(
                                body = submittedBody,
                                message = throwable.toApiError()
                                    .toUserMessage(ApiOperation.Comment)
                            )
                        )
                    }
                )
            } finally {
                _posting.value = false
            }
        }
    }
}
