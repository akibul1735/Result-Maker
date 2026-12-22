package com.kgps.result

import java.math.BigDecimal
import java.math.RoundingMode

enum class ResultSummaryExamPreset(
    val labelBn: String,
    val shortLabelBn: String,
    val defaultSourceTerm: ResultSummaryDataSourceTerm
) {
    TERM_1("প্রথম প্রান্তিক মূল্যায়ন", "১ম প্রান্তিক", ResultSummaryDataSourceTerm.TERM_1),
    TERM_2("দ্বিতীয় প্রান্তিক মূল্যায়ন", "২য় প্রান্তিক", ResultSummaryDataSourceTerm.TERM_2),
    TERM_3("তৃতীয় প্রান্তিক মূল্যায়ন", "৩য় প্রান্তিক", ResultSummaryDataSourceTerm.TERM_3),
    ANNUAL("বার্ষিক চূড়ান্ত মূল্যায়ন", "বার্ষিক চূড়ান্ত", ResultSummaryDataSourceTerm.ANNUAL),
    CUSTOM("কাস্টম পরীক্ষার নাম", "কাস্টম", ResultSummaryDataSourceTerm.NONE);

    fun composeTitle(yearDisplay: String, customExamName: String): String {
        val cleanYear = yearDisplay.trim()
        val yearSuffix = if (cleanYear.isNotEmpty()) " - $cleanYear খ্রি." else ""
        return when (this) {
            TERM_1, TERM_2, TERM_3, ANNUAL -> "${labelBn}ের ফলাফল$yearSuffix"
            CUSTOM -> {
                val base = customExamName.trim().ifBlank { "পরীক্ষার ফলাফল সারসংক্ষেপ" }
                val hasYear = cleanYear.isNotEmpty() && (
                    base.contains(bn(cleanYear)) || base.contains(fromBn(cleanYear))
                    )
                if (hasYear || cleanYear.isEmpty()) base else "$base$yearSuffix"
            }
        }
    }

    fun displayExamName(customExamName: String): String =
        if (this == CUSTOM) customExamName.trim().ifBlank { shortLabelBn } else labelBn
}

enum class ResultSummaryDataSourceTerm(
    val term: Int,
    val labelBn: String,
    val shortLabelBn: String
) {
    TERM_1(1, "১ম প্রান্তিক নম্বর থেকে", "১ম প্রান্তিক"),
    TERM_2(2, "২য় প্রান্তিক নম্বর থেকে", "২য় প্রান্তিক"),
    TERM_3(3, "৩য় প্রান্তিক নম্বর থেকে", "৩য় প্রান্তিক"),
    ANNUAL(0, "বার্ষিক চূড়ান্ত (গড়)", "বার্ষিক গড়"),
    NONE(-1, "অটো ফেচ নয় (ফাঁকা/ম্যানুয়াল)", "ফাঁকা")
}

enum class ResultSummaryHeaderAsset(val labelBn: String) {
    GOVT_SEAL("সরকারি সিল (বাংলাদেশ সরকার)"),
    DPE_LOGO("DPE লোগো (প্রাথমিক শিক্ষা)"),
    CUSTOM_SEAL("নিজস্ব বিদ্যালয় সিল (অফলাইন)"),
    HUB_WATERMARK("স্বাক্ষর হাব কাস্টম লোগো")
}

enum class ResultSummaryLogoColorMode(val labelBn: String) {
    COLOR("রঙিন"),
    BW("সাদা-কালো")
}

enum class ResultSummaryPadLineStyle(val labelBn: String) {
    DOUBLE("দ্বৈত কালো দাগ (মোটা + চিকন)"),
    SINGLE("একক কালো দাগ"),
    THICK("মোটা কালো দাগ")
}

enum class ResultSummaryRateBase(val labelBn: String, val shortLabelBn: String) {
    APPEARED("অংশগ্রহণকারী শিক্ষার্থী (ডিফল্ট)", "অংশগ্রহণকারী"),
    TOTAL_STUDENTS("মোট শিক্ষার্থী", "মোট শিক্ষার্থী")
}

enum class ResultSummaryRatePrecision(val labelBn: String) {
    INTEGER("পূর্ণসংখ্যা (৮৩%)"),
    ONE_DECIMAL("১ ঘর দশমিক (৮২.৬%)")
}

