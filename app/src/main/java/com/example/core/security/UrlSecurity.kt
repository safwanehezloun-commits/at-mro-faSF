package com.example.core.security

import java.net.URI

/**
 * Enforces SSRF protection, XSS escaping, CSS hex validation, and CSV Formula Injection
 * neutralization per FormStudio Stable 1.0 audit requirements.
 */
object UrlSecurity {
    private val ALLOWED_FORM_HOSTS = setOf("docs.google.com", "forms.gle")
    private val IP_REGEX = Regex("^(\\d{1,3}\\.){3}\\d{1,3}$")
    private val HEX_COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}$")
    private val FORMULA_PREFIXES = charArrayOf('=', '+', '-', '@', '\t', '\r')

    sealed interface UrlValidation {
        data class Valid(val normalizedUrl: String) : UrlValidation
        data class Invalid(val reasonAr: String) : UrlValidation
    }

    fun validateGoogleFormUrl(rawUrl: String): UrlValidation {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return UrlValidation.Invalid("يرجى لصق رابط Google Forms أولًا.")
        }

        val uri = runCatching { URI(trimmed) }.getOrNull()
            ?: return UrlValidation.Invalid("صيغة الرابط غير صالحة.")

        val scheme = uri.scheme?.lowercase()
        if (scheme != "https") {
            return UrlValidation.Invalid("يُسمح فقط بروابط HTTPS الآمنة.")
        }

        if (!uri.userInfo.isNullOrEmpty()) {
            return UrlValidation.Invalid("تم رفض الرابط لاحتوائه على بيانات مصادقة مضمّنة (userInfo).")
        }

        if (uri.port != -1 && uri.port != 443) {
            return UrlValidation.Invalid("يُسمح فقط بالمنفذ الآمن الافتراضي 443.")
        }

        val host = uri.host?.lowercase()
            ?: return UrlValidation.Invalid("تعذر التحقق من نطاق الرابط.")

        if (IP_REGEX.matches(host) || host == "localhost" || host.endsWith(".local")) {
            return UrlValidation.Invalid("تم رفض الرابط لأسباب أمنية (عناوين محلية أو IP غير مسموحة).")
        }

        if (host !in ALLOWED_FORM_HOSTS) {
            return UrlValidation.Invalid("الرابط لا ينتمي إلى Google Forms. يُسمح فقط بـ docs.google.com/forms أو forms.gle.")
        }

        val path = uri.path.orEmpty()
        if (host == "docs.google.com" && !path.startsWith("/forms/")) {
            return UrlValidation.Invalid("يجب أن يكون الرابط خاصًا بنموذج ضمن المسار /forms/.")
        }

        if (host == "forms.gle" && path.length < 2) {
            return UrlValidation.Invalid("رابط forms.gle المختصر غير مكتمل.")
        }

        return UrlValidation.Valid(uri.toString())
    }

    fun validateAppsScriptUrl(rawUrl: String): UrlValidation {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return UrlValidation.Invalid("يرجى إدخال رابط Apps Script Web App.")
        }
        val uri = runCatching { URI(trimmed) }.getOrNull()
            ?: return UrlValidation.Invalid("صيغة رابط الخلفية غير صالحة.")
        if (uri.scheme?.lowercase() != "https") {
            return UrlValidation.Invalid("يجب أن يبدأ رابط الخلفية بـ https://")
        }
        if (!uri.userInfo.isNullOrEmpty()) {
            return UrlValidation.Invalid("تم رفض رابط الخلفية لاحتوائه على بيانات مصادقة مضمّنة.")
        }
        if (uri.port != -1 && uri.port != 443) {
            return UrlValidation.Invalid("يُسمح فقط بالمنفذ الآمن 443.")
        }
        val host = uri.host?.lowercase().orEmpty()
        if (host != "script.google.com" && host != "script.googleusercontent.com") {
            return UrlValidation.Invalid("يجب أن يكون الرابط من نطاق script.google.com")
        }
        val path = uri.path.orEmpty()
        if (path.endsWith("/dev")) {
            return UrlValidation.Invalid("استخدم رابط /exec المنشور للعامة وليس رابط /dev الخاص بالاختبار.")
        }
        if (!path.endsWith("/exec")) {
            return UrlValidation.Invalid("يجب أن ينتهي رابط Apps Script بـ /exec")
        }
        return UrlValidation.Valid(trimmed)
    }

    fun escapeHtml(input: String): String {
        return buildString(input.length) {
            for (c in input) {
                when (c) {
                    '&' -> append("&amp;")
                    '<' -> append("&lt;")
                    '>' -> append("&gt;")
                    '"' -> append("&quot;")
                    '\'' -> append("&#39;")
                    else -> append(c)
                }
            }
        }
    }

    fun sanitizeHexColor(hex: String, fallback: String = "#0B4F6C"): String {
        val cleaned = hex.trim()
        return if (HEX_COLOR_REGEX.matches(cleaned)) cleaned else fallback
    }

    /**
     * Neutralizes Excel / Google Sheets Formula Injection (CWE-1236) on CSV/Sheets cells.
     */
    fun sanitizeFormulaCell(value: String): String {
        if (value.isEmpty()) return value
        return if (value[0] in FORMULA_PREFIXES) "'$value" else value
    }
}
