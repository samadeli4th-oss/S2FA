package com.s2fa.shared.sync

import com.s2fa.shared.model.HashAlgorithm
import com.s2fa.shared.model.TotpAccount

/**
 * Pure-Kotlin JSON serializer/deserializer for syncing ordered [TotpAccount] lists
 * between mobile and Wear OS without platform org.json dependencies.
 */
object WatchSyncCodec {

    fun encodeAccounts(accounts: List<TotpAccount>): String {
        val sb = StringBuilder()
        sb.append('[')
        accounts.forEachIndexed { index, acc ->
            if (index > 0) sb.append(',')
            sb.append('{')
            appendField(sb, "id", acc.id); sb.append(',')
            appendField(sb, "issuer", acc.issuer); sb.append(',')
            appendField(sb, "accountName", acc.accountName); sb.append(',')
            appendField(sb, "secret", acc.secret); sb.append(',')
            appendNumberField(sb, "digits", acc.digits.toLong()); sb.append(',')
            appendNumberField(sb, "periodSeconds", acc.periodSeconds.toLong()); sb.append(',')
            appendField(sb, "algorithm", acc.algorithm.name); sb.append(',')
            appendNumberField(sb, "colorHex", acc.colorHex)
            sb.append('}')
        }
        sb.append(']')
        return sb.toString()
    }

    fun decodeAccounts(json: String): List<TotpAccount> {
        val trimmed = json.trim()
        if (trimmed.isEmpty() || trimmed == "[]") return emptyList()
        return runCatching {
            val parser = JsonArrayParser(trimmed)
            parser.parseAccountList()
        }.getOrDefault(emptyList())
    }

    private fun appendField(sb: StringBuilder, key: String, value: String) {
        sb.append('"').append(escapeJson(key)).append("\":\"").append(escapeJson(value)).append('"')
    }

    private fun appendNumberField(sb: StringBuilder, key: String, value: Long) {
        sb.append('"').append(escapeJson(key)).append("\":").append(value)
    }

    private fun escapeJson(value: String): String {
        val sb = StringBuilder(value.length)
        for (ch in value) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\b' -> sb.append("\\b")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append(String.format("\\u%04x", ch.code))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        return sb.toString()
    }

    private class JsonArrayParser(private val src: String) {
        private var pos = 0

        fun parseAccountList(): List<TotpAccount> {
            skipWhitespace()
            expect('[')
            skipWhitespace()
            val list = ArrayList<TotpAccount>()
            if (peek() == ']') {
                pos++
                return list
            }
            while (pos < src.length) {
                list.add(parseAccountObject())
                skipWhitespace()
                when (peek()) {
                    ',' -> {
                        pos++
                        skipWhitespace()
                    }
                    ']' -> {
                        pos++
                        break
                    }
                    else -> error("Expected ',' or ']' at $pos")
                }
            }
            return list
        }

        private fun parseAccountObject(): TotpAccount {
            skipWhitespace()
            expect('{')
            skipWhitespace()
            val fields = HashMap<String, String>()
            if (peek() != '}') {
                while (pos < src.length) {
                    val key = parseString()
                    skipWhitespace()
                    expect(':')
                    skipWhitespace()
                    val value = if (peek() == '"') parseString() else parsePrimitive()
                    fields[key] = value
                    skipWhitespace()
                    when (peek()) {
                        ',' -> {
                            pos++
                            skipWhitespace()
                        }
                        '}' -> {
                            pos++
                            break
                        }
                        else -> error("Expected ',' or '}' at $pos")
                    }
                }
            } else {
                pos++
            }

            return TotpAccount(
                id = fields["id"] ?: error("Missing id"),
                issuer = fields["issuer"].orEmpty(),
                accountName = fields["accountName"].orEmpty(),
                secret = fields["secret"] ?: error("Missing secret"),
                digits = fields["digits"]?.toIntOrNull() ?: 6,
                periodSeconds = fields["periodSeconds"]?.toIntOrNull() ?: 30,
                algorithm = HashAlgorithm.fromRaw(fields["algorithm"]),
                colorHex = fields["colorHex"]?.toLongOrNull() ?: 0xFF4285F4
            )
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) error("Unterminated escape")
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                val hex = src.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            error("Unterminated string")
        }

        private fun parsePrimitive(): String {
            val start = pos
            while (pos < src.length && src[pos] !in charArrayOf(',', '}', ']', ' ', '\t', '\n', '\r')) {
                pos++
            }
            return src.substring(start, pos)
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) {
                pos++
            }
        }

        private fun peek(): Char = if (pos < src.length) src[pos] else '\u0000'

        private fun expect(expected: Char) {
            if (pos >= src.length || src[pos] != expected) {
                error("Expected '$expected' at $pos")
            }
            pos++
        }
    }
}
