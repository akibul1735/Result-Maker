package com.kgps.result.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCode
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.BlankSheetQrMeta
import com.kgps.result.RELIGIONS
import com.kgps.result.SheetQrCodec
import com.kgps.result.ai.ClassSheetImportScope
import com.kgps.result.ai.ClassSheetKind
import com.kgps.result.ai.GeminiQuotaTracker
import com.kgps.result.ai.MultiPageScanQueue
import com.kgps.result.ai.MultiScanProgressState
import com.kgps.result.ai.QueuedPageStatus
import com.kgps.result.ai.QueuedScanPage
import com.kgps.result.ai.SheetScanDetection
import com.kgps.result.ai.VisionFilterMode
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.classShortBn
import com.kgps.result.cloud.TeacherPermissions
import com.kgps.result.subjectsFor
import com.kgps.result.termNameBn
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

internal enum class ScannerConfigMenu {
    MODE,
    TARGET
}

@Composable
internal fun ScannerConfigMenuBar(
    activeMenu: ScannerConfigMenu?,
    onToggleMenu: (ScannerConfigMenu?) -> Unit,
    scanMode: String,
    canManageStudents: Boolean,
    importScope: ClassSheetImportScope,
    sheetKindHint: ClassSheetKind? = null,
    clsHint: Int?,
    termHint: Int?,
    subKeyHint: String?,
    teacherNote: String,
    permissions: TeacherPermissions,
    autoDetectedActive: Boolean = false,
    onResetToAuto: () -> Unit = {},
    onChangeScanMode: (String) -> Unit,
    onOpenCsvImport: () -> Unit,
    onChangeScope: (ClassSheetImportScope) -> Unit,
    onChangeSheetKind: (ClassSheetKind?) -> Unit = {},
    onChangeCls: (Int?) -> Unit,
    onChangeTerm: (Int?) -> Unit,
    onChangeSub: (String?) -> Unit,
    onChangeTeacherNote: (String) -> Unit
) {
    val allowedClasses = remember(permissions) { permissions.effectiveClasses() }
    val previewCls = clsHint ?: allowedClasses.firstOrNull() ?: 3
    val subs = remember(previewCls, permissions) {
        subjectsFor(previewCls, RELIGIONS.first()).filter { permissions.canEditSubject(it.key) }
    }
    val subLabel = subKeyHint?.let { k -> subs.find { it.key == k }?.bn ?: k }
    val modeSubtitle = when (scanMode) {
        "auto" -> "অটো শনাক্ত"
        "class" -> when (sheetKindHint) {
            ClassSheetKind.SINGLE_TERM_MARKS -> "শ্রেণি · ১ প্রা."
            ClassSheetKind.THREE_TERM_MARKS -> "শ্রেণি · ৩ প্রা."
            ClassSheetKind.ATTENDANCE_TRAITS -> "শ্রেণি · হাজিরা"
            ClassSheetKind.MONTHLY_ATTENDANCE -> "শ্রেণি · মাসিক"
            ClassSheetKind.CUSTOM_FORM -> "শ্রেণি · কাস্টম"
            null -> "শ্রেণি তালিকা"
        }
        else -> "একক (১ জন)"
    }
    val hasAnyTargetHint = clsHint != null || termHint != null || subKeyHint != null || sheetKindHint != null
    val targetSubtitle = when {
        scanMode == "auto" && !hasAnyTargetHint ->
            if (teacherNote.isNotBlank()) "অটো · নির্দেশনা" else "অটো শনাক্ত"
        scanMode == "single" && !hasAnyTargetHint ->
            if (teacherNote.isNotBlank()) "নির্দেশনা যুক্ত" else "অটো / নির্দেশনা"
        else -> {
            val cText = clsHint?.let { classShortBn(it) } ?: "অটো"
            when (sheetKindHint) {
                ClassSheetKind.ATTENDANCE_TRAITS -> "$cText · উপস্থিতি"
                ClassSheetKind.MONTHLY_ATTENDANCE -> {
                    val tText = termHint?.let { "${bn(it.toString())} প্রা." } ?: "প্রান্তিক ছাড়া"
                    "$cText · $tText · মাসিক"
                }
                ClassSheetKind.CUSTOM_FORM -> {
                    val tText = termHint?.let { "${bn(it.toString())} প্রা." }
                    if (tText != null) "$cText · $tText · কাস্টম" else "$cText · কাস্টম"
                }
                ClassSheetKind.THREE_TERM_MARKS -> "$cText · ৩ প্রা. · ${subLabel ?: "অটো"}"
                else -> {
                    val tText = termHint?.let { "${bn(it.toString())} প্রা." } ?: "অটো"
                    if (subLabel != null) "$cText · $tText · $subLabel" else "$cText · $tText · অটো"
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // 1. Single top row menu: ধরন | লক্ষ্য | CSV
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ConfigTopMenuChip(
                title = "ধরন",
                subtitle = modeSubtitle,
                icon = Icons.Rounded.SwapHoriz,
                expanded = activeMenu == ScannerConfigMenu.MODE,
                isAutoBadge = autoDetectedActive,
                testTag = "scanner_menu_mode",
                modifier = Modifier.weight(0.95f),
                onClick = {
                    onToggleMenu(if (activeMenu == ScannerConfigMenu.MODE) null else ScannerConfigMenu.MODE)
                }
            )
            ConfigTopMenuChip(
                title = "লক্ষ্য",
                subtitle = targetSubtitle,
                icon = Icons.Rounded.Tune,
                expanded = activeMenu == ScannerConfigMenu.TARGET,
                isAutoBadge = autoDetectedActive && hasAnyTargetHint,
                testTag = "scanner_menu_target",
                modifier = Modifier.weight(1.35f),
                onClick = {
                    onToggleMenu(if (activeMenu == ScannerConfigMenu.TARGET) null else ScannerConfigMenu.TARGET)
                }
            )
            if (canManageStudents) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, SlateOutline),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onOpenCsvImport() }
                        .testTag("scanner_open_csv_btn")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Rounded.UploadFile,
                            contentDescription = "CSV ইমপোর্ট",
                            tint = TealPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            "CSV",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SlateText
                        )
                    }
                }
            }
        }

        // Only the tapped menu's options open below the menu bar
        AnimatedVisibility(
            visible = activeMenu != null,
            enter = fadeIn(tween(170)) + expandVertically(tween(210)),
            exit = fadeOut(tween(130)) + shrinkVertically(tween(170))
        ) {
            activeMenu?.let { section ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AnimatedContent(
                        targetState = section,
                        transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(110)) },
                        label = "scanner_config_panel"
                    ) { current ->
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            when (current) {
                                ScannerConfigMenu.MODE -> {
                                    Surface(
                                        color = SlateSurfaceVariant,
                                        border = BorderStroke(1.dp, SlateOutline),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(2.dp),
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            listOf(
                                                Triple("auto", "অটো", "scan_mode_auto_chip"),
                                                Triple("class", "শ্রেণি তালিকা", "scan_mode_class_chip"),
                                                Triple("single", "একক (১ জন)", "scan_mode_single_chip")
                                            ).forEach { (modeKey, modeLabel, tag) ->
                                                val isSel = scanMode == modeKey
                                                Surface(
                                                    color = if (isSel) TealPrimary else Color.Transparent,
                                                    shape = RoundedCornerShape(6.dp),
                                                    modifier = Modifier
                                                        .weight(if (modeKey == "auto") 0.85f else 1f)
                                                        .clickable {
                                                            onChangeScanMode(modeKey)
                                                            onToggleMenu(null)
                                                        }
                                                        .testTag(tag)
                                                ) {
                                                    Text(
                                                        modeLabel,
                                                        fontSize = 11.sp,
                                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isSel) Color.White else SlateText,
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 7.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                ScannerConfigMenu.TARGET -> {
                                    val canResetToAuto = scanMode != "auto" || hasAnyTargetHint || importScope != ClassSheetImportScope.AUTO
                                    if (canResetToAuto) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                if (autoDetectedActive) "স্ক্যান থেকে অটো-ফিল হয়েছে" else "ম্যানুয়াল লক্ষ্য সেট করা",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = if (autoDetectedActive) TealDark else SlateMuted
                                            )
                                            Surface(
                                                color = TealSoft,
                                                border = BorderStroke(1.dp, TealContainer),
                                                shape = RoundedCornerShape(6.dp),
                                                modifier = Modifier
                                                    .clickable { onResetToAuto() }
                                                    .testTag("scan_target_reset_auto_btn")
                                            ) {
                                                Text(
                                                    "অটো রিসেট",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = TealDark,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }

                                    if (scanMode != "single") {
                                        // শীটের ধরন (অটো / ১ প্রান্তিক / ৩ প্রান্তিক / উপস্থিতি / মাসিক / কাস্টম)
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
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                listOf(
                                                    null to "অটো",
                                                    ClassSheetKind.SINGLE_TERM_MARKS to "১ প্রান্তিক",
                                                    ClassSheetKind.THREE_TERM_MARKS to "৩ প্রান্তিক",
                                                    ClassSheetKind.ATTENDANCE_TRAITS to "উপস্থিতি",
                                                    ClassSheetKind.MONTHLY_ATTENDANCE to "মাসিক",
                                                    ClassSheetKind.CUSTOM_FORM to "কাস্টম"
                                                ).forEach { (kindOpt, label) ->
                                                    val isSel = sheetKindHint == kindOpt
                                                    val tagKey = kindOpt?.name?.lowercase() ?: "auto"
                                                    Surface(
                                                        color = if (isSel) TealPrimary else Color.Transparent,
                                                        shape = RoundedCornerShape(6.dp),
                                                        modifier = Modifier
                                                            .clickable { onChangeSheetKind(kindOpt) }
                                                            .testTag("scan_kind_${tagKey}_btn")
                                                    ) {
                                                        Text(
                                                            label,
                                                            fontSize = 10.sp,
                                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (isSel) Color.White else SlateText,
                                                            textAlign = TextAlign.Center,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        ClassSheetHintSelectors(
                                            clsHint = clsHint,
                                            termHint = termHint,
                                            subKeyHint = subKeyHint,
                                            permissions = permissions,
                                            showTerm = sheetKindHint == null ||
                                                sheetKindHint == ClassSheetKind.SINGLE_TERM_MARKS ||
                                                sheetKindHint == ClassSheetKind.MONTHLY_ATTENDANCE ||
                                                sheetKindHint == ClassSheetKind.CUSTOM_FORM,
                                            showSubject = sheetKindHint == null ||
                                                sheetKindHint == ClassSheetKind.SINGLE_TERM_MARKS ||
                                                sheetKindHint == ClassSheetKind.THREE_TERM_MARKS,
                                            onChangeCls = onChangeCls,
                                            onChangeTerm = onChangeTerm,
                                            onChangeSub = onChangeSub
                                        )

                                        if (sheetKindHint == null || sheetKindHint == ClassSheetKind.SINGLE_TERM_MARKS) {
                                            Surface(
                                                color = SlateSurfaceVariant,
                                                border = BorderStroke(1.dp, SlateOutline),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    Modifier
                                                        .fillMaxWidth()
                                                        .padding(2.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    listOf(
                                                        ClassSheetImportScope.AUTO to "অটো",
                                                        ClassSheetImportScope.BOTH to "সব অংশ",
                                                        ClassSheetImportScope.CONT_ONLY to "ধারাবাহিক",
                                                        ClassSheetImportScope.WR_ONLY to "সামষ্টিক"
                                                    ).forEach { (scopeOpt, label) ->
                                                        val isSel = importScope == scopeOpt
                                                        Surface(
                                                            color = if (isSel) TealPrimary else Color.Transparent,
                                                            shape = RoundedCornerShape(6.dp),
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .clickable { onChangeScope(scopeOpt) }
                                                                .testTag("scan_scope_${scopeOpt.name.lowercase()}_btn")
                                                        ) {
                                                            Text(
                                                                label,
                                                                fontSize = 10.sp,
                                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                                color = if (isSel) Color.White else SlateText,
                                                                textAlign = TextAlign.Center,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.padding(horizontal = 3.dp, vertical = 5.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = teacherNote,
                                        onValueChange = onChangeTeacherNote,
                                        label = {
                                            Text(
                                                "নির্দেশনা (ঐচ্ছিক, যেমন: রোল ১-৩৬ শুধু ধারাবাহিক)",
                                                fontSize = 10.5.sp
                                            )
                                        },
                                        singleLine = true,
                                        textStyle = TextStyle(fontSize = 12.sp),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("ai_scanner_note_input")
                                    )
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
private fun ConfigTopMenuChip(
    title: String,
    subtitle: String,
    icon: ImageVector,
    expanded: Boolean,
    isAutoBadge: Boolean = false,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = if (expanded) TealPrimary else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (expanded) TealPrimary else SlateOutline),
        shape = RoundedCornerShape(9.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (expanded) Color.White else TealPrimary,
                modifier = Modifier.size(14.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = title,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (expanded) Color.White.copy(alpha = 0.85f) else SlateMuted,
                        maxLines = 1
                    )
                    if (isAutoBadge) {
                        Surface(
                            color = if (expanded) Color.White.copy(alpha = 0.22f) else TealSoft,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "অটো",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (expanded) Color.White else TealDark,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp)
                            )
                        }
                    }
                }
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (expanded) Color.White else SlateText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = if (expanded) Color.White else SlateMuted,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
internal fun ScannerPhotoAndActionCard(
    scanMode: String,
    selectedImageBitmap: Bitmap?,
    detectedSheetQr: BlankSheetQrMeta? = null,
    sheetDetectionSource: String? = null,
    sheetDetection: SheetScanDetection? = null,
    resolvedTemplateMeta: BlankSheetQrMeta? = null,
    resolvedTemplateSource: String? = null,
    resolvingSheetTemplate: Boolean = false,
    documentEnhance: Boolean,
    filterMode: VisionFilterMode = VisionFilterMode.fromBoolean(documentEnhance),
    canRestoreOriginal: Boolean = false,
    autoCleanedActive: Boolean = false,
    scanDelaySec: Int = GeminiQuotaTracker.DEFAULT_SCAN_DELAY_SEC,
    preparedStatsLabel: String?,
    preparedStatsGood: Boolean,
    loadingImage: Boolean = false,
    loadingStepBn: String? = null,
    analyzingImage: Boolean,
    queuedPages: List<QueuedScanPage> = emptyList(),
    activePageId: String? = null,
    multiScanProgress: MultiScanProgressState = MultiScanProgressState(),
    onLaunchCamera: () -> Unit,
    onLaunchGallery: () -> Unit,
    galleryMenuContent: @Composable () -> Unit = {},
    onFocusPage: (String) -> Unit = {},
    onToggleConfirmedPage: ((String) -> Unit)? = null,
    onRemovePage: (String) -> Unit = {},
    onCancelQueue: () -> Unit = {},
    onAskClearImage: () -> Unit,
    onOpenZoom: () -> Unit,
    onOpenZoomPage: (String) -> Unit = { _ -> onOpenZoom() },
    onOpenCrop: () -> Unit,
    onRotateImage: () -> Unit,
    onToggleDocumentEnhance: (Boolean) -> Unit,
    onSelectFilterMode: (VisionFilterMode) -> Unit = { m -> onToggleDocumentEnhance(m.isEnhanced) },
    onRestoreOriginal: () -> Unit = {},
    onOpenDelaySettings: () -> Unit = {},
    onScan: () -> Unit,
    onLoadSample: () -> Unit
) {
    val hasImage = selectedImageBitmap != null || queuedPages.isNotEmpty()
    val queueFull = queuedPages.size >= MultiPageScanQueue.MAX_QUEUED_PAGES
    val queueBusy = analyzingImage || multiScanProgress.isRunning

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(11.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Exactly two capture entry points: Camera (ML Kit auto-crop + fallback) & Gallery (multi-select auto-crop)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onLaunchCamera,
                    enabled = !queueBusy && !queueFull,
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("ai_batch_camera_btn"),
                    shape = RoundedCornerShape(9.dp)
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = "ক্যামেরা", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (queuedPages.isEmpty()) {
                            "ক্যামেরা"
                        } else {
                            "ক্যামেরা (${bn(queuedPages.size.toString())}/${bn(MultiPageScanQueue.MAX_QUEUED_PAGES.toString())})"
                        },
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onLaunchGallery,
                    enabled = !queueBusy && !queueFull,
                    border = BorderStroke(1.dp, SlateOutline),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("ai_pick_photo_btn")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = "গ্যালারি", tint = TealDark, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("গ্যালারি", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = SlateText, maxLines = 1)
                }
                if (hasImage && !queueBusy) {
                    OutlinedButton(
                        onClick = onAskClearImage,
                        contentPadding = PaddingValues(0.dp),
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ai_clear_photo_btn")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "সব ছবি সরান", modifier = Modifier.size(18.dp))
                    }
                }
            }
            if (queuedPages.isEmpty() && !loadingImage) {
                Text(
                    text = "ক্যামেরা বা গ্যালারি থেকে ছবি নিলেই ক্রপ ও সোজা করে নম্বর স্পষ্ট ফিল্টার ও QR স্ক্যান হবে।",
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp,
                    color = SlateMuted
                )
            }

            // Horizontal multi-page queue strip
            if (queuedPages.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("ai_queue_thumbnail_strip"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    queuedPages.forEachIndexed { index, page ->
                        val isActive = page.id == activePageId
                        val tileBorder = when {
                            page.isConfirmedAdded -> EmeraldGrade
                            isActive -> TealPrimary
                            page.status == QueuedPageStatus.FAILED -> RoseDanger
                            page.status == QueuedPageStatus.DONE -> EmeraldGrade
                            page.status == QueuedPageStatus.SCANNING -> TealDark
                            else -> SlateOutline
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(if (isActive || page.isConfirmedAdded) 2.dp else 1.dp, tileBorder),
                            color = SlateSurfaceVariant,
                            modifier = Modifier
                                .size(width = 74.dp, height = 90.dp)
                                .clickable {
                                    if (isActive && selectedImageBitmap?.isRecycled == false) onOpenZoom() else onFocusPage(page.id)
                                }
                                .testTag("ai_queue_page_${index + 1}")
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                val thumb = page.thumbnail
                                if (thumb != null && !thumb.isRecycled) {
                                    Image(
                                        bitmap = thumb.asImageBitmap(),
                                        contentDescription = "পাতা ${bn((index + 1).toString())}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.matchParentSize()
                                    )
                                }
                                // Top-left page index pill (green when confirmed added)
                                Surface(
                                    color = when {
                                        page.isConfirmedAdded -> EmeraldGrade
                                        isActive -> TealPrimary
                                        else -> Color.Black.copy(alpha = 0.68f)
                                    },
                                    shape = RoundedCornerShape(bottomEnd = 6.dp),
                                    modifier = Modifier.align(Alignment.TopStart)
                                ) {
                                    Text(
                                        text = if (page.isConfirmedAdded) "✓ পাতা ${bn((index + 1).toString())}" else "পাতা ${bn((index + 1).toString())}",
                                        color = Color.White,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.5.dp)
                                    )
                                }
                                // Top-right remove button when idle
                                if (!queueBusy) {
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.65f),
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(2.dp)
                                            .size(19.dp)
                                            .clickable { onRemovePage(page.id) }
                                            .testTag("ai_remove_queue_page_${index + 1}")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = "পাতা ${bn((index + 1).toString())} সরান",
                                                tint = Color.White,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                }
                                // Bottom-left status pill
                                val (statusBg, statusText) = when {
                                    page.isConfirmedAdded -> EmeraldGrade to if (page.scannedRowCount > 0) "✓ যুক্ত (${bn(page.scannedRowCount.toString())})" else "✓ যুক্ত"
                                    page.status == QueuedPageStatus.SCANNING -> TealDark to "স্ক্যান..."
                                    page.status == QueuedPageStatus.DONE -> EmeraldGrade to "✓ ${bn(page.scannedRowCount.toString())}জন"
                                    page.status == QueuedPageStatus.FAILED -> RoseDanger to "! ব্যর্থ"
                                    page.detection.detectedCount > 0 -> TealPrimary.copy(alpha = 0.88f) to "QR ✓"
                                    else -> Color.Black.copy(alpha = 0.65f) to "অপেক্ষা"
                                }
                                Surface(
                                    color = statusBg,
                                    shape = RoundedCornerShape(topEnd = 5.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(end = 26.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        if (page.status == QueuedPageStatus.SCANNING) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(8.dp),
                                                strokeWidth = 1.4.dp,
                                                color = Color.White
                                            )
                                            Spacer(Modifier.width(3.dp))
                                        }
                                        Text(
                                            text = statusText,
                                            color = Color.White,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                // Bottom-right per-image Full Screen button (matches Gallery app style)
                                Surface(
                                    color = Color.Black.copy(alpha = 0.68f),
                                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.45f)),
                                    shape = RoundedCornerShape(5.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(2.dp)
                                        .size(22.dp)
                                        .clickable { onOpenZoomPage(page.id) }
                                        .testTag("ai_fullscreen_queue_page_${index + 1}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.OpenInFull,
                                            contentDescription = "পাতা ${bn((index + 1).toString())} পূর্ণ স্ক্রিনে দেখুন",
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!queueFull && !queueBusy) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.55f)),
                            color = TealSoft,
                            modifier = Modifier
                                .size(width = 56.dp, height = 78.dp)
                                .clickable { onLaunchCamera() }
                                .testTag("ai_add_more_page_tile")
                        ) {
                            Column(
                                modifier = Modifier.padding(4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Add,
                                    contentDescription = "আরও পাতা যোগ করুন",
                                    tint = TealDark,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "আরও\nপাতা",
                                    fontSize = 9.5.sp,
                                    lineHeight = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TealDark,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            if (loadingImage) {
                val activeStepIdx = when {
                    loadingStepBn?.contains("১/৪") == true -> 1
                    loadingStepBn?.contains("২/৪") == true -> 2
                    loadingStepBn?.contains("৩/৪") == true -> 3
                    loadingStepBn?.contains("৪/৪") == true -> 4
                    else -> 1
                }
                Surface(
                    color = TealSoft,
                    border = BorderStroke(1.dp, TealContainer),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_step_progress_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = TealPrimary
                            )
                            Text(
                                text = loadingStepBn ?: "ছবি লোড, অটো-ক্রপ ও QR স্ক্যান হচ্ছে...",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TealDark
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf("১. লোড", "২. অটো-ক্রপ", "৩. পরিষ্কার", "৪. QR").forEachIndexed { idx, label ->
                                val stepNum = idx + 1
                                val done = stepNum < activeStepIdx
                                val current = stepNum == activeStepIdx
                                Surface(
                                    color = when {
                                        current -> TealPrimary
                                        done -> TealContainer
                                        else -> Color.White.copy(alpha = 0.75f)
                                    },
                                    shape = RoundedCornerShape(5.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = if (done) "✓ ${label.substringAfter(". ")}" else label,
                                        fontSize = 9.5.sp,
                                        fontWeight = if (current || done) FontWeight.Bold else FontWeight.Medium,
                                        color = when {
                                            current -> Color.White
                                            done -> TealDark
                                            else -> SlateMuted
                                        },
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Photo Preview & Edit Tools
            selectedImageBitmap?.takeIf { !it.isRecycled }?.let { bmp ->
                var expandedCodeChannel by remember(bmp) { mutableStateOf<SheetCodeChannel?>(null) }
                val rightQrDetected = sheetDetection?.detectedFromOfflineQr == true
                val leftQrDetected = sheetDetection?.detectedFromThinQr == true
                val bottomQrDetected = sheetDetection?.detectedFromBottomQr == true

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenZoom() }
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "নির্বাচিত নম্বরপত্র ছবি",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 124.dp)
                                .background(SlateSurfaceVariant)
                        )
                        if (autoCleanedActive) {
                            Surface(
                                color = TealPrimary.copy(alpha = 0.88f),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(6.dp)
                            ) {
                                Text(
                                    text = "✓ অটো-ক্রপ ও পরিষ্কার",
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Surface(
                            color = Color.Black.copy(alpha = 0.62f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(6.dp)
                        ) {
                            Row(
                                Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Rounded.ZoomIn, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                Text(
                                    text = if (queuedPages.size > 1) "ফুল স্ক্রিন · স্বাইপ" else "জুম",
                                    color = Color.White,
                                    fontSize = 9.5.sp
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = SlateBg,
                            border = BorderStroke(1.dp, SlateOutline),
                            shape = RoundedCornerShape(7.dp),
                            modifier = Modifier
                                .clickable { onOpenCrop() }
                                .testTag("ai_crop_photo_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Rounded.Crop, contentDescription = "ক্রপ ও সোজা", tint = TealPrimary, modifier = Modifier.size(14.dp))
                                Text("ক্রপ ও সোজা", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                            }
                        }

                        Surface(
                            color = SlateBg,
                            border = BorderStroke(1.dp, SlateOutline),
                            shape = RoundedCornerShape(7.dp),
                            modifier = Modifier
                                .clickable { onRotateImage() }
                                .testTag("ai_rotate_photo_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = "ঘোরান", tint = TealPrimary, modifier = Modifier.size(14.dp))
                                Text("৯০°", fontSize = 10.5.sp, fontWeight = FontWeight.Medium, color = SlateText)
                            }
                        }

                        if (canRestoreOriginal) {
                            Surface(
                                color = AmberBg,
                                border = BorderStroke(1.dp, AmberBorder),
                                shape = RoundedCornerShape(7.dp),
                                modifier = Modifier
                                    .clickable { onRestoreOriginal() }
                                    .testTag("ai_restore_original_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Rounded.Restore, contentDescription = "আসল ছবি", tint = AmberNotice, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = if (autoCleanedActive) "আসল (অটো)" else "আসল",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AmberNotice
                                    )
                                }
                            }
                        }

                        val activePageObj = activePageId?.let { id -> queuedPages.find { it.id == id } }
                        if (activePageObj != null && onToggleConfirmedPage != null) {
                            val marked = activePageObj.isConfirmedAdded
                            Surface(
                                color = if (marked) EmeraldSoft else SlateBg,
                                border = BorderStroke(1.dp, if (marked) EmeraldGrade else SlateOutline),
                                shape = RoundedCornerShape(7.dp),
                                modifier = Modifier
                                    .clickable { onToggleConfirmedPage(activePageObj.id) }
                                    .testTag("ai_toggle_confirmed_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = "ডেটা যুক্ত চিহ্ন",
                                        tint = if (marked) EmeraldGrade else SlateMuted,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = if (marked) "যুক্ত ✓" else "যুক্ত চিহ্ন",
                                        fontSize = 10.sp,
                                        fontWeight = if (marked) FontWeight.Bold else FontWeight.Medium,
                                        color = if (marked) EmeraldGrade else SlateText
                                    )
                                }
                            }
                        }

                        VisionFilterMode.uiModes.forEach { mode ->
                            val selected = if (mode == VisionFilterMode.ORIGINAL) {
                                filterMode == VisionFilterMode.ORIGINAL
                            } else {
                                filterMode != VisionFilterMode.ORIGINAL
                            }
                            Surface(
                                color = if (selected) TealContainer else SlateBg,
                                border = BorderStroke(1.dp, if (selected) TealPrimary else SlateOutline),
                                shape = RoundedCornerShape(7.dp),
                                modifier = Modifier
                                    .clickable { onSelectFilterMode(mode) }
                                    .testTag("ai_filter_${mode.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = TealDark, modifier = Modifier.size(12.dp))
                                    }
                                    Text(
                                        text = mode.labelBn,
                                        fontSize = 10.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) TealDark else SlateText
                                    )
                                }
                            }
                        }

                        // অগ্রাধিকার ক্রমে ৩টি QR কোড (ডান অফলাইন -> বাম স্মার্ট ID -> নিচের ব্যাকআপ QR)
                        SheetCodeIconPill(
                            channel = SheetCodeChannel.RIGHT_OFFLINE_QR,
                            detected = rightQrDetected,
                            selected = expandedCodeChannel == SheetCodeChannel.RIGHT_OFFLINE_QR,
                            loading = false,
                            testTag = "ai_detected_icon_qr2",
                            onClick = {
                                expandedCodeChannel = if (expandedCodeChannel == SheetCodeChannel.RIGHT_OFFLINE_QR) null else SheetCodeChannel.RIGHT_OFFLINE_QR
                            }
                        )
                        SheetCodeIconPill(
                            channel = SheetCodeChannel.LEFT_THIN_QR,
                            detected = leftQrDetected,
                            selected = expandedCodeChannel == SheetCodeChannel.LEFT_THIN_QR,
                            loading = leftQrDetected && resolvingSheetTemplate,
                            testTag = "ai_detected_icon_qr1",
                            onClick = {
                                expandedCodeChannel = if (expandedCodeChannel == SheetCodeChannel.LEFT_THIN_QR) null else SheetCodeChannel.LEFT_THIN_QR
                            }
                        )
                        SheetCodeIconPill(
                            channel = SheetCodeChannel.BOTTOM_THIN_QR,
                            detected = bottomQrDetected,
                            selected = expandedCodeChannel == SheetCodeChannel.BOTTOM_THIN_QR,
                            loading = bottomQrDetected && resolvingSheetTemplate,
                            testTag = "ai_detected_icon_bottom_qr",
                            onClick = {
                                expandedCodeChannel = if (expandedCodeChannel == SheetCodeChannel.BOTTOM_THIN_QR) null else SheetCodeChannel.BOTTOM_THIN_QR
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (preparedStatsLabel != null) {
                            Text(
                                text = preparedStatsLabel,
                                fontSize = 10.sp,
                                color = if (preparedStatsGood) TealDark else SlateMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                        Surface(
                            color = TealSoft,
                            border = BorderStroke(1.dp, TealContainer),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .clickable { onOpenDelaySettings() }
                                .testTag("ai_scanner_delay_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = "মাল্টি-ইমেজ বিরতি", tint = TealDark, modifier = Modifier.size(11.dp))
                                Text(
                                    text = "বিরতি ${bn(scanDelaySec.toString())}সে",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TealDark
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = expandedCodeChannel != null,
                        enter = expandVertically(tween(180)) + fadeIn(tween(180)),
                        exit = shrinkVertically(tween(150)) + fadeOut(tween(150))
                    ) {
                        expandedCodeChannel?.let { channel ->
                            SheetDetectedChannelDetailCard(
                                channel = channel,
                                detection = sheetDetection,
                                fallbackQrMeta = detectedSheetQr,
                                fallbackSource = sheetDetectionSource,
                                resolvedTemplateMeta = resolvedTemplateMeta,
                                resolvedTemplateSource = resolvedTemplateSource,
                                resolvingSheetTemplate = resolvingSheetTemplate,
                                onDismiss = { expandedCodeChannel = null }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = SlateOutline.copy(alpha = 0.6f))

            if (multiScanProgress.isRunning) {
                Surface(
                    color = if (multiScanProgress.pauseCooldownSec > 0) AmberBg else TealSoft,
                    border = BorderStroke(1.dp, if (multiScanProgress.pauseCooldownSec > 0) AmberBorder else TealContainer),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_multi_scan_progress_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = multiScanProgress.statusMessage.ifBlank {
                                    "পাতা ${bn(multiScanProgress.currentPageNum.toString())}/${bn(multiScanProgress.totalToScan.toString())} স্ক্যান চলছে..."
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (multiScanProgress.pauseCooldownSec > 0) AmberNotice else TealDark,
                                modifier = Modifier.weight(1f)
                            )
                            if (multiScanProgress.pauseCooldownSec > 0) {
                                Surface(
                                    color = AmberNotice,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "${bn(multiScanProgress.pauseCooldownSec.toString())}সে",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        val totalSteps = multiScanProgress.totalToScan.coerceAtLeast(1)
                        val doneSteps = (multiScanProgress.completedInRun + multiScanProgress.failedInRun)
                            .coerceIn(0, totalSteps)
                        LinearProgressIndicator(
                            progress = { doneSteps.toFloat() / totalSteps.toFloat() },
                            color = if (multiScanProgress.pauseCooldownSec > 0) AmberNotice else TealPrimary,
                            trackColor = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Primary Scan CTA directly underneath the photo
            val totalQueued = queuedPages.size
            val doneQueued = queuedPages.count { it.status == QueuedPageStatus.DONE }
            val pendingQueued = totalQueued - doneQueued
            val ctaLabel = when {
                multiScanProgress.isRunning ->
                    "স্ক্যান চলছে (${bn(multiScanProgress.currentPageNum.toString())}/${bn(multiScanProgress.totalToScan.toString())})"
                analyzingImage -> "স্ক্যান হচ্ছে..."
                totalQueued > 1 && doneQueued == totalQueued ->
                    "সব ${bn(totalQueued.toString())} পাতা আবার স্ক্যান"
                totalQueued > 1 && doneQueued > 0 ->
                    "বাকি ${bn(pendingQueued.toString())}টি পাতা স্ক্যান করুন"
                totalQueued > 1 ->
                    "${bn(totalQueued.toString())}টি পাতা স্ক্যান করুন"
                else -> "স্ক্যান করুন"
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onScan,
                    enabled = hasImage && !queueBusy,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .testTag("ai_analyze_image_btn"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    if (queueBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            ctaLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Icon(
                            Icons.Rounded.DocumentScanner,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            ctaLabel,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (multiScanProgress.isRunning) {
                    OutlinedButton(
                        onClick = onCancelQueue,
                        border = BorderStroke(1.2.dp, RoseDanger),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseDanger),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .testTag("ai_cancel_queue_btn")
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("থামুন", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                } else if (scanMode != "single") {
                    OutlinedButton(
                        onClick = onLoadSample,
                        enabled = !queueBusy,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .testTag("ai_sample_preview_btn")
                    ) {
                        Text("নমুনা", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ClassSheetHintSelectors(
    clsHint: Int?,
    termHint: Int?,
    subKeyHint: String?,
    permissions: TeacherPermissions,
    showTerm: Boolean = true,
    showSubject: Boolean = true,
    onChangeCls: (Int?) -> Unit,
    onChangeTerm: (Int?) -> Unit,
    onChangeSub: (String?) -> Unit
) {
    var clsMenu by remember { mutableStateOf(false) }
    var termMenu by remember { mutableStateOf(false) }
    var subMenu by remember { mutableStateOf(false) }

    val allowedClasses = remember(permissions) { permissions.effectiveClasses() }
    val previewCls = clsHint ?: allowedClasses.firstOrNull() ?: 3
    val subs = remember(previewCls, permissions) {
        subjectsFor(previewCls, RELIGIONS.first()).filter { permissions.canEditSubject(it.key) }
    }

    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Class selector
        Box(Modifier.weight(1f)) {
            OutlinedButton(
                onClick = { clsMenu = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Text(
                    clsHint?.let { "${classShortBn(it)} শ্রেণি" } ?: "শ্রেণি: অটো",
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, modifier = Modifier.size(14.dp))
            }
            DropdownMenu(expanded = clsMenu, onDismissRequest = { clsMenu = false }) {
                val isClsAuto = clsHint == null
                DropdownMenuItem(
                    modifier = Modifier.background(if (isClsAuto) TealContainer else Color.Transparent),
                    text = {
                        Text(
                            "স্বয়ংক্রিয় শনাক্ত",
                            fontWeight = if (isClsAuto) FontWeight.Bold else FontWeight.Normal,
                            color = if (isClsAuto) TealDark else SlateText
                        )
                    },
                    trailingIcon = if (isClsAuto) {
                        { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealDark, modifier = Modifier.size(16.dp)) }
                    } else null,
                    onClick = { onChangeCls(null); clsMenu = false }
                )
                allowedClasses.forEach { c ->
                    val isClsSel = clsHint == c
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
                        onClick = { onChangeCls(c); clsMenu = false }
                    )
                }
            }
        }

        // Term selector
        if (showTerm) {
            Box(Modifier.weight(1f)) {
            OutlinedButton(
                onClick = { termMenu = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Text(
                    termHint?.let { termNameBn(it) } ?: "প্রান্তিক: অটো",
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, modifier = Modifier.size(14.dp))
            }
            DropdownMenu(expanded = termMenu, onDismissRequest = { termMenu = false }) {
                val isTermAuto = termHint == null
                DropdownMenuItem(
                    modifier = Modifier.background(if (isTermAuto) TealContainer else Color.Transparent),
                    text = {
                        Text(
                            "স্বয়ংক্রিয় শনাক্ত",
                            fontWeight = if (isTermAuto) FontWeight.Bold else FontWeight.Normal,
                            color = if (isTermAuto) TealDark else SlateText
                        )
                    },
                    trailingIcon = if (isTermAuto) {
                        { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealDark, modifier = Modifier.size(16.dp)) }
                    } else null,
                    onClick = { onChangeTerm(null); termMenu = false }
                )
                (1..3).forEach { t ->
                    val isTermSel = termHint == t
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
                        onClick = { onChangeTerm(t); termMenu = false }
                    )
                }
            }
        }
        }

        // Subject selector
        if (showSubject) {
        Box(Modifier.weight(1.2f)) {
            val activeSubName = subKeyHint?.let { k -> subs.find { it.key == k }?.bn ?: k }
            OutlinedButton(
                onClick = { subMenu = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Text(
                    activeSubName ?: "বিষয়: অটো",
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, modifier = Modifier.size(14.dp))
            }
            DropdownMenu(expanded = subMenu, onDismissRequest = { subMenu = false }) {
                val isSubAuto = subKeyHint == null
                DropdownMenuItem(
                    modifier = Modifier.background(if (isSubAuto) TealContainer else Color.Transparent),
                    text = {
                        Text(
                            "স্বয়ংক্রিয় শনাক্ত",
                            fontWeight = if (isSubAuto) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSubAuto) TealDark else SlateText
                        )
                    },
                    trailingIcon = if (isSubAuto) {
                        { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealDark, modifier = Modifier.size(16.dp)) }
                    } else null,
                    onClick = { onChangeSub(null); subMenu = false }
                )
                subs.forEach { s ->
                    val isSubSel = subKeyHint == s.key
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
                        onClick = { onChangeSub(s.key); subMenu = false }
                    )
                }
            }
        }
        }
    }
}

internal enum class SheetCodeChannel(
    val shortTag: String,
    val titleBn: String
) {
    RIGHT_OFFLINE_QR(shortTag = "ডা", titleBn = "১. ডান QR · পূর্ণাঙ্গ অফলাইন কাঠামো"),
    LEFT_THIN_QR(shortTag = "বা", titleBn = "২. বাম QR · স্মার্ট ID (ক্যাশ/ক্লাউড)"),
    BOTTOM_THIN_QR(shortTag = "নি", titleBn = "৩. নিচের QR · ব্যাকআপ স্মার্ট ID")
}

@Composable
internal fun SheetCodeIconPill(
    channel: SheetCodeChannel,
    detected: Boolean,
    selected: Boolean,
    loading: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val bgColor = when {
        selected -> TealPrimary
        detected -> TealSoft
        else -> SlateBg
    }
    val borderColor = when {
        selected -> TealDark
        detected -> TealPrimary.copy(alpha = 0.72f)
        else -> SlateOutline
    }
    val contentColor = when {
        selected -> Color.White
        detected -> TealDark
        else -> SlateMuted.copy(alpha = 0.78f)
    }
    val statusText = when {
        loading -> "খোঁজা হচ্ছে"
        detected -> "শনাক্ত"
        else -> "পাওয়া যায়নি"
    }

    Surface(
        color = bgColor,
        border = BorderStroke(if (selected) 1.4.dp else 1.dp, borderColor),
        shape = RoundedCornerShape(7.dp),
        modifier = Modifier
            .semantics { contentDescription = "${channel.titleBn} — $statusText" }
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = if (channel == SheetCodeChannel.RIGHT_OFFLINE_QR) Icons.Rounded.QrCode2 else Icons.Rounded.QrCode,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = channel.shortTag,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
            }

            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(7.dp),
                    strokeWidth = 1.4.dp,
                    color = if (selected) Color.White else TealPrimary
                )
            } else if (detected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(5.dp)
                        .background(
                            color = if (selected) Color.White else TealPrimary,
                            shape = CircleShape
                        )
                )
            }
        }
    }
}

@Composable
internal fun SheetDetectedChannelDetailCard(
    channel: SheetCodeChannel,
    detection: SheetScanDetection?,
    fallbackQrMeta: BlankSheetQrMeta?,
    fallbackSource: String?,
    resolvedTemplateMeta: BlankSheetQrMeta?,
    resolvedTemplateSource: String?,
    resolvingSheetTemplate: Boolean,
    onDismiss: () -> Unit
) {
    val isDetected = when (channel) {
        SheetCodeChannel.RIGHT_OFFLINE_QR -> detection?.detectedFromOfflineQr == true
        SheetCodeChannel.LEFT_THIN_QR -> detection?.detectedFromThinQr == true
        SheetCodeChannel.BOTTOM_THIN_QR -> detection?.detectedFromBottomQr == true
    }
    val skippedByHigherPriority = !isDetected && when (channel) {
        SheetCodeChannel.RIGHT_OFFLINE_QR -> false
        SheetCodeChannel.LEFT_THIN_QR -> detection?.detectedFromOfflineQr == true
        SheetCodeChannel.BOTTOM_THIN_QR -> detection?.detectedFromOfflineQr == true || detection?.detectedFromThinQr == true
    }

    val statusText = when {
        (channel == SheetCodeChannel.LEFT_THIN_QR || channel == SheetCodeChannel.BOTTOM_THIN_QR) && isDetected && resolvingSheetTemplate -> "লোড হচ্ছে..."
        isDetected -> "শনাক্ত"
        skippedByHigherPriority -> "প্রয়োজন হয়নি"
        else -> "পাওয়া যায়নি"
    }

    val cardBg = if (isDetected) TealSoft else SlateBg
    val cardBorder = if (isDetected) TealContainer else SlateOutline

    Surface(
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_qr_detected_badge")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = channel.titleBn,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDetected) TealDark else SlateText,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    color = if (isDetected) TealContainer else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(5.dp),
                    border = BorderStroke(1.dp, if (isDetected) TealPrimary.copy(alpha = 0.5f) else SlateOutline)
                ) {
                    Text(
                        text = statusText,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDetected) TealDark else SlateMuted,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "বিস্তারিত বন্ধ করুন",
                    tint = SlateMuted,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable(onClick = onDismiss)
                )
            }

            when (channel) {
                SheetCodeChannel.RIGHT_OFFLINE_QR -> {
                    val offlineMeta = detection?.offlineQrMeta
                    if (isDetected && offlineMeta != null) {
                        Text(
                            text = SheetQrCodec.buildSummaryLabelBn(offlineMeta),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TealDark
                        )
                        val extraBits = buildList {
                            if (offlineMeta.totalPages > 1) {
                                add("পৃষ্ঠা: ${bn(offlineMeta.pageIndex.toString())}/${bn(offlineMeta.totalPages.toString())}")
                            }
                            if (offlineMeta.workingDaysByTerm.isNotEmpty()) {
                                add("কার্যদিবস: ${offlineMeta.workingDaysByTerm.entries.joinToString(", ") { "${termNameBn(it.key)} ${bn(it.value)}" }}")
                            }
                        }
                        if (extraBits.isNotEmpty()) {
                            Text(
                                text = extraBits.joinToString(" · "),
                                fontSize = 9.5.sp,
                                color = TealPrimary
                            )
                        }
                        val cols = SheetQrCodec.shortColumnsPreviewBn(offlineMeta, maxItems = 12)
                        if (cols.isNotBlank()) {
                            Text(
                                text = "কলাম: $cols",
                                fontSize = 9.5.sp,
                                color = SlateText
                            )
                        }
                        detection?.offlineQrRawText?.takeIf { it.isNotBlank() }?.let { raw ->
                            Text(
                                text = "পেলোড: ${raw.take(54)}${if (raw.length > 54) "…" else ""}",
                                fontSize = 9.sp,
                                color = SlateMuted
                            )
                        }
                    } else {
                        val otherHint = buildOtherDetectedFallbackHint(detection, fallbackSource)
                        Text(
                            text = "ছবির উপরের ডান কোণায় অফলাইন QR পড়া যায়নি।$otherHint",
                            fontSize = 9.5.sp,
                            color = SlateMuted
                        )
                    }
                }

                SheetCodeChannel.LEFT_THIN_QR, SheetCodeChannel.BOTTOM_THIN_QR -> {
                    if (isDetected) {
                        val tid = detection?.templateId ?: fallbackQrMeta?.templateId.orEmpty()
                        val raw = if (channel == SheetCodeChannel.BOTTOM_THIN_QR) {
                            detection?.bottomQrRawText
                        } else {
                            detection?.thinQrRawText
                        } ?: tid.takeIf { it.isNotBlank() }?.let { "KT1:$it" }.orEmpty()
                        if (raw.isNotBlank()) {
                            Text(
                                text = "কোড: $raw",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = TealPrimary
                            )
                        }
                        when {
                            resolvingSheetTemplate -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(11.dp),
                                        strokeWidth = 1.6.dp,
                                        color = TealPrimary
                                    )
                                    Text(
                                        text = "Firestore/ক্যাশ থেকে ফর্মের পূর্ণ কাঠামো মিলিয়ে নেওয়া হচ্ছে...",
                                        fontSize = 9.5.sp,
                                        color = TealDark
                                    )
                                }
                            }
                            resolvedTemplateMeta != null -> {
                                val src = resolvedTemplateSource ?: "ক্যাশ/Firestore"
                                Text(
                                    text = "উৎস: $src · ${SheetQrCodec.buildSummaryLabelBn(resolvedTemplateMeta)}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TealDark
                                )
                                val cols = SheetQrCodec.shortColumnsPreviewBn(resolvedTemplateMeta, maxItems = 12)
                                if (cols.isNotBlank()) {
                                    Text(
                                        text = "কলাম: $cols",
                                        fontSize = 9.5.sp,
                                        color = SlateText
                                    )
                                }
                            }
                            else -> {
                                Text(
                                    text = "স্মার্ট ID পাওয়া গেছে, তবে এই ডিভাইসের ক্যাশ বা অনলাইনে মিল পাওয়া যায়নি।",
                                    fontSize = 9.5.sp,
                                    color = SlateMuted
                                )
                            }
                        }
                    } else if (skippedByHigherPriority) {
                        val higherName = if (detection?.detectedFromOfflineQr == true) {
                            "ডান পাশের অফলাইন QR"
                        } else {
                            "বাম পাশের QR"
                        }
                        Text(
                            text = "$higherName থেকে কাঠামো শনাক্ত হয়ে যাওয়ায় এই ব্যাকআপ QR আর স্ক্যান করতে হয়নি।",
                            fontSize = 9.5.sp,
                            color = SlateMuted
                        )
                    } else {
                        val posText = if (channel == SheetCodeChannel.BOTTOM_THIN_QR) {
                            "ছবির নিচের অংশে ব্যাকআপ QR পড়া যায়নি।"
                        } else {
                            "ছবির উপরের বাম কোণায় স্মার্ট ID QR পড়া যায়নি।"
                        }
                        val otherHint = buildOtherDetectedFallbackHint(detection, fallbackSource)
                        Text(
                            text = "$posText$otherHint",
                            fontSize = 9.5.sp,
                            color = SlateMuted
                        )
                    }
                }
            }
        }
    }
}

private fun buildOtherDetectedFallbackHint(
    detection: SheetScanDetection?,
    fallbackSource: String?
): String {
    if (detection == null || detection.detectedCount == 0) {
        return " ডান, বাম বা নিচের QR কোড স্পষ্টভাবে ফ্রেমে রেখে চেষ্টা করুন।"
    }
    val activeSource = fallbackSource?.takeIf { it.isNotBlank() } ?: detection.sourceLabelBn
    return if (activeSource.isNotBlank()) {
        " তবে '$activeSource' থেকে কাঠামো শনাক্ত হয়ে গেছে।"
    } else ""
}