enum class ResultSummaryRemarkAlign(val labelBn: String) {
    CENTER("মাঝখানে (Center)"),
    LEFT("বামে (Left)")
}

enum class ResultSummaryColorMode(val labelBn: String) {
    COLOR("সফট কালার (আধুনিক)"),
    BW("সাদা-কালো প্রিন্ট (B&W)")
}

data class ResultSummaryRowEntry(
    val classId: Int,
    val classLabel: String,
    val included: Boolean = true,
    val totalText: String = "",
    val appearedText: String = "",
    val passedText: String = "",
    val failedOverrideText: String = "",
    val passRateOverrideText: String = "",
    val remark: String = "",
    val isManuallyEdited: Boolean = false,
    val hasFetchedMarks: Boolean = false
)

data class ResultSummaryComputedRow(
    val serial: Int,
    val entry: ResultSummaryRowEntry,
    val totalValue: Int?,
    val appearedValue: Int?,
    val passedValue: Int?,
    val failedValue: Int?,
    val isFailedOverridden: Boolean,
    val isPassRateOverridden: Boolean,
    val serialText: String,
    val classLabelText: String,
    val totalDisplay: String,
    val appearedDisplay: String,
    val passedDisplay: String,
    val failedDisplay: String,
    val passRateDisplay: String,
    val remarkDisplay: String,
    val validationWarning: String?,
    val isBlankMarksRow: Boolean
)

data class ResultSummaryTotals(
    val totalStudents: Int?,
    val appearedStudents: Int?,
    val passedStudents: Int?,
    val failedStudents: Int?,
    val totalDisplay: String,
    val appearedDisplay: String,
    val passedDisplay: String,
    val failedDisplay: String,
    val passRateDisplay: String,
    val remarkDisplay: String
)

data class ResultSummaryYearOption(
    val key: String,
    val yearText: String,
    val isLiveSelected: Boolean,
    val studentCount: Int
)

data class ResultSummaryResolvedSession(
    val key: String,
    val yearText: String,
    val students: List<Student>,
    val settings: Settings,
    val isCustomYear: Boolean
)

data class ResultSummaryStampLine(
    val text: String,
    val isBold: Boolean
)

