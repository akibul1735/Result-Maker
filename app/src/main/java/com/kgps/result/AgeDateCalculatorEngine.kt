package com.kgps.result

import kotlin.math.abs

enum class AgeCalcNumeralMode(val labelBn: String, val toggleShort: String) {
    BENGALI("বাংলা (১২৩)", "১২৩"),
    ENGLISH("English (123)", "123")
}

enum class AgeCalcWeekendMode(val labelBn: String) {
    FRI_SAT("শুক্র–শনি"),
    FRI_ONLY("শুক্রবার"),
    SAT_SUN("শনি–রবি"),
    NONE("বাদ নেই")
}

enum class AgeCalcTab(val labelBn: String) {
    AGE("বয়স"),
    COMPARE("তুলনা"),
    DIFF("ব্যবধান"),
    ADD_SUB("যোগ-বিয়োগ"),
    CLASS_CHECK("শ্রেণি")
}

data class ExactDateDiff(
    val start: SimpleCalendarDate,
    val end: SimpleCalendarDate,
    val swapped: Boolean,
    val years: Int,
    val months: Int,
    val days: Int,
    val totalDays: Long,
    val totalWeeks: Long,
    val remainingDaysAfterWeeks: Int,
    val totalMonths: Long,
    val approxTotalHours: Long,
    val weekendDays: Long,
    val workingDays: Long
)

data class NextBirthdayInfo(
    val date: SimpleCalendarDate,
    val daysRemaining: Long,
    val isToday: Boolean,
    val weekdayBn: String,
    val turningAge: Int
)

data class DateShiftResult(
    val baseDate: SimpleCalendarDate,
    val resultDate: SimpleCalendarDate,
    val weekdayBn: String,
    val dayDiffFromToday: Long,
    val isSubtract: Boolean
)

enum class CutoffStatus(val labelBn: String) {
    ELIGIBLE("যোগ্য"),
    TOO_YOUNG("বয়স কম"),
    TOO_OLD("বয়স বেশি")
}

data class CutoffEligibilityResult(
    val status: CutoffStatus,
    val ageAtCutoff: ExactDateDiff,
    val cutoffDate: SimpleCalendarDate,
    val earliestValidDob: SimpleCalendarDate?,
    val latestValidDob: SimpleCalendarDate,
    val daysGapFromBoundary: Long
)

data class AgeComparisonResult(
    val labelA: String,
    val labelB: String,
    val dobA: SimpleCalendarDate,
    val dobB: SimpleCalendarDate,
    val ageA: ExactDateDiff?,
    val ageB: ExactDateDiff?,
    val gap: ExactDateDiff,
    val olderIsA: Boolean?,
    val sameDay: Boolean
)

data class ClassAgeRow(
    val student: Student,
    val dob: SimpleCalendarDate?,
    val dobRaw: String,
    val age: ExactDateDiff?,
    val cutoffResult: CutoffEligibilityResult?
)

object AgeDateCalculatorEngine {

