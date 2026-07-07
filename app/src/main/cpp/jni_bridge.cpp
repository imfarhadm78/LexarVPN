#include <jni.h>
#include <string>
#include <vector>
#include "native_crypto.cpp"

extern "C" {

JNIEXPORT jbyteArray JNICALL
Java_com_lexar_vpn_crypto_NativeCrypto_nativeEncrypt(
    JNIEnv* env,
    jobject /* this */,
    jbyteArray plaintext,
    jbyteArray key,
    jbyteArray aad
) {
    // Get input data
    jsize plaintextLen = env->GetArrayLength(plaintext);
    jsize keyLen = env->GetArrayLength(key);

    jbyte* plaintextBytes = env->GetByteArrayElements(plaintext, nullptr);
    jbyte* keyBytes = env->GetByteArrayElements(key, nullptr);

    const unsigned char* aadBytes = nullptr;
    jsize aadLen = 0;
    if (aad != nullptr) {
        aadLen = env->GetArrayLength(aad);
        aadBytes = reinterpret_cast<const unsigned char*>(env->GetByteArrayElements(aad, nullptr));
    }

    // Encrypt
    std::vector<unsigned char> result = NativeCrypto::encrypt(
        reinterpret_cast<const unsigned char*>(plaintextBytes), plaintextLen,
        reinterpret_cast<const unsigned char*>(keyBytes), keyLen,
        aadBytes, aadLen
    );

    // Release input arrays
    env->ReleaseByteArrayElements(plaintext, plaintextBytes, JNI_ABORT);
    env->ReleaseByteArrayElements(key, keyBytes, JNI_ABORT);
    if (aad != nullptr) {
        env->ReleaseByteArrayElements(aad, const_cast<jbyte*>(aadBytes), JNI_ABORT);
    }

    if (result.empty()) {
        return nullptr;
    }

    // Create output byte array
    jbyteArray output = env->NewByteArray(static_cast<jsize>(result.size()));
    env->SetByteArrayRegion(output, 0, static_cast<jsize>(result.size()),
        reinterpret_cast<const jbyte*>(result.data()));

    return output;
}

JNIEXPORT jbyteArray JNICALL
Java_com_lexar_vpn_crypto_NativeCrypto_nativeDecrypt(
    JNIEnv* env,
    jobject /* this */,
    jbyteArray ciphertext,
    jbyteArray key,
    jbyteArray aad
) {
    // Get input data
    jsize ciphertextLen = env->GetArrayLength(ciphertext);
    jsize keyLen = env->GetArrayLength(key);

    jbyte* ciphertextBytes = env->GetByteArrayElements(ciphertext, nullptr);
    jbyte* keyBytes = env->GetByteArrayElements(key, nullptr);

    const unsigned char* aadBytes = nullptr;
    jsize aadLen = 0;
    if (aad != nullptr) {
        aadLen = env->GetArrayLength(aad);
        aadBytes = reinterpret_cast<const unsigned char*>(env->GetByteArrayElements(aad, nullptr));
    }

    // Decrypt
    std::vector<unsigned char> result = NativeCrypto::decrypt(
        reinterpret_cast<const unsigned char*>(ciphertextBytes), ciphertextLen,
        reinterpret_cast<const unsigned char*>(keyBytes), keyLen,
        aadBytes, aadLen
    );

    // Release input arrays
    env->ReleaseByteArrayElements(ciphertext, ciphertextBytes, JNI_ABORT);
    env->ReleaseByteArrayElements(key, keyBytes, JNI_ABORT);
    if (aad != nullptr) {
        env->ReleaseByteArrayElements(aad, const_cast<jbyte*>(aadBytes), JNI_ABORT);
    }

    if (result.empty()) {
        return nullptr;
    }

    // Create output byte array
    jbyteArray output = env->NewByteArray(static_cast<jsize>(result.size()));
    env->SetByteArrayRegion(output, 0, static_cast<jsize>(result.size()),
        reinterpret_cast<const jbyte*>(result.data()));

    return output;
}

JNIEXPORT jbyteArray JNICALL
Java_com_lexar_vpn_crypto_NativeCrypto_nativeGenerateRandomBytes(
    JNIEnv* env,
    jobject /* this */,
    jint length
) {
    std::vector<unsigned char> buffer(length);
    if (!NativeCrypto::generateRandomBytes(buffer.data(), length)) {
        return nullptr;
    }

    jbyteArray output = env->NewByteArray(length);
    env->SetByteArrayRegion(output, 0, length,
        reinterpret_cast<const jbyte*>(buffer.data()));

    return output;
}

JNIEXPORT jbyteArray JNICALL
Java_com_lexar_vpn_crypto_NativeCrypto_nativeDeriveKey(
    JNIEnv* env,
    jobject /* this */,
    jstring password,
    jbyteArray salt,
    jint keyLength,
    jint iterations
) {
    const char* passwordChars = env->GetStringUTFChars(password, nullptr);
    jsize passwordLen = env->GetStringUTFLength(password);
    jsize saltLen = env->GetArrayLength(salt);
    jbyte* saltBytes = env->GetByteArrayElements(salt, nullptr);

    std::vector<unsigned char> key(keyLength);

    bool success = NativeCrypto::deriveKey(
        passwordChars, passwordLen,
        reinterpret_cast<const unsigned char*>(saltBytes), saltLen,
        key.data(), keyLength,
        iterations
    );

    env->ReleaseStringUTFChars(password, passwordChars);
    env->ReleaseByteArrayElements(salt, saltBytes, JNI_ABORT);

    if (!success) {
        return nullptr;
    }

    jbyteArray output = env->NewByteArray(keyLength);
    env->SetByteArrayRegion(output, 0, keyLength,
        reinterpret_cast<const jbyte*>(key.data()));

    return output;
}

} // extern "C"
