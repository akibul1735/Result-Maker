package com.kgps.result.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.bn
import com.kgps.result.photo.PassportBgColor
import com.kgps.result.photo.PassportEditSettings
import com.kgps.result.photo.PassportPhotoEngine
import com.kgps.result.photo.PassportPreparedSource
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun PassportPhotoEditorDialog(
    rawBitmap: Bitmap,
    studentName: String,
    onApply: (Bitmap) -> Unit,
    onOpenManualCrop: () -> Unit,
    onDismiss: () -> Unit
) {
    var prepared by remember(rawBitmap) { mutableStateOf<PassportPreparedSource?>(null) }
    var isAnalyzing by remember(rawBitmap) { mutableStateOf(true) }
    var settings by remember(rawBitmap) { mutableStateOf(PassportEditSettings()) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showGuide by remember { mutableStateOf(true) }
    var showSliders by remember { mutableStateOf(false) }

    val compareInteraction = remember { MutableInteractionSource() }
    val holdingCompare by compareInteraction.collectIsPressedAsState()

    LaunchedEffect(rawBitmap) {
        isAnalyzing = true
        val res = PassportPhotoEngine.analyzeForPassport(rawBitmap)
        prepared = res
        settings = PassportEditSettings(
            autoCrop = res.face != null,
            autoStraighten = res.face != null,
            removeBg = res.personMask != null,
            bgColor = if (res.personMask != null) PassportBgColor.OFF_WHITE else PassportBgColor.ORIGINAL
        )
        isAnalyzing = false
    }

    LaunchedEffect(prepared, settings) {
        val src = prepared ?: return@LaunchedEffect
        val rendered = withContext(Dispatchers.Default) {
            PassportPhotoEngine.renderPassportBitmap(
                source = src,
                settings = settings,
                outputWidth = PassportPhotoEngine.DEFAULT_OUTPUT_W,
                outputHeight = PassportPhotoEngine.DEFAULT_OUTPUT_H
            )
        }
        val old = previewBitmap
        previewBitmap = rendered
        if (old != null && old !== rendered && !old.isRecycled) {
            // Delaying recycle isn't required since previewBitmap state is replaced atomically on Main thread
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            // Clear reference; GC safely reclaims bitmaps without racing Image draw pass
            previewBitmap = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            color = SlateBg,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("passport_photo_editor_dialog")
        ) {
            Column(Modifier.fillMaxSize()) {
                // Compact Top Bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateText)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "পাসপোর্ট ছবি সাজান",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = SlateText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = studentName.ifBlank { "শিক্ষার্থীর ছবি" },
                                fontSize = 10.5.sp,
                                color = SlateMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable(
                                    interactionSource = compareInteraction,
                                    indication = null,
                                    enabled = !isAnalyzing
                                ) {}
                        ) {
                            Surface(
                                color = if (holdingCompare) IndigoOffice else IndigoSoft,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Compare,
                                        contentDescription = "আসল ছবি দেখুন",
                                        tint = if (holdingCompare) Color.White else IndigoOffice,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        "আসল",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (holdingCompare) Color.White else IndigoOffice
                                    )
                                }
                            }
                        }
                    }
                }

                // Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Detection status badge
                    val srcInfo = prepared
                    if (isAnalyzing) {
                        Surface(
                            color = IndigoSoft,
                            border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Row(
                                Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = IndigoOffice)
                                Text("মুখ শনাক্ত ও ব্যাকগ্রাউন্ড আলাদা হচ্ছে...", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = IndigoOffice)
                            }
                        }
                    } else if (srcInfo != null) {
                        val hasFace = srcInfo.face != null
                        val hasMask = srcInfo.personMask != null
                        val statusText = buildList {
                            if (hasFace) {
                                val deg = srcInfo.face!!.detectedRollDeg.roundToInt()
                                add(if (abs(deg) >= 2) "মুখ শনাক্ত · ${bn(abs(deg).toString())}° সোজা" else "মুখ শনাক্ত হয়েছে")
                            } else {
                                add("মুখ স্পষ্ট পাওয়া যায়নি — ম্যানুয়ালি সাজান")
                            }
                            if (hasMask && settings.removeBg && !settings.bgColor.isOriginal) {
                                add("ব্যাকগ্রাউন্ড বদলানো হয়েছে")
                            }
                        }.joinToString(" · ")
                        Surface(
                            color = if (hasFace) EmeraldSoft else AmberBg,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Row(
                                Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (hasFace) Icons.Rounded.Face else Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = if (hasFace) EmeraldGrade else AmberNotice,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = statusText,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (hasFace) EmeraldGrade else AmberNotice,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // 35:45 Passport Preview with pinch/drag gestures
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .aspectRatio(PassportPhotoEngine.PASSPORT_ASPECT)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White)
                            .border(2.dp, TealPrimary.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                            .pointerInput(isAnalyzing) {
                                if (isAnalyzing) return@pointerInput
                                detectTransformGestures { _, pan, zoomChange, _ ->
                                    if (zoomChange != 1f || pan != Offset.Zero) {
                                        val nextZoom = (settings.zoom * zoomChange).coerceIn(0.65f, 2.8f)
                                        val dx = -(pan.x / size.width.coerceAtLeast(1)) * 1.4f
                                        val dy = -(pan.y / size.height.coerceAtLeast(1)) * 1.4f
                                        settings = settings.copy(
                                            zoom = nextZoom,
                                            panX = (settings.panX + dx).coerceIn(-1.2f, 1.2f),
                                            panY = (settings.panY + dy).coerceIn(-1.2f, 1.2f)
                                        )
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val shownBmp = if (holdingCompare) rawBitmap else previewBitmap
                        if (shownBmp != null && !shownBmp.isRecycled) {
                            Image(
                                bitmap = shownBmp.asImageBitmap(),
                                contentDescription = "পাসপোর্ট ছবি প্রিভিউ",
                                contentScale = if (holdingCompare) ContentScale.Fit else ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                bitmap = rawBitmap.asImageBitmap(),
                                contentDescription = "আসল ছবি",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        if (showGuide && !holdingCompare) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val ovalW = size.width * 0.56f
                                val ovalH = size.height * 0.54f
                                val left = (size.width - ovalW) * 0.5f
                                val top = size.height * 0.14f
                                drawOval(
                                    color = Color.White.copy(alpha = 0.65f),
                                    topLeft = Offset(left, top),
                                    size = Size(ovalW, ovalH),
                                    style = Stroke(
                                        width = 2.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                                    )
                                )
                            }
                        }
                    }
                    Text(
                        text = "৩৫×৪৫ মিমি পাসপোর্ট · আঙুল দিয়ে টেনে বা জুম করে সাজান",
                        fontSize = 9.5.sp,
                        color = SlateMuted
                    )

                    // Background Color Swatches
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, SlateOutline),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("ব্যাকগ্রাউন্ড রঙ", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SlateText)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PassportBgColor.entries.forEach { bg ->
                                    val selected = settings.bgColor == bg && (bg.isOriginal || settings.removeBg)
                                    val hasMask = prepared?.personMask != null
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clickable(enabled = !isAnalyzing && (bg.isOriginal || hasMask)) {
                                                settings = settings.copy(
                                                    bgColor = bg,
                                                    removeBg = !bg.isOriginal
                                                )
                                            }
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                            .testTag("passport_bg_${bg.name.lowercase()}")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    color = bg.colorInt?.let { Color(it) } ?: SlateBg
                                                )
                                                .border(
                                                    width = if (selected) 2.5.dp else 1.dp,
                                                    color = if (selected) TealPrimary else SlateOutline,
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = if (bg == PassportBgColor.SKY_BLUE) Color.White else TealDark,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            } else if (bg.isOriginal) {
                                                Icon(Icons.Rounded.Face, contentDescription = null, tint = SlateMuted, modifier = Modifier.size(15.dp))
                                            }
                                        }
                                        Text(
                                            text = bg.labelBn,
                                            fontSize = 9.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) TealDark else SlateMuted,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Auto Toggle Pills & Quick Actions
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        PassportMiniTogglePill(
                            label = "অটো ক্রপ",
                            active = settings.autoCrop,
                            enabled = prepared?.face != null,
                            onClick = { settings = settings.copy(autoCrop = !settings.autoCrop, panX = 0f, panY = 0f, zoom = 1f) }
                        )
                        PassportMiniTogglePill(
                            label = "অটো সোজা",
                            active = settings.autoStraighten,
                            enabled = prepared?.face != null,
                            onClick = { settings = settings.copy(autoStraighten = !settings.autoStraighten) }
                        )
                        PassportMiniTogglePill(
                            label = "গাইড",
                            active = showGuide,
                            enabled = true,
                            onClick = { showGuide = !showGuide }
                        )
                        PassportMiniTogglePill(
                            label = "ম্যানুয়াল টিউন",
                            active = showSliders,
                            enabled = true,
                            icon = Icons.Rounded.Tune,
                            onClick = { showSliders = !showSliders }
                        )
                    }

                    // Manual Tune Sliders
                    if (showSliders) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, SlateOutline),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                PassportCompactSlider(
                                    label = "সূক্ষ্ম সোজা করা",
                                    valueText = "${bn(settings.fineStraightenDeg.roundToInt().toString())}°",
                                    value = settings.fineStraightenDeg,
                                    range = -15f..15f,
                                    onChange = { settings = settings.copy(fineStraightenDeg = it) }
                                )
                                PassportCompactSlider(
                                    label = "জুম",
                                    valueText = "${bn((settings.zoom * 100).roundToInt().toString())}%",
                                    value = settings.zoom,
                                    range = 0.7f..2.6f,
                                    onChange = { settings = settings.copy(zoom = it) }
                                )
                                if (settings.removeBg && !settings.bgColor.isOriginal && prepared?.personMask != null) {
                                    PassportCompactSlider(
                                        label = "ধার মসৃণতা",
                                        valueText = "${bn((settings.featherAmount * 100).roundToInt().toString())}%",
                                        value = settings.featherAmount,
                                        range = 0f..1f,
                                        onChange = { settings = settings.copy(featherAmount = it) }
                                    )
                                }
                                PassportCompactSlider(
                                    label = "আলো (ব্রাইটনেস)",
                                    valueText = "${bn((settings.brightness * 100).roundToInt().toString())}%",
                                    value = settings.brightness,
                                    range = -0.25f..0.25f,
                                    onChange = { settings = settings.copy(brightness = it) }
                                )
                            }
                        }
                    }

                    // Quick Action Row: Rotate 90, Manual Quad Crop, Reset
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = { settings = settings.copy(manualRotate90Steps = (settings.manualRotate90Steps + 1) % 4) },
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp), tint = TealDark)
                            Spacer(Modifier.width(4.dp))
                            Text("৯০°", fontSize = 11.sp, color = TealDark, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenManualCrop,
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("passport_manual_crop_btn")
                        ) {
                            Icon(Icons.Rounded.Crop, contentDescription = null, modifier = Modifier.size(16.dp), tint = IndigoOffice)
                            Spacer(Modifier.width(4.dp))
                            Text("ক্রপ", fontSize = 11.sp, color = IndigoOffice, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                val res = prepared
                                settings = PassportEditSettings(
                                    autoCrop = res?.face != null,
                                    autoStraighten = res?.face != null,
                                    removeBg = res?.personMask != null,
                                    bgColor = if (res?.personMask != null) PassportBgColor.OFF_WHITE else PassportBgColor.ORIGINAL
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = SlateMuted)
                            Spacer(Modifier.width(4.dp))
                            Text("রিসেট", fontSize = 11.sp, color = SlateMuted, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                }

                // Sticky Save Footer
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text("বাতিল", fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            enabled = !isAnalyzing && previewBitmap != null,
                            onClick = {
                                val src = prepared ?: return@Button
                                val finalOut = PassportPhotoEngine.renderPassportBitmap(
                                    source = src,
                                    settings = settings,
                                    outputWidth = PassportPhotoEngine.DEFAULT_OUTPUT_W,
                                    outputHeight = PassportPhotoEngine.DEFAULT_OUTPUT_H
                                )
                                onApply(finalOut)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1.4f).heightIn(min = 48.dp).testTag("passport_save_btn")
                        ) {
                            Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("সংরক্ষণ করুন", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PassportMiniTogglePill(
    label: String,
    active: Boolean,
    enabled: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Surface(
            color = when {
                !enabled -> SlateBg
                active -> TealPrimary
                else -> MaterialTheme.colorScheme.surface
            },
            border = BorderStroke(1.dp, if (active && enabled) TealPrimary else SlateOutline),
            shape = RoundedCornerShape(999.dp)
        ) {
            Row(
                Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = if (active) Color.White else SlateText, modifier = Modifier.size(13.dp))
                }
                Text(
                    text = label,
                    fontSize = 10.5.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = when {
                        !enabled -> SlateMuted
                        active -> Color.White
                        else -> SlateText
                    },
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun PassportCompactSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 10.5.sp, color = SlateText, fontWeight = FontWeight.Medium)
            Text(valueText, fontSize = 10.5.sp, color = TealDark, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = TealPrimary, activeTrackColor = TealPrimary)
        )
    }
}
