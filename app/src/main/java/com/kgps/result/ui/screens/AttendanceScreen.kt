@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.AttendanceBucketDef
import com.kgps.result.AttendanceClassMonthlySummary
import com.kgps.result.AttendanceEngine
import com.kgps.result.AttendanceEntryMode
import com.kgps.result.AttendanceLocalStore
import com.kgps.result.AttendanceMonthReportSummary
import com.kgps.result.AttendancePdfPayload
import com.kgps.result.DailyClassAttendanceRecord
import com.kgps.result.MonthlyAttendanceFile
import com.kgps.result.MonthlyReturnLocalStore
import com.kgps.result.PrePrimaryAgeTier
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.StudentGender
import com.kgps.result.StudentProfileHelper
import com.kgps.result.bn
import com.kgps.result.daysInGregorianMonth
import com.kgps.result.fromBn
import com.kgps.result.prePrimaryClassIdFor
import com.kgps.result.returnIsoDateKey
import com.kgps.result.returnMonthNameBn
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.AppThemeState
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import com.kgps.result.ui.theme.appFilterChipBorder
import com.kgps.result.ui.theme.appFilterChipColors
import kotlinx.coroutines.launch
import java.util.Calendar

private val ATTENDANCE_TAB_TITLES = listOf(
    "দৈনিক মোট",
    "মাসিক রিপোর্ট",
    "শিক্ষার্থীভিত্তিক"
)

