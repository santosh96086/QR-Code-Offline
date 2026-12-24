package com.example.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.annotation.ColorInt
import androidx.core.graphics.ColorUtils
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.BitMatrix
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.util.EnumMap
import kotlin.math.min
import kotlin.math.roundToInt

enum class QrErrorLevel(val label: String, val zxing: ErrorCorrectionLevel) {
    LOW("L (7%)", ErrorCorrectionLevel.L),
    MEDIUM("M (15%)", ErrorCorrectionLevel.M),
    QUARTILE("Q (25%)", ErrorCorrectionLevel.Q),
    HIGH("H (30%)", ErrorCorrectionLevel.H)
}

data class DecodedBarcode(
    val content: String,
    val formatName: String
)

data class GeneratedQrOutput(
    val bitmap: Bitmap,
    val matrix: BitMatrix,
    val payload: String,
    val svg: String
)

object QrEngine {

    private val decodeHints: Map<DecodeHintType, Any> = EnumMap<DecodeHintType, Any>(DecodeHintType::class.java).apply {
        put(DecodeHintType.TRY_HARDER, true)
        put(DecodeHintType.CHARACTER_SET, "UTF-8")
        put(
            DecodeHintType.POSSIBLE_FORMATS,
            listOf(
                BarcodeFormat.QR_CODE,
                BarcodeFormat.DATA_MATRIX,
                BarcodeFormat.AZTEC,
                BarcodeFormat.PDF_417,
                BarcodeFormat.EAN_13,
                BarcodeFormat.EAN_8,
                BarcodeFormat.UPC_A,
                BarcodeFormat.UPC_E,
                BarcodeFormat.CODE_128,
                BarcodeFormat.CODE_39,
                BarcodeFormat.CODE_93,
                BarcodeFormat.ITF,
                BarcodeFormat.CODABAR
            )
        )
    }

    fun contrastRatio(@ColorInt fg: Int, @ColorInt bg: Int): Double {
        return ColorUtils.calculateContrast(fg, bg)
    }

    fun generateQr(
        payload: String,
        sizePx: Int = 1024,
        @ColorInt foregroundColor: Int = android.graphics.Color.BLACK,
        @ColorInt backgroundColor: Int = android.graphics.Color.WHITE,
        errorLevel: QrErrorLevel = QrErrorLevel.MEDIUM,
        centerLogo: Bitmap? = null,
        quietZoneModules: Int = 2
    ): Result<GeneratedQrOutput> = runCatching {
        val cleanPayload = payload.trimEnd()
        require(cleanPayload.isNotEmpty()) { "QR data cannot be empty." }

        // Automatically upgrade to High error correction when embedding a logo
        val effectiveEc = if (centerLogo != null) ErrorCorrectionLevel.H else errorLevel.zxing

        val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
            put(EncodeHintType.CHARACTER_SET, "UTF-8")
            put(EncodeHintType.ERROR_CORRECTION, effectiveEc)
            put(EncodeHintType.MARGIN, quietZoneModules)
        }

