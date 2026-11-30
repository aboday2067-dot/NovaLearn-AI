# NovaLearn AI — Phase P0: Final Verified API Contracts, Security & Compatibility Review

**Status:** Finalized from `NOVALEARN_P0_AUTH_BUNDLE_33826ddc.txt` (`backend/app/*` & `backend/tests/*`)  
**Scope:** Android (`com.aistudio.novalearn.kqzmwx`) ↔ Official FastAPI Backend (`api_v1_prefix = "/api/v1"`) + Hybrid Firebase Bridge Assessment  
**Strict Guardrails:** Zero invented API endpoints, zero unverified JWT assumptions, zero Neon DB DDL/migrations, and zero removal of existing app features without review.

---

## 1. Confirmed Architectural Decisions (Owner Directives)

1. **FastAPI is the Single Source of Truth (SSOT)** for identity (`user.id` UUID), authentication, Argon2id password hashing, email verification state, sessions, and RBAC (`roles`, `permissions`, `user_roles`).
2. **Session Transport Verified — NO JWT Access/Refresh Tokens:** FastAPI uses **stateful PostgreSQL sessions (`user_sessions`)** transported via an **HttpOnly cookie** plus a per-session **`X-CSRF-Token`** and allowlisted **`Origin`**. Android must NOT implement a JWT `TokenAuthenticator` or `/refresh` endpoint.
3. **Firebase Custom Token / Custom Claims (Needs Explicit Decision — Proven Dependency):** FastAPI currently has **no** Firebase Admin bridge or `customToken` issuance, while Android's learning (`NovaFirestoreRepository`), community (`NovaCommunityRepository`), and `firestore.rules` (`request.auth != null`) still rely on Firebase Auth (`Firebase.auth.currentUser`). See **Section 6.2** for the exact proof and two non-breaking P0 paths.
4. **Google Sign-In (`AuthManager.kt`):** Retain existing code permanently in the project, but gate/disable it as a production identity path until FastAPI exposes a verified Google ID Token exchange endpoint.
5. **Retire External Render OTP Server:** Stop relying on `BrevoOtpAuthService.kt` (`novalearn-otp-server.onrender.com`) as an independent auth source; unify OTP registration, email verification, and password reset into FastAPI `/api/v1/auth/*`.
6. **Remove Client Password & Hash Storage:** Remove `PasswordCryptoHelper` SHA-256 hashing/verification for auth, `passwordHash` and `passwordSalt` from `PreferencesManager` (`known_accounts_json`, `pending_registration_json`, `pending_password_reset_json`), `UserProfile`, `NovaFirestoreRepository`, `NovaViewModel`, `firebase-blueprint.json`, and `firestore.rules` without breaking app flows.
7. **Trusted Firestore Security Rules:** Remove hardcoded `aboday2067@gmail.com` admin check and client-writable `passwordHash`, `passwordSalt`, `xpPoints`, `streakDays`.
8. **Zero Neon DDL/Migrations:** Do not run Alembic, DDL, or database mutations without separate explicit authorization.

---

## 2. Verified Backend Session, Cookie, CSRF, Origin & Validation Mechanics

### 2.1 Transport & Cookies (`authentication.py`, `sessions.py`, `session_tokens.py`)
- **Cookie Name:**
  - `environment in {"development", "test"}` → `novalearn_session`
  - Any other environment (staging/production) → `__Host-novalearn_session`
- **Cookie Flags:** `HttpOnly=true`, `SameSite=Lax`, `Path=/`, `Secure=(environment not in {"development", "test"})`, `Max-Age = expires_at - created_at`.
- **Token Structure:** Server generates 32-byte URL-safe random `raw_token` and stores `SHA-256(raw_token)` in `user_sessions.token_hash`.
- **CSRF Token:** Server generates 32-byte URL-safe random `csrf_token`, returns it in JSON on `/login` and `/session/bootstrap`, and stores `SHA-256(csrf_token)` in `user_sessions.csrf_token_hash`.