@Composable
fun AttendanceScreen(
    students: List<Student>,
    settings: Settings,
    onUpsertStudent: (Student) -> Unit,
    onExportPdf: (payload: AttendancePdfPayload, fileName: String) -> Unit,
    onPrintPdf: (payload: AttendancePdfPayload, jobName: String) -> Unit,
    onEmailPdf: (payload: AttendancePdfPayload, fileName: String) -> Unit = { _, _ -> },
    onOpenMonthlyReturn: () -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    // 0 = দৈনিক মোট (Left), 1 = মাসিক রিপোর্ট (Middle/Default), 2 = শিক্ষার্থীভিত্তিক (Right)
    val pagerState = rememberPagerState(initialPage = 1) { 3 }

    var activeDateIso by remember { mutableStateOf(AttendanceLocalStore.loadActiveDateIso(ctx)) }
    val activeDateTriple = remember(activeDateIso) {
        AttendanceEngine.parseIsoDate(activeDateIso) ?: run {
            val cal = Calendar.getInstance()
            Triple(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
        }
    }
    var activeYear by remember { mutableIntStateOf(activeDateTriple.first) }
    var activeMonth by remember { mutableIntStateOf(activeDateTriple.second) }

    var monthFile by remember(activeYear, activeMonth) {
        mutableStateOf(AttendanceLocalStore.loadMonth(ctx, activeYear, activeMonth))
    }

    val buckets = remember(settings) { AttendanceEngine.bucketsFor(settings) }
    var selectedBucketId by rememberSaveable { mutableStateOf(buckets.firstOrNull()?.id ?: "pre4") }
    val selectedBucket = remember(buckets, selectedBucketId) {
        buckets.firstOrNull { it.id == selectedBucketId } ?: buckets.first()
    }

    val summary = remember(activeYear, activeMonth, monthFile, students, settings) {
        AttendanceEngine.resolveMonthlySummary(
            year = activeYear,
            month = activeMonth,
            monthFile = monthFile,
            students = students,
            settings = settings
        )
    }

    var showDrilldownDialog by remember { mutableStateOf(false) }
    var drilldownBucketId by remember { mutableStateOf<String?>(null) }
    var showDatePickerDialog by remember { mutableStateOf(false) }
    var showPdfPreviewDialog by remember { mutableStateOf(false) }
    var showSyncConfirmDialog by remember { mutableStateOf(false) }
    var showSummaryEntryDialog by remember { mutableStateOf(false) }
    var summaryEntryInitialBucketId by remember { mutableStateOf(selectedBucket.id) }

    fun selectYearMonth(newY: Int, newM: Int) {
        val clampedY = newY.coerceIn(2020, 2050)
        val clampedM = newM.coerceIn(1, 12)
        activeYear = clampedY
        activeMonth = clampedM
        AttendanceLocalStore.saveActiveYearMonth(ctx, clampedY, clampedM)
        val maxDay = daysInGregorianMonth(clampedY, clampedM)
        val nextDay = activeDateTriple.third.coerceIn(1, maxDay)
        val nextIso = returnIsoDateKey(clampedY, clampedM, nextDay)
        activeDateIso = nextIso
        AttendanceLocalStore.saveActiveDateIso(ctx, nextIso)
        monthFile = AttendanceLocalStore.loadMonth(ctx, clampedY, clampedM)
    }

    fun selectIsoDate(newIso: String) {
        val parsed = AttendanceEngine.parseIsoDate(newIso) ?: return
        activeDateIso = newIso
        AttendanceLocalStore.saveActiveDateIso(ctx, newIso)
        if (parsed.first != activeYear || parsed.second != activeMonth) {
            activeYear = parsed.first
            activeMonth = parsed.second
            AttendanceLocalStore.saveActiveYearMonth(ctx, activeYear, activeMonth)
            monthFile = AttendanceLocalStore.loadMonth(ctx, activeYear, activeMonth)
        }
    }

    fun shiftDay(deltaDays: Int) {
        val cal = Calendar.getInstance().apply {
            set(activeDateTriple.first, activeDateTriple.second - 1, activeDateTriple.third)
            add(Calendar.DAY_OF_MONTH, deltaDays)
        }
        val nextIso = returnIsoDateKey(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
        selectIsoDate(nextIso)
    }

    fun shiftMonth(deltaMonths: Int) {
        val totalMonths = activeYear * 12 + (activeMonth - 1) + deltaMonths
        val ny = (totalMonths / 12).coerceIn(2020, 2050)
        val nm = (totalMonths % 12) + 1
        selectYearMonth(ny, nm)
    }

    fun selectTodayDate() {
        val cal = Calendar.getInstance()
        selectIsoDate(
            returnIsoDateKey(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
            )
        )
    }

    fun executeVerifiedSyncToMonthlyReturn() {
        val existingReturn = MonthlyReturnLocalStore.loadOrInitializeMonth(ctx, activeYear, activeMonth, settings)
        val synced = AttendanceEngine.syncSummaryToMonthlyReturn(
            report = existingReturn,
            summary = summary,
            students = students,
            settings = settings
        )
        MonthlyReturnLocalStore.saveMonth(ctx, synced)
        onShowMessage("${summary.monthTitleBn}-এর হাজিরা তথ্য মাসিক রিটার্নে সিঙ্ক হয়েছে")
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SlateBg),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Compact Modern Top Bar (PDF & Biometric Monthly Return Sync stay here)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("attendance_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "ফিরে যান",
                            tint = SlateText
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "হাজিরা",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = SlateText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${summary.monthTitleBn} • ${settings.school.ifBlank { "বিদ্যালয়" }}",
                            fontSize = 11.sp,
                            color = SlateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Biometric Monthly Return Sync Button
                    Surface(
                        color = IndigoSoft,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showSyncConfirmDialog = true }
                            .testTag("attendance_top_sync_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = "মাসিক রিটার্নে সিঙ্ক",
                                tint = IndigoOffice,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "সিঙ্ক",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = IndigoOffice
                            )
                        }
                    }

                    Spacer(Modifier.width(4.dp))

                    // B&W Official PDF Preview Button
                    IconButton(
                        onClick = { showPdfPreviewDialog = true },
                        modifier = Modifier.testTag("attendance_top_pdf_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = "অফিশিয়াল সাদা-কালো PDF প্রিভিউ",
                            tint = SlateText
                        )
                    }
                }

                // Compact Modern 3-Tab Segmented Bar synced with HorizontalPager
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp)
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SlateBg)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    ATTENDANCE_TAB_TITLES.forEachIndexed { idx, label ->
                        val isSelected = pagerState.currentPage == idx
                        Surface(
                            color = if (isSelected) TealPrimary else Color.Transparent,
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(9.dp))
                                .clickable {
                                    scope.launch { pagerState.animateScrollToPage(idx) }
                                }
                                .testTag("attendance_tab_$idx")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else SlateMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }

        // Swipeable 3-Page Content
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                when (page) {
                    0 -> AttendanceDailyTotalDashboardTab(
                        dateIso = activeDateIso,
                        monthFile = monthFile,
                        buckets = buckets,
                        students = students,
                        settings = settings,
                        onPrevDay = { shiftDay(-1) },
                        onNextDay = { shiftDay(1) },
                        onSelectToday = { selectTodayDate() },
                        onOpenCalendar = { showDatePickerDialog = true },
                        onSelectDate = { selectIsoDate(it) },
                        onOpenSummaryModal = { bucketId ->
                            summaryEntryInitialBucketId = bucketId ?: buckets.firstOrNull()?.id ?: "pre4"
                            showSummaryEntryDialog = true
                        },
                        onDeleteDayBucket = { dIso, bId ->
                            AttendanceLocalStore.deleteDailyRecord(ctx, dIso, bId)?.let { updated ->
                                monthFile = updated
                            }
                            onShowMessage("হাজিরা এন্ট্রি মুছে ফেলা হয়েছে")
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp)
                    )

                    1 -> AttendanceMonthlyReportTab(
                        summary = summary,
                        onPrevMonth = { shiftMonth(-1) },
                        onNextMonth = { shiftMonth(1) },
                        onOpenDrilldown = { bucketId ->
                            drilldownBucketId = bucketId
                            showDrilldownDialog = true
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp)
                    )

                    else -> AttendanceStudentWiseTab(
                        dateIso = activeDateIso,
                        monthFile = monthFile,
                        buckets = buckets,
                        selectedBucket = selectedBucket,
                        students = students,
                        settings = settings,
                        onSelectBucket = { selectedBucketId = it },
                        onPrevDay = { shiftDay(-1) },
                        onNextDay = { shiftDay(1) },
                        onOpenCalendar = { showDatePickerDialog = true },
                        onSaveRecord = { rec ->
                            monthFile = AttendanceLocalStore.saveDailyRecord(ctx, rec)
                            val dayStr = AttendanceEngine.parseIsoDate(rec.dateIso)?.let { bn(it.third.toString()) } ?: ""
                            onShowMessage("${selectedBucket.shortBn} শ্রেণির $dayStr তারিখের হাজিরা সংরক্ষিত হয়েছে")
                        },
                        onUpsertStudent = onUpsertStudent,
                        onShowMessage = onShowMessage,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp)
                    )
                }
            }
        }
    }

    if (showSummaryEntryDialog) {
        AttendanceSummaryEntryDialog(
            dateIso = activeDateIso,
            monthFile = monthFile,
            buckets = buckets,
            initialBucketId = summaryEntryInitialBucketId,
            students = students,
            settings = settings,
            onOpenDatePicker = { showDatePickerDialog = true },
            onSaveRecord = { rec ->
                monthFile = AttendanceLocalStore.saveDailyRecord(ctx, rec)
                val bLabel = buckets.firstOrNull { it.id == rec.bucketId }?.shortBn ?: ""
                onShowMessage("$bLabel শ্রেণির মোট উপস্থিতি (${bn(rec.totalPresentInput.toString())}) সেভ হয়েছে")
            },
            onDismiss = { showSummaryEntryDialog = false }
        )
    }

    if (showSyncConfirmDialog) {
        AttendanceMonthlyReturnSyncConfirmDialog(
            summary = summary,
            onOpenMonthlyReturn = onOpenMonthlyReturn,
            onDismiss = { showSyncConfirmDialog = false },
            onConfirmedSync = {
                executeVerifiedSyncToMonthlyReturn()
            }
        )
    }

    if (showDrilldownDialog) {
        AttendanceDrilldownDialog(
            summary = summary,
            initialBucketId = drilldownBucketId,
            onJumpToEdit = { dIso, bId ->
                selectIsoDate(dIso)
                if (bId != null) {
                    selectedBucketId = bId
                }
                scope.launch { pagerState.animateScrollToPage(2) }
            },
            onDeleteRecord = { dIso, bId ->
                AttendanceLocalStore.deleteDailyRecord(ctx, dIso, bId)?.let { updated ->
                    monthFile = updated
                }
                onShowMessage("হাজিরা এন্ট্রি মুছে ফেলা হয়েছে")
            },
            onDismiss = { showDrilldownDialog = false }
        )
    }

    if (showDatePickerDialog) {
        AttendanceDatePickerDialog(
            selectedDateIso = activeDateIso,
            monthFile = monthFile,
            onSelectDate = { selectIsoDate(it) },
            onDismiss = { showDatePickerDialog = false }
        )
    }

    if (showPdfPreviewDialog) {
        AttendancePdfPreviewDialog(
            summary = summary,
            settings = settings,
            students = students,
            onExportPdf = onExportPdf,
            onPrintPdf = onPrintPdf,
            onEmailPdf = onEmailPdf,
            onDismiss = { showPdfPreviewDialog = false }
        )
    }
}

