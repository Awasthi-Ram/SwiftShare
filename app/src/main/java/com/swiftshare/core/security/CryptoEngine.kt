package com.swiftshare.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.swiftshare.core.network.TransferConfig
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.spec.ECGenParameterSpec
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * End-to-End Encryption Engine for SwiftShare
 *
 * Implements:
 * 1. ECDH (Elliptic Curve Diffie-Hellman) on Curve25519/secp256r1 for ephemeral session key agreement.
 * 2. AES-256-GCM authenticated encryption for chunk-level and stream-level confidentiality and integrity.
 * 3. Android Keystore persistent key management for trusted devices.
 * 4. SHA-256 streaming file checksumming.
 */
class CryptoEngine {

    private val secureRandom = SecureRandom()

    // ─── Key Pair Generation (ECDH) ──────────────────────────────
    fun generateEphemeralKeyPair(): KeyPair {
        val keyPairGenerator = KeyPairGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_EC
        )
        keyPairGenerator.initialize(ECGenParameterSpec("secp256r1"), secureRandom)
        return keyPairGenerator.generateKeyPair()
    }

    /**
     * Compute shared AES-256 secret key from our private key + peer's public key
     */
    fun deriveSharedKey(ourPrivateKey: PrivateKey, peerPublicKeyBytes: ByteArray): SecretKey {
        val keyFactory = KeyFactory.getInstance(KeyProperties.KEY_ALGORITHM_EC)
        val peerPublicKey = keyFactory.generatePublic(X509EncodedKeySpec(peerPublicKeyBytes))

        val keyAgreement = KeyAgreement.getInstance("ECDH")
        keyAgreement.init(ourPrivateKey)
        keyAgreement.doPhase(peerPublicKey, true)

        val rawSharedSecret = keyAgreement.generateSecret()

        // Derive 256-bit AES key using SHA-256 KDF
        val sha256 = MessageDigest.getInstance("SHA-256")
        val derivedKeyBytes = sha256.digest(rawSharedSecret)

        return SecretKeySpec(derivedKeyBytes, "AES")
    }

    // ─── AES-256-GCM Encryption / Decryption ─────────────────────
    fun generateRandomIV(): ByteArray {
        val iv = ByteArray(TransferConfig.GCM_IV_SIZE)
        secureRandom.nextBytes(iv)
        return iv
    }

    fun encrypt(plainData: ByteArray, key: SecretKey, iv: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TransferConfig.ENCRYPTION_ALGO)
        val spec = GCMParameterSpec(TransferConfig.GCM_TAG_BITS, iv)
        cipher.init(Cipher.ENCRYPT_MODE, key, spec)
        return cipher.doFinal(plainData)
    }

    fun decrypt(encryptedData: ByteArray, key: SecretKey, iv: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TransferConfig.ENCRYPTION_ALGO)
        val spec = GCMParameterSpec(TransferConfig.GCM_TAG_BITS, iv)
        cipher.init(Cipher.DECRYPT_MODE, key, spec)
        return cipher.doFinal(encryptedData)
    }

    // ─── DirectByteBuffer GCM for Zero-Copy / Pipelined ──────────
    fun encryptDirect(
        inputBuffer: ByteBuffer,
        outputBuffer: ByteBuffer,
        key: SecretKey,
        iv: ByteArray
    ) {
        val cipher = Cipher.getInstance(TransferConfig.ENCRYPTION_ALGO)
        val spec = GCMParameterSpec(TransferConfig.GCM_TAG_BITS, iv)
        cipher.init(Cipher.ENCRYPT_MODE, key, spec)
        cipher.doFinal(inputBuffer, outputBuffer)
    }

    fun decryptDirect(
        inputBuffer: ByteBuffer,
        outputBuffer: ByteBuffer,
        key: SecretKey,
        iv: ByteArray
    ) {
        val cipher = Cipher.getInstance(TransferConfig.ENCRYPTION_ALGO)
        val spec = GCMParameterSpec(TransferConfig.GCM_TAG_BITS, iv)
        cipher.init(Cipher.DECRYPT_MODE, key, spec)
        cipher.doFinal(inputBuffer, outputBuffer)
    }

    // ─── Checksumming ───────────────────────────────────────────
    fun computeFileSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(64 * 1024)
        FileInputStream(file).use { fis ->
            var bytesRead: Int
            while (fis.read(buffer).also { bytesRead = it } != -1) {
                digest.update(buffer, 0, bytesRead)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun computeFingerprint(publicKeyBytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hash = digest.digest(publicKeyBytes)
        return hash.take(8).joinToString(":") { "%02X".format(it) }
    }
}
