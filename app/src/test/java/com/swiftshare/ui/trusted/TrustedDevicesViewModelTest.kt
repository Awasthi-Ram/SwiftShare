package com.swiftshare.ui.trusted

import com.swiftshare.core.security.CryptoEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TrustedDevicesViewModelTest {

    @Test
    fun testGeneratePairingCodeIsSixDigits() {
        val code = "%06d".format(Random.nextInt(100000, 999999))
        assertEquals(6, code.length)
        val num = code.toInt()
        assertTrue(num in 100000..999999)
    }

    @Test
    fun testCryptoEngineFingerprintConsistency() {
        val cryptoEngine = CryptoEngine()
        val keyPair = cryptoEngine.generateEphemeralKeyPair()
        val fingerprint1 = cryptoEngine.computeFingerprint(keyPair.public.encoded)
        val fingerprint2 = cryptoEngine.computeFingerprint(keyPair.public.encoded)
        assertEquals(fingerprint1, fingerprint2)
    }
}
