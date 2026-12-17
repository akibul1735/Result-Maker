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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import com.kgps.result.ui.theme.appFilterChipBorder
import com.kgps.result.ui.theme.appFilterChipColors
import java.util.Calendar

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

    var activeTab by rememberSaveable { mutableIntStateOf(0) } // 0 = মাসিক বিবরণী, 1 = দৈনিক এন্ট্রি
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
    var selectedBucketId by rememberSaveable { mutableStateOf(buckets.firstOrNull()?.id ?: "1") }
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

    fun syncToMonthlyReturn() {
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
        // Top Header Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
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
                        text = "হাজিরা ও মাসিক উপস্থিতি",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = SlateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${summary.monthTitleBn} • ${settings.school.ifBlank { "বিদ্যালয়" }}",
                        fontSize = 11.5.sp,
                        color = SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { syncToMonthlyReturn() },
                    modifier = Modifier.testTag("attendance_top_sync_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Sync,
                        contentDescription = "মাসিক রিটার্নে সিঙ্ক",
                        tint = IndigoOffice
                    )
                }
                IconButton(
                    onClick = { showPdfPreviewDialog = true },
                    modifier = Modifier.testTag("attendance_top_pdf_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PictureAsPdf,
                        contentDescription = "অফিশিয়াল PDF প্রিভিউ",
                        tint = RoseDanger
                    )
                }
            }
        }

        // Primary Tabs: মাসিক বিবরণী vs দৈনিক এন্ট্রি
        PrimaryTabRow(
            selectedTabIndex = activeTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = TealPrimary
        ) {
            Tab(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                icon = {
                    Icon(
                        imageVector = if (activeTab == 0) Icons.Rounded.Assessment else Icons.Outlined.Assessment,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                text = { Text("মাসিক বিবরণী", fontWeight = FontWeight.SemiBold) },
                modifier = Modifier.testTag("attendance_tab_report")
            )
            Tab(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                icon = {
                    Icon(
                        imageVector = if (activeTab == 1) Icons.Rounded.EditCalendar else Icons.Outlined.EditCalendar,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                text = { Text("দৈনিক হাজিরা এন্ট্রি", fontWeight = FontWeight.SemiBold) },
                modifier = Modifier.testTag("attendance_tab_entry")
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (activeTab == 0) {
                AttendanceMonthlyReportTab(
                    summary = summary,
                    onPrevMonth = { shiftMonth(-1) },
                    onNextMonth = { shiftMonth(1) },
                    onOpenDrilldown = { bucketId ->
                        drilldownBucketId = bucketId
                        showDrilldownDialog = true
                    },
                    onOpenDailyEntry = {
                        activeTab = 1
                    },
                    onSyncToMonthlyReturn = { syncToMonthlyReturn() },
                    onOpenMonthlyReturn = onOpenMonthlyReturn,
                    onOpenPdfPreview = { showPdfPreviewDialog = true },
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                )
            } else {
                AttendanceDailyEntryTab(
                    dateIso = activeDateIso,
                    monthFile = monthFile,
                    buckets = buckets,
                    selectedBucket = selectedBucket,
                    students = students,
                    settings = settings,
                    onSelectBucket = { selectedBucketId = it },
                    onPrevDay = { shiftDay(-1) },
                    onNextDay = { shiftDay(1) },
                    onSelectToday = {
                        val cal = Calendar.getInstance()
                        selectIsoDate(
                            returnIsoDateKey(
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH) + 1,
                                cal.get(Calendar.DAY_OF_MONTH)
                            )
                        )
                    },
                    onOpenCalendar = { showDatePickerDialog = true },
                    onSelectDate = { selectIsoDate(it) },
                    onSaveRecord = { rec ->
                        monthFile = AttendanceLocalStore.saveDailyRecord(ctx, rec)
                        onShowMessage("${selectedBucket.shortBn} শ্রেণির ${AttendanceEngine.parseIsoDate(rec.dateIso)?.let { bn(it.third.toString()) } ?: ""} তারিখের হাজিরা সংরক্ষিত হয়েছে")
                    },
                    onDeleteRecord = { dIso, bId ->
                        AttendanceLocalStore.deleteDailyRecord(ctx, dIso, bId)?.let { updated ->
                            monthFile = updated
                        }
                        onShowMessage("হাজিরা এন্ট্রি মুছে ফেলা হয়েছে")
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

    if (showDrilldownDialog) {
        AttendanceDrilldownDialog(
            summary = summary,
            initialBucketId = drilldownBucketId,
            onJumpToEdit = { dIso, bId ->
                selectIsoDate(dIso)
                if (bId != null) {
                    selectedBucketId = bId
                }
                activeTab = 1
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

@Composable
private fun AttendanceMonthlyReportTab(
    summary: AttendanceMonthReportSummary,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenDrilldown: (bucketId: String?) -> Unit,
    onOpenDailyEntry: () -> Unit,
    onSyncToMonthlyReturn: () -> Unit,
    onOpenMonthlyReturn: () -> Unit,
    onOpenPdfPreview: () -> Unit,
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
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Month Switcher Row
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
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
                        fontSize = 15.5.sp,
                        color = SlateText
                    )
                    Text(
                        text = if (summary.workingDays > 0) {
                            "${AttendanceEngine.formatCountBn(summary.workingDays)} দিনের হাজিরা সংরক্ষিত"
                        } else {
                            "এই মাসে এখনো হাজিরা এন্ট্রি নেই"
                        },
                        fontSize = 11.sp,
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

        // Top 4 KPI Cards (exact design from screenshot)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                // Header Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "মাসিক বিবরণী (${summary.monthTitleBn})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = SlateText,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "তথ্য দেখতে ট্যাপ করুন",
                        fontSize = 12.sp,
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
                        .padding(horizontal = 4.dp, vertical = 9.dp),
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

                // Class Blocks
                summary.classRows.forEach { classRow ->
                    AttendanceClassReportBlock(
                        item = classRow,
                        girlTextColor = girlTextColor,
                        onClick = { onOpenDrilldown(classRow.bucket.id) }
                    )
                    HorizontalDivider(color = SlateOutline)
                }

                // Grand Total Block ("সর্বমোট")
                AttendanceGrandTotalBlock(
                    summary = summary,
                    grandBg = grandBg,
                    grandTotalBg = grandTotalBg,
                    girlTextColor = girlTextColor
                )
            }
        }

        // Action Buttons Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onOpenDailyEntry,
                modifier = Modifier
                    .weight(1f)
                    .testTag("attendance_goto_entry_btn")
            ) {
                Icon(Icons.Rounded.EditCalendar, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("হাজিরা এন্ট্রি", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Button(
                onClick = onOpenPdfPreview,
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                modifier = Modifier
                    .weight(1f)
                    .testTag("attendance_pdf_actions_btn")
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("PDF প্রিন্ট/সেভ", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        // Monthly Return Sync Card
        Surface(
            color = IndigoSoft,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Sync,
                    contentDescription = null,
                    tint = IndigoOffice,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "মাসিক রিটার্নে উপস্থিতি সিঙ্ক",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = SlateText
                    )
                    Text(
                        text = "${summary.monthTitleBn}-এর ছাত্র-ছাত্রী ও গড় উপস্থিতি মাসিক রিটার্নে পাঠান",
                        fontSize = 11.sp,
                        color = SlateMuted
                    )
                }
                Button(
                    onClick = onSyncToMonthlyReturn,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("attendance_sync_return_btn")
                ) {
                    Text("সিঙ্ক", fontSize = 12.sp)
                }
                TextButton(
                    onClick = onOpenMonthlyReturn,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("attendance_open_return_btn")
                ) {
                    Text("খুলুন", fontSize = 12.sp)
                }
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
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, SlateOutline),
        shadowElevation = 0.5.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 11.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                color = SlateMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = value,
                fontSize = 13.5.sp,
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
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
        color = SlateText,
        textAlign = TextAlign.Center,
        lineHeight = 14.sp,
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
        // Left merged Class Label
        Box(
            modifier = Modifier
                .weight(1.35f)
                .fillMaxHeight()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = item.bucket.labelBn,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    color = SlateText,
                    textAlign = TextAlign.Center,
                    lineHeight = 16.sp
                )
                if (item.workingDays > 0) {
                    Text(
                        text = "${AttendanceEngine.formatCountBn(item.workingDays)} দিন",
                        fontSize = 10.sp,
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
                .padding(horizontal = 6.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "সর্বমোট",
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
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
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = typeLabel,
            fontSize = 12.sp,
            fontWeight = if (isTotal) FontWeight.Bold else FontWeight.Medium,
            color = typeColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.9f)
        )
        Text(
            text = enrolled,
            fontSize = 12.sp,
            fontWeight = weight,
            color = if (isTotal && rateColor == RoseDanger) RoseDanger else SlateText,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.75f)
        )
        Text(
            text = totalPresent,
            fontSize = 12.sp,
            fontWeight = weight,
            color = if (isTotal && rateColor == RoseDanger) RoseDanger else SlateText,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.95f)
        )
        Text(
            text = avgPresent,
            fontSize = 12.sp,
            fontWeight = weight,
            color = if (isTotal && rateColor == RoseDanger) RoseDanger else SlateText,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.95f)
        )
        Text(
            text = ratePct,
            fontSize = 12.sp,
            fontWeight = if (isTotal) FontWeight.Bold else FontWeight.Medium,
            color = rateColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1.0f)
        )
    }
}

@Composable
private fun AttendanceDailyEntryTab(
    dateIso: String,
    monthFile: MonthlyAttendanceFile,
    buckets: List<AttendanceBucketDef>,
    selectedBucket: AttendanceBucketDef,
    students: List<Student>,
    settings: Settings,
    onSelectBucket: (String) -> Unit,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onSelectToday: () -> Unit,
    onOpenCalendar: () -> Unit,
    onSelectDate: (String) -> Unit,
    onSaveRecord: (DailyClassAttendanceRecord) -> Unit,
    onDeleteRecord: (dateIso: String, bucketId: String) -> Unit,
    onUpsertStudent: (Student) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val parsed = AttendanceEngine.parseIsoDate(dateIso) ?: Triple(monthFile.year, monthFile.month, 1)
    val dateDisplayBn = "${bn(parsed.third.toString().padStart(2, '0'))} ${returnMonthNameBn(parsed.second)} ${bn(parsed.first.toString())} (${AttendanceEngine.weekdayShortBn(parsed.first, parsed.second, parsed.third)})"
    val dayRecords = monthFile.records[dateIso].orEmpty()
    val savedRecord = dayRecords[selectedBucket.id]

    val bucketStudents = remember(selectedBucket, students, settings) {
        AttendanceEngine.studentsForBucket(selectedBucket, students, settings)
    }
    val enrolledCounts = remember(bucketStudents, settings) {
        AttendanceEngine.splitBoysGirls(bucketStudents, settings)
    }
    val prePrimaryClassId = remember(settings) { prePrimaryClassIdFor(settings.customClasses) }

    var entryMode by remember(dateIso, selectedBucket.id, savedRecord) {
        mutableStateOf(
            savedRecord?.mode
                ?: if (bucketStudents.isNotEmpty()) AttendanceEntryMode.STUDENT_WISE else AttendanceEntryMode.SUMMARY_TOTAL
        )
    }

    var presentIds by remember(dateIso, selectedBucket.id, savedRecord, bucketStudents) {
        mutableStateOf(
            when {
                savedRecord != null && savedRecord.mode == AttendanceEntryMode.STUDENT_WISE ->
                    savedRecord.presentStudentIds
                else -> bucketStudents.map { it.id }.toSet()
            }
        )
    }

    var summaryBoysText by remember(dateIso, selectedBucket.id, savedRecord) {
        mutableStateOf((savedRecord?.presentBoys ?: 0).toString())
    }
    var summaryGirlsText by remember(dateIso, selectedBucket.id, savedRecord) {
        mutableStateOf((savedRecord?.presentGirls ?: 0).toString())
    }
    var overrideEnrolledBoysText by remember(dateIso, selectedBucket.id, savedRecord) {
        mutableStateOf(savedRecord?.enrolledBoysOverride?.toString().orEmpty())
    }
    var overrideEnrolledGirlsText by remember(dateIso, selectedBucket.id, savedRecord) {
        mutableStateOf(savedRecord?.enrolledGirlsOverride?.toString().orEmpty())
    }
    var noteText by remember(dateIso, selectedBucket.id, savedRecord) {
        mutableStateOf(savedRecord?.note.orEmpty())
    }

    var searchQuery by remember { mutableStateOf("") }
    var onlyAbsentFilter by remember { mutableStateOf(false) }

    // Keep present counts reactive when gender of student changes in-place
    val liveStudentWisePresent = remember(presentIds, bucketStudents, settings) {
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

    val savedDatesInMonth = remember(monthFile) {
        monthFile.records.filterValues { it.isNotEmpty() }.keys.sorted()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Date Selector Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, SlateOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onPrevDay,
                            modifier = Modifier.testTag("attendance_prev_day_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "আগের দিন", tint = SlateText)
                        }
                        Surface(
                            onClick = onOpenCalendar,
                            color = TealSoft,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("attendance_calendar_btn")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = TealPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = dateDisplayBn,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = SlateText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = onNextDay,
                            modifier = Modifier.testTag("attendance_next_day_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "পরের দিন", tint = SlateText)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (dayRecords.isNotEmpty()) {
                                "এই দিনে ${AttendanceEngine.formatCountBn(dayRecords.size)}টি শ্রেণির এন্ট্রি আছে"
                            } else {
                                "এই দিনে এখনো কোনো শ্রেণির এন্ট্রি নেই"
                            },
                            fontSize = 11.5.sp,
                            color = if (dayRecords.isNotEmpty()) EmeraldGrade else SlateMuted
                        )
                        TextButton(
                            onClick = onSelectToday,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("attendance_today_btn")
                        ) {
                            Text("আজকের তারিখ", fontSize = 12.sp)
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

        // Class Bucket Selector + Dual Mode Switcher
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, SlateOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "শ্রেণি নির্বাচন করুন",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = SlateText
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        buckets.forEach { b ->
                            val isSel = b.id == selectedBucket.id
                            val hasSaved = b.id in dayRecords
                            FilterChip(
                                selected = isSel,
                                onClick = { onSelectBucket(b.id) },
                                leadingIcon = if (hasSaved) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "সংরক্ষিত",
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                } else null,
                                label = { Text(b.shortBn, fontSize = 12.sp) },
                                colors = appFilterChipColors(),
                                border = appFilterChipBorder(selected = isSel),
                                modifier = Modifier.testTag("attendance_bucket_${b.id}")
                            )
                        }
                    }

                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.6f))

                    Text(
                        text = "এন্ট্রি পদ্ধতি",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = SlateText
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = entryMode == AttendanceEntryMode.STUDENT_WISE,
                            onClick = { entryMode = AttendanceEntryMode.STUDENT_WISE },
                            label = {
                                Text(
                                    "শিক্ষার্থীভিত্তিক",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            },
                            colors = appFilterChipColors(),
                            border = appFilterChipBorder(selected = entryMode == AttendanceEntryMode.STUDENT_WISE),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("attendance_mode_student_wise")
                        )
                        FilterChip(
                            selected = entryMode == AttendanceEntryMode.SUMMARY_TOTAL,
                            onClick = { entryMode = AttendanceEntryMode.SUMMARY_TOTAL },
                            label = {
                                Text(
                                    "মোট ছাত্র ও ছাত্রী",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            },
                            colors = appFilterChipColors(),
                            border = appFilterChipBorder(selected = entryMode == AttendanceEntryMode.SUMMARY_TOTAL),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("attendance_mode_summary_total")
                        )
                    }

                    if (savedRecord != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                color = EmeraldSoft,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "সংরক্ষিত (${savedRecord.mode.labelBn}): ছাত্র ${AttendanceEngine.formatCountBn(savedRecord.presentBoys)}, ছাত্রী ${AttendanceEngine.formatCountBn(savedRecord.presentGirls)}",
                                    color = EmeraldGrade,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            TextButton(
                                onClick = { onDeleteRecord(dateIso, selectedBucket.id) },
                                colors = ButtonDefaults.textButtonColors(contentColor = RoseDanger),
                                modifier = Modifier.testTag("attendance_delete_saved_btn")
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("মুছুন", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        if (entryMode == AttendanceEntryMode.STUDENT_WISE) {
            // Student-wise Summary & Quick Toolbar
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SlateOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${selectedBucket.labelBn} (${AttendanceEngine.formatCountBn(bucketStudents.size)} জন শিক্ষার্থী)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = SlateText
                                )
                                Text(
                                    text = "উপস্থিত: ছাত্র ${AttendanceEngine.formatCountBn(liveStudentWisePresent.first)}/${AttendanceEngine.formatCountBn(enrolledCounts.boys)} • ছাত্রী ${AttendanceEngine.formatCountBn(liveStudentWisePresent.second)}/${AttendanceEngine.formatCountBn(enrolledCounts.girls)} • অনুপস্থিত ${AttendanceEngine.formatCountBn((bucketStudents.size - presentIds.intersect(bucketStudents.map { it.id }.toSet()).size).coerceAtLeast(0))}",
                                    fontSize = 11.5.sp,
                                    color = SlateMuted
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { presentIds = bucketStudents.map { it.id }.toSet() },
                                enabled = bucketStudents.isNotEmpty(),
                                modifier = Modifier.testTag("attendance_mark_all_present_btn")
                            ) {
                                Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("সবাই উপস্থিত", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { presentIds = emptySet() },
                                enabled = bucketStudents.isNotEmpty(),
                                modifier = Modifier.testTag("attendance_mark_all_absent_btn")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("সবাই অনুপস্থিত", fontSize = 12.sp)
                            }
                            OutlinedButton(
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
                                        onShowMessage("এই মাসে পূর্ববর্তী শিক্ষার্থীভিত্তিক এন্ট্রি পাওয়া যায়নি")
                                    }
                                },
                                enabled = bucketStudents.isNotEmpty(),
                                modifier = Modifier.testTag("attendance_copy_prev_btn")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("পূর্বের দিন কপি", fontSize = 12.sp)
                            }
                        }

                        if (bucketStudents.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                    placeholder = { Text("নাম বা রোল খুঁজুন", fontSize = 12.sp) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("attendance_student_search_input")
                                )
                                FilterChip(
                                    selected = onlyAbsentFilter,
                                    onClick = { onlyAbsentFilter = !onlyAbsentFilter },
                                    label = { Text("অনুপস্থিত", fontSize = 12.sp) },
                                    colors = appFilterChipColors(),
                                    border = appFilterChipBorder(selected = onlyAbsentFilter),
                                    modifier = Modifier.testTag("attendance_filter_absent_chip")
                                )
                            }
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
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${selectedBucket.labelBn} শ্রেণিতে কোনো নিবন্ধিত শিক্ষার্থী পাওয়া যায়নি",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = SlateText
                            )
                            Text(
                                text = "আপনি শিক্ষার্থী প্রোফাইলে গিয়ে শ্রেণি ও লিঙ্গ যুক্ত করতে পারেন, অথবা নিচের বাটনে ক্লিক করে 'মোট ছাত্র ও ছাত্রী' পদ্ধতিতে দ্রুত হাজিরা এন্ট্রি করতে পারেন।",
                                fontSize = 12.sp,
                                color = SlateMuted
                            )
                            Button(
                                onClick = { entryMode = AttendanceEntryMode.SUMMARY_TOTAL },
                                modifier = Modifier.testTag("attendance_switch_summary_fallback_btn")
                            ) {
                                Text("মোট ছাত্র ও ছাত্রী পদ্ধতিতে যান")
                            }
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
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isPresent) EmeraldGrade.copy(alpha = 0.35f) else RoseDanger.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("attendance_student_row_${st.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Roll Badge
                            Surface(
                                color = if (isPresent) TealSoft else RoseBg,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = if (st.roll > 0) bn(st.roll.toString().padStart(2, '0')) else "—",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (isPresent) TealPrimary else RoseDanger,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = st.name.ifBlank { "অজ্ঞাত শিক্ষার্থী" },
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp,
                                    color = SlateText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Inline Gender chip (tap to toggle ছাত্র <-> ছাত্রী)
                                    val gLabel = when (gender) {
                                        StudentGender.GIRL -> "ছাত্রী"
                                        StudentGender.BOY -> "ছাত্র"
                                        null -> "ছাত্র (সেট)"
                                    }
                                    val gColor = when (gender) {
                                        StudentGender.GIRL -> RoseDanger
                                        StudentGender.BOY -> IndigoOffice
                                        null -> AmberNotice
                                    }
                                    Surface(
                                        color = gColor.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable {
                                                val nextGender = if (gender == StudentGender.GIRL) {
                                                    StudentGender.BOY
                                                } else {
                                                    StudentGender.GIRL
                                                }
                                                onUpsertStudent(StudentProfileHelper.withGender(st, nextGender))
                                            }
                                            .testTag("attendance_inline_gender_${st.id}")
                                    ) {
                                        Text(
                                            text = gLabel,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = gColor,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }

                                    // Inline 4+/5+ tier toggle if Pre-Primary
                                    if (isPreClass) {
                                        Surface(
                                            color = TealSoft,
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable {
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
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = TealDark,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Present / Absent Pill Toggle
                            Surface(
                                color = if (isPresent) EmeraldGrade else RoseBg,
                                border = BorderStroke(1.dp, if (isPresent) EmeraldGrade else RoseDanger),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        presentIds = if (isPresent) presentIds - st.id else presentIds + st.id
                                    }
                                    .testTag("attendance_toggle_present_${st.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPresent) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
                                        contentDescription = if (isPresent) "উপস্থিত" else "অনুপস্থিত",
                                        tint = if (isPresent) Color.White else RoseDanger,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (isPresent) "উপস্থিত" else "অনুপস্থিত",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isPresent) Color.White else RoseDanger
                                    )
                                }
                            }
                        }
                    }
                }

                // Note + Save Button
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, SlateOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = noteText,
                                onValueChange = { noteText = it },
                                label = { Text("মন্তব্য (ঐচ্ছিক)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("attendance_student_note_input")
                            )
                            Button(
                                onClick = {
                                    val rec = AttendanceEngine.buildStudentWiseRecord(
                                        dateIso = dateIso,
                                        bucketId = selectedBucket.id,
                                        enrolledStudents = bucketStudents,
                                        presentStudentIds = presentIds,
                                        settings = settings,
                                        note = noteText
                                    )
                                    onSaveRecord(rec)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("attendance_save_daily_btn")
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("দৈনিক হাজিরা সংরক্ষণ করুন", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        } else {
            // Summary-Total Boys & Girls Entry Mode
            item {
                val pBoys = fromBn(summaryBoysText).filter { it in '0'..'9' }.toIntOrNull()?.coerceAtLeast(0) ?: 0
                val pGirls = fromBn(summaryGirlsText).filter { it in '0'..'9' }.toIntOrNull()?.coerceAtLeast(0) ?: 0
                val ovBoys = fromBn(overrideEnrolledBoysText).filter { it in '0'..'9' }.toIntOrNull()?.coerceAtLeast(0)
                val ovGirls = fromBn(overrideEnrolledGirlsText).filter { it in '0'..'9' }.toIntOrNull()?.coerceAtLeast(0)

                val effectiveEnrolledBoys = if (enrolledCounts.boys > 0) enrolledCounts.boys else (ovBoys ?: 0)
                val effectiveEnrolledGirls = if (enrolledCounts.girls > 0) enrolledCounts.girls else (ovGirls ?: 0)
                val effectiveEnrolledTotal = effectiveEnrolledBoys + effectiveEnrolledGirls
                val totalEntered = pBoys + pGirls
                val ratePct = if (effectiveEnrolledTotal > 0) {
                    (totalEntered.toDouble() / effectiveEnrolledTotal.toDouble()) * 100.0
                } else 0.0

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SlateOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${selectedBucket.labelBn} — মোট উপস্থিতি এন্ট্রি",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                    color = SlateText
                                )
                                Text(
                                    text = "মোট ভর্তি: ${AttendanceEngine.formatCountBn(effectiveEnrolledTotal)} জন (ছাত্র ${AttendanceEngine.formatCountBn(effectiveEnrolledBoys)}, ছাত্রী ${AttendanceEngine.formatCountBn(effectiveEnrolledGirls)})",
                                    fontSize = 12.sp,
                                    color = SlateMuted
                                )
                            }
                            Surface(
                                color = EmeraldSoft,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "${AttendanceEngine.formatCountBn(totalEntered)} (${AttendanceEngine.formatPercentBn(ratePct)})",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = EmeraldGrade,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        GenderCountStepperRow(
                            label = "উপস্থিত ছাত্র",
                            enrolledHint = "ভর্তি ${AttendanceEngine.formatCountBn(effectiveEnrolledBoys)} জন",
                            accentColor = IndigoOffice,
                            valueText = summaryBoysText,
                            onValueTextChange = { summaryBoysText = it },
                            onDecrement = {
                                val next = (pBoys - 1).coerceAtLeast(0)
                                summaryBoysText = next.toString()
                            },
                            onIncrement = {
                                val next = pBoys + 1
                                summaryBoysText = next.toString()
                            },
                            inputTag = "attendance_summary_boys_input"
                        )

                        GenderCountStepperRow(
                            label = "উপস্থিত ছাত্রী",
                            enrolledHint = "ভর্তি ${AttendanceEngine.formatCountBn(effectiveEnrolledGirls)} জন",
                            accentColor = RoseDanger,
                            valueText = summaryGirlsText,
                            onValueTextChange = { summaryGirlsText = it },
                            onDecrement = {
                                val next = (pGirls - 1).coerceAtLeast(0)
                                summaryGirlsText = next.toString()
                            },
                            onIncrement = {
                                val next = pGirls + 1
                                summaryGirlsText = next.toString()
                            },
                            inputTag = "attendance_summary_girls_input"
                        )

                        if ((effectiveEnrolledBoys > 0 && pBoys > effectiveEnrolledBoys) ||
                            (effectiveEnrolledGirls > 0 && pGirls > effectiveEnrolledGirls)
                        ) {
                            Surface(
                                color = AmberBg,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "সতর্কতা: প্রবেশকৃত উপস্থিতি সংখ্যা ভর্তিকৃত শিক্ষার্থীর সংখ্যার চেয়ে বেশি দেখাচ্ছে।",
                                    color = AmberNotice,
                                    fontSize = 11.5.sp,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }

                        // If no roster students exist for this bucket, allow optional enrolled override
                        if (enrolledCounts.total == 0) {
                            HorizontalDivider(color = SlateOutline.copy(alpha = 0.6f))
                            Text(
                                text = "এই শ্রেণিতে শিক্ষার্থী তালিকা শূন্য — প্রয়োজনে ভর্তি সংখ্যা লিখুন (ঐচ্ছিক)",
                                fontSize = 11.5.sp,
                                color = SlateMuted
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = overrideEnrolledBoysText,
                                    onValueChange = { overrideEnrolledBoysText = it },
                                    label = { Text("ভর্তি ছাত্র") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("attendance_override_enrolled_boys")
                                )
                                OutlinedTextField(
                                    value = overrideEnrolledGirlsText,
                                    onValueChange = { overrideEnrolledGirlsText = it },
                                    label = { Text("ভর্তি ছাত্রী") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("attendance_override_enrolled_girls")
                                )
                            }
                        }

                        OutlinedTextField(
                            value = noteText,
                            onValueChange = { noteText = it },
                            label = { Text("মন্তব্য (ঐচ্ছিক)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("attendance_summary_note_input")
                        )

                        Button(
                            onClick = {
                                val rec = AttendanceEngine.buildSummaryTotalRecord(
                                    dateIso = dateIso,
                                    bucketId = selectedBucket.id,
                                    presentBoys = pBoys,
                                    presentGirls = pGirls,
                                    enrolledBoysOverride = if (enrolledCounts.total == 0) ovBoys else null,
                                    enrolledGirlsOverride = if (enrolledCounts.total == 0) ovGirls else null,
                                    note = noteText
                                )
                                onSaveRecord(rec)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("attendance_save_summary_btn")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("মোট উপস্থিতি সংরক্ষণ করুন", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GenderCountStepperRow(
    label: String,
    enrolledHint: String,
    accentColor: Color,
    valueText: String,
    onValueTextChange: (String) -> Unit,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    inputTag: String
) {
    Surface(
        color = SlateBg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, SlateOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    color = accentColor
                )
                Text(
                    text = enrolledHint,
                    fontSize = 11.5.sp,
                    color = SlateMuted
                )
            }
            IconButton(
                onClick = onDecrement,
                modifier = Modifier.testTag("${inputTag}_dec")
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "$label কমান", tint = SlateText)
            }
            OutlinedTextField(
                value = valueText,
                onValueChange = { raw ->
                    onValueTextChange(fromBn(raw).filter { it in '0'..'9' }.take(4))
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.Center),
                modifier = Modifier
                    .width(78.dp)
                    .testTag(inputTag)
            )
            IconButton(
                onClick = onIncrement,
                modifier = Modifier.testTag("${inputTag}_inc")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "$label বাড়ান", tint = TealPrimary)
            }
        }
    }
}
