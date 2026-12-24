package com.kgps.result.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kgps.result.BirthCertScanModalState
import com.kgps.result.PROMO_STATUS_NEW
import com.kgps.result.PROMO_STATUS_PROMOTED
import com.kgps.result.PROMO_STATUS_REPEATER
import com.kgps.result.PrePrimaryAgeTier
import com.kgps.result.RELIGIONS
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.StudentIdGenerator
import com.kgps.result.StudentIdPrefsStore
import com.kgps.result.StudentProfileHelper
import com.kgps.result.activeClassIds
import com.kgps.result.ai.BirthCertFormat
import com.kgps.result.ai.BirthCertManualExtras
import com.kgps.result.ai.BirthCertPostProcessor
import com.kgps.result.ai.ExtractedBirthCertificate
import com.kgps.result.ai.NormalizedCropQuad
import com.kgps.result.ai.VisionFilterMode
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.cloud.TeacherPermissions
import com.kgps.result.fromBn
import com.kgps.result.prePrimaryClassIdFor
import com.kgps.result.ui.components.AddressSuggestionTextField
import com.kgps.result.ui.components.BatchDocumentCameraDialog
import com.kgps.result.ui.components.BengaliDateTextField
import com.kgps.result.ui.components.BirthRegNoInputField
import com.kgps.result.ui.components.BiometricDeleteConfirmDialog
import com.kgps.result.ui.components.CameraCaptureMode
import com.kgps.result.ui.components.CompactFormSectionCard
import com.kgps.result.ui.components.CompactOptionDropdown
import com.kgps.result.ui.components.CompactSwipeChoiceStrip
import com.kgps.result.ui.components.ImageCropDialog
import com.kgps.result.ui.components.PreAddImageReviewDialog
import com.kgps.result.ui.components.SavedAddressPresetDropdown
import com.kgps.result.ui.components.buildAddressSuggestions
import com.kgps.result.ui.components.rememberGalleryPickerLauncher
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.IndigoOffice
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
import com.kgps.result.ui.theme.appFilterChipBorder
import com.kgps.result.ui.theme.appFilterChipColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BirthCertScanDialog(
    state: BirthCertScanModalState,
    students: List<Student>,
    settings: Settings,
    permissions: TeacherPermissions,
    isGeminiConfigured: Boolean,
    onDismiss: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onPickImageUri: (Uri) -> Unit,
    onPickScannedUri: (Uri) -> Unit = { onPickImageUri(it) },
    onSelectFilterMode: (VisionFilterMode) -> Unit = {},
    onApplyQuadEdit: ((
        rotate90Steps: Int,
        straightenDegrees: Float,
        cropQuad: NormalizedCropQuad,
        filterMode: VisionFilterMode
    ) -> Unit)? = null,
    onApplyInitialQuadEdit: ((
        rotate90Steps: Int,
        straightenDegrees: Float,
        cropQuad: NormalizedCropQuad,
        filterMode: VisionFilterMode
    ) -> Unit)? = onApplyQuadEdit,
    onDismissInitialCrop: () -> Unit = {},
    onRestoreOriginal: () -> Unit = {},
    onRotateImage: () -> Unit,
    onClearImage: () -> Unit,
    onScanWithAi: (String) -> Unit,
    onParseOfflineText: (String) -> Unit,
    onClearError: () -> Unit,
    onSaveStudent: (
        edited: ExtractedBirthCertificate,
        cls: Int,
        roll: Int,
        religion: String,
        mobile: String,
        updateExistingStudentId: String?,
        extras: BirthCertManualExtras
    ) -> Unit,
    surveyFillMode: Boolean = false,
    onApplyToSurvey: ((
        edited: ExtractedBirthCertificate,
        religion: String,
        mobile: String,
        matchedStudent: Student?
    ) -> Unit)? = null
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var showManualCameraDialog by remember { mutableStateOf(false) }
    var showPasteTextBox by remember { mutableStateOf(false) }
    var pasteTextInput by remember { mutableStateOf("") }
    val bcExpanded = remember(surveyFillMode) {
        mutableStateMapOf(
            "personal" to true,
            "education" to !surveyFillMode,
            "address" to false
        )
    }
    var showEnglishFields by remember { mutableStateOf(false) }
    var showFullScreenImage by remember { mutableStateOf(false) }
    var showCropDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.selectedBitmap?.takeIf { !it.isRecycled } == null) {
        if (state.selectedBitmap?.takeIf { !it.isRecycled } == null) {
            showFullScreenImage = false
            showCropDialog = false
        }
    }

    // Editable fields synced with latest extracted scan
    var nameBn by remember { mutableStateOf("") }
    var fatherBn by remember { mutableStateOf("") }
    var motherBn by remember { mutableStateOf("") }
    var birthRegNo by remember { mutableStateOf("") }
    var dob by remember { mutableStateOf("") }
    var sex by remember { mutableStateOf("") }
    var birthPlaceBn by remember { mutableStateOf("") }

    // Auto-saved English fields
    var nameEn by remember { mutableStateOf("") }
    var fatherEn by remember { mutableStateOf("") }
    var motherEn by remember { mutableStateOf("") }
    var birthPlaceEn by remember { mutableStateOf("") }

    // Address fields
    var village by remember { mutableStateOf("") }
    var post by remember { mutableStateOf("") }
    var union by remember { mutableStateOf("") }
    var upazila by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }

    remember(context) { StudentIdPrefsStore.load(context) }
    val idConfig by StudentIdPrefsStore.configFlow.collectAsStateWithLifecycle()
    val preIdForAuto = remember(settings.customClasses) { prePrimaryClassIdFor(settings.customClasses) }

    // Admission & contact fields (শ্রেণি, রোল, ধর্ম, মোবাইল — সব ঐচ্ছিক, শুধু রোল নিষিদ্ধ)
    var academicYear by remember { mutableStateOf(settings.year.ifBlank { "২০২৬" }) }
    var selectedCls by remember { mutableIntStateOf(0) } // 0 = শ্রেণি অনির্ধারিত
    var rollText by remember { mutableStateOf("") }
    var studentCode by remember { mutableStateOf("") }
    var lastAutoCode by remember { mutableStateOf("") }
    var studentCodeManuallyEdited by remember { mutableStateOf(false) }
    var selectedReligion by remember { mutableStateOf(RELIGIONS.first()) }
    var mobileText by remember { mutableStateOf("") }
    var emailText by remember { mutableStateOf("") }
    var isSpecialNeeds by remember { mutableStateOf(false) }
    var selectedPreTier by remember { mutableStateOf<PrePrimaryAgeTier?>(null) }
    var promoStatus by remember { mutableStateOf(PROMO_STATUS_NEW) }
    var admissionDate by remember { mutableStateOf(StudentProfileHelper.todayDateBn()) }
    var updateMatchedExisting by remember { mutableStateOf(true) }

    val rollIntForAuto = fromBn(rollText).filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 9999) ?: 0
    val expectedAutoCode = remember(academicYear, selectedCls, rollIntForAuto, idConfig, preIdForAuto) {
        StudentIdGenerator.format(
            yearRaw = academicYear,
            cls = selectedCls,
            roll = rollIntForAuto,
            config = idConfig,
            prePrimaryClassId = preIdForAuto
        )
    }
    LaunchedEffect(expectedAutoCode) {
        val canAuto = !studentCodeManuallyEdited && (
            studentCode.isBlank() ||
                StudentIdGenerator.isSameIdIgnoringNumeralSystem(studentCode, lastAutoCode)
            )
        if (canAuto) {
            studentCode = expectedAutoCode
        }
        lastAutoCode = expectedAutoCode
    }

    LaunchedEffect(state.extracted) {
        val ext = state.extracted ?: return@LaunchedEffect
        nameBn = ext.nameBn
        fatherBn = ext.fatherBn
        motherBn = ext.motherBn
        birthRegNo = ext.birthRegNo
        dob = ext.dob
        sex = ext.sex
        birthPlaceBn = ext.birthPlaceBn
        nameEn = ext.nameEn
        fatherEn = ext.fatherEn
        motherEn = ext.motherEn
        birthPlaceEn = ext.birthPlaceEn
        village = ext.village
        post = ext.post
        union = ext.union
        upazila = ext.upazila
        district = ext.district
        if (ext.village.isNotBlank() || ext.post.isNotBlank() || ext.union.isNotBlank() || ext.upazila.isNotBlank() || ext.district.isNotBlank()) {
            bcExpanded["address"] = true
        }
        if (ext.nameEn.isNotBlank() || ext.fatherEn.isNotBlank() || ext.motherEn.isNotBlank()) {
            showEnglishFields = true
        }
    }

    val currentEdited = remember(
        state.extracted,
        nameBn, nameEn, fatherBn, fatherEn, motherBn, motherEn,
        birthRegNo, dob, sex, birthPlaceBn, birthPlaceEn,
        village, post, union, upazila, district
    ) {
        (state.extracted ?: ExtractedBirthCertificate()).copy(
            birthRegNo = birthRegNo.trim(),
            dob = dob.trim(),
            sex = sex.trim(),
            nameBn = nameBn.trim(),
            nameEn = nameEn.trim(),
            fatherBn = fatherBn.trim(),
            fatherEn = fatherEn.trim(),
            motherBn = motherBn.trim(),
            motherEn = motherEn.trim(),
            birthPlaceBn = birthPlaceBn.trim(),
            birthPlaceEn = birthPlaceEn.trim(),
            village = village.trim(),
            post = post.trim(),
            union = union.trim(),
            upazila = upazila.trim(),
            district = district.trim()
        )
    }

    val duplicateMatch = remember(currentEdited, students, settings) {
        if (!currentEdited.hasAnyCoreData) null
        else BirthCertPostProcessor.findDuplicateStudent(currentEdited, students, settings)
    }

    LaunchedEffect(duplicateMatch?.id) {
        val dup = duplicateMatch
        if (dup != null) {
            updateMatchedExisting = true
            if (selectedCls == 0 && dup.cls > 0 && permissions.canAccessClass(dup.cls)) {
                selectedCls = dup.cls
            }
            if (rollText.isBlank() && dup.roll > 0 && selectedCls > 0) {
                rollText = dup.roll.toString()
            }
            if (mobileText.isBlank() && dup.mobile.isNotBlank()) {
                mobileText = dup.mobile
            }
            if (dup.religion in RELIGIONS) {
                selectedReligion = dup.religion
            }
        }
    }

    var pendingReviewGalleryUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    val galleryController = rememberGalleryPickerLauncher(
        maxMultiple = 1,
        allowMultiple = false
    ) { uris ->
        uris.firstOrNull()?.let { picked ->
            pendingReviewGalleryUris = listOf(picked)
        }
    }

    val activeAllowedClasses = remember(settings.customClasses, permissions) {
        permissions.effectiveClasses(activeClassIds(settings))
    }

    val rollInt = fromBn(rollText).filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 9999) ?: 0
    val classRollError = if (surveyFillMode) null else BirthCertPostProcessor.validateClassRollRule(selectedCls, rollInt)
    val canSave = (nameBn.isNotBlank() || nameEn.isNotBlank()) &&
        classRollError == null &&
        !state.scanning &&
        !state.loadingImage &&
        !state.saving

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(enabled = !state.saving) { onDismiss() }

        Surface(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth(0.97f)
                .heightIn(max = 760.dp)
                .imePadding(),
            shape = RoundedCornerShape(16.dp),
            color = SlateBg,
            shadowElevation = 8.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Compact Header
                Surface(
                    color = TealDark,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.QrCodeScanner,
                                contentDescription = "জন্ম নিবন্ধন স্ক্যান",
                                tint = Color.White,
                                modifier = Modifier.padding(6.dp).size(18.dp)
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (surveyFillMode) "জন্ম নিবন্ধন থেকে জরিপ পূরণ" else "জন্ম নিবন্ধন স্ক্যান",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color.White
                            )
                            Text(
                                if (surveyFillMode) "শিশু জরিপ ফর্মের জন্য জন্ম নিবন্ধন স্ক্যান / পেস্ট"
                                else "BDRIS, জমনি ফরম-৩, পুরোনো সনদ ও everify",
                                fontSize = 10.sp,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            enabled = !state.saving,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("birth_cert_close_btn")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                // Compact Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    // Gemini API notice if not configured
                    if (!isGeminiConfigured) {
                        Surface(
                            color = AmberBg,
                            border = BorderStroke(1.dp, AmberBorder),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberNotice, modifier = Modifier.size(16.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "Gemini API Key সেট করা নেই",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = AmberNotice
                                    )
                                    Text(
                                        "ছবি স্ক্যানে API Key দিন বা 'পেস্ট' দিয়ে অফলাইনে নিন।",
                                        fontSize = 10.sp,
                                        color = SlateText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        onDismiss()
                                        onOpenAiSettings()
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                                ) {
                                    Text("সেটিংস", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    // Source actions card
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.85f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Button(
                                    onClick = {
                                        onClearError()
                                        showManualCameraDialog = true
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(9.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("birth_cert_camera_btn")
                                ) {
                                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("ক্যামেরা", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        onClearError()
                                        galleryController.launchPhotoPicker()
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(9.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("birth_cert_gallery_btn")
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("গ্যালারি", fontSize = 11.5.sp, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        onClearError()
                                        val clip = clipboard.getText()?.text.orEmpty()
                                        if (clip.isNotBlank() && pasteTextInput.isBlank()) {
                                            pasteTextInput = clip
                                        }
                                        showPasteTextBox = !showPasteTextBox
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(9.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("birth_cert_paste_btn")
                                ) {
                                    Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("পেস্ট", fontSize = 11.5.sp, maxLines = 1)
                                }
                            }

                            AnimatedVisibility(visible = showPasteTextBox) {
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    OutlinedTextField(
                                        value = pasteTextInput,
                                        onValueChange = { pasteTextInput = it },
                                        label = { Text("everify বা জন্ম নিবন্ধন টেক্সট পেস্ট করুন", fontSize = 11.sp) },
                                        textStyle = LocalTextStyle.current.copy(fontSize = 12.sp),
                                        minLines = 2,
                                        maxLines = 4,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
                                    ) {
                                        TextButton(
                                            onClick = { showPasteTextBox = false },
                                            modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                                        ) {
                                            Text("বন্ধ", fontSize = 11.5.sp)
                                        }
                                        Button(
                                            onClick = {
                                                onParseOfflineText(pasteTextInput)
                                                showPasteTextBox = false
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier.defaultMinSize(minHeight = 40.dp).testTag("birth_cert_parse_text_btn")
                                        ) {
                                            Text("তথ্য আলাদা করুন (০ API)", fontSize = 11.5.sp)
                                        }
                                    }
                                }
                            }

                            if (state.loadingImage) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = TealPrimary)
                                    Spacer(Modifier.width(7.dp))
                                    Text("ছবি প্রস্তুত হচ্ছে...", fontSize = 11.5.sp, color = SlateMuted)
                                }
                            }

                            state.selectedBitmap?.takeIf { !it.isRecycled }?.let { bmp ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(116.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (state.isDarkThemeDetected) Color(0xFF182224) else SlateSurfaceVariant)
                                        .clickable { showFullScreenImage = true }
                                        .testTag("birth_cert_image_preview_box")
                                ) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "নির্বাচিত জন্ম নিবন্ধন সনদ — বড় করে জুম করতে ট্যাপ করুন",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(3.dp)
                                    )
                                    if (state.isDarkThemeDetected || state.autoCleaned || state.isConfirmedAdded) {
                                        Row(
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(6.dp),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (state.isConfirmedAdded) {
                                                Surface(
                                                    color = EmeraldGrade,
                                                    shape = RoundedCornerShape(50)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                                                        Text("যুক্ত", fontSize = 9.5.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                            if (state.isDarkThemeDetected) {
                                                Surface(
                                                    color = Color(0xCC0F172A),
                                                    shape = RoundedCornerShape(50)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                                                        Text("ডার্ক মোড", fontSize = 9.5.sp, color = Color.White)
                                                    }
                                                }
                                            }
                                            if (state.autoCleaned) {
                                                Surface(
                                                    color = TealDark.copy(alpha = 0.88f),
                                                    shape = RoundedCornerShape(50)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                                                        Text("অটো-ক্রপ", fontSize = 9.5.sp, color = Color.White)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Surface(
                                        onClick = { showFullScreenImage = true },
                                        color = Color(0xCC0F172A),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(6.dp)
                                            .size(32.dp)
                                            .testTag("birth_cert_fullscreen_btn")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Rounded.OpenInFull,
                                                contentDescription = "পূর্ণ স্ক্রিনে দেখুন",
                                                tint = Color.White,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    VisionFilterMode.uiModes.forEach { mode ->
                                        val selected = if (mode == VisionFilterMode.ORIGINAL) {
                                            state.filterMode == VisionFilterMode.ORIGINAL
                                        } else {
                                            state.filterMode != VisionFilterMode.ORIGINAL
                                        }
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onSelectFilterMode(mode) },
                                            enabled = !state.scanning && !state.saving,
                                            label = { Text(mode.labelBn, fontSize = 10.5.sp, maxLines = 1) },
                                            colors = appFilterChipColors(),
                                            border = appFilterChipBorder(selected),
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (onApplyQuadEdit != null) {
                                        OutlinedButton(
                                            onClick = { showCropDialog = true },
                                            enabled = !state.scanning && !state.saving,
                                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("birth_cert_crop_btn")
                                        ) {
                                            Icon(Icons.Rounded.CropFree, contentDescription = "ক্রপ ও সোজা", modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("ক্রপ ও সোজা", fontSize = 11.sp, maxLines = 1)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = onRotateImage,
                                        enabled = !state.scanning && !state.saving,
                                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = "ঘোরান", modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("ঘোরান", fontSize = 11.sp, maxLines = 1)
                                    }
                                    if (state.hasOriginalBackup) {
                                        OutlinedButton(
                                            onClick = onRestoreOriginal,
                                            enabled = !state.scanning && !state.saving,
                                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Restore, contentDescription = "আসল ছবি", modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("আসল", fontSize = 11.sp, maxLines = 1)
                                        }
                                    }
                                    var askClearImage by remember { mutableStateOf(false) }
                                    IconButton(
                                        onClick = { askClearImage = true },
                                        enabled = !state.scanning && !state.saving,
                                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "ছবি মুছুন", tint = RoseDanger, modifier = Modifier.size(19.dp))
                                    }
                                    if (askClearImage) {
                                        BiometricDeleteConfirmDialog(
                                            title = "জন্ম নিবন্ধন ছবি মুছবেন?",
                                            description = "সংযুক্ত জন্ম নিবন্ধনের ছবি ও স্ক্যান প্রিভিউ সরিয়ে ফেলা হবে।",
                                            warningDescription = "জন্ম নিবন্ধনের ছবি মুছে ফেলতে ডাবল ফিঙ্গারপ্রিন্ট যাচাই সম্পন্ন করুন।",
                                            confirmButtonTestTag = "birth_cert_confirm_clear_image_btn",
                                            onDismiss = { askClearImage = false },
                                            onConfirmedDelete = onClearImage
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    state.preparedStats?.let { st ->
                                        val kb = (st.byteSize / 1024).coerceAtLeast(1)
                                        Text(
                                            text = "${bn(st.width.toString())}×${bn(st.height.toString())} · ~${bn(kb.toString())} KB · ${st.filterMode.labelBn}",
                                            fontSize = 10.sp,
                                            color = SlateMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    } ?: Spacer(Modifier.weight(1f))
                                    Button(
                                        onClick = { onScanWithAi("") },
                                        enabled = isGeminiConfigured && !state.scanning && !state.saving,
                                        shape = RoundedCornerShape(9.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("birth_cert_scan_btn")
                                    ) {
                                        if (state.scanning) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(15.dp),
                                                strokeWidth = 2.dp,
                                                color = Color.White
                                            )
                                            Spacer(Modifier.width(5.dp))
                                            Text("স্ক্যান হচ্ছে...", fontSize = 11.5.sp)
                                        } else {
                                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text("AI স্ক্যান", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Error banner
                    state.error?.let { err ->
                        Surface(
                            color = RoseBg,
                            border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(18.dp))
                                Text(err, fontSize = 11.5.sp, color = RoseDanger, modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    // Format & verification badges after extraction
                    state.extracted?.let { ext ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (ext.format != BirthCertFormat.UNKNOWN) {
                                Surface(
                                    color = TealSoft,
                                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.3f)),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        ext.format.labelBn,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TealDark,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (ext.isBarcodeVerified) {
                                Surface(
                                    color = com.kgps.result.ui.theme.EmeraldSoft,
                                    border = BorderStroke(1.dp, EmeraldGrade.copy(alpha = 0.4f)),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldGrade, modifier = Modifier.size(13.dp))
                                        Text(
                                            "QR/Barcode যাচাইকৃত",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = EmeraldGrade
                                        )
                                    }
                                }
                            } else if (ext.hasBarcodeMismatch) {
                                Surface(
                                    color = RoseBg,
                                    border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.45f)),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.testTag("birth_cert_barcode_mismatch_badge")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(13.dp))
                                        Text(
                                            "বারকোড অমিল",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = RoseDanger
                                        )
                                    }
                                }
                            }
                        }

                        if (ext.confidenceNotes.isNotEmpty()) {
                            val hasCriticalWarning = ext.hasBarcodeMismatch ||
                                ext.confidenceNotes.any { it.startsWith("সতর্কতা") }
                            Surface(
                                color = if (hasCriticalWarning) RoseBg else AmberBg,
                                border = BorderStroke(1.dp, if (hasCriticalWarning) RoseDanger.copy(alpha = 0.45f) else AmberBorder),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().testTag("birth_cert_notes_banner")
                            ) {
                                Column(
                                    modifier = Modifier.padding(9.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    ext.confidenceNotes.forEach { note ->
                                        val isWarn = note.startsWith("সতর্কতা")
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Icon(
                                                imageVector = if (isWarn) Icons.Rounded.WarningAmber else Icons.Rounded.Info,
                                                contentDescription = null,
                                                tint = if (isWarn) RoseDanger else AmberNotice,
                                                modifier = Modifier.size(15.dp).padding(top = 2.dp)
                                            )
                                            Text(
                                                text = note,
                                                fontSize = 11.sp,
                                                color = if (isWarn) RoseDanger else SlateText,
                                                fontWeight = if (isWarn) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Duplicate match banner
                    duplicateMatch?.let { dup ->
                        Surface(
                            color = TealSoft,
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(Modifier.weight(1f)) {
                                    val dupClsLabel = if (dup.cls <= 0) "অনির্ধারিত শ্রেণি" else "${classNameBn(dup.cls, settings)} শ্রেণি"
                                    val dupRollLabel = if (dup.roll <= 0) "রোল বিহীন" else "রোল ${bn(dup.roll.toString())}"
                                    Text(
                                        "মিলে যাওয়া শিক্ষার্থী: ${dup.name} ($dupClsLabel · $dupRollLabel)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = TealDark
                                    )
                                    Text(
                                        if (surveyFillMode) {
                                            if (updateMatchedExisting) "জরিপ ফর্মে শিক্ষার্থীর সাথে লিঙ্ক হবে"
                                            else "শুধু সনদের তথ্য জরিপ ফর্মে বসবে"
                                        } else {
                                            if (updateMatchedExisting) "সংরক্ষণ করলে বিদ্যমান প্রোফাইলে তথ্য আপডেট হবে"
                                            else "নতুন শিক্ষার্থী হিসেবে আলাদাভাবে যুক্ত হবে"
                                        },
                                        fontSize = 10.5.sp,
                                        color = SlateText
                                    )
                                }
                                Switch(
                                    checked = updateMatchedExisting,
                                    onCheckedChange = { updateMatchedExisting = it }
                                )
                            }
                        }
                    }

                    // গ্রুপ ১: ব্যক্তিগত তথ্য (বাংলা + ঐচ্ছিক ইংরেজি অটো-সেভ)
                    val personalSummary = listOfNotNull(
                        nameBn.takeIf { it.isNotBlank() },
                        birthRegNo.takeIf { it.isNotBlank() }?.let { "নিবন্ধন: ${bn(it.takeLast(6))}" },
                        dob.takeIf { it.isNotBlank() }
                    ).joinToString(" · ").ifBlank { "নাম, অভিভাবক, নিবন্ধন ও জন্মতারিখ" }

                    CompactFormSectionCard(
                        title = "গ্রুপ ১: ব্যক্তিগত তথ্য",
                        summary = personalSummary,
                        badgeText = if (nameBn.isBlank()) "নাম আবশ্যক" else null,
                        badgeColor = AmberNotice,
                        icon = Icons.Rounded.Person,
                        accent = TealPrimary,
                        expanded = bcExpanded["personal"] == true,
                        onToggle = { bcExpanded["personal"] = !(bcExpanded["personal"] == true) },
                        headerTestTag = "birth_cert_section_personal"
                    ) {
                        // শিক্ষাবর্ষ — ব্যক্তিগত তথ্যের একদম উপরে
                        if (!surveyFillMode) {
                            OutlinedTextField(
                                value = academicYear,
                                onValueChange = { academicYear = it.take(4) },
                                label = { Text("শিক্ষাবর্ষ", fontSize = 11.sp, maxLines = 1) },
                                textStyle = LocalTextStyle.current.copy(fontSize = 12.5.sp),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("birth_cert_year_input")
                            )
                        }
                        OutlinedTextField(
                            value = nameBn,
                            onValueChange = { nameBn = it },
                            label = { Text("শিক্ষার্থীর নাম (বাংলা) *", fontSize = 11.sp, maxLines = 1) },
                            textStyle = LocalTextStyle.current.copy(fontSize = 12.5.sp),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("birth_cert_name_bn_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = fatherBn,
                                onValueChange = { fatherBn = it },
                                label = { Text("পিতার নাম", fontSize = 11.sp, maxLines = 1) },
                                textStyle = LocalTextStyle.current.copy(fontSize = 12.5.sp),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = motherBn,
                                onValueChange = { motherBn = it },
                                label = { Text("মাতার নাম", fontSize = 11.sp, maxLines = 1) },
                                textStyle = LocalTextStyle.current.copy(fontSize = 12.5.sp),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        BengaliDateTextField(
                            label = "জন্মতারিখ",
                            value = dob,
                            placeholder = "১৫/০৩/২০১৯",
                            pickerTitle = "জন্মতারিখ নির্বাচন করুন",
                            yearRange = 2000..2030,
                            testTag = "birth_cert_dob_input",
                            calendarButtonTestTag = "birth_cert_dob_calendar_btn",
                            onValueChange = { dob = it }
                        )
                        val brnMiddleSuggestions = remember(students, settings) {
                            StudentProfileHelper.resolveTopBirthRegMiddleSuggestions(
                                students = students,
                                settings = settings,
                                maxSuggestions = 3
                            )
                        }
                        BirthRegNoInputField(
                            value = birthRegNo,
                            dobValue = dob,
                            suggestions = brnMiddleSuggestions,
                            testTag = "birth_cert_brn_input",
                            suggestionTestTagPrefix = "birth_cert_brn_suggestion",
                            onValueChange = { birthRegNo = fromBn(it).filter { ch -> ch.isDigit() }.take(17) },
                            onMissingBirthYear = {
                                android.widget.Toast.makeText(
                                    context,
                                    "আগে জন্মতারিখ বা ৪ অঙ্কের জন্ম সাল লিখুন",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CompactOptionDropdown(
                                label = "লিঙ্গ",
                                valueText = sex.ifBlank { "বাছুন" },
                                options = listOf("", "পুরুষ", "নারী", "অন্যান্য"),
                                isSelected = { it == sex },
                                optionLabel = { it.ifBlank { "অনির্ধারিত" } },
                                onSelect = { sex = it },
                                testTag = "birth_cert_gender_dropdown",
                                modifier = Modifier.weight(1f)
                            )
                            CompactOptionDropdown(
                                label = "ধর্ম",
                                valueText = selectedReligion,
                                options = RELIGIONS,
                                isSelected = { it == selectedReligion },
                                optionLabel = { it },
                                onSelect = { selectedReligion = it },
                                testTag = "birth_cert_religion_dropdown",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = birthPlaceBn,
                            onValueChange = { birthPlaceBn = it },
                            label = { Text("জন্মস্থান", fontSize = 11.sp, maxLines = 1) },
                            textStyle = LocalTextStyle.current.copy(fontSize = 12.5.sp),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = mobileText,
                                onValueChange = { mobileText = fromBn(it).filter { ch -> ch.isDigit() || ch == '+' || ch == '-' }.take(16) },
                                label = { Text("মোবাইল (ঐচ্ছিক)", fontSize = 10.5.sp, maxLines = 1) },
                                placeholder = { Text("01XXXXXXXXX", fontSize = 10.5.sp) },
                                textStyle = LocalTextStyle.current.copy(fontSize = 12.sp),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("birth_cert_mobile_input")
                            )
                            if (!surveyFillMode) {
                                OutlinedTextField(
                                    value = emailText,
                                    onValueChange = { emailText = it },
                                    label = { Text("ইমেইল (ঐচ্ছিক)", fontSize = 10.5.sp, maxLines = 1) },
                                    placeholder = { Text("name@email.com", fontSize = 10.sp) },
                                    textStyle = LocalTextStyle.current.copy(fontSize = 12.sp),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("birth_cert_email_input")
                                )
                            }
                        }
                        if (!surveyFillMode) {
                            Surface(
                                color = if (isSpecialNeeds) TealSoft else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, if (isSpecialNeeds) TealContainer else SlateOutline.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            "বিশেষ চাহিদাসম্পন্ন শিক্ষার্থী (৩৩% পাশ)",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SlateText
                                        )
                                        Text(
                                            "জন্ম নিবন্ধনে থাকে না · প্রয়োজনে ম্যানুয়ালি চালু করুন",
                                            fontSize = 10.sp,
                                            color = SlateMuted
                                        )
                                    }
                                    Switch(
                                        checked = isSpecialNeeds,
                                        onCheckedChange = { isSpecialNeeds = it },
                                        modifier = Modifier.testTag("birth_cert_special_needs_switch")
                                    )
                                }
                            }
                        }

                        // Compact inline collapsible English info (auto-saved)
                        Surface(
                            color = TealSoft.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.28f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clickable { showEnglishFields = !showEnglishFields }
                                        .testTag("birth_cert_english_toggle"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Translate,
                                            contentDescription = null,
                                            tint = TealDark,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            "ইংরেজি তথ্য",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp,
                                            color = TealDark
                                        )
                                        Surface(
                                            color = TealContainer.copy(alpha = 0.7f),
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text(
                                                "অটো-সেভ",
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = TealDark,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    Icon(
                                        if (showEnglishFields) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = if (showEnglishFields) "ইংরেজি তথ্য লুকান" else "ইংরেজি তথ্য দেখুন",
                                        tint = TealDark,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                AnimatedVisibility(visible = showEnglishFields) {
                                    Column(
                                        modifier = Modifier.padding(bottom = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = nameEn,
                                            onValueChange = { nameEn = it },
                                            label = { Text("Name (English)", fontSize = 11.sp, maxLines = 1) },
                                            textStyle = LocalTextStyle.current.copy(fontSize = 12.sp),
                                            singleLine = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("birth_cert_name_en_input")
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = fatherEn,
                                                onValueChange = { fatherEn = it },
                                                label = { Text("Father (EN)", fontSize = 10.5.sp, maxLines = 1) },
                                                textStyle = LocalTextStyle.current.copy(fontSize = 12.sp),
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedTextField(
                                                value = motherEn,
                                                onValueChange = { motherEn = it },
                                                label = { Text("Mother (EN)", fontSize = 10.5.sp, maxLines = 1) },
                                                textStyle = LocalTextStyle.current.copy(fontSize = 12.sp),
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // গ্রুপ ২: শিক্ষা ও শ্রেণি (অথবা শিশু জরিপে যোগাযোগ)
                    val clsSummary = when {
                        surveyFillMode -> mobileText.ifBlank { "ঐচ্ছিক · শ্রেণি জরিপ ফর্মে বসবে" }
                        selectedCls <= 0 -> listOfNotNull("শ্রেণি অনির্ধারিত", mobileText.takeIf { it.isNotBlank() }).joinToString(" · ")
                        else -> listOfNotNull(
                            classNameBn(selectedCls, settings),
                            rollText.takeIf { it.isNotBlank() }?.let { "রোল ${bn(it)}" },
                            mobileText.takeIf { it.isNotBlank() }
                        ).joinToString(" · ")
                    }

                    CompactFormSectionCard(
                        title = if (surveyFillMode) "গ্রুপ ২: যোগাযোগ (শিশু জরিপ)" else "গ্রুপ ২: শিক্ষা ও শ্রেণি",
                        summary = clsSummary,
                        icon = Icons.Rounded.School,
                        accent = IndigoOffice,
                        expanded = bcExpanded["education"] == true,
                        onToggle = { bcExpanded["education"] = !(bcExpanded["education"] == true) },
                        headerTestTag = "birth_cert_section_education"
                    ) {
                        if (!surveyFillMode) {
                            val classChoices = listOf(0) + activeAllowedClasses
                            // শ্রেণি ড্রপডাউন + রোল — অতিরিক্ত সাজেশন রো বাদ দেওয়া হয়েছে
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CompactOptionDropdown(
                                    label = "শ্রেণি",
                                    valueText = if (selectedCls <= 0) "শ্রেণি ছাড়া" else classNameBn(selectedCls, settings),
                                    options = classChoices,
                                    isSelected = { it == selectedCls },
                                    optionLabel = { c -> if (c == 0) "শ্রেণি ছাড়া" else classNameBn(c, settings) },
                                    onSelect = { c ->
                                        selectedCls = c
                                        if (c <= 0) rollText = ""
                                    },
                                    testTag = "birth_cert_class_dropdown",
                                    modifier = Modifier.weight(1.1f)
                                )
                                OutlinedTextField(
                                    value = if (selectedCls <= 0) "" else rollText,
                                    onValueChange = { raw ->
                                        if (selectedCls > 0) {
                                            rollText = fromBn(raw).filter { it.isDigit() }.take(4)
                                        }
                                    },
                                    enabled = selectedCls > 0,
                                    label = {
                                        Text(
                                            if (selectedCls <= 0) "রোল (আগে শ্রেণি দিন)" else "রোল (ফাঁকা=রোলহীন)",
                                            fontSize = 10.5.sp,
                                            maxLines = 1
                                        )
                                    },
                                    placeholder = { Text("—", fontSize = 11.sp) },
                                    textStyle = LocalTextStyle.current.copy(fontSize = 12.sp),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("birth_cert_roll_input")
                                )
                            }

                            // শিক্ষার্থী আইডি (অটো জেনারেট — সেটিংসের কম্বিনেশন অনুযায়ী)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = studentCode,
                                    onValueChange = { next ->
                                        studentCodeManuallyEdited = next.isNotBlank() &&
                                            !StudentIdGenerator.isSameIdIgnoringNumeralSystem(next, expectedAutoCode)
                                        studentCode = next
                                    },
                                    label = {
                                        Text(
                                            if (expectedAutoCode.isNotBlank()) "শিক্ষার্থী আইডি (অটো: $expectedAutoCode)"
                                            else "শিক্ষার্থী আইডি (অটো)",
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    placeholder = {
                                        Text(
                                            if (expectedAutoCode.isNotBlank()) expectedAutoCode
                                            else "শ্রেণি ও রোল দিলে অটো তৈরি হবে",
                                            fontSize = 10.5.sp
                                        )
                                    },
                                    singleLine = true,
                                    textStyle = LocalTextStyle.current.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("birth_cert_student_code_input")
                                )
                                if (expectedAutoCode.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            studentCodeManuallyEdited = false
                                            lastAutoCode = expectedAutoCode
                                            studentCode = expectedAutoCode
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("birth_cert_student_code_auto_btn")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Refresh,
                                            contentDescription = "অটো আইডি বসান",
                                            tint = TealPrimary
                                        )
                                    }
                                }
                            }
                        }

                        if (!surveyFillMode) {
                            val preId = remember(settings.customClasses) { prePrimaryClassIdFor(settings.customClasses) }
                            if (selectedCls == preId) {
                                val tierOpts = remember { listOf<PrePrimaryAgeTier?>(null) + PrePrimaryAgeTier.entries }
                                CompactOptionDropdown(
                                    label = "প্রাক-প্রাথমিক বয়স স্তর (হাজিরা ও রিটার্ন)",
                                    valueText = selectedPreTier?.labelBn ?: "বয়স অনুযায়ী স্বয়ংক্রিয়",
                                    options = tierOpts,
                                    isSelected = { it == selectedPreTier },
                                    optionLabel = { it?.labelBn ?: "বয়স অনুযায়ী স্বয়ংক্রিয়" },
                                    onSelect = { selectedPreTier = it },
                                    testTag = "birth_cert_pre_tier_dropdown"
                                )
                            }

                            val promoOptions = remember {
                                listOf(
                                    PROMO_STATUS_NEW to "নতুন",
                                    PROMO_STATUS_PROMOTED to "উত্তীর্ণ",
                                    PROMO_STATUS_REPEATER to "রিপিটার"
                                )
                            }
                            CompactSwipeChoiceStrip(
                                label = "অবস্থা:",
                                options = promoOptions,
                                isSelected = { it.first == promoStatus },
                                optionLabel = { it.second },
                                onSelect = { (code, _) ->
                                    promoStatus = if (promoStatus == code) "" else code
                                },
                                optionTestTag = { (code, _) -> "birth_cert_promo_${code.lowercase()}_chip" }
                            )

                            BengaliDateTextField(
                                label = "ভর্তির তারিখ",
                                value = admissionDate,
                                placeholder = "০২/১২/২০২৬",
                                pickerTitle = "ভর্তির তারিখ নির্বাচন করুন",
                                yearRange = 2015..2035,
                                testTag = "birth_cert_admission_date_input",
                                calendarButtonTestTag = "birth_cert_admission_date_calendar_btn",
                                onValueChange = { admissionDate = it }
                            )
                        }
                    }

                    // গ্রুপ ৩: ঠিকানা (ডিফল্ট বন্ধ; সনদে ঠিকানা থাকলে অটো-খুলবে + ডেটাবেস সাজেশন ড্রপডাউন)
                    val addressSuggestions = remember(students) { buildAddressSuggestions(students) }
                    val addressSummary = listOf(village, post, union, upazila, district)
                        .filter { it.isNotBlank() }
                        .joinToString(", ")
                        .ifBlank { "গ্রাম, ডাকঘর, ইউনিয়ন, উপজেলা ও জেলা (ঐচ্ছিক)" }

                    CompactFormSectionCard(
                        title = "গ্রুপ ৩: ঠিকানা",
                        summary = addressSummary,
                        icon = Icons.Rounded.Home,
                        accent = EmeraldGrade,
                        expanded = bcExpanded["address"] == true,
                        onToggle = { bcExpanded["address"] = !(bcExpanded["address"] == true) },
                        headerTestTag = "birth_cert_section_address"
                    ) {
                        if (addressSuggestions.presets.isNotEmpty()) {
                            SavedAddressPresetDropdown(
                                presets = addressSuggestions.presets,
                                testTag = "birth_cert_address_preset_dropdown",
                                onSelectPreset = { p ->
                                    village = p.village.ifBlank { village }
                                    post = p.post.ifBlank { post }
                                    union = p.union.ifBlank { union }
                                    upazila = p.upazila.ifBlank { upazila }
                                    district = p.district.ifBlank { district }
                                }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AddressSuggestionTextField(
                                label = "গ্রাম / মহল্লা",
                                value = village,
                                suggestions = addressSuggestions.villages,
                                testTag = "birth_cert_village_input",
                                onValueChange = { village = it },
                                modifier = Modifier.weight(1f)
                            )
                            AddressSuggestionTextField(
                                label = "ডাকঘর",
                                value = post,
                                suggestions = addressSuggestions.posts,
                                testTag = "birth_cert_post_input",
                                onValueChange = { post = it },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AddressSuggestionTextField(
                                label = "ইউনিয়ন / পৌরসভা",
                                value = union,
                                suggestions = addressSuggestions.unions,
                                testTag = "birth_cert_union_input",
                                onValueChange = { union = it },
                                modifier = Modifier.weight(1f)
                            )
                            AddressSuggestionTextField(
                                label = "উপজেলা / থানা",
                                value = upazila,
                                suggestions = addressSuggestions.upazilas,
                                testTag = "birth_cert_upazila_input",
                                onValueChange = { upazila = it },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        AddressSuggestionTextField(
                            label = "জেলা",
                            value = district,
                            suggestions = addressSuggestions.districts,
                            testTag = "birth_cert_district_input",
                            onValueChange = { district = it },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                HorizontalDivider(color = SlateOutline.copy(alpha = 0.7f))

                // Compact Footer action bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !state.saving,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("বাতিল", fontSize = 12.5.sp)
                    }
                    Button(
                        onClick = {
                            if (surveyFillMode && onApplyToSurvey != null) {
                                onApplyToSurvey(
                                    currentEdited,
                                    selectedReligion,
                                    mobileText,
                                    if (updateMatchedExisting) duplicateMatch else null
                                )
                            } else {
                                onSaveStudent(
                                    currentEdited,
                                    selectedCls,
                                    rollInt,
                                    selectedReligion,
                                    mobileText,
                                    if (updateMatchedExisting) duplicateMatch?.id else null,
                                    BirthCertManualExtras(
                                        email = emailText.trim(),
                                        isSpecialNeeds = isSpecialNeeds,
                                        prePrimaryTier = selectedPreTier,
                                        promoStatus = promoStatus,
                                        admissionDate = admissionDate.trim(),
                                        academicYear = academicYear.trim(),
                                        studentCode = studentCode.trim()
                                    )
                                )
                            }
                        },
                        enabled = canSave,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("birth_cert_save_btn")
                    ) {
                        if (state.saving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(Modifier.width(5.dp))
                            Text("সংরক্ষণ হচ্ছে...", fontSize = 12.5.sp)
                        } else {
                            Icon(
                                if (surveyFillMode) Icons.Rounded.CheckCircle else Icons.Rounded.Save,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                when {
                                    surveyFillMode -> "জরিপ ফর্মে বসান"
                                    duplicateMatch != null && updateMatchedExisting -> "আপডেট করুন"
                                    else -> "শিক্ষার্থী যোগ করুন"
                                },
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    val previewBitmap = state.selectedBitmap?.takeIf { !it.isRecycled }
    if (showFullScreenImage && previewBitmap != null) {
        BirthCertFullScreenZoomDialog(
            bitmap = previewBitmap,
            onDismiss = { showFullScreenImage = false }
        )
    }

    if (pendingReviewGalleryUris.isNotEmpty()) {
        PreAddImageReviewDialog(
            uris = pendingReviewGalleryUris,
            maxSelectable = 1,
            onConfirmAdd = { chosenUris ->
                pendingReviewGalleryUris = emptyList()
                chosenUris.firstOrNull()?.let(onPickImageUri)
            },
            onDismiss = { pendingReviewGalleryUris = emptyList() }
        )
    }

    if (showManualCameraDialog) {
        BatchDocumentCameraDialog(
            maxPhotos = 1,
            initialMode = CameraCaptureMode.SINGLE,
            onPhotosCaptured = { capturedUris ->
                showManualCameraDialog = false
                capturedUris.firstOrNull()?.let { onPickImageUri(it) }
            },
            onDismiss = { showManualCameraDialog = false }
        )
    }

    val initialCropBitmap = if (state.needsInitialGalleryCrop && !state.loadingImage) {
        state.originalCropBitmap?.takeIf { !it.isRecycled }
            ?: state.cropSourceBitmap?.takeIf { !it.isRecycled }
            ?: state.selectedBitmap?.takeIf { !it.isRecycled }
    } else null
    val applyInitialQuad = onApplyInitialQuadEdit ?: onApplyQuadEdit
    if (state.needsInitialGalleryCrop && initialCropBitmap != null && applyInitialQuad != null) {
        androidx.compose.runtime.key(initialCropBitmap) {
            ImageCropDialog(
                bitmap = initialCropBitmap,
                canRestoreOriginal = false,
                initialFilterMode = state.filterMode,
                autoDetectOnOpen = true,
                titleOverride = "ছবি ক্রপ ও সোজা (৪-কোণা মিলিয়ে নিন)",
                onRotate90 = onRotateImage,
                onRestoreOriginal = {
                    onRestoreOriginal()
                    onDismissInitialCrop()
                },
                onApplyQuadEdit = { rot90, deg, quad, nextMode ->
                    applyInitialQuad(rot90, deg, quad, nextMode)
                    showCropDialog = false
                },
                onDismiss = onDismissInitialCrop
            )
        }
    } else {
        val cropTargetBitmap = state.cropSourceBitmap?.takeIf { !it.isRecycled }
            ?: state.selectedBitmap?.takeIf { !it.isRecycled }
        val applyQuad = onApplyQuadEdit
        if (showCropDialog && cropTargetBitmap != null && applyQuad != null) {
            androidx.compose.runtime.key(cropTargetBitmap) {
                ImageCropDialog(
                    bitmap = cropTargetBitmap,
                    canRestoreOriginal = state.hasOriginalBackup,
                    initialFilterMode = state.filterMode,
                    onRotate90 = onRotateImage,
                    onRestoreOriginal = {
                        onRestoreOriginal()
                        showCropDialog = false
                    },
                    onApplyQuadEdit = { rot90, deg, quad, nextMode ->
                        applyQuad(rot90, deg, quad, nextMode)
                        showCropDialog = false
                    },
                    onDismiss = { showCropDialog = false }
                )
            }
        }
    }
}

@Composable
internal fun BirthCertFullScreenZoomDialog(
    bitmap: Bitmap,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler { onDismiss() }

        Surface(
            color = Color.Black,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(Modifier.fillMaxSize()) {
                if (!bitmap.isRecycled) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "জন্ম নিবন্ধন সনদের পূর্ণ স্ক্রিন ছবি",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (scale > 1.25f) {
                                            scale = 1f
                                            offset = Offset.Zero
                                        } else {
                                            scale = 2.5f
                                        }
                                    }
                                )
                            }
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val nextScale = (scale * zoom).coerceIn(1f, 6f)
                                    scale = nextScale
                                    offset = if (nextScale <= 1.02f) Offset.Zero else offset + pan
                                }
                            }
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y
                            )
                    )
                }

                // Top overlay bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(Color.Black.copy(alpha = 0.62f))
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "সনদ জুম (${bn((scale * 100).toInt().toString())}%)",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "দুই আঙুলে বা ডাবল-ট্যাপ করে জুম ও ড্র্যাগ করুন",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 10.5.sp
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("birth_cert_zoom_close_btn")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = Color.White)
                    }
                }

                // Bottom zoom controls pill
                Surface(
                    color = Color.Black.copy(alpha = 0.68f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = {
                                val next = (scale - 0.5f).coerceAtLeast(1f)
                                scale = next
                                if (next <= 1.02f) offset = Offset.Zero
                            },
                            enabled = scale > 1.02f,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ZoomOut,
                                contentDescription = "জুম কমান",
                                tint = if (scale > 1.02f) Color.White else Color.White.copy(alpha = 0.35f)
                            )
                        }
                        if (scale > 1.05f) {
                            TextButton(
                                onClick = {
                                    scale = 1f
                                    offset = Offset.Zero
                                },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("রিসেট", color = Color.White, fontSize = 12.sp)
                            }
                        }
                        IconButton(
                            onClick = {
                                scale = (scale + 0.5f).coerceAtMost(6f)
                            },
                            enabled = scale < 5.95f,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ZoomIn,
                                contentDescription = "জুম বাড়ান",
                                tint = if (scale < 5.95f) Color.White else Color.White.copy(alpha = 0.35f)
                            )
                        }
                    }
                }
            }
        }
    }
}