data class ResultSummaryConfig(
    val selectedYearKey: String = "",
    val customYearText: String = "",
    val examPreset: ResultSummaryExamPreset = ResultSummaryExamPreset.TERM_3,
    val customExamName: String = "",
    val dataSourceTerm: ResultSummaryDataSourceTerm = ResultSummaryDataSourceTerm.TERM_3,
    val schoolNameOverride: String = "",
    val schoolAddressOverride: String = "",
    val customTitle: String = "",
    val rows: List<ResultSummaryRowEntry> = emptyList(),
    val rowsInitialized: Boolean = false,
    val numeralMode: TabulationNumeralMode = TabulationNumeralMode.BENGALI,
    val zeroPadTwoDigits: Boolean = false,
    val rateBase: ResultSummaryRateBase = ResultSummaryRateBase.APPEARED,
    val ratePrecision: ResultSummaryRatePrecision = ResultSummaryRatePrecision.INTEGER,
    val showTotalPassRate: Boolean = true,
    val totalPassRateOverrideText: String = "",
    val totalRemarkText: String = "",
    val remarkAlign: ResultSummaryRemarkAlign = ResultSummaryRemarkAlign.CENTER,
    val bnFontId: String = "",
    val enFontId: String = "",
    val linkMargins: Boolean = true,
    val marginTopInches: Float = 0.48f,
    val marginBottomInches: Float = 0.48f,
    val marginLeftInches: Float = 0.52f,
    val marginRightInches: Float = 0.52f,
    val headerTopGapPt: Float = 6f,
    val tableFontPt: Float = 11.0f,
    val rowHeightPt: Float = 40f,
    val headerShading: Boolean = true,
    val zebraStriping: Boolean = false,
    val showPadDivider: Boolean = true,
    val padDividerStyle: ResultSummaryPadLineStyle = ResultSummaryPadLineStyle.DOUBLE,
    val padDividerGapBelowPt: Float = 18f,
    val showTitleRule: Boolean = false,
    val colorMode: ResultSummaryColorMode = ResultSummaryColorMode.COLOR,
    val showLeftLogo: Boolean = true,
    val leftLogoAsset: ResultSummaryHeaderAsset = ResultSummaryHeaderAsset.GOVT_SEAL,
    val showRightLogo: Boolean = true,
    val rightLogoAsset: ResultSummaryHeaderAsset = ResultSummaryHeaderAsset.DPE_LOGO,
    val logoColorMode: ResultSummaryLogoColorMode = ResultSummaryLogoColorMode.COLOR,
    val logoSizePt: Float = 54f,
    val showSignatureBlock: Boolean = true,
    val showSignatureImage: Boolean = true,
    val showSignatureTitle: Boolean = true,
    val signatureTitle: String = "প্রধান শিক্ষকের স্বাক্ষর",
    val signatureScale: Float = 1.0f,
    val showSignatureLine: Boolean = true,
    val showSignatureDate: Boolean = false,
    val signatureDateText: String = "",
    val signatureTopGapPt: Float = 84f,
    val showStampBlock: Boolean = true,
    val showStampName: Boolean = true,
    val showStampDesignation: Boolean = true,
    val showStampSchool: Boolean = true,
    val showStampAddress: Boolean = true,
    val stampNameOverride: String = "",
    val stampDesignationOverride: String = "",
    val stampSchoolOverride: String = "",
    val stampAddressOverride: String = ""
) {
    val safeMarginTopPt: Float get() = marginTopInches.coerceIn(0.20f, 1.60f) * 72f
    val safeMarginBottomPt: Float get() = marginBottomInches.coerceIn(0.20f, 1.60f) * 72f
    val safeMarginLeftPt: Float get() = marginLeftInches.coerceIn(0.20f, 1.60f) * 72f
    val safeMarginRightPt: Float get() = marginRightInches.coerceIn(0.20f, 1.60f) * 72f
    val safeHeaderTopGapPt: Float get() = headerTopGapPt.coerceIn(0f, 80f)
    val safePadDividerGapBelowPt: Float get() = padDividerGapBelowPt.coerceIn(4f, 100f)
    val safeTableFontPt: Float get() = tableFontPt.coerceIn(8.0f, 15.0f)
    val safeRowHeightPt: Float get() = rowHeightPt.coerceIn(22f, 64f)
    val safeLogoSizePt: Float get() = logoSizePt.coerceIn(32f, 92f)
    val safeSignatureScale: Float get() = signatureScale.coerceIn(0.55f, 1.80f)
    val safeSignatureTopGapPt: Float get() = signatureTopGapPt.coerceIn(24f, 220f)
}

data class ResultSummaryDocumentSpec(
    val pageWidthPt: Int = 595,
    val pageHeightPt: Int = 842,
    val schoolName: String,
    val schoolAddress: String,
    val titleLine: String,
    val resolvedYearDisplay: String,
    val rows: List<ResultSummaryComputedRow>,
    val totals: ResultSummaryTotals,
    val stampLines: List<ResultSummaryStampLine>,
    val bnFontId: String,
    val enFontId: String,
    val anyValidationWarning: Boolean,
    val anyManualEdit: Boolean,
    val config: ResultSummaryConfig
)

object ResultSummaryPlanner {
    const val CUSTOM_YEAR_KEY = "__CUSTOM__"
    const val PAGE_WIDTH_PT = 595
    const val PAGE_HEIGHT_PT = 842

    fun formatDigits(raw: String, mode: TabulationNumeralMode): String = when (mode) {
        TabulationNumeralMode.BENGALI -> bn(raw)
        TabulationNumeralMode.ENGLISH -> fromBn(raw)
    }

    fun parseNonNegativeInt(raw: String?): Int? {
        val cleaned = fromBn(raw.orEmpty()).trim().replace(",", "")
        if (cleaned.isEmpty()) return null
        val parsed = cleaned.toIntOrNull() ?: return null
        return parsed.takeIf { it >= 0 }
    }

    fun formatCount(
        value: Int?,
        mode: TabulationNumeralMode,
        zeroPadTwoDigits: Boolean
    ): String {
        if (value == null) return ""
        val raw = if (zeroPadTwoDigits && value in 0..9) "0$value" else value.toString()
        return formatDigits(raw, mode)
    }