/* ============================================================================
 * TAB 0 (LEFT): দৈনিক মোট (Daily Total Dashboard + Bottom Add Button)
 * ============================================================================ */

@Composable
private fun AttendanceDailyTotalDashboardTab(
    dateIso: String,
    monthFile: MonthlyAttendanceFile,
    buckets: List<AttendanceBucketDef>,
    students: List<Student>,
    settings: Settings,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onSelectToday: () -> Unit,
    onOpenCalendar: () -> Unit,
    onSelectDate: (String) -> Unit,
    onOpenSummaryModal: (bucketId: String?) -> Unit,
    onDeleteDayBucket: (dateIso: String, bucketId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val parsed = AttendanceEngine.parseIsoDate(dateIso) ?: Triple(monthFile.year, monthFile.month, 1)
    val dateTitleBn = "${bn(parsed.third.toString())} ${returnMonthNameBn(parsed.second)}, ${bn(parsed.first.toString())}"
    val weekdayBn = AttendanceEngine.weekdayShortBn(parsed.first, parsed.second, parsed.third)

    val dayRecords = monthFile.records[dateIso].orEmpty()
    val savedDatesInMonth = remember(monthFile) {
        monthFile.records.filterValues { it.isNotEmpty() }.keys.sorted()
    }

    var pendingDeleteBucket by remember { mutableStateOf<AttendanceBucketDef?>(null) }

    data class DailyBucketCardModel(
        val bucket: AttendanceBucketDef,
        val record: DailyClassAttendanceRecord?,
        val enrolledBoys: Int,
        val enrolledGirls: Int,
        val presentBoys: Int,
        val presentGirls: Int
    ) {
        val enrolledTotal: Int get() = enrolledBoys + enrolledGirls
        val presentTotal: Int get() = presentBoys + presentGirls
        val ratePct: Double
            get() = if (enrolledTotal > 0 && record != null) {
                ((presentTotal.toDouble() / enrolledTotal.toDouble()) * 100.0).coerceIn(0.0, 100.0)
            } else 0.0
    }

    val dailyCards = remember(buckets, dayRecords, students, settings) {
        buckets.map { b ->
            val rec = dayRecords[b.id]
            val bucketStudents = AttendanceEngine.studentsForBucket(b, students, settings)
            val rosterSplit = AttendanceEngine.splitBoysGirls(bucketStudents, settings)
            val effBoys = if (rosterSplit.boys > 0) rosterSplit.boys else (rec?.enrolledBoysOverride ?: 0)
            val effGirls = if (rosterSplit.girls > 0) rosterSplit.girls else (rec?.enrolledGirlsOverride ?: 0)
            val presentCounts = AttendanceEngine.resolveRecordPresentCounts(rec, bucketStudents, settings)
            DailyBucketCardModel(
                bucket = b,
                record = rec,
                enrolledBoys = effBoys,
                enrolledGirls = effGirls,
                presentBoys = presentCounts.boys,
                presentGirls = presentCounts.girls
            )
        }
    }

    val enteredClassCount = dailyCards.count { it.record != null }
    val dayEnrolledBoys = dailyCards.sumOf { it.enrolledBoys }
    val dayEnrolledGirls = dailyCards.sumOf { it.enrolledGirls }
    val dayEnrolledTotal = dayEnrolledBoys + dayEnrolledGirls
    val dayPresentBoys = dailyCards.sumOf { it.presentBoys }
    val dayPresentGirls = dailyCards.sumOf { it.presentGirls }
    val dayPresentTotal = dayPresentBoys + dayPresentGirls
    val dayRatePct = if (dayEnrolledTotal > 0 && enteredClassCount > 0) {
        ((dayPresentTotal.toDouble() / dayEnrolledTotal.toDouble()) * 100.0).coerceIn(0.0, 100.0)
    } else 0.0

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Compact Date Selector + Day Navigator Bar
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, SlateOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onPrevDay,
                                modifier = Modifier.testTag("attendance_daily_prev_day_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "আগের দিন",
                                    tint = SlateText
                                )
                            }
                            Surface(
                                color = TealSoft,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onOpenCalendar)
                                    .testTag("attendance_daily_calendar_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        tint = TealPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "$dateTitleBn ($weekdayBn)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = SlateText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(
                                onClick = onNextDay,
                                modifier = Modifier.testTag("attendance_daily_next_day_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "পরের দিন",
                                    tint = SlateText
                                )
                            }
                            TextButton(
                                onClick = onSelectToday,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("attendance_daily_today_btn")
                            ) {
                                Text("আজ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (savedDatesInMonth.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                savedDatesInMonth.forEach { dIso ->
                                    val dNum = AttendanceEngine.parseIsoDate(dIso)?.third ?: return@forEach
                                    val sel = dIso == dateIso
                                    FilterChip(
                                        selected = sel,
                                        onClick = { onSelectDate(dIso) },
                                        label = { Text("${bn(dNum.toString())} তাং", fontSize = 11.sp) },
                                        colors = appFilterChipColors(),
                                        border = appFilterChipBorder(selected = sel)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Compact Daily School Total Strip
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(TealSoft.copy(alpha = 0.65f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "দৈনিক মোট উপস্থিতি",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TealDark
                                )
                                Text(
                                    text = "এন্ট্রি: ${bn(enteredClassCount.toString())}/${bn(buckets.size.toString())} শ্রেণি • ছাত্র ${bn(dayPresentBoys.toString())}, ছাত্রী ${bn(dayPresentGirls.toString())}",
                                    fontSize = 11.5.sp,
                                    color = SlateText
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, EmeraldGrade.copy(alpha = 0.35f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Text(
                                        text = "${bn(dayPresentTotal.toString())}/${bn(dayEnrolledTotal.toString())}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        color = SlateText
                                    )
                                    Text(
                                        text = AttendanceEngine.formatPercentBn(dayRatePct),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        color = EmeraldGrade
                                    )
                                }
                            }
                        }

                        LinearProgressIndicator(
                            progress = { (dayRatePct / 100.0).toFloat().coerceIn(0f, 1f) },
                            color = TealPrimary,
                            trackColor = SlateOutline.copy(alpha = 0.4f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }

            // Class-wise Compact Dashboard List (tap any card to edit in Add Attendance modal)
            items(dailyCards, key = { it.bucket.id }) { cardItem ->
                val isEntered = cardItem.record != null
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isEntered) EmeraldGrade.copy(alpha = 0.45f) else SlateOutline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenSummaryModal(cardItem.bucket.id) }
                        .testTag("attendance_daily_class_card_${cardItem.bucket.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Left Status Dot / Check
                        Surface(
                            color = if (isEntered) EmeraldSoft else SlateBg,
                            shape = CircleShape,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isEntered) Icons.Rounded.CheckCircle else Icons.Rounded.Edit,
                                    contentDescription = if (isEntered) "এন্ট্রি সম্পন্ন" else "এন্ট্রি করুন",
                                    tint = if (isEntered) EmeraldGrade else SlateMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = cardItem.bucket.labelBn,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = SlateText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (cardItem.record != null) {
                                    Surface(
                                        color = TealSoft,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = cardItem.record.mode.shortBn,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TealDark,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (isEntered) {
                                    "ছাত্র ${bn(cardItem.presentBoys.toString())}/${bn(cardItem.enrolledBoys.toString())} • ছাত্রী ${bn(cardItem.presentGirls.toString())}/${bn(cardItem.enrolledGirls.toString())}"
                                } else {
                                    "ভর্তি: ${bn(cardItem.enrolledTotal.toString())} জন (ট্যাপ করে এন্ট্রি করুন)"
                                },
                                fontSize = 11.5.sp,
                                color = SlateMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (isEntered) {
                                    "${bn(cardItem.presentTotal.toString())}/${bn(cardItem.enrolledTotal.toString())}"
                                } else "—",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (isEntered) SlateText else SlateMuted
                            )
                            Text(
                                text = if (isEntered) AttendanceEngine.formatPercentBn(cardItem.ratePct) else "অপেক্ষমান",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                color = if (isEntered) EmeraldGrade else SlateMuted
                            )
                        }

                        if (isEntered) {
                            IconButton(
                                onClick = { pendingDeleteBucket = cardItem.bucket },
                                modifier = Modifier.testTag("attendance_daily_delete_${cardItem.bucket.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "${cardItem.bucket.shortBn} এন্ট্রি মুছুন",
                                    tint = RoseDanger,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Add Attendance Floating Pill Button (matches "নীচে অ্যাড বাটন থাকবে")
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Button(
                onClick = {
                    val firstPending = dailyCards.firstOrNull { it.record == null }?.bucket?.id
                    onOpenSummaryModal(firstPending)
                },
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                shape = RoundedCornerShape(16.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("attendance_daily_add_fab_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "হাজিরা যোগ করুন ($dateTitleBn)",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    pendingDeleteBucket?.let { b ->
        AlertDialog(
            onDismissRequest = { pendingDeleteBucket = null },
            title = { Text("${b.labelBn} হাজিরা মুছবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("$dateTitleBn তারিখের ${b.labelBn} শ্রেণির সংরক্ষিত হাজিরা মুছে ফেলা হবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDayBucket(dateIso, b.id)
                        pendingDeleteBucket = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger)
                ) {
                    Text("মুছে ফেলুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteBucket = null }) {
                    Text("বাতিল")
                }
            }
        )
    }
}

/* ============================================================================
 * TAB 1 (MIDDLE): মাসিক রিপোর্ট (Clean Report Only - PDF & Sync moved to Top Bar)
 * ============================================================================ */

@Composable
private fun AttendanceMonthlyReportTab(
    summary: AttendanceMonthReportSummary,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenDrilldown: (bucketId: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = AppThemeState.isDark
    val mintHeaderBg = if (isDark) Color(0xFF172F2B) else Color(0xFFF0FDF4)
    val grandBg = if (isDark) Color(0xFF28191E) else Color(0xFFFDF2F2)
    val grandTotalBg = if (isDark) Color(0xFF361F27) else Color(0xFFFBE7E7)
    val girlTextColor = if (isDark) Color(0xFFF472B6) else Color(0xFFBE185D)

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Compact Month Switcher
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onPrevMonth,
                    modifier = Modifier.testTag("attendance_prev_month_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "পূর্বের মাস",
                        tint = SlateText
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = summary.monthTitleBn,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = SlateText
                    )
                    Text(
                        text = if (summary.workingDays > 0) {
                            "${AttendanceEngine.formatCountBn(summary.workingDays)} দিনের হাজিরা সংরক্ষিত"
                        } else {
                            "এই মাসে এখনো হাজিরা এন্ট্রি নেই"
                        },
                        fontSize = 10.5.sp,
                        color = if (summary.workingDays > 0) EmeraldGrade else SlateMuted
                    )
                }
                IconButton(
                    onClick = onNextMonth,
                    modifier = Modifier.testTag("attendance_next_month_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "পরের মাস",
                        tint = SlateText
                    )
                }
            }
        }

        // Top 4 Compact KPI Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AttendanceKpiCard(
                label = "কার্যদিবস",
                value = "${AttendanceEngine.formatCountBn(summary.workingDays)} দিন",
                valueColor = SlateText,
                modifier = Modifier.weight(1f)
            )
            AttendanceKpiCard(
                label = "মোট শিক্ষার্থী",
                value = "${AttendanceEngine.formatCountBn(summary.totalEnrolled.total)} জন",
                valueColor = SlateText,
                modifier = Modifier.weight(1f)
            )
            AttendanceKpiCard(
                label = "গড় উপস্থিতি",
                value = "${AttendanceEngine.formatDecimal1Bn(summary.avgPresent.total)} জন",
                valueColor = SlateText,
                modifier = Modifier.weight(1f)
            )
            AttendanceKpiCard(
                label = "মাসিক গড় হার",
                value = AttendanceEngine.formatPercentBn(summary.avgRatePct.totalPct),
                valueColor = IndigoOffice,
                modifier = Modifier.weight(1f)
            )
        }

        // Main Monthly Report Table Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, SlateOutline),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "মাসিক বিবরণী (${summary.monthTitleBn})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = SlateText,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "তথ্য দেখতে ট্যাপ করুন",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TealPrimary,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenDrilldown(null) }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("attendance_drilldown_btn")
                    )
                }

                // 6-Column Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(mintHeaderBg)
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ReportHeaderCell("শ্রেণি", Modifier.weight(1.35f))
                    ReportHeaderCell("ধরন", Modifier.weight(0.9f))
                    ReportHeaderCell("ভর্তি", Modifier.weight(0.75f))
                    ReportHeaderCell("মোট\nউপস্থিতি", Modifier.weight(0.95f))
                    ReportHeaderCell("গড়\nউপস্থিতি", Modifier.weight(0.95f))
                    ReportHeaderCell("গড় হার\n(%)", Modifier.weight(1.0f))
                }
                HorizontalDivider(color = SlateOutline)

                summary.classRows.forEach { classRow ->
                    AttendanceClassReportBlock(
                        item = classRow,
                        girlTextColor = girlTextColor,
                        onClick = { onOpenDrilldown(classRow.bucket.id) }
                    )
                    HorizontalDivider(color = SlateOutline)
                }

                AttendanceGrandTotalBlock(
                    summary = summary,
                    grandBg = grandBg,
                    grandTotalBg = grandTotalBg,
                    girlTextColor = girlTextColor
                )
            }
        }
    }
}

