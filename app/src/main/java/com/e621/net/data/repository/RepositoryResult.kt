package com.e621.net.data.repository

import kotlinx.coroutines.CancellationException

internal suspend inline fun <T> repositoryResult(
    crossinline block: suspend () -> T
): Result<T> {
    return try {
        Result.success(block())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (exception: Exception) {
        Result.failure(exception)
    }
}
