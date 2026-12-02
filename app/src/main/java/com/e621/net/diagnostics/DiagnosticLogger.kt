package com.e621.net.diagnostics

import android.app.ActivityManager
import android.app.Application
import android.app.ApplicationExitInfo
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Process as AndroidProcess
import android.util.Log as AndroidLog
import androidx.annotation.OptIn
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import androidx.media3.common.util.Log as Media3Log
import androidx.media3.common.util.UnstableApi
import com.e621.net.BuildConfig
import java.io.BufferedWriter
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStreamWriter
import java.io.StringWriter
import java.time.Instant
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.system.exitProcess

object DiagnosticLogger {
    private const val ANDROID_TAG_PREFIX = "E621/"
    private const val DIAGNOSTICS_DIR = "diagnostics"
    private const val CURRENT_LOG = "log.txt"
    private const val PREVIOUS_LOG = "log.1.txt"
    private const val MAX_LOG_BYTES = 4L * 1024L * 1024L
    private const val MAX_EVENT_CHARS = 128 * 1024
    private const val MAX_SNAPSHOT_CHARS = 8 * 1024 * 1024
    private const val SHARE_DIR = "diagnostics_share"
    private const val SHARE_MAX_AGE_MS = 24L * 60L * 60L * 1000L
    private const val PREFS_NAME = "diagnostic_logger"
    private const val PREF_LAST_EXIT_TIME = "last_exit_time"

    private val installed = AtomicBoolean(false)
    private val handlingCrash = AtomicBoolean(false)
    private val crashContext = AtomicReference("app-start")
    private val fileLock = Any()

    private val ioExecutor: ScheduledExecutorService =
        Executors.newSingleThreadScheduledExecutor { runnable ->
            Thread(runnable, "E621-Diagnostics").apply {
                isDaemon = true
                uncaughtExceptionHandler = Thread.UncaughtExceptionHandler { _, throwable ->
                    try {
                        AndroidLog.e("E621Diagnostics", "Diagnostics worker failed", throwable)
                    } catch (_: Throwable) {

                    }
                }
            }
        }

    private lateinit var application: Application
    private lateinit var currentLog: File
    private lateinit var previousLog: File
    private var currentStream: FileOutputStream? = null
    private var writer: BufferedWriter? = null
    private var logcatProcess: Process? = null

