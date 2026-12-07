package com.kgps.result.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.CsvDigitMode
import com.kgps.result.CsvImportAssistant
import com.kgps.result.CsvImportModule
import com.kgps.result.CsvPromptConfig
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.activeSchoolClasses
import com.kgps.result.bn
import com.kgps.result.classShortBn
import com.kgps.result.defaultSelectedColumnKeys
import com.kgps.result.subjectsFor
import com.kgps.result.termNameBn
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CsvAiBridgeTab(
    config: CsvPromptConfig,
    students: List<Student>,
    settings: Settings,
    isScanningSheet: Boolean,
    scannedBanner: CsvScannedSheetBannerInfo?,
    sheetPreviewBitmap: Bitmap?,
    sheetShareUri: Uri?,
    attachImageWithShare: Boolean,
    onAttachImageToggle: (Boolean) -> Unit,
    installedTargets: ExternalAiInstalledState,
    promptCopiedRecently: Boolean,
    awaitingAiReturnFrom: ExternalAiTarget?,
    detectedClipboardCsv: String?,
    detectedClipboardRowCount: Int,
    onScanCamera: () -> Unit,
    onScanGallery: () -> Unit,
    onClearSheetPhoto: () -> Unit,
    onConfigChange: (CsvPromptConfig) -> Unit,
    onLaunchExternalAi: (ExternalAiTarget, String) -> Unit,
    onCopyPromptOnly: (String) -> Unit,
    onPasteAndPreview: (String?) -> Unit,
    onDismissClipboardBanner: () -> Unit,
    onOpenDirectEditor: () -> Unit,
    onOpenCustomTab: () -> Unit
) {
    val promptText = remember(config, settings, students) {
        CsvImportAssistant.buildAiPrompt(config, settings, students)
    }
    val classRosterCount = remember(config.targetCls, students) {
        if (config.targetCls in 1..20) {
            students.count { it.cls == config.targetCls && it.name.isNotBlank() }
        } else 0
    }
    val schoolClasses = remember(settings.customClasses) { activeSchoolClasses(settings) }
    val effectiveCls = if (config.targetCls in 1..20) config.targetCls else 3
    val clsSubjects = remember(effectiveCls, settings.customClasses) {
        subjectsFor(effectiveCls, "ইসলাম", settings)
    }

    var quickOverrideExpanded by remember(scannedBanner) {
        mutableStateOf(scannedBanner == null && sheetShareUri != null)
    }
    var promptDetailsExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 0. Auto-detected Clipboard CSV Banner when returning from Gemini/ChatGPT
        AnimatedVisibility(
            visible = !detectedClipboardCsv.isNullOrBlank(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                color = EmeraldSoft,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, EmeraldGrade.copy(alpha = 0.55f)),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("csv_bridge_clipboard_ready_banner")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(EmeraldGrade),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "AI আউটপুট ক্লিপবোর্ডে পাওয়া গেছে!",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldGrade
                            )
                            Text(
                                "${bn(detectedClipboardRowCount.toString())} জন শিক্ষার্থীর তথ্য ইমপোর্টের জন্য প্রস্তুত",
                                fontSize = 12.sp,
                                color = SlateText
                            )
                        }
                        IconButton(
                            onClick = onDismissClipboardBanner,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("csv_bridge_dismiss_clipboard_btn")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "বাতিল", tint = SlateMuted)
                        }
                    }

                    Button(
                        onClick = { onPasteAndPreview(detectedClipboardCsv) },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGrade),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("csv_bridge_auto_paste_btn")
                    ) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("পেস্ট ও প্রিভিউ করুন", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 1. Step 1 Card: Camera / Gallery + QR Detection + Preview
        ElevatedCard(
            colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
            shape = RoundedCornerShape(18.dp),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.5.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StepCircleBadge(number = "১", active = true)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "শীটের ছবি তুলুন বা গ্যালারি থেকে নিন",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SlateText
                        )
                        Text(
                            "QR স্ক্যান করে বিষয়-শ্রেণি চিনবে এবং ছবিটি AI-তে সংযুক্ত করবে",
                            fontSize = 12.sp,
                            color = SlateMuted
                        )
                    }
                }

                if (isScanningSheet) {
                    Surface(
                        color = TealSoft,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, TealContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = TealPrimary
                            )
                            Column {
                                Text(
                                    "শীট ও QR কোড স্ক্যান হচ্ছে...",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TealDark
                                )
                                Text(
                                    "ডান, বাম ও নিচের QR বিশ্লেষণ করে ছবি প্রস্তুত করা হচ্ছে",
                                    fontSize = 11.5.sp,
                                    color = SlateMuted
                                )
                            }
                        }
                    }
                } else if (sheetShareUri == null) {
                    // Empty scan state: spacious hero buttons
                    Surface(
                        color = TealSoft.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, TealContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.QrCodeScanner,
                                contentDescription = null,
                                tint = TealPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                "কাগজের ছবি তুললে শ্রেণি, প্রান্তিক ও বিষয় স্বয়ংক্রিয়ভাবে ধরে নেবে। QR না থাকলেও ছবিটি সরাসরি Gemini বা ChatGPT-তে পাঠাতে পারবেন।",
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                color = SlateText
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onScanCamera,
                            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("csv_bridge_camera_btn")
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = "ক্যামেরা দিয়ে ছবি তুলুন", modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("ক্যামেরা", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onScanGallery,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, TealPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("csv_bridge_gallery_btn")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = "গ্যালারি থেকে ছবি নিন", tint = TealDark, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("গ্যালারি", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TealDark)
                        }
                    }
                } else {
                    // Captured/Picked photo card with QR status + thumbnail
                    Surface(
                        color = if (scannedBanner != null) TealSoft else AmberBg,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (scannedBanner != null) TealPrimary.copy(alpha = 0.4f) else AmberBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(74.dp)
                                    .height(94.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SlateSurfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                val bmp = sheetPreviewBitmap
                                if (bmp != null && !bmp.isRecycled) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "নির্বাচিত শীটের ছবি",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        Icons.Rounded.Image,
                                        contentDescription = "ছবি প্রস্তুত",
                                        tint = TealPrimary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Surface(
                                        color = if (scannedBanner != null) TealPrimary else AmberNotice,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            if (scannedBanner != null) "QR শনাক্ত (${scannedBanner.sourceLabelBn})"
                                            else "ছবি সংযুক্ত (QR নেই)",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = onClearSheetPhoto,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .testTag("csv_bridge_clear_photo_btn")
                                    ) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "ছবি সরান",
                                            tint = SlateMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Text(
                                    scannedBanner?.summaryBn
                                        ?: "${classShortBn(effectiveCls, settings)} · ${config.module.titleBn} (প্রয়োজনে নিচ থেকে বদলান)",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SlateText,
                                    lineHeight = 18.sp
                                )

                                if (scannedBanner != null) {
                                    val det = scannedBanner.detection
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (det.detectedFromOfflineQr) SmallQrPill("ডান QR ✓")
                                        if (det.detectedFromThinQr) SmallQrPill("বাম QR ✓")
                                        if (det.detectedFromBottomQr) SmallQrPill("নিচের QR ✓")
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onScanCamera,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("csv_bridge_retake_camera_btn")
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("নতুন ছবি", fontSize = 12.5.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onScanGallery,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("csv_bridge_retake_gallery_btn")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("অন্য গ্যালারি", fontSize = 12.5.sp, maxLines = 1)
                        }
                    }
                }

                // Target summary / Quick adjustment (always accessible cleanly)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(SlateBg)
                        .clickable { quickOverrideExpanded = !quickOverrideExpanded }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("csv_bridge_target_toggle"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val activeSummary = remember(config, settings) {
                        val clsPart = if (config.targetCls in 1..20) classShortBn(config.targetCls, settings) else "সব শ্রেণি"
                        val subPart = when (config.module) {
                            CsvImportModule.SUBJECT_ALL_TERMS ->
                                CsvImportAssistant.resolveSubjectForAllTerms(config).bn.substringBefore(" (")
                            CsvImportModule.TERM_MARKS ->
                                if (config.selectedSubjectKeys.size == 1) {
                                    clsSubjects.find { it.key == config.selectedSubjectKeys.first() }?.bn?.substringBefore(" (") ?: "সব বিষয়"
                                } else "সব বিষয়"
                            else -> config.module.titleBn
                        }
                        "$clsPart · $subPart · ${if (config.digitMode == CsvDigitMode.BANGLA) "০-৯" else "0-9"}"
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("টার্গেট কনফিগারেশন", fontSize = 11.sp, color = SlateMuted)
                        Text(activeSummary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    TextButton(onClick = onOpenCustomTab) {
                        Text("বিস্তারিত", fontSize = 12.sp)
                    }
                    Icon(
                        if (quickOverrideExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (quickOverrideExpanded) "সংকুচিত করুন" else "পরিবর্তন করুন",
                        tint = SlateMuted
                    )
                }

                AnimatedVisibility(visible = quickOverrideExpanded) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Text("কাজের ধরন:", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = SlateMuted)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CsvImportModule.entries.forEach { mod ->
                                val selected = config.module == mod
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        val safeCls = if (config.targetCls in 1..20) config.targetCls else 1
                                        val clsSubKeys = subjectsFor(safeCls, "ইসলাম", settings).map { it.key }
                                        val nextSubs = if (mod == CsvImportModule.SUBJECT_ALL_TERMS) {
                                            setOf(config.selectedSubjectKeys.firstOrNull { it in clsSubKeys } ?: clsSubKeys.first())
                                        } else emptySet()
                                        val nextCols = defaultSelectedColumnKeys(
                                            module = mod,
                                            targetCls = safeCls,
                                            targetTerm = config.targetTerm,
                                            customFields = settings.customFields,
                                            selectedSubjects = nextSubs,
                                            allTermsSelection = config.allTermsSelection,
                                            multiTermSelection = config.multiTermSelection,
                                            conciseMarks = config.conciseMarks
                                        )
                                        onConfigChange(
                                            config.copy(
                                                module = mod,
                                                targetCls = safeCls,
                                                selectedSubjectKeys = nextSubs,
                                                selectedColumnKeys = nextCols
                                            )
                                        )
                                    },
                                    colors = appFilterChipColors(),
                                    border = appFilterChipBorder(selected),
                                    label = { Text(mod.titleBn, fontSize = 11.5.sp) }
                                )
                            }
                        }

                        Text("শ্রেণি:", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = SlateMuted)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            schoolClasses.forEach { cDef ->
                                val selected = config.targetCls == cDef.id
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        val nextCols = defaultSelectedColumnKeys(
                                            module = config.module,
                                            targetCls = cDef.id,
                                            targetTerm = config.targetTerm,
                                            customFields = settings.customFields,
                                            selectedSubjects = config.selectedSubjectKeys,
                                            allTermsSelection = config.allTermsSelection,
                                            multiTermSelection = config.multiTermSelection,
                                            conciseMarks = config.conciseMarks
                                        )
                                        onConfigChange(config.copy(targetCls = cDef.id, selectedColumnKeys = nextCols))
                                    },
                                    colors = appFilterChipColors(),
                                    border = appFilterChipBorder(selected),
                                    label = { Text(cDef.shortBn, fontSize = 11.5.sp) }
                                )
                            }
                        }

                        if (config.module == CsvImportModule.SUBJECT_ALL_TERMS || config.module == CsvImportModule.TERM_MARKS) {
                            Text("বিষয়:", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = SlateMuted)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val subList = subjectsFor(if (config.targetCls in 1..20) config.targetCls else 1, "ইসলাম", settings)
                                subList.forEach { s ->
                                    val selected = config.selectedSubjectKeys.contains(s.key)
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            val nextSubs = if (config.module == CsvImportModule.SUBJECT_ALL_TERMS) {
                                                setOf(s.key)
                                            } else if (selected) {
                                                config.selectedSubjectKeys - s.key
                                            } else {
                                                config.selectedSubjectKeys + s.key
                                            }
                                            val nextCols = defaultSelectedColumnKeys(
                                                module = config.module,
                                                targetCls = config.targetCls,
                                                targetTerm = config.targetTerm,
                                                customFields = settings.customFields,
                                                selectedSubjects = nextSubs,
                                                allTermsSelection = config.allTermsSelection,
                                                multiTermSelection = config.multiTermSelection,
                                                conciseMarks = config.conciseMarks
                                            )
                                            onConfigChange(config.copy(selectedSubjectKeys = nextSubs, selectedColumnKeys = nextCols))
                                        },
                                        colors = appFilterChipColors(),
                                        border = appFilterChipBorder(selected),
                                        label = { Text(s.bn.substringBefore(" ("), fontSize = 11.5.sp) }
                                    )
                                }
                            }
                        }

                        if (config.module == CsvImportModule.TERM_MARKS) {
                            Text("প্রান্তিক:", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = SlateMuted)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                (1..3).forEach { t ->
                                    val selected = config.targetTerm == t
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            val nextCols = defaultSelectedColumnKeys(
                                                module = config.module,
                                                targetCls = config.targetCls,
                                                targetTerm = t,
                                                customFields = settings.customFields,
                                                selectedSubjects = config.selectedSubjectKeys,
                                                allTermsSelection = config.allTermsSelection,
                                                multiTermSelection = setOf(t),
                                                conciseMarks = config.conciseMarks
                                            )
                                            onConfigChange(config.copy(targetTerm = t, multiTermSelection = setOf(t), selectedColumnKeys = nextCols))
                                        },
                                        colors = appFilterChipColors(),
                                        border = appFilterChipBorder(selected),
                                        label = { Text(termNameBn(t), fontSize = 11.5.sp) }
                                    )
                                }
                            }
                        }
                    }
                }

                if (classRosterCount > 0) {
                    FilterChip(
                        selected = config.includeRosterInPrompt,
                        onClick = { onConfigChange(config.copy(includeRosterInPrompt = !config.includeRosterInPrompt)) },
                        leadingIcon = if (config.includeRosterInPrompt) {
                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        colors = appFilterChipColors(),
                        border = appFilterChipBorder(config.includeRosterInPrompt),
                        label = {
                            Text(
                                "রোল-নাম তালিকা সংযুক্ত (${bn(classRosterCount.toString())} জন)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        modifier = Modifier.testTag("csv_bridge_roster_chip")
                    )
                }
            }
        }

        // 2. Step 2 Card: Open Gemini or ChatGPT with Photo + Auto-copied Prompt
        ElevatedCard(
            colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
            shape = RoundedCornerShape(18.dp),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.5.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StepCircleBadge(number = "২", active = true)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Gemini বা ChatGPT-তে পাঠান",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SlateText
                        )
                        Text(
                            if (sheetShareUri != null && attachImageWithShare) {
                                "ছবি ও প্রম্পট একসাথে যাবে + প্রম্পট ক্লিপবোর্ডেও কপি থাকবে"
                            } else {
                                "প্রম্পট ক্লিপবোর্ডে কপি হয়ে সরাসরি AI অ্যাপে চলে যাবে"
                            },
                            fontSize = 12.sp,
                            color = SlateMuted
                        )
                    }
                }

                if (sheetShareUri != null) {
                    Surface(
                        color = SlateBg,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SlateOutline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "শীটের ছবি সাথে সংযুক্ত করুন",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SlateText
                                )
                                Text(
                                    if (attachImageWithShare) "চালু — ছবি ও প্রম্পট সরাসরি অ্যাপে শেয়ার হবে"
                                    else "বন্ধ — শুধু প্রম্পট যাবে (ছবি নিজে যুক্ত করতে পারবেন)",
                                    fontSize = 11.sp,
                                    color = SlateMuted
                                )
                            }
                            Switch(
                                checked = attachImageWithShare,
                                onCheckedChange = onAttachImageToggle,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = TealPrimary
                                ),
                                modifier = Modifier.testTag("csv_bridge_attach_image_switch")
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExternalAiAppButton(
                        title = "Gemini",
                        subtitle = if (sheetShareUri != null && attachImageWithShare) "ছবি + প্রম্পট" else "প্রম্পট পাঠান",
                        badgeText = if (installedTargets.geminiInstalled) "ইনস্টল আছে" else "শেয়ার",
                        accentColor = IndigoOffice,
                        containerColor = IndigoSoft,
                        icon = Icons.Rounded.AutoAwesome,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("csv_send_gemini_btn"),
                        onClick = { onLaunchExternalAi(ExternalAiTarget.GEMINI, promptText) }
                    )

                    ExternalAiAppButton(
                        title = "ChatGPT",
                        subtitle = if (sheetShareUri != null && attachImageWithShare) "ছবি + প্রম্পট" else "প্রম্পট পাঠান",
                        badgeText = if (installedTargets.chatGptInstalled) "ইনস্টল আছে" else "শেয়ার",
                        accentColor = EmeraldGrade,
                        containerColor = EmeraldSoft,
                        icon = Icons.Rounded.SmartToy,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("csv_send_chatgpt_btn"),
                        onClick = { onLaunchExternalAi(ExternalAiTarget.CHATGPT, promptText) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onLaunchExternalAi(ExternalAiTarget.OTHER, promptText) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("csv_send_other_ai_btn")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("অন্য AI অ্যাপ", fontSize = 12.5.sp, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = { onCopyPromptOnly(promptText) },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (promptCopiedRecently) EmeraldGrade else SlateOutline),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("csv_bridge_copy_prompt_btn")
                    ) {
                        Icon(
                            if (promptCopiedRecently) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            tint = if (promptCopiedRecently) EmeraldGrade else SlateText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (promptCopiedRecently) "কপি হয়েছে" else "প্রম্পট কপি",
                            fontSize = 12.5.sp,
                            color = if (promptCopiedRecently) EmeraldGrade else SlateText,
                            maxLines = 1
                        )
                    }
                }

                // Collapsible Prompt Preview & Extra Note (collapsed by default for clean visual hierarchy)
                OutlinedCard(
                    colors = CardDefaults.outlinedCardColors(containerColor = SlateBg),
                    border = BorderStroke(1.dp, SlateOutline),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { promptDetailsExpanded = !promptDetailsExpanded }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("csv_bridge_prompt_preview_toggle"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "প্রম্পট দেখুন ও অতিরিক্ত নোট যোগ করুন",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SlateText
                            )
                            Icon(
                                if (promptDetailsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (promptDetailsExpanded) "সংকুচিত করুন" else "বিস্তারিত দেখুন",
                                tint = SlateMuted
                            )
                        }

                        AnimatedVisibility(visible = promptDetailsExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HorizontalDivider(color = SlateOutline)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("অঙ্ক:", fontSize = 12.sp, color = SlateMuted)
                                    CsvDigitMode.entries.forEach { dMode ->
                                        val sel = config.digitMode == dMode
                                        FilterChip(
                                            selected = sel,
                                            onClick = { onConfigChange(config.copy(digitMode = dMode)) },
                                            colors = appFilterChipColors(),
                                            border = appFilterChipBorder(sel),
                                            label = { Text(if (dMode == CsvDigitMode.BANGLA) "বাংলা (০-৯)" else "English (0-9)", fontSize = 11.5.sp) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = config.extraInstruction,
                                    onValueChange = { onConfigChange(config.copy(extraInstruction = it)) },
                                    label = { Text("অতিরিক্ত নির্দেশনা (ঐচ্ছিক)", fontSize = 11.5.sp) },
                                    placeholder = { Text("যেমন: রোল ১-৩০, লাল কালির নম্বর ধরবে", fontSize = 11.5.sp) },
                                    singleLine = true,
                                    textStyle = TextStyle(fontSize = 12.5.sp),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Surface(
                                    color = Color.White,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, SlateOutline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = promptText,
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = SlateText,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Step 3 Card: Come Back & Paste CSV Output
        ElevatedCard(
            colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
            shape = RoundedCornerShape(18.dp),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.5.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StepCircleBadge(number = "৩", active = awaitingAiReturnFrom != null)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "AI থেকে উত্তর কপি করে ফিরে আসুন",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SlateText
                        )
                        Text(
                            if (awaitingAiReturnFrom != null) {
                                "${awaitingAiReturnFrom.labelBn}-এর ```csv ব্লক কপি করে এই অ্যাপে ফিরে এলেই শনাক্ত হবে"
                            } else {
                                "Gemini বা ChatGPT-তে ছবির ডেটা বের হলে Copy চেপে ফিরে পেস্ট করুন"
                            },
                            fontSize = 12.sp,
                            color = if (awaitingAiReturnFrom != null) TealDark else SlateMuted,
                            fontWeight = if (awaitingAiReturnFrom != null) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onPasteAndPreview(null) },
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.25f)
                            .heightIn(min = 50.dp)
                            .testTag("csv_bridge_paste_preview_btn")
                    ) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(7.dp))
                        Text("পেস্ট ও প্রিভিউ", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = onOpenDirectEditor,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("csv_bridge_open_editor_btn")
                    ) {
                        Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("এডিটর", fontSize = 13.sp, maxLines = 1)
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun StepCircleBadge(
    number: String,
    active: Boolean
) {
    Surface(
        color = if (active) TealPrimary else TealContainer,
        shape = CircleShape,
        modifier = Modifier.size(28.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = number,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (active) Color.White else TealDark
            )
        }
    }
}

@Composable
private fun SmallQrPill(label: String) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, TealContainer)
    ) {
        Text(
            label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = TealDark,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun ExternalAiAppButton(
    title: String,
    subtitle: String,
    badgeText: String,
    accentColor: Color,
    containerColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = containerColor,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.3.dp, accentColor.copy(alpha = 0.45f)),
        modifier = modifier.heightIn(min = 66.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
                Surface(
                    color = Color.White.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.3f))
                ) {
                    Text(
                        badgeText,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                "$title-তে পাঠান",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = SlateText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle,
                fontSize = 11.sp,
                color = accentColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
