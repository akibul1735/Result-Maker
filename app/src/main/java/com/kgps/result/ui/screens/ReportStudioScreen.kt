@file:OptIn(ExperimentalMaterial3Api::class)

package com.kgps.result.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.AdmitCardLocalStore
import com.kgps.result.DocPreviewTheme
import com.kgps.result.PdfGen
import com.kgps.result.ReportCardDesign
import com.kgps.result.ReportSummaryColumn
import com.kgps.result.Settings
import com.kgps.result.SignatureHubStore
import com.kgps.result.SingleTermFontConfig
import com.kgps.result.SingleTermReportPdfGen
import com.kgps.result.SingleTermWatermarkConfig
import com.kgps.result.Student
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.classSortOrder
import com.kgps.result.fromBn
import com.kgps.result.sortClassIds
import com.kgps.result.termNameBn
import com.kgps.result.ui.components.BatchReportDialog
import com.kgps.result.ui.theme.AppThemeState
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
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private fun clampPanOffset(offset: Offset, scale: Float, size: IntSize): Offset {
    if (scale <= 1.02f || size.width <= 0 || size.height <= 0) return Offset.Zero
    val maxX = (size.width * (scale - 1f)) / 2f
    val maxY = (size.height * (scale - 1f)) / 2f + size.height * 0.25f
    return Offset(
        x = offset.x.coerceIn(-maxX, maxX),
        y = offset.y.coerceIn(-maxY, maxY)
    )
}

private data class ReportDetailPatch(
    val bitmap: ImageBitmap,
    val u0: Float,
    val v0: Float,
    val u1: Float,
    val v1: Float
)

internal data class CrispDetailRegionRequest(
    val u0: Float,
    val v0: Float,
    val u1: Float,
    val v1: Float,
    val targetScale: Float
)

internal fun computeCrispDetailRegion(
    pageWidthPt: Float,
    baseRenderScale: Float,
    zoomScale: Float,
    panOffset: Offset,
    viewportW: Float,
    viewportH: Float,
    paperLeft: Float,
    paperTop: Float,
    paperW: Float,
    paperH: Float
): CrispDetailRegionRequest? {
    if (zoomScale <= 1.15f || viewportW <= 1f || viewportH <= 1f || paperW <= 1f || paperH <= 1f) {
        return null
    }
    val baseFitScale = (paperW / pageWidthPt).coerceAtLeast(0.4f)
    val targetScale = (baseFitScale * zoomScale * 1.40f).coerceIn(baseRenderScale + 0.5f, 10.0f)
    if (targetScale <= baseRenderScale + 0.35f) {
        return null
    }

    val pivotX = viewportW / 2f
    val pivotY = viewportH / 2f
    val rawU0 = (((0f - pivotX - panOffset.x) / zoomScale + pivotX - paperLeft) / paperW).coerceIn(0f, 1f)
    val rawU1 = (((viewportW - pivotX - panOffset.x) / zoomScale + pivotX - paperLeft) / paperW).coerceIn(0f, 1f)
    val rawV0 = (((0f - pivotY - panOffset.y) / zoomScale + pivotY - paperTop) / paperH).coerceIn(0f, 1f)
    val rawV1 = (((viewportH - pivotY - panOffset.y) / zoomScale + pivotY - paperTop) / paperH).coerceIn(0f, 1f)
    if (rawU1 - rawU0 < 0.01f || rawV1 - rawV0 < 0.01f) {
        return null
    }

    val padU = (rawU1 - rawU0) * 0.12f
    val padV = (rawV1 - rawV0) * 0.12f
    val mu0 = (rawU0 - padU).coerceIn(0f, 1f)
    val mu1 = (rawU1 + padU).coerceIn(0f, 1f)
    val mv0 = (rawV0 - padV).coerceIn(0f, 1f)
    val mv1 = (rawV1 + padV).coerceIn(0f, 1f)
    if (mu1 - mu0 < 0.01f || mv1 - mv0 < 0.01f) {
        return null
    }

    return CrispDetailRegionRequest(
        u0 = mu0,
        v0 = mv0,
        u1 = mu1,
        v1 = mv1,
        targetScale = targetScale
    )
}

private data class BookletPageRenderKey(
    val student: Student,
    val settings: Settings,
    val pageKey: String,
    val showFoldGuide: Boolean,
    val showCoverAddress: Boolean,
    val allSchoolStudents: List<Student>,
    val includeClassHighest: Boolean,
    val includeSummaryTable: Boolean,
    val summaryColumns: List<ReportSummaryColumn>,
    val showHeadmasterSignature: Boolean,
    val showClassTeacherSignature: Boolean,
    val signatureVersion: Int,
    val baseRenderScale: Float,
    val darkPreview: Boolean
)

private data class SingleTermPageRenderKey(
    val student: Student,
    val settings: Settings,
    val term: Int,
    val allSchoolStudents: List<Student>,
    val establishedYear: String,
    val showHeadmasterSignature: Boolean,
    val showClassTeacherSignature: Boolean,
    val watermarkConfig: SingleTermWatermarkConfig,
    val fontConfig: SingleTermFontConfig,
    val signatureVersion: Int,
    val signatureBmp: Bitmap?,
    val classTeacherSigBmp: Bitmap?,
    val customWatermarkBmp: Bitmap?,
    val baseRenderScale: Float,
    val darkPreview: Boolean
)

