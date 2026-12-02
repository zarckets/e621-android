package com.e621.net.data.repository

import android.content.Context
import com.e621.net.data.api.E621Api
import com.e621.net.data.content.ContentPolicy
import com.e621.net.data.croppedAvatarUrl
import com.e621.net.diagnostics.DiagnosticLogger
import com.e621.net.ui.Rating
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class AvatarEntry(
    val url: String?,
    val rating: String? = null
)

@Singleton
class AvatarRepository @Inject constructor(
    private val api: E621Api,
    private val contentPolicy: ContentPolicy,
    @ApplicationContext private val context: Context
) {

    private val json = Json { ignoreUnknownKeys = true }
    private val cacheLock = Mutex()
    private val userLocks = mutableMapOf<Int, Mutex>()
    private val memory = mutableMapOf<Int, AvatarEntry?>()
    private var diskLoaded = false

    private val cacheFile: File
        get() = File(context.cacheDir, "avatars/avatars.json")

    suspend fun avatarUrlFor(userId: Int): String? {
        if (userId <= 0) return null

        val cached = peek(userId)
        if (cached.first) return allowed(cached.second)

        val lock = cacheLock.withLock {
            if (userLocks.size > MAX_LOCKS) userLocks.clear()
            userLocks.getOrPut(userId) { Mutex() }
        }

        return lock.withLock {
            val again = peek(userId)
            if (again.first) return@withLock allowed(again.second)

            val entry = runCatching { resolve(userId) }
                .onFailure { failure ->
                    DiagnosticLogger.w("Avatar", "Could not resolve avatar for user $userId", failure)
                }
                .getOrNull()

            val snapshot = cacheLock.withLock {
                if (memory.size >= MAX_ENTRIES) memory.clear()
                memory[userId] = entry
                memory.toMap()
            }
            persist(snapshot)
            allowed(entry)
        }
    }

    private suspend fun allowed(entry: AvatarEntry?): String? {
        val rating = entry?.rating?.firstOrNull()?.let { char -> Rating.fromChar(char) }
            ?: return entry?.url
        return if (contentPolicy.current().allowsRating(rating)) entry.url else null
    }

    private suspend fun resolve(userId: Int): AvatarEntry? {
        val user = api.getUser(userId)
        val avatarPostId = user.avatarId ?: return null
        val post = api.getPost(avatarPostId)
        val url = if (user.hasCroppedAvatar) {
            croppedAvatarUrl(userId)
        } else {
            post.files?.preview?.webp ?: post.files?.preview?.jpg
        }
        return AvatarEntry(url = url, rating = post.rating)
    }

    private suspend fun peek(userId: Int): Pair<Boolean, AvatarEntry?> = cacheLock.withLock {
        ensureLoadedLocked()
        if (memory.containsKey(userId)) true to memory[userId] else false to null
    }

    private suspend fun ensureLoadedLocked() {
        if (diskLoaded) return
        diskLoaded = true
        withContext(Dispatchers.IO) {
            runCatching {
                val file = cacheFile
                if (!file.exists()) return@runCatching
                memory.putAll(json.decodeFromString(SERIALIZER, file.readText()))
            }
        }
    }

    private suspend fun persist(snapshot: Map<Int, AvatarEntry?>) {
        withContext(Dispatchers.IO) {
            runCatching {
                val file = cacheFile
                file.parentFile?.mkdirs()
                val temp = File(file.parentFile, "${file.name}.tmp")
                temp.writeText(json.encodeToString(SERIALIZER, snapshot))
                if (!temp.renameTo(file)) {
                    file.delete()
                    temp.renameTo(file)
                }
            }
        }
    }

    private companion object {
        const val MAX_ENTRIES = 1_000
        const val MAX_LOCKS = 512
        val SERIALIZER = MapSerializer(
            Int.serializer(),
            AvatarEntry.serializer().nullable
        )
    }
}
