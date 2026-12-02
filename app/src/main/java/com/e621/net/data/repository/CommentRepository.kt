package com.e621.net.data.repository

import com.e621.net.data.toUi
import com.e621.net.data.api.E621Api
import com.e621.net.ui.CommentUi
import com.e621.net.ui.TagUi
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CommentRepository @Inject constructor(private val api: E621Api) {

    suspend fun getComments(postId: Int): Result<List<CommentUi>> = repositoryResult {
        api.getComments(postId).map { it.toUi() }
    }

    suspend fun createComment(postId: Int, body: String): Result<CommentUi> = repositoryResult {
        api.createComment(postId, body).toUi()
    }
}

@Singleton
class TagRepository @Inject constructor(private val api: E621Api) {

    suspend fun searchTags(query: String): Result<List<TagUi>> = repositoryResult {
        api.searchTags(query).map { it.toUi() }
    }

    suspend fun getPopularTags(): Result<List<TagUi>> = repositoryResult {
        api.getTags(limit = 50).map { it.toUi() }
    }
}