@Composable
fun ReportStudioScreen(
    students: List<Student>,
    allSchoolStudents: List<Student> = students,
    settings: Settings,
    selectedId: String?,
    includeClassHighest: Boolean = false,
    onToggleClassHighest: (Boolean) -> Unit = {},
    includeSummaryTable: Boolean = false,
    summaryColumns: List<ReportSummaryColumn> = ReportSummaryColumn.DEFAULT_SELECTED,
    onToggleSummaryTable: (Boolean) -> Unit = {},
    onUpdateSummaryColumns: (List<ReportSummaryColumn>) -> Unit = {},
    onSelectId: (String) -> Unit,
    onUpdateSettings: (Settings) -> Unit,
    showCoverAddress: Boolean = true,
    onToggleCoverAddress: (Boolean) -> Unit = {},
    onSaveCoverAddress: (String) -> Unit = { addr -> onUpdateSettings(settings.copy(schoolAddress = addr)) },
    reportDesign: ReportCardDesign = ReportCardDesign.BOOKLET_4PAGE,
    onChangeReportDesign: (ReportCardDesign) -> Unit = {},
    singleTermReportTerm: Int = 1,
    onChangeSingleTermReportTerm: (Int) -> Unit = {},
    singleTermEstablishedYear: String = "",
    onSaveSingleTermEstablishedYear: (String) -> Unit = {},
    singleTermShowHeadmasterSignature: Boolean = true,
    onToggleSingleTermHeadmasterSignature: (Boolean) -> Unit = {},
    singleTermShowClassTeacherSignature: Boolean = true,
    onToggleSingleTermClassTeacherSignature: (Boolean) -> Unit = {},
    singleTermWatermarkConfig: SingleTermWatermarkConfig = SingleTermWatermarkConfig(),
    onUpdateSingleTermWatermarkConfig: (SingleTermWatermarkConfig) -> Unit = {},
    singleTermFontConfig: SingleTermFontConfig = SingleTermFontConfig(),
    onUpdateSingleTermFontConfig: (SingleTermFontConfig) -> Unit = {},
    bookletShowHeadmasterSignature: Boolean = false,
    onToggleBookletHeadmasterSignature: (Boolean) -> Unit = {},
    bookletShowClassTeacherSignature: Boolean = false,
    onToggleBookletClassTeacherSignature: (Boolean) -> Unit = {},
    signatureVersion: Int = 0,
    onSignaturesChanged: () -> Unit = {},
    onOpenSignatureHub: (Int) -> Unit = {},
    onPrintStudent: (Student) -> Unit,
    onExportPdf: (Student) -> Unit,
    onEmailStudent: (Student) -> Unit = {},
    onPrintBatch: (List<Student>, String, com.kgps.result.BatchPdfStepOptions) -> Unit = { list, _, _ -> list.firstOrNull()?.let(onPrintStudent) },
    onExportBatchPdf: (List<Student>, String, com.kgps.result.BatchPdfStepOptions) -> Unit = { list, _, _ -> list.firstOrNull()?.let(onExportPdf) },
    onEmailBatchPdf: (List<Student>, String, com.kgps.result.BatchPdfStepOptions) -> Unit = { list, _, _ -> list.firstOrNull()?.let(onEmailStudent) },
    statusMessage: String? = null,
    onBack: () -> Unit
) {
    val ctx = LocalContext.current
    val density = LocalDensity.current
    val isDarkPreview = AppThemeState.isDark

    val sorted = remember(students, settings.customClasses) {
        students.sortedWith(compareBy({ classSortOrder(it.cls, settings) }, { it.roll }))
    }

    val activeIdx = remember(sorted, selectedId) {
        sorted.indexOfFirst { it.id == selectedId }.takeIf { it >= 0 } ?: 0
    }
    val active = sorted.getOrNull(activeIdx)

    var pageView by remember { mutableStateOf("p1") }
    var lastSinglePage by remember { mutableStateOf("p1") }
    val selectPage: (String) -> Unit = { target ->
        if (target != "both") lastSinglePage = target
        pageView = target
    }
    var showFoldGuide by remember { mutableStateOf(true) }
    var classMenuOpen by remember { mutableStateOf(false) }
    var rollMenuOpen by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showCustomizeSheet by remember { mutableStateOf(false) }
    var panelHeightFraction by remember { mutableFloatStateOf(0.50f) }
    var previewViewportHeightPx by remember { mutableIntStateOf(0) }
    var showFullscreenPreview by rememberSaveable { mutableStateOf(false) }
    var showBatchDialog by rememberSaveable { mutableStateOf(false) }

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var previewSize by remember { mutableStateOf(IntSize.Zero) }

    BackHandler(enabled = !showFullscreenPreview && zoomScale > 1.02f) {
        zoomScale = 1f
        panOffset = Offset.Zero
    }
    BackHandler(enabled = !showFullscreenPreview && zoomScale <= 1.02f && showCustomizeSheet) {
        showCustomizeSheet = false
    }
    BackHandler(enabled = !showFullscreenPreview && zoomScale <= 1.02f && !showCustomizeSheet) {
        onBack()
    }

    LaunchedEffect(pageView, reportDesign, singleTermReportTerm, active?.id) {
        zoomScale = 1f
        panOffset = Offset.Zero
    }

    if (active == null) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("প্রিভিউ দেখানোর মতো কোনো শিক্ষার্থী নেই", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Button(onClick = onBack, modifier = Modifier.testTag("studio_back_empty_btn")) {
                Text("তালিকায় ফিরে যান")
            }
        }
        return
    }

    val availableClasses = remember(sorted, settings.customClasses) {
        sortClassIds(sorted.map { it.cls }, settings)
    }
    val classStudents = remember(sorted, active.cls) {
        sorted.filter { it.cls == active.cls }
    }
    val classActiveIdx = remember(classStudents, active.id) {
        classStudents.indexOfFirst { it.id == active.id }.coerceAtLeast(0)
    }

    val signatureBmp = remember(
        signatureVersion,
        showCustomizeSheet,
        singleTermShowHeadmasterSignature,
        bookletShowHeadmasterSignature
    ) {
        if (singleTermShowHeadmasterSignature || bookletShowHeadmasterSignature) {
            AdmitCardLocalStore.loadSignatureBitmap(ctx)
        } else {
            null
        }
    }
    val classTeacherSigBmp = remember(
        signatureVersion,
        showCustomizeSheet,
        active.cls,
        singleTermShowClassTeacherSignature,
        bookletShowClassTeacherSignature
    ) {
        if (singleTermShowClassTeacherSignature || bookletShowClassTeacherSignature) {
            SignatureHubStore.loadClassTeacherSignatureBitmap(ctx, active.cls)
        } else {
            null
        }
    }
    val customWatermarkBmp = remember(
        signatureVersion,
        showCustomizeSheet,
        singleTermWatermarkConfig.useCustomWatermark,
        singleTermWatermarkConfig.showWatermark
    ) {
        if (singleTermWatermarkConfig.showWatermark && singleTermWatermarkConfig.useCustomWatermark) {
            SignatureHubStore.loadSingleTermWatermarkBitmap(ctx)
        } else {
            null
        }
    }

    val singlePageRatio = (PdfGen.W / 2f) / PdfGen.H.toFloat()
    val fullSheetRatio = PdfGen.W.toFloat() / PdfGen.H.toFloat()
    val singleTermRatio = SingleTermReportPdfGen.W.toFloat() / SingleTermReportPdfGen.H.toFloat()

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        val maxPanelHeight = (maxHeight * 0.90f).coerceAtLeast(240.dp)
        val overlayTargetHeight = if (previewViewportHeightPx > 0) {
            with(density) { (previewViewportHeightPx * panelHeightFraction).toDp() }
                .coerceIn(170.dp, maxPanelHeight)
        } else {
            (maxHeight * panelHeightFraction).coerceIn(170.dp, maxPanelHeight)
        }
        Column(
            Modifier.widthIn(max = 920.dp).fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Report Template Switcher (Booklet 4-Page vs New Single-Term Portrait)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, SlateOutline),
                shape = RoundedCornerShape(9.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    ReportCardDesign.entries.forEach { design ->
                        val isSel = reportDesign == design
                        Surface(
                            onClick = { onChangeReportDesign(design) },
                            shape = RoundedCornerShape(7.dp),
                            color = if (isSel) TealPrimary else SlateBg,
                            border = BorderStroke(1.dp, if (isSel) TealPrimary else SlateOutline),
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .testTag("studio_design_${design.id}")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    design.shortBn,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isSel) Color.White else SlateText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Contextual Page / Term Selector Chips Row
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, SlateOutline),
                shape = RoundedCornerShape(9.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp, vertical = 5.dp)
                ) {
                    if (reportDesign == ReportCardDesign.BOOKLET_4PAGE) {
                        listOf(
                            "p1" to "১. কভার",
                            "p2" to "২. ১ম-২য় ও গুণাবলি",
                            "p3" to "৩. ৩য় ও চূড়ান্ত",
                            "p4" to "৪. ব্যাক কভার",
                            "both" to "পুরো শিট (২ পাতা)"
                        ).forEach { (id, label) ->
                            val selected = pageView == id
                            Surface(
                                onClick = { selectPage(id) },
                                shape = RoundedCornerShape(7.dp),
                                color = if (selected) TealPrimary else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (selected) TealPrimary else SlateOutline),
                                modifier = Modifier.height(30.dp).testTag("studio_page_chip_$id")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        label,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) Color.White else SlateText,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    } else {
                        (1..3).forEach { termNum ->
                            val selected = singleTermReportTerm == termNum
                            Surface(
                                onClick = { onChangeSingleTermReportTerm(termNum) },
                                shape = RoundedCornerShape(7.dp),
                                color = if (selected) TealPrimary else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (selected) TealPrimary else SlateOutline),
                                modifier = Modifier.height(30.dp).testTag("studio_single_term_chip_$termNum")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        termNameBn(termNum),
                                        fontSize = 11.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) Color.White else SlateText,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Central Zoomable & Pannable Preview Area + Resizable Bottom Settings Overlay
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onSizeChanged { previewViewportHeightPx = it.height }
            ) {
                Card(
                    modifier = Modifier.fillMaxSize(),
                    colors = CardDefaults.cardColors(containerColor = SlateBg),
                    border = BorderStroke(1.dp, SlateOutline),
                    shape = RoundedCornerShape(12.dp)
                ) {
                Column(Modifier.fillMaxSize()) {
                    // Slim Zoom Control Strip
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val pageCaption = if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) {
                                "${termNameBn(singleTermReportTerm)} · পৃষ্ঠা ১/১"
                            } else {
                                when (pageView) {
                                    "p1" -> "পৃষ্ঠা ১/৪"
                                    "p2" -> "পৃষ্ঠা ২/৪"
                                    "p3" -> "পৃষ্ঠা ৩/৪"
                                    "p4" -> "পৃষ্ঠা ৪/৪"
                                    else -> "পুরো শিট"
                                }
                            }
                            Text(
                                pageCaption,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = SlateMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )

                            if (reportDesign == ReportCardDesign.BOOKLET_4PAGE) {
                                Surface(
                                    onClick = { onToggleClassHighest(!includeClassHighest) },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (includeClassHighest) TealPrimary else SlateBg,
                                    border = BorderStroke(1.dp, if (includeClassHighest) TealPrimary else SlateOutline),
                                    modifier = Modifier.height(28.dp).testTag("studio_toggle_class_highest_chip")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            if (includeClassHighest) "✓ সর্বোচ্চ" else "+ সর্বোচ্চ",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (includeClassHighest) Color.White else SlateText,
                                            maxLines = 1
                                        )
                                    }
                                }

                                Surface(
                                    onClick = { onToggleSummaryTable(!includeSummaryTable) },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (includeSummaryTable) TealPrimary else SlateBg,
                                    border = BorderStroke(1.dp, if (includeSummaryTable) TealPrimary else SlateOutline),
                                    modifier = Modifier.height(28.dp).testTag("studio_toggle_summary_chip")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            if (includeSummaryTable) "✓ সারাংশ" else "+ সারাংশ",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (includeSummaryTable) Color.White else SlateText,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            Surface(
                                onClick = {
                                    val next = (zoomScale - 0.5f).coerceAtLeast(1f)
                                    zoomScale = next
                                    panOffset = clampPanOffset(panOffset, next, previewSize)
                                },
                                enabled = zoomScale > 1.02f,
                                shape = RoundedCornerShape(6.dp),
                                color = SlateBg,
                                border = BorderStroke(1.dp, SlateOutline),
                                modifier = Modifier.size(28.dp).testTag("studio_zoom_out_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Remove,
                                        contentDescription = "জুম আউট",
                                        tint = if (zoomScale > 1.02f) SlateText else SlateOutline,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Surface(
                                onClick = {
                                    zoomScale = 1f
                                    panOffset = Offset.Zero
                                },
                                shape = RoundedCornerShape(6.dp),
                                color = if (zoomScale > 1.02f) TealSoft else SlateBg,
                                border = BorderStroke(1.dp, if (zoomScale > 1.02f) TealContainer else SlateOutline),
                                modifier = Modifier.height(28.dp).testTag("studio_reset_zoom_btn")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "${bn((zoomScale * 100).roundToInt().toString())}%",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (zoomScale > 1.02f) TealPrimary else SlateText
                                    )
                                }
                            }

                            Surface(
                                onClick = {
                                    val next = (zoomScale + 0.5f).coerceAtMost(5.5f)
                                    zoomScale = next
                                    panOffset = clampPanOffset(panOffset, next, previewSize)
                                },
                                enabled = zoomScale < 5.45f,
                                shape = RoundedCornerShape(6.dp),
                                color = SlateBg,
                                border = BorderStroke(1.dp, SlateOutline),
                                modifier = Modifier.size(28.dp).testTag("studio_zoom_in_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = "জুম ইন",
                                        tint = if (zoomScale < 5.45f) SlateText else SlateOutline,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Surface(
                                onClick = { showFullscreenPreview = true },
                                shape = RoundedCornerShape(6.dp),
                                color = TealSoft,
                                border = BorderStroke(1.dp, TealContainer),
                                modifier = Modifier.size(28.dp).testTag("studio_fullscreen_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Fullscreen,
                                        contentDescription = "ফুলস্ক্রিন বড় করে দেখুন",
                                        tint = TealPrimary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = SlateOutline)

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clipToBounds()
                            .onSizeChanged { previewSize = it }
                            .pointerInput(reportDesign, pageView, singleTermReportTerm, active.id, previewSize) {
                                val pageOrder = listOf("p1", "p2", "p3", "p4")
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    var swipeDx = 0f
                                    var swipeDy = 0f
                                    var swipeTriggered = false
                                    do {
                                        val event = awaitPointerEvent()
                                        val pressedCount = event.changes.count { it.pressed }
                                        if (pressedCount >= 2) {
                                            swipeTriggered = true // suppress swipe on multi-touch
                                            val zoomChange = event.calculateZoom()
                                            val panChange = event.calculatePan()
                                            if (zoomChange != 1f || panChange != Offset.Zero) {
                                                val newScale = (zoomScale * zoomChange).coerceIn(1f, 5.5f)
                                                zoomScale = newScale
                                                panOffset = clampPanOffset(panOffset + panChange, newScale, previewSize)
                                                event.changes.forEach { it.consume() }
                                            }
                                        } else if (zoomScale > 1.02f && pressedCount == 1) {
                                            val panChange = event.calculatePan()
                                            if (panChange != Offset.Zero) {
                                                panOffset = clampPanOffset(panOffset + panChange, zoomScale, previewSize)
                                                event.changes.forEach { it.consume() }
                                            }
                                        } else if (!swipeTriggered && pressedCount == 1) {
                                            val panChange = event.calculatePan()
                                            swipeDx += panChange.x
                                            swipeDy += panChange.y
                                            if (abs(swipeDx) > 75f && abs(swipeDx) > abs(swipeDy) * 1.4f) {
                                                swipeTriggered = true
                                                event.changes.forEach { it.consume() }
                                                if (reportDesign == ReportCardDesign.BOOKLET_4PAGE) {
                                                    if (swipeDx < 0f) {
                                                        val nextPage = if (pageView == "both") "p1" else {
                                                            val idx = pageOrder.indexOf(pageView).coerceAtLeast(0)
                                                            pageOrder[(idx + 1).coerceAtMost(pageOrder.lastIndex)]
                                                        }
                                                        selectPage(nextPage)
                                                    } else {
                                                        val prevPage = if (pageView == "both") "p4" else {
                                                            val idx = pageOrder.indexOf(pageView).coerceAtLeast(0)
                                                            pageOrder[(idx - 1).coerceAtLeast(0)]
                                                        }
                                                        selectPage(prevPage)
                                                    }
                                                } else {
                                                    if (swipeDx < 0f && singleTermReportTerm < 3) {
                                                        onChangeSingleTermReportTerm(singleTermReportTerm + 1)
                                                    } else if (swipeDx > 0f && singleTermReportTerm > 1) {
                                                        onChangeSingleTermReportTerm(singleTermReportTerm - 1)
                                                    }
                                                }
                                            }
                                        }
                                    } while (event.changes.any { it.pressed })
                                }
                            }
                            .pointerInput(reportDesign, pageView, active.id) {
                                detectTapGestures(
                                    onTap = {
                                        showFullscreenPreview = true
                                    },
                                    onDoubleTap = {
                                        if (zoomScale > 1.05f) {
                                            zoomScale = 1f
                                            panOffset = Offset.Zero
                                        } else if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) {
                                            zoomScale = 2.4f
                                            panOffset = Offset.Zero
                                        } else if (pageView == "both") {
                                            selectPage(lastSinglePage)
                                        } else {
                                            lastSinglePage = pageView
                                            pageView = "both"
                                        }
                                    }
                                )
                            }
                    ) {
                        val inlineBaseScale = 2.6f
                        if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) {
                            val renderKey = SingleTermPageRenderKey(
                                student = active,
                                settings = settings,
                                term = singleTermReportTerm,
                                allSchoolStudents = allSchoolStudents,
                                establishedYear = singleTermEstablishedYear,
                                showHeadmasterSignature = singleTermShowHeadmasterSignature,
                                showClassTeacherSignature = singleTermShowClassTeacherSignature,
                                watermarkConfig = singleTermWatermarkConfig,
                                fontConfig = singleTermFontConfig,
                                signatureVersion = signatureVersion,
                                signatureBmp = signatureBmp,
                                classTeacherSigBmp = classTeacherSigBmp,
                                customWatermarkBmp = customWatermarkBmp,
                                baseRenderScale = inlineBaseScale,
                                darkPreview = isDarkPreview
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(6.dp)
                            ) {
                                CrispSingleReportPage(
                                    pageAspectRatio = singleTermRatio,
                                    pageWidthPt = SingleTermReportPdfGen.W.toFloat(),
                                    baseRenderScale = inlineBaseScale,
                                    renderKey = renderKey,
                                    renderBaseBitmap = {
                                        SingleTermReportPdfGen.renderPageBitmap(
                                            ctx = ctx,
                                            student = active,
                                            st = settings,
                                            term = singleTermReportTerm,
                                            allStudents = allSchoolStudents,
                                            establishedYear = singleTermEstablishedYear,
                                            showHeadmasterSignature = singleTermShowHeadmasterSignature,
                                            signatureBitmap = signatureBmp,
                                            watermarkConfig = singleTermWatermarkConfig,
                                            customWatermarkBitmap = customWatermarkBmp,
                                            showClassTeacherSignature = singleTermShowClassTeacherSignature,
                                            classTeacherSignatureBitmap = classTeacherSigBmp,
                                            fontConfig = singleTermFontConfig,
                                            scale = inlineBaseScale,
                                            darkPreview = isDarkPreview
                                        )
                                    },
                                    renderRegionBitmap = { u0, v0, u1, v1, targetScale ->
                                        SingleTermReportPdfGen.renderRegionBitmap(
                                            ctx = ctx,
                                            student = active,
                                            st = settings,
                                            term = singleTermReportTerm,
                                            allStudents = allSchoolStudents,
                                            establishedYear = singleTermEstablishedYear,
                                            showHeadmasterSignature = singleTermShowHeadmasterSignature,
                                            signatureBitmap = signatureBmp,
                                            srcLeftNorm = u0,
                                            srcTopNorm = v0,
                                            srcRightNorm = u1,
                                            srcBottomNorm = v1,
                                            scale = targetScale,
                                            watermarkConfig = singleTermWatermarkConfig,
                                            customWatermarkBitmap = customWatermarkBmp,
                                            showClassTeacherSignature = singleTermShowClassTeacherSignature,
                                            classTeacherSignatureBitmap = classTeacherSigBmp,
                                            fontConfig = singleTermFontConfig,
                                            darkPreview = isDarkPreview
                                        )
                                    },
                                    zoomScale = zoomScale,
                                    panOffset = panOffset,
                                    isActive = !showFullscreenPreview,
                                    contentDescription = "${termNameBn(singleTermReportTerm)} একক প্রান্তিক প্রতিবেদন প্রিভিউ",
                                    isDarkPreview = isDarkPreview
                                )
                            }
                        } else if (pageView != "both") {
                            val activePageKey = pageView
                            val pageDesc = when (activePageKey) {
                                "p1" -> "পৃষ্ঠা ১: ফ্রন্ট কভার প্রিভিউ"
                                "p2" -> "পৃষ্ঠা ২: ১ম ও ২য় প্রান্তিক এবং গুণাবলি প্রিভিউ"
                                "p3" -> "পৃষ্ঠা ৩: ৩য় প্রান্তিক, চূড়ান্ত ফলাফল ও উপস্থিতি প্রিভিউ"
                                else -> "পৃষ্ঠা ৪: ব্যাক কভার প্রিভিউ"
                            }
                            val renderKey = BookletPageRenderKey(
                                student = active,
                                settings = settings,
                                pageKey = activePageKey,
                                showFoldGuide = showFoldGuide,
                                showCoverAddress = showCoverAddress,
                                allSchoolStudents = allSchoolStudents,
                                includeClassHighest = includeClassHighest,
                                includeSummaryTable = includeSummaryTable,
                                summaryColumns = summaryColumns,
                                showHeadmasterSignature = bookletShowHeadmasterSignature,
                                showClassTeacherSignature = bookletShowClassTeacherSignature,
                                signatureVersion = signatureVersion,
                                baseRenderScale = inlineBaseScale,
                                darkPreview = isDarkPreview
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(6.dp)
                            ) {
                                CrispSingleReportPage(
                                    pageAspectRatio = singlePageRatio,
                                    pageWidthPt = PdfGen.W / 2f,
                                    baseRenderScale = inlineBaseScale,
                                    renderKey = renderKey,
                                    renderBaseBitmap = {
                                        PdfGen.renderBookletPageBitmap(
                                            ctx = ctx,
                                            s = active,
                                            st = settings,
                                            pageKey = activePageKey,
                                            showFoldGuide = showFoldGuide,
                                            scale = inlineBaseScale,
                                            showCoverAddress = showCoverAddress,
                                            allStudents = allSchoolStudents,
                                            showClassHighest = includeClassHighest,
                                            showSummaryTable = includeSummaryTable,
                                            summaryColumns = summaryColumns,
                                            showHeadmasterSignature = bookletShowHeadmasterSignature,
                                            showClassTeacherSignature = bookletShowClassTeacherSignature,
                                            headmasterSignatureBitmap = signatureBmp,
                                            classTeacherSignatureBitmap = classTeacherSigBmp,
                                            darkPreview = isDarkPreview
                                        )
                                    },
                                    renderRegionBitmap = { u0, v0, u1, v1, targetScale ->
                                        PdfGen.renderPageRegionBitmap(
                                            ctx = ctx,
                                            s = active,
                                            st = settings,
                                            pageKey = activePageKey,
                                            srcLeftNorm = u0,
                                            srcTopNorm = v0,
                                            srcRightNorm = u1,
                                            srcBottomNorm = v1,
                                            scale = targetScale,
                                            showFoldGuide = showFoldGuide,
                                            showCoverAddress = showCoverAddress,
                                            allStudents = allSchoolStudents,
                                            showClassHighest = includeClassHighest,
                                            showSummaryTable = includeSummaryTable,
                                            summaryColumns = summaryColumns,
                                            showHeadmasterSignature = bookletShowHeadmasterSignature,
                                            showClassTeacherSignature = bookletShowClassTeacherSignature,
                                            headmasterSignatureBitmap = signatureBmp,
                                            classTeacherSignatureBitmap = classTeacherSigBmp,
                                            darkPreview = isDarkPreview
                                        )
                                    },
                                    zoomScale = zoomScale,
                                    panOffset = panOffset,
                                    isActive = !showFullscreenPreview,
                                    contentDescription = pageDesc,
                                    isDarkPreview = isDarkPreview
                                )
                            }
                        } else {
                            val bothScrollState = rememberScrollState()
                            var unscaledRootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                            val sheet1Key = BookletPageRenderKey(
                                student = active,
                                settings = settings,
                                pageKey = "sheet1",
                                showFoldGuide = showFoldGuide,
                                showCoverAddress = showCoverAddress,
                                allSchoolStudents = allSchoolStudents,
                                includeClassHighest = includeClassHighest,
                                includeSummaryTable = includeSummaryTable,
                                summaryColumns = summaryColumns,
                                showHeadmasterSignature = bookletShowHeadmasterSignature,
                                showClassTeacherSignature = bookletShowClassTeacherSignature,
                                signatureVersion = signatureVersion,
                                baseRenderScale = inlineBaseScale,
                                darkPreview = isDarkPreview
                            )
                            val sheet2Key = BookletPageRenderKey(
                                student = active,
                                settings = settings,
                                pageKey = "sheet2",
                                showFoldGuide = showFoldGuide,
                                showCoverAddress = showCoverAddress,
                                allSchoolStudents = allSchoolStudents,
                                includeClassHighest = includeClassHighest,
                                includeSummaryTable = includeSummaryTable,
                                summaryColumns = summaryColumns,
                                showHeadmasterSignature = bookletShowHeadmasterSignature,
                                showClassTeacherSignature = bookletShowClassTeacherSignature,
                                signatureVersion = signatureVersion,
                                baseRenderScale = inlineBaseScale,
                                darkPreview = isDarkPreview
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = zoomScale
                                        scaleY = zoomScale
                                        translationX = panOffset.x
                                        translationY = panOffset.y
                                    }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .onGloballyPositioned { unscaledRootCoords = it }
                                        .verticalScroll(bothScrollState)
                                        .padding(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    SheetOverviewCard(
                                        title = "শিট-১ (বাম: পাতা-৪ ব্যাক কভার · ডান: পাতা-১ ফ্রন্ট কভার)",
                                        ratio = fullSheetRatio,
                                        baseRenderScale = inlineBaseScale,
                                        renderKey = sheet1Key,
                                        renderBaseBitmap = {
                                            PdfGen.renderBookletPageBitmap(
                                                ctx = ctx,
                                                s = active,
                                                st = settings,
                                                pageKey = "sheet1",
                                                showFoldGuide = showFoldGuide,
                                                scale = inlineBaseScale,
                                                showCoverAddress = showCoverAddress,
                                                showHeadmasterSignature = bookletShowHeadmasterSignature,
                                                showClassTeacherSignature = bookletShowClassTeacherSignature,
                                                headmasterSignatureBitmap = signatureBmp,
                                                classTeacherSignatureBitmap = classTeacherSigBmp,
                                                darkPreview = isDarkPreview
                                            )
                                        },
                                        renderRegionBitmap = { u0, v0, u1, v1, targetScale ->
                                            PdfGen.renderPageRegionBitmap(
                                                ctx = ctx,
                                                s = active,
                                                st = settings,
                                                pageKey = "sheet1",
                                                srcLeftNorm = u0,
                                                srcTopNorm = v0,
                                                srcRightNorm = u1,
                                                srcBottomNorm = v1,
                                                scale = targetScale,
                                                showFoldGuide = showFoldGuide,
                                                showCoverAddress = showCoverAddress,
                                                showHeadmasterSignature = bookletShowHeadmasterSignature,
                                                showClassTeacherSignature = bookletShowClassTeacherSignature,
                                                headmasterSignatureBitmap = signatureBmp,
                                                classTeacherSignatureBitmap = classTeacherSigBmp,
                                                darkPreview = isDarkPreview
                                            )
                                        },
                                        viewportSize = previewSize,
                                        unscaledRootCoords = unscaledRootCoords,
                                        scrollValue = bothScrollState.value,
                                        zoomScale = zoomScale,
                                        panOffset = panOffset,
                                        isActive = !showFullscreenPreview,
                                        isDarkPreview = isDarkPreview,
                                        onOpenLeft = { selectPage("p4") },
                                        leftLabel = "পাতা-৪ বড় করুন",
                                        onOpenRight = { selectPage("p1") },
                                        rightLabel = "পাতা-১ বড় করুন"
                                    )
                                    SheetOverviewCard(
                                        title = "শিট-২ (বাম: পাতা-২ নম্বর ও গুণাবলি · ডান: পাতা-৩ চূড়ান্ত ও উপস্থিতি)",
                                        ratio = fullSheetRatio,
                                        baseRenderScale = inlineBaseScale,
                                        renderKey = sheet2Key,
                                        renderBaseBitmap = {
                                            PdfGen.renderBookletPageBitmap(
                                                ctx = ctx,
                                                s = active,
                                                st = settings,
                                                pageKey = "sheet2",
                                                showFoldGuide = showFoldGuide,
                                                scale = inlineBaseScale,
                                                allStudents = allSchoolStudents,
                                                showClassHighest = includeClassHighest,
                                                showSummaryTable = includeSummaryTable,
                                                summaryColumns = summaryColumns,
                                                darkPreview = isDarkPreview
                                            )
                                        },
                                        renderRegionBitmap = { u0, v0, u1, v1, targetScale ->
                                            PdfGen.renderPageRegionBitmap(
                                                ctx = ctx,
                                                s = active,
                                                st = settings,
                                                pageKey = "sheet2",
                                                srcLeftNorm = u0,
                                                srcTopNorm = v0,
                                                srcRightNorm = u1,
                                                srcBottomNorm = v1,
                                                scale = targetScale,
                                                showFoldGuide = showFoldGuide,
                                                allStudents = allSchoolStudents,
                                                showClassHighest = includeClassHighest,
                                                showSummaryTable = includeSummaryTable,
                                                summaryColumns = summaryColumns,
                                                darkPreview = isDarkPreview
                                            )
                                        },
                                        viewportSize = previewSize,
                                        unscaledRootCoords = unscaledRootCoords,
                                        scrollValue = bothScrollState.value,
                                        zoomScale = zoomScale,
                                        panOffset = panOffset,
                                        isActive = !showFullscreenPreview,
                                        isDarkPreview = isDarkPreview,
                                        onOpenLeft = { selectPage("p2") },
                                        leftLabel = "পাতা-২ বড় করুন",
                                        onOpenRight = { selectPage("p3") },
                                        rightLabel = "পাতা-৩ বড় করুন"
                                    )
                                }
                            }
                        }
                    }
                }
            }

            ReportStudioCompactSettingsOverlay(
                    visible = showCustomizeSheet,
                    reportDesign = reportDesign,
                    settings = settings,
                    showFoldGuide = showFoldGuide,
                    onToggleFoldGuide = { showFoldGuide = it },
                    showCoverAddress = showCoverAddress,
                    onToggleCoverAddress = onToggleCoverAddress,
                    onSaveCoverAddress = onSaveCoverAddress,
                    includeClassHighest = includeClassHighest,
                    onToggleClassHighest = onToggleClassHighest,
                    includeSummaryTable = includeSummaryTable,
                    summaryColumns = summaryColumns,
                    onToggleSummaryTable = onToggleSummaryTable,
                    onUpdateSummaryColumns = onUpdateSummaryColumns,
                    singleTermEstablishedYear = singleTermEstablishedYear,
                    onSaveSingleTermEstablishedYear = onSaveSingleTermEstablishedYear,
                    singleTermShowHeadmasterSignature = singleTermShowHeadmasterSignature,
                    onToggleSingleTermHeadmasterSignature = onToggleSingleTermHeadmasterSignature,
                    singleTermShowClassTeacherSignature = singleTermShowClassTeacherSignature,
                    onToggleSingleTermClassTeacherSignature = onToggleSingleTermClassTeacherSignature,
                    singleTermWatermarkConfig = singleTermWatermarkConfig,
                    onUpdateSingleTermWatermarkConfig = onUpdateSingleTermWatermarkConfig,
                    singleTermFontConfig = singleTermFontConfig,
                    onUpdateSingleTermFontConfig = onUpdateSingleTermFontConfig,
                    onWatermarkImageChanged = onSignaturesChanged,
                    bookletShowHeadmasterSignature = bookletShowHeadmasterSignature,
                    onToggleBookletHeadmasterSignature = onToggleBookletHeadmasterSignature,
                    bookletShowClassTeacherSignature = bookletShowClassTeacherSignature,
                    onToggleBookletClassTeacherSignature = onToggleBookletClassTeacherSignature,
                    activeStudentClassId = active.cls,
                    signatureVersion = signatureVersion,
                    onOpenSignatureHub = onOpenSignatureHub,
                    onUpdateSettings = onUpdateSettings,
                    panelHeight = overlayTargetHeight,
                    panelHeightFraction = panelHeightFraction,
                    previewViewportHeightPx = previewViewportHeightPx,
                    onDragHeightDelta = { dragAmount ->
                        val denom = if (previewViewportHeightPx > 0) {
                            previewViewportHeightPx.toFloat()
                        } else {
                            540f
                        }
                        panelHeightFraction = (panelHeightFraction - dragAmount / denom)
                            .coerceIn(0.18f, 0.94f)
                    },
                    onDragFinished = {
                        if (panelHeightFraction < 0.24f) {
                            showCustomizeSheet = false
                            panelHeightFraction = 0.50f
                        }
                    },
                    onToggleExpandShrink = {
                        panelHeightFraction = if (panelHeightFraction >= 0.72f) 0.50f else 0.85f
                    },
                    onClose = { showCustomizeSheet = false },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            // Compact Single-Row Selection Bar (swapped below preview, right above Print/PDF bar): Class + Roll + Name(Search) + Prev/Next
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, SlateOutline),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Class Selector (no prefix/suffix, e.g. ৩য়)
                    Box {
                        Surface(
                            onClick = { classMenuOpen = true },
                            shape = RoundedCornerShape(7.dp),
                            color = TealSoft,
                            border = BorderStroke(1.dp, TealContainer),
                            modifier = Modifier.height(34.dp).testTag("studio_class_dropdown")
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 7.dp, end = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    classNameBn(active.cls, settings),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TealPrimary,
                                    maxLines = 1
                                )
                                Icon(
                                    Icons.Rounded.ArrowDropDown,
                                    contentDescription = "শ্রেণি পরিবর্তন",
                                    tint = TealPrimary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                        DropdownMenu(expanded = classMenuOpen, onDismissRequest = { classMenuOpen = false }) {
                            availableClasses.forEach { c ->
                                val count = sorted.count { it.cls == c && it.name.isNotBlank() }
                                val isSel = c == active.cls
                                DropdownMenuItem(
                                    modifier = Modifier.background(if (isSel) TealContainer else Color.Transparent),
                                    text = {
                                        Text(
                                            "${classNameBn(c, settings)} শ্রেণি (${bn(count.toString())} জন)",
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSel) TealDark else SlateText
                                        )
                                    },
                                    trailingIcon = if (isSel) {
                                        { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    onClick = {
                                        classMenuOpen = false
                                        sorted.firstOrNull { it.cls == c }?.let { onSelectId(it.id) }
                                    }
                                )
                            }
                        }
                    }

                    // Roll Selector (no prefix, e.g. ০১)
                    Box {
                        Surface(
                            onClick = { rollMenuOpen = true },
                            shape = RoundedCornerShape(7.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, SlateOutline),
                            modifier = Modifier.height(34.dp).testTag("studio_roll_dropdown")
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 7.dp, end = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    bn(active.roll.toString().padStart(2, '0')),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SlateText,
                                    maxLines = 1
                                )
                                Icon(
                                    Icons.Rounded.ArrowDropDown,
                                    contentDescription = "রোল পরিবর্তন",
                                    tint = SlateMuted,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = rollMenuOpen,
                            onDismissRequest = { rollMenuOpen = false },
                            modifier = Modifier.heightIn(max = 360.dp)
                        ) {
                            classStudents.forEach { s ->
                                val isSel = s.id == active.id
                                DropdownMenuItem(
                                    modifier = Modifier.background(if (isSel) TealContainer else Color.Transparent),
                                    text = {
                                        Text(
                                            "${bn(s.roll.toString().padStart(2, '0'))} — ${s.name.ifBlank { "(নাম নেই)" }}",
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSel) TealDark else SlateText
                                        )
                                    },
                                    trailingIcon = if (isSel) {
                                        { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    onClick = {
                                        onSelectId(s.id)
                                        rollMenuOpen = false
                                    }
                                )
                            }
                        }
                    }

                    // Student Name + Search Trigger right beside Class & Roll
                    Surface(
                        onClick = { showSearchDialog = true },
                        shape = RoundedCornerShape(7.dp),
                        color = SlateBg,
                        border = BorderStroke(1.dp, SlateOutline),
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .testTag("studio_student_selector")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                active.name.ifBlank { "(নাম নেই)" },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SlateText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = "নাম বা রোল দিয়ে খুঁজুন",
                                tint = TealPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            if (classActiveIdx > 0) onSelectId(classStudents[classActiveIdx - 1].id)
                        },
                        enabled = classActiveIdx > 0,
                        shape = RoundedCornerShape(7.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, SlateOutline),
                        modifier = Modifier.size(34.dp).testTag("studio_prev_student_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "আগের শিক্ষার্থী",
                                tint = if (classActiveIdx > 0) SlateText else SlateOutline
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            if (classActiveIdx < classStudents.lastIndex) onSelectId(classStudents[classActiveIdx + 1].id)
                        },
                        enabled = classActiveIdx < classStudents.lastIndex,
                        shape = RoundedCornerShape(7.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, SlateOutline),
                        modifier = Modifier.size(34.dp).testTag("studio_next_student_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "পরের শিক্ষার্থী",
                                tint = if (classActiveIdx < classStudents.lastIndex) SlateText else SlateOutline
                            )
                        }
                    }
                }
            }

            // Bottom Compact Action Bar: Customize + Batch/Class/All + Single Print + Single PDF
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, SlateOutline),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { showCustomizeSheet = !showCustomizeSheet },
                        shape = RoundedCornerShape(8.dp),
                        color = if (showCustomizeSheet) TealSoft else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (showCustomizeSheet) 1.5.dp else 1.dp,
                            color = if (showCustomizeSheet) TealPrimary else SlateOutline
                        ),
                        modifier = Modifier.size(44.dp).testTag("studio_customize_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Tune,
                                contentDescription = "ফন্ট ও লোগো সেটিংস",
                                tint = if (showCustomizeSheet) TealPrimary else SlateText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { showBatchDialog = true },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, TealPrimary),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                        modifier = Modifier.weight(0.9f).testTag("studio_batch_btn")
                    ) {
                        Icon(Icons.Rounded.LibraryBooks, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(14.dp))
                        Text(" ব্যাচ", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TealPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { onPrintStudent(active) },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, SlateOutline),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                        modifier = Modifier.weight(0.95f).testTag("studio_print_btn")
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(14.dp))
                        Text(" প্রিন্ট", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { onEmailStudent(active) },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.65f)),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1.0f).testTag("studio_email_btn")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(14.dp))
                        Text(" ইমেইল", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TealPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = { onExportPdf(active) },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                        modifier = Modifier.weight(0.85f).testTag("studio_download_pdf_btn")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                        Text(" PDF", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }

    if (showBatchDialog) {
        BatchReportDialog(
            sortedStudents = sorted,
            initialClass = active.cls,
            settings = settings,
            reportDesign = reportDesign,
            onChangeReportDesign = onChangeReportDesign,
            singleTerm = singleTermReportTerm,
            onChangeSingleTerm = onChangeSingleTermReportTerm,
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

    // Student Quick Search Dialog (by Class, Roll, or Name)
    if (showSearchDialog) {
        var query by remember { mutableStateOf("") }
        var filterCls by remember { mutableStateOf<Int?>(active.cls) }
        val filteredList = remember(sorted, query, filterCls) {
            val q = query.trim()
            val qDigits = fromBn(q)
            sorted.filter { s ->
                val clsMatch = filterCls == null || s.cls == filterCls
                if (!clsMatch) return@filter false
                if (q.isEmpty()) return@filter true
                val rollStr = s.roll.toString()
                val rollBn = bn(rollStr)
                s.name.contains(q, ignoreCase = true) ||
                    rollStr == qDigits ||
                    rollStr.contains(qDigits) ||
                    rollBn.contains(q)
            }
        }

        Dialog(
            onDismissRequest = { showSearchDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, SlateOutline),
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .heightIn(max = 560.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "শিক্ষার্থী খুঁজুন (শ্রেণি, রোল বা নাম)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = SlateText
                        )
                        IconButton(
                            onClick = { showSearchDialog = false },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
                        }
                    }

                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("নাম বা রোল নম্বর লিখুন...", fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TealPrimary) },
                        trailingIcon = if (query.isNotEmpty()) {
                            {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "মুছুন")
                                }
                            }
                        } else null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("studio_search_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = filterCls == null,
                            onClick = { filterCls = null },
                            colors = appFilterChipColors(),
                            border = appFilterChipBorder(filterCls == null),
                            label = { Text("সব শ্রেণি", fontSize = 11.5.sp) }
                        )
                        availableClasses.forEach { c ->
                            val isSel = filterCls == c
                            FilterChip(
                                selected = isSel,
                                onClick = { filterCls = c },
                                colors = appFilterChipColors(),
                                border = appFilterChipBorder(isSel),
                                label = { Text("${classNameBn(c, settings)} শ্রেণি", fontSize = 11.5.sp) }
                            )
                        }
                    }

                    HorizontalDivider(color = SlateOutline)

                    LazyColumn(
                        modifier = Modifier.weight(1f, fill = false).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (filteredList.isEmpty()) {
                            item {
                                Text(
                                    "কোনো শিক্ষার্থী পাওয়া যায়নি",
                                    color = SlateMuted,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(vertical = 20.dp)
                                )
                            }
                        } else {
                            items(filteredList, key = { it.id }) { s ->
                                val isCurr = s.id == active.id
                                Surface(
                                    onClick = {
                                        onSelectId(s.id)
                                        showSearchDialog = false
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isCurr) TealContainer.copy(alpha = 0.7f) else SlateBg,
                                    border = BorderStroke(if (isCurr) 2.dp else 1.dp, if (isCurr) TealPrimary else SlateOutline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (isCurr) TealPrimary else MaterialTheme.colorScheme.surface
                                        ) {
                                            Text(
                                                bn(s.roll.toString().padStart(2, '0')),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = if (isCurr) Color.White else TealPrimary,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                s.name.ifBlank { "(নাম নেই)" },
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = SlateText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val meta = buildString {
                                                append("${classNameBn(s.cls, settings)} শ্রেণি")
                                                if (s.guardian.isNotBlank()) append(" · ${s.guardian}")
                                            }
                                            Text(meta, fontSize = 11.sp, color = SlateMuted, maxLines = 1)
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

    // Full-Screen Large Zoom Viewer (supports both Booklet 4-page and Single-Term Portrait)
    if (showFullscreenPreview) {
        val isSingleTerm = reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT
        val pageOrder = listOf("p1", "p2", "p3", "p4")
        val fsIdx = pageOrder.indexOf(pageView).coerceAtLeast(0)
        val fsTitle = if (isSingleTerm) {
            "${termNameBn(singleTermReportTerm)} · একক প্রান্তিক"
        } else {
            when (pageView) {
                "p1" -> "পৃষ্ঠা ১/৪ · ফ্রন্ট কভার"
                "p2" -> "পৃষ্ঠা ২/৪ · ১ম-২য় প্রান্তিক ও গুণাবলি"
                "p3" -> "পৃষ্ঠা ৩/৪ · ৩য়, চূড়ান্ত ও উপস্থিতি"
                "p4" -> "পৃষ্ঠা ৪/৪ · ব্যাক কভার"
                else -> "পুরো শিট (২ পাতা)"
            }
        }
        var fsScale by remember(reportDesign, pageView, singleTermReportTerm) { mutableFloatStateOf(1f) }
        var fsPan by remember(reportDesign, pageView, singleTermReportTerm) { mutableStateOf(Offset.Zero) }
        var fsBoxSize by remember { mutableStateOf(IntSize.Zero) }
        var showFsSettings by remember { mutableStateOf(false) }
        var fsViewportHeightPx by remember { mutableIntStateOf(0) }

        Dialog(
            onDismissRequest = {
                if (showFsSettings) {
                    showFsSettings = false
                } else {
                    showFullscreenPreview = false
                }
            },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxSize()
            ) {
                Column(Modifier.fillMaxSize()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, SlateOutline)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "${active.name} · $fsTitle",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = SlateText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    val next = (fsScale - 0.5f).coerceAtLeast(1f)
                                    fsScale = next
                                    fsPan = clampPanOffset(fsPan, next, fsBoxSize)
                                },
                                enabled = fsScale > 1.02f,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "জুম আউট")
                            }
                            Text(
                                "${bn((fsScale * 100).roundToInt().toString())}%",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TealPrimary,
                                modifier = Modifier.clickable {
                                    fsScale = 1f
                                    fsPan = Offset.Zero
                                }
                            )
                            IconButton(
                                onClick = {
                                    val next = (fsScale + 0.5f).coerceAtMost(5.5f)
                                    fsScale = next
                                    fsPan = clampPanOffset(fsPan, next, fsBoxSize)
                                },
                                enabled = fsScale < 5.45f,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "জুম ইন")
                            }
                            Surface(
                                onClick = { showFsSettings = !showFsSettings },
                                shape = RoundedCornerShape(8.dp),
                                color = if (showFsSettings) TealPrimary else TealSoft,
                                border = BorderStroke(1.dp, if (showFsSettings) TealPrimary else TealContainer),
                                modifier = Modifier
                                    .height(34.dp)
                                    .testTag("studio_fullscreen_settings_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Tune,
                                        contentDescription = "সেটিংস",
                                        tint = if (showFsSettings) Color.White else TealPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        "সেটিংস",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (showFsSettings) Color.White else TealPrimary
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    showFsSettings = false
                                    showFullscreenPreview = false
                                },
                                modifier = Modifier.size(36.dp).testTag("studio_fullscreen_close_btn")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
                            }
                        }
                    }

                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .onSizeChanged { fsViewportHeightPx = it.height }
                    ) {
                        val maxFsPanelHeight = (maxHeight * 0.90f).coerceAtLeast(240.dp)
                        val fsOverlayTargetHeight = if (fsViewportHeightPx > 0) {
                            with(density) { (fsViewportHeightPx * panelHeightFraction).toDp() }
                                .coerceIn(170.dp, maxFsPanelHeight)
                        } else {
                            (maxHeight * panelHeightFraction).coerceIn(170.dp, maxFsPanelHeight)
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(SlateBg)
                                .clipToBounds()
                                .onSizeChanged { fsBoxSize = it }
                            .pointerInput(reportDesign, pageView, singleTermReportTerm, fsBoxSize) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    var swipeDx = 0f
                                    var swipeDy = 0f
                                    var swipeHandled = false
                                    do {
                                        val event = awaitPointerEvent()
                                        val pressed = event.changes.count { it.pressed }
                                        if (pressed >= 2) {
                                            swipeHandled = true
                                            val z = event.calculateZoom()
                                            val p = event.calculatePan()
                                            if (z != 1f || p != Offset.Zero) {
                                                val ns = (fsScale * z).coerceIn(1f, 5.5f)
                                                fsScale = ns
                                                fsPan = clampPanOffset(fsPan + p, ns, fsBoxSize)
                                                event.changes.forEach { it.consume() }
                                            }
                                        } else if (fsScale > 1.02f && pressed == 1) {
                                            val p = event.calculatePan()
                                            if (p != Offset.Zero) {
                                                fsPan = clampPanOffset(fsPan + p, fsScale, fsBoxSize)
                                                event.changes.forEach { it.consume() }
                                            }
                                        } else if (!swipeHandled && pressed == 1) {
                                            val p = event.calculatePan()
                                            swipeDx += p.x
                                            swipeDy += p.y
                                            if (abs(swipeDx) > 75f && abs(swipeDx) > abs(swipeDy) * 1.4f) {
                                                swipeHandled = true
                                                event.changes.forEach { it.consume() }
                                                if (isSingleTerm) {
                                                    if (swipeDx < 0f && singleTermReportTerm < 3) {
                                                        onChangeSingleTermReportTerm(singleTermReportTerm + 1)
                                                    } else if (swipeDx > 0f && singleTermReportTerm > 1) {
                                                        onChangeSingleTermReportTerm(singleTermReportTerm - 1)
                                                    }
                                                } else if (swipeDx < 0f) {
                                                    val next = if (pageView == "both") "p1" else pageOrder[(fsIdx + 1).coerceAtMost(pageOrder.lastIndex)]
                                                    selectPage(next)
                                                } else {
                                                    val prev = if (pageView == "both") "p4" else pageOrder[(fsIdx - 1).coerceAtLeast(0)]
                                                    selectPage(prev)
                                                }
                                            }
                                        }
                                    } while (event.changes.any { it.pressed })
                                }
                            }
                            .pointerInput(reportDesign, pageView, singleTermReportTerm) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (fsScale > 1.05f) {
                                            fsScale = 1f
                                            fsPan = Offset.Zero
                                        } else {
                                            fsScale = 2.5f
                                            fsPan = Offset.Zero
                                        }
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val fsBaseScale = 2.8f
                        if (!isSingleTerm && pageView == "both") {
                            val fsScrollState = rememberScrollState()
                            var fsRootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                            val sheet1Key = BookletPageRenderKey(
                                student = active,
                                settings = settings,
                                pageKey = "sheet1",
                                showFoldGuide = showFoldGuide,
                                showCoverAddress = showCoverAddress,
                                allSchoolStudents = allSchoolStudents,
                                includeClassHighest = includeClassHighest,
                                includeSummaryTable = includeSummaryTable,
                                summaryColumns = summaryColumns,
                                showHeadmasterSignature = bookletShowHeadmasterSignature,
                                showClassTeacherSignature = bookletShowClassTeacherSignature,
                                signatureVersion = signatureVersion,
                                baseRenderScale = fsBaseScale,
                                darkPreview = isDarkPreview
                            )
                            val sheet2Key = BookletPageRenderKey(
                                student = active,
                                settings = settings,
                                pageKey = "sheet2",
                                showFoldGuide = showFoldGuide,
                                showCoverAddress = showCoverAddress,
                                allSchoolStudents = allSchoolStudents,
                                includeClassHighest = includeClassHighest,
                                includeSummaryTable = includeSummaryTable,
                                summaryColumns = summaryColumns,
                                showHeadmasterSignature = bookletShowHeadmasterSignature,
                                showClassTeacherSignature = bookletShowClassTeacherSignature,
                                signatureVersion = signatureVersion,
                                baseRenderScale = fsBaseScale,
                                darkPreview = isDarkPreview
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = fsScale
                                        scaleY = fsScale
                                        translationX = fsPan.x
                                        translationY = fsPan.y
                                    }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .onGloballyPositioned { fsRootCoords = it }
                                        .verticalScroll(fsScrollState)
                                        .padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    CrispSheetPaperCanvas(
                                        ratio = fullSheetRatio,
                                        baseRenderScale = fsBaseScale,
                                        renderKey = sheet1Key,
                                        renderBaseBitmap = {
                                            PdfGen.renderBookletPageBitmap(
                                                ctx = ctx,
                                                s = active,
                                                st = settings,
                                                pageKey = "sheet1",
                                                showFoldGuide = showFoldGuide,
                                                scale = fsBaseScale,
                                                showCoverAddress = showCoverAddress,
                                                showHeadmasterSignature = bookletShowHeadmasterSignature,
                                                showClassTeacherSignature = bookletShowClassTeacherSignature,
                                                headmasterSignatureBitmap = signatureBmp,
                                                classTeacherSignatureBitmap = classTeacherSigBmp,
                                                darkPreview = isDarkPreview
                                            )
                                        },
                                        renderRegionBitmap = { u0, v0, u1, v1, targetScale ->
                                            PdfGen.renderPageRegionBitmap(
                                                ctx = ctx,
                                                s = active,
                                                st = settings,
                                                pageKey = "sheet1",
                                                srcLeftNorm = u0,
                                                srcTopNorm = v0,
                                                srcRightNorm = u1,
                                                srcBottomNorm = v1,
                                                scale = targetScale,
                                                showFoldGuide = showFoldGuide,
                                                showCoverAddress = showCoverAddress,
                                                showHeadmasterSignature = bookletShowHeadmasterSignature,
                                                showClassTeacherSignature = bookletShowClassTeacherSignature,
                                                headmasterSignatureBitmap = signatureBmp,
                                                classTeacherSignatureBitmap = classTeacherSigBmp,
                                                darkPreview = isDarkPreview
                                            )
                                        },
                                        viewportSize = fsBoxSize,
                                        unscaledRootCoords = fsRootCoords,
                                        scrollValue = fsScrollState.value,
                                        zoomScale = fsScale,
                                        panOffset = fsPan,
                                        isActive = true,
                                        description = "শিট-১: ব্যাক ও ফ্রন্ট কভার",
                                        isDarkPreview = isDarkPreview
                                    )
                                    CrispSheetPaperCanvas(
                                        ratio = fullSheetRatio,
                                        baseRenderScale = fsBaseScale,
                                        renderKey = sheet2Key,
                                        renderBaseBitmap = {
                                            PdfGen.renderBookletPageBitmap(
                                                ctx = ctx,
                                                s = active,
                                                st = settings,
                                                pageKey = "sheet2",
                                                showFoldGuide = showFoldGuide,
                                                scale = fsBaseScale,
                                                allStudents = allSchoolStudents,
                                                showClassHighest = includeClassHighest,
                                                showSummaryTable = includeSummaryTable,
                                                summaryColumns = summaryColumns,
                                                darkPreview = isDarkPreview
                                            )
                                        },
                                        renderRegionBitmap = { u0, v0, u1, v1, targetScale ->
                                            PdfGen.renderPageRegionBitmap(
                                                ctx = ctx,
                                                s = active,
                                                st = settings,
                                                pageKey = "sheet2",
                                                srcLeftNorm = u0,
                                                srcTopNorm = v0,
                                                srcRightNorm = u1,
                                                srcBottomNorm = v1,
                                                scale = targetScale,
                                                showFoldGuide = showFoldGuide,
                                                allStudents = allSchoolStudents,
                                                showClassHighest = includeClassHighest,
                                                showSummaryTable = includeSummaryTable,
                                                summaryColumns = summaryColumns,
                                                darkPreview = isDarkPreview
                                            )
                                        },
                                        viewportSize = fsBoxSize,
                                        unscaledRootCoords = fsRootCoords,
                                        scrollValue = fsScrollState.value,
                                        zoomScale = fsScale,
                                        panOffset = fsPan,
                                        isActive = true,
                                        description = "শিট-২: নম্বর ও চূড়ান্ত ফলাফল",
                                        isDarkPreview = isDarkPreview
                                    )
                                }
                            }
                        } else if (isSingleTerm) {
                            val renderKey = SingleTermPageRenderKey(
                                student = active,
                                settings = settings,
                                term = singleTermReportTerm,
                                allSchoolStudents = allSchoolStudents,
                                establishedYear = singleTermEstablishedYear,
                                showHeadmasterSignature = singleTermShowHeadmasterSignature,
                                showClassTeacherSignature = singleTermShowClassTeacherSignature,
                                watermarkConfig = singleTermWatermarkConfig,
                                fontConfig = singleTermFontConfig,
                                signatureVersion = signatureVersion,
                                signatureBmp = signatureBmp,
                                classTeacherSigBmp = classTeacherSigBmp,
                                customWatermarkBmp = customWatermarkBmp,
                                baseRenderScale = fsBaseScale,
                                darkPreview = isDarkPreview
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(6.dp)
                            ) {
                                CrispSingleReportPage(
                                    pageAspectRatio = singleTermRatio,
                                    pageWidthPt = SingleTermReportPdfGen.W.toFloat(),
                                    baseRenderScale = fsBaseScale,
                                    renderKey = renderKey,
                                    renderBaseBitmap = {
                                        SingleTermReportPdfGen.renderPageBitmap(
                                            ctx = ctx,
                                            student = active,
                                            st = settings,
                                            term = singleTermReportTerm,
                                            allStudents = allSchoolStudents,
                                            establishedYear = singleTermEstablishedYear,
                                            showHeadmasterSignature = singleTermShowHeadmasterSignature,
                                            signatureBitmap = signatureBmp,
                                            watermarkConfig = singleTermWatermarkConfig,
                                            customWatermarkBitmap = customWatermarkBmp,
                                            showClassTeacherSignature = singleTermShowClassTeacherSignature,
                                            classTeacherSignatureBitmap = classTeacherSigBmp,
                                            fontConfig = singleTermFontConfig,
                                            scale = fsBaseScale,
                                            darkPreview = isDarkPreview
                                        )
                                    },
                                    renderRegionBitmap = { u0, v0, u1, v1, targetScale ->
                                        SingleTermReportPdfGen.renderRegionBitmap(
                                            ctx = ctx,
                                            student = active,
                                            st = settings,
                                            term = singleTermReportTerm,
                                            allStudents = allSchoolStudents,
                                            establishedYear = singleTermEstablishedYear,
                                            showHeadmasterSignature = singleTermShowHeadmasterSignature,
                                            signatureBitmap = signatureBmp,
                                            srcLeftNorm = u0,
                                            srcTopNorm = v0,
                                            srcRightNorm = u1,
                                            srcBottomNorm = v1,
                                            scale = targetScale,
                                            watermarkConfig = singleTermWatermarkConfig,
                                            customWatermarkBitmap = customWatermarkBmp,
                                            showClassTeacherSignature = singleTermShowClassTeacherSignature,
                                            classTeacherSignatureBitmap = classTeacherSigBmp,
                                            fontConfig = singleTermFontConfig,
                                            darkPreview = isDarkPreview
                                        )
                                    },
                                    zoomScale = fsScale,
                                    panOffset = fsPan,
                                    isActive = true,
                                    contentDescription = fsTitle,
                                    isDarkPreview = isDarkPreview
                                )
                            }
                        } else {
                            val activePageKey = if (pageView in pageOrder) pageView else "p1"
                            val renderKey = BookletPageRenderKey(
                                student = active,
                                settings = settings,
                                pageKey = activePageKey,
                                showFoldGuide = showFoldGuide,
                                showCoverAddress = showCoverAddress,
                                allSchoolStudents = allSchoolStudents,
                                includeClassHighest = includeClassHighest,
                                includeSummaryTable = includeSummaryTable,
                                summaryColumns = summaryColumns,
                                showHeadmasterSignature = bookletShowHeadmasterSignature,
                                showClassTeacherSignature = bookletShowClassTeacherSignature,
                                signatureVersion = signatureVersion,
                                baseRenderScale = fsBaseScale,
                                darkPreview = isDarkPreview
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(6.dp)
                            ) {
                                CrispSingleReportPage(
                                    pageAspectRatio = singlePageRatio,
                                    pageWidthPt = PdfGen.W / 2f,
                                    baseRenderScale = fsBaseScale,
                                    renderKey = renderKey,
                                    renderBaseBitmap = {
                                        PdfGen.renderBookletPageBitmap(
                                            ctx = ctx,
                                            s = active,
                                            st = settings,
                                            pageKey = activePageKey,
                                            showFoldGuide = showFoldGuide,
                                            scale = fsBaseScale,
                                            showCoverAddress = showCoverAddress,
                                            allStudents = allSchoolStudents,
                                            showClassHighest = includeClassHighest,
                                            showSummaryTable = includeSummaryTable,
                                            summaryColumns = summaryColumns,
                                            showHeadmasterSignature = bookletShowHeadmasterSignature,
                                            showClassTeacherSignature = bookletShowClassTeacherSignature,
                                            headmasterSignatureBitmap = signatureBmp,
                                            classTeacherSignatureBitmap = classTeacherSigBmp,
                                            darkPreview = isDarkPreview
                                        )
                                    },
                                    renderRegionBitmap = { u0, v0, u1, v1, targetScale ->
                                        PdfGen.renderPageRegionBitmap(
                                            ctx = ctx,
                                            s = active,
                                            st = settings,
                                            pageKey = activePageKey,
                                            srcLeftNorm = u0,
                                            srcTopNorm = v0,
                                            srcRightNorm = u1,
                                            srcBottomNorm = v1,
                                            scale = targetScale,
                                            showFoldGuide = showFoldGuide,
                                            showCoverAddress = showCoverAddress,
                                            allStudents = allSchoolStudents,
                                            showClassHighest = includeClassHighest,
                                            showSummaryTable = includeSummaryTable,
                                            summaryColumns = summaryColumns,
                                            showHeadmasterSignature = bookletShowHeadmasterSignature,
                                            showClassTeacherSignature = bookletShowClassTeacherSignature,
                                            headmasterSignatureBitmap = signatureBmp,
                                            classTeacherSignatureBitmap = classTeacherSigBmp,
                                            darkPreview = isDarkPreview
                                        )
                                    },
                                    zoomScale = fsScale,
                                    panOffset = fsPan,
                                    isActive = true,
                                    contentDescription = fsTitle,
                                    isDarkPreview = isDarkPreview
                                )
                            }
                        }
                        }

                        ReportStudioCompactSettingsOverlay(
                            visible = showFsSettings,
                            reportDesign = reportDesign,
                            settings = settings,
                            showFoldGuide = showFoldGuide,
                            onToggleFoldGuide = { showFoldGuide = it },
                            showCoverAddress = showCoverAddress,
                            onToggleCoverAddress = onToggleCoverAddress,
                            onSaveCoverAddress = onSaveCoverAddress,
                            includeClassHighest = includeClassHighest,
                            onToggleClassHighest = onToggleClassHighest,
                            includeSummaryTable = includeSummaryTable,
                            summaryColumns = summaryColumns,
                            onToggleSummaryTable = onToggleSummaryTable,
                            onUpdateSummaryColumns = onUpdateSummaryColumns,
                            singleTermEstablishedYear = singleTermEstablishedYear,
                            onSaveSingleTermEstablishedYear = onSaveSingleTermEstablishedYear,
                            singleTermShowHeadmasterSignature = singleTermShowHeadmasterSignature,
                            onToggleSingleTermHeadmasterSignature = onToggleSingleTermHeadmasterSignature,
                            singleTermShowClassTeacherSignature = singleTermShowClassTeacherSignature,
                            onToggleSingleTermClassTeacherSignature = onToggleSingleTermClassTeacherSignature,
                            singleTermWatermarkConfig = singleTermWatermarkConfig,
                            onUpdateSingleTermWatermarkConfig = onUpdateSingleTermWatermarkConfig,
                            singleTermFontConfig = singleTermFontConfig,
                            onUpdateSingleTermFontConfig = onUpdateSingleTermFontConfig,
                            onWatermarkImageChanged = onSignaturesChanged,
                            bookletShowHeadmasterSignature = bookletShowHeadmasterSignature,
                            onToggleBookletHeadmasterSignature = onToggleBookletHeadmasterSignature,
                            bookletShowClassTeacherSignature = bookletShowClassTeacherSignature,
                            onToggleBookletClassTeacherSignature = onToggleBookletClassTeacherSignature,
                            activeStudentClassId = active.cls,
                            signatureVersion = signatureVersion,
                            onOpenSignatureHub = { clsId ->
                                showFsSettings = false
                                showFullscreenPreview = false
                                onOpenSignatureHub(clsId)
                            },
                            onUpdateSettings = onUpdateSettings,
                            panelHeight = fsOverlayTargetHeight,
                            panelHeightFraction = panelHeightFraction,
                            previewViewportHeightPx = fsViewportHeightPx,
                            onDragHeightDelta = { dragAmount ->
                                val denom = if (fsViewportHeightPx > 0) {
                                    fsViewportHeightPx.toFloat()
                                } else {
                                    600f
                                }
                                panelHeightFraction = (panelHeightFraction - dragAmount / denom)
                                    .coerceIn(0.18f, 0.94f)
                            },
                            onDragFinished = {
                                if (panelHeightFraction < 0.24f) {
                                    showFsSettings = false
                                    panelHeightFraction = 0.50f
                                }
                            },
                            onToggleExpandShrink = {
                                panelHeightFraction = if (panelHeightFraction >= 0.72f) 0.50f else 0.85f
                            },
                            onClose = { showFsSettings = false },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, SlateOutline)
                    ) {
                        if (isSingleTerm) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                (1..3).forEach { termNum ->
                                    val isSel = singleTermReportTerm == termNum
                                    Surface(
                                        onClick = { onChangeSingleTermReportTerm(termNum) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSel) TealPrimary else SlateBg,
                                        border = BorderStroke(1.dp, if (isSel) TealPrimary else SlateOutline),
                                        modifier = Modifier.weight(1f).height(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                termNameBn(termNum),
                                                fontSize = 12.sp,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSel) Color.White else SlateText
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (pageView == "both") selectPage("p4")
                                        else if (fsIdx > 0) selectPage(pageOrder[fsIdx - 1])
                                    },
                                    enabled = pageView == "both" || fsIdx > 0
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null)
                                    Text("আগের পাতা")
                                }
                                Text(
                                    if (pageView == "both") "পুরো শিট" else "পৃষ্ঠা ${bn((fsIdx + 1).toString())} / ৪",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = TealPrimary,
                                    modifier = Modifier.clickable {
                                        if (pageView == "both") selectPage(lastSinglePage) else pageView = "both"
                                    }
                                )
                                OutlinedButton(
                                    onClick = {
                                        if (pageView == "both") selectPage("p1")
                                        else if (fsIdx < pageOrder.lastIndex) selectPage(pageOrder[fsIdx + 1])
                                    },
                                    enabled = pageView == "both" || fsIdx < pageOrder.lastIndex
                                ) {
                                    Text("পরের পাতা")
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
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
private fun CrispSingleReportPage(
    pageAspectRatio: Float,
    pageWidthPt: Float,
    baseRenderScale: Float,
    renderKey: Any,
    renderBaseBitmap: suspend () -> Bitmap,
    renderRegionBitmap: suspend (Float, Float, Float, Float, Float) -> Bitmap?,
    zoomScale: Float,
    panOffset: Offset,
    isActive: Boolean,
    contentDescription: String,
    isDarkPreview: Boolean = AppThemeState.isDark,
    modifier: Modifier = Modifier
) {
    val baseBmp by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = renderKey
    ) {
        value = withContext(Dispatchers.Default) {
            renderBaseBitmap().asImageBitmap()
        }
    }

    var detailPatch by remember(renderKey) { mutableStateOf<ReportDetailPatch?>(null) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer(
                scaleX = zoomScale,
                scaleY = zoomScale,
                translationX = panOffset.x,
                translationY = panOffset.y
            ),
        contentAlignment = Alignment.Center
    ) {
        val availW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val availH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val availableRatio = availW / availH
        val isWidthConstrained = availableRatio <= pageAspectRatio
        val paperW = if (isWidthConstrained) availW else availH * pageAspectRatio
        val paperH = if (isWidthConstrained) availW / pageAspectRatio else availH
        val paperLeft = (availW - paperW) / 2f
        val paperTop = (availH - paperH) / 2f

        LaunchedEffect(
            isActive,
            zoomScale,
            panOffset,
            availW,
            availH,
            paperW,
            paperH,
            paperLeft,
            paperTop,
            renderKey
        ) {
            val req = if (!isActive) {
                null
            } else {
                computeCrispDetailRegion(
                    pageWidthPt = pageWidthPt,
                    baseRenderScale = baseRenderScale,
                    zoomScale = zoomScale,
                    panOffset = panOffset,
                    viewportW = availW,
                    viewportH = availH,
                    paperLeft = paperLeft,
                    paperTop = paperTop,
                    paperW = paperW,
                    paperH = paperH
                )
            }
            if (req == null) {
                detailPatch = null
                return@LaunchedEffect
            }
            delay(75L)
            val rendered = withContext(Dispatchers.Default) {
                renderRegionBitmap(req.u0, req.v0, req.u1, req.v1, req.targetScale)?.asImageBitmap()
            }
            detailPatch = rendered?.let {
                ReportDetailPatch(bitmap = it, u0 = req.u0, v0 = req.v0, u1 = req.u1, v1 = req.v1)
            }
        }

        val paperModifier = if (!isWidthConstrained) {
            Modifier.fillMaxHeight().aspectRatio(pageAspectRatio)
        } else {
            Modifier.fillMaxWidth().aspectRatio(pageAspectRatio)
        }

        Surface(
            color = if (isDarkPreview) Color(DocPreviewTheme.DARK_PAPER_BG) else Color.White,
            border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.9f)),
            shadowElevation = 4.dp,
            shape = RoundedCornerShape(8.dp),
            modifier = paperModifier.semantics {
                this.contentDescription = contentDescription
            }
        ) {
            val loaded = baseBmp
            if (loaded != null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cw = size.width.roundToInt().coerceAtLeast(1)
                    val ch = size.height.roundToInt().coerceAtLeast(1)
                    drawImage(
                        image = loaded,
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(cw, ch),
                        filterQuality = FilterQuality.High
                    )
                    val patch = if (isActive && zoomScale > 1.15f) detailPatch else null
                    if (patch != null) {
                        val dstLeft = (patch.u0 * size.width).roundToInt()
                        val dstTop = (patch.v0 * size.height).roundToInt()
                        val dstRight = (patch.u1 * size.width).roundToInt()
                        val dstBottom = (patch.v1 * size.height).roundToInt()
                        val dw = (dstRight - dstLeft).coerceAtLeast(1)
                        val dh = (dstBottom - dstTop).coerceAtLeast(1)
                        drawImage(
                            image = patch.bitmap,
                            dstOffset = IntOffset(dstLeft, dstTop),
                            dstSize = IntSize(dw, dh),
                            filterQuality = FilterQuality.High
                        )
                    }
                }
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = TealPrimary, modifier = Modifier.size(28.dp))
                }
            }
        }
    }
}

