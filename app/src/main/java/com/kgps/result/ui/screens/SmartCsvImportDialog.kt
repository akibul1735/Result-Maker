package com.kgps.result.ui.screens

import android.app.Activity
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kgps.result.BlankSheetCatalog
import com.kgps.result.BlankSheetQrMeta
import com.kgps.result.ClassResolver
import com.kgps.result.CsvImportAssistant
import com.kgps.result.CsvImportModule
import com.kgps.result.CsvPromptConfig
import com.kgps.result.CsvRowStatus
import com.kgps.result.Repo
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.ai.ConfirmedImageStore
import com.kgps.result.ai.MlKitDocumentScannerHelper
import com.kgps.result.ai.NormalizedCropQuad
import com.kgps.result.ai.SheetQrScanner
import com.kgps.result.ai.SheetScanDetection
import com.kgps.result.ai.VisionFilterMode
import com.kgps.result.ai.VisionImageOptimizer
import com.kgps.result.backup.XlsxImporter
import com.kgps.result.bn
import com.kgps.result.classShortBn
import com.kgps.result.cloud.SheetTemplateCache
import com.kgps.result.defaultSelectedColumnKeys
import com.kgps.result.ui.components.BatchDocumentCameraDialog
import com.kgps.result.ui.components.CameraCaptureMode
import com.kgps.result.ui.components.FullScreenImagePage
import com.kgps.result.ui.components.FullScreenImagePagerDialog
import com.kgps.result.ui.components.ImageCropDialog
import com.kgps.result.ui.components.PreAddImageReviewDialog
import com.kgps.result.ui.components.rememberGalleryPickerLauncher
import com.kgps.result.ui.components.rememberReviewPhotoCompareState
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class CsvImportTabMode(
    val id: String,
    val labelBn: String,
    val icon: ImageVector
) {
    AI_BRIDGE("ai", "ছবি ও AI", Icons.Rounded.QrCodeScanner),
    DIRECT_INPUT("paste", "পেস্ট / ফাইল", Icons.Rounded.ContentPaste),
    CUSTOM_PROMPT("custom", "কাস্টম শিট", Icons.Rounded.Tune)
}

