package com.kgps.result

import java.util.Calendar
import java.util.GregorianCalendar
import kotlin.math.roundToInt

data class ReturnCalendarDay(
    val year: Int,
    val month: Int, // 1..12
    val day: Int,
    val dateIso: String,
    val dayOfWeek: Int, // Calendar.FRIDAY, Calendar.SATURDAY, etc.
    val isWeeklyHoliday: Boolean,
    val govtHolidayTitle: String? = null
) {
    val isGovtHoliday: Boolean get() = govtHolidayTitle != null
    val isHoliday: Boolean get() = isWeeklyHoliday || isGovtHoliday
    val dayLabelBn: String get() = pad2Bn(day)
}

data class ResolvedWorkingDayStats(
    val totalDaysInMonth: Int,
    val weeklyHolidayDays: Int,
    val govtHolidayOnWorkingDays: Int,
    val totalGovtHolidayDays: Int,
    val autoWorkingDays: Int,
    val effectiveWorkingDays: Int,
    val effectiveTeachingDays: Int
)

data class ResolvedTeacherCell(
    val status: AttendanceDayStatus,
    val inTime: String,
    val outTime: String,
    val note: String = ""
)

data class ResolvedTeacherSummary(
    val teacher: MonthlyReturnTeacher,
    val casualLeaveCurrentMonth: Int, // selected month 1..lastDay
    val casualLeaveYtd: Int, // Jan..selected month or priorOffset + currentMonth
    val casualLeaveAttendanceCycleCount: Int = 0 // 11th..next 10th Page 2 cycle count
)

data class ResolvedStudentRowStats(
    val row: MonthlyReturnClassStudentRow,
    val totalStudents: Int,
    val specialTotal: Int,
    val avgBoys: Int,
    val avgGirls: Int,
    val avgTotal: Int,
    val rateBoysPct: Int?,
    val rateGirlsPct: Int?,
    val rateTotalPct: Int?,
    val teachingDaysUsed: Int
)

data class ResolvedStudentGrandTotal(
    val boys: Int,
    val girls: Int,
    val total: Int,
    val hinduBoys: Int,
    val hinduGirls: Int,
    val specialBoys: Int,
    val specialGirls: Int,
    val specialTotal: Int,
    val avgBoys: Int,
    val avgGirls: Int,
    val avgTotal: Int,
    val rateBoysPct: Int?,
    val rateGirlsPct: Int?,
    val rateTotalPct: Int?
)

data class ResolvedMonthlyReturn(
    val report: MonthlyReturnReport,
    val monthDays: List<ReturnCalendarDay>,
    val attendanceCycleDays: List<ReturnCalendarDay>, // 11th of month .. 10th of next month
    val workingDayStats: ResolvedWorkingDayStats,
    val teacherSummaries: List<ResolvedTeacherSummary>,
    val teacherGrid: Map<String, Map<String, ResolvedTeacherCell>>, // teacherId -> dateIso -> cell
    val displayTeacherSlots: Int,
    val studentStats: List<ResolvedStudentRowStats>,
    val studentGrandTotal: ResolvedStudentGrandTotal,
    val cycleStartDateBn: String,
    val cycleEndDateBn: String
) {
    val cycleTitleBn: String
        get() = "শিক্ষক/ শিক্ষিকার উপস্থিতি তথ্য ($cycleStartDateBn খ্রি. হতে $cycleEndDateBn খ্রি. পর্যন্ত)"
}

data class MonthlyReturnImportOptions(
    val importSchoolProfile: Boolean = true,
    val importTeachers: Boolean = true,
    val importStudentCounts: Boolean = true,
    val importLastFinalResults: Boolean = true,
    val importAttendanceSummary: Boolean = true
)

object MonthlyReturnPlanner {

    fun isWeeklyHoliday(year: Int, month: Int, day: Int): Boolean {
        val cal = GregorianCalendar(year, (month - 1).coerceIn(0, 11), day)
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        return dow == Calendar.FRIDAY || dow == Calendar.SATURDAY
    }

    fun nextMonthYear(year: Int, month: Int): Pair<Int, Int> {
        return if (month >= 12) (year + 1) to 1 else year to (month + 1)
    }

