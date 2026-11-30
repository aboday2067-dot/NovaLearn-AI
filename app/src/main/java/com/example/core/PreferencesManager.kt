package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.novaPrefsDataStore by preferencesDataStore(name = "novalearn_prefs")

data class LocalAppPreferences(
    val language: String = "en",
    val themeMode: String = "system",
    val novaLiteMode: Boolean = false,
    val novaAutoVoice: Boolean = true,
    val voiceAutoSend: Boolean = true,
    val studyPlanJson: String = "[]",
    val studyReminderEnabled: Boolean = false,
    val welcomedUids: Set<String> = emptySet()
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("preferred_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val NOVA_LITE = booleanPreferencesKey("nova_lite_mode")
        val NOVA_AUTO_VOICE = booleanPreferencesKey("nova_auto_voice")
        val VOICE_AUTO_SEND = booleanPreferencesKey("voice_auto_send")
        val STUDY_PLAN_JSON = stringPreferencesKey("study_plan_json")
        val STUDY_REMINDER_ENABLED = booleanPreferencesKey("study_reminder_enabled")
        val WELCOMED_UIDS = stringSetPreferencesKey("welcomed_uids")

        // Legacy P0 migration cleanup keys (removed on launch)
        val LEGACY_KNOWN_ACCOUNTS_JSON = stringPreferencesKey("known_accounts_json")
        val LEGACY_PENDING_REGISTRATION_JSON = stringPreferencesKey("pending_registration_json")
        val LEGACY_PENDING_PASSWORD_RESET_JSON = stringPreferencesKey("pending_password_reset_json")
    }

    val preferencesFlow: Flow<LocalAppPreferences> = context.novaPrefsDataStore.data.map { prefs ->
        LocalAppPreferences(
            language = prefs[Keys.LANGUAGE] ?: "en",
            themeMode = prefs[Keys.THEME_MODE] ?: "system",
            novaLiteMode = prefs[Keys.NOVA_LITE] ?: false,
            novaAutoVoice = prefs[Keys.NOVA_AUTO_VOICE] ?: true,
            voiceAutoSend = prefs[Keys.VOICE_AUTO_SEND] ?: true,
            studyPlanJson = prefs[Keys.STUDY_PLAN_JSON] ?: "[]",
            studyReminderEnabled = prefs[Keys.STUDY_REMINDER_ENABLED] ?: false,
            welcomedUids = prefs[Keys.WELCOMED_UIDS] ?: emptySet()
        )
    }

    suspend fun clearLegacyCredentialCaches() {
        context.novaPrefsDataStore.edit { prefs ->
            prefs.remove(Keys.LEGACY_KNOWN_ACCOUNTS_JSON)
            prefs.remove(Keys.LEGACY_PENDING_REGISTRATION_JSON)
            prefs.remove(Keys.LEGACY_PENDING_PASSWORD_RESET_JSON)
        }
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

    suspend fun setNovaAutoVoice(enabled: Boolean) {
        context.novaPrefsDataStore.edit { prefs ->
            prefs[Keys.NOVA_AUTO_VOICE] = enabled
        }
    }

    suspend fun setVoiceAutoSend(enabled: Boolean) {
        context.novaPrefsDataStore.edit { prefs ->
            prefs[Keys.VOICE_AUTO_SEND] = enabled
        }
    }

    suspend fun setStudyPlanJson(json: String) {
        context.novaPrefsDataStore.edit { prefs ->
            prefs[Keys.STUDY_PLAN_JSON] = json
        }
    }

    suspend fun setStudyReminderEnabled(enabled: Boolean) {
        context.novaPrefsDataStore.edit { prefs ->
            prefs[Keys.STUDY_REMINDER_ENABLED] = enabled
        }
    }

    suspend fun markUserWelcomed(uid: String) {
        if (uid.isBlank()) return
        context.novaPrefsDataStore.edit { prefs ->
            val current = prefs[Keys.WELCOMED_UIDS] ?: emptySet()
            prefs[Keys.WELCOMED_UIDS] = current + uid
        }
    }
}
