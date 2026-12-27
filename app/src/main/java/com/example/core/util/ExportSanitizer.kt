package com.example.core.util

import java.security.MessageDigest

/**
 * Cleans exported scripts/HTML/JSON/text from hidden bidirectional control characters
 * and BOM markers while intentionally preserving ZWNJ (U+200C) and ZWJ (U+200D).
 */
object ExportSanitizer {
    private val hidden = Regex("[\\u061C\\u200B\\u200E\\u200F\\u202A-\\u202E\\u2066-\\u2069\\uFEFF]")

    fun clean(code: String): String =
        code.replace(hidden, "").replace("\r\n", "\n")

    fun toUtf8NoBomBytes(code: String): ByteArray =
        clean(code).toByteArray(Charsets.UTF_8)

    fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }
}
