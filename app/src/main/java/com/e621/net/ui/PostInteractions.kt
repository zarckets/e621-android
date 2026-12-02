package com.e621.net.ui

internal fun PostUi.toggleVote(requestedVote: Int): PostUi {
    require(requestedVote in -1..1) { "Vote must be -1, 0, or 1" }
    val nextVote = if (userVote == requestedVote) 0 else requestedVote
    return copy(
        score = score + (nextVote - userVote),
        userVote = nextVote
    )
}

internal fun PostUi.toggleFavorite(): PostUi {
    val nextFavorite = !isFavorited
    val delta = if (nextFavorite) 1 else -1
    return copy(
        isFavorited = nextFavorite,
        favCount = (favCount + delta).coerceAtLeast(0)
    )
}
