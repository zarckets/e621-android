package com.e621.net.data.api.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CommentDto(
    val id: Int = 0,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("post_id") val postId: Int = 0,
    @SerialName("creator_id") val creatorId: Int = 0,
    val body: String = "",
    val score: Int = 0,
    @SerialName("updated_at") val updatedAt: String = "",
    @SerialName("updater_id") val updaterId: Int? = null,
    @SerialName("do_not_bump_post") val doNotBumpPost: Boolean = false,
    @SerialName("is_hidden") val isHidden: Boolean = false,
    @SerialName("is_sticky") val isSticky: Boolean = false,
    @SerialName("warning_type") val warningType: String? = null,
    @SerialName("warning_user_id") val warningUserId: Int? = null,
    @SerialName("creator_name") val creatorName: String = "",
    @SerialName("updater_name") val updaterName: String? = null,
    val vote: Int? = null
)
