@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.kgps.result.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.AcademicYearSession
import com.kgps.result.ChildSurveyDatabase
import com.kgps.result.ChildSurveyEngine
import com.kgps.result.ChildSurveySmartAssist
import com.kgps.result.CustomFieldDef
import com.kgps.result.DEFAULT_DISTRICT
import com.kgps.result.DEFAULT_UPAZILA
import com.kgps.result.RELIGIONS
import com.kgps.result.Settings
import com.kgps.result.SimpleCalendarDate
import com.kgps.result.Student
import com.kgps.result.StudentAgeInfo
import com.kgps.result.StudentProfileHelper
import com.kgps.result.SurveyBirthCertPrefill
import com.kgps.result.SurveyChildRecord
import com.kgps.result.SurveyClassProgressionStatus
import com.kgps.result.SurveyCrossSessionCandidate
import com.kgps.result.SurveyEducationStatus
import com.kgps.result.SurveyEnrollmentSource
import com.kgps.result.SurveyGender
import com.kgps.result.SurveyHousehold
import com.kgps.result.SurveySiblingFamilyPrefill
import com.kgps.result.SurveySpecialNeedsType
import com.kgps.result.SurveyYearSnapshot
import com.kgps.result.ai.ExtractedBirthCertificate
import com.kgps.result.bn
import com.kgps.result.fromBn
import com.kgps.result.ui.components.CompactOptionDropdown
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.AppThemeState
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

internal data class SurveyAgeFieldState(
    val computedAgeYears: Int?,
    val isAutoFromDob: Boolean,
    val fieldValueText: String,
    val ageInfo: StudentAgeInfo? = null,
    val cutoffDateDisplayBn: String = "",
    val summaryLineBn: String? = null
)

internal fun resolveSurveyAgeFieldState(
    dobRaw: String,
    manualAgeText: String,
    cutoffDateRaw: String,
    surveyYear: Int
): SurveyAgeFieldState {
    val cutoff = ChildSurveyEngine.parseSurveyDate(cutoffDateRaw)
        ?: SimpleCalendarDate(surveyYear, 1, 1)
    val cutoffBn = cutoff.toBnDdMmYyyy()
    val parsedDob = ChildSurveyEngine.parseSurveyDate(dobRaw)
    val ageInfo = parsedDob?.let {
        StudentProfileHelper.calculateStudentAge(it.toAsciiDdMmYyyy(), cutoff)
    }
    return if (ageInfo != null) {
        SurveyAgeFieldState(
            computedAgeYears = ageInfo.years,
            isAutoFromDob = true,
            fieldValueText = bn(ageInfo.years.toString()),
            ageInfo = ageInfo,
            cutoffDateDisplayBn = cutoffBn,
            summaryLineBn = "${ageInfo.baseDateDisplayBn} কাটঅফ তারিখে বয়স: ${ageInfo.detailedBn}"
        )
    } else {
        SurveyAgeFieldState(
            computedAgeYears = null,
            isAutoFromDob = false,
            fieldValueText = manualAgeText,
            ageInfo = null,
            cutoffDateDisplayBn = cutoffBn,
            summaryLineBn = null
        )
    }
}

