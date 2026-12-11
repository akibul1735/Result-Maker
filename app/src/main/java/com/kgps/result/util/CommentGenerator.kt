package com.kgps.result.util

import com.kgps.result.ResultEvaluationRules
import com.kgps.result.ResultRulesEngine
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.Sub
import com.kgps.result.bn
import com.kgps.result.fromBn
import com.kgps.result.hasSub
import com.kgps.result.mk
import com.kgps.result.subs
import com.kgps.result.syllabusTierForClass
import com.kgps.result.total
import kotlin.math.abs
import kotlin.math.roundToInt

enum class CommentGradeBand(val labelBn: String) {
    OTI_UTTOM("অতি উত্তম"),
    UTTOM("উত্তম"),
    SONTOSHJONOK("সন্তোষজনক"),
    SOHAYOTA_PROYOJON("সহায়তা প্রয়োজন")
}

enum class CommentCategory(val labelBn: String) {
    COMBINED("সমন্বিত"),
    SUBJECT_ANALYSIS("বিষয় খুঁটিনাটি"),
    ACADEMIC("ফলাফল ও প্রগতি"),
    ATTENDANCE("উপস্থিতি"),
    TRAITS("গুণাবলি ও আচরণ"),
    ENCOURAGEMENT("উৎসাহ ও পরামর্শ")
}

data class GeneratedCommentOption(
    val id: String,
    val text: String,
    val category: CommentCategory,
    val toneLabel: String,
    val matchScore: Int,
    val wordCount: Int
)

data class SubjectEval(
    val sub: Sub,
    val shortName: String,
    val ultraShortName: String,
    val obtained: Double,
    val fullMarks: Int,
    val percent: Double,
    val contPercent: Double?,
    val wrPercent: Double?,
    val tbPercent: Double?,
    val actPercent: Double?,
    val langPercent: Double?,
    val ctPercent: Double?,
    val prevDelta: Double?
)

data class DetailedTermAnalysis(
    val term: Int,
    val isLowerPrimary: Boolean,
    val evaluatedCoreSubs: List<Sub>,
    val seed: Int,
    val subjectEvals: List<SubjectEval>,
    val enteredCount: Int,
    val totalSubjectsCount: Int,
    val averagePercent: Double?,
    val gradeBand: CommentGradeBand?,
    val prevTermAveragePercent: Double?,
    val termDelta: Double?,
    val strongSubjects: List<SubjectEval>,
    val weakSubjects: List<SubjectEval>,
    val borderlineSubjects: List<SubjectEval>,
    val allSubjectsWeak: Boolean,
    val topSubject: SubjectEval?,
    val lowestSubject: SubjectEval?,
    val mostImprovedSubject: SubjectEval?,
    val mostDeclinedSubject: SubjectEval?,
    val avgContPct: Double?,
    val avgWrPct: Double?,
    val avgTbPct: Double?,
    val avgLangPct: Double?,
    val avgCtPct: Double?,
    val workingDays: Int?,
    val presentDays: Int?,
    val attendancePercent: Double?,
    val actRating: String?,
    val discRating: String?,
    val condRating: String?
) {
    val hasMarks: Boolean get() = subjectEvals.isNotEmpty()
    val hasAttendance: Boolean get() = attendancePercent != null
    val hasTraits: Boolean get() = actRating != null || discRating != null || condRating != null
    val hasAnyData: Boolean get() = hasMarks || hasAttendance || hasTraits
}

object CommentGenerator {

    const val MAX_WORDS = 30

    private val WHITESPACE_REGEX = Regex("\\s+")

    // ১ম-২য় শ্রেণির মূল ৩ বিষয় (১০০ নম্বর)
    private val LOWER_PRIMARY_CORE_KEYS = setOf("BAN", "ENG", "MATH")
    // ৩য়-৫ম শ্রেণির শীর্ষ অগ্রাধিকার ৪ বিষয় ও অন্যান্য ২ মূল বিষয় (বাওবি, ধর্ম)
    private val UPPER_PRIMARY_PRIORITY_KEYS = setOf("BAN", "ENG", "MATH", "SCI")
    private val UPPER_PRIMARY_OTHER_CORE_KEYS = setOf("BGW", "REL")
    private val UPPER_PRIMARY_ALL_CORE_KEYS = UPPER_PRIMARY_PRIORITY_KEYS + UPPER_PRIMARY_OTHER_CORE_KEYS
    private val NON_SUMMATIVE_CO_KEYS = setOf("PE", "ART")

    private fun priorityKeysFor(isLowerPrimary: Boolean): Set<String> =
        if (isLowerPrimary) LOWER_PRIMARY_CORE_KEYS else UPPER_PRIMARY_PRIORITY_KEYS

    private fun allCoreKeysFor(isLowerPrimary: Boolean): Set<String> =
        if (isLowerPrimary) LOWER_PRIMARY_CORE_KEYS else UPPER_PRIMARY_ALL_CORE_KEYS

    private fun subjectPriorityRank(key: String, isLowerPrimary: Boolean): Int = when {
        key in priorityKeysFor(isLowerPrimary) -> 0
        key in NON_SUMMATIVE_CO_KEYS -> 2
        else -> 1
    }

    private fun subjectCanonicalOrder(key: String): Int = when (key) {
        "BAN" -> 0
        "ENG" -> 1
        "MATH" -> 2
        "SCI" -> 3
        "SOC" -> 4
        "BGW" -> 5
        "REL" -> 6
        "PE" -> 7
        "ART" -> 8
        else -> 9
    }

    // Gender-neutrality guard words (never emitted by generator)
    private val FORBIDDEN_GENDERED_WORDS = listOf("সে ", "তার ", "ছেলে", "মেয়ে", "ছাত্র ", "ছাত্রী ")

    fun countWords(text: String): Int {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return 0
        return trimmed.split(WHITESPACE_REGEX).count { it.isNotBlank() }
    }

    fun shortSubName(sub: Sub): String = when (sub.key) {
        "REL" -> "ধর্মশিক্ষা"
        "SOC" -> "বিজ্ঞান"
        "BGW" -> "বাওবি"
        "PE" -> "শারীরিক শিক্ষা"
        else -> sub.bn
    }

    fun ultraShortSubName(sub: Sub): String = when (sub.key) {
        "REL" -> "ধর্ম"
        "SOC" -> "বিজ্ঞান"
        "BGW" -> "বাওবি"
        "PE" -> "স্বাস্থ্য"
        else -> sub.bn
    }

    private fun toLocative(name: String): String = when (name) {
        "বাংলা" -> "বাংলায়"
        "ইংরেজি" -> "ইংরেজিতে"
        "গণিত" -> "গণিতে"
        "বিজ্ঞান" -> "বিজ্ঞানে"
        "ধর্মশিক্ষা" -> "ধর্মশিক্ষায়"
        "ধর্ম" -> "ধর্মে"
        "বাওবি" -> "বাওবি-তে"
        "শারীরিক শিক্ষা" -> "শারীরিক শিক্ষায়"
        "স্বাস্থ্য" -> "স্বাস্থ্যে"
        "শিল্পকলা" -> "শিল্পকলায়"
        "সক্রিয়তা" -> "সক্রিয়তায়"
        "শৃঙ্খলা" -> "শৃঙ্খলায়"
        "আচরণ" -> "আচরণে"
        else -> when {
            name.endsWith("া") -> "${name}য়"
            name.endsWith("ি") || name.endsWith("ী") || name.endsWith("ু") || name.endsWith("ূ") -> "${name}তে"
            else -> "${name}-এ"
        }
    }

    private fun joinNames(names: List<String>): String = when (names.size) {
        0 -> ""
        1 -> names[0]
        2 -> "${names[0]} ও ${names[1]}"
        else -> "${names.dropLast(1).joinToString(", ")} ও ${names.last()}"
    }

    private fun joinLocativeNames(names: List<String>): String = when (names.size) {
        0 -> ""
        1 -> toLocative(names[0])
        2 -> "${names[0]} ও ${toLocative(names[1])}"
        else -> "${names.dropLast(1).joinToString(", ")} ও ${toLocative(names.last())}"
    }

