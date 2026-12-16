package com.kgps.result

import java.text.Normalizer
import java.util.Locale
import kotlin.math.roundToInt

data class SurveyBgCount(
    val boys: Int = 0,
    val girls: Int = 0
) {
    val total: Int get() = boys + girls
    operator fun plus(other: SurveyBgCount) = SurveyBgCount(boys + other.boys, girls + other.girls)
}

data class SurveyTable1AgeRow(
    val ageLabel: String,
    val ageYears: Int,
    val surveyedGeneral: SurveyBgCount = SurveyBgCount(),
    val prePrimary: SurveyBgCount = SurveyBgCount(),
    val cls1: SurveyBgCount = SurveyBgCount(),
    val cls2: SurveyBgCount = SurveyBgCount(),
    val cls3: SurveyBgCount = SurveyBgCount(),
    val cls4: SurveyBgCount = SurveyBgCount(),
    val cls5: SurveyBgCount = SurveyBgCount()
) {
    val total1To5: SurveyBgCount get() = cls1 + cls2 + cls3 + cls4 + cls5
}

data class SurveyTable2AgeRow(
    val ageLabel: String,
    val ageYears: Int,
    val surveyedCwsn: SurveyBgCount = SurveyBgCount(),
    val mildEligible: SurveyBgCount = SurveyBgCount(),
    val severeIneligible: SurveyBgCount = SurveyBgCount(),
    val cls1: SurveyBgCount = SurveyBgCount(),
    val cls2: SurveyBgCount = SurveyBgCount(),
    val cls3: SurveyBgCount = SurveyBgCount(),
    val cls4: SurveyBgCount = SurveyBgCount(),
    val cls5: SurveyBgCount = SurveyBgCount()
) {
    val total1To5: SurveyBgCount get() = cls1 + cls2 + cls3 + cls4 + cls5
}

data class SurveyMovementAgeRow(
    val ageLabel: String,
    val ageYears: Int,
    val surveyed: SurveyBgCount = SurveyBgCount(),
    val ownSchool: SurveyBgCount = SurveyBgCount(),
    val otherSchool: SurveyBgCount = SurveyBgCount(),
    val notEnrolled: SurveyBgCount = SurveyBgCount(),
    val dropoutThisYear: SurveyBgCount = SurveyBgCount(),
    val fromOutsideSurvey: SurveyBgCount = SurveyBgCount()
)

data class SurveyDropoutCohortSummary(
    val enrolled5YearsAgo: SurveyBgCount = SurveyBgCount(),
    val appearedLastYearFinal: SurveyBgCount = SurveyBgCount(),
    val repeaters: SurveyBgCount = SurveyBgCount(),
    val transferred5Years: SurveyBgCount = SurveyBgCount(),
    val droppedOut: SurveyBgCount = SurveyBgCount()
) {
    val dropoutRateBoysPct: Double?
        get() = if (enrolled5YearsAgo.boys > 0) (droppedOut.boys * 100.0) / enrolled5YearsAgo.boys else null
    val dropoutRateGirlsPct: Double?
        get() = if (enrolled5YearsAgo.girls > 0) (droppedOut.girls * 100.0) / enrolled5YearsAgo.girls else null
    val dropoutRateTotalPct: Double?
        get() = if (enrolled5YearsAgo.total > 0) (droppedOut.total * 100.0) / enrolled5YearsAgo.total else null
}

data class SurveyResolvedTables(
    val surveyYear: Int,
    val config: SurveyYearConfig,
    val table1Rows: List<SurveyTable1AgeRow>,
    val table1Total: SurveyTable1AgeRow,
    val table2Rows: List<SurveyTable2AgeRow>,
    val table2Total: SurveyTable2AgeRow,
    val movementRows: List<SurveyMovementAgeRow>,
    val movementTotal: SurveyMovementAgeRow,
    val dropoutSummary: SurveyDropoutCohortSummary
)

enum class SurveyTableDrilldownKind {
    TABLE_1,
    TABLE_2,
    MOVEMENT
}

enum class SurveyTableDrilldownGender {
    BOYS,
    GIRLS,
    TOTAL
}

data class SurveyResolvedItem(
    val child: SurveyChildRecord,
    val snapshot: SurveyYearSnapshot,
    val household: SurveyHousehold?,
    val resolvedAgeYears: Int?,
    val ageBucketLabel: String,
    val matchedStudent: Student? = null
)

data class SurveyRosterSource(
    val students: List<Student>,
    val settings: Settings,
    val sessionYear: Int?,
    val yearDelta: Int
)

data class ProjectedSurveyStudentClass(
    val sourceClassLabel: String,
    val targetClassLabel: String,
    val isGraduatedPrimary: Boolean,
    val isRepeaterPreserved: Boolean = false
)

data class SurveyStudentMatchSuggestion(
    val child: SurveyChildRecord,
    val snapshot: SurveyYearSnapshot?,
    val student: Student,
    val studentAgeYears: Int?,
    val studentClassLabel: String,
    val matchReasonBn: String,
    val hasClassChange: Boolean,
    val hasAgeChange: Boolean,
    val isAlreadyOwnSchoolLinked: Boolean,
    val currentSurveyAgeYears: Int? = null,
    val sourceSessionYear: Int? = null,
    val yearDelta: Int = 0,
    val sourceStudentClassLabel: String = studentClassLabel,
    val isPrimaryGraduatedInSurveyYear: Boolean = false,
    val isRepeaterInSurveyYear: Boolean = false,
    val hasRepeaterChange: Boolean = false,
    val isArchivedAlumniMatch: Boolean = false,
    val terminalClassRank: Int = 5
) {
    val isStatusAlignedInSurvey: Boolean
        get() = if (isPrimaryGraduatedInSurveyYear) {
            child.linkedStudentId == student.id &&
                (snapshot?.educationStatus == SurveyEducationStatus.OTHER_SCHOOL ||
                    snapshot?.educationStatus == SurveyEducationStatus.HOLD_OR_COMPLETED)
        } else {
            isAlreadyOwnSchoolLinked
        }

    val needsUpdate: Boolean
        get() = hasClassChange || hasAgeChange || hasRepeaterChange || !isStatusAlignedInSurvey
}

data class SurveyInstitutionGroup(
    val institutionName: String,
    val isOwnSchool: Boolean,
    val status: SurveyEducationStatus,
    val items: List<SurveyResolvedItem>,
    val boys: Int,
    val girls: Int,
    val other: Int
)

data class SurveyHouseholdSummary(
    val household: SurveyHousehold,
    val items: List<SurveyResolvedItem>,
    val ownSchoolCount: Int,
    val otherSchoolCount: Int,
    val notEnrolledCount: Int,
    val dropoutCount: Int,
    val serialNumber: Int = 0,
    val serialLabel: String = ""
)

data class SurveyAuditReport(
    val missingDobCount: Int,
    val unknownGenderCount: Int,
    val age6PlusNotEnrolledCount: Int,
    val ownSchoolMissingClassCount: Int,
    val unlinkedCount: Int
)

data class SurveyRolloverResult(
    val updatedDb: ChildSurveyDatabase,
    val carriedCount: Int,
    val skippedExistingCount: Int,
    val movedToFormerCount: Int = 0
)

data class SurveyAgeWiseReportRow(
    val ageLabel: String,
    val ageYears: Int,
    val ownSchool: SurveyBgCount = SurveyBgCount(),
    val otherGovtPrimary: SurveyBgCount = SurveyBgCount(),
    val kindergarten: SurveyBgCount = SurveyBgCount(),
    val madrasa: SurveyBgCount = SurveyBgCount(),
    val ngo: SurveyBgCount = SurveyBgCount(),
    val secondaryHigh: SurveyBgCount = SurveyBgCount(),
    val otherInstitution: SurveyBgCount = SurveyBgCount(),
    val notEnrolled: SurveyBgCount = SurveyBgCount(),
    val dropout: SurveyBgCount = SurveyBgCount(),
    val specialNeeds: SurveyBgCount = SurveyBgCount()
) {
    val outOfSchool: SurveyBgCount
        get() = notEnrolled + dropout

    val rowTotal: SurveyBgCount
        get() = ownSchool + otherGovtPrimary + kindergarten + madrasa + ngo +
            secondaryHigh + otherInstitution + notEnrolled + dropout

    fun countForBucket(bucket: SurveyAgeReportAtomicBucket): SurveyBgCount = when (bucket) {
        SurveyAgeReportAtomicBucket.OWN_SCHOOL -> ownSchool
        SurveyAgeReportAtomicBucket.OTHER_GOVT_PRIMARY -> otherGovtPrimary
        SurveyAgeReportAtomicBucket.KINDERGARTEN -> kindergarten
        SurveyAgeReportAtomicBucket.MADRASA -> madrasa
        SurveyAgeReportAtomicBucket.NGO -> ngo
        SurveyAgeReportAtomicBucket.SECONDARY_HIGH -> secondaryHigh
        SurveyAgeReportAtomicBucket.OTHER_INSTITUTION -> otherInstitution
        SurveyAgeReportAtomicBucket.NOT_ENROLLED -> notEnrolled
        SurveyAgeReportAtomicBucket.DROPOUT -> dropout
    }

    fun resolveColumnValues(columns: List<SurveyAgeReportColumnSpec>): List<SurveyBgCount> {
        val covered = columns
            .filter { it.kind == SurveyAgeReportColumnKind.PARTITION }
            .flatMapTo(HashSet()) { it.buckets }
        val uncoveredBuckets = SurveyAgeReportAtomicBucket.entries.filter { it !in covered }
        return columns.map { col ->
            when (col.kind) {
                SurveyAgeReportColumnKind.TOTAL_SURVEYED -> rowTotal
                SurveyAgeReportColumnKind.PARTITION -> col.buckets.fold(SurveyBgCount()) { acc, b ->
                    acc + countForBucket(b)
                }
                SurveyAgeReportColumnKind.FALLBACK_OTHER -> uncoveredBuckets.fold(SurveyBgCount()) { acc, b ->
                    acc + countForBucket(b)
                }
                SurveyAgeReportColumnKind.SPECIAL_NEEDS -> specialNeeds
            }
        }
    }
}

data class SurveyExternalInstitutionStat(
    val institutionName: String,
    val resolvedCategory: SurveyExternalInstitutionCategory,
    val autoDetectedCategory: SurveyExternalInstitutionCategory,
    val isManualOverride: Boolean,
    val count: SurveyBgCount
)

data class SurveyAgeWiseReport(
    val surveyYear: Int,
    val config: SurveyYearConfig,
    val villageFilter: String = "",
    val catchmentOnly: Boolean = false,
    val outsideCatchmentCount: Int = 0,
    val totalHouseholds: Int,
    val totalChildren: Int,
    val totalBoys: Int,
    val totalGirls: Int,
    val dropoutTotal: Int,
    val dropoutBoys: Int,
    val dropoutGirls: Int,
    val rows: List<SurveyAgeWiseReportRow>,
    val totalRow: SurveyAgeWiseReportRow,
    val externalInstitutionStats: List<SurveyExternalInstitutionStat>
)

data class SurveyFormerCurrentMatch(
    val sourceLabelBn: String,
    val matchedName: String,
    val reasonBn: String
)

object ChildSurveyEngine {

    fun todayEntryDateStr(): String =
        StudentProfileHelper.todayLocalDate().toAsciiDdMmYyyy()

    fun resolveSnapshotEntryDate(snapshot: SurveyYearSnapshot): String {
        val raw = snapshot.entryDate.trim()
        if (raw.isNotEmpty()) {
            return parseSurveyDate(raw)?.toAsciiDdMmYyyy() ?: raw
        }
        return if (snapshot.updatedAtMs > 0L) {
            StudentProfileHelper.todayLocalDate(snapshot.updatedAtMs).toAsciiDdMmYyyy()
        } else {
            ""
        }
    }

    fun distinctEntryDates(items: List<SurveyResolvedItem>): List<String> {
        return items.mapNotNull { item ->
            val d = resolveSnapshotEntryDate(item.snapshot).trim()
            if (d.isEmpty()) null else Pair(d, parseSurveyDate(d))
        }
            .distinctBy { it.first }
            .sortedByDescending { it.second }
            .map { it.first }
    }

    private val MONTH_ABBR_MAP = mapOf(
        "jan" to 1, "feb" to 2, "mar" to 3, "apr" to 4,
        "may" to 5, "jun" to 6, "jul" to 7, "aug" to 8,
        "sep" to 9, "sept" to 9, "oct" to 10, "nov" to 11, "dec" to 12
    )

    fun parseSurveyDate(raw: String, preferMonthFirst: Boolean = false): SimpleCalendarDate? {
        val ascii = fromBn(raw).trim()
        if (ascii.isEmpty()) return null

        // Handle dd-MMM-yyyy e.g. 31-Dec-2025
        val alphaParts = ascii.split('/', '-', '.', ' ').map { it.trim() }.filter { it.isNotEmpty() }
        if (alphaParts.size == 3) {
            val midMonth = MONTH_ABBR_MAP[alphaParts[1].lowercase(Locale.ROOT)]
            if (midMonth != null) {
                val d = alphaParts[0].toIntOrNull()
                val y = alphaParts[2].toIntOrNull()
                if (d != null && y != null && y in 1950..2100 && d in 1..31) {
                    return SimpleCalendarDate(year = y, month = midMonth, day = d)
                }
            }
        }

        val parts = ascii.split('/', '-', '.').map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.size != 3) return null
        val p0 = parts[0].toIntOrNull() ?: return null
        val p1 = parts[1].toIntOrNull() ?: return null
        val p2 = parts[2].toIntOrNull() ?: return null

        val (day, month, year) = when {
            parts[0].length == 4 -> Triple(p2, p1, p0) // yyyy-MM-dd
            parts[2].length == 4 -> {
                when {
                    p1 > 12 && p0 in 1..12 -> Triple(p1, p0, p2) // M/d/yyyy
                    p0 > 12 && p1 in 1..12 -> Triple(p0, p1, p2) // d/M/yyyy
                    preferMonthFirst -> Triple(p1, p0, p2)
                    else -> Triple(p0, p1, p2)
                }
            }
            else -> return null
        }

