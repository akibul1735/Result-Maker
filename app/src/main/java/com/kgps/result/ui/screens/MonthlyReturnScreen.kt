@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.kgps.result.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.AttendanceEngine
import com.kgps.result.AttendanceLocalStore
import com.kgps.result.MonthlyReturnLocalStore
import com.kgps.result.MonthlyReturnPlanner
import com.kgps.result.MonthlyReturnReport
import com.kgps.result.ResolvedMonthlyReturn
import com.kgps.result.ReturnPdfPartKind
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.bn
import com.kgps.result.fiscalYearLabelBn
import com.kgps.result.returnMonthNameBn
import com.kgps.result.returnPdfSubPartsFor
import com.kgps.result.ui.components.BiometricDeleteConfirmDialog
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

private data class ReturnBottomTabItem(
    val index: Int,
    val label: String,
    val panelTitle: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector
)

private val RETURN_BOTTOM_TABS = listOf(
    ReturnBottomTabItem(
        index = 0,
        label = "তথ্যাবলী",
        panelTitle = "রিটার্নের তথ্যাবলী",
        activeIcon = Icons.Rounded.EditNote,
        inactiveIcon = Icons.Outlined.EditNote
    ),
    ReturnBottomTabItem(
        index = 1,
        label = "সেটিংস ও ফন্ট",
        panelTitle = "সেটিংস, ফন্ট ও প্রত্যয়ন (লাইভ)",
        activeIcon = Icons.Rounded.Tune,
        inactiveIcon = Icons.Outlined.Tune
    )
)

private const val DEFAULT_RETURN_PREVIEW_ZOOM = 2f
private const val DEFAULT_INFO_PANEL_HEIGHT_FRACTION = 0.60f
private const val DEFAULT_GROUP_PANEL_HEIGHT_FRACTION = 0.66f
private const val DEFAULT_SETTINGS_PANEL_HEIGHT_FRACTION = 0.85f

