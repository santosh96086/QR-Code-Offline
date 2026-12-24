package com.example.ui.components

import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.QrCustomization
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusWarning
import com.example.util.ExportAndShareUtils
import com.example.util.GeneratedQrOutput
import com.example.util.QrEngine
import com.example.util.QrErrorLevel

private val ForegroundPresets = listOf(
    "Obsidian" to AndroidColor.parseColor("#0F172A"),
    "Royal Blue" to AndroidColor.parseColor("#1D4ED8"),
    "Purple" to AndroidColor.parseColor("#6D28D9"),
    "Indigo" to AndroidColor.parseColor("#312E81"),
    "Teal" to AndroidColor.parseColor("#0F766E"),
    "Crimson" to AndroidColor.parseColor("#9F1239"),
    "Black" to AndroidColor.BLACK,
)

private val BackgroundPresets = listOf(
    "Pure White" to AndroidColor.WHITE,
    "Ice Blue" to AndroidColor.parseColor("#EFF6FF"),
    "Lavender" to AndroidColor.parseColor("#F5F3FF"),
    "Warm Cream" to AndroidColor.parseColor("#FFFBEB"),
    "Soft Mint" to AndroidColor.parseColor("#ECFDF5"),
    "Slate Dark" to AndroidColor.parseColor("#0F172A"),
)

@Composable
fun GeneratedQrPreviewCard(
    output: GeneratedQrOutput,
    customization: QrCustomization,
    filePrefix: String,
    onCustomizationChange: ((QrCustomization) -> QrCustomization) -> Unit,
    onPickCustomLogo: (Uri) -> Unit,
    onRegenerate: () -> Unit,
    onEdit: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val imageBitmap = remember(output.bitmap) { output.bitmap.asImageBitmap() }
    val contrast = remember(customization.foregroundColor, customization.backgroundColor) {
        QrEngine.contrastRatio(customization.foregroundColor, customization.backgroundColor)
    }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickCustomLogo(uri)
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Generated QR Code",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_qr_info_button")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit")
                }
            }

            Spacer(Modifier.height(10.dp))

            // Large crisp QR preview
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(customization.backgroundColor))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(22.dp)
                    )
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = "Generated QR code preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (contrast < 3.0) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StatusWarning.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = StatusWarning,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Low contrast between QR and background colors may make scanning harder.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Download PNG & SVG
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GradientPrimaryButton(
                    text = "Save PNG",
                    icon = Icons.Default.Download,
                    testTag = "download_qr_png_button",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        ExportAndShareUtils.savePngToGallery(context, output.bitmap, filePrefix)
                            .onSuccess { onNotify(it) }
                            .onFailure { onNotify("Download failed: ${it.message}") }
                    }
                )
                FilledTonalButton(
                    onClick = {
                        ExportAndShareUtils.saveSvgToDownloads(context, output.svg, filePrefix)
                            .onSuccess { onNotify(it) }
                            .onFailure { onNotify("SVG download failed: ${it.message}") }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("download_qr_svg_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save SVG")
                }
            }

            Spacer(Modifier.height(10.dp))

            // Share, Copy, Regenerate
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        ExportAndShareUtils.shareQrPng(context, output.bitmap, output.payload)
                            .onFailure { onNotify("Share failed: ${it.message}") }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("share_qr_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Share", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = {
                        val ok = ExportAndShareUtils.copyToClipboard(context, "QR Data", output.payload)
                        onNotify(if (ok) "QR data copied." else "Copy failed.")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("copy_qr_data_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onRegenerate,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("regenerate_qr_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Refresh", style = MaterialTheme.typography.labelMedium)
                }
            }

            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(14.dp))

            // Customization section
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Customize Appearance",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = "QR Color",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ForegroundPresets.forEach { (name, colorInt) ->
                        ColorSwatch(
                            color = Color(colorInt),
                            selected = customization.foregroundColor == colorInt,
                            contentDescription = "QR color $name",
                            onClick = { onCustomizationChange { it.copy(foregroundColor = colorInt) } }
                        )
                    }
                }

                Text(
                    text = "Background Color",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BackgroundPresets.forEach { (name, colorInt) ->
                        ColorSwatch(
                            color = Color(colorInt),
                            selected = customization.backgroundColor == colorInt,
                            contentDescription = "Background color $name",
                            onClick = { onCustomizationChange { it.copy(backgroundColor = colorInt) } }
                        )
                    }
                }

                Text(
                    text = "Center Logo (auto-sets High error correction)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val hasLogo = customization.useAppLogo || customization.customLogoBitmap != null
                    FilterChip(
                        selected = !hasLogo,
                        onClick = {
                            onCustomizationChange { it.copy(useAppLogo = false, customLogoBitmap = null) }
                        },
                        label = { Text("None") },
                        leadingIcon = if (!hasLogo) {
                            { Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null
                    )
                    FilterChip(
                        selected = customization.useAppLogo && customization.customLogoBitmap == null,
                        onClick = {
                            onCustomizationChange {
                                it.copy(
                                    useAppLogo = true,
                                    customLogoBitmap = null,
                                    errorLevel = QrErrorLevel.HIGH
                                )
                            }
                        },
                        label = { Text("App Logo") },
                        leadingIcon = {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    )
                    FilterChip(
                        selected = customization.customLogoBitmap != null,
                        onClick = {
                            logoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        label = { Text("Pick Image") },
                        leadingIcon = {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    )
                }

                Text(
                    text = "Error Correction",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val logoLocked = customization.useAppLogo || customization.customLogoBitmap != null
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QrErrorLevel.entries.forEach { level ->
                        FilterChip(
                            selected = if (logoLocked) level == QrErrorLevel.HIGH else customization.errorLevel == level,
                            enabled = !logoLocked || level == QrErrorLevel.HIGH,
                            onClick = { onCustomizationChange { it.copy(errorLevel = level) } },
                            label = { Text(level.label) }
                        )
                    }
                }

                // Encoded Payload snippet
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "ENCODED DATA",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = output.payload.take(260) + if (output.payload.length > 260) "…" else "",
                            fontFamily = JetBrainsMono,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorSwatch(
    color: Color,
    selected: Boolean,
    contentDescription: String,
    onClick: () -> Unit
) {
    val luminance = (0.299 * color.red + 0.587 * color.green + 0.114 * color.blue)
    val checkColor = if (luminance > 0.6) Color.Black else Color.White

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(color)
                .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = contentDescription,
                    tint = checkColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
