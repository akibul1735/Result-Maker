package com.kgps.result.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EventSeat
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TableView
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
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
import com.kgps.result.DashboardQuickToolId
import com.kgps.result.DashboardToolUsageStore
import com.kgps.result.PdfGen
import com.kgps.result.ReportSummaryColumn
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.activeClassIds
import com.kgps.result.backup.AutoBackupStatus
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.cloud.TeacherPermissions
import com.kgps.result.fmt
import com.kgps.result.hasName
import com.kgps.result.partitionQuickTools
import com.kgps.result.ui.components.BatchReportDialog
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.HeroTealGradientColors
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.SkyInfo
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

@Composable
fun DashboardScreen(
    students: List<Student>,
    settings: Settings,
    selectedClass: Int,
    permissions: TeacherPermissions,
    isAdmin: Boolean,
    pendingRequestCount: Int,
    backupStatus: AutoBackupStatus,
    includeClassHighest: Boolean = false,
    onToggleClassHighest: (Boolean) -> Unit = {},
    includeSummaryTable: Boolean = false,
    summaryColumns: List<ReportSummaryColumn> = ReportSummaryColumn.DEFAULT_SELECTED,
    onToggleSummaryTable: (Boolean) -> Unit = {},
    onUpdateSummaryColumns: (List<ReportSummaryColumn>) -> Unit = {},
    reportDesign: com.kgps.result.ReportCardDesign = com.kgps.result.ReportCardDesign.BOOKLET_4PAGE,
    onChangeReportDesign: (com.kgps.result.ReportCardDesign) -> Unit = {},
    singleTerm: Int = 1,
    onChangeSingleTerm: (Int) -> Unit = {},
    onOpenApprovals: () -> Unit,
    onOpenSettings: () -> Unit,
    onCsvImport: () -> Unit,
    onBasicStudentImport: () -> Unit = {},
    onOpenBirthCertScan: () -> Unit = {},
    onBatchEdit: () -> Unit,
    onAiScan: () -> Unit,
    onAllPdf: () -> Unit,
    onOpenBlankSheetPdf: () -> Unit = {},
    onOpenSeatPlanPdf: () -> Unit = {},
    onOpenTabulationPdf: () -> Unit = {},
    onOpenAdmitCardPdf: () -> Unit = {},
    onOpenTestimonialPdf: () -> Unit = {},
    onOpenMonthlyReturnPdf: () -> Unit = {},
    onOpenChildSurvey: () -> Unit = {},
    onOpenAttendance: () -> Unit = {},
    onOpenAgeCalculator: () -> Unit = {},
    onPrintBatch: (List<Student>, String, com.kgps.result.BatchPdfStepOptions) -> Unit,
    onExportBatchPdf: (List<Student>, String, com.kgps.result.BatchPdfStepOptions) -> Unit,
    onEmailBatchPdf: (List<Student>, String, com.kgps.result.BatchPdfStepOptions) -> Unit = { _, _, _ -> },
    onBackupNowAll: () -> Unit,
    onOpenStudent: (Student) -> Unit,
    onPreviewStudent: (Student) -> Unit,
    onOpenSheetInClass: (Int) -> Unit,
    onOpenOfficeHub: () -> Unit = {},
    changeLogs: List<com.kgps.result.ActivityChangeLogEntry> = emptyList(),
    onRestoreChangeLog: (com.kgps.result.ActivityChangeLogEntry) -> Unit = {},
    onEditChangeLogValue: (com.kgps.result.ActivityChangeLogEntry, String, (String?) -> Unit) -> Unit = { _, _, done -> done(null) },
    rawImportRecords: List<com.kgps.result.backup.RawImportRecord> = emptyList(),
    rawImportDriveStatus: com.kgps.result.backup.RawImportDriveStatus = com.kgps.result.backup.RawImportDriveStatus(),
    onSyncRawImportBackup: () -> Unit = {},
    onDeleteRawImportRecord: (String) -> Unit = {},
    statusMessage: String? = null
) {
    val context = LocalContext.current
    val availableClassIds = remember(settings.customClasses) { activeClassIds(settings) }
    val visibleClasses = remember(permissions, availableClassIds) { permissions.effectiveClasses(availableClassIds) }
    var classFilter by rememberSaveable(visibleClasses) { mutableStateOf<Int?>(null) }
    var termFilter by rememberSaveable { mutableIntStateOf(0) }
    var activeAnalyticsTab by rememberSaveable { mutableStateOf(DashboardAnalyticsTab.MERIT) }
    var showMoreTools by rememberSaveable { mutableStateOf(false) }
    var showBatchDialog by rememberSaveable { mutableStateOf(false) }
    var showImportChooserDialog by remember { mutableStateOf(false) }
    var showTieDialog by remember { mutableStateOf(false) }
    var selectedGradeForDialog by remember { mutableStateOf<String?>(null) }
    val sessionToolUsageStats = remember(context) { DashboardToolUsageStore.getSessionSnapshotStats(context) }

    val allowedStudentCount = remember(students, visibleClasses) {
        val allowed = visibleClasses.toSet()
        students.count { it.cls in allowed && it.hasName }
    }
    val studentCountsByClass = remember(students, visibleClasses) {
        val allowed = visibleClasses.toSet()
        students.filter { it.cls in allowed && it.hasName }.groupingBy { it.cls }.eachCount()
    }

    val summaryState = produceState<DashboardSummary?>(
        initialValue = null,
        students,
        visibleClasses,
        classFilter,
        termFilter,
        permissions,
        settings
    ) {
        value = withContext(Dispatchers.Default) {
            buildDashboardSummary(
                allStudents = students,
                visibleClasses = visibleClasses,
                classFilter = classFilter,
                termFilter = termFilter,
                permissions = permissions,
                rules = settings.resultRules,
                settings = settings
            )
        }
    }
    val summary = summaryState.value ?: remember(visibleClasses, classFilter, termFilter, permissions, settings) {
        buildDashboardSummary(
            allStudents = if (students.size <= 120) students else emptyList(),
            visibleClasses = visibleClasses,
            classFilter = classFilter,
            termFilter = termFilter,
            permissions = permissions,
            rules = settings.resultRules,
            settings = settings
        )
    }

    val isRestricted = !isAdmin && (
        !permissions.allClasses ||
            !permissions.allSubjects ||
            !permissions.canManageStudents ||
            !permissions.canEditAttendance ||
            !permissions.canExportPdf
        )
    val canScanSheet = permissions.canManageStudents ||
        permissions.allSubjects ||
        permissions.effectiveSubjects().isNotEmpty()
    val canOpenSheet = permissions.canEditAttendance ||
        permissions.canManageStudents ||
        permissions.allSubjects ||
        permissions.effectiveSubjects().isNotEmpty() ||
        permissions.canViewOtherSubjects
    val showSubjectRestrictionNote = !permissions.allSubjects && !permissions.canViewOtherSubjects

    val termLabel = when (termFilter) {
        1 -> "১ম প্রান্তিক"
        2 -> "২য় প্রান্তিক"
        3 -> "৩য় প্রান্তিক"
        else -> "চূড়ান্ত মূল্যায়ন"
    }

    val allToolSpecs = remember(
        permissions,
        canScanSheet,
        onBatchEdit,
        onAiScan,
        onOpenBirthCertScan,
        onOpenBlankSheetPdf,
        onOpenSeatPlanPdf,
        onOpenTabulationPdf,
        onOpenAdmitCardPdf,
        onOpenTestimonialPdf,
        onOpenMonthlyReturnPdf,
        onOpenChildSurvey
    ) {
        buildList {
            if (permissions.canExportPdf) {
                add(
                    QuickToolSpec(
                        id = DashboardQuickToolId.TABULATION_PDF,
                        icon = Icons.Rounded.TableView,
                        shortTitle = "ফলাফল টেবিল",
                        title = "ফলাফল টেবিল",
                        subtitle = "ট্যাবুলেশন PDF",
                        tint = IndigoOffice,
                        testTag = "dash_tabulation_pdf_btn",
                        onClick = onOpenTabulationPdf
                    )
                )
                add(
                    QuickToolSpec(
                        id = DashboardQuickToolId.ADMIT_CARD_PDF,
                        icon = Icons.Rounded.Badge,
                        shortTitle = "প্রবেশপত্র",
                        title = "প্রবেশপত্র",
                        subtitle = "রুটিনসহ Admit",
                        tint = IndigoOffice,
                        testTag = "dash_admit_card_pdf_btn",
                        onClick = onOpenAdmitCardPdf
                    )
                )
                add(
                    QuickToolSpec(
                        id = DashboardQuickToolId.BLANK_SHEET_PDF,
                        icon = Icons.Rounded.TableChart,
                        shortTitle = "ফাঁকা ফর্ম",
                        title = "ফাঁকা ফর্ম PDF",
                        subtitle = "হাতে লেখার শিট",
                        tint = TealDark,
                        testTag = "dash_blank_sheet_pdf_btn",
                        onClick = onOpenBlankSheetPdf
                    )
                )
            }
            if (canScanSheet) {
                add(
                    QuickToolSpec(
                        id = DashboardQuickToolId.AI_SCAN,
                        icon = Icons.Rounded.DocumentScanner,
                        shortTitle = "AI স্ক্যান",
                        title = "AI ছবি স্ক্যান",
                        subtitle = "নম্বরপত্র স্ক্যান",
                        tint = EmeraldGrade,
                        testTag = "dash_ai_scan_btn",
                        onClick = onAiScan
                    )
                )
            }
            if (permissions.canExportPdf) {
                add(
                    QuickToolSpec(
                        id = DashboardQuickToolId.REPORT_CARD,
                        icon = Icons.Rounded.LibraryBooks,
                        shortTitle = "রিপোর্ট কার্ড",
                        title = "রিপোর্ট কার্ড",
                        subtitle = "ব্যাচ ও সব শ্রেণির PDF",
                        tint = AmberNotice,
                        testTag = "dash_batch_print_btn",
                        onClick = { showBatchDialog = true }
                    )
                )
                add(
                    QuickToolSpec(
                        id = DashboardQuickToolId.SEAT_PLAN_PDF,
                        icon = Icons.Rounded.EventSeat,
                        shortTitle = "আসন বিন্যাস",
                        title = "আসন বিন্যাস",
                        subtitle = "সিট প্ল্যান PDF",
                        tint = SkyInfo,
                        testTag = "dash_seat_plan_pdf_btn",
                        onClick = onOpenSeatPlanPdf
                    )
                )
                add(
                    QuickToolSpec(
                        id = DashboardQuickToolId.TESTIMONIAL_PDF,
                        icon = Icons.Rounded.WorkspacePremium,
                        shortTitle = "প্রশংসাপত্র",
                        title = "প্রশংসাপত্র মেকার",
                        subtitle = "প্রশংসাপত্র ও প্রত্যয়ন",
                        tint = EmeraldGrade,
                        testTag = "dash_testimonial_pdf_btn",
                        onClick = onOpenTestimonialPdf
                    )
                )
                add(
                    QuickToolSpec(
                        id = DashboardQuickToolId.MONTHLY_RETURN_PDF,
                        icon = Icons.Rounded.Description,
                        shortTitle = "মাসিক রিটার্ন",
                        title = "মাসিক রিটার্ন",
                        subtitle = "বিদ্যালয়ের বিবরণী PDF",
                        tint = IndigoOffice,
                        testTag = "dash_monthly_return_pdf_btn",
                        onClick = onOpenMonthlyReturnPdf
                    )
                )
            }
            if (permissions.canManageStudents) {
                add(
                    QuickToolSpec(
                        id = DashboardQuickToolId.BATCH_EDIT,
                        icon = Icons.Rounded.EditNote,
                        shortTitle = "ব্যাচ আপডেট",
                        title = "ব্যাচ আপডেট",
                        subtitle = "একসাথে তথ্য",
                        tint = SkyInfo,
                        testTag = "dash_batch_edit_btn",
                        onClick = onBatchEdit
                    )
                )
                add(
                    QuickToolSpec(
                        id = DashboardQuickToolId.DATA_IMPORT,
                        icon = Icons.Rounded.UploadFile,
                        shortTitle = "তথ্য ইমপোর্ট",
                        title = "তথ্য ইমপোর্ট",
                        subtitle = "CSV ও বেসিক প্রোফাইল",
                        tint = TealPrimary,
                        testTag = "dash_import_tools_btn",
                        onClick = { showImportChooserDialog = true }
                    )
                )
                add(
                    QuickToolSpec(
                        id = DashboardQuickToolId.BIRTH_CERT_SCAN,
                        icon = Icons.Rounded.QrCodeScanner,
                        shortTitle = "জন্ম নিবন্ধন",
                        title = "জন্ম নিবন্ধন স্ক্যান",
                        subtitle = "সনদ থেকে শিক্ষার্থী যোগ",
                        tint = SkyInfo,
                        testTag = "dash_birth_cert_scan_btn",
                        onClick = onOpenBirthCertScan
                    )
                )
            }
            add(
                QuickToolSpec(
                    id = DashboardQuickToolId.CHILD_SURVEY,
                    icon = Icons.Rounded.FamilyRestroom,
                    shortTitle = "শিশু জরিপ",
                    title = "শিশু জরিপ ও খানা",
                    subtitle = "বার্ষিক জরিপ ও সরকারি ছক",
                    tint = TealPrimary,
                    testTag = "dash_child_survey_btn",
                    onClick = onOpenChildSurvey
                )
            )
            add(
                QuickToolSpec(
                    id = DashboardQuickToolId.ATTENDANCE,
                    icon = Icons.AutoMirrored.Rounded.FactCheck,
                    shortTitle = "দৈনিক হাজিরা",
                    title = "হাজিরা ও মাসিক প্রতিবেদন",
                    subtitle = "দৈনিক উপস্থিতি, গড় ও PDF",
                    tint = EmeraldGrade,
                    testTag = "dash_attendance_btn",
                    onClick = onOpenAttendance
                )
            )
            add(
                QuickToolSpec(
                    id = DashboardQuickToolId.AGE_CALCULATOR,
                    icon = Icons.Rounded.DateRange,
                    shortTitle = "বয়স হিসাব",
                    title = "বয়স ও তারিখ ক্যালকুলেটর",
                    subtitle = "বয়স, তুলনা ও তারিখ ব্যবধান",
                    tint = TealPrimary,
                    testTag = "dash_age_calc_btn",
                    onClick = onOpenAgeCalculator
                )
            )
        }
    }

    val (primaryTools, moreTools) = remember(allToolSpecs, sessionToolUsageStats) {
        val specMap = allToolSpecs.associateBy { it.id }
        val (topIds, restIds) = partitionQuickTools(
            availableIds = allToolSpecs.map { it.id },
            stats = sessionToolUsageStats,
            primaryLimit = 4
        )
        topIds.mapNotNull { specMap[it] } to restIds.mapNotNull { specMap[it] }
    }

    val handleToolClick: (QuickToolSpec) -> Unit = { spec ->
        DashboardToolUsageStore.recordUsage(context, spec.id)
        spec.onClick()
    }

    var showFloatingScopeBar by remember { mutableStateOf(true) }
    val compactListState = rememberLazyListState()
    val wideLeftScrollState = rememberScrollState()
    val wideRightScrollState = rememberScrollState()

    LaunchedEffect(classFilter, termFilter, activeAnalyticsTab) {
        showFloatingScopeBar = true
    }

    LaunchedEffect(compactListState) {
        snapshotFlow {
            compactListState.firstVisibleItemIndex == 0 && compactListState.firstVisibleItemScrollOffset <= 10
        }.collect { atTop ->
            if (atTop) showFloatingScopeBar = true
        }
    }

    LaunchedEffect(wideLeftScrollState, wideRightScrollState) {
        snapshotFlow { wideLeftScrollState.value <= 10 && wideRightScrollState.value <= 10 }
            .collect { atTop ->
                if (atTop) showFloatingScopeBar = true
            }
    }

    val scopeBarNestedScroll = remember {
        var accumulatedDelta = 0f
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                val dy = consumed.y
                if (kotlin.math.abs(dy) > 0.5f) {
                    accumulatedDelta = if ((accumulatedDelta > 0f && dy > 0f) || (accumulatedDelta < 0f && dy < 0f)) {
                        accumulatedDelta + dy
                    } else {
                        dy
                    }
                    if (accumulatedDelta < -24f) {
                        showFloatingScopeBar = false
                        accumulatedDelta = 0f
                    } else if (accumulatedDelta > 24f) {
                        showFloatingScopeBar = true
                        accumulatedDelta = 0f
                    }
                }
                return Offset.Zero
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scopeBarNestedScroll),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWideLayout = maxWidth >= 760.dp

        if (isWideLayout && visibleClasses.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .widthIn(max = 1080.dp)
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.45f)
                        .verticalScroll(wideLeftScrollState)
                        .padding(bottom = 78.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isAdmin && pendingRequestCount > 0) {
                        PendingApprovalsBanner(pendingRequestCount, onOpenApprovals)
                    }
                    DashboardHeroCard(
                        settings = settings,
                        totalStudents = allowedStudentCount,
                        evaluatedCount = summary.evaluatedInScope,
                        classCount = visibleClasses.size,
                        avgAttendancePct = summary.avgAttendancePct,
                        isRestricted = isRestricted,
                        permissionsSummary = permissions.summaryBn()
                    )
                    QuickActionsCard(
                        primaryTools = primaryTools,
                        moreTools = moreTools,
                        showMoreTools = showMoreTools,
                        onToggleMore = { showMoreTools = !showMoreTools },
                        onOpenOfficeHub = onOpenOfficeHub,
                        onToolClick = handleToolClick
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(0.55f)
                        .verticalScroll(wideRightScrollState)
                        .padding(bottom = 78.dp)
                ) {
                    DashboardAnalyticsCard(
                        summary = summary,
                        termLabel = termLabel,
                        showClassBreakdown = classFilter == null,
                        canPreviewReport = permissions.canExportPdf,
                        canOpenSheet = canOpenSheet,
                        showSubjectRestrictionNote = showSubjectRestrictionNote,
                        activeTab = activeAnalyticsTab,
                        onSelectTab = { activeAnalyticsTab = it },
                        onSelectClassFilter = { classFilter = it },
                        onOpenStudent = onOpenStudent,
                        onPreviewStudent = onPreviewStudent,
                        onOpenBatchSheet = onOpenSheetInClass,
                        onOpenTieDetails = { showTieDialog = true },
                        onOpenGradeDetails = { selectedGradeForDialog = it },
                        changeLogs = changeLogs,
                        allStudents = students,
                        settings = settings,
                        onRestoreChangeLog = onRestoreChangeLog,
                        onEditChangeLogValue = onEditChangeLogValue,
                        rawImportRecords = rawImportRecords,
                        rawImportDriveStatus = rawImportDriveStatus,
                        onSyncRawImportBackup = onSyncRawImportBackup,
                        onDeleteRawImportRecord = onDeleteRawImportRecord
                    )
                }
            }
        } else {
            LazyColumn(
                state = compactListState,
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = 8.dp,
                    bottom = if (visibleClasses.isNotEmpty()) 82.dp else 20.dp
                )
            ) {
                if (isAdmin && pendingRequestCount > 0) {
                    item(key = "admin_requests") {
                        PendingApprovalsBanner(pendingRequestCount, onOpenApprovals)
                    }
                }

                item(key = "hero_summary") {
                    DashboardHeroCard(
                        settings = settings,
                        totalStudents = allowedStudentCount,
                        evaluatedCount = summary.evaluatedInScope,
                        classCount = visibleClasses.size,
                        avgAttendancePct = summary.avgAttendancePct,
                        isRestricted = isRestricted,
                        permissionsSummary = permissions.summaryBn()
                    )
                }

                if (visibleClasses.isEmpty()) {
                    item(key = "no_class_access") {
                        NoClassAccessCard()
                    }
                    return@LazyColumn
                }

                item(key = "quick_tools") {
                    QuickActionsCard(
                        primaryTools = primaryTools,
                        moreTools = moreTools,
                        showMoreTools = showMoreTools,
                        onToggleMore = { showMoreTools = !showMoreTools },
                        onOpenOfficeHub = onOpenOfficeHub,
                        onToolClick = handleToolClick
                    )
                }

                item(key = "analytics_tabs") {
                    DashboardAnalyticsCard(
                        summary = summary,
                        termLabel = termLabel,
                        showClassBreakdown = classFilter == null,
                        canPreviewReport = permissions.canExportPdf,
                        canOpenSheet = canOpenSheet,
                        showSubjectRestrictionNote = showSubjectRestrictionNote,
                        activeTab = activeAnalyticsTab,
                        onSelectTab = { activeAnalyticsTab = it },
                        onSelectClassFilter = { classFilter = it },
                        onOpenStudent = onOpenStudent,
                        onPreviewStudent = onPreviewStudent,
                        onOpenBatchSheet = onOpenSheetInClass,
                        onOpenTieDetails = { showTieDialog = true },
                        onOpenGradeDetails = { selectedGradeForDialog = it },
                        changeLogs = changeLogs,
                        allStudents = students,
                        settings = settings,
                        onRestoreChangeLog = onRestoreChangeLog,
                        onEditChangeLogValue = onEditChangeLogValue,
                        rawImportRecords = rawImportRecords,
                        rawImportDriveStatus = rawImportDriveStatus,
                        onSyncRawImportBackup = onSyncRawImportBackup,
                        onDeleteRawImportRecord = onDeleteRawImportRecord
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = visibleClasses.isNotEmpty() && showFloatingScopeBar,
            enter = slideInVertically(tween(200)) { it } + fadeIn(tween(180)),
            exit = slideOutVertically(tween(180)) { it } + fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            FloatingDashboardScopeBar(
                settings = settings,
                visibleClasses = visibleClasses,
                totalStudents = allowedStudentCount,
                studentCountsByClass = studentCountsByClass,
                classFilter = classFilter,
                termFilter = termFilter,
                onSelectClass = { classFilter = it },
                onSelectTerm = { termFilter = it }
            )
        }
    }

    if (showTieDialog) {
        TotalMarksTieDetailsDialog(
            tieGroups = summary.tieGroups,
            termLabel = termLabel,
            settings = settings,
            canPreviewReport = permissions.canExportPdf,
            onOpenStudent = onOpenStudent,
            onPreviewStudent = onPreviewStudent,
            onDismiss = { showTieDialog = false }
        )
    }

    selectedGradeForDialog?.let { activeGrade ->
        val scopeLabel = classFilter?.let { "${classNameBn(it, settings)} শ্রেণি" } ?: "সব শ্রেণি"
        DashboardGradeStudentsDialog(
            selectedGrade = activeGrade,
            studentsByGrade = summary.studentsByGrade,
            scopeLabel = scopeLabel,
            termLabel = termLabel,
            settings = settings,
            canPreviewReport = permissions.canExportPdf,
            onSelectGrade = { selectedGradeForDialog = it },
            onOpenStudent = onOpenStudent,
            onPreviewStudent = onPreviewStudent,
            onDismiss = { selectedGradeForDialog = null }
        )
    }

    if (showBatchDialog) {
        val sortedAllowedStudents = remember(students, visibleClasses) {
            val allowed = visibleClasses.toSet()
            students.filter { it.cls in allowed }.sortedWith(compareBy({ it.cls }, { it.roll }))
        }
        BatchReportDialog(
            sortedStudents = sortedAllowedStudents,
            initialClass = classFilter ?: selectedClass,
            settings = settings,
            reportDesign = reportDesign,
            onChangeReportDesign = onChangeReportDesign,
            singleTerm = singleTerm,
            onChangeSingleTerm = onChangeSingleTerm,
            includeClassHighest = includeClassHighest,
            onToggleClassHighest = onToggleClassHighest,
            includeSummaryTable = includeSummaryTable,
            summaryColumns = summaryColumns,
            onToggleSummaryTable = onToggleSummaryTable,
            onUpdateSummaryColumns = onUpdateSummaryColumns,
            onPrintBatch = onPrintBatch,
            onExportBatchPdf = onExportBatchPdf,
            onEmailBatchPdf = onEmailBatchPdf,
            statusMessage = statusMessage,
            onDismiss = { showBatchDialog = false }
        )
    }

    if (showImportChooserDialog) {
        ImportToolsChooserDialog(
            onSelectCsvImport = {
                showImportChooserDialog = false
                onCsvImport()
            },
            onSelectBasicImport = {
                showImportChooserDialog = false
                onBasicStudentImport()
            },
            onDismiss = { showImportChooserDialog = false }
        )
    }
}

