package com.kgps.result

import java.util.Calendar
import java.util.GregorianCalendar

val RETURN_MONTH_NAMES_BN = listOf(
    "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
    "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
)

val RETURN_MONTH_NAMES_EN = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December"
)

fun returnMonthNameBn(month: Int): String =
    RETURN_MONTH_NAMES_BN.getOrElse((month - 1).coerceIn(0, 11)) { "অক্টোবর" }

fun returnMonthNameEn(month: Int): String =
    RETURN_MONTH_NAMES_EN.getOrElse((month - 1).coerceIn(0, 11)) { "October" }

fun returnMonthKey(year: Int, month: Int): String =
    "%04d-%02d".format(year.coerceIn(2000, 2100), month.coerceIn(1, 12))

const val DEFAULT_FISCAL_YEAR_START_MONTH = 7 // সরকারি বছর: জুলাই–জুন

fun normalizeFiscalYearStartMonth(startMonth: Int): Int = startMonth.coerceIn(1, 12)

fun fiscalYearEndMonth(startMonth: Int = DEFAULT_FISCAL_YEAR_START_MONTH): Int {
    val s = normalizeFiscalYearStartMonth(startMonth)
    return if (s == 1) 12 else s - 1
}

fun fiscalYearStartYear(
    year: Int,
    month: Int,
    startMonth: Int = DEFAULT_FISCAL_YEAR_START_MONTH
): Int {
    val s = normalizeFiscalYearStartMonth(startMonth)
    val m = month.coerceIn(1, 12)
    return if (s == 1 || m >= s) year else year - 1
}

fun fiscalYearEndYear(
    year: Int,
    month: Int,
    startMonth: Int = DEFAULT_FISCAL_YEAR_START_MONTH
): Int {
    val s = normalizeFiscalYearStartMonth(startMonth)
    val startY = fiscalYearStartYear(year, month, s)
    return if (s == 1) startY else startY + 1
}

fun fiscalYearKey(
    year: Int,
    month: Int,
    startMonth: Int = DEFAULT_FISCAL_YEAR_START_MONTH
): String {
    val s = normalizeFiscalYearStartMonth(startMonth)
    val startY = fiscalYearStartYear(year, month, s)
    val endY = fiscalYearEndYear(year, month, s)
    return if (s == 1) "%04d".format(startY) else "%04d-%04d".format(startY, endY)
}

fun fiscalYearRangeLabelBn(startMonth: Int = DEFAULT_FISCAL_YEAR_START_MONTH): String {
    val s = normalizeFiscalYearStartMonth(startMonth)
    val e = fiscalYearEndMonth(s)
    return "${returnMonthNameBn(s)} – ${returnMonthNameBn(e)}"
}

fun fiscalYearLabelBn(
    year: Int,
    month: Int,
    startMonth: Int = DEFAULT_FISCAL_YEAR_START_MONTH
): String {
    val s = normalizeFiscalYearStartMonth(startMonth)
    val startY = fiscalYearStartYear(year, month, s)
    val endY = fiscalYearEndYear(year, month, s)
    val yearSpan = if (startY == endY) bn(startY.toString()) else "${bn(startY.toString())}–${bn(endY.toString())}"
    return "$yearSpan (${fiscalYearRangeLabelBn(s)})"
}

fun isMonthEarlierInSameFiscalYear(
    candidateYear: Int,
    candidateMonth: Int,
    targetYear: Int,
    targetMonth: Int,
    startMonth: Int = DEFAULT_FISCAL_YEAR_START_MONTH
): Boolean {
    val s = normalizeFiscalYearStartMonth(startMonth)
    if (fiscalYearStartYear(candidateYear, candidateMonth, s) != fiscalYearStartYear(targetYear, targetMonth, s)) {
        return false
    }
    return (candidateYear * 12 + candidateMonth.coerceIn(1, 12)) < (targetYear * 12 + targetMonth.coerceIn(1, 12))
}

fun daysInGregorianMonth(year: Int, month: Int): Int {
    val cal = GregorianCalendar(year, (month - 1).coerceIn(0, 11), 1)
    return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
}

fun pad2Bn(value: Int): String = bn(value.toString().padStart(2, '0'))

fun formatIntReturnBn(value: Int, dashIfZero: Boolean = false): String {
    if (value <= 0 && dashIfZero) return "-"
    return pad2Bn(value.coerceAtLeast(0))
}

fun formatIsoDateBn(year: Int, month: Int, day: Int): String =
    "${pad2Bn(day)}/${pad2Bn(month)}/${bn(year.toString())}"

fun formatBanglaDateKhri(year: Int, month: Int, day: Int): String =
    "${pad2Bn(day.coerceIn(1, 31))}/${pad2Bn(month.coerceIn(1, 12))}/${bn(year.toString())} খ্রি."

fun parseDateTripleOrNull(raw: String): Triple<Int, Int, Int>? {
    val ascii = fromBn(raw.trim())
    val nums = Regex("\\d+").findAll(ascii).mapNotNull { it.value.toIntOrNull() }.toList()
    if (nums.size < 3) return null
    val d = nums[0]
    val m = nums[1]
    val y = nums[2]
    if (d !in 1..31 || m !in 1..12 || y !in 1920..2100) return null
    return Triple(y, m, d)
}

fun returnIsoDateKey(year: Int, month: Int, day: Int): String =
    "%04d-%02d-%02d".format(year, month, day)

enum class AttendanceDayStatus(val id: String, val labelBn: String) {
    PRESENT("PRESENT", "উপস্থিত"),
    WEEKLY_HOLIDAY("WEEKLY_HOLIDAY", "সাপ্তাহিক ছুটি (শুক্র/শনি)"),
    GOVT_HOLIDAY("GOVT_HOLIDAY", "সরকারি ছুটি"),
    PERSONAL_LEAVE("PERSONAL_LEAVE", "ব্যক্তিগত / নৈমিত্তিক ছুটি"),
    OTHER_LEAVE("OTHER_LEAVE", "অন্যান্য / প্রশিক্ষণ");

    companion object {
        fun fromId(raw: String?): AttendanceDayStatus =
            entries.firstOrNull { it.id == raw } ?: PRESENT
    }
}

data class MonthlyReturnGovtHoliday(
    val dateIso: String, // yyyy-MM-dd
    val title: String = "সরকারি ছুটি"
)

data class MonthlyReturnTeacher(
    val id: String,
    val nameAndMobile: String = "",
    val designation: String = "সহ. শি.",
    val bankAccount: String = "",
    val qualificationAndTraining: String = "",
    val birthDate: String = "",
    val priorCasualLeaveOffset: Int = 0, // পূর্বের মাসগুলো অ্যাপে না থাকলে ম্যানুয়াল শুরুর জের
    val firstJoiningDate: String = "",
    val govtJoiningDate: String = "",
    val currentSchoolJoiningDate: String = "",
    val currentPostJoiningDate: String = "",
    val basicPay: String = "",
    val subjectTraining: String = "",
    val personalLeaveDates: Set<String> = emptySet(), // yyyy-MM-dd (CL / ব্যক্তিগত ছুটি)
    val attendanceOverrides: Map<String, MonthlyReturnTeacherDayOverride> = emptyMap() // yyyy-MM-dd -> override
) {
    fun splitLinesNameAndMobile(): Pair<String, String> {
        val parts = nameAndMobile.lines().map { it.trim() }.filter { it.isNotEmpty() }
        return when {
            parts.isEmpty() -> "" to ""
            parts.size == 1 -> parts[0] to ""
            else -> parts.dropLast(1).joinToString(" ") to parts.last()
        }
    }

    fun shortDesignationForHeader(): String = when {
        designation.contains("প্র.") || designation.contains("প্রধান") -> "প্রধান শিক্ষক"
        designation.contains("সহ.") || designation.contains("সহকারী") -> "সহকারী শিক্ষক"
        designation.isBlank() -> "সহকারী শিক্ষক"
        else -> designation
    }
}

data class MonthlyReturnTeacherDayOverride(
    val status: AttendanceDayStatus = AttendanceDayStatus.PRESENT,
    val inTime: String = "",
    val outTime: String = "",
    val note: String = ""
)

data class MonthlyReturnClassStudentRow(
    val classId: String, // pre4, pre5, 1, 2, 3, 4, 5
    val classLabel: String,
    val boys: Int = 0,
    val girls: Int = 0,
    val hinduBoys: Int = 0,
    val hinduGirls: Int = 0,
    val specialBoys: Int = 0,
    val specialGirls: Int = 0,
    // মাসিক মোট হাজিরা (ছাত্র-দিন / ছাত্রী-দিন) অথবা সরাসরি গড় উপস্থিতি
    val monthlyPresentBoysSum: Int = 0,
    val monthlyPresentGirlsSum: Int = 0,
    val classTeachingDaysOverride: Int? = null,
    val useManualAverage: Boolean = false,
    val manualAvgBoys: Int = 0,
    val manualAvgGirls: Int = 0
) {
    val totalStudents: Int get() = boys + girls
    val totalSpecial: Int get() = specialBoys + specialGirls
}

data class MonthlyReturnSurveyRow(
    val ageLabel: String, // ৪+, ৫+, ..., ১০+
    val surveyedBoys: Int = 0,
    val surveyedGirls: Int = 0,
    val admittedOwnBoys: Int = 0,
    val admittedOwnGirls: Int = 0,
    val admittedOtherBoys: Int = 0,
    val admittedOtherGirls: Int = 0,
    val unadmittedBoys: Int = 0,
    val unadmittedGirls: Int = 0,
    val dropoutBoys: Int = 0,
    val dropoutGirls: Int = 0,
    val outsideIncomingBoys: Int = 0,
    val outsideIncomingGirls: Int = 0
)

data class MonthlyReturnDropoutSummary(
    val enrolled5YearsAgoBoys: Int = 0,
    val enrolled5YearsAgoGirls: Int = 0,
    val lastYearFinalExamBoys: Int = 0,
    val lastYearFinalExamGirls: Int = 0,
    val repeaterBoys: Int = 0,
    val repeaterGirls: Int = 0,
    val transferredOut5YearsBoys: Int = 0,
    val transferredOut5YearsGirls: Int = 0,
    val dropoutCountBoys: Int = 0,
    val dropoutCountGirls: Int = 0,
    val dropoutRateBoys: String = "",
    val dropoutRateGirls: String = "",
    val dropoutRateTotal: String = ""
)

data class MonthlyReturnReadingRow(
    val classLabel: String,
    val studentCount: Int = 0,
    val fluentBn: Int = 0,
    val fluentEn: Int = 0,
    val assistedBn: Int = 0,
    val assistedEn: Int = 0,
    val unableBn: Int = 0,
    val unableEn: Int = 0
)

data class MonthlyReturnLastExamRow(
    val classId: String,
    val classLabel: String,
    val admittedTotal: Int = 0,
    val admittedGirls: Int = 0,
    val appearedTotal: Int = 0,
    val appearedGirls: Int = 0,
    val passedTotal: Int = 0,
    val passedGirls: Int = 0,
    val failedTotal: Int = 0,
    val failedGirls: Int = 0
)

data class MonthlyReturnBaselineSubjectRow(
    val subjectLabel: String, // বাংলা, গণিত, ইংরেজি
    val completed: String = "",
    val good: String = "",
    val average: String = "",
    val belowAverage: String = "",
    val excluded: String = ""
)

data class MonthlyReturnBaselineClassRow(
    val classLabel: String, // ৩য়, ৪র্থ, ৫ম
    val admittedCount: Int = 0,
    val subjects: List<MonthlyReturnBaselineSubjectRow> = listOf(
        MonthlyReturnBaselineSubjectRow("বাংলা"),
        MonthlyReturnBaselineSubjectRow("গণিত"),
        MonthlyReturnBaselineSubjectRow("ইংরেজি")
    )
)

data class MonthlyReturnScholarshipStats(
    val drCount: String = "-",
    val appearedCount: String = "-",
    val passedCount: String = "-",
    val talentCount: String = "-",
    val generalCount: String = "-",
    val supplementaryCount: String = "-"
)

data class MonthlyReturnSchoolItem(
    val key: String,
    val label: String,
    val value: String = ""
)

