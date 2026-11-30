package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.NovaWorld
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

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

data class SavedAccountHint(
    val email: String,
    val maskedEmail: String,
    val displayName: String,
    val educationLevel: NovaWorld
)

data class PendingRegistrationData(
    val displayName: String,
    val email: String,
    val educationLevel: NovaWorld,
    val passwordSalt: String,
    val passwordHash: String
)

data class PendingPasswordResetData(
    val email: String,
    val passwordSalt: String,
    val passwordHash: String
)

sealed interface LocalPasswordCheckResult {
    data class Verified(val displayName: String, val educationLevel: NovaWorld) : LocalPasswordCheckResult
    data object WrongPassword : LocalPasswordCheckResult
    data object AccountNotFoundOnDevice : LocalPasswordCheckResult
}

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
        val KNOWN_ACCOUNTS_JSON = stringPreferencesKey("known_accounts_json")
        val PENDING_REGISTRATION_JSON = stringPreferencesKey("pending_registration_json")
        val PENDING_PASSWORD_RESET_JSON = stringPreferencesKey("pending_password_reset_json")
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

    suspend fun saveKnownAccountCredential(
        email: String,
        displayName: String,
        educationLevel: NovaWorld,
        passwordSalt: String,
        passwordHash: String
    ) {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank()) return
        context.novaPrefsDataStore.edit { prefs ->
            val root = runCatching {
                JSONObject(prefs[Keys.KNOWN_ACCOUNTS_JSON] ?: "{}")
            }.getOrDefault(JSONObject())
            val existing = root.optJSONObject(cleanEmail) ?: JSONObject()
            existing.put("displayName", displayName.trim().ifBlank { existing.optString("displayName", "Nova Learner") })
            existing.put("educationLevel", educationLevel.name)
            existing.put("passwordSalt", passwordSalt)
            existing.put("passwordHash", passwordHash)
            root.put(cleanEmail, existing)
            prefs[Keys.KNOWN_ACCOUNTS_JSON] = root.toString()
        }
    }

    suspend fun updateKnownAccountPassword(
        email: String,
        passwordSalt: String,
        passwordHash: String,
        displayNameFallback: String = "Nova Learner",
        worldFallback: NovaWorld = NovaWorld.SCHOOL
    ) {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank()) return
        context.novaPrefsDataStore.edit { prefs ->
            val root = runCatching {
                JSONObject(prefs[Keys.KNOWN_ACCOUNTS_JSON] ?: "{}")
            }.getOrDefault(JSONObject())
            val existing = root.optJSONObject(cleanEmail) ?: JSONObject()
            if (!existing.has("displayName")) existing.put("displayName", displayNameFallback)
            if (!existing.has("educationLevel")) existing.put("educationLevel", worldFallback.name)
            existing.put("passwordSalt", passwordSalt)
            existing.put("passwordHash", passwordHash)
            root.put(cleanEmail, existing)
            prefs[Keys.KNOWN_ACCOUNTS_JSON] = root.toString()
        }
    }

    suspend fun verifyKnownAccountPassword(email: String, rawPassword: String): LocalPasswordCheckResult {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank()) return LocalPasswordCheckResult.AccountNotFoundOnDevice
        val prefs = context.novaPrefsDataStore.data.first()
        val root = runCatching {
            JSONObject(prefs[Keys.KNOWN_ACCOUNTS_JSON] ?: "{}")
        }.getOrDefault(JSONObject())
        val entry = root.optJSONObject(cleanEmail)
            ?: return LocalPasswordCheckResult.AccountNotFoundOnDevice
        val salt = entry.optString("passwordSalt", "")
        val hash = entry.optString("passwordHash", "")
        if (salt.isBlank() || hash.isBlank()) {
            return LocalPasswordCheckResult.AccountNotFoundOnDevice
        }
        return if (PasswordCryptoHelper.verifyPassword(rawPassword, salt, hash)) {
            LocalPasswordCheckResult.Verified(
                displayName = entry.optString("displayName", "Nova Learner"),
                educationLevel = NovaWorld.fromRaw(entry.optString("educationLevel"))
            )
        } else {
            LocalPasswordCheckResult.WrongPassword
        }
    }

    suspend fun getKnownAccountHints(): List<SavedAccountHint> {
        val prefs = context.novaPrefsDataStore.data.first()
        val root = runCatching {
            JSONObject(prefs[Keys.KNOWN_ACCOUNTS_JSON] ?: "{}")
        }.getOrDefault(JSONObject())
        val out = mutableListOf<SavedAccountHint>()
        val keys = root.keys()
        while (keys.hasNext()) {
            val email = keys.next()
            val entry = root.optJSONObject(email) ?: continue
            out += SavedAccountHint(
                email = email,
                maskedEmail = PasswordCryptoHelper.maskEmail(email),
                displayName = entry.optString("displayName", "Nova Learner"),
                educationLevel = NovaWorld.fromRaw(entry.optString("educationLevel"))
            )
        }
        return out
    }

    suspend fun setPendingRegistration(data: PendingRegistrationData) {
        val json = JSONObject().apply {
            put("displayName", data.displayName.trim())
            put("email", data.email.trim().lowercase())
            put("educationLevel", data.educationLevel.name)
            put("passwordSalt", data.passwordSalt)
            put("passwordHash", data.passwordHash)
        }.toString()
        context.novaPrefsDataStore.edit { prefs ->
            prefs[Keys.PENDING_REGISTRATION_JSON] = json
        }
    }

    suspend fun consumePendingRegistration(): PendingRegistrationData? {
        val prefs = context.novaPrefsDataStore.data.first()
        val raw = prefs[Keys.PENDING_REGISTRATION_JSON] ?: return null
        context.novaPrefsDataStore.edit { it.remove(Keys.PENDING_REGISTRATION_JSON) }
        return runCatching {
            val json = JSONObject(raw)
            PendingRegistrationData(
                displayName = json.optString("displayName", "Nova Learner"),
                email = json.optString("email", ""),
                educationLevel = NovaWorld.fromRaw(json.optString("educationLevel")),
                passwordSalt = json.optString("passwordSalt", ""),
                passwordHash = json.optString("passwordHash", "")
            )
        }.getOrNull()
    }

    suspend fun setPendingPasswordReset(data: PendingPasswordResetData) {
        val json = JSONObject().apply {
            put("email", data.email.trim().lowercase())
            put("passwordSalt", data.passwordSalt)
            put("passwordHash", data.passwordHash)
        }.toString()
        context.novaPrefsDataStore.edit { prefs ->
            prefs[Keys.PENDING_PASSWORD_RESET_JSON] = json
        }
    }

    suspend fun consumePendingPasswordReset(): PendingPasswordResetData? {
        val prefs = context.novaPrefsDataStore.data.first()
        val raw = prefs[Keys.PENDING_PASSWORD_RESET_JSON] ?: return null
        context.novaPrefsDataStore.edit { it.remove(Keys.PENDING_PASSWORD_RESET_JSON) }
        return runCatching {
            val json = JSONObject(raw)
            PendingPasswordResetData(
                email = json.optString("email", ""),
                passwordSalt = json.optString("passwordSalt", ""),
                passwordHash = json.optString("passwordHash", "")
            )
        }.getOrNull()
    }
}
