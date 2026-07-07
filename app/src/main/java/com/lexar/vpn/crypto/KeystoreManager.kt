package com.lexar.vpn.crypto

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import java.security.SecureRandom

/**
 * Manages encryption keys using Android Keystore.
 * Keys are hardware-backed when available (TEE/StrongBox).
 */
class KeystoreManager {

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "lexar_vpn_config_key"
        private const val KEYSTORE_TYPE = "PKCS12"
        private const val PBKDF2_ITERATIONS = 100_000
        private const val AES_KEY_LENGTH = 256
    }

    /**
     * Get or create the master encryption key from Android Keystore.
     */
    fun getOrCreateMasterKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }

        // Check if key already exists
        keyStore.getEntry(KEY_ALIAS, null)?.let { entry ->
            return (entry as KeyStore.SecretKeyEntry).secretKey
        }

        // Generate new key
        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            KEYSTORE_PROVIDER
        )

        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(AES_KEY_LENGTH)
            .setUserAuthenticationRequired(false)
            .setRandomizedEncryptionRequired(true)
            .build()

        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    /**
     * Derive a config-specific key from the master key.
     * This adds an additional layer: each config has its own derived key.
     */
    fun deriveConfigKey(masterKey: SecretKey, configId: String): ByteArray {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(
            configId.toCharArray(),
            masterKey.encoded,
            PBKDF2_ITERATIONS,
            AES_KEY_LENGTH
        )
        val tmp = factory.generateSecret(spec)
        return tmp.encoded
    }

    /**
     * Delete the master key from Keystore.
     */
    fun deleteMasterKey() {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        keyStore.deleteEntry(KEY_ALIAS)
    }

    /**
     * Check if a master key exists.
     */
    fun hasMasterKey(): Boolean {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        return keyStore.containsAlias(KEY_ALIAS)
    }

    /**
     * Generate a device-bound password for config encryption.
     * Uses a combination of device-specific data and Keystore.
     */
    fun generateDevicePassword(): String {
        val masterKey = getOrCreateMasterKey()
        val random = SecureRandom()
        val nonce = ByteArray(32).also { random.nextBytes(it) }

        // Combine master key with random nonce
        val combined = ByteArray(masterKey.encoded.size + nonce.size)
        System.arraycopy(masterKey.encoded, 0, combined, 0, masterKey.encoded.size)
        System.arraycopy(nonce, 0, combined, masterKey.encoded.size, nonce.size)

        return combined.joinToString("") { "%02x".format(it) }
    }
}