    private fun gradeBandOf(avgPct: Double): CommentGradeBand = when {
        avgPct >= 80.0 -> CommentGradeBand.OTI_UTTOM
        avgPct >= 60.0 -> CommentGradeBand.UTTOM
        avgPct >= 40.0 -> CommentGradeBand.SONTOSHJONOK
        else -> CommentGradeBand.SOHAYOTA_PROYOJON
    }

    fun analyze(
        student: Student,
        term: Int,
        previousTermAvg: Double? = null,
        rules: ResultEvaluationRules = ResultEvaluationRules(),
        settings: Settings? = null
    ): DetailedTermAnalysis {
        val safeTerm = term.coerceIn(1, 3)
        val allSubs = ResultRulesEngine.evaluatedSubjectsFor(student, rules, settings)
        val enteredSubs = allSubs.filter { student.hasSub(it, safeTerm) }

        val prevSubjectPctMap = if (safeTerm > 1) {
            allSubs.filter { student.hasSub(it, safeTerm - 1) }.associate { sub ->
                val pct = if (sub.max > 0) (student.total(sub, safeTerm - 1) / sub.max) * 100.0 else 0.0
                sub.key to pct
            }
        } else emptyMap()

        val subjectEvals = enteredSubs.map { sub ->
            val obtained = student.total(sub, safeTerm)
            val pct = if (sub.max > 0) (obtained / sub.max) * 100.0 else 0.0

            fun compPct(compKey: String, maxVal: Int): Double? {
                if (maxVal <= 0) return null
                val raw = student.m[mk(sub.key, safeTerm, compKey)] ?: return null
                return (raw / maxVal) * 100.0
            }

            val contMax = sub.comps.sumOf { it.max }
            val hasBreakdown = sub.comps.any { student.m.containsKey(mk(sub.key, safeTerm, it.key)) }
            val hasCont = hasBreakdown ||
                student.m.containsKey(mk(sub.key, safeTerm, "CONT")) ||
                (sub.written == 0 && student.m.containsKey(mk(sub.key, safeTerm, "TOTAL")))
            val contPct = if (hasCont && contMax > 0) {
                val contVal = if (hasBreakdown) {
                    sub.comps.sumOf { c -> student.m[mk(sub.key, safeTerm, c.key)] ?: 0.0 }
                } else {
                    student.m[mk(sub.key, safeTerm, "CONT")]
                        ?: (if (sub.written == 0) student.m[mk(sub.key, safeTerm, "TOTAL")] else null)
                        ?: 0.0
                }
                (contVal / contMax) * 100.0
            } else null

            val wrPct = if (sub.written > 0 && student.m.containsKey(mk(sub.key, safeTerm, "WR"))) {
                ((student.m[mk(sub.key, safeTerm, "WR")] ?: 0.0) / sub.written) * 100.0
            } else null

            val tbMax = sub.comps.find { it.key == "TB" }?.max ?: 0
            val actMax = sub.comps.find { it.key == "ACT" }?.max ?: 0
            val langMax = sub.comps.find { it.key == "LANG" }?.max ?: 0
            val ctMax = sub.comps.find { it.key == "CT" }?.max ?: 0

            val prevPct = prevSubjectPctMap[sub.key]
            SubjectEval(
                sub = sub,
                shortName = shortSubName(sub),
                ultraShortName = ultraShortSubName(sub),
                obtained = obtained,
                fullMarks = sub.max,
                percent = pct,
                contPercent = contPct,
                wrPercent = wrPct,
                tbPercent = compPct("TB", tbMax),
                actPercent = compPct("ACT", actMax),
                langPercent = compPct("LANG", langMax),
                ctPercent = compPct("CT", ctMax),
                prevDelta = prevPct?.let { pct - it }
            )
        }

        val averagePercent = if (subjectEvals.isNotEmpty()) {
            val totalGot = subjectEvals.sumOf { it.obtained }
            val totalMax = subjectEvals.sumOf { it.fullMarks }
            if (totalMax > 0) (totalGot / totalMax) * 100.0 else null
        } else null

        val computedPrevAvg = previousTermAvg ?: if (safeTerm > 1) {
            val prevSubs = allSubs.filter { student.hasSub(it, safeTerm - 1) }
            if (prevSubs.isNotEmpty()) {
                val pg = prevSubs.sumOf { student.total(it, safeTerm - 1) }
                val pm = prevSubs.sumOf { it.max }
                if (pm > 0) (pg / pm) * 100.0 else null
            } else null
        } else null

        val termDelta = if (averagePercent != null && computedPrevAvg != null) {
            averagePercent - computedPrevAvg
        } else null

        val gradeBand = averagePercent?.let(::gradeBandOf)

        val isLowerPrimary = syllabusTierForClass(student.cls, settings) <= 2

        // Prioritize class-specific core subjects -> secondary academic -> PE/ART
        val rankedForStrong = subjectEvals
            .filter { it.percent >= 80.0 }
            .sortedWith(
                compareBy<SubjectEval> { subjectPriorityRank(it.sub.key, isLowerPrimary) }
                    .thenByDescending { it.percent }
                    .thenBy { subjectCanonicalOrder(it.sub.key) }
            )
        val rankedForWeak = subjectEvals
            .filter { it.percent < 40.0 }
            .ifEmpty { subjectEvals.filter { it.percent < 60.0 } }
            .sortedWith(
                compareBy<SubjectEval> { subjectPriorityRank(it.sub.key, isLowerPrimary) }
                    .thenBy { it.percent }
                    .thenBy { subjectCanonicalOrder(it.sub.key) }
            )
        val borderlineSubjects = subjectEvals
            .filter { it.percent >= 40.0 && it.percent < 60.0 }
            .sortedWith(
                compareBy<SubjectEval> { subjectPriorityRank(it.sub.key, isLowerPrimary) }
                    .thenBy { it.percent }
                    .thenBy { subjectCanonicalOrder(it.sub.key) }
            )

        val allWeak = subjectEvals.isNotEmpty() && subjectEvals.all { it.percent < 40.0 }

        val days = student.x["DAYS_$safeTerm"]
            ?.let { fromBn(it).trim() }
            ?.takeIf { it.isNotEmpty() }
            ?.let { raw -> raw.toIntOrNull() ?: raw.toDoubleOrNull()?.roundToInt() }
            ?.takeIf { it > 0 }
        val present = student.x["PRES_$safeTerm"]
            ?.let { fromBn(it).trim() }
            ?.takeIf { it.isNotEmpty() }
            ?.let { raw -> raw.toIntOrNull() ?: raw.toDoubleOrNull()?.roundToInt() }
            ?.takeIf { it >= 0 }
        val attPct = if (days != null && present != null) {
            ((present.toDouble() / days.toDouble()) * 100.0).coerceIn(0.0, 100.0)
        } else null

        fun traitOf(prefix: String): String? =
            student.x["${prefix}_$safeTerm"]?.trim()?.takeIf { it in setOf("ক", "খ", "গ") }

        val contVals = subjectEvals.mapNotNull { it.contPercent }
        val wrVals = subjectEvals.mapNotNull { it.wrPercent }
        val tbVals = subjectEvals.mapNotNull { it.tbPercent }
        val langVals = subjectEvals.mapNotNull { it.langPercent }
        val ctVals = subjectEvals.mapNotNull { it.ctPercent }

        val priorityKeys = priorityKeysFor(isLowerPrimary)
        val evaluatedCoreSubs = allSubs
            .filter { it.key in priorityKeys }
            .sortedBy { subjectCanonicalOrder(it.key) }
            .ifEmpty {
                allSubs
                    .sortedWith(
                        compareBy<Sub> { subjectPriorityRank(it.key, isLowerPrimary) }
                            .thenBy { subjectCanonicalOrder(it.key) }
                    )
                    .take(4)
            }

        return DetailedTermAnalysis(
            term = safeTerm,
            isLowerPrimary = isLowerPrimary,
            evaluatedCoreSubs = evaluatedCoreSubs,
            seed = (student.roll * 31 + safeTerm * 7).coerceAtLeast(1),
            subjectEvals = subjectEvals,
            enteredCount = subjectEvals.size,
            totalSubjectsCount = allSubs.size,
            averagePercent = averagePercent,
            gradeBand = gradeBand,
            prevTermAveragePercent = computedPrevAvg,
            termDelta = termDelta,
            strongSubjects = rankedForStrong.take(2),
            weakSubjects = rankedForWeak.take(2),
            borderlineSubjects = borderlineSubjects.take(2),
            allSubjectsWeak = allWeak,
            topSubject = subjectEvals.maxByOrNull { it.percent },
            lowestSubject = subjectEvals.minByOrNull { it.percent },
            mostImprovedSubject = subjectEvals.filter { (it.prevDelta ?: 0.0) >= 6.0 }
                .maxByOrNull { it.prevDelta ?: 0.0 },
            mostDeclinedSubject = subjectEvals.filter { (it.prevDelta ?: 0.0) <= -6.0 }
                .minByOrNull { it.prevDelta ?: 0.0 },
            avgContPct = if (contVals.isNotEmpty()) contVals.average() else null,
            avgWrPct = if (wrVals.isNotEmpty()) wrVals.average() else null,
            avgTbPct = if (tbVals.isNotEmpty()) tbVals.average() else null,
            avgLangPct = if (langVals.isNotEmpty()) langVals.average() else null,
            avgCtPct = if (ctVals.isNotEmpty()) ctVals.average() else null,
            workingDays = days,
            presentDays = present,
            attendancePercent = attPct,
            actRating = traitOf("ACT"),
            discRating = traitOf("DISC"),
            condRating = traitOf("COND")
        )
    }

