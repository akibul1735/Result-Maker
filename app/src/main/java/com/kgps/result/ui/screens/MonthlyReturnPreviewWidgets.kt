@file:OptIn(ExperimentalLayoutApi::class)

package com.kgps.result.ui.screens

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kgps.result.DocPreviewTheme
import com.kgps.result.MonthlyReturnImportOptions
import com.kgps.result.MonthlyReturnPdfGen
import com.kgps.result.RETURN_MONTH_NAMES_BN
import com.kgps.result.ResolvedMonthlyReturn
import com.kgps.result.SavedMonthlyReturnSummary
import com.kgps.result.bn
import com.kgps.result.pad2Bn
import com.kgps.result.returnMonthNameBn
import com.kgps.result.security.BiometricAvailability
import com.kgps.result.security.BiometricResetAuthenticator
import com.kgps.result.security.BiometricVerificationResult
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.AppThemeState
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

private val RETURN_PAGE_ASPECT_RATIO =
    MonthlyReturnPdfGen.PAGE_W.toFloat() / MonthlyReturnPdfGen.PAGE_H.toFloat()

private fun clampReturnPanOffset(offset: Offset, scale: Float, size: IntSize): Offset {
    if (scale <= 1.02f || size.width <= 0 || size.height <= 0) return Offset.Zero
    val maxX = (size.width * (scale - 1f)) / 2f + size.width * 0.10f
    val maxY = (size.height * (scale - 1f)) / 2f + size.height * 0.22f
    return Offset(
        x = offset.x.coerceIn(-maxX, maxX),
        y = offset.y.coerceIn(-maxY, maxY)
    )
}

private data class ReturnDetailPatch(
    val bitmap: ImageBitmap,
    val u0: Float,
    val v0: Float,
    val u1: Float,
    val v1: Float
)

