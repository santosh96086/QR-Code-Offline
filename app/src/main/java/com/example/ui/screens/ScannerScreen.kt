package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandCyan
import com.example.ui.theme.BrandPurple
import com.example.util.DecodedBarcode
import com.example.util.ExportAndShareUtils
import com.example.util.QrEngine
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun ScannerScreen(
    isScanningPaused: Boolean,
    isDecodingGallery: Boolean,
    hapticOnScan: Boolean,
    isActivePage: Boolean,
    onBarcodeScanned: (DecodedBarcode) -> Unit,
    onGalleryImageSelected: (android.net.Uri) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var useFrontCamera by remember { mutableStateOf(false) }
    var torchEnabled by remember { mutableStateOf(false) }
    var hasTorch by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            onNotify("Camera permission is required for live scanning. You can also scan from Gallery.")
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onGalleryImageSelected(uri)
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(torchEnabled, cameraRef, useFrontCamera) {
        val cam = cameraRef
        if (cam != null && cam.cameraInfo.hasFlashUnit() && !useFrontCamera) {
            runCatching { cam.cameraControl.enableTorch(torchEnabled) }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070B16))
    ) {
        if (hasCameraPermission && cameraError == null) {
            if (isActivePage) {
                CameraPreviewWithAnalyzer(
                    useFrontCamera = useFrontCamera,
                    isPaused = isScanningPaused || isDecodingGallery,
                    onCameraReady = { cam ->
                        cameraRef = cam
                        hasTorch = cam.cameraInfo.hasFlashUnit() && !useFrontCamera
                        if (useFrontCamera) torchEnabled = false
                    },
                    onError = { msg -> cameraError = msg },
                    onBarcodeDetected = { decoded ->
                        if (hapticOnScan) {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        }
                        onBarcodeScanned(decoded)
                    }
                )
            }

            // Sleek animated viewfinder overlay
            ScannerViewfinderOverlay(isPaused = isScanningPaused || isDecodingGallery)
        } else {
            CameraFallbackCard(
                errorMessage = cameraError,
                onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onOpenSettings = {
                    ExportAndShareUtils.openAppSettings(context)
                },
                onPickFromGallery = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
            )
        }

        // Top instructional pill
        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 18.dp, start = 20.dp, end = 20.dp),
            shape = RoundedCornerShape(50.dp),
            color = Color(0xFF0F172A).copy(alpha = 0.72f)
        ) {
            Text(
                text = if (isDecodingGallery) "Scanning image offline…" else "Align any QR code or barcode inside the frame",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
            )
        }

        // Decoding spinner overlay
        if (isDecodingGallery) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                        Spacer(Modifier.width(14.dp))
                        Text(
                            text = "Decoding image…",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
            }
        }

        // Floating scanner controls dock
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 26.dp, start = 20.dp, end = 20.dp),
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF0F172A).copy(alpha = 0.84f),
            tonalElevation = 8.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ScannerControlPill(
                    icon = if (torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                    label = stringResource(R.string.flash_toggle),
                    active = torchEnabled,
                    enabled = hasTorch && hasCameraPermission && !useFrontCamera,
                    testTag = "scanner_flash_button",
                    onClick = { torchEnabled = !torchEnabled }
                )
                ScannerControlPill(
                    icon = Icons.Default.PhotoLibrary,
                    label = stringResource(R.string.scan_from_gallery),
                    active = false,
                    enabled = !isDecodingGallery,
                    testTag = "scanner_gallery_button",
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
                ScannerControlPill(
                    icon = Icons.Default.Cameraswitch,
                    label = stringResource(R.string.switch_camera),
                    active = useFrontCamera,
                    enabled = hasCameraPermission,
                    testTag = "scanner_flip_camera_button",
                    onClick = {
                        useFrontCamera = !useFrontCamera
                        if (useFrontCamera) torchEnabled = false
                    }
                )
            }
        }
    }
}

@Composable
private fun ScannerControlPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val bgColor = when {
        !enabled -> Color.White.copy(alpha = 0.06f)
        active -> BrandBlue
        else -> Color.White.copy(alpha = 0.14f)
    }
    val fgColor = when {
        !enabled -> Color.White.copy(alpha = 0.35f)
        else -> Color.White
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(20.dp),
        color = bgColor,
        modifier = Modifier
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fgColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fgColor,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun CameraPreviewWithAnalyzer(
    useFrontCamera: Boolean,
    isPaused: Boolean,
    onCameraReady: (Camera) -> Unit,
    onError: (String) -> Unit,
    onBarcodeDetected: (DecodedBarcode) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
    val pausedFlag = remember { AtomicBoolean(isPaused) }
    pausedFlag.set(isPaused)

    DisposableEffect(Unit) {
        onDispose {
            analyzerExecutor.shutdown()
        }
    }

    LaunchedEffect(useFrontCamera, lifecycleOwner) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            try {
                val cameraProvider = providerFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

                analysis.setAnalyzer(analyzerExecutor) { imageProxy ->
                    try {
                        if (!pausedFlag.get()) {
                            val yBytes = extractYPlane(imageProxy)
                            if (yBytes != null) {
                                val decoded = QrEngine.decodeFromYuvPlane(
                                    yData = yBytes,
                                    width = imageProxy.width,
                                    height = imageProxy.height,
                                    rotationDegrees = imageProxy.imageInfo.rotationDegrees
                                )
                                if (decoded != null && !pausedFlag.get()) {
                                    pausedFlag.set(true)
                                    ContextCompat.getMainExecutor(context).execute {
                                        onBarcodeDetected(decoded)
                                    }
                                }
                            }
                        }
                    } finally {
                        imageProxy.close()
                    }
                }

                val selector = if (useFrontCamera && cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

                cameraProvider.unbindAll()
                val camera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    selector,
                    preview,
                    analysis
                )
                onCameraReady(camera)
            } catch (e: Exception) {
                onError(e.message ?: "Camera is unavailable on this device.")
            }
        }, ContextCompat.getMainExecutor(context))
    }

    AndroidView(
        factory = { previewView },
        modifier = Modifier.fillMaxSize()
    )
}

