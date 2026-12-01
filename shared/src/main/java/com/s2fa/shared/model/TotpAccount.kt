package com.s2fa.shared.model

enum class HashAlgorithm(val hmacName: String) {
    SHA1("HmacSHA1"),
    SHA256("HmacSHA256"),
    SHA512("HmacSHA512");

    companion object {
        fun fromRaw(raw: String?): HashAlgorithm {
            return when (raw?.trim()?.uppercase()) {
                "SHA256", "HMACSHA256" -> SHA256
                "SHA512", "HMACSHA512" -> SHA512
                else -> SHA1
            }
        }
    }
}

data class TotpAccount(
    val id: String,
    val issuer: String,
    val accountName: String,
    val secret: String,
    val digits: Int = 6,
    val periodSeconds: Int = 30,
    val algorithm: HashAlgorithm = HashAlgorithm.SHA1,
    val colorHex: Long = 0xFF4285F4
)
