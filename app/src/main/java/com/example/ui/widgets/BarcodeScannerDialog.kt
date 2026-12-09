package com.example.ui.widgets

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.core.config.AppConfig
import com.example.ui.theme.LocalAppSemanticColors
import com.example.ui.theme.MonoFontFamily
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

data class ScannerLastFeedback(
    val code: String,
    val formatLabel: String,
    val statusText: String,
    val foundInSession: Boolean,
    val alreadyDone: Boolean = false,
)

@Composable
fun BarcodeScannerDialog(
    title: String = "Scanner de Código e QR",
    allowContinuousMode: Boolean = true,
    lastFeedback: ScannerLastFeedback? = null,
    onBarcodeDetected: (code: String, formatLabel: String, continuousMode: Boolean) -> Unit,
    onRegisterUnknownBarcode: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val semantic = LocalAppSemanticColors.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var torchEnabled by remember { mutableStateOf(false) }
    var continuousMode by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var lastCodeTimeMillis by remember { mutableLongStateOf(0L) }
    var lastScannedValue by remember { mutableStateOf("") }

    val latestOnDetected by rememberUpdatedState(onBarcodeDetected)
    val latestContinuous by rememberUpdatedState(continuousMode)

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(torchEnabled, boundCamera) {
        runCatching {
            boundCamera?.cameraControl?.enableTorch(torchEnabled)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("barcode_scanner_dialog"),
            color = MaterialTheme.colorScheme.background,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (hasCameraPermission && cameraError == null) {
                    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
                    val scannerClient = remember {
                        val options = BarcodeScannerOptions.Builder()
                            .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
                            .build()
                        BarcodeScanning.getClient(options)
                    }
                    val previewView = remember {
                        PreviewView(context).apply {
                            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        }
                    }

                    DisposableEffect(lifecycleOwner) {
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                        val mainExecutor = ContextCompat.getMainExecutor(context)
                        var providerRef: ProcessCameraProvider? = null
                        var isDisposed = false

                        val listener = Runnable {
                            if (isDisposed) return@Runnable
                            runCatching {
                                val provider = cameraProviderFuture.get()
                                if (isDisposed) return@runCatching
                                providerRef = provider

                                val selector = when {
                                    provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) ->
                                        CameraSelector.DEFAULT_BACK_CAMERA
                                    provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) ->
                                        CameraSelector.DEFAULT_FRONT_CAMERA
                                    else -> {
                                        cameraError = "Nenhuma câmera disponível neste dispositivo."
                                        return@runCatching
                                    }
                                }

                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }

                                val imageAnalysis = ImageAnalysis.Builder()
                                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                    .build()

                                imageAnalysis.setAnalyzer(
                                    analysisExecutor,
                                    BarcodeMlKitAnalyzer(
                                        scanner = scannerClient,
                                        onDetected = { rawValue, formatLabel ->
                                            mainExecutor.execute {
                                                if (isDisposed) return@execute
                                                val now = System.currentTimeMillis()
                                                val isSameRecent = rawValue == lastScannedValue &&
                                                    (now - lastCodeTimeMillis) < (AppConfig.SCANNER_DEBOUNCE_MS * 2L)
                                                val withinDebounce = (now - lastCodeTimeMillis) < AppConfig.SCANNER_DEBOUNCE_MS
                                                if (!withinDebounce && !isSameRecent) {
                                                    lastCodeTimeMillis = now
                                                    lastScannedValue = rawValue
                                                    latestOnDetected(rawValue, formatLabel, latestContinuous)
                                                }
                                            }
                                        },
                                    ),
                                )

                                provider.unbindAll()
                                boundCamera = provider.bindToLifecycle(
                                    lifecycleOwner,
                                    selector,
                                    preview,
                                    imageAnalysis,
                                )
                            }.onFailure { err ->
                                if (!isDisposed) {
                                    cameraError = err.message ?: "Não foi possível iniciar a câmera."
                                }
                            }
                        }
                        cameraProviderFuture.addListener(listener, mainExecutor)

                        onDispose {
                            isDisposed = true
                            runCatching { boundCamera?.cameraControl?.enableTorch(false) }
                            runCatching { providerRef?.unbindAll() }
                            boundCamera = null
                            runCatching { scannerClient.close() }
                            runCatching { analysisExecutor.shutdownNow() }
                        }
                    }

                    AndroidView(
                        factory = { previewView },
                        modifier = Modifier.fillMaxSize(),
                    )

                    ScannerReticleOverlay(
                        accentColor = MaterialTheme.colorScheme.primary,
                        laserColor = semantic.critical,
                        scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.56f),
                    )
                } else {
                    ScannerPermissionFallback(
                        hasCameraPermission = hasCameraPermission,
                        cameraError = cameraError,
                        onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        onDismiss = onDismiss,
                    )
                }

                // Barra superior de controles
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.QrCodeScanner,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (hasCameraPermission && cameraError == null) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                            ) {
                                IconButton(
                                    onClick = { torchEnabled = !torchEnabled },
                                    modifier = Modifier.testTag("scanner_torch_btn"),
                                ) {
                                    Icon(
                                        imageVector = if (torchEnabled) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                                        contentDescription = if (torchEnabled) "Desligar lanterna" else "Ligar lanterna",
                                        tint = if (torchEnabled) semantic.warning else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("scanner_close_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Fechar scanner",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                // Painel inferior: Modo contínuo + resultado da leitura
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (lastFeedback != null) {
                        val containerBg = when {
                            lastFeedback.foundInSession && lastFeedback.alreadyDone -> semantic.warningContainer
                            lastFeedback.foundInSession -> semantic.successContainer
                            else -> semantic.criticalContainer
                        }
                        val contentFg = when {
                            lastFeedback.foundInSession && lastFeedback.alreadyDone -> semantic.onWarningContainer
                            lastFeedback.foundInSession -> semantic.onSuccessContainer
                            else -> semantic.onCriticalContainer
                        }

                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = containerBg),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("scanner_feedback_card"),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = lastFeedback.code,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = contentFg,
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = contentFg.copy(alpha = 0.14f),
                                    ) {
                                        Text(
                                            text = lastFeedback.formatLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = contentFg,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = lastFeedback.statusText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = contentFg,
                                )
                                if (!lastFeedback.foundInSession && onRegisterUnknownBarcode != null) {
                                    Button(
                                        onClick = { onRegisterUnknownBarcode(lastFeedback.code) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("scanner_register_unknown_btn"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AddShoppingCart,
                                            contentDescription = "Cadastrar ou vincular EAN",
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text("Cadastrar / Vincular este EAN")
                                    }
                                }
                            }
                        }
                    }

                    if (allowContinuousMode) {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Leitura Contínua",
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        text = if (continuousMode) {
                                            "Mantém a câmera aberta para bipar vários itens"
                                        } else {
                                            "Fecha automaticamente após localizar o código"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = continuousMode,
                                    onCheckedChange = { continuousMode = it },
                                    modifier = Modifier.testTag("scanner_continuous_switch"),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScannerReticleOverlay(
    accentColor: Color,
    laserColor: Color,
    scrimColor: Color,
) {
    val transition = rememberInfiniteTransition(label = "scanner_laser")
    val laserProgress by transition.animateFloat(
        initialValue = 0.1f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "laser_y",
    )

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
    ) {
        drawRect(color = scrimColor)

        val frameWidth = (size.width * 0.78f).coerceAtMost(720f)
        val frameHeight = (frameWidth * 0.62f).coerceAtMost(size.height * 0.42f)
        val left = (size.width - frameWidth) / 2f
        val top = (size.height - frameHeight) / 2.2f

        drawRoundRect(
            color = Color.Transparent,
            topLeft = Offset(left, top),
            size = Size(frameWidth, frameHeight),
            cornerRadius = CornerRadius(32f, 32f),
            blendMode = BlendMode.Clear,
        )

        drawRoundRect(
            color = accentColor,
            topLeft = Offset(left, top),
            size = Size(frameWidth, frameHeight),
            cornerRadius = CornerRadius(32f, 32f),
            style = Stroke(width = 5f),
        )

        val laserY = top + (frameHeight * laserProgress)
        drawLine(
            color = laserColor.copy(alpha = 0.30f),
            start = Offset(left + 16f, laserY),
            end = Offset(left + frameWidth - 16f, laserY),
            strokeWidth = 10f,
        )
        drawLine(
            color = laserColor,
            start = Offset(left + 20f, laserY),
            end = Offset(left + frameWidth - 20f, laserY),
            strokeWidth = 4.5f,
        )
    }
}

@Composable
private fun ScannerPermissionFallback(
    hasCameraPermission: Boolean,
    cameraError: String?,
    onRequestPermission: () -> Unit,
    onDismiss: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.CameraAlt,
                    contentDescription = "Permissão de câmera",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp),
                )
                Text(
                    text = if (!hasCameraPermission) {
                        "Permissão de Câmera Necessária"
                    } else {
                        "Câmera Indisponível"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = cameraError ?: "Autorize o acesso à câmera para ler códigos de barras (EAN/Code 128) e QR Codes diretamente na conferência.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                if (!hasCameraPermission) {
                    Button(
                        onClick = onRequestPermission,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("scanner_grant_permission_btn"),
                    ) {
                        Text("Permitir Câmera")
                    }
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("scanner_fallback_manual_btn"),
                ) {
                    Text("Digitar Código Manualmente")
                }
            }
        }
    }
}

