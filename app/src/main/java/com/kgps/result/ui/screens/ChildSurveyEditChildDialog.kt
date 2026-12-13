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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.AcademicYearSession
import com.kgps.result.ChildSurveyDatabase
import com.kgps.result.ChildSurveyEngine
import com.kgps.result.ChildSurveySmartAssist
import com.kgps.result.DEFAULT_DISTRICT
import com.kgps.result.DEFAULT_UPAZILA
import com.kgps.result.RELIGIONS
import com.kgps.result.Settings
import com.kgps.result.SimpleCalendarDate
import com.kgps.result.Student
import com.kgps.result.StudentProfileHelper
import com.kgps.result.SurveyBirthCertPrefill
import com.kgps.result.SurveyChildRecord
import com.kgps.result.SurveyCrossSessionCandidate
import com.kgps.result.SurveyEducationStatus
import com.kgps.result.SurveyEnrollmentSource
import com.kgps.result.SurveyGender
import com.kgps.result.SurveyHousehold
import com.kgps.result.SurveySpecialNeedsType
import com.kgps.result.SurveyYearSnapshot
import com.kgps.result.ai.ExtractedBirthCertificate
import com.kgps.result.bn
import com.kgps.result.fromBn
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

internal data class SurveyAgeFieldState(
    val computedAgeYears: Int?,
    val isAutoFromDob: Boolean,
    val fieldValueText: String
)