@Composable
fun MonthlyReturnScreen(
    students: List<Student>,
    settings: Settings,
    onExportPdf: (resolved: ResolvedMonthlyReturn, fileName: String) -> Unit,
    onPrint: (resolved: ResolvedMonthlyReturn, jobName: String) -> Unit,
    onEmailPdf: (resolved: ResolvedMonthlyReturn, fileName: String) -> Unit = { _, _ -> },
    onShowMessage: (String) -> Unit = {},
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeYm by remember { mutableStateOf(MonthlyReturnLocalStore.loadActiveYearMonth(ctx)) }
    var fiscalStartMonth by remember { mutableIntStateOf(MonthlyReturnLocalStore.loadFiscalYearStartMonth(ctx)) }
    var report by remember {
        mutableStateOf(
            MonthlyReturnLocalStore.loadOrInitializeMonth(ctx, activeYm.first, activeYm.second, settings)
        )
    }
    var savedMonths by remember { mutableStateOf(MonthlyReturnLocalStore.listSavedMonths(ctx)) }
    var earlierMonths by remember {
        mutableStateOf(
            MonthlyReturnLocalStore.loadSameYearEarlierMonths(ctx, activeYm.first, activeYm.second, fiscalStartMonth)
        )
    }

    val resolved = remember(report, earlierMonths, fiscalStartMonth) {
        MonthlyReturnPlanner.resolve(report, earlierMonths, fiscalStartMonth)
    }

    // null = full preview only; 0 = তথ্যাবলী overlay; 1 = সেটিংস ও ফন্ট overlay
    var openTab by remember { mutableStateOf<Int?>(null) }
    var activeGroup by remember { mutableStateOf<MonthlyReturnGroupId?>(null) }
    var showAllGroupsExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var isEditMode by rememberSaveable { mutableStateOf(false) }
    var lastLockHintMs by remember { mutableLongStateOf(0L) }

    var showMonthManagerDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showFullscreenPreview by remember { mutableStateOf(false) }
    var showHiddenResetDialog by remember { mutableStateOf(false) }
    var pendingDeleteMonthYm by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var pendingVisibilityConfirmGroup by remember { mutableStateOf<MonthlyReturnGroupId?>(null) }
    var activeVisibilityDialogGroup by remember { mutableStateOf<MonthlyReturnGroupId?>(null) }

    // Preserve exact scroll offsets across তথ্যাবলী root, সেটিংস ও ফন্ট, and each opened menu
    val infoDirectoryScrollState = rememberScrollState()
    val settingsScrollState = rememberScrollState()
    val groupScrollStates = remember {
        MonthlyReturnGroupId.entries.associateWith { ScrollState(0) }
    }
    val activeBodyScrollState = when {
        openTab == 1 -> settingsScrollState
        openTab == 0 && activeGroup != null -> groupScrollStates[activeGroup] ?: infoDirectoryScrollState
        else -> infoDirectoryScrollState
    }
    var isEditFabVisible by remember { mutableStateOf(true) }
    LaunchedEffect(openTab, activeGroup, activeBodyScrollState) {
        isEditFabVisible = true
        var prevScroll = activeBodyScrollState.value
        snapshotFlow { activeBodyScrollState.value }
            .collect { currentScroll ->
                if (openTab == null || currentScroll <= 8) {
                    isEditFabVisible = true
                } else {
                    val delta = currentScroll - prevScroll
                    if (delta > 16) {
                        isEditFabVisible = false
                    } else if (delta < -10) {
                        isEditFabVisible = true
                    }
                }
                prevScroll = currentScroll
            }
    }

    var panelHeightFraction by remember { mutableFloatStateOf(DEFAULT_INFO_PANEL_HEIGHT_FRACTION) }
    var isCustomPanelHeight by remember { mutableStateOf(false) }
    var previewViewportHeightPx by remember { mutableIntStateOf(0) }
    var previewZoomScale by remember { mutableFloatStateOf(DEFAULT_RETURN_PREVIEW_ZOOM) }
    var previewPanOffset by remember { mutableStateOf(Offset.Zero) }
    var previewPageBoxSize by remember { mutableStateOf(IntSize.Zero) }

    val pagerState = rememberPagerState(pageCount = { 2 })
    LaunchedEffect(pagerState.currentPage) {
        previewZoomScale = DEFAULT_RETURN_PREVIEW_ZOOM
        previewPanOffset = Offset.Zero
    }

    val onLockedEditAttempt: () -> Unit = {
        val now = System.currentTimeMillis()
        if (now - lastLockHintMs > 1800L) {
            lastLockHintMs = now
            onShowMessage("সম্পাদনা করতে 'এডিট' বাটনে ট্যাপ করুন")
        }
    }

    fun updateReport(next: MonthlyReturnReport) {
        val prev = report
        val stamped = next.copy(updatedAtMs = System.currentTimeMillis())
        report = stamped
        MonthlyReturnLocalStore.saveMonth(ctx, stamped)
        MonthlyReturnLocalStore.syncCrossMonthPersonalLeaves(ctx, prev, stamped)
        savedMonths = MonthlyReturnLocalStore.listSavedMonths(ctx)
    }

    fun toggleEnglishScriptKey(key: String) {
        val currentlyEn = key in report.meta.englishDigitFieldIds
        updateReport(report.copy(meta = report.meta.withEnglishPreserved(key, !currentlyEn)))
    }

    fun updateFiscalStartMonth(startMonth: Int) {
        val valid = com.kgps.result.normalizeFiscalYearStartMonth(startMonth)
        MonthlyReturnLocalStore.saveFiscalYearStartMonth(ctx, valid)
        fiscalStartMonth = valid
        earlierMonths = MonthlyReturnLocalStore.loadSameYearEarlierMonths(ctx, report.year, report.month, valid)
    }

    fun switchMonth(targetYear: Int, targetMonth: Int, copyCurrentBaseline: Boolean = true) {
        MonthlyReturnLocalStore.saveActiveYearMonth(ctx, targetYear, targetMonth)
        activeYm = targetYear to targetMonth
        val loaded = MonthlyReturnLocalStore.loadOrNull(ctx, targetYear, targetMonth)
            ?: if (copyCurrentBaseline) {
                MonthlyReturnLocalStore.seedNewMonthWithSavedNeighbors(
                    ctx,
                    MonthlyReturnLocalStore.createMonthFromExisting(
                        targetYear = targetYear,
                        targetMonth = targetMonth,
                        source = report,
                        keepMonthlyCounts = true
                    )
                ).also { MonthlyReturnLocalStore.saveMonth(ctx, it) }
            } else {
                MonthlyReturnLocalStore.loadOrInitializeMonth(ctx, targetYear, targetMonth, settings)
            }
        report = loaded
        earlierMonths = MonthlyReturnLocalStore.loadSameYearEarlierMonths(ctx, targetYear, targetMonth, fiscalStartMonth)
        savedMonths = MonthlyReturnLocalStore.listSavedMonths(ctx)
    }

    val isCustomZoomOrPan = abs(previewZoomScale - DEFAULT_RETURN_PREVIEW_ZOOM) > 0.05f ||
        abs(previewPanOffset.x) > 4f ||
        abs(previewPanOffset.y) > 4f

    // Back priority: fullscreen -> activeGroup -> openTab -> custom zoom/pan -> onBack
    BackHandler(enabled = !showFullscreenPreview && openTab == 0 && activeGroup != null) {
        activeGroup = null
    }
    BackHandler(enabled = !showFullscreenPreview && openTab != null && !(openTab == 0 && activeGroup != null)) {
        openTab = null
    }
    BackHandler(enabled = !showFullscreenPreview && openTab == null && isCustomZoomOrPan) {
        previewZoomScale = DEFAULT_RETURN_PREVIEW_ZOOM
        previewPanOffset = Offset.Zero
    }
    BackHandler(enabled = !showFullscreenPreview && openTab == null && !isCustomZoomOrPan) {
        onBack()
    }

    val dataGroups = remember {
        MonthlyReturnGroupId.entries.filter { it != MonthlyReturnGroupId.MISC_SETTINGS }
    }

    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalReturnEditMode provides isEditMode,
        LocalOnLockedEditAttempt provides onLockedEditAttempt,
        LocalReturnEnglishIds provides report.meta.englishDigitFieldIds,
        LocalOnToggleReturnEnglishId provides ::toggleEnglishScriptKey
    ) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .background(SlateBg)
        ) {
            val maxPanelHeight = (maxHeight * 0.94f).coerceAtLeast(260.dp)
            val overlayTargetHeight = if (previewViewportHeightPx > 0) {
                with(density) { (previewViewportHeightPx * panelHeightFraction).toDp() }
                    .coerceIn(190.dp, maxPanelHeight)
            } else {
                (maxHeight * panelHeightFraction).coerceIn(190.dp, maxPanelHeight)
            }

            Column(modifier = Modifier.fillMaxSize()) {
                // 1. Top Bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, SlateOutline),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Surface(
                            onClick = { showMonthManagerDialog = true },
                            color = TealSoft,
                            border = BorderStroke(1.dp, TealContainer),
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 42.dp)
                                .testTag("monthly_return_month_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.CalendarMonth,
                                    contentDescription = "মাস পরিবর্তন",
                                    tint = TealPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = "${report.monthTitleBn} · ${fiscalYearLabelBn(report.year, report.month, fiscalStartMonth)}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = TealDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val pageLbl = if (pagerState.currentPage == 0) "মূল রিটার্ন" else "হাজিরা"
                                    Text(
                                        text = "পৃষ্ঠা ${bn((pagerState.currentPage + 1).toString())}/২ ($pageLbl) · ${bn(savedMonths.size.toString())} মাস",
                                        fontSize = 10.5.sp,
                                        color = SlateMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = { showImportDialog = true },
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("monthly_return_import_btn")
                        ) {
                            Icon(
                                Icons.Rounded.CloudDownload,
                                contentDescription = "অ্যাপ থেকে আনুন",
                                tint = TealPrimary,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        IconButton(
                            onClick = { onPrint(resolved, "Monthly_Return_${report.monthKey}") },
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("monthly_return_print_btn")
                        ) {
                            Icon(
                                Icons.Rounded.Print,
                                contentDescription = "প্রিন্ট করুন",
                                tint = TealPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = { onEmailPdf(resolved, "Monthly_Return_${report.monthKey}.pdf") },
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("monthly_return_email_btn")
                        ) {
                            Icon(
                                Icons.Rounded.Share,
                                contentDescription = "শেয়ার / ইমেইল করুন",
                                tint = TealPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Button(
                            onClick = { onExportPdf(resolved, "Monthly_Return_${report.monthKey}.pdf") },
                            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                            shape = RoundedCornerShape(9.dp),
                            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("monthly_return_export_pdf_btn")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("PDF", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                    }
                }

                // 2. Preview-First Viewport + Floating Resizable Overlay Panel + Universal Floating Edit FAB
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .onSizeChanged { previewViewportHeightPx = it.height }
                ) {
                    // Full-area 2-Page Live Preview
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 3.dp, bottom = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            userScrollEnabled = previewZoomScale <= 1.02f,
                            pageSpacing = 12.dp,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("monthly_return_preview_pager")
                        ) { pageIdx ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clipToBounds()
                                    .onSizeChanged { previewPageBoxSize = it }
                                    .padding(horizontal = 4.dp)
                                    .pointerInput(pageIdx) {
                                        val touchSlop = viewConfiguration.touchSlop
                                        awaitEachGesture {
                                            val firstDown = awaitFirstDown(requireUnconsumed = false)
                                            var wasMultiTouch = false
                                            var movedBeyondSlop = false
                                            var upTimeMillis = firstDown.uptimeMillis
                                            var lastPointerWasUp = false
                                            do {
                                                val event = awaitPointerEvent()
                                                val pointerCount = event.changes.count { it.pressed }
                                                if (pointerCount >= 2) wasMultiTouch = true
                                                event.changes.firstOrNull { it.id == firstDown.id }?.let { ch ->
                                                    if ((ch.position - firstDown.position).getDistance() > touchSlop) {
                                                        movedBeyondSlop = true
                                                    }
                                                    if (!ch.pressed) {
                                                        upTimeMillis = ch.uptimeMillis
                                                        lastPointerWasUp = true
                                                    }
                                                }
                                                val zoomChange = event.calculateZoom()
                                                val panChange = event.calculatePan()
                                                if (pointerCount >= 2 || previewZoomScale > 1.02f) {
                                                    val nextScale = (previewZoomScale * zoomChange).coerceIn(1f, 5.5f)
                                                    if (nextScale <= 1.02f) {
                                                        previewZoomScale = 1f
                                                        previewPanOffset = Offset.Zero
                                                    } else {
                                                        previewZoomScale = nextScale
                                                        val w = previewPageBoxSize.width.toFloat().coerceAtLeast(1f)
                                                        val h = previewPageBoxSize.height.toFloat().coerceAtLeast(1f)
                                                        val maxX = (w * (nextScale - 1f)) / 2f + w * 0.15f
                                                        val minY = -(h * (nextScale - 1f) + h * 0.48f)
                                                        val maxY = h * 0.18f
                                                        val nextOff = previewPanOffset + panChange
                                                        previewPanOffset = Offset(
                                                            x = nextOff.x.coerceIn(-maxX, maxX),
                                                            y = nextOff.y.coerceIn(minY, maxY)
                                                        )
                                                    }
                                                    if (pointerCount >= 2 || abs(zoomChange - 1f) > 0.01f || movedBeyondSlop) {
                                                        event.changes.forEach { it.consume() }
                                                    }
                                                }
                                            } while (event.changes.any { it.pressed })

                                            val tapDuration = upTimeMillis - firstDown.uptimeMillis
                                            if (!wasMultiTouch && !movedBeyondSlop && lastPointerWasUp && tapDuration < 450L) {
                                                showFullscreenPreview = true
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.TopCenter
                            ) {
                                MonthlyReturnRenderedPage(
                                    ctx = ctx,
                                    resolved = resolved,
                                    pageIndex = pageIdx,
                                    renderScale = 2.8f,
                                    pageAlignment = Alignment.TopCenter,
                                    zoomScale = previewZoomScale,
                                    panOffset = previewPanOffset,
                                    isActivePage = pagerState.currentPage == pageIdx
                                )

                                val atDefaultZoomAndPan = abs(previewZoomScale - DEFAULT_RETURN_PREVIEW_ZOOM) <= 0.05f &&
                                    abs(previewPanOffset.x) <= 4f &&
                                    abs(previewPanOffset.y) <= 4f
                                Surface(
                                    onClick = {
                                        if (atDefaultZoomAndPan) {
                                            previewZoomScale = 1f
                                            previewPanOffset = Offset.Zero
                                        } else {
                                            previewZoomScale = DEFAULT_RETURN_PREVIEW_ZOOM
                                            previewPanOffset = Offset.Zero
                                        }
                                    },
                                    color = Color(0xCC0F172A),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .testTag("monthly_return_zoom_reset_pill")
                                ) {
                                    Text(
                                        text = if (atDefaultZoomAndPan) {
                                            "${bn(String.format(Locale.US, "%.1f", previewZoomScale))}× · ১×"
                                        } else {
                                            "${bn(String.format(Locale.US, "%.1f", previewZoomScale))}× · ২×"
                                        },
                                        color = Color.White,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        // Compact Page Switch & Gesture Hint Strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                                    }
                                },
                                enabled = pagerState.currentPage > 0,
                                modifier = Modifier.size(38.dp).testTag("monthly_return_prev_page_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "আগের পৃষ্ঠা", modifier = Modifier.size(20.dp))
                            }
                            listOf(0 to "পৃ. ১", 1 to "পৃ. ২").forEach { (idx, lbl) ->
                                val sel = pagerState.currentPage == idx
                                Surface(
                                    onClick = { scope.launch { pagerState.animateScrollToPage(idx) } },
                                    color = if (sel) TealContainer else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, if (sel) TealPrimary else SlateOutline),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.padding(horizontal = 3.dp)
                                ) {
                                    Text(
                                        text = lbl,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (sel) TealDark else SlateMuted,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Text(
                                text = "· ট্যাপে ফুল স্ক্রিন · ২ আঙুলে জুম",
                                fontSize = 10.5.sp,
                                color = SlateMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 5.dp)
                            )
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(1))
                                    }
                                },
                                enabled = pagerState.currentPage < 1,
                                modifier = Modifier.size(38.dp).testTag("monthly_return_next_page_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "পরের পৃষ্ঠা", modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = { showFullscreenPreview = true },
                                modifier = Modifier.size(38.dp).testTag("monthly_return_fullscreen_btn")
                            ) {
                                Icon(Icons.Rounded.Fullscreen, contentDescription = "পূর্ণ স্ক্রিন প্রিভিউ", tint = TealPrimary, modifier = Modifier.size(20.dp))
                            }
                        }
                    }

                    // 3. Resizable Slide-Up Overlay Panel
                    androidx.compose.animation.AnimatedVisibility(
                        visible = openTab != null,
                        enter = slideInVertically(tween(220)) { it } + fadeIn(tween(180)),
                        exit = slideOutVertically(tween(180)) { it } + fadeOut(tween(140)),
                        modifier = Modifier.align(Alignment.BottomCenter)
                    ) {
                        val selectedTabIdx = openTab ?: 0
                        val tabMeta = RETURN_BOTTOM_TABS[selectedTabIdx]
                        val currentGroup = if (selectedTabIdx == 0) activeGroup else null

                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.99f),
                            border = BorderStroke(1.dp, SlateOutline),
                            tonalElevation = 4.dp,
                            shadowElevation = 14.dp,
                            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .let { baseMod ->
                                    if (isCustomPanelHeight || previewZoomScale > 1.02f) {
                                        baseMod.height(overlayTargetHeight)
                                    } else {
                                        baseMod.heightIn(min = overlayTargetHeight, max = overlayTargetHeight)
                                    }
                                }
                                .testTag("monthly_return_slide_panel")
                        ) {
                            Column(Modifier.fillMaxWidth()) {
                                // Draggable Handle + Title + Edit Status Pill + Quick Resize + Close
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (selectedTabIdx == 1) TealSoft.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface)
                                        .pointerInput(previewViewportHeightPx, selectedTabIdx) {
                                            detectVerticalDragGestures(
                                                onDragStart = { isCustomPanelHeight = true },
                                                onVerticalDrag = { change, dragAmount ->
                                                    change.consume()
                                                    val denom = if (previewViewportHeightPx > 0) {
                                                        previewViewportHeightPx.toFloat()
                                                    } else {
                                                        540f
                                                    }
                                                    panelHeightFraction = (panelHeightFraction - dragAmount / denom)
                                                        .coerceIn(0.18f, 0.94f)
                                                },
                                                onDragEnd = {
                                                    if (panelHeightFraction < 0.24f) {
                                                        openTab = null
                                                        panelHeightFraction = if (selectedTabIdx == 1) {
                                                            DEFAULT_SETTINGS_PANEL_HEIGHT_FRACTION
                                                        } else {
                                                            DEFAULT_INFO_PANEL_HEIGHT_FRACTION
                                                        }
                                                        isCustomPanelHeight = false
                                                    }
                                                },
                                                onDragCancel = {
                                                    if (panelHeightFraction < 0.24f) {
                                                        openTab = null
                                                        panelHeightFraction = if (selectedTabIdx == 1) {
                                                            DEFAULT_SETTINGS_PANEL_HEIGHT_FRACTION
                                                        } else {
                                                            DEFAULT_INFO_PANEL_HEIGHT_FRACTION
                                                        }
                                                        isCustomPanelHeight = false
                                                    }
                                                }
                                            )
                                        }
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(42.dp)
                                                .height(4.dp)
                                                .background(SlateOutline, RoundedCornerShape(999.dp))
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 10.dp, end = 6.dp, bottom = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (currentGroup != null) {
                                            IconButton(
                                                onClick = { activeGroup = null },
                                                modifier = Modifier.size(38.dp)
                                            ) {
                                                Icon(
                                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                                    contentDescription = "সব গ্রুপ",
                                                    tint = TealDark,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        Column(Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Text(
                                                    text = currentGroup?.titleBn ?: tabMeta.panelTitle,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.5.sp,
                                                    color = TealDark,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (currentGroup != null) {
                                                    val grpHidden = report.meta.isPdfGroupHidden(currentGroup.name)
                                                    val grpSubCount = report.meta.hiddenSubCountForGroup(currentGroup.name)
                                                    val grpPartial = !grpHidden && grpSubCount > 0
                                                    Surface(
                                                        onClick = { pendingVisibilityConfirmGroup = currentGroup },
                                                        color = when {
                                                            grpHidden -> RoseDanger.copy(alpha = 0.12f)
                                                            grpPartial -> AmberNotice.copy(alpha = 0.14f)
                                                            else -> SlateBg
                                                        },
                                                        border = BorderStroke(
                                                            1.dp,
                                                            when {
                                                                grpHidden -> RoseDanger.copy(alpha = 0.45f)
                                                                grpPartial -> AmberNotice.copy(alpha = 0.45f)
                                                                else -> SlateOutline
                                                            }
                                                        ),
                                                        shape = RoundedCornerShape(8.dp),
                                                        modifier = Modifier
                                                            .size(28.dp)
                                                            .testTag("monthly_return_active_group_visibility_btn")
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Settings,
                                                                contentDescription = "${currentGroup.titleBn} হাইড/শো সেটিংস",
                                                                tint = when {
                                                                    grpHidden -> RoseDanger
                                                                    grpPartial -> AmberNotice
                                                                    else -> SlateMuted
                                                                },
                                                                modifier = Modifier.size(15.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Surface(
                                                    onClick = {
                                                        isEditMode = !isEditMode
                                                        onShowMessage(
                                                            if (isEditMode) "এডিট মোড চালু হয়েছে — এডিট শেষে আবার ট্যাপ করুন"
                                                            else "এডিট মোড বন্ধ করা হয়েছে"
                                                        )
                                                    },
                                                    color = if (isEditMode) EmeraldGrade.copy(alpha = 0.14f) else SlateBg,
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (isEditMode) EmeraldGrade.copy(alpha = 0.5f) else SlateOutline
                                                    ),
                                                    shape = RoundedCornerShape(999.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = if (isEditMode) Icons.Rounded.Edit else Icons.Rounded.Lock,
                                                            contentDescription = null,
                                                            tint = if (isEditMode) EmeraldGrade else SlateMuted,
                                                            modifier = Modifier.size(11.dp)
                                                        )
                                                        Text(
                                                            text = if (isEditMode) "এডিট চালু" else "লক",
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isEditMode) EmeraldGrade else SlateMuted
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = currentGroup?.subtitleHint ?: "উপরে টেনে বড় করুন · নিচে নামিয়ে ছোট করুন",
                                                fontSize = 11.sp,
                                                color = SlateMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        // Quick Prev/Next group when editing a group inside Tab 0
                                        if (currentGroup != null) {
                                            val idx = dataGroups.indexOf(currentGroup)
                                            if (idx > 0) {
                                                TextButton(
                                                    onClick = { activeGroup = dataGroups[idx - 1] },
                                                    contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp),
                                                    modifier = Modifier.height(34.dp)
                                                ) { Text("আগের", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                                            }
                                            if (idx in 0 until dataGroups.lastIndex) {
                                                TextButton(
                                                    onClick = { activeGroup = dataGroups[idx + 1] },
                                                    contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp),
                                                    modifier = Modifier.height(34.dp)
                                                ) { Text("পরের", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                                            }
                                        }

                                        // Quick Resize Preset (compact <-> expanded)
                                        val isLargePanel = panelHeightFraction >= 0.78f
                                        IconButton(
                                            onClick = {
                                                isCustomPanelHeight = true
                                                panelHeightFraction = if (isLargePanel) 0.54f else 0.90f
                                            },
                                            modifier = Modifier.size(36.dp).testTag("monthly_return_panel_resize_btn")
                                        ) {
                                            Icon(
                                                imageVector = if (isLargePanel) Icons.Rounded.UnfoldLess else Icons.Rounded.UnfoldMore,
                                                contentDescription = if (isLargePanel) "প্যানেল ছোট করুন" else "প্যানেল বড় করুন",
                                                tint = TealPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = { openTab = null },
                                            modifier = Modifier.size(36.dp).testTag("monthly_return_panel_close_btn")
                                        ) {
                                            Icon(
                                                Icons.Rounded.KeyboardArrowDown,
                                                contentDescription = "প্যানেল বন্ধ করুন",
                                                tint = SlateMuted,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(color = SlateOutline.copy(alpha = 0.65f))

                                // Panel Scrollable Body (preserves scroll positions cleanly)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(activeBodyScrollState)
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (selectedTabIdx == 0) {
                                        if (currentGroup != null) {
                                            RenderReturnGroupEditor(
                                                group = currentGroup,
                                                resolved = resolved,
                                                onUpdateReport = ::updateReport
                                            )
                                        } else {
                                            ReturnDataGroupDirectoryBody(
                                                groups = dataGroups,
                                                resolved = resolved,
                                                searchQuery = searchQuery,
                                                onSearchChange = { searchQuery = it },
                                                showAllExpanded = showAllGroupsExpanded,
                                                onToggleAllExpanded = { showAllGroupsExpanded = !showAllGroupsExpanded },
                                                onSelectGroup = {
                                                    activeGroup = it
                                                    if (panelHeightFraction < DEFAULT_GROUP_PANEL_HEIGHT_FRACTION) {
                                                        isCustomPanelHeight = true
                                                        panelHeightFraction = DEFAULT_GROUP_PANEL_HEIGHT_FRACTION
                                                    }
                                                },
                                                onRequestVisibilitySettings = { pendingVisibilityConfirmGroup = it },
                                                onUpdateReport = ::updateReport
                                            )
                                        }
                                    } else {
                                        MiscAndPdfSettingsGroupEditor(
                                            resolved = resolved,
                                            fiscalStartMonth = fiscalStartMonth,
                                            onUpdateFiscalStartMonth = ::updateFiscalStartMonth,
                                            onUpdateReport = ::updateReport,
                                            onOpenVisibilitySettings = { pendingVisibilityConfirmGroup = it },
                                            onRequestFullReset = { showHiddenResetDialog = true }
                                        )
                                    }
                                    // Leave comfortable room above compact Floating Edit pill
                                    Spacer(Modifier.height(52.dp))
                                }
                            }
                        }
                    }

                    // 3B. Compact Auto-Hiding Universal Floating Edit Toggle Pill
                    androidx.compose.animation.AnimatedVisibility(
                        visible = openTab == null || isEditFabVisible,
                        enter = fadeIn(tween(160)) + scaleIn(tween(160), initialScale = 0.85f),
                        exit = fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.85f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 10.dp, bottom = 10.dp)
                    ) {
                        Surface(
                            onClick = {
                                if (isEditMode) {
                                    isEditMode = false
                                    onShowMessage("এডিট মোড বন্ধ করা হয়েছে")
                                } else {
                                    isEditMode = true
                                    if (openTab == null) {
                                        openTab = 0
                                        isCustomPanelHeight = previewZoomScale > 1.02f
                                        panelHeightFraction = if (activeGroup != null) {
                                            DEFAULT_GROUP_PANEL_HEIGHT_FRACTION
                                        } else {
                                            DEFAULT_INFO_PANEL_HEIGHT_FRACTION
                                        }
                                    }
                                    onShowMessage("এডিট মোড চালু হয়েছে — এডিট শেষে আবার ট্যাপ করুন")
                                }
                            },
                            color = if (isEditMode) EmeraldGrade else TealPrimary,
                            contentColor = Color.White,
                            shadowElevation = 5.dp,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .testTag("monthly_return_universal_edit_fab")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (isEditMode) Icons.Rounded.Check else Icons.Rounded.Edit,
                                    contentDescription = if (isEditMode) "এডিট বন্ধ করুন" else "এডিট চালু করুন",
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (isEditMode) "এডিট বন্ধ" else "এডিট",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                // 4. Compact Fixed Bottom 2-Tab Dock Bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, SlateOutline),
                    shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RETURN_BOTTOM_TABS.forEach { tab ->
                            val isSelected = openTab == tab.index
                            Surface(
                                onClick = {
                                    if (isSelected) {
                                        openTab = null
                                    } else {
                                        openTab = tab.index
                                        isCustomPanelHeight = true
                                        panelHeightFraction = if (tab.index == 1) {
                                            DEFAULT_SETTINGS_PANEL_HEIGHT_FRACTION
                                        } else if (activeGroup != null) {
                                            DEFAULT_GROUP_PANEL_HEIGHT_FRACTION
                                        } else {
                                            DEFAULT_INFO_PANEL_HEIGHT_FRACTION
                                        }
                                    }
                                },
                                color = if (isSelected) TealSoft else Color.Transparent,
                                border = if (isSelected) BorderStroke(1.dp, TealPrimary.copy(alpha = 0.5f)) else null,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("monthly_return_bottom_tab_${tab.index}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isSelected) tab.activeIcon else tab.inactiveIcon,
                                        contentDescription = tab.label,
                                        tint = if (isSelected) TealDark else SlateMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = tab.label,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) TealDark else SlateMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMonthManagerDialog) {
        MonthlyReturnMonthManagerDialog(
            currentYear = report.year,
            currentMonth = report.month,
            fiscalStartMonth = fiscalStartMonth,
            savedMonths = savedMonths,
            onUpdateFiscalStartMonth = { m ->
                updateFiscalStartMonth(m)
            },
            onSwitchMonth = { y, m, copyCurrent ->
                switchMonth(y, m, copyCurrent)
                showMonthManagerDialog = false
                onShowMessage("${returnMonthNameBn(m)}/ ${bn(y.toString())} খোলা হয়েছে")
            },
            onDeleteMonth = { y, m ->
                pendingDeleteMonthYm = y to m
            },
            onDismiss = { showMonthManagerDialog = false }
        )
    }

    pendingDeleteMonthYm?.let { (delY, delM) ->
        BiometricDeleteConfirmDialog(
            title = "সংরক্ষিত মাস মুছবেন?",
            description = "${returnMonthNameBn(delM)}/${bn(delY.toString())} মাসের সংরক্ষিত রিটার্ন ডাটা স্থায়ীভাবে মুছে ফেলা হবে।",
            warningDescription = "${returnMonthNameBn(delM)}/${bn(delY.toString())} মাসের মাসিক রিটার্ন মুছে ফেলতে ডাবল ফিঙ্গারপ্রিন্ট যাচাই সম্পন্ন করুন।",
            confirmButtonTestTag = "monthly_return_confirm_delete_month_btn",
            onDismiss = { pendingDeleteMonthYm = null },
            onConfirmedDelete = {
                MonthlyReturnLocalStore.deleteMonth(ctx, delY, delM)
                savedMonths = MonthlyReturnLocalStore.listSavedMonths(ctx)
                if (delY == report.year && delM == report.month) {
                    val fresh = MonthlyReturnLocalStore.loadOrInitializeMonth(ctx, delY, delM, settings)
                    report = fresh
                    savedMonths = MonthlyReturnLocalStore.listSavedMonths(ctx)
                }
                earlierMonths = MonthlyReturnLocalStore.loadSameYearEarlierMonths(ctx, report.year, report.month, fiscalStartMonth)
                onShowMessage("সংরক্ষিত মাস মুছে ফেলা হয়েছে")
            }
        )
    }

    if (showImportDialog) {
        val attendanceSummaryForMonth = remember(report.year, report.month, students, settings) {
            val mf = AttendanceLocalStore.loadMonth(ctx, report.year, report.month)
            AttendanceEngine.resolveMonthlySummary(report.year, report.month, mf, students, settings)
        }
        MonthlyReturnAppImportDialog(
            studentCount = students.size,
            teacherCount = settings.teachers.count { it.value.isNotBlank() },
            schoolName = settings.school,
            attendanceWorkingDays = attendanceSummaryForMonth.workingDays,
            attendanceAvgPctLabel = AttendanceEngine.formatPercentBn(attendanceSummaryForMonth.avgRatePct.totalPct),
            onConfirmImport = { opts ->
                val updated = MonthlyReturnPlanner.importFromAppReadOnly(
                    current = report,
                    settings = settings,
                    students = students,
                    options = opts,
                    attendanceSummary = attendanceSummaryForMonth
                )
                updateReport(updated)
                showImportDialog = false
                onShowMessage("অ্যাপ ও হাজিরা থেকে নির্বাচিত তথ্য রিটার্নে আনা হয়েছে (মূল ডেটা অপরিবর্তিত)")
            },
            onDismiss = { showImportDialog = false }
        )
    }

    if (showFullscreenPreview) {
        MonthlyReturnFullscreenPreviewDialog(
            ctx = ctx,
            resolved = resolved,
            initialPageIndex = pagerState.currentPage,
            onPageChanged = { newPage ->
                scope.launch {
                    if (newPage in 0..1 && pagerState.currentPage != newPage) {
                        pagerState.scrollToPage(newPage)
                    }
                }
            },
            onDismiss = { showFullscreenPreview = false }
        )
    }

    if (showHiddenResetDialog) {
        MonthlyReturnFullResetDialog(
            savedMonthCount = savedMonths.size,
            onConfirmFullReset = {
                val blank = MonthlyReturnLocalStore.resetAllReturnData(ctx, report.year, report.month)
                report = blank
                earlierMonths = emptyList()
                savedMonths = MonthlyReturnLocalStore.listSavedMonths(ctx)
                activeGroup = null
                openTab = null
                showHiddenResetDialog = false
                onShowMessage("মাসিক রিটার্নের সম্পূর্ণ তথ্য রিসেট করা হয়েছে")
            },
            onDismiss = { showHiddenResetDialog = false }
        )
    }

    pendingVisibilityConfirmGroup?.let { grp ->
        AlertDialog(
            onDismissRequest = { pendingVisibilityConfirmGroup = null },
            title = {
                Text(
                    "হাইড/শো সেটিংসে প্রবেশ করবেন?",
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    "“${grp.titleBn}” অংশের তথ্য সংরক্ষিত রেখে প্রিভিউ ও PDF-এ শুধু ছক দেখাতে বা তথ্য হাইড করতে এই সেটিংস খুলবেন?",
                    fontSize = 13.5.sp,
                    color = SlateText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        activeVisibilityDialogGroup = grp
                        pendingVisibilityConfirmGroup = null
                    },
                    modifier = Modifier.testTag("monthly_return_confirm_open_visibility_btn")
                ) { Text("হ্যাঁ, প্রবেশ করুন", fontSize = 13.5.sp) }
            },
            dismissButton = {
                TextButton(onClick = { pendingVisibilityConfirmGroup = null }) {
                    Text("বাতিল", fontSize = 13.5.sp)
                }
            }
        )
    }

    activeVisibilityDialogGroup?.let { focusGroup ->
        val m = report.meta
        val isFocusHidden = m.isPdfGroupHidden(focusGroup.name)
        val isFocusEn = m.isEnglishPreserved(focusGroup.name)
        val subParts = remember(
            focusGroup.name,
            report.teachers,
            report.meta.minTeacherSlots,
            report.meta.trimEmptyTeacherSlots,
            report.meta.schoolInfoItems
        ) {
            returnPdfSubPartsFor(focusGroup.name, report)
        }
        val focusHiddenSubCount = m.hiddenSubCountForGroup(focusGroup.name)
        var showOtherSections by remember(focusGroup.name) { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { activeVisibilityDialogGroup = null },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "প্রিভিউ ও PDF: ${focusGroup.titleBn}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TealDark
                    )
                    Text(
                        "তথ্য সেভ থাকবে · সম্পূর্ণ বা নির্দিষ্ট কলাম/রো হাইড এবং ইংরেজি (EN) নিয়ন্ত্রণ",
                        fontSize = 11.5.sp,
                        color = SlateMuted
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 430.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. Whole-section Hide/Show On-Off Switch
                    Surface(
                        color = if (isFocusHidden) RoseDanger.copy(alpha = 0.08f) else TealSoft.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, if (isFocusHidden) RoseDanger.copy(alpha = 0.5f) else TealContainer),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isFocusHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = null,
                                        tint = if (isFocusHidden) RoseDanger else TealPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = if (isFocusHidden) "সম্পূর্ণ অংশ হাইড (শুধু ছক)" else "সম্পূর্ণ অংশ প্রদর্শিত (শো)",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isFocusHidden) RoseDanger else TealDark
                                        )
                                        Text(
                                            text = focusGroup.pdfMaskShortLabelBn(),
                                            fontSize = 11.sp,
                                            color = SlateMuted
                                        )
                                    }
                                }
                                Switch(
                                    checked = isFocusHidden,
                                    onCheckedChange = { checked ->
                                        updateReport(report.copy(meta = m.withPdfGroupHidden(focusGroup.name, checked)))
                                    },
                                    modifier = Modifier.testTag("visibility_dialog_focus_switch")
                                )
                            }
                            Text(
                                text = focusGroup.pdfMaskDescriptionBn(),
                                fontSize = 11.sp,
                                lineHeight = 15.5.sp,
                                color = SlateText
                            )
                        }
                    }

                    // 2. Keep Values in English / Digits Switch for This Section
                    Surface(
                        color = if (isFocusEn) TealSoft else SlateBg,
                        border = BorderStroke(1.dp, if (isFocusEn) TealPrimary else SlateOutline),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "মান ইংরেজিতে রাখুন (EN)",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isFocusEn) TealDark else SlateText
                                )
                                Text(
                                    text = "চালু করলে এই অংশের সংখ্যা বাংলা হবে না; আলাদা ঘরের জন্য ফিল্ডের 'বাং / EN' চাপুন।",
                                    fontSize = 10.5.sp,
                                    lineHeight = 14.sp,
                                    color = SlateMuted
                                )
                            }
                            Switch(
                                checked = isFocusEn,
                                onCheckedChange = { checked ->
                                    updateReport(report.copy(meta = m.withEnglishPreserved(focusGroup.name, checked)))
                                },
                                modifier = Modifier.testTag("visibility_dialog_en_switch")
                            )
                        }
                    }

                    // 3. Granular Columns / Rows / Tables Hide/Show
                    if (subParts.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (focusHiddenSubCount > 0) {
                                        "কলাম, রো ও অংশ (${bn(focusHiddenSubCount.toString())}টি হাইড)"
                                    } else {
                                        "নির্দিষ্ট কলাম, রো বা অংশ হাইড করুন"
                                    },
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TealDark
                                )
                                if (focusHiddenSubCount > 0) {
                                    TextButton(
                                        onClick = {
                                            updateReport(report.copy(meta = m.clearPdfSubHiddenForGroup(focusGroup.name)))
                                        },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                        modifier = Modifier.height(30.dp).testTag("visibility_dialog_reset_parts_btn")
                                    ) {
                                        Text("সব অংশ শো", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                            if (isFocusHidden) {
                                Text(
                                    text = "পুরো অংশ হাইড চালু আছে; নিচের অংশভিত্তিক নির্বাচন প্রযোজ্য করতে উপরের মূল সুইচটি বন্ধ করুন।",
                                    fontSize = 10.5.sp,
                                    color = RoseDanger
                                )
                            }

                            val kindOrder = listOf(
                                ReturnPdfPartKind.COLUMN to "কলামসমূহ",
                                ReturnPdfPartKind.ROW to "রো / সারিসমূহ",
                                ReturnPdfPartKind.TABLE to "টেবিলসমূহ",
                                ReturnPdfPartKind.SECTION to "অংশসমূহ"
                            )
                            kindOrder.forEach { (kind, kindHeading) ->
                                val partsForKind = subParts.filter { it.kind == kind }
                                if (partsForKind.isNotEmpty()) {
                                    Text(
                                        text = kindHeading,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SlateMuted,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                    partsForKind.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            pair.forEach { part ->
                                                val subHidden = m.isPdfSubHidden(part.id)
                                                Surface(
                                                    onClick = {
                                                        updateReport(report.copy(meta = m.withPdfSubHidden(part.id, !subHidden)))
                                                    },
                                                    color = when {
                                                        subHidden -> RoseDanger.copy(alpha = 0.09f)
                                                        isFocusHidden -> SlateBg.copy(alpha = 0.6f)
                                                        else -> MaterialTheme.colorScheme.surface
                                                    },
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (subHidden) RoseDanger.copy(alpha = 0.55f) else SlateOutline
                                                    ),
                                                    shape = RoundedCornerShape(9.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .defaultMinSize(minHeight = 42.dp)
                                                        .testTag("visibility_part_toggle_${part.id.lowercase()}")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = if (subHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                            contentDescription = null,
                                                            tint = if (subHidden) RoseDanger else TealPrimary,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Text(
                                                            text = part.labelBn,
                                                            fontSize = 11.sp,
                                                            fontWeight = if (subHidden) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (subHidden) RoseDanger else SlateText,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                    }
                                                }
                                            }
                                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. Other Sections Quick Toggle Summary
                    Surface(
                        onClick = { showOtherSections = !showOtherSections },
                        color = SlateBg,
                        border = BorderStroke(1.dp, SlateOutline),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "অন্যান্য অংশ সংক্ষেপে (${bn(m.hiddenPdfGroupIds.size.toString())} সম্পূর্ণ · ${bn(m.hiddenPdfSubIds.size.toString())} অংশ)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SlateText
                            )
                            Icon(
                                imageVector = if (showOtherSections) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = SlateMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (showOtherSections) {
                        MonthlyReturnGroupId.entries.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                pair.forEach { g ->
                                    val hidden = m.isPdfGroupHidden(g.name)
                                    val gSubCnt = m.hiddenSubCountForGroup(g.name)
                                    val gPartial = !hidden && gSubCnt > 0
                                    Surface(
                                        onClick = {
                                            updateReport(report.copy(meta = m.withPdfGroupHidden(g.name, !hidden)))
                                        },
                                        color = when {
                                            hidden -> RoseDanger.copy(alpha = 0.09f)
                                            gPartial -> AmberNotice.copy(alpha = 0.09f)
                                            else -> MaterialTheme.colorScheme.surface
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            when {
                                                hidden -> RoseDanger.copy(alpha = 0.5f)
                                                gPartial -> AmberNotice.copy(alpha = 0.5f)
                                                else -> SlateOutline
                                            }
                                        ),
                                        shape = RoundedCornerShape(9.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (hidden || gPartial) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = null,
                                                tint = when {
                                                    hidden -> RoseDanger
                                                    gPartial -> AmberNotice
                                                    else -> TealPrimary
                                                },
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    text = g.titleBn,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = when {
                                                        hidden -> RoseDanger
                                                        gPartial -> AmberNotice
                                                        else -> SlateText
                                                    },
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = when {
                                                        hidden -> "হাইড"
                                                        gPartial -> "${bn(gSubCnt.toString())} অংশ"
                                                        else -> "শো"
                                                    },
                                                    fontSize = 9.5.sp,
                                                    color = when {
                                                        hidden -> RoseDanger
                                                        gPartial -> AmberNotice
                                                        else -> SlateMuted
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { activeVisibilityDialogGroup = null }) {
                    Text("সম্পন্ন", fontSize = 13.5.sp)
                }
            }
        )
    }
}

@Composable
private fun ReturnDataGroupDirectoryBody(
    groups: List<MonthlyReturnGroupId>,
    resolved: ResolvedMonthlyReturn,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    showAllExpanded: Boolean,
    onToggleAllExpanded: () -> Unit,
    onSelectGroup: (MonthlyReturnGroupId) -> Unit,
    onRequestVisibilitySettings: (MonthlyReturnGroupId) -> Unit,
    onUpdateReport: (MonthlyReturnReport) -> Unit
) {
    val filteredGroups = remember(groups, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) groups
        else groups.filter {
            it.titleBn.lowercase().contains(q) ||
                it.subtitleHint.lowercase().contains(q) ||
                it.keywords.lowercase().contains(q)
        }
    }

    // Search + All View Toggle Row
    var searchFocused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            color = if (searchFocused) MaterialTheme.colorScheme.surface else SlateBg.copy(alpha = 0.78f),
            border = BorderStroke(if (searchFocused) 1.5.dp else 1.dp, if (searchFocused) TealPrimary else SlateOutline),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 44.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = SlateMuted, modifier = Modifier.size(19.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text("গ্রুপ খুঁজুন...", fontSize = 13.sp, color = SlateMuted.copy(alpha = 0.75f))
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 13.5.sp, color = SlateText),
                        cursorBrush = SolidColor(TealPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { searchFocused = it.isFocused }
                    )
                }
            }
        }
        FilterChip(
            selected = showAllExpanded,
            onClick = onToggleAllExpanded,
            leadingIcon = {
                Icon(
                    if (showAllExpanded) Icons.Rounded.ViewList else Icons.Rounded.ViewAgenda,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            label = { Text("সব", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold) },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = TealContainer,
                selectedLabelColor = TealDark
            ),
            modifier = Modifier.defaultMinSize(minHeight = 44.dp)
        )
    }

    Text(
        text = "এখানের তথ্য রিটার্নে আলাদাভাবে সংরক্ষিত; মূল অ্যাপের তথ্য বদলাবে না।",
        fontSize = 11.5.sp,
        color = TealDark,
        modifier = Modifier.padding(horizontal = 2.dp)
    )

    if (!showAllExpanded) {
        // 2-Column Compact Grid
        filteredGroups.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { group ->
                    val meta = resolved.report.meta
                    ReturnGroupCompactGridTile(
                        group = group,
                        resolved = resolved,
                        onClick = { onSelectGroup(group) },
                        isPdfHidden = meta.isPdfGroupHidden(group.name),
                        hiddenSubCount = meta.hiddenSubCountForGroup(group.name),
                        isEnglishEnabled = meta.isEnglishPreserved(group.name),
                        onOpenVisibilitySettings = { onRequestVisibilitySettings(group) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    } else {
        // Collapsible Accordion List — Every group collapsed by default
        filteredGroups.forEach { group ->
            var groupExpanded by remember(group.name) { mutableStateOf(false) }
            val meta = resolved.report.meta
            val isHiddenInPdf = meta.isPdfGroupHidden(group.name)
            val hiddenSubCnt = meta.hiddenSubCountForGroup(group.name)
            val isPartialMask = !isHiddenInPdf && hiddenSubCnt > 0
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    width = 1.dp,
                    color = when {
                        isHiddenInPdf -> RoseDanger.copy(alpha = 0.5f)
                        isPartialMask -> AmberNotice.copy(alpha = 0.5f)
                        groupExpanded -> group.tint.copy(alpha = 0.45f)
                        else -> SlateOutline
                    }
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .clickable { groupExpanded = !groupExpanded }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = group.tint.copy(alpha = 0.13f),
                            shape = RoundedCornerShape(9.dp)
                        ) {
                            Icon(
                                imageVector = group.icon,
                                contentDescription = null,
                                tint = group.tint,
                                modifier = Modifier.padding(6.dp).size(19.dp)
                            )
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = group.titleBn,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (groupExpanded) group.tint else SlateText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Surface(
                                    onClick = { onRequestVisibilitySettings(group) },
                                    color = when {
                                        isHiddenInPdf -> RoseDanger.copy(alpha = 0.12f)
                                        isPartialMask -> AmberNotice.copy(alpha = 0.14f)
                                        else -> SlateBg
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            isHiddenInPdf -> RoseDanger.copy(alpha = 0.45f)
                                            isPartialMask -> AmberNotice.copy(alpha = 0.45f)
                                            else -> SlateOutline
                                        }
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .size(28.dp)
                                        .testTag("monthly_return_accordion_visibility_btn_${group.name.lowercase()}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Settings,
                                            contentDescription = "${group.titleBn} হাইড/শো সেটিংস",
                                            tint = when {
                                                isHiddenInPdf -> RoseDanger
                                                isPartialMask -> AmberNotice
                                                else -> SlateMuted
                                            },
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = when {
                                    isHiddenInPdf -> "প্রিভিউ ও PDF-এ হাইড (শুধু ছক) · ${group.liveSummaryBn(resolved)}"
                                    isPartialMask -> "${bn(hiddenSubCnt.toString())} অংশ হাইড · ${group.liveSummaryBn(resolved)}"
                                    else -> group.liveSummaryBn(resolved)
                                },
                                fontSize = 11.5.sp,
                                color = when {
                                    isHiddenInPdf -> RoseDanger
                                    isPartialMask -> AmberNotice
                                    else -> SlateMuted
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = if (groupExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (groupExpanded) "সংকুচিত করুন" else "বিস্তারিত",
                            tint = if (groupExpanded) group.tint else SlateMuted,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    AnimatedVisibility(
                        visible = groupExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RenderReturnGroupEditor(
                                group = group,
                                resolved = resolved,
                                onUpdateReport = onUpdateReport
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RenderReturnGroupEditor(
    group: MonthlyReturnGroupId,
    resolved: ResolvedMonthlyReturn,
    onUpdateReport: (MonthlyReturnReport) -> Unit
) {
    when (group) {
        MonthlyReturnGroupId.THIS_MONTH -> ThisMonthGroupEditor(resolved, onUpdateReport)
        MonthlyReturnGroupId.HOLIDAY_LEAVE -> HolidayLeaveGroupEditor(resolved, onUpdateReport)
        MonthlyReturnGroupId.TEACHER_ATTENDANCE_11_10 -> TeacherAttendance11To10GroupEditor(resolved, onUpdateReport)
        MonthlyReturnGroupId.TEACHERS_INFO -> TeachersInfoGroupEditor(resolved, onUpdateReport)
        MonthlyReturnGroupId.STUDENTS_COUNT -> StudentsCountGroupEditor(resolved, onUpdateReport)
        MonthlyReturnGroupId.STUDENTS_ATTENDANCE -> StudentsAttendanceGroupEditor(resolved, onUpdateReport)
        MonthlyReturnGroupId.SCHOOL_PROFILE -> SchoolProfileGroupEditor(resolved, onUpdateReport)
        MonthlyReturnGroupId.OFFICERS_INSPECTION -> OfficersInspectionGroupEditor(resolved, onUpdateReport)
        MonthlyReturnGroupId.SCHOOL_FACILITIES -> SchoolFacilitiesGroupEditor(resolved, onUpdateReport)
        MonthlyReturnGroupId.LAND_TREE_TUBEWELL -> LandTreeTubewellGroupEditor(resolved, onUpdateReport)
        MonthlyReturnGroupId.SURVEY_INFO -> SurveyInfoGroupEditor(resolved, onUpdateReport)
        MonthlyReturnGroupId.DROPOUT_INFO -> DropoutInfoGroupEditor(resolved, onUpdateReport)
        MonthlyReturnGroupId.READING_FLUENCY -> ReadingFluencyGroupEditor(resolved, onUpdateReport)
        MonthlyReturnGroupId.LAST_FINAL_EXAM -> LastFinalExamGroupEditor(resolved, onUpdateReport)
        MonthlyReturnGroupId.BASELINE_SURVEY -> BaselineSurveyGroupEditor(resolved, onUpdateReport)
        MonthlyReturnGroupId.MISC_SETTINGS -> MiscAndPdfSettingsGroupEditor(
            resolved = resolved,
            onUpdateReport = onUpdateReport
        )
    }
}
