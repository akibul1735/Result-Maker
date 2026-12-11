package com.kgps.result.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.BlankNumeralStyle
import com.kgps.result.BlankSheetCatalog
import com.kgps.result.Repo
import com.kgps.result.Student
import com.kgps.result.bn
import com.kgps.result.termOrdinalBn
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import kotlin.math.abs
import kotlin.math.roundToInt

enum class ReviewViewMode(val id: String, val labelBn: String) {
    CARD("card", "কার্ড"),
    TABLE("table", "টেবিল")
}

data class CompactReviewPhotoItem(
    val id: String,
    val label: String,
    val bitmap: Bitmap?
)

@Composable
fun CompactPinnedPhotoBar(
    photos: List<CompactReviewPhotoItem>,
    activeIndex: Int,
    pinned: Boolean,
    onTogglePinned: () -> Unit,
    onSelectIndex: (Int) -> Unit,
    onOpenFullScreen: () -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "review_photo"
) {
    if (photos.isEmpty()) return
    val safeIdx = activeIndex.coerceIn(0, photos.lastIndex)
    val active = photos[safeIdx]
    val bmp = active.bitmap?.takeIf { !it.isRecycled }

    Surface(
        color = SlateSurfaceVariant,
        border = BorderStroke(1.dp, if (pinned) TealPrimary.copy(alpha = 0.5f) else SlateOutline),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(5.dp),
                    border = BorderStroke(0.8.dp, SlateOutline),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .size(width = 30.dp, height = 24.dp)
                        .clickable { onOpenFullScreen() }
                        .testTag("${testTagPrefix}_thumb_btn")
                ) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "মূল ছবি প্রিভিউ",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.ZoomIn, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(14.dp))
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (photos.size > 1) "${active.label} (${bn((safeIdx + 1).toString())}/${bn(photos.size.toString())})" else active.label,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (pinned) {
                        Text(
                            text = "ডাবল-ট্যাপ বা টেনে জুম করুন",
                            fontSize = 9.sp,
                            color = SlateMuted,
                            maxLines = 1
                        )
                    }
                }
                if (photos.size > 1) {
                    Surface(
                        onClick = { if (safeIdx > 0) onSelectIndex(safeIdx - 1) },
                        enabled = safeIdx > 0,
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(5.dp),
                        border = BorderStroke(1.dp, SlateOutline)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "আগের ছবি",
                            tint = if (safeIdx > 0) SlateText else SlateMuted.copy(alpha = 0.4f),
                            modifier = Modifier.padding(1.5.dp).size(16.dp)
                        )
                    }
                    Surface(
                        onClick = { if (safeIdx < photos.lastIndex) onSelectIndex(safeIdx + 1) },
                        enabled = safeIdx < photos.lastIndex,
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(5.dp),
                        border = BorderStroke(1.dp, SlateOutline)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "পরের ছবি",
                            tint = if (safeIdx < photos.lastIndex) SlateText else SlateMuted.copy(alpha = 0.4f),
                            modifier = Modifier.padding(1.5.dp).size(16.dp)
                        )
                    }
                }
                Surface(
                    onClick = onOpenFullScreen,
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(5.dp),
                    border = BorderStroke(1.dp, SlateOutline),
                    modifier = Modifier.testTag("${testTagPrefix}_zoom_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.5.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
                    ) {
                        Icon(Icons.Rounded.ZoomIn, contentDescription = "ফুলস্ক্রিন", tint = TealPrimary, modifier = Modifier.size(12.dp))
                        Text("জুম", fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = TealDark)
                    }
                }
                Surface(
                    onClick = onTogglePinned,
                    color = if (pinned) TealPrimary else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(5.dp),
                    border = BorderStroke(1.dp, if (pinned) TealPrimary else SlateOutline),
                    modifier = Modifier.testTag("${testTagPrefix}_pin_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.5.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
                    ) {
                        Icon(
                            Icons.Rounded.PushPin,
                            contentDescription = if (pinned) "পিন সরান" else "ছবি পিন করুন",
                            tint = if (pinned) Color.White else SlateText,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            if (pinned) "লুকান" else "পিন",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (pinned) Color.White else SlateText
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = pinned && bmp != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                if (bmp != null) {
                    var scale by remember(active.id) { mutableFloatStateOf(1f) }
                    var offset by remember(active.id) { mutableStateOf(Offset.Zero) }
                    var boxSize by remember { mutableStateOf(IntSize.Zero) }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(126.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF0F172A))
                            .clipToBounds()
                            .onSizeChanged { boxSize = it }
                            .pointerInput(active.id) {
                                detectTapGestures(
                                    onDoubleTap = { tap ->
                                        if (scale > 1.25f) {
                                            scale = 1f
                                            offset = Offset.Zero
                                        } else {
                                            val target = 2.3f
                                            val maxX = (boxSize.width * (target - 1f) * 0.5f).coerceAtLeast(0f)
                                            val maxY = (boxSize.height * (target - 1f) * 0.5f).coerceAtLeast(0f)
                                            val dx = ((boxSize.width * 0.5f) - tap.x) * (target - 1f) * 0.6f
                                            val dy = ((boxSize.height * 0.5f) - tap.y) * (target - 1f) * 0.6f
                                            scale = target
                                            offset = Offset(dx.coerceIn(-maxX, maxX), dy.coerceIn(-maxY, maxY))
                                        }
                                    }
                                )
                            }
                            .pointerInput(active.id) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    val touchSlop = viewConfiguration.touchSlop
                                    var activeTransform = false
                                    do {
                                        val event = awaitPointerEvent()
                                        val pressed = event.changes.count { it.pressed }
                                        if (pressed >= 2 || scale > 1.02f) {
                                            val z = event.calculateZoom()
                                            val pan = event.calculatePan()
                                            if (!activeTransform && (pressed >= 2 || pan.getDistance() > touchSlop || abs(z - 1f) > 0.02f)) {
                                                activeTransform = true
                                            }
                                            if (activeTransform) {
                                                val nextScale = (scale * z).coerceIn(1f, 5f)
                                                scale = nextScale
                                                if (nextScale <= 1.02f) {
                                                    offset = Offset.Zero
                                                } else {
                                                    val maxX = (boxSize.width * (nextScale - 1f) * 0.5f).coerceAtLeast(0f)
                                                    val maxY = (boxSize.height * (nextScale - 1f) * 0.5f).coerceAtLeast(0f)
                                                    val next = offset + pan
                                                    offset = Offset(next.x.coerceIn(-maxX, maxX), next.y.coerceIn(-maxY, maxY))
                                                }
                                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                                            }
                                        }
                                    } while (event.changes.any { it.pressed })
                                    if (scale <= 1.02f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "পিন করা মূল ছবি",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offset.x,
                                    translationY = offset.y
                                )
                        )
                        if (scale > 1.05f) {
                            Surface(
                                onClick = {
                                    scale = 1f
                                    offset = Offset.Zero
                                },
                                color = Color.Black.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                            ) {
                                Text(
                                    "রিসেট ${bn((scale * 100).toInt().toString())}%",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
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
fun CompactMetricFilterChip(
    label: String,
    count: Int,
    selected: Boolean,
    accentColor: Color,
    softBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val bg = if (selected) accentColor else softBg
    val fg = if (selected) {
        if (bg.luminance() > 0.42f) Color(0xFF0F172A) else Color.White
    } else {
        accentColor
    }
    val borderColor = if (selected) accentColor else accentColor.copy(alpha = 0.28f)
    Surface(
        onClick = onClick,
        color = bg,
        shape = RoundedCornerShape(7.dp),
        border = BorderStroke(if (selected) 1.3.dp else 1.dp, borderColor),
        modifier = modifier.then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = fg,
                maxLines = 1
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = bn(count.toString()),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
fun CompactViewModeSwitch(
    mode: ReviewViewMode,
    onModeChange: (ReviewViewMode) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "review_mode"
) {
    Surface(
        color = SlateSurfaceVariant,
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(7.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ReviewViewMode.entries.forEach { opt ->
                val isSel = mode == opt
                Surface(
                    color = if (isSel) TealPrimary else Color.Transparent,
                    shape = RoundedCornerShape(5.dp),
                    modifier = Modifier
                        .clickable { onModeChange(opt) }
                        .testTag("${testTagPrefix}_${opt.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = if (opt == ReviewViewMode.CARD) Icons.Rounded.ViewAgenda else Icons.Rounded.GridOn,
                            contentDescription = opt.labelBn,
                            tint = if (isSel) Color.White else SlateMuted,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = opt.labelBn,
                            fontSize = 10.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSel) Color.White else SlateText,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CompactFocusReviewBanner(
    currentIndex: Int,
    totalIssues: Int,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onExitFocus: () -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "focus_review",
    statusTextOverride: String? = null,
    isResolvedState: Boolean = false,
    forceShowNavigation: Boolean = false
) {
    val positiveState = totalIssues == 0 || isResolvedState
    Surface(
        color = if (!positiveState) RoseBg else EmeraldSoft,
        border = BorderStroke(1.dp, if (!positiveState) RoseDanger.copy(alpha = 0.45f) else EmeraldGrade.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (!positiveState) Icons.Rounded.CenterFocusStrong else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = if (!positiveState) RoseDanger else EmeraldGrade,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = statusTextOverride ?: if (totalIssues > 0) {
                    "সমস্যা ${(bn((currentIndex + 1).toString()))}/${bn(totalIssues.toString())}"
                } else {
                    "সব সমস্যা সমাধান হয়েছে!"
                },
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (!positiveState) RoseDanger else EmeraldGrade,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (totalIssues > 1 || (forceShowNavigation && totalIssues >= 1)) {
                Surface(
                    onClick = onPrev,
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, SlateOutline),
                    modifier = Modifier.testTag("${testTagPrefix}_prev_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "আগের সমস্যা", tint = SlateText, modifier = Modifier.padding(2.dp).size(17.dp))
                }
                Surface(
                    onClick = onNext,
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, SlateOutline),
                    modifier = Modifier.testTag("${testTagPrefix}_next_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "পরের সমস্যা", tint = SlateText, modifier = Modifier.padding(2.dp).size(17.dp))
                }
            }
            Surface(
                onClick = onExitFocus,
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, SlateOutline),
                modifier = Modifier.testTag("${testTagPrefix}_exit_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "তালিকায় ফিরুন", tint = SlateText, modifier = Modifier.size(12.dp))
                    Text("তালিকা", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                }
            }
        }
    }
}

const val MIN_TABLE_ZOOM = 0.50f
const val MAX_TABLE_ZOOM = 1.60f

@Composable
fun CompactEditModeButton(
    editMode: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    shadowElevation: Dp = 0.dp,
    containerAlpha: Float = 1f,
    testTag: String = "review_edit_mode_btn"
) {
    Surface(
        onClick = onToggle,
        color = (if (editMode) TealPrimary else MaterialTheme.colorScheme.surface)
            .copy(alpha = if (editMode) 1f else containerAlpha),
        shape = RoundedCornerShape(8.dp),
        shadowElevation = shadowElevation,
        border = BorderStroke(1.2.dp, if (editMode) TealPrimary else TealPrimary.copy(alpha = 0.55f)),
        modifier = modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (editMode) Icons.Rounded.Check else Icons.Rounded.Edit,
                contentDescription = if (editMode) "এডিট বন্ধ করুন" else "এডিট চালু করুন",
                tint = if (editMode) Color.White else TealDark,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (editMode) "এডিট চালু" else "এডিট",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (editMode) Color.White else TealDark,
                maxLines = 1
            )
        }
    }
}

@Composable
fun CompactReadOnlyLockHintBanner(
    modifier: Modifier = Modifier
) {
    Surface(
        color = SlateSurfaceVariant,
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(7.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = SlateMuted,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = "নিরাপদ রিভিউ মোড চালু — পরিবর্তনের জন্য উপরে \"এডিট\" চাপুন",
                fontSize = 10.sp,
                color = SlateMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CompactTableZoomControls(
    zoom: Float,
    onZoomChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "table_zoom"
) {
    val canZoomOut = zoom > MIN_TABLE_ZOOM + 0.02f
    val canZoomIn = zoom < MAX_TABLE_ZOOM - 0.02f
    val pct = (zoom * 100f).roundToInt().coerceIn(50, 160)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(7.dp),
        border = BorderStroke(1.dp, SlateOutline),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Surface(
                onClick = { onZoomChange((zoom - 0.10f).coerceIn(MIN_TABLE_ZOOM, MAX_TABLE_ZOOM)) },
                enabled = canZoomOut,
                color = if (canZoomOut) SlateSurfaceVariant else Color.Transparent,
                shape = RoundedCornerShape(5.dp),
                modifier = Modifier.testTag("${testTagPrefix}_out_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ZoomOut,
                    contentDescription = "টেবিল জুম আউট",
                    tint = if (canZoomOut) TealDark else SlateMuted.copy(alpha = 0.4f),
                    modifier = Modifier
                        .padding(horizontal = 5.dp, vertical = 3.dp)
                        .size(14.dp)
                )
            }
            Surface(
                onClick = { onZoomChange(1.0f) },
                color = if (abs(zoom - 1f) > 0.03f) TealSoft else Color.Transparent,
                shape = RoundedCornerShape(5.dp),
                modifier = Modifier.testTag("${testTagPrefix}_reset_btn")
            ) {
                Text(
                    text = "${bn(pct.toString())}%",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (abs(zoom - 1f) > 0.03f) TealDark else SlateText,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
            Surface(
                onClick = { onZoomChange((zoom + 0.10f).coerceIn(MIN_TABLE_ZOOM, MAX_TABLE_ZOOM)) },
                enabled = canZoomIn,
                color = if (canZoomIn) SlateSurfaceVariant else Color.Transparent,
                shape = RoundedCornerShape(5.dp),
                modifier = Modifier.testTag("${testTagPrefix}_in_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ZoomIn,
                    contentDescription = "টেবিল জুম ইন",
                    tint = if (canZoomIn) TealDark else SlateMuted.copy(alpha = 0.4f),
                    modifier = Modifier
                        .padding(horizontal = 5.dp, vertical = 3.dp)
                        .size(14.dp)
                )
            }
        }
    }
}

@Composable
fun Modifier.pinchToZoomTable(
    zoom: Float,
    onZoomChange: (Float) -> Unit
): Modifier {
    val latestZoom by rememberUpdatedState(zoom)
    val latestOnChange by rememberUpdatedState(onZoomChange)
    return this.pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            do {
                val event = awaitPointerEvent()
                val pressed = event.changes.count { it.pressed }
                if (pressed >= 2) {
                    val z = event.calculateZoom()
                    if (abs(z - 1f) > 0.005f) {
                        val next = (latestZoom * z).coerceIn(MIN_TABLE_ZOOM, MAX_TABLE_ZOOM)
                        latestOnChange(next)
                    }
                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                }
            } while (event.changes.any { it.pressed })
        }
    }
}

@Composable
fun CompactSmartSuggestionPill(
    label: String,
    onClick: () -> Unit,
    accentColor: Color = TealPrimary,
    bgColor: Color = TealSoft,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = bgColor,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = if (enabled) 0.4f else 0.2f)),
        modifier = modifier.alpha(if (enabled) 1f else 0.55f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = accentColor, modifier = Modifier.size(12.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CompactTableCellInput(
    value: String,
    onValueChange: (String) -> Unit,
    isNumeric: Boolean,
    isError: Boolean = false,
    isWarning: Boolean = false,
    isSure: Boolean = false,
    readOnly: Boolean = false,
    enabled: Boolean = true,
    zoom: Float = 1f,
    centered: Boolean = true,
    placeholder: String = "",
    onFocusGained: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val bg = when {
        isError -> RoseBg
        isWarning -> AmberBg
        isSure -> EmeraldSoft
        else -> MaterialTheme.colorScheme.surface
    }
    val border = when {
        isError -> RoseDanger
        isWarning -> AmberNotice
        isSure -> EmeraldGrade.copy(alpha = 0.65f)
        else -> SlateOutline
    }
    val textColor = when {
        isError -> RoseDanger
        isWarning -> AmberNotice
        else -> SlateText
    }
    val minH = (28f * zoom).coerceIn(19f, 44f).dp
    val hPad = (4.5f * zoom).coerceIn(2f, 8f).dp
    val vPad = (4f * zoom).coerceIn(1.5f, 7.5f).dp
    val txtSp = (11.5f * zoom).coerceIn(6.5f, 16.5f).sp
    val phSp = (10f * zoom).coerceIn(6f, 14f).sp

    Surface(
        color = bg,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(if (isError || isWarning) 1.2.dp else 1.dp, border),
        modifier = modifier.heightIn(min = minH)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = hPad, vertical = vPad),
            contentAlignment = if (centered) Alignment.Center else Alignment.CenterStart
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                readOnly = readOnly || !enabled,
                singleLine = true,
                textStyle = TextStyle(
                    fontSize = txtSp,
                    fontWeight = if (isError || isWarning || isSure) FontWeight.SemiBold else FontWeight.Normal,
                    color = textColor,
                    textAlign = if (centered) TextAlign.Center else TextAlign.Start
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (isNumeric) KeyboardType.Decimal else KeyboardType.Text
                ),
                cursorBrush = SolidColor(border),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { if (it.isFocused) onFocusGained() },
                decorationBox = { inner ->
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        Text(
                            text = placeholder,
                            fontSize = phSp,
                            color = SlateMuted.copy(alpha = 0.65f),
                            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                            maxLines = 1,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    inner()
                }
            )
        }
    }
}

data class CompactGridCell(
    val label: String,
    val value: String,
    val isHighlighted: Boolean = false,
    val isAutoCalculated: Boolean = false,
    val isSure: Boolean = false,
    val isError: Boolean = false,
    val isWarning: Boolean = false,
    val weight: Float = 1f
)

data class CompactGridHeaderColumn(
    val label: String,
    val isHighlighted: Boolean = false,
    val weight: Float = 1f
)

@Composable
fun CompactStructuredGridHeader(
    leadingLabel: String? = "প্রান্তিক",
    columns: List<CompactGridHeaderColumn>,
    modifier: Modifier = Modifier
) {
    if (columns.isEmpty()) return
    Surface(
        color = TealSoft.copy(alpha = 0.88f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(0.85.dp, TealPrimary.copy(alpha = 0.30f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!leadingLabel.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .background(TealContainer.copy(alpha = 0.72f))
                        .width(50.dp)
                        .padding(horizontal = 3.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = leadingLabel,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TealDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .width(0.75.dp)
                        .fillMaxHeight()
                        .background(TealPrimary.copy(alpha = 0.25f))
                )
            }
            columns.forEachIndexed { idx, col ->
                Box(
                    modifier = Modifier
                        .weight(col.weight.coerceAtLeast(0.4f))
                        .fillMaxHeight()
                        .background(if (col.isHighlighted) TealContainer.copy(alpha = 0.85f) else Color.Transparent)
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = col.label,
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = TealDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
                if (idx < columns.lastIndex) {
                    Box(
                        modifier = Modifier
                            .width(0.75.dp)
                            .fillMaxHeight()
                            .background(TealPrimary.copy(alpha = 0.22f))
                    )
                }
            }
        }
    }
}

@Composable
fun CompactStructuredGridRow(
    termBadge: String? = null,
    cells: List<CompactGridCell>,
    showLabels: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (cells.isEmpty()) return
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(0.75.dp, SlateOutline),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!termBadge.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .background(TealSoft)
                        .then(if (showLabels) Modifier.widthIn(min = 34.dp) else Modifier.width(50.dp))
                        .padding(horizontal = 5.dp, vertical = if (showLabels) 4.dp else 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = termBadge,
                        fontSize = if (showLabels) 11.sp else 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TealDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .width(0.75.dp)
                        .fillMaxHeight()
                        .background(TealPrimary.copy(alpha = 0.25f))
                )
            }
            cells.forEachIndexed { idx, cell ->
                val cellBg = when {
                    cell.isError -> RoseBg
                    cell.isWarning -> AmberBg
                    cell.isHighlighted -> TealContainer.copy(alpha = 0.65f)
                    cell.isSure -> EmeraldSoft.copy(alpha = 0.72f)
                    else -> MaterialTheme.colorScheme.surface
                }
                val labelColor = when {
                    cell.isError -> RoseDanger
                    cell.isWarning -> AmberNotice
                    cell.isHighlighted -> TealDark
                    else -> SlateMuted
                }
                val valueColor = when {
                    cell.isError -> RoseDanger
                    cell.isWarning -> AmberNotice
                    cell.isHighlighted -> TealDark
                    cell.isSure -> EmeraldGrade
                    else -> SlateText
                }
                Column(
                    modifier = Modifier
                        .weight(cell.weight.coerceAtLeast(0.4f))
                        .fillMaxHeight()
                        .background(cellBg)
                        .padding(horizontal = 4.dp, vertical = if (showLabels) 4.dp else 5.5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (showLabels) {
                        Text(
                            text = if (cell.isAutoCalculated) "${cell.label}*" else cell.label,
                            fontSize = 10.sp,
                            lineHeight = 11.5.sp,
                            fontWeight = if (cell.isHighlighted) FontWeight.Bold else FontWeight.Medium,
                            color = labelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val displayValue = if (!showLabels && cell.isAutoCalculated && cell.value.isNotBlank() && cell.value != "—") {
                        "${cell.value}*"
                    } else {
                        cell.value.ifBlank { "—" }
                    }
                    Text(
                        text = displayValue,
                        fontSize = if (showLabels) 12.5.sp else 13.5.sp,
                        lineHeight = if (showLabels) 14.5.sp else 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = valueColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (idx < cells.lastIndex) {
                    Box(
                        modifier = Modifier
                            .width(0.75.dp)
                            .fillMaxHeight()
                            .background(SlateOutline)
                    )
                }
            }
        }
    }
}

@Composable
fun CompactWorkingDaysStrip(
    daysByTerm: List<Pair<Int, String>>,
    numeralStyle: BlankNumeralStyle = BlankNumeralStyle.BENGALI,
    modifier: Modifier = Modifier
) {
    if (daysByTerm.isEmpty()) return
    Surface(
        color = SlateSurfaceVariant,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(0.75.dp, SlateOutline),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "কার্যদিবস",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = TealDark,
                maxLines = 1
            )
            daysByTerm.forEach { (term, days) ->
                val clean = days.trim().takeIf { it.isNotBlank() && !Repo.isBlankOrDashPlaceholder(it) }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(0.6.dp, SlateOutline)
                ) {
                    Text(
                        text = "${termOrdinalBn(term)}: ${clean?.let { BlankSheetCatalog.formatDigits(it, numeralStyle) } ?: "—"}",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (clean != null) SlateText else SlateMuted,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CompactSaveImpactBar(
    addedCount: Int,
    updatedCount: Int,
    skippedCount: Int,
    unchangedCount: Int = 0,
    numeralStyle: BlankNumeralStyle = BlankNumeralStyle.BENGALI,
    modifier: Modifier = Modifier
) {
    fun fInt(v: Int): String = BlankSheetCatalog.formatInt(v, numeralStyle)
    Surface(
        color = SlateBg,
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(6.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("সেভ:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SlateMuted)
            if (addedCount > 0) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(EmeraldGrade))
                    Text("নতুন ${fInt(addedCount)}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = EmeraldGrade)
                }
            }
            if (updatedCount > 0) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(TealPrimary))
                    Text("আপডেট ${fInt(updatedCount)}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TealDark)
                }
            }
            if (unchangedCount > 0) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(SlateMuted))
                    Text("আগেই পূর্ণ ${fInt(unchangedCount)}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = SlateMuted)
                }
            }
            if (skippedCount > 0) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(AmberNotice))
                    Text("বাদ ${fInt(skippedCount)}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = AmberNotice)
                }
            }
            if (addedCount == 0 && updatedCount == 0 && unchangedCount == 0 && skippedCount == 0) {
                Text("কোনো পরিবর্তিত সারি নির্বাচিত নেই", fontSize = 11.sp, color = SlateMuted)
            }
        }
    }
}

fun findBestMatchingStudentByName(
    cls: Int,
    rawName: String,
    existingStudents: List<Student>,
    excludeRoll: Int? = null
): Student? {
    val norm = Repo.normalizeStudentNameForDup(rawName)
    if (norm.length < 3) return null
    val candidates = existingStudents.filter {
        it.cls == cls && it.name.isNotBlank() && (excludeRoll == null || it.roll != excludeRoll)
    }
    if (candidates.isEmpty()) return null
    candidates.firstOrNull { Repo.normalizeStudentNameForDup(it.name) == norm }?.let { return it }

    var best: Student? = null
    var bestScore = Int.MAX_VALUE
    for (st in candidates) {
        val cNorm = Repo.normalizeStudentNameForDup(st.name)
        if (cNorm.contains(norm) || norm.contains(cNorm)) {
            return st
        }
        val dist = levenshteinDistance(norm, cNorm)
        val maxAllowed = if (maxOf(norm.length, cNorm.length) >= 8) 3 else 2
        if (dist <= maxAllowed && dist < bestScore) {
            bestScore = dist
            best = st
        }
    }
    return best
}

private fun levenshteinDistance(a: String, b: String): Int {
    if (a == b) return 0
    if (a.isEmpty()) return b.length
    if (b.isEmpty()) return a.length
    val dp = IntArray(b.length + 1) { it }
    for (i in 1..a.length) {
        var prev = dp[0]
        dp[0] = i
        for (j in 1..b.length) {
            val temp = dp[j]
            dp[j] = if (a[i - 1] == b[j - 1]) {
                prev
            } else {
                1 + minOf(prev, dp[j], dp[j - 1])
            }
            prev = temp
        }
    }
    return dp[b.length]
}
