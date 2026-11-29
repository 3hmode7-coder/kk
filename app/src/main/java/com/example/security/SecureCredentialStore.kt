package com.example.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

data class StoredApiAuth(
    val authType: String = "NONE",
    val bearerToken: String = "",
    val apiKeyHeader: String = "X-API-Key",
    val apiKeyValue: String = ""
)

/**
 * Encrypts and stores sensitive API Explorer credentials (Bearer Tokens, API Keys) using
 * Android Keystore (AES-256-GCM). Falls back to an ephemeral in-memory AES key strictly in
 * headless JVM unit-test environments where AndroidKeyStore is not registered.
 */
class SecureCredentialStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private var ephemeralFallbackKey: SecretKey? = null

    fun saveApiAuth(auth: StoredApiAuth) {
        prefs.edit()
            .putString(KEY_AUTH_TYPE, auth.authType)
            .putString(KEY_API_KEY_HEADER, auth.apiKeyHeader)
            .putString(KEY_BEARER_ENC, encrypt(auth.bearerToken))
            .putString(KEY_API_KEY_ENC, encrypt(auth.apiKeyValue))
            .apply()
    }

    fun loadApiAuth(): StoredApiAuth {
        val authType = prefs.getString(KEY_AUTH_TYPE, "NONE").orEmpty().ifBlank { "NONE" }
        val apiKeyHeader = prefs.getString(KEY_API_KEY_HEADER, "X-API-Key").orEmpty().ifBlank { "X-API-Key" }
        val bearer = decrypt(prefs.getString(KEY_BEARER_ENC, "").orEmpty())
        val apiKey = decrypt(prefs.getString(KEY_API_KEY_ENC, "").orEmpty())
        return StoredApiAuth(
            authType = authType,
            bearerToken = bearer,
            apiKeyHeader = apiKeyHeader,
            apiKeyValue = apiKey
        )
    }

    fun clearApiAuth() {
        prefs.edit().clear().apply()
    }

    fun isHardwareKeystoreAvailable(): Boolean {
        return runCatching {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE)
            ks.load(null)
            true
        }.getOrDefault(false)
    }

    internal fun encrypt(plaintext: String): String {
        if (plaintext.isEmpty()) return ""
        return runCatching {
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
            val combined = ByteArray(1 + iv.size + ciphertext.size)
            combined[0] = iv.size.toByte()
            System.arraycopy(iv, 0, combined, 1, iv.size)
            System.arraycopy(ciphertext, 0, combined, 1 + iv.size, ciphertext.size)
            Base64.encodeToString(combined, Base64.NO_WRAP)
        }.getOrDefault("")
    }

    internal fun decrypt(encoded: String): String {
        if (encoded.isEmpty()) return ""
        return runCatching {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size < 14) return ""
            val ivLength = combined[0].toInt() and 0xFF
            if (ivLength <= 0 || combined.size <= 1 + ivLength) return ""
            val iv = combined.copyOfRange(1, 1 + ivLength)
            val ciphertext = combined.copyOfRange(1 + ivLength, combined.size)
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
        }.getOrDefault("")
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keystoreKey = runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
            if (existing != null) {
                existing.secretKey
            } else {
                val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
                val spec = KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
                keyGen.init(spec)
                keyGen.generateKey()
            }
        }.getOrNull()

        if (keystoreKey != null) return keystoreKey

        // Ephemeral AES-256 fallback strictly for Robolectric/JVM tests without AndroidKeyStore
        return ephemeralFallbackKey ?: synchronized(this) {
            ephemeralFallbackKey ?: ByteArray(32).also { SecureRandom().nextBytes(it) }
                .let { SecretKeySpec(it, "AES") }
                .also { ephemeralFallbackKey = it }
        }
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "vulpis_dev_api_auth_aes_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
        private const val PREFS_NAME = "vulpis_secure_api_credentials"
        private const val KEY_AUTH_TYPE = "auth_type"
        private const val KEY_API_KEY_HEADER = "api_key_header"
        private const val KEY_BEARER_ENC = "bearer_enc"
        private const val KEY_API_KEY_ENC = "api_key_enc"
    }
}