@Composable
fun ChildSurveyEditChildDialog(
    initialChild: SurveyChildRecord?,
    initialSnapshot: SurveyYearSnapshot?,
    presetHouseholdId: String?,
    surveyYear: Int,
    households: List<SurveyHousehold>,
    settings: Settings,
    surveyDb: ChildSurveyDatabase? = null,
    students: List<Student> = emptyList(),
    academicSessions: List<AcademicYearSession> = emptyList(),
    initialBirthCertPrefill: SurveyBirthCertPrefill? = null,
    initialSiblingPrefill: SurveySiblingFamilyPrefill? = null,
    catchmentVillages: List<String> = emptyList(),
    customFieldDefs: List<CustomFieldDef> = emptyList(),
    onUpdateCatchmentVillages: ((List<String>) -> Unit)? = null,
    onOpenSurveySettings: (() -> Unit)? = null,
    onOpenExistingChild: ((SurveyChildRecord) -> Unit)? = null,
    initialPendingBirthCertScan: PendingSurveyBirthCertScan? = null,
    onOpenAiSettings: (() -> Unit)? = null,
    onOpenBirthCertScanner: (((ExtractedBirthCertificate, String, String, Student?) -> Unit) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (
        child: SurveyChildRecord,
        snapshot: SurveyYearSnapshot,
        newOrUpdatedHousehold: SurveyHousehold?
    ) -> Unit,
    onSaveAndAddSibling: ((
        child: SurveyChildRecord,
        snapshot: SurveyYearSnapshot,
        newOrUpdatedHousehold: SurveyHousehold?,
        nextSiblingPrefill: SurveySiblingFamilyPrefill
    ) -> Unit)? = null
) {
    val workingDb = remember(surveyDb, households) {
        surveyDb ?: ChildSurveyDatabase(households = households)
    }
    val yearConfig = remember(workingDb, surveyYear, settings) {
        workingDb.configForYear(surveyYear, settings)
    }
    val ownSchoolName = remember(yearConfig, settings.school) {
        yearConfig.effectiveOwnSchoolName(settings)
    }
    val admissionAges = remember(yearConfig) {
        yearConfig.effectiveAdmissionAges()
    }

    val crossSessionCandidates = remember(workingDb, surveyYear, students, settings, academicSessions) {
        ChildSurveySmartAssist.buildCrossSessionCandidates(
            db = workingDb,
            targetSurveyYear = surveyYear,
            currentStudents = students,
            currentSettings = settings,
            academicSessions = academicSessions
        )
    }
    val fieldSuggestions = remember(workingDb, surveyYear, students, settings, academicSessions) {
        ChildSurveySmartAssist.buildFieldSuggestions(
            db = workingDb,
            surveyYear = surveyYear,
            currentStudents = students,
            currentSettings = settings,
            academicSessions = academicSessions
        )
    }

    var name by remember { mutableStateOf(initialChild?.name.orEmpty()) }
    var nameEn by remember { mutableStateOf(initialChild?.nameEn.orEmpty()) }
    var fatherName by remember { mutableStateOf(initialChild?.fatherName.orEmpty()) }
    var fatherEn by remember { mutableStateOf(initialChild?.fatherEn.orEmpty()) }
    var motherName by remember { mutableStateOf(initialChild?.motherName.orEmpty()) }
    var motherEn by remember { mutableStateOf(initialChild?.motherEn.orEmpty()) }
    var dob by remember { mutableStateOf(bn(initialChild?.dob.orEmpty())) }
    var ageOverrideText by remember { mutableStateOf(initialSnapshot?.ageYearsOverride?.let { bn(it.toString()) }.orEmpty()) }
    var birthRegNo by remember { mutableStateOf(bn(initialChild?.birthRegNo.orEmpty())) }
    val initialVillageProfile = remember(initialChild?.village, fieldSuggestions) {
        initialChild?.village?.let { ChildSurveySmartAssist.resolveAddressForVillage(it, fieldSuggestions) }
    }
    var village by remember { mutableStateOf(initialChild?.village.orEmpty()) }
    var post by remember {
        mutableStateOf(
            initialChild?.post?.ifBlank { initialVillageProfile?.post.orEmpty() }
                ?: initialVillageProfile?.post?.ifBlank { fieldSuggestions.defaultPost }
                ?: if (initialChild == null) fieldSuggestions.defaultPost else ""
        )
    }
    var union by remember {
        mutableStateOf(
            initialChild?.union?.ifBlank { initialVillageProfile?.union.orEmpty() }
                ?: initialVillageProfile?.union?.ifBlank { fieldSuggestions.defaultUnion }
                ?: if (initialChild == null) fieldSuggestions.defaultUnion else ""
        )
    }
    var upazila by remember {
        mutableStateOf(
            initialChild?.upazila.orEmpty()
                .ifBlank { initialVillageProfile?.upazila.orEmpty() }
                .ifBlank { fieldSuggestions.defaultUpazila }
        )
    }
    var district by remember {
        mutableStateOf(
            initialChild?.district.orEmpty()
                .ifBlank { initialVillageProfile?.district.orEmpty() }
                .ifBlank { fieldSuggestions.defaultDistrict }
        )
    }
    var postManuallyEdited by remember { mutableStateOf(!initialChild?.post.isNullOrBlank()) }
    var unionManuallyEdited by remember { mutableStateOf(!initialChild?.union.isNullOrBlank()) }
    var upazilaManuallyEdited by remember { mutableStateOf(!initialChild?.upazila.isNullOrBlank()) }
    var districtManuallyEdited by remember { mutableStateOf(!initialChild?.district.isNullOrBlank()) }
    var villageAutoFillHint by remember { mutableStateOf<String?>(null) }
    var birthPlace by remember { mutableStateOf(initialChild?.birthPlace.orEmpty()) }
    var mobile by remember { mutableStateOf(bn(initialChild?.mobile.orEmpty())) }
    var addressNote by remember { mutableStateOf(initialChild?.addressNote.orEmpty()) }
    var religion by remember { mutableStateOf(initialChild?.religion?.ifBlank { "ইসলাম" } ?: "ইসলাম") }
    var gender by remember { mutableStateOf(initialChild?.gender ?: SurveyGender.UNKNOWN) }
    var genderManuallyEdited by remember {
        mutableStateOf((initialChild?.gender ?: SurveyGender.UNKNOWN) != SurveyGender.UNKNOWN)
    }
    var genderAutoDetected by remember { mutableStateOf(false) }
    var specialNeeds by remember { mutableStateOf(initialChild?.specialNeeds ?: SurveySpecialNeedsType.NONE) }
    var linkedStudentId by remember { mutableStateOf(initialChild?.linkedStudentId.orEmpty()) }

    val priorCarryOver = remember(initialChild?.id, initialSnapshot, workingDb, surveyYear, ownSchoolName, academicSessions, settings, students) {
        if (initialChild != null && initialSnapshot == null) {
            ChildSurveySmartAssist.resolvePriorYearPrefillForExistingChild(
                db = workingDb,
                child = initialChild,
                targetSurveyYear = surveyYear,
                ownSchoolName = ownSchoolName,
                academicSessions = academicSessions,
                settings = settings,
                currentStudents = students
            )
        } else null
    }

    var status by remember {
        mutableStateOf(
            initialSnapshot?.educationStatus
                ?: priorCarryOver?.status
                ?: SurveyEducationStatus.NOT_ENROLLED
        )
    }
    var autoStatusMode by remember { mutableStateOf(initialSnapshot == null) }
    var institutionName by remember {
        mutableStateOf(
            initialSnapshot?.institutionName?.takeIf { it.isNotBlank() }
                ?: priorCarryOver?.institutionName.orEmpty()
        )
    }
    var classLabel by remember {
        mutableStateOf(
            initialSnapshot?.classLabel?.ifBlank { priorCarryOver?.classLabel.orEmpty() }
                ?: priorCarryOver?.classLabel.orEmpty()
        )
    }
    var classProgressionOverride by remember { mutableStateOf(initialSnapshot?.classProgressionOverride.orEmpty()) }
    val preservedRollNo = remember(initialSnapshot) { initialSnapshot?.rollNo.orEmpty() }
    var activeCatchmentVillages by remember(catchmentVillages, yearConfig) {
        mutableStateOf(catchmentVillages.ifEmpty { yearConfig.catchmentVillages })
    }
    val effectiveCustomFieldDefs = remember(customFieldDefs, yearConfig) {
        customFieldDefs.ifEmpty { yearConfig.customFields }
    }
    val customValuesMap = remember(initialChild?.id) {
        mutableStateMapOf<String, String>().apply {
            initialChild?.customValues?.forEach { (k, v) -> put(k, v) }
        }
    }
    val todayEntryStr = remember { ChildSurveyEngine.todayEntryDateStr() }
    var attendsRegularly by remember {
        mutableStateOf(
            initialSnapshot?.attendsRegularly?.takeIf { it.isNotBlank() }
                ?: priorCarryOver?.attendsRegularly?.takeIf { it.isNotBlank() }
                ?: if (status == SurveyEducationStatus.OWN_SCHOOL || status == SurveyEducationStatus.OTHER_SCHOOL) "হ্যাঁ" else ""
        )
    }
    var dropoutReason by remember { mutableStateOf(initialSnapshot?.dropoutReason.orEmpty()) }
    val entryDate = remember(initialSnapshot, todayEntryStr) {
        initialSnapshot?.let { ChildSurveyEngine.resolveSnapshotEntryDate(it) }?.ifBlank { todayEntryStr }
            ?: todayEntryStr
    }
    var remarks by remember { mutableStateOf(initialSnapshot?.remarks.orEmpty()) }

    val startHhId = presetHouseholdId ?: initialChild?.householdId.orEmpty()
    val startHh = households.firstOrNull { it.id == startHhId }
    val initialExpectedMembers = remember(workingDb.children, initialChild?.id, startHh?.id) {
        if (initialChild != null) {
            ChildSurveyEngine.computeAutoHouseholdMembers(
                children = workingDb.children,
                fatherName = initialChild.fatherName,
                motherName = initialChild.motherName,
                village = initialChild.village,
                excludeChildId = initialChild.id,
                includeCurrentChild = true
            )
        } else {
            null
        }
    }
    var selectedHouseholdId by remember { mutableStateOf(startHhId) }
    var householdMembersManuallyEdited by remember {
        mutableStateOf(
            initialChild != null &&
                startHh != null &&
                initialExpectedMembers != null &&
                startHh.totalFamilyMembers != initialExpectedMembers
        )
    }
    var householdMembersText by remember {
        mutableStateOf(
            bn((startHh?.totalFamilyMembers ?: 3).toString())
        )
    }
    var householdNoText by remember { mutableStateOf(bn(startHh?.houseNo.orEmpty())) }
    var householdHeadManuallyEdited by remember {
        mutableStateOf(
            initialChild != null &&
                startHh != null &&
                startHh.headName.isNotBlank() &&
                !startHh.headName.trim().equals(initialChild.fatherName.trim(), ignoreCase = true)
        )
    }
    var householdHeadName by remember {
        mutableStateOf(
            startHh?.headName?.ifBlank { initialChild?.fatherName.orEmpty() }
                ?: initialChild?.fatherName.orEmpty()
        )
    }

    var showCandidatePicker by remember { mutableStateOf(false) }
    var showInlineSuggestions by remember { mutableStateOf(false) }
    var lastAppliedCandidateKey by remember { mutableStateOf<String?>(null) }
    var appliedPrevClassLabel by remember { mutableStateOf(priorCarryOver?.previousClassLabel.orEmpty()) }
    var dismissedAutoMatchKey by remember { mutableStateOf<String?>(null) }
    var autoFillBanner by remember { mutableStateOf<Pair<String, String>?>(null) }
    var undoAutoFillSnapshot by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showDobCalendar by remember { mutableStateOf(false) }

    var userTouchedEducationDuringScan by remember { mutableStateOf(false) }
    var userTouchedHouseholdDuringScan by remember { mutableStateOf(false) }
    var userTouchedVillageDuringScan by remember { mutableStateOf(false) }
    var userTouchedMobileDuringScan by remember { mutableStateOf(false) }

    // Accordion: only Group 1 is initially open; Groups 2, 3, 4 start collapsed
    var expandedGroup by remember { mutableIntStateOf(1) }

    // Detailed address hidden if complete, automatically open if incomplete
    var showFullAddressSection by remember {
        mutableStateOf(post.isBlank() || union.isBlank() || upazila.isBlank() || district.isBlank())
    }

    fun syncFullAddressVisibility() {
        val incomplete = post.isBlank() || union.isBlank() || upazila.isBlank() || district.isBlank()
        showFullAddressSection = incomplete
    }

    fun applyVillageAddressAutoFill(targetVillage: String) {
        val profile = ChildSurveySmartAssist.resolveAddressForVillage(targetVillage, fieldSuggestions)
        if (profile == null) {
            villageAutoFillHint = null
            return
        }
        var appliedAny = false
        if (!postManuallyEdited && profile.post.isNotBlank()) {
            post = profile.post
            appliedAny = true
        }
        if (!unionManuallyEdited && profile.union.isNotBlank()) {
            union = profile.union
            appliedAny = true
        }
        if (!upazilaManuallyEdited && profile.upazila.isNotBlank()) {
            upazila = profile.upazila
            appliedAny = true
        }
        if (!districtManuallyEdited && profile.district.isNotBlank()) {
            district = profile.district
            appliedAny = true
        }
        syncFullAddressVisibility()
        villageAutoFillHint = if (appliedAny) {
            "${profile.village} গ্রামের ডাকঘর, ইউনিয়ন, উপজেলা ও জেলা অটো বসেছে"
        } else null
    }

    fun onVillageChanged(nextVillage: String) {
        village = nextVillage
        applyVillageAddressAutoFill(nextVillage)
    }

    fun applyCandidateAutoFill(candidate: SurveyCrossSessionCandidate) {
        val prevName = name
        val prevNameEn = nameEn
        val prevFather = fatherName
        val prevFatherEn = fatherEn
        val prevMother = motherName
        val prevMotherEn = motherEn
        val prevDob = dob
        val prevAge = ageOverrideText
        val prevBrn = birthRegNo
        val prevGender = gender
        val prevGenderManual = genderManuallyEdited
        val prevGenderAuto = genderAutoDetected
        val prevSp = specialNeeds
        val prevReligion = religion
        val prevVillage = village
        val prevPost = post
        val prevUnion = union
        val prevUpazila = upazila
        val prevDistrict = district
        val prevBirthPlace = birthPlace
        val prevMobile = mobile
        val prevAddressNote = addressNote
        val prevLinkedId = linkedStudentId
        val prevStatus = status
        val prevInst = institutionName
        val prevCls = classLabel
        val prevClsOverride = classProgressionOverride
        val prevAppliedPrevCls = appliedPrevClassLabel
        val prevAttends = attendsRegularly
        val prevHhId = selectedHouseholdId
        val prevHhNo = householdNoText
        val prevHhMem = householdMembersText
        val prevHhMemManual = householdMembersManuallyEdited
        val prevHhHead = householdHeadName
        val prevHhHeadManual = householdHeadManuallyEdited

        undoAutoFillSnapshot = {
            name = prevName
            nameEn = prevNameEn
            fatherName = prevFather
            fatherEn = prevFatherEn
            motherName = prevMother
            motherEn = prevMotherEn
            dob = prevDob
            ageOverrideText = prevAge
            birthRegNo = prevBrn
            gender = prevGender
            genderManuallyEdited = prevGenderManual
            genderAutoDetected = prevGenderAuto
            specialNeeds = prevSp
            religion = prevReligion
            village = prevVillage
            post = prevPost
            union = prevUnion
            upazila = prevUpazila
            district = prevDistrict
            birthPlace = prevBirthPlace
            mobile = prevMobile
            addressNote = prevAddressNote
            linkedStudentId = prevLinkedId
            status = prevStatus
            institutionName = prevInst
            classLabel = prevCls
            classProgressionOverride = prevClsOverride
            appliedPrevClassLabel = prevAppliedPrevCls
            attendsRegularly = prevAttends
            selectedHouseholdId = prevHhId
            householdNoText = prevHhNo
            householdMembersText = prevHhMem
            householdMembersManuallyEdited = prevHhMemManual
            householdHeadName = prevHhHead
            householdHeadManuallyEdited = prevHhHeadManual
            lastAppliedCandidateKey = null
            autoFillBanner = null
            undoAutoFillSnapshot = null
        }

        val plan = ChildSurveySmartAssist.buildAutoFillPlan(
            candidate = candidate,
            targetSurveyYear = surveyYear,
            ownSchoolName = ownSchoolName,
            currentClassLabel = classLabel,
            currentRollNo = preservedRollNo,
            currentStatus = status,
            currentInstitutionName = institutionName,
            currentAttendsRegularly = attendsRegularly
        )
        name = plan.name
        if (plan.nameEn.isNotBlank()) nameEn = plan.nameEn
        if (plan.fatherName.isNotBlank()) fatherName = plan.fatherName
        if (plan.fatherEn.isNotBlank()) fatherEn = plan.fatherEn
        if (plan.motherName.isNotBlank()) motherName = plan.motherName
        if (plan.motherEn.isNotBlank()) motherEn = plan.motherEn
        if (plan.dob.isNotBlank()) dob = bn(plan.dob)
        ageOverrideText = plan.ageYearsOverride?.let { bn(it.toString()) }.orEmpty()
        if (plan.birthRegNo.isNotBlank()) birthRegNo = bn(plan.birthRegNo)
        val resolvedPlanGender = if (plan.gender != SurveyGender.UNKNOWN) {
            plan.gender
        } else {
            ChildSurveySmartAssist.inferGenderFromName(plan.name, plan.nameEn)
        }
        if (resolvedPlanGender != SurveyGender.UNKNOWN) {
            gender = resolvedPlanGender
            genderManuallyEdited = plan.gender != SurveyGender.UNKNOWN
            genderAutoDetected = plan.gender == SurveyGender.UNKNOWN
        }
        if (plan.specialNeeds != SurveySpecialNeedsType.NONE) specialNeeds = plan.specialNeeds
        if (plan.religion.isNotBlank()) religion = plan.religion
        if (plan.village.isNotBlank()) village = plan.village
        if (plan.post.isNotBlank()) post = plan.post
        if (plan.union.isNotBlank()) union = plan.union
        if (plan.upazila.isNotBlank()) upazila = plan.upazila
        if (plan.district.isNotBlank()) district = plan.district
        if (plan.village.isNotBlank()) {
            val vp = ChildSurveySmartAssist.resolveAddressForVillage(plan.village, fieldSuggestions)
            if (vp != null) {
                if (plan.post.isBlank() && vp.post.isNotBlank()) post = vp.post
                if (plan.union.isBlank() && vp.union.isNotBlank()) union = vp.union
                if (plan.upazila.isBlank() && vp.upazila.isNotBlank()) upazila = vp.upazila
                if (plan.district.isBlank() && vp.district.isNotBlank()) district = vp.district
            }
        }
        if (plan.birthPlace.isNotBlank()) birthPlace = plan.birthPlace
        if (plan.mobile.isNotBlank()) mobile = bn(plan.mobile)
        if (plan.addressNote.isNotBlank()) addressNote = plan.addressNote
        if (plan.linkedStudentId.isNotBlank()) linkedStudentId = plan.linkedStudentId

        autoStatusMode = true
        status = plan.educationStatus
        institutionName = plan.institutionName
        classLabel = plan.classLabel
        classProgressionOverride = ""
        appliedPrevClassLabel = plan.previousClassLabel
        attendsRegularly = plan.attendsRegularly

        if (plan.householdId.isNotBlank() && selectedHouseholdId.isBlank()) {
            selectedHouseholdId = plan.householdId
            if (plan.householdNo.isNotBlank()) householdNoText = bn(plan.householdNo)
            val autoExpected = ChildSurveyEngine.computeAutoHouseholdMembers(
                children = workingDb.children,
                fatherName = plan.fatherName,
                motherName = plan.motherName,
                village = plan.village,
                excludeChildId = initialChild?.id,
                includeCurrentChild = true
            )
            val savedMembers = plan.householdMembers
            if (savedMembers != null && savedMembers != autoExpected) {
                householdMembersManuallyEdited = true
                householdMembersText = bn(savedMembers.toString())
            } else {
                householdMembersManuallyEdited = false
                householdMembersText = bn(autoExpected.toString())
            }
            if (plan.householdHeadName.isNotBlank() && !plan.householdHeadName.trim().equals(plan.fatherName.trim(), ignoreCase = true)) {
                householdHeadName = plan.householdHeadName
                householdHeadManuallyEdited = true
            } else {
                householdHeadManuallyEdited = false
                householdHeadName = plan.fatherName.trim()
            }
        } else if (plan.householdHeadName.isNotBlank() && householdHeadName.isBlank()) {
            householdHeadName = plan.householdHeadName
        }

        syncFullAddressVisibility()

        lastAppliedCandidateKey = candidate.key
        showInlineSuggestions = false
        autoFillBanner = plan.sourceSummaryBn to plan.excludedFieldsNoteBn
    }

    fun applyBirthCertPrefill(
        prefill: SurveyBirthCertPrefill,
        fromBackgroundScan: Boolean = false
    ) {
        if (prefill.name.isNotBlank()) name = prefill.name
        if (prefill.nameEn.isNotBlank()) nameEn = prefill.nameEn
        if (prefill.fatherName.isNotBlank()) fatherName = prefill.fatherName
        if (prefill.fatherEn.isNotBlank()) fatherEn = prefill.fatherEn
        if (prefill.motherName.isNotBlank()) motherName = prefill.motherName
        if (prefill.motherEn.isNotBlank()) motherEn = prefill.motherEn
        if (prefill.dob.isNotBlank()) dob = bn(prefill.dob)
        if (prefill.birthRegNo.isNotBlank()) birthRegNo = bn(prefill.birthRegNo)

        if (!fromBackgroundScan || !genderManuallyEdited) {
            val resolvedPrefillGender = if (prefill.gender != SurveyGender.UNKNOWN) {
                prefill.gender
            } else {
                ChildSurveySmartAssist.inferGenderFromName(prefill.name, prefill.nameEn)
            }
            if (resolvedPrefillGender != SurveyGender.UNKNOWN) {
                gender = resolvedPrefillGender
                genderManuallyEdited = prefill.gender != SurveyGender.UNKNOWN
                genderAutoDetected = prefill.gender == SurveyGender.UNKNOWN
            }
        }

        val canUpdateVillage = !fromBackgroundScan || (!userTouchedVillageDuringScan && village.isBlank())
        if (prefill.village.isNotBlank() && canUpdateVillage) {
            village = prefill.village
        }
        if (prefill.post.isNotBlank() && (!fromBackgroundScan || !postManuallyEdited)) post = prefill.post
        if (prefill.union.isNotBlank() && (!fromBackgroundScan || !unionManuallyEdited)) union = prefill.union
        if (prefill.upazila.isNotBlank() && (!fromBackgroundScan || !upazilaManuallyEdited)) upazila = prefill.upazila
        if (prefill.district.isNotBlank() && (!fromBackgroundScan || !districtManuallyEdited)) district = prefill.district
        val targetVillageForProfile = prefill.village.ifBlank { if (canUpdateVillage) village else "" }
        if (targetVillageForProfile.isNotBlank()) {
            val vp = ChildSurveySmartAssist.resolveAddressForVillage(targetVillageForProfile, fieldSuggestions)
            if (vp != null) {
                if (prefill.post.isBlank() && !postManuallyEdited && vp.post.isNotBlank()) post = vp.post
                if (prefill.union.isBlank() && !unionManuallyEdited && vp.union.isNotBlank()) union = vp.union
                if (prefill.upazila.isBlank() && !upazilaManuallyEdited && vp.upazila.isNotBlank()) upazila = vp.upazila
                if (prefill.district.isBlank() && !districtManuallyEdited && vp.district.isNotBlank()) district = vp.district
            }
        }
        if (prefill.birthPlace.isNotBlank()) birthPlace = prefill.birthPlace
        if (!fromBackgroundScan && prefill.religion.isNotBlank()) religion = prefill.religion
        if (prefill.mobile.isNotBlank() && (!fromBackgroundScan || (!userTouchedMobileDuringScan && mobile.isBlank()))) {
            mobile = bn(prefill.mobile)
        }
        if (prefill.matchedStudentId.isNotBlank() && linkedStudentId.isBlank()) {
            linkedStudentId = prefill.matchedStudentId
        }

        syncFullAddressVisibility()
        showInlineSuggestions = false

        val matchedCand = prefill.matchedStudentId.takeIf { it.isNotBlank() }?.let { stuId ->
            crossSessionCandidates.firstOrNull { it.linkedStudentId == stuId }
        } ?: ChildSurveySmartAssist.findExactAutoMatch(
            candidates = crossSessionCandidates,
            name = prefill.name,
            fatherName = prefill.fatherName,
            birthRegNo = prefill.birthRegNo
        )

        if (matchedCand != null) {
            val plan = ChildSurveySmartAssist.buildAutoFillPlan(
                candidate = matchedCand,
                targetSurveyYear = surveyYear,
                ownSchoolName = ownSchoolName,
                currentClassLabel = classLabel,
                currentRollNo = preservedRollNo,
                currentStatus = status,
                currentInstitutionName = institutionName,
                currentAttendsRegularly = attendsRegularly
            )
            if (!fromBackgroundScan || (!userTouchedEducationDuringScan && classLabel.isBlank() && institutionName.isBlank())) {
                autoStatusMode = true
                status = plan.educationStatus
                if (plan.institutionName.isNotBlank()) institutionName = plan.institutionName
                if (plan.classLabel.isNotBlank()) classLabel = plan.classLabel
                if (plan.previousClassLabel.isNotBlank()) appliedPrevClassLabel = plan.previousClassLabel
                if (plan.attendsRegularly.isNotBlank()) attendsRegularly = plan.attendsRegularly
            }
            if (mobile.isBlank() && plan.mobile.isNotBlank() && (!fromBackgroundScan || !userTouchedMobileDuringScan)) {
                mobile = bn(plan.mobile)
            }
            if (village.isBlank() && plan.village.isNotBlank() && (!fromBackgroundScan || !userTouchedVillageDuringScan)) {
                village = plan.village
            }
            if (plan.householdId.isNotBlank() && selectedHouseholdId.isBlank() && !userTouchedHouseholdDuringScan) {
                selectedHouseholdId = plan.householdId
                if (plan.householdNo.isNotBlank()) householdNoText = bn(plan.householdNo)
                if (plan.householdHeadName.isNotBlank() && !plan.householdHeadName.trim().equals(fatherName.trim(), ignoreCase = true)) {
                    householdHeadName = plan.householdHeadName
                    householdHeadManuallyEdited = true
                }
            }
            if (plan.linkedStudentId.isNotBlank()) linkedStudentId = plan.linkedStudentId
            lastAppliedCandidateKey = matchedCand.key
            autoFillBanner = "জন্ম নিবন্ধন + ${plan.sourceSummaryBn}" to plan.excludedFieldsNoteBn
        } else {
            autoFillBanner = if (fromBackgroundScan) {
                "জন্ম নিবন্ধন (ব্যাকগ্রাউন্ড স্ক্যান) থেকে তথ্য বসেছে" to "উপরের স্ক্যান কার্ডে কোনো সতর্কতা আছে কি না দেখে নিন এবং সংরক্ষণ করুন।"
            } else {
                "জন্ম নিবন্ধন সনদ থেকে তথ্য বসানো হয়েছে" to "প্রয়োজনে শ্রেণি, খানা ও শিক্ষা অবস্থা যাচাই করে সংরক্ষণ করুন।"
            }
        }
    }

    fun applySiblingFamilyPrefill(
        prefill: SurveySiblingFamilyPrefill,
        keepExistingPersonal: Boolean,
        clearSearchedName: Boolean = false
    ) {
        val prevName = name
        val prevNameEn = nameEn
        val prevFather = fatherName
        val prevFatherEn = fatherEn
        val prevMother = motherName
        val prevMotherEn = motherEn
        val prevDob = dob
        val prevAge = ageOverrideText
        val prevBrn = birthRegNo
        val prevGender = gender
        val prevGenderManual = genderManuallyEdited
        val prevGenderAuto = genderAutoDetected
        val prevSp = specialNeeds
        val prevReligion = religion
        val prevBirthPlace = birthPlace
        val prevLinkedId = linkedStudentId
        val prevStatus = status
        val prevAutoStatus = autoStatusMode
        val prevInst = institutionName
        val prevCls = classLabel
        val prevClsOverride = classProgressionOverride
        val prevAppliedPrevCls = appliedPrevClassLabel
        val prevAttends = attendsRegularly
        val prevDropoutReason = dropoutReason
        val prevRemarks = remarks
        val prevLastCandKey = lastAppliedCandidateKey
        val prevMobile = mobile
        val prevVillage = village
        val prevPost = post
        val prevUnion = union
        val prevUpazila = upazila
        val prevDistrict = district
        val prevAddressNote = addressNote
        val prevHhId = selectedHouseholdId
        val prevHhNo = householdNoText
        val prevHhMem = householdMembersText
        val prevHhMemManual = householdMembersManuallyEdited
        val prevHhHead = householdHeadName
        val prevHhHeadManual = householdHeadManuallyEdited

        undoAutoFillSnapshot = {
            name = prevName
            nameEn = prevNameEn
            fatherName = prevFather
            fatherEn = prevFatherEn
            motherName = prevMother
            motherEn = prevMotherEn
            dob = prevDob
            ageOverrideText = prevAge
            birthRegNo = prevBrn
            gender = prevGender
            genderManuallyEdited = prevGenderManual
            genderAutoDetected = prevGenderAuto
            specialNeeds = prevSp
            religion = prevReligion
            birthPlace = prevBirthPlace
            linkedStudentId = prevLinkedId
            status = prevStatus
            autoStatusMode = prevAutoStatus
            institutionName = prevInst
            classLabel = prevCls
            classProgressionOverride = prevClsOverride
            appliedPrevClassLabel = prevAppliedPrevCls
            attendsRegularly = prevAttends
            dropoutReason = prevDropoutReason
            remarks = prevRemarks
            lastAppliedCandidateKey = prevLastCandKey
            mobile = prevMobile
            village = prevVillage
            post = prevPost
            union = prevUnion
            upazila = prevUpazila
            district = prevDistrict
            addressNote = prevAddressNote
            selectedHouseholdId = prevHhId
            householdNoText = prevHhNo
            householdMembersText = prevHhMem
            householdMembersManuallyEdited = prevHhMemManual
            householdHeadName = prevHhHead
            householdHeadManuallyEdited = prevHhHeadManual
            autoFillBanner = null
            undoAutoFillSnapshot = null
        }

        // ভাই/বোন বাছাই করলে ব্যক্তিগত তথ্য (নাম/ইংরেজি নাম/জন্মতারিখ/বয়স/BRN/লিঙ্গ/শ্রেণি/প্রতিষ্ঠান) পরিষ্কার থাকবে
        val cleanTypedName = ChildSurveyEngine.normalizePersonToken(name)
        val cleanSourceName = ChildSurveyEngine.normalizePersonToken(prefill.sourceChildName)
        val nameMatchesSibling = cleanTypedName.isNotBlank() && cleanSourceName.isNotBlank() && (
            cleanSourceName.contains(cleanTypedName) || cleanTypedName.contains(cleanSourceName)
        )
        if (!keepExistingPersonal || clearSearchedName || nameMatchesSibling || lastAppliedCandidateKey != null) {
            name = ""
        }
        if (!keepExistingPersonal || clearSearchedName || lastAppliedCandidateKey != null) {
            nameEn = ""
            dob = ""
            ageOverrideText = ""
            birthRegNo = ""
            gender = SurveyGender.UNKNOWN
            genderManuallyEdited = false
            genderAutoDetected = false
            specialNeeds = SurveySpecialNeedsType.NONE
            birthPlace = ""
            linkedStudentId = ""
            autoStatusMode = true
            status = SurveyEducationStatus.NOT_ENROLLED
            institutionName = ""
            classLabel = ""
            classProgressionOverride = ""
            appliedPrevClassLabel = ""
            attendsRegularly = ""
            dropoutReason = ""
            remarks = ""
            customValuesMap.clear()
            lastAppliedCandidateKey = null
        }

        fatherName = prefill.fatherName
        fatherEn = prefill.fatherEn
        motherName = prefill.motherName
        motherEn = prefill.motherEn
        if (prefill.religion.isNotBlank()) religion = prefill.religion
        mobile = bn(prefill.mobile)
        village = prefill.village
        if (prefill.post.isNotBlank()) {
            post = prefill.post
            postManuallyEdited = true
        }
        if (prefill.union.isNotBlank()) {
            union = prefill.union
            unionManuallyEdited = true
        }
        if (prefill.upazila.isNotBlank()) {
            upazila = prefill.upazila
            upazilaManuallyEdited = true
        }
        if (prefill.district.isNotBlank()) {
            district = prefill.district
            districtManuallyEdited = true
        }
        if (prefill.village.isNotBlank()) {
            val vp = ChildSurveySmartAssist.resolveAddressForVillage(prefill.village, fieldSuggestions)
            if (vp != null) {
                if (prefill.post.isBlank() && vp.post.isNotBlank()) post = vp.post
                if (prefill.union.isBlank() && vp.union.isNotBlank()) union = vp.union
                if (prefill.upazila.isBlank() && vp.upazila.isNotBlank()) upazila = vp.upazila
                if (prefill.district.isBlank() && vp.district.isNotBlank()) district = vp.district
            }
        }
        addressNote = prefill.addressNote

        if (prefill.householdId.isNotBlank()) {
            selectedHouseholdId = prefill.householdId
        }
        householdNoText = bn(prefill.householdNo)
        householdMembersManuallyEdited = false
        householdHeadManuallyEdited = false
        if (prefill.fatherName.isNotBlank()) {
            householdHeadName = prefill.fatherName.trim()
        } else if (prefill.householdHeadName.isNotBlank()) {
            householdHeadName = prefill.householdHeadName
        }

        syncFullAddressVisibility()
        showInlineSuggestions = false
        autoFillBanner = prefill.sourceLabelBn.ifBlank { "পরিবার ও ঠিকানা বসেছে" } to
            "শুধু পিতা-মাতা, মোবাইল, খানা ও ঠিকানা বসেছে; নতুন শিশুর নাম, লিঙ্গ, জন্মতারিখ ও শিক্ষা অবস্থা দিন।"
    }

    val birthCertController = rememberSurveyBirthCertController(
        students = students,
        settings = settings,
        onExtractionReady = { cert, dup, fromBg ->
            val prefill = ChildSurveySmartAssist.fromExtractedBirthCert(
                cert = cert,
                religion = religion,
                mobile = mobile,
                matchedStudentId = dup?.id
            )
            applyBirthCertPrefill(prefill, fromBackgroundScan = fromBg)
        }
    )

    LaunchedEffect(initialPendingBirthCertScan?.scanToken) {
        val pending = initialPendingBirthCertScan ?: return@LaunchedEffect
        birthCertController.loadAndScanInBackground(
            uri = pending.uri,
            fromDocumentScanner = pending.fromDocumentScanner
        )
    }

    LaunchedEffect(initialBirthCertPrefill) {
        if (initialBirthCertPrefill != null) {
            applyBirthCertPrefill(initialBirthCertPrefill)
        }
    }

    LaunchedEffect(initialSiblingPrefill) {
        if (initialSiblingPrefill != null && initialBirthCertPrefill == null && initialPendingBirthCertScan == null) {
            applySiblingFamilyPrefill(initialSiblingPrefill, keepExistingPersonal = false)
        }
    }

    val allSearchMatches = remember(crossSessionCandidates, name, showInlineSuggestions) {
        if (!showInlineSuggestions || name.trim().isEmpty()) emptyList()
        else ChildSurveySmartAssist.searchCandidates(crossSessionCandidates, name, limit = 60)
    }

    val liveExactMatch = remember(crossSessionCandidates, name, fatherName, birthRegNo, lastAppliedCandidateKey, dismissedAutoMatchKey) {
        val hit = ChildSurveySmartAssist.findExactAutoMatch(
            candidates = crossSessionCandidates,
            name = name,
            fatherName = fatherName,
            birthRegNo = birthRegNo
        )
        if (hit != null && hit.key != lastAppliedCandidateKey && hit.key != dismissedAutoMatchKey) hit else null
    }

    LaunchedEffect(liveExactMatch?.key, birthRegNo) {
        val hit = liveExactMatch ?: return@LaunchedEffect
        val brnDigits = fromBn(birthRegNo).filter { it.isDigit() }
        if (brnDigits.length >= 10 && initialChild == null && fatherName.isBlank() && motherName.isBlank()) {
            applyCandidateAutoFill(hit)
        }
    }

    val ageCutoffStr = yearConfig.ageCutoffDate
    val ageState = remember(dob, ageOverrideText, ageCutoffStr, surveyYear) {
        resolveSurveyAgeFieldState(
            dobRaw = dob,
            manualAgeText = ageOverrideText,
            cutoffDateRaw = ageCutoffStr,
            surveyYear = surveyYear
        )
    }
    val computedDobAge = ageState.computedAgeYears
    val effectiveAgeYears = computedDobAge ?: fromBn(ageOverrideText).toIntOrNull()

    val prevYearStatus = remember(workingDb, initialChild?.id, surveyYear) {
        initialChild?.id?.let { cid ->
            workingDb.snapshots
                .filter { it.childId == cid && it.surveyYear < surveyYear }
                .maxByOrNull { it.surveyYear }
                ?.educationStatus
        }
    }

    LaunchedEffect(
        autoStatusMode,
        institutionName,
        classLabel,
        dropoutReason,
        effectiveAgeYears,
        ownSchoolName,
        admissionAges,
        prevYearStatus
    ) {
        if (autoStatusMode) {
            status = ChildSurveySmartAssist.inferEducationStatus(
                institutionName = institutionName,
                ownSchoolName = ownSchoolName,
                classLabel = classLabel,
                dropoutReason = dropoutReason,
                previousYearStatus = prevYearStatus,
                hasLinkedOwnStudent = false,
                ageYears = effectiveAgeYears,
                admissionAges = admissionAges
            )
        }
    }

    val autoEnrollmentSource = remember(village, activeCatchmentVillages) {
        ChildSurveySmartAssist.resolveEnrollmentSourceForVillage(village, activeCatchmentVillages)
    }

    val matchingFamilyChildrenCount = remember(workingDb.children, fatherName, motherName, village, initialChild?.id) {
        ChildSurveyEngine.countMatchingFamilyChildren(
            children = workingDb.children,
            fatherName = fatherName,
            motherName = motherName,
            village = village,
            excludeChildId = initialChild?.id
        )
    }
    val autoHouseholdMembers = remember(matchingFamilyChildrenCount) {
        (2 + matchingFamilyChildrenCount + 1).coerceIn(1, 50)
    }
    LaunchedEffect(name, nameEn, genderManuallyEdited) {
        if (!genderManuallyEdited) {
            val detected = ChildSurveySmartAssist.inferGenderFromName(name, nameEn)
            if (detected != SurveyGender.UNKNOWN) {
                gender = detected
                genderAutoDetected = true
            } else if (genderAutoDetected) {
                gender = SurveyGender.UNKNOWN
                genderAutoDetected = false
            }
        }
    }
    LaunchedEffect(fatherName, householdHeadManuallyEdited) {
        if (!householdHeadManuallyEdited) {
            householdHeadName = fatherName.trim()
        }
    }
    LaunchedEffect(autoHouseholdMembers, householdMembersManuallyEdited) {
        if (!householdMembersManuallyEdited) {
            householdMembersText = bn(autoHouseholdMembers.toString())
        }
    }

    val classProgression = remember(
        workingDb,
        initialChild?.id,
        linkedStudentId,
        surveyYear,
        classLabel,
        classProgressionOverride,
        initialSnapshot?.isRepeater,
        academicSessions,
        settings,
        appliedPrevClassLabel,
        name,
        fatherName,
        students
    ) {
        ChildSurveySmartAssist.resolveClassProgression(
            db = workingDb,
            childId = initialChild?.id,
            linkedStudentId = linkedStudentId,
            targetSurveyYear = surveyYear,
            currentClassLabel = classLabel,
            manualOverride = classProgressionOverride,
            isRepeaterFlag = initialSnapshot?.isRepeater == true && initialSnapshot.classLabel == classLabel,
            academicSessions = academicSessions,
            settings = settings,
            fallbackPreviousClassLabel = appliedPrevClassLabel,
            childNameFallback = name,
            fatherNameFallback = fatherName,
            currentStudents = students
        )
    }
    val resolvedIsRepeater = classProgression.status == SurveyClassProgressionStatus.SAME_CLASS

    val duplicateMatch = remember(
        workingDb,
        surveyYear,
        initialChild?.id,
        name,
        fatherName,
        motherName,
        dob,
        birthRegNo,
        village
    ) {
        ChildSurveySmartAssist.findDuplicateChild(
            db = workingDb,
            targetSurveyYear = surveyYear,
            excludeChildId = initialChild?.id,
            name = name,
            fatherName = fatherName,
            motherName = motherName,
            dob = dob,
            birthRegNo = birthRegNo,
            village = village
        )
    }

    val classQuickOptions = remember { listOf("প্রাক-প্রাথমিক", "১ম", "২য়", "৩য়", "৪র্থ", "৫ম", "৬ষ্ঠ", "৭ম", "৮ম", "Hold") }
    val attendanceOptions = remember { listOf("হ্যাঁ", "না", "প্রযোজ্য নয়") }
    val religionOptions = remember(religion) {
        (RELIGIONS + listOf("অন্যান্য", religion.trim())).map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    }

    fun toggleVillageCatchment(targetVillage: String) {
        val clean = targetVillage.trim()
        if (clean.isEmpty()) return
        val exists = activeCatchmentVillages.any { it.trim().equals(clean, ignoreCase = true) }
        val next = if (exists) {
            activeCatchmentVillages.filterNot { it.trim().equals(clean, ignoreCase = true) }
        } else {
            (activeCatchmentVillages + clean).distinct()
        }
        activeCatchmentVillages = next
        onUpdateCatchmentVillages?.invoke(next)
    }

    fun submitSave(addAnotherSibling: Boolean = false) {
        val cleanName = name.trim()
        if (cleanName.isEmpty() || duplicateMatch != null) return
        val childId = initialChild?.id ?: "srv_${System.currentTimeMillis().toString().takeLast(6)}"
        val memberCount = fromBn(householdMembersText).toIntOrNull()?.coerceIn(1, 50) ?: autoHouseholdMembers
        val resolvedHeadName = householdHeadName.trim()
            .ifBlank { fatherName.trim() }
            .ifBlank { motherName.trim() }
            .ifBlank { cleanName }
        val resolvedUpazila = upazila.trim().ifBlank { DEFAULT_UPAZILA }
        val resolvedDistrict = district.trim().ifBlank { DEFAULT_DISTRICT }
        val matchedExistingHhId = selectedHouseholdId.ifBlank {
            ChildSurveyEngine.findMatchingHouseholdIdByFamily(
                existing = households,
                children = workingDb.children,
                fatherName = fatherName,
                motherName = motherName,
                village = village
            ).orEmpty()
        }
        val targetHhId: String
        val hhObj: SurveyHousehold?
        if (matchedExistingHhId.isNotBlank()) {
            targetHhId = matchedExistingHhId
            val prevHh = households.firstOrNull { it.id == matchedExistingHhId }
            hhObj = prevHh?.copy(
                houseNo = fromBn(householdNoText.trim()).ifBlank { prevHh.houseNo },
                headName = resolvedHeadName.ifBlank { prevHh.headName },
                village = village.trim().ifBlank { prevHh.village },
                union = union.trim().ifBlank { prevHh.union },
                upazila = resolvedUpazila,
                district = resolvedDistrict,
                mobile = fromBn(mobile.trim()).ifBlank { prevHh.mobile },
                addressNote = addressNote.trim().ifBlank { prevHh.addressNote },
                totalFamilyMembers = memberCount,
                isCatchmentArea = autoEnrollmentSource == SurveyEnrollmentSource.IN_CATCHMENT_SURVEY,
                updatedAtMs = System.currentTimeMillis()
            )
        } else {
            val generatedHhId = "hh_${System.currentTimeMillis().toString().takeLast(6)}"
            targetHhId = generatedHhId
            hhObj = SurveyHousehold(
                id = generatedHhId,
                houseNo = fromBn(householdNoText.trim()),
                headName = resolvedHeadName,
                village = village.trim(),
                union = union.trim(),
                upazila = resolvedUpazila,
                district = resolvedDistrict,
                mobile = fromBn(mobile.trim()),
                addressNote = addressNote.trim(),
                totalFamilyMembers = memberCount,
                isCatchmentArea = autoEnrollmentSource == SurveyEnrollmentSource.IN_CATCHMENT_SURVEY
            )
        }

        val cleanedCustomValues = customValuesMap.entries
            .mapNotNull { (k, v) -> v.trim().takeIf { it.isNotEmpty() }?.let { k to it } }
            .toMap()

        val nextChild = SurveyChildRecord(
            id = childId,
            householdId = targetHhId,
            name = cleanName,
            nameEn = nameEn.trim(),
            fatherName = fatherName.trim(),
            fatherEn = fatherEn.trim(),
            motherName = motherName.trim(),
            motherEn = motherEn.trim(),
            dob = fromBn(dob.trim()),
            birthRegNo = fromBn(birthRegNo.trim()),
            gender = gender,
            specialNeeds = specialNeeds,
            religion = religion.trim().ifBlank { "ইসলাম" },
            village = village.trim(),
            post = post.trim(),
            union = union.trim(),
            upazila = resolvedUpazila,
            district = resolvedDistrict,
            birthPlace = birthPlace.trim(),
            mobile = fromBn(mobile.trim()),
            addressNote = addressNote.trim(),
            linkedStudentId = linkedStudentId.trim(),
            createdYear = initialChild?.createdYear ?: surveyYear,
            customValues = cleanedCustomValues
        )
        val nextSnap = SurveyYearSnapshot(
            snapshotId = initialSnapshot?.snapshotId ?: "${surveyYear}_$childId",
            childId = childId,
            surveyYear = surveyYear,
            ageYearsOverride = if (computedDobAge != null) null else fromBn(ageOverrideText).toIntOrNull(),
            educationStatus = status,
            institutionName = if (status == SurveyEducationStatus.OWN_SCHOOL) {
                institutionName.trim().ifBlank { ownSchoolName }
            } else {
                institutionName.trim()
            },
            classLabel = classLabel.trim(),
            rollNo = preservedRollNo,
            enrollmentSource = autoEnrollmentSource,
            isRepeater = resolvedIsRepeater,
            attendsRegularly = attendsRegularly.trim(),
            dropoutReason = dropoutReason.trim(),
            entryDate = entryDate,
            remarks = remarks.trim(),
            confirmedAtMs = System.currentTimeMillis(),
            classProgressionOverride = classProgressionOverride
        )
        birthCertController.markImageConfirmedIfPresent(cleanName)
        if (addAnotherSibling && onSaveAndAddSibling != null) {
            val nextSiblingPrefill = ChildSurveySmartAssist.familyPrefillFromChild(nextChild, hhObj)
            onSaveAndAddSibling(nextChild, nextSnap, hhObj, nextSiblingPrefill)
        } else {
            onSave(nextChild, nextSnap, hhObj)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler { onDismiss() }

        Surface(
            modifier = Modifier
                .fillMaxWidth(0.98f)
                .widthIn(max = 860.dp)
                .heightIn(max = 860.dp)
                .imePadding(),
            shape = RoundedCornerShape(18.dp),
            color = SurveyThemeTokens.cardTonalSurface(),
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder())
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Surface(
                    color = SurveyThemeTokens.headerSurface(),
                    border = BorderStroke(0.5.dp, SurveyThemeTokens.cardBorder())
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (initialChild == null) "নতুন শিশু ও তথ্য যোগ" else "শিশুর তথ্য সম্পাদনা",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.5.sp,
                                color = SlateText
                            )
                            Text(
                                text = "জরিপ বছর: ${bn(surveyYear.toString())} • ধাপ অনুযায়ী তথ্য পূরণ করুন",
                                fontSize = 11.sp,
                                color = TealDark
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateMuted)
                        }
                    }
                }

                // Scrollable Body
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                ) {
                    val isWide = maxWidth >= 500.dp
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SurveyBirthCertScanCard(
                            controller = birthCertController,
                            settings = settings,
                            onOpenAiSettings = {
                                onDismiss()
                                onOpenAiSettings?.invoke()
                            }
                        )

                        autoFillBanner?.let { (srcTitle, excludedNote) ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = TealSoft.copy(alpha = 0.65f)),
                                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = TealDark, modifier = Modifier.size(16.dp))
                                        Text(
                                            srcTitle,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TealDark,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (undoAutoFillSnapshot != null) {
                                            TextButton(
                                                onClick = { undoAutoFillSnapshot?.invoke() },
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                                modifier = Modifier.defaultMinSize(minHeight = 32.dp)
                                            ) {
                                                Text("ফিরুন", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        IconButton(
                                            onClick = { autoFillBanner = null },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Text(excludedNote, fontSize = 10.5.sp, color = SlateText)
                                }
                            }
                        }

                        duplicateMatch?.let { dup ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = RoseBg),
                                border = BorderStroke(1.2.dp, RoseDanger.copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("survey_duplicate_warning_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.WarningAmber,
                                            contentDescription = null,
                                            tint = RoseDanger,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            "ডুপ্লিকেট এন্ট্রি অনুমোদিত নয়",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = RoseDanger,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Text(
                                        "\"${dup.child.name}\" (${dup.reasonBn}) ইতোমধ্যে জরিপে সংরক্ষিত আছে। নতুন করে ডুপ্লিকেট যোগ করা যাবে না।",
                                        fontSize = 12.sp,
                                        color = SlateText,
                                        lineHeight = 16.sp
                                    )
                                    if (onOpenExistingChild != null) {
                                        OutlinedButton(
                                            onClick = { onOpenExistingChild(dup.child) },
                                            border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.65f)),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseDanger),
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 40.dp)
                                                .testTag("survey_open_existing_duplicate_btn")
                                        ) {
                                            Text("বিদ্যমান শিশুর তথ্য খুলুন", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        val group1Summary = buildList {
                            if (name.isNotBlank()) add(name.trim())
                            effectiveAgeYears?.let { add("${bn(it.toString())} বছর") }
                            if (fatherName.isNotBlank()) add("পিতা: ${fatherName.trim()}")
                        }.joinToString(" • ")

                        // গ্রুপ ১: ব্যক্তিগত তথ্য (প্রথমে ওপেন; অন্য গ্রুপ খুললে ক্লোজ হবে)
                        SurveyDialogSectionCard(
                            title = "গ্রুপ ১: ব্যক্তিগত তথ্য",
                            summary = group1Summary,
                            icon = Icons.Rounded.Person,
                            accent = TealPrimary,
                            expanded = expandedGroup == 1,
                            onToggle = { expandedGroup = if (expandedGroup == 1) 0 else 1 },
                            headerTestTag = "survey_group_header_1"
                        ) {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { next ->
                                    name = next
                                    showInlineSuggestions = next.trim().isNotEmpty()
                                    if (lastAppliedCandidateKey != null && next.trim().isEmpty()) {
                                        lastAppliedCandidateKey = null
                                    }
                                },
                                label = { Text("শিশুর নাম *") },
                                placeholder = { Text("নাম লিখলেই সকল সেশন/জরিপ থেকে খুঁজবে...", fontSize = 12.sp) },
                                trailingIcon = {
                                    if (crossSessionCandidates.isNotEmpty()) {
                                        IconButton(
                                            onClick = { showCandidatePicker = true },
                                            modifier = Modifier
                                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                .testTag("survey_open_name_picker_btn")
                                        ) {
                                            Icon(
                                                Icons.Rounded.Search,
                                                contentDescription = "সকল সেশন থেকে খুঁজুন",
                                                tint = TealPrimary
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("survey_child_name_input")
                            )

                            if (showInlineSuggestions && allSearchMatches.isNotEmpty()) {
                                SurveyInlineSuggestionCard(
                                    matches = allSearchMatches.take(5),
                                    totalMatchCount = allSearchMatches.size,
                                    onSelectCandidate = { cand -> applyCandidateAutoFill(cand) },
                                    onSelectSibling = { cand ->
                                        applySiblingFamilyPrefill(
                                            ChildSurveySmartAssist.familyPrefillFromCandidate(cand),
                                            keepExistingPersonal = false,
                                            clearSearchedName = true
                                        )
                                    },
                                    onOpenFullPicker = { showCandidatePicker = true },
                                    onDismiss = { showInlineSuggestions = false }
                                )
                            }

                            if (liveExactMatch != null && !showInlineSuggestions) {
                                Surface(
                                    color = IndigoOffice.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.35f)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(16.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                "মিলে যাওয়া তথ্য পাওয়া গেছে (${liveExactMatch.sourceKind.labelBn})",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = IndigoOffice
                                            )
                                            Text(liveExactMatch.formatSuggestionLine(), fontSize = 11.sp, color = SlateText)
                                        }
                                        TextButton(
                                            onClick = {
                                                applySiblingFamilyPrefill(
                                                    ChildSurveySmartAssist.familyPrefillFromCandidate(liveExactMatch),
                                                    keepExistingPersonal = false,
                                                    clearSearchedName = true
                                                )
                                            },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                            modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                                        ) {
                                            Text("ভাই/বোন", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IndigoOffice)
                                        }
                                        TextButton(
                                            onClick = { applyCandidateAutoFill(liveExactMatch) },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                            modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                                        ) {
                                            Text("প্রি-ফিল", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                        IconButton(
                                            onClick = { dismissedAutoMatchKey = liveExactMatch.key },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "বাদ দিন", modifier = Modifier.size(15.dp))
                                        }
                                    }
                                }
                            }

                            // ধর্ম, বিশেষ চাহিদাসম্পন্ন ও ডান পাশে লিঙ্গ (প্রিফিল থাকবে না)
                            val genderOptions = remember {
                                listOf(SurveyGender.BOY, SurveyGender.GIRL, SurveyGender.OTHER)
                            }
                            if (isWide) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CompactOptionDropdown(
                                        label = "ধর্ম",
                                        valueText = religion.ifBlank { "ইসলাম" },
                                        options = religionOptions,
                                        isSelected = { it.equals(religion, ignoreCase = true) },
                                        optionLabel = { it },
                                        onSelect = { religion = it },
                                        testTag = "survey_religion_dropdown",
                                        modifier = Modifier.weight(1f)
                                    )
                                    CompactOptionDropdown(
                                        label = "বিশেষ চাহিদাসম্পন্ন",
                                        valueText = specialNeeds.shortBn,
                                        options = SurveySpecialNeedsType.entries.toList(),
                                        isSelected = { it == specialNeeds },
                                        optionLabel = { it.labelBn },
                                        onSelect = { specialNeeds = it },
                                        testTag = "survey_special_needs_dropdown",
                                        modifier = Modifier.weight(1.2f)
                                    )
                                    CompactOptionDropdown(
                                        label = if (genderAutoDetected && gender != SurveyGender.UNKNOWN) "লিঙ্গ (অটো)" else "লিঙ্গ",
                                        valueText = if (gender == SurveyGender.UNKNOWN) "বাছুন" else gender.labelBn,
                                        options = genderOptions,
                                        isSelected = { it == gender },
                                        optionLabel = { it.labelBn },
                                        onSelect = {
                                            gender = it
                                            genderManuallyEdited = true
                                            genderAutoDetected = false
                                        },
                                        testTag = "survey_gender_dropdown",
                                        modifier = Modifier.weight(0.95f)
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CompactOptionDropdown(
                                            label = "ধর্ম",
                                            valueText = religion.ifBlank { "ইসলাম" },
                                            options = religionOptions,
                                            isSelected = { it.equals(religion, ignoreCase = true) },
                                            optionLabel = { it },
                                            onSelect = { religion = it },
                                            testTag = "survey_religion_dropdown",
                                            modifier = Modifier.weight(1f)
                                        )
                                        CompactOptionDropdown(
                                            label = if (genderAutoDetected && gender != SurveyGender.UNKNOWN) "লিঙ্গ (অটো)" else "লিঙ্গ",
                                            valueText = if (gender == SurveyGender.UNKNOWN) "বাছুন" else gender.labelBn,
                                            options = genderOptions,
                                            isSelected = { it == gender },
                                            optionLabel = { it.labelBn },
                                            onSelect = {
                                                gender = it
                                                genderManuallyEdited = true
                                                genderAutoDetected = false
                                            },
                                            testTag = "survey_gender_dropdown",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    CompactOptionDropdown(
                                        label = "বিশেষ চাহিদাসম্পন্ন",
                                        valueText = specialNeeds.shortBn,
                                        options = SurveySpecialNeedsType.entries.toList(),
                                        isSelected = { it == specialNeeds },
                                        optionLabel = { it.labelBn },
                                        onSelect = { specialNeeds = it },
                                        testTag = "survey_special_needs_dropdown",
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            // পিতা ও মাতা — ২ কলাম
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = fatherName,
                                    onValueChange = { fatherName = it },
                                    label = { Text("পিতার নাম") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("survey_father_name_input")
                                )
                                OutlinedTextField(
                                    value = motherName,
                                    onValueChange = { motherName = it },
                                    label = { Text("মাতার নাম") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("survey_mother_name_input")
                                )
                            }

                            // জন্মতারিখ (টাইপ বা বাংলা ক্যালেন্ডার) + বয়স (অটো অথবা ম্যানুয়াল) — ২ কলাম
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                OutlinedTextField(
                                    value = dob,
                                    onValueChange = { dob = bn(it) },
                                    label = { Text("জন্মতারিখ (দিন/মাস/সাল)") },
                                    placeholder = { Text("১৫/০৬/২০১৯ বা ক্যালেন্ডার") },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { showDobCalendar = true },
                                            modifier = Modifier
                                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                .testTag("survey_dob_calendar_btn")
                                        ) {
                                            Icon(
                                                Icons.Rounded.CalendarMonth,
                                                contentDescription = "বাংলা ক্যালেন্ডার থেকে জন্মতারিখ বাছুন",
                                                tint = TealPrimary
                                            )
                                        }
                                    },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.45f).testTag("survey_dob_input")
                                )
                                OutlinedTextField(
                                    value = ageState.fieldValueText,
                                    onValueChange = { next ->
                                        if (!ageState.isAutoFromDob) {
                                            ageOverrideText = bn(fromBn(next).filter { ch -> ch.isDigit() }.take(2))
                                        }
                                    },
                                    readOnly = ageState.isAutoFromDob,
                                    label = { Text(if (ageState.isAutoFromDob) "বয়স (অটো)" else "বয়স (লিখুন)") },
                                    placeholder = { Text("যেমন: ৬") },
                                    trailingIcon = if (ageState.isAutoFromDob) {
                                        {
                                            Surface(
                                                color = surveySelectedFillColor(),
                                                shape = RoundedCornerShape(6.dp),
                                                modifier = Modifier.padding(end = 6.dp)
                                            ) {
                                                Text(
                                                    "অটো",
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    } else null,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(0.85f).testTag("survey_age_input")
                                )
                            }
                            ageState.summaryLineBn?.let { summaryLine ->
                                Text(
                                    text = summaryLine,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TealDark
                                )
                            }

                            // BRN ও মোবাইল — ২ কলাম
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = birthRegNo,
                                    onValueChange = { birthRegNo = bn(fromBn(it).filter { ch -> ch.isDigit() }.take(17)) },
                                    label = { Text("জন্মনিবন্ধন (১৭ অঙ্ক)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1.25f).testTag("survey_child_brn_input")
                                )
                                OutlinedTextField(
                                    value = mobile,
                                    onValueChange = {
                                        mobile = bn(it)
                                        userTouchedMobileDuringScan = true
                                    },
                                    label = { Text("মোবাইল নম্বর") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    modifier = Modifier.weight(0.95f)
                                )
                            }
                        }

                        val group2Summary = buildList {
                            add(status.shortBn)
                            if (institutionName.isNotBlank()) add(institutionName.trim())
                            if (classLabel.isNotBlank()) add("শ্রেণি: ${classLabel.trim()}")
                        }.joinToString(" • ")

                        val promotedDarkGreen = SurveyThemeTokens.promotedFg()
                        val promotedDarkBg = SurveyThemeTokens.promotedBg()
                        val isManualSame = classProgressionOverride.equals("same", ignoreCase = true)
                        val repeaterAccent = if (isManualSame) RoseDanger else AmberNotice
                        val repeaterBg = if (isManualSame) RoseBg else AmberBg.copy(alpha = 0.85f)

                        // গ্রুপ ২: শিক্ষা অবস্থা (বিদ্যালয়ের নাম, তারপরে শ্রেণি ও নিয়মিত উপস্থিতি)
                        SurveyDialogSectionCard(
                            title = "গ্রুপ ২: শিক্ষা অবস্থা (${bn(surveyYear.toString())})",
                            summary = group2Summary,
                            icon = Icons.Rounded.School,
                            accent = TealPrimary,
                            expanded = expandedGroup == 2,
                            onToggle = { expandedGroup = if (expandedGroup == 2) 0 else 2 },
                            headerTestTag = "survey_group_header_2"
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "শিক্ষা অবস্থা (বিদ্যালয় ও বয়স অনুযায়ী অটো)",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp,
                                    color = SlateText
                                )
                                Surface(
                                    onClick = { autoStatusMode = !autoStatusMode },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (autoStatusMode) surveySelectedFillColor() else TealSoft
                                ) {
                                    Text(
                                        if (autoStatusMode) "অটো চালু" else "ম্যানুয়াল",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (autoStatusMode) Color.White else TealDark,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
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
                                SurveyEducationStatus.entries.forEach { st ->
                                    val isSelected = status == st
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            userTouchedEducationDuringScan = true
                                            when (st) {
                                                SurveyEducationStatus.OWN_SCHOOL -> {
                                                    autoStatusMode = true
                                                    status = st
                                                    institutionName = ownSchoolName
                                                    dropoutReason = ""
                                                    if (attendsRegularly.isBlank() || attendsRegularly == "প্রযোজ্য নয়") {
                                                        attendsRegularly = "হ্যাঁ"
                                                    }
                                                }
                                                SurveyEducationStatus.OTHER_SCHOOL -> {
                                                    autoStatusMode = true
                                                    status = st
                                                    if (institutionName == ownSchoolName) institutionName = ""
                                                    dropoutReason = ""
                                                    if (attendsRegularly.isBlank() || attendsRegularly == "প্রযোজ্য নয়") {
                                                        attendsRegularly = "হ্যাঁ"
                                                    }
                                                }
                                                SurveyEducationStatus.NOT_ENROLLED -> {
                                                    autoStatusMode = false
                                                    status = st
                                                    institutionName = ""
                                                    classLabel = ""
                                                    dropoutReason = ""
                                                    attendsRegularly = "প্রযোজ্য নয়"
                                                }
                                                SurveyEducationStatus.DROPOUT -> {
                                                    autoStatusMode = false
                                                    status = st
                                                    institutionName = ""
                                                    attendsRegularly = "প্রযোজ্য নয়"
                                                }
                                                SurveyEducationStatus.HOLD_OR_COMPLETED -> {
                                                    autoStatusMode = false
                                                    status = st
                                                    if (classLabel.isBlank()) classLabel = "Hold"
                                                    attendsRegularly = "প্রযোজ্য নয়"
                                                }
                                            }
                                        },
                                        leadingIcon = if (isSelected) {
                                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                        } else null,
                                        label = {
                                            Text(
                                                st.shortBn,
                                                fontSize = 11.5.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                maxLines = 1
                                            )
                                        },
                                        colors = surveyFilterChipColors(),
                                        border = surveyFilterChipBorder(isSelected),
                                        modifier = Modifier.heightIn(min = 36.dp)
                                    )
                                }
                            }

                            if (status == SurveyEducationStatus.HOLD_OR_COMPLETED) {
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = AmberBg,
                                    border = BorderStroke(1.dp, AmberBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "ভাসমান (হোল্ড): হদিস না পাওয়া বা যোগাযোগ বিচ্ছিন্ন শিক্ষার্থীকে শ্রেণি ও সক্রিয় জরিপ থেকে সরিয়ে ডেটা সংরক্ষণের জন্য রাখা হয়। পরে হদিস পাওয়া গেলে পুনরায় সক্রিয় করা যাবে।",
                                        fontSize = 11.sp,
                                        color = AmberNotice,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }

                            if (status == SurveyEducationStatus.OWN_SCHOOL ||
                                status == SurveyEducationStatus.OTHER_SCHOOL ||
                                status == SurveyEducationStatus.HOLD_OR_COMPLETED ||
                                autoStatusMode
                            ) {
                                // ১ম: বিদ্যালয়ের নাম (সাজেশন ড্রপডাউন)
                                val instSuggestions = remember(ownSchoolName, fieldSuggestions.institutions) {
                                    (listOf(ownSchoolName) + fieldSuggestions.institutions + listOf("নেই (অভর্তি)")).distinct()
                                }
                                SurveySuggestionComboField(
                                    value = institutionName,
                                    onValueChange = { picked ->
                                        userTouchedEducationDuringScan = true
                                        if (picked == "নেই (অভর্তি)") {
                                            institutionName = ""
                                            classLabel = ""
                                            autoStatusMode = true
                                        } else {
                                            institutionName = picked
                                            autoStatusMode = true
                                            if (picked.isNotBlank() && (attendsRegularly.isBlank() || attendsRegularly == "প্রযোজ্য নয়")) {
                                                attendsRegularly = "হ্যাঁ"
                                            }
                                        }
                                    },
                                    label = "বিদ্যালয় / প্রতিষ্ঠানের নাম",
                                    placeholder = "বাছুন বা লিখুন (ফাঁকা রাখলে বয়স অনুযায়ী অটো)",
                                    suggestions = instSuggestions,
                                    fieldTestTag = "survey_institution_input",
                                    modifier = Modifier.fillMaxWidth()
                                )

                                // ২য়: শ্রেণি ও নিয়মিত উপস্থিতি
                                val classFieldBg = when (classProgression.status) {
                                    SurveyClassProgressionStatus.PROMOTED -> promotedDarkBg
                                    SurveyClassProgressionStatus.SAME_CLASS -> repeaterBg
                                    SurveyClassProgressionStatus.NEUTRAL -> null
                                }
                                val classFieldBorder = when (classProgression.status) {
                                    SurveyClassProgressionStatus.PROMOTED -> promotedDarkGreen
                                    SurveyClassProgressionStatus.SAME_CLASS -> repeaterAccent
                                    SurveyClassProgressionStatus.NEUTRAL -> null
                                }
                                val prevClsRank = remember(classProgression.previousClassLabel) {
                                    classProgression.previousClassLabel.takeIf { it.isNotBlank() }?.let { ChildSurveyEngine.normalizeClassRank(it) }
                                }
                                val nextClsRank = remember(classProgression.suggestedNextClassLabel) {
                                    classProgression.suggestedNextClassLabel.takeIf { it.isNotBlank() }?.let { ChildSurveyEngine.normalizeClassRank(it) }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SurveySuggestionComboField(
                                        value = classLabel,
                                        onValueChange = { nextCls ->
                                            userTouchedEducationDuringScan = true
                                            classLabel = nextCls
                                            autoStatusMode = true
                                        },
                                        label = "শ্রেণি",
                                        placeholder = "বাছুন বা লিখুন",
                                        suggestions = classQuickOptions,
                                        containerColor = classFieldBg,
                                        borderAccent = classFieldBorder,
                                        optionHintOf = { opt ->
                                            val optRank = ChildSurveyEngine.normalizeClassRank(opt)
                                            when {
                                                classProgression.suggestedNextClassLabel.isNotBlank() &&
                                                    (opt.equals(classProgression.suggestedNextClassLabel, ignoreCase = true) ||
                                                        (nextClsRank != null && optRank == nextClsRank)) -> "পরবর্তী শ্রেণি"
                                                classProgression.previousClassLabel.isNotBlank() &&
                                                    (opt.equals(classProgression.previousClassLabel, ignoreCase = true) ||
                                                        (prevClsRank != null && optRank == prevClsRank)) -> "পূর্বের শ্রেণি"
                                                else -> null
                                            }
                                        },
                                        optionHighlightColorOf = { opt ->
                                            val optRank = ChildSurveyEngine.normalizeClassRank(opt)
                                            when {
                                                classProgression.suggestedNextClassLabel.isNotBlank() &&
                                                    (opt.equals(classProgression.suggestedNextClassLabel, ignoreCase = true) ||
                                                        (nextClsRank != null && optRank == nextClsRank)) -> promotedDarkGreen
                                                classProgression.previousClassLabel.isNotBlank() &&
                                                    (opt.equals(classProgression.previousClassLabel, ignoreCase = true) ||
                                                        (prevClsRank != null && optRank == prevClsRank)) -> repeaterAccent
                                                else -> null
                                            }
                                        },
                                        fieldTestTag = "survey_class_input",
                                        modifier = Modifier.weight(1.1f)
                                    )
                                    CompactOptionDropdown(
                                        label = "নিয়মিত উপস্থিতি",
                                        valueText = attendsRegularly.ifBlank { "বাছুন" },
                                        options = attendanceOptions,
                                        isSelected = { it == attendsRegularly },
                                        optionLabel = { it },
                                        onSelect = { attendsRegularly = it },
                                        testTag = "survey_attends_dropdown",
                                        modifier = Modifier.weight(0.9f)
                                    )
                                }

                                // পূর্বের সেশন থেকে পরবর্তী শ্রেণিতে উন্নীতকরণ / ম্যানুয়াল রিপিটার নিয়ন্ত্রণ
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = when (classProgression.status) {
                                        SurveyClassProgressionStatus.PROMOTED -> promotedDarkBg
                                        SurveyClassProgressionStatus.SAME_CLASS -> repeaterBg
                                        SurveyClassProgressionStatus.NEUTRAL -> SlateOutline.copy(alpha = 0.18f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        when (classProgression.status) {
                                            SurveyClassProgressionStatus.PROMOTED -> promotedDarkGreen.copy(alpha = 0.55f)
                                            SurveyClassProgressionStatus.SAME_CLASS -> repeaterAccent.copy(alpha = 0.55f)
                                            SurveyClassProgressionStatus.NEUTRAL -> SlateOutline.copy(alpha = 0.6f)
                                        }
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = when (classProgression.status) {
                                                    SurveyClassProgressionStatus.PROMOTED ->
                                                        if (classProgression.previousClassLabel.isNotBlank()) {
                                                            "পূর্বের (${classProgression.previousClassLabel}) → পরবর্তী শ্রেণি (${classLabel.ifBlank { "-" }})"
                                                        } else {
                                                            "পরবর্তী শ্রেণি (উন্নীত)"
                                                        }
                                                    SurveyClassProgressionStatus.SAME_CLASS ->
                                                        if (classProgression.previousClassLabel.isNotBlank()) {
                                                            "পূর্বের (${classProgression.previousClassLabel}) — একই শ্রেণি / রিপিটার"
                                                        } else {
                                                            "একই শ্রেণি / রিপিটার"
                                                        }
                                                    SurveyClassProgressionStatus.NEUTRAL ->
                                                        "শ্রেণি উন্নীত / রিপিটার অবস্থা"
                                                },
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = when (classProgression.status) {
                                                    SurveyClassProgressionStatus.PROMOTED -> promotedDarkGreen
                                                    SurveyClassProgressionStatus.SAME_CLASS -> repeaterAccent
                                                    SurveyClassProgressionStatus.NEUTRAL -> SlateMuted
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val isAutoMode = classProgressionOverride.isBlank()
                                            val isPromotedMode = classProgression.status == SurveyClassProgressionStatus.PROMOTED
                                            val isSameMode = classProgression.status == SurveyClassProgressionStatus.SAME_CLASS

                                            Surface(
                                                onClick = {
                                                    classProgressionOverride = ""
                                                    if (classProgression.suggestedNextClassLabel.isNotBlank()) {
                                                        classLabel = classProgression.suggestedNextClassLabel
                                                    } else if (classLabel.isNotBlank()) {
                                                        val nextCls = ChildSurveyEngine.nextYearSuggestedClass(classLabel)
                                                        if (nextCls != classLabel) {
                                                            if (appliedPrevClassLabel.isBlank()) {
                                                                appliedPrevClassLabel = classLabel.trim()
                                                            }
                                                            classLabel = nextCls
                                                        }
                                                    }
                                                },
                                                shape = RoundedCornerShape(7.dp),
                                                color = if (isAutoMode) surveySelectedFillColor() else MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.dp, if (isAutoMode) surveySelectedFillColor() else SlateOutline)
                                            ) {
                                                Text(
                                                    "অটো",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = if (isAutoMode) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isAutoMode) Color.White else SlateText,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                            Surface(
                                                onClick = {
                                                    classProgressionOverride = "promoted"
                                                    if (classProgression.suggestedNextClassLabel.isNotBlank()) {
                                                        classLabel = classProgression.suggestedNextClassLabel
                                                    } else if (classLabel.isNotBlank()) {
                                                        val nextCls = ChildSurveyEngine.nextYearSuggestedClass(classLabel)
                                                        if (nextCls != classLabel) {
                                                            if (appliedPrevClassLabel.isBlank()) {
                                                                appliedPrevClassLabel = classLabel.trim()
                                                            }
                                                            classLabel = nextCls
                                                        }
                                                    }
                                                },
                                                shape = RoundedCornerShape(7.dp),
                                                color = if (classProgressionOverride == "promoted" || (isAutoMode && isPromotedMode)) promotedDarkGreen else promotedDarkBg,
                                                border = BorderStroke(1.dp, promotedDarkGreen.copy(alpha = 0.65f)),
                                                modifier = Modifier.testTag("survey_class_mode_promoted_btn")
                                            ) {
                                                Text(
                                                    "পরবর্তী শ্রেণি",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (classProgressionOverride == "promoted" || (isAutoMode && isPromotedMode)) Color.White else promotedDarkGreen,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                            Surface(
                                                onClick = {
                                                    classProgressionOverride = "same"
                                                    if (classProgression.previousClassLabel.isNotBlank()) {
                                                        classLabel = classProgression.previousClassLabel
                                                    }
                                                },
                                                shape = RoundedCornerShape(7.dp),
                                                color = if (classProgressionOverride == "same" || (isAutoMode && isSameMode)) repeaterAccent else repeaterBg,
                                                border = BorderStroke(1.dp, repeaterAccent.copy(alpha = 0.65f)),
                                                modifier = Modifier.testTag("survey_class_mode_same_btn")
                                            ) {
                                                Text(
                                                    "একই শ্রেণি (রিপিটার)",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (classProgressionOverride == "same" || (isAutoMode && isSameMode)) Color.White else repeaterAccent,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                CompactOptionDropdown(
                                    label = "নিয়মিত উপস্থিতি",
                                    valueText = attendsRegularly.ifBlank { "বাছুন" },
                                    options = attendanceOptions,
                                    isSelected = { it == attendsRegularly },
                                    optionLabel = { it },
                                    onSelect = { attendsRegularly = it },
                                    testTag = "survey_attends_dropdown",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if (status == SurveyEducationStatus.DROPOUT || status == SurveyEducationStatus.NOT_ENROLLED || dropoutReason.isNotBlank()) {
                                SurveySuggestionComboField(
                                    value = dropoutReason,
                                    onValueChange = {
                                        dropoutReason = it
                                        autoStatusMode = true
                                    },
                                    label = "লেখাপড়া ছেড়ে দেওয়ার / অভর্তির কারণ",
                                    placeholder = "বাছুন বা লিখুন (লিখলে ঝরে পড়া অটো হবে)",
                                    suggestions = fieldSuggestions.dropoutReasons,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            SurveySuggestionComboField(
                                value = remarks,
                                onValueChange = { remarks = it },
                                label = "মন্তব্য / নোট (ঐচ্ছিক)",
                                placeholder = "সাজেশন থেকে বাছুন বা লিখুন",
                                suggestions = fieldSuggestions.remarks,
                                modifier = Modifier.fillMaxWidth()
                            )

                            // স্বয়ংক্রিয় সিস্টেম ব্যাজ (রোল বাদ, পুনরাবৃত্তি ও এন্ট্রি তারিখ অটো)
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = SlateOutline.copy(alpha = 0.22f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "পুনরাবৃত্তি: ${if (resolvedIsRepeater) "হ্যাঁ" else "না"} (অটো)",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (resolvedIsRepeater) repeaterAccent else SlateText
                                    )
                                    Text("•", fontSize = 10.5.sp, color = SlateMuted)
                                    Text(
                                        "এলাকা: ${if (autoEnrollmentSource == SurveyEnrollmentSource.IN_CATCHMENT_SURVEY) "জরিপ" else "বাহির"} (অটো)",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TealDark
                                    )
                                    Text("•", fontSize = 10.5.sp, color = SlateMuted)
                                    Text(
                                        "এন্ট্রি: ${bn(entryDate)} (অটো)",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SlateText
                                    )
                                }
                            }
                        }

                        val isDetailedAddressIncomplete = post.isBlank() || union.isBlank() || upazila.isBlank() || district.isBlank()
                        val group3Summary = buildList {
                            if (village.isNotBlank()) add(village.trim())
                            val addrPreview = listOf(post, union, upazila, district).filter { it.isNotBlank() }.joinToString(", ")
                            if (addrPreview.isNotBlank()) add(addrPreview)
                        }.joinToString(" • ")

                        // গ্রুপ ৩: ঠিকানা ও খানা (গ্রামের ঠিক নীচেই বিস্তারিত ঠিকানা — সম্পূর্ণ থাকলে হাইড, অসম্পূর্ণ থাকলে ওপেন)
                        SurveyDialogSectionCard(
                            title = "গ্রুপ ৩: ঠিকানা ও খানা",
                            summary = group3Summary,
                            badgeText = if (isDetailedAddressIncomplete) "অসম্পূর্ণ" else null,
                            badgeColor = AmberNotice,
                            icon = Icons.Rounded.Home,
                            accent = IndigoOffice,
                            expanded = expandedGroup == 3,
                            onToggle = { expandedGroup = if (expandedGroup == 3) 0 else 3 },
                            headerTestTag = "survey_group_header_3"
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SurveySuggestionComboField(
                                    value = village,
                                    onValueChange = {
                                        userTouchedVillageDuringScan = true
                                        onVillageChanged(it)
                                    },
                                    label = "গ্রাম / মহল্লা",
                                    placeholder = "বাছুন বা লিখুন",
                                    suggestions = fieldSuggestions.villages,
                                    fieldTestTag = "survey_village_input",
                                    modifier = Modifier.weight(1.3f)
                                )
                                OutlinedTextField(
                                    value = householdNoText,
                                    onValueChange = { householdNoText = bn(it) },
                                    label = { Text("খানা / বাড়ি নং") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.8f)
                                )
                            }

                            // বিস্তারিত ঠিকানা (গ্রামের ঠিক নীচে — সম্পূর্ণ হলে হাইড, অসম্পূর্ণ থাকলে ওপেন)
                            Surface(
                                color = if (isDetailedAddressIncomplete) AmberBg.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isDetailedAddressIncomplete) AmberNotice.copy(alpha = 0.5f) else SlateOutline.copy(alpha = 0.7f)
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { showFullAddressSection = !showFullAddressSection }
                                            .testTag("survey_detailed_address_toggle"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    "বিস্তারিত ঠিকানা",
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 11.5.sp,
                                                    color = SlateText
                                                )
                                                if (isDetailedAddressIncomplete) {
                                                    Text(
                                                        "(অসম্পূর্ণ — পূরণ করুন)",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = AmberNotice
                                                    )
                                                }
                                            }
                                            Text(
                                                listOf(post, union, upazila, district)
                                                    .filter { it.isNotBlank() }
                                                    .joinToString(", ")
                                                    .ifBlank { "ডাকঘর, ইউনিয়ন, উপজেলা, জেলা" },
                                                fontSize = 10.5.sp,
                                                color = SlateMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            villageAutoFillHint?.let { hint ->
                                                Text(
                                                    hint,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = TealDark
                                                )
                                            }
                                        }
                                        Icon(
                                            if (showFullAddressSection) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = if (showFullAddressSection) "ঠিকানা লুকান" else "ঠিকানা দেখুন",
                                            tint = SlateMuted
                                        )
                                    }
                                    AnimatedVisibility(visible = showFullAddressSection) {
                                        Column(
                                            modifier = Modifier.padding(top = 7.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                SurveySuggestionComboField(
                                                    value = post,
                                                    onValueChange = {
                                                        post = it
                                                        postManuallyEdited = it.isNotBlank()
                                                    },
                                                    label = "ডাকঘর",
                                                    suggestions = fieldSuggestions.posts,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                SurveySuggestionComboField(
                                                    value = union,
                                                    onValueChange = {
                                                        union = it
                                                        unionManuallyEdited = it.isNotBlank()
                                                    },
                                                    label = "ইউনিয়ন / পৌরসভা",
                                                    suggestions = fieldSuggestions.unions,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                SurveySuggestionComboField(
                                                    value = upazila,
                                                    onValueChange = {
                                                        upazila = it
                                                        upazilaManuallyEdited = it.isNotBlank()
                                                    },
                                                    label = "উপজেলা / থানা",
                                                    suggestions = fieldSuggestions.upazilas,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                SurveySuggestionComboField(
                                                    value = district,
                                                    onValueChange = {
                                                        district = it
                                                        districtManuallyEdited = it.isNotBlank()
                                                    },
                                                    label = "জেলা",
                                                    suggestions = fieldSuggestions.districts,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // অটো জরিপ এলাকা নির্ধারণ ও দ্রুত টগল
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (autoEnrollmentSource == SurveyEnrollmentSource.IN_CATCHMENT_SURVEY) {
                                    TealSoft.copy(alpha = 0.72f)
                                } else {
                                    IndigoOffice.copy(alpha = 0.08f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (autoEnrollmentSource == SurveyEnrollmentSource.IN_CATCHMENT_SURVEY) {
                                        TealPrimary.copy(alpha = 0.35f)
                                    } else {
                                        IndigoOffice.copy(alpha = 0.35f)
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = if (autoEnrollmentSource == SurveyEnrollmentSource.IN_CATCHMENT_SURVEY) {
                                                    "অটো এলাকা: জরিপ এলাকার ভেতরে"
                                                } else {
                                                    "অটো এলাকা: জরিপের বাহির থেকে আগত"
                                                },
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (autoEnrollmentSource == SurveyEnrollmentSource.IN_CATCHMENT_SURVEY) TealDark else IndigoOffice
                                            )
                                            Text(
                                                text = if (activeCatchmentVillages.isEmpty()) {
                                                    "জরিপ এলাকার গ্রাম সেট করতে গ্রাম লিখে বাটনে চাপুন"
                                                } else {
                                                    "জরিপ এলাকা: ${activeCatchmentVillages.joinToString(", ")}"
                                                },
                                                fontSize = 10.sp,
                                                color = SlateMuted,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (village.isNotBlank()) {
                                            val inCatchmentNow = activeCatchmentVillages.any {
                                                it.trim().equals(village.trim(), ignoreCase = true)
                                            }
                                            Surface(
                                                onClick = { toggleVillageCatchment(village) },
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (inCatchmentNow) surveySelectedFillColor() else surveySelectedFillColor(IndigoOffice)
                                            ) {
                                                Text(
                                                    text = if (inCatchmentNow) "✓ জরিপ এলাকা" else "+ এলাকায় নিন",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (households.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text("পূর্বের খানা বাছুন", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = SlateMuted)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val isNewSelected = selectedHouseholdId.isBlank()
                                        FilterChip(
                                            selected = isNewSelected,
                                            onClick = {
                                                userTouchedHouseholdDuringScan = true
                                                selectedHouseholdId = ""
                                                householdHeadManuallyEdited = false
                                                householdMembersManuallyEdited = false
                                                householdHeadName = fatherName.trim()
                                                householdMembersText = bn(autoHouseholdMembers.toString())
                                            },
                                            leadingIcon = if (isNewSelected) {
                                                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                            } else null,
                                            label = {
                                                Text(
                                                    "নতুন/স্বয়ংক্রিয় খানা",
                                                    fontSize = 11.sp,
                                                    fontWeight = if (isNewSelected) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            colors = surveyFilterChipColors(accent = IndigoOffice),
                                            border = surveyFilterChipBorder(isNewSelected, accent = IndigoOffice)
                                        )
                                        households.take(18).forEach { hh ->
                                            val isSelected = selectedHouseholdId == hh.id
                                            val lbl = "${hh.headName.ifBlank { hh.id }} (${bn(hh.totalFamilyMembers.toString())} জন)"
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = {
                                                    userTouchedHouseholdDuringScan = true
                                                    val hhPrefill = ChildSurveySmartAssist.familyPrefillFromHousehold(workingDb, hh)
                                                    selectedHouseholdId = hh.id
                                                    householdNoText = bn(hh.houseNo)
                                                    if (fatherName.isBlank() && hhPrefill.fatherName.isNotBlank()) fatherName = hhPrefill.fatherName
                                                    if (motherName.isBlank() && hhPrefill.motherName.isNotBlank()) motherName = hhPrefill.motherName
                                                    if (village.isBlank() && hhPrefill.village.isNotBlank()) {
                                                        onVillageChanged(hhPrefill.village)
                                                    }
                                                    if (post.isBlank() && hhPrefill.post.isNotBlank()) post = hhPrefill.post
                                                    if (union.isBlank() && hhPrefill.union.isNotBlank()) union = hhPrefill.union
                                                    if (upazila.isBlank() && hhPrefill.upazila.isNotBlank()) upazila = hhPrefill.upazila
                                                    if (district.isBlank() && hhPrefill.district.isNotBlank()) district = hhPrefill.district
                                                    if (mobile.isBlank() && hhPrefill.mobile.isNotBlank()) mobile = bn(hhPrefill.mobile)
                                                    val effFather = fatherName.ifBlank { hhPrefill.fatherName }
                                                    val effMother = motherName.ifBlank { hhPrefill.motherName }
                                                    val effVillage = village.ifBlank { hhPrefill.village }
                                                    val autoExp = ChildSurveyEngine.computeAutoHouseholdMembers(
                                                        children = workingDb.children,
                                                        fatherName = effFather,
                                                        motherName = effMother,
                                                        village = effVillage,
                                                        excludeChildId = initialChild?.id,
                                                        includeCurrentChild = true
                                                    )
                                                    if (hh.totalFamilyMembers > 0 && hh.totalFamilyMembers != autoExp && hh.totalFamilyMembers != (autoExp - 1)) {
                                                        householdMembersManuallyEdited = true
                                                        householdMembersText = bn(hh.totalFamilyMembers.toString())
                                                    } else {
                                                        householdMembersManuallyEdited = false
                                                        householdMembersText = bn(autoExp.toString())
                                                    }
                                                    if (hh.headName.isNotBlank() && effFather.isNotBlank() && !hh.headName.trim().equals(effFather.trim(), ignoreCase = true)) {
                                                        householdHeadManuallyEdited = true
                                                        householdHeadName = hh.headName
                                                    } else {
                                                        householdHeadManuallyEdited = false
                                                        householdHeadName = effFather.trim().ifBlank { hh.headName }
                                                    }
                                                    syncFullAddressVisibility()
                                                },
                                                leadingIcon = if (isSelected) {
                                                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                                } else null,
                                                label = {
                                                    Text(
                                                        lbl,
                                                        fontSize = 11.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                },
                                                colors = surveyFilterChipColors(accent = IndigoOffice),
                                                border = surveyFilterChipBorder(isSelected, accent = IndigoOffice)
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SurveySuggestionComboField(
                                    value = householdHeadName,
                                    onValueChange = { nextHead ->
                                        householdHeadName = nextHead
                                        householdHeadManuallyEdited = nextHead.isNotBlank() &&
                                            !nextHead.trim().equals(fatherName.trim(), ignoreCase = true)
                                    },
                                    label = "খানা প্রধান (পিতার নামে অটো)",
                                    suggestions = fieldSuggestions.householdHeads,
                                    fieldTestTag = "survey_household_head_input",
                                    modifier = Modifier.weight(1.45f)
                                )
                                OutlinedTextField(
                                    value = householdMembersText,
                                    onValueChange = { raw ->
                                        val clean = fromBn(raw).filter { ch -> ch.isDigit() }.take(2)
                                        householdMembersText = bn(clean)
                                        householdMembersManuallyEdited = clean.isNotBlank()
                                    },
                                    label = { Text(if (householdMembersManuallyEdited) "সদস্য (ম্যানুয়াল) *" else "সদস্য (অটো) *") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(0.85f).testTag("survey_household_members_input")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "অটো হিসাব: পিতা-মাতা (২) + একই মা-বাবা ও গ্রামের জরিপ (${bn((matchingFamilyChildrenCount + 1).toString())}) = ${bn(autoHouseholdMembers.toString())} জন",
                                    fontSize = 10.5.sp,
                                    color = TealDark,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                if (householdMembersManuallyEdited || householdHeadManuallyEdited) {
                                    Surface(
                                        onClick = {
                                            householdMembersManuallyEdited = false
                                            householdHeadManuallyEdited = false
                                            householdMembersText = bn(autoHouseholdMembers.toString())
                                            householdHeadName = fatherName.trim()
                                        },
                                        shape = RoundedCornerShape(6.dp),
                                        color = TealSoft,
                                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.45f)),
                                        modifier = Modifier.testTag("survey_household_auto_reset_btn")
                                    ) {
                                        Text(
                                            "অটো (${bn(autoHouseholdMembers.toString())})",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TealDark,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // গ্রুপ ৪: ঐচ্ছিক ও কাস্টম ফিল্ড (সেটিংস থেকে তৈরি করা ফিল্ডসহ)
                        SurveyDialogSectionCard(
                            title = "গ্রুপ ৪: ঐচ্ছিক ও কাস্টম ফিল্ড" +
                                if (effectiveCustomFieldDefs.isNotEmpty()) " (${bn(effectiveCustomFieldDefs.size.toString())}টি)" else "",
                            summary = if (nameEn.isNotBlank()) nameEn else "ইংরেজি তথ্য ও কাস্টম ফিল্ড",
                            icon = Icons.Rounded.Tune,
                            accent = IndigoOffice,
                            expanded = expandedGroup == 4,
                            onToggle = { expandedGroup = if (expandedGroup == 4) 0 else 4 },
                            headerTestTag = "survey_group_header_4"
                        ) {
                            if (effectiveCustomFieldDefs.isNotEmpty()) {
                                effectiveCustomFieldDefs.chunked(if (isWide) 2 else 1).forEach { rowDefs ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowDefs.forEach { cf ->
                                            OutlinedTextField(
                                                value = customValuesMap[cf.key].orEmpty(),
                                                onValueChange = { customValuesMap[cf.key] = it },
                                                label = { Text(cf.label) },
                                                singleLine = true,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("survey_custom_field_${cf.key}")
                                            )
                                        }
                                    }
                                }
                            }

                            if (onOpenSurveySettings != null) {
                                OutlinedButton(
                                    onClick = onOpenSurveySettings,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 40.dp)
                                        .testTag("survey_group4_open_settings_btn")
                                ) {
                                    Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp), tint = IndigoOffice)
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (effectiveCustomFieldDefs.isEmpty()) "সেটিংসে নতুন কাস্টম ফিল্ড তৈরি করুন"
                                        else "সেটিংসে কাস্টম ফিল্ড সম্পাদনা করুন",
                                        fontSize = 11.5.sp,
                                        color = IndigoOffice
                                    )
                                }
                            }

                            HorizontalDivider(color = SlateOutline.copy(alpha = 0.4f))
                            Text(
                                "ঐচ্ছিক ইংরেজি তথ্য (নাম, পিতা, মাতা)",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SlateMuted
                            )

                            if (isWide) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = nameEn,
                                        onValueChange = { nameEn = it },
                                        label = { Text("Name (EN)") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = fatherEn,
                                        onValueChange = { fatherEn = it },
                                        label = { Text("Father (EN)") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = motherEn,
                                        onValueChange = { motherEn = it },
                                        label = { Text("Mother (EN)") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            } else {
                                OutlinedTextField(
                                    value = nameEn,
                                    onValueChange = { nameEn = it },
                                    label = { Text("Name (English)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = fatherEn,
                                        onValueChange = { fatherEn = it },
                                        label = { Text("Father (EN)") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = motherEn,
                                        onValueChange = { motherEn = it },
                                        label = { Text("Mother (EN)") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = SlateOutline)

                // Footer
                val canSaveChild = name.trim().isNotEmpty() && duplicateMatch == null
                val liveSummary = buildList {
                    add(status.shortBn)
                    computedDobAge?.let { add("${bn(it.toString())}+") }
                        ?: fromBn(ageOverrideText).toIntOrNull()?.let { add("${bn(it.toString())}+") }
                    if (classLabel.isNotBlank()) add(classLabel)
                    if (village.isNotBlank()) add(village)
                }.joinToString(" · ")
                val statusFooterText = when {
                    duplicateMatch != null -> "ডুপ্লিকেট শিশু পাওয়া গেছে"
                    name.isBlank() -> "* শিশুর নাম আবশ্যক"
                    else -> liveSummary
                }
                val statusFooterColor = when {
                    duplicateMatch != null -> RoseDanger
                    name.isBlank() -> SlateMuted
                    else -> TealDark
                }

                if (initialChild == null && onSaveAndAddSibling != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = statusFooterText,
                            fontSize = 11.sp,
                            color = statusFooterColor,
                            fontWeight = if (duplicateMatch != null || name.isNotBlank()) FontWeight.Medium else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, SlateOutline),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("survey_cancel_child_btn")
                            ) {
                                Text(
                                    text = "বাতিল",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SlateText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                            OutlinedButton(
                                onClick = { submitSave(addAnotherSibling = true) },
                                enabled = canSaveChild,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (canSaveChild) IndigoOffice else SlateOutline),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("survey_save_and_add_sibling_btn")
                            ) {
                                Icon(
                                    Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = if (canSaveChild) IndigoOffice else SlateMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "সংরক্ষণ ভাই বোন",
                                    fontSize = 11.sp,
                                    lineHeight = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (canSaveChild) IndigoOffice else SlateMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                            Button(
                                onClick = { submitSave(addAnotherSibling = false) },
                                enabled = canSaveChild,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = surveySelectedFillColor()),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("survey_save_child_btn")
                            ) {
                                Icon(
                                    Icons.Rounded.Save,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "সংরক্ষণ",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = statusFooterText,
                            fontSize = 11.sp,
                            color = statusFooterColor,
                            fontWeight = if (duplicateMatch != null || name.isNotBlank()) FontWeight.Medium else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, SlateOutline),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("survey_cancel_child_btn")
                            ) {
                                Text(
                                    text = "বাতিল",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SlateText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = { submitSave(addAnotherSibling = false) },
                                enabled = canSaveChild,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = surveySelectedFillColor()),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("survey_save_child_btn")
                            ) {
                                Icon(
                                    Icons.Rounded.Save,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "সংরক্ষণ করুন",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDobCalendar) {
        val initialCalDate = remember(dob) {
            ChildSurveyEngine.parseSurveyDate(dob)
                ?: SimpleCalendarDate((StudentProfileHelper.todayLocalDate().year - 5).coerceIn(1990, 2040), 1, 1)
        }
        SurveyBanglaCalendarDialog(
            initialDate = initialCalDate,
            titleBn = "জন্মতারিখ বাছুন",
            onDismiss = { showDobCalendar = false },
            onConfirm = { picked ->
                dob = bn(picked.toAsciiDdMmYyyy())
                showDobCalendar = false
            }
        )
    }

    if (showCandidatePicker) {
        ChildSurveyCandidatePickerDialog(
            candidates = crossSessionCandidates,
            initialQuery = name,
            initialSelectedKey = lastAppliedCandidateKey,
            onDismiss = { showCandidatePicker = false },
            onKeepNewName = { clean ->
                if (clean.isNotBlank()) name = clean
                showInlineSuggestions = false
                showCandidatePicker = false
            },
            onSelectCandidate = { cand ->
                applyCandidateAutoFill(cand)
                showCandidatePicker = false
            },
            onSelectAsSibling = { cand ->
                applySiblingFamilyPrefill(
                    ChildSurveySmartAssist.familyPrefillFromCandidate(cand),
                    keepExistingPersonal = name.isNotBlank() && !ChildSurveyEngine.normalizePersonToken(cand.name).contains(ChildSurveyEngine.normalizePersonToken(name)),
                    clearSearchedName = false
                )
                showCandidatePicker = false
            }
        )
    }
}

@Composable
private fun SurveyDialogSectionCard(
    title: String,
    summary: String = "",
    badgeText: String? = null,
    badgeColor: Color = AmberNotice,
    icon: ImageVector,
    accent: Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    headerTestTag: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurveyThemeTokens.cardSurface()),
        border = BorderStroke(
            width = if (expanded) 1.25.dp else 1.dp,
            color = if (expanded) accent.copy(alpha = 0.45f) else SurveyThemeTokens.cardBorder()
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 40.dp)
                    .clickable(onClick = onToggle)
                    .let { mod -> if (!headerTestTag.isNullOrBlank()) mod.testTag(headerTestTag) else mod },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = accent
                            )
                            if (!badgeText.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = badgeColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = badgeText,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeColor,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        if (!expanded && summary.isNotBlank()) {
                            Text(
                                text = summary,
                                fontSize = 11.sp,
                                color = SlateMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "$title বন্ধ করুন" else "$title খুলুন",
                    tint = SlateMuted
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.45f))
                    content()
                }
            }
        }
    }
}

@Composable
private fun <T> SurveySingleRowChoiceStrip(
    label: String,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    accent: Color = TealPrimary,
    onSelect: (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, color = SlateText)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEach { opt ->
                val isSelected = selected == opt
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelect(opt) },
                    leadingIcon = if (isSelected) {
                        { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                    } else null,
                    label = {
                        Text(
                            labelOf(opt),
                            fontSize = 11.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
                        )
                    },
                    colors = surveyFilterChipColors(accent = accent),
                    border = surveyFilterChipBorder(isSelected, accent = accent),
                    modifier = Modifier.heightIn(min = 36.dp)
                )
            }
        }
    }
}
