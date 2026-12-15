@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)

package com.kgps.result.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Church
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Female
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Male
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TempleBuddhist
import androidx.compose.material.icons.rounded.TempleHindu
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.kgps.result.AcademicYearSession
import com.kgps.result.ChildSurveyAgeReportPdfGen
import com.kgps.result.ChildSurveyAgeReportPdfPayload
import com.kgps.result.ChildSurveyDatabase
import com.kgps.result.ChildSurveyEngine
import com.kgps.result.ChildSurveyGuidePdfGen
import com.kgps.result.ChildSurveyGuidePdfPayload
import com.kgps.result.ChildSurveyHouseholdPdfGen
import com.kgps.result.ChildSurveyHouseholdPdfPayload
import com.kgps.result.ChildSurveyImportExport
import com.kgps.result.ChildSurveyLocalStore
import com.kgps.result.ChildSurveyPdfGen
import com.kgps.result.ChildSurveyPdfPayload
import com.kgps.result.ChildSurveyRegisterPdfGen
import com.kgps.result.ChildSurveyRegisterPdfPayload
import com.kgps.result.ChildSurveySmartAssist
import com.kgps.result.PdfEmailHelper
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.SurveyBgCount
import com.kgps.result.SurveyBirthCertPrefill
import com.kgps.result.SurveyChildRecord
import com.kgps.result.SurveyClassProgressionInfo
import com.kgps.result.SurveyClassProgressionStatus
import com.kgps.result.SurveyDropoutCohortOverride
import com.kgps.result.SurveyEducationStatus
import com.kgps.result.SurveyEnrollmentSource
import com.kgps.result.SurveyGender
import com.kgps.result.SurveyHousehold
import com.kgps.result.SurveyResolvedItem
import com.kgps.result.SurveySiblingFamilyPrefill
import com.kgps.result.SurveyYearSnapshot
import com.kgps.result.ai.ExtractedBirthCertificate
import com.kgps.result.backup.XlsxImporter
import com.kgps.result.bn
import com.kgps.result.fromBn
import com.kgps.result.ui.components.BiometricDeleteConfirmDialog
import com.kgps.result.ui.components.launchStudentDial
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
import com.kgps.result.ui.theme.SkyInfo
import com.kgps.result.ui.theme.SkySoft
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

private enum class SurveyQuickFilter {
    ALL,
    CONFIRMED,
    INCOMPLETE
}

private fun surveyIncompleteReason(item: SurveyResolvedItem): String? {
    if (item.snapshot.educationStatus == SurveyEducationStatus.HOLD_OR_COMPLETED) return null
    val missingAge = item.resolvedAgeYears == null || item.resolvedAgeYears < 0
    val needsClass = item.snapshot.educationStatus == SurveyEducationStatus.OWN_SCHOOL ||
        item.snapshot.educationStatus == SurveyEducationStatus.OTHER_SCHOOL
    val missingClass = needsClass && item.snapshot.classLabel.isBlank()
    return when {
        missingAge && missingClass -> "বয়স ও শ্রেণি নেই"
        missingAge -> "বয়স নেই"
        missingClass -> "শ্রেণি নেই"
        else -> null
    }
}

private fun surveyStatusAccentColor(status: SurveyEducationStatus): Color = when (status) {
    SurveyEducationStatus.OWN_SCHOOL -> EmeraldGrade
    SurveyEducationStatus.OTHER_SCHOOL -> IndigoOffice
    SurveyEducationStatus.NOT_ENROLLED -> AmberNotice
    SurveyEducationStatus.DROPOUT -> RoseDanger
    SurveyEducationStatus.HOLD_OR_COMPLETED -> SlateMuted
}

private fun surveyGenderBadgeSpec(gender: SurveyGender): Pair<ImageVector, Color>? = when (gender) {
    SurveyGender.BOY -> Icons.Rounded.Male to SkyInfo
    SurveyGender.GIRL -> Icons.Rounded.Female to RoseDanger
    SurveyGender.OTHER -> Icons.Rounded.Person to SlateMuted
    SurveyGender.UNKNOWN -> null
}

private fun surveyReligionBadgeSpec(religion: String): Pair<ImageVector, Color>? {
    val clean = religion.trim()
    if (clean.isEmpty()) return null
    return when {
        clean.contains("ইসলাম") -> Icons.Rounded.Mosque to EmeraldGrade
        clean.contains("হিন্দু") -> Icons.Rounded.TempleHindu to AmberNotice
        clean.contains("বৌদ্ধ") -> Icons.Rounded.TempleBuddhist to IndigoOffice
        clean.contains("খ্রীষ্ট") || clean.contains("খ্রিস্ট") -> Icons.Rounded.Church to SkyInfo
        else -> null
    }
}

private fun Modifier.blockParentHorizontalPagerSwipe(): Modifier =
    this.nestedScroll(object : NestedScrollConnection {
        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource
        ): Offset = if (source == NestedScrollSource.UserInput) {
            Offset(x = available.x, y = 0f)
        } else {
            Offset.Zero
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
            Velocity(x = available.x, y = 0f)
    })