@Composable
fun SmartCsvImportDialog(
    students: List<Student>,
    settings: Settings,
    defaultCls: Int,
    initialText: String,
    sessionState: CsvBridgeSessionState = CsvBridgeSessionState(),
    onSessionStateChange: (CsvBridgeSessionState) -> Unit = {},
    onResolveRemoteTemplate: suspend (String) -> BlankSheetQrMeta? = { null },
    onDismiss: () -> Unit,
    onImported: (Repo.CsvImportSummary) -> Unit,
    onImportedGroup: ((Repo.CsvImportSummary) -> Unit)? = null,
    onLogPreviewEdit: (
        cls: Int,
        roll: Int,
        studentName: String,
        fieldType: String,
        fieldKey: String,
        fieldLabelBn: String,
        oldValue: String,
        newValue: String
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onSaveRawImportText: (labelBn: String, rawText: String) -> Unit = { _, _ -> },
    onError: (String) -> Unit
) {
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var activeTab by remember(initialText) {
        mutableStateOf(
            if (initialText.isNotBlank()) CsvImportTabMode.DIRECT_INPUT else sessionState.activeTab
        )
    }
    var inPreview by remember { mutableStateOf(false) }

    val defaultPromptConfig = remember(defaultCls, settings.customFields) {
        val safeCls = defaultCls.coerceIn(1, 20)
        CsvPromptConfig(
            module = CsvImportModule.STUDENT_PROFILE,
            targetCls = safeCls,
            targetTerm = 1,
            selectedColumnKeys = defaultSelectedColumnKeys(
                module = CsvImportModule.STUDENT_PROFILE,
                targetCls = safeCls,
                targetTerm = 1,
                customFields = settings.customFields
            )
        )
    }
    var promptConfig by remember {
        mutableStateOf(sessionState.promptConfig ?: defaultPromptConfig)
    }
    var promptCopiedRecently by remember { mutableStateOf(false) }
    var lastCopiedPrompt by remember { mutableStateOf(sessionState.lastCopiedPrompt) }

    // Multi-Photo Document Scanner / Camera / Gallery -> QR Scan + Shareable FileProvider JPEG URIs
    var isScanningSheet by remember { mutableStateOf(false) }
    var scanProgressStepBn by remember { mutableStateOf<String?>(null) }
    var scannedBanner by remember { mutableStateOf<CsvScannedSheetBannerInfo?>(null) }
    var scannedWorkingDaysByTerm by remember { mutableStateOf<Map<Int, String>>(emptyMap()) }
    var showBatchCameraDialog by remember { mutableStateOf(false) }
    var attachedPhotos by remember { mutableStateOf(sessionState.attachedPhotos) }
    var selectedPhotoId by remember { mutableStateOf(sessionState.selectedPhotoId) }
    var activeGroupKey by remember { mutableStateOf(sessionState.activeGroupKey) }
    var groupDrafts by remember { mutableStateOf(sessionState.groupDrafts) }
    var shareBatchIndexByGroup by remember { mutableStateOf(sessionState.shareBatchIndexByGroup) }
    var filterMode by remember { mutableStateOf(sessionState.filterMode) }
    var attachImageWithShare by remember { mutableStateOf(sessionState.attachImageWithShare) }
    var cropTargetPhotoId by remember { mutableStateOf<String?>(null) }
    var zoomTargetPhotoId by remember { mutableStateOf<String?>(null) }
    val photoCompareState = rememberReviewPhotoCompareState()
    var cropPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var cropFromOriginal by remember { mutableStateOf(false) }
    var cropAutoDetectOnOpen by remember { mutableStateOf(false) }
    var cropDialogTitle by remember { mutableStateOf<String?>(null) }
    var pendingGalleryCropIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var pendingCropQueueTotal by remember { mutableStateOf(0) }

    // External AI Bridge state (Gemini / ChatGPT)
    var installedTargets by remember { mutableStateOf(ExternalAiBridgeHelper.detectInstalledTargets(ctx)) }
    var awaitingAiReturnFrom by remember { mutableStateOf(sessionState.awaitingAiReturnFrom) }
    var dismissedClipboardHash by remember { mutableStateOf<Int?>(null) }
    var detectedClipboardCsv by remember { mutableStateOf<String?>(null) }
    var detectedClipboardRowCount by remember { mutableStateOf(0) }

    val initialDraftKey = sessionState.activeGroupKey ?: CSV_UNGROUPED_KEY
    var rawText by remember(initialText) {
        mutableStateOf(
            if (initialText.isNotBlank()) initialText
            else sessionState.groupDrafts[initialDraftKey]?.rawText.orEmpty()
        )
    }
    var fallbackCls by remember(defaultCls) { mutableStateOf(defaultCls.coerceIn(1, 20)) }
    val parsedSheet = remember(rawText) {
        if (rawText.isBlank()) Repo.CsvParsedSheet(emptyList(), null, null, null, false, 0)
        else Repo.parseSmartCsvSheet(rawText)
    }
    var editedRowCells by remember(initialText) {
        mutableStateOf<Map<Int, List<String>>>(
            if (initialText.isBlank()) {
                sessionState.groupDrafts[initialDraftKey]?.editedRowCells.orEmpty()
            } else emptyMap()
        )
    }
    val parsedRows = remember(parsedSheet.rows, editedRowCells) {
        if (editedRowCells.isEmpty()) parsedSheet.rows
        else parsedSheet.rows.mapIndexed { idx, row ->
            if (idx == 0) row else editedRowCells[idx - 1] ?: row
        }
    }
    val cleanParsedRows = remember(parsedRows) {
        stripUncertaintyMarkersFromRows(parsedRows)
    }
    var contextSubjectKey by remember { mutableStateOf<String?>(null) }
    var contextTerm by remember { mutableStateOf<Int?>(null) }
    var sharedWorkingDaysByTerm by remember { mutableStateOf<Map<Int, String>>(emptyMap()) }

    val photoGroups = remember(attachedPhotos, settings.customClasses) {
        groupAttachedSheetPhotos(attachedPhotos, settings)
    }
    val resolvedActiveGroup = remember(photoGroups, activeGroupKey) {
        photoGroups.find { it.key == activeGroupKey } ?: photoGroups.firstOrNull()
    }
    val effectiveGroupKey = resolvedActiveGroup?.key ?: CSV_UNGROUPED_KEY
    val activeGroupPhotos = remember(attachedPhotos, resolvedActiveGroup) {
        if (resolvedActiveGroup == null) attachedPhotos
        else {
            val idSet = resolvedActiveGroup.photoIds.toSet()
            attachedPhotos.filter { it.id in idSet }
        }
    }
    val activeGroupShareBatchCount = remember(activeGroupPhotos.size) {
        shareBatchCount(activeGroupPhotos.size)
    }
    val activeGroupShareBatchIdx = remember(shareBatchIndexByGroup, effectiveGroupKey, activeGroupShareBatchCount) {
        if (activeGroupShareBatchCount <= 1) 0
        else (shareBatchIndexByGroup[effectiveGroupKey] ?: 0).coerceIn(0, activeGroupShareBatchCount - 1)
    }
    val activeGroupSharePhotos = remember(activeGroupPhotos, activeGroupShareBatchIdx) {
        sliceShareBatch(activeGroupPhotos, activeGroupShareBatchIdx)
    }
    val savedGroupKeys = remember(groupDrafts) {
        groupDrafts.filterValues { it.isSaved }.keys
    }

    fun applyGroupMetadataContext(group: CsvPhotoGroup?, customOverride: CsvPromptConfig? = null) {
        val meta = group?.meta
        if (customOverride != null) {
            promptConfig = customOverride
        } else if (meta != null) {
            promptConfig = CsvImportAssistant.configFromScannedSheetMeta(meta, settings, promptConfig)
        }
        if (meta != null) {
            fallbackCls = meta.cls.coerceIn(1, 20)
            contextSubjectKey = meta.subjectKey?.takeIf {
                it.isNotBlank() && it != BlankSheetCatalog.ALL_SUBJECTS_KEY
            }
            contextTerm = meta.term.takeIf { it in 1..3 }
            scannedWorkingDaysByTerm = meta.workingDaysByTerm
            sharedWorkingDaysByTerm = scannedWorkingDaysByTerm + parsedSheet.detectedWorkingDaysByTerm
            val det = group.primaryDetection ?: SheetScanDetection()
            scannedBanner = CsvScannedSheetBannerInfo(
                summaryBn = group.labelBn,
                detection = det,
                sourceLabelBn = group.primarySourceLabelBn.orEmpty().ifBlank { det.sourceLabelBn.ifBlank { "শীট QR" } }
            )
        } else {
            scannedBanner = null
            scannedWorkingDaysByTerm = emptyMap()
            sharedWorkingDaysByTerm = parsedSheet.detectedWorkingDaysByTerm
        }
    }

    fun switchToGroup(targetKey: String) {
        if (targetKey == effectiveGroupKey) return
        val currentDraft = groupDrafts[effectiveGroupKey] ?: CsvBridgeGroupDraft()
        val updatedDrafts = groupDrafts + (
            effectiveGroupKey to currentDraft.copy(
                rawText = rawText,
                editedRowCells = editedRowCells,
                promptConfigOverride = promptConfig
            )
            )
        groupDrafts = updatedDrafts
        activeGroupKey = targetKey
        val nextGroup = photoGroups.find { it.key == targetKey }
        val nextDraft = updatedDrafts[targetKey] ?: CsvBridgeGroupDraft()
        rawText = nextDraft.rawText
        editedRowCells = nextDraft.editedRowCells
        selectedPhotoId = nextGroup?.photoIds?.firstOrNull()
        applyGroupMetadataContext(nextGroup, nextDraft.promptConfigOverride)
        promptCopiedRecently = false
    }

    LaunchedEffect(resolvedActiveGroup?.key) {
        val g = resolvedActiveGroup
        if (g != null && activeGroupKey != g.key) {
            activeGroupKey = g.key
        }
        if (g != null && g.meta != null && scannedBanner?.summaryBn != g.labelBn) {
            val savedOverride = groupDrafts[g.key]?.promptConfigOverride
            applyGroupMetadataContext(g, savedOverride)
        }
        if (g != null && (selectedPhotoId == null || selectedPhotoId !in g.photoIds)) {
            selectedPhotoId = g.photoIds.firstOrNull()
        }
    }

    LaunchedEffect(
        attachedPhotos,
        selectedPhotoId,
        effectiveGroupKey,
        groupDrafts,
        rawText,
        editedRowCells,
        activeTab,
        filterMode,
        attachImageWithShare,
        promptConfig,
        awaitingAiReturnFrom,
        lastCopiedPrompt,
        shareBatchIndexByGroup
    ) {
        val currentDraft = (groupDrafts[effectiveGroupKey] ?: CsvBridgeGroupDraft()).copy(
            rawText = rawText,
            editedRowCells = editedRowCells,
            promptConfigOverride = promptConfig
        )
        val mergedDrafts = groupDrafts + (effectiveGroupKey to currentDraft)
        onSessionStateChange(
            CsvBridgeSessionState(
                attachedPhotos = attachedPhotos,
                selectedPhotoId = selectedPhotoId,
                activeGroupKey = effectiveGroupKey,
                groupDrafts = mergedDrafts,
                activeTab = activeTab,
                filterMode = filterMode,
                attachImageWithShare = attachImageWithShare,
                promptConfig = promptConfig,
                awaitingAiReturnFrom = awaitingAiReturnFrom,
                lastCopiedPrompt = lastCopiedPrompt,
                shareBatchIndexByGroup = shareBatchIndexByGroup
            )
        )
    }

    // Avoid synchronous Bitmap.recycle() on UI-bound thumbnails/previews while Compose RenderThread
    // finishes drawing exit frames; let GC reclaim released bitmaps safely.
    DisposableEffect(Unit) {
        onDispose { }
    }

    fun refreshClipboardDetection() {
        val clip = clipboard.getText()?.text.orEmpty()
        val isExtractable = ExternalAiBridgeHelper.looksLikeExtractableTableOrCsv(clip, lastCopiedPrompt)
        if (isExtractable && clip.hashCode() != dismissedClipboardHash && clip.trim() != rawText.trim()) {
            val rows = Repo.parseSmartCsvSheet(clip).rows
            detectedClipboardCsv = clip
            detectedClipboardRowCount = (rows.size - 1).coerceAtLeast(1)
        } else if (!isExtractable) {
            detectedClipboardCsv = null
            detectedClipboardRowCount = 0
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        installedTargets = ExternalAiBridgeHelper.detectInstalledTargets(ctx)
        refreshClipboardDetection()
    }

    LaunchedEffect(Unit) {
        refreshClipboardDetection()
    }

    fun removePhoto(photoId: String) {
        val idx = activeGroupPhotos.indexOfFirst { it.id == photoId }
        val remaining = attachedPhotos.filterNot { it.id == photoId }
        attachedPhotos = remaining
        val remainingInGroup = activeGroupPhotos.filterNot { it.id == photoId }
        if (selectedPhotoId == photoId) {
            selectedPhotoId = remainingInGroup.getOrNull(idx.coerceAtMost(remainingInGroup.lastIndex))?.id
                ?: remaining.firstOrNull()?.id
        }
        if (remaining.isEmpty()) {
            selectedPhotoId = null
            activeGroupKey = null
            scannedBanner = null
            scannedWorkingDaysByTerm = emptyMap()
            sharedWorkingDaysByTerm = parsedSheet.detectedWorkingDaysByTerm
        }
    }

    fun clearAllPhotos() {
        attachedPhotos = emptyList()
        selectedPhotoId = null
        activeGroupKey = null
        groupDrafts = emptyMap()
        shareBatchIndexByGroup = emptyMap()
        scannedBanner = null
        scannedWorkingDaysByTerm = emptyMap()
        sharedWorkingDaysByTerm = parsedSheet.detectedWorkingDaysByTerm
        onSessionStateChange(CsvBridgeSessionState())
    }

    fun togglePhotoConfirmed(photoId: String) {
        val target = attachedPhotos.find { it.id == photoId } ?: return
        val nextConfirmed = !target.isConfirmedAdded
        val label = scannedBanner?.summaryBn
            ?: "${classShortBn(fallbackCls)} · CSV ইমপোর্ট"
        val note = if (nextConfirmed) label else null
        attachedPhotos = attachedPhotos.map { p ->
            if (p.id == photoId) p.copy(isConfirmedAdded = nextConfirmed, confirmedNote = note) else p
        }
        val appCtx = ctx.applicationContext
        val hash = target.imageHash ?: return
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            if (nextConfirmed) {
                ConfirmedImageStore.markConfirmed(
                    context = appCtx,
                    hashes = listOf(hash),
                    labelBn = label,
                    rowCount = (parsedRows.size - 1).coerceAtLeast(0),
                    sourceType = "CSV_BRIDGE_MANUAL"
                )
            } else {
                ConfirmedImageStore.unmarkConfirmed(appCtx, hash)
            }
        }
    }

    fun closeCropDialog(clearQueue: Boolean = false) {
        cropTargetPhotoId = null
        cropPreviewBitmap = null
        cropFromOriginal = false
        cropAutoDetectOnOpen = false
        cropDialogTitle = null
        if (clearQueue) {
            pendingGalleryCropIds = emptyList()
            pendingCropQueueTotal = 0
        }
    }

    fun selectFilterMode(mode: VisionFilterMode) {
        if (filterMode == mode) return
        filterMode = mode
        val snapshot = attachedPhotos
        if (snapshot.isEmpty()) return
        scope.launch {
            isScanningSheet = true
            try {
                val rebuiltMap = withContext(Dispatchers.IO) {
                    snapshot.mapNotNull { photo ->
                        if (photo.masterCachePath.isBlank()) return@mapNotNull null
                        val rebuilt = ExternalAiBridgeHelper.rebuildShareFromMaster(
                            context = ctx,
                            masterCachePath = photo.masterCachePath,
                            filterMode = mode
                        ) ?: return@mapNotNull null
                        photo.id to rebuilt
                    }.toMap()
                }
                attachedPhotos = attachedPhotos.map { photo ->
                    val upd = rebuiltMap[photo.id]
                    if (upd != null) {
                        photo.copy(shareUri = upd.shareUri, thumbnail = upd.thumbnail)
                    } else photo
                }
                promptCopiedRecently = false
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                onError("ফিল্টার পরিবর্তন করতে সমস্যা হয়েছে")
            } finally {
                isScanningSheet = false
            }
        }
    }

    fun rotatePhoto(photoId: String) {
        val target = attachedPhotos.find { it.id == photoId } ?: return
        if (target.masterCachePath.isBlank()) return
        scope.launch {
            isScanningSheet = true
            try {
                val edited = withContext(Dispatchers.IO) {
                    ExternalAiBridgeHelper.rotateMasterInCache(
                        context = ctx,
                        masterCachePath = target.masterCachePath,
                        documentClean = filterMode.isEnhanced,
                        filterMode = filterMode
                    )
                } ?: return@launch
                var sharedForCrop = false
                try {
                    val det = withContext(Dispatchers.Default) {
                        runCatching { SheetQrScanner.decodeAllFromBitmap(edited.decodedMasterForQr) }
                            .getOrElse { SheetScanDetection() }
                    }
                    val cropPreview = if (cropTargetPhotoId == photoId) {
                        withContext(Dispatchers.Default) {
                            VisionImageOptimizer.scaleDownIfNeeded(edited.decodedMasterForQr, 2048)
                        }
                    } else null
                    val hasQr = target.hasQrMatch || det.detectedCount > 0
                    val srcLabel = target.qrSourceLabel ?: det.sourceLabelBn.takeIf { it.isNotBlank() }
                    attachedPhotos = attachedPhotos.map { p ->
                        if (p.id == photoId) {
                            p.copy(
                                shareUri = edited.shareUri,
                                thumbnail = edited.thumbnail,
                                masterCachePath = edited.masterCachePath,
                                hasEditBackup = true,
                                hasQrMatch = hasQr,
                                qrSourceLabel = srcLabel
                            )
                        } else p
                    }
                    if (cropPreview != null && !cropPreview.isRecycled) {
                        sharedForCrop = (cropPreview === edited.decodedMasterForQr)
                        cropPreviewBitmap = cropPreview
                    }
                } finally {
                    if (!sharedForCrop && !edited.decodedMasterForQr.isRecycled) {
                        edited.decodedMasterForQr.recycle()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                onError("ছবি ঘোরাতে সমস্যা হয়েছে")
            } finally {
                isScanningSheet = false
            }
        }
    }

    fun openCropPhoto(
        photoId: String,
        useOriginal: Boolean = false,
        autoDetect: Boolean = false,
        title: String? = null
    ) {
        val target = attachedPhotos.find { it.id == photoId } ?: return
        val decodePath = if (useOriginal && target.originalCachePath.isNotBlank()) {
            target.originalCachePath
        } else {
            target.masterCachePath
        }
        if (decodePath.isBlank()) return
        selectedPhotoId = photoId
        scope.launch {
            try {
                val preview = withContext(Dispatchers.IO) {
                    val master = ExternalAiBridgeHelper.decodeMasterBitmapForEdit(decodePath)
                        ?: return@withContext null
                    val scaled = VisionImageOptimizer.scaleDownIfNeeded(master, 2048)
                    if (scaled !== master && !master.isRecycled) master.recycle()
                    scaled
                } ?: run {
                    onError("ক্রপ করার জন্য ছবিটি পড়া যায়নি")
                    return@launch
                }
                if (!preview.isRecycled) {
                    cropTargetPhotoId = photoId
                    cropPreviewBitmap = preview
                    cropFromOriginal = useOriginal && target.originalCachePath.isNotBlank()
                    cropAutoDetectOnOpen = autoDetect
                    cropDialogTitle = title
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                onError("ক্রপ করার জন্য ছবিটি খোলা যায়নি")
            }
        }
    }

    fun applyQuadEditPhoto(
        photoId: String,
        rotate90Steps: Int,
        straightenDegrees: Float,
        cropQuad: NormalizedCropQuad,
        nextFilterMode: VisionFilterMode
    ) {
        val target = attachedPhotos.find { it.id == photoId } ?: return
        val wasCropFromOriginal = cropFromOriginal
        val remainingAfterThis = pendingGalleryCropIds.filterNot { it == photoId }
        val totalQueue = pendingCropQueueTotal.coerceAtLeast(remainingAfterThis.size + 1)
        pendingGalleryCropIds = remainingAfterThis
        if (remainingAfterThis.isEmpty()) {
            pendingCropQueueTotal = 0
        }
        closeCropDialog()
        val sourceCachePath = if (wasCropFromOriginal && target.originalCachePath.isNotBlank()) {
            target.originalCachePath
        } else {
            target.masterCachePath
        }
        if (sourceCachePath.isBlank()) return
        val filterChanged = nextFilterMode != filterMode
        if (filterChanged) {
            filterMode = nextFilterMode
        }
        scope.launch {
            isScanningSheet = true
            try {
                val edited = withContext(Dispatchers.IO) {
                    ExternalAiBridgeHelper.transformQuadMasterInCache(
                        context = ctx,
                        masterCachePath = sourceCachePath,
                        rotate90Steps = rotate90Steps,
                        straightenDegrees = straightenDegrees,
                        cropQuad = cropQuad,
                        filterMode = nextFilterMode
                    )
                } ?: return@launch
                try {
                    val det = withContext(Dispatchers.Default) {
                        runCatching { SheetQrScanner.decodeAllFromBitmap(edited.decodedMasterForQr) }
                            .getOrElse { SheetScanDetection() }
                    }
                    val resolvedAfterEdit = target.resolvedMeta ?: det.offlineQrMeta ?: det.bestLocalMeta
                    val hasQr = target.hasQrMatch || resolvedAfterEdit != null || det.detectedCount > 0
                    val srcLabel = target.qrSourceLabel ?: det.sourceLabelBn.takeIf { it.isNotBlank() }
                    val didGeometryChange = rotate90Steps % 4 != 0 ||
                        kotlin.math.abs(straightenDegrees) > 0.1f ||
                        !cropQuad.isFullFrame
                    attachedPhotos = attachedPhotos.map { p ->
                        if (p.id == photoId) {
                            p.copy(
                                shareUri = edited.shareUri,
                                thumbnail = edited.thumbnail,
                                masterCachePath = edited.masterCachePath,
                                hasEditBackup = if (wasCropFromOriginal) didGeometryChange else (p.hasEditBackup || didGeometryChange),
                                autoCleaned = if (wasCropFromOriginal) didGeometryChange else p.autoCleaned,
                                hasQrMatch = hasQr,
                                qrSourceLabel = srcLabel,
                                detection = if (det.detectedCount > 0) det else p.detection,
                                resolvedMeta = resolvedAfterEdit
                            )
                        } else p
                    }
                    promptCopiedRecently = false
                } finally {
                    if (!edited.decodedMasterForQr.isRecycled) {
                        edited.decodedMasterForQr.recycle()
                    }
                }
                if (filterChanged && attachedPhotos.size > 1) {
                    // Rebuild other attached sheets to match the newly chosen clarity filter
                    val rest = attachedPhotos.filter { it.id != photoId }
                    if (rest.isNotEmpty()) {
                        val rebuiltMap = withContext(Dispatchers.IO) {
                            rest.mapNotNull { photo ->
                                if (photo.masterCachePath.isBlank()) return@mapNotNull null
                                val rebuilt = ExternalAiBridgeHelper.rebuildShareFromMaster(
                                    context = ctx,
                                    masterCachePath = photo.masterCachePath,
                                    filterMode = nextFilterMode
                                ) ?: return@mapNotNull null
                                photo.id to rebuilt
                            }.toMap()
                        }
                        attachedPhotos = attachedPhotos.map { p ->
                            val upd = rebuiltMap[p.id]
                            if (upd != null) {
                                p.copy(shareUri = upd.shareUri, thumbnail = upd.thumbnail)
                            } else p
                        }
                    }
                }
                val nextQueueId = remainingAfterThis.firstOrNull()
                if (nextQueueId != null) {
                    val currentNumber = (totalQueue - remainingAfterThis.size + 1).coerceIn(1, totalQueue)
                    openCropPhoto(
                        photoId = nextQueueId,
                        useOriginal = true,
                        autoDetect = true,
                        title = "ছবি ক্রপ ও সোজা (${bn(currentNumber.toString())}/${bn(totalQueue.toString())})"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                onError("ছবি সম্পাদনা প্রয়োগ করতে সমস্যা হয়েছে")
            } finally {
                isScanningSheet = false
            }
        }
    }

    fun restorePhoto(photoId: String) {
        val target = attachedPhotos.find { it.id == photoId } ?: return
        if (target.originalCachePath.isBlank()) return
        scope.launch {
            isScanningSheet = true
            try {
                val rebuilt = withContext(Dispatchers.IO) {
                    ExternalAiBridgeHelper.rebuildShareFromMaster(
                        context = ctx,
                        masterCachePath = target.originalCachePath,
                        filterMode = filterMode
                    )
                } ?: return@launch
                val preview = if (cropTargetPhotoId == photoId) {
                    withContext(Dispatchers.IO) {
                        val orig = ExternalAiBridgeHelper.decodeMasterBitmapForEdit(target.originalCachePath)
                            ?: return@withContext null
                        val scaled = VisionImageOptimizer.scaleDownIfNeeded(orig, 2048)
                        if (scaled !== orig && !orig.isRecycled) orig.recycle()
                        scaled
                    }
                } else null
                attachedPhotos = attachedPhotos.map { p ->
                    if (p.id == photoId) {
                        p.copy(
                            shareUri = rebuilt.shareUri,
                            thumbnail = rebuilt.thumbnail,
                            masterCachePath = target.originalCachePath,
                            hasEditBackup = false,
                            autoCleaned = false
                        )
                    } else p
                }
                if (preview != null && !preview.isRecycled) {
                    cropPreviewBitmap = preview
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                onError("আসল ছবি পুনরুদ্ধার করা যায়নি")
            } finally {
                isScanningSheet = false
            }
        }
    }

    fun addAndScanSheetUris(
        uris: List<Uri>,
        fromDocumentScanner: Boolean = false
    ) {
        if (uris.isEmpty() || isScanningSheet) return
        val remainingSlots = (ExternalAiBridgeHelper.MAX_ATTACHED_PHOTOS - attachedPhotos.size).coerceAtLeast(0)
        if (remainingSlots == 0) {
            Toast.makeText(
                ctx,
                "সর্বোচ্চ ${bn(ExternalAiBridgeHelper.MAX_ATTACHED_PHOTOS.toString())}টি ছবি যুক্ত করা যাবে",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        val targetUris = uris.take(remainingSlots)
        val skippedCount = uris.size - targetUris.size

        scope.launch {
            isScanningSheet = true
            scanProgressStepBn = "ধাপ ১/৪: ছবি লোড ও ব্যাকআপ রাখা হচ্ছে..."
            try {
                val totalToAdd = targetUris.size
                val results = withContext(Dispatchers.IO) {
                    val templateCache = SheetTemplateCache(ctx)
                    targetUris.mapIndexedNotNull { idx, sourceUri ->
                        val pagePrefix = if (totalToAdd > 1) {
                            "পাতা ${bn((idx + 1).toString())}/${bn(totalToAdd.toString())} · "
                        } else ""
                        val effectiveFilter = if (fromDocumentScanner) VisionFilterMode.ORIGINAL else filterMode
                        val prepared = ExternalAiBridgeHelper.prepareShareableSheetImage(
                            context = ctx,
                            sourceUri = sourceUri,
                            maxDim = if (fromDocumentScanner) 2200 else 2400,
                            documentClean = effectiveFilter.isEnhanced,
                            filterMode = effectiveFilter,
                            skipAutoPreprocess = fromDocumentScanner,
                            onStepProgress = { msg ->
                                scope.launch(Dispatchers.Main) {
                                    scanProgressStepBn = "$pagePrefix$msg"
                                }
                            }
                        ) ?: return@mapIndexedNotNull null
                        try {
                            scope.launch(Dispatchers.Main) {
                                scanProgressStepBn = "${pagePrefix}ধাপ ৪/৪: অফলাইন/স্মার্ট QR কোড স্ক্যান হচ্ছে..."
                            }
                            val det = runCatching {
                                SheetQrScanner.decodeAllFromBitmap(prepared.fullBitmapForQr)
                            }.getOrElse { SheetScanDetection() }
                            val offline = det.offlineQrMeta
                            val tid = det.templateId?.trim()?.uppercase()?.takeIf { it.length >= 6 }
                            val cached = if (offline == null && tid != null) {
                                runCatching { templateCache.get(tid) }.getOrNull()
                            } else null
                            val imgHash = ConfirmedImageStore.computeUriHash(ctx, sourceUri)
                                ?: ConfirmedImageStore.computeFileHash(prepared.originalCachePath)
                            ProcessedPhotoScan(
                                shareUri = prepared.shareUri,
                                thumbnail = prepared.thumbnail,
                                masterCachePath = prepared.masterCachePath,
                                originalCachePath = prepared.originalCachePath,
                                autoCleanApplied = prepared.autoCleanApplied,
                                hasBackupForUndo = prepared.hasBackupForUndo,
                                detection = det,
                                cachedMeta = cached,
                                imageHash = imgHash
                            )
                        } finally {
                            if (!prepared.fullBitmapForQr.isRecycled) {
                                prepared.fullBitmapForQr.recycle()
                            }
                        }
                    }
                }

                if (results.isEmpty()) {
                    onError("নির্বাচিত ছবি পড়া যায়নি")
                    return@launch
                }

                // Resolve QR metadata per unique page templateId so distinct sheets auto-group
                var bestMeta: BlankSheetQrMeta? = null
                var bestDet: SheetScanDetection? = null
                var bestSourceLabel = ""
                val remoteMetaCache = mutableMapOf<String, BlankSheetQrMeta?>()

                val newPhotos = mutableListOf<AttachedSheetPhoto>()
                for (item in results) {
                    val det = item.detection
                    val offlineMeta = det.offlineQrMeta
                    val tid = det.templateId?.trim()?.uppercase()?.takeIf { it.length >= 6 }
                    val remoteMeta = if (offlineMeta == null && item.cachedMeta == null && tid != null) {
                        if (remoteMetaCache.containsKey(tid)) {
                            remoteMetaCache[tid]
                        } else {
                            runCatching { onResolveRemoteTemplate(tid) }.getOrNull().also {
                                remoteMetaCache[tid] = it
                            }
                        }
                    } else null
                    val meta = offlineMeta ?: item.cachedMeta ?: remoteMeta ?: det.bestLocalMeta
                    val hasQr = meta != null
                    val srcLabel = if (hasQr) {
                        when {
                            offlineMeta != null -> det.sourceLabelBn.ifBlank { "ডান QR" }
                            item.cachedMeta != null -> "${det.sourceLabelBn.ifBlank { "বাম/নিচের QR" }} · ক্যাশ"
                            remoteMeta != null -> "${det.sourceLabelBn.ifBlank { "বাম/নিচের QR" }} · ক্লাউড"
                            det.sourceLabelBn.isNotBlank() -> det.sourceLabelBn
                            else -> "শীট QR"
                        }
                    } else null

                    if (hasQr && bestMeta == null) {
                        bestMeta = meta
                        bestDet = det
                        bestSourceLabel = srcLabel.orEmpty()
                    }
                    val priorRecord = ConfirmedImageStore.getRecord(ctx, item.imageHash)
                    newPhotos += AttachedSheetPhoto(
                        id = UUID.randomUUID().toString(),
                        shareUri = item.shareUri,
                        thumbnail = item.thumbnail,
                        masterCachePath = item.masterCachePath,
                        originalCachePath = item.originalCachePath,
                        hasEditBackup = item.hasBackupForUndo,
                        autoCleaned = item.autoCleanApplied,
                        hasQrMatch = hasQr,
                        qrSourceLabel = srcLabel,
                        imageHash = item.imageHash,
                        isConfirmedAdded = priorRecord != null,
                        confirmedNote = priorRecord?.labelBn,
                        detection = det,
                        resolvedMeta = meta
                    )
                }

                val combinedPhotos = attachedPhotos + newPhotos
                val updatedGroups = groupAttachedSheetPhotos(combinedPhotos, settings)
                attachedPhotos = combinedPhotos
                if (activeGroupKey == null && bestMeta != null) {
                    activeGroupKey = buildCsvPhotoGroupKey(bestMeta)
                } else if (activeGroupKey == null && updatedGroups.isNotEmpty()) {
                    activeGroupKey = updatedGroups.first().key
                }
                if (selectedPhotoId == null && newPhotos.isNotEmpty()) {
                    selectedPhotoId = newPhotos.first().id
                }
                attachImageWithShare = true
                activeTab = CsvImportTabMode.AI_BRIDGE
                inPreview = false

                if (bestMeta != null && bestDet != null &&
                    (activeGroupKey == null || activeGroupKey == buildCsvPhotoGroupKey(bestMeta))
                ) {
                    val nextConfig = CsvImportAssistant.configFromScannedSheetMeta(bestMeta, settings, promptConfig)
                    promptConfig = nextConfig
                    fallbackCls = bestMeta.cls.coerceIn(1, 20)
                    contextSubjectKey = bestMeta.subjectKey?.takeIf {
                        it.isNotBlank() && it != BlankSheetCatalog.ALL_SUBJECTS_KEY
                    }
                    contextTerm = bestMeta.term.takeIf { it in 1..3 }
                    scannedWorkingDaysByTerm = bestMeta.workingDaysByTerm
                    sharedWorkingDaysByTerm = scannedWorkingDaysByTerm + parsedSheet.detectedWorkingDaysByTerm
                    scannedBanner = CsvScannedSheetBannerInfo(
                        summaryBn = CsvImportAssistant.buildScannedSheetSummaryBn(bestMeta, settings),
                        detection = bestDet,
                        sourceLabelBn = bestSourceLabel
                    )
                    promptCopiedRecently = false
                }

                val limitNote = if (skippedCount > 0) " (সর্বোচ্চ সীমায় ${bn(skippedCount.toString())}টি বাদ)" else ""
                val groupNote = if (updatedGroups.size > 1) " · ${bn(updatedGroups.size.toString())}টি আলাদা শীট গ্রুপ" else ""
                val msg = when {
                    bestMeta != null -> "${bn(newPhotos.size.toString())}টি ছবি যুক্ত — QR শনাক্ত ($bestSourceLabel)$groupNote!$limitNote"
                    scannedBanner != null -> "আরও ${bn(newPhotos.size.toString())}টি ছবি যুক্ত (মোট ${bn(combinedPhotos.size.toString())}টি)$groupNote$limitNote"
                    else -> "${bn(newPhotos.size.toString())}টি ছবি যুক্ত হয়েছে (QR না থাকলে নিচ থেকে শ্রেণি-বিষয় ঠিক করুন)$limitNote"
                }
                runCatching { Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show() }
                if (!fromDocumentScanner && newPhotos.isNotEmpty()) {
                    val queueIds = newPhotos.map { it.id }
                    pendingGalleryCropIds = queueIds
                    pendingCropQueueTotal = queueIds.size
                    val firstId = queueIds.first()
                    val firstTitle = if (queueIds.size > 1) {
                        "ছবি ক্রপ ও সোজা (${bn("1")}/${bn(queueIds.size.toString())})"
                    } else {
                        "ছবি ক্রপ ও সোজা (৪-কোণা মিলিয়ে নিন)"
                    }
                    openCropPhoto(
                        photoId = firstId,
                        useOriginal = true,
                        autoDetect = true,
                        title = firstTitle
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                onError("ছবি প্রস্তুত বা স্ক্যান করতে সমস্যা হয়েছে — আবার চেষ্টা করুন")
            } finally {
                isScanningSheet = false
                scanProgressStepBn = null
            }
        }
    }

    var pendingReviewGalleryUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    val galleryController = rememberGalleryPickerLauncher(
        maxMultiple = ExternalAiBridgeHelper.MAX_ATTACHED_PHOTOS,
        allowMultiple = true
    ) { uris ->
        if (uris.isNotEmpty()) {
            val remainingSlots = (ExternalAiBridgeHelper.MAX_ATTACHED_PHOTOS - attachedPhotos.size)
                .coerceAtLeast(1)
            pendingReviewGalleryUris = (pendingReviewGalleryUris + uris)
                .distinct()
                .take(remainingSlots)
        }
    }

    val documentScannerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val scannedUris = MlKitDocumentScannerHelper.extractScannedPageUris(result.data)
            if (scannedUris.isNotEmpty()) {
                addAndScanSheetUris(scannedUris, fromDocumentScanner = true)
            }
        }
    }

    val launchDocumentScanner: () -> Unit = {
        val remaining = (ExternalAiBridgeHelper.MAX_ATTACHED_PHOTOS - attachedPhotos.size).coerceAtLeast(0)
        if (remaining <= 0) {
            Toast.makeText(
                ctx,
                "সর্বোচ্চ ${bn(ExternalAiBridgeHelper.MAX_ATTACHED_PHOTOS.toString())}টি ছবি যুক্ত করা যাবে",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            MlKitDocumentScannerHelper.launchDocumentScanner(
                context = ctx,
                launcher = documentScannerLauncher,
                pageLimit = remaining,
                galleryImportAllowed = true,
                onPreparingStatus = { scanProgressStepBn = it },
                onUnsupportedOrError = {
                    Toast.makeText(
                        ctx,
                        "ডকুমেন্ট স্ক্যানার পাওয়া যায়নি — ক্যামেরা চালু হচ্ছে",
                        Toast.LENGTH_SHORT
                    ).show()
                    showBatchCameraDialog = true
                }
            )
        }
    }

    val launchManualSheetCamera: () -> Unit = {
        val remaining = (ExternalAiBridgeHelper.MAX_ATTACHED_PHOTOS - attachedPhotos.size).coerceAtLeast(0)
        if (remaining <= 0) {
            Toast.makeText(
                ctx,
                "সর্বোচ্চ ${bn(ExternalAiBridgeHelper.MAX_ATTACHED_PHOTOS.toString())}টি ছবি যুক্ত করা যাবে",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            showBatchCameraDialog = true
        }
    }
    val launchSheetGallery: () -> Unit = {
        val remaining = (ExternalAiBridgeHelper.MAX_ATTACHED_PHOTOS - attachedPhotos.size).coerceAtLeast(0)
        if (remaining <= 0) {
            Toast.makeText(
                ctx,
                "সর্বোচ্চ ${bn(ExternalAiBridgeHelper.MAX_ATTACHED_PHOTOS.toString())}টি ছবি যুক্ত করা যাবে",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            galleryController.launchPhotoPicker()
        }
    }

    fun pasteAndPreview(overrideText: String?) {
        val text = overrideText ?: clipboard.getText()?.text.orEmpty()
        if (text.isBlank()) {
            Toast.makeText(ctx, "ক্লিপবোর্ড ফাঁকা আছে — আগে AI থেকে উত্তর কপি করুন", Toast.LENGTH_SHORT).show()
            return
        }
        rawText = text
        editedRowCells = emptyMap()
        detectedClipboardCsv = null
        detectedClipboardRowCount = 0
        awaitingAiReturnFrom = null
        val rows = Repo.parseSmartCsvSheet(text).rows
        if (rows.size >= 2) {
            inPreview = true
        } else {
            activeTab = CsvImportTabMode.DIRECT_INPUT
            inPreview = false
            Toast.makeText(ctx, "টেক্সট পেস্ট হয়েছে — এডিটরে যাচাই করুন", Toast.LENGTH_SHORT).show()
        }
    }

    fun mergePasteAndPreview(
        overrideText: String?,
        currentColumns: List<Repo.CsvColMapping> = emptyList(),
        openPreview: Boolean = true
    ) {
        val incoming = overrideText ?: clipboard.getText()?.text.orEmpty()
        if (incoming.isBlank()) {
            Toast.makeText(ctx, "ক্লিপবোর্ড ফাঁকা আছে — আগে AI থেকে উত্তর কপি করুন", Toast.LENGTH_SHORT).show()
            return
        }
        if (rawText.isBlank()) {
            pasteAndPreview(incoming)
            return
        }
        val merged = mergeCsvBatchTexts(
            existingRaw = rawText,
            incomingRaw = incoming,
            columns = currentColumns,
            fallbackCls = fallbackCls
        )
        rawText = merged.mergedCsv
        editedRowCells = emptyMap()
        detectedClipboardCsv = null
        detectedClipboardRowCount = 0
        awaitingAiReturnFrom = null
        Toast.makeText(
            ctx,
            "মার্জ সম্পন্ন: নতুন ${bn(merged.addedRowCount.toString())} জন, আপডেট ${bn(merged.updatedRowCount.toString())} জন (মোট ${bn(merged.totalRowCount.toString())})",
            Toast.LENGTH_SHORT
        ).show()
        if (openPreview && merged.totalRowCount > 0) {
            inPreview = true
        }
    }

    LaunchedEffect(promptConfig.targetCls) {
        if (promptConfig.targetCls > 0 && parsedSheet.detectedCls == null) {
            fallbackCls = promptConfig.targetCls
        }
    }
    LaunchedEffect(parsedSheet, promptConfig.module, promptConfig.selectedSubjectKeys, scannedWorkingDaysByTerm) {
        parsedSheet.detectedCls?.let { fallbackCls = it }
        if (parsedSheet.detectedTerm != null) {
            contextTerm = parsedSheet.detectedTerm
        }
        if (parsedSheet.detectedSubjectKey != null) {
            contextSubjectKey = parsedSheet.detectedSubjectKey
        } else if (promptConfig.module == CsvImportModule.SUBJECT_ALL_TERMS) {
            contextSubjectKey = CsvImportAssistant.resolveSubjectForAllTerms(promptConfig).key
        } else if (promptConfig.module == CsvImportModule.TERM_MARKS && promptConfig.selectedSubjectKeys.size == 1) {
            contextSubjectKey = promptConfig.selectedSubjectKeys.first()
        }
        sharedWorkingDaysByTerm = scannedWorkingDaysByTerm + parsedSheet.detectedWorkingDaysByTerm
    }
    val promptFallbackTerm = if (promptConfig.module != CsvImportModule.STUDENT_PROFILE) {
        promptConfig.targetTerm.takeIf { it in 1..3 }
    } else null
    var columns by remember(parsedSheet.rows, contextSubjectKey, contextTerm, parsedSheet.detectedTerm, promptFallbackTerm, settings.customFields) {
        mutableStateOf(
            Repo.detectCsvColumns(
                rows = parsedSheet.rows,
                existingCustomFields = settings.customFields,
                contextSubjectKey = contextSubjectKey,
                contextTerm = parsedSheet.detectedTerm ?: contextTerm ?: promptFallbackTerm
            )
        )
    }

    var classOverrides by remember(rawText, settings.customClasses) {
        mutableStateOf<Map<String, ClassResolver.ClassOverride>>(emptyMap())
    }
    var selectedClassFilter by remember(rawText) { mutableStateOf<Int?>(null) }
    var userOverrodeSkipDuplicates by remember { mutableStateOf(false) }
    var skipDuplicates by remember {
        mutableStateOf(promptConfig.module == CsvImportModule.STUDENT_PROFILE)
    }
    LaunchedEffect(promptConfig.module) {
        if (!userOverrodeSkipDuplicates) {
            skipDuplicates = (promptConfig.module == CsvImportModule.STUDENT_PROFILE)
        }
    }

    val validationReport = remember(
        cleanParsedRows,
        columns,
        students,
        fallbackCls,
        sharedWorkingDaysByTerm,
        settings.customClasses,
        settings.customFields,
        classOverrides,
        skipDuplicates
    ) {
        CsvImportAssistant.validateCsvData(
            parsedRows = cleanParsedRows,
            columns = columns,
            existingStudents = students,
            fallbackCls = fallbackCls,
            sharedWorkingDaysByTerm = sharedWorkingDaysByTerm,
            customClasses = settings.customClasses,
            classOverrides = classOverrides,
            existingCustomFieldsCount = settings.customFields.size,
            skipExistingDuplicates = skipDuplicates
        )
    }

    val constraintChecks = remember(
        validationReport.rows,
        parsedRows,
        columns,
        fallbackCls,
        promptConfig.importScope,
        sharedWorkingDaysByTerm
    ) {
        if (validationReport.rows.isEmpty()) emptyMap()
        else {
            val dupByCls = validationReport.rows
                .filter { it.isDuplicateWithinCsv && it.resolvedCls != null && it.resolvedRoll != null }
                .groupBy({ it.resolvedCls!! }, { it.resolvedRoll!! })
                .mapValues { it.value.toSet() }
            validationReport.rows.associate { row ->
                val rawUnstripped = parsedRows.getOrNull(row.dataRowIndex + 1) ?: row.rawCells
                row.dataRowIndex to evaluateCsvRowWithSolver(
                    row = row,
                    rawUnstrippedCells = rawUnstripped,
                    columns = columns,
                    fallbackCls = fallbackCls,
                    scope = promptConfig.importScope,
                    sharedWorkingDaysByTerm = sharedWorkingDaysByTerm,
                    duplicateRollsByCls = dupByCls
                )
            }
        }
    }

    var selectedRowIndices by remember { mutableStateOf<Set<Int>>(emptySet()) }
    LaunchedEffect(rawText, columns, selectedClassFilter, skipDuplicates, classOverrides, fallbackCls) {
        if (selectedClassFilter != null &&
            validationReport.detectedClassSummaries.none { it.clsId == selectedClassFilter }
        ) {
            selectedClassFilter = null
        }
        selectedRowIndices = validationReport.rows
            .filter { row ->
                row.status != CsvRowStatus.ERROR &&
                    (selectedClassFilter == null || row.resolvedCls == selectedClassFilter) &&
                    !row.isDuplicateWithinCsv &&
                    (!skipDuplicates || !row.isDuplicateInExisting)
            }
            .map { it.dataRowIndex }
            .toSet()
    }
    var previewFilter by remember { mutableStateOf(CsvPreviewFilter.ALL) }

    var pendingTemplateContent by remember { mutableStateOf("") }
    val saveTemplateLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            try {
                ctx.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(("\uFEFF" + pendingTemplateContent).toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(ctx, "CSV টেমপ্লেট ফাইল সংরক্ষিত হয়েছে", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                onError("ফাইল সেভ করা যায়নি: ${e.message ?: "ত্রুটি"}")
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            XlsxImporter.readSpreadsheetAsText(ctx.contentResolver, uri)
                .onSuccess { loaded ->
                    rawText = loaded
                    editedRowCells = emptyMap()
                    if (Repo.parseSmartCsvSheet(loaded).rows.size >= 2) {
                        inPreview = true
                    } else {
                        activeTab = CsvImportTabMode.DIRECT_INPUT
                        Toast.makeText(ctx, "ফাইল লোড হয়েছে", Toast.LENGTH_SHORT).show()
                    }
                }
                .onFailure { e ->
                    onError("ফাইল পড়া যায়নি: ${e.message ?: "ত্রুটি"}")
                }
        }
    }

    val finalSummary = remember(
        cleanParsedRows,
        columns,
        selectedRowIndices,
        students,
        settings,
        fallbackCls,
        sharedWorkingDaysByTerm,
        classOverrides,
        selectedClassFilter,
        skipDuplicates
    ) {
        CsvImportAssistant.buildFilteredImportSummary(
            parsedRows = cleanParsedRows,
            columns = columns,
            selectedDataRowIndices = selectedRowIndices,
            existingStudents = students,
            existingSettings = settings,
            fallbackCls = fallbackCls,
            sharedWorkingDaysByTerm = sharedWorkingDaysByTerm,
            classOverrides = classOverrides,
            selectedClassFilter = selectedClassFilter,
            skipExistingDuplicates = skipDuplicates
        )
    }

    val comparePages = remember(activeGroupPhotos, filterMode) {
        activeGroupPhotos.mapIndexed { idx, photo ->
            FullScreenImagePage(
                id = photo.id,
                title = "পাতা ${bn((idx + 1).toString())}",
                subtitle = photo.qrSourceLabel ?: filterMode.labelBn,
                previewBitmap = photo.thumbnail?.takeIf { !it.isRecycled },
                versionKey = photo.shareUri to filterMode,
                recycleOnDispose = true,
                isConfirmedAdded = photo.isConfirmedAdded,
                confirmedNote = photo.confirmedNote,
                loader = {
                    runCatching {
                        VisionImageOptimizer.decodeUriBitmap(ctx, photo.shareUri, 2048)
                    }.getOrNull()
                }
            )
        }
    }

    LaunchedEffect(inPreview) {
        if (!inPreview && photoCompareState.isOpen) {
            photoCompareState.close()
        }
    }

    BackHandler {
        if (inPreview && photoCompareState.isOpen) {
            photoCompareState.close()
        } else if (inPreview) {
            inPreview = false
        } else {
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = SlateBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Compact Material 3 Header + Slim 3-Mode Tab Bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = if (inPreview) 2.dp else 12.dp,
                                    end = 4.dp,
                                    top = if (inPreview) 2.dp else 4.dp,
                                    bottom = if (inPreview) 2.dp else 2.dp
                                ),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (inPreview) {
                                    IconButton(
                                        onClick = { inPreview = false },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("csv_preview_back_btn")
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = "পেছনে যান",
                                            tint = SlateText,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                } else {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = TealPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Text(
                                    text = if (inPreview) {
                                        "প্রিভিউ (${bn(validationReport.totalRows.toString())} জন যাচাইকৃত)"
                                    } else {
                                        "স্মার্ট AI ও CSV ইমপোর্ট"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (inPreview) 14.sp else 15.5.sp,
                                    color = TealDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(if (inPreview) 36.dp else 40.dp)
                                    .testTag("csv_dialog_close_btn")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateText, modifier = Modifier.size(19.dp))
                            }
                        }

                        if (!inPreview) {
                            Surface(
                                color = SlateSurfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    CsvImportTabMode.entries.forEach { tab ->
                                        val selected = activeTab == tab
                                        Surface(
                                            color = if (selected) TealPrimary else Color.Transparent,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 36.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .testTag("csv_mode_tab_${tab.id}")
                                                .clickable { activeTab = tab }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    tab.icon,
                                                    contentDescription = null,
                                                    tint = if (selected) Color.White else SlateMuted,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    tab.labelBn,
                                                    fontSize = 11.5.sp,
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
                        HorizontalDivider(color = SlateOutline)
                    }
                }

                // Body (centered max 840.dp for tablet friendliness)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(max = 840.dp)
                            .fillMaxWidth()
                    ) {
                        if (inPreview) {
                            val classScopedTotal = if (selectedClassFilter == null) {
                                validationReport.totalRows
                            } else {
                                validationReport.rows.count { it.resolvedCls == selectedClassFilter }
                            }
                            val impactAdd = finalSummary?.addedCount ?: 0
                            val impactUpd = finalSummary?.updatedCount ?: 0
                            val impactSkip = (classScopedTotal - impactAdd - impactUpd).coerceAtLeast(0)

                            CsvStepPreviewAndSave(
                                report = validationReport,
                                selectedRowIndices = selectedRowIndices,
                                onToggleRow = { idx ->
                                    selectedRowIndices = if (selectedRowIndices.contains(idx)) {
                                        selectedRowIndices - idx
                                    } else {
                                        selectedRowIndices + idx
                                    }
                                },
                                onSelectAllValid = {
                                    selectedRowIndices = validationReport.rows
                                        .filter { row ->
                                            row.status != CsvRowStatus.ERROR &&
                                                (selectedClassFilter == null || row.resolvedCls == selectedClassFilter) &&
                                                !row.isDuplicateWithinCsv &&
                                                (!skipDuplicates || !row.isDuplicateInExisting)
                                        }
                                        .map { it.dataRowIndex }
                                        .toSet()
                                },
                                onClearSelection = { selectedRowIndices = emptySet() },
                                filter = previewFilter,
                                onFilterChange = { previewFilter = it },
                                onJumpToInput = {
                                    inPreview = false
                                    activeTab = CsvImportTabMode.DIRECT_INPUT
                                },
                                selectedClassFilter = selectedClassFilter,
                                onSelectedClassFilterChange = { selectedClassFilter = it },
                                skipDuplicates = skipDuplicates,
                                onSkipDuplicatesChange = {
                                    userOverrodeSkipDuplicates = true
                                    skipDuplicates = it
                                },
                                columns = columns,
                                existingStudents = students,
                                sharedWorkingDaysByTerm = sharedWorkingDaysByTerm,
                                onEditCell = { dataRowIdx, colIdx, newValue ->
                                    val baseRow = editedRowCells[dataRowIdx]
                                        ?: parsedSheet.rows.getOrNull(dataRowIdx + 1)
                                        ?: emptyList()
                                    val oldValue = baseRow.getOrNull(colIdx).orEmpty()
                                    val neededSize = maxOf(baseRow.size, colIdx + 1)
                                    val updatedRow = MutableList(neededSize) { i ->
                                        if (i == colIdx) newValue else baseRow.getOrNull(i).orEmpty()
                                    }
                                    editedRowCells = editedRowCells + (dataRowIdx to updatedRow)
                                    val prevRow = validationReport.rows.find { it.dataRowIndex == dataRowIdx }
                                    if (oldValue.trim() != newValue.trim()) {
                                        val colMap = columns.firstOrNull { it.colIndex == colIdx }
                                        val mappedType = when (colMap?.targetType) {
                                            "standard" -> "standard"
                                            "mark" -> "mark"
                                            else -> "text"
                                        }
                                        val mappedKey = colMap?.targetKey?.takeIf { it.isNotBlank() } ?: "col_$colIdx"
                                        val mappedLabel = colMap?.header?.takeIf { it.isNotBlank() }
                                            ?: com.kgps.result.ActivityChangeLogStore.friendlyFieldLabelBn(mappedType, mappedKey, settings)
                                        onLogPreviewEdit(
                                            prevRow?.resolvedCls ?: defaultCls,
                                            prevRow?.resolvedRoll ?: 0,
                                            prevRow?.resolvedName.orEmpty(),
                                            mappedType,
                                            mappedKey,
                                            mappedLabel,
                                            oldValue,
                                            newValue
                                        )
                                    }
                                    val wasSelected = selectedRowIndices.contains(dataRowIdx)
                                    if (!wasSelected) {
                                        if (prevRow != null && prevRow.status == CsvRowStatus.ERROR) {
                                            selectedRowIndices = selectedRowIndices + dataRowIdx
                                        }
                                    }
                                },
                                photoPages = comparePages,
                                preferredPhotoId = selectedPhotoId,
                                photoCompareState = photoCompareState,
                                onActivePhotoChanged = { pageId ->
                                    selectedPhotoId = pageId
                                },
                                onOpenFullScreenPhoto = { requestedId ->
                                    val targetId = requestedId ?: selectedPhotoId ?: attachedPhotos.firstOrNull()?.id
                                    if (targetId != null) {
                                        selectedPhotoId = targetId
                                        zoomTargetPhotoId = targetId
                                    }
                                },
                                impactAddedCount = impactAdd,
                                impactUpdatedCount = impactUpd,
                                impactSkippedCount = impactSkip,
                                constraintChecks = constraintChecks,
                                onMergeClipboard = { txt -> mergePasteAndPreview(txt, columns, openPreview = true) }
                            )
                        } else {
                            when (activeTab) {
                                CsvImportTabMode.AI_BRIDGE -> CsvAiBridgeTab(
                                    config = promptConfig,
                                    students = students,
                                    settings = settings,
                                    isScanningSheet = isScanningSheet || scanProgressStepBn != null,
                                    scanProgressStepBn = scanProgressStepBn,
                                    scannedBanner = scannedBanner,
                                    attachedPhotos = activeGroupPhotos,
                                    selectedPhotoId = selectedPhotoId,
                                    totalQueuedPhotos = attachedPhotos.size,
                                    photoGroups = photoGroups,
                                    activeGroupKey = effectiveGroupKey,
                                    savedGroupKeys = savedGroupKeys,
                                    activeGroupSavedNote = groupDrafts[effectiveGroupKey]?.takeIf { it.isSaved }?.savedSummaryBn,
                                    onSelectGroup = ::switchToGroup,
                                    shareBatchIndex = activeGroupShareBatchIdx,
                                    shareBatchCount = activeGroupShareBatchCount,
                                    shareBatchPhotoCount = activeGroupSharePhotos.size,
                                    onSelectShareBatch = { bIdx ->
                                        shareBatchIndexByGroup = shareBatchIndexByGroup + (effectiveGroupKey to bIdx)
                                    },
                                    hasExistingDraftRows = parsedRows.size >= 2,
                                    existingDraftRowCount = (parsedRows.size - 1).coerceAtLeast(0),
                                    documentClean = filterMode.isEnhanced,
                                    filterMode = filterMode,
                                    attachImageWithShare = attachImageWithShare,
                                    onAttachImageToggle = { attachImageWithShare = it },
                                    installedTargets = installedTargets,
                                    promptCopiedRecently = promptCopiedRecently,
                                    awaitingAiReturnFrom = awaitingAiReturnFrom,
                                    detectedClipboardCsv = detectedClipboardCsv,
                                    detectedClipboardRowCount = detectedClipboardRowCount,
                                    onScanDocument = launchDocumentScanner,
                                    onScanCamera = launchManualSheetCamera,
                                    onScanGallery = launchSheetGallery,
                                    onSelectPhoto = { selectedPhotoId = it },
                                    onToggleDocumentClean = { enabled -> selectFilterMode(VisionFilterMode.fromBoolean(enabled)) },
                                    onSelectFilterMode = ::selectFilterMode,
                                    onRotatePhoto = ::rotatePhoto,
                                    onOpenCropPhoto = ::openCropPhoto,
                                    onOpenZoomPhoto = { photoId ->
                                        selectedPhotoId = photoId
                                        zoomTargetPhotoId = photoId
                                    },
                                    onToggleConfirmedPhoto = ::togglePhotoConfirmed,
                                    onRestorePhoto = ::restorePhoto,
                                    onRemovePhoto = ::removePhoto,
                                    onClearAllPhotos = ::clearAllPhotos,
                                    onConfigChange = {
                                        promptConfig = it
                                        promptCopiedRecently = false
                                    },
                                    onLaunchExternalAi = { target, basePrompt ->
                                        val uris = activeGroupSharePhotos.map { it.shareUri }
                                        val effectivePrompt = ExternalAiBridgeHelper.buildPromptWithPhotoCount(
                                            basePrompt,
                                            if (attachImageWithShare) uris.size else 0
                                        )
                                        lastCopiedPrompt = effectivePrompt
                                        promptCopiedRecently = true
                                        val res = ExternalAiBridgeHelper.launchExternalAi(
                                            context = ctx,
                                            clipboard = clipboard,
                                            promptText = basePrompt,
                                            imageUris = uris,
                                            target = target,
                                            attachImages = attachImageWithShare
                                        )
                                        if (res.launched) {
                                            awaitingAiReturnFrom = target
                                        }
                                        Toast.makeText(ctx, res.messageBn, Toast.LENGTH_LONG).show()
                                    },
                                    onCopyPromptOnly = { txt ->
                                        clipboard.setText(AnnotatedString(txt))
                                        lastCopiedPrompt = txt
                                        promptCopiedRecently = true
                                        Toast.makeText(ctx, "AI প্রম্পট ক্লিপবোর্ডে কপি হয়েছে", Toast.LENGTH_SHORT).show()
                                    },
                                    onPasteAndPreview = ::pasteAndPreview,
                                    onMergePasteAndPreview = { txt -> mergePasteAndPreview(txt, columns, openPreview = true) },
                                    onDismissClipboardBanner = {
                                        dismissedClipboardHash = detectedClipboardCsv?.hashCode()
                                        detectedClipboardCsv = null
                                        detectedClipboardRowCount = 0
                                    },
                                    onOpenDirectEditor = { activeTab = CsvImportTabMode.DIRECT_INPUT },
                                    onOpenCustomTab = { activeTab = CsvImportTabMode.CUSTOM_PROMPT }
                                )

                                CsvImportTabMode.DIRECT_INPUT -> CsvStepInputAndMapping(
                                    rawText = rawText,
                                    onRawTextChange = {
                                        rawText = it
                                        editedRowCells = emptyMap()
                                    },
                                    parsedSheet = parsedSheet,
                                    parsedRows = parsedRows,
                                    columns = columns,
                                    onColumnsChange = { columns = it },
                                    fallbackCls = fallbackCls,
                                    onFallbackClsChange = { fallbackCls = it },
                                    contextTerm = contextTerm,
                                    onContextTermChange = { contextTerm = it },
                                    contextSubjectKey = contextSubjectKey,
                                    onContextSubjectKeyChange = { contextSubjectKey = it },
                                    sharedWorkingDaysByTerm = sharedWorkingDaysByTerm,
                                    onSharedWorkingDaysChange = { sharedWorkingDaysByTerm = it },
                                    settings = settings,
                                    classOverrides = classOverrides,
                                    onClassOverridesChange = { classOverrides = it },
                                    onPickFile = { filePicker.launch(arrayOf("*/*")) },
                                    onPasteClipboard = {
                                        val pasted = clipboard.getText()?.text.orEmpty()
                                        if (pasted.isBlank()) {
                                            Toast.makeText(ctx, "ক্লিপবোর্ড ফাঁকা আছে", Toast.LENGTH_SHORT).show()
                                        } else {
                                            rawText = pasted
                                            editedRowCells = emptyMap()
                                            detectedClipboardCsv = null
                                            Toast.makeText(ctx, "ক্লিপবোর্ড থেকে পেস্ট হয়েছে", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onGoToPreview = { inPreview = true },
                                    validationReport = validationReport,
                                    selectedClassFilter = selectedClassFilter,
                                    onSelectedClassFilterChange = { selectedClassFilter = it },
                                    skipDuplicates = skipDuplicates,
                                    onSkipDuplicatesChange = {
                                        userOverrodeSkipDuplicates = true
                                        skipDuplicates = it
                                    },
                                    scannedBanner = scannedBanner,
                                    detectedClipboardCsv = detectedClipboardCsv,
                                    detectedClipboardRowCount = detectedClipboardRowCount,
                                    onUseDetectedClipboard = ::pasteAndPreview,
                                    onDismissClipboardBanner = {
                                        dismissedClipboardHash = detectedClipboardCsv?.hashCode()
                                        detectedClipboardCsv = null
                                    },
                                    onMergeClipboard = { txt -> mergePasteAndPreview(txt, columns, openPreview = false) }
                                )

                                CsvImportTabMode.CUSTOM_PROMPT -> CsvCustomPromptAndTemplateTab(
                                    config = promptConfig,
                                    students = students,
                                    settings = settings,
                                    promptCopiedRecently = promptCopiedRecently,
                                    onConfigChange = {
                                        promptConfig = it
                                        promptCopiedRecently = false
                                    },
                                    onCopyPrompt = { txt ->
                                        clipboard.setText(AnnotatedString(txt))
                                        lastCopiedPrompt = txt
                                        promptCopiedRecently = true
                                        Toast.makeText(ctx, "AI প্রম্পট ক্লিপবোর্ডে কপি হয়েছে", Toast.LENGTH_SHORT).show()
                                    },
                                    onCopyHeaderOnly = { hdr ->
                                        clipboard.setText(AnnotatedString(hdr))
                                        Toast.makeText(ctx, "শুধু হেডার লাইন কপি হয়েছে", Toast.LENGTH_SHORT).show()
                                    },
                                    onCopyRosterTemplate = { csvTxt, isRoster ->
                                        clipboard.setText(AnnotatedString(csvTxt))
                                        Toast.makeText(
                                            ctx,
                                            if (isRoster) "রোল-নামসহ শিট কপি হয়েছে" else "ফাঁকা টেমপ্লেট কপি হয়েছে",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    onSaveTemplateFile = { csvTxt ->
                                        pendingTemplateContent = csvTxt
                                        val safeName = if (promptConfig.module == CsvImportModule.SUBJECT_ALL_TERMS) {
                                            val subKey = CsvImportAssistant.resolveSubjectForAllTerms(promptConfig).key
                                            "class_${promptConfig.targetCls}_${subKey}_3terms.csv"
                                        } else {
                                            "kgps_import_template.csv"
                                        }
                                        saveTemplateLauncher.launch(safeName)
                                    },
                                    onOpenAiBridge = { activeTab = CsvImportTabMode.AI_BRIDGE },
                                    onGoToPasteTab = { activeTab = CsvImportTabMode.DIRECT_INPUT }
                                )
                            }
                        }
                    }
                }

                // Compact Bottom Action Bar
                if (inPreview || parsedRows.size >= 2) {
                    HorizontalDivider(color = SlateOutline)
                    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 3.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (inPreview) {
                                OutlinedButton(
                                    onClick = { inPreview = false },
                                    shape = RoundedCornerShape(9.dp),
                                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .testTag("csv_prev_step_btn")
                                ) {
                                    Text("← ফিরে যান", fontSize = 12.sp)
                                }
                                Spacer(Modifier.width(8.dp))
                                val selectedValidCount = finalSummary?.let { it.addedCount + it.updatedCount } ?: 0
                                val canSave = finalSummary != null &&
                                    !validationReport.hasMissingRollOrNameMapping &&
                                    selectedValidCount > 0
                                Button(
                                    onClick = {
                                        val summary = finalSummary ?: return@Button
                                        val targetPhotoIds = activeGroupPhotos.map { it.id }.toSet()
                                        val hashes = activeGroupPhotos.mapNotNull { it.imageHash }
                                        val labelBn = scannedBanner?.summaryBn
                                            ?: "${classShortBn(fallbackCls)} · ${bn(selectedValidCount.toString())} জন"
                                        attachedPhotos = attachedPhotos.map { p ->
                                            if (targetPhotoIds.isEmpty() || p.id in targetPhotoIds) {
                                                p.copy(isConfirmedAdded = true, confirmedNote = labelBn)
                                            } else p
                                        }
                                        if (hashes.isNotEmpty()) {
                                            val appCtx = ctx.applicationContext
                                            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                                                ConfirmedImageStore.markConfirmed(
                                                    context = appCtx,
                                                    hashes = hashes,
                                                    labelBn = labelBn,
                                                    rowCount = selectedValidCount,
                                                    sourceType = "CSV_BRIDGE"
                                                )
                                            }
                                        }
                                        if (rawText.isNotBlank()) {
                                            onSaveRawImportText(labelBn, rawText)
                                        }
                                        val updatedDrafts = groupDrafts + (
                                            effectiveGroupKey to (groupDrafts[effectiveGroupKey] ?: CsvBridgeGroupDraft()).copy(
                                                rawText = rawText,
                                                editedRowCells = editedRowCells,
                                                promptConfigOverride = promptConfig,
                                                isSaved = true,
                                                savedSummaryBn = labelBn
                                            )
                                            )
                                        groupDrafts = updatedDrafts
                                        val nextUnsaved = photoGroups.firstOrNull {
                                            it.key != effectiveGroupKey && updatedDrafts[it.key]?.isSaved != true
                                        }
                                        if (photoGroups.size > 1 && nextUnsaved != null && onImportedGroup != null) {
                                            onImportedGroup(summary)
                                            activeGroupKey = nextUnsaved.key
                                            val nextDraft = updatedDrafts[nextUnsaved.key] ?: CsvBridgeGroupDraft()
                                            rawText = nextDraft.rawText
                                            editedRowCells = nextDraft.editedRowCells
                                            selectedPhotoId = nextUnsaved.photoIds.firstOrNull()
                                            applyGroupMetadataContext(nextUnsaved, nextDraft.promptConfigOverride)
                                            inPreview = false
                                            activeTab = CsvImportTabMode.AI_BRIDGE
                                            promptCopiedRecently = false
                                            Toast.makeText(
                                                ctx,
                                                "গ্রুপ সেভ হয়েছে — পরের শীট প্রস্তুত: ${nextUnsaved.shortLabelBn}",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        } else {
                                            onSessionStateChange(CsvBridgeSessionState())
                                            onImported(summary)
                                        }
                                    },
                                    enabled = canSave,
                                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                    shape = RoundedCornerShape(9.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 38.dp)
                                        .testTag("csv_confirm_import_btn")
                                ) {
                                    Text(
                                        if (selectedValidCount > 0) {
                                            "চূড়ান্ত সেভ (${bn(selectedValidCount.toString())} জন)"
                                        } else {
                                            "চূড়ান্ত সেভ"
                                        },
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else {
                                val dataRowCount = (parsedRows.size - 1).coerceAtLeast(0)
                                Text(
                                    "✓ ${bn(dataRowCount.toString())}টি সারি প্রস্তুত",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TealDark,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = { inPreview = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .heightIn(min = 42.dp)
                                        .testTag("csv_next_to_preview_btn")
                                ) {
                                    Text("প্রিভিউ ও সেভ →", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
        if (showBatchCameraDialog) {
            val maxCamPhotos = (ExternalAiBridgeHelper.MAX_ATTACHED_PHOTOS - attachedPhotos.size).coerceAtLeast(1)
            BatchDocumentCameraDialog(
                maxPhotos = maxCamPhotos,
                initialMode = if (attachedPhotos.isNotEmpty() && maxCamPhotos > 1) {
                    CameraCaptureMode.BATCH
                } else {
                    CameraCaptureMode.SINGLE
                },
                onPhotosCaptured = { capturedUris ->
                    showBatchCameraDialog = false
                    if (capturedUris.isNotEmpty()) {
                        addAndScanSheetUris(capturedUris)
                    }
                },
                onDismiss = { showBatchCameraDialog = false }
            )
        }
        val zoomPhotoId = zoomTargetPhotoId
        if (zoomPhotoId != null && comparePages.isNotEmpty()) {
            val initialZoomIdx = comparePages.indexOfFirst { it.id == zoomPhotoId }.coerceAtLeast(0)
            FullScreenImagePagerDialog(
                pages = comparePages,
                initialPageIndex = initialZoomIdx,
                onPageSettled = { pageId, _ ->
                    selectedPhotoId = pageId
                },
                onRotatePage = { pageId ->
                    rotatePhoto(pageId)
                },
                onOpenCropPage = { pageId ->
                    zoomTargetPhotoId = null
                    openCropPhoto(pageId)
                },
                onToggleConfirmPage = ::togglePhotoConfirmed,
                onDismiss = { zoomTargetPhotoId = null }
            )
        }
        if (pendingReviewGalleryUris.isNotEmpty()) {
            val remainingSlots = (ExternalAiBridgeHelper.MAX_ATTACHED_PHOTOS - attachedPhotos.size)
                .coerceAtLeast(1)
            PreAddImageReviewDialog(
                uris = pendingReviewGalleryUris,
                maxSelectable = remainingSlots,
                onPickMore = if (pendingReviewGalleryUris.size < remainingSlots) {
                    { galleryController.launchPhotoPicker() }
                } else null,
                onConfirmAdd = { chosenUris ->
                    pendingReviewGalleryUris = emptyList()
                    if (chosenUris.isNotEmpty()) {
                        addAndScanSheetUris(chosenUris)
                    }
                },
                onDismiss = { pendingReviewGalleryUris = emptyList() }
            )
        }
        val targetCropId = cropTargetPhotoId
        val targetCropBmp = cropPreviewBitmap?.takeIf { !it.isRecycled }
        if (targetCropId != null && targetCropBmp != null) {
            val targetPhoto = attachedPhotos.find { it.id == targetCropId }
            androidx.compose.runtime.key(targetCropId, cropFromOriginal) {
                ImageCropDialog(
                    bitmap = targetCropBmp,
                    canRestoreOriginal = !cropFromOriginal && targetPhoto?.hasEditBackup == true,
                    initialFilterMode = filterMode,
                    autoDetectOnOpen = cropAutoDetectOnOpen,
                    titleOverride = cropDialogTitle,
                    onRotate90 = { rotatePhoto(targetCropId) },
                    onRestoreOriginal = { restorePhoto(targetCropId) },
                    onApplyQuadEdit = { rot90, deg, quad, nextMode ->
                        applyQuadEditPhoto(targetCropId, rot90, deg, quad, nextMode)
                    },
                    onDismiss = { closeCropDialog(clearQueue = true) }
                )
            }
        }
    }
}

private data class ProcessedPhotoScan(
    val shareUri: Uri,
    val thumbnail: Bitmap,
    val masterCachePath: String,
    val originalCachePath: String,
    val autoCleanApplied: Boolean = false,
    val hasBackupForUndo: Boolean = false,
    val detection: SheetScanDetection,
    val cachedMeta: BlankSheetQrMeta?,
    val imageHash: String? = null
)
