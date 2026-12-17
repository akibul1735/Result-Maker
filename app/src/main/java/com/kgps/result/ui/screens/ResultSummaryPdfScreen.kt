package com.kgps.result.ui.screens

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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.kgps.result.AcademicYearEngine
import com.kgps.result.AcademicYearSession
import com.kgps.result.BENGALI_PDF_FONT_LIST
import com.kgps.result.ENGLISH_PDF_FONT_LIST
import com.kgps.result.ResultSummaryConfig
import com.kgps.result.ResultSummaryDataSourceTerm
import com.kgps.result.ResultSummaryDocumentSpec
import com.kgps.result.ResultSummaryExamPreset
import com.kgps.result.ResultSummaryHeaderAsset
import com.kgps.result.ResultSummaryLocalStore
import com.kgps.result.ResultSummaryPdfGen
import com.kgps.result.ResultSummaryPlanner
import com.kgps.result.Settings
import com.kgps.result.SignatureHubStore
import com.kgps.result.Student
import com.kgps.result.TabulationNumeralMode
import com.kgps.result.activeClassIds
import com.kgps.result.bn
import com.kgps.result.cloud.TeacherPermissions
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
import java.util.Locale
import kotlin.math.abs

private enum class ResultSummaryPanelTab(val labelBn: String, val icon: ImageVector) {
    DATA("ডেটা ও ফেচ", Icons.Rounded.EditNote),
    FORMAT("ফরমেট ও সিল", Icons.Rounded.Tune),
    SIGNATURE("স্বাক্ষর", Icons.Rounded.Draw)
}