    fun formatRate(
        passed: Int?,
        denominator: Int?,
        mode: TabulationNumeralMode,
        precision: ResultSummaryRatePrecision
    ): String {
        if (passed == null || denominator == null || denominator <= 0) return ""
        val pct = (passed.toDouble() / denominator.toDouble()) * 100.0
        if (!pct.isFinite()) return ""
        val safePct = pct.coerceAtLeast(0.0)
        val formatted = when (precision) {
            ResultSummaryRatePrecision.INTEGER -> BigDecimal.valueOf(safePct)
                .setScale(0, RoundingMode.HALF_UP)
                .toPlainString()

            ResultSummaryRatePrecision.ONE_DECIMAL -> BigDecimal.valueOf(safePct)
                .setScale(1, RoundingMode.HALF_UP)
                .let { bd ->
                    if (bd.compareTo(BigDecimal.ZERO) == 0) "0"
                    else bd.stripTrailingZeros().toPlainString()
                }
        }
        return "${formatDigits(formatted, mode)}%"
    }

    fun resolveYearOptions(
        liveStudents: List<Student>,
        liveSettings: Settings,
        sessions: List<AcademicYearSession>,
        liveSelectedYear: String
    ): List<ResultSummaryYearOption> {
        val liveYearText = liveSelectedYear.trim()
            .ifBlank { liveSettings.year.trim() }
            .ifBlank { "২০২৬" }
        val liveKey = AcademicYearEngine.canonicalYearKey(liveYearText).ifBlank { "2026" }
        val byKey = linkedMapOf<String, ResultSummaryYearOption>()
        byKey[liveKey] = ResultSummaryYearOption(
            key = liveKey,
            yearText = liveYearText,
            isLiveSelected = true,
            studentCount = liveStudents.size
        )
        sessions.sortedByDescending { it.canonicalKey }.forEach { session ->
            val key = session.canonicalKey.ifBlank { return@forEach }
            if (key !in byKey) {
                byKey[key] = ResultSummaryYearOption(
                    key = key,
                    yearText = session.year.trim().ifBlank { key },
                    isLiveSelected = false,
                    studentCount = session.students.size
                )
            }
        }
        return byKey.values.toList()
    }

    fun resolveSessionForYear(
        selectedYearKey: String,
        liveStudents: List<Student>,
        liveSettings: Settings,
        sessions: List<AcademicYearSession>,
        liveSelectedYear: String
    ): ResultSummaryResolvedSession {
        val liveYearText = liveSelectedYear.trim()
            .ifBlank { liveSettings.year.trim() }
            .ifBlank { "২০২৬" }
        val liveKey = AcademicYearEngine.canonicalYearKey(liveYearText).ifBlank { "2026" }
        val trimmedKey = selectedYearKey.trim()
        if (trimmedKey == CUSTOM_YEAR_KEY) {
            return ResultSummaryResolvedSession(
                key = CUSTOM_YEAR_KEY,
                yearText = liveYearText,
                students = emptyList(),
                settings = liveSettings,
                isCustomYear = true
            )
        }
        if (trimmedKey.isEmpty() || AcademicYearEngine.isSameYear(trimmedKey, liveKey)) {
            return ResultSummaryResolvedSession(
                key = liveKey,
                yearText = liveYearText,
                students = liveStudents,
                settings = liveSettings,
                isCustomYear = false
            )
        }
        val matched = sessions.firstOrNull { AcademicYearEngine.isSameYear(it.canonicalKey, trimmedKey) }
        return if (matched != null) {
            ResultSummaryResolvedSession(
                key = matched.canonicalKey,
                yearText = matched.year.trim().ifBlank { matched.canonicalKey },
                students = matched.students,
                settings = matched.settings,
                isCustomYear = false
            )
        } else {
            ResultSummaryResolvedSession(
                key = liveKey,
                yearText = liveYearText,
                students = liveStudents,
                settings = liveSettings,
                isCustomYear = false
            )
        }
    }

    fun orderedClassIds(
        settings: Settings,
        allowedClassIds: List<Int>? = null
    ): List<Int> {
        val active = activeClassIds(settings)
        val filtered = if (allowedClassIds != null) {
            val allowedSet = allowedClassIds.toSet()
            active.filter { it in allowedSet }
        } else {
            active
        }
        val base = filtered.ifEmpty { (1..5).toList() }
        return base.distinct().sortedBy { classSortOrder(it, settings) }
    }