@Composable
internal fun MonthlyReturnRenderedPage(
    ctx: Context,
    resolved: ResolvedMonthlyReturn,
    pageIndex: Int,
    renderScale: Float,
    modifier: Modifier = Modifier,
    pageAlignment: Alignment = Alignment.Center,
    zoomScale: Float = 1f,
    panOffset: Offset = Offset.Zero,
    isActivePage: Boolean = true
) {
    val isDarkPreview = AppThemeState.isDark
    val baseBmp by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = resolved,
        key2 = pageIndex,
        key3 = renderScale to isDarkPreview
    ) {
        value = withContext(Dispatchers.Default) {
            MonthlyReturnPdfGen.renderPageBitmap(
                ctx = ctx,
                resolved = resolved,
                pageIndex = pageIndex,
                scale = renderScale,
                darkPreview = isDarkPreview
            ).asImageBitmap()
        }
    }

    var detailPatch by remember(resolved, pageIndex, isDarkPreview) { mutableStateOf<ReturnDetailPatch?>(null) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer(
                scaleX = zoomScale,
                scaleY = zoomScale,
                translationX = panOffset.x,
                translationY = panOffset.y
            ),
        contentAlignment = pageAlignment
    ) {
        val availW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val availH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val availableRatio = availW / availH
        val isWidthConstrained = availableRatio <= RETURN_PAGE_ASPECT_RATIO
        val paperW = if (isWidthConstrained) availW else availH * RETURN_PAGE_ASPECT_RATIO
        val paperH = if (isWidthConstrained) availW / RETURN_PAGE_ASPECT_RATIO else availH
        val paperLeft = (availW - paperW) / 2f
        val paperTop = when (pageAlignment) {
            Alignment.TopCenter -> 0f
            Alignment.BottomCenter -> availH - paperH
            else -> (availH - paperH) / 2f
        }

        LaunchedEffect(
            isActivePage,
            zoomScale,
            panOffset,
            availW,
            availH,
            paperW,
            paperH,
            paperLeft,
            paperTop,
            resolved,
            pageIndex,
            renderScale,
            isDarkPreview
        ) {
            if (!isActivePage || zoomScale <= 1.2f || paperW <= 1f || paperH <= 1f) {
                detailPatch = null
                return@LaunchedEffect
            }
            val baseFitScale = (paperW / MonthlyReturnPdfGen.PAGE_W.toFloat()).coerceAtLeast(0.5f)
            val targetScale = (baseFitScale * zoomScale * 1.35f).coerceIn(renderScale + 0.5f, 10.0f)
            if (targetScale <= renderScale + 0.35f) {
                detailPatch = null
                return@LaunchedEffect
            }
            delay(85L)

            val pivotX = availW / 2f
            val pivotY = availH / 2f
            val rawU0 = (((0f - pivotX - panOffset.x) / zoomScale + pivotX - paperLeft) / paperW).coerceIn(0f, 1f)
            val rawU1 = (((availW - pivotX - panOffset.x) / zoomScale + pivotX - paperLeft) / paperW).coerceIn(0f, 1f)
            val rawV0 = (((0f - pivotY - panOffset.y) / zoomScale + pivotY - paperTop) / paperH).coerceIn(0f, 1f)
            val rawV1 = (((availH - pivotY - panOffset.y) / zoomScale + pivotY - paperTop) / paperH).coerceIn(0f, 1f)
            if (rawU1 - rawU0 < 0.01f || rawV1 - rawV0 < 0.01f) {
                detailPatch = null
                return@LaunchedEffect
            }

            val padU = (rawU1 - rawU0) * 0.10f
            val padV = (rawV1 - rawV0) * 0.10f
            val mu0 = (rawU0 - padU).coerceIn(0f, 1f)
            val mu1 = (rawU1 + padU).coerceIn(0f, 1f)
            val mv0 = (rawV0 - padV).coerceIn(0f, 1f)
            val mv1 = (rawV1 + padV).coerceIn(0f, 1f)

            val rendered = withContext(Dispatchers.Default) {
                MonthlyReturnPdfGen.renderPageRegionBitmap(
                    ctx = ctx,
                    resolved = resolved,
                    pageIndex = pageIndex,
                    srcLeftNorm = mu0,
                    srcTopNorm = mv0,
                    srcRightNorm = mu1,
                    srcBottomNorm = mv1,
                    scale = targetScale,
                    darkPreview = isDarkPreview
                )?.asImageBitmap()
            }
            detailPatch = rendered?.let {
                ReturnDetailPatch(bitmap = it, u0 = mu0, v0 = mv0, u1 = mu1, v1 = mv1)
            }
        }

        val paperModifier = if (!isWidthConstrained) {
            Modifier.fillMaxHeight().aspectRatio(RETURN_PAGE_ASPECT_RATIO)
        } else {
            Modifier.fillMaxWidth().aspectRatio(RETURN_PAGE_ASPECT_RATIO)
        }

        Surface(
            color = if (isDarkPreview) Color(DocPreviewTheme.DARK_PAPER_BG) else Color.White,
            border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.9f)),
            shadowElevation = 4.dp,
            shape = RoundedCornerShape(6.dp),
            modifier = paperModifier
        ) {
            val loaded = baseBmp
            if (loaded != null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cw = size.width.roundToInt().coerceAtLeast(1)
                    val ch = size.height.roundToInt().coerceAtLeast(1)
                    drawImage(
                        image = loaded,
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(cw, ch),
                        filterQuality = FilterQuality.High
                    )
                    val patch = if (isActivePage && zoomScale > 1.2f) detailPatch else null
                    if (patch != null) {
                        val dstLeft = (patch.u0 * size.width).roundToInt()
                        val dstTop = (patch.v0 * size.height).roundToInt()
                        val dstRight = (patch.u1 * size.width).roundToInt()
                        val dstBottom = (patch.v1 * size.height).roundToInt()
                        val dw = (dstRight - dstLeft).coerceAtLeast(1)
                        val dh = (dstBottom - dstTop).coerceAtLeast(1)
                        drawImage(
                            image = patch.bitmap,
                            dstOffset = IntOffset(dstLeft, dstTop),
                            dstSize = IntSize(dw, dh),
                            filterQuality = FilterQuality.High
                        )
                    }
                }
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = TealPrimary, modifier = Modifier.size(28.dp))
                }
            }
        }
    }
}

