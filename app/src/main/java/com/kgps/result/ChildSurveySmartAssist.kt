package com.kgps.result

import com.kgps.result.ai.ExtractedBirthCertificate
import java.text.Normalizer
import java.util.Locale

enum class SurveyCandidateSourceKind(val labelBn: String) {
    CURRENT_STUDENT("বর্তমান সেশন"),
    PAST_SESSION_STUDENT("পূর্বের সেশন"),
    ARCHIVED_LEAVER("প্রাক্তন/অন্যত্র"),
    SURVEY_RECORD("পূর্বের জরিপ"),
    FORMER_REFERENCE("প্রাক্তন (সার্চ/প্রি-ফিল)")
}

data class SurveyCrossSessionCandidate(
    val key: String,
    val name: String,
    val nameEn: String = "",
    val fatherName: String = "",
    val fatherEn: String = "",
    val motherName: String = "",
    val motherEn: String = "",
    val dob: String = "",
    val resolvedAgeYears: Int? = null,
    val birthRegNo: String = "",
    val gender: SurveyGender = SurveyGender.UNKNOWN,
    val specialNeeds: SurveySpecialNeedsType = SurveySpecialNeedsType.NONE,
    val religion: String = "ইসলাম",
    val village: String = "",
    val post: String = "",
    val union: String = "",
    val upazila: String = "",
    val district: String = "",
    val birthPlace: String = "",
    val mobile: String = "",
    val addressNote: String = "",
    val classLabel: String = "",
    val rollNo: String = "",
    val sessionYearLabel: String = "",
    val sessionYearInt: Int? = null,
    val isCurrentActiveSession: Boolean = false,
    val isArchivedLeaver: Boolean = false,
    val leaverCategory: LeaverCategory? = null,
    val educationStatus: SurveyEducationStatus? = null,
    val institutionName: String = "",
    val householdId: String = "",
    val householdNo: String = "",
    val householdMembers: Int? = null,
    val householdHeadName: String = "",
    val linkedStudentId: String = "",
    val sourceKind: SurveyCandidateSourceKind = SurveyCandidateSourceKind.CURRENT_STUDENT,
    val previousClassLabel: String = "",
    val extraSearchText: String = ""
) {
    val searchHaystack: String by lazy {
        val rawParts = listOf(
            name,
            nameEn,
            fatherName,
            fatherEn,
            motherName,
            motherEn,
            village,
            post,
            union,
            upazila,
            district,
            birthPlace,
            mobile,
            birthRegNo,
            dob,
            classLabel,
            rollNo,
            sessionYearLabel,
            institutionName,
            householdNo,
            householdHeadName,
            religion,
            addressNote,
            extraSearchText,
            linkedStudentId,
            resolvedAgeYears?.toString().orEmpty(),
            leaverCategory?.labelBn.orEmpty(),
            sourceKind.labelBn
        ).filter { it.isNotBlank() }

        val joinedRaw = rawParts.joinToString(" ").lowercase(Locale.ROOT)
        val joinedAscii = fromBn(joinedRaw).lowercase(Locale.ROOT)
        val personTokens = listOf(name, fatherName, motherName, village)
            .map { ChildSurveyEngine.normalizePersonToken(it) }
            .filter { it.isNotBlank() }
            .joinToString(" ")
        "$joinedRaw $joinedAscii $personTokens"
    }

    fun suggestionParentRow(): String {
        val parts = mutableListOf<String>()
        if (fatherName.isNotBlank()) parts += "পিতা: $fatherName"
        if (motherName.isNotBlank()) parts += "মাতা: $motherName"
        return parts.joinToString(" | ")
    }

    fun suggestionMetaRow(): String {
        val parts = mutableListOf<String>()
        val classSessionPieces = buildList {
            if (classLabel.isNotBlank()) add(classLabel)
            val yr = bn(fromBn(sessionYearLabel).trim())
            if (yr.isNotBlank()) add(yr)
        }
        if (classSessionPieces.isNotEmpty()) {
            val tag = classSessionPieces.joinToString("-")
            val suffix = if (leaverCategory != null) " (${leaverCategory.labelBn})" else ""
            parts += "$tag$suffix"
        } else if (leaverCategory != null) {
            parts += leaverCategory.labelBn
        }
        if (resolvedAgeYears != null) parts += "বয়স: ${bn(resolvedAgeYears.toString())}"
        if (village.isNotBlank()) parts += "গ্রাম: $village"
        return parts.joinToString(" | ")
    }

    fun formatSuggestionLine(): String =
        listOf(name, suggestionParentRow(), suggestionMetaRow())
            .filter { it.isNotBlank() }
            .joinToString("\n")

    fun matchesQuery(rawQuery: String): Boolean {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return true
        val tokens = trimmed.lowercase(Locale.ROOT)
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
        if (tokens.isEmpty()) return true
        return tokens.all { tok ->
            val asciiTok = fromBn(tok)
            val normTok = ChildSurveyEngine.normalizePersonToken(tok)
            searchHaystack.contains(tok) ||
                (asciiTok.isNotBlank() && searchHaystack.contains(asciiTok)) ||
                (normTok.length >= 2 && searchHaystack.contains(normTok))
        }
    }
}

data class VillageAddressProfile(
    val village: String = "",
    val post: String = "",
    val union: String = "",
    val upazila: String = "",
    val district: String = ""
)

data class SurveyFieldSuggestions(
    val villages: List<String> = emptyList(),
    val unions: List<String> = emptyList(),
    val posts: List<String> = emptyList(),
    val upazilas: List<String> = emptyList(),
    val districts: List<String> = emptyList(),
    val birthPlaces: List<String> = emptyList(),
    val institutions: List<String> = emptyList(),
    val dropoutReasons: List<String> = emptyList(),
    val remarks: List<String> = emptyList(),
    val householdHeads: List<String> = emptyList(),
    val defaultPost: String = "",
    val defaultUnion: String = "",
    val defaultUpazila: String = DEFAULT_UPAZILA,
    val defaultDistrict: String = DEFAULT_DISTRICT,
    val villageAddressProfiles: Map<String, VillageAddressProfile> = emptyMap()
)

data class SurveyAutoFillPlan(
    val name: String,
    val nameEn: String,
    val fatherName: String,
    val fatherEn: String,
    val motherName: String,
    val motherEn: String,
    val dob: String,
    val ageYearsOverride: Int?,
    val birthRegNo: String,
    val gender: SurveyGender,
    val specialNeeds: SurveySpecialNeedsType,
    val religion: String,
    val village: String,
    val post: String,
    val union: String,
    val upazila: String,
    val district: String,
    val birthPlace: String,
    val mobile: String,
    val addressNote: String,
    val linkedStudentId: String,
    val educationStatus: SurveyEducationStatus,
    val institutionName: String,
    val classLabel: String,
    val rollNo: String,
    val attendsRegularly: String,
    val householdId: String,
    val householdNo: String,
    val householdMembers: Int?,
    val householdHeadName: String,
    val sourceSummaryBn: String,
    val excludedFieldsNoteBn: String,
    val previousClassLabel: String = ""
)

data class SurveyBirthCertPrefill(
    val name: String = "",
    val nameEn: String = "",
    val fatherName: String = "",
    val fatherEn: String = "",
    val motherName: String = "",
    val motherEn: String = "",
    val dob: String = "",
    val birthRegNo: String = "",
    val gender: SurveyGender = SurveyGender.UNKNOWN,
    val village: String = "",
    val post: String = "",
    val union: String = "",
    val upazila: String = "",
    val district: String = "",
    val birthPlace: String = "",
    val religion: String = "ইসলাম",
    val mobile: String = "",
    val matchedStudentId: String = ""
)

data class SurveySiblingFamilyPrefill(
    val sourceChildName: String = "",
    val fatherName: String = "",
    val fatherEn: String = "",
    val motherName: String = "",
    val motherEn: String = "",
    val religion: String = "ইসলাম",
    val mobile: String = "",
    val village: String = "",
    val post: String = "",
    val union: String = "",
    val upazila: String = "",
    val district: String = "",
    val addressNote: String = "",
    val householdId: String = "",
    val householdNo: String = "",
    val householdMembers: Int? = null,
    val householdHeadName: String = "",
    val sourceLabelBn: String = ""
)

data class SurveyDuplicateMatch(
    val child: SurveyChildRecord,
    val reasonBn: String,
    val alreadyInTargetYear: Boolean
)

enum class SurveyClassProgressionStatus {
    PROMOTED,
    SAME_CLASS,
    NEUTRAL
}

data class SurveyClassProgressionInfo(
    val status: SurveyClassProgressionStatus,
    val previousClassLabel: String = "",
    val suggestedNextClassLabel: String = "",
    val isManualOverride: Boolean = false
)

object ChildSurveySmartAssist {

    private fun extractYearInt(rawYear: String?): Int? {
        val digits = fromBn(rawYear.orEmpty()).filter { it.isDigit() }
        return if (digits.length >= 4) digits.take(4).toIntOrNull()?.takeIf { it in 1990..2100 } else null
    }

    private fun resolveStudentCustomValue(
        student: Student,
        settings: Settings,
        keywords: List<String>,
        englishVariant: Boolean? = null
    ): String {
        val matchedKeys = settings.customFields.filter { cf ->
            val combined = "${cf.label} ${cf.key}".lowercase(Locale.ROOT)
            val isEn = combined.contains("ইংরেজি") || combined.contains("english") || combined.endsWith("_en")
            val okVariant = when (englishVariant) {
                true -> isEn
                false -> !isEn
                null -> true
            }
            okVariant && keywords.any { kw -> combined.contains(kw) }
        }.map { it.key }
        for (k in matchedKeys) {
            val v = student.x[k]?.trim().orEmpty()
            if (v.isNotEmpty()) return v
        }
        return student.x.entries.firstOrNull { (k, v) ->
            if (v.isBlank()) return@firstOrNull false
            val low = k.lowercase(Locale.ROOT)
            val isEn = low.contains("ইংরেজি") || low.contains("english") || low.endsWith("_en")
            val okVariant = when (englishVariant) {
                true -> isEn
                false -> !isEn
                null -> true
            }
            okVariant && keywords.any { kw -> low.contains(kw) }
        }?.value?.trim().orEmpty()
    }

