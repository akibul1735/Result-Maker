package com.kgps.result

import java.util.Locale

object TemplateMakerDataBindings {

    private val TOKEN_REGEX = Regex("\\{\\{\\s*([^{}]*?)\\s*\\}\\}")

    private val TOKEN_ALIASES: Map<String, String> = mapOf(
        "school" to "school_name",
        "institution_name" to "school_name",
        "address" to "school_address",
        "school_addr" to "school_address",
        "date" to "today",
        "current_date" to "today",
        "issue_date" to "today",
        "academic_year" to "year",
        "session" to "year",
        "month" to "month_name",
        "exam" to "exam_name",
        "examination" to "exam_name",
        "head_teacher" to "head_name",
        "head_teacher_name" to "head_name",
        "headmaster" to "head_name",
        "headmaster_name" to "head_name",
        "hm_name" to "head_name",
        "head_designation" to "head_title",
        "hm_title" to "head_title",
        "pass_rate" to "overall_pass_rate",
        "name" to "student_name",
        "pupil_name" to "student_name",
        "learner_name" to "student_name",
        "father" to "student_father",
        "father_name" to "student_father",
        "fathers_name" to "student_father",
        "mother" to "student_mother",
        "mother_name" to "student_mother",
        "mothers_name" to "student_mother",
        "guardian" to "student_guardian",
        "guardian_name" to "student_guardian",
        "roll" to "student_roll",
        "roll_no" to "student_roll",
        "roll_number" to "student_roll",
        "dob" to "student_dob",
        "date_of_birth" to "student_dob",
        "birth_date" to "student_dob",
        "gender" to "student_gender",
        "sex" to "student_gender",
        "religion" to "student_religion",
        "mobile" to "student_mobile",
        "phone" to "student_mobile",
        "student_phone" to "student_mobile",
        "contact" to "student_mobile",
        "village" to "student_village",
        "post" to "student_post",
        "post_office" to "student_post",
        "union" to "student_union",
        "upazila" to "student_upazila",
        "thana" to "student_upazila",
        "district" to "student_district",
        "full_address" to "student_address",
        "admission_date" to "student_admission_date",
        "result" to "student_result",
        "result_status" to "student_result",
        "grade" to "student_grade",
        "merit_rank" to "student_merit_rank",
        "rank" to "student_merit_rank",
        "total_marks" to "student_total_marks",
        "max_marks" to "student_max_marks",
        "percentage" to "student_pct",
        "pct" to "student_pct",
        "attendance_pct" to "student_attendance_pct",
        "present_days" to "student_present_days",
        "birth_reg_no" to "survey_birth_reg",
        "brn" to "survey_birth_reg",
        "house_no" to "survey_house_no",
        "child_name" to "survey_name"
    )

    private val SCHOOL_LINE_HINTS = listOf(
        "সরকারি প্রাথমিক বিদ্যালয়",
        "সরকারি প্রাথমিক বিদ্যালয়",
        "প্রাথমিক বিদ্যালয়",
        "প্রাথমিক বিদ্যালয়",
        "primary school"
    )

