package com.e621.net.data.repository

import com.e621.net.data.api.E621Api
import com.e621.net.data.content.ContentPolicySnapshot
import com.e621.net.data.toUi
import com.e621.net.ui.PoolUi
import com.e621.net.ui.PostUi
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PoolRepository @Inject constructor(
    private val api: E621Api,
    private val postRepo: PostRepository
) {
    suspend fun searchPools(name: String? = null, page: String? = null, limit: Int = 50): Result<List<PoolUi>> = repositoryResult {
        api.getPools(name = name, page = page, limit = limit).map { it.toUi() }
    }

    suspend fun getPool(id: Int): Result<PoolUi> = repositoryResult {
        api.getPool(id).toUi()
    }

    suspend fun poolsByIds(ids: List<Int>): Result<List<PoolUi>> = repositoryResult {
        if (ids.isEmpty()) return@repositoryResult emptyList()
        val capped = ids.distinct().take(MAX_POOL_IDS)
        api.getPools(ids = capped.joinToString(","), limit = capped.size).map { it.toUi() }
    }

    private companion object {
        const val MAX_POOL_IDS = 20
    }

    suspend fun getPoolPosts(
        pool: PoolUi,
        policy: ContentPolicySnapshot,
        pageSize: Int = 100,
        onChunkLoaded: suspend (loaded: List<PostUi>, count: Int, total: Int) -> Unit
    ): Result<List<PostUi>> = repositoryResult {
        require(pageSize > 0) { "pageSize must be positive" }
        val orderedIds = pool.postIds
        if (orderedIds.isEmpty()) return@repositoryResult emptyList()

        val allPosts = mutableListOf<PostUi>()
        val byId = mutableMapOf<Int, PostUi>()
        var i = 0
        while (i < orderedIds.size) {
            val chunk = orderedIds.subList(i, (i + pageSize).coerceAtMost(orderedIds.size))
            val tag = "id:${chunk.joinToString(",")}"
            val fetched = postRepo.getPostsPage(
                tags = tag,
                limit = pageSize,
                policy = policy
            ).getOrThrow().posts
            fetched.forEach { post -> byId[post.id] = post }
            chunk.forEach { id -> byId[id]?.let { allPosts.add(it) } }
            i += chunk.size
            onChunkLoaded(allPosts.toList(), i, orderedIds.size)
        }
        allPosts
    }
}
