package com.e621.net.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.blacklistDataStore: DataStore<Preferences> by preferencesDataStore(name = "blacklist_prefs")

@Singleton
class BlacklistDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val KEY_TAGS = stringPreferencesKey("tags")

    val tagsFlow: Flow<List<String>> = context.blacklistDataStore.data.map { prefs ->
        val raw = prefs[KEY_TAGS] ?: ""
        if (raw.isBlank()) emptyList()
        else raw.split('\n').map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    }

    suspend fun setTags(tags: List<String>) {
        context.blacklistDataStore.edit { prefs ->
            prefs[KEY_TAGS] = tags.joinToString("\n")
        }
    }

    suspend fun addTag(tag: String) {
        val clean = tag.trim().lowercase().replace(' ', '_')
        if (clean.isBlank()) return
        context.blacklistDataStore.edit { prefs ->
            val current = (prefs[KEY_TAGS] ?: "").split('\n').map { it.trim() }.filter { it.isNotEmpty() }
            if (clean !in current) {
                prefs[KEY_TAGS] = (current + clean).joinToString("\n")
            }
        }
    }

    suspend fun removeTag(tag: String) {
        context.blacklistDataStore.edit { prefs ->
            val current = (prefs[KEY_TAGS] ?: "").split('\n').map { it.trim() }.filter { it.isNotEmpty() }
            prefs[KEY_TAGS] = (current - tag).joinToString("\n")
        }
    }
}
