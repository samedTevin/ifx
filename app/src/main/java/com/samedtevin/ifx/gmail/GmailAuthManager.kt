package com.samedtevin.ifx.gmail

import android.accounts.Account
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.util.Log
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import com.samedtevin.ifx.home.ui.IfxText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface GmailAuthOutcome {
    data class Authorized(val accessToken: String) : GmailAuthOutcome
    data class NeedsConsent(val intentSender: IntentSender) : GmailAuthOutcome
    data class Error(val message: String) : GmailAuthOutcome
}

/**
 * Lightweight Gmail OAuth2 helper powered by Google Play Services `AuthorizationClient`.
 * Requests read-only Gmail access (`gmail.readonly`) on demand so email-based Sparks
 * (Deadline Email, Receipt Tracker, Bill Due Alert) can scan real inbox messages.
 */
object GmailAuthManager {

    const val GMAIL_READONLY_SCOPE = "https://www.googleapis.com/auth/gmail.readonly"
    private const val PREFS_NAME = "ifx_gmail_prefs"
    private const val KEY_CONNECTED = "gmail_connected"

    fun isConnected(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_CONNECTED, false)

    fun setConnected(context: Context, connected: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_CONNECTED, connected)
            .apply()
    }

    fun isProcessed(context: Context, sparkId: String, messageId: String): Boolean =
        messageId in processed(context, sparkId)

    /** More than the last one is kept: when a newer email is no longer found, the one before it is not new again. */
    fun markProcessed(context: Context, sparkId: String, messageId: String) {
        val ids = (listOf(messageId) + processed(context, sparkId)).distinct().take(30)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("last_msg_$sparkId", ids.joinToString(","))
            .apply()
    }

    private fun processed(context: Context, sparkId: String): List<String> =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString("last_msg_$sparkId", null)?.split(",").orEmpty()

    suspend fun authorize(context: Context, accountEmail: String? = null): GmailAuthOutcome = withContext(Dispatchers.IO) {
        try {
            val builder = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(GMAIL_READONLY_SCOPE)))
            val cleanEmail = accountEmail?.trim().orEmpty()
            if (cleanEmail.contains("@")) {
                builder.setAccount(Account(cleanEmail, "com.google"))
            }
            val result = Identity.getAuthorizationClient(context)
                .authorize(builder.build())
                .await()

            val pendingIntent = result.pendingIntent
            val accessToken = result.accessToken
            Log.d("GmailAuthManager", "authorize(email=$cleanEmail) hasResolution=${result.hasResolution()} hasToken=${!accessToken.isNullOrBlank()}")
            when {
                result.hasResolution() && pendingIntent != null -> {
                    GmailAuthOutcome.NeedsConsent(pendingIntent.intentSender)
                }
                !accessToken.isNullOrBlank() -> {
                    setConnected(context, true)
                    GmailAuthOutcome.Authorized(accessToken)
                }
                else -> {
                    GmailAuthOutcome.Error("Gmail access token was empty. Please try connecting again.")
                }
            }
        } catch (e: Exception) {
            Log.w("GmailAuthManager", "authorize failed", e)
            // Google's answer when it has no such account on the phone
            val unknownAccount = e is ApiException && e.statusCode == CommonStatusCodes.CANCELED && accountEmail.orEmpty().contains("@")
            GmailAuthOutcome.Error((if (unknownAccount) IfxText.GMAIL_NOT_ON_PHONE else IfxText.GMAIL_NOT_REACHED).en)
        }
    }

    fun handleConsentResult(context: Context, data: Intent?): GmailAuthOutcome {
        return try {
            if (data == null) {
                return GmailAuthOutcome.Error("Gmail authorization was canceled.")
            }
            val result = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(data)
            val token = result.accessToken
            if (!token.isNullOrBlank()) {
                setConnected(context, true)
                GmailAuthOutcome.Authorized(token)
            } else {
                GmailAuthOutcome.Error("Gmail access was not granted.")
            }
        } catch (e: Exception) {
            GmailAuthOutcome.Error(e.localizedMessage ?: "Gmail authorization failed.")
        }
    }
}