    private fun studentToCandidate(
        student: Student,
        settings: Settings,
        sessionYearLabel: String,
        targetSurveyYear: Int,
        cutoffDate: SimpleCalendarDate,
        isCurrentActiveSession: Boolean,
        leaverCategory: LeaverCategory? = null,
        households: List<SurveyHousehold> = emptyList(),
        surveyChildren: List<SurveyChildRecord> = emptyList()
    ): SurveyCrossSessionCandidate? {
        val cleanName = student.name.trim()
        if (cleanName.isEmpty()) return null
        val father = StudentProfileHelper.resolveFatherName(student, settings)
        val mother = StudentProfileHelper.resolveMotherName(student, settings)
        val dob = StudentProfileHelper.resolveDob(student, settings)
        val age = ChildSurveyEngine.parseSurveyDate(dob)?.let {
            StudentProfileHelper.calculateStudentAge(it.toAsciiDdMmYyyy(), cutoffDate)?.years
        }
        val brn = ChildSurveyEngine.resolveStudentBirthRegNo(student, settings)
        val clsLabel = ChildSurveyEngine.surveyClassLabelForStudent(student.cls, settings)
        val yearInt = extractYearInt(sessionYearLabel)
        val nameEn = resolveStudentCustomValue(student, settings, listOf("নাম", "name"), englishVariant = true)
        val fatherEn = resolveStudentCustomValue(student, settings, listOf("পিতা", "father"), englishVariant = true)
        val motherEn = resolveStudentCustomValue(student, settings, listOf("মাতা", "mother"), englishVariant = true)
        val birthPlace = resolveStudentCustomValue(student, settings, listOf("জন্মস্থান", "birth place", "birthplace"), englishVariant = false)

        val matchedHhId = ChildSurveyEngine.findOrCreateHouseholdId(
            existing = households,
            fatherName = father,
            motherName = mother,
            mobile = student.mobile,
            village = student.village,
            children = surveyChildren
        )
        val matchedHh = households.firstOrNull { it.id == matchedHhId }

        val sourceKind = when {
            leaverCategory != null -> SurveyCandidateSourceKind.ARCHIVED_LEAVER
            isCurrentActiveSession -> SurveyCandidateSourceKind.CURRENT_STUDENT
            else -> SurveyCandidateSourceKind.PAST_SESSION_STUDENT
        }
        val rollStr = if (student.roll > 0) student.roll.toString() else ""
        val yrCanonical = AcademicYearEngine.canonicalYearKey(sessionYearLabel).ifBlank { targetSurveyYear.toString() }

        return SurveyCrossSessionCandidate(
            key = "${sourceKind.name}_${yrCanonical}_${student.id}",
            name = cleanName,
            nameEn = nameEn,
            fatherName = father,
            fatherEn = fatherEn,
            motherName = mother,
            motherEn = motherEn,
            dob = dob,
            resolvedAgeYears = age,
            birthRegNo = brn,
            gender = ChildSurveyEngine.resolveStudentGender(student),
            specialNeeds = ChildSurveyEngine.resolveStudentSpecialNeeds(student),
            religion = student.religion.ifBlank { "ইসলাম" },
            village = student.village.trim(),
            post = student.post.trim(),
            union = student.union.trim(),
            upazila = student.upazila.trim(),
            district = student.district.trim(),
            birthPlace = birthPlace,
            mobile = student.mobile.trim(),
            classLabel = clsLabel,
            rollNo = rollStr,
            sessionYearLabel = yrCanonical,
            sessionYearInt = yearInt,
            isCurrentActiveSession = isCurrentActiveSession,
            isArchivedLeaver = leaverCategory != null,
            leaverCategory = leaverCategory,
            educationStatus = when (leaverCategory) {
                LeaverCategory.ALUMNI -> SurveyEducationStatus.OTHER_SCHOOL
                LeaverCategory.TRANSFERRED -> SurveyEducationStatus.OTHER_SCHOOL
                null -> SurveyEducationStatus.OWN_SCHOOL
            },
            institutionName = if (leaverCategory != null) "" else settings.school.trim(),
            householdId = matchedHh?.id.orEmpty(),
            householdNo = matchedHh?.houseNo.orEmpty(),
            householdMembers = matchedHh?.totalFamilyMembers,
            householdHeadName = matchedHh?.headName.orEmpty(),
            linkedStudentId = student.id,
            sourceKind = sourceKind
        )
    }

    fun buildCrossSessionCandidates(
        db: ChildSurveyDatabase,
        targetSurveyYear: Int,
        currentStudents: List<Student>,
        currentSettings: Settings,
        academicSessions: List<AcademicYearSession>
    ): List<SurveyCrossSessionCandidate> {
        val cfg = db.configForYear(targetSurveyYear, currentSettings)
        val cutoff = ChildSurveyEngine.parseSurveyDate(cfg.ageCutoffDate)
            ?: SimpleCalendarDate(targetSurveyYear - 1, 12, 31)

        val collected = mutableListOf<SurveyCrossSessionCandidate>()
        val activeYearCanonical = AcademicYearEngine.canonicalYearKey(currentSettings.year)
            .ifBlank { targetSurveyYear.toString() }

        // 1. Current active session students
        currentStudents.forEach { st ->
            studentToCandidate(
                student = st,
                settings = currentSettings,
                sessionYearLabel = activeYearCanonical,
                targetSurveyYear = targetSurveyYear,
                cutoffDate = cutoff,
                isCurrentActiveSession = true,
                households = db.households,
                surveyChildren = db.children
            )?.let { collected += it }
        }

        // 2. All academic sessions (other/past years + archived leavers)
        academicSessions.sortedByDescending {
            extractYearInt(it.year) ?: 0
        }.forEach { session ->
            val sessSettings = if (session.settings.school.isNotBlank() || session.settings.customFields.isNotEmpty()) {
                session.settings
            } else currentSettings
            val isSameAsActive = AcademicYearEngine.isSameYear(session.year, currentSettings.year)
            if (!isSameAsActive) {
                session.students.forEach { st ->
                    studentToCandidate(
                        student = st,
                        settings = sessSettings,
                        sessionYearLabel = session.year,
                        targetSurveyYear = targetSurveyYear,
                        cutoffDate = cutoff,
                        isCurrentActiveSession = false,
                        households = db.households,
                        surveyChildren = db.children
                    )?.let { collected += it }
                }
            }
            session.archivedLeavers.forEach { leaver ->
                val exitYr = leaver.exitYear.ifBlank { session.year }
                studentToCandidate(
                    student = leaver.student,
                    settings = sessSettings,
                    sessionYearLabel = exitYr,
                    targetSurveyYear = targetSurveyYear,
                    cutoffDate = cutoff,
                    isCurrentActiveSession = false,
                    leaverCategory = leaver.category,
                    households = db.households,
                    surveyChildren = db.children
                )?.let { collected += it }
            }
        }

        // 3. All ChildSurveyDatabase records across all survey years (latest snapshot per child)
        val hhById = db.households.associateBy { it.id }
        val snapsByChild = db.snapshots.groupBy { it.childId }
        db.children.forEach { child ->
            val snaps = snapsByChild[child.id].orEmpty().sortedByDescending { it.surveyYear }
            val preferredSnap = snaps.firstOrNull { it.surveyYear == targetSurveyYear } ?: snaps.firstOrNull()
            val hh = child.householdId.takeIf { it.isNotBlank() }?.let { hhById[it] }
            val snapYear = preferredSnap?.surveyYear ?: child.createdYear
            val age = ChildSurveyEngine.resolveAgeYears(child, preferredSnap, cfg.ageCutoffDate, targetSurveyYear)
            collected += SurveyCrossSessionCandidate(
                key = "SURVEY_${snapYear}_${child.id}",
                name = child.name.trim(),
                nameEn = child.nameEn.trim(),
                fatherName = child.fatherName.trim(),
                fatherEn = child.fatherEn.trim(),
                motherName = child.motherName.trim(),
                motherEn = child.motherEn.trim(),
                dob = child.dob.trim(),
                resolvedAgeYears = age,
                birthRegNo = child.birthRegNo.trim(),
                gender = child.gender,
                specialNeeds = child.specialNeeds,
                religion = child.religion.ifBlank { "ইসলাম" },
                village = child.village.ifBlank { hh?.village.orEmpty() }.trim(),
                post = child.post.trim(),
                union = child.union.ifBlank { hh?.union.orEmpty() }.trim(),
                upazila = child.upazila.ifBlank { hh?.upazila.orEmpty() }.trim(),
                district = child.district.ifBlank { hh?.district.orEmpty() }.trim(),
                birthPlace = child.birthPlace.trim(),
                mobile = child.mobile.ifBlank { hh?.mobile.orEmpty() }.trim(),
                addressNote = child.addressNote.ifBlank { hh?.addressNote.orEmpty() }.trim(),
                classLabel = preferredSnap?.classLabel.orEmpty(),
                rollNo = preferredSnap?.rollNo.orEmpty(),
                sessionYearLabel = snapYear.toString(),
                sessionYearInt = snapYear,
                isCurrentActiveSession = snapYear == targetSurveyYear,
                isArchivedLeaver = false,
                educationStatus = preferredSnap?.educationStatus,
                institutionName = preferredSnap?.institutionName.orEmpty(),
                householdId = hh?.id.orEmpty(),
                householdNo = hh?.houseNo.orEmpty(),
                householdMembers = hh?.totalFamilyMembers,
                householdHeadName = hh?.headName.orEmpty(),
                linkedStudentId = child.linkedStudentId,
                sourceKind = SurveyCandidateSourceKind.SURVEY_RECORD
            )
        }

        // 4. Registered Former Students in ChildSurveyDatabase (জরিপ নয়, শুধু সার্চ ও ফর্ম প্রি-ফিল রেফারেন্স)
        db.formerStudents.forEach { fs ->
            val exitYearInt = extractYearInt(fs.exitYear)
            val matchedHhId = ChildSurveyEngine.findMatchingHouseholdIdForPartialFamily(
                existing = db.households,
                children = db.children,
                fatherName = fs.fatherName,
                motherName = fs.motherName,
                village = fs.village,
                mobile = fs.mobile
            )
            val matchedHh = matchedHhId?.let { hhById[it] }
            val computedAge = ChildSurveyEngine.parseSurveyDate(fs.dob)?.let {
                StudentProfileHelper.calculateStudentAge(it.toAsciiDdMmYyyy(), cutoff)?.years
            }
            collected += SurveyCrossSessionCandidate(
                key = "FORMER_${fs.id}",
                name = fs.name.trim(),
                nameEn = fs.nameEn.trim(),
                fatherName = fs.fatherName.trim(),
                fatherEn = fs.fatherEn.trim(),
                motherName = fs.motherName.trim(),
                motherEn = fs.motherEn.trim(),
                dob = fs.dob.trim(),
                resolvedAgeYears = computedAge,
                birthRegNo = fs.birthRegNo.trim(),
                gender = fs.gender,
                specialNeeds = fs.specialNeeds,
                religion = fs.religion.ifBlank { "ইসলাম" },
                village = fs.village.trim(),
                post = fs.post.trim(),
                union = fs.union.trim(),
                upazila = fs.upazila.trim(),
                district = fs.district.trim(),
                birthPlace = fs.birthPlace.trim(),
                mobile = fs.mobile.trim(),
                addressNote = fs.addressNote.trim(),
                classLabel = fs.lastClassLabel.trim(),
                rollNo = fs.lastRollNo.trim(),
                sessionYearLabel = fs.exitYear.trim(),
                sessionYearInt = exitYearInt,
                isCurrentActiveSession = false,
                isArchivedLeaver = false,
                leaverCategory = null,
                educationStatus = null,
                institutionName = "",
                householdId = matchedHh?.id.orEmpty(),
                householdNo = matchedHh?.houseNo.orEmpty(),
                householdMembers = matchedHh?.totalFamilyMembers,
                householdHeadName = matchedHh?.headName.orEmpty(),
                linkedStudentId = fs.linkedStudentId.trim(),
                sourceKind = SurveyCandidateSourceKind.FORMER_REFERENCE,
                extraSearchText = fs.currentStatusNote.trim()
            )
        }

        // Deduplicate smartly: keep most authoritative/recent entry per (studentId) or (normalized name+father+session)
        val seenKeys = LinkedHashMap<String, SurveyCrossSessionCandidate>()
        val sortedRaw = collected.sortedWith(
            compareBy<SurveyCrossSessionCandidate> {
                when (it.sourceKind) {
                    SurveyCandidateSourceKind.CURRENT_STUDENT -> 0
                    SurveyCandidateSourceKind.SURVEY_RECORD -> 1
                    SurveyCandidateSourceKind.PAST_SESSION_STUDENT -> 2
                    SurveyCandidateSourceKind.ARCHIVED_LEAVER -> 3
                    SurveyCandidateSourceKind.FORMER_REFERENCE -> 4
                }
            }.thenByDescending { it.sessionYearInt ?: 0 }
                .thenBy { it.name }
        )

        sortedRaw.forEach { cand ->
            val nTok = ChildSurveyEngine.normalizePersonToken(cand.name)
            val fTok = ChildSurveyEngine.normalizePersonToken(cand.fatherName)
            val dedupeKey = if (cand.linkedStudentId.isNotBlank()) {
                "STU_${cand.linkedStudentId}"
            } else if (nTok.isNotEmpty() && fTok.isNotEmpty()) {
                "NF_${nTok}_$fTok"
            } else {
                cand.key
            }
            val existing = seenKeys[dedupeKey]
            val candPrevCls = if ((cand.sessionYearInt ?: targetSurveyYear) < targetSurveyYear) cand.classLabel.trim() else ""
            if (existing == null) {
                seenKeys[dedupeKey] = cand.copy(
                    previousClassLabel = cand.previousClassLabel.ifBlank { candPrevCls }
                )
            } else {
                val existingPrevCls = existing.previousClassLabel.ifBlank {
                    if ((existing.sessionYearInt ?: targetSurveyYear) < targetSurveyYear) existing.classLabel.trim() else ""
                }
                // Enrich missing personal fields from older/other records
                seenKeys[dedupeKey] = existing.copy(
                    nameEn = existing.nameEn.ifBlank { cand.nameEn },
                    fatherName = existing.fatherName.ifBlank { cand.fatherName },
                    fatherEn = existing.fatherEn.ifBlank { cand.fatherEn },
                    motherName = existing.motherName.ifBlank { cand.motherName },
                    motherEn = existing.motherEn.ifBlank { cand.motherEn },
                    dob = existing.dob.ifBlank { cand.dob },
                    resolvedAgeYears = existing.resolvedAgeYears ?: cand.resolvedAgeYears,
                    birthRegNo = existing.birthRegNo.ifBlank { cand.birthRegNo },
                    gender = if (existing.gender != SurveyGender.UNKNOWN) existing.gender else cand.gender,
                    specialNeeds = if (existing.specialNeeds != SurveySpecialNeedsType.NONE) existing.specialNeeds else cand.specialNeeds,
                    village = existing.village.ifBlank { cand.village },
                    post = existing.post.ifBlank { cand.post },
                    union = existing.union.ifBlank { cand.union },
                    upazila = existing.upazila.ifBlank { cand.upazila },
                    district = existing.district.ifBlank { cand.district },
                    birthPlace = existing.birthPlace.ifBlank { cand.birthPlace },
                    mobile = existing.mobile.ifBlank { cand.mobile },
                    addressNote = existing.addressNote.ifBlank { cand.addressNote },
                    householdId = existing.householdId.ifBlank { cand.householdId },
                    householdNo = existing.householdNo.ifBlank { cand.householdNo },
                    householdMembers = existing.householdMembers ?: cand.householdMembers,
                    householdHeadName = existing.householdHeadName.ifBlank { cand.householdHeadName },
                    previousClassLabel = existingPrevCls.ifBlank { candPrevCls }
                )
            }
        }
        return seenKeys.values.toList()
    }

