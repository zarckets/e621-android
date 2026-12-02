package com.e621.net.data.api.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserDto(
    val id: Int = 0,
    val name: String = "",
    val level: Int = 20,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("avatar_id") val avatarId: Int? = null,
    @SerialName("has_cropped_avatar") val hasCroppedAvatar: Boolean = false,

    @SerialName("post_upload_count") val postUploadCount: Int = 0,
    @SerialName("post_update_count") val postUpdateCount: Int = 0,
    @SerialName("note_count") val noteCount: Int = 0,
    @SerialName("comment_count") val commentCount: Int = 0,
    @SerialName("favorite_count") val favoriteCount: Int = 0,
    @SerialName("tag_edit_count") val tagEditCount: Int = 0,
    @SerialName("wiki_edit_count") val wikiEditCount: Int = 0,
    @SerialName("forum_post_count") val forumPostCount: Int = 0,
    @SerialName("per_page") val perPage: Int? = null,
    @SerialName("blacklisted_tags") val blacklistedTags: String? = null,
    @SerialName("favorite_tags") val favoriteTags: String? = null
)