    @OptIn(UnstableApi::class)
    fun install(app: Application) {
        if (!installed.compareAndSet(false, true)) return

        application = app
        try {
            val directory = File(app.filesDir, DIAGNOSTICS_DIR)
            if (!directory.exists() && !directory.mkdirs()) {
                throw IOException("Could not create internal diagnostics directory")
            }
            currentLog = File(directory, CURRENT_LOG)
            previousLog = File(directory, PREVIOUS_LOG)

            ioExecutor.execute { appendEventSync(buildSessionHeader()) }
            installCrashHandler()
            installMedia3Logger()
            if (BuildConfig.DEBUG) startLogcatCapture()

            setCrashContext("app-start")
            ioExecutor.execute {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    recordHistoricalExits()
                }
            }
        } catch (throwable: Throwable) {

            installed.set(false)
            try {
                AndroidLog.e("E621Diagnostics", "Diagnostics installation failed", throwable)
            } catch (_: Throwable) {

            }
        }
    }

    fun d(tag: String, message: String, throwable: Throwable? = null) {
        if (BuildConfig.DEBUG) {
            enqueue("DEBUG", AndroidLog.DEBUG, tag, message, throwable, mirrorToAndroid = true)
        }
    }

    fun i(tag: String, message: String, throwable: Throwable? = null) =
        enqueue("INFO", AndroidLog.INFO, tag, message, throwable, mirrorToAndroid = true)

    fun w(tag: String, message: String, throwable: Throwable? = null) =
        enqueue("WARN", AndroidLog.WARN, tag, message, throwable, mirrorToAndroid = true)

    fun e(tag: String, message: String, throwable: Throwable? = null) =
        enqueue("ERROR", AndroidLog.ERROR, tag, message, throwable, mirrorToAndroid = true)

    suspend fun createShareUri(): Uri? = withContext(Dispatchers.IO) {
        if (
            !installed.get() ||
            !::application.isInitialized ||
            !::currentLog.isInitialized
        ) {
            return@withContext null
        }

        try {
            val directory = File(application.cacheDir, SHARE_DIR)
            if (!directory.exists() && !directory.mkdirs()) {
                throw IOException("Could not create diagnostics share directory")
            }

            val cutoff = System.currentTimeMillis() - SHARE_MAX_AGE_MS
            directory.listFiles()?.forEach { file ->
                if (file.isFile && file.lastModified() < cutoff) file.delete()
            }

            val shareFile = File(
                directory,
                "log_${System.currentTimeMillis()}_${UUID.randomUUID()}.txt"
            )
            val snapshot = buildSnapshot()
            FileOutputStream(shareFile, false).use { output ->
                output.write(snapshot)
                output.flush()
                output.fd.sync()
            }

            FileProvider.getUriForFile(
                application,
                "${application.packageName}.fileprovider",
                shareFile
            )
        } catch (throwable: Throwable) {
            appendInternalNotice("Could not prepare diagnostics log for sharing", throwable)
            null
        }
    }

    fun setCrashContext(value: String) {
        val safe = redact(value).replace('\n', ' ').take(128)
        crashContext.set(safe)
        if (!installed.get() || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return

        try {
            ioExecutor.execute {
                try {
                    application.getSystemService(ActivityManager::class.java)
                        .setProcessStateSummary(safe.toByteArray(Charsets.UTF_8))
                } catch (throwable: Throwable) {
                    appendInternalNotice("Could not set process state summary", throwable)
                }
            }
        } catch (throwable: Throwable) {
            fallbackAndroidLog("Could not queue process state summary", throwable)
        }
    }

    fun safeUrl(raw: String): String {
        return try {
            val uri = Uri.parse(raw)
            redact(uri.buildUpon().clearQuery().fragment(null).build().toString())
        } catch (_: Throwable) {
            redact(raw.substringBefore('?').substringBefore('#'))
        }
    }

    private fun enqueue(
        level: String,
        androidPriority: Int,
        tag: String,
        message: String,
        throwable: Throwable?,
        mirrorToAndroid: Boolean
    ) {
        try {
            val safeTag = redact(tag).replace('\n', '_').take(80)
            val safeMessage = redact(message)
            val safeThrowable = throwable?.let(::stackTrace)

            if (mirrorToAndroid) {
                val androidMessage = buildString {
                    append(safeMessage)
                    if (!safeThrowable.isNullOrBlank()) {
                        append('\n')
                        append(safeThrowable)
                    }
                }.take(MAX_EVENT_CHARS)
                AndroidLog.println(androidPriority, ANDROID_TAG_PREFIX + safeTag, androidMessage)
            }

            if (!installed.get()) return
            val event = formatEvent(level, safeTag, safeMessage, safeThrowable)
            ioExecutor.execute {
                appendEventSync(event)
            }
        } catch (loggingFailure: Throwable) {
            fallbackAndroidLog("Logger failed for tag=$tag", loggingFailure)
        }
    }

    private fun enqueueFileOnly(
        level: String,
        tag: String,
        message: String,
        throwable: Throwable? = null
    ) {
        enqueue(level, AndroidLog.DEBUG, tag, message, throwable, mirrorToAndroid = false)
    }

    private fun formatEvent(
        level: String,
        tag: String,
        message: String,
        throwableText: String? = null
    ): String {
        return buildString {
            append(Instant.now())
            append(' ')
            append(level)
            append(" pid=")
            append(AndroidProcess.myPid())
            append(" tid=")
            append(AndroidProcess.myTid())
            append(" thread=")
            append(Thread.currentThread().name)
            append(" [")
            append(tag)
            append("] ")
            append(message)
            if (!throwableText.isNullOrBlank()) {
                append('\n')
                append(throwableText)
            }
            append('\n')
        }.take(MAX_EVENT_CHARS)
    }

    private fun appendEventSync(event: String, syncToDisk: Boolean = false) {
        if (!::currentLog.isInitialized) return
        try {
            synchronized(fileLock) {
                val bytes = event.toByteArray(Charsets.UTF_8).size.toLong()
                ensureWriterLocked(bytes)
                writer?.apply {
                    write(event)
                    flush()
                }
                if (syncToDisk) currentStream?.fd?.sync()
            }
        } catch (throwable: Throwable) {
            fallbackAndroidLog("Internal diagnostics write failed", throwable)
        }
    }

    private fun ensureWriterLocked(incomingBytes: Long) {
        if (writer != null && currentLog.length() + incomingBytes <= MAX_LOG_BYTES) return

        if (currentLog.exists() && currentLog.length() + incomingBytes > MAX_LOG_BYTES) {
            closeWriterLocked()
            if (previousLog.exists() && !previousLog.delete()) {
                fallbackAndroidLog("Could not remove old rotated diagnostics log", null)
            }
            if (!currentLog.renameTo(previousLog)) {
                currentLog.copyTo(previousLog, overwrite = true)
                if (!currentLog.delete()) {
                    FileOutputStream(currentLog, false).use { }
                }
            }
        }

        if (writer == null) {
            currentStream = FileOutputStream(currentLog, true)
            writer = BufferedWriter(OutputStreamWriter(currentStream, Charsets.UTF_8))
        }
    }

    private fun closeWriterLocked() {
        try {
            writer?.flush()
            writer?.close()
        } catch (throwable: Throwable) {
            fallbackAndroidLog("Could not close diagnostics log", throwable)
        } finally {
            writer = null
            currentStream = null
        }
    }

    private fun buildSnapshot(): ByteArray {
        synchronized(fileLock) {
            writer?.flush()
            val output = ByteArrayOutputStream()
            if (previousLog.exists()) previousLog.inputStream().use { it.copyTo(output) }
            if (currentLog.exists()) currentLog.inputStream().use { it.copyTo(output) }
            return redact(
                output.toString(Charsets.UTF_8.name()),
                MAX_SNAPSHOT_CHARS
            ).toByteArray(Charsets.UTF_8)
        }
    }

    private fun installCrashHandler() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                if (handlingCrash.compareAndSet(false, true)) {
                    val context = crashContext.get()
                    val event = formatEvent(
                        "FATAL",
                        "UncaughtException",
                        "thread=${thread.name} context=$context",
                        stackTrace(throwable)
                    )
                    appendEventSync(event, syncToDisk = true)
                }
            } catch (loggingFailure: Throwable) {
                fallbackAndroidLog("Fatal crash logging failed", loggingFailure)
            } finally {
                if (previous != null) {
                    previous.uncaughtException(thread, throwable)
                } else {
                    AndroidProcess.killProcess(AndroidProcess.myPid())
                    exitProcess(10)
                }
            }
        }
    }

    private fun startLogcatCapture() {
        val thread = Thread(
            {
                try {
                    val process = ProcessBuilder(
                        "/system/bin/logcat",
                        "--pid=${AndroidProcess.myPid()}",
                        "-v",
                        "threadtime",
                        if (BuildConfig.DEBUG) "*:I" else "*:W"
                    ).redirectErrorStream(true).start()
                    logcatProcess = process
                    process.inputStream.bufferedReader().useLines { lines ->
                        lines.forEach { line ->
                            appendEventSync(
                                formatEvent("LOGCAT", "Process", redact(line), null)
                            )
                        }
                    }
                } catch (throwable: Throwable) {
                    appendInternalNotice("Own-process logcat capture unavailable", throwable)
                }
            },
            "E621-Logcat"
        ).apply { isDaemon = true }
        thread.start()
    }

    @OptIn(UnstableApi::class)
    private fun installMedia3Logger() {
        try {
            val defaultLogger = Media3Log.Logger.DEFAULT
            Media3Log.setLogLevel(
                if (BuildConfig.DEBUG) Media3Log.LOG_LEVEL_INFO else Media3Log.LOG_LEVEL_WARNING
            )
            Media3Log.setLogStackTraces(BuildConfig.DEBUG)
            Media3Log.setLogger(object : Media3Log.Logger {
                override fun d(tag: String, message: String, throwable: Throwable?) {
                    defaultLogger.d(tag, message, throwable)
                    enqueueFileOnly("DEBUG", "Media3/$tag", message, throwable)
                }

                override fun i(tag: String, message: String, throwable: Throwable?) {
                    defaultLogger.i(tag, message, throwable)
                    enqueueFileOnly("INFO", "Media3/$tag", message, throwable)
                }

                override fun w(tag: String, message: String, throwable: Throwable?) {
                    defaultLogger.w(tag, message, throwable)
                    enqueueFileOnly("WARN", "Media3/$tag", message, throwable)
                }

                override fun e(tag: String, message: String, throwable: Throwable?) {
                    defaultLogger.e(tag, message, throwable)
                    enqueueFileOnly("ERROR", "Media3/$tag", message, throwable)
                }
            })
        } catch (throwable: Throwable) {
            appendInternalNotice("Media3 logger hook unavailable", throwable)
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun recordHistoricalExits() {
        try {
            val preferences = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val lastRecorded = preferences.getLong(PREF_LAST_EXIT_TIME, 0L)
            var newest = lastRecorded
            val exits = application.getSystemService(ActivityManager::class.java)
                .getHistoricalProcessExitReasons(application.packageName, 0, 8)
                .filter { it.timestamp > lastRecorded }
                .sortedBy { it.timestamp }

            exits.forEach { info ->
                val summary = try {
                    info.processStateSummary?.toString(Charsets.UTF_8).orEmpty()
                } catch (_: Throwable) {
                    "<unreadable>"
                }
                val trace = if (info.reason == ApplicationExitInfo.REASON_ANR) {
                    readAnrTrace(info)
                } else {
                    ""
                }
                appendEventSync(
                    formatEvent(
                        "EXIT",
                        "ApplicationExitInfo",
                        buildString {
                            append("timestamp=${info.timestamp} reason=${info.reason} status=${info.status}")
                            append(" importance=${info.importance} pss=${info.pss} rss=${info.rss}")
                            append(" description=${redact(info.description.orEmpty())}")
                            if (summary.isNotBlank()) append(" state=${redact(summary)}")
                            if (trace.isNotBlank()) append("\nANR trace:\n$trace")
                        }
                    )
                )
                newest = maxOf(newest, info.timestamp)
            }
            if (newest > lastRecorded) {
                preferences.edit().putLong(PREF_LAST_EXIT_TIME, newest).apply()
            }
        } catch (throwable: Throwable) {
            appendInternalNotice("Historical process-exit lookup failed", throwable)
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun readAnrTrace(info: ApplicationExitInfo): String {
        return try {
            val input = info.traceInputStream ?: return ""
            input.use {
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(8 * 1024)
                while (output.size() < MAX_EVENT_CHARS) {
                    val remaining = MAX_EVENT_CHARS - output.size()
                    val read = it.read(buffer, 0, minOf(buffer.size, remaining))
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                }
                redact(output.toString(Charsets.UTF_8.name()))
            }
        } catch (_: Throwable) {
            "<ANR trace unavailable>"
        }
    }

    private fun buildSessionHeader(): String {
        return try {
            val packageInfo = application.packageManager.getPackageInfo(application.packageName, 0)
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                packageInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                packageInfo.versionCode.toLong()
            }
            val memoryInfo = ActivityManager.MemoryInfo().also {
                application.getSystemService(ActivityManager::class.java).getMemoryInfo(it)
            }
            formatEvent(
                "SESSION",
                "Application",
                "start version=${packageInfo.versionName}($versionCode) sdk=${Build.VERSION.SDK_INT} " +
                    "device=${Build.MANUFACTURER}/${Build.MODEL} abi=${Build.SUPPORTED_ABIS.joinToString()} " +
                    "memoryAvailable=${memoryInfo.availMem} lowMemory=${memoryInfo.lowMemory}"
            )
        } catch (throwable: Throwable) {
            formatEvent("SESSION", "Application", "start (device details unavailable)", stackTrace(throwable))
        }
    }

    private fun appendInternalNotice(message: String, throwable: Throwable?) {
        appendEventSync(
            formatEvent(
                "WARN",
                "Diagnostics",
                redact(message),
                throwable?.let(::stackTrace)
            )
        )
    }

    private fun stackTrace(throwable: Throwable): String {
        return try {
            val output = StringWriter()
            throwable.printStackTrace(java.io.PrintWriter(output))
            redact(output.toString()).take(MAX_EVENT_CHARS)
        } catch (_: Throwable) {
            redact(throwable.toString()).take(MAX_EVENT_CHARS)
        }
    }

    private fun redact(input: String, maxChars: Int = MAX_EVENT_CHARS): String {
        var result = input.replace('\u0000', ' ').replace("\r", "")
        result = URL_VALUE.replace(result) { match ->
            try {
                val uri = Uri.parse(match.value)
                uri.buildUpon().clearQuery().fragment(null).build().toString()
            } catch (_: Throwable) {
                match.value.substringBefore('?').substringBefore('#')
            }
        }
        result = QUERY_VALUE.replace(result) { match ->
            "${match.groupValues[1]}<redacted>"
        }
        result = QUERY_SECRET.replace(result) { match ->
            "${match.groupValues[1]}=<redacted>"
        }
        result = AUTH_HEADER.replace(result) { match ->
            "${match.groupValues[1]}<redacted>"
        }
        result = BOT_TOKEN.replace(result, "<redacted-bot-token>")
        return result.take(maxChars)
    }

    private fun fallbackAndroidLog(message: String, throwable: Throwable?) {
        try {
            if (throwable != null) {
                AndroidLog.e("E621Diagnostics", message, throwable)
            } else {
                AndroidLog.e("E621Diagnostics", message)
            }
        } catch (_: Throwable) {

        }
    }

    private val QUERY_SECRET =
        Regex("(?i)(api_key|login|access_token|bot_token|token)=([^&\\s]+)")
    private val QUERY_VALUE =
        Regex("([?&][^=\\s&?#]{1,64}=)([^&\\s#]+)")
    private val URL_VALUE =
        Regex("(?i)\\bhttps?://[^\\s<>\\\"']+")
    private val AUTH_HEADER =
        Regex("(?i)(authorization\\s*:\\s*)([^\\r\\n]+)")

    private val BOT_TOKEN =
        Regex("\\d{6,12}:[A-Za-z0-9_-]{30,}")
}