    fun searchCandidates(
        candidates: List<SurveyCrossSessionCandidate>,
        query: String,
        limit: Int = 60
    ): List<SurveyCrossSessionCandidate> {
        val clean = query.trim()
        if (clean.isEmpty()) return candidates.take(limit)
        val qLower = clean.lowercase(Locale.ROOT)
        val qNorm = ChildSurveyEngine.normalizePersonToken(clean)
        return candidates
            .filter { it.matchesQuery(clean) }
            .sortedWith(
                compareByDescending<SurveyCrossSessionCandidate> {
                    val nLower = it.name.lowercase(Locale.ROOT)
                    val nNorm = ChildSurveyEngine.normalizePersonToken(it.name)
                    when {
                        nLower == qLower || (qNorm.isNotEmpty() && nNorm == qNorm) -> 4
                        nLower.startsWith(qLower) || (qNorm.isNotEmpty() && nNorm.startsWith(qNorm)) -> 3
                        nLower.contains(qLower) -> 2
                        else -> 1
                    }
                }.thenBy {
                    when (it.sourceKind) {
                        SurveyCandidateSourceKind.CURRENT_STUDENT -> 0
                        SurveyCandidateSourceKind.SURVEY_RECORD -> 1
                        SurveyCandidateSourceKind.PAST_SESSION_STUDENT -> 2
                        SurveyCandidateSourceKind.ARCHIVED_LEAVER -> 3
                        SurveyCandidateSourceKind.FORMER_REFERENCE -> 4
                    }
                }.thenByDescending { it.sessionYearInt ?: 0 }
                    .thenBy { it.name }
            )
            .take(limit)
    }

    fun findExactAutoMatch(
        candidates: List<SurveyCrossSessionCandidate>,
        name: String,
        fatherName: String,
        birthRegNo: String
    ): SurveyCrossSessionCandidate? {
        val brnDigits = fromBn(birthRegNo).filter { it.isDigit() }
        if (brnDigits.length >= 10) {
            val brnHit = candidates.firstOrNull { cand ->
                val cDigits = fromBn(cand.birthRegNo).filter { it.isDigit() }
                cDigits.length >= 10 && cDigits == brnDigits
            }
            if (brnHit != null) return brnHit
        }
        val nTok = ChildSurveyEngine.normalizePersonToken(name)
        val fTok = ChildSurveyEngine.normalizePersonToken(fatherName)
        if (nTok.length >= 3 && fTok.length >= 3) {
            val matches = candidates.filter { cand ->
                ChildSurveyEngine.normalizePersonToken(cand.name) == nTok &&
                    ChildSurveyEngine.normalizePersonToken(cand.fatherName) == fTok
            }
            if (matches.size == 1) return matches.first()
        }
        return null
    }

    fun resolveEnrollmentSourceForVillage(
        village: String,
        catchmentVillages: List<String>
    ): SurveyEnrollmentSource {
        val cleanCatchment = catchmentVillages
            .map { it.trim().replace(Regex("\\s+"), " ").lowercase(Locale.ROOT) }
            .filter { it.isNotEmpty() }
        if (cleanCatchment.isEmpty()) return SurveyEnrollmentSource.IN_CATCHMENT_SURVEY
        val cleanVillage = village.trim().replace(Regex("\\s+"), " ").lowercase(Locale.ROOT)
        if (cleanVillage.isEmpty()) return SurveyEnrollmentSource.IN_CATCHMENT_SURVEY
        return if (cleanCatchment.any { it == cleanVillage }) {
            SurveyEnrollmentSource.IN_CATCHMENT_SURVEY
        } else {
            SurveyEnrollmentSource.OUTSIDE_SURVEY
        }
    }

    fun promoteClassByYears(rawClassLabel: String, diffYears: Int): String {
        var current = rawClassLabel.trim()
        if (current.isEmpty() || diffYears <= 0) return current
        repeat(diffYears.coerceAtMost(10)) {
            if (current.equals("Hold", ignoreCase = true)) return "Hold"
            val next = ChildSurveyEngine.nextYearSuggestedClass(current)
            if (next == current) return current
            current = next
        }
        return current
    }

    fun inferEducationStatus(
        institutionName: String,
        ownSchoolName: String,
        classLabel: String,
        dropoutReason: String,
        previousYearStatus: SurveyEducationStatus? = null,
        hasLinkedOwnStudent: Boolean = false,
        ageYears: Int? = null,
        admissionAges: List<Int> = SurveyYearConfig.DEFAULT_ADMISSION_AGES
    ): SurveyEducationStatus {
        val cleanCls = classLabel.trim().lowercase(Locale.ROOT)
        if (cleanCls == "hold" || cleanCls == "on hold" || cleanCls.contains("হোল্ড") ||
            cleanCls.contains("ভাসমান") || cleanCls.contains("হদিস") ||
            cleanCls.contains("সমাপ্ত") || cleanCls.contains("প্রাক্তন")
        ) {
            return SurveyEducationStatus.HOLD_OR_COMPLETED
        }
        if (dropoutReason.trim().isNotEmpty()) {
            return SurveyEducationStatus.DROPOUT
        }
        val cleanInst = institutionName.trim().replace(Regex("\\s+"), " ").lowercase(Locale.ROOT)
        val cleanOwn = ownSchoolName.trim().replace(Regex("\\s+"), " ").lowercase(Locale.ROOT)
        if (cleanInst.isNotEmpty()) {
            val isOwn = cleanInst == "নিজ বিদ্যালয়" ||
                cleanInst == "নিজ বিদ্যালয়" ||
                cleanInst == "নিজ স্কুল" ||
                (cleanOwn.isNotEmpty() && (cleanInst == cleanOwn || cleanInst.contains(cleanOwn) || cleanOwn.contains(cleanInst)))
            return if (isOwn) SurveyEducationStatus.OWN_SCHOOL else SurveyEducationStatus.OTHER_SCHOOL
        }
        if (hasLinkedOwnStudent) {
            return SurveyEducationStatus.OWN_SCHOOL
        }
        if (ageYears != null) {
            val effectiveAges = admissionAges.ifEmpty { SurveyYearConfig.DEFAULT_ADMISSION_AGES }
            return if (ageYears in effectiveAges) {
                SurveyEducationStatus.NOT_ENROLLED
            } else {
                SurveyEducationStatus.DROPOUT
            }
        }
        if (previousYearStatus == SurveyEducationStatus.OWN_SCHOOL ||
            previousYearStatus == SurveyEducationStatus.OTHER_SCHOOL ||
            previousYearStatus == SurveyEducationStatus.DROPOUT
        ) {
            return SurveyEducationStatus.DROPOUT
        }
        return SurveyEducationStatus.NOT_ENROLLED
    }

    fun inferIsRepeater(
        db: ChildSurveyDatabase,
        childId: String?,
        linkedStudentId: String?,
        targetSurveyYear: Int,
        currentClassLabel: String,
        academicSessions: List<AcademicYearSession> = emptyList(),
        settings: Settings = DEFAULT_SETTINGS
    ): Boolean {
        val prog = resolveClassProgression(
            db = db,
            childId = childId,
            linkedStudentId = linkedStudentId,
            targetSurveyYear = targetSurveyYear,
            currentClassLabel = currentClassLabel,
            academicSessions = academicSessions,
            settings = settings
        )
        return prog.status == SurveyClassProgressionStatus.SAME_CLASS
    }

