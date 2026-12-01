package com.s2fa.shared.totp

import com.s2fa.shared.model.HashAlgorithm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets

class TotpGeneratorTest {

    private val rfcSecret20 = Base32.encode("12345678901234567890".toByteArray(StandardCharsets.US_ASCII))
    private val rfcSecret32 = Base32.encode("12345678901234567890123456789012".toByteArray(StandardCharsets.US_ASCII))
    private val rfcSecret64 = Base32.encode(
        "1234567890123456789012345678901234567890123456789012345678901234".toByteArray(StandardCharsets.US_ASCII)
    )

    @Test
    fun rfc6238_sha1_vectorsMatch() {
        assertEquals("94287082", TotpGenerator.generateCode(rfcSecret20, 59_000L, 30, 8, HashAlgorithm.SHA1))
        assertEquals("07081804", TotpGenerator.generateCode(rfcSecret20, 1111111109_000L, 30, 8, HashAlgorithm.SHA1))
        assertEquals("89005924", TotpGenerator.generateCode(rfcSecret20, 1234567890_000L, 30, 8, HashAlgorithm.SHA1))
        assertEquals("69279037", TotpGenerator.generateCode(rfcSecret20, 2000000000_000L, 30, 8, HashAlgorithm.SHA1))
        assertEquals("65353130", TotpGenerator.generateCode(rfcSecret20, 20000000000_000L, 30, 8, HashAlgorithm.SHA1))
    }

    @Test
    fun rfc6238_sha256_vectorsMatch() {
        assertEquals("46119246", TotpGenerator.generateCode(rfcSecret32, 59_000L, 30, 8, HashAlgorithm.SHA256))
        assertEquals("68084774", TotpGenerator.generateCode(rfcSecret32, 1111111109_000L, 30, 8, HashAlgorithm.SHA256))
        assertEquals("91819424", TotpGenerator.generateCode(rfcSecret32, 1234567890_000L, 30, 8, HashAlgorithm.SHA256))
    }

    @Test
    fun rfc6238_sha512_vectorsMatch() {
        assertEquals("90693936", TotpGenerator.generateCode(rfcSecret64, 59_000L, 30, 8, HashAlgorithm.SHA512))
        assertEquals("25091201", TotpGenerator.generateCode(rfcSecret64, 1111111109_000L, 30, 8, HashAlgorithm.SHA512))
        assertEquals("93441116", TotpGenerator.generateCode(rfcSecret64, 1234567890_000L, 30, 8, HashAlgorithm.SHA512))
    }

    @Test
    fun formatCode_spacesSixAndEightDigitCodes() {
        assertEquals("482 917", TotpGenerator.formatCode("482917"))
        assertEquals("1234 5678", TotpGenerator.formatCode("12345678"))
    }

    @Test
    fun remainingSeconds_calculatesWindowBounds() {
        assertEquals(30, TotpGenerator.remainingSeconds(30, 0L))
        assertEquals(1, TotpGenerator.remainingSeconds(30, 29_500L))
        assertEquals(30, TotpGenerator.remainingSeconds(30, 30_000L))
    }

    @Test
    fun base32_validationAndNormalization() {
        assertTrue(Base32.isValid("jbsw y3dp-ehpk 3pxp=="))
        assertEquals("JBSWY3DPEHPK3PXP", Base32.normalize("jbsw y3dp-ehpk 3pxp=="))
        assertFalse(Base32.isValid(""))
        assertFalse(Base32.isValid("1890INVALID!"))
    }
}
