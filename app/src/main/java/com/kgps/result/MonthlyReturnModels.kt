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
    val fontSizes: MonthlyReturnFontSizeSettings = MonthlyReturnFontSizeSettings()
)

data class ReturnTableFontConfig(
    val headerPt: Float,
    val bodyPt: Float
)

data class MonthlyReturnFontSizeSettings(
    val topHeaderTitlePt: Float = 12.0f,
    val topSchoolNamePt: Float = 15.2f,
    val addressStripPt: Float = 8.6f,
    val upperMeta: ReturnTableFontConfig = ReturnTableFontConfig(headerPt = 7.4f, bodyPt = 7.4f),
    val teacherTable: ReturnTableFontConfig = ReturnTableFontConfig(headerPt = 7.2f, bodyPt = 7.4f),
    val schoolInfoTable: ReturnTableFontConfig = ReturnTableFontConfig(headerPt = 7.5f, bodyPt = 7.3f),
    val studentTable: ReturnTableFontConfig = ReturnTableFontConfig(headerPt = 7.0f, bodyPt = 7.3f),
    val surveyTable: ReturnTableFontConfig = ReturnTableFontConfig(headerPt = 6.9f, bodyPt = 7.3f),
    val bottomSmallTables: ReturnTableFontConfig = ReturnTableFontConfig(headerPt = 7.3f, bodyPt = 7.4f),
    val dropoutTable: ReturnTableFontConfig = ReturnTableFontConfig(headerPt = 7.0f, bodyPt = 7.4f),
    val attendanceTable: ReturnTableFontConfig = ReturnTableFontConfig(headerPt = 7.4f, bodyPt = 7.6f),
    val readingTable: ReturnTableFontConfig = ReturnTableFontConfig(headerPt = 7.1f, bodyPt = 7.5f),
    val lastExamTable: ReturnTableFontConfig = ReturnTableFontConfig(headerPt = 7.0f, bodyPt = 7.4f),
    val baselineTable: ReturnTableFontConfig = ReturnTableFontConfig(headerPt = 7.0f, bodyPt = 7.4f),
    val footerAndAttestationPt: Float = 7.8f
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
