package com.e621.net.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.e621.net.data.api.ApiError
import com.e621.net.data.api.E621AuthInterceptor
import com.e621.net.data.api.toApiError
import com.e621.net.data.api.toUserMessage
import com.e621.net.data.local.AuthDataStore
import com.e621.net.data.local.PostPageCache
import com.e621.net.data.repository.AvatarRepository
import com.e621.net.data.repository.UserRepository
import com.e621.net.ui.UserUi
import com.e621.net.ui.PostInteractionStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val userRepo: UserRepository,
    private val avatarRepo: AvatarRepository,
    private val authDataStore: AuthDataStore,
    private val authInterceptor: E621AuthInterceptor,
    private val postInteractionStore: PostInteractionStore,
    private val pageCache: PostPageCache
) : ViewModel() {

    private val _user = MutableStateFlow<UserUi?>(null)
    val user: StateFlow<UserUi?> = _user.asStateFlow()

    private val _loading = MutableStateFlow(true)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var profileGeneration = 0

    fun loadProfile() {
        _loading.value = true
        _error.value = null
        profileGeneration += 1
        val generation = profileGeneration
        viewModelScope.launch {
            val preferences = authDataStore.requestPreferences()
            if (generation != profileGeneration) return@launch
            val username = preferences.username
            val apiKey = preferences.apiKey
            if (username.isNotBlank() && apiKey.isNotBlank()) {
                _isLoggedIn.value = true
                userRepo.getCurrentUser(username).fold(
                    onSuccess = { basic ->

                        val full = userRepo.getUser(basic.id).getOrNull() ?: basic
                        val resolved = if (full.avatarUrl.isNullOrBlank()) {
                            avatarRepo.avatarUrlFor(full.id)?.let { full.copy(avatarUrl = it) } ?: full
                        } else {
                            full
                        }
                        if (generation == profileGeneration) _user.value = resolved
                    },
                    onFailure = { throwable ->
                        if (generation != profileGeneration) return@fold
                        _error.value = when (val error = throwable.toApiError()) {
                            ApiError.Offline, ApiError.Timeout ->
                                "No internet connection. Your account is still signed in."

                            else -> error.toUserMessage()
                        }
                    }
                )
            } else {
                _isLoggedIn.value = false
                _user.value = null
            }
            if (generation == profileGeneration) _loading.value = false
        }
    }

    fun logout() {
        profileGeneration += 1
        viewModelScope.launch {
            postInteractionStore.clear()

            pageCache.clear()
            authDataStore.clearCredentials()
            authInterceptor.refresh()
            _user.value = null
            _isLoggedIn.value = false
            _loading.value = false
        }
    }
}