@Composable
private fun AttendanceKpiCard(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, SlateOutline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                fontSize = 10.5.sp,
                color = SlateMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = value,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ReportHeaderCell(text: String, modifier: Modifier) {
    Text(
        text = text,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = SlateText,
        textAlign = TextAlign.Center,
        lineHeight = 13.5.sp,
        modifier = modifier.padding(horizontal = 2.dp)
    )
}

@Composable
private fun AttendanceClassReportBlock(
    item: AttendanceClassMonthlySummary,
    girlTextColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag("attendance_report_row_${item.bucket.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1.35f)
                .fillMaxHeight()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = item.bucket.labelBn,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = SlateText,
                    textAlign = TextAlign.Center,
                    lineHeight = 15.sp
                )
                if (item.workingDays > 0) {
                    Text(
                        text = "${AttendanceEngine.formatCountBn(item.workingDays)} দিন",
                        fontSize = 9.5.sp,
                        color = TealPrimary
                    )
                }
            }
        }
        VerticalDivider(color = SlateOutline.copy(alpha = 0.6f))
        Column(modifier = Modifier.weight(4.55f)) {
            ReportSubRow(
                typeLabel = "ছাত্র",
                typeColor = IndigoOffice,
                enrolled = AttendanceEngine.formatCountBn(item.enrolled.boys),
                totalPresent = AttendanceEngine.formatCountBn(item.totalPresent.boys),
                avgPresent = AttendanceEngine.formatDecimal1Bn(item.avgPresent.boys),
                ratePct = AttendanceEngine.formatPercentBn(item.ratePct.boysPct),
                rateColor = SlateText,
                isTotal = false
            )
            HorizontalDivider(color = SlateOutline.copy(alpha = 0.55f))
            ReportSubRow(
                typeLabel = "ছাত্রী",
                typeColor = girlTextColor,
                enrolled = AttendanceEngine.formatCountBn(item.enrolled.girls),
                totalPresent = AttendanceEngine.formatCountBn(item.totalPresent.girls),
                avgPresent = AttendanceEngine.formatDecimal1Bn(item.avgPresent.girls),
                ratePct = AttendanceEngine.formatPercentBn(item.ratePct.girlsPct),
                rateColor = SlateText,
                isTotal = false
            )
            HorizontalDivider(color = SlateOutline.copy(alpha = 0.55f))
            ReportSubRow(
                typeLabel = "মোট",
                typeColor = SlateText,
                enrolled = AttendanceEngine.formatCountBn(item.enrolled.total),
                totalPresent = AttendanceEngine.formatCountBn(item.totalPresent.total),
                avgPresent = AttendanceEngine.formatDecimal1Bn(item.avgPresent.total),
                ratePct = AttendanceEngine.formatPercentBn(item.ratePct.totalPct),
                rateColor = EmeraldGrade,
                isTotal = true
            )
        }
    }
}

