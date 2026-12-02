package com.e621.net.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.e621.net.data.api.ApiOperation
import com.e621.net.data.api.toApiError
import com.e621.net.data.api.toUserMessage
import com.e621.net.data.content.ContentPolicy
import com.e621.net.data.local.PoolProgressStore
import com.e621.net.data.repository.PoolRepository
import com.e621.net.ui.PoolUi
import com.e621.net.ui.PostInteractionStore
import com.e621.net.ui.PostUi
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

@HiltViewModel
class PoolViewModel @Inject constructor(
    private val poolRepo: PoolRepository,
    private val contentPolicy: ContentPolicy,
    private val interactionStore: PostInteractionStore,
    private val progressStore: PoolProgressStore
) : ViewModel() {

    private val _pool = MutableStateFlow<PoolUi?>(null)
    val pool: StateFlow<PoolUi?> = _pool.asStateFlow()

    private val _posts = MutableStateFlow<List<PostUi>>(emptyList())
    val posts: StateFlow<List<PostUi>> = _posts.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _progress = MutableStateFlow(0 to 0)
    val progress: StateFlow<Pair<Int, Int>> = _progress.asStateFlow()

    private val _startPage = MutableStateFlow(0)
    val startPage: StateFlow<Int> = _startPage.asStateFlow()

    private var currentPoolId: Int? = null
    private var loadJob: Job? = null
    private var requestGeneration = 0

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
                val poolId = currentPoolId
                if (policy != previousPolicy && poolId != null) loadPool(poolId)
                previousPolicy = policy
            }
        }
    }

    fun loadPool(poolId: Int) {
        currentPoolId = poolId
        requestGeneration += 1
        val generation = requestGeneration
        loadJob?.cancel()
        _loading.value = true
        _error.value = null
        _posts.value = emptyList()
        _progress.value = 0 to 0

        viewModelScope.launch { _startPage.value = progressStore.pageFor(poolId) }

        loadJob = viewModelScope.launch {
            try {
                val policy = contentPolicy.current()
                poolRepo.getPool(poolId).fold(
                    onSuccess = { pool ->
                        if (generation != requestGeneration) return@fold
                        _pool.value = pool
                        _progress.value = 0 to pool.postIds.size
                        poolRepo.getPoolPosts(
                            pool = pool,
                            policy = policy,
                            onChunkLoaded = { loaded, count, total ->
                                if (generation == requestGeneration) {
                                    _posts.value = interactionStore.merge(loaded)
                                    _progress.value = count to total
                                }
                            }
                        ).fold(
                            onSuccess = {
                                if (generation == requestGeneration) {
                                    _posts.value = interactionStore.merge(it)
                                }
                            },
                            onFailure = {
                                if (generation == requestGeneration) {
                                    _error.value = it.toApiError().toUserMessage(ApiOperation.Pool)
                                }
                            }
                        )
                    },
                    onFailure = {
                        if (generation == requestGeneration) {
                            _error.value = it.toApiError().toUserMessage(ApiOperation.Pool)
                        }
                    }
                )
            } finally {
                if (generation == requestGeneration) _loading.value = false
            }
        }
    }

    fun onPageChanged(page: Int) {
        val poolId = currentPoolId ?: return
        viewModelScope.launch { progressStore.save(poolId, page) }
    }
}