@Composable
internal fun MonthlyReturnFullscreenPreviewDialog(
    ctx: Context,
    resolved: ResolvedMonthlyReturn,
    initialPageIndex: Int,
    onPageChanged: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val fsPagerState = rememberPagerState(
        initialPage = initialPageIndex.coerceIn(0, 1),
        pageCount = { 2 }
    )
    var fsScale by remember { mutableFloatStateOf(1f) }
    var fsPan by remember { mutableStateOf(Offset.Zero) }
    var fsSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(fsPagerState.currentPage) {
        fsScale = 1f
        fsPan = Offset.Zero
        onPageChanged(fsPagerState.currentPage)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color(0xFF0F172A),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                HorizontalPager(
                    state = fsPagerState,
                    userScrollEnabled = fsScale <= 1.05f,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 60.dp, bottom = 54.dp, start = 8.dp, end = 8.dp)
                        .testTag("monthly_return_fullscreen_pager")
                ) { pageIdx ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clipToBounds()
                            .onSizeChanged { fsSize = it }
                            .pointerInput(pageIdx) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (fsScale > 1.05f) {
                                            fsScale = 1f
                                            fsPan = Offset.Zero
                                        } else {
                                            fsScale = 2.3f
                                        }
                                    }
                                )
                            }
                            .pointerInput(pageIdx) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    do {
                                        val event = awaitPointerEvent()
                                        val pointerCount = event.changes.count { it.pressed }
                                        val zoomChange = event.calculateZoom()
                                        val panChange = event.calculatePan()
                                        if (pointerCount >= 2 || fsScale > 1.02f) {
                                            val nextScale = (fsScale * zoomChange).coerceIn(1f, 5.5f)
                                            fsScale = nextScale
                                            fsPan = clampReturnPanOffset(fsPan + panChange, nextScale, fsSize)
                                            if (pointerCount >= 2 || abs(zoomChange - 1f) > 0.01f || fsScale > 1.02f) {
                                                event.changes.forEach { it.consume() }
                                            }
                                        }
                                    } while (event.changes.any { it.pressed })
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        MonthlyReturnRenderedPage(
                            ctx = ctx,
                            resolved = resolved,
                            pageIndex = pageIdx,
                            renderScale = 3.0f,
                            zoomScale = fsScale,
                            panOffset = fsPan,
                            isActivePage = fsPagerState.currentPage == pageIdx
                        )
                    }
                }

                // Top Header Bar (Page badge + Close)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        val pageLabel = if (fsPagerState.currentPage == 0) "মূল রিটার্ন" else "হাজিরা ও ফলাফল"
                        Text(
                            text = "পৃষ্ঠা ${bn((fsPagerState.currentPage + 1).toString())}/২ ($pageLabel) · ডাবল ট্যাপে জুম",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(999.dp))
                            .testTag("monthly_return_fullscreen_close_btn")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "ফুল স্ক্রিন বন্ধ করুন", tint = Color.White)
                    }
                }

                // Bottom Page Switch Controls
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconButton(
                        onClick = {
                            scope.launch {
                                fsPagerState.animateScrollToPage((fsPagerState.currentPage - 1).coerceAtLeast(0))
                            }
                        },
                        enabled = fsPagerState.currentPage > 0,
                        modifier = Modifier
                            .size(48.dp)
                            .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(999.dp))
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "আগের পৃষ্ঠা",
                            tint = if (fsPagerState.currentPage > 0) Color.White else Color.White.copy(alpha = 0.3f)
                        )
                    }
                    Text(
                        text = "${bn((fsPagerState.currentPage + 1).toString())} / ২",
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(
                        onClick = {
                            scope.launch {
                                fsPagerState.animateScrollToPage((fsPagerState.currentPage + 1).coerceAtMost(1))
                            }
                        },
                        enabled = fsPagerState.currentPage < 1,
                        modifier = Modifier
                            .size(48.dp)
                            .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(999.dp))
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "পরের পৃষ্ঠা",
                            tint = if (fsPagerState.currentPage < 1) Color.White else Color.White.copy(alpha = 0.3f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun MonthlyReturnMonthManagerDialog(
    currentYear: Int,
    currentMonth: Int,
    fiscalStartMonth: Int = com.kgps.result.DEFAULT_FISCAL_YEAR_START_MONTH,
    savedMonths: List<SavedMonthlyReturnSummary>,
    onUpdateFiscalStartMonth: (Int) -> Unit = {},
    onSwitchMonth: (year: Int, month: Int, copyCurrentBaseline: Boolean) -> Unit,
    onDeleteMonth: (year: Int, month: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var pickYear by remember { mutableIntStateOf(currentYear) }
    var pickMonth by remember { mutableIntStateOf(currentMonth) }
    var copyFromCurrent by remember { mutableStateOf(true) }
    var showFiscalEditor by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("মাস নির্বাচন ও সংরক্ষিত রিটার্ন", fontWeight = FontWeight.Bold, fontSize = 15.5.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    onClick = { showFiscalEditor = !showFiscalEditor },
                    color = TealSoft,
                    border = BorderStroke(1.dp, TealContainer),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.fillMaxWidth().testTag("monthly_return_fiscal_year_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "সরকারি/অর্থবছর: ${com.kgps.result.fiscalYearLabelBn(pickYear, pickMonth, fiscalStartMonth)}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = TealDark
                            )
                            Text(
                                text = "কোন মাস থেকে কোন মাস হিসাব হবে তা বদলাতে ট্যাপ করুন",
                                fontSize = 9.5.sp,
                                color = SlateMuted
                            )
                        }
                        Text(
                            text = if (showFiscalEditor) "বন্ধ" else "বদলান",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TealPrimary
                        )
                    }
                }
                if (showFiscalEditor) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        RETURN_MONTH_NAMES_BN.forEachIndexed { idx, name ->
                            val m = idx + 1
                            FilterChip(
                                selected = fiscalStartMonth == m,
                                onClick = { onUpdateFiscalStartMonth(m) },
                                label = {
                                    Text(
                                        "$name→${returnMonthNameBn(com.kgps.result.fiscalYearEndMonth(m))}",
                                        fontSize = 9.5.sp
                                    )
                                }
                            )
                        }
                    }
                }
                Text("নতুন বা কাঙ্ক্ষিত মাস বেছে নিন:", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    (2024..2028).forEach { y ->
                        FilterChip(
                            selected = pickYear == y,
                            onClick = { pickYear = y },
                            label = { Text(bn(y.toString()), fontSize = 11.sp) }
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    RETURN_MONTH_NAMES_BN.forEachIndexed { idx, name ->
                        val m = idx + 1
                        FilterChip(
                            selected = pickMonth == m,
                            onClick = { pickMonth = m },
                            label = { Text(name, fontSize = 10.5.sp) }
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = copyFromCurrent, onCheckedChange = { copyFromCurrent = it })
                    Text("নতুন মাস হলে বর্তমান মাসের স্থায়ী ও স্কুল তথ্য কপি করবে", fontSize = 11.sp, color = SlateMuted)
                }

                if (savedMonths.isNotEmpty()) {
                    HorizontalDivider(color = SlateOutline)
                    Text("ইতিমধ্যে সংরক্ষিত মাসসমূহ:", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                    Box(modifier = Modifier.fillMaxWidth().height(135.dp)) {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            items(savedMonths, key = { it.monthKey }) { item ->
                                val isCur = item.year == currentYear && item.month == currentMonth
                                Surface(
                                    onClick = { onSwitchMonth(item.year, item.month, false) },
                                    color = if (isCur) TealSoft else SlateBg,
                                    border = BorderStroke(1.dp, if (isCur) TealPrimary else SlateOutline),
                                    shape = RoundedCornerShape(9.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                "${returnMonthNameBn(item.month)}/ ${bn(item.year.toString())}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = if (isCur) TealDark else SlateText
                                            )
                                            Text(
                                                "শিক্ষক ${pad2Bn(item.teacherCount)} · শিক্ষার্থী ${bn(item.totalStudents.toString())}",
                                                fontSize = 10.sp,
                                                color = SlateMuted
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteMonth(item.year, item.month) },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, "মুছুন", tint = RoseDanger, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSwitchMonth(pickYear, pickMonth, copyFromCurrent) }) {
                Text("এই মাস খুলুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বন্ধ") }
        }
    )
}

@Composable
internal fun MonthlyReturnAppImportDialog(
    studentCount: Int,
    teacherCount: Int,
    schoolName: String,
    onConfirmImport: (MonthlyReturnImportOptions) -> Unit,
    onDismiss: () -> Unit
) {
    var impSchool by remember { mutableStateOf(true) }
    var impTeachers by remember { mutableStateOf(true) }
    var impStudents by remember { mutableStateOf(true) }
    var impLastExam by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("অ্যাপ থেকে তথ্য আনুন", fontWeight = FontWeight.Bold, fontSize = 15.5.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    "এটি একমুখী (Read-Only) আমদানি। এখানে আনলেও বা পরিবর্তন করলেও মূল অ্যাপের কোনো ডেটা বদলাবে না।",
                    fontSize = 11.sp,
                    color = TealDark
                )
                ImportOptionCheckRow(
                    checked = impSchool,
                    onCheckedChange = { impSchool = it },
                    title = "বিদ্যালয়ের নাম, উপজেলা ও জেলা",
                    subtitle = schoolName.ifBlank { "অ্যাপ সেটিংস থেকে" }
                )
                ImportOptionCheckRow(
                    checked = impTeachers,
                    onCheckedChange = { impTeachers = it },
                    title = "শিক্ষক তালিকা ও মোবাইল নম্বর",
                    subtitle = "অ্যাপে সংরক্ষিত ${bn(teacherCount.toString())} জন শিক্ষক"
                )
                ImportOptionCheckRow(
                    checked = impStudents,
                    onCheckedChange = { impStudents = it },
                    title = "শ্রেণিভিত্তিক ছাত্র-ছাত্রী ও হিন্দু/বিশেষ সংখ্যা",
                    subtitle = "অ্যাপের মোট ${bn(studentCount.toString())} জন শিক্ষার্থী থেকে"
                )
                ImportOptionCheckRow(
                    checked = impLastExam,
                    onCheckedChange = { impLastExam = it },
                    title = "গত চূড়ান্ত মূল্যায়নের ফলাফল",
                    subtitle = "মূল্যায়িত পাশ-ফেল হিসাব"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmImport(
                        MonthlyReturnImportOptions(
                            importSchoolProfile = impSchool,
                            importTeachers = impTeachers,
                            importStudentCounts = impStudents,
                            importLastFinalResults = impLastExam
                        )
                    )
                }
            ) {
                Text("তথ্য আনুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}

@Composable
private fun ImportOptionCheckRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    title: String,
    subtitle: String
) {
    Surface(
        onClick = { onCheckedChange(!checked) },
        color = SlateBg,
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = checked, onCheckedChange = onCheckedChange)
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = SlateText)
                Text(subtitle, fontSize = 10.sp, color = SlateMuted)
            }
        }
    }
}

