package io.appfactory.inkform.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.appfactory.inkform.data.vision.PaperBitmapDecoder
import io.appfactory.inkform.domain.demo.DemoFormCatalog
import io.appfactory.inkform.domain.demo.DemoFormTemplate
import io.appfactory.inkform.domain.model.PaperCleanupMode
import io.appfactory.inkform.ui.DeskUiState
import io.appfactory.inkform.ui.theme.highContrastBrassInk
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

private enum class ScannerStage {
    DEMO_BENCH,
    CLEANED_PREVIEW,
    CAMERA_PERMISSION_READY,
    CAMERA_NEEDS_PERMISSION,
}

private const val MAX_SCAN_TITLE_CHARS = 80

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScannerScreen(
    deskState: DeskUiState,
    onPickPhoto: () -> Unit,
    onCapturedBitmap: (Bitmap) -> Unit,
    onSetCleanupMode: (PaperCleanupMode) -> Unit,
    onConfirmScan: (String) -> Unit,
    onDiscardScan: () -> Unit,
    onOpenDemoForm: (DemoFormTemplate) -> Unit,
    onCaptureError: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showDemoBench by rememberSaveable { mutableStateOf(false) }
    val (hasCameraPermission, requestCameraPermission) = rememberCameraPermissionState()

    val previewBmp = deskState.scannedPreviewBitmap
    val stage =
        when {
            showDemoBench -> ScannerStage.DEMO_BENCH
            previewBmp != null -> ScannerStage.CLEANED_PREVIEW
            hasCameraPermission -> ScannerStage.CAMERA_PERMISSION_READY
            else -> ScannerStage.CAMERA_NEEDS_PERMISSION
        }

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Paper Form Scanner", style = MaterialTheme.typography.headlineMedium)
        Text(
            text = "Auto-crop & remove shadows offline, or test on the Demo Form Bench.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            FilterChip(
                selected = !showDemoBench,
                onClick = { showDemoBench = false },
                label = { Text("Camera & Photo") },
            )
            FilterChip(
                selected = showDemoBench,
                onClick = { showDemoBench = true },
                label = { Text("Demo Form Bench") },
            )
        }

        AnimatedContent(
            targetState = stage,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "scannerStageTransition",
            modifier = Modifier.weight(1f),
        ) { activeStage ->
            ScannerStageContent(
                activeStage = activeStage,
                deskState = deskState,
                onPickPhoto = onPickPhoto,
                onCapturedBitmap = onCapturedBitmap,
                onSetCleanupMode = onSetCleanupMode,
                onConfirmScan = onConfirmScan,
                onDiscardScan = onDiscardScan,
                onOpenDemoForm = onOpenDemoForm,
                onCaptureError = onCaptureError,
                onOpenBench = { showDemoBench = true },
                onRequestCamera = requestCameraPermission,
            )
        }
    }
}

@Composable
private fun rememberCameraPermissionState(): Pair<Boolean, () -> Unit> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    DisposableEffect(lifecycleOwner, context) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    hasCameraPermission =
                        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                            PackageManager.PERMISSION_GRANTED
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            hasCameraPermission = granted
        }
    return hasCameraPermission to { permissionLauncher.launch(Manifest.permission.CAMERA) }
}

