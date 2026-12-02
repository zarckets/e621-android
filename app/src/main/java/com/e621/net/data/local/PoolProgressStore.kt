package com.e621.net.data.local

import android.content.Context
import com.e621.net.diagnostics.DiagnosticLogger
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.io.File

@Singleton
class PoolProgressStore @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val json = Json { ignoreUnknownKeys = true }
    private val mutex = Mutex()

    private val pages = object : LinkedHashMap<Int, Int>(32, 0.75f, true) {}
    private var loaded = false

    private val file: File get() = File(context.filesDir, FILE_NAME)

    suspend fun pageFor(poolId: Int): Int = mutex.withLock {
        ensureLoaded()
        pages[poolId] ?: 0
    }

    suspend fun save(poolId: Int, page: Int) = mutex.withLock {
        if (poolId <= 0 || page < 0) return@withLock
        ensureLoaded()
        if (pages[poolId] == page) return@withLock

        pages[poolId] = page
        while (pages.size > MAX_ENTRIES) {
            val oldest = pages.entries.iterator()
            if (!oldest.hasNext()) break
            oldest.next()
            oldest.remove()
        }
        persist()
    }

    private suspend fun ensureLoaded() {
        if (loaded) return
        loaded = true
        withContext(Dispatchers.IO) {
            runCatching {
                if (!file.exists()) return@runCatching
                pages.putAll(json.decodeFromString(SERIALIZER, file.readText()))
            }.onFailure {
                DiagnosticLogger.w("PoolProgress", "Could not read saved pool progress", it)
            }
        }
    }

    private suspend fun persist() {
        withContext(Dispatchers.IO) {
            runCatching {
                file.parentFile?.mkdirs()
                val temp = File(file.parentFile, "$FILE_NAME.tmp")
                temp.writeText(json.encodeToString(SERIALIZER, pages.toMap()))
                if (!temp.renameTo(file)) {
                    file.delete()
                    temp.renameTo(file)
                }
            }.onFailure {
                DiagnosticLogger.w("PoolProgress", "Could not save pool progress", it)
            }
        }
    }

    private companion object {
        const val FILE_NAME = "pool_progress.json"
        const val MAX_ENTRIES = 200
        val SERIALIZER = MapSerializer(Int.serializer(), Int.serializer())
    }
}