private const val MONTHLY_RETURN_RESET_CONFIRM_PHRASE = "রিসেট করুন"

@Composable
internal fun MonthlyReturnFullResetDialog(
    savedMonthCount: Int,
    onConfirmFullReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var step by remember { mutableIntStateOf(1) }
    var typedPhrase by remember { mutableStateOf("") }
    var authMsg by remember { mutableStateOf<String?>(null) }
    var authIsError by remember { mutableStateOf(false) }

    var biometricAvailability by remember {
        mutableStateOf(BiometricResetAuthenticator.checkFingerprintAvailability(ctx))
    }
    var hasDeviceLockFallback by remember {
        mutableStateOf(BiometricResetAuthenticator.canUseDeviceCredentialFallback(ctx))
    }

    DisposableEffect(lifecycleOwner, ctx) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                biometricAvailability = BiometricResetAuthenticator.checkFingerprintAvailability(ctx)
                hasDeviceLockFallback = BiometricResetAuthenticator.canUseDeviceCredentialFallback(ctx)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun launchFingerprintStep(
        titleBn: String,
        subtitleBn: String,
        warningBn: String,
        useCredentialFallback: Boolean,
        onVerified: () -> Unit
    ) {
        authMsg = null
        BiometricResetAuthenticator.authenticateWithFingerprint(
            context = ctx,
            titleBn = titleBn,
            subtitleBn = subtitleBn,
            warningDescriptionBn = warningBn,
            useDeviceCredentialFallback = useCredentialFallback
        ) { res ->
            when (res) {
                BiometricVerificationResult.Verified -> {
                    authMsg = null
                    authIsError = false
                    onVerified()
                }
                BiometricVerificationResult.Cancelled -> {
                    authIsError = false
                    authMsg = "যাচাই বাতিল করা হয়েছে। পরবর্তী ধাপে যেতে অনুগ্রহ করে যাচাই সম্পন্ন করুন।"
                }
                is BiometricVerificationResult.FailedAttempt -> {
                    authIsError = true
                    authMsg = res.messageBn
                }
                is BiometricVerificationResult.Error -> {
                    authIsError = true
                    authMsg = res.messageBn
                }
                is BiometricVerificationResult.Unavailable -> {
                    biometricAvailability = res.availability
                    authIsError = true
                    authMsg = res.messageBn
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 480.dp)
                .testTag("monthly_return_full_reset_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Surface(color = RoseBg, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = RoseDanger.copy(alpha = 0.14f),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.WarningAmber,
                                        contentDescription = "সতর্কতা",
                                        tint = RoseDanger,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "রিটার্ন সম্পূর্ণ রিসেট",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = SlateText
                                )
                                Text(
                                    text = "ধাপ ${bn(step.toString())}/৩ · দ্বি-স্তরীয় ফিঙ্গারপ্রিন্ট ও লিখিত যাচাই",
                                    fontSize = 11.sp,
                                    color = RoseDanger
                                )
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateMuted)
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ResetStepChip("১. ফিঙ্গারপ্রিন্ট", active = step == 1, done = step > 1, modifier = Modifier.weight(1f))
                            ResetStepChip("২. টাইপ করুন", active = step == 2, done = step > 2, modifier = Modifier.weight(1f))
                            ResetStepChip("৩. ২য় ফিঙ্গারপ্রিন্ট", active = step == 3, done = false, modifier = Modifier.weight(1.1f))
                        }
                    }
                }

                HorizontalDivider(color = SlateOutline)

                // Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = RoseBg.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "মাসিক রিটার্নের সংরক্ষিত মোট ${bn(savedMonthCount.toString())}টি মাস এবং বর্তমান মাসের সকল তথ্য (বিদ্যালয়, শিক্ষক, ছাত্র-ছাত্রী, জরিপ ও হাজিরা) স্থায়ীভাবে মুছে সম্পূর্ণ ফাঁকা হয়ে যাবে। মূল অ্যাপের শিক্ষার্থী ও ফলাফলের কোনো তথ্য বদলাবে না।",
                            fontSize = 11.5.sp,
                            color = SlateText,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    authMsg?.let { msg ->
                        Surface(
                            color = if (authIsError) RoseBg else AmberBg,
                            border = BorderStroke(1.dp, if (authIsError) RoseDanger.copy(alpha = 0.5f) else AmberBorder),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = msg,
                                fontSize = 11.5.sp,
                                color = if (authIsError) RoseDanger else AmberNotice,
                                modifier = Modifier.padding(9.dp)
                            )
                        }
                    }

                    when (step) {
                        1 -> {
                            Text(
                                text = "ধাপ ১: প্রথমে আপনার ফিঙ্গারপ্রিন্ট দিয়ে যাচাই শুরু করুন",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = SlateText
                            )
                            Text(
                                text = BiometricResetAuthenticator.availabilityHintBn(biometricAvailability),
                                fontSize = 11.5.sp,
                                color = if (biometricAvailability == BiometricAvailability.READY) TealDark else AmberNotice,
                                lineHeight = 16.sp
                            )
                            BiometricActionControls(
                                buttonLabel = "১ম ফিঙ্গারপ্রিন্ট দিন",
                                deviceLockLabel = "ডিভাইস লক দিয়ে ধাপ ১ সম্পন্ন করুন",
                                noLockFallbackLabel = "ডিভাইস লক নেই · ধাপ ২-এ যান",
                                testTag = "monthly_return_reset_fp1_btn",
                                biometricAvailability = biometricAvailability,
                                hasDeviceLockFallback = hasDeviceLockFallback,
                                onOpenBiometricSettings = { BiometricResetAuthenticator.openBiometricEnrollSettings(ctx) },
                                onClickFingerprint = {
                                    launchFingerprintStep(
                                        titleBn = "ধাপ ১/৩: প্রথম ফিঙ্গারপ্রিন্ট",
                                        subtitleBn = "মাসিক রিটার্ন সম্পূর্ণ রিসেট প্রক্রিয়া শুরু করুন",
                                        warningBn = "প্রথম ধাপ সফল হলে পরবর্তী ধাপে নিশ্চিতকরণ বাক্য লিখতে হবে।",
                                        useCredentialFallback = false,
                                        onVerified = { step = 2 }
                                    )
                                },
                                onClickDeviceLock = {
                                    launchFingerprintStep(
                                        titleBn = "ধাপ ১/৩: ডিভাইস নিরাপত্তা যাচাই",
                                        subtitleBn = "রিসেট প্রক্রিয়া শুরু করতে পিন/প্যাটার্ন দিন",
                                        warningBn = "প্রথম ধাপ সম্পন্ন করে পরবর্তী ধাপে যান।",
                                        useCredentialFallback = true,
                                        onVerified = { step = 2 }
                                    )
                                },
                                onClickNoLockFallback = {
                                    authMsg = null
                                    step = 2
                                }
                            )
                        }

                        2 -> {
                            Text(
                                text = "ধাপ ২: নিশ্চিতকরণ বাক্য টাইপ করুন",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = SlateText
                            )
                            Text(
                                text = "সব রিটার্ন তথ্য মুছে ফেলার সম্মতি দিতে নিচের ঘরে ঠিক \"$MONTHLY_RETURN_RESET_CONFIRM_PHRASE\" লিখুন:",
                                fontSize = 12.sp,
                                color = SlateMuted,
                                lineHeight = 17.sp
                            )
                            OutlinedTextField(
                                value = typedPhrase,
                                onValueChange = { typedPhrase = it },
                                label = { Text("লিখুন: $MONTHLY_RETURN_RESET_CONFIRM_PHRASE") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("monthly_return_reset_type_input")
                            )
                            val phraseMatched = typedPhrase.trim() == MONTHLY_RETURN_RESET_CONFIRM_PHRASE
                            Button(
                                onClick = {
                                    authMsg = null
                                    step = 3
                                },
                                enabled = phraseMatched,
                                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("monthly_return_reset_step2_next_btn")
                            ) {
                                Text(
                                    "পরবর্তী ধাপ (চূড়ান্ত ফিঙ্গারপ্রিন্ট)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        else -> {
                            Text(
                                text = "ধাপ ৩: পুনরায় ফিঙ্গারপ্রিন্ট দিয়ে রিসেট সম্পন্ন করুন",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = RoseDanger
                            )
                            Text(
                                text = "এটি শেষ ধাপ। দ্বিতীয়বার ফিঙ্গারপ্রিন্ট সফল হলেই রিটার্নের সমস্ত তথ্য সম্পূর্ণভাবে মুছে ফাঁকা হয়ে যাবে।",
                                fontSize = 11.5.sp,
                                color = SlateText,
                                lineHeight = 16.sp
                            )
                            BiometricActionControls(
                                buttonLabel = "২য় ফিঙ্গারপ্রিন্ট দিয়ে সম্পূর্ণ রিসেট করুন",
                                deviceLockLabel = "ডিভাইস লক দিয়ে সম্পূর্ণ রিসেট করুন",
                                noLockFallbackLabel = "চূড়ান্তভাবে সম্পূর্ণ রিসেট করুন",
                                testTag = "monthly_return_reset_fp2_btn",
                                biometricAvailability = biometricAvailability,
                                hasDeviceLockFallback = hasDeviceLockFallback,
                                onOpenBiometricSettings = { BiometricResetAuthenticator.openBiometricEnrollSettings(ctx) },
                                onClickFingerprint = {
                                    launchFingerprintStep(
                                        titleBn = "ধাপ ৩/৩: চূড়ান্ত ফিঙ্গারপ্রিন্ট",
                                        subtitleBn = "দ্বিতীয়বার ফিঙ্গারপ্রিন্ট দিয়ে সব রিটার্ন তথ্য মুছুন",
                                        warningBn = "সতর্কতা: এটি সম্পন্ন হলে মাসিক রিটার্নের সব মাস ও তথ্য স্থায়ীভাবে ফাঁকা হয়ে যাবে।",
                                        useCredentialFallback = false,
                                        onVerified = onConfirmFullReset
                                    )
                                },
                                onClickDeviceLock = {
                                    launchFingerprintStep(
                                        titleBn = "ধাপ ৩/৩: চূড়ান্ত নিরাপত্তা যাচাই",
                                        subtitleBn = "মাসিক রিটার্নের সব তথ্য রিসেট নিশ্চিত করুন",
                                        warningBn = "সতর্কতা: সংরক্ষিত সকল মাস ও তথ্য ফাঁকা হয়ে যাবে।",
                                        useCredentialFallback = true,
                                        onVerified = onConfirmFullReset
                                    )
                                },
                                onClickNoLockFallback = onConfirmFullReset
                            )
                        }
                    }
                }

                HorizontalDivider(color = SlateOutline)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step > 1) {
                        TextButton(onClick = { authMsg = null; step -= 1 }) {
                            Text("পূর্ববর্তী ধাপ", fontSize = 12.5.sp)
                        }
                    } else {
                        Spacer(Modifier.width(4.dp))
                    }
                    TextButton(onClick = onDismiss) {
                        Text("বাতিল", fontSize = 12.5.sp, color = SlateMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun ResetStepChip(
    label: String,
    active: Boolean,
    done: Boolean,
    modifier: Modifier = Modifier
) {
    val bg = when {
        active -> RoseDanger
        done -> TealContainer
        else -> Color.White
    }
    val fg = when {
        active -> Color.White
        done -> TealDark
        else -> SlateMuted
    }
    Surface(
        color = bg,
        border = BorderStroke(1.dp, if (active) RoseDanger else if (done) TealPrimary else SlateOutline),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (active || done) FontWeight.Bold else FontWeight.Medium,
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun BiometricActionControls(
    buttonLabel: String,
    deviceLockLabel: String,
    noLockFallbackLabel: String,
    testTag: String,
    biometricAvailability: BiometricAvailability,
    hasDeviceLockFallback: Boolean,
    onOpenBiometricSettings: () -> Unit,
    onClickFingerprint: () -> Unit,
    onClickDeviceLock: () -> Unit,
    onClickNoLockFallback: () -> Unit
) {
    if (biometricAvailability == BiometricAvailability.READY) {
        Button(
            onClick = onClickFingerprint,
            colors = ButtonDefaults.buttonColors(containerColor = RoseDanger),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag(testTag)
        ) {
            Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(buttonLabel, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (biometricAvailability == BiometricAvailability.NONE_ENROLLED) {
                OutlinedButton(
                    onClick = onOpenBiometricSettings,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("ডিভাইস সেটিংসে ফিঙ্গারপ্রিন্ট যোগ করুন", fontSize = 12.sp)
                }
            }
            if (hasDeviceLockFallback) {
                Button(
                    onClick = onClickDeviceLock,
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag(testTag)
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(deviceLockLabel, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                }
            } else {
                Button(
                    onClick = onClickNoLockFallback,
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag(testTag)
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(noLockFallbackLabel, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                }
            }
        }
    }
}