internal fun resolveSurveyAgeFieldState(
    dobRaw: String,
    manualAgeText: String,
    cutoffDateRaw: String,
    surveyYear: Int
): SurveyAgeFieldState {
    val parsedDob = ChildSurveyEngine.parseSurveyDate(dobRaw)
    val computed = parsedDob?.let {
        val cutoff = ChildSurveyEngine.parseSurveyDate(cutoffDateRaw)
            ?: SimpleCalendarDate(surveyYear - 1, 12, 31)
        StudentProfileHelper.calculateStudentAge(it.toAsciiDdMmYyyy(), cutoff)?.years
    }
    return if (computed != null) {
        SurveyAgeFieldState(
            computedAgeYears = computed,
            isAutoFromDob = true,
            fieldValueText = bn(computed.toString())
        )
    } else {
        SurveyAgeFieldState(
            computedAgeYears = null,
            isAutoFromDob = false,
            fieldValueText = manualAgeText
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
    onOpenBirthCertScanner: (((ExtractedBirthCertificate, String, String, Student?) -> Unit) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (
        child: SurveyChildRecord,
        snapshot: SurveyYearSnapshot,
        newOrUpdatedHousehold: SurveyHousehold?
    ) -> Unit
) {
    val ownSchoolName = remember(settings.school) { settings.school.trim().ifBlank { "নিজ বিদ্যালয়" } }
    val workingDb = remember(surveyDb, households) {
        surveyDb ?: ChildSurveyDatabase(households = households)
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
    var dob by remember { mutableStateOf(initialChild?.dob.orEmpty()) }
    var ageOverrideText by remember { mutableStateOf(initialSnapshot?.ageYearsOverride?.toString().orEmpty()) }
    var birthRegNo by remember { mutableStateOf(initialChild?.birthRegNo.orEmpty()) }
    var village by remember { mutableStateOf(initialChild?.village.orEmpty()) }
    var post by remember { mutableStateOf(initialChild?.post.orEmpty()) }
    var union by remember { mutableStateOf(initialChild?.union.orEmpty()) }
    var upazila by remember { mutableStateOf(initialChild?.upazila.orEmpty().ifBlank { DEFAULT_UPAZILA }) }
    var district by remember { mutableStateOf(initialChild?.district.orEmpty().ifBlank { DEFAULT_DISTRICT }) }
    var birthPlace by remember { mutableStateOf(initialChild?.birthPlace.orEmpty()) }
    var mobile by remember { mutableStateOf(initialChild?.mobile.orEmpty()) }
    var addressNote by remember { mutableStateOf(initialChild?.addressNote.orEmpty()) }
    var religion by remember { mutableStateOf(initialChild?.religion?.ifBlank { "ইসলাম" } ?: "ইসলাম") }
    var gender by remember { mutableStateOf(initialChild?.gender ?: SurveyGender.BOY) }
    var specialNeeds by remember { mutableStateOf(initialChild?.specialNeeds ?: SurveySpecialNeedsType.NONE) }
    var linkedStudentId by remember { mutableStateOf(initialChild?.linkedStudentId.orEmpty()) }

    var status by remember { mutableStateOf(initialSnapshot?.educationStatus ?: SurveyEducationStatus.OWN_SCHOOL) }
    var institutionName by remember {
        mutableStateOf(
            initialSnapshot?.institutionName?.takeIf { it.isNotBlank() }
                ?: if (status == SurveyEducationStatus.OWN_SCHOOL) ownSchoolName else ""
        )
    }
    var classLabel by remember { mutableStateOf(initialSnapshot?.classLabel.orEmpty()) }
    var rollNo by remember { mutableStateOf(initialSnapshot?.rollNo.orEmpty()) }
    var enrollmentSource by remember {
        mutableStateOf(initialSnapshot?.enrollmentSource ?: SurveyEnrollmentSource.IN_CATCHMENT_SURVEY)
    }
    var isRepeater by remember { mutableStateOf(initialSnapshot?.isRepeater ?: false) }
    val todayEntryStr = remember { ChildSurveyEngine.todayEntryDateStr() }
    var attendsRegularly by remember {
        mutableStateOf(
            initialSnapshot?.attendsRegularly?.takeIf { it.isNotBlank() }
                ?: if (initialSnapshot == null && (status == SurveyEducationStatus.OWN_SCHOOL || status == SurveyEducationStatus.OTHER_SCHOOL)) "হ্যাঁ" else ""
        )
    }
    var dropoutReason by remember { mutableStateOf(initialSnapshot?.dropoutReason.orEmpty()) }
    var entryDate by remember {
        mutableStateOf(
            initialSnapshot?.let { ChildSurveyEngine.resolveSnapshotEntryDate(it) }?.ifBlank { todayEntryStr }
                ?: todayEntryStr
        )
    }
    var remarks by remember { mutableStateOf(initialSnapshot?.remarks.orEmpty()) }

    val startHhId = presetHouseholdId ?: initialChild?.householdId.orEmpty()
    val startHh = households.firstOrNull { it.id == startHhId }
    var selectedHouseholdId by remember { mutableStateOf(startHhId) }
    var householdMembersText by remember { mutableStateOf((startHh?.totalFamilyMembers ?: 4).toString()) }
    var householdNoText by remember { mutableStateOf(startHh?.houseNo.orEmpty()) }
    var householdHeadName by remember { mutableStateOf(startHh?.headName.orEmpty()) }

    var showCandidatePicker by remember { mutableStateOf(false) }
    var showInlineSuggestions by remember { mutableStateOf(false) }
    var lastAppliedCandidateKey by remember { mutableStateOf<String?>(null) }
    var dismissedAutoMatchKey by remember { mutableStateOf<String?>(null) }
    var autoFillBanner by remember { mutableStateOf<Pair<String, String>?>(null) }
    var undoAutoFillSnapshot by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showDobCalendar by remember { mutableStateOf(false) }
    var showEntryCalendar by remember { mutableStateOf(false) }
    var showFullAddressSection by remember {
        mutableStateOf(
            !initialChild?.post.isNullOrBlank() ||
                !initialChild?.union.isNullOrBlank() ||
                !initialChild?.birthPlace.isNullOrBlank() ||
                !initialChild?.addressNote.isNullOrBlank() ||
                initialBirthCertPrefill != null
        )
    }
    var showEnglishSection by remember {
        mutableStateOf(
            !initialChild?.nameEn.isNullOrBlank() ||
                !initialChild?.fatherEn.isNullOrBlank() ||
                !initialChild?.motherEn.isNullOrBlank() ||
                initialBirthCertPrefill?.nameEn?.isNotBlank() == true
        )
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
        val prevRoll = rollNo
        val prevAttends = attendsRegularly
        val prevHhId = selectedHouseholdId
        val prevHhNo = householdNoText
        val prevHhMem = householdMembersText
        val prevHhHead = householdHeadName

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
            rollNo = prevRoll
            attendsRegularly = prevAttends
            selectedHouseholdId = prevHhId
            householdNoText = prevHhNo
            householdMembersText = prevHhMem
            householdHeadName = prevHhHead
            lastAppliedCandidateKey = null
            autoFillBanner = null
            undoAutoFillSnapshot = null
        }

        val plan = ChildSurveySmartAssist.buildAutoFillPlan(
            candidate = candidate,
            targetSurveyYear = surveyYear,
            ownSchoolName = ownSchoolName,
            currentClassLabel = classLabel,
            currentRollNo = rollNo,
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
        if (plan.dob.isNotBlank()) dob = plan.dob
        ageOverrideText = plan.ageYearsOverride?.toString().orEmpty()
        if (plan.birthRegNo.isNotBlank()) birthRegNo = plan.birthRegNo
        if (plan.gender != SurveyGender.UNKNOWN) gender = plan.gender
        if (plan.specialNeeds != SurveySpecialNeedsType.NONE) specialNeeds = plan.specialNeeds
        if (plan.religion.isNotBlank()) religion = plan.religion
        if (plan.village.isNotBlank()) village = plan.village
        if (plan.post.isNotBlank()) post = plan.post
        if (plan.union.isNotBlank()) union = plan.union
        if (plan.upazila.isNotBlank()) upazila = plan.upazila
        if (plan.district.isNotBlank()) district = plan.district
        if (plan.birthPlace.isNotBlank()) birthPlace = plan.birthPlace
        if (plan.mobile.isNotBlank()) mobile = plan.mobile
        if (plan.addressNote.isNotBlank()) addressNote = plan.addressNote
        if (plan.linkedStudentId.isNotBlank()) linkedStudentId = plan.linkedStudentId

        status = plan.educationStatus
        institutionName = plan.institutionName
        classLabel = plan.classLabel
        rollNo = plan.rollNo
        attendsRegularly = plan.attendsRegularly

        if (plan.householdId.isNotBlank() && selectedHouseholdId.isBlank()) {
            selectedHouseholdId = plan.householdId
            if (plan.householdNo.isNotBlank()) householdNoText = plan.householdNo
            plan.householdMembers?.let { householdMembersText = it.toString() }
            if (plan.householdHeadName.isNotBlank()) householdHeadName = plan.householdHeadName
        } else if (plan.householdHeadName.isNotBlank() && householdHeadName.isBlank()) {
            householdHeadName = plan.householdHeadName
        }

        if (plan.post.isNotBlank() || plan.union.isNotBlank() || plan.birthPlace.isNotBlank() || plan.addressNote.isNotBlank()) {
            showFullAddressSection = true
        }
        if (plan.nameEn.isNotBlank() || plan.fatherEn.isNotBlank() || plan.motherEn.isNotBlank()) {
            showEnglishSection = true
        }

        lastAppliedCandidateKey = candidate.key
        showInlineSuggestions = false
        autoFillBanner = plan.sourceSummaryBn to plan.excludedFieldsNoteBn
    }

    fun applyBirthCertPrefill(prefill: SurveyBirthCertPrefill) {
        if (prefill.name.isNotBlank()) name = prefill.name
        if (prefill.nameEn.isNotBlank()) nameEn = prefill.nameEn
        if (prefill.fatherName.isNotBlank()) fatherName = prefill.fatherName
        if (prefill.fatherEn.isNotBlank()) fatherEn = prefill.fatherEn
        if (prefill.motherName.isNotBlank()) motherName = prefill.motherName
        if (prefill.motherEn.isNotBlank()) motherEn = prefill.motherEn
        if (prefill.dob.isNotBlank()) dob = prefill.dob
        if (prefill.birthRegNo.isNotBlank()) birthRegNo = prefill.birthRegNo
        if (prefill.gender != SurveyGender.UNKNOWN) gender = prefill.gender
        if (prefill.village.isNotBlank()) village = prefill.village
        if (prefill.post.isNotBlank()) post = prefill.post
        if (prefill.union.isNotBlank()) union = prefill.union
        if (prefill.upazila.isNotBlank()) upazila = prefill.upazila
        if (prefill.district.isNotBlank()) district = prefill.district
        if (prefill.birthPlace.isNotBlank()) birthPlace = prefill.birthPlace
        if (prefill.religion.isNotBlank()) religion = prefill.religion
        if (prefill.mobile.isNotBlank()) mobile = prefill.mobile
        if (prefill.matchedStudentId.isNotBlank()) linkedStudentId = prefill.matchedStudentId

        if (prefill.post.isNotBlank() || prefill.union.isNotBlank() || prefill.birthPlace.isNotBlank()) {
            showFullAddressSection = true
        }
        if (prefill.nameEn.isNotBlank() || prefill.fatherEn.isNotBlank() || prefill.motherEn.isNotBlank()) {
            showEnglishSection = true
        }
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
                currentRollNo = rollNo,
                currentStatus = status,
                currentInstitutionName = institutionName,
                currentAttendsRegularly = attendsRegularly
            )
            status = plan.educationStatus
            if (plan.institutionName.isNotBlank()) institutionName = plan.institutionName
            if (plan.classLabel.isNotBlank()) classLabel = plan.classLabel
            if (plan.rollNo.isNotBlank()) rollNo = plan.rollNo
            if (plan.attendsRegularly.isNotBlank()) attendsRegularly = plan.attendsRegularly
            if (mobile.isBlank() && plan.mobile.isNotBlank()) mobile = plan.mobile
            if (village.isBlank() && plan.village.isNotBlank()) village = plan.village
            if (plan.householdId.isNotBlank() && selectedHouseholdId.isBlank()) {
                selectedHouseholdId = plan.householdId
                if (plan.householdNo.isNotBlank()) householdNoText = plan.householdNo
                plan.householdMembers?.let { householdMembersText = it.toString() }
                if (plan.householdHeadName.isNotBlank()) householdHeadName = plan.householdHeadName
            }
            if (plan.linkedStudentId.isNotBlank()) linkedStudentId = plan.linkedStudentId
            lastAppliedCandidateKey = matchedCand.key
            autoFillBanner = "জন্ম নিবন্ধন + ${plan.sourceSummaryBn}" to plan.excludedFieldsNoteBn
        } else {
            autoFillBanner = "জন্ম নিবন্ধন সনদ থেকে তথ্য বসানো হয়েছে" to "প্রয়োজনে শ্রেণি, খানা ও শিক্ষা অবস্থা যাচাই করে সংরক্ষণ করুন।"
        }
    }

    LaunchedEffect(initialBirthCertPrefill) {
        if (initialBirthCertPrefill != null) {
            applyBirthCertPrefill(initialBirthCertPrefill)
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

    val ageCutoffStr = remember(workingDb, surveyYear, settings) {
        workingDb.configForYear(surveyYear, settings).ageCutoffDate
    }
    val ageState = remember(dob, ageOverrideText, ageCutoffStr, surveyYear) {
        resolveSurveyAgeFieldState(
            dobRaw = dob,
            manualAgeText = ageOverrideText,
            cutoffDateRaw = ageCutoffStr,
            surveyYear = surveyYear
        )
    }
    val computedDobAge = ageState.computedAgeYears

    val classQuickOptions = remember { listOf("প্রাক-প্রাথমিক", "১ম", "২য়", "৩য়", "৪র্থ", "৫ম", "৬ষ্ঠ", "৭ম", "৮ম", "Hold") }
    val attendanceOptions = remember { listOf("হ্যাঁ", "না", "প্রযোজ্য নয়") }

    fun submitSave() {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val childId = initialChild?.id ?: "srv_${System.currentTimeMillis().toString().takeLast(6)}"
        val memberCount = householdMembersText.toIntOrNull()?.coerceIn(1, 50) ?: 4
        val resolvedHeadName = householdHeadName.trim()
            .ifBlank { fatherName.trim() }
            .ifBlank { motherName.trim() }
            .ifBlank { cleanName }
        val resolvedUpazila = upazila.trim().ifBlank { DEFAULT_UPAZILA }
        val resolvedDistrict = district.trim().ifBlank { DEFAULT_DISTRICT }
        val targetHhId: String
        val hhObj: SurveyHousehold?
        if (selectedHouseholdId.isNotBlank()) {
            targetHhId = selectedHouseholdId
            val prevHh = households.firstOrNull { it.id == selectedHouseholdId }
            hhObj = prevHh?.copy(
                houseNo = householdNoText.trim().ifBlank { prevHh.houseNo },
                headName = householdHeadName.trim().ifBlank { prevHh.headName },
                village = village.trim().ifBlank { prevHh.village },
                union = union.trim().ifBlank { prevHh.union },
                upazila = resolvedUpazila,
                district = resolvedDistrict,
                mobile = mobile.trim().ifBlank { prevHh.mobile },
                addressNote = addressNote.trim().ifBlank { prevHh.addressNote },
                totalFamilyMembers = memberCount,
                updatedAtMs = System.currentTimeMillis()
            )
        } else {
            val generatedHhId = "hh_${System.currentTimeMillis().toString().takeLast(6)}"
            targetHhId = generatedHhId
            hhObj = SurveyHousehold(
                id = generatedHhId,
                houseNo = householdNoText.trim(),
                headName = resolvedHeadName,
                village = village.trim(),
                union = union.trim(),
                upazila = resolvedUpazila,
                district = resolvedDistrict,
                mobile = mobile.trim(),
                addressNote = addressNote.trim(),
                totalFamilyMembers = memberCount,
                isCatchmentArea = enrollmentSource == SurveyEnrollmentSource.IN_CATCHMENT_SURVEY
            )
        }

        val nextChild = SurveyChildRecord(
            id = childId,
            householdId = targetHhId,
            name = cleanName,
            nameEn = nameEn.trim(),
            fatherName = fatherName.trim(),
            fatherEn = fatherEn.trim(),
            motherName = motherName.trim(),
            motherEn = motherEn.trim(),
            dob = dob.trim(),
            birthRegNo = birthRegNo.trim(),
            gender = gender,
            specialNeeds = specialNeeds,
            religion = religion.trim().ifBlank { "ইসলাম" },
            village = village.trim(),
            post = post.trim(),
            union = union.trim(),
            upazila = resolvedUpazila,
            district = resolvedDistrict,
            birthPlace = birthPlace.trim(),
            mobile = mobile.trim(),
            addressNote = addressNote.trim(),
            linkedStudentId = linkedStudentId.trim(),
            createdYear = initialChild?.createdYear ?: surveyYear
        )
        val nextSnap = SurveyYearSnapshot(
            snapshotId = initialSnapshot?.snapshotId ?: "${surveyYear}_$childId",
            childId = childId,
            surveyYear = surveyYear,
            ageYearsOverride = if (computedDobAge != null) null else ageOverrideText.toIntOrNull(),
            educationStatus = status,
            institutionName = if (status == SurveyEducationStatus.OWN_SCHOOL) {
                institutionName.trim().ifBlank { ownSchoolName }
            } else {
                institutionName.trim()
            },
            classLabel = classLabel.trim(),
            rollNo = rollNo.trim(),
            enrollmentSource = enrollmentSource,
            isRepeater = isRepeater,
            attendsRegularly = attendsRegularly.trim(),
            dropoutReason = dropoutReason.trim(),
            entryDate = entryDate.trim().ifBlank { todayEntryStr },
            remarks = remarks.trim(),
            confirmedAtMs = System.currentTimeMillis()
        )
        onSave(nextChild, nextSnap, hhObj)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler { onDismiss() }

        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .widthIn(max = 720.dp)
                .heightIn(max = 800.dp)
                .imePadding(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, SlateOutline)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Surface(
                    color = TealSoft.copy(alpha = 0.7f),
                    border = BorderStroke(0.5.dp, SlateOutline.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (initialChild == null) "নতুন শিশু ও তথ্য যোগ" else "শিশুর তথ্য সম্পাদনা",
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = SlateText
                            )
                            Text(
                                text = "জরিপ বছর: ${bn(surveyYear.toString())} • দ্রুত কলাম ও ১-সারি নির্বাচন",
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
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (onOpenBirthCertScanner != null) {
                            Surface(
                                onClick = {
                                    onOpenBirthCertScanner { cert, rel, mob, matchedStu ->
                                        val prefill = ChildSurveySmartAssist.fromExtractedBirthCert(
                                            cert = cert,
                                            religion = rel,
                                            mobile = mob,
                                            matchedStudentId = matchedStu?.id
                                        )
                                        applyBirthCertPrefill(prefill)
                                    }
                                },
                                color = TealSoft.copy(alpha = 0.78f),
                                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("survey_dialog_scan_birth_cert_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.QrCodeScanner,
                                        contentDescription = "জন্ম নিবন্ধন স্ক্যান বা পেস্ট",
                                        tint = TealDark,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            "জন্ম নিবন্ধন স্ক্যান / পেস্ট করে বসান",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TealDark
                                        )
                                        Text(
                                            "BDRIS / QR / ছবি বা টেক্সট থেকে তথ্য অটো-বসবে",
                                            fontSize = 10.5.sp,
                                            color = SlateText
                                        )
                                    }
                                    Surface(
                                        color = surveySelectedFillColor(),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            "স্ক্যান",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        autoFillBanner?.let { (srcTitle, excludedNote) ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = TealSoft.copy(alpha = 0.65f)),
                                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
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

                        // Section 1: শিশু ও অভিভাবক পরিচয়
                        SurveyDialogSectionCard(
                            title = "শিশুর মূল পরিচয়",
                            icon = Icons.Rounded.Person,
                            accent = TealPrimary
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
                                placeholder = { Text("নাম, পিতা, গ্রাম, মোবাইল, BRN বা সাল দিয়ে খুঁজুন...", fontSize = 12.sp) },
                                supportingText = if (crossSessionCandidates.isNotEmpty()) {
                                    {
                                        Text(
                                            "সকল সেশনের (${bn(crossSessionCandidates.size.toString())} জন) তথ্য থেকে খুঁজুন — শুধু নাম সেভ হবে",
                                            fontSize = 10.5.sp
                                        )
                                    }
                                } else null,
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

                            if (crossSessionCandidates.isNotEmpty() && !showInlineSuggestions) {
                                OutlinedButton(
                                    onClick = { showCandidatePicker = true },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 42.dp)
                                        .testTag("survey_browse_candidates_btn")
                                ) {
                                    Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp), tint = IndigoOffice)
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "যেকোনো সেশন / প্রাক্তন / পূর্বের জরিপ থেকে বাছুন (${bn(crossSessionCandidates.size.toString())} জন)",
                                        fontSize = 11.5.sp,
                                        color = IndigoOffice,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (showInlineSuggestions && allSearchMatches.isNotEmpty()) {
                                SurveyInlineSuggestionCard(
                                    matches = allSearchMatches.take(5),
                                    totalMatchCount = allSearchMatches.size,
                                    onSelectCandidate = { cand -> applyCandidateAutoFill(cand) },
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
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                            onClick = { applyCandidateAutoFill(liveExactMatch) },
                                            modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                                        ) {
                                            Text("অটো-ফিল", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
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
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = motherName,
                                    onValueChange = { motherName = it },
                                    label = { Text("মাতার নাম") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // জন্মতারিখ (টাইপ বা ক্যালেন্ডার) + বয়স (অটো অথবা ম্যানুয়াল) — ২ কলাম
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                OutlinedTextField(
                                    value = dob,
                                    onValueChange = { dob = it },
                                    label = { Text("জন্মতারিখ (dd/MM/yyyy)") },
                                    placeholder = { Text("15/06/2019 বা ক্যালেন্ডার") },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { showDobCalendar = true },
                                            modifier = Modifier
                                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                .testTag("survey_dob_calendar_btn")
                                        ) {
                                            Icon(
                                                Icons.Rounded.CalendarMonth,
                                                contentDescription = "ক্যালেন্ডার থেকে জন্মতারিখ বাছুন",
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
                                            ageOverrideText = fromBn(next).filter { ch -> ch.isDigit() }.take(2)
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
                            if (computedDobAge != null) {
                                Text(
                                    "জন্মতারিখ থেকে অটো বয়স (${bn(surveyYear.toString())} কাটঅফ): ${bn(computedDobAge.toString())} বছর (মুছলে ম্যানুয়ালি লেখা যাবে)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TealDark
                                )
                            } else {
                                Text(
                                    "জন্মতারিখ না জানা থাকলে ডানপাশের ঘরে সরাসরি বয়স (বছর) লিখতে পারবেন",
                                    fontSize = 10.5.sp,
                                    color = SlateMuted
                                )
                            }

                            // BRN ও মোবাইল — ২ কলাম
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = birthRegNo,
                                    onValueChange = { birthRegNo = fromBn(it).filter { ch -> ch.isDigit() }.take(17) },
                                    label = { Text("জন্মনিবন্ধন (১৭ অঙ্ক)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1.25f).testTag("survey_child_brn_input")
                                )
                                OutlinedTextField(
                                    value = mobile,
                                    onValueChange = { mobile = it },
                                    label = { Text("মোবাইল নম্বর") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    modifier = Modifier.weight(0.95f)
                                )
                            }

                            // গ্রাম ও খানা/বাড়ি নং — ২ কলাম + গ্রাম চিপস এক রো-তে
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = village,
                                    onValueChange = { village = it },
                                    label = { Text("গ্রাম") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.25f)
                                )
                                OutlinedTextField(
                                    value = householdNoText,
                                    onValueChange = { householdNoText = it },
                                    label = { Text("খানা / বাড়ি নং") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.85f)
                                )
                            }
                            if (fieldSuggestions.villages.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("গ্রাম (দ্রুত বাছাই — ১ সারিতে)", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = SlateMuted)
                                    SurveyFieldSuggestionChips(
                                        currentValue = village,
                                        suggestions = fieldSuggestions.villages,
                                        onSelect = { village = it }
                                    )
                                }
                            }

                            // লিঙ্গ — ১ সারিতে
                            SurveySingleRowChoiceStrip(
                                label = "লিঙ্গ",
                                options = SurveyGender.entries.toList(),
                                selected = gender,
                                labelOf = { it.labelBn },
                                onSelect = { gender = it }
                            )

                            // ধর্ম — ১ সারিতে
                            SurveySingleRowChoiceStrip(
                                label = "ধর্ম",
                                options = RELIGIONS,
                                selected = religion,
                                labelOf = { it },
                                onSelect = { religion = it }
                            )

                            // বিশেষ চাহিদা — ১ সারিতে
                            SurveySingleRowChoiceStrip(
                                label = "বিশেষ চাহিদাসম্পন্ন",
                                options = SurveySpecialNeedsType.entries.toList(),
                                selected = specialNeeds,
                                labelOf = { it.shortBn },
                                onSelect = { specialNeeds = it }
                            )
                        }

                        // Collapsible Full Address & Birth Place
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.85f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showFullAddressSection = !showFullAddressSection }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "পূর্ণ ঠিকানা ও জন্মস্থান (ডাকঘর, ইউনিয়ন, উপজেলা)",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = SlateText,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        if (showFullAddressSection) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = if (showFullAddressSection) "ঠিকানা লুকান" else "ঠিকানা দেখুন",
                                        tint = SlateMuted
                                    )
                                }
                                AnimatedVisibility(visible = showFullAddressSection) {
                                    Column(
                                        modifier = Modifier.padding(top = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = post,
                                                onValueChange = { post = it },
                                                label = { Text("ডাকঘর") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedTextField(
                                                value = union,
                                                onValueChange = { union = it },
                                                label = { Text("ইউনিয়ন / পৌরসভা") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        SurveyFieldSuggestionChips(
                                            currentValue = post,
                                            suggestions = fieldSuggestions.posts,
                                            onSelect = { post = it }
                                        )
                                        SurveyFieldSuggestionChips(
                                            currentValue = union,
                                            suggestions = fieldSuggestions.unions,
                                            onSelect = { union = it }
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = upazila,
                                                onValueChange = { upazila = it },
                                                label = { Text("উপজেলা / থানা") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedTextField(
                                                value = district,
                                                onValueChange = { district = it },
                                                label = { Text("জেলা") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = birthPlace,
                                                onValueChange = { birthPlace = it },
                                                label = { Text("জন্মস্থান") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedTextField(
                                                value = addressNote,
                                                onValueChange = { addressNote = it },
                                                label = { Text("বাড়ির বিবরণ (ঐচ্ছিক)") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Collapsible English Name/Parents
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.85f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showEnglishSection = !showEnglishSection }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "ইংরেজি তথ্য (নাম, পিতা, মাতা — ঐচ্ছিক)",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = SlateText,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        if (showEnglishSection) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = if (showEnglishSection) "ইংরেজি তথ্য লুকান" else "ইংরেজি তথ্য দেখুন",
                                        tint = SlateMuted
                                    )
                                }
                                AnimatedVisibility(visible = showEnglishSection) {
                                    Column(
                                        modifier = Modifier.padding(top = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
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
                        }

                        // Section 2: শিক্ষা অবস্থা ও শ্রেণি
                        SurveyDialogSectionCard(
                            title = "শিক্ষা তথ্য (${bn(surveyYear.toString())})",
                            icon = Icons.Rounded.School,
                            accent = TealPrimary
                        ) {
                            // শিক্ষা অবস্থা — ১ সারিতে
                            SurveySingleRowChoiceStrip(
                                label = "শিক্ষা অবস্থা",
                                options = SurveyEducationStatus.entries.toList(),
                                selected = status,
                                labelOf = { it.shortBn },
                                onSelect = { st ->
                                    status = st
                                    if (st == SurveyEducationStatus.OWN_SCHOOL && institutionName.isBlank()) {
                                        institutionName = ownSchoolName
                                    } else if (st == SurveyEducationStatus.NOT_ENROLLED || st == SurveyEducationStatus.DROPOUT) {
                                        institutionName = ""
                                    }
                                }
                            )

                            if (status == SurveyEducationStatus.OWN_SCHOOL ||
                                status == SurveyEducationStatus.OTHER_SCHOOL ||
                                status == SurveyEducationStatus.HOLD_OR_COMPLETED
                            ) {
                                // শ্রেণি বাছাই — ১ সারিতে
                                SurveySingleRowChoiceStrip(
                                    label = "শ্রেণি (দ্রুত বাছাই)",
                                    options = classQuickOptions,
                                    selected = classLabel,
                                    labelOf = { it },
                                    onSelect = { classLabel = it }
                                )

                                if (isWide) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = institutionName,
                                            onValueChange = { institutionName = it },
                                            label = { Text("প্রতিষ্ঠান / বিদ্যালয়") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1.5f)
                                        )
                                        OutlinedTextField(
                                            value = classLabel,
                                            onValueChange = { classLabel = it },
                                            label = { Text("শ্রেণি") },
                                            singleLine = true,
                                            modifier = Modifier.weight(0.75f)
                                        )
                                        OutlinedTextField(
                                            value = rollNo,
                                            onValueChange = { rollNo = it },
                                            label = { Text("রোল") },
                                            singleLine = true,
                                            modifier = Modifier.weight(0.65f)
                                        )
                                    }
                                } else {
                                    OutlinedTextField(
                                        value = institutionName,
                                        onValueChange = { institutionName = it },
                                        label = { Text("প্রতিষ্ঠান / বিদ্যালয় বা মাদ্রাসার নাম") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = classLabel,
                                            onValueChange = { classLabel = it },
                                            label = { Text("শ্রেণি (লিখুন/বাছুন)") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1.1f)
                                        )
                                        OutlinedTextField(
                                            value = rollNo,
                                            onValueChange = { rollNo = it },
                                            label = { Text("রোল নম্বর") },
                                            singleLine = true,
                                            modifier = Modifier.weight(0.8f)
                                        )
                                    }
                                }
                                if (status == SurveyEducationStatus.OTHER_SCHOOL) {
                                    SurveyFieldSuggestionChips(
                                        currentValue = institutionName,
                                        suggestions = fieldSuggestions.institutions,
                                        onSelect = { institutionName = it }
                                    )
                                }
                            }

                            // ভর্তির উৎস — ১ সারিতে
                            SurveySingleRowChoiceStrip(
                                label = "ভর্তির উৎস / জরিপ এলাকা",
                                options = SurveyEnrollmentSource.entries.toList(),
                                selected = enrollmentSource,
                                labelOf = { it.labelBn },
                                onSelect = { enrollmentSource = it }
                            )

                            // নিয়মিত উপস্থিতি — ১ সারিতে + রিপিটার সুইচ
                            SurveySingleRowChoiceStrip(
                                label = "বিদ্যালয়ে নিয়মিত উপস্থিত?",
                                options = attendanceOptions,
                                selected = attendsRegularly,
                                labelOf = { it },
                                onSelect = { opt -> attendsRegularly = if (attendsRegularly == opt) "" else opt }
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("পুনরাবৃত্তি শিক্ষার্থী (Repeater)?", fontSize = 12.5.sp, color = SlateText)
                                Switch(checked = isRepeater, onCheckedChange = { isRepeater = it })
                            }

                            if (status == SurveyEducationStatus.DROPOUT || status == SurveyEducationStatus.NOT_ENROLLED || dropoutReason.isNotBlank()) {
                                Text("লেখাপড়া ছেড়ে দেওয়ার কারণ (যদি থাকে)", fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, color = SlateText)
                                SurveyFieldSuggestionChips(
                                    currentValue = dropoutReason,
                                    suggestions = fieldSuggestions.dropoutReasons,
                                    onSelect = { dropoutReason = it }
                                )
                                OutlinedTextField(
                                    value = dropoutReason,
                                    onValueChange = { dropoutReason = it },
                                    label = { Text("কারণ লিখুন") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            // এন্ট্রি তারিখ ও মন্তব্য — ২ কলাম
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = entryDate,
                                    onValueChange = { entryDate = it },
                                    label = { Text("এন্ট্রি তারিখ") },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { showEntryCalendar = true },
                                            modifier = Modifier
                                                .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                                                .testTag("survey_entry_calendar_btn")
                                        ) {
                                            Icon(Icons.Rounded.CalendarMonth, contentDescription = "এন্ট্রি তারিখ বাছুন", tint = TealPrimary)
                                        }
                                    },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = remarks,
                                    onValueChange = { remarks = it },
                                    label = { Text("মন্তব্য / নোট") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.1f)
                                )
                            }
                            if (entryDate.trim() != todayEntryStr) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(
                                        selected = false,
                                        onClick = { entryDate = todayEntryStr },
                                        label = { Text("আজকের তারিখ বসান (${bn(todayEntryStr)})", fontSize = 11.sp) },
                                        colors = surveyFilterChipColors(),
                                        border = surveyFilterChipBorder(false)
                                    )
                                }
                            }
                            SurveyFieldSuggestionChips(
                                currentValue = remarks,
                                suggestions = fieldSuggestions.remarks,
                                onSelect = { remarks = it }
                            )
                        }

                        // Section 3: খানা ও পরিবারের সদস্য তথ্য
                        SurveyDialogSectionCard(
                            title = "খানা ও পরিবারের সদস্য",
                            icon = Icons.Rounded.Home,
                            accent = IndigoOffice
                        ) {
                            if (households.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("পূর্বের খানা বাছুন (১ সারিতে)", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = SlateMuted)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val isNewSelected = selectedHouseholdId.isBlank()
                                        FilterChip(
                                            selected = isNewSelected,
                                            onClick = { selectedHouseholdId = "" },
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
                                        households.take(15).forEach { hh ->
                                            val isSelected = selectedHouseholdId == hh.id
                                            val lbl = "${hh.headName.ifBlank { hh.id }} (${bn(hh.totalFamilyMembers.toString())} জন)"
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = {
                                                    selectedHouseholdId = hh.id
                                                    householdMembersText = hh.totalFamilyMembers.toString()
                                                    householdNoText = hh.houseNo
                                                    householdHeadName = hh.headName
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
                                OutlinedTextField(
                                    value = householdHeadName,
                                    onValueChange = { householdHeadName = it },
                                    label = { Text("খানা প্রধান (ফাঁকায় পিতা/মাতা)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.45f)
                                )
                                OutlinedTextField(
                                    value = householdMembersText,
                                    onValueChange = { householdMembersText = fromBn(it).filter { ch -> ch.isDigit() }.take(2) },
                                    label = { Text("সদস্য *") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(0.75f)
                                )
                            }
                            SurveyFieldSuggestionChips(
                                currentValue = householdHeadName,
                                suggestions = fieldSuggestions.householdHeads,
                                onSelect = { householdHeadName = it }
                            )
                        }
                    }
                }

                HorizontalDivider(color = SlateOutline)

                // Footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val liveSummary = buildList {
                        computedDobAge?.let { add("বয়স ${bn(it.toString())}+") }
                            ?: ageOverrideText.toIntOrNull()?.let { add("বয়স ${bn(it.toString())}+") }
                        if (classLabel.isNotBlank()) add(classLabel)
                        if (village.isNotBlank()) add(village)
                    }.joinToString(" · ")
                    Text(
                        text = liveSummary.ifBlank { if (name.isBlank()) "* শিশুর নাম আবশ্যক" else "সংরক্ষণের জন্য প্রস্তুত" },
                        fontSize = 11.5.sp,
                        color = if (name.isBlank()) SlateMuted else TealDark,
                        fontWeight = if (name.isNotBlank()) FontWeight.Medium else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("বাতিল")
                        }
                        Button(
                            onClick = { submitSave() },
                            enabled = name.trim().isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = surveySelectedFillColor()),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("survey_save_child_btn")
                        ) {
                            Text("সংরক্ষণ করুন", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showDobCalendar) {
        val initialDobMillis = remember(dob, surveyYear) {
            (ChildSurveyEngine.parseSurveyDate(dob) ?: SimpleCalendarDate((surveyYear - 6).coerceIn(1990, 2040), 1, 1))
                .toUtcMidnightMillis()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialDobMillis)
        DatePickerDialog(
            onDismissRequest = { showDobCalendar = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            dob = StudentProfileHelper.utcPickerMillisToDate(millis).toAsciiDdMmYyyy()
                        }
                        showDobCalendar = false
                    },
                    modifier = Modifier.testTag("survey_dob_calendar_confirm_btn")
                ) {
                    Text("নিশ্চিত করুন", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDobCalendar = false }) { Text("বাতিল") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showEntryCalendar) {
        val initialEntryMillis = remember(entryDate) {
            (ChildSurveyEngine.parseSurveyDate(entryDate) ?: StudentProfileHelper.todayLocalDate())
                .toUtcMidnightMillis()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialEntryMillis)
        DatePickerDialog(
            onDismissRequest = { showEntryCalendar = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            entryDate = StudentProfileHelper.utcPickerMillisToDate(millis).toAsciiDdMmYyyy()
                        }
                        showEntryCalendar = false
                    }
                ) {
                    Text("নিশ্চিত করুন", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEntryCalendar = false }) { Text("বাতিল") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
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
            }
        )
    }
}

@Composable
private fun SurveyDialogSectionCard(
    title: String,
    icon: ImageVector,
    accent: Color,
    content: @Composable () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    color = accent
                )
            }
            content()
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
            horizontalArrangement = Arrangement.spacedBy(6.dp),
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
