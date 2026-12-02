package com.e621.net.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Database(entities = [PostEntity::class, WatchedTagEntity::class], version = 2, exportSchema = true)
abstract class E6Database : RoomDatabase() {
    abstract fun watchedTagDao(): WatchedTagDao
}

private data class MigratedWatchedTag(
    val lastPostId: Int?,
    val addedAt: Long
)

internal val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val merged = linkedMapOf<String, MigratedWatchedTag>()
        db.query("SELECT tag, lastPostId, addedAt FROM watched_tags").use { cursor ->
            val tagIndex = cursor.getColumnIndexOrThrow("tag")
            val lastPostIdIndex = cursor.getColumnIndexOrThrow("lastPostId")
            val addedAtIndex = cursor.getColumnIndexOrThrow("addedAt")
            while (cursor.moveToNext()) {
                val tag = normalizeWatchedTag(cursor.getString(tagIndex))
                if (tag.isBlank()) continue

                val lastPostId = if (cursor.isNull(lastPostIdIndex)) {
                    null
                } else {
                    cursor.getInt(lastPostIdIndex).takeIf { it > 0 }
                }
                val addedAt = cursor.getLong(addedAtIndex)
                val previous = merged[tag]
                merged[tag] = MigratedWatchedTag(
                    lastPostId = listOfNotNull(previous?.lastPostId, lastPostId).maxOrNull(),
                    addedAt = previous?.addedAt?.let { minOf(it, addedAt) } ?: addedAt
                )
            }
        }

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS watched_tags_new (
                tag TEXT NOT NULL,
                lastPostId INTEGER,
                addedAt INTEGER NOT NULL,
                PRIMARY KEY(tag)
            )
            """.trimIndent()
        )
        merged.forEach { (tag, value) ->
            db.execSQL(
                "INSERT INTO watched_tags_new (tag, lastPostId, addedAt) VALUES (?, ?, ?)",
                arrayOf<Any?>(tag, value.lastPostId, value.addedAt)
            )
        }
        db.execSQL("DROP TABLE watched_tags")
        db.execSQL("ALTER TABLE watched_tags_new RENAME TO watched_tags")
    }
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): E6Database {
        return Room.databaseBuilder(
            context,
            E6Database::class.java,
            "e6_cache.db"
        ).addMigrations(MIGRATION_1_2).build()
    }

    @Provides
    @Singleton
    fun provideWatchedTagDao(db: E6Database): WatchedTagDao = db.watchedTagDao()
}