@Composable
private fun ScannerStageContent(
    activeStage: ScannerStage,
    deskState: DeskUiState,
    onPickPhoto: () -> Unit,
    onCapturedBitmap: (Bitmap) -> Unit,
    onSetCleanupMode: (PaperCleanupMode) -> Unit,
    onConfirmScan: (String) -> Unit,
    onDiscardScan: () -> Unit,
    onOpenDemoForm: (DemoFormTemplate) -> Unit,
    onCaptureError: (String) -> Unit,
    onOpenBench: () -> Unit,
    onRequestCamera: () -> Unit,
) {
    val previewBmp = deskState.scannedPreviewBitmap
    when (activeStage) {
        ScannerStage.DEMO_BENCH ->
            DemoFormBenchList(onOpenDemoForm = onOpenDemoForm, modifier = Modifier.fillMaxSize())
        ScannerStage.CLEANED_PREVIEW ->
            if (previewBmp != null) {
                CleanedScanPreviewCard(
                    bitmap = previewBmp,
                    cleanupMode = deskState.selectedCleanupMode,
                    isProcessing = deskState.isProcessingScan,
                    onSelectCleanupMode = onSetCleanupMode,
                    onConfirm = onConfirmScan,
                    onDiscard = onDiscardScan,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        ScannerStage.CAMERA_PERMISSION_READY ->
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CleanupModeSelector(selected = deskState.selectedCleanupMode, onSelect = onSetCleanupMode)
                CameraCaptureView(
                    isProcessing = deskState.isProcessingScan,
                    onCapturedBitmap = onCapturedBitmap,
                    onCaptureError = onCaptureError,
                    onPickPhoto = onPickPhoto,
                    modifier = Modifier.weight(1f),
                )
            }
        ScannerStage.CAMERA_NEEDS_PERMISSION ->
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CleanupModeSelector(selected = deskState.selectedCleanupMode, onSelect = onSetCleanupMode)
                CameraFallbackCard(
                    onRequestPermission = onRequestCamera,
                    onPickPhoto = onPickPhoto,
                    onOpenBench = onOpenBench,
                    modifier = Modifier.weight(1f),
                )
            }
    }
}

@Composable
private fun CleanupModeSelector(
    selected: PaperCleanupMode,
    onSelect: (PaperCleanupMode) -> Unit,
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PaperCleanupMode.entries.forEach { mode ->
            FilterChip(
                selected = selected == mode,
                onClick = { onSelect(mode) },
                label = { Text(mode.displayName) },
            )
        }
    }
}

@Composable
private fun CameraCaptureView(
    isProcessing: Boolean,
    onCapturedBitmap: (Bitmap) -> Unit,
    onCaptureError: (String) -> Unit,
    onPickPhoto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    var torchEnabled by rememberSaveable { mutableStateOf(false) }
    val imageCapture = remember { ImageCapture.Builder().build() }
    val captureExecutor: ExecutorService = remember { Executors.newSingleThreadExecutor() }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            CameraPreviewSurface(
                lifecycleOwner = lifecycleOwner,
                imageCapture = imageCapture,
                torchEnabled = torchEnabled,
                isProcessing = isProcessing,
                onToggleTorch = { torchEnabled = !torchEnabled },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(onClick = onPickPhoto, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Gallery")
                }
                Button(
                    enabled = !isProcessing,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        capturePhotoToBitmap(
                            context = context,
                            executor = captureExecutor,
                            imageCapture = imageCapture,
                            onBitmap = onCapturedBitmap,
                            onError = onCaptureError,
                        )
                    },
                    modifier = Modifier.weight(1.4f),
                ) {
                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Snap & Clean")
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        onDispose { captureExecutor.shutdown() }
    }
}

@Composable
private fun CameraPreviewSurface(
    lifecycleOwner: LifecycleOwner,
    imageCapture: ImageCapture,
    torchEnabled: Boolean,
    isProcessing: Boolean,
    onToggleTorch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var boundProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var boundPreview by remember { mutableStateOf<Preview?>(null) }

    LaunchedEffect(torchEnabled, boundCamera) {
        runCatching { boundCamera?.cameraControl?.enableTorch(torchEnabled) }
    }

    DisposableEffect(lifecycleOwner, imageCapture) {
        onDispose {
            val provider = boundProvider ?: return@onDispose
            val preview = boundPreview
            runCatching {
                if (preview != null) {
                    provider.unbind(preview, imageCapture)
                } else {
                    provider.unbind(imageCapture)
                }
            }
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)),
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                bindCameraPreview(
                    ctx = ctx,
                    previewView = previewView,
                    lifecycleOwner = lifecycleOwner,
                    imageCapture = imageCapture,
                    onBound = { provider, preview, camera ->
                        boundProvider = provider
                        boundPreview = preview
                        boundCamera = camera
                    },
                )
                previewView
            },
        )
        Box(
            modifier =
            Modifier
                .fillMaxSize()
                .padding(20.dp)
                .border(
                    width = 2.dp,
                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(10.dp),
                ),
        )
        IconButton(
            onClick = onToggleTorch,
            modifier =
            Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
                .background(color = Color.Black.copy(alpha = 0.55f), shape = CircleShape),
        ) {
            Icon(
                imageVector = Icons.Outlined.FlashOn,
                contentDescription = if (torchEnabled) "Turn flash off" else "Turn flash on",
                tint = if (torchEnabled) Color(0xFFFFD54F) else Color.White,
            )
        }
        if (isProcessing) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }
    }
}