### 2.2 CSRF & Origin Enforcement (`core/csrf.py`, `api/dependencies/authentication.py`, `sessions.py`)
- **Safe Methods (`GET`, `HEAD`, `OPTIONS`):** Require valid session cookie only (`X-CSRF-Token` and `Origin` are NOT required).
- **Unsafe Methods (`POST`, `PUT`, `PATCH`, `DELETE`) on authenticated dependencies (`_current(...)` and `/logout`):**
  1. Require valid session cookie.
  2. Require `Origin` header (`http`/`https`, no userinfo/path/query/fragment, normalized host + non-default port) matching `NOVALEARN_ALLOWED_ORIGINS`.
     - Default when `NOVALEARN_ALLOWED_ORIGINS` is unset: `{"http://localhost:3000", "http://127.0.0.1:3000"}` in `development`/`test`, and **`set()` (empty — rejects ALL origins with `403`)** in all other environments!
  3. Require `X-CSRF-Token` header verifying against `session.csrf_token_hash` (constant-time `hmac.compare_digest`).
- **Special Case — `POST /api/v1/auth/session/bootstrap`:**
  - Does **not** require `X-CSRF-Token` (because it restores/rotates CSRF), **but strictly requires BOTH** the session cookie AND a valid `Origin` header in `NOVALEARN_ALLOWED_ORIGINS` (`403 Request origin is not allowed.`).
- **Pre-Auth Public Endpoints (`/register`, `/resend-verification`, `/verify-email`, `/password-reset/request`, `/password-reset/confirm`, `/login`):**
  - Do NOT call `_current(...)` and do NOT check `Origin` or `X-CSRF-Token` inside FastAPI handlers.

### 2.3 Canonical Validation Rules (`core/identity.py`, `core/security.py`, `schemas/auth.py`)
- **Email (`normalize_email`):**
  - Strips outer whitespace, rejects empty string, `MAX_EMAIL_LENGTH = 254`, rejects **any** internal whitespace (` `, `\t`, `\n`), lowercases, and validates RFC syntax (`email_validator`).
- **Full Name (`RegistrationRequest.full_name`):**
  - Strips outer whitespace, `min_length = 1`, `max_length = 150`.
- **Password Policy (`validate_password` — Argon2id hashed on server):**
  - `8 <= length <= 128` (spaces at start/end are preserved, NOT trimmed).
  - Must contain **at least 1 letter** (`char.isalpha()`, English or Arabic accepted).
  - Must contain **at least 1 decimal digit** (`char.isdecimal()`, ASCII `0-9` or Arabic-Indic `٠-٩` accepted).
  - Must contain **at least 1 special symbol/punctuation** (`unicodedata.category(char)[0] in {"P", "S"}` — spaces `" "` and control chars `"\x00"` are rejected!).
- **Strict Input Schema (`ConfigDict(extra="forbid")`):**
  - Sending unknown keys (e.g., `role`, `status`, `permissions`, `password_hash`, `education_level`) returns `422 Unprocessable Entity`.

### 2.4 Session Policies (`core/session_policy.py` & `services/session_service.py`)
| Platform Role (`roles.name`, `scope_type = 'platform'`, `scope_id = NULL`) | Idle Timeout | Absolute Lifetime | Current `/login` Behavior |
|---|---|---|---|
| `learner` | 7 days | 30 days | Allowed when `status == "active"` and `email_verified_at != None` |
| `administrative_staff` | 30 minutes | 12 hours | Allowed when `status == "active"` and `email_verified_at != None` |
| `senior_administration` | 15 minutes | 8 hours | **Blocked (`403 Additional verification required.`)** until MFA is implemented |

- Multi-role accounts receive the **strictest** timeout policy (`min(idle_timeout, absolute_lifetime)`).
- Every protected request or idle check compares `last_activity_at + idle_timeout <= now` and revokes idle sessions with audit event `session_idle_timeout`.

### 2.5 Standard Error Envelopes
- **Business / Auth / CSRF / Rate Limit (`HTTPException`):** `{ "detail": "<string>" }` (`400`, `401`, `403`, `404`, `429`, `503`).
- **Pydantic Validation Error (`422`):** `{ "detail": [ { "type": "...", "loc": ["body", "<field>"], "msg": "...", "input": ... } ] }`.

---

## 3. Verified FastAPI Auth & Session Endpoints (All 13 Confirmed Routes)

Base Prefix: `/api/v1/auth` (from `settings.api_v1_prefix` + `router.prefix = "/auth"`).

### 3.1 Public Registration, Verification & Password Recovery (`endpoints/auth.py`)