@Composable
fun ChildSurveyScreen(
    students: List<Student>,
    settings: Settings,
    academicSessions: List<AcademicYearSession> = emptyList(),
    canExportPdf: Boolean = true,
    onExportPdf: (ChildSurveyPdfPayload) -> Unit,
    onExportRegisterPdf: (ChildSurveyRegisterPdfPayload, suggestedFileName: String) -> Unit = { _, _ -> },
    onExportHouseholdPdf: (ChildSurveyHouseholdPdfPayload, suggestedFileName: String) -> Unit = { _, _ -> },
    onExportAgeReportPdf: (ChildSurveyAgeReportPdfPayload, suggestedFileName: String) -> Unit = { _, _ -> },
    onEmailPdf: (ChildSurveyPdfPayload) -> Unit = {},
    onEmailRegisterPdf: (ChildSurveyRegisterPdfPayload, suggestedFileName: String) -> Unit = { _, _ -> },
    onEmailHouseholdPdf: (ChildSurveyHouseholdPdfPayload, suggestedFileName: String) -> Unit = { _, _ -> },
    onEmailAgeReportPdf: (ChildSurveyAgeReportPdfPayload, suggestedFileName: String) -> Unit = { _, _ -> },
    onExportCsv: (fileName: String, csvContent: String) -> Unit,
    onOpenBirthCertScanner: ((onExtracted: (ExtractedBirthCertificate, String, String, Student?) -> Unit) -> Unit)? = null,
    onBack: (() -> Unit)? = null
) {
    val ctx = LocalContext.current
    var db by remember { mutableStateOf(ChildSurveyLocalStore.load(ctx, settings)) }
    var selectedYear by remember(db.activeYear) { mutableIntStateOf(db.activeYear) }
    var selectedTab by remember { mutableIntStateOf(0) }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 5 })
    val pagerScope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<SurveyEducationStatus?>(null) }
    var quickFilter by remember { mutableStateOf(SurveyQuickFilter.ALL) }
    var villageFilter by remember { mutableStateOf("") }
    var householdSearchQuery by remember { mutableStateOf("") }
    var includeBreakdownPage by remember { mutableStateOf(true) }

    var editingChildPair by remember { mutableStateOf<Pair<SurveyChildRecord?, SurveyYearSnapshot?>?>(null) }
    var pendingBirthCertPrefill by remember { mutableStateOf<SurveyBirthCertPrefill?>(null) }
    var pendingSiblingPrefill by remember { mutableStateOf<SurveySiblingFamilyPrefill?>(null) }
    var presetHouseholdForNewChild by remember { mutableStateOf<String?>(null) }
    var pendingNewHousehold by remember { mutableStateOf<SurveyHousehold?>(null) }
    var editDialogNonce by remember { mutableIntStateOf(0) }
    var editingHousehold by remember { mutableStateOf<Pair<Boolean, SurveyHousehold?>?>(null) }
    var showTopMenu by remember { mutableStateOf(false) }
    var selectedChildIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var deleteConfirmChildren by remember { mutableStateOf<List<SurveyChildRecord>>(emptyList()) }
    var biometricDeleteChildren by remember { mutableStateOf<List<SurveyChildRecord>>(emptyList()) }
    var showMatchDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showDirectFormerImportDialog by remember { mutableStateOf(false) }
    var showFormerStudentsDialog by remember { mutableStateOf(false) }
    var showHoldChildrenDialog by remember { mutableStateOf(false) }
    var holdConfirmChildren by remember { mutableStateOf<List<SurveyChildRecord>>(emptyList()) }
    var showRolloverDialog by remember { mutableStateOf(false) }
    var showYearConfigDialog by remember { mutableStateOf(false) }
    var showPdfPreview by remember { mutableStateOf(false) }
    var showRegisterPdfOptions by remember { mutableStateOf(false) }
    var registerPreviewPair by remember { mutableStateOf<Pair<ChildSurveyRegisterPdfPayload, String>?>(null) }
    var showHouseholdPdfOptions by remember { mutableStateOf(false) }
    var householdPreviewPair by remember { mutableStateOf<Pair<ChildSurveyHouseholdPdfPayload, String>?>(null) }
    var showAgeReportPdfOptions by remember { mutableStateOf(false) }
    var ageReportPreviewPair by remember { mutableStateOf<Pair<ChildSurveyAgeReportPdfPayload, String>?>(null) }
    var showGuideDialogTab by remember { mutableStateOf<Int?>(null) }
    var showGuidePdfPreview by remember { mutableStateOf(false) }

    val guidePayload = remember(selectedYear, settings) {
        ChildSurveyGuidePdfPayload(surveyYear = selectedYear, settings = settings)
    }

    LaunchedEffect(selectedYear) {
        selectedChildIds = emptySet()
    }
    LaunchedEffect(statusFilter) {
        if (statusFilter == SurveyEducationStatus.HOLD_OR_COMPLETED) {
            statusFilter = null
        }
    }
    LaunchedEffect(selectedTab) {
        if (selectedTab != 0) selectedChildIds = emptySet()
        if (pagerState.currentPage != selectedTab && !pagerState.isScrollInProgress) {
            pagerState.animateScrollToPage(selectedTab)
        }
    }
    LaunchedEffect(pagerState.currentPage) {
        if (selectedTab != pagerState.currentPage) {
            selectedTab = pagerState.currentPage
        }
    }
    BackHandler(enabled = selectedTab == 0 && selectedChildIds.isNotEmpty()) {
        selectedChildIds = emptySet()
    }

    fun persistDb(next: ChildSurveyDatabase, message: String? = null) {
        db = ChildSurveyLocalStore.save(ctx, ChildSurveyEngine.pruneEmptyHouseholds(next))
        if (!message.isNullOrBlank()) {
            Toast.makeText(ctx, message, Toast.LENGTH_SHORT).show()
        }
    }

    fun persistDbAsync(
        next: ChildSurveyDatabase,
        message: String? = null,
        onSaved: () -> Unit = {}
    ) {
        pagerScope.launch {
            val saved = withContext(Dispatchers.IO) {
                ChildSurveyLocalStore.save(ctx, ChildSurveyEngine.pruneEmptyHouseholds(next))
            }
            db = saved
            if (!message.isNullOrBlank()) {
                Toast.makeText(ctx, message, Toast.LENGTH_SHORT).show()
            }
            onSaved()
        }
    }

    fun saveSurveyEntry(
        nextChild: SurveyChildRecord,
        nextSnap: SurveyYearSnapshot,
        hhObj: SurveyHousehold?,
        excludeChildId: String?,
        successMsg: String
    ): Boolean {
        val dupCheck = ChildSurveySmartAssist.findDuplicateChild(
            db = db,
            targetSurveyYear = selectedYear,
            excludeChildId = excludeChildId,
            name = nextChild.name,
            fatherName = nextChild.fatherName,
            motherName = nextChild.motherName,
            dob = nextChild.dob,
            birthRegNo = nextChild.birthRegNo,
            village = nextChild.village
        )
        if (dupCheck != null) {
            Toast.makeText(
                ctx,
                "\"${dupCheck.child.name}\" ইতিমধ্যেই জরিপে আছে — ডুপ্লিকেট এন্ট্রি অনুমোদিত নয়",
                Toast.LENGTH_LONG
            ).show()
            return false
        }
        val nextHouseholds = if (hhObj != null) {
            db.households.filterNot { it.id == hhObj.id } + hhObj
        } else db.households
        val nextChildren = db.children.filterNot { it.id == nextChild.id } + nextChild
        val nextSnaps = db.snapshots.filterNot {
            it.childId == nextChild.id && it.surveyYear == selectedYear
        } + nextSnap
        persistDb(
            db.copy(
                households = nextHouseholds,
                children = nextChildren,
                snapshots = nextSnaps
            ),
            successMsg
        )
        return true
    }

    val csvFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        pagerScope.launch {
            val readRes = withContext(Dispatchers.IO) {
                XlsxImporter.readSpreadsheetAsText(ctx.contentResolver, uri)
            }
            readRes
                .onSuccess { text ->
                    if (text.isNotBlank()) {
                        val out = withContext(Dispatchers.Default) {
                            ChildSurveyImportExport.importDelimitedText(db, text, selectedYear, settings)
                        }
                        selectedYear = out.detectedYear
                        persistDbAsync(
                            out.updatedDb,
                            "আমদানি সম্পন্ন: নতুন ${bn(out.importedChildrenCount.toString())}টি, আপডেট ${bn(out.updatedChildrenCount.toString())}টি"
                        ) {
                            showImportDialog = false
                        }
                    } else {
                        Toast.makeText(ctx, "ফাইলটি খালি পাওয়া গেছে", Toast.LENGTH_SHORT).show()
                    }
                }
                .onFailure { err ->
                    Toast.makeText(ctx, "ফাইল পড়া যায়নি: ${err.message}", Toast.LENGTH_SHORT).show()
                }
        }
    }

    val guidePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        pagerScope.launch {
            val writeResult = runCatching {
                withContext(Dispatchers.IO) {
                    val out = ctx.contentResolver.openOutputStream(uri)
                        ?: error("ফাইল আউটপুট স্ট্রিম খোলা যায়নি")
                    out.buffered().use { bufferedOut ->
                        ChildSurveyGuidePdfGen.write(ctx, guidePayload, bufferedOut)
                        bufferedOut.flush()
                    }
                }
            }
            writeResult.onSuccess {
                Toast.makeText(ctx, "জরিপ নির্দেশিকা PDF সংরক্ষিত হয়েছে", Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                Toast.makeText(ctx, "PDF সংরক্ষণ ব্যর্থ: ${err.message ?: "ত্রুটি"}", Toast.LENGTH_LONG).show()
            }
        }
    }

    val years = remember(db, selectedYear) {
        (db.availableYears() + selectedYear).distinct().sortedDescending()
    }
    val resolvedItems = remember(db, selectedYear, students, settings) {
        ChildSurveyEngine.resolveItemsForYear(db, selectedYear, students, settings)
    }
    val activeSurveyItems = remember(resolvedItems) {
        resolvedItems.filter { it.snapshot.educationStatus != SurveyEducationStatus.HOLD_OR_COMPLETED }
    }
    val holdSurveyItems = remember(resolvedItems) {
        resolvedItems.filter { it.snapshot.educationStatus == SurveyEducationStatus.HOLD_OR_COMPLETED }
    }
    val matchSuggestions = remember(db, selectedYear, students, settings) {
        ChildSurveyEngine.findStudentMatches(db, selectedYear, students, settings)
    }
    val unlistedStudents = remember(db, selectedYear, students, settings) {
        ChildSurveyEngine.findUnlistedSchoolStudents(db, selectedYear, students, settings)
    }
    val tables = remember(db, selectedYear, students, settings, academicSessions) {
        ChildSurveyEngine.computeSurveyTables(db, selectedYear, students, settings, academicSessions)
    }
    val effectiveOwnSchoolName = remember(tables.config, settings.school) {
        tables.config.effectiveOwnSchoolName(settings)
    }

    fun downloadGuidePdf() {
        if (!canExportPdf) {
            Toast.makeText(ctx, "PDF ডাউনলোডের অনুমতি নেই", Toast.LENGTH_SHORT).show()
            return
        }
        guidePdfLauncher.launch("Child_Survey_Guide_${selectedYear}.pdf")
    }

    fun shareGuidePdf() {
        if (!canExportPdf) {
            Toast.makeText(ctx, "PDF শেয়ার করার অনুমতি নেই", Toast.LENGTH_SHORT).show()
            return
        }
        val schoolName = effectiveOwnSchoolName
        val subject = PdfEmailHelper.buildPdfEmailSubject(
            titleBn = "শিশু জরিপ ও স্কুল মিল নির্দেশিকা (${bn(selectedYear.toString())})",
            schoolName = schoolName
        )
        val body = PdfEmailHelper.buildPdfEmailBody(
            titleBn = "শিশু জরিপ পরবর্তী ধাপ ও স্কুল মিল ব্যবহার নির্দেশিকা",
            detailLines = listOf(
                "জরিপ বছর: ${bn(selectedYear.toString())}",
                "পৃষ্ঠা: ২টি (ধাপসমূহের ফ্লোচার্ট ও স্কুল মিল উদাহরণ)"
            ),
            schoolName = schoolName
        )
        pagerScope.launch {
            PdfEmailHelper.exportAndEmailPdf(
                context = ctx,
                fileName = "Child_Survey_Guide_${selectedYear}.pdf",
                subject = subject,
                body = body,
                onFeedback = { msg -> Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show() }
            ) { out ->
                ChildSurveyGuidePdfGen.write(ctx, guidePayload, out)
            }
        }
    }

    fun printGuidePdf() {
        if (!canExportPdf) {
            Toast.makeText(ctx, "PDF প্রিন্ট করার অনুমতি নেই", Toast.LENGTH_SHORT).show()
            return
        }
        ChildSurveyGuidePdfGen.print(ctx, guidePayload, "Child_Survey_Guide_$selectedYear")
    }
    val institutionGroups = remember(activeSurveyItems, effectiveOwnSchoolName) {
        ChildSurveyEngine.groupByInstitution(activeSurveyItems, effectiveOwnSchoolName)
    }
    val householdSummaries = remember(db, activeSurveyItems, tables.config) {
        ChildSurveyEngine.summarizeHouseholds(db, activeSurveyItems, tables.config)
    }
    val householdSerialById = remember(householdSummaries) {
        householdSummaries.associate { it.household.id to it.serialLabel }
    }
    val auditReport = remember(activeSurveyItems) {
        ChildSurveyEngine.buildAuditReport(activeSurveyItems)
    }
    val availableCatchmentVillages = remember(db, students, tables.config.catchmentVillages) {
        buildList {
            addAll(tables.config.catchmentVillages)
            db.children.forEach { add(it.village) }
            db.households.forEach { add(it.village) }
            students.forEach { add(it.village) }
        }.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    }
    val knownExternalInstitutions = remember(db, selectedYear, tables.config.externalInstitutionCategories) {
        ChildSurveyEngine.discoverExternalInstitutions(
            db = db,
            surveyYear = selectedYear,
            extraConfigured = tables.config.externalInstitutionCategories
        )
    }

    val progressionByChildId = remember(db, selectedYear, students, academicSessions, resolvedItems) {
        resolvedItems.associate { item ->
            item.child.id to ChildSurveySmartAssist.resolveClassProgression(
                db = db,
                childId = item.child.id,
                linkedStudentId = item.child.linkedStudentId,
                targetSurveyYear = selectedYear,
                currentClassLabel = item.snapshot.classLabel,
                manualOverride = item.snapshot.classProgressionOverride,
                isRepeaterFlag = item.snapshot.isRepeater,
                academicSessions = academicSessions,
                settings = settings
            )
        }
    }

    val pdfPayload = remember(tables, settings, institutionGroups, householdSummaries, includeBreakdownPage) {
        ChildSurveyPdfPayload(
            tables = tables,
            settings = settings,
            institutions = institutionGroups,
            households = householdSummaries,
            includeBreakdownPage = includeBreakdownPage
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SurveyThemeTokens.canvasBrush())
    ) {
    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0.dp),
        floatingActionButton = {
            if (selectedTab == 0 && selectedChildIds.isEmpty()) {
                FloatingActionButton(
                    onClick = {
                        presetHouseholdForNewChild = null
                        pendingBirthCertPrefill = null
                        pendingSiblingPrefill = null
                        editDialogNonce++
                        editingChildPair = Pair(null, null)
                    },
                    containerColor = TealPrimary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("survey_add_child_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "নতুন শিশু যোগ করুন")
                }
            } else if (selectedTab == 1) {
                FloatingActionButton(
                    onClick = { editingHousehold = Pair(true, null) },
                    containerColor = IndigoOffice,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("survey_add_hh_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "নতুন খানা যোগ করুন")
                }
            }
        },
        bottomBar = {
            if (selectedTab == 0 && selectedChildIds.isNotEmpty()) {
                Surface(
                    color = SurveyThemeTokens.bottomBarSurface(),
                    border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.45f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth().testTag("survey_selection_bottom_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "${bn(selectedChildIds.size.toString())} জন",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = SlateText
                            )
                            TextButton(
                                onClick = {
                                    val allIds = activeSurveyItems.map { it.child.id }.toSet()
                                    selectedChildIds = if (selectedChildIds.size == allIds.size) emptySet() else allIds
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                            ) {
                                Icon(Icons.Rounded.SelectAll, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(2.dp))
                                Text(
                                    if (selectedChildIds.size == activeSurveyItems.size && activeSurveyItems.isNotEmpty()) "সব বাদ" else "সব",
                                    fontSize = 11.5.sp
                                )
                            }
                            TextButton(
                                onClick = { selectedChildIds = emptySet() },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 40.dp).testTag("survey_selection_clear_btn")
                            ) {
                                Text("বাতিল", fontSize = 11.5.sp, color = SlateMuted)
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    holdConfirmChildren = db.children.filter { it.id in selectedChildIds }
                                },
                                border = BorderStroke(1.dp, AmberNotice.copy(alpha = 0.65f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 42.dp).testTag("survey_selection_hold_btn")
                            ) {
                                Icon(Icons.Rounded.Archive, contentDescription = null, tint = AmberNotice, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    "হোল্ড",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AmberNotice
                                )
                            }
                            Button(
                                onClick = {
                                    deleteConfirmChildren = db.children.filter { it.id in selectedChildIds }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RoseDanger, contentColor = Color.White),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 42.dp).testTag("survey_selection_delete_btn")
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    "মুছুন (${bn(selectedChildIds.size.toString())})",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            } else {
                SurveyBottomTabBar(
                    selectedTab = selectedTab,
                    childrenCount = activeSurveyItems.size,
                    householdsCount = householdSummaries.size,
                    onSelectTab = { target ->
                        selectedTab = target
                        pagerScope.launch {
                            pagerState.animateScrollToPage(target)
                        }
                    }
                )
            }
        }
    ) { innerPad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPad)
        ) {
            val pendingChanges = remember(matchSuggestions) {
                matchSuggestions.count { it.hasAgeChange || it.hasClassChange }
            }
            val totalMembers = remember(householdSummaries) {
                householdSummaries.sumOf { it.household.totalFamilyMembers }
            }
            val confirmedCount = remember(activeSurveyItems) {
                activeSurveyItems.count { it.snapshot.confirmedAtMs > 0L }
            }
            val incompleteCount = remember(activeSurveyItems) {
                activeSurveyItems.count { surveyIncompleteReason(it) != null }
            }
            val incompleteBorderColor = if (AppThemeState.isDark) {
                Color(0xFFF59E0B).copy(alpha = 0.6f)
            } else {
                Color(0xFFE5A93B)
            }

            val childrenListState = rememberLazyListState()
            val householdsListState = rememberLazyListState()
            var isHeaderCollapsed by remember { mutableStateOf(false) }
            var scrollAccum by remember { mutableFloatStateOf(0f) }
            val activeListState = when (selectedTab) {
                0 -> childrenListState
                1 -> householdsListState
                else -> null
            }
            LaunchedEffect(selectedTab) {
                scrollAccum = 0f
                if (selectedTab != 0 && selectedTab != 1) {
                    isHeaderCollapsed = false
                } else {
                    val st = activeListState
                    if (st != null && st.firstVisibleItemIndex == 0 && st.firstVisibleItemScrollOffset <= 6) {
                        isHeaderCollapsed = false
                    }
                }
            }
            LaunchedEffect(
                selectedTab,
                activeListState?.firstVisibleItemIndex,
                activeListState?.firstVisibleItemScrollOffset
            ) {
                val st = activeListState ?: return@LaunchedEffect
                if (st.firstVisibleItemIndex == 0 && st.firstVisibleItemScrollOffset <= 6) {
                    isHeaderCollapsed = false
                    scrollAccum = 0f
                }
            }
            val headerAutoHideScroll = remember(selectedTab, activeListState) {
                object : NestedScrollConnection {
                    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                        if (source != NestedScrollSource.UserInput) return Offset.Zero
                        val st = activeListState ?: return Offset.Zero
                        val dy = available.y
                        if (kotlin.math.abs(dy) < 0.5f) return Offset.Zero
                        if (dy < 0f) {
                            if (!isHeaderCollapsed && st.canScrollForward) {
                                scrollAccum = (if (scrollAccum < 0f) scrollAccum else 0f) + dy
                                if (scrollAccum < -30f) {
                                    isHeaderCollapsed = true
                                    scrollAccum = 0f
                                }
                            }
                        } else {
                            if (isHeaderCollapsed) {
                                scrollAccum = (if (scrollAccum > 0f) scrollAccum else 0f) + dy
                                if (scrollAccum > 18f) {
                                    isHeaderCollapsed = false
                                    scrollAccum = 0f
                                }
                            }
                        }
                        return Offset.Zero
                    }
                }
            }

            Surface(
                color = SurveyThemeTokens.headerSurface(),
                border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder())
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (onBack != null) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(onClick = onBack)
                                        .testTag("child_survey_back_btn")
                                ) {
                                    Surface(
                                        color = TealSoft,
                                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.28f)),
                                        shape = RoundedCornerShape(9.dp),
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                                contentDescription = "ফিরে যান",
                                                tint = TealDark,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                "বার্ষিক শিশু জরিপ",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = SlateText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(
                                onClick = { showTopMenu = true },
                                shape = RoundedCornerShape(7.dp),
                                color = SurveyThemeTokens.cardSurface(),
                                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.45f)),
                                modifier = Modifier.testTag("survey_active_year_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        bn(selectedYear.toString()),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TealPrimary
                                    )
                                    Icon(
                                        Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "বছর পরিবর্তন",
                                        tint = TealPrimary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            AnimatedVisibility(
                                visible = isHeaderCollapsed && (selectedTab == 0 || selectedTab == 1),
                                enter = fadeIn(tween(150)),
                                exit = fadeOut(tween(120))
                            ) {
                                Surface(
                                    onClick = { isHeaderCollapsed = false },
                                    shape = RoundedCornerShape(7.dp),
                                    color = TealSoft,
                                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.3f)),
                                    modifier = Modifier.testTag("survey_expand_header_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = if (selectedTab == 0) {
                                                "মোট ${bn(activeSurveyItems.size.toString())} · অপূর্ণ ${bn(incompleteCount.toString())}"
                                            } else {
                                                "খানা ${bn(householdSummaries.size.toString())} · শিশু ${bn(activeSurveyItems.size.toString())}"
                                            },
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TealPrimary,
                                            maxLines = 1
                                        )
                                        Icon(
                                            Icons.Rounded.ExpandMore,
                                            contentDescription = "উপরের তথ্য দেখান",
                                            tint = TealPrimary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                            Box {
                                IconButton(
                                    onClick = { showTopMenu = true },
                                    modifier = Modifier.size(48.dp).testTag("survey_top_menu_btn")
                                ) {
                                    Icon(
                                        Icons.Rounded.MoreVert,
                                        contentDescription = "জরিপ মেনু",
                                        tint = SlateText,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            DropdownMenu(
                                expanded = showTopMenu,
                                onDismissRequest = { showTopMenu = false }
                            ) {
                                Text(
                                    "জরিপ বছর পরিবর্তন",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SlateMuted,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                                )
                                years.forEach { yr ->
                                    val yrSel = selectedYear == yr
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "${bn(yr.toString())} সাল",
                                                fontWeight = if (yrSel) FontWeight.Bold else FontWeight.Normal,
                                                color = if (yrSel) TealPrimary else SlateText
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                if (yrSel) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                contentDescription = null,
                                                tint = if (yrSel) TealPrimary else SlateMuted,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            selectedYear = yr
                                            if (db.activeYear != yr) {
                                                db = ChildSurveyLocalStore.save(ctx, db.copy(activeYear = yr), emitSignal = false)
                                            }
                                            showTopMenu = false
                                        },
                                        modifier = Modifier.testTag("survey_year_chip_$yr")
                                    )
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                if (onOpenBirthCertScanner != null) {
                                    DropdownMenuItem(
                                        text = { Text("জন্ম সনদ স্ক্যান") },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                                        },
                                        onClick = {
                                            showTopMenu = false
                                            onOpenBirthCertScanner { cert, rel, mob, matchedStu ->
                                                pendingBirthCertPrefill = ChildSurveySmartAssist.fromExtractedBirthCert(
                                                    cert = cert,
                                                    religion = rel,
                                                    mobile = mob,
                                                    matchedStudentId = matchedStu?.id
                                                )
                                                pendingSiblingPrefill = null
                                                presetHouseholdForNewChild = null
                                                editDialogNonce++
                                                editingChildPair = Pair(null, null)
                                            }
                                        },
                                        modifier = Modifier.testTag("survey_menu_birth_cert_btn")
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Excel / CSV আমদানি") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(18.dp))
                                    },
                                    onClick = {
                                        showTopMenu = false
                                        showImportDialog = true
                                    },
                                    modifier = Modifier.testTag("survey_open_import_btn")
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (tables.config.catchmentVillages.isEmpty()) {
                                                "জরিপ সেটিংস"
                                            } else {
                                                "জরিপ সেটিংস (${bn(tables.config.catchmentVillages.size.toString())} গ্রাম)"
                                            }
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Settings, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                                    },
                                    onClick = {
                                        showTopMenu = false
                                        showYearConfigDialog = true
                                    },
                                    modifier = Modifier.testTag("survey_open_config_btn")
                                )
                                DropdownMenuItem(
                                    text = { Text("নতুন বছর চালু (Rollover)") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Sync, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                                    },
                                    onClick = {
                                        showTopMenu = false
                                        showRolloverDialog = true
                                    },
                                    modifier = Modifier.testTag("survey_open_rollover_btn")
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (pendingChanges + unlistedStudents.size > 0) {
                                                "স্কুল মিল (${bn((pendingChanges + unlistedStudents.size).toString())})"
                                            } else {
                                                "স্কুল মিল"
                                            }
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.School, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(18.dp))
                                    },
                                    onClick = {
                                        showTopMenu = false
                                        showMatchDialog = true
                                    },
                                    modifier = Modifier.testTag("survey_menu_match_btn")
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (db.formerStudents.isNotEmpty()) {
                                                "প্রাক্তন তথ্য — সার্চ ও প্রি-ফিল (${bn(db.formerStudents.size.toString())})"
                                            } else {
                                                "প্রাক্তন তথ্য (সার্চ ও প্রি-ফিল)"
                                            }
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.HistoryEdu, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(18.dp))
                                    },
                                    onClick = {
                                        showTopMenu = false
                                        showFormerStudentsDialog = true
                                    },
                                    modifier = Modifier.testTag("survey_menu_former_students_btn")
                                )
                                DropdownMenuItem(
                                    text = { Text("প্রাক্তন তথ্য ইমপোর্ট (Excel/CSV)") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(18.dp))
                                    },
                                    onClick = {
                                        showTopMenu = false
                                        showDirectFormerImportDialog = true
                                    },
                                    modifier = Modifier.testTag("survey_menu_former_import_btn")
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (holdSurveyItems.isNotEmpty()) {
                                                "ভাসমান / হোল্ড (সংরক্ষিত — ${bn(holdSurveyItems.size.toString())})"
                                            } else {
                                                "ভাসমান / হোল্ড (সংরক্ষিত)"
                                            }
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Archive, contentDescription = null, tint = AmberNotice, modifier = Modifier.size(18.dp))
                                    },
                                    onClick = {
                                        showTopMenu = false
                                        showHoldChildrenDialog = true
                                    },
                                    modifier = Modifier.testTag("survey_menu_hold_children_btn")
                                )
                                DropdownMenuItem(
                                    text = { Text("ব্যবহার নির্দেশিকা ও উদাহরণ (PDF)") },
                                    leadingIcon = {
                                        Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                                    },
                                    onClick = {
                                        showTopMenu = false
                                        showGuideDialogTab = 0
                                    },
                                    modifier = Modifier.testTag("survey_menu_guide_btn")
                                )
                            }
                        }
                        }
                    }

                    AnimatedVisibility(
                        visible = !isHeaderCollapsed,
                        enter = expandVertically(tween(180)) + fadeIn(tween(150)),
                        exit = shrinkVertically(tween(180)) + fadeOut(tween(120))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            // 3 Equal Summary Cards: মোট শিশু, নিশ্চিত, তথ্য অসম্পূর্ণ
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val allActive = selectedTab == 0 && quickFilter == SurveyQuickFilter.ALL && statusFilter == null
                                SurveyHeaderMetricCard(
                                    label = "মোট শিশু",
                                    value = "${bn(activeSurveyItems.size.toString())} জন",
                                    containerColor = SurveyThemeTokens.cardSurface(),
                                    borderColor = if (allActive) TealPrimary else SurveyThemeTokens.cardBorder(),
                                    accentColor = SlateText,
                                    selected = allActive,
                                    onClick = {
                                        selectedTab = 0
                                        quickFilter = SurveyQuickFilter.ALL
                                        statusFilter = null
                                    },
                                    modifier = Modifier.weight(1f).testTag("survey_kpi_total_card")
                                )

                                val confActive = selectedTab == 0 && quickFilter == SurveyQuickFilter.CONFIRMED
                                SurveyHeaderMetricCard(
                                    label = "নিশ্চিত",
                                    value = "${bn(confirmedCount.toString())} জন",
                                    containerColor = if (confActive) surveySelectedFillColor(EmeraldGrade) else EmeraldSoft,
                                    borderColor = if (confActive) surveySelectedFillColor(EmeraldGrade) else EmeraldGrade.copy(alpha = 0.42f),
                                    accentColor = if (confActive) Color.White else EmeraldGrade,
                                    selected = confActive,
                                    onClick = {
                                        selectedTab = 0
                                        quickFilter = if (quickFilter == SurveyQuickFilter.CONFIRMED) {
                                            SurveyQuickFilter.ALL
                                        } else {
                                            SurveyQuickFilter.CONFIRMED
                                        }
                                    },
                                    modifier = Modifier.weight(1f).testTag("survey_kpi_confirmed_card")
                                )

                                val incActive = selectedTab == 0 && quickFilter == SurveyQuickFilter.INCOMPLETE
                                SurveyHeaderMetricCard(
                                    label = "তথ্য অসম্পূর্ণ",
                                    value = "${bn(incompleteCount.toString())} জন",
                                    containerColor = if (incActive) AmberNotice else AmberBg,
                                    borderColor = if (incActive) AmberNotice else incompleteBorderColor,
                                    accentColor = if (incActive) Color.White else AmberNotice,
                                    selected = incActive,
                                    onClick = {
                                        selectedTab = 0
                                        quickFilter = if (quickFilter == SurveyQuickFilter.INCOMPLETE) {
                                            SurveyQuickFilter.ALL
                                        } else {
                                            SurveyQuickFilter.INCOMPLETE
                                        }
                                    },
                                    modifier = Modifier.weight(1f).testTag("survey_kpi_incomplete_card")
                                )
                            }

                            // Thin combined household + school match strip
                            val hhSummaryText = "খানা ${bn(householdSummaries.size.toString())}/${bn(totalMembers.toString())}"
                            val matchSummaryText = when {
                                pendingChanges > 0 && unlistedStudents.isNotEmpty() ->
                                    "স্কুল মিলে আপডেট ${bn(pendingChanges.toString())} · জরিপে নেই ${bn(unlistedStudents.size.toString())} জন"
                                unlistedStudents.isNotEmpty() ->
                                    "স্কুল মিলে জরিপে নেই ${bn(unlistedStudents.size.toString())} জন"
                                pendingChanges > 0 ->
                                    "স্কুল মিলে আপডেট ${bn(pendingChanges.toString())} জন"
                                else -> "স্কুল মিল সম্পন্ন"
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = SurveyThemeTokens.headerSubSurface(),
                                border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder()),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = hhSummaryText,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = IndigoOffice,
                                            maxLines = 1,
                                            modifier = Modifier
                                                .combinedClickable(onClick = { selectedTab = 1 })
                                                .padding(vertical = 1.dp)
                                        )
                                        Text(
                                            text = " · ",
                                            fontSize = 11.5.sp,
                                            color = SlateMuted
                                        )
                                        Text(
                                            text = matchSummaryText,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = SlateText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .weight(1f, fill = false)
                                                .combinedClickable(onClick = { showMatchDialog = true })
                                                .padding(vertical = 1.dp)
                                        )
                                    }
                                    Surface(
                                        onClick = { showMatchDialog = true },
                                        shape = RoundedCornerShape(7.dp),
                                        color = TealSoft,
                                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.4f)),
                                        modifier = Modifier.testTag("survey_match_banner_btn")
                                    ) {
                                        Text(
                                            "মিলাও",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TealPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !(selectedTab == 0 && selectedChildIds.isNotEmpty()),
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .nestedScroll(headerAutoHideScroll)
                    .testTag("survey_tab_pager")
            ) { pageIndex ->
                when (pageIndex) {
                    0 -> SurveyChildrenTab(
                        items = activeSurveyItems,
                        progressionByChildId = progressionByChildId,
                        customFieldDefs = tables.config.customFields,
                        householdSerialById = householdSerialById,
                        listState = childrenListState,
                        isHeaderCollapsed = isHeaderCollapsed,
                        selectedChildIds = selectedChildIds,
                        onToggleSelectChild = { childId ->
                            selectedChildIds = if (childId in selectedChildIds) {
                                selectedChildIds - childId
                            } else {
                                selectedChildIds + childId
                            }
                        },
                        searchQuery = searchQuery,
                        onSearchChange = { searchQuery = it },
                        statusFilter = statusFilter,
                        onStatusFilterChange = { nextStatus ->
                            statusFilter = nextStatus
                            if (nextStatus == null) {
                                quickFilter = SurveyQuickFilter.ALL
                            }
                        },
                        quickFilter = quickFilter,
                        onClearQuickFilter = { quickFilter = SurveyQuickFilter.ALL },
                        onEditItem = { item ->
                            presetHouseholdForNewChild = null
                            pendingBirthCertPrefill = null
                            pendingSiblingPrefill = null
                            editDialogNonce++
                            editingChildPair = Pair(item.child, item.snapshot)
                        },
                        onAddSiblingFromChild = { item ->
                            val famPrefill = ChildSurveySmartAssist.familyPrefillFromChild(item.child, item.household)
                            pendingBirthCertPrefill = null
                            pendingSiblingPrefill = famPrefill
                            presetHouseholdForNewChild = item.child.householdId.takeIf { it.isNotBlank() }
                            editDialogNonce++
                            editingChildPair = Pair(null, null)
                        },
                        onToggleConfirm = { item ->
                            val nextSnap = item.snapshot.copy(
                                confirmedAtMs = if (item.snapshot.confirmedAtMs > 0L) 0L else System.currentTimeMillis(),
                                updatedAtMs = System.currentTimeMillis()
                            )
                            val nextSnaps = db.snapshots.filterNot {
                                it.childId == item.child.id && it.surveyYear == selectedYear
                            } + nextSnap
                            persistDb(db.copy(snapshots = nextSnaps))
                        },
                        onOpenImport = { showImportDialog = true },
                        onOpenMatch = { showMatchDialog = true },
                        onOpenBirthCert = if (onOpenBirthCertScanner != null) {
                            {
                                onOpenBirthCertScanner { cert, rel, mob, matchedStu ->
                                    pendingBirthCertPrefill = ChildSurveySmartAssist.fromExtractedBirthCert(
                                        cert = cert,
                                        religion = rel,
                                        mobile = mob,
                                        matchedStudentId = matchedStu?.id
                                    )
                                    pendingSiblingPrefill = null
                                    presetHouseholdForNewChild = null
                                    editDialogNonce++
                                    editingChildPair = Pair(null, null)
                                }
                            }
                        } else null,
                        onOpenRegisterPdf = { showRegisterPdfOptions = true },
                        formerStudentsCount = db.formerStudents.size,
                        onOpenFormerStudents = { showFormerStudentsDialog = true }
                    )

                    1 -> SurveyHouseholdsTab(
                        summaries = householdSummaries,
                        listState = householdsListState,
                        isHeaderCollapsed = isHeaderCollapsed,
                        searchQuery = householdSearchQuery,
                        onSearchChange = { householdSearchQuery = it },
                        villageFilter = villageFilter,
                        onVillageFilterChange = { villageFilter = it },
                        onOpenHouseholdPdf = { showHouseholdPdfOptions = true },
                        onEditHousehold = { hh -> editingHousehold = Pair(true, hh) },
                        onAddChildToHousehold = { hh ->
                            pendingBirthCertPrefill = null
                            pendingSiblingPrefill = ChildSurveySmartAssist.familyPrefillFromHousehold(db, hh)
                            presetHouseholdForNewChild = hh.id
                            editDialogNonce++
                            editingChildPair = Pair(null, null)
                        },
                        onEditChild = { childItem ->
                            presetHouseholdForNewChild = null
                            pendingBirthCertPrefill = null
                            pendingSiblingPrefill = null
                            editDialogNonce++
                            editingChildPair = Pair(childItem.child, childItem.snapshot)
                        }
                    )

                    2 -> SurveyBreakdownTab(
                        items = activeSurveyItems,
                        institutions = institutionGroups,
                        auditReport = auditReport,
                        config = tables.config,
                        formerStudentsCount = db.formerStudents.size,
                        holdCount = holdSurveyItems.size,
                        onOpenFormerStudents = { showFormerStudentsDialog = true },
                        onOpenFormerImport = { showDirectFormerImportDialog = true },
                        onOpenHoldChildren = { showHoldChildrenDialog = true }
                    )

                    3 -> SurveyTablesTab(
                        tables = tables,
                        config = tables.config,
                        onOpenAgeReportPdf = { showAgeReportPdfOptions = true },
                        onUpdateCohortOverride = { ov ->
                            val nextCfg = tables.config.copy(dropoutCohort = ov)
                            val nextCfgs = db.yearConfigs.toMutableMap().apply { put(selectedYear, nextCfg) }
                            persistDb(db.copy(yearConfigs = nextCfgs))
                        }
                    )

                    else -> SurveyPdfTab(
                        tables = tables,
                        itemCount = activeSurveyItems.size,
                        householdCount = householdSummaries.size,
                        includeBreakdownPage = includeBreakdownPage,
                        onIncludeBreakdownPageChange = { includeBreakdownPage = it },
                        canExportPdf = canExportPdf,
                        onPreviewPdf = { showPdfPreview = true },
                        onExportPdf = { onExportPdf(pdfPayload) },
                        onEmailPdf = { onEmailPdf(pdfPayload) },
                        onPrintPdf = {
                            ChildSurveyPdfGen.print(ctx, pdfPayload, "Child_Survey_$selectedYear")
                        },
                        onOpenRegisterPdf = { showRegisterPdfOptions = true },
                        onOpenHouseholdPdf = { showHouseholdPdfOptions = true },
                        onOpenAgeReportPdf = { showAgeReportPdfOptions = true },
                        onExportCsv = {
                            val csv = ChildSurveyImportExport.exportCsvForYear(db, selectedYear, students, settings)
                            onExportCsv("Child_Survey_${selectedYear}.csv", csv)
                        },
                        onOpenGuide = { showGuideDialogTab = 0 },
                        onDownloadGuidePdf = { downloadGuidePdf() }
                    )
                }
            }
        }
    }
    }

    // Dialogs
    editingChildPair?.let { (ch, sn) ->
        val dialogHouseholds = remember(db.households, pendingNewHousehold) {
            (db.households + listOfNotNull(pendingNewHousehold)).distinctBy { it.id }
        }
        key(editDialogNonce) {
            ChildSurveyEditChildDialog(
                initialChild = ch,
                initialSnapshot = sn,
                presetHouseholdId = presetHouseholdForNewChild,
                surveyYear = selectedYear,
                households = dialogHouseholds,
                settings = settings,
                surveyDb = db,
                students = students,
                academicSessions = academicSessions,
                initialBirthCertPrefill = pendingBirthCertPrefill,
                initialSiblingPrefill = pendingSiblingPrefill,
                catchmentVillages = tables.config.catchmentVillages,
                customFieldDefs = tables.config.customFields,
                onUpdateCatchmentVillages = { nextVillages ->
                    val nextCfg = tables.config.copy(catchmentVillages = nextVillages)
                    val nextMap = db.yearConfigs.toMutableMap().apply { put(selectedYear, nextCfg) }
                    persistDb(db.copy(yearConfigs = nextMap), "জরিপ এলাকার গ্রাম তালিকা আপডেট হয়েছে")
                },
                onOpenSurveySettings = { showYearConfigDialog = true },
                onOpenExistingChild = { dup ->
                    val existingSnap = db.snapshots.firstOrNull {
                        it.childId == dup.id && it.surveyYear == selectedYear
                    }
                    presetHouseholdForNewChild = null
                    pendingNewHousehold = null
                    pendingBirthCertPrefill = null
                    pendingSiblingPrefill = null
                    editDialogNonce++
                    editingChildPair = Pair(dup, existingSnap)
                },
                onOpenBirthCertScanner = onOpenBirthCertScanner,
                onDismiss = {
                    editingChildPair = null
                    presetHouseholdForNewChild = null
                    pendingNewHousehold = null
                    pendingBirthCertPrefill = null
                    pendingSiblingPrefill = null
                },
                onSave = { nextChild, nextSnap, hhObj ->
                    if (saveSurveyEntry(nextChild, nextSnap, hhObj, ch?.id, "শিশুর তথ্য সংরক্ষিত হয়েছে")) {
                        editingChildPair = null
                        presetHouseholdForNewChild = null
                        pendingNewHousehold = null
                        pendingBirthCertPrefill = null
                        pendingSiblingPrefill = null
                    }
                },
                onSaveAndAddSibling = { nextChild, nextSnap, hhObj, nextSiblingPrefill ->
                    if (saveSurveyEntry(
                            nextChild,
                            nextSnap,
                            hhObj,
                            ch?.id,
                            "${nextChild.name} সংরক্ষিত — এবার ভাই/বোনের তথ্য দিন"
                        )
                    ) {
                        pendingBirthCertPrefill = null
                        pendingNewHousehold = null
                        pendingSiblingPrefill = nextSiblingPrefill
                        presetHouseholdForNewChild = nextChild.householdId
                        editDialogNonce++
                        editingChildPair = Pair(null, null)
                    }
                }
            )
        }
    }

    editingHousehold?.let { (open, hh) ->
        if (open) {
            ChildSurveyHouseholdDialog(
                initialHousehold = hh,
                onDismiss = { editingHousehold = null },
                onSave = { savedHh ->
                    if (hh == null) {
                        editingHousehold = null
                        pendingNewHousehold = savedHh
                        pendingBirthCertPrefill = null
                        pendingSiblingPrefill = ChildSurveySmartAssist.familyPrefillFromHousehold(db, savedHh)
                        presetHouseholdForNewChild = savedHh.id
                        editDialogNonce++
                        editingChildPair = Pair(null, null)
                    } else {
                        val nextHh = db.households.filterNot { it.id == savedHh.id } + savedHh
                        persistDb(db.copy(households = nextHh), "খানার তথ্য সংরক্ষিত হয়েছে")
                        editingHousehold = null
                    }
                }
            )
        }
    }

    if (deleteConfirmChildren.isNotEmpty()) {
        val count = deleteConfirmChildren.size
        val sampleNames = deleteConfirmChildren.take(3).joinToString(", ") { "\"${it.name}\"" }
        val extraCount = count - 3
        AlertDialog(
            onDismissRequest = { deleteConfirmChildren = emptyList() },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier.fillMaxWidth(0.95f).widthIn(max = 680.dp),
            title = { Text("নির্বাচিত শিশুর তথ্য মুছবেন?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    buildString {
                        if (count == 1) {
                            append("${deleteConfirmChildren.first().name} (${deleteConfirmChildren.first().id}) জরিপ তালিকা থেকে মুছে যাবে।")
                        } else {
                            append("নির্বাচিত ${bn(count.toString())} জন শিশু ($sampleNames")
                            if (extraCount > 0) append(" এবং আরও ${bn(extraCount.toString())} জন")
                            append(") জরিপ তালিকা থেকে মুছে যাবে।")
                        }
                        append("\n\nনিজ বিদ্যালয়ের মূল শিক্ষার্থী তালিকা অপরিবর্তিত থাকবে। পরবর্তী ধাপে ফিঙ্গারপ্রিন্ট যাচাই লাগবে।")
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        biometricDeleteChildren = deleteConfirmChildren
                        deleteConfirmChildren = emptyList()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger),
                    modifier = Modifier.testTag("survey_delete_step1_confirm_btn")
                ) { Text("এগিয়ে যান") }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmChildren = emptyList() }) { Text("বাতিল") }
            }
        )
    }

    if (biometricDeleteChildren.isNotEmpty()) {
        val count = biometricDeleteChildren.size
        val desc = if (count == 1) {
            "\"${biometricDeleteChildren.first().name}\" এর জরিপ রেকর্ড স্থায়ীভাবে মুছে ফেলা হবে।"
        } else {
            "নির্বাচিত ${bn(count.toString())} জন শিশুর জরিপ রেকর্ড স্থায়ীভাবে মুছে ফেলা হবে।"
        }
        BiometricDeleteConfirmDialog(
            title = if (count == 1) "জরিপের শিশু মুছে ফেলা" else "${bn(count.toString())}টি জরিপ রেকর্ড মুছে ফেলা",
            description = desc,
            warningDescription = "$desc মুছে ফেলার পর পূর্বাবস্থায় ফেরানো যাবে না।",
            confirmButtonTestTag = "survey_biometric_delete_confirm_btn",
            onDismiss = { biometricDeleteChildren = emptyList() },
            onConfirmedDelete = {
                val idsToDelete = biometricDeleteChildren.map { it.id }.toSet()
                val nextChildren = db.children.filterNot { it.id in idsToDelete }
                val nextSnaps = db.snapshots.filterNot { it.childId in idsToDelete }
                persistDb(
                    db.copy(children = nextChildren, snapshots = nextSnaps),
                    "${bn(idsToDelete.size.toString())}টি রেকর্ড মুছে ফেলা হয়েছে"
                )
                selectedChildIds = selectedChildIds - idsToDelete
                biometricDeleteChildren = emptyList()
            }
        )
    }

    if (showMatchDialog) {
        ChildSurveyStudentMatchDialog(
            surveyYear = selectedYear,
            suggestions = matchSuggestions,
            unlistedStudents = unlistedStudents,
            settings = settings,
            onDismiss = { showMatchDialog = false },
            onApplySingleMatch = { sg, updateClass, updateAge ->
                val updated = ChildSurveyEngine.applyStudentMatchUpdate(
                    db = db,
                    suggestion = sg,
                    surveyYear = selectedYear,
                    settings = settings,
                    updateClassAndRoll = updateClass,
                    updateAgeFromStudentDob = updateAge
                )
                persistDb(updated, "${sg.child.name} আপডেট হয়েছে")
            },
            onApplyAllMatches = { updateClass, updateAge ->
                var working = db
                matchSuggestions.forEach { sg ->
                    working = ChildSurveyEngine.applyStudentMatchUpdate(
                        db = working,
                        suggestion = sg,
                        surveyYear = selectedYear,
                        settings = settings,
                        updateClassAndRoll = updateClass,
                        updateAgeFromStudentDob = updateAge
                    )
                }
                persistDb(working, "মোট ${bn(matchSuggestions.size.toString())} জনের তথ্য মিলানো হয়েছে")
            },
            onAddUnlistedStudent = { st, src ->
                val updated = ChildSurveyEngine.addSchoolStudentToSurvey(
                    db = db,
                    student = st,
                    surveyYear = selectedYear,
                    settings = settings,
                    enrollmentSource = src
                )
                persistDb(updated, "${st.name} জরিপে যুক্ত হয়েছে")
            },
            onOpenGuide = { showGuideDialogTab = 1 }
        )
    }

    if (showImportDialog) {
        ChildSurveyImportDialog(
            db = db,
            targetYear = selectedYear,
            students = students,
            settings = settings,
            academicSessions = academicSessions,
            onDismiss = { showImportDialog = false },
            onPickCsvFile = {
                csvFileLauncher.launch(
                    arrayOf(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                        "text/csv",
                        "text/tab-separated-values",
                        "text/*",
                        "*/*"
                    )
                )
            },
            onImportText = { raw ->
                pagerScope.launch {
                    val out = withContext(Dispatchers.Default) {
                        ChildSurveyImportExport.importDelimitedText(db, raw, selectedYear, settings)
                    }
                    selectedYear = out.detectedYear
                    persistDbAsync(
                        out.updatedDb,
                        "আমদানি সম্পন্ন: নতুন ${bn(out.importedChildrenCount.toString())}টি, আপডেট ${bn(out.updatedChildrenCount.toString())}টি"
                    ) {
                        showImportDialog = false
                    }
                }
            },
            onImportFormerOutcome = { out ->
                val dupSuffix = if (out.totalSkippedDuplicatesCount > 0) {
                    ", ডুপ্লিকেট বাদ ${bn(out.totalSkippedDuplicatesCount.toString())}টি"
                } else ""
                showImportDialog = false
                persistDbAsync(
                    out.updatedDb,
                    "প্রাক্তন তালিকায় যুক্ত: নতুন ${bn(out.importedCount.toString())}টি, আপডেট ${bn(out.updatedCount.toString())}টি$dupSuffix"
                )
            }
        )
    }

    if (showDirectFormerImportDialog) {
        ChildSurveyFormerImportDialog(
            db = db,
            defaultExitYear = "",
            targetSurveyYear = selectedYear,
            students = students,
            settings = settings,
            academicSessions = academicSessions,
            onDismiss = { showDirectFormerImportDialog = false },
            onConfirmImport = { out ->
                val dupSuffix = if (out.totalSkippedDuplicatesCount > 0) {
                    ", ডুপ্লিকেট বাদ ${bn(out.totalSkippedDuplicatesCount.toString())}টি"
                } else ""
                showDirectFormerImportDialog = false
                persistDbAsync(
                    out.updatedDb,
                    "প্রাক্তন তালিকায় যুক্ত: নতুন ${bn(out.importedCount.toString())}টি, আপডেট ${bn(out.updatedCount.toString())}টি$dupSuffix"
                )
            }
        )
    }

    if (holdConfirmChildren.isNotEmpty()) {
        val count = holdConfirmChildren.size
        val sampleNames = holdConfirmChildren.take(3).joinToString(", ") { "\"${it.name}\"" }
        val extraCount = count - 3
        AlertDialog(
            onDismissRequest = { holdConfirmChildren = emptyList() },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier.fillMaxWidth(0.95f).widthIn(max = 680.dp),
            title = { Text("ভাসমান (হোল্ড) হিসেবে রাখবেন?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    buildString {
                        if (count == 1) {
                            append("${holdConfirmChildren.first().name} কে শ্রেণি ও সক্রিয় জরিপ থেকে সরিয়ে ভাসমান (হোল্ড) তালিকায় রাখা হবে।")
                        } else {
                            append("নির্বাচিত ${bn(count.toString())} জন ($sampleNames")
                            if (extraCount > 0) append(" এবং আরও ${bn(extraCount.toString())} জন")
                            append(") কে শ্রেণি ও সক্রিয় জরিপ থেকে সরিয়ে ভাসমান (হোল্ড) তালিকায় রাখা হবে।")
                        }
                        append("\n\nতথ্য মুছে যাবে না — পরে হদিস পাওয়া গেলে পুনরায় সক্রিয় করতে বা প্রাক্তন তালিকায় নিতে পারবেন।")
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val ids = holdConfirmChildren.map { it.id }.toSet()
                        val now = System.currentTimeMillis()
                        val existingByChild = db.snapshots
                            .filter { it.surveyYear == selectedYear && it.childId in ids }
                            .associateBy { it.childId }
                        val resolvedByChild = resolvedItems.associateBy { it.child.id }
                        val updatedSnaps = ids.map { cid ->
                            val prev = existingByChild[cid] ?: resolvedByChild[cid]?.snapshot
                            if (prev != null) {
                                prev.copy(
                                    snapshotId = "${selectedYear}_$cid",
                                    surveyYear = selectedYear,
                                    educationStatus = SurveyEducationStatus.HOLD_OR_COMPLETED,
                                    attendsRegularly = "প্রযোজ্য নয়",
                                    updatedAtMs = now
                                )
                            } else {
                                SurveyYearSnapshot(
                                    snapshotId = "${selectedYear}_$cid",
                                    childId = cid,
                                    surveyYear = selectedYear,
                                    educationStatus = SurveyEducationStatus.HOLD_OR_COMPLETED,
                                    classLabel = "Hold",
                                    attendsRegularly = "প্রযোজ্য নয়",
                                    updatedAtMs = now
                                )
                            }
                        }
                        val nextSnaps = db.snapshots.filterNot {
                            it.surveyYear == selectedYear && it.childId in ids
                        } + updatedSnaps
                        persistDb(
                            db.copy(snapshots = nextSnaps),
                            "${bn(ids.size.toString())} জনকে ভাসমান (হোল্ড) তালিকায় সংরক্ষণ করা হয়েছে"
                        )
                        selectedChildIds = selectedChildIds - ids
                        holdConfirmChildren = emptyList()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AmberNotice, contentColor = Color.White),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("survey_hold_confirm_btn")
                ) { Text("হোল্ড করুন") }
            },
            dismissButton = {
                TextButton(
                    onClick = { holdConfirmChildren = emptyList() },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text("বাতিল") }
            }
        )
    }

    if (showHoldChildrenDialog) {
        ChildSurveyHoldChildrenDialog(
            surveyYear = selectedYear,
            holdItems = holdSurveyItems,
            onDismiss = { showHoldChildrenDialog = false },
            onEditItem = { item ->
                showHoldChildrenDialog = false
                presetHouseholdForNewChild = null
                pendingBirthCertPrefill = null
                pendingSiblingPrefill = null
                editDialogNonce++
                editingChildPair = Pair(item.child, item.snapshot)
            },
            onMoveOneToFormer = { item ->
                val updated = ChildSurveyEngine.moveHoldSurveyChildToFormer(db, item.child.id, selectedYear)
                persistDb(updated, "${item.child.name} প্রাক্তন তালিকায় স্থানান্তরিত হয়েছে")
            },
            onMoveAllToFormer = {
                val holdIds = holdSurveyItems.map { it.child.id }.distinct()
                var working = db
                holdIds.forEach { cid ->
                    working = ChildSurveyEngine.moveHoldSurveyChildToFormer(working, cid, selectedYear)
                }
                persistDb(
                    working,
                    "${bn(holdIds.size.toString())} জন ভাসমান শিশুকে প্রাক্তন তালিকায় নেওয়া হয়েছে"
                )
            }
        )
    }

    if (showFormerStudentsDialog) {
        ChildSurveyFormerStudentsDialog(
            db = db,
            surveyYear = selectedYear,
            students = students,
            settings = settings,
            academicSessions = academicSessions,
            onDismiss = { showFormerStudentsDialog = false },
            onSaveFormerStudent = { saved ->
                val exists = db.formerStudents.any { it.id == saved.id }
                val nextFormer = db.formerStudents.filterNot { it.id == saved.id } + saved
                persistDb(
                    db.copy(formerStudents = nextFormer),
                    if (exists) "প্রাক্তন শিক্ষার্থীর তথ্য আপডেট হয়েছে" else "${saved.name} প্রাক্তন তালিকায় সংরক্ষিত হয়েছে"
                )
            },
            onDeleteFormerStudent = { target ->
                persistDb(
                    db.copy(formerStudents = db.formerStudents.filterNot { it.id == target.id }),
                    "${target.name} প্রাক্তন তালিকা থেকে মুছে ফেলা হয়েছে"
                )
            },
            onImportArchivedAlumni = {
                pagerScope.launch {
                    val (nextDb, added) = withContext(Dispatchers.Default) {
                        ChildSurveyEngine.importArchivedAlumniToFormerStudents(
                            db = db,
                            academicSessions = academicSessions,
                            settings = settings
                        )
                    }
                    if (added > 0) {
                        persistDbAsync(nextDb, "আর্কাইভ থেকে ${bn(added.toString())} জন প্রাক্তন শিক্ষার্থী যুক্ত হয়েছে")
                    } else {
                        Toast.makeText(ctx, "আর্কাইভের সব প্রাক্তন শিক্ষার্থী ইতোমধ্যে যুক্ত আছে", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onMoveHoldSurveyChildren = {
                pagerScope.launch {
                    val (working, movedCount) = withContext(Dispatchers.Default) {
                        val holdIds = db.snapshots
                            .filter { it.surveyYear == selectedYear && it.educationStatus == SurveyEducationStatus.HOLD_OR_COMPLETED }
                            .map { it.childId }
                            .distinct()
                        var acc = db
                        holdIds.forEach { cid ->
                            acc = ChildSurveyEngine.moveHoldSurveyChildToFormer(acc, cid, selectedYear)
                        }
                        acc to holdIds.size
                    }
                    persistDbAsync(
                        working,
                        "${bn(movedCount.toString())} জন 'প্রাক্তন/Hold' শিশুকে জরিপ থেকে সরিয়ে প্রাক্তন তালিকায় নেওয়া হয়েছে"
                    )
                }
            },
            onImportFormerOutcome = { out ->
                val dupSuffix = if (out.totalSkippedDuplicatesCount > 0) {
                    ", ডুপ্লিকেট বাদ ${bn(out.totalSkippedDuplicatesCount.toString())}টি"
                } else ""
                persistDbAsync(
                    out.updatedDb,
                    "প্রাক্তন তালিকায় যুক্ত: নতুন ${bn(out.importedCount.toString())}টি, আপডেট ${bn(out.updatedCount.toString())}টি$dupSuffix"
                )
            },
            onExportCsv = {
                pagerScope.launch {
                    val csv = withContext(Dispatchers.Default) {
                        ChildSurveyImportExport.exportFormerStudentsCsv(db.formerStudents)
                    }
                    onExportCsv("Former_Students.csv", csv)
                }
            },
            onAddSiblingToSurvey = { former ->
                val famPrefill = ChildSurveySmartAssist.familyPrefillFromFormerStudent(former, db)
                showFormerStudentsDialog = false
                pendingBirthCertPrefill = null
                pendingSiblingPrefill = famPrefill
                presetHouseholdForNewChild = famPrefill.householdId.takeIf { it.isNotBlank() }
                editDialogNonce++
                editingChildPair = Pair(null, null)
            }
        )
    }

    if (showRolloverDialog) {
        ChildSurveyRolloverDialog(
            db = db,
            currentYear = selectedYear,
            onDismiss = { showRolloverDialog = false },
            onConfirmRollover = { srcYr, dstYr ->
                val res = ChildSurveyEngine.rolloverFromYear(db, srcYr, dstYr, settings)
                selectedYear = dstYr
                persistDb(
                    res.updatedDb,
                    "${bn(dstYr.toString())} সাল চালু: ${bn(res.carriedCount.toString())}টি রেকর্ড এসেছে"
                )
                showRolloverDialog = false
            }
        )
    }

    if (showYearConfigDialog) {
        ChildSurveyYearConfigDialog(
            initialConfig = tables.config,
            availableVillages = availableCatchmentVillages,
            knownExternalInstitutions = knownExternalInstitutions,
            defaultSchoolName = settings.school,
            onDismiss = { showYearConfigDialog = false },
            onSave = { nextCfg ->
                val nextMap = db.yearConfigs.toMutableMap().apply { put(selectedYear, nextCfg) }
                persistDb(db.copy(yearConfigs = nextMap), "জরিপ সেটিংস সংরক্ষিত")
                showYearConfigDialog = false
            }
        )
    }

    if (showPdfPreview) {
        ChildSurveyPdfPreviewDialog(
            payload = pdfPayload,
            onDismiss = { showPdfPreview = false },
            onExportPdf = {
                showPdfPreview = false
                onExportPdf(pdfPayload)
            },
            onPrintPdf = {
                ChildSurveyPdfGen.print(ctx, pdfPayload, "Child_Survey_$selectedYear")
            },
            onEmailPdf = {
                showPdfPreview = false
                onEmailPdf(pdfPayload)
            }
        )
    }

    if (showRegisterPdfOptions) {
        ChildSurveyRegisterPdfOptionsDialog(
            surveyYear = selectedYear,
            items = activeSurveyItems,
            settings = settings,
            canExportPdf = canExportPdf,
            onDismiss = { showRegisterPdfOptions = false },
            onPreview = { payload, fileName ->
                showRegisterPdfOptions = false
                registerPreviewPair = payload to fileName
            },
            onExportPdf = { payload, fileName ->
                showRegisterPdfOptions = false
                onExportRegisterPdf(payload, fileName)
            },
            onPrintPdf = { payload, fileName ->
                showRegisterPdfOptions = false
                ChildSurveyRegisterPdfGen.print(ctx, payload, fileName.removeSuffix(".pdf"))
            },
            onEmailPdf = { payload, fileName ->
                showRegisterPdfOptions = false
                onEmailRegisterPdf(payload, fileName)
            }
        )
    }

    registerPreviewPair?.let { (payload, fileName) ->
        ChildSurveyRegisterPreviewDialog(
            payload = payload,
            onDismiss = { registerPreviewPair = null },
            onExportPdf = {
                registerPreviewPair = null
                onExportRegisterPdf(payload, fileName)
            },
            onPrintPdf = {
                ChildSurveyRegisterPdfGen.print(ctx, payload, fileName.removeSuffix(".pdf"))
            },
            onEmailPdf = {
                registerPreviewPair = null
                onEmailRegisterPdf(payload, fileName)
            }
        )
    }

    if (showHouseholdPdfOptions) {
        ChildSurveyHouseholdPdfOptionsDialog(
            surveyYear = selectedYear,
            households = householdSummaries,
            settings = settings,
            config = tables.config,
            canExportPdf = canExportPdf,
            onDismiss = { showHouseholdPdfOptions = false },
            onPreview = { payload, fileName ->
                showHouseholdPdfOptions = false
                householdPreviewPair = payload to fileName
            },
            onExportPdf = { payload, fileName ->
                showHouseholdPdfOptions = false
                onExportHouseholdPdf(payload, fileName)
            },
            onPrintPdf = { payload, fileName ->
                showHouseholdPdfOptions = false
                ChildSurveyHouseholdPdfGen.print(ctx, payload, fileName.removeSuffix(".pdf"))
            },
            onEmailPdf = { payload, fileName ->
                showHouseholdPdfOptions = false
                onEmailHouseholdPdf(payload, fileName)
            }
        )
    }

    householdPreviewPair?.let { (payload, fileName) ->
        ChildSurveyHouseholdPreviewDialog(
            payload = payload,
            onDismiss = { householdPreviewPair = null },
            onExportPdf = {
                householdPreviewPair = null
                onExportHouseholdPdf(payload, fileName)
            },
            onPrintPdf = {
                ChildSurveyHouseholdPdfGen.print(ctx, payload, fileName.removeSuffix(".pdf"))
            },
            onEmailPdf = {
                householdPreviewPair = null
                onEmailHouseholdPdf(payload, fileName)
            }
        )
    }

    if (showAgeReportPdfOptions) {
        ChildSurveyAgeReportPdfOptionsDialog(
            surveyYear = selectedYear,
            items = resolvedItems,
            households = householdSummaries,
            settings = settings,
            config = tables.config,
            canExportPdf = canExportPdf,
            onOpenSettings = {
                showAgeReportPdfOptions = false
                showYearConfigDialog = true
            },
            onDismiss = { showAgeReportPdfOptions = false },
            onPreview = { payload, fileName ->
                showAgeReportPdfOptions = false
                ageReportPreviewPair = payload to fileName
            },
            onExportPdf = { payload, fileName ->
                showAgeReportPdfOptions = false
                onExportAgeReportPdf(payload, fileName)
            },
            onPrintPdf = { payload, fileName ->
                showAgeReportPdfOptions = false
                ChildSurveyAgeReportPdfGen.print(ctx, payload, fileName.removeSuffix(".pdf"))
            },
            onEmailPdf = { payload, fileName ->
                showAgeReportPdfOptions = false
                onEmailAgeReportPdf(payload, fileName)
            }
        )
    }

    ageReportPreviewPair?.let { (payload, fileName) ->
        ChildSurveyAgeReportPreviewDialog(
            payload = payload,
            onDismiss = { ageReportPreviewPair = null },
            onExportPdf = {
                ageReportPreviewPair = null
                onExportAgeReportPdf(payload, fileName)
            },
            onPrintPdf = {
                ChildSurveyAgeReportPdfGen.print(ctx, payload, fileName.removeSuffix(".pdf"))
            },
            onEmailPdf = {
                ageReportPreviewPair = null
                onEmailAgeReportPdf(payload, fileName)
            }
        )
    }

    showGuideDialogTab?.let { initialGuideTab ->
        ChildSurveyGuideDialog(
            payload = guidePayload,
            initialTab = initialGuideTab,
            canExportPdf = canExportPdf,
            onDismiss = { showGuideDialogTab = null },
            onPreviewPdf = { showGuidePdfPreview = true },
            onDownloadPdf = { downloadGuidePdf() },
            onPrintPdf = { printGuidePdf() },
            onSharePdf = { shareGuidePdf() }
        )
    }

    if (showGuidePdfPreview) {
        ChildSurveyGuidePdfPreviewDialog(
            payload = guidePayload,
            onDismiss = { showGuidePdfPreview = false },
            onExportPdf = {
                showGuidePdfPreview = false
                downloadGuidePdf()
            },
            onPrintPdf = { printGuidePdf() },
            onEmailPdf = { shareGuidePdf() }
        )
    }
}

private data class SurveyBottomTabSpec(
    val index: Int,
    val label: String,
    val badgeCount: Int?,
    val icon: ImageVector,
    val testTag: String
)

@Composable
private fun SurveyBottomTabBar(
    selectedTab: Int,
    childrenCount: Int,
    householdsCount: Int,
    onSelectTab: (Int) -> Unit
) {
    val items = listOf(
        SurveyBottomTabSpec(0, "জরিপ", childrenCount, Icons.Rounded.People, "survey_tab_children"),
        SurveyBottomTabSpec(1, "খানা", householdsCount, Icons.Rounded.Home, "survey_tab_households"),
        SurveyBottomTabSpec(2, "বিভাগ", null, Icons.Rounded.School, "survey_tab_breakdown"),
        SurveyBottomTabSpec(3, "ছক", null, Icons.Rounded.Description, "survey_tab_tables"),
        SurveyBottomTabSpec(4, "পিডিএফ", null, Icons.Rounded.PictureAsPdf, "survey_tab_pdf")
    )
    Surface(
        color = SurveyThemeTokens.bottomBarSurface(),
        border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder()),
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { tab ->
                val isSelected = selectedTab == tab.index
                Surface(
                    onClick = { onSelectTab(tab.index) },
                    shape = RoundedCornerShape(11.dp),
                    color = if (isSelected) SurveyThemeTokens.bottomBarIndicator() else Color.Transparent,
                    border = if (isSelected) BorderStroke(1.dp, TealPrimary.copy(alpha = 0.38f)) else null,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag(tab.testTag)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (isSelected) TealPrimary else SlateMuted,
                                modifier = Modifier.size(17.dp)
                            )
                            if (tab.badgeCount != null && tab.badgeCount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isSelected) TealPrimary else TealSoft,
                                    border = BorderStroke(0.5.dp, TealPrimary.copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        text = bn(tab.badgeCount.toString()),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else TealPrimary,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = tab.label,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) TealPrimary else SlateText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SurveyHeaderMetricCard(
    label: String,
    value: String,
    containerColor: Color,
    borderColor: Color,
    accentColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        border = BorderStroke(if (selected) 1.4.dp else 1.dp, borderColor),
        shadowElevation = 0.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 5.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            Text(
                text = label,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (selected && accentColor == Color.White) Color.White.copy(alpha = 0.92f) else SlateMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                fontSize = 12.5.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SurveyCompactPill(
    label: String,
    selected: Boolean,
    accent: Color = TealPrimary,
    showCheck: Boolean = false,
    icon: ImageVector? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedFill = surveySelectedFillColor(accent)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) selectedFill else Color.Transparent,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) selectedFill else SlateOutline
        ),
        shadowElevation = 0.dp,
        modifier = modifier.heightIn(min = 26.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (selected) Color.White else accent,
                    modifier = Modifier.size(12.dp)
                )
            } else if (showCheck) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
            }
            Text(
                label,
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else SlateText,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SurveyCardActionChip(
    onClick: () -> Unit,
    containerColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(7.dp),
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    Surface(
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp,
        modifier = modifier
            .heightIn(min = 24.dp)
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            content = content
        )
    }
}

@Composable
private fun SurveyCompactSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SurveyThemeTokens.cardSurface(),
        border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder()),
        shadowElevation = 0.dp,
        modifier = modifier.height(34.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = SlateMuted, modifier = Modifier.size(16.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        placeholder,
                        fontSize = 12.sp,
                        color = SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 12.5.sp, color = SlateText),
                    cursorBrush = SolidColor(TealPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (value.isNotEmpty()) {
                IconButton(
                    onClick = { onValueChange("") },
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "খোঁজা মুছুন", tint = SlateMuted, modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}

private data class SurveyChildCardDisplayModel(
    val item: SurveyResolvedItem,
    val progression: SurveyClassProgressionInfo?,
    val incompleteReason: String?,
    val parentLine: String,
    val addressMobileLine: String,
    val classOrReasonLine: String,
    val otherSchoolName: String?,
    val isPromoted: Boolean,
    val isSameClass: Boolean,
    val isManualRepeater: Boolean,
    val isConfirmed: Boolean
)

@Composable
private fun SurveyChildrenTab(
    items: List<SurveyResolvedItem>,
    progressionByChildId: Map<String, SurveyClassProgressionInfo>,
    customFieldDefs: List<com.kgps.result.CustomFieldDef>,
    householdSerialById: Map<String, String>,
    listState: LazyListState,
    isHeaderCollapsed: Boolean,
    selectedChildIds: Set<String>,
    onToggleSelectChild: (String) -> Unit,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    statusFilter: SurveyEducationStatus?,
    onStatusFilterChange: (SurveyEducationStatus?) -> Unit,
    quickFilter: SurveyQuickFilter,
    onClearQuickFilter: () -> Unit,
    onEditItem: (SurveyResolvedItem) -> Unit,
    onAddSiblingFromChild: (SurveyResolvedItem) -> Unit,
    onToggleConfirm: (SurveyResolvedItem) -> Unit,
    onOpenImport: () -> Unit,
    onOpenMatch: () -> Unit,
    onOpenBirthCert: (() -> Unit)? = null,
    onOpenRegisterPdf: () -> Unit,
    formerStudentsCount: Int = 0,
    onOpenFormerStudents: () -> Unit = {}
) {
    val ctx = LocalContext.current
    val statusCounts = remember(items) {
        SurveyEducationStatus.entries.associateWith { st ->
            items.count { it.snapshot.educationStatus == st }
        }
    }
    val todayEntryStr = remember { ChildSurveyEngine.todayEntryDateStr() }
    val todayEntryCount = remember(items, todayEntryStr) {
        items.count { ChildSurveyEngine.resolveSnapshotEntryDate(it.snapshot) == todayEntryStr }
    }
    val cardModels = remember(items, progressionByChildId, customFieldDefs, householdSerialById) {
        items.map { item ->
            val progression = progressionByChildId[item.child.id]
            val incomplete = surveyIncompleteReason(item)
            val parentLine = buildList {
                if (item.child.fatherName.isNotBlank()) add("পিতা: ${item.child.fatherName}")
                if (item.child.motherName.isNotBlank()) add("মাতা: ${item.child.motherName}")
            }.joinToString(" • ")

            val addressMobileLine = buildList {
                if (item.child.village.isNotBlank()) add("গ্রাম: ${item.child.village}")
                if (item.child.mobile.isNotBlank()) add("মোবাইল: ${bn(item.child.mobile)}")
            }.joinToString(" • ")

            val customSummary = customFieldDefs.mapNotNull { cf ->
                val v = item.child.customValues[cf.key]?.trim().orEmpty()
                if (v.isNotEmpty()) "${cf.label}: $v" else null
            }

            val status = item.snapshot.educationStatus
            val otherSchoolTag = if (status == SurveyEducationStatus.OTHER_SCHOOL) {
                item.snapshot.institutionName.trim().takeIf { it.isNotEmpty() }
            } else {
                null
            }

            val isPromoted = progression?.status == SurveyClassProgressionStatus.PROMOTED
            val isSameClass = progression?.status == SurveyClassProgressionStatus.SAME_CLASS
            val isManualRepeater = item.snapshot.classProgressionOverride.equals("same", ignoreCase = true)

            val classOrReasonLine = buildList {
                when (status) {
                    SurveyEducationStatus.OWN_SCHOOL,
                    SurveyEducationStatus.OTHER_SCHOOL -> {
                        if (item.snapshot.classLabel.isNotBlank()) {
                            val progSuffix = when (progression?.status) {
                                SurveyClassProgressionStatus.PROMOTED -> " (উন্নীত)"
                                SurveyClassProgressionStatus.SAME_CLASS -> " (একই শ্রেণি)"
                                else -> ""
                            }
                            add("শ্রেণি: ${item.snapshot.classLabel}$progSuffix")
                        }
                        if (item.snapshot.attendsRegularly.isNotBlank() && item.snapshot.attendsRegularly != "হ্যাঁ") {
                            add("নিয়মিত: ${item.snapshot.attendsRegularly}")
                        }
                    }
                    SurveyEducationStatus.HOLD_OR_COMPLETED -> {
                        val cls = item.snapshot.classLabel.trim()
                        val isPlaceholderHold = cls.isEmpty() || cls.equals("hold", ignoreCase = true) ||
                            cls.contains("ভাসমান") || cls.contains("হোল্ড")
                        if (!isPlaceholderHold) {
                            add("শেষ শ্রেণি: $cls")
                        }
                        val note = item.snapshot.remarks.trim()
                        if (note.isNotEmpty()) {
                            add(note)
                        } else {
                            add("হদিস নেই / ভাসমান")
                        }
                    }
                    SurveyEducationStatus.NOT_ENROLLED,
                    SurveyEducationStatus.DROPOUT -> {
                        val reason = item.snapshot.dropoutReason.trim()
                        if (reason.isNotEmpty()) {
                            add("কারণ: $reason")
                        } else if (item.snapshot.remarks.isNotBlank()) {
                            add("মন্তব্য: ${item.snapshot.remarks.trim()}")
                        } else {
                            add(if (status == SurveyEducationStatus.DROPOUT) "পড়াশোনা বন্ধ" else "বিদ্যালয়ে ভর্তি নয়")
                        }
                    }
                }
                item.household?.let { hh ->
                    val hhSerial = householdSerialById[hh.id].orEmpty()
                    if (hhSerial.isNotEmpty()) {
                        add("$hhSerial (${bn(hh.totalFamilyMembers.toString())} জন)")
                    } else {
                        add("খানা: ${bn(hh.totalFamilyMembers.toString())} জন")
                    }
                }
                addAll(customSummary)
            }.joinToString(" • ")

            SurveyChildCardDisplayModel(
                item = item,
                progression = progression,
                incompleteReason = incomplete,
                parentLine = parentLine,
                addressMobileLine = addressMobileLine,
                classOrReasonLine = classOrReasonLine,
                otherSchoolName = otherSchoolTag,
                isPromoted = isPromoted,
                isSameClass = isSameClass,
                isManualRepeater = isManualRepeater,
                isConfirmed = item.snapshot.confirmedAtMs > 0L
            )
        }
    }

    val filtered by remember(cardModels, searchQuery, statusFilter, quickFilter) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            val qAscii = fromBn(q)
            cardModels.filter { model ->
                val item = model.item
                val okQuick = when (quickFilter) {
                    SurveyQuickFilter.ALL -> true
                    SurveyQuickFilter.CONFIRMED -> model.isConfirmed
                    SurveyQuickFilter.INCOMPLETE -> model.incompleteReason != null
                }
                val okStatus = statusFilter == null || item.snapshot.educationStatus == statusFilter
                val okQuery = q.isEmpty() ||
                    item.child.name.lowercase().contains(q) ||
                    item.child.id.lowercase().contains(q) ||
                    item.child.fatherName.lowercase().contains(q) ||
                    item.child.motherName.lowercase().contains(q) ||
                    item.child.village.lowercase().contains(q) ||
                    fromBn(item.child.mobile).lowercase().contains(qAscii) ||
                    fromBn(item.child.birthRegNo).lowercase().contains(qAscii) ||
                    item.snapshot.classLabel.lowercase().contains(q) ||
                    item.snapshot.institutionName.lowercase().contains(q) ||
                    item.snapshot.dropoutReason.lowercase().contains(q)
                okQuick && okStatus && okQuery
            }
        }
    }

    val incompleteBorderColor = if (AppThemeState.isDark) {
        Color(0xFFF59E0B).copy(alpha = 0.6f)
    } else {
        Color(0xFFE5A93B)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SurveyCompactSearchBar(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = "নাম, পিতা, গ্রাম, মোবাইল, শ্রেণি...",
                    modifier = Modifier.weight(1f).testTag("survey_search_input")
                )
                Surface(
                    onClick = onOpenRegisterPdf,
                    shape = RoundedCornerShape(10.dp),
                    color = TealSoft,
                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
                    shadowElevation = 0.dp,
                    modifier = Modifier.height(34.dp).testTag("survey_open_register_form_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(15.dp), tint = TealPrimary)
                        Text(
                            if (todayEntryCount > 0) "ফর্ম (${bn(todayEntryCount.toString())})" else "ফর্ম",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TealPrimary
                        )
                    }
                }
            }
            AnimatedVisibility(
                visible = !isHeaderCollapsed,
                enter = expandVertically(tween(180)) + fadeIn(tween(150)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(120))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .blockParentHorizontalPagerSwipe()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val allSel = statusFilter == null && quickFilter == SurveyQuickFilter.ALL
                    SurveyCompactPill(
                        label = "সব (${bn(items.size.toString())})",
                        selected = allSel,
                        showCheck = allSel,
                        onClick = { onStatusFilterChange(null) }
                    )
                    SurveyEducationStatus.entries
                        .filter { it != SurveyEducationStatus.HOLD_OR_COMPLETED }
                        .forEach { st ->
                            val cnt = statusCounts[st] ?: 0
                            val stSel = statusFilter == st
                            val stAccent = surveyStatusAccentColor(st)
                            SurveyCompactPill(
                                label = "${st.shortBn} (${bn(cnt.toString())})",
                                selected = stSel,
                                accent = stAccent,
                                showCheck = stSel,
                                onClick = { onStatusFilterChange(if (stSel) null else st) }
                            )
                        }
                    if (quickFilter != SurveyQuickFilter.ALL) {
                        SurveyCompactPill(
                            label = if (quickFilter == SurveyQuickFilter.CONFIRMED) "নিশ্চিত ✕" else "অসম্পূর্ণ ✕",
                            selected = true,
                            accent = if (quickFilter == SurveyQuickFilter.CONFIRMED) EmeraldGrade else AmberNotice,
                            showCheck = false,
                            onClick = onClearQuickFilter
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.People, contentDescription = null, tint = SlateMuted, modifier = Modifier.size(40.dp))
                    Text(
                        when {
                            items.isEmpty() -> "এই বছরে এখনো কোনো জরিপের শিশু যোগ করা হয়নি"
                            quickFilter == SurveyQuickFilter.INCOMPLETE -> "সব শিশুর বয়স ও শ্রেণির তথ্য সম্পূর্ণ আছে"
                            else -> "খোঁজার সাথে কোনো শিশু মেলেনি"
                        },
                        fontWeight = FontWeight.SemiBold,
                        color = SlateText
                    )
                    if (items.isEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (onOpenBirthCert != null) {
                                OutlinedButton(onClick = onOpenBirthCert) {
                                    Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("জন্ম নিবন্ধন স্ক্যান")
                                }
                            }
                            OutlinedButton(onClick = onOpenImport) {
                                Text("Excel/CSV আমদানি")
                            }
                            Button(onClick = onOpenMatch) {
                                Text("শিক্ষার্থী থেকে আনুন")
                            }
                        }
                    }
                }
            }
        } else {
            val selectionActive = selectedChildIds.isNotEmpty()
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 8.dp,
                    end = 8.dp,
                    top = 1.dp,
                    bottom = if (selectionActive) 84.dp else 72.dp
                ),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(filtered, key = { it.item.child.id }) { model ->
                    val item = model.item
                    val stColor = surveyStatusAccentColor(item.snapshot.educationStatus)
                    val isConfirmed = model.isConfirmed
                    val isSelected = item.child.id in selectedChildIds
                    val isIncomplete = model.incompleteReason != null
                    val genderBadge = surveyGenderBadgeSpec(item.child.gender)
                    val religionBadge = surveyReligionBadgeSpec(item.child.religion)

                    val cardBorderColor = when {
                        isSelected -> RoseDanger
                        isIncomplete -> incompleteBorderColor
                        isConfirmed -> EmeraldGrade.copy(alpha = 0.42f)
                        else -> SurveyThemeTokens.cardBorder()
                    }
                    val cardContainerColor = when {
                        isSelected -> RoseBg.copy(alpha = 0.55f)
                        else -> SurveyThemeTokens.cardSurface()
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = cardContainerColor),
                        border = BorderStroke(
                            width = if (isSelected) 1.6.dp else 1.dp,
                            color = cardBorderColor
                        ),
                        shape = RoundedCornerShape(11.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier.testTag("survey_child_card_${item.child.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = {
                                        if (selectionActive) {
                                            onToggleSelectChild(item.child.id)
                                        } else {
                                            onEditItem(item)
                                        }
                                    },
                                    onLongClick = { onToggleSelectChild(item.child.id) }
                                )
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            // Top Row: Name + Gender/Religion (Left) | Age + Status side-by-side (Right)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).padding(end = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = item.child.name,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp,
                                        color = SlateText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (genderBadge != null) {
                                        Icon(
                                            imageVector = genderBadge.first,
                                            contentDescription = item.child.gender.labelBn,
                                            tint = genderBadge.second,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    if (religionBadge != null) {
                                        Icon(
                                            imageVector = religionBadge.first,
                                            contentDescription = item.child.religion,
                                            tint = religionBadge.second,
                                            modifier = Modifier.size(12.5.dp)
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    val ageMissing = item.resolvedAgeYears == null || item.resolvedAgeYears < 0
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (ageMissing) AmberBg else TealSoft,
                                        border = BorderStroke(
                                            1.dp,
                                            if (ageMissing) AmberNotice.copy(alpha = 0.4f) else TealPrimary.copy(alpha = 0.25f)
                                        )
                                    ) {
                                        Text(
                                            text = item.ageBucketLabel,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (ageMissing) AmberNotice else TealPrimary,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = stColor.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, stColor.copy(alpha = 0.3f))
                                    ) {
                                        Text(
                                            text = item.snapshot.educationStatus.shortBn,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = stColor,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }

                            // Parent row (full width, tight spacing below name)
                            if (model.parentLine.isNotBlank()) {
                                Text(
                                    text = model.parentLine,
                                    fontSize = 11.5.sp,
                                    color = SlateMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            // Village & Mobile + Compact Call Chip
                            if (model.addressMobileLine.isNotBlank() || item.child.mobile.isNotBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = model.addressMobileLine,
                                        fontSize = 11.5.sp,
                                        color = SlateMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f).padding(end = 6.dp)
                                    )
                                    if (item.child.mobile.isNotBlank()) {
                                        SurveyCardActionChip(
                                            onClick = {
                                                launchStudentDial(ctx, fromBn(item.child.mobile)) { msg ->
                                                    Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            containerColor = EmeraldSoft,
                                            borderColor = EmeraldGrade.copy(alpha = 0.4f),
                                            modifier = Modifier.testTag("survey_call_child_${item.child.id}")
                                        ) {
                                            Icon(
                                                Icons.Rounded.Call,
                                                contentDescription = "কল করুন",
                                                tint = EmeraldGrade,
                                                modifier = Modifier.size(11.5.dp)
                                            )
                                            Text(
                                                text = "কল",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = EmeraldGrade,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            // Class / Other School Tag / Dropout-NotEnrolled Reason
                            if (model.classOrReasonLine.isNotBlank() || model.otherSchoolName != null) {
                                val boxBg = when {
                                    model.isPromoted -> SurveyThemeTokens.promotedBg()
                                    model.isSameClass -> if (model.isManualRepeater) RoseBg else AmberBg.copy(alpha = 0.85f)
                                    else -> SurveyThemeTokens.pillSurface()
                                }
                                val boxBorder = when {
                                    model.isPromoted -> SurveyThemeTokens.promotedFg().copy(alpha = 0.45f)
                                    model.isSameClass -> if (model.isManualRepeater) RoseDanger.copy(alpha = 0.45f) else AmberNotice.copy(alpha = 0.4f)
                                    else -> SurveyThemeTokens.cardBorder().copy(alpha = 0.65f)
                                }
                                val boxTextColor = when {
                                    model.isPromoted -> SurveyThemeTokens.promotedFg()
                                    model.isSameClass -> if (model.isManualRepeater) RoseDanger else AmberNotice
                                    else -> SlateText
                                }
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = boxBg,
                                    border = BorderStroke(1.dp, boxBorder)
                                ) {
                                    FlowRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        if (model.classOrReasonLine.isNotBlank()) {
                                            Text(
                                                text = model.classOrReasonLine,
                                                fontSize = 11.5.sp,
                                                fontWeight = if (model.isPromoted || model.isSameClass) FontWeight.SemiBold else FontWeight.Normal,
                                                color = boxTextColor
                                            )
                                        }
                                        if (model.otherSchoolName != null) {
                                            Surface(
                                                shape = RoundedCornerShape(5.dp),
                                                color = IndigoSoft,
                                                border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.3f))
                                            ) {
                                                Text(
                                                    text = model.otherSchoolName,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = IndigoOffice,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 0.5.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Yellow Warning Strip when age or class is missing
                            if (model.incompleteReason != null) {
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = AmberBg,
                                    border = BorderStroke(1.dp, AmberBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                Icons.Rounded.WarningAmber,
                                                contentDescription = null,
                                                tint = AmberNotice,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = model.incompleteReason,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = AmberNotice,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        SurveyCardActionChip(
                                            onClick = { onEditItem(item) },
                                            shape = RoundedCornerShape(5.dp),
                                            containerColor = AmberNotice.copy(alpha = 0.14f),
                                            borderColor = AmberNotice.copy(alpha = 0.4f),
                                            modifier = Modifier.testTag("survey_incomplete_add_${item.child.id}")
                                        ) {
                                            Text(
                                                text = "যোগ করুন",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = AmberNotice,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            // Compact Action Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SurveyCardActionChip(
                                    onClick = { onToggleConfirm(item) },
                                    containerColor = if (isConfirmed) surveySelectedFillColor(EmeraldGrade) else MaterialTheme.colorScheme.surface,
                                    borderColor = if (isConfirmed) surveySelectedFillColor(EmeraldGrade) else SlateOutline
                                ) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = if (isConfirmed) Color.White else SlateMuted,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        if (isConfirmed) "নিশ্চিত" else "অনিশ্চিত",
                                        fontSize = 11.sp,
                                        fontWeight = if (isConfirmed) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isConfirmed) Color.White else SlateText,
                                        maxLines = 1
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SurveyCardActionChip(
                                        onClick = { onAddSiblingFromChild(item) },
                                        containerColor = TealSoft,
                                        borderColor = TealPrimary.copy(alpha = 0.3f),
                                        modifier = Modifier.testTag("survey_add_sibling_${item.child.id}")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(12.dp))
                                        Icon(Icons.Rounded.FamilyRestroom, contentDescription = "ভাই বা বোন যোগ", tint = TealPrimary, modifier = Modifier.size(12.dp))
                                        Text("ভাই/বোন", fontSize = 11.sp, color = TealPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    }

                                    SurveyCardActionChip(
                                        onClick = { onEditItem(item) },
                                        containerColor = IndigoSoft,
                                        borderColor = IndigoOffice.copy(alpha = 0.25f),
                                        modifier = Modifier.testTag("survey_edit_child_${item.child.id}")
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(11.5.dp))
                                        Text("সম্পাদনা", fontSize = 11.sp, color = IndigoOffice, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class SurveyHouseholdMemberDisplayModel(
    val item: SurveyResolvedItem,
    val briefInfo: String,
    val incompleteReason: String?,
    val accentColor: Color,
    val ageMissing: Boolean
)

private data class SurveyHouseholdCardDisplayModel(
    val summary: com.kgps.result.SurveyHouseholdSummary,
    val motherName: String,
    val villageLine: String,
    val mobileDisplay: String,
    val members: List<SurveyHouseholdMemberDisplayModel>,
    val incompleteCount: Int,
    val hasWarningBorder: Boolean,
    val searchText: String,
    val searchAscii: String
)

@Composable
private fun SurveyHouseholdsTab(
    summaries: List<com.kgps.result.SurveyHouseholdSummary>,
    listState: LazyListState,
    isHeaderCollapsed: Boolean,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    villageFilter: String,
    onVillageFilterChange: (String) -> Unit,
    onOpenHouseholdPdf: () -> Unit,
    onEditHousehold: (SurveyHousehold) -> Unit,
    onAddChildToHousehold: (SurveyHousehold) -> Unit,
    onEditChild: (SurveyResolvedItem) -> Unit
) {
    val ctx = LocalContext.current
    val villages = remember(summaries) {
        summaries.mapNotNull { it.household.village.trim().takeIf { v -> v.isNotEmpty() } }.distinct().sorted()
    }
    val cardModels = remember(summaries) {
        summaries.map { sum ->
            val hh = sum.household
            val motherName = sum.items.firstOrNull { it.child.motherName.isNotBlank() }?.child?.motherName?.trim().orEmpty()
            val villageLine = hh.village.trim().takeIf { it.isNotEmpty() }?.let { "গ্রাম: $it" }.orEmpty()
            val mobileDisplay = hh.mobile.trim().takeIf { it.isNotEmpty() }?.let(::bn).orEmpty()
            val members = sum.items.map { childItem ->
                val status = childItem.snapshot.educationStatus
                val incReason = surveyIncompleteReason(childItem)
                val accent = surveyStatusAccentColor(status)
                val cls = childItem.snapshot.classLabel.trim()
                val briefInfo = when (status) {
                    SurveyEducationStatus.OWN_SCHOOL -> buildList {
                        if (cls.isNotEmpty()) add("শ্রেণি: $cls")
                        add("নিজ বিদ্যালয়")
                    }.joinToString(" · ")
                    SurveyEducationStatus.OTHER_SCHOOL -> buildList {
                        if (cls.isNotEmpty()) add("শ্রেণি: $cls")
                        add(childItem.snapshot.institutionName.trim().ifBlank { "অন্য বিদ্যালয়" })
                    }.joinToString(" · ")
                    SurveyEducationStatus.NOT_ENROLLED,
                    SurveyEducationStatus.DROPOUT -> {
                        val reason = childItem.snapshot.dropoutReason.trim()
                            .ifBlank { childItem.snapshot.remarks.trim() }
                            .ifBlank { if (status == SurveyEducationStatus.DROPOUT) "পড়াশোনা বন্ধ" else "ভর্তি নয়" }
                        "${status.shortBn} · $reason"
                    }
                    SurveyEducationStatus.HOLD_OR_COMPLETED -> buildList {
                        val isPlaceholderHold = cls.isEmpty() || cls.equals("hold", ignoreCase = true) ||
                            cls.contains("ভাসমান") || cls.contains("হোল্ড")
                        if (!isPlaceholderHold) add("শেষ শ্রেণি: $cls")
                        add(status.shortBn)
                    }.joinToString(" · ")
                }
                SurveyHouseholdMemberDisplayModel(
                    item = childItem,
                    briefInfo = briefInfo,
                    incompleteReason = incReason,
                    accentColor = accent,
                    ageMissing = childItem.resolvedAgeYears == null || childItem.resolvedAgeYears < 0
                )
            }
            val incompleteCount = members.count { it.incompleteReason != null }
            val searchable = buildList {
                add(sum.serialLabel)
                add(hh.headName)
                add(motherName)
                add(hh.houseNo)
                add(hh.village)
                add(hh.mobile)
                sum.items.forEach {
                    add(it.child.name)
                    add(it.child.motherName)
                    add(it.snapshot.classLabel)
                }
            }.joinToString(" ").lowercase()
            SurveyHouseholdCardDisplayModel(
                summary = sum,
                motherName = motherName,
                villageLine = villageLine,
                mobileDisplay = mobileDisplay,
                members = members,
                incompleteCount = incompleteCount,
                hasWarningBorder = members.isEmpty() || incompleteCount > 0,
                searchText = searchable,
                searchAscii = fromBn(searchable)
            )
        }
    }
    val filtered by remember(cardModels, villageFilter, searchQuery) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            val qAscii = fromBn(q)
            cardModels.filter { model ->
                val hh = model.summary.household
                val okVillage = villageFilter.isBlank() || hh.village.equals(villageFilter, ignoreCase = true)
                val okQuery = q.isEmpty() ||
                    model.searchText.contains(q) ||
                    (qAscii.isNotEmpty() && model.searchAscii.contains(qAscii))
                okVillage && okQuery
            }
        }
    }
    val totalMembers by remember(filtered) {
        derivedStateOf { filtered.sumOf { it.summary.household.totalFamilyMembers } }
    }
    val totalChildren by remember(filtered) {
        derivedStateOf { filtered.sumOf { it.members.size } }
    }
    val incompleteBorderColor = if (AppThemeState.isDark) {
        Color(0xFFF59E0B).copy(alpha = 0.6f)
    } else {
        Color(0xFFE5A93B)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            SurveyCompactSearchBar(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = "খানা প্রধান, মাতা, বাড়ি নং, গ্রাম বা শিশুর নাম...",
                modifier = Modifier.fillMaxWidth().testTag("survey_hh_search_input")
            )

            AnimatedVisibility(
                visible = !isHeaderCollapsed,
                enter = expandVertically(tween(180)) + fadeIn(tween(150)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(120))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = IndigoSoft.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.22f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "মোট খানা: ${bn(filtered.size.toString())}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                color = IndigoOffice
                            )
                            Text("•", fontSize = 11.sp, color = SlateMuted)
                            Text(
                                "সদস্য: ${bn(totalMembers.toString())}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                color = TealPrimary
                            )
                            Text("•", fontSize = 11.sp, color = SlateMuted)
                            Text(
                                "জরিপে শিশু: ${bn(totalChildren.toString())}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                color = EmeraldGrade
                            )
                        }
                    }

                    if (summaries.isNotEmpty() || villages.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .blockParentHorizontalPagerSwipe()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SurveyCompactPill(
                                label = "খানা ছক PDF",
                                selected = true,
                                accent = TealPrimary,
                                showCheck = false,
                                icon = Icons.Rounded.PictureAsPdf,
                                modifier = Modifier.testTag("survey_hh_open_pdf_btn"),
                                onClick = onOpenHouseholdPdf
                            )
                            if (villages.isNotEmpty()) {
                                val allSel = villageFilter.isBlank()
                                SurveyCompactPill(
                                    label = "সব গ্রাম",
                                    selected = allSel,
                                    accent = IndigoOffice,
                                    showCheck = allSel,
                                    onClick = { onVillageFilterChange("") }
                                )
                            }
                            villages.forEach { v ->
                                val vSel = villageFilter == v
                                SurveyCompactPill(
                                    label = v,
                                    selected = vSel,
                                    accent = IndigoOffice,
                                    showCheck = vSel,
                                    onClick = { onVillageFilterChange(if (vSel) "" else v) }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                Text(
                    if (summaries.isEmpty()) "কোনো খানার তথ্য নেই। শিশু যোগ করলে খানা যুক্ত হবে।" else "খোঁজার সাথে কোনো খানা মেলেনি",
                    color = SlateMuted
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 1.dp, bottom = 72.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(filtered, key = { it.summary.household.id }) { model ->
                    val sum = model.summary
                    val hh = sum.household
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SurveyThemeTokens.cardSurface()),
                        border = BorderStroke(
                            1.dp,
                            if (model.hasWarningBorder) incompleteBorderColor else SurveyThemeTokens.cardBorder()
                        ),
                        shape = RoundedCornerShape(11.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier.testTag("survey_household_card_${hh.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(onClick = { onEditHousehold(hh) })
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            // Top Row: Serial + Head Name + Optional House No (Left) | Member Count (Right)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).padding(end = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (sum.serialLabel.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(5.dp),
                                            color = IndigoSoft,
                                            border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.3f)),
                                            modifier = Modifier.testTag("survey_hh_serial_${hh.id}")
                                        ) {
                                            Text(
                                                text = sum.serialLabel,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = IndigoOffice,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 0.5.dp)
                                            )
                                        }
                                    } else {
                                        Icon(
                                            Icons.Rounded.Home,
                                            contentDescription = "খানা",
                                            tint = IndigoOffice,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = hh.headName.ifBlank { hh.id },
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp,
                                        color = SlateText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (hh.houseNo.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(5.dp),
                                            color = SlateBg,
                                            border = BorderStroke(1.dp, SlateOutline)
                                        ) {
                                            Text(
                                                text = "বাড়ি ${bn(hh.houseNo)}",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = SlateText,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp)
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = surveySelectedFillColor(IndigoOffice)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.FamilyRestroom,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(11.5.dp)
                                        )
                                        Text(
                                            text = "সদস্য ${bn(hh.totalFamilyMembers.toString())}",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            if (model.motherName.isNotBlank()) {
                                Text(
                                    text = "মাতা: ${model.motherName}",
                                    fontSize = 11.5.sp,
                                    color = SlateMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            // Village, Mobile & Area Tag + Compact Call Chip
                            val villageMobileText = listOfNotNull(
                                model.villageLine.takeIf { it.isNotEmpty() },
                                model.mobileDisplay.takeIf { it.isNotEmpty() }
                            ).joinToString(" • ")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).padding(end = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    if (villageMobileText.isNotEmpty()) {
                                        Text(
                                            text = villageMobileText,
                                            fontSize = 11.5.sp,
                                            color = SlateMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(5.dp),
                                        color = if (hh.isCatchmentArea) TealSoft else IndigoSoft,
                                        border = BorderStroke(
                                            1.dp,
                                            if (hh.isCatchmentArea) TealPrimary.copy(alpha = 0.25f) else IndigoOffice.copy(alpha = 0.25f)
                                        )
                                    ) {
                                        Text(
                                            text = if (hh.isCatchmentArea) "জরিপ এলাকা" else "বাহিরের এলাকা",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (hh.isCatchmentArea) TealPrimary else IndigoOffice,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 0.5.dp)
                                        )
                                    }
                                }

                                if (hh.mobile.isNotBlank()) {
                                    SurveyCardActionChip(
                                        onClick = {
                                            launchStudentDial(ctx, fromBn(hh.mobile)) { msg ->
                                                Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        containerColor = EmeraldSoft,
                                        borderColor = EmeraldGrade.copy(alpha = 0.4f),
                                        modifier = Modifier.testTag("survey_call_hh_${hh.id}")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Call,
                                            contentDescription = "কল করুন",
                                            tint = EmeraldGrade,
                                            modifier = Modifier.size(11.5.dp)
                                        )
                                        Text(
                                            text = "কল",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = EmeraldGrade,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            // Vertical Member List with Brief Info
                            if (model.members.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = AmberBg,
                                    border = BorderStroke(1.dp, AmberBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(7.dp))
                                        .clickable { onAddChildToHousehold(hh) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 7.dp, vertical = 3.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                Icons.Rounded.WarningAmber,
                                                contentDescription = null,
                                                tint = AmberNotice,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "এই খানায় কোনো জরিপের শিশু যুক্ত নেই",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = AmberNotice,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = "যোগ করুন",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AmberNotice
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = SurveyThemeTokens.cardTonalSurface(),
                                    border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder().copy(alpha = 0.7f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        model.members.forEachIndexed { idx, member ->
                                            val childItem = member.item
                                            val genderBadge = surveyGenderBadgeSpec(childItem.child.gender)
                                            val religionBadge = surveyReligionBadgeSpec(childItem.child.religion)
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .combinedClickable(
                                                        onClick = { onEditChild(childItem) }
                                                    )
                                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                                                    .testTag("survey_hh_member_${childItem.child.id}"),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(
                                                    modifier = Modifier.weight(1f).padding(end = 6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(0.5.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        if (genderBadge != null) {
                                                            Icon(
                                                                imageVector = genderBadge.first,
                                                                contentDescription = childItem.child.gender.labelBn,
                                                                tint = genderBadge.second,
                                                                modifier = Modifier.size(13.dp)
                                                            )
                                                        }
                                                        Text(
                                                            text = childItem.child.name,
                                                            fontSize = 12.5.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            color = SlateText,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f, fill = false)
                                                        )
                                                        if (religionBadge != null) {
                                                            Icon(
                                                                imageVector = religionBadge.first,
                                                                contentDescription = childItem.child.religion,
                                                                tint = religionBadge.second,
                                                                modifier = Modifier.size(11.dp)
                                                            )
                                                        }
                                                    }
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Text(
                                                            text = member.briefInfo,
                                                            fontSize = 11.sp,
                                                            color = if (childItem.snapshot.educationStatus == SurveyEducationStatus.OTHER_SCHOOL) {
                                                                IndigoOffice
                                                            } else if (childItem.snapshot.educationStatus == SurveyEducationStatus.DROPOUT || childItem.snapshot.educationStatus == SurveyEducationStatus.NOT_ENROLLED) {
                                                                member.accentColor
                                                            } else {
                                                                SlateMuted
                                                            },
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f, fill = false)
                                                        )
                                                        if (member.incompleteReason != null) {
                                                            Text(
                                                                text = "• ${member.incompleteReason}",
                                                                fontSize = 10.5.sp,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = AmberNotice,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }

                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(5.dp),
                                                        color = if (member.ageMissing) AmberBg else TealSoft,
                                                        border = BorderStroke(
                                                            1.dp,
                                                            if (member.ageMissing) AmberNotice.copy(alpha = 0.4f) else TealPrimary.copy(alpha = 0.25f)
                                                        )
                                                    ) {
                                                        Text(
                                                            text = childItem.ageBucketLabel,
                                                            fontSize = 10.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (member.ageMissing) AmberNotice else TealPrimary,
                                                            maxLines = 1,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 0.5.dp)
                                                        )
                                                    }
                                                    Surface(
                                                        shape = RoundedCornerShape(5.dp),
                                                        color = member.accentColor.copy(alpha = 0.14f),
                                                        border = BorderStroke(1.dp, member.accentColor.copy(alpha = 0.3f))
                                                    ) {
                                                        Text(
                                                            text = childItem.snapshot.educationStatus.shortBn,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = member.accentColor,
                                                            maxLines = 1,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 0.5.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            if (idx < model.members.lastIndex) {
                                                HorizontalDivider(
                                                    thickness = 0.5.dp,
                                                    color = SurveyThemeTokens.cardBorder().copy(alpha = 0.6f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Merged Bottom Row: Brief Count Summary + Compact Action Pills
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "শিশু ${bn(model.members.size.toString())} · নিজ ${bn(sum.ownSchoolCount.toString())} · অন্য ${bn(sum.otherSchoolCount.toString())} · অভর্তি ${bn(sum.notEnrolledCount.toString())}",
                                    fontSize = 11.sp,
                                    color = SlateMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SurveyCardActionChip(
                                        onClick = { onAddChildToHousehold(hh) },
                                        containerColor = TealSoft,
                                        borderColor = TealPrimary.copy(alpha = 0.3f),
                                        modifier = Modifier.testTag("survey_hh_add_child_${hh.id}")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(12.dp))
                                        Text("শিশু যোগ", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TealPrimary, maxLines = 1)
                                    }
                                    SurveyCardActionChip(
                                        onClick = { onEditHousehold(hh) },
                                        containerColor = IndigoSoft,
                                        borderColor = IndigoOffice.copy(alpha = 0.25f),
                                        modifier = Modifier.testTag("survey_hh_edit_${hh.id}")
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(11.5.dp))
                                        Text("সম্পাদনা", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = IndigoOffice, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SurveyBreakdownTab(
    items: List<SurveyResolvedItem>,
    institutions: List<com.kgps.result.SurveyInstitutionGroup>,
    auditReport: com.kgps.result.SurveyAuditReport,
    config: com.kgps.result.SurveyYearConfig,
    formerStudentsCount: Int = 0,
    holdCount: Int = 0,
    onOpenFormerStudents: () -> Unit = {},
    onOpenFormerImport: () -> Unit = {},
    onOpenHoldChildren: () -> Unit = {}
) {
    var expandedInst by remember { mutableStateOf<String?>(null) }
    val villageGroups = remember(items) {
        items.groupBy { it.child.village.trim().ifBlank { "অন্যান্য / অনির্ধারিত গ্রাম" } }
            .entries
            .sortedByDescending { it.value.size }
    }
    val upcomingIntake = remember(items) {
        items.filter { (it.resolvedAgeYears ?: -1) in 0..4 }
            .sortedByDescending { it.resolvedAgeYears ?: 0 }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 0. Former Students Reference Card (জরিপ নয়)
        item {
            Card(
                onClick = onOpenFormerStudents,
                colors = CardDefaults.cardColors(containerColor = IndigoSoft.copy(alpha = 0.7f)),
                border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.3f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("survey_breakdown_former_card")
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.HistoryEdu, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(24.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "প্রাক্তন শিক্ষার্থী — সার্চ ও প্রি-ফিল (${bn(formerStudentsCount.toString())} জন)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = SlateText
                                )
                                Text(
                                    "জরিপ বা কোনো ছকে যুক্ত হয় না — শুধু সার্চ, ইমপোর্ট ও ফর্ম প্রি-ফিলের কাজে ব্যবহৃত হয়",
                                    fontSize = 11.5.sp,
                                    color = SlateMuted
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onOpenFormerImport,
                            border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.45f)),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("survey_breakdown_former_import_btn")
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("ইমপোর্ট", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = IndigoOffice)
                        }
                        Button(
                            onClick = onOpenFormerStudents,
                            colors = ButtonDefaults.buttonColors(containerColor = IndigoOffice, contentColor = Color.White),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("survey_breakdown_former_open_btn")
                        ) {
                            Text(
                                if (formerStudentsCount > 0) "দেখুন / যোগ" else "+ যোগ করুন",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 0b. Hold / Floating Students Card (হদিস না পাওয়া / শ্রেণি থেকে সরিয়ে সংরক্ষিত)
        item {
            Card(
                onClick = onOpenHoldChildren,
                colors = CardDefaults.cardColors(containerColor = AmberBg.copy(alpha = 0.72f)),
                border = BorderStroke(1.dp, AmberBorder),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("survey_breakdown_hold_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Archive, contentDescription = null, tint = AmberNotice, modifier = Modifier.size(24.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "ভাসমান / হোল্ড (সংরক্ষিত — ${bn(holdCount.toString())} জন)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = SlateText
                            )
                            Text(
                                "হদিস না পাওয়া বা যোগাযোগ বিচ্ছিন্ন শিক্ষার্থীদের শ্রেণি থেকে সরিয়ে ডেটা এখানে সংরক্ষিত থাকে",
                                fontSize = 11.5.sp,
                                color = SlateMuted
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = AmberNotice,
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Text(
                            if (holdCount > 0) "তালিকা দেখুন" else "খালি",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // 1. Audit Summary
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = AmberBg),
                border = BorderStroke(1.dp, AmberBorder),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberNotice)
                        Text("তথ্য যাচাই অডিট (${bn(config.surveyYear.toString())})", fontWeight = FontWeight.Bold, color = AmberNotice)
                    }
                    Text(
                        "• জন্মতারিখ/বয়স নেই: ${bn(auditReport.missingDobCount.toString())} জন   • লিঙ্গ অজানা: ${bn(auditReport.unknownGenderCount.toString())} জন",
                        fontSize = 12.sp,
                        color = SlateText
                    )
                    Text(
                        "• ৬+ বছর অভর্তি শিশু: ${bn(auditReport.age6PlusNotEnrolledCount.toString())} জন   • নিজ বিদ্যালয়ে শ্রেণি ফাঁকা: ${bn(auditReport.ownSchoolMissingClassCount.toString())} জন",
                        fontSize = 12.sp,
                        color = SlateText
                    )
                }
            }
        }

        // 2. Institution Breakdown
        item {
            Text(
                "প্রতিষ্ঠান / বিদ্যালয় ভেদে বিশ্লেষণ (${bn(institutions.size.toString())}টি বিভাগ)",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = SlateText
            )
        }
        items(institutions, key = { "${it.status.id}_${it.institutionName}" }) { grp ->
            val key = "${grp.status.id}_${grp.institutionName}"
            val expanded = expandedInst == key
            Card(
                onClick = { expandedInst = if (expanded) null else key },
                colors = CardDefaults.cardColors(containerColor = SurveyThemeTokens.cardSurface()),
                border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder()),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.School,
                                contentDescription = null,
                                tint = if (grp.isOwnSchool) TealPrimary else IndigoOffice
                            )
                            Column {
                                Text(grp.institutionName, fontWeight = FontWeight.Bold, color = SlateText)
                                Text(
                                    "${grp.status.shortBn} • বালক ${bn(grp.boys.toString())} | বালিকা ${bn(grp.girls.toString())} | মোট ${bn(grp.items.size.toString())}",
                                    fontSize = 12.sp,
                                    color = SlateMuted
                                )
                            }
                        }
                        Icon(
                            if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null
                        )
                    }
                    AnimatedVisibility(visible = expanded) {
                        Column(
                            modifier = Modifier.padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            HorizontalDivider()
                            grp.items.forEach { it ->
                                Text(
                                    "• ${it.child.name} (${it.ageBucketLabel}, ${it.snapshot.classLabel.ifBlank { "-" }}, ${it.child.village.ifBlank { "-" }})",
                                    fontSize = 12.sp,
                                    color = SlateText
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Village Breakdown
        item {
            Spacer(Modifier.height(4.dp))
            Text(
                "গ্রাম ভেদে শিশু সংখ্যা",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = SlateText
            )
        }
        items(villageGroups, key = { it.key }) { (village, list) ->
            val own = list.count { it.snapshot.educationStatus == SurveyEducationStatus.OWN_SCHOOL }
            val other = list.count { it.snapshot.educationStatus == SurveyEducationStatus.OTHER_SCHOOL }
            val out = list.count {
                it.snapshot.educationStatus == SurveyEducationStatus.NOT_ENROLLED ||
                    it.snapshot.educationStatus == SurveyEducationStatus.DROPOUT
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SurveyThemeTokens.cardSurface(),
                border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(village, fontWeight = FontWeight.SemiBold, color = SlateText)
                    Text(
                        "মোট ${bn(list.size.toString())} (নিজ ${bn(own.toString())}, অন্য ${bn(other.toString())}, অভর্তি ${bn(out.toString())})",
                        fontSize = 12.sp,
                        color = SlateMuted
                    )
                }
            }
        }

        // 4. Upcoming intake
        item {
            Spacer(Modifier.height(4.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = SkySoft),
                border = BorderStroke(1.dp, SkyInfo.copy(alpha = 0.25f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "আগামী প্রাক-প্রাথমিক / ১ম শ্রেণি ভর্তি-সম্ভাব্য (০–৪+): ${bn(upcomingIntake.size.toString())} জন",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = SkyInfo
                    )
                    upcomingIntake.take(8).forEach { it ->
                        Text(
                            "• ${it.child.name} (${it.ageBucketLabel}) — ${it.child.village.ifBlank { "-" }}",
                            fontSize = 12.sp,
                            color = SlateText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SurveyTablesTab(
    tables: com.kgps.result.SurveyResolvedTables,
    config: com.kgps.result.SurveyYearConfig,
    onOpenAgeReportPdf: () -> Unit = {},
    onUpdateCohortOverride: (SurveyDropoutCohortOverride) -> Unit
) {
    var selectedSheet by remember { mutableStateOf(SurveyTableSheetKind.TABLE_1) }
    var genderMode by remember { mutableStateOf(SurveyTableGenderColumnMode.BOYS_GIRLS_TOTAL) }

    var enrolledB by remember(config) { mutableStateOf(config.dropoutCohort.enrolled5YearsAgoBoys?.let { bn(it.toString()) }.orEmpty()) }
    var enrolledG by remember(config) { mutableStateOf(config.dropoutCohort.enrolled5YearsAgoGirls?.let { bn(it.toString()) }.orEmpty()) }
    var appearedB by remember(config) { mutableStateOf(config.dropoutCohort.appearedLastYearFinalBoys?.let { bn(it.toString()) }.orEmpty()) }
    var appearedG by remember(config) { mutableStateOf(config.dropoutCohort.appearedLastYearFinalGirls?.let { bn(it.toString()) }.orEmpty()) }
    var repB by remember(config) { mutableStateOf(config.dropoutCohort.repeaterBoys?.let { bn(it.toString()) }.orEmpty()) }
    var repG by remember(config) { mutableStateOf(config.dropoutCohort.repeaterGirls?.let { bn(it.toString()) }.orEmpty()) }
    var transB by remember(config) { mutableStateOf(config.dropoutCohort.transferred5YearsBoys?.let { bn(it.toString()) }.orEmpty()) }
    var transG by remember(config) { mutableStateOf(config.dropoutCohort.transferred5YearsGirls?.let { bn(it.toString()) }.orEmpty()) }
    var dropB by remember(config) { mutableStateOf(config.dropoutCohort.droppedOutBoys?.let { bn(it.toString()) }.orEmpty()) }
    var dropG by remember(config) { mutableStateOf(config.dropoutCohort.droppedOutGirls?.let { bn(it.toString()) }.orEmpty()) }

    val table1Cols = remember { buildTable1GridColumns() }
    val table1Rows = remember(tables) { buildTable1GridRows(tables) }
    val table2Cols = remember { buildTable2GridColumns() }
    val table2Rows = remember(tables) { buildTable2GridRows(tables) }
    val movementCols = remember { buildMovementGridColumns() }
    val movementRows = remember(tables) { buildMovementGridRows(tables) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Sheet selector + Age Report PDF button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SurveyTableSheetKind.entries.forEach { sheet ->
                    val isSelected = selectedSheet == sheet
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedSheet = sheet },
                        label = {
                            Text(
                                sheet.labelBn,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        },
                        colors = surveyFilterChipColors(accent = TealPrimary),
                        border = surveyFilterChipBorder(isSelected, accent = TealPrimary),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("survey_tables_subtab_${sheet.id}")
                    )
                }
            }
            FilledTonalButton(
                onClick = onOpenAgeReportPdf,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("survey_tables_open_age_report_btn")
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = "বয়সভিত্তিক রিপোর্ট PDF", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("রিপোর্ট", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (selectedSheet != SurveyTableSheetKind.COHORT) {
            // Boys / Girls column display mode switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SurveyTableGenderColumnMode.entries.forEach { mode ->
                    val isSelected = genderMode == mode
                    FilterChip(
                        selected = isSelected,
                        onClick = { genderMode = mode },
                        leadingIcon = if (isSelected) {
                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        } else null,
                        label = {
                            Text(
                                mode.labelBn,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        },
                        colors = surveyFilterChipColors(accent = IndigoOffice),
                        border = surveyFilterChipBorder(isSelected, accent = IndigoOffice),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("survey_tables_gender_mode_${mode.id}")
                    )
                }
            }

            val yrBn = bn(tables.surveyYear.toString())
            val cutoffBn = bn(config.ageCutoffDate)
            val (sheetTitle, sheetSubtitle, sheetCols, sheetRows) = when (selectedSheet) {
                SurveyTableSheetKind.TABLE_1 -> listOf(
                    "ছক-১: সাধারণ শিশুর জরিপ ও ভর্তি ($yrBn)",
                    "কাটঅফ: $cutoffBn • বয়স ৪+ থেকে ১৫+ • বালক ও বালিকা বিভাজন",
                    table1Cols,
                    table1Rows
                )
                SurveyTableSheetKind.TABLE_2 -> listOf(
                    "ছক-২: বিশেষ চাহিদাসম্পন্ন শিশু ($yrBn)",
                    "কাটঅফ: $cutoffBn • সহনশীল/তীব্র ও শ্রেণি • বালক ও বালিকা বিভাজন",
                    table2Cols,
                    table2Rows
                )
                SurveyTableSheetKind.MOVEMENT -> listOf(
                    "গতিবিধি ছক (৪+ থেকে ১০+ • $yrBn)",
                    "জরিপ, নিজ/অন্য বিদ্যালয়, অভর্তি, ঝরে পড়া ও বাহির থেকে আগত",
                    movementCols,
                    movementRows
                )
                SurveyTableSheetKind.COHORT -> error("Handled below")
            }

            @Suppress("UNCHECKED_CAST")
            key(selectedSheet) {
                SurveyFrozenBgSpreadsheetCard(
                    title = sheetTitle as String,
                    subtitle = sheetSubtitle as String,
                    columns = sheetCols as List<SurveyBgGridColumnSpec>,
                    rows = sheetRows as List<SurveyBgGridRowSpec>,
                    genderMode = genderMode,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            }
        } else {
            // ঝরে পড়ার তথ্য (৫ বছর কোহর্ট ও ম্যানুয়াল ইনপুট)
            val ds = tables.dropoutSummary
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurveyThemeTokens.cardSurface()),
                    border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder()),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("ঝরে পড়ার তথ্য (৫ বছর কোহর্ট ও হার %)", fontWeight = FontWeight.Bold, color = SlateText)
                        Text(
                            "বর্তমান হার — ছাত্র: ${ChildSurveyEngine.formatPctBn(ds.dropoutRateBoysPct)} | ছাত্রী: ${ChildSurveyEngine.formatPctBn(ds.dropoutRateGirlsPct)} | মোট: ${ChildSurveyEngine.formatPctBn(ds.dropoutRateTotalPct)}",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = TealPrimary
                        )
                        CohortBgInputRow("৫ বছর আগে ১ম শ্রেণিতে ভর্তি", enrolledB, enrolledG, { enrolledB = it }, { enrolledG = it })
                        CohortBgInputRow("গত বছর চূড়ান্ত মূল্যায়নে অংশ", appearedB, appearedG, { appearedB = it }, { appearedG = it })
                        CohortBgInputRow("পুনরাবৃত্তি শিশুর সংখ্যা", repB, repG, { repB = it }, { repG = it })
                        CohortBgInputRow("গত ৫ বছরে অন্য বিদ্যালয়ে গমন", transB, transG, { transB = it }, { transG = it })
                        CohortBgInputRow("ঝরে পড়া শিশুর সংখ্যা", dropB, dropG, { dropB = it }, { dropG = it })
                        Button(
                            onClick = {
                                fun toIntOrNull(s: String) = fromBn(s).filter { it.isDigit() }.toIntOrNull()
                                onUpdateCohortOverride(
                                    SurveyDropoutCohortOverride(
                                        enrolled5YearsAgoBoys = toIntOrNull(enrolledB),
                                        enrolled5YearsAgoGirls = toIntOrNull(enrolledG),
                                        appearedLastYearFinalBoys = toIntOrNull(appearedB),
                                        appearedLastYearFinalGirls = toIntOrNull(appearedG),
                                        repeaterBoys = toIntOrNull(repB),
                                        repeaterGirls = toIntOrNull(repG),
                                        transferred5YearsBoys = toIntOrNull(transB),
                                        transferred5YearsGirls = toIntOrNull(transG),
                                        droppedOutBoys = toIntOrNull(dropB),
                                        droppedOutGirls = toIntOrNull(dropG)
                                    )
                                )
                            },
                            modifier = Modifier
                                .align(Alignment.End)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("survey_tables_save_cohort_btn")
                        ) {
                            Text("কোহর্ট তথ্য সংরক্ষণ")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SurveyPdfTab(
    tables: com.kgps.result.SurveyResolvedTables,
    itemCount: Int,
    householdCount: Int,
    includeBreakdownPage: Boolean,
    onIncludeBreakdownPageChange: (Boolean) -> Unit,
    canExportPdf: Boolean,
    onPreviewPdf: () -> Unit,
    onExportPdf: () -> Unit,
    onEmailPdf: () -> Unit = {},
    onPrintPdf: () -> Unit,
    onOpenRegisterPdf: () -> Unit,
    onOpenHouseholdPdf: () -> Unit,
    onOpenAgeReportPdf: () -> Unit = {},
    onExportCsv: () -> Unit,
    onOpenGuide: () -> Unit = {},
    onDownloadGuidePdf: () -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SurveyThemeTokens.headerSubSurface(),
                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "জরিপ বছর ${bn(tables.surveyYear.toString())} • শিশু ${bn(itemCount.toString())} • খানা ${bn(householdCount.toString())}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TealPrimary
                    )
                    Text(
                        "গ্রুপ মেনু",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateMuted
                    )
                }
            }
        }

        // গ্রুপ ১: দাপ্তরিক প্রতিবেদন ও ছক (PDF)
        item {
            SurveyPdfGroupSection(title = "দাপ্তরিক প্রতিবেদন ও ছক (PDF)") {
                SurveyPdfGroupRow(
                    title = "বয়সভিত্তিক জরিপ রিপোর্ট",
                    subtitle = "০+ থেকে ১৪+ বছর · প্রতিষ্ঠান ও বহির্ভূত ছক",
                    icon = Icons.Rounded.School,
                    iconTint = TealPrimary,
                    badgeText = "PDF",
                    testTag = "survey_tab_age_report_btn",
                    onClick = onOpenAgeReportPdf
                )
                HorizontalDivider(modifier = Modifier.padding(start = 54.dp, end = 12.dp), thickness = 0.5.dp, color = SlateOutline.copy(alpha = 0.45f))
                SurveyPdfGroupRow(
                    title = "খানা-ভিত্তিক শিশু জরিপ ছক",
                    subtitle = "নমুনা ২, ৩, ৪ · গ্রাম/ব্লকসহ প্রিন্ট ও প্রিভিউ",
                    icon = Icons.Rounded.Home,
                    iconTint = IndigoOffice,
                    badgeText = "PDF",
                    testTag = "survey_tab_household_form_btn",
                    onClick = onOpenHouseholdPdf
                )
                HorizontalDivider(modifier = Modifier.padding(start = 54.dp, end = 12.dp), thickness = 0.5.dp, color = SlateOutline.copy(alpha = 0.45f))
                SurveyPdfGroupRow(
                    title = "দৈনিক ও পূর্ণ শিশু জরিপ ফর্ম",
                    subtitle = "১৩ কলাম অফিসিয়াল তালিকা (তারিখ/পূর্ণ)",
                    icon = Icons.Rounded.Description,
                    iconTint = TealDark,
                    badgeText = "PDF",
                    testTag = "survey_tab_register_form_btn",
                    onClick = onOpenRegisterPdf
                )
            }
        }

        // গ্রুপ ২: সরকারি ছক ও স্প্রেডশিট
        item {
            SurveyPdfGroupSection(title = "সরকারি ছক ও ডাটা এক্সপোর্ট") {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                "সরকারি ছক-১, ছক-২, গতিবিধি ও ঝরে পড়া",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                                color = SlateText
                            )
                            Text(
                                "পৃষ্ঠা ৩: প্রতিষ্ঠান ও খানা সারসংক্ষেপ যুক্ত করুন",
                                fontSize = 11.5.sp,
                                color = SlateMuted
                            )
                        }
                        Switch(checked = includeBreakdownPage, onCheckedChange = onIncludeBreakdownPageChange)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPreviewPdf,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("survey_preview_pdf_btn")
                        ) {
                            Icon(Icons.Rounded.Visibility, contentDescription = "প্রিভিউ", modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(2.dp))
                            Text("প্রিভিউ", fontSize = 10.5.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onPrintPdf,
                            enabled = canExportPdf,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("survey_print_pdf_btn")
                        ) {
                            Icon(Icons.Rounded.Print, contentDescription = "প্রিন্ট", modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(2.dp))
                            Text("প্রিন্ট", fontSize = 10.5.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onEmailPdf,
                            enabled = canExportPdf,
                            border = BorderStroke(1.dp, if (canExportPdf) TealPrimary else SlateOutline),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("survey_email_pdf_btn")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "ইমেইল", modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(2.dp))
                            Text("ইমেইল", fontSize = 10.5.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = onExportPdf,
                            enabled = canExportPdf,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("survey_export_pdf_btn")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = "সেভ", modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(2.dp))
                            Text("সেভ", fontSize = 10.5.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(start = 54.dp, end = 12.dp), thickness = 0.5.dp, color = SlateOutline.copy(alpha = 0.45f))
                SurveyPdfGroupRow(
                    title = "CSV স্প্রেডশিট এক্সপোর্ট",
                    subtitle = "সম্পূর্ণ জরিপের তথ্য Excel/CSV ফাইলে সংরক্ষণ",
                    icon = Icons.Rounded.Download,
                    iconTint = EmeraldGrade,
                    badgeText = "CSV",
                    testTag = "survey_export_csv_btn",
                    onClick = onExportCsv
                )
            }
        }

        // গ্রুপ ৩: সহায়িকা ও ব্যবহার নির্দেশিকা
        item {
            SurveyPdfGroupSection(
                title = "সহায়িকা ও ব্যবহার নির্দেশিকা",
                containerModifier = Modifier.testTag("survey_tab_guide_card")
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = IndigoOffice.copy(alpha = 0.12f),
                            shape = CircleShape,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = IndigoOffice,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "মাঠ জরিপ পরবর্তী ধাপ ও 'স্কুল মিল' নির্দেশিকা",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                                color = SlateText
                            )
                            Text(
                                "চিত্রসহ ৪ ধাপের ফ্লোচার্ট, উদাহরণ ও ২ পৃষ্ঠার A4 PDF গাইড",
                                fontSize = 11.5.sp,
                                color = SlateMuted
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenGuide,
                            border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.55f)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("survey_tab_guide_open_btn")
                        ) {
                            Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("দেখুন ও উদাহরণ", fontSize = 11.5.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = onDownloadGuidePdf,
                            enabled = canExportPdf,
                            colors = ButtonDefaults.buttonColors(containerColor = IndigoOffice),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("survey_tab_guide_download_btn")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("PDF ডাউনলোড", fontSize = 11.5.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SurveyPdfGroupSection(
    title: String,
    containerModifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = TealDark,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
        Surface(
            color = SurveyThemeTokens.cardSurface(),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder()),
            modifier = containerModifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)),
                content = content
            )
        }
    }
}

@Composable
private fun SurveyPdfGroupRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    badgeText: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = iconTint.copy(alpha = 0.12f),
            shape = CircleShape,
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = SlateText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 11.5.sp,
                color = SlateMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Surface(
            color = iconTint.copy(alpha = 0.12f),
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(0.5.dp, iconTint.copy(alpha = 0.35f))
        ) {
            Text(
                text = badgeText,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = iconTint,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun CohortBgInputRow(
    label: String,
    boysText: String,
    girlsText: String,
    onBoysChange: (String) -> Unit,
    onGirlsChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontSize = 12.sp, color = SlateMuted)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = boysText,
                onValueChange = { onBoysChange(bn(fromBn(it).filter { ch -> ch.isDigit() })) },
                label = { Text("ছাত্র") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = girlsText,
                onValueChange = { onGirlsChange(bn(fromBn(it).filter { ch -> ch.isDigit() })) },
                label = { Text("ছাত্রী") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