data class MonthlyReturnSchoolMeta(
    val schoolName: String = "",
    val schoolNumber: String = "",
    val distanceFromUpazila: String = "",
    val village: String = "",
    val postOffice: String = "",
    val unionOrPourashava: String = "",
    val wardNo: String = "",
    val upazila: String = DEFAULT_UPAZILA,
    val district: String = DEFAULT_DISTRICT,
    val email: String = "",
    val cluster: String = "",
    val uapeoName: String = "",
    val uapeoMobile: String = "",
    val establishedYear: String = "",
    val constructionYears: String = "",
    val reconstructionYears: String = "",
    val emisCode: String = "",
    val schoolCode: String = "",
    val schoolGrade: String = "\"এ\"",
    val smcApprovalDate: String = "",
    val smcLastMeetingDate: String = "",
    val staffLastMeetingDate: String = "",
    val slipAccountNo: String = "",
    val schoolAccountNo: String = "",
    val headTeacherAccountNo: String = "",
    val lastInspectionDate: String = "",
    val inspectorName: String = "",
    val inspectorDesignation: String = "UAPEO",
    val scholarship: MonthlyReturnScholarshipStats = MonthlyReturnScholarshipStats(),
    // শিক্ষক পদসংখ্যা (অনুমোদিত / শূন্যপদ)
    val sanctionedTeacherPosts: Int = 7,
    val vacantHeadTeacher: Int = 0,
    val vacantAssistantTeacher: Int = 0,
    // জমি, বৃক্ষ, নলকূপ
    val landAmount: String = "",
    val deedNo: String = "",
    val khatianNo: String = "",
    val dagNo: String = "",
    val mutationDone: String = "হ্যাঁ",
    val treesFruit: Int = 0,
    val treesTimber: Int = 0,
    val treesMedicinal: Int = 0,
    val treesOrnamental: Int = 0,
    val tubewellWorking: Int = 0,
    val tubewellBroken: Int = 0,
    val tubewellDeepSafe: Int = 0,
    val tubewellSubmersible: Int = 0,
    // ৩৯টি বিদ্যালয়ের তথ্যাবলী
    val schoolInfoItems: List<MonthlyReturnSchoolItem> = defaultSchoolInfoItems(),
    // সময়সূচি ও স্লট সেটিংস
    val scheduleCode: String = "০২",
    val defaultInTime: String = "০৯",
    val defaultOutTime: String = "০৪",
    val minTeacherSlots: Int = 7,
    val trimEmptyTeacherSlots: Boolean = false,
    val showEnglishMonthInAttendanceCorner: Boolean = false,
    val bnFontId: String = "sutonny_mj",
    val enFontId: String = "arimo",
    val fontSizes: MonthlyReturnFontSizeSettings = MonthlyReturnFontSizeSettings(),
    val hiddenPdfGroupIds: Set<String> = emptySet(),
    val hiddenPdfSubIds: Set<String> = emptySet(),
    val englishDigitFieldIds: Set<String> = emptySet(),
    val boldOverrides: Map<String, Boolean> = emptyMap(),
    val colWidthScales: Map<String, Float> = emptyMap()
) {
    fun isPdfGroupHidden(groupId: String): Boolean = groupId in hiddenPdfGroupIds

    fun isPdfSubHidden(subId: String): Boolean = subId in hiddenPdfSubIds

    fun isPdfPartHidden(groupId: String, vararg subIds: String): Boolean =
        (groupId in hiddenPdfGroupIds) || subIds.any { it in hiddenPdfSubIds }

    fun hiddenSubCountForGroup(groupId: String): Int {
        val prefix = "$groupId:"
        return hiddenPdfSubIds.count { it.startsWith(prefix) }
    }

    fun withPdfGroupHidden(groupId: String, hidden: Boolean): MonthlyReturnSchoolMeta =
        copy(
            hiddenPdfGroupIds = if (hidden) {
                hiddenPdfGroupIds + groupId
            } else {
                hiddenPdfGroupIds - groupId
            }
        )

    fun withPdfSubHidden(subId: String, hidden: Boolean): MonthlyReturnSchoolMeta =
        copy(
            hiddenPdfSubIds = if (hidden) {
                hiddenPdfSubIds + subId
            } else {
                hiddenPdfSubIds - subId
            }
        )

    fun clearPdfSubHiddenForGroup(groupId: String): MonthlyReturnSchoolMeta {
        val prefix = "$groupId:"
        return copy(hiddenPdfSubIds = hiddenPdfSubIds.filterNot { it.startsWith(prefix) }.toSet())
    }

    fun isEnglishPreserved(vararg keys: String): Boolean =
        keys.any { key ->
            key in englishDigitFieldIds ||
                (':' in key && key.substringBefore(':') in englishDigitFieldIds)
        }

    fun withEnglishPreserved(key: String, enabled: Boolean): MonthlyReturnSchoolMeta =
        copy(
            englishDigitFieldIds = if (enabled) {
                englishDigitFieldIds + key
            } else {
                englishDigitFieldIds - key
            }
        )

    fun formatTextForPdf(raw: String, vararg keys: String): String =
        if (isEnglishPreserved(*keys)) raw else bn(raw)

    fun formatIntForPdf(
        value: Int,
        dashIfZero: Boolean = false,
        pad2: Boolean = true,
        vararg keys: String
    ): String {
        val safe = value.coerceAtLeast(0)
        if (safe <= 0 && dashIfZero) return "-"
        val base = if (pad2) safe.toString().padStart(2, '0') else safe.toString()
        return if (isEnglishPreserved(*keys)) base else bn(base)
    }

    fun formatMonthTitleForPdf(year: Int, month: Int): String {
        val yr = if (isEnglishPreserved("THIS_MONTH", "THIS_MONTH:month")) {
            year.toString()
        } else {
            bn(year.toString())
        }
        return "${returnMonthNameBn(month)}/ $yr"
    }

    fun isBoldFor(key: String, defaultBold: Boolean): Boolean =
        boldOverrides[key] ?: defaultBold

    fun withBoldOverride(key: String, bold: Boolean): MonthlyReturnSchoolMeta =
        copy(boldOverrides = boldOverrides + (key to bold))

    fun withBoldPresetAllHeaders(allBold: Boolean): MonthlyReturnSchoolMeta {
        val next = boldOverrides.toMutableMap()
        RETURN_BOLD_SPECS.filter { it.isHeaderOrTitle && !it.defaultBold }.forEach { spec ->
            if (allBold) next[spec.key] = true else next.remove(spec.key)
        }
        return copy(boldOverrides = next)
    }

    fun colScaleFor(key: String): Float =
        (colWidthScales[key] ?: 1.0f).coerceIn(0.50f, 2.00f)

    fun withColScale(key: String, scale: Float): MonthlyReturnSchoolMeta {
        val clamped = scale.coerceIn(0.50f, 2.00f)
        val next = colWidthScales.toMutableMap()
        if (kotlin.math.abs(clamped - 1.0f) < 0.01f) {
            next.remove(key)
        } else {
            next[key] = clamped
        }
        return copy(colWidthScales = next)
    }

    fun resolveScaledWidths(
        baseWidths: FloatArray,
        targetTotalW: Float,
        keys: List<String>
    ): FloatArray {
        if (colWidthScales.isEmpty() || baseWidths.isEmpty()) return baseWidths
        var anyNonDefault = false
        for (k in keys) {
            val s = colWidthScales[k]
            if (s != null && kotlin.math.abs(s - 1.0f) >= 0.005f) {
                anyNonDefault = true
                break
            }
        }
        if (!anyNonDefault) return baseWidths
        val raw = FloatArray(baseWidths.size) { idx ->
            val k = keys.getOrNull(idx)
            val s = if (k != null) colScaleFor(k) else 1.0f
            (baseWidths[idx] * s).coerceAtLeast(6.0f)
        }
        val rawSum = raw.sum().coerceAtLeast(1.0f)
        val ratio = targetTotalW / rawSum
        return FloatArray(baseWidths.size) { idx -> raw[idx] * ratio }
    }
}

object ReturnBoldKeys {
    const val PAGE1_HEADER_TITLE = "PAGE1_HEADER_TITLE"
    const val PAGE1_SCHOOL_NAME = "PAGE1_SCHOOL_NAME"
    const val PAGE1_MONTH_SCHOOL_NO = "PAGE1_MONTH_SCHOOL_NO"
    const val PAGE1_STATUS_DIST_DAYS = "PAGE1_STATUS_DIST_DAYS"
    const val ADDRESS_STRIP_LABELS = "ADDRESS_STRIP_LABELS"
    const val ADDRESS_STRIP_VALUES = "ADDRESS_STRIP_VALUES"
    const val ADDRESS_STRIP_EMAIL = "ADDRESS_STRIP_EMAIL"
    const val UPPER_META_LABELS = "UPPER_META_LABELS"
    const val UPPER_META_VALUES = "UPPER_META_VALUES"
    const val SCHOLARSHIP_HEADER = "SCHOLARSHIP_HEADER"
    const val SCHOLARSHIP_BODY = "SCHOLARSHIP_BODY"
    const val TEACHER_TITLE_BANNER = "TEACHER_TITLE_BANNER"
    const val TEACHER_COL_HEADERS = "TEACHER_COL_HEADERS"
    const val TEACHER_DATA_NAMES = "TEACHER_DATA_NAMES"
    const val TEACHER_DATA_OTHER = "TEACHER_DATA_OTHER"
    const val SCHOOL_INFO_TITLE = "SCHOOL_INFO_TITLE"
    const val SCHOOL_INFO_HEADERS = "SCHOOL_INFO_HEADERS"
    const val SCHOOL_INFO_LABELS = "SCHOOL_INFO_LABELS"
    const val SCHOOL_INFO_VALUES = "SCHOOL_INFO_VALUES"
    const val STUDENT_TITLE = "STUDENT_TITLE"
    const val STUDENT_HEADERS = "STUDENT_HEADERS"
    const val STUDENT_CLASS_LABELS = "STUDENT_CLASS_LABELS"
    const val STUDENT_DATA = "STUDENT_DATA"
    const val STUDENT_TOTAL_ROW = "STUDENT_TOTAL_ROW"
    const val SURVEY_TITLE = "SURVEY_TITLE"
    const val SURVEY_HEADERS = "SURVEY_HEADERS"
    const val SURVEY_DATA = "SURVEY_DATA"
    const val SURVEY_TOTAL_ROW = "SURVEY_TOTAL_ROW"
    const val SMALL_TABLES_TITLES = "SMALL_TABLES_TITLES"
    const val SMALL_TABLES_HEADERS = "SMALL_TABLES_HEADERS"
    const val SMALL_TABLES_VALUES = "SMALL_TABLES_VALUES"
    const val DROPOUT_TITLE = "DROPOUT_TITLE"
    const val DROPOUT_HEADERS = "DROPOUT_HEADERS"
    const val DROPOUT_DATA = "DROPOUT_DATA"
    const val ATTENDANCE_TITLE = "ATTENDANCE_TITLE"
    const val ATTENDANCE_HEADERS = "ATTENDANCE_HEADERS"
    const val ATTENDANCE_DATA = "ATTENDANCE_DATA"
    const val READING_TITLE = "READING_TITLE"
    const val READING_HEADERS = "READING_HEADERS"
    const val READING_DATA = "READING_DATA"
    const val LAST_EXAM_TITLE = "LAST_EXAM_TITLE"
    const val LAST_EXAM_HEADERS = "LAST_EXAM_HEADERS"
    const val LAST_EXAM_DATA = "LAST_EXAM_DATA"
    const val BASELINE_TITLE = "BASELINE_TITLE"
    const val BASELINE_HEADERS = "BASELINE_HEADERS"
    const val BASELINE_DATA = "BASELINE_DATA"
    const val PAGE2_SIGNATURES = "PAGE2_SIGNATURES"
    const val PAGE2_ATTESTATION = "PAGE2_ATTESTATION"
}

data class ReturnBoldSpec(
    val key: String,
    val labelBn: String,
    val groupTitleBn: String,
    val defaultBold: Boolean,
    val isHeaderOrTitle: Boolean
)