        val matrix = QRCodeWriter().encode(cleanPayload, BarcodeFormat.QR_CODE, 0, 0, hints)
        val bitmap = renderMatrixToBitmap(
            matrix = matrix,
            sizePx = sizePx,
            foregroundColor = foregroundColor,
            backgroundColor = backgroundColor,
            centerLogo = centerLogo
        )
        val svg = renderMatrixToSvg(
            matrix = matrix,
            foregroundColor = foregroundColor,
            backgroundColor = backgroundColor
        )
        GeneratedQrOutput(
            bitmap = bitmap,
            matrix = matrix,
            payload = cleanPayload,
            svg = svg
        )
    }

    private fun renderMatrixToBitmap(
        matrix: BitMatrix,
        sizePx: Int,
        @ColorInt foregroundColor: Int,
        @ColorInt backgroundColor: Int,
        centerLogo: Bitmap?
    ): Bitmap {
        val moduleCount = matrix.width
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(backgroundColor)

        val cellSize = sizePx.toFloat() / moduleCount.toFloat()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = foregroundColor
            style = Paint.Style.FILL
        }

        for (y in 0 until matrix.height) {
            val top = y * cellSize
            val bottom = (y + 1) * cellSize + 0.5f // avoid hairline gaps
            for (x in 0 until matrix.width) {
                if (matrix.get(x, y)) {
                    val left = x * cellSize
                    val right = (x + 1) * cellSize + 0.5f
                    canvas.drawRect(left, top, right, bottom, paint)
                }
            }
        }

        if (centerLogo != null) {
            val logoBoxSize = (sizePx * 0.21f).roundToInt()
            val pad = (logoBoxSize * 0.14f).roundToInt()
            val badgeSize = logoBoxSize + pad * 2
            val left = (sizePx - badgeSize) / 2f
            val top = (sizePx - badgeSize) / 2f
            val rect = RectF(left, top, left + badgeSize, top + badgeSize)

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = backgroundColor
                style = Paint.Style.FILL
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = foregroundColor
                style = Paint.Style.STROKE
                strokeWidth = (sizePx * 0.008f).coerceAtLeast(3f)
                alpha = 90
            }
            val corner = badgeSize * 0.22f
            canvas.drawRoundRect(rect, corner, corner, bgPaint)
            canvas.drawRoundRect(rect, corner, corner, borderPaint)

            val scaledLogo = Bitmap.createScaledBitmap(centerLogo, logoBoxSize, logoBoxSize, true)
            val logoLeft = (sizePx - logoBoxSize) / 2f
            val logoTop = (sizePx - logoBoxSize) / 2f
            val clipPath = Path().apply {
                addRoundRect(
                    RectF(logoLeft, logoTop, logoLeft + logoBoxSize, logoTop + logoBoxSize),
                    logoBoxSize * 0.18f,
                    logoBoxSize * 0.18f,
                    Path.Direction.CW
                )
            }
            canvas.save()
            canvas.clipPath(clipPath)
            canvas.drawBitmap(scaledLogo, logoLeft, logoTop, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
            canvas.restore()
            if (scaledLogo !== centerLogo) {
                scaledLogo.recycle()
            }
        }

        return bitmap
    }

    private fun renderMatrixToSvg(
        matrix: BitMatrix,
        @ColorInt foregroundColor: Int,
        @ColorInt backgroundColor: Int
    ): String {
        val w = matrix.width
        val h = matrix.height
        val fgHex = String.format("#%06X", 0xFFFFFF and foregroundColor)
        val bgHex = String.format("#%06X", 0xFFFFFF and backgroundColor)
        val sb = StringBuilder(w * h * 2)
        sb.append("""<?xml version="1.0" encoding="UTF-8"?>""").append('\n')
        sb.append("""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 $w $h" width="1024" height="1024" shape-rendering="crispEdges">""").append('\n')
        sb.append("""  <rect width="$w" height="$h" fill="$bgHex"/>""").append('\n')
        sb.append("""  <path fill="$fgHex" d="""")
        for (y in 0 until h) {
            var x = 0
            while (x < w) {
                if (matrix.get(x, y)) {
                    val startX = x
                    while (x < w && matrix.get(x, y)) x++
                    val run = x - startX
                    sb.append("M${startX},${y}h${run}v1h-${run}z")
                } else {
                    x++
                }
            }
        }
        sb.append(""""/>""").append('\n')
        sb.append("</svg>\n")
        return sb.toString()
    }

    fun decodeFromYuvPlane(
        yData: ByteArray,
        width: Int,
        height: Int,
        rotationDegrees: Int
    ): DecodedBarcode? {
        val (rotatedData, rotW, rotH) = when (rotationDegrees) {
            90 -> rotateYuv90(yData, width, height) toPair (height to width)
            180 -> rotateYuv180(yData, width, height) toPair (width to height)
            270 -> rotateYuv270(yData, width, height) toPair (height to width)
            else -> yData toPair (width to height)
        }

        val reader = MultiFormatReader().apply { setHints(decodeHints) }
        val source = PlanarYUVLuminanceSource(
            rotatedData.data,
            rotW,
            rotH,
            0,
            0,
            rotW,
            rotH,
            false
        )

        val candidates = listOf(
            BinaryBitmap(HybridBinarizer(source)),
            BinaryBitmap(GlobalHistogramBinarizer(source))
        )

        for (candidate in candidates) {
            try {
                val result = reader.decodeWithState(candidate)
                if (!result.text.isNullOrBlank()) {
                    return DecodedBarcode(
                        content = result.text,
                        formatName = formatDisplayName(result.barcodeFormat)
                    )
                }
            } catch (_: Exception) {
                // continue trying next binarizer
            } finally {
                reader.reset()
            }
        }
        return null
    }

    fun decodeFromBitmap(rawBitmap: Bitmap): DecodedBarcode? {
        // Scale overly large gallery images down for speed and OOM safety
        val maxSide = 1400
        val scale = if (rawBitmap.width > maxSide || rawBitmap.height > maxSide) {
            maxSide.toFloat() / maxOf(rawBitmap.width, rawBitmap.height).toFloat()
        } else {
            1f
        }
        val working = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                rawBitmap,
                (rawBitmap.width * scale).roundToInt().coerceAtLeast(1),
                (rawBitmap.height * scale).roundToInt().coerceAtLeast(1),
                true
            )
        } else {
            rawBitmap
        }

        val reader = MultiFormatReader().apply { setHints(decodeHints) }
        val rotations = listOf(0f, 90f, 180f, 270f)

        try {
            for (angle in rotations) {
                val rotated = if (angle == 0f) {
                    working
                } else {
                    val m = android.graphics.Matrix().apply { postRotate(angle) }
                    Bitmap.createBitmap(working, 0, 0, working.width, working.height, m, true)
                }
                val w = rotated.width
                val h = rotated.height
                val pixels = IntArray(w * h)
                rotated.getPixels(pixels, 0, w, 0, 0, w, h)
                val source = RGBLuminanceSource(w, h, pixels)

                val binarizers = listOf(
                    BinaryBitmap(HybridBinarizer(source)),
                    BinaryBitmap(GlobalHistogramBinarizer(source))
                )

                for (bitmap in binarizers) {
                    try {
                        val result = reader.decodeWithState(bitmap)
                        if (!result.text.isNullOrBlank()) {
                            return DecodedBarcode(
                                content = result.text,
                                formatName = formatDisplayName(result.barcodeFormat)
                            )
                        }
                    } catch (_: Exception) {
                        // try next
                    } finally {
                        reader.reset()
                    }
                }
                if (rotated !== working) {
                    rotated.recycle()
                }
            }
        } finally {
            if (working !== rawBitmap) {
                working.recycle()
            }
        }
        return null
    }

    private fun formatDisplayName(format: BarcodeFormat): String {
        return when (format) {
            BarcodeFormat.QR_CODE -> "QR Code"
            BarcodeFormat.DATA_MATRIX -> "Data Matrix"
            BarcodeFormat.AZTEC -> "Aztec"
            BarcodeFormat.PDF_417 -> "PDF417"
            BarcodeFormat.EAN_13 -> "EAN-13"
            BarcodeFormat.EAN_8 -> "EAN-8"
            BarcodeFormat.UPC_A -> "UPC-A"
            BarcodeFormat.UPC_E -> "UPC-E"
            BarcodeFormat.CODE_128 -> "Code 128"
            BarcodeFormat.CODE_39 -> "Code 39"
            BarcodeFormat.CODE_93 -> "Code 93"
            BarcodeFormat.ITF -> "ITF"
            BarcodeFormat.CODABAR -> "Codabar"
            else -> format.name.replace('_', ' ')
        }
    }

    private class RotatedPlane(val data: ByteArray)

    private infix fun ByteArray.toPair(dims: Pair<Int, Int>): Triple<RotatedPlane, Int, Int> {
        return Triple(RotatedPlane(this), dims.first, dims.second)
    }

    private fun rotateYuv90(data: ByteArray, width: Int, height: Int): ByteArray {
        val output = ByteArray(min(data.size, width * height))
        var i = 0
        for (x in 0 until width) {
            for (y in height - 1 downTo 0) {
                val idx = y * width + x
                if (i < output.size && idx < data.size) {
                    output[i++] = data[idx]
                }
            }
        }
        return output
    }

    private fun rotateYuv180(data: ByteArray, width: Int, height: Int): ByteArray {
        val length = min(data.size, width * height)
        val output = ByteArray(length)
        var i = 0
        for (idx in length - 1 downTo 0) {
            output[i++] = data[idx]
        }
        return output
    }

    private fun rotateYuv270(data: ByteArray, width: Int, height: Int): ByteArray {
        val output = ByteArray(min(data.size, width * height))
        var i = 0
        for (x in width - 1 downTo 0) {
            for (y in 0 until height) {
                val idx = y * width + x
                if (i < output.size && idx < data.size) {
                    output[i++] = data[idx]
                }
            }
        }
        return output
    }
}
