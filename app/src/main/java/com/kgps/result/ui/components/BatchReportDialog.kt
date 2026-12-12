package com.kgps.result.ui.components

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.abs
import com.kgps.result.ReportCardDesign
import com.kgps.result.ReportSummaryColumn
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.bn
import com.kgps.result.fromBn
import com.kgps.result.sortClassIds
import com.kgps.result.termNameBn
import com.kgps.result.ui.theme.HeroTealGradientColors
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

enum class BatchReportScope(
    val labelBn: String,
    val icon: ImageVector
) {
    STEPS("ধাপ ও ক্রম", Icons.Rounded.FormatListNumbered),
    CLASS("এক শ্রেণি", Icons.Rounded.School),
    CUSTOM("রোল বাছাই", Icons.Rounded.Tune),
    ALL("সব শ্রেণি", Icons.Rounded.Groups)
}

@Composable
fun BatchReportDialog(
    sortedStudents: List<Student>,
    initialClass: Int,
    settings: Settings = Settings(),
    reportDesign: ReportCardDesign = ReportCardDesign.BOOKLET_4PAGE,
    onChangeReportDesign: (ReportCardDesign) -> Unit = {},
    singleTerm: Int = 1,
    onChangeSingleTerm: (Int) -> Unit = {},
    includeClassHighest: Boolean = false,
    onToggleClassHighest: (Boolean) -> Unit = {},
    includeSummaryTable: Boolean = false,
    summaryColumns: List<ReportSummaryColumn> = ReportSummaryColumn.DEFAULT_SELECTED,
    onToggleSummaryTable: (Boolean) -> Unit = {},
    onUpdateSummaryColumns: (List<ReportSummaryColumn>) -> Unit = {},
    onPrintBatch: (students: List<Student>, jobName: String) -> Unit,
    onExportBatchPdf: (students: List<Student>, fileName: String) -> Unit,
    statusMessage: String? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val availableClasses = remember(sortedStudents) {
        sortClassIds(sortedStudents.map { it.cls })
    }
    val classCounts = remember(sortedStudents) {
        sortedStudents.groupingBy { it.cls }.eachCount()
    }

    var scope by rememberSaveable { mutableStateOf(BatchReportScope.STEPS) }
    var selectedClass by rememberSaveable(initialClass, availableClasses) {
        mutableStateOf(
            if (initialClass in availableClasses) initialClass
            else availableClasses.firstOrNull() ?: 1
        )
    }

    // Step-based print configuration + saved custom arrangements
    val initialStepState = remember { BatchPrintConfigStore.load(context) }
    var savedArrangements by remember {
        mutableStateOf(BatchPrintConfigStore.loadArrangements(context))
    }
    var pendingDeleteCustomStepId by remember { mutableStateOf<String?>(null) }
    var pendingDeleteArrangementId by remember { mutableStateOf<String?>(null) }
    var stepTargetClass by rememberSaveable(initialClass, availableClasses) {
        mutableStateOf<Int?>(
            if (initialClass in availableClasses) initialClass
            else availableClasses.firstOrNull()
        )
    }
    var activePreset by remember { mutableStateOf(initialStepState.preset) }
    var activeSavedArrangementId by remember { mutableStateOf(initialStepState.activeSavedArrangementId) }
    var steps by remember { mutableStateOf(initialStepState.steps) }
    var withinStepSort by remember { mutableStateOf(initialStepState.withinStepSort) }
    var multiClassGrouping by remember { mutableStateOf(initialStepState.multiClassGrouping) }

    LaunchedEffect(activePreset, activeSavedArrangementId, steps, withinStepSort, multiClassGrouping) {
        BatchPrintConfigStore.save(
            context,
            SavedBatchPrintState(
                preset = activePreset,
                activeSavedArrangementId = activeSavedArrangementId,
                steps = steps,
                withinStepSort = withinStepSort,
                multiClassGrouping = multiClassGrouping
            )
        )
    }
    LaunchedEffect(savedArrangements) {
        BatchPrintConfigStore.saveArrangements(context, savedArrangements)
    }

    var colorPickTarget by remember { mutableStateOf<BatchPrintStep?>(null) }
    var showCustomStepDialog by remember { mutableStateOf(false) }
    var editingCustomStep by remember { mutableStateOf<BatchPrintStep?>(null) }
    var showOrderPreviewDialog by remember { mutableStateOf(false) }
    var showSaveArrangementDialog by remember { mutableStateOf(false) }
    var bookletOptionsExpanded by remember { mutableStateOf(false) }
    var sortMenuOpen by remember { mutableStateOf(false) }

    // Custom manual selection state
    var customFilterCls by rememberSaveable(selectedClass) { mutableStateOf<Int?>(selectedClass) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var rollFromText by rememberSaveable { mutableStateOf("") }
    var rollToText by rememberSaveable { mutableStateOf("") }
    val selectedIdsSaver = remember {
        listSaver<Set<String>, String>(
            save = { it.toList() },
            restore = { it.toSet() }
        )
    }
    var selectedIds by rememberSaveable(sortedStudents, selectedClass, stateSaver = selectedIdsSaver) {
        mutableStateOf(sortedStudents.filter { it.cls == selectedClass }.map { it.id }.toSet())
    }

    val filteredCustomStudents = remember(sortedStudents, customFilterCls, searchQuery) {
        val q = searchQuery.trim()
        val qDigits = fromBn(q)
        sortedStudents.filter { s ->
            val clsOk = customFilterCls == null || s.cls == customFilterCls
            if (!clsOk) return@filter false
            if (q.isEmpty()) return@filter true
            val rStr = s.roll.toString()
            s.name.contains(q, ignoreCase = true) ||
                rStr == qDigits ||
                rStr.contains(qDigits) ||
                bn(rStr).contains(q)
        }
    }

    val stepPoolStudents = remember(sortedStudents, stepTargetClass) {
        if (stepTargetClass == null) sortedStudents
        else sortedStudents.filter { it.cls == stepTargetClass }
    }

    val stepPlan = remember(
        stepPoolStudents,
        sortedStudents,
        settings,
        steps,
        withinStepSort,
        multiClassGrouping,
        reportDesign,
        singleTerm
    ) {
        BatchReportPlanner.buildPlan(
            pool = stepPoolStudents,
            allSchoolStudents = sortedStudents,
            settings = settings,
            steps = steps,
            withinStepSort = withinStepSort,
            multiClassGrouping = multiClassGrouping,
            reportDesign = reportDesign,
            singleTerm = singleTerm
        )
    }

    val targetStudents = remember(scope, sortedStudents, selectedClass, selectedIds, stepPlan) {
        when (scope) {
            BatchReportScope.STEPS -> stepPlan.orderedStudents.map { it.student }
            BatchReportScope.CLASS -> sortedStudents.filter { it.cls == selectedClass }
            BatchReportScope.CUSTOM -> sortedStudents.filter { it.id in selectedIds }
            BatchReportScope.ALL -> sortedStudents
        }
    }

    val pagesPerStudent = if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) 1 else 2

    val pdfFileName = remember(scope, selectedClass, stepTargetClass, targetStudents.size, reportDesign, singleTerm) {
        val termTag = if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) "-${termNameBn(singleTerm)}" else ""
        when (scope) {
            BatchReportScope.STEPS -> {
                val clsTag = stepTargetClass?.let { "শ্রেণি-$it" } ?: "সব-শ্রেণি"
                "ধাপ-$clsTag$termTag-${targetStudents.size}জন.pdf"
            }
            BatchReportScope.CLASS -> "শ্রেণি-$selectedClass$termTag-প্রতিবেদন.pdf"
            BatchReportScope.CUSTOM -> "ব্যাচ-${targetStudents.size}জন$termTag-প্রতিবেদন.pdf"
            BatchReportScope.ALL -> "সব-শ্রেণির$termTag-প্রতিবেদন.pdf"
        }
    }

    val printJobName = remember(scope, selectedClass, stepTargetClass, targetStudents.size, reportDesign, singleTerm) {
        val termTag = if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) "_${termNameBn(singleTerm)}" else ""
        when (scope) {
            BatchReportScope.STEPS -> {
                val clsTag = stepTargetClass?.let { "শ্রেণি_$it" } ?: "সব_শ্রেণি"
                "ধাপ_${clsTag}${termTag}_${targetStudents.size}জন"
            }
            BatchReportScope.CLASS -> "শ্রেণি_${selectedClass}${termTag}_প্রতিবেদন_${targetStudents.size}জন"
            BatchReportScope.CUSTOM -> "ব্যাচ${termTag}_প্রতিবেদন_${targetStudents.size}জন"
            BatchReportScope.ALL -> "সব_শ্রেণির${termTag}_প্রতিবেদন_${targetStudents.size}জন"
        }
    }

    // Scroll states + non-bouncing overlay auto-hide controller
    val density = LocalDensity.current
    val stepListState = rememberLazyListState()
    val customListState = rememberLazyListState()
    val summaryScrollState = rememberScrollState()
    var barsVisible by remember { mutableStateOf(true) }
    var lastToggleMs by remember { mutableLongStateOf(0L) }
    var wasDeepScrolled by remember { mutableStateOf(false) }
    var topOverlayHeightPx by remember { mutableIntStateOf(0) }
    var bottomOverlayHeightPx by remember { mutableIntStateOf(0) }
    val lockBarsVisible = sortMenuOpen || bookletOptionsExpanded

    fun isDeepScrolledNow(): Boolean = when (scope) {
        BatchReportScope.STEPS -> stepListState.firstVisibleItemIndex > 0 || stepListState.firstVisibleItemScrollOffset > 180
        BatchReportScope.CUSTOM -> customListState.firstVisibleItemIndex > 0 || customListState.firstVisibleItemScrollOffset > 180
        BatchReportScope.CLASS, BatchReportScope.ALL -> summaryScrollState.value > 180
    }

    fun isAtVeryTopNow(): Boolean = when (scope) {
        BatchReportScope.STEPS -> stepListState.firstVisibleItemIndex == 0 && stepListState.firstVisibleItemScrollOffset == 0
        BatchReportScope.CUSTOM -> customListState.firstVisibleItemIndex == 0 && customListState.firstVisibleItemScrollOffset == 0
        BatchReportScope.CLASS, BatchReportScope.ALL -> summaryScrollState.value == 0
    }

    fun setBars(visible: Boolean) {
        if (barsVisible != visible) {
            barsVisible = visible
            lastToggleMs = SystemClock.uptimeMillis()
            if (visible) wasDeepScrolled = false
        }
    }

    LaunchedEffect(scope, stepTargetClass, activePreset, activeSavedArrangementId, customFilterCls, selectedClass) {
        topOverlayHeightPx = 0
        bottomOverlayHeightPx = 0
        setBars(true)
    }
    LaunchedEffect(lockBarsVisible) {
        if (lockBarsVisible) setBars(true)
    }
    LaunchedEffect(scope, stepListState, customListState, summaryScrollState) {
        snapshotFlow { Triple(barsVisible, isDeepScrolledNow(), isAtVeryTopNow()) }
            .collect { (visible, deep, atTop) ->
                if (visible) {
                    wasDeepScrolled = false
                } else {
                    val elapsed = SystemClock.uptimeMillis() - lastToggleMs
                    if (deep && elapsed > 450L) {
                        wasDeepScrolled = true
                    }
                    if (atTop && wasDeepScrolled && elapsed > 450L) {
                        setBars(true)
                    }
                }
            }
    }

    val defaultTopPadDp = when (scope) {
        BatchReportScope.STEPS -> 132.dp
        BatchReportScope.CUSTOM -> 182.dp
        BatchReportScope.CLASS, BatchReportScope.ALL -> 54.dp
    }
    val defaultBottomPadDp = if (scope == BatchReportScope.STEPS) 176.dp else 136.dp
    val measuredTopDp = if (topOverlayHeightPx > 0) with(density) { topOverlayHeightPx.toDp() } else defaultTopPadDp
    val measuredBottomDp = if (bottomOverlayHeightPx > 0) with(density) { bottomOverlayHeightPx.toDp() } else defaultBottomPadDp
    val animatedTopPad by animateDpAsState(
        targetValue = if (barsVisible) measuredTopDp + 8.dp else 10.dp,
        label = "batchContentTopPad"
    )
    val animatedBottomPad by animateDpAsState(
        targetValue = if (barsVisible) measuredBottomDp + 10.dp else 62.dp,
        label = "batchContentBottomPad"
    )
    val workspacePadding = PaddingValues(
        start = 12.dp,
        end = 12.dp,
        top = animatedTopPad,
        bottom = animatedBottomPad
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            color = SlateBg,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Always-pinned Compact Gradient Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(HeroTealGradientColors))
                        .statusBarsPadding()
                        .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 920.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.LibraryBooks, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "ব্যাচ রিপোর্ট কার্ড হাব",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "ধাপ, কাস্টম রঙ ও পেজ সাজানো — প্রিন্ট ও PDF",
                                fontSize = 10.sp,
                                color = Color.White.copy(alpha = 0.86f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            color = Color.White.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${bn(targetStudents.size.toString())} জন",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        IconButton(
                            onClick = { setBars(!barsVisible) },
                            modifier = Modifier.size(48.dp).testTag("batch_toggle_bars_btn")
                        ) {
                            Icon(
                                imageVector = if (barsVisible) Icons.Rounded.UnfoldLess else Icons.Rounded.UnfoldMore,
                                contentDescription = if (barsVisible) "টুলবার লুকান" else "টুলবার দেখান",
                                tint = Color.White
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(48.dp).testTag("batch_report_close_btn")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = Color.White)
                        }
                    }
                }

                // Overlay Workspace: Full-height scrollable list underneath auto-hiding top & bottom bars
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    // Bottom layer: Scrollable content (never resizes when bars hide/show)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(lockBarsVisible) {
                                awaitPointerEventScope {
                                    var accDx = 0f
                                    var accDy = 0f
                                    var wasPressed = false
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val change = event.changes.firstOrNull() ?: continue
                                        if (!change.pressed) {
                                            wasPressed = false
                                            accDx = 0f
                                            accDy = 0f
                                            continue
                                        }
                                        if (!wasPressed) {
                                            wasPressed = true
                                            accDx = 0f
                                            accDy = 0f
                                            continue
                                        }
                                        if (lockBarsVisible) {
                                            accDx = 0f
                                            accDy = 0f
                                            continue
                                        }
                                        val dx = change.position.x - change.previousPosition.x
                                        val dy = change.position.y - change.previousPosition.y
                                        if (abs(dy) < 0.5f && abs(dx) < 0.5f) continue
                                        if ((dy < 0f && accDy > 0f) || (dy > 0f && accDy < 0f)) {
                                            accDy = 0f
                                        }
                                        accDx += dx
                                        accDy += dy
                                        val nowMs = SystemClock.uptimeMillis()
                                        if (nowMs - lastToggleMs < 380L) {
                                            accDy = 0f
                                            continue
                                        }
                                        val isVerticalGesture = abs(accDy) > abs(accDx) * 1.25f
                                        if (isVerticalGesture) {
                                            if (barsVisible && accDy < -56f) {
                                                setBars(false)
                                                accDy = 0f
                                                accDx = 0f
                                            } else if (!barsVisible && accDy > 96f) {
                                                setBars(true)
                                                accDy = 0f
                                                accDx = 0f
                                            }
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 920.dp)
                                .fillMaxSize()
                        ) {
                            when (scope) {
                                BatchReportScope.STEPS -> {
                                    BatchStepListArea(
                                        listState = stepListState,
                                        plan = stepPlan,
                                        onToggleStepEnabled = { id, checked ->
                                            steps = steps.map { if (it.id == id) it.copy(enabled = checked) else it }
                                            activeSavedArrangementId = null
                                        },
                                        onMoveStep = { from, to ->
                                            if (from in steps.indices && to in steps.indices && from != to) {
                                                val mutable = steps.toMutableList()
                                                val moved = mutable.removeAt(from)
                                                mutable.add(to, moved)
                                                steps = mutable
                                                activeSavedArrangementId = null
                                            }
                                        },
                                        onRequestColorPick = { colorPickTarget = it },
                                        onRequestEditCustomStep = { step ->
                                            editingCustomStep = step
                                            showCustomStepDialog = true
                                        },
                                        onDeleteCustomStep = { id ->
                                            pendingDeleteCustomStepId = id
                                        },
                                        onPrintSingleStep = { group ->
                                            val list = group.students.map { it.student }
                                            if (list.isNotEmpty()) {
                                                onPrintBatch(list, "ধাপ_${group.step.titleBn}_${list.size}জন")
                                            }
                                        },
                                        onExportSingleStepPdf = { group ->
                                            val list = group.students.map { it.student }
                                            if (list.isNotEmpty()) {
                                                val cleanTitle = group.step.titleBn.replace(" ", "-")
                                                onExportBatchPdf(list, "$cleanTitle-${list.size}জন.pdf")
                                            }
                                        },
                                        contentPadding = workspacePadding
                                    )
                                }

                                BatchReportScope.CLASS -> {
                                    BatchClassScopePanel(
                                        availableClasses = availableClasses,
                                        classCounts = classCounts,
                                        selectedClass = selectedClass,
                                        onSelectClass = { selectedClass = it },
                                        reportDesign = reportDesign,
                                        singleTerm = singleTerm,
                                        pagesPerStudent = pagesPerStudent,
                                        onOpenStepsForClass = {
                                            stepTargetClass = selectedClass
                                            scope = BatchReportScope.STEPS
                                        },
                                        onOpenCustomRollForClass = {
                                            customFilterCls = selectedClass
                                            selectedIds = sortedStudents.filter { it.cls == selectedClass }.map { it.id }.toSet()
                                            scope = BatchReportScope.CUSTOM
                                        },
                                        scrollState = summaryScrollState,
                                        contentPadding = workspacePadding
                                    )
                                }

                                BatchReportScope.CUSTOM -> {
                                    BatchCustomStudentListArea(
                                        listState = customListState,
                                        filteredStudents = filteredCustomStudents,
                                        selectedIds = selectedIds,
                                        onToggleStudent = { id, checked ->
                                            selectedIds = if (checked) selectedIds + id else selectedIds - id
                                        },
                                        contentPadding = workspacePadding
                                    )
                                }

                                BatchReportScope.ALL -> {
                                    BatchAllScopePanel(
                                        availableClasses = availableClasses,
                                        classCounts = classCounts,
                                        totalStudentsCount = sortedStudents.size,
                                        pagesPerStudent = pagesPerStudent,
                                        onOpenStepsForAll = {
                                            stepTargetClass = null
                                            scope = BatchReportScope.STEPS
                                        },
                                        scrollState = summaryScrollState,
                                        contentPadding = workspacePadding
                                    )
                                }
                            }
                        }
                    }

                    // Top Overlay: Mode Switcher + Class/Preset/Search Filters
                    androidx.compose.animation.AnimatedVisibility(
                        visible = barsVisible,
                        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
                            shadowElevation = 4.dp,
                            border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onSizeChanged { if (it.height > 0) topOverlayHeightPx = it.height }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {}
                                )
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    modifier = Modifier
                                        .widthIn(max = 920.dp)
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    // 4 Mode Segmented Switcher
                                    Surface(
                                        color = SlateSurfaceVariant,
                                        border = BorderStroke(1.dp, SlateOutline),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(3.dp),
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            BatchReportScope.entries.forEach { mode ->
                                                val isSel = scope == mode
                                                Surface(
                                                    color = if (isSel) TealPrimary else Color.Transparent,
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clickable { scope = mode }
                                                        .testTag("batch_scope_${mode.name.lowercase()}")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 7.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = mode.icon,
                                                            contentDescription = null,
                                                            tint = if (isSel) Color.White else SlateMuted,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                        Spacer(Modifier.width(3.dp))
                                                        Text(
                                                            text = mode.labelBn,
                                                            fontSize = 10.5.sp,
                                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (isSel) Color.White else SlateText,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    when (scope) {
                                        BatchReportScope.STEPS -> {
                                            BatchStepTopControls(
                                                availableClasses = availableClasses,
                                                classCounts = classCounts,
                                                stepTargetClass = stepTargetClass,
                                                onSelectTargetClass = { stepTargetClass = it },
                                                activePreset = activePreset,
                                                activeSavedArrangementId = activeSavedArrangementId,
                                                savedArrangements = savedArrangements,
                                                onSelectPreset = { preset ->
                                                    activePreset = preset
                                                    activeSavedArrangementId = null
                                                    val existingCustom = steps.filter { it.isCustom }
                                                    steps = BatchReportPlanner.defaultStepsFor(preset) + existingCustom
                                                },
                                                onSelectSavedArrangement = { arr ->
                                                    activeSavedArrangementId = arr.id
                                                    steps = arr.steps
                                                    withinStepSort = arr.withinStepSort
                                                    multiClassGrouping = arr.multiClassGrouping
                                                },
                                                onDeleteSavedArrangement = { arrId ->
                                                    pendingDeleteArrangementId = arrId
                                                }
                                            )
                                        }

                                        BatchReportScope.CUSTOM -> {
                                            BatchCustomTopControls(
                                                availableClasses = availableClasses,
                                                classCounts = classCounts,
                                                customFilterCls = customFilterCls,
                                                onSelectFilterCls = { customFilterCls = it },
                                                searchQuery = searchQuery,
                                                onSearchQueryChange = { searchQuery = it },
                                                rollFromText = rollFromText,
                                                onRollFromChange = { rollFromText = it },
                                                rollToText = rollToText,
                                                onRollToChange = { rollToText = it },
                                                filteredStudents = filteredCustomStudents,
                                                selectedIds = selectedIds,
                                                onUpdateSelectedIds = { selectedIds = it }
                                            )
                                        }

                                        else -> Unit
                                    }
                                }
                            }
                        }
                    }

                    // Restore Floating Pill when bars are hidden
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !barsVisible,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                    ) {
                        Surface(
                            onClick = { setBars(true) },
                            color = TealPrimary,
                            shape = RoundedCornerShape(22.dp),
                            shadowElevation = 5.dp,
                            modifier = Modifier.testTag("batch_restore_bars_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "টুলস ও প্রিন্ট দেখান",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Bottom Overlay Dock: Step Tools + Format/Term + Booklet Options + Print/PDF
                    androidx.compose.animation.AnimatedVisibility(
                        visible = barsVisible,
                        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
                            shadowElevation = 8.dp,
                            border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onSizeChanged { if (it.height > 0) bottomOverlayHeightPx = it.height }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {}
                                )
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    modifier = Modifier
                                        .widthIn(max = 920.dp)
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    if (scope == BatchReportScope.STEPS) {
                                        BatchStepBottomToolbar(
                                            availableClasses = availableClasses,
                                            stepTargetClass = stepTargetClass,
                                            withinStepSort = withinStepSort,
                                            onSelectWithinStepSort = {
                                                withinStepSort = it
                                                activeSavedArrangementId = null
                                            },
                                            multiClassGrouping = multiClassGrouping,
                                            onToggleMultiClassGrouping = {
                                                multiClassGrouping = if (multiClassGrouping == BatchMultiClassGrouping.STEP_FIRST) {
                                                    BatchMultiClassGrouping.CLASS_FIRST
                                                } else {
                                                    BatchMultiClassGrouping.STEP_FIRST
                                                }
                                                activeSavedArrangementId = null
                                            },
                                            onRequestAddCustomStep = {
                                                editingCustomStep = null
                                                showCustomStepDialog = true
                                            },
                                            onRequestSaveArrangement = { showSaveArrangementDialog = true },
                                            onOpenOrderPreview = { showOrderPreviewDialog = true },
                                            onResetPreset = {
                                                activeSavedArrangementId = null
                                                steps = BatchReportPlanner.defaultStepsFor(activePreset)
                                            },
                                            onSortMenuOpenChanged = { sortMenuOpen = it }
                                        )
                                    }

                                    // Expandable Booklet Page 3 Options
                                    if (reportDesign == ReportCardDesign.BOOKLET_4PAGE) {
                                        AnimatedVisibility(visible = bookletOptionsExpanded) {
                                            Surface(
                                                color = SlateBg,
                                                border = BorderStroke(1.dp, SlateOutline),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(max = 170.dp)
                                                        .verticalScroll(rememberScrollState())
                                                        .padding(8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Surface(
                                                        color = if (includeClassHighest) TealSoft else MaterialTheme.colorScheme.surface,
                                                        border = BorderStroke(1.dp, if (includeClassHighest) TealPrimary.copy(alpha = 0.45f) else SlateOutline),
                                                        shape = RoundedCornerShape(9.dp),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clickable { onToggleClassHighest(!includeClassHighest) }
                                                            .testTag("batch_class_highest_row")
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Checkbox(
                                                                checked = includeClassHighest,
                                                                onCheckedChange = onToggleClassHighest,
                                                                modifier = Modifier.testTag("batch_class_highest_checkbox")
                                                            )
                                                            Column(Modifier.weight(1f).padding(end = 6.dp)) {
                                                                Text(
                                                                    "৩য় পৃষ্ঠায় 'সর্বোচ্চ গড় নম্বর' কলাম যোগ করুন",
                                                                    fontSize = 11.5.sp,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    color = SlateText
                                                                )
                                                                Text(
                                                                    "চূড়ান্ত ফলাফলের অধীনে বিষয়ভিত্তিক সর্বোচ্চ গড় নম্বর দেখাবে",
                                                                    fontSize = 10.sp,
                                                                    color = SlateMuted,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                        }
                                                    }

                                                    SummaryTableConfigCard(
                                                        includeSummaryTable = includeSummaryTable,
                                                        selectedColumns = summaryColumns,
                                                        onToggleInclude = onToggleSummaryTable,
                                                        onUpdateColumns = onUpdateSummaryColumns,
                                                        initiallyExpanded = false,
                                                        collapsibleWhenEnabled = true,
                                                        testTagPrefix = "batch_summary"
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Format & Term Bar
                                    Surface(
                                        color = SlateBg,
                                        border = BorderStroke(1.dp, SlateOutline),
                                        shape = RoundedCornerShape(9.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(4.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                ReportCardDesign.entries.forEach { design ->
                                                    val isSel = reportDesign == design
                                                    Surface(
                                                        color = if (isSel) TealPrimary else MaterialTheme.colorScheme.surface,
                                                        border = BorderStroke(1.dp, if (isSel) TealPrimary else SlateOutline),
                                                        shape = RoundedCornerShape(7.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clickable { onChangeReportDesign(design) }
                                                            .testTag("batch_design_${design.id}")
                                                    ) {
                                                        Text(
                                                            text = design.shortBn,
                                                            fontSize = 10.5.sp,
                                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (isSel) Color.White else SlateText,
                                                            textAlign = TextAlign.Center,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp)
                                                        )
                                                    }
                                                }

                                                if (reportDesign == ReportCardDesign.BOOKLET_4PAGE) {
                                                    val activeOpt = includeClassHighest || includeSummaryTable
                                                    Surface(
                                                        onClick = { bookletOptionsExpanded = !bookletOptionsExpanded },
                                                        color = if (activeOpt) TealSoft else MaterialTheme.colorScheme.surface,
                                                        border = BorderStroke(1.dp, if (activeOpt) TealPrimary else SlateOutline),
                                                        shape = RoundedCornerShape(7.dp),
                                                        modifier = Modifier.testTag("batch_booklet_options_toggle")
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                        ) {
                                                            Text(
                                                                "৩য় পাতা",
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = if (activeOpt) TealDark else SlateText
                                                            )
                                                            Icon(
                                                                imageVector = if (bookletOptionsExpanded) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                                                                contentDescription = "৩য় পাতার অপশন",
                                                                tint = if (activeOpt) TealDark else SlateMuted,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    (1..3).forEach { termNum ->
                                                        val isSel = singleTerm == termNum
                                                        Surface(
                                                            color = if (isSel) TealSoft else MaterialTheme.colorScheme.surface,
                                                            border = BorderStroke(1.dp, if (isSel) TealPrimary else SlateOutline),
                                                            shape = RoundedCornerShape(7.dp),
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .clickable { onChangeSingleTerm(termNum) }
                                                                .testTag("batch_single_term_$termNum")
                                                        ) {
                                                            Text(
                                                                text = termNameBn(termNum),
                                                                fontSize = 10.sp,
                                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                                color = if (isSel) TealDark else SlateText,
                                                                textAlign = TextAlign.Center,
                                                                maxLines = 1,
                                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.6f))

                                    // Summary + Primary Print / PDF Buttons
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = if (targetStudents.isNotEmpty()) TealPrimary else SlateMuted,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = if (targetStudents.isEmpty()) "কোনো শিক্ষার্থী নির্বাচিত নেই"
                                                else "নির্বাচিত: ${bn(targetStudents.size.toString())} জন (${bn((targetStudents.size * pagesPerStudent).toString())} পৃষ্ঠা)",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (targetStudents.isNotEmpty()) TealDark else SlateMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (scope == BatchReportScope.STEPS) {
                                            val activeStepCount = stepPlan.groups.count { it.step.enabled && it.studentCount > 0 }
                                            Text(
                                                text = "${bn(activeStepCount.toString())}টি ধাপ প্রস্তুত",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TealPrimary
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                onPrintBatch(targetStudents, printJobName)
                                            },
                                            enabled = targetStudents.isNotEmpty(),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, if (targetStudents.isNotEmpty()) TealPrimary else SlateOutline),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("batch_print_confirm_btn")
                                        ) {
                                            Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(17.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text(
                                                text = if (scope == BatchReportScope.STEPS) "সব ধাপ প্রিন্ট" else "প্রিন্ট করুন",
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                onExportBatchPdf(targetStudents, pdfFileName)
                                            },
                                            enabled = targetStudents.isNotEmpty(),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                            modifier = Modifier.weight(1.1f).heightIn(min = 48.dp).testTag("batch_pdf_confirm_btn")
                                        ) {
                                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text(
                                                text = if (scope == BatchReportScope.STEPS) "সব ধাপ PDF" else "PDF তৈরি",
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = !statusMessage.isNullOrBlank(),
                        enter = fadeIn() + slideInVertically { it / 2 },
                        exit = fadeOut() + slideOutVertically { it / 2 },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Surface(
                            color = TealSoft,
                            contentColor = SlateText,
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(12.dp),
                            shadowElevation = 6.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = TealPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = statusMessage.orEmpty(),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = SlateText
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    colorPickTarget?.let { target ->
        BatchStepColorPickerDialog(
            stepTitle = target.titleBn,
            currentColor = target.paperColor,
            currentCustomColorName = target.customColorName,
            onSaveColor = { chosenSwatch, chosenCustomName ->
                steps = steps.map {
                    if (it.id == target.id) {
                        it.copy(paperColor = chosenSwatch, customColorName = chosenCustomName)
                    } else {
                        it
                    }
                }
                activeSavedArrangementId = null
                colorPickTarget = null
            },
            onDismiss = { colorPickTarget = null }
        )
    }

    if (showCustomStepDialog) {
        CustomBatchStepBuilderDialog(
            initialStep = editingCustomStep,
            onSave = { savedStep ->
                steps = if (editingCustomStep != null) {
                    steps.map { if (it.id == savedStep.id) savedStep else it }
                } else {
                    listOf(savedStep) + steps
                }
                activeSavedArrangementId = null
                showCustomStepDialog = false
                editingCustomStep = null
            },
            onDismiss = {
                showCustomStepDialog = false
                editingCustomStep = null
            }
        )
    }

    if (showOrderPreviewDialog) {
        BatchPlanOrderPreviewDialog(
            plan = stepPlan,
            onDismiss = { showOrderPreviewDialog = false }
        )
    }

    if (showSaveArrangementDialog) {
        val activeName = savedArrangements.firstOrNull { it.id == activeSavedArrangementId }?.nameBn ?: ""
        SaveBatchArrangementDialog(
            initialName = activeName,
            activeStepsCount = steps.count { it.enabled },
            onSave = { chosenName ->
                val existing = savedArrangements.firstOrNull { it.nameBn.equals(chosenName, ignoreCase = true) }
                if (existing != null) {
                    val updated = existing.copy(
                        nameBn = chosenName,
                        steps = steps,
                        withinStepSort = withinStepSort,
                        multiClassGrouping = multiClassGrouping,
                        savedAtMs = System.currentTimeMillis()
                    )
                    savedArrangements = listOf(updated) + savedArrangements.filterNot { it.id == existing.id }
                    activeSavedArrangementId = updated.id
                } else {
                    val newArr = SavedBatchArrangement(
                        id = "arr_${System.currentTimeMillis()}",
                        nameBn = chosenName,
                        steps = steps,
                        withinStepSort = withinStepSort,
                        multiClassGrouping = multiClassGrouping
                    )
                    savedArrangements = listOf(newArr) + savedArrangements
                    activeSavedArrangementId = newArr.id
                }
                showSaveArrangementDialog = false
            },
            onDismiss = { showSaveArrangementDialog = false }
        )
    }

    pendingDeleteCustomStepId?.let { stepId ->
        val stepTitle = steps.firstOrNull { it.id == stepId }?.titleBn ?: "কাস্টম ধাপ"
        BiometricDeleteConfirmDialog(
            title = "কাস্টম ধাপ মুছবেন?",
            description = "“$stepTitle” কাস্টম ধাপটি তালিকা থেকে মুছে ফেলা হবে।",
            warningDescription = "কাস্টম ধাপটি মুছে ফেলতে ডাবল ফিঙ্গারপ্রিন্ট যাচাই সম্পন্ন করুন।",
            confirmButtonTestTag = "batch_confirm_delete_custom_step_btn",
            onDismiss = { pendingDeleteCustomStepId = null },
            onConfirmedDelete = {
                steps = steps.filterNot { it.id == stepId }
                activeSavedArrangementId = null
            }
        )
    }

    pendingDeleteArrangementId?.let { arrId ->
        val arrTitle = savedArrangements.firstOrNull { it.id == arrId }?.nameBn ?: "সংরক্ষিত সেট"
        BiometricDeleteConfirmDialog(
            title = "সংরক্ষিত সেট মুছবেন?",
            description = "“$arrTitle” সংরক্ষিত সাজানো সেটটি স্থায়ীভাবে মুছে ফেলা হবে।",
            warningDescription = "সংরক্ষিত সেটটি মুছে ফেলতে ডাবল ফিঙ্গারপ্রিন্ট যাচাই সম্পন্ন করুন।",
            confirmButtonTestTag = "batch_confirm_delete_arrangement_btn",
            onDismiss = { pendingDeleteArrangementId = null },
            onConfirmedDelete = {
                savedArrangements = savedArrangements.filterNot { it.id == arrId }
                if (activeSavedArrangementId == arrId) {
                    activeSavedArrangementId = null
                }
            }
        )
    }
}
