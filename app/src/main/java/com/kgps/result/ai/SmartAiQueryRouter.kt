package com.kgps.result.ai

import com.kgps.result.RETURN_MONTH_NAMES_BN
import com.kgps.result.RETURN_MONTH_NAMES_EN
import com.kgps.result.StudentGender
import com.kgps.result.fromBn
import com.kgps.result.prePrimaryClassIdFor
import com.kgps.result.Settings

/**
 * প্রশ্ন পড়ে দ্রুত লোকালি নির্ধারণ করে অ্যাপের কোন কোন মডিউলের ডেটা API-তে পাঠানো দরকার।
 * এতে পুরো ডেটাবেস API-তে না পাঠিয়ে শুধু প্রাসঙ্গিক ও সংক্ষিপ্ত ডেটা পাঠানো হয়।
 */
object SmartAiQueryRouter {

    private val CONTACT_KEYWORDS = listOf(
        "মোবাইল", "ফোন", "ফোন নং", "মোবাইল নং", "কন্টাক্ট", "যোগাযোগ", "নাম্বার",
        "ঠিকানা", "গ্রাম", "ইউনিয়ন", "ইউনিয়ন", "ডাকঘর", "পোস্ট", "উপজেলা", "জেলা",
        "ইমেইল", "ই-মেইল", "বাসা", "বাড়ি", "বাড়ি",
        "mobile", "phone", "address", "village", "union", "upazila", "district", "email", "contact"
    )

    // "রোল নম্বর", "নম্বর বিভাজন", "নম্বরপত্র" যেন মোবাইল নম্বর হিসেবে ভুল না ধরে
    private val NON_CONTACT_NUMBER_PHRASES = listOf(
        "রোল নম্বর", "নম্বর বিভাজন", "নম্বরপত্র", "মোট নম্বর", "গড় নম্বর", "গড় নম্বর",
        "পরীক্ষার নম্বর", "প্রান্তিক নম্বর", "নম্বর কত", "নম্বর তালিকা", "নম্বরের"
    )

    private val RESULT_KEYWORDS = listOf(
        "শিক্ষার্থী", "ছাত্র", "ছাত্রী", "ফলাফল", "রেজাল্ট", "নম্বর", "মার্ক", "মেধা", "রোল",
        "পাস", "উত্তীর্ণ", "ফেল", "অনুত্তীর্ণ", "দুর্বল", "গ্রেড", "জিপিএ", "গড়", "গড়",
        "সর্বোচ্চ", "সর্বনিম্ন", "বিষয়", "বিষয়", "বাংলা", "ইংরেজি", "গণিত", "বিজ্ঞান", "বাওবি", "ধর্ম",
        "চারু", "কারু", "শারীরিক", "সংগীত", "তালিকা", "প্রান্তিক", "মূল্যায়ন", "মূল্যায়ন",
        "student", "result", "mark", "pass", "fail", "merit", "grade", "average", "top", "weak",
        "subject", "roll", "guardian", "অভিভাবক", "পিতা", "মাতা", "জন্ম", "বয়স", "বয়স",
        "হিন্দু", "মুসলিম", "ইসলাম", "খ্রিস্টান", "বৌদ্ধ", "বিশেষ চাহিদা", "বালক", "বালিকা", "ছেলে", "মেয়ে", "মেয়ে"
    )

    private val ATTENDANCE_KEYWORDS = listOf(
        "হাজিরা", "উপস্থিতি", "উপস্থিত", "অনুপস্থিত", "অনুপস্থিতি", "কার্যদিবস",
        "ক্লাস হয়েছে", "কত দিন", "গড় উপস্থিতি", "গড় উপস্থিতি", "সাপ্তাহিক", "দৈনিক হাজিরা",
        "attendance", "present", "absent", "working day"
    )

    private val SURVEY_KEYWORDS = listOf(
        "জরিপ", "শিশু জরিপ", "খানা", "ক্যাচমেন্ট", "ঝরে পড়া", "ঝরে পড়া", "ড্রপআউট",
        "অভর্তি", "বিদ্যালয়ের বাইরে", "বিদ্যালয়ের বাইরে", "ভর্তিযোগ্য", "সহনশীল", "তীব্র",
        "৪+", "৫+", "৬+", "৭+", "৮+", "৯+", "১০+", "১১+", "১২+", "১৩+", "১৪+", "১৫+",
        "survey", "catchment", "household", "dropout", "out of school", "cwsn"
    )

