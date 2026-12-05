package com.kgps.result.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import com.kgps.result.Settings
import com.kgps.result.SignatureHubStore
import com.kgps.result.activeSchoolClasses
import com.kgps.result.bn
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

private sealed interface SignaturePickTarget {
    data object Headmaster : SignaturePickTarget
    data class ClassTeacher(val clsId: Int, val classNameBn: String) : SignaturePickTarget
}

@Composable
internal fun SettingsSignatureHubContent(
    settings: Settings,
    isAdmin: Boolean,
    signatureVersion: Int,
    highlightedClassId: Int?,
    onUpdateSettings: (Settings) -> Unit,
    onSignatureChanged: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val classList = remember(settings.customClasses) { activeSchoolClasses(settings) }

    var savedPrefs by remember(signatureVersion) { mutableStateOf(SignatureHubStore.loadHubPrefs(ctx)) }
    var hmName by remember(savedPrefs) { mutableStateOf(savedPrefs.headTeacherName) }
    var hmTitle by remember(savedPrefs) { mutableStateOf(savedPrefs.headTeacherTitle) }
    var ctTitle by remember(savedPrefs) { mutableStateOf(savedPrefs.classTeacherTitle) }

    var hmSigBitmap by remember(signatureVersion) {
        mutableStateOf(SignatureHubStore.loadHeadmasterSignatureBitmap(ctx))
    }
    val classSigBitmaps = remember { mutableStateMapOf<Int, Bitmap?>() }
    LaunchedEffect(signatureVersion, classList) {
        classSigBitmaps.clear()
        classList.forEach { cDef ->
            classSigBitmaps[cDef.id] = SignatureHubStore.loadClassTeacherSignatureBitmap(ctx, cDef.id)
        }
    }

    var teacherNamesDraft by remember(settings.teachers) { mutableStateOf(settings.teachers) }
    var pendingPickTarget by remember { mutableStateOf<SignaturePickTarget?>(null) }
    var pendingDeleteTarget by remember { mutableStateOf<SignaturePickTarget?>(null) }

    fun handlePickedUri(uri: Uri?) {
        val target = pendingPickTarget
        pendingPickTarget = null
        if (uri == null || target == null) return
        scope.launch {
            when (target) {
                is SignaturePickTarget.Headmaster -> {
                    val bmp = withContext(Dispatchers.IO) {
                        SignatureHubStore.saveHeadmasterSignatureFromUri(ctx, uri)
                    }
                    if (bmp != null) {
                        hmSigBitmap = bmp
                        onSignatureChanged()
                        onShowMessage("প্রধান শিক্ষকের স্বাক্ষর সংরক্ষিত হয়েছে")
                    } else {
                        onShowMessage("স্বাক্ষরের ছবি পড়া যায়নি")
                    }
                }
                is SignaturePickTarget.ClassTeacher -> {
                    val bmp = withContext(Dispatchers.IO) {
                        SignatureHubStore.saveClassTeacherSignatureFromUri(ctx, target.clsId, uri)
                    }
                    if (bmp != null) {
                        classSigBitmaps[target.clsId] = bmp
                        onSignatureChanged()
                        onShowMessage("${target.classNameBn} শ্রেণি শিক্ষকের স্বাক্ষর সংরক্ষিত হয়েছে")
                    } else {
                        onShowMessage("স্বাক্ষরের ছবি পড়া যায়নি")
                    }
                }
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        handlePickedUri(uri)
    }
    val docLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        handlePickedUri(uri)
    }
    val fileIntentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        handlePickedUri(res.data?.data)
    }

    fun pickFromGallery(target: SignaturePickTarget) {
        pendingPickTarget = target
        runCatching { galleryLauncher.launch("image/*") }
            .onFailure { runCatching { docLauncher.launch(arrayOf("image/*")) } }
    }

    fun pickFromFiles(target: SignaturePickTarget) {
        pendingPickTarget = target
        val chooser = Intent.createChooser(
            Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "image/*"
                addCategory(Intent.CATEGORY_OPENABLE)
                putExtra(Intent.EXTRA_LOCAL_ONLY, false)
            },
            "ফাইল থেকে স্বাক্ষরের ছবি বাছুন"
        )
        runCatching { fileIntentLauncher.launch(chooser) }
            .onFailure { runCatching { docLauncher.launch(arrayOf("image/*")) } }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Connected documents summary banner
        Surface(
            color = TealSoft,
            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.30f)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "সব ডকুমেন্টের কমন স্বাক্ষর হাব",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TealDark
                )
                Text(
                    text = "এখানে যুক্ত স্বাক্ষর ও পদবি স্বয়ংক্রিয়ভাবে একক প্রান্তিক, বুকলেট পাতা-৪, প্রবেশপত্র ও প্রশংসাপত্রে ব্যবহৃত হয়।",
                    fontSize = 10.sp,
                    color = SlateText,
                    lineHeight = 14.sp
                )
            }
        }

        // 1. Headmaster Common Card
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.85f)),
            shape = RoundedCornerShape(12.dp),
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Draw, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                        Column {
                            Text("প্রধান শিক্ষক", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TealDark)
                            Text("সংযুক্ত: একক প্রান্তিক · বুকলেট · প্রবেশপত্র · প্রশংসাপত্র", fontSize = 9.5.sp, color = SlateMuted)
                        }
                    }
                    Surface(
                        color = if (hmSigBitmap != null) TealSoft else SlateBg,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = if (hmSigBitmap != null) "স্বাক্ষর যুক্ত" else "ছবি নেই",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (hmSigBitmap != null) TealDark else SlateMuted,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                SignaturePreviewBox(
                    bitmap = hmSigBitmap,
                    emptyText = "প্রধান শিক্ষকের স্বাক্ষরের ছবি যুক্ত নেই (সাদা কাগজের ছবি স্বয়ংক্রিয়ভাবে স্বচ্ছ হবে)",
                    contentDescription = "প্রধান শিক্ষকের স্বাক্ষর প্রিভিউ",
                    onPickGallery = { pickFromGallery(SignaturePickTarget.Headmaster) },
                    onPickFile = { pickFromFiles(SignaturePickTarget.Headmaster) },
                    onDelete = if (hmSigBitmap != null) {
                        { pendingDeleteTarget = SignaturePickTarget.Headmaster }
                    } else null,
                    tagPrefix = "settings_hub_hm"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = hmName,
                        onValueChange = { hmName = it },
                        label = { Text("প্রধান শিক্ষকের নাম (ঐচ্ছিক)", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1.1f).testTag("settings_hub_hm_name_input")
                    )
                    OutlinedTextField(
                        value = hmTitle,
                        onValueChange = { hmTitle = it },
                        label = { Text("পদবি", fontSize = 11.sp) },
                        placeholder = { Text("প্রধান শিক্ষক", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(0.9f).testTag("settings_hub_hm_title_input")
                    )
                }
            }
        }

        // 2. Class Teachers Common Section
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.85f)),
            shape = RoundedCornerShape(12.dp),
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Badge, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                        Column {
                            Text("শ্রেণি শিক্ষকবৃন্দ (শ্রেণিভিত্তিক)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TealDark)
                            Text("সংযুক্ত: একক প্রান্তিক · বুকলেট পাতা-৪ · প্রশংসাপত্র", fontSize = 9.5.sp, color = SlateMuted)
                        }
                    }
                    val ctCount = classSigBitmaps.values.count { it != null }
                    Surface(color = TealSoft, shape = RoundedCornerShape(999.dp)) {
                        Text(
                            text = "${bn(ctCount.toString())}/${bn(classList.size.toString())} স্বাক্ষর",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TealDark,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = ctTitle,
                    onValueChange = { ctTitle = it },
                    label = { Text("শ্রেণি শিক্ষকের কমন পদবি", fontSize = 11.sp) },
                    placeholder = { Text("শ্রেণি শিক্ষক", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("settings_hub_ct_title_input")
                )

                val prefsDirty = hmName.trim() != savedPrefs.headTeacherName.trim() ||
                    hmTitle.trim().ifBlank { "প্রধান শিক্ষক" } != savedPrefs.headTeacherTitle.trim() ||
                    ctTitle.trim().ifBlank { "শ্রেণি শিক্ষক" } != savedPrefs.classTeacherTitle.trim()
                if (prefsDirty) {
                    Button(
                        onClick = {
                            val nextPrefs = SignatureHubStore.updateMeta(
                                ctx = ctx,
                                headTeacherName = hmName,
                                headTeacherTitle = hmTitle,
                                classTeacherTitle = ctTitle
                            )
                            savedPrefs = nextPrefs
                            hmName = nextPrefs.headTeacherName
                            hmTitle = nextPrefs.headTeacherTitle
                            ctTitle = nextPrefs.classTeacherTitle
                            onSignatureChanged()
                            onShowMessage("স্বাক্ষর হাবের নাম ও পদবি সংরক্ষিত হয়েছে")
                        },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_hub_save_meta_btn")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("প্রধান ও শ্রেণি শিক্ষকের পদবি/নাম সংরক্ষণ করুন", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                HorizontalDivider(color = SlateOutline.copy(alpha = 0.45f))

                classList.forEach { cDef ->
                    val cId = cDef.id
                    val isFocused = highlightedClassId == cId
                    val cSigBmp = classSigBitmaps[cId]
                    val teacherName = teacherNamesDraft[cId].orEmpty()

                    Surface(
                        color = if (isFocused) TealSoft.copy(alpha = 0.65f) else SlateBg.copy(alpha = 0.55f),
                        border = BorderStroke(
                            width = if (isFocused) 1.5.dp else 1.dp,
                            color = if (isFocused) TealPrimary else SlateOutline.copy(alpha = 0.75f)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().testTag("settings_hub_class_card_$cId")
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${cDef.nameBn} শ্রেণি",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = TealDark
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (isFocused) {
                                        Surface(color = TealPrimary, shape = RoundedCornerShape(999.dp)) {
                                            Text(
                                                text = "নির্বাচিত",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Surface(
                                        color = if (cSigBmp != null) MaterialTheme.colorScheme.surface else SlateBg,
                                        border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.6f)),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = if (cSigBmp != null) "স্বাক্ষর আছে" else "খালি",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (cSigBmp != null) TealDark else SlateMuted,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            if (isAdmin) {
                                OutlinedTextField(
                                    value = teacherName,
                                    onValueChange = { v -> teacherNamesDraft = teacherNamesDraft + (cId to v) },
                                    label = { Text("${cDef.nameBn} শ্রেণি শিক্ষকের নাম", fontSize = 10.5.sp) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("settings_hub_ct_name_$cId")
                                )
                            } else if (teacherName.isNotBlank()) {
                                Text(
                                    text = "দায়িত্বপ্রাপ্ত শিক্ষক: $teacherName",
                                    fontSize = 11.sp,
                                    color = SlateText,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            SignaturePreviewBox(
                                bitmap = cSigBmp,
                                emptyText = "${cDef.nameBn} শ্রেণির শিক্ষকের স্বাক্ষর যুক্ত নেই",
                                contentDescription = "${cDef.nameBn} শ্রেণি শিক্ষকের স্বাক্ষর",
                                onPickGallery = { pickFromGallery(SignaturePickTarget.ClassTeacher(cId, cDef.nameBn)) },
                                onPickFile = { pickFromFiles(SignaturePickTarget.ClassTeacher(cId, cDef.nameBn)) },
                                onDelete = if (cSigBmp != null) {
                                    { pendingDeleteTarget = SignaturePickTarget.ClassTeacher(cId, cDef.nameBn) }
                                } else null,
                                tagPrefix = "settings_hub_ct_$cId"
                            )
                        }
                    }
                }

                if (isAdmin && teacherNamesDraft != settings.teachers) {
                    Button(
                        onClick = {
                            onUpdateSettings(settings.copy(teachers = teacherNamesDraft))
                            onSignatureChanged()
                            onShowMessage("শ্রেণি শিক্ষকদের নাম সংরক্ষিত হয়েছে")
                        },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_hub_save_teachers_btn")
                    ) {
                        Text("শ্রেণি শিক্ষকদের নাম সংরক্ষণ করুন", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }

    pendingDeleteTarget?.let { target ->
        val label = when (target) {
            is SignaturePickTarget.Headmaster -> "প্রধান শিক্ষকের"
            is SignaturePickTarget.ClassTeacher -> "${target.classNameBn} শ্রেণি শিক্ষকের"
        }
        AlertDialog(
            onDismissRequest = { pendingDeleteTarget = null },
            title = { Text("স্বাক্ষর মুছবেন?", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Text(
                    "$label সংরক্ষিত স্বাক্ষরের ছবিটি মুছে ফেলা হবে। সংযুক্ত সব ডকুমেন্টে তখন খালি স্বাক্ষর লাইন দেখাবে।",
                    fontSize = 12.5.sp,
                    color = SlateText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        when (target) {
                            is SignaturePickTarget.Headmaster -> {
                                SignatureHubStore.clearHeadmasterSignature(ctx)
                                hmSigBitmap = null
                            }
                            is SignaturePickTarget.ClassTeacher -> {
                                SignatureHubStore.clearClassTeacherSignature(ctx, target.clsId)
                                classSigBitmaps[target.clsId] = null
                            }
                        }
                        pendingDeleteTarget = null
                        onSignatureChanged()
                        onShowMessage("$label স্বাক্ষর মুছে ফেলা হয়েছে")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("settings_hub_confirm_delete_sig")
                ) {
                    Text("মুছে ফেলুন", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteTarget = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("বাতিল")
                }
            }
        )
    }
}

@Composable
private fun SignaturePreviewBox(
    bitmap: Bitmap?,
    emptyText: String,
    contentDescription: String,
    onPickGallery: () -> Unit,
    onPickFile: () -> Unit,
    onDelete: (() -> Unit)?,
    tagPrefix: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        if (bitmap != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(Color.White, RoundedCornerShape(8.dp))
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().height(40.dp)
                )
            }
        } else {
            Text(
                text = emptyText,
                fontSize = 10.sp,
                color = SlateMuted
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onPickGallery,
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier.weight(1f).heightIn(min = 38.dp).testTag("${tagPrefix}_gallery_btn")
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("গ্যালারি", fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = onPickFile,
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier.weight(1.1f).heightIn(min = 38.dp).testTag("${tagPrefix}_file_btn")
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("ফাইল/ড্রাইভ", fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (onDelete != null) {
                OutlinedButton(
                    onClick = onDelete,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.45f)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier.heightIn(min = 38.dp).testTag("${tagPrefix}_clear_btn")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "স্বাক্ষর মুছুন", tint = RoseDanger, modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}