    fun previousMonthYear(year: Int, month: Int): Pair<Int, Int> {
        return if (month <= 1) (year - 1) to 12 else year to (month - 1)
    }

    fun buildMonthCalendarDays(
        year: Int,
        month: Int,
        govtHolidayMap: Map<String, String> = emptyMap()
    ): List<ReturnCalendarDay> {
        val totalDays = daysInGregorianMonth(year, month)
        return (1..totalDays).map { d ->
            val cal = GregorianCalendar(year, (month - 1).coerceIn(0, 11), d)
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            val iso = returnIsoDateKey(year, month, d)
            ReturnCalendarDay(
                year = year,
                month = month,
                day = d,
                dateIso = iso,
                dayOfWeek = dow,
                isWeeklyHoliday = dow == Calendar.FRIDAY || dow == Calendar.SATURDAY,
                govtHolidayTitle = govtHolidayMap[iso]
            )
        }
    }

    /**
     * ১১ তারিখ (নির্বাচিত মাস) থেকে ১০ তারিখ (পরবর্তী মাস) পর্যন্ত ধারাবাহিক তারিখ তৈরি করে।
     */
    fun buildAttendanceCycleDays(
        year: Int,
        month: Int,
        govtHolidayMap: Map<String, String> = emptyMap()
    ): List<ReturnCalendarDay> {
        val out = mutableListOf<ReturnCalendarDay>()
        val curTotal = daysInGregorianMonth(year, month)
        for (d in 11..curTotal) {
            val cal = GregorianCalendar(year, (month - 1).coerceIn(0, 11), d)
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            val iso = returnIsoDateKey(year, month, d)
            out += ReturnCalendarDay(
                year = year,
                month = month,
                day = d,
                dateIso = iso,
                dayOfWeek = dow,
                isWeeklyHoliday = dow == Calendar.FRIDAY || dow == Calendar.SATURDAY,
                govtHolidayTitle = govtHolidayMap[iso]
            )
        }
        val (nextY, nextM) = nextMonthYear(year, month)
        for (d in 1..10) {
            val cal = GregorianCalendar(nextY, (nextM - 1).coerceIn(0, 11), d)
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            val iso = returnIsoDateKey(nextY, nextM, d)
            out += ReturnCalendarDay(
                year = nextY,
                month = nextM,
                day = d,
                dateIso = iso,
                dayOfWeek = dow,
                isWeeklyHoliday = dow == Calendar.FRIDAY || dow == Calendar.SATURDAY,
                govtHolidayTitle = govtHolidayMap[iso]
            )
        }
        return out
    }

    fun resolveWorkingDayStats(
        report: MonthlyReturnReport,
        monthDays: List<ReturnCalendarDay>
    ): ResolvedWorkingDayStats {
        val totalDays = monthDays.size
        val weekly = monthDays.count { it.isWeeklyHoliday }
        val govtAll = monthDays.count { it.isGovtHoliday }
        val govtNonWeekend = monthDays.count { it.isGovtHoliday && !it.isWeeklyHoliday }
        val autoWork = (totalDays - weekly - govtNonWeekend).coerceAtLeast(0)
        val effectiveWork = (report.manualWorkingDays ?: autoWork).coerceIn(0, totalDays)
        val effectiveTeach = (report.manualTeachingDays ?: effectiveWork).coerceIn(0, totalDays)
        return ResolvedWorkingDayStats(
            totalDaysInMonth = totalDays,
            weeklyHolidayDays = weekly,
            govtHolidayOnWorkingDays = govtNonWeekend,
            totalGovtHolidayDays = govtAll,
            autoWorkingDays = autoWork,
            effectiveWorkingDays = effectiveWork,
            effectiveTeachingDays = effectiveTeach
        )
    }

