package com.kgps.result.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.kgps.result.ai.SheetQrScanner
import com.kgps.result.backup.XlsxImporter
import com.kgps.result.bn
import com.kgps.result.cloud.SheetTemplateCache
import com.kgps.result.defaultSelectedColumnKeys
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class CsvImportTabMode(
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
    onResolveRemoteTemplate: suspend (String) -> BlankSheetQrMeta? = { null },
    onDismiss: () -> Unit,
    onImported: (Repo.CsvImportSummary) -> Unit,
    onError: (String) -> Unit
) {
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var activeTab by remember(initialText) {
        mutableStateOf(
            if (initialText.isNotBlank()) CsvImportTabMode.DIRECT_INPUT else CsvImportTabMode.AI_BRIDGE
        )
    }
    var inPreview by remember { mutableStateOf(false) }

    var promptConfig by remember(defaultCls, settings.customFields) {
        val safeCls = defaultCls.coerceIn(1, 20)
        mutableStateOf(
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
        )
    }
    var promptCopiedRecently by remember { mutableStateOf(false) }
    var lastCopiedPrompt by remember { mutableStateOf("") }

    // Camera / Gallery -> QR Scan + Shareable FileProvider JPEG URI
    var isScanningSheet by remember { mutableStateOf(false) }
    var scannedBanner by remember { mutableStateOf<CsvScannedSheetBannerInfo?>(null) }
    var scannedWorkingDaysByTerm by remember { mutableStateOf<Map<Int, String>>(emptyMap()) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var sheetPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var sheetShareUri by remember { mutableStateOf<Uri?>(null) }
    var attachImageWithShare by remember { mutableStateOf(true) }

    // External AI Bridge state (Gemini / ChatGPT)
    var installedTargets by remember { mutableStateOf(ExternalAiBridgeHelper.detectInstalledTargets(ctx)) }
    var awaitingAiReturnFrom by remember { mutableStateOf<ExternalAiTarget?>(null) }
    var dismissedClipboardHash by remember { mutableStateOf<Int?>(null) }
    var detectedClipboardCsv by remember { mutableStateOf<String?>(null) }
    var detectedClipboardRowCount by remember { mutableStateOf(0) }

    var rawText by remember(initialText) { mutableStateOf(initialText) }
    var fallbackCls by remember(defaultCls) { mutableStateOf(defaultCls.coerceIn(1, 20)) }
    val parsedSheet = remember(rawText) {
        if (rawText.isBlank()) Repo.CsvParsedSheet(emptyList(), null, null, null, false, 0)
        else Repo.parseSmartCsvSheet(rawText)
    }
    val parsedRows = parsedSheet.rows
    var contextSubjectKey by remember { mutableStateOf<String?>(null) }
    var contextTerm by remember { mutableStateOf<Int?>(null) }
    var sharedWorkingDaysByTerm by remember { mutableStateOf<Map<Int, String>>(emptyMap()) }

    DisposableEffect(Unit) {
        onDispose {
            val old = sheetPreviewBitmap
            sheetPreviewBitmap = null
            if (old != null && !old.isRecycled) {
                old.recycle()
            }
        }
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

    fun clearSheetPhoto() {
        val old = sheetPreviewBitmap
        sheetPreviewBitmap = null
        if (old != null && !old.isRecycled) old.recycle()
        sheetShareUri = null
        scannedBanner = null
        scannedWorkingDaysByTerm = emptyMap()
        sharedWorkingDaysByTerm = parsedSheet.detectedWorkingDaysByTerm
    }

    fun scanSheetUri(uri: Uri) {
        if (isScanningSheet) return
        scope.launch {
            isScanningSheet = true
            try {
                val (bmp, shareUri, detection, cachedMeta) = withContext(Dispatchers.IO) {
                    val (decoded, preparedShareUri) = ExternalAiBridgeHelper.prepareShareableSheetImage(ctx, uri, 2600)
                    if (decoded == null) {
                        QuadScanResult(null, null, com.kgps.result.ai.SheetScanDetection(), null)
                    } else {
                        val det = SheetQrScanner.decodeAllFromBitmap(decoded)
                        val offline = det.offlineQrMeta
                        val tid = det.templateId?.trim()?.uppercase()?.takeIf { it.length >= 6 }
                        val cached = if (offline == null && tid != null) {
                            SheetTemplateCache(ctx).get(tid)
                        } else null
                        QuadScanResult(decoded, preparedShareUri, det, cached)
                    }
                }
                if (bmp == null) {
                    onError("ছবিটি পড়া যায়নি")
                    return@launch
                }

                val oldBmp = sheetPreviewBitmap
                sheetPreviewBitmap = bmp
                if (oldBmp != null && oldBmp != bmp && !oldBmp.isRecycled) {
                    oldBmp.recycle()
                }
                sheetShareUri = shareUri
                attachImageWithShare = (shareUri != null)

                val offlineMeta = detection.offlineQrMeta
                val tid = detection.templateId?.trim()?.uppercase()?.takeIf { it.length >= 6 }
                val remoteMeta = if (offlineMeta == null && cachedMeta == null && tid != null) {
                    runCatching { onResolveRemoteTemplate(tid) }.getOrNull()
                } else null

                val resolvedMeta = offlineMeta ?: cachedMeta ?: remoteMeta ?: detection.bestLocalMeta
                if (resolvedMeta != null) {
                    val nextConfig = CsvImportAssistant.configFromScannedSheetMeta(resolvedMeta, settings, promptConfig)
                    promptConfig = nextConfig
                    fallbackCls = resolvedMeta.cls.coerceIn(1, 20)
                    contextSubjectKey = resolvedMeta.subjectKey?.takeIf {
                        it.isNotBlank() && it != BlankSheetCatalog.ALL_SUBJECTS_KEY
                    }
                    contextTerm = resolvedMeta.term.takeIf { it in 1..3 }
                    scannedWorkingDaysByTerm = resolvedMeta.workingDaysByTerm
                    sharedWorkingDaysByTerm = scannedWorkingDaysByTerm + parsedSheet.detectedWorkingDaysByTerm

                    val srcLabel = when {
                        offlineMeta != null -> detection.sourceLabelBn.ifBlank { "ডান QR" }
                        cachedMeta != null -> "${detection.sourceLabelBn.ifBlank { "বাম/নিচের QR" }} · ক্যাশ"
                        remoteMeta != null -> "${detection.sourceLabelBn.ifBlank { "বাম/নিচের QR" }} · ক্লাউড"
                        detection.sourceLabelBn.isNotBlank() -> detection.sourceLabelBn
                        else -> "শীট QR"
                    }
                    scannedBanner = CsvScannedSheetBannerInfo(
                        summaryBn = CsvImportAssistant.buildScannedSheetSummaryBn(resolvedMeta, settings),
                        detection = detection,
                        sourceLabelBn = srcLabel
                    )
                    promptCopiedRecently = false
                    activeTab = CsvImportTabMode.AI_BRIDGE
                    inPreview = false
                    Toast.makeText(ctx, "শীট শনাক্ত ($srcLabel) — ছবি ও প্রম্পট প্রস্তুত!", Toast.LENGTH_SHORT).show()
                } else {
                    scannedBanner = null
                    activeTab = CsvImportTabMode.AI_BRIDGE
                    inPreview = false
                    val msg = if (tid != null) {
                        "ছবি যুক্ত হয়েছে — QR আইডি ($tid) পাওয়া গেছে, তবে ক্যাশ/ক্লাউডে মেলেনি। নিচ থেকে শ্রেণি-বিষয় মিলিয়ে AI-তে পাঠান।"
                    } else {
                        "ছবি সংযুক্ত হয়েছে — QR কোড মেলেনি, নিচ থেকে শ্রেণি-বিষয় ঠিক করে AI-তে পাঠান।"
                    }
                    Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
                }
            } finally {
                isScanningSheet = false
            }
        }
    }

    // Zero-permission Photo Picker primary, with GetContent fallback
    val sheetPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) scanSheetUri(uri)
    }

    val sheetGalleryFallback = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) scanSheetUri(uri)
    }

    val sheetCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            scanSheetUri(uri)
        }
    }

    val launchSheetCamera: () -> Unit = {
        runCatching {
            val uri = ExternalAiBridgeHelper.createScanTempUri(ctx)
            pendingCameraUri = uri
            sheetCameraLauncher.launch(uri)
        }.onFailure { e ->
            onError("ক্যামেরা চালু করা যায়নি: ${e.message ?: "ত্রুটি"}")
        }
    }
    val launchSheetGallery: () -> Unit = {
        runCatching {
            sheetPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }.onFailure {
            runCatching { sheetGalleryFallback.launch("image/*") }
                .onFailure { err -> onError("গ্যালারি খোলা যায়নি: ${err.message ?: "ত্রুটি"}") }
        }
    }

    fun pasteAndPreview(overrideText: String?) {
        val text = overrideText ?: clipboard.getText()?.text.orEmpty()
        if (text.isBlank()) {
            Toast.makeText(ctx, "ক্লিপবোর্ড ফাঁকা আছে — আগে AI থেকে উত্তর কপি করুন", Toast.LENGTH_SHORT).show()
            return
        }
        rawText = text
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
    var columns by remember(parsedRows, contextSubjectKey, contextTerm, parsedSheet.detectedTerm, promptFallbackTerm, settings.customFields) {
        mutableStateOf(
            Repo.detectCsvColumns(
                rows = parsedRows,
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
        parsedRows,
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
            parsedRows = parsedRows,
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

    var selectedRowIndices by remember { mutableStateOf<Set<Int>>(emptySet()) }
    LaunchedEffect(validationReport, selectedClassFilter, skipDuplicates) {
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
        parsedRows,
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
            parsedRows = parsedRows,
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

    BackHandler {
        if (inPreview) {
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
                // Edge-to-edge spacious Material 3 header + 3-Tab Mode Switcher
                Surface(
                    color = Color.White,
                    shadowElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = if (inPreview) 6.dp else 16.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (inPreview) {
                                    IconButton(
                                        onClick = { inPreview = false },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("csv_preview_back_btn")
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = "পেছনে যান",
                                            tint = SlateText
                                        )
                                    }
                                } else {
                                    Surface(
                                        color = TealSoft,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = TealPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                                Column {
                                    Text(
                                        if (inPreview) "ভ্যালিডেশন ও চূড়ান্ত প্রিভিউ" else "স্মার্ট AI ও CSV ইমপোর্ট",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp,
                                        color = SlateText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        when {
                                            inPreview -> "${bn(validationReport.totalRows.toString())} জন শিক্ষার্থী যাচাইকৃত"
                                            scannedBanner != null -> scannedBanner!!.summaryBn
                                            else -> "ক্যামেরা · Gemini / ChatGPT · এক্সেল"
                                        },
                                        fontSize = 11.5.sp,
                                        color = if (scannedBanner != null) TealDark else SlateMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("csv_dialog_close_btn")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateText)
                            }
                        }

                        if (!inPreview) {
                            Surface(
                                color = SlateSurfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    CsvImportTabMode.entries.forEach { tab ->
                                        val selected = activeTab == tab
                                        Surface(
                                            color = if (selected) TealPrimary else Color.Transparent,
                                            shape = RoundedCornerShape(9.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 42.dp)
                                                .clip(RoundedCornerShape(9.dp))
                                                .testTag("csv_mode_tab_${tab.id}")
                                                .clickable { activeTab = tab }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    tab.icon,
                                                    contentDescription = null,
                                                    tint = if (selected) Color.White else SlateMuted,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(Modifier.width(5.dp))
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
                                }
                            )
                        } else {
                            when (activeTab) {
                                CsvImportTabMode.AI_BRIDGE -> CsvAiBridgeTab(
                                    config = promptConfig,
                                    students = students,
                                    settings = settings,
                                    isScanningSheet = isScanningSheet,
                                    scannedBanner = scannedBanner,
                                    sheetPreviewBitmap = sheetPreviewBitmap,
                                    sheetShareUri = sheetShareUri,
                                    attachImageWithShare = attachImageWithShare,
                                    onAttachImageToggle = { attachImageWithShare = it },
                                    installedTargets = installedTargets,
                                    promptCopiedRecently = promptCopiedRecently,
                                    awaitingAiReturnFrom = awaitingAiReturnFrom,
                                    detectedClipboardCsv = detectedClipboardCsv,
                                    detectedClipboardRowCount = detectedClipboardRowCount,
                                    onScanCamera = launchSheetCamera,
                                    onScanGallery = launchSheetGallery,
                                    onClearSheetPhoto = ::clearSheetPhoto,
                                    onConfigChange = {
                                        promptConfig = it
                                        promptCopiedRecently = false
                                    },
                                    onLaunchExternalAi = { target, promptText ->
                                        lastCopiedPrompt = promptText
                                        promptCopiedRecently = true
                                        val res = ExternalAiBridgeHelper.launchExternalAi(
                                            context = ctx,
                                            clipboard = clipboard,
                                            promptText = promptText,
                                            imageUri = sheetShareUri,
                                            target = target,
                                            attachImage = attachImageWithShare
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
                                    onRawTextChange = { rawText = it },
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
                                    }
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

                // Clean Pinned Bottom Action Bar (shown only when in Preview or when valid rows exist to preview)
                if (inPreview || parsedRows.size >= 2) {
                    HorizontalDivider(color = SlateOutline)
                    Surface(color = Color.White, shadowElevation = 4.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (inPreview) {
                                OutlinedButton(
                                    onClick = { inPreview = false },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("csv_prev_step_btn")
                                ) {
                                    Text("← ফিরে যান", fontSize = 13.sp)
                                }
                                Spacer(Modifier.width(10.dp))
                                val selectedValidCount = finalSummary?.let { it.addedCount + it.updatedCount } ?: 0
                                val canSave = finalSummary != null &&
                                    !validationReport.hasMissingRollOrNameMapping &&
                                    selectedValidCount > 0
                                Button(
                                    onClick = { if (finalSummary != null) onImported(finalSummary) },
                                    enabled = canSave,
                                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("csv_confirm_import_btn")
                                ) {
                                    Text(
                                        if (selectedValidCount > 0) {
                                            "চূড়ান্ত সেভ (${bn(selectedValidCount.toString())} জন)"
                                        } else {
                                            "চূড়ান্ত সেভ"
                                        },
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else {
                                val dataRowCount = (parsedRows.size - 1).coerceAtLeast(0)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "✓ ${bn(dataRowCount.toString())}টি সারি প্রস্তুত",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TealDark
                                    )
                                    Text(
                                        "প্রিভিউ দেখে চূড়ান্ত সেভ করুন",
                                        fontSize = 11.sp,
                                        color = SlateMuted
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Button(
                                    onClick = { inPreview = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("csv_next_to_preview_btn")
                                ) {
                                    Text("প্রিভিউ ও সেভ →", fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class QuadScanResult(
    val bitmap: Bitmap?,
    val shareUri: Uri?,
    val detection: com.kgps.result.ai.SheetScanDetection,
    val cachedMeta: BlankSheetQrMeta?
)
