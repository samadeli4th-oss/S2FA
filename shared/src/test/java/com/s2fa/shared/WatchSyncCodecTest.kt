package com.s2fa.shared.sync

import com.s2fa.shared.model.HashAlgorithm
import com.s2fa.shared.model.TotpAccount
import org.junit.Assert.assertEquals
import org.junit.Test

class WatchSyncCodecTest {

    @Test
    fun roundTripPreservesOrderAndSpecialCharacters() {
        val input = listOf(
            TotpAccount(
                id = "id-1",
                issuer = "Google \"Work\"",
                accountName = "ali\\dev@gmail.com",
                secret = "JBSWY3DPEHPK3PXP",
                digits = 6,
                periodSeconds = 30,
                algorithm = HashAlgorithm.SHA1,
                colorHex = 0xFF4285F4L
            ),
            TotpAccount(
                id = "id-2",
                issuer = "Cloudflare",
                accountName = "admin@s2fa.dev",
                secret = "KRSXG5CTMVRXEZLU",
                digits = 8,
                periodSeconds = 60,
                algorithm = HashAlgorithm.SHA256,
                colorHex = 0xFFF38020L
            )
        )

        val encoded = WatchSyncCodec.encodeAccounts(input)
        val decoded = WatchSyncCodec.decodeAccounts(encoded)

        assertEquals(input, decoded)
    }

    @Test
    fun decodesEmptyListSafely() {
        assertEquals(emptyList<TotpAccount>(), WatchSyncCodec.decodeAccounts("[]"))
        assertEquals(emptyList<TotpAccount>(), WatchSyncCodec.decodeAccounts(""))
    }
}