        if (year !in 1950..2100 || month !in 1..12 || day !in 1..31) return null
        return SimpleCalendarDate(year = year, month = month, day = day)
    }

    fun resolveAgeYears(
        child: SurveyChildRecord,
        snapshot: SurveyYearSnapshot?,
        cutoffDateRaw: String,
        surveyYear: Int
    ): Int? {
        val cutoff = parseSurveyDate(cutoffDateRaw) ?: SimpleCalendarDate(surveyYear, 1, 1)
        val dobDate = parseSurveyDate(child.dob)
        if (dobDate != null) {
            val info = StudentProfileHelper.calculateStudentAge(dobDate.toAsciiDdMmYyyy(), cutoff)
            if (info != null) return info.years
        }
        return snapshot?.ageYearsOverride
    }

    fun ageBucketLabel(ageYears: Int?): String = when {
        ageYears == null -> "বয়স নেই"
        ageYears < 0 -> "বয়স নেই"
        ageYears <= 3 -> "${bn(ageYears.toString())} বছর (০–৩+)"
        ageYears in 4..15 -> "${bn(ageYears.toString())}+"
        else -> "${bn("15")}+"
    }

    fun normalizeClassRank(rawClass: String): Int? {
        val c = fromBn(rawClass).trim().lowercase(Locale.ROOT)
        if (c.isEmpty()) return null
        if (c.contains("প্রাক") || c.contains("শিশু") || c.contains("pre") || c == "0") return 0
        val leadingNum = Regex("^(\\d+)").find(c)?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (leadingNum != null && leadingNum in 1..12) return leadingNum
        return when {
            c.contains("প্রথম") || c.contains("1st") -> 1
            c.contains("দ্বিত") || c.contains("2nd") -> 2
            c.contains("তৃত") || c.contains("3rd") -> 3
            c.contains("চতু") || c.contains("4th") -> 4
            c.contains("পঞ্চ") || c.contains("5th") -> 5
            c.contains("ষষ্ঠ") || c.contains("6th") -> 6
            c.contains("সপ্ত") || c.contains("7th") -> 7
            c.contains("অষ্ট") || c.contains("8th") -> 8
            c.contains("নবম") || c.contains("9th") -> 9
            c.contains("দশম") || c.contains("10th") -> 10
            else -> null
        }
    }

    fun surveyClassLabelForStudent(studentCls: Int, settings: Settings): String = when (studentCls) {
        1 -> "১ম"
        2 -> "২য়"
        3 -> "৩য়"
        4 -> "৪র্থ"
        5 -> "৫ম"
        prePrimaryClassIdFor(settings.customClasses), 0 -> "প্রাক-প্রাথমিক"
        else -> classNameBn(studentCls, settings)
    }

    fun nextYearSuggestedClass(currentClassLabel: String): String {
        return when (normalizeClassRank(currentClassLabel)) {
            0 -> "১ম"
            1 -> "২য়"
            2 -> "৩য়"
            3 -> "৪র্থ"
            4 -> "৫ম"
            5 -> "৬ষ্ঠ"
            in 6..9 -> {
                val next = normalizeClassRank(currentClassLabel)!! + 1
                "${bn(next.toString())}ম"
            }
            else -> currentClassLabel
        }
    }

    private fun extractSessionYearInt(rawYear: String?): Int? {
        val canonical = AcademicYearEngine.canonicalYearKey(rawYear)
        val match = Regex("(19\\d{2}|20\\d{2}|2100)").find(canonical)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull()?.takeIf { it in 1990..2100 }
    }

    private fun stepDownClassLabel(currentClassLabel: String, steps: Int): String {
        var rank = normalizeClassRank(currentClassLabel) ?: return currentClassLabel
        if (steps <= 0) return currentClassLabel
        rank = (rank - steps).coerceAtLeast(0)
        return when (rank) {
            0 -> "প্রাক-প্রাথমিক"
            1 -> "১ম"
            2 -> "২য়"
            3 -> "৩য়"
            4 -> "৪র্থ"
            5 -> "৫ম"
            6 -> "৬ষ্ঠ"
            else -> "${bn(rank.toString())}ম"
        }
    }

    fun resolveRosterSourceForSurveyYear(
        surveyYear: Int,
        currentStudents: List<Student>,
        currentSettings: Settings,
        academicSessions: List<AcademicYearSession> = emptyList()
    ): SurveyRosterSource {
        val currentYear = extractSessionYearInt(currentSettings.year)
        val exactSession = academicSessions.firstOrNull {
            extractSessionYearInt(it.year) == surveyYear && it.students.isNotEmpty()
        }

        if (currentYear == surveyYear && (currentStudents.isNotEmpty() || exactSession == null)) {
            return SurveyRosterSource(
                students = currentStudents,
                settings = currentSettings,
                sessionYear = currentYear,
                yearDelta = 0
            )
        }

        if (exactSession != null) {
            val effSettings = if (
                exactSession.settings.school.isNotBlank() ||
                exactSession.settings.customClasses.isNotEmpty()
            ) {
                exactSession.settings
            } else {
                currentSettings
            }
            return SurveyRosterSource(
                students = exactSession.students,
                settings = effSettings,
                sessionYear = surveyYear,
                yearDelta = 0
            )
        }

        if (currentYear != null && surveyYear > currentYear && currentStudents.isNotEmpty()) {
            return SurveyRosterSource(
                students = currentStudents,
                settings = currentSettings,
                sessionYear = currentYear,
                yearDelta = surveyYear - currentYear
            )
        }

        val closestPastSession = academicSessions
            .mapNotNull { sess ->
                val y = extractSessionYearInt(sess.year) ?: return@mapNotNull null
                if (y <= surveyYear && sess.students.isNotEmpty()) y to sess else null
            }
            .maxByOrNull { it.first }

        if (closestPastSession != null && (currentYear == null || surveyYear < currentYear || currentStudents.isEmpty())) {
            val (sessYear, sess) = closestPastSession
            val effSettings = if (
                sess.settings.school.isNotBlank() ||
                sess.settings.customClasses.isNotEmpty()
            ) {
                sess.settings
            } else {
                currentSettings
            }
            return SurveyRosterSource(
                students = sess.students,
                settings = effSettings,
                sessionYear = sessYear,
                yearDelta = surveyYear - sessYear
            )
        }

        return SurveyRosterSource(
            students = currentStudents,
            settings = currentSettings,
            sessionYear = currentYear,
            yearDelta = if (currentYear != null) surveyYear - currentYear else 0
        )
    }

    fun projectStudentForSurveyYear(
        student: Student,
        settings: Settings,
        yearDelta: Int,
        existingSnapshot: SurveyYearSnapshot? = null,
        highestOwnClassRank: Int = 5
    ): ProjectedSurveyStudentClass {
        val maxOwnRank = highestOwnClassRank.coerceIn(1, 10)
        val sourceLabel = surveyClassLabelForStudent(student.cls, settings)
        val baseRank = normalizeClassRank(sourceLabel)
        if (yearDelta == 0) {
            return ProjectedSurveyStudentClass(
                sourceClassLabel = sourceLabel,
                targetClassLabel = sourceLabel,
                isGraduatedPrimary = false
            )
        }

        if (yearDelta > 0) {
            val isSameOverride = existingSnapshot != null &&
                (existingSnapshot.isRepeater || existingSnapshot.classProgressionOverride.equals("same", ignoreCase = true)) &&
                baseRank != null &&
                normalizeClassRank(existingSnapshot.classLabel) == baseRank
            if (isSameOverride) {
                return ProjectedSurveyStudentClass(
                    sourceClassLabel = sourceLabel,
                    targetClassLabel = sourceLabel,
                    isGraduatedPrimary = false,
                    isRepeaterPreserved = true
                )
            }

            var targetLabel = sourceLabel
            repeat(yearDelta.coerceAtMost(10)) {
                val next = nextYearSuggestedClass(targetLabel)
                if (next == targetLabel) return@repeat
                targetLabel = next
            }
            val targetRank = normalizeClassRank(targetLabel)
            val schoolTeachesTarget = targetRank != null && (
                targetRank in 0..maxOwnRank ||
                    settings.customClasses.any { normalizeClassRank(it.nameBn) == targetRank }
                )
            val isGraduated = baseRank != null &&
                baseRank <= maxOwnRank &&
                targetRank != null &&
                targetRank > maxOwnRank &&
                !schoolTeachesTarget
            return ProjectedSurveyStudentClass(
                sourceClassLabel = sourceLabel,
                targetClassLabel = targetLabel,
                isGraduatedPrimary = isGraduated
            )
        }

        // Negative delta: looking at a past survey year from a newer roster
        if (yearDelta == -1) {
            val prevCls = student.x[X_KEY_PROMO_PREV_CLS]?.toIntOrNull()
            if (prevCls != null && prevCls in 0..20) {
                return ProjectedSurveyStudentClass(
                    sourceClassLabel = sourceLabel,
                    targetClassLabel = surveyClassLabelForStudent(prevCls, settings),
                    isGraduatedPrimary = false
                )
            }
        }
        val steppedBack = stepDownClassLabel(sourceLabel, (-yearDelta).coerceAtMost(10))
        return ProjectedSurveyStudentClass(
            sourceClassLabel = sourceLabel,
            targetClassLabel = steppedBack,
            isGraduatedPrimary = false
        )
    }

    private val REGEX_ZERO_WIDTH = Regex("[\u200B-\u200D\uFEFF]")
    private val REGEX_ATTACHED_HONORIFIC = Regex("(^|[\\s.,:;\\-/()_\"'’‘]+)(মোছাঃ|মোহাঃ|মোঃ|ডাঃ)")
    private val REGEX_NON_WORD_SPACE = Regex("[^\\p{L}\\p{M}\\p{N}]+")
    private val REGEX_MULTI_SPACE = Regex("\\s+")
    private val REGEX_NON_WORD_CHAR = Regex("[^\\p{L}\\p{M}\\p{N}]")

    private val HONORIFIC_TOKENS = setOf(
        "মো", "মোঃ", "মোহা", "মোহাঃ", "মোছা", "মোছাঃ", "মোছাম্মৎ", "মোছাম্মত", "মোছামৎ", "মোসাম্মৎ", "মোসাম্মত",
        "মোহাম্মদ", "মোহাম্মাদ", "মোহম্মদ", "মুহাম্মদ", "মুহম্মদ",
        "মিসেস", "মিস", "জনাব", "শ্রী", "শ্রীমতী", "শ্রীমতি",
        "মৃত", "মরহুম", "হাজী", "হাজি", "আলহাজ্ব", "আলহাজ", "ডা", "ডাঃ",
        "md", "mohammad", "mohammed", "muhammad", "mst", "mosammat", "mr", "mrs", "ms", "dr", "late", "haji", "alhaj"
    )

    private val SHORT_TITLE_TOKENS = setOf(
        "মো", "মোঃ", "মোহা", "মোহাঃ", "মোছা", "মোছাঃ", "ডা", "ডাঃ",
        "md", "mst", "mr", "mrs", "ms", "dr"
    )

    fun normalizePersonToken(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val isAsciiOnly = trimmed.all { it.code < 128 }
        val normalized = if (isAsciiOnly) trimmed else Normalizer.normalize(trimmed, Normalizer.Form.NFC)
        val nfc = REGEX_ZERO_WIDTH.replace(normalized, "").lowercase(Locale.ROOT)
        if (nfc.isEmpty()) return ""
        // Handle attached honorifics with visarga before splitting (e.g. "মোঃরহিম", "মোছাঃসালমা")
        val separated = REGEX_NON_WORD_SPACE.replace(
            REGEX_ATTACHED_HONORIFIC.replace(nfc, " "),
            " "
        )
        val tokens = REGEX_MULTI_SPACE.split(separated.trim())
            .asSequence()
            .map { REGEX_NON_WORD_CHAR.replace(it, "") }
            .filter { it.isNotEmpty() }
            .toList()
        if (tokens.isEmpty()) return ""
        val coreTokens = tokens.filterNot { it in HONORIFIC_TOKENS }
        if (coreTokens.isNotEmpty()) {
            return coreTokens.joinToString("")
        }
        return tokens.filterNot { it in SHORT_TITLE_TOKENS }.joinToString("")
    }

    fun resolveStudentBirthRegNo(student: Student, settings: Settings): String {
        val brnCustomKey = settings.customFields.firstOrNull { cf ->
            val low = "${cf.label} ${cf.key}".lowercase(Locale.ROOT)
            low.contains("নিবন্ধন") || low.contains("brn") || low.contains("registration")
        }?.key
        if (brnCustomKey != null) {
            val v = student.x[brnCustomKey]?.trim().orEmpty()
            if (v.isNotEmpty()) return v
        }
        return student.x.entries.firstOrNull { (k, v) ->
            val low = k.lowercase(Locale.ROOT)
            v.isNotBlank() && (low.contains("নিবন্ধন") || low.contains("brn") || low.contains("registration"))
        }?.value?.trim().orEmpty()
    }

    fun resolveStudentGender(student: Student): SurveyGender {
        val raw = listOf(
            student.x["GENDER"],
            student.x["SEX"],
            student.x["gender"],
            student.x["sex"],
            student.x["লিঙ্গ"]
        ).firstOrNull { !it.isNullOrBlank() }
        return if (raw != null) {
            SurveyGender.fromIdOrLabel(raw)
        } else if (MonthlyReturnPlanner.isStudentGirl(student)) {
            SurveyGender.GIRL
        } else {
            ChildSurveySmartAssist.inferGenderFromName(student.name)
        }
    }

    fun resolveStudentSpecialNeeds(student: Student): SurveySpecialNeedsType {
        return if (student.isSpecialNeeds) SurveySpecialNeedsType.MILD_ELIGIBLE else SurveySpecialNeedsType.NONE
    }

    fun resolveItemsForYear(
        db: ChildSurveyDatabase,
        year: Int,
        students: List<Student>,
        settings: Settings
    ): List<SurveyResolvedItem> {
        val cfg = db.configForYear(year, settings)
        val hhById = db.households.associateBy { it.id }
        val stuById = students.associateBy { it.id }
        val snapByChildId = db.snapshots
            .filter { it.surveyYear == year }
            .associateBy { it.childId }

        return db.children.mapNotNull { child ->
            val snap = snapByChildId[child.id] ?: return@mapNotNull null
            val age = resolveAgeYears(child, snap, cfg.ageCutoffDate, year)
            val linked = child.linkedStudentId.takeIf { it.isNotBlank() }?.let { stuById[it] }
            SurveyResolvedItem(
                child = child,
                snapshot = snap,
                household = child.householdId.takeIf { it.isNotBlank() }?.let { hhById[it] },
                resolvedAgeYears = age,
                ageBucketLabel = ageBucketLabel(age),
                matchedStudent = linked
            )
        }
    }

    fun findStudentMatches(
        db: ChildSurveyDatabase,
        surveyYear: Int,
        students: List<Student>,
        settings: Settings,
        academicSessions: List<AcademicYearSession> = emptyList()
    ): List<SurveyStudentMatchSuggestion> {
        if (db.children.isEmpty()) return emptyList()
        val rosterSource = resolveRosterSourceForSurveyYear(
            surveyYear = surveyYear,
            currentStudents = students,
            currentSettings = settings,
            academicSessions = academicSessions
        )
        val rosterStudents = rosterSource.students
        val rosterSettings = rosterSource.settings
        val cfg = db.configForYear(surveyYear, rosterSettings)
        val highestOwnRank = cfg.ownSchoolLevel.maxClassRank
        val cutoff = parseSurveyDate(cfg.ageCutoffDate) ?: SimpleCalendarDate(surveyYear, 1, 1)
        val snapByChildId = db.snapshots.filter { it.surveyYear == surveyYear }.associateBy { it.childId }
        val prevOwnSnapByChildId = db.snapshots
            .asSequence()
            .filter { it.surveyYear < surveyYear }
            .groupBy { it.childId }
            .mapValues { (_, list) -> list.maxByOrNull { it.surveyYear } }
        val stuById = rosterStudents.associateBy { it.id }

        val stuByBrn = mutableMapOf<String, Student>()
        val stuByNameFather = mutableMapOf<String, MutableList<Student>>()
        val stuByNameOnly = mutableMapOf<String, MutableList<Student>>()

        rosterStudents.forEach { st ->
            val brn = fromBn(resolveStudentBirthRegNo(st, rosterSettings)).filter { it.isDigit() }
            if (brn.length >= 10) stuByBrn[brn] = st
            val nTok = normalizePersonToken(st.name)
            val fTok = normalizePersonToken(StudentProfileHelper.resolveFatherName(st, rosterSettings))
            if (nTok.isNotEmpty() && fTok.isNotEmpty()) {
                stuByNameFather.getOrPut("$nTok|$fTok") { mutableListOf() }.add(st)
            }
            if (nTok.isNotEmpty()) {
                stuByNameOnly.getOrPut(nTok) { mutableListOf() }.add(st)
            }
        }

        data class ArchivedAlumniCandidate(
            val student: Student,
            val settings: Settings,
            val sourceCls: Int,
            val exitYearInt: Int
        )

        val alumniById = linkedMapOf<String, ArchivedAlumniCandidate>()
        academicSessions.forEach { sess ->
            val sessSettings = if (
                sess.settings.school.isNotBlank() ||
                sess.settings.customClasses.isNotEmpty() ||
                sess.settings.customFields.isNotEmpty()
            ) {
                sess.settings
            } else {
                rosterSettings
            }
            val sessYearInt = extractSessionYearInt(sess.year)
            sess.archivedLeavers.forEach { leaver ->
                val exitYr = extractSessionYearInt(leaver.exitYear) ?: sessYearInt ?: return@forEach
                if (exitYr >= surveyYear) return@forEach
                val isAlumniOrTerminal = leaver.category == LeaverCategory.ALUMNI || leaver.sourceCls >= highestOwnRank
                if (!isAlumniOrTerminal) return@forEach
                val st = leaver.student
                if (st.id in stuById) return@forEach
                val existing = alumniById[st.id]
                if (existing == null || exitYr > existing.exitYearInt) {
                    alumniById[st.id] = ArchivedAlumniCandidate(
                        student = st.copy(cls = leaver.sourceCls),
                        settings = sessSettings,
                        sourceCls = leaver.sourceCls,
                        exitYearInt = exitYr
                    )
                }
            }
        }

        if (rosterStudents.isEmpty() && alumniById.isEmpty()) return emptyList()

        val alumniByBrn = mutableMapOf<String, ArchivedAlumniCandidate>()
        val alumniByNameFather = mutableMapOf<String, MutableList<ArchivedAlumniCandidate>>()
        val alumniByNameOnly = mutableMapOf<String, MutableList<ArchivedAlumniCandidate>>()
        alumniById.values.forEach { cand ->
            val brn = fromBn(resolveStudentBirthRegNo(cand.student, cand.settings)).filter { it.isDigit() }
            if (brn.length >= 10) alumniByBrn[brn] = cand
            val nTok = normalizePersonToken(cand.student.name)
            val fTok = normalizePersonToken(StudentProfileHelper.resolveFatherName(cand.student, cand.settings))
            if (nTok.isNotEmpty() && fTok.isNotEmpty()) {
                alumniByNameFather.getOrPut("$nTok|$fTok") { mutableListOf() }.add(cand)
            }
            if (nTok.isNotEmpty()) {
                alumniByNameOnly.getOrPut(nTok) { mutableListOf() }.add(cand)
            }
        }

        val formerSourceChildIds = db.formerStudents.mapNotNullTo(HashSet()) {
            it.sourceChildId.takeIf { id -> id.isNotBlank() }
        }
        val formerLinkedIds = db.formerStudents.mapNotNullTo(HashSet()) {
            it.linkedStudentId.takeIf { id -> id.isNotBlank() }
        }

        val suggestions = mutableListOf<SurveyStudentMatchSuggestion>()
        db.children.forEach { child ->
            val snap = snapByChildId[child.id]
            if (snap == null && (
                    child.id in formerSourceChildIds ||
                        (child.linkedStudentId.isNotBlank() && child.linkedStudentId in formerLinkedIds)
                    )
            ) {
                return@forEach
            }
            var matched: Student? = child.linkedStudentId.takeIf { it.isNotBlank() }?.let { stuById[it] }
            var matchedAlumni: ArchivedAlumniCandidate? = null
            var reason = if (matched != null) "আগে থেকেই স্কুলের সাথে যুক্ত" else ""

            if (matched == null) {
                val cBrn = fromBn(child.birthRegNo).filter { it.isDigit() }
                if (cBrn.length >= 10) {
                    val found = stuByBrn[cBrn]
                    if (found != null) {
                        matched = found
                        reason = "জন্মনিবন্ধন নম্বর মিলেছে"
                    }
                }
            }

            if (matched == null) {
                val nTok = normalizePersonToken(child.name)
                val fTok = normalizePersonToken(child.fatherName)
                if (nTok.isNotEmpty() && fTok.isNotEmpty()) {
                    val candidates = stuByNameFather["$nTok|$fTok"].orEmpty()
                    if (candidates.size == 1) {
                        matched = candidates.first()
                        reason = "নাম ও পিতার নাম মিলেছে"
                    } else if (candidates.size > 1) {
                        val cMob = fromBn(child.mobile).filter { it.isDigit() }.takeLast(8)
                        val mTok = normalizePersonToken(child.motherName)
                        matched = candidates.firstOrNull { st ->
                            val sMob = fromBn(st.mobile).filter { it.isDigit() }.takeLast(8)
                            val sMother = normalizePersonToken(StudentProfileHelper.resolveMotherName(st, rosterSettings))
                            (cMob.length >= 6 && cMob == sMob) || (mTok.isNotEmpty() && mTok == sMother)
                        } ?: candidates.first()
                        reason = "নাম, পিতা ও অভিভাবকের তথ্য মিলেছে"
                    }
                }
            }

            if (matched == null) {
                val nTok = normalizePersonToken(child.name)
                val cMob = fromBn(child.mobile).filter { it.isDigit() }.takeLast(8)
                val cDob = parseSurveyDate(child.dob)
                if (nTok.isNotEmpty()) {
                    val candidates = stuByNameOnly[nTok].orEmpty()
                    val best = candidates.firstOrNull { st ->
                        val sMob = fromBn(st.mobile).filter { it.isDigit() }.takeLast(8)
                        val sDob = parseSurveyDate(StudentProfileHelper.resolveDob(st, rosterSettings))
                        (cMob.length >= 8 && cMob == sMob) || (cDob != null && cDob == sDob)
                    }
                    if (best != null) {
                        matched = best
                        reason = "নাম ও জন্মতারিখ/মোবাইল মিলেছে"
                    }
                }
            }

            // Fallback: Match archived ALUMNI (e.g. 2026 Class 5 graduates) for children still in this year's survey
            if (matched == null && snap != null && alumniById.isNotEmpty()) {
                matchedAlumni = child.linkedStudentId.takeIf { it.isNotBlank() }?.let { alumniById[it] }
                if (matchedAlumni != null) {
                    reason = "আগে থেকেই স্কুলের সাথে যুক্ত (প্রাক্তন ${bn(matchedAlumni.exitYearInt.toString())})"
                }
                if (matchedAlumni == null) {
                    val cBrn = fromBn(child.birthRegNo).filter { it.isDigit() }
                    if (cBrn.length >= 10) {
                        val found = alumniByBrn[cBrn]
                        if (found != null) {
                            matchedAlumni = found
                            reason = "জন্মনিবন্ধন নম্বর মিলেছে (প্রাক্তন ${bn(found.exitYearInt.toString())})"
                        }
                    }
                }
                if (matchedAlumni == null) {
                    val nTok = normalizePersonToken(child.name)
                    val fTok = normalizePersonToken(child.fatherName)
                    if (nTok.isNotEmpty() && fTok.isNotEmpty()) {
                        val candidates = alumniByNameFather["$nTok|$fTok"].orEmpty()
                        if (candidates.size == 1) {
                            matchedAlumni = candidates.first()
                            reason = "নাম ও পিতার নাম মিলেছে (প্রাক্তন ${bn(matchedAlumni.exitYearInt.toString())})"
                        } else if (candidates.size > 1) {
                            val cMob = fromBn(child.mobile).filter { it.isDigit() }.takeLast(8)
                            val mTok = normalizePersonToken(child.motherName)
                            val best = candidates.firstOrNull { cand ->
                                val sMob = fromBn(cand.student.mobile).filter { it.isDigit() }.takeLast(8)
                                val sMother = normalizePersonToken(StudentProfileHelper.resolveMotherName(cand.student, cand.settings))
                                (cMob.length >= 6 && cMob == sMob) || (mTok.isNotEmpty() && mTok == sMother)
                            } ?: candidates.first()
                            matchedAlumni = best
                            reason = "নাম, পিতা ও অভিভাবকের তথ্য মিলেছে (প্রাক্তন ${bn(best.exitYearInt.toString())})"
                        }
                    }
                }
                if (matchedAlumni == null) {
                    val nTok = normalizePersonToken(child.name)
                    val cMob = fromBn(child.mobile).filter { it.isDigit() }.takeLast(8)
                    val cDob = parseSurveyDate(child.dob)
                    if (nTok.isNotEmpty()) {
                        val candidates = alumniByNameOnly[nTok].orEmpty()
                        val best = candidates.firstOrNull { cand ->
                            val sMob = fromBn(cand.student.mobile).filter { it.isDigit() }.takeLast(8)
                            val sDob = parseSurveyDate(StudentProfileHelper.resolveDob(cand.student, cand.settings))
                            (cMob.length >= 8 && cMob == sMob) || (cDob != null && cDob == sDob)
                        }
                        if (best != null) {
                            matchedAlumni = best
                            reason = "নাম ও জন্মতারিখ/মোবাইল মিলেছে (প্রাক্তন ${bn(best.exitYearInt.toString())})"
                        }
                    }
                }
                if (matchedAlumni != null) {
                    matched = matchedAlumni.student
                }
            }

            if (matched != null) {
                val isAlumni = matchedAlumni != null
                val effSettings = matchedAlumni?.settings ?: rosterSettings
                val effDelta = if (matchedAlumni != null) {
                    (surveyYear - matchedAlumni.exitYearInt).coerceAtLeast(1)
                } else {
                    rosterSource.yearDelta
                }
                val effSessionYear = matchedAlumni?.exitYearInt ?: rosterSource.sessionYear
                val effHighestOwnRank = if (matchedAlumni != null) {
                    minOf(highestOwnRank, matchedAlumni.sourceCls)
                } else {
                    highestOwnRank
                }

                val stDob = StudentProfileHelper.resolveDob(matched, effSettings)
                val effectiveDob = stDob.ifBlank { child.dob }
                val stAge = parseSurveyDate(effectiveDob)?.let {
                    StudentProfileHelper.calculateStudentAge(it.toAsciiDdMmYyyy(), cutoff)?.years
                }
                val currentSurveyAge = resolveAgeYears(child, snap, cfg.ageCutoffDate, surveyYear)
                val projection = projectStudentForSurveyYear(
                    student = matched,
                    settings = effSettings,
                    yearDelta = effDelta,
                    existingSnapshot = snap,
                    highestOwnClassRank = effHighestOwnRank
                )
                val stClassLabel = projection.targetClassLabel
                val snapClassRank = snap?.classLabel?.let(::normalizeClassRank)
                val stClassRank = normalizeClassRank(stClassLabel)
                val rollChanged = !isAlumni &&
                    effDelta == 0 &&
                    matched.roll > 0 &&
                    snap?.rollNo != matched.roll.toString()

                val classChanged = if (projection.isGraduatedPrimary) {
                    val isGraduatedAligned = snap != null && (
                        snap.educationStatus == SurveyEducationStatus.HOLD_OR_COMPLETED ||
                            (snap.educationStatus == SurveyEducationStatus.OTHER_SCHOOL &&
                                snapClassRank != null &&
                                snapClassRank > effHighestOwnRank)
                        )
                    !isGraduatedAligned ||
                        (snap?.educationStatus == SurveyEducationStatus.OTHER_SCHOOL &&
                            stClassRank != null &&
                            snapClassRank != stClassRank)
                } else {
                    snap == null ||
                        snap.educationStatus != SurveyEducationStatus.OWN_SCHOOL ||
                        (stClassRank != null && stClassRank != snapClassRank) ||
                        rollChanged
                }
                val ageChanged = stAge != null && stAge != currentSurveyAge

                val promoStatus = matched.x[X_KEY_PROMO_STATUS]?.trim().orEmpty()
                val isExplicitRepeater = promoStatus.equals(PROMO_STATUS_REPEATER, ignoreCase = true)
                val isExplicitPromotedOrNew = promoStatus.equals(PROMO_STATUS_PROMOTED, ignoreCase = true) ||
                    promoStatus.equals(PROMO_STATUS_NEW, ignoreCase = true)
                val prevSnap = prevOwnSnapByChildId[child.id]
                val isSameClassAsPrevSurvey = !isExplicitPromotedOrNew &&
                    prevSnap != null &&
                    prevSnap.educationStatus == SurveyEducationStatus.OWN_SCHOOL &&
                    stClassRank != null &&
                    stClassRank >= 1 &&
                    normalizeClassRank(prevSnap.classLabel) == stClassRank
                val isRepeaterInSurvey = !isAlumni &&
                    !projection.isGraduatedPrimary &&
                    effDelta == 0 &&
                    (isExplicitRepeater || isSameClassAsPrevSurvey)
                val isStaleRepeater = !isAlumni &&
                    effDelta == 0 &&
                    promoStatus.equals(PROMO_STATUS_PROMOTED, ignoreCase = true) &&
                    snap?.isRepeater == true
                val repeaterChanged = (isRepeaterInSurvey && snap?.isRepeater != true) || isStaleRepeater

                suggestions += SurveyStudentMatchSuggestion(
                    child = child,
                    snapshot = snap,
                    student = matched,
                    studentAgeYears = stAge,
                    studentClassLabel = stClassLabel,
                    matchReasonBn = reason,
                    hasClassChange = classChanged,
                    hasAgeChange = ageChanged,
                    isAlreadyOwnSchoolLinked = child.linkedStudentId == matched.id &&
                        snap?.educationStatus == SurveyEducationStatus.OWN_SCHOOL,
                    currentSurveyAgeYears = currentSurveyAge,
                    sourceSessionYear = effSessionYear,
                    yearDelta = effDelta,
                    sourceStudentClassLabel = projection.sourceClassLabel,
                    isPrimaryGraduatedInSurveyYear = projection.isGraduatedPrimary,
                    isRepeaterInSurveyYear = isRepeaterInSurvey,
                    hasRepeaterChange = repeaterChanged,
                    isArchivedAlumniMatch = isAlumni,
                    terminalClassRank = matchedAlumni?.sourceCls ?: highestOwnRank
                )
            }
        }
        return suggestions.sortedWith(
            compareByDescending<SurveyStudentMatchSuggestion> { it.needsUpdate }
                .thenBy { it.student.cls }
                .thenBy { it.student.roll }
        )
    }

    fun findUnlistedSchoolStudents(
        db: ChildSurveyDatabase,
        surveyYear: Int,
        students: List<Student>,
        settings: Settings,
        academicSessions: List<AcademicYearSession> = emptyList()
    ): List<Student> {
        val rosterSource = resolveRosterSourceForSurveyYear(
            surveyYear = surveyYear,
            currentStudents = students,
            currentSettings = settings,
            academicSessions = academicSessions
        )
        val matches = findStudentMatches(
            db = db,
            surveyYear = surveyYear,
            students = rosterSource.students,
            settings = rosterSource.settings,
            academicSessions = academicSessions
        )
        val matchedStudentIds = matches.mapTo(HashSet()) { it.student.id }
        val linkedIds = db.children.mapNotNullTo(HashSet()) { it.linkedStudentId.takeIf { id -> id.isNotBlank() } }
        return rosterSource.students
            .filter { it.id !in matchedStudentIds && it.id !in linkedIds }
            .sortedWith(compareBy({ classSortOrder(it.cls, rosterSource.settings) }, { it.roll }))
    }

    fun applyStudentMatchUpdate(
        db: ChildSurveyDatabase,
        suggestion: SurveyStudentMatchSuggestion,
        surveyYear: Int,
        settings: Settings,
        updateClassAndRoll: Boolean,
        updateAgeFromStudentDob: Boolean
    ): ChildSurveyDatabase {
        val st = suggestion.student
        val schoolName = settings.school.trim().ifBlank { "নিজ বিদ্যালয়" }
        val stDob = StudentProfileHelper.resolveDob(st, settings)
        val nextChild = suggestion.child.copy(
            linkedStudentId = st.id,
            dob = if (updateAgeFromStudentDob && stDob.isNotBlank()) stDob else suggestion.child.dob,
            birthRegNo = suggestion.child.birthRegNo.ifBlank { resolveStudentBirthRegNo(st, settings) },
            gender = if (suggestion.child.gender == SurveyGender.UNKNOWN) resolveStudentGender(st) else suggestion.child.gender,
            specialNeeds = if (st.isSpecialNeeds && !suggestion.child.specialNeeds.isSpecialNeeds) {
                SurveySpecialNeedsType.MILD_ELIGIBLE
            } else {
                suggestion.child.specialNeeds
            },
            updatedAtMs = System.currentTimeMillis()
        )

        val existingSnap = db.snapshots.firstOrNull {
            it.childId == nextChild.id && it.surveyYear == surveyYear
        }
        val resolvedEntryDate = existingSnap?.entryDate?.takeIf { it.isNotBlank() } ?: todayEntryDateStr()
        val nextSnap = if (updateClassAndRoll) {
            val baseSnap = existingSnap ?: SurveyYearSnapshot(
                snapshotId = "${surveyYear}_${nextChild.id}",
                childId = nextChild.id,
                surveyYear = surveyYear
            )
            if (suggestion.isPrimaryGraduatedInSurveyYear) {
                val targetStatus = if (existingSnap?.educationStatus == SurveyEducationStatus.HOLD_OR_COMPLETED) {
                    SurveyEducationStatus.HOLD_OR_COMPLETED
                } else {
                    SurveyEducationStatus.OTHER_SCHOOL
                }
                val keptExternalInst = if (
                    existingSnap?.educationStatus == SurveyEducationStatus.OTHER_SCHOOL ||
                    existingSnap?.educationStatus == SurveyEducationStatus.HOLD_OR_COMPLETED
                ) {
                    existingSnap.institutionName
                } else {
                    ""
                }
                val keptExternalRoll = if (existingSnap?.educationStatus != SurveyEducationStatus.OWN_SCHOOL) {
                    existingSnap?.rollNo.orEmpty()
                } else {
                    ""
                }
                val keptProgOverride = if (existingSnap?.classProgressionOverride.equals("same", ignoreCase = true)) {
                    ""
                } else {
                    existingSnap?.classProgressionOverride.orEmpty()
                }
                baseSnap.copy(
                    ageYearsOverride = if (updateAgeFromStudentDob) suggestion.studentAgeYears else existingSnap?.ageYearsOverride,
                    educationStatus = targetStatus,
                    institutionName = keptExternalInst,
                    classLabel = suggestion.studentClassLabel,
                    rollNo = keptExternalRoll,
                    isRepeater = false,
                    classProgressionOverride = keptProgOverride,
                    attendsRegularly = existingSnap?.attendsRegularly?.takeIf { it.isNotBlank() } ?: "হ্যাঁ",
                    entryDate = resolvedEntryDate,
                    confirmedAtMs = System.currentTimeMillis(),
                    updatedAtMs = System.currentTimeMillis()
                )
            } else {
                val targetRoll = if (suggestion.yearDelta == 0 && st.roll > 0) {
                    st.roll.toString()
                } else {
                    existingSnap?.rollNo.orEmpty()
                }
                val promoStatus = st.x[X_KEY_PROMO_STATUS].orEmpty()
                val nextIsRepeater = when {
                    suggestion.isRepeaterInSurveyYear -> true
                    suggestion.yearDelta == 0 && promoStatus.equals(PROMO_STATUS_PROMOTED, ignoreCase = true) -> false
                    else -> existingSnap?.isRepeater ?: false
                }
                val nextProgOverride = when {
                    suggestion.isRepeaterInSurveyYear -> "same"
                    suggestion.yearDelta == 0 &&
                        promoStatus.equals(PROMO_STATUS_PROMOTED, ignoreCase = true) &&
                        existingSnap?.classProgressionOverride.equals("same", ignoreCase = true) -> ""
                    else -> existingSnap?.classProgressionOverride.orEmpty()
                }
                baseSnap.copy(
                    ageYearsOverride = if (updateAgeFromStudentDob) suggestion.studentAgeYears else existingSnap?.ageYearsOverride,
                    educationStatus = SurveyEducationStatus.OWN_SCHOOL,
                    institutionName = schoolName,
                    classLabel = suggestion.studentClassLabel,
                    rollNo = targetRoll,
                    isRepeater = nextIsRepeater,
                    classProgressionOverride = nextProgOverride,
                    attendsRegularly = existingSnap?.attendsRegularly?.takeIf { it.isNotBlank() } ?: "হ্যাঁ",
                    entryDate = resolvedEntryDate,
                    confirmedAtMs = System.currentTimeMillis(),
                    updatedAtMs = System.currentTimeMillis()
                )
            }
        } else {
            (existingSnap ?: SurveyYearSnapshot(
                snapshotId = "${surveyYear}_${nextChild.id}",
                childId = nextChild.id,
                surveyYear = surveyYear
            )).copy(
                ageYearsOverride = if (updateAgeFromStudentDob) suggestion.studentAgeYears else existingSnap?.ageYearsOverride,
                entryDate = resolvedEntryDate,
                confirmedAtMs = System.currentTimeMillis(),
                updatedAtMs = System.currentTimeMillis()
            )
        }

        val nextChildren = db.children.map { if (it.id == nextChild.id) nextChild else it }
        val nextSnapshots = db.snapshots.filterNot {
            it.childId == nextChild.id && it.surveyYear == surveyYear
        } + nextSnap

        return db.copy(
            children = nextChildren,
            snapshots = nextSnapshots,
            updatedAtMs = System.currentTimeMillis()
        )
    }

    enum class SurveyUnlistedBatchSourceMode(val id: String, val labelBn: String) {
        AUTO_BY_VILLAGE("auto", "গ্রাম অনুযায়ী অটো ভাগ"),
        ALL_IN_CATCHMENT("all_in", "সবাই জরিপ এলাকা"),
        ALL_OUTSIDE("all_out", "সবাই বাহির থেকে আগত")
    }

    fun resolveCatchmentEnrollmentSource(
        studentVillage: String,
        catchmentVillages: List<String>
    ): SurveyEnrollmentSource {
        val cleanCatchments = catchmentVillages
            .map { normalizePersonToken(it) }
            .filter { it.isNotEmpty() }
            .toSet()
        if (cleanCatchments.isEmpty()) return SurveyEnrollmentSource.IN_CATCHMENT_SURVEY
        val stVillage = normalizePersonToken(studentVillage)
        return if (stVillage.isNotEmpty() && stVillage in cleanCatchments) {
            SurveyEnrollmentSource.IN_CATCHMENT_SURVEY
        } else {
            SurveyEnrollmentSource.OUTSIDE_SURVEY
        }
    }

    fun applyBatchStudentMatchUpdates(
        db: ChildSurveyDatabase,
        suggestions: List<SurveyStudentMatchSuggestion>,
        surveyYear: Int,
        settings: Settings,
        updateClassAndRoll: Boolean,
        updateAgeFromStudentDob: Boolean
    ): ChildSurveyDatabase {
        var working = db
        suggestions.forEach { sg ->
            working = applyStudentMatchUpdate(
                db = working,
                suggestion = sg,
                surveyYear = surveyYear,
                settings = settings,
                updateClassAndRoll = updateClassAndRoll,
                updateAgeFromStudentDob = updateAgeFromStudentDob
            )
        }
        return working
    }

    fun updateChildStudentLink(
        db: ChildSurveyDatabase,
        childId: String,
        newStudent: Student?,
        surveyYear: Int,
        settings: Settings,
        academicSessions: List<AcademicYearSession> = emptyList()
    ): ChildSurveyDatabase {
        val target = db.children.firstOrNull { it.id == childId } ?: return db
        if (newStudent == null) {
            val nextChildren = db.children.map { ch ->
                if (ch.id == childId) ch.copy(linkedStudentId = "", updatedAtMs = System.currentTimeMillis())
                else ch
            }
            return db.copy(children = nextChildren, updatedAtMs = System.currentTimeMillis())
        }
        val rosterSource = resolveRosterSourceForSurveyYear(
            surveyYear = surveyYear,
            currentStudents = listOf(newStudent),
            currentSettings = settings,
            academicSessions = academicSessions
        )
        val rosterSettings = rosterSource.settings
        val cfg = db.configForYear(surveyYear, rosterSettings)
        val highestOwnRank = cfg.ownSchoolLevel.maxClassRank
        val cutoff = parseSurveyDate(cfg.ageCutoffDate) ?: SimpleCalendarDate(surveyYear, 1, 1)
        val stDob = StudentProfileHelper.resolveDob(newStudent, rosterSettings)
        val stAge = parseSurveyDate(stDob.ifBlank { target.dob })?.let {
            StudentProfileHelper.calculateStudentAge(it.toAsciiDdMmYyyy(), cutoff)?.years
        }
        val currentSnap = db.snapshots.firstOrNull { it.childId == childId && it.surveyYear == surveyYear }
        val currentSurveyAge = resolveAgeYears(target, currentSnap, cfg.ageCutoffDate, surveyYear)
        val projection = projectStudentForSurveyYear(
            student = newStudent,
            settings = rosterSettings,
            yearDelta = rosterSource.yearDelta,
            existingSnapshot = currentSnap,
            highestOwnClassRank = highestOwnRank
        )
        val isExplicitRepeater = !projection.isGraduatedPrimary &&
            rosterSource.yearDelta == 0 &&
            newStudent.x[X_KEY_PROMO_STATUS]?.equals(PROMO_STATUS_REPEATER, ignoreCase = true) == true
        val relinkSuggestion = SurveyStudentMatchSuggestion(
            child = target,
            snapshot = currentSnap,
            student = newStudent,
            studentAgeYears = stAge,
            studentClassLabel = projection.targetClassLabel,
            matchReasonBn = "ম্যানুয়াল লিংক",
            hasClassChange = true,
            hasAgeChange = stAge != null,
            isAlreadyOwnSchoolLinked = false,
            currentSurveyAgeYears = currentSurveyAge,
            sourceSessionYear = rosterSource.sessionYear,
            yearDelta = rosterSource.yearDelta,
            sourceStudentClassLabel = projection.sourceClassLabel,
            isPrimaryGraduatedInSurveyYear = projection.isGraduatedPrimary,
            isRepeaterInSurveyYear = isExplicitRepeater,
            hasRepeaterChange = isExplicitRepeater && (currentSnap?.isRepeater != true),
            terminalClassRank = highestOwnRank
        )
        return applyStudentMatchUpdate(
            db = db,
            suggestion = relinkSuggestion,
            surveyYear = surveyYear,
            settings = rosterSettings,
            updateClassAndRoll = true,
            updateAgeFromStudentDob = stDob.isNotBlank()
        )
    }

    fun addBatchSchoolStudentsToSurvey(
        db: ChildSurveyDatabase,
        studentsToAdd: List<Student>,
        surveyYear: Int,
        settings: Settings,
        catchmentVillages: List<String>,
        mode: SurveyUnlistedBatchSourceMode,
        academicSessions: List<AcademicYearSession> = emptyList()
    ): Pair<ChildSurveyDatabase, Int> {
        if (studentsToAdd.isEmpty()) return db to 0
        var working = db
        studentsToAdd.forEach { st ->
            val src = when (mode) {
                SurveyUnlistedBatchSourceMode.AUTO_BY_VILLAGE ->
                    resolveCatchmentEnrollmentSource(st.village, catchmentVillages)
                SurveyUnlistedBatchSourceMode.ALL_IN_CATCHMENT ->
                    SurveyEnrollmentSource.IN_CATCHMENT_SURVEY
                SurveyUnlistedBatchSourceMode.ALL_OUTSIDE ->
                    SurveyEnrollmentSource.OUTSIDE_SURVEY
            }
            working = addSchoolStudentToSurvey(
                db = working,
                student = st,
                surveyYear = surveyYear,
                settings = settings,
                enrollmentSource = src,
                academicSessions = academicSessions
            )
        }
        return working to studentsToAdd.size
    }

    fun addSchoolStudentToSurvey(
        db: ChildSurveyDatabase,
        student: Student,
        surveyYear: Int,
        settings: Settings,
        enrollmentSource: SurveyEnrollmentSource,
        academicSessions: List<AcademicYearSession> = emptyList()
    ): ChildSurveyDatabase {
        val rosterSource = resolveRosterSourceForSurveyYear(
            surveyYear = surveyYear,
            currentStudents = listOf(student),
            currentSettings = settings,
            academicSessions = academicSessions
        )
        val rosterSettings = rosterSource.settings
        val cfg = db.configForYear(surveyYear, rosterSettings)
        val highestOwnRank = cfg.ownSchoolLevel.maxClassRank
        val projection = projectStudentForSurveyYear(
            student = student,
            settings = rosterSettings,
            yearDelta = rosterSource.yearDelta,
            highestOwnClassRank = highestOwnRank
        )
        val cutoff = parseSurveyDate(cfg.ageCutoffDate) ?: SimpleCalendarDate(surveyYear, 1, 1)
        val father = StudentProfileHelper.resolveFatherName(student, settings)
        val mother = StudentProfileHelper.resolveMotherName(student, settings)
        val dob = StudentProfileHelper.resolveDob(student, settings)
        val brn = resolveStudentBirthRegNo(student, settings)
        val age = parseSurveyDate(dob)?.let {
            StudentProfileHelper.calculateStudentAge(it.toAsciiDdMmYyyy(), cutoff)?.years
        }
        val childId = generateSurveyId(db.children)
        val matchingChildrenBeforeAdd = countMatchingFamilyChildren(
            children = db.children,
            fatherName = father,
            motherName = mother,
            village = student.village
        )
        val computedMemberCount = (2 + matchingChildrenBeforeAdd + 1).coerceIn(1, 50)
        val householdId = findOrCreateHouseholdId(
            existing = db.households,
            fatherName = father,
            motherName = mother,
            mobile = student.mobile,
            village = student.village,
            children = db.children
        )
        val existingHh = db.households.firstOrNull { it.id == householdId }
        val nextHouseholds = if (existingHh != null) {
            val hhChildrenCount = db.children.count { it.householdId == existingHh.id } + 1
            val syncedMembers = maxOf(computedMemberCount, 2 + hhChildrenCount).coerceIn(1, 50)
            val resolvedHead = existingHh.headName.ifBlank { father }.ifBlank { mother }.ifBlank { student.name }
            db.households.map { hh ->
                if (hh.id == existingHh.id) {
                    hh.copy(
                        headName = resolvedHead,
                        totalFamilyMembers = syncedMembers,
                        updatedAtMs = System.currentTimeMillis()
                    )
                } else hh
            }
        } else {
            db.households + SurveyHousehold(
                id = householdId,
                headName = father.ifBlank { mother }.ifBlank { student.name },
                village = student.village.trim(),
                union = student.union.trim(),
                upazila = student.upazila.ifBlank { DEFAULT_UPAZILA },
                district = student.district.ifBlank { DEFAULT_DISTRICT },
                mobile = student.mobile.trim(),
                totalFamilyMembers = computedMemberCount,
                isCatchmentArea = enrollmentSource == SurveyEnrollmentSource.IN_CATCHMENT_SURVEY
            )
        }
        val newChild = SurveyChildRecord(
            id = childId,
            householdId = householdId,
            name = student.name.trim(),
            fatherName = father,
            motherName = mother,
            dob = dob,
            birthRegNo = brn,
            gender = resolveStudentGender(student),
            specialNeeds = resolveStudentSpecialNeeds(student),
            religion = student.religion,
            village = student.village.trim(),
            mobile = student.mobile.trim(),
            linkedStudentId = student.id,
            createdYear = surveyYear
        )
        val isRepeaterStu = !projection.isGraduatedPrimary &&
            rosterSource.yearDelta == 0 &&
            student.x[X_KEY_PROMO_STATUS]?.equals(PROMO_STATUS_REPEATER, ignoreCase = true) == true
        val snap = SurveyYearSnapshot(
            snapshotId = "${surveyYear}_$childId",
            childId = childId,
            surveyYear = surveyYear,
            ageYearsOverride = age,
            educationStatus = if (projection.isGraduatedPrimary) {
                SurveyEducationStatus.OTHER_SCHOOL
            } else {
                SurveyEducationStatus.OWN_SCHOOL
            },
            institutionName = if (projection.isGraduatedPrimary) {
                ""
            } else {
                settings.school.trim().ifBlank { "নিজ বিদ্যালয়" }
            },
            classLabel = projection.targetClassLabel,
            rollNo = if (!projection.isGraduatedPrimary && rosterSource.yearDelta == 0 && student.roll > 0) {
                student.roll.toString()
            } else {
                ""
            },
            isRepeater = isRepeaterStu,
            classProgressionOverride = if (isRepeaterStu) "same" else "",
            enrollmentSource = enrollmentSource,
            attendsRegularly = "হ্যাঁ",
            entryDate = todayEntryDateStr(),
            confirmedAtMs = System.currentTimeMillis()
        )
        return db.copy(
            households = nextHouseholds,
            children = db.children + newChild,
            snapshots = db.snapshots + snap,
            updatedAtMs = System.currentTimeMillis()
        )
    }

    fun rolloverFromYear(
        db: ChildSurveyDatabase,
        sourceYear: Int,
        targetYear: Int,
        settings: Settings
    ): SurveyRolloverResult {
        if (sourceYear == targetYear) {
            return SurveyRolloverResult(db, 0, 0, 0)
        }
        val existingTargetChildIds = db.snapshots
            .filter { it.surveyYear == targetYear }
            .mapTo(HashSet()) { it.childId }
        val sourceSnapshots = db.snapshots.filter { it.surveyYear == sourceYear }
        val childById = db.children.associateBy { it.id }
        val hhById = db.households.associateBy { it.id }
        val targetCfg = db.configForYear(targetYear, settings)
        val cutoff = parseSurveyDate(targetCfg.ageCutoffDate) ?: SimpleCalendarDate(targetYear, 1, 1)
        val highestOwnRank = targetCfg.ownSchoolLevel.maxClassRank
        val maxSurveyAge = targetCfg.effectiveMaxSurveyAge()

        var carried = 0
        var skipped = 0
        var movedToFormer = 0
        val newSnaps = mutableListOf<SurveyYearSnapshot>()
        val workingFormer = db.formerStudents.toMutableList()

        sourceSnapshots.forEach { src ->
            if (src.childId in existingTargetChildIds) {
                skipped++
                return@forEach
            }
            val child = childById[src.childId]
            val newAge = if (child != null && child.dob.isNotBlank()) {
                parseSurveyDate(child.dob)?.let {
                    StudentProfileHelper.calculateStudentAge(it.toAsciiDdMmYyyy(), cutoff)?.years
                }
            } else {
                src.ageYearsOverride?.let { it + (targetYear - sourceYear) }
            }

            if (newAge != null && newAge > maxSurveyAge) {
                if (child != null) {
                    val hh = child.householdId.takeIf { it.isNotBlank() }?.let { hhById[it] }
                    val converted = formerStudentFromSurveyChild(
                        child = child,
                        snapshot = src,
                        household = hh,
                        existing = workingFormer,
                        noteOverride = "বয়সসীমা অতিক্রান্ত (${bn(newAge.toString())}+ বছর)"
                    )
                    val existingIdx = workingFormer.indexOfFirst { it.id == converted.id }
                    if (existingIdx >= 0) {
                        workingFormer[existingIdx] = converted
                    } else {
                        workingFormer += converted
                    }
                }
                movedToFormer++
                return@forEach
            }

            val suggestedClass = when (src.educationStatus) {
                SurveyEducationStatus.OWN_SCHOOL, SurveyEducationStatus.OTHER_SCHOOL -> nextYearSuggestedClass(src.classLabel)
                else -> src.classLabel
            }
            val nextRank = normalizeClassRank(suggestedClass)
            val exceededOwnLevel = src.educationStatus == SurveyEducationStatus.OWN_SCHOOL &&
                nextRank != null &&
                nextRank > highestOwnRank
            val suggestedStatus = when {
                suggestedClass.equals("Hold", ignoreCase = true) ->
                    SurveyEducationStatus.HOLD_OR_COMPLETED
                exceededOwnLevel ->
                    SurveyEducationStatus.OTHER_SCHOOL
                else -> src.educationStatus
            }

            newSnaps += src.copy(
                snapshotId = "${targetYear}_${src.childId}",
                surveyYear = targetYear,
                ageYearsOverride = newAge,
                educationStatus = suggestedStatus,
                institutionName = if (exceededOwnLevel) "" else src.institutionName,
                classLabel = suggestedClass,
                rollNo = if (suggestedStatus == SurveyEducationStatus.HOLD_OR_COMPLETED) src.rollNo else "",
                isRepeater = false,
                attendsRegularly = "",
                dropoutReason = "",
                entryDate = "",
                confirmedAtMs = 0L,
                updatedAtMs = System.currentTimeMillis()
            )
            carried++
        }

        val nextConfigs = db.yearConfigs.toMutableMap()
        if (!nextConfigs.containsKey(targetYear)) {
            val prevCfg = db.configForYear(sourceYear, settings)
            nextConfigs[targetYear] = prevCfg.copy(
                surveyYear = targetYear,
                ageCutoffDate = "01/01/${targetYear}",
                dropoutCohort = SurveyDropoutCohortOverride()
            )
        }

        val nextDb = db.copy(
            activeYear = targetYear,
            snapshots = db.snapshots + newSnaps,
            formerStudents = workingFormer,
            yearConfigs = nextConfigs,
            updatedAtMs = System.currentTimeMillis()
        )
        return SurveyRolloverResult(nextDb, carried, skipped, movedToFormer)
    }

    fun computeSurveyTables(
        db: ChildSurveyDatabase,
        surveyYear: Int,
        students: List<Student>,
        settings: Settings,
        academicSessions: List<AcademicYearSession> = emptyList()
    ): SurveyResolvedTables {
        val cfg = db.configForYear(surveyYear, settings)
        val items = resolveItemsForYear(db, surveyYear, students, settings)

        fun bgDelta(gender: SurveyGender): SurveyBgCount = when (gender) {
            SurveyGender.GIRL -> SurveyBgCount(0, 1)
            SurveyGender.BOY -> SurveyBgCount(1, 0)
            else -> SurveyBgCount(0, 0)
        }

        val t1Buckets = (4..15).associateWith {
            SurveyTable1AgeRow(ageLabel = "${bn(it.toString())}+", ageYears = it)
        }.toMutableMap()
        val t2Buckets = (4..15).associateWith {
            SurveyTable2AgeRow(ageLabel = "${bn(it.toString())}+", ageYears = it)
        }.toMutableMap()
        val mvBuckets = (4..10).associateWith {
            SurveyMovementAgeRow(ageLabel = "${bn(it.toString())}+", ageYears = it)
        }.toMutableMap()

        items.forEach { item ->
            val rawAge = item.resolvedAgeYears ?: return@forEach
            if (rawAge < 4) return@forEach
            val ageKey = rawAge.coerceIn(4, 15)
            val delta = bgDelta(item.child.gender)
            if (delta.total == 0) return@forEach

            val isInSurvey = item.snapshot.enrollmentSource == SurveyEnrollmentSource.IN_CATCHMENT_SURVEY
            val isOwnSchool = item.snapshot.educationStatus == SurveyEducationStatus.OWN_SCHOOL
            val clsRank = normalizeClassRank(item.snapshot.classLabel)

            if (!item.child.specialNeeds.isSpecialNeeds) {
                var row = t1Buckets[ageKey]!!
                if (isInSurvey) {
                    row = row.copy(surveyedGeneral = row.surveyedGeneral + delta)
                }
                if (isOwnSchool) {
                    row = when (clsRank) {
                        0 -> row.copy(prePrimary = row.prePrimary + delta)
                        1 -> row.copy(cls1 = row.cls1 + delta)
                        2 -> row.copy(cls2 = row.cls2 + delta)
                        3 -> row.copy(cls3 = row.cls3 + delta)
                        4 -> row.copy(cls4 = row.cls4 + delta)
                        5 -> row.copy(cls5 = row.cls5 + delta)
                        else -> row
                    }
                }
                t1Buckets[ageKey] = row
            } else {
                var row = t2Buckets[ageKey]!!
                if (isInSurvey) {
                    row = row.copy(surveyedCwsn = row.surveyedCwsn + delta)
                    row = when (item.child.specialNeeds) {
                        SurveySpecialNeedsType.MILD_ELIGIBLE -> row.copy(mildEligible = row.mildEligible + delta)
                        SurveySpecialNeedsType.SEVERE_INELIGIBLE -> row.copy(severeIneligible = row.severeIneligible + delta)
                        SurveySpecialNeedsType.NONE -> row
                    }
                }
                if (isOwnSchool) {
                    row = when (clsRank) {
                        1 -> row.copy(cls1 = row.cls1 + delta)
                        2 -> row.copy(cls2 = row.cls2 + delta)
                        3 -> row.copy(cls3 = row.cls3 + delta)
                        4 -> row.copy(cls4 = row.cls4 + delta)
                        5 -> row.copy(cls5 = row.cls5 + delta)
                        else -> row
                    }
                }
                t2Buckets[ageKey] = row
            }

            if (rawAge in 4..10) {
                var mv = mvBuckets[rawAge]!!
                if (isInSurvey) {
                    mv = mv.copy(surveyed = mv.surveyed + delta)
                    mv = when (item.snapshot.educationStatus) {
                        SurveyEducationStatus.OWN_SCHOOL -> mv.copy(ownSchool = mv.ownSchool + delta)
                        SurveyEducationStatus.OTHER_SCHOOL -> mv.copy(otherSchool = mv.otherSchool + delta)
                        SurveyEducationStatus.NOT_ENROLLED -> mv.copy(notEnrolled = mv.notEnrolled + delta)
                        SurveyEducationStatus.DROPOUT -> mv.copy(dropoutThisYear = mv.dropoutThisYear + delta)
                        SurveyEducationStatus.HOLD_OR_COMPLETED -> mv
                    }
                } else if (isOwnSchool) {
                    mv = mv.copy(fromOutsideSurvey = mv.fromOutsideSurvey + delta)
                }
                mvBuckets[rawAge] = mv
            }
        }

        val t1Rows = (4..15).map { t1Buckets[it]!! }
        val t1Total = t1Rows.fold(SurveyTable1AgeRow("মোট", -1)) { acc, r ->
            SurveyTable1AgeRow(
                ageLabel = "মোট",
                ageYears = -1,
                surveyedGeneral = acc.surveyedGeneral + r.surveyedGeneral,
                prePrimary = acc.prePrimary + r.prePrimary,
                cls1 = acc.cls1 + r.cls1,
                cls2 = acc.cls2 + r.cls2,
                cls3 = acc.cls3 + r.cls3,
                cls4 = acc.cls4 + r.cls4,
                cls5 = acc.cls5 + r.cls5
            )
        }

        val t2Rows = (4..15).map { t2Buckets[it]!! }
        val t2Total = t2Rows.fold(SurveyTable2AgeRow("মোট", -1)) { acc, r ->
            SurveyTable2AgeRow(
                ageLabel = "মোট",
                ageYears = -1,
                surveyedCwsn = acc.surveyedCwsn + r.surveyedCwsn,
                mildEligible = acc.mildEligible + r.mildEligible,
                severeIneligible = acc.severeIneligible + r.severeIneligible,
                cls1 = acc.cls1 + r.cls1,
                cls2 = acc.cls2 + r.cls2,
                cls3 = acc.cls3 + r.cls3,
                cls4 = acc.cls4 + r.cls4,
                cls5 = acc.cls5 + r.cls5
            )
        }

        val mvRows = (4..10).map { mvBuckets[it]!! }
        val mvTotal = mvRows.fold(SurveyMovementAgeRow("মোট", -1)) { acc, r ->
            SurveyMovementAgeRow(
                ageLabel = "মোট",
                ageYears = -1,
                surveyed = acc.surveyed + r.surveyed,
                ownSchool = acc.ownSchool + r.ownSchool,
                otherSchool = acc.otherSchool + r.otherSchool,
                notEnrolled = acc.notEnrolled + r.notEnrolled,
                dropoutThisYear = acc.dropoutThisYear + r.dropoutThisYear,
                fromOutsideSurvey = acc.fromOutsideSurvey + r.fromOutsideSurvey
            )
        }

        val cohort = resolveDropoutCohort(cfg, items, academicSessions, surveyYear)

        return SurveyResolvedTables(
            surveyYear = surveyYear,
            config = cfg,
            table1Rows = t1Rows,
            table1Total = t1Total,
            table2Rows = t2Rows,
            table2Total = t2Total,
            movementRows = mvRows,
            movementTotal = mvTotal,
            dropoutSummary = cohort
        )
    }

    fun filterItemsForTableCell(
        items: List<SurveyResolvedItem>,
        tableKind: SurveyTableDrilldownKind,
        ageYears: Int,
        columnIndex: Int,
        genderFilter: SurveyTableDrilldownGender
    ): List<SurveyResolvedItem> {
        return items.asSequence()
            .filter { item ->
                val rawAge = item.resolvedAgeYears ?: return@filter false
                if (rawAge < 4) return@filter false

                val isBoy = item.child.gender == SurveyGender.BOY
                val isGirl = item.child.gender == SurveyGender.GIRL
                if (!isBoy && !isGirl) return@filter false

                val genderMatches = when (genderFilter) {
                    SurveyTableDrilldownGender.BOYS -> isBoy
                    SurveyTableDrilldownGender.GIRLS -> isGirl
                    SurveyTableDrilldownGender.TOTAL -> true
                }
                if (!genderMatches) return@filter false

                val ageMatches = when (tableKind) {
                    SurveyTableDrilldownKind.TABLE_1,
                    SurveyTableDrilldownKind.TABLE_2 -> {
                        val ageKey = rawAge.coerceIn(4, 15)
                        ageYears < 0 || ageKey == ageYears
                    }
                    SurveyTableDrilldownKind.MOVEMENT -> {
                        rawAge in 4..10 && (ageYears < 0 || rawAge == ageYears)
                    }
                }
                if (!ageMatches) return@filter false

                val isInSurvey = item.snapshot.enrollmentSource == SurveyEnrollmentSource.IN_CATCHMENT_SURVEY
                val isOwnSchool = item.snapshot.educationStatus == SurveyEducationStatus.OWN_SCHOOL
                val clsRank = normalizeClassRank(item.snapshot.classLabel)

                when (tableKind) {
                    SurveyTableDrilldownKind.TABLE_1 -> {
                        if (item.child.specialNeeds.isSpecialNeeds) return@filter false
                        when (columnIndex) {
                            0 -> isInSurvey
                            1 -> isOwnSchool && clsRank == 0
                            2 -> isOwnSchool && clsRank == 1
                            3 -> isOwnSchool && clsRank == 2
                            4 -> isOwnSchool && clsRank == 3
                            5 -> isOwnSchool && clsRank == 4
                            6 -> isOwnSchool && clsRank == 5
                            7 -> isOwnSchool && clsRank != null && clsRank in 1..5
                            else -> false
                        }
                    }

                    SurveyTableDrilldownKind.TABLE_2 -> {
                        if (!item.child.specialNeeds.isSpecialNeeds) return@filter false
                        when (columnIndex) {
                            0 -> isInSurvey
                            1 -> isInSurvey && item.child.specialNeeds == SurveySpecialNeedsType.MILD_ELIGIBLE
                            2 -> isInSurvey && item.child.specialNeeds == SurveySpecialNeedsType.SEVERE_INELIGIBLE
                            3 -> isOwnSchool && clsRank == 1
                            4 -> isOwnSchool && clsRank == 2
                            5 -> isOwnSchool && clsRank == 3
                            6 -> isOwnSchool && clsRank == 4
                            7 -> isOwnSchool && clsRank == 5
                            8 -> isOwnSchool && clsRank != null && clsRank in 1..5
                            else -> false
                        }
                    }

                    SurveyTableDrilldownKind.MOVEMENT -> {
                        when (columnIndex) {
                            0 -> isInSurvey
                            1 -> isInSurvey && item.snapshot.educationStatus == SurveyEducationStatus.OWN_SCHOOL
                            2 -> isInSurvey && item.snapshot.educationStatus == SurveyEducationStatus.OTHER_SCHOOL
                            3 -> isInSurvey && item.snapshot.educationStatus == SurveyEducationStatus.NOT_ENROLLED
                            4 -> isInSurvey && item.snapshot.educationStatus == SurveyEducationStatus.DROPOUT
                            5 -> !isInSurvey && isOwnSchool
                            else -> false
                        }
                    }
                }
            }
            .sortedWith(
                compareBy<SurveyResolvedItem>(
                    { normalizeClassRank(it.snapshot.classLabel) ?: 99 },
                    { it.resolvedAgeYears ?: 99 },
                    { fromBn(it.snapshot.rollNo).filter { ch -> ch.isDigit() }.toIntOrNull() ?: 9999 },
                    { it.child.name }
                )
            )
            .toList()
    }

    private fun resolveDropoutCohort(
        cfg: SurveyYearConfig,
        items: List<SurveyResolvedItem>,
        academicSessions: List<AcademicYearSession>,
        surveyYear: Int
    ): SurveyDropoutCohortSummary {
        val ov = cfg.dropoutCohort
        val targetCohortKey = AcademicYearEngine.canonicalYearKey((surveyYear - 4).toString())
        val cohortSession = academicSessions.firstOrNull { it.canonicalKey == targetCohortKey }

        var autoEnrolledB = 0
        var autoEnrolledG = 0
        cohortSession?.students?.filter { it.cls == 1 }?.forEach { st ->
            if (MonthlyReturnPlanner.isStudentGirl(st)) autoEnrolledG++ else autoEnrolledB++
        }

        var autoRepeaterB = 0
        var autoRepeaterG = 0
        var autoDropoutB = 0
        var autoDropoutG = 0
        items.forEach { item ->
            val isGirl = item.child.gender == SurveyGender.GIRL
            val isBoy = item.child.gender == SurveyGender.BOY
            if (item.snapshot.isRepeater) {
                if (isGirl) autoRepeaterG++ else if (isBoy) autoRepeaterB++
            }
            if (item.snapshot.educationStatus == SurveyEducationStatus.DROPOUT) {
                if (isGirl) autoDropoutG++ else if (isBoy) autoDropoutB++
            }
        }

        return SurveyDropoutCohortSummary(
            enrolled5YearsAgo = SurveyBgCount(
                boys = ov.enrolled5YearsAgoBoys ?: autoEnrolledB,
                girls = ov.enrolled5YearsAgoGirls ?: autoEnrolledG
            ),
            appearedLastYearFinal = SurveyBgCount(
                boys = ov.appearedLastYearFinalBoys ?: 0,
                girls = ov.appearedLastYearFinalGirls ?: 0
            ),
            repeaters = SurveyBgCount(
                boys = ov.repeaterBoys ?: autoRepeaterB,
                girls = ov.repeaterGirls ?: autoRepeaterG
            ),
            transferred5Years = SurveyBgCount(
                boys = ov.transferred5YearsBoys ?: 0,
                girls = ov.transferred5YearsGirls ?: 0
            ),
            droppedOut = SurveyBgCount(
                boys = ov.droppedOutBoys ?: autoDropoutB,
                girls = ov.droppedOutGirls ?: autoDropoutG
            )
        )
    }

    fun groupByInstitution(
        items: List<SurveyResolvedItem>,
        ownSchoolName: String
    ): List<SurveyInstitutionGroup> {
        val defaultOwn = ownSchoolName.trim().ifBlank { "নিজ বিদ্যালয়" }
        val grouped = items.groupBy { item ->
            when (item.snapshot.educationStatus) {
                SurveyEducationStatus.OWN_SCHOOL ->
                    Pair(item.snapshot.institutionName.trim().ifBlank { defaultOwn }, SurveyEducationStatus.OWN_SCHOOL)
                SurveyEducationStatus.OTHER_SCHOOL ->
                    Pair(item.snapshot.institutionName.trim().ifBlank { "অন্য বিদ্যালয় (নামহীন)" }, SurveyEducationStatus.OTHER_SCHOOL)
                SurveyEducationStatus.NOT_ENROLLED ->
                    Pair("অভর্তি (বিদ্যালয়ের বাইরে)", SurveyEducationStatus.NOT_ENROLLED)
                SurveyEducationStatus.DROPOUT ->
                    Pair("ঝরে পড়া", SurveyEducationStatus.DROPOUT)
                SurveyEducationStatus.HOLD_OR_COMPLETED ->
                    Pair(item.snapshot.institutionName.trim().ifBlank { "ভাসমান / হদিস নেই (Hold)" }, SurveyEducationStatus.HOLD_OR_COMPLETED)
            }
        }
        return grouped.map { (key, groupItems) ->
            SurveyInstitutionGroup(
                institutionName = key.first,
                isOwnSchool = key.second == SurveyEducationStatus.OWN_SCHOOL,
                status = key.second,
                items = groupItems.sortedWith(compareBy({ normalizeClassRank(it.snapshot.classLabel) ?: 99 }, { it.child.name })),
                boys = groupItems.count { it.child.gender == SurveyGender.BOY },
                girls = groupItems.count { it.child.gender == SurveyGender.GIRL },
                other = groupItems.count { it.child.gender != SurveyGender.BOY && it.child.gender != SurveyGender.GIRL }
            )
        }.sortedWith(compareBy<SurveyInstitutionGroup> {
            when (it.status) {
                SurveyEducationStatus.OWN_SCHOOL -> 0
                SurveyEducationStatus.OTHER_SCHOOL -> 1
                SurveyEducationStatus.NOT_ENROLLED -> 2
                SurveyEducationStatus.DROPOUT -> 3
                SurveyEducationStatus.HOLD_OR_COMPLETED -> 4
            }
        }.thenByDescending { it.items.size })
    }

    fun pruneEmptyHouseholds(db: ChildSurveyDatabase): ChildSurveyDatabase {
        val activeHouseholdIds = db.children
            .mapNotNull { it.householdId.trim().takeIf { id -> id.isNotEmpty() } }
            .toSet()
        val keptHouseholds = db.households.filter { it.id in activeHouseholdIds }
        return if (keptHouseholds.size == db.households.size) db else db.copy(households = keptHouseholds)
    }

    fun formatHouseholdSerial(
        config: SurveyYearConfig,
        serialNumber: Int
    ): String {
        val safeNum = serialNumber.coerceAtLeast(1)
        val rawDigits = when (config.householdSerialStyle) {
            SurveyHouseholdSerialStyle.PLAIN_NUMBER,
            SurveyHouseholdSerialStyle.NO_SUFFIX -> safeNum.toString()
            SurveyHouseholdSerialStyle.PADDED_2,
            SurveyHouseholdSerialStyle.KHANA_PREFIX,
            SurveyHouseholdSerialStyle.BARI_PREFIX,
            SurveyHouseholdSerialStyle.CUSTOM_PREFIX -> safeNum.toString().padStart(2, '0')
            SurveyHouseholdSerialStyle.PADDED_3 -> safeNum.toString().padStart(3, '0')
        }
        val numText = if (config.householdSerialUseEnglishDigits) rawDigits else bn(rawDigits)
        return when (config.householdSerialStyle) {
            SurveyHouseholdSerialStyle.PLAIN_NUMBER,
            SurveyHouseholdSerialStyle.PADDED_2,
            SurveyHouseholdSerialStyle.PADDED_3 -> numText
            SurveyHouseholdSerialStyle.KHANA_PREFIX -> "খানা-$numText"
            SurveyHouseholdSerialStyle.BARI_PREFIX -> "বাড়ি-$numText"
            SurveyHouseholdSerialStyle.NO_SUFFIX -> "$numText নং খানা"
            SurveyHouseholdSerialStyle.CUSTOM_PREFIX -> {
                val pfx = config.householdSerialPrefix.trim().ifBlank { "খানা-" }
                "$pfx$numText"
            }
        }
    }

    private fun houseNoSortRank(houseNo: String): Int {
        val ascii = fromBn(houseNo).trim()
        val digits = ascii.takeWhile { it.isDigit() }.ifEmpty {
            ascii.filter { it.isDigit() }
        }
        return digits.toIntOrNull() ?: Int.MAX_VALUE
    }

    fun summarizeHouseholds(
        db: ChildSurveyDatabase,
        items: List<SurveyResolvedItem>,
        config: SurveyYearConfig = db.configForYear(db.activeYear)
    ): List<SurveyHouseholdSummary> {
        val itemsByHh = items.filter { it.child.householdId.isNotBlank() }.groupBy { it.child.householdId }
        val nonEmpty = db.households.mapNotNull { hh ->
            val list = itemsByHh[hh.id].orEmpty()
            if (list.isEmpty()) return@mapNotNull null
            SurveyHouseholdSummary(
                household = hh,
                items = list,
                ownSchoolCount = list.count { it.snapshot.educationStatus == SurveyEducationStatus.OWN_SCHOOL },
                otherSchoolCount = list.count { it.snapshot.educationStatus == SurveyEducationStatus.OTHER_SCHOOL },
                notEnrolledCount = list.count { it.snapshot.educationStatus == SurveyEducationStatus.NOT_ENROLLED },
                dropoutCount = list.count { it.snapshot.educationStatus == SurveyEducationStatus.DROPOUT }
            )
        }
        val ordered = when (config.householdSerialOrder) {
            SurveyHouseholdSerialOrder.ENTRY_ORDER -> nonEmpty
            SurveyHouseholdSerialOrder.VILLAGE_HEAD -> nonEmpty.sortedWith(
                compareBy({ it.household.village.ifBlank { "zzz" } }, { it.household.headName.ifBlank { "zzz" } })
            )
            SurveyHouseholdSerialOrder.HOUSE_NO -> nonEmpty.sortedWith(
                compareBy(
                    { houseNoSortRank(it.household.houseNo) },
                    { it.household.houseNo.ifBlank { "zzz" } },
                    { it.household.village.ifBlank { "zzz" } },
                    { it.household.headName.ifBlank { "zzz" } }
                )
            )
            SurveyHouseholdSerialOrder.HEAD_NAME -> nonEmpty.sortedWith(
                compareBy({ it.household.headName.ifBlank { "zzz" } }, { it.household.village.ifBlank { "zzz" } })
            )
        }
        val start = config.householdSerialStart.coerceIn(1, 99999)
        return ordered.mapIndexed { idx, sum ->
            val num = start + idx
            sum.copy(
                serialNumber = num,
                serialLabel = formatHouseholdSerial(config, num)
            )
        }
    }

    fun buildAuditReport(items: List<SurveyResolvedItem>): SurveyAuditReport {
        return SurveyAuditReport(
            missingDobCount = items.count { it.child.dob.isBlank() && it.snapshot.ageYearsOverride == null },
            unknownGenderCount = items.count { it.child.gender == SurveyGender.UNKNOWN },
            age6PlusNotEnrolledCount = items.count {
                (it.resolvedAgeYears ?: 0) >= 6 &&
                    it.snapshot.educationStatus == SurveyEducationStatus.NOT_ENROLLED
            },
            ownSchoolMissingClassCount = items.count {
                it.snapshot.educationStatus == SurveyEducationStatus.OWN_SCHOOL &&
                    it.snapshot.classLabel.isBlank()
            },
            unlinkedCount = items.count {
                it.snapshot.educationStatus == SurveyEducationStatus.OWN_SCHOOL &&
                    it.child.linkedStudentId.isBlank()
            }
        )
    }

    fun generateSurveyId(existing: List<SurveyChildRecord>): String {
        val used = existing.mapTo(HashSet()) { it.id }
        var n = existing.size + 4400
        while ("srv$n" in used) n++
        return "srv$n"
    }

    fun isSameFamilyParentsAndVillage(
        fatherA: String,
        motherA: String,
        villageA: String,
        fatherB: String,
        motherB: String,
        villageB: String
    ): Boolean {
        val fA = normalizePersonToken(fatherA)
        val fB = normalizePersonToken(fatherB)
        if (fA.isEmpty() || fA != fB) return false
        val mA = normalizePersonToken(motherA)
        val mB = normalizePersonToken(motherB)
        if (mA.isEmpty() || mA != mB) return false
        val vA = normalizePersonToken(villageA)
        val vB = normalizePersonToken(villageB)
        return when {
            vA.isEmpty() && vB.isEmpty() -> true
            vA.isNotEmpty() && vB.isNotEmpty() -> vA == vB
            else -> false
        }
    }

    fun countMatchingFamilyChildren(
        children: List<SurveyChildRecord>,
        fatherName: String,
        motherName: String,
        village: String,
        excludeChildId: String? = null
    ): Int {
        val fTok = normalizePersonToken(fatherName)
        val mTok = normalizePersonToken(motherName)
        if (fTok.isEmpty() || mTok.isEmpty()) return 0
        return children.count { ch ->
            ch.id != excludeChildId && isSameFamilyParentsAndVillage(
                fatherA = ch.fatherName,
                motherA = ch.motherName,
                villageA = ch.village,
                fatherB = fatherName,
                motherB = motherName,
                villageB = village
            )
        }
    }

    fun computeAutoHouseholdMembers(
        children: List<SurveyChildRecord>,
        fatherName: String,
        motherName: String,
        village: String,
        excludeChildId: String? = null,
        includeCurrentChild: Boolean = true
    ): Int {
        val existingSiblings = countMatchingFamilyChildren(
            children = children,
            fatherName = fatherName,
            motherName = motherName,
            village = village,
            excludeChildId = excludeChildId
        )
        val selfCount = if (includeCurrentChild) 1 else 0
        return (2 + existingSiblings + selfCount).coerceIn(1, 50)
    }

    fun findMatchingHouseholdIdByFamily(
        existing: List<SurveyHousehold>,
        children: List<SurveyChildRecord>,
        fatherName: String,
        motherName: String,
        village: String,
        excludeChildId: String? = null
    ): String? {
        val fTok = normalizePersonToken(fatherName)
        val mTok = normalizePersonToken(motherName)
        if (fTok.isEmpty() || mTok.isEmpty()) return null
        val matchedChildHhId = children.firstOrNull { ch ->
            ch.id != excludeChildId &&
                ch.householdId.isNotBlank() &&
                isSameFamilyParentsAndVillage(
                    fatherA = ch.fatherName,
                    motherA = ch.motherName,
                    villageA = ch.village,
                    fatherB = fatherName,
                    motherB = motherName,
                    villageB = village
                )
        }?.householdId
        if (!matchedChildHhId.isNullOrBlank() && existing.any { it.id == matchedChildHhId }) {
            return matchedChildHhId
        }
        return null
    }

    fun findMatchingHouseholdIdForPartialFamily(
        existing: List<SurveyHousehold>,
        children: List<SurveyChildRecord>,
        fatherName: String,
        motherName: String,
        village: String,
        mobile: String
    ): String? {
        findMatchingHouseholdIdByFamily(
            existing = existing,
            children = children,
            fatherName = fatherName,
            motherName = motherName,
            village = village
        )?.let { return it }

        val fTok = normalizePersonToken(fatherName)
        val mTok = normalizePersonToken(motherName)
        val vTok = normalizePersonToken(village)
        val mobTail = fromBn(mobile).filter { it.isDigit() }.takeLast(8)

        // 1. Match via an existing child in a household using partial cues (no conflicting parent)
        val childHh = children.firstOrNull { ch ->
            if (ch.householdId.isBlank() || existing.none { it.id == ch.householdId }) return@firstOrNull false
            val cf = normalizePersonToken(ch.fatherName)
            val cm = normalizePersonToken(ch.motherName)
            val cv = normalizePersonToken(ch.village)
            val cMob = fromBn(ch.mobile).filter { it.isDigit() }.takeLast(8)
            val fatherConflict = fTok.isNotEmpty() && cf.isNotEmpty() && fTok != cf
            val motherConflict = mTok.isNotEmpty() && cm.isNotEmpty() && mTok != cm
            val villageConflict = vTok.isNotEmpty() && cv.isNotEmpty() && vTok != cv
            if (fatherConflict || motherConflict || villageConflict) return@firstOrNull false

            val mobHit = mobTail.length >= 8 && mobTail == cMob
            val singleParentVillageHit = ((fTok.isNotEmpty() && fTok == cf) || (mTok.isNotEmpty() && mTok == cm)) &&
                (vTok.isNotEmpty() && cv.isNotEmpty() && vTok == cv)
            mobHit || singleParentVillageHit
        }?.householdId
        if (!childHh.isNullOrBlank()) return childHh

        // 2. Match directly against household head/mobile/village
        val hhMatch = existing.firstOrNull { hh ->
            val hhHead = normalizePersonToken(hh.headName)
            val hhVil = normalizePersonToken(hh.village)
            val hhMob = fromBn(hh.mobile).filter { it.isDigit() }.takeLast(8)
            val villageConflict = vTok.isNotEmpty() && hhVil.isNotEmpty() && vTok != hhVil
            if (villageConflict) return@firstOrNull false
            val mobHit = mobTail.length >= 8 && mobTail == hhMob &&
                (fTok.isEmpty() || hhHead.isEmpty() || fTok == hhHead || mTok == hhHead)
            val headHit = (fTok.isNotEmpty() && fTok == hhHead || mTok.isNotEmpty() && mTok == hhHead) &&
                (vTok.isNotEmpty() && hhVil.isNotEmpty() && vTok == hhVil)
            mobHit || headHit
        }
        return hhMatch?.id
    }

    fun findOrCreateHouseholdId(
        existing: List<SurveyHousehold>,
        fatherName: String,
        motherName: String,
        mobile: String,
        village: String,
        children: List<SurveyChildRecord> = emptyList()
    ): String {
        val familyMatchedHhId = findMatchingHouseholdIdByFamily(
            existing = existing,
            children = children,
            fatherName = fatherName,
            motherName = motherName,
            village = village
        )
        if (familyMatchedHhId != null) return familyMatchedHhId

        val fTok = normalizePersonToken(fatherName)
        val mTok = normalizePersonToken(motherName)
        val mobDigits = fromBn(mobile).filter { it.isDigit() }.takeLast(8)
        val vTok = normalizePersonToken(village)

        val matched = existing.firstOrNull { hh ->
            val hhMob = fromBn(hh.mobile).filter { it.isDigit() }.takeLast(8)
            val hhHead = normalizePersonToken(hh.headName)
            val hhVil = normalizePersonToken(hh.village)
            val sameMob = mobDigits.length >= 8 && mobDigits == hhMob
            val sameParent = fTok.isNotEmpty() && fTok == hhHead && (vTok.isEmpty() || hhVil.isEmpty() || vTok == hhVil)
            when {
                sameMob && fTok.isNotEmpty() && hhHead.isNotEmpty() -> sameParent || hhHead == mTok
                sameMob -> true
                sameParent && mobDigits.isEmpty() -> true
                else -> false
            }
        }
        if (matched != null) return matched.id
        val used = existing.mapTo(HashSet()) { it.id }
        var idx = existing.size + 1
        while ("hh_${idx.toString().padStart(4, '0')}" in used) idx++
        return "hh_${idx.toString().padStart(4, '0')}"
    }

    fun formatPctBn(pct: Double?): String {
        if (pct == null || !pct.isFinite()) return "-"
        val rounded = (pct * 10.0).roundToInt() / 10.0
        val str = if (rounded % 1.0 == 0.0) "${rounded.toInt()}%" else "$rounded%"
        return bn(str)
    }

    fun generateFormerStudentId(existing: List<SurveyFormerStudent>): String {
        val used = existing.mapTo(HashSet()) { it.id }
        var idx = existing.size + 1
        while ("frm_${idx.toString().padStart(4, '0')}" in used) idx++
        return "frm_${idx.toString().padStart(4, '0')}"
    }

    fun missingFormerStudentFieldLabels(f: SurveyFormerStudent): List<String> = buildList {
        if (f.fatherName.isBlank()) add("পিতা")
        if (f.motherName.isBlank()) add("মাতা")
        if (f.village.isBlank() && f.addressNote.isBlank()) add("গ্রাম/ঠিকানা")
        if (f.mobile.isBlank() && f.birthRegNo.isBlank()) add("মোবাইল/নিবন্ধন")
        if (f.lastClassLabel.isBlank()) add("শ্রেণি")
        if (f.exitYear.isBlank()) add("সেশন")
    }

    fun isFormerStudentPartial(f: SurveyFormerStudent): Boolean =
        missingFormerStudentFieldLabels(f).isNotEmpty()

    private fun normalizeSurveyDobToken(rawDob: String): String {
        val trimmed = fromBn(rawDob).trim()
        if (trimmed.isEmpty()) return ""
        return parseSurveyDate(trimmed)?.toAsciiDdMmYyyy() ?: trimmed
    }

    private fun normalizeValidBrnDigits(rawBrn: String): String {
        val digits = fromBn(rawBrn).filter { it.isDigit() }
        return if (digits.length >= 10 && digits.toSet().size > 1) digits else ""
    }

    private fun normalizeRollToken(rawRoll: String): String {
        val clean = fromBn(rawRoll).trim().lowercase(Locale.ROOT)
        if (clean.isEmpty()) return ""
        val digitsOnly = clean.filter { it.isDigit() }
        return if (digitsOnly.length == clean.length) {
            digitsOnly.trimStart('0').ifEmpty { "0" }
        } else {
            clean
        }
    }

    private fun resolveStudentEnglishName(student: Student): String {
        val candidate = listOf(
            student.x["NAME_EN"],
            student.x["nameEn"],
            student.x["name_en"],
            student.x["ENGLISH_NAME"]
        ).firstOrNull { !it.isNullOrBlank() }?.trim().orEmpty()
        return candidate
    }

    internal class FormerStudentIdAllocator(existing: List<SurveyFormerStudent>) {
        private val used = existing.mapTo(HashSet(existing.size * 2 + 16)) { it.id }
        private var nextIdx = existing.size + 1

        fun nextId(): String {
            while (true) {
                val cand = "frm_${nextIdx.toString().padStart(4, '0')}"
                nextIdx++
                if (used.add(cand)) return cand
            }
        }
    }

    internal class FormerStudentMatchIndex(initial: List<SurveyFormerStudent>) {
        private class IndexedEntry(
            val orderIndex: Int,
            val record: SurveyFormerStudent,
            val linkedId: String,
            val brnDigits: String,
            val nTok: String,
            val nEnTok: String,
            val fTok: String,
            val fEnTok: String,
            val mTok: String,
            val mEnTok: String,
            val mobTail: String,
            val dobNorm: String,
            val vTok: String,
            val yrDigits: String,
            val rollNorm: String,
            val clsRank: Int?,
            var active: Boolean = true
        )

        private var seq = 0
        private val byId = HashMap<String, IndexedEntry>(initial.size * 2 + 16)
        private val byLinkedId = HashMap<String, IndexedEntry>(initial.size + 16)
        private val byBrn = HashMap<String, IndexedEntry>(initial.size + 16)
        private val byNameToken = HashMap<String, MutableList<IndexedEntry>>(initial.size * 2 + 16)

        init {
            initial.forEach { addOrUpdate(it) }
        }

        private fun indexEntry(record: SurveyFormerStudent, orderIndex: Int): IndexedEntry = IndexedEntry(
            orderIndex = orderIndex,
            record = record,
            linkedId = record.linkedStudentId.trim(),
            brnDigits = normalizeValidBrnDigits(record.birthRegNo),
            nTok = normalizePersonToken(record.name),
            nEnTok = normalizePersonToken(record.nameEn.lowercase(Locale.ROOT)),
            fTok = normalizePersonToken(record.fatherName),
            fEnTok = normalizePersonToken(record.fatherEn.lowercase(Locale.ROOT)),
            mTok = normalizePersonToken(record.motherName),
            mEnTok = normalizePersonToken(record.motherEn.lowercase(Locale.ROOT)),
            mobTail = fromBn(record.mobile).filter { it.isDigit() }.takeLast(8),
            dobNorm = normalizeSurveyDobToken(record.dob),
            vTok = normalizePersonToken(record.village),
            yrDigits = fromBn(record.exitYear).filter { it.isDigit() },
            rollNorm = normalizeRollToken(record.lastRollNo),
            clsRank = normalizeClassRank(record.lastClassLabel)
        )

        fun addOrUpdate(record: SurveyFormerStudent) {
            val prev = byId[record.id]
            val orderIndex = if (prev != null) {
                prev.active = false
                if (prev.linkedId.isNotEmpty() && byLinkedId[prev.linkedId] === prev) {
                    byLinkedId.remove(prev.linkedId)
                }
                if (prev.brnDigits.isNotEmpty() && byBrn[prev.brnDigits] === prev) {
                    byBrn.remove(prev.brnDigits)
                }
                prev.orderIndex
            } else {
                seq++
            }
            val entry = indexEntry(record, orderIndex)
            byId[record.id] = entry
            if (entry.linkedId.isNotEmpty()) {
                byLinkedId.putIfAbsent(entry.linkedId, entry)
                if (prev != null && prev.linkedId == entry.linkedId) {
                    byLinkedId[entry.linkedId] = entry
                }
            }
            if (entry.brnDigits.isNotEmpty()) {
                if (prev != null && prev.brnDigits == entry.brnDigits) {
                    byBrn[entry.brnDigits] = entry
                } else {
                    byBrn.putIfAbsent(entry.brnDigits, entry)
                }
            }
            if (entry.nTok.isNotEmpty()) {
                byNameToken.getOrPut(entry.nTok) { mutableListOf() }.add(entry)
            }
            if (entry.nEnTok.isNotEmpty() && entry.nEnTok != entry.nTok) {
                byNameToken.getOrPut(entry.nEnTok) { mutableListOf() }.add(entry)
            }
        }

        fun findMatch(
            name: String,
            fatherName: String,
            birthRegNo: String,
            linkedStudentId: String = "",
            motherName: String = "",
            mobile: String = "",
            dob: String = "",
            village: String = "",
            exitYear: String = "",
            nameEn: String = "",
            fatherEn: String = "",
            motherEn: String = "",
            lastClassLabel: String = "",
            lastRollNo: String = ""
        ): SurveyFormerStudent? {
            if (linkedStudentId.isNotBlank()) {
                byLinkedId[linkedStudentId.trim()]?.takeIf { it.active }?.let { return it.record }
            }
            val brnDigits = normalizeValidBrnDigits(birthRegNo)
            if (brnDigits.isNotEmpty()) {
                byBrn[brnDigits]?.takeIf { it.active }?.let { return it.record }
            }
            val nTok = normalizePersonToken(name)
            val nEnTok = normalizePersonToken(nameEn.ifBlank { name }.lowercase(Locale.ROOT))
            if (nTok.isEmpty() && nEnTok.isEmpty()) return null

            val bucket1 = if (nTok.isNotEmpty()) byNameToken[nTok] else null
            val bucket2 = if (nEnTok.isNotEmpty() && nEnTok != nTok) byNameToken[nEnTok] else null
            if (bucket1.isNullOrEmpty() && bucket2.isNullOrEmpty()) return null

            val candidates = ArrayList<IndexedEntry>((bucket1?.size ?: 0) + (bucket2?.size ?: 0))
            if (!bucket1.isNullOrEmpty()) {
                for (e in bucket1) {
                    if (e.active) candidates.add(e)
                }
            }
            if (!bucket2.isNullOrEmpty()) {
                for (e in bucket2) {
                    if (e.active && (bucket1 == null || !candidates.contains(e))) {
                        candidates.add(e)
                    }
                }
            }
            if (candidates.isEmpty()) return null
            if (candidates.size > 1) {
                candidates.sortBy { it.orderIndex }
            }

            val fTok = normalizePersonToken(fatherName)
            val fEnTok = normalizePersonToken(fatherEn.lowercase(Locale.ROOT))
            val mTok = normalizePersonToken(motherName)
            val mEnTok = normalizePersonToken(motherEn.lowercase(Locale.ROOT))
            val mobTail = fromBn(mobile).filter { it.isDigit() }.takeLast(8)
            val dobNorm = normalizeSurveyDobToken(dob)
            val vTok = normalizePersonToken(village)
            val yrDigits = fromBn(exitYear).filter { it.isDigit() }
            val rollNorm = normalizeRollToken(lastRollNo)
            val clsRank = normalizeClassRank(lastClassLabel)

            var bestRecord: SurveyFormerStudent? = null
            var bestScore = Int.MIN_VALUE
            for (c in candidates) {
                val brnConflict = brnDigits.isNotEmpty() && c.brnDigits.isNotEmpty() && brnDigits != c.brnDigits
                if (brnConflict) continue

                val fatherMatchBn = fTok.isNotEmpty() && c.fTok.isNotEmpty() && fTok == c.fTok
                val fatherMatchEn = fEnTok.isNotEmpty() && c.fEnTok.isNotEmpty() && fEnTok == c.fEnTok
                val fatherMatch = fatherMatchBn || fatherMatchEn
                val fatherConflict = (fTok.isNotEmpty() && c.fTok.isNotEmpty() && fTok != c.fTok && !fatherMatchEn) ||
                    (fEnTok.isNotEmpty() && c.fEnTok.isNotEmpty() && fEnTok != c.fEnTok && !fatherMatchBn)

                val motherMatchBn = mTok.isNotEmpty() && c.mTok.isNotEmpty() && mTok == c.mTok
                val motherMatchEn = mEnTok.isNotEmpty() && c.mEnTok.isNotEmpty() && mEnTok == c.mEnTok
                val motherMatch = motherMatchBn || motherMatchEn
                val motherConflict = (mTok.isNotEmpty() && c.mTok.isNotEmpty() && mTok != c.mTok && !motherMatchEn) ||
                    (mEnTok.isNotEmpty() && c.mEnTok.isNotEmpty() && mEnTok != c.mEnTok && !motherMatchBn)

                val dobConflict = dobNorm.isNotEmpty() && c.dobNorm.isNotEmpty() && dobNorm != c.dobNorm
                if (fatherConflict || motherConflict || dobConflict) continue

                val mobMatch = mobTail.length >= 8 && c.mobTail.length >= 8 && mobTail == c.mobTail
                val dobMatch = dobNorm.isNotEmpty() && c.dobNorm.isNotEmpty() && dobNorm == c.dobNorm
                val villageMatch = vTok.isNotEmpty() && c.vTok.isNotEmpty() && vTok == c.vTok
                val villageConflict = vTok.isNotEmpty() && c.vTok.isNotEmpty() && vTok != c.vTok
                val yearMatch = yrDigits.isNotEmpty() && c.yrDigits.isNotEmpty() && yrDigits == c.yrDigits
                val yearConflict = yrDigits.isNotEmpty() && c.yrDigits.isNotEmpty() && yrDigits != c.yrDigits
                val sameClassOrBlank = clsRank == null || c.clsRank == null || clsRank == c.clsRank
                val rollMatch = rollNorm.isNotEmpty() && c.rollNorm.isNotEmpty() && sameClassOrBlank && rollNorm == c.rollNorm
                val rollConflict = (yearMatch || (yrDigits.isEmpty() && c.yrDigits.isEmpty())) &&
                    sameClassOrBlank && rollNorm.isNotEmpty() && c.rollNorm.isNotEmpty() && rollNorm != c.rollNorm

                val hasStrongSecondaryMatch = (fatherMatch && (!villageConflict || motherMatch || mobMatch || dobMatch)) ||
                    (motherMatch && (!villageConflict || mobMatch || dobMatch)) ||
                    mobMatch ||
                    dobMatch
                if ((rollConflict || yearConflict) && !hasStrongSecondaryMatch) {
                    continue
                }
                if (villageConflict && !mobMatch && !dobMatch && !(fatherMatch && motherMatch)) {
                    continue
                }

                val noSecondaryInfoEitherSide = fTok.isEmpty() && c.fTok.isEmpty() &&
                    fEnTok.isEmpty() && c.fEnTok.isEmpty() &&
                    mTok.isEmpty() && c.mTok.isEmpty() &&
                    mEnTok.isEmpty() && c.mEnTok.isEmpty() &&
                    mobTail.isEmpty() && c.mobTail.isEmpty() &&
                    dobNorm.isEmpty() && c.dobNorm.isEmpty() &&
                    vTok.isEmpty() && c.vTok.isEmpty() &&
                    !yearConflict && !rollConflict

                val parentPairMatch = fatherMatch && motherMatch && (!villageConflict || dobMatch || mobMatch)
                val accepted = parentPairMatch ||
                    (fatherMatch && !villageConflict) ||
                    (motherMatch && !villageConflict) ||
                    mobMatch ||
                    dobMatch ||
                    (yearMatch && rollMatch && !villageConflict) ||
                    (villageMatch && (fTok.isEmpty() || c.fTok.isEmpty())) ||
                    (yearMatch && fTok.isEmpty() && c.fTok.isEmpty() && mTok.isEmpty() && c.mTok.isEmpty() && !villageConflict) ||
                    noSecondaryInfoEitherSide

                if (!accepted) continue

                var score = 0
                if (fatherMatch) score += 10
                if (motherMatch) score += 8
                if (mobMatch) score += 8
                if (dobMatch) score += 6
                if (villageMatch) score += 6
                if (rollMatch) score += 5
                if (yearMatch) score += 2
                if (score > bestScore) {
                    bestScore = score
                    bestRecord = c.record
                }
            }
            return bestRecord
        }
    }

    internal class CurrentActiveMatchIndex(
        db: ChildSurveyDatabase,
        targetSurveyYear: Int,
        students: List<Student>,
        settings: Settings
    ) {
        private class IndexedActiveEntry(
            val priority: Int,
            val sourceLabelBn: String,
            val matchedName: String,
            val brnDigits: String,
            val nTok: String,
            val nEnTok: String,
            val fTok: String,
            val fEnTok: String,
            val mTok: String,
            val mEnTok: String,
            val dobNorm: String,
            val mobTail: String,
            val vTok: String
        )

        private val byBrn = HashMap<String, MutableList<IndexedActiveEntry>>(students.size + db.children.size + 16)
        private val byNameToken = HashMap<String, MutableList<IndexedActiveEntry>>((students.size + db.children.size) * 2 + 16)

        init {
            var order = 0
            students.forEach { st ->
                val clsLabel = surveyClassLabelForStudent(st.cls, settings)
                val cName = st.name
                val cNameEn = resolveStudentEnglishName(st)
                val entry = IndexedActiveEntry(
                    priority = order++,
                    sourceLabelBn = "বর্তমান শিক্ষার্থী ($clsLabel)",
                    matchedName = cName,
                    brnDigits = normalizeValidBrnDigits(resolveStudentBirthRegNo(st, settings)),
                    nTok = normalizePersonToken(cName),
                    nEnTok = normalizePersonToken(cNameEn.lowercase(Locale.ROOT)),
                    fTok = normalizePersonToken(StudentProfileHelper.resolveFatherName(st, settings)),
                    fEnTok = "",
                    mTok = normalizePersonToken(StudentProfileHelper.resolveMotherName(st, settings)),
                    mEnTok = "",
                    dobNorm = normalizeSurveyDobToken(StudentProfileHelper.resolveDob(st, settings)),
                    mobTail = fromBn(st.mobile).filter { it.isDigit() }.takeLast(8),
                    vTok = normalizePersonToken(st.village)
                )
                indexEntry(entry)
            }

            if (db.children.isNotEmpty()) {
                val hhById = db.households.associateBy { it.id }
                val snapByChildYear = HashMap<String, SurveyYearSnapshot>(db.snapshots.size + 8)
                val latestSnapByChild = HashMap<String, SurveyYearSnapshot>(db.snapshots.size + 8)
                for (s in db.snapshots) {
                    if (s.surveyYear == targetSurveyYear) {
                        snapByChildYear[s.childId] = s
                    }
                    val prev = latestSnapByChild[s.childId]
                    if (prev == null || s.surveyYear >= prev.surveyYear) {
                        latestSnapByChild[s.childId] = s
                    }
                }
                db.children.forEach { child ->
                    val snap = snapByChildYear[child.id] ?: latestSnapByChild[child.id]
                    if (snap?.educationStatus == SurveyEducationStatus.HOLD_OR_COMPLETED) {
                        return@forEach
                    }
                    val hh = child.householdId.takeIf { it.isNotBlank() }?.let { hhById[it] }
                    val statusLabel = snap?.educationStatus?.shortBn ?: "জরিপ তালিকা"
                    val entry = IndexedActiveEntry(
                        priority = order++,
                        sourceLabelBn = "বর্তমান জরিপের শিশু ($statusLabel)",
                        matchedName = child.name,
                        brnDigits = normalizeValidBrnDigits(child.birthRegNo),
                        nTok = normalizePersonToken(child.name),
                        nEnTok = normalizePersonToken(child.nameEn.lowercase(Locale.ROOT)),
                        fTok = normalizePersonToken(child.fatherName),
                        fEnTok = normalizePersonToken(child.fatherEn.lowercase(Locale.ROOT)),
                        mTok = normalizePersonToken(child.motherName),
                        mEnTok = normalizePersonToken(child.motherEn.lowercase(Locale.ROOT)),
                        dobNorm = normalizeSurveyDobToken(child.dob),
                        mobTail = fromBn(child.mobile.ifBlank { hh?.mobile.orEmpty() }).filter { it.isDigit() }.takeLast(8),
                        vTok = normalizePersonToken(child.village.ifBlank { hh?.village.orEmpty() })
                    )
                    indexEntry(entry)
                }
            }
        }

        private fun indexEntry(entry: IndexedActiveEntry) {
            if (entry.brnDigits.isNotEmpty()) {
                byBrn.getOrPut(entry.brnDigits) { mutableListOf() }.add(entry)
            }
            if (entry.nTok.isNotEmpty()) {
                byNameToken.getOrPut(entry.nTok) { mutableListOf() }.add(entry)
            }
            if (entry.nEnTok.isNotEmpty() && entry.nEnTok != entry.nTok) {
                byNameToken.getOrPut(entry.nEnTok) { mutableListOf() }.add(entry)
            }
        }

        fun findMatch(
            name: String,
            nameEn: String = "",
            fatherName: String = "",
            fatherEn: String = "",
            motherName: String = "",
            motherEn: String = "",
            dob: String = "",
            birthRegNo: String = "",
            mobile: String = "",
            village: String = ""
        ): SurveyFormerCurrentMatch? {
            val brnDigits = normalizeValidBrnDigits(birthRegNo)
            if (brnDigits.isNotEmpty()) {
                byBrn[brnDigits]?.firstOrNull()?.let { hit ->
                    return SurveyFormerCurrentMatch(
                        sourceLabelBn = hit.sourceLabelBn,
                        matchedName = hit.matchedName,
                        reasonBn = "জন্মনিবন্ধন নং মিলেছে"
                    )
                }
            }
            val nTok = normalizePersonToken(name)
            val nEnTok = normalizePersonToken(nameEn.ifBlank { name }.lowercase(Locale.ROOT))
            if (nTok.isEmpty() && nEnTok.isEmpty()) return null

            val bucket1 = if (nTok.isNotEmpty()) byNameToken[nTok] else null
            val bucket2 = if (nEnTok.isNotEmpty() && nEnTok != nTok) byNameToken[nEnTok] else null
            if (bucket1.isNullOrEmpty() && bucket2.isNullOrEmpty()) return null

            val candidates = ArrayList<IndexedActiveEntry>((bucket1?.size ?: 0) + (bucket2?.size ?: 0))
            if (!bucket1.isNullOrEmpty()) candidates.addAll(bucket1)
            if (!bucket2.isNullOrEmpty()) {
                for (e in bucket2) {
                    if (bucket1 == null || !candidates.contains(e)) candidates.add(e)
                }
            }
            if (candidates.size > 1) {
                candidates.sortBy { it.priority }
            }

            val fTok = normalizePersonToken(fatherName)
            val fEnTok = normalizePersonToken(fatherEn.lowercase(Locale.ROOT))
            val mTok = normalizePersonToken(motherName)
            val mEnTok = normalizePersonToken(motherEn.lowercase(Locale.ROOT))
            val mobTail = fromBn(mobile).filter { it.isDigit() }.takeLast(8)
            val dobNorm = normalizeSurveyDobToken(dob)
            val vTok = normalizePersonToken(village)
            val noCandidateCues = fTok.isEmpty() && fEnTok.isEmpty() &&
                mTok.isEmpty() && mEnTok.isEmpty() &&
                dobNorm.isEmpty() && mobTail.isEmpty()

            for (c in candidates) {
                if (brnDigits.isNotEmpty() && c.brnDigits.isNotEmpty()) {
                    // Both sides have non-empty differing BRN -> cannot match on name alone
                    continue
                }
                val fatherMatchBn = fTok.isNotEmpty() && c.fTok.isNotEmpty() && fTok == c.fTok
                val fatherMatchEn = fEnTok.isNotEmpty() && c.fEnTok.isNotEmpty() && fEnTok == c.fEnTok
                val fatherMatch = fatherMatchBn || fatherMatchEn
                val fatherConflict = (fTok.isNotEmpty() && c.fTok.isNotEmpty() && fTok != c.fTok && !fatherMatchEn) ||
                    (fEnTok.isNotEmpty() && c.fEnTok.isNotEmpty() && fEnTok != c.fEnTok && !fatherMatchBn)

                val motherMatchBn = mTok.isNotEmpty() && c.mTok.isNotEmpty() && mTok == c.mTok
                val motherMatchEn = mEnTok.isNotEmpty() && c.mEnTok.isNotEmpty() && mEnTok == c.mEnTok
                val motherMatch = motherMatchBn || motherMatchEn
                val motherConflict = (mTok.isNotEmpty() && c.mTok.isNotEmpty() && mTok != c.mTok && !motherMatchEn) ||
                    (mEnTok.isNotEmpty() && c.mEnTok.isNotEmpty() && mEnTok != c.mEnTok && !motherMatchBn)

                val dobConflict = dobNorm.isNotEmpty() && c.dobNorm.isNotEmpty() && dobNorm != c.dobNorm
                if (fatherConflict || motherConflict || dobConflict) continue

                val dobMatch = dobNorm.isNotEmpty() && c.dobNorm.isNotEmpty() && dobNorm == c.dobNorm
                val mobMatch = mobTail.length >= 8 && c.mobTail.length >= 8 && mobTail == c.mobTail
                val villageMatch = vTok.isNotEmpty() && c.vTok.isNotEmpty() && vTok == c.vTok
                val villageConflict = vTok.isNotEmpty() && c.vTok.isNotEmpty() && vTok != c.vTok
                if (villageConflict && !dobMatch && !mobMatch && !(fatherMatch && motherMatch)) continue

                val reason = when {
                    fatherMatch && motherMatch && villageMatch -> "নাম, পিতা-মাতা ও গ্রাম মিলেছে"
                    fatherMatch && motherMatch -> "নাম ও পিতা-মাতা মিলেছে"
                    fatherMatch && villageMatch -> "নাম, পিতা ও গ্রাম মিলেছে"
                    fatherMatch -> "নাম ও পিতার নাম মিলেছে"
                    dobMatch -> "নাম ও জন্মতারিখ মিলেছে"
                    motherMatch && villageMatch -> "নাম, মাতা ও গ্রাম মিলেছে"
                    motherMatch -> "নাম ও মাতার নাম মিলেছে"
                    mobMatch -> "নাম ও মোবাইল নম্বর মিলেছে"
                    villageMatch && noCandidateCues -> "নাম ও গ্রাম মিলেছে"
                    else -> null
                }
                if (reason != null) {
                    return SurveyFormerCurrentMatch(
                        sourceLabelBn = c.sourceLabelBn,
                        matchedName = c.matchedName,
                        reasonBn = reason
                    )
                }
            }
            return null
        }
    }

    fun findMatchingFormerStudent(
        existing: List<SurveyFormerStudent>,
        name: String,
        fatherName: String,
        birthRegNo: String,
        linkedStudentId: String = "",
        motherName: String = "",
        mobile: String = "",
        dob: String = "",
        village: String = "",
        exitYear: String = "",
        nameEn: String = "",
        fatherEn: String = "",
        motherEn: String = "",
        lastClassLabel: String = "",
        lastRollNo: String = ""
    ): SurveyFormerStudent? {
        if (existing.isEmpty()) return null
        if (linkedStudentId.isNotBlank()) {
            existing.firstOrNull { it.linkedStudentId == linkedStudentId }?.let { return it }
        }
        val brnDigits = normalizeValidBrnDigits(birthRegNo)
        if (brnDigits.isNotEmpty()) {
            existing.firstOrNull { f ->
                val fBrn = normalizeValidBrnDigits(f.birthRegNo)
                fBrn.isNotEmpty() && fBrn == brnDigits
            }?.let { return it }
        }
        val nTok = normalizePersonToken(name)
        val nEnTok = normalizePersonToken(nameEn.ifBlank { name }.lowercase(Locale.ROOT))
        if (nTok.isEmpty() && nEnTok.isEmpty()) return null

        val fTok = normalizePersonToken(fatherName)
        val fEnTok = normalizePersonToken(fatherEn.lowercase(Locale.ROOT))
        val mTok = normalizePersonToken(motherName)
        val mEnTok = normalizePersonToken(motherEn.lowercase(Locale.ROOT))
        val mobTail = fromBn(mobile).filter { it.isDigit() }.takeLast(8)
        val dobNorm = normalizeSurveyDobToken(dob)
        val vTok = normalizePersonToken(village)
        val yrDigits = fromBn(exitYear).filter { it.isDigit() }
        val rollNorm = normalizeRollToken(lastRollNo)
        val clsRank = normalizeClassRank(lastClassLabel)

        val nameMatches = existing.filter { f ->
            val fnTok = normalizePersonToken(f.name)
            val fEnNameTok = normalizePersonToken(f.nameEn.lowercase(Locale.ROOT))
            (nTok.isNotEmpty() && (fnTok == nTok || (fEnNameTok.isNotEmpty() && fEnNameTok == nTok))) ||
                (nEnTok.isNotEmpty() && (fEnNameTok == nEnTok || (fnTok.isNotEmpty() && fnTok == nEnTok)))
        }
        if (nameMatches.isEmpty()) return null

        return nameMatches.mapNotNull { f ->
            val cfBrn = normalizeValidBrnDigits(f.birthRegNo)
            val brnConflict = brnDigits.isNotEmpty() && cfBrn.isNotEmpty() && brnDigits != cfBrn
            if (brnConflict) return@mapNotNull null

            val cfTok = normalizePersonToken(f.fatherName)
            val cfEnTok = normalizePersonToken(f.fatherEn.lowercase(Locale.ROOT))
            val cmTok = normalizePersonToken(f.motherName)
            val cmEnTok = normalizePersonToken(f.motherEn.lowercase(Locale.ROOT))
            val cmobTail = fromBn(f.mobile).filter { it.isDigit() }.takeLast(8)
            val cdobNorm = normalizeSurveyDobToken(f.dob)
            val cvTok = normalizePersonToken(f.village)
            val cyrDigits = fromBn(f.exitYear).filter { it.isDigit() }
            val cRollNorm = normalizeRollToken(f.lastRollNo)
            val cClsRank = normalizeClassRank(f.lastClassLabel)

            val fatherMatchBn = fTok.isNotEmpty() && cfTok.isNotEmpty() && fTok == cfTok
            val fatherMatchEn = fEnTok.isNotEmpty() && cfEnTok.isNotEmpty() && fEnTok == cfEnTok
            val fatherMatch = fatherMatchBn || fatherMatchEn
            val fatherConflict = (fTok.isNotEmpty() && cfTok.isNotEmpty() && fTok != cfTok && !fatherMatchEn) ||
                (fEnTok.isNotEmpty() && cfEnTok.isNotEmpty() && fEnTok != cfEnTok && !fatherMatchBn)

            val motherMatchBn = mTok.isNotEmpty() && cmTok.isNotEmpty() && mTok == cmTok
            val motherMatchEn = mEnTok.isNotEmpty() && cmEnTok.isNotEmpty() && mEnTok == cmEnTok
            val motherMatch = motherMatchBn || motherMatchEn
            val motherConflict = (mTok.isNotEmpty() && cmTok.isNotEmpty() && mTok != cmTok && !motherMatchEn) ||
                (mEnTok.isNotEmpty() && cmEnTok.isNotEmpty() && mEnTok != cmEnTok && !motherMatchBn)

            val dobConflict = dobNorm.isNotEmpty() && cdobNorm.isNotEmpty() && dobNorm != cdobNorm
            if (fatherConflict || motherConflict || dobConflict) return@mapNotNull null

            val mobMatch = mobTail.length >= 8 && cmobTail.length >= 8 && mobTail == cmobTail
            val dobMatch = dobNorm.isNotEmpty() && cdobNorm.isNotEmpty() && dobNorm == cdobNorm
            val villageMatch = vTok.isNotEmpty() && cvTok.isNotEmpty() && vTok == cvTok
            val villageConflict = vTok.isNotEmpty() && cvTok.isNotEmpty() && vTok != cvTok
            val yearMatch = yrDigits.isNotEmpty() && cyrDigits.isNotEmpty() && yrDigits == cyrDigits
            val yearConflict = yrDigits.isNotEmpty() && cyrDigits.isNotEmpty() && yrDigits != cyrDigits
            val sameClassOrBlank = clsRank == null || cClsRank == null || clsRank == cClsRank
            val rollMatch = rollNorm.isNotEmpty() && cRollNorm.isNotEmpty() && sameClassOrBlank && rollNorm == cRollNorm
            val rollConflict = (yearMatch || (yrDigits.isEmpty() && cyrDigits.isEmpty())) &&
                sameClassOrBlank && rollNorm.isNotEmpty() && cRollNorm.isNotEmpty() && rollNorm != cRollNorm

            val hasStrongSecondaryMatch = (fatherMatch && (!villageConflict || motherMatch || mobMatch || dobMatch)) ||
                (motherMatch && (!villageConflict || mobMatch || dobMatch)) ||
                mobMatch ||
                dobMatch
            if ((rollConflict || yearConflict) && !hasStrongSecondaryMatch) {
                return@mapNotNull null
            }
            if (villageConflict && !mobMatch && !dobMatch && !(fatherMatch && motherMatch)) {
                return@mapNotNull null
            }

            val noSecondaryInfoEitherSide = fTok.isEmpty() && cfTok.isEmpty() &&
                fEnTok.isEmpty() && cfEnTok.isEmpty() &&
                mTok.isEmpty() && cmTok.isEmpty() &&
                mEnTok.isEmpty() && cmEnTok.isEmpty() &&
                mobTail.isEmpty() && cmobTail.isEmpty() &&
                dobNorm.isEmpty() && cdobNorm.isEmpty() &&
                vTok.isEmpty() && cvTok.isEmpty() &&
                !yearConflict && !rollConflict

            val parentPairMatch = fatherMatch && motherMatch && (!villageConflict || dobMatch || mobMatch)
            val accepted = parentPairMatch ||
                (fatherMatch && !villageConflict) ||
                (motherMatch && !villageConflict) ||
                mobMatch ||
                dobMatch ||
                (yearMatch && rollMatch && !villageConflict) ||
                (villageMatch && (fTok.isEmpty() || cfTok.isEmpty())) ||
                (yearMatch && fTok.isEmpty() && cfTok.isEmpty() && mTok.isEmpty() && cmTok.isEmpty() && !villageConflict) ||
                noSecondaryInfoEitherSide

            if (!accepted) return@mapNotNull null

            var score = 0
            if (fatherMatch) score += 10
            if (motherMatch) score += 8
            if (mobMatch) score += 8
            if (dobMatch) score += 6
            if (villageMatch) score += 6
            if (rollMatch) score += 5
            if (yearMatch) score += 2
            f to score
        }.maxByOrNull { it.second }?.first
    }

    fun findCurrentActiveMatchForFormerImport(
        db: ChildSurveyDatabase,
        targetSurveyYear: Int,
        students: List<Student>,
        settings: Settings,
        name: String,
        nameEn: String = "",
        fatherName: String = "",
        fatherEn: String = "",
        motherName: String = "",
        motherEn: String = "",
        dob: String = "",
        birthRegNo: String = "",
        mobile: String = "",
        village: String = ""
    ): SurveyFormerCurrentMatch? = CurrentActiveMatchIndex(
        db = db,
        targetSurveyYear = targetSurveyYear,
        students = students,
        settings = settings
    ).findMatch(
        name = name,
        nameEn = nameEn,
        fatherName = fatherName,
        fatherEn = fatherEn,
        motherName = motherName,
        motherEn = motherEn,
        dob = dob,
        birthRegNo = birthRegNo,
        mobile = mobile,
        village = village
    )

    fun formerStudentFromArchivedLeaver(
        leaver: ArchivedStudentRecord,
        settings: Settings,
        existing: List<SurveyFormerStudent>,
        fallbackYear: String = ""
    ): SurveyFormerStudent {
        val st = leaver.student
        val father = StudentProfileHelper.resolveFatherName(st, settings)
        val mother = StudentProfileHelper.resolveMotherName(st, settings)
        val dob = StudentProfileHelper.resolveDob(st, settings)
        val brn = resolveStudentBirthRegNo(st, settings)
        val matchedExisting = findMatchingFormerStudent(
            existing = existing,
            name = st.name,
            fatherName = father,
            birthRegNo = brn,
            linkedStudentId = st.id,
            motherName = mother,
            mobile = st.mobile,
            dob = dob,
            village = st.village,
            exitYear = leaver.exitYear.ifBlank { fallbackYear }
        )
        return SurveyFormerStudent(
            id = matchedExisting?.id ?: generateFormerStudentId(existing),
            name = st.name.trim(),
            fatherName = father,
            motherName = mother,
            dob = dob,
            birthRegNo = brn,
            gender = resolveStudentGender(st),
            specialNeeds = resolveStudentSpecialNeeds(st),
            religion = st.religion.ifBlank { "ইসলাম" },
            village = st.village.trim(),
            post = st.post.trim(),
            union = st.union.trim(),
            upazila = st.upazila.trim(),
            district = st.district.trim(),
            mobile = st.mobile.trim(),
            exitYear = leaver.exitYear.trim().ifBlank { fallbackYear.trim() },
            lastClassLabel = surveyClassLabelForStudent(leaver.sourceCls, settings),
            lastRollNo = if (leaver.finalRoll > 0) leaver.finalRoll.toString() else if (st.roll > 0) st.roll.toString() else "",
            currentStatusNote = leaver.note.trim().ifBlank { leaver.category.labelBn },
            linkedStudentId = st.id
        )
    }

    fun formerStudentFromSurveyChild(
        child: SurveyChildRecord,
        snapshot: SurveyYearSnapshot?,
        household: SurveyHousehold?,
        existing: List<SurveyFormerStudent>,
        noteOverride: String = ""
    ): SurveyFormerStudent {
        val matched = findMatchingFormerStudent(
            existing = existing,
            name = child.name,
            fatherName = child.fatherName,
            birthRegNo = child.birthRegNo,
            linkedStudentId = child.linkedStudentId,
            motherName = child.motherName,
            mobile = child.mobile.ifBlank { household?.mobile.orEmpty() },
            dob = child.dob,
            village = child.village.ifBlank { household?.village.orEmpty() }
        )
        val rawCls = snapshot?.classLabel?.trim().orEmpty()
        val resolvedLastCls = if (rawCls.isBlank() || rawCls.equals("hold", ignoreCase = true)) {
            matched?.lastClassLabel?.takeIf { it.isNotBlank() } ?: "৫ম"
        } else {
            rawCls
        }
        return SurveyFormerStudent(
            id = matched?.id ?: generateFormerStudentId(existing),
            name = child.name.trim(),
            nameEn = child.nameEn.trim().ifBlank { matched?.nameEn.orEmpty() },
            fatherName = child.fatherName.trim().ifBlank { matched?.fatherName.orEmpty() },
            fatherEn = child.fatherEn.trim().ifBlank { matched?.fatherEn.orEmpty() },
            motherName = child.motherName.trim().ifBlank { matched?.motherName.orEmpty() },
            motherEn = child.motherEn.trim().ifBlank { matched?.motherEn.orEmpty() },
            dob = child.dob.trim().ifBlank { matched?.dob.orEmpty() },
            birthRegNo = child.birthRegNo.trim().ifBlank { matched?.birthRegNo.orEmpty() },
            gender = if (child.gender != SurveyGender.UNKNOWN) child.gender else (matched?.gender ?: SurveyGender.UNKNOWN),
            specialNeeds = if (child.specialNeeds != SurveySpecialNeedsType.NONE) child.specialNeeds else (matched?.specialNeeds ?: SurveySpecialNeedsType.NONE),
            religion = child.religion.ifBlank { matched?.religion ?: "ইসলাম" },
            village = child.village.ifBlank { household?.village.orEmpty() }.trim().ifBlank { matched?.village.orEmpty() },
            post = child.post.trim().ifBlank { matched?.post.orEmpty() },
            union = child.union.ifBlank { household?.union.orEmpty() }.trim().ifBlank { matched?.union.orEmpty() },
            upazila = child.upazila.ifBlank { household?.upazila.orEmpty() }.trim().ifBlank { matched?.upazila.orEmpty() },
            district = child.district.ifBlank { household?.district.orEmpty() }.trim().ifBlank { matched?.district.orEmpty() },
            birthPlace = child.birthPlace.trim().ifBlank { matched?.birthPlace.orEmpty() },
            mobile = child.mobile.ifBlank { household?.mobile.orEmpty() }.trim().ifBlank { matched?.mobile.orEmpty() },
            addressNote = child.addressNote.ifBlank { household?.addressNote.orEmpty() }.trim().ifBlank { matched?.addressNote.orEmpty() },
            exitYear = (snapshot?.surveyYear ?: child.createdYear).toString(),
            lastClassLabel = resolvedLastCls,
            lastRollNo = snapshot?.rollNo.orEmpty().ifBlank { matched?.lastRollNo.orEmpty() },
            currentStatusNote = noteOverride.trim()
                .ifBlank { snapshot?.remarks?.trim().orEmpty() }
                .ifBlank { matched?.currentStatusNote.orEmpty() }
                .ifBlank { "প্রাক্তন" },
            linkedStudentId = child.linkedStudentId.trim().ifBlank { matched?.linkedStudentId.orEmpty() },
            sourceChildId = child.id.trim().ifBlank { matched?.sourceChildId.orEmpty() },
            sourceHouseholdId = child.householdId.trim().ifBlank { matched?.sourceHouseholdId.orEmpty() },
            sourceEducationStatusId = snapshot?.educationStatus?.id.orEmpty().ifBlank { matched?.sourceEducationStatusId.orEmpty() },
            sourceInstitutionName = snapshot?.institutionName?.trim().orEmpty().ifBlank { matched?.sourceInstitutionName.orEmpty() }
        )
    }

    fun moveSurveyChildToFormerForYear(
        db: ChildSurveyDatabase,
        childId: String,
        surveyYear: Int,
        noteOverride: String = ""
    ): ChildSurveyDatabase {
        val child = db.children.firstOrNull { it.id == childId } ?: return db
        val snap = db.snapshots.firstOrNull { it.childId == childId && it.surveyYear == surveyYear }
            ?: db.snapshots.filter { it.childId == childId }.maxByOrNull { it.surveyYear }
        val hh = child.householdId.takeIf { it.isNotBlank() }?.let { id ->
            db.households.firstOrNull { it.id == id }
        }
        val converted = formerStudentFromSurveyChild(child, snap, hh, db.formerStudents, noteOverride)
        val nextFormer = db.formerStudents.filterNot { it.id == converted.id } + converted
        val nextSnapshots = db.snapshots.filterNot { it.childId == childId && it.surveyYear == surveyYear }
        val hasOtherYearSnapshots = nextSnapshots.any { it.childId == childId }
        val nextChildren = if (hasOtherYearSnapshots) {
            db.children
        } else {
            db.children.filterNot { it.id == childId }
        }
        return pruneEmptyHouseholds(
            db.copy(
                children = nextChildren,
                snapshots = nextSnapshots,
                formerStudents = nextFormer,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    fun moveHoldSurveyChildToFormer(
        db: ChildSurveyDatabase,
        childId: String,
        surveyYear: Int
    ): ChildSurveyDatabase = moveSurveyChildToFormerForYear(
        db = db,
        childId = childId,
        surveyYear = surveyYear
    )

    fun moveOverAgeSurveyChildrenToFormer(
        db: ChildSurveyDatabase,
        surveyYear: Int,
        settings: Settings
    ): Pair<ChildSurveyDatabase, Int> {
        val cfg = db.configForYear(surveyYear, settings)
        val maxAge = cfg.effectiveMaxSurveyAge()
        val overAgeItems = resolveItemsForYear(db, surveyYear, emptyList(), settings).filter { item ->
            item.snapshot.educationStatus != SurveyEducationStatus.HOLD_OR_COMPLETED &&
                (item.resolvedAgeYears ?: -1) > maxAge
        }
        if (overAgeItems.isEmpty()) return db to 0
        var working = db
        overAgeItems.forEach { item ->
            val ageText = item.resolvedAgeYears?.let { "${bn(it.toString())}+ বছর" }.orEmpty()
            working = moveSurveyChildToFormerForYear(
                db = working,
                childId = item.child.id,
                surveyYear = surveyYear,
                noteOverride = if (ageText.isNotBlank()) "বয়সসীমা অতিক্রান্ত ($ageText)" else "বয়সসীমা অতিক্রান্ত"
            )
        }
        return working to overAgeItems.size
    }

    fun restoreFormerStudentToSurvey(
        db: ChildSurveyDatabase,
        former: SurveyFormerStudent,
        targetSurveyYear: Int,
        settings: Settings,
        removeFromFormer: Boolean = true
    ): ChildSurveyDatabase {
        val cfg = db.configForYear(targetSurveyYear, settings)
        val ownSchoolName = cfg.effectiveOwnSchoolName(settings)
        val hhById = db.households.associateBy { it.id }

        val existingChild = former.sourceChildId.takeIf { it.isNotBlank() }?.let { cid ->
            db.children.firstOrNull { it.id == cid }
        } ?: db.children.firstOrNull { ch ->
            val fBrn = fromBn(former.birthRegNo).filter { it.isDigit() }
            val cBrn = fromBn(ch.birthRegNo).filter { it.isDigit() }
            (former.linkedStudentId.isNotBlank() && ch.linkedStudentId == former.linkedStudentId) ||
                (fBrn.length >= 10 && fBrn == cBrn) ||
                (normalizePersonToken(ch.name) == normalizePersonToken(former.name) &&
                    normalizePersonToken(ch.fatherName) == normalizePersonToken(former.fatherName) &&
                    normalizePersonToken(ch.name).isNotEmpty() &&
                    normalizePersonToken(ch.fatherName).isNotEmpty())
        }

        val resolvedChildId = existingChild?.id
            ?: former.sourceChildId.takeIf { it.isNotBlank() && db.children.none { c -> c.id == it } }
            ?: generateSurveyId(db.children)

        val existingHhId = existingChild?.householdId?.takeIf { it in hhById }
            ?: former.sourceHouseholdId.takeIf { it.isNotBlank() && it in hhById }

        val resolvedHhId = existingHhId ?: findOrCreateHouseholdId(
            existing = db.households,
            fatherName = former.fatherName,
            motherName = former.motherName,
            mobile = former.mobile,
            village = former.village,
            children = db.children
        )
        val nextHouseholds = if (resolvedHhId in hhById) {
            db.households
        } else {
            db.households + SurveyHousehold(
                id = resolvedHhId,
                headName = former.fatherName.ifBlank { former.motherName }.ifBlank { former.name },
                village = former.village.trim(),
                union = former.union.trim(),
                upazila = former.upazila.ifBlank { DEFAULT_UPAZILA },
                district = former.district.ifBlank { DEFAULT_DISTRICT },
                mobile = former.mobile.trim(),
                totalFamilyMembers = 3,
                isCatchmentArea = true,
                addressNote = former.addressNote.trim()
            )
        }

        val restoredChild = SurveyChildRecord(
            id = resolvedChildId,
            householdId = resolvedHhId,
            name = former.name.trim(),
            nameEn = former.nameEn.trim().ifBlank { existingChild?.nameEn.orEmpty() },
            fatherName = former.fatherName.trim().ifBlank { existingChild?.fatherName.orEmpty() },
            fatherEn = former.fatherEn.trim().ifBlank { existingChild?.fatherEn.orEmpty() },
            motherName = former.motherName.trim().ifBlank { existingChild?.motherName.orEmpty() },
            motherEn = former.motherEn.trim().ifBlank { existingChild?.motherEn.orEmpty() },
            dob = former.dob.trim().ifBlank { existingChild?.dob.orEmpty() },
            birthRegNo = former.birthRegNo.trim().ifBlank { existingChild?.birthRegNo.orEmpty() },
            gender = if (former.gender != SurveyGender.UNKNOWN) former.gender else (existingChild?.gender ?: SurveyGender.UNKNOWN),
            specialNeeds = if (former.specialNeeds != SurveySpecialNeedsType.NONE) former.specialNeeds else (existingChild?.specialNeeds ?: SurveySpecialNeedsType.NONE),
            religion = former.religion.ifBlank { existingChild?.religion ?: "ইসলাম" },
            village = former.village.trim().ifBlank { existingChild?.village.orEmpty() },
            post = former.post.trim().ifBlank { existingChild?.post.orEmpty() },
            union = former.union.trim().ifBlank { existingChild?.union.orEmpty() },
            upazila = former.upazila.trim().ifBlank { existingChild?.upazila.orEmpty() },
            district = former.district.trim().ifBlank { existingChild?.district.orEmpty() },
            birthPlace = former.birthPlace.trim().ifBlank { existingChild?.birthPlace.orEmpty() },
            mobile = former.mobile.trim().ifBlank { existingChild?.mobile.orEmpty() },
            addressNote = former.addressNote.trim().ifBlank { existingChild?.addressNote.orEmpty() },
            linkedStudentId = former.linkedStudentId.trim().ifBlank { existingChild?.linkedStudentId.orEmpty() },
            createdYear = existingChild?.createdYear ?: targetSurveyYear
        )

        val existingSnap = db.snapshots.firstOrNull {
            it.childId == resolvedChildId && it.surveyYear == targetSurveyYear
        }
        val resolvedAge = resolveAgeYears(restoredChild, existingSnap, cfg.ageCutoffDate, targetSurveyYear)
        val restoredStatus = run {
            val savedStatus = former.sourceEducationStatusId.takeIf { it.isNotBlank() }?.let {
                SurveyEducationStatus.entries.firstOrNull { st -> st.id == it }
            }
            when {
                savedStatus != null && savedStatus != SurveyEducationStatus.HOLD_OR_COMPLETED -> savedStatus
                former.sourceInstitutionName.isNotBlank() &&
                    normalizeInstitutionKey(former.sourceInstitutionName) == normalizeInstitutionKey(ownSchoolName) ->
                    SurveyEducationStatus.OWN_SCHOOL
                former.linkedStudentId.isNotBlank() &&
                    (normalizeClassRank(former.lastClassLabel) ?: 99) <= cfg.ownSchoolLevel.maxClassRank ->
                    SurveyEducationStatus.OWN_SCHOOL
                else -> SurveyEducationStatus.OTHER_SCHOOL
            }
        }
        val restoredInstitution = when (restoredStatus) {
            SurveyEducationStatus.OWN_SCHOOL -> ownSchoolName
            SurveyEducationStatus.OTHER_SCHOOL -> former.sourceInstitutionName.trim()
            else -> ""
        }
        val restoredSnap = (existingSnap ?: SurveyYearSnapshot(
            snapshotId = "${targetSurveyYear}_$resolvedChildId",
            childId = resolvedChildId,
            surveyYear = targetSurveyYear
        )).copy(
            ageYearsOverride = resolvedAge,
            educationStatus = restoredStatus,
            institutionName = restoredInstitution,
            classLabel = former.lastClassLabel.trim().ifBlank { existingSnap?.classLabel.orEmpty() },
            rollNo = former.lastRollNo.trim().ifBlank { existingSnap?.rollNo.orEmpty() },
            entryDate = existingSnap?.entryDate?.takeIf { it.isNotBlank() } ?: todayEntryDateStr(),
            confirmedAtMs = System.currentTimeMillis(),
            updatedAtMs = System.currentTimeMillis()
        )

        val nextChildren = db.children.filterNot { it.id == resolvedChildId } + restoredChild
        val nextSnapshots = db.snapshots.filterNot {
            it.childId == resolvedChildId && it.surveyYear == targetSurveyYear
        } + restoredSnap
        val nextFormer = if (removeFromFormer) {
            db.formerStudents.filterNot { it.id == former.id }
        } else {
            db.formerStudents
        }

        return db.copy(
            households = nextHouseholds,
            children = nextChildren,
            snapshots = nextSnapshots,
            formerStudents = nextFormer,
            updatedAtMs = System.currentTimeMillis()
        )
    }

    fun restoreBatchFormerStudentsToSurvey(
        db: ChildSurveyDatabase,
        formers: List<SurveyFormerStudent>,
        targetSurveyYear: Int,
        settings: Settings,
        removeFromFormer: Boolean = true
    ): Pair<ChildSurveyDatabase, Int> {
        if (formers.isEmpty()) return db to 0
        var working = db
        formers.forEach { former ->
            working = restoreFormerStudentToSurvey(
                db = working,
                former = former,
                targetSurveyYear = targetSurveyYear,
                settings = settings,
                removeFromFormer = removeFromFormer
            )
        }
        return working to formers.size
    }

    fun countPendingArchivedAlumni(
        formerStudents: List<SurveyFormerStudent>,
        academicSessions: List<AcademicYearSession>,
        settings: Settings
    ): Int {
        if (academicSessions.isEmpty()) return 0
        val index = FormerStudentMatchIndex(formerStudents)
        val idAlloc = FormerStudentIdAllocator(formerStudents)
        var cnt = 0
        academicSessions.forEach { sess ->
            val sessSettings = if (sess.settings.school.isNotBlank() || sess.settings.customFields.isNotEmpty()) {
                sess.settings
            } else settings
            sess.archivedLeavers
                .filter { it.category == LeaverCategory.ALUMNI }
                .forEach { leaver ->
                    val st = leaver.student
                    val father = StudentProfileHelper.resolveFatherName(st, sessSettings)
                    val brn = resolveStudentBirthRegNo(st, sessSettings)
                    val hit = index.findMatch(
                        name = st.name,
                        fatherName = father,
                        birthRegNo = brn,
                        linkedStudentId = st.id
                    )
                    if (hit == null) {
                        cnt++
                        val stub = SurveyFormerStudent(
                            id = idAlloc.nextId(),
                            name = st.name.trim(),
                            fatherName = father,
                            birthRegNo = brn,
                            linkedStudentId = st.id
                        )
                        index.addOrUpdate(stub)
                    }
                }
        }
        return cnt
    }

    fun importArchivedAlumniToFormerStudents(
        db: ChildSurveyDatabase,
        academicSessions: List<AcademicYearSession>,
        settings: Settings
    ): Pair<ChildSurveyDatabase, Int> {
        val working = db.formerStudents.toMutableList()
        val index = FormerStudentMatchIndex(working)
        val idAlloc = FormerStudentIdAllocator(working)
        var addedOrUpdated = 0
        academicSessions.forEach { sess ->
            val sessSettings = if (sess.settings.school.isNotBlank() || sess.settings.customFields.isNotEmpty()) {
                sess.settings
            } else settings
            sess.archivedLeavers
                .filter { it.category == LeaverCategory.ALUMNI }
                .forEach { leaver ->
                    val st = leaver.student
                    val father = StudentProfileHelper.resolveFatherName(st, sessSettings)
                    val mother = StudentProfileHelper.resolveMotherName(st, sessSettings)
                    val dob = StudentProfileHelper.resolveDob(st, sessSettings)
                    val brn = resolveStudentBirthRegNo(st, sessSettings)
                    val exitYr = leaver.exitYear.ifBlank { sess.year }
                    val matchedExisting = index.findMatch(
                        name = st.name,
                        fatherName = father,
                        birthRegNo = brn,
                        linkedStudentId = st.id,
                        motherName = mother,
                        mobile = st.mobile,
                        dob = dob,
                        village = st.village,
                        exitYear = exitYr
                    )
                    if (matchedExisting == null) {
                        val record = SurveyFormerStudent(
                            id = idAlloc.nextId(),
                            name = st.name.trim(),
                            fatherName = father,
                            motherName = mother,
                            dob = dob,
                            birthRegNo = brn,
                            gender = resolveStudentGender(st),
                            specialNeeds = resolveStudentSpecialNeeds(st),
                            religion = st.religion.ifBlank { "ইসলাম" },
                            village = st.village.trim(),
                            post = st.post.trim(),
                            union = st.union.trim(),
                            upazila = st.upazila.trim(),
                            district = st.district.trim(),
                            mobile = st.mobile.trim(),
                            exitYear = exitYr.trim(),
                            lastClassLabel = surveyClassLabelForStudent(leaver.sourceCls, sessSettings),
                            lastRollNo = if (leaver.finalRoll > 0) leaver.finalRoll.toString() else if (st.roll > 0) st.roll.toString() else "",
                            currentStatusNote = leaver.note.trim().ifBlank { leaver.category.labelBn },
                            linkedStudentId = st.id
                        )
                        working += record
                        index.addOrUpdate(record)
                        addedOrUpdated++
                    }
                }
        }
        if (addedOrUpdated == 0) return db to 0
        return db.copy(
            formerStudents = working,
            updatedAtMs = System.currentTimeMillis()
        ) to addedOrUpdated
    }

    fun normalizeInstitutionKey(rawName: String): String =
        rawName.trim()
            .replace(Regex("\\s+"), " ")
            .lowercase(Locale.ROOT)

    private val KG_WORD_REGEX = Regex("(^|[\\s.(/-])k\\.?g\\.?($|[\\s.)/-])")

    private val GPS_WORD_REGEX = Regex("(^|[\\s.(/-])g\\.?p\\.?s\\.?($|[\\s.)/-])")
    private val NGO_WORD_REGEX = Regex("(^|[\\s.(/-])n\\.?g\\.?o\\.?($|[\\s.)/-])")

    fun autoDetectExternalInstitutionCategory(institutionName: String): SurveyExternalInstitutionCategory {
        val norm = normalizeInstitutionKey(institutionName)
        if (norm.isEmpty()) return SurveyExternalInstitutionCategory.OTHER
        val madrasaTokens = listOf(
            "মাদ্রাসা", "মাদরাসা", "দাখিল", "আলিম", "ফাজিল", "কামিল",
            "কাওমি", "কওমি", "কওমী", "হাফিজিয়া", "হাফেজিয়া", "হাফেজী", "হাফিজিয়া", "হাফেজিয়া",
            "হেফজ", "নূরানী", "নুরানী", "নূরানি", "এতিমখানা", "ফোরকানিয়া", "ফোরকানিয়া",
            "তালিমুল", "মক্তব", "madrasa", "madrasha", "madrasah", "dakhil",
            "fazil", "qawmi", "qaumi", "nurani", "noorani", "hafizia", "hafezia",
            "hifz", "moktab", "maktab"
        )
        if (madrasaTokens.any { norm.contains(it) }) {
            return SurveyExternalInstitutionCategory.MADRASA
        }
        val secondaryTokens = listOf(
            "উচ্চ বিদ্যালয়", "উচ্চ বিদ্যালয়", "মাধ্যমিক", "বহুমুখী উচ্চ", "পাইলট উচ্চ",
            "বালিকা উচ্চ", "বালক উচ্চ", "স্কুল এন্ড কলেজ", "স্কুল অ্যান্ড কলেজ", "স্কুল ও কলেজ",
            "হাই স্কুল", "হাইস্কুল", "কলেজ", "ইন্টারমিডিয়েট",
            "high school", "secondary", "school and college", "school & college", "college"
        )
        if (secondaryTokens.any { norm.contains(it) }) {
            return SurveyExternalInstitutionCategory.SECONDARY_HIGH
        }
        val otherGovtPrimaryTokens = listOf(
            "সপ্রাবি", "স.প্রা.বি", "স প্রা বি", "সরকারি প্রাথমিক", "সরকারী প্রাথমিক",
            "govt primary", "govt. primary", "government primary"
        )
        if (otherGovtPrimaryTokens.any { norm.contains(it) } || GPS_WORD_REGEX.containsMatchIn(norm)) {
            return SurveyExternalInstitutionCategory.OTHER_GOVT_PRIMARY
        }
        val ngoTokens = listOf(
            "এনজিও", "ব্র্যাক", "আনন্দ স্কুল", "সুরভি", "উপানুষ্ঠানিক", "শিশুকল্যাণ", "শিশু কল্যাণ",
            "brac", "rosc", "ananda school", "non-formal"
        )
        if (ngoTokens.any { norm.contains(it) } || NGO_WORD_REGEX.containsMatchIn(norm)) {
            return SurveyExternalInstitutionCategory.NGO
        }
        val kgTokens = listOf(
            "কিন্ডারগার্টেন", "কিন্ডার গার্ডেন", "কিন্ডার",
            "কেজি", "কে.জি", "কে জি",
            "প্রি-ক্যাডেট", "প্রি ক্যাডেট", "প্রিক্যাডেট", "ক্যাডেট",
            "kindergarten", "pre-cadet", "precadet", "cadet", "nursery",
            "শিশু কানন", "শিশুমেলা", "english medium"
        )
        if (kgTokens.any { norm.contains(it) } || KG_WORD_REGEX.containsMatchIn(norm)) {
            return SurveyExternalInstitutionCategory.KINDERGARTEN
        }
        return SurveyExternalInstitutionCategory.OTHER
    }

    fun findConfiguredInstitutionCategory(
        institutionName: String,
        config: SurveyYearConfig
    ): SurveyExternalInstitutionCategory? {
        val targetKey = normalizeInstitutionKey(institutionName)
        if (targetKey.isEmpty()) return null
        return config.externalInstitutionCategories.entries
            .firstOrNull { normalizeInstitutionKey(it.key) == targetKey }
            ?.value
    }

    fun classifyExternalInstitution(
        institutionName: String,
        config: SurveyYearConfig
    ): SurveyExternalInstitutionCategory {
        return findConfiguredInstitutionCategory(institutionName, config)
            ?: autoDetectExternalInstitutionCategory(institutionName)
    }

    fun classifyExternalInstitutionForItem(
        item: SurveyResolvedItem,
        config: SurveyYearConfig
    ): Triple<SurveyExternalInstitutionCategory, SurveyExternalInstitutionCategory, Boolean> {
        val rawInst = item.snapshot.institutionName.trim().ifBlank { "অন্যান্য প্রতিষ্ঠান" }
        val autoByName = autoDetectExternalInstitutionCategory(rawInst)
        val classRank = normalizeClassRank(item.snapshot.classLabel)
        val autoCat = if (classRank != null && classRank >= 6) {
            SurveyExternalInstitutionCategory.SECONDARY_HIGH
        } else {
            autoByName
        }
        val manualCat = findConfiguredInstitutionCategory(rawInst, config)
        val resolvedCat = manualCat ?: autoCat
        return Triple(resolvedCat, autoCat, manualCat != null)
    }

    fun discoverExternalInstitutions(
        db: ChildSurveyDatabase,
        surveyYear: Int? = null,
        extraConfigured: Map<String, SurveyExternalInstitutionCategory> = emptyMap()
    ): List<String> {
        val out = linkedMapOf<String, String>()
        fun addName(raw: String) {
            val clean = raw.trim().replace(Regex("\\s+"), " ")
            val key = normalizeInstitutionKey(clean)
            if (key.isNotEmpty() && key !in out) {
                out[key] = clean
            }
        }
        db.snapshots
            .filter {
                (surveyYear == null || it.surveyYear == surveyYear) &&
                    it.educationStatus == SurveyEducationStatus.OTHER_SCHOOL
            }
            .forEach { addName(it.institutionName) }
        if (surveyYear != null) {
            db.snapshots
                .filter { it.educationStatus == SurveyEducationStatus.OTHER_SCHOOL }
                .forEach { addName(it.institutionName) }
        }
        extraConfigured.keys.forEach { addName(it) }
        return out.values.toList()
    }

    fun buildAgeWiseSurveyReport(
        surveyYear: Int,
        items: List<SurveyResolvedItem>,
        householdSummaries: List<SurveyHouseholdSummary>,
        config: SurveyYearConfig,
        villageFilter: String = "",
        catchmentOnly: Boolean = false
    ): SurveyAgeWiseReport {
        val trimmedVillage = villageFilter.trim()
        val villageScopedItems = if (trimmedVillage.isEmpty()) {
            items
        } else {
            items.filter { item ->
                val childVillage = item.child.village.trim()
                val hhVillage = item.household?.village?.trim().orEmpty()
                childVillage.equals(trimmedVillage, ignoreCase = true) ||
                    (childVillage.isEmpty() && hhVillage.equals(trimmedVillage, ignoreCase = true))
            }
        }

        val outsideCatchmentCount = villageScopedItems.count {
            it.snapshot.educationStatus != SurveyEducationStatus.HOLD_OR_COMPLETED &&
                it.snapshot.enrollmentSource == SurveyEnrollmentSource.OUTSIDE_SURVEY
        }

        val scopedItems = if (catchmentOnly) {
            villageScopedItems.filter {
                it.snapshot.enrollmentSource != SurveyEnrollmentSource.OUTSIDE_SURVEY
            }
        } else {
            villageScopedItems
        }

        val scopedHouseholds = if (trimmedVillage.isEmpty()) {
            householdSummaries
        } else {
            householdSummaries.filter { sum ->
                val hhVillage = sum.household.village.trim()
                hhVillage.equals(trimmedVillage, ignoreCase = true) ||
                    sum.items.any { it.child.village.trim().equals(trimmedVillage, ignoreCase = true) }
            }
        }

        val buckets = (0..14).associateWith { age ->
            SurveyAgeWiseReportRow(
                ageLabel = "${bn(age.toString())}+",
                ageYears = age
            )
        }.toMutableMap()

        var dropoutBoys = 0
        var dropoutGirls = 0
        var dropoutUnknown = 0

        data class ExtAcc(
            val displayName: String,
            val category: SurveyExternalInstitutionCategory,
            val autoCat: SurveyExternalInstitutionCategory,
            val isOverride: Boolean,
            var boys: Int = 0,
            var girls: Int = 0
        )
        val extMap = linkedMapOf<String, ExtAcc>()

        scopedItems.forEach { item ->
            val status = item.snapshot.educationStatus
            if (status == SurveyEducationStatus.HOLD_OR_COMPLETED) return@forEach

            val rawAge = item.resolvedAgeYears ?: return@forEach
            if (rawAge < 0) return@forEach
            val ageKey = rawAge.coerceIn(0, 14)

            val delta = when (item.child.gender) {
                SurveyGender.BOY -> SurveyBgCount(boys = 1, girls = 0)
                SurveyGender.GIRL -> SurveyBgCount(boys = 0, girls = 1)
                SurveyGender.OTHER,
                SurveyGender.UNKNOWN -> SurveyBgCount(boys = 0, girls = 0)
            }

            if (status == SurveyEducationStatus.DROPOUT) {
                when (item.child.gender) {
                    SurveyGender.BOY -> dropoutBoys++
                    SurveyGender.GIRL -> dropoutGirls++
                    SurveyGender.OTHER,
                    SurveyGender.UNKNOWN -> dropoutUnknown++
                }
            }

            var row = buckets[ageKey]!!
            if (item.child.specialNeeds.isSpecialNeeds) {
                row = row.copy(specialNeeds = row.specialNeeds + delta)
            }
            row = when (status) {
                SurveyEducationStatus.OWN_SCHOOL -> row.copy(ownSchool = row.ownSchool + delta)
                SurveyEducationStatus.OTHER_SCHOOL -> {
                    val rawInst = item.snapshot.institutionName.trim().ifBlank { "অন্যান্য প্রতিষ্ঠান" }
                    val (resolvedCat, autoCat, isManualOverride) = classifyExternalInstitutionForItem(item, config)
                    val key = "${normalizeInstitutionKey(rawInst)}|${resolvedCat.id}"
                    val acc = extMap.getOrPut(key) {
                        ExtAcc(
                            displayName = rawInst,
                            category = resolvedCat,
                            autoCat = autoCat,
                            isOverride = isManualOverride
                        )
                    }
                    acc.boys += delta.boys
                    acc.girls += delta.girls
                    when (resolvedCat) {
                        SurveyExternalInstitutionCategory.OTHER_GOVT_PRIMARY ->
                            row.copy(otherGovtPrimary = row.otherGovtPrimary + delta)
                        SurveyExternalInstitutionCategory.KINDERGARTEN ->
                            row.copy(kindergarten = row.kindergarten + delta)
                        SurveyExternalInstitutionCategory.MADRASA ->
                            row.copy(madrasa = row.madrasa + delta)
                        SurveyExternalInstitutionCategory.NGO ->
                            row.copy(ngo = row.ngo + delta)
                        SurveyExternalInstitutionCategory.SECONDARY_HIGH ->
                            row.copy(secondaryHigh = row.secondaryHigh + delta)
                        SurveyExternalInstitutionCategory.OTHER ->
                            row.copy(otherInstitution = row.otherInstitution + delta)
                    }
                }
                SurveyEducationStatus.NOT_ENROLLED -> row.copy(notEnrolled = row.notEnrolled + delta)
                SurveyEducationStatus.DROPOUT -> row.copy(dropout = row.dropout + delta)
                SurveyEducationStatus.HOLD_OR_COMPLETED -> row
            }
            buckets[ageKey] = row
        }

        val rows = (0..14).map { buckets[it]!! }
        val totalRow = rows.fold(
            SurveyAgeWiseReportRow(ageLabel = "সর্বমোট", ageYears = -1)
        ) { acc, r ->
            SurveyAgeWiseReportRow(
                ageLabel = "সর্বমোট",
                ageYears = -1,
                ownSchool = acc.ownSchool + r.ownSchool,
                otherGovtPrimary = acc.otherGovtPrimary + r.otherGovtPrimary,
                kindergarten = acc.kindergarten + r.kindergarten,
                madrasa = acc.madrasa + r.madrasa,
                ngo = acc.ngo + r.ngo,
                secondaryHigh = acc.secondaryHigh + r.secondaryHigh,
                otherInstitution = acc.otherInstitution + r.otherInstitution,
                notEnrolled = acc.notEnrolled + r.notEnrolled,
                dropout = acc.dropout + r.dropout,
                specialNeeds = acc.specialNeeds + r.specialNeeds
            )
        }

        val totalBoys = totalRow.rowTotal.boys
        val totalGirls = totalRow.rowTotal.girls
        val totalChildren = totalRow.rowTotal.total
        val distinctHhCount = if (catchmentOnly) {
            scopedHouseholds.count { it.household.isCatchmentArea }
                .takeIf { it > 0 }
                ?: scopedItems.mapNotNull { it.household?.id }.distinct().size
        } else {
            scopedHouseholds.size
                .takeIf { it > 0 }
                ?: scopedItems.mapNotNull { it.household?.id }.distinct().size
        }

        val extStats = extMap.values
            .map { acc ->
                SurveyExternalInstitutionStat(
                    institutionName = acc.displayName,
                    resolvedCategory = acc.category,
                    autoDetectedCategory = acc.autoCat,
                    isManualOverride = acc.isOverride,
                    count = SurveyBgCount(boys = acc.boys, girls = acc.girls)
                )
            }
            .sortedWith(compareBy<SurveyExternalInstitutionStat> { it.resolvedCategory.ordinal }.thenByDescending { it.count.total })

        return SurveyAgeWiseReport(
            surveyYear = surveyYear,
            config = config,
            villageFilter = trimmedVillage,
            catchmentOnly = catchmentOnly,
            outsideCatchmentCount = outsideCatchmentCount,
            totalHouseholds = distinctHhCount,
            totalChildren = totalChildren,
            totalBoys = totalBoys,
            totalGirls = totalGirls,
            dropoutTotal = dropoutBoys + dropoutGirls + dropoutUnknown,
            dropoutBoys = dropoutBoys,
            dropoutGirls = dropoutGirls,
            rows = rows,
            totalRow = totalRow,
            externalInstitutionStats = extStats
        )
    }
}
