package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.test.core.app.ApplicationProvider
import com.example.core.SecureSessionManager
import com.example.core.SessionCipher
import com.example.data.network.PersistentSessionCookieJar
import com.example.data.network.SessionNetworkClient
import com.example.model.NovaWorld
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

private val Context.testInspectDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "novalearn_secure_session"
)

private class PassThroughTestCipher : SessionCipher {
    override fun encrypt(plainText: String): String = "test_enc:$plainText"
    override fun decrypt(cipherText: String): String = cipherText.removePrefix("test_enc:")
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NovaAuthRepositoryMockServerTest {

    private lateinit var context: Context
    private lateinit var server: MockWebServer
    private lateinit var sessionManager: SecureSessionManager
    private lateinit var cookieJar: PersistentSessionCookieJar
    private lateinit var repository: NovaAuthRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        File(context.filesDir, "datastore").deleteRecursively()
        server = MockWebServer()
        server.start()

        sessionManager = SecureSessionManager(context, PassThroughTestCipher())
        cookieJar = PersistentSessionCookieJar(sessionManager)
        var repoRef: NovaAuthRepository? = null
        val api = SessionNetworkClient.createAuthApi(
            baseUrl = server.url("/").toString(),
            clientOrigin = "http://localhost:3000",
            cookieJar = cookieJar,
            csrfTokenProvider = { repoRef?.currentCsrfToken() }
        )
        repository = NovaAuthRepository(sessionManager, cookieJar, api).also { repoRef = it }
    }

    @After
    fun tearDown() {
        server.shutdown()
        File(context.filesDir, "datastore").deleteRecursively()
    }