| # | Method & Path | Request JSON (`extra="forbid"`) | Success Status & JSON | Error Responses | Critical Notes for Android |
|---|---|---|---|---|---|
| 1 | `POST /api/v1/auth/register` | `{ "full_name": str(1..150), "email": str(3..254), "password": str(8..128 policy) }` | **`202 Accepted`**<br>`{ "message": "If this email can be used for registration, you will receive further instructions.", "status": "accepted" }` | `422` Validation<br>`429` Rate limit<br>`503` Role/service unavailable | **Anti-enumeration:** returns identical `202` for new and duplicate emails. Automatically assigns `"learner"` role and issues `"email_verification"` OTP. **Cannot** accept `education_level`/`selectedStage`. |
| 2 | `POST /api/v1/auth/resend-verification` | `{ "email": str(3..254) }` | **`202 Accepted`**<br>`{ "message": "If this email is eligible for verification, you will receive further instructions.", "status": "accepted" }` | `422` Validation<br>`429` Rate limit | Anti-enumeration generic `202`. Issues `"email_verification"` OTP only if `status == "pending_verification"` and unverified. |
| 3 | `POST /api/v1/auth/verify-email` | `{ "email": str(3..254), "code": "^[0-9]{6}$" }` | **`200 OK`**<br>`{ "message": "Email verified successfully.", "status": "verified" }` | `400` `"Email verification failed."`<br>`422` Validation<br>`429` Rate limit<br>`503` Unavailable | Field name is **`code`** (NOT `otp`). **Does NOT set session cookie or log user in** — Android must call `/login` right after verification. |
| 4 | `POST /api/v1/auth/password-reset/request` | `{ "email": str(3..254) }` | **`202 Accepted`**<br>`{ "message": "If this email is eligible for password reset, you will receive further instructions.", "status": "accepted" }` | `422` Validation<br>`429` Rate limit | Anti-enumeration generic `202`. Issues `"password_reset"` OTP only if user is `active` and email verified. |
| 5 | `POST /api/v1/auth/password-reset/confirm` | `{ "email": str(3..254), "code": "^[0-9]{6}$", "new_password": str(8..128 policy) }` | **`200 OK`**<br>`{ "message": "Password reset successfully.", "status": "completed" }` | `400` `"Password reset failed."`<br>`422` Validation<br>`429` Rate limit<br>`503` Unavailable | Requires `new_password` + `code` (`^[0-9]{6}$`). **Does NOT auto-login** — user must call `/login` afterward. |

### 3.2 Sessions, CSRF Bootstrap & Security Activity (`endpoints/sessions.py`)

| # | Method & Path | Auth / Headers Required | Request / Query / Path | Success Status & JSON | Error Responses |
|---|---|---|---|---|---|
| 6 | `POST /api/v1/auth/login` | None (`Set-Cookie` returned) | Body (`extra="forbid"`):<br>`{ "email": str(3..254), "password": str(1..128) }` | **`200 OK`** + `Set-Cookie` (`novalearn_session` / `__Host-novalearn_session`)<br>`{ "message": "Login successful.", "csrf_token": str, "expires_at": ISO8601 }` | `401` `"Invalid credentials or unavailable account."`<br>`403` `"Additional verification required."` (`senior_administration`)<br>`422`, `429`<br>**`503` in `production`/`prod`!** |
| 7 | `POST /api/v1/auth/session/bootstrap` | Cookie + **`Origin`** header | Empty body | **`200 OK`** (rotates CSRF token):<br>`{ "csrf_token": str, "expires_at": ISO8601, "user": { "id": UUID str, "full_name": str, "email": str, "status": str, "email_verified": bool, "created_at": ISO8601 } }` | `401` `"Authentication required."`<br>`403` `"Request origin is not allowed."` or `"Additional verification required."` |
| 8 | `POST /api/v1/auth/logout` | Cookie (if present) + **`Origin`** + **`X-CSRF-Token`** | Empty body | **`200 OK`** + `Delete-Cookie`<br>`{ "message": "Logged out." }` | `403` if cookie valid & CSRF/Origin invalid |
| 9 | `GET /api/v1/auth/sessions` | Cookie | None | **`200 OK`**<br>`{ "sessions": [ { "id": UUID, "device_category": str, "operating_system": str, "browser": str, "created_at": ISO8601, "last_activity_at": ISO8601, "expires_at": ISO8601, "is_current": bool, "status": "active" \| "revoked_or_expired" } ] }` | `401` |
| 10 | `DELETE /api/v1/auth/sessions/{session_id}` | Cookie + **`Origin`** + **`X-CSRF-Token`** | Path: `session_id: UUID` | **`200 OK`** `{ "message": "Session revoked." }` | `401`, `403`, `404` `"Session not found."` |
| 11 | `POST /api/v1/auth/sessions/revoke-others` | Cookie + **`Origin`** + **`X-CSRF-Token`** | Empty body | **`200 OK`** `{ "revoked": int }` | `401`, `403` |
| 12 | `POST /api/v1/auth/sessions/revoke-all` | Cookie + **`Origin`** + **`X-CSRF-Token`** | Empty body | **`204 No Content`** + `Delete-Cookie` | `401`, `403` |
| 13 | `GET /api/v1/auth/security/activity` | Cookie | None | **`200 OK`** `{ "events": [ { "event_type": str, "action": str, "outcome": str, "created_at": ISO8601 } ] }` | `401` |

