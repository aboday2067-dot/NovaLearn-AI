package com.example.core

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.NovaWorld
import com.example.model.NovaPlatformRoles
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.novaSecureSessionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "novalearn_secure_session"
)

interface SessionCipher {
    fun encrypt(plainText: String): String
    fun decrypt(cipherText: String): String
}

/**
 * Hardware/OS-backed AES-256-GCM cipher via AndroidKeyStore on devices.
 * Uses an ephemeral JVM AES-256-GCM key ONLY under Robolectric JVM unit tests
 * where the AndroidKeyStore JCA provider is absent.
 */
class AndroidKeyStoreCipher(
    private val keyAlias: String = DEFAULT_KEY_ALIAS
) : SessionCipher {

    @Volatile
    private var jvmFallbackKey: SecretKey? = null

    override fun encrypt(plainText: String): String {
        val key = getOrCreateSecretKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(1 + iv.size + encrypted.size)
        combined[0] = iv.size.toByte()
        System.arraycopy(iv, 0, combined, 1, iv.size)
        System.arraycopy(encrypted, 0, combined, 1 + iv.size, encrypted.size)
        return PREFIX_V1 + Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    override fun decrypt(cipherText: String): String {
        if (!cipherText.startsWith(PREFIX_V1)) {
            throw IllegalArgumentException("Unsupported encrypted payload version")
        }
        val decoded = Base64.decode(cipherText.removePrefix(PREFIX_V1), Base64.NO_WRAP)
        val ivLen = decoded[0].toInt() and 0xFF
        require(ivLen in 12..16 && decoded.size > 1 + ivLen) { "Corrupt encrypted session blob" }
        val iv = decoded.copyOfRange(1, 1 + ivLen)
        val encrypted = decoded.copyOfRange(1 + ivLen, decoded.size)
        val key = getOrCreateSecretKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        return String(cipher.doFinal(encrypted), Charsets.UTF_8)
    }

    private fun getOrCreateSecretKey(): SecretKey {
        if (isRobolectricTestEnvironment()) {
            return getOrCreateJvmTestKey()
        }
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = (keyStore.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry)?.secretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun getOrCreateJvmTestKey(): SecretKey {
        jvmFallbackKey?.let { return it }
        synchronized(this) {
            jvmFallbackKey?.let { return it }
            val generator = KeyGenerator.getInstance("AES")
            generator.init(256)
            return generator.generateKey().also { jvmFallbackKey = it }
        }
    }

    private fun isRobolectricTestEnvironment(): Boolean {
        return Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val DEFAULT_KEY_ALIAS = "novalearn_session_aes_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
        private const val PREFIX_V1 = "v1:"
    }
}

data class BackendSessionUser(
    val id: String,
    val fullName: String,
    val email: String,
    val status: String,
    val emailVerified: Boolean,
    val createdAt: String,
    val roles: List<String> = emptyList()
) {
    val isAdmin: Boolean
        get() = NovaPlatformRoles.hasAdminRole(roles)
}

data class StoredCookie(
    val name: String,
    val value: String,
    val domain: String,
    val path: String,
    val expiresAt: Long,
    val secure: Boolean,
    val httpOnly: Boolean,
    val hostOnly: Boolean,
    val persistent: Boolean
)

data class StoredSessionData(
    val csrfToken: String,
    val expiresAt: String,
    val user: BackendSessionUser
)

data class RememberedAccountHint(
    val email: String,
    val maskedEmail: String,
    val displayName: String,
    val preferredStage: String = NovaWorld.SCHOOL.name
)

/**
 * Stores FastAPI session state (session cookies, CSRF token, expiry, and user identity)
 * encrypted at rest via AES-256-GCM / AndroidKeyStore.
 * Never stores raw passwords, salts, or password hashes.
 */
class SecureSessionManager(
    context: Context,
    private val cipher: SessionCipher = AndroidKeyStoreCipher()
) {
    private val dataStore = context.applicationContext.novaSecureSessionDataStore

    private object Keys {
        val SESSION_ENC = stringPreferencesKey("session_payload_enc")
        val COOKIES_ENC = stringPreferencesKey("session_cookies_enc")
        val REMEMBERED_HINTS_JSON = stringPreferencesKey("remembered_account_hints_json")
        val PENDING_SELECTED_STAGE = stringPreferencesKey("pending_selected_stage")
    }

    val sessionFlow: Flow<StoredSessionData?> = dataStore.data.map { prefs ->
        decodeSession(prefs[Keys.SESSION_ENC])
    }

    val rememberedAccountsFlow: Flow<List<RememberedAccountHint>> = dataStore.data.map { prefs ->
        parseHints(prefs[Keys.REMEMBERED_HINTS_JSON])
    }

    suspend fun readSession(): StoredSessionData? {
        val prefs = dataStore.data.first()
        return decodeSession(prefs[Keys.SESSION_ENC])
    }

    suspend fun saveSession(data: StoredSessionData) {
        val json = JSONObject().apply {
            put("csrfToken", data.csrfToken)
            put("expiresAt", data.expiresAt)
            put("user", JSONObject().apply {
                put("id", data.user.id)
                put("fullName", data.user.fullName)
                put("email", data.user.email)
                put("status", data.user.status)
                put("emailVerified", data.user.emailVerified)
                put("createdAt", data.user.createdAt)
                put("roles", JSONArray(data.user.roles))
            })
        }.toString()
        val encrypted = cipher.encrypt(json)
        dataStore.edit { prefs ->
            prefs[Keys.SESSION_ENC] = encrypted
        }
    }

    suspend fun clearSession() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.SESSION_ENC)
            prefs.remove(Keys.COOKIES_ENC)
        }
    }

    suspend fun readCookies(): List<StoredCookie> {
        val prefs = dataStore.data.first()
        val raw = prefs[Keys.COOKIES_ENC] ?: return emptyList()
        return runCatching {
            val decrypted = cipher.decrypt(raw)
            val arr = JSONArray(decrypted)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        StoredCookie(
                            name = obj.optString("name"),
                            value = obj.optString("value"),
                            domain = obj.optString("domain"),
                            path = obj.optString("path", "/"),
                            expiresAt = obj.optLong("expiresAt"),
                            secure = obj.optBoolean("secure"),
                            httpOnly = obj.optBoolean("httpOnly"),
                            hostOnly = obj.optBoolean("hostOnly"),
                            persistent = obj.optBoolean("persistent")
                        )
                    )
                }
            }
        }.getOrElse { emptyList() }
    }

    suspend fun saveCookies(cookies: List<StoredCookie>) {
        if (cookies.isEmpty()) {
            dataStore.edit { it.remove(Keys.COOKIES_ENC) }
            return
        }
        val arr = JSONArray()
        cookies.forEach { cookie ->
            arr.put(
                JSONObject().apply {
                    put("name", cookie.name)
                    put("value", cookie.value)
                    put("domain", cookie.domain)
                    put("path", cookie.path)
                    put("expiresAt", cookie.expiresAt)
                    put("secure", cookie.secure)
                    put("httpOnly", cookie.httpOnly)
                    put("hostOnly", cookie.hostOnly)
                    put("persistent", cookie.persistent)
                }
            )
        }
        val encrypted = cipher.encrypt(arr.toString())
        dataStore.edit { prefs ->
            prefs[Keys.COOKIES_ENC] = encrypted
        }
    }

    suspend fun getRememberedHints(): List<RememberedAccountHint> {
        val prefs = dataStore.data.first()
        return parseHints(prefs[Keys.REMEMBERED_HINTS_JSON])
    }

    suspend fun upsertRememberedHint(
        email: String,
        displayName: String,
        preferredStage: NovaWorld = NovaWorld.SCHOOL
    ) {
        val cleanEmail = AuthInputValidator.normalizeEmail(email)
        if (cleanEmail.isBlank()) return
        val cleanName = displayName.trim().ifBlank { cleanEmail.substringBefore("@") }
        dataStore.edit { prefs ->
            val current = parseHints(prefs[Keys.REMEMBERED_HINTS_JSON]).toMutableList()
            current.removeAll { it.email == cleanEmail }
            current.add(
                0,
                RememberedAccountHint(
                    email = cleanEmail,
                    maskedEmail = PasswordCryptoHelper.maskEmail(cleanEmail),
                    displayName = cleanName,
                    preferredStage = preferredStage.name
                )
            )
            val arr = JSONArray()
            current.take(5).forEach { h ->
                arr.put(
                    JSONObject().apply {
                        put("email", h.email)
                        put("maskedEmail", h.maskedEmail)
                        put("displayName", h.displayName)
                        put("preferredStage", h.preferredStage)
                    }
                )
            }
            prefs[Keys.REMEMBERED_HINTS_JSON] = arr.toString()
        }
    }

    suspend fun savePendingStage(stage: NovaWorld) {
        dataStore.edit { prefs ->
            prefs[Keys.PENDING_SELECTED_STAGE] = stage.name
        }
    }

    suspend fun peekPendingStage(): NovaWorld? {
        val raw = dataStore.data.first()[Keys.PENDING_SELECTED_STAGE] ?: return null
        return NovaWorld.entries.firstOrNull { it.name == raw }
    }

    suspend fun consumePendingStage(): NovaWorld? {
        val prefs = dataStore.data.first()
        val raw = prefs[Keys.PENDING_SELECTED_STAGE] ?: return null
        dataStore.edit { it.remove(Keys.PENDING_SELECTED_STAGE) }
        return NovaWorld.entries.firstOrNull { it.name == raw }
    }

    private fun decodeSession(encrypted: String?): StoredSessionData? {
        if (encrypted.isNullOrBlank()) return null
        return runCatching {
            val json = JSONObject(cipher.decrypt(encrypted))
            val userObj = json.getJSONObject("user")
            val rolesArr = userObj.optJSONArray("roles") ?: JSONArray()
            val roles = buildList {
                for (i in 0 until rolesArr.length()) {
                    val r = rolesArr.optString(i)
                    if (r.isNotBlank()) add(r)
                }
            }
            val user = BackendSessionUser(
                id = userObj.getString("id"),
                fullName = userObj.getString("fullName"),
                email = userObj.getString("email"),
                status = userObj.getString("status"),
                emailVerified = userObj.getBoolean("emailVerified"),
                createdAt = userObj.optString("createdAt", ""),
                roles = roles
            )
            StoredSessionData(
                csrfToken = json.getString("csrfToken"),
                expiresAt = json.getString("expiresAt"),
                user = user
            )
        }.getOrNull()
    }

    private fun parseHints(raw: String?): List<RememberedAccountHint> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val email = obj.optString("email", "").trim().lowercase()
                    if (email.isBlank()) continue
                    add(
                        RememberedAccountHint(
                            email = email,
                            maskedEmail = obj.optString("maskedEmail", PasswordCryptoHelper.maskEmail(email)),
                            displayName = obj.optString("displayName", "Nova Learner"),
                            preferredStage = obj.optString("preferredStage", NovaWorld.SCHOOL.name)
                        )
                    )
                }
            }
        }.getOrElse { emptyList() }
    }
}