    /**
     * Generates the primary structured concise Bengali comment (<= 30 words),
     * independently per student and per term.
     * Returns null if there is no entered data for the term.
     */
    fun generateComment(
        student: Student,
        term: Int,
        previousTermAvg: Double? = null,
        variantOffset: Int = 0,
        rules: ResultEvaluationRules = ResultEvaluationRules(),
        settings: Settings? = null
    ): String? {
        val a = analyze(student, term, previousTermAvg, rules, settings)
        if (!a.hasAnyData) return null
        return composeFivePartComment(a, variantOffset = variantOffset)
    }

    private fun buildSubjectSummarySentence(
        a: DetailedTermAnalysis,
        useUltraShortNames: Boolean = false,
        maxBands: Int = 3
    ): String {
        if (!a.hasMarks || a.subjectEvals.isEmpty()) return ""
        val nameFn: (SubjectEval) -> String = { if (useUltraShortNames) it.ultraShortName else it.shortName }

        // Check if all entered subjects fall in the exact same band
        val allBands = a.subjectEvals.map { gradeBandOf(it.percent) }.distinct()
        if (allBands.size == 1 && a.subjectEvals.size >= 3) {
            return when (allBands.first()) {
                CommentGradeBand.OTI_UTTOM -> "সকল বিষয়ে অতি উত্তম করেছে।"
                CommentGradeBand.UTTOM -> "সকল বিষয়ে উত্তম করেছে।"
                CommentGradeBand.SONTOSHJONOK -> "সকল বিষয়ে সন্তোষজনক করেছে।"
                CommentGradeBand.SOHAYOTA_PROYOJON -> "সকল বিষয়ে সহায়তা প্রয়োজন।"
            }
        }

        val priorityKeys = priorityKeysFor(a.isLowerPrimary)
        val allCoreKeys = allCoreKeysFor(a.isLowerPrimary)
        val coreEntered = a.subjectEvals
            .filter { it.sub.key in allCoreKeys }
            .sortedBy { subjectCanonicalOrder(it.sub.key) }

        // Classes 3-5: if all entered core subjects (>= 4 of 6) share one band and no non-core is critical
        if (!a.isLowerPrimary && coreEntered.size >= 4) {
            val coreBands = coreEntered.map { gradeBandOf(it.percent) }.distinct()
            val hasCriticalNonCore = a.subjectEvals.any { it.sub.key !in allCoreKeys && it.percent < 40.0 }
            if (coreBands.size == 1 && !hasCriticalNonCore) {
                return when (coreBands.first()) {
                    CommentGradeBand.OTI_UTTOM -> "সকল মূল বিষয়ে অতি উত্তম করেছে।"
                    CommentGradeBand.UTTOM -> "সকল মূল বিষয়ে উত্তম করেছে।"
                    CommentGradeBand.SONTOSHJONOK -> "সকল মূল বিষয়ে সন্তোষজনক করেছে।"
                    CommentGradeBand.SOHAYOTA_PROYOJON -> "সকল মূল বিষয়ে সহায়তা প্রয়োজন।"
                }
            }
        }

        // Option A:
        // - Classes 1-2: focus on BAN, ENG, MATH (plus any 50-mark subject if critical <40%)
        // - Classes 3-5: prioritize BAN, ENG, MATH, SCI + include BGW/REL exceptions (<40%, standout dip, or standout strength)
        val priorityEntered = a.subjectEvals
            .filter { it.sub.key in priorityKeys }
            .sortedBy { subjectCanonicalOrder(it.sub.key) }

        val otherAcademic = a.subjectEvals
            .filter { it.sub.key !in priorityKeys && it.sub.key !in NON_SUMMATIVE_CO_KEYS }
            .sortedBy { subjectCanonicalOrder(it.sub.key) }

        val criticalOtherAcademic = otherAcademic
            .filter { it.percent < 40.0 }
            .sortedBy { it.percent }

        val exceptionSubjects: List<SubjectEval> = when {
            a.isLowerPrimary -> {
                val secondaryCritical = a.subjectEvals
                    .filter { it.sub.key !in priorityKeys && it.percent < 40.0 }
                    .sortedWith(compareBy<SubjectEval> { subjectPriorityRank(it.sub.key, true) }.thenBy { it.percent })
                if (priorityEntered.none { it.percent < 40.0 }) secondaryCritical.take(1) else emptyList()
            }
            else -> {
                if (criticalOtherAcademic.isNotEmpty()) {
                    // Always include BGW / REL when <40% (সহায়তা প্রয়োজন)
                    criticalOtherAcademic
                } else {
                    val prioAvg = if (priorityEntered.isNotEmpty()) priorityEntered.map { it.percent }.average() else 0.0
                    val standoutDip = otherAcademic
                        .filter {
                            (it.percent < 60.0 && priorityEntered.none { p -> p.percent < 60.0 }) ||
                                (priorityEntered.isNotEmpty() && prioAvg - it.percent >= 15.0)
                        }
                        .minByOrNull { it.percent }
                    val standoutHigh = if (priorityEntered.none { it.percent >= 80.0 }) {
                        otherAcademic.filter { it.percent >= 80.0 }.maxByOrNull { it.percent }
                    } else null
                    val coCritical = if (coreEntered.none { it.percent < 40.0 }) {
                        a.subjectEvals.filter { it.sub.key in NON_SUMMATIVE_CO_KEYS && it.percent < 40.0 }.minByOrNull { it.percent }
                    } else null
                    listOfNotNull(standoutDip ?: standoutHigh ?: coCritical).take(1)
                }
            }
        }

        val focusSubs = when {
            priorityEntered.isNotEmpty() -> (priorityEntered + exceptionSubjects).distinctBy { it.sub.key }
            else -> {
                a.subjectEvals
                    .sortedWith(
                        compareBy<SubjectEval> { subjectPriorityRank(it.sub.key, a.isLowerPrimary) }
                            .thenBy { subjectCanonicalOrder(it.sub.key) }
                    )
                    .take(4)
            }
        }

        val byBand = focusSubs.groupBy { gradeBandOf(it.percent) }
        val nonEmptyBands = byBand.keys
        if (nonEmptyBands.isEmpty()) return ""

        // Order of importance when trimming to maxBands:
        // 1) সহায়তা প্রয়োজন (<40) 2) অতি উত্তম (80+) 3) সন্তোষজনক (40-59) 4) উত্তম (60-79)
        val importanceOrder = listOf(
            CommentGradeBand.SOHAYOTA_PROYOJON,
            CommentGradeBand.OTI_UTTOM,
            CommentGradeBand.SONTOSHJONOK,
            CommentGradeBand.UTTOM
        )
        val selectedBands = importanceOrder.filter { it in nonEmptyBands }.take(maxBands)

        // Present selected bands from highest performance to needs-support for natural Bengali reading
        val displayOrder = listOf(
            CommentGradeBand.OTI_UTTOM,
            CommentGradeBand.UTTOM,
            CommentGradeBand.SONTOSHJONOK,
            CommentGradeBand.SOHAYOTA_PROYOJON
        ).filter { it in selectedBands }

        val clauses = displayOrder.mapIndexed { idx, band ->
            val subs = byBand[band].orEmpty().sortedBy { subjectCanonicalOrder(it.sub.key) }
            val subNames = subs.map(nameFn)
            val locativeStr = joinLocativeNames(subNames)
            val isSingleBand = displayOrder.size == 1
            val isLast = idx == displayOrder.lastIndex
            when (band) {
                CommentGradeBand.OTI_UTTOM -> {
                    if (isSingleBand || isLast) "$locativeStr অতি উত্তম করেছে" else "$locativeStr অতি উত্তম"
                }
                CommentGradeBand.UTTOM -> {
                    if (isSingleBand || isLast) "$locativeStr উত্তম করেছে" else "$locativeStr উত্তম"
                }
                CommentGradeBand.SONTOSHJONOK -> {
                    if (isSingleBand) "$locativeStr সন্তোষজনক করেছে" else "$locativeStr সন্তোষজনক"
                }
                CommentGradeBand.SOHAYOTA_PROYOJON -> "$locativeStr সহায়তা প্রয়োজন"
            }
        }

        val joined = when (clauses.size) {
            0 -> ""
            1 -> clauses[0]
            2 -> "${clauses[0]} এবং ${clauses[1]}"
            else -> "${clauses.dropLast(1).joinToString(", ")} এবং ${clauses.last()}"
        }
        return if (joined.isNotBlank()) "$joined।" else ""
    }

