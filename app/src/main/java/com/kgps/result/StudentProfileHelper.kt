package com.kgps.result

import java.util.Calendar
import java.util.TimeZone

const val X_KEY_FATHER = "FATHER"
const val X_KEY_MOTHER = "MOTHER"
const val X_KEY_DOB = "DOB"
const val X_KEY_EMAIL = "EMAIL"
const val X_KEY_GENDER = "GENDER"
const val X_KEY_PRE_AGE = "PRE_AGE"

enum class StudentGender(val id: String, val labelBn: String) {
    BOY("ছাত্র", "ছাত্র"),
    GIRL("ছাত্রী", "ছাত্রী");

    companion object {
        fun fromRaw(raw: String?): StudentGender? {
            val low = raw?.trim()?.lowercase().orEmpty()
            if (low.isEmpty()) return null
            if (low.contains("ছাত্রী") || low.contains("মেয়ে") || low.contains("মেয়ে") ||
                low.contains("বালিকা") || low == "f" || low == "female" || low.contains("girl")
            ) {
                return GIRL
            }
            if (low.contains("ছাত্র") || low.contains("ছেলে") || low.contains("বালক") ||
                low == "m" || low == "male" || low.contains("boy")
            ) {
                return BOY
            }
            return null
        }
    }
}

enum class PrePrimaryAgeTier(val id: String, val labelBn: String, val shortBn: String) {
    AGE_4_PLUS("4+", "প্রাক প্রাথমিক ৪+", "৪+"),
    AGE_5_PLUS("5+", "প্রাক প্রাথমিক ৫+", "৫+");

    companion object {
        fun fromRaw(raw: String?): PrePrimaryAgeTier? {
            val low = fromBn(raw?.trim().orEmpty()).lowercase()
            if (low.isEmpty()) return null
            if (low.contains("4+") || low == "4" || low.contains("pre4")) return AGE_4_PLUS
            if (low.contains("5+") || low == "5" || low.contains("pre5")) return AGE_5_PLUS
            return null
        }
    }
}

fun isStudentProfileXKey(key: String): Boolean =
    key == X_KEY_FATHER || key == X_KEY_MOTHER || key == X_KEY_DOB || key == X_KEY_EMAIL ||
        key == X_KEY_GENDER || key == X_KEY_PRE_AGE ||
        key == X_KEY_BRN || key == X_KEY_STUDENT_CODE || key == X_KEY_ACADEMIC_YEAR ||
        key == "SEX" || key == "sex" || key == "gender" || key == "লিঙ্গ" ||
        key == "PRE_TIER" || key == "pre_age"

fun isPromoOrInternalXKey(key: String): Boolean =
    key == X_KEY_PROMO_STATUS ||
        key == X_KEY_PROMO_PREV_YEAR ||
        key == X_KEY_PROMO_PREV_CLS ||
        key == X_KEY_PROMO_PREV_ROLL ||
        key == X_KEY_PROMO_PREV_RANK ||
        key == X_KEY_PROMO_NOTE


data class SimpleCalendarDate(
    val year: Int,
    val month: Int,
    val day: Int
) : Comparable<SimpleCalendarDate> {
    override fun compareTo(other: SimpleCalendarDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    fun toAsciiDdMmYyyy(): String =
        "${day.toString().padStart(2, '0')}/${month.toString().padStart(2, '0')}/$year"

    fun toBnDdMmYyyy(): String = bn(toAsciiDdMmYyyy())

    fun toUtcMidnightMillis(): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.clear()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, month - 1)
        cal.set(Calendar.DAY_OF_MONTH, day)
        return cal.timeInMillis
    }
}

data class StudentAgeInfo(
    val years: Int,
    val months: Int,
    val days: Int,
    val compactPlusBn: String,
    val detailedBn: String,
    val baseDate: SimpleCalendarDate,
    val baseDateDisplayBn: String
)

data class BirthRegMiddleSuggestion(
    val middleDigits: String,
    val count: Int
)

data class StudentProfileDisplay(
    val fatherName: String = "",
    val motherName: String = "",
    val dob: String = "",
    val email: String = "",
    val village: String = "",
    val mobile: String = "",
    val fullAddress: String = ""
)

object StudentProfileHelper {

