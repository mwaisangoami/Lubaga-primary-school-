package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.campusDataStore by preferencesDataStore(name = "lubaga_prefs")

class SessionPreferences(private val context: Context) {
    private object Keys {
        val ACTIVE_CHILD_ID = stringPreferencesKey("active_child_id")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val BOOKMARKED_NEWS_IDS = stringSetPreferencesKey("bookmarked_news_ids")
        val READ_NEWS_IDS = stringSetPreferencesKey("read_news_ids")
    }

    val activeChildId: Flow<String?> = context.campusDataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_CHILD_ID]?.takeIf { it.isNotBlank() }
    }

    val themeMode: Flow<ThemeMode> = context.campusDataStore.data.map { prefs ->
        when (prefs[Keys.THEME_MODE]) {
            ThemeMode.LIGHT.name -> ThemeMode.LIGHT
            ThemeMode.DARK.name -> ThemeMode.DARK
            else -> ThemeMode.SYSTEM
        }
    }

    val bookmarkedNewsIds: Flow<Set<String>> = context.campusDataStore.data.map { prefs ->
        prefs[Keys.BOOKMARKED_NEWS_IDS] ?: emptySet()
    }

    val readNewsIds: Flow<Set<String>> = context.campusDataStore.data.map { prefs ->
        prefs[Keys.READ_NEWS_IDS] ?: emptySet()
    }

    suspend fun setActiveChild(childSchoolId: String) {
        context.campusDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_CHILD_ID] = childSchoolId
        }
    }

    suspend fun clearActiveChild() {
        context.campusDataStore.edit { prefs ->
            prefs.remove(Keys.ACTIVE_CHILD_ID)
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.campusDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun toggleBookmark(newsId: String) {
        if (newsId.isBlank()) return
        context.campusDataStore.edit { prefs ->
            val current = prefs[Keys.BOOKMARKED_NEWS_IDS]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(newsId)) current.remove(newsId)
            prefs[Keys.BOOKMARKED_NEWS_IDS] = current
        }
    }

    suspend fun markNewsRead(newsId: String) {
        if (newsId.isBlank()) return
        context.campusDataStore.edit { prefs ->
            val current = prefs[Keys.READ_NEWS_IDS]?.toMutableSet() ?: mutableSetOf()
            current.add(newsId)
            prefs[Keys.READ_NEWS_IDS] = current
        }
    }
}
