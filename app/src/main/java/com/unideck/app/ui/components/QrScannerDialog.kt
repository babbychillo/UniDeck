package com.unideck.app.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.unideck.app.backup.BackupManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun ImportTimetableCodeDialog(
    onDismiss: () -> Unit,
    onImportShareCode: (String) -> Boolean
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var codeInput by remember { mutableStateOf("") }
    var decodeError by remember { mutableStateOf<String?>(null) }
    var showCameraScanner by remember { mutableStateOf(false) }

    val qrImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val decoded = decodeQrFromUri(context, uri)
                if (decoded == null) {
                    decodeError = "No QR code found in that image"
                } else if (onImportShareCode(decoded)) {
                    onDismiss()
                } else {
                    decodeError = "QR code is not a valid UniDeck timetable"
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Import Timetable Code",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Scan a classmate's QR code, pick a QR image from your gallery, or paste a UniDeck share code (UNIDECK1:...).",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = {
                        codeInput = it
                        decodeError = null
                    },
                    label = { Text("Share code") },
                    placeholder = { Text("UNIDECK1:...") },
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("import_share_code_input")
                )
                if (decodeError != null) {
                    Text(
                        text = decodeError!!,
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.error
                    )
                }
                FilledTonalButton(
                    onClick = {
                        haptics.tick()
                        decodeError = null
                        showCameraScanner = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scan_qr_camera_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.QrCodeScanner,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "Scan QR with Camera",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
                OutlinedButton(
                    onClick = {
                        haptics.tick()
                        qrImagePicker.launch("image/*")
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pick_qr_image_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Image,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "Pick QR Image from Gallery",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    haptics.confirm()
                    if (onImportShareCode(codeInput)) {
                        onDismiss()
                    } else {
                        decodeError = "Invalid UniDeck share code"
                    }
                },
                enabled = codeInput.isNotBlank(),
                modifier = Modifier.testTag("confirm_import_share_code_button")
            ) {
                Text("Import")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )

    if (showCameraScanner) {
        QrScannerDialog(
            onDismiss = { showCameraScanner = false },
            onQrScanned = { scannedText ->
                showCameraScanner = false
                if (onImportShareCode(scannedText)) {
                    onDismiss()
                } else {
                    decodeError = "QR code is not a valid UniDeck timetable"
                }
            }
        )
    }
}

private enum class QrScanState {
    SCANNING,
    VALID_FOUND,
    INVALID_QR
}

@Composable
fun QrScannerDialog(
    onDismiss: () -> Unit,
    onQrScanned: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDenied by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        permissionDenied = !granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            color = Color.Black,
            modifier = Modifier.fillMaxSize()
        ) {
            if (hasCameraPermission) {
                var torchEnabled by remember { mutableStateOf(false) }
                var boundCamera by remember { mutableStateOf<Camera?>(null) }
                var scanState by remember { mutableStateOf(QrScanState.SCANNING) }
                var pendingValidQr by remember { mutableStateOf<String?>(null) }
                val isLockedOn = remember { AtomicBoolean(false) }
                val frameScale = remember { Animatable(1f) }
                val frameShakeX = remember { Animatable(0f) }
                val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
                val previewView = remember {
                    PreviewView(context).apply {
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    }
                }

                LaunchedEffect(scanState, pendingValidQr) {
                    when (scanState) {
                        QrScanState.VALID_FOUND -> {
                            val validText = pendingValidQr ?: return@LaunchedEffect
                            haptics.confirm()
                            launch {
                                frameScale.animateTo(
                                    targetValue = 1.06f,
                                    animationSpec = spring(
                                        dampingRatio = 0.55f,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                                frameScale.animateTo(
                                    targetValue = 1f,
                                    animationSpec = spring(
                                        dampingRatio = 0.7f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                            delay(320L)
                            onQrScanned(validText)
                        }
                        QrScanState.INVALID_QR -> {
                            haptics.reject()
                            val shakeOffsets = listOf(18f, -18f, 12f, -12f, 6f, 0f)
                            for (dx in shakeOffsets) {
                                frameShakeX.animateTo(dx, animationSpec = tween(durationMillis = 40))
                            }
                            delay(660L)
                            pendingValidQr = null
                            scanState = QrScanState.SCANNING
                            isLockedOn.set(false)
                        }
                        QrScanState.SCANNING -> Unit
                    }
                }

                DisposableEffect(lifecycleOwner) {
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                    val mainExecutor = ContextCompat.getMainExecutor(context)
                    var cameraProvider: ProcessCameraProvider? = null

                    cameraProviderFuture.addListener({
                        runCatching {
                            val provider = cameraProviderFuture.get()
                            cameraProvider = provider
                            val preview = Preview.Builder().build().apply {
                                surfaceProvider = previewView.surfaceProvider
                            }
                            val analysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                                .apply {
                                    setAnalyzer(analysisExecutor) { imageProxy ->
                                        try {
                                            if (!isLockedOn.get()) {
                                                val decoded = decodeQrFromImageProxy(imageProxy)
                                                if (decoded != null && isLockedOn.compareAndSet(false, true)) {
                                                    val isValid = BackupManager.decodeSharedTimetableCode(decoded).isSuccess
                                                    mainExecutor.execute {
                                                        if (isValid) {
                                                            pendingValidQr = decoded
                                                            scanState = QrScanState.VALID_FOUND
                                                        } else {
                                                            scanState = QrScanState.INVALID_QR
                                                        }
                                                    }
                                                }
                                            }
                                        } finally {
                                            imageProxy.close()
                                        }
                                    }
                                }
                            provider.unbindAll()
                            val camera = provider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                analysis
                            )
                            boundCamera = camera
                        }
                    }, mainExecutor)

                    onDispose {
                        runCatching { cameraProvider?.unbindAll() }
                        analysisExecutor.shutdown()
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                ) {
                    AndroidView(
                        factory = { previewView },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Dimmed scrim with Offscreen compositing so BlendMode.Clear reveals only the camera preview
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    ) {
                        drawRect(color = Color.Black.copy(alpha = 0.52f))
                        val boxSize = size.minDimension * 0.66f
                        val left = (size.width - boxSize) / 2f
                        val top = (size.height - boxSize) / 2f
                        val corner = 24.dp.toPx()

                        drawRoundRect(
                            color = Color.Transparent,
                            topLeft = Offset(left, top),
                            size = Size(boxSize, boxSize),
                            cornerRadius = CornerRadius(corner, corner),
                            blendMode = BlendMode.Clear
                        )
                    }

                    // Animated rounded-rectangle viewfinder border
                    val targetFrameColor = when (scanState) {
                        QrScanState.SCANNING -> cs.primary
                        QrScanState.VALID_FOUND -> Color(0xFF4CAF50)
                        QrScanState.INVALID_QR -> cs.error
                    }
                    val frameColor by animateColorAsState(
                        targetValue = targetFrameColor,
                        animationSpec = tween(durationMillis = 180),
                        label = "qrFrameColor"
                    )
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val boxSize = size.minDimension * 0.66f
                        val left = (size.width - boxSize) / 2f
                        val top = (size.height - boxSize) / 2f
                        val corner = 24.dp.toPx()
                        val centerPivot = Offset(left + boxSize / 2f, top + boxSize / 2f)

                        translate(left = frameShakeX.value) {
                            scale(scale = frameScale.value, pivot = centerPivot) {
                                drawRoundRect(
                                    color = frameColor,
                                    topLeft = Offset(left, top),
                                    size = Size(boxSize, boxSize),
                                    cornerRadius = CornerRadius(corner, corner),
                                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                        }
                    }

                    // Centered spring-scaled checkmark badge on valid QR detection
                    AnimatedVisibility(
                        visible = scanState == QrScanState.VALID_FOUND,
                        enter = fadeIn(tween(120)) + scaleIn(
                            initialScale = 0.5f,
                            animationSpec = spring(
                                dampingRatio = 0.55f,
                                stiffness = Spring.StiffnessMedium
                            )
                        ),
                        exit = fadeOut(tween(100)) + scaleOut(targetScale = 0.8f),
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF4CAF50),
                            shadowElevation = 6.dp,
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Timetable found",
                                    tint = Color.White,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                    }

                    // Top controls: Close + Torch
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .align(Alignment.TopCenter),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.55f)
                        ) {
                            IconButton(
                                onClick = {
                                    haptics.tick()
                                    onDismiss()
                                },
                                modifier = Modifier.testTag("qr_scanner_close")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close scanner",
                                    tint = Color.White
                                )
                            }
                        }

                        if (boundCamera?.cameraInfo?.hasFlashUnit() == true) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.55f)
                            ) {
                                IconButton(
                                    onClick = {
                                        haptics.tick()
                                        val next = !torchEnabled
                                        torchEnabled = next
                                        boundCamera?.cameraControl?.enableTorch(next)
                                    },
                                    modifier = Modifier.testTag("qr_scanner_torch")
                                ) {
                                    Icon(
                                        imageVector = if (torchEnabled) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                                        contentDescription = "Toggle flash",
                                        tint = if (torchEnabled) cs.primary else Color.White
                                    )
                                }
                            }
                        }
                    }

                    // Bottom instruction pill
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = cs.surfaceContainerHigh.copy(alpha = 0.92f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 36.dp, start = 24.dp, end = 24.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val pillIcon = when (scanState) {
                                QrScanState.SCANNING -> Icons.Filled.QrCodeScanner
                                QrScanState.VALID_FOUND -> Icons.Filled.CheckCircle
                                QrScanState.INVALID_QR -> Icons.Filled.ErrorOutline
                            }
                            val pillTint = when (scanState) {
                                QrScanState.SCANNING -> cs.primary
                                QrScanState.VALID_FOUND -> Color(0xFF4CAF50)
                                QrScanState.INVALID_QR -> cs.error
                            }
                            val pillText = when (scanState) {
                                QrScanState.SCANNING -> "Point at a classmate's UniDeck QR"
                                QrScanState.VALID_FOUND -> "Timetable found"
                                QrScanState.INVALID_QR -> "Not a UniDeck QR"
                            }
                            Icon(
                                imageVector = pillIcon,
                                contentDescription = null,
                                tint = pillTint,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = pillText,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface
                            )
                        }
                    }
                }
            } else {
                // Permission prompt / denied fallback
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(cs.background)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCodeScanner,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = if (permissionDenied) "Camera Permission Needed" else "Requesting Camera Access",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = cs.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Allow camera access to scan a classmate's QR code in person, or close this to paste a code or pick a QR image from your gallery.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        if (permissionDenied) {
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Try Again")
                            }
                        }
                        TextButton(onClick = onDismiss) {
                            Text("Close")
                        }
                    }
                }
            }
        }
    }
}

private fun decodeQrFromImageProxy(imageProxy: ImageProxy): String? {
    val plane = imageProxy.planes.firstOrNull() ?: return null
    val buffer = plane.buffer
    val data = ByteArray(buffer.remaining())
    buffer.get(data)

    val rowStride = plane.rowStride
    val width = imageProxy.width
    val height = imageProxy.height
    if (width <= 0 || height <= 0 || rowStride < width) return null

    // Copy tightly if rowStride has padding bytes so ZXing PlanarYUVLuminanceSource reads clean rows
    val yData = if (rowStride == width) {
        data
    } else {
        ByteArray(width * height).also { out ->
            for (row in 0 until height) {
                val srcOffset = row * rowStride
                if (srcOffset + width <= data.size) {
                    System.arraycopy(data, srcOffset, out, row * width, width)
                }
            }
        }
    }

    return runCatching {
        val source = PlanarYUVLuminanceSource(
            yData,
            width,
            height,
            0,
            0,
            width,
            height,
            false
        )
        val bitmap = BinaryBitmap(HybridBinarizer(source))
        val hints = mapOf(
            DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
            DecodeHintType.CHARACTER_SET to "UTF-8"
        )
        QRCodeReader().decode(bitmap, hints).text
    }.getOrNull()
}
