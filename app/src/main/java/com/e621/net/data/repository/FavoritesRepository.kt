package com.e621.net.data.repository

import com.e621.net.data.toUi
import com.e621.net.data.api.E621Api
import com.e621.net.data.content.ContentPolicy
import com.e621.net.data.content.ContentPolicySnapshot
import com.e621.net.ui.PostUi
import com.e621.net.ui.UserUi
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FavoritesRepository @Inject constructor(
    private val api: E621Api,
    private val contentPolicy: ContentPolicy
) {

    data class FavoritesPage(
        val posts: List<PostUi>,
        val rawCount: Int,

        val rawOldestId: Int?
    )

    suspend fun getFavorites(
        userId: Int? = null,
        page: String? = null,
        limit: Int = DEFAULT_PAGE_SIZE
    ): Result<List<PostUi>> = getFavoritesPage(userId, page, limit).map(FavoritesPage::posts)

    suspend fun getFavoritesPage(
        userId: Int? = null,
        page: String? = null,
        limit: Int = DEFAULT_PAGE_SIZE,
        policy: ContentPolicySnapshot? = null
    ): Result<FavoritesPage> = repositoryResult {
        val activePolicy = policy ?: contentPolicy.current()
        val rawPosts = api.getFavorites(userId = userId, limit = limit, page = page).map { it.toUi() }
        FavoritesPage(
            posts = activePolicy.filter(rawPosts),
            rawCount = rawPosts.size,
            rawOldestId = rawPosts.lastOrNull()?.id
        )
    }

    private companion object {
        const val DEFAULT_PAGE_SIZE = 71
    }
}

@Singleton
class UserRepository @Inject constructor(private val api: E621Api) {

    suspend fun getUser(userId: Int): Result<UserUi> = repositoryResult {
        api.getUser(userId).toUi()
    }

    suspend fun getCurrentUser(username: String): Result<UserUi> = repositoryResult {
        api.getCurrentUser(name = username).firstOrNull()?.toUi()
            ?: error("User '$username' not found")
    }
}
