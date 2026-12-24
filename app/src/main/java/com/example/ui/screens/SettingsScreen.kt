package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.theme.BrandGradientDiagonal
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.WhatsAppGreen
import com.example.util.AppContactInfo
import com.example.util.ExportAndShareUtils

private enum class LegalDialogType { NONE, ABOUT, PRIVACY, TERMS }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    hapticOnScan: Boolean,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetHapticOnScan: (Boolean) -> Unit,
    onBack: () -> Unit,
    onNotify: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var activeDialog by remember { mutableStateOf(LegalDialogType.NONE) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings & Support", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Branding Banner
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(BrandGradientDiagonal)
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_qr_foreground_1798130669650),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = AppContactInfo.APP_NAME,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = AppContactInfo.TAGLINE,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFDBEAFE)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Version ${AppContactInfo.APP_VERSION} • Offline Ready",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            // Appearance & Preferences
            SettingsSectionCard(title = "Preferences") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.DarkMode,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Appearance",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            label = {
                                Text(
                                    when (mode) {
                                        ThemeMode.SYSTEM -> "System"
                                        ThemeMode.LIGHT -> "Light"
                                        ThemeMode.DARK -> "Dark"
                                    }
                                )
                            },
                            modifier = Modifier.weight(1f).testTag("theme_chip_${mode.name.lowercase()}")
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Default.Vibration,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Vibrate on Scan", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Tactile feedback when a code is detected",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = hapticOnScan,
                        onCheckedChange = onSetHapticOnScan,
                        modifier = Modifier.testTag("haptic_switch")
                    )
                }
            }

            // Support & Contact (Santosh Kumar)
            SettingsSectionCard(title = "Support & Contact") {
                ContactInfoRow(Icons.Default.Person, "App Owner", AppContactInfo.OWNER_NAME)
                ContactInfoRow(Icons.Default.Email, "Support Email", AppContactInfo.SUPPORT_EMAIL)
                ContactInfoRow(Icons.Default.Call, "Support Mobile", AppContactInfo.SUPPORT_MOBILE)

                Spacer(Modifier.height(10.dp))

                GradientPrimaryButton(
                    text = "Contact via Email",
                    icon = Icons.Default.Email,
                    testTag = "support_email_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        ExportAndShareUtils.openSupportEmail(context)
                            .onFailure { onNotify("No email app found. Copy ${AppContactInfo.SUPPORT_EMAIL}.") }
                    }
                )

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            ExportAndShareUtils.openDialer(context)
                                .onFailure { onNotify("Unable to open phone dialer.") }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("support_call_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Call Now")
                    }

                    Button(
                        onClick = {
                            ExportAndShareUtils.openWhatsAppSupport(context)
                                .onFailure { onNotify("WhatsApp or browser could not be opened.") }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppGreen,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("support_whatsapp_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("WhatsApp")
                    }
                }

                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        ExportAndShareUtils.shareApp(context)
                            .onFailure { onNotify("Unable to open share menu.") }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("support_share_app_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Share App from Support")
                }
            }

            // Share App Card
            SettingsSectionCard(title = "Share App") {
                Text(
                    text = "Share QR Code Offline with friends on WhatsApp, Telegram, Gmail, Bluetooth and more.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GradientPrimaryButton(
                        text = "Share App",
                        icon = Icons.Default.Share,
                        testTag = "share_app_button",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            ExportAndShareUtils.shareApp(context)
                                .onFailure { onNotify("Unable to open share menu.") }
                        }
                    )
                    FilledTonalButton(
                        onClick = {
                            val ok = ExportAndShareUtils.copyToClipboard(
                                context,
                                "QR Code Offline Download Link",
                                AppContactInfo.DOWNLOAD_LINK_PLACEHOLDER
                            )
                            onNotify(if (ok) "Download link placeholder copied." else "Copy failed.")
                        },
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("copy_app_link_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy Link")
                    }
                }
            }

            // App Info & Policies
            SettingsSectionCard(title = "Information") {
                SettingsNavRow(
                    icon = Icons.Default.Info,
                    title = "About App",
                    subtitle = "Owner, tagline & description",
                    testTag = "about_app_row",
                    onClick = { activeDialog = LegalDialogType.ABOUT }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsNavRow(
                    icon = Icons.Default.Policy,
                    title = "Privacy Policy",
                    subtitle = "Local-first & offline data handling",
                    testTag = "privacy_policy_row",
                    onClick = { activeDialog = LegalDialogType.PRIVACY }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsNavRow(
                    icon = Icons.Default.Description,
                    title = "Terms & Conditions",
                    subtitle = "Usage terms & safety disclaimer",
                    testTag = "terms_row",
                    onClick = { activeDialog = LegalDialogType.TERMS }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsNavRow(
                    icon = Icons.Default.Feedback,
                    title = "Send Feedback",
                    subtitle = "Email ${AppContactInfo.SUPPORT_EMAIL}",
                    testTag = "feedback_row",
                    onClick = {
                        ExportAndShareUtils.openSupportEmail(
                            context = context,
                            subject = "QR Code Offline – Feedback"
                        ).onFailure {
                            onNotify("No email app found.")
                        }
                    }
                )
            }

            Text(
                text = "${AppContactInfo.APP_NAME} v${AppContactInfo.APP_VERSION} • Developed & Managed by ${AppContactInfo.OWNER_NAME}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 16.dp)
            )
        }
    }

    when (activeDialog) {
        LegalDialogType.ABOUT -> InfoModalDialog(
            title = "About ${AppContactInfo.APP_NAME}",
            body = buildString {
                appendLine("App Name: ${AppContactInfo.APP_NAME}")
                appendLine("Tagline: ${AppContactInfo.TAGLINE}")
                appendLine("Developed & Managed By: ${AppContactInfo.OWNER_NAME}")
                appendLine("Email: ${AppContactInfo.SUPPORT_EMAIL}")
                appendLine("Phone: ${AppContactInfo.SUPPORT_MOBILE}")
                appendLine("Version: ${AppContactInfo.APP_VERSION}")
                appendLine()
                append(context.getString(R.string.about_description))
            },
            onDismiss = { activeDialog = LegalDialogType.NONE }
        )
        LegalDialogType.PRIVACY -> InfoModalDialog(
            title = "Privacy Policy",
            body = """
                QR Code Offline is designed to work locally on your device.

                • Camera Access: Used solely in real time on your device to decode QR codes and barcodes. Camera frames are never uploaded or saved.
                • Gallery Photos: Selected via the Android Photo Picker with no broad storage permission. Images are decoded locally in memory.
                • Scan History: Stored only inside a private local database on your device. You can delete individual items or clear all history anytime.
                • Generated QR Codes: Created completely offline. Saved files are written only when you tap Save PNG or Save SVG.
                • No Tracking or Ads: The app collects no analytics, accounts, or personal data.
                • Contact: For privacy questions, email ${AppContactInfo.SUPPORT_EMAIL}.
            """.trimIndent(),
            onDismiss = { activeDialog = LegalDialogType.NONE }
        )
        LegalDialogType.TERMS -> InfoModalDialog(
            title = "Terms & Conditions",
            body = """
                By using QR Code Offline, you agree to the following terms:

                • Link Safety: The Check & Verify tool performs offline URL format analysis only. Format checks cannot guarantee a remote website is safe from phishing or malware. Always confirm the destination domain before opening external links.
                • Responsible Use: You are responsible for the content you encode into QR codes and share with others.
                • External Services: Opening links, email apps, the phone dialer, or WhatsApp relies on third-party apps and may require an internet connection or carrier service.
                • Support: Operated and managed by ${AppContactInfo.OWNER_NAME} (${AppContactInfo.SUPPORT_EMAIL} / ${AppContactInfo.SUPPORT_MOBILE}).
            """.trimIndent(),
            onDismiss = { activeDialog = LegalDialogType.NONE }
        )
        LegalDialogType.NONE -> Unit
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun ContactInfoRow(icon: ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun InfoModalDialog(title: String, body: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(body, style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
