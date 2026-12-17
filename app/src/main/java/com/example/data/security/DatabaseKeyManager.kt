package com.example.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class SecurityStatus(
    val isEncrypted: Boolean,
    val cipherSpec: String,
    val keyProtection: String,
    val isKeyInitialized: Boolean,
    val offlineOnly: Boolean
)

/**
 * Manages the SQLCipher database passphrase using an AES-256-GCM master key
 * stored inside the Android Keystore system.
 */
class DatabaseKeyManager(private val context: Context) {

    fun getOrCreatePassphrase(): ByteArray {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val encodedCiphertext = prefs.getString(KEY_WRAPPED_PASSPHRASE, null)
        val encodedIv = prefs.getString(KEY_WRAPPED_IV, null)

        return if (encodedCiphertext != null && encodedIv != null) {
            val ciphertext = Base64.decode(encodedCiphertext, Base64.NO_WRAP)
            val iv = Base64.decode(encodedIv, Base64.NO_WRAP)
            decryptPassphrase(ciphertext, iv)
        } else {
            val rawPassphrase = ByteArray(PASSPHRASE_LENGTH_BYTES)
            SecureRandom().nextBytes(rawPassphrase)
            val (ciphertext, iv) = encryptPassphrase(rawPassphrase)
            prefs.edit()
                .putString(KEY_WRAPPED_PASSPHRASE, Base64.encodeToString(ciphertext, Base64.NO_WRAP))
                .putString(KEY_WRAPPED_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                .apply()
            rawPassphrase
        }
    }

    fun getSecurityStatus(): SecurityStatus {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val hasWrappedKey = prefs.contains(KEY_WRAPPED_PASSPHRASE) && prefs.contains(KEY_WRAPPED_IV)
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val hasMasterKey = keyStore.containsAlias(MASTER_KEY_ALIAS)

        return SecurityStatus(
            isEncrypted = true,
            cipherSpec = "SQLCipher 4 (AES-256-CBC + HMAC-SHA512)",
            keyProtection = "Android Keystore (AES-256-GCM Key Wrap)",
            isKeyInitialized = hasWrappedKey && hasMasterKey,
            offlineOnly = true
        )
    }

    private fun getOrCreateMasterKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existingEntry = keyStore.getEntry(MASTER_KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existingEntry != null) {
            return existingEntry.secretKey
        }

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            MASTER_KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun encryptPassphrase(plainPassphrase: ByteArray): Pair<ByteArray, ByteArray> {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateMasterKey())
        val ciphertext = cipher.doFinal(plainPassphrase)
        return ciphertext to cipher.iv
    }

    private fun decryptPassphrase(ciphertext: ByteArray, iv: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val spec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateMasterKey(), spec)
        return cipher.doFinal(ciphertext)
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val MASTER_KEY_ALIAS = "vault_ledger_db_master_key"
        private const val PREFS_NAME = "vault_keystore_prefs"
        private const val KEY_WRAPPED_PASSPHRASE = "wrapped_db_passphrase"
        private const val KEY_WRAPPED_IV = "wrapped_db_iv"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH_BITS = 128
        private const val PASSPHRASE_LENGTH_BYTES = 32
    }
}
