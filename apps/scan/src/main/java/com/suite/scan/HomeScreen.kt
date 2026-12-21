package com.suite.scan

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

private enum class ScanMode { Code, Text }

@Composable
fun HomeScreen(
    cameraGranted: Boolean,
    onRequestCamera: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val engine = remember { ScanEngine() }
    var mode by remember { mutableStateOf(ScanMode.Code) }
    var result by remember { mutableStateOf<ScanSummary?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var reading by remember { mutableStateOf(false) }
    var torchOn by remember { mutableStateOf(false) }
    var controller by remember { mutableStateOf<LifecycleCameraController?>(null) }
    val paused = remember { AtomicBoolean(false) }
    val modeRef = remember { AtomicReference(ScanMode.Code) }
    val frameRequested = remember { AtomicBoolean(false) }
    modeRef.set(mode)
    paused.set(result != null)

    fun showResult(summary: ScanSummary) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        status = null
        result = summary
        reading = false
    }

    fun scanBitmap(bitmap: android.graphics.Bitmap, scanMode: ScanMode) {
        reading = true
        status = null
        val image = InputImage.fromBitmap(bitmap, 0)
        if (scanMode == ScanMode.Code) {
            engine.scanBarcodes(
                image = image,
                onFound = { showResult(summarizeBarcode(it)) },
                onEmpty = {
                    reading = false
                    status = context.getString(R.string.no_code)
                },
                onDone = {},
            )
        } else {
            engine.recognizeText(
                image = image,
                onText = { text ->
                    if (text.isBlank()) {
                        reading = false
                        status = context.getString(R.string.ocr_empty)
                    } else {
                        showResult(
                            ScanSummary(
                                kind = context.getString(R.string.mode_text),
                                title = context.getString(R.string.ocr_title),
                                body = text,
                                copyText = text,
                            ),
                        )
                    }
                },
                onFailed = {
                    reading = false
                    status = context.getString(R.string.ocr_failed)
                },
                onDone = {},
            )
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val bitmap = runCatching { decodeGalleryBitmap(context, uri) }.getOrNull()
        if (bitmap == null) {
            status = context.getString(R.string.image_failed)
        } else {
            scanBitmap(bitmap, mode)
        }
    }

    fun captureFromCamera() {
        reading = true
        status = context.getString(R.string.reading)
        val active = controller
        if (active == null) {
            frameRequested.set(true)
            return
        }
        active.takePicture(
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val bitmap = runCatching { image.toUprightBitmap() }.getOrNull()
                    image.close()
                    if (bitmap == null) {
                        reading = false
                        status = context.getString(
                            if (mode == ScanMode.Code) R.string.no_code else R.string.ocr_failed,
                        )
                    } else {
                        scanBitmap(bitmap, mode)
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    reading = false
                    status = context.getString(R.string.image_failed)
                    frameRequested.set(true)
                }
            },
        )
    }

    DisposableEffect(engine) {
        onDispose { engine.close() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        if (cameraGranted) {
            CameraPreview(
                paused = paused,
                modeRef = modeRef,
                frameRequested = frameRequested,
                engine = engine,
                torchOn = torchOn,
                onController = { controller = it },
                onBarcode = { barcode ->
                    showResult(summarizeBarcode(barcode))
                },
                onCodeEmpty = {
                    reading = false
                    status = context.getString(R.string.no_code)
                },
                onText = { text ->
                    if (text.isBlank()) {
                        reading = false
                        status = context.getString(R.string.ocr_empty)
                    } else {
                        showResult(
                            ScanSummary(
                                kind = context.getString(R.string.mode_text),
                                title = context.getString(R.string.ocr_title),
                                body = text,
                                copyText = text,
                            ),
                        )
                    }
                },
                onTextFailed = {
                    reading = false
                    status = context.getString(R.string.ocr_failed)
                },
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.camera_needed),
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
                Button(onClick = onRequestCamera) {
                    Text(stringResource(R.string.allow_camera))
                }
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(onClick = onOpenSettings) {
                    Text(stringResource(R.string.open_settings))
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    galleryLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
            ) {
                Icon(
                    imageVector = Icons.Filled.PhotoLibrary,
                    contentDescription = stringResource(R.string.gallery),
                    tint = Color.White,
                )
            }
            if (cameraGranted) {
                IconButton(
                    onClick = {
                        val next = !torchOn
                        controller?.enableTorch(next)
                        torchOn = next
                    },
                ) {
                    Icon(
                        imageVector = if (torchOn) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                        contentDescription = stringResource(R.string.torch),
                        tint = Color.White,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val current = result
            if (current != null) {
                ResultCard(
                    summary = current,
                    onCopy = { copyText(context, current.copyText) },
                    onOpen = current.openUrl?.let { url -> {
                        if (!openUrl(context, url)) {
                            status = context.getString(R.string.open_failed)
                        }
                    } },
                    onAgain = {
                        result = null
                        status = null
                    },
                )
            } else {
                Text(
                    text = status ?: stringResource(
                        if (mode == ScanMode.Code) R.string.point_code else R.string.point_text,
                    ),
                    color = Color.White,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
                if (cameraGranted) {
                    Button(
                        onClick = { captureFromCamera() },
                        enabled = !reading,
                    ) {
                        Text(
                            stringResource(
                                when {
                                    reading -> R.string.reading
                                    mode == ScanMode.Code -> R.string.read_code
                                    else -> R.string.read_text
                                },
                            ),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }
                ModeSwitch(
                    mode = mode,
                    onMode = {
                        mode = it
                        status = null
                        reading = false
                        frameRequested.set(false)
                    },
                )
            }
        }
    }
}

@Composable
private fun CameraPreview(
    paused: AtomicBoolean,
    modeRef: AtomicReference<ScanMode>,
    frameRequested: AtomicBoolean,
    engine: ScanEngine,
    torchOn: Boolean,
    onController: (LifecycleCameraController) -> Unit,
    onBarcode: (com.google.mlkit.vision.barcode.common.Barcode) -> Unit,
    onCodeEmpty: () -> Unit,
    onText: (String) -> Unit,
    onTextFailed: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainExecutor = remember { ContextCompat.getMainExecutor(context) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(analysisExecutor) {
        onDispose { analysisExecutor.shutdown() }
    }
    val controller = remember {
        LifecycleCameraController(context).apply {
            cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
            imageAnalysisBackpressureStrategy = ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
            setEnabledUseCases(
                LifecycleCameraController.IMAGE_ANALYSIS or LifecycleCameraController.IMAGE_CAPTURE,
            )
        }
    }

    DisposableEffect(lifecycleOwner, controller) {
        controller.bindToLifecycle(lifecycleOwner)
        onController(controller)
        controller.setImageAnalysisAnalyzer(analysisExecutor) { imageProxy ->
            analyzeFrame(
                imageProxy = imageProxy,
                paused = paused,
                modeRef = modeRef,
                frameRequested = frameRequested,
                engine = engine,
                mainExecutor = mainExecutor,
                onBarcode = onBarcode,
                onCodeEmpty = onCodeEmpty,
                onText = onText,
                onTextFailed = onTextFailed,
            )
        }
        onDispose {
            controller.clearImageAnalysisAnalyzer()
            controller.unbind()
        }
    }

    DisposableEffect(torchOn, controller) {
        controller.enableTorch(torchOn)
        onDispose { }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { viewContext ->
            PreviewView(viewContext).apply {
                this.controller = controller
                scaleType = PreviewView.ScaleType.FILL_CENTER
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            }
        },
    )
}

private fun analyzeFrame(
    imageProxy: ImageProxy,
    paused: AtomicBoolean,
    modeRef: AtomicReference<ScanMode>,
    frameRequested: AtomicBoolean,
    engine: ScanEngine,
    mainExecutor: java.util.concurrent.Executor,
    onBarcode: (com.google.mlkit.vision.barcode.common.Barcode) -> Unit,
    onCodeEmpty: () -> Unit,
    onText: (String) -> Unit,
    onTextFailed: () -> Unit,
) {
    if (imageProxy.image == null || paused.get() || !frameRequested.compareAndSet(true, false)) {
        imageProxy.close()
        return
    }
    val bitmap = runCatching { imageProxy.toUprightBitmap() }.getOrNull()
    imageProxy.close()
    if (bitmap == null) {
        mainExecutor.execute(if (modeRef.get() == ScanMode.Code) onCodeEmpty else onTextFailed)
        return
    }
    val image = InputImage.fromBitmap(bitmap, 0)
    if (modeRef.get() == ScanMode.Code) {
        engine.scanBarcodes(
            image = image,
            onFound = { barcode -> mainExecutor.execute { onBarcode(barcode) } },
            onEmpty = { mainExecutor.execute(onCodeEmpty) },
            onDone = {},
        )
    } else {
        engine.recognizeText(
            image = image,
            onText = onText,
            onFailed = onTextFailed,
            onDone = {},
        )
    }
}

@Composable
private fun ModeSwitch(
    mode: ScanMode,
    onMode: (ScanMode) -> Unit,
) {
    Row(
        modifier = Modifier
            .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(28.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ModeChip(
            label = stringResource(R.string.mode_code),
            selected = mode == ScanMode.Code,
            onClick = { onMode(ScanMode.Code) },
        )
        ModeChip(
            label = stringResource(R.string.mode_text),
            selected = mode == ScanMode.Text,
            onClick = { onMode(ScanMode.Text) },
        )
    }
}

@Composable
private fun ModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    if (selected) {
        Button(onClick = onClick) { Text(label) }
    } else {
        TextButton(onClick = onClick) { Text(label, color = Color.White) }
    }
}

@Composable
private fun ResultCard(
    summary: ScanSummary,
    onCopy: () -> Unit,
    onOpen: (() -> Unit)?,
    onAgain: () -> Unit,
) {
    var copied by remember(summary) { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
    Column(modifier = Modifier.padding(18.dp)) {
        Text(
            text = summary.kind,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = summary.title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 4.dp),
        )
        Text(
            text = summary.body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .padding(top = 8.dp)
                .heightIn(max = 180.dp)
                .verticalScroll(rememberScrollState()),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalButton(
                onClick = {
                    onCopy()
                    copied = true
                },
            ) {
                Text(stringResource(if (copied) R.string.copied else R.string.copy))
            }
            if (onOpen != null) {
                Button(onClick = onOpen) {
                    Text(stringResource(R.string.open))
                }
            }
        }
        TextButton(
            onClick = onAgain,
            modifier = Modifier.align(Alignment.End),
        ) {
            Text(stringResource(R.string.scan_again))
        }
    }
    }
}

private fun copyText(context: Context, text: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard.setPrimaryClip(ClipData.newPlainText("leitura", text))
}

private fun openUrl(context: Context, url: String): Boolean {
    return try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
