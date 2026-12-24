package com.kgps.result.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.bn
import com.kgps.result.fromBn
import com.kgps.result.photo.PassportExportDpi
import com.kgps.result.photo.PassportExportFormat
import com.kgps.result.photo.PassportExportResizePreset
import com.kgps.result.photo.PassportExportResult
import com.kgps.result.photo.PassportExportSpec
import com.kgps.result.photo.PassportPhotoExporter
import com.kgps.result.photo.PassportPhotoSize
import com.kgps.result.photo.PassportResizeFitMode
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun PassportPhotoDownloadDialog(
    sourceBitmap: Bitmap,
    masterSourceBitmap: Bitmap? = null,
    studentName: String,
    initialSize: PassportPhotoSize,
    onDismiss: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val validMasterBitmap = masterSourceBitmap?.takeIf { !it.isRecycled && it.width > 0 && it.height > 0 }
    var isResizeMode by remember { mutableStateOf(false) }
    var useMasterSource by remember { mutableStateOf(false) }
    var userToggledSource by remember { mutableStateOf(false) }
    LaunchedEffect(validMasterBitmap, isResizeMode) {
        if (!userToggledSource) {
            useMasterSource = isResizeMode && validMasterBitmap != null
        }
    }
    val activeSourceBitmap = if (useMasterSource && validMasterBitmap != null) validMasterBitmap else sourceBitmap
    var selectedSize by remember { mutableStateOf(initialSize) }
    var selectedResizePreset by remember { mutableStateOf<PassportExportResizePreset?>(PassportExportResizePreset.PX_300X300) }
    var useCustomPx by remember { mutableStateOf(false) }
    var customWidthText by remember { mutableStateOf("300") }
    var customHeightText by remember { mutableStateOf("300") }
    var selectedFitMode by remember { mutableStateOf(PassportResizeFitMode.CROP_FILL) }

    var selectedDpi by remember { mutableStateOf(PassportExportDpi.DPI_300) }
    var selectedFormat by remember { mutableStateOf(PassportExportFormat.JPEG) }
    var selectedKbPreset by remember { mutableStateOf<Int?>(100) }
    var useCustomKb by remember { mutableStateOf(false) }
    var customKbText by remember { mutableStateOf("150") }
    var enhanceLight by remember { mutableStateOf(true) }
    var hdUpscale2x by remember { mutableStateOf(false) }

    var exportResult by remember { mutableStateOf<PassportExportResult?>(null) }
    var previewBmp by remember { mutableStateOf<Bitmap?>(null) }
    var isCalculating by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var pendingSafBytes by remember { mutableStateOf<ByteArray?>(null) }

    val activeCustomW: Int? = if (!isResizeMode) {
        null
    } else if (useCustomPx) {
        (fromBn(customWidthText).trim().toIntOrNull() ?: 300)
            .coerceIn(PassportPhotoExporter.MIN_CUSTOM_PX, PassportPhotoExporter.MAX_CUSTOM_PX)
    } else {
        (selectedResizePreset ?: PassportExportResizePreset.PX_300X300).widthPx
    }

    val activeCustomH: Int? = if (!isResizeMode) {
        null
    } else if (useCustomPx) {
        (fromBn(customHeightText).trim().toIntOrNull() ?: 300)
            .coerceIn(PassportPhotoExporter.MIN_CUSTOM_PX, PassportPhotoExporter.MAX_CUSTOM_PX)
    } else {
        (selectedResizePreset ?: PassportExportResizePreset.PX_300X300).heightPx
    }

    val effectiveMaxKb: Int? = if (selectedFormat == PassportExportFormat.PNG) {
        null
    } else if (useCustomKb) {
        fromBn(customKbText).trim().toIntOrNull()?.coerceIn(10, 5000)
    } else {
        selectedKbPreset
    }

    val currentSpec = remember(
        selectedSize,
        selectedDpi,
        selectedFormat,
        effectiveMaxKb,
        enhanceLight,
        hdUpscale2x,
        activeCustomW,
        activeCustomH,
        selectedFitMode
    ) {
        PassportExportSpec(
            size = selectedSize,
            dpi = selectedDpi,
            maxSizeKb = effectiveMaxKb,
            format = selectedFormat,
            enhanceLight = enhanceLight,
            hdUpscale2x = hdUpscale2x,
            customWidthPx = activeCustomW,
            customHeightPx = activeCustomH,
            resizeFitMode = selectedFitMode
        )
    }

    val safCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(selectedFormat.mimeType)
    ) { uri ->
        val bytes = pendingSafBytes
        pendingSafBytes = null
        if (uri != null && bytes != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(bytes)
                            out.flush()
                        } != null
                    }.getOrDefault(false)
                }
                if (ok) {
                    onMessage("ছবি সফলভাবে সংরক্ষিত হয়েছে")
                    onDismiss()
                } else {
                    onMessage("ছবি সংরক্ষণ করা যায়নি")
                }
            }
        }
    }

    // Recompute exact encoded bytes & size preview whenever options change
    LaunchedEffect(activeSourceBitmap, currentSpec) {
        if (activeSourceBitmap.isRecycled || activeSourceBitmap.width <= 0 || activeSourceBitmap.height <= 0) return@LaunchedEffect
        isCalculating = true
        delay(80)
        val computed = try {
            withContext(Dispatchers.Default) {
                val res = PassportPhotoExporter.encodeWithSpec(activeSourceBitmap, currentSpec)
                val decodedPreview = runCatching {
                    BitmapFactory.decodeByteArray(res.bytes, 0, res.bytes.size)
                }.getOrNull()
                res to decodedPreview
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            null
        }
        if (computed != null) {
            exportResult = computed.first
            previewBmp = computed.second
        }
        isCalculating = false
    }

    val (targetPxW, targetPxH) = remember(currentSpec) {
        PassportPhotoExporter.pixelDimensions(currentSpec)
    }
    val previewAspect = remember(targetPxW, targetPxH) {
        (targetPxW.toFloat() / targetPxH.coerceAtLeast(1).toFloat()).coerceIn(0.65f, 3.8f)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            tonalElevation = 4.dp,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 500.dp)
                .testTag("passport_download_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "ছবি রিসাইজ ও ডাউনলোড",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SlateText,
                            maxLines = 1
                        )
                        Text(
                            text = studentName.ifBlank { "শিক্ষার্থীর ছবি" } + " · সাইজ, DPI ও KB বেছে নিন",
                            fontSize = 11.sp,
                            color = SlateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("passport_download_close_btn")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateText)
                    }
                }

                // Live Preview & Output File Size Summary Card
                Surface(
                    color = SlateBg,
                    border = BorderStroke(1.dp, SlateOutline),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val boxW = if (previewAspect > 1.8f) 98.dp else 66.dp
                        Box(
                            modifier = Modifier
                                .width(boxW)
                                .heightIn(max = 86.dp)
                                .aspectRatio(previewAspect)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White)
                                .border(1.dp, TealPrimary.copy(alpha = 0.45f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            val bmp = previewBmp ?: activeSourceBitmap
                            if (!bmp.isRecycled && bmp.width > 0 && bmp.height > 0) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "ডাউনলোড প্রিভিউ",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            val res = exportResult
                            val shownW = res?.width ?: targetPxW
                            val shownH = res?.height ?: targetPxH
                            val headline = if (isResizeMode) {
                                "${bn(shownW.toString())}×${bn(shownH.toString())} px · ${selectedFitMode.labelBn}"
                            } else {
                                "${selectedSize.labelBn} · ${bn(shownW.toString())}×${bn(shownH.toString())} px · ${selectedDpi.labelBn}"
                            }
                            Text(
                                text = headline,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = SlateText
                            )
                            if (isCalculating && res == null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(13.dp), strokeWidth = 1.8.dp, color = TealPrimary)
                                    Text("হিসাব হচ্ছে...", fontSize = 11.sp, color = SlateMuted)
                                }
                            } else if (res != null) {
                                val sizeStr = String.format(Locale.US, "%.1f", res.sizeKb)
                                val isOk = res.withinKbLimit
                                Surface(
                                    color = if (isOk) EmeraldSoft else AmberBg,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isOk) Icons.Rounded.CheckCircle else Icons.Rounded.Info,
                                            contentDescription = null,
                                            tint = if (isOk) EmeraldGrade else AmberNotice,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "ফাইল সাইজ: ${bn(sizeStr)} KB" + (res.jpegQualityUsed?.let { " · মান ${bn(it.toString())}%" } ?: ""),
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isOk) EmeraldGrade else AmberNotice
                                        )
                                    }
                                }
                                if (res.downscaledForKbLimit) {
                                    Text(
                                        text = "নির্ধারিত KB সীমায় রাখতে রেজোলিউশন সামান্য কমানো হয়েছে",
                                        fontSize = 9.5.sp,
                                        color = AmberNotice
                                    )
                                } else if (selectedFormat == PassportExportFormat.PNG) {
                                    Text(
                                        text = "PNG ফরম্যাটে KB সীমা প্রযোজ্য নয় (লসলেস)",
                                        fontSize = 9.5.sp,
                                        color = SlateMuted
                                    )
                                } else {
                                    Text(
                                        text = "ফাইলে ${selectedDpi.labelBn} প্রিন্ট মেটাডাটা যুক্ত থাকবে",
                                        fontSize = 9.5.sp,
                                        color = SlateMuted
                                    )
                                }
                            }
                        }
                    }
                }

                // Scrollable Options
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 310.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 1. Mode Switch: Passport (mm) vs Resize (px)
                    OptionSectionLabel("ডাউনলোড মোড ও সাইজ")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SelectableOptionPill(
                            label = "পাসপোর্ট (mm)",
                            subLabel = "35×45 / 45×55",
                            selected = !isResizeMode,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("download_mode_passport"),
                            onClick = {
                                isResizeMode = false
                                if (!userToggledSource) useMasterSource = false
                            }
                        )
                        SelectableOptionPill(
                            label = "রিসাইজ (px)",
                            subLabel = "300×300 / 300×80",
                            selected = isResizeMode,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("download_mode_resize"),
                            onClick = {
                                isResizeMode = true
                                if (!userToggledSource && validMasterBitmap != null) {
                                    useMasterSource = true
                                }
                            }
                        )
                    }

                    if (validMasterBitmap != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            OptionSectionLabel("মূল ছবির উৎস")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SelectableOptionPill(
                                    label = "মাস্টার (আনক্রপড)",
                                    subLabel = "পুরো কাঁধ ও পাশ",
                                    selected = useMasterSource,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("download_source_master"),
                                    onClick = {
                                        userToggledSource = true
                                        useMasterSource = true
                                    }
                                )
                                SelectableOptionPill(
                                    label = "এডিটেড পাসপোর্ট",
                                    subLabel = "ব্যাকগ্রাউন্ডসহ",
                                    selected = !useMasterSource,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("download_source_edited"),
                                    onClick = {
                                        userToggledSource = true
                                        useMasterSource = false
                                    }
                                )
                            }
                            Text(
                                text = "বর্গাকার রিসাইজে (৩০০×৩০০) মাস্টার ছবি নিলে অতিরিক্ত জুম হয় না; চাইলে এডিটেড ব্যাকগ্রাউন্ডও নিতে পারবেন।",
                                fontSize = 10.sp,
                                color = SlateMuted
                            )
                        }
                    }

                    if (!isResizeMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PassportPhotoSize.entries.forEach { sizeOption ->
                                val selected = selectedSize == sizeOption
                                SelectableOptionPill(
                                    label = sizeOption.labelBn,
                                    selected = selected,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("download_size_${sizeOption.id}"),
                                    onClick = { selectedSize = sizeOption }
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PassportExportResizePreset.entries.forEach { preset ->
                                val selected = !useCustomPx && selectedResizePreset == preset
                                SelectableOptionPill(
                                    label = preset.labelBn,
                                    subLabel = preset.noteBn,
                                    selected = selected,
                                    modifier = Modifier.testTag("download_resize_${preset.id}"),
                                    onClick = {
                                        useCustomPx = false
                                        selectedResizePreset = preset
                                        selectedFitMode = preset.defaultFitMode
                                    }
                                )
                            }
                            SelectableOptionPill(
                                label = "কাস্টম",
                                subLabel = "নিজের সাইজ",
                                selected = useCustomPx,
                                modifier = Modifier.testTag("download_resize_custom"),
                                onClick = { useCustomPx = true }
                            )
                        }
                        if (useCustomPx) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = customWidthText,
                                    onValueChange = { raw ->
                                        customWidthText = fromBn(raw).filter { it.isDigit() }.take(4)
                                    },
                                    label = { Text("প্রস্থ (px)", fontSize = 11.sp) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("download_custom_width_input")
                                )
                                OutlinedTextField(
                                    value = customHeightText,
                                    onValueChange = { raw ->
                                        customHeightText = fromBn(raw).filter { it.isDigit() }.take(4)
                                    },
                                    label = { Text("উচ্চতা (px)", fontSize = 11.sp) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("download_custom_height_input")
                                )
                            }
                        }
                        OptionSectionLabel("ফিট করার ধরন")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PassportResizeFitMode.entries.forEach { fit ->
                                val selected = selectedFitMode == fit
                                SelectableOptionPill(
                                    label = fit.labelBn,
                                    subLabel = fit.noteBn,
                                    selected = selected,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("download_fit_${fit.name.lowercase()}"),
                                    onClick = { selectedFitMode = fit }
                                )
                            }
                        }
                    }

                    // 2. DPI Selector
                    OptionSectionLabel("রেজোলিউশন (DPI)")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PassportExportDpi.entries.forEach { dpiOption ->
                            val selected = selectedDpi == dpiOption
                            SelectableOptionPill(
                                label = dpiOption.labelBn,
                                subLabel = dpiOption.noteBn,
                                selected = selected,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("download_dpi_${dpiOption.dpi}"),
                                onClick = { selectedDpi = dpiOption }
                            )
                        }
                    }

                    // 3. Format Selector
                    OptionSectionLabel("ফাইল ফরম্যাট")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PassportExportFormat.entries.forEach { fmt ->
                            val selected = selectedFormat == fmt
                            SelectableOptionPill(
                                label = fmt.labelBn,
                                selected = selected,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("download_format_${fmt.extension}"),
                                onClick = { selectedFormat = fmt }
                            )
                        }
                    }

                    // 4. Max KB Limit (for JPEG)
                    if (selectedFormat == PassportExportFormat.JPEG) {
                        OptionSectionLabel("সর্বোচ্চ ফাইল সাইজ (KB)")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PassportPhotoExporter.KB_LIMIT_PRESETS.forEach { preset ->
                                val selected = !useCustomKb && selectedKbPreset == preset
                                val label = if (preset == null) "সীমা নেই" else "≤ ${bn(preset.toString())} KB"
                                SelectableOptionPill(
                                    label = label,
                                    selected = selected,
                                    modifier = Modifier.testTag("download_kb_${preset ?: "none"}"),
                                    onClick = {
                                        useCustomKb = false
                                        selectedKbPreset = preset
                                    }
                                )
                            }
                            SelectableOptionPill(
                                label = "কাস্টম",
                                selected = useCustomKb,
                                modifier = Modifier.testTag("download_kb_custom"),
                                onClick = { useCustomKb = true }
                            )
                        }
                        if (useCustomKb) {
                            OutlinedTextField(
                                value = customKbText,
                                onValueChange = { raw ->
                                    customKbText = fromBn(raw).filter { it.isDigit() }.take(4)
                                },
                                label = { Text("সর্বোচ্চ KB লিখুন (১০–৫০০০)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("download_kb_custom_input")
                            )
                        }
                    }

                    // 5. Lightweight Offline Enhancer Toggle
                    Surface(
                        color = if (enhanceLight) TealSoft.copy(alpha = 0.7f) else SlateBg,
                        border = BorderStroke(1.dp, if (enhanceLight) TealPrimary.copy(alpha = 0.45f) else SlateOutline),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { enhanceLight = !enhanceLight }
                            .testTag("download_enhance_toggle")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = if (enhanceLight) TealDark else SlateMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "হালকা শার্পেন ও পরিষ্কার (অফলাইন)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SlateText
                                )
                                Text(
                                    text = "কোনো ভারী AI মডেল ছাড়াই মুখ ও ডিটেইল স্পষ্ট করে",
                                    fontSize = 10.sp,
                                    color = SlateMuted
                                )
                            }
                            Switch(
                                checked = enhanceLight,
                                onCheckedChange = { enhanceLight = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = TealPrimary)
                            )
                        }
                    }

                    // 6. Offline HD 2x Clean Upscale Toggle
                    Surface(
                        color = if (hdUpscale2x) TealContainer.copy(alpha = 0.7f) else SlateBg,
                        border = BorderStroke(1.dp, if (hdUpscale2x) TealPrimary.copy(alpha = 0.5f) else SlateOutline),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { hdUpscale2x = !hdUpscale2x }
                            .testTag("download_hd_upscale_toggle")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = if (hdUpscale2x) TealDark else SlateMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "HD ২× ক্লিন আপস্কেল (অফলাইন)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SlateText
                                )
                                Text(
                                    text = "ছোট বা ঝাপসা ছবি পরিষ্কার ও তীক্ষ্ণ করে (মুখ বদলায় না)",
                                    fontSize = 10.sp,
                                    color = SlateMuted
                                )
                            }
                            Switch(
                                checked = hdUpscale2x,
                                onCheckedChange = { hdUpscale2x = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = TealPrimary)
                            )
                        }
                    }
                }

                HorizontalDivider(color = SlateOutline.copy(alpha = 0.7f))

                // Footer Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("বাতিল", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        enabled = !isSaving && !isCalculating,
                        onClick = {
                            isSaving = true
                            scope.launch {
                                val res = withContext(Dispatchers.Default) {
                                    exportResult ?: PassportPhotoExporter.encodeWithSpec(activeSourceBitmap, currentSpec)
                                }
                                val fileName = PassportPhotoExporter.buildSuggestedFileName(
                                    studentName = studentName,
                                    spec = currentSpec,
                                    actualSizeBytes = res.bytes.size
                                )
                                val saveOutcome = withContext(Dispatchers.IO) {
                                    PassportPhotoExporter.saveToGallery(context, res, fileName)
                                }
                                isSaving = false
                                if (saveOutcome.success) {
                                    val kb = String.format(Locale.US, "%.1f", res.sizeKb)
                                    val dimLabel = "${bn(res.width.toString())}×${bn(res.height.toString())} px"
                                    onMessage("গ্যালারিতে সেভ হয়েছে ($dimLabel · ${bn(kb)} KB · ${selectedDpi.labelBn})")
                                    onDismiss()
                                } else if (saveOutcome.requiresSafFallback) {
                                    pendingSafBytes = res.bytes
                                    runCatching {
                                        safCreateLauncher.launch(fileName)
                                    }.onFailure {
                                        onMessage("ফাইল সংরক্ষণ শুরু করা যায়নি")
                                    }
                                } else {
                                    onMessage(saveOutcome.errorMessage ?: "ছবি সংরক্ষণ করা যায়নি")
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = 48.dp)
                            .testTag("passport_download_save_btn")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                        } else {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isSaving) "সেভ হচ্ছে..." else "ডাউনলোড করুন",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OptionSectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
        color = SlateText
    )
}

@Composable
private fun SelectableOptionPill(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    subLabel: String? = null,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) TealContainer else SlateBg,
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) TealPrimary else SlateOutline
        ),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (selected) TealDark else SlateText,
                maxLines = 1
            )
            if (subLabel != null) {
                Text(
                    text = subLabel,
                    fontSize = 9.sp,
                    color = if (selected) TealDark.copy(alpha = 0.85f) else SlateMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
