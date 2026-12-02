package com.e621.net.ui.navigation

import android.net.Uri

sealed class Route(val route: String) {
    object Feed : Route("feed?tags={tags}") {
        const val BASE = "feed"
    }
    object Search : Route("search?query={query}") {
        const val BASE = "search"
        fun createRoute(query: String = "") =
            if (query.isNotEmpty()) "search?query=${Uri.encode(query)}" else "search"
    }
    object Favorites : Route("favorites")
    object Profile : Route("profile")
    object PostDetail : Route("post/{postId}") {
        fun createRoute(postId: Int) = "post/$postId"
    }
    object Comments : Route("comments/{postId}") {
        fun createRoute(postId: Int) = "comments/$postId"
    }
    object Login : Route("login")
    object Settings : Route("settings")
    object ScrollMode : Route("scroll_mode")
    object Subscriptions : Route("subscriptions")
    object Author : Route("author/{name}") {
        fun createRoute(name: String) = "author/${Uri.encode(name)}"
    }
    object Pool : Route("pool/{poolId}") {
        fun createRoute(poolId: Int) = "pool/$poolId"
    }
}
