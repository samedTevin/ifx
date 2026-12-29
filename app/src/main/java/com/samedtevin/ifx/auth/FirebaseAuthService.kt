package com.samedtevin.ifx.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.ActionCodeSettings
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import com.samedtevin.ifx.R
import com.samedtevin.ifx.data.isOnline
import com.samedtevin.ifx.welcome.SavedAccountInfo
import java.io.Serializable
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

sealed class AuthResult<out T> {
    data class Success<out T>(val data: T) : AuthResult<T>()
    data class Error(val message: String, val exception: Exception? = null) : AuthResult<Nothing>()
}

enum class AccountDeletion { DELETED, NO_INTERNET, SIGN_IN_AGAIN, NEEDS_PASSWORD, WRONG_PASSWORD, FAILED }

data class PasswordResetSnapshot(
    val email: String,
    val idToken: String,
    val passwordHash: String,
    val validSince: String,
    val passwordUpdatedAt: Long,
    val hadActiveUser: Boolean
) : Serializable

private sealed class AccountLookupResult {
    data class Active(
        val passwordHash: String,
        val validSince: String,
        val passwordUpdatedAt: Long
    ) : AccountLookupResult()

    data object TokenRevoked : AccountLookupResult()
    data object TransientFailure : AccountLookupResult()
}

object FirebaseAuthService {

    @Volatile
    var lastKnownEmail: String? = null
        private set

    @Volatile
    var lastKnownIdToken: String? = null
        private set

    @Volatile
    var lastKnownPassword: String? = null
        private set

    val auth: FirebaseAuth
        get() = Firebase.auth

    val currentUser: FirebaseUser?
        get() = auth.currentUser

    val isUserSignedIn: Boolean
        get() = currentUser != null

    val isAnonymousGuest: Boolean
        get() = currentUser?.isAnonymous == true

    /**
     * Signs into Firebase using Anonymous Authentication so Guest Mode users receive a real
     * Firebase UID that can later be seamlessly linked/upgraded to Google or Email/Password.
     */
    suspend fun signInAnonymously(): AuthResult<FirebaseUser> {
        return try {
            val existing = currentUser
            if (existing != null && existing.isAnonymous) {
                return AuthResult.Success(existing)
            }
            val result = auth.signInAnonymously().await()
            val user = result.user ?: return AuthResult.Error("Guest session could not be initialized.")
            AuthResult.Success(user)
        } catch (e: Exception) {
            AuthResult.Error(getReadableErrorMessage(e), e)
        }
    }

    suspend fun refreshAndCacheCurrentUserToken(): Pair<String, String>? {
        return try {
            val user = currentUser ?: return null
            val email = user.email?.trim() ?: return null
            val token = try {
                user.getIdToken(false).await().token
            } catch (_: Exception) {
                user.getIdToken(true).await().token
            } ?: return null
            lastKnownEmail = email
            lastKnownIdToken = token
            email to token
        } catch (_: Exception) {
            null
        }
    }

    /** Lets the user pick a Google account of the phone. Null if the answer is something else. */
    private suspend fun askForGoogleAccount(context: Context): GoogleIdTokenCredential? {
        val webClientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            "25869147313-mf5duccjgtkhn8vs895ontj7q25ri38p.apps.googleusercontent.com"
        }

