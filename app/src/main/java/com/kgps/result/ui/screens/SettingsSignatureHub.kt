package com.kgps.result.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.kgps.result.CustomClassDef
import com.kgps.result.Settings
import com.kgps.result.SignatureHubStore
import com.kgps.result.Student
import com.kgps.result.activeSchoolClasses
import com.kgps.result.ai.VisionFilterMode
import com.kgps.result.ai.VisionImageOptimizer
import com.kgps.result.bn
import com.kgps.result.isCoreClassId
import com.kgps.result.nextAvailableCustomClassId
import com.kgps.result.ui.components.BatchDocumentCameraDialog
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

private sealed interface SignaturePickTarget {
    data object Headmaster : SignaturePickTarget
    data class ClassTeacher(val clsId: Int, val classNameBn: String) : SignaturePickTarget
}

@Composable
internal fun SettingsSignatureHubContent(
    students: List<Student>,
    settings: Settings,
    isAdmin: Boolean,
    signatureVersion: Int,
    highlightedClassId: Int?,
    onUpdateSettings: (Settings) -> Unit,
    onRequestAddCustomClass: () -> Unit,
    onRequestRemoveCustomClass: (CustomClassDef) -> Unit,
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
    var teacherMobilesDraft by remember(settings.teacherMobiles) { mutableStateOf(settings.teacherMobiles) }
    var expandedClassId by remember { mutableStateOf<Int?>(highlightedClassId) }

    LaunchedEffect(highlightedClassId) {
        if (highlightedClassId != null) {
            expandedClassId = highlightedClassId
        }
    }

    var pendingPickTarget by remember { mutableStateOf<SignaturePickTarget?>(null) }
    var pendingDeleteTarget by remember { mutableStateOf<SignaturePickTarget?>(null) }
    var showCameraTarget by remember { mutableStateOf<SignaturePickTarget?>(null) }
    var pendingCropPair by remember { mutableStateOf<Pair<SignaturePickTarget, Bitmap>?>(null) }

    fun openCropForUri(target: SignaturePickTarget?, uri: Uri?) {
        if (uri == null || target == null) return
        scope.launch {
            val rawBmp = withContext(Dispatchers.IO) {
                VisionImageOptimizer.decodeUriBitmap(ctx, uri, maxLongestSide = 2000)
            }
            if (rawBmp != null) {
                pendingCropPair = target to rawBmp
            } else {
                onShowMessage("স্বাক্ষরের ছবি পড়া যায়নি")
            }
        }
    }

    fun handlePickedUri(uri: Uri?) {
        val target = pendingPickTarget
        pendingPickTarget = null
        openCropForUri(target, uri)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        handlePickedUri(uri)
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

    fun captureFromCamera(target: SignaturePickTarget) {
        showCameraTarget = target
    }

    fun pickFromGallery(target: SignaturePickTarget) {
        pendingPickTarget = target
        runCatching {
            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }.onFailure {
            runCatching { galleryLauncher.launch("image/*") }
                .onFailure { runCatching { docLauncher.launch(arrayOf("image/*")) } }
        }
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

    fun saveTeacherNamesAndMobiles() {
        onUpdateSettings(
            settings.copy(
                teachers = teacherNamesDraft,
                teacherMobiles = teacherMobilesDraft
            )
        )
        onSignatureChanged()
        onShowMessage("শ্রেণি শিক্ষকদের নাম ও মোবাইল সংরক্ষিত হয়েছে")
    }

    val teacherInfoDirty = teacherNamesDraft != settings.teachers ||
        teacherMobilesDraft != settings.teacherMobiles

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Connected hub summary banner
        Surface(
            color = TealSoft,
            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.30f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "একীভূত শ্রেণি, শিক্ষক ও স্বাক্ষর হাব",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TealDark
                )
                Text(
                    text = "এখানকার শ্রেণি, শিক্ষকের নাম-মোবাইল ও ডিজিটাল স্বাক্ষর একসাথে রোস্টার, একক প্রান্তিক, বুকলেট পাতা-৪, প্রবেশপত্র ও প্রশংসাপত্রে ব্যবহৃত হয়।",
                    fontSize = 10.sp,
                    color = SlateText,
                    lineHeight = 14.sp
                )
            }
        }

        // Part 1: Universal Headmaster & Common Designation Card
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = null,
            shape = RoundedCornerShape(16.dp),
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Draw, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                        Column {
                            Text("প্রধান শিক্ষক ও কমন পদবি", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TealDark)
                            Text("সংযুক্ত: একক প্রান্তিক · বুকলেট · প্রবেশপত্র · প্রশংসাপত্র", fontSize = 9.5.sp, color = SlateMuted)
                        }
                    }
                    Surface(
                        color = if (hmSigBitmap != null) TealSoft else MaterialTheme.colorScheme.surface,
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
                    onCaptureCamera = { captureFromCamera(SignaturePickTarget.Headmaster) },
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
                    ChromeTextField(
                        value = hmName,
                        onValueChange = { hmName = it },
                        label = { Text("প্রধান শিক্ষকের নাম (ঐচ্ছিক)", fontSize = 11.sp) },
                        singleLine = true,
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.weight(1.1f).testTag("settings_hub_hm_name_input")
                    )
                    ChromeTextField(
                        value = hmTitle,
                        onValueChange = { hmTitle = it },
                        label = { Text("পদবি", fontSize = 11.sp) },
                        placeholder = { Text("প্রধান শিক্ষক", fontSize = 11.sp) },
                        singleLine = true,
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.weight(0.9f).testTag("settings_hub_hm_title_input")
                    )
                }

                ChromeTextField(
                    value = ctTitle,
                    onValueChange = { ctTitle = it },
                    label = { Text("শ্রেণি শিক্ষকের কমন পদবি (সব শ্রেণির জন্য)", fontSize = 11.sp) },
                    placeholder = { Text("শ্রেণি শিক্ষক", fontSize = 11.sp) },
                    singleLine = true,
                    containerColor = MaterialTheme.colorScheme.surface,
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
                            onShowMessage("প্রধান শিক্ষক ও কমন পদবি সংরক্ষিত হয়েছে")
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_hub_save_meta_btn")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("প্রধান শিক্ষক ও কমন পদবি সংরক্ষণ করুন", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Part 2: Unified Per-Class Cards (Class Management + Teacher & Mobile + Class Teacher Signature)
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = null,
            shape = RoundedCornerShape(16.dp),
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Badge, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                        Column {
                            Text("শ্রেণি, শ্রেণি শিক্ষক ও স্বাক্ষর (শ্রেণিভিত্তিক)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TealDark)
                            Text("কার্ডে ট্যাপ করে নাম, মোবাইল ও স্বাক্ষর পরিবর্তন করুন", fontSize = 9.5.sp, color = SlateMuted)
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

                classList.forEach { cDef ->
                    val cId = cDef.id
                    val isFocused = highlightedClassId == cId
                    val isExpanded = expandedClassId == cId
                    val cSigBmp = classSigBitmaps[cId]
                    val teacherName = teacherNamesDraft[cId].orEmpty()
                    val teacherMobile = teacherMobilesDraft[cId].orEmpty()
                    val stuCnt = students.count { it.cls == cId }
                    val tierText = if (cDef.syllabusTier <= 2) "১ম–২য় (৫০/৫০)" else "৩য়–৫ম (৩০/৭০)"

                    Surface(
                        color = when {
                            isFocused -> TealSoft.copy(alpha = 0.65f)
                            isExpanded -> MaterialTheme.colorScheme.surface
                            else -> SlateBg.copy(alpha = 0.60f)
                        },
                        border = BorderStroke(
                            width = if (isFocused || isExpanded) 1.5.dp else 1.dp,
                            color = if (isFocused || isExpanded) TealPrimary.copy(alpha = 0.75f) else SlateOutline.copy(alpha = 0.75f)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("settings_hub_class_card_$cId")
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Always-visible summary header row (48dp+ min touch target)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        expandedClassId = if (isExpanded) null else cId
                                    }
                                    .minimumInteractiveComponentSize()
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                    .testTag("settings_hub_class_header_$cId"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = if (cDef.isCustom) TealSoft else Color.White,
                                    shape = RoundedCornerShape(7.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (cDef.isCustom) TealPrimary.copy(alpha = 0.45f) else SlateOutline
                                    )
                                ) {
                                    Text(
                                        text = cDef.shortBn,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (cDef.isCustom) TealDark else SlateText,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = "${cDef.nameBn} শ্রেণি",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                            color = TealDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isFocused) {
                                            Surface(color = TealPrimary, shape = RoundedCornerShape(999.dp)) {
                                                Text(
                                                    text = "নির্বাচিত",
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "${bn(stuCnt.toString())} জন শিক্ষার্থী · $tierText",
                                        fontSize = 10.sp,
                                        color = SlateMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val teacherSummary = buildString {
                                        if (teacherName.isNotBlank()) {
                                            append("শিক্ষক: ").append(teacherName.trim())
                                            if (teacherMobile.isNotBlank()) {
                                                append(" · ").append(teacherMobile.trim())
                                            }
                                        } else if (teacherMobile.isNotBlank()) {
                                            append("মোবাইল: ").append(teacherMobile.trim())
                                        } else {
                                            append("শ্রেণি শিক্ষকের নাম যুক্ত নেই")
                                        }
                                    }
                                    Text(
                                        text = teacherSummary,
                                        fontSize = 10.5.sp,
                                        fontWeight = if (teacherName.isNotBlank()) FontWeight.Medium else FontWeight.Normal,
                                        color = if (teacherName.isNotBlank()) SlateText else SlateMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Surface(
                                    color = if (cSigBmp != null) TealSoft else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (cSigBmp != null) TealPrimary.copy(alpha = 0.45f) else SlateOutline.copy(alpha = 0.6f)
                                    ),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = if (cSigBmp != null) "স্বাক্ষর ✓" else "খালি",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (cSigBmp != null) TealDark else SlateMuted,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }

                                if (cDef.isCustom && !isCoreClassId(cId, settings) && isAdmin) {
                                    val customClassDef = settings.customClasses.find { it.id == cId }
                                    if (customClassDef != null) {
                                        IconButton(
                                            onClick = { onRequestRemoveCustomClass(customClassDef) },
                                            modifier = Modifier.size(48.dp).testTag("settings_remove_class_$cId")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "${cDef.nameBn} শ্রেণি মুছুন",
                                                tint = RoseDanger,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                Icon(
                                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (isExpanded) "সংকুচিত করুন" else "বিস্তারিত খুলুন",
                                    tint = TealDark,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            AnimatedVisibility(
                                visible = isExpanded,
                                enter = expandVertically(),
                                exit = shrinkVertically()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.45f))

                                    if (isAdmin) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            ChromeTextField(
                                                value = teacherName,
                                                onValueChange = { v ->
                                                    teacherNamesDraft = teacherNamesDraft + (cId to v)
                                                },
                                                label = { Text("শিক্ষকের নাম", fontSize = 10.5.sp) },
                                                singleLine = true,
                                                containerColor = if (isFocused) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant,
                                                modifier = Modifier.weight(1f).testTag("settings_hub_ct_name_$cId")
                                            )
                                            ChromeTextField(
                                                value = teacherMobile,
                                                onValueChange = { v ->
                                                    teacherMobilesDraft = teacherMobilesDraft + (cId to v)
                                                },
                                                label = { Text("মোবাইল", fontSize = 10.5.sp) },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                                containerColor = if (isFocused) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant,
                                                modifier = Modifier.weight(0.85f).testTag("settings_hub_ct_mobile_$cId")
                                            )
                                        }

                                        val thisCardDirty = (teacherNamesDraft[cId].orEmpty() != settings.teachers[cId].orEmpty()) ||
                                            (teacherMobilesDraft[cId].orEmpty() != settings.teacherMobiles[cId].orEmpty())
                                        if (thisCardDirty) {
                                            FilledTonalButton(
                                                onClick = { saveTeacherNamesAndMobiles() },
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("settings_hub_ct_save_$cId")
                                            ) {
                                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(5.dp))
                                                Text("${cDef.nameBn} শ্রেণির শিক্ষক তথ্য সংরক্ষণ করুন", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    } else if (teacherName.isNotBlank() || teacherMobile.isNotBlank()) {
                                        Text(
                                            text = buildString {
                                                append("দায়িত্বপ্রাপ্ত শিক্ষক: ")
                                                append(teacherName.ifBlank { "—" })
                                                if (teacherMobile.isNotBlank()) append(" (").append(teacherMobile).append(")")
                                            },
                                            fontSize = 11.sp,
                                            color = SlateText,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }

                                    SignaturePreviewBox(
                                        bitmap = cSigBmp,
                                        emptyText = "${cDef.nameBn} শ্রেণির শিক্ষকের স্বাক্ষর যুক্ত নেই",
                                        contentDescription = "${cDef.nameBn} শ্রেণি শিক্ষকের স্বাক্ষর",
                                        onCaptureCamera = { captureFromCamera(SignaturePickTarget.ClassTeacher(cId, cDef.nameBn)) },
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
                    }
                }

                if (isAdmin && teacherInfoDirty) {
                    Button(
                        onClick = { saveTeacherNamesAndMobiles() },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_save_teachers_btn")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("শ্রেণি শিক্ষকদের নাম ও মোবাইল সংরক্ষণ করুন", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                // Part 3: Add New Custom Class Button
                if (isAdmin) {
                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.40f))
                    FilledTonalButton(
                        onClick = onRequestAddCustomClass,
                        enabled = nextAvailableCustomClassId(settings.customClasses) != null,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_add_custom_class_btn")
                    ) {
                        Icon(Icons.Rounded.AddCircle, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("নতুন শ্রেণি যোগ করুন (যেমন: প্লে, নার্সারি, ষষ্ঠ)", fontSize = 12.sp, fontWeight = FontWeight.Medium)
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

    showCameraTarget?.let { target ->
        BatchDocumentCameraDialog(
            maxPhotos = 1,
            initialMode = CameraCaptureMode.SINGLE,
            onPhotosCaptured = { uris ->
                showCameraTarget = null
                uris.firstOrNull()?.let { capturedUri ->
                    openCropForUri(target, capturedUri)
                }
            },
            onDismiss = { showCameraTarget = null }
        )
    }

    pendingCropPair?.let { (target, rawBmp) ->
        ImageCropDialog(
            bitmap = rawBmp,
            canRestoreOriginal = false,
            initialFilterMode = VisionFilterMode.ORIGINAL,
            autoDetectOnOpen = false,
            titleOverride = "স্বাক্ষরের ছবি ক্রপ ও সোজা করুন",
            onRestoreOriginal = {},
            onApplyQuadEdit = { rotate90Steps, straightenDeg, cropQuad, filterMode ->
                pendingCropPair = null
                scope.launch {
                    val prepared = withContext(Dispatchers.Default) {
                        val transformed = VisionImageOptimizer.transformQuadBitmap(
                            src = rawBmp,
                            rotate90Steps = rotate90Steps,
                            straightenDegrees = straightenDeg,
                            cropQuad = cropQuad
                        )
                        if (filterMode != VisionFilterMode.ORIGINAL) {
                            VisionImageOptimizer.buildFilteredBitmap(
                                src = transformed,
                                filterMode = filterMode,
                                maxLongestSide = 1600
                            )
                        } else {
                            transformed
                        }
                    }
                    when (target) {
                        is SignaturePickTarget.Headmaster -> {
                            val bmp = withContext(Dispatchers.IO) {
                                SignatureHubStore.saveHeadmasterSignatureBitmap(ctx, prepared)
                            }
                            if (bmp != null) {
                                hmSigBitmap = bmp
                                onSignatureChanged()
                                onShowMessage("প্রধান শিক্ষকের স্বাক্ষর সংরক্ষিত হয়েছে")
                            } else {
                                onShowMessage("স্বাক্ষরের ছবি সংরক্ষণ করা যায়নি")
                            }
                        }
                        is SignaturePickTarget.ClassTeacher -> {
                            val bmp = withContext(Dispatchers.IO) {
                                SignatureHubStore.saveClassTeacherSignatureBitmap(ctx, target.clsId, prepared)
                            }
                            if (bmp != null) {
                                classSigBitmaps[target.clsId] = bmp
                                onSignatureChanged()
                                onShowMessage("${target.classNameBn} শ্রেণি শিক্ষকের স্বাক্ষর সংরক্ষিত হয়েছে")
                            } else {
                                onShowMessage("স্বাক্ষরের ছবি সংরক্ষণ করা যায়নি")
                            }
                        }
                    }
                }
            },
            onDismiss = { pendingCropPair = null }
        )
    }
}

@Composable
private fun SignaturePreviewBox(
    bitmap: Bitmap?,
    emptyText: String,
    contentDescription: String,
    onCaptureCamera: () -> Unit,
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
                    .background(Color.White, RoundedCornerShape(16.dp))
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
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalButton(
                onClick = onCaptureCamera,
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("${tagPrefix}_camera_btn")
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(3.dp))
                Text("ক্যামেরা", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            FilledTonalButton(
                onClick = onPickGallery,
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("${tagPrefix}_gallery_btn")
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(3.dp))
                Text("গ্যালারি", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            FilledTonalButton(
                onClick = onPickFile,
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("${tagPrefix}_file_btn")
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(3.dp))
                Text("ফাইল", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (onDelete != null) {
                OutlinedButton(
                    onClick = onDelete,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.45f)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("${tagPrefix}_clear_btn")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "স্বাক্ষর মুছুন", tint = RoseDanger, modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}
