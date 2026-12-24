package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.QrCustomization
import com.example.ui.components.GeneratedQrPreviewCard
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.SectionHeaderCard
import com.example.ui.theme.JetBrainsMono
import com.example.util.CustomFieldItem
import com.example.util.CustomOutputFormat
import com.example.util.GeneratedQrOutput
import com.example.util.QrPayloadBuilder

@Composable
fun CustomQrScreen(
    fields: List<CustomFieldItem>,
    outputFormat: CustomOutputFormat,
    output: GeneratedQrOutput?,
    customization: QrCustomization,
    errorMessage: String?,
    onAddField: () -> Unit,
    onUpdateField: (Long, String, String) -> Unit,
    onDeleteField: (Long) -> Unit,
    onMoveField: (Long, Int) -> Unit,
    onSelectFormat: (CustomOutputFormat) -> Unit,
    onGenerate: () -> Unit,
    onClearOutput: () -> Unit,
    onCustomizationChange: ((QrCustomization) -> QrCustomization) -> Unit,
    onPickCustomLogo: (Uri) -> Unit,
    onNotify: (String) -> Unit
) {
    val livePreview = remember(fields, outputFormat) {
        QrPayloadBuilder.buildCustomQrPayload(fields, outputFormat).getOrNull().orEmpty()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionHeaderCard(
            title = "Custom QR Generator",
            subtitle = "Unlimited fields • Reorder • Structured Text or JSON",
            icon = Icons.Default.Tune
        )

        AnimatedVisibility(visible = output == null) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Format Toggle
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Output Format",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CustomOutputFormat.entries.forEach { fmt ->
                                FilterChip(
                                    selected = fmt == outputFormat,
                                    onClick = { onSelectFormat(fmt) },
                                    label = {
                                        Text(
                                            if (fmt == CustomOutputFormat.JSON) "JSON" else "Text"
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (fmt == CustomOutputFormat.JSON) Icons.Default.DataObject else Icons.Default.Notes,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
                                        selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondary
                                    )
                                )
                            }
                        }
                    }
                }

                // Dynamic Field Cards
                fields.forEachIndexed { index, field ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Field ${index + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onMoveField(field.id, -1) },
                                        enabled = index > 0
                                    ) {
                                        Icon(
                                            Icons.Default.ArrowUpward,
                                            contentDescription = "Move field up",
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onMoveField(field.id, 1) },
                                        enabled = index < fields.lastIndex
                                    ) {
                                        Icon(
                                            Icons.Default.ArrowDownward,
                                            contentDescription = "Move field down",
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteField(field.id) },
                                        enabled = fields.size > 1
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = "Delete field",
                                            tint = if (fields.size > 1) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = field.title,
                                onValueChange = { onUpdateField(field.id, it, field.value) },
                                label = { Text("Field Title") },
                                placeholder = { Text("e.g. Product ID, Address, Note") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("custom_field_title_$index")
                            )
                            OutlinedTextField(
                                value = field.value,
                                onValueChange = { onUpdateField(field.id, field.title, it) },
                                label = { Text("Field Value (supports multiline)") },
                                placeholder = { Text("Enter value…") },
                                minLines = 2,
                                maxLines = 6,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("custom_field_value_$index")
                            )
                        }
                    }
                }

                // Add Field button
                FilledTonalButton(
                    onClick = onAddField,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("add_custom_field_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Add Field")
                }

                // Live Payload Preview
                if (livePreview.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                            .padding(14.dp)
                    ) {
                        Text(
                            text = "LIVE ${outputFormat.label.uppercase()} PREVIEW",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = livePreview,
                            fontFamily = JetBrainsMono,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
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

                GradientPrimaryButton(
                    text = "Generate Custom QR Code",
                    icon = Icons.Default.QrCode2,
                    onClick = onGenerate,
                    testTag = "generate_custom_qr_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (output != null) {
            GeneratedQrPreviewCard(
                output = output,
                customization = customization,
                filePrefix = "Custom_QR",
                onCustomizationChange = onCustomizationChange,
                onPickCustomLogo = onPickCustomLogo,
                onRegenerate = onGenerate,
                onEdit = onClearOutput,
                onNotify = onNotify
            )
        }

        Spacer(Modifier.height(16.dp))
    }
}
