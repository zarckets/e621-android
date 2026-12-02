package com.e621.net.ui.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import com.e621.net.data.api.E621Api
import com.e621.net.data.local.WatchedTagDao
import com.e621.net.data.local.WatchedTagEntity
import com.e621.net.data.local.WatchedTagWorker
import com.e621.net.data.local.normalizeWatchedTag
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SubscriptionsViewModel @Inject constructor(
    private val api: E621Api,
    private val watchedTagDao: WatchedTagDao,
    private val app: Application
) : ViewModel() {

    val watchedTags: StateFlow<List<WatchedTagEntity>> = watchedTagDao.observeAll().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val workManager = WorkManager.getInstance(app)
    val checking: StateFlow<Boolean> = workManager
        .getWorkInfosForUniqueWorkFlow(WatchedTagWorker.CHECK_NOW_WORK_NAME)
        .map { workInfos -> workInfos.any { !it.state.isFinished } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _adding = MutableStateFlow(false)
    val adding: StateFlow<Boolean> = _adding.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun addTag(tag: String) {
        val clean = normalizeWatchedTag(tag)
        if (clean.isBlank() || _adding.value) return

        _adding.value = true
        viewModelScope.launch {
            try {
                if (watchedTagDao.getByTag(clean) != null) {
                    _message.value = "Already watching $clean"
                    return@launch
                }

                val latestPostId = api.getPosts(tags = clean, limit = 1).maxOfOrNull { it.id }
                val inserted = watchedTagDao.insert(
                    WatchedTagEntity(tag = clean, lastPostId = latestPostId)
                )
                if (inserted == -1L) {
                    _message.value = "Already watching $clean"
                    return@launch
                }

                try {
                    WatchedTagWorker.schedule(app)
                } catch (failure: Exception) {
                    watchedTagDao.delete(clean)
                    throw failure
                }
                _message.value = "Watching $clean for new posts"
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _message.value = "Could not subscribe to $clean. Check your connection and try again."
            } finally {
                _adding.value = false
            }
        }
    }

    fun remove(tag: String) {
        val clean = normalizeWatchedTag(tag)
        if (clean.isBlank()) return
        viewModelScope.launch {
            if (watchedTagDao.delete(clean) > 0) {
                if (watchedTagDao.count() == 0) WatchedTagWorker.cancel(app)
                _message.value = "Stopped watching $clean"
            }
        }
    }

    fun checkNow() {
        WatchedTagWorker.checkNow(app)
    }

    fun permissionDenied() {
        _message.value = "Notification permission is required to watch tags."
    }

    fun clearMessage() {
        _message.value = null
    }
}