        val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInWithGoogleOption)
            .build()

        val credentialManager = CredentialManager.create(context)
        val hostActivity = context.findActivity() ?: context

        // Clear any sticky cached credential state so the full Google account picker always appears
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (_: Exception) {
        }

        val credential = credentialManager.getCredential(request = request, context = hostActivity).credential
        return if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            GoogleIdTokenCredential.createFrom(credential.data)
        } else {
            null
        }
    }

    suspend fun signInWithGoogle(context: Context): AuthResult<FirebaseUser> {
        return try {
            val googleIdTokenCredential = askForGoogleAccount(context)
            if (googleIdTokenCredential != null) {
                val idToken = googleIdTokenCredential.idToken

                val authCredential = GoogleAuthProvider.getCredential(idToken, null)
                val existingAnon = currentUser?.takeIf { it.isAnonymous }
                val authResult = if (existingAnon != null) {
                    try {
                        existingAnon.linkWithCredential(authCredential).await()
                    } catch (_: FirebaseAuthUserCollisionException) {
                        // Google account already exists in Firebase: sign into it directly
                        auth.signInWithCredential(authCredential).await()
                    }
                } else {
                    auth.signInWithCredential(authCredential).await()
                }
                val user = authResult.user ?: return AuthResult.Error("Google sign-in succeeded, but Firebase user is missing.")

                val googleDisplayName = googleIdTokenCredential.displayName
                    ?: listOfNotNull(googleIdTokenCredential.givenName, googleIdTokenCredential.familyName)
                        .joinToString(" ").ifBlank { null }
                if (nameOf(user) == null && !googleDisplayName.isNullOrBlank()) {
                    try {
                        val profileUpdates = UserProfileChangeRequest.Builder()
                            .setDisplayName(googleDisplayName)
                            .build()
                        user.updateProfile(profileUpdates).await()
                    } catch (_: Exception) {}
                }

                refreshAndCacheCurrentUserToken()
                AuthResult.Success(user)
            } else {
                AuthResult.Error("Unexpected credential type returned from Google.")
            }
        } catch (_: GetCredentialCancellationException) {
            AuthResult.Error("Google sign-in was canceled.")
        } catch (e: NoCredentialException) {
            AuthResult.Error("No Google account found on this device. Please sign in to a Google account in device Settings and try again.", e)
        } catch (e: GetCredentialException) {
            AuthResult.Error(e.localizedMessage ?: "Failed to retrieve Google credentials.", e)
        } catch (e: Exception) {
            AuthResult.Error(getReadableErrorMessage(e), e)
        }
    }

    suspend fun registerWithEmail(email: String, password: String): AuthResult<FirebaseUser> {
        return try {
            val cleanEmail = email.trim()
            val existingAnon = currentUser?.takeIf { it.isAnonymous }
            val result = try {
                if (existingAnon != null) {
                    val emailCred = EmailAuthProvider.getCredential(cleanEmail, password)
                    existingAnon.linkWithCredential(emailCred).await()
                } else {
                    auth.createUserWithEmailAndPassword(cleanEmail, password).await()
                }
            } catch (collision: FirebaseAuthUserCollisionException) {
                // If an abandoned incomplete registration (no profile completed in Steps 2–5)
                // still exists for this exact email & password, delete it and register cleanly.
                val recovered = try {
                    val probe = auth.signInWithEmailAndPassword(cleanEmail, password).await().user
                    if (probe != null && isIncompleteEmailRegistration(probe)) {
                        probe.delete().await()
                        auth.createUserWithEmailAndPassword(cleanEmail, password).await()
                    } else {
                        auth.signOut()
                        null
                    }
                } catch (_: Exception) {
                    null
                }
                recovered ?: throw collision
            }
            val user = result.user ?: return AuthResult.Error("Registration succeeded, but user session is missing.")
            lastKnownEmail = cleanEmail
            lastKnownPassword = password
            refreshAndCacheCurrentUserToken()
            try { user.sendEmailVerification().await() } catch (_: Exception) {}
            AuthResult.Success(user)
        } catch (e: Exception) {
            AuthResult.Error(getReadableErrorMessage(e), e)
        }
    }

    suspend fun loginWithEmail(email: String, password: String): AuthResult<FirebaseUser> {
        return try {
            val cleanEmail = email.trim()
            val result = auth.signInWithEmailAndPassword(cleanEmail, password).await()
            val user = result.user ?: return AuthResult.Error("Sign in succeeded, but user profile could not be loaded.")
            lastKnownEmail = cleanEmail
            lastKnownPassword = password
            refreshAndCacheCurrentUserToken()
            AuthResult.Success(user)
        } catch (e: Exception) {
            AuthResult.Error(getReadableErrorMessage(e), e)
        }
    }

    suspend fun sendPasswordReset(email: String): AuthResult<Unit> {
        val cleanEmail = email.trim()
        return try {
            try {
                // Do not call setAndroidPackageName here because projects without legacy
                // Firebase Dynamic Links enabled reject it with DYNAMIC_LINK_NOT_ACTIVATED.
                val actionCodeSettings = ActionCodeSettings.newBuilder()
                    .setUrl("https://ifx-project-2c493.firebaseapp.com/login")
                    .setHandleCodeInApp(false)
                    .build()
                auth.sendPasswordResetEmail(cleanEmail, actionCodeSettings).await()
            } catch (_: Exception) {
                auth.sendPasswordResetEmail(cleanEmail).await()
            }
            AuthResult.Success(Unit)
        } catch (e: Exception) {
            AuthResult.Error(getReadableErrorMessage(e), e)
        }
    }

    suspend fun resendEmailVerification(): AuthResult<Unit> {
        return try {
            val user = currentUser ?: return AuthResult.Error("No active user session to send verification to.")
            user.sendEmailVerification().await()
            AuthResult.Success(Unit)
        } catch (e: Exception) {
            AuthResult.Error(getReadableErrorMessage(e), e)
        }
    }

    suspend fun checkEmailVerified(): Boolean {
        return try {
            val user = currentUser ?: return false
            user.reload().await()
            user.isEmailVerified
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Captures the baseline account snapshot before sending the password reset email.
     * Mints or reuses an ID token for [email] (or silently re-authenticates if [fallbackPassword]
     * is available) and queries Identity Toolkit `accounts:lookup`.
     */
    suspend fun capturePasswordResetSnapshot(
        email: String,
        fallbackIdToken: String? = null,
        fallbackPassword: String? = null
    ): PasswordResetSnapshot? = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim()
        var user = currentUser?.takeIf { it.email.equals(cleanEmail, ignoreCase = true) }

        val candidateTokens = mutableListOf<String>()

        if (user != null) {
            val freshOrCached = try {
                // Mint a fresh 1-hour JWT before sending the reset link
                user.getIdToken(true).await().token
            } catch (_: Exception) {
                try {
                    user.getIdToken(false).await().token
                } catch (_: Exception) {
                    null
                }
            }
            if (!freshOrCached.isNullOrBlank()) {
                lastKnownEmail = cleanEmail
                lastKnownIdToken = freshOrCached
                candidateTokens.add(freshOrCached)
            }
        }

        val cachedToken = lastKnownIdToken
        if (lastKnownEmail.equals(cleanEmail, ignoreCase = true) && !cachedToken.isNullOrBlank()) {
            candidateTokens.add(cachedToken)
        }

        if (!fallbackIdToken.isNullOrBlank()) {
            candidateTokens.add(fallbackIdToken)
        }

        for (token in candidateTokens.distinct()) {
            val lookup = lookupAccountByIdToken(token)
            if (lookup is AccountLookupResult.Active) {
                lastKnownEmail = cleanEmail
                lastKnownIdToken = token
                return@withContext PasswordResetSnapshot(
                    email = cleanEmail,
                    idToken = token,
                    passwordHash = lookup.passwordHash,
                    validSince = lookup.validSince,
                    passwordUpdatedAt = lookup.passwordUpdatedAt,
                    hadActiveUser = currentUser != null
                )
            }
        }

        // If no existing token is active (e.g. token expired or currentUser was signed out),
        // silently re-authenticate with the cached password to obtain a live baseline token.
        val passwordToTry = lastKnownPassword?.takeIf { lastKnownEmail.equals(cleanEmail, ignoreCase = true) }
            ?: fallbackPassword
        if (!passwordToTry.isNullOrBlank()) {
            try {
                val signInResult = auth.signInWithEmailAndPassword(cleanEmail, passwordToTry).await()
                user = signInResult.user
                val mintedToken = user?.getIdToken(true)?.await()?.token
                if (!mintedToken.isNullOrBlank()) {
                    lastKnownEmail = cleanEmail
                    lastKnownIdToken = mintedToken
                    val lookup = lookupAccountByIdToken(mintedToken)
                    if (lookup is AccountLookupResult.Active) {
                        return@withContext PasswordResetSnapshot(
                            email = cleanEmail,
                            idToken = mintedToken,
                            passwordHash = lookup.passwordHash,
                            validSince = lookup.validSince,
                            passwordUpdatedAt = lookup.passwordUpdatedAt,
                            hadActiveUser = true
                        )
                    }
                }
            } catch (_: Exception) {
            }
        }

        return@withContext if (user != null) {
            PasswordResetSnapshot(
                email = cleanEmail,
                idToken = candidateTokens.firstOrNull() ?: "",
                passwordHash = "",
                validSince = "",
                passwordUpdatedAt = 0L,
                hadActiveUser = true
            )
        } else {
            null
        }
    }

    /**
     * Polls whether the password reset for [email] has been completed in the email link.
     * Detects completion via:
     * 1. Identity Toolkit `accounts:lookup` changes (`passwordHash`, `validSince`, or `passwordUpdatedAt`)
     *    or token revocation (`TOKEN_EXPIRED` / `INVALID_ID_TOKEN`) on the pre-reset baseline token.
     * 2. Active `FirebaseUser.reload()` throwing `TOKEN_EXPIRED` or clearing `currentUser`.
     *    NOTE: Do NOT call `getIdToken(true)` inside the polling loop, as forced token refresh
     *    mints new JWTs with updated `iat` timestamps that mask `validSince` revocation.
     */
    suspend fun checkPasswordResetCompleted(
        email: String,
        baseline: PasswordResetSnapshot?
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim()

        // 1. Check via direct Identity Toolkit `accounts:lookup` using the pre-reset ID token
        val tokenToCheck = baseline?.idToken?.takeIf { it.isNotBlank() }
            ?: lastKnownIdToken?.takeIf { lastKnownEmail.equals(cleanEmail, ignoreCase = true) }

        if (!tokenToCheck.isNullOrBlank()) {
            when (val currentLookup = lookupAccountByIdToken(tokenToCheck)) {
                is AccountLookupResult.Active -> {
                    if (baseline != null) {
                        if (baseline.passwordHash.isNotBlank() &&
                            currentLookup.passwordHash.isNotBlank() &&
                            currentLookup.passwordHash != baseline.passwordHash
                        ) {
                            return@withContext true
                        }
                        if (baseline.validSince.isNotBlank() &&
                            currentLookup.validSince.isNotBlank() &&
                            currentLookup.validSince != baseline.validSince
                        ) {
                            return@withContext true
                        }
                        if (baseline.passwordUpdatedAt > 0L &&
                            currentLookup.passwordUpdatedAt > baseline.passwordUpdatedAt
                        ) {
                            return@withContext true
                        }
                    }
                }
                is AccountLookupResult.TokenRevoked -> {
                    // The token was active when the reset email was sent and is now revoked (TOKEN_EXPIRED)
                    if (baseline != null) {
                        return@withContext true
                    }
                }
                is AccountLookupResult.TransientFailure -> {}
            }
        }

        // 2. Check via FirebaseAuth currentUser reload (without forcing a new token mint)
        val user = currentUser
        if (user == null) {
            if (baseline?.hadActiveUser == true) {
                return@withContext true
            }
            return@withContext false
        }

        if (!user.email.equals(cleanEmail, ignoreCase = true)) {
            return@withContext false
        }

        try {
            user.reload().await()
            if (currentUser == null) {
                return@withContext true
            }
            false
        } catch (_: FirebaseAuthInvalidUserException) {
            true
        } catch (e: FirebaseAuthException) {
            val code = e.errorCode.uppercase()
            val msg = (e.message ?: "").uppercase()
            code.contains("TOKEN_EXPIRED") ||
                code.contains("USER_TOKEN_EXPIRED") ||
                code.contains("INVALID_ID_TOKEN") ||
                code.contains("CREDENTIAL_TOO_OLD") ||
                msg.contains("TOKEN_EXPIRED") ||
                msg.contains("NO LONGER VALID")
        } catch (e: Exception) {
            val msg = (e.message ?: "").uppercase()
            if (currentUser == null ||
                msg.contains("TOKEN_EXPIRED") ||
                msg.contains("USER_TOKEN_EXPIRED") ||
                msg.contains("INVALID_ID_TOKEN") ||
                msg.contains("CREDENTIAL_TOO_OLD") ||
                msg.contains("NO LONGER VALID")
            ) {
                true
            } else {
                false
            }
        }
    }

    private fun lookupAccountByIdToken(idToken: String): AccountLookupResult {
        var conn: HttpURLConnection? = null
        return try {
            val apiKey = auth.app.options.apiKey ?: return AccountLookupResult.TransientFailure
            val url = URL("https://identitytoolkit.googleapis.com/v1/accounts:lookup?key=$apiKey")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                doOutput = true
                connectTimeout = 5000
                readTimeout = 5000
            }
            val payload = JSONObject().put("idToken", idToken).toString()
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            if (code == 200) {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val userObj = json.optJSONArray("users")?.optJSONObject(0)
                    ?: return AccountLookupResult.TransientFailure
                val passwordHash = userObj.optString("passwordHash", "")
                val validSince = userObj.optString("validSince", "")
                val passwordUpdatedAt = userObj.optDouble("passwordUpdatedAt", 0.0).toLong()
                AccountLookupResult.Active(
                    passwordHash = passwordHash,
                    validSince = validSince,
                    passwordUpdatedAt = passwordUpdatedAt
                )
            } else if (code in 400..499) {
                val errorBody = conn.errorStream?.bufferedReader()?.use { it.readText() }?.uppercase() ?: ""
                if (errorBody.contains("TOKEN_EXPIRED") ||
                    errorBody.contains("USER_TOKEN_EXPIRED") ||
                    errorBody.contains("INVALID_ID_TOKEN") ||
                    errorBody.contains("CREDENTIAL_TOO_OLD") ||
                    errorBody.contains("USER_DISABLED") ||
                    errorBody.contains("USER_NOT_FOUND")
                ) {
                    AccountLookupResult.TokenRevoked
                } else {
                    AccountLookupResult.TransientFailure
                }
            } else {
                AccountLookupResult.TransientFailure
            }
        } catch (_: Exception) {
            AccountLookupResult.TransientFailure
        } finally {
            conn?.disconnect()
        }
    }

    /** The name of the user, as this account or the Google account behind it says. Null if there is only the email. */
    fun nameOf(user: FirebaseUser): String? {
        val email = user.email.orEmpty()
        return SavedAccountInfo.realName(user.displayName, email)
            ?: user.providerData.firstNotNullOfOrNull { SavedAccountInfo.realName(it.displayName, email) }
    }

    fun isSignedInAs(email: String): Boolean =
        currentUser?.takeIf { !it.isAnonymous }?.let { it.email.orEmpty().equals(email.trim(), ignoreCase = true) } == true

    /** Whether the server no longer lets the signed-in account in, for example because it was deleted there. False if it cannot be asked now. */
    suspend fun isAccountGone(): Boolean {
        val user = currentUser?.takeIf { !it.isAnonymous } ?: return true
        return try {
            user.reload().await()
            false
        } catch (_: FirebaseAuthInvalidUserException) {
            signOut()
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    fun isIncompleteEmailRegistration(user: FirebaseUser? = currentUser): Boolean {
        if (user == null || user.isAnonymous) return false
        val isGoogle = user.providerData.any { it.providerId == "google.com" }
        if (isGoogle) return false
        return user.displayName.isNullOrBlank()
    }

    /**
     * Discards an abandoned/incomplete Email registration user (created in Step 1 before
     * finishing Steps 2–5) by deleting it from Firebase Auth, falling back to signOut if needed.
     */
    suspend fun discardIncompleteRegistrationUser(): Boolean {
        val user = currentUser ?: return false
        if (!isIncompleteEmailRegistration(user)) return false
        return try {
            try {
                user.delete().await()
            } catch (_: Exception) {
                auth.signOut()
            }
            lastKnownEmail = null
            lastKnownIdToken = null
            lastKnownPassword = null
            true
        } catch (_: Exception) {
            auth.signOut()
            true
        }
    }

    suspend fun updateUserProfile(displayName: String): AuthResult<Unit> {
        return try {
            val user = currentUser ?: return AuthResult.Error("No active user session found.")
            val profileUpdates = UserProfileChangeRequest.Builder()
                .setDisplayName(displayName.trim())
                .build()
            user.updateProfile(profileUpdates).await()
            AuthResult.Success(Unit)
        } catch (e: Exception) {
            AuthResult.Error(getReadableErrorMessage(e), e)
        }
    }

    fun signOut() {
        lastKnownPassword = null
        auth.signOut()
    }

    fun clearVolatilePassword() {
        lastKnownPassword = null
    }

    suspend fun clearCredentialState(context: Context) {
        try {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        } catch (_: Exception) {
        }
    }

    /** Deletes the account on the server. Unless the answer is [AccountDeletion.DELETED], nothing has changed and the user stays signed in. */
    suspend fun deleteCurrentAccount(context: Context, isGuest: Boolean): AccountDeletion {
        val user = currentUser
        val result = when {
            // Of a guest the server knows nothing but a number.
            isGuest -> {
                runCatching { withTimeoutOrNull(3_000L) { user?.takeIf { it.isAnonymous }?.delete()?.await() } }
                AccountDeletion.DELETED
            }
            !isOnline(context) -> AccountDeletion.NO_INTERNET
            user == null || user.isAnonymous -> AccountDeletion.SIGN_IN_AGAIN
            else -> try {
                user.delete().await()
                AccountDeletion.DELETED
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e is FirebaseNetworkException) AccountDeletion.NO_INTERNET else deletionAfter((e as? FirebaseAuthException)?.errorCode)
            }
        }
        if (result == AccountDeletion.DELETED) {
            auth.signOut()
            lastKnownEmail = null
            lastKnownIdToken = null
            lastKnownPassword = null
        }
        return result
    }

    /**
     * Deletes the account on the server. If Firebase wants to know first that it is really the user, asks right here:
     * for the Google account, or for the password by answering [AccountDeletion.NEEDS_PASSWORD]. Then call it again with [password].
     */
    suspend fun deleteAccount(context: Context, account: SavedAccountInfo?, password: String? = null): AccountDeletion {
        val isGuest = account == null || account.provider.equals("Guest", ignoreCase = true)
        if (password != null) confirmWithPassword(password)?.let { return it }
        val result = deleteCurrentAccount(context, isGuest)
        val ways = currentUser?.providerData.orEmpty().map { it.providerId }
        return when {
            result != AccountDeletion.SIGN_IN_AGAIN || password != null || ways.isEmpty() -> result
            asksForPassword(ways, isGoogle = account?.provider.equals("Google", ignoreCase = true)) -> AccountDeletion.NEEDS_PASSWORD
            else -> confirmWithGoogle(context) ?: deleteCurrentAccount(context, isGuest)
        }
    }

    /** An account can have both ways to sign in. The one that the user has just used is the one they know. */
    internal fun asksForPassword(ways: List<String>, isGoogle: Boolean): Boolean =
        EmailAuthProvider.PROVIDER_ID in ways && !(isGoogle && GoogleAuthProvider.PROVIDER_ID in ways)

    /** Firebase deletes an account only shortly after its user has signed in. This counts as that. Null if it worked. */
    private suspend fun confirmWithPassword(password: String): AccountDeletion? {
        val email = currentUser?.email ?: return AccountDeletion.SIGN_IN_AGAIN
        return confirm(EmailAuthProvider.getCredential(email, password))
    }

    /** The same with the Google account that the user picks. */
    private suspend fun confirmWithGoogle(context: Context): AccountDeletion? {
        val google = try {
            askForGoogleAccount(context)
        } catch (_: GetCredentialException) {
            null
        } ?: return AccountDeletion.SIGN_IN_AGAIN
        val problem = confirm(GoogleAuthProvider.getCredential(google.idToken, null))
        return if (problem == AccountDeletion.WRONG_PASSWORD) AccountDeletion.SIGN_IN_AGAIN else problem
    }

    private suspend fun confirm(credential: AuthCredential): AccountDeletion? {
        val user = currentUser ?: return AccountDeletion.SIGN_IN_AGAIN
        return try {
            user.reauthenticate(credential).await()
            null
        } catch (e: CancellationException) {
            throw e
        } catch (_: FirebaseNetworkException) {
            AccountDeletion.NO_INTERNET
        } catch (_: FirebaseAuthInvalidCredentialsException) {
            AccountDeletion.WRONG_PASSWORD
        } catch (e: FirebaseAuthException) {
            deletionAfter(e.errorCode).takeIf { it != AccountDeletion.DELETED }
        } catch (_: Exception) {
            AccountDeletion.FAILED
        }
    }

    internal fun deletionAfter(errorCode: String?): AccountDeletion = when (errorCode) {
        "ERROR_USER_NOT_FOUND" -> AccountDeletion.DELETED
        // Firebase deletes an account only shortly after its user has signed in.
        "ERROR_REQUIRES_RECENT_LOGIN", "ERROR_USER_TOKEN_EXPIRED", "ERROR_INVALID_USER_TOKEN", "ERROR_USER_DISABLED" -> AccountDeletion.SIGN_IN_AGAIN
        else -> AccountDeletion.FAILED
    }

    fun getReadableErrorMessage(e: Exception): String {
        return when (e) {
            is FirebaseAuthInvalidUserException ->
                "No account found with this email address. Please check your email or create an account."
            is FirebaseAuthInvalidCredentialsException ->
                "Invalid credentials. Please verify your email and password."
            is FirebaseAuthUserCollisionException ->
                "An account with this email address already exists. Please sign in instead."
            is FirebaseAuthWeakPasswordException ->
                e.reason ?: "The password is too weak. Please use at least 8 characters with letters and numbers."
            is com.google.firebase.FirebaseNetworkException ->
                "Network error. Please check your internet connection."
            is com.google.firebase.FirebaseTooManyRequestsException ->
                "Too many attempts. Please wait a moment before trying again."
            else -> e.localizedMessage ?: "An unexpected authentication error occurred."
        }
    }
}

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