@Composable
private fun CameraFallbackCard(
    onRequestPermission: () -> Unit,
    onPickPhoto: () -> Unit,
    onOpenBench: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.CameraAlt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text("Offline Paper Scanner", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Grant Camera permission to snap physical paperwork, pick an existing photo, " +
                    "or open the Demo Form Bench right now.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onRequestPermission, modifier = Modifier.fillMaxWidth()) {
                Text("Enable Camera Scanner")
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onPickPhoto, modifier = Modifier.weight(1f)) { Text("Gallery Photo") }
                OutlinedButton(onClick = onOpenBench, modifier = Modifier.weight(1f)) { Text("Demo Bench") }
            }
        }
    }
}

@Composable
private fun CleanedScanPreviewCard(
    bitmap: Bitmap,
    cleanupMode: PaperCleanupMode,
    isProcessing: Boolean,
    onSelectCleanupMode: (PaperCleanupMode) -> Unit,
    onConfirm: (String) -> Unit,
    onDiscard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var title by rememberSaveable { mutableStateOf("Scanned Paper Form") }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Shadow-Cleaned Preview (${cleanupMode.displayName})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.secondary,
            )
            CleanupModeSelector(
                selected = cleanupMode,
                onSelect = onSelectCleanupMode,
            )
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Cleaned paper form preview",
                contentScale = ContentScale.Fit,
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 360.dp)
                    .clip(RoundedCornerShape(10.dp)),
            )
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= MAX_SCAN_TITLE_CHARS) title = it },
                label = { Text("Form Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(onClick = onDiscard, enabled = !isProcessing, modifier = Modifier.weight(1f)) {
                    Text("Retake")
                }
                Button(
                    onClick = { onConfirm(title) },
                    enabled = !isProcessing,
                    modifier = Modifier.weight(1.4f),
                ) {
                    Text(if (isProcessing) "Saving…" else "Fill & Sign Form")
                }
            }
        }
    }
}

@Composable
private fun DemoFormBenchList(
    onOpenDemoForm: (DemoFormTemplate) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(DemoFormCatalog.allTemplates, key = { it.id }) { template ->
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { onOpenDemoForm(template) },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${template.category.uppercase()} • ${template.pages.size} PAGE(S)",
                            style = MaterialTheme.typography.labelSmall,
                            color = highContrastBrassInk(),
                        )
                        Text(template.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = template.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

private fun capturePhotoToBitmap(
    context: Context,
    executor: ExecutorService,
    imageCapture: ImageCapture,
    onBitmap: (Bitmap) -> Unit,
    onError: (String) -> Unit,
) {
    val mainExecutor = ContextCompat.getMainExecutor(context)
    imageCapture.takePicture(
        executor,
        object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                val bmp = runCatching { PaperBitmapDecoder.decodeFromImageProxy(image) }.getOrNull()
                image.close()
                mainExecutor.execute {
                    if (bmp != null) {
                        onBitmap(bmp)
                    } else {
                        onError("Unable to decode captured form photo.")
                    }
                }
            }

            override fun onError(exception: ImageCaptureException) {
                mainExecutor.execute {
                    onError(exception.message ?: "Camera capture failed.")
                }
            }
        },
    )
}

private fun bindCameraPreview(
    ctx: Context,
    previewView: PreviewView,
    lifecycleOwner: LifecycleOwner,
    imageCapture: ImageCapture,
    onBound: (ProcessCameraProvider, Preview, Camera) -> Unit,
) {
    val providerFuture = ProcessCameraProvider.getInstance(ctx)
    providerFuture.addListener(
        {
            if (lifecycleOwner.lifecycle.currentState == Lifecycle.State.DESTROYED) {
                return@addListener
            }
            runCatching {
                val provider = providerFuture.get()
                val preview =
                    Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                provider.unbind(preview, imageCapture)
                val camera =
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageCapture,
                    )
                onBound(provider, preview, camera)
            }
        },
        ContextCompat.getMainExecutor(ctx),
    )
}