@Composable
private fun CrispSheetPaperCanvas(
    ratio: Float,
    baseRenderScale: Float,
    renderKey: Any,
    renderBaseBitmap: suspend () -> Bitmap,
    renderRegionBitmap: suspend (Float, Float, Float, Float, Float) -> Bitmap?,
    viewportSize: IntSize,
    unscaledRootCoords: LayoutCoordinates?,
    scrollValue: Int,
    zoomScale: Float,
    panOffset: Offset,
    isActive: Boolean,
    description: String,
    isDarkPreview: Boolean = AppThemeState.isDark
) {
    val baseBmp by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = renderKey
    ) {
        value = withContext(Dispatchers.Default) {
            renderBaseBitmap().asImageBitmap()
        }
    }

    var detailPatch by remember(renderKey) { mutableStateOf<ReportDetailPatch?>(null) }
    var paperCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    LaunchedEffect(
        isActive,
        zoomScale,
        panOffset,
        scrollValue,
        viewportSize,
        unscaledRootCoords,
        paperCoords,
        renderKey
    ) {
        val root = unscaledRootCoords
        val paper = paperCoords
        if (!isActive ||
            zoomScale <= 1.15f ||
            root == null ||
            paper == null ||
            !root.isAttached ||
            !paper.isAttached ||
            viewportSize.width <= 0 ||
            viewportSize.height <= 0
        ) {
            detailPatch = null
            return@LaunchedEffect
        }

        val pos = root.localPositionOf(paper, Offset.Zero)
        val req = computeCrispDetailRegion(
            pageWidthPt = PdfGen.W.toFloat(),
            baseRenderScale = baseRenderScale,
            zoomScale = zoomScale,
            panOffset = panOffset,
            viewportW = viewportSize.width.toFloat(),
            viewportH = viewportSize.height.toFloat(),
            paperLeft = pos.x,
            paperTop = pos.y,
            paperW = paper.size.width.toFloat(),
            paperH = paper.size.height.toFloat()
        )
        if (req == null) {
            detailPatch = null
            return@LaunchedEffect
        }

        delay(75L)
        val rendered = withContext(Dispatchers.Default) {
            renderRegionBitmap(req.u0, req.v0, req.u1, req.v1, req.targetScale)?.asImageBitmap()
        }
        detailPatch = rendered?.let {
            ReportDetailPatch(bitmap = it, u0 = req.u0, v0 = req.v0, u1 = req.u1, v1 = req.v1)
        }
    }

    Surface(
        color = if (isDarkPreview) Color(DocPreviewTheme.DARK_PAPER_BG) else Color.White,
        border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.9f)),
        shadowElevation = 2.dp,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(ratio)
            .semantics {
                this.contentDescription = description
            }
    ) {
        val loaded = baseBmp
        if (loaded != null) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { paperCoords = it }
            ) {
                val cw = size.width.roundToInt().coerceAtLeast(1)
                val ch = size.height.roundToInt().coerceAtLeast(1)
                drawImage(
                    image = loaded,
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(cw, ch),
                    filterQuality = FilterQuality.High
                )
                val patch = if (isActive && zoomScale > 1.15f) detailPatch else null
                if (patch != null) {
                    val dstLeft = (patch.u0 * size.width).roundToInt()
                    val dstTop = (patch.v0 * size.height).roundToInt()
                    val dstRight = (patch.u1 * size.width).roundToInt()
                    val dstBottom = (patch.v1 * size.height).roundToInt()
                    val dw = (dstRight - dstLeft).coerceAtLeast(1)
                    val dh = (dstBottom - dstTop).coerceAtLeast(1)
                    drawImage(
                        image = patch.bitmap,
                        dstOffset = IntOffset(dstLeft, dstTop),
                        dstSize = IntSize(dw, dh),
                        filterQuality = FilterQuality.High
                    )
                }
            }
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = TealPrimary, modifier = Modifier.size(26.dp))
            }
        }
    }
}