@Composable
private fun PendingApprovalsBanner(
    pendingRequestCount: Int,
    onOpenApprovals: () -> Unit
) {
    Surface(
        color = AmberBg,
        border = BorderStroke(1.dp, AmberBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenApprovals() }
            .testTag("dash_pending_approvals_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.HourglassTop, contentDescription = null, tint = AmberNotice, modifier = Modifier.size(18.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "${bn(pendingRequestCount.toString())} জন নতুন শিক্ষক অনুমোদনের অপেক্ষায়",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    color = AmberNotice
                )
                Text(
                    "অনুমতি নির্ধারণ করে অনুমোদন করতে ট্যাপ করুন",
                    fontSize = 10.5.sp,
                    color = SlateText
                )
            }
            Button(
                onClick = onOpenApprovals,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(9.dp)
            ) {
                Text("দেখুন", fontSize = 11.5.sp)
            }
        }
    }
}

@Composable
private fun DashboardHeroCard(
    settings: Settings,
    totalStudents: Int,
    evaluatedCount: Int,
    classCount: Int,
    avgAttendancePct: Double?,
    isRestricted: Boolean,
    permissionsSummary: String
) {
    val context = LocalContext.current
    val logoBitmap = remember(context) {
        PdfGen.resolveLogoBitmap(context, "color")
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF115E59),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(colors = HeroTealGradientColors))
                .drawBehind {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.06f),
                        radius = size.height * 0.65f,
                        center = Offset(size.width * 0.92f, size.height * 0.12f)
                    )
                    drawCircle(
                        color = Color(0xFFCCFBF1).copy(alpha = 0.07f),
                        radius = size.height * 0.42f,
                        center = Offset(size.width * 0.08f, size.height * 0.95f)
                    )
                }
                .padding(horizontal = 13.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = if (logoBitmap != null) Color.White else Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = if (logoBitmap != null) 0.45f else 0.22f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        if (logoBitmap != null) {
                            Image(
                                bitmap = logoBitmap.asImageBitmap(),
                                contentDescription = "বিদ্যালয়ের লোগো",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp)
                            )
                        } else {
                            Icon(
                                Icons.Rounded.School,
                                contentDescription = "বিদ্যালয়",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = settings.school.ifBlank { "বিদ্যালয়ের নাম নির্ধারিত নয়" },
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append("শিক্ষাবর্ষ ${bn(settings.year)}")
                            if (settings.schoolAddress.isNotBlank()) append(" · ${settings.schoolAddress}")
                        },
                        fontSize = 10.5.sp,
                        color = Color.White.copy(alpha = 0.84f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isRestricted) {
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "অ্যাক্সেস: $permissionsSummary",
                        fontSize = 10.5.sp,
                        color = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Surface(
                color = Color.White.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeroKpiCell(bn(totalStudents.toString()), "মোট শিক্ষার্থী", Modifier.weight(1f))
                    HeroKpiDivider()
                    HeroKpiCell(bn(evaluatedCount.toString()), "মূল্যায়িত", Modifier.weight(1f))
                    HeroKpiDivider()
                    HeroKpiCell(bn(classCount.toString()), "শ্রেণি", Modifier.weight(1f))
                    HeroKpiDivider()
                    HeroKpiCell(avgAttendancePct?.let { "${fmt(it)}%" } ?: "—", "গড় উপস্থিতি", Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun HeroKpiCell(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(
            text = value,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = Color.White,
            maxLines = 1
        )
        Text(
            text = label,
            fontSize = 9.5.sp,
            color = Color(0xFFCCFBF1).copy(alpha = 0.92f),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HeroKpiDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(24.dp)
            .background(Color.White.copy(alpha = 0.2f))
    )
}

@Composable
private fun FloatingDashboardScopeBar(
    settings: Settings,
    visibleClasses: List<Int>,
    totalStudents: Int,
    studentCountsByClass: Map<Int, Int>,
    classFilter: Int?,
    termFilter: Int,
    onSelectClass: (Int?) -> Unit,
    onSelectTerm: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var classMenuOpen by remember { mutableStateOf(false) }
    var termMenuOpen by remember { mutableStateOf(false) }

    val selectedClassLabel = classFilter?.let { "${classNameBn(it, settings)} শ্রেণি" } ?: "সব শ্রেণি"
    val termOptions = listOf(
        0 to "চূড়ান্ত মূল্যায়ন",
        1 to "১ম প্রান্তিক",
        2 to "২য় প্রান্তিক",
        3 to "৩য় প্রান্তিক"
    )
    val selectedTermLabel = termOptions.firstOrNull { it.first == termFilter }?.second ?: "চূড়ান্ত মূল্যায়ন"

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, TealContainer),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .testTag("dash_floating_scope_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                Surface(
                    onClick = { classMenuOpen = true },
                    color = TealSoft,
                    border = BorderStroke(1.dp, TealContainer),
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 42.dp)
                        .testTag("dash_floating_class_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 9.dp, end = 5.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Rounded.School,
                            contentDescription = "শ্রেণি নির্বাচন",
                            tint = TealPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = selectedClassLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = TealDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            Icons.Rounded.ArrowDropDown,
                            contentDescription = null,
                            tint = TealDark,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                DropdownMenu(
                    expanded = classMenuOpen,
                    onDismissRequest = { classMenuOpen = false }
                ) {
                    val isAllSelected = classFilter == null
                    DropdownMenuItem(
                        modifier = Modifier.background(if (isAllSelected) TealContainer else Color.Transparent),
                        text = {
                            Text(
                                text = "সব শ্রেণি (${bn(totalStudents.toString())} জন)",
                                fontWeight = if (isAllSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isAllSelected) TealDark else SlateText
                            )
                        },
                        trailingIcon = if (isAllSelected) {
                            { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(16.dp)) }
                        } else null,
                        onClick = {
                            onSelectClass(null)
                            classMenuOpen = false
                        }
                    )
                    visibleClasses.forEach { c ->
                        val isSelected = classFilter == c
                        val cCount = studentCountsByClass[c] ?: 0
                        DropdownMenuItem(
                            modifier = Modifier.background(if (isSelected) TealContainer else Color.Transparent),
                            text = {
                                Text(
                                    text = "${classNameBn(c, settings)} শ্রেণি (${bn(cCount.toString())} জন)",
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) TealDark else SlateText
                                )
                            },
                            trailingIcon = if (isSelected) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(16.dp)) }
                            } else null,
                            onClick = {
                                onSelectClass(c)
                                classMenuOpen = false
                            }
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1.1f)) {
                Surface(
                    onClick = { termMenuOpen = true },
                    color = SlateBg,
                    border = BorderStroke(1.dp, SlateOutline),
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 42.dp)
                        .testTag("dash_floating_term_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 9.dp, end = 5.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Rounded.DateRange,
                            contentDescription = "প্রান্তিক নির্বাচন",
                            tint = TealPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = selectedTermLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = SlateText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            Icons.Rounded.ArrowDropDown,
                            contentDescription = null,
                            tint = SlateMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                DropdownMenu(
                    expanded = termMenuOpen,
                    onDismissRequest = { termMenuOpen = false }
                ) {
                    termOptions.forEach { (t, lbl) ->
                        val isSelected = termFilter == t
                        DropdownMenuItem(
                            modifier = Modifier.background(if (isSelected) TealContainer else Color.Transparent),
                            text = {
                                Text(
                                    text = lbl,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) TealDark else SlateText
                                )
                            },
                            trailingIcon = if (isSelected) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(16.dp)) }
                            } else null,
                            onClick = {
                                onSelectTerm(t)
                                termMenuOpen = false
                            }
                        )
                    }
                }
            }
        }
    }
}

