package com.kgps.result.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContactPhone
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kgps.result.DEFAULT_DISTRICT
import com.kgps.result.DEFAULT_UPAZILA
import com.kgps.result.PrePrimaryAgeTier
import com.kgps.result.RELIGIONS
import com.kgps.result.ResultRulesEngine
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.StudentAuditHelper
import com.kgps.result.StudentGender
import com.kgps.result.StudentIdGenerator
import com.kgps.result.StudentIdPrefsStore
import com.kgps.result.StudentProfileHelper
import com.kgps.result.TeacherRemarkEngine
import com.kgps.result.X_KEY_ACADEMIC_YEAR
import com.kgps.result.X_KEY_ADMISSION_DATE
import com.kgps.result.X_KEY_SPECIAL_NEEDS
import com.kgps.result.X_KEY_STUDENT_CODE
import com.kgps.result.absKey
import com.kgps.result.activeClassIds
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.classShortBn
import com.kgps.result.cloud.StudentSyncMeta
import com.kgps.result.cloud.TeacherPermissions
import com.kgps.result.fmt
import com.kgps.result.fmtEn
import com.kgps.result.fmtExactEn
import com.kgps.result.fromBn
import com.kgps.result.gradeLabelBn
import com.kgps.result.gradeOf
import com.kgps.result.hasSub
import com.kgps.result.hasTerm
import com.kgps.result.isAbsentXKey
import com.kgps.result.isCompAbsent
import com.kgps.result.isSpecialNeeds
import com.kgps.result.isPromoOrInternalXKey
import com.kgps.result.isStudentProfileXKey
import com.kgps.result.isSubFullyAbsent
import com.kgps.result.isSystemAuditXKey
import com.kgps.result.mk
import com.kgps.result.parseMarkNumberOrNull
import com.kgps.result.prePrimaryClassIdFor
import com.kgps.result.roundMark
import com.kgps.result.subs
import com.kgps.result.termNameBn
import com.kgps.result.total
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.mutableStateMapOf
import com.kgps.result.CustomFieldDef
import com.kgps.result.PROMO_STATUS_NEW
import com.kgps.result.PROMO_STATUS_PROMOTED
import com.kgps.result.PROMO_STATUS_REPEATER
import com.kgps.result.X_KEY_PROMO_STATUS
import com.kgps.result.PROMO_STATUS_TRANSFERRED
import com.kgps.result.PROMO_STATUS_HOLD
import com.kgps.result.ui.components.AddressSuggestionTextField
import com.kgps.result.ui.components.BengaliDateTextField
import com.kgps.result.ui.components.BirthRegNoInputField
import com.kgps.result.ui.components.BiometricDeleteConfirmDialog
import com.kgps.result.ui.components.CompactFormSectionCard
import com.kgps.result.ui.components.CompactOptionDropdown
import com.kgps.result.ui.components.CompactSwipeChoiceStrip
import com.kgps.result.ui.components.InlineTeacherRemarkSection
import com.kgps.result.ui.components.SavedAddressPresetDropdown
import com.kgps.result.ui.components.StudentPhotoAvatar
import com.kgps.result.ui.components.StudentPhotoManagerDialog
import com.kgps.result.ui.components.TreeBranchItem
import com.kgps.result.ui.components.TreeGroupCard
import com.kgps.result.ui.components.buildAddressSuggestions
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import com.kgps.result.ui.theme.appFilterChipBorder
import com.kgps.result.ui.theme.appFilterChipColors
import com.kgps.result.withCompAbsent
import com.kgps.result.withSpecialNeeds