    fun resolveClassProgression(
        db: ChildSurveyDatabase,
        childId: String?,
        linkedStudentId: String?,
        targetSurveyYear: Int,
        currentClassLabel: String,
        manualOverride: String = "",
        isRepeaterFlag: Boolean = false,
        academicSessions: List<AcademicYearSession> = emptyList(),
        settings: Settings = DEFAULT_SETTINGS,
        fallbackPreviousClassLabel: String = "",
        childNameFallback: String = "",
        fatherNameFallback: String = "",
        currentStudents: List<Student> = emptyList()
    ): SurveyClassProgressionInfo {
        val prevYear = targetSurveyYear - 1
        var prevClassLabel = ""

        if (!childId.isNullOrBlank()) {
            val prevSnap = db.snapshots
                .filter { it.childId == childId && it.surveyYear < targetSurveyYear && it.classLabel.isNotBlank() }
                .sortedByDescending { it.surveyYear }
                .firstOrNull { it.surveyYear == prevYear }
                ?: db.snapshots
                    .filter { it.childId == childId && it.surveyYear < targetSurveyYear && it.classLabel.isNotBlank() }
                    .maxByOrNull { it.surveyYear }
            if (prevSnap != null) {
                prevClassLabel = prevSnap.classLabel.trim()
            }
        }

        val sortedPastSessions = academicSessions
            .filter { (extractYearInt(it.year) ?: Int.MAX_VALUE) < targetSurveyYear }
            .sortedWith(
                compareByDescending<AcademicYearSession> { (extractYearInt(it.year) ?: 0) == prevYear }
                    .thenByDescending { extractYearInt(it.year) ?: 0 }
            )

        val activeSettingsYear = extractYearInt(settings.year)
        val canUseCurrentRosterAsPrev = activeSettingsYear != null && activeSettingsYear < targetSurveyYear

        if (prevClassLabel.isBlank() && !linkedStudentId.isNullOrBlank()) {
            for (sess in sortedPastSessions) {
                val prevStudent = sess.students.firstOrNull { it.id == linkedStudentId }
                if (prevStudent != null) {
                    val sessSettings = if (sess.settings.school.isNotBlank() || sess.settings.customClasses.isNotEmpty()) {
                        sess.settings
                    } else settings
                    prevClassLabel = ChildSurveyEngine.surveyClassLabelForStudent(prevStudent.cls, sessSettings).trim()
                    if (prevClassLabel.isNotBlank()) break
                }
            }
            if (prevClassLabel.isBlank() && canUseCurrentRosterAsPrev) {
                val curMatch = currentStudents.firstOrNull { it.id == linkedStudentId }
                if (curMatch != null) {
                    prevClassLabel = ChildSurveyEngine.surveyClassLabelForStudent(curMatch.cls, settings).trim()
                }
            }
        }

        if (prevClassLabel.isBlank() && childNameFallback.isNotBlank() && fatherNameFallback.isNotBlank()) {
            val nTok = ChildSurveyEngine.normalizePersonToken(childNameFallback)
            val fTok = ChildSurveyEngine.normalizePersonToken(fatherNameFallback)
            if (nTok.length >= 2 && fTok.length >= 2) {
                val matchedPrevChild = db.children.firstOrNull { c ->
                    c.id != childId &&
                        ChildSurveyEngine.normalizePersonToken(c.name) == nTok &&
                        ChildSurveyEngine.normalizePersonToken(c.fatherName) == fTok
                }
                if (matchedPrevChild != null) {
                    val snap = db.snapshots
                        .filter { it.childId == matchedPrevChild.id && it.surveyYear < targetSurveyYear && it.classLabel.isNotBlank() }
                        .maxByOrNull { it.surveyYear }
                    if (snap != null) prevClassLabel = snap.classLabel.trim()
                }
                if (prevClassLabel.isBlank()) {
                    for (sess in sortedPastSessions) {
                        val sessSettings = if (sess.settings.school.isNotBlank() || sess.settings.customClasses.isNotEmpty()) {
                            sess.settings
                        } else settings
                        val stHit = sess.students.firstOrNull { st ->
                            ChildSurveyEngine.normalizePersonToken(st.name) == nTok &&
                                ChildSurveyEngine.normalizePersonToken(StudentProfileHelper.resolveFatherName(st, sessSettings)) == fTok
                        }
                        if (stHit != null) {
                            prevClassLabel = ChildSurveyEngine.surveyClassLabelForStudent(stHit.cls, sessSettings).trim()
                            if (prevClassLabel.isNotBlank()) break
                        }
                    }
                }
                if (prevClassLabel.isBlank() && canUseCurrentRosterAsPrev) {
                    val stHit = currentStudents.firstOrNull { st ->
                        ChildSurveyEngine.normalizePersonToken(st.name) == nTok &&
                            ChildSurveyEngine.normalizePersonToken(StudentProfileHelper.resolveFatherName(st, settings)) == fTok
                    }
                    if (stHit != null) {
                        prevClassLabel = ChildSurveyEngine.surveyClassLabelForStudent(stHit.cls, settings).trim()
                    }
                }
            }
        }

        if (fallbackPreviousClassLabel.isNotBlank()) {
            val fbClean = fallbackPreviousClassLabel.trim()
            val fbRank = ChildSurveyEngine.normalizeClassRank(fbClean)
            val curPrevRank = prevClassLabel.takeIf { it.isNotBlank() }?.let { ChildSurveyEngine.normalizeClassRank(it) }
            if (prevClassLabel.isBlank() || (fbRank != null && (curPrevRank == null || fbRank >= curPrevRank))) {
                prevClassLabel = fbClean
            }
        }

        val suggestedNext = if (prevClassLabel.isNotBlank()) {
            ChildSurveyEngine.nextYearSuggestedClass(prevClassLabel)
        } else ""

        val cleanOverride = manualOverride.trim().lowercase(Locale.ROOT)
        if (cleanOverride == "promoted") {
            return SurveyClassProgressionInfo(
                status = SurveyClassProgressionStatus.PROMOTED,
                previousClassLabel = prevClassLabel,
                suggestedNextClassLabel = suggestedNext,
                isManualOverride = true
            )
        }
        if (cleanOverride == "same") {
            return SurveyClassProgressionInfo(
                status = SurveyClassProgressionStatus.SAME_CLASS,
                previousClassLabel = prevClassLabel,
                suggestedNextClassLabel = suggestedNext,
                isManualOverride = true
            )
        }

        val prevRank = prevClassLabel.takeIf { it.isNotBlank() }?.let { ChildSurveyEngine.normalizeClassRank(it) }
        val curRank = currentClassLabel.takeIf { it.isNotBlank() }?.let { ChildSurveyEngine.normalizeClassRank(it) }
        val isHoldAfterFive = prevRank == 5 && currentClassLabel.trim().equals("hold", ignoreCase = true)

        val autoStatus = when {
            prevRank != null && isHoldAfterFive -> SurveyClassProgressionStatus.PROMOTED
            prevRank != null && curRank != null && curRank > prevRank -> SurveyClassProgressionStatus.PROMOTED
            prevRank != null && curRank != null && curRank == prevRank -> SurveyClassProgressionStatus.SAME_CLASS
            isRepeaterFlag -> SurveyClassProgressionStatus.SAME_CLASS
            else -> SurveyClassProgressionStatus.NEUTRAL
        }

        return SurveyClassProgressionInfo(
            status = autoStatus,
            previousClassLabel = prevClassLabel,
            suggestedNextClassLabel = suggestedNext,
            isManualOverride = false
        )
    }

    fun findDuplicateChild(
        db: ChildSurveyDatabase,
        targetSurveyYear: Int,
        excludeChildId: String?,
        name: String,
        fatherName: String,
        motherName: String,
        dob: String,
        birthRegNo: String,
        village: String
    ): SurveyDuplicateMatch? {
        val others = db.children.filter { it.id != excludeChildId }
        if (others.isEmpty()) return null

        val yearSnapIds = db.snapshots
            .filter { it.surveyYear == targetSurveyYear }
            .mapTo(HashSet()) { it.childId }

        val brnDigits = fromBn(birthRegNo).filter { it.isDigit() }
        if (brnDigits.length >= 10) {
            val brnHit = others.firstOrNull { c ->
                val cDigits = fromBn(c.birthRegNo).filter { it.isDigit() }
                cDigits.length >= 10 && cDigits == brnDigits
            }
            if (brnHit != null) {
                return SurveyDuplicateMatch(
                    child = brnHit,
                    reasonBn = "একই জন্মনিবন্ধন নম্বর (${bn(brnDigits)})",
                    alreadyInTargetYear = brnHit.id in yearSnapIds
                )
            }
        }

        val nTok = ChildSurveyEngine.normalizePersonToken(name)
        val fTok = ChildSurveyEngine.normalizePersonToken(fatherName)
        if (nTok.length >= 2 && fTok.length >= 2) {
            val mTok = ChildSurveyEngine.normalizePersonToken(motherName)
            val parsedDob = ChildSurveyEngine.parseSurveyDate(dob)
            val vTok = ChildSurveyEngine.normalizePersonToken(village)

            val nfHit = others.firstOrNull { c ->
                val cN = ChildSurveyEngine.normalizePersonToken(c.name)
                val cF = ChildSurveyEngine.normalizePersonToken(c.fatherName)
                if (cN != nTok || cF != fTok) return@firstOrNull false

                val cM = ChildSurveyEngine.normalizePersonToken(c.motherName)
                val cDob = ChildSurveyEngine.parseSurveyDate(c.dob)
                val cV = ChildSurveyEngine.normalizePersonToken(c.village)

                val motherConflict = mTok.isNotEmpty() && cM.isNotEmpty() && mTok != cM
                val dobConflict = parsedDob != null && cDob != null && parsedDob != cDob
                val villageConflict = vTok.isNotEmpty() && cV.isNotEmpty() && vTok != cV
                val extraMatch = (mTok.isNotEmpty() && mTok == cM) || (parsedDob != null && parsedDob == cDob)

                !motherConflict && !dobConflict && (!villageConflict || extraMatch)
            }
            if (nfHit != null) {
                return SurveyDuplicateMatch(
                    child = nfHit,
                    reasonBn = "একই শিশুর নাম ও পিতার নাম",
                    alreadyInTargetYear = nfHit.id in yearSnapIds
                )
            }
        }

        return null
    }

    private fun normalizeVillageKey(raw: String): String =
        raw.trim().replace(Regex("\\s+"), " ").lowercase(Locale.ROOT)

    fun resolveAddressForVillage(
        village: String,
        suggestions: SurveyFieldSuggestions
    ): VillageAddressProfile? {
        val exactKey = normalizeVillageKey(village)
        if (exactKey.isEmpty()) return null
        suggestions.villageAddressProfiles[exactKey]?.let { return it }
        val compactToken = ChildSurveyEngine.normalizePersonToken(village)
        if (compactToken.length < 2) return null
        return suggestions.villageAddressProfiles.values.firstOrNull {
            ChildSurveyEngine.normalizePersonToken(it.village) == compactToken
        }
    }