> **Verification Note on Unbundled Files:** `otp_service.py`, `rate_limit.py`, `registration.py`, `api/v1/router.py`, and any `profiles` endpoint file did not match the filename filter used to generate `NOVALEARN_P0_AUTH_BUNDLE_33826ddc.txt`, so exact OTP TTL / max-attempt numbers and exact rate-limit windows are not visible from this bundle (handled server-side via generic `400` / `429` / `503` responses). Lookups in `app/models/user_profile.py` and `alembic/versions/c8e41a9f2d70` confirm the `user_profiles` table exists for P1 (`display_name`, `avatar_url`, `bio`, `date_of_birth`, `country`, `city`, `education_level`, `institution`, `department_id`, `learning_interests`, `learning_goals`, `favorite_subjects`, `learning_preferences`, `privacy_settings`).

---

## 4. Confirmed Backend Gaps (What Does NOT Exist Yet in FastAPI)

| Missing Capability | Android Screen / Feature Affected | Current Backend Reality | Required Decision / Handling |
|---|---|---|---|
| **Role & Permissions in Auth Response** | `MainActivity` Admin entry, RBAC, `AdminDashboardScreen` | `roles` & `permissions` exist in PostgreSQL, and `_active_role_names()` runs on server, **but neither `/login` nor `/session/bootstrap` returns `role`, `roles`, or `permissions`**. | Backend needs to expose user roles/permissions (e.g., on `/session/bootstrap` or `/api/v1/auth/me`) before client can replace hardcoded admin email with real server-driven RBAC UI visibility. |
| **Google ID Token Exchange (`POST /api/v1/auth/google`)** | `AuthScreen` Google Sign-In button (`AuthManager.kt`) | **Does not exist** in `auth.py` or `sessions.py`. | Retain `AuthManager.kt` code; clearly gate/disable Google Sign-In for production FastAPI sessions until Backend adds ID-token verification & PostgreSQL account linking. |
| **Authenticated Change Password** | `ProfileScreen` → `NovaViewModel.changePassword()` | **Does not exist** (`password-reset/request` + `confirm` via email OTP is the only password update path). | Once Firestore `passwordHash`/`passwordSalt` are removed, route in-app password change through the OTP password-reset flow (`password-reset/request` → `confirm`) or surface a clear Backend-pending action until a dedicated authenticated endpoint exists. |
| **Forgot Email Lookup** | `RecoverySubMode.FORGOT_EMAIL` in `AuthScreen.kt` | **Does not exist** (`auth.py` only has `password-reset/request` requiring `email`). | Revisit/hide or honestly align `FORGOT_EMAIL` tab since user already must enter an email to trigger OTP. |
| **Production Login Gate (`503`) & Senior Admin MFA (`403`)** | Production release builds & `senior_administration` logins | `sessions.py` lines 537–541 intentionally raise **`503` whenever `ENVIRONMENT` is `"production"` or `"prod"`** until Redis shared rate limiting is deployed. `senior_administration` raises **`403`** until MFA exists. | Backend must finish Redis shared rate limiting before switching `ENVIRONMENT=production`. |
| **Firebase Custom Token Endpoint** | Hybrid Firestore reads/writes (`NovaFirestoreRepository`, `NovaCommunityRepository`) | **Does not exist** in FastAPI. | See **Section 6.2**. |