@Composable
fun StudentEditorScreen(
    initialStudent: Student,
    settings: Settings,
    permissions: TeacherPermissions,
    syncMeta: StudentSyncMeta? = null,
    draftingRemarkTerm: Int?,
    isGeminiConfigured: Boolean,
    isNewStudent: Boolean = false,
    allStudents: List<Student> = emptyList(),
    readOnlyLockBannerYear: String? = null,
    onRequestUnlock: (() -> Unit)? = null,
    onAddCustomField: (String) -> Boolean,
    onUpsertStudent: (Student) -> Unit,
    onDeleteStudent: (String) -> Unit,
    onBack: () -> Unit,
    onPreview: (Student) -> Unit,
    onPdf: (Student) -> Unit,
    onEmailPdf: (Student) -> Unit = {},
    onDraftRemark: (Student, Int, (String) -> Unit) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    remember(context) { StudentIdPrefsStore.load(context) }
    val idConfig by StudentIdPrefsStore.configFlow.collectAsStateWithLifecycle()
    val preIdForAuto = remember(settings.customClasses) { prePrimaryClassIdFor(settings.customClasses) }

    val prefillInit = remember(initialStudent.id, permissions.canEditAttendance, isNewStudent) {
        val initX = initialStudent.x.toMutableMap()
        if (isNewStudent) {
            if (initX[X_KEY_ADMISSION_DATE].isNullOrBlank()) {
                initX[X_KEY_ADMISSION_DATE] = StudentProfileHelper.todayDateBn()
            }
            if (initX[X_KEY_ACADEMIC_YEAR].isNullOrBlank() && settings.year.isNotBlank()) {
                initX[X_KEY_ACADEMIC_YEAR] = settings.year
            }
        }
        val base = initialStudent.copy(
            upazila = initialStudent.upazila.ifBlank { DEFAULT_UPAZILA },
            district = initialStudent.district.ifBlank { DEFAULT_DISTRICT },
            x = initX
        )
        if (!permissions.canEditAttendance) {
            Triple(base, emptyMap<Int, String>(), setOf(1, 2, 3))
        } else {
            val nextX = base.x.toMutableMap()
            val autoMap = mutableMapOf<Int, String>()
            val locked = mutableSetOf<Int>()
            (1..3).forEach { t ->
                val remKey = "REM_$t"
                val curRem = nextX[remKey]?.trim().orEmpty()
                val autoRem = TeacherRemarkEngine.autoPrefillIfApplicable(
                    student = base,
                    term = t,
                    rules = settings.resultRules,
                    settings = settings
                )
                if (curRem.isEmpty() && autoRem != null) {
                    nextX[remKey] = autoRem
                    autoMap[t] = autoRem
                } else if (autoRem != null && curRem == autoRem) {
                    autoMap[t] = autoRem
                } else if (curRem.isNotEmpty()) {
                    locked.add(t)
                }
            }
            Triple(base.copy(x = nextX), autoMap.toMap(), locked.toSet())
        }
    }
    var s by remember(initialStudent.id) { mutableStateOf(prefillInit.first) }
    var autoManagedRemarks by remember(initialStudent.id) { mutableStateOf(prefillInit.second) }
    var manuallyLockedTerms by remember(initialStudent.id) { mutableStateOf(prefillInit.third) }
    val cur by rememberUpdatedState(s)
    val deleted = remember { booleanArrayOf(false) }
    val defaultTab = remember(permissions, isNewStudent) {
        when {
            isNewStudent -> 0
            permissions.canManageStudents -> 0
            permissions.allSubjects || permissions.effectiveSubjects().isNotEmpty() || permissions.canViewOtherSubjects -> 1
            permissions.canEditAttendance -> 2
            else -> 0
        }
    }
    var tab by remember(initialStudent.id) { mutableStateOf(defaultTab) }
    var askDelete by remember { mutableStateOf(false) }
    var showPhotoDialog by remember(initialStudent.id) { mutableStateOf(false) }

    val canEditAnything = permissions.canManageStudents ||
        permissions.canEditAttendance ||
        permissions.allSubjects ||
        permissions.effectiveSubjects().isNotEmpty()

    // Survey-style collapsible section states (Group 1 open; Group 2 open for new students too for quick class/roll entry)
    val infoExpanded = remember(initialStudent.id, isNewStudent) {
        mutableStateMapOf(
            "personal" to true,
            "education" to isNewStudent,
            "address" to false,
            "custom" to false
        )
    }
    var expandedTerm by remember { mutableStateOf<Int?>(null) }
    var expandedSubKey by remember { mutableStateOf<String?>(null) }
    var expandedTraitsTerm by remember { mutableStateOf<Int?>(null) }

    val currentAcademicYear = StudentProfileHelper.resolveAcademicYear(s, settings)
    val initialAutoCode = remember(initialStudent.id, idConfig, preIdForAuto) {
        StudentIdGenerator.format(
            yearRaw = StudentProfileHelper.resolveAcademicYear(prefillInit.first, settings),
            cls = prefillInit.first.cls,
            roll = prefillInit.first.roll,
            config = idConfig,
            prePrimaryClassId = preIdForAuto
        )
    }
    var lastAutoCode by remember(initialStudent.id) { mutableStateOf(initialAutoCode) }
    var studentCodeManuallyEdited by remember(initialStudent.id) {
        val existingCode = StudentProfileHelper.resolveStudentCode(prefillInit.first)
        mutableStateOf(
            existingCode.isNotBlank() &&
                initialAutoCode.isNotBlank() &&
                !StudentIdGenerator.isSameIdIgnoringNumeralSystem(existingCode, initialAutoCode)
        )
    }

    LaunchedEffect(currentAcademicYear, s.cls, s.roll, idConfig, preIdForAuto) {
        if (!permissions.canManageStudents) return@LaunchedEffect
        val generated = StudentIdGenerator.format(
            yearRaw = currentAcademicYear,
            cls = s.cls,
            roll = s.roll,
            config = idConfig,
            prePrimaryClassId = preIdForAuto
        )
        val curCode = StudentProfileHelper.resolveStudentCode(s)
        val canAutoUpdate = !studentCodeManuallyEdited && (
            curCode.isBlank() ||
                StudentIdGenerator.isSameIdIgnoringNumeralSystem(curCode, lastAutoCode)
            )
        if (canAutoUpdate && generated != curCode) {
            if (isNewStudent || curCode.isBlank()) {
                s = StudentProfileHelper.withStudentCode(s, generated)
            }
        }
        lastAutoCode = generated
    }

    LaunchedEffect(s.m, s.x, permissions.canEditAttendance, manuallyLockedTerms, settings.resultRules) {
        if (!permissions.canEditAttendance) return@LaunchedEffect
        var updatedX: MutableMap<String, String>? = null
        var updatedAuto: MutableMap<Int, String>? = null
        (1..3).forEach { t ->
            if (t !in manuallyLockedTerms) {
                val remKey = "REM_$t"
                val curRem = (updatedX ?: s.x)[remKey]?.trim().orEmpty()
                val lastAuto = (updatedAuto ?: autoManagedRemarks)[t]
                if (curRem.isEmpty() || (lastAuto != null && curRem == lastAuto)) {
                    val nextAuto = TeacherRemarkEngine.autoPrefillIfApplicable(
                        student = s,
                        term = t,
                        rules = settings.resultRules,
                        settings = settings
                    )
                    if (nextAuto != null && nextAuto != curRem) {
                        val xm = updatedX ?: s.x.toMutableMap().also { updatedX = it }
                        xm[remKey] = nextAuto
                        val am = updatedAuto ?: autoManagedRemarks.toMutableMap().also { updatedAuto = it }
                        am[t] = nextAuto
                    }
                }
            }
        }
        updatedX?.let { s = s.copy(x = it) }
        updatedAuto?.let { autoManagedRemarks = it }
    }

    DisposableEffect(initialStudent.id) {
        onDispose {
            if (!deleted[0] && canEditAnything && cur.name.isNotBlank() && cur != initialStudent) {
                onUpsertStudent(cur)
            }
        }
    }
    BackHandler {
        if (isNewStudent && cur.name.isBlank()) deleted[0] = true
        onBack()
    }

    fun setX(k: String, v: String) {
        s = s.copy(x = if (v.isBlank()) s.x - k else s.x + (k to v))
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        // Editor Header Bar with explicit Save CTA
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp).testTag("editor_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "ফিরে যান")
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        s.name.ifBlank { "নতুন শিক্ষার্থী" },
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val editorSub = buildString {
                        append(if (s.cls <= 0) "শ্রেণি অনির্ধারিত" else "${classNameBn(s.cls, settings)} শ্রেণি")
                        append(" · ")
                        append(if (s.roll <= 0) "রোল বিহীন" else "রোল ${bn(s.roll.toString())}")
                    }
                    Text(
                        editorSub,
                        fontSize = 11.sp,
                        color = SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (canEditAnything) {
                    IconButton(
                        onClick = {
                            if (s.name.isNotBlank()) {
                                onUpsertStudent(s)
                                onShowMessage("${s.name} সংরক্ষিত হয়েছে")
                                onBack()
                            } else {
                                onShowMessage("প্রথমে শিক্ষার্থীর নাম লিখুন")
                            }
                        },
                        modifier = Modifier.size(48.dp).testTag("editor_save_btn")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = "সংরক্ষণ করুন", tint = EmeraldGrade)
                    }
                }
                if (permissions.canExportPdf && !isNewStudent) {
                    IconButton(
                        onClick = {
                            if (s.name.isNotBlank()) {
                                if (canEditAnything && s != initialStudent) onUpsertStudent(s)
                                onPreview(s)
                            } else {
                                onShowMessage("প্রথমে শিক্ষার্থীর নাম লিখুন")
                            }
                        },
                        modifier = Modifier.size(48.dp).testTag("editor_preview_btn")
                    ) {
                        Icon(Icons.Rounded.Visibility, contentDescription = "প্রিভিউ দেখুন", tint = TealPrimary)
                    }
                    IconButton(
                        onClick = {
                            if (s.name.isNotBlank()) {
                                if (canEditAnything && s != initialStudent) onUpsertStudent(s)
                                onEmailPdf(s)
                            } else {
                                onShowMessage("প্রথমে শিক্ষার্থীর নাম লিখুন")
                            }
                        },
                        modifier = Modifier.size(48.dp).testTag("editor_email_pdf_btn")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "PDF শেয়ার / ইমেইল করুন", tint = TealPrimary)
                    }
                    IconButton(
                        onClick = {
                            if (s.name.isNotBlank()) {
                                if (canEditAnything && s != initialStudent) onUpsertStudent(s)
                                onPdf(s)
                            } else {
                                onShowMessage("প্রথমে শিক্ষার্থীর নাম লিখুন")
                            }
                        },
                        modifier = Modifier.size(48.dp).testTag("editor_pdf_btn")
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = "PDF তৈরি করুন", tint = TealPrimary)
                    }
                }
                if (permissions.canManageStudents && !isNewStudent) {
                    IconButton(
                        onClick = { askDelete = true },
                        modifier = Modifier.size(48.dp).testTag("editor_delete_btn")
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = "শিক্ষার্থী মুছুন", tint = RoseDanger)
                    }
                }
            }
        }

        if (!readOnlyLockBannerYear.isNullOrBlank()) {
            Surface(
                color = AmberBg,
                border = BorderStroke(1.dp, AmberBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_archived_lock_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "লক করা শিক্ষাবর্ষ",
                        tint = AmberNotice,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${bn(readOnlyLockBannerYear)} শিক্ষাবর্ষ লকড (শুধু পঠনযোগ্য)",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AmberNotice,
                        modifier = Modifier.weight(1f)
                    )
                    if (onRequestUnlock != null) {
                        TextButton(
                            onClick = onRequestUnlock,
                            modifier = Modifier.testTag("editor_unlock_year_btn")
                        ) {
                            Text("আনলক করুন", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (!isNewStudent) {
            TabRow(selectedTabIndex = tab) {
                listOf("তথ্য", "নম্বর", "উপস্থিতি ও গুণাবলি").forEachIndexed { i, title ->
                    Tab(
                        selected = tab == i,
                        onClick = { tab = i },
                        modifier = Modifier.testTag("editor_tab_$i"),
                        text = { Text(title, maxLines = 1, fontSize = 13.sp) }
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (tab) {
                    0 -> {
                        val canEditProfile = permissions.canManageStudents
                        if (!canEditProfile) {
                            ReadOnlyPermissionBanner("শিক্ষার্থীর ব্যক্তিগত তথ্য ও ঠিকানা সম্পাদনার অনুমতি আপনার নেই (শুধুমাত্র দেখার জন্য)।")
                        }

                        val currentDob = StudentProfileHelper.resolveDob(s, settings)
                        val ageInfo = remember(currentDob, settings.year) {
                            val baseDate = StudentProfileHelper.resolveEffectiveAgeBaseDate(settings)
                            if (currentDob.isBlank()) null else StudentProfileHelper.calculateStudentAge(currentDob, baseDate)
                        }
                        val currentGender = StudentProfileHelper.resolveGender(s, settings)
                        val fatherValue = StudentProfileHelper.resolveFatherName(s, settings)
                        val motherValue = StudentProfileHelper.resolveMotherName(s, settings)
                        val birthRegValue = StudentProfileHelper.resolveBirthRegNo(s, settings)
                        val brnMiddleSuggestions = remember(allStudents, settings, initialStudent.id, isNewStudent) {
                            StudentProfileHelper.resolveTopBirthRegMiddleSuggestions(
                                students = allStudents,
                                settings = settings,
                                excludeStudentId = if (isNewStudent) null else initialStudent.id,
                                maxSuggestions = 3
                            )
                        }
                        val emailValue = StudentProfileHelper.resolveEmail(s, settings)

                        val personalSummary = buildList {
                            if (currentAcademicYear.isNotBlank()) add(bn(currentAcademicYear))
                            if (s.name.isNotBlank()) add(s.name.trim())
                            ageInfo?.let { add("${bn(it.years.toString())} বছর") }
                            if (fatherValue.isNotBlank()) add("পিতা: $fatherValue")
                        }.joinToString(" • ")

                        // গ্রুপ ১: ব্যক্তিগত তথ্য (জরিপ ফর্ম স্টাইল)
                        CompactFormSectionCard(
                            title = "গ্রুপ ১: ব্যক্তিগত তথ্য",
                            summary = personalSummary,
                            badgeText = currentGender?.labelBn,
                            badgeColor = TealPrimary,
                            icon = Icons.Rounded.Person,
                            accent = TealPrimary,
                            expanded = infoExpanded["personal"] == true,
                            headerTestTag = "editor_group_identity",
                            onToggle = { infoExpanded["personal"] = !(infoExpanded["personal"] == true) }
                        ) {
                            // শিক্ষাবর্ষ — ব্যক্তিগত তথ্যের একদম উপরে
                            EditorTextField(
                                label = "শিক্ষাবর্ষ",
                                value = currentAcademicYear,
                                number = true,
                                enabled = canEditProfile,
                                testTag = "editor_academic_year_input"
                            ) { nextYear ->
                                s = StudentProfileHelper.withAcademicYear(s, nextYear.take(4))
                            }

                            // Compact Photo + Name Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StudentPhotoAvatar(
                                    studentId = s.id,
                                    studentName = s.name,
                                    width = 48.dp,
                                    height = 60.dp,
                                    cornerRadius = 10.dp,
                                    onClick = { showPhotoDialog = true },
                                    modifier = Modifier.testTag("editor_student_photo_avatar")
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    EditorTextField("শিক্ষার্থীর নাম *", s.name, enabled = canEditProfile) {
                                        s = s.copy(name = it)
                                    }
                                    if (canEditProfile) {
                                        Text(
                                            text = "ছবি যুক্ত/বদলাতে বাম পাশের ফটোতে ট্যাপ করুন",
                                            fontSize = 10.sp,
                                            color = SlateMuted,
                                            modifier = Modifier.clickable { showPhotoDialog = true }
                                        )
                                    }
                                }
                            }

                            // ধর্ম ও লিঙ্গ — ২ কলাম কমপ্যাক্ট ড্রপডাউন
                            val genderOptions = remember { listOf<StudentGender?>(null) + StudentGender.entries }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CompactOptionDropdown(
                                    label = "ধর্ম",
                                    valueText = s.religion.ifBlank { RELIGIONS.first() },
                                    options = RELIGIONS,
                                    isSelected = { it == s.religion },
                                    optionLabel = { it },
                                    enabled = canEditProfile,
                                    onSelect = { s = s.copy(religion = it) },
                                    testTag = "editor_religion_dropdown",
                                    modifier = Modifier.weight(1f)
                                )
                                CompactOptionDropdown(
                                    label = "লিঙ্গ",
                                    valueText = currentGender?.labelBn ?: "বাছুন",
                                    options = genderOptions,
                                    isSelected = { it == currentGender },
                                    optionLabel = { it?.labelBn ?: "অনির্ধারিত" },
                                    enabled = canEditProfile,
                                    onSelect = { g -> s = StudentProfileHelper.withGender(s, g) },
                                    testTag = "editor_gender_dropdown",
                                    optionTestTag = { g -> "editor_gender_${g?.name?.lowercase() ?: "none"}" },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // পিতা ও মাতা — ২ কলাম
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(Modifier.weight(1f)) {
                                    EditorTextField("পিতার নাম", s.guardian, enabled = canEditProfile) {
                                        s = s.copy(guardian = it)
                                    }
                                }
                                Box(Modifier.weight(1f)) {
                                    EditorTextField("মাতার নাম", motherValue, enabled = canEditProfile) {
                                        s = StudentProfileHelper.withMotherName(s, settings, it)
                                    }
                                }
                            }

                            // জন্মতারিখ ও স্বয়ংক্রিয় বয়স — ২ কলাম (নিবন্ধনের উপরে, যাতে জন্ম সাল অটো ঠিক থাকে)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(Modifier.weight(1.32f)) {
                                    BengaliDateTextField(
                                        label = "জন্মতারিখ",
                                        value = currentDob,
                                        enabled = canEditProfile,
                                        pickerTitle = "জন্মতারিখ নির্বাচন করুন",
                                        yearRange = 2000..2030,
                                        testTag = "editor_dob_input",
                                        calendarButtonTestTag = "editor_dob_calendar_btn",
                                        onValueChange = { s = StudentProfileHelper.withDob(s, settings, it) }
                                    )
                                }
                                Surface(
                                    color = if (ageInfo != null) TealSoft else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    border = BorderStroke(1.dp, if (ageInfo != null) TealContainer else SlateOutline.copy(alpha = 0.55f)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(0.75f)
                                        .heightIn(min = 52.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text("বয়স (অটো)", fontSize = 9.5.sp, color = SlateMuted)
                                        Text(
                                            text = ageInfo?.compactPlusBn ?: "—",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (ageInfo != null) TealDark else SlateMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            // জন্ম নিবন্ধন নম্বর — মেইন ফিল্ড (সাল ঠিক রেখে শীর্ষ ৩ মিডল কোড সাজেশনসহ)
                            BirthRegNoInputField(
                                value = birthRegValue,
                                dobValue = currentDob,
                                suggestions = brnMiddleSuggestions,
                                enabled = canEditProfile,
                                testTag = "editor_brn_input",
                                suggestionTestTagPrefix = "editor_brn_suggestion",
                                onValueChange = { raw ->
                                    s = StudentProfileHelper.withBirthRegNo(s, settings, raw)
                                },
                                onMissingBirthYear = {
                                    onShowMessage("আগে জন্মতারিখ বা ৪ অঙ্কের জন্ম সাল লিখুন")
                                }
                            )

                            // মোবাইল ও ইমেইল — ২ কলাম
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(Modifier.weight(1f)) {
                                    EditorTextField("মোবাইল নম্বর", s.mobile, number = true, enabled = canEditProfile) {
                                        s = s.copy(mobile = it)
                                    }
                                }
                                Box(Modifier.weight(1f)) {
                                    EditorTextField("ইমেইল (ঐচ্ছিক)", emailValue, enabled = canEditProfile) {
                                        s = StudentProfileHelper.withEmail(s, settings, it)
                                    }
                                }
                            }

                            // বিশেষ চাহিদাসম্পন্ন শিক্ষার্থী
                            Surface(
                                color = if (s.isSpecialNeeds) TealSoft else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, if (s.isSpecialNeeds) TealContainer else SlateOutline.copy(alpha = 0.45f)),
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
                                            "চালু থাকলে ৩৩% নম্বরে উত্তীর্ণ ও মেধাক্রম গণ্য হবে",
                                            fontSize = 10.sp,
                                            color = SlateMuted
                                        )
                                    }
                                    Switch(
                                        checked = s.isSpecialNeeds,
                                        enabled = canEditProfile,
                                        onCheckedChange = { checked ->
                                            if (canEditProfile) s = s.withSpecialNeeds(checked)
                                        },
                                        modifier = Modifier.testTag("editor_special_needs_switch")
                                    )
                                }
                            }
                        }

                        // গ্রুপ ২: শিক্ষা ও শ্রেণি
                        val allowedClasses = remember(permissions, settings.customClasses) {
                            permissions.effectiveClasses(activeClassIds(settings))
                        }
                        val classDropdownOptions = remember(allowedClasses, canEditProfile, s.cls) {
                            if (canEditProfile || s.cls <= 0) listOf(0) + allowedClasses else allowedClasses
                        }
                        val preId = remember(settings.customClasses) { prePrimaryClassIdFor(settings.customClasses) }
                        val audit = remember(s, syncMeta) {
                            StudentAuditHelper.resolveDisplay(s, syncMeta)
                        }
                        val eduSummary = buildList {
                            add(if (s.cls <= 0) "শ্রেণি অনির্ধারিত" else "${classNameBn(s.cls, settings)} শ্রেণি")
                            add(if (s.roll <= 0) "রোল বিহীন" else "রোল ${bn(s.roll.toString())}")
                            when (s.x[X_KEY_PROMO_STATUS]?.trim()?.uppercase()) {
                                PROMO_STATUS_PROMOTED -> add("উত্তীর্ণ")
                                PROMO_STATUS_REPEATER -> add("রিপিটার")
                                PROMO_STATUS_NEW -> add("নতুন")
                                PROMO_STATUS_TRANSFERRED -> add("অন্যত্র")
                                PROMO_STATUS_HOLD -> add("Hold")
                            }
                        }.joinToString(" • ")

                        CompactFormSectionCard(
                            title = "গ্রুপ ২: শিক্ষা ও শ্রেণি",
                            summary = eduSummary,
                            badgeText = if (s.cls > 0) classShortBn(s.cls, settings) else null,
                            badgeColor = IndigoOffice,
                            icon = Icons.Rounded.School,
                            accent = IndigoOffice,
                            expanded = infoExpanded["education"] == true,
                            headerTestTag = "editor_group_education",
                            onToggle = { infoExpanded["education"] = !(infoExpanded["education"] == true) }
                        ) {
                            // শ্রেণি ড্রপডাউন + রোল — ২ কলাম (অতিরিক্ত সাজেশন রো বাদ দেওয়া হয়েছে)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CompactOptionDropdown(
                                    label = "শ্রেণি",
                                    valueText = if (s.cls <= 0) "অনির্ধারিত" else classNameBn(s.cls, settings),
                                    options = classDropdownOptions,
                                    isSelected = { s.cls == it },
                                    optionLabel = { c -> if (c <= 0) "শ্রেণি অনির্ধারিত" else "${classNameBn(c, settings)} শ্রেণি" },
                                    enabled = canEditProfile,
                                    onSelect = { c ->
                                        if (canEditProfile) s = if (c <= 0) s.copy(cls = 0, roll = 0) else s.copy(cls = c)
                                    },
                                    testTag = "editor_class_dropdown",
                                    modifier = Modifier.weight(1.25f)
                                )
                                Box(Modifier.weight(0.75f)) {
                                    EditorTextField(
                                        label = if (s.cls <= 0) "রোল (নয়)" else "রোল",
                                        value = if (s.cls <= 0 || s.roll <= 0) "" else s.roll.toString(),
                                        number = true,
                                        enabled = canEditProfile && s.cls > 0
                                    ) {
                                        val parsed = fromBn(it).toIntOrNull() ?: 0
                                        s = s.copy(roll = if (s.cls <= 0) 0 else parsed.coerceIn(0, 9999))
                                    }
                                }
                            }

                            // শিক্ষার্থী আইডি (অটো জেনারেট — সেটিংসের কম্বিনেশন অনুযায়ী)
                            val studentCodeValue = StudentProfileHelper.resolveStudentCode(s)
                            val expectedAutoCode = remember(currentAcademicYear, s.cls, s.roll, idConfig, preIdForAuto) {
                                StudentIdGenerator.format(
                                    yearRaw = currentAcademicYear,
                                    cls = s.cls,
                                    roll = s.roll,
                                    config = idConfig,
                                    prePrimaryClassId = preIdForAuto
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = studentCodeValue,
                                    onValueChange = { next ->
                                        studentCodeManuallyEdited = next.isNotBlank() &&
                                            !StudentIdGenerator.isSameIdIgnoringNumeralSystem(next, expectedAutoCode)
                                        s = StudentProfileHelper.withStudentCode(s, next)
                                    },
                                    enabled = canEditProfile,
                                    label = {
                                        Text(
                                            if (expectedAutoCode.isNotBlank()) "শিক্ষার্থী আইডি (অটো: $expectedAutoCode)"
                                            else "শিক্ষার্থী আইডি (অটো)",
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    placeholder = {
                                        Text(
                                            if (expectedAutoCode.isNotBlank()) expectedAutoCode
                                            else "শ্রেণি ও রোল দিলে অটো তৈরি হবে",
                                            fontSize = 11.sp
                                        )
                                    },
                                    singleLine = true,
                                    textStyle = LocalTextStyle.current.copy(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("editor_student_code_input")
                                )
                                if (canEditProfile && expectedAutoCode.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            studentCodeManuallyEdited = false
                                            lastAutoCode = expectedAutoCode
                                            s = StudentProfileHelper.withStudentCode(s, expectedAutoCode)
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("editor_student_code_auto_btn")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Refresh,
                                            contentDescription = "অটো আইডি বসান",
                                            tint = TealPrimary
                                        )
                                    }
                                }
                            }

                            // প্রাক-প্রাথমিক বয়স স্তর (প্রযোজ্য হলে)
                            if (s.cls == preId) {
                                val currentPreTier = StudentProfileHelper.resolvePrePrimaryTier(s, settings)
                                val hasExplicitTier = StudentProfileHelper.hasExplicitPrePrimaryTier(s)
                                val tierOpts = remember { listOf<PrePrimaryAgeTier?>(null) + PrePrimaryAgeTier.entries }
                                CompactOptionDropdown(
                                    label = "প্রাক-প্রাথমিক বয়স স্তর (হাজিরা ও রিটার্ন)",
                                    valueText = if (hasExplicitTier) currentPreTier.labelBn else "স্বয়ংক্রিয়",
                                    options = tierOpts,
                                    isSelected = { (it == null && !hasExplicitTier) || (hasExplicitTier && it == currentPreTier) },
                                    optionLabel = { it?.labelBn ?: "বয়স অনুযায়ী স্বয়ংক্রিয়" },
                                    enabled = canEditProfile,
                                    onSelect = { tier -> s = StudentProfileHelper.withPrePrimaryTier(s, tier) },
                                    testTag = "editor_pre_tier_dropdown"
                                )
                            }

                            // শিক্ষার্থীর অবস্থা — সোয়াইপযোগ্য চিপ (নতুন / উত্তীর্ণ / রিপিটার)
                            val promoOptions = remember {
                                listOf(
                                    PROMO_STATUS_NEW to "নতুন",
                                    PROMO_STATUS_PROMOTED to "উত্তীর্ণ",
                                    PROMO_STATUS_REPEATER to "রিপিটার",
                                    PROMO_STATUS_TRANSFERRED to "অন্যত্র",
                                    PROMO_STATUS_HOLD to "Hold"
                                )
                            }
                            val currentPromo = s.x[X_KEY_PROMO_STATUS]?.trim()?.uppercase().orEmpty()
                            CompactSwipeChoiceStrip(
                                label = "অবস্থা:",
                                options = promoOptions,
                                isSelected = { it.first == currentPromo },
                                optionLabel = { it.second },
                                enabled = canEditProfile,
                                onSelect = { (code, _) ->
                                    if (canEditProfile) {
                                        setX(X_KEY_PROMO_STATUS, if (currentPromo == code) "" else code)
                                    }
                                }
                            )

                            BengaliDateTextField(
                                label = "ভর্তির তারিখ",
                                value = s.x[X_KEY_ADMISSION_DATE] ?: audit.admissionDateBn,
                                enabled = canEditProfile,
                                placeholder = "০২/১২/২০২৬",
                                pickerTitle = "ভর্তির তারিখ নির্বাচন করুন",
                                yearRange = 2015..2035,
                                testTag = "editor_admission_date_input",
                                calendarButtonTestTag = "editor_admission_date_calendar_btn",
                                onValueChange = { newDate -> setX(X_KEY_ADMISSION_DATE, newDate) }
                            )
                        }

                        // গ্রুপ ৩: ঠিকানা (ডেটাবেস থেকে আগের ঠিকানার সাজেশন ড্রপডাউনসহ)
                        val addressSuggestions = remember(allStudents) { buildAddressSuggestions(allStudents) }
                        val addrSummary = listOf(
                            s.village,
                            s.post,
                            s.union,
                            s.upazila.ifBlank { DEFAULT_UPAZILA },
                            s.district.ifBlank { DEFAULT_DISTRICT }
                        ).filter { it.isNotBlank() }.joinToString(", ")

                        CompactFormSectionCard(
                            title = "গ্রুপ ৩: ঠিকানা",
                            summary = addrSummary,
                            icon = Icons.Rounded.Home,
                            accent = TealDark,
                            expanded = infoExpanded["address"] == true,
                            headerTestTag = "editor_group_address",
                            onToggle = { infoExpanded["address"] = !(infoExpanded["address"] == true) }
                        ) {
                            if (canEditProfile && addressSuggestions.presets.isNotEmpty()) {
                                SavedAddressPresetDropdown(
                                    presets = addressSuggestions.presets,
                                    enabled = canEditProfile,
                                    testTag = "editor_address_preset_dropdown",
                                    onSelectPreset = { p ->
                                        s = s.copy(
                                            village = p.village.ifBlank { s.village },
                                            post = p.post.ifBlank { s.post },
                                            union = p.union.ifBlank { s.union },
                                            upazila = p.upazila.ifBlank { s.upazila },
                                            district = p.district.ifBlank { s.district }
                                        )
                                    }
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AddressSuggestionTextField(
                                    label = "গ্রাম / মহল্লা",
                                    value = s.village,
                                    suggestions = addressSuggestions.villages,
                                    enabled = canEditProfile,
                                    testTag = "editor_village_input",
                                    onValueChange = { s = s.copy(village = it) },
                                    modifier = Modifier.weight(1f)
                                )
                                AddressSuggestionTextField(
                                    label = "ডাকঘর (ঐচ্ছিক)",
                                    value = s.post,
                                    suggestions = addressSuggestions.posts,
                                    enabled = canEditProfile,
                                    testTag = "editor_post_input",
                                    onValueChange = { s = s.copy(post = it) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AddressSuggestionTextField(
                                    label = "ইউনিয়ন (ঐচ্ছিক)",
                                    value = s.union,
                                    suggestions = addressSuggestions.unions,
                                    enabled = canEditProfile,
                                    testTag = "editor_union_input",
                                    onValueChange = { s = s.copy(union = it) },
                                    modifier = Modifier.weight(1f)
                                )
                                AddressSuggestionTextField(
                                    label = "উপজেলা / থানা",
                                    value = s.upazila,
                                    suggestions = addressSuggestions.upazilas,
                                    enabled = canEditProfile,
                                    testTag = "editor_upazila_input",
                                    onValueChange = { s = s.copy(upazila = it) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            AddressSuggestionTextField(
                                label = "জেলা",
                                value = s.district,
                                suggestions = addressSuggestions.districts,
                                enabled = canEditProfile,
                                testTag = "editor_district_input",
                                onValueChange = { s = s.copy(district = it) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // গ্রুপ ৪: অতিরিক্ত ও কাস্টম ফিল্ড (ডুপ্লিকেট ও বিল্ট-ইন ফিল্ড বাদ দিয়ে)
                        val visibleCustomFields = remember(settings.customFields) {
                            val seenLabels = mutableSetOf<String>()
                            val seenKeys = mutableSetOf<String>()
                            settings.customFields.filter { cf ->
                                if (StudentProfileHelper.isHandledProfileCustomField(cf)) return@filter false
                                val normKey = cf.key.trim().lowercase()
                                val normLabel = cf.label.trim().lowercase()
                                if (normKey.isEmpty() || !seenKeys.add(normKey)) return@filter false
                                if (normLabel.isNotEmpty() && !seenLabels.add(normLabel)) return@filter false
                                true
                            }
                        }
                        val registeredCustomKeys = settings.customFields.map { it.key }.toSet()
                        val shownLabels = visibleCustomFields.map { it.label.trim().lowercase() }.toSet()
                        val textKeySet = com.kgps.result.Repo.TEXT_KEYS.toSet()
                        val orphanCustomEntries = s.x.entries
                            .filter { (k, v) ->
                                v.isNotBlank() &&
                                    k !in registeredCustomKeys &&
                                    k !in textKeySet &&
                                    k != X_KEY_SPECIAL_NEEDS &&
                                    !isStudentProfileXKey(k) &&
                                    !isPromoOrInternalXKey(k) &&
                                    !isSystemAuditXKey(k) &&
                                    !isAbsentXKey(k) &&
                                    !StudentProfileHelper.isHandledProfileCustomField(CustomFieldDef(k, k)) &&
                                    k.trim().lowercase() !in shownLabels
                            }
                            .distinctBy { it.key.trim().lowercase() }
                            .sortedBy { it.key }
                        val customCount = visibleCustomFields.size + orphanCustomEntries.size

                        CompactFormSectionCard(
                            title = "গ্রুপ ৪: ঐচ্ছিক ও কাস্টম ফিল্ড",
                            summary = if (customCount > 0) "${bn(customCount.toString())}টি কাস্টম ফিল্ড ও টাইমস্ট্যাম্প" else "কাস্টম ফিল্ড ও টাইমস্ট্যাম্প",
                            badgeText = if (customCount > 0) "${bn(customCount.toString())}টি" else null,
                            badgeColor = SlateMuted,
                            icon = Icons.Rounded.Tune,
                            accent = SlateText,
                            expanded = infoExpanded["custom"] == true,
                            headerTestTag = "editor_group_custom",
                            onToggle = { infoExpanded["custom"] = !(infoExpanded["custom"] == true) }
                        ) {
                            Surface(
                                color = TealSoft.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.25f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "পিতার নাম, মাতার নাম, জন্মতারিখ, জন্ম নিবন্ধন নম্বর, লিঙ্গ, ইমেইল, ভর্তির তারিখ, শিক্ষার্থী আইডি ও শিক্ষাবর্ষ এখন স্থায়ী মেইন ফিল্ড হিসেবে সংরক্ষিত।",
                                    fontSize = 10.5.sp,
                                    color = TealDark,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                            if (canEditProfile) {
                                var newFieldLabel by remember { mutableStateOf("") }
                                Row(
                                    Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedTextField(
                                        value = newFieldLabel,
                                        onValueChange = { newFieldLabel = it },
                                        placeholder = { Text("নতুন ফিল্ডের নাম", fontSize = 11.5.sp) },
                                        textStyle = LocalTextStyle.current.copy(fontSize = 12.sp),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("editor_new_custom_field_input")
                                    )
                                    Button(
                                        onClick = {
                                            if (onAddCustomField(newFieldLabel)) newFieldLabel = ""
                                        },
                                        enabled = newFieldLabel.isNotBlank(),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("editor_add_custom_field_btn")
                                    ) {
                                        Text("+ ফিল্ড", fontSize = 12.sp)
                                    }
                                }
                            }
                            visibleCustomFields.forEach { cf ->
                                EditorTextField(cf.label, s.x[cf.key] ?: "", enabled = canEditProfile) { setX(cf.key, it) }
                            }
                            orphanCustomEntries.forEach { (k, v) ->
                                EditorTextField(k, v, enabled = canEditProfile) { setX(k, it) }
                            }
                            if (!isNewStudent) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.55f)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "ভর্তির টাইমস্ট্যাম্প: ${audit.admissionTimestampBn.ifBlank { "সংরক্ষণের পর যুক্ত হবে" }}",
                                            fontSize = 11.sp,
                                            color = SlateText
                                        )
                                        val editDisplay = if (audit.editTimestampBn.isNotBlank()) {
                                            if (audit.lastEditorName.isNotBlank()) {
                                                "${audit.editTimestampBn} (${audit.lastEditorName})"
                                            } else {
                                                audit.editTimestampBn
                                            }
                                        } else {
                                            "এখনো এডিট করা হয়নি"
                                        }
                                        Text(
                                            text = "সর্বশেষ এডিট: $editDisplay",
                                            fontSize = 11.sp,
                                            color = if (audit.editTimestampBn.isNotBlank()) TealPrimary else SlateMuted
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        if (s.cls <= 0) {
                            ReadOnlyPermissionBanner("এই শিক্ষার্থীর শ্রেণি এখনো নির্ধারিত নয় — নম্বর এন্ট্রির আগে 'তথ্য' ট্যাব থেকে শ্রেণি নির্বাচন করুন।")
                            return@Column
                        }
                        val visibleSubs = s.subs().filter { permissions.canViewSubject(it.key) }
                        if (visibleSubs.isEmpty()) {
                            ReadOnlyPermissionBanner("কোনো বিষয়ের নম্বর দেখা বা সম্পাদনার অনুমতি আপনার নেই।")
                            return@Column
                        }

                        val rules = settings.resultRules
                        val precision = rules.markDecimalPrecision
                        val studentActiveTerms = ResultRulesEngine.activeTermsForStudent(s, rules, settings)
                        val studentEval = ResultRulesEngine.evaluateStudent(s, rules, studentActiveTerms, settings = settings)

                        // Show full overall grade card only when all subjects are viewable
                        if (permissions.allSubjects || permissions.canViewOtherSubjects) {
                            val overall = studentEval.pct
                            val overallGrade = studentEval.grade
                            val termsHint = if (studentEval.activeTerms.isEmpty()) {
                                "সমন্বিত ফলাফল (এখনো নম্বর নেই)"
                            } else if (studentEval.activeTerms.size < 3 && rules.dynamicTermAveraging) {
                                "চলমান ফলাফল (${bn(studentEval.activeTerms.size.toString())} প্রান্তিকের গড়)"
                            } else {
                                "সমন্বিত চূড়ান্ত ফলাফল (৩ প্রান্তিক)"
                            }
                            Card(
                                Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (studentEval.hasAnyData && !studentEval.isPromoted) RoseBg else TealSoft
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    if (studentEval.hasAnyData && !studentEval.isPromoted) RoseDanger.copy(alpha = 0.4f) else TealPrimary.copy(alpha = 0.35f)
                                )
                            ) {
                                Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(termsHint, fontSize = 11.5.sp, color = SlateMuted)
                                            Text(
                                                "${fmt(overall, precision)}% — ${gradeLabelBn(overallGrade)}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                color = if (studentEval.hasAnyData && !studentEval.isPromoted) RoseDanger else TealPrimary
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            if (studentEval.hasAnyData) {
                                                Surface(
                                                    color = if (studentEval.isPromoted) TealSoft else RoseBg,
                                                    border = BorderStroke(1.dp, if (studentEval.isPromoted) EmeraldGrade.copy(alpha = 0.4f) else RoseDanger.copy(alpha = 0.4f)),
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Text(
                                                        if (studentEval.isPromoted) "উত্তীর্ণ" else "অনুত্তীর্ণ",
                                                        color = if (studentEval.isPromoted) EmeraldGrade else RoseDanger,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 11.5.sp,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                            Surface(color = TealPrimary, shape = RoundedCornerShape(8.dp)) {
                                                Text(
                                                    "গ্রেড $overallGrade",
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (studentEval.hasAnyData && !studentEval.isPromoted && studentEval.promotionFailureReasons.isNotEmpty()) {
                                        Text(
                                            "কারণ: ${studentEval.promotionFailureReasons.joinToString(" · ")}",
                                            fontSize = 10.5.sp,
                                            color = RoseDanger
                                        )
                                    }
                                    if (studentEval.hasAnyData && rules.showTermPassFailInEditor) {
                                        val termBreakdown = remember(s, rules, studentActiveTerms, settings) {
                                            ResultRulesEngine.termPassFailBreakdown(s, rules, studentActiveTerms, settings)
                                        }
                                        if (termBreakdown.isNotEmpty()) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState())
                                                    .padding(top = 2.dp)
                                                    .testTag("student_editor_term_pass_fail"),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                termBreakdown.forEach { item ->
                                                    val hasFail = item.failedCount > 0
                                                    val chipLabel = "${termNameBn(item.term).removeSuffix(" প্রান্তিক")}: " +
                                                        ResultRulesEngine.formatTermPassFailItem(item, rules.termPassFailFormat)
                                                    Surface(
                                                        color = if (hasFail) RoseBg else MaterialTheme.colorScheme.surface,
                                                        border = BorderStroke(
                                                            0.8.dp,
                                                            if (hasFail) RoseDanger.copy(alpha = 0.4f) else EmeraldGrade.copy(alpha = 0.45f)
                                                        ),
                                                        shape = RoundedCornerShape(7.dp)
                                                    ) {
                                                        Text(
                                                            text = chipLabel,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = if (hasFail) RoseDanger else EmeraldGrade,
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            ReadOnlyPermissionBanner("শুধুমাত্র আপনার নির্ধারিত বিষয়গুলো (${visibleSubs.joinToString(", ") { it.bn }}) প্রদর্শিত হচ্ছে।")
                        }

                        val termEvalSubs = if (permissions.allSubjects || permissions.canViewOtherSubjects) {
                            ResultRulesEngine.evaluatedSubjectsFor(s, rules, settings)
                        } else {
                            visibleSubs
                        }
                        val maxAll = termEvalSubs.sumOf { it.max }.coerceAtLeast(1)

                        (1..3).forEach { t ->
                            val hasT = termEvalSubs.any { s.hasSub(it, t) }
                            val termSum = roundMark(termEvalSubs.sumOf { s.total(it, t, precision) }, precision)
                            val termPct = roundMark(termSum / maxAll * 100.0, precision)
                            val termGrade = gradeOf(termPct)

                            TreeGroupCard(
                                title = "${termNameBn(t)} মূল্যায়ন",
                                subtitle = if (hasT) "নির্ধারিত বিষয়ে মোট ${fmt(termSum, precision)} / ${bn(maxAll.toString())}" else "এখনো নম্বর এন্ট্রি হয়নি",
                                badgeText = if (hasT) "$termGrade · ${fmt(termPct, precision)}%" else "খালি",
                                badgeColor = if (hasT) EmeraldGrade else SlateMuted,
                                icon = Icons.Rounded.FolderOpen,
                                expanded = expandedTerm == t,
                                headerTestTag = "editor_marks_term_$t",
                                onToggle = {
                                    expandedTerm = if (expandedTerm == t) null else t
                                }
                            ) {
                                visibleSubs.forEachIndexed { sIdx, sub ->
                                    val isLastSub = sIdx == visibleSubs.lastIndex
                                    val subKeyForTerm = "${t}_${sub.key}"
                                    val subTot = s.total(sub, t, precision)
                                    val subHas = s.hasSub(sub, t)
                                    val subGrade = gradeOf(subTot / sub.max.toDouble() * 100.0)
                                    val isEvaluatedSub = ResultRulesEngine.isSubjectEvaluated(s.cls, sub.key, rules, settings)
                                    val subFailed = ResultRulesEngine.isSubjectTermDisplayFailed(s, sub, t, rules, settings)
                                    val subFullyAbs = s.isSubFullyAbsent(sub, t)
                                    val isContAbs = s.isCompAbsent(sub.key, t, "CONT")
                                    val isWrAbs = sub.written > 0 && s.isCompAbsent(sub.key, t, "WR")
                                    val canEditSub = permissions.canEditSubject(sub.key)
                                    val rawTotalLabel = if (subFullyAbs) "A" else fmt(subTot, precision)
                                    val formattedTotalLabel = ResultRulesEngine.formatTermTotalCell(rawTotalLabel, subFailed, rules)

                                    TreeBranchItem(isLast = isLastSub) {
                                        TreeGroupCard(
                                            title = sub.bn + if (!canEditSub) " (শুধু দেখা)" else "",
                                            subtitle = buildString {
                                                append("পূর্ণমান ")
                                                append(bn(sub.max.toString()))
                                                if (!isEvaluatedSub) append(" · গণনা বহির্ভূত")
                                                if (subFailed) append(" · অকৃতকার্য (<${fmt(ResultRulesEngine.effectivePassPct(s, rules), precision)}%)")
                                            },
                                            badgeText = if (subHas) "$formattedTotalLabel ($subGrade)" else "—",
                                            badgeColor = when {
                                                !subHas -> SlateMuted
                                                subFailed -> RoseDanger
                                                else -> TealPrimary
                                            },
                                            badgeContainerColor = if (subFailed) RoseBg else TealSoft,
                                            icon = Icons.AutoMirrored.Rounded.MenuBook,
                                            expanded = expandedSubKey == subKeyForTerm,
                                            headerTestTag = "editor_sub_${t}_${sub.key}",
                                            onToggle = {
                                                expandedSubKey = if (expandedSubKey == subKeyForTerm) null else subKeyForTerm
                                            }
                                        ) {
                                            // Absent (A) toggle chips for Continuous & Written
                                            if (canEditSub) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .horizontalScroll(rememberScrollState())
                                                        .padding(bottom = 4.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    FilterChip(
                                                        selected = isContAbs,
                                                        onClick = { s = s.withCompAbsent(sub, t, "CONT", !isContAbs) },
                                                        label = {
                                                            Text(
                                                                if (isContAbs) "ধারাবাহিক: A (অনুপস্থিত)" else "ধারাবাহিক অনুপস্থিত (A)",
                                                                fontSize = 11.sp
                                                            )
                                                        },
                                                        colors = appFilterChipColors(),
                                                        border = appFilterChipBorder(isContAbs),
                                                        modifier = Modifier.testTag("editor_abs_${t}_${sub.key}_CONT")
                                                    )
                                                    if (sub.written > 0) {
                                                        FilterChip(
                                                            selected = isWrAbs,
                                                            onClick = { s = s.withCompAbsent(sub, t, "WR", !isWrAbs) },
                                                            label = {
                                                                Text(
                                                                    if (isWrAbs) "লিখিত: A (অনুপস্থিত)" else "লিখিত অনুপস্থিত (A)",
                                                                    fontSize = 11.sp
                                                                )
                                                            },
                                                            colors = appFilterChipColors(),
                                                            border = appFilterChipBorder(isWrAbs),
                                                            modifier = Modifier.testTag("editor_abs_${t}_${sub.key}_WR")
                                                        )
                                                    }
                                                }
                                            }

                                            val chunked = sub.comps.chunked(2)
                                            chunked.forEach { pair ->
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    pair.forEach { c ->
                                                        val k = mk(sub.key, t, c.key)
                                                        val shortLabel = when (c.key) {
                                                            "TB" -> "পাঠ্যবই (${bn(c.max.toString())})"
                                                            "ACT" -> "সক্রিয়তা (${bn(c.max.toString())})"
                                                            "LANG" -> "ভাষা (${bn(c.max.toString())})"
                                                            "CT" -> "ক্লাস টেস্ট (${bn(c.max.toString())})"
                                                            else -> "${c.bn} (${bn(c.max.toString())})"
                                                        }
                                                        Box(Modifier.weight(1f)) {
                                                            val ck = mk(sub.key, t, "CONT")
                                                            val tk = mk(sub.key, t, "TOTAL")
                                                            MarkField(
                                                                label = shortLabel,
                                                                max = c.max.toDouble(),
                                                                value = s.m[k],
                                                                k = k,
                                                                enabled = canEditSub
                                                            ) { v ->
                                                                val nextM = if (v == null) s.m - k else (s.m - ck - tk) + (k to v)
                                                                val nextX = if (v != null) s.x - absKey(sub.key, t, "CONT") else s.x
                                                                s = s.copy(m = nextM, x = nextX)
                                                            }
                                                        }
                                                    }
                                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                                }
                                            }
                                            val ck = mk(sub.key, t, "CONT")
                                            val tk = mk(sub.key, t, "TOTAL")
                                            val hasBreakdown = sub.comps.any { s.m.containsKey(mk(sub.key, t, it.key)) }
                                            val legacyKey = when {
                                                s.m.containsKey(ck) -> ck
                                                sub.written == 0 && s.m.containsKey(tk) -> tk
                                                else -> null
                                            }
                                            if (!hasBreakdown && legacyKey != null) {
                                                val contMax = sub.comps.sumOf { it.max }
                                                MarkField(
                                                    label = "ধারাবাহিক মোট (সরাসরি · সর্বোচ্চ ${bn(contMax.toString())})",
                                                    max = contMax.toDouble(),
                                                    value = s.m[legacyKey],
                                                    k = legacyKey,
                                                    enabled = canEditSub
                                                ) { v ->
                                                    val nextM = if (v == null) s.m - legacyKey else s.m + (legacyKey to v)
                                                    val nextX = if (v != null) s.x - absKey(sub.key, t, "CONT") else s.x
                                                    s = s.copy(m = nextM, x = nextX)
                                                }
                                            }
                                            if (sub.written > 0) {
                                                val wk = mk(sub.key, t, "WR")
                                                MarkField(
                                                    label = if (isWrAbs) "সামষ্টিক / লিখিত — অনুপস্থিত (A)" else "সামষ্টিক / লিখিত (সর্বোচ্চ ${bn(sub.written.toString())})",
                                                    max = sub.written.toDouble(),
                                                    value = s.m[wk],
                                                    k = wk,
                                                    enabled = canEditSub
                                                ) { v ->
                                                    val nextM = if (v == null) s.m - wk else s.m + (wk to v)
                                                    val nextX = if (v != null) s.x - absKey(sub.key, t, "WR") else s.x
                                                    s = s.copy(m = nextM, x = nextX)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        val canEditAtt = permissions.canEditAttendance
                        if (!canEditAtt) {
                            ReadOnlyPermissionBanner("উপস্থিতি, গুণাবলি ও মন্তব্য সম্পাদনার অনুমতি আপনার নেই (শুধুমাত্র দেখার জন্য)।")
                        }

                        (1..3).forEach { t ->
                            val remKey = "REM_$t"
                            val remarkText = s.x[remKey] ?: ""
                            val dVal = s.x["DAYS_$t"]?.let { fromBn(it).toDoubleOrNull() }
                            val pVal = s.x["PRES_$t"]?.let { fromBn(it).toDoubleOrNull() }
                            val attPct = if (dVal != null && pVal != null && dVal > 0) "${fmt((pVal / dVal) * 100.0, settings.resultRules.markDecimalPrecision)}%" else null

                            TreeGroupCard(
                                title = "${termNameBn(t)} — উপস্থিতি ও গুণাবলি",
                                subtitle = listOfNotNull(
                                    s.x["ACT_$t"]?.let { "সক্রিয়তা: $it" },
                                    s.x["DISC_$t"]?.let { "শৃঙ্খলা: $it" },
                                    s.x["COND_$t"]?.let { "আচরণ: $it" }
                                ).joinToString(" · ").ifBlank { "উপস্থিতি, গুণাবলি ও স্বয়ংক্রিয় মন্তব্য" },
                                badgeText = attPct?.let { "উপস্থিতি $it" } ?: if (remarkText.isNotBlank()) "মন্তব্য প্রস্তুত" else "তথ্য দিন",
                                badgeColor = if (attPct != null || remarkText.isNotBlank()) EmeraldGrade else SlateMuted,
                                icon = Icons.Rounded.EventAvailable,
                                expanded = expandedTraitsTerm == t,
                                headerTestTag = "editor_traits_term_$t",
                                onToggle = { expandedTraitsTerm = if (expandedTraitsTerm == t) null else t }
                            ) {
                                TreeBranchItem(isLast = true) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Box(Modifier.weight(1f)) {
                                                EditorTextField("মোট কার্যদিবস", s.x["DAYS_$t"] ?: "", number = true, enabled = canEditAtt) {
                                                    setX("DAYS_$t", it)
                                                }
                                            }
                                            Box(Modifier.weight(1f)) {
                                                EditorTextField("উপস্থিতি", s.x["PRES_$t"] ?: "", number = true, enabled = canEditAtt) {
                                                    setX("PRES_$t", it)
                                                }
                                            }
                                        }

                                        listOf(
                                            "ACT_$t" to "সক্রিয়তা",
                                            "DISC_$t" to "শৃঙ্খলা",
                                            "COND_$t" to "আচরণ"
                                        ).forEach { (k, label) ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(label, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                                listOf("ক", "খ", "গ").forEach { opt ->
                                                    val isSel = s.x[k] == opt
                                                    FilterChip(
                                                        selected = isSel,
                                                        enabled = canEditAtt,
                                                        onClick = { if (canEditAtt) setX(k, if (isSel) "" else opt) },
                                                        colors = appFilterChipColors(),
                                                        border = appFilterChipBorder(isSel, enabled = canEditAtt),
                                                        modifier = Modifier.height(32.dp),
                                                        label = { Text(opt, fontSize = 11.5.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal) }
                                                    )
                                                }
                                            }
                                        }

                                        InlineTeacherRemarkSection(
                                            student = s,
                                            term = t,
                                            remarkText = remarkText,
                                            enabled = canEditAtt,
                                            isAutoSynced = t !in manuallyLockedTerms && remarkText.isNotBlank(),
                                            isGeminiConfigured = isGeminiConfigured,
                                            draftingRemarkTerm = draftingRemarkTerm,
                                            onSelectRemark = { chosen ->
                                                manuallyLockedTerms = manuallyLockedTerms + t
                                                setX(remKey, chosen)
                                            },
                                            onManualEditRemark = { edited ->
                                                manuallyLockedTerms = manuallyLockedTerms + t
                                                setX(remKey, edited)
                                            },
                                            onResetAutoRemark = {
                                                val top = TeacherRemarkEngine.bestRemark(
                                                    student = s,
                                                    term = t,
                                                    rules = settings.resultRules,
                                                    settings = settings
                                                ).text
                                                manuallyLockedTerms = manuallyLockedTerms - t
                                                autoManagedRemarks = autoManagedRemarks + (t to top)
                                                setX(remKey, top)
                                            },
                                            onAiDraftRemark = {
                                                onDraftRemark(s, t) { drafted ->
                                                    manuallyLockedTerms = manuallyLockedTerms + t
                                                    setX(remKey, drafted)
                                                }
                                            },
                                            rules = settings.resultRules,
                                            settings = settings
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sticky Cancel / Save Footer for New Student Add Flow
        if (isNewStudent && canEditAnything) {
            HorizontalDivider(color = SlateOutline.copy(alpha = 0.7f))
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            deleted[0] = true
                            onBack()
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("editor_new_cancel_btn")
                    ) {
                        Text("বাতিল", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = {
                            if (s.name.isNotBlank()) {
                                onUpsertStudent(s)
                                onShowMessage("${s.name} সংরক্ষিত হয়েছে — নম্বর ও উপস্থিতি পরে যুক্ত করতে পারবেন")
                                deleted[0] = true
                                onBack()
                            } else {
                                onShowMessage("প্রথমে শিক্ষার্থীর নাম লিখুন")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1.5f)
                            .heightIn(min = 48.dp)
                            .testTag("editor_new_save_btn")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("সংরক্ষণ করুন", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showPhotoDialog) {
        StudentPhotoManagerDialog(
            studentId = s.id,
            studentName = s.name,
            canEditPhoto = permissions.canManageStudents,
            onDismiss = { showPhotoDialog = false },
            onMessage = onShowMessage
        )
    }

    if (askDelete) {
        val studentLabel = s.name.ifBlank { "এই শিক্ষার্থী" }
        BiometricDeleteConfirmDialog(
            title = "শিক্ষার্থী মুছুন?",
            description = "$studentLabel-এর সমস্ত তথ্য স্থায়ীভাবে মুছে যাবে।",
            warningDescription = "$studentLabel-এর সকল তথ্য স্থায়ীভাবে মুছে ফেলতে আপনার ফিঙ্গারপ্রিন্ট অনুমতি দিন।",
            confirmActionLabel = "ফিঙ্গারপ্রিন্ট অনুমতি দিয়ে মুছুন",
            confirmButtonTestTag = "editor_confirm_delete_btn",
            onDismiss = { askDelete = false },
            onConfirmedDelete = {
                deleted[0] = true
                onDeleteStudent(s.id)
                onBack()
            }
        )
    }
}

@Composable
private fun ReadOnlyPermissionBanner(text: String) {
    Surface(
        color = AmberBg,
        border = BorderStroke(1.dp, AmberBorder),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = AmberNotice, modifier = Modifier.size(18.dp))
            Text(text, fontSize = 11.5.sp, color = AmberNotice, lineHeight = 16.sp)
        }
    }
}

@Composable
private fun EditorTextField(
    label: String,
    value: String,
    number: Boolean = false,
    lines: Int = 1,
    enabled: Boolean = true,
    testTag: String? = null,
    onChange: (String) -> Unit
) {
    val fieldModifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 1.dp)
        .let { base -> if (testTag != null) base.testTag(testTag) else base }
    OutlinedTextField(
        value = value,
        onValueChange = { if (enabled) onChange(it) },
        enabled = enabled,
        label = { Text(label, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        textStyle = LocalTextStyle.current.copy(fontSize = 12.5.sp),
        singleLine = lines == 1,
        minLines = lines,
        keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Text),
        modifier = fieldModifier
    )
}

@Composable
private fun MarkField(
    label: String,
    max: Double,
    value: Double?,
    k: String,
    enabled: Boolean = true,
    onValue: (Double?) -> Unit
) {
    var t by remember(k) { mutableStateOf(value?.let { fmtExactEn(it) } ?: "") }
    var isFocused by remember(k) { mutableStateOf(false) }

    LaunchedEffect(value, isFocused) {
        val currentParsed = parseMarkNumberOrNull(t)
        val same = when {
            value == null && t.isBlank() -> true
            value != null && currentParsed != null -> kotlin.math.abs(value - currentParsed) < 1e-9
            else -> false
        }
        if (!isFocused && (!same || t.trim() != (value?.let { fmtExactEn(it) } ?: ""))) {
            t = value?.let { fmtExactEn(it) } ?: ""
        } else if (isFocused && !same) {
            t = value?.let { fmtExactEn(it) } ?: ""
        }
    }

    val v = parseMarkNumberOrNull(t)
    val err = t.isNotBlank() && (v == null || v > max || v < 0)
    OutlinedTextField(
        value = t,
        onValueChange = {
            if (!enabled) return@OutlinedTextField
            t = it
            if (it.isBlank()) onValue(null)
            else parseMarkNumberOrNull(it)?.let { d -> if (d in 0.0..max) onValue(d) }
        },
        enabled = enabled,
        label = { Text(label, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        isError = err,
        singleLine = true,
        supportingText = if (err) ({
            Text(
                if (v == null) "মিশ্র ভগ্নাংশ বা দশমিক সঠিক নয় — চেক করুন"
                else "সর্বোচ্চ ${bn(fmtExactEn(max))}"
            )
        }) else null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp)
            .onFocusChanged { fs ->
                if (isFocused && !fs.isFocused && !err && t.isNotBlank()) {
                    parseMarkNumberOrNull(t)?.let { d ->
                        if (d in 0.0..max) t = fmtExactEn(d)
                    }
                }
                isFocused = fs.isFocused
            }
    )
}
