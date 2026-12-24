package com.kgps.result.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kgps.result.bn
import com.kgps.result.photo.PassportBgColor
import com.kgps.result.photo.PassportCustomBgStore
import com.kgps.result.photo.PassportEditSettings
import com.kgps.result.photo.PassportPhotoEngine
import com.kgps.result.photo.PassportPhotoPrefsStore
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun PassportPhotoEditorDialog(
    rawBitmap: Bitmap,
    studentName: String,
    isExistingPhoto: Boolean = false,
    onApply: (Bitmap) -> Unit,
    onOpenManualCrop: () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var prepared by remember(rawBitmap, isExistingPhoto) {
        mutableStateOf(
            if (isExistingPhoto) {
                PassportPreparedSource(
                    rawBitmap = rawBitmap,
                    faces = emptyList(),
                    primaryFaceIndex = 0,
                    personMask = null,
                    maskWidth = 0,
                    maskHeight = 0
                )
            } else null
        )
    }
    var isAnalyzing by remember(rawBitmap, isExistingPhoto) { mutableStateOf(!isExistingPhoto) }
    var isSaving by remember { mutableStateOf(false) }
    var hasRunAnalysis by remember(rawBitmap, isExistingPhoto) { mutableStateOf(!isExistingPhoto) }
    var settings by remember(rawBitmap, isExistingPhoto) {
        mutableStateOf(
            if (isExistingPhoto) {
                PassportEditSettings(
                    autoCrop = false,
                    autoStraighten = false,
                    removeBg = false,
                    bgColor = PassportBgColor.ORIGINAL,
                    smartEnhance = false,
                    brightness = 0f
                )
            } else {
                PassportEditSettings()
            }
        )
    }
    val context = LocalContext.current
    remember(context) { PassportPhotoPrefsStore.load(context) }
    val photoSize by PassportPhotoPrefsStore.sizeFlow.collectAsStateWithLifecycle()
    var compositedBase by remember(rawBitmap) { mutableStateOf<Bitmap?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showGuide by remember { mutableStateOf(!isExistingPhoto) }
    var showSliders by remember { mutableStateOf(isExistingPhoto) }
    var showColorPicker by remember { mutableStateOf(false) }
    var savedCustomColors by remember(context) { mutableStateOf(PassportCustomBgStore.load(context)) }

    // GPU-accelerated live pan/pinch state (no bitmap re-render while finger is dragging)
    var livePanOffset by remember { mutableStateOf(Offset.Zero) }
    var liveScale by remember { mutableFloatStateOf(1f) }
    var isGesturing by remember { mutableStateOf(false) }
    var isSliderDragging by remember { mutableStateOf(false) }
    var gestureCommitVersion by remember { mutableIntStateOf(0) }
    val latestSettings by rememberUpdatedState(settings)
    val latestIsAnalyzing by rememberUpdatedState(isAnalyzing)

    val compareInteraction = remember { MutableInteractionSource() }
    val holdingCompare by compareInteraction.collectIsPressedAsState()

    var analysisJob by remember { mutableStateOf<Job?>(null) }

    val runAutoAnalysis: (PassportBgColor?, Int?) -> Unit = { desiredBg, desiredCustomColor ->
        analysisJob?.cancel()
        analysisJob = scope.launch {
            isAnalyzing = true
            val res = try {
                PassportPhotoEngine.analyzeForPassport(rawBitmap, context)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                PassportPreparedSource(
                    rawBitmap = rawBitmap,
                    faces = emptyList(),
                    primaryFaceIndex = 0,
                    personMask = null,
                    maskWidth = 0,
                    maskHeight = 0
                )
            }
            prepared = res
            hasRunAnalysis = true
            val hasMask = res.personMask != null
            val hasFaces = res.faces.isNotEmpty()
            val chosenBg = when {
                !hasMask -> PassportBgColor.ORIGINAL
                desiredBg != null && !desiredBg.isOriginal -> desiredBg
                else -> PassportBgColor.OFF_WHITE
            }
            val chosenCustomInt = if (chosenBg == PassportBgColor.CUSTOM) {
                desiredCustomColor ?: settings.customBgColorInt ?: PassportCustomBgStore.STUDIO_PRESETS.first()
            } else {
                settings.customBgColorInt
            }
            settings = PassportEditSettings(
                autoCrop = hasFaces,
                autoStraighten = hasFaces,
                removeBg = hasMask && !chosenBg.isOriginal,
                bgColor = chosenBg,
                customBgColorInt = chosenCustomInt,
                selectedFaceIndex = res.primaryFaceIndex,
                smartEnhance = true,
                enhanceStrength = 0.65f
            )
            isAnalyzing = false
        }
    }

    LaunchedEffect(rawBitmap, isExistingPhoto) {
        if (!isExistingPhoto) {
            isAnalyzing = true
            val res = try {
                PassportPhotoEngine.analyzeForPassport(rawBitmap, context)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                PassportPreparedSource(
                    rawBitmap = rawBitmap,
                    faces = emptyList(),
                    primaryFaceIndex = 0,
                    personMask = null,
                    maskWidth = 0,
                    maskHeight = 0
                )
            }
            prepared = res
            hasRunAnalysis = true
            val hasMask = res.personMask != null
            val hasFaces = res.faces.isNotEmpty()
            settings = PassportEditSettings(
                autoCrop = hasFaces,
                autoStraighten = hasFaces,
                removeBg = hasMask,
                bgColor = if (hasMask) PassportBgColor.OFF_WHITE else PassportBgColor.ORIGINAL,
                selectedFaceIndex = res.primaryFaceIndex,
                smartEnhance = true,
                enhanceStrength = 0.65f
            )
            isAnalyzing = false
        }
    }

    val activeBgColorInt = settings.resolvedBgColorInt()
    LaunchedEffect(prepared, activeBgColorInt, settings.featherAmount, settings.selectedFaceIndex) {
        val src = prepared ?: return@LaunchedEffect
        val hasMask = src.personMask != null && src.maskWidth > 0 && src.maskHeight > 0
        if (activeBgColorInt == null || !hasMask) {
            compositedBase = null
            return@LaunchedEffect
        }
        val built = withContext(Dispatchers.Default) {
            try {
                PassportPhotoEngine.buildCompositedBaseBitmap(
                    source = src,
                    bgColor = activeBgColorInt,
                    featherAmount = settings.featherAmount,
                    selectedFaceIndex = settings.selectedFaceIndex
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                null
            }
        }
        compositedBase = built?.takeIf { !it.isRecycled && it.width > 0 && it.height > 0 }
    }

    LaunchedEffect(prepared, compositedBase, settings, photoSize, isSliderDragging) {
        val src = prepared ?: return@LaunchedEffect
        val versionAtStart = gestureCommitVersion
        val rendered = withContext(Dispatchers.Default) {
            try {
                PassportPhotoEngine.renderPassportBitmap(
                    source = src,
                    settings = settings,
                    outputWidth = photoSize.outputWidth,
                    outputHeight = photoSize.outputHeight,
                    preCompositedBase = compositedBase,
                    skipSharpen = isSliderDragging
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                rawBitmap.takeIf { !it.isRecycled && it.width > 0 && it.height > 0 }
            }
        }
        val valid = rendered?.takeIf { !it.isRecycled && it.width > 0 && it.height > 0 }
        if (valid != null) {
            previewBitmap = valid
            if (!isGesturing && versionAtStart == gestureCommitVersion) {
                livePanOffset = Offset.Zero
                liveScale = 1f
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            analysisJob?.cancel()
            compositedBase = null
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
                // Slim Top Bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 4.dp, vertical = 0.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateText)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (isExistingPhoto && !hasRunAnalysis) "ছবি ম্যানুয়ালি সাজান" else "পাসপোর্ট ছবি সাজান",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = SlateText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${studentName.ifBlank { "শিক্ষার্থীর ছবি" }} · ${photoSize.labelBn}",
                                fontSize = 10.sp,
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
                                    Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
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

                // PINNED TOP PREVIEW (stays visible while controls scroll below)
                val srcInfo = prepared
                Surface(
                    color = SlateBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Compact detection status badge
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
                                Text("মুখ ও ব্যাকগ্রাউন্ড বিশ্লেষণ হচ্ছে...", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = IndigoOffice)
                            }
                        }
                    } else if (isExistingPhoto && !hasRunAnalysis) {
                        Surface(
                            color = TealSoft,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Row(
                                Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, tint = TealDark, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "ম্যানুয়াল মোড — ইচ্ছামতো জুম, সোজা বা ফিল্টার বদলান",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TealDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else if (srcInfo != null) {
                        val activeFace = srcInfo.faceAt(settings.selectedFaceIndex)
                        val hasFace = activeFace != null
                        val hasMask = srcInfo.personMask != null
                        val statusText = buildList {
                            if (hasFace) {
                                val deg = activeFace!!.detectedRollDeg.roundToInt()
                                add(
                                    when {
                                        abs(deg) < 1 -> "মুখ সোজা আছে"
                                        settings.autoStraighten -> "মুখ · ${bn(abs(deg).toString())}° সোজা"
                                        else -> "মুখ শনাক্ত"
                                    }
                                )
                            } else {
                                add("মুখ স্পষ্ট পাওয়া যায়নি — ম্যানুয়ালি সাজান")
                            }
                            if (srcInfo.faces.size > 1) {
                                add("${bn(srcInfo.faces.size.toString())} জন পাওয়া গেছে")
                            }
                            if (hasMask && settings.removeBg && !settings.bgColor.isOriginal) {
                                add(
                                    when {
                                        srcInfo.usedFallbackMask -> "স্মার্ট ব্যাকগ্রাউন্ড"
                                        srcInfo.faces.size > 1 -> "অন্যদের বাদ দেওয়া হয়েছে"
                                        else -> "ব্যাকগ্রাউন্ড বদলানো"
                                    }
                                )
                            }
                            if (settings.smartEnhance) {
                                add("স্মার্ট ফিল্টার")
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

                        // Pinned Passport Preview with smooth 60fps GPU drag/pinch gestures
                        Box(
                            modifier = Modifier
                                .height(238.dp)
                                .aspectRatio(photoSize.aspect, matchHeightConstraintsFirst = true)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White)
                                .border(2.dp, TealPrimary.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        if (latestIsAnalyzing) return@awaitEachGesture
                                        var panAccum = Offset.Zero
                                        var scaleAccum = 1f
                                        var moved = false
                                        isGesturing = true
                                        try {
                                            do {
                                                val event = awaitPointerEvent()
                                                val canceled = event.changes.any { it.isConsumed }
                                                if (!canceled) {
                                                    val zoomChange = event.calculateZoom()
                                                    val panChange = event.calculatePan()
                                                    if (zoomChange != 1f || panChange != Offset.Zero) {
                                                        moved = true
                                                        val currentZoom = latestSettings.zoom
                                                        val nextTotalZoom = (currentZoom * scaleAccum * zoomChange).coerceIn(0.65f, 2.8f)
                                                        val appliedFactor = (nextTotalZoom / (currentZoom * scaleAccum).coerceAtLeast(0.01f))
                                                        scaleAccum *= appliedFactor
                                                        panAccum += panChange
                                                        liveScale = scaleAccum
                                                        livePanOffset = panAccum
                                                        event.changes.forEach { if (it.id == down.id || it.pressed) it.consume() }
                                                    }
                                                }
                                            } while (event.changes.any { it.pressed })
                                        } finally {
                                            isGesturing = false
                                            if (moved) {
                                                val s = latestSettings
                                                val boxW = size.width.coerceAtLeast(1).toFloat()
                                                val boxH = size.height.coerceAtLeast(1).toFloat()
                                                val nextZoom = (s.zoom * scaleAccum).coerceIn(0.65f, 2.8f)
                                                val effectiveScale = nextZoom / s.zoom.coerceAtLeast(0.01f)
                                                val dx = -(panAccum.x / boxW) / 0.45f
                                                val dy = -(panAccum.y / boxH) / 0.45f
                                                gestureCommitVersion += 1
                                                settings = s.copy(
                                                    zoom = nextZoom,
                                                    panX = (s.panX * effectiveScale + dx).coerceIn(-1.5f, 1.5f),
                                                    panY = (s.panY * effectiveScale + dy).coerceIn(-1.5f, 1.5f)
                                                )
                                            } else {
                                                livePanOffset = Offset.Zero
                                                liveScale = 1f
                                            }
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            val shownBmp = if (holdingCompare) rawBitmap else previewBitmap
                            val imageModifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    if (!holdingCompare) {
                                        translationX = livePanOffset.x
                                        translationY = livePanOffset.y
                                        scaleX = liveScale
                                        scaleY = liveScale
                                    }
                                }
                            if (shownBmp != null && !shownBmp.isRecycled && shownBmp.width > 0 && shownBmp.height > 0) {
                                Image(
                                    bitmap = shownBmp.asImageBitmap(),
                                    contentDescription = "পাসপোর্ট ছবি প্রিভিউ",
                                    contentScale = ContentScale.Fit,
                                    alignment = Alignment.TopCenter,
                                    modifier = imageModifier
                                )
                            } else if (!rawBitmap.isRecycled && rawBitmap.width > 0 && rawBitmap.height > 0) {
                                Image(
                                    bitmap = rawBitmap.asImageBitmap(),
                                    contentDescription = "আসল ছবি",
                                    contentScale = ContentScale.Fit,
                                    alignment = Alignment.TopCenter,
                                    modifier = imageModifier
                                )
                            }
                            if (showGuide && !holdingCompare) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val ovalW = size.width * 0.54f
                                    val ovalH = size.height * 0.50f
                                    val left = (size.width - ovalW) * 0.5f
                                    val top = size.height * 0.16f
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
                            text = "${photoSize.labelBn} পাসপোর্ট · আঙুল দিয়ে টেনে বা জুম করে সাজান",
                            fontSize = 9.5.sp,
                            color = SlateMuted
                        )
                    }
                }
                HorizontalDivider(color = SlateOutline.copy(alpha = 0.7f), thickness = 1.dp)

                // SCROLLABLE CONTROLS BELOW (preview remains pinned above!)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {

                    // Multiple Face / Person Selector (removes unselected people like background!)
                    val facesList = srcInfo?.faces.orEmpty()
                    if (!isAnalyzing && facesList.size > 1) {
                        Surface(
                            color = IndigoSoft,
                            border = BorderStroke(1.2.dp, IndigoOffice.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("passport_multi_face_picker")
                        ) {
                            Column(Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Groups, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "একাধিক ব্যক্তি পাওয়া গেছে — কাকে রাখবেন বাছুন (বাকিরা রিমুভ হবে)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = IndigoOffice
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    facesList.forEach { faceItem ->
                                        val isSelected = settings.selectedFaceIndex == faceItem.index
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .clickable {
                                                    val hasMask = srcInfo?.personMask != null
                                                    settings = settings.copy(
                                                        selectedFaceIndex = faceItem.index,
                                                        autoCrop = true,
                                                        panX = 0f,
                                                        panY = 0f,
                                                        zoom = 1f,
                                                        removeBg = hasMask || settings.removeBg,
                                                        bgColor = if (hasMask && settings.bgColor.isOriginal) PassportBgColor.OFF_WHITE else settings.bgColor
                                                    )
                                                }
                                                .testTag("passport_face_choice_${faceItem.index}")
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(Color.White)
                                                    .border(
                                                        width = if (isSelected) 2.5.dp else 1.dp,
                                                        color = if (isSelected) TealPrimary else SlateOutline,
                                                        shape = RoundedCornerShape(12.dp)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                val thumb = faceItem.thumbnail
                                                if (thumb != null && !thumb.isRecycled) {
                                                    Image(
                                                        bitmap = thumb.asImageBitmap(),
                                                        contentDescription = "ব্যক্তি ${bn((faceItem.index + 1).toString())}",
                                                        contentScale = ContentScale.Crop,
                                                        alignment = Alignment.TopCenter,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    Icon(Icons.Rounded.Face, contentDescription = null, tint = SlateMuted, modifier = Modifier.size(26.dp))
                                                }
                                                if (isSelected) {
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .padding(2.dp)
                                                            .size(18.dp)
                                                            .clip(CircleShape)
                                                            .background(TealPrimary),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                                    }
                                                }
                                            }
                                            Text(
                                                text = "ব্যক্তি ${bn((faceItem.index + 1).toString())}",
                                                fontSize = 9.5.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) TealDark else SlateText
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Background Color Swatches
                    if (srcInfo?.personMask != null || !isExistingPhoto || hasRunAnalysis) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, SlateOutline),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(horizontal = 9.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text("ব্যাকগ্রাউন্ড রঙ", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SlateText)
                                        if (srcInfo?.usedFallbackMask == true) {
                                            Text(
                                                text = "(স্মার্ট মোড)",
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = SlateMuted
                                            )
                                        }
                                    }
                                    if (srcInfo != null && (srcInfo.personMask == null || srcInfo.faces.isEmpty())) {
                                        TextButton(
                                            onClick = {
                                                runAutoAnalysis(
                                                    settings.bgColor.takeIf { !it.isOriginal },
                                                    settings.customBgColorInt
                                                )
                                            },
                                            enabled = !isAnalyzing,
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("passport_retry_bg_btn")
                                        ) {
                                            Icon(
                                                Icons.Rounded.Refresh,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp),
                                                tint = TealDark
                                            )
                                            Spacer(Modifier.width(3.dp))
                                            Text(
                                                text = "পুনরায় শনাক্ত",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TealDark
                                            )
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val hasMask = prepared?.personMask != null
                                    // Custom Color Picker Chip
                                    val isUnsavedCustomActive = settings.bgColor == PassportBgColor.CUSTOM &&
                                        settings.removeBg &&
                                        settings.customBgColorInt != null &&
                                        settings.customBgColorInt !in savedCustomColors
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clickable(enabled = !isAnalyzing) { showColorPicker = true }
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                            .testTag("passport_bg_picker_btn")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    color = if (isUnsavedCustomActive) {
                                                        Color(settings.customBgColorInt!!)
                                                    } else {
                                                        TealSoft
                                                    }
                                                )
                                                .border(
                                                    width = if (isUnsavedCustomActive) 2.5.dp else 1.dp,
                                                    color = TealPrimary,
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Rounded.Palette,
                                                contentDescription = "কাস্টম রঙ বাছাই করুন",
                                                tint = if (isUnsavedCustomActive && !PassportCustomBgStore.isLightColor(settings.customBgColorInt!!)) {
                                                    Color.White
                                                } else {
                                                    TealDark
                                                },
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Text(
                                            text = "পিকার",
                                            fontSize = 9.sp,
                                            fontWeight = if (isUnsavedCustomActive) FontWeight.Bold else FontWeight.SemiBold,
                                            color = TealDark,
                                            maxLines = 1
                                        )
                                    }

                                    // Standard Preset Swatches (excluding CUSTOM pseudo-entry)
                                    PassportBgColor.entries.filter { it != PassportBgColor.CUSTOM }.forEach { bg ->
                                        val selected = settings.bgColor == bg && (bg.isOriginal || settings.removeBg)
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .clickable(enabled = !isAnalyzing) {
                                                    if (hasMask || bg.isOriginal) {
                                                        settings = settings.copy(
                                                            bgColor = bg,
                                                            removeBg = !bg.isOriginal
                                                        )
                                                    } else {
                                                        runAutoAnalysis(bg, null)
                                                    }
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
                                                    val lightBg = bg.colorInt?.let { PassportCustomBgStore.isLightColor(it) } ?: true
                                                    Icon(
                                                        Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = if (lightBg) TealDark else Color.White,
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

                                    // User-Saved Custom Color Swatches
                                    savedCustomColors.forEachIndexed { idx, colorInt ->
                                        val selected = settings.bgColor == PassportBgColor.CUSTOM &&
                                            settings.removeBg &&
                                            settings.customBgColorInt == colorInt
                                        val hexLabel = PassportCustomBgStore.formatHexColor(colorInt)
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .clickable(enabled = !isAnalyzing) {
                                                    if (hasMask) {
                                                        settings = settings.copy(
                                                            bgColor = PassportBgColor.CUSTOM,
                                                            customBgColorInt = colorInt,
                                                            removeBg = true
                                                        )
                                                    } else {
                                                        runAutoAnalysis(PassportBgColor.CUSTOM, colorInt)
                                                    }
                                                }
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                                .testTag("passport_bg_saved_$idx")
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(colorInt))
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
                                                        tint = if (PassportCustomBgStore.isLightColor(colorInt)) TealDark else Color.White,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = hexLabel,
                                                fontSize = 8.5.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) TealDark else SlateMuted,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                if (!isAnalyzing && srcInfo != null && srcInfo.personMask == null && hasRunAnalysis) {
                                    Text(
                                        text = "ব্যাকগ্রাউন্ড শনাক্ত হয়নি — স্পষ্ট একরঙা দেয়ালের ছবি দিন বা পুনরায় চেষ্টা করুন",
                                        fontSize = 9.5.sp,
                                        color = AmberNotice,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    // Auto Toggle Pills & Quick Actions
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (isExistingPhoto && !hasRunAnalysis) {
                            PassportMiniTogglePill(
                                label = "অটো শনাক্ত",
                                active = false,
                                enabled = !isAnalyzing,
                                icon = Icons.Rounded.AutoFixHigh,
                                onClick = { runAutoAnalysis(null, null) }
                            )
                        } else {
                            PassportMiniTogglePill(
                                label = "অটো ক্রপ",
                                active = settings.autoCrop,
                                enabled = prepared?.face != null,
                                onClick = { settings = settings.copy(autoCrop = !settings.autoCrop, panX = 0f, panY = 0f, zoom = 1f) }
                            )
                            PassportMiniTogglePill(
                                label = "মুখ সোজা",
                                active = settings.autoStraighten,
                                enabled = prepared?.face != null,
                                onClick = { settings = settings.copy(autoStraighten = !settings.autoStraighten) }
                            )
                            PassportMiniTogglePill(
                                label = "ব্যাকগ্রাউন্ড",
                                active = settings.removeBg && !settings.bgColor.isOriginal,
                                enabled = prepared?.personMask != null && !isAnalyzing,
                                testTag = "passport_bg_toggle_pill",
                                onClick = {
                                    val turnOn = !(settings.removeBg && !settings.bgColor.isOriginal)
                                    settings = settings.copy(
                                        removeBg = turnOn,
                                        bgColor = if (turnOn && settings.bgColor.isOriginal) PassportBgColor.OFF_WHITE else settings.bgColor
                                    )
                                }
                            )
                        }
                        PassportMiniTogglePill(
                            label = "স্মার্ট ফিল্টার",
                            active = settings.smartEnhance,
                            enabled = !isAnalyzing,
                            icon = Icons.Rounded.AutoAwesome,
                            onClick = { settings = settings.copy(smartEnhance = !settings.smartEnhance) }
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

                    // Compact Manual Tune Sliders (single-line rows to keep settings tight & preview live)
                    if (showSliders) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, SlateOutline),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                PassportCompactSlider(
                                    label = "সোজা করা",
                                    valueText = "${bn(settings.fineStraightenDeg.roundToInt().toString())}°",
                                    value = settings.fineStraightenDeg,
                                    range = -15f..15f,
                                    onChange = {
                                        isSliderDragging = true
                                        settings = settings.copy(fineStraightenDeg = it)
                                    },
                                    onChangeFinished = { isSliderDragging = false }
                                )
                                PassportCompactSlider(
                                    label = "জুম",
                                    valueText = "${bn((settings.zoom * 100).roundToInt().toString())}%",
                                    value = settings.zoom,
                                    range = 0.7f..2.6f,
                                    onChange = {
                                        isSliderDragging = true
                                        settings = settings.copy(zoom = it)
                                    },
                                    onChangeFinished = { isSliderDragging = false }
                                )
                                if (settings.smartEnhance) {
                                    PassportCompactSlider(
                                        label = "স্মার্ট ফিল্টার",
                                        valueText = "${bn((settings.enhanceStrength * 100).roundToInt().toString())}%",
                                        value = settings.enhanceStrength,
                                        range = 0f..1f,
                                        onChange = {
                                            isSliderDragging = true
                                            settings = settings.copy(enhanceStrength = it)
                                        },
                                        onChangeFinished = { isSliderDragging = false }
                                    )
                                }
                                if (settings.removeBg && !settings.bgColor.isOriginal && prepared?.personMask != null) {
                                    PassportCompactSlider(
                                        label = "ধার মসৃণতা",
                                        valueText = "${bn((settings.featherAmount * 100).roundToInt().toString())}%",
                                        value = settings.featherAmount,
                                        range = 0f..1f,
                                        onChange = {
                                            isSliderDragging = true
                                            settings = settings.copy(featherAmount = it)
                                        },
                                        onChangeFinished = { isSliderDragging = false }
                                    )
                                }
                                PassportCompactSlider(
                                    label = "ব্রাইটনেস",
                                    valueText = "${bn((settings.brightness * 100).roundToInt().toString())}%",
                                    value = settings.brightness,
                                    range = -0.25f..0.25f,
                                    onChange = {
                                        isSliderDragging = true
                                        settings = settings.copy(brightness = it)
                                    },
                                    onChangeFinished = { isSliderDragging = false }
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
                            onClick = {
                                settings = settings.copy(
                                    manualRotate90Steps = (settings.manualRotate90Steps + 1) % 4,
                                    panX = 0f,
                                    panY = 0f
                                )
                            },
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
                                if (isExistingPhoto && !hasRunAnalysis) {
                                    settings = PassportEditSettings(
                                        autoCrop = false,
                                        autoStraighten = false,
                                        removeBg = false,
                                        bgColor = PassportBgColor.ORIGINAL,
                                        smartEnhance = false,
                                        brightness = 0f
                                    )
                                } else {
                                    val res = prepared
                                    settings = PassportEditSettings(
                                        autoCrop = res?.face != null,
                                        autoStraighten = res?.face != null,
                                        removeBg = res?.personMask != null,
                                        bgColor = if (res?.personMask != null) PassportBgColor.OFF_WHITE else PassportBgColor.ORIGINAL,
                                        selectedFaceIndex = res?.primaryFaceIndex ?: 0,
                                        smartEnhance = true,
                                        enhanceStrength = 0.65f
                                    )
                                }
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
                            enabled = !isAnalyzing && !isSaving && !rawBitmap.isRecycled,
                            onClick = {
                                if (isSaving) return@Button
                                isSaving = true
                                scope.launch {
                                    val finalOut = withContext(Dispatchers.Default) {
                                        val src = prepared
                                        if (src != null) {
                                            try {
                                                PassportPhotoEngine.renderPassportBitmap(
                                                    source = src,
                                                    settings = settings,
                                                    outputWidth = photoSize.saveWidth,
                                                    outputHeight = photoSize.saveHeight,
                                                    preCompositedBase = compositedBase,
                                                    skipSharpen = false
                                                )
                                            } catch (_: Throwable) {
                                                previewBitmap?.takeIf { !it.isRecycled } ?: rawBitmap
                                            }
                                        } else {
                                            previewBitmap?.takeIf { !it.isRecycled } ?: rawBitmap
                                        }
                                    }
                                    isSaving = false
                                    if (!finalOut.isRecycled && finalOut.width > 0 && finalOut.height > 0) {
                                        onApply(finalOut)
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1.4f).heightIn(min = 48.dp).testTag("passport_save_btn")
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                            } else {
                                Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(17.dp))
                            }
                            Spacer(Modifier.width(5.dp))
                            Text(if (isSaving) "সংরক্ষণ হচ্ছে..." else "সংরক্ষণ করুন", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showColorPicker) {
        val initialColor = settings.resolvedBgColorInt()
            ?: settings.customBgColorInt
            ?: PassportBgColor.SKY_BLUE.colorInt
            ?: PassportCustomBgStore.STUDIO_PRESETS.first()
        PassportColorPickerDialog(
            initialColorInt = initialColor,
            savedColors = savedCustomColors,
            onApplyColor = { colorInt ->
                showColorPicker = false
                val hasMask = prepared?.personMask != null
                if (hasMask) {
                    settings = settings.copy(
                        bgColor = PassportBgColor.CUSTOM,
                        customBgColorInt = colorInt,
                        removeBg = true
                    )
                } else {
                    runAutoAnalysis(PassportBgColor.CUSTOM, colorInt)
                }
            },
            onSaveAndApplyColor = { colorInt ->
                savedCustomColors = PassportCustomBgStore.saveColor(context, colorInt)
                showColorPicker = false
                val hasMask = prepared?.personMask != null
                if (hasMask) {
                    settings = settings.copy(
                        bgColor = PassportBgColor.CUSTOM,
                        customBgColorInt = colorInt,
                        removeBg = true
                    )
                } else {
                    runAutoAnalysis(PassportBgColor.CUSTOM, colorInt)
                }
            },
            onDeleteSavedColor = { colorInt ->
                savedCustomColors = PassportCustomBgStore.deleteColor(context, colorInt)
            },
            onDismiss = { showColorPicker = false }
        )
    }
}

@Composable
private fun PassportMiniTogglePill(
    label: String,
    active: Boolean,
    enabled: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    testTag: String? = null,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .let { if (testTag != null) it.testTag(testTag) else it }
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
    onChange: (Float) -> Unit,
    onChangeFinished: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            fontSize = 10.5.sp,
            color = SlateText,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(74.dp)
        )
        Slider(
            value = value,
            onValueChange = onChange,
            onValueChangeFinished = onChangeFinished,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = TealPrimary,
                activeTrackColor = TealPrimary
            ),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = valueText,
            fontSize = 10.5.sp,
            color = TealDark,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.width(40.dp)
        )
    }
}

