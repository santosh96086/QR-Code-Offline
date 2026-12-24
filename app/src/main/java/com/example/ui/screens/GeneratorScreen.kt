package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.QrCustomization
import com.example.ui.components.GeneratedQrPreviewCard
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.SectionHeaderCard
import com.example.util.GeneratedQrOutput
import com.example.util.QrCategory
import com.example.util.QrPayloadBuilder

@Composable
fun GeneratorScreen(
    selectedCategory: QrCategory,
    output: GeneratedQrOutput?,
    customization: QrCustomization,
    errorMessage: String?,
    onSelectCategory: (QrCategory) -> Unit,
    onGeneratePayload: (String) -> Unit,
    onError: (String?) -> Unit,
    onClearOutput: () -> Unit,
    onCustomizationChange: ((QrCustomization) -> QrCustomization) -> Unit,
    onPickCustomLogo: (Uri) -> Unit,
    onNotify: (String) -> Unit
) {
    val scrollState = rememberScrollState()

    // Form states preserved across recomposition & rotation
    var urlInput by rememberSaveable { mutableStateOf("") }
    var textInput by rememberSaveable { mutableStateOf("") }
    var wifiSsid by rememberSaveable { mutableStateOf("") }
    var wifiPassword by rememberSaveable { mutableStateOf("") }
    var wifiEncryption by rememberSaveable { mutableStateOf("WPA") }
    var wifiHidden by rememberSaveable { mutableStateOf(false) }

    var vName by rememberSaveable { mutableStateOf("") }
    var vPhone by rememberSaveable { mutableStateOf("") }
    var vEmail by rememberSaveable { mutableStateOf("") }
    var vOrg by rememberSaveable { mutableStateOf("") }
    var vTitle by rememberSaveable { mutableStateOf("") }
    var vWebsite by rememberSaveable { mutableStateOf("") }
    var vAddress by rememberSaveable { mutableStateOf("") }

    var emailTo by rememberSaveable { mutableStateOf("") }
    var emailSubject by rememberSaveable { mutableStateOf("") }
    var emailBody by rememberSaveable { mutableStateOf("") }

    var phoneInput by rememberSaveable { mutableStateOf("") }
    var smsPhone by rememberSaveable { mutableStateOf("") }
    var smsMessage by rememberSaveable { mutableStateOf("") }

    var waCountryCode by rememberSaveable { mutableStateOf("91") }
    var waNumber by rememberSaveable { mutableStateOf("") }
    var waMessage by rememberSaveable { mutableStateOf("") }

    var locLat by rememberSaveable { mutableStateOf("") }
    var locLng by rememberSaveable { mutableStateOf("") }
    var locLabel by rememberSaveable { mutableStateOf("") }

    var customDataInput by rememberSaveable { mutableStateOf("") }

    fun triggerGenerate() {
        val result = when (selectedCategory) {
            QrCategory.URL -> QrPayloadBuilder.buildUrlPayload(urlInput)
            QrCategory.TEXT -> QrPayloadBuilder.buildTextPayload(textInput)
            QrCategory.WIFI -> QrPayloadBuilder.buildWifiPayload(wifiSsid, wifiPassword, wifiEncryption, wifiHidden)
            QrCategory.CONTACT -> QrPayloadBuilder.buildVCardPayload(vName, vPhone, vEmail, vOrg, vTitle, vWebsite, vAddress)
            QrCategory.EMAIL -> QrPayloadBuilder.buildEmailPayload(emailTo, emailSubject, emailBody)
            QrCategory.PHONE -> QrPayloadBuilder.buildPhonePayload(phoneInput)
            QrCategory.SMS -> QrPayloadBuilder.buildSmsPayload(smsPhone, smsMessage)
            QrCategory.WHATSAPP -> QrPayloadBuilder.buildWhatsAppPayload(waCountryCode, waNumber, waMessage)
            QrCategory.LOCATION -> QrPayloadBuilder.buildLocationPayload(locLat, locLng, locLabel)
            QrCategory.CUSTOM -> QrPayloadBuilder.buildTextPayload(customDataInput)
        }
        result.onSuccess { payload ->
            onError(null)
            onGeneratePayload(payload)
        }.onFailure { err ->
            onError(err.message ?: "Please check your input.")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionHeaderCard(
            title = "QR Code Generator",
            subtitle = "10 categories • 100% offline • Real scannable PNG & SVG",
            icon = Icons.Default.QrCode2
        )

        // Category strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QrCategory.entries.forEach { category ->
                val selected = category == selectedCategory
                FilterChip(
                    selected = selected,
                    onClick = { onSelectCategory(category) },
                    label = { Text(category.label) },
                    leadingIcon = {
                        Icon(
                            imageVector = categoryIcon(category),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("qr_category_${category.name.lowercase()}")
                )
            }
        }

        AnimatedVisibility(visible = output == null) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = selectedCategory.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    when (selectedCategory) {
                        QrCategory.URL -> {
                            OutlinedTextField(
                                value = urlInput,
                                onValueChange = { urlInput = it; onError(null) },
                                label = { Text("Website URL") },
                                placeholder = { Text("https://example.com") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                modifier = Modifier.fillMaxWidth().testTag("input_url")
                            )
                        }
                        QrCategory.TEXT -> {
                            OutlinedTextField(
                                value = textInput,
                                onValueChange = { textInput = it; onError(null) },
                                label = { Text("Plain Text") },
                                placeholder = { Text("Enter any message or note…") },
                                minLines = 3,
                                maxLines = 6,
                                modifier = Modifier.fillMaxWidth().testTag("input_text")
                            )
                        }
                        QrCategory.WIFI -> {
                            OutlinedTextField(
                                value = wifiSsid,
                                onValueChange = { wifiSsid = it; onError(null) },
                                label = { Text("Network Name (SSID)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("input_wifi_ssid")
                            )
                            Text("Encryption", style = MaterialTheme.typography.labelMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("WPA" to "WPA/WPA2", "WEP" to "WEP", "nopass" to "None").forEach { (key, label) ->
                                    FilterChip(
                                        selected = wifiEncryption == key,
                                        onClick = { wifiEncryption = key },
                                        label = { Text(label) }
                                    )
                                }
                            }
                            if (wifiEncryption != "nopass") {
                                OutlinedTextField(
                                    value = wifiPassword,
                                    onValueChange = { wifiPassword = it; onError(null) },
                                    label = { Text("Password") },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    modifier = Modifier.fillMaxWidth().testTag("input_wifi_password")
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = wifiHidden, onCheckedChange = { wifiHidden = it })
                                Text("Hidden network", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        QrCategory.CONTACT -> {
                            OutlinedTextField(
                                value = vName,
                                onValueChange = { vName = it; onError(null) },
                                label = { Text("Full Name *") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("input_vcard_name")
                            )
                            OutlinedTextField(
                                value = vPhone,
                                onValueChange = { vPhone = it },
                                label = { Text("Phone Number") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = vEmail,
                                onValueChange = { vEmail = it },
                                label = { Text("Email") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = vOrg,
                                onValueChange = { vOrg = it },
                                label = { Text("Company / Organization") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = vTitle,
                                onValueChange = { vTitle = it },
                                label = { Text("Job Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = vWebsite,
                                onValueChange = { vWebsite = it },
                                label = { Text("Website") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = vAddress,
                                onValueChange = { vAddress = it },
                                label = { Text("Address") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        QrCategory.EMAIL -> {
                            OutlinedTextField(
                                value = emailTo,
                                onValueChange = { emailTo = it; onError(null) },
                                label = { Text("Recipient Email *") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier.fillMaxWidth().testTag("input_email_to")
                            )
                            OutlinedTextField(
                                value = emailSubject,
                                onValueChange = { emailSubject = it },
                                label = { Text("Subject") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = emailBody,
                                onValueChange = { emailBody = it },
                                label = { Text("Message Body") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        QrCategory.PHONE -> {
                            OutlinedTextField(
                                value = phoneInput,
                                onValueChange = { phoneInput = it; onError(null) },
                                label = { Text("Phone Number") },
                                placeholder = { Text("+91 9798968971") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.fillMaxWidth().testTag("input_phone")
                            )
                        }
                        QrCategory.SMS -> {
                            OutlinedTextField(
                                value = smsPhone,
                                onValueChange = { smsPhone = it; onError(null) },
                                label = { Text("Mobile Number *") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.fillMaxWidth().testTag("input_sms_phone")
                            )
                            OutlinedTextField(
                                value = smsMessage,
                                onValueChange = { smsMessage = it },
                                label = { Text("SMS Message") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        QrCategory.WHATSAPP -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = waCountryCode,
                                    onValueChange = { waCountryCode = it.filter(Char::isDigit).take(4) },
                                    label = { Text("Code") },
                                    prefix = { Text("+") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.width(100.dp)
                                )
                                OutlinedTextField(
                                    value = waNumber,
                                    onValueChange = { waNumber = it; onError(null) },
                                    label = { Text("WhatsApp Number *") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    modifier = Modifier.weight(1f).testTag("input_wa_number")
                                )
                            }
                            OutlinedTextField(
                                value = waMessage,
                                onValueChange = { waMessage = it },
                                label = { Text("Pre-filled Message") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        QrCategory.LOCATION -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = locLat,
                                    onValueChange = { locLat = it; onError(null) },
                                    label = { Text("Latitude *") },
                                    placeholder = { Text("28.6139") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f).testTag("input_lat")
                                )
                                OutlinedTextField(
                                    value = locLng,
                                    onValueChange = { locLng = it; onError(null) },
                                    label = { Text("Longitude *") },
                                    placeholder = { Text("77.2090") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f).testTag("input_lng")
                                )
                            }
                            OutlinedTextField(
                                value = locLabel,
                                onValueChange = { locLabel = it },
                                label = { Text("Place Label (Optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        QrCategory.CUSTOM -> {
                            OutlinedTextField(
                                value = customDataInput,
                                onValueChange = { customDataInput = it; onError(null) },
                                label = { Text("Raw Custom Data") },
                                placeholder = { Text("Paste JSON, code, or any UTF-8 text…") },
                                minLines = 4,
                                maxLines = 8,
                                modifier = Modifier.fillMaxWidth().testTag("input_custom_raw")
                            )
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Spacer(Modifier.height(4.dp))

                    GradientPrimaryButton(
                        text = "Generate QR Code",
                        icon = Icons.Default.QrCode2,
                        onClick = ::triggerGenerate,
                        testTag = "generate_qr_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (output != null) {
            GeneratedQrPreviewCard(
                output = output,
                customization = customization,
                filePrefix = "QR_${selectedCategory.name}",
                onCustomizationChange = onCustomizationChange,
                onPickCustomLogo = onPickCustomLogo,
                onRegenerate = ::triggerGenerate,
                onEdit = onClearOutput,
                onNotify = onNotify
            )
        }

        Spacer(Modifier.height(16.dp))
    }
}

private fun categoryIcon(category: QrCategory): ImageVector = when (category) {
    QrCategory.URL -> Icons.Default.Language
    QrCategory.TEXT -> Icons.Default.TextFields
    QrCategory.WIFI -> Icons.Default.Wifi
    QrCategory.CONTACT -> Icons.Default.Contacts
    QrCategory.EMAIL -> Icons.Default.Email
    QrCategory.PHONE -> Icons.Default.Call
    QrCategory.SMS -> Icons.Default.Sms
    QrCategory.WHATSAPP -> Icons.Default.Chat
    QrCategory.LOCATION -> Icons.Default.LocationOn
    QrCategory.CUSTOM -> Icons.Default.Code
}
