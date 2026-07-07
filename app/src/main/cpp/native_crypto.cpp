#include <jni.h>
#include <string>
#include <vector>
#include <cstring>
#include <openssl/evp.h>
#include <openssl/rand.h>
#include <openssl/err.h>

class NativeCrypto {
public:
    // Generate random bytes
    static bool generateRandomBytes(unsigned char* buffer, int length) {
        return RAND_bytes(buffer, length) == 1;
    }

    // AES-256-GCM encrypt
    // Returns: nonce(12) + ciphertext + tag(16)
    static std::vector<unsigned char> encrypt(
        const unsigned char* plaintext, int plaintextLen,
        const unsigned char* key, int keyLen,
        const unsigned char* aad, int aadLen
    ) {
        EVP_CIPHER_CTX* ctx = EVP_CIPHER_CTX_new();
        if (!ctx) return {};

        // Output buffer: nonce(12) + ciphertext + tag(16)
        std::vector<unsigned char> output(12 + plaintextLen + 16);
        unsigned char nonce[12];
        int ciphertextLen = 0;
        int tagLen = 0;

        // Generate random nonce
        if (!RAND_bytes(nonce, 12)) {
            EVP_CIPHER_CTX_free(ctx);
            return {};
        }

        // Copy nonce to output
        memcpy(output.data(), nonce, 12);

        // Initialize encryption
        if (EVP_EncryptInit_ex(ctx, EVP_aes_256_gcm(), nullptr, nullptr, nullptr) != 1) {
            EVP_CIPHER_CTX_free(ctx);
            return {};
        }

        // Set nonce length
        if (EVP_CIPHER_CTX_ctrl(ctx, EVP_CTRL_GCM_SET_IVLEN, 12, nullptr) != 1) {
            EVP_CIPHER_CTX_free(ctx);
            return {};
        }

        // Set key and IV
        if (EVP_EncryptInit_ex(ctx, nullptr, nullptr, key, nonce) != 1) {
            EVP_CIPHER_CTX_free(ctx);
            return {};
        }

        // Add AAD if present
        if (aad && aadLen > 0) {
            if (EVP_EncryptUpdate(ctx, nullptr, &tagLen, aad, aadLen) != 1) {
                EVP_CIPHER_CTX_free(ctx);
                return {};
            }
        }

        // Encrypt
        if (EVP_EncryptUpdate(ctx, output.data() + 12, &ciphertextLen, plaintext, plaintextLen) != 1) {
            EVP_CIPHER_CTX_free(ctx);
            return {};
        }

        // Finalize
        int finalLen = 0;
        if (EVP_EncryptFinal_ex(ctx, output.data() + 12 + ciphertextLen, &finalLen) != 1) {
            EVP_CIPHER_CTX_free(ctx);
            return {};
        }
        ciphertextLen += finalLen;

        // Get tag
        if (EVP_CIPHER_CTX_ctrl(ctx, EVP_CTRL_GCM_GET_TAG, 16, output.data() + 12 + ciphertextLen) != 1) {
            EVP_CIPHER_CTX_free(ctx);
            return {};
        }

        EVP_CIPHER_CTX_free(ctx);

        // Resize output to actual size
        output.resize(12 + ciphertextLen + 16);
        return output;
    }

    // AES-256-GCM decrypt
    // Input: nonce(12) + ciphertext + tag(16)
    static std::vector<unsigned char> decrypt(
        const unsigned char* ciphertext, int ciphertextLen,
        const unsigned char* key, int keyLen,
        const unsigned char* aad, int aadLen
    ) {
        if (ciphertextLen < 28) return {}; // 12 (nonce) + 16 (tag) minimum

        EVP_CIPHER_CTX* ctx = EVP_CIPHER_CTX_new();
        if (!ctx) return {};

        const unsigned char* nonce = ciphertext;
        const unsigned char* encData = ciphertext + 12;
        int encLen = ciphertextLen - 12 - 16;
        const unsigned char* tag = ciphertext + 12 + encLen;

        std::vector<unsigned char> output(encLen);
        int plaintextLen = 0;

        // Initialize decryption
        if (EVP_DecryptInit_ex(ctx, EVP_aes_256_gcm(), nullptr, nullptr, nullptr) != 1) {
            EVP_CIPHER_CTX_free(ctx);
            return {};
        }

        // Set nonce length
        if (EVP_CIPHER_CTX_ctrl(ctx, EVP_CTRL_GCM_SET_IVLEN, 12, nullptr) != 1) {
            EVP_CIPHER_CTX_free(ctx);
            return {};
        }

        // Set key and IV
        if (EVP_DecryptInit_ex(ctx, nullptr, nullptr, key, nonce) != 1) {
            EVP_CIPHER_CTX_free(ctx);
            return {};
        }

        // Add AAD if present
        int aadOutLen = 0;
        if (aad && aadLen > 0) {
            if (EVP_DecryptUpdate(ctx, nullptr, &aadOutLen, aad, aadLen) != 1) {
                EVP_CIPHER_CTX_free(ctx);
                return {};
            }
        }

        // Decrypt
        if (EVP_DecryptUpdate(ctx, output.data(), &plaintextLen, encData, encLen) != 1) {
            EVP_CIPHER_CTX_free(ctx);
            return {};
        }

        // Set expected tag
        if (EVP_CIPHER_CTX_ctrl(ctx, EVP_CTRL_GCM_SET_TAG, 16, (void*)tag) != 1) {
            EVP_CIPHER_CTX_free(ctx);
            return {};
        }

        // Finalize (verifies tag)
        int finalLen = 0;
        if (EVP_DecryptFinal_ex(ctx, output.data() + plaintextLen, &finalLen) != 1) {
            EVP_CIPHER_CTX_free(ctx);
            return {};
        }
        plaintextLen += finalLen;

        EVP_CIPHER_CTX_free(ctx);

        output.resize(plaintextLen);
        return output;
    }

    // Derive key from password using PBKDF2
    static bool deriveKey(
        const char* password, int passwordLen,
        const unsigned char* salt, int saltLen,
        unsigned char* key, int keyLen,
        int iterations
    ) {
        return PKCS5_PBKDF2_HMAC(
            password, passwordLen,
            salt, saltLen,
            iterations,
            EVP_sha256(),
            keyLen,
            key
        ) == 1;
    }
};