private class BarcodeMlKitAnalyzer(
    private val scanner: com.google.mlkit.vision.barcode.BarcodeScanner,
    private val onDetected: (String, String) -> Unit,
) : ImageAnalysis.Analyzer {

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: androidx.camera.core.ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }
        try {
            val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    val hit = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }
                    val raw = hit?.rawValue?.trim()
                    if (!raw.isNullOrBlank()) {
                        onDetected(raw, formatName(hit.format))
                    }
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        } catch (_: Throwable) {
            imageProxy.close()
        }
    }

    private fun formatName(format: Int): String = when (format) {
        Barcode.FORMAT_EAN_13 -> "EAN-13"
        Barcode.FORMAT_EAN_8 -> "EAN-8"
        Barcode.FORMAT_CODE_128 -> "Code 128"
        Barcode.FORMAT_CODE_39 -> "Code 39"
        Barcode.FORMAT_CODE_93 -> "Code 93"
        Barcode.FORMAT_UPC_A -> "UPC-A"
        Barcode.FORMAT_UPC_E -> "UPC-E"
        Barcode.FORMAT_QR_CODE -> "QR Code"
        Barcode.FORMAT_ITF -> "ITF"
        Barcode.FORMAT_DATA_MATRIX -> "Data Matrix"
        else -> "Código"
    }
}
