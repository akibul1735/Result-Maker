package com.kgps.result.ui.screens

import com.kgps.result.ResultEvaluationRules
import com.kgps.result.ResultRulesEngine
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.bn
import com.kgps.result.classShortBn
import com.kgps.result.classSortOrder
import com.kgps.result.cloud.TeacherPermissions
import com.kgps.result.countNamed
import com.kgps.result.fromBn
import com.kgps.result.gradeOf
import com.kgps.result.hasName
import com.kgps.result.hasSub
import com.kgps.result.hasTerm
import com.kgps.result.namedStudents
import com.kgps.result.isSpecialNeeds
import com.kgps.result.roundMark
import com.kgps.result.Sub
import com.kgps.result.subjectsFor
import com.kgps.result.total
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

enum class GapFilter(val labelBn: String) {
    ALL("সব ঘাটতি"),
    MARKS("নম্বর বাকি"),
    ATTENDANCE("উপস্থিতি বাকি"),
    INFO("তথ্য ও মন্তব্য")
}

data class MeritEntry(
    val rank: Int,
    val student: Student,
    val pct: Double,
    val obtained: Double,
    val maxMarks: Double,
    val grade: String,
    val isJointRank: Boolean = false,
    val isPromoted: Boolean = true,
    val isSpecialNeeds: Boolean = false,
    val termPassFailText: String = ""
)

data class ClassProgressItem(
    val cls: Int,
    val totalStudents: Int,
    val evaluatedCount: Int,
    val avgPct: Double,
    val attendanceRate: Double?
)

data class GapStudentItem(
    val student: Student,
    val missingMarks: Boolean,
    val missingAttendance: Boolean,
    val missingInfo: Boolean,
    val tags: List<String>
)

data class TieStudentDetail(
    val student: Student,
    val obtained: Double,
    val maxMarks: Double,
    val pct: Double,
    val grade: String,
    val classRank: Int?,
    val isJointRank: Boolean,
    val attendancePct: Double?,
    val traitScore: Double,
    val isPromoted: Boolean
)

data class ClassTotalTieGroup(
    val cls: Int,
    val obtained: Double,
    val maxMarks: Double,
    val pct: Double,
    val students: List<TieStudentDetail>
)

data class DashboardSummary(
    val totalStudents: Int,
    val evaluatedInScope: Int,
    val term1Count: Int,
    val term2Count: Int,
    val term3Count: Int,
    val attendanceFilledCount: Int,
    val traitsFilledCount: Int,
    val avgAttendancePct: Double?,
    val avgScorePct: Double,
    val gradeCounts: Map<String, Int>,
    val meritList: List<MeritEntry>,
    val classBreakdown: List<ClassProgressItem>,
    val gapItems: List<GapStudentItem>,
    val tieGroups: List<ClassTotalTieGroup> = emptyList(),
    val studentsByGrade: Map<String, List<MeritEntry>> = emptyMap()
)

private fun parseNum(raw: String?): Double? {
    if (raw.isNullOrBlank()) return null
    return fromBn(raw.trim()).toDoubleOrNull()
}

