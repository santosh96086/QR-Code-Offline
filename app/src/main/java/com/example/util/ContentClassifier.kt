package com.example.util

import java.net.URI
import java.util.Locale

enum class ScannedContentType(val displayName: String) {
    URL("Website URL"),
    WHATSAPP("WhatsApp"),
    WIFI("Wi-Fi Network"),
    VCARD("Contact / vCard"),
    EMAIL("Email"),
    PHONE("Phone Number"),
    SMS("SMS Message"),
    LOCATION("Location"),
    JSON("Structured JSON"),
    TEXT("Plain Text")
}

enum class UrlRiskLevel {
    FORMAT_OK,
    CAUTION,
    SUSPICIOUS,
    INVALID
}

data class UrlVerificationReport(
    val originalContent: String,
    val isValidUrl: Boolean,
    val scheme: String?,
    val domain: String?,
    val port: Int?,
    val path: String?,
    val riskLevel: UrlRiskLevel,
    val canOpenInBrowser: Boolean,
    val findings: List<String>,
    val summary: String
)

data class ParsedWifi(
    val ssid: String,
    val password: String,
    val encryption: String,
    val hidden: Boolean
)

object ContentClassifier {

    private val SUSPICIOUS_SHORTENERS = setOf(
        "bit.ly", "tinyurl.com", "t.co", "goo.gl", "ow.ly", "is.gd",
        "buff.ly", "rb.gy", "cutt.ly", "shorturl.at", "tiny.cc", "rebrand.ly"
    )

    private val SUSPICIOUS_TLDS = setOf(
        ".zip", ".mov", ".tk", ".ml", ".ga", ".cf", ".gq", ".top", ".xyz", ".click", ".buzz"
    )

    fun detectType(rawContent: String): ScannedContentType {
        val text = rawContent.trim()
        val lower = text.lowercase(Locale.ROOT)
        return when {
            lower.startsWith("wifi:") -> ScannedContentType.WIFI
            lower.startsWith("begin:vcard") -> ScannedContentType.VCARD
            lower.startsWith("mailto:") || lower.startsWith("matmsg:") -> ScannedContentType.EMAIL
            lower.startsWith("tel:") -> ScannedContentType.PHONE
            lower.startsWith("smsto:") || lower.startsWith("sms:") -> ScannedContentType.SMS
            lower.startsWith("geo:") -> ScannedContentType.LOCATION
            lower.startsWith("https://wa.me/") || lower.startsWith("http://wa.me/") ||
                lower.startsWith("https://api.whatsapp.com/") -> ScannedContentType.WHATSAPP
            lower.startsWith("http://") || lower.startsWith("https://") ||
                looksLikeBareDomain(text) -> ScannedContentType.URL
            (text.startsWith("{") && text.endsWith("}")) ||
                (text.startsWith("[") && text.endsWith("]")) -> ScannedContentType.JSON
            else -> ScannedContentType.TEXT
        }
    }

    private fun looksLikeBareDomain(text: String): Boolean {
        if (text.contains(" ") || text.contains("\n")) return false
        val regex = Regex("^(www\\.)?[a-zA-Z0-9-]+\\.[a-zA-Z]{2,}(/.*)?$")
        return regex.matches(text)
    }