    /**
     * @param sameYearEarlierMonths একই অর্থবছর/সরকারি বছরের পূর্ববর্তী সংরক্ষিত মাসসমূহ,
     * থাকলে নৈমিত্তিক ছুটি "এ পর্যন্ত" স্বয়ংক্রিয়ভাবে যোগ হবে।
     */
    @JvmOverloads
    fun resolve(
        report: MonthlyReturnReport,
        sameYearEarlierMonths: List<MonthlyReturnReport> = emptyList(),
        fiscalStartMonth: Int = DEFAULT_FISCAL_YEAR_START_MONTH
    ): ResolvedMonthlyReturn {
        val govtMap = report.govtHolidays.associate { it.dateIso to it.title.ifBlank { "সরকারি ছুটি" } }
        val monthDays = buildMonthCalendarDays(report.year, report.month, govtMap)
        val cycleDays = buildAttendanceCycleDays(report.year, report.month, govtMap)
        val workingStats = resolveWorkingDayStats(report, monthDays)

        val monthIsoSet = monthDays.map { it.dateIso }.toSet()
        val workingMonthIsoSet = monthDays.filter { !it.isHoliday }.map { it.dateIso }.toSet()

        val priorMonthClByTeacherId = mutableMapOf<String, Int>()
        sameYearEarlierMonths
            .filter {
                isMonthEarlierInSameFiscalYear(
                    candidateYear = it.year,
                    candidateMonth = it.month,
                    targetYear = report.year,
                    targetMonth = report.month,
                    startMonth = fiscalStartMonth
                )
            }
            .forEach { prevReport ->
                val prevGovt = prevReport.govtHolidays.associate { it.dateIso to it.title }
                val prevDays = buildMonthCalendarDays(prevReport.year, prevReport.month, prevGovt)
                val prevMonthIso = prevDays.filter { !it.isHoliday }.map { it.dateIso }.toSet()
                prevReport.teachers.forEach { prevT ->
                    val clCount = prevT.personalLeaveDates.count { it in prevMonthIso }
                    priorMonthClByTeacherId[prevT.id] = (priorMonthClByTeacherId[prevT.id] ?: 0) + clCount
                }
            }

        val teacherSummaries = report.teachers.map { teacher ->
            val currentCl = teacher.personalLeaveDates.count { dateIso ->
                dateIso in monthIsoSet && dateIso in workingMonthIsoSet
            }
            val priorCl = teacher.priorCasualLeaveOffset.coerceAtLeast(0) +
                (priorMonthClByTeacherId[teacher.id] ?: 0)
            ResolvedTeacherSummary(
                teacher = teacher,
                casualLeaveCurrentMonth = currentCl,
                casualLeaveYtd = priorCl + currentCl
            )
        }

        val defIn = report.meta.defaultInTime.ifBlank { "০৯" }
        val defOut = report.meta.defaultOutTime.ifBlank { "০৪" }

        val teacherGrid = report.teachers.associate { teacher ->
            val cells = cycleDays.associate { day ->
                val override = teacher.attendanceOverrides[day.dateIso]
                val cell = when {
                    override != null -> {
                        when (override.status) {
                            AttendanceDayStatus.PRESENT -> ResolvedTeacherCell(
                                status = AttendanceDayStatus.PRESENT,
                                inTime = override.inTime.ifBlank { defIn },
                                outTime = override.outTime.ifBlank { defOut },
                                note = override.note
                            )
                            AttendanceDayStatus.WEEKLY_HOLIDAY,
                            AttendanceDayStatus.GOVT_HOLIDAY,
                            AttendanceDayStatus.PERSONAL_LEAVE,
                            AttendanceDayStatus.OTHER_LEAVE -> ResolvedTeacherCell(
                                status = override.status,
                                inTime = override.inTime,
                                outTime = override.outTime,
                                note = override.note
                            )
                        }
                    }
                    day.isWeeklyHoliday -> ResolvedTeacherCell(
                        status = AttendanceDayStatus.WEEKLY_HOLIDAY,
                        inTime = "",
                        outTime = ""
                    )
                    day.isGovtHoliday -> ResolvedTeacherCell(
                        status = AttendanceDayStatus.GOVT_HOLIDAY,
                        inTime = "",
                        outTime = "",
                        note = day.govtHolidayTitle.orEmpty()
                    )
                    day.dateIso in teacher.personalLeaveDates -> ResolvedTeacherCell(
                        status = AttendanceDayStatus.PERSONAL_LEAVE,
                        inTime = "",
                        outTime = ""
                    )
                    else -> ResolvedTeacherCell(
                        status = AttendanceDayStatus.PRESENT,
                        inTime = defIn,
                        outTime = defOut
                    )
                }
                day.dateIso to cell
            }
            teacher.id to cells
        }

        val slots = if (report.meta.trimEmptyTeacherSlots) {
            report.teachers.size.coerceAtLeast(1)
        } else {
            maxOf(report.meta.minTeacherSlots.coerceAtLeast(1), report.teachers.size)
        }

        val enrichedTeacherSummaries = teacherSummaries.map { summary ->
            val cells = teacherGrid[summary.teacher.id].orEmpty()
            val cycleClCount = cells.values.count { it.status == AttendanceDayStatus.PERSONAL_LEAVE }
            summary.copy(casualLeaveAttendanceCycleCount = cycleClCount)
        }

        val teachingDaysFallback = workingStats.effectiveTeachingDays.coerceAtLeast(0)
        val studentStats = report.studentRows.map { row ->
            val days = (row.classTeachingDaysOverride ?: teachingDaysFallback).coerceAtLeast(0)
            val avgB = if (row.useManualAverage) {
                row.manualAvgBoys.coerceAtLeast(0)
            } else if (days > 0) {
                (row.monthlyPresentBoysSum.toDouble() / days.toDouble()).roundToInt()
            } else {
                0
            }
            val avgG = if (row.useManualAverage) {
                row.manualAvgGirls.coerceAtLeast(0)
            } else if (days > 0) {
                (row.monthlyPresentGirlsSum.toDouble() / days.toDouble()).roundToInt()
            } else {
                0
            }
            val avgT = avgB + avgG
            val rateB = if (row.boys > 0 && (avgB > 0 || row.monthlyPresentBoysSum > 0)) {
                ((avgB.toDouble() / row.boys.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
            } else null
            val rateG = if (row.girls > 0 && (avgG > 0 || row.monthlyPresentGirlsSum > 0)) {
                ((avgG.toDouble() / row.girls.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
            } else null
            val rateT = if (row.totalStudents > 0 && (avgT > 0 || row.monthlyPresentBoysSum + row.monthlyPresentGirlsSum > 0)) {
                ((avgT.toDouble() / row.totalStudents.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
            } else null

            ResolvedStudentRowStats(
                row = row,
                totalStudents = row.totalStudents,
                specialTotal = row.totalSpecial,
                avgBoys = avgB,
                avgGirls = avgG,
                avgTotal = avgT,
                rateBoysPct = rateB,
                rateGirlsPct = rateG,
                rateTotalPct = rateT,
                teachingDaysUsed = days
            )
        }

        val totBoys = studentStats.sumOf { it.row.boys }
        val totGirls = studentStats.sumOf { it.row.girls }
        val totStudents = totBoys + totGirls
        val totHinduBoys = studentStats.sumOf { it.row.hinduBoys }
        val totHinduGirls = studentStats.sumOf { it.row.hinduGirls }
        val totSpecBoys = studentStats.sumOf { it.row.specialBoys }
        val totSpecGirls = studentStats.sumOf { it.row.specialGirls }
        val totSpec = totSpecBoys + totSpecGirls
        val totAvgBoys = studentStats.sumOf { it.avgBoys }
        val totAvgGirls = studentStats.sumOf { it.avgGirls }
        val totAvg = totAvgBoys + totAvgGirls
        val grandRateB = if (totBoys > 0 && totAvgBoys > 0) {
            ((totAvgBoys.toDouble() / totBoys.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
        } else null
        val grandRateG = if (totGirls > 0 && totAvgGirls > 0) {
            ((totAvgGirls.toDouble() / totGirls.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
        } else null
        val grandRateT = if (totStudents > 0 && totAvg > 0) {
            ((totAvg.toDouble() / totStudents.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
        } else null

        val grandTotal = ResolvedStudentGrandTotal(
            boys = totBoys,
            girls = totGirls,
            total = totStudents,
            hinduBoys = totHinduBoys,
            hinduGirls = totHinduGirls,
            specialBoys = totSpecBoys,
            specialGirls = totSpecGirls,
            specialTotal = totSpec,
            avgBoys = totAvgBoys,
            avgGirls = totAvgGirls,
            avgTotal = totAvg,
            rateBoysPct = grandRateB,
            rateGirlsPct = grandRateG,
            rateTotalPct = grandRateT
        )

        val (nextY, nextM) = nextMonthYear(report.year, report.month)
        return ResolvedMonthlyReturn(
            report = report,
            monthDays = monthDays,
            attendanceCycleDays = cycleDays,
            workingDayStats = workingStats,
            teacherSummaries = enrichedTeacherSummaries,
            teacherGrid = teacherGrid,
            displayTeacherSlots = slots,
            studentStats = studentStats,
            studentGrandTotal = grandTotal,
            cycleStartDateBn = formatIsoDateBn(report.year, report.month, 11),
            cycleEndDateBn = formatIsoDateBn(nextY, nextM, 10)
        )
    }

    /**
     * অ্যাপের মূল ডেটা (Settings / Students) থেকে রিটার্নে একমুখী (Read-Only) তথ্য আমদানি করে।
     * এটি অ্যাপের কোনো মূল ডেটা পরিবর্তন করে না।
     */
    fun importFromAppReadOnly(
        current: MonthlyReturnReport,
        settings: Settings,
        students: List<Student>,
        options: MonthlyReturnImportOptions,
        attendanceSummary: AttendanceMonthReportSummary? = null
    ): MonthlyReturnReport {
        var nextMeta = current.meta
        var nextTeachers = current.teachers
        var nextStudentRows = current.studentRows
        var nextExamRows = current.lastExamRows

        if (options.importSchoolProfile) {
            val firstStudent = students.firstOrNull()
            nextMeta = nextMeta.copy(
                schoolName = settings.school.ifBlank { nextMeta.schoolName },
                upazila = firstStudent?.upazila?.takeIf { it.isNotBlank() } ?: nextMeta.upazila,
                district = firstStudent?.district?.takeIf { it.isNotBlank() } ?: nextMeta.district
            )
        }

        if (options.importTeachers) {
            val candidateTeachers = settings.teachers.entries
                .sortedBy { it.key }
                .mapNotNull { (clsKey, rawName) ->
                    val cleanName = rawName.trim()
                    if (cleanName.isEmpty()) return@mapNotNull null
                    val mobile = settings.teacherMobiles[clsKey].orEmpty().trim()
                    Triple(clsKey, cleanName, mobile)
                }
            if (candidateTeachers.isNotEmpty()) {
                val existingByName = current.teachers.associateBy { normalizeTeacherLookup(it.splitLinesNameAndMobile().first) }
                val merged = mutableListOf<MonthlyReturnTeacher>()
                val seenNames = mutableSetOf<String>()
                candidateTeachers.forEachIndexed { idx, (_, name, mobile) ->
                    val norm = normalizeTeacherLookup(name)
                    if (!seenNames.add(norm)) return@forEachIndexed
                    val prev = existingByName[norm]
                    val combined = if (mobile.isNotBlank()) "$name\n$mobile" else name
                    if (prev != null) {
                        merged += prev.copy(nameAndMobile = combined)
                    } else {
                        merged += MonthlyReturnTeacher(
                            id = "imp-t-${idx + 1}-${norm.hashCode().toUInt()}",
                            nameAndMobile = combined,
                            designation = if (idx == 0) "প্র. শি." else "সহ. শি."
                        )
                    }
                }
                // অ্যাপে না থাকা কিন্তু রিটার্নে ইতিমধ্যে যোগ করা শিক্ষকদের রেখে দেই (Isolated)
                current.teachers.forEach { existing ->
                    val norm = normalizeTeacherLookup(existing.splitLinesNameAndMobile().first)
                    if (norm !in seenNames) {
                        merged += existing
                    }
                }
                nextTeachers = merged
            }
        }

        if (options.importStudentCounts) {
            nextStudentRows = current.studentRows.map { row ->
                val clsStudents = matchStudentsForReturnClass(row.classId, students, settings).namedStudents()
                if (clsStudents.isEmpty()) {
                    row
                } else {
                    var boys = 0
                    var girls = 0
                    var hinduB = 0
                    var hinduG = 0
                    var specB = 0
                    var specG = 0
                    clsStudents.forEach { st ->
                        val isGirl = isStudentGirl(st)
                        if (isGirl) girls++ else boys++
                        if (st.religion.trim().contains("হিন্দু")) {
                            if (isGirl) hinduG++ else hinduB++
                        }
                        if (st.isSpecialNeeds) {
                            if (isGirl) specG++ else specB++
                        }
                    }
                    row.copy(
                        boys = boys,
                        girls = girls,
                        hinduBoys = hinduB,
                        hinduGirls = hinduG,
                        specialBoys = specB,
                        specialGirls = specG
                    )
                }
            }
        }

        if (options.importLastFinalResults) {
            val rules = settings.resultRules
            nextExamRows = current.lastExamRows.map { row ->
                val clsStudents = matchStudentsForReturnClass(row.classId, students, settings).namedStudents()
                if (clsStudents.isEmpty()) {
                    row
                } else {
                    val activeTerms = ResultRulesEngine.activeTermsForClass(clsStudents, rules, settings)
                    var admittedT = 0
                    var admittedG = 0
                    var appearedT = 0
                    var appearedG = 0
                    var passedT = 0
                    var passedG = 0
                    var failedT = 0
                    var failedG = 0
                    clsStudents.forEach { st ->
                        val girl = isStudentGirl(st)
                        admittedT++
                        if (girl) admittedG++
                        val eval = ResultRulesEngine.evaluateStudent(st, rules, activeTerms, settings = settings)
                        if (eval.hasAnyData) {
                            appearedT++
                            if (girl) appearedG++
                            if (eval.isPromoted) {
                                passedT++
                                if (girl) passedG++
                            } else {
                                failedT++
                                if (girl) failedG++
                            }
                        }
                    }
                    row.copy(
                        admittedTotal = admittedT,
                        admittedGirls = admittedG,
                        appearedTotal = appearedT,
                        appearedGirls = appearedG,
                        passedTotal = passedT,
                        passedGirls = passedG,
                        failedTotal = failedT,
                        failedGirls = failedG
                    )
                }
            }
        }

        val prelim = current.copy(
            meta = nextMeta,
            teachers = nextTeachers,
            studentRows = nextStudentRows,
            lastExamRows = nextExamRows,
            updatedAtMs = System.currentTimeMillis()
        )
        return if (options.importAttendanceSummary && attendanceSummary != null && attendanceSummary.workingDays > 0) {
            AttendanceEngine.syncSummaryToMonthlyReturn(
                report = prelim,
                summary = attendanceSummary,
                students = students,
                settings = settings
            )
        } else {
            prelim
        }
    }

    private fun normalizeTeacherLookup(s: String): String =
        s.trim().lowercase().replace(Regex("\\s+"), " ")

    private fun matchStudentsForReturnClass(
        classId: String,
        students: List<Student>,
        settings: Settings
    ): List<Student> {
        val preIds = activeSchoolClasses(settings)
            .filter {
                val n = it.nameBn.lowercase()
                n.contains("প্রাক") || n.contains("শিশু") || n.contains("pre")
            }
            .map { it.id }
            .toSet()

        return when (classId) {
            "pre4" -> students.filter {
                (it.cls in preIds || it.cls == 0) &&
                    StudentProfileHelper.resolvePrePrimaryTier(it, settings) == PrePrimaryAgeTier.AGE_4_PLUS
            }
            "pre5" -> students.filter {
                (it.cls in preIds || it.cls == 0) &&
                    StudentProfileHelper.resolvePrePrimaryTier(it, settings) == PrePrimaryAgeTier.AGE_5_PLUS
            }
            "1" -> students.filter { it.cls == 1 }
            "2" -> students.filter { it.cls == 2 }
            "3" -> students.filter { it.cls == 3 }
            "4" -> students.filter { it.cls == 4 }
            "5" -> students.filter { it.cls == 5 }
            else -> emptyList()
        }
    }

    internal fun isStudentGirl(st: Student): Boolean =
        StudentProfileHelper.isStudentGirl(st)
}
