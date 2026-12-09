package com.kgps.result.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.Image
import com.kgps.result.bn
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.TealPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

data class FullScreenImagePage(
    val id: String,
    val title: String = "",
    val subtitle: String? = null,
    val previewBitmap: Bitmap? = null,
    val versionKey: Any? = null,
    val recycleOnDispose: Boolean = false,
    val isConfirmedAdded: Boolean = false,
    val confirmedNote: String? = null,
    val loader: suspend () -> Bitmap?
)

@Composable
fun FullScreenImagePagerDialog(
    pages: List<FullScreenImagePage>,
    initialPageIndex: Int = 0,
    onPageSettled: ((pageId: String, index: Int) -> Unit)? = null,
    onRotatePage: ((pageId: String) -> Unit)? = null,
    onOpenCropPage: ((pageId: String) -> Unit)? = null,
    onToggleConfirmPage: ((pageId: String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    if (pages.isEmpty()) return

    val safeInitial = initialPageIndex.coerceIn(0, pages.lastIndex)
    val pagerState = rememberPagerState(
        initialPage = safeInitial,
        pageCount = { pages.size }
    )
    val scope = rememberCoroutineScope()
    val pageScales = remember { mutableStateMapOf<String, Float>() }
    val pageZoomControl = remember { mutableStateMapOf<String, Pair<Float, Offset>>() }

    val currentPage = pages[pagerState.currentPage.coerceIn(0, pages.lastIndex)]
    val currentScale = pageScales[currentPage.id] ?: 1f

    LaunchedEffect(pagerState, pages) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { settledIdx ->
                val page = pages.getOrNull(settledIdx) ?: return@collect
                onPageSettled?.invoke(page.id, settledIdx)
            }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler { onDismiss() }

        Surface(
            color = Color.Black,
            modifier = Modifier
                .fillMaxSize()
                .testTag("fullscreen_image_pager_dialog")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    userScrollEnabled = currentScale <= 1.02f,
                    key = { idx -> pages.getOrNull(idx)?.id ?: idx },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("fullscreen_image_horizontal_pager")
                ) { pageIndex ->
                    val page = pages[pageIndex]
                    val loadedBitmap by produceState<Bitmap?>(
                        initialValue = page.previewBitmap?.takeIf { !it.isRecycled },
                        key1 = page.id,
                        key2 = page.versionKey
                    ) {
                        val decoded = withContext(Dispatchers.IO) {
                            runCatching { page.loader() }.getOrNull()
                        }
                        if (decoded != null && !decoded.isRecycled) {
                            value = decoded
                        }
                    }

                    // Do not call Bitmap.recycle() synchronously in onDispose; Compose/RenderThread
                    // may still submit or finish a transition frame on exit.
                    DisposableEffect(loadedBitmap, page.previewBitmap, page.recycleOnDispose) {
                        onDispose { }
                    }

                    var scale by remember(page.id) { mutableFloatStateOf(1f) }
                    var offset by remember(page.id) { mutableStateOf(Offset.Zero) }
                    var containerSize by remember { mutableStateOf(IntSize.Zero) }

                    // Sync external zoom +/-/reset controls for current page
                    val externalState = pageZoomControl[page.id]
                    LaunchedEffect(externalState) {
                        if (externalState != null) {
                            scale = externalState.first
                            offset = externalState.second
                            pageScales[page.id] = externalState.first
                        }
                    }

                    // Reset off-screen pages back to 1x so swiping always opens cleanly
                    LaunchedEffect(pagerState.currentPage) {
                        if (pagerState.currentPage != pageIndex && (scale > 1.02f || offset != Offset.Zero)) {
                            scale = 1f
                            offset = Offset.Zero
                            pageScales[page.id] = 1f
                            pageZoomControl.remove(page.id)
                        }
                    }

                    LaunchedEffect(scale) {
                        pageScales[page.id] = scale
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clipToBounds()
                            .onSizeChanged { containerSize = it }
                            .pointerInput(page.id) {
                                detectTapGestures(
                                    onDoubleTap = { tap ->
                                        if (scale > 1.25f) {
                                            scale = 1f
                                            offset = Offset.Zero
                                        } else {
                                            val targetScale = 2.5f
                                            val cx = containerSize.width * 0.5f
                                            val cy = containerSize.height * 0.5f
                                            val dx = (cx - tap.x) * (targetScale - 1f) * 0.65f
                                            val dy = (cy - tap.y) * (targetScale - 1f) * 0.65f
                                            val maxX = (containerSize.width * (targetScale - 1f) * 0.5f).coerceAtLeast(0f)
                                            val maxY = (containerSize.height * (targetScale - 1f) * 0.5f).coerceAtLeast(0f)
                                            scale = targetScale
                                            offset = Offset(dx.coerceIn(-maxX, maxX), dy.coerceIn(-maxY, maxY))
                                        }
                                        pageScales[page.id] = scale
                                    }
                                )
                            }
                            .pointerInput(page.id, pagerState.currentPage) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    var activeTransform = false
                                    val touchSlop = viewConfiguration.touchSlop
                                    do {
                                        val event = awaitPointerEvent()
                                        val pressedCount = event.changes.count { it.pressed }
                                        val isMultiTouch = pressedCount >= 2
                                        if (isMultiTouch || scale > 1.02f) {
                                            val zoomChange = event.calculateZoom()
                                            val panChange = event.calculatePan()
                                            if (!activeTransform) {
                                                if (isMultiTouch ||
                                                    panChange.getDistance() > touchSlop ||
                                                    abs(zoomChange - 1f) > 0.02f
                                                ) {
                                                    activeTransform = true
                                                }
                                            }
                                            if (activeTransform) {
                                                val nextScale = (scale * zoomChange).coerceIn(1f, 6f)
                                                scale = nextScale
                                                if (nextScale <= 1.02f) {
                                                    offset = Offset.Zero
                                                } else {
                                                    val maxX = (containerSize.width * (nextScale - 1f) * 0.5f).coerceAtLeast(0f)
                                                    val maxY = (containerSize.height * (nextScale - 1f) * 0.5f).coerceAtLeast(0f)
                                                    val nextOff = offset + panChange
                                                    offset = Offset(
                                                        x = nextOff.x.coerceIn(-maxX, maxX),
                                                        y = nextOff.y.coerceIn(-maxY, maxY)
                                                    )
                                                }
                                                pageScales[page.id] = scale
                                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                                            }
                                        }
                                    } while (event.changes.any { it.pressed })
                                    if (scale <= 1.02f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                        pageScales[page.id] = 1f
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = loadedBitmap
                        if (bmp != null && !bmp.isRecycled) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = page.title.ifBlank { "ছবি প্রিভিউ" },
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
                        } else {
                            CircularProgressIndicator(color = TealPrimary)
                        }
                    }
                }

                // Top header bar with safe status bar insets
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(Color.Black.copy(alpha = 0.64f))
                        .statusBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (pages.size > 1) {
                                Surface(
                                    color = TealPrimary,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "${bn((pagerState.currentPage + 1).toString())}/${bn(pages.size.toString())}",
                                        color = Color.White,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = currentPage.title.ifBlank { "ছবি (${bn((currentScale * 100).toInt().toString())}%)" },
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (currentPage.isConfirmedAdded) {
                                Surface(
                                    color = EmeraldGrade,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "✓ যুক্ত",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = buildString {
                                currentPage.subtitle?.takeIf { it.isNotBlank() }?.let {
                                    append(it)
                                    append(" · ")
                                }
                                if (pages.size > 1 && currentScale <= 1.02f) {
                                    append("বামে-ডানে স্বাইপ · ")
                                }
                                append("জুম ${bn((currentScale * 100).toInt().toString())}%")
                            },
                            color = Color.White.copy(alpha = 0.82f),
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (onToggleConfirmPage != null) {
                        IconButton(
                            onClick = { onToggleConfirmPage(currentPage.id) },
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("fullscreen_pager_confirm_toggle_btn")
                        ) {
                            Icon(
                                imageVector = if (currentPage.isConfirmedAdded) Icons.Rounded.CheckCircle else Icons.Outlined.CheckCircle,
                                contentDescription = if (currentPage.isConfirmedAdded) "যুক্ত চিহ্ন সরান" else "যুক্ত হিসেবে চিহ্নিত করুন",
                                tint = if (currentPage.isConfirmedAdded) EmeraldGrade else Color.White
                            )
                        }
                    }

                    if (onOpenCropPage != null) {
                        TextButton(
                            onClick = { onOpenCropPage(currentPage.id) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("fullscreen_pager_crop_btn")
                        ) {
                            Icon(Icons.Rounded.Crop, contentDescription = "ক্রপ ও সোজা", tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ক্রপ", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    if (onRotatePage != null) {
                        IconButton(
                            onClick = { onRotatePage(currentPage.id) },
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("fullscreen_pager_rotate_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = "৯০° ঘোরান", tint = Color.White)
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("fullscreen_pager_close_btn")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = Color.White)
                    }
                }

                // Bottom pill bar: Prev/Next page + Zoom Out / Reset / Zoom In with safe navigation bar insets
                Surface(
                    color = Color.Black.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (pages.size > 1) {
                            val canPrev = pagerState.currentPage > 0
                            IconButton(
                                onClick = {
                                    if (canPrev) {
                                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                    }
                                },
                                enabled = canPrev,
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("fullscreen_pager_prev_btn")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "আগের ছবি",
                                    tint = if (canPrev) Color.White else Color.White.copy(alpha = 0.35f)
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                val next = (currentScale - 0.5f).coerceAtLeast(1f)
                                pageZoomControl[currentPage.id] = next to if (next <= 1.02f) Offset.Zero else (pageZoomControl[currentPage.id]?.second ?: Offset.Zero)
                            },
                            enabled = currentScale > 1.02f,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ZoomOut,
                                contentDescription = "জুম কমান",
                                tint = if (currentScale > 1.02f) Color.White else Color.White.copy(alpha = 0.35f)
                            )
                        }

                        if (currentScale > 1.05f) {
                            TextButton(
                                onClick = { pageZoomControl[currentPage.id] = 1f to Offset.Zero },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("রিসেট", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        } else {
                            Text(
                                text = if (pages.size > 1) "${bn((pagerState.currentPage + 1).toString())}/${bn(pages.size.toString())}" else "১০০%",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                val next = (currentScale + 0.5f).coerceAtMost(6f)
                                pageZoomControl[currentPage.id] = next to (pageZoomControl[currentPage.id]?.second ?: Offset.Zero)
                            },
                            enabled = currentScale < 5.95f,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ZoomIn,
                                contentDescription = "জুম বাড়ান",
                                tint = if (currentScale < 5.95f) Color.White else Color.White.copy(alpha = 0.35f)
                            )
                        }

                        if (pages.size > 1) {
                            val canNext = pagerState.currentPage < pages.lastIndex
                            IconButton(
                                onClick = {
                                    if (canNext) {
                                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                    }
                                },
                                enabled = canNext,
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("fullscreen_pager_next_btn")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "পরের ছবি",
                                    tint = if (canNext) Color.White else Color.White.copy(alpha = 0.35f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
