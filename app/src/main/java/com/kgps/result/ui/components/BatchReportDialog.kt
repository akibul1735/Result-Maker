package com.kgps.result.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val availableClasses = remember(sortedStudents) {
        sortClassIds(sortedStudents.map { it.cls })
    }
    val classCounts = remember(sortedStudents) {
        sortedStudents.groupingBy { it.cls }.eachCount()
    }

    var scope by remember { mutableStateOf(BatchReportScope.STEPS) }
    var selectedClass by remember(initialClass, availableClasses) {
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
    var stepTargetClass by remember(initialClass, availableClasses) {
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
    var customFilterCls by remember(selectedClass) { mutableStateOf<Int?>(selectedClass) }
    var searchQuery by remember { mutableStateOf("") }
    var rollFromText by remember { mutableStateOf("") }
    var rollToText by remember { mutableStateOf("") }
    var selectedIds by remember(sortedStudents, selectedClass) {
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

    // Scroll states + auto-hide controller for top sub-bars & bottom dock
    val stepListState = rememberLazyListState()
    val customListState = rememberLazyListState()
    val summaryScrollState = rememberScrollState()
    var barsVisible by remember { mutableStateOf(true) }
    val lockBarsVisible = sortMenuOpen || bookletOptionsExpanded

    fun isActiveScrolledDown(): Boolean = when (scope) {
        BatchReportScope.STEPS -> stepListState.canScrollBackward
        BatchReportScope.CUSTOM -> customListState.canScrollBackward
        BatchReportScope.CLASS, BatchReportScope.ALL -> summaryScrollState.value > 0
    }

    LaunchedEffect(scope, stepTargetClass, activePreset, activeSavedArrangementId, customFilterCls, selectedClass) {
        barsVisible = true
    }
    LaunchedEffect(lockBarsVisible) {
        if (lockBarsVisible) barsVisible = true
    }
    LaunchedEffect(scope, stepListState, customListState, summaryScrollState) {
        snapshotFlow { isActiveScrolledDown() }
            .collect { scrolled ->
                if (!scrolled) barsVisible = true
            }
    }

    val scrollConnection = remember(scope, lockBarsVisible, stepListState, customListState, summaryScrollState) {
        object : NestedScrollConnection {
            private var accumulatedDy = 0f

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (lockBarsVisible) {
                    barsVisible = true
                    accumulatedDy = 0f
                    return Offset.Zero
                }
                val dy = consumed.y
                if (dy == 0f) return Offset.Zero
                if ((dy < 0f && accumulatedDy > 0f) || (dy > 0f && accumulatedDy < 0f)) {
                    accumulatedDy = 0f
                }
                accumulatedDy += dy
                val canHide = when (scope) {
                    BatchReportScope.STEPS -> stepListState.canScrollBackward
                    BatchReportScope.CUSTOM -> customListState.canScrollBackward
                    BatchReportScope.CLASS, BatchReportScope.ALL -> summaryScrollState.value > 0
                }
                if (accumulatedDy < -16f && canHide) {
                    barsVisible = false
                    accumulatedDy = 0f
                } else if (accumulatedDy > 10f) {
                    barsVisible = true
                    accumulatedDy = 0f
                }
                return Offset.Zero
            }
        }
    }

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
                // Top Chrome: Always-pinned Gradient Header + Auto-hiding Mode & Filter Controls
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.horizontalGradient(HeroTealGradientColors))
                                .statusBarsPadding()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier
                                    .widthIn(max = 920.dp)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    color = Color.White.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.LibraryBooks, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                                    }
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = "ব্যাচ রিপোর্ট কার্ড হাব",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.5.sp,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "ধাপ, কাস্টম রঙ ও পেজ সাজানো — প্রিন্ট ও PDF",
                                        fontSize = 10.5.sp,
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
                                    onClick = onDismiss,
                                    modifier = Modifier.size(48.dp).testTag("batch_report_close_btn")
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = Color.White)
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = barsVisible,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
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
                                                    savedArrangements = savedArrangements.filterNot { it.id == arrId }
                                                    if (activeSavedArrangementId == arrId) {
                                                        activeSavedArrangementId = null
                                                    }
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
                }

                // Middle Main Scrollable Workspace
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .nestedScroll(scrollConnection),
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
                                        steps = steps.filterNot { it.id == id }
                                        activeSavedArrangementId = null
                                    },
                                    onPrintSingleStep = { group ->
                                        val list = group.students.map { it.student }
                                        if (list.isNotEmpty()) {
                                            onDismiss()
                                            onPrintBatch(list, "ধাপ_${group.step.titleBn}_${list.size}জন")
                                        }
                                    },
                                    onExportSingleStepPdf = { group ->
                                        val list = group.students.map { it.student }
                                        if (list.isNotEmpty()) {
                                            val cleanTitle = group.step.titleBn.replace(" ", "-")
                                            onDismiss()
                                            onExportBatchPdf(list, "$cleanTitle-${list.size}জন.pdf")
                                        }
                                    }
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
                                    scrollState = summaryScrollState
                                )
                            }

                            BatchReportScope.CUSTOM -> {
                                BatchCustomStudentListArea(
                                    listState = customListState,
                                    filteredStudents = filteredCustomStudents,
                                    selectedIds = selectedIds,
                                    onToggleStudent = { id, checked ->
                                        selectedIds = if (checked) selectedIds + id else selectedIds - id
                                    }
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
                                    scrollState = summaryScrollState
                                )
                            }
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = !barsVisible,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 10.dp)
                        ) {
                            Surface(
                                onClick = { barsVisible = true },
                                color = TealPrimary,
                                shape = RoundedCornerShape(20.dp),
                                shadowElevation = 4.dp,
                                modifier = Modifier.testTag("batch_restore_bars_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "টুলস ও প্রিন্ট দেখান",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Auto-Hiding Dock: Step Tools + Format/Term + Booklet Options + Print/PDF
                AnimatedVisibility(
                    visible = barsVisible,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 6.dp,
                        border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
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
                                            onDismiss()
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
                                            onDismiss()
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
}