val RETURN_BOLD_SPECS: List<ReturnBoldSpec> = listOf(
    ReturnBoldSpec(ReturnBoldKeys.PAGE1_HEADER_TITLE, "উপরের শিরোনাম (জেলা/উপজেলা)", "১. শিরোনাম ও ঠিকানা", true, true),
    ReturnBoldSpec(ReturnBoldKeys.PAGE1_SCHOOL_NAME, "বিদ্যালয়ের নাম", "১. শিরোনাম ও ঠিকানা", true, true),
    ReturnBoldSpec(ReturnBoldKeys.PAGE1_MONTH_SCHOOL_NO, "মাস ও বিদ্যালয় নং", "১. শিরোনাম ও ঠিকানা", true, true),
    ReturnBoldSpec(ReturnBoldKeys.PAGE1_STATUS_DIST_DAYS, "দূরত্ব, কার্যদিবস ও পাঠদিবস", "১. শিরোনাম ও ঠিকানা", false, false),
    ReturnBoldSpec(ReturnBoldKeys.ADDRESS_STRIP_LABELS, "ঠিকানা সারির লেবেলসমূহ", "১. শিরোনাম ও ঠিকানা", true, true),
    ReturnBoldSpec(ReturnBoldKeys.ADDRESS_STRIP_VALUES, "ঠিকানা সারির তথ্য (ই-মেইল বাদে)", "১. শিরোনাম ও ঠিকানা", true, false),
    ReturnBoldSpec(ReturnBoldKeys.ADDRESS_STRIP_EMAIL, "ঠিকানা সারির ই-মেইল", "১. শিরোনাম ও ঠিকানা", false, false),
    ReturnBoldSpec(ReturnBoldKeys.UPPER_META_LABELS, "সাধারণ তথ্য বক্সের লেবেল", "২. সাধারণ তথ্য ও বৃত্তি", false, true),
    ReturnBoldSpec(ReturnBoldKeys.UPPER_META_VALUES, "সাধারণ তথ্য বক্সের মান", "২. সাধারণ তথ্য ও বৃত্তি", false, false),
    ReturnBoldSpec(ReturnBoldKeys.SCHOLARSHIP_HEADER, "বৃত্তি পরীক্ষা ও ফলাফল হেডার", "২. সাধারণ তথ্য ও বৃত্তি", false, true),
    ReturnBoldSpec(ReturnBoldKeys.SCHOLARSHIP_BODY, "বৃত্তি পরীক্ষার ছক ও সংখ্যা", "২. সাধারণ তথ্য ও বৃত্তি", false, false),
    ReturnBoldSpec(ReturnBoldKeys.TEACHER_TITLE_BANNER, "শিক্ষক তথ্য শিরোনাম ও পদসংখ্যা", "৩. শিক্ষক তথ্য ও তথ্যাবলী", true, true),
    ReturnBoldSpec(ReturnBoldKeys.TEACHER_COL_HEADERS, "শিক্ষক টেবিলের কলাম হেডার", "৩. শিক্ষক তথ্য ও তথ্যাবলী", false, true),
    ReturnBoldSpec(ReturnBoldKeys.TEACHER_DATA_NAMES, "শিক্ষকের নাম ও মোবাইল (ডেটা)", "৩. শিক্ষক তথ্য ও তথ্যাবলী", false, false),
    ReturnBoldSpec(ReturnBoldKeys.TEACHER_DATA_OTHER, "শিক্ষকের পদবী, বেতন ও অন্যান্য তথ্য", "৩. শিক্ষক তথ্য ও তথ্যাবলী", false, false),
    ReturnBoldSpec(ReturnBoldKeys.SCHOOL_INFO_TITLE, "বিদ্যালয়ের তথ্যাবলী শিরোনাম", "৩. শিক্ষক তথ্য ও তথ্যাবলী", true, true),
    ReturnBoldSpec(ReturnBoldKeys.SCHOOL_INFO_HEADERS, "তথ্যাবলী কলাম হেডার", "৩. শিক্ষক তথ্য ও তথ্যাবলী", false, true),
    ReturnBoldSpec(ReturnBoldKeys.SCHOOL_INFO_LABELS, "তথ্যাবলী বাম বিবরণ", "৩. শিক্ষক তথ্য ও তথ্যাবলী", false, false),
    ReturnBoldSpec(ReturnBoldKeys.SCHOOL_INFO_VALUES, "তথ্যাবলী ডান পাশের মান", "৩. শিক্ষক তথ্য ও তথ্যাবলী", false, false),
    ReturnBoldSpec(ReturnBoldKeys.STUDENT_TITLE, "ছাত্র-ছাত্রীর তথ্য শিরোনাম", "৪. ছাত্র-ছাত্রী ও জরিপ", true, true),
    ReturnBoldSpec(ReturnBoldKeys.STUDENT_HEADERS, "ছাত্র-ছাত্রী কলাম হেডার", "৪. ছাত্র-ছাত্রী ও জরিপ", false, true),
    ReturnBoldSpec(ReturnBoldKeys.STUDENT_CLASS_LABELS, "শ্রেণি নাম (প্রাক ৪+ – ৫ম)", "৪. ছাত্র-ছাত্রী ও জরিপ", false, false),
    ReturnBoldSpec(ReturnBoldKeys.STUDENT_DATA, "ছাত্র-ছাত্রীর সংখ্যা ও উপস্থিতি ডেটা", "৪. ছাত্র-ছাত্রী ও জরিপ", false, false),
    ReturnBoldSpec(ReturnBoldKeys.STUDENT_TOTAL_ROW, "ছাত্র-ছাত্রী মোট সারি", "৪. ছাত্র-ছাত্রী ও জরিপ", false, true),
    ReturnBoldSpec(ReturnBoldKeys.SURVEY_TITLE, "জরিপ তথ্য শিরোনাম", "৪. ছাত্র-ছাত্রী ও জরিপ", true, true),
    ReturnBoldSpec(ReturnBoldKeys.SURVEY_HEADERS, "জরিপ কলাম হেডার", "৪. ছাত্র-ছাত্রী ও জরিপ", false, true),
    ReturnBoldSpec(ReturnBoldKeys.SURVEY_DATA, "জরিপ বয়স ও সংখ্যা ডেটা", "৪. ছাত্র-ছাত্রী ও জরিপ", false, false),
    ReturnBoldSpec(ReturnBoldKeys.SURVEY_TOTAL_ROW, "জরিপ মোট সারি", "৪. ছাত্র-ছাত্রী ও জরিপ", false, true),
    ReturnBoldSpec(ReturnBoldKeys.SMALL_TABLES_TITLES, "জমি, বৃক্ষ ও নলকূপ শিরোনাম", "৫. জমি, বৃক্ষ, নলকূপ ও ঝরে পড়া", true, true),
    ReturnBoldSpec(ReturnBoldKeys.SMALL_TABLES_HEADERS, "জমি, বৃক্ষ ও নলকূপ হেডার ও লেবেল", "৫. জমি, বৃক্ষ, নলকূপ ও ঝরে পড়া", false, true),
    ReturnBoldSpec(ReturnBoldKeys.SMALL_TABLES_VALUES, "জমি, বৃক্ষ ও নলকূপ মান/সংখ্যা", "৫. জমি, বৃক্ষ, নলকূপ ও ঝরে পড়া", false, false),
    ReturnBoldSpec(ReturnBoldKeys.DROPOUT_TITLE, "ঝরে পড়ার তথ্য শিরোনাম", "৫. জমি, বৃক্ষ, নলকূপ ও ঝরে পড়া", true, true),
    ReturnBoldSpec(ReturnBoldKeys.DROPOUT_HEADERS, "ঝরে পড়ার কলাম হেডার", "৫. জমি, বৃক্ষ, নলকূপ ও ঝরে পড়া", false, true),
    ReturnBoldSpec(ReturnBoldKeys.DROPOUT_DATA, "ঝরে পড়ার সংখ্যা ও হার ডেটা", "৫. জমি, বৃক্ষ, নলকূপ ও ঝরে পড়া", false, false),
    ReturnBoldSpec(ReturnBoldKeys.ATTENDANCE_TITLE, "উপস্থিতি তালিকা শিরোনাম (পৃষ্ঠা ২)", "৬. পৃষ্ঠা ২ (হাজিরা ও ফলাফল)", true, true),
    ReturnBoldSpec(ReturnBoldKeys.ATTENDANCE_HEADERS, "উপস্থিতি কলাম হেডার (তারিখ/আগমন/নাম)", "৬. পৃষ্ঠা ২ (হাজিরা ও ফলাফল)", false, true),
    ReturnBoldSpec(ReturnBoldKeys.ATTENDANCE_DATA, "উপস্থিতি তারিখ ও সময় ডেটা", "৬. পৃষ্ঠা ২ (হাজিরা ও ফলাফল)", false, false),
    ReturnBoldSpec(ReturnBoldKeys.READING_TITLE, "পঠন দক্ষতা শিরোনাম", "৬. পৃষ্ঠা ২ (হাজিরা ও ফলাফল)", true, true),
    ReturnBoldSpec(ReturnBoldKeys.READING_HEADERS, "পঠন দক্ষতা কলাম হেডার", "৬. পৃষ্ঠা ২ (হাজিরা ও ফলাফল)", false, true),
    ReturnBoldSpec(ReturnBoldKeys.READING_DATA, "পঠন দক্ষতা ডেটা", "৬. পৃষ্ঠা ২ (হাজিরা ও ফলাফল)", false, false),
    ReturnBoldSpec(ReturnBoldKeys.LAST_EXAM_TITLE, "চূড়ান্ত মূল্যায়ন শিরোনাম", "৬. পৃষ্ঠা ২ (হাজিরা ও ফলাফল)", true, true),
    ReturnBoldSpec(ReturnBoldKeys.LAST_EXAM_HEADERS, "চূড়ান্ত মূল্যায়ন কলাম হেডার", "৬. পৃষ্ঠা ২ (হাজিরা ও ফলাফল)", false, true),
    ReturnBoldSpec(ReturnBoldKeys.LAST_EXAM_DATA, "চূড়ান্ত মূল্যায়ন ডেটা ও মোট", "৬. পৃষ্ঠা ২ (হাজিরা ও ফলাফল)", false, false),
    ReturnBoldSpec(ReturnBoldKeys.BASELINE_TITLE, "বেস লাইন সার্ভে শিরোনাম", "৬. পৃষ্ঠা ২ (হাজিরা ও ফলাফল)", true, true),
    ReturnBoldSpec(ReturnBoldKeys.BASELINE_HEADERS, "বেস লাইন কলাম হেডার", "৬. পৃষ্ঠা ২ (হাজিরা ও ফলাফল)", false, true),
    ReturnBoldSpec(ReturnBoldKeys.BASELINE_DATA, "বেস লাইন শ্রেণি, বিষয় ও ডেটা", "৬. পৃষ্ঠা ২ (হাজিরা ও ফলাফল)", false, false),
    ReturnBoldSpec(ReturnBoldKeys.PAGE2_SIGNATURES, "পৃষ্ঠা ২ স্বাক্ষর ও পদবীসমূহ", "৬. পৃষ্ঠা ২ (হাজিরা ও ফলাফল)", false, false),
    ReturnBoldSpec(ReturnBoldKeys.PAGE2_ATTESTATION, "পৃষ্ঠা ২ প্রত্যয়ন বক্তব্য", "৬. পৃষ্ঠা ২ (হাজিরা ও ফলাফল)", false, false)
)

object ReturnColWidthKeys {
    const val TOP_MONTH_BOX = "TOP:month_col"
    const val TOP_SCHOOL_NO_BOX = "TOP:school_no_col"
    const val META_COL_CLUSTER = "META:col_cluster"
    const val META_COL_ESTABLISHED = "META:col_established"
    const val META_COL_CODES = "META:col_codes"
    const val META_COL_MEETINGS = "META:col_meetings"
    const val META_COL_BANK = "META:col_bank"
    const val META_COL_SCHOLARSHIP = "META:col_scholarship"
    const val META_LABEL_RATIO = "META:label_ratio"
    const val SCHOLARSHIP_LABEL_COLS = "SCHOLARSHIP:label_cols"
    const val SCHOLARSHIP_VAL_COLS = "SCHOLARSHIP:val_cols"

    const val INFO_COL_LABEL = "INFO:col_label"
    const val INFO_COL_VALUE = "INFO:col_value"

    const val TEACHER_COL_SERIAL = "TEACHER:col_serial"
    const val TEACHER_COL_NAME = "TEACHER:col_name"
    const val TEACHER_COL_DESIG = "TEACHER:col_desig"
    const val TEACHER_COL_BANK = "TEACHER:col_bank"
    const val TEACHER_COL_QUAL = "TEACHER:col_qual"
    const val TEACHER_COL_DOB = "TEACHER:col_dob"
    const val TEACHER_GRP_CL = "TEACHER:grp_cl"
    const val TEACHER_GRP_JOINING = "TEACHER:grp_joining"
    const val TEACHER_COL_PAY = "TEACHER:col_pay"
    const val TEACHER_COL_TRAINING = "TEACHER:col_training"
    const val TEACHER_COL_SIG = "TEACHER:col_sig"

    const val STUDENT_COL_CLASS = "STUDENT:col_class"
    const val STUDENT_GRP_TOTAL = "STUDENT:grp_total"
    const val STUDENT_COL_HINDU = "STUDENT:col_hindu"
    const val STUDENT_GRP_SPECIAL = "STUDENT:grp_special"
    const val STUDENT_GRP_AVG = "STUDENT:grp_avg"
    const val STUDENT_GRP_RATE = "STUDENT:grp_rate"

    const val SURVEY_COL_AGE = "SURVEY:col_age"
    const val SURVEY_GRP_SURVEYED = "SURVEY:grp_surveyed"
    const val SURVEY_GRP_OWN = "SURVEY:grp_own"
    const val SURVEY_GRP_OTHER = "SURVEY:grp_other"
    const val SURVEY_GRP_UNADMITTED = "SURVEY:grp_unadmitted"
    const val SURVEY_GRP_DROPOUT = "SURVEY:grp_dropout"
    const val SURVEY_GRP_OUTSIDE = "SURVEY:grp_outside"

    const val LAND_COL_LABEL = "LAND:col_label"
    const val LAND_COL_VAL = "LAND:col_val"
    const val TREE_COL_LABEL = "TREE:col_label"
    const val TREE_COL_VAL = "TREE:col_val"
    const val TUBEWELL_COL_LABEL = "TUBEWELL:col_label"
    const val TUBEWELL_COL_VAL = "TUBEWELL:col_val"

    const val DROPOUT_GRP_5Y = "DROPOUT:grp_5y"
    const val DROPOUT_GRP_EXAM = "DROPOUT:grp_exam"
    const val DROPOUT_GRP_REP = "DROPOUT:grp_rep"
    const val DROPOUT_GRP_TRANS = "DROPOUT:grp_trans"
    const val DROPOUT_GRP_COUNT = "DROPOUT:grp_count"
    const val DROPOUT_GRP_RATE = "DROPOUT:grp_rate"

    const val ATT_COL_DATE = "ATT:col_date"
    const val ATT_GRP_IN = "ATT:grp_in"
    const val ATT_GRP_OUT = "ATT:grp_out"
    const val ATT_GRP_SIG = "ATT:grp_sig"

    const val READ_COL_CLASS = "READ:col_class"
    const val READ_COL_COUNT = "READ:col_count"
    const val READ_GRP_FLUENT = "READ:grp_fluent"
    const val READ_GRP_ASSISTED = "READ:grp_assisted"
    const val READ_GRP_UNABLE = "READ:grp_unable"

