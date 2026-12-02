package com.e621.net.data.api

import com.e621.net.data.api.dto.CommentDto
import com.e621.net.data.api.dto.FavoritePostDto
import com.e621.net.data.api.dto.PoolDto
import com.e621.net.data.api.dto.PostDto
import com.e621.net.data.api.dto.TagDto
import com.e621.net.data.api.dto.UserDto
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.DELETE
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface E621Api {

    @GET("posts.json")
    suspend fun getPosts(
        @Query("tags") tags: String? = null,
        @Query("page") page: String? = null,
        @Query("limit") limit: Int = 71,
        @Query("v2") v2: Boolean = true,
        @Query("mode") mode: String = "extended"
    ): List<PostDto>

    @GET("posts/{id}.json")
    suspend fun getPost(
        @Path("id") postId: Int,
        @Query("v2") v2: Boolean = true,
        @Query("mode") mode: String = "extended"
    ): PostDto

    @GET("tags.json")
    suspend fun searchTags(
        @Query("search[name_matches]") query: String,
        @Query("search[order]") order: String = "count",
        @Query("limit") limit: Int = 30
    ): List<TagDto>

    @GET("tags.json")
    suspend fun getTags(
        @Query("search[order]") order: String = "count",
        @Query("limit") limit: Int = 50
    ): List<TagDto>

    @GET("comments.json")
    suspend fun getComments(
        @Query("search[post_id]") postId: Int,
        @Query("limit") limit: Int = 100
    ): List<CommentDto>

    @FormUrlEncoded
    @POST("comments.json")
    suspend fun createComment(
        @Field("comment[post_id]") postId: Int,
        @Field("comment[body]") body: String,
        @Field("comment[do_not_bump_post]") doNotBump: Boolean = false
    ): CommentDto

    @FormUrlEncoded
    @POST("favorites.json")
    suspend fun addFavorite(
        @Field("post_id") postId: Int
    ): FavoritePostDto

    @DELETE("favorites/{post_id}.json")
    suspend fun removeFavorite(
        @Path("post_id") postId: Int
    )

    @GET("favorites.json")
    suspend fun getFavorites(
        @Query("user_id") userId: Int? = null,
        @Query("limit") limit: Int = 71,
        @Query("page") page: String? = null,
        @Query("v2") v2: Boolean = true,
        @Query("mode") mode: String = "extended"
    ): List<PostDto>

    @FormUrlEncoded
    @POST("posts/{id}/votes.json")
    suspend fun voteOnPost(
        @Path("id") postId: Int,
        @Field("score") score: Int,
        @Field("no_unvote") noUnvote: Boolean = false
    ): VoteResponse

    @GET("users/{id}.json")
    suspend fun getUser(
        @Path("id") userId: Int
    ): UserDto

    @GET("users.json")
    suspend fun getCurrentUser(
        @Query("search[name_matches]") name: String? = null,
        @Query("limit") limit: Int = 1
    ): List<UserDto>

    @GET("pools.json")
    suspend fun getPools(
        @Query("search[name_matches]") name: String? = null,

        @Query("search[id]") ids: String? = null,
        @Query("search[category]") category: String? = null,
        @Query("search[order]") order: String = "updated_at",
        @Query("page") page: String? = null,
        @Query("limit") limit: Int = 50
    ): List<PoolDto>

    @GET("pools/{id}.json")
    suspend fun getPool(@Path("id") poolId: Int): PoolDto
}

@Serializable
data class VoteResponse(
    val score: Int? = null,
    val up: Int? = null,
    val down: Int? = null,
    @SerialName("our_score") val ourScore: Int? = null
)
