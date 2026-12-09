package com.kgps.result.ui.components

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.ai.NormalizedCropQuad
import com.kgps.result.ai.VisionFilterMode
import com.kgps.result.ai.VisionImageOptimizer
import com.kgps.result.bn
import com.kgps.result.ui.theme.TealPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

private enum class QuadDragHandle {
    NONE,
    TL,
    TR,
    BR,
    BL,
    TOP_EDGE,
    RIGHT_EDGE,
    BOT_EDGE,
    LEFT_EDGE,
    MOVE
}

private fun cross2D(ax: Float, ay: Float, bx: Float, by: Float): Float = ax * by - ay * bx

private fun isValidConvexQuad(
    tlX: Float,
    tlY: Float,
    trX: Float,
    trY: Float,
    brX: Float,
    brY: Float,
    blX: Float,
    blY: Float
): Boolean {
    if (tlX !in 0f..1f || trX !in 0f..1f || brX !in 0f..1f || blX !in 0f..1f) return false
    if (tlY !in 0f..1f || trY !in 0f..1f || brY !in 0f..1f || blY !in 0f..1f) return false
    val e0x = trX - tlX
    val e0y = trY - tlY
    val e1x = brX - trX
    val e1y = brY - trY
    val e2x = blX - brX
    val e2y = blY - brY
    val e3x = tlX - blX
    val e3y = tlY - blY
    val c0 = cross2D(e0x, e0y, e1x, e1y)
    val c1 = cross2D(e1x, e1y, e2x, e2y)
    val c2 = cross2D(e2x, e2y, e3x, e3y)
    val c3 = cross2D(e3x, e3y, e0x, e0y)
    val minCross = 0.015f
    if (c0 < minCross || c1 < minCross || c2 < minCross || c3 < minCross) return false
    val minEdge = 0.14f
    if (hypot(e0x, e0y) < minEdge ||
        hypot(e1x, e1y) < minEdge ||
        hypot(e2x, e2y) < minEdge ||
        hypot(e3x, e3y) < minEdge
    ) {
        return false
    }
    return true
}

private fun isPointInQuad(px: Float, py: Float, corners: List<Offset>): Boolean {
    var inside = false
    var j = corners.lastIndex
    for (i in corners.indices) {
        val ci = corners[i]
        val cj = corners[j]
        val intersects = ((ci.y > py) != (cj.y > py)) &&
            (px < (cj.x - ci.x) * (py - ci.y) / ((cj.y - ci.y).takeIf { abs(it) > 1e-4f } ?: 1e-4f) + ci.x)
        if (intersects) inside = !inside
        j = i
    }
    return inside
}

