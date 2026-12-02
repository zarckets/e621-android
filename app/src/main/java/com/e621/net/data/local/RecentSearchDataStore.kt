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

private val Context.recentSearchDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "recent_searches"
)

@Singleton
class RecentSearchDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private companion object {
        val KEY_ENTRIES = stringPreferencesKey("entries")
        const val MAX_ENTRIES = 12
    }

    val queriesFlow: Flow<List<String>> = context.recentSearchDataStore.data.map { preferences ->
        preferences[KEY_ENTRIES]
            ?.split('\n')
            ?.map(String::trim)
            ?.filter(String::isNotEmpty)
            ?.distinct()
            ?.take(MAX_ENTRIES)
            .orEmpty()
    }

    suspend fun add(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        context.recentSearchDataStore.edit { preferences ->
            val current = preferences[KEY_ENTRIES]
                ?.split('\n')
                ?.map(String::trim)
                ?.filter(String::isNotEmpty)
                .orEmpty()
            val updated = (listOf(clean) + current.filterNot { it.equals(clean, true) })
                .distinct()
                .take(MAX_ENTRIES)
            preferences[KEY_ENTRIES] = updated.joinToString("\n")
        }
    }

    suspend fun remove(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        context.recentSearchDataStore.edit { preferences ->
            val current = preferences[KEY_ENTRIES]
                ?.split('\n')
                ?.map(String::trim)
                ?.filter(String::isNotEmpty)
                .orEmpty()
            val updated = current.filterNot { it.equals(clean, true) }
            if (updated.isEmpty()) {
                preferences.remove(KEY_ENTRIES)
            } else {
                preferences[KEY_ENTRIES] = updated.joinToString("\n")
            }
        }
    }

    suspend fun clear() {
        context.recentSearchDataStore.edit { it.remove(KEY_ENTRIES) }
    }
}
