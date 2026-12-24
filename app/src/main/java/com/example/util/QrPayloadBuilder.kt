package com.example.util

import android.net.Uri
import org.json.JSONObject

enum class QrCategory(val label: String) {
    URL("Website URL"),
    TEXT("Plain Text"),
    WIFI("Wi-Fi"),
    CONTACT("Contact"),
    EMAIL("Email"),
    PHONE("Phone"),
    SMS("SMS"),
    WHATSAPP("WhatsApp"),
    LOCATION("Location"),
    CUSTOM("Custom Data")
}

data class CustomFieldItem(
    val id: Long,
    val title: String,
    val value: String
)

enum class CustomOutputFormat(val label: String) {
    STRUCTURED_TEXT("Structured Text"),
    JSON("JSON")
}

object QrPayloadBuilder {

    fun sanitize(input: String): String {
        // Strip null and non-printable control characters except newline/tab
        return input.filter { ch ->
            ch == '\n' || ch == '\t' || (ch.code >= 32 && ch.code != 127)
        }.trim()
    }

    private fun escapeWifi(value: String): String {
        return value
            .replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace(":", "\\:")
    }

    fun buildUrlPayload(url: String): Result<String> {
        val clean = sanitize(url)
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Please enter a website URL."))
        if (clean.contains(" ")) return Result.failure(IllegalArgumentException("URLs cannot contain spaces."))
        val normalized = if (clean.startsWith("http://", true) || clean.startsWith("https://", true)) {
            clean
        } else {
            "https://$clean"
        }
        val report = ContentClassifier.verifyUrlOffline(normalized)
        if (!report.isValidUrl) {
            return Result.failure(IllegalArgumentException("Please enter a valid domain or URL (e.g. https://example.com)."))
        }
        return Result.success(normalized)
    }

    fun buildTextPayload(text: String): Result<String> {
        val clean = sanitize(text)
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Please enter some text."))
        return Result.success(clean)
    }

    fun buildWifiPayload(
        ssid: String,
        password: String,
        encryption: String,
        hidden: Boolean
    ): Result<String> {
        val cleanSsid = sanitize(ssid)
        if (cleanSsid.isEmpty()) return Result.failure(IllegalArgumentException("Please enter the Wi-Fi network name (SSID)."))
        val cleanPass = sanitize(password)
        if (encryption != "nopass" && cleanPass.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter the Wi-Fi password or select None."))
        }
        val enc = when (encryption) {
            "WPA", "WEP", "nopass" -> encryption
            else -> "WPA"
        }
        val payload = buildString {
            append("WIFI:T:").append(enc)
            append(";S:").append(escapeWifi(cleanSsid))
            if (enc != "nopass") {
                append(";P:").append(escapeWifi(cleanPass))
            }
            if (hidden) append(";H:true")
            append(";;")
        }
        return Result.success(payload)
    }

    fun buildVCardPayload(
        fullName: String,
        phone: String,
        email: String,
        organization: String,
        title: String,
        website: String,
        address: String
    ): Result<String> {
        val name = sanitize(fullName)
        if (name.isEmpty()) return Result.failure(IllegalArgumentException("Please enter a contact name."))
        val payload = buildString {
            appendLine("BEGIN:VCARD")
            appendLine("VERSION:3.0")
            appendLine("FN:$name")
            appendLine("N:$name;;;;")
            if (organization.isNotBlank()) appendLine("ORG:${sanitize(organization)}")
            if (title.isNotBlank()) appendLine("TITLE:${sanitize(title)}")
            if (phone.isNotBlank()) appendLine("TEL;TYPE=CELL:${sanitize(phone)}")
            if (email.isNotBlank()) appendLine("EMAIL:${sanitize(email)}")
            if (website.isNotBlank()) appendLine("URL:${sanitize(website)}")
            if (address.isNotBlank()) appendLine("ADR;TYPE=HOME:;;${sanitize(address)};;;;")
            append("END:VCARD")
        }
        return Result.success(payload)
    }

