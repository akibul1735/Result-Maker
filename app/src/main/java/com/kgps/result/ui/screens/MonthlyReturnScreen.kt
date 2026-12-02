@file:OptIn(ExperimentalLayoutApi::class)

package com.kgps.result.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.MonthlyReturnImportOptions
import com.kgps.result.MonthlyReturnLocalStore
import com.kgps.result.MonthlyReturnPdfGen
import com.kgps.result.MonthlyReturnPlanner
import com.kgps.result.MonthlyReturnReport
import com.kgps.result.RETURN_MONTH_NAMES_BN
import com.kgps.result.ResolvedMonthlyReturn
import com.kgps.result.SavedMonthlyReturnSummary
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.bn
import com.kgps.result.pad2Bn
import com.kgps.result.returnMonthNameBn
import com.kgps.result.ui.theme.EmeraldGrade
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun MonthlyReturnScreen(
    students: List<Student>,
    settings: Settings,
    onExportPdf: (resolved: ResolvedMonthlyReturn, fileName: String) -> Unit,
    onPrint: (resolved: ResolvedMonthlyReturn, jobName: String) -> Unit,
    onShowMessage: (String) -> Unit = {},
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current

    var activeYm by remember { mutableStateOf(MonthlyReturnLocalStore.loadActiveYearMonth(ctx)) }
    var report by remember {
        mutableStateOf(
            MonthlyReturnLocalStore.loadOrInitializeMonth(ctx, activeYm.first, activeYm.second, settings)
        )
    }
    var savedMonths by remember { mutableStateOf(MonthlyReturnLocalStore.listSavedMonths(ctx)) }
    var earlierMonths by remember {
        mutableStateOf(MonthlyReturnLocalStore.loadSameYearEarlierMonths(ctx, activeYm.first, activeYm.second))
    }

    val resolved = remember(report, earlierMonths) {
        MonthlyReturnPlanner.resolve(report, earlierMonths)
    }

    var activeTab by remember { mutableIntStateOf(0) } // 0 = তথ্য এন্ট্রি, 1 = PDF প্রিভিউ
    var activeGroup by remember { mutableStateOf<MonthlyReturnGroupId?>(null) }
    var showAllGroupsExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showMonthManagerDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var previewPageIdx by remember { mutableIntStateOf(0) }
    var showFullscreenPreview by remember { mutableStateOf(false) }

    fun updateReport(next: MonthlyReturnReport) {
        val stamped = next.copy(updatedAtMs = System.currentTimeMillis())
        report = stamped
        MonthlyReturnLocalStore.saveMonth(ctx, stamped)
        savedMonths = MonthlyReturnLocalStore.listSavedMonths(ctx)
    }

    fun switchMonth(targetYear: Int, targetMonth: Int, copyCurrentBaseline: Boolean = true) {
        MonthlyReturnLocalStore.saveActiveYearMonth(ctx, targetYear, targetMonth)
        activeYm = targetYear to targetMonth
        val loaded = MonthlyReturnLocalStore.loadOrNull(ctx, targetYear, targetMonth)
            ?: if (copyCurrentBaseline) {
                MonthlyReturnLocalStore.createMonthFromExisting(
                    targetYear = targetYear,
                    targetMonth = targetMonth,
                    source = report,
                    keepMonthlyCounts = true
                ).also { MonthlyReturnLocalStore.saveMonth(ctx, it) }
            } else {
                MonthlyReturnLocalStore.loadOrInitializeMonth(ctx, targetYear, targetMonth, settings)
            }
        report = loaded
        earlierMonths = MonthlyReturnLocalStore.loadSameYearEarlierMonths(ctx, targetYear, targetMonth)
        savedMonths = MonthlyReturnLocalStore.listSavedMonths(ctx)
    }

    BackHandler(enabled = showFullscreenPreview || activeGroup != null) {
        when {
            showFullscreenPreview -> showFullscreenPreview = false
            activeGroup != null -> activeGroup = null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SlateBg)
    ) {
        // Top Utility Bar: Month Picker + App Importer + PDF Quick Actions
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { showMonthManagerDialog = true },
                        color = TealSoft,
                        border = BorderStroke(1.dp, TealContainer),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 44.dp)
                            .testTag("monthly_return_month_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = report.monthTitleBn,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = TealDark,
                                    maxLines = 1
                                )
                                Text(
                                    text = "সংরক্ষিত ${bn(savedMonths.size.toString())} মাস · ট্যাপ করে পরিবর্তন",
                                    fontSize = 10.sp,
                                    color = SlateMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { showImportDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 44.dp)
                            .testTag("monthly_return_import_btn")
                    ) {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("অ্যাপ থেকে আনুন", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Mode Switcher: তথ্য ও গ্রুপ vs PDF প্রিভিউ ও প্রিন্ট
                Surface(
                    color = SlateSurfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            0 to "তথ্য ও গ্রুপ (${bn(MonthlyReturnGroupId.entries.size.toString())})",
                            1 to "PDF প্রিভিউ ও প্রিন্ট"
                        ).forEach { (idx, lbl) ->
                            val sel = activeTab == idx
                            Surface(
                                onClick = {
                                    activeTab = idx
                                    if (idx == 1) activeGroup = null
                                },
                                color = if (sel) Color.White else Color.Transparent,
                                shadowElevation = if (sel) 1.dp else 0.dp,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 38.dp)
                                    .testTag("monthly_return_tab_$idx")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 6.dp)) {
                                    Text(
                                        text = lbl,
                                        fontSize = 12.sp,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (sel) TealDark else SlateMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (activeTab == 0) {
            val currentGroup = activeGroup
            if (currentGroup != null) {
                // Focused Group Detail Screen
                val groups = MonthlyReturnGroupId.entries
                val currentIdx = groups.indexOf(currentGroup)
                Surface(
                    color = TealSoft.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, TealContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = { activeGroup = null },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "সব গ্রুপ", tint = TealDark)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(currentGroup.titleBn, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TealDark)
                            Text(currentGroup.subtitleHint, fontSize = 10.5.sp, color = SlateMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (currentIdx > 0) {
                            TextButton(onClick = { activeGroup = groups[currentIdx - 1] }) {
                                Text("আগের", fontSize = 11.5.sp)
                            }
                        }
                        if (currentIdx < groups.lastIndex) {
                            TextButton(onClick = { activeGroup = groups[currentIdx + 1] }) {
                                Text("পরের", fontSize = 11.5.sp)
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = currentGroup.name) {
                        RenderReturnGroupEditor(
                            group = currentGroup,
                            resolved = resolved,
                            onUpdateReport = ::updateReport
                        )
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            } else {
                // Grouped Directory Hub (or "All" view)
                val filteredGroups = remember(searchQuery) {
                    val q = searchQuery.trim().lowercase()
                    if (q.isEmpty()) MonthlyReturnGroupId.entries
                    else MonthlyReturnGroupId.entries.filter {
                        it.titleBn.lowercase().contains(q) ||
                            it.subtitleHint.lowercase().contains(q) ||
                            it.keywords.lowercase().contains(q)
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    item(key = "isolation_banner") {
                        Surface(
                            color = TealSoft,
                            border = BorderStroke(1.dp, TealContainer),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldGrade, modifier = Modifier.size(16.dp))
                                Text(
                                    "এখানে সম্পাদনা করলে অ্যাপের মূল শিক্ষার্থী বা সেটিংস বদলাবে না। চাইলে 'অ্যাপ থেকে আনুন' দিয়ে তথ্য আনতে পারবেন।",
                                    fontSize = 11.sp,
                                    color = TealDark
                                )
                            }
                        }
                    }

                    item(key = "search_and_all_toggle") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                placeholder = { Text("গ্রুপ বা বিষয় খুঁজুন...", fontSize = 12.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(11.dp),
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = showAllGroupsExpanded,
                                onClick = { showAllGroupsExpanded = !showAllGroupsExpanded },
                                leadingIcon = {
                                    Icon(
                                        if (showAllGroupsExpanded) Icons.Rounded.ViewList else Icons.Rounded.ViewAgenda,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("সব (All)", fontSize = 11.5.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TealContainer,
                                    selectedLabelColor = TealDark
                                ),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }
                    }

                    if (!showAllGroupsExpanded) {
                        items(filteredGroups, key = { it.name }) { group ->
                            ReturnGroupTileCard(
                                group = group,
                                resolved = resolved,
                                onClick = { activeGroup = group }
                            )
                        }
                    } else {
                        filteredGroups.forEach { group ->
                            item(key = "hdr_${group.name}") {
                                Surface(
                                    color = group.tint.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(group.icon, contentDescription = null, tint = group.tint, modifier = Modifier.size(18.dp))
                                        Text(group.titleBn, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = group.tint)
                                    }
                                }
                            }
                            item(key = "body_${group.name}") {
                                RenderReturnGroupEditor(
                                    group = group,
                                    resolved = resolved,
                                    onUpdateReport = ::updateReport
                                )
                            }
                        }
                    }

                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        } else {
            // PDF Preview & Export/Print Tab
            MonthlyReturnPdfPreviewTab(
                resolved = resolved,
                previewPageIdx = previewPageIdx,
                onSelectPage = { previewPageIdx = it },
                onOpenFullscreen = { showFullscreenPreview = true },
                onPrint = {
                    onPrint(resolved, "Monthly_Return_${report.monthKey}")
                },
                onExportPdf = {
                    onExportPdf(resolved, "Monthly_Return_${report.monthKey}.pdf")
                }
            )
        }
    }

    if (showMonthManagerDialog) {
        MonthlyReturnMonthManagerDialog(
            currentYear = report.year,
            currentMonth = report.month,
            savedMonths = savedMonths,
            onSwitchMonth = { y, m, copyCurrent ->
                switchMonth(y, m, copyCurrent)
                showMonthManagerDialog = false
                onShowMessage("${returnMonthNameBn(m)}/ ${bn(y.toString())} খোলা হয়েছে")
            },
            onDeleteMonth = { y, m ->
                MonthlyReturnLocalStore.deleteMonth(ctx, y, m)
                savedMonths = MonthlyReturnLocalStore.listSavedMonths(ctx)
                if (y == report.year && m == report.month) {
                    val fresh = MonthlyReturnLocalStore.loadOrInitializeMonth(ctx, y, m, settings)
                    report = fresh
                    savedMonths = MonthlyReturnLocalStore.listSavedMonths(ctx)
                }
                onShowMessage("সংরক্ষিত মাস মুছে ফেলা হয়েছে")
            },
            onDismiss = { showMonthManagerDialog = false }
        )
    }

    if (showImportDialog) {
        MonthlyReturnAppImportDialog(
            studentCount = students.size,
            teacherCount = settings.teachers.count { it.value.isNotBlank() },
            schoolName = settings.school,
            onConfirmImport = { opts ->
                val updated = MonthlyReturnPlanner.importFromAppReadOnly(
                    current = report,
                    settings = settings,
                    students = students,
                    options = opts
                )
                updateReport(updated)
                showImportDialog = false
                onShowMessage("অ্যাপ থেকে নির্বাচিত তথ্য রিটার্নে আনা হয়েছে (মূল ডেটা অপরিবর্তিত)")
            },
            onDismiss = { showImportDialog = false }
        )
    }

    if (showFullscreenPreview) {
        MonthlyReturnFullscreenPreviewDialog(
            resolved = resolved,
            initialPageIdx = previewPageIdx,
            onDismiss = { showFullscreenPreview = false }
        )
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
        MonthlyReturnGroupId.STUDENTS_ATTENDANCE -> StudentsAndAttendanceGroupEditor(resolved, onUpdateReport)
        MonthlyReturnGroupId.SCHOOL_PROFILE -> SchoolProfileGroupEditor(resolved, onUpdateReport)
        MonthlyReturnGroupId.OFFICERS_INSPECTION -> OfficersInspectionGroupEditor(resolved, onUpdateReport)
        MonthlyReturnGroupId.SCHOOL_FACILITIES -> SchoolFacilitiesGroupEditor(resolved, onUpdateReport)
        MonthlyReturnGroupId.LAND_TREE_TUBEWELL -> LandTreeTubewellGroupEditor(resolved, onUpdateReport)
        MonthlyReturnGroupId.SURVEY_INFO -> SurveyInfoGroupEditor(resolved, onUpdateReport)
        MonthlyReturnGroupId.DROPOUT_INFO -> DropoutInfoGroupEditor(resolved, onUpdateReport)
        MonthlyReturnGroupId.READING_FLUENCY -> ReadingFluencyGroupEditor(resolved, onUpdateReport)
        MonthlyReturnGroupId.LAST_FINAL_EXAM -> LastFinalExamGroupEditor(resolved, onUpdateReport)
        MonthlyReturnGroupId.BASELINE_SURVEY -> BaselineSurveyGroupEditor(resolved, onUpdateReport)
        MonthlyReturnGroupId.MISC_SETTINGS -> MiscAndPdfSettingsGroupEditor(resolved, onUpdateReport)
    }
}

@Composable
private fun MonthlyReturnPdfPreviewTab(
    resolved: ResolvedMonthlyReturn,
    previewPageIdx: Int,
    onSelectPage: (Int) -> Unit,
    onOpenFullscreen: () -> Unit,
    onPrint: () -> Unit,
    onExportPdf: () -> Unit
) {
    val ctx = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var rendering by remember { mutableStateOf(true) }

    LaunchedEffect(resolved, previewPageIdx) {
        rendering = true
        val bmp = withContext(Dispatchers.Default) {
            MonthlyReturnPdfGen.renderPageBitmap(ctx, resolved, previewPageIdx, scale = 1.9f)
        }
        bitmap = bmp
        rendering = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = previewPageIdx == 0,
                onClick = { onSelectPage(0) },
                label = { Text("পৃষ্ঠা ১ (মূল রিটার্ন)", fontSize = 12.sp) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = TealContainer, selectedLabelColor = TealDark),
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 42.dp)
            )
            FilterChip(
                selected = previewPageIdx == 1,
                onClick = { onSelectPage(1) },
                label = { Text("পৃষ্ঠা ২ (হাজিরা ও ফলাফল)", fontSize = 12.sp) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = TealContainer, selectedLabelColor = TealDark),
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 42.dp)
            )
            IconButton(
                onClick = onOpenFullscreen,
                modifier = Modifier.size(44.dp)
            ) {
                Icon(Icons.Rounded.Fullscreen, contentDescription = "পূর্ণ স্ক্রিন জুম", tint = TealPrimary)
            }
        }

        Surface(
            color = Color.White,
            border = BorderStroke(1.dp, SlateOutline),
            shape = RoundedCornerShape(12.dp),
            shadowElevation = 2.dp,
            onClick = onOpenFullscreen,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val bmp = bitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "মাসিক রিটার্ন পৃষ্ঠা ${previewPageIdx + 1}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(MonthlyReturnPdfGen.PAGE_W.toFloat() / MonthlyReturnPdfGen.PAGE_H.toFloat())
                            .padding(6.dp)
                    )
                }
                if (rendering) {
                    CircularProgressIndicator(color = TealPrimary)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onPrint,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("monthly_return_print_btn")
            ) {
                Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("প্রিন্ট", fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onExportPdf,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1.3f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("monthly_return_export_pdf_btn")
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("PDF ডাউনলোড (Legal)", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun MonthlyReturnFullscreenPreviewDialog(
    resolved: ResolvedMonthlyReturn,
    initialPageIdx: Int,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    var pageIdx by remember { mutableIntStateOf(initialPageIdx) }
    var bmp by remember { mutableStateOf<Bitmap?>(null) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(resolved, pageIdx) {
        scale = 1f
        offsetX = 0f
        offsetY = 0f
        bmp = withContext(Dispatchers.Default) {
            MonthlyReturnPdfGen.renderPageBitmap(ctx, resolved, pageIdx, scale = 2.4f)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color(0xFF0F172A),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0 to "পৃষ্ঠা ১", 1 to "পৃষ্ঠা ২").forEach { (idx, lbl) ->
                            FilterChip(
                                selected = pageIdx == idx,
                                onClick = { pageIdx = idx },
                                label = { Text(lbl, fontSize = 12.sp) }
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ", tint = Color.White)
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clipToBounds()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 4.5f)
                                scale = nextScale
                                if (nextScale > 1f) {
                                    offsetX += pan.x
                                    offsetY += pan.y
                                } else {
                                    offsetX = 0f
                                    offsetY = 0f
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val b = bmp
                    if (b != null) {
                        Image(
                            bitmap = b.asImageBitmap(),
                            contentDescription = "পূর্ণ স্ক্রিন রিটার্ন",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offsetX,
                                    translationY = offsetY
                                )
                        )
                    } else {
                        CircularProgressIndicator(color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyReturnMonthManagerDialog(
    currentYear: Int,
    currentMonth: Int,
    savedMonths: List<SavedMonthlyReturnSummary>,
    onSwitchMonth: (year: Int, month: Int, copyCurrentBaseline: Boolean) -> Unit,
    onDeleteMonth: (year: Int, month: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var pickYear by remember { mutableIntStateOf(currentYear) }
    var pickMonth by remember { mutableIntStateOf(currentMonth) }
    var copyFromCurrent by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("মাস নির্বাচন ও সংরক্ষিত রিটার্ন", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("নতুন বা কাঙ্ক্ষিত মাস বেছে নিন:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    (2024..2028).forEach { y ->
                        FilterChip(
                            selected = pickYear == y,
                            onClick = { pickYear = y },
                            label = { Text(bn(y.toString()), fontSize = 11.5.sp) }
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    RETURN_MONTH_NAMES_BN.forEachIndexed { idx, name ->
                        val m = idx + 1
                        FilterChip(
                            selected = pickMonth == m,
                            onClick = { pickMonth = m },
                            label = { Text(name, fontSize = 11.sp) }
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = copyFromCurrent, onCheckedChange = { copyFromCurrent = it })
                    Text("নতুন মাস হলে বর্তমান মাসের স্থায়ী ও স্কুল তথ্য কপি করবে", fontSize = 11.5.sp, color = SlateMuted)
                }

                if (savedMonths.isNotEmpty()) {
                    HorizontalDivider(color = SlateOutline)
                    Text("ইতিমধ্যে সংরক্ষিত মাসসমূহ:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                    Box(modifier = Modifier.fillMaxWidth().height(145.dp)) {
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
                                                fontSize = 12.5.sp,
                                                color = if (isCur) TealDark else SlateText
                                            )
                                            Text(
                                                "শিক্ষক ${pad2Bn(item.teacherCount)} · শিক্ষার্থী ${bn(item.totalStudents.toString())}",
                                                fontSize = 10.5.sp,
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
private fun MonthlyReturnAppImportDialog(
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
        title = { Text("অ্যাপ থেকে তথ্য আনুন", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "এটি একমুখী (Read-Only) আমদানি। এখানে আনলেও বা পরিবর্তন করলেও মূল অ্যাপের কোনো ডেটা বদলাবে না।",
                    fontSize = 11.5.sp,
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
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = checked, onCheckedChange = onCheckedChange)
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, color = SlateText)
                Text(subtitle, fontSize = 10.5.sp, color = SlateMuted)
            }
        }
    }
}
