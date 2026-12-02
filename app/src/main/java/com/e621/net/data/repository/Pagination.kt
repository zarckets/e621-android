package com.e621.net.data.repository

const val MAX_NUMERIC_PAGE = 750

const val DEFAULT_PAGE_SIZE = 71

data class PageCursor(
    val param: String?,
    val numericPage: Int?,
    val usingCursor: Boolean
) {
    companion object {

        val First = PageCursor(param = null, numericPage = 1, usingCursor = false)
    }
}

fun cursorBefore(postId: Int): String = "b$postId"

fun cursorAfter(postId: Int): String = "a$postId"

fun cursorPageBefore(postId: Int): PageCursor = PageCursor(
    param = cursorBefore(postId),
    numericPage = null,
    usingCursor = true
)

fun shouldSwitchToCursor(nextNumericPage: Int, lastPostId: Int?): Boolean =
    nextNumericPage > MAX_NUMERIC_PAGE && lastPostId != null

fun nextPageCursor(current: PageCursor, lastPostId: Int?): PageCursor? = when {

    current.usingCursor -> lastPostId?.let { cursorPageBefore(it) }

    shouldSwitchToCursor((current.numericPage ?: MAX_NUMERIC_PAGE) + 1, lastPostId) ->
        lastPostId?.let { cursorPageBefore(it) }

    else -> {
        val next = (current.numericPage ?: 1) + 1
        if (next > MAX_NUMERIC_PAGE) null else PageCursor(
            param = next.toString(),
            numericPage = next,
            usingCursor = false
        )
    }
}

fun cursorFallback(lastPostId: Int?): PageCursor? =
    lastPostId?.let { cursorPageBefore(it) }

fun <T> List<T>.dedupeById(id: (T) -> Int): List<T> {
    if (size < 2) return this
    val seen = HashSet<Int>(size)
    val output = ArrayList<T>(size)
    for (item in this) {
        if (seen.add(id(item))) output.add(item)
    }
    return output
}
