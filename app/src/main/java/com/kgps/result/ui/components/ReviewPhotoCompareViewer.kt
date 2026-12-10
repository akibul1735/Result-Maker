package com.kgps.result.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.bn
import com.kgps.result.ui.theme.TealPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

@Immutable
data class ReviewPhotoTransform(
    val scale: Float = 1f,
    val normOffsetX: Float = 0f,
    val normOffsetY: Float = 0f,
    val hasUserMoved: Boolean = false
)

@Stable
class ReviewPhotoCompareState {
    var isOpen by mutableStateOf(false)
    var activePageId by mutableStateOf<String?>(null)

    private val transforms = mutableStateMapOf<String, ReviewPhotoTransform>()
    private val bitmapCache = mutableStateMapOf<String, Pair<Any?, Bitmap>>()

    fun toggle() {
        isOpen = !isOpen
    }

    fun close() {
        isOpen = false
    }

    fun getTransform(pageId: String): ReviewPhotoTransform =
        transforms[pageId] ?: ReviewPhotoTransform()

    fun updateTransform(pageId: String, transform: ReviewPhotoTransform) {
        val cleanScale = if (transform.scale <= 1.02f) 1f else transform.scale
        transforms[pageId] = if (cleanScale == 1f && !transform.hasUserMoved) {
            ReviewPhotoTransform()
        } else {
            transform.copy(scale = cleanScale)
        }
    }

    fun resetTransform(pageId: String) {
        transforms[pageId] = ReviewPhotoTransform()
    }

    fun getCachedBitmap(pageId: String, versionKey: Any?): Bitmap? {
        val entry = bitmapCache[pageId] ?: return null
        if (entry.first != versionKey) return null
        return entry.second.takeIf { !it.isRecycled }
    }

    fun putCachedBitmap(pageId: String, versionKey: Any?, bitmap: Bitmap) {
        if (!bitmap.isRecycled) {
            bitmapCache[pageId] = versionKey to bitmap
        }
    }

    fun syncWithPages(pages: List<FullScreenImagePage>, preferredPageId: String? = null) {
        if (pages.isEmpty()) {
            isOpen = false
            activePageId = null
            transforms.clear()
            bitmapCache.clear()
            return
        }
        val validIds = pages.mapTo(HashSet(pages.size)) { it.id }
        transforms.keys.toList().forEach { id ->
            if (id !in validIds) transforms.remove(id)
        }
        bitmapCache.keys.toList().forEach { id ->
            if (id !in validIds) bitmapCache.remove(id)
        }
        val current = activePageId
        if (current == null || current !in validIds) {
            activePageId = preferredPageId?.takeIf { it in validIds } ?: pages.first().id
        }
    }
}

@Composable
fun rememberReviewPhotoCompareState(): ReviewPhotoCompareState =
    remember { ReviewPhotoCompareState() }

internal fun computeHorizontalFitRenderSizePx(
    containerWidthPx: Float,
    containerHeightPx: Float,
    bitmapWidth: Int,
    bitmapHeight: Int
): Pair<Float, Float> {
    if (containerWidthPx <= 0f || containerHeightPx <= 0f) return 0f to 0f
    if (bitmapWidth <= 0 || bitmapHeight <= 0) return containerWidthPx to containerHeightPx
    val fitHeightPx = containerWidthPx * (bitmapHeight.toFloat() / bitmapWidth.toFloat())
    return containerWidthPx to fitHeightPx
}

internal fun computePhotoPanBoundsPx(
    containerWidthPx: Float,
    containerHeightPx: Float,
    baseRenderWidthPx: Float,
    baseRenderHeightPx: Float,
    scale: Float
): Pair<Float, Float> {
    val maxX = ((baseRenderWidthPx * scale - containerWidthPx) * 0.5f).coerceAtLeast(0f)
    val maxY = ((baseRenderHeightPx * scale - containerHeightPx) * 0.5f).coerceAtLeast(0f)
    return maxX to maxY
}

