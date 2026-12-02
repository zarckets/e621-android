package com.e621.net.ui.components

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import com.e621.net.BuildConfig
import com.e621.net.E6Application
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

private val downloadScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

private fun downloadClient(context: Context): OkHttpClient {
    val shared = (context.applicationContext as? E6Application)?.mediaOkHttpClient
    return shared ?: OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .followRedirects(true)
        .retryOnConnectionFailure(true)
        .build()
}

private fun downloadUserAgent(): String =
    "E621Android/${BuildConfig.VERSION_NAME} (Android)"

fun downloadFile(context: Context, url: String) {
    val appContext = context.applicationContext
    downloadScope.launch {
        var pendingUri: Uri? = null
        var legacyPartial: File? = null
        try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", downloadUserAgent())
                .build()
            downloadClient(appContext).newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Server returned ${response.code}")
                }

                val body = response.body ?: throw IOException("Server returned an empty response")
                val fileName = safeFileName(request.url.pathSegments.lastOrNull().orEmpty())
                val mimeType = body.contentType()?.toString() ?: "application/octet-stream"
                val expectedBytes = body.contentLength()

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val resolver = appContext.contentResolver
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                        put(MediaStore.Downloads.MIME_TYPE, mimeType)
                        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                        put(MediaStore.Downloads.IS_PENDING, 1)
                    }
                    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: throw IOException("Could not create the download")
                    pendingUri = uri

                    val written = resolver.openOutputStream(uri, "w")?.use { output ->
                        body.byteStream().use { input -> copyCancellable(input, output) }
                    } ?: throw IOException("Could not open the download")
                    verifyLength(expectedBytes, written)

                    val published = resolver.update(
                        uri,
                        ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) },
                        null,
                        null
                    )
                    if (published <= 0) throw IOException("Could not publish the download")
                    pendingUri = null

                    var savedName = fileName
                    runCatching {
                        resolver.query(
                            uri,
                            arrayOf(MediaStore.Downloads.DISPLAY_NAME),
                            null,
                            null,
                            null
                        )?.use { cursor ->
                            if (cursor.moveToFirst()) {
                                cursor.getString(0)?.takeIf { it.isNotBlank() }?.let { savedName = it }
                            }
                        }
                    }
                    showToast(appContext, "Saved to Downloads/$savedName")
                } else {
                    @Suppress("DEPRECATION")
                    val directory = Environment.getExternalStoragePublicDirectory(
                        Environment.DIRECTORY_DOWNLOADS
                    )
                    if (!directory.exists() && !directory.mkdirs()) {
                        throw IOException("Could not open Downloads")
                    }
                    val target = uniqueFile(directory, fileName)
                    val partial = File(directory, ".${target.name}.${System.currentTimeMillis()}.part")
                    legacyPartial = partial
                    val written = FileOutputStream(partial).use { output ->
                        body.byteStream().use { input -> copyCancellable(input, output) }
                    }
                    verifyLength(expectedBytes, written)
                    if (!partial.renameTo(target)) {
                        throw IOException("Could not finish the download")
                    }
                    legacyPartial = null
                    showToast(appContext, "Saved to Downloads/${target.name}")
                }
            }
        } catch (cancelled: CancellationException) {
            pendingUri?.let { appContext.contentResolver.delete(it, null, null) }
            legacyPartial?.delete()
            throw cancelled
        } catch (exception: Exception) {
            pendingUri?.let { runCatching { appContext.contentResolver.delete(it, null, null) } }
            legacyPartial?.delete()
            showToast(appContext, "Download failed: ${friendlyMessage(exception)}")
        }
    }
}

private suspend fun copyCancellable(input: InputStream, output: OutputStream): Long {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var total = 0L
    while (true) {
        currentCoroutineContext().ensureActive()
        val read = input.read(buffer)
        if (read < 0) break
        output.write(buffer, 0, read)
        total += read
    }
    output.flush()
    return total
}

private fun verifyLength(expected: Long, actual: Long) {
    if (expected >= 0L && expected != actual) {
        throw IOException("Incomplete download")
    }
}

private fun safeFileName(raw: String): String {

    val decoded = raw.trim()
        .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_")
        .trim('.', ' ')
        .take(120)
    return decoded.ifBlank { "e621_${System.currentTimeMillis()}" }
}

private fun uniqueFile(directory: File, requestedName: String): File {
    val direct = File(directory, requestedName)
    if (!direct.exists()) return direct

    val extension = requestedName.substringAfterLast('.', "")
    val stem = if (extension.isBlank()) requestedName else requestedName.dropLast(extension.length + 1)
    var index = 1
    while (true) {
        val candidateName = if (extension.isBlank()) "$stem ($index)" else "$stem ($index).$extension"
        val candidate = File(directory, candidateName)
        if (!candidate.exists()) return candidate
        index++
    }
}

private suspend fun showToast(context: Context, message: String) {
    withContext(Dispatchers.Main) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
}

private fun friendlyMessage(exception: Exception): String = when (exception) {
    is IOException -> exception.message?.take(60) ?: "Network error"
    else -> "Unexpected error"
}
