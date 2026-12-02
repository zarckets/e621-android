package com.e621.net.data.local

import android.content.Context
import com.e621.net.diagnostics.DiagnosticLogger
import com.e621.net.ui.PostUi
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PostPageCache @Inject constructor(
    @ApplicationContext private val context: Context
) {

    @Serializable
    private data class Entry(
        val savedAt: Long,
        val posts: List<PostUi>
    )

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val mutex = Mutex()

    private val directory: File
        get() = File(context.cacheDir, DIRECTORY)

    fun keyOf(vararg parts: String): String = parts.joinToString("|").sha1Hex()

    suspend fun read(key: String): List<PostUi>? = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching {
                val file = fileFor(key)
                if (!file.exists()) return@runCatching null
                json.decodeFromString(Entry.serializer(), file.readText())
                    .posts
                    .takeIf { it.isNotEmpty() }
            }.onFailure { throwable ->
                DiagnosticLogger.w("PostPageCache", "Could not read page $key", throwable)
            }.getOrNull()
        }
    }

    suspend fun write(key: String, posts: List<PostUi>) = withContext(Dispatchers.IO) {
        if (posts.isEmpty()) return@withContext
        mutex.withLock {
            runCatching {
                val file = fileFor(key)
                file.parentFile?.mkdirs()
                val temp = File(file.parentFile, "${file.name}.tmp")
                temp.writeText(
                    json.encodeToString(
                        Entry.serializer(),
                        Entry(savedAt = System.currentTimeMillis(), posts = posts)
                    )
                )
                if (!temp.renameTo(file)) {
                    file.delete()
                    if (!temp.renameTo(file)) temp.delete()
                }
            }.onFailure { throwable ->
                DiagnosticLogger.w("PostPageCache", "Could not write page $key", throwable)
            }
        }
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching { directory.deleteRecursively() }
        }
    }

    private fun fileFor(key: String): File = File(directory, "$key.json")

    private companion object {
        const val DIRECTORY = "page_cache"
    }
}

private fun String.sha1Hex(): String {
    val digest = MessageDigest.getInstance("SHA-1").digest(toByteArray(Charsets.UTF_8))
    return digest.joinToString(separator = "") { byte -> "%02x".format(byte) }
}
