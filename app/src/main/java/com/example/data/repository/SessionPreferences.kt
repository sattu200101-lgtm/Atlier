package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "atelier_prefs")

class SessionPreferences(private val context: Context) {
    private object Keys {
        val USER_ID = longPreferencesKey("signed_in_user_id")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches_csv")
        val RECENTLY_VIEWED = stringPreferencesKey("recently_viewed_csv")
        val DARK_MODE = booleanPreferencesKey("dark_mode_override")
    }

    val signedInUserId: Flow<Long?> = context.dataStore.data.map { prefs ->
        val id = prefs[Keys.USER_ID] ?: -1L
        if (id > 0L) id else null
    }

    val recentSearches: Flow<List<String>> = context.dataStore.data.map { prefs ->
        prefs[Keys.RECENT_SEARCHES]
            ?.split("||")
            ?.filter { it.isNotBlank() }
            ?: emptyList()
    }

    val recentlyViewedIds: Flow<List<Long>> = context.dataStore.data.map { prefs ->
        prefs[Keys.RECENTLY_VIEWED]
            ?.split(",")
            ?.mapNotNull { it.toLongOrNull() }
            ?: emptyList()
    }

    val darkMode: Flow<Boolean?> = context.dataStore.data.map { prefs ->
        if (prefs.contains(Keys.DARK_MODE)) prefs[Keys.DARK_MODE] else null
    }

    suspend fun setSignedInUserId(userId: Long?) {
        context.dataStore.edit { prefs ->
            if (userId == null) prefs.remove(Keys.USER_ID) else prefs[Keys.USER_ID] = userId
        }
    }

    suspend fun addRecentSearch(query: String) {
        val clean = query.trim()
        if (clean.length < 2) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_SEARCHES]?.split("||")?.filter { it.isNotBlank() } ?: emptyList()
            val updated = (listOf(clean) + current.filterNot { it.equals(clean, ignoreCase = true) }).take(8)
            prefs[Keys.RECENT_SEARCHES] = updated.joinToString("||")
        }
    }

    suspend fun clearRecentSearches() {
        context.dataStore.edit { it.remove(Keys.RECENT_SEARCHES) }
    }

    suspend fun recordProductView(productId: Long) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.RECENTLY_VIEWED]?.split(",")?.mapNotNull { it.toLongOrNull() } ?: emptyList()
            val updated = (listOf(productId) + current.filterNot { it == productId }).take(10)
            prefs[Keys.RECENTLY_VIEWED] = updated.joinToString(",")
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_MODE] = enabled }
    }
}