@Composable
private fun AttendanceGrandTotalBlock(
    summary: AttendanceMonthReportSummary,
    grandBg: Color,
    grandTotalBg: Color,
    girlTextColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .background(grandBg),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1.35f)
                .fillMaxHeight()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "সর্বমোট",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = RoseDanger,
                textAlign = TextAlign.Center
            )
        }
        VerticalDivider(color = SlateOutline.copy(alpha = 0.6f))
        Column(modifier = Modifier.weight(4.55f)) {
            ReportSubRow(
                typeLabel = "ছাত্র",
                typeColor = IndigoOffice,
                enrolled = AttendanceEngine.formatCountBn(summary.totalEnrolled.boys),
                totalPresent = AttendanceEngine.formatCountBn(summary.totalPresentSum.boys),
                avgPresent = AttendanceEngine.formatDecimal1Bn(summary.avgPresent.boys),
                ratePct = AttendanceEngine.formatPercentBn(summary.avgRatePct.boysPct),
                rateColor = SlateText,
                isTotal = false,
                boldValues = true
            )
            HorizontalDivider(color = SlateOutline.copy(alpha = 0.55f))
            ReportSubRow(
                typeLabel = "ছাত্রী",
                typeColor = girlTextColor,
                enrolled = AttendanceEngine.formatCountBn(summary.totalEnrolled.girls),
                totalPresent = AttendanceEngine.formatCountBn(summary.totalPresentSum.girls),
                avgPresent = AttendanceEngine.formatDecimal1Bn(summary.avgPresent.girls),
                ratePct = AttendanceEngine.formatPercentBn(summary.avgRatePct.girlsPct),
                rateColor = SlateText,
                isTotal = false,
                boldValues = true
            )
            HorizontalDivider(color = SlateOutline.copy(alpha = 0.55f))
            Box(modifier = Modifier.background(grandTotalBg)) {
                ReportSubRow(
                    typeLabel = "মোট",
                    typeColor = RoseDanger,
                    enrolled = AttendanceEngine.formatCountBn(summary.totalEnrolled.total),
                    totalPresent = AttendanceEngine.formatCountBn(summary.totalPresentSum.total),
                    avgPresent = AttendanceEngine.formatDecimal1Bn(summary.avgPresent.total),
                    ratePct = AttendanceEngine.formatPercentBn(summary.avgRatePct.totalPct),
                    rateColor = RoseDanger,
                    isTotal = true,
                    boldValues = true
                )
            }
        }
    }
}

