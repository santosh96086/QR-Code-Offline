package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import java.io.File
import java.io.FileOutputStream

object AppContactInfo {
    const val APP_NAME = "QR Code Offline"
    const val TAGLINE = "Scan • Create • Share"
    const val OWNER_NAME = "Santosh Kumar"
    const val SUPPORT_EMAIL = "santosh96086@gmail.com"
    const val SUPPORT_MOBILE = "9798968971"
    const val SUPPORT_WHATSAPP_NUMBER = "919798968971"
    const val APP_VERSION = "1.0.0"
    const val DOWNLOAD_LINK_PLACEHOLDER = "[APP_DOWNLOAD_LINK]"

    const val SHARE_APP_MESSAGE =
        "Download QR Code Offline!\n\n" +
            "Scan QR Codes and Barcodes, create your own QR Codes, generate custom QR Codes and share them easily.\n\n" +
            "Features:\n\n" +
            "• QR Code Scanner\n" +
            "• Barcode Scanner\n" +
            "• QR Code Generator\n" +
            "• Custom QR Generator\n" +
            "• Offline Scanning\n" +
            "• QR Download and Sharing\n\n" +
            "App Name: QR Code Offline\n\n" +
            "Download: $DOWNLOAD_LINK_PLACEHOLDER"
}

object ExportAndShareUtils {

    fun copyToClipboard(context: Context, label: String, text: String): Boolean {
        return runCatching {
            val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            manager.setPrimaryClip(ClipData.newPlainText(label, text))
            true
        }.getOrDefault(false)
    }

    fun sharePlainText(context: Context, title: String, text: String): Result<Unit> = runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun shareApp(context: Context): Result<Unit> = sharePlainText(
        context = context,
        title = "Share ${AppContactInfo.APP_NAME}",
        text = AppContactInfo.SHARE_APP_MESSAGE
    )

    fun savePngToGallery(context: Context, bitmap: Bitmap, filePrefix: String = "QR_Offline"): Result<String> =
        runCatching {
            val fileName = "${filePrefix}_${System.currentTimeMillis()}.png"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/QRCodeOffline")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Unable to create gallery entry.")
                resolver.openOutputStream(uri)?.use { stream ->
                    check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                        "PNG compression failed."
                    }
                } ?: error("Unable to open gallery output stream.")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Saved to Pictures/QRCodeOffline/$fileName"
            } else {
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                    ?: context.filesDir
                val outDir = File(dir, "QRCodeOffline").apply { mkdirs() }
                val file = File(outDir, fileName)
                FileOutputStream(file).use { stream ->
                    check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                        "PNG compression failed."
                    }
                }
                "Saved to ${file.absolutePath}"
            }
        }

    fun saveSvgToDownloads(context: Context, svgContent: String, filePrefix: String = "QR_Offline"): Result<String> =
        runCatching {
            val fileName = "${filePrefix}_${System.currentTimeMillis()}.svg"
            val bytes = svgContent.toByteArray(Charsets.UTF_8)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "image/svg+xml")
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/QRCodeOffline")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: error("Unable to create Downloads entry.")
                resolver.openOutputStream(uri)?.use { it.write(bytes) }
                    ?: error("Unable to open Downloads output stream.")
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Saved to Downloads/QRCodeOffline/$fileName"
            } else {
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                    ?: context.filesDir
                val outDir = File(dir, "QRCodeOffline").apply { mkdirs() }
                val file = File(outDir, fileName)
                file.writeBytes(bytes)
                "Saved to ${file.absolutePath}"
            }
        }

    fun shareQrPng(context: Context, bitmap: Bitmap, payloadSummary: String): Result<Unit> = runCatching {
        val cacheDir = File(context.cacheDir, "qr_share").apply { mkdirs() }
        // Clean stale share files
        cacheDir.listFiles()?.forEach { file ->
            if (System.currentTimeMillis() - file.lastModified() > 60 * 60 * 1000) {
                file.delete()
            }
        }
        val file = File(cacheDir, "qr_code_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { stream ->
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                "Unable to compress QR image."
            }
        }
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, payloadSummary.take(180))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, "Share QR Code").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun openExternalUrl(context: Context, url: String): Result<Unit> = runCatching {
        val normalized = ContentClassifier.normalizeUrlForBrowser(url)
        val intent = Intent(Intent.ACTION_VIEW, normalized.toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openSupportEmail(
        context: Context,
        subject: String = "QR Code Offline – Support Request",
        body: String = ""
    ): Result<Unit> = runCatching {
        val encodedSubject = Uri.encode(subject)
        val encodedBody = Uri.encode(body)
        val uri = "mailto:${AppContactInfo.SUPPORT_EMAIL}?subject=$encodedSubject&body=$encodedBody".toUri()
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openDialer(context: Context, phone: String = AppContactInfo.SUPPORT_MOBILE): Result<Unit> = runCatching {
        val safePhone = phone.filter { it.isDigit() || it == '+' }
        val intent = Intent(Intent.ACTION_DIAL, "tel:$safePhone".toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openWhatsAppSupport(context: Context): Result<Unit> = runCatching {
        val message = Uri.encode("Hello Santosh Kumar, I need help regarding the QR Code Offline application.")
        val url = "https://wa.me/${AppContactInfo.SUPPORT_WHATSAPP_NUMBER}?text=$message"
        val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openAppSettings(context: Context): Result<Unit> = runCatching {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
