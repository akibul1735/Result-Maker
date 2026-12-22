package com.kgps.result.ui.screens

import android.app.Activity
import android.content.Intent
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
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TableRows
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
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
import com.kgps.result.TemplateDataMode
import com.kgps.result.TemplateDocumentSpec
import com.kgps.result.TemplateFetchGroup
import com.kgps.result.TemplateFieldCatalog
import com.kgps.result.TemplateLogoSlot
import com.kgps.result.TemplateLogoSource
import com.kgps.result.TemplateMakerDataBindings
import com.kgps.result.TemplateMakerDataModeHelper
import com.kgps.result.TemplateMakerLocalStore
import com.kgps.result.TemplateMakerPdfGen
import com.kgps.result.TemplateMakerPlanner
import com.kgps.result.TemplateRuntimeContext
import com.kgps.result.TemplateStarterCatalog
import com.kgps.result.activeClassIds
import com.kgps.result.classSortOrder
import com.kgps.result.ai.DirectGeminiAiRepository
import com.kgps.result.ai.GeminiApiConfig
import com.kgps.result.ai.TemplateMakerAiAnalyzer
import com.kgps.result.bn
import com.kgps.result.cloud.TeacherPermissions
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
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
import kotlin.math.roundToInt

private enum class TemplateMakerPanelTab(
    val labelBn: String,
    val subtitleBn: String,
    val icon: ImageVector
) {
    TEMPLATES("টেমপ্লেট", "ছবি থেকে বানান বা সংরক্ষিতগুলো খুলুন", Icons.Rounded.AutoAwesome),
    DATA("তথ্য", "নিজের স্কুলের বা টেমপ্লেটের তথ্য বাছুন ও বদলান", Icons.Rounded.Storage),
    CONTENT("প্যাড ও লেখা", "বিদ্যালয়ের নাম, লোগো, শিরোনাম ও মূল লেখা", Icons.Rounded.Article),
    TABLE("ছক", "কলাম, সারি ও ছকের সাজসজ্জা", Icons.Rounded.TableRows),
    LAYOUT("পৃষ্ঠা ও সই", "কাগজের মাপ, ফন্ট, স্বাক্ষর ও নিচের লেখা", Icons.Rounded.Description)
}

private enum class TmContentSubTab(val labelBn: String) {
    HEADER("প্যাড ও লোগো"),
    TEXT("মূল লেখা"),
    EXTRA("অতিরিক্ত")
}

private enum class TmPreviewCompareMode(val labelBn: String) {
    PDF("PDF"),
    OVERLAY("তুলনা"),
    ORIGINAL("মূল ছবি")
}

private enum class TmTableSubTab(val labelBn: String) {
    COLUMNS("কলাম"),
    ROWS("সারি"),
    STYLE("সাজ")
}

private enum class TmLayoutSubTab(val labelBn: String) {
    PAGE("পৃষ্ঠা ও ফন্ট"),
    SIGNATURE("স্বাক্ষর ও নিচ")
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

    val scope = rememberCoroutineScope()
    var undoStack by remember { mutableStateOf<List<SavedTemplate>>(emptyList()) }
    var redoStack by remember { mutableStateOf<List<SavedTemplate>>(emptyList()) }

    fun applyTemplateDirect(next: SavedTemplate) {
        val prevFiles = templates.firstOrNull { it.id == next.id }?.logoSlots
            ?.mapNotNull { it.localFileName.takeIf { f -> f.isNotBlank() } }
            ?.toSet()
            .orEmpty()
        val updated = TemplateMakerLocalStore.upsertTemplate(ctx, next, templates)
        templates = updated
        activeTemplateId = next.id
        if (prevFiles.isNotEmpty()) {
            val nextFiles = next.logoSlots.mapNotNull { it.localFileName.takeIf { f -> f.isNotBlank() } }.toSet()
            if ((prevFiles - nextFiles).isNotEmpty()) {
                scope.launch(Dispatchers.IO) {
                    TemplateMakerLocalStore.pruneUnusedLogoFiles(ctx, updated)
                }
            }
        }
    }

    fun updateActiveTemplate(next: SavedTemplate) {
        val current = templates.firstOrNull { it.id == activeTemplateId }
        if (current != null && current.id == next.id && current != next) {
            undoStack = (undoStack + current).takeLast(30)
            redoStack = emptyList()
        } else if (current?.id != next.id) {
            undoStack = emptyList()
            redoStack = emptyList()
        }
        applyTemplateDirect(next)
    }

    fun performUndo() {
        val prev = undoStack.lastOrNull() ?: return
        val current = activeTemplate
        undoStack = undoStack.dropLast(1)
        redoStack = (redoStack + current).takeLast(30)
        applyTemplateDirect(prev)
    }

    fun performRedo() {
        val next = redoStack.lastOrNull() ?: return
        val current = activeTemplate
        redoStack = redoStack.dropLast(1)
        undoStack = (undoStack + current).takeLast(30)
        applyTemplateDirect(next)
    }

    val directAiRepository = remember(ctx) { DirectGeminiAiRepository(ctx.applicationContext) }
    var isApiKeyConfigured by remember { mutableStateOf(GeminiApiConfig.isConfigured(ctx)) }
    var preferredAiModel by remember { mutableStateOf(TemplateMakerLocalStore.loadPreferredAiModel(ctx)) }
    var globalSelectedModel by remember { mutableStateOf(GeminiApiConfig.getSelectedModel(ctx)) }
    val effectiveAiModel = preferredAiModel.ifBlank { globalSelectedModel }
    DisposableEffect(lifecycleOwner, ctx) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isApiKeyConfigured = GeminiApiConfig.isConfigured(ctx)
                globalSelectedModel = GeminiApiConfig.getSelectedModel(ctx)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var isAnalyzing by remember { mutableStateOf(false) }
    var aiError by remember { mutableStateOf<String?>(null) }
    var dismissedAiBannerForId by remember { mutableStateOf<String?>(null) }
    var extraNote by rememberSaveable { mutableStateOf("") }
    var documentEnhance by rememberSaveable { mutableStateOf(false) }
    var autoCropScan by rememberSaveable { mutableStateOf(false) }
    var isRefining by remember { mutableStateOf(false) }
    var compareMode by rememberSaveable { mutableStateOf(TmPreviewCompareMode.PDF) }
    var overlayOpacity by rememberSaveable { mutableFloatStateOf(0.45f) }
    var pendingConfirm by remember { mutableStateOf<TmConfirmAction?>(null) }
    var showModelPicker by remember { mutableStateOf(false) }
    var showFetchDialog by remember { mutableStateOf(false) }
    var showStudentPicker by remember { mutableStateOf(false) }
    var showSurveyPicker by remember { mutableStateOf(false) }
    var dataRefreshVersion by remember { mutableIntStateOf(0) }
    var focusScanRequest by remember { mutableIntStateOf(0) }
    var focusLogosRequest by remember { mutableIntStateOf(0) }
    var pendingLogoTemplateId by rememberSaveable { mutableStateOf("") }
    var pendingLogoSlotId by rememberSaveable { mutableStateOf("") }