    private val MONTH_NAMES_BN = arrayOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )

    private val WEEKDAY_NAMES_BN = arrayOf(
        "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার", "রবিবার"
    )

    fun formatDigits(raw: String, mode: AgeCalcNumeralMode): String =
        if (mode == AgeCalcNumeralMode.BENGALI) bn(raw) else fromBn(raw)

    fun formatNum(value: Int, mode: AgeCalcNumeralMode): String =
        formatDigits(value.toString(), mode)

    fun formatNum(value: Long, mode: AgeCalcNumeralMode): String =
        formatDigits(value.toString(), mode)

    fun formatDateNumeric(date: SimpleCalendarDate, mode: AgeCalcNumeralMode): String =
        formatDigits(date.toAsciiDdMmYyyy(), mode)

    fun formatDateReadable(date: SimpleCalendarDate, mode: AgeCalcNumeralMode): String {
        val monthName = MONTH_NAMES_BN.getOrElse(date.month - 1) { "" }
        val dayStr = formatDigits(date.day.toString().padStart(2, '0'), mode)
        val yearStr = formatNum(date.year, mode)
        return "$dayStr $monthName $yearStr"
    }

    fun formatYmd(years: Int, months: Int, days: Int, mode: AgeCalcNumeralMode): String =
        "${formatNum(years, mode)} বছর ${formatNum(months, mode)} মাস ${formatNum(days, mode)} দিন"

    fun formatYmdCompact(years: Int, months: Int, days: Int, mode: AgeCalcNumeralMode): String =
        "${formatNum(years, mode)}ব ${formatNum(months, mode)}মা ${formatNum(days, mode)}দি"

    fun isLeapYear(year: Int): Boolean =
        year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)

    fun daysInMonth(year: Int, month: Int): Int = when (month) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapYear(year)) 29 else 28
        else -> 30
    }

    /**
     * Pure Gregorian date to epoch day (1970-01-01 -> 0), safe on Android API 24+.
     */
    fun toEpochDay(date: SimpleCalendarDate): Long {
        val y = date.year.toLong() - if (date.month <= 2) 1L else 0L
        val era = (if (y >= 0L) y else y - 399L) / 400L
        val yoe = y - era * 400L
        val m = date.month.toLong()
        val doy = (153L * (m + if (m > 2L) -3L else 9L) + 2L) / 5L + date.day.toLong() - 1L
        val doe = yoe * 365L + yoe / 4L - yoe / 100L + doy
        return era * 146097L + doe - 719468L
    }

    fun fromEpochDay(epochDay: Long): SimpleCalendarDate {
        val z = epochDay + 719468L
        val era = (if (z >= 0L) z else z - 146096L) / 146097L
        val doe = z - era * 146097L
        val yoe = (doe - doe / 1460L + doe / 36524L - doe / 146096L) / 365L
        val y = yoe + era * 400L
        val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
        val mp = (5L * doy + 2L) / 153L
        val d = doy - (153L * mp + 2L) / 5L + 1L
        val m = mp + if (mp < 10L) 3L else -9L
        val year = y + if (m <= 2L) 1L else 0L
        return SimpleCalendarDate(year.toInt(), m.toInt(), d.toInt())
    }

    /**
     * Returns ISO weekday index: 1 = Monday, ..., 5 = Friday, 6 = Saturday, 7 = Sunday.
     */
    fun weekdayIndex(date: SimpleCalendarDate): Int {
        // 1970-01-01 was Thursday (4)
        val idx = ((toEpochDay(date) + 3L) % 7L + 7L) % 7L
        return idx.toInt() + 1
    }

    fun weekdayNameBn(date: SimpleCalendarDate): String =
        WEEKDAY_NAMES_BN[weekdayIndex(date) - 1]

    fun parseFlexibleDate(raw: String): SimpleCalendarDate? {
        val ascii = fromBn(raw).trim()
        if (ascii.isEmpty()) return null
        val parts = ascii.split('/', '-', '.', ' ').map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.size != 3) return null
        val p0 = parts[0].toIntOrNull() ?: return null
        val p1 = parts[1].toIntOrNull() ?: return null
        val p2 = parts[2].toIntOrNull() ?: return null

        val (day, month, year) = when {
            parts[0].length == 4 -> Triple(p2, p1, p0) // yyyy-MM-dd
            parts[2].length == 4 -> Triple(p0, p1, p2) // dd/MM/yyyy
            else -> return null
        }
        if (year !in 1900..2150 || month !in 1..12) return null
        val maxDay = daysInMonth(year, month)
        if (day !in 1..maxDay) return null
        return SimpleCalendarDate(year, month, day)
    }

    fun isWeekend(weekdayIso: Int, mode: AgeCalcWeekendMode): Boolean = when (mode) {
        AgeCalcWeekendMode.FRI_SAT -> weekdayIso == 5 || weekdayIso == 6
        AgeCalcWeekendMode.FRI_ONLY -> weekdayIso == 5
        AgeCalcWeekendMode.SAT_SUN -> weekdayIso == 6 || weekdayIso == 7
        AgeCalcWeekendMode.NONE -> false
    }

    fun countWeekendDaysInclusive(
        startEpochDay: Long,
        endEpochDay: Long,
        mode: AgeCalcWeekendMode
    ): Long {
        if (mode == AgeCalcWeekendMode.NONE || endEpochDay < startEpochDay) return 0L
        val total = endEpochDay - startEpochDay + 1L
        val fullWeeks = total / 7L
        val weekendPerWeek = when (mode) {
            AgeCalcWeekendMode.FRI_SAT, AgeCalcWeekendMode.SAT_SUN -> 2L
            AgeCalcWeekendMode.FRI_ONLY -> 1L
            AgeCalcWeekendMode.NONE -> 0L
        }
        var count = fullWeeks * weekendPerWeek
        val remStart = startEpochDay + fullWeeks * 7L
        for (d in remStart..endEpochDay) {
            val iso = (((d + 3L) % 7L + 7L) % 7L).toInt() + 1
            if (isWeekend(iso, mode)) count++
        }
        return count
    }

    fun diffExact(
        first: SimpleCalendarDate,
        second: SimpleCalendarDate,
        weekendMode: AgeCalcWeekendMode = AgeCalcWeekendMode.FRI_SAT
    ): ExactDateDiff {
        val swapped = first > second
        val start = if (swapped) second else first
        val end = if (swapped) first else second

        var years = end.year - start.year
        var months = end.month - start.month
        var days = end.day - start.day

        var borrowYear = end.year
        var borrowMonth = end.month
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

        val startEp = toEpochDay(start)
        val endEp = toEpochDay(end)
        val totalDays = (endEp - startEp).coerceAtLeast(0L)
        val totalWeeks = totalDays / 7L
        val remDays = (totalDays % 7L).toInt()
        val totalMonths = (years.toLong() * 12L) + months.toLong()
        val weekendDays = if (totalDays == 0L) 0L else countWeekendDaysInclusive(startEp, endEp - 1L, weekendMode)
        val workingDays = (totalDays - weekendDays).coerceAtLeast(0L)

        return ExactDateDiff(
            start = start,
            end = end,
            swapped = swapped,
            years = years.coerceAtLeast(0),
            months = months.coerceAtLeast(0),
            days = days.coerceAtLeast(0),
            totalDays = totalDays,
            totalWeeks = totalWeeks,
            remainingDaysAfterWeeks = remDays,
            totalMonths = totalMonths,
            approxTotalHours = totalDays * 24L,
            weekendDays = weekendDays,
            workingDays = workingDays
        )
    }

    fun nextBirthday(dob: SimpleCalendarDate, asOf: SimpleCalendarDate): NextBirthdayInfo {
        fun safeBirthdayInYear(year: Int): SimpleCalendarDate {
            val maxD = daysInMonth(year, dob.month)
            return SimpleCalendarDate(year, dob.month, dob.day.coerceAtMost(maxD))
        }
        val thisYearBday = safeBirthdayInYear(asOf.year)
        val asOfEp = toEpochDay(asOf)
        val targetDate = when {
            thisYearBday == asOf -> thisYearBday
            thisYearBday > asOf -> thisYearBday
            else -> safeBirthdayInYear(asOf.year + 1)
        }
        val daysLeft = (toEpochDay(targetDate) - asOfEp).coerceAtLeast(0L)
        val turningAge = (targetDate.year - dob.year).coerceAtLeast(0)
        return NextBirthdayInfo(
            date = targetDate,
            daysRemaining = daysLeft,
            isToday = daysLeft == 0L,
            weekdayBn = weekdayNameBn(targetDate),
            turningAge = turningAge
        )
    }

    fun addYearsMonthsClamped(base: SimpleCalendarDate, deltaYears: Int, deltaMonths: Int): SimpleCalendarDate {
        val totalMonths = base.year.toLong() * 12L + (base.month - 1).toLong() + deltaYears.toLong() * 12L + deltaMonths.toLong()
        val targetYear = Math.floorDiv(totalMonths, 12L).toInt().coerceIn(1900, 2150)
        val targetMonth = (Math.floorMod(totalMonths, 12L).toInt() + 1).coerceIn(1, 12)
        val safeDay = base.day.coerceAtMost(daysInMonth(targetYear, targetMonth))
        return SimpleCalendarDate(targetYear, targetMonth, safeDay)
    }

    fun shiftDate(
        base: SimpleCalendarDate,
        years: Int,
        months: Int,
        weeks: Int,
        days: Int,
        subtract: Boolean,
        today: SimpleCalendarDate = StudentProfileHelper.todayLocalDate()
    ): DateShiftResult {
        val sign = if (subtract) -1 else 1
        val afterYM = addYearsMonthsClamped(base, sign * years, sign * months)
        val totalDayDelta = sign.toLong() * (weeks.toLong() * 7L + days.toLong())
        val shifted = fromEpochDay(toEpochDay(afterYM) + totalDayDelta)
        val safeResult = shifted.copy(year = shifted.year.coerceIn(1900, 2150))
        val diffFromToday = toEpochDay(safeResult) - toEpochDay(today)
        return DateShiftResult(
            baseDate = base,
            resultDate = safeResult,
            weekdayBn = weekdayNameBn(safeResult),
            dayDiffFromToday = diffFromToday,
            isSubtract = subtract
        )
    }

    fun checkCutoffAge(
        dob: SimpleCalendarDate,
        cutoffDate: SimpleCalendarDate,
        minYears: Int,
        minMonths: Int = 0,
        maxYears: Int? = null,
        maxMonths: Int = 0
    ): CutoffEligibilityResult {
        val safeMinY = minYears.coerceAtLeast(0)
        val safeMinM = minMonths.coerceIn(0, 11)
        val latestValidDob = addYearsMonthsClamped(cutoffDate, -safeMinY, -safeMinM)
        val earliestValidDob = maxYears?.let { my ->
            val safeMaxY = my.coerceAtLeast(safeMinY)
            val safeMaxM = maxMonths.coerceIn(0, 11)
            addYearsMonthsClamped(cutoffDate, -safeMaxY, -safeMaxM)
        }
        val ageDiff = diffExact(dob, cutoffDate)
        val dobEp = toEpochDay(dob)
        val latestEp = toEpochDay(latestValidDob)
        val earliestEp = earliestValidDob?.let { toEpochDay(it) }

        return when {
            dob > cutoffDate || dobEp > latestEp -> CutoffEligibilityResult(
                status = CutoffStatus.TOO_YOUNG,
                ageAtCutoff = ageDiff,
                cutoffDate = cutoffDate,
                earliestValidDob = earliestValidDob,
                latestValidDob = latestValidDob,
                daysGapFromBoundary = abs(dobEp - latestEp)
            )
            earliestEp != null && dobEp < earliestEp -> CutoffEligibilityResult(
                status = CutoffStatus.TOO_OLD,
                ageAtCutoff = ageDiff,
                cutoffDate = cutoffDate,
                earliestValidDob = earliestValidDob,
                latestValidDob = latestValidDob,
                daysGapFromBoundary = abs(earliestEp - dobEp)
            )
            else -> CutoffEligibilityResult(
                status = CutoffStatus.ELIGIBLE,
                ageAtCutoff = ageDiff,
                cutoffDate = cutoffDate,
                earliestValidDob = earliestValidDob,
                latestValidDob = latestValidDob,
                daysGapFromBoundary = 0L
            )
        }
    }

    fun compareAges(
        dobA: SimpleCalendarDate,
        labelA: String,
        dobB: SimpleCalendarDate,
        labelB: String,
        asOf: SimpleCalendarDate
    ): AgeComparisonResult {
        val gap = diffExact(dobA, dobB)
        val sameDay = dobA == dobB
        val olderIsA = when {
            sameDay -> null
            dobA < dobB -> true
            else -> false
        }
        return AgeComparisonResult(
            labelA = labelA,
            labelB = labelB,
            dobA = dobA,
            dobB = dobB,
            ageA = if (dobA <= asOf) diffExact(dobA, asOf) else null,
            ageB = if (dobB <= asOf) diffExact(dobB, asOf) else null,
            gap = gap,
            olderIsA = olderIsA,
            sameDay = sameDay
        )
    }

    fun buildClassAgeReport(
        students: List<Student>,
        settings: Settings,
        classId: Int?,
        cutoffDate: SimpleCalendarDate,
        minYears: Int,
        minMonths: Int,
        maxYears: Int?,
        maxMonths: Int,
        useCutoffCheck: Boolean,
        sortMode: Int // 0 = roll, 1 = oldest first, 2 = youngest first
    ): List<ClassAgeRow> {
        val filtered = students.filter { classId == null || it.cls == classId }
        val rows = filtered.map { st ->
            val rawDob = StudentProfileHelper.resolveDob(st, settings)
            val parsedDob = parseFlexibleDate(rawDob)
            val age = if (parsedDob != null && parsedDob <= cutoffDate) diffExact(parsedDob, cutoffDate) else null
            val cutoff = if (parsedDob != null && useCutoffCheck) {
                checkCutoffAge(parsedDob, cutoffDate, minYears, minMonths, maxYears, maxMonths)
            } else null
            ClassAgeRow(st, parsedDob, rawDob, age, cutoff)
        }
        return when (sortMode) {
            1 -> rows.sortedWith(compareBy<ClassAgeRow> { it.dob == null }.thenBy { it.dob?.let(::toEpochDay) ?: Long.MAX_VALUE }.thenBy { it.student.roll })
            2 -> rows.sortedWith(compareBy<ClassAgeRow> { it.dob == null }.thenByDescending { it.dob?.let(::toEpochDay) ?: Long.MIN_VALUE }.thenBy { it.student.roll })
            else -> rows.sortedWith(compareBy<ClassAgeRow>({ classSortOrder(it.student.cls, settings) }, { it.student.roll }, { it.student.name }))
        }
    }

    fun formatAgeSummaryText(
        subjectLabel: String,
        dob: SimpleCalendarDate,
        asOf: SimpleCalendarDate,
        diff: ExactDateDiff,
        nextBday: NextBirthdayInfo,
        cutoff: CutoffEligibilityResult?,
        mode: AgeCalcNumeralMode
    ): String = buildString {
        if (subjectLabel.isNotBlank()) appendLine("নাম: $subjectLabel")
        appendLine("জন্মতারিখ: ${formatDateReadable(dob, mode)} (${weekdayNameBn(dob)})")
        appendLine("হিসাবের তারিখ: ${formatDateReadable(asOf, mode)}")
        appendLine("বয়স: ${formatYmd(diff.years, diff.months, diff.days, mode)}")
        appendLine("মোট দিন: ${formatNum(diff.totalDays, mode)} দিন (${formatNum(diff.totalWeeks, mode)} সপ্তাহ ${formatNum(diff.remainingDaysAfterWeeks, mode)} দিন)")
        if (nextBday.isToday) {
            appendLine("আজ শুভ জন্মদিন! (${formatNum(nextBday.turningAge, mode)} বছর)")
        } else {
            appendLine("পরবর্তী জন্মদিন: ${formatDateReadable(nextBday.date, mode)} (${formatNum(nextBday.daysRemaining, mode)} দিন বাকি)")
        }
        if (cutoff != null) {
            appendLine("বয়স সীমা যাচাই (${formatDateNumeric(cutoff.cutoffDate, mode)}): ${cutoff.status.labelBn}")
        }
    }.trim()

    fun formatCompareSummaryText(res: AgeComparisonResult, asOf: SimpleCalendarDate, mode: AgeCalcNumeralMode): String = buildString {
        appendLine("বয়সের তুলনা (${formatDateNumeric(asOf, mode)} অনুযায়ী)")
        appendLine("${res.labelA}: ${formatDateNumeric(res.dobA, mode)}" + (res.ageA?.let { " — ${formatYmd(it.years, it.months, it.days, mode)}" } ?: ""))
        appendLine("${res.labelB}: ${formatDateNumeric(res.dobB, mode)}" + (res.ageB?.let { " — ${formatYmd(it.years, it.months, it.days, mode)}" } ?: ""))
        if (res.sameDay) {
            appendLine("ফলাফল: দুজনের জন্মতারিখ একই দিন")
        } else {
            val olderName = if (res.olderIsA == true) res.labelA else res.labelB
            appendLine("$olderName বড়: ${formatYmd(res.gap.years, res.gap.months, res.gap.days, mode)} (${formatNum(res.gap.totalDays, mode)} দিন)")
        }
    }.trim()

    fun formatDiffSummaryText(diff: ExactDateDiff, weekendMode: AgeCalcWeekendMode, mode: AgeCalcNumeralMode): String = buildString {
        appendLine("দুই তারিখের ব্যবধান")
        appendLine("থেকে: ${formatDateReadable(diff.start, mode)} (${weekdayNameBn(diff.start)})")
        appendLine("পর্যন্ত: ${formatDateReadable(diff.end, mode)} (${weekdayNameBn(diff.end)})")
        appendLine("ব্যবধান: ${formatYmd(diff.years, diff.months, diff.days, mode)}")
        appendLine("মোট দিন: ${formatNum(diff.totalDays, mode)} দিন (${formatNum(diff.totalWeeks, mode)} সপ্তাহ ${formatNum(diff.remainingDaysAfterWeeks, mode)} দিন)")
        if (weekendMode != AgeCalcWeekendMode.NONE) {
            appendLine("কর্মদিবস: ${formatNum(diff.workingDays, mode)} দিন · ছুটি (${weekendMode.labelBn}): ${formatNum(diff.weekendDays, mode)} দিন")
        }
    }.trim()

    fun formatShiftSummaryText(
        res: DateShiftResult,
        years: Int,
        months: Int,
        weeks: Int,
        days: Int,
        mode: AgeCalcNumeralMode
    ): String = buildString {
        val op = if (res.isSubtract) "বিয়োগ" else "যোগ"
        val parts = buildList {
            if (years > 0) add("${formatNum(years, mode)} বছর")
            if (months > 0) add("${formatNum(months, mode)} মাস")
            if (weeks > 0) add("${formatNum(weeks, mode)} সপ্তাহ")
            if (days > 0) add("${formatNum(days, mode)} দিন")
        }.joinToString(" ").ifBlank { "${formatNum(0, mode)} দিন" }
        appendLine("তারিখ $op হিসাব")
        appendLine("শুরুর তারিখ: ${formatDateReadable(res.baseDate, mode)}")
        appendLine("$op: $parts")
        appendLine("ফলাফল: ${formatDateReadable(res.resultDate, mode)} (${res.weekdayBn})")
    }.trim()
}