@Composable
fun ImageCropDialog(
    bitmap: Bitmap,
    canRestoreOriginal: Boolean,
    initialFilterMode: VisionFilterMode = VisionFilterMode.DOCUMENT_CLEAN,
    autoDetectOnOpen: Boolean = false,
    titleOverride: String? = null,
    onRotate90: () -> Unit = {},
    onRestoreOriginal: () -> Unit,
    onApplyCrop: (leftFrac: Float, topFrac: Float, rightFrac: Float, bottomFrac: Float) -> Unit = { _, _, _, _ -> },
    onApplyFullEdit: ((
        rotate90Steps: Int,
        straightenDegrees: Float,
        leftFrac: Float,
        topFrac: Float,
        rightFrac: Float,
        bottomFrac: Float,
        filterMode: VisionFilterMode
    ) -> Unit)? = null,
    onApplyQuadEdit: ((
        rotate90Steps: Int,
        straightenDegrees: Float,
        cropQuad: NormalizedCropQuad,
        filterMode: VisionFilterMode
    ) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var tlX by remember(bitmap) { mutableFloatStateOf(0f) }
    var tlY by remember(bitmap) { mutableFloatStateOf(0f) }
    var trX by remember(bitmap) { mutableFloatStateOf(1f) }
    var trY by remember(bitmap) { mutableFloatStateOf(0f) }
    var brX by remember(bitmap) { mutableFloatStateOf(1f) }
    var brY by remember(bitmap) { mutableFloatStateOf(1f) }
    var blX by remember(bitmap) { mutableFloatStateOf(0f) }
    var blY by remember(bitmap) { mutableFloatStateOf(1f) }

    var rotate90Steps by remember(bitmap) { mutableIntStateOf(0) }
    var straightenDeg by remember(bitmap) { mutableFloatStateOf(0f) }
    var selectedFilterMode by remember(bitmap, initialFilterMode) { mutableStateOf(initialFilterMode) }
    var previewWithFilter by remember(bitmap) { mutableStateOf(false) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var isAutoDetecting by remember { mutableStateOf(false) }
    var userAdjustedQuad by remember(bitmap) { mutableStateOf(false) }

    val context = LocalContext.current
    val uiScope = rememberCoroutineScope()

    // Two-stage live preview (keeping unfiltered color version matched 1:1 in geometry for Auto edge detection):
    // Stage 1: 90-deg rotation (+ unfiltered & filtered variants)
    // Stage 2: Fine straighten angle expanded cleanly (exact 1:1 WYSIWYG with Canvas overlay)
    var unfilteredBaseBitmap by remember(bitmap) { mutableStateOf(bitmap) }
    var unfilteredDisplayBitmap by remember(bitmap) { mutableStateOf(bitmap) }
    var basePreviewBitmap by remember(bitmap) { mutableStateOf(bitmap) }
    var displayPreviewBitmap by remember(bitmap) { mutableStateOf(bitmap) }

    LaunchedEffect(bitmap, rotate90Steps) {
        if (bitmap.isRecycled) return@LaunchedEffect
        val rotatedUnfiltered = withContext(Dispatchers.Default) {
            runCatching {
                val scaledBase = VisionImageOptimizer.scaleDownIfNeeded(bitmap, 1440)
                if (rotate90Steps % 4 != 0) {
                    val r = VisionImageOptimizer.transformQuadBitmap(scaledBase, rotate90Steps = rotate90Steps)
                    if (scaledBase !== bitmap && scaledBase !== r && !scaledBase.isRecycled) {
                        scaledBase.recycle()
                    }
                    r
                } else {
                    scaledBase
                }
            }.getOrNull()
        }
        if (rotatedUnfiltered != null && !rotatedUnfiltered.isRecycled) {
            unfilteredBaseBitmap = rotatedUnfiltered
        }
    }

    LaunchedEffect(unfilteredBaseBitmap, selectedFilterMode, previewWithFilter) {
        if (!previewWithFilter || selectedFilterMode == VisionFilterMode.ORIGINAL) {
            basePreviewBitmap = unfilteredBaseBitmap
            return@LaunchedEffect
        }
        val srcUnfiltered = unfilteredBaseBitmap.takeIf { !it.isRecycled }
            ?: bitmap.takeIf { !it.isRecycled }
            ?: return@LaunchedEffect
        val computed = withContext(Dispatchers.Default) {
            runCatching {
                VisionImageOptimizer.buildFilteredBitmap(
                    src = srcUnfiltered,
                    filterMode = selectedFilterMode,
                    maxLongestSide = 1440
                )
            }.getOrNull()
        }
        if (computed != null && !computed.isRecycled) {
            basePreviewBitmap = computed
        }
    }

    LaunchedEffect(unfilteredBaseBitmap, straightenDeg) {
        val baseUnfiltered = unfilteredBaseBitmap.takeIf { !it.isRecycled }
            ?: bitmap.takeIf { !it.isRecycled }
            ?: return@LaunchedEffect
        val computed = if (abs(straightenDeg) >= 0.25f) {
            withContext(Dispatchers.Default) {
                runCatching {
                    VisionImageOptimizer.rotateFineAngleExpanded(baseUnfiltered, straightenDeg)
                }.getOrElse { baseUnfiltered }
            }
        } else {
            baseUnfiltered
        }
        if (!computed.isRecycled) {
            unfilteredDisplayBitmap = computed
        }
    }

    LaunchedEffect(basePreviewBitmap, unfilteredDisplayBitmap, straightenDeg, previewWithFilter, selectedFilterMode) {
        if (!previewWithFilter || selectedFilterMode == VisionFilterMode.ORIGINAL) {
            displayPreviewBitmap = unfilteredDisplayBitmap
            return@LaunchedEffect
        }
        val base = basePreviewBitmap.takeIf { !it.isRecycled }
            ?: bitmap.takeIf { !it.isRecycled }
            ?: return@LaunchedEffect
        val computed = if (abs(straightenDeg) >= 0.25f) {
            withContext(Dispatchers.Default) {
                runCatching {
                    VisionImageOptimizer.rotateFineAngleExpanded(base, straightenDeg)
                }.getOrElse { base }
            }
        } else {
            base
        }
        if (!computed.isRecycled) {
            displayPreviewBitmap = computed
        }
    }

    LaunchedEffect(bitmap, autoDetectOnOpen) {
        if (!autoDetectOnOpen || bitmap.isRecycled) return@LaunchedEffect
        val detected = withContext(Dispatchers.Default) {
            runCatching { VisionImageOptimizer.detectAutoQuad(bitmap) }.getOrNull()
        }
        if (detected != null && !detected.isFullFrame && !userAdjustedQuad && rotate90Steps == 0 && abs(straightenDeg) < 0.25f) {
            tlX = detected.tlX.coerceIn(0f, 1f)
            tlY = detected.tlY.coerceIn(0f, 1f)
            trX = detected.trX.coerceIn(0f, 1f)
            trY = detected.trY.coerceIn(0f, 1f)
            brX = detected.brX.coerceIn(0f, 1f)
            brY = detected.brY.coerceIn(0f, 1f)
            blX = detected.blX.coerceIn(0f, 1f)
            blY = detected.blY.coerceIn(0f, 1f)
        }
    }

    // Do not call recycle() synchronously in onDispose; Compose RenderThread may still draw exit frames.
    DisposableEffect(bitmap) {
        onDispose { }
    }

    fun applyQuadValues(quad: NormalizedCropQuad) {
        tlX = quad.tlX.coerceIn(0f, 1f)
        tlY = quad.tlY.coerceIn(0f, 1f)
        trX = quad.trX.coerceIn(0f, 1f)
        trY = quad.trY.coerceIn(0f, 1f)
        brX = quad.brX.coerceIn(0f, 1f)
        brY = quad.brY.coerceIn(0f, 1f)
        blX = quad.blX.coerceIn(0f, 1f)
        blY = quad.blY.coerceIn(0f, 1f)
    }

    fun resetQuadFull() {
        tlX = 0f
        tlY = 0f
        trX = 1f
        trY = 0f
        brX = 1f
        brY = 1f
        blX = 0f
        blY = 1f
    }

    fun rotateQuad90Clockwise() {
        // Rotating clockwise maps (x, y) -> (1 - y, x) and shifts corner slots (TL, TR, BR, BL) <- (BL, TL, TR, BR)
        val nTlX = (1f - blY).coerceIn(0f, 1f)
        val nTlY = blX.coerceIn(0f, 1f)
        val nTrX = (1f - tlY).coerceIn(0f, 1f)
        val nTrY = tlX.coerceIn(0f, 1f)
        val nBrX = (1f - trY).coerceIn(0f, 1f)
        val nBrY = trX.coerceIn(0f, 1f)
        val nBlX = (1f - brY).coerceIn(0f, 1f)
        val nBlY = brX.coerceIn(0f, 1f)
        if (isValidConvexQuad(nTlX, nTlY, nTrX, nTrY, nBrX, nBrY, nBlX, nBlY)) {
            tlX = nTlX
            tlY = nTlY
            trX = nTrX
            trY = nTrY
            brX = nBrX
            brY = nBrY
            blX = nBlX
            blY = nBlY
        } else {
            resetQuadFull()
        }
    }

    val density = LocalDensity.current
    val cornerHitRadiusPx = with(density) { 38.dp.toPx() }
    val edgeHitRadiusPx = with(density) { 30.dp.toPx() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color(0xFF0E1418),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF151E24))
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "বাতিল", tint = Color.White)
                        }
                        Column {
                            Text(
                                titleOverride ?: "ছবি ঠিক করুন (৪-কোণা ক্রপ ও সোজা)",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                if (!previewWithFilter && selectedFilterMode != VisionFilterMode.ORIGINAL) {
                                    "ক্রপ করার সময় মূল ছবি দেখাবে · শেষে ${selectedFilterMode.labelBn} হবে"
                                } else {
                                    "৪ কোণা টেনে বর্ডার মেলান"
                                },
                                color = Color(0xFFB0BEC5),
                                fontSize = 10.5.sp
                            )
                        }
                    }
                    if (canRestoreOriginal) {
                        TextButton(
                            onClick = {
                                rotate90Steps = 0
                                straightenDeg = 0f
                                resetQuadFull()
                                onRestoreOriginal()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("crop_restore_original_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Restore,
                                contentDescription = null,
                                tint = Color(0xFF80CBC4),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.size(4.dp))
                            Text(
                                "আসল ছবি",
                                color = Color(0xFF80CBC4),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // 4-Corner Perspective Crop & Straighten Canvas Area (1:1 WYSIWYG coordinate alignment)
                val activeDisplayBmp = (if (previewWithFilter && selectedFilterMode != VisionFilterMode.ORIGINAL) {
                    displayPreviewBitmap
                } else {
                    unfilteredDisplayBitmap
                }).takeIf { !it.isRecycled }
                    ?: bitmap.takeIf { !it.isRecycled }
                LaunchedEffect(activeDisplayBmp == null) {
                    if (activeDisplayBmp == null) onDismiss()
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(12.dp)
                        .clipToBounds()
                        .onSizeChanged { containerSize = it }
                ) {
                    if (activeDisplayBmp != null) {
                    Image(
                        bitmap = activeDisplayBmp.asImageBitmap(),
                        contentDescription = "সম্পাদনার জন্য নির্বাচিত ছবি",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )

                    if (containerSize.width > 0 && containerSize.height > 0) {
                        val boxW = containerSize.width.toFloat()
                        val boxH = containerSize.height.toFloat()
                        val scale = min(
                            boxW / activeDisplayBmp.width.coerceAtLeast(1).toFloat(),
                            boxH / activeDisplayBmp.height.coerceAtLeast(1).toFloat()
                        )
                        val imgW = activeDisplayBmp.width * scale
                        val imgH = activeDisplayBmp.height * scale
                        val imgLeft = (boxW - imgW) / 2f
                        val imgTop = (boxH - imgH) / 2f

                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(activeDisplayBmp.width, activeDisplayBmp.height, containerSize) {
                                    var activeHandle = QuadDragHandle.NONE
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            userAdjustedQuad = true
                                            val tl = Offset(imgLeft + tlX * imgW, imgTop + tlY * imgH)
                                            val tr = Offset(imgLeft + trX * imgW, imgTop + trY * imgH)
                                            val br = Offset(imgLeft + brX * imgW, imgTop + brY * imgH)
                                            val bl = Offset(imgLeft + blX * imgW, imgTop + blY * imgH)

                                            val cornerDistances = listOf(
                                                QuadDragHandle.TL to hypot(start.x - tl.x, start.y - tl.y),
                                                QuadDragHandle.TR to hypot(start.x - tr.x, start.y - tr.y),
                                                QuadDragHandle.BR to hypot(start.x - br.x, start.y - br.y),
                                                QuadDragHandle.BL to hypot(start.x - bl.x, start.y - bl.y)
                                            )
                                            val nearestCorner = cornerDistances.minByOrNull { it.second }
                                            if (nearestCorner != null && nearestCorner.second <= cornerHitRadiusPx) {
                                                activeHandle = nearestCorner.first
                                                return@detectDragGestures
                                            }

                                            val topMid = Offset((tl.x + tr.x) / 2f, (tl.y + tr.y) / 2f)
                                            val rightMid = Offset((tr.x + br.x) / 2f, (tr.y + br.y) / 2f)
                                            val botMid = Offset((bl.x + br.x) / 2f, (bl.y + br.y) / 2f)
                                            val leftMid = Offset((tl.x + bl.x) / 2f, (tl.y + bl.y) / 2f)

                                            val edgeDistances = listOf(
                                                QuadDragHandle.TOP_EDGE to hypot(start.x - topMid.x, start.y - topMid.y),
                                                QuadDragHandle.RIGHT_EDGE to hypot(start.x - rightMid.x, start.y - rightMid.y),
                                                QuadDragHandle.BOT_EDGE to hypot(start.x - botMid.x, start.y - botMid.y),
                                                QuadDragHandle.LEFT_EDGE to hypot(start.x - leftMid.x, start.y - leftMid.y)
                                            )
                                            val nearestEdge = edgeDistances.minByOrNull { it.second }
                                            activeHandle = when {
                                                nearestEdge != null && nearestEdge.second <= edgeHitRadiusPx -> nearestEdge.first
                                                isPointInQuad(start.x, start.y, listOf(tl, tr, br, bl)) -> QuadDragHandle.MOVE
                                                else -> QuadDragHandle.NONE
                                            }
                                        },
                                        onDragEnd = { activeHandle = QuadDragHandle.NONE },
                                        onDragCancel = { activeHandle = QuadDragHandle.NONE }
                                    ) { change, dragAmount ->
                                        change.consume()
                                        if (imgW <= 1f || imgH <= 1f) return@detectDragGestures
                                        val dx = dragAmount.x / imgW
                                        val dy = dragAmount.y / imgH

                                        fun tryCommit(
                                            nTlX: Float = tlX,
                                            nTlY: Float = tlY,
                                            nTrX: Float = trX,
                                            nTrY: Float = trY,
                                            nBrX: Float = brX,
                                            nBrY: Float = brY,
                                            nBlX: Float = blX,
                                            nBlY: Float = blY
                                        ): Boolean {
                                            val cxTl = nTlX.coerceIn(0f, 1f)
                                            val cyTl = nTlY.coerceIn(0f, 1f)
                                            val cxTr = nTrX.coerceIn(0f, 1f)
                                            val cyTr = nTrY.coerceIn(0f, 1f)
                                            val cxBr = nBrX.coerceIn(0f, 1f)
                                            val cyBr = nBrY.coerceIn(0f, 1f)
                                            val cxBl = nBlX.coerceIn(0f, 1f)
                                            val cyBl = nBlY.coerceIn(0f, 1f)
                                            if (!isValidConvexQuad(cxTl, cyTl, cxTr, cyTr, cxBr, cyBr, cxBl, cyBl)) {
                                                return false
                                            }
                                            tlX = cxTl
                                            tlY = cyTl
                                            trX = cxTr
                                            trY = cyTr
                                            brX = cxBr
                                            brY = cyBr
                                            blX = cxBl
                                            blY = cyBl
                                            return true
                                        }

                                        when (activeHandle) {
                                            QuadDragHandle.TL -> {
                                                if (!tryCommit(nTlX = tlX + dx, nTlY = tlY + dy)) {
                                                    if (!tryCommit(nTlX = tlX + dx)) {
                                                        tryCommit(nTlY = tlY + dy)
                                                    }
                                                }
                                            }
                                            QuadDragHandle.TR -> {
                                                if (!tryCommit(nTrX = trX + dx, nTrY = trY + dy)) {
                                                    if (!tryCommit(nTrX = trX + dx)) {
                                                        tryCommit(nTrY = trY + dy)
                                                    }
                                                }
                                            }
                                            QuadDragHandle.BR -> {
                                                if (!tryCommit(nBrX = brX + dx, nBrY = brY + dy)) {
                                                    if (!tryCommit(nBrX = brX + dx)) {
                                                        tryCommit(nBrY = brY + dy)
                                                    }
                                                }
                                            }
                                            QuadDragHandle.BL -> {
                                                if (!tryCommit(nBlX = blX + dx, nBlY = blY + dy)) {
                                                    if (!tryCommit(nBlX = blX + dx)) {
                                                        tryCommit(nBlY = blY + dy)
                                                    }
                                                }
                                            }
                                            QuadDragHandle.TOP_EDGE -> {
                                                tryCommit(nTlY = tlY + dy, nTrY = trY + dy)
                                            }
                                            QuadDragHandle.BOT_EDGE -> {
                                                tryCommit(nBlY = blY + dy, nBrY = brY + dy)
                                            }
                                            QuadDragHandle.LEFT_EDGE -> {
                                                tryCommit(nTlX = tlX + dx, nBlX = blX + dx)
                                            }
                                            QuadDragHandle.RIGHT_EDGE -> {
                                                tryCommit(nTrX = trX + dx, nBrX = brX + dx)
                                            }
                                            QuadDragHandle.MOVE -> {
                                                val minX = minOf(tlX, trX, brX, blX)
                                                val maxX = maxOf(tlX, trX, brX, blX)
                                                val minY = minOf(tlY, trY, brY, blY)
                                                val maxY = maxOf(tlY, trY, brY, blY)
                                                val sdx = dx.coerceIn(-minX, 1f - maxX)
                                                val sdy = dy.coerceIn(-minY, 1f - maxY)
                                                tryCommit(
                                                    nTlX = tlX + sdx,
                                                    nTlY = tlY + sdy,
                                                    nTrX = trX + sdx,
                                                    nTrY = trY + sdy,
                                                    nBrX = brX + sdx,
                                                    nBrY = brY + sdy,
                                                    nBlX = blX + sdx,
                                                    nBlY = blY + sdy
                                                )
                                            }
                                            QuadDragHandle.NONE -> Unit
                                        }
                                    }
                                }
                        ) {
                            val tl = Offset(imgLeft + tlX * imgW, imgTop + tlY * imgH)
                            val tr = Offset(imgLeft + trX * imgW, imgTop + trY * imgH)
                            val br = Offset(imgLeft + brX * imgW, imgTop + brY * imgH)
                            val bl = Offset(imgLeft + blX * imgW, imgTop + blY * imgH)

                            val quadPath = Path().apply {
                                moveTo(tl.x, tl.y)
                                lineTo(tr.x, tr.y)
                                lineTo(br.x, br.y)
                                lineTo(bl.x, bl.y)
                                close()
                            }
                            val outerPath = Path().apply {
                                addRect(Rect(imgLeft, imgTop, imgLeft + imgW, imgTop + imgH))
                            }
                            val scrimPath = Path.combine(PathOperation.Difference, outerPath, quadPath)
                            drawPath(path = scrimPath, color = Color.Black.copy(alpha = 0.56f))

                            // Bilinear perspective alignment grid inside the quad
                            val gridDiv = if (abs(straightenDeg) >= 0.3f) 4 else 3
                            val guideColor = if (abs(straightenDeg) >= 0.3f) {
                                Color(0xFF80CBC4).copy(alpha = 0.45f)
                            } else {
                                Color.White.copy(alpha = 0.30f)
                            }
                            for (i in 1 until gridDiv) {
                                val t = i.toFloat() / gridDiv.toFloat()
                                val topPt = Offset(tl.x + (tr.x - tl.x) * t, tl.y + (tr.y - tl.y) * t)
                                val botPt = Offset(bl.x + (br.x - bl.x) * t, bl.y + (br.y - bl.y) * t)
                                drawLine(guideColor, topPt, botPt, strokeWidth = 1.dp.toPx())

                                val leftPt = Offset(tl.x + (bl.x - tl.x) * t, tl.y + (bl.y - tl.y) * t)
                                val rightPt = Offset(tr.x + (br.x - tr.x) * t, tr.y + (br.y - tr.y) * t)
                                drawLine(guideColor, leftPt, rightPt, strokeWidth = 1.dp.toPx())
                            }

                            // Quad outer border
                            drawPath(
                                path = quadPath,
                                color = Color(0xFF4DB6AC),
                                style = Stroke(width = 2.5.dp.toPx())
                            )

                            // Edge midpoint grab bars
                            val barHalf = 10.dp.toPx()
                            val edgePairs = listOf(tl to tr, tr to br, br to bl, bl to tl)
                            edgePairs.forEach { (p1, p2) ->
                                val mid = Offset((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f)
                                val len = hypot(p2.x - p1.x, p2.y - p1.y).coerceAtLeast(1f)
                                val ux = (p2.x - p1.x) / len
                                val uy = (p2.y - p1.y) / len
                                val a = Offset(mid.x - ux * barHalf, mid.y - uy * barHalf)
                                val b = Offset(mid.x + ux * barHalf, mid.y + uy * barHalf)
                                drawLine(
                                    color = Color.White.copy(alpha = 0.92f),
                                    start = a,
                                    end = b,
                                    strokeWidth = 4.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }

                            // 4 Corner handles
                            val handleR = 8.5.dp.toPx()
                            listOf(tl, tr, br, bl).forEach { corner ->
                                val cx = corner.x.coerceIn(handleR, (size.width - handleR).coerceAtLeast(handleR))
                                val cy = corner.y.coerceIn(handleR, (size.height - handleR).coerceAtLeast(handleR))
                                val safeCenter = Offset(cx, cy)
                                drawCircle(color = TealPrimary, radius = handleR, center = safeCenter)
                                drawCircle(color = Color.White, radius = handleR * 0.52f, center = safeCenter)
                            }
                        }
                    }
                    }
                }

                // Controls Panel: Straighten Slider + Clarity Filter Chips + Action Buttons
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF151E24))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Fine Straighten Slider (-15° to +15°)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Straighten,
                                    contentDescription = null,
                                    tint = Color(0xFF80CBC4),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "সোজা করুন",
                                    color = Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val snapped = (straightenDeg * 2f).roundToInt() / 2f
                                val formattedDeg = String.format(Locale.US, "%+.1f°", snapped)
                                Text(
                                    text = if (abs(snapped) < 0.25f) "০°" else bn(formattedDeg),
                                    color = Color(0xFF80CBC4),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (abs(straightenDeg) >= 0.25f) {
                                    Surface(
                                        color = Color(0xFF263238),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier
                                            .clickable { straightenDeg = 0f }
                                            .testTag("crop_reset_straighten_btn")
                                    ) {
                                        Text(
                                            text = "০° রিসেট",
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Slider(
                            value = straightenDeg,
                            onValueChange = { straightenDeg = it },
                            valueRange = -15f..15f,
                            colors = SliderDefaults.colors(
                                thumbColor = TealPrimary,
                                activeTrackColor = Color(0xFF4DB6AC),
                                inactiveTrackColor = Color(0xFF37474F)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(30.dp)
                                .testTag("crop_straighten_slider")
                        )
                    }

                    // Simple Enhance Toggle Row (applies cleanly after Crop + Straighten)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoFixHigh,
                            contentDescription = null,
                            tint = Color(0xFF80CBC4),
                            modifier = Modifier.size(15.dp)
                        )
                        Text("স্পষ্টতা:", color = Color(0xFFB0BEC5), fontSize = 11.sp)
                        VisionFilterMode.uiModes.forEach { mode ->
                            val selected = if (mode == VisionFilterMode.ORIGINAL) {
                                selectedFilterMode == VisionFilterMode.ORIGINAL
                            } else {
                                selectedFilterMode != VisionFilterMode.ORIGINAL
                            }
                            Surface(
                                color = if (selected) TealPrimary else Color(0xFF1F2A32),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) TealPrimary else Color(0xFF37474F)
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        if (mode == VisionFilterMode.ORIGINAL) {
                                            selectedFilterMode = VisionFilterMode.ORIGINAL
                                            previewWithFilter = false
                                        } else {
                                            val switched = selectedFilterMode != VisionFilterMode.DOCUMENT_CLEAN
                                            selectedFilterMode = VisionFilterMode.DOCUMENT_CLEAN
                                            previewWithFilter = if (switched) true else !previewWithFilter
                                        }
                                    }
                                    .testTag("crop_filter_${mode.id}")
                            ) {
                                Text(
                                    text = mode.labelBn,
                                    color = if (selected) Color.White else Color(0xFFCFD8DC),
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                        if (selectedFilterMode != VisionFilterMode.ORIGINAL) {
                            Surface(
                                color = if (previewWithFilter) Color(0xFF1B4D47) else Color(0xFF192228),
                                border = BorderStroke(
                                    1.dp,
                                    if (previewWithFilter) Color(0xFF4DB6AC) else Color(0xFF455A64)
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { previewWithFilter = !previewWithFilter }
                                    .testTag("crop_toggle_filter_preview_btn")
                            ) {
                                Text(
                                    text = if (previewWithFilter) "প্রিভিউ চালু" else "প্রিভিউ",
                                    color = if (previewWithFilter) Color(0xFF80CBC4) else Color(0xFFB0BEC5),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    // Bottom Action Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                userAdjustedQuad = true
                                if (onApplyQuadEdit != null || onApplyFullEdit != null) {
                                    rotate90Steps = (rotate90Steps + 1) % 4
                                    rotateQuad90Clockwise()
                                } else {
                                    onRotate90()
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .testTag("crop_rotate_90_btn")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.RotateRight,
                                contentDescription = "৯০ ডিগ্রি ঘোরান",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(" ৯০°", color = Color.White, fontSize = 11.5.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                if (isAutoDetecting) return@OutlinedButton
                                val snapBmp = unfilteredDisplayBitmap.takeIf { !it.isRecycled }
                                    ?: activeDisplayBmp?.takeIf { !it.isRecycled }
                                    ?: return@OutlinedButton
                                userAdjustedQuad = true
                                isAutoDetecting = true
                                uiScope.launch {
                                    try {
                                        val detected = withContext(Dispatchers.Default) {
                                            runCatching { VisionImageOptimizer.detectAutoQuad(snapBmp) }.getOrNull()
                                        }
                                        if (detected != null && !detected.isFullFrame) {
                                            applyQuadValues(detected)
                                        } else {
                                            Toast.makeText(
                                                context,
                                                "কাগজের কিনারা আলাদাভাবে শনাক্ত হয়নি—কোণা ধরে টেনে ক্রপ করুন",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    } finally {
                                        isAutoDetecting = false
                                    }
                                }
                            },
                            enabled = !isAutoDetecting && activeDisplayBmp != null,
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .testTag("crop_auto_fit_btn")
                        ) {
                            Icon(
                                Icons.Rounded.CropFree,
                                contentDescription = "অটো কোণা শনাক্ত করুন",
                                tint = Color(0xFF80CBC4),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(" অটো", color = Color(0xFF80CBC4), fontSize = 11.5.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                userAdjustedQuad = true
                                resetQuadFull()
                            },
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .testTag("crop_reset_full_btn")
                        ) {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = "পূর্ণ ছবি নিন",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(" পূর্ণ", color = Color.White, fontSize = 11.5.sp)
                        }
                        Spacer(Modifier.weight(1f))
                        Button(
                            onClick = {
                                val quad = NormalizedCropQuad(tlX, tlY, trX, trY, brX, brY, blX, blY)
                                when {
                                    onApplyQuadEdit != null -> {
                                        onApplyQuadEdit(rotate90Steps, straightenDeg, quad, selectedFilterMode)
                                    }
                                    onApplyFullEdit != null -> {
                                        val bounds = quad.boundingBounds()
                                        onApplyFullEdit(
                                            rotate90Steps,
                                            straightenDeg,
                                            bounds.leftFrac,
                                            bounds.topFrac,
                                            bounds.rightFrac,
                                            bounds.bottomFrac,
                                            selectedFilterMode
                                        )
                                    }
                                    else -> {
                                        val bounds = quad.boundingBounds()
                                        onApplyCrop(bounds.leftFrac, bounds.topFrac, bounds.rightFrac, bounds.bottomFrac)
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .testTag("crop_apply_btn")
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(" প্রয়োগ", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
