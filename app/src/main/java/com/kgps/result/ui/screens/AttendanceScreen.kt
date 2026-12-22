@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.kgps.result.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButtonDefaults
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
import androidx.compose.runtime.LaunchedEffect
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
import com.kgps.result.AttendanceMetricTriple
import com.kgps.result.AttendanceModeConflictInfo
import com.kgps.result.AttendanceMonthReportSummary
import com.kgps.result.AttendancePdfPayload
import com.kgps.result.AttendanceSyncCodec
import com.kgps.result.DailyClassAttendanceRecord
import com.kgps.result.LocalDataArea
import com.kgps.result.LocalDataChangeBus
import com.kgps.result.LocalDataEvent
import com.kgps.result.MonthlyAttendanceFile
import com.kgps.result.MonthlyReturnLocalStore
import com.kgps.result.PrePrimaryAgeTier
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.StudentGender
import com.kgps.result.StudentProfileHelper
import com.kgps.result.backup.AutoBackupStatus
import com.kgps.result.bn
import com.kgps.result.countNamed
import com.kgps.result.daysInGregorianMonth
import com.kgps.result.fromBn
import com.kgps.result.hasName
import com.kgps.result.prePrimaryClassIdFor
import com.kgps.result.returnIsoDateKey
import com.kgps.result.returnMonthKey
import com.kgps.result.returnMonthNameBn
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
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
    backupStatus: AutoBackupStatus = AutoBackupStatus(),
    onSyncDriveNow: () -> Unit = {},
    onRestoreDriveNow: () -> Unit = {},
    onBackupLocalNow: () -> Unit = {},
    onBackupCsvNow: () -> Unit = {},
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
    var showDailyBreakdownDialog by remember { mutableStateOf(false) }
    var dailyBreakdownDateIso by remember { mutableStateOf(activeDateIso) }
    var showSyncAndExportDialog by remember { mutableStateOf(false) }

    var pendingCsvContent by remember { mutableStateOf<String?>(null) }
    var pendingXlsxBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pendingJsonContent by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(activeYear, activeMonth, backupStatus.lastDriveSyncMs) {
        monthFile = AttendanceLocalStore.loadMonth(ctx, activeYear, activeMonth)
    }

    LaunchedEffect(activeYear, activeMonth) {
        LocalDataChangeBus.events.collect { event ->
            if (event is LocalDataEvent.AreaChanged && event.area == LocalDataArea.ATTENDANCE) {
                monthFile = AttendanceLocalStore.loadMonth(ctx, activeYear, activeMonth)
            }
        }
    }

    val attendanceCsvExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val content = pendingCsvContent
        if (uri != null && content != null) {
            scope.launch {
                val res = runCatching {
                    withContext(Dispatchers.IO) {
                        ctx.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(content.toByteArray(Charsets.UTF_8))
                        }
                    }
                }
                res.onSuccess {
                    onShowMessage("হাজিরা CSV ফাইল সংরক্ষিত হয়েছে")
                }.onFailure { e ->
                    onShowMessage("CSV সংরক্ষণ করা যায়নি: ${e.message ?: "ত্রুটি"}")
                }
            }
        }
    }

    val attendanceXlsxExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        val bytes = pendingXlsxBytes
        if (uri != null && bytes != null) {
            scope.launch {
                val res = runCatching {
                    withContext(Dispatchers.IO) {
                        ctx.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(bytes)
                        }
                    }
                }
                res.onSuccess {
                    onShowMessage("হাজিরা Excel (.xlsx) ফাইল সংরক্ষিত হয়েছে")
                }.onFailure { e ->
                    onShowMessage("Excel সংরক্ষণ করা যায়নি: ${e.message ?: "ত্রুটি"}")
                }
            }
        }
    }

    val attendanceJsonExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val content = pendingJsonContent
        if (uri != null && content != null) {
            scope.launch {
                val res = runCatching {
                    withContext(Dispatchers.IO) {
                        ctx.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(content.toByteArray(Charsets.UTF_8))
                        }
                    }
                }
                res.onSuccess {
                    onShowMessage("হাজিরা JSON ব্যাকআপ সংরক্ষিত হয়েছে")
                }.onFailure { e ->
                    onShowMessage("JSON সংরক্ষণ করা যায়নি: ${e.message ?: "ত্রুটি"}")
                }
            }
        }
    }

    val attendanceSpreadsheetImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = runCatching {
                    withContext(Dispatchers.IO) {
                        val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            ?: error("ফাইল পড়া যায়নি")
                        val existingByKey = AttendanceLocalStore.loadAllSavedMonths(ctx).associateBy { it.monthKey }
                        val (updatedMap, outcome) = AttendanceSyncCodec.importSpreadsheetBytes(
                            bytes = bytes,
                            existingMonthsByKey = existingByKey,
                            students = students,
                            settings = settings
                        )
                        if (outcome.importedRecordsCount > 0) {
                            updatedMap.values.forEach { mf ->
                                AttendanceLocalStore.saveMonth(ctx, mf, emitSignal = false)
                            }
                        }
                        outcome
                    }
                }
                res.onSuccess { outcome ->
                    if (outcome.importedRecordsCount > 0) {
                        LocalDataChangeBus.emitAreaChanged(LocalDataArea.ATTENDANCE)
                        monthFile = AttendanceLocalStore.loadMonth(ctx, activeYear, activeMonth)
                        onShowMessage(
                            "${bn(outcome.importedRecordsCount.toString())}টি হাজিরা এন্ট্রি (${bn(outcome.updatedMonthsCount.toString())} মাস) ইমপোর্ট হয়েছে"
                        )
                    } else {
                        onShowMessage("ফাইলে কোনো বৈধ হাজিরা তথ্য পাওয়া যায়নি")
                    }
                }.onFailure { e ->
                    onShowMessage("হাজিরা ইমপোর্ট করা যায়নি: ${e.message ?: "ত্রুটি"}")
                }
            }
        }
    }

    val attendanceJsonRestoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = runCatching {
                    withContext(Dispatchers.IO) {
                        val raw = ctx.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)
                            ?.use { it.readText() }
                            ?.removePrefix("\uFEFF")
                            ?: error("ফাইল পড়া যায়নি")
                        val root = JSONObject(raw)
                        val attObj = when {
                            root.has("months") -> root
                            root.optString("attendanceJson").isNotBlank() -> JSONObject(root.getString("attendanceJson"))
                            else -> error("ফাইলে হাজিরার JSON তথ্য নেই")
                        }
                        val count = attObj.optJSONArray("months")?.length() ?: 0
                        AttendanceLocalStore.restoreFromBackupJson(ctx, attObj, onlyIfNewer = false)
                        count
                    }
                }
                res.onSuccess { count ->
                    LocalDataChangeBus.emitAreaChanged(LocalDataArea.ATTENDANCE)
                    monthFile = AttendanceLocalStore.loadMonth(ctx, activeYear, activeMonth)
                    onShowMessage("${bn(count.toString())} মাসের হাজিরা JSON রিস্টোর হয়েছে")
                }.onFailure { e ->
                    onShowMessage("JSON রিস্টোর করা যায়নি: ${e.message ?: "ত্রুটি"}")
                }
            }
        }
    }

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
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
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
                                text = "রিটার্ন",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = IndigoOffice
                            )
                        }
                    }

                    // Drive / Offline / CSV / Excel Sync & Export Button
                    IconButton(
                        onClick = { showSyncAndExportDialog = true },
                        modifier = Modifier.testTag("attendance_top_sync_export_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudSync,
                            contentDescription = "ড্রাইভ, অফলাইন ও CSV/Excel সিঙ্ক",
                            tint = if (backupStatus.driveSyncBusy) TealPrimary else IndigoOffice
                        )
                    }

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
                        onOpenBreakdown = { targetIso ->
                            selectIsoDate(targetIso)
                            dailyBreakdownDateIso = targetIso
                            showDailyBreakdownDialog = true
                        },
                        onOpenSummaryModal = { bucketId ->
                            summaryEntryInitialBucketId = bucketId ?: buckets.firstOrNull()?.id ?: "pre4"
                            showSummaryEntryDialog = true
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

        // Bottom 3-Tab Segmented Bar synced with HorizontalPager
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                HorizontalDivider(color = SlateOutline.copy(alpha = 0.7f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp)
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

    if (showDailyBreakdownDialog) {
        val bdParsed = AttendanceEngine.parseIsoDate(dailyBreakdownDateIso)
        val bdMonthFile = if (bdParsed != null && (bdParsed.first != monthFile.year || bdParsed.second != monthFile.month)) {
            AttendanceLocalStore.loadMonth(ctx, bdParsed.first, bdParsed.second)
        } else {
            monthFile
        }
        val bdSnapshot = AttendanceEngine.resolveDailySchoolSnapshot(
            dateIso = dailyBreakdownDateIso,
            monthFile = bdMonthFile,
            students = students,
            settings = settings,
            buckets = buckets
        )
        AttendanceDailyClassBreakdownDialog(
            snapshot = bdSnapshot,
            onEditBucket = { bucketId ->
                showDailyBreakdownDialog = false
                selectIsoDate(dailyBreakdownDateIso)
                summaryEntryInitialBucketId = bucketId
                showSummaryEntryDialog = true
            },
            onDeleteBucket = { dIso, bId ->
                AttendanceLocalStore.deleteDailyRecord(ctx, dIso, bId)?.let { updated ->
                    if (updated.year == activeYear && updated.month == activeMonth) {
                        monthFile = updated
                    }
                }
                onShowMessage("হাজিরা এন্ট্রি মুছে ফেলা হয়েছে")
            },
            onDismiss = { showDailyBreakdownDialog = false }
        )
    }

    if (showSyncAndExportDialog) {
        val savedMonthSummaries = remember(monthFile, showSyncAndExportDialog) {
            AttendanceLocalStore.listSavedMonthSummaries(ctx)
        }
        AttendanceSyncAndExportDialog(
            currentMonthTitleBn = summary.monthTitleBn,
            currentMonthEntriesCount = monthFile.records.values.sumOf { it.size },
            savedMonthSummaries = savedMonthSummaries,
            backupStatus = backupStatus,
            onSyncDriveNow = onSyncDriveNow,
            onRestoreDriveNow = onRestoreDriveNow,
            onBackupLocalNow = onBackupLocalNow,
            onBackupCsvNow = onBackupCsvNow,
            onExportCsv = { allMonths ->
                val list = if (allMonths) {
                    AttendanceLocalStore.loadAllSavedMonths(ctx).ifEmpty { listOf(monthFile) }
                } else {
                    listOf(monthFile)
                }
                pendingCsvContent = AttendanceSyncCodec.exportMonthsToCsv(list, students, settings)
                val suffix = if (allMonths) "All" else returnMonthKey(activeYear, activeMonth)
                attendanceCsvExportLauncher.launch("Attendance_$suffix.csv")
            },
            onExportExcel = { allMonths ->
                val list = if (allMonths) {
                    AttendanceLocalStore.loadAllSavedMonths(ctx).ifEmpty { listOf(monthFile) }
                } else {
                    listOf(monthFile)
                }
                pendingXlsxBytes = AttendanceSyncCodec.exportAttendanceWorkbook(list, students, settings)
                val suffix = if (allMonths) "All" else returnMonthKey(activeYear, activeMonth)
                attendanceXlsxExportLauncher.launch("Attendance_$suffix.xlsx")
            },
            onImportSpreadsheet = {
                attendanceSpreadsheetImportLauncher.launch(
                    arrayOf(
                        "text/csv",
                        "text/comma-separated-values",
                        "text/plain",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                        "application/octet-stream",
                        "*/*"
                    )
                )
            },
            onExportAttendanceJson = {
                val allMonths = AttendanceLocalStore.loadAllSavedMonths(ctx).ifEmpty { listOf(monthFile) }
                pendingJsonContent = AttendanceSyncCodec.exportAttendanceOnlyJsonString(allMonths)
                attendanceJsonExportLauncher.launch("Attendance_Backup_${returnMonthKey(activeYear, activeMonth)}.json")
            },
            onImportAttendanceJson = {
                attendanceJsonRestoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            onDismiss = { showSyncAndExportDialog = false }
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
    onOpenBreakdown: (dateIso: String) -> Unit,
    onOpenSummaryModal: (bucketId: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val parsed = AttendanceEngine.parseIsoDate(dateIso) ?: Triple(monthFile.year, monthFile.month, 1)
    val dateTitleBn = "${bn(parsed.third.toString())} ${returnMonthNameBn(parsed.second)}, ${bn(parsed.first.toString())}"
    val weekdayBn = AttendanceEngine.weekdayShortBn(parsed.first, parsed.second, parsed.third)

    val daySnapshot = remember(dateIso, monthFile, students, settings, buckets) {
        AttendanceEngine.resolveDailySchoolSnapshot(
            dateIso = dateIso,
            monthFile = monthFile,
            students = students,
            settings = settings,
            buckets = buckets
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Compact Date Selector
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
                }
            }

            // Swipeable Whole-School Daily Dashboard Hero Card (swipe left/right for prev/next day, tap for class breakdown)
            AttendanceDailyDashboardCardPager(
                dateIso = dateIso,
                activeMonthFile = monthFile,
                buckets = buckets,
                students = students,
                settings = settings,
                onSelectDate = onSelectDate,
                onCardClick = onOpenBreakdown
            )

            // Compact Class Entry Status Strip (quick glance + tap any class pill to enter/edit)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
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
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "শ্রেণিভিত্তিক এন্ট্রি অবস্থা",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = SlateText
                        )
                        Text(
                            text = "সব বিস্তারিত দেখতে ওপরের কার্ডে ট্যাপ করুন",
                            fontSize = 10.sp,
                            color = SlateMuted
                        )
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        daySnapshot.classDetails.forEach { detail ->
                            val isEntered = detail.isEntered
                            val conflict = detail.conflict
                            val hasBothModes = conflict?.hasBothModes == true
                            val hasErrorState = conflict?.let { it.hasBothModes && (it.isMismatch || it.isSummaryOverridingStudentWise) } == true
                            Surface(
                                color = when {
                                    hasErrorState -> RoseBg
                                    hasBothModes -> AmberBg
                                    isEntered -> EmeraldSoft
                                    else -> SlateBg
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = when {
                                        hasErrorState -> RoseDanger.copy(alpha = 0.5f)
                                        hasBothModes -> AmberNotice.copy(alpha = 0.5f)
                                        isEntered -> EmeraldGrade.copy(alpha = 0.45f)
                                        else -> SlateOutline
                                    }
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onOpenSummaryModal(detail.bucket.id) }
                                    .testTag("attendance_daily_class_chip_${detail.bucket.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = when {
                                            hasErrorState -> Icons.Rounded.ErrorOutline
                                            hasBothModes -> Icons.Rounded.WarningAmber
                                            isEntered -> Icons.Rounded.CheckCircle
                                            else -> Icons.Rounded.Edit
                                        },
                                        contentDescription = null,
                                        tint = when {
                                            hasErrorState -> RoseDanger
                                            hasBothModes -> AmberNotice
                                            isEntered -> EmeraldGrade
                                            else -> SlateMuted
                                        },
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = if (isEntered) {
                                            "${detail.bucket.shortBn} (${bn(detail.present.total.toString())})"
                                        } else {
                                            detail.bucket.shortBn
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = when {
                                            hasErrorState -> RoseDanger
                                            hasBothModes -> AmberNotice
                                            isEntered -> EmeraldGrade
                                            else -> SlateMuted
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom-right FAB for adding daily attendance
        ExtendedFloatingActionButton(
            onClick = {
                val firstPending = daySnapshot.classDetails.firstOrNull { !it.isEntered }?.bucket?.id
                onOpenSummaryModal(firstPending)
            },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            },
            text = {
                Text(
                    text = "হাজিরা যোগ করুন",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            },
            containerColor = TealPrimary,
            contentColor = Color.White,
            shape = RoundedCornerShape(16.dp),
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
                .testTag("attendance_daily_add_fab_btn")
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
            .padding(horizontal = 12.dp, vertical = 8.dp),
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

    val savedConflict = remember(savedRecord, bucketStudents, settings) {
        AttendanceEngine.resolveConflictInfo(savedRecord, bucketStudents, settings)
    }

    var presentIds by remember(dateIso, selectedBucket.id, savedRecord, bucketStudents) {
        mutableStateOf(
            when {
                savedRecord != null && savedRecord.hasStudentWiseData ->
                    savedRecord.presentStudentIds
                else -> bucketStudents.map { it.id }.toSet()
            }
        )
    }

    var searchQuery by remember { mutableStateOf("") }
    var onlyAbsentFilter by remember { mutableStateOf(false) }

    val namedBucketCount = remember(bucketStudents) { bucketStudents.countNamed() }
    val livePresent = remember(presentIds, bucketStudents, settings) {
        var b = 0
        var g = 0
        bucketStudents.forEach { st ->
            if (st.hasName && st.id in presentIds) {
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
                                    text = "মোট ${bn(namedBucketCount.toString())} • উপস্থিত ${bn((livePresent.first + livePresent.second).toString())} (ছাত্র ${bn(livePresent.first.toString())}, ছাত্রী ${bn(livePresent.second.toString())})",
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

                        // Dual-Mode Warning / Error Banner inside Student-Wise Header
                        if (savedRecord != null && savedRecord.hasSummaryTotalData) {
                            val sm = AttendanceEngine.resolveSummaryTotalCounts(savedRecord) ?: AttendanceMetricTriple()
                            val hasSw = savedRecord.hasStudentWiseData
                            val liveMismatch = hasSw && (livePresent.first != sm.boys || livePresent.second != sm.girls)
                            val isErrState = liveMismatch || (savedConflict?.isSummaryOverridingStudentWise == true)
                            Surface(
                                color = if (isErrState) RoseBg else AmberBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (isErrState) RoseDanger.copy(alpha = 0.5f) else AmberBorder
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("attendance_student_conflict_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isErrState) Icons.Rounded.ErrorOutline else Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = if (isErrState) RoseDanger else AmberNotice,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = when {
                                            liveMismatch ->
                                                "ত্রুটি (গরমিল): দৈনিক মোটে (ছাত্র ${bn(sm.boys.toString())}, ছাত্রী ${bn(sm.girls.toString())}) ও শিক্ষার্থীভিত্তিকে (ছাত্র ${bn(livePresent.first.toString())}, ছাত্রী ${bn(livePresent.second.toString())}) অমিল! বর্তমানে সর্বশেষ '${savedRecord.mode.labelBn}' ব্যবহৃত হচ্ছে।"
                                            hasSw ->
                                                "ত্রুটি/সতর্কতা: শিক্ষার্থীভিত্তিক তথ্য সংরক্ষিত রেখে সর্বশেষ 'দৈনিক মোট' (ছাত্র ${bn(sm.boys.toString())}, ছাত্রী ${bn(sm.girls.toString())}) ব্যবহৃত হচ্ছে। এডিট করে সেভ করলে শিক্ষার্থীভিত্তিক সর্বশেষ হবে।"
                                            else ->
                                                "সতর্কতা: এই তারিখে 'দৈনিক মোট' (ছাত্র ${bn(sm.boys.toString())}, ছাত্রী ${bn(sm.girls.toString())}) এন্ট্রি আছে। শিক্ষার্থীভিত্তিক সেভ করলে সর্বশেষ হিসেবে এটিই ব্যবহৃত হবে।"
                                        },
                                        fontSize = 11.sp,
                                        color = if (isErrState) RoseDanger else SlateText,
                                        lineHeight = 14.5.sp
                                    )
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
                                color = when {
                                    !st.hasName -> SlateBg
                                    isPresent -> TealSoft
                                    else -> RoseBg
                                },
                                shape = RoundedCornerShape(9.dp)
                            ) {
                                Text(
                                    text = if (st.roll > 0) bn(st.roll.toString().padStart(2, '0')) else "—",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = when {
                                        !st.hasName -> SlateMuted
                                        isPresent -> TealPrimary
                                        else -> RoseDanger
                                    },
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }

                            // Name + compact gender/4+/5+ indicator
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (st.hasName) st.name else "নাম নেই",
                                    fontWeight = if (st.hasName) FontWeight.SemiBold else FontWeight.Normal,
                                    fontSize = 13.sp,
                                    color = if (st.hasName) SlateText else SlateMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (st.hasName) {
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
                                } else {
                                    Text(
                                        text = "গণনায় ধরা হচ্ছে না",
                                        fontSize = 10.sp,
                                        color = SlateMuted
                                    )
                                }
                            }

                            if (st.hasName) {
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
                            } else {
                                Surface(
                                    color = SlateBg,
                                    border = BorderStroke(1.dp, SlateOutline),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "ফাঁকা রোল",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = SlateMuted,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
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
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Button(
                    onClick = {
                        val rec = AttendanceEngine.buildStudentWiseRecord(
                            dateIso = dateIso,
                            bucketId = selectedBucket.id,
                            enrolledStudents = bucketStudents,
                            presentStudentIds = presentIds,
                            settings = settings,
                            existingRecord = savedRecord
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
