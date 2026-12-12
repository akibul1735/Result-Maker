package com.kgps.result.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import com.kgps.result.classNameBn
import com.kgps.result.fromBn
import com.kgps.result.sortClassIds
import com.kgps.result.termNameBn
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.HeroTealGradientColors
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import com.kgps.result.ui.theme.appFilterChipBorder
import com.kgps.result.ui.theme.appFilterChipColors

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

    // Step-based print configuration (persisted across launches)
    val initialStepState = remember { BatchPrintConfigStore.load(context) }
    var stepTargetClass by remember(initialClass, availableClasses) {
        mutableStateOf<Int?>(
            if (initialClass in availableClasses) initialClass
            else availableClasses.firstOrNull()
        )
    }
    var activePreset by remember { mutableStateOf(initialStepState.preset) }
    var steps by remember { mutableStateOf(initialStepState.steps) }
    var withinStepSort by remember { mutableStateOf(initialStepState.withinStepSort) }
    var multiClassGrouping by remember { mutableStateOf(initialStepState.multiClassGrouping) }

    LaunchedEffect(activePreset, steps, withinStepSort, multiClassGrouping) {
        BatchPrintConfigStore.save(
            context,
            SavedBatchPrintState(
                preset = activePreset,
                steps = steps,
                withinStepSort = withinStepSort,
                multiClassGrouping = multiClassGrouping
            )
        )
    }

    var colorPickTarget by remember { mutableStateOf<BatchPrintStep?>(null) }
    var showCustomStepDialog by remember { mutableStateOf(false) }
    var editingCustomStep by remember { mutableStateOf<BatchPrintStep?>(null) }
    var showOrderPreviewDialog by remember { mutableStateOf(false) }
    var bookletOptionsExpanded by remember { mutableStateOf(false) }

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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline),
            shadowElevation = 6.dp,
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth(0.95f)
                .heightIn(max = 690.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Modern Gradient Hero Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(HeroTealGradientColors))
                        .padding(start = 14.dp, end = 6.dp, top = 11.dp, bottom = 11.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(11.dp),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.LibraryBooks, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "ব্যাচ রিপোর্ট কার্ড হাব",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "ধাপ অনুযায়ী পেজ সাজানো, কাস্টম শর্ত ও রঙিন কাগজ প্রিন্ট",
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

                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Design & Single-Term Compact Bar
                    Surface(
                        color = SlateBg,
                        border = BorderStroke(1.dp, SlateOutline),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(5.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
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
                                            fontSize = 11.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSel) Color.White else SlateText,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                            if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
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
                                                fontSize = 10.5.sp,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSel) TealDark else SlateText,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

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
                                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 8.dp),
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

                    // Dynamic Content Body
                    Box(modifier = Modifier.weight(1f, fill = false).fillMaxWidth()) {
                        when (scope) {
                            BatchReportScope.STEPS -> {
                                BatchStepModeSection(
                                    availableClasses = availableClasses,
                                    classCounts = classCounts,
                                    stepTargetClass = stepTargetClass,
                                    onSelectTargetClass = { stepTargetClass = it },
                                    activePreset = activePreset,
                                    onSelectPreset = { preset ->
                                        activePreset = preset
                                        val existingCustom = steps.filter { it.isCustom }
                                        steps = BatchReportPlanner.defaultStepsFor(preset) + existingCustom
                                    },
                                    withinStepSort = withinStepSort,
                                    onSelectWithinStepSort = { withinStepSort = it },
                                    multiClassGrouping = multiClassGrouping,
                                    onToggleMultiClassGrouping = {
                                        multiClassGrouping = if (multiClassGrouping == BatchMultiClassGrouping.STEP_FIRST) {
                                            BatchMultiClassGrouping.CLASS_FIRST
                                        } else {
                                            BatchMultiClassGrouping.STEP_FIRST
                                        }
                                    },
                                    plan = stepPlan,
                                    onToggleStepEnabled = { id, checked ->
                                        steps = steps.map { if (it.id == id) it.copy(enabled = checked) else it }
                                    },
                                    onMoveStep = { from, to ->
                                        if (from in steps.indices && to in steps.indices && from != to) {
                                            val mutable = steps.toMutableList()
                                            val moved = mutable.removeAt(from)
                                            mutable.add(to, moved)
                                            steps = mutable
                                        }
                                    },
                                    onRequestColorPick = { colorPickTarget = it },
                                    onRequestAddCustomStep = {
                                        editingCustomStep = null
                                        showCustomStepDialog = true
                                    },
                                    onRequestEditCustomStep = { step ->
                                        editingCustomStep = step
                                        showCustomStepDialog = true
                                    },
                                    onDeleteCustomStep = { id ->
                                        steps = steps.filterNot { it.id == id }
                                    },
                                    onResetPreset = {
                                        steps = BatchReportPlanner.defaultStepsFor(activePreset)
                                    },
                                    onOpenOrderPreview = { showOrderPreviewDialog = true },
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
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("কোন শ্রেণির প্রতিবেদন তৈরি করবেন?", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        availableClasses.forEach { c ->
                                            val isSel = selectedClass == c
                                            val count = classCounts[c] ?: 0
                                            FilterChip(
                                                selected = isSel,
                                                onClick = { selectedClass = c },
                                                colors = appFilterChipColors(),
                                                border = appFilterChipBorder(isSel),
                                                modifier = Modifier.testTag("batch_class_chip_$c"),
                                                label = {
                                                    Text(
                                                        "${classNameBn(c)} (${bn(count.toString())})",
                                                        fontSize = 12.sp,
                                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                                    )
                                                }
                                            )
                                        }
                                    }

                                    val clsCount = classCounts[selectedClass] ?: 0
                                    Surface(
                                        color = TealSoft.copy(alpha = 0.7f),
                                        border = BorderStroke(1.dp, TealContainer),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(Icons.Rounded.School, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(20.dp))
                                                Text(
                                                    "${classNameBn(selectedClass)} শ্রেণির পূর্ণাঙ্গ ব্যাচ",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.5.sp,
                                                    color = TealDark
                                                )
                                            }
                                            val formatDesc = if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) {
                                                "A4 পোর্ট্রেট · ${termNameBn(singleTerm)}"
                                            } else {
                                                "A4 ডাবল-পেজ বুকলেট"
                                            }
                                            Text(
                                                "মোট ${bn(clsCount.toString())} জন শিক্ষার্থী · রোল ক্রমানুসারে মোট ${bn((clsCount * pagesPerStudent).toString())} পৃষ্ঠা ($formatDesc)",
                                                fontSize = 12.sp,
                                                color = SlateText,
                                                lineHeight = 17.sp
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                TextButton(
                                                    onClick = {
                                                        stepTargetClass = selectedClass
                                                        scope = BatchReportScope.STEPS
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                                                ) {
                                                    Text("ধাপ ও রঙ অনুযায়ী সাজান →", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = TealDark)
                                                }
                                                TextButton(
                                                    onClick = {
                                                        customFilterCls = selectedClass
                                                        selectedIds = sortedStudents.filter { it.cls == selectedClass }.map { it.id }.toSet()
                                                        scope = BatchReportScope.CUSTOM
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                                    modifier = Modifier.testTag("batch_customize_this_class_btn")
                                                ) {
                                                    Text("রোল বাছাই করুন →", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = TealPrimary)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            BatchReportScope.CUSTOM -> {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        FilterChip(
                                            selected = customFilterCls == null,
                                            onClick = { customFilterCls = null },
                                            colors = appFilterChipColors(),
                                            border = appFilterChipBorder(customFilterCls == null),
                                            label = { Text("সব শ্রেণি", fontSize = 11.sp) }
                                        )
                                        availableClasses.forEach { c ->
                                            val isSel = customFilterCls == c
                                            FilterChip(
                                                selected = isSel,
                                                onClick = { customFilterCls = c },
                                                colors = appFilterChipColors(),
                                                border = appFilterChipBorder(isSel),
                                                label = { Text("${classNameBn(c)} (${bn((classCounts[c] ?: 0).toString())})", fontSize = 11.sp) }
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        placeholder = { Text("নাম বা রোল দিয়ে খুঁজুন...", fontSize = 12.sp) },
                                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp)) },
                                        trailingIcon = if (searchQuery.isNotEmpty()) {
                                            {
                                                IconButton(onClick = { searchQuery = "" }) {
                                                    Icon(Icons.Rounded.Close, contentDescription = "মুছুন", modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        } else null,
                                        singleLine = true,
                                        textStyle = TextStyle(fontSize = 12.5.sp),
                                        modifier = Modifier.fillMaxWidth().testTag("batch_custom_search_input")
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text("রোল:", fontSize = 11.sp, color = SlateMuted, fontWeight = FontWeight.Medium)
                                        OutlinedTextField(
                                            value = rollFromText,
                                            onValueChange = { rollFromText = it.filter { ch -> ch.isDigit() || ch in '০'..'৯' }.take(4) },
                                            placeholder = { Text("১", fontSize = 11.sp) },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            textStyle = TextStyle(fontSize = 11.5.sp, textAlign = TextAlign.Center),
                                            modifier = Modifier.width(58.dp).testTag("batch_roll_from_input")
                                        )
                                        Text("–", fontSize = 12.sp, color = SlateMuted)
                                        OutlinedTextField(
                                            value = rollToText,
                                            onValueChange = { rollToText = it.filter { ch -> ch.isDigit() || ch in '০'..'৯' }.take(4) },
                                            placeholder = { Text("১৫", fontSize = 11.sp) },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            textStyle = TextStyle(fontSize = 11.5.sp, textAlign = TextAlign.Center),
                                            modifier = Modifier.width(58.dp).testTag("batch_roll_to_input")
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                val fromRoll = fromBn(rollFromText.trim()).toIntOrNull() ?: 1
                                                val toRoll = fromBn(rollToText.trim()).toIntOrNull() ?: Int.MAX_VALUE
                                                val lo = minOf(fromRoll, toRoll)
                                                val hi = maxOf(fromRoll, toRoll)
                                                val matched = filteredCustomStudents.filter { it.roll in lo..hi }.map { it.id }
                                                selectedIds = selectedIds + matched
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            shape = RoundedCornerShape(7.dp),
                                            modifier = Modifier.testTag("batch_apply_roll_range_btn")
                                        ) {
                                            Text("যোগ", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                        Spacer(Modifier.weight(1f))
                                        TextButton(
                                            onClick = {
                                                val visibleIds = filteredCustomStudents.map { it.id }.toSet()
                                                val allVisibleSelected = visibleIds.isNotEmpty() && visibleIds.all { it in selectedIds }
                                                selectedIds = if (allVisibleSelected) selectedIds - visibleIds else selectedIds + visibleIds
                                            },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                            modifier = Modifier.testTag("batch_toggle_visible_btn")
                                        ) {
                                            val allSel = filteredCustomStudents.isNotEmpty() && filteredCustomStudents.all { it.id in selectedIds }
                                            Text(if (allSel) "বাদ দিন" else "সবগুলো", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                        if (selectedIds.isNotEmpty()) {
                                            TextButton(
                                                onClick = { selectedIds = emptySet() },
                                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                                modifier = Modifier.testTag("batch_clear_all_btn")
                                            ) {
                                                Text("মুছুন", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = SlateOutline)

                                    LazyColumn(
                                        modifier = Modifier.heightIn(min = 130.dp, max = 230.dp).fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (filteredCustomStudents.isEmpty()) {
                                            item {
                                                Text(
                                                    "এই ফিল্টারে কোনো শিক্ষার্থী পাওয়া যায়নি",
                                                    color = SlateMuted,
                                                    fontSize = 12.5.sp,
                                                    modifier = Modifier.padding(vertical = 20.dp)
                                                )
                                            }
                                        } else {
                                            items(filteredCustomStudents, key = { it.id }) { s ->
                                                val checked = s.id in selectedIds
                                                Surface(
                                                    color = if (checked) TealSoft else SlateBg,
                                                    border = BorderStroke(1.dp, if (checked) TealPrimary else SlateOutline),
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            selectedIds = if (checked) selectedIds - s.id else selectedIds + s.id
                                                        }
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Checkbox(
                                                            checked = checked,
                                                            onCheckedChange = { isChecked ->
                                                                selectedIds = if (isChecked) selectedIds + s.id else selectedIds - s.id
                                                            }
                                                        )
                                                        Surface(
                                                            color = if (checked) TealPrimary else MaterialTheme.colorScheme.surface,
                                                            shape = RoundedCornerShape(5.dp)
                                                        ) {
                                                            Text(
                                                                bn(s.roll.toString().padStart(2, '0')),
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 11.5.sp,
                                                                color = if (checked) Color.White else TealPrimary,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                        Text(
                                                            s.name.ifBlank { "(নাম নেই)" },
                                                            fontSize = 12.5.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            color = SlateText,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        Text(
                                                            "${classNameBn(s.cls)} শ্রেণি",
                                                            fontSize = 10.5.sp,
                                                            color = SlateMuted
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            BatchReportScope.ALL -> {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        color = TealSoft.copy(alpha = 0.7f),
                                        border = BorderStroke(1.dp, TealContainer),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(Icons.Rounded.Groups, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(21.dp))
                                                Text(
                                                    "সকল শ্রেণি একইসাথে (${bn(availableClasses.size.toString())}টি শ্রেণি)",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.5.sp,
                                                    color = TealDark
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                availableClasses.forEach { c ->
                                                    val count = classCounts[c] ?: 0
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.surface,
                                                        border = BorderStroke(1.dp, TealContainer),
                                                        shape = RoundedCornerShape(7.dp)
                                                    ) {
                                                        Text(
                                                            "${classNameBn(c)}: ${bn(count.toString())} জন",
                                                            fontSize = 11.5.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = TealDark,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                "সব শ্রেণির মোট ${bn(sortedStudents.size.toString())} জন শিক্ষার্থীর রিপোর্ট কার্ড (শ্রেণি ও রোল ক্রমে) মোট ${bn((sortedStudents.size * pagesPerStudent).toString())}টি A4 পৃষ্ঠায় তৈরি হবে।",
                                                fontSize = 12.sp,
                                                color = SlateText,
                                                lineHeight = 17.sp
                                            )
                                            TextButton(
                                                onClick = {
                                                    stepTargetClass = null
                                                    scope = BatchReportScope.STEPS
                                                },
                                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                                            ) {
                                                Text("সব শ্রেণি ধাপ ও রঙ অনুযায়ী সাজিয়ে প্রিন্ট করুন →", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = TealDark)
                                            }
                                        }
                                    }

                                    if (sortedStudents.size > 60) {
                                        Surface(
                                            color = AmberBg,
                                            border = BorderStroke(1.dp, AmberBorder),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                "শিক্ষার্থী সংখ্যা বেশি (${bn(sortedStudents.size.toString())} জন) হওয়ায় PDF বা প্রিন্ট প্রিভিউ তৈরি হতে কয়েক সেকেন্ড সময় লাগতে পারে।",
                                                fontSize = 11.sp,
                                                color = AmberNotice,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Collapsible Booklet Page 3 Options
                    if (reportDesign == ReportCardDesign.BOOKLET_4PAGE) {
                        Surface(
                            color = SlateBg,
                            border = BorderStroke(1.dp, SlateOutline),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { bookletOptionsExpanded = !bookletOptionsExpanded }
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                        .testTag("batch_booklet_options_toggle"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "৩য় পৃষ্ঠার অতিরিক্ত অপশন (সর্বোচ্চ ও সারাংশ)",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SlateText,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (includeClassHighest || includeSummaryTable) {
                                        Surface(
                                            color = TealSoft,
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier.padding(end = 6.dp)
                                        ) {
                                            Text(
                                                "চালু",
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TealPrimary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = if (bookletOptionsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = if (bookletOptionsExpanded) "সংকুচিত করুন" else "বিস্তারিত",
                                        tint = SlateMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                AnimatedVisibility(visible = bookletOptionsExpanded) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 175.dp)
                                            .verticalScroll(rememberScrollState())
                                            .padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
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
                    }

                    HorizontalDivider(color = SlateOutline)

                    // Live Selection Summary Strip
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
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (targetStudents.isEmpty()) "কোনো শিক্ষার্থী নির্বাচিত নেই"
                                else "নির্বাচিত: ${bn(targetStudents.size.toString())} জন (${bn((targetStudents.size * pagesPerStudent).toString())} পৃষ্ঠা)",
                                fontSize = 12.sp,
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

                    // Dual Print & PDF Action Bar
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

    colorPickTarget?.let { target ->
        BatchStepColorPickerDialog(
            stepTitle = target.titleBn,
            currentColor = target.paperColor,
            onSelectColor = { chosen ->
                steps = steps.map { if (it.id == target.id) it.copy(paperColor = chosen) else it }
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
                    // Insert new custom step at the top so mutual exclusion prioritizes custom rules unless moved
                    listOf(savedStep) + steps
                }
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
}