    fun fetchRowForClass(
        classId: Int,
        students: List<Student>,
        settings: Settings,
        sourceTerm: ResultSummaryDataSourceTerm,
        included: Boolean
    ): ResultSummaryRowEntry {
        val label = classShortBn(classId, settings)
        val classStudents = students.filter { it.cls == classId && it.hasName }
        val totalText = if (classStudents.isNotEmpty()) classStudents.size.toString() else ""
        if (sourceTerm.term < 0 || classStudents.isEmpty()) {
            return ResultSummaryRowEntry(
                classId = classId,
                classLabel = label,
                included = included,
                totalText = totalText,
                hasFetchedMarks = false
            )
        }

        val rules = settings.resultRules
        val scopedTerm = sourceTerm.term
        val terms = if (scopedTerm in 1..3) {
            listOf(scopedTerm)
        } else {
            ResultRulesEngine.activeTermsForClass(classStudents, rules, settings)
        }
        if (terms.isEmpty()) {
            return ResultSummaryRowEntry(
                classId = classId,
                classLabel = label,
                included = included,
                totalText = totalText,
                hasFetchedMarks = false
            )
        }

        val evalSubjectKeys = ResultRulesEngine.evaluatedSubjectKeysFor(classId, rules, settings)
        val ranked = ResultRulesEngine.rankClassStudents(
            classStudents = classStudents,
            rules = rules,
            scopedTerm = scopedTerm,
            settings = settings
        )
        val appeared = ranked.filter { item ->
            val keysToCheck = evalSubjectKeys
                ?: subjectsFor(item.student.cls, item.student.religion, settings).map { it.key }.toSet()
            item.eval.hasAnyData && hasAnyNumericMarkInTerms(item.student, terms, keysToCheck)
        }
        if (appeared.isEmpty()) {
            return ResultSummaryRowEntry(
                classId = classId,
                classLabel = label,
                included = included,
                totalText = totalText,
                hasFetchedMarks = false
            )
        }

        val passedCount = appeared.count { it.eval.isPromoted }
        return ResultSummaryRowEntry(
            classId = classId,
            classLabel = label,
            included = included,
            totalText = totalText,
            appearedText = appeared.size.toString(),
            passedText = passedCount.toString(),
            failedOverrideText = "",
            passRateOverrideText = "",
            remark = "",
            isManuallyEdited = false,
            hasFetchedMarks = true
        )
    }

    private fun hasAnyNumericMarkInTerms(
        student: Student,
        terms: List<Int>,
        subjectKeys: Set<String>
    ): Boolean {
        if (student.m.isEmpty()) return false
        return terms.any { t ->
            subjectKeys.any { sk ->
                val prefix = "${sk}_${t}_"
                student.m.keys.any { k -> k.startsWith(prefix) }
            }
        }
    }

    fun fetchRows(
        students: List<Student>,
        settings: Settings,
        sourceTerm: ResultSummaryDataSourceTerm,
        allowedClassIds: List<Int>? = null,
        existingRows: List<ResultSummaryRowEntry> = emptyList()
    ): List<ResultSummaryRowEntry> {
        val existingIncluded = existingRows.associate { it.classId to it.included }
        val classIds = orderedClassIds(settings, allowedClassIds)
        val hasAnyPrimary = classIds.any { it in 1..5 }
        return classIds.map { cls ->
            val defaultIncluded = if (hasAnyPrimary) cls in 1..5 else true
            val included = existingIncluded[cls] ?: defaultIncluded
            fetchRowForClass(
                classId = cls,
                students = students,
                settings = settings,
                sourceTerm = sourceTerm,
                included = included
            )
        }
    }

    fun ensureRowsCoverClasses(
        rows: List<ResultSummaryRowEntry>,
        settings: Settings,
        allowedClassIds: List<Int>? = null
    ): List<ResultSummaryRowEntry> {
        val byId = rows.associateBy { it.classId }
        val classIds = orderedClassIds(settings, allowedClassIds)
        val hasAnyPrimary = classIds.any { it in 1..5 }
        return classIds.map { cls ->
            byId[cls] ?: ResultSummaryRowEntry(
                classId = cls,
                classLabel = classShortBn(cls, settings),
                included = if (hasAnyPrimary) cls in 1..5 else true
            )
        }
    }

