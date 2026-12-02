package com.e621.net.data.api.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TagDto(
    val id: Int = 0,
    val name: String = "",
    @SerialName("post_count") val postCount: Int = 0,
    @SerialName("related_tags") val relatedTags: String? = null,
    @SerialName("related_tags_updated_at") val relatedTagsUpdatedAt: String? = null,
    val category: Int = 0,
    @SerialName("is_locked") val isLocked: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class TagListDto(val tags: List<TagDto> = emptyList())
