package com.s2fa.shared.totp

import com.s2fa.shared.model.HashAlgorithm
import com.s2fa.shared.model.TotpAccount
import java.nio.ByteBuffer
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.pow

/**
 * RFC 6238 Time-Based One-Time Password generator.
 */
object TotpGenerator {

    fun generateCode(
        account: TotpAccount,
        timeMillis: Long = System.currentTimeMillis()
    ): String {
        return generateCode(
            secret = account.secret,
            timeMillis = timeMillis,
            periodSeconds = account.periodSeconds,
            digits = account.digits,
            algorithm = account.algorithm
        )
    }

    fun generateCode(
        secret: String,
        timeMillis: Long = System.currentTimeMillis(),
        periodSeconds: Int = 30,
        digits: Int = 6,
        algorithm: HashAlgorithm = HashAlgorithm.SHA1
    ): String {
        val safePeriod = periodSeconds.coerceAtLeast(1)
        val safeDigits = digits.coerceIn(4, 10)
        val keyBytes = runCatching { Base32.decode(secret) }.getOrNull()
        if (keyBytes == null || keyBytes.isEmpty()) {
            return "-".repeat(safeDigits)
        }

        val counter = Math.floorDiv(timeMillis, safePeriod * 1000L)
        val counterBytes = ByteBuffer.allocate(8).putLong(counter).array()

        val mac = Mac.getInstance(algorithm.hmacName)
        mac.init(SecretKeySpec(keyBytes, algorithm.hmacName))
        val hash = mac.doFinal(counterBytes)

        val offset = hash[hash.size - 1].toInt() and 0x0F
        val binary =
            ((hash[offset].toInt() and 0x7F) shl 24) or
                ((hash[offset + 1].toInt() and 0xFF) shl 16) or
                ((hash[offset + 2].toInt() and 0xFF) shl 8) or
                (hash[offset + 3].toInt() and 0xFF)

        val mod = 10.0.pow(safeDigits).toLong()
        val otp = (binary.toLong() % mod).toString()
        return otp.padStart(safeDigits, '0')
    }

    fun formatCode(code: String): String {
        return when (code.length) {
            6 -> "${code.substring(0, 3)} ${code.substring(3)}"
            8 -> "${code.substring(0, 4)} ${code.substring(4)}"
            else -> code
        }
    }

    fun remainingMillis(
        periodSeconds: Int = 30,
        timeMillis: Long = System.currentTimeMillis()
    ): Long {
        val periodMs = periodSeconds.coerceAtLeast(1) * 1000L
        val elapsed = Math.floorMod(timeMillis, periodMs)
        return periodMs - elapsed
    }

    fun remainingSeconds(
        periodSeconds: Int = 30,
        timeMillis: Long = System.currentTimeMillis()
    ): Int {
        val remMs = remainingMillis(periodSeconds, timeMillis)
        return ((remMs + 999L) / 1000L).toInt()
    }

    fun progressFraction(
        periodSeconds: Int = 30,
        timeMillis: Long = System.currentTimeMillis()
    ): Float {
        val periodMs = periodSeconds.coerceAtLeast(1) * 1000L
        val remMs = remainingMillis(periodSeconds, timeMillis)
        return (remMs.toFloat() / periodMs.toFloat()).coerceIn(0f, 1f)
    }
}
