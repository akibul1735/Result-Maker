package com.kgps.result.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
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
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.AiAssistantState
import com.kgps.result.BlankNumeralStyle
import com.kgps.result.BlankSheetCatalog
import com.kgps.result.RELIGIONS
import com.kgps.result.Repo
import com.kgps.result.SavedCustomFormRecord
import com.kgps.result.Student
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.minimumInteractiveComponentSize
import com.kgps.result.ui.components.BatchDocumentCameraDialog
import com.kgps.result.ui.components.BiometricDeleteConfirmDialog
import com.kgps.result.ui.components.CameraCaptureMode
import com.kgps.result.ui.components.InlineCellConflictsStrip
import com.kgps.result.ui.components.InlineSavedValueMicroTag
import com.kgps.result.ui.components.computeScannedRowConflicts
import com.kgps.result.ui.components.CompactEditModeButton
import com.kgps.result.ui.components.CompactFocusReviewBanner
import com.kgps.result.ui.components.CompactGridCell
import com.kgps.result.ui.components.CompactGridHeaderColumn
import com.kgps.result.ui.components.CompactMetricFilterChip
import com.kgps.result.ui.components.CompactSaveImpactBar
import com.kgps.result.ui.components.CompactSmartSuggestionPill
import com.kgps.result.ui.components.CompactStructuredGridHeader
import com.kgps.result.ui.components.CompactStructuredGridRow
import com.kgps.result.ui.components.CompactViewModeSwitch
import com.kgps.result.ui.components.CompactWorkingDaysStrip
import com.kgps.result.ui.components.FullScreenImagePage
import com.kgps.result.ui.components.FullScreenImagePagerDialog
import com.kgps.result.ui.components.OrderedThreeModelsCard
import com.kgps.result.ui.components.PreAddImageReviewDialog
import com.kgps.result.ui.components.ReviewPhotoCompareDockedPanel
import com.kgps.result.ui.components.ReviewPhotoCompareFloatingButton
import com.kgps.result.ui.components.ReviewViewMode
import com.kgps.result.ui.components.ScanDelaySelectorCard
import com.kgps.result.ui.components.findBestMatchingStudentByName
import com.kgps.result.ui.components.rememberGalleryPickerLauncher
import com.kgps.result.ui.components.rememberReviewPhotoCompareState
import com.kgps.result.ai.AiModelMode
import com.kgps.result.ai.ClassSheetImportScope
import com.kgps.result.ai.ClassSheetKind
import com.kgps.result.ai.ConfirmedImageStore
import com.kgps.result.ai.DiscoveredGeminiModel
import com.kgps.result.ai.ExtractedClassSheet
import com.kgps.result.ai.ExtractedMarksheet
import com.kgps.result.ai.FieldConfidence
import com.kgps.result.ai.GeminiApiConfig
import com.kgps.result.ai.GeminiQuotaTracker
import com.kgps.result.ai.ModelRateUsageSnapshot
import com.kgps.result.ai.MultiPageScanQueue
import com.kgps.result.ai.NormalizedCropQuad
import com.kgps.result.ai.QueuedPageStatus
import com.kgps.result.ai.RowValidationReport
import com.kgps.result.ai.ScannedSheetGroup
import com.kgps.result.DEFAULT_SETTINGS
import com.kgps.result.Settings
import com.kgps.result.ai.AiReportExporter
import com.kgps.result.ai.ScannedSheetMergeHelper
import com.kgps.result.ai.ScannedStudentRow
import com.kgps.result.ai.VisionFilterMode
import com.kgps.result.ai.VisionImageOptimizer
import com.kgps.result.ai.validateScannedStudentRow
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.classShortBn
import com.kgps.result.cloud.TeacherPermissions
import com.kgps.result.fmt
import com.kgps.result.fmtEn
import com.kgps.result.fmtExactEn
import com.kgps.result.fromBn
import com.kgps.result.parseMarkNumberOrNull
import com.kgps.result.subjectsFor
import com.kgps.result.termNameBn
import com.kgps.result.termOrdinalBn
import com.kgps.result.ui.components.AiStructuredAnswerView
import com.kgps.result.ui.components.ImageCropDialog
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.RoseBg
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
import com.kgps.result.ui.theme.appFilterChipBorder
import com.kgps.result.ui.theme.appFilterChipColors