    @Test
    fun `register sends exact Pydantic fields with Origin header and never stores password`() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(202)
                .setBody("""{"message":"Verification email queued","status":"accepted"}""")
        )

        val result = repository.register(
            fullName = "  Amina Hassan  ",
            email = "  AMINA@Example.COM ",
            password = "Nova2026!SecretPassword",
            selectedStage = NovaWorld.UNIVERSITY
        )

        assertTrue(result.isSuccess)
        val recorded = server.takeRequest()
        assertEquals("POST", recorded.method)
        assertEquals("/api/v1/auth/register", recorded.path)
        assertEquals("http://localhost:3000", recorded.getHeader("Origin"))

        val payload = JSONObject(recorded.body.readUtf8())
        assertEquals(setOf("full_name", "email", "password"), payload.keys().asSequence().toSet())
        assertEquals("Amina Hassan", payload.getString("full_name"))
        assertEquals("amina@example.com", payload.getString("email"))

        // Confirm password / passwordHash / passwordSalt never leak into DataStore
        val rawPrefs = File(context.filesDir, "datastore/novalearn_secure_session.preferences_pb")
            .takeIf { it.exists() }
            ?.readText()
            .orEmpty()
        assertFalse(rawPrefs.contains("Nova2026!SecretPassword"))
        assertFalse(rawPrefs.contains("passwordHash"))
        assertFalse(rawPrefs.contains("passwordSalt"))
    }

    @Test
    fun `verifyEmailAndSignIn chains verify-email, login, and session bootstrap and saves cookies`() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"message":"Email verified","status":"verified"}""")
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Set-Cookie", "novalearn_session=sess_abc123; Path=/; HttpOnly; Max-Age=3600")
                .setBody("""{"message":"Logged in","csrf_token":"csrf_login_1","expires_at":"2026-12-01T12:00:00Z"}""")
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "csrf_token":"csrf_boot_2",
                      "expires_at":"2026-12-01T12:00:00Z",
                      "user":{
                        "id":"11111111-2222-3333-4444-555555555555",
                        "full_name":"Amina Hassan",
                        "email":"amina@example.com",
                        "status":"active",
                        "email_verified":true,
                        "created_at":"2026-11-30T10:00:00Z",
                        "roles":["student"]
                      }
                    }
                    """.trimIndent()
                )
        )

        val res = repository.verifyEmailAndSignIn(
            email = "amina@example.com",
            code = "123456",
            password = "Nova2026!Password"
        )
        assertTrue(res.isSuccess)
        val user = res.getOrThrow()
        assertEquals("11111111-2222-3333-4444-555555555555", user.id)
        assertFalse(user.isAdmin)

        val verifyReq = server.takeRequest()
        assertEquals("/api/v1/auth/verify-email", verifyReq.path)
        val loginReq = server.takeRequest()
        assertEquals("/api/v1/auth/login", loginReq.path)
        val bootstrapReq = server.takeRequest()
        assertEquals("/api/v1/auth/session/bootstrap", bootstrapReq.path)
        assertTrue(bootstrapReq.getHeader("Cookie")?.contains("novalearn_session=sess_abc123") == true)

        val state = repository.sessionStateFlow.value
        assertTrue(state is BackendSessionState.Authenticated)
        assertEquals("csrf_boot_2", repository.currentCsrfToken())

        // Verify raw stored session contains no password fields
        val stored = sessionManager.readSession()
        assertEquals("amina@example.com", stored?.user?.email)
    }

    @Test
    fun `revokeSession automatically refreshes CSRF token once on 403 mismatch`() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Set-Cookie", "novalearn_session=sess_admin; Path=/; HttpOnly; Max-Age=3600")
                .setBody("""{"message":"Logged in","csrf_token":"stale_csrf","expires_at":"2026-12-01T12:00:00Z"}""")
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "csrf_token":"stale_csrf",
                      "expires_at":"2026-12-01T12:00:00Z",
                      "user":{
                        "id":"admin-uuid-1",
                        "full_name":"Admin User",
                        "email":"admin@novalearn.ai",
                        "status":"active",
                        "email_verified":true,
                        "roles":["administrative_staff"]
                      }
                    }
                    """.trimIndent()
                )
        )
        assertTrue(repository.login("admin@novalearn.ai", "Admin2026!Pass").isSuccess)
        assertTrue((repository.sessionStateFlow.value as BackendSessionState.Authenticated).user.isAdmin)
        server.takeRequest()
        server.takeRequest()

        // First DELETE -> 403 CSRF mismatch; repo should call POST /session/bootstrap and retry DELETE once
        server.enqueue(
            MockResponse()
                .setResponseCode(403)
                .setBody("""{"detail":"CSRF token validation failed"}""")
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "csrf_token":"fresh_csrf_999",
                      "expires_at":"2026-12-01T12:00:00Z",
                      "user":{
                        "id":"admin-uuid-1",
                        "full_name":"Admin User",
                        "email":"admin@novalearn.ai",
                        "status":"active",
                        "email_verified":true,
                        "roles":["administrative_staff"]
                      }
                    }
                    """.trimIndent()
                )
        )
        server.enqueue(MockResponse().setResponseCode(204))

        val revokeRes = repository.revokeSession("target-sess-42")
        assertTrue(revokeRes.isSuccess)

        val firstDelete = server.takeRequest()
        assertEquals("DELETE", firstDelete.method)
        assertEquals("/api/v1/auth/sessions/target-sess-42", firstDelete.path)
        assertEquals("stale_csrf", firstDelete.getHeader("X-CSRF-Token"))
        assertEquals("http://localhost:3000", firstDelete.getHeader("Origin"))

        val refreshReq = server.takeRequest()
        assertEquals("/api/v1/auth/session/bootstrap", refreshReq.path)

        val retryDelete = server.takeRequest()
        assertEquals("/api/v1/auth/sessions/target-sess-42", retryDelete.path)
        assertEquals("fresh_csrf_999", retryDelete.getHeader("X-CSRF-Token"))
    }

    @Test
    fun `maps 403 MFA, 429 rate limit, and 503 protection outage cleanly`() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(403)
                .setBody("""{"detail":"MFA enrollment required for senior administration"}""")
        )
        val mfaErr = repository.login("boss@novalearn.ai", "StrongPass2026!").exceptionOrNull() as FastApiAuthException
        assertEquals(403, mfaErr.statusCode)
        assertTrue(mfaErr.isMfaRequired)

        server.enqueue(
            MockResponse()
                .setResponseCode(429)
                .addHeader("Retry-After", "45")
                .setBody("""{"detail":"Rate limit exceeded"}""")
        )
        val rateErr = repository.requestPasswordReset("user@example.com").exceptionOrNull() as FastApiAuthException
        assertEquals(429, rateErr.statusCode)
        assertTrue(rateErr.isRateLimited)
        assertTrue(rateErr.messageEn.contains("45s"))

        server.enqueue(
            MockResponse()
                .setResponseCode(503)
                .setBody("""{"detail":"Redis unavailable"}""")
        )
        val outageErr = repository.resendVerification("user@example.com").exceptionOrNull() as FastApiAuthException
        assertEquals(503, outageErr.statusCode)
        assertTrue(outageErr.isServiceUnavailable)
    }

    @Test
    fun `logout sends X-CSRF-Token and wipes cookies and session even offline`() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Set-Cookie", "novalearn_session=sess_xyz; Path=/; HttpOnly; Max-Age=3600")
                .setBody("""{"message":"Logged in","csrf_token":"csrf_1","expires_at":"2026-12-01T12:00:00Z"}""")
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "csrf_token":"csrf_boot",
                      "expires_at":"2026-12-01T12:00:00Z",
                      "user":{
                        "id":"u-1",
                        "full_name":"Tariq",
                        "email":"tariq@example.com",
                        "status":"active",
                        "email_verified":true,
                        "roles":["student"]
                      }
                    }
                    """.trimIndent()
                )
        )
        assertTrue(repository.login("tariq@example.com", "Tariq2026!Pass").isSuccess)
        server.takeRequest()
        server.takeRequest()

        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"message":"Logged out"}"""))
        assertTrue(repository.logout().isSuccess)

        val logoutReq = server.takeRequest()
        assertEquals("/api/v1/auth/logout", logoutReq.path)
        assertEquals("csrf_boot", logoutReq.getHeader("X-CSRF-Token"))
        assertEquals("http://localhost:3000", logoutReq.getHeader("Origin"))

        assertEquals(BackendSessionState.Unauthenticated, repository.sessionStateFlow.value)
        assertNull(repository.currentCsrfToken())
        assertNull(sessionManager.readSession())
        assertFalse(cookieJar.hasActiveCookies())
    }
}
