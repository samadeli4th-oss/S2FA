package com.s2fa.shared.totp

import com.s2fa.shared.model.HashAlgorithm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class OtpAuthUriParserTest {

    @Test
    fun parsesStandardGitHubUri() {
        val uri = "otpauth://totp/GitHub:adeli-dev?secret=JBSWY3DPEHPK3PXP&issuer=GitHub"
        val account = OtpAuthUriParser.parse(uri)
        assertNotNull(account)
        assertEquals("GitHub", account!!.issuer)
        assertEquals("adeli-dev", account.accountName)
        assertEquals("JBSWY3DPEHPK3PXP", account.secret)
        assertEquals(6, account.digits)
        assertEquals(30, account.periodSeconds)
        assertEquals(HashAlgorithm.SHA1, account.algorithm)
    }

    @Test
    fun parsesEncodedLabelAndCustomParams() {
        val uri = "otpauth://totp/Google%20Workspace:ali%40gmail.com?secret=krsxg5ctmvrxezlu&digits=8&period=60&algorithm=SHA256"
        val account = OtpAuthUriParser.parse(uri)
        assertNotNull(account)
        assertEquals("Google Workspace", account!!.issuer)
        assertEquals("ali@gmail.com", account.accountName)
        assertEquals("KRSXG5CTMVRXEZLU", account.secret)
        assertEquals(8, account.digits)
        assertEquals(60, account.periodSeconds)
        assertEquals(HashAlgorithm.SHA256, account.algorithm)
    }

    @Test
    fun rejectsHotpAndInvalidSecrets() {
        assertNull(OtpAuthUriParser.parse("otpauth://hotp/Test:user?secret=JBSWY3DPEHPK3PXP&counter=1"))
        assertNull(OtpAuthUriParser.parse("otpauth://totp/Test:user?issuer=Test"))
        assertNull(OtpAuthUriParser.parse("otpauth://totp/Test:user?secret=NOT_BASE32_189"))
        assertNull(OtpAuthUriParser.parse("https://example.com"))
    }
}
