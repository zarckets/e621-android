package com.e621.net

import android.app.Application
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.hilt.work.HiltWorkerFactory
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.work.Configuration
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.gif.AnimatedImageDecoder
import coil3.gif.GifDecoder
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.request.CachePolicy
import coil3.request.crossfade
import com.e621.net.diagnostics.DiagnosticLogger
import com.e621.net.di.MediaClient
import dagger.hilt.android.HiltAndroidApp
import okhttp3.OkHttpClient
import okio.Path.Companion.toOkioPath
import java.io.File
import javax.inject.Inject

@OptIn(UnstableApi::class)
@HiltAndroidApp
class E6Application : Application(), Configuration.Provider, SingletonImageLoader.Factory {

    companion object {
        private const val MIB = 1024L * 1024L
        private const val MIN_DISK_CACHE_BYTES = 64L * MIB
        private const val MAX_VIDEO_CACHE_BYTES = 256L * MIB
        private const val MAX_IMAGE_CACHE_BYTES = 192L * MIB
    }

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject @MediaClient lateinit var mediaOkHttpClient: OkHttpClient

    private val videoCacheDirectory: File
        get() = cacheDir.resolve("video_cache")

    private val videoDatabaseProvider by lazy {
        StandaloneDatabaseProvider(this)
    }

    private val videoCache by lazy {
        SimpleCache(
            videoCacheDirectory,
            LeastRecentlyUsedCacheEvictor(diskCacheBudget(MAX_VIDEO_CACHE_BYTES)),
            videoDatabaseProvider
        )
    }

    val videoDataSourceFactory: DataSource.Factory by lazy {
        CacheDataSource.Factory()
            .setCache(videoCache)
            .setUpstreamDataSourceFactory(OkHttpDataSource.Factory(mediaOkHttpClient))
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        try {
            DiagnosticLogger.install(this)
        } catch (throwable: Throwable) {
            Log.e("E621Diagnostics", "Early diagnostics setup failed", throwable)
        }
    }

    override fun onCreate() {
        super.onCreate()
        DiagnosticLogger.install(this)
        DiagnosticLogger.i("Application", "Application onCreate")

        Thread({ cleanupLegacyCoilCache() }, "E621-LegacyCacheCleanup").start()

        Thread(
            {
                try {
                    videoCache
                } catch (throwable: Throwable) {
                    DiagnosticLogger.w("VideoCache", "Could not pre-initialize video cache", throwable)
                }
            },
            "E621-VideoCacheInit"
        ).start()
    }

    fun clearVideoCache() {
        val cache = videoCache
        val keys = cache.keys.toList()
        keys.forEach(cache::removeResource)
        DiagnosticLogger.i("VideoCache", "Cleared ${keys.size} cached video resources")
    }

    private fun cleanupLegacyCoilCache() {
        try {
            val legacy = cacheDir.resolve("coil3_disk_cache")
            if (legacy.exists() && !legacy.deleteRecursively()) {
                DiagnosticLogger.w("ImageCache", "Could not fully remove legacy Coil cache")
            }
        } catch (throwable: Throwable) {
            DiagnosticLogger.w("ImageCache", "Legacy Coil cache cleanup failed", throwable)
        }
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun newImageLoader(context: android.content.Context): ImageLoader {
        return ImageLoader.Builder(context)
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.15)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache").toOkioPath())
                    .maxSizeBytes(diskCacheBudget(MAX_IMAGE_CACHE_BYTES))
                    .build()
            }
            .diskCachePolicy(CachePolicy.ENABLED)
            .networkCachePolicy(CachePolicy.ENABLED)
            .components {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    add(AnimatedImageDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .crossfade(true)
            .build()
    }

    private fun diskCacheBudget(maxBytes: Long): Long {
        val fivePercentOfFreeSpace = (cacheDir.usableSpace / 20L).coerceAtLeast(0L)
        return fivePercentOfFreeSpace.coerceIn(MIN_DISK_CACHE_BYTES, maxBytes)
    }
}