    const val EXAM_COL_CLASS = "EXAM:col_class"
    const val EXAM_GRP_ADMITTED = "EXAM:grp_admitted"
    const val EXAM_GRP_APPEARED = "EXAM:grp_appeared"
    const val EXAM_GRP_PASSED = "EXAM:grp_passed"
    const val EXAM_GRP_FAILED = "EXAM:grp_failed"

    const val BASE_COL_CLASS = "BASE:col_class"
    const val BASE_COL_ADMITTED = "BASE:col_admitted"
    const val BASE_COL_SUBJECT = "BASE:col_subject"
    const val BASE_COL_COMPLETED = "BASE:col_completed"
    const val BASE_COL_GOOD = "BASE:col_good"
    const val BASE_COL_AVERAGE = "BASE:col_average"
    const val BASE_COL_BELOW = "BASE:col_below"
    const val BASE_COL_EXCLUDED = "BASE:col_excluded"
}

data class ReturnColWidthSpec(
    val key: String,
    val labelBn: String,
    val sectionTitleBn: String,
    val isGrouped: Boolean
)

val RETURN_COL_WIDTH_SPECS: List<ReturnColWidthSpec> = listOf(
    ReturnColWidthSpec(ReturnColWidthKeys.TOP_MONTH_BOX, "মাস বক্স", "১. সাধারণ তথ্য ও উপরের অংশ", false),
    ReturnColWidthSpec(ReturnColWidthKeys.TOP_SCHOOL_NO_BOX, "বিদ্যালয় নং বক্স", "১. সাধারণ তথ্য ও উপরের অংশ", false),
    ReturnColWidthSpec(ReturnColWidthKeys.META_COL_CLUSTER, "ক্লাস্টার / UAPEO বক্স", "১. সাধারণ তথ্য ও উপরের অংশ", false),
    ReturnColWidthSpec(ReturnColWidthKeys.META_COL_ESTABLISHED, "স্থাপিত / নির্মাণ বক্স", "১. সাধারণ তথ্য ও উপরের অংশ", false),
    ReturnColWidthSpec(ReturnColWidthKeys.META_COL_CODES, "EMIS / কোড / গ্রেড বক্স", "১. সাধারণ তথ্য ও উপরের অংশ", false),
    ReturnColWidthSpec(ReturnColWidthKeys.META_COL_MEETINGS, "SMC ও স্টাফ সভা বক্স", "১. সাধারণ তথ্য ও উপরের অংশ", false),
    ReturnColWidthSpec(ReturnColWidthKeys.META_COL_BANK, "ব্যাংক হিসাব বক্স", "১. সাধারণ তথ্য ও উপরের অংশ", false),
    ReturnColWidthSpec(ReturnColWidthKeys.META_COL_SCHOLARSHIP, "বৃত্তি পরীক্ষা বক্স", "১. সাধারণ তথ্য ও উপরের অংশ", false),
    ReturnColWidthSpec(ReturnColWidthKeys.META_LABEL_RATIO, "মেটা বক্স লেবেল প্রস্থ (সব বক্স)", "১. সাধারণ তথ্য ও উপরের অংশ", true),
    ReturnColWidthSpec(ReturnColWidthKeys.SCHOLARSHIP_LABEL_COLS, "বৃত্তি: বিবরণ কলাম (২টি)", "১. সাধারণ তথ্য ও উপরের অংশ", true),
    ReturnColWidthSpec(ReturnColWidthKeys.SCHOLARSHIP_VAL_COLS, "বৃত্তি: সংখ্যা কলাম (২টি)", "১. সাধারণ তথ্য ও উপরের অংশ", true),

    ReturnColWidthSpec(ReturnColWidthKeys.INFO_COL_LABEL, "বিবরণ কলাম (বাম)", "২. বিদ্যালয়ের তথ্যাবলী (ডান)", false),
    ReturnColWidthSpec(ReturnColWidthKeys.INFO_COL_VALUE, "তথ্যের মান কলাম (ডান)", "২. বিদ্যালয়ের তথ্যাবলী (ডান)", false),

    ReturnColWidthSpec(ReturnColWidthKeys.TEACHER_COL_SERIAL, "ক্র. নং", "৩. শিক্ষক তথ্য টেবিল", false),
    ReturnColWidthSpec(ReturnColWidthKeys.TEACHER_COL_NAME, "নাম ও মোবাইল", "৩. শিক্ষক তথ্য টেবিল", false),
    ReturnColWidthSpec(ReturnColWidthKeys.TEACHER_COL_DESIG, "পদবী", "৩. শিক্ষক তথ্য টেবিল", false),
    ReturnColWidthSpec(ReturnColWidthKeys.TEACHER_COL_BANK, "ব্যাংক হিসাব", "৩. শিক্ষক তথ্য টেবিল", false),
    ReturnColWidthSpec(ReturnColWidthKeys.TEACHER_COL_QUAL, "শিক্ষাগত যোগ্যতা", "৩. শিক্ষক তথ্য টেবিল", false),
    ReturnColWidthSpec(ReturnColWidthKeys.TEACHER_COL_DOB, "জন্মতারিখ", "৩. শিক্ষক তথ্য টেবিল", false),
    ReturnColWidthSpec(ReturnColWidthKeys.TEACHER_GRP_CL, "নৈমিত্তিক ছুটি (২ কলাম)", "৩. শিক্ষক তথ্য টেবিল", true),
    ReturnColWidthSpec(ReturnColWidthKeys.TEACHER_GRP_JOINING, "যোগদানের তারিখসমূহ (৪ কলাম)", "৩. শিক্ষক তথ্য টেবিল", true),
    ReturnColWidthSpec(ReturnColWidthKeys.TEACHER_COL_PAY, "মূল বেতন", "৩. শিক্ষক তথ্য টেবিল", false),
    ReturnColWidthSpec(ReturnColWidthKeys.TEACHER_COL_TRAINING, "বিষয়ভিত্তিক প্রশিক্ষণ", "৩. শিক্ষক তথ্য টেবিল", false),
    ReturnColWidthSpec(ReturnColWidthKeys.TEACHER_COL_SIG, "পূর্ণ নাম স্বাক্ষর", "৩. শিক্ষক তথ্য টেবিল", false),

    ReturnColWidthSpec(ReturnColWidthKeys.STUDENT_COL_CLASS, "শ্রেণি", "৪. ছাত্র-ছাত্রীর তথ্য টেবিল", false),
    ReturnColWidthSpec(ReturnColWidthKeys.STUDENT_GRP_TOTAL, "মোট ছাত্র-ছাত্রী (৩ কলাম)", "৪. ছাত্র-ছাত্রীর তথ্য টেবিল", true),
    ReturnColWidthSpec(ReturnColWidthKeys.STUDENT_COL_HINDU, "মোট হিন্দু", "৪. ছাত্র-ছাত্রীর তথ্য টেবিল", false),
    ReturnColWidthSpec(ReturnColWidthKeys.STUDENT_GRP_SPECIAL, "বিশেষ চাহিদা (৩ কলাম)", "৪. ছাত্র-ছাত্রীর তথ্য টেবিল", true),
    ReturnColWidthSpec(ReturnColWidthKeys.STUDENT_GRP_AVG, "গড় উপস্থিতি (৩ কলাম)", "৪. ছাত্র-ছাত্রীর তথ্য টেবিল", true),
    ReturnColWidthSpec(ReturnColWidthKeys.STUDENT_GRP_RATE, "উপস্থিতির হার (৩ কলাম)", "৪. ছাত্র-ছাত্রীর তথ্য টেবিল", true),

    ReturnColWidthSpec(ReturnColWidthKeys.SURVEY_COL_AGE, "বয়স", "৫. জরিপ তথ্য টেবিল", false),
    ReturnColWidthSpec(ReturnColWidthKeys.SURVEY_GRP_SURVEYED, "জরিপকৃত শিশু (৩ কলাম)", "৫. জরিপ তথ্য টেবিল", true),
    ReturnColWidthSpec(ReturnColWidthKeys.SURVEY_GRP_OWN, "নিজ বিদ্যালয়ে ভর্তি (৩ কলাম)", "৫. জরিপ তথ্য টেবিল", true),
    ReturnColWidthSpec(ReturnColWidthKeys.SURVEY_GRP_OTHER, "অন্য বিদ্যালয়ে ভর্তি (৩ কলাম)", "৫. জরিপ তথ্য টেবিল", true),
    ReturnColWidthSpec(ReturnColWidthKeys.SURVEY_GRP_UNADMITTED, "অভর্তি (৩ কলাম)", "৫. জরিপ তথ্য টেবিল", true),
    ReturnColWidthSpec(ReturnColWidthKeys.SURVEY_GRP_DROPOUT, "এ বছরে ঝরে পড়া (৩ কলাম)", "৫. জরিপ তথ্য টেবিল", true),
    ReturnColWidthSpec(ReturnColWidthKeys.SURVEY_GRP_OUTSIDE, "বাহির থেকে আগত (৩ কলাম)", "৫. জরিপ তথ্য টেবিল", true),

    ReturnColWidthSpec(ReturnColWidthKeys.LAND_COL_LABEL, "জমি: বিবরণ কলাম", "৬. জমি, বৃক্ষ ও নলকূপ", false),
    ReturnColWidthSpec(ReturnColWidthKeys.LAND_COL_VAL, "জমি: মান কলাম", "৬. জমি, বৃক্ষ ও নলকূপ", false),
    ReturnColWidthSpec(ReturnColWidthKeys.TREE_COL_LABEL, "বৃক্ষ: ধরণ কলাম", "৬. জমি, বৃক্ষ ও নলকূপ", false),
    ReturnColWidthSpec(ReturnColWidthKeys.TREE_COL_VAL, "বৃক্ষ: মোট কলাম", "৬. জমি, বৃক্ষ ও নলকূপ", false),
    ReturnColWidthSpec(ReturnColWidthKeys.TUBEWELL_COL_LABEL, "নলকূপ: ধরণ কলাম", "৬. জমি, বৃক্ষ ও নলকূপ", false),
    ReturnColWidthSpec(ReturnColWidthKeys.TUBEWELL_COL_VAL, "নলকূপ: সংখ্যা কলাম", "৬. জমি, বৃক্ষ ও নলকূপ", false),

    ReturnColWidthSpec(ReturnColWidthKeys.DROPOUT_GRP_5Y, "৫ বছর আগে ১ম শ্রেণিতে (৩ কলাম)", "৭. ঝরে পড়ার তথ্য টেবিল", true),
    ReturnColWidthSpec(ReturnColWidthKeys.DROPOUT_GRP_EXAM, "গত চূড়ান্ত মূল্যায়ন (৩ কলাম)", "৭. ঝরে পড়ার তথ্য টেবিল", true),
    ReturnColWidthSpec(ReturnColWidthKeys.DROPOUT_GRP_REP, "পুনরাবৃত্তি শিশু (৩ কলাম)", "৭. ঝরে পড়ার তথ্য টেবিল", true),
    ReturnColWidthSpec(ReturnColWidthKeys.DROPOUT_GRP_TRANS, "অন্য বিদ্যালয়ে গমন (৩ কলাম)", "৭. ঝরে পড়ার তথ্য টেবিল", true),
    ReturnColWidthSpec(ReturnColWidthKeys.DROPOUT_GRP_COUNT, "ঝরে পড়া সংখ্যা (৩ কলাম)", "৭. ঝরে পড়ার তথ্য টেবিল", true),
    ReturnColWidthSpec(ReturnColWidthKeys.DROPOUT_GRP_RATE, "ঝরে পড়ার হার (৩ কলাম)", "৭. ঝরে পড়ার তথ্য টেবিল", true),

    ReturnColWidthSpec(ReturnColWidthKeys.ATT_COL_DATE, "তারিখ কলাম", "৮. শিক্ষক উপস্থিতি তালিকা (পৃষ্ঠা ২)", false),
    ReturnColWidthSpec(ReturnColWidthKeys.ATT_GRP_IN, "আগমন কলামসমূহ (সব শিক্ষক)", "৮. শিক্ষক উপস্থিতি তালিকা (পৃষ্ঠা ২)", true),
    ReturnColWidthSpec(ReturnColWidthKeys.ATT_GRP_OUT, "প্রস্থান কলামসমূহ (সব শিক্ষক)", "৮. শিক্ষক উপস্থিতি তালিকা (পৃষ্ঠা ২)", true),
    ReturnColWidthSpec(ReturnColWidthKeys.ATT_GRP_SIG, "স্বাক্ষর ও নাম ঘরসমূহ (সব শিক্ষক)", "৮. শিক্ষক উপস্থিতি তালিকা (পৃষ্ঠা ২)", true),

    ReturnColWidthSpec(ReturnColWidthKeys.READ_COL_CLASS, "শ্রেণি", "৯. পঠন দক্ষতা টেবিল", false),
    ReturnColWidthSpec(ReturnColWidthKeys.READ_COL_COUNT, "শিক্ষার্থী সংখ্যা", "৯. পঠন দক্ষতা টেবিল", false),
    ReturnColWidthSpec(ReturnColWidthKeys.READ_GRP_FLUENT, "সাবলীল (বাংলা+ইংরেজি)", "৯. পঠন দক্ষতা টেবিল", true),
    ReturnColWidthSpec(ReturnColWidthKeys.READ_GRP_ASSISTED, "সহায়তায় (বাংলা+ইংরেজি)", "৯. পঠন দক্ষতা টেবিল", true),
    ReturnColWidthSpec(ReturnColWidthKeys.READ_GRP_UNABLE, "পারে না (বাংলা+ইংরেজি)", "৯. পঠন দক্ষতা টেবিল", true),

    ReturnColWidthSpec(ReturnColWidthKeys.EXAM_COL_CLASS, "শ্রেণি", "১০. গত চূড়ান্ত মূল্যায়ন টেবিল", false),
    ReturnColWidthSpec(ReturnColWidthKeys.EXAM_GRP_ADMITTED, "ভর্তিকৃত (মোট+ছাত্রী)", "১০. গত চূড়ান্ত মূল্যায়ন টেবিল", true),
    ReturnColWidthSpec(ReturnColWidthKeys.EXAM_GRP_APPEARED, "অংশগ্রহণকারী (মোট+ছাত্রী)", "১০. গত চূড়ান্ত মূল্যায়ন টেবিল", true),
    ReturnColWidthSpec(ReturnColWidthKeys.EXAM_GRP_PASSED, "উত্তীর্ণ (মোট+ছাত্রী)", "১০. গত চূড়ান্ত মূল্যায়ন টেবিল", true),
    ReturnColWidthSpec(ReturnColWidthKeys.EXAM_GRP_FAILED, "অনুত্তীর্ণ (মোট+ছাত্রী)", "১০. গত চূড়ান্ত মূল্যায়ন টেবিল", true),

    ReturnColWidthSpec(ReturnColWidthKeys.BASE_COL_CLASS, "শ্রেণি", "১১. বেস লাইন সার্ভে টেবিল", false),
    ReturnColWidthSpec(ReturnColWidthKeys.BASE_COL_ADMITTED, "ভর্তিকৃত শিক্ষার্থী", "১১. বেস লাইন সার্ভে টেবিল", false),
    ReturnColWidthSpec(ReturnColWidthKeys.BASE_COL_SUBJECT, "বিষয়", "১১. বেস লাইন সার্ভে টেবিল", false),
    ReturnColWidthSpec(ReturnColWidthKeys.BASE_COL_COMPLETED, "বেসলাইন সম্পূর্ণকারী", "১১. বেস লাইন সার্ভে টেবিল", false),
    ReturnColWidthSpec(ReturnColWidthKeys.BASE_COL_GOOD, "উত্তম", "১১. বেস লাইন সার্ভে টেবিল", false),
    ReturnColWidthSpec(ReturnColWidthKeys.BASE_COL_AVERAGE, "চলতিমান", "১১. বেস লাইন সার্ভে টেবিল", false),
    ReturnColWidthSpec(ReturnColWidthKeys.BASE_COL_BELOW, "চলতিমানের নিচে", "১১. বেস লাইন সার্ভে টেবিল", false),
    ReturnColWidthSpec(ReturnColWidthKeys.BASE_COL_EXCLUDED, "বেসলাইন বহির্ভূত", "১১. বেস লাইন সার্ভে টেবিল", false)
)