@Composable
private fun ReportSubRow(
    typeLabel: String,
    typeColor: Color,
    enrolled: String,
    totalPresent: String,
    avgPresent: String,
    ratePct: String,
    rateColor: Color,
    isTotal: Boolean,
    boldValues: Boolean = false
) {
    val weight = if (isTotal || boldValues) FontWeight.Bold else FontWeight.Medium
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = typeLabel,
            fontSize = 11.5.sp,
            fontWeight = if (isTotal) FontWeight.Bold else FontWeight.Medium,
            color = typeColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.9f)
        )
        Text(
            text = enrolled,
            fontSize = 11.5.sp,
            fontWeight = weight,
            color = if (isTotal && rateColor == RoseDanger) RoseDanger else SlateText,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.75f)
        )
        Text(
            text = totalPresent,
            fontSize = 11.5.sp,
            fontWeight = weight,
            color = if (isTotal && rateColor == RoseDanger) RoseDanger else SlateText,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.95f)
        )
        Text(
            text = avgPresent,
            fontSize = 11.5.sp,
            fontWeight = weight,
            color = if (isTotal && rateColor == RoseDanger) RoseDanger else SlateText,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.95f)
        )
        Text(
            text = ratePct,
            fontSize = 11.5.sp,
            fontWeight = if (isTotal) FontWeight.Bold else FontWeight.Medium,
            color = rateColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1.0f)
        )
    }
}

/* ============================================================================
 * TAB 2 (RIGHT): শিক্ষার্থীভিত্তিক (Large Class Dropdown + Date Beside + Edit Lock)
 * ============================================================================ */