    fun normalizeTokenKey(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.startsWith("custom:", ignoreCase = true)) {
            return "custom:" + trimmed.substring(7).trim()
        }
        if (trimmed.startsWith("sub:", ignoreCase = true)) {
            return "sub:" + trimmed.substring(4).trim()
        }
        return trimmed.lowercase(Locale.US).replace(Regex("[\\s\\-]+"), "_")
    }

    fun canonicalTokenKey(raw: String): String {
        val norm = normalizeTokenKey(raw)
        if (norm.startsWith("custom:") || norm.startsWith("sub:")) return norm
        return TOKEN_ALIASES[norm] ?: norm
    }

    fun resolvePlaceholders(
        raw: String,
        values: Map<String, String>,
        preservePageTokens: Boolean = false,
        onTokenSeen: ((String) -> Unit)? = null,
        onMissing: ((String) -> Unit)? = null
    ): String {
        if (!raw.contains("{{")) return raw
        val lowerLookup = if (values.keys.any { it.startsWith("custom:") || it.startsWith("sub:") }) {
            values.entries.associate { it.key.lowercase(Locale.US) to it.value }
        } else null
        return TOKEN_REGEX.replace(raw) { match ->
            val inner = match.groupValues[1].trim()
            if (inner.isEmpty()) return@replace ""
            val norm = normalizeTokenKey(inner)
            val canon = canonicalTokenKey(inner)
            if (canon == "page_num" || canon == "page_count") {
                return@replace if (preservePageTokens) {
                    "{{$canon}}"
                } else {
                    values[canon].orEmpty()
                }
            }
            onTokenSeen?.invoke(canon)
            val resolved = values[canon]
                ?: values[norm]
                ?: values[inner]
                ?: lowerLookup?.get(canon.lowercase(Locale.US))
            if (resolved == null || resolved.isEmpty()) {
                onMissing?.invoke(canon)
                ""
            } else {
                resolved
            }
        }
    }

    fun stripUnresolvedTokens(raw: String): String {
        if (!raw.contains("{{")) return raw
        return TOKEN_REGEX.replace(raw, "")
    }

    fun extractTokensFromText(raw: String): Set<String> {
        if (!raw.contains("{{")) return emptySet()
        val out = linkedSetOf<String>()
        TOKEN_REGEX.findAll(raw).forEach { m ->
            val inner = m.groupValues[1].trim()
            if (inner.isNotEmpty()) {
                val canon = canonicalTokenKey(inner)
                if (canon != "page_num" && canon != "page_count") out.add(canon)
            }
        }
        return out
    }

    fun extractTokensInTemplate(template: SavedTemplate): Set<String> {
        val out = linkedSetOf<String>()
        fun scan(s: String) { out.addAll(extractTokensFromText(s)) }
        template.headerLines.forEach { scan(it.text) }
        template.titleLines.forEach { scan(it.text) }
        template.metaRows.forEach { r -> r.items.forEach { scan(it.label); scan(it.valueTemplate) } }
        template.introBlocks.forEach { scan(it.text) }
        template.closingBlocks.forEach { scan(it.text) }
        template.signatureSlots.forEach { s ->
            scan(s.title)
            s.subtitleLines.forEach(::scan)
            scan(s.dateText)
        }
        scan(template.footerLeft)
        scan(template.footerCenter)
        scan(template.footerRight)
        template.columns.forEach { scan(it.defaultValue) }
        return out
    }

    fun templateNeedsSurveyData(template: SavedTemplate): Boolean {
        if (template.dataSource == TemplateDataSource.CHILD_SURVEY) return true
        if (template.selectedSurveyChildId.isNotBlank()) return true
        return extractTokensInTemplate(template).any { it.startsWith("survey_") }
    }

    fun applySmartSampleReplacement(
        template: SavedTemplate,
        enabledGroups: Set<TemplateFetchGroup>
    ): Pair<SavedTemplate, Int> {
        var hits = 0
        val updatedSamples = template.detectedSamples.toMutableMap()

        // 1. Replace longest detected sample literals first for enabled groups
        val pairs = template.detectedSamples.entries
            .map { (k, v) -> canonicalTokenKey(k) to v.trim() }
            .filter { (k, v) ->
                v.length >= 2 && !v.contains("{{") &&
                    (TemplateFieldCatalog.tokenGroup(k)?.let { it in enabledGroups } ?: false)
            }
            .sortedByDescending { it.second.length }

        fun replaceSamples(text: String): String {
            if (text.isBlank() || pairs.isEmpty()) return text
            var cur = text
            pairs.forEach { (key, sample) ->
                val token = "{{$key}}"
                if (cur.contains(sample, ignoreCase = false) && !cur.contains(token)) {
                    cur = cur.replace(sample, token)
                    hits++
                }
            }
            return cur
        }

        var next = mapAllTemplateStrings(template, ::replaceSamples)

        // 2. Replace hardcoded school name header lines if SCHOOL group is enabled
        if (TemplateFetchGroup.SCHOOL in enabledGroups) {
            val newHeaders = next.headerLines.map { line ->
                val t = line.text.trim()
                if (!t.contains("{{") && SCHOOL_LINE_HINTS.any { t.contains(it, ignoreCase = true) }) {
                    updatedSamples.putIfAbsent("school_name", t)
                    hits++
                    line.copy(text = "{{school_name}}")
                } else line
            }
            next = next.copy(headerLines = newHeaders)
        }

        // 3. Map unlabeled/hardcoded meta row values using Bengali/English labels
        val preferStudentClass = !next.showTable || next.selectedStudentId.isNotBlank()
        val newMetaRows = next.metaRows.map { row ->
            row.copy(items = row.items.map { item ->
                val vt = item.valueTemplate.trim()
                if (vt.contains("{{")) return@map item
                val guessed = guessTokenFromMetaLabel(item.label, preferStudentClass) ?: return@map item
                val grp = TemplateFieldCatalog.tokenGroup(guessed)
                if (grp != null && grp !in enabledGroups) return@map item
                if (vt.isNotEmpty() && !vt.all { it == '.' || it == '_' || it == '-' || it == ' ' }) {
                    updatedSamples.putIfAbsent(guessed, vt)
                }
                hits++
                item.copy(valueTemplate = "{{$guessed}}")
            })
        }
        next = next.copy(metaRows = newMetaRows, detectedSamples = updatedSamples)
        return next to hits
    }

    fun replaceLiteralEverywhere(
        template: SavedTemplate,
        findText: String,
        replacement: String
    ): Pair<SavedTemplate, Int> {
        val needle = findText.trim()
        if (needle.isEmpty() || needle == replacement) return template to 0
        var count = 0
        val next = mapAllTemplateStrings(template) { raw ->
            if (!raw.contains(needle)) raw
            else {
                var idx = 0
                while (true) {
                    val found = raw.indexOf(needle, idx)
                    if (found < 0) break
                    count++
                    idx = found + needle.length
                }
                raw.replace(needle, replacement)
            }
        }
        return next to count
    }

    private fun mapAllTemplateStrings(template: SavedTemplate, transform: (String) -> String): SavedTemplate =
        template.copy(
            headerLines = template.headerLines.map { it.copy(text = transform(it.text)) },
            titleLines = template.titleLines.map { it.copy(text = transform(it.text)) },
            metaRows = template.metaRows.map { r ->
                r.copy(items = r.items.map { it.copy(label = transform(it.label), valueTemplate = transform(it.valueTemplate)) })
            },
            introBlocks = template.introBlocks.map { it.copy(text = transform(it.text)) },
            closingBlocks = template.closingBlocks.map { it.copy(text = transform(it.text)) },
            signatureSlots = template.signatureSlots.map { s ->
                s.copy(
                    title = transform(s.title),
                    subtitleLines = s.subtitleLines.map(transform),
                    dateText = transform(s.dateText)
                )
            },
            footerLeft = transform(template.footerLeft),
            footerCenter = transform(template.footerCenter),
            footerRight = transform(template.footerRight)
        )

    private fun guessTokenFromMetaLabel(label: String, preferStudentClass: Boolean): String? {
        val l = label.trim().lowercase(Locale.US)
        if (l.isEmpty()) return null
        return when {
            l.contains("বিদ্যালয়") || l.contains("বিদ্যালয়") || l.contains("school") -> "school_name"
            l.contains("প্রধান শিক্ষক") || l.contains("head") -> "head_name"
            l.contains("শ্রেণি শিক্ষক") || l.contains("class teacher") -> "class_teacher"
            l.contains("পিতা") || l.contains("father") -> "student_father"
            l.contains("মাতা") || l.contains("mother") -> "student_mother"
            l.contains("অভিভাবক") || l.contains("guardian") -> "student_guardian"
            l.contains("শিক্ষার্থীর নাম") || l.contains("ছাত্র/ছাত্রীর নাম") || l.contains("student name") || l == "নাম:" || l == "নাম" -> "student_name"
            l.contains("রোল") || l.contains("roll") -> "student_roll"
            l.contains("জন্ম") || l.contains("dob") || l.contains("birth") -> "student_dob"
            l.contains("মোবাইল") || l.contains("mobile") || l.contains("phone") -> "student_mobile"
            l.contains("ধর্ম") || l.contains("religion") -> "student_religion"
            l.contains("গ্রাম") || l.contains("village") -> "student_village"
            l.contains("ঠিকানা") || l.contains("address") -> if (preferStudentClass) "student_address" else "school_address"
            l.contains("শ্রেণি") || l.contains("class") -> if (preferStudentClass) "student_class" else "class_name"
            l.contains("শিক্ষাবর্ষ") || l.contains("সেশন") || l.contains("year") || l.contains("session") -> "year"
            l.contains("পরীক্ষা") || l.contains("মূল্যায়ন") || l.contains("মূল্যায়ন") || l.contains("exam") -> "exam_name"
            l.contains("মাস") || l.contains("month") -> "month_name"
            l.contains("তারিখ") || l.contains("date") -> "today"
            else -> null
        }
    }
}
