package com.example.data.network

import android.os.Build
import com.example.BuildConfig
import com.example.core.SecureSessionManager
import com.example.core.StoredCookie
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.runBlocking
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Thread-safe persistent CookieJar backed by SecureSessionManager (AndroidKeyStore AES-GCM).
 * Preserves HttpOnly session cookies (__Host-novalearn_session / novalearn_session) cleanly across restarts.
 */
class PersistentSessionCookieJar(
    private val sessionManager: SecureSessionManager
) : CookieJar {

    private val lock = Any()
    private var loadedFromStore = false
    private val cookies = mutableListOf<Cookie>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (cookies.isEmpty()) return
        synchronized(lock) {
            ensureLoadedLocked()
            val now = System.currentTimeMillis()
            for (incoming in cookies) {
                this.cookies.removeAll { existing ->
                    existing.name == incoming.name &&
                        existing.domain == incoming.domain &&
                        existing.path == incoming.path
                }
                if (incoming.value.isNotEmpty() && incoming.expiresAt > now) {
                    this.cookies.add(incoming)
                }
            }
            pruneExpiredLocked(now)
            persistLocked()
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        synchronized(lock) {
            ensureLoadedLocked()
            val now = System.currentTimeMillis()
            val removed = pruneExpiredLocked(now)
            if (removed) persistLocked()
            return cookies.filter { it.matches(url) }
        }
    }

    fun hasActiveCookies(url: HttpUrl? = null): Boolean {
        synchronized(lock) {
            ensureLoadedLocked()
            val now = System.currentTimeMillis()
            val removed = pruneExpiredLocked(now)
            if (removed) persistLocked()
            return if (url == null) cookies.isNotEmpty() else cookies.any { it.matches(url) }
        }
    }

    fun clearMemoryOnly() {
        synchronized(lock) {
            cookies.clear()
            loadedFromStore = true
        }
    }

    fun clearAll() {
        synchronized(lock) {
            cookies.clear()
            loadedFromStore = true
            runBlocking { sessionManager.saveCookies(emptyList()) }
        }
    }

    private fun ensureLoadedLocked() {
        if (loadedFromStore) return
        val restored = runBlocking { sessionManager.readCookies() }
        val now = System.currentTimeMillis()
        restored.forEach { stored ->
            if (stored.expiresAt > now && stored.name.isNotBlank() && stored.domain.isNotBlank()) {
                val builder = Cookie.Builder()
                    .name(stored.name)
                    .value(stored.value)
                    .path(stored.path.ifBlank { "/" })
                    .expiresAt(stored.expiresAt)
                if (stored.hostOnly) builder.hostOnlyDomain(stored.domain) else builder.domain(stored.domain)
                if (stored.secure) builder.secure()
                if (stored.httpOnly) builder.httpOnly()
                cookies.add(builder.build())
            }
        }
        loadedFromStore = true
    }

    private fun pruneExpiredLocked(nowEpochMs: Long): Boolean {
        return cookies.removeAll { it.expiresAt <= nowEpochMs }
    }

    private fun persistLocked() {
        val snapshot = cookies.map { c ->
            StoredCookie(
                name = c.name,
                value = c.value,
                domain = c.domain,
                path = c.path,
                expiresAt = c.expiresAt,
                secure = c.secure,
                httpOnly = c.httpOnly,
                hostOnly = c.hostOnly,
                persistent = c.persistent
            )
        }
        runBlocking { sessionManager.saveCookies(snapshot) }
    }
}

/**
 * Attaches descriptive Android User-Agent, Origin (for unsafe HTTP methods),
 * and X-CSRF-Token (for logout and session revocation endpoints).
 */
class SessionSecurityInterceptor(
    private val clientOrigin: String,
    private val csrfTokenProvider: () -> String?
) : Interceptor {

    private val userAgent: String = buildString {
        append("NovaLearnAndroid/")
        append(BuildConfig.VERSION_NAME.ifBlank { "1.0" })
        append(" (Android ")
        append(Build.VERSION.RELEASE?.takeIf { it.isNotBlank() } ?: "14")
        append("; ")
        append(Build.MODEL?.takeIf { it.isNotBlank() } ?: "Mobile")
        append(")")
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val builder = original.newBuilder()
            .header("User-Agent", userAgent)
            .header("Accept", "application/json")

        val method = original.method.uppercase()
        val isUnsafe = method in UNSAFE_METHODS
        if (isUnsafe && clientOrigin.isNotBlank()) {
            builder.header("Origin", clientOrigin)
        }

        val path = original.url.encodedPath
        val requiresCsrfHeader = isUnsafe && (
            path.endsWith("/api/v1/auth/logout") ||
                path.contains("/api/v1/auth/sessions")
            )
        if (requiresCsrfHeader) {
            val csrf = csrfTokenProvider()?.trim()
            if (!csrf.isNullOrEmpty()) {
                builder.header("X-CSRF-Token", csrf)
            }
        }

        return chain.proceed(builder.build())
    }

    companion object {
        private val UNSAFE_METHODS = setOf("POST", "PUT", "PATCH", "DELETE")
    }
}

object SessionNetworkClient {
    fun normalizeBaseUrl(rawUrl: String): String {
        val clean = rawUrl.trim().ifBlank { "http://10.0.2.2:8000" }
        return if (clean.endsWith("/")) clean else "$clean/"
    }

    fun normalizeOrigin(rawOrigin: String): String {
        return rawOrigin.trim().trimEnd('/').ifBlank { "http://localhost:3000" }
    }

    fun createAuthApi(
        baseUrl: String,
        clientOrigin: String,
        cookieJar: PersistentSessionCookieJar,
        csrfTokenProvider: () -> String?
    ): NovaAuthApi {
        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        val clientBuilder = OkHttpClient.Builder()
            .cookieJar(cookieJar)
            .addInterceptor(SessionSecurityInterceptor(normalizeOrigin(clientOrigin), csrfTokenProvider))
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)

        if (BuildConfig.DEBUG) {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
                redactHeader("Cookie")
                redactHeader("Set-Cookie")
                redactHeader("X-CSRF-Token")
                redactHeader("Authorization")
            }
            clientBuilder.addInterceptor(logging)
        }

        return Retrofit.Builder()
            .baseUrl(normalizeBaseUrl(baseUrl))
            .client(clientBuilder.build())
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(NovaAuthApi::class.java)
    }
}
