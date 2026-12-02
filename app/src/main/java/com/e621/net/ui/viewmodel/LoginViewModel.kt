package com.e621.net.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.e621.net.data.api.ApiError
import com.e621.net.data.api.E621AuthInterceptor
import com.e621.net.data.api.toApiError
import com.e621.net.data.local.AuthDataStore
import com.e621.net.data.repository.FavoritesRepository
import com.e621.net.diagnostics.DiagnosticLogger
import com.e621.net.ui.PostInteractionStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authDataStore: AuthDataStore,
    private val favRepo: FavoritesRepository,
    private val authInterceptor: E621AuthInterceptor,
    private val postInteractionStore: PostInteractionStore
) : ViewModel() {

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _loggedIn = MutableStateFlow(false)
    val loggedIn: StateFlow<Boolean> = _loggedIn.asStateFlow()

    private val _settled = MutableStateFlow(false)
    val settled: StateFlow<Boolean> = _settled.asStateFlow()

    fun login(username: String, apiKey: String) {
        if (username.isBlank() || apiKey.isBlank()) {
            _error.value = "Username and API key are required"
            return
        }
        if (_loading.value) return
        _loading.value = true
        _settled.value = false
        _error.value = null
        viewModelScope.launch {
            try {
                authDataStore.saveCredentials(username.trim(), apiKey.trim())
                authInterceptor.refresh()

                postInteractionStore.clear()
                _loggedIn.value = true
                _loading.value = false

                val result = favRepo.getFavorites(limit = 1)
                result.onFailure { throwable ->
                    val apiError = throwable.toApiError()
                    DiagnosticLogger.w("Login", "Credential validation failed", throwable)
                    if (apiError is ApiError.Unauthorized || apiError is ApiError.Forbidden) {

                        runCatching {
                            authDataStore.clearCredentials()
                            authInterceptor.refresh()
                        }
                        _error.value = if (apiError is ApiError.Unauthorized) {
                            "Invalid API key or username."
                        } else {
                            "Access denied. Check your API credentials."
                        }
                        _loggedIn.value = false
                    }

                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                runCatching { authDataStore.clearCredentials() }
                authInterceptor.refresh()
                _error.value = "Sign-in failed. Credentials were not saved."
                _loading.value = false
            } finally {
                _settled.value = true
            }
        }
    }
}