enum class ReturnPdfPartKind(val labelBn: String) {
    SECTION("অংশ"),
    COLUMN("কলাম"),
    ROW("রো / সারি"),
    TABLE("টেবিল")
}

data class ReturnPdfSubPartSpec(
    val id: String,
    val labelBn: String,
    val kind: ReturnPdfPartKind
)

fun returnPdfSubPartsFor(groupId: String, report: MonthlyReturnReport): List<ReturnPdfSubPartSpec> {
    return when (groupId) {
        "THIS_MONTH" -> listOf(
            ReturnPdfSubPartSpec("THIS_MONTH:month", "মাস ও সাল", ReturnPdfPartKind.SECTION),
            ReturnPdfSubPartSpec("THIS_MONTH:school_no", "বিদ্যালয় নং", ReturnPdfPartKind.SECTION),
            ReturnPdfSubPartSpec("THIS_MONTH:distance", "উপজেলা থেকে দূরত্ব", ReturnPdfPartKind.SECTION),
            ReturnPdfSubPartSpec("THIS_MONTH:working_days", "কার্য দিবস সংখ্যা", ReturnPdfPartKind.SECTION),
            ReturnPdfSubPartSpec("THIS_MONTH:teaching_days", "পাঠ দিবস সংখ্যা", ReturnPdfPartKind.SECTION)
        )
        "HOLIDAY_LEAVE" -> listOf(
            ReturnPdfSubPartSpec("HOLIDAY_LEAVE:cl_current", "নৈমিত্তিক ছুটি (চলতি মাস)", ReturnPdfPartKind.COLUMN),
            ReturnPdfSubPartSpec("HOLIDAY_LEAVE:cl_ytd", "নৈমিত্তিক ছুটি (এ পর্যন্ত)", ReturnPdfPartKind.COLUMN)
        )
        "TEACHER_ATTENDANCE_11_10" -> buildList {
            add(ReturnPdfSubPartSpec("TEACHER_ATTENDANCE_11_10:cycle_title", "মাস ও চক্রের শিরোনাম", ReturnPdfPartKind.SECTION))
            add(ReturnPdfSubPartSpec("TEACHER_ATTENDANCE_11_10:in_time", "আগমন সময়", ReturnPdfPartKind.COLUMN))
            add(ReturnPdfSubPartSpec("TEACHER_ATTENDANCE_11_10:out_time", "প্রস্থান সময়", ReturnPdfPartKind.COLUMN))
            add(ReturnPdfSubPartSpec("TEACHER_ATTENDANCE_11_10:teacher_names_p2", "শিক্ষকের পদবী ও নাম (২য় পাতা)", ReturnPdfPartKind.COLUMN))
            add(ReturnPdfSubPartSpec("TEACHER_ATTENDANCE_11_10:dates_11_end", "চলতি মাসের ১১–শেষ তারিখ", ReturnPdfPartKind.ROW))
            add(ReturnPdfSubPartSpec("TEACHER_ATTENDANCE_11_10:dates_1_10", "পরের মাসের ১–১০ তারিখ", ReturnPdfPartKind.ROW))
            val slots = if (report.meta.trimEmptyTeacherSlots) {
                report.teachers.size.coerceAtLeast(1)
            } else {
                maxOf(report.teachers.size, report.meta.minTeacherSlots).coerceAtLeast(1)
            }
            for (idx in 0 until slots) {
                val tName = report.teachers.getOrNull(idx)?.splitLinesNameAndMobile()?.first.orEmpty()
                val label = if (tName.isNotBlank()) "কলাম ${pad2Bn(idx + 1)}: $tName" else "শিক্ষক কলাম ${pad2Bn(idx + 1)}"
                add(ReturnPdfSubPartSpec("TEACHER_ATTENDANCE_11_10:slot_$idx", label, ReturnPdfPartKind.COLUMN))
            }
        }
        "TEACHERS_INFO" -> buildList {
            add(ReturnPdfSubPartSpec("TEACHERS_INFO:banner_stats", "অনুমোদিত, কর্মরত ও শূন্যপদ", ReturnPdfPartKind.SECTION))
            add(ReturnPdfSubPartSpec("TEACHERS_INFO:col_name_mobile", "শিক্ষকের নাম ও মোবাইল", ReturnPdfPartKind.COLUMN))
            add(ReturnPdfSubPartSpec("TEACHERS_INFO:col_designation", "পদবী", ReturnPdfPartKind.COLUMN))
            add(ReturnPdfSubPartSpec("TEACHERS_INFO:col_bank", "ব্যাংক হিসাব নম্বর", ReturnPdfPartKind.COLUMN))
            add(ReturnPdfSubPartSpec("TEACHERS_INFO:col_qualification", "শিক্ষাগত যোগ্যতা ও প্রশিক্ষণ", ReturnPdfPartKind.COLUMN))
            add(ReturnPdfSubPartSpec("TEACHERS_INFO:col_dob", "জন্মতারিখ", ReturnPdfPartKind.COLUMN))
            add(ReturnPdfSubPartSpec("TEACHERS_INFO:col_joining", "যোগদানের তারিখসমূহ (৪টি)", ReturnPdfPartKind.COLUMN))
            add(ReturnPdfSubPartSpec("TEACHERS_INFO:col_pay", "মূল বেতন", ReturnPdfPartKind.COLUMN))
            add(ReturnPdfSubPartSpec("TEACHERS_INFO:col_training", "বিষয়ভিত্তিক প্রশিক্ষণ (ICT)", ReturnPdfPartKind.COLUMN))
            report.teachers.forEachIndexed { idx, t ->
                val nm = t.splitLinesNameAndMobile().first.ifBlank { "শিক্ষক" }
                add(ReturnPdfSubPartSpec("TEACHERS_INFO:row_$idx", "সারি ${pad2Bn(idx + 1)}: $nm", ReturnPdfPartKind.ROW))
            }
        }
        "STUDENTS_COUNT" -> buildList {
            add(ReturnPdfSubPartSpec("STUDENTS_COUNT:col_boys_girls", "মোট ছাত্র-ছাত্রী (৩ কলাম)", ReturnPdfPartKind.COLUMN))
            add(ReturnPdfSubPartSpec("STUDENTS_COUNT:col_hindu", "মোট হিন্দু", ReturnPdfPartKind.COLUMN))
            add(ReturnPdfSubPartSpec("STUDENTS_COUNT:col_special", "বিশেষ চাহিদাসম্পন্ন (৩ কলাম)", ReturnPdfPartKind.COLUMN))
            report.studentRows.forEach { row ->
                add(ReturnPdfSubPartSpec("STUDENTS_COUNT:row_${row.classId}", "${row.classLabel} শ্রেণি", ReturnPdfPartKind.ROW))
            }
            add(ReturnPdfSubPartSpec("STUDENTS_COUNT:row_total", "মোট সারি", ReturnPdfPartKind.ROW))
        }
        "STUDENTS_ATTENDANCE" -> buildList {
            add(ReturnPdfSubPartSpec("STUDENTS_ATTENDANCE:col_avg", "গড় উপস্থিতি (৩ কলাম)", ReturnPdfPartKind.COLUMN))
            add(ReturnPdfSubPartSpec("STUDENTS_ATTENDANCE:col_rate", "গড় উপস্থিতির হার (৩ কলাম)", ReturnPdfPartKind.COLUMN))
            report.studentRows.forEach { row ->
                add(ReturnPdfSubPartSpec("STUDENTS_ATTENDANCE:row_${row.classId}", "${row.classLabel} শ্রেণি", ReturnPdfPartKind.ROW))
            }
            add(ReturnPdfSubPartSpec("STUDENTS_ATTENDANCE:row_total", "মোট সারি", ReturnPdfPartKind.ROW))
        }
        "SCHOOL_PROFILE" -> listOf(
            ReturnPdfSubPartSpec("SCHOOL_PROFILE:school_name", "বিদ্যালয়ের নাম ও উপজেলা/জেলা", ReturnPdfPartKind.SECTION),
            ReturnPdfSubPartSpec("SCHOOL_PROFILE:address_strip", "ঠিকানা সারি (গ্রাম–ইমেইল)", ReturnPdfPartKind.SECTION),
            ReturnPdfSubPartSpec("SCHOOL_PROFILE:established_box", "স্থাপিত, নির্মাণ ও পুনঃনির্মাণ", ReturnPdfPartKind.SECTION),
            ReturnPdfSubPartSpec("SCHOOL_PROFILE:codes_box", "EMIS, বিদ্যালয় কোড ও গ্রেড", ReturnPdfPartKind.SECTION),
            ReturnPdfSubPartSpec("SCHOOL_PROFILE:bank_box", "স্লিপ, বিদ্যালয় ও প্র.শি. হিসাব", ReturnPdfPartKind.SECTION)
        )
        "OFFICERS_INSPECTION" -> listOf(
            ReturnPdfSubPartSpec("OFFICERS_INSPECTION:cluster_uapeo", "ক্লাস্টার, UAPEO ও মোবাইল", ReturnPdfPartKind.SECTION),
            ReturnPdfSubPartSpec("OFFICERS_INSPECTION:meetings", "SMC অনুমোদন ও সভা তারিখ", ReturnPdfPartKind.SECTION),
            ReturnPdfSubPartSpec("OFFICERS_INSPECTION:scholarship", "বৃত্তি পরীক্ষা ও ফলাফল", ReturnPdfPartKind.TABLE),
            ReturnPdfSubPartSpec("OFFICERS_INSPECTION:inspection", "শেষ পরিদর্শন, পরিদর্শক ও পদবী", ReturnPdfPartKind.SECTION)
        )
        "SCHOOL_FACILITIES" -> buildList {
            add(ReturnPdfSubPartSpec("SCHOOL_FACILITIES:part_infra", "রো ১–১৩: ভবন, কক্ষ, বেঞ্চ ও আসবাব", ReturnPdfPartKind.SECTION))
            add(ReturnPdfSubPartSpec("SCHOOL_FACILITIES:part_digital", "রো ১৪–২৫: ল্যাপটপ, টয়লেট, ফ্যান ও বোর্ড", ReturnPdfPartKind.SECTION))
            add(ReturnPdfSubPartSpec("SCHOOL_FACILITIES:part_activities", "রো ২৬–৩৯: কর্নার, কাব, সমাবেশ ও পিটিএ", ReturnPdfPartKind.SECTION))
            report.meta.schoolInfoItems.forEachIndexed { idx, item ->
                add(
                    ReturnPdfSubPartSpec(
                        "SCHOOL_FACILITIES:item_${item.key}",
                        "${pad2Bn(idx + 1)}. ${item.label}",
                        ReturnPdfPartKind.ROW
                    )
                )
            }
        }
        "LAND_TREE_TUBEWELL" -> listOf(
            ReturnPdfSubPartSpec("LAND_TREE_TUBEWELL:table_land", "জমি সংক্রান্ত তথ্য", ReturnPdfPartKind.TABLE),
            ReturnPdfSubPartSpec("LAND_TREE_TUBEWELL:table_tree", "বৃক্ষ সংক্রান্ত তথ্য", ReturnPdfPartKind.TABLE),
            ReturnPdfSubPartSpec("LAND_TREE_TUBEWELL:table_tubewell", "নলকূপ তথ্য", ReturnPdfPartKind.TABLE),
            ReturnPdfSubPartSpec("LAND_TREE_TUBEWELL:land_amount", "জমির পরিমাণ", ReturnPdfPartKind.ROW),
            ReturnPdfSubPartSpec("LAND_TREE_TUBEWELL:deed_no", "দলিল নং", ReturnPdfPartKind.ROW),
            ReturnPdfSubPartSpec("LAND_TREE_TUBEWELL:khatian_no", "খতিয়ান নং", ReturnPdfPartKind.ROW),
            ReturnPdfSubPartSpec("LAND_TREE_TUBEWELL:dag_no", "দাগ নং", ReturnPdfPartKind.ROW),
            ReturnPdfSubPartSpec("LAND_TREE_TUBEWELL:mutation_done", "নামজারী হয়েছে কিনা", ReturnPdfPartKind.ROW)
        )
        "SURVEY_INFO" -> listOf(
            ReturnPdfSubPartSpec("SURVEY_INFO:col_surveyed", "জরিপকৃত শিশু", ReturnPdfPartKind.COLUMN),
            ReturnPdfSubPartSpec("SURVEY_INFO:col_own", "নিজ বিদ্যালয়ে ভর্তি", ReturnPdfPartKind.COLUMN),
            ReturnPdfSubPartSpec("SURVEY_INFO:col_other", "অন্য বিদ্যালয়ে ভর্তি", ReturnPdfPartKind.COLUMN),
            ReturnPdfSubPartSpec("SURVEY_INFO:col_unadmitted", "অভর্তি", ReturnPdfPartKind.COLUMN),
            ReturnPdfSubPartSpec("SURVEY_INFO:col_dropout", "এ বছরে ঝরে পড়া", ReturnPdfPartKind.COLUMN),
            ReturnPdfSubPartSpec("SURVEY_INFO:col_outside", "বাহির থেকে আগত", ReturnPdfPartKind.COLUMN),
            ReturnPdfSubPartSpec("SURVEY_INFO:row_4", "বয়স ৪+", ReturnPdfPartKind.ROW),
            ReturnPdfSubPartSpec("SURVEY_INFO:row_5", "বয়স ৫+", ReturnPdfPartKind.ROW),
            ReturnPdfSubPartSpec("SURVEY_INFO:row_6", "বয়স ৬+", ReturnPdfPartKind.ROW),
            ReturnPdfSubPartSpec("SURVEY_INFO:row_7", "বয়স ৭+", ReturnPdfPartKind.ROW),
            ReturnPdfSubPartSpec("SURVEY_INFO:row_8", "বয়স ৮+", ReturnPdfPartKind.ROW),
            ReturnPdfSubPartSpec("SURVEY_INFO:row_9", "বয়স ৯+", ReturnPdfPartKind.ROW),
            ReturnPdfSubPartSpec("SURVEY_INFO:row_10", "বয়স ১০+", ReturnPdfPartKind.ROW),
            ReturnPdfSubPartSpec("SURVEY_INFO:row_total", "মোট সারি", ReturnPdfPartKind.ROW)
        )
        "DROPOUT_INFO" -> listOf(
            ReturnPdfSubPartSpec("DROPOUT_INFO:col_enrolled_5y", "৫ বছর আগে ১ম শ্রেণিতে", ReturnPdfPartKind.COLUMN),
            ReturnPdfSubPartSpec("DROPOUT_INFO:col_last_exam", "গত বছর চূড়ান্ত মূল্যায়ন", ReturnPdfPartKind.COLUMN),
            ReturnPdfSubPartSpec("DROPOUT_INFO:col_repeater", "পুনরাবৃত্তি শিশু", ReturnPdfPartKind.COLUMN),
            ReturnPdfSubPartSpec("DROPOUT_INFO:col_transferred", "অন্য বিদ্যালয়ে গমনকৃত", ReturnPdfPartKind.COLUMN),
            ReturnPdfSubPartSpec("DROPOUT_INFO:col_dropout_count", "ঝরে পড়া শিশুর সংখ্যা", ReturnPdfPartKind.COLUMN),
            ReturnPdfSubPartSpec("DROPOUT_INFO:col_dropout_rate", "ঝরে পড়ার হার", ReturnPdfPartKind.COLUMN)
        )
        "READING_FLUENCY" -> listOf(
            ReturnPdfSubPartSpec("READING_FLUENCY:col_count", "শিক্ষার্থী সংখ্যা", ReturnPdfPartKind.COLUMN),
            ReturnPdfSubPartSpec("READING_FLUENCY:col_fluent", "সাবলীলভাবে পড়তে পারে", ReturnPdfPartKind.COLUMN),
            ReturnPdfSubPartSpec("READING_FLUENCY:col_assisted", "শিক্ষকের সহায়তায়", ReturnPdfPartKind.COLUMN),
            ReturnPdfSubPartSpec("READING_FLUENCY:col_unable", "একেবারেই পড়তে পারে না", ReturnPdfPartKind.COLUMN),
            ReturnPdfSubPartSpec("READING_FLUENCY:row_1", "১ম শ্রেণি", ReturnPdfPartKind.ROW),
            ReturnPdfSubPartSpec("READING_FLUENCY:row_2", "২য় শ্রেণি", ReturnPdfPartKind.ROW),
            ReturnPdfSubPartSpec("READING_FLUENCY:row_3", "৩য় শ্রেণি", ReturnPdfPartKind.ROW),
            ReturnPdfSubPartSpec("READING_FLUENCY:row_4", "৪র্থ শ্রেণি", ReturnPdfPartKind.ROW),
            ReturnPdfSubPartSpec("READING_FLUENCY:row_5", "৫ম শ্রেণি", ReturnPdfPartKind.ROW)
        )
        "LAST_FINAL_EXAM" -> buildList {
            add(ReturnPdfSubPartSpec("LAST_FINAL_EXAM:col_admitted", "মোট ভর্তিকৃত", ReturnPdfPartKind.COLUMN))
            add(ReturnPdfSubPartSpec("LAST_FINAL_EXAM:col_appeared", "পরীক্ষায় অংশগ্রহণকারী", ReturnPdfPartKind.COLUMN))
            add(ReturnPdfSubPartSpec("LAST_FINAL_EXAM:col_passed", "উত্তীর্ণ", ReturnPdfPartKind.COLUMN))
            add(ReturnPdfSubPartSpec("LAST_FINAL_EXAM:col_failed", "অনুত্তীর্ণ", ReturnPdfPartKind.COLUMN))
            report.lastExamRows.forEach { er ->
                add(ReturnPdfSubPartSpec("LAST_FINAL_EXAM:row_${er.classId}", "${er.classLabel} শ্রেণি", ReturnPdfPartKind.ROW))
            }
            add(ReturnPdfSubPartSpec("LAST_FINAL_EXAM:row_total", "মোট সারি", ReturnPdfPartKind.ROW))
        }
        "BASELINE_SURVEY" -> listOf(
            ReturnPdfSubPartSpec("BASELINE_SURVEY:col_admitted", "ভর্তিকৃত শিক্ষার্থী", ReturnPdfPartKind.COLUMN),
            ReturnPdfSubPartSpec("BASELINE_SURVEY:col_completed", "বেসলাইন সম্পূর্ণকারী", ReturnPdfPartKind.COLUMN),
            ReturnPdfSubPartSpec("BASELINE_SURVEY:col_good", "উত্তম", ReturnPdfPartKind.COLUMN),
            ReturnPdfSubPartSpec("BASELINE_SURVEY:col_average", "চলতিমান", ReturnPdfPartKind.COLUMN),
            ReturnPdfSubPartSpec("BASELINE_SURVEY:col_below", "চলতিমানের নিচে", ReturnPdfPartKind.COLUMN),
            ReturnPdfSubPartSpec("BASELINE_SURVEY:col_excluded", "বেসলাইন বহির্ভূত", ReturnPdfPartKind.COLUMN),
            ReturnPdfSubPartSpec("BASELINE_SURVEY:row_class_3", "৩য় শ্রেণি", ReturnPdfPartKind.ROW),
            ReturnPdfSubPartSpec("BASELINE_SURVEY:row_class_4", "৪র্থ শ্রেণি", ReturnPdfPartKind.ROW),
            ReturnPdfSubPartSpec("BASELINE_SURVEY:row_class_5", "৫ম শ্রেণি", ReturnPdfPartKind.ROW),
            ReturnPdfSubPartSpec("BASELINE_SURVEY:sub_bn", "বিষয়: বাংলা", ReturnPdfPartKind.ROW),
            ReturnPdfSubPartSpec("BASELINE_SURVEY:sub_math", "বিষয়: গণিত", ReturnPdfPartKind.ROW),
            ReturnPdfSubPartSpec("BASELINE_SURVEY:sub_en", "বিষয়: ইংরেজি", ReturnPdfPartKind.ROW)
        )
        "MISC_SETTINGS" -> listOf(
            ReturnPdfSubPartSpec("MISC_SETTINGS:attestation_body", "২য় পাতার প্রত্যয়ন বক্তব্য", ReturnPdfPartKind.SECTION)
        )
        else -> emptyList()
    }
}

