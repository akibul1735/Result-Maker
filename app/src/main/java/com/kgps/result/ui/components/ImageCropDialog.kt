package com.kgps.result.ui.components

import android.graphics.Bitmap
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.ai.VisionFilterMode
import com.kgps.result.ai.VisionImageOptimizer
import com.kgps.result.bn
import com.kgps.result.ui.theme.TealPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

private enum class DragHandle { NONE, TL, TR, BL, BR, MOVE }

@Composable
fun ImageCropDialog(
    bitmap: Bitmap,
    canRestoreOriginal: Boolean,
    initialFilterMode: VisionFilterMode = VisionFilterMode.DOCUMENT_CLEAN,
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
    onDismiss: () -> Unit
) {
    var leftFrac by remember(bitmap) { mutableFloatStateOf(0f) }
    var topFrac by remember(bitmap) { mutableFloatStateOf(0f) }
    var rightFrac by remember(bitmap) { mutableFloatStateOf(1f) }
    var bottomFrac by remember(bitmap) { mutableFloatStateOf(1f) }
    var rotate90Steps by remember(bitmap) { mutableIntStateOf(0) }
    var straightenDeg by remember(bitmap) { mutableFloatStateOf(0f) }
    var selectedFilterMode by remember(bitmap, initialFilterMode) { mutableStateOf(initialFilterMode) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    // Lightweight live preview bitmap reflecting rotation + chosen clarity filter
    var previewBitmap by remember(bitmap) { mutableStateOf(bitmap) }
    var ownedPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(bitmap, rotate90Steps, selectedFilterMode) {
        val computed = withContext(Dispatchers.Default) {
            val scaledBase = VisionImageOptimizer.scaleDownIfNeeded(bitmap, 880)
            val rotatedBase = if (rotate90Steps % 4 != 0) {
                val r = VisionImageOptimizer.transformBitmap(scaledBase, rotate90Steps = rotate90Steps)
                if (scaledBase !== bitmap && scaledBase !== r && !scaledBase.isRecycled) {
                    scaledBase.recycle()
                }
                r
            } else scaledBase

            val filtered = VisionImageOptimizer.buildFilteredBitmap(
                src = rotatedBase,
                filterMode = selectedFilterMode,
                maxLongestSide = 880
            )
            if (rotatedBase !== bitmap && rotatedBase !== filtered && !rotatedBase.isRecycled) {
                rotatedBase.recycle()
            }
            filtered
        }
        val prevOwned = ownedPreviewBitmap
        previewBitmap = computed
        ownedPreviewBitmap = if (computed !== bitmap) computed else null
        if (prevOwned != null && prevOwned !== computed && !prevOwned.isRecycled) {
            prevOwned.recycle()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            val owned = ownedPreviewBitmap
            if (owned != null && owned !== bitmap && !owned.isRecycled) {
                owned.recycle()
            }
        }
    }

    val density = LocalDensity.current
    val hitRadiusPx = with(density) { 38.dp.toPx() }
    val minSpan = 0.14f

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
                                "ছবি ঠিক করুন (ক্রপ ও সোজা)",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "মার্জিন ক্রপ, সোজা ও স্পষ্ট লেখা মোড বেছে নিন",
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
                                leftFrac = 0f
                                topFrac = 0f
                                rightFrac = 1f
                                bottomFrac = 1f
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
                            Text("আসল ছবি", color = Color(0xFF80CBC4), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Crop & Straighten Preview Canvas Area
                val activeDisplayBmp = if (!previewBitmap.isRecycled) previewBitmap else bitmap
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(12.dp)
                        .clipToBounds()
                        .onSizeChanged { containerSize = it }
                ) {
                    Image(
                        bitmap = activeDisplayBmp.asImageBitmap(),
                        contentDescription = "সম্পাদনার জন্য নির্বাচিত ছবি",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                rotationZ = straightenDeg
                            }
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
                                    var activeHandle = DragHandle.NONE
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            val tl = Offset(imgLeft + leftFrac * imgW, imgTop + topFrac * imgH)
                                            val tr = Offset(imgLeft + rightFrac * imgW, imgTop + topFrac * imgH)
                                            val bl = Offset(imgLeft + leftFrac * imgW, imgTop + bottomFrac * imgH)
                                            val br = Offset(imgLeft + rightFrac * imgW, imgTop + bottomFrac * imgH)

                                            val distances = listOf(
                                                DragHandle.TL to hypot(start.x - tl.x, start.y - tl.y),
                                                DragHandle.TR to hypot(start.x - tr.x, start.y - tr.y),
                                                DragHandle.BL to hypot(start.x - bl.x, start.y - bl.y),
                                                DragHandle.BR to hypot(start.x - br.x, start.y - br.y)
                                            )
                                            val nearest = distances.minByOrNull { it.second }
                                            activeHandle = when {
                                                nearest != null && nearest.second <= hitRadiusPx -> nearest.first
                                                start.x in tl.x..br.x && start.y in tl.y..br.y -> DragHandle.MOVE
                                                else -> DragHandle.NONE
                                            }
                                        },
                                        onDragEnd = { activeHandle = DragHandle.NONE },
                                        onDragCancel = { activeHandle = DragHandle.NONE }
                                    ) { change, dragAmount ->
                                        change.consume()
                                        if (imgW <= 1f || imgH <= 1f) return@detectDragGestures
                                        val dx = dragAmount.x / imgW
                                        val dy = dragAmount.y / imgH
                                        when (activeHandle) {
                                            DragHandle.TL -> {
                                                leftFrac = (leftFrac + dx).coerceIn(0f, rightFrac - minSpan)
                                                topFrac = (topFrac + dy).coerceIn(0f, bottomFrac - minSpan)
                                            }
                                            DragHandle.TR -> {
                                                rightFrac = (rightFrac + dx).coerceIn(leftFrac + minSpan, 1f)
                                                topFrac = (topFrac + dy).coerceIn(0f, bottomFrac - minSpan)
                                            }
                                            DragHandle.BL -> {
                                                leftFrac = (leftFrac + dx).coerceIn(0f, rightFrac - minSpan)
                                                bottomFrac = (bottomFrac + dy).coerceIn(topFrac + minSpan, 1f)
                                            }
                                            DragHandle.BR -> {
                                                rightFrac = (rightFrac + dx).coerceIn(leftFrac + minSpan, 1f)
                                                bottomFrac = (bottomFrac + dy).coerceIn(topFrac + minSpan, 1f)
                                            }
                                            DragHandle.MOVE -> {
                                                val w = rightFrac - leftFrac
                                                val h = bottomFrac - topFrac
                                                val newL = (leftFrac + dx).coerceIn(0f, 1f - w)
                                                val newT = (topFrac + dy).coerceIn(0f, 1f - h)
                                                leftFrac = newL
                                                rightFrac = newL + w
                                                topFrac = newT
                                                bottomFrac = newT + h
                                            }
                                            DragHandle.NONE -> Unit
                                        }
                                    }
                                }
                        ) {
                            val cropRect = Rect(
                                left = imgLeft + leftFrac * imgW,
                                top = imgTop + topFrac * imgH,
                                right = imgLeft + rightFrac * imgW,
                                bottom = imgTop + bottomFrac * imgH
                            )
                            val scrim = Color.Black.copy(alpha = 0.56f)
                            drawRect(scrim, topLeft = Offset(imgLeft, imgTop), size = Size(imgW, (cropRect.top - imgTop).coerceAtLeast(0f)))
                            drawRect(scrim, topLeft = Offset(imgLeft, cropRect.bottom), size = Size(imgW, (imgTop + imgH - cropRect.bottom).coerceAtLeast(0f)))
                            drawRect(scrim, topLeft = Offset(imgLeft, cropRect.top), size = Size((cropRect.left - imgLeft).coerceAtLeast(0f), cropRect.height))
                            drawRect(scrim, topLeft = Offset(cropRect.right, cropRect.top), size = Size((imgLeft + imgW - cropRect.right).coerceAtLeast(0f), cropRect.height))

                            drawRect(
                                color = Color(0xFF4DB6AC),
                                topLeft = cropRect.topLeft,
                                size = cropRect.size,
                                style = Stroke(width = 2.5.dp.toPx())
                            )

                            val gridDiv = if (abs(straightenDeg) >= 0.3f) 4 else 3
                            val stepW = cropRect.width / gridDiv
                            val stepH = cropRect.height / gridDiv
                            val guideColor = if (abs(straightenDeg) >= 0.3f) {
                                Color(0xFF80CBC4).copy(alpha = 0.45f)
                            } else {
                                Color.White.copy(alpha = 0.28f)
                            }
                            for (i in 1 until gridDiv) {
                                drawLine(
                                    guideColor,
                                    Offset(cropRect.left + stepW * i, cropRect.top),
                                    Offset(cropRect.left + stepW * i, cropRect.bottom),
                                    strokeWidth = 1.dp.toPx()
                                )
                                drawLine(
                                    guideColor,
                                    Offset(cropRect.left, cropRect.top + stepH * i),
                                    Offset(cropRect.right, cropRect.top + stepH * i),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }

                            val handleR = 8.dp.toPx()
                            listOf(
                                cropRect.topLeft,
                                cropRect.topRight,
                                cropRect.bottomLeft,
                                cropRect.bottomRight
                            ).forEach { corner ->
                                val cx = corner.x.coerceIn(handleR, (size.width - handleR).coerceAtLeast(handleR))
                                val cy = corner.y.coerceIn(handleR, (size.height - handleR).coerceAtLeast(handleR))
                                val safeCenter = Offset(cx, cy)
                                drawCircle(color = TealPrimary, radius = handleR, center = safeCenter)
                                drawCircle(color = Color.White, radius = handleR * 0.55f, center = safeCenter)
                            }
                        }
                    }
                }

                // Simple Controls Panel: Straighten Slider + Filter Preset Chips + Action Buttons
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

                    // Clarity Filter Preset Row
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
                        Text("ফিল্টার:", color = Color(0xFFB0BEC5), fontSize = 11.sp)
                        VisionFilterMode.entries.forEach { mode ->
                            val selected = selectedFilterMode == mode
                            Surface(
                                color = if (selected) TealPrimary else Color(0xFF1F2A32),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) TealPrimary else Color(0xFF37474F)
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { selectedFilterMode = mode }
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
                    }

                    // Bottom Action Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (onApplyFullEdit != null) {
                                    rotate90Steps = (rotate90Steps + 1) % 4
                                } else {
                                    onRotate90()
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .testTag("crop_rotate_90_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text(" ৯০°", color = Color.White, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                leftFrac = 0f
                                topFrac = 0f
                                rightFrac = 1f
                                bottomFrac = 1f
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .testTag("crop_reset_full_btn")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text(" পূর্ণ", color = Color.White, fontSize = 12.sp)
                        }
                        Spacer(Modifier.weight(1f))
                        Button(
                            onClick = {
                                if (onApplyFullEdit != null) {
                                    onApplyFullEdit(
                                        rotate90Steps,
                                        straightenDeg,
                                        leftFrac,
                                        topFrac,
                                        rightFrac,
                                        bottomFrac,
                                        selectedFilterMode
                                    )
                                } else {
                                    onApplyCrop(leftFrac, topFrac, rightFrac, bottomFrac)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .testTag("crop_apply_btn")
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(" প্রয়োগ করুন", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