private fun extractYPlane(imageProxy: ImageProxy): ByteArray? {
    val plane = imageProxy.planes.firstOrNull() ?: return null
    val buffer = plane.buffer
    val width = imageProxy.width
    val height = imageProxy.height
    val rowStride = plane.rowStride
    val pixelStride = plane.pixelStride
    val out = ByteArray(width * height)

    buffer.rewind()
    if (pixelStride == 1 && rowStride == width) {
        buffer.get(out, 0, minOf(out.size, buffer.remaining()))
        return out
    }
    var outIndex = 0
    for (row in 0 until height) {
        val rowStart = row * rowStride
        for (col in 0 until width) {
            val pos = rowStart + col * pixelStride
            if (pos < buffer.limit()) {
                out[outIndex++] = buffer.get(pos)
            }
        }
    }
    return out
}

@Composable
private fun ScannerViewfinderOverlay(isPaused: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "laser_scan")
    val laserProgress by infiniteTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laser_pos"
    )

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    ) {
        val boxSide = minOf(size.width, size.height) * 0.66f
        val left = (size.width - boxSide) / 2f
        val top = (size.height - boxSide) / 2f - size.height * 0.04f
        val cornerRad = 26.dp.toPx()

        // Dim outer area
        drawRect(color = Color.Black.copy(alpha = 0.50f))

        // Clear viewfinder cutout
        drawRoundRect(
            color = Color.Transparent,
            topLeft = Offset(left, top),
            size = Size(boxSide, boxSide),
            cornerRadius = CornerRadius(cornerRad, cornerRad),
            blendMode = BlendMode.Clear
        )

        // Subtle outer border
        drawRoundRect(
            color = Color.White.copy(alpha = 0.25f),
            topLeft = Offset(left, top),
            size = Size(boxSide, boxSide),
            cornerRadius = CornerRadius(cornerRad, cornerRad),
            style = Stroke(width = 1.5.dp.toPx())
        )

        // Glowing blue-purple corner brackets
        val bracketLen = 34.dp.toPx()
        val strokeW = 4.5.dp.toPx()
        val bracketBrush = Brush.linearGradient(
            colors = listOf(BrandCyan, BrandBlue, BrandPurple)
        )

        // Top-left
        drawLine(bracketBrush, Offset(left, top + cornerRad), Offset(left, top + bracketLen), strokeW, StrokeCap.Round)
        drawLine(bracketBrush, Offset(left + cornerRad, top), Offset(left + bracketLen, top), strokeW, StrokeCap.Round)
        // Top-right
        drawLine(bracketBrush, Offset(left + boxSide - bracketLen, top), Offset(left + boxSide - cornerRad, top), strokeW, StrokeCap.Round)
        drawLine(bracketBrush, Offset(left + boxSide, top + cornerRad), Offset(left + boxSide, top + bracketLen), strokeW, StrokeCap.Round)
        // Bottom-left
        drawLine(bracketBrush, Offset(left, top + boxSide - bracketLen), Offset(left, top + boxSide - cornerRad), strokeW, StrokeCap.Round)
        drawLine(bracketBrush, Offset(left + cornerRad, top + boxSide), Offset(left + bracketLen, top + boxSide), strokeW, StrokeCap.Round)
        // Bottom-right
        drawLine(bracketBrush, Offset(left + boxSide - bracketLen, top + boxSide), Offset(left + boxSide - cornerRad, top + boxSide), strokeW, StrokeCap.Round)
        drawLine(bracketBrush, Offset(left + boxSide, top + boxSide - bracketLen), Offset(left + boxSide, top + boxSide - cornerRad), strokeW, StrokeCap.Round)

        // Animated laser line when actively scanning
        if (!isPaused) {
            val y = top + boxSide * laserProgress
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, BrandCyan, BrandPurple, Color.Transparent),
                    startX = left + 16.dp.toPx(),
                    endX = left + boxSide - 16.dp.toPx()
                ),
                start = Offset(left + 16.dp.toPx(), y),
                end = Offset(left + boxSide - 16.dp.toPx(), y),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun CameraFallbackCard(
    errorMessage: String?,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onPickFromGallery: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0F172A), Color(0xFF1E1B4B), Color(0xFF0B1020))
                )
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.QrCodeScanner,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = if (errorMessage != null) "Camera Unavailable" else stringResource(R.string.camera_permission_title),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = errorMessage ?: stringResource(R.string.camera_permission_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                if (errorMessage == null) {
                    GradientPrimaryButton(
                        text = stringResource(R.string.allow_camera),
                        onClick = onRequestPermission,
                        testTag = "allow_camera_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_camera_settings_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.open_app_settings))
                    }
                    Spacer(Modifier.height(10.dp))
                }
                OutlinedButton(
                    onClick = onPickFromGallery,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("fallback_gallery_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Scan QR from Gallery Instead")
                }
            }
        }
    }
}
