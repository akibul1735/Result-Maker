package com.kgps.result.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.BlankSheetQrMeta
import com.kgps.result.CsvDigitMode
import com.kgps.result.CsvImportAssistant
import com.kgps.result.CsvImportModule
import com.kgps.result.CsvPromptConfig
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.activeSchoolClasses
import com.kgps.result.ai.ClassSheetImportScope
import com.kgps.result.ai.SheetScanDetection
import com.kgps.result.ai.VisionFilterMode
import com.kgps.result.ai.VisionImageOptimizer
import com.kgps.result.bn
import com.kgps.result.classShortBn
import com.kgps.result.defaultSelectedColumnKeys
import com.kgps.result.subjectsFor
import com.kgps.result.termNameBn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import com.kgps.result.ui.theme.appFilterChipBorder
import com.kgps.result.ui.theme.appFilterChipColors

data class AttachedSheetPhoto(
    val id: String,
    val shareUri: Uri,
    val thumbnail: Bitmap?,
    val masterCachePath: String = "",
    val originalCachePath: String = "",
    val hasEditBackup: Boolean = false,
    val autoCleaned: Boolean = false,
    val hasQrMatch: Boolean = false,
    val qrSourceLabel: String? = null,
    val imageHash: String? = null,
    val isConfirmedAdded: Boolean = false,
    val confirmedNote: String? = null,
    val detection: SheetScanDetection? = null,
    val resolvedMeta: BlankSheetQrMeta? = null
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CsvAiBridgeTab(
    config: CsvPromptConfig,
    students: List<Student>,
    settings: Settings,
    isScanningSheet: Boolean,
    scanProgressStepBn: String? = null,
    scannedBanner: CsvScannedSheetBannerInfo?,
    attachedPhotos: List<AttachedSheetPhoto>,
    selectedPhotoId: String? = null,
    totalQueuedPhotos: Int = attachedPhotos.size,
    photoGroups: List<CsvPhotoGroup> = emptyList(),
    activeGroupKey: String? = null,
    savedGroupKeys: Set<String> = emptySet(),
    activeGroupSavedNote: String? = null,
    onSelectGroup: (String) -> Unit = {},
    shareBatchIndex: Int = 0,
    shareBatchCount: Int = 1,
    shareBatchPhotoCount: Int = attachedPhotos.size.coerceAtMost(ExternalAiBridgeHelper.MAX_SHARE_BATCH_PHOTOS),
    onSelectShareBatch: (Int) -> Unit = {},
    hasExistingDraftRows: Boolean = false,
    existingDraftRowCount: Int = 0,
    documentClean: Boolean = true,
    filterMode: VisionFilterMode = VisionFilterMode.fromBoolean(documentClean),
    attachImageWithShare: Boolean,
    onAttachImageToggle: (Boolean) -> Unit,
    installedTargets: ExternalAiInstalledState,
    promptCopiedRecently: Boolean,
    awaitingAiReturnFrom: ExternalAiTarget?,
    detectedClipboardCsv: String?,
    detectedClipboardRowCount: Int,
    onScanDocument: (() -> Unit)? = null,
    onScanCamera: () -> Unit,
    onScanGallery: () -> Unit,
    galleryMenuContent: @Composable () -> Unit = {},
    onSelectPhoto: (String) -> Unit = {},
    onToggleDocumentClean: (Boolean) -> Unit = {},
    onSelectFilterMode: (VisionFilterMode) -> Unit = { m -> onToggleDocumentClean(m.isEnhanced) },
    onRotatePhoto: (String) -> Unit = {},
    onOpenCropPhoto: (String) -> Unit = {},
    onOpenZoomPhoto: (String) -> Unit = {},
    onToggleConfirmedPhoto: (String) -> Unit = {},
    onRestorePhoto: (String) -> Unit = {},
    onRemovePhoto: (String) -> Unit,
    onClearAllPhotos: () -> Unit,
    onConfigChange: (CsvPromptConfig) -> Unit,
    onLaunchExternalAi: (ExternalAiTarget, String) -> Unit,
    onCopyPromptOnly: (String) -> Unit,
    onPasteAndPreview: (String?) -> Unit,
    onMergePasteAndPreview: ((String?) -> Unit)? = null,
    onDismissClipboardBanner: () -> Unit,
    onOpenDirectEditor: () -> Unit,
    onOpenCustomTab: () -> Unit
) {
    val ctx = LocalContext.current
    val activeGroup = remember(photoGroups, activeGroupKey) {
        photoGroups.find { it.key == activeGroupKey } ?: photoGroups.firstOrNull()
    }
    val basePrompt = remember(config, settings, students, activeGroup?.meta) {
        val rawPrompt = CsvImportAssistant.buildAiPrompt(config, settings, students)
        appendScannerBridgeGuidanceToPrompt(
            basePrompt = rawPrompt,
            module = config.module,
            scope = config.importScope,
            groupMeta = activeGroup?.meta
        )
    }
    val effectivePhotoCount = if (attachImageWithShare) shareBatchPhotoCount else 0
    val previewPrompt = remember(basePrompt, effectivePhotoCount) {
        ExternalAiBridgeHelper.buildPromptWithPhotoCount(basePrompt, effectivePhotoCount)
    }
    var selectedQrChannel by remember(selectedPhotoId, activeGroupKey) {
        mutableStateOf<SheetCodeChannel?>(null)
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
        mutableStateOf(scannedBanner == null && attachedPhotos.isNotEmpty())
    }
    var promptDetailsExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // 0. Compact Auto-detected Clipboard Return Banner
        AnimatedVisibility(
            visible = !detectedClipboardCsv.isNullOrBlank(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                color = EmeraldSoft,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.2.dp, EmeraldGrade.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("csv_bridge_clipboard_ready_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldGrade,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "ক্লিপবোর্ডে ${bn(detectedClipboardRowCount.toString())} জনের ডেটা তৈরি",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldGrade,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "প্রিভিউ দেখতে পাশের বাটনে ট্যাপ করুন",
                            fontSize = 11.sp,
                            color = SlateText,
                            maxLines = 1
                        )
                    }
                    if (hasExistingDraftRows && onMergePasteAndPreview != null) {
                        OutlinedButton(
                            onClick = { onMergePasteAndPreview(detectedClipboardCsv) },
                            shape = RoundedCornerShape(9.dp),
                            border = BorderStroke(1.dp, EmeraldGrade),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .testTag("csv_bridge_auto_merge_btn")
                        ) {
                            Text("+ মার্জ", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = EmeraldGrade)
                        }
                    }
                    Button(
                        onClick = { onPasteAndPreview(detectedClipboardCsv) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldGrade,
                            contentColor = com.kgps.result.ui.theme.OnSoftAccentContent
                        ),
                        shape = RoundedCornerShape(9.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .testTag("csv_bridge_auto_paste_btn")
                    ) {
                        Text(
                            if (hasExistingDraftRows) "নতুন" else "পেস্ট ও প্রিভিউ",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(
                        onClick = onDismissClipboardBanner,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("csv_bridge_dismiss_clipboard_btn")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "বাদ দিন", tint = SlateMuted, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // 1. Compact Step 1: Multi-Photo Capture / Gallery + QR Detection
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, SlateOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        StepMiniBadge("১", active = true)
                        Text(
                            if (totalQueuedPhotos == 0) "শীটের ছবি দিন (QR অটো স্ক্যান)"
                            else "সংযুক্ত ছবি (${bn(totalQueuedPhotos.toString())}/${bn(ExternalAiBridgeHelper.MAX_ATTACHED_PHOTOS.toString())}টি)",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = SlateText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (totalQueuedPhotos > 0) {
                        Surface(
                            onClick = onClearAllPhotos,
                            color = SlateBg,
                            shape = RoundedCornerShape(7.dp),
                            border = BorderStroke(1.dp, SlateOutline),
                            modifier = Modifier.testTag("csv_bridge_clear_photo_btn")
                        ) {
                            Text(
                                "সব মুছুন",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = RoseDanger,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    } else {
                        Surface(color = TealSoft, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                "সর্বোচ্চ ১৫ পাতা",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = TealDark,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // Multi-sheet QR auto-group switcher bar (mirrors AI Assistant ScannedGroupSwitcherBar)
                if (photoGroups.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("csv_bridge_group_switcher"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        photoGroups.forEachIndexed { gIdx, group ->
                            val isSelected = group.key == activeGroup?.key
                            val isSaved = group.key in savedGroupKeys
                            Surface(
                                onClick = { onSelectGroup(group.key) },
                                color = when {
                                    isSelected -> TealPrimary
                                    isSaved -> EmeraldSoft
                                    else -> SlateBg
                                },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        isSelected -> TealDark
                                        isSaved -> EmeraldGrade
                                        else -> SlateOutline
                                    }
                                ),
                                modifier = Modifier
                                    .heightIn(min = 34.dp)
                                    .testTag("csv_bridge_group_chip_$gIdx")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (isSaved) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = "সেভ হয়েছে",
                                            tint = if (isSelected) Color.White else EmeraldGrade,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    Text(
                                        text = "${group.shortLabelBn} (${bn(group.photoIds.size.toString())})",
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected || isSaved) FontWeight.Bold else FontWeight.Medium,
                                        color = when {
                                            isSelected -> Color.White
                                            isSaved -> EmeraldGrade
                                            else -> SlateText
                                        },
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                if (!activeGroupSavedNote.isNullOrBlank()) {
                    Surface(
                        color = EmeraldSoft,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, EmeraldGrade.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldGrade, modifier = Modifier.size(14.dp))
                            Text(
                                "✓ সেভ সম্পন্ন: $activeGroupSavedNote",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = EmeraldGrade,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (isScanningSheet) {
                    val activeStepIdx = when {
                        scanProgressStepBn?.contains("১/৪") == true -> 1
                        scanProgressStepBn?.contains("২/৪") == true -> 2
                        scanProgressStepBn?.contains("৩/৪") == true -> 3
                        scanProgressStepBn?.contains("৪/৪") == true -> 4
                        else -> 1
                    }
                    Surface(
                        color = TealSoft,
                        border = BorderStroke(1.dp, TealContainer),
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("csv_bridge_step_progress_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = TealPrimary)
                                Text(
                                    text = scanProgressStepBn ?: "ছবি লোড, অটো-ক্রপ ও QR কোড স্ক্যান হচ্ছে...",
                                    fontSize = 12.sp,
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

                if (attachedPhotos.isEmpty()) {
                    if (onScanDocument != null) {
                        Button(
                            onClick = onScanDocument,
                            enabled = !isScanningSheet,
                            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("csv_bridge_doc_scanner_btn")
                        ) {
                            Icon(Icons.Rounded.DocumentScanner, contentDescription = "ডকুমেন্ট স্ক্যানার", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(7.dp))
                            Text("ডকুমেন্ট স্ক্যানার (অটো-ক্রপ)", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onScanDocument != null) {
                            OutlinedButton(
                                onClick = onScanCamera,
                                enabled = !isScanningSheet,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.65f)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("csv_bridge_camera_btn")
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = "ক্যামেরা", tint = TealDark, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("ক্যামেরা", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = TealDark, maxLines = 1)
                            }
                        } else {
                            Button(
                                onClick = onScanCamera,
                                enabled = !isScanningSheet,
                                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("csv_bridge_camera_btn")
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = "ক্যামেরা", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("ক্যামেরা", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                        OutlinedButton(
                            onClick = onScanGallery,
                            enabled = !isScanningSheet,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, SlateOutline),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("csv_bridge_gallery_btn")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = "গ্যালারি থেকে ছবি বাছুন", tint = TealDark, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("গ্যালারি", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = SlateText, maxLines = 1)
                        }
                    }
                    Text(
                        "ডকুমেন্ট স্ক্যানার, ক্যামেরা বা গ্যালারি থেকে সর্বোচ্চ ১৫ পাতা যোগ করুন — আলাদা QR শীট অটো গ্রুপ হয়ে Gemini/ChatGPT-তে যাবে।",
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = SlateMuted
                    )
                } else {
                    // Compact horizontal thumbnail gallery strip + append buttons
                    val activePhoto = attachedPhotos.find { it.id == selectedPhotoId } ?: attachedPhotos.firstOrNull()
                    val activePhotoIdx = if (activePhoto != null) {
                        attachedPhotos.indexOfFirst { it.id == activePhoto.id }.coerceAtLeast(0)
                    } else 0
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("csv_bridge_photo_strip")
                    ) {
                        itemsIndexed(attachedPhotos, key = { _, p -> p.id }) { idx, photo ->
                            val isSelected = activePhoto?.id == photo.id
                            val tileBorderColor = when {
                                photo.isConfirmedAdded -> EmeraldGrade
                                isSelected -> TealPrimary
                                else -> SlateOutline
                            }
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                border = BorderStroke(
                                    width = if (isSelected || photo.isConfirmedAdded) 2.dp else 1.dp,
                                    color = tileBorderColor
                                ),
                                color = SlateSurfaceVariant,
                                modifier = Modifier
                                    .width(72.dp)
                                    .height(90.dp)
                                    .clickable {
                                        if (isSelected) onOpenZoomPhoto(photo.id) else onSelectPhoto(photo.id)
                                    }
                                    .testTag("csv_bridge_photo_tile_$idx")
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                val thumb = photo.thumbnail
                                if (thumb != null && !thumb.isRecycled) {
                                    Image(
                                        bitmap = thumb.asImageBitmap(),
                                        contentDescription = "সংযুক্ত ছবি ${bn((idx + 1).toString())}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        Icons.Rounded.Image,
                                        contentDescription = "সংযুক্ত ছবি",
                                        tint = TealPrimary,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .align(Alignment.Center)
                                    )
                                }

                                // Top-left confirmed badge when data added
                                if (photo.isConfirmedAdded) {
                                    Surface(
                                        color = EmeraldGrade,
                                        shape = RoundedCornerShape(bottomEnd = 6.dp),
                                        modifier = Modifier.align(Alignment.TopStart)
                                    ) {
                                        Text(
                                            text = "✓ যুক্ত",
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.5.dp)
                                        )
                                    }
                                }

                                // Page index & QR badge at bottom-left
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(start = 3.dp, bottom = 3.dp, end = 26.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.68f),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            bn((idx + 1).toString()),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                    if (photo.hasQrMatch) {
                                        Surface(
                                            color = TealPrimary,
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                "QR",
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }

                                // Remove button at top-right
                                Surface(
                                    onClick = { onRemovePhoto(photo.id) },
                                    color = Color.Black.copy(alpha = 0.65f),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(3.dp)
                                        .size(20.dp)
                                        .testTag("csv_bridge_remove_photo_$idx")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "ছবি বাদ দিন",
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }

                                // Bottom-right per-image Full Screen button (matches Gallery app style)
                                Surface(
                                    onClick = { onOpenZoomPhoto(photo.id) },
                                    color = Color.Black.copy(alpha = 0.68f),
                                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.45f)),
                                    shape = RoundedCornerShape(5.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(3.dp)
                                        .size(22.dp)
                                        .testTag("csv_bridge_fullscreen_photo_$idx")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.OpenInFull,
                                            contentDescription = "ছবি ${bn((idx + 1).toString())} পূর্ণ স্ক্রিনে দেখুন",
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                            }
                        }

                        if (totalQueuedPhotos < ExternalAiBridgeHelper.MAX_ATTACHED_PHOTOS) {
                            if (onScanDocument != null) {
                                item(key = "add_more_scanner") {
                                    Surface(
                                        onClick = onScanDocument,
                                        enabled = !isScanningSheet,
                                        color = TealPrimary,
                                        shape = RoundedCornerShape(9.dp),
                                        modifier = Modifier
                                            .width(64.dp)
                                            .height(90.dp)
                                            .testTag("csv_bridge_add_doc_scanner_btn")
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxSize().padding(4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Icon(Icons.Rounded.DocumentScanner, contentDescription = "আরও পাতা স্ক্যান করুন", tint = Color.White, modifier = Modifier.size(20.dp))
                                            Spacer(Modifier.height(3.dp))
                                            Text("+ স্ক্যান", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                                        }
                                    }
                                }
                            }
                            item(key = "add_more_camera") {
                                Surface(
                                    onClick = onScanCamera,
                                    enabled = !isScanningSheet,
                                    color = TealSoft,
                                    shape = RoundedCornerShape(9.dp),
                                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .width(64.dp)
                                        .height(90.dp)
                                        .testTag("csv_bridge_retake_camera_btn")
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize().padding(4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(Icons.Rounded.AddAPhoto, contentDescription = "আরও ছবি তুলুন", tint = TealDark, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.height(3.dp))
                                        Text("+ ক্যামেরা", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TealDark, maxLines = 1)
                                    }
                                }
                            }
                            item(key = "add_more_gallery") {
                                Surface(
                                    onClick = onScanGallery,
                                    enabled = !isScanningSheet,
                                    color = SlateBg,
                                    shape = RoundedCornerShape(9.dp),
                                    border = BorderStroke(1.dp, SlateOutline),
                                    modifier = Modifier
                                        .width(64.dp)
                                        .height(90.dp)
                                        .testTag("csv_bridge_retake_gallery_btn")
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize().padding(4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = "গ্যালারি থেকে আরও ছবি নিন", tint = TealDark, modifier = Modifier.size(19.dp))
                                        Spacer(Modifier.height(3.dp))
                                        Text("+ গ্যালারি", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = TealDark, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }

                    if (activePhoto != null) {
                        val activePreviewBmp by produceState<Bitmap?>(
                            initialValue = activePhoto.thumbnail?.takeIf { !it.isRecycled },
                            key1 = activePhoto.id,
                            key2 = activePhoto.shareUri
                        ) {
                            val decoded = withContext(Dispatchers.IO) {
                                runCatching {
                                    VisionImageOptimizer.decodeUriBitmap(ctx, activePhoto.shareUri, 1280)
                                }.getOrNull()
                            }
                            if (decoded != null && !decoded.isRecycled) {
                                value = decoded
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 112.dp, max = 148.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(SlateSurfaceVariant)
                                .clickable { onOpenZoomPhoto(activePhoto.id) }
                                .testTag("csv_bridge_active_preview_box")
                        ) {
                            val previewToDraw = activePreviewBmp?.takeIf { !it.isRecycled }
                                ?: activePhoto.thumbnail?.takeIf { !it.isRecycled }
                            if (previewToDraw != null) {
                                Image(
                                    bitmap = previewToDraw.asImageBitmap(),
                                    contentDescription = "নির্বাচিত ছবি প্রিভিউ — ফুল স্ক্রিন ও জুম করতে ট্যাপ করুন",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 112.dp, max = 148.dp)
                                )
                            }
                            Surface(
                                color = Color.Black.copy(alpha = 0.64f),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(6.dp)
                            ) {
                                Text(
                                    text = buildString {
                                        append("পাতা ${bn((activePhotoIdx + 1).toString())}/${bn(attachedPhotos.size.toString())}")
                                        if (activePhoto.autoCleaned) append(" · অটো-ক্রপ ও পরিষ্কার ✓")
                                        if (activePhoto.hasQrMatch) append(" · QR ✓")
                                    },
                                    color = Color.White,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp)
                                )
                            }
                            Surface(
                                color = Color.Black.copy(alpha = 0.66f),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Rounded.ZoomIn, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                    Text(
                                        text = if (attachedPhotos.size > 1) "ফুল স্ক্রিন · জুম · স্বাইপ" else "ফুল স্ক্রিন / জুম",
                                        color = Color.White,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    // Compact clarity filter presets + active-photo zoom/crop/straighten/rotate bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (activePhoto != null) {
                            Surface(
                                onClick = { onOpenZoomPhoto(activePhoto.id) },
                                color = TealSoft,
                                shape = RoundedCornerShape(7.dp),
                                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.55f)),
                                modifier = Modifier.testTag("csv_bridge_zoom_photo_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.ZoomIn, contentDescription = "ফুল স্ক্রিন ও জুম", tint = TealDark, modifier = Modifier.size(13.dp))
                                    Text("জুম", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TealDark)
                                }
                            }
                            Surface(
                                onClick = { onToggleConfirmedPhoto(activePhoto.id) },
                                color = if (activePhoto.isConfirmedAdded) EmeraldSoft else SlateBg,
                                shape = RoundedCornerShape(7.dp),
                                border = BorderStroke(1.dp, if (activePhoto.isConfirmedAdded) EmeraldGrade else SlateOutline),
                                modifier = Modifier.testTag("csv_bridge_toggle_confirmed_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = "যুক্ত চিহ্ন",
                                        tint = if (activePhoto.isConfirmedAdded) EmeraldGrade else SlateMuted,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = if (activePhoto.isConfirmedAdded) "যুক্ত ✓" else "যুক্ত চিহ্ন",
                                        fontSize = 11.sp,
                                        fontWeight = if (activePhoto.isConfirmedAdded) FontWeight.Bold else FontWeight.Medium,
                                        color = if (activePhoto.isConfirmedAdded) EmeraldGrade else SlateText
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
                            CompactBadgeToggle(
                                label = if (selected) "${mode.labelBn} ✓" else mode.labelBn,
                                selected = selected,
                                testTag = "csv_bridge_filter_${mode.id}",
                                onClick = { if (!isScanningSheet) onSelectFilterMode(mode) }
                            )
                        }
                        if (activePhoto != null && activePhoto.masterCachePath.isNotBlank()) {
                            Surface(
                                onClick = { if (!isScanningSheet) onOpenCropPhoto(activePhoto.id) },
                                color = SlateBg,
                                shape = RoundedCornerShape(7.dp),
                                border = BorderStroke(1.dp, SlateOutline),
                                modifier = Modifier.testTag("csv_bridge_crop_photo_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Crop, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(13.dp))
                                    Text("ক্রপ ও সোজা", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                                }
                            }
                            Surface(
                                onClick = { if (!isScanningSheet) onRotatePhoto(activePhoto.id) },
                                color = SlateBg,
                                shape = RoundedCornerShape(7.dp),
                                border = BorderStroke(1.dp, SlateOutline),
                                modifier = Modifier.testTag("csv_bridge_rotate_photo_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(13.dp))
                                    Text("৯০°", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                                }
                            }
                            if (activePhoto.hasEditBackup) {
                                Surface(
                                    onClick = { if (!isScanningSheet) onRestorePhoto(activePhoto.id) },
                                    color = SlateBg,
                                    shape = RoundedCornerShape(7.dp),
                                    border = BorderStroke(1.dp, SlateOutline),
                                    modifier = Modifier.testTag("csv_bridge_restore_photo_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = SlateMuted, modifier = Modifier.size(13.dp))
                                        Text(
                                            if (activePhoto.autoCleaned) "আসল (অটো)" else "আসল",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SlateMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Compact Target & QR Status Strip
                Surface(
                    color = if (scannedBanner != null) TealSoft else if (attachedPhotos.isNotEmpty()) AmberBg else SlateBg,
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(
                        1.dp,
                        if (scannedBanner != null) TealContainer else if (attachedPhotos.isNotEmpty()) AmberBorder else SlateOutline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { quickOverrideExpanded = !quickOverrideExpanded }
                        .testTag("csv_bridge_target_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.QrCode2,
                            contentDescription = null,
                            tint = if (scannedBanner != null) TealDark else SlateMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        val targetLabel = scannedBanner?.summaryBn ?: run {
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
                            "$clsPart · $subPart"
                        }
                        Text(
                            targetLabel,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (scannedBanner != null) TealDark else SlateText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            if (quickOverrideExpanded) "বন্ধ" else "বদলান",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TealPrimary
                        )
                        Icon(
                            if (quickOverrideExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "টার্গেট পরিবর্তন করুন",
                            tint = TealPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Reused 3-channel QR status pills & detail card from AI Assistant Scanner
                val activeDetPhoto = attachedPhotos.find { it.id == selectedPhotoId } ?: attachedPhotos.firstOrNull()
                val activeDetection = activeDetPhoto?.detection ?: scannedBanner?.detection
                if (activeDetection != null && activeDetection.detectedCount > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            "QR চ্যানেল:",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SlateMuted
                        )
                        SheetCodeChannel.entries.forEach { ch ->
                            val isDet = when (ch) {
                                SheetCodeChannel.RIGHT_OFFLINE_QR -> activeDetection.detectedFromOfflineQr
                                SheetCodeChannel.LEFT_THIN_QR -> activeDetection.detectedFromThinQr
                                SheetCodeChannel.BOTTOM_THIN_QR -> activeDetection.detectedFromBottomQr
                            }
                            SheetCodeIconPill(
                                channel = ch,
                                detected = isDet,
                                selected = selectedQrChannel == ch,
                                loading = false,
                                testTag = "csv_qr_channel_${ch.name.lowercase()}",
                                onClick = {
                                    selectedQrChannel = if (selectedQrChannel == ch) null else ch
                                }
                            )
                        }
                    }
                    selectedQrChannel?.let { chosenChannel ->
                        SheetDetectedChannelDetailCard(
                            channel = chosenChannel,
                            detection = activeDetection,
                            fallbackQrMeta = activeDetection.bestLocalMeta,
                            fallbackSource = activeDetPhoto?.qrSourceLabel ?: scannedBanner?.sourceLabelBn,
                            resolvedTemplateMeta = activeDetPhoto?.resolvedMeta ?: activeGroup?.meta,
                            resolvedTemplateSource = activeDetPhoto?.qrSourceLabel ?: scannedBanner?.sourceLabelBn,
                            resolvingSheetTemplate = isScanningSheet,
                            onDismiss = { selectedQrChannel = null }
                        )
                    }
                }

                // Inline compact option toggles (Roster + Digits + Custom tab link)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (classRosterCount > 0) {
                        CompactBadgeToggle(
                            label = "রোল-নাম (${bn(classRosterCount.toString())})",
                            selected = config.includeRosterInPrompt,
                            testTag = "csv_bridge_roster_chip",
                            onClick = { onConfigChange(config.copy(includeRosterInPrompt = !config.includeRosterInPrompt)) }
                        )
                    }
                    CompactBadgeToggle(
                        label = if (config.digitMode == CsvDigitMode.BANGLA) "অঙ্ক: ০-৯" else "অঙ্ক: 0-9",
                        selected = config.digitMode == CsvDigitMode.BANGLA,
                        testTag = "csv_bridge_digit_toggle",
                        onClick = {
                            val nextMode = if (config.digitMode == CsvDigitMode.BANGLA) CsvDigitMode.ENGLISH else CsvDigitMode.BANGLA
                            onConfigChange(config.copy(digitMode = nextMode))
                        }
                    )
                    if (config.module == CsvImportModule.TERM_MARKS || config.module == CsvImportModule.SUBJECT_ALL_TERMS) {
                        val scopeChoices = listOf(
                            ClassSheetImportScope.BOTH,
                            ClassSheetImportScope.CONT_ONLY,
                            ClassSheetImportScope.WR_ONLY
                        )
                        val activeScope = if (config.importScope == ClassSheetImportScope.AUTO) {
                            ClassSheetImportScope.BOTH
                        } else config.importScope
                        CompactBadgeToggle(
                            label = "অংশ: ${csvImportScopeLabelBn(activeScope)}",
                            selected = activeScope != ClassSheetImportScope.BOTH,
                            testTag = "csv_bridge_scope_toggle",
                            onClick = {
                                val nextIdx = (scopeChoices.indexOf(activeScope) + 1) % scopeChoices.size
                                onConfigChange(applyImportScopeToConfig(config, scopeChoices[nextIdx], settings))
                            }
                        )
                    }
                    Surface(
                        onClick = onOpenCustomTab,
                        color = SlateBg,
                        shape = RoundedCornerShape(7.dp),
                        border = BorderStroke(1.dp, SlateOutline)
                    ) {
                        Text(
                            "কাস্টম সেটিংস →",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SlateMuted,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }

                AnimatedVisibility(visible = quickOverrideExpanded) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        HorizontalDivider(color = SlateOutline.copy(alpha = 0.6f))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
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
                                    label = { Text(mod.titleBn, fontSize = 11.sp) }
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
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
                                    label = { Text(cDef.shortBn, fontSize = 11.sp) }
                                )
                            }
                        }

                        if (config.module == CsvImportModule.SUBJECT_ALL_TERMS || config.module == CsvImportModule.TERM_MARKS) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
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
                                        label = { Text(s.bn.substringBefore(" ("), fontSize = 11.sp) }
                                    )
                                }
                            }
                        }

                        if (config.module == CsvImportModule.TERM_MARKS) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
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
                                        label = { Text(termNameBn(t), fontSize = 11.sp) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Compact Step 2: Send Attached Photos + Auto-Copied Prompt to Gemini / ChatGPT
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, SlateOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        StepMiniBadge("২", active = true)
                        Column {
                            Text(
                                "AI অ্যাপে পাঠান",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = SlateText
                            )
                            Text(
                                if (effectivePhotoCount > 0) "${bn(effectivePhotoCount.toString())}টি ছবি ও প্রম্পট একসাথে যাবে"
                                else "প্রম্পট ক্লিপবোর্ডে কপি হয়ে অ্যাপ খুলবে",
                                fontSize = 10.5.sp,
                                color = SlateMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (attachedPhotos.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("ছবিসহ", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                            Switch(
                                checked = attachImageWithShare,
                                onCheckedChange = onAttachImageToggle,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = TealPrimary
                                ),
                                modifier = Modifier
                                    .height(28.dp)
                                    .scale(0.78f)
                                    .testTag("csv_bridge_attach_image_switch")
                            )
                        }
                    }
                }

                if (attachImageWithShare && shareBatchCount > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("csv_bridge_share_batch_row"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "ব্যাচ (প্রতিবার সর্বোচ্চ ১০):",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SlateMuted
                        )
                        (0 until shareBatchCount).forEach { bIdx ->
                            val startPage = bIdx * ExternalAiBridgeHelper.MAX_SHARE_BATCH_PHOTOS + 1
                            val endPage = ((bIdx + 1) * ExternalAiBridgeHelper.MAX_SHARE_BATCH_PHOTOS)
                                .coerceAtMost(attachedPhotos.size)
                            CompactBadgeToggle(
                                label = "ব্যাচ ${bn((bIdx + 1).toString())} (${bn(startPage.toString())}-${bn(endPage.toString())})",
                                selected = shareBatchIndex == bIdx,
                                testTag = "csv_bridge_share_batch_$bIdx",
                                onClick = { onSelectShareBatch(bIdx) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactAiTargetButton(
                        title = "Gemini",
                        subtitle = when {
                            effectivePhotoCount > 1 -> "${bn(effectivePhotoCount.toString())} ছবি + প্রম্পট"
                            effectivePhotoCount == 1 -> "ছবি + প্রম্পট"
                            installedTargets.geminiInstalled -> "ইনস্টল আছে"
                            else -> "শেয়ার"
                        },
                        accentColor = IndigoOffice,
                        containerColor = IndigoSoft,
                        icon = Icons.Rounded.AutoAwesome,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("csv_send_gemini_btn"),
                        onClick = { onLaunchExternalAi(ExternalAiTarget.GEMINI, basePrompt) }
                    )

                    CompactAiTargetButton(
                        title = "ChatGPT",
                        subtitle = when {
                            effectivePhotoCount > 1 -> "${bn(effectivePhotoCount.toString())} ছবি + প্রম্পট"
                            effectivePhotoCount == 1 -> "ছবি + প্রম্পট"
                            installedTargets.chatGptInstalled -> "ইনস্টল আছে"
                            else -> "শেয়ার"
                        },
                        accentColor = EmeraldGrade,
                        containerColor = EmeraldSoft,
                        icon = Icons.Rounded.SmartToy,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("csv_send_chatgpt_btn"),
                        onClick = { onLaunchExternalAi(ExternalAiTarget.CHATGPT, basePrompt) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = { onLaunchExternalAi(ExternalAiTarget.OTHER, basePrompt) },
                        shape = RoundedCornerShape(9.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 38.dp)
                            .testTag("csv_send_other_ai_btn")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("অন্য AI", fontSize = 11.5.sp, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = { onCopyPromptOnly(previewPrompt) },
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(1.dp, if (promptCopiedRecently) EmeraldGrade else SlateOutline),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 38.dp)
                            .testTag("csv_bridge_copy_prompt_btn")
                    ) {
                        Icon(
                            if (promptCopiedRecently) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            tint = if (promptCopiedRecently) EmeraldGrade else SlateText,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (promptCopiedRecently) "কপি হয়েছে" else "প্রম্পট কপি",
                            fontSize = 11.5.sp,
                            color = if (promptCopiedRecently) EmeraldGrade else SlateText,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = { promptDetailsExpanded = !promptDetailsExpanded },
                        shape = RoundedCornerShape(9.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(0.95f)
                            .heightIn(min = 38.dp)
                            .testTag("csv_bridge_prompt_preview_toggle")
                    ) {
                        Text("প্রম্পট", fontSize = 11.5.sp, maxLines = 1)
                        Icon(
                            if (promptDetailsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "প্রম্পট দেখুন",
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                AnimatedVisibility(visible = promptDetailsExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        HorizontalDivider(color = SlateOutline.copy(alpha = 0.6f))
                        OutlinedTextField(
                            value = config.extraInstruction,
                            onValueChange = { onConfigChange(config.copy(extraInstruction = it)) },
                            placeholder = { Text("অতিরিক্ত নির্দেশনা (ঐচ্ছিক, যেমন: রোল ১-৩০)", fontSize = 11.sp) },
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 12.sp),
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Surface(
                            color = SlateBg,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, SlateOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = previewPrompt,
                                fontSize = 10.5.sp,
                                lineHeight = 15.sp,
                                fontFamily = FontFamily.Monospace,
                                color = SlateText,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Compact Step 3: Return & Paste
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, if (awaitingAiReturnFrom != null) TealPrimary.copy(alpha = 0.6f) else SlateOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    StepMiniBadge("৩", active = awaitingAiReturnFrom != null)
                    Text(
                        if (awaitingAiReturnFrom != null) {
                            "${awaitingAiReturnFrom.labelBn} থেকে উত্তর কপি করে পেস্ট করুন"
                        } else {
                            "AI থেকে উত্তর কপি করে পেস্ট করুন"
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (awaitingAiReturnFrom != null) TealDark else SlateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (hasExistingDraftRows) {
                    Text(
                        "বর্তমান গ্রুপে ${bn(existingDraftRowCount.toString())} জন প্রস্তুত — ২য় ব্যাচ আনলে 'মার্জ' চাপুন।",
                        fontSize = 10.5.sp,
                        color = TealDark
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = { onPasteAndPreview(null) },
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1.25f)
                            .heightIn(min = 44.dp)
                            .testTag("csv_bridge_paste_preview_btn")
                    ) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            if (hasExistingDraftRows) "নতুন পেস্ট" else "পেস্ট ও প্রিভিউ",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    if (hasExistingDraftRows && onMergePasteAndPreview != null) {
                        OutlinedButton(
                            onClick = { onMergePasteAndPreview(null) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.2.dp, EmeraldGrade),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(0.9f)
                                .heightIn(min = 44.dp)
                                .testTag("csv_bridge_merge_paste_btn")
                        ) {
                            Text("+ মার্জ", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = EmeraldGrade, maxLines = 1)
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenDirectEditor,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(0.8f)
                            .heightIn(min = 44.dp)
                            .testTag("csv_bridge_open_editor_btn")
                    ) {
                        Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("এডিটর", fontSize = 12.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun StepMiniBadge(number: String, active: Boolean) {
    Surface(
        color = if (active) TealPrimary else TealContainer,
        shape = CircleShape,
        modifier = Modifier.size(22.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = number,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (active) Color.White else TealDark
            )
        }
    }
}

@Composable
private fun CompactBadgeToggle(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) TealContainer else SlateBg,
        shape = RoundedCornerShape(7.dp),
        border = BorderStroke(1.dp, if (selected) TealPrimary.copy(alpha = 0.55f) else SlateOutline),
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (selected) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = TealDark, modifier = Modifier.size(13.dp))
            }
            Text(
                label,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) TealDark else SlateText,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CompactAiTargetButton(
    title: String,
    subtitle: String,
    accentColor: Color,
    containerColor: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = containerColor,
        shape = RoundedCornerShape(11.dp),
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.42f)),
        modifier = modifier.heightIn(min = 50.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accentColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = SlateText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    subtitle,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