    fun buildFieldSuggestions(
        db: ChildSurveyDatabase,
        surveyYear: Int,
        currentStudents: List<Student>,
        currentSettings: Settings,
        academicSessions: List<AcademicYearSession>
    ): SurveyFieldSuggestions {
        val villageCounts = linkedMapOf<String, Int>()
        val unionCounts = linkedMapOf<String, Int>()
        val postCounts = linkedMapOf<String, Int>()
        val upazilaCounts = linkedMapOf<String, Int>()
        val districtCounts = linkedMapOf<String, Int>()
        val birthPlaceCounts = linkedMapOf<String, Int>()
        val instCounts = linkedMapOf<String, Int>()
        val dropoutCounts = linkedMapOf<String, Int>()
        val remarkCounts = linkedMapOf<String, Int>()
        val hhHeadCounts = linkedMapOf<String, Int>()

        class VillageAddressVoteAcc(
            val labelCounts: LinkedHashMap<String, Int> = linkedMapOf(),
            val postCounts: LinkedHashMap<String, Int> = linkedMapOf(),
            val unionCounts: LinkedHashMap<String, Int> = linkedMapOf(),
            val upazilaCounts: LinkedHashMap<String, Int> = linkedMapOf(),
            val districtCounts: LinkedHashMap<String, Int> = linkedMapOf()
        )
        val villageVoteMap = linkedMapOf<String, VillageAddressVoteAcc>()

        fun bump(map: MutableMap<String, Int>, raw: String?, weight: Int = 1) {
            val clean = raw?.trim().orEmpty()
            if (clean.isNotEmpty()) {
                map[clean] = (map[clean] ?: 0) + weight
            }
        }

        fun voteVillageAddress(
            villageRaw: String?,
            postRaw: String?,
            unionRaw: String?,
            upazilaRaw: String?,
            districtRaw: String?,
            weight: Int
        ) {
            val cleanVillage = villageRaw?.trim().orEmpty()
            val vKey = normalizeVillageKey(cleanVillage)
            if (vKey.isEmpty()) return
            val hasAnyAddress = !postRaw.isNullOrBlank() ||
                !unionRaw.isNullOrBlank() ||
                !upazilaRaw.isNullOrBlank() ||
                !districtRaw.isNullOrBlank()
            if (!hasAnyAddress) return
            val acc = villageVoteMap.getOrPut(vKey) { VillageAddressVoteAcc() }
            bump(acc.labelCounts, cleanVillage, weight)
            bump(acc.postCounts, postRaw, weight)
            bump(acc.unionCounts, unionRaw, weight)
            bump(acc.upazilaCounts, upazilaRaw, weight)
            bump(acc.districtCounts, districtRaw, weight)
        }

        val cfg = db.configForYear(surveyYear, currentSettings)
        cfg.catchmentVillages.forEach { bump(villageCounts, it, 6) }
        bump(upazilaCounts, cfg.upazilaName, 5)
        bump(districtCounts, cfg.districtName, 5)
        bump(upazilaCounts, DEFAULT_UPAZILA, 2)
        bump(districtCounts, DEFAULT_DISTRICT, 2)
        bump(birthPlaceCounts, cfg.districtName, 3)
        bump(birthPlaceCounts, DEFAULT_DISTRICT, 2)

        db.children.forEach { ch ->
            bump(villageCounts, ch.village, 3)
            bump(unionCounts, ch.union, 3)
            bump(postCounts, ch.post, 3)
            bump(upazilaCounts, ch.upazila, 3)
            bump(districtCounts, ch.district, 3)
            bump(birthPlaceCounts, ch.birthPlace, 3)
            voteVillageAddress(ch.village, ch.post, ch.union, ch.upazila, ch.district, weight = 4)
        }
        db.households.forEach { hh ->
            bump(villageCounts, hh.village, 2)
            bump(unionCounts, hh.union, 2)
            bump(upazilaCounts, hh.upazila, 1)
            bump(districtCounts, hh.district, 1)
            bump(hhHeadCounts, hh.headName, 2)
            voteVillageAddress(hh.village, null, hh.union, hh.upazila, hh.district, weight = 2)
        }
        val ownSchool = cfg.effectiveOwnSchoolName(currentSettings)
        bump(instCounts, ownSchool, 6)
        db.snapshots.forEach { sn ->
            if (sn.institutionName.isNotBlank()) {
                bump(instCounts, sn.institutionName, 3)
            }
            bump(dropoutCounts, sn.dropoutReason, 3)
            bump(remarkCounts, sn.remarks, 3)
        }
        currentStudents.forEach { st ->
            bump(villageCounts, st.village, 2)
            bump(unionCounts, st.union, 2)
            bump(postCounts, st.post, 2)
            bump(upazilaCounts, st.upazila, 1)
            bump(districtCounts, st.district, 1)
            voteVillageAddress(st.village, st.post, st.union, st.upazila, st.district, weight = 3)
        }
        academicSessions.forEach { sess ->
            sess.students.forEach { st ->
                bump(villageCounts, st.village, 1)
                bump(unionCounts, st.union, 1)
                bump(postCounts, st.post, 1)
                bump(upazilaCounts, st.upazila, 1)
                bump(districtCounts, st.district, 1)
                voteVillageAddress(st.village, st.post, st.union, st.upazila, st.district, weight = 1)
            }
        }
        db.formerStudents.forEach { fs ->
            bump(villageCounts, fs.village, 1)
            bump(unionCounts, fs.union, 1)
            bump(postCounts, fs.post, 1)
            bump(upazilaCounts, fs.upazila, 1)
            bump(districtCounts, fs.district, 1)
            bump(birthPlaceCounts, fs.birthPlace, 1)
            voteVillageAddress(fs.village, fs.post, fs.union, fs.upazila, fs.district, weight = 1)
        }

        val defaultDropouts = listOf("বয়স ৬ বছরের কম", "আর্থিক অসচ্ছলতা", "স্থানান্তর", "কাজে যোগদান", "অনাগ্রহ", "অসুস্থতা")
        defaultDropouts.forEach { bump(dropoutCounts, it, 1) }

        val defaultRemarks = listOf("নতুন ভর্তি", "নিয়মিত", "জন্মসনদ জমা দিয়েছে", "স্থানান্তরিত", "উপবৃত্তিভুক্ত", "বয়স কম")
        defaultRemarks.forEach { bump(remarkCounts, it, 1) }

        fun topList(map: Map<String, Int>, limit: Int = 14): List<String> =
            map.entries.sortedByDescending { it.value }.map { it.key }.take(limit)

        fun topSingle(map: Map<String, Int>): String =
            map.entries.maxByOrNull { it.value }?.key.orEmpty()

        val topPosts = topList(postCounts, 14)
        val topUnions = topList(unionCounts, 14)
        val topUpazilas = topList(upazilaCounts, 10)
        val topDistricts = topList(districtCounts, 10)

        val villageProfiles = linkedMapOf<String, VillageAddressProfile>()
        villageVoteMap.forEach { (vKey, acc) ->
            val resolvedPost = topSingle(acc.postCounts)
            val resolvedUnion = topSingle(acc.unionCounts)
            val resolvedUpazila = topSingle(acc.upazilaCounts)
            val resolvedDistrict = topSingle(acc.districtCounts)
            if (resolvedPost.isNotEmpty() || resolvedUnion.isNotEmpty() || resolvedUpazila.isNotEmpty() || resolvedDistrict.isNotEmpty()) {
                villageProfiles[vKey] = VillageAddressProfile(
                    village = topSingle(acc.labelCounts),
                    post = resolvedPost,
                    union = resolvedUnion,
                    upazila = resolvedUpazila,
                    district = resolvedDistrict
                )
            }
        }

        return SurveyFieldSuggestions(
            villages = topList(villageCounts, 18),
            unions = topUnions,
            posts = topPosts,
            upazilas = topUpazilas,
            districts = topDistricts,
            birthPlaces = topList(birthPlaceCounts, 12),
            institutions = topList(instCounts, 16),
            dropoutReasons = topList(dropoutCounts, 14),
            remarks = topList(remarkCounts, 14),
            householdHeads = topList(hhHeadCounts, 14),
            defaultPost = topPosts.firstOrNull().orEmpty(),
            defaultUnion = topUnions.firstOrNull().orEmpty(),
            defaultUpazila = topUpazilas.firstOrNull().orEmpty().ifBlank { DEFAULT_UPAZILA },
            defaultDistrict = topDistricts.firstOrNull().orEmpty().ifBlank { DEFAULT_DISTRICT },
            villageAddressProfiles = villageProfiles
        )
    }

