package com.kgps.result.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import android.view.MotionEvent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kgps.result.ai.NormalizedCropQuad
import com.kgps.result.ai.VisionImageOptimizer
import com.kgps.result.bn
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.TealPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

enum class CameraCaptureMode(val labelBn: String) {
    SINGLE("একক"),
    BATCH("ব্যাচ")
}

private data class CapturedCameraShot(
    val id: String,
    val uri: Uri,
    val file: File,
    val thumbnail: Bitmap?
)

private fun hasCameraPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

@Composable
fun BatchDocumentCameraDialog(
    maxPhotos: Int,
    initialMode: CameraCaptureMode = CameraCaptureMode.SINGLE,
    enableEdgeDetection: Boolean = false,
    showPassportGuide: Boolean = false,
    onPhotosCaptured: (List<Uri>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val safeMaxPhotos = maxPhotos.coerceAtLeast(1)
    var captureMode by remember {
        mutableStateOf(if (safeMaxPhotos <= 1) CameraCaptureMode.SINGLE else initialMode)
    }
    var permissionGranted by remember { mutableStateOf(hasCameraPermission(context)) }
    var permissionRequestedOnce by remember { mutableStateOf(false) }

    var flashEnabled by remember { mutableStateOf(false) }
    var hasFlashUnit by remember { mutableStateOf(false) }
    var showGrid by remember { mutableStateOf(true) }
    var isCapturing by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var shotSeq by remember { mutableIntStateOf(0) }
    var capturedShots by remember { mutableStateOf<List<CapturedCameraShot>>(emptyList()) }
    var submitted by remember { mutableStateOf(false) }

    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var focusTapPoint by remember { mutableStateOf<Offset?>(null) }
    var detectedEdgeQuad by remember { mutableStateOf<NormalizedCropQuad?>(null) }
    var detectedFrameAspect by remember { mutableStateOf(0.75f) }
    val lastEdgeCheckMs = remember { AtomicLong(0L) }
    val analysisExecutor = remember(enableEdgeDetection) {
        if (enableEdgeDetection) Executors.newSingleThreadExecutor() else null
    }

    LaunchedEffect(focusTapPoint) {
        if (focusTapPoint != null) {
            kotlinx.coroutines.delay(1100L)
            focusTapPoint = null
        }
    }

    val cleanupUnsavedAndDismiss: () -> Unit = {
        if (!submitted) {
            capturedShots.forEach { shot ->
                runCatching { shot.file.delete() }
            }
        }
        onDismiss()
    }

    val finishBatchCapture: () -> Unit = {
        if (capturedShots.isNotEmpty() && !submitted) {
            submitted = true
            val uris = capturedShots.map { it.uri }
            onPhotosCaptured(uris)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionGranted = granted
        permissionRequestedOnce = true
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        permissionGranted = hasCameraPermission(context)
    }

    LaunchedEffect(Unit) {
        if (!permissionGranted && !permissionRequestedOnce) {
            permissionRequestedOnce = true
            runCatching { permissionLauncher.launch(Manifest.permission.CAMERA) }
        }
    }

    LaunchedEffect(flashEnabled, imageCapture) {
        imageCapture?.flashMode = if (flashEnabled) {
            ImageCapture.FLASH_MODE_ON
        } else {
            ImageCapture.FLASH_MODE_OFF
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { cameraProviderRef?.unbindAll() }
            runCatching { analysisExecutor?.shutdownNow() }
            if (!submitted) {
                capturedShots.forEach { shot ->
                    runCatching { shot.file.delete() }
                }
            }
        }
    }

    fun takePhotoShot() {
        val capture = imageCapture ?: return
        if (isCapturing || submitted) return
        if (capturedShots.size >= safeMaxPhotos) return

        isCapturing = true
        cameraError = null
        previewViewRef?.display?.rotation?.let { rot ->
            runCatching { capture.targetRotation = rot }
        }
        val seq = ++shotSeq
        val photoFile = File(
            context.cacheDir,
            "cam_batch_${System.currentTimeMillis()}_$seq.jpg"
        )
        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    val uri = runCatching {
                        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photoFile)
                    }.getOrNull()
                    if (uri == null) {
                        isCapturing = false
                        cameraError = "ছবি সংরক্ষণ করা যায়নি"
                        runCatching { photoFile.delete() }
                        return
                    }
                    if (captureMode == CameraCaptureMode.SINGLE && capturedShots.isEmpty()) {
                        isCapturing = false
                        submitted = true
                        onPhotosCaptured(listOf(uri))
                        return
                    }
                    // Batch mode: keep viewfinder live, generate tiny thumbnail, accumulate shots until Done
                    scope.launch {
                        val thumb = withContext(Dispatchers.IO) {
                            runCatching { VisionImageOptimizer.decodeUriBitmap(context, uri, 200) }.getOrNull()
                        }
                        capturedShots = capturedShots + CapturedCameraShot(
                            id = UUID.randomUUID().toString(),
                            uri = uri,
                            file = photoFile,
                            thumbnail = thumb
                        )
                        isCapturing = false
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    isCapturing = false
                    runCatching { photoFile.delete() }
                    cameraError = "ছবি তোলা যায়নি: ${exception.message ?: "আবার চেষ্টা করুন"}"
                }
            }
        )
    }

    Dialog(
        onDismissRequest = cleanupUnsavedAndDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false
        )
    ) {
        BackHandler {
            cleanupUnsavedAndDismiss()
        }

        Surface(
            color = Color(0xFF0B1014),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Top Toolbar: Close + Single/Batch Segmented Toggle + Grid + Flash
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF131B21))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = cleanupUnsavedAndDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("camera_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "ক্যামেরা বন্ধ করুন",
                            tint = Color.White
                        )
                    }

                    // Single vs Batch Segmented Pill
                    Surface(
                        color = Color(0xFF1E2930),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            CameraCaptureMode.entries.forEach { mode ->
                                val enabledOption = mode == CameraCaptureMode.SINGLE || safeMaxPhotos > 1
                                val selected = captureMode == mode
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 38.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) TealPrimary else Color.Transparent)
                                        .clickable(enabled = enabledOption && !isCapturing) {
                                            captureMode = mode
                                        }
                                        .testTag(
                                            if (mode == CameraCaptureMode.SINGLE) "camera_mode_single_btn"
                                            else "camera_mode_batch_btn"
                                        )
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (mode == CameraCaptureMode.BATCH && safeMaxPhotos > 1) {
                                            "ব্যাচ (সর্বোচ্চ ${bn(safeMaxPhotos.toString())})"
                                        } else {
                                            mode.labelBn
                                        },
                                        color = when {
                                            selected -> Color.White
                                            enabledOption -> Color(0xFFCFD8DC)
                                            else -> Color(0xFF607D8B)
                                        },
                                        fontSize = 11.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = { showGrid = !showGrid },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("camera_grid_toggle_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GridOn,
                            contentDescription = "সোজাসুজি গ্রিড",
                            tint = if (showGrid) TealPrimary else Color(0xFFB0BEC5)
                        )
                    }

                    if (hasFlashUnit || permissionGranted) {
                        IconButton(
                            onClick = { flashEnabled = !flashEnabled },
                            enabled = hasFlashUnit,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("camera_flash_toggle_btn")
                        ) {
                            Icon(
                                imageVector = if (flashEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                contentDescription = if (flashEnabled) "ফ্ল্যাশ চালু" else "ফ্ল্যাশ বন্ধ",
                                tint = when {
                                    !hasFlashUnit -> Color(0xFF455A64)
                                    flashEnabled -> Color(0xFFFFD54F)
                                    else -> Color.White
                                }
                            )
                        }
                    }
                }

                // Main Viewfinder or Runtime Permission Card
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    if (!permissionGranted) {
                        Surface(
                            color = Color(0xFF182229),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    color = TealPrimary.copy(alpha = 0.18f),
                                    shape = CircleShape,
                                    modifier = Modifier.size(54.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.CameraAlt,
                                            contentDescription = null,
                                            tint = Color(0xFF80CBC4),
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "নম্বরপত্র তুলতে ক্যামেরা অনুমতি প্রয়োজন",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "ছবি তোলার পর স্বয়ংক্রিয়ভাবে সোজা ও পরিষ্কার ক্রপ হয়ে স্ক্যান হবে।",
                                    color = Color(0xFFB0BEC5),
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 17.sp
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                    data = Uri.fromParts("package", context.packageName, null)
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                                context.startActivity(intent)
                                            }
                                        },
                                        shape = RoundedCornerShape(9.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Settings, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("সেটিংস", color = Color.White, fontSize = 12.sp)
                                    }
                                    Button(
                                        onClick = {
                                            runCatching { permissionLauncher.launch(Manifest.permission.CAMERA) }
                                                .onFailure { cameraError = "ক্যামেরা অনুমতি চাওয়া যায়নি" }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                        shape = RoundedCornerShape(9.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(1.2f)
                                            .heightIn(min = 48.dp)
                                            .testTag("camera_grant_permission_btn")
                                    ) {
                                        Text("অনুমতি দিন", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    } else {
                        AndroidView(
                            factory = { ctx ->
                                val previewView = PreviewView(ctx).apply {
                                    scaleType = PreviewView.ScaleType.FIT_CENTER
                                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                                }
                                previewView.setOnTouchListener { v, event ->
                                    if (event.action == MotionEvent.ACTION_UP) {
                                        val cam = boundCamera
                                        if (cam != null && v.width > 0 && v.height > 0) {
                                            focusTapPoint = Offset(event.x, event.y)
                                            val factory = SurfaceOrientedMeteringPointFactory(
                                                v.width.toFloat(),
                                                v.height.toFloat()
                                            )
                                            val point = factory.createPoint(event.x, event.y)
                                            val action = FocusMeteringAction.Builder(
                                                point,
                                                FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                                            )
                                                .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                                .build()
                                            runCatching { cam.cameraControl.startFocusAndMetering(action) }
                                        }
                                        v.performClick()
                                        true
                                    } else {
                                        event.action == MotionEvent.ACTION_DOWN
                                    }
                                }
                                previewViewRef = previewView
                                val providerFuture = ProcessCameraProvider.getInstance(ctx)
                                providerFuture.addListener(
                                    {
                                        runCatching {
                                            val provider = providerFuture.get()
                                            cameraProviderRef = provider
                                            val previewUseCase = Preview.Builder().build().also {
                                                it.surfaceProvider = previewView.surfaceProvider
                                            }
                                            val resolutionSelector = ResolutionSelector.Builder()
                                                .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
                                                .build()
                                            val captureUseCase = ImageCapture.Builder()
                                                .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                                                .setResolutionSelector(resolutionSelector)
                                                .setFlashMode(
                                                    if (flashEnabled) ImageCapture.FLASH_MODE_ON
                                                    else ImageCapture.FLASH_MODE_OFF
                                                )
                                                .build()
                                            previewView.display?.rotation?.let { rot ->
                                                runCatching { captureUseCase.targetRotation = rot }
                                            }
                                            val analysisUseCase = if (enableEdgeDetection && analysisExecutor != null) {
                                                ImageAnalysis.Builder()
                                                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                                    .build()
                                                    .also { analysis ->
                                                        analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                                            try {
                                                                val now = SystemClock.elapsedRealtime()
                                                                if (now - lastEdgeCheckMs.get() >= 280L) {
                                                                    lastEdgeCheckMs.set(now)
                                                                    val rawBmp = runCatching { imageProxy.toBitmap() }.getOrNull()
                                                                    if (rawBmp != null) {
                                                                        val rotDeg = imageProxy.imageInfo.rotationDegrees
                                                                        val oriented = if (rotDeg != 0) {
                                                                            val m = Matrix().apply { postRotate(rotDeg.toFloat()) }
                                                                            Bitmap.createBitmap(rawBmp, 0, 0, rawBmp.width, rawBmp.height, m, true).also {
                                                                                if (it !== rawBmp && !rawBmp.isRecycled) rawBmp.recycle()
                                                                            }
                                                                        } else rawBmp
                                                                        val aspect = if (oriented.height > 0) {
                                                                            oriented.width.toFloat() / oriented.height.toFloat()
                                                                        } else 0.75f
                                                                        val quad = VisionImageOptimizer.detectAutoQuad(oriented)
                                                                        if (!oriented.isRecycled) oriented.recycle()
                                                                        ContextCompat.getMainExecutor(ctx).execute {
                                                                            detectedFrameAspect = aspect
                                                                            detectedEdgeQuad = quad
                                                                        }
                                                                    }
                                                                }
                                                            } catch (_: Throwable) {
                                                            } finally {
                                                                imageProxy.close()
                                                            }
                                                        }
                                                    }
                                            } else null
                                            provider.unbindAll()
                                            val cam = if (analysisUseCase != null) {
                                                provider.bindToLifecycle(
                                                    lifecycleOwner,
                                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                                    previewUseCase,
                                                    captureUseCase,
                                                    analysisUseCase
                                                )
                                            } else {
                                                provider.bindToLifecycle(
                                                    lifecycleOwner,
                                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                                    previewUseCase,
                                                    captureUseCase
                                                )
                                            }
                                            imageCapture = captureUseCase
                                            boundCamera = cam
                                            hasFlashUnit = cam.cameraInfo.hasFlashUnit()
                                        }.onFailure { err ->
                                            cameraError = "ক্যামেরা চালু করা যায়নি: ${err.message ?: "ত্রুটি"}"
                                        }
                                    },
                                    ContextCompat.getMainExecutor(ctx)
                                )
                                previewView
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        if (enableEdgeDetection) {
                            detectedEdgeQuad?.let { quad ->
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val viewW = size.width
                                    val viewH = size.height
                                    if (viewW > 0f && viewH > 0f) {
                                        val frameAspect = detectedFrameAspect.coerceIn(0.3f, 3.0f)
                                        val viewAspect = viewW / viewH
                                        val dispW: Float
                                        val dispH: Float
                                        val offX: Float
                                        val offY: Float
                                        if (frameAspect > viewAspect) {
                                            dispW = viewW
                                            dispH = viewW / frameAspect
                                            offX = 0f
                                            offY = (viewH - dispH) * 0.5f
                                        } else {
                                            dispH = viewH
                                            dispW = viewH * frameAspect
                                            offX = (viewW - dispW) * 0.5f
                                            offY = 0f
                                        }
                                        val tl = Offset(offX + quad.tlX * dispW, offY + quad.tlY * dispH)
                                        val tr = Offset(offX + quad.trX * dispW, offY + quad.trY * dispH)
                                        val br = Offset(offX + quad.brX * dispW, offY + quad.brY * dispH)
                                        val bl = Offset(offX + quad.blX * dispW, offY + quad.blY * dispH)
                                        val edgePath = Path().apply {
                                            moveTo(tl.x, tl.y)
                                            lineTo(tr.x, tr.y)
                                            lineTo(br.x, br.y)
                                            lineTo(bl.x, bl.y)
                                            close()
                                        }
                                        drawPath(
                                            path = edgePath,
                                            color = EmeraldGrade.copy(alpha = 0.14f)
                                        )
                                        drawPath(
                                            path = edgePath,
                                            color = EmeraldGrade,
                                            style = Stroke(
                                                width = 2.6.dp.toPx(),
                                                cap = StrokeCap.Round,
                                                join = StrokeJoin.Round
                                            )
                                        )
                                        listOf(tl, tr, br, bl).forEach { corner ->
                                            drawCircle(
                                                color = Color.White,
                                                radius = 5.5.dp.toPx(),
                                                center = corner
                                            )
                                            drawCircle(
                                                color = EmeraldGrade,
                                                radius = 3.5.dp.toPx(),
                                                center = corner
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        focusTapPoint?.let { tap ->
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(
                                    color = Color(0xFF4DB6AC),
                                    radius = 28.dp.toPx(),
                                    center = tap,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                                )
                            }
                        }

                        if (showGrid) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val lineColor = Color.White.copy(alpha = 0.24f)
                                val thirdW = size.width / 3f
                                val thirdH = size.height / 3f
                                for (i in 1..2) {
                                    drawLine(
                                        color = lineColor,
                                        start = Offset(thirdW * i, 0f),
                                        end = Offset(thirdW * i, size.height),
                                        strokeWidth = 1.dp.toPx()
                                    )
                                    drawLine(
                                        color = lineColor,
                                        start = Offset(0f, thirdH * i),
                                        end = Offset(size.width, thirdH * i),
                                        strokeWidth = 1.dp.toPx()
                                    )
                                }
                            }
                        }

                        if (showPassportGuide && cameraError == null) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val ovalW = size.width * 0.56f
                                val ovalH = size.height * 0.42f
                                val ovalLeft = (size.width - ovalW) * 0.5f
                                val ovalTop = size.height * 0.19f
                                drawOval(
                                    color = Color.White.copy(alpha = 0.85f),
                                    topLeft = Offset(ovalLeft, ovalTop),
                                    size = androidx.compose.ui.geometry.Size(ovalW, ovalH),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                                        width = 2.5.dp.toPx(),
                                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f)
                                    )
                                )
                                // Subtle 35:45 passport crop boundary
                                val frameW = size.width * 0.78f
                                val frameH = (frameW * (45f / 35f)).coerceAtMost(size.height * 0.78f)
                                val frameLeft = (size.width - frameW) * 0.5f
                                val frameTop = (ovalTop - frameH * 0.12f).coerceAtLeast(size.height * 0.08f)
                                drawRoundRect(
                                    color = Color(0xFF80CBC4).copy(alpha = 0.65f),
                                    topLeft = Offset(frameLeft, frameTop),
                                    size = androidx.compose.ui.geometry.Size(frameW, frameH),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
                                )
                            }
                        }

                        // Compact framing hint pill
                        Surface(
                            color = if (enableEdgeDetection && detectedEdgeQuad != null && cameraError == null) {
                                EmeraldGrade.copy(alpha = 0.86f)
                            } else {
                                Color.Black.copy(alpha = 0.52f)
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 10.dp)
                        ) {
                            Text(
                                text = when {
                                    cameraError != null -> cameraError!!
                                    showPassportGuide -> "মুখটি ওভাল ফ্রেমে সোজা রাখুন (অটো পাসপোর্ট হবে)"
                                    captureMode == CameraCaptureMode.BATCH ->
                                        "প্রতি পাতা তুলতে নিচের বাটনে চাপুন, শেষে 'সম্পন্ন' (${bn(capturedShots.size.toString())}/${bn(safeMaxPhotos.toString())}টি)"
                                    enableEdgeDetection && detectedEdgeQuad != null ->
                                        "কিনারা শনাক্ত হয়েছে · ম্যানুয়াল বাটনে ছবি তুলুন"
                                    enableEdgeDetection ->
                                        "নথির কিনারা ফ্রেমে রাখুন · অটো ক্যাপচার বন্ধ"
                                    else -> "ছবি ফ্রেমে রেখে নিচের ক্যামেরা বাটনে চাপুন"
                                },
                                color = if (cameraError != null) Color(0xFFFF8A80) else Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Batch Thumbnail Strip (visible in Batch mode or if shots > 0)
                if (capturedShots.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF10171C))
                            .testTag("camera_batch_strip")
                    ) {
                        itemsIndexed(capturedShots, key = { _, item -> item.id }) { idx, shot ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.2.dp, TealPrimary),
                                color = Color(0xFF1D2830),
                                modifier = Modifier.size(width = 58.dp, height = 72.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    val thumb = shot.thumbnail
                                    if (thumb != null && !thumb.isRecycled) {
                                        Image(
                                            bitmap = thumb.asImageBitmap(),
                                            contentDescription = "তোলা পাতা ${bn((idx + 1).toString())}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.72f),
                                        shape = RoundedCornerShape(bottomEnd = 6.dp),
                                        modifier = Modifier.align(Alignment.TopStart)
                                    ) {
                                        Text(
                                            text = bn((idx + 1).toString()),
                                            color = Color.White,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.72f),
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(2.dp)
                                            .size(20.dp)
                                            .clickable {
                                                capturedShots = capturedShots.filterNot { it.id == shot.id }
                                                runCatching { shot.file.delete() }
                                            }
                                            .testTag("camera_remove_shot_$idx")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = "পাতা ${bn((idx + 1).toString())} বাদ দিন",
                                                tint = Color.White,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Capture Controls Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF131B21))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left Status / Counter
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (captureMode == CameraCaptureMode.BATCH) "ব্যাচ ক্যাপচার" else "একক ক্যাপচার",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (capturedShots.isNotEmpty()) {
                                "${bn(capturedShots.size.toString())}টি তোলা হয়েছে"
                            } else {
                                "অটো ক্যাপচার বন্ধ · ফোকাস করতে ট্যাপ করুন"
                            },
                            color = Color(0xFF80CBC4),
                            fontSize = 10.sp
                        )
                    }

                    // Center Shutter Button
                    val canShoot = permissionGranted && imageCapture != null && !isCapturing && capturedShots.size < safeMaxPhotos
                    Surface(
                        onClick = { takePhotoShot() },
                        enabled = canShoot,
                        shape = CircleShape,
                        color = if (canShoot) Color.White else Color(0xFF546E7A),
                        border = BorderStroke(3.dp, if (canShoot) TealPrimary else Color(0xFF78909C)),
                        modifier = Modifier
                            .size(66.dp)
                            .testTag("camera_shutter_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isCapturing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(26.dp),
                                    strokeWidth = 2.5.dp,
                                    color = TealPrimary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.CameraAlt,
                                    contentDescription = "ছবি তুলুন",
                                    tint = if (canShoot) Color(0xFF0E1418) else Color(0xFFCFD8DC),
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }

                    // Right Action: Batch "Done" button (or spacer in Single mode with 0 shots)
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        if (captureMode == CameraCaptureMode.BATCH || capturedShots.isNotEmpty()) {
                            Button(
                                onClick = finishBatchCapture,
                                enabled = capturedShots.isNotEmpty() && !isCapturing,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TealPrimary,
                                    disabledContainerColor = Color(0xFF263238)
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("camera_batch_done_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (capturedShots.isNotEmpty()) {
                                        "সম্পন্ন (${bn(capturedShots.size.toString())})"
                                    } else {
                                        "সম্পন্ন"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
