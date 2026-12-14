package com.frostysys.studio.security

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Local-first encrypted preferences store backed by Android Keystore AES-256-GCM.
 * Encrypts sensitive credentials (GitHub PAT, BYOK API keys, custom bearer tokens, keystore secrets)
 * at rest without requiring external dependencies or cloud sync.
 */
object SecurePrefsStore {
    private const val PREFS_NAME = "apkkiln_secure_vault_v1"
    private const val PLAIN_PREFS_NAME = "apkkiln_studio_prefs_v1"
    private const val KEY_ALIAS = "apkkiln_vault_master_aes256"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val IV_LENGTH_BYTES = 12
    private const val ENC_PREFIX = "enc_v1:"

    private fun vaultPrefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun plainPrefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PLAIN_PREFS_NAME, Context.MODE_PRIVATE)

    @Synchronized
    private fun getOrCreateMasterKey(): SecretKey? {
        return try {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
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
            generator.generateKey()
        } catch (_: Exception) {
            null
        }
    }

    fun putSecret(context: Context, key: String, value: String) {
        val trimmed = value.trim()
        val prefs = vaultPrefs(context)
        if (trimmed.isEmpty()) {
            prefs.edit().remove(key).apply()
            return
        }
        val encrypted = encryptValue(trimmed)
        prefs.edit().putString(key, encrypted).apply()
    }

    fun getSecret(context: Context, key: String): String {
        val raw = vaultPrefs(context).getString(key, null) ?: return ""
        return decryptValue(raw)
    }

    fun hasSecret(context: Context, key: String): Boolean = getSecret(context, key).isNotBlank()

    fun removeSecret(context: Context, key: String) {
        vaultPrefs(context).edit().remove(key).apply()
    }

    private fun encryptValue(plainText: String): String {
        val secretKey = getOrCreateMasterKey() ?: return plainText
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + cipherBytes.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(cipherBytes, 0, combined, iv.size, cipherBytes.size)
            ENC_PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (_: Exception) {
            plainText
        }
    }

    private fun decryptValue(stored: String): String {
        if (!stored.startsWith(ENC_PREFIX)) return stored
        val secretKey = getOrCreateMasterKey() ?: return ""
        return try {
            val payload = Base64.decode(stored.removePrefix(ENC_PREFIX), Base64.NO_WRAP)
            if (payload.size <= IV_LENGTH_BYTES) return ""
            val iv = payload.copyOfRange(0, IV_LENGTH_BYTES)
            val cipherBytes = payload.copyOfRange(IV_LENGTH_BYTES, payload.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        } catch (_: Exception) {
            ""
        }
    }
}