@Composable
private fun AttendanceStudentWiseTab(
    dateIso: String,
    monthFile: MonthlyAttendanceFile,
    buckets: List<AttendanceBucketDef>,
    selectedBucket: AttendanceBucketDef,
    students: List<Student>,
    settings: Settings,
    onSelectBucket: (String) -> Unit,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onOpenCalendar: () -> Unit,
    onSaveRecord: (DailyClassAttendanceRecord) -> Unit,
    onUpsertStudent: (Student) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val parsed = AttendanceEngine.parseIsoDate(dateIso) ?: Triple(monthFile.year, monthFile.month, 1)
    val shortDateBn = "${bn(parsed.third.toString())} ${returnMonthNameBn(parsed.second)}"
    val dayRecords = monthFile.records[dateIso].orEmpty()
    val savedRecord = dayRecords[selectedBucket.id]

    val bucketStudents = remember(selectedBucket, students, settings) {
        AttendanceEngine.studentsForBucket(selectedBucket, students, settings)
    }
    val enrolledCounts = remember(bucketStudents, settings) {
        AttendanceEngine.splitBoysGirls(bucketStudents, settings)
    }
    val prePrimaryClassId = remember(settings) { prePrimaryClassIdFor(settings.customClasses) }

    // Default LOCKED to prevent accidental taps while scrolling/viewing!
    var isEditEnabled by remember(dateIso, selectedBucket.id) { mutableStateOf(false) }
    var classDropdownExpanded by remember { mutableStateOf(false) }

    var presentIds by remember(dateIso, selectedBucket.id, savedRecord, bucketStudents) {
        mutableStateOf(
            when {
                savedRecord != null && savedRecord.mode == AttendanceEntryMode.STUDENT_WISE ->
                    savedRecord.presentStudentIds
                else -> bucketStudents.map { it.id }.toSet()
            }
        )
    }

    var searchQuery by remember { mutableStateOf("") }
    var onlyAbsentFilter by remember { mutableStateOf(false) }

    val livePresent = remember(presentIds, bucketStudents, settings) {
        var b = 0
        var g = 0
        bucketStudents.forEach { st ->
            if (st.id in presentIds) {
                if (StudentProfileHelper.isStudentGirl(st, settings)) g++ else b++
            }
        }
        b to g
    }

    val filteredStudents = remember(bucketStudents, searchQuery, onlyAbsentFilter, presentIds) {
        val q = searchQuery.trim().lowercase()
        bucketStudents.filter { st ->
            val matchQuery = q.isEmpty() ||
                st.name.lowercase().contains(q) ||
                st.roll.toString().contains(fromBn(q))
            val matchAbsent = !onlyAbsentFilter || (st.id !in presentIds)
            matchQuery && matchAbsent
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 12.dp,
                top = 8.dp,
                bottom = if (isEditEnabled && bucketStudents.isNotEmpty()) 88.dp else 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Header Card: Large Class Name + Dropdown + Date Picker Beside It + Edit Toggle
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SlateOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Left: Large Class Title with Dropdown
                            Box(modifier = Modifier.weight(1f)) {
                                Surface(
                                    color = TealSoft,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.25f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { classDropdownExpanded = true }
                                        .testTag("attendance_student_class_dropdown_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = selectedBucket.labelBn,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TealDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowDropDown,
                                            contentDescription = "শ্রেণি পরিবর্তন করুন",
                                            tint = TealPrimary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = classDropdownExpanded,
                                    onDismissRequest = { classDropdownExpanded = false }
                                ) {
                                    buckets.forEach { b ->
                                        val bCount = AttendanceEngine.studentsForBucket(b, students, settings).size
                                        val isCurrent = b.id == selectedBucket.id
                                        DropdownMenuItem(
                                            text = {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = b.labelBn,
                                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isCurrent) TealPrimary else SlateText
                                                    )
                                                    Spacer(Modifier.width(12.dp))
                                                    Text(
                                                        text = "${bn(bCount.toString())} জন",
                                                        fontSize = 12.sp,
                                                        color = SlateMuted
                                                    )
                                                }
                                            },
                                            leadingIcon = if (isCurrent) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = TealPrimary
                                                    )
                                                }
                                            } else null,
                                            onClick = {
                                                onSelectBucket(b.id)
                                                classDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            // Right: Date Selector pill right beside the class title
                            Surface(
                                color = SlateBg,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, SlateOutline),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = onOpenCalendar)
                                    .testTag("attendance_student_date_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = "তারিখ নির্বাচন করুন",
                                        tint = TealPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = shortDateBn,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SlateText,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Compact Status + Edit/Lock Button Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "মোট ${bn(bucketStudents.size.toString())} • উপস্থিত ${bn((livePresent.first + livePresent.second).toString())} (ছাত্র ${bn(livePresent.first.toString())}, ছাত্রী ${bn(livePresent.second.toString())})",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = SlateText
                                )
                                Text(
                                    text = if (isEditEnabled) {
                                        "এডিট মোড চালু — হাজিরা পরিবর্তন করে সেভ করুন"
                                    } else if (savedRecord != null) {
                                        "সংরক্ষিত (${savedRecord.mode.shortBn}) • পরিবর্তনের জন্য 'এডিট' চাপুন"
                                    } else {
                                        "দেখার মোড — হাজিরা দিতে 'এডিট' চাপুন"
                                    },
                                    fontSize = 10.5.sp,
                                    color = if (isEditEnabled) TealPrimary else SlateMuted
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = onPrevDay,
                                    modifier = Modifier.testTag("attendance_student_prev_day")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                        contentDescription = "আগের দিন",
                                        tint = SlateMuted
                                    )
                                }
                                IconButton(
                                    onClick = onNextDay,
                                    modifier = Modifier.testTag("attendance_student_next_day")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "পরের দিন",
                                        tint = SlateMuted
                                    )
                                }

                                // Explicit Edit / Lock Toggle preventing accidental taps
                                Surface(
                                    color = if (isEditEnabled) EmeraldSoft else AmberBg,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isEditEnabled) EmeraldGrade.copy(alpha = 0.5f) else AmberNotice.copy(alpha = 0.45f)
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(enabled = bucketStudents.isNotEmpty()) {
                                            isEditEnabled = !isEditEnabled
                                        }
                                        .testTag("attendance_student_edit_toggle_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isEditEnabled) Icons.Rounded.LockOpen else Icons.Rounded.Edit,
                                            contentDescription = if (isEditEnabled) "এডিট লক করুন" else "এডিট চালু করুন",
                                            tint = if (isEditEnabled) EmeraldGrade else AmberNotice,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = if (isEditEnabled) "এডিট চালু" else "এডিট",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isEditEnabled) EmeraldGrade else AmberNotice
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Actions & Search (Shown cleanly when students exist; editing actions active only when unlocked)
            if (bucketStudents.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (isEditEnabled) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = false,
                                    onClick = { presentIds = bucketStudents.map { it.id }.toSet() },
                                    leadingIcon = { Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                    label = { Text("সবাই উপস্থিত", fontSize = 11.5.sp) },
                                    colors = appFilterChipColors(),
                                    border = appFilterChipBorder(selected = false),
                                    modifier = Modifier.testTag("attendance_mark_all_present_btn")
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = { presentIds = emptySet() },
                                    leadingIcon = { Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                    label = { Text("সবাই অনুপস্থিত", fontSize = 11.5.sp) },
                                    colors = appFilterChipColors(),
                                    border = appFilterChipBorder(selected = false),
                                    modifier = Modifier.testTag("attendance_mark_all_absent_btn")
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        val prevRec = monthFile.records
                                            .filterKeys { it < dateIso }
                                            .toSortedMap()
                                            .values
                                            .lastOrNull { dayMap ->
                                                val r = dayMap[selectedBucket.id]
                                                r != null && r.mode == AttendanceEntryMode.STUDENT_WISE
                                            }
                                            ?.get(selectedBucket.id)
                                        if (prevRec != null) {
                                            presentIds = prevRec.presentStudentIds
                                            onShowMessage("পূর্ববর্তী কার্যদিবসের উপস্থিতি কপি করা হয়েছে")
                                        } else {
                                            onShowMessage("পূর্ববর্তী শিক্ষার্থীভিত্তিক এন্ট্রি পাওয়া যায়নি")
                                        }
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                    label = { Text("পূর্বের দিন কপি", fontSize = 11.5.sp) },
                                    colors = appFilterChipColors(),
                                    border = appFilterChipBorder(selected = false),
                                    modifier = Modifier.testTag("attendance_copy_prev_btn")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                placeholder = { Text("নাম বা রোল খুঁজুন", fontSize = 12.sp) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("attendance_student_search_input")
                            )
                            FilterChip(
                                selected = onlyAbsentFilter,
                                onClick = { onlyAbsentFilter = !onlyAbsentFilter },
                                label = { Text("অনুপস্থিত", fontSize = 11.5.sp) },
                                colors = appFilterChipColors(),
                                border = appFilterChipBorder(selected = onlyAbsentFilter),
                                modifier = Modifier.testTag("attendance_filter_absent_chip")
                            )
                        }
                    }
                }
            }

            if (bucketStudents.isEmpty()) {
                item {
                    Surface(
                        color = AmberBg,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AmberNotice.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${selectedBucket.labelBn} শ্রেণিতে কোনো শিক্ষার্থী তালিকা নেই",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = SlateText
                            )
                            Text(
                                text = "শিক্ষার্থী তালিকায় ছাত্র-ছাত্রী যুক্ত করুন অথবা 'দৈনিক মোট' ট্যাব থেকে মোট সংখ্যা দিয়ে হাজিরা দিন।",
                                fontSize = 12.sp,
                                color = SlateMuted
                            )
                        }
                    }
                }
            } else {
                items(filteredStudents, key = { it.id }) { st ->
                    val isPresent = st.id in presentIds
                    val gender = StudentProfileHelper.resolveGender(st, settings)
                    val isPreClass = st.cls == prePrimaryClassId || st.cls == 0
                    val preTier = StudentProfileHelper.resolvePrePrimaryTier(st, settings)

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isPresent) EmeraldGrade.copy(alpha = 0.32f) else RoseDanger.copy(alpha = 0.38f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("attendance_student_row_${st.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Roll Badge
                            Surface(
                                color = if (isPresent) TealSoft else RoseBg,
                                shape = RoundedCornerShape(9.dp)
                            ) {
                                Text(
                                    text = if (st.roll > 0) bn(st.roll.toString().padStart(2, '0')) else "—",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = if (isPresent) TealPrimary else RoseDanger,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }

                            // Name + compact gender/4+/5+ indicator
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = st.name.ifBlank { "অজ্ঞাত শিক্ষার্থী" },
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = SlateText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val gLabel = when (gender) {
                                        StudentGender.GIRL -> "ছাত্রী"
                                        StudentGender.BOY -> "ছাত্র"
                                        null -> "ছাত্র"
                                    }
                                    val gColor = if (gender == StudentGender.GIRL) RoseDanger else IndigoOffice
                                    Surface(
                                        color = gColor.copy(alpha = 0.11f),
                                        shape = RoundedCornerShape(5.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(5.dp))
                                            .clickable(enabled = isEditEnabled) {
                                                val nextGender = if (gender == StudentGender.GIRL) StudentGender.BOY else StudentGender.GIRL
                                                onUpsertStudent(StudentProfileHelper.withGender(st, nextGender))
                                            }
                                            .testTag("attendance_inline_gender_${st.id}")
                                    ) {
                                        Text(
                                            text = gLabel,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = gColor,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }

                                    if (isPreClass) {
                                        Surface(
                                            color = TealSoft,
                                            shape = RoundedCornerShape(5.dp),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(5.dp))
                                                .clickable(enabled = isEditEnabled) {
                                                    val nextTier = if (preTier == PrePrimaryAgeTier.AGE_4_PLUS) {
                                                        PrePrimaryAgeTier.AGE_5_PLUS
                                                    } else {
                                                        PrePrimaryAgeTier.AGE_4_PLUS
                                                    }
                                                    onUpsertStudent(StudentProfileHelper.withPrePrimaryTier(st, nextTier))
                                                }
                                                .testTag("attendance_inline_preage_${st.id}")
                                        ) {
                                            Text(
                                                text = preTier.shortBn,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = TealDark,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Present / Absent Pill (protected by Edit Lock!)
                            Surface(
                                color = if (isPresent) EmeraldGrade else RoseBg,
                                border = BorderStroke(1.dp, if (isPresent) EmeraldGrade else RoseDanger),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .alpha(if (isEditEnabled) 1f else 0.78f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = isEditEnabled) {
                                        presentIds = if (isPresent) presentIds - st.id else presentIds + st.id
                                    }
                                    .testTag("attendance_toggle_present_${st.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = when {
                                            !isEditEnabled -> Icons.Rounded.Lock
                                            isPresent -> Icons.Rounded.CheckCircle
                                            else -> Icons.Rounded.Close
                                        },
                                        contentDescription = if (isPresent) "উপস্থিত" else "অনুপস্থিত",
                                        tint = if (isPresent) Color.White else RoseDanger,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isPresent) "উপস্থিত" else "অনুপস্থিত",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isPresent) Color.White else RoseDanger
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Sticky Save Bar when Edit Mode is Active
        if (isEditEnabled && bucketStudents.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Button(
                    onClick = {
                        val rec = AttendanceEngine.buildStudentWiseRecord(
                            dateIso = dateIso,
                            bucketId = selectedBucket.id,
                            enrolledStudents = bucketStudents,
                            presentStudentIds = presentIds,
                            settings = settings
                        )
                        onSaveRecord(rec)
                        isEditEnabled = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                    shape = RoundedCornerShape(14.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("attendance_save_daily_btn")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("সংরক্ষণ ও লক করুন (${bn(enrolledCounts.total.toString())} জনে ${bn((livePresent.first + livePresent.second).toString())} উপস্থিত)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}
