package com.e621.net.data.api

import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.serialization.SerializationException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class ApiErrorsTest {

    private fun httpException(
        code: Int,
        body: String = "",
        retryAfter: String? = null
    ): HttpException {
        val builder = okhttp3.Response.Builder()
            .code(code)
            .message("HTTP $code")
            .protocol(okhttp3.Protocol.HTTP_1_1)
            .request(okhttp3.Request.Builder().url("https://e621.net/posts.json").build())
        if (retryAfter != null) builder.header("Retry-After", retryAfter)
        return HttpException(
            Response.error<Any>(body.toResponseBody("application/json".toMediaType()), builder.build())
        )
    }

    @Test
    fun `401 maps to unauthorized and is not retryable`() {
        val error = httpException(401).toApiError()
        assertEquals(ApiError.Unauthorized, error)
        assertFalse(error.isRetryable)
    }

    @Test
    fun `403 maps to forbidden`() {
        assertEquals(ApiError.Forbidden, httpException(403).toApiError())
    }

    @Test
    fun `422 maps to unprocessable and is treated as a depth rejection`() {
        val error = httpException(422, """{"error":{"message":"Invalid page"}}""").toApiError()
        assertTrue(error is ApiError.Unprocessable)
        assertTrue(error.isPageDepthRejection())
        assertTrue((error as ApiError.Unprocessable).detail?.contains("Invalid page") == true)
    }

    @Test
    fun `410 is a depth rejection too`() {

        val error = httpException(
            410,
            """{"message":"You cannot go beyond page 750. Please narrow your search terms."}"""
        ).toApiError()
        assertEquals(ApiError.ClientError(410), error)
        assertTrue(error.isPageDepthRejection())
        assertTrue(error.toUserMessage().contains("750"))
    }

    @Test
    fun `429 maps to rate limited and keeps the retry-after header`() {
        val error = httpException(429, retryAfter = "12").toApiError()
        assertEquals(ApiError.RateLimited(12), error)
        assertTrue(error.isRetryable)
    }

    @Test
    fun `429 without a header still maps and stays retryable`() {
        val error = httpException(429, retryAfter = "not-a-number").toApiError()
        assertEquals(ApiError.RateLimited(null), error)
        assertTrue(error.isRetryable)
    }

    @Test
    fun `5xx maps to server error and stays retryable`() {
        listOf(500, 502, 503, 504).forEach { code ->
            val error = httpException(code).toApiError()
            assertEquals(ApiError.ServerError(code), error)
            assertTrue(error.isRetryable)
        }
    }

    @Test
    fun `other 4xx map to client error`() {
        assertEquals(ApiError.ClientError(418), httpException(418).toApiError())
    }

    @Test
    fun `transport failures map to offline or timeout`() {
        assertEquals(ApiError.Offline, UnknownHostException("e621.net").toApiError())
        assertEquals(ApiError.Offline, ConnectException("refused").toApiError())
        assertEquals(ApiError.Timeout, SocketTimeoutException("timeout").toApiError())
        assertEquals(ApiError.Offline, IOException("broken pipe").toApiError())
    }

    @Test
    fun `wrapped transport failures are still recognised`() {
        val wrapped = IllegalStateException("outer", UnknownHostException("e621.net"))
        assertEquals(ApiError.Offline, wrapped.toApiError())
    }

    @Test
    fun `malformed payloads map to a malformed response`() {
        val error = SerializationException("Unexpected JSON token").toApiError()
        assertTrue(error is ApiError.MalformedResponse)
        assertFalse(error.isRetryable)
    }

    @Test
    fun `unknown failures keep their detail`() {
        val error = IllegalStateException("something odd").toApiError()
        assertEquals(ApiError.Unexpected("something odd"), error)
    }

    @Test
    fun `unauthorized copy adapts to the operation`() {
        assertTrue(
            ApiError.Unauthorized.toUserMessage(ApiOperation.Vote).contains("Sign in")
        )
        assertTrue(
            ApiError.Unauthorized.toUserMessage(ApiOperation.LoadFirstPage).contains("Settings")
        )
    }

    @Test
    fun `rate limited copy includes the retry delay when known`() {
        assertEquals(
            "Rate limited by e621. Try again in 30s.",
            ApiError.RateLimited(30).toUserMessage(ApiOperation.LoadMore)
        )
        assertTrue(
            ApiError.RateLimited(null).toUserMessage(ApiOperation.LoadMore).contains("Wait a moment")
        )
    }

    @Test
    fun `server error copy explains it is not the user's connection`() {
        val message = ApiError.ServerError(503).toUserMessage(ApiOperation.Refresh)
        assertTrue(message.contains("503"))
        assertTrue(message.contains("not your connection"))
    }

    @Test
    fun `search-level unprocessable suggests narrowing tags`() {
        val message = ApiError.Unprocessable("bad query").toUserMessage(ApiOperation.LoadMore)
        assertTrue(message.contains("narrowing"))
    }

    @Test
    fun `comment-level unprocessable talks about the comment`() {
        val message = ApiError.Unprocessable(null).toUserMessage(ApiOperation.Comment)
        assertTrue(message.contains("comment"))
    }

    @Test
    fun `offline and timeout copy is actionable`() {
        assertEquals("No internet connection.", ApiError.Offline.toUserMessage())
        assertTrue(ApiError.Timeout.toUserMessage().contains("too long"))
    }
}