    private val LEDGER_KEYWORDS = listOf(
        "হিসাব", "হিসাব খাতা", "ক্যাশবুক", "আয়", "আয়", "ব্যয়", "ব্যয়", "খরচ", "জমা",
        "বাকি", "বকেয়া", "বকেয়া", "জের", "ব্যালেন্স", "ব্যালান্স", "বাজেট", "ভাউচার", "রসিদ",
        "ফি", "চাঁদা", "স্লিপ", "বিল", "যৌথ বিল", "ভাতা", "সম্মানী", "স্টক", "মজুদ", "টাকা", "৳",
        "ledger", "cashbook", "income", "expense", "balance", "due", "budget", "fee", "bill", "stock"
    )

    private val ARCHIVE_KEYWORDS = listOf(
        "চলে যাওয়া", "চলে যাওয়া", "আর্কাইভ", "টিসি", "ছাড়পত্র", "ছাড়পত্র", "পাস করে গেছে",
        "উত্তীর্ণ হয়ে গেছে", "প্রাক্তন", "পূর্ববর্তী", "গত বছর চলে", "স্থানান্তরিত", "মৃত",
        "archive", "leaver", "left", "tc", "transfer", "former", "graduated"
    )

    private val MONTHLY_RETURN_KEYWORDS = listOf(
        "মাসিক রিটার্ন", "রিটার্ন", "বিবরণী", "শিক্ষক তথ্য", "শিক্ষকদের", "শিক্ষক তালিকা",
        "পদবি", "যোগ্যতা", "প্রশিক্ষণ", "ছুটি", "সিএল", "cl", "বেঞ্চ", "কক্ষ", "ভবন", "জমি",
        "গাছ", "নলকূপ", "মাল্টিমিডিয়া", "মাসিক বিবরণী", "রিডিং", "বেসলাইন",
        "return", "teacher", "infrastructure", "baseline", "reading fluency"
    )

    private val SETTINGS_KEYWORDS = listOf(
        "বিদ্যালয়ের নাম", "বিদ্যালয়ের নাম", "স্কুলের নাম", "স্কুল তথ্য", "বিদ্যালয় তথ্য",
        "ইআইআইএন", "eiin", "সেটিংস", "প্রধান শিক্ষক", "ঠিকানা কি", "শিক্ষাবর্ষ",
        "পাস নম্বর", "মূল্যায়ন নিয়ম", "মূল্যায়ন নিয়ম", "grading rule", "school info", "settings"
    )

    private val PURE_KNOWLEDGE_HINTS = listOf(
        "nctb", "নম্বর বিভাজন", "মতামত খসড়া", "মতামত লিখুন", "অভিভাবক সভার বক্তব্য",
        "পাঠ পরিকল্পনা", "lesson plan", "চিঠি", "নোটিশ", "ব্যাখ্যা করুন"
    )

    private val ALL_DATA_KEYWORDS = listOf(
        "সব তথ্য", "পুরো অ্যাপ", "সকল তথ্য", "সম্পূর্ণ রিপোর্ট", "সামগ্রিক", "ওভারভিউ",
        "সব মিলিয়ে", "সব মিলিয়ে", "ড্যাশবোর্ড", "overall", "overview", "all data", "full summary", "dashboard"
    )

