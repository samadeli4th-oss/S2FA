package com.s2fa.shared.totp

import com.s2fa.shared.model.HashAlgorithm
import com.s2fa.shared.model.TotpAccount
import com.s2fa.shared.theme.S2faThemeTokens
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.UUID

/**
 * Parses standard otpauth://totp/... URIs into [TotpAccount] instances.
 */
object OtpAuthUriParser {

    fun parse(rawUri: String): TotpAccount? {
        val trimmed = rawUri.trim()
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        if (!uri.scheme.equals("otpauth", ignoreCase = true)) return null
        if (!uri.host.equals("totp", ignoreCase = true)) return null

        val params = parseQueryParams(uri.rawQuery ?: return null)
        val rawSecret = params["secret"] ?: return null
        val normalizedSecret = Base32.normalize(rawSecret)
        if (!Base32.isValid(normalizedSecret)) return null

        val rawPath = uri.rawPath?.removePrefix("/").orEmpty()
        val decodedLabel = urlDecode(rawPath)
        val colonIdx = decodedLabel.indexOf(':')

        val labelIssuer = if (colonIdx > 0) decodedLabel.substring(0, colonIdx).trim() else ""
        val labelAccount = if (colonIdx >= 0) decodedLabel.substring(colonIdx + 1).trim() else decodedLabel.trim()

        val paramIssuer = params["issuer"]?.let(::urlDecode)?.trim().orEmpty()
        val issuer = paramIssuer.ifEmpty { labelIssuer }.ifEmpty { "Account" }
        val accountName = labelAccount.ifEmpty { issuer }

        val digits = params["digits"]?.toIntOrNull()?.takeIf { it in listOf(6, 7, 8) } ?: 6
        val period = params["period"]?.toIntOrNull()?.takeIf { it in 10..120 } ?: 30
        val algorithm = HashAlgorithm.fromRaw(params["algorithm"])

        return TotpAccount(
            id = UUID.randomUUID().toString(),
            issuer = issuer,
            accountName = accountName,
            secret = normalizedSecret,
            digits = digits,
            periodSeconds = period,
            algorithm = algorithm,
            colorHex = S2faThemeTokens.pickAccountColor(issuer)
        )
    }

    private fun parseQueryParams(rawQuery: String): Map<String, String> {
        if (rawQuery.isBlank()) return emptyMap()
        val result = LinkedHashMap<String, String>()
        for (pair in rawQuery.split('&')) {
            val eqIdx = pair.indexOf('=')
            if (eqIdx > 0) {
                val key = urlDecode(pair.substring(0, eqIdx)).lowercase()
                val value = pair.substring(eqIdx + 1)
                result[key] = value
            }
        }
        return result
    }

    private fun urlDecode(value: String): String {
        return runCatching {
            URLDecoder.decode(value, StandardCharsets.UTF_8.name())
        }.getOrDefault(value)
    }
}
