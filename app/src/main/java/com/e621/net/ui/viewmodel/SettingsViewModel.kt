package com.e621.net.ui.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.e621.net.E6Application
import com.e621.net.data.api.TrafficTracker
import com.e621.net.data.local.AuthDataStore
import com.e621.net.data.local.BlacklistDataStore
import com.e621.net.diagnostics.DiagnosticLogger
import coil3.SingletonImageLoader
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val app: Application,
    private val authDataStore: AuthDataStore,
    private val trafficTracker: TrafficTracker,
    private val blacklistDataStore: BlacklistDataStore
) : ViewModel() {

    private val _themeMode = MutableStateFlow("system")
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _dynamicColors = MutableStateFlow(true)
    val dynamicColors: StateFlow<Boolean> = _dynamicColors.asStateFlow()

    val reducedMotion: StateFlow<Boolean> = authDataStore.reducedMotion.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = false
    )

    fun setReducedMotion(enabled: Boolean) {
        viewModelScope.launch { authDataStore.saveReducedMotion(enabled) }
    }

    val ratingFilter: StateFlow<String> = authDataStore.ratingFilter.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = "all"
    )

    val showImages: StateFlow<Boolean> = authDataStore.showImages.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = true

    )

    val showVideos: StateFlow<Boolean> = authDataStore.showVideos.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = true
    )

    val showGifs: StateFlow<Boolean> = authDataStore.showGifs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = true
    )

    val safeMode: StateFlow<Boolean> = authDataStore.safeMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = false
    )
    val totalSent: StateFlow<Long> = trafficTracker.totalSent
    val totalReceived: StateFlow<Long> = trafficTracker.totalReceived

    val blacklist: StateFlow<List<String>> = blacklistDataStore.tagsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptyList()
    )

    private val _cacheBytes = MutableStateFlow(0L)
    val cacheBytes: StateFlow<Long> = _cacheBytes.asStateFlow()

    private val _clearing = MutableStateFlow(false)
    val clearing: StateFlow<Boolean> = _clearing.asStateFlow()

    init {
        viewModelScope.launch {
            _themeMode.value = authDataStore.darkMode.first()
            _dynamicColors.value = authDataStore.dynamicColors.first()
        }
        refreshCacheSize()
    }

    fun refreshCacheSize() {
        viewModelScope.launch {
            _cacheBytes.value = withContext(Dispatchers.IO) { computeCacheBytes() }
        }
    }

    fun setThemeMode(mode: String) {
        _themeMode.value = mode
        viewModelScope.launch { authDataStore.saveDarkMode(mode) }
    }

    fun setDynamicColors(enabled: Boolean) {
        _dynamicColors.value = enabled
        viewModelScope.launch { authDataStore.saveDynamicColors(enabled) }
    }

    fun setRatingFilter(value: String) {
        viewModelScope.launch { authDataStore.saveRatingFilter(value) }
    }

    fun setShowImages(enabled: Boolean) {
        viewModelScope.launch { authDataStore.saveShowImages(enabled) }
    }

    fun setShowVideos(enabled: Boolean) {
        viewModelScope.launch { authDataStore.saveShowVideos(enabled) }
    }

    fun setShowGifs(enabled: Boolean) {
        viewModelScope.launch { authDataStore.saveShowGifs(enabled) }
    }

    fun setSafeMode(enabled: Boolean) {
        viewModelScope.launch { authDataStore.saveSafeMode(enabled) }
    }

    fun addBlacklistTag(tag: String) {
        viewModelScope.launch { blacklistDataStore.addTag(tag) }
    }

    fun removeBlacklistTag(tag: String) {
        viewModelScope.launch { blacklistDataStore.removeTag(tag) }
    }

    fun setBlacklist(tags: List<String>) {
        viewModelScope.launch { blacklistDataStore.setTags(tags) }
    }

    fun formatTraffic(bytes: Long): String = trafficTracker.formatBytes(bytes)
    fun formatCacheSize(bytes: Long): String = trafficTracker.formatBytes(bytes)

    fun clearCache() {
        if (_clearing.value) return
        _clearing.value = true
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val loader = SingletonImageLoader.get(app)
                    loader.diskCache?.clear()
                    loader.memoryCache?.clear()
                    (app as? E6Application)?.clearVideoCache()

                    app.cacheDir.listFiles()
                        ?.filterNot { it.name == "image_cache" || it.name == "video_cache" }
                        ?.forEach { deleteRecursive(it) }
                }
                DiagnosticLogger.i("Settings", "Application caches cleared")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                DiagnosticLogger.e("Settings", "Cache clear failed", exception)
            } finally {
                _cacheBytes.value = withContext(NonCancellable + Dispatchers.IO) {
                    runCatching { computeCacheBytes() }.getOrDefault(0L)
                }
                _clearing.value = false
            }
        }
    }

    private fun computeCacheBytes(): Long = dirSize(app.cacheDir)

    private fun dirSize(dir: java.io.File): Long {
        if (!dir.exists()) return 0L
        var total = 0L
        if (dir.isFile) return dir.length()
        val files = dir.listFiles() ?: return 0L
        files.forEach { f ->
            total += if (f.isDirectory) dirSize(f) else f.length()
        }
        return total
    }

    private fun deleteRecursive(file: java.io.File) {
        if (!file.exists()) return
        if (file.isDirectory) {
            file.listFiles()?.forEach { deleteRecursive(it) }
        }
        file.delete()
    }
}