    fun buildAutoFillPlan(
        candidate: SurveyCrossSessionCandidate,
        targetSurveyYear: Int,
        ownSchoolName: String,
        currentClassLabel: String,
        currentRollNo: String,
        currentStatus: SurveyEducationStatus,
        currentInstitutionName: String,
        currentAttendsRegularly: String
    ): SurveyAutoFillPlan {
        val sameYear = candidate.sessionYearInt == targetSurveyYear

        val resolvedStatus: SurveyEducationStatus
        val resolvedInstitution: String
        val resolvedClass: String
        val resolvedRoll: String
        val resolvedAttends: String

        when {
            candidate.sourceKind == SurveyCandidateSourceKind.FORMER_REFERENCE -> {
                // প্রাক্তন তালিকা শুধু সার্চ ও প্রি-ফিলের জন্য — জরিপের শ্রেণি বা Hold অবস্থা জোর করে পরিবর্তন করবে না
                resolvedStatus = currentStatus
                resolvedInstitution = currentInstitutionName
                resolvedClass = currentClassLabel
                resolvedRoll = currentRollNo
                resolvedAttends = currentAttendsRegularly
            }
            candidate.leaverCategory == LeaverCategory.ALUMNI -> {
                val diffYears = (targetSurveyYear - (candidate.sessionYearInt ?: targetSurveyYear)).coerceAtLeast(1)
                resolvedStatus = SurveyEducationStatus.OTHER_SCHOOL
                resolvedInstitution = "" // প্রাক্তন শিক্ষার্থী মাধ্যমিক বা অন্য প্রতিষ্ঠানে অধ্যয়নরত
                resolvedClass = promoteClassByYears(candidate.classLabel, diffYears)
                resolvedRoll = "" // পুরনো রোল অটো-ফিল বাদ
                resolvedAttends = currentAttendsRegularly.ifBlank { "হ্যাঁ" }
            }
            candidate.leaverCategory == LeaverCategory.TRANSFERRED -> {
                val diffYears = ((targetSurveyYear - (candidate.sessionYearInt ?: targetSurveyYear)).coerceAtLeast(0))
                resolvedStatus = SurveyEducationStatus.OTHER_SCHOOL
                resolvedInstitution = "" // নতুন বিদ্যালয় ব্যবহারকারী লিখবেন
                resolvedClass = if (diffYears >= 1) {
                    promoteClassByYears(candidate.classLabel, diffYears)
                } else candidate.classLabel
                resolvedRoll = "" // পুরনো রোল অটো-ফিল বাদ
                resolvedAttends = currentAttendsRegularly
            }
            candidate.sourceKind == SurveyCandidateSourceKind.CURRENT_STUDENT -> {
                // জরিপ ফর্ম পূরণের সময় শিক্ষার্থী যে শ্রেণিতে আছে সেখান থেকে পরবর্তী শ্রেণিতে অটো আপডেট হবে
                val canPromote = candidate.sessionYearInt == null || candidate.sessionYearInt <= targetSurveyYear
                val diffYears = if (canPromote) {
                    (targetSurveyYear - (candidate.sessionYearInt ?: targetSurveyYear)).coerceAtLeast(1)
                } else 0
                val promoted = if (diffYears >= 1 && candidate.classLabel.isNotBlank()) {
                    promoteClassByYears(candidate.classLabel, diffYears)
                } else {
                    candidate.classLabel.ifBlank { currentClassLabel }
                }
                if (promoted.equals("Hold", ignoreCase = true)) {
                    resolvedStatus = SurveyEducationStatus.HOLD_OR_COMPLETED
                    resolvedInstitution = ownSchoolName
                    resolvedClass = "Hold"
                    resolvedRoll = ""
                    resolvedAttends = "প্রযোজ্য নয়"
                } else {
                    resolvedStatus = SurveyEducationStatus.OWN_SCHOOL
                    resolvedInstitution = ownSchoolName
                    resolvedClass = promoted
                    resolvedRoll = "" // পরবর্তী শ্রেণিতে উন্নীত হওয়ায় পূর্বের রোল অটো-ফিল বাদ
                    resolvedAttends = currentAttendsRegularly.ifBlank { "হ্যাঁ" }
                }
            }
            candidate.sourceKind == SurveyCandidateSourceKind.PAST_SESSION_STUDENT -> {
                val diffYears = (targetSurveyYear - (candidate.sessionYearInt ?: (targetSurveyYear - 1))).coerceAtLeast(1)
                val promoted = promoteClassByYears(candidate.classLabel, diffYears)
                if (promoted.equals("Hold", ignoreCase = true)) {
                    resolvedStatus = SurveyEducationStatus.HOLD_OR_COMPLETED
                    resolvedInstitution = ownSchoolName
                    resolvedClass = "Hold"
                    resolvedRoll = ""
                    resolvedAttends = "প্রযোজ্য নয়"
                } else {
                    resolvedStatus = SurveyEducationStatus.OWN_SCHOOL
                    resolvedInstitution = ownSchoolName
                    resolvedClass = if (candidate.classLabel.isNotBlank()) {
                        promoted
                    } else {
                        currentClassLabel.ifBlank { candidate.classLabel }
                    }
                    resolvedRoll = "" // পূর্বের সেশনের রোল বর্তমান বছরে বসানো হয়নি
                    resolvedAttends = currentAttendsRegularly.ifBlank { "হ্যাঁ" }
                }
            }
            else -> {
                // SURVEY_RECORD (same or different year)
                val diffYears = ((targetSurveyYear - (candidate.sessionYearInt ?: targetSurveyYear)).coerceAtLeast(0))
                val baseStatus = candidate.educationStatus ?: if (candidate.classLabel.isNotBlank()) {
                    inferEducationStatus(
                        institutionName = candidate.institutionName,
                        ownSchoolName = ownSchoolName,
                        classLabel = candidate.classLabel,
                        dropoutReason = ""
                    )
                } else {
                    currentStatus
                }
                val promotedClass = if (diffYears >= 1 &&
                    (baseStatus == SurveyEducationStatus.OWN_SCHOOL || baseStatus == SurveyEducationStatus.OTHER_SCHOOL)
                ) {
                    promoteClassByYears(candidate.classLabel, diffYears)
                } else {
                    currentClassLabel.ifBlank { candidate.classLabel }
                }
                resolvedStatus = if (baseStatus == SurveyEducationStatus.OWN_SCHOOL &&
                    promotedClass.equals("Hold", ignoreCase = true) && diffYears >= 1
                ) {
                    SurveyEducationStatus.HOLD_OR_COMPLETED
                } else baseStatus
                resolvedInstitution = when (resolvedStatus) {
                    SurveyEducationStatus.OWN_SCHOOL -> ownSchoolName
                    SurveyEducationStatus.NOT_ENROLLED, SurveyEducationStatus.DROPOUT -> ""
                    else -> candidate.institutionName.ifBlank { currentInstitutionName }
                }
                resolvedClass = when {
                    sameYear -> candidate.classLabel.ifBlank { currentClassLabel }
                    diffYears >= 1 && (resolvedStatus == SurveyEducationStatus.OWN_SCHOOL ||
                        resolvedStatus == SurveyEducationStatus.OTHER_SCHOOL ||
                        resolvedStatus == SurveyEducationStatus.HOLD_OR_COMPLETED) -> promotedClass
                    else -> currentClassLabel.ifBlank { candidate.classLabel }
                }
                resolvedRoll = if (sameYear) candidate.rollNo else currentRollNo // পুরনো জরিপের রোল বাদ
                resolvedAttends = if (resolvedStatus == SurveyEducationStatus.OWN_SCHOOL || resolvedStatus == SurveyEducationStatus.OTHER_SCHOOL) {
                    currentAttendsRegularly.ifBlank { "হ্যাঁ" }
                } else "প্রযোজ্য নয়"
            }
        }

        val resolvedAgeOverride: Int? = if (candidate.dob.isNotBlank()) {
            null // জন্মতারিখ থাকলে এই বছরের কাটঅফ অনুযায়ী বয়স হিসাব হবে
        } else if (candidate.resolvedAgeYears != null) {
            val diff = ((targetSurveyYear - (candidate.sessionYearInt ?: targetSurveyYear)).coerceAtLeast(0))
            (candidate.resolvedAgeYears + diff).takeIf { it in 0..25 }
        } else null

        val isFormerReference = candidate.sourceKind == SurveyCandidateSourceKind.FORMER_REFERENCE

        val sourceLabel = if (isFormerReference) {
            buildList {
                add("প্রাক্তন রেফারেন্স (সার্চ ও প্রি-ফিল)")
                if (candidate.sessionYearLabel.isNotBlank()) add("${bn(candidate.sessionYearLabel)} সাল")
                if (candidate.classLabel.isNotBlank()) add("শেষ শ্রেণি: ${candidate.classLabel}")
            }.joinToString(" • ")
        } else {
            buildList {
                if (candidate.sessionYearLabel.isNotBlank()) add("${bn(candidate.sessionYearLabel)} সেশন")
                if (candidate.classLabel.isNotBlank()) add("${candidate.classLabel} শ্রেণি")
                add(candidate.sourceKind.labelBn)
            }.joinToString(" • ")
        }

        val wasPromotedFromCandidateClass = !isFormerReference &&
            candidate.classLabel.isNotBlank() &&
            resolvedClass.isNotBlank() &&
            !resolvedClass.equals(candidate.classLabel.trim(), ignoreCase = true)

        val excludedNote = when {
            isFormerReference ->
                "শুধু ব্যক্তিগত, অভিভাবক ও ঠিকানার তথ্য প্রি-ফিল হয়েছে; প্রাক্তন তালিকা জরিপে যুক্ত হয় না — শিক্ষা অবস্থা ও শ্রেণি প্রয়োজনমতো বাছুন।"
            wasPromotedFromCandidateClass ->
                "পূর্বের শ্রেণি (${candidate.classLabel.trim()}) থেকে পরবর্তী শ্রেণি ($resolvedClass) অটো আপডেট হয়েছে; পুরনো রোল, মন্তব্য ও এন্ট্রি তারিখ বাদ রাখা হয়েছে।"
            else ->
                "পূর্বের সেশনের রোল, পুরনো মন্তব্য, ঝরে পড়ার কারণ ও এন্ট্রি তারিখ অটো-ফিল করা হয়নি।"
        }

        val resolvedPrevClassLabel = when {
            isFormerReference -> ""
            wasPromotedFromCandidateClass -> candidate.classLabel.trim()
            candidate.previousClassLabel.isNotBlank() -> candidate.previousClassLabel
            !sameYear && candidate.classLabel.isNotBlank() -> candidate.classLabel.trim()
            else -> ""
        }

        return SurveyAutoFillPlan(
            name = candidate.name,
            nameEn = candidate.nameEn,
            fatherName = candidate.fatherName,
            fatherEn = candidate.fatherEn,
            motherName = candidate.motherName,
            motherEn = candidate.motherEn,
            dob = candidate.dob,
            ageYearsOverride = resolvedAgeOverride,
            birthRegNo = candidate.birthRegNo,
            gender = candidate.gender,
            specialNeeds = candidate.specialNeeds,
            religion = candidate.religion.ifBlank { "ইসলাম" },
            village = candidate.village,
            post = candidate.post,
            union = candidate.union,
            upazila = candidate.upazila,
            district = candidate.district,
            birthPlace = candidate.birthPlace,
            mobile = candidate.mobile,
            addressNote = candidate.addressNote,
            linkedStudentId = if (isFormerReference) "" else candidate.linkedStudentId,
            educationStatus = resolvedStatus,
            institutionName = resolvedInstitution,
            classLabel = resolvedClass,
            rollNo = resolvedRoll,
            attendsRegularly = resolvedAttends,
            householdId = candidate.householdId,
            householdNo = candidate.householdNo,
            householdMembers = candidate.householdMembers,
            householdHeadName = candidate.householdHeadName,
            sourceSummaryBn = sourceLabel,
            excludedFieldsNoteBn = excludedNote,
            previousClassLabel = resolvedPrevClassLabel
        )
    }

    fun fromExtractedBirthCert(
        cert: ExtractedBirthCertificate,
        religion: String,
        mobile: String,
        matchedStudentId: String? = null
    ): SurveyBirthCertPrefill {
        val mappedGender = when {
            cert.sex.isNotBlank() -> SurveyGender.fromIdOrLabel(cert.sex)
            else -> SurveyGender.UNKNOWN
        }.let { g ->
            if (g != SurveyGender.UNKNOWN) g
            else {
                val low = cert.sex.trim().lowercase(Locale.ROOT)
                when {
                    low.contains("পুরুষ") || low.contains("ছেলে") || low == "m" || low == "male" -> SurveyGender.BOY
                    low.contains("নারী") || low.contains("মহিলা") || low.contains("মেয়ে") || low.contains("মেয়ে") || low == "f" || low == "female" -> SurveyGender.GIRL
                    else -> SurveyGender.UNKNOWN
                }
            }
        }.let { resolved ->
            if (resolved != SurveyGender.UNKNOWN) resolved
            else inferGenderFromName(
                nameBn = cert.nameBn,
                nameEn = cert.nameEn
            )
        }
        return SurveyBirthCertPrefill(
            name = cert.nameBn.ifBlank { cert.nameEn }.trim(),
            nameEn = cert.nameEn.trim(),
            fatherName = cert.fatherBn.ifBlank { cert.fatherEn }.trim(),
            fatherEn = cert.fatherEn.trim(),
            motherName = cert.motherBn.ifBlank { cert.motherEn }.trim(),
            motherEn = cert.motherEn.trim(),
            dob = cert.dob.trim(),
            birthRegNo = fromBn(cert.birthRegNo).filter { it.isDigit() }.take(17),
            gender = mappedGender,
            village = cert.village.trim(),
            post = cert.post.trim(),
            union = cert.union.trim(),
            upazila = cert.upazila.trim(),
            district = cert.district.trim(),
            birthPlace = cert.birthPlaceBn.ifBlank { cert.birthPlaceEn }.trim(),
            religion = religion.trim().ifBlank { "ইসলাম" },
            mobile = mobile.trim(),
            matchedStudentId = matchedStudentId.orEmpty()
        )
    }

    fun prefillFromStudent(
        student: Student,
        settings: Settings
    ): SurveyBirthCertPrefill {
        val fatherBn = StudentProfileHelper.resolveFatherName(student, settings)
        val motherBn = StudentProfileHelper.resolveMotherName(student, settings)
        val fatherEn = resolveStudentCustomValue(
            student = student,
            settings = settings,
            keywords = listOf("father", "পিতা"),
            englishVariant = true
        )
        val motherEn = resolveStudentCustomValue(
            student = student,
            settings = settings,
            keywords = listOf("mother", "মাতা"),
            englishVariant = true
        )
        val nameEn = resolveStudentCustomValue(
            student = student,
            settings = settings,
            keywords = listOf("name", "নাম", "student"),
            englishVariant = true
        )
        val dob = StudentProfileHelper.resolveDob(student, settings)
        val brn = ChildSurveyEngine.resolveStudentBirthRegNo(student, settings)
        val gender = ChildSurveyEngine.resolveStudentGender(student).let {
            if (it != SurveyGender.UNKNOWN) it else inferGenderFromName(student.name, nameEn)
        }
        val religion = student.religion.trim().ifBlank { "ইসলাম" }
        return SurveyBirthCertPrefill(
            name = student.name.trim(),
            nameEn = nameEn.trim(),
            fatherName = fatherBn.trim(),
            fatherEn = fatherEn.trim(),
            motherName = motherBn.trim(),
            motherEn = motherEn.trim(),
            dob = dob.trim(),
            birthRegNo = fromBn(brn).filter { it.isDigit() }.take(17),
            gender = gender,
            village = student.village.trim(),
            post = student.post.trim(),
            union = student.union.trim(),
            upazila = student.upazila.trim(),
            district = student.district.trim(),
            religion = religion,
            mobile = student.mobile.trim(),
            matchedStudentId = student.id
        )
    }

    fun familyPrefillFromChild(
        child: SurveyChildRecord,
        household: SurveyHousehold? = null
    ): SurveySiblingFamilyPrefill {
        val cleanName = child.name.trim()
        return SurveySiblingFamilyPrefill(
            sourceChildName = cleanName,
            fatherName = child.fatherName.trim(),
            fatherEn = child.fatherEn.trim(),
            motherName = child.motherName.trim(),
            motherEn = child.motherEn.trim(),
            religion = child.religion.trim().ifBlank { "ইসলাম" },
            mobile = child.mobile.ifBlank { household?.mobile.orEmpty() }.trim(),
            village = child.village.ifBlank { household?.village.orEmpty() }.trim(),
            post = child.post.trim(),
            union = child.union.ifBlank { household?.union.orEmpty() }.trim(),
            upazila = child.upazila.ifBlank { household?.upazila.orEmpty() }.trim(),
            district = child.district.ifBlank { household?.district.orEmpty() }.trim(),
            addressNote = child.addressNote.ifBlank { household?.addressNote.orEmpty() }.trim(),
            householdId = household?.id ?: child.householdId,
            householdNo = household?.houseNo.orEmpty().trim(),
            householdMembers = household?.totalFamilyMembers,
            householdHeadName = household?.headName.orEmpty().trim(),
            sourceLabelBn = if (cleanName.isNotEmpty()) {
                "$cleanName-এর পরিবার ও ঠিকানা বসেছে (ভাই/বোন এন্ট্রি)"
            } else {
                "একই পরিবার ও ঠিকানা বসেছে (ভাই/বোন এন্ট্রি)"
            }
        )
    }

