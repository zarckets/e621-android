package com.e621.net.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Locale

@Entity(tableName = "posts")
data class PostEntity(
    @PrimaryKey val id: Int,
    val previewUrl: String?,
    val sampleUrl: String?,
    val fileUrl: String?,
    val width: Int = 0,
    val height: Int = 0,
    val rating: String = "s",
    val score: Int = 0,
    val favCount: Int = 0,
    val commentCount: Int = 0,
    val artist: String?,
    val uploader: String?,
    val description: String = "",
    val cachedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "watched_tags")
data class WatchedTagEntity(
    @PrimaryKey val tag: String,
    val lastPostId: Int? = null,
    val addedAt: Long = System.currentTimeMillis()
)

internal fun normalizeWatchedTag(value: String): String = value
    .trim()
    .lowercase(Locale.ROOT)
    .replace(Regex("\\s+"), "_")
