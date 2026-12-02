package com.e621.net.data.repository

import com.e621.net.data.toUi
import com.e621.net.data.api.E621Api
import com.e621.net.data.content.ContentPolicy
import com.e621.net.data.content.ContentBlockedException
import com.e621.net.data.content.ContentPolicySnapshot
import com.e621.net.ui.PostUi
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PostRepository @Inject constructor(
    private val api: E621Api,
    private val contentPolicy: ContentPolicy
) {

    data class PostPage(
        val posts: List<PostUi>,
        val rawCount: Int,

        val rawOldestId: Int?
    )

    suspend fun getPosts(
        tags: String? = null,
        page: String? = null,
        limit: Int = 71,
        blacklist: List<String> = emptyList()
    ): Result<List<PostUi>> = repositoryResult {
        getPostsPage(
            tags = tags,
            page = page,
            limit = limit,
            policy = contentPolicy.current().withAdditionalBlacklist(blacklist)
        ).getOrThrow().posts
    }

    suspend fun getPostsPage(
        tags: String? = null,
        page: String? = null,
        limit: Int = 71,
        policy: ContentPolicySnapshot? = null
    ): Result<PostPage> = repositoryResult {
        val activePolicy = policy ?: contentPolicy.current()
        val rawPosts = api.getPosts(
            tags = activePolicy.buildQueryTags(tags),
            page = page,
            limit = limit
        ).map { it.toUi() }
        PostPage(
            posts = activePolicy.filter(rawPosts),
            rawCount = rawPosts.size,
            rawOldestId = rawPosts.lastOrNull()?.id
        )
    }

    suspend fun getPost(postId: Int): Result<PostUi> = repositoryResult {
        val policy = contentPolicy.current()
        val post = api.getPost(postId).toUi()
        if (!policy.allows(post)) throw ContentBlockedException(postId)
        post
    }

    suspend fun votePost(postId: Int, score: Int): Result<Unit> = repositoryResult {
        api.voteOnPost(postId, score)
    }

    suspend fun addFavorite(postId: Int): Result<Unit> = repositoryResult {
        api.addFavorite(postId)
    }

    suspend fun removeFavorite(postId: Int): Result<Unit> = repositoryResult {
        api.removeFavorite(postId)
    }
}