    fun familyPrefillFromCandidate(
        candidate: SurveyCrossSessionCandidate
    ): SurveySiblingFamilyPrefill {
        val cleanName = candidate.name.trim()
        return SurveySiblingFamilyPrefill(
            sourceChildName = cleanName,
            fatherName = candidate.fatherName.trim(),
            fatherEn = candidate.fatherEn.trim(),
            motherName = candidate.motherName.trim(),
            motherEn = candidate.motherEn.trim(),
            religion = candidate.religion.trim().ifBlank { "ইসলাম" },
            mobile = candidate.mobile.trim(),
            village = candidate.village.trim(),
            post = candidate.post.trim(),
            union = candidate.union.trim(),
            upazila = candidate.upazila.trim(),
            district = candidate.district.trim(),
            addressNote = candidate.addressNote.trim(),
            householdId = candidate.householdId.trim(),
            householdNo = candidate.householdNo.trim(),
            householdMembers = candidate.householdMembers,
            householdHeadName = candidate.householdHeadName.trim(),
            sourceLabelBn = "$cleanName (${candidate.sourceKind.labelBn}) এর ভাই/বোন — পরিবার ও ঠিকানা বসেছে"
        )
    }

    fun familyPrefillFromHousehold(
        db: ChildSurveyDatabase,
        household: SurveyHousehold
    ): SurveySiblingFamilyPrefill {
        val hhChildren = db.children
            .filter { it.householdId == household.id }
            .sortedByDescending { ch ->
                var score = 0
                if (ch.fatherName.isNotBlank()) score += 2
                if (ch.motherName.isNotBlank()) score += 2
                if (ch.post.isNotBlank()) score += 1
                score
            }
        val sampleChild = hhChildren.firstOrNull()
        val headLabel = household.headName.trim().ifBlank { household.id }
        return SurveySiblingFamilyPrefill(
            sourceChildName = sampleChild?.name.orEmpty().trim(),
            fatherName = sampleChild?.fatherName.orEmpty().trim(),
            fatherEn = sampleChild?.fatherEn.orEmpty().trim(),
            motherName = sampleChild?.motherName.orEmpty().trim(),
            motherEn = sampleChild?.motherEn.orEmpty().trim(),
            religion = sampleChild?.religion?.trim()?.ifBlank { "ইসলাম" } ?: "ইসলাম",
            mobile = household.mobile.ifBlank { sampleChild?.mobile.orEmpty() }.trim(),
            village = household.village.ifBlank { sampleChild?.village.orEmpty() }.trim(),
            post = sampleChild?.post.orEmpty().trim(),
            union = household.union.ifBlank { sampleChild?.union.orEmpty() }.trim(),
            upazila = household.upazila.ifBlank { sampleChild?.upazila.orEmpty() }.trim(),
            district = household.district.ifBlank { sampleChild?.district.orEmpty() }.trim(),
            addressNote = household.addressNote.ifBlank { sampleChild?.addressNote.orEmpty() }.trim(),
            householdId = household.id,
            householdNo = household.houseNo.trim(),
            householdMembers = household.totalFamilyMembers,
            householdHeadName = household.headName.trim(),
            sourceLabelBn = if (sampleChild != null) {
                "খানা ($headLabel) ও ${sampleChild.name}-এর পরিবার থেকে তথ্য বসেছে"
            } else {
                "খানা ($headLabel) থেকে ঠিকানা ও পরিবার বসেছে"
            }
        )
    }

    fun familyPrefillFromFormerStudent(
        former: SurveyFormerStudent,
        db: ChildSurveyDatabase
    ): SurveySiblingFamilyPrefill {
        val matchedHhId = ChildSurveyEngine.findMatchingHouseholdIdForPartialFamily(
            existing = db.households,
            children = db.children,
            fatherName = former.fatherName,
            motherName = former.motherName,
            village = former.village,
            mobile = former.mobile
        )
        val matchedHh = matchedHhId?.let { id -> db.households.firstOrNull { it.id == id } }
        val hhSampleChild = matchedHhId?.let { id ->
            db.children.firstOrNull { it.householdId == id }
        }
        val resolvedVillage = former.village
            .ifBlank { matchedHh?.village.orEmpty() }
            .ifBlank { hhSampleChild?.village.orEmpty() }
            .trim()
        val villageProfile = if (resolvedVillage.isNotBlank()) {
            val sug = buildFieldSuggestions(
                db = db,
                surveyYear = db.activeYear,
                currentStudents = emptyList(),
                currentSettings = DEFAULT_SETTINGS,
                academicSessions = emptyList()
            )
            resolveAddressForVillage(resolvedVillage, sug)
        } else null

        val cleanName = former.name.trim()
        val resolvedFather = former.fatherName
            .ifBlank { hhSampleChild?.fatherName.orEmpty() }
            .ifBlank { matchedHh?.headName.orEmpty() }
            .trim()
        val resolvedMother = former.motherName
            .ifBlank { hhSampleChild?.motherName.orEmpty() }
            .trim()
        return SurveySiblingFamilyPrefill(
            sourceChildName = cleanName,
            fatherName = resolvedFather,
            fatherEn = former.fatherEn.ifBlank { hhSampleChild?.fatherEn.orEmpty() }.trim(),
            motherName = resolvedMother,
            motherEn = former.motherEn.ifBlank { hhSampleChild?.motherEn.orEmpty() }.trim(),
            religion = former.religion.trim().ifBlank { hhSampleChild?.religion.orEmpty() }.ifBlank { "ইসলাম" },
            mobile = former.mobile
                .ifBlank { matchedHh?.mobile.orEmpty() }
                .ifBlank { hhSampleChild?.mobile.orEmpty() }
                .trim(),
            village = resolvedVillage,
            post = former.post
                .ifBlank { hhSampleChild?.post.orEmpty() }
                .ifBlank { villageProfile?.post.orEmpty() }
                .trim(),
            union = former.union
                .ifBlank { matchedHh?.union.orEmpty() }
                .ifBlank { hhSampleChild?.union.orEmpty() }
                .ifBlank { villageProfile?.union.orEmpty() }
                .trim(),
            upazila = former.upazila
                .ifBlank { matchedHh?.upazila.orEmpty() }
                .ifBlank { hhSampleChild?.upazila.orEmpty() }
                .ifBlank { villageProfile?.upazila.orEmpty() }
                .trim(),
            district = former.district
                .ifBlank { matchedHh?.district.orEmpty() }
                .ifBlank { hhSampleChild?.district.orEmpty() }
                .ifBlank { villageProfile?.district.orEmpty() }
                .trim(),
            addressNote = former.addressNote
                .ifBlank { matchedHh?.addressNote.orEmpty() }
                .ifBlank { hhSampleChild?.addressNote.orEmpty() }
                .trim(),
            householdId = matchedHh?.id.orEmpty(),
            householdNo = matchedHh?.houseNo.orEmpty(),
            householdMembers = matchedHh?.totalFamilyMembers,
            householdHeadName = matchedHh?.headName.orEmpty(),
            sourceLabelBn = if (cleanName.isNotEmpty()) {
                "প্রাক্তন শিক্ষার্থী $cleanName-এর প্রাপ্ত তথ্য ও ঠিকানা বসেছে (ভাই/বোন এন্ট্রি)"
            } else {
                "প্রাক্তন শিক্ষার্থীর পরিবার ও ঠিকানা বসেছে (ভাই/বোন এন্ট্রি)"
            }
        )
    }

    data class PriorYearCarryOverPrefill(
        val status: SurveyEducationStatus,
        val institutionName: String,
        val classLabel: String,
        val attendsRegularly: String,
        val previousClassLabel: String = ""
    )

    fun resolvePriorYearPrefillForExistingChild(
        db: ChildSurveyDatabase,
        child: SurveyChildRecord,
        targetSurveyYear: Int,
        ownSchoolName: String,
        academicSessions: List<AcademicYearSession> = emptyList(),
        settings: Settings = DEFAULT_SETTINGS,
        currentStudents: List<Student> = emptyList()
    ): PriorYearCarryOverPrefill? {
        val prevSnap = db.snapshots
            .filter { it.childId == child.id && it.surveyYear < targetSurveyYear }
            .maxByOrNull { it.surveyYear }
        if (prevSnap != null) {
            val diffYears = (targetSurveyYear - prevSnap.surveyYear).coerceAtLeast(1)
            val prevStatus = prevSnap.educationStatus
            val promotedClass = if (
                prevStatus == SurveyEducationStatus.OWN_SCHOOL ||
                prevStatus == SurveyEducationStatus.OTHER_SCHOOL
            ) {
                promoteClassByYears(prevSnap.classLabel, diffYears)
            } else {
                prevSnap.classLabel
            }
            val nextStatus = if (
                prevStatus == SurveyEducationStatus.OWN_SCHOOL &&
                promotedClass.equals("Hold", ignoreCase = true)
            ) {
                SurveyEducationStatus.HOLD_OR_COMPLETED
            } else {
                prevStatus
            }
            val nextInst = when (nextStatus) {
                SurveyEducationStatus.OWN_SCHOOL -> ownSchoolName
                SurveyEducationStatus.NOT_ENROLLED, SurveyEducationStatus.DROPOUT -> ""
                else -> prevSnap.institutionName
            }
            val nextAttends = if (nextStatus == SurveyEducationStatus.OWN_SCHOOL || nextStatus == SurveyEducationStatus.OTHER_SCHOOL) {
                "হ্যাঁ"
            } else {
                "প্রযোজ্য নয়"
            }
            return PriorYearCarryOverPrefill(
                status = nextStatus,
                institutionName = nextInst,
                classLabel = promotedClass,
                attendsRegularly = nextAttends,
                previousClassLabel = prevSnap.classLabel.trim()
            )
        }
        val linkedId = child.linkedStudentId.trim()
        if (linkedId.isNotBlank()) {
            val prevSess = academicSessions
                .filter { (extractYearInt(it.year) ?: 0) < targetSurveyYear }
                .sortedByDescending { extractYearInt(it.year) ?: 0 }
                .firstOrNull { sess -> sess.students.any { it.id == linkedId } }
            val prevStu = prevSess?.students?.firstOrNull { it.id == linkedId }
            if (prevSess != null && prevStu != null) {
                val sessSettings = if (prevSess.settings.school.isNotBlank() || prevSess.settings.customFields.isNotEmpty()) {
                    prevSess.settings
                } else settings
                val prevCls = ChildSurveyEngine.surveyClassLabelForStudent(prevStu.cls, sessSettings)
                val prevYr = extractYearInt(prevSess.year) ?: (targetSurveyYear - 1)
                val promoted = promoteClassByYears(prevCls, (targetSurveyYear - prevYr).coerceAtLeast(1))
                val nextStatus = if (promoted.equals("Hold", ignoreCase = true)) {
                    SurveyEducationStatus.HOLD_OR_COMPLETED
                } else {
                    SurveyEducationStatus.OWN_SCHOOL
                }
                return PriorYearCarryOverPrefill(
                    status = nextStatus,
                    institutionName = ownSchoolName,
                    classLabel = promoted,
                    attendsRegularly = if (nextStatus == SurveyEducationStatus.OWN_SCHOOL) "হ্যাঁ" else "প্রযোজ্য নয়",
                    previousClassLabel = prevCls.trim()
                )
            }
            val curStu = currentStudents.firstOrNull { it.id == linkedId }
            val curSettingsYr = extractYearInt(settings.year)
            if (curStu != null && (curSettingsYr == null || curSettingsYr <= targetSurveyYear)) {
                val curCls = ChildSurveyEngine.surveyClassLabelForStudent(curStu.cls, settings)
                val diffYears = (targetSurveyYear - (curSettingsYr ?: targetSurveyYear)).coerceAtLeast(1)
                val promoted = promoteClassByYears(curCls, diffYears)
                val nextStatus = if (promoted.equals("Hold", ignoreCase = true)) {
                    SurveyEducationStatus.HOLD_OR_COMPLETED
                } else {
                    SurveyEducationStatus.OWN_SCHOOL
                }
                return PriorYearCarryOverPrefill(
                    status = nextStatus,
                    institutionName = ownSchoolName,
                    classLabel = promoted,
                    attendsRegularly = if (nextStatus == SurveyEducationStatus.OWN_SCHOOL) "হ্যাঁ" else "প্রযোজ্য নয়",
                    previousClassLabel = curCls.trim()
                )
            }
        }
        return null
    }

