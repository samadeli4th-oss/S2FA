package com.s2fa.shared.totp

import java.io.ByteArrayOutputStream
import java.util.Locale

/**
 * RFC 4648 Base32 decoder and validator for TOTP secret keys.
 */
object Base32 {
    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"

    fun normalize(secret: String): String {
        return secret
            .uppercase(Locale.US)
            .replace(" ", "")
            .replace("-", "")
            .trimEnd('=')
    }

    fun isValid(secret: String): Boolean {
        val clean = normalize(secret)
        if (clean.isEmpty()) return false
        return clean.all { ALPHABET.indexOf(it) >= 0 } && decode(clean).isNotEmpty()
    }

    fun decode(secret: String): ByteArray {
        val clean = normalize(secret)
        if (clean.isEmpty()) return ByteArray(0)

        val out = ByteArrayOutputStream(clean.length * 5 / 8)
        var buffer = 0
        var bitsLeft = 0

        for (ch in clean) {
            val idx = ALPHABET.indexOf(ch)
            require(idx >= 0) { "Invalid Base32 character: $ch" }
            buffer = (buffer shl 5) or idx
            bitsLeft += 5
            if (bitsLeft >= 8) {
                out.write((buffer ushr (bitsLeft - 8)) and 0xFF)
                bitsLeft -= 8
            }
        }
        return out.toByteArray()
    }

    fun encode(data: ByteArray): String {
        if (data.isEmpty()) return ""
        val sb = StringBuilder((data.size * 8 + 4) / 5)
        var buffer = 0
        var bitsLeft = 0
        for (b in data) {
            buffer = (buffer shl 8) or (b.toInt() and 0xFF)
            bitsLeft += 8
            while (bitsLeft >= 5) {
                val index = (buffer ushr (bitsLeft - 5)) and 0x1F
                sb.append(ALPHABET[index])
                bitsLeft -= 5
            }
        }
        if (bitsLeft > 0) {
            val index = (buffer shl (5 - bitsLeft)) and 0x1F
            sb.append(ALPHABET[index])
        }
        return sb.toString()
    }
}
