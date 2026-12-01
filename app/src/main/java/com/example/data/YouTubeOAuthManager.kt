package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import androidx.browser.customtabs.CustomTabsIntent
import com.example.security.SecureTokenVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Implements Google OAuth 2.0 Authorization Code + PKCE (RFC 7636) for native Android apps
 * to authorize YouTube Live Streaming API access without embedding any client secret.
 */
class YouTubeOAuthManager(
    private val context: Context,
    private val tokenVault: SecureTokenVault
) {
    companion object {
        const val REDIRECT_URI = "com.aistudio.gamelooplive.xqtrmk:/oauth2redirect"
        private const val AUTH_ENDPOINT = "https://accounts.google.com/o/oauth2/v2/auth"
        private const val YOUTUBE_SCOPE = "https://www.googleapis.com/auth/youtube"
    }

    fun launchOAuthConsent(clientId: String): Result<Unit> {
        val cleanClientId = clientId.trim()
        if (cleanClientId.isEmpty()) {
            return Result.failure(
                IllegalArgumentException(
                    "Enter your Google Cloud OAuth Client ID (Android / Installed App) before launching OAuth."
                )
            )
        }

        val verifier = generateRandomUrlSafeString(64)
        val state = generateRandomUrlSafeString(24)
        val challenge = generateS256Challenge(verifier)

        tokenVault.saveOAuthClientId(cleanClientId)
        tokenVault.savePkceSession(verifier = verifier, state = state)

        val authUri = Uri.parse(AUTH_ENDPOINT).buildUpon()
            .appendQueryParameter("client_id", cleanClientId)
            .appendQueryParameter("redirect_uri", REDIRECT_URI)
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("scope", YOUTUBE_SCOPE)
            .appendQueryParameter("code_challenge", challenge)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("state", state)
            .appendQueryParameter("access_type", "offline")
            .appendQueryParameter("prompt", "consent")
            .build()

        return runCatching {
            val customTabsIntent = CustomTabsIntent.Builder()
                .setShowTitle(true)
                .build()
            customTabsIntent.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            customTabsIntent.launchUrl(context, authUri)
        }.recoverCatching {
            val fallbackIntent = Intent(Intent.ACTION_VIEW, authUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallbackIntent)
        }
    }

    suspend fun handleRedirectUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        val errorParam = uri.getQueryParameter("error")
        if (!errorParam.isNullOrBlank()) {
            tokenVault.clearPkceSession()
            return@withContext Result.failure(IllegalStateException("Google OAuth declined: $errorParam"))
        }

        val returnedState = uri.getQueryParameter("state")
        val expectedState = tokenVault.getPkceState()
        if (expectedState.isNullOrBlank() || returnedState != expectedState) {
            tokenVault.clearPkceSession()
            return@withContext Result.failure(
                SecurityException("OAuth state verification failed. Please retry sign-in.")
            )
        }

        val code = uri.getQueryParameter("code")
        if (code.isNullOrBlank()) {
            tokenVault.clearPkceSession()
            return@withContext Result.failure(IllegalStateException("No authorization code returned by Google."))
        }

        exchangeCodeForTokens(code)
    }

    suspend fun exchangeCodeForTokens(code: String): Result<String> = withContext(Dispatchers.IO) {
        val verifier = tokenVault.getPkceVerifier()
        val clientId = tokenVault.getOAuthClientId()
        if (verifier.isNullOrBlank() || clientId.isNullOrBlank()) {
            return@withContext Result.failure(
                IllegalStateException("No active OAuth PKCE session. Tap Connect with Google OAuth first.")
            )
        }

        runCatching {
            val response = NetworkClients.googleOAuthApi.exchangeAuthCode(
                clientId = clientId,
                code = code.trim(),
                codeVerifier = verifier,
                redirectUri = REDIRECT_URI
            )
            tokenVault.clearPkceSession()
            if (!response.isSuccessful || response.body() == null) {
                val errBody = response.errorBody()?.string().orEmpty()
                error("Token exchange failed (HTTP ${response.code()}): $errBody")
            }
            val body = response.body()!!
            tokenVault.saveAccessToken(body.accessToken)
            body.refreshToken?.let { tokenVault.saveRefreshToken(it) }
            body.accessToken
        }
    }

    suspend fun refreshTokenIfPossible(): String? = withContext(Dispatchers.IO) {
        val clientId = tokenVault.getOAuthClientId() ?: return@withContext null
        val refreshToken = tokenVault.getRefreshToken() ?: return@withContext null
        runCatching {
            val response = NetworkClients.googleOAuthApi.refreshAccessToken(
                clientId = clientId,
                refreshToken = refreshToken
            )
            if (response.isSuccessful) {
                val token = response.body()?.accessToken
                if (!token.isNullOrBlank()) {
                    tokenVault.saveAccessToken(token)
                    return@runCatching token
                }
            }
            null
        }.getOrNull()
    }

    private fun generateRandomUrlSafeString(byteLength: Int): String {
        val bytes = ByteArray(byteLength)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    private fun generateS256Challenge(verifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(verifier.toByteArray(Charsets.US_ASCII))
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }
}