    private val FEMALE_BN_PREFIX_TOKENS = setOf(
        "মোছাঃ", "মোসাঃ", "মোছা", "মোসা", "মোসাম্মৎ", "মোছাম্মৎ", "মোছাম্মত", "মোসাম্মত",
        "মিস", "মিসেস", "শ্রীমতী", "শ্রীমতি", "কুমারী"
    )
    private val MALE_BN_PREFIX_TOKENS = setOf(
        "মোঃ", "মোহাম্মদ", "মুহাম্মদ", "মুহাম্মাদ", "শ্রী", "জনাব", "মাওলানা", "হাফেজ"
    )
    private val FEMALE_EN_PREFIX_TOKENS = setOf(
        "mst", "mosammat", "mosammath", "mosammot", "miss", "ms", "mrs", "srimati", "kumari"
    )
    private val MALE_EN_PREFIX_TOKENS = setOf(
        "md", "mohammad", "muhammad", "mohammed", "muhammed", "mr", "sri", "shri"
    )

    private val FEMALE_BN_NAME_TOKENS = setOf(
        "আক্তার", "আখতার", "খাতুন", "বেগম", "সুলতানা", "পারভীন", "পারভিন",
        "ইয়াসমিন", "নাহার", "রানী", "রানি", "দেবী", "বালা", "সুন্দরী", "কুমারী",
        "ফাতেমা", "ফাতিমা", "খাদিজা", "আয়েশা", "আয়শা", "সুমাইয়া", "নুসরাত",
        "তাসনিম", "তাসনীম", "তানজিলা", "তানজিনা", "সাদিয়া", "মারিয়া",
        "জান্নাত", "জান্নাতুল", "আফরিন", "আফসানা", "ফারজানা", "ফারহানা",
        "শিরিন", "রোকসানা", "মনিরা", "হালিমা", "রাবেয়া", "কুলসুম", "সালমা",
        "নাজমা", "রহিমা", "আমেনা", "জামিলা", "তাবাসসুম", "মেহেরিন", "মেহজাবিন",
        "মালিহা", "রাফিয়া", "সামিয়া", "তানিয়া", "সানজিদা", "মীম", "মিম",
        "রিয়া", "প্রিয়া", "পূজা", "অর্পিতা", "অদিতি", "অনন্যা", "বৃষ্টি",
        "নন্দিনী", "মৌসুমী", "শামীমা", "নাসরিন", "শারমিন", "লিজা", "মিতু",
        "মাহবুবা", "মাহফুজা", "মরিয়ম", "আরিফা", "আসিফা", "সাবিনা", "সাবরিনা",
        "রোকেয়া", "সোহানা", "হুমায়রা", "নাফিসা", "রাইসা", "তাহমিনা", "তাহিয়া",
        "লামিয়া", "জারিন", "মাইশা", "আফিয়া", "ইসরাত", "মিথিলা", "নাদিয়া",
        "উম্মে", "বিবি", "ইলমা", "ফৌজিয়া", "রেহানা", "শাহানা", "কামরুন্নাহার",
        "তাসফিয়া", "আদিবা", "আরিশা", "আনিকা", "সিনথিয়া", "তাসমিয়া"
    )

    private val MALE_BN_NAME_TOKENS = setOf(
        "হোসেন", "হোসাইন", "রহমান", "উদ্দিন", "উদ্দীন", "আহমেদ", "আহমদ",
        "আলী", "আলি", "করিম", "রহিম", "হাসান", "মাহমুদ", "আব্দুল", "আবদুল",
        "আব্দুল্লাহ", "আবদুল্লাহ", "ইব্রাহিম", "ইবরাহীম", "ইউসুফ", "ইসমাঈল", "ইসমাইল",
        "হাবিব", "তারেক", "শরীফ", "শরিফ", "সাঈদ", "সাইদ", "জাহাঙ্গীর", "আলমগীর",
        "কবির", "জাকির", "সাদিক", "সাদিকুর", "আশরাফ", "মোশাররফ", "মোশারফ",
        "রফিক", "রফিকুল", "শফিক", "শফিকুল", "কামরুল", "কামাল", "জামাল",
        "মনির", "মনিরুল", "নজরুল", "আমিরুল", "সাইফুল", "তৌহিদ", "তাওহীদ",
        "আরিফ", "আরিফুল", "শরিফুল", "সাকিব", "রাকিব", "নাহিদ", "রাফি",
        "তানভীর", "তানভির", "সিয়াম", "ফাহিম", "আয়ান", "তাহমিদ", "মাহিদ",
        "রিফাত", "রিয়াদ", "সিফাত", "সাজিদ", "জুনাইদ", "জুনায়েদ", "মুস্তাফিজ",
        "মোস্তফা", "হামজা", "তামীম", "তামিম", "সৌরভ", "সুমন", "শুভ", "অভিজিৎ",
        "অনিরুদ্ধ", "প্রান্ত", "দীপ্ত", "পার্থ", "অমিত", "রাহুল", "আকাশ", "সাগর",
        "নয়ন", "কুমার", "নুরুল", "মাজহারুল", "সাইদুর", "আতিকুর", "আশিকুর",
        "মাহবুবুর", "রবিউল", "আজিজুল", "হামিদুল", "জহিরুল", "তাজুল", "নাজমুল",
        "শামসুল", "খাইরুল", "বদরুল", "জাহিদুল", "মইনুল", "তরিকুল", "সোহেল",
        "ইমরান", "রোহান", "শারাফাত", "মাসুম", "রাসেল", "হৃদয়", "জুবায়ের"
    )

    private val FEMALE_EN_NAME_TOKENS = setOf(
        "akhter", "akter", "akhtar", "khatun", "begum", "sultana", "parvin", "parveen",
        "yasmin", "yeasmin", "nahar", "rani", "devi", "bala", "kumari",
        "fatema", "fatima", "khadija", "khadiza", "ayesha", "aisha", "sumaiya", "sumaya",
        "nusrat", "tasnim", "tanjila", "tanjina", "sadia", "sadiya", "maria", "mariya",
        "jannat", "jannatul", "afrin", "afsana", "farjana", "farhana", "shirin",
        "roksana", "monira", "halima", "rabeya", "kulsum", "salma", "nazma", "rahima",
        "amena", "jamila", "tabassum", "meherin", "mehjabin", "maliha", "rafia", "rafiya",
        "samia", "samiya", "tania", "taniya", "sanjida", "mim", "riya", "priya",
        "puja", "pooja", "arpita", "aditi", "ananya", "bristi", "mousumi", "shamima",
        "nasrin", "sharmin", "liza", "mitu", "mahbuba", "mahfuza", "mariam", "marium",
        "arifa", "asifa", "sabina", "sabrina", "rokeya", "sohana", "humayra", "nafisa",
        "raisa", "tahmina", "tahiya", "lamia", "lamiya", "zarin", "maisha", "afia",
        "israt", "mithila", "nadia", "umme", "bibi", "ilma", "anika", "adiba"
    )

    private val MALE_EN_NAME_TOKENS = setOf(
        "hossain", "hossen", "hosain", "rahman", "rahaman", "uddin", "ahmed", "ahmad",
        "ali", "karim", "rahim", "hasan", "hassan", "mahmud", "abdul", "abdullah",
        "ibrahim", "yusuf", "ismail", "habib", "tarek", "tariq", "sharif", "jahangir",
        "alamgir", "kabir", "zakir", "sadiq", "sadik", "ashraf", "musharraf",
        "rafiq", "rafiqul", "shafiq", "shafiqul", "kamrul", "kamal", "jamal",
        "monir", "monirul", "nazrul", "amirul", "saiful", "touhid", "arif", "ariful",
        "shariful", "sakib", "shakib", "rakib", "nahid", "rafi", "tanvir",
        "siam", "siyam", "fahim", "ayan", "tahmid", "mahid", "rifat", "riyad", "riad",
        "sifat", "sajid", "junaid", "mostafiz", "mustafiz", "mostafa", "hamza", "tamim",
        "sourav", "suman", "sumon", "shuvo", "amit", "rahul", "akash", "sagar",
        "nayon", "nayan", "kumar", "nurul", "atikur", "rabiul", "azizul", "zahidul",
        "nazmul", "shamsul", "khairul", "tarikul", "sohel", "imran", "rohan", "rasel",
        "hridoy", "jubayer"
    )

    fun inferGenderFromName(nameBn: String, nameEn: String = ""): SurveyGender {
        var boyScore = 0
        var girlScore = 0

        val normalizedBn = Normalizer.normalize(nameBn, Normalizer.Form.NFC)
            .replace("\u200B", "")
            .replace("\u200C", "")
            .replace("\u200D", "")
            .replace("\uFEFF", "")
            .trim()
        if (normalizedBn.isNotEmpty()) {
            val rawTokens = normalizedBn
                .split(Regex("[\\s.,()\\-/\"']+"))
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            rawTokens.forEachIndexed { idx, tok ->
                val cleanNoVisarga = tok.replace("ঃ", "").replace(":", "")
                when {
                    tok.startsWith("মোছাঃ") || tok.startsWith("মোসাঃ") ||
                        tok.startsWith("মোছা:") || tok.startsWith("মোসা:") ||
                        tok in FEMALE_BN_PREFIX_TOKENS -> girlScore += 3
                    tok.startsWith("মোঃ") || tok.startsWith("মো:") ||
                        tok in MALE_BN_PREFIX_TOKENS ||
                        (idx == 0 && tok == "মো" && rawTokens.size >= 2) -> boyScore += 3
                }
                val strippedPrefix = cleanNoVisarga
                    .removePrefix("মোছা")
                    .removePrefix("মোসা")
                    .removePrefix("মো")
                val candidateToken = if (strippedPrefix.length >= 2 && cleanNoVisarga != strippedPrefix &&
                    (tok.startsWith("মোছাঃ") || tok.startsWith("মোসাঃ") || tok.startsWith("মোঃ"))
                ) strippedPrefix else cleanNoVisarga

                if (candidateToken in FEMALE_BN_NAME_TOKENS) girlScore += 2
                if (candidateToken in MALE_BN_NAME_TOKENS) boyScore += 2
            }
        }

        val normalizedEn = nameEn.trim().lowercase(Locale.ENGLISH)
        if (normalizedEn.isNotEmpty()) {
            val enTokens = normalizedEn
                .split(Regex("[\\s.,()\\-/\"':]+"))
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            enTokens.forEach { tok ->
                if (tok in FEMALE_EN_PREFIX_TOKENS) girlScore += 3
                if (tok in MALE_EN_PREFIX_TOKENS) boyScore += 3
                if (tok in FEMALE_EN_NAME_TOKENS) girlScore += 2
                if (tok in MALE_EN_NAME_TOKENS) boyScore += 2
            }
        }

        return when {
            girlScore > boyScore -> SurveyGender.GIRL
            boyScore > girlScore -> SurveyGender.BOY
            else -> SurveyGender.UNKNOWN
        }
    }
}