    private val FATHER_KEYWORDS = listOf("পিতা", "বাবা", "father", "guardian")
    private val MOTHER_KEYWORDS = listOf("মাতা", "মায়ের", "মায়ের", "mother")
    private val DOB_KEYWORDS = listOf("জন্মতারিখ", "জন্ম তারিখ", "dob", "birth date", "date of birth")
    private val EMAIL_KEYWORDS = listOf("ইমেইল", "ই-মেইল", "email", "e-mail", "mail")
    private val GENDER_KEYWORDS = listOf("লিঙ্গ", "জেন্ডার", "ধরন", "gender", "sex")
    private val BRN_KEYWORDS = listOf("জন্ম নিবন্ধন", "জন্মনিবন্ধন", "নিবন্ধন নম্বর", "নিবন্ধন নং", "birth reg", "birth_reg", "brn", "registration no", "registration number")
    private val ADMISSION_DATE_KEYWORDS = listOf("ভর্তির তারিখ", "ভর্তি তারিখ", "admission date", "admission_date", "adm_date")
    private val STUDENT_CODE_KEYWORDS = listOf("শিক্ষার্থী আইডি", "শিক্ষার্থীর আইডি", "স্টুডেন্ট আইডি", "student id", "student_id", "stu_id")
    private val ACADEMIC_YEAR_KEYWORDS = listOf("শিক্ষাবর্ষ", "academic year", "academic_year", "acad_year")

    // Exact keys produced by Repo.makeCustomFieldKey() for common Bengali mother-name labels
    private val LEGACY_MOTHER_HASH_KEYS = setOf(
        "cf_nxhhoe",   // মাতার নাম
        "cf_b57b7i",   // মায়ের নাম
        "cf_15sy6og",  // মায়ের নাম
        "cf_19fbsa",   // মাতা
        "cf_1p74",     // মা
        "cf_134779i",  // মাতার
        "cf_53hdfq",   // মায়ের
        "cf_1348f88",  // মায়ের
        "cf_1fmumlv",  // মাতার নাম (বাংলা)
        "cf_vixq4l",   // মাতার নামঃ
        "cf_vixoak",   // মাতার নাম:
        "cf_qrim4l",   // মায়ের নাম (বাংলা)
        "cf_1a8hl0z",  // মায়ের নাম (বাংলা)
        "cf_hdetdf",   // মায়ের নামঃ
        "cf_1pcuhfp",  // মায়ের নামঃ
        "cf_lnktsn"    // মাতার নাম(বাংলা)
    )

    fun isLegacyMotherHashKey(key: String): Boolean {
        val low = key.trim().lowercase()
        val base = low.replace(Regex("_\\d+$"), "")
        return base in LEGACY_MOTHER_HASH_KEYS
    }

    data class OrphanCustomFieldSummary(
        val key: String,
        val count: Int,
        val samples: List<String>,
        val looksLikeMotherName: Boolean
    )

    private fun isEnglishVariantLabelOrKey(raw: String): Boolean {
        val low = raw.trim().lowercase()
        return low.contains("ইংরেজি") || low.contains("english") || low.endsWith("_en")
    }

    private fun isNonDobBirthField(raw: String): Boolean {
        val low = raw.trim().lowercase()
        return low.contains("নিবন্ধন") ||
            low.contains("registration") ||
            low.contains("brn") ||
            low.contains("স্থান") ||
            low.contains("place")
    }

