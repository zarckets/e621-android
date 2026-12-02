package com.e621.net.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchedTagDao {
    @Query("SELECT * FROM watched_tags")
    suspend fun getAll(): List<WatchedTagEntity>

    @Query("SELECT * FROM watched_tags ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<WatchedTagEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(tag: WatchedTagEntity): Long

    @Query("DELETE FROM watched_tags WHERE tag = :tag")
    suspend fun delete(tag: String): Int

    @Query(
        """
        UPDATE watched_tags
        SET lastPostId = :newPostId
        WHERE tag = :tag
          AND ((lastPostId IS NULL AND :expectedPostId IS NULL) OR lastPostId = :expectedPostId)
        """
    )
    suspend fun compareAndSetLastPostId(
        tag: String,
        expectedPostId: Int?,
        newPostId: Int
    ): Int

    @Query("SELECT * FROM watched_tags WHERE tag = :tag")
    suspend fun getByTag(tag: String): WatchedTagEntity?

    @Query("SELECT COUNT(*) FROM watched_tags")
    suspend fun count(): Int
}