data class ReturnTableFontConfig(
    val headerPt: Float,
    val bodyPt: Float,
    val titlePt: Float = headerPt
)

data class MonthlyReturnFontSizeSettings(
    val topHeaderTitlePt: Float = 8.9f,
    val topSchoolNamePt: Float = 8.3f,
    val topMonthBoxPt: Float = 7.1f,
    val topSchoolNoPt: Float = 13.3f,
    val topStatusRowPt: Float = 7.1f,
    val addressStripPt: Float = 7.1f,
    val addressStripValuePt: Float = 7.1f,
    val upperMeta: ReturnTableFontConfig = ReturnTableFontConfig(headerPt = 7.1f, bodyPt = 7.1f, titlePt = 7.1f),
    val scholarshipTable: ReturnTableFontConfig = ReturnTableFontConfig(headerPt = 7.1f, bodyPt = 7.0f, titlePt = 7.1f),
    val teacherTable: ReturnTableFontConfig = ReturnTableFontConfig(headerPt = 7.6f, bodyPt = 7.6f, titlePt = 7.7f),
    val teacherBannerStatsPt: Float = 7.5f,
    val schoolInfoTable: ReturnTableFontConfig = ReturnTableFontConfig(headerPt = 7.1f, bodyPt = 6.5f, titlePt = 7.1f),
    val cubLeadersPt: Float = 5.4f,
    val studentTable: ReturnTableFontConfig = ReturnTableFontConfig(headerPt = 7.1f, bodyPt = 7.1f, titlePt = 7.1f),
    val surveyTable: ReturnTableFontConfig = ReturnTableFontConfig(headerPt = 7.1f, bodyPt = 7.1f, titlePt = 7.1f),
    val bottomSmallTables: ReturnTableFontConfig = ReturnTableFontConfig(headerPt = 7.1f, bodyPt = 7.1f, titlePt = 7.1f),
    val landTable: ReturnTableFontConfig = ReturnTableFontConfig(headerPt = 7.1f, bodyPt = 7.1f, titlePt = 7.1f),
    val treeTable: ReturnTableFontConfig = ReturnTableFontConfig(headerPt = 7.1f, bodyPt = 7.1f, titlePt = 7.1f),
    val tubewellTable: ReturnTableFontConfig = ReturnTableFontConfig(headerPt = 7.1f, bodyPt = 7.1f, titlePt = 7.1f),
    val dropoutTable: ReturnTableFontConfig = ReturnTableFontConfig(headerPt = 7.1f, bodyPt = 7.1f, titlePt = 7.1f),
    val attendanceTable: ReturnTableFontConfig = ReturnTableFontConfig(headerPt = 7.8f, bodyPt = 7.8f, titlePt = 8.4f),
    val readingTable: ReturnTableFontConfig = ReturnTableFontConfig(headerPt = 7.2f, bodyPt = 7.2f, titlePt = 7.8f),
    val lastExamTable: ReturnTableFontConfig = ReturnTableFontConfig(headerPt = 7.2f, bodyPt = 7.2f, titlePt = 7.8f),
    val baselineTable: ReturnTableFontConfig = ReturnTableFontConfig(headerPt = 7.2f, bodyPt = 7.2f, titlePt = 7.8f),
    val page2SignaturesPt: Float = 6.6f,
    val footerAndAttestationPt: Float = 6.6f
)

