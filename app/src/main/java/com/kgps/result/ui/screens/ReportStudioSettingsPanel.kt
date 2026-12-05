package com.kgps.result.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.BENGALI_PDF_FONT_LIST
import com.kgps.result.DPE_LOGO_LIST
import com.kgps.result.ENGLISH_PDF_FONT_LIST
import com.kgps.result.ReportCardDesign
import com.kgps.result.ReportSummaryColumn
import com.kgps.result.Settings
import com.kgps.result.SignatureHubStore
import com.kgps.result.SingleTermFontConfig
import com.kgps.result.SingleTermWatermarkConfig
import com.kgps.result.bn
import com.kgps.result.classShortBn
import com.kgps.result.ui.components.SummaryTableConfigCard
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun ReportStudioCompactSettingsOverlay(
    visible: Boolean,
    reportDesign: ReportCardDesign,
    settings: Settings,
    showFoldGuide: Boolean,
    onToggleFoldGuide: (Boolean) -> Unit,
    showCoverAddress: Boolean,
    onToggleCoverAddress: (Boolean) -> Unit,
    onSaveCoverAddress: (String) -> Unit,
    includeClassHighest: Boolean,
    onToggleClassHighest: (Boolean) -> Unit,
    includeSummaryTable: Boolean,
    summaryColumns: List<ReportSummaryColumn>,
    onToggleSummaryTable: (Boolean) -> Unit,
    onUpdateSummaryColumns: (List<ReportSummaryColumn>) -> Unit,
    singleTermEstablishedYear: String,
    onSaveSingleTermEstablishedYear: (String) -> Unit,
    singleTermShowHeadmasterSignature: Boolean,
    onToggleSingleTermHeadmasterSignature: (Boolean) -> Unit,
    singleTermShowClassTeacherSignature: Boolean = true,
    onToggleSingleTermClassTeacherSignature: (Boolean) -> Unit = {},
    singleTermWatermarkConfig: SingleTermWatermarkConfig = SingleTermWatermarkConfig(),
    onUpdateSingleTermWatermarkConfig: (SingleTermWatermarkConfig) -> Unit = {},
    singleTermFontConfig: SingleTermFontConfig = SingleTermFontConfig(),
    onUpdateSingleTermFontConfig: (SingleTermFontConfig) -> Unit = {},
    onWatermarkImageChanged: () -> Unit = {},
    bookletShowHeadmasterSignature: Boolean = false,
    onToggleBookletHeadmasterSignature: (Boolean) -> Unit = {},
    bookletShowClassTeacherSignature: Boolean = false,
    onToggleBookletClassTeacherSignature: (Boolean) -> Unit = {},
    activeStudentClassId: Int = 1,
    signatureVersion: Int = 0,
    onOpenSignatureHub: (Int) -> Unit = {},
    onUpdateSettings: (Settings) -> Unit,
    panelHeight: Dp,
    panelHeightFraction: Float,
    previewViewportHeightPx: Int,
    onDragHeightDelta: (Float) -> Unit,
    onDragFinished: () -> Unit,
    onToggleExpandShrink: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tabTitles = remember(reportDesign) {
        if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) {
            listOf("ফন্ট ও লোগো", "জলছাপ", "ঠিকানা ও স্বাক্ষর")
        } else {
            listOf("ফন্ট ও লোগো", "ঠিকানা ও ভাঁজ", "নম্বর ও সারাংশ")
        }
    }
    var selectedTab by remember { mutableIntStateOf(0) }
    LaunchedEffect(reportDesign) {
        if (selectedTab > tabTitles.lastIndex) {
            selectedTab = tabTitles.lastIndex
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(tween(220)) { it } + fadeIn(tween(180)),
        exit = slideOutVertically(tween(180)) { it } + fadeOut(tween(140)),
        modifier = modifier
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
            border = BorderStroke(1.dp, SlateOutline),
            tonalElevation = 3.dp,
            shadowElevation = 12.dp,
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .height(panelHeight)
                .imePadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag("studio_customize_slide_panel")
        ) {
            Column(Modifier.fillMaxSize()) {
                // Draggable Top Handle + Compact Header + Quick Resize + Close
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(previewViewportHeightPx) {
                            detectVerticalDragGestures(
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    onDragHeightDelta(dragAmount)
                                },
                                onDragEnd = { onDragFinished() },
                                onDragCancel = { onDragFinished() }
                            )
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 5.dp, bottom = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(38.dp)
                                .height(4.dp)
                                .background(SlateOutline, RoundedCornerShape(999.dp))
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 4.dp, bottom = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) {
                                    "একক প্রান্তিক সেটিংস"
                                } else {
                                    "বুকলেট রিপোর্ট সেটিংস"
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = TealDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "উপরে টেনে বড় করুন · নিচে নামিয়ে ছোট করুন",
                                fontSize = 8.5.sp,
                                color = SlateMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val isLargePanel = panelHeightFraction >= 0.72f
                        IconButton(
                            onClick = onToggleExpandShrink,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("studio_customize_resize_btn")
                        ) {
                            Icon(
                                imageVector = if (isLargePanel) Icons.Rounded.UnfoldLess else Icons.Rounded.UnfoldMore,
                                contentDescription = if (isLargePanel) "প্যানেল ছোট করুন" else "প্যানেল বড় করুন",
                                tint = TealPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        IconButton(
                            onClick = onClose,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("studio_customize_done_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "প্যানেল বন্ধ করুন",
                                tint = SlateMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = SlateOutline.copy(alpha = 0.55f))

                // Compact Sub-Tabs Strip (Admit Card / Seat Plan style)
                Surface(
                    color = SlateBg,
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        tabTitles.forEachIndexed { idx, title ->
                            val isSel = selectedTab == idx
                            Surface(
                                onClick = { selectedTab = idx },
                                shape = RoundedCornerShape(7.dp),
                                color = if (isSel) TealPrimary else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(29.dp)
                                    .testTag("studio_customize_tab_$idx")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = title,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSel) Color.White else SlateText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Compact Scrollable Tab Body
                androidx.compose.runtime.key(reportDesign, selectedTab) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(start = 8.dp, end = 8.dp, top = 2.dp, bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        when (selectedTab) {
                            0 -> StudioFontsAndLogoTab(
                                reportDesign = reportDesign,
                                settings = settings,
                                singleTermFontConfig = singleTermFontConfig,
                                onUpdateSingleTermFontConfig = onUpdateSingleTermFontConfig,
                                onUpdateSettings = onUpdateSettings
                            )

                            1 -> if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) {
                                StudioSingleTermWatermarkTab(
                                    config = singleTermWatermarkConfig,
                                    signatureVersion = signatureVersion,
                                    onUpdateConfig = onUpdateSingleTermWatermarkConfig,
                                    onWatermarkImageChanged = onWatermarkImageChanged
                                )
                            } else {
                                StudioBookletAddressAndFoldTab(
                                    visible = visible,
                                    settings = settings,
                                    activeStudentClassId = activeStudentClassId,
                                    signatureVersion = signatureVersion,
                                    showCoverAddress = showCoverAddress,
                                    showFoldGuide = showFoldGuide,
                                    showHeadmasterSignature = bookletShowHeadmasterSignature,
                                    showClassTeacherSignature = bookletShowClassTeacherSignature,
                                    onToggleCoverAddress = onToggleCoverAddress,
                                    onSaveAddress = onSaveCoverAddress,
                                    onToggleFoldGuide = onToggleFoldGuide,
                                    onToggleHeadmasterSignature = onToggleBookletHeadmasterSignature,
                                    onToggleClassTeacherSignature = onToggleBookletClassTeacherSignature,
                                    onOpenSignatureHub = onOpenSignatureHub
                                )
                            }

                            else -> if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) {
                                StudioSingleTermInfoAndSigTab(
                                    visible = visible,
                                    settings = settings,
                                    activeStudentClassId = activeStudentClassId,
                                    signatureVersion = signatureVersion,
                                    establishedYear = singleTermEstablishedYear,
                                    showHeadmasterSignature = singleTermShowHeadmasterSignature,
                                    showClassTeacherSignature = singleTermShowClassTeacherSignature,
                                    onSaveAddress = onSaveCoverAddress,
                                    onSaveEstablishedYear = onSaveSingleTermEstablishedYear,
                                    onToggleHeadmasterSignature = onToggleSingleTermHeadmasterSignature,
                                    onToggleClassTeacherSignature = onToggleSingleTermClassTeacherSignature,
                                    onOpenSignatureHub = onOpenSignatureHub
                                )
                            } else {
                                StudioBookletMarksAndSummaryTab(
                                    includeClassHighest = includeClassHighest,
                                    includeSummaryTable = includeSummaryTable,
                                    summaryColumns = summaryColumns,
                                    onToggleClassHighest = onToggleClassHighest,
                                    onToggleSummaryTable = onToggleSummaryTable,
                                    onUpdateSummaryColumns = onUpdateSummaryColumns
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioFontsAndLogoTab(
    reportDesign: ReportCardDesign,
    settings: Settings,
    singleTermFontConfig: SingleTermFontConfig,
    onUpdateSingleTermFontConfig: (SingleTermFontConfig) -> Unit,
    onUpdateSettings: (Settings) -> Unit
) {
    StudioCompactGroupCard(title = "বাংলা ও ইংরেজি ফন্ট (PDF)") {
        Text("বাংলা ফন্ট", fontSize = 10.sp, color = SlateMuted, fontWeight = FontWeight.Medium)
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            BENGALI_PDF_FONT_LIST.forEach { font ->
                val isSel = settings.pdfFont == font.id
                StudioCompactPillChip(
                    label = font.labelBn.substringBefore(" ("),
                    selected = isSel,
                    onClick = { onUpdateSettings(settings.copy(pdfFont = font.id)) },
                    testTag = "studio_font_${font.id}"
                )
            }
        }

        Spacer(Modifier.height(2.dp))
        Text("ইংরেজি ফন্ট (সংখ্যা ও কোড)", fontSize = 10.sp, color = SlateMuted, fontWeight = FontWeight.Medium)
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            ENGLISH_PDF_FONT_LIST.forEach { font ->
                val isSel = settings.pdfEnglishFont == font.id
                StudioCompactPillChip(
                    label = font.labelBn.substringBefore(" ("),
                    selected = isSel,
                    onClick = { onUpdateSettings(settings.copy(pdfEnglishFont = font.id)) },
                    testTag = "studio_font_${font.id}"
                )
            }
        }
    }

    StudioCompactGroupCard(title = "লোগো / জলছাপ (প্রাথমিক শিক্ষা অধিদপ্তর)") {
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            DPE_LOGO_LIST.forEach { logo ->
                val isSel = settings.dpeLogo == logo.id
                StudioCompactPillChip(
                    label = logo.labelBn.substringBefore(" ("),
                    selected = isSel,
                    onClick = { onUpdateSettings(settings.copy(dpeLogo = logo.id)) },
                    testTag = "studio_logo_${logo.id}"
                )
            }
        }
    }

    if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) {
        val isModified = abs(singleTermFontConfig.safeHeaderScale - 1.0f) > 0.02f ||
            abs(singleTermFontConfig.safeStudentInfoScale - 1.0f) > 0.02f ||
            abs(singleTermFontConfig.safeTableScale - 1.0f) > 0.02f ||
            abs(singleTermFontConfig.safeFooterScale - 1.0f) > 0.02f

        StudioCompactGroupCard(title = "একক প্রান্তিক ফন্ট সাইজ (ভাগ অনুযায়ী)") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState())
                ) {
                    listOf(
                        "ছোট ৯০%" to 0.90f,
                        "ডিফল্ট ১০০%" to 1.00f,
                        "বড় ১১৫%" to 1.15f
                    ).forEach { (label, presetScale) ->
                        val active = abs(singleTermFontConfig.safeHeaderScale - presetScale) < 0.02f &&
                            abs(singleTermFontConfig.safeStudentInfoScale - presetScale) < 0.02f &&
                            abs(singleTermFontConfig.safeTableScale - presetScale) < 0.02f &&
                            abs(singleTermFontConfig.safeFooterScale - presetScale) < 0.02f
                        StudioCompactPillChip(
                            label = label,
                            selected = active,
                            onClick = {
                                onUpdateSingleTermFontConfig(
                                    SingleTermFontConfig(
                                        headerScale = presetScale,
                                        studentInfoScale = presetScale,
                                        tableScale = presetScale,
                                        footerScale = presetScale
                                    )
                                )
                            },
                            testTag = "studio_font_preset_${(presetScale * 100).roundToInt()}"
                        )
                    }
                }
                if (isModified) {
                    Spacer(Modifier.width(4.dp))
                    Surface(
                        onClick = { onUpdateSingleTermFontConfig(SingleTermFontConfig()) },
                        color = TealSoft,
                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.testTag("studio_font_size_reset_all_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = TealDark, modifier = Modifier.size(12.dp))
                            Text("রিসেট", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TealDark)
                        }
                    }
                }
            }

            // Section 1: Header & Banner
            StudioFontPartSliderCard(
                partTitle = "ভাগ ১: শীর্ষ শিরোনাম, ঠিকানা ও ব্যানার",
                partSubtitle = "সরকারি শিরোনাম, বিদ্যালয়, ঠিকানা, মূল্যায়ন ব্যানার ও গ্রেড সারণি",
                value = singleTermFontConfig.safeHeaderScale,
                onValueChange = { onUpdateSingleTermFontConfig(singleTermFontConfig.copy(headerScale = it)) },
                tagSuffix = "header"
            )

            // Section 2: Student Info Row
            StudioFontPartSliderCard(
                partTitle = "ভাগ ২: শিক্ষার্থীর তথ্য সারি",
                partSubtitle = "শিক্ষার্থীর নাম, শ্রেণি, রোল নম্বর ও শিক্ষাবর্ষ",
                value = singleTermFontConfig.safeStudentInfoScale,
                onValueChange = { onUpdateSingleTermFontConfig(singleTermFontConfig.copy(studentInfoScale = it)) },
                tagSuffix = "student_info"
            )

            // Section 3: Main Marks & Summary Tables
            StudioFontPartSliderCard(
                partTitle = "ভাগ ৩: নম্বর ও ফলাফল সারণি",
                partSubtitle = "মূল নম্বর সারণির কলাম, বিষয় নম্বর, সর্বমোট ও নিচের সারসংক্ষেপ",
                value = singleTermFontConfig.safeTableScale,
                onValueChange = { onUpdateSingleTermFontConfig(singleTermFontConfig.copy(tableScale = it)) },
                tagSuffix = "table"
            )

            // Section 4: Footer Signatures
            StudioFontPartSliderCard(
                partTitle = "ভাগ ৪: স্বাক্ষরের পদবি",
                partSubtitle = "শ্রেণি শিক্ষক ও প্রধান শিক্ষকের স্বাক্ষর লাইন লেখা",
                value = singleTermFontConfig.safeFooterScale,
                onValueChange = { onUpdateSingleTermFontConfig(singleTermFontConfig.copy(footerScale = it)) },
                tagSuffix = "footer"
            )
        }
    }
}

@Composable
private fun StudioFontPartSliderCard(
    partTitle: String,
    partSubtitle: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    tagSuffix: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(partSubtitle, fontSize = 9.sp, color = SlateMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            AdmitCompactSliderControl(
                label = partTitle,
                value = value,
                defaultValue = 1.0f,
                valueRange = 0.75f..1.40f,
                snapStep = 0.05f,
                resetThreshold = 0.03f,
                valueFormatter = { "${bn((it * 100f).roundToInt().toString())}%" },
                onValueChange = onValueChange,
                sliderTestTag = "studio_font_${tagSuffix}_slider",
                resetTestTag = "studio_font_${tagSuffix}_reset"
            )
        }
    }
}

@Composable
private fun StudioBookletAddressAndFoldTab(
    visible: Boolean,
    settings: Settings,
    activeStudentClassId: Int,
    signatureVersion: Int,
    showCoverAddress: Boolean,
    showFoldGuide: Boolean,
    showHeadmasterSignature: Boolean,
    showClassTeacherSignature: Boolean,
    onToggleCoverAddress: (Boolean) -> Unit,
    onSaveAddress: (String) -> Unit,
    onToggleFoldGuide: (Boolean) -> Unit,
    onToggleHeadmasterSignature: (Boolean) -> Unit,
    onToggleClassTeacherSignature: (Boolean) -> Unit,
    onOpenSignatureHub: (Int) -> Unit
) {
    val ctx = LocalContext.current
    val hmReady = remember(signatureVersion) { SignatureHubStore.hasHeadmasterSignature(ctx) }
    val ctReady = remember(signatureVersion, activeStudentClassId) {
        SignatureHubStore.hasClassTeacherSignature(ctx, activeStudentClassId)
    }
    var addressDraft by remember(visible, settings.schoolAddress) {
        mutableStateOf(settings.schoolAddress)
    }
    StudioCompactGroupCard(title = "বিদ্যালয়ের ঠিকানা (পাতা-১ প্রচ্ছদ)") {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggleCoverAddress(!showCoverAddress) }
        ) {
            Checkbox(
                checked = showCoverAddress,
                onCheckedChange = onToggleCoverAddress,
                modifier = Modifier.testTag("studio_cover_address_checkbox")
            )
            Column(Modifier.weight(1f)) {
                Text(
                    "পাতা-১ প্রচ্ছদে বিদ্যালয়ের ঠিকানা দেখান",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = SlateText
                )
                Text(
                    "বিদ্যালয়ের নামের নিচে ছোট ফন্টে দেখাবে",
                    fontSize = 9.5.sp,
                    color = SlateMuted
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = addressDraft,
                onValueChange = { addressDraft = it },
                label = { Text("বিদ্যালয়ের ঠিকানা", fontSize = 11.sp) },
                placeholder = { Text("যেমন: আলফাডাঙ্গা, ফরিদপুর", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("studio_address_input")
            )
            val trimmedDraft = addressDraft.trim()
            if (trimmedDraft != settings.schoolAddress.trim()) {
                Button(
                    onClick = { onSaveAddress(trimmedDraft) },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("studio_save_address_btn")
                ) {
                    Text("সংরক্ষণ", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    StudioCompactGroupCard(title = "পৃষ্ঠার ভাঁজ-রেখা") {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggleFoldGuide(!showFoldGuide) }
        ) {
            Checkbox(
                checked = showFoldGuide,
                onCheckedChange = onToggleFoldGuide,
                modifier = Modifier.testTag("studio_fold_guide_checkbox")
            )
            Text("মাঝখানের ভাঁজ-রেখা দেখান (A4 → A5)", fontSize = 11.5.sp, color = SlateText)
        }
    }

    StudioCompactGroupCard(title = "ব্যাক কভার (পাতা-৪) ডিজিটাল স্বাক্ষর") {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggleHeadmasterSignature(!showHeadmasterSignature) }
        ) {
            Checkbox(
                checked = showHeadmasterSignature,
                onCheckedChange = onToggleHeadmasterSignature,
                modifier = Modifier.testTag("studio_booklet_hm_sig_checkbox")
            )
            Column(Modifier.weight(1f)) {
                Text("প্রধান শিক্ষকের স্বাক্ষর (ডান কলাম)", fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = SlateText)
                Text(
                    if (hmReady) "স্বাক্ষর হাব থেকে যুক্ত আছে" else "স্বাক্ষর ছবি যুক্ত নেই",
                    fontSize = 9.5.sp,
                    color = if (hmReady) TealDark else SlateMuted
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggleClassTeacherSignature(!showClassTeacherSignature) }
        ) {
            Checkbox(
                checked = showClassTeacherSignature,
                onCheckedChange = onToggleClassTeacherSignature,
                modifier = Modifier.testTag("studio_booklet_ct_sig_checkbox")
            )
            Column(Modifier.weight(1f)) {
                Text("শ্রেণি শিক্ষকের স্বাক্ষর (মাঝের কলাম)", fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = SlateText)
                Text(
                    if (ctReady) "${classShortBn(activeStudentClassId, settings)} শ্রেণির স্বাক্ষর যুক্ত আছে" else "${classShortBn(activeStudentClassId, settings)} শ্রেণির স্বাক্ষর নেই",
                    fontSize = 9.5.sp,
                    color = if (ctReady) TealDark else SlateMuted
                )
            }
        }
        OutlinedButton(
            onClick = { onOpenSignatureHub(activeStudentClassId) },
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 38.dp).testTag("studio_booklet_open_sig_hub_btn")
        ) {
            Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
            Text("মূল সেটিংস (স্বাক্ষর হাব)-এ পরিবর্তন করুন", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun StudioSingleTermInfoAndSigTab(
    visible: Boolean,
    settings: Settings,
    activeStudentClassId: Int,
    signatureVersion: Int,
    establishedYear: String,
    showHeadmasterSignature: Boolean,
    showClassTeacherSignature: Boolean,
    onSaveAddress: (String) -> Unit,
    onSaveEstablishedYear: (String) -> Unit,
    onToggleHeadmasterSignature: (Boolean) -> Unit,
    onToggleClassTeacherSignature: (Boolean) -> Unit,
    onOpenSignatureHub: (Int) -> Unit
) {
    val ctx = LocalContext.current
    val hmReady = remember(signatureVersion) { SignatureHubStore.hasHeadmasterSignature(ctx) }
    val ctReady = remember(signatureVersion, activeStudentClassId) {
        SignatureHubStore.hasClassTeacherSignature(ctx, activeStudentClassId)
    }
    var addressDraft by remember(visible, settings.schoolAddress) {
        mutableStateOf(settings.schoolAddress)
    }
    var estdDraft by remember(visible, establishedYear) {
        mutableStateOf(establishedYear)
    }

    StudioCompactGroupCard(title = "বিদ্যালয়ের ঠিকানা ও স্থাপিত সাল") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = addressDraft,
                onValueChange = { addressDraft = it },
                label = { Text("বিদ্যালয়ের ঠিকানা", fontSize = 11.sp) },
                placeholder = { Text("যেমন: উপজেলা: আলফাডাঙ্গা, জেলা: ফরিদপুর।", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("studio_address_input")
            )
            val trimmedAddr = addressDraft.trim()
            if (trimmedAddr != settings.schoolAddress.trim()) {
                Button(
                    onClick = { onSaveAddress(trimmedAddr) },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("studio_save_address_btn")
                ) {
                    Text("সংরক্ষণ", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = estdDraft,
                onValueChange = { estdDraft = it },
                label = { Text("স্থাপিত সাল (ঐচ্ছিক)", fontSize = 11.sp) },
                placeholder = { Text("যেমন: ১৯৭৩ খ্রি.", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("studio_estd_input")
            )
            val trimmedEstd = estdDraft.trim()
            if (trimmedEstd != establishedYear.trim()) {
                Button(
                    onClick = { onSaveEstablishedYear(trimmedEstd) },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("studio_save_estd_btn")
                ) {
                    Text("সংরক্ষণ", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    StudioCompactGroupCard(title = "স্বাক্ষর প্রদর্শন (স্বাক্ষর হাব)") {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggleClassTeacherSignature(!showClassTeacherSignature) }
        ) {
            Checkbox(
                checked = showClassTeacherSignature,
                onCheckedChange = onToggleClassTeacherSignature,
                modifier = Modifier.testTag("studio_single_term_ct_sig_checkbox")
            )
            Column(Modifier.weight(1f)) {
                Text(
                    "শ্রেণি শিক্ষকের ডিজিটাল স্বাক্ষর দেখান",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = SlateText
                )
                Text(
                    if (ctReady) "${classShortBn(activeStudentClassId, settings)} শ্রেণির স্বাক্ষর যুক্ত আছে" else "${classShortBn(activeStudentClassId, settings)} শ্রেণির স্বাক্ষর যুক্ত নেই",
                    fontSize = 9.5.sp,
                    color = if (ctReady) TealDark else SlateMuted
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggleHeadmasterSignature(!showHeadmasterSignature) }
        ) {
            Checkbox(
                checked = showHeadmasterSignature,
                onCheckedChange = onToggleHeadmasterSignature,
                modifier = Modifier.testTag("studio_single_term_hm_sig_checkbox")
            )
            Column(Modifier.weight(1f)) {
                Text(
                    "প্রধান শিক্ষকের ডিজিটাল স্বাক্ষর দেখান",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = SlateText
                )
                Text(
                    if (hmReady) "স্বাক্ষর হাব থেকে যুক্ত আছে" else "স্বাক্ষর ছবি যুক্ত নেই",
                    fontSize = 9.5.sp,
                    color = if (hmReady) TealDark else SlateMuted
                )
            }
        }
        OutlinedButton(
            onClick = { onOpenSignatureHub(activeStudentClassId) },
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 38.dp).testTag("studio_single_term_open_sig_hub_btn")
        ) {
            Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
            Text("মূল সেটিংস (স্বাক্ষর হাব)-এ পরিবর্তন করুন", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun StudioBookletMarksAndSummaryTab(
    includeClassHighest: Boolean,
    includeSummaryTable: Boolean,
    summaryColumns: List<ReportSummaryColumn>,
    onToggleClassHighest: (Boolean) -> Unit,
    onToggleSummaryTable: (Boolean) -> Unit,
    onUpdateSummaryColumns: (List<ReportSummaryColumn>) -> Unit
) {
    StudioCompactGroupCard(title = "৩য় পৃষ্ঠার সর্বোচ্চ গড় নম্বর") {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggleClassHighest(!includeClassHighest) }
        ) {
            Checkbox(
                checked = includeClassHighest,
                onCheckedChange = onToggleClassHighest,
                modifier = Modifier.testTag("studio_class_highest_checkbox")
            )
            Column(Modifier.weight(1f)) {
                Text("৩য় পৃষ্ঠায় 'সর্বোচ্চ গড় নম্বর' কলাম যোগ করুন", fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                Text(
                    "চূড়ান্ত ফলাফলের অধীনে সর্বোচ্চ গড় নম্বর দেখাবে",
                    fontSize = 9.5.sp,
                    color = SlateMuted
                )
            }
        }
    }

    SummaryTableConfigCard(
        includeSummaryTable = includeSummaryTable,
        selectedColumns = summaryColumns,
        onToggleInclude = onToggleSummaryTable,
        onUpdateColumns = onUpdateSummaryColumns,
        initiallyExpanded = true,
        collapsibleWhenEnabled = false,
        testTagPrefix = "studio_summary"
    )
}

@Composable
private fun StudioCompactGroupCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        color = SlateBg.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.85f)),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = title,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = TealDark
            )
            content()
        }
    }
}

@Composable
private fun StudioCompactPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) TealSoft else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (selected) TealPrimary else SlateOutline),
        modifier = Modifier
            .height(30.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) TealDark else SlateText,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
