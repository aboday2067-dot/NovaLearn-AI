package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.novaPrefsDataStore by preferencesDataStore(name = "novalearn_prefs")

data class LocalAppPreferences(
    val language: String = "en",
    val themeMode: String = "system",
    val novaLiteMode: Boolean = false
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("preferred_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val NOVA_LITE = booleanPreferencesKey("nova_lite_mode")
    }

    val preferencesFlow: Flow<LocalAppPreferences> = context.novaPrefsDataStore.data.map { prefs ->
        LocalAppPreferences(
            language = prefs[Keys.LANGUAGE] ?: "en",
            themeMode = prefs[Keys.THEME_MODE] ?: "system",
            novaLiteMode = prefs[Keys.NOVA_LITE] ?: false
        )
    }

    suspend fun setLanguage(language: String) {
        context.novaPrefsDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = if (language == "ar") "ar" else "en"
        }
    }

    suspend fun setThemeMode(themeMode: String) {
        context.novaPrefsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = when (themeMode) {
                "light", "dark" -> themeMode
                else -> "system"
            }
        }
    }

    suspend fun setNovaLiteMode(enabled: Boolean) {
        context.novaPrefsDataStore.edit { prefs ->
            prefs[Keys.NOVA_LITE] = enabled
        }
    }
}