    private fun buildAttendanceSentence(attPct: Double?): String {
        val att = attPct ?: return ""
        return when {
            att >= 85.0 -> "উপস্থিতি নিয়মিত।"
            att >= 80.0 -> "উপস্থিতি সতর্কতামূলক।"
            att >= 70.0 -> "উপস্থিতি ঝুঁকিপূর্ণ।"
            else -> "উপস্থিতি বিপজ্জনক স্তরে।"
        }
    }

    private fun buildTraitSentence(
        a: DetailedTermAnalysis,
        preferAverage: Boolean = false,
        compact: Boolean = false
    ): String {
        if (!a.hasTraits) return ""
        val traitPairs = listOfNotNull(
            a.actRating?.let { "সক্রিয়তা" to it },
            a.discRating?.let { "শৃঙ্খলা" to it },
            a.condRating?.let { "আচরণ" to it }
        )
        if (traitPairs.isEmpty()) return ""

        val goodNames = traitPairs.filter { it.second == "ক" }.map { it.first }
        val satNames = traitPairs.filter { it.second == "খ" }.map { it.first }
        val weakNames = traitPairs.filter { it.second == "গ" }.map { it.first }

        if (preferAverage) {
            val scores = traitPairs.map {
                when (it.second) {
                    "ক" -> 3.0
                    "খ" -> 2.0
                    else -> 1.0
                }
            }
            val avg = scores.average()
            return when {
                weakNames.size == traitPairs.size || avg < 1.7 -> "গুণাবলিতে উন্নতি প্রয়োজন।"
                avg >= 2.5 -> "গুণাবলি উত্তম।"
                else -> "গুণাবলি সন্তোষজনক।"
            }
        }

        // Highlight both good/satisfactory and weak traits concisely
        return when {
            weakNames.size == traitPairs.size -> "গুণাবলিতে উন্নতি প্রয়োজন।"
            weakNames.isNotEmpty() && goodNames.isNotEmpty() && !compact ->
                "${joinNames(goodNames)} উত্তম, তবে ${joinLocativeNames(weakNames)} উন্নতি প্রয়োজন।"
            weakNames.isNotEmpty() && satNames.isNotEmpty() && !compact ->
                "${joinNames(satNames)} সন্তোষজনক, তবে ${joinLocativeNames(weakNames)} উন্নতি প্রয়োজন।"
            weakNames.isNotEmpty() ->
                "${joinLocativeNames(weakNames)} উন্নতি প্রয়োজন।"
            goodNames.size == traitPairs.size -> "গুণাবলি উত্তম।"
            satNames.size == traitPairs.size -> "গুণাবলি সন্তোষজনক।"
            goodNames.isNotEmpty() && satNames.isNotEmpty() ->
                if (compact) {
                    if (goodNames.size >= satNames.size) "গুণাবলি উত্তম।" else "গুণাবলি সন্তোষজনক।"
                } else {
                    "${joinNames(goodNames)} উত্তম এবং ${joinNames(satNames)} সন্তোষজনক।"
                }
            goodNames.isNotEmpty() -> "গুণাবলি উত্তম।"
            else -> "গুণাবলি সন্তোষজনক।"
        }
    }

    private fun composeFivePartComment(
        a: DetailedTermAnalysis,
        variantOffset: Int = 0,
        useUltraShortNames: Boolean = false
    ): String {
        val preferAverageTraits = variantOffset == 1
        val compactMode = variantOffset == 2

        val subjectPart = buildSubjectSummarySentence(
            a = a,
            useUltraShortNames = useUltraShortNames,
            maxBands = if (compactMode) 2 else 3
        )
        val traitPart = buildTraitSentence(
            a = a,
            preferAverage = preferAverageTraits,
            compact = compactMode
        )
        val attPart = buildAttendanceSentence(a.attendancePercent)

        val parts = listOfNotNull(
            subjectPart.takeIf { it.isNotBlank() },
            traitPart.takeIf { it.isNotBlank() },
            attPart.takeIf { it.isNotBlank() }
        )
        if (parts.isEmpty()) return ""

        val joined = parts.joinToString(" ").trim()
        if (countWords(joined) <= MAX_WORDS) return joined

        // Fallback 1: compact traits + ultra-short subject names
        val compactSubjects = buildSubjectSummarySentence(a, useUltraShortNames = true, maxBands = 2)
        val compactTraits = buildTraitSentence(a, preferAverage = preferAverageTraits, compact = true)
        val compactParts = listOfNotNull(
            compactSubjects.takeIf { it.isNotBlank() },
            compactTraits.takeIf { it.isNotBlank() },
            attPart.takeIf { it.isNotBlank() }
        ).joinToString(" ").trim()
        if (countWords(compactParts) <= MAX_WORDS) return compactParts

        // Fallback 2: averaged traits label to preserve every dimension within 30 words
        val avgTraits = buildTraitSentence(a, preferAverage = true, compact = true)
        val minimalParts = listOfNotNull(
            compactSubjects.takeIf { it.isNotBlank() },
            avgTraits.takeIf { it.isNotBlank() },
            attPart.takeIf { it.isNotBlank() }
        ).joinToString(" ").trim()
        return clampToMaxWords(minimalParts)
    }

    private fun clampToMaxWords(text: String): String {
        if (countWords(text) <= MAX_WORDS) return text.trim()
        // Drop whole sentences from the middle before touching overall or guidance if still over 30
        val sentences = text.split(Regex("(?<=।)\\s+")).filter { it.isNotBlank() }.toMutableList()
        while (sentences.size > 2 && countWords(sentences.joinToString(" ")) > MAX_WORDS) {
            sentences.removeAt(sentences.size - 2)
        }
        val joined = sentences.joinToString(" ").trim()
        if (countWords(joined) <= MAX_WORDS) return joined
        val words = joined.split(WHITESPACE_REGEX).filter { it.isNotBlank() }
        return words.take(MAX_WORDS).joinToString(" ").trimEnd(',', ';') + if (!words.take(MAX_WORDS).last().endsWith("।")) "।" else ""
    }