    fun normalizeUrlForBrowser(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    fun parseWifi(raw: String): ParsedWifi? {
        if (!raw.trim().startsWith("WIFI:", ignoreCase = true)) return null
        val body = raw.trim().substring(5)
        fun extract(key: String): String {
            val regex = Regex("(?<!\\\\)$key:((?:\\\\.|[^;])*)")
            return regex.find(body)?.groupValues?.get(1)
                ?.replace("\\;", ";")
                ?.replace("\\:", ":")
                ?.replace("\\\\", "\\")
                ?.replace("\\,", ",")
                .orEmpty()
        }
        return ParsedWifi(
            ssid = extract("S"),
            password = extract("P"),
            encryption = extract("T").ifEmpty { "None" },
            hidden = extract("H").equals("true", ignoreCase = true)
        )
    }

    fun verifyUrlOffline(rawContent: String): UrlVerificationReport {
        val trimmed = rawContent.trim()
        val lower = trimmed.lowercase(Locale.ROOT)
        val findings = mutableListOf<String>()

        if (trimmed.isEmpty()) {
            return UrlVerificationReport(
                originalContent = trimmed,
                isValidUrl = false,
                scheme = null,
                domain = null,
                port = null,
                path = null,
                riskLevel = UrlRiskLevel.INVALID,
                canOpenInBrowser = false,
                findings = listOf("The scanned content is empty."),
                summary = "Not a valid URL."
            )
        }

        // Check explicitly dangerous schemes
        val dangerousSchemes = listOf("javascript:", "data:", "file:", "content:", "intent:", "vbscript:")
        if (dangerousSchemes.any { lower.startsWith(it) }) {
            return UrlVerificationReport(
                originalContent = trimmed,
                isValidUrl = false,
                scheme = trimmed.substringBefore(":"),
                domain = null,
                port = null,
                path = null,
                riskLevel = UrlRiskLevel.SUSPICIOUS,
                canOpenInBrowser = false,
                findings = listOf(
                    "Contains a potentially dangerous URI scheme (${trimmed.substringBefore(":")}:).",
                    "Opening this link is blocked for your safety."
                ),
                summary = "Dangerous scheme detected — do not open."
            )
        }

        val candidate = if (lower.startsWith("http://") || lower.startsWith("https://")) {
            trimmed
        } else if (looksLikeBareDomain(trimmed)) {
            findings.add("Missing protocol scheme — previewing as HTTPS.")
            "https://$trimmed"
        } else {
            return UrlVerificationReport(
                originalContent = trimmed,
                isValidUrl = false,
                scheme = null,
                domain = null,
                port = null,
                path = null,
                riskLevel = UrlRiskLevel.INVALID,
                canOpenInBrowser = false,
                findings = listOf(
                    "This content is not formatted as a web URL (http:// or https://)."
                ),
                summary = "Not a web link."
            )
        }

        val uri = try {
            URI(candidate)
        } catch (e: Exception) {
            return UrlVerificationReport(
                originalContent = trimmed,
                isValidUrl = false,
                scheme = null,
                domain = null,
                port = null,
                path = null,
                riskLevel = UrlRiskLevel.INVALID,
                canOpenInBrowser = false,
                findings = listOf("URL syntax could not be parsed: ${e.message ?: "invalid characters"}"),
                summary = "Invalid URL format."
            )
        }

        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        val host = uri.host?.lowercase(Locale.ROOT)
        val port = if (uri.port != -1) uri.port else null
        val path = uri.rawPath?.takeIf { it.isNotBlank() }

        if (scheme !in listOf("http", "https") || host.isNullOrBlank()) {
            return UrlVerificationReport(
                originalContent = trimmed,
                isValidUrl = false,
                scheme = scheme,
                domain = host,
                port = port,
                path = path,
                riskLevel = UrlRiskLevel.INVALID,
                canOpenInBrowser = false,
                findings = listOf("Missing valid domain name or unsupported protocol."),
                summary = "Invalid URL format."
            )
        }

        var suspiciousScore = 0
        var cautionScore = 0

        if (scheme == "http") {
            cautionScore += 1
            findings.add("Uses unencrypted HTTP instead of HTTPS. Data sent on this site is not encrypted.")
        } else {
            findings.add("Uses HTTPS protocol format (note: format alone does not guarantee the site is safe).")
        }

        if (!uri.rawUserInfo.isNullOrEmpty() || candidate.substringBefore("/", missingDelimiterValue = candidate).contains("@")) {
            suspiciousScore += 2
            findings.add("Contains '@' user-info syntax often used to disguise the real destination domain.")
        }

        val ipV4Regex = Regex("^(\\d{1,3}\\.){3}\\d{1,3}$")
        if (ipV4Regex.matches(host) || host.contains(":")) {
            suspiciousScore += 2
            findings.add("Points directly to a numeric IP address instead of a recognizable domain name.")
        }

        if (host.contains("xn--")) {
            suspiciousScore += 2
            findings.add("Contains Punycode ('xn--') characters which can mimic legitimate brand domains.")
        }

        if (SUSPICIOUS_SHORTENERS.any { host == it || host.endsWith(".$it") }) {
            cautionScore += 1
            findings.add("Uses a URL shortener ($host). The final destination cannot be confirmed offline.")
        }

        if (SUSPICIOUS_TLDS.any { host.endsWith(it) }) {
            cautionScore += 1
            findings.add("Uses a top-level domain frequently abused in phishing campaigns.")
        }

        val labels = host.split(".")
        if (labels.size >= 5) {
            cautionScore += 1
            findings.add("Contains many subdomains (${labels.size - 2}), which can hide the true domain.")
        }

        if (trimmed.length > 220) {
            cautionScore += 1
            findings.add("Unusually long URL (${trimmed.length} characters).")
        }

        if (port != null && port != 80 && port != 443) {
            cautionScore += 1
            findings.add("Uses a non-standard port ($port).")
        }

        if (Regex("^[0-9a-zA-Z.-]+$").matches(host) && !host.contains("xn--") &&
            suspiciousScore == 0 && cautionScore == 0
        ) {
            findings.add("No obvious structural phishing markers detected in offline format check.")
        }

        val riskLevel = when {
            suspiciousScore >= 2 -> UrlRiskLevel.SUSPICIOUS
            cautionScore >= 1 || suspiciousScore == 1 -> UrlRiskLevel.CAUTION
            else -> UrlRiskLevel.FORMAT_OK
        }

        val summary = when (riskLevel) {
            UrlRiskLevel.SUSPICIOUS -> "Suspicious URL indicators found! Review carefully before opening."
            UrlRiskLevel.CAUTION -> "Proceed with caution — review the destination domain below."
            UrlRiskLevel.FORMAT_OK -> "Valid URL format. Always verify the domain you trust before opening."
            UrlRiskLevel.INVALID -> "Invalid URL format."
        }

        return UrlVerificationReport(
            originalContent = trimmed,
            isValidUrl = true,
            scheme = scheme,
            domain = host,
            port = port,
            path = path,
            riskLevel = riskLevel,
            canOpenInBrowser = true,
            findings = findings,
            summary = summary
        )
    }
}
