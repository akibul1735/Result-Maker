package com.kgps.result.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kgps.result.AcademicYearEngine
import com.kgps.result.AcademicYearSession
import com.kgps.result.AttendanceEngine
import com.kgps.result.AttendanceLocalStore
import com.kgps.result.BENGALI_PDF_FONT_LIST
import com.kgps.result.ChildSurveyLocalStore
import com.kgps.result.ENGLISH_PDF_FONT_LIST
import com.kgps.result.MonthlyAttendanceFile
import com.kgps.result.ResultSummaryPlanner
import com.kgps.result.SavedTemplate
import com.kgps.result.Settings
import com.kgps.result.SignatureHubStore
import com.kgps.result.Student
import com.kgps.result.TemplateDataSource
import com.kgps.result.TemplateDocumentSpec
import com.kgps.result.TemplateMakerLocalStore
import com.kgps.result.TemplateMakerPdfGen
import com.kgps.result.TemplateMakerPlanner
import com.kgps.result.TemplateRuntimeContext
import com.kgps.result.TemplateStarterCatalog
import com.kgps.result.activeClassIds
import com.kgps.result.ai.DirectGeminiAiRepository
import com.kgps.result.ai.GeminiApiConfig
import com.kgps.result.ai.TemplateMakerAiAnalyzer
import com.kgps.result.bn
import com.kgps.result.cloud.TeacherPermissions
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

private enum class TemplateMakerPanelTab(val labelBn: String, val icon: ImageVector) {
    TEMPLATES("টেমপ্লেট", Icons.Rounded.AutoAwesome),
    DATA("ডেটা", Icons.Rounded.TableChart),
    DESIGN("ডিজাইন", Icons.Rounded.Tune),
    TEXT_SIG("লেখা ও স্বাক্ষর", Icons.Rounded.Draw)
}

