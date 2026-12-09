package com.kgps.result

const val X_KEY_FATHER = "FATHER"
const val X_KEY_MOTHER = "MOTHER"
const val X_KEY_DOB = "DOB"
const val X_KEY_EMAIL = "EMAIL"

fun isStudentProfileXKey(key: String): Boolean =
    key == X_KEY_FATHER || key == X_KEY_MOTHER || key == X_KEY_DOB || key == X_KEY_EMAIL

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

        // 1. Registered custom fields (preferring non-English fields first)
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

        // 2. Orphan/raw student.x keys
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

    fun resolveMotherName(student: Student, settings: Settings): String =
        resolveCustomOrXByKeywords(student, settings, X_KEY_MOTHER, MOTHER_KEYWORDS)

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

    /**
     * Updates mother name cleanly: writes to matching Bengali customField if configured
     * (keeping BirthCert / Testimonial synced), otherwise writes to [X_KEY_MOTHER].
     */
    fun withMotherName(student: Student, settings: Settings, value: String): Student {
        val matchedCustom = findMatchingCustomFieldKey(settings, MOTHER_KEYWORDS)
        val targetKey = matchedCustom ?: X_KEY_MOTHER
        val nextX = student.x.toMutableMap()
        if (value.isBlank()) {
            nextX.remove(targetKey)
            nextX.remove(X_KEY_MOTHER)
        } else {
            nextX[targetKey] = value
            if (matchedCustom != null) {
                nextX.remove(X_KEY_MOTHER)
            }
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

        val birthRegKey = settings.customFields.firstOrNull { cf ->
            val low = "${cf.label} ${cf.key}".lowercase()
            low.contains("নিবন্ধন") || low.contains("brn") || low.contains("registration")
        }?.key
        val birthRegNo = birthRegKey?.let { student.x[it]?.trim().orEmpty() }.orEmpty()
        if (birthRegNo.isNotBlank()) {
            lines += "জন্ম নিবন্ধন নম্বর: ${bn(birthRegNo)}"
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