@Composable
private fun SheetOverviewCard(
    title: String,
    ratio: Float,
    baseRenderScale: Float,
    renderKey: Any,
    renderBaseBitmap: suspend () -> Bitmap,
    renderRegionBitmap: suspend (Float, Float, Float, Float, Float) -> Bitmap?,
    viewportSize: IntSize,
    unscaledRootCoords: LayoutCoordinates?,
    scrollValue: Int,
    zoomScale: Float,
    panOffset: Offset,
    isActive: Boolean,
    isDarkPreview: Boolean = AppThemeState.isDark,
    onOpenLeft: () -> Unit,
    leftLabel: String,
    onOpenRight: () -> Unit,
    rightLabel: String
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, fontSize = 11.sp, color = SlateMuted)
            CrispSheetPaperCanvas(
                ratio = ratio,
                baseRenderScale = baseRenderScale,
                renderKey = renderKey,
                renderBaseBitmap = renderBaseBitmap,
                renderRegionBitmap = renderRegionBitmap,
                viewportSize = viewportSize,
                unscaledRootCoords = unscaledRootCoords,
                scrollValue = scrollValue,
                zoomScale = zoomScale,
                panOffset = panOffset,
                isActive = isActive,
                description = title,
                isDarkPreview = isDarkPreview
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenLeft,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.ZoomOutMap, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(leftLabel, fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = onOpenRight,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.ZoomOutMap, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(rightLabel, fontSize = 11.sp)
                }
            }
        }
    }
}