    fun route(
        query: String,
        settings: Settings? = null,
        selectedStudentId: String? = null
    ): AiQueryPlan {
        val raw = query.trim()
        val lower = raw.lowercase()
        val ascii = fromBn(lower)

        val includeContactInfo = detectIncludeContact(lower)

        val modules = linkedSetOf<AiDataModule>()
        var hits = 0

        if (ALL_DATA_KEYWORDS.any { lower.contains(it) || ascii.contains(it) }) {
            modules.addAll(AiDataModule.entries)
            hits += 4
        }

        if (RESULT_KEYWORDS.any { lower.contains(it) || ascii.contains(it) } || !selectedStudentId.isNullOrBlank()) {
            modules.add(AiDataModule.STUDENTS_RESULTS)
            hits += 2
        }
        if (ATTENDANCE_KEYWORDS.any { lower.contains(it) || ascii.contains(it) }) {
            modules.add(AiDataModule.ATTENDANCE)
            hits += 2
        }
        if (SURVEY_KEYWORDS.any { lower.contains(it) || ascii.contains(it) }) {
            modules.add(AiDataModule.CHILD_SURVEY)
            hits += 2
        }
        if (LEDGER_KEYWORDS.any { lower.contains(it) || ascii.contains(it) }) {
            modules.add(AiDataModule.LEDGER)
            hits += 2
        }
        if (ARCHIVE_KEYWORDS.any { lower.contains(it) || ascii.contains(it) }) {
            modules.add(AiDataModule.ARCHIVED_LEAVERS)
            hits += 2
        }
        if (MONTHLY_RETURN_KEYWORDS.any { lower.contains(it) || ascii.contains(it) }) {
            modules.add(AiDataModule.MONTHLY_RETURN)
            hits += 2
        }
        if (SETTINGS_KEYWORDS.any { lower.contains(it) || ascii.contains(it) }) {
            modules.add(AiDataModule.SCHOOL_SETTINGS)
            hits += 2
        }

        val classIds = detectClassIds(lower, ascii, settings)
        if (classIds.isNotEmpty() && modules.isEmpty()) {
            modules.add(AiDataModule.STUDENTS_RESULTS)
            hits += 1
        }

        val monthFilter = detectMonth(lower, ascii)
        if (monthFilter != null && modules.none { it == AiDataModule.ATTENDANCE || it == AiDataModule.MONTHLY_RETURN || it == AiDataModule.LEDGER }) {
            modules.add(AiDataModule.ATTENDANCE)
            hits += 1
        }

        val yearFilter = detectYear(ascii)
        val roll = detectRoll(ascii)
        if (roll != null) {
            modules.add(AiDataModule.STUDENTS_RESULTS)
            hits += 1
        }

        val genderFilter = detectGender(lower)
        val religionFilter = detectReligion(lower)
        val termFilter = detectTerm(lower, ascii)

        val asksAttendance = AiDataModule.ATTENDANCE in modules
        val wantsPerClassBreakdown = lower.contains("প্রতি শ্রেণি") || lower.contains("প্রতিটি শ্রেণি") ||
            lower.contains("প্রত্যেক শ্রেণি") || lower.contains("প্রতি ক্লাস") ||
            lower.contains("শ্রেণিভিত্তিক") || lower.contains("শ্রেণীভিত্তিক") ||
            lower.contains("each class") || lower.contains("per class")
        val asksHighest = lower.contains("সবচেয়ে") || lower.contains("সবচেয়ে") ||
            lower.contains("সর্বাধিক") || lower.contains("সর্বোচ্চ") ||
            lower.contains("বেশি") || lower.contains("শীর্ষ") || lower.contains("টপ") ||
            lower.contains("সেরা") || lower.contains("নিয়মিত") || lower.contains("নিয়মিত") ||
            lower.contains("top") || lower.contains("highest") || lower.contains("most") || lower.contains("best")
        val asksLowest = lower.contains("সর্বনিম্ন") || lower.contains("সবচেয়ে কম") || lower.contains("সবচেয়ে কম") ||
            lower.contains("কম হাজিরা") || lower.contains("কম উপস্থিত") || lower.contains("অনিয়মিত") ||
            lower.contains("অনিয়মিত") || lower.contains("বেশি অনুপস্থিত") || lower.contains("অনুপস্থিতি বেশি") ||
            lower.contains("lowest") || lower.contains("least") || lower.contains("irregular")

        val wantsTopAttendance = asksAttendance && asksHighest && !asksLowest
        val wantsLowAttendance = asksAttendance && asksLowest

        val onlyFailed = lower.contains("ফেল") || lower.contains("অনুত্তীর্ণ") || lower.contains("দুর্বল") || lower.contains("fail") || lower.contains("weak")
        val onlyMerit = !asksAttendance && (
            lower.contains("মেধা") || lower.contains("সেরা") || lower.contains("টপ") ||
                (lower.contains("প্রথম") && lower.contains("হয়েছে")) ||
                lower.contains("top") || lower.contains("merit") || lower.contains("highest") || lower.contains("সর্বোচ্চ")
            )
        val onlySpecialNeeds = lower.contains("বিশেষ চাহিদা") || lower.contains("প্রতিবন্ধী") || lower.contains("cwsn") || lower.contains("special")
        val onlyZeroMarks = lower.contains("নম্বর নেই") || lower.contains("শূন্য") || lower.contains("এন্ট্রি বাকি") || lower.contains("missing")
        val wantsAllRows = lower.contains("সবাই") || lower.contains("সকল শিক্ষার্থী") || lower.contains("পূর্ণ তালিকা") || lower.contains("all list")

        val isPureKnowledge = modules.isEmpty() && PURE_KNOWLEDGE_HINTS.any { lower.contains(it) }

        if (modules.isEmpty() && !isPureKnowledge) {
            // প্রশ্ন অস্পষ্ট হলে মূল সারসংক্ষেপ হিসেবে শিক্ষার্থী/ফলাফল + বিদ্যালয় তথ্য যোগ করা হয়
            modules.add(AiDataModule.SCHOOL_SETTINGS)
            modules.add(AiDataModule.STUDENTS_RESULTS)
        } else if (modules.isNotEmpty() && AiDataModule.SCHOOL_SETTINGS !in modules && lower.contains("নাম")) {
            modules.add(AiDataModule.SCHOOL_SETTINGS)
        }

        val preferredChart = detectPreferredChart(lower)
        val wantsTable = lower.contains("ছক") || lower.contains("টেবিল") || lower.contains("তালিকা") ||
            lower.contains("table") || lower.contains("list") || lower.contains("তুলনা")

        val confidence = when {
            isPureKnowledge -> 0.9f
            hits >= 3 -> 0.92f
            hits >= 2 -> 0.82f
            hits >= 1 -> 0.68f
            else -> 0.45f
        }

        val reason = if (isPureKnowledge) {
            "সাধারণ শিক্ষাগত প্রশ্ন — ব্যক্তিগত ডেটা পাঠানো হয়নি"
        } else {
            val labels = modules.joinToString(", ") { it.shortBn }
            if (includeContactInfo) "$labels (মোবাইল/ঠিকানাসহ)" else labels
        }

        return AiQueryPlan(
            rawQuery = raw,
            modules = modules,
            classIds = classIds,
            roll = roll,
            genderFilter = genderFilter,
            religionFilter = religionFilter,
            termFilter = termFilter,
            monthFilter = monthFilter,
            yearFilter = yearFilter,
            onlyFailed = onlyFailed,
            onlyMerit = onlyMerit,
            onlySpecialNeeds = onlySpecialNeeds,
            onlyZeroMarks = onlyZeroMarks,
            wantsTopAttendance = wantsTopAttendance,
            wantsLowAttendance = wantsLowAttendance,
            wantsPerClassBreakdown = wantsPerClassBreakdown,
            includeContactInfo = includeContactInfo,
            preferredChart = preferredChart,
            wantsTable = wantsTable,
            wantsAllRows = wantsAllRows,
            isPureKnowledgeQuery = isPureKnowledge,
            routerConfidence = confidence,
            routerReasonBn = reason
        )
    }