    /**
     * Generates a rich, multi-angle library of concise (<= 30 words), teacher-crafted Bengali
     * alternatives reflecting granular subject marks, continuous vs written components,
     * attendance rate, trait breakdown, and term progression.
     */
    fun generateDetailedAlternatives(
        student: Student,
        term: Int,
        previousTermAvg: Double? = null,
        rules: ResultEvaluationRules = ResultEvaluationRules(),
        settings: Settings? = null
    ): List<GeneratedCommentOption> {
        val a = analyze(student, term, previousTermAvg, rules, settings)
        val out = mutableListOf<GeneratedCommentOption>()

        fun addOpt(
            id: String,
            rawText: String,
            cat: CommentCategory,
            tone: String,
            score: Int
        ) {
            val clean = clampToMaxWords(rawText.replace(Regex("\\s+"), " ").trim())
            if (clean.isBlank()) return
            if (FORBIDDEN_GENDERED_WORDS.any { clean.contains(it) }) return
            val wc = countWords(clean)
            if (wc == 0 || wc > MAX_WORDS) return
            out += GeneratedCommentOption(
                id = id,
                text = clean,
                category = cat,
                toneLabel = tone,
                matchScore = score.coerceIn(25, 99),
                wordCount = wc
            )
        }

        val termTitle = when (a.term) {
            1 -> "১ম প্রান্তিক"
            2 -> "২য় প্রান্তিক"
            else -> "চূড়ান্ত মূল্যায়ন"
        }

        // ------------------------------------------------------------------
        // 1. COMBINED SYNTHESES (Subject-wise + Good/Weak or Avg Traits + 4-tier Attendance)
        // ------------------------------------------------------------------
        if (a.hasAnyData) {
            (0..2).forEach { v ->
                val text = composeFivePartComment(a, variantOffset = v)
                addOpt(
                    id = "gen_comb_var_$v",
                    rawText = text,
                    cat = CommentCategory.COMBINED,
                    tone = when (v) {
                        0 -> "সেরা অটো বিশ্লেষণ"
                        1 -> "গড় গুণাবলিসহ সমন্বিত"
                        else -> "সমন্বিত (সংক্ষিপ্ত)"
                    },
                    score = 98 - v * 2
                )
            }
        }

        // Term-3 / Annual promotion phrasing
        if (a.term == 3 && a.hasMarks) {
            when (a.gradeBand) {
                CommentGradeBand.OTI_UTTOM -> addOpt(
                    "gen_t3_exc",
                    "চূড়ান্ত মূল্যায়নে অসাধারণ কৃতিত্ব অর্জন করেছে। পরবর্তী শ্রেণিতে উত্তীর্ণ হওয়ায় অভিনন্দন; সাফল্যের ধারা অব্যাহত থাকুক।",
                    CommentCategory.COMBINED, "চূড়ান্ত উত্তীর্ণ", 95
                )
                CommentGradeBand.UTTOM -> addOpt(
                    "gen_t3_good",
                    "চূড়ান্ত মূল্যায়নে উত্তম ফলাফল ও প্রশংসনীয় আচরণ দেখিয়েছে। পরবর্তী শ্রেণিতে আরও ভালো ফলাফলের শুভকামনা।",
                    CommentCategory.COMBINED, "চূড়ান্ত উত্তীর্ণ", 93
                )
                CommentGradeBand.SONTOSHJONOK -> addOpt(
                    "gen_t3_avg",
                    "চূড়ান্ত মূল্যায়নে সন্তোষজনক ফলাফল হয়েছে। পরবর্তী শ্রেণির শুরু থেকেই নিয়মিত অনুশীলনে মনোযোগী হতে হবে।",
                    CommentCategory.COMBINED, "চূড়ান্ত অগ্রগতি", 90
                )
                CommentGradeBand.SOHAYOTA_PROYOJON -> addOpt(
                    "gen_t3_supp",
                    "চূড়ান্ত ফলাফল কাঙ্ক্ষিত নয়। আগামী শিক্ষাবর্ষের শুরু থেকে নিয়মিত উপস্থিতি ও নিবিড় চর্চায় অভিভাবকের সহযোগিতা কাম্য।",
                    CommentCategory.COMBINED, "চূড়ান্ত পরামর্শ", 91
                )
                null -> {}
            }
        }

        // ------------------------------------------------------------------
        // 2. GRANULAR SUBJECT-BY-SUBJECT & COMPONENT ANALYSIS (বিষয় খুঁটিনাটি)
        // ------------------------------------------------------------------
        val orderedSubs = a.subjectEvals.sortedWith(
            compareBy<SubjectEval> { subjectPriorityRank(it.sub.key, a.isLowerPrimary) }
                .thenByDescending { it.percent < 50.0 }
                .thenByDescending { it.percent }
        )

        val activeCoreKeys = allCoreKeysFor(a.isLowerPrimary)
        orderedSubs.forEach { se ->
            val name = se.shortName
            val locName = toLocative(name)
            val pRound = se.percent.roundToInt()
            val coreBoost = if (se.sub.key in activeCoreKeys) 6 else 0
            // Subject-specific concise tier lines (80-100 অতি উত্তম, 60-79 উত্তম, 40-59 সন্তোষজনক, <40 সহায়তা প্রয়োজন)
            when {
                se.percent >= 80.0 -> {
                    addOpt(
                        "gen_sub_top_${se.sub.key}",
                        "$locName অতি উত্তম করেছে (${bn(pRound.toString())}%); এই ধারাবাহিকতা ধরে রাখতে হবে।",
                        CommentCategory.SUBJECT_ANALYSIS,
                        "$name · অতি উত্তম",
                        (if (se == a.topSubject) 92 else 86) + coreBoost
                    )
                }
                se.percent >= 60.0 -> {
                    val growthHint = subjectActionPhrase(se)
                    addOpt(
                        "gen_sub_mid_${se.sub.key}",
                        "$locName উত্তম করেছে (${bn(pRound.toString())}%); $growthHint চর্চা বাড়ালে অতি উত্তম হবে।",
                        CommentCategory.SUBJECT_ANALYSIS,
                        "$name · উত্তম",
                        83 + coreBoost
                    )
                }
                se.percent >= 40.0 -> {
                    val nudge = subjectActionPhrase(se)
                    addOpt(
                        "gen_sub_border_${se.sub.key}",
                        "$locName সন্তোষজনক করেছে (${bn(pRound.toString())}%); $nudge অনুশীলন বাড়ালে আরও ভালো করবে।",
                        CommentCategory.SUBJECT_ANALYSIS,
                        "$name · সন্তোষজনক",
                        86 + coreBoost
                    )
                }
                else -> {
                    val weakAction = subjectActionPhrase(se)
                    addOpt(
                        "gen_sub_pass_risk_${se.sub.key}",
                        "$locName সহায়তা প্রয়োজন (${bn(pRound.toString())}%); $weakAction নিবিড় চর্চা জরুরি।",
                        CommentCategory.SUBJECT_ANALYSIS,
                        "$name · সহায়তা প্রয়োজন",
                        92 + coreBoost
                    )
                }
            }

            // Per-subject Written vs Continuous comparison
            val contP = se.contPercent
            val wrP = se.wrPercent
            if (contP != null && wrP != null) {
                when {
                    contP - wrP >= 15.0 -> addOpt(
                        "gen_sub_cont_gt_wr_${se.sub.key}",
                        "$name-এর শ্রেণিকাজ ও ধারাবাহিকে ভালো করলেও লিখিত অংশে নম্বর কমেছে; প্রশ্নোত্তর লেখার চর্চা বাড়াতে হবে।",
                        CommentCategory.SUBJECT_ANALYSIS,
                        "$name: ধারাবাহিক বনাম লিখিত",
                        87
                    )
                    wrP - contP >= 15.0 -> addOpt(
                        "gen_sub_wr_gt_cont_${se.sub.key}",
                        "$name-এর লিখিত অংশে ভালো করেছে, তবে ক্লাস টেস্ট ও ধারাবাহিক শ্রেণিকাজে আরও সক্রিয় হতে হবে।",
                        CommentCategory.SUBJECT_ANALYSIS,
                        "$name: শ্রেণিকাজ তাগিদ",
                        86
                    )
                }
            }

            // Per-subject term-over-term delta
            val delta = se.prevDelta
            if (delta != null) {
                when {
                    delta >= 8.0 -> addOpt(
                        "gen_sub_imp_${se.sub.key}",
                        "পূর্বের চেয়ে $name বিষয়ে উল্লেখযোগ্য উন্নতি করেছে। এই পরিশ্রম ও আগ্রহ ধরে রাখতে হবে।",
                        CommentCategory.SUBJECT_ANALYSIS,
                        "$name অগ্রগতি (+${bn(delta.roundToInt().toString())}%)",
                        89
                    )
                    delta <= -8.0 -> addOpt(
                        "gen_sub_dec_${se.sub.key}",
                        "গত প্রান্তিকের চেয়ে $name বিষয়ে নম্বর কিছুটা কমেছে। বাড়িতে নিয়মিত অনুশীলনে ফিরে আসা প্রয়োজন।",
                        CommentCategory.SUBJECT_ANALYSIS,
                        "$name সতর্কতা (-${bn(abs(delta).roundToInt().toString())}%)",
                        88
                    )
                }
            }
        }

        // Cross-subject component insights (CT, LANG, TB, Cont vs Wr overall)
        val avgCont = a.avgContPct
        val avgWr = a.avgWrPct
        if (avgCont != null && avgWr != null) {
            when {
                avgCont - avgWr >= 12.0 -> addOpt(
                    "gen_comp_cont_gt_wr",
                    "শ্রেণিকাজে অংশগ্রহণ ভালো হলেও সামষ্টিক লিখিত পরীক্ষায় প্রত্যাশিত নম্বর আসেনি। সময় ধরে লেখার অনুশীলন বাড়াতে হবে।",
                    CommentCategory.SUBJECT_ANALYSIS, "লিখিত চর্চা", 88
                )
                avgWr - avgCont >= 12.0 -> addOpt(
                    "gen_comp_wr_gt_cont",
                    "লিখিত মূল্যায়নে দক্ষতা ভালো, তবে প্রতিদিনের শ্রেণিকাজ ও ধারাবাহিক মূল্যায়নে আরও মনোযোগী হওয়া প্রয়োজন।",
                    CommentCategory.SUBJECT_ANALYSIS, "ধারাবাহিক মনোযোগ", 87
                )
                avgCont >= 80.0 && avgWr >= 80.0 -> addOpt(
                    "gen_comp_both_high",
                    "ধারাবাহিক শ্রেণিকাজ ও লিখিত পরীক্ষা—উভয় ক্ষেত্রের ভারসাম্যপূর্ণ প্রস্তুতি অত্যন্ত প্রশংসনীয়। এই ধারা বজায় থাকুক।",
                    CommentCategory.SUBJECT_ANALYSIS, "সুষম প্রস্তুতি", 88
                )
            }
        }

        if (a.avgLangPct != null && a.avgLangPct < 60.0) {
            addOpt(
                "gen_comp_lang_low",
                "ভাষাদক্ষতা ও পাঠ্যবইয়ের মূলভাব অনুধাবনে বাড়তি চর্চা প্রয়োজন। প্রতিদিন উচ্চৈঃস্বরে পাঠ ও শব্দার্থ অনুশীলন করতে হবে।",
                CommentCategory.SUBJECT_ANALYSIS, "ভাষা ও পঠনদক্ষতা", 87
            )
        }
        if (a.avgCtPct != null && a.avgCtPct < 60.0) {
            addOpt(
                "gen_comp_ct_low",
                "ক্লাস টেস্টের প্রস্তুতি দুর্বল ছিল। শ্রেণির পড়া নিয়মিত আয়ত্ত করে সাপ্তাহিক প্রস্তুতি জোরদার করতে হবে।",
                CommentCategory.SUBJECT_ANALYSIS, "ক্লাস টেস্ট প্রস্তুতি", 86
            )
        }
        if (a.avgTbPct != null && a.avgTbPct < 60.0) {
            addOpt(
                "gen_comp_tb_low",
                "পাঠ্যপুস্তক ও ওয়ার্কশিটের কাজগুলো নিয়মিত শেষ করার অভ্যাস গড়তে হবে। বাড়ির কাজে যত্নশীল হওয়া জরুরি।",
                CommentCategory.SUBJECT_ANALYSIS, "পাঠ্যবই ও অনুশীলন", 85
            )
        }

        // Strong vs Weak Subject Gap Analysis
        val topSub = a.topSubject
        val lowSub = a.lowestSubject
        if (topSub != null && lowSub != null && topSub.sub.key != lowSub.sub.key) {
            if (topSub.percent - lowSub.percent >= 22.0) {
                addOpt(
                    "gen_sub_gap",
                    "${topSub.shortName}-এ চমৎকার দখল থাকলেও ${lowSub.shortName} বিষয়ে তুলনামূলকভাবে পিছিয়ে আছে। উভয় বিষয়ে ভারসাম্য আনা প্রয়োজন।",
                    CommentCategory.SUBJECT_ANALYSIS, "বিষয়গত ভারসাম্য", 88
                )
            } else if (a.gradeBand in setOf(CommentGradeBand.OTI_UTTOM, CommentGradeBand.UTTOM)) {
                val balancedLead = a.subjectEvals
                    .sortedWith(
                        compareBy<SubjectEval> { subjectPriorityRank(it.sub.key, a.isLowerPrimary) }
                            .thenBy { subjectCanonicalOrder(it.sub.key) }
                    )
                    .take(2)
                    .map { it.shortName }
                val leadText = if (balancedLead.isNotEmpty()) "${joinNames(balancedLead)}সহ " else ""
                addOpt(
                    "gen_sub_balanced",
                    "${leadText}সকল বিষয়েই সুষম ও ধারাবাহিক দক্ষতা রয়েছে। সামগ্রিক প্রস্তুতি সন্তোষজনক ও আশাব্যঞ্জক।",
                    CommentCategory.SUBJECT_ANALYSIS, "সকল বিষয়ে ভারসাম্য", 84
                )
            }
        }

        // Class-specific & settings-evaluated core subjects diagnostics:
        val priorityKeys = priorityKeysFor(a.isLowerPrimary)
        val coreSubjectNames = a.evaluatedCoreSubs.map { shortSubName(it) }
        val coreSubjectLocative = if (coreSubjectNames.isNotEmpty()) {
            joinLocativeNames(coreSubjectNames)
        } else {
            "মূল বিষয়ে"
        }
        val coreGroupLabel = "মূল ${bn(coreSubjectNames.size.coerceAtLeast(1).toString())} বিষয়"
        val coreComboTone = if (coreSubjectNames.isNotEmpty()) {
            coreSubjectNames.joinToString("-")
        } else {
            "মূল বিষয় সমন্বয়"
        }

        val priorityEvals = a.subjectEvals.filter { it.sub.key in priorityKeys }
        val nonPriorityEvals = a.subjectEvals.filter { it.sub.key !in priorityKeys }
        if (priorityEvals.isNotEmpty()) {
            val strongCore = priorityEvals.filter { it.percent >= 80.0 }.map { it.shortName }
            val supportCore = priorityEvals.filter { it.percent < 40.0 }.sortedBy { it.percent }.map { it.shortName }
            val satCore = priorityEvals.filter { it.percent in 40.0..59.9 }.sortedBy { it.percent }.map { it.shortName }
            when {
                priorityEvals.size >= 2 && strongCore.size == priorityEvals.size -> addOpt(
                    "gen_core3_all_strong",
                    "${joinLocativeNames(strongCore)} অতি উত্তম করেছে। মৌলিক পঠন, লিখন ও যুক্তিতে দৃঢ় ভিত্তি তৈরি হয়েছে।",
                    CommentCategory.SUBJECT_ANALYSIS, "$coreGroupLabel (অতি উত্তম)", 94
                )
                strongCore.isNotEmpty() && supportCore.isNotEmpty() -> addOpt(
                    "gen_core3_mixed",
                    "${joinLocativeNames(strongCore)} অতি উত্তম করেছে, তবে ${joinLocativeNames(supportCore)} নিবিড় সহায়তা প্রয়োজন।",
                    CommentCategory.SUBJECT_ANALYSIS, "মূল বিষয় সমন্বয়", 93
                )
                supportCore.isNotEmpty() -> addOpt(
                    "gen_core3_needs_focus",
                    "মূল বিষয় ${joinLocativeNames(supportCore)} সহায়তা প্রয়োজন; প্রতিদিন মৌলিক চর্চা ও তদারকি আবশ্যক।",
                    CommentCategory.SUBJECT_ANALYSIS, "মূল বিষয়ে গুরুত্ব", 93
                )
                satCore.isNotEmpty() -> addOpt(
                    "gen_core3_sat",
                    "${joinLocativeNames(satCore)} সন্তোষজনক করেছে; নিয়মিত অনুশীলন করলে আরও ভালো করবে।",
                    CommentCategory.SUBJECT_ANALYSIS, "মূল বিষয় সন্তোষজনক", 90
                )
            }
            if (nonPriorityEvals.isNotEmpty() && priorityEvals.map { it.percent }.average() + 10.0 <= nonPriorityEvals.map { it.percent }.average()) {
                val prioLoc = joinLocativeNames(priorityEvals.sortedBy { subjectCanonicalOrder(it.sub.key) }.map { it.shortName })
                addOpt(
                    "gen_core_vs_noncore",
                    "অন্যান্য বিষয়ে ভালো করলেও $prioLoc বাড়তি সময় দেওয়া জরুরি।",
                    CommentCategory.SUBJECT_ANALYSIS, "মূল বনাম অন্যান্য বিষয়", 91
                )
            }
        }

        // Paired core skills observations (only when marks exist for evaluated subjects)
        if (a.hasMarks && coreSubjectNames.isNotEmpty()) {
            addOpt(
                "gen_sub_ban_eng_math_combo",
                when (a.gradeBand) {
                    CommentGradeBand.OTI_UTTOM -> "$coreSubjectLocative মৌলিক দক্ষতা অতি উত্তম। সৃজনশীল চর্চায় আরও এগিয়ে যাবে।"
                    CommentGradeBand.UTTOM -> "$coreSubjectLocative উত্তম ভিত্তি তৈরি হয়েছে। নিয়মিত চর্চায় অতি উত্তম হবে।"
                    CommentGradeBand.SONTOSHJONOK -> "$coreSubjectLocative সন্তোষজনক; প্রতিদিন সহজ অনুশীলনে আরও উন্নতি করবে।"
                    else -> "$coreSubjectLocative সহায়তা প্রয়োজন। অভিভাবক ও শিক্ষকের যৌথ তদারকি কাম্য।"
                },
                CommentCategory.SUBJECT_ANALYSIS, coreComboTone, 88
            )
        }

        // ------------------------------------------------------------------
        // 3. ACADEMIC & PROGRESS (ফলাফল ও প্রগতি)
        // ------------------------------------------------------------------
        if (a.hasMarks && a.averagePercent != null) {
            val pctBn = bn(a.averagePercent.roundToInt().toString())
            when (a.gradeBand) {
                CommentGradeBand.OTI_UTTOM -> {
                    addOpt("gen_acad_exc_1", "$termTitle-এ প্রায় $pctBn% নম্বরসহ অসাধারণ মেধা ও পরিশ্রমের স্বাক্ষর রেখেছে। এই ধারা বজায় থাকুক।", CommentCategory.ACADEMIC, "অতি উত্তম", 90)
                    addOpt("gen_acad_exc_2", "পাঠ্যবিষয় অনুধাবন ও প্রকাশক্ষমতা খুবই উঁচু মানের। সৃজনশীল চর্চা অব্যাহত রাখলে আরও উজ্জ্বল সাফল্য পাবে।", CommentCategory.ACADEMIC, "উৎকর্ষ মূল্যায়ন", 86)
                }
                CommentGradeBand.UTTOM -> {
                    addOpt("gen_acad_good_1", "$termTitle-এ $pctBn% নম্বর পেয়ে ভালো ফলাফল করেছে। আরেকটু গভীর মনোযোগে অতি উত্তম মানে পৌঁছাবে।", CommentCategory.ACADEMIC, "উত্তম মান", 89)
                    addOpt("gen_acad_good_2", "মূল পাঠ্যবিষয়গুলোতে ভালো দখল রয়েছে। নিয়মিত রিভিশন ও পরিচ্ছন্ন লেখার চর্চা আরও এগিয়ে নেবে।", CommentCategory.ACADEMIC, "গঠনমূলক", 85)
                }
                CommentGradeBand.SONTOSHJONOK -> {
                    addOpt("gen_acad_avg_1", "$termTitle-এ ফলাফল সন্তোষজনক ($pctBn%)। প্রতিদিন নির্দিষ্ট রুটিনে পড়াশোনা করলে পরের প্রান্তিকে অনেক ভালো করবে।", CommentCategory.ACADEMIC, "উন্নতির সুযোগ", 88)
                    addOpt("gen_acad_avg_2", "যোগ্যতা অনুযায়ী আরও ভালো করার সামর্থ্য রয়েছে। শ্রেণির পড়া নিয়মিত বাসায় চর্চা করা প্রয়োজন।", CommentCategory.ACADEMIC, "অনুশীলন তাগিদ", 84)
                }
                CommentGradeBand.SOHAYOTA_PROYOJON -> {
                    addOpt("gen_acad_supp_1", "$termTitle-এ প্রাপ্ত ফলাফল ($pctBn%) আশানুরূপ নয়। মৌলিক বিষয়গুলোতে নিয়মিত সহায়তা ও বাড়ির তদারকি একান্ত প্রয়োজন।", CommentCategory.ACADEMIC, "বিশেষ যত্ন", 90)
                    addOpt("gen_acad_supp_2", "পাঠ্যবিষয়ে দুর্বলতা কাটিয়ে উঠতে সহজ পাঠ-অনুশীলন ও প্রতিদিন নিয়মিত সময় দেওয়া আবশ্যক।", CommentCategory.ACADEMIC, "ধাপে ধাপে উন্নয়ন", 86)
                }
                null -> {}
            }
        }

        val overallDelta = a.termDelta
        if (overallDelta != null) {
            when {
                overallDelta >= 5.0 -> addOpt(
                    "gen_prog_up",
                    "$termTitle-এ পূর্বের প্রান্তিকের চেয়ে ${bn(overallDelta.roundToInt().toString())}% নম্বর বেড়েছে। এই প্রশংসনীয় অগ্রগতি ধরে রাখতে হবে।",
                    CommentCategory.ACADEMIC, "উল্লেখযোগ্য উন্নতি", 94
                )
                overallDelta <= -5.0 -> addOpt(
                    "gen_prog_down",
                    "পূর্বের তুলনায় এবার গড় নম্বর কিছুটা কমেছে। অমনোযোগিতা দূর করে নিয়মিত অনুশীলনে মনোযোগী হতে হবে।",
                    CommentCategory.ACADEMIC, "ফলাফল হ্রাস সতর্কতা", 91
                )
            }
        }

        // ------------------------------------------------------------------
        // 4. ATTENDANCE (৮৫%+ নিয়মিত, ৮০-৮৪% সতর্কতামূলক, ৭০-৭৯% ঝুঁকিপূর্ণ, <৭০% বিপজ্জনক স্তর)
        // ------------------------------------------------------------------
        a.attendancePercent?.let { att ->
            val attBn = bn(att.roundToInt().toString())
            val absent = ((a.workingDays ?: 0) - (a.presentDays ?: 0)).coerceAtLeast(0)
            when {
                att >= 85.0 -> {
                    addOpt("gen_att_reg_1", "উপস্থিতি নিয়মিত ($attBn%)। শ্রেণি-কার্যক্রমে নিয়মিত অংশগ্রহণ প্রশংসনীয়।", CommentCategory.ATTENDANCE, "নিয়মিত (৮৫%+)", 92)
                    addOpt("gen_att_reg_2", "বিদ্যালয়ে নিয়মিত ও সময়মতো উপস্থিত ছিল; এই ধারা অব্যাহত থাকুক।", CommentCategory.ATTENDANCE, "সময়ানুবর্তিতা", 86)
                }
                att >= 80.0 -> {
                    addOpt("gen_att_caution_1", "উপস্থিতি সতর্কতামূলক ($attBn%, অনুপস্থিত ${bn(absent.toString())} দিন); নিয়মিত উপস্থিত থাকলে আরও ভালো করবে।", CommentCategory.ATTENDANCE, "সতর্কতামূলক (৮০-৮৪%)", 92)
                    addOpt("gen_att_caution_2", "উপস্থিতি ৮৫%-এর নিচে; শ্রেণিতে নিয়মিত উপস্থিত থাকা জরুরি।", CommentCategory.ATTENDANCE, "৮৫% মানদণ্ড", 88)
                }
                att >= 70.0 -> {
                    addOpt("gen_att_risky_1", "উপস্থিতি ঝুঁকিপূর্ণ ($attBn%, অনুপস্থিত ${bn(absent.toString())} দিন); পাঠের ধারাবাহিকতা রক্ষায় নিয়মিত আসা জরুরি।", CommentCategory.ATTENDANCE, "ঝুঁকিপূর্ণ (৭০-৭৯%)", 93)
                    addOpt("gen_att_risky_2", "উপস্থিতি ঝুঁকিপূর্ণ স্তরে রয়েছে; অভিভাবকের বিশেষ দৃষ্টি ও নিয়মিত উপস্থিতি কাম্য।", CommentCategory.ATTENDANCE, "উপস্থিতি তাগিদ", 89)
                }
                else -> {
                    addOpt("gen_att_critical_1", "উপস্থিতি বিপজ্জনক স্তরে ($attBn%, অনুপস্থিত ${bn(absent.toString())} দিন); জরুরি ভিত্তিতে নিয়মিত উপস্থিতি নিশ্চিত করা আবশ্যক।", CommentCategory.ATTENDANCE, "বিপজ্জনক স্তর (<৭০%)", 94)
                    addOpt("gen_att_critical_2", "অতিরিক্ত অনুপস্থিতির কারণে পাঠ্যবিষয়ে ঘাটতি তৈরি হয়েছে; প্রতিদিন বিদ্যালয়ে উপস্থিতি একান্ত জরুরি।", CommentCategory.ATTENDANCE, "জরুরি সতর্কতা", 90)
                }
            }
        }

        // ------------------------------------------------------------------
        // 5. TRAITS & CHARACTER (ক = উত্তম, খ = সন্তোষজনক, গ = উন্নতি প্রয়োজন; গড় + ভালো/দুর্বল দিক)
        // ------------------------------------------------------------------
        if (a.hasTraits) {
            val weakNames = listOfNotNull(
                if (a.actRating == "গ") "সক্রিয়তা" else null,
                if (a.discRating == "গ") "শৃঙ্খলা" else null,
                if (a.condRating == "গ") "আচরণ" else null
            )
            val goodNames = listOfNotNull(
                if (a.actRating == "ক") "সক্রিয়তা" else null,
                if (a.discRating == "ক") "শৃঙ্খলা" else null,
                if (a.condRating == "ক") "আচরণ" else null
            )
            val satNames = listOfNotNull(
                if (a.actRating == "খ") "সক্রিয়তা" else null,
                if (a.discRating == "খ") "শৃঙ্খলা" else null,
                if (a.condRating == "খ") "আচরণ" else null
            )

            // Good + Weak side breakdown option
            val detailTraitText = buildTraitSentence(a, preferAverage = false, compact = false)
            if (detailTraitText.isNotBlank()) {
                addOpt("gen_tr_detail", detailTraitText, CommentCategory.TRAITS, "ভালো ও দুর্বল দিক", 92)
            }
            // Averaged trait summary option
            val avgTraitText = buildTraitSentence(a, preferAverage = true, compact = true)
            if (avgTraitText.isNotBlank() && avgTraitText != detailTraitText) {
                addOpt("gen_tr_avg", avgTraitText, CommentCategory.TRAITS, "গড় গুণাবলি", 90)
            }

            when {
                weakNames.isNotEmpty() -> {
                    val weakLbl = joinLocativeNames(weakNames)
                    addOpt("gen_tr_weak_1", "$weakLbl উন্নতি প্রয়োজন; শিক্ষকের নির্দেশনা ও ভালো অভ্যাসের চর্চা বাড়াতে হবে।", CommentCategory.TRAITS, "গুণাবলি নির্দেশনা", 89)
                }
                goodNames.size == 3 -> {
                    addOpt("gen_tr_all_k_1", "সক্রিয়তা, শৃঙ্খলা ও আচরণে উত্তম। সহপাঠীদের প্রতি সহযোগিতামূলক মনোভাব প্রশংসনীয়।", CommentCategory.TRAITS, "উত্তম গুণাবলি", 91)
                }
                goodNames.isNotEmpty() && satNames.isNotEmpty() -> {
                    addOpt("gen_tr_some_k", "${joinNames(goodNames)} উত্তম এবং ${joinNames(satNames)} সন্তোষজনক।", CommentCategory.TRAITS, "গুণাবলি বিশ্লেষণ", 88)
                }
                else -> {
                    addOpt("gen_tr_sat_1", "গুণাবলিতে সন্তোষজনক; শ্রেণি কার্যক্রমে আরও সক্রিয় হলে চমৎকার করবে।", CommentCategory.TRAITS, "সন্তোষজনক", 86)
                }
            }
        }

        // ------------------------------------------------------------------
        // 6. ENCOURAGEMENT & GUARDIAN COLLABORATION (উৎসাহ ও পরামর্শ)
        // ------------------------------------------------------------------
        addOpt("gen_enc_1", "নিয়মিত হাতের লেখা সুন্দর করার চর্চা ও পাঠ্যবই মনোযোগ দিয়ে পড়লে ভবিষ্যতে আরও চমৎকার ফলাফল করবে।", CommentCategory.ENCOURAGEMENT, "গঠনমূলক পরামর্শ", 76)
        addOpt("gen_enc_2", "শেখার প্রতি আগ্রহ ও পরিশ্রম ধরে রাখলে সামনে আরও বড় সাফল্য অর্জন সম্ভব। উজ্জ্বল ভবিষ্যতের শুভকামনা।", CommentCategory.ENCOURAGEMENT, "আশাবাদী উৎসাহ", 77)
        addOpt("gen_enc_3", "প্রতিদিন নির্দিষ্ট সময়ে পড়াশোনা, বাড়ির কাজ সম্পন্ন ও পরিষ্কার-পরিচ্ছন্নতার চর্চা সার্বিক উন্নতিতে সহায়ক হবে।", CommentCategory.ENCOURAGEMENT, "অভ্যাস গঠন", 75)
        addOpt("gen_enc_4", "বিদ্যালয়ের পাঠ ঘরে নিয়মিত পুনরাবৃত্তি করলে আত্মবিশ্বাস বাড়বে এবং আগামী প্রান্তিকে আরও ভালো অর্জন করবে।", CommentCategory.ENCOURAGEMENT, "আত্মবিশ্বাস বৃদ্ধি", 78)
        addOpt("gen_enc_5", "মনোবল দৃঢ় রেখে নিয়মিত চর্চা চালিয়ে গেলে এবং অভিভাবকের সার্বক্ষণিক উৎসাহ পেলে অবশ্যই কাঙ্ক্ষিত মান অর্জন করবে।", CommentCategory.ENCOURAGEMENT, "অভিভাবক-সহযোগিতা", 79)

        return out.distinctBy { it.category to it.text }
    }

    private fun subjectActionPhrase(se: SubjectEval): String = when (se.sub.key) {
        "BAN" -> "বাংলায় শুদ্ধ বানান, পঠন ও সুন্দর হাতের লেখার"
        "ENG" -> "ইংরেজি রিডিং, শব্দার্থ ও সহজ বাক্য গঠনের"
        "MATH" -> "গণিতের মৌলিক হিসাব, নামতা ও নিয়মিত অঙ্কের"
        "SCI", "SOC" -> "${se.ultraShortName} পাঠ্যবই বুঝে পড়া ও সংক্ষিপ্ত প্রশ্নের"
        "BGW" -> "বাংলাদেশ ও বিশ্বপরিচয়ের পাঠ্যবিষয় বুঝে পড়ার"
        "REL" -> "${se.shortName} পাঠ ও নৈতিক শিক্ষার"
        "PE" -> "স্বাস্থ্যবিধি ও শ্রেণি-কার্যক্রমে অংশগ্রহণের"
        "ART" -> "শিল্পকলা ও চারু-কারুর হাতেকলমে অনুশীলনের"
        else -> "${se.shortName} বিষয়ে নিয়মিত"
    }
}
