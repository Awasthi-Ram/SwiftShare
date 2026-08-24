package com.swiftshare.core.security

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.charset.StandardCharsets

class CryptoEngineTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val cryptoEngine = CryptoEngine()

    @Test
    fun testGenerateEphemeralKeyPair() {
        val keyPair = cryptoEngine.generateEphemeralKeyPair()
        assertNotNull(keyPair.public)
        assertNotNull(keyPair.private)
        assertEquals("EC", keyPair.public.algorithm)
    }

    @Test
    fun testEcdhKeyAgreementMatchesBothParties() {
        val partyA = cryptoEngine.generateEphemeralKeyPair()
        val partyB = cryptoEngine.generateEphemeralKeyPair()

        val sharedKeyA = cryptoEngine.deriveSharedKey(partyA.private, partyB.public.encoded)
        val sharedKeyB = cryptoEngine.deriveSharedKey(partyB.private, partyA.public.encoded)

        assertArrayEquals(sharedKeyA.encoded, sharedKeyB.encoded)
        assertEquals("AES", sharedKeyA.algorithm)
    }

    @Test
    fun testAesGcmEncryptionDecryptionRoundtrip() {
        val keyPairA = cryptoEngine.generateEphemeralKeyPair()
        val keyPairB = cryptoEngine.generateEphemeralKeyPair()
        val sessionKey = cryptoEngine.deriveSharedKey(keyPairA.private, keyPairB.public.encoded)

        val plaintext = "SwiftShare Top-Secret File Data — 100% Offline 🚀".toByteArray(StandardCharsets.UTF_8)
        val iv = cryptoEngine.generateRandomIV()

        val ciphertext = cryptoEngine.encrypt(plaintext, sessionKey, iv)
        assertFalse(plaintext.contentEquals(ciphertext))

        val decrypted = cryptoEngine.decrypt(ciphertext, sessionKey, iv)
        assertArrayEquals(plaintext, decrypted)
        assertEquals(String(plaintext), String(decrypted))
    }

    @Test
    fun testRandomIvLength() {
        val iv = cryptoEngine.generateRandomIV()
        assertEquals(12, iv.size) // 96-bit GCM IV
    }

    @Test
    fun testComputeFileSha256() {
        val testFile = tempFolder.newFile("sample.txt")
        testFile.writeText("SwiftShare Checksum Test", StandardCharsets.UTF_8)

        val hash = cryptoEngine.computeFileSha256(testFile)
        assertNotNull(hash)
        assertEquals(64, hash.length) // SHA-256 hex string is 64 chars
    }

    @Test
    fun testComputeFingerprint() {
        val keyPair = cryptoEngine.generateEphemeralKeyPair()
        val fingerprint = cryptoEngine.computeFingerprint(keyPair.public.encoded)
        assertNotNull(fingerprint)
        assertTrue(fingerprint.contains(":"))
    }
}