    private fun detectIncludeContact(lower: String): Boolean {
        var sanitized = lower
        NON_CONTACT_NUMBER_PHRASES.forEach { sanitized = sanitized.replace(it, " ") }
        return CONTACT_KEYWORDS.any { kw ->
            if (kw == "নাম্বার") sanitized.contains("মোবাইল") || sanitized.contains("ফোন") || sanitized.contains("নাম্বার")
            else sanitized.contains(kw)
        }
    }

    private fun detectClassIds(lower: String, ascii: String, settings: Settings?): Set<Int> {
        val result = linkedSetOf<Int>()
        val preId = prePrimaryClassIdFor(settings?.customClasses.orEmpty())
        if (lower.contains("প্রাক") || lower.contains("শিশু শ্রেণি") || lower.contains("pre-primary") || lower.contains("pre primary")) {
            result.add(preId)
        }
        if (Regex("(১ম|প্রথম|class\\s*1|grade\\s*1|\\b1st\\b|১\\s*শ্রেণি)").containsMatchIn(ascii) || lower.contains("১ম") || lower.contains("প্রথম শ্রেণি")) {
            result.add(1)
        }
        if (Regex("(২য়|২য়|দ্বিতীয়|দ্বিতীয়|class\\s*2|grade\\s*2|\\b2nd\\b|২\\s*শ্রেণি)").containsMatchIn(ascii) || lower.contains("২য়") || lower.contains("২য়") || lower.contains("দ্বিতীয়") || lower.contains("দ্বিতীয়")) {
            result.add(2)
        }
        if (Regex("(৩য়|৩য়|তৃতীয়|তৃতীয়|class\\s*3|grade\\s*3|\\b3rd\\b|৩\\s*শ্রেণি)").containsMatchIn(ascii) || lower.contains("৩য়") || lower.contains("৩য়") || lower.contains("তৃতীয়") || lower.contains("তৃতীয়")) {
            result.add(3)
        }
        if (Regex("(৪র্থ|চতুর্থ|class\\s*4|grade\\s*4|\\b4th\\b|৪\\s*শ্রেণি)").containsMatchIn(ascii) || lower.contains("৪র্থ") || lower.contains("চতুর্থ")) {
            result.add(4)
        }
        if (Regex("(৫ম|পঞ্চম|class\\s*5|grade\\s*5|\\b5th\\b|৫\\s*শ্রেণি)").containsMatchIn(ascii) || lower.contains("৫ম") || lower.contains("পঞ্চম")) {
            result.add(5)
        }
        settings?.customClasses?.forEach { cc ->
            if (cc.nameBn.isNotBlank() && lower.contains(cc.nameBn.lowercase())) {
                result.add(cc.id)
            }
        }
        return result
    }

