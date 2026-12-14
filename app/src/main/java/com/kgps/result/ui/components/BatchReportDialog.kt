package com.kgps.result.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.kgps.result.BatchPdfStepMarkerMode
import com.kgps.result.BatchPdfStepOptions
import com.kgps.result.ReportCardDesign
import com.kgps.result.ReportSummaryColumn
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.classSortOrder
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
import com.kgps.result.ui.theme.appFilterChipBorder
import com.kgps.result.ui.theme.appFilterChipColors
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

enum class BatchReportMode(
    val labelBn: String,
    val icon: ImageVector
) {
    NORMAL("স্বাভাবিক (রোল ক্রম)", Icons.Rounded.Groups),
    STEPS("ধাপ ভিত্তিক", Icons.Rounded.FormatListNumbered)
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
    onPrintBatch: (students: List<Student>, jobName: String, stepOptions: BatchPdfStepOptions) -> Unit,
    onExportBatchPdf: (students: List<Student>, fileName: String, stepOptions: BatchPdfStepOptions) -> Unit,
    onEmailBatchPdf: (students: List<Student>, fileName: String, stepOptions: BatchPdfStepOptions) -> Unit = { _, _, _ -> },
    statusMessage: String? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    // Guarantee natural ordering: Class order -> Roll order
    val normalizedStudents = remember(sortedStudents, settings.customClasses) {
        sortedStudents.sortedWith(compareBy({ classSortOrder(it.cls, settings) }, { it.roll }))
    }
    val availableClasses = remember(normalizedStudents, settings.customClasses) {
        sortClassIds(normalizedStudents.map { it.cls }, settings)
    }
    val classCounts = remember(normalizedStudents) {
        normalizedStudents.groupingBy { it.cls }.eachCount()
    }

    var mode by rememberSaveable { mutableStateOf(BatchReportMode.NORMAL) }

    val selectedClassesSaver = remember {
        listSaver<Set<Int>, Int>(
            save = { it.toList() },
            restore = { it.toSet() }
        )
    }
    var selectedClasses by rememberSaveable(initialClass, availableClasses, stateSaver = selectedClassesSaver) {
        val defaultCls = if (initialClass in availableClasses) initialClass else availableClasses.firstOrNull()
        mutableStateOf(if (defaultCls != null) setOf(defaultCls) else emptySet())
    }
    val effectiveSelectedClasses = remember(selectedClasses, availableClasses, initialClass) {
        val valid = selectedClasses.filter { it in availableClasses }.toSet()
        valid.ifEmpty {
            val fallback = if (initialClass in availableClasses) initialClass else availableClasses.firstOrNull()
            if (fallback != null) setOf(fallback) else emptySet()
        }
    }
    val isAllClassesSelected = availableClasses.isNotEmpty() && effectiveSelectedClasses.containsAll(availableClasses)

    // Normal mode state: All vs Custom/Single Student selection
    var pickCustomStudents by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var rollFromText by rememberSaveable { mutableStateOf("") }
    var rollToText by rememberSaveable { mutableStateOf("") }
    val selectedIdsSaver = remember {
        listSaver<Set<String>, String>(
            save = { it.toList() },
            restore = { it.toSet() }
        )
    }
    var selectedIds by rememberSaveable(normalizedStudents, initialClass, stateSaver = selectedIdsSaver) {
        mutableStateOf(normalizedStudents.filter { it.cls == initialClass }.map { it.id }.toSet())
    }

    // Step-based configuration state
    val initialStepState = remember { BatchPrintConfigStore.load(context) }
    var savedArrangements by remember {
        mutableStateOf(BatchPrintConfigStore.loadArrangements(context))
    }
    var pendingDeleteCustomStepId by remember { mutableStateOf<String?>(null) }
    var pendingDeleteArrangementId by remember { mutableStateOf<String?>(null) }
    var activePreset by remember { mutableStateOf(initialStepState.preset) }
    var activeSavedArrangementId by remember { mutableStateOf(initialStepState.activeSavedArrangementId) }
    var steps by remember { mutableStateOf(initialStepState.steps) }
    var withinStepSort by remember { mutableStateOf(initialStepState.withinStepSort) }
    var multiClassGrouping by remember { mutableStateOf(initialStepState.multiClassGrouping) }
    var pdfMarkerMode by remember { mutableStateOf(initialStepState.pdfMarkerMode) }

    LaunchedEffect(activePreset, activeSavedArrangementId, steps, withinStepSort, multiClassGrouping, pdfMarkerMode) {
        BatchPrintConfigStore.save(
            context,
            SavedBatchPrintState(
                preset = activePreset,
                activeSavedArrangementId = activeSavedArrangementId,
                steps = steps,
                withinStepSort = withinStepSort,
                multiClassGrouping = multiClassGrouping,
                pdfMarkerMode = pdfMarkerMode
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
    var showBookletPage3Dialog by remember { mutableStateOf(false) }

    // Student pool based on selected 1, multiple, or all classes (always Class -> Roll sorted)
    val poolStudents = remember(normalizedStudents, effectiveSelectedClasses) {
        if (effectiveSelectedClasses.isEmpty()) emptyList()
        else normalizedStudents.filter { it.cls in effectiveSelectedClasses }
    }

    val filteredCustomStudents = remember(poolStudents, searchQuery) {
        val q = searchQuery.trim()
        val qDigits = fromBn(q)
        if (q.isEmpty()) poolStudents
        else poolStudents.filter { s ->
            val rStr = s.roll.toString()
            s.name.contains(q, ignoreCase = true) ||
                rStr == qDigits ||
                rStr.contains(qDigits) ||
                bn(rStr).contains(q)
        }
    }

    val stepPlan = remember(
        poolStudents,
        normalizedStudents,
        settings,
        steps,
        withinStepSort,
        multiClassGrouping,
        reportDesign,
        singleTerm
    ) {
        BatchReportPlanner.buildPlan(
            pool = poolStudents,
            allSchoolStudents = normalizedStudents,
            settings = settings,
            steps = steps,
            withinStepSort = withinStepSort,
            multiClassGrouping = multiClassGrouping,
            reportDesign = reportDesign,
            singleTerm = singleTerm
        )
    }

    val normalTargetStudents = remember(poolStudents, pickCustomStudents, selectedIds) {
        if (!pickCustomStudents) poolStudents
        else poolStudents.filter { it.id in selectedIds }
    }

    val targetStudents = remember(mode, normalTargetStudents, stepPlan) {
        when (mode) {
            BatchReportMode.NORMAL -> normalTargetStudents
            BatchReportMode.STEPS -> stepPlan.orderedStudents.map { it.student }
        }
    }

    val currentStepOptions = remember(mode, stepPlan, pdfMarkerMode, settings, multiClassGrouping) {
        if (mode == BatchReportMode.STEPS) {
            BatchReportPlanner.buildPdfStepOptions(
                plan = stepPlan,
                markerMode = pdfMarkerMode,
                settings = settings,
                multiClassGrouping = multiClassGrouping
            )
        } else {
            BatchPdfStepOptions()
        }
    }

    val pagesPerStudent = if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) 1 else 2

    val classTagForFiles = remember(effectiveSelectedClasses, isAllClassesSelected, availableClasses) {
        when {
            isAllClassesSelected && availableClasses.size > 1 -> "সব-শ্রেণি"
            effectiveSelectedClasses.size == 1 -> "শ্রেণি-${effectiveSelectedClasses.first()}"
            else -> "${effectiveSelectedClasses.size}-শ্রেণি"
        }
    }

    val pdfFileName = remember(mode, pickCustomStudents, classTagForFiles, targetStudents, reportDesign, singleTerm) {
        val termTag = if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) "-${termNameBn(singleTerm)}" else ""
        when {
            targetStudents.size == 1 -> {
                val st = targetStudents.first()
                val safeName = st.name.trim().ifBlank { "রোল-${st.roll}" }.replace(" ", "-")
                "$safeName-রোল-${st.roll}$termTag-প্রতিবেদন.pdf"
            }
            mode == BatchReportMode.STEPS -> "ধাপ-$classTagForFiles$termTag-${targetStudents.size}জন.pdf"
            pickCustomStudents -> "ব্যাচ-${targetStudents.size}জন$termTag-প্রতিবেদন.pdf"
            else -> "$classTagForFiles$termTag-${targetStudents.size}জন-প্রতিবেদন.pdf"
        }
    }

    val printJobName = remember(mode, pickCustomStudents, classTagForFiles, targetStudents, reportDesign, singleTerm) {
        val termTag = if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) "_${termNameBn(singleTerm)}" else ""
        when {
            targetStudents.size == 1 -> {
                val st = targetStudents.first()
                "${st.name.ifBlank { "Report" }}_${st.roll}$termTag"
            }
            mode == BatchReportMode.STEPS -> "ধাপ_${classTagForFiles}${termTag}_${targetStudents.size}জন"
            pickCustomStudents -> "ব্যাচ${termTag}_প্রতিবেদন_${targetStudents.size}জন"
            else -> "${classTagForFiles}${termTag}_প্রতিবেদন_${targetStudents.size}জন"
        }
    }

    val normalListState = rememberLazyListState()
    val stepListState = rememberLazyListState()

    val formatSubtitle = remember(reportDesign, singleTerm) {
        if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) {
            "একক প্রান্তিক (${termNameBn(singleTerm)})"
        } else {
            "৪ পাতার বুকলেট"
        }
    }

    val orderRuleLabel = remember(mode, effectiveSelectedClasses.size, withinStepSort, multiClassGrouping) {
        if (mode == BatchReportMode.NORMAL) {
            if (effectiveSelectedClasses.size > 1) "শ্রেণি ক্রম ও শ্রেণির মধ্যে রোল অনুযায়ী"
            else "রোল নম্বর ক্রমানুসারে"
        } else {
            val groupPart = if (effectiveSelectedClasses.size > 1) "${multiClassGrouping.labelBn} · " else ""
            "$groupPart${withinStepSort.labelBn}"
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
            Box(Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .imePadding()
                ) {
                    // 1. Pinned Compact Gradient Header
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
                                    Icon(
                                        Icons.Rounded.LibraryBooks,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = "ব্যাচ রিপোর্ট কার্ড",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "এক বা একাধিক শ্রেণি · ১ জন বা পূর্ণ ব্যাচ প্রিন্ট ও PDF",
                                    fontSize = 10.sp,
                                    color = Color.White.copy(alpha = 0.88f),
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
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("batch_report_close_btn")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = Color.White)
                            }
                        }
                    }

                    // 2. Pinned Clean Mode & Multi-Class Strip (never auto-hides)
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 2.dp,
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
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                // 2-Mode Segmented Switcher
                                Surface(
                                    color = SlateSurfaceVariant,
                                    border = BorderStroke(1.dp, SlateOutline),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(3.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        BatchReportMode.entries.forEach { entry ->
                                            val isSel = mode == entry
                                            Surface(
                                                color = if (isSel) TealPrimary else Color.Transparent,
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable { mode = entry }
                                                    .testTag("batch_mode_${entry.name.lowercase()}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.Center
                                                ) {
                                                    Icon(
                                                        imageVector = entry.icon,
                                                        contentDescription = null,
                                                        tint = if (isSel) Color.White else SlateMuted,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(Modifier.width(5.dp))
                                                    Text(
                                                        text = entry.labelBn,
                                                        fontSize = 11.5.sp,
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

                                // Multi-Class Selection Chips Row (1, multiple, or all classes)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "শ্রেণি:",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SlateMuted,
                                        modifier = Modifier.padding(end = 2.dp)
                                    )
                                    FilterChip(
                                        selected = isAllClassesSelected,
                                        onClick = {
                                            selectedClasses = if (isAllClassesSelected && availableClasses.size > 1) {
                                                val single = if (initialClass in availableClasses) initialClass else availableClasses.first()
                                                setOf(single)
                                            } else {
                                                availableClasses.toSet()
                                            }
                                        },
                                        colors = appFilterChipColors(),
                                        border = appFilterChipBorder(isAllClassesSelected),
                                        modifier = Modifier
                                            .height(31.dp)
                                            .testTag("batch_cls_all"),
                                        label = {
                                            Text(
                                                text = "সব শ্রেণি (${bn(normalizedStudents.size.toString())})",
                                                fontSize = 11.sp,
                                                fontWeight = if (isAllClassesSelected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        }
                                    )
                                    availableClasses.forEach { c ->
                                        val isSel = c in effectiveSelectedClasses
                                        val cnt = classCounts[c] ?: 0
                                        FilterChip(
                                            selected = isSel,
                                            onClick = {
                                                selectedClasses = if (isSel) {
                                                    if (effectiveSelectedClasses.size > 1) effectiveSelectedClasses - c else effectiveSelectedClasses
                                                } else {
                                                    effectiveSelectedClasses + c
                                                }
                                            },
                                            colors = appFilterChipColors(),
                                            border = appFilterChipBorder(isSel),
                                            modifier = Modifier
                                                .height(31.dp)
                                                .testTag("batch_cls_$c"),
                                            label = {
                                                Text(
                                                    text = "${classNameBn(c)} (${bn(cnt.toString())})",
                                                    fontSize = 11.sp,
                                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.65f))

                    // 3. Main Scrollable Body (Standard Layout, zero overlays clipping rows)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 920.dp)
                                .fillMaxSize()
                        ) {
                            when (mode) {
                                BatchReportMode.NORMAL -> {
                                    BatchNormalModeSection(
                                        listState = normalListState,
                                        poolStudents = poolStudents,
                                        selectedClasses = effectiveSelectedClasses,
                                        settings = settings,
                                        reportDesign = reportDesign,
                                        singleTerm = singleTerm,
                                        pagesPerStudent = pagesPerStudent,
                                        pickCustomStudents = pickCustomStudents,
                                        onTogglePickCustomStudents = { custom ->
                                            if (custom && !pickCustomStudents) {
                                                // Seed custom selection cleanly with current pool if empty for this pool
                                                val anyInPool = poolStudents.any { it.id in selectedIds }
                                                if (!anyInPool) {
                                                    selectedIds = poolStudents.map { it.id }.toSet()
                                                }
                                            }
                                            pickCustomStudents = custom
                                        },
                                        searchQuery = searchQuery,
                                        onSearchQueryChange = { searchQuery = it },
                                        rollFromText = rollFromText,
                                        onRollFromChange = { rollFromText = it },
                                        rollToText = rollToText,
                                        onRollToChange = { rollToText = it },
                                        filteredCustomStudents = filteredCustomStudents,
                                        selectedIds = selectedIds,
                                        onUpdateSelectedIds = { selectedIds = it },
                                        onPickSingleStudent = { studentId ->
                                            selectedIds = setOf(studentId)
                                            pickCustomStudents = true
                                        }
                                    )
                                }

                                BatchReportMode.STEPS -> {
                                    BatchStepModeSection(
                                        listState = stepListState,
                                        settings = settings,
                                        selectedClassCount = effectiveSelectedClasses.size,
                                        plan = stepPlan,
                                        activePreset = activePreset,
                                        activeSavedArrangementId = activeSavedArrangementId,
                                        savedArrangements = savedArrangements,
                                        withinStepSort = withinStepSort,
                                        multiClassGrouping = multiClassGrouping,
                                        pdfMarkerMode = pdfMarkerMode,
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
                                        },
                                        onSelectWithinStepSort = {
                                            withinStepSort = it
                                            activeSavedArrangementId = null
                                        },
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
                                                val singleStepOpts = BatchReportPlanner.buildSingleGroupPdfStepOptions(
                                                    group = group,
                                                    markerMode = pdfMarkerMode,
                                                    settings = settings
                                                )
                                                onPrintBatch(list, "ধাপ_${group.step.titleBn}_${list.size}জন", singleStepOpts)
                                            }
                                        },
                                        onExportSingleStepPdf = { group ->
                                            val list = group.students.map { it.student }
                                            if (list.isNotEmpty()) {
                                                val cleanTitle = group.step.titleBn.replace(" ", "-")
                                                val singleStepOpts = BatchReportPlanner.buildSingleGroupPdfStepOptions(
                                                    group = group,
                                                    markerMode = pdfMarkerMode,
                                                    settings = settings
                                                )
                                                onExportBatchPdf(list, "$cleanTitle-${list.size}জন.pdf", singleStepOpts)
                                            }
                                        },
                                        onEmailSingleStep = { group ->
                                            val list = group.students.map { it.student }
                                            if (list.isNotEmpty()) {
                                                val cleanTitle = group.step.titleBn.replace(" ", "-")
                                                val singleStepOpts = BatchReportPlanner.buildSingleGroupPdfStepOptions(
                                                    group = group,
                                                    markerMode = pdfMarkerMode,
                                                    settings = settings
                                                )
                                                onEmailBatchPdf(list, "$cleanTitle-${list.size}জন.pdf", singleStepOpts)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // 4. Clean Fixed Bottom Dock (Slim Format/Term + Summary/Preview + Print/PDF)
                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.7f))
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 6.dp,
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
                                // Slim Single-Row Format & Term Bar
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ReportCardDesign.entries.forEach { design ->
                                        val isSel = reportDesign == design
                                        Surface(
                                            color = if (isSel) TealPrimary else SlateBg,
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
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                                            )
                                        }
                                    }

                                    if (reportDesign == ReportCardDesign.BOOKLET_4PAGE) {
                                        val activeOpt = includeClassHighest || includeSummaryTable
                                        Surface(
                                            onClick = { showBookletPage3Dialog = true },
                                            color = if (activeOpt) TealSoft else SlateBg,
                                            border = BorderStroke(1.dp, if (activeOpt) TealPrimary else SlateOutline),
                                            shape = RoundedCornerShape(7.dp),
                                            modifier = Modifier.testTag("batch_booklet_options_toggle")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Tune,
                                                    contentDescription = null,
                                                    tint = if (activeOpt) TealDark else SlateMuted,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "৩য় পাতা",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (activeOpt) TealDark else SlateText
                                                )
                                            }
                                        }
                                    } else {
                                        (1..3).forEach { termNum ->
                                            val isSel = singleTerm == termNum
                                            Surface(
                                                color = if (isSel) TealSoft else SlateBg,
                                                border = BorderStroke(1.dp, if (isSel) TealPrimary else SlateOutline),
                                                shape = RoundedCornerShape(7.dp),
                                                modifier = Modifier
                                                    .clickable { onChangeSingleTerm(termNum) }
                                                    .testTag("batch_single_term_$termNum")
                                            ) {
                                                Text(
                                                    text = "${bn(termNum.toString())}ম",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSel) TealDark else SlateText,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                if (mode == BatchReportMode.STEPS) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "PDF চিহ্ন:",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SlateMuted
                                        )
                                        BatchPdfStepMarkerMode.entries.forEach { markerOpt ->
                                            val isSel = pdfMarkerMode == markerOpt
                                            Surface(
                                                color = if (isSel) TealSoft else SlateBg,
                                                border = BorderStroke(1.dp, if (isSel) TealPrimary else SlateOutline),
                                                shape = RoundedCornerShape(7.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable { pdfMarkerMode = markerOpt }
                                                    .testTag("batch_pdf_marker_${markerOpt.id}")
                                            ) {
                                                Text(
                                                    text = markerOpt.shortBn,
                                                    fontSize = 10.sp,
                                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSel) TealDark else SlateText,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Summary & Quick Order Preview Link
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                        val totalPageCount = if (mode == BatchReportMode.STEPS) {
                                            if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) {
                                                currentStepOptions.singleTermPageCount(targetStudents)
                                            } else {
                                                currentStepOptions.bookletPageCount(targetStudents)
                                            }
                                        } else {
                                            targetStudents.size * pagesPerStudent
                                        }
                                        val activeStepText = if (mode == BatchReportMode.STEPS) {
                                            val activeStepCount = stepPlan.groups.count { it.step.enabled && it.studentCount > 0 }
                                            val sepCount = if (pdfMarkerMode == BatchPdfStepMarkerMode.SEPARATOR_PAGE) {
                                                currentStepOptions.activeSeparatorGroups(targetStudents).size
                                            } else 0
                                            val sepTag = if (sepCount > 0) " · ${bn(sepCount.toString())} বিভাজক" else ""
                                            " · ${bn(activeStepCount.toString())} ধাপ$sepTag"
                                        } else {
                                            ""
                                        }
                                        Text(
                                            text = if (targetStudents.isEmpty()) "কোনো শিক্ষার্থী নির্বাচিত নেই"
                                            else "নির্বাচিত: ${bn(targetStudents.size.toString())} জন (${bn(totalPageCount.toString())} পৃষ্ঠা)$activeStepText",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (targetStudents.isNotEmpty()) TealDark else SlateMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        onClick = { showOrderPreviewDialog = true },
                                        enabled = targetStudents.isNotEmpty() || mode == BatchReportMode.STEPS,
                                        color = TealSoft,
                                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
                                        shape = RoundedCornerShape(7.dp),
                                        modifier = Modifier.testTag("batch_bottom_order_preview_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Visibility,
                                                contentDescription = null,
                                                tint = TealDark,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "প্রিভিউ",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TealDark
                                            )
                                        }
                                    }
                                }

                                // Primary Print / Email / PDF Buttons
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onPrintBatch(targetStudents, printJobName, currentStepOptions) },
                                        enabled = targetStudents.isNotEmpty(),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, if (targetStudents.isNotEmpty()) TealPrimary else SlateOutline),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("batch_print_confirm_btn")
                                    ) {
                                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (mode == BatchReportMode.STEPS) "সব প্রিন্ট" else "প্রিন্ট",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onEmailBatchPdf(targetStudents, pdfFileName, currentStepOptions) },
                                        enabled = targetStudents.isNotEmpty(),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, if (targetStudents.isNotEmpty()) TealPrimary else SlateOutline),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("batch_email_confirm_btn")
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (mode == BatchReportMode.STEPS) "সব ইমেইল" else "ইমেইল",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Button(
                                        onClick = { onExportBatchPdf(targetStudents, pdfFileName, currentStepOptions) },
                                        enabled = targetStudents.isNotEmpty(),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(1.05f)
                                            .heightIn(min = 48.dp)
                                            .testTag("batch_pdf_confirm_btn")
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (mode == BatchReportMode.STEPS) "সব PDF" else "PDF",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Top-Center Swipeable Confirmation Banner (consistent with app-wide top snackbar)
                BatchDialogTopStatusBanner(
                    statusMessage = statusMessage,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 64.dp, start = 16.dp, end = 16.dp)
                        .zIndex(20f)
                )
            }
        }
    }

    if (showBookletPage3Dialog) {
        BookletPage3OptionsDialog(
            includeClassHighest = includeClassHighest,
            onToggleClassHighest = onToggleClassHighest,
            includeSummaryTable = includeSummaryTable,
            summaryColumns = summaryColumns,
            onToggleSummaryTable = onToggleSummaryTable,
            onUpdateSummaryColumns = onUpdateSummaryColumns,
            onDismiss = { showBookletPage3Dialog = false }
        )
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
        BatchOrderPreviewDialog(
            isStepMode = mode == BatchReportMode.STEPS,
            stepPlan = if (mode == BatchReportMode.STEPS) stepPlan else null,
            normalStudents = normalTargetStudents,
            pagesPerStudent = pagesPerStudent,
            settings = settings,
            formatSubtitle = formatSubtitle,
            orderRuleLabel = orderRuleLabel,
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

@Composable
private fun BatchDialogTopStatusBanner(
    statusMessage: String?,
    modifier: Modifier = Modifier
) {
    var swipedDismissed by remember(statusMessage) { mutableStateOf(false) }
    val offsetX = remember(statusMessage) { Animatable(0f) }
    var cardWidthPx by remember(statusMessage) { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()
    val fadeDistance = (cardWidthPx.coerceAtLeast(320f) * 0.75f).coerceAtLeast(1f)
    val swipeAlpha = (1f - (abs(offsetX.value) / fadeDistance)).coerceIn(0f, 1f)

    AnimatedVisibility(
        visible = !statusMessage.isNullOrBlank() && !swipedDismissed,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut() + slideOutVertically { -it / 2 },
        modifier = modifier
    ) {
        Surface(
            color = TealSoft,
            contentColor = SlateText,
            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(14.dp),
            shadowElevation = 6.dp,
            modifier = Modifier
                .widthIn(max = 560.dp)
                .onSizeChanged { cardWidthPx = it.width.toFloat() }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        scope.launch {
                            offsetX.snapTo(offsetX.value + delta)
                        }
                    },
                    onDragStopped = { velocity ->
                        scope.launch {
                            val dismissThreshold = (cardWidthPx * 0.24f).coerceAtLeast(100f)
                            val cur = offsetX.value
                            val sameDirectionFling =
                                abs(velocity) > 500f && (cur == 0f || cur * velocity >= 0f)
                            if (abs(cur) >= dismissThreshold || sameDirectionFling) {
                                val direction = when {
                                    cur > 0f -> 1f
                                    cur < 0f -> -1f
                                    velocity >= 0f -> 1f
                                    else -> -1f
                                }
                                val target = direction * (cardWidthPx.coerceAtLeast(320f) * 1.15f)
                                offsetX.animateTo(
                                    targetValue = target,
                                    animationSpec = tween(durationMillis = 150)
                                )
                                swipedDismissed = true
                            } else {
                                offsetX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                        }
                    }
                )
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .graphicsLayer { alpha = swipeAlpha }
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
