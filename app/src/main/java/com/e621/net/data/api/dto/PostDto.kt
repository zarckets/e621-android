package com.e621.net.data.api.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PostListDto(
    val posts: List<PostDto> = emptyList()
)

@Serializable
data class PostDto(
    val id: Int = 0,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = "",
    val files: PostFilesDto? = null,
    val tags: PostTagsDto = PostTagsDto(),
    val rating: String = "s",
    val sources: List<String> = emptyList(),
    val description: String = "",
    @SerialName("uploader_id") val uploaderId: Int? = null,
    @SerialName("approver_id") val approverId: Int? = null,
    val score: ScoreDto = ScoreDto(),
    @SerialName("fav_count") val favCount: Int = 0,
    @SerialName("comment_count") val commentCount: Int = 0,
    val flags: PostFlagsDto = PostFlagsDto(),
    val relationships: PostRelationshipsDto = PostRelationshipsDto(),
    val pools: List<Int> = emptyList(),
    val stats: PostStatsDto? = null,
    @SerialName("uploader_name") val uploaderName: String? = null
)

@Serializable
data class PostFilesDto(
    val original: FileInfoDto? = null,
    val preview: PreviewFilesDto? = null,
    val sample: SampleFilesDto? = null,
    val meta: FileMetaDto? = null
)

@Serializable
data class FileInfoDto(
    val width: Int = 0,
    val height: Int = 0,
    val url: String? = null,
    val ext: String? = null,
    val size: Long = 0,
    val md5: String? = null,
    val duration: Float? = null
)

@Serializable
data class FileMetaDto(
    val md5: String? = null,
    val ext: String? = null,
    val size: Long = 0,
    val duration: Float? = null,
    @SerialName("has_sample") val hasSample: Boolean = false
)

@Serializable
data class PreviewFilesDto(
    val width: Int = 0,
    val height: Int = 0,
    val jpg: String? = null,
    val webp: String? = null
)

@Serializable
data class SampleFilesDto(
    val width: Int = 0,
    val height: Int = 0,
    val jpg: String? = null,
    val webp: String? = null
)

@Serializable
data class PostTagsDto(
    val general: List<String> = emptyList(),
    val artist: List<String> = emptyList(),
    val contributor: List<String> = emptyList(),
    val copyright: List<String> = emptyList(),
    val character: List<String> = emptyList(),
    val species: List<String> = emptyList(),
    val invalid: List<String> = emptyList(),
    val lore: List<String> = emptyList(),
    val meta: List<String> = emptyList()
)

@Serializable
data class ScoreDto(
    val up: Int = 0,
    val down: Int = 0,
    val total: Int = 0
)

@Serializable
data class PostFlagsDto(
    val pending: Boolean = false,
    val flagged: Boolean = false,
    @SerialName("note_locked") val noteLocked: Boolean = false,
    @SerialName("status_locked") val statusLocked: Boolean = false,
    @SerialName("rating_locked") val ratingLocked: Boolean = false,
    val deleted: Boolean = false
)

@Serializable
data class PostRelationshipsDto(
    @SerialName("parent_id") val parentId: Int? = null,
    val children: List<Int> = emptyList()
)

@Serializable
data class PostStatsDto(
    val score: ScoreDto? = null,
    @SerialName("fav_count") val favCount: Int = 0,
    @SerialName("is_favorited") val isFavorited: Boolean = false,
    val vote: Int? = null,
    @SerialName("comment_count") val commentCount: Int = 0
)

@Serializable
data class FavoritesListDto(
    val posts: List<PostDto> = emptyList()
)

@Serializable
data class FavoritePostDto(
    val post: PostDto? = null
)