---

## 5. Android ↔ FastAPI Compatibility Matrix (Direct Mismatches to Fix in P0)

1. **Password Validation Mismatch (`AuthenticationViewModel.kt` vs `core/security.py`):**
   - *Current Android:* Accepts >= 6 chars with no digit/symbol requirement.
   - *FastAPI Backend:* Rejects (`422`) anything `< 8` or `> 128` chars, or lacking >=1 letter, >=1 decimal digit, or >=1 Unicode punctuation/symbol (`P`/`S`). Also preserves leading/trailing password spaces.
   - *P0 Fix:* Mirror exact Backend rules in Android client pre-validation and bilingual error messages before calling `/register` and `/password-reset/confirm`.
2. **Registration Flow & Extra Field Mismatch:**
   - *Current Android:* Sends OTP first (`BrevoOtpAuthService.sendOtp`), then verifies OTP, hashes password locally, writes `PendingRegistrationData`, and never calls `/login`. Also collects `selectedStage` (`NovaWorld`) during sign-up.
   - *FastAPI Backend:* `POST /api/v1/auth/register` **already sends the OTP** and forbids extra fields (`education_level` causes `422`); `POST /api/v1/auth/verify-email` verifies `{ email, code }` and returns `{ status: "verified" }` **without creating a session cookie**.
   - *P0 Fix:* Step 1 calls `/register`; Step 2 calls `/verify-email` (`code`), then immediately calls `/login` (with email + password kept transiently in memory) and `/session/bootstrap` to establish the authenticated session. Apply `selectedStage` locally / to profile sync post-login.
3. **Resend Cooldown vs Rate Limit:**
   - Android keeps a 60s countdown timer; Backend enforces server rate limiting (`429` / generic `202`). Map `429` cleanly in bilingual UI.
4. **OkHttp Cookie + CSRF + Origin Interceptor Mismatch (CRITICAL BLOCKER):**
   - Native Android `OkHttp` requests do **not** send an `Origin` header by default.
   - FastAPI rejects `/session/bootstrap`, `/logout`, `DELETE /sessions/{id}`, `/sessions/revoke-others`, and `/sessions/revoke-all` with `403 Request origin is not allowed.` if `Origin` is absent OR not listed in `NOVALEARN_ALLOWED_ORIGINS` (which defaults to `set()` outside `development`/`test`!).
5. **User-Agent Parsing (`core/device_info.py`):**
   - `GET /api/v1/auth/sessions` parses `User-Agent` to identify mobile/Android devices. Android's `OkHttp` client should send a clean, informative `User-Agent` (e.g., `NovaLearn-Android/<version> (Android <release>; Mobile)`) instead of bare `okhttp/4.10.0`.

---

## 6. Two Critical Architecture Decisions Needed Before Coding Auth

### 6.1 Blocker A — Native Android `Origin` & `NOVALEARN_ALLOWED_ORIGINS` for CSRF
Because `sessions.py` requires an allowlisted `Origin` header on `POST /api/v1/auth/session/bootstrap` and `enforce_csrf(...)` requires `Origin` + `X-CSRF-Token` on `/logout`, `DELETE /sessions/{id}`, and `/sessions/revoke-*`:
- **Option 1 (Zero Backend Code Change, Config Only):** Configure `NOVALEARN_ALLOWED_ORIGINS` on FastAPI to include an agreed app origin (e.g., `https://app.novalearn.local` or your web domain) and configure `.env` (`API_CLIENT_ORIGIN=...`) in Android so OkHttp sends that matching `Origin` + `X-CSRF-Token` on unsafe methods and `/session/bootstrap`.
- **Option 2 (Backend Enhancement):** Update FastAPI `csrf.py` / `sessions.py` to support native mobile clients cleanly without spoofing a browser `Origin` (e.g., HMAC/Bearer mobile session mode or trusted mobile client policy).

### 6.2 Blocker B — Hybrid Firebase Continuity Proof (Directive #3 Verification)
- **Proof from Inspection:** Today, `MainActivity.kt`, `NovaFirestoreRepository.kt`, and `NovaCommunityRepository.kt` require `Firebase.auth.currentUser != null` (`request.auth != null` in `firestore.rules`) for:
  - User learning progress, practice records, nova notes (`users/{uid}/...`)
  - Community posts, study groups, WhatsApp-style direct/group chats, live quizzes, and call rooms
  - Admin curricula & announcements