data class MonthlyReturnReport(
    val year: Int,
    val month: Int, // 1..12
    val manualWorkingDays: Int? = null,
    val manualTeachingDays: Int? = null,
    val govtHolidays: List<MonthlyReturnGovtHoliday> = emptyList(),
    val meta: MonthlyReturnSchoolMeta = MonthlyReturnSchoolMeta(),
    val teachers: List<MonthlyReturnTeacher> = emptyList(),
    val studentRows: List<MonthlyReturnClassStudentRow> = defaultStudentRows(),
    val surveyRows: List<MonthlyReturnSurveyRow> = defaultSurveyRows(),
    val dropoutSummary: MonthlyReturnDropoutSummary = MonthlyReturnDropoutSummary(),
    val readingRows: List<MonthlyReturnReadingRow> = defaultReadingRows(),
    val lastExamRows: List<MonthlyReturnLastExamRow> = defaultLastExamRows(),
    val baselineRows: List<MonthlyReturnBaselineClassRow> = defaultBaselineRows(),
    val attestationText: String = DEFAULT_MONTHLY_RETURN_ATTESTATION,
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val monthKey: String get() = returnMonthKey(year, month)
    val monthTitleBn: String get() = "${returnMonthNameBn(month)}/ ${bn(year.toString())}"
}

const val DEFAULT_MONTHLY_RETURN_ATTESTATION =
    "১ । এই মাসিক বিবরণী শিক্ষক হাজিরা ও বিদ্যালয়ে রক্ষিত রেকর্ডের সাথে সমন্বয় রেখে প্রস্তুত করা হয়েছে ।\n" +
        "২ । বিদ্যালয়ের যাবতীয় রেকর্ড পত্র সঠিকভাবে রক্ষিত আছে ।\n" +
        "৩ । এই বিবরণী সামগ্রিকভাবে সত্য ।"

fun defaultStudentRows(): List<MonthlyReturnClassStudentRow> = listOf(
    MonthlyReturnClassStudentRow("pre4", "প্রাক ৪+"),
    MonthlyReturnClassStudentRow("pre5", "প্রাক ৫+"),
    MonthlyReturnClassStudentRow("1", "১ম"),
    MonthlyReturnClassStudentRow("2", "২য়"),
    MonthlyReturnClassStudentRow("3", "৩য়"),
    MonthlyReturnClassStudentRow("4", "৪র্থ"),
    MonthlyReturnClassStudentRow("5", "৫ম")
)

fun defaultSurveyRows(): List<MonthlyReturnSurveyRow> =
    listOf("৪+", "৫+", "৬+", "৭+", "৮+", "৯+", "১০+").map { MonthlyReturnSurveyRow(it) }

fun defaultReadingRows(): List<MonthlyReturnReadingRow> =
    listOf("১ম", "২য়", "৩য়", "৪র্থ", "৫ম").map { MonthlyReturnReadingRow(it) }

fun defaultLastExamRows(): List<MonthlyReturnLastExamRow> = listOf(
    MonthlyReturnLastExamRow("pre4", "প্রাক ৪+"),
    MonthlyReturnLastExamRow("pre5", "প্রাক ৫+"),
    MonthlyReturnLastExamRow("1", "১ম"),
    MonthlyReturnLastExamRow("2", "২য়"),
    MonthlyReturnLastExamRow("3", "৩য়"),
    MonthlyReturnLastExamRow("4", "৪র্থ"),
    MonthlyReturnLastExamRow("5", "৫ম")
)

fun defaultBaselineRows(): List<MonthlyReturnBaselineClassRow> =
    listOf("৩য়", "৪র্থ", "৫ম").map { MonthlyReturnBaselineClassRow(it) }

fun defaultSchoolInfoItems(): List<MonthlyReturnSchoolItem> = listOf(
    MonthlyReturnSchoolItem("nationalization_year", "জাতীয়করণ সন", ""),
    MonthlyReturnSchoolItem("building_count", "ভবনের সংখ্যা", ""),
    MonthlyReturnSchoolItem("total_rooms", "অফিসসহ মোট কক্ষের সংখ্যা", ""),
    MonthlyReturnSchoolItem("classroom_count", "শ্রেণিকক্ষের সংখ্যা", ""),
    MonthlyReturnSchoolItem("permanent_pre_primary_room", "স্থায়ী প্রাক-প্রাথমিক কক্ষ", ""),
    MonthlyReturnSchoolItem("high_bench_count", "উঁচু বেঞ্চের সংখ্যা", ""),
    MonthlyReturnSchoolItem("low_bench_count", "নিচু বেঞ্চের সংখ্যা", ""),
    MonthlyReturnSchoolItem("pair_bench_count", "জোড়া বেঞ্চের সংখ্যা", "নাই"),
    MonthlyReturnSchoolItem("table_count", "টেবিল সংখ্যা", ""),
    MonthlyReturnSchoolItem("chair_count", "চেয়ারের সংখ্যা", ""),
    MonthlyReturnSchoolItem("almirah_count", "আলমারির সংখ্যা", ""),
    MonthlyReturnSchoolItem("file_cabinet_count", "ফাইল কেবিনেট সংখ্যা", ""),
    MonthlyReturnSchoolItem("multimedia_classroom", "মাল্টিমিডিয়া ক্লাসরুম", "নাই"),
    MonthlyReturnSchoolItem("smart_board_ifp", "স্মার্ট বোর্ড / IFP", "নাই"),
    MonthlyReturnSchoolItem("laptop_count", "ল্যাপটপ সংখ্যা", ""),
    MonthlyReturnSchoolItem("digital_piano", "ডিজিটাল পিয়ানো", "নাই"),
    MonthlyReturnSchoolItem("wash_block_count", "ওয়াশব্লক সংখ্যা", ""),
    MonthlyReturnSchoolItem("toilet_count", "টয়লেট সংখ্যা", ""),
    MonthlyReturnSchoolItem("projector_count", "প্রজেক্টর সংখ্যা", ""),
    MonthlyReturnSchoolItem("electric_fan_count", "বৈদ্যুতিক পাখা", ""),
    MonthlyReturnSchoolItem("uniform_rate", "ইউনিফর্ম পরিধানের হার", ""),
    MonthlyReturnSchoolItem("monitoring_board_updated", "মনিটরিং বোর্ড হালনাগাদ", "আছে"),
    MonthlyReturnSchoolItem("shaheed_minar", "শহীদ মিনার", "নাই"),
    MonthlyReturnSchoolItem("boundary_wall", "সীমানা প্রাচীর", "আছে"),
    MonthlyReturnSchoolItem("little_doctor_team", "ক্ষুদে ডাক্তার টিম", "আছে"),
    MonthlyReturnSchoolItem("teacher_work_distribution", "শিক্ষকের লিখিত কর্মবণ্টন তালিকা", "আছে"),
    MonthlyReturnSchoolItem("freedom_corner", "মুক্তিযুদ্ধ কর্নার", "আছে"),
    MonthlyReturnSchoolItem("general_book_corner", "সাধারণ বুক কর্নার", "আছে"),
    MonthlyReturnSchoolItem("satata_store", "সততা স্টোর", "আছে"),
    MonthlyReturnSchoolItem("cub_scouts_team", "কাব স্কাউটস দল", "আছে"),
    MonthlyReturnSchoolItem("holde_pakhi_team", "হলদে পাখির দল", "আছে"),
    MonthlyReturnSchoolItem("sound_system_speaker", "সাউন্ড সিস্টেম/ স্পিকার", "হ্যাঁ"),
    MonthlyReturnSchoolItem("srm_usage", "SRM ব্যবহার হয় কিনা", "হ্যাঁ"),
    MonthlyReturnSchoolItem("home_visits_last_month", "গত মাসে হোম ভিজিট সংখ্যা", ""),
    MonthlyReturnSchoolItem("mother_assembly_count", "মা সমাবেশের সংখ্যা", ""),
    MonthlyReturnSchoolItem("guardian_assembly_count", "অভিভাবক সমাবেশের সংখ্যা", ""),
    MonthlyReturnSchoolItem("pta_meeting_count", "পিটিএ সভার সংখ্যা", ""),
    MonthlyReturnSchoolItem("cub_scouts_members", "কাব স্কাউটস সদস্য সংখ্যা", ""),
    MonthlyReturnSchoolItem("cub_scouts_leaders", "কাব স্কাউটস লিডারের নাম ও মোবাইল নম্বর", "")
)

fun blankSchoolInfoItems(): List<MonthlyReturnSchoolItem> =
    defaultSchoolInfoItems().map { it.copy(value = "") }

fun blankMonthlyReturnReport(year: Int, month: Int): MonthlyReturnReport = MonthlyReturnReport(
    year = year,
    month = month,
    manualWorkingDays = null,
    manualTeachingDays = null,
    govtHolidays = emptyList(),
    meta = MonthlyReturnSchoolMeta(
        upazila = "",
        district = "",
        schoolGrade = "",
        inspectorDesignation = "",
        sanctionedTeacherPosts = 0,
        mutationDone = "",
        scholarship = MonthlyReturnScholarshipStats("", "", "", "", "", ""),
        schoolInfoItems = blankSchoolInfoItems()
    ),
    teachers = emptyList(),
    studentRows = defaultStudentRows(),
    surveyRows = defaultSurveyRows(),
    dropoutSummary = MonthlyReturnDropoutSummary(),
    readingRows = defaultReadingRows(),
    lastExamRows = defaultLastExamRows(),
    baselineRows = defaultBaselineRows(),
    attestationText = DEFAULT_MONTHLY_RETURN_ATTESTATION,
    updatedAtMs = System.currentTimeMillis()
)

fun firstWorkingDatesInRangeIso(
    year: Int,
    month: Int,
    startDay: Int = 1,
    endDay: Int = 10,
    count: Int = 3
): Set<String> {
    if (count <= 0) return emptySet()
    val maxDay = minOf(endDay, daysInGregorianMonth(year, month))
    val out = linkedSetOf<String>()
    for (d in startDay.coerceAtLeast(1)..maxDay) {
        if (!MonthlyReturnPlanner.isWeeklyHoliday(year, month, d)) {
            out += returnIsoDateKey(year, month, d)
            if (out.size >= count) break
        }
    }
    return out
}