    fun resolveStampLines(
        config: ResultSummaryConfig,
        headTeacherName: String,
        headTeacherTitle: String,
        schoolName: String,
        schoolAddress: String
    ): List<ResultSummaryStampLine> {
        if (!config.showStampBlock) return emptyList()
        return buildList {
            if (config.showStampName) {
                val name = config.stampNameOverride.trim().ifBlank { headTeacherName.trim() }
                if (name.isNotEmpty()) add(ResultSummaryStampLine(name, isBold = true))
            }
            if (config.showStampDesignation) {
                val desig = config.stampDesignationOverride.trim()
                    .ifBlank { headTeacherTitle.trim().ifBlank { "প্রধান শিক্ষক" } }
                if (desig.isNotEmpty()) add(ResultSummaryStampLine(desig, isBold = false))
            }
            if (config.showStampSchool) {
                val school = config.stampSchoolOverride.trim().ifBlank { schoolName.trim() }
                if (school.isNotEmpty()) add(ResultSummaryStampLine(school, isBold = false))
            }
            if (config.showStampAddress) {
                val addr = config.stampAddressOverride.trim().ifBlank { schoolAddress.trim() }
                if (addr.isNotEmpty()) add(ResultSummaryStampLine(addr, isBold = false))
            }
        }
    }

