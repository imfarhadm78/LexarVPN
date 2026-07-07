package com.lexar.vpn.crypto

import android.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import java.security.SecureRandom

/**
 * Native JNI bridge for AES-256-GCM encryption.
 * Falls back to Java implementation if native library is unavailable.
 */
class NativeCrypto {

    companion object {
        private const val GCM_IV_LENGTH = 12
        private const val GCM_TAG_LENGTH = 16
        private const val AES_KEY_LENGTH = 256
        private const val PBKDF2_ITERATIONS = 100_000
        private const val SALT_LENGTH = 16

        init {
            try {
                System.loadLibrary("lexarvpn-native")
            } catch (e: UnsatisfiedLinkError) {
                // Native library not available, using Java fallback
            }
        }

        private val secureRandom = SecureRandom()

        /**
         * Generate cryptographically secure random bytes.
         */
        fun generateRandomBytes(length: Int): ByteArray {
            return try {
                nativeGenerateRandomBytes(length) ?: ByteArray(length).also {
                    secureRandom.nextBytes(it)
                }
            } catch (e: Exception) {
                ByteArray(length).also { secureRandom.nextBytes(it) }
            }
        }

        /**
         * Generate a random salt for key derivation.
         */
        fun generateSalt(): ByteArray = generateRandomBytes(SALT_LENGTH)

        /**
         * Derive an AES key from a password using PBKDF2.
         */
        fun deriveKey(password: String, salt: ByteArray): ByteArray {
            return try {
                nativeDeriveKey(password, salt, AES_KEY_LENGTH / 8, PBKDF2_ITERATIONS)
                    ?: deriveKeyJava(password, salt)
            } catch (e: Exception) {
                deriveKeyJava(password, salt)
            }
        }

        /**
         * Encrypt data using AES-256-GCM.
         * Returns: Base64 encoded string containing IV + ciphertext + tag.
         */
        fun encrypt(plaintext: ByteArray, key: ByteArray, aad: ByteArray? = null): String {
            return try {
                val nativeResult = nativeEncrypt(plaintext, key, aad)
                if (nativeResult != null) {
                    Base64.encodeToString(nativeResult, Base64.NO_WRAP)
                } else {
                    encryptJava(plaintext, key, aad)
                }
            } catch (e: Exception) {
                encryptJava(plaintext, key, aad)
            }
        }

        /**
         * Decrypt data using AES-256-GCM.
         * Input: Base64 encoded string containing IV + ciphertext + tag.
         */
        fun decrypt(encrypted: String, key: ByteArray, aad: ByteArray? = null): ByteArray? {
            return try {
                val ciphertext = Base64.decode(encrypted, Base64.NO_WRAP)
                val nativeResult = nativeDecrypt(ciphertext, key, aad)
                if (nativeResult != null) {
                    nativeResult
                } else {
                    decryptJava(ciphertext, key, aad)
                }
            } catch (e: Exception) {
                decryptJava(Base64.decode(encrypted, Base64.NO_WRAP), key, aad)
            }
        }

        /**
         * Encrypt a WireGuard config string.
         */
        fun encryptConfig(config: String, password: String): ByteArray {
            val salt = generateSalt()
            val key = deriveKey(password, salt)
            val iv = generateRandomBytes(GCM_IV_LENGTH)

            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            val keySpec = SecretKeySpec(key, "AES")
            val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH * 8, iv)
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, gcmSpec)

            val ciphertext = cipher.doFinal(config.toByteArray(Charsets.UTF_8))

            // Combine: salt(16) + iv(12) + ciphertext
            val combined = ByteArray(salt.size + iv.size + ciphertext.size)
            System.arraycopy(salt, 0, combined, 0, salt.size)
            System.arraycopy(iv, 0, combined, salt.size, iv.size)
            System.arraycopy(ciphertext, 0, combined, salt.size + iv.size, ciphertext.size)

            return combined
        }

        /**
         * Decrypt a WireGuard config back to string.
         */
        fun decryptConfig(encryptedData: ByteArray, password: String): String? {
            return try {
                if (encryptedData.size < SALT_LENGTH + GCM_IV_LENGTH + GCM_TAG_LENGTH) {
                    return null
                }

                val salt = encryptedData.copyOfRange(0, SALT_LENGTH)
                val iv = encryptedData.copyOfRange(SALT_LENGTH, SALT_LENGTH + GCM_IV_LENGTH)
                val ciphertext = encryptedData.copyOfRange(
                    SALT_LENGTH + GCM_IV_LENGTH,
                    encryptedData.size
                )

                val key = deriveKey(password, salt)

                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                val keySpec = SecretKeySpec(key, "AES")
                val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH * 8, iv)
                cipher.init(Cipher.DECRYPT_MODE, keySpec, gcmSpec)

                val plaintext = cipher.doFinal(ciphertext)
                String(plaintext, Charsets.UTF_8)
            } catch (e: Exception) {
                null
            }
        }

        // Java fallback implementations
        private fun deriveKeyJava(password: String, salt: ByteArray): ByteArray {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, AES_KEY_LENGTH)
            val tmp = factory.generateSecret(spec)
            return tmp.encoded
        }

        private fun encryptJava(plaintext: ByteArray, key: ByteArray, aad: ByteArray?): String {
            val iv = generateRandomBytes(GCM_IV_LENGTH)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            val keySpec = SecretKeySpec(key, "AES")
            val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH * 8, iv)
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, gcmSpec)
            aad?.let { cipher.updateAAD(it) }
            val ciphertext = cipher.doFinal(plaintext)

            val combined = ByteArray(iv.size + ciphertext.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)

            return Base64.encodeToString(combined, Base64.NO_WRAP)
        }

        private fun decryptJava(data: ByteArray, key: ByteArray, aad: ByteArray?): ByteArray? {
            if (data.size < GCM_IV_LENGTH + GCM_TAG_LENGTH) return null

            val iv = data.copyOfRange(0, GCM_IV_LENGTH)
            val ciphertext = data.copyOfRange(GCM_IV_LENGTH, data.size)

            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            val keySpec = SecretKeySpec(key, "AES")
            val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH * 8, iv)
            cipher.init(Cipher.DECRYPT_MODE, keySpec, gcmSpec)
            aad?.let { cipher.updateAAD(it) }

            return cipher.doFinal(ciphertext)
        }

        // Native methods
        @JvmStatic
        private external fun nativeEncrypt(
            plaintext: ByteArray,
            key: ByteArray,
            aad: ByteArray?
        ): ByteArray?

        @JvmStatic
        private external fun nativeDecrypt(
            ciphertext: ByteArray,
            key: ByteArray,
            aad: ByteArray?
        ): ByteArray?

        @JvmStatic
        private external fun nativeGenerateRandomBytes(length: Int): ByteArray?

        @JvmStatic
        private external fun nativeDeriveKey(
            password: String,
            salt: ByteArray,
            keyLength: Int,
            iterations: Int
        ): ByteArray?
    }
}