    private fun daysInMonth(year: Int, month: Int): Int = when (month) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)) 29 else 28
        else -> 30
    }

    fun parseDateTriple(raw: String): SimpleCalendarDate? {
        val ascii = fromBn(raw).trim()
        if (ascii.isEmpty()) return null
        val normalized = ascii.replace(Regex("\\s+"), " ")
        val parts = normalized.split('/', '-', '.', ' ')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val (day, month, year) = when {
            parts.size == 3 -> {
                val p0 = parts[0].toIntOrNull() ?: return null
                val p1 = parts[1].toIntOrNull() ?: return null
                val p2 = parts[2].toIntOrNull() ?: return null
                when {
                    parts[0].length == 4 -> Triple(p2, p1, p0) // yyyy-MM-dd
                    parts[2].length == 4 -> Triple(p0, p1, p2) // dd/MM/yyyy
                    else -> return null
                }
            }
            parts.size == 1 && parts[0].length == 8 && parts[0].all { it.isDigit() } -> {
                val digits = parts[0]
                val firstFour = digits.substring(0, 4).toIntOrNull() ?: return null
                if (firstFour in 1950..2100) {
                    // yyyyMMdd
                    Triple(digits.substring(6, 8).toInt(), digits.substring(4, 6).toInt(), firstFour)
                } else {
                    // ddMMyyyy
                    Triple(digits.substring(0, 2).toInt(), digits.substring(2, 4).toInt(), digits.substring(4, 8).toInt())
                }
            }
            else -> return null
        }

        if (year !in 1950..2100 || month !in 1..12) return null
        val maxDay = daysInMonth(year, month)
        if (day !in 1..maxDay) return null
        return SimpleCalendarDate(year = year, month = month, day = day)
    }

    fun resolveAcademicYearNumber(settings: Settings, nowMillis: Long = System.currentTimeMillis()): Int {
        val yearDigits = fromBn(settings.year).filter { it in '0'..'9' }
        val parsed = if (yearDigits.length >= 4) yearDigits.take(4).toIntOrNull() else null
        if (parsed != null && parsed in 2000..2100) return parsed
        val cal = Calendar.getInstance()
        cal.timeInMillis = nowMillis
        return cal.get(Calendar.YEAR)
    }

    fun resolveEffectiveAgeBaseDate(
        settings: Settings,
        nowMillis: Long = System.currentTimeMillis()
    ): SimpleCalendarDate {
        val configured = parseDateTriple(settings.resultRules.ageBaseDate)
        if (configured != null) return configured
        val academicYear = resolveAcademicYearNumber(settings, nowMillis)
        return SimpleCalendarDate(year = academicYear, month = 1, day = 1)
    }

    fun todayLocalDate(nowMillis: Long = System.currentTimeMillis()): SimpleCalendarDate {
        val cal = Calendar.getInstance()
        cal.timeInMillis = nowMillis
        return SimpleCalendarDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun todayDateBn(nowMillis: Long = System.currentTimeMillis()): String =
        todayLocalDate(nowMillis).toBnDdMmYyyy()

    fun utcPickerMillisToDate(utcMillis: Long): SimpleCalendarDate {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.timeInMillis = utcMillis
        return SimpleCalendarDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun calculateStudentAge(
        dobRaw: String,
        settings: Settings,
        nowMillis: Long = System.currentTimeMillis()
    ): StudentAgeInfo? {
        val base = resolveEffectiveAgeBaseDate(settings, nowMillis)
        return calculateStudentAge(dobRaw, base)
    }

    fun calculateStudentAge(
        dobRaw: String,
        baseDate: SimpleCalendarDate
    ): StudentAgeInfo? {
        val dob = parseDateTriple(dobRaw) ?: return null
        if (dob > baseDate) return null

        var years = baseDate.year - dob.year
        var months = baseDate.month - dob.month
        var days = baseDate.day - dob.day

        var borrowYear = baseDate.year
        var borrowMonth = baseDate.month
        while (days < 0) {
            borrowMonth -= 1
            if (borrowMonth <= 0) {
                borrowMonth = 12
                borrowYear -= 1
            }
            days += daysInMonth(borrowYear, borrowMonth)
            months -= 1
        }
        if (months < 0) {
            years -= 1
            months += 12
        }
        if (years < 0) return null

        val compactPlus = "${bn(years.toString())}+"
        val detailed = "${bn(years.toString())} বছর ${bn(months.toString())} মাস ${bn(days.toString())} দিন"
        return StudentAgeInfo(
            years = years,
            months = months,
            days = days,
            compactPlusBn = compactPlus,
            detailedBn = detailed,
            baseDate = baseDate,
            baseDateDisplayBn = baseDate.toBnDdMmYyyy()
        )
    }

    /**
     * Returns true if this custom field corresponds directly to one of the standard
     * upfront/handled profile fields (Father, Mother, DOB, Email) so it isn't duplicated
     * in the custom-fields list inside Details.
     */
    fun isHandledProfileCustomField(cf: CustomFieldDef): Boolean {
        if (isLegacyMotherHashKey(cf.key)) return true
        val combined = "${cf.label} ${cf.key}".lowercase()
        if (isEnglishVariantLabelOrKey(combined)) return false
        return FATHER_KEYWORDS.any { combined.contains(it) } ||
            MOTHER_KEYWORDS.any { combined.contains(it) } ||
            (!isNonDobBirthField(combined) && DOB_KEYWORDS.any { combined.contains(it) }) ||
            BRN_KEYWORDS.any { combined.contains(it) } ||
            ADMISSION_DATE_KEYWORDS.any { combined.contains(it) } ||
            STUDENT_CODE_KEYWORDS.any { combined.contains(it) } ||
            ACADEMIC_YEAR_KEYWORDS.any { combined.contains(it) } ||
            EMAIL_KEYWORDS.any { combined.contains(it) } ||
            GENDER_KEYWORDS.any { combined.contains(it) }
    }

    private fun findMatchingCustomFieldKey(
        settings: Settings,
        keywords: List<String>,
        excludePredicate: (String) -> Boolean = { false }
    ): String? {
        val bnFirst = settings.customFields.firstOrNull { cf ->
            val combined = "${cf.label} ${cf.key}".lowercase()
            !isEnglishVariantLabelOrKey(combined) &&
                !excludePredicate(combined) &&
                keywords.any { kw -> combined.contains(kw) }
        }
        if (bnFirst != null) return bnFirst.key
        return settings.customFields.firstOrNull { cf ->
            val combined = "${cf.label} ${cf.key}".lowercase()
            !excludePredicate(combined) &&
                keywords.any { kw -> combined.contains(kw) }
        }?.key
    }

    private fun resolveCustomOrXByKeywords(
        student: Student,
        settings: Settings,
        directKey: String,
        keywords: List<String>,
        excludePredicate: (String) -> Boolean = { false }
    ): String {
        val direct = student.x[directKey]?.trim().orEmpty()
        if (direct.isNotEmpty()) return direct

        settings.customFields.forEach { cf ->
            val combined = "${cf.label} ${cf.key}".lowercase()
            if (!isEnglishVariantLabelOrKey(combined) &&
                !excludePredicate(combined) &&
                keywords.any { kw -> combined.contains(kw) }
            ) {
                val v = student.x[cf.key]?.trim().orEmpty()
                if (v.isNotEmpty()) return v
            }
        }
        settings.customFields.forEach { cf ->
            val combined = "${cf.label} ${cf.key}".lowercase()
            if (!excludePredicate(combined) && keywords.any { kw -> combined.contains(kw) }) {
                val v = student.x[cf.key]?.trim().orEmpty()
                if (v.isNotEmpty()) return v
            }
        }

        student.x.entries.forEach { (k, v) ->
            val low = k.lowercase()
            if (!isEnglishVariantLabelOrKey(low) &&
                !excludePredicate(low) &&
                keywords.any { kw -> low.contains(kw) } &&
                v.trim().isNotEmpty()
            ) {
                return v.trim()
            }
        }
        return ""
    }

    fun resolveFatherName(student: Student, settings: Settings): String {
        val direct = student.guardian.trim()
        if (direct.isNotEmpty()) return direct
        return resolveCustomOrXByKeywords(student, settings, X_KEY_FATHER, FATHER_KEYWORDS)
    }

    fun resolveMotherName(student: Student, settings: Settings): String {
        val found = resolveCustomOrXByKeywords(student, settings, X_KEY_MOTHER, MOTHER_KEYWORDS)
        if (found.isNotEmpty()) return found
        student.x.entries.forEach { (k, v) ->
            if (isLegacyMotherHashKey(k) && v.trim().isNotEmpty()) {
                return v.trim()
            }
        }
        return ""
    }

    fun findOrphanCustomFieldSummaries(
        students: List<Student>,
        settings: Settings
    ): List<OrphanCustomFieldSummary> {
        val registeredKeys = settings.customFields.map { it.key }.toSet()
        val textKeySet = Repo.TEXT_KEYS.toSet()
        val bucket = linkedMapOf<String, MutableList<String>>()
        students.forEach { st ->
            st.x.entries.forEach { (k, rawVal) ->
                val v = rawVal.trim()
                if (v.isEmpty()) return@forEach
                if (k in registeredKeys || k in textKeySet) return@forEach
                if (k == X_KEY_SPECIAL_NEEDS) return@forEach
                if (isStudentProfileXKey(k) || isPromoOrInternalXKey(k) || isSystemAuditXKey(k) || isAbsentXKey(k)) {
                    return@forEach
                }
                bucket.getOrPut(k) { mutableListOf() }.add(v)
            }
        }
        return bucket.entries
            .map { (k, vals) ->
                val low = k.lowercase()
                val looksMother = isLegacyMotherHashKey(k) ||
                    (!isEnglishVariantLabelOrKey(low) && MOTHER_KEYWORDS.any { low.contains(it) })
                OrphanCustomFieldSummary(
                    key = k,
                    count = vals.size,
                    samples = vals.distinct().take(3),
                    looksLikeMotherName = looksMother
                )
            }
            .sortedWith(compareByDescending<OrphanCustomFieldSummary> { it.looksLikeMotherName }.thenByDescending { it.count })
    }

    fun resolveDob(student: Student, settings: Settings): String =
        resolveCustomOrXByKeywords(
            student = student,
            settings = settings,
            directKey = X_KEY_DOB,
            keywords = DOB_KEYWORDS,
            excludePredicate = ::isNonDobBirthField
        )

    fun resolveEmail(student: Student, settings: Settings): String =
        resolveCustomOrXByKeywords(student, settings, X_KEY_EMAIL, EMAIL_KEYWORDS)

    fun resolveBirthRegNo(student: Student, settings: Settings): String =
        resolveCustomOrXByKeywords(student, settings, X_KEY_BRN, BRN_KEYWORDS)

    fun resolveAdmissionDate(student: Student): String =
        student.x[X_KEY_ADMISSION_DATE]?.trim().orEmpty()

    fun resolveStudentCode(student: Student): String =
        student.x[X_KEY_STUDENT_CODE]?.trim().orEmpty()

    fun resolveAcademicYear(student: Student, settings: Settings): String =
        student.x[X_KEY_ACADEMIC_YEAR]?.trim()?.takeIf { it.isNotEmpty() } ?: settings.year

    private fun resolveCustomOrXWriteKey(
        student: Student,
        settings: Settings,
        directKey: String,
        keywords: List<String>,
        excludePredicate: (String) -> Boolean = { false }
    ): String {
        if (!student.x[directKey].isNullOrBlank()) return directKey
        val matchedCustom = findMatchingCustomFieldKey(settings, keywords, excludePredicate)
        if (matchedCustom != null) return matchedCustom
        val legacyXKey = student.x.entries.firstOrNull { (k, v) ->
            val low = k.lowercase()
            !isEnglishVariantLabelOrKey(low) &&
                !excludePredicate(low) &&
                keywords.any { kw -> low.contains(kw) } &&
                v.trim().isNotEmpty()
        }?.key
        return legacyXKey ?: directKey
    }

    fun resolveMotherWriteKey(student: Student, settings: Settings): String =
        resolveCustomOrXWriteKey(student, settings, X_KEY_MOTHER, MOTHER_KEYWORDS)

    fun resolveDobWriteKey(student: Student, settings: Settings): String =
        resolveCustomOrXWriteKey(student, settings, X_KEY_DOB, DOB_KEYWORDS, ::isNonDobBirthField)

    fun resolveEmailWriteKey(student: Student, settings: Settings): String =
        resolveCustomOrXWriteKey(student, settings, X_KEY_EMAIL, EMAIL_KEYWORDS)

    fun resolveProfile(student: Student, settings: Settings): StudentProfileDisplay {
        val fullAddress = listOfNotNull(
            student.village.trim().takeIf { it.isNotEmpty() }?.let { "গ্রাম: $it" },
            student.union.trim().takeIf { it.isNotEmpty() }?.let { "ইউনিয়ন: $it" },
            student.post.trim().takeIf { it.isNotEmpty() }?.let { "ডাকঘর: $it" },
            student.upazila.trim().takeIf { it.isNotEmpty() }?.let { "উপজেলা: $it" },
            student.district.trim().takeIf { it.isNotEmpty() }?.let { "জেলা: $it" }
        ).joinToString(", ")

        return StudentProfileDisplay(
            fatherName = resolveFatherName(student, settings),
            motherName = resolveMotherName(student, settings),
            dob = resolveDob(student, settings),
            email = resolveEmail(student, settings),
            village = student.village.trim(),
            mobile = student.mobile.trim(),
            fullAddress = fullAddress
        )
    }

    fun withMotherName(student: Student, settings: Settings, value: String): Student {
        val matchedCustom = findMatchingCustomFieldKey(settings, MOTHER_KEYWORDS)
        val targetKey = matchedCustom ?: X_KEY_MOTHER
        val nextX = student.x.toMutableMap()
        if (value.isBlank()) {
            nextX.remove(targetKey)
            nextX.remove(X_KEY_MOTHER)
            nextX.keys.filter { isLegacyMotherHashKey(it) }.forEach { nextX.remove(it) }
        } else {
            nextX[targetKey] = value
            if (matchedCustom != null) {
                nextX.remove(X_KEY_MOTHER)
            }
            nextX.keys.filter { it != targetKey && isLegacyMotherHashKey(it) }.forEach { nextX.remove(it) }
        }
        return student.copy(x = nextX)
    }

    fun withDob(student: Student, settings: Settings, value: String): Student {
        val matchedCustom = findMatchingCustomFieldKey(settings, DOB_KEYWORDS, ::isNonDobBirthField)
        val targetKey = matchedCustom ?: X_KEY_DOB
        val nextX = student.x.toMutableMap()
        if (value.isBlank()) {
            nextX.remove(targetKey)
            nextX.remove(X_KEY_DOB)
        } else {
            nextX[targetKey] = value
            if (matchedCustom != null) {
                nextX.remove(X_KEY_DOB)
            }
        }
        return student.copy(x = nextX)
    }

    fun withEmail(student: Student, settings: Settings, value: String): Student {
        val matchedCustom = findMatchingCustomFieldKey(settings, EMAIL_KEYWORDS)
        val targetKey = matchedCustom ?: X_KEY_EMAIL
        val nextX = student.x.toMutableMap()
        if (value.isBlank()) {
            nextX.remove(targetKey)
            nextX.remove(X_KEY_EMAIL)
        } else {
            nextX[targetKey] = value
            if (matchedCustom != null) {
                nextX.remove(X_KEY_EMAIL)
            }
        }
        return student.copy(x = nextX)
    }

    fun withBirthRegNo(student: Student, settings: Settings, value: String): Student {
        val clean = fromBn(value).filter { it.isDigit() }.take(17)
        val matchedCustom = findMatchingCustomFieldKey(settings, BRN_KEYWORDS)
        val targetKey = matchedCustom ?: X_KEY_BRN
        val nextX = student.x.toMutableMap()
        if (clean.isBlank()) {
            nextX.remove(targetKey)
            nextX.remove(X_KEY_BRN)
        } else {
            nextX[targetKey] = clean
            if (matchedCustom != null) {
                nextX.remove(X_KEY_BRN)
            }
        }
        return student.copy(x = nextX)
    }

    /**
     * Resolves the 4-digit birth year to keep fixed while suggesting middle BRN prefixes.
     * Priority: first 4 digits already typed in the BRN field (if 1950..2050), else DOB year.
     */
    fun extractBirthYearForBrn(brnRaw: String, dobRaw: String): String? {
        val brnDigits = fromBn(brnRaw).filter { it.isDigit() }
        if (brnDigits.length >= 4) {
            val prefixYear = brnDigits.substring(0, 4).toIntOrNull()
            if (prefixYear != null && prefixYear in 1950..2050) {
                return brnDigits.substring(0, 4)
            }
        }
        val dobYear = parseDateTriple(dobRaw)?.year
        return if (dobYear != null && dobYear in 1950..2050) dobYear.toString() else null
    }

    /**
     * Finds up to [maxSuggestions] most-used middle value prefixes from existing students' BRNs,
     * skipping the first 4 birth-year digits so each suggestion can be paired with any student's year.
     *
     * Uses the official 17-digit BD BRN layout as base (4-digit year + 7-digit location/office code),
     * and refines up to 10 middle digits only when a clear majority or multiple clusters share them.
     */
    fun resolveTopBirthRegMiddleSuggestions(
        students: List<Student>,
        settings: Settings,
        excludeStudentId: String? = null,
        maxSuggestions: Int = 3
    ): List<BirthRegMiddleSuggestion> {
        if (maxSuggestions <= 0 || students.isEmpty()) return emptyList()

        val afterYearList = students.asSequence()
            .filter { excludeStudentId == null || it.id != excludeStudentId }
            .map { fromBn(resolveBirthRegNo(it, settings)).filter { ch -> ch.isDigit() } }
            .filter { digits ->
                if (digits.length < 10) return@filter false
                val year = digits.substring(0, 4).toIntOrNull() ?: return@filter false
                year in 1950..2050
            }
            .map { it.substring(4) }
            .toList()

        if (afterYearList.isEmpty()) return emptyList()

        fun refineBucket(prefix: String, items: List<String>): List<BirthRegMiddleSuggestion> {
            val maxLen = 10
            if (prefix.length >= maxLen || items.size < 2) {
                return listOf(BirthRegMiddleSuggestion(prefix, items.size))
            }
            val nextLen = prefix.length + 1
            val minSplitCount = if (prefix.length >= 8) 3 else 2
            val subGroups = items
                .filter { it.length >= nextLen }
                .groupBy { it.substring(0, nextLen) }
                .filterValues { it.size >= minSplitCount }

            return when {
                subGroups.size >= 2 -> {
                    subGroups.entries.flatMap { (subPrefix, subItems) ->
                        refineBucket(subPrefix, subItems)
                    }
                }
                subGroups.size == 1 -> {
                    val (onlyPrefix, onlyItems) = subGroups.entries.first()
                    if (items.size >= 3 && onlyItems.size * 100 >= items.size * 65) {
                        refineBucket(onlyPrefix, onlyItems)
                    } else {
                        listOf(BirthRegMiddleSuggestion(prefix, items.size))
                    }
                }
                else -> listOf(BirthRegMiddleSuggestion(prefix, items.size))
            }
        }

        val baseGroups = afterYearList.groupBy { after ->
            if (after.length >= 7) after.substring(0, 7) else after.substring(0, 6)
        }

        return baseGroups.entries
            .flatMap { (basePrefix, items) -> refineBucket(basePrefix, items) }
            .sortedWith(
                compareByDescending<BirthRegMiddleSuggestion> { it.count }
                    .thenByDescending { it.middleDigits.length }
                    .thenBy { it.middleDigits }
            )
            .take(maxSuggestions)
    }

    fun withAdmissionDate(student: Student, value: String): Student {
        val clean = value.trim()
        val nextX = student.x.toMutableMap()
        if (clean.isBlank()) nextX.remove(X_KEY_ADMISSION_DATE) else nextX[X_KEY_ADMISSION_DATE] = clean
        return student.copy(x = nextX)
    }

    fun withStudentCode(student: Student, value: String): Student {
        val clean = value.trim()
        val nextX = student.x.toMutableMap()
        if (clean.isBlank()) nextX.remove(X_KEY_STUDENT_CODE) else nextX[X_KEY_STUDENT_CODE] = clean
        return student.copy(x = nextX)
    }

    fun withAcademicYear(student: Student, value: String): Student {
        val clean = value.trim()
        val nextX = student.x.toMutableMap()
        if (clean.isBlank()) nextX.remove(X_KEY_ACADEMIC_YEAR) else nextX[X_KEY_ACADEMIC_YEAR] = clean
        return student.copy(x = nextX)
    }

    fun resolveGender(student: Student, settings: Settings? = null): StudentGender? {
        val directCandidates = listOf(
            student.x[X_KEY_GENDER],
            student.x["SEX"],
            student.x["gender"],
            student.x["sex"],
            student.x["লিঙ্গ"]
        )
        directCandidates.forEach { raw ->
            StudentGender.fromRaw(raw)?.let { return it }
        }
        if (settings != null) {
            val customVal = resolveCustomOrXByKeywords(student, settings, X_KEY_GENDER, GENDER_KEYWORDS)
            StudentGender.fromRaw(customVal)?.let { return it }
        }
        return null
    }

    fun isStudentGirl(student: Student, settings: Settings? = null): Boolean =
        resolveGender(student, settings) == StudentGender.GIRL

    fun withGender(student: Student, gender: StudentGender?): Student {
        val nextX = student.x.toMutableMap()
        if (gender == null) {
            nextX.remove(X_KEY_GENDER)
        } else {
            nextX[X_KEY_GENDER] = gender.id
        }
        return student.copy(x = nextX)
    }

    fun resolvePrePrimaryTier(
        student: Student,
        settings: Settings? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): PrePrimaryAgeTier {
        val explicit = listOf(
            student.x[X_KEY_PRE_AGE],
            student.x["PRE_TIER"],
            student.x["pre_age"]
        ).firstNotNullOfOrNull { PrePrimaryAgeTier.fromRaw(it) }
        if (explicit != null) return explicit

        if (settings != null) {
            val dob = resolveDob(student, settings)
            val age = calculateStudentAge(dob, settings, nowMillis)
            if (age != null) {
                return if (age.years <= 4) PrePrimaryAgeTier.AGE_4_PLUS else PrePrimaryAgeTier.AGE_5_PLUS
            }
        }
        return PrePrimaryAgeTier.AGE_5_PLUS
    }

    fun hasExplicitPrePrimaryTier(student: Student): Boolean =
        listOf(student.x[X_KEY_PRE_AGE], student.x["PRE_TIER"], student.x["pre_age"])
            .any { PrePrimaryAgeTier.fromRaw(it) != null }

    fun withPrePrimaryTier(student: Student, tier: PrePrimaryAgeTier?): Student {
        val nextX = student.x.toMutableMap()
        if (tier == null) {
            nextX.remove(X_KEY_PRE_AGE)
        } else {
            nextX[X_KEY_PRE_AGE] = tier.id
        }
        return student.copy(x = nextX)
    }

    fun normalizeDialNumber(raw: String): String {
        val ascii = fromBn(raw).trim()
        if (ascii.isEmpty()) return ""
        val sb = StringBuilder()
        ascii.forEachIndexed { idx, ch ->
            when {
                ch == '+' && idx == 0 -> sb.append(ch)
                ch in '0'..'9' -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun normalizeWhatsAppNumber(raw: String): String {
        val digits = fromBn(raw).filter { it in '0'..'9' }
        if (digits.isEmpty()) return ""
        return when {
            digits.length == 11 && digits.startsWith("01") -> "88$digits"
            digits.length == 10 && digits.startsWith("1") -> "880$digits"
            digits.startsWith("880") && digits.length >= 13 -> digits
            else -> digits
        }
    }

    fun buildStudentShareMessage(
        student: Student,
        settings: Settings,
        eval: StudentEvalSummary? = null,
        ranked: RankedStudentResult? = null
    ): String {
        val profile = resolveProfile(student, settings)
        val ageInfo = calculateStudentAge(profile.dob, settings)
        val clsText = if (student.cls <= 0) "অনির্ধারিত" else "${classNameBn(student.cls, settings)} শ্রেণি"
        val rollText = if (student.roll <= 0) "রোল বিহীন" else bn(student.roll.toString().padStart(2, '0'))
        val lines = mutableListOf<String>()

        if (settings.school.isNotBlank()) {
            lines += settings.school
        }
        if (settings.year.isNotBlank()) {
            lines += "শিক্ষাবর্ষ: ${settings.year}"
        }
        lines += ""
        lines += "শিক্ষার্থীর তথ্য"
        lines += "নাম: ${student.name.ifBlank { "অনির্ধারিত" }}"
        lines += "শ্রেণি: $clsText | রোল: $rollText"
        if (profile.dob.isNotBlank()) {
            lines += "জন্মতারিখ: ${bn(profile.dob)}"
        }
        if (ageInfo != null) {
            lines += "বয়স (${ageInfo.baseDateDisplayBn} অনুযায়ী): ${ageInfo.detailedBn} (${ageInfo.compactPlusBn})"
        }
        if (student.religion.isNotBlank()) {
            lines += "ধর্ম: ${student.religion}"
        }
        if (student.isSpecialNeeds) {
            lines += "বিশেষ চাহিদাসম্পন্ন শিক্ষার্থী: হ্যাঁ"
        }
        if (profile.fatherName.isNotBlank()) {
            lines += "পিতার নাম: ${profile.fatherName}"
        }
        if (profile.motherName.isNotBlank()) {
            lines += "মাতার নাম: ${profile.motherName}"
        }
        if (profile.fullAddress.isNotBlank()) {
            lines += "ঠিকানা: ${profile.fullAddress}"
        }
        if (profile.mobile.isNotBlank()) {
            lines += "মোবাইল: ${bn(profile.mobile)}"
        }
        if (profile.email.isNotBlank()) {
            lines += "ইমেইল: ${profile.email}"
        }

        val birthRegNo = resolveBirthRegNo(student, settings)
        if (birthRegNo.isNotBlank()) {
            lines += "জন্ম নিবন্ধন নম্বর: ${bn(birthRegNo)}"
        }
        val studentCode = resolveStudentCode(student)
        if (studentCode.isNotBlank()) {
            lines += "শিক্ষার্থী আইডি: $studentCode"
        }

        if (eval != null && (eval.hasAnyData || eval.attendancePct != null)) {
            lines += ""
            lines += "একাডেমিক সারসংক্ষেপ"
            if (eval.hasAnyData) {
                val statusLabel = when {
                    eval.failedSubjectKeys.isNotEmpty() -> "সহায়তা প্রয়োজন (${bn(eval.failedSubjectKeys.size.toString())}টি বিষয়)"
                    eval.isPromoted -> "উত্তীর্ণ"
                    else -> "পর্যালোচনা"
                }
                lines += "গড় নম্বর: ${fmt(eval.obtainedAvgTotal)}/${fmt(eval.maxTotal)} (${fmt(eval.pct)}%) | গ্রেড: ${eval.grade} ($statusLabel)"
                if (ranked != null && ranked.rank > 0) {
                    val rankLabel = if (ranked.isJointRank) "যৌথ ${ordinalBn(ranked.rank)}" else ordinalBn(ranked.rank)
                    lines += "শ্রেণিতে মেধাক্রম: $rankLabel"
                }
            }
            eval.attendancePct?.let { att ->
                lines += "উপস্থিতির হার: ${fmt(att)}%"
            }
            val latestRem = listOf(3, 2, 1).firstNotNullOfOrNull { t ->
                student.x["REM_$t"]?.trim()?.takeIf { it.isNotEmpty() }?.let { t to it }
            }
            if (latestRem != null) {
                lines += "${termNameBn(latestRem.first)} মন্তব্য: ${latestRem.second}"
            }
        }
        return lines.joinToString("\n").trim()
    }
}