    fun buildEmailPayload(to: String, subject: String, body: String): Result<String> {
        val cleanTo = sanitize(to)
        if (cleanTo.isEmpty() || !cleanTo.contains("@") || !cleanTo.contains(".")) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }
        val params = mutableListOf<String>()
        if (subject.isNotBlank()) params.add("subject=${Uri.encode(sanitize(subject))}")
        if (body.isNotBlank()) params.add("body=${Uri.encode(sanitize(body))}")
        val query = if (params.isNotEmpty()) "?${params.joinToString("&")}" else ""
        return Result.success("mailto:$cleanTo$query")
    }

    fun buildPhonePayload(phone: String): Result<String> {
        val clean = sanitize(phone).filter { it.isDigit() || it == '+' || it == '-' || it == ' ' }
        val digits = clean.count { it.isDigit() }
        if (digits < 3) return Result.failure(IllegalArgumentException("Please enter a valid phone number."))
        return Result.success("tel:${clean.replace(" ", "")}")
    }

    fun buildSmsPayload(phone: String, message: String): Result<String> {
        val clean = sanitize(phone).filter { it.isDigit() || it == '+' || it == '-' }
        if (clean.count { it.isDigit() } < 3) {
            return Result.failure(IllegalArgumentException("Please enter a valid recipient number."))
        }
        val msg = sanitize(message)
        return Result.success(if (msg.isNotEmpty()) "SMSTO:$clean:$msg" else "SMSTO:$clean")
    }

    fun buildWhatsAppPayload(countryCode: String, number: String, message: String): Result<String> {
        val ccDigits = countryCode.filter { it.isDigit() }
        val numDigits = number.filter { it.isDigit() }
        if (numDigits.length < 6) {
            return Result.failure(IllegalArgumentException("Please enter a valid WhatsApp mobile number."))
        }
        val full = "$ccDigits$numDigits"
        val cleanMsg = sanitize(message)
        return if (cleanMsg.isNotEmpty()) {
            Result.success("https://wa.me/$full?text=${Uri.encode(cleanMsg)}")
        } else {
            Result.success("https://wa.me/$full")
        }
    }

    fun buildLocationPayload(latitude: String, longitude: String, label: String): Result<String> {
        val lat = latitude.trim().toDoubleOrNull()
        val lng = longitude.trim().toDoubleOrNull()
        if (lat == null || lat !in -90.0..90.0) {
            return Result.failure(IllegalArgumentException("Enter a valid latitude (-90 to 90)."))
        }
        if (lng == null || lng !in -180.0..180.0) {
            return Result.failure(IllegalArgumentException("Enter a valid longitude (-180 to 180)."))
        }
        val cleanLabel = sanitize(label)
        return if (cleanLabel.isNotEmpty()) {
            Result.success("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(cleanLabel)})")
        } else {
            Result.success("geo:$lat,$lng")
        }
    }

    fun buildCustomQrPayload(
        fields: List<CustomFieldItem>,
        format: CustomOutputFormat
    ): Result<String> {
        val valid = fields.mapNotNull { field ->
            val t = sanitize(field.title)
            val v = sanitize(field.value)
            if (t.isEmpty() && v.isEmpty()) null else t.ifEmpty { "Field" } to v
        }
        if (valid.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please add at least one field with a title or value."))
        }
        return when (format) {
            CustomOutputFormat.STRUCTURED_TEXT -> {
                val text = valid.joinToString("\n") { (title, value) -> "$title: $value" }
                Result.success(text)
            }
            CustomOutputFormat.JSON -> {
                val obj = JSONObject()
                valid.forEach { (title, value) ->
                    // Handle duplicate titles safely
                    var key = title
                    var suffix = 2
                    while (obj.has(key)) {
                        key = "$title ($suffix)"
                        suffix++
                    }
                    obj.put(key, value)
                }
                Result.success(obj.toString(2))
            }
        }
    }
}
