package com.e621.net.data.api

import com.e621.net.BuildConfig
import com.e621.net.data.local.AuthDataStore
import com.e621.net.data.local.RequestPreferences
import com.e621.net.di.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Credentials
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class E621AuthInterceptor @Inject constructor(
    private val authDataStore: AuthDataStore,
    @ApplicationScope private val applicationScope: CoroutineScope,
) : Interceptor {

    @Volatile
    private var snapshot = AuthSnapshot()

    private val refreshMutex = Mutex()

    init {
        applicationScope.launch {
            authDataStore.requestPreferencesFlow.collectLatest { preferences ->
                publish(preferences)
            }
        }
    }

    suspend fun refresh(): Boolean = refreshMutex.withLock {
        try {
            publish(authDataStore.requestPreferences())
            true
        } catch (_: Exception) {

            snapshot = AuthSnapshot(loaded = false)
            false
        }
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val auth = snapshot
        val original = chain.request()
        val isApiHost = original.url.host == "e621.net" || original.url.host == "e926.net"

        val builder = original.newBuilder()
        if (isApiHost && !auth.login.isNullOrBlank() && !auth.apiKey.isNullOrBlank()) {

            builder.header("User-Agent", withCreditSuffix(auth.userAgent, auth.login))
            builder.header("Authorization", Credentials.basic(auth.login, auth.apiKey))
        } else {
            builder.header("User-Agent", auth.userAgent)
        }
        if (isApiHost) builder.header("Accept", "application/json")

        return chain.proceed(builder.build())
    }

    private fun publish(preferences: RequestPreferences) {
        snapshot = AuthSnapshot(
            loaded = true,
            login = preferences.username.takeIf { it.isNotBlank() },
            apiKey = preferences.apiKey.takeIf { it.isNotBlank() },
            userAgent = sanitizeUserAgent(preferences.customUserAgent).takeIf { it.isNotBlank() }
                ?: defaultUserAgent()
        )
    }

    private data class AuthSnapshot(
        val loaded: Boolean = false,
        val login: String? = null,
        val apiKey: String? = null,
        val userAgent: String = defaultUserAgent()
    )

    private companion object {
        fun defaultUserAgent(): String = "E621Android/${BuildConfig.VERSION_NAME} (Android)"
    }
}

internal fun withCreditSuffix(userAgent: String, login: String): String {
    val suffix = " (by $login on e621)"
    val room = (MAX_USER_AGENT_CHARS - suffix.length).coerceAtLeast(0)
    return sanitizeUserAgent(userAgent.take(room) + suffix)
}

private const val MAX_USER_AGENT_CHARS = 160

internal fun sanitizeUserAgent(value: String): String = value
    .asSequence()
    .filter { character -> character.code in 0x20..0x7E }
    .joinToString(separator = "")
    .trim()
    .take(160)