@Composable
fun ReviewPhotoCompareDockedPanel(
    pages: List<FullScreenImagePage>,
    state: ReviewPhotoCompareState,
    panelHeight: Dp,
    modifier: Modifier = Modifier,
    preferredActivePageId: String? = null,
    onActivePageChanged: ((pageId: String, index: Int) -> Unit)? = null,
    onOpenFullScreen: ((pageId: String) -> Unit)? = null,
    testTagPrefix: String = "review_compare"
) {
    LaunchedEffect(pages, preferredActivePageId) {
        state.syncWithPages(pages, preferredActivePageId)
    }

    AnimatedVisibility(
        visible = state.isOpen && pages.isNotEmpty(),
        enter = expandVertically(
            animationSpec = tween(durationMillis = 250),
            expandFrom = Alignment.Top
        ) + fadeIn(animationSpec = tween(durationMillis = 200)),
        exit = shrinkVertically(
            animationSpec = tween(durationMillis = 210),
            shrinkTowards = Alignment.Top
        ) + fadeOut(animationSpec = tween(durationMillis = 160)),
        modifier = modifier
    ) {
        if (pages.isEmpty()) return@AnimatedVisibility

        val initialIndex = remember(pages) {
            val idx = pages.indexOfFirst { it.id == state.activePageId }
            if (idx >= 0) idx else 0
        }
        val pagerState = rememberPagerState(
            initialPage = initialIndex,
            pageCount = { pages.size }
        )
        val scope = rememberCoroutineScope()

        LaunchedEffect(state.activePageId, pages) {
            val target = pages.indexOfFirst { it.id == state.activePageId }
            if (target >= 0 && target != pagerState.currentPage && !pagerState.isScrollInProgress) {
                pagerState.scrollToPage(target)
            }
        }

        LaunchedEffect(pagerState, pages) {
            snapshotFlow { pagerState.settledPage }
                .distinctUntilChanged()
                .collect { settledIdx ->
                    val page = pages.getOrNull(settledIdx) ?: return@collect
                    if (state.activePageId != page.id) {
                        state.activePageId = page.id
                        onActivePageChanged?.invoke(page.id, settledIdx)
                    }
                }
        }

        val currentIdx = pagerState.currentPage.coerceIn(0, pages.lastIndex)
        val currentPage = pages[currentIdx]
        val currentTransform = state.getTransform(currentPage.id)
        val currentScale = currentTransform.scale

        Surface(
            color = Color(0xFF0F172A),
            border = BorderStroke(1.2.dp, TealPrimary.copy(alpha = 0.65f)),
            shape = RoundedCornerShape(12.dp),
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(panelHeight)
                .testTag("${testTagPrefix}_panel")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    userScrollEnabled = currentScale <= 1.02f,
                    key = { idx -> pages.getOrNull(idx)?.id ?: idx },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("${testTagPrefix}_pager")
                ) { pageIndex ->
                    val page = pages[pageIndex]
                    val cached = state.getCachedBitmap(page.id, page.versionKey)
                    val loadedBitmap by produceState<Bitmap?>(
                        initialValue = cached ?: page.previewBitmap?.takeIf { !it.isRecycled },
                        key1 = page.id,
                        key2 = page.versionKey
                    ) {
                        val existing = state.getCachedBitmap(page.id, page.versionKey)
                        if (existing != null) {
                            value = existing
                            return@produceState
                        }
                        val decoded = withContext(Dispatchers.IO) {
                            runCatching { page.loader() }.getOrNull()
                        }
                        if (decoded != null && !decoded.isRecycled) {
                            state.putCachedBitmap(page.id, page.versionKey, decoded)
                            value = decoded
                        }
                    }

                    val density = LocalDensity.current
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clipToBounds()
                    ) {
                        val containerWidthPx = with(density) { maxWidth.toPx() }
                        val containerHeightPx = with(density) { maxHeight.toPx() }
                        val bmp = loadedBitmap?.takeIf { !it.isRecycled }
                        val (baseRenderW, baseRenderH) = if (bmp != null) {
                            computeHorizontalFitRenderSizePx(
                                containerWidthPx = containerWidthPx,
                                containerHeightPx = containerHeightPx,
                                bitmapWidth = bmp.width,
                                bitmapHeight = bmp.height
                            )
                        } else {
                            containerWidthPx to containerHeightPx
                        }

                        val pageTransform = state.getTransform(page.id)
                        val (maxX, maxY) = computePhotoPanBoundsPx(
                            containerWidthPx = containerWidthPx,
                            containerHeightPx = containerHeightPx,
                            baseRenderWidthPx = baseRenderW,
                            baseRenderHeightPx = baseRenderH,
                            scale = pageTransform.scale
                        )
                        val pxOffsetX = if (maxX > 0f && pageTransform.scale > 1.02f) {
                            (pageTransform.normOffsetX * containerWidthPx).coerceIn(-maxX, maxX)
                        } else 0f
                        val pxOffsetY = when {
                            maxY <= 0f -> 0f
                            !pageTransform.hasUserMoved && pageTransform.scale <= 1.02f -> maxY
                            else -> (pageTransform.normOffsetY * containerHeightPx).coerceIn(-maxY, maxY)
                        }

                        val latestTransform by rememberUpdatedState(pageTransform)
                        val latestContainerW by rememberUpdatedState(containerWidthPx)
                        val latestContainerH by rememberUpdatedState(containerHeightPx)
                        val latestBaseW by rememberUpdatedState(baseRenderW)
                        val latestBaseH by rememberUpdatedState(baseRenderH)

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(page.id) {
                                    detectTapGestures(
                                        onDoubleTap = { tap ->
                                            val cur = latestTransform
                                            val cW = latestContainerW
                                            val cH = latestContainerH
                                            if (cur.scale > 1.25f) {
                                                state.resetTransform(page.id)
                                            } else {
                                                val targetScale = 2.25f
                                                val (_, curMaxY) = computePhotoPanBoundsPx(
                                                    containerWidthPx = cW,
                                                    containerHeightPx = cH,
                                                    baseRenderWidthPx = latestBaseW,
                                                    baseRenderHeightPx = latestBaseH,
                                                    scale = cur.scale
                                                )
                                                val curPxX = if (cW > 0f) cur.normOffsetX * cW else 0f
                                                val curPxY = when {
                                                    curMaxY <= 0f -> 0f
                                                    !cur.hasUserMoved && cur.scale <= 1.02f -> curMaxY
                                                    else -> (cur.normOffsetY * cH).coerceIn(-curMaxY, curMaxY)
                                                }
                                                val ratio = targetScale / cur.scale.coerceAtLeast(1f)
                                                val cx = cW * 0.5f
                                                val cy = cH * 0.5f
                                                val newOffX = tap.x - cx - (tap.x - cx - curPxX) * ratio
                                                val newOffY = tap.y - cy - (tap.y - cy - curPxY) * ratio
                                                val (nextMaxX, nextMaxY) = computePhotoPanBoundsPx(
                                                    containerWidthPx = cW,
                                                    containerHeightPx = cH,
                                                    baseRenderWidthPx = latestBaseW,
                                                    baseRenderHeightPx = latestBaseH,
                                                    scale = targetScale
                                                )
                                                val clampedX = newOffX.coerceIn(-nextMaxX, nextMaxX)
                                                val clampedY = newOffY.coerceIn(-nextMaxY, nextMaxY)
                                                state.updateTransform(
                                                    page.id,
                                                    ReviewPhotoTransform(
                                                        scale = targetScale,
                                                        normOffsetX = if (cW > 0f) clampedX / cW else 0f,
                                                        normOffsetY = if (cH > 0f) clampedY / cH else 0f,
                                                        hasUserMoved = true
                                                    )
                                                )
                                            }
                                        }
                                    )
                                }
                                .pointerInput(page.id) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        var activeTransform = false
                                        var accumulatedPan = Offset.Zero
                                        val touchSlop = viewConfiguration.touchSlop
                                        do {
                                            val event = awaitPointerEvent()
                                            val pressedCount = event.changes.count { it.pressed }
                                            val isMultiTouch = pressedCount >= 2
                                            val cur = latestTransform
                                            val cW = latestContainerW
                                            val cH = latestContainerH
                                            val (curMaxX, curMaxY) = computePhotoPanBoundsPx(
                                                containerWidthPx = cW,
                                                containerHeightPx = cH,
                                                baseRenderWidthPx = latestBaseW,
                                                baseRenderHeightPx = latestBaseH,
                                                scale = cur.scale
                                            )
                                            val canScrollVerticallyAt1x = curMaxY > 1f
                                            if (isMultiTouch || cur.scale > 1.02f || canScrollVerticallyAt1x) {
                                                val zoomChange = event.calculateZoom()
                                                val panChange = event.calculatePan()
                                                accumulatedPan += panChange
                                                if (!activeTransform) {
                                                    val isPinch = isMultiTouch || abs(zoomChange - 1f) > 0.02f
                                                    val isZoomedPan = cur.scale > 1.02f && accumulatedPan.getDistance() > touchSlop
                                                    val isVerticalScrollAt1x = cur.scale <= 1.02f &&
                                                        canScrollVerticallyAt1x &&
                                                        abs(accumulatedPan.y) > touchSlop &&
                                                        abs(accumulatedPan.y) > abs(accumulatedPan.x) * 1.1f
                                                    if (isPinch || isZoomedPan || isVerticalScrollAt1x) {
                                                        activeTransform = true
                                                    }
                                                }
                                                if (activeTransform) {
                                                    val nextScale = (cur.scale * zoomChange).coerceIn(1f, 6f)
                                                    val curPxX = if (curMaxX > 0f) cur.normOffsetX * cW else 0f
                                                    val curPxY = when {
                                                        curMaxY <= 0f -> 0f
                                                        !cur.hasUserMoved && cur.scale <= 1.02f -> curMaxY
                                                        else -> (cur.normOffsetY * cH).coerceIn(-curMaxY, curMaxY)
                                                    }
                                                    val (nextMaxX, nextMaxY) = computePhotoPanBoundsPx(
                                                        containerWidthPx = cW,
                                                        containerHeightPx = cH,
                                                        baseRenderWidthPx = latestBaseW,
                                                        baseRenderHeightPx = latestBaseH,
                                                        scale = nextScale
                                                    )
                                                    val nextOff = Offset(curPxX, curPxY) + panChange
                                                    val clampedX = if (nextMaxX > 0f) nextOff.x.coerceIn(-nextMaxX, nextMaxX) else 0f
                                                    val clampedY = if (nextMaxY > 0f) nextOff.y.coerceIn(-nextMaxY, nextMaxY) else 0f
                                                    state.updateTransform(
                                                        page.id,
                                                        ReviewPhotoTransform(
                                                            scale = if (nextScale <= 1.02f) 1f else nextScale,
                                                            normOffsetX = if (cW > 0f) clampedX / cW else 0f,
                                                            normOffsetY = if (cH > 0f) clampedY / cH else 0f,
                                                            hasUserMoved = true
                                                        )
                                                    )
                                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                                }
                                            }
                                        } while (event.changes.any { it.pressed })
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (bmp != null) {
                                val fitHeightDp = with(density) { baseRenderH.toDp() }
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = page.title.ifBlank { "সংযুক্ত ছবি" },
                                    contentScale = ContentScale.FillWidth,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .fillMaxWidth()
                                        .requiredHeight(fitHeightDp)
                                        .graphicsLayer(
                                            scaleX = pageTransform.scale,
                                            scaleY = pageTransform.scale,
                                            translationX = pxOffsetX,
                                            translationY = pxOffsetY
                                        )
                                )
                            } else {
                                CircularProgressIndicator(color = TealPrimary, modifier = Modifier.size(28.dp))
                            }
                        }
                    }
                }

                // Slim top-left status badge (page count + zoom%)
                Surface(
                    color = Color.Black.copy(alpha = 0.62f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.18f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (pages.size > 1) {
                                "${bn((currentIdx + 1).toString())}/${bn(pages.size.toString())}"
                            } else {
                                "মূল ছবি"
                            },
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (currentScale > 1.05f) {
                            Text(
                                text = "${bn((currentScale * 100).toInt().toString())}%",
                                color = TealPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Slim top-right compact controls (Prev/Next + Reset + Fullscreen)
                if (pages.size > 1 || currentScale > 1.05f || onOpenFullScreen != null) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.62f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.18f)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (pages.size > 1) {
                                val canPrev = currentIdx > 0
                                IconButton(
                                    onClick = {
                                        if (canPrev) {
                                            scope.launch { pagerState.animateScrollToPage(currentIdx - 1) }
                                        }
                                    },
                                    enabled = canPrev,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("${testTagPrefix}_prev_btn")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                        contentDescription = "আগের ছবি",
                                        tint = if (canPrev) Color.White else Color.White.copy(alpha = 0.35f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                val canNext = currentIdx < pages.lastIndex
                                IconButton(
                                    onClick = {
                                        if (canNext) {
                                            scope.launch { pagerState.animateScrollToPage(currentIdx + 1) }
                                        }
                                    },
                                    enabled = canNext,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("${testTagPrefix}_next_btn")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "পরের ছবি",
                                        tint = if (canNext) Color.White else Color.White.copy(alpha = 0.35f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (currentScale > 1.05f) {
                                IconButton(
                                    onClick = { state.resetTransform(currentPage.id) },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("${testTagPrefix}_reset_zoom_btn")
                                ) {
                                    Icon(
                                        Icons.Rounded.RestartAlt,
                                        contentDescription = "জুম রিসেট",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            if (onOpenFullScreen != null) {
                                IconButton(
                                    onClick = { onOpenFullScreen(currentPage.id) },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("${testTagPrefix}_fullscreen_btn")
                                ) {
                                    Icon(
                                        Icons.Rounded.OpenInFull,
                                        contentDescription = "ফুলস্ক্রিন",
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReviewPhotoCompareFloatingButton(
    isOpen: Boolean,
    photoCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "review_photo_compare_fab"
) {
    if (photoCount <= 0) return

    val containerColor by animateColorAsState(
        targetValue = if (isOpen) Color(0xFF1E293B) else TealPrimary,
        animationSpec = tween(durationMillis = 220),
        label = "compare_fab_bg"
    )

    Surface(
        onClick = onClick,
        color = containerColor,
        shape = RoundedCornerShape(50),
        shadowElevation = 6.dp,
        border = BorderStroke(
            width = 1.dp,
            color = if (isOpen) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.2f)
        ),
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .animateContentSize(animationSpec = tween(durationMillis = 200))
            .testTag(testTag)
    ) {
        AnimatedContent(
            targetState = isOpen,
            transitionSpec = {
                (fadeIn(tween(180)) + scaleIn(initialScale = 0.88f, animationSpec = tween(180))) togetherWith
                    (fadeOut(tween(140)) + scaleOut(targetScale = 0.88f, animationSpec = tween(140)))
            },
            label = "compare_fab_content"
        ) { open ->
            Row(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = when {
                        open -> Icons.Rounded.Close
                        photoCount > 1 -> Icons.Rounded.PhotoLibrary
                        else -> Icons.Rounded.Image
                    },
                    contentDescription = if (open) "ছবি লুকান" else "সংযুক্ত ছবি দেখুন",
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = if (open) {
                        "লুকান"
                    } else if (photoCount > 1) {
                        "ছবি ${bn(photoCount.toString())}"
                    } else {
                        "ছবি"
                    },
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}
