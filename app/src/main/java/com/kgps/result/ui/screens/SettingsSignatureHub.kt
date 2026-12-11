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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.AdmitCardLocalStore
import com.kgps.result.CustomClassDef
import com.kgps.result.SchoolClassDef
import com.kgps.result.Settings
import com.kgps.result.SignatureHubStore
import com.kgps.result.Student
import com.kgps.result.TeacherProfile
import com.kgps.result.activeSchoolClasses
import com.kgps.result.ai.VisionFilterMode
import com.kgps.result.ai.VisionImageOptimizer
import com.kgps.result.bn
import com.kgps.result.isCoreClassId
import com.kgps.result.nextAvailableCustomClassId
import com.kgps.result.ui.components.BatchDocumentCameraDialog
import com.kgps.result.ui.components.CameraCaptureMode
import com.kgps.result.ui.components.ImageCropDialog
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed interface SignaturePickTarget {
    data object Headmaster : SignaturePickTarget
    data object EditorDraft : SignaturePickTarget
}

@OptIn(ExperimentalLayoutApi::class)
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
    val classNameById = remember(classList) { classList.associate { it.id to "${it.nameBn} শ্রেণি" } }
    val managedClassIds = remember(classList, settings.teachers, settings.teacherMobiles) {
        (classList.map { it.id } + settings.teachers.keys + settings.teacherMobiles.keys).toSet()
    }

    var savedPrefs by remember(signatureVersion) { mutableStateOf(SignatureHubStore.loadHubPrefs(ctx)) }
    var hmName by remember(savedPrefs) { mutableStateOf(savedPrefs.headTeacherName) }
    var hmTitle by remember(savedPrefs) { mutableStateOf(savedPrefs.headTeacherTitle) }
    var ctTitle by remember(savedPrefs) { mutableStateOf(savedPrefs.classTeacherTitle) }
    var headmasterExpanded by remember { mutableStateOf(false) }

    var hmSigBitmap by remember(signatureVersion) {
        mutableStateOf(SignatureHubStore.loadHeadmasterSignatureBitmap(ctx))
    }

    var teacherProfiles by remember { mutableStateOf<List<TeacherProfile>>(emptyList()) }
    val teacherSigBitmaps = remember { mutableStateMapOf<String, Bitmap?>() }

    LaunchedEffect(signatureVersion, settings.customClasses) {
        val loaded = withContext(Dispatchers.IO) {
            SignatureHubStore.migrateLegacyClassTeachersIfNeeded(ctx, settings)
        }
        teacherProfiles = loaded
        teacherSigBitmaps.clear()
        withContext(Dispatchers.IO) {
            loaded.forEach { profile ->
                val bmp = SignatureHubStore.loadTeacherProfileSignatureBitmap(ctx, profile.id)
                withContext(Dispatchers.Main) {
                    teacherSigBitmaps[profile.id] = bmp
                }
            }
        }
    }

    // 0 = শিক্ষক তালিকা (Teacher Directory), 1 = শ্রেণি বণ্টন (Class Assignment)
    var hubTab by remember { mutableIntStateOf(if (highlightedClassId != null) 1 else 0) }
    LaunchedEffect(highlightedClassId) {
        if (highlightedClassId != null) {
            hubTab = 1
        }
    }

    var editorDraft by remember { mutableStateOf<TeacherEditorDraft?>(null) }
    var assigningTeacher by remember { mutableStateOf<TeacherProfile?>(null) }
    var pickingTeacherForClass by remember { mutableStateOf<SchoolClassDef?>(null) }
    var pendingDeleteTeacher by remember { mutableStateOf<TeacherProfile?>(null) }
    var pendingDeleteHmSig by remember { mutableStateOf(false) }
    var confirmClearAllAssignments by remember { mutableStateOf(false) }

    var pendingPickTarget by remember { mutableStateOf<SignaturePickTarget?>(null) }
    var showCameraTarget by remember { mutableStateOf<SignaturePickTarget?>(null) }
    var pendingCropPair by remember { mutableStateOf<Pair<SignaturePickTarget, Bitmap>?>(null) }

    fun applyProfilesAndSync(nextProfiles: List<TeacherProfile>, message: String) {
        teacherProfiles = nextProfiles
        val nextSettings = SignatureHubStore.syncAssignmentsToSettings(
            settings = settings,
            profiles = nextProfiles,
            managedClassIds = managedClassIds
        )
        if (nextSettings != settings) {
            onUpdateSettings(nextSettings)
        }
        onSignatureChanged()
        onShowMessage(message)
    }

    fun openAddTeacher(preselectedClasses: Set<Int> = emptySet()) {
        editorDraft = TeacherEditorDraft(
            teacherId = SignatureHubStore.newTeacherProfileId(),
            isNew = true,
            assignedClassIds = preselectedClasses
        )
    }

    fun openEditTeacher(profile: TeacherProfile) {
        editorDraft = TeacherEditorDraft(
            teacherId = profile.id,
            isNew = false,
            name = profile.name,
            designation = profile.designation,
            mobile = profile.mobile,
            assignedClassIds = profile.assignedClassIds.toSet(),
            signatureBitmap = teacherSigBitmaps[profile.id],
            signatureModified = false
        )
    }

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

    val teacherByClassId = remember(teacherProfiles) {
        buildMap<Int, TeacherProfile> {
            teacherProfiles.forEach { t ->
                t.assignedClassIds.forEach { cid -> put(cid, t) }
            }
        }
    }
    val assignedClassCount = classList.count { teacherByClassId.containsKey(it.id) }
    val hasSigMap = remember(teacherProfiles, teacherSigBitmaps.size, teacherSigBitmaps.values.toList()) {
        teacherProfiles.associate { it.id to (teacherSigBitmaps[it.id] != null) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Intro banner
        Surface(
            color = TealSoft,
            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.28f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "একীভূত শিক্ষক, শ্রেণি ও স্বাক্ষর হাব",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TealDark
                )
                Text(
                    text = "প্রতিটি শিক্ষকের নাম, পদবি, মোবাইল ও স্বাক্ষর একবার যুক্ত করুন। এরপর যেকোনো এক বা একাধিক শ্রেণিতে সহজেই অ্যাসাইন করা যাবে — নতুন শিক্ষাবর্ষে রুটিন বদলালে শুধু শ্রেণি পাল্টে দিলেই হবে।",
                    fontSize = 10.5.sp,
                    color = SlateText,
                    lineHeight = 14.5.sp
                )
            }
        }

        // Collapsible Headmaster & Fallback Title Card
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { headmasterExpanded = !headmasterExpanded }
                        .heightIn(min = 56.dp)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("settings_hub_hm_toggle"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = TealSoft,
                        shape = CircleShape,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Draw, contentDescription = null, tint = TealDark, modifier = Modifier.size(18.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "প্রধান শিক্ষক ও কমন পদবি",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = TealDark
                        )
                        Text(
                            text = savedPrefs.headTeacherName.ifBlank { "প্রধান শিক্ষকের নাম ও স্বাক্ষর সেট করুন" } +
                                " · ${savedPrefs.headTeacherTitle}",
                            fontSize = 10.5.sp,
                            color = SlateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        color = if (hmSigBitmap != null) TealSoft else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = if (hmSigBitmap != null) "স্বাক্ষর ✓" else "খালি",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (hmSigBitmap != null) TealDark else SlateMuted,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Icon(
                        imageVector = if (headmasterExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (headmasterExpanded) "সংকুচিত করুন" else "খুলুন",
                        tint = SlateMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }

                AnimatedVisibility(
                    visible = headmasterExpanded,
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    Column(
                        modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
                        SignaturePreviewBox(
                            bitmap = hmSigBitmap,
                            emptyText = "প্রধান শিক্ষকের স্বাক্ষরের ছবি যুক্ত নেই (সাদা কাগজের ছবি স্বয়ংক্রিয়ভাবে স্বচ্ছ হবে)",
                            contentDescription = "প্রধান শিক্ষকের স্বাক্ষর প্রিভিউ",
                            onCaptureCamera = { showCameraTarget = SignaturePickTarget.Headmaster },
                            onPickGallery = { pickFromGallery(SignaturePickTarget.Headmaster) },
                            onPickFile = { pickFromFiles(SignaturePickTarget.Headmaster) },
                            onDelete = if (hmSigBitmap != null) {
                                { pendingDeleteHmSig = true }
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
                                label = { Text("প্রধান শিক্ষকের নাম", fontSize = 11.sp) },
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
                            label = { Text("ডিফল্ট শ্রেণি শিক্ষক পদবি (পদবি না থাকলে)", fontSize = 11.sp) },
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_hub_save_meta_btn")
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("প্রধান শিক্ষক তথ্য সংরক্ষণ করুন", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Inner mode pill toggle: শিক্ষক তালিকা vs শ্রেণি বণ্টন
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(50),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                HubSubTabPill(
                    label = "শিক্ষক তালিকা (${bn(teacherProfiles.size.toString())})",
                    icon = Icons.Rounded.People,
                    selected = hubTab == 0,
                    testTag = "settings_hub_tab_teachers",
                    modifier = Modifier.weight(1f),
                    onClick = { hubTab = 0 }
                )
                HubSubTabPill(
                    label = "শ্রেণি বণ্টন (${bn(assignedClassCount.toString())}/${bn(classList.size.toString())})",
                    icon = Icons.Rounded.School,
                    selected = hubTab == 1,
                    testTag = "settings_hub_tab_classes",
                    modifier = Modifier.weight(1f),
                    onClick = { hubTab = 1 }
                )
            }
        }

        if (hubTab == 0) {
            // TAB 0: Reusable Teacher Directory
            if (isAdmin) {
                Button(
                    onClick = { openAddTeacher() },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("settings_hub_add_teacher_btn")
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("নতুন শিক্ষক যোগ করুন", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (teacherProfiles.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Badge,
                            contentDescription = null,
                            tint = TealPrimary,
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            text = "এখনো কোনো শিক্ষক যুক্ত নেই",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SlateText
                        )
                        Text(
                            text = "নাম, পদবি, মোবাইল ও স্বাক্ষরসহ শিক্ষক যোগ করে এক বা একাধিক শ্রেণিতে দায়িত্ব দিন।",
                            fontSize = 11.sp,
                            color = SlateMuted,
                            lineHeight = 15.sp
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    teacherProfiles.forEach { teacher ->
                        val sigBmp = teacherSigBitmaps[teacher.id]
                        val assignedLabels = teacher.assignedClassIds.mapNotNull { classNameById[it] }
                        val initial = teacher.name.trim().firstOrNull()?.toString() ?: "শি"
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(18.dp),
                            border = if (assignedLabels.isNotEmpty()) {
                                BorderStroke(1.dp, TealPrimary.copy(alpha = 0.25f))
                            } else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_teacher_card_${teacher.id}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        color = TealContainer,
                                        shape = CircleShape,
                                        modifier = Modifier.size(42.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = initial,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TealDark
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = teacher.name,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SlateText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                color = TealSoft,
                                                shape = RoundedCornerShape(50)
                                            ) {
                                                Text(
                                                    text = teacher.designation,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = TealDark,
                                                    maxLines = 1,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                            if (teacher.mobile.isNotBlank()) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Phone,
                                                        contentDescription = null,
                                                        tint = SlateMuted,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = teacher.mobile,
                                                        fontSize = 10.5.sp,
                                                        color = SlateMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Surface(
                                        color = if (sigBmp != null) TealSoft else MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = if (sigBmp != null) "স্বাক্ষর ✓" else "স্বাক্ষর নেই",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (sigBmp != null) TealDark else SlateMuted,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                if (sigBmp != null) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(40.dp)
                                            .background(Color.White, RoundedCornerShape(12.dp))
                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(
                                            bitmap = sigBmp.asImageBitmap(),
                                            contentDescription = "${teacher.name} এর স্বাক্ষর",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxWidth().height(34.dp)
                                        )
                                    }
                                }

                                if (assignedLabels.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        assignedLabels.forEach { label ->
                                            Surface(
                                                color = TealPrimary.copy(alpha = 0.12f),
                                                border = BorderStroke(0.75.dp, TealPrimary.copy(alpha = 0.35f)),
                                                shape = RoundedCornerShape(50)
                                            ) {
                                                Text(
                                                    text = label,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = TealDark,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "কোনো শ্রেণিতে দায়িত্ব দেওয়া হয়নি",
                                        fontSize = 10.5.sp,
                                        color = SlateMuted
                                    )
                                }

                                if (isAdmin) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FilledTonalButton(
                                            onClick = { assigningTeacher = teacher },
                                            shape = RoundedCornerShape(50),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                            modifier = Modifier
                                                .weight(1.25f)
                                                .heightIn(min = 48.dp)
                                                .testTag("settings_teacher_assign_${teacher.id}")
                                        ) {
                                            Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text(
                                                text = if (assignedLabels.isEmpty()) "শ্রেণি অ্যাসাইন" else "শ্রেণি (${bn(assignedLabels.size.toString())})",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                        }
                                        FilledTonalButton(
                                            onClick = { openEditTeacher(teacher) },
                                            shape = RoundedCornerShape(50),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("settings_teacher_edit_${teacher.id}")
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("এডিট", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                        OutlinedButton(
                                            onClick = { pendingDeleteTeacher = teacher },
                                            shape = RoundedCornerShape(50),
                                            border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.45f)),
                                            contentPadding = PaddingValues(0.dp),
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("settings_teacher_delete_${teacher.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "${teacher.name} মুছুন",
                                                tint = RoseDanger,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // TAB 1: Class-by-Class Assignment View (for quick annual routine swaps)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "নতুন শিক্ষাবর্ষে রুটিন অনুযায়ী শ্রেণি শিক্ষক বাছুন",
                    fontSize = 11.sp,
                    color = SlateMuted,
                    modifier = Modifier.weight(1f)
                )
                if (isAdmin && assignedClassCount > 0) {
                    TextButton(
                        onClick = { confirmClearAllAssignments = true },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .testTag("settings_hub_clear_assignments_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            tint = RoseDanger,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text("সব বণ্টন রিসেট", fontSize = 11.sp, color = RoseDanger, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                classList.forEach { cDef ->
                    val cId = cDef.id
                    val isFocused = highlightedClassId == cId
                    val assigned = teacherByClassId[cId]
                    val stuCnt = students.count { it.cls == cId }
                    val hasSig = assigned?.let { teacherSigBitmaps[it.id] != null }
                        ?: SignatureHubStore.hasClassTeacherSignature(ctx, cId)
                    val tierText = if (cDef.syllabusTier <= 2) "১ম–২য় (৫০/৫০)" else "৩য়–৫ম (৩০/৭০)"

                    Surface(
                        color = if (isFocused) TealSoft.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        border = if (isFocused) {
                            BorderStroke(1.5.dp, TealPrimary.copy(alpha = 0.75f))
                        } else if (assigned != null) {
                            BorderStroke(0.85.dp, TealPrimary.copy(alpha = 0.28f))
                        } else null,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .then(
                                if (isAdmin) {
                                    Modifier.clickable { pickingTeacherForClass = cDef }
                                } else Modifier
                            )
                            .testTag("settings_hub_class_card_$cId")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 66.dp)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = if (assigned != null) TealContainer else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 34.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = cDef.shortBn,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (assigned != null) TealDark else SlateText
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${cDef.nameBn} শ্রেণি",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TealDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${bn(stuCnt.toString())} জন · $tierText",
                                        fontSize = 9.5.sp,
                                        color = SlateMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (assigned != null) {
                                    Text(
                                        text = buildString {
                                            append(assigned.name)
                                            append(" · ").append(assigned.designation)
                                        },
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SlateText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (assigned.mobile.isNotBlank() || hasSig) {
                                        Text(
                                            text = buildString {
                                                if (assigned.mobile.isNotBlank()) append(assigned.mobile)
                                                if (assigned.mobile.isNotBlank() && hasSig) append(" · ")
                                                if (hasSig) append("স্বাক্ষর যুক্ত ✓")
                                            },
                                            fontSize = 10.sp,
                                            color = if (hasSig) TealDark else SlateMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "শিক্ষক অ্যাসাইন করা হয়নি",
                                        fontSize = 11.sp,
                                        color = SlateMuted
                                    )
                                }
                            }

                            if (cDef.isCustom && !isCoreClassId(cId, settings) && isAdmin) {
                                val customClassDef = settings.customClasses.find { it.id == cId }
                                if (customClassDef != null) {
                                    IconButton(
                                        onClick = { onRequestRemoveCustomClass(customClassDef) },
                                        modifier = Modifier.size(40.dp).testTag("settings_remove_class_$cId")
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

                            if (isAdmin) {
                                Surface(
                                    color = if (assigned != null) MaterialTheme.colorScheme.surface else TealPrimary,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.testTag("settings_hub_class_assign_btn_$cId")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SwapHoriz,
                                            contentDescription = null,
                                            tint = if (assigned != null) TealDark else Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (assigned != null) "বদলান" else "বাছুন",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (assigned != null) TealDark else Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isAdmin) {
                HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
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

    // Add / Edit Teacher Dialog (temporarily hidden while camera or crop dialog is active)
    val currentDraft = editorDraft
    if (currentDraft != null && showCameraTarget == null && pendingCropPair == null) {
        TeacherProfileEditorDialog(
            draft = currentDraft,
            allClasses = classList,
            allTeachers = teacherProfiles,
            onDraftChange = { editorDraft = it },
            onCaptureSignature = { showCameraTarget = SignaturePickTarget.EditorDraft },
            onPickGallerySignature = { pickFromGallery(SignaturePickTarget.EditorDraft) },
            onPickFileSignature = { pickFromFiles(SignaturePickTarget.EditorDraft) },
            onClearSignature = {
                editorDraft = currentDraft.copy(signatureBitmap = null, signatureModified = true)
            },
            onSave = { savedDraft ->
                editorDraft = null
                scope.launch {
                    val savedSig: Bitmap? = if (savedDraft.signatureModified) {
                        withContext(Dispatchers.IO) {
                            val bmp = savedDraft.signatureBitmap
                            if (bmp != null) {
                                SignatureHubStore.saveTeacherProfileSignatureBitmap(ctx, savedDraft.teacherId, bmp)
                            } else {
                                SignatureHubStore.clearTeacherProfileSignature(ctx, savedDraft.teacherId)
                                null
                            }
                        }
                    } else {
                        savedDraft.signatureBitmap
                    }
                    teacherSigBitmaps[savedDraft.teacherId] = savedSig
                    val nextProfiles = SignatureHubStore.upsertTeacherProfile(
                        ctx = ctx,
                        profile = TeacherProfile(
                            id = savedDraft.teacherId,
                            name = savedDraft.name.trim(),
                            mobile = savedDraft.mobile.trim(),
                            designation = savedDraft.designation.trim().ifBlank { "সহকারী শিক্ষক" },
                            assignedClassIds = savedDraft.assignedClassIds.sorted()
                        )
                    )
                    applyProfilesAndSync(
                        nextProfiles = nextProfiles,
                        message = if (savedDraft.isNew) {
                            "${savedDraft.name.trim()} শিক্ষক হিসেবে যুক্ত হয়েছেন"
                        } else {
                            "${savedDraft.name.trim()} এর তথ্য আপডেট হয়েছে"
                        }
                    )
                }
            },
            onDismiss = { editorDraft = null }
        )
    }

    // Assign multiple classes to a teacher
    assigningTeacher?.let { teacher ->
        AssignClassesToTeacherDialog(
            teacher = teacher,
            allClasses = classList,
            allTeachers = teacherProfiles,
            onSave = { chosenClassIds ->
                assigningTeacher = null
                val nextProfiles = SignatureHubStore.assignClassesToTeacher(ctx, teacher.id, chosenClassIds)
                val msg = if (chosenClassIds.isEmpty()) {
                    "${teacher.name} এর শ্রেণি দায়িত্ব সরানো হয়েছে"
                } else {
                    "${teacher.name} কে ${bn(chosenClassIds.size.toString())}টি শ্রেণিতে অ্যাসাইন করা হয়েছে"
                }
                applyProfilesAndSync(nextProfiles, msg)
            },
            onDismiss = { assigningTeacher = null }
        )
    }

    // Pick a teacher for a specific class
    pickingTeacherForClass?.let { cDef ->
        PickClassTeacherDialog(
            classDef = cDef,
            allTeachers = teacherProfiles,
            currentTeacherId = teacherByClassId[cDef.id]?.id,
            hasSignatureByTeacherId = hasSigMap,
            classNameById = classNameById,
            onSelectTeacher = { teacherId ->
                pickingTeacherForClass = null
                val nextProfiles = SignatureHubStore.assignTeacherToClass(ctx, cDef.id, teacherId)
                val pickedName = teacherId?.let { id -> nextProfiles.find { it.id == id }?.name }
                val msg = if (pickedName != null) {
                    "${cDef.nameBn} শ্রেণির শিক্ষক হিসেবে $pickedName নির্ধারিত হয়েছেন"
                } else {
                    "${cDef.nameBn} শ্রেণি থেকে শিক্ষক সরানো হয়েছে"
                }
                applyProfilesAndSync(nextProfiles, msg)
            },
            onAddNewTeacherForClass = {
                pickingTeacherForClass = null
                openAddTeacher(preselectedClasses = setOf(cDef.id))
            },
            onDismiss = { pickingTeacherForClass = null }
        )
    }

    // Confirm delete teacher profile
    pendingDeleteTeacher?.let { teacher ->
        AlertDialog(
            onDismissRequest = { pendingDeleteTeacher = null },
            title = { Text("শিক্ষক মুছবেন?", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Text(
                    "“${teacher.name}” এর প্রোফাইল ও সংরক্ষিত স্বাক্ষরের ছবি মুছে ফেলা হবে এবং তাঁর অ্যাসাইন করা শ্রেণিগুলো খালি হয়ে যাবে।",
                    fontSize = 12.5.sp,
                    color = SlateText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteTeacher = null
                        teacherSigBitmaps.remove(teacher.id)
                        val nextProfiles = SignatureHubStore.deleteTeacherProfile(ctx, teacher.id)
                        applyProfilesAndSync(nextProfiles, "${teacher.name} মুছে ফেলা হয়েছে")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("settings_teacher_confirm_delete")
                ) {
                    Text("মুছে ফেলুন", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteTeacher = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("বাতিল")
                }
            }
        )
    }

    // Confirm reset all class assignments (preserves teacher profiles & signatures)
    if (confirmClearAllAssignments) {
        AlertDialog(
            onDismissRequest = { confirmClearAllAssignments = false },
            title = { Text("সব শ্রেণি বণ্টন রিসেট করবেন?", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Text(
                    "নতুন শিক্ষাবর্ষের জন্য সব শ্রেণির শিক্ষক অ্যাসাইনমেন্ট খালি করা হবে। শিক্ষকদের নাম, পদবি, মোবাইল ও স্বাক্ষরের ছবি নিরাপদে সংরক্ষিত থাকবে।",
                    fontSize = 12.5.sp,
                    color = SlateText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmClearAllAssignments = false
                        val nextProfiles = SignatureHubStore.clearAllClassAssignments(ctx)
                        applyProfilesAndSync(nextProfiles, "সব শ্রেণি বণ্টন রিসেট হয়েছে — এখন নতুনভাবে অ্যাসাইন করুন")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("settings_hub_confirm_clear_assignments")
                ) {
                    Text("রিসেট করুন", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmClearAllAssignments = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("বাতিল")
                }
            }
        )
    }

    // Confirm delete headmaster signature
    if (pendingDeleteHmSig) {
        AlertDialog(
            onDismissRequest = { pendingDeleteHmSig = false },
            title = { Text("স্বাক্ষর মুছবেন?", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Text(
                    "প্রধান শিক্ষকের সংরক্ষিত স্বাক্ষরের ছবিটি মুছে ফেলা হবে। সংযুক্ত সব ডকুমেন্টে তখন খালি স্বাক্ষর লাইন দেখাবে।",
                    fontSize = 12.5.sp,
                    color = SlateText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        SignatureHubStore.clearHeadmasterSignature(ctx)
                        hmSigBitmap = null
                        pendingDeleteHmSig = false
                        onSignatureChanged()
                        onShowMessage("প্রধান শিক্ষকের স্বাক্ষর মুছে ফেলা হয়েছে")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("settings_hub_confirm_delete_sig")
                ) {
                    Text("মুছে ফেলুন", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteHmSig = false },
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
                        is SignaturePickTarget.EditorDraft -> {
                            val cleaned = withContext(Dispatchers.Default) {
                                AdmitCardLocalStore.cleanSignatureBitmap(prepared)
                            }
                            if (cleaned != null) {
                                editorDraft = editorDraft?.copy(
                                    signatureBitmap = cleaned,
                                    signatureModified = true
                                )
                            } else {
                                onShowMessage("স্বাক্ষরের ছবি প্রক্রিয়া করা যায়নি")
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
private fun HubSubTabPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) TealPrimary else Color.Transparent,
        shape = RoundedCornerShape(50),
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else SlateText,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else SlateText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun SignaturePreviewBox(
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