@Composable
fun ResultSummaryPdfScreen(
    students: List<Student>,
    settings: Settings,
    academicSessions: List<AcademicYearSession>,
    selectedAcademicYear: String,
    permissions: TeacherPermissions,
    signatureVersion: Int,
    onExportPdf: (doc: ResultSummaryDocumentSpec, fileName: String) -> Unit,
    onPrint: (doc: ResultSummaryDocumentSpec, jobName: String) -> Unit,
    onEmailPdf: (doc: ResultSummaryDocumentSpec, fileName: String) -> Unit,
    onOpenSignatureHub: () -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    val liveYearKey = remember(selectedAcademicYear, settings.year) {
        AcademicYearEngine.canonicalYearKey(selectedAcademicYear.ifBlank { settings.year })
            .ifBlank { "2026" }
    }

    val defaultConfig = remember(liveYearKey, settings.pdfFont, settings.pdfEnglishFont) {
        ResultSummaryConfig(
            selectedYearKey = liveYearKey,
            examPreset = ResultSummaryExamPreset.TERM_3,
            dataSourceTerm = ResultSummaryDataSourceTerm.TERM_3,
            numeralMode = TabulationNumeralMode.BENGALI,
            bnFontId = settings.pdfFont.ifBlank { "noto_serif" },
            enFontId = settings.pdfEnglishFont.ifBlank { "times_new_roman" },
            showTotalPassRate = true
        )
    }

    var config by remember {
        mutableStateOf(ResultSummaryLocalStore.loadConfig(ctx, defaultConfig))
    }

    val yearOptions = remember(students, settings, academicSessions, selectedAcademicYear) {
        ResultSummaryPlanner.resolveYearOptions(
            liveStudents = students,
            liveSettings = settings,
            sessions = academicSessions,
            liveSelectedYear = selectedAcademicYear
        )
    }

    val resolvedSession = remember(config.selectedYearKey, students, settings, academicSessions, selectedAcademicYear) {
        ResultSummaryPlanner.resolveSessionForYear(
            selectedYearKey = config.selectedYearKey,
            liveStudents = students,
            liveSettings = settings,
            sessions = academicSessions,
            liveSelectedYear = selectedAcademicYear
        )
    }

    val allowedClassIds = remember(resolvedSession.settings.customClasses, permissions) {
        val active = activeClassIds(resolvedSession.settings)
        val effective = permissions.effectiveClasses(active)
        ResultSummaryPlanner.orderedClassIds(resolvedSession.settings, effective)
    }

    // Auto-fetch once on very first visit so user sees live data immediately
    LaunchedEffect(config.rowsInitialized, resolvedSession.key, allowedClassIds) {
        if (!config.rowsInitialized) {
            val fetched = ResultSummaryPlanner.fetchRows(
                students = resolvedSession.students,
                settings = resolvedSession.settings,
                sourceTerm = config.dataSourceTerm,
                allowedClassIds = allowedClassIds,
                existingRows = config.rows
            )
            config = config.copy(
                selectedYearKey = if (config.selectedYearKey == ResultSummaryPlanner.CUSTOM_YEAR_KEY) {
                    ResultSummaryPlanner.CUSTOM_YEAR_KEY
                } else {
                    resolvedSession.key
                },
                rows = fetched,
                rowsInitialized = true
            )
        }
    }

    // Persist changes locally (offline)
    LaunchedEffect(config) {
        if (config.rowsInitialized) {
            ResultSummaryLocalStore.saveConfig(ctx, config)
        }
    }

    var sealVersion by remember { mutableIntStateOf(0) }
    val hasCustomSeal = remember(sealVersion) { ResultSummaryLocalStore.hasCustomSeal(ctx) }
    val customSealPreview = remember(sealVersion) {
        if (hasCustomSeal) ResultSummaryLocalStore.loadCustomSealBitmap(ctx) else null
    }
    DisposableEffect(customSealPreview) {
        onDispose {
            if (customSealPreview != null && !customSealPreview.isRecycled) {
                customSealPreview.recycle()
            }
        }
    }

    val hubPrefs = remember(signatureVersion) { SignatureHubStore.loadHubPrefs(ctx) }
    val hasHubWatermark = remember(signatureVersion) { SignatureHubStore.hasSingleTermWatermark(ctx) }
    val hasHeadSignature = remember(signatureVersion) { SignatureHubStore.hasHeadmasterSignature(ctx) }
    val headSignaturePreview = remember(signatureVersion) {
        if (hasHeadSignature) SignatureHubStore.loadHeadmasterSignatureBitmap(ctx) else null
    }
    DisposableEffect(headSignaturePreview) {
        onDispose {
            if (headSignaturePreview != null && !headSignaturePreview.isRecycled) {
                headSignaturePreview.recycle()
            }
        }
    }

    val sealPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) {
                    ResultSummaryLocalStore.saveCustomSealFromUri(ctx, uri)
                }
                if (saved) {
                    sealVersion += 1
                    val alreadyAssigned =
                        (config.showLeftLogo && config.leftLogoAsset == ResultSummaryHeaderAsset.CUSTOM_SEAL) ||
                            (config.showRightLogo && config.rightLogoAsset == ResultSummaryHeaderAsset.CUSTOM_SEAL)
                    if (!alreadyAssigned) {
                        config = config.copy(
                            showLeftLogo = true,
                            leftLogoAsset = ResultSummaryHeaderAsset.CUSTOM_SEAL
                        )
                    }
                    onShowMessage("বিদ্যালয় সিল অফলাইনে সংরক্ষিত হয়েছে")
                } else {
                    onShowMessage("ছবিটি পড়া যায়নি, অন্য ছবি চেষ্টা করুন")
                }
            }
        }
    }

    val docSpec = remember(config, resolvedSession, hubPrefs, allowedClassIds) {
        ResultSummaryPlanner.buildDocumentSpec(
            config = config,
            sessionSettings = resolvedSession.settings,
            resolvedYearText = resolvedSession.yearText,
            headTeacherName = hubPrefs.headTeacherName,
            headTeacherTitle = hubPrefs.headTeacherTitle,
            allowedClassIds = allowedClassIds
        )
    }

    var panelExpanded by rememberSaveable { mutableStateOf(false) }
    var activeTab by rememberSaveable { mutableStateOf(ResultSummaryPanelTab.DATA) }
    var needsFetchHint by rememberSaveable { mutableStateOf(false) }
    var showFetchConfirm by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showFullscreen by remember { mutableStateOf(false) }
    var panelHeightFraction by remember { mutableFloatStateOf(0.58f) }
    var isCustomPanelHeight by remember { mutableStateOf(false) }
    var previewViewportHeightPx by remember { mutableIntStateOf(0) }
    var previewZoomScale by remember { mutableFloatStateOf(1f) }
    var previewPanOffset by remember { mutableStateOf(Offset.Zero) }
    var previewBoxSize by remember { mutableStateOf(IntSize.Zero) }

    fun performFetchAll(
        targetYearKey: String = config.selectedYearKey,
        targetSource: ResultSummaryDataSourceTerm = config.dataSourceTerm,
        baseConfig: ResultSummaryConfig = config,
        notify: Boolean = true
    ) {
        val targetSession = ResultSummaryPlanner.resolveSessionForYear(
            selectedYearKey = targetYearKey,
            liveStudents = students,
            liveSettings = settings,
            sessions = academicSessions,
            liveSelectedYear = selectedAcademicYear
        )
        val targetActive = activeClassIds(targetSession.settings)
        val targetAllowed = ResultSummaryPlanner.orderedClassIds(
            targetSession.settings,
            permissions.effectiveClasses(targetActive)
        )
        val fetched = ResultSummaryPlanner.fetchRows(
            students = targetSession.students,
            settings = targetSession.settings,
            sourceTerm = targetSource,
            allowedClassIds = targetAllowed,
            existingRows = baseConfig.rows
        )
        config = baseConfig.copy(
            selectedYearKey = if (targetYearKey == ResultSummaryPlanner.CUSTOM_YEAR_KEY) {
                ResultSummaryPlanner.CUSTOM_YEAR_KEY
            } else {
                targetSession.key
            },
            dataSourceTerm = targetSource,
            rows = fetched,
            rowsInitialized = true,
            totalPassRateOverrideText = ""
        )
        needsFetchHint = false
        if (notify) {
            val filledCount = fetched.count { it.included && it.hasFetchedMarks }
            if (targetSource == ResultSummaryDataSourceTerm.NONE) {
                onShowMessage("ফাঁকা ছক প্রস্তুত হয়েছে")
            } else if (filledCount == 0) {
                onShowMessage("নির্বাচিত পরীক্ষায় এখনো কোনো নম্বর পাওয়া যায়নি — সারি ফাঁকা রাখা হয়েছে")
            } else {
                onShowMessage("${bn(filledCount.toString())}টি শ্রেণির ফলাফল ফেচ হয়েছে")
            }
        }
    }

    fun requestFetchAll(alwaysConfirm: Boolean = false) {
        if (alwaysConfirm || docSpec.anyManualEdit || config.totalPassRateOverrideText.isNotBlank()) {
            showFetchConfirm = true
        } else {
            performFetchAll()
        }
    }

    // Back priority: zoomed preview -> open panel -> exit screen
    BackHandler(enabled = !showFullscreen && !panelExpanded && previewZoomScale <= 1.02f) { onBack() }
    BackHandler(enabled = !showFullscreen && panelExpanded && previewZoomScale <= 1.02f) {
        panelExpanded = false
    }
    BackHandler(enabled = !showFullscreen && previewZoomScale > 1.02f) {
        previewZoomScale = 1f
        previewPanOffset = Offset.Zero
    }

    val activeBnFontName = remember(docSpec.bnFontId) {
        BENGALI_PDF_FONT_LIST.find { it.id == docSpec.bnFontId }?.labelBn?.substringBefore(" (")
            ?: "নোতো সেরিফ বাংলা"
    }
    val activeEnFontName = remember(docSpec.enFontId) {
        ENGLISH_PDF_FONT_LIST.find { it.id == docSpec.enFontId }?.labelBn?.substringBefore(" (")
            ?: "Times New Roman"
    }

    val summaryLine = buildString {
        append(config.examPreset.shortLabelBn)
        append(" · ${docSpec.resolvedYearDisplay}")
        append(" · ${bn(docSpec.rows.size.toString())} শ্রেণি")
        if (docSpec.totals.passRateDisplay.isNotEmpty()) {
            append(" · ${docSpec.totals.passRateDisplay}")
        }
    }
    val safeExamSlug = config.examPreset.displayExamName(config.customExamName)
        .replace(Regex("[/\\\\:*?\"<>|]"), " ")
        .trim()
    val exportName = "ফলাফল-সারসংক্ষেপ-$safeExamSlug-${docSpec.resolvedYearDisplay}.pdf"
    val renderKey = remember(docSpec, sealVersion, signatureVersion) {
        Triple(docSpec, sealVersion, signatureVersion)
    }

    val density = LocalDensity.current
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxPanelHeight = (maxHeight * 0.90f).coerceAtLeast(240.dp)
        val overlayTargetHeight = if (previewViewportHeightPx > 0) {
            with(density) { (previewViewportHeightPx * panelHeightFraction).toDp() }
                .coerceIn(190.dp, maxPanelHeight)
        } else {
            (maxHeight * panelHeightFraction).coerceIn(190.dp, maxPanelHeight)
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Compact Top Action Bar (48.dp touch targets on all actions)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, SlateOutline),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(color = TealSoft, shape = RoundedCornerShape(8.dp)) {
                        Icon(
                            Icons.Rounded.Summarize,
                            contentDescription = null,
                            tint = TealPrimary,
                            modifier = Modifier.padding(6.dp).size(16.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "ফলাফল সারসংক্ষেপ",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = SlateText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = summaryLine,
                            fontSize = 9.5.sp,
                            color = SlateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { requestFetchAll(alwaysConfirm = true) },
                        modifier = Modifier.testTag("result_summary_top_fetch_btn")
                    ) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = "ফলাফল পুনরায় ফেচ করুন",
                            tint = TealPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = { onPrint(docSpec, "ফলাফল সারসংক্ষেপ - ${docSpec.resolvedYearDisplay}") },
                        modifier = Modifier.testTag("result_summary_print_btn")
                    ) {
                        Icon(
                            Icons.Rounded.Print,
                            contentDescription = "প্রিন্ট করুন",
                            tint = TealPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = { onEmailPdf(docSpec, exportName) },
                        modifier = Modifier.testTag("result_summary_share_btn")
                    ) {
                        Icon(
                            Icons.Rounded.Share,
                            contentDescription = "শেয়ার / ইমেইল করুন",
                            tint = TealPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Button(
                        onClick = { onExportPdf(docSpec, exportName) },
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("result_summary_export_btn")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("PDF", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = Color.White)
                    }
                }
            }

            // 2. Full-Size Live Preview + Floating Draggable Bottom Panel
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onSizeChanged { previewViewportHeightPx = it.height }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 4.dp, bottom = 2.dp),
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
                                            if ((ch.position - firstDown.position).getDistance() > touchSlop) {
                                                movedBeyondSlop = true
                                            }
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
                                                previewZoomScale = 1f
                                                previewPanOffset = Offset.Zero
                                            } else {
                                                previewZoomScale = nextScale
                                                val w = previewBoxSize.width.toFloat().coerceAtLeast(1f)
                                                val h = previewBoxSize.height.toFloat().coerceAtLeast(1f)
                                                val maxX = (w * (nextScale - 1f)) / 2f + w * 0.12f
                                                val maxY = (h * (nextScale - 1f)) / 2f + h * 0.18f
                                                val nextOff = previewPanOffset + panChange
                                                previewPanOffset = Offset(
                                                    x = nextOff.x.coerceIn(-maxX, maxX),
                                                    y = nextOff.y.coerceIn(-maxY, maxY)
                                                )
                                            }
                                            if (pointerCount >= 2 || abs(zoomChange - 1f) > 0.01f || movedBeyondSlop) {
                                                event.changes.forEach { it.consume() }
                                            }
                                        }
                                    } while (event.changes.any { it.pressed })

                                    val tapDuration = upTimeMillis - firstDown.uptimeMillis
                                    if (!wasMultiTouch && !movedBeyondSlop && lastPointerWasUp && tapDuration < 450L) {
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
                                ResultSummaryPdfGen.renderPageBitmap(ctx, docSpec, scale, darkPreview)
                            },
                            renderRegionPage = { u0, v0, u1, v1, scale, darkPreview ->
                                ResultSummaryPdfGen.renderPageRegionBitmap(ctx, docSpec, u0, v0, u1, v1, scale, darkPreview)
                            },
                            modifier = Modifier.testTag("result_summary_preview_page")
                        )

                        if (previewZoomScale > 1.02f) {
                            Surface(
                                onClick = {
                                    previewZoomScale = 1f
                                    previewPanOffset = Offset.Zero
                                },
                                color = Color(0xCC0F172A),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .heightIn(min = 48.dp)
                                    .testTag("result_summary_zoom_reset_pill")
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
                        Text(
                            text = "A4 পোর্ট্রেট · ট্যাপে ফুল স্ক্রিন · ২ আঙুলে জুম",
                            fontSize = 10.5.sp,
                            color = SlateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(
                            onClick = { showFullscreen = true },
                            modifier = Modifier.testTag("result_summary_fullscreen_btn")
                        ) {
                            Icon(
                                Icons.Rounded.Fullscreen,
                                contentDescription = "পূর্ণ স্ক্রিন প্রিভিউ",
                                tint = TealPrimary,
                                modifier = Modifier.size(20.dp)
                            )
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
                            .let { baseMod ->
                                if (isCustomPanelHeight) baseMod.height(overlayTargetHeight)
                                else baseMod.heightIn(max = overlayTargetHeight)
                            }
                            .testTag("result_summary_slide_panel")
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
                                                val denom = if (previewViewportHeightPx > 0) {
                                                    previewViewportHeightPx.toFloat()
                                                } else {
                                                    540f
                                                }
                                                panelHeightFraction = (panelHeightFraction - dragAmount / denom)
                                                    .coerceIn(0.20f, 0.94f)
                                            },
                                            onDragEnd = {
                                                if (panelHeightFraction < 0.25f) {
                                                    panelExpanded = false
                                                    panelHeightFraction = 0.58f
                                                    isCustomPanelHeight = false
                                                }
                                            },
                                            onDragCancel = {
                                                if (panelHeightFraction < 0.25f) {
                                                    panelExpanded = false
                                                    panelHeightFraction = 0.58f
                                                    isCustomPanelHeight = false
                                                }
                                            }
                                        )
                                    }
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(top = 7.dp, bottom = 2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(40.dp)
                                            .height(4.dp)
                                            .background(SlateOutline, RoundedCornerShape(999.dp))
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = activeTab.labelBn,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = TealDark
                                        )
                                        Text(
                                            text = "উপরে টেনে বড় করুন · নিচে নামিয়ে বন্ধ করুন",
                                            fontSize = 9.5.sp,
                                            color = SlateMuted
                                        )
                                    }
                                    IconButton(
                                        onClick = { showResetConfirm = true },
                                        modifier = Modifier.testTag("result_summary_panel_reset_btn")
                                    ) {
                                        Icon(
                                            Icons.Rounded.RestartAlt,
                                            contentDescription = "ডিফল্ট সেটিংস রিসেট",
                                            tint = SlateMuted,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { panelExpanded = false },
                                        modifier = Modifier.testTag("result_summary_panel_close_btn")
                                    ) {
                                        Icon(
                                            Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "প্যানেল বন্ধ করুন",
                                            tint = SlateMuted,
                                            modifier = Modifier.size(22.dp)
                                        )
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
                                    ResultSummaryPanelTab.DATA -> ResultSummaryDataTab(
                                        config = config,
                                        docSpec = docSpec,
                                        sessionSettings = resolvedSession.settings,
                                        yearOptions = yearOptions,
                                        availableClassIds = allowedClassIds,
                                        needsFetchHint = needsFetchHint,
                                        onSelectYear = { newKey ->
                                            val updated = config.copy(selectedYearKey = newKey)
                                            if (docSpec.anyManualEdit) {
                                                config = updated
                                                needsFetchHint = true
                                            } else {
                                                performFetchAll(
                                                    targetYearKey = newKey,
                                                    targetSource = updated.dataSourceTerm,
                                                    baseConfig = updated,
                                                    notify = false
                                                )
                                            }
                                        },
                                        onSelectExamPreset = { preset ->
                                            val nextSource = preset.defaultSourceTerm
                                            val updated = config.copy(
                                                examPreset = preset,
                                                dataSourceTerm = nextSource
                                            )
                                            if (docSpec.anyManualEdit) {
                                                config = updated
                                                needsFetchHint = true
                                            } else {
                                                performFetchAll(
                                                    targetYearKey = updated.selectedYearKey,
                                                    targetSource = nextSource,
                                                    baseConfig = updated,
                                                    notify = false
                                                )
                                            }
                                        },
                                        onSelectDataSource = { src ->
                                            val updated = config.copy(dataSourceTerm = src)
                                            if (docSpec.anyManualEdit) {
                                                config = updated
                                                needsFetchHint = true
                                            } else {
                                                performFetchAll(
                                                    targetYearKey = updated.selectedYearKey,
                                                    targetSource = src,
                                                    baseConfig = updated,
                                                    notify = false
                                                )
                                            }
                                        },
                                        onUpdateConfig = { config = it },
                                        onRequestFetchAll = { requestFetchAll() },
                                        onFetchSingleClass = { clsId ->
                                            val covered = ResultSummaryPlanner.ensureRowsCoverClasses(
                                                config.rows,
                                                resolvedSession.settings,
                                                allowedClassIds
                                            )
                                            val currentIncluded = covered.find { it.classId == clsId }?.included ?: true
                                            val refreshed = ResultSummaryPlanner.fetchRowForClass(
                                                classId = clsId,
                                                students = resolvedSession.students,
                                                settings = resolvedSession.settings,
                                                sourceTerm = config.dataSourceTerm,
                                                included = currentIncluded
                                            )
                                            config = config.copy(
                                                rows = covered.map { if (it.classId == clsId) refreshed else it }
                                            )
                                            onShowMessage("${refreshed.classLabel} শ্রেণির ডেটা পুনরায় ফেচ হয়েছে")
                                        },
                                        onToggleClassIncluded = { clsId ->
                                            val covered = ResultSummaryPlanner.ensureRowsCoverClasses(
                                                config.rows,
                                                resolvedSession.settings,
                                                allowedClassIds
                                            )
                                            config = config.copy(
                                                rows = covered.map { r ->
                                                    if (r.classId == clsId) r.copy(included = !r.included) else r
                                                }
                                            )
                                        },
                                        onUpdateRow = { clsId, transform ->
                                            val covered = ResultSummaryPlanner.ensureRowsCoverClasses(
                                                config.rows,
                                                resolvedSession.settings,
                                                allowedClassIds
                                            )
                                            config = config.copy(
                                                rows = covered.map { r -> if (r.classId == clsId) transform(r) else r }
                                            )
                                        }
                                    )

                                    ResultSummaryPanelTab.FORMAT -> ResultSummaryFormatTab(
                                        config = config,
                                        hasCustomSeal = hasCustomSeal,
                                        customSealPreview = customSealPreview,
                                        hasHubWatermark = hasHubWatermark,
                                        activeBnFontName = activeBnFontName,
                                        activeEnFontName = activeEnFontName,
                                        onUpdateConfig = { config = it },
                                        onPickCustomSeal = {
                                            sealPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        onClearCustomSeal = {
                                            ResultSummaryLocalStore.clearCustomSeal(ctx)
                                            sealVersion += 1
                                            var nextCfg = config
                                            if (nextCfg.leftLogoAsset == ResultSummaryHeaderAsset.CUSTOM_SEAL) {
                                                nextCfg = nextCfg.copy(
                                                    showLeftLogo = false,
                                                    leftLogoAsset = ResultSummaryHeaderAsset.GOVT_SEAL
                                                )
                                            }
                                            if (nextCfg.rightLogoAsset == ResultSummaryHeaderAsset.CUSTOM_SEAL) {
                                                nextCfg = nextCfg.copy(
                                                    showRightLogo = false,
                                                    rightLogoAsset = ResultSummaryHeaderAsset.DPE_LOGO
                                                )
                                            }
                                            if (nextCfg != config) config = nextCfg
                                            onShowMessage("বিদ্যালয় সিল মুছে ফেলা হয়েছে")
                                        },
                                        onOpenSignatureHub = onOpenSignatureHub,
                                        onRequestReset = { showResetConfirm = true }
                                    )

                                    ResultSummaryPanelTab.SIGNATURE -> ResultSummarySignatureTab(
                                        config = config,
                                        hasHeadSignature = hasHeadSignature,
                                        headSignaturePreview = headSignaturePreview,
                                        defaultHeadName = hubPrefs.headTeacherName,
                                        defaultHeadTitle = hubPrefs.headTeacherTitle,
                                        defaultSchoolName = docSpec.schoolName,
                                        defaultSchoolAddress = docSpec.schoolAddress,
                                        onUpdateConfig = { config = it },
                                        onOpenSignatureHub = onOpenSignatureHub
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Bottom 3-Tab Quick Bar (48.dp targets + navigationBarsPadding)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (panelExpanded) TealPrimary.copy(alpha = 0.45f) else SlateOutline
                ),
                shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ResultSummaryPanelTab.entries.forEach { tab ->
                        val selected = panelExpanded && activeTab == tab
                        Surface(
                            onClick = {
                                if (selected) {
                                    panelExpanded = false
                                } else {
                                    activeTab = tab
                                    panelExpanded = true
                                }
                            },
                            color = if (selected) TealPrimary else TealSoft.copy(alpha = 0.65f),
                            border = BorderStroke(
                                1.dp,
                                if (selected) TealPrimary else TealPrimary.copy(alpha = 0.25f)
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("result_summary_tab_${tab.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = null,
                                    tint = if (selected) Color.White else TealDark,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = tab.labelBn,
                                    fontSize = 11.5.sp,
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
        ResultSummaryFullscreenDialog(
            docSpec = docSpec,
            renderKey = renderKey,
            onExportPdf = { onExportPdf(docSpec, exportName) },
            onPrint = { onPrint(docSpec, "ফলাফল সারসংক্ষেপ - ${docSpec.resolvedYearDisplay}") },
            onDismiss = { showFullscreen = false }
        )
    }

    if (showFetchConfirm) {
        val hasManualChanges = docSpec.anyManualEdit || config.totalPassRateOverrideText.isNotBlank()
        val confirmMessage = when {
            config.dataSourceTerm == ResultSummaryDataSourceTerm.NONE ->
                "বর্তমানে ডেটা উৎস \"ফাঁকা\" নির্বাচিত আছে। এগিয়ে গেলে নির্বাচিত শিক্ষাবর্ষ (${docSpec.resolvedYearDisplay})-এর নম্বর ঘরগুলো ফাঁকা হয়ে যাবে।"

            hasManualChanges ->
                "আপনার ম্যানুয়ালি সম্পাদনা করা সংখ্যা ও মন্তব্য মুছে গিয়ে নির্বাচিত শিক্ষাবর্ষ (${docSpec.resolvedYearDisplay}) ও পরীক্ষার (${config.dataSourceTerm.shortLabelBn}) বর্তমান রেজাল্ট ডেটা লোড হবে।"

            else ->
                "নির্বাচিত শিক্ষাবর্ষ (${docSpec.resolvedYearDisplay}) ও পরীক্ষার (${config.dataSourceTerm.shortLabelBn}) বর্তমান রেজাল্ট ডেটা পুনরায় ফেচ করতে চান?"
        }
        AlertDialog(
            onDismissRequest = { showFetchConfirm = false },
            modifier = Modifier.testTag("result_summary_fetch_confirm_dialog"),
            title = { Text("ফলাফল পুনরায় ফেচ করবেন?", fontWeight = FontWeight.Bold, fontSize = 15.5.sp) },
            text = {
                Text(
                    text = confirmMessage,
                    fontSize = 13.sp,
                    color = SlateText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showFetchConfirm = false
                        performFetchAll()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("result_summary_fetch_confirm_btn")
                ) {
                    Text("ফেচ করুন", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showFetchConfirm = false },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("result_summary_fetch_cancel_btn")
                ) {
                    Text("বাতিল")
                }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("ডিফল্ট ফরমেট রিসেট করবেন?", fontWeight = FontWeight.Bold, fontSize = 15.5.sp) },
            text = {
                Text(
                    "ফলাফল সারসংক্ষেপের সব ফরমেট, মার্জিন, স্বাক্ষর সেটিংস ও ম্যানুয়াল এডিট ডিফল্ট অবস্থায় ফিরে যাবে। সংরক্ষিত বিদ্যালয় সিলের ছবি অক্ষত থাকবে।",
                    fontSize = 13.sp,
                    color = SlateText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        ResultSummaryLocalStore.clearConfig(ctx)
                        previewZoomScale = 1f
                        previewPanOffset = Offset.Zero
                        performFetchAll(
                            targetYearKey = defaultConfig.selectedYearKey,
                            targetSource = defaultConfig.dataSourceTerm,
                            baseConfig = defaultConfig,
                            notify = false
                        )
                        onShowMessage("ডিফল্ট সেটিংস রিসেট হয়েছে")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("result_summary_reset_confirm_btn")
                ) {
                    Text("রিসেট করুন", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetConfirm = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("বাতিল")
                }
            }
        )
    }
}

@Composable
private fun ResultSummaryFullscreenDialog(
    docSpec: ResultSummaryDocumentSpec,
    renderKey: Any,
    onExportPdf: () -> Unit,
    onPrint: () -> Unit,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        BackHandler { onDismiss() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF20B1220))
        ) {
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
                                        zoomScale = 1f
                                        panOffset = Offset.Zero
                                    } else {
                                        zoomScale = nextScale
                                        val w = boxSize.width.toFloat().coerceAtLeast(1f)
                                        val h = boxSize.height.toFloat().coerceAtLeast(1f)
                                        val maxX = (w * (nextScale - 1f)) / 2f + w * 0.2f
                                        val maxY = (h * (nextScale - 1f)) / 2f + h * 0.25f
                                        val nextOff = panOffset + panChange
                                        panOffset = Offset(
                                            x = nextOff.x.coerceIn(-maxX, maxX),
                                            y = nextOff.y.coerceIn(-maxY, maxY)
                                        )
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
                        ResultSummaryPdfGen.renderPageBitmap(ctx, docSpec, scale, darkPreview)
                    },
                    renderRegionPage = { u0, v0, u1, v1, scale, darkPreview ->
                        ResultSummaryPdfGen.renderPageRegionBitmap(ctx, docSpec, u0, v0, u1, v1, scale, darkPreview)
                    }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("result_summary_fullscreen_close_btn")
                ) {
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
        }
    }
}