- **Gap Created by FastAPI Login:** Logging in via `POST /api/v1/auth/login` creates a PostgreSQL `user_sessions` cookie and UUID `user.id`, leaving `Firebase.auth.currentUser == null` unless bridged.
- **How to Handle in P0 (Without Deleting Existing Features or Breaking Data):**
  - **Path 1 (Dual/Decoupled Transition in P0 + Migrate Data in P1/P3):** FastAPI session becomes the primary app authentication gate (`MainActivity` uses FastAPI `SecureSessionManager` + `/session/bootstrap`), removes `passwordHash`/`passwordSalt`, and retires Render OTP. Existing Firestore features operate cleanly with clear cloud-sync state (or Firestore calls wait until Firebase bridging / FastAPI data endpoints arrive in P1–P3), **without** implementing speculative Custom Tokens prematurely.
  - **Path 2 (If Live Firestore Read/Write Must Continue Immediately Under FastAPI Login):** Add a `firebase_custom_token` issuance endpoint to FastAPI (`firebase-admin`) minting a Firebase Custom Token whose `uid == str(postgres_user.id)` and `claims = { "role": ... }` so `user_id` is 100% unified across PostgreSQL and Firebase.

---

## 7. Staged P0 Implementation Plan (Zero Invented Endpoints)

Once **Section 6.1 (`Origin`/`.env` config)** and **Section 6.2 (P0 Firebase transition path)** are confirmed:

1. **Stage P0-A — Verified Networking & Keystore Session Foundation:**
   - Enable `retrofit`, `converter-moshi`, `moshi-kotlin`, `logging-interceptor`, and `mockwebserver` (`4.10.0`) in `app/build.gradle.kts` / `gradle/libs.versions.toml`.
   - Declare `API_BASE_URL=` (and `API_CLIENT_ORIGIN=` if Option 1 is selected) in `.env.example` (no hardcoded URLs).
   - Build `PersistentSessionCookieJar` + Android Keystore AES-GCM `SecureSessionManager` (stores session cookies, `csrf_token`, `expires_at`, and cached `BootstrapUser` securely — **never** passwords or hashes).
   - Build `SessionCsrfInterceptor` (attaches `X-CSRF-Token` + `Origin` cleanly and handles `401` session expiration / `403` CSRF re-bootstrap via `/session/bootstrap`).
   - Implement `NovaAuthApi` + Moshi DTOs matching **only** the 13 verified `/api/v1/auth/*` endpoints + `NovaAuthRepository` + Backend-aligned `AuthInputValidator`.
2. **Stage P0-B — Auth Unification & Client Hash Removal (Non-Breaking):**
   - Replace `BrevoOtpAuthService` (retire `novalearn-otp-server.onrender.com`) and local SHA-256 verification (`verifyKnownAccountPassword`) in `AuthenticationViewModel` with FastAPI flows (`register` → `verify-email` → `login` → `session/bootstrap`; `password-reset/request` → `confirm`; `logout`; `sessions` & `security/activity` management).
   - Remove `passwordHash` and `passwordSalt` from `PreferencesManager`, `PasswordCryptoHelper` (keep `maskEmail()` only if needed), `UserProfile`, `NovaFirestoreRepository`, `NovaViewModel`, and `firebase-blueprint.json`.
   - Preserve `AuthManager.kt` Google Sign-In code while clearly gating it until Backend adds `/api/v1/auth/google`.
3. **Stage P0-C — RBAC, Firestore Rules & Comprehensive Verification:**
   - Update RBAC model & `firestore.rules` (remove `aboday2067@gmail.com`, remove `passwordHash`/`passwordSalt`, block client tampering on `xpPoints`/`streakDays` and role fields) + update `firestore.test.js`.
   - Add JUnit + `MockWebServer` + Robolectric tests verifying all 13 endpoint schemas, Cookie + CSRF + Origin headers, password/email validation parity, corrupted/expired session recovery, and absence of stored password hashes.
   - Run `compile_applet`, `gradle :app:testDebugUnitTest`, and Firestore emulator rule tests (`firestore.test.js`), delivering a full P0 verification report.