fun buildDashboardSummary(
    allStudents: List<Student>,
    visibleClasses: List<Int>,
    classFilter: Int?, // null = সব অনুমোদিত শ্রেণি
    termFilter: Int,   // 0 = বার্ষিক (গড়), 1..3 = নির্দিষ্ট প্রান্তিক
    permissions: TeacherPermissions,
    rules: ResultEvaluationRules = ResultEvaluationRules(),
    settings: Settings? = null
): DashboardSummary {
    val allowedClsSet = visibleClasses.toSet()
    val allowedSubKeys = permissions.effectiveSubjects().toSet()
    val showAllSubjects = permissions.allSubjects || permissions.canViewOtherSubjects

    val visibleStudents = allStudents
        .filter { it.cls in allowedClsSet }
        .sortedWith(compareBy({ classSortOrder(it.cls, settings) }, { it.roll }))

    val studentsByCls = visibleStudents.groupBy { it.cls }

    val scopedStudents = if (classFilter == null) {
        visibleStudents
    } else {
        studentsByCls[classFilter].orEmpty()
    }

    val scopedSubsCache = HashMap<Pair<Int, String>, List<Sub>>()
    fun scopedSubsFor(s: Student): List<Sub> {
        val key = s.cls to s.religion
        return scopedSubsCache.getOrPut(key) {
            if (showAllSubjects) {
                ResultRulesEngine.evaluatedSubjectsFor(s, rules, settings)
            } else {
                subjectsFor(s.cls, s.religion, settings).filter { it.key in allowedSubKeys }
            }
        }
    }

    fun hasTermMarks(s: Student, term: Int): Boolean {
        val subs = scopedSubsFor(s)
        return subs.any { s.hasSub(it, term) }
    }

    fun hasAttendanceForTerm(s: Student, term: Int): Boolean {
        val days = parseNum(s.x["DAYS_$term"])
        val pres = parseNum(s.x["PRES_$term"])
        return days != null && days > 0.0 && pres != null && pres >= 0.0
    }

    fun attendancePairForTerms(s: Student, terms: List<Int>): Pair<Double, Double>? {
        var sumDays = 0.0
        var sumPres = 0.0
        terms.forEach { t ->
            val d = parseNum(s.x["DAYS_$t"]) ?: 0.0
            val p = parseNum(s.x["PRES_$t"]) ?: 0.0
            if (d > 0.0 && p >= 0.0) {
                sumDays += d
                sumPres += p.coerceAtMost(d)
            }
        }
        return if (sumDays > 0.0) sumPres to sumDays else null
    }

    fun hasTraitsOrRemarkForTerm(s: Student, term: Int): Boolean {
        val hasTraits = !s.x["ACT_$term"].isNullOrBlank() &&
            !s.x["DISC_$term"].isNullOrBlank() &&
            !s.x["COND_$term"].isNullOrBlank()
        val hasRem = !s.x["REM_$term"].isNullOrBlank()
        return hasTraits || hasRem
    }

    val classActiveTermsCache = visibleClasses.associateWith { c ->
        val clsPeers = studentsByCls[c].orEmpty()
        if (termFilter in 1..3) listOf(termFilter)
        else ResultRulesEngine.activeTermsForClass(clsPeers, rules, settings)
    }

    val startedTermsByClass = if (termFilter in 1..3) {
        emptyMap()
    } else {
        studentsByCls.mapValues { (_, clsPeers) ->
            val detected = (1..3).filter { t ->
                clsPeers.any { it.hasTerm(t) || hasAttendanceForTerm(it, t) }
            }
            if (detected.isEmpty()) listOf(1) else detected
        }
    }

    fun scoreFor(s: Student): Triple<Double, Double, Double>? {
        val subs = scopedSubsFor(s)
        if (subs.isEmpty()) return null
        val maxSum = subs.sumOf { it.max }.toDouble()
        if (maxSum <= 0.0) return null

        val precision = rules.markDecimalPrecision
        if (termFilter in 1..3) {
            if (!hasTermMarks(s, termFilter)) return null
            val obtained = roundMark(subs.sumOf { s.total(it, termFilter, precision) }, precision)
            val pct = roundMark((obtained / maxSum) * 100.0, precision)
            return Triple(obtained, maxSum, pct)
        } else {
            val activeTerms = classActiveTermsCache[s.cls]
                ?: ResultRulesEngine.activeTermsForStudent(s, rules, settings)
            if (activeTerms.isEmpty()) return null
            val hasAny = activeTerms.any { hasTermMarks(s, it) }
            if (!hasAny) return null
            val obtained = roundMark(subs.sumOf { sub -> ResultRulesEngine.subjectAvg(s, sub, activeTerms, precision) }, precision)
            val pct = roundMark((obtained / maxSum) * 100.0, precision)
            return Triple(obtained, maxSum, pct)
        }
    }

    // Determine which terms are active/started in the current class scope for smart gap detection in annual mode
    val startedTerms = if (termFilter in 1..3) {
        listOf(termFilter)
    } else {
        val detected = (1..3).filter { t ->
            scopedStudents.any { it.hasTerm(t) || hasAttendanceForTerm(it, t) }
        }
        if (detected.isEmpty()) listOf(1) else detected
    }

    val namedScopedStudents = scopedStudents.namedStudents()
    val term1Count = namedScopedStudents.count { hasTermMarks(it, 1) }
    val term2Count = namedScopedStudents.count { hasTermMarks(it, 2) }
    val term3Count = namedScopedStudents.count { hasTermMarks(it, 3) }

    val targetCheckTerms = if (termFilter in 1..3) listOf(termFilter) else startedTerms
    val attendanceFilledCount = namedScopedStudents.count { s ->
        targetCheckTerms.all { hasAttendanceForTerm(s, it) }
    }
    val traitsFilledCount = namedScopedStudents.count { s ->
        targetCheckTerms.all { t ->
            !s.x["ACT_$t"].isNullOrBlank() &&
                !s.x["DISC_$t"].isNullOrBlank() &&
                !s.x["COND_$t"].isNullOrBlank()
        }
    }

    var totalPresAll = 0.0
    var totalDaysAll = 0.0
    scopedStudents.forEach { s ->
        attendancePairForTerms(s, if (termFilter in 1..3) listOf(termFilter) else listOf(1, 2, 3))?.let { (p, d) ->
            totalPresAll += p
            totalDaysAll += d
        }
    }
    val avgAttendancePct = if (totalDaysAll > 0.0) (totalPresAll / totalDaysAll) * 100.0 else null

    val scored = scopedStudents.mapNotNull { s ->
        scoreFor(s)?.let { (obt, max, pct) -> Triple(s, obt to max, pct) }
    }

    val rankedByClassByStudentId = if (showAllSubjects) {
        visibleClasses
            .filter { classFilter == null || it == classFilter }
            .associateWith { c ->
                ResultRulesEngine.rankClassStudents(
                    classStudents = studentsByCls[c].orEmpty(),
                    rules = rules,
                    scopedTerm = termFilter,
                    settings = settings
                ).associateBy { it.student.id }
            }
    } else {
        emptyMap()
    }
    val rankedByStudentIdFlat = if (showAllSubjects) {
        buildMap {
            rankedByClassByStudentId.values.forEach { putAll(it) }
        }
    } else {
        emptyMap()
    }

    val avgScorePct = if (scored.isNotEmpty()) scored.sumOf { it.third } / scored.size else 0.0

    fun buildTermPfText(s: Student): String {
        if (!rules.showTermPassFailInDashboard || !showAllSubjects) return ""
        val termsForPf = if (termFilter in 1..3) {
            listOf(termFilter)
        } else {
            ResultRulesEngine.activeTermsForStudent(s, rules, settings).ifEmpty { listOf(1, 2, 3) }
        }
        val breakdown = ResultRulesEngine.termPassFailBreakdown(s, rules, termsForPf, settings)
        return ResultRulesEngine.formatTermPassFailLine(
            breakdown = breakdown,
            format = rules.termPassFailFormat,
            useBengaliDigits = true
        )
    }

    val meritList = if (showAllSubjects) {
        ResultRulesEngine.rankClassStudents(scopedStudents, rules, scopedTerm = termFilter, settings = settings)
            .filter { it.eval.hasAnyData && it.rank > 0 }
            .map { r ->
                MeritEntry(
                    rank = r.rank,
                    student = r.student,
                    pct = r.eval.pct,
                    obtained = r.eval.obtainedAvgTotal,
                    maxMarks = r.eval.maxTotal,
                    grade = r.eval.grade,
                    isJointRank = r.isJointRank,
                    isPromoted = r.eval.isPromoted,
                    isSpecialNeeds = r.student.isSpecialNeeds && rules.specialNeedsRuleEnabled,
                    termPassFailText = buildTermPfText(r.student)
                )
            }
    } else {
        scored
            .sortedWith(
                compareByDescending<Triple<Student, Pair<Double, Double>, Double>> { it.third }
                    .thenBy { classSortOrder(it.first.cls, settings) }
                    .thenBy { it.first.roll }
            )
            .mapIndexed { idx, (student, pair, pct) ->
                MeritEntry(
                    rank = idx + 1,
                    student = student,
                    pct = pct,
                    obtained = pair.first,
                    maxMarks = pair.second,
                    grade = gradeOf(pct)
                )
            }
    }

    val meritById = meritList.associateBy { it.student.id }
    val studentsByGradeMutable = linkedMapOf<String, MutableList<MeritEntry>>(
        "A" to mutableListOf(),
        "B" to mutableListOf(),
        "C" to mutableListOf(),
        "D" to mutableListOf()
    )
    scored.forEach { (student, pair, pct) ->
        val g = gradeOf(pct)
        val meritMatch = meritById[student.id]
        val clsRanked = rankedByStudentIdFlat[student.id]
        val entry = MeritEntry(
            rank = meritMatch?.rank ?: clsRanked?.rank ?: 0,
            student = student,
            pct = pct,
            obtained = pair.first,
            maxMarks = pair.second,
            grade = g,
            isJointRank = meritMatch?.isJointRank ?: (clsRanked?.isJointRank == true),
            isPromoted = clsRanked?.eval?.isPromoted ?: true,
            isSpecialNeeds = student.isSpecialNeeds && rules.specialNeedsRuleEnabled,
            termPassFailText = meritMatch?.termPassFailText ?: buildTermPfText(student)
        )
        studentsByGradeMutable.getOrPut(g) { mutableListOf() }.add(entry)
    }
    val studentsByGrade = studentsByGradeMutable.mapValues { (_, list) ->
        list.sortedWith(
            compareByDescending<MeritEntry> { it.isPromoted }
                .thenByDescending { it.pct }
                .thenBy { classSortOrder(it.student.cls, settings) }
                .thenBy { it.student.roll }
        )
    }
    val gradeCounts = studentsByGrade.mapValues { (_, list) -> list.size }

    val classBreakdown = visibleClasses.map { c ->
        val inCls = studentsByCls[c].orEmpty()
        val clsScored = inCls.mapNotNull { scoreFor(it)?.third }
        var cPres = 0.0
        var cDays = 0.0
        inCls.forEach { s ->
            attendancePairForTerms(s, if (termFilter in 1..3) listOf(termFilter) else listOf(1, 2, 3))?.let { (p, d) ->
                cPres += p
                cDays += d
            }
        }
        ClassProgressItem(
            cls = c,
            totalStudents = inCls.countNamed(),
            evaluatedCount = clsScored.size,
            avgPct = if (clsScored.isNotEmpty()) clsScored.sum() / clsScored.size else 0.0,
            attendanceRate = if (cDays > 0.0) (cPres / cDays) * 100.0 else null
        )
    }

    val gapItems = scopedStudents.mapNotNull { s ->
        val subs = scopedSubsFor(s)
        val tags = mutableListOf<String>()
        var missingMarks = false
        var missingAtt = false
        var missingInfo = false

        if (s.name.isBlank()) {
            missingInfo = true
            tags += "নাম নেই"
        }

        val termsForStudent = if (termFilter in 1..3) {
            listOf(termFilter)
        } else {
            startedTermsByClass[s.cls] ?: listOf(1)
        }

        termsForStudent.forEach { t ->
            val termPrefix = if (termsForStudent.size > 1) "${bn(t.toString())}য়: " else ""
            if (subs.isNotEmpty()) {
                val missingSubCount = subs.count { !s.hasSub(it, t) }
                if (missingSubCount == subs.size) {
                    missingMarks = true
                    tags += "${termPrefix}নম্বর দেওয়া হয়নি"
                } else if (missingSubCount > 0) {
                    missingMarks = true
                    tags += "${termPrefix}${bn(missingSubCount.toString())}টি বিষয় বাকি"
                }
            }
            if (!hasAttendanceForTerm(s, t)) {
                missingAtt = true
                tags += "${termPrefix}উপস্থিতি বাকি"
            }
            if (!hasTraitsOrRemarkForTerm(s, t)) {
                missingInfo = true
                tags += "${termPrefix}গুণাবলি/মন্তব্য বাকি"
            }
        }

        if (missingMarks || missingAtt || missingInfo) {
            GapStudentItem(
                student = s,
                missingMarks = missingMarks,
                missingAttendance = missingAtt,
                missingInfo = missingInfo,
                tags = tags.distinct().take(3)
            )
        } else {
            null
        }
    }

    val tieGroups = scored
        .groupBy { it.first.cls }
        .entries
        .sortedBy { classSortOrder(it.key, settings) }
        .flatMap { (cls, clsScored) ->
            if (clsScored.size < 2) {
                emptyList()
            } else {
                val rankedByStudentId = rankedByClassByStudentId[cls].orEmpty()
                clsScored
                    .groupBy { (_, pair, _) -> (pair.first * 100.0).roundToLong() }
                    .entries
                    .filter { it.value.size >= 2 }
                    .sortedByDescending { it.key }
                    .map { (_, groupItems) ->
                        val firstPair = groupItems.first().second
                        val firstPct = groupItems.first().third
                        val details = groupItems.map { (st, pair, pct) ->
                            val ranked = rankedByStudentId[st.id]
                            TieStudentDetail(
                                student = st,
                                obtained = pair.first,
                                maxMarks = pair.second,
                                pct = pct,
                                grade = gradeOf(pct),
                                classRank = ranked?.rank?.takeIf { it > 0 },
                                isJointRank = ranked?.isJointRank == true,
                                attendancePct = ranked?.eval?.attendancePct,
                                traitScore = ranked?.eval?.traitScore ?: 0.0,
                                isPromoted = ranked?.eval?.isPromoted ?: true
                            )
                        }.sortedWith(
                            compareBy<TieStudentDetail> { it.classRank ?: Int.MAX_VALUE }
                                .thenBy { it.student.roll }
                        )
                        ClassTotalTieGroup(
                            cls = cls,
                            obtained = firstPair.first,
                            maxMarks = firstPair.second,
                            pct = firstPct,
                            students = details
                        )
                    }
            }
        }

    return DashboardSummary(
        totalStudents = namedScopedStudents.size,
        evaluatedInScope = scored.size,
        term1Count = term1Count,
        term2Count = term2Count,
        term3Count = term3Count,
        attendanceFilledCount = attendanceFilledCount,
        traitsFilledCount = traitsFilledCount,
        avgAttendancePct = avgAttendancePct,
        avgScorePct = avgScorePct,
        gradeCounts = gradeCounts,
        meritList = meritList,
        classBreakdown = classBreakdown,
        gapItems = gapItems,
        tieGroups = tieGroups,
        studentsByGrade = studentsByGrade
    )
}

fun formatBackupShortTime(ms: Long): String {
    if (ms <= 0L) return "এখনো হয়নি"
    val diffMin = ((System.currentTimeMillis() - ms) / 60_000L).coerceAtLeast(0L)
    return when {
        diffMin < 1L -> "এইমাত্র"
        diffMin < 60L -> "${bn(diffMin.toString())} মি. আগে"
        diffMin < 24 * 60L -> "${bn((diffMin / 60L).toString())} ঘণ্টা আগে"
        else -> SimpleDateFormat("dd/MM, HH:mm", Locale.getDefault()).format(Date(ms))
    }
}

fun classShortLabel(cls: Int): String = classShortBn(cls)
