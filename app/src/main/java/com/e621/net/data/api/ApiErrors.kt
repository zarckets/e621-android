package com.e621.net.data.api

import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

sealed interface ApiError {

    val isRetryable: Boolean

    data object Unauthorized : ApiError {
        override val isRetryable: Boolean = false
    }

    data object Forbidden : ApiError {
        override val isRetryable: Boolean = false
    }

    data class Unprocessable(val detail: String? = null) : ApiError {
        override val isRetryable: Boolean = false
    }

    data class RateLimited(val retryAfterSeconds: Long? = null) : ApiError {
        override val isRetryable: Boolean = true
    }

    data class ServerError(val code: Int) : ApiError {
        override val isRetryable: Boolean = true
    }

    data class ClientError(val code: Int) : ApiError {
        override val isRetryable: Boolean = false
    }

    data object Offline : ApiError {
        override val isRetryable: Boolean = true
    }

    data object Timeout : ApiError {
        override val isRetryable: Boolean = true
    }

    data class MalformedResponse(val detail: String? = null) : ApiError {
        override val isRetryable: Boolean = false
    }

    data class Unexpected(val detail: String?) : ApiError {
        override val isRetryable: Boolean = true
    }
}

enum class ApiOperation {
    LoadFirstPage,
    LoadMore,
    Refresh,
    Vote,
    Favorite,
    Comment,
    Pool,
    Subscribe,
    Generic
}

fun Throwable.toApiError(): ApiError {
    var cause: Throwable? = this
    while (cause != null) {
        when (cause) {
            is HttpException -> return cause.toApiError()

            is UnknownHostException,
            is ConnectException -> return ApiError.Offline

            is SocketTimeoutException -> return ApiError.Timeout

            is SSLException -> return ApiError.Offline

            is SerializationException -> return ApiError.MalformedResponse(cause.message)

            is IOException -> return ApiError.Offline
        }
        cause = cause.cause.takeIf { it !== cause }
    }
    return ApiError.Unexpected(message?.take(200))
}

private fun HttpException.toApiError(): ApiError = when (code()) {
    401 -> ApiError.Unauthorized
    403 -> ApiError.Forbidden
    422 -> ApiError.Unprocessable(response()?.errorBody()?.string()?.take(200))
    429 -> ApiError.RateLimited(retryAfterSeconds())
    in 500..599 -> ApiError.ServerError(code())
    in 400..499 -> ApiError.ClientError(code())
    else -> ApiError.Unexpected("HTTP ${code()}")
}

private fun HttpException.retryAfterSeconds(): Long? =
    response()?.headers()?.get("Retry-After")?.trim()?.toLongOrNull()?.takeIf { it >= 0 }

fun ApiError.toUserMessage(operation: ApiOperation = ApiOperation.Generic): String = when (this) {
    ApiError.Unauthorized -> when (operation) {
        ApiOperation.Vote, ApiOperation.Favorite, ApiOperation.Comment ->
            "Sign in to e621 to do that. Your credentials were rejected."

        else -> "Sign in to e621, or check your API credentials in Settings."
    }

    ApiError.Forbidden -> when (operation) {
        ApiOperation.Vote, ApiOperation.Favorite, ApiOperation.Comment ->
            "Your account isn't allowed to do that on e621."

        else -> "Access denied by e621. Check your account, then try again."
    }

    is ApiError.Unprocessable -> when {
        operation == ApiOperation.LoadMore || operation == ApiOperation.LoadFirstPage ->
            "e621 rejected that search. Try narrowing your tags."

        operation == ApiOperation.Comment -> "e621 rejected that comment. Check its length and content."
        else -> detail?.takeIf { it.isNotBlank() } ?: "e621 rejected the request."
    }

    is ApiError.RateLimited -> retryAfterSeconds?.let {
        "Rate limited by e621. Try again in ${it}s."
    } ?: "Rate limited by e621. Wait a moment, then try again."

    is ApiError.ServerError -> if (code >= 500) {
        "e621 is having trouble (HTTP $code). This is not your connection — try again shortly."
    } else {
        "Unexpected server response (HTTP $code)."
    }

    is ApiError.ClientError -> if (code == 410) {
        "e621 does not serve results beyond page 750. Narrow the search or use a cursor."
    } else {
        "Request failed (HTTP $code)."
    }
    ApiError.Offline -> "No internet connection."
    ApiError.Timeout -> "e621 took too long to respond. Try again."
    is ApiError.MalformedResponse -> "e621 sent an unexpected response. Try again."
    is ApiError.Unexpected -> detail?.takeIf { it.isNotBlank() } ?: "Something went wrong. Try again."
}

fun ApiError.isPageDepthRejection(): Boolean = when (this) {
    is ApiError.Unprocessable -> true
    is ApiError.ClientError -> code == 410
    else -> false
}
