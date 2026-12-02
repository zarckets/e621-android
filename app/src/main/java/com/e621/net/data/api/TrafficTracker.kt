package com.e621.net.data.api

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Interceptor
import okhttp3.Response
import okhttp3.ResponseBody
import okio.Buffer
import okio.BufferedSource
import okio.ForwardingSource
import okio.buffer
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TrafficTracker @Inject constructor() {

    private val _bytesSent = AtomicLong(0)
    private val _bytesReceived = AtomicLong(0)

    private val _totalSent = MutableStateFlow(0L)
    val totalSent: StateFlow<Long> = _totalSent.asStateFlow()

    private val _totalReceived = MutableStateFlow(0L)
    val totalReceived: StateFlow<Long> = _totalReceived.asStateFlow()

    fun addSent(bytes: Long) {
        val total = _bytesSent.addAndGet(bytes)
        _totalSent.value = total
    }

    fun addReceived(bytes: Long) {
        val total = _bytesReceived.addAndGet(bytes)
        _totalReceived.value = total
    }

    fun formatBytes(bytes: Long): String = when {
        bytes < 1024 -> "$bytes B"

        bytes < 1024 * 1024 -> String.format(java.util.Locale.US, "%.1f KB", bytes / 1024.0)
        bytes < 1024 * 1024 * 1024 ->
            String.format(java.util.Locale.US, "%.1f MB", bytes / (1024.0 * 1024))
        else -> String.format(java.util.Locale.US, "%.2f GB", bytes / (1024.0 * 1024 * 1024))
    }

    val interceptor: Interceptor = Interceptor { chain ->
        val request = chain.request()
        val requestBody = request.body
        if (requestBody != null) {
            requestBody.contentLength().takeIf { it > 0L }?.let(::addSent)
        }

        val response = chain.proceed(request)
        val originalBody = response.body
        if (originalBody == null) {
            response
        } else {
            val mediaType = originalBody.contentType()
            val contentLength = originalBody.contentLength()
            val countingSource = object : ForwardingSource(originalBody.source()) {
                override fun read(sink: Buffer, byteCount: Long): Long {
                    val read = super.read(sink, byteCount)
                    if (read > 0L) addReceived(read)
                    return read
                }
            }
            response.newBuilder()
                .body(object : ResponseBody() {
                    private var bufferedSource: BufferedSource? = null
                    override fun contentType() = mediaType
                    override fun contentLength() = contentLength
                    override fun source(): BufferedSource {
                        return bufferedSource ?: countingSource.buffer().also {
                            bufferedSource = it
                        }
                    }
                })
                .build()
        }
    }
}