fun samplePrefilledMonthlyReturn(year: Int, month: Int): MonthlyReturnReport {
    val marufaLeaves = firstWorkingDatesInRangeIso(year, month, startDay = 1, endDay = 10, count = 3)
    val infoValues = mapOf(
        "nationalization_year" to "১৯৭৩",
        "building_count" to "০৩",
        "total_rooms" to "১০",
        "classroom_count" to "০৭",
        "permanent_pre_primary_room" to "০১",
        "high_bench_count" to "৮২",
        "low_bench_count" to "৮২",
        "pair_bench_count" to "নাই",
        "table_count" to "১২",
        "chair_count" to "২৪",
        "almirah_count" to "০৪",
        "file_cabinet_count" to "০১",
        "multimedia_classroom" to "নাই",
        "smart_board_ifp" to "নাই",
        "laptop_count" to "০২, সচল",
        "digital_piano" to "নাই",
        "wash_block_count" to "০১",
        "toilet_count" to "০৬",
        "projector_count" to "১টি সচল, ১টি অচল",
        "electric_fan_count" to "১৯",
        "uniform_rate" to "৯৯% ।",
        "monitoring_board_updated" to "আছে",
        "shaheed_minar" to "নাই",
        "boundary_wall" to "আছে",
        "little_doctor_team" to "আছে",
        "teacher_work_distribution" to "নাই",
        "freedom_corner" to "আছে",
        "general_book_corner" to "আছে",
        "satata_store" to "আছে",
        "cub_scouts_team" to "আছে",
        "holde_pakhi_team" to "আছে",
        "sound_system_speaker" to "হ্যাঁ",
        "srm_usage" to "হ্যাঁ",
        "home_visits_last_month" to "০৭",
        "mother_assembly_count" to "০২",
        "guardian_assembly_count" to "০৫",
        "pta_meeting_count" to "০৫",
        "cub_scouts_members" to "৪৮",
        "cub_scouts_leaders" to "১ । নওরীন আলম শোভা, ০১৭৪৯৫৫৬৪১৫ ।\n২ । এম. এম. আশিকুজ্জামান, ০১৭৪৭৫২৮৩৬৭ ।"
    )

    return MonthlyReturnReport(
        year = year,
        month = month,
        manualWorkingDays = null,
        manualTeachingDays = null,
        govtHolidays = emptyList(),
        meta = MonthlyReturnSchoolMeta(
            schoolName = "৩৮ নং কটুরাকান্দি সরকারি প্রাথমিক বিদ্যালয়",
            schoolNumber = "৩৮",
            distanceFromUpazila = "০৩ কি. মি.",
            village = "হেলেন্চাহাটি",
            postOffice = "কুচিয়াগ্রাম",
            unionOrPourashava = "বুড়াইচ",
            wardNo = "০৪",
            upazila = "আলফাডাঙ্গা",
            district = "ফরিদপুর",
            email = "koturakandigps1973@gmail.com",
            cluster = "শিরগ্রাম",
            uapeoName = "সুব্রত কুমার লস্কর",
            uapeoMobile = "০১৭২০১৬০৩৭২",
            establishedYear = "১৯৭৩ খ্রি.",
            constructionYears = "১৯৯১, ২০০১, ২০০৯ খ্রি.",
            reconstructionYears = "",
            emisCode = "৩১৪০৭০১০৭",
            schoolCode = "১৩২৬৭৬",
            schoolGrade = "\"এ\"",
            smcApprovalDate = "২৪/০৯/২০২৪ খ্রি.",
            smcLastMeetingDate = "০৬/০৫/২০২৬ খ্রি.",
            staffLastMeetingDate = "১৮/০৫/২০২৬ খ্রি.",
            slipAccountNo = "২০০১৬৩৪০২৬৩০৫",
            schoolAccountNo = "২০০১৬০২০০১৩৬৯",
            headTeacherAccountNo = "২০০১৬৩৪০১৪৩৫২",
            lastInspectionDate = "১৬/০৯/২০২৬",
            inspectorName = "সুব্রত কুমার লস্কর",
            inspectorDesignation = "UAPEO",
            scholarship = MonthlyReturnScholarshipStats(),
            sanctionedTeacherPosts = 7,
            vacantHeadTeacher = 0,
            vacantAssistantTeacher = 0,
            landAmount = "৩৩ শতক",
            deedNo = "১৪৯৮",
            khatianNo = "০২",
            dagNo = "৮৭২, ৮৭৬, ৮৭৮",
            mutationDone = "হ্যাঁ",
            treesFruit = 27,
            treesTimber = 0,
            treesMedicinal = 1,
            treesOrnamental = 11,
            tubewellWorking = 0,
            tubewellBroken = 0,
            tubewellDeepSafe = 0,
            tubewellSubmersible = 2,
            schoolInfoItems = defaultSchoolInfoItems().map { item ->
                item.copy(value = infoValues[item.key] ?: item.value)
            }
        ),
        teachers = listOf(
            MonthlyReturnTeacher(
                id = "sample-t-1",
                nameAndMobile = "শাহনাজ পারভীন\n০১৭১৮২৯০৮৭৮",
                designation = "প্র. শি.",
                bankAccount = "৩৪০১৪৫৩২",
                qualificationAndTraining = "এম. এস. এস.,\nসি. ইন. এড.",
                birthDate = "২৫/০৭/১৯৮১",
                priorCasualLeaveOffset = 6,
                firstJoiningDate = "১৬/০১/২০০৫",
                govtJoiningDate = "১৬/০১/২০০৫",
                currentSchoolJoiningDate = "০৭/০৫/২০২৪",
                currentPostJoiningDate = "১৯/০৯/২০১০",
                basicPay = "২৪,৮৭০/-",
                subjectTraining = "ICT, গণিত"
            ),
            MonthlyReturnTeacher(
                id = "sample-t-2",
                nameAndMobile = "রাশিদা খানম\n০১৬২২৯৫০১০০",
                designation = "সহ. শি.",
                bankAccount = "৩৪০৭৯৯৩৯",
                qualificationAndTraining = "এম. এস. এস.,\nসি. ইন. এড.",
                birthDate = "১২/১১/১৯৮১",
                priorCasualLeaveOffset = 7,
                firstJoiningDate = "০৩/০৬/২০০৩",
                govtJoiningDate = "০৩/০৬/২০০৩",
                currentSchoolJoiningDate = "৩১/০৩/২০১৫",
                currentPostJoiningDate = "০৩/০৬/২০০৩",
                basicPay = "২৪,৮৫০/-",
                subjectTraining = "ICT, বাংলা, বিজ্ঞান,\nবাওবি"
            ),
            MonthlyReturnTeacher(
                id = "sample-t-3",
                nameAndMobile = "মারুফা সুলতানা\n০১৭১৮৫০৬৮৪২",
                designation = "সহ. শি.",
                bankAccount = "৩৪০৭২৯৪৩",
                qualificationAndTraining = "এম. এ.,\nসি. ইন. এড.",
                birthDate = "১৯/০৯/১৯৮৬",
                priorCasualLeaveOffset = 9,
                firstJoiningDate = "৩০/০৪/২০০৯",
                govtJoiningDate = "৩০/০৪/২০০৯",
                currentSchoolJoiningDate = "৩০/০৪/২০০৯",
                currentPostJoiningDate = "৩০/০৪/২০০৯",
                basicPay = "২১,৩৮০/-",
                subjectTraining = "ICT, বাওবি, সংগীত",
                personalLeaveDates = marufaLeaves
            ),
            MonthlyReturnTeacher(
                id = "sample-t-4",
                nameAndMobile = "মুক্তা খানম\n০১৯৬৪৯৩০৪৭৫",
                designation = "সহ. শি.",
                bankAccount = "৩৪০৯৫৪৪৯",
                qualificationAndTraining = "বি. এ.,\nডি. পি. এড.",
                birthDate = "১৫/০৫/১৯৮২",
                priorCasualLeaveOffset = 12,
                firstJoiningDate = "০৬/০৯/২০১১",
                govtJoiningDate = "০৬/০৯/২০১১",
                currentSchoolJoiningDate = "১৫/০৪/২০১৪",
                currentPostJoiningDate = "০৬/০৯/২০১১",
                basicPay = "২০,৮১০/-",
                subjectTraining = "ICT, গণিত, বিজ্ঞান"
            ),
            MonthlyReturnTeacher(
                id = "sample-t-5",
                nameAndMobile = "নওরীন আলম শোভা\n০১৭৪৯৫৫৬৪১৫",
                designation = "সহ. শি.",
                bankAccount = "৩৪১৫২১৯১",
                qualificationAndTraining = "বি. এ.,\nডি. পি. এড.",
                birthDate = "২১/১০/১৯৯১",
                priorCasualLeaveOffset = 14,
                firstJoiningDate = "২৪/১১/২০১৪",
                govtJoiningDate = "২৪/১১/২০১৪",
                currentSchoolJoiningDate = "২৯/০৩/২০১৭",
                currentPostJoiningDate = "২৪/১১/২০১৪",
                basicPay = "১৭,৯৬০/-",
                subjectTraining = "ICT, বিজ্ঞান"
            ),
            MonthlyReturnTeacher(
                id = "sample-t-6",
                nameAndMobile = "এম এম আশিকুজ্জামান\n০১৭৪৭৫২৮৩৬৭",
                designation = "সহ. শি.",
                bankAccount = "৩৪১৬৪০৭১",
                qualificationAndTraining = "এম. এস. সি.,\nডি. পি. এড.",
                birthDate = "০৬/০৪/১৯৮৯",
                priorCasualLeaveOffset = 8,
                firstJoiningDate = "২০/০১/২০১৬",
                govtJoiningDate = "২০/০১/২০১৬",
                currentSchoolJoiningDate = "২৮/০১/২০২০",
                currentPostJoiningDate = "২০/০১/২০১৬",
                basicPay = "১৬,২৮০/-",
                subjectTraining = "ICT, TMTE, বিজ্ঞান,\nগণিত"
            ),
            MonthlyReturnTeacher(
                id = "sample-t-7",
                nameAndMobile = "আকিবুল ইসলাম\n০১৬৭৯৫১৩১১৯",
                designation = "সহ. শি.",
                bankAccount = "২০৩০৫০১০০৭৬৭৬",
                qualificationAndTraining = "এম. বি. এ.",
                birthDate = "১০/১২/১৯৯৫",
                priorCasualLeaveOffset = 5,
                firstJoiningDate = "২২/০১/২০২৩",
                govtJoiningDate = "২২/০১/২০২৩",
                currentSchoolJoiningDate = "২৪/০১/২০২৩",
                currentPostJoiningDate = "২২/০১/২০২৩",
                basicPay = "১২,৭৪০/-",
                subjectTraining = "বাংলা"
            )
        ),
        studentRows = listOf(
            MonthlyReturnClassStudentRow("pre4", "প্রাক ৪+"),
            MonthlyReturnClassStudentRow(
                classId = "pre5",
                classLabel = "প্রাক ৫+",
                boys = 15,
                girls = 11,
                monthlyPresentBoysSum = 189,
                monthlyPresentGirlsSum = 124,
                useManualAverage = true,
                manualAvgBoys = 13,
                manualAvgGirls = 8
            ),
            MonthlyReturnClassStudentRow(
                classId = "1",
                classLabel = "১ম",
                boys = 17,
                girls = 11,
                specialBoys = 1,
                monthlyPresentBoysSum = 201,
                monthlyPresentGirlsSum = 144,
                useManualAverage = true,
                manualAvgBoys = 13,
                manualAvgGirls = 10
            ),
            MonthlyReturnClassStudentRow(
                classId = "2",
                classLabel = "২য়",
                boys = 15,
                girls = 12,
                monthlyPresentBoysSum = 178,
                monthlyPresentGirlsSum = 169,
                useManualAverage = true,
                manualAvgBoys = 12,
                manualAvgGirls = 11
            ),
            MonthlyReturnClassStudentRow(
                classId = "3",
                classLabel = "৩য়",
                boys = 17,
                girls = 19,
                monthlyPresentBoysSum = 217,
                monthlyPresentGirlsSum = 259,
                useManualAverage = true,
                manualAvgBoys = 15,
                manualAvgGirls = 17
            ),
            MonthlyReturnClassStudentRow(
                classId = "4",
                classLabel = "৪র্থ",
                boys = 8,
                girls = 17,
                monthlyPresentBoysSum = 100,
                monthlyPresentGirlsSum = 219,
                useManualAverage = true,
                manualAvgBoys = 7,
                manualAvgGirls = 15
            ),
            MonthlyReturnClassStudentRow(
                classId = "5",
                classLabel = "৫ম",
                boys = 8,
                girls = 11,
                monthlyPresentBoysSum = 94,
                monthlyPresentGirlsSum = 145,
                useManualAverage = true,
                manualAvgBoys = 6,
                manualAvgGirls = 10
            )
        ),
        surveyRows = listOf(
            MonthlyReturnSurveyRow("৪+", 23, 23, 5, 2, 9, 6, 9, 15, 0, 0, 1, 0),
            MonthlyReturnSurveyRow("৫+", 28, 25, 5, 7, 23, 18, 0, 0, 0, 0, 3, 0),
            MonthlyReturnSurveyRow("৬+", 25, 14, 6, 7, 19, 7, 0, 0, 0, 0, 3, 2),
            MonthlyReturnSurveyRow("৭+", 16, 20, 12, 11, 4, 9, 0, 0, 0, 0, 1, 2),
            MonthlyReturnSurveyRow("৮+", 18, 17, 9, 14, 9, 3, 0, 0, 0, 0, 1, 3),
            MonthlyReturnSurveyRow("৯+", 20, 21, 9, 10, 11, 11, 0, 0, 0, 0, 2, 1),
            MonthlyReturnSurveyRow("১০+", 26, 18, 12, 12, 14, 6, 0, 0, 0, 0, 0, 3)
        ),
        dropoutSummary = MonthlyReturnDropoutSummary(
            enrolled5YearsAgoBoys = 9,
            enrolled5YearsAgoGirls = 14,
            lastYearFinalExamBoys = 1,
            lastYearFinalExamGirls = 5,
            repeaterBoys = 2,
            repeaterGirls = 5,
            transferredOut5YearsBoys = 6,
            transferredOut5YearsGirls = 4,
            dropoutCountBoys = 0,
            dropoutCountGirls = 0
        ),
        readingRows = listOf(
            MonthlyReturnReadingRow("১ম", 28, 14, 10, 10, 14, 8, 8),
            MonthlyReturnReadingRow("২য়", 27, 8, 5, 14, 19, 5, 3),
            MonthlyReturnReadingRow("৩য়", 36, 25, 13, 8, 15, 3, 8),
            MonthlyReturnReadingRow("৪র্থ", 25, 14, 10, 11, 10, 3, 8),
            MonthlyReturnReadingRow("৫ম", 19, 15, 10, 4, 8, 0, 1)
        ),
        lastExamRows = listOf(
            MonthlyReturnLastExamRow("pre4", "প্রাক ৪+"),
            MonthlyReturnLastExamRow("pre5", "প্রাক ৫+", 25, 7, 24, 7, 15, 5, 10, 2),
            MonthlyReturnLastExamRow("1", "১ম", 24, 10, 23, 10, 18, 7, 5, 3),
            MonthlyReturnLastExamRow("2", "২য়", 27, 17, 27, 17, 24, 17, 3, 0),
            MonthlyReturnLastExamRow("3", "৩য়", 25, 14, 23, 12, 18, 11, 5, 1),
            MonthlyReturnLastExamRow("4", "৪র্থ", 28, 16, 28, 16, 18, 11, 10, 5),
            MonthlyReturnLastExamRow("5", "৫ম", 22, 13, 22, 13, 22, 13, 0, 0)
        ),
        baselineRows = listOf(
            MonthlyReturnBaselineClassRow("৩য়", admittedCount = 36),
            MonthlyReturnBaselineClassRow("৪র্থ", admittedCount = 25),
            MonthlyReturnBaselineClassRow("৫ম", admittedCount = 19)
        ),
        attestationText = DEFAULT_MONTHLY_RETURN_ATTESTATION,
        updatedAtMs = System.currentTimeMillis()
    )
}