    private fun detectMonth(lower: String, ascii: String): Int? {
        RETURN_MONTH_NAMES_BN.forEachIndexed { idx, name ->
            if (lower.contains(name.lowercase())) return idx + 1
        }
        val altBn = listOf(
            "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
            "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
        )
        altBn.forEachIndexed { idx, name ->
            if (lower.contains(name)) return idx + 1
        }
        RETURN_MONTH_NAMES_EN.forEachIndexed { idx, name ->
            if (ascii.contains(name.lowercase()) || ascii.contains(name.take(3).lowercase() + " ")) return idx + 1
        }
        return null
    }

    private fun detectYear(ascii: String): Int? {
        val match = Regex("\\b(20[2-3][0-9])\\b").find(ascii)
        return match?.groupValues?.get(1)?.toIntOrNull()
    }

    private fun detectRoll(ascii: String): Int? {
        val m = Regex("(?:রোল|roll)\\s*(?:নং|নম্বর|no\\.?|#|:)?\\s*(\\d{1,3})").find(ascii)
        return m?.groupValues?.get(1)?.toIntOrNull()
    }

    private fun detectGender(lower: String): StudentGender? {
        val asksGirls = lower.contains("ছাত্রী") || lower.contains("বালিকা") || lower.contains("মেয়ে") || lower.contains("মেয়ে") || lower.contains("girl")
        val asksBoys = (lower.contains("ছাত্র") && !lower.contains("ছাত্র-ছাত্রী") && !lower.contains("ছাত্রছাত্রী")) ||
            lower.contains("বালক") || lower.contains("ছেলে") || lower.contains("boy")
        return when {
            asksGirls && !asksBoys -> StudentGender.GIRL
            asksBoys && !asksGirls -> StudentGender.BOY
            else -> null
        }
    }

    private fun detectReligion(lower: String): String? = when {
        lower.contains("হিন্দু") || lower.contains("hindu") -> "হিন্দু"
        lower.contains("ইসলাম") || lower.contains("মুসলিম") || lower.contains("islam") || lower.contains("muslim") -> "ইসলাম"
        lower.contains("খ্রিস্ট") || lower.contains("christian") -> "খ্রিস্টান"
        lower.contains("বৌদ্ধ") || lower.contains("buddhist") -> "বৌদ্ধ"
        else -> null
    }

    private fun detectTerm(lower: String, ascii: String): Int? = when {
        lower.contains("১ম প্রান্তিক") || lower.contains("প্রথম প্রান্তিক") || ascii.contains("1st term") || ascii.contains("term 1") -> 1
        lower.contains("২য় প্রান্তিক") || lower.contains("২য় প্রান্তিক") || lower.contains("দ্বিতীয় প্রান্তিক") || ascii.contains("2nd term") || ascii.contains("term 2") -> 2
        lower.contains("৩য় প্রান্তিক") || lower.contains("৩য় প্রান্তিক") || lower.contains("তৃতীয় প্রান্তিক") || lower.contains("বার্ষিক") || ascii.contains("3rd term") || ascii.contains("term 3") || ascii.contains("final") -> 3
        else -> null
    }

    private fun detectPreferredChart(lower: String): AiChartType? = when {
        lower.contains("ডোনাট") || lower.contains("donut") -> AiChartType.DONUT
        lower.contains("পাই") || lower.contains("pie") -> AiChartType.PIE
        lower.contains("লাইন") || lower.contains("ধারা") || lower.contains("ট্রেন্ড") || lower.contains("line") || lower.contains("trend") -> AiChartType.LINE
        lower.contains("বার") || lower.contains("স্তম্ভ") || lower.contains("গ্রাফ") || lower.contains("bar") || lower.contains("chart") -> AiChartType.BAR
        else -> null
    }
}
