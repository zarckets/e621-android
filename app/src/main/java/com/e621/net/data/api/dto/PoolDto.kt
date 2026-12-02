package com.e621.net.data.api.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PoolDto(
    val id: Int = 0,
    val name: String = "",
    val description: String = "",
    @SerialName("post_count") val postCount: Int = 0,
    @SerialName("post_ids") val postIds: List<Int> = emptyList(),
    val creator: String? = null,
    @SerialName("creator_id") val creatorId: Int? = null,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = "",
    val category: String = "series",
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("is_deleted") val isDeleted: Boolean = false
)

@Serializable
data class PoolListDto(val pools: List<PoolDto> = emptyList())
