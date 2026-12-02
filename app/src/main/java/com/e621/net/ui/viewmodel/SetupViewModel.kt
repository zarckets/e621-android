package com.e621.net.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.e621.net.data.local.AuthDataStore
import com.e621.net.data.local.BlacklistDataStore
import com.e621.net.ui.BlacklistPreset
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class SetupViewModel @Inject constructor(
    private val authDataStore: AuthDataStore,
    private val blacklistDataStore: BlacklistDataStore
) : ViewModel() {

    private val _ratingFilter = MutableStateFlow("all")
    val ratingFilter: StateFlow<String> = _ratingFilter.asStateFlow()

    private val _safeMode = MutableStateFlow(false)
    val safeMode: StateFlow<Boolean> = _safeMode.asStateFlow()

    private val _preset = MutableStateFlow(BlacklistPreset.NONE)
    val preset: StateFlow<BlacklistPreset> = _preset.asStateFlow()

    private var finished = false

    fun setRatingFilter(value: String) {
        _ratingFilter.value = value
    }

    fun setSafeMode(enabled: Boolean) {
        _safeMode.value = enabled
    }

    fun selectPreset(preset: BlacklistPreset) {
        _preset.value = preset
    }

    fun finish(onDone: () -> Unit) {
        if (finished) return
        finished = true
        viewModelScope.launch {
            authDataStore.saveRatingFilter(_ratingFilter.value)
            authDataStore.saveSafeMode(_safeMode.value)
            blacklistDataStore.setTags(_preset.value.tags)
            authDataStore.saveSetupCompleted()
            onDone()
        }
    }

    fun skip(onDone: () -> Unit) {
        if (finished) return
        finished = true
        viewModelScope.launch {
            authDataStore.saveSetupCompleted()
            onDone()
        }
    }
}