    var panelExpanded by rememberSaveable { mutableStateOf(false) }
    var activeTab by rememberSaveable { mutableStateOf(TemplateMakerPanelTab.TEMPLATES) }
    var contentSubTab by rememberSaveable { mutableStateOf(TmContentSubTab.HEADER) }
    var tableSubTab by rememberSaveable { mutableStateOf(TmTableSubTab.ROWS) }
    var layoutSubTab by rememberSaveable { mutableStateOf(TmLayoutSubTab.PAGE) }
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
        undoStack = emptyList()
        redoStack = emptyList()
        compareMode = TmPreviewCompareMode.PDF
        resetPreviewZoom()
    }

    fun analyzeUri(uri: Uri) {
        if (isAnalyzing) return
        if (!GeminiApiConfig.isConfigured(ctx)) {
            isApiKeyConfigured = false
            showModelPicker = true
            onShowMessage("আগে উপরের API বাটন থেকে আপনার API Key যোগ করুন")
            return
        }
        if (effectiveAiModel.isBlank()) {
            showModelPicker = true
            onShowMessage("আগে উপরের API বাটন থেকে একটি মডেল বেছে নিন")
            return
        }
        isAnalyzing = true
        aiError = null
        scope.launch {
            var decoded: android.graphics.Bitmap? = null
            try {
                decoded = withContext(Dispatchers.IO) {
                    TemplateMakerAiAnalyzer.decodeUriToBitmap(ctx, uri, autoCropAndDeskew = autoCropScan)
                }
                val bmp = decoded
                    ?: throw IllegalStateException("নির্বাচিত ছবি বা PDF পড়া যায়নি। পরিষ্কার একটি ছবি বা PDF দিন।")
                val savedRefName = withContext(Dispatchers.IO) {
                    TemplateMakerLocalStore.saveReferenceImageBitmap(ctx, bmp).orEmpty()
                }
                val analyzed = TemplateMakerAiAnalyzer.analyzeBitmap(
                    repository = directAiRepository,
                    bitmap = bmp,
                    settings = settings,
                    defaultBnFont = defaultBnFont,
                    defaultEnFont = defaultEnFont,
                    extraNote = extraNote,
                    documentEnhance = documentEnhance,
                    preferredModelId = preferredAiModel.ifBlank { null }
                )
                val finalTpl = analyzed.template.copy(referenceImageFileName = savedRefName)
                templates = TemplateMakerLocalStore.upsertTemplate(ctx, finalTpl, templates)
                activeTemplateId = finalTpl.id
                currentPageIndex = 0
                undoStack = emptyList()
                redoStack = emptyList()
                compareMode = TmPreviewCompareMode.PDF
                resetPreviewZoom()
                dismissedAiBannerForId = null
                panelExpanded = false
                onShowMessage("নতুন টেমপ্লেট তৈরি হয়েছে — চাইলে 'তুলনা' বা 'AI মিলান' ব্যবহার করুন")
            } catch (t: Throwable) {
                val msg = t.message?.takeIf { it.isNotBlank() }
                    ?: "ছবিটি পড়া যায়নি। আরেকটি পরিষ্কার ছবি দিয়ে চেষ্টা করুন।"
                aiError = msg
                onShowMessage(msg)
            } finally {
                if (decoded != null && !decoded.isRecycled) decoded.recycle()
                isAnalyzing = false
            }
        }
    }

    val photoGetContentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri -> if (uri != null) analyzeUri(uri) }

    val photoPickerFallbackLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) analyzeUri(uri) }

    val filePickerFallbackLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) analyzeUri(uri) }

    val fileChooserLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data
            val uri = data?.data ?: data?.clipData?.let { clip ->
                if (clip.itemCount > 0) clip.getItemAt(0)?.uri else null
            }
            if (uri != null) analyzeUri(uri)
        }
    }

    fun launchTemplatePhotoPicker() {
        // ACTION_GET_CONTENT ("image/*") opens the media picker with the 3-dot "Browse..." option enabled.
        runCatching {
            photoGetContentLauncher.launch("image/*")
        }.onFailure {
            runCatching {
                photoPickerFallbackLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }.onFailure {
                runCatching { filePickerFallbackLauncher.launch(arrayOf("image/*")) }
                    .onFailure { onShowMessage("গ্যালারি খোলা যায়নি") }
            }
        }
    }

    fun launchTemplateFilePicker() {
        val getContentIntent = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "*/*"
            addCategory(Intent.CATEGORY_OPENABLE)
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/*", "application/pdf"))
            putExtra(Intent.EXTRA_LOCAL_ONLY, false)
        }
        val chooser = Intent.createChooser(getContentIntent, "PDF বা ছবি ফাইল বাছুন")
        runCatching {
            fileChooserLauncher.launch(chooser)
        }.onFailure {
            runCatching { filePickerFallbackLauncher.launch(arrayOf("image/*", "application/pdf")) }
                .onFailure { onShowMessage("ফাইল ম্যানেজার খোলা যায়নি") }
        }
    }

    fun handlePickedLogoUri(uri: Uri?) {
        val targetTemplateId = pendingLogoTemplateId
        val targetSlotId = pendingLogoSlotId.ifBlank { null }
        pendingLogoTemplateId = ""
        pendingLogoSlotId = ""
        if (uri == null || targetTemplateId.isBlank()) return
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                TemplateMakerLocalStore.saveLogoFromUri(ctx, uri)
            }
            if (saved == null) {
                onShowMessage("ছবিটি নেওয়া যায়নি। অন্য একটি পরিষ্কার ছবি দিন।")
                return@launch
            }
            val current = templates.firstOrNull { it.id == targetTemplateId } ?: activeTemplate
            val existingSlots = current.resolvedLogoSlots()
            val (nextSlots, attachedPos) = if (targetSlotId != null && existingSlots.any { it.id == targetSlotId }) {
                val mapped = existingSlots.map { slot ->
                    if (slot.id != targetSlotId) slot else slot.copy(
                        enabled = true,
                        source = TemplateLogoSource.ATTACHED_IMAGE,
                        localFileName = saved.fileName
                    )
                }
                val pos = existingSlots.first { it.id == targetSlotId }.position
                mapped to pos
            } else {
                val pos = nextAvailableLogoPosition(existingSlots)
                val aspect = if (saved.heightPx > 0) saved.widthPx.toFloat() / saved.heightPx.toFloat() else 1f
                val baseH = if (aspect > 1.8f) 38f else 50f
                val initW = (baseH * aspect).roundToInt().toFloat().coerceIn(22f, 140f)
                val initH = (initW / aspect.coerceAtLeast(0.25f)).roundToInt().toFloat().coerceIn(22f, 96f)
                val added = TemplateLogoSlot(
                    id = "lg_${UUID.randomUUID().toString().take(6)}",
                    enabled = true,
                    source = TemplateLogoSource.ATTACHED_IMAGE,
                    position = pos,
                    widthPt = initW,
                    heightPt = initH,
                    lockAspect = true,
                    localFileName = saved.fileName
                )
                (existingSlots + added) to pos
            }
            val updatedTpl = current.withLogoSlots(nextSlots).let { tpl ->
                if (attachedPos.isHeaderPosition && !tpl.showHeader) tpl.copy(showHeader = true) else tpl
            }
            updateActiveTemplate(updatedTpl)
            onShowMessage("লোগো সংযুক্ত হয়েছে")
        }
    }

    val logoGetContentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri -> handlePickedLogoUri(uri) }

    val logoPickerFallbackLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> handlePickedLogoUri(uri) }

    val logoDocFallbackLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> handlePickedLogoUri(uri) }

    fun launchLogoPicker(slotId: String?) {
        pendingLogoTemplateId = activeTemplate.id
        pendingLogoSlotId = slotId.orEmpty()
        runCatching {
            logoGetContentLauncher.launch("image/*")
        }.onFailure {
            runCatching {
                logoPickerFallbackLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }.onFailure {
                runCatching { logoDocFallbackLauncher.launch(arrayOf("image/*")) }
                    .onFailure { onShowMessage("গ্যালারি খোলা যায়নি") }
            }
        }
    }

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
    val attendanceMonths = remember(ctx, dataRefreshVersion) {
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
    val allSortedStudents = remember(resolvedSession.students, resolvedSession.settings, allowedClassIds) {
        val allowed = allowedClassIds.toSet()
        resolvedSession.students
            .filter { it.cls in allowed }
            .sortedWith(compareBy({ classSortOrder(it.cls, resolvedSession.settings) }, { it.roll }, { it.name }))
    }
    val needsSurveyDb = remember(activeTemplate, activeTab, showSurveyPicker) {
        TemplateMakerDataBindings.templateNeedsSurveyData(activeTemplate) ||
            activeTab == TemplateMakerPanelTab.DATA ||
            showSurveyPicker
    }
    val surveyDb = remember(ctx, resolvedSession.settings, needsSurveyDb, dataRefreshVersion) {
        if (needsSurveyDb) ChildSurveyLocalStore.load(ctx, resolvedSession.settings) else null
    }
    val hubPrefs = remember(signatureVersion, dataRefreshVersion) { SignatureHubStore.loadHubPrefs(ctx) }
    val todayRaw = remember(dataRefreshVersion) { SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date()) }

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

    val relevantGroups = remember(activeTemplate, docSpec.usedTokens) {
        TemplateMakerDataModeHelper.relevantGroups(activeTemplate, docSpec.usedTokens)
    }
    val currentDataMode = remember(activeTemplate.disabledFetchGroups, relevantGroups) {
        TemplateMakerDataModeHelper.overallMode(activeTemplate, relevantGroups)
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
    val subtitleLine = buildString {
        append("${activeTemplate.pageSize.shortBn} ${activeTemplate.orientation.shortBn} · ${bn(totalPages.toString())} পৃষ্ঠা")
        if (activeTemplate.showTable) append(" · ${bn(docSpec.rows.size.toString())} সারি")
    }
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
            // 1. Compact 2-Row Top Action Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, SlateOutline),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Row 1: Title + Export Actions
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = activeTemplate.name.ifBlank { "টেমপ্লেট মেকার" },
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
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

                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.55f))

                    // Row 2: Scan + Fetch + Edit + Compact API Settings
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TmTopActionPill(
                            label = "ছবি স্ক্যান",
                            icon = Icons.Rounded.DocumentScanner,
                            bg = IndigoSoft,
                            fg = IndigoOffice,
                            tag = "template_maker_ai_scan_btn",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                activeTab = TemplateMakerPanelTab.TEMPLATES
                                panelExpanded = true
                                focusScanRequest++
                            }
                        )
                        TmTopActionPill(
                            label = "তথ্য আনুন",
                            icon = Icons.Rounded.Sync,
                            bg = TealSoft,
                            fg = TealDark,
                            tag = "template_maker_fetch_btn",
                            modifier = Modifier.weight(1f),
                            onClick = { showFetchDialog = true }
                        )
                        TmTopActionPill(
                            label = "এডিট",
                            icon = Icons.Rounded.EditNote,
                            bg = TealSoft,
                            fg = TealDark,
                            tag = "template_maker_edit_btn",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (activeTemplate.showTable) {
                                    activeTab = TemplateMakerPanelTab.TABLE
                                    tableSubTab = TmTableSubTab.ROWS
                                } else {
                                    activeTab = TemplateMakerPanelTab.CONTENT
                                    contentSubTab = TmContentSubTab.TEXT
                                }
                                panelExpanded = true
                            }
                        )

                        val apiReady = isApiKeyConfigured && effectiveAiModel.isNotBlank()
                        val dotColor = if (apiReady) EmeraldGrade else AmberNotice
                        val chipBg = if (apiReady) SlateBg else AmberBg
                        val chipBorder = if (apiReady) SlateOutline else AmberBorder
                        val chipFg = if (apiReady) SlateText else AmberNotice
                        Surface(
                            onClick = { showModelPicker = true },
                            color = chipBg,
                            border = BorderStroke(1.dp, chipBorder),
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier
                                .widthIn(min = 66.dp, max = 96.dp)
                                .heightIn(min = 48.dp)
                                .testTag("template_maker_model_chip")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Box(Modifier.size(6.dp).background(dotColor, CircleShape))
                                    Text(
                                        text = "API",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = chipFg,
                                        maxLines = 1
                                    )
                                    Icon(Icons.Rounded.Settings, contentDescription = "API সেটিংস", tint = chipFg.copy(alpha = 0.75f), modifier = Modifier.size(11.dp))
                                }
                                Spacer(Modifier.height(1.dp))
                                Text(
                                    text = when {
                                        !isApiKeyConfigured -> "সেট নেই"
                                        effectiveAiModel.isBlank() -> "মডেল দিন"
                                        else -> tmShortModelLabel(effectiveAiModel)
                                    },
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (apiReady) SlateMuted else AmberNotice,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    lineHeight = 10.sp
                                )
                            }
                        }
                    }
                }
            }

            // Optional AI progress / summary / error banner
            if (isAnalyzing || isRefining) {
                Surface(
                    color = IndigoSoft,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                ) {
                    Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            if (isRefining) "মূল ছবির সাথে মিলিয়ে লেআউট নিখুঁত করা হচ্ছে..." else "ছবি দেখে নতুন টেমপ্লেট সাজানো হচ্ছে...",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = IndigoOffice
                        )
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
            } else {
                val pendingNewLogos = activeTemplate.pendingNewLogos()
                val showBanner = (activeTemplate.aiSummaryNote.isNotBlank() || pendingNewLogos.isNotEmpty()) &&
                    dismissedAiBannerForId != activeTemplate.id
                if (showBanner) {
                    val bannerText = when {
                        activeTemplate.aiSummaryNote.isNotBlank() -> activeTemplate.aiSummaryNote
                        pendingNewLogos.size == 1 -> {
                            val lbl = pendingNewLogos.first().detectedLabel.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
                            "ছবিতে একটি নতুন লোগো$lbl পাওয়া গেছে। না দিলে ফাঁকা থাকবে; চাইলে সংযুক্ত করতে পারবেন।"
                        }
                        else -> "ছবিতে ${bn(pendingNewLogos.size.toString())}টি নতুন লোগো পাওয়া গেছে। না দিলে ফাঁকা থাকবে; চাইলে সংযুক্ত করতে পারবেন।"
                    }
                    Surface(
                        color = IndigoSoft,
                        border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.25f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(bannerText, fontSize = 11.sp, color = IndigoOffice, modifier = Modifier.weight(1f).padding(vertical = 6.dp))
                            if (pendingNewLogos.isNotEmpty()) {
                                Surface(
                                    onClick = {
                                        activeTab = TemplateMakerPanelTab.CONTENT
                                        contentSubTab = TmContentSubTab.HEADER
                                        panelExpanded = true
                                        focusLogosRequest++
                                    },
                                    color = TealPrimary,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .padding(vertical = 2.dp)
                                        .heightIn(min = 48.dp)
                                        .testTag("template_maker_banner_attach_logo_btn")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                        Text("লোগো দিন", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }
                            }
                            IconButton(onClick = { dismissedAiBannerForId = activeTemplate.id }) {
                                Icon(Icons.Rounded.Close, contentDescription = "সারাংশ বন্ধ করুন", tint = IndigoOffice, modifier = Modifier.size(18.dp))
                            }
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
                        val refBitmap by produceState<android.graphics.Bitmap?>(initialValue = null, activeTemplate.referenceImageFileName) {
                            val fileName = activeTemplate.referenceImageFileName
                            value = if (fileName.isBlank()) null else withContext(Dispatchers.IO) {
                                TemplateMakerLocalStore.loadReferenceImageBitmap(ctx, fileName, maxSidePx = 1600)
                            }
                        }

                        if (compareMode != TmPreviewCompareMode.ORIGINAL || refBitmap == null) {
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
                        }
                        if (refBitmap != null && compareMode != TmPreviewCompareMode.PDF) {
                            Image(
                                bitmap = refBitmap!!.asImageBitmap(),
                                contentDescription = "মূল রেফারেন্স ছবি",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .alpha(if (compareMode == TmPreviewCompareMode.OVERLAY) overlayOpacity else 1f)
                                    .testTag("template_maker_ref_overlay")
                            )
                        }

                        if (previewZoomScale > 1.02f) {
                            Surface(
                                onClick = { resetPreviewZoom() },
                                color = Color(0xCC0F172A),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).heightIn(min = 48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                    Text(
                                        text = "${bn(String.format(Locale.US, "%.1f", previewZoomScale))}× · স্বাভাবিক",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    // Reference compare & 2-pass AI Refine bar (shown only when template has a scanned reference image)
                    if (activeTemplate.referenceImageFileName.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Column(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    TmPreviewCompareMode.entries.forEach { m ->
                                        val sel = compareMode == m
                                        Surface(
                                            onClick = { compareMode = m },
                                            color = if (sel) TealPrimary else SlateBg,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("tm_compare_${m.name.lowercase()}")
                                        ) {
                                            Box(Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = m.labelBn,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (sel) Color.White else SlateText
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.weight(1f))
                                    Surface(
                                        onClick = {
                                            if (isAnalyzing || isRefining) return@Surface
                                            if (!GeminiApiConfig.isConfigured(ctx) || effectiveAiModel.isBlank()) {
                                                showModelPicker = true
                                                onShowMessage("আগে উপরের API বাটন থেকে কী ও মডেল দিন")
                                                return@Surface
                                            }
                                            isRefining = true
                                            aiError = null
                                            scope.launch {
                                                var origBmp: android.graphics.Bitmap? = null
                                                var prevBmp: android.graphics.Bitmap? = null
                                                try {
                                                    origBmp = withContext(Dispatchers.IO) {
                                                        TemplateMakerLocalStore.loadReferenceImageBitmap(ctx, activeTemplate.referenceImageFileName, maxSidePx = 2048)
                                                    }
                                                    val ref = origBmp ?: throw IllegalStateException("মূল রেফারেন্স ছবি পাওয়া যায়নি।")
                                                    prevBmp = withContext(Dispatchers.Default) {
                                                        TemplateMakerPdfGen.renderPageBitmap(ctx, docSpec, 0, scale = 2.0f, darkPreview = false)
                                                    }
                                                    val refined = TemplateMakerAiAnalyzer.refineTemplateWithPreview(
                                                        repository = directAiRepository,
                                                        originalBitmap = ref,
                                                        renderedPreviewBitmap = prevBmp,
                                                        currentTemplate = activeTemplate,
                                                        settings = settings,
                                                        userHint = extraNote,
                                                        preferredModelId = preferredAiModel.ifBlank { null }
                                                    )
                                                    updateActiveTemplate(refined.template)
                                                    compareMode = TmPreviewCompareMode.PDF
                                                    dismissedAiBannerForId = null
                                                    onShowMessage("মূল ছবির সাথে মিলিয়ে লেআউট নিখুঁত করা হয়েছে")
                                                } catch (t: Throwable) {
                                                    val msg = t.message?.takeIf { it.isNotBlank() } ?: "রিফাইন করা যায়নি। আবার চেষ্টা করুন।"
                                                    aiError = msg
                                                    onShowMessage(msg)
                                                } finally {
                                                    if (origBmp != null && !origBmp.isRecycled) origBmp.recycle()
                                                    if (prevBmp != null && !prevBmp.isRecycled) prevBmp.recycle()
                                                    isRefining = false
                                                }
                                            }
                                        },
                                        color = IndigoSoft,
                                        border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.35f)),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("tm_ai_refine_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Rounded.AutoAwesome, contentDescription = "AI মিলান", tint = IndigoOffice, modifier = Modifier.size(15.dp))
                                            Text("AI মিলান", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IndigoOffice)
                                        }
                                    }
                                }
                                if (compareMode == TmPreviewCompareMode.OVERLAY) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("স্বচ্ছতা: ${bn((overlayOpacity * 100).roundToInt().toString())}%", fontSize = 10.5.sp, color = SlateMuted)
                                        Slider(
                                            value = overlayOpacity,
                                            onValueChange = { overlayOpacity = it },
                                            valueRange = 0.1f..0.9f,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Quick-jump chips + Undo/Redo + Pagination row
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            val quickItems = listOf(
                                Triple("প্যাড/লোগো", TemplateMakerPanelTab.CONTENT) { contentSubTab = TmContentSubTab.HEADER },
                                Triple("মূল লেখা", TemplateMakerPanelTab.CONTENT) { contentSubTab = TmContentSubTab.TEXT },
                                Triple("ছক", TemplateMakerPanelTab.TABLE) { tableSubTab = TmTableSubTab.COLUMNS },
                                Triple("অতিরিক্ত", TemplateMakerPanelTab.CONTENT) { contentSubTab = TmContentSubTab.EXTRA },
                                Triple("স্বাক্ষর", TemplateMakerPanelTab.LAYOUT) { layoutSubTab = TmLayoutSubTab.SIGNATURE }
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                quickItems.forEach { (label, targetTab, setSub) ->
                                    Surface(
                                        onClick = {
                                            activeTab = targetTab
                                            setSub()
                                            panelExpanded = true
                                        },
                                        color = SlateBg,
                                        border = BorderStroke(1.dp, SlateOutline),
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Box(Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                                            Text(label, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val modePillColors = when (currentDataMode) {
                            TemplateDataMode.SCHOOL -> Triple(EmeraldSoft, EmeraldGrade, Icons.Rounded.School)
                            TemplateDataMode.TEMPLATE -> Triple(IndigoSoft, IndigoOffice, Icons.Rounded.Description)
                            TemplateDataMode.MIXED -> Triple(AmberBg, AmberNotice, Icons.Rounded.Storage)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Surface(
                                onClick = {
                                    activeTab = TemplateMakerPanelTab.DATA
                                    panelExpanded = true
                                },
                                color = modePillColors.first,
                                border = BorderStroke(1.dp, modePillColors.second.copy(alpha = 0.3f)),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("template_maker_preview_mode_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(modePillColors.third, contentDescription = null, tint = modePillColors.second, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = currentDataMode.shortBn,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = modePillColors.second,
                                        maxLines = 1
                                    )
                                }
                            }
                            IconButton(
                                enabled = undoStack.isNotEmpty(),
                                onClick = ::performUndo,
                                modifier = Modifier.testTag("template_maker_undo_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "আগের অবস্থায় ফিরুন", modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                enabled = redoStack.isNotEmpty(),
                                onClick = ::performRedo,
                                modifier = Modifier.testTag("template_maker_redo_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "পরের অবস্থায় যান", modifier = Modifier.size(20.dp))
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (totalPages > 1) {
                                IconButton(
                                    enabled = safePageIndex > 0,
                                    onClick = { currentPageIndex = safePageIndex - 1; resetPreviewZoom() },
                                    modifier = Modifier.testTag("template_maker_prev_page_btn")
                                ) {
                                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "আগের পৃষ্ঠা", modifier = Modifier.size(22.dp))
                                }
                                Text(
                                    text = "${bn((safePageIndex + 1).toString())}/${bn(totalPages.toString())}",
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
                            }
                            IconButton(
                                onClick = { showFullscreen = true },
                                modifier = Modifier.testTag("template_maker_fullscreen_btn")
                            ) {
                                Icon(Icons.Rounded.Fullscreen, contentDescription = "পূর্ণ স্ক্রিন প্রিভিউ", tint = TealPrimary, modifier = Modifier.size(20.dp))
                            }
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
                                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(32.dp).background(TealSoft, RoundedCornerShape(9.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(activeTab.icon, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(activeTab.labelBn, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TealDark)
                                        Text(activeTab.subtitleBn, fontSize = 10.5.sp, color = SlateMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    IconButton(
                                        onClick = { panelExpanded = false },
                                        modifier = Modifier.testTag("template_maker_panel_close_btn")
                                    ) {
                                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "বন্ধ করুন", tint = SlateMuted, modifier = Modifier.size(22.dp))
                                    }
                                }
                            }
                            HorizontalDivider(color = SlateOutline.copy(alpha = 0.5f))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                when (activeTab) {
                                    TemplateMakerPanelTab.TEMPLATES -> TemplateMakerTemplatesTab(
                                        templates = templates,
                                        activeTemplate = activeTemplate,
                                        isApiKeyConfigured = isApiKeyConfigured,
                                        isAnalyzing = isAnalyzing,
                                        extraNote = extraNote,
                                        documentEnhance = documentEnhance,
                                        autoCropScan = autoCropScan,
                                        focusScanRequest = focusScanRequest,
                                        onExtraNoteChange = { extraNote = it },
                                        onDocumentEnhanceChange = { documentEnhance = it },
                                        onAutoCropScanChange = { autoCropScan = it },
                                        onPickPhoto = ::launchTemplatePhotoPicker,
                                        onPickPdfOrFile = ::launchTemplateFilePicker,
                                        onOpenAiSettings = onOpenAiSettings,
                                        onRenameActive = { updateActiveTemplate(activeTemplate.copy(name = it)) },
                                        onSelectTemplate = ::selectTemplate,
                                        onDuplicateTemplate = { src ->
                                            val hasAttached = src.logoSlots.any { it.localFileName.isNotBlank() } || src.referenceImageFileName.isNotBlank()
                                            if (hasAttached) {
                                                scope.launch {
                                                    val copiedSlots = withContext(Dispatchers.IO) {
                                                        TemplateMakerLocalStore.duplicateTemplateLogos(ctx, src.resolvedLogoSlots())
                                                    }
                                                    val copiedRef = withContext(Dispatchers.IO) {
                                                        TemplateMakerLocalStore.duplicateReferenceImage(ctx, src.referenceImageFileName)
                                                    }
                                                    val copy = src.copy(
                                                        id = UUID.randomUUID().toString(),
                                                        name = "${src.name.take(45)} (কপি)",
                                                        referenceImageFileName = copiedRef
                                                    ).withLogoSlots(copiedSlots)
                                                    updateActiveTemplate(copy)
                                                    onShowMessage("টেমপ্লেটের কপি তৈরি হয়েছে")
                                                }
                                            } else {
                                                val copy = src.copy(
                                                    id = UUID.randomUUID().toString(),
                                                    name = "${src.name.take(45)} (কপি)"
                                                )
                                                updateActiveTemplate(copy)
                                                onShowMessage("টেমপ্লেটের কপি তৈরি হয়েছে")
                                            }
                                        },
                                        onRequestDeleteTemplate = { target ->
                                            pendingConfirm = TmConfirmAction(
                                                title = "টেমপ্লেট মুছবেন?",
                                                message = "\"${target.name}\" টেমপ্লেটটি স্থায়ীভাবে মুছে ফেলা হবে।",
                                                confirmLabel = "মুছুন",
                                                isDestructive = true,
                                                onConfirm = {
                                                    val next = TemplateMakerLocalStore.deleteTemplate(ctx, target.id, templates)
                                                    templates = next
                                                    if (activeTemplateId == target.id) {
                                                        activeTemplateId = next.first().id
                                                        TemplateMakerLocalStore.saveActiveTemplateId(ctx, activeTemplateId)
                                                        currentPageIndex = 0
                                                    }
                                                    onShowMessage("টেমপ্লেট মুছে ফেলা হয়েছে")
                                                }
                                            )
                                        },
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
                                        },
                                        onCreateCertificateStarter = {
                                            val fresh = TemplateStarterCatalog.certificateStarter(defaultBnFont, defaultEnFont)
                                                .copy(id = UUID.randomUUID().toString())
                                            updateActiveTemplate(fresh)
                                            activeTab = TemplateMakerPanelTab.DATA
                                            panelExpanded = true
                                            onShowMessage("প্রত্যয়ন পত্র তৈরি হয়েছে — এবার শিক্ষার্থী বাছুন")
                                        }
                                    )

                                    TemplateMakerPanelTab.DATA -> TemplateMakerSourceTab(
                                        template = activeTemplate,
                                        docSpec = docSpec,
                                        settings = resolvedSession.settings,
                                        allSortedStudents = allSortedStudents,
                                        surveyChildren = surveyDb?.children.orEmpty(),
                                        surveyHouseholds = surveyDb?.households.orEmpty(),
                                        yearOptions = yearOptions,
                                        availableClassIds = allowedClassIds,
                                        attendanceMonths = attendanceMonths,
                                        onOpenStudentPicker = { showStudentPicker = true },
                                        onOpenSurveyPicker = { showSurveyPicker = true },
                                        onSelectStudentDirect = { student ->
                                            val hasStudentOverrides = activeTemplate.fetchedFieldOverrides.keys.any {
                                                TemplateFieldCatalog.tokenGroup(it) == TemplateFetchGroup.STUDENT
                                            }
                                            val apply: (Boolean) -> Unit = { clearOv ->
                                                val nextOv = if (clearOv) {
                                                    activeTemplate.fetchedFieldOverrides.filterKeys {
                                                        TemplateFieldCatalog.tokenGroup(it) != TemplateFetchGroup.STUDENT
                                                    }
                                                } else activeTemplate.fetchedFieldOverrides
                                                updateActiveTemplate(activeTemplate.copy(selectedStudentId = student.id, fetchedFieldOverrides = nextOv))
                                            }
                                            if (hasStudentOverrides) {
                                                pendingConfirm = TmConfirmAction(
                                                    title = "শিক্ষার্থী বদলাবেন?",
                                                    message = "আগের শিক্ষার্থীর হাতে বদলানো তথ্য মুছে \"${student.name}\" এর তথ্য বসবে।",
                                                    confirmLabel = "বদলান",
                                                    isDestructive = false,
                                                    onConfirm = { apply(true) }
                                                )
                                            } else apply(false)
                                        },
                                        onRequestFetchData = { showFetchDialog = true },
                                        onUpdateTemplate = ::updateActiveTemplate,
                                        onRequestConfirm = { pendingConfirm = it },
                                        onShowMessage = onShowMessage
                                    )

                                    TemplateMakerPanelTab.CONTENT -> {
                                        val hasPendingLogo = activeTemplate.pendingNewLogos().isNotEmpty()
                                        TmPanelSubTabBar(
                                            items = TmContentSubTab.entries,
                                            selected = contentSubTab,
                                            labelOf = { it.labelBn },
                                            tagOf = { "template_maker_subtab_${it.name.lowercase()}" },
                                            dotFor = { it == TmContentSubTab.HEADER && hasPendingLogo },
                                            onSelect = { contentSubTab = it }
                                        )
                                        Spacer(Modifier.height(10.dp))
                                        when (contentSubTab) {
                                            TmContentSubTab.HEADER -> TemplateMakerHeaderTab(
                                                template = activeTemplate,
                                                settings = resolvedSession.settings,
                                                docSpec = docSpec,
                                                focusLogosRequest = focusLogosRequest,
                                                onPickLogoForSlot = ::launchLogoPicker,
                                                onUpdateTemplate = ::updateActiveTemplate,
                                                onRequestConfirm = { pendingConfirm = it }
                                            )
                                            TmContentSubTab.TEXT -> TemplateMakerTextTab(
                                                template = activeTemplate,
                                                settings = resolvedSession.settings,
                                                docSpec = docSpec,
                                                onUpdateTemplate = ::updateActiveTemplate,
                                                onRequestConfirm = { pendingConfirm = it }
                                            )
                                            TmContentSubTab.EXTRA -> TemplateMakerExtraSectionsEditor(
                                                template = activeTemplate,
                                                onUpdateTemplate = ::updateActiveTemplate
                                            )
                                        }
                                    }

                                    TemplateMakerPanelTab.TABLE -> {
                                        if (!activeTemplate.showTable) {
                                            TmEmptyTableCard(
                                                onEnableTable = {
                                                    updateActiveTemplate(activeTemplate.copy(showTable = true))
                                                    tableSubTab = TmTableSubTab.COLUMNS
                                                    onShowMessage("ছক চালু করা হয়েছে")
                                                }
                                            )
                                        } else {
                                            TmPanelSubTabBar(
                                                items = TmTableSubTab.entries,
                                                selected = tableSubTab,
                                                labelOf = { it.labelBn },
                                                tagOf = { "template_maker_subtab_${it.name.lowercase()}" },
                                                onSelect = { tableSubTab = it }
                                            )
                                            Spacer(Modifier.height(10.dp))
                                            when (tableSubTab) {
                                                TmTableSubTab.COLUMNS -> TemplateMakerColumnsTab(
                                                    template = activeTemplate,
                                                    docSpec = docSpec,
                                                    settings = resolvedSession.settings,
                                                    onEnableTable = { updateActiveTemplate(activeTemplate.copy(showTable = true)) },
                                                    onUpdateTemplate = ::updateActiveTemplate,
                                                    onRequestConfirm = { pendingConfirm = it },
                                                    onShowMessage = onShowMessage
                                                )
                                                TmTableSubTab.ROWS -> TemplateMakerRowsTab(
                                                    template = activeTemplate,
                                                    docSpec = docSpec,
                                                    onEnableTable = { updateActiveTemplate(activeTemplate.copy(showTable = true)) },
                                                    onUpdateTemplate = ::updateActiveTemplate,
                                                    onRequestConfirm = { pendingConfirm = it },
                                                    onShowMessage = onShowMessage
                                                )
                                                TmTableSubTab.STYLE -> TemplateMakerTableTab(
                                                    template = activeTemplate,
                                                    onEnableTable = { updateActiveTemplate(activeTemplate.copy(showTable = true)) },
                                                    onUpdateTemplate = ::updateActiveTemplate,
                                                    onRequestConfirm = { pendingConfirm = it },
                                                    onShowMessage = onShowMessage
                                                )
                                            }
                                        }
                                    }

                                    TemplateMakerPanelTab.LAYOUT -> {
                                        TmPanelSubTabBar(
                                            items = TmLayoutSubTab.entries,
                                            selected = layoutSubTab,
                                            labelOf = { it.labelBn },
                                            tagOf = { "template_maker_subtab_${it.name.lowercase()}" },
                                            onSelect = { layoutSubTab = it }
                                        )
                                        Spacer(Modifier.height(10.dp))
                                        when (layoutSubTab) {
                                            TmLayoutSubTab.PAGE -> TemplateMakerPageTab(
                                                template = activeTemplate,
                                                activeBnFontName = activeBnFontName,
                                                activeEnFontName = activeEnFontName,
                                                onUpdateTemplate = ::updateActiveTemplate,
                                                onRequestConfirm = { pendingConfirm = it },
                                                onShowMessage = onShowMessage
                                            )
                                            TmLayoutSubTab.SIGNATURE -> TemplateMakerSignatureTab(
                                                template = activeTemplate,
                                                onUpdateTemplate = ::updateActiveTemplate,
                                                onOpenSignatureHub = onOpenSignatureHub,
                                                onRequestConfirm = { pendingConfirm = it }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Clean 5-Tab Bottom Bar (fits on screen without scrolling, 48.dp+ touch targets)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (panelExpanded) TealPrimary.copy(alpha = 0.45f) else SlateOutline),
                shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth().navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 5.dp)
                        .testTag("template_maker_tab_row"),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TemplateMakerPanelTab.entries.forEach { tab ->
                        val selected = panelExpanded && activeTab == tab
                        val showLogoDot = tab == TemplateMakerPanelTab.CONTENT && activeTemplate.pendingNewLogos().isNotEmpty()
                        Surface(
                            onClick = {
                                if (selected) panelExpanded = false else {
                                    activeTab = tab; panelExpanded = true
                                }
                            },
                            color = if (selected) TealPrimary else SlateBg,
                            border = BorderStroke(1.dp, if (selected) TealPrimary else SlateOutline),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("template_maker_tab_${tab.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 3.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = null,
                                        tint = if (selected) Color.White else TealDark,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    if (showLogoDot) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(6.dp)
                                                .background(AmberNotice, CircleShape)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = tab.labelBn,
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (selected) Color.White else SlateText,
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

    if (showModelPicker) {
        TmAiModelPickerDialog(
            isApiKeyConfigured = isApiKeyConfigured,
            preferredModelId = preferredAiModel,
            globalSelectedModel = globalSelectedModel,
            onSelectModel = { modelId, alsoSaveAsAppDefault ->
                val clean = modelId.trim().removePrefix("models/").trim()
                TemplateMakerLocalStore.savePreferredAiModel(ctx, clean)
                preferredAiModel = clean
                if (alsoSaveAsAppDefault && clean.isNotBlank()) {
                    val nextOrder = listOf(clean) + GeminiApiConfig.getOrderedModels(ctx).filterNot { it.equals(clean, ignoreCase = true) }
                    GeminiApiConfig.saveOrderedModels(ctx, nextOrder)
                    globalSelectedModel = GeminiApiConfig.getSelectedModel(ctx)
                }
                val msg = when {
                    clean.isBlank() -> "অ্যাপের সাধারণ AI মডেল নির্বাচিত হয়েছে"
                    alsoSaveAsAppDefault -> "পুরো অ্যাপের মডেল হিসেবে সেট হয়েছে: ${tmShortModelLabel(clean)}"
                    else -> "মডেল নির্বাচিত হয়েছে: ${tmShortModelLabel(clean)}"
                }
                onShowMessage(msg)
            },
            onOpenAiSettings = onOpenAiSettings,
            onRequestConfirm = { pendingConfirm = it },
            onShowMessage = onShowMessage,
            onDismiss = { showModelPicker = false }
        )
    }

    if (showFetchDialog) {
        TmFetchDataDialog(
            dataSource = activeTemplate.dataSource,
            currentMode = currentDataMode,
            overrideCount = activeTemplate.cellOverrides.size,
            fieldOverrideCount = activeTemplate.fetchedFieldOverrides.size,
            excludedRowCount = docSpec.excludedRowCount,
            customRowCount = activeTemplate.customRows.size,
            hiddenColumnCount = docSpec.hiddenColumnCount,
            unlinkedSampleCount = TemplateMakerDataModeHelper.unlinkedSampleHitCount(activeTemplate, relevantGroups.toSet()),
            onReplaceSamplesWithOwn = {
                val (updated, hits) = TemplateMakerDataModeHelper.applyGlobalMode(activeTemplate, relevantGroups, useSchoolData = true)
                updateActiveTemplate(updated)
                onShowMessage(
                    if (hits > 0) "${bn(hits.toString())}টি জায়গায় নিজের স্কুলের তথ্য বসানো হয়েছে"
                    else "সব অংশে নিজের স্কুলের তথ্য দেখানো হচ্ছে"
                )
            },
            onSwitchToTemplateData = {
                val (updated, _) = TemplateMakerDataModeHelper.applyGlobalMode(activeTemplate, relevantGroups, useSchoolData = false)
                updateActiveTemplate(updated)
                onShowMessage("সব অংশে টেমপ্লেটের তথ্য দেখানো হচ্ছে")
            },
            onOpenSourceTab = {
                activeTab = TemplateMakerPanelTab.DATA
                panelExpanded = true
            },
            onRefreshKeepEdits = {
                dataRefreshVersion++
                onShowMessage("অ্যাপের সর্বশেষ তথ্য হালনাগাদ হয়েছে")
            },
            onResetAndFetch = {
                updateActiveTemplate(
                    activeTemplate.copy(
                        cellOverrides = emptyMap(),
                        fetchedFieldOverrides = emptyMap(),
                        excludedRowKeys = emptySet(),
                        customRows = emptyList(),
                        columns = activeTemplate.columns.map { it.copy(visible = true) }
                    )
                )
                dataRefreshVersion++
                onShowMessage("সব পরিবর্তন মুছে নতুন করে তথ্য আনা হয়েছে")
            },
            onRequestConfirm = { pendingConfirm = it },
            onDismiss = { showFetchDialog = false }
        )
    }

    if (showStudentPicker) {
        TmStudentPickerDialog(
            students = allSortedStudents,
            settings = resolvedSession.settings,
            availableClassIds = allowedClassIds,
            selectedStudentId = activeTemplate.selectedStudentId,
            initialClassFilter = activeTemplate.selectedClassId,
            onSelect = { student ->
                val hasStudentOverrides = activeTemplate.fetchedFieldOverrides.keys.any {
                    TemplateFieldCatalog.tokenGroup(it) == TemplateFetchGroup.STUDENT
                }
                if (hasStudentOverrides) {
                    pendingConfirm = TmConfirmAction(
                        title = "শিক্ষার্থী বদলাবেন?",
                        message = "আগের শিক্ষার্থীর হাতে বদলানো তথ্য মুছে \"${student.name}\" এর তথ্য বসবে।",
                        confirmLabel = "বদলান",
                        isDestructive = false,
                        onConfirm = {
                            val nextOv = activeTemplate.fetchedFieldOverrides.filterKeys {
                                TemplateFieldCatalog.tokenGroup(it) != TemplateFetchGroup.STUDENT
                            }
                            updateActiveTemplate(activeTemplate.copy(selectedStudentId = student.id, fetchedFieldOverrides = nextOv))
                        }
                    )
                } else {
                    updateActiveTemplate(activeTemplate.copy(selectedStudentId = student.id))
                }
            },
            onClear = { updateActiveTemplate(activeTemplate.copy(selectedStudentId = "")) },
            onRequestConfirm = { pendingConfirm = it },
            onDismiss = { showStudentPicker = false }
        )
    }

    if (showSurveyPicker) {
        TmSurveyChildPickerDialog(
            children = surveyDb?.children.orEmpty(),
            households = surveyDb?.households.orEmpty(),
            selectedChildId = activeTemplate.selectedSurveyChildId,
            onSelect = { child ->
                val hasSurveyOverrides = activeTemplate.fetchedFieldOverrides.keys.any {
                    TemplateFieldCatalog.tokenGroup(it) == TemplateFetchGroup.SURVEY
                }
                if (hasSurveyOverrides) {
                    pendingConfirm = TmConfirmAction(
                        title = "জরিপ শিশু বদলাবেন?",
                        message = "আগের শিশুর হাতে বদলানো তথ্য মুছে \"${child.name}\" এর তথ্য বসবে।",
                        confirmLabel = "বদলান",
                        isDestructive = false,
                        onConfirm = {
                            val nextOv = activeTemplate.fetchedFieldOverrides.filterKeys {
                                TemplateFieldCatalog.tokenGroup(it) != TemplateFetchGroup.SURVEY
                            }
                            updateActiveTemplate(activeTemplate.copy(selectedSurveyChildId = child.id, fetchedFieldOverrides = nextOv))
                        }
                    )
                } else {
                    updateActiveTemplate(activeTemplate.copy(selectedSurveyChildId = child.id))
                }
            },
            onClear = { updateActiveTemplate(activeTemplate.copy(selectedSurveyChildId = "")) },
            onRequestConfirm = { pendingConfirm = it },
            onDismiss = { showSurveyPicker = false }
        )
    }

    pendingConfirm?.let { action ->
        TmConfirmDialog(
            action = action,
            onDismiss = { pendingConfirm = null }
        )
    }
}

@Composable
private fun <T> TmPanelSubTabBar(
    items: List<T>,
    selected: T,
    labelOf: (T) -> String,
    tagOf: (T) -> String,
    dotFor: (T) -> Boolean = { false },
    onSelect: (T) -> Unit
) {
    Surface(
        color = SlateBg,
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val active = item == selected
                Surface(
                    onClick = { onSelect(item) },
                    color = if (active) Color.White else Color.Transparent,
                    border = if (active) BorderStroke(1.dp, TealPrimary.copy(alpha = 0.45f)) else null,
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag(tagOf(item))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = labelOf(item),
                            fontSize = 11.5.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) TealDark else SlateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (dotFor(item)) {
                            Spacer(Modifier.width(4.dp))
                            Box(Modifier.size(6.dp).background(AmberNotice, CircleShape))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TmEmptyTableCard(onEnableTable: () -> Unit) {
    Surface(
        color = SlateBg,
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Rounded.TableRows, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(30.dp))
            Text(
                text = "এই টেমপ্লেটে ছক বন্ধ আছে",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = SlateText
            )
            Text(
                text = "প্রত্যয়ন পত্র বা চিঠিতে ছক না লাগলে এটি বন্ধ রাখুন। তালিকা বানাতে চাইলে নিচের বাটন চাপুন।",
                fontSize = 11.5.sp,
                color = SlateMuted
            )
            Button(
                onClick = onEnableTable,
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("template_maker_enable_table_btn")
            ) {
                Text("ছক চালু করুন", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = Color.White)
            }
        }
    }
}

@Composable
private fun TmTopActionPill(
    label: String,
    icon: ImageVector,
    bg: Color,
    fg: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.28f)),
        shape = RoundedCornerShape(9.dp),
        modifier = modifier
            .widthIn(min = 50.dp)
            .heightIn(min = 48.dp)
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(16.dp))
            Spacer(Modifier.height(1.dp))
            Text(
                text = label,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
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