    fun buildDocumentSpec(
        config: ResultSummaryConfig,
        sessionSettings: Settings,
        resolvedYearText: String,
        headTeacherName: String = "",
        headTeacherTitle: String = "প্রধান শিক্ষক",
        allowedClassIds: List<Int>? = null
    ): ResultSummaryDocumentSpec {
        val rawYear = if (config.selectedYearKey.trim() == CUSTOM_YEAR_KEY) {
            config.customYearText.trim().ifBlank { resolvedYearText.trim() }
        } else {
            resolvedYearText.trim().ifBlank { sessionSettings.year.trim() }
        }
        val yearDisplay = formatDigits(rawYear.ifBlank { "২০২৬" }, config.numeralMode)

        val schoolName = config.schoolNameOverride.trim()
            .ifBlank { sessionSettings.school.trim() }
            .ifBlank { "সরকারি প্রাথমিক বিদ্যালয়" }
        val schoolAddress = config.schoolAddressOverride.trim()
            .ifBlank { sessionSettings.schoolAddress.trim() }
        val titleLine = config.customTitle.trim()
            .ifBlank { config.examPreset.composeTitle(yearDisplay, config.customExamName) }

        val coveredRows = ensureRowsCoverClasses(config.rows, sessionSettings, allowedClassIds)
        val includedRows = coveredRows.filter { it.included }

        var sumTotal = 0
        var hasTotal = false
        var sumAppeared = 0
        var hasAppeared = false
        var sumPassed = 0
        var hasPassed = false
        var sumFailed = 0
        var hasFailed = false

        val computedRows = includedRows.mapIndexed { idx, entry ->
            val totalVal = parseNonNegativeInt(entry.totalText)
            val appearedVal = parseNonNegativeInt(entry.appearedText)
            val passedVal = parseNonNegativeInt(entry.passedText)
            val failedOverride = parseNonNegativeInt(entry.failedOverrideText)
            val autoFailed = if (appearedVal != null && passedVal != null) {
                (appearedVal - passedVal).coerceAtLeast(0)
            } else {
                null
            }
            val failedVal = failedOverride ?: autoFailed
            val isFailedOverridden = failedOverride != null

            val rateOverrideRaw = entry.passRateOverrideText.trim()
            val isPassRateOverridden = rateOverrideRaw.isNotEmpty()
            val denom = when (config.rateBase) {
                ResultSummaryRateBase.APPEARED -> appearedVal
                ResultSummaryRateBase.TOTAL_STUDENTS -> totalVal
            }
            val passRateDisplay = if (isPassRateOverridden) {
                formatDigits(rateOverrideRaw, config.numeralMode)
            } else {
                formatRate(passedVal, denom, config.numeralMode, config.ratePrecision)
            }

            if (totalVal != null) {
                sumTotal += totalVal
                hasTotal = true
            }
            if (appearedVal != null) {
                sumAppeared += appearedVal
                hasAppeared = true
            }
            if (passedVal != null) {
                sumPassed += passedVal
                hasPassed = true
            }
            if (failedVal != null) {
                sumFailed += failedVal
                hasFailed = true
            }

            val warning = when {
                totalVal != null && appearedVal != null && appearedVal > totalVal ->
                    "অংশগ্রহণকারী মোট শিক্ষার্থীর বেশি"

                appearedVal != null && passedVal != null && passedVal > appearedVal ->
                    "কৃতকার্য অংশগ্রহণকারীর বেশি"

                else -> null
            }

            val serial = idx + 1
            val isBlankMarks = appearedVal == null && passedVal == null &&
                failedVal == null && passRateDisplay.isBlank()

            ResultSummaryComputedRow(
                serial = serial,
                entry = entry,
                totalValue = totalVal,
                appearedValue = appearedVal,
                passedValue = passedVal,
                failedValue = failedVal,
                isFailedOverridden = isFailedOverridden,
                isPassRateOverridden = isPassRateOverridden,
                serialText = formatDigits(serial.toString(), config.numeralMode),
                classLabelText = entry.classLabel.ifBlank { classShortBn(entry.classId, sessionSettings) },
                totalDisplay = formatCount(totalVal, config.numeralMode, config.zeroPadTwoDigits),
                appearedDisplay = formatCount(appearedVal, config.numeralMode, config.zeroPadTwoDigits),
                passedDisplay = formatCount(passedVal, config.numeralMode, config.zeroPadTwoDigits),
                failedDisplay = formatCount(failedVal, config.numeralMode, config.zeroPadTwoDigits),
                passRateDisplay = passRateDisplay,
                remarkDisplay = entry.remark.trim(),
                validationWarning = warning,
                isBlankMarksRow = isBlankMarks
            )
        }

        val totalStudents = if (hasTotal) sumTotal else null
        val appearedStudents = if (hasAppeared) sumAppeared else null
        val passedStudents = if (hasPassed) sumPassed else null
        val failedStudents = if (hasFailed) sumFailed else null

        val totalDenom = when (config.rateBase) {
            ResultSummaryRateBase.APPEARED -> appearedStudents
            ResultSummaryRateBase.TOTAL_STUDENTS -> totalStudents
        }
        val totalPassRateDisplay = when {
            !config.showTotalPassRate -> ""
            config.totalPassRateOverrideText.isNotBlank() ->
                formatDigits(config.totalPassRateOverrideText.trim(), config.numeralMode)

            else -> formatRate(passedStudents, totalDenom, config.numeralMode, config.ratePrecision)
        }

        val totals = ResultSummaryTotals(
            totalStudents = totalStudents,
            appearedStudents = appearedStudents,
            passedStudents = passedStudents,
            failedStudents = failedStudents,
            totalDisplay = formatCount(totalStudents, config.numeralMode, config.zeroPadTwoDigits),
            appearedDisplay = formatCount(appearedStudents, config.numeralMode, config.zeroPadTwoDigits),
            passedDisplay = formatCount(passedStudents, config.numeralMode, config.zeroPadTwoDigits),
            failedDisplay = formatCount(failedStudents, config.numeralMode, config.zeroPadTwoDigits),
            passRateDisplay = totalPassRateDisplay,
            remarkDisplay = config.totalRemarkText.trim()
        )

        val stampLines = resolveStampLines(
            config = config,
            headTeacherName = headTeacherName,
            headTeacherTitle = headTeacherTitle,
            schoolName = schoolName,
            schoolAddress = schoolAddress
        )

        val bnFont = config.bnFontId.ifBlank { sessionSettings.pdfFont.ifBlank { "noto_serif" } }
        val enFont = config.enFontId.ifBlank { sessionSettings.pdfEnglishFont.ifBlank { "times_new_roman" } }

        return ResultSummaryDocumentSpec(
            pageWidthPt = PAGE_WIDTH_PT,
            pageHeightPt = PAGE_HEIGHT_PT,
            schoolName = schoolName,
            schoolAddress = schoolAddress,
            titleLine = titleLine,
            resolvedYearDisplay = yearDisplay,
            rows = computedRows,
            totals = totals,
            stampLines = stampLines,
            bnFontId = bnFont,
            enFontId = enFont,
            anyValidationWarning = computedRows.any { it.validationWarning != null },
            anyManualEdit = coveredRows.any { it.isManuallyEdited },
            config = config
        )
    }
}