@Composable
fun AiAssistantScreen(
    state: AiAssistantState,
    students: List<Student>,
    savedCustomForms: List<SavedCustomFormRecord> = emptyList(),
    selectedClass: Int,
    permissions: TeacherPermissions,
    isGeminiConfigured: Boolean,
    settings: Settings = DEFAULT_SETTINGS,
    orderedModels: List<String> = emptyList(),
    availableModels: List<DiscoveredGeminiModel> = emptyList(),
    customModels: List<String> = emptyList(),
    newModelIds: Set<String> = emptySet(),
    refreshingModels: Boolean = false,
    modelsError: String? = null,
    modelUsageById: Map<String, ModelRateUsageSnapshot> = emptyMap(),
    scanDelaySec: Int = GeminiQuotaTracker.DEFAULT_SCAN_DELAY_SEC,
    onSetScanDelaySec: (Int) -> Unit = {},
    onSetModelRpmLimit: (String, Int?) -> Unit = { _, _ -> },
    onToggleOrderedModel: (String) -> Unit = {},
    onRefreshModels: () -> Unit = {},
    onSetOrderedModelSlot: (Int, String?) -> Unit = { _, _ -> },
    onMoveOrderedModelSlot: (Int, Int) -> Unit = { _, _ -> },
    onAddCustomModel: (String) -> Unit = {},
    onRemoveCustomModel: (String) -> Unit = {},
    onOpenAiSettings: () -> Unit,
    onSetActiveTab: (Int) -> Unit,
    onSetNumeralStyle: (BlankNumeralStyle) -> Unit = {},
    onSetOnlyImportNewCells: (Boolean) -> Unit = {},
    onSetModelMode: (AiModelMode) -> Unit,
    onSetContextStudent: (String?) -> Unit,
    onClearChat: () -> Unit,
    onSendChat: (String) -> Unit,
    onOpenCsvImport: () -> Unit,
    onPickMarksheetUri: (Uri) -> Unit,
    onPickMarksheetUris: (List<Uri>) -> Unit = { uris -> uris.firstOrNull()?.let(onPickMarksheetUri) },
    onPickScannedMarksheetUris: (List<Uri>) -> Unit = onPickMarksheetUris,
    onFocusQueuedPage: (String) -> Unit = {},
    onTogglePageConfirmed: (String) -> Unit = {},
    onRemoveQueuedPage: (String) -> Unit = {},
    onCancelScanQueue: () -> Unit = {},
    onClearImage: () -> Unit,
    onToggleDocumentEnhance: (Boolean) -> Unit = {},
    onSelectFilterMode: (VisionFilterMode) -> Unit = { m -> onToggleDocumentEnhance(m.isEnhanced) },
    onRotateImage: () -> Unit = {},
    onCropImage: (Float, Float, Float, Float) -> Unit = { _, _, _, _ -> },
    onApplyFullImageEdit: (Int, Float, Float, Float, Float, Float, VisionFilterMode) -> Unit = { _, _, l, t, r, b, m ->
        onToggleDocumentEnhance(m.isEnhanced)
        onCropImage(l, t, r, b)
    },
    onApplyQuadImageEdit: ((Int, Float, NormalizedCropQuad, VisionFilterMode) -> Unit)? = null,
    onApplyGalleryCropQuad: ((Int, Float, NormalizedCropQuad, VisionFilterMode) -> Unit)? = onApplyQuadImageEdit,
    onDismissGalleryCropQueue: () -> Unit = {},
    onRestoreOriginalImage: () -> Unit = {},
    onAnalyzeImage: (String) -> Unit,
    onApplyExtracted: (ExtractedMarksheet) -> Unit,
    onAnalyzeClassSheet: (clsHint: Int?, termHint: Int?, subKeyHint: String?, teacherNote: String, importScope: ClassSheetImportScope, sheetKindHint: ClassSheetKind?) -> Unit,
    onAnalyzeAutoSheet: (clsHint: Int?, termHint: Int?, subKeyHint: String?, teacherNote: String, importScope: ClassSheetImportScope, sheetKindHint: ClassSheetKind?) -> Unit = { c, t, s, note, scope, kind ->
        onAnalyzeClassSheet(c, t, s, note, scope, kind)
    },
    onLoadSampleClassPreview: (clsHint: Int?, termHint: Int?, subKeyHint: String?, importScope: ClassSheetImportScope, sheetKindHint: ClassSheetKind?) -> Unit,
    onUpdateClassSheetMeta: (cls: Int, term: Int, subKey: String) -> Unit,
    onUpdateClassSheetScope: (ClassSheetImportScope) -> Unit = {},
    onUpdateClassSheetKind: (ClassSheetKind) -> Unit = {},
    onUpdateClassSheetSharedWorkingDays: (Int, String) -> Unit = { _, _ -> },
    onUpdateClassSheetMonthWorkingDays: (Int, String) -> Unit = { _, _ -> },
    onToggleScannedRowSelected: (rowId: String) -> Unit,
    onSetAllScannedRowsSelected: (Boolean) -> Unit,
    onUpdateScannedRowField: (rowId: String, rollText: String?, name: String?, markEntry: Pair<String, String>?, verifyField: String?) -> Unit,
    onAddBlankScannedRow: () -> Unit,
    onRemoveScannedRow: (rowId: String) -> Unit,
    onMarkAllScannedIssuesVerified: () -> Unit,
    onDismissClassSheetPreview: () -> Unit,
    onSelectScannedGroup: (String) -> Unit = {},
    onHideSavedGroupPreview: () -> Unit = {},
    onCommitClassSheet: (alsoSyncToResultCard: Boolean) -> Unit
) {
    val context = LocalContext.current
    var chatInput by remember { mutableStateOf("") }
    var teacherNote by remember { mutableStateOf("") }
    var contextDropdownOpen by remember { mutableStateOf(false) }
    var askClearChat by remember { mutableStateOf(false) }
    var askClearImage by remember { mutableStateOf(false) }
    var pendingRemoveScannedRowId by remember { mutableStateOf<String?>(null) }
    var pendingRemoveModelId by remember { mutableStateOf<String?>(null) }
    var showModelPicker by remember { mutableStateOf(false) }

    // Scanner mode & selectors (auto-detect until scanned or manually overridden)
    var scanMode by remember { mutableStateOf("auto") } // "auto" | "class" | "single"
    var importScope by remember { mutableStateOf(ClassSheetImportScope.AUTO) }
    var sheetKindHint by remember { mutableStateOf<ClassSheetKind?>(null) } // null = অটো
    var clsHint by remember { mutableStateOf<Int?>(null) }
    var termHint by remember { mutableStateOf<Int?>(null) }
    var subKeyHint by remember { mutableStateOf<String?>(null) } // null = ছবির উপর থেকে স্বয়ংক্রিয়
    var autoFilledFromScan by remember { mutableStateOf(false) }

    val resetToAuto: () -> Unit = {
        scanMode = "auto"
        sheetKindHint = null
        clsHint = null
        termHint = null
        subKeyHint = null
        importScope = ClassSheetImportScope.AUTO
        autoFilledFromScan = false
    }

    var zoomDialogOpen by remember { mutableStateOf(false) }
    var cropDialogOpen by remember { mutableStateOf(false) }
    var showOnlyIssues by remember { mutableStateOf(false) }
    var previewEditMode by remember { mutableStateOf(false) }
    var scannerViewportTopPx by remember { mutableFloatStateOf(Float.NaN) }
    var inlineEditBtnBottomPx by remember { mutableFloatStateOf(0f) }
    var hasInlineEditBtnBounds by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    var askUnreviewedConfirm by remember { mutableStateOf(false) }
    var unreviewedPendingCount by remember { mutableStateOf(0) }
    var alsoSyncToResultCard by remember(
        state.classSheetResult == null,
        state.activeGroupKey,
        state.classSheetResult?.sheetKind,
        state.classSheetResult?.isSample
    ) { mutableStateOf(false) }

    LaunchedEffect(state.classSheetResult == null, state.activeGroupKey) {
        if (state.classSheetResult == null) {
            previewEditMode = false
            hasInlineEditBtnBounds = false
            focusManager.clearFocus()
        } else {
            previewEditMode = false
            hasInlineEditBtnBounds = false
        }
    }

    var zoomDialogGroupOnly by remember { mutableStateOf(false) }
    var showBatchCameraDialog by remember { mutableStateOf(false) }
    var activeConfigMenu by remember { mutableStateOf<ScannerConfigMenu?>(null) }
    val scanCompareState = rememberReviewPhotoCompareState()
    val hasScanPreview = state.classSheetResult != null || state.analysisResult != null
    val activeScannedGroup = remember(state.scannedGroups, state.activeGroupKey) {
        state.activeGroupKey?.let { gk -> state.scannedGroups.find { it.groupKey == gk } }
    }
    val activeGroupCompareQueue = remember(state.queuedPages, activeScannedGroup) {
        val queued = state.queuedPages
        if (queued.isEmpty()) {
            emptyList()
        } else {
            val pageIds = activeScannedGroup?.pageIds
            if (!pageIds.isNullOrEmpty()) {
                val byId = queued.associateBy { it.id }
                pageIds.mapNotNull { pid -> byId[pid] }
                    .ifEmpty { queued }
            } else {
                queued
            }
        }
    }
    LaunchedEffect(state.activeGroupKey) {
        val firstId = activeGroupCompareQueue.firstOrNull()?.id
        if (firstId != null) {
            scanCompareState.activePageId = firstId
        }
    }
    val scanComparePages = remember(activeGroupCompareQueue, state.queuedPages, state.filterMode, state.selectedImageBitmap) {
        val queued = activeGroupCompareQueue
        if (queued.isNotEmpty()) {
            queued.map { page ->
                val origNum = state.queuedPages.indexOfFirst { it.id == page.id }.let { if (it >= 0) it + 1 else 1 }
                FullScreenImagePage(
                    id = page.id,
                    title = "পাতা ${bn(origNum.toString())}",
                    subtitle = page.resolvedSource ?: if (page.detection.detectedCount > 0) "QR ✓" else state.filterMode.labelBn,
                    previewBitmap = page.thumbnail?.takeIf { !it.isRecycled },
                    versionKey = page.sourceCachePath to state.filterMode,
                    recycleOnDispose = true,
                    isConfirmedAdded = page.isConfirmedAdded,
                    confirmedNote = page.confirmedNote,
                    loader = {
                        runCatching {
                            val raw = MultiPageScanQueue.decodeCachedBitmap(page.sourceCachePath)
                                ?: return@runCatching null
                            val filtered = VisionImageOptimizer.buildFilteredBitmap(raw, state.filterMode, 2048)
                            if (filtered !== raw && !raw.isRecycled) raw.recycle()
                            filtered
                        }.getOrNull()
                    }
                )
            }
        } else {
            val singleBmp = state.selectedImageBitmap?.takeIf { !it.isRecycled }
            if (singleBmp != null) {
                listOf(
                    FullScreenImagePage(
                        id = "single_marksheet",
                        title = "মূল নম্বরপত্র ছবি",
                        subtitle = state.filterMode.labelBn,
                        previewBitmap = singleBmp,
                        versionKey = singleBmp to state.filterMode,
                        recycleOnDispose = false,
                        loader = { singleBmp.takeIf { !it.isRecycled } }
                    )
                )
            } else {
                emptyList()
            }
        }
    }

    LaunchedEffect(hasScanPreview) {
        if (hasScanPreview) {
            activeConfigMenu = null
        } else if (scanCompareState.isOpen) {
            scanCompareState.close()
        }
    }

    LaunchedEffect(state.selectedImageBitmap) {
        if (state.selectedImageBitmap != null &&
            !state.hasOriginalImageBackup &&
            state.detectedSheetQr == null &&
            state.classSheetResult == null &&
            state.analysisResult == null &&
            autoFilledFromScan
        ) {
            resetToAuto()
        }
    }

    LaunchedEffect(state.detectedSheetQr) {
        val qr = state.detectedSheetQr ?: return@LaunchedEffect
        scanMode = "class"
        clsHint = qr.cls.takeIf { it in 1..20 }
        termHint = qr.term.takeIf { it in 1..3 }
        subKeyHint = qr.subjectKey?.takeIf {
            it.isNotBlank() && it != BlankSheetCatalog.ALL_SUBJECTS_KEY
        }
        sheetKindHint = qr.sheetKind
        importScope = qr.importScope
        autoFilledFromScan = true
    }

    LaunchedEffect(state.classSheetResult) {
        val sheet = state.classSheetResult ?: return@LaunchedEffect
        scanMode = "class"
        sheetKindHint = sheet.sheetKind
        clsHint = sheet.cls.takeIf { it in 1..20 }
        termHint = if (sheet.sheetKind == ClassSheetKind.SINGLE_TERM_MARKS ||
            ((sheet.sheetKind == ClassSheetKind.MONTHLY_ATTENDANCE || sheet.sheetKind == ClassSheetKind.CUSTOM_FORM) && !sheet.hideTermInHeader)
        ) {
            sheet.term.takeIf { it in 1..3 }
        } else {
            null
        }
        subKeyHint = if (sheet.sheetKind == ClassSheetKind.ATTENDANCE_TRAITS ||
            sheet.sheetKind == ClassSheetKind.MONTHLY_ATTENDANCE ||
            sheet.sheetKind == ClassSheetKind.CUSTOM_FORM
        ) {
            null
        } else {
            sheet.subKey.takeIf { it.isNotBlank() }
        }
        importScope = sheet.scope
        autoFilledFromScan = true
    }

    LaunchedEffect(state.analysisResult) {
        val single = state.analysisResult ?: return@LaunchedEffect
        scanMode = "single"
        clsHint = single.student.cls?.takeIf { it in 1..20 }
        termHint = single.term.takeIf { it in 1..3 }
        subKeyHint = single.marks
            .mapNotNull { it.key.substringBefore('_').takeIf { k -> k.isNotBlank() } }
            .distinct()
            .singleOrNull()
        sheetKindHint = null
        importScope = ClassSheetImportScope.AUTO
        autoFilledFromScan = true
    }

    var pendingReviewGalleryUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    val galleryPickerScope = rememberCoroutineScope()
    val galleryController = rememberGalleryPickerLauncher(
        maxMultiple = MultiPageScanQueue.MAX_QUEUED_PAGES,
        allowMultiple = true
    ) { uris ->
        if (uris.isNotEmpty()) {
            val remainingSlots = (MultiPageScanQueue.MAX_QUEUED_PAGES - state.queuedPages.size)
                .coerceAtLeast(1)
            val existingReview = pendingReviewGalleryUris
            if (existingReview.isNotEmpty()) {
                pendingReviewGalleryUris = (existingReview + uris)
                    .distinct()
                    .take(remainingSlots)
            } else {
                val limitedUris = uris.distinct().take(remainingSlots)
                galleryPickerScope.launch {
                    val hasDuplicateConfirmed = withContext(Dispatchers.IO) {
                        val records = ConfirmedImageStore.getAllRecords(context)
                        if (records.isEmpty()) {
                            false
                        } else {
                            limitedUris.any { uri ->
                                val hash = ConfirmedImageStore.computeUriHash(context, uri)
                                hash != null && records.containsKey(hash)
                            }
                        }
                    }
                    if (hasDuplicateConfirmed) {
                        pendingReviewGalleryUris = limitedUris
                    } else {
                        onPickMarksheetUris(limitedUris)
                    }
                }
            }
        }
    }

    val launchManualScannerCamera: () -> Unit = {
        val remainingSlots = (MultiPageScanQueue.MAX_QUEUED_PAGES - state.queuedPages.size).coerceAtLeast(0)
        if (remainingSlots <= 0) {
            Toast.makeText(
                context,
                "সর্বোচ্চ ${bn(MultiPageScanQueue.MAX_QUEUED_PAGES.toString())}টি পাতা কিউ করা যাবে",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            showBatchCameraDialog = true
        }
    }

    val sortedStudents = remember(students) {
        students.sortedWith(compareBy({ it.cls }, { it.roll }))
    }
    val selectedStudent = sortedStudents.find { it.id == state.contextStudentId }

    val scannerScrollState = rememberScrollState()
    val scannerScrollScope = rememberCoroutineScope()
    val hapticFeedback = LocalHapticFeedback.current
    var scannerChromeVisible by remember { mutableStateOf(true) }

    val chatListState = rememberLazyListState()
    var chatChromeVisible by remember { mutableStateOf(true) }

    LaunchedEffect(state.activeTab, activeConfigMenu, showModelPicker, contextDropdownOpen) {
        if (activeConfigMenu != null || showModelPicker || contextDropdownOpen) {
            scannerChromeVisible = true
            chatChromeVisible = true
        } else if (state.activeTab == 0) {
            scannerChromeVisible = true
        } else {
            chatChromeVisible = true
        }
    }
    LaunchedEffect(scannerScrollState) {
        snapshotFlow { scannerScrollState.canScrollBackward }
            .collect { canScrollBack ->
                if (!canScrollBack) {
                    scannerChromeVisible = true
                }
            }
    }
    LaunchedEffect(chatListState) {
        snapshotFlow { chatListState.canScrollBackward }
            .collect { canScrollBack ->
                if (!canScrollBack) {
                    chatChromeVisible = true
                }
            }
    }
    val chatNestedScroll = remember(chatListState, activeConfigMenu, showModelPicker, contextDropdownOpen) {
        object : NestedScrollConnection {
            private var accumulatedDy = 0f

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (activeConfigMenu != null || showModelPicker || contextDropdownOpen) {
                    chatChromeVisible = true
                    accumulatedDy = 0f
                    return Offset.Zero
                }
                val dy = consumed.y
                if (dy == 0f) return Offset.Zero
                if ((dy < 0f && accumulatedDy > 0f) || (dy > 0f && accumulatedDy < 0f)) {
                    accumulatedDy = 0f
                }
                accumulatedDy += dy
                if (accumulatedDy < -18f && chatListState.canScrollBackward) {
                    chatChromeVisible = false
                    accumulatedDy = 0f
                } else if (accumulatedDy > 14f) {
                    chatChromeVisible = true
                    accumulatedDy = 0f
                }
                return Offset.Zero
            }
        }
    }
    val scannerNestedScroll = remember(scannerScrollState, activeConfigMenu, showModelPicker) {
        object : NestedScrollConnection {
            private var accumulatedDy = 0f

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (activeConfigMenu != null || showModelPicker) {
                    scannerChromeVisible = true
                    accumulatedDy = 0f
                    return Offset.Zero
                }
                val dy = consumed.y
                if (dy == 0f) return Offset.Zero
                if ((dy < 0f && accumulatedDy > 0f) || (dy > 0f && accumulatedDy < 0f)) {
                    accumulatedDy = 0f
                }
                accumulatedDy += dy
                if (accumulatedDy < -18f && scannerScrollState.canScrollBackward) {
                    scannerChromeVisible = false
                    accumulatedDy = 0f
                } else if (accumulatedDy > 14f) {
                    scannerChromeVisible = true
                    accumulatedDy = 0f
                }
                return Offset.Zero
            }
        }
    }

    val primaryModelId = orderedModels.firstOrNull()
    val primaryUsage = primaryModelId?.let { modelUsageById[it] }
    val primaryRpmUsed = primaryUsage?.rpmUsedLastMinute ?: 0
    val primaryRpmLimit = primaryModelId?.let {
        primaryUsage?.effectiveRpmLimit ?: GeminiQuotaTracker.defaultRpmLimitForModel(it)
    } ?: 0
    val totalDailyReq = modelUsageById.values.sumOf { it.dailyRequests }
    val totalDailyTokens = modelUsageById.values.sumOf { it.dailyTokens }
    val compactUsageLabel = remember(primaryRpmUsed, primaryRpmLimit, totalDailyReq, totalDailyTokens) {
        val tokStr = when {
            totalDailyTokens >= 1000 -> "${bn(String.format("%.1f", totalDailyTokens / 1000.0))}K"
            totalDailyTokens > 0 -> "${bn(totalDailyTokens.toString())}T"
            else -> null
        }
        when {
            tokStr != null -> "আজ ${bn(totalDailyReq.toString())} · $tokStr"
            primaryRpmLimit > 0 -> "${bn(primaryRpmUsed.toString())}/${bn(primaryRpmLimit.toString())} · আজ ${bn(totalDailyReq.toString())}"
            else -> "আজ ${bn(totalDailyReq.toString())}"
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(Modifier.widthIn(max = 920.dp).fillMaxSize()) {
            // Compact Top Header: API Key + Usage Pill (left) + Numeral Toggle (right) + Segmented Tabs (auto-hides on scroll down in both tabs)
            androidx.compose.animation.AnimatedVisibility(
                visible = if (state.activeTab == 0) chatChromeVisible else scannerChromeVisible,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val apiOk = isGeminiConfigured && orderedModels.isNotEmpty()
                        val apiBg = if (apiOk) TealSoft else AmberBg
                        val apiBorder = if (apiOk) TealPrimary.copy(alpha = 0.35f) else AmberBorder
                        val apiTextColor = if (apiOk) TealDark else AmberNotice
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Surface(
                                color = apiBg,
                                border = BorderStroke(1.dp, apiBorder),
                                shape = RoundedCornerShape(9.dp),
                                modifier = Modifier
                                    .clickable { showModelPicker = true }
                                    .testTag("ai_change_model_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Key,
                                        contentDescription = "API Key ও মডেল বিবরণ",
                                        tint = apiTextColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = when {
                                            !isGeminiConfigured -> "API Key দিন"
                                            orderedModels.isEmpty() -> "মডেল দিন"
                                            else -> "API Key"
                                        },
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = apiTextColor,
                                        maxLines = 1
                                    )
                                    if (apiOk) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(EmeraldGrade)
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowDropDown,
                                        contentDescription = null,
                                        tint = apiTextColor,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            if (apiOk) {
                                Surface(
                                    color = SlateSurfaceVariant,
                                    border = BorderStroke(1.dp, SlateOutline),
                                    shape = RoundedCornerShape(9.dp),
                                    modifier = Modifier
                                        .clickable { showModelPicker = true }
                                        .testTag("ai_top_usage_pill")
                                ) {
                                    Text(
                                        text = compactUsageLabel,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TealDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        // Bangla / English numeral setting toggle at the top
                        Surface(
                            color = SlateSurfaceVariant,
                            border = BorderStroke(1.dp, SlateOutline),
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier.testTag("ai_numeral_style_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                val isBn = state.numeralStyle == BlankNumeralStyle.BENGALI
                                Surface(
                                    color = if (isBn) TealPrimary else Color.Transparent,
                                    shape = RoundedCornerShape(7.dp),
                                    modifier = Modifier
                                        .clickable { onSetNumeralStyle(BlankNumeralStyle.BENGALI) }
                                        .testTag("ai_numeral_bengali_btn")
                                ) {
                                    Text(
                                        text = "বাংলা ১২৩",
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isBn) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isBn) Color.White else SlateText,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                                Surface(
                                    color = if (!isBn) TealPrimary else Color.Transparent,
                                    shape = RoundedCornerShape(7.dp),
                                    modifier = Modifier
                                        .clickable { onSetNumeralStyle(BlankNumeralStyle.ENGLISH) }
                                        .testTag("ai_numeral_english_btn")
                                ) {
                                    Text(
                                        text = "123",
                                        fontSize = 11.5.sp,
                                        fontWeight = if (!isBn) FontWeight.Bold else FontWeight.Medium,
                                        color = if (!isBn) Color.White else SlateText,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Compact Segmented Tab Bar
                Surface(
                    color = SlateSurfaceVariant,
                    border = BorderStroke(1.dp, SlateOutline),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val isChatTab = state.activeTab == 0
                        Surface(
                            color = if (isChatTab) TealPrimary else Color.Transparent,
                            shape = RoundedCornerShape(7.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSetActiveTab(0) }
                                .testTag("ai_tab_chat")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = if (isChatTab) Color.White else SlateMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    "শিক্ষক চ্যাট",
                                    fontSize = 12.sp,
                                    fontWeight = if (isChatTab) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isChatTab) Color.White else SlateText,
                                    maxLines = 1
                                )
                            }
                        }

                        val isScanTab = state.activeTab == 1
                        Surface(
                            color = if (isScanTab) TealPrimary else Color.Transparent,
                            shape = RoundedCornerShape(7.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSetActiveTab(1) }
                                .testTag("ai_tab_scanner")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.DocumentScanner,
                                    contentDescription = null,
                                    tint = if (isScanTab) Color.White else SlateMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    "নম্বরপত্র স্ক্যান",
                                    fontSize = 12.sp,
                                    fontWeight = if (isScanTab) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isScanTab) Color.White else SlateText,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
            }

            if (state.activeTab == 0) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !chatChromeVisible,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Surface(
                                color = TealSoft.copy(alpha = 0.85f),
                                border = BorderStroke(0.8.dp, TealPrimary.copy(alpha = 0.25f)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { chatChromeVisible = true }
                                    .testTag("ai_chat_show_chrome_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        "মেনু ও ট্যাব দেখান",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TealDark
                                    )
                                    Icon(
                                        Icons.Rounded.ArrowDropDown,
                                        contentDescription = "মেনু দেখান",
                                        tint = TealDark,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = chatChromeVisible,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    // Single Compact Controls Row: Context Student + Mode Toggle + Clear
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.weight(1f)) {
                            Surface(
                                color = if (selectedStudent != null) TealSoft else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (selectedStudent != null) TealPrimary.copy(alpha = 0.5f) else SlateOutline),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { contextDropdownOpen = true }
                                    .testTag("ai_context_student_btn")
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        selectedStudent?.let {
                                            "${classShortBn(it.cls)}·${bn(it.roll.toString())} ${it.name}"
                                        } ?: "প্রসঙ্গ: সাধারণ",
                                        fontSize = 11.5.sp,
                                        fontWeight = if (selectedStudent != null) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selectedStudent != null) TealDark else SlateText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        Icons.Rounded.ArrowDropDown,
                                        contentDescription = null,
                                        tint = SlateMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            DropdownMenu(expanded = contextDropdownOpen, onDismissRequest = { contextDropdownOpen = false }) {
                                val isNoneSel = state.contextStudentId == null
                                DropdownMenuItem(
                                    modifier = Modifier.background(if (isNoneSel) TealContainer else Color.Transparent),
                                    text = {
                                        Text(
                                            "সাধারণ / কোনো নির্দিষ্ট শিক্ষার্থী নয়",
                                            fontWeight = if (isNoneSel) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isNoneSel) TealDark else SlateText
                                        )
                                    },
                                    trailingIcon = if (isNoneSel) {
                                        { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealDark, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    onClick = { onSetContextStudent(null); contextDropdownOpen = false }
                                )
                                sortedStudents.forEach { s ->
                                    val isStuSel = state.contextStudentId == s.id
                                    DropdownMenuItem(
                                        modifier = Modifier.background(if (isStuSel) TealContainer else Color.Transparent),
                                        text = {
                                            Text(
                                                "${classNameBn(s.cls)} · রোল ${bn(s.roll.toString())} — ${s.name.ifBlank { "(নাম নেই)" }}",
                                                fontWeight = if (isStuSel) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isStuSel) TealDark else SlateText
                                            )
                                        },
                                        trailingIcon = if (isStuSel) {
                                            { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealDark, modifier = Modifier.size(16.dp)) }
                                        } else null,
                                        onClick = { onSetContextStudent(s.id); contextDropdownOpen = false }
                                    )
                                }
                            }
                        }

                        // Compact Mode Switcher
                        Surface(
                            color = SlateSurfaceVariant,
                            border = BorderStroke(1.dp, SlateOutline),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(Modifier.padding(2.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                val isGeneralMode = state.modelMode == AiModelMode.GENERAL
                                Surface(
                                    color = if (isGeneralMode) TealPrimary else Color.Transparent,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .clickable { onSetModelMode(AiModelMode.GENERAL) }
                                        .testTag("ai_mode_general")
                                ) {
                                    Text(
                                        "বিস্তারিত",
                                        fontSize = 10.5.sp,
                                        fontWeight = if (isGeneralMode) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isGeneralMode) Color.White else SlateText,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                                    )
                                }
                                val isFastMode = state.modelMode == AiModelMode.FAST
                                Surface(
                                    color = if (isFastMode) TealPrimary else Color.Transparent,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .clickable { onSetModelMode(AiModelMode.FAST) }
                                        .testTag("ai_mode_fast")
                                ) {
                                    Text(
                                        "দ্রুত",
                                        fontSize = 10.5.sp,
                                        fontWeight = if (isFastMode) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isFastMode) Color.White else SlateText,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        // Compact Clear Chat Action
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, SlateOutline),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .clickable {
                                    if (state.chatMessages.size > 1) {
                                        askClearChat = true
                                    } else {
                                        onClearChat()
                                    }
                                }
                                .testTag("ai_clear_chat_btn")
                        ) {
                            Row(
                                Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = "নতুন চ্যাট", tint = SlateMuted, modifier = Modifier.size(14.dp))
                                Text("নতুন", fontSize = 10.5.sp, color = SlateText, fontWeight = FontWeight.Medium)
                            }
                        }
                    }

                    // Slim Quick Prompts Row
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        listOf(
                            "সকল শ্রেণির ফলাফল ও পাসের হার বার চার্ট এবং ছকে দেখাও" to "ফলাফল ও চার্ট",
                            "মাসিক হাজিরার তুলনা লাইন চার্ট ও ছকে দেখাও" to "হাজিরার ধারা",
                            "শিশু জরিপের সারসংক্ষেপ ডোনাট চার্টে দেখাও" to "শিশু জরিপ",
                            "হিসাব খাতার আয়, ব্যয় ও জের ছক ও বার চার্টে দেখাও" to "হিসাব খাতা",
                            "অনুত্তীর্ণ ও দুর্বল শিক্ষার্থীদের তালিকা দাও" to "দুর্বল তালিকা",
                            "চলে যাওয়া শিক্ষার্থীদের আর্কাইভ সারসংক্ষেপ দাও" to "আর্কাইভ"
                        ).forEachIndexed { idx, (prompt, shortLabel) ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, SlateOutline),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { onSendChat(prompt) }
                                    .testTag("ai_quick_prompt_$idx")
                            ) {
                                Text(
                                    shortLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TealDark,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                        }
                    }

                    LazyColumn(
                        state = chatListState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .nestedScroll(chatNestedScroll),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(state.chatMessages, key = { it.id }) { msg ->
                            val isBot = !msg.isUser
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    color = if (msg.isUser) TealPrimary else MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(12.dp),
                                    border = if (isBot) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                                    modifier = Modifier.widthIn(max = if (isBot && msg.structured?.hasRichVisuals == true) 620.dp else 560.dp)
                                ) {
                                    Column(
                                        Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (isBot && !msg.modelLabel.isNullOrBlank()) {
                                            Text(
                                                msg.modelLabel,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TealPrimary
                                            )
                                        }
                                        val structured = msg.structured
                                        if (isBot && structured != null) {
                                            AiStructuredAnswerView(
                                                structured = structured,
                                                onFollowUpClick = onSendChat,
                                                onCopyText = { data ->
                                                    AiReportExporter.copyToClipboard(context, data, settings.school)
                                                    Toast.makeText(context, "রিপোর্ট কপি হয়েছে", Toast.LENGTH_SHORT).show()
                                                },
                                                onShareText = { data ->
                                                    runCatching { AiReportExporter.shareText(context, data, settings.school) }
                                                        .onFailure { Toast.makeText(context, "শেয়ার করা যায়নি", Toast.LENGTH_SHORT).show() }
                                                },
                                                onExportCsv = { data ->
                                                    runCatching { AiReportExporter.shareCsv(context, data, settings.school) }
                                                        .onFailure { Toast.makeText(context, "CSV তৈরি করা যায়নি: ${it.message}", Toast.LENGTH_SHORT).show() }
                                                },
                                                onExportPdf = { data ->
                                                    runCatching { AiReportExporter.exportAndSharePdf(context, data, settings) }
                                                        .onFailure { Toast.makeText(context, "PDF তৈরি করা যায়নি: ${it.message}", Toast.LENGTH_SHORT).show() }
                                                }
                                            )
                                        } else {
                                            Text(
                                                msg.text,
                                                fontSize = 12.5.sp,
                                                lineHeight = 18.sp,
                                                color = if (msg.isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (state.chatLoading) {
                            item {
                                Surface(
                                    color = TealPrimary.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(0.8.dp, TealPrimary.copy(alpha = 0.25f))
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = TealPrimary)
                                        Text(
                                            state.chatStageText ?: "উত্তর তৈরি হচ্ছে...",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = TealDark
                                        )
                                    }
                                }
                            }
                        }
                    }

                    state.chatError?.let { err ->
                        Surface(
                            color = RoseBg,
                            border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(7.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(err, color = RoseDanger, fontSize = 11.5.sp, lineHeight = 15.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(
                                        onClick = { showModelPicker = true },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                        modifier = Modifier.testTag("ai_chat_err_settings_btn")
                                    ) {
                                        Text("মডেল পরিবর্তন করুন", fontSize = 11.sp)
                                    }
                                    if (!isGeminiConfigured) {
                                        TextButton(
                                            onClick = onOpenAiSettings,
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                        ) {
                                            Text("API Key দিন", fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = chatInput,
                            onValueChange = { chatInput = it },
                            placeholder = { Text("আপনার প্রশ্ন লিখুন...", fontSize = 12.5.sp) },
                            maxLines = 3,
                            textStyle = TextStyle(fontSize = 13.sp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).testTag("ai_chat_input")
                        )
                        Button(
                            onClick = {
                                val text = chatInput
                                chatInput = ""
                                onSendChat(text)
                            },
                            enabled = chatInput.isNotBlank() && !state.chatLoading,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 13.dp, vertical = 12.dp),
                            modifier = Modifier.testTag("ai_chat_send_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "পাঠান", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            } else {
                val showCompareToggle = hasScanPreview && scanComparePages.isNotEmpty()
                val hasScanResult = state.classSheetResult != null || state.analysisResult != null
                val totalQueuedCount = state.queuedPages.size
                val scannedDoneCount = state.queuedPages.count { it.status == QueuedPageStatus.DONE }
                val failedQueuedCount = state.queuedPages.count { it.status == QueuedPageStatus.FAILED }
                val isAnyScanRunning = state.multiScanProgress.isRunning || state.analyzingImage ||
                    state.queuedPages.any { it.status == QueuedPageStatus.SCANNING }
                var setupCardExpanded by remember { mutableStateOf(!hasScanResult) }
                var hadResult by remember { mutableStateOf(hasScanResult) }
                var wasAnalyzing by remember { mutableStateOf(isAnyScanRunning) }

                LaunchedEffect(hasScanResult, isAnyScanRunning) {
                    if (!hasScanResult) {
                        setupCardExpanded = true
                    } else if (!isAnyScanRunning && (wasAnalyzing || !hadResult)) {
                        setupCardExpanded = false
                    }
                    hadResult = hasScanResult
                    wasAnalyzing = isAnyScanRunning
                }

                val showScrollNavButtons by remember {
                    derivedStateOf { scannerScrollState.maxValue > 0 }
                }
                val canScrollUp by remember {
                    derivedStateOf { scannerScrollState.canScrollBackward }
                }
                val canScrollDown by remember {
                    derivedStateOf { scannerScrollState.canScrollForward }
                }
                val scrollNavVisible = showScrollNavButtons && (scannerChromeVisible || !canScrollDown)

                BackHandler(enabled = showCompareToggle && scanCompareState.isOpen) {
                    scanCompareState.close()
                }
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .nestedScroll(scannerNestedScroll)
                ) {
                    val dockedPanelHeight = (maxHeight * 0.42f).coerceIn(170.dp, 340.dp)

                    Column(modifier = Modifier.fillMaxSize()) {
                        if (showCompareToggle) {
                            ReviewPhotoCompareDockedPanel(
                                pages = scanComparePages,
                                state = scanCompareState,
                                panelHeight = dockedPanelHeight,
                                preferredActivePageId = activeGroupCompareQueue.firstOrNull()?.id ?: state.activePageId,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                onActivePageChanged = { pageId, _ ->
                                    if (state.queuedPages.isNotEmpty() && pageId != state.activePageId) {
                                        onFocusQueuedPage(pageId)
                                    }
                                },
                                onOpenFullScreen = { pageId ->
                                    if (state.queuedPages.isNotEmpty() && pageId != state.activePageId) {
                                        onFocusQueuedPage(pageId)
                                    }
                                    zoomDialogGroupOnly = true
                                    zoomDialogOpen = true
                                },
                                testTagPrefix = "scanner_photo_compare"
                            )
                        }

                        if (hasScanResult) {
                            ScannerSetupCollapseToggleBar(
                                expanded = setupCardExpanded,
                                totalPages = totalQueuedCount,
                                scannedPages = scannedDoneCount,
                                failedPages = failedQueuedCount,
                                isScanning = isAnyScanRunning,
                                onToggle = { setupCardExpanded = !setupCardExpanded },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }

                        val showFloatingEditButton = state.classSheetResult != null &&
                            !scannerViewportTopPx.isNaN() &&
                            hasInlineEditBtnBounds &&
                            scannerScrollState.canScrollBackward &&
                            inlineEditBtnBottomPx <= scannerViewportTopPx + 6f

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .onGloballyPositioned { coords ->
                                    scannerViewportTopPx = coords.positionInRoot().y
                                }
                        ) {
                        // Compact Top-Menu Scanner Tab (Single menu row -> tap to open only that menu)
                        Column(
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(scannerScrollState)
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                    val preparedStatsInfo = state.preparedImageStats?.let { st ->
                        val kb = ((st.byteSize + 512) / 1024).coerceAtLeast(1)
                        val autoNote = if (state.autoCleanedActive) " · অটো-সোজা/ক্রপ" else ""
                        val label = "প্রস্তুত: ${st.width}×${st.height}px · ~${bn(kb.toString())} KB · ${state.filterMode.labelBn}$autoNote"
                        label to (kb <= 650)
                    }

                    val triggerScan: () -> Unit = {
                        showOnlyIssues = false
                        previewEditMode = false
                        when (scanMode) {
                            "auto" -> onAnalyzeAutoSheet(clsHint, termHint, subKeyHint, teacherNote, importScope, sheetKindHint)
                            "class" -> onAnalyzeClassSheet(clsHint, termHint, subKeyHint, teacherNote, importScope, sheetKindHint)
                            else -> onAnalyzeImage(teacherNote)
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = !hasScanResult || setupCardExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ScannerConfigMenuBar(
                        activeMenu = activeConfigMenu,
                        onToggleMenu = { activeConfigMenu = it },
                        scanMode = scanMode,
                        canManageStudents = permissions.canManageStudents,
                        importScope = importScope,
                        sheetKindHint = sheetKindHint,
                        clsHint = clsHint,
                        termHint = termHint,
                        subKeyHint = subKeyHint,
                        teacherNote = teacherNote,
                        permissions = permissions,
                        autoDetectedActive = autoFilledFromScan,
                        onResetToAuto = resetToAuto,
                        onChangeScanMode = {
                            scanMode = it
                            autoFilledFromScan = false
                        },
                        onOpenCsvImport = onOpenCsvImport,
                        onChangeScope = {
                            importScope = it
                            autoFilledFromScan = false
                        },
                        onChangeSheetKind = {
                            sheetKindHint = it
                            autoFilledFromScan = false
                        },
                        onChangeCls = { newCls ->
                            clsHint = newCls
                            autoFilledFromScan = false
                            if (newCls != null && subKeyHint != null) {
                                val validKeys = subjectsFor(newCls, RELIGIONS.first()).map { it.key }
                                if (subKeyHint !in validKeys) subKeyHint = null
                            }
                        },
                        onChangeTerm = {
                            termHint = it
                            autoFilledFromScan = false
                        },
                        onChangeSub = {
                            subKeyHint = it
                            autoFilledFromScan = false
                        },
                        onChangeTeacherNote = { teacherNote = it }
                    )

                    ScannerPhotoAndActionCard(
                        scanMode = scanMode,
                        selectedImageBitmap = state.selectedImageBitmap,
                        detectedSheetQr = state.detectedSheetQr,
                        sheetDetectionSource = state.sheetDetectionSource,
                        sheetDetection = state.sheetDetection,
                        resolvedTemplateMeta = state.resolvedTemplateMeta,
                        resolvedTemplateSource = state.resolvedTemplateSource,
                        resolvingSheetTemplate = state.resolvingSheetTemplate,
                        documentEnhance = state.documentEnhance,
                        filterMode = state.filterMode,
                        canRestoreOriginal = state.hasOriginalImageBackup,
                        autoCleanedActive = state.autoCleanedActive,
                        scanDelaySec = scanDelaySec,
                        preparedStatsLabel = preparedStatsInfo?.first,
                        preparedStatsGood = preparedStatsInfo?.second == true,
                        loadingImage = state.loadingImage,
                        loadingStepBn = state.loadingStepBn,
                        analyzingImage = state.analyzingImage,
                        queuedPages = state.queuedPages,
                        activePageId = state.activePageId,
                        multiScanProgress = state.multiScanProgress,
                        onLaunchCamera = {
                            activeConfigMenu = null
                            launchManualScannerCamera()
                        },
                        onLaunchGallery = {
                            activeConfigMenu = null
                            galleryController.launchPhotoPicker()
                        },
                        onFocusPage = onFocusQueuedPage,
                        onOpenZoomPage = { pageId ->
                            if (pageId != state.activePageId) {
                                onFocusQueuedPage(pageId)
                            }
                            zoomDialogGroupOnly = false
                            zoomDialogOpen = true
                        },
                        onToggleConfirmedPage = onTogglePageConfirmed,
                        onRemovePage = onRemoveQueuedPage,
                        onCancelQueue = onCancelScanQueue,
                        onAskClearImage = {
                            if (state.classSheetResult != null || state.analysisResult != null) {
                                askClearImage = true
                            } else {
                                resetToAuto()
                                onClearImage()
                            }
                        },
                        onOpenZoom = {
                            zoomDialogGroupOnly = false
                            zoomDialogOpen = true
                        },
                        onOpenCrop = { cropDialogOpen = true },
                        onRotateImage = onRotateImage,
                        onToggleDocumentEnhance = onToggleDocumentEnhance,
                        onSelectFilterMode = onSelectFilterMode,
                        onRestoreOriginal = onRestoreOriginalImage,
                        onOpenDelaySettings = { showModelPicker = true },
                        onScan = {
                            activeConfigMenu = null
                            triggerScan()
                        },
                        onLoadSample = {
                            activeConfigMenu = null
                            showOnlyIssues = false
                            previewEditMode = false
                            onLoadSampleClassPreview(clsHint, termHint, subKeyHint, importScope, sheetKindHint)
                        }
                    )
                        }
                    }

                state.analysisError?.let { err ->
                    Surface(
                        color = RoseBg,
                        border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(16.dp))
                                Text(err, color = RoseDanger, fontSize = 11.5.sp, lineHeight = 16.sp)
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                if (state.selectedImageBitmap?.isRecycled == false && !state.analyzingImage) {
                                    OutlinedButton(
                                        onClick = {
                                            showOnlyIssues = false
                                            triggerScan()
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 3.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.testTag("ai_scan_retry_btn")
                                    ) {
                                        Text("আবার চেষ্টা করুন", fontSize = 11.sp)
                                    }
                                }
                                TextButton(
                                    onClick = { showModelPicker = true },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.testTag("ai_scan_err_settings_btn")
                                ) {
                                    Text("মডেল পরিবর্তন করুন", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                    // Multi-group switcher & tap-to-restore bar for saved groups
                    val hasSavedGroups = state.scannedGroups.any { it.isSaved }
                    if (state.scannedGroups.size > 1 || hasSavedGroups) {
                        ScannedGroupSwitcherBar(
                            groups = state.scannedGroups,
                            activeGroupKey = state.activeGroupKey,
                            hasActivePreview = state.classSheetResult != null,
                            onSelectGroup = { key ->
                                showOnlyIssues = false
                                previewEditMode = false
                                focusManager.clearFocus()
                                onSelectScannedGroup(key)
                            },
                            onHideSavedGroupPreview = {
                                previewEditMode = false
                                focusManager.clearFocus()
                                onHideSavedGroupPreview()
                            }
                        )
                    }

                    // Class Sheet Interactive Preview & Manual Correction
                    state.classSheetResult?.let { sheet ->
                        ClassSheetPreviewSection(
                            sheet = sheet,
                            existingStudents = students,
                            savedCustomForms = savedCustomForms,
                            permissions = permissions,
                            saving = state.savingClassSheet,
                            numeralStyle = state.numeralStyle,
                            onlyImportNewCells = state.onlyImportNewCells,
                            onToggleOnlyImportNewCells = onSetOnlyImportNewCells,
                            showOnlyIssues = showOnlyIssues,
                            editMode = previewEditMode,
                            onToggleEditMode = {
                                val next = !previewEditMode
                                previewEditMode = next
                                if (!next) focusManager.clearFocus()
                            },
                            onInlineEditButtonBottomChanged = { bottomPx ->
                                inlineEditBtnBottomPx = bottomPx
                                hasInlineEditBtnBounds = true
                            },
                            alsoSyncToResultCard = alsoSyncToResultCard,
                            onToggleAlsoSyncToResultCard = { alsoSyncToResultCard = it },
                            onToggleShowOnlyIssues = { showOnlyIssues = !showOnlyIssues },
                            onUpdateMeta = onUpdateClassSheetMeta,
                            onUpdateScope = onUpdateClassSheetScope,
                            onUpdateSheetKind = onUpdateClassSheetKind,
                            onUpdateSharedWorkingDays = onUpdateClassSheetSharedWorkingDays,
                            onUpdateMonthWorkingDays = onUpdateClassSheetMonthWorkingDays,
                            onToggleRowSelected = onToggleScannedRowSelected,
                            onSetAllSelected = onSetAllScannedRowsSelected,
                            onUpdateRowField = onUpdateScannedRowField,
                            onAddBlankRow = onAddBlankScannedRow,
                            onRemoveRow = { rowId -> pendingRemoveScannedRowId = rowId },
                            onMarkAllVerified = onMarkAllScannedIssuesVerified,
                            onDismissPreview = onDismissClassSheetPreview,
                            onRequestCommit = { unreviewed ->
                                if (unreviewed > 0) {
                                    unreviewedPendingCount = unreviewed
                                    askUnreviewedConfirm = true
                                } else {
                                    onCommitClassSheet(alsoSyncToResultCard)
                                }
                            }
                        )
                    }

                    // Single-Student Extracted Preview
                    state.analysisResult?.let { ext ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = TealSoft),
                            border = BorderStroke(1.dp, TealContainer),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                                    Text("শনাক্তকৃত তথ্য (প্রিভিউ)", fontWeight = FontWeight.Bold, color = TealDark)
                                }
                                Text(ext.summary, fontSize = 12.5.sp)

                                if (ext.uncertainNotes.isNotEmpty()) {
                                    Surface(
                                        color = AmberBg,
                                        border = BorderStroke(1.dp, AmberBorder),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text("অস্পষ্ট / যাচাইযোগ্য নোট:", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = AmberNotice)
                                            ext.uncertainNotes.forEach { note ->
                                                Text("• $note", fontSize = 11.5.sp, color = SlateText)
                                            }
                                        }
                                    }
                                }

                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, SlateOutline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            "শিক্ষার্থী: ${ext.student.name ?: "অজানা"} · শ্রেণি: ${ext.student.cls?.let { classNameBn(it) } ?: "—"} · রোল: ${ext.student.roll?.let { bn(it.toString()) } ?: "—"}",
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            "প্রান্তিক: ${termOrdinalBn(ext.term)} · নম্বর পাওয়া গেছে: ${bn(ext.marks.size.toString())}টি",
                                            fontSize = 12.sp,
                                            color = SlateMuted
                                        )
                                        ext.marks.forEach { item ->
                                            Text("• ${item.subjectLabel}: ${bn(fmtExactEn(item.value))}", fontSize = 12.sp)
                                        }
                                        ext.attendanceAndTraits.remark?.let { r ->
                                            Text("মতামত: $r", fontSize = 12.sp, color = SlateMuted)
                                        }
                                    }
                                }

                                Button(
                                    onClick = { onApplyExtracted(ext) },
                                    modifier = Modifier.fillMaxWidth().testTag("ai_apply_extracted_btn"),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(" তালিকায় যুক্ত / হালনাগাদ করুন", fontSize = 12.sp)
                                }
                            }
                        }
                    }

                            if (showCompareToggle || showScrollNavButtons) {
                                Spacer(Modifier.height(if (showCompareToggle) 72.dp else 56.dp))
                            }
                        }

                            androidx.compose.animation.AnimatedVisibility(
                                visible = showFloatingEditButton,
                                enter = fadeIn() + scaleIn(initialScale = 0.9f),
                                exit = fadeOut() + scaleOut(targetScale = 0.9f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .zIndex(21f)
                                    .padding(top = 8.dp, end = 10.dp)
                            ) {
                                CompactEditModeButton(
                                    editMode = previewEditMode,
                                    onToggle = {
                                        val next = !previewEditMode
                                        previewEditMode = next
                                        if (!next) focusManager.clearFocus()
                                    },
                                    shadowElevation = 6.dp,
                                    containerAlpha = 0.94f,
                                    testTag = "scanner_floating_edit_btn"
                                )
                            }
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = scrollNavVisible,
                        enter = fadeIn() + scaleIn(initialScale = 0.88f),
                        exit = fadeOut() + scaleOut(targetScale = 0.88f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .zIndex(19f)
                            .padding(end = 10.dp, bottom = if (showCompareToggle) 66.dp else 12.dp)
                    ) {
                        ScannerScrollNavPill(
                            canScrollUp = canScrollUp,
                            canScrollDown = canScrollDown,
                            onStepUp = {
                                val step = (scannerScrollState.viewportSize * 0.65f).roundToInt().coerceAtLeast(360)
                                val target = (scannerScrollState.value - step).coerceAtLeast(0)
                                scannerScrollScope.launch { scannerScrollState.animateScrollTo(target) }
                            },
                            onJumpTop = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                scannerScrollScope.launch { scannerScrollState.animateScrollTo(0) }
                            },
                            onStepDown = {
                                val step = (scannerScrollState.viewportSize * 0.65f).roundToInt().coerceAtLeast(360)
                                val target = (scannerScrollState.value + step).coerceAtMost(scannerScrollState.maxValue)
                                scannerScrollScope.launch { scannerScrollState.animateScrollTo(target) }
                            },
                            onJumpBottom = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                scannerScrollScope.launch { scannerScrollState.animateScrollTo(scannerScrollState.maxValue) }
                            }
                        )
                    }

                    if (showCompareToggle) {
                        ReviewPhotoCompareFloatingButton(
                            isOpen = scanCompareState.isOpen,
                            photoCount = scanComparePages.size,
                            onClick = {
                                if (!scanCompareState.isOpen) {
                                    val firstId = scanComparePages.firstOrNull()?.id
                                    if (firstId != null) {
                                        scanCompareState.activePageId = firstId
                                        if (state.queuedPages.isNotEmpty() && firstId != state.activePageId) {
                                            onFocusQueuedPage(firstId)
                                        }
                                    }
                                }
                                scanCompareState.toggle()
                            },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .zIndex(20f)
                                .padding(end = 10.dp, bottom = 10.dp),
                            testTag = "scanner_photo_compare_fab"
                        )
                    }
                }
            }
        }
    }

    if (zoomDialogOpen && (state.queuedPages.isNotEmpty() || state.selectedImageBitmap?.isRecycled == false)) {
        val queued = if (zoomDialogGroupOnly && activeGroupCompareQueue.isNotEmpty()) {
            activeGroupCompareQueue
        } else {
            state.queuedPages
        }
        val pagerPages = remember(queued, state.queuedPages, state.activePageId, state.selectedImageBitmap, state.filterMode) {
            if (queued.isNotEmpty()) {
                queued.map { page ->
                    val origNum = state.queuedPages.indexOfFirst { it.id == page.id }.let { if (it >= 0) it + 1 else 1 }
                    val isActive = page.id == state.activePageId
                    val activeBmp = if (isActive) state.selectedImageBitmap?.takeIf { !it.isRecycled } else null
                    FullScreenImagePage(
                        id = page.id,
                        title = "পাতা ${bn(origNum.toString())}",
                        subtitle = page.resolvedSource ?: if (page.detection.detectedCount > 0) "QR ✓" else state.filterMode.labelBn,
                        previewBitmap = activeBmp ?: page.thumbnail?.takeIf { !it.isRecycled },
                        versionKey = page.sourceCachePath to state.filterMode,
                        recycleOnDispose = true,
                        isConfirmedAdded = page.isConfirmedAdded,
                        confirmedNote = page.confirmedNote,
                        loader = {
                            runCatching {
                                val raw = MultiPageScanQueue.decodeCachedBitmap(page.sourceCachePath)
                                    ?: return@runCatching null
                                val filtered = VisionImageOptimizer.buildFilteredBitmap(raw, state.filterMode, 2048)
                                if (filtered !== raw && !raw.isRecycled) raw.recycle()
                                filtered
                            }.getOrNull()
                        }
                    )
                }
            } else {
                val singleBmp = state.selectedImageBitmap?.takeIf { !it.isRecycled }
                if (singleBmp != null) {
                    listOf(
                        FullScreenImagePage(
                            id = "single_marksheet",
                            title = "মূল নম্বরপত্র ছবি",
                            subtitle = state.filterMode.labelBn,
                            previewBitmap = singleBmp,
                            versionKey = state.filterMode,
                            recycleOnDispose = false,
                            loader = { singleBmp.takeIf { !it.isRecycled } }
                        )
                    )
                } else emptyList()
            }
        }
        if (pagerPages.isNotEmpty()) {
            val targetZoomPageId = if (zoomDialogGroupOnly) {
                scanCompareState.activePageId ?: state.activePageId
            } else {
                state.activePageId
            }
            val initialIdx = if (queued.isNotEmpty()) {
                queued.indexOfFirst { it.id == targetZoomPageId }.coerceAtLeast(0)
            } else 0
            FullScreenImagePagerDialog(
                pages = pagerPages,
                initialPageIndex = initialIdx,
                onPageSettled = { pageId, _ ->
                    if (queued.isNotEmpty() && pageId != state.activePageId) {
                        onFocusQueuedPage(pageId)
                    }
                },
                onRotatePage = { pageId ->
                    if (queued.isNotEmpty() && pageId != state.activePageId) {
                        onFocusQueuedPage(pageId)
                    }
                    onRotateImage()
                },
                onOpenCropPage = { pageId ->
                    zoomDialogOpen = false
                    if (queued.isNotEmpty() && pageId != state.activePageId) {
                        onFocusQueuedPage(pageId)
                    }
                    cropDialogOpen = true
                },
                onToggleConfirmPage = if (queued.isNotEmpty()) onTogglePageConfirmed else null,
                onDismiss = { zoomDialogOpen = false }
            )
        }
    }

    if (pendingReviewGalleryUris.isNotEmpty()) {
        val remainingSlots = (MultiPageScanQueue.MAX_QUEUED_PAGES - state.queuedPages.size).coerceAtLeast(1)
        PreAddImageReviewDialog(
            uris = pendingReviewGalleryUris,
            maxSelectable = remainingSlots,
            onPickMore = if (pendingReviewGalleryUris.size < remainingSlots) {
                { galleryController.launchPhotoPicker() }
            } else null,
            onConfirmAdd = { chosenUris ->
                pendingReviewGalleryUris = emptyList()
                if (chosenUris.isNotEmpty()) {
                    onPickMarksheetUris(chosenUris)
                }
            },
            onDismiss = { pendingReviewGalleryUris = emptyList() }
        )
    }

    if (showBatchCameraDialog) {
        val maxPhotos = (MultiPageScanQueue.MAX_QUEUED_PAGES - state.queuedPages.size).coerceAtLeast(1)
        BatchDocumentCameraDialog(
            maxPhotos = maxPhotos,
            initialMode = if (state.queuedPages.isNotEmpty() && maxPhotos > 1) {
                CameraCaptureMode.BATCH
            } else {
                CameraCaptureMode.SINGLE
            },
            onPhotosCaptured = { capturedUris ->
                showBatchCameraDialog = false
                if (capturedUris.isNotEmpty()) {
                    onPickMarksheetUris(capturedUris)
                }
            },
            onDismiss = { showBatchCameraDialog = false }
        )
    }

    val activeGalleryCropId = state.activePageId?.takeIf { it in state.pendingGalleryCropPageIds }
    val galleryCropBmp = if (activeGalleryCropId != null && !state.loadingImage) {
        state.originalCropBitmap?.takeIf { !it.isRecycled }
            ?: state.cropSourceBitmap?.takeIf { !it.isRecycled }
            ?: state.selectedImageBitmap?.takeIf { !it.isRecycled }
    } else null
    if (activeGalleryCropId != null && galleryCropBmp != null) {
        val galleryTotal = state.queuedPages.size.coerceAtLeast(state.pendingGalleryCropPageIds.size)
        val galleryDoneIndex = state.queuedPages.indexOfFirst { it.id == activeGalleryCropId }.let { idx ->
            if (idx >= 0) idx + 1 else 1
        }
        val galleryTitle = if (state.pendingGalleryCropPageIds.size > 1 || galleryTotal > 1) {
            "ছবি ক্রপ ও সোজা (${bn(galleryDoneIndex.toString())}/${bn(galleryTotal.toString())})"
        } else {
            "ছবি ক্রপ ও সোজা (৪-কোণা মিলিয়ে নিন)"
        }
        androidx.compose.runtime.key(activeGalleryCropId) {
            ImageCropDialog(
                bitmap = galleryCropBmp,
                canRestoreOriginal = false,
                initialFilterMode = state.filterMode,
                autoDetectOnOpen = true,
                titleOverride = galleryTitle,
                onRotate90 = onRotateImage,
                onRestoreOriginal = onRestoreOriginalImage,
                onApplyFullEdit = { rot90, deg, l, t, r, b, nextMode ->
                    onApplyFullImageEdit(rot90, deg, l, t, r, b, nextMode)
                },
                onApplyQuadEdit = (onApplyGalleryCropQuad ?: onApplyQuadImageEdit)?.let { quadCallback ->
                    { rot90, deg, quad, nextMode ->
                        quadCallback(rot90, deg, quad, nextMode)
                    }
                },
                onDismiss = onDismissGalleryCropQueue
            )
        }
    } else {
        val cropBmp = state.cropSourceBitmap?.takeIf { !it.isRecycled }
            ?: state.selectedImageBitmap?.takeIf { !it.isRecycled }
        if (cropDialogOpen && cropBmp != null) {
            androidx.compose.runtime.key(state.activePageId, cropBmp) {
                ImageCropDialog(
                    bitmap = cropBmp,
                    canRestoreOriginal = state.hasOriginalImageBackup,
                    initialFilterMode = state.filterMode,
                    onRotate90 = onRotateImage,
                    onRestoreOriginal = onRestoreOriginalImage,
                    onApplyFullEdit = { rot90, deg, l, t, r, b, nextMode ->
                        cropDialogOpen = false
                        onApplyFullImageEdit(rot90, deg, l, t, r, b, nextMode)
                    },
                    onApplyQuadEdit = onApplyQuadImageEdit?.let { quadCallback ->
                        { rot90, deg, quad, nextMode ->
                            cropDialogOpen = false
                            quadCallback(rot90, deg, quad, nextMode)
                        }
                    },
                    onDismiss = { cropDialogOpen = false }
                )
            }
        }
    }

    if (askUnreviewedConfirm) {
        AlertDialog(
            onDismissRequest = { askUnreviewedConfirm = false },
            title = { Text("অস্পষ্ট ঘর এখনো যাচাই করা হয়নি", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Text(
                    "এখনো ${bn(unreviewedPendingCount.toString())}টি অস্পষ্ট বা হিসাব-অমিল ঘর ম্যানুয়ালি যাচাই করা হয়নি। আগে দেখে ঠিক করবেন, নাকি বর্তমান মানসহ সংরক্ষণ করবেন?",
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        askUnreviewedConfirm = false
                        onCommitClassSheet(alsoSyncToResultCard)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                ) { Text("তবুও সংরক্ষণ করুন") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = {
                        askUnreviewedConfirm = false
                        showOnlyIssues = true
                    }) { Text("অস্পষ্টগুলো দেখুন") }
                    TextButton(onClick = { askUnreviewedConfirm = false }) { Text("বাতিল") }
                }
            }
        )
    }

    if (askClearChat) {
        BiometricDeleteConfirmDialog(
            title = "চ্যাট কথোপকথন মুছবেন?",
            description = "বর্তমান চ্যাট ইতিহাস মুছে নতুন কথোপকথন শুরু করা হবে।",
            warningDescription = "চ্যাট ইতিহাস মুছে ফেলতে আপনার ফিঙ্গারপ্রিন্ট অনুমতি দিন।",
            confirmActionLabel = "ফিঙ্গারপ্রিন্ট অনুমতি দিয়ে মুছুন",
            confirmButtonTestTag = "ai_confirm_clear_chat_btn",
            onDismiss = { askClearChat = false },
            onConfirmedDelete = onClearChat
        )
    }

    if (showModelPicker) {
        AiModelPickerDialog(
            orderedModels = orderedModels,
            isGeminiConfigured = isGeminiConfigured,
            availableModels = availableModels,
            customModels = customModels,
            newModelIds = newModelIds,
            refreshingModels = refreshingModels,
            modelsError = modelsError,
            modelUsageById = modelUsageById,
            scanDelaySec = scanDelaySec,
            onSetScanDelaySec = onSetScanDelaySec,
            onSetModelRpmLimit = onSetModelRpmLimit,
            onToggleOrderedModel = onToggleOrderedModel,
            onRefreshModels = onRefreshModels,
            onSetOrderedModelSlot = onSetOrderedModelSlot,
            onMoveOrderedModelSlot = onMoveOrderedModelSlot,
            onAddCustomModel = onAddCustomModel,
            onRemoveCustomModel = { modelId -> pendingRemoveModelId = modelId },
            onOpenAiSettings = {
                showModelPicker = false
                onOpenAiSettings()
            },
            onDismiss = { showModelPicker = false }
        )
    }

    if (askClearImage) {
        BiometricDeleteConfirmDialog(
            title = "নির্বাচিত ছবি সরাবেন?",
            description = "নম্বরপত্রের সংযুক্ত ছবি ও স্ক্যান প্রিভিউ এখান থেকে সরিয়ে ফেলা হবে।",
            warningDescription = "সংযুক্ত ছবিটি মুছে ফেলতে ডাবল ফিঙ্গারপ্রিন্ট যাচাই সম্পন্ন করুন।",
            confirmButtonTestTag = "ai_confirm_clear_photo_btn",
            onDismiss = { askClearImage = false },
            onConfirmedDelete = {
                resetToAuto()
                onClearImage()
            }
        )
    }

    pendingRemoveScannedRowId?.let { rowId ->
        BiometricDeleteConfirmDialog(
            title = "স্ক্যান করা সারি মুছবেন?",
            description = "নম্বরপত্রের প্রিভিউ থেকে এই শিক্ষার্থীর সারিটি মুছে ফেলা হবে।",
            warningDescription = "স্ক্যান করা সারিটি মুছে ফেলতে আপনার ফিঙ্গারপ্রিন্ট অনুমতি দিন।",
            confirmActionLabel = "ফিঙ্গারপ্রিন্ট অনুমতি দিয়ে মুছুন",
            confirmButtonTestTag = "ai_confirm_remove_row_btn",
            onDismiss = { pendingRemoveScannedRowId = null },
            onConfirmedDelete = { onRemoveScannedRow(rowId) }
        )
    }

    pendingRemoveModelId?.let { modelId ->
        BiometricDeleteConfirmDialog(
            title = "কাস্টম মডেল মুছবেন?",
            description = "\"$modelId\" মডেলটি কাস্টম তালিকা থেকে মুছে ফেলা হবে।",
            warningDescription = "\"$modelId\" মডেলটি মুছতে আপনার ফিঙ্গারপ্রিন্ট অনুমতি দিন।",
            confirmActionLabel = "ফিঙ্গারপ্রিন্ট অনুমতি দিয়ে মুছুন",
            confirmButtonTestTag = "ai_confirm_remove_model_btn",
            onDismiss = { pendingRemoveModelId = null },
            onConfirmedDelete = { onRemoveCustomModel(modelId) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiModelPickerDialog(
    orderedModels: List<String>,
    isGeminiConfigured: Boolean,
    availableModels: List<DiscoveredGeminiModel>,
    customModels: List<String>,
    newModelIds: Set<String>,
    refreshingModels: Boolean,
    modelsError: String?,
    modelUsageById: Map<String, ModelRateUsageSnapshot>,
    scanDelaySec: Int,
    onSetScanDelaySec: (Int) -> Unit,
    onSetModelRpmLimit: (String, Int?) -> Unit,
    onToggleOrderedModel: (String) -> Unit,
    onRefreshModels: () -> Unit,
    onSetOrderedModelSlot: (Int, String?) -> Unit,
    onMoveOrderedModelSlot: (Int, Int) -> Unit,
    onAddCustomModel: (String) -> Unit,
    onRemoveCustomModel: (String) -> Unit,
    onOpenAiSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    var customInput by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var showCustomInput by remember { mutableStateOf(false) }

    val sortedLiveModels = remember(availableModels, newModelIds, orderedModels) {
        availableModels.sortedWith(
            compareBy<DiscoveredGeminiModel> { m ->
                val idx = orderedModels.indexOf(m.id)
                if (idx >= 0) idx else Int.MAX_VALUE
            }.thenByDescending { it.id in newModelIds }
        )
    }
    val filteredLiveModels = remember(sortedLiveModels, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) sortedLiveModels
        else sortedLiveModels.filter {
            it.id.lowercase().contains(q) || it.displayName.lowercase().contains(q)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, SlateOutline),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 680.dp)
                .heightIn(max = 680.dp)
                .testTag("ai_model_picker_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Dialog Title Header
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "API Key, ব্যবহার ও মডেল তালিকা",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = SlateText
                        )
                        Text(
                            text = if (orderedModels.isEmpty()) {
                                "কোনো মডেল নির্বাচিত নেই"
                            } else {
                                "১ম: ${orderedModels.first()} · মোট ${bn(orderedModels.size.toString())}/৩"
                            },
                            fontSize = 12.sp,
                            color = if (orderedModels.isEmpty()) AmberNotice else TealPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isGeminiConfigured) {
                        IconButton(
                            onClick = onRefreshModels,
                            enabled = !refreshingModels,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("ai_picker_refresh_btn")
                        ) {
                            if (refreshingModels) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.Refresh, contentDescription = "মডেল তালিকা রিফ্রেশ", tint = TealPrimary, modifier = Modifier.size(21.dp))
                            }
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateMuted)
                    }
                }

                HorizontalDivider(color = SlateOutline)

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // API Key & Live Usage Details Card
                    val primaryId = orderedModels.firstOrNull()
                    val primarySnap = primaryId?.let { modelUsageById[it] }
                    val effRpm = primaryId?.let {
                        primarySnap?.effectiveRpmLimit ?: GeminiQuotaTracker.defaultRpmLimitForModel(it)
                    } ?: 0
                    val rpmUsed = primarySnap?.rpmUsedLastMinute ?: 0
                    val dailyReq = primarySnap?.dailyRequests ?: 0
                    val lastTok = primarySnap?.lastTotalTokens ?: 0

                    Surface(
                        color = if (isGeminiConfigured && primaryId != null) TealSoft else AmberBg,
                        border = BorderStroke(
                            1.dp,
                            if (isGeminiConfigured && primaryId != null) TealPrimary.copy(alpha = 0.3f) else AmberBorder
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isGeminiConfigured) Icons.Rounded.AutoAwesome else Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = if (isGeminiConfigured) TealPrimary else AmberNotice,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = if (isGeminiConfigured) "Gemini API Key যুক্ত আছে" else "API Key দেওয়া হয়নি",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isGeminiConfigured) TealDark else AmberNotice
                                    )
                                    Text(
                                        text = if (primaryId != null) {
                                            "১ম: $primaryId · ক্রম ${bn(orderedModels.size.toString())}/৩"
                                        } else {
                                            "নিচের তালিকা থেকে ১–৩টি মডেল নির্বাচন করুন"
                                        },
                                        fontSize = 11.5.sp,
                                        color = SlateText,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OutlinedButton(
                                    onClick = onOpenAiSettings,
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("ai_open_settings_btn")
                                ) {
                                    Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isGeminiConfigured) "কী পরিবর্তন" else "কী দিন", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            if (isGeminiConfigured && primaryId != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(0.75.dp, SlateOutline),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "মি. সীমা ${bn(rpmUsed.toString())}/${bn(effRpm.toString())}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (rpmUsed >= effRpm) AmberNotice else TealDark,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                        )
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(0.75.dp, SlateOutline),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "আজ ${bn(dailyReq.toString())} বার",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SlateText,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                        )
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(0.75.dp, SlateOutline),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        val tokStr = when {
                                            lastTok <= 0 -> "—"
                                            lastTok >= 1000 -> "${bn(String.format("%.1f", lastTok / 1000.0))}K"
                                            else -> bn(lastTok.toString())
                                        }
                                        Text(
                                            text = "টোকেন $tokStr",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SlateText,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!isGeminiConfigured) {
                        Surface(
                            color = AmberBg,
                            border = BorderStroke(1.dp, AmberBorder),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "লাইভ মডেল আনতে আগে সেটিংস থেকে আপনার Gemini API Key দিন।",
                                fontSize = 12.sp,
                                color = AmberNotice,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    } else {
                        Button(
                            onClick = onRefreshModels,
                            enabled = !refreshingModels,
                            shape = RoundedCornerShape(9.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("ai_picker_fetch_live_btn")
                        ) {
                            if (refreshingModels) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("লাইভ মডেল আনা হচ্ছে...", fontSize = 12.5.sp)
                            } else {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (availableModels.isEmpty()) "API থেকে লাইভ মডেল আনুন" else "লাইভ মডেল তালিকা রিফ্রেশ করুন",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    if (!modelsError.isNullOrBlank()) {
                        Text(modelsError, fontSize = 11.5.sp, color = RoseDanger)
                    }

                    OrderedThreeModelsCard(
                        orderedModels = orderedModels,
                        availableModels = availableModels,
                        customModels = customModels,
                        onSetModelSlot = onSetOrderedModelSlot,
                        onMoveModelSlot = onMoveOrderedModelSlot,
                        onRequestFetchLiveModels = if (isGeminiConfigured) onRefreshModels else null,
                        modelUsageById = modelUsageById,
                        onSetModelRpmLimit = onSetModelRpmLimit
                    )

                    ScanDelaySelectorCard(
                        scanDelaySec = scanDelaySec,
                        onSelectScanDelaySec = onSetScanDelaySec
                    )

                    if (availableModels.isNotEmpty()) {
                        HorizontalDivider(color = SlateOutline)
                        Text(
                            text = "API থেকে পাওয়া মডেল (${bn(availableModels.size.toString())}টি)",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            color = SlateText
                        )
                        if (availableModels.size > 5) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("মডেল খুঁজুন...", fontSize = 12.sp) },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "খোঁজ মুছুন", modifier = Modifier.size(15.dp))
                                        }
                                    }
                                },
                                singleLine = true,
                                textStyle = TextStyle(fontSize = 12.5.sp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            filteredLiveModels.take(24).forEach { item ->
                                val rankIdx = orderedModels.indexOf(item.id)
                                val selected = rankIdx >= 0
                                val isNew = item.id in newModelIds
                                FilterChip(
                                    selected = selected,
                                    onClick = { onToggleOrderedModel(item.id) },
                                    colors = appFilterChipColors(),
                                    border = appFilterChipBorder(selected),
                                    label = {
                                        val prefix = when {
                                            selected -> "#${bn((rankIdx + 1).toString())} · "
                                            isNew -> "নতুন · "
                                            else -> ""
                                        }
                                        Text(
                                            text = "$prefix${item.id}",
                                            fontSize = 11.sp,
                                            fontWeight = if (selected || isNew) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                )
                            }
                        }
                    }

                    if (customModels.isNotEmpty()) {
                        HorizontalDivider(color = SlateOutline)
                        Text("কাস্টম মডেল", fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, color = SlateText)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            customModels.forEach { customId ->
                                val rankIdx = orderedModels.indexOf(customId)
                                val selected = rankIdx >= 0
                                FilterChip(
                                    selected = selected,
                                    onClick = { onToggleOrderedModel(customId) },
                                    colors = appFilterChipColors(),
                                    border = appFilterChipBorder(selected),
                                    label = {
                                        Text(
                                            text = if (selected) "#${bn((rankIdx + 1).toString())} · $customId" else customId,
                                            fontSize = 11.sp
                                        )
                                    },
                                    trailingIcon = {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "$customId সরান",
                                            modifier = Modifier
                                                .size(15.dp)
                                                .clickable { onRemoveCustomModel(customId) }
                                        )
                                    }
                                )
                            }
                        }
                    }

                    Surface(
                        color = SlateBg,
                        border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showCustomInput = !showCustomInput }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("ম্যানুয়াল কাস্টম মডেল আইডি (ঐচ্ছিক)", fontSize = 11.5.sp, color = SlateMuted)
                            Icon(
                                imageVector = if (showCustomInput) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (showCustomInput) "বন্ধ করুন" else "খুলুন",
                                tint = SlateMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    if (showCustomInput) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = customInput,
                                onValueChange = { customInput = it },
                                placeholder = { Text("মডেল আইডি লিখুন", fontSize = 12.sp) },
                                singleLine = true,
                                textStyle = TextStyle(fontSize = 12.5.sp),
                                modifier = Modifier.weight(1f).testTag("ai_picker_custom_input")
                            )
                            Button(
                                onClick = {
                                    onAddCustomModel(customInput)
                                    customInput = ""
                                },
                                enabled = customInput.trim().removePrefix("models/").trim().isNotBlank(),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("ai_picker_apply_custom_btn")
                            ) {
                                Text("যোগ", fontSize = 12.sp)
                            }
                        }
                    }
                }

                HorizontalDivider(color = SlateOutline)

                // Footer Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onOpenAiSettings,
                        modifier = Modifier.testTag("ai_picker_open_settings_btn")
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("API Key সেটিংস", fontSize = 12.5.sp)
                    }
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(9.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text("সম্পন্ন", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}


@Composable
private fun ScannedGroupSwitcherBar(
    groups: List<ScannedSheetGroup>,
    activeGroupKey: String?,
    hasActivePreview: Boolean,
    onSelectGroup: (String) -> Unit,
    onHideSavedGroupPreview: () -> Unit
) {
    val unsavedGroups = remember(groups) { groups.filter { !it.isSaved } }
    val savedGroups = remember(groups) { groups.filter { it.isSaved } }
    val activeGroup = groups.find { it.groupKey == activeGroupKey }
    var showSavedGroups by remember { mutableStateOf(false) }

    LaunchedEffect(savedGroups.size, hasActivePreview) {
        if (savedGroups.isEmpty() || !hasActivePreview) {
            showSavedGroups = false
        }
    }

    @Composable
    fun GroupChipItem(group: ScannedSheetGroup, idx: Int) {
        val isActive = group.groupKey == activeGroupKey && hasActivePreview
        val sheet = group.sheet
        val subLabel = remember(sheet.cls, sheet.subKey, sheet.sheetKind, sheet.sheetTitle) {
            when (sheet.sheetKind) {
                ClassSheetKind.ATTENDANCE_TRAITS -> "উপস্থিতি"
                ClassSheetKind.MONTHLY_ATTENDANCE -> "মাসিক"
                ClassSheetKind.CUSTOM_FORM -> sheet.sheetTitle.ifBlank { "কাস্টম ফর্ম" }
                ClassSheetKind.THREE_TERM_MARKS,
                ClassSheetKind.SINGLE_TERM_MARKS -> {
                    subjectsFor(sheet.cls.coerceIn(1, 20), RELIGIONS.first())
                        .find { it.key == sheet.subKey }?.bn
                        ?: sheet.subKey.ifBlank { "বিষয়" }
                }
            }
        }
        val termLabel = if (sheet.sheetKind == ClassSheetKind.SINGLE_TERM_MARKS && sheet.term in 1..3) {
            " · ${termOrdinalBn(sheet.term)}"
        } else ""
        val pageLabel = group.pageNumbers.joinToString(",") { bn(it.toString()) }
        val chipBg = when {
            isActive -> TealPrimary
            group.isSaved -> EmeraldSoft
            else -> MaterialTheme.colorScheme.surface
        }
        val chipBorder = when {
            isActive -> TealDark
            group.isSaved -> EmeraldGrade.copy(alpha = 0.6f)
            else -> SlateOutline
        }
        val titleColor = when {
            isActive -> Color.White
            group.isSaved -> EmeraldGrade
            else -> SlateText
        }
        val subTextColor = when {
            isActive -> Color.White.copy(alpha = 0.88f)
            group.isSaved -> EmeraldGrade.copy(alpha = 0.85f)
            else -> SlateMuted
        }
        Surface(
            color = chipBg,
            border = BorderStroke(if (isActive) 1.5.dp else 1.dp, chipBorder),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .clickable {
                    showSavedGroups = false
                    onSelectGroup(group.groupKey)
                }
                .testTag("ai_scanned_group_chip_$idx")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (group.isSaved) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = "সংরক্ষিত",
                            tint = if (isActive) Color.White else EmeraldGrade,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Text(
                        text = "${classShortBn(sheet.cls)}$termLabel · $subLabel",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val pagePrefix = if (pageLabel.isNotBlank()) "পাতা $pageLabel · " else ""
                Text(
                    text = "$pagePrefix${bn(sheet.rows.size.toString())} জন" +
                        if (group.isSaved) " · সংরক্ষিত" else "",
                    fontSize = 9.5.sp,
                    color = subTextColor,
                    maxLines = 1
                )
            }
        }
    }

    if (!hasActivePreview && savedGroups.isNotEmpty()) {
        Card(
            colors = CardDefaults.cardColors(containerColor = EmeraldSoft.copy(alpha = 0.88f)),
            border = BorderStroke(1.dp, EmeraldGrade.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(11.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_saved_groups_restore_bar")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (savedGroups.size == 1) {
                                onSelectGroup(savedGroups.first().groupKey)
                            } else {
                                showSavedGroups = !showSavedGroups
                            }
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldGrade,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (savedGroups.size == 1) {
                                "সংরক্ষিত ডেটা হাইড করা আছে"
                            } else {
                                "${bn(savedGroups.size.toString())}টি গ্রুপ সংরক্ষিত (হাইড করা আছে)"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldGrade
                        )
                        Text(
                            text = if (savedGroups.size == 1) {
                                "${savedGroups.first().savedSummaryBn ?: ""} · ফিরে দেখতে ট্যাপ করুন"
                            } else {
                                "পুনরায় দেখতে বা সম্পাদনা করতে ট্যাপ করুন"
                            },
                            fontSize = 10.sp,
                            color = SlateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, EmeraldGrade.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = when {
                                    savedGroups.size == 1 -> "ফিরিয়ে আনুন"
                                    showSavedGroups -> "লুকান"
                                    else -> "দেখুন"
                                },
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldGrade
                            )
                            if (savedGroups.size > 1) {
                                Icon(
                                    imageVector = if (showSavedGroups) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = EmeraldGrade,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
                androidx.compose.animation.AnimatedVisibility(visible = showSavedGroups && savedGroups.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        savedGroups.forEachIndexed { idx, grp ->
                            GroupChipItem(grp, idx)
                        }
                    }
                }
            }
        }
        return
    }

    val mainVisibleGroups = remember(unsavedGroups, activeGroup, hasActivePreview) {
        if (hasActivePreview && activeGroup?.isSaved == true) {
            unsavedGroups + activeGroup
        } else {
            unsavedGroups
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = TealSoft.copy(alpha = 0.72f)),
        border = BorderStroke(1.dp, TealContainer),
        shape = RoundedCornerShape(11.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_scanned_group_switcher")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = TealDark,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (unsavedGroups.isNotEmpty()) {
                            "বাকি গ্রুপ (${bn(unsavedGroups.size.toString())}টি)"
                        } else {
                            "সংরক্ষিত গ্রুপ প্রিভিউ"
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TealDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (savedGroups.isNotEmpty()) {
                    Surface(
                        color = EmeraldSoft,
                        border = BorderStroke(1.dp, EmeraldGrade.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .clickable { showSavedGroups = !showSavedGroups }
                            .testTag("ai_toggle_saved_groups_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldGrade,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "সংরক্ষিত (${bn(savedGroups.size.toString())})",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldGrade
                            )
                            Icon(
                                imageVector = if (showSavedGroups) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (showSavedGroups) "সংরক্ষিত তালিকা লুকান" else "সংরক্ষিত গ্রুপ দেখুন",
                                tint = EmeraldGrade,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                } else {
                    Surface(
                        color = AmberBg,
                        border = BorderStroke(1.dp, AmberBorder),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "বাকি ${bn(unsavedGroups.size.toString())}টি",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AmberNotice,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (mainVisibleGroups.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    mainVisibleGroups.forEachIndexed { idx, group ->
                        GroupChipItem(group, idx)
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(visible = showSavedGroups && savedGroups.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    HorizontalDivider(color = TealPrimary.copy(alpha = 0.18f))
                    Text(
                        text = "সংরক্ষিত (ট্যাপ করলে প্রিভিউতে ফিরবে):",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = EmeraldGrade
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        savedGroups.forEachIndexed { idx, group ->
                            GroupChipItem(group, 100 + idx)
                        }
                    }
                }
            }

            if (activeGroup?.isSaved == true) {
                Surface(
                    color = EmeraldSoft,
                    border = BorderStroke(1.dp, EmeraldGrade.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(7.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "✓ সংরক্ষিত হয়েছে${activeGroup.savedSummaryBn?.let { " ($it)" }.orEmpty()} — চাইলে এডিট করে আবার সেভ করতে পারেন।",
                            fontSize = 10.sp,
                            color = EmeraldGrade,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, EmeraldGrade.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .clickable { onHideSavedGroupPreview() }
                                .testTag("ai_hide_saved_group_btn")
                        ) {
                            Text(
                                text = "হাইড করুন",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldGrade,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClassSheetPreviewSection(
    sheet: ExtractedClassSheet,
    existingStudents: List<Student>,
    savedCustomForms: List<SavedCustomFormRecord> = emptyList(),
    permissions: TeacherPermissions,
    saving: Boolean,
    numeralStyle: BlankNumeralStyle = BlankNumeralStyle.BENGALI,
    onlyImportNewCells: Boolean = false,
    onToggleOnlyImportNewCells: (Boolean) -> Unit = {},
    showOnlyIssues: Boolean,
    editMode: Boolean,
    onToggleEditMode: () -> Unit,
    onInlineEditButtonBottomChanged: (Float) -> Unit = {},
    alsoSyncToResultCard: Boolean = false,
    onToggleAlsoSyncToResultCard: (Boolean) -> Unit = {},
    onToggleShowOnlyIssues: () -> Unit,
    onUpdateMeta: (cls: Int, term: Int, subKey: String) -> Unit,
    onUpdateScope: (ClassSheetImportScope) -> Unit,
    onUpdateSheetKind: (ClassSheetKind) -> Unit,
    onUpdateSharedWorkingDays: (Int, String) -> Unit,
    onUpdateMonthWorkingDays: (Int, String) -> Unit = { _, _ -> },
    onToggleRowSelected: (rowId: String) -> Unit,
    onSetAllSelected: (Boolean) -> Unit,
    onUpdateRowField: (rowId: String, rollText: String?, name: String?, markEntry: Pair<String, String>?, verifyField: String?) -> Unit,
    onAddBlankRow: () -> Unit,
    onRemoveRow: (rowId: String) -> Unit,
    onMarkAllVerified: () -> Unit,
    onDismissPreview: () -> Unit,
    onRequestCommit: (unreviewedCount: Int) -> Unit
) {
    val subList = remember(sheet.cls) { subjectsFor(sheet.cls, RELIGIONS.first()) }
    val activeSub = subList.find { it.key == sheet.subKey } ?: subList.first()
    val fInt: (Int) -> String = { v -> BlankSheetCatalog.formatInt(v, numeralStyle) }

    var viewMode by remember { mutableStateOf(ReviewViewMode.CARD) }
    var tableZoom by remember { mutableFloatStateOf(1.0f) }
    var activeFilter by remember {
        mutableStateOf(if (showOnlyIssues) ScannerPreviewFilter.ISSUES else ScannerPreviewFilter.ALL)
    }
    var focusMode by remember { mutableStateOf(false) }
    var focusIssueCursor by remember { mutableIntStateOf(0) }
    var activeFocusRowId by remember { mutableStateOf<String?>(null) }
    var pinnedEditedRowIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val pinRowForEdit: (String) -> Unit = { rowId ->
        if (rowId !in pinnedEditedRowIds) {
            pinnedEditedRowIds = pinnedEditedRowIds + rowId
        }
    }

    LaunchedEffect(activeFilter) {
        pinnedEditedRowIds = emptySet()
    }
    LaunchedEffect(editMode) {
        if (!editMode) {
            pinnedEditedRowIds = emptySet()
        }
    }
    LaunchedEffect(sheet.rows) {
        val validIds = sheet.rows.mapTo(HashSet()) { it.id }
        if (pinnedEditedRowIds.any { it !in validIds }) {
            pinnedEditedRowIds = pinnedEditedRowIds.filterTo(HashSet()) { it in validIds }
        }
        if (activeFocusRowId != null && activeFocusRowId !in validIds) {
            activeFocusRowId = null
        }
    }

    LaunchedEffect(showOnlyIssues) {
        if (showOnlyIssues && activeFilter != ScannerPreviewFilter.ISSUES) {
            activeFilter = ScannerPreviewFilter.ISSUES
        } else if (!showOnlyIssues && activeFilter == ScannerPreviewFilter.ISSUES) {
            activeFilter = ScannerPreviewFilter.ALL
        }
    }

    val matchedByRowId = remember(sheet.rows, sheet.cls, existingStudents) {
        sheet.rows.associate { r ->
            val rInt = fromBn(r.rollText.trim()).toIntOrNull()
            val normName = Repo.normalizeStudentNameForDup(r.name)
            val matched = (rInt?.let { roll -> existingStudents.find { it.cls == sheet.cls && it.roll == roll } })
                ?: normName.takeIf { it.isNotEmpty() }?.let { nn ->
                    existingStudents.find { it.cls == sheet.cls && Repo.normalizeStudentNameForDup(it.name) == nn }
                }
            r.id to matched
        }
    }

    val rollDuplicates = remember(sheet.rows) {
        sheet.rows.filter { it.selected }
            .mapNotNull { fromBn(it.rollText.trim()).toIntOrNull() }
            .groupingBy { it }
            .eachCount()
            .filterValues { it > 1 }
            .keys
    }

    val reportsByRowId = remember(
        sheet.rows,
        sheet.cls,
        sheet.subKey,
        sheet.scope,
        sheet.sheetKind,
        sheet.sharedWorkingDaysByTerm,
        sheet.monthlyWorkingDays,
        sheet.hasRollColumn,
        sheet.hasNameColumn,
        rollDuplicates,
        matchedByRowId
    ) {
        sheet.rows.associate { r ->
            val hasDbName = matchedByRowId[r.id]?.name?.isNotBlank() == true
            r.id to validateScannedStudentRow(
                row = r,
                cls = sheet.cls,
                subKey = sheet.subKey,
                duplicateRolls = rollDuplicates,
                hasExistingDbName = hasDbName,
                scope = sheet.scope,
                sheetKind = sheet.sheetKind,
                sharedWorkingDaysByTerm = sheet.sharedWorkingDaysByTerm,
                monthlyWorkingDays = sheet.monthlyWorkingDays,
                hasRollColumn = sheet.hasRollColumn,
                hasNameColumn = sheet.hasNameColumn
            )
        }
    }

    val selectedRows = sheet.rows.filter { it.selected }
    val hardErrorCount = selectedRows.count { reportsByRowId[it.id]?.hasHardError == true }
    val issueRows = sheet.rows.filter { reportsByRowId[it.id]?.hasAnyIssue == true }
    val unreviewedIssueRows = selectedRows.count { rep ->
        val r = reportsByRowId[rep.id]
        r != null && (r.uncertainWarnings.isNotEmpty() || r.arithmeticWarning != null)
    }

    val isSeparateFormKind = sheet.sheetKind == ClassSheetKind.MONTHLY_ATTENDANCE || sheet.sheetKind == ClassSheetKind.CUSTOM_FORM
    val matchingCustomRecord = remember(sheet.cls, sheet.term, sheet.hideTermInHeader, sheet.sheetKind, savedCustomForms, isSeparateFormKind) {
        if (!isSeparateFormKind) null
        else {
            val effTerm = if (sheet.hideTermInHeader) -1 else sheet.term.coerceIn(1, 3)
            savedCustomForms.firstOrNull {
                it.cls == sheet.cls && it.term == effTerm && it.sheetKindName == sheet.sheetKind.name
            }
        }
    }
    val newCellsByRowId = remember(
        onlyImportNewCells,
        sheet,
        matchedByRowId,
        matchingCustomRecord,
        permissions.canManageStudents,
        permissions.canEditAttendance
    ) {
        if (!onlyImportNewCells) emptyMap()
        else sheet.rows.associate { r ->
            r.id to ScannedSheetMergeHelper.countNewCellsForPreview(
                existingStudent = matchedByRowId[r.id],
                row = r,
                sheet = sheet,
                existingCustomRecord = matchingCustomRecord,
                canManageStudents = permissions.canManageStudents,
                canEditAttendance = permissions.canEditAttendance
            )
        }
    }

    val newRows = sheet.rows.filter { matchedByRowId[it.id] == null }
    val updateRows = sheet.rows.filter { matchedByRowId[it.id] != null }
    val visibleRows = remember(
        sheet.rows,
        activeFilter,
        newRows,
        updateRows,
        issueRows,
        pinnedEditedRowIds,
        editMode
    ) {
        when (activeFilter) {
            ScannerPreviewFilter.ALL -> sheet.rows
            ScannerPreviewFilter.NEW -> {
                val keep = newRows.mapTo(HashSet()) { it.id }
                if (editMode) keep.addAll(pinnedEditedRowIds)
                sheet.rows.filter { it.id in keep }
            }
            ScannerPreviewFilter.UPDATE -> {
                val keep = updateRows.mapTo(HashSet()) { it.id }
                if (editMode) keep.addAll(pinnedEditedRowIds)
                sheet.rows.filter { it.id in keep }
            }
            ScannerPreviewFilter.ISSUES -> {
                val keep = issueRows.mapTo(HashSet()) { it.id }
                if (editMode) keep.addAll(pinnedEditedRowIds)
                sheet.rows.filter { it.id in keep }
            }
        }
    }

    val impactAddedCount = remember(sheet.rows, matchedByRowId, isSeparateFormKind, permissions.canManageStudents, onlyImportNewCells, matchingCustomRecord, newCellsByRowId) {
        when {
            isSeparateFormKind -> {
                if (onlyImportNewCells && matchingCustomRecord != null) {
                    selectedRows.count { (newCellsByRowId[it.id] ?: 0) > 0 }
                } else selectedRows.size
            }
            else -> selectedRows.count { matchedByRowId[it.id] == null && permissions.canManageStudents }
        }
    }
    val impactUpdatedCount = remember(sheet.rows, matchedByRowId, isSeparateFormKind, alsoSyncToResultCard, onlyImportNewCells, newCellsByRowId) {
        when {
            sheet.sheetKind == ClassSheetKind.CUSTOM_FORM -> 0
            sheet.sheetKind == ClassSheetKind.MONTHLY_ATTENDANCE -> {
                if (!alsoSyncToResultCard) 0
                else if (onlyImportNewCells) selectedRows.count { matchedByRowId[it.id] != null && (newCellsByRowId[it.id] ?: 0) > 0 }
                else selectedRows.count { matchedByRowId[it.id] != null }
            }
            onlyImportNewCells -> selectedRows.count { matchedByRowId[it.id] != null && (newCellsByRowId[it.id] ?: 0) > 0 }
            else -> selectedRows.count { matchedByRowId[it.id] != null }
        }
    }
    val impactUnchangedCount = remember(sheet.rows, matchedByRowId, isSeparateFormKind, onlyImportNewCells, matchingCustomRecord, newCellsByRowId) {
        if (!onlyImportNewCells) 0
        else if (isSeparateFormKind) {
            if (matchingCustomRecord != null) selectedRows.count { (newCellsByRowId[it.id] ?: 0) == 0 } else 0
        } else {
            selectedRows.count { matchedByRowId[it.id] != null && (newCellsByRowId[it.id] ?: 0) == 0 }
        }
    }
    val impactSkippedCount = remember(sheet.rows, matchedByRowId, isSeparateFormKind, permissions.canManageStudents) {
        val unselectedCount = sheet.rows.count { !it.selected }
        val unauthNewCount = if (isSeparateFormKind || permissions.canManageStudents) 0
        else selectedRows.count { matchedByRowId[it.id] == null }
        unselectedCount + unauthNewCount
    }

    var clsDrop by remember { mutableStateOf(false) }
    var termDrop by remember { mutableStateOf(false) }
    var subDrop by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, TealPrimary.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            val showTermPicker = sheet.sheetKind == ClassSheetKind.SINGLE_TERM_MARKS ||
                sheet.sheetKind == ClassSheetKind.MONTHLY_ATTENDANCE ||
                sheet.sheetKind == ClassSheetKind.CUSTOM_FORM
            val showSubjectPicker = sheet.sheetKind == ClassSheetKind.SINGLE_TERM_MARKS ||
                sheet.sheetKind == ClassSheetKind.THREE_TERM_MARKS
            val kindLabelBn = when (sheet.sheetKind) {
                ClassSheetKind.SINGLE_TERM_MARKS -> "১ প্রান্তিক"
                ClassSheetKind.THREE_TERM_MARKS -> "৩ প্রান্তিক"
                ClassSheetKind.ATTENDANCE_TRAITS -> "উপস্থিতি ও গুণাবলী"
                ClassSheetKind.MONTHLY_ATTENDANCE -> "মাসিক উপস্থিতি"
                ClassSheetKind.CUSTOM_FORM -> "কাস্টম ফর্ম"
            }
            val termPart = if (showTermPicker) {
                val isNoTerm = sheet.hideTermInHeader || sheet.term !in 1..3
                " · ${if (isNoTerm) "প্রান্তিক ছাড়া" else termNameBn(sheet.term)}"
            } else ""
            val subPart = if (showSubjectPicker) " · ${activeSub.bn}" else ""
            val scopePart = if (sheet.sheetKind == ClassSheetKind.SINGLE_TERM_MARKS && activeSub.written > 0) {
                val sc = when (sheet.scope) {
                    ClassSheetImportScope.BOTH -> "ধারা.+সাম."
                    ClassSheetImportScope.CONT_ONLY -> "শুধু ধারা."
                    ClassSheetImportScope.WR_ONLY -> "শুধু সাম."
                    ClassSheetImportScope.AUTO -> "স্বয়ংক্রিয়"
                }
                " · $sc"
            } else ""

            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = TealPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        if (sheet.isSample) "নমুনা প্রিভিউ"
                        else "স্ক্যান প্রিভিউ (${bn(sheet.rows.size.toString())} জন)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = TealDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (editMode) "এডিট চালু — ট্যাপ করে পরিবর্তন করতে পারবেন"
                        else "$kindLabelBn · ${classNameBn(sheet.cls)} শ্রেণি$termPart$subPart$scopePart",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (editMode) TealPrimary else SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                CompactEditModeButton(
                    editMode = editMode,
                    onToggle = onToggleEditMode,
                    modifier = Modifier.onGloballyPositioned { coords ->
                        onInlineEditButtonBottomChanged(coords.positionInRoot().y + coords.size.height)
                    },
                    testTag = "scanner_edit_mode_btn"
                )
            }

            AnimatedVisibility(visible = editMode) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (sheet.templateColumnIds.isNotEmpty()) {
                        val colLabels = sheet.templateColumnIds.mapNotNull { id ->
                            val col = BlankSheetCatalog.byId(id) ?: return@mapNotNull null
                            (col.pickerLabelBn ?: col.titleBn).replace("\n", " ")
                        }
                        if (colLabels.isNotEmpty()) {
                            Text(
                                text = "QR টেমপ্লেট কলাম: ${colLabels.joinToString(" · ")}",
                                fontSize = 9.5.sp,
                                color = TealDark,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    // Sheet Format Switcher (১ প্রান্তিক / ৩ প্রান্তিক / উপস্থিতি / মাসিক / কাস্টম)
                    Surface(
                        color = SlateSurfaceVariant,
                        border = BorderStroke(1.dp, SlateOutline),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(2.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            listOf(
                                ClassSheetKind.SINGLE_TERM_MARKS to "১ প্রান্তিক",
                                ClassSheetKind.THREE_TERM_MARKS to "৩ প্রান্তিক",
                                ClassSheetKind.ATTENDANCE_TRAITS to "উপস্থিতি",
                                ClassSheetKind.MONTHLY_ATTENDANCE to "মাসিক",
                                ClassSheetKind.CUSTOM_FORM to "কাস্টম"
                            ).forEach { (kindOpt, label) ->
                                val selectedKind = sheet.sheetKind == kindOpt
                                Surface(
                                    color = if (selectedKind) TealPrimary else Color.Transparent,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .clickable(enabled = editMode) { onUpdateSheetKind(kindOpt) }
                                        .testTag("preview_kind_${kindOpt.name.lowercase()}_btn")
                                ) {
                                    Text(
                                        label,
                                        fontSize = 10.sp,
                                        fontWeight = if (selectedKind) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selectedKind) Color.White else SlateText,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Target Class / Term / Subject Override Row
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { clsDrop = true },
                                enabled = editMode,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("${classNameBn(sheet.cls)} শ্রেণি", fontSize = 11.5.sp, maxLines = 1, modifier = Modifier.weight(1f))
                                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            DropdownMenu(expanded = clsDrop, onDismissRequest = { clsDrop = false }) {
                                permissions.effectiveClasses().forEach { c ->
                                    val isClsSel = sheet.cls == c
                                    DropdownMenuItem(
                                        modifier = Modifier.background(if (isClsSel) TealContainer else Color.Transparent),
                                        text = {
                                            Text(
                                                "${classNameBn(c)} শ্রেণি",
                                                fontWeight = if (isClsSel) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isClsSel) TealDark else SlateText
                                            )
                                        },
                                        trailingIcon = if (isClsSel) {
                                            { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealDark, modifier = Modifier.size(16.dp)) }
                                        } else null,
                                        onClick = {
                                            val newSubs = subjectsFor(c, RELIGIONS.first())
                                            val nextSub = if (newSubs.any { it.key == sheet.subKey }) sheet.subKey else newSubs.first().key
                                            val argTerm = if (sheet.hideTermInHeader) -1 else sheet.term
                                            onUpdateMeta(c, argTerm, nextSub)
                                            clsDrop = false
                                        }
                                    )
                                }
                            }
                        }
                        if (showTermPicker) {
                            val isNoTerm = sheet.hideTermInHeader || sheet.term !in 1..3
                            Box(Modifier.weight(1f)) {
                                OutlinedButton(
                                    onClick = { termDrop = true },
                                    enabled = editMode,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        if (isNoTerm) "প্রান্তিক ছাড়া" else termNameBn(sheet.term),
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                DropdownMenu(expanded = termDrop, onDismissRequest = { termDrop = false }) {
                                    if (sheet.sheetKind == ClassSheetKind.MONTHLY_ATTENDANCE || sheet.sheetKind == ClassSheetKind.CUSTOM_FORM) {
                                        DropdownMenuItem(
                                            modifier = Modifier.background(if (isNoTerm) TealContainer else Color.Transparent),
                                            text = {
                                                Text(
                                                    "প্রান্তিক ছাড়া",
                                                    fontWeight = if (isNoTerm) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isNoTerm) TealDark else SlateText
                                                )
                                            },
                                            trailingIcon = if (isNoTerm) {
                                                { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealDark, modifier = Modifier.size(16.dp)) }
                                            } else null,
                                            onClick = { onUpdateMeta(sheet.cls, -1, sheet.subKey); termDrop = false }
                                        )
                                    }
                                    (1..3).forEach { t ->
                                        val isTermSel = !sheet.hideTermInHeader && sheet.term == t
                                        DropdownMenuItem(
                                            modifier = Modifier.background(if (isTermSel) TealContainer else Color.Transparent),
                                            text = {
                                                Text(
                                                    termNameBn(t),
                                                    fontWeight = if (isTermSel) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isTermSel) TealDark else SlateText
                                                )
                                            },
                                            trailingIcon = if (isTermSel) {
                                                { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealDark, modifier = Modifier.size(16.dp)) }
                                            } else null,
                                            onClick = { onUpdateMeta(sheet.cls, t, sheet.subKey); termDrop = false }
                                        )
                                    }
                                }
                            }
                        }
                        if (showSubjectPicker) {
                            Box(Modifier.weight(1.2f)) {
                                OutlinedButton(
                                    onClick = { subDrop = true },
                                    enabled = editMode,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(activeSub.bn, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                DropdownMenu(expanded = subDrop, onDismissRequest = { subDrop = false }) {
                                    subList.forEach { s ->
                                        val isSubSel = sheet.subKey == s.key
                                        DropdownMenuItem(
                                            modifier = Modifier.background(if (isSubSel) TealContainer else Color.Transparent),
                                            text = {
                                                Text(
                                                    s.bn,
                                                    fontWeight = if (isSubSel) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isSubSel) TealDark else SlateText
                                                )
                                            },
                                            trailingIcon = if (isSubSel) {
                                                { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealDark, modifier = Modifier.size(16.dp)) }
                                            } else null,
                                            onClick = { onUpdateMeta(sheet.cls, sheet.term, s.key); subDrop = false }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (sheet.sheetKind == ClassSheetKind.ATTENDANCE_TRAITS) {
                        Surface(
                            color = SlateSurfaceVariant,
                            border = BorderStroke(1.dp, SlateOutline),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    "মোট কার্যদিবস (সবার জন্য প্রযোজ্য হলে লিখুন)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TealDark
                                )
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    (1..3).forEach { t ->
                                        EditableCellField(
                                            value = sheet.sharedWorkingDaysByTerm[t] ?: "",
                                            onValueChange = { onUpdateSharedWorkingDays(t, it) },
                                            label = "${termOrdinalBn(t)} কার্যদিবস",
                                            confidence = if ((sheet.sharedWorkingDaysByTerm[t] ?: "").isNotBlank()) FieldConfidence.SURE else FieldConfidence.NEUTRAL,
                                            hardError = null,
                                            uncertainWarning = null,
                                            deducedHint = null,
                                            onVerify = {},
                                            isNumeric = true,
                                            enabled = editMode,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (sheet.sheetKind == ClassSheetKind.MONTHLY_ATTENDANCE) {
                        val activeMonths = remember(sheet.templateColumnIds, sheet.monthlyWorkingDays, sheet.rows) {
                            val fromTpl = sheet.templateColumnIds.mapNotNull { BlankSheetCatalog.monthFromColId(it) }
                            val fromRows = sheet.rows.flatMap { r -> r.marksText.keys.mapNotNull { BlankSheetCatalog.monthFromColId(it) } }
                            val fromWd = sheet.monthlyWorkingDays.keys
                            (fromTpl + fromRows + fromWd).distinct().sorted().ifEmpty { (1..5).toList() }
                        }
                        val totalWorkingDays = remember(activeMonths, sheet.monthlyWorkingDays) {
                            activeMonths.sumOf { m ->
                                fromBn(sheet.monthlyWorkingDays[m].orEmpty()).filter { it.isDigit() }.toIntOrNull() ?: 0
                            }
                        }
                        Surface(
                            color = SlateSurfaceVariant,
                            border = BorderStroke(1.dp, SlateOutline),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "মাসের কার্যদিবস (ঐচ্ছিক)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TealDark
                                    )
                                    if (totalWorkingDays > 0) {
                                        Surface(color = TealContainer, shape = RoundedCornerShape(5.dp)) {
                                            Text(
                                                text = "মোট কা: ${bn(totalWorkingDays.toString())} দিন",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TealDark,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    activeMonths.forEach { m ->
                                        val wdVal = sheet.monthlyWorkingDays[m].orEmpty()
                                        EditableCellField(
                                            value = wdVal,
                                            onValueChange = { onUpdateMonthWorkingDays(m, it) },
                                            label = BlankSheetCatalog.MONTH_SHORT_NAMES_BN[m - 1],
                                            confidence = if (wdVal.isNotBlank()) FieldConfidence.SURE else FieldConfidence.NEUTRAL,
                                            hardError = null,
                                            uncertainWarning = null,
                                            deducedHint = null,
                                            onVerify = {},
                                            isNumeric = true,
                                            enabled = editMode,
                                            modifier = Modifier.width(62.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (sheet.sheetKind == ClassSheetKind.SINGLE_TERM_MARKS && activeSub.written > 0) {
                        Surface(
                            color = SlateSurfaceVariant,
                            border = BorderStroke(1.dp, SlateOutline),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(2.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                listOf(
                                    ClassSheetImportScope.BOTH to "ধারাবাহিক + সামষ্টিক",
                                    ClassSheetImportScope.CONT_ONLY to "শুধু ধারাবাহিক",
                                    ClassSheetImportScope.WR_ONLY to "শুধু সামষ্টিক"
                                ).forEach { (scOpt, scLabel) ->
                                    val selectedSc = sheet.scope == scOpt
                                    Surface(
                                        color = if (selectedSc) TealPrimary else Color.Transparent,
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier
                                            .weight(if (scOpt == ClassSheetImportScope.BOTH) 1.25f else 1f)
                                            .clickable(enabled = editMode) { onUpdateScope(scOpt) }
                                    ) {
                                        Text(
                                            scLabel,
                                            fontSize = 10.sp,
                                            fontWeight = if (selectedSc) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selectedSc) Color.White else SlateText,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (sheet.warnings.isNotEmpty()) {
                Surface(
                    color = AmberBg,
                    border = BorderStroke(1.dp, AmberBorder),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        sheet.warnings.forEach { w ->
                            Text("• $w", fontSize = 11.sp, color = AmberNotice)
                        }
                    }
                }
            }

            // Compact Clickable Metric Filter Strip + View Switch + Guided Focus
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CompactMetricFilterChip(
                    label = "সব",
                    count = sheet.rows.size,
                    selected = activeFilter == ScannerPreviewFilter.ALL && !focusMode,
                    accentColor = SlateText,
                    softBg = SlateSurfaceVariant,
                    onClick = {
                        focusMode = false
                        activeFilter = ScannerPreviewFilter.ALL
                        if (showOnlyIssues) onToggleShowOnlyIssues()
                    },
                    testTag = "preview_filter_all_chip"
                )
                if (!isSeparateFormKind) {
                    CompactMetricFilterChip(
                        label = "নতুন",
                        count = newRows.size,
                        selected = activeFilter == ScannerPreviewFilter.NEW && !focusMode,
                        accentColor = EmeraldGrade,
                        softBg = EmeraldSoft,
                        onClick = {
                            focusMode = false
                            activeFilter = ScannerPreviewFilter.NEW
                            if (showOnlyIssues) onToggleShowOnlyIssues()
                        },
                        testTag = "preview_filter_new_chip"
                    )
                    CompactMetricFilterChip(
                        label = "আপডেট",
                        count = updateRows.size,
                        selected = activeFilter == ScannerPreviewFilter.UPDATE && !focusMode,
                        accentColor = TealDark,
                        softBg = TealSoft,
                        onClick = {
                            focusMode = false
                            activeFilter = ScannerPreviewFilter.UPDATE
                            if (showOnlyIssues) onToggleShowOnlyIssues()
                        },
                        testTag = "preview_filter_update_chip"
                    )
                }
                CompactMetricFilterChip(
                    label = "সমস্যা",
                    count = issueRows.size,
                    selected = activeFilter == ScannerPreviewFilter.ISSUES && !focusMode,
                    accentColor = if (issueRows.isNotEmpty()) RoseDanger else EmeraldGrade,
                    softBg = if (issueRows.isNotEmpty()) RoseBg else EmeraldSoft,
                    onClick = {
                        focusMode = false
                        activeFilter = ScannerPreviewFilter.ISSUES
                        if (!showOnlyIssues) onToggleShowOnlyIssues()
                    },
                    testTag = "preview_filter_issues_chip"
                )
            }

            // Slim Mode / Focus / Bulk Actions Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CompactViewModeSwitch(
                    mode = viewMode,
                    onModeChange = { next ->
                        focusMode = false
                        viewMode = next
                    },
                    testTagPrefix = "scanner_view_mode"
                )
                if (issueRows.isNotEmpty() || focusMode) {
                    Surface(
                        onClick = {
                            val nextFocus = !focusMode
                            focusMode = nextFocus
                            if (nextFocus) {
                                focusIssueCursor = 0
                                activeFocusRowId = issueRows.firstOrNull()?.id
                            } else {
                                activeFocusRowId = null
                            }
                        },
                        color = if (focusMode) RoseDanger else RoseBg,
                        shape = RoundedCornerShape(7.dp),
                        border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("scanner_focus_review_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                Icons.Rounded.CenterFocusStrong,
                                contentDescription = null,
                                tint = if (focusMode) Color.White else RoseDanger,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "১টি করে ঠিক (${bn(issueRows.size.toString())})",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (focusMode) Color.White else RoseDanger,
                                maxLines = 1
                            )
                        }
                    }
                }
                Surface(
                    onClick = { onSetAllSelected(selectedRows.size < sheet.rows.size) },
                    enabled = editMode,
                    color = SlateSurfaceVariant,
                    shape = RoundedCornerShape(7.dp),
                    border = BorderStroke(1.dp, SlateOutline),
                    modifier = Modifier.alpha(if (editMode) 1f else 0.45f)
                ) {
                    Text(
                        text = if (selectedRows.size < sheet.rows.size) "সব নির্বাচন" else "সব বাতিল",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = SlateText,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.5.dp)
                    )
                }
                Surface(
                    onClick = onAddBlankRow,
                    enabled = editMode,
                    color = SlateSurfaceVariant,
                    shape = RoundedCornerShape(7.dp),
                    border = BorderStroke(1.dp, SlateOutline),
                    modifier = Modifier.alpha(if (editMode) 1f else 0.45f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(12.dp))
                        Text("সারি", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = TealDark)
                    }
                }
                if (unreviewedIssueRows > 0) {
                    Surface(
                        onClick = onMarkAllVerified,
                        enabled = editMode,
                        color = EmeraldSoft,
                        shape = RoundedCornerShape(7.dp),
                        border = BorderStroke(1.dp, EmeraldGrade.copy(alpha = if (editMode) 0.45f else 0.2f)),
                        modifier = Modifier
                            .alpha(if (editMode) 1f else 0.45f)
                            .testTag("scanner_mark_all_verified_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = EmeraldGrade, modifier = Modifier.size(12.dp))
                            Text("সব ঠিক", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = EmeraldGrade)
                        }
                    }
                }
            }

            val hasOtherTermTraitData = remember(sheet.rows, sheet.sharedWorkingDaysByTerm, sheet.term, sheet.templateColumnIds) {
                sheet.term !in 1..3 ||
                    sheet.templateColumnIds.any { it.startsWith("T2_") || it.startsWith("T3_") } ||
                    sheet.sharedWorkingDaysByTerm.any { (t, v) -> t != sheet.term && v.isNotBlank() } ||
                    sheet.rows.any { r ->
                        r.traitValues.any { (k, v) ->
                            v.isNotBlank() && (k.substringAfterLast('_', "").toIntOrNull() ?: sheet.term) != sheet.term
                        }
                    }
            }

            if (focusMode) {
                val safeCursor = if (issueRows.isEmpty()) 0 else focusIssueCursor.coerceIn(0, issueRows.lastIndex)
                val pinnedFocusRow = activeFocusRowId?.let { fid -> sheet.rows.find { it.id == fid } }
                val focusRow = pinnedFocusRow ?: issueRows.getOrNull(safeCursor)
                LaunchedEffect(focusMode, focusRow?.id) {
                    if (focusMode && activeFocusRowId == null && focusRow != null) {
                        activeFocusRowId = focusRow.id
                    }
                }
                val resolvedIdxInIssues = focusRow?.let { fr -> issueRows.indexOfFirst { it.id == fr.id } } ?: -1
                val displayFocusIdx = if (resolvedIdxInIssues >= 0) resolvedIdxInIssues else safeCursor
                val focusRowResolved = focusRow != null && reportsByRowId[focusRow.id]?.hasAnyIssue != true
                val focusBannerOverride = when {
                    focusRowResolved && issueRows.isNotEmpty() ->
                        "এই সারি ঠিক হয়েছে · বাকি ${bn(issueRows.size.toString())}টি"
                    focusRowResolved && issueRows.isEmpty() ->
                        "এই সারি ও সব সমস্যা ঠিক হয়েছে!"
                    else -> null
                }
                CompactFocusReviewBanner(
                    currentIndex = displayFocusIdx,
                    totalIssues = issueRows.size,
                    onPrev = {
                        if (issueRows.isNotEmpty()) {
                            val prevIdx = when {
                                resolvedIdxInIssues > 0 -> resolvedIdxInIssues - 1
                                resolvedIdxInIssues == 0 -> issueRows.lastIndex
                                safeCursor > 0 -> safeCursor - 1
                                else -> issueRows.lastIndex
                            }
                            focusIssueCursor = prevIdx
                            activeFocusRowId = issueRows[prevIdx].id
                        }
                    },
                    onNext = {
                        if (issueRows.isNotEmpty()) {
                            val nextIdx = if (resolvedIdxInIssues >= 0) {
                                (resolvedIdxInIssues + 1) % issueRows.size
                            } else {
                                safeCursor.coerceIn(0, issueRows.lastIndex)
                            }
                            focusIssueCursor = nextIdx
                            activeFocusRowId = issueRows[nextIdx].id
                        }
                    },
                    onExitFocus = {
                        focusMode = false
                        activeFocusRowId = null
                    },
                    testTagPrefix = "scanner_focus",
                    statusTextOverride = focusBannerOverride,
                    isResolvedState = focusRowResolved,
                    forceShowNavigation = focusRowResolved
                )
                if (focusRow != null) {
                    key(focusRow.id) {
                        val report = reportsByRowId[focusRow.id] ?: RowValidationReport(emptyMap(), emptyMap())
                        val matchedExisting = matchedByRowId[focusRow.id]
                        val isNewUnauthorized = !isSeparateFormKind &&
                            matchedExisting == null &&
                            !permissions.canManageStudents
                        val nextFreeRoll = if (report.hardErrors["roll"] != null) {
                            findNextFreeRollForClass(sheet.cls, existingStudents, sheet.rows)
                        } else null

                        ScannedStudentPreviewCard(
                            row = focusRow,
                            cls = sheet.cls,
                            existingStudents = existingStudents,
                            nextFreeRoll = nextFreeRoll,
                            activeSub = activeSub,
                            activeTerm = sheet.term,
                            hasOtherTermTraitData = hasOtherTermTraitData,
                            scope = sheet.scope,
                            sheetKind = sheet.sheetKind,
                            monthlyWorkingDays = sheet.monthlyWorkingDays,
                            sharedWorkingDaysByTerm = sheet.sharedWorkingDaysByTerm,
                            customColumnTitles = sheet.customColumnTitles,
                            hasRollColumn = sheet.hasRollColumn,
                            hasNameColumn = sheet.hasNameColumn,
                            report = report,
                            isExistingStudent = matchedExisting != null,
                            existingName = matchedExisting?.name,
                            isNewUnauthorized = isNewUnauthorized,
                            numeralStyle = numeralStyle,
                            onlyImportNewCells = onlyImportNewCells,
                            newCellsCount = newCellsByRowId[focusRow.id] ?: -1,
                            editMode = editMode,
                            onRowEditingStart = {
                                if (activeFocusRowId == null) activeFocusRowId = focusRow.id
                                pinRowForEdit(focusRow.id)
                            },
                            onToggleSelected = { onToggleRowSelected(focusRow.id) },
                            onUpdateRoll = {
                                pinRowForEdit(focusRow.id)
                                onUpdateRowField(focusRow.id, it, null, null, null)
                            },
                            onUpdateName = {
                                pinRowForEdit(focusRow.id)
                                onUpdateRowField(focusRow.id, null, it, null, null)
                            },
                            onUpdateMark = { compKey, txt ->
                                pinRowForEdit(focusRow.id)
                                onUpdateRowField(focusRow.id, null, null, compKey to txt, null)
                            },
                            onVerifyField = { field ->
                                pinRowForEdit(focusRow.id)
                                onUpdateRowField(focusRow.id, null, null, null, field)
                            },
                            onRemoveRow = { onRemoveRow(focusRow.id) }
                        )
                    }
                }
            } else if (visibleRows.isEmpty()) {
                Text(
                    if (activeFilter == ScannerPreviewFilter.ISSUES) "কোনো অস্পষ্ট বা সমস্যাযুক্ত সারি অবশিষ্ট নেই!"
                    else "এই ফিল্টারে কোনো সারি নেই।",
                    fontSize = 12.5.sp,
                    color = SlateMuted,
                    modifier = Modifier.padding(8.dp)
                )
            } else if (viewMode == ReviewViewMode.TABLE) {
                ScannerCompactTableSection(
                    sheet = sheet,
                    rows = visibleRows,
                    activeSub = activeSub,
                    hasOtherTermTraitData = hasOtherTermTraitData,
                    reportsByRowId = reportsByRowId,
                    existingStudents = existingStudents,
                    canManageStudents = permissions.canManageStudents,
                    canEditAttendance = permissions.canEditAttendance,
                    numeralStyle = numeralStyle,
                    onlyImportNewCells = onlyImportNewCells,
                    savedCustomForms = savedCustomForms,
                    editMode = editMode,
                    tableZoom = tableZoom,
                    onTableZoomChange = { tableZoom = it },
                    onToggleRowSelected = onToggleRowSelected,
                    onUpdateRowField = { rowId, rollText, name, markEntry, verifyField ->
                        pinRowForEdit(rowId)
                        onUpdateRowField(rowId, rollText, name, markEntry, verifyField)
                    },
                    onRemoveRow = onRemoveRow,
                    onRowEditStart = pinRowForEdit
                )
            } else {
                visibleRows.forEach { row ->
                    key(row.id) {
                        val report = reportsByRowId[row.id] ?: RowValidationReport(emptyMap(), emptyMap())
                        val matchedExisting = matchedByRowId[row.id]
                        val isNewUnauthorized = !isSeparateFormKind &&
                            matchedExisting == null &&
                            !permissions.canManageStudents
                        val nextFreeRoll = if (report.hardErrors["roll"] != null) {
                            findNextFreeRollForClass(sheet.cls, existingStudents, sheet.rows)
                        } else null

                        ScannedStudentPreviewCard(
                            row = row,
                            cls = sheet.cls,
                            existingStudents = existingStudents,
                            nextFreeRoll = nextFreeRoll,
                            activeSub = activeSub,
                            activeTerm = sheet.term,
                            hasOtherTermTraitData = hasOtherTermTraitData,
                            scope = sheet.scope,
                            sheetKind = sheet.sheetKind,
                            monthlyWorkingDays = sheet.monthlyWorkingDays,
                            sharedWorkingDaysByTerm = sheet.sharedWorkingDaysByTerm,
                            customColumnTitles = sheet.customColumnTitles,
                            hasRollColumn = sheet.hasRollColumn,
                            hasNameColumn = sheet.hasNameColumn,
                            report = report,
                            isExistingStudent = matchedExisting != null,
                            existingName = matchedExisting?.name,
                            isNewUnauthorized = isNewUnauthorized,
                            numeralStyle = numeralStyle,
                            onlyImportNewCells = onlyImportNewCells,
                            newCellsCount = newCellsByRowId[row.id] ?: -1,
                            editMode = editMode,
                            onRowEditingStart = { pinRowForEdit(row.id) },
                            onToggleSelected = { onToggleRowSelected(row.id) },
                            onUpdateRoll = {
                                pinRowForEdit(row.id)
                                onUpdateRowField(row.id, it, null, null, null)
                            },
                            onUpdateName = {
                                pinRowForEdit(row.id)
                                onUpdateRowField(row.id, null, it, null, null)
                            },
                            onUpdateMark = { compKey, txt ->
                                pinRowForEdit(row.id)
                                onUpdateRowField(row.id, null, null, compKey to txt, null)
                            },
                            onVerifyField = { field ->
                                pinRowForEdit(row.id)
                                onUpdateRowField(row.id, null, null, null, field)
                            },
                            onRemoveRow = { onRemoveRow(row.id) }
                        )
                    }
                }
            }

            HorizontalDivider(color = SlateOutline)

            if (hardErrorCount > 0) {
                Text(
                    "লাল চিহ্নিত ${fInt(hardErrorCount)}টি সারির ত্রুটি ঠিক না করা পর্যন্ত সংরক্ষণ করা যাবে না।",
                    color = RoseDanger,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (sheet.sheetKind == ClassSheetKind.MONTHLY_ATTENDANCE) {
                val canSyncTerm = !sheet.hideTermInHeader && sheet.term in 1..3 && permissions.canEditAttendance
                Surface(
                    color = if (alsoSyncToResultCard && canSyncTerm) TealSoft else SlateSurfaceVariant,
                    border = BorderStroke(1.dp, if (alsoSyncToResultCard && canSyncTerm) TealContainer else SlateOutline),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "রিজাল্ট কার্ডেও উপস্থিতি আপডেট করো",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SlateText
                            )
                            Text(
                                text = when {
                                    sheet.hideTermInHeader || sheet.term !in 1..3 ->
                                        "আলাদা জমা থাকবে · রিজাল্ট কার্ডে নিতে উপরে প্রান্তিক বাছুন"
                                    !permissions.canEditAttendance ->
                                        "আলাদা জমা থাকবে · রিজাল্ট কার্ডের উপস্থিতি পরিবর্তনের অনুমতি নেই"
                                    alsoSyncToResultCard ->
                                        "${termNameBn(sheet.term)}-এর মোট উপস্থিতি ও কার্যদিবস রিজাল্ট কার্ডে যাবে"
                                    else ->
                                        "আলাদা জমা থাকবে (চাইলে পরেও রিজাল্ট কার্ডে নেওয়া যাবে)"
                                },
                                fontSize = 10.5.sp,
                                color = if (alsoSyncToResultCard && canSyncTerm) TealDark else SlateMuted
                            )
                        }
                        Switch(
                            checked = alsoSyncToResultCard && canSyncTerm,
                            onCheckedChange = onToggleAlsoSyncToResultCard,
                            enabled = editMode && canSyncTerm,
                            modifier = Modifier.testTag("ai_sync_monthly_to_result_switch")
                        )
                    }
                }
            }

            // Re-scan mode toggle: Only fill empty/missing cells without overwriting existing saved data
            Surface(
                color = if (onlyImportNewCells) TealSoft else SlateSurfaceVariant,
                border = BorderStroke(1.dp, if (onlyImportNewCells) TealPrimary.copy(alpha = 0.4f) else SlateOutline),
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleOnlyImportNewCells(!onlyImportNewCells) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "শুধু নতুন ডেটা ইমপোর্ট (ফাঁকা ঘর পূরণ)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (onlyImportNewCells) TealDark else SlateText
                        )
                        Text(
                            text = if (onlyImportNewCells) {
                                "আগের সংরক্ষিত নম্বর ও তথ্য অক্ষত থাকবে — শুধু ফাঁকা ঘর ও নতুন শিক্ষার্থী যোগ হবে"
                            } else {
                                "পুনরায় স্ক্যান করে শুধু নতুন/ফাঁকা ঘরের তথ্য যোগ করতে এটি চালু করুন"
                            },
                            fontSize = 10.5.sp,
                            color = if (onlyImportNewCells) TealDark.copy(alpha = 0.85f) else SlateMuted
                        )
                    }
                    Switch(
                        checked = onlyImportNewCells,
                        onCheckedChange = onToggleOnlyImportNewCells,
                        modifier = Modifier.testTag("scanner_only_new_cells_switch")
                    )
                }
            }

            CompactSaveImpactBar(
                addedCount = impactAddedCount,
                updatedCount = impactUpdatedCount,
                skippedCount = impactSkippedCount,
                unchangedCount = impactUnchangedCount,
                numeralStyle = numeralStyle
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onDismissPreview,
                    enabled = !saving,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("বাতিল", fontSize = 12.5.sp)
                }
                Button(
                    onClick = { onRequestCommit(unreviewedIssueRows) },
                    enabled = selectedRows.isNotEmpty() && hardErrorCount == 0 && !saving,
                    modifier = Modifier.weight(1f).testTag("ai_commit_class_sheet_btn"),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    if (saving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(" সংরক্ষণ হচ্ছে...", fontSize = 12.5.sp)
                    } else {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        val saveBtnLabel = when {
                            (sheet.sheetKind == ClassSheetKind.MONTHLY_ATTENDANCE && (!alsoSyncToResultCard || sheet.hideTermInHeader || sheet.term !in 1..3)) ||
                                sheet.sheetKind == ClassSheetKind.CUSTOM_FORM ->
                                " আলাদা জমা রাখুন (${fInt(selectedRows.size)} জন)"
                            onlyImportNewCells ->
                                " শুধু নতুন ডেটা সংরক্ষণ (${fInt(impactAddedCount + impactUpdatedCount)} জন)"
                            else ->
                                " নিশ্চিত করে সংরক্ষণ করুন (${fInt(selectedRows.size)} জন)"
                        }
                        Text(saveBtnLabel, fontSize = 12.5.sp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScannedStudentPreviewCard(
    row: ScannedStudentRow,
    cls: Int = 1,
    existingStudents: List<Student> = emptyList(),
    nextFreeRoll: Int? = null,
    activeSub: com.kgps.result.Sub,
    activeTerm: Int,
    hasOtherTermTraitData: Boolean,
    scope: ClassSheetImportScope,
    sheetKind: ClassSheetKind,
    monthlyWorkingDays: Map<Int, String> = emptyMap(),
    sharedWorkingDaysByTerm: Map<Int, String> = emptyMap(),
    customColumnTitles: List<String> = emptyList(),
    hasRollColumn: Boolean = true,
    hasNameColumn: Boolean = true,
    report: RowValidationReport,
    isExistingStudent: Boolean,
    existingName: String?,
    isNewUnauthorized: Boolean,
    numeralStyle: BlankNumeralStyle = BlankNumeralStyle.BENGALI,
    onlyImportNewCells: Boolean = false,
    newCellsCount: Int = -1,
    editMode: Boolean = false,
    onRowEditingStart: () -> Unit = {},
    onToggleSelected: () -> Unit,
    onUpdateRoll: (String) -> Unit,
    onUpdateName: (String) -> Unit,
    onUpdateMark: (String, String) -> Unit,
    onVerifyField: (String) -> Unit,
    onRemoveRow: () -> Unit
) {
    val fDigits: (String) -> String = { s -> BlankSheetCatalog.formatDigits(s, numeralStyle) }
    val fNum: (Double) -> String = { d -> BlankSheetCatalog.formatDigits(fmtExactEn(d), numeralStyle) }
    val rowRollNum = fromBn(row.rollText.trim()).toIntOrNull()
    val existingStudent = remember(existingStudents, cls, rowRollNum) {
        if (rowRollNum != null && rowRollNum > 0) {
            existingStudents.firstOrNull { it.cls == cls && it.roll == rowRollNum }
        } else null
    }
    val rowConflicts = remember(row, existingStudent, activeSub.key, activeTerm, sheetKind) {
        computeScannedRowConflicts(
            row = row,
            existing = existingStudent,
            subKey = activeSub.key,
            activeTerm = activeTerm,
            sheetKind = sheetKind
        )
    }
    val conflictByKey = remember(rowConflicts) { rowConflicts.associateBy { it.fieldKey } }
    val hasConflicts = rowConflicts.isNotEmpty() && !onlyImportNewCells
    val hasSuspect = report.hasAnyIssue || report.fieldConfidences.values.any { it == FieldConfidence.SUSPECT }
    val borderColor = when {
        !row.selected -> SlateOutline
        hasSuspect -> RoseDanger
        hasConflicts -> AmberNotice
        else -> EmeraldGrade.copy(alpha = 0.55f)
    }
    val cardBg = when {
        !row.selected -> SlateBg
        hasSuspect -> RoseBg.copy(alpha = 0.45f)
        hasConflicts -> AmberBg.copy(alpha = 0.48f)
        else -> EmeraldSoft
    }

    val isArt = activeSub.comps.size == 1 && activeSub.comps.first().key == "TOTAL" && activeSub.written == 0
    val maxCont = activeSub.comps.sumOf { it.max }
    val showRollField = hasRollColumn || row.rollText.isNotBlank() || report.hardErrors["roll"] != null
    val showNameField = hasNameColumn || row.name.isNotBlank() || isExistingStudent || report.hardErrors["name"] != null
    val hasDbName = isExistingStudent && !existingName.isNullOrBlank()
    val useDbName = hasDbName && (onlyImportNewCells || !row.useScannedNameForExisting)
    val displayedName = if (useDbName) existingName!! else row.name

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(if (row.selected) 1.3.dp else 1.dp, borderColor),
        shape = RoundedCornerShape(9.dp)
    ) {
        if (!editMode) {
            // Ultra-compact read-only card view (Option 1 single header + larger legible fonts)
            Column(Modifier.padding(horizontal = 9.dp, vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (row.selected) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                        contentDescription = if (row.selected) "নির্বাচিত" else "বাদ",
                        tint = when {
                            !row.selected -> SlateMuted
                            hasSuspect -> RoseDanger
                            hasConflicts -> AmberNotice
                            else -> EmeraldGrade
                        },
                        modifier = Modifier.size(16.dp)
                    )
                    val rollStr = row.rollText.trim().takeIf { it.isNotEmpty() }?.let { "রোল ${fDigits(it)}" }
                    val titleStr = buildString {
                        if (rollStr != null) append(rollStr)
                        if (displayedName.isNotBlank()) {
                            if (isNotEmpty()) append(" · ")
                            append(displayedName)
                        }
                        if (isEmpty()) append("তথ্যহীন সারি")
                    }
                    Text(
                        text = titleStr,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = SlateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    val statusLabel = when {
                        isNewUnauthorized -> "অনু!"
                        onlyImportNewCells && newCellsCount == 0 && (isExistingStudent || sheetKind == ClassSheetKind.MONTHLY_ATTENDANCE || sheetKind == ClassSheetKind.CUSTOM_FORM) ->
                            "আগেই পূর্ণ"
                        onlyImportNewCells && newCellsCount > 0 ->
                            "+${BlankSheetCatalog.formatInt(newCellsCount, numeralStyle)} নতুন"
                        isExistingStudent -> "আপডেট"
                        sheetKind == ClassSheetKind.MONTHLY_ATTENDANCE || sheetKind == ClassSheetKind.CUSTOM_FORM -> "জমা"
                        else -> "নতুন"
                    }
                    val statusColor = when {
                        isNewUnauthorized -> RoseDanger
                        onlyImportNewCells && newCellsCount == 0 -> SlateMuted
                        isExistingStudent || (onlyImportNewCells && newCellsCount > 0) -> TealDark
                        else -> EmeraldGrade
                    }
                    Surface(
                        color = statusColor.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(5.dp)
                    ) {
                        Text(
                            statusLabel,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (report.hasHardError || hasSuspect) {
                        Text(
                            text = if (report.hasHardError) "ত্রুটি" else "সন্দেহ",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = RoseDanger
                        )
                    }
                }

                fun fieldFlags(fieldKey: String, hasVal: Boolean): Triple<Boolean, Boolean, Boolean> {
                    val isErr = report.hardErrors[fieldKey] != null
                    val isWarn = !isErr && (
                        report.uncertainWarnings[fieldKey] != null ||
                            report.fieldConfidences[fieldKey] == FieldConfidence.SUSPECT ||
                            fieldKey in report.mismatchFields
                        )
                    val isSure = !isErr && !isWarn && report.fieldConfidences[fieldKey] == FieldConfidence.SURE && hasVal
                    return Triple(isErr, isWarn, isSure)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(3.5.dp)
                ) {
                    when (sheetKind) {
                        ClassSheetKind.SINGLE_TERM_MARKS -> {
                            val showContinuous = scope != ClassSheetImportScope.WR_ONLY
                            val showWritten = activeSub.written > 0 && scope != ClassSheetImportScope.CONT_ONLY
                            val showGrand = scope == ClassSheetImportScope.BOTH
                            val termBadge = activeTerm.takeIf { it in 1..3 }?.let { termOrdinalBn(it) }

                            if (isArt) {
                                val totRaw = row.marksText["TOTAL"]?.trim().orEmpty()
                                val totDisp = totRaw.takeIf { it.isNotBlank() }?.let { fDigits(it) } ?: "—"
                                val (tErr, tWarn, tSure) = fieldFlags("TOTAL", totRaw.isNotBlank())
                                val grandRaw = row.sheetGrandTotal?.trim().orEmpty()
                                val grandCalc = report.calculatedGrandTotal
                                val grandDisp = grandRaw.takeIf { it.isNotBlank() }?.let { fDigits(it) }
                                    ?: grandCalc?.let { fNum(it) } ?: "—"
                                val (gErr, gWarn, gSure) = fieldFlags("GRAND", grandDisp != "—")
                                val cells = buildList {
                                    add(CompactGridCell("শিল্পকলা", totDisp, isError = tErr, isWarning = tWarn, isSure = tSure))
                                    if (showGrand) {
                                        add(
                                            CompactGridCell(
                                                label = "মোট",
                                                value = grandDisp,
                                                isHighlighted = true,
                                                isAutoCalculated = grandRaw.isBlank() && grandCalc != null,
                                                isError = gErr,
                                                isWarning = gWarn,
                                                isSure = gSure
                                            )
                                        )
                                    }
                                }
                                CompactStructuredGridRow(termBadge = termBadge, cells = cells)
                            } else if (report.isGrandTotalOnlyMode) {
                                val grandRaw = row.sheetGrandTotal?.trim().orEmpty()
                                val grandDisp = grandRaw.takeIf { it.isNotBlank() }?.let { fDigits(it) } ?: "—"
                                val (gErr, gWarn, gSure) = fieldFlags("GRAND", grandRaw.isNotBlank())
                                CompactStructuredGridRow(
                                    termBadge = termBadge,
                                    cells = listOf(
                                        CompactGridCell(
                                            label = "মোট",
                                            value = grandDisp,
                                            isHighlighted = true,
                                            isError = gErr,
                                            isWarning = gWarn,
                                            isSure = gSure
                                        )
                                    )
                                )
                            } else {
                                if (showContinuous) {
                                    val bdChips = activeSub.comps.mapNotNull { c ->
                                        val v = row.marksText[c.key]?.trim().orEmpty()
                                        val hasIssue = report.hardErrors[c.key] != null || report.uncertainWarnings[c.key] != null
                                        if (v.isNotBlank() || hasIssue) {
                                            val lbl = when (c.key) {
                                                "TB" -> "পাঠ্য"
                                                "ACT" -> "সক্রি"
                                                "LANG" -> "ভাষা"
                                                "CT" -> "টেস্ট"
                                                else -> c.key
                                            }
                                            Triple(lbl, v.ifBlank { "—" }, c.key)
                                        } else null
                                    }
                                    if (bdChips.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            bdChips.forEach { (lbl, valTxt, fk) ->
                                                val (bErr, bWarn, _) = fieldFlags(fk, valTxt != "—")
                                                Surface(
                                                    color = when {
                                                        bErr -> RoseBg
                                                        bWarn -> AmberBg
                                                        else -> SlateSurfaceVariant
                                                    },
                                                    shape = RoundedCornerShape(4.dp),
                                                    border = BorderStroke(0.6.dp, if (bErr) RoseDanger.copy(alpha = 0.5f) else if (bWarn) AmberBorder else SlateOutline)
                                                ) {
                                                    Text(
                                                        text = "$lbl: ${fDigits(valTxt)}",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (bErr) RoseDanger else if (bWarn) AmberNotice else SlateText,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                val contRaw = row.sheetContinuousTotal?.trim().orEmpty()
                                val contCalc = report.calculatedContinuous
                                val contAuto = contRaw.isBlank() && contCalc != null
                                val contDisp = contRaw.takeIf { it.isNotBlank() }?.let { fDigits(it) }
                                    ?: contCalc?.let { fNum(it) } ?: "—"
                                val (cErr, cWarn, cSure) = fieldFlags("CONT", contDisp != "—")

                                val wrRaw = row.marksText["WR"]?.trim().orEmpty()
                                val wrDisp = wrRaw.takeIf { it.isNotBlank() }?.let { fDigits(it) } ?: "—"
                                val (wErr, wWarn, wSure) = fieldFlags("WR", wrRaw.isNotBlank())

                                val grandRaw = row.sheetGrandTotal?.trim().orEmpty()
                                val grandCalc = report.calculatedGrandTotal
                                val grandAuto = grandRaw.isBlank() && grandCalc != null
                                val grandDisp = grandRaw.takeIf { it.isNotBlank() }?.let { fDigits(it) }
                                    ?: grandCalc?.let { fNum(it) } ?: "—"
                                val (gErr, gWarn, gSure) = fieldFlags("GRAND", grandDisp != "—")

                                val cells = buildList {
                                    if (showContinuous) {
                                        add(CompactGridCell("ধারা.", contDisp, isAutoCalculated = contAuto, isError = cErr, isWarning = cWarn, isSure = cSure))
                                    }
                                    if (showWritten) {
                                        add(CompactGridCell("সাম.", wrDisp, isError = wErr, isWarning = wWarn, isSure = wSure))
                                    }
                                    if (showGrand || (showContinuous && showWritten)) {
                                        add(CompactGridCell("মোট", grandDisp, isHighlighted = true, isAutoCalculated = grandAuto, isError = gErr, isWarning = gWarn, isSure = gSure))
                                    }
                                }
                                CompactStructuredGridRow(termBadge = termBadge, cells = cells)
                            }
                        }

                        ClassSheetKind.THREE_TERM_MARKS -> {
                            // Option 1: Single column header row at top of card, numbers-only rows below
                            val headerColumns = buildList {
                                if (!isArt) {
                                    add(CompactGridHeaderColumn("ধারা."))
                                    if (activeSub.written > 0) {
                                        add(CompactGridHeaderColumn("সাম."))
                                    }
                                }
                                add(CompactGridHeaderColumn("মোট", isHighlighted = true))
                            }
                            CompactStructuredGridHeader(
                                leadingLabel = "প্রান্তিক",
                                columns = headerColumns
                            )
                            (1..3).forEach { t ->
                                val kCont = "T${t}_CONT"
                                val kWr = "T${t}_WR"
                                val kTot = "T${t}_TOTAL"
                                val cRaw = row.marksText[kCont]?.trim().orEmpty()
                                val wRaw = row.marksText[kWr]?.trim().orEmpty()
                                val totRaw = row.marksText[kTot]?.trim().orEmpty()

                                val cNum = cRaw.takeIf { it.isNotBlank() }?.let { parseMarkNumberOrNull(it) }
                                val wNum = wRaw.takeIf { it.isNotBlank() }?.let { parseMarkNumberOrNull(it) }
                                val calcTot = if (totRaw.isBlank() && (cNum != null || wNum != null)) {
                                    (cNum ?: 0.0) + (wNum ?: 0.0)
                                } else null
                                val totAuto = totRaw.isBlank() && calcTot != null
                                val totDisp = totRaw.takeIf { it.isNotBlank() }?.let { fDigits(it) }
                                    ?: calcTot?.let { fNum(it) } ?: "—"

                                val (cErr, cWarn, cSure) = fieldFlags(kCont, cRaw.isNotBlank())
                                val (wErr, wWarn, wSure) = fieldFlags(kWr, wRaw.isNotBlank())
                                val (tErr, tWarn, tSure) = fieldFlags(kTot, totDisp != "—")

                                val cells = buildList {
                                    if (!isArt) {
                                        add(CompactGridCell("ধারা.", cRaw.takeIf { it.isNotBlank() }?.let { fDigits(it) } ?: "—", isError = cErr, isWarning = cWarn, isSure = cSure))
                                        if (activeSub.written > 0) {
                                            add(CompactGridCell("সাম.", wRaw.takeIf { it.isNotBlank() }?.let { fDigits(it) } ?: "—", isError = wErr, isWarning = wWarn, isSure = wSure))
                                        }
                                    }
                                    add(
                                        CompactGridCell(
                                            label = "মোট",
                                            value = totDisp,
                                            isHighlighted = true,
                                            isAutoCalculated = totAuto,
                                            isError = tErr,
                                            isWarning = tWarn,
                                            isSure = tSure
                                        )
                                    )
                                }
                                CompactStructuredGridRow(
                                    termBadge = termOrdinalBn(t),
                                    cells = cells,
                                    showLabels = false
                                )
                            }
                        }

                        ClassSheetKind.ATTENDANCE_TRAITS -> {
                            val visibleTerms = if (hasOtherTermTraitData || activeTerm !in 1..3) {
                                listOf(1, 2, 3)
                            } else {
                                listOf(activeTerm.coerceIn(1, 3))
                            }
                            val wdList = visibleTerms.mapNotNull { t ->
                                val eff = row.traitValues["DAYS_$t"]?.trim()?.takeIf { it.isNotBlank() }
                                    ?: sharedWorkingDaysByTerm[t]?.trim()?.takeIf { it.isNotBlank() }
                                if (eff != null || visibleTerms.size > 1) t to (eff ?: "—") else null
                            }
                            if (wdList.isNotEmpty()) {
                                CompactWorkingDaysStrip(
                                    daysByTerm = wdList,
                                    numeralStyle = numeralStyle
                                )
                            }
                            val useSingleHeader = visibleTerms.size > 1
                            if (useSingleHeader) {
                                CompactStructuredGridHeader(
                                    leadingLabel = "প্রান্তিক",
                                    columns = listOf(
                                        CompactGridHeaderColumn("উপস্থিতি"),
                                        CompactGridHeaderColumn("সহপাঠ"),
                                        CompactGridHeaderColumn("শৃঙ্খলা"),
                                        CompactGridHeaderColumn("আচরণ")
                                    )
                                )
                            }
                            visibleTerms.forEach { t ->
                                val specs = listOf(
                                    "PRES_$t" to "উপস্থিতি",
                                    "ACT_$t" to "সক্রিয়তা",
                                    "DISC_$t" to "শৃঙ্খলা",
                                    "COND_$t" to "আচরণ"
                                )
                                val tCells = specs.map { (key, lbl) ->
                                    val raw = row.traitValues[key]?.trim().orEmpty()
                                    val (err, warn, sure) = fieldFlags(key, raw.isNotBlank())
                                    val dispVal = if (raw.isNotBlank()) {
                                        if (key.startsWith("PRES_")) fDigits(raw) else raw
                                    } else "—"
                                    CompactGridCell(
                                        label = lbl,
                                        value = dispVal,
                                        isError = err,
                                        isWarning = warn,
                                        isSure = sure
                                    )
                                }
                                CompactStructuredGridRow(
                                    termBadge = termOrdinalBn(t),
                                    cells = tCells,
                                    showLabels = !useSingleHeader
                                )
                                val rem = row.traitValues["REM_$t"]?.trim().orEmpty()
                                if (rem.isNotBlank()) {
                                    Text(
                                        text = "${termOrdinalBn(t)} মন্তব্য: $rem",
                                        fontSize = 10.5.sp,
                                        color = SlateMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        ClassSheetKind.MONTHLY_ATTENDANCE -> {
                            val detectedMonths = run {
                                val fromRow = row.marksText.keys.mapNotNull { BlankSheetCatalog.monthFromColId(it) }
                                val fromWd = monthlyWorkingDays.keys
                                (fromRow + fromWd).distinct().sorted().ifEmpty { (1..5).toList() }
                            }
                            val monthCells = detectedMonths.mapNotNull { m ->
                                val k = BlankSheetCatalog.monthColId(m)
                                val raw = row.marksText[k]?.trim().orEmpty()
                                val hasIssue = report.hardErrors[k] != null || report.uncertainWarnings[k] != null
                                if (raw.isNotBlank() || hasIssue) {
                                    val (err, warn, sure) = fieldFlags(k, raw.isNotBlank())
                                    CompactGridCell(
                                        label = BlankSheetCatalog.MONTH_SHORT_NAMES_BN[m - 1],
                                        value = if (raw.isNotBlank()) fDigits(raw) else "—",
                                        isError = err,
                                        isWarning = warn,
                                        isSure = sure
                                    )
                                } else null
                            }
                            val totKey = BlankSheetCatalog.MONTHLY_TOTAL_ID
                            val totRaw = row.marksText[totKey]?.trim().orEmpty()
                            val totCalc = report.calculatedGrandTotal
                            val totDisp = totRaw.takeIf { it.isNotBlank() }?.let { fDigits(it) }
                                ?: totCalc?.let { fNum(it) } ?: "—"
                            val (tErr, tWarn, tSure) = fieldFlags(totKey, totDisp != "—")
                            val totalCell = CompactGridCell(
                                label = "মোট",
                                value = totDisp,
                                isHighlighted = true,
                                isAutoCalculated = totRaw.isBlank() && totCalc != null,
                                isError = tErr,
                                isWarning = tWarn,
                                isSure = tSure
                            )
                            val allCells = monthCells + totalCell
                            allCells.chunked(4).forEach { chunk ->
                                CompactStructuredGridRow(cells = chunk)
                            }
                        }

                        ClassSheetKind.CUSTOM_FORM -> {
                            val customKeys = run {
                                val fromRow = row.marksText.keys.filter { it.startsWith("CUS_") }
                                val fromTitles = customColumnTitles.indices.map { idx -> "CUS_$idx" }
                                (fromTitles + fromRow).distinct().sortedBy { it.removePrefix("CUS_").toIntOrNull() ?: 999 }
                            }
                            val customCells = customKeys.mapNotNull { k ->
                                val raw = row.marksText[k]?.trim().orEmpty()
                                val hasIssue = report.hardErrors[k] != null || report.uncertainWarnings[k] != null
                                if (raw.isNotBlank() || hasIssue) {
                                    val idx = k.removePrefix("CUS_").toIntOrNull()
                                    val lbl = idx?.let { customColumnTitles.getOrNull(it) }?.takeIf { it.isNotBlank() }
                                        ?: idx?.let { "ক${BlankSheetCatalog.formatInt(it + 1, numeralStyle)}" } ?: k
                                    val (err, warn, sure) = fieldFlags(k, raw.isNotBlank())
                                    CompactGridCell(
                                        label = lbl.take(10),
                                        value = if (raw.isNotBlank()) fDigits(raw) else "—",
                                        isError = err,
                                        isWarning = warn,
                                        isSure = sure
                                    )
                                } else null
                            }
                            customCells.chunked(4).forEach { chunk ->
                                CompactStructuredGridRow(cells = chunk)
                            }
                        }
                    }
                }

                if (row.remark.isNotBlank() || row.rawNotes.isNotBlank()) {
                    Text(
                        text = row.remark.ifBlank { row.rawNotes },
                        fontSize = 10.5.sp,
                        color = SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 18.dp)
                    )
                }

                val firstIssue = report.hardErrors.values.firstOrNull()
                    ?: report.uncertainWarnings.values.firstOrNull()
                    ?: report.arithmeticWarning
                if (firstIssue != null) {
                    Row(
                        modifier = Modifier.padding(start = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(12.dp))
                        Text(
                            text = firstIssue,
                            fontSize = 10.5.sp,
                            color = RoseDanger,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (rowConflicts.isNotEmpty()) {
                    InlineCellConflictsStrip(
                        conflicts = rowConflicts,
                        onlyImportNewCells = onlyImportNewCells,
                        onKeepSaved = { item -> onUpdateMark(item.fieldKey, item.savedRawForApply) },
                        modifier = Modifier.padding(start = 18.dp)
                    )
                }
            }
        } else {
        Column(
            modifier = Modifier
                .padding(7.dp)
                .onFocusChanged { if (it.hasFocus) onRowEditingStart() },
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Header row: Checkbox + Badge + Delete (only in editMode)
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Checkbox(
                    checked = row.selected,
                    onCheckedChange = { onToggleSelected() },
                    modifier = Modifier.size(20.dp)
                )
                val statusLabel = when {
                    isNewUnauthorized -> "নতুন (অনুমতি নেই)"
                    isExistingStudent -> "আপডেট: ${existingName?.take(18).orEmpty()}"
                    sheetKind == ClassSheetKind.MONTHLY_ATTENDANCE || sheetKind == ClassSheetKind.CUSTOM_FORM -> "আলাদা জমা"
                    else -> "নতুন যোগ"
                }
                val statusColor = when {
                    isNewUnauthorized -> RoseDanger
                    isExistingStudent -> TealDark
                    else -> EmeraldGrade
                }
                Surface(
                    color = statusColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(5.dp)
                ) {
                    Text(
                        statusLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                if (report.hasHardError) {
                    Text("ত্রুটি", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = RoseDanger)
                } else if (hasSuspect) {
                    Text("সন্দেহযুক্ত", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = RoseDanger)
                } else {
                    Text("সব নিশ্চিত", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = EmeraldGrade)
                }
                IconButton(onClick = onRemoveRow, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "সারি মুছুন", tint = SlateMuted, modifier = Modifier.size(15.dp))
                }
            }

            // Roll + Name editable row (respects optional Roll / Name columns)
            if (showRollField || showNameField) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (showRollField) {
                        EditableCellField(
                            value = row.rollText,
                            onValueChange = onUpdateRoll,
                            label = "রোল",
                            confidence = report.fieldConfidences["roll"] ?: FieldConfidence.SURE,
                            hardError = report.hardErrors["roll"],
                            uncertainWarning = report.uncertainWarnings["roll"],
                            deducedHint = row.deducedFields["roll"],
                            onVerify = { onVerifyField("roll") },
                            isNumeric = true,
                            modifier = if (showNameField) Modifier.width(64.dp) else Modifier.weight(1f)
                        )
                    }
                    if (showNameField) {
                        val nameHint = when {
                            useDbName -> "অ্যাপ ডেটাবেসের নাম সুরক্ষিত"
                            else -> row.deducedFields["name"]
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            EditableCellField(
                                value = displayedName,
                                onValueChange = { if (!useDbName) onUpdateName(it) },
                                label = if (useDbName) "শিক্ষার্থীর নাম (ডেটাবেস)" else "শিক্ষার্থীর নাম",
                                confidence = if (useDbName) FieldConfidence.SURE else (report.fieldConfidences["name"] ?: FieldConfidence.SURE),
                                hardError = if (useDbName) null else report.hardErrors["name"],
                                uncertainWarning = if (useDbName) null else report.uncertainWarnings["name"],
                                deducedHint = nameHint,
                                onVerify = { onVerifyField("name") },
                                isNumeric = false,
                                centered = false,
                                readOnly = useDbName,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (hasDbName && row.name.isNotBlank() && row.name.trim() != existingName!!.trim()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        if (useDbName) "স্ক্যান পাঠ: ${row.name}" else "ডেটাবেস: $existingName",
                                        fontSize = 9.5.sp,
                                        color = SlateMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        if (useDbName) "স্ক্যান নাম নিন" else "ডেটাবেস নাম রাখুন",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TealPrimary,
                                        modifier = Modifier.clickable { onVerifyField("toggle_use_scanned_name") }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 1-Tap Smart Suggestions for unmatched/duplicate roll
            val fuzzyMatch = remember(row.id, row.name, cls, isExistingStudent, existingStudents) {
                if (!isExistingStudent && row.name.isNotBlank()) {
                    findBestMatchingStudentByName(cls, row.name, existingStudents)
                } else null
            }
            if (fuzzyMatch != null || (report.hardErrors["roll"] != null && nextFreeRoll != null)) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (report.hardErrors["roll"] != null && nextFreeRoll != null) {
                        CompactSmartSuggestionPill(
                            label = "ফাঁকা রোল ${bn(nextFreeRoll.toString())} দিন",
                            accentColor = AmberNotice,
                            bgColor = AmberBg,
                            onClick = { onUpdateRoll(nextFreeRoll.toString()) }
                        )
                    }
                    if (fuzzyMatch != null) {
                        CompactSmartSuggestionPill(
                            label = "প্রস্তাব: রোল ${bn(fuzzyMatch.roll.toString())} (${fuzzyMatch.name.take(14)})",
                            onClick = { onUpdateRoll(fuzzyMatch.roll.toString()) }
                        )
                    }
                }
            }

            var showRemarkField by remember(row.id) { mutableStateOf(false) }
            val hasRemarkContent = row.remark.isNotBlank() || report.uncertainWarnings["remark"] != null

            when (sheetKind) {
                ClassSheetKind.ATTENDANCE_TRAITS -> {
                    var showPerRowDaysAndRem by remember(row.id) { mutableStateOf(false) }
                    var showAllThreeTerms by remember(row.id, hasOtherTermTraitData, activeTerm) {
                        mutableStateOf(hasOtherTermTraitData || activeTerm !in 1..3)
                    }
                    val visibleTraitTerms = if (showAllThreeTerms) listOf(1, 2, 3) else listOf(activeTerm.coerceIn(1, 3))
                    val hasExtraTraitData = visibleTraitTerms.any { t ->
                        !row.traitValues["DAYS_$t"].isNullOrBlank() ||
                            !row.traitValues["REM_$t"].isNullOrBlank() ||
                            report.hardErrors["DAYS_$t"] != null ||
                            report.uncertainWarnings["DAYS_$t"] != null ||
                            report.uncertainWarnings["REM_$t"] != null
                    }
                    visibleTraitTerms.forEach { t ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Surface(
                                    color = TealContainer,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        termOrdinalBn(t),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TealDark,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                                    )
                                }
                                val kPres = "PRES_$t"
                                val kAct = "ACT_$t"
                                val kDisc = "DISC_$t"
                                val kCond = "COND_$t"
                                EditableCellField(
                                    value = row.traitValues[kPres] ?: "",
                                    onValueChange = { onUpdateMark("TRAIT:$kPres", it) },
                                    label = "উপস্থিত",
                                    confidence = report.fieldConfidences[kPres] ?: FieldConfidence.NEUTRAL,
                                    hardError = report.hardErrors[kPres],
                                    uncertainWarning = report.uncertainWarnings[kPres],
                                    deducedHint = null,
                                    onVerify = { onVerifyField(kPres) },
                                    isNumeric = true,
                                    modifier = Modifier.weight(1.1f)
                                )
                                listOf(
                                    kAct to "সহপাঠ",
                                    kDisc to "শৃঙ্খলা",
                                    kCond to "আচরণ"
                                ).forEach { (k, lbl) ->
                                    EditableCellField(
                                        value = row.traitValues[k] ?: "",
                                        onValueChange = { onUpdateMark("TRAIT:$k", it) },
                                        label = lbl,
                                        confidence = report.fieldConfidences[k] ?: FieldConfidence.NEUTRAL,
                                        hardError = report.hardErrors[k],
                                        uncertainWarning = report.uncertainWarnings[k],
                                        deducedHint = null,
                                        onVerify = { onVerifyField(k) },
                                        isNumeric = false,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            if (showPerRowDaysAndRem || hasExtraTraitData) {
                                val kDays = "DAYS_$t"
                                val kRem = "REM_$t"
                                if (showPerRowDaysAndRem || !row.traitValues[kDays].isNullOrBlank() || !row.traitValues[kRem].isNullOrBlank() ||
                                    report.hardErrors[kDays] != null || report.uncertainWarnings[kDays] != null || report.uncertainWarnings[kRem] != null
                                ) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        EditableCellField(
                                            value = row.traitValues[kDays] ?: "",
                                            onValueChange = { onUpdateMark("TRAIT:$kDays", it) },
                                            label = "${termOrdinalBn(t)} কার্যদিবস",
                                            confidence = report.fieldConfidences[kDays] ?: FieldConfidence.NEUTRAL,
                                            hardError = report.hardErrors[kDays],
                                            uncertainWarning = report.uncertainWarnings[kDays],
                                            deducedHint = null,
                                            onVerify = { onVerifyField(kDays) },
                                            isNumeric = true,
                                            modifier = Modifier.weight(0.9f)
                                        )
                                        EditableCellField(
                                            value = row.traitValues[kRem] ?: "",
                                            onValueChange = { onUpdateMark("TRAIT:$kRem", it) },
                                            label = "${termOrdinalBn(t)} মন্তব্য",
                                            confidence = report.fieldConfidences[kRem] ?: FieldConfidence.NEUTRAL,
                                            hardError = report.hardErrors[kRem],
                                            uncertainWarning = report.uncertainWarnings[kRem],
                                            deducedHint = null,
                                            onVerify = { onVerifyField(kRem) },
                                            isNumeric = false,
                                            centered = false,
                                            modifier = Modifier.weight(1.7f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "গুণাবলি কোড: ক = উত্তম · খ = সন্তোষজনক · গ = উন্নতি প্রয়োজন",
                            fontSize = 10.sp,
                            color = SlateMuted,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (activeTerm in 1..3) {
                                Text(
                                    if (showAllThreeTerms) termNameBn(activeTerm) else "সব ৩ প্রান্তিক",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TealPrimary,
                                    modifier = Modifier.clickable { showAllThreeTerms = !showAllThreeTerms }
                                )
                            }
                            Text(
                                if (showPerRowDaysAndRem) "কম দেখুন" else "+ কার্যদিবস",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TealPrimary,
                                modifier = Modifier.clickable { showPerRowDaysAndRem = !showPerRowDaysAndRem }
                            )
                            Text(
                                if (showRemarkField || hasRemarkContent) "মন্তব্য" else "+ মন্তব্য",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TealPrimary,
                                modifier = Modifier.clickable { showRemarkField = !showRemarkField }
                            )
                        }
                    }
                }

                ClassSheetKind.THREE_TERM_MARKS -> {
                    (1..3).forEach { t ->
                        val kCont = "T${t}_CONT"
                        val kWr = "T${t}_WR"
                        val kTot = "T${t}_TOTAL"
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Surface(
                                color = TealContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    termOrdinalBn(t),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TealDark,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                                )
                            }
                            if (!isArt) {
                                val contConflict = conflictByKey[kCont]
                                EditableCellField(
                                    value = row.marksText[kCont] ?: "",
                                    onValueChange = { onUpdateMark(kCont, it) },
                                    label = "ধারাবাহিক (${bn(maxCont.toString())})",
                                    confidence = report.fieldConfidences[kCont] ?: FieldConfidence.NEUTRAL,
                                    hardError = report.hardErrors[kCont],
                                    uncertainWarning = report.uncertainWarnings[kCont],
                                    deducedHint = row.deducedFields[kCont],
                                    onVerify = { onVerifyField(kCont) },
                                    isNumeric = true,
                                    savedConflictValue = contConflict?.savedDisplayBn,
                                    onKeepSavedConflict = contConflict?.let { c -> { onUpdateMark(kCont, c.savedRawForApply) } },
                                    modifier = Modifier.weight(1f)
                                )
                                if (activeSub.written > 0) {
                                    val wrConflict = conflictByKey[kWr]
                                    EditableCellField(
                                        value = row.marksText[kWr] ?: "",
                                        onValueChange = { onUpdateMark(kWr, it) },
                                        label = "সামষ্টিক (${bn(activeSub.written.toString())})",
                                        confidence = report.fieldConfidences[kWr] ?: FieldConfidence.NEUTRAL,
                                        hardError = report.hardErrors[kWr],
                                        uncertainWarning = report.uncertainWarnings[kWr],
                                        deducedHint = row.deducedFields[kWr],
                                        onVerify = { onVerifyField(kWr) },
                                        isNumeric = true,
                                        savedConflictValue = wrConflict?.savedDisplayBn,
                                        onKeepSavedConflict = wrConflict?.let { c -> { onUpdateMark(kWr, c.savedRawForApply) } },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            val totConflict = conflictByKey[kTot]
                            EditableCellField(
                                value = row.marksText[kTot] ?: "",
                                onValueChange = { onUpdateMark(kTot, it) },
                                label = "মোট (${bn(activeSub.max.toString())})",
                                confidence = report.fieldConfidences[kTot] ?: FieldConfidence.NEUTRAL,
                                hardError = report.hardErrors[kTot],
                                uncertainWarning = report.uncertainWarnings[kTot],
                                deducedHint = row.deducedFields[kTot],
                                onVerify = { onVerifyField(kTot) },
                                isNumeric = true,
                                savedConflictValue = totConflict?.savedDisplayBn,
                                onKeepSavedConflict = totConflict?.let { c -> { onUpdateMark(kTot, c.savedRawForApply) } },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "খালি প্রান্তিকগুলোর আগের নম্বর অক্ষত থাকবে",
                            fontSize = 10.5.sp,
                            color = TealDark,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (!showRemarkField && !hasRemarkContent) {
                            Text(
                                "+ মন্তব্য",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TealPrimary,
                                modifier = Modifier.clickable { showRemarkField = true }
                            )
                        }
                    }
                }

                ClassSheetKind.MONTHLY_ATTENDANCE -> {
                    var showAllMonths by remember(row.id) { mutableStateOf(false) }
                    val detectedMonths = remember(row.marksText, monthlyWorkingDays) {
                        val fromRow = row.marksText.keys.mapNotNull { BlankSheetCatalog.monthFromColId(it) }
                        val fromWd = monthlyWorkingDays.keys
                        (fromRow + fromWd).distinct().sorted().ifEmpty { (1..5).toList() }
                    }
                    val visibleMonths = if (showAllMonths) (1..12).toList() else detectedMonths
                    val totKey = BlankSheetCatalog.MONTHLY_TOTAL_ID
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        visibleMonths.forEach { m ->
                            val k = BlankSheetCatalog.monthColId(m)
                            val wd = monthlyWorkingDays[m]?.let { fromBn(it).filter(Char::isDigit) }?.takeIf { it.isNotEmpty() }
                            val lbl = if (wd != null) {
                                "${BlankSheetCatalog.MONTH_SHORT_NAMES_BN[m - 1]} (${bn(wd)})"
                            } else {
                                BlankSheetCatalog.MONTH_SHORT_NAMES_BN[m - 1]
                            }
                            EditableCellField(
                                value = row.marksText[k] ?: "",
                                onValueChange = { onUpdateMark(k, it) },
                                label = lbl,
                                confidence = report.fieldConfidences[k] ?: FieldConfidence.NEUTRAL,
                                hardError = report.hardErrors[k],
                                uncertainWarning = report.uncertainWarnings[k],
                                deducedHint = row.deducedFields[k],
                                onVerify = { onVerifyField(k) },
                                isNumeric = true,
                                modifier = Modifier.width(70.dp)
                            )
                        }
                        EditableCellField(
                            value = row.marksText[totKey] ?: "",
                            onValueChange = { onUpdateMark(totKey, it) },
                            label = "মোট",
                            confidence = report.fieldConfidences[totKey] ?: FieldConfidence.SURE,
                            hardError = report.hardErrors[totKey],
                            uncertainWarning = report.uncertainWarnings[totKey],
                            deducedHint = row.deducedFields[totKey],
                            onVerify = { onVerifyField(totKey) },
                            isNumeric = true,
                            modifier = Modifier.width(74.dp)
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val calcTot = report.calculatedGrandTotal?.toInt()?.let { bn(it.toString()) } ?: "—"
                        Text(
                            text = if (row.deducedFields[totKey] != null) "স্বয়ংক্রিয় মোট: $calcTot দিন" else "মোট উপস্থিতি: $calcTot দিন",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = TealDark
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (showAllMonths) "নির্ধারিত মাস" else "+ সব মাস",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TealPrimary,
                                modifier = Modifier.clickable { showAllMonths = !showAllMonths }
                            )
                            if (!showRemarkField && !hasRemarkContent) {
                                Text(
                                    "+ মন্তব্য",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TealPrimary,
                                    modifier = Modifier.clickable { showRemarkField = true }
                                )
                            }
                        }
                    }
                }

                ClassSheetKind.CUSTOM_FORM -> {
                    val customKeys = remember(row.marksText, customColumnTitles) {
                        val fromRow = row.marksText.keys.filter { it.startsWith("CUS_") }
                        val fromTitles = customColumnTitles.indices.map { idx -> "CUS_$idx" }
                        val combined = (fromTitles + fromRow).distinct().sortedBy {
                            it.removePrefix("CUS_").toIntOrNull() ?: 999
                        }
                        combined.ifEmpty { listOf("CUS_0", "CUS_1") }
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        customKeys.forEach { k ->
                            val idx = k.removePrefix("CUS_").toIntOrNull()
                            val label = idx?.let { customColumnTitles.getOrNull(it) }?.takeIf { it.isNotBlank() }
                                ?: idx?.let { "কলাম ${bn((it + 1).toString())}" }
                                ?: k
                            EditableCellField(
                                value = row.marksText[k] ?: "",
                                onValueChange = { onUpdateMark(k, it) },
                                label = label,
                                confidence = report.fieldConfidences[k] ?: FieldConfidence.NEUTRAL,
                                hardError = report.hardErrors[k],
                                uncertainWarning = report.uncertainWarnings[k],
                                deducedHint = row.deducedFields[k],
                                onVerify = { onVerifyField(k) },
                                isNumeric = false,
                                centered = false,
                                modifier = Modifier.widthIn(min = 96.dp, max = 148.dp)
                            )
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "কাস্টম ফর্মের ডেটা আলাদা সংরক্ষিত থাকবে",
                            fontSize = 10.5.sp,
                            color = TealDark
                        )
                        if (!showRemarkField && !hasRemarkContent) {
                            Text(
                                "+ মন্তব্য",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TealPrimary,
                                modifier = Modifier.clickable { showRemarkField = true }
                            )
                        }
                    }
                }

                ClassSheetKind.SINGLE_TERM_MARKS -> {
                    val showContinuous = scope != ClassSheetImportScope.WR_ONLY
                    val showWritten = activeSub.written > 0 && scope != ClassSheetImportScope.CONT_ONLY
                    val showGrand = scope == ClassSheetImportScope.BOTH

                    var showBreakdownOverride by remember(row.id) { mutableStateOf(false) }
                    var showGrandPartsOverride by remember(row.id) { mutableStateOf(false) }
                    val hasBreakdownContent = showContinuous && activeSub.comps.any { c ->
                        !row.marksText[c.key].isNullOrBlank() ||
                            report.hardErrors[c.key] != null ||
                            report.uncertainWarnings[c.key] != null
                    }
                    val showPartsForGrandTotal = !report.isGrandTotalOnlyMode || showGrandPartsOverride
                    val showBreakdownRow = showContinuous && showPartsForGrandTotal && (!report.isSummaryOnlyMode || hasBreakdownContent || showBreakdownOverride)

                    if (isArt) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val artConflict = conflictByKey["TOTAL"]
                            EditableCellField(
                                value = row.marksText["TOTAL"] ?: "",
                                onValueChange = { onUpdateMark("TOTAL", it) },
                                label = "শিল্পকলা (${bn(activeSub.max.toString())})",
                                confidence = report.fieldConfidences["TOTAL"] ?: FieldConfidence.SURE,
                                hardError = report.hardErrors["TOTAL"],
                                uncertainWarning = report.uncertainWarnings["TOTAL"],
                                deducedHint = row.deducedFields["TOTAL"],
                                onVerify = { onVerifyField("TOTAL") },
                                isNumeric = true,
                                savedConflictValue = artConflict?.savedDisplayBn,
                                onKeepSavedConflict = artConflict?.let { c -> { onUpdateMark("TOTAL", c.savedRawForApply) } },
                                modifier = Modifier.weight(1f)
                            )
                            if (showGrand) {
                                EditableCellField(
                                    value = row.sheetGrandTotal ?: "",
                                    onValueChange = { onUpdateMark("GRAND", it) },
                                    label = "মোট (${bn(activeSub.max.toString())})",
                                    confidence = report.fieldConfidences["GRAND"] ?: FieldConfidence.SURE,
                                    hardError = report.hardErrors["GRAND"],
                                    uncertainWarning = report.uncertainWarnings["GRAND"],
                                    deducedHint = row.deducedFields["GRAND"],
                                    onVerify = { onVerifyField("GRAND") },
                                    isNumeric = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else if (report.isGrandTotalOnlyMode && !showGrandPartsOverride) {
                        // রোল-নাম-মোট (সহজ মোট) মোড: শুধু মোট ঘর দেখান
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            EditableCellField(
                                value = row.sheetGrandTotal ?: "",
                                onValueChange = { onUpdateMark("GRAND", it) },
                                label = "মোট নম্বর (${bn(activeSub.max.toString())})",
                                confidence = report.fieldConfidences["GRAND"] ?: FieldConfidence.SURE,
                                hardError = report.hardErrors["GRAND"],
                                uncertainWarning = report.uncertainWarnings["GRAND"],
                                deducedHint = row.deducedFields["GRAND"],
                                onVerify = { onVerifyField("GRAND") },
                                isNumeric = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        if (showBreakdownRow) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                activeSub.comps.forEach { c ->
                                    val shortLabel = when (c.key) {
                                        "TB" -> "পাঠ্যপুস্তক"
                                        "ACT" -> "সক্রিয়তা"
                                        "LANG" -> "ভাষাদক্ষতা"
                                        "CT" -> "ক্লাস টেস্ট"
                                        else -> "মোট"
                                    }
                                    val compConflict = conflictByKey[c.key]
                                    EditableCellField(
                                        value = row.marksText[c.key] ?: "",
                                        onValueChange = { onUpdateMark(c.key, it) },
                                        label = "$shortLabel (${bn(c.max.toString())})",
                                        confidence = report.fieldConfidences[c.key] ?: FieldConfidence.SURE,
                                        hardError = report.hardErrors[c.key],
                                        uncertainWarning = report.uncertainWarnings[c.key],
                                        deducedHint = row.deducedFields[c.key],
                                        onVerify = { onVerifyField(c.key) },
                                        isNumeric = true,
                                        savedConflictValue = compConflict?.savedDisplayBn,
                                        onKeepSavedConflict = compConflict?.let { cf -> { onUpdateMark(c.key, cf.savedRawForApply) } },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            if (showContinuous) {
                                val contConflict = conflictByKey["CONT"]
                                EditableCellField(
                                    value = row.sheetContinuousTotal ?: "",
                                    onValueChange = { onUpdateMark("CONT", it) },
                                    label = "ধারাবাহিক (${bn(maxCont.toString())})",
                                    confidence = report.fieldConfidences["CONT"] ?: FieldConfidence.SURE,
                                    hardError = report.hardErrors["CONT"],
                                    uncertainWarning = report.uncertainWarnings["CONT"],
                                    deducedHint = row.deducedFields["CONT"],
                                    onVerify = { onVerifyField("CONT") },
                                    isNumeric = true,
                                    savedConflictValue = contConflict?.savedDisplayBn,
                                    onKeepSavedConflict = contConflict?.let { cf -> { onUpdateMark("CONT", cf.savedRawForApply) } },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (showWritten) {
                                val wrConflict = conflictByKey["WR"]
                                EditableCellField(
                                    value = row.marksText["WR"] ?: "",
                                    onValueChange = { onUpdateMark("WR", it) },
                                    label = "সামষ্টিক (${bn(activeSub.written.toString())})",
                                    confidence = report.fieldConfidences["WR"] ?: FieldConfidence.SURE,
                                    hardError = report.hardErrors["WR"],
                                    uncertainWarning = report.uncertainWarnings["WR"],
                                    deducedHint = row.deducedFields["WR"],
                                    onVerify = { onVerifyField("WR") },
                                    isNumeric = true,
                                    savedConflictValue = wrConflict?.savedDisplayBn,
                                    onKeepSavedConflict = wrConflict?.let { cf -> { onUpdateMark("WR", cf.savedRawForApply) } },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (showGrand) {
                                EditableCellField(
                                    value = row.sheetGrandTotal ?: "",
                                    onValueChange = { onUpdateMark("GRAND", it) },
                                    label = "মোট (${bn(activeSub.max.toString())})",
                                    confidence = report.fieldConfidences["GRAND"] ?: FieldConfidence.SURE,
                                    hardError = report.hardErrors["GRAND"],
                                    uncertainWarning = report.uncertainWarnings["GRAND"],
                                    deducedHint = row.deducedFields["GRAND"],
                                    onVerify = { onVerifyField("GRAND") },
                                    isNumeric = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val contStr = report.calculatedContinuous?.let { bn(fmtEn(it)) } ?: "—"
                        val grandStr = report.calculatedGrandTotal?.let { bn(fmtEn(it)) } ?: "—"
                        val wrStr = row.marksText["WR"]?.trim()?.takeIf { it.isNotEmpty() }?.let { bn(it) } ?: "—"
                        Text(
                            when {
                                report.isGrandTotalOnlyMode && !showGrandPartsOverride ->
                                    "সরাসরি মোট: $grandStr (সহজ মোট শিট)"
                                scope == ClassSheetImportScope.CONT_ONLY ->
                                    "শুধু ধারাবাহিক: $contStr (সামষ্টিক অক্ষত)"
                                scope == ClassSheetImportScope.WR_ONLY ->
                                    "শুধু সামষ্টিক: $wrStr (ধারাবাহিক অক্ষত)"
                                else -> buildString {
                                    if (activeSub.written > 0) append("হিসাব: ধারাবাহিক $contStr · মোট $grandStr")
                                    else append("হিসাব: মোট $contStr")
                                }
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (scope != ClassSheetImportScope.BOTH || report.isSummaryOnlyMode) TealDark else SlateText,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!isArt && report.isGrandTotalOnlyMode) {
                                Text(
                                    if (showGrandPartsOverride) "সহজ মোট" else "+ অংশ দিন",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TealPrimary,
                                    modifier = Modifier.clickable { showGrandPartsOverride = !showGrandPartsOverride }
                                )
                            } else if (!isArt && showContinuous && report.isSummaryOnlyMode && !hasBreakdownContent) {
                                Text(
                                    if (showBreakdownOverride) "সংক্ষিপ্ত করুন" else "+ ৪ অংশ",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TealPrimary,
                                    modifier = Modifier.clickable { showBreakdownOverride = !showBreakdownOverride }
                                )
                            }
                            if (!showRemarkField && !hasRemarkContent) {
                                Text(
                                    "+ মন্তব্য",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TealPrimary,
                                    modifier = Modifier.clickable { showRemarkField = true }
                                )
                            }
                        }
                    }
                }
            }

            if (showRemarkField || hasRemarkContent) {
                EditableCellField(
                    value = row.remark,
                    onValueChange = { onUpdateMark("REMARK", it) },
                    label = "মন্তব্য / টীকা",
                    confidence = report.fieldConfidences["remark"] ?: FieldConfidence.NEUTRAL,
                    hardError = report.hardErrors["remark"],
                    uncertainWarning = report.uncertainWarnings["remark"],
                    deducedHint = null,
                    onVerify = { onVerifyField("remark") },
                    isNumeric = false,
                    centered = false,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (row.rawNotes.isNotBlank()) {
                Text(
                    row.rawNotes,
                    fontSize = 10.5.sp,
                    color = SlateMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            report.arithmeticWarning?.let { arithMsg ->
                Surface(
                    color = RoseBg,
                    border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(15.dp))
                            Text(arithMsg, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = RoseDanger, modifier = Modifier.weight(1f))
                            TextButton(
                                onClick = { onVerifyField("arithmetic") },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text("ঠিক আছে", fontSize = 10.5.sp, color = RoseDanger)
                            }
                        }
                        if (report.quickFixes.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                report.quickFixes.forEach { fix ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, EmeraldGrade.copy(alpha = 0.6f)),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.clickable {
                                            onUpdateMark(fix.targetField, fix.newValue)
                                        }
                                    ) {
                                        Text(
                                            "✓ ${fix.labelBn}",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = EmeraldGrade,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (rowConflicts.isNotEmpty()) {
                InlineCellConflictsStrip(
                    conflicts = rowConflicts,
                    onlyImportNewCells = onlyImportNewCells,
                    onKeepSaved = { item -> onUpdateMark(item.fieldKey, item.savedRawForApply) }
                )
            }
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditableCellField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    confidence: FieldConfidence,
    hardError: String?,
    uncertainWarning: String?,
    deducedHint: String?,
    onVerify: () -> Unit,
    isNumeric: Boolean,
    centered: Boolean = true,
    readOnly: Boolean = false,
    enabled: Boolean = true,
    onFocusGained: () -> Unit = {},
    savedConflictValue: String? = null,
    onKeepSavedConflict: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isSuspect = hardError != null || uncertainWarning != null || confidence == FieldConfidence.SUSPECT
    val hasConflict = !isSuspect && !savedConflictValue.isNullOrBlank()
    val isSure = !isSuspect && !hasConflict && confidence == FieldConfidence.SURE && value.isNotBlank()
    val msg = hardError ?: uncertainWarning
    val sureGreenBg = EmeraldSoft
    val containerBg = when {
        isSuspect -> RoseBg
        hasConflict -> AmberBg
        isSure -> sureGreenBg
        else -> MaterialTheme.colorScheme.surface
    }
    val borderColor = when {
        isSuspect -> RoseDanger
        hasConflict -> AmberNotice
        isSure -> EmeraldGrade
        else -> SlateOutline
    }
    val labelColor = when {
        isSuspect -> RoseDanger
        hasConflict -> AmberNotice
        isSure -> EmeraldGrade
        else -> SlateMuted
    }
    val interactionSource = remember { MutableInteractionSource() }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = containerBg,
        unfocusedContainerColor = containerBg,
        disabledContainerColor = containerBg.copy(alpha = 0.72f),
        focusedBorderColor = borderColor,
        unfocusedBorderColor = borderColor,
        disabledBorderColor = borderColor.copy(alpha = 0.65f),
        errorContainerColor = RoseBg,
        errorBorderColor = RoseDanger,
        focusedLabelColor = labelColor,
        unfocusedLabelColor = labelColor,
        disabledLabelColor = labelColor,
        cursorColor = borderColor
    )

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            readOnly = readOnly || !enabled,
            singleLine = true,
            textStyle = TextStyle(
                fontSize = 12.sp,
                fontWeight = if (isSure || isSuspect) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isSuspect) RoseDanger else SlateText,
                textAlign = if (centered) TextAlign.Center else TextAlign.Start
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = if (isNumeric) KeyboardType.Decimal else KeyboardType.Text
            ),
            cursorBrush = SolidColor(borderColor),
            interactionSource = interactionSource,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { if (it.isFocused) onFocusGained() }
        ) { innerTextField ->
            OutlinedTextFieldDefaults.DecorationBox(
                value = value,
                innerTextField = innerTextField,
                enabled = enabled,
                singleLine = true,
                visualTransformation = VisualTransformation.None,
                interactionSource = interactionSource,
                isError = isSuspect,
                label = {
                    Text(
                        label,
                        fontSize = 8.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = labelColor
                    )
                },
                colors = fieldColors,
                contentPadding = PaddingValues(horizontal = 5.dp, vertical = 4.dp),
                container = {
                    OutlinedTextFieldDefaults.Container(
                        enabled = enabled,
                        isError = isSuspect,
                        interactionSource = interactionSource,
                        colors = fieldColors,
                        shape = RoundedCornerShape(7.dp),
                        focusedBorderThickness = 1.5.dp,
                        unfocusedBorderThickness = if (isSuspect || isSure) 1.2.dp else 1.dp
                    )
                }
            )
        }
        if (msg != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "⚠ $msg",
                    fontSize = 9.5.sp,
                    color = RoseDanger,
                    modifier = Modifier.weight(1f),
                    lineHeight = 12.sp
                )
                if (enabled && hardError == null) {
                    Surface(
                        color = RoseDanger.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.clickable { onVerify() }
                    ) {
                        Text(
                            "✓ ঠিক",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = RoseDanger,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        } else if (!isSuspect && !deducedHint.isNullOrBlank()) {
            Text(
                "✓ $deducedHint",
                fontSize = 9.sp,
                color = EmeraldGrade,
                lineHeight = 11.5.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (hasConflict && savedConflictValue != null) {
            InlineSavedValueMicroTag(
                savedDisplayBn = savedConflictValue,
                onKeepSaved = if (enabled && !readOnly) onKeepSavedConflict else null
            )
        }
    }
}

internal fun formatScannerToggleBarText(
    expanded: Boolean,
    totalPages: Int,
    scannedPages: Int,
    failedPages: Int,
    isScanning: Boolean
): String {
    if (expanded) return "ছবি ও স্ক্যান সেটিংস খোলা আছে"
    if (totalPages <= 0) {
        return if (isScanning) "স্ক্যান চলছে..." else "স্ক্যান সম্পন্ন · ছবি ও সেটিংস"
    }
    val safeDone = scannedPages.coerceIn(0, totalPages)
    val safeFailed = failedPages.coerceIn(0, (totalPages - safeDone).coerceAtLeast(0))
    val pending = (totalPages - safeDone - safeFailed).coerceAtLeast(0)
    return when {
        isScanning -> "${bn(safeDone.toString())}/${bn(totalPages.toString())} পাতা স্ক্যান হয়েছে · চলছে..."
        safeDone == totalPages && safeFailed == 0 -> "${bn(totalPages.toString())} পাতা স্ক্যান সম্পন্ন · ছবি ও সেটিংস"
        safeFailed > 0 && pending > 0 ->
            "${bn(safeDone.toString())}/${bn(totalPages.toString())} পাতা স্ক্যান হয়েছে · ${bn(safeFailed.toString())}টি ব্যর্থ, ${bn(pending.toString())}টি বাকি"
        safeFailed > 0 ->
            "${bn(safeDone.toString())}/${bn(totalPages.toString())} পাতা স্ক্যান হয়েছে · ${bn(safeFailed.toString())}টি ব্যর্থ"
        else ->
            "${bn(safeDone.toString())}/${bn(totalPages.toString())} পাতা স্ক্যান হয়েছে · ${bn(pending.toString())}টি বাকি"
    }
}

@Composable
private fun ScannerSetupCollapseToggleBar(
    expanded: Boolean,
    totalPages: Int,
    scannedPages: Int,
    failedPages: Int,
    isScanning: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPartialOrFailed = !expanded && totalPages > 0 && (scannedPages < totalPages || failedPages > 0)
    val containerColor = when {
        expanded -> SlateSurfaceVariant
        isPartialOrFailed && !isScanning -> AmberBg
        else -> TealSoft
    }
    val accentColor = when {
        isPartialOrFailed && !isScanning -> AmberNotice
        else -> TealDark
    }
    val borderColor = when {
        expanded -> TealPrimary.copy(alpha = 0.25f)
        isPartialOrFailed && !isScanning -> AmberNotice.copy(alpha = 0.5f)
        else -> TealPrimary.copy(alpha = 0.38f)
    }
    val labelText = formatScannerToggleBarText(
        expanded = expanded,
        totalPages = totalPages,
        scannedPages = scannedPages,
        failedPages = failedPages,
        isScanning = isScanning
    )
    Surface(
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .testTag("scanner_setup_toggle_btn")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 42.dp)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (expanded) Icons.Rounded.Tune else Icons.Rounded.CameraAlt,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = labelText,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                shape = RoundedCornerShape(7.dp),
                border = BorderStroke(1.dp, borderColor)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (expanded) "লুকান" else "দেখুন",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "সেটআপ অংশ লুকান" else "ছবি ও সেটিংস দেখুন",
                        tint = accentColor,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ScannerScrollNavPill(
    canScrollUp: Boolean,
    canScrollDown: Boolean,
    onStepUp: () -> Unit,
    onJumpTop: () -> Unit,
    onStepDown: () -> Unit,
    onJumpBottom: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(19.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.74f),
        tonalElevation = 2.dp,
        shadowElevation = 3.dp,
        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.22f))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(topStart = 19.dp, topEnd = 19.dp))
                    .combinedClickable(
                        enabled = canScrollUp,
                        onClick = onStepUp,
                        onLongClick = onJumpTop
                    )
                    .testTag("scanner_scroll_up_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = "উপরে স্ক্রল করুন (চেপে ধরলে একদম উপরে)",
                    tint = if (canScrollUp) TealDark.copy(alpha = 0.85f) else SlateMuted.copy(alpha = 0.28f),
                    modifier = Modifier.size(21.dp)
                )
            }

            HorizontalDivider(
                modifier = Modifier.width(24.dp),
                color = SlateOutline.copy(alpha = 0.55f)
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(bottomStart = 19.dp, bottomEnd = 19.dp))
                    .combinedClickable(
                        enabled = canScrollDown,
                        onClick = onStepDown,
                        onLongClick = onJumpBottom
                    )
                    .testTag("scanner_scroll_down_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "নিচে স্ক্রল করুন (চেপে ধরলে একদম নিচে)",
                    tint = if (canScrollDown) TealDark.copy(alpha = 0.85f) else SlateMuted.copy(alpha = 0.28f),
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}


