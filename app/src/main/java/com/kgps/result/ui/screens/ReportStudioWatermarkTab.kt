package com.kgps.result.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.SignatureHubStore
import com.kgps.result.SingleTermWatermarkConfig
import com.kgps.result.ai.VisionFilterMode
import com.kgps.result.ai.VisionImageOptimizer
import com.kgps.result.bn
import com.kgps.result.ui.components.BatchDocumentCameraDialog
import com.kgps.result.ui.components.BiometricDeleteConfirmDialog
import com.kgps.result.ui.components.CameraCaptureMode
import com.kgps.result.ui.components.ImageCropDialog
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun StudioSingleTermWatermarkTab(
    config: SingleTermWatermarkConfig,
    signatureVersion: Int,
    onUpdateConfig: (SingleTermWatermarkConfig) -> Unit,
    onWatermarkImageChanged: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var customBmp by remember(signatureVersion) {
        mutableStateOf(SignatureHubStore.loadSingleTermWatermarkBitmap(ctx))
    }
    var showWatermarkCamera by remember { mutableStateOf(false) }
    var pendingCropBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingClearWatermark by remember { mutableStateOf(false) }

    fun handleWatermarkUri(uri: Uri?) {
        if (uri == null) return
        scope.launch {
            val rawBmp = withContext(Dispatchers.IO) {
                VisionImageOptimizer.decodeUriBitmap(ctx, uri, maxLongestSide = 2000)
            }
            if (rawBmp != null) {
                pendingCropBitmap = rawBmp
            } else {
                Toast.makeText(ctx, "জলছাপের ছবি পড়া যায়নি", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        handleWatermarkUri(uri)
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        handleWatermarkUri(uri)
    }
    val docLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        handleWatermarkUri(uri)
    }
    val fileIntentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        handleWatermarkUri(res.data?.data)
    }

    Surface(
        color = SlateBg.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.85f)),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "জলছাপ প্রদর্শন ও উৎস",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = TealDark
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AdmitCompactTogglePill(
                    label = if (config.showWatermark) "জলছাপ চালু" else "জলছাপ বন্ধ",
                    checked = config.showWatermark,
                    onCheckedChange = { onUpdateConfig(config.copy(showWatermark = it)) },
                    modifier = Modifier.weight(0.95f),
                    testTag = "studio_wm_enable_toggle"
                )
                AdmitSegmentedOptionBar(
                    items = listOf(
                        false to "DPE লোগো",
                        true to "কাস্টম ছবি"
                    ),
                    selected = config.useCustomWatermark,
                    onSelect = { wantCustom ->
                        onUpdateConfig(config.copy(showWatermark = true, useCustomWatermark = wantCustom))
                    },
                    modifier = Modifier.weight(1.35f),
                    tagPrefix = "studio_wm_source"
                )
            }

            if (config.useCustomWatermark) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.75f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(7.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (customBmp != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .background(Color.White, RoundedCornerShape(6.dp))
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = customBmp!!.asImageBitmap(),
                                    contentDescription = "কাস্টম জলছাপ",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxWidth().height(40.dp)
                                )
                            }
                        } else {
                            Text(
                                text = "কাস্টম জলছাপের ছবি নেই (খালি রাখলে DPE লোগো দেখাবে · সাদা কাগজ স্বয়ংক্রিয়ভাবে স্বচ্ছ হবে)",
                                fontSize = 9.5.sp,
                                color = SlateMuted,
                                lineHeight = 13.sp
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { showWatermarkCamera = true },
                                shape = RoundedCornerShape(7.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 38.dp).testTag("studio_wm_camera_btn")
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("ক্যামেরা", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }.onFailure {
                                        runCatching { galleryLauncher.launch("image/*") }
                                            .onFailure { runCatching { docLauncher.launch(arrayOf("image/*")) } }
                                    }
                                },
                                shape = RoundedCornerShape(7.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 38.dp).testTag("studio_wm_pick_gallery_btn")
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("গ্যালারি", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = {
                                    val chooser = Intent.createChooser(
                                        Intent(Intent.ACTION_GET_CONTENT).apply {
                                            type = "image/*"
                                            addCategory(Intent.CATEGORY_OPENABLE)
                                            putExtra(Intent.EXTRA_LOCAL_ONLY, false)
                                        },
                                        "জলছাপের ছবি বাছুন"
                                    )
                                    runCatching { fileIntentLauncher.launch(chooser) }
                                        .onFailure { runCatching { docLauncher.launch(arrayOf("image/*")) } }
                                },
                                shape = RoundedCornerShape(7.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 38.dp).testTag("studio_wm_pick_file_btn")
                            ) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("ফাইল", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (customBmp != null) {
                                OutlinedButton(
                                    onClick = { pendingClearWatermark = true },
                                    shape = RoundedCornerShape(7.dp),
                                    border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.45f)),
                                    contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp),
                                    modifier = Modifier.heightIn(min = 38.dp).testTag("studio_wm_clear_btn")
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "কাস্টম জলছাপ মুছুন", tint = RoseDanger, modifier = Modifier.size(14.dp))
                                }
                            }
                            if (pendingClearWatermark) {
                                BiometricDeleteConfirmDialog(
                                    title = "কাস্টম জলছাপ মুছবেন?",
                                    description = "সংরক্ষিত কাস্টম জলছাপের ছবিটি মুছে ফেলা হবে।",
                                    warningDescription = "জলছাপের ছবি মুছে ফেলতে ডাবল ফিঙ্গারপ্রিন্ট যাচাই সম্পন্ন করুন।",
                                    confirmButtonTestTag = "studio_wm_confirm_clear_btn",
                                    onDismiss = { pendingClearWatermark = false },
                                    onConfirmedDelete = {
                                        SignatureHubStore.clearSingleTermWatermark(ctx)
                                        customBmp = null
                                        onWatermarkImageChanged()
                                        Toast.makeText(ctx, "কাস্টম জলছাপ মুছে ফেলা হয়েছে", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (config.showWatermark) {
        Surface(
            color = SlateBg.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.85f)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                val isModified = abs(config.safeAlpha - 0.13f) > 0.008f ||
                    abs(config.safeScale - 1.0f) > 0.02f ||
                    abs(config.safeOffsetXPt) > 1f ||
                    abs(config.safeOffsetYPt) > 1f ||
                    abs(config.safeStretchX - 1.0f) > 0.02f ||
                    abs(config.safeStretchY - 1.0f) > 0.02f

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "জলছাপ অবস্থান ও আকার সমন্বয়",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = TealDark
                    )
                    if (isModified) {
                        Surface(
                            onClick = {
                                onUpdateConfig(
                                    SingleTermWatermarkConfig(
                                        showWatermark = true,
                                        useCustomWatermark = config.useCustomWatermark
                                    )
                                )
                            },
                            color = TealSoft,
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.testTag("studio_wm_reset_all_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = TealDark, modifier = Modifier.size(12.dp))
                                Text("সব রিসেট", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TealDark)
                            }
                        }
                    }
                }

                // Quick presets
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    WatermarkPresetChip(
                        label = "মাঝারি",
                        onClick = {
                            onUpdateConfig(
                                SingleTermWatermarkConfig(
                                    showWatermark = true,
                                    alpha = 0.13f,
                                    scale = 1.0f,
                                    offsetXPt = 0f,
                                    offsetYPt = 0f,
                                    stretchX = 1.0f,
                                    stretchY = 1.0f,
                                    useCustomWatermark = config.useCustomWatermark
                                )
                            )
                        },
                        testTag = "studio_wm_preset_default"
                    )
                    WatermarkPresetChip(
                        label = "হালকা বড়",
                        onClick = {
                            onUpdateConfig(
                                config.copy(
                                    showWatermark = true,
                                    alpha = 0.09f,
                                    scale = 1.45f,
                                    offsetXPt = 0f,
                                    offsetYPt = 12f,
                                    stretchX = 1.0f,
                                    stretchY = 1.0f
                                )
                            )
                        },
                        testTag = "studio_wm_preset_soft_large"
                    )
                    WatermarkPresetChip(
                        label = "সারণি পূর্ণ",
                        onClick = {
                            onUpdateConfig(
                                config.copy(
                                    showWatermark = true,
                                    alpha = 0.10f,
                                    scale = 1.25f,
                                    offsetXPt = 0f,
                                    offsetYPt = 34f,
                                    stretchX = 1.25f,
                                    stretchY = 1.45f
                                )
                            )
                        },
                        testTag = "studio_wm_preset_fill_table"
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AdmitCompactSliderControl(
                            label = "জলছাপ গাঢ়ত্ব",
                            value = config.safeAlpha,
                            defaultValue = 0.13f,
                            valueRange = 0.03f..0.45f,
                            snapStep = 0.01f,
                            resetThreshold = 0.008f,
                            valueFormatter = { "${bn((it * 100f).roundToInt().toString())}%" },
                            onValueChange = { onUpdateConfig(config.copy(alpha = it)) },
                            sliderTestTag = "studio_wm_alpha_slider",
                            resetTestTag = "studio_wm_alpha_reset"
                        )
                        HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
                        AdmitCompactSliderControl(
                            label = "আকার (ছোট ↔ বড়)",
                            value = config.safeScale,
                            defaultValue = 1.0f,
                            valueRange = 0.35f..2.20f,
                            snapStep = 0.05f,
                            resetThreshold = 0.03f,
                            valueFormatter = { "${bn((it * 100f).roundToInt().toString())}%" },
                            onValueChange = { onUpdateConfig(config.copy(scale = it)) },
                            sliderTestTag = "studio_wm_scale_slider",
                            resetTestTag = "studio_wm_scale_reset"
                        )
                        HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
                        AdmitCompactSliderControl(
                            label = "বাম ↔ ডান অবস্থান",
                            value = config.safeOffsetXPt,
                            defaultValue = 0f,
                            valueRange = -160f..160f,
                            snapStep = 2f,
                            resetThreshold = 1.5f,
                            valueFormatter = { formatSignedPtBn(it) },
                            onValueChange = { onUpdateConfig(config.copy(offsetXPt = it)) },
                            sliderTestTag = "studio_wm_offset_x_slider",
                            resetTestTag = "studio_wm_offset_x_reset"
                        )
                        HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
                        AdmitCompactSliderControl(
                            label = "উপরে ↔ নিচে অবস্থান",
                            value = config.safeOffsetYPt,
                            defaultValue = 0f,
                            valueRange = -220f..220f,
                            snapStep = 2f,
                            resetThreshold = 1.5f,
                            valueFormatter = { formatSignedPtBn(it) },
                            onValueChange = { onUpdateConfig(config.copy(offsetYPt = it)) },
                            sliderTestTag = "studio_wm_offset_y_slider",
                            resetTestTag = "studio_wm_offset_y_reset"
                        )
                        HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
                        AdmitCompactSliderControl(
                            label = "চওড়া (স্ট্রেচ X)",
                            value = config.safeStretchX,
                            defaultValue = 1.0f,
                            valueRange = 0.40f..2.20f,
                            snapStep = 0.05f,
                            resetThreshold = 0.03f,
                            valueFormatter = { "${bn((it * 100f).roundToInt().toString())}%" },
                            onValueChange = { onUpdateConfig(config.copy(stretchX = it)) },
                            sliderTestTag = "studio_wm_stretch_x_slider",
                            resetTestTag = "studio_wm_stretch_x_reset"
                        )
                        HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
                        AdmitCompactSliderControl(
                            label = "লম্বা (স্ট্রেচ Y)",
                            value = config.safeStretchY,
                            defaultValue = 1.0f,
                            valueRange = 0.40f..2.20f,
                            snapStep = 0.05f,
                            resetThreshold = 0.03f,
                            valueFormatter = { "${bn((it * 100f).roundToInt().toString())}%" },
                            onValueChange = { onUpdateConfig(config.copy(stretchY = it)) },
                            sliderTestTag = "studio_wm_stretch_y_slider",
                            resetTestTag = "studio_wm_stretch_y_reset"
                        )
                    }
                }
            }
        }
    }

    if (showWatermarkCamera) {
        BatchDocumentCameraDialog(
            maxPhotos = 1,
            initialMode = CameraCaptureMode.SINGLE,
            onPhotosCaptured = { uris ->
                showWatermarkCamera = false
                uris.firstOrNull()?.let { capturedUri ->
                    handleWatermarkUri(capturedUri)
                }
            },
            onDismiss = { showWatermarkCamera = false }
        )
    }

    pendingCropBitmap?.let { rawBmp ->
        ImageCropDialog(
            bitmap = rawBmp,
            canRestoreOriginal = false,
            initialFilterMode = VisionFilterMode.ORIGINAL,
            autoDetectOnOpen = false,
            titleOverride = "জলছাপের ছবি ক্রপ ও সোজা করুন",
            onRestoreOriginal = {},
            onApplyQuadEdit = { rotate90Steps, straightenDeg, cropQuad, filterMode ->
                pendingCropBitmap = null
                scope.launch {
                    val saved = withContext(Dispatchers.Default) {
                        val transformed = VisionImageOptimizer.transformQuadBitmap(
                            src = rawBmp,
                            rotate90Steps = rotate90Steps,
                            straightenDegrees = straightenDeg,
                            cropQuad = cropQuad
                        )
                        val prepared = if (filterMode != VisionFilterMode.ORIGINAL) {
                            VisionImageOptimizer.buildFilteredBitmap(
                                src = transformed,
                                filterMode = filterMode,
                                maxLongestSide = 1600
                            )
                        } else {
                            transformed
                        }
                        withContext(Dispatchers.IO) {
                            SignatureHubStore.saveSingleTermWatermarkBitmap(ctx, prepared)
                        }
                    }
                    if (saved != null) {
                        customBmp = saved
                        onUpdateConfig(config.copy(showWatermark = true, useCustomWatermark = true))
                        onWatermarkImageChanged()
                        Toast.makeText(ctx, "কাস্টম জলছাপের ছবি যুক্ত হয়েছে", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(ctx, "জলছাপের ছবি সংরক্ষণ করা যায়নি", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onDismiss = { pendingCropBitmap = null }
        )
    }
}

@Composable
private fun WatermarkPresetChip(
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(7.dp),
        modifier = Modifier.heightIn(min = 30.dp).testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        ) {
            Text(
                text = label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = TealDark
            )
        }
    }
}

private fun formatSignedPtBn(v: Float): String {
    val rounded = v.roundToInt()
    val sign = when {
        rounded > 0 -> "+"
        rounded < 0 -> "-"
        else -> ""
    }
    return "$sign${bn(abs(rounded).toString())} pt"
}