@Composable
fun TemplateMakerScreen(
    students: List<Student>,
    settings: Settings,
    academicSessions: List<AcademicYearSession>,
    selectedAcademicYear: String,
    permissions: TeacherPermissions,
    signatureVersion: Int,
    onExportPdf: (doc: TemplateDocumentSpec, fileName: String) -> Unit,
    onPrint: (doc: TemplateDocumentSpec, jobName: String) -> Unit,
    onEmailPdf: (doc: TemplateDocumentSpec, fileName: String) -> Unit,
    onOpenSignatureHub: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val defaultBnFont = settings.pdfFont.ifBlank { "noto_serif" }
    val defaultEnFont = settings.pdfEnglishFont.ifBlank { "times_new_roman" }

    var templates by remember {
        mutableStateOf(TemplateMakerLocalStore.loadTemplates(ctx, defaultBnFont, defaultEnFont))
    }
    var activeTemplateId by remember {
        mutableStateOf(TemplateMakerLocalStore.loadActiveTemplateId(ctx) ?: templates.first().id)
    }
    val activeTemplate = remember(templates, activeTemplateId) {
        templates.firstOrNull { it.id == activeTemplateId } ?: templates.first()
    }

    fun updateActiveTemplate(next: SavedTemplate) {
        val updated = TemplateMakerLocalStore.upsertTemplate(ctx, next, templates)
        templates = updated
        activeTemplateId = next.id
    }

    val directAiRepository = remember(ctx) { DirectGeminiAiRepository(ctx.applicationContext) }
    var isApiKeyConfigured by remember { mutableStateOf(GeminiApiConfig.isConfigured(ctx)) }
    DisposableEffect(lifecycleOwner, ctx) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isApiKeyConfigured = GeminiApiConfig.isConfigured(ctx)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var isAnalyzing by remember { mutableStateOf(false) }
    var aiError by remember { mutableStateOf<String?>(null) }
    var dismissedAiBannerForId by remember { mutableStateOf<String?>(null) }
    var extraNote by rememberSaveable { mutableStateOf("") }
    var documentEnhance by rememberSaveable { mutableStateOf(true) }
    var pendingDeleteTemplate by remember { mutableStateOf<SavedTemplate?>(null) }

    var panelExpanded by rememberSaveable { mutableStateOf(false) }
    var activeTab by rememberSaveable { mutableStateOf(TemplateMakerPanelTab.TEMPLATES) }
    var currentPageIndex by rememberSaveable { mutableIntStateOf(0) }
    var showFullscreen by remember { mutableStateOf(false) }
    var panelHeightFraction by remember { mutableFloatStateOf(0.60f) }
    var isCustomPanelHeight by remember { mutableStateOf(false) }
    var previewViewportHeightPx by remember { mutableIntStateOf(0) }
    var previewZoomScale by remember { mutableFloatStateOf(1f) }
    var previewPanOffset by remember { mutableStateOf(Offset.Zero) }
    var previewBoxSize by remember { mutableStateOf(IntSize.Zero) }

    fun resetPreviewZoom() {
        previewZoomScale = 1f
        previewPanOffset = Offset.Zero
    }

    fun selectTemplate(target: SavedTemplate) {
        activeTemplateId = target.id
        TemplateMakerLocalStore.saveActiveTemplateId(ctx, target.id)
        currentPageIndex = 0
        resetPreviewZoom()
    }

    fun analyzeUri(uri: Uri) {
        if (isAnalyzing) return
        if (!GeminiApiConfig.isConfigured(ctx)) {
            isApiKeyConfigured = false
            onShowMessage("আগে সেটিংস থেকে আপনার Gemini API Key সেট করুন")
            return
        }
        isAnalyzing = true
        aiError = null
        scope.launch {
            var decoded: android.graphics.Bitmap? = null
            try {
                decoded = withContext(Dispatchers.IO) {
                    TemplateMakerAiAnalyzer.decodeUriToBitmap(ctx, uri)
                }
                val bmp = decoded
                    ?: throw IllegalStateException("নির্বাচিত ছবি বা PDF পড়া যায়নি। পরিষ্কার একটি ছবি বা PDF দিন।")
                val analyzed = TemplateMakerAiAnalyzer.analyzeBitmap(
                    repository = directAiRepository,
                    bitmap = bmp,
                    settings = settings,
                    defaultBnFont = defaultBnFont,
                    defaultEnFont = defaultEnFont,
                    extraNote = extraNote,
                    documentEnhance = documentEnhance
                )
                templates = TemplateMakerLocalStore.upsertTemplate(ctx, analyzed.template, templates)
                activeTemplateId = analyzed.template.id
                currentPageIndex = 0
                resetPreviewZoom()
                dismissedAiBannerForId = null
                panelExpanded = false
                onShowMessage("নতুন টেমপ্লেট তৈরি হয়েছে (${analyzed.usedModel})")
            } catch (t: Throwable) {
                val msg = t.message?.takeIf { it.isNotBlank() }
                    ?: "ফরমেট বিশ্লেষণ করা যায়নি। আবার চেষ্টা করুন।"
                aiError = msg
                onShowMessage(msg)
            } finally {
                if (decoded != null && !decoded.isRecycled) decoded.recycle()
                isAnalyzing = false
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) analyzeUri(uri) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) analyzeUri(uri) }

    val liveYearKey = remember(selectedAcademicYear, settings.year) {
        AcademicYearEngine.canonicalYearKey(selectedAcademicYear.ifBlank { settings.year })
            .ifBlank { "2026" }
    }
    val yearOptions = remember(students, settings, academicSessions, selectedAcademicYear) {
        ResultSummaryPlanner.resolveYearOptions(
            liveStudents = students,
            liveSettings = settings,
            sessions = academicSessions,
            liveSelectedYear = selectedAcademicYear
        )
    }
    val resolvedSession = remember(
        activeTemplate.selectedYearKey,
        liveYearKey,
        students,
        settings,
        academicSessions,
        selectedAcademicYear
    ) {
        ResultSummaryPlanner.resolveSessionForYear(
            selectedYearKey = activeTemplate.selectedYearKey.ifBlank { liveYearKey },
            liveStudents = students,
            liveSettings = settings,
            sessions = academicSessions,
            liveSelectedYear = selectedAcademicYear
        )
    }
    val allowedClassIds = remember(resolvedSession.settings.customClasses, permissions) {
        val active = activeClassIds(resolvedSession.settings)
        ResultSummaryPlanner.orderedClassIds(resolvedSession.settings, permissions.effectiveClasses(active))
    }
    val attendanceMonths = remember(ctx) {
        AttendanceLocalStore.loadAllSavedMonths(ctx)
            .sortedWith(compareByDescending<MonthlyAttendanceFile> { it.year }.thenByDescending { it.month })
    }
    val selectedAttendanceFile = remember(attendanceMonths, activeTemplate.attendanceYear, activeTemplate.attendanceMonth) {
        if (activeTemplate.attendanceYear > 0 && activeTemplate.attendanceMonth in 1..12) {
            attendanceMonths.firstOrNull {
                it.year == activeTemplate.attendanceYear && it.month == activeTemplate.attendanceMonth
            } ?: attendanceMonths.firstOrNull()
        } else {
            attendanceMonths.firstOrNull()
        }
    }
    val attendanceSummary = remember(
        selectedAttendanceFile,
        resolvedSession.students,
        resolvedSession.settings,
        activeTemplate.dataSource
    ) {
        val file = selectedAttendanceFile ?: return@remember null
        AttendanceEngine.resolveMonthlySummary(
            year = file.year,
            month = file.month,
            monthFile = file,
            students = resolvedSession.students,
            settings = resolvedSession.settings
        )
    }
    val surveyDb = remember(ctx, resolvedSession.settings, activeTemplate.dataSource) {
        if (activeTemplate.dataSource == TemplateDataSource.CHILD_SURVEY) {
            ChildSurveyLocalStore.load(ctx, resolvedSession.settings)
        } else null
    }
    val hubPrefs = remember(signatureVersion) { SignatureHubStore.loadHubPrefs(ctx) }
    val todayRaw = remember { SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date()) }

    val docSpec = remember(
        activeTemplate,
        resolvedSession,
        attendanceSummary,
        surveyDb,
        hubPrefs,
        todayRaw,
        allowedClassIds
    ) {
        TemplateMakerPlanner.buildDocumentSpec(
            template = activeTemplate,
            runtime = TemplateRuntimeContext(
                settings = resolvedSession.settings,
                resolvedYearText = resolvedSession.yearText,
                students = resolvedSession.students,
                attendanceSummary = attendanceSummary,
                surveyChildren = surveyDb?.children.orEmpty(),
                surveyHouseholds = surveyDb?.households.orEmpty(),
                headTeacherName = hubPrefs.headTeacherName,
                headTeacherTitle = hubPrefs.headTeacherTitle,
                todayFormattedRaw = todayRaw,
                allowedClassIds = allowedClassIds
            )
        )
    }

    val totalPages = docSpec.pages.size.coerceAtLeast(1)
    LaunchedEffect(activeTemplate.id, totalPages) {
        if (currentPageIndex >= totalPages) currentPageIndex = (totalPages - 1).coerceAtLeast(0)
    }
    val safePageIndex = currentPageIndex.coerceIn(0, totalPages - 1)

    BackHandler(enabled = !showFullscreen && !panelExpanded && previewZoomScale <= 1.02f) { onBack() }
    BackHandler(enabled = !showFullscreen && panelExpanded && previewZoomScale <= 1.02f) { panelExpanded = false }
    BackHandler(enabled = !showFullscreen && previewZoomScale > 1.02f) { resetPreviewZoom() }

    val activeBnFontName = remember(docSpec.bnFontId) {
        BENGALI_PDF_FONT_LIST.find { it.id == docSpec.bnFontId }?.labelBn?.substringBefore(" (")
            ?: "নোতো সেরিফ বাংলা"
    }
    val activeEnFontName = remember(docSpec.enFontId) {
        ENGLISH_PDF_FONT_LIST.find { it.id == docSpec.enFontId }?.labelBn?.substringBefore(" (")
            ?: "Times New Roman"
    }
    val safeNameSlug = activeTemplate.name.replace(Regex("[/\\\\:*?\"<>|]"), " ").trim().ifBlank { "টেমপ্লেট" }
    val exportName = "$safeNameSlug-${docSpec.resolvedYearDisplay}.pdf"
    val subtitleLine = "${activeTemplate.pageSize.shortBn} ${activeTemplate.orientation.shortBn} · ${bn(totalPages.toString())} পৃষ্ঠা"
    val renderKey = remember(docSpec, safePageIndex, signatureVersion) {
        Triple(docSpec, safePageIndex, signatureVersion)
    }

    val density = LocalDensity.current
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxPanelHeight = (maxHeight * 0.90f).coerceAtLeast(240.dp)
        val overlayTargetHeight = if (previewViewportHeightPx > 0) {
            with(density) { (previewViewportHeightPx * panelHeightFraction).toDp() }.coerceIn(200.dp, maxPanelHeight)
        } else {
            (maxHeight * panelHeightFraction).coerceIn(200.dp, maxPanelHeight)
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Top Action Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, SlateOutline),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = activeTemplate.name.ifBlank { "টেমপ্লেট মেকার" },
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = SlateText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitleLine,
                            fontSize = 9.5.sp,
                            color = SlateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = {
                            activeTab = TemplateMakerPanelTab.TEMPLATES
                            panelExpanded = true
                        },
                        modifier = Modifier.testTag("template_maker_ai_scan_btn")
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = "ছবি থেকে AI স্ক্যান",
                            tint = IndigoOffice,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = { onPrint(docSpec, safeNameSlug) },
                        modifier = Modifier.testTag("template_maker_print_btn")
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = "প্রিন্ট করুন", tint = TealPrimary, modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = { onEmailPdf(docSpec, exportName) },
                        modifier = Modifier.testTag("template_maker_share_btn")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "শেয়ার / ইমেইল করুন", tint = TealPrimary, modifier = Modifier.size(19.dp))
                    }
                    Button(
                        onClick = { onExportPdf(docSpec, exportName) },
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("template_maker_export_btn")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("PDF", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = Color.White)
                    }
                }
            }

            // Optional AI progress / summary / error banner
            if (isAnalyzing) {
                Surface(
                    color = IndigoSoft,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                ) {
                    Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("AI ছবি দেখে ফরমেট তৈরি করছে...", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = IndigoOffice)
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = IndigoOffice)
                    }
                }
            } else if (!aiError.isNullOrBlank()) {
                Surface(
                    color = RoseDanger.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(aiError.orEmpty(), fontSize = 11.sp, color = RoseDanger, modifier = Modifier.weight(1f).padding(vertical = 6.dp))
                        IconButton(onClick = { aiError = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "বার্তা বন্ধ করুন", tint = RoseDanger, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            } else if (activeTemplate.aiSummaryNote.isNotBlank() && dismissedAiBannerForId != activeTemplate.id) {
                Surface(
                    color = IndigoSoft,
                    border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(activeTemplate.aiSummaryNote, fontSize = 11.sp, color = IndigoOffice, modifier = Modifier.weight(1f).padding(vertical = 6.dp))
                        IconButton(onClick = { dismissedAiBannerForId = activeTemplate.id }) {
                            Icon(Icons.Rounded.Close, contentDescription = "সারাংশ বন্ধ করুন", tint = IndigoOffice, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // 2. Live Preview + Draggable Floating Bottom Panel
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onSizeChanged { previewViewportHeightPx = it.height }
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(top = 4.dp, bottom = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clipToBounds()
                            .onSizeChanged { previewBoxSize = it }
                            .padding(horizontal = 6.dp)
                            .pointerInput(Unit) {
                                val touchSlop = viewConfiguration.touchSlop
                                awaitEachGesture {
                                    val firstDown = awaitFirstDown(requireUnconsumed = false)
                                    var wasMultiTouch = false
                                    var movedBeyondSlop = false
                                    var upTimeMillis = firstDown.uptimeMillis
                                    var lastPointerWasUp = false
                                    do {
                                        val event = awaitPointerEvent()
                                        val pointerCount = event.changes.count { it.pressed }
                                        if (pointerCount >= 2) wasMultiTouch = true
                                        event.changes.firstOrNull { it.id == firstDown.id }?.let { ch ->
                                            if ((ch.position - firstDown.position).getDistance() > touchSlop) movedBeyondSlop = true
                                            if (!ch.pressed) {
                                                upTimeMillis = ch.uptimeMillis
                                                lastPointerWasUp = true
                                            }
                                        }
                                        val zoomChange = event.calculateZoom()
                                        val panChange = event.calculatePan()
                                        if (pointerCount >= 2 || previewZoomScale > 1.02f) {
                                            val nextScale = (previewZoomScale * zoomChange).coerceIn(1f, 6.0f)
                                            if (nextScale <= 1.02f) {
                                                resetPreviewZoom()
                                            } else {
                                                previewZoomScale = nextScale
                                                val w = previewBoxSize.width.toFloat().coerceAtLeast(1f)
                                                val h = previewBoxSize.height.toFloat().coerceAtLeast(1f)
                                                val maxX = (w * (nextScale - 1f)) / 2f + w * 0.12f
                                                val maxY = (h * (nextScale - 1f)) / 2f + h * 0.18f
                                                val nextOff = previewPanOffset + panChange
                                                previewPanOffset = Offset(nextOff.x.coerceIn(-maxX, maxX), nextOff.y.coerceIn(-maxY, maxY))
                                            }
                                            if (pointerCount >= 2 || abs(zoomChange - 1f) > 0.01f || movedBeyondSlop) {
                                                event.changes.forEach { it.consume() }
                                            }
                                        }
                                    } while (event.changes.any { it.pressed })
                                    if (!wasMultiTouch && !movedBeyondSlop && lastPointerWasUp && (upTimeMillis - firstDown.uptimeMillis) < 450L) {
                                        showFullscreen = true
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        CrispZoomablePdfPage(
                            pageWidthPt = docSpec.pageWidthPt.toFloat(),
                            pageHeightPt = docSpec.pageHeightPt.toFloat(),
                            renderKey = renderKey,
                            zoomScale = previewZoomScale,
                            panOffset = previewPanOffset,
                            isActivePage = true,
                            renderBasePage = { scale, darkPreview ->
                                TemplateMakerPdfGen.renderPageBitmap(ctx, docSpec, safePageIndex, scale, darkPreview)
                            },
                            renderRegionPage = { u0, v0, u1, v1, scale, darkPreview ->
                                TemplateMakerPdfGen.renderPageRegionBitmap(ctx, docSpec, safePageIndex, u0, v0, u1, v1, scale, darkPreview)
                            },
                            modifier = Modifier.testTag("template_maker_preview_page")
                        )

                        if (previewZoomScale > 1.02f) {
                            Surface(
                                onClick = { resetPreviewZoom() },
                                color = Color(0xCC0F172A),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).heightIn(min = 48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                    Text(
                                        text = "${bn(String.format(Locale.US, "%.1f", previewZoomScale))}× · রিসেট",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (totalPages > 1) {
                            IconButton(
                                enabled = safePageIndex > 0,
                                onClick = { currentPageIndex = safePageIndex - 1; resetPreviewZoom() },
                                modifier = Modifier.testTag("template_maker_prev_page_btn")
                            ) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "আগের পৃষ্ঠা", modifier = Modifier.size(22.dp))
                            }
                            Text(
                                text = "পৃষ্ঠা ${bn((safePageIndex + 1).toString())} / ${bn(totalPages.toString())}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SlateText
                            )
                            IconButton(
                                enabled = safePageIndex < totalPages - 1,
                                onClick = { currentPageIndex = safePageIndex + 1; resetPreviewZoom() },
                                modifier = Modifier.testTag("template_maker_next_page_btn")
                            ) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "পরের পৃষ্ঠা", modifier = Modifier.size(22.dp))
                            }
                        } else {
                            Text(
                                text = "ট্যাপে ফুল স্ক্রিন · ২ আঙুলে জুম",
                                fontSize = 10.5.sp,
                                color = SlateMuted
                            )
                        }
                        IconButton(
                            onClick = { showFullscreen = true },
                            modifier = Modifier.testTag("template_maker_fullscreen_btn")
                        ) {
                            Icon(Icons.Rounded.Fullscreen, contentDescription = "পূর্ণ স্ক্রিন প্রিভিউ", tint = TealPrimary, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                // Draggable Floating Bottom Panel
                androidx.compose.animation.AnimatedVisibility(
                    visible = panelExpanded,
                    enter = slideInVertically(tween(220)) { it } + fadeIn(tween(180)),
                    exit = slideOutVertically(tween(180)) { it } + fadeOut(tween(140)),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.99f),
                        border = BorderStroke(1.dp, SlateOutline),
                        tonalElevation = 3.dp,
                        shadowElevation = 12.dp,
                        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .let { if (isCustomPanelHeight) it.height(overlayTargetHeight) else it.heightIn(max = overlayTargetHeight) }
                            .testTag("template_maker_slide_panel")
                    ) {
                        Column(Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pointerInput(previewViewportHeightPx) {
                                        detectVerticalDragGestures(
                                            onDragStart = { isCustomPanelHeight = true },
                                            onVerticalDrag = { change, dragAmount ->
                                                change.consume()
                                                val denom = if (previewViewportHeightPx > 0) previewViewportHeightPx.toFloat() else 540f
                                                panelHeightFraction = (panelHeightFraction - dragAmount / denom).coerceIn(0.20f, 0.94f)
                                            },
                                            onDragEnd = {
                                                if (panelHeightFraction < 0.25f) {
                                                    panelExpanded = false; panelHeightFraction = 0.60f; isCustomPanelHeight = false
                                                }
                                            },
                                            onDragCancel = {
                                                if (panelHeightFraction < 0.25f) {
                                                    panelExpanded = false; panelHeightFraction = 0.60f; isCustomPanelHeight = false
                                                }
                                            }
                                        )
                                    }
                            ) {
                                Box(Modifier.fillMaxWidth().padding(top = 7.dp, bottom = 2.dp), contentAlignment = Alignment.Center) {
                                    Box(Modifier.width(40.dp).height(4.dp).background(SlateOutline, RoundedCornerShape(999.dp)))
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(activeTab.labelBn, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TealDark)
                                        Text("উপরে টেনে বড় করুন · নিচে নামিয়ে বন্ধ করুন", fontSize = 9.5.sp, color = SlateMuted)
                                    }
                                    IconButton(
                                        onClick = { panelExpanded = false },
                                        modifier = Modifier.testTag("template_maker_panel_close_btn")
                                    ) {
                                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "প্যানেল বন্ধ করুন", tint = SlateMuted, modifier = Modifier.size(22.dp))
                                    }
                                }
                            }
                            HorizontalDivider(color = SlateOutline.copy(alpha = 0.55f))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 10.dp, vertical = 10.dp)
                            ) {
                                when (activeTab) {
                                    TemplateMakerPanelTab.TEMPLATES -> TemplateMakerTemplatesTab(
                                        templates = templates,
                                        activeTemplate = activeTemplate,
                                        isApiKeyConfigured = isApiKeyConfigured,
                                        isAnalyzing = isAnalyzing,
                                        extraNote = extraNote,
                                        documentEnhance = documentEnhance,
                                        onExtraNoteChange = { extraNote = it },
                                        onDocumentEnhanceChange = { documentEnhance = it },
                                        onPickPhoto = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        onPickPdfOrFile = {
                                            filePickerLauncher.launch(arrayOf("image/*", "application/pdf"))
                                        },
                                        onOpenAiSettings = onOpenAiSettings,
                                        onRenameActive = { updateActiveTemplate(activeTemplate.copy(name = it)) },
                                        onSelectTemplate = ::selectTemplate,
                                        onDuplicateTemplate = { src ->
                                            val copy = src.copy(
                                                id = UUID.randomUUID().toString(),
                                                name = "${src.name.take(45)} (কপি)"
                                            )
                                            updateActiveTemplate(copy)
                                            onShowMessage("টেমপ্লেটের কপি তৈরি হয়েছে")
                                        },
                                        onRequestDeleteTemplate = { pendingDeleteTemplate = it },
                                        onCreateBlank = {
                                            updateActiveTemplate(TemplateStarterCatalog.blankFormStarter(defaultBnFont, defaultEnFont))
                                            onShowMessage("নতুন খালি ছক তৈরি হয়েছে")
                                        },
                                        onCreateRosterStarter = {
                                            val fresh = TemplateStarterCatalog.studentRosterStarter(defaultBnFont, defaultEnFont)
                                                .copy(id = UUID.randomUUID().toString())
                                            updateActiveTemplate(fresh)
                                            onShowMessage("শিক্ষার্থী তালিকা টেমপ্লেট তৈরি হয়েছে")
                                        },
                                        onCreateSummaryStarter = {
                                            val fresh = TemplateStarterCatalog.classSummaryStarter(defaultBnFont, defaultEnFont)
                                                .copy(id = UUID.randomUUID().toString())
                                            updateActiveTemplate(fresh)
                                            onShowMessage("শ্রেণি সারাংশ টেমপ্লেট তৈরি হয়েছে")
                                        }
                                    )

                                    TemplateMakerPanelTab.DATA -> TemplateMakerDataTab(
                                        template = activeTemplate,
                                        docSpec = docSpec,
                                        settings = resolvedSession.settings,
                                        yearOptions = yearOptions,
                                        availableClassIds = allowedClassIds,
                                        attendanceMonths = attendanceMonths,
                                        onUpdateTemplate = ::updateActiveTemplate
                                    )

                                    TemplateMakerPanelTab.DESIGN -> TemplateMakerDesignTab(
                                        template = activeTemplate,
                                        activeBnFontName = activeBnFontName,
                                        activeEnFontName = activeEnFontName,
                                        onUpdateTemplate = ::updateActiveTemplate
                                    )

                                    TemplateMakerPanelTab.TEXT_SIG -> TemplateMakerTextSigTab(
                                        template = activeTemplate,
                                        onUpdateTemplate = ::updateActiveTemplate,
                                        onOpenSignatureHub = onOpenSignatureHub,
                                        onShowMessage = onShowMessage
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Bottom 4-Tab Quick Bar (48.dp+ touch targets + navigationBarsPadding)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (panelExpanded) TealPrimary.copy(alpha = 0.45f) else SlateOutline),
                shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth().navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TemplateMakerPanelTab.entries.forEach { tab ->
                        val selected = panelExpanded && activeTab == tab
                        Surface(
                            onClick = {
                                if (selected) panelExpanded = false else {
                                    activeTab = tab; panelExpanded = true
                                }
                            },
                            color = if (selected) TealPrimary else TealSoft.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, if (selected) TealPrimary else TealPrimary.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("template_maker_tab_${tab.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(tab.icon, contentDescription = null, tint = if (selected) Color.White else TealDark, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = tab.labelBn,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else TealDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFullscreen) {
        TemplateMakerFullscreenDialog(
            docSpec = docSpec,
            pageIndex = safePageIndex,
            totalPages = totalPages,
            renderKey = renderKey,
            onChangePage = { next -> currentPageIndex = next.coerceIn(0, totalPages - 1) },
            onExportPdf = { onExportPdf(docSpec, exportName) },
            onPrint = { onPrint(docSpec, safeNameSlug) },
            onDismiss = { showFullscreen = false }
        )
    }

    pendingDeleteTemplate?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteTemplate = null },
            title = { Text("টেমপ্লেট মুছবেন?", fontWeight = FontWeight.Bold, fontSize = 15.5.sp) },
            text = { Text("\"${target.name}\" টেমপ্লেটটি স্থায়ীভাবে মুছে ফেলা হবে।", fontSize = 13.sp, color = SlateText) },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteTemplate = null
                        val next = TemplateMakerLocalStore.deleteTemplate(ctx, target.id, templates)
                        templates = next
                        if (activeTemplateId == target.id) {
                            activeTemplateId = next.first().id
                            TemplateMakerLocalStore.saveActiveTemplateId(ctx, activeTemplateId)
                            currentPageIndex = 0
                        }
                        onShowMessage("টেমপ্লেট মুছে ফেলা হয়েছে")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("মুছুন", color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTemplate = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("বাতিল")
                }
            }
        )
    }
}

@Composable
private fun TemplateMakerFullscreenDialog(
    docSpec: TemplateDocumentSpec,
    pageIndex: Int,
    totalPages: Int,
    renderKey: Any,
    onChangePage: (Int) -> Unit,
    onExportPdf: () -> Unit,
    onPrint: () -> Unit,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(pageIndex) {
        zoomScale = 1f; panOffset = Offset.Zero
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        BackHandler { onDismiss() }
        Box(modifier = Modifier.fillMaxSize().background(Color(0xF20B1220))) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 68.dp)
                    .clipToBounds()
                    .onSizeChanged { boxSize = it }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do {
                                val event = awaitPointerEvent()
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                val pointerCount = event.changes.count { it.pressed }
                                if (pointerCount >= 2 || zoomScale > 1.02f) {
                                    val nextScale = (zoomScale * zoomChange).coerceIn(1f, 6.0f)
                                    if (nextScale <= 1.02f) {
                                        zoomScale = 1f; panOffset = Offset.Zero
                                    } else {
                                        zoomScale = nextScale
                                        val w = boxSize.width.toFloat().coerceAtLeast(1f)
                                        val h = boxSize.height.toFloat().coerceAtLeast(1f)
                                        val maxX = (w * (nextScale - 1f)) / 2f + w * 0.2f
                                        val maxY = (h * (nextScale - 1f)) / 2f + h * 0.25f
                                        val nextOff = panOffset + panChange
                                        panOffset = Offset(nextOff.x.coerceIn(-maxX, maxX), nextOff.y.coerceIn(-maxY, maxY))
                                    }
                                    event.changes.forEach { it.consume() }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                CrispZoomablePdfPage(
                    pageWidthPt = docSpec.pageWidthPt.toFloat(),
                    pageHeightPt = docSpec.pageHeightPt.toFloat(),
                    renderKey = renderKey,
                    zoomScale = zoomScale,
                    panOffset = panOffset,
                    isActivePage = true,
                    renderBasePage = { scale, darkPreview ->
                        TemplateMakerPdfGen.renderPageBitmap(ctx, docSpec, pageIndex, scale, darkPreview)
                    },
                    renderRegionPage = { u0, v0, u1, v1, scale, darkPreview ->
                        TemplateMakerPdfGen.renderPageRegionBitmap(ctx, docSpec, pageIndex, u0, v0, u1, v1, scale, darkPreview)
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = Color.White, modifier = Modifier.size(22.dp))
                }
                PdfZoomControlPill(
                    zoomScale = zoomScale,
                    onZoomChange = { next ->
                        zoomScale = next
                        if (next <= 1.02f) panOffset = Offset.Zero
                    }
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onPrint) {
                        Icon(Icons.Rounded.Print, contentDescription = "প্রিন্ট করুন", tint = Color.White, modifier = Modifier.size(21.dp))
                    }
                    IconButton(onClick = onExportPdf) {
                        Icon(Icons.Rounded.Download, contentDescription = "PDF সংরক্ষণ করুন", tint = Color.White, modifier = Modifier.size(21.dp))
                    }
                }
            }

            if (totalPages > 1) {
                Surface(
                    color = Color(0xCC0F172A),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
                        IconButton(enabled = pageIndex > 0, onClick = { onChangePage(pageIndex - 1) }) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "আগের পৃষ্ঠা", tint = Color.White)
                        }
                        Text(
                            text = "${bn((pageIndex + 1).toString())} / ${bn(totalPages.toString())}",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        IconButton(enabled = pageIndex < totalPages - 1, onClick = { onChangePage(pageIndex + 1) }) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "পরের পৃষ্ঠা", tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}
