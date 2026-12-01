package com.example.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts sensitive OAuth tokens, PKCE verifiers, and RTMP stream keys at rest
 * using hardware-backed AES-256-GCM keys in AndroidKeyStore.
 */
class SecureTokenVault(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val dataB64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
        return "$ivB64:$dataB64"
    }

    private fun decrypt(payload: String?): String? {
        if (payload.isNullOrBlank()) return null
        return runCatching {
            val parts = payload.split(":", limit = 2)
            if (parts.size != 2) return null
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val data = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(data), Charsets.UTF_8)
        }.getOrNull()
    }

    fun saveAccessToken(token: String) {
        prefs.edit().putString(KEY_ACCESS_TOKEN, encrypt(token)).apply()
    }

    fun getAccessToken(): String? = decrypt(prefs.getString(KEY_ACCESS_TOKEN, null))

    fun saveRefreshToken(token: String) {
        prefs.edit().putString(KEY_REFRESH_TOKEN, encrypt(token)).apply()
    }

    fun getRefreshToken(): String? = decrypt(prefs.getString(KEY_REFRESH_TOKEN, null))

    fun savePkceSession(verifier: String, state: String) {
        prefs.edit()
            .putString(KEY_PKCE_VERIFIER, encrypt(verifier))
            .putString(KEY_PKCE_STATE, encrypt(state))
            .apply()
    }

    fun getPkceVerifier(): String? = decrypt(prefs.getString(KEY_PKCE_VERIFIER, null))

    fun getPkceState(): String? = decrypt(prefs.getString(KEY_PKCE_STATE, null))

    fun clearPkceSession() {
        prefs.edit()
            .remove(KEY_PKCE_VERIFIER)
            .remove(KEY_PKCE_STATE)
            .apply()
    }

    fun saveOAuthClientId(clientId: String) {
        prefs.edit().putString(KEY_CLIENT_ID, encrypt(clientId.trim())).apply()
    }

    fun getOAuthClientId(): String? = decrypt(prefs.getString(KEY_CLIENT_ID, null))

    fun saveStreamKey(streamKey: String) {
        prefs.edit().putString(KEY_STREAM_KEY, encrypt(streamKey)).apply()
    }

    fun getStreamKey(): String? = decrypt(prefs.getString(KEY_STREAM_KEY, null))

    fun clearAuthTokens() {
        prefs.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_STREAM_KEY)
            .remove(KEY_PKCE_VERIFIER)
            .remove(KEY_PKCE_STATE)
            .apply()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "gameloop_live_vault_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val PREFS_NAME = "gameloop_secure_vault"
        private const val KEY_ACCESS_TOKEN = "enc_access_token"
        private const val KEY_REFRESH_TOKEN = "enc_refresh_token"
        private const val KEY_PKCE_VERIFIER = "enc_pkce_verifier"
        private const val KEY_PKCE_STATE = "enc_pkce_state"
        private const val KEY_CLIENT_ID = "enc_oauth_client_id"
        private const val KEY_STREAM_KEY = "enc_stream_key"

        fun maskSecret(secret: String): String {
            if (secret.length <= 6) return "••••••"
            return "${secret.take(3)}••••••••${secret.takeLast(3)}"
        }
    }
}