private data class QuickToolSpec(
    val id: DashboardQuickToolId,
    val icon: ImageVector,
    val shortTitle: String,
    val title: String,
    val subtitle: String,
    val tint: Color,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
private fun QuickActionsCard(
    primaryTools: List<QuickToolSpec>,
    moreTools: List<QuickToolSpec>,
    showMoreTools: Boolean,
    onToggleMore: () -> Unit,
    onOpenOfficeHub: () -> Unit,
    onToolClick: (QuickToolSpec) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.85f)),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "দ্রুত কাজ",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = SlateText
                    )
                    Surface(
                        color = TealSoft,
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = TealPrimary,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "বেশি ব্যবহৃত",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TealDark
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Surface(
                        onClick = onOpenOfficeHub,
                        color = TealSoft,
                        border = BorderStroke(1.dp, TealContainer),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 32.dp)
                            .testTag("dash_open_office_hub_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AccountBalance,
                                contentDescription = null,
                                tint = TealDark,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "অফিস হাব",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TealDark
                            )
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = TealDark,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    if (moreTools.isNotEmpty()) {
                        Surface(
                            onClick = onToggleMore,
                            color = if (showMoreTools) TealSoft else SlateBg,
                            border = BorderStroke(1.dp, if (showMoreTools) TealContainer else SlateOutline),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 32.dp)
                                .testTag("dash_more_tools_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = if (showMoreTools) "কম" else "আরও (${bn(moreTools.size.toString())})",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (showMoreTools) TealDark else SlateText
                                )
                                Icon(
                                    if (showMoreTools) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = if (showMoreTools) TealDark else SlateMuted,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                primaryTools.forEach { spec ->
                    PrimaryToolGridItem(
                        spec = spec,
                        onClick = { onToolClick(spec) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (primaryTools.size in 1 until 4) {
                    repeat(4 - primaryTools.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }

            AnimatedVisibility(
                visible = showMoreTools && moreTools.isNotEmpty(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.6f))
                    moreTools.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            rowItems.forEach { spec ->
                                SecondaryToolTile(
                                    spec = spec,
                                    onClick = { onToolClick(spec) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowItems.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrimaryToolGridItem(
    spec: QuickToolSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = SlateBg,
        border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(13.dp),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(spec.testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = spec.tint.copy(alpha = 0.12f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Box(
                    modifier = Modifier.padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        spec.icon,
                        contentDescription = spec.title,
                        tint = spec.tint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Text(
                text = spec.shortTitle,
                fontSize = 10.5.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = SlateText,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SecondaryToolTile(
    spec: QuickToolSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = SlateBg,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag(spec.testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = spec.tint.copy(alpha = 0.12f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(
                    spec.icon,
                    contentDescription = null,
                    tint = spec.tint,
                    modifier = Modifier.padding(6.dp).size(16.dp)
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = spec.title,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    color = SlateText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = spec.subtitle,
                    fontSize = 9.5.sp,
                    color = SlateMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ImportToolsChooserDialog(
    onSelectCsvImport: () -> Unit,
    onSelectBasicImport: () -> Unit,
    onDismiss: () -> Unit
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "তথ্য ইমপোর্ট ধরন বেছে নিন",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = SlateText
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    onClick = onSelectCsvImport,
                    color = SlateBg,
                    border = BorderStroke(1.dp, SlateOutline),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .testTag("dash_csv_import_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(color = TealSoft, shape = RoundedCornerShape(9.dp)) {
                            Icon(
                                Icons.Rounded.UploadFile,
                                contentDescription = null,
                                tint = TealPrimary,
                                modifier = Modifier.padding(8.dp).size(20.dp)
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                "স্মার্ট CSV ইমপোর্ট",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = SlateText
                            )
                            Text(
                                "CSV ফাইল বা টেক্সট থেকে নম্বর ও শিক্ষার্থী",
                                fontSize = 11.sp,
                                color = SlateMuted
                            )
                        }
                    }
                }

                Surface(
                    onClick = onSelectBasicImport,
                    color = SlateBg,
                    border = BorderStroke(1.dp, SlateOutline),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .testTag("dash_basic_import_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(color = TealSoft, shape = RoundedCornerShape(9.dp)) {
                            Icon(
                                Icons.Rounded.Badge,
                                contentDescription = null,
                                tint = TealDark,
                                modifier = Modifier.padding(8.dp).size(20.dp)
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                "বেসিক প্রোফাইল ইমপোর্ট",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = SlateText
                            )
                            Text(
                                "শিক্ষার্থীর পূর্ণাঙ্গ প্রোফাইল তালিকা যোগ",
                                fontSize = 11.sp,
                                color = SlateMuted
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            androidx.compose.material3.TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("বন্ধ করুন", fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun NoClassAccessCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = AmberNotice, modifier = Modifier.size(32.dp))
            Text(
                "অ্যাডমিন এখনো আপনাকে কোনো শ্রেণি নির্ধারণ করেননি",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = SlateText,
                textAlign = TextAlign.Center
            )
            Text(
                "বিদ্যালয়ের অ্যাডমিন সেটিংস থেকে আপনার শ্রেণি ও বিষয়ের অনুমতি চালু করলে ড্যাশবোর্ডে ফলাফল ও টুলস দেখতে পাবেন।",
                fontSize = 12.sp,
                color = SlateMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}
