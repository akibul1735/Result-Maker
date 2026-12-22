package com.kgps.result

import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import kotlin.math.roundToInt

object AttendanceEngine {

    private val WEEKDAYS_BN = mapOf(
        Calendar.SUNDAY to "রবি",
        Calendar.MONDAY to "সোম",
        Calendar.TUESDAY to "মঙ্গল",
        Calendar.WEDNESDAY to "বুধ",
        Calendar.THURSDAY to "বৃহঃ",
        Calendar.FRIDAY to "শুক্র",
        Calendar.SATURDAY to "শনি"
    )

    fun weekdayShortBn(year: Int, month: Int, day: Int): String {
        val cal = GregorianCalendar(year, (month - 1).coerceIn(0, 11), day.coerceIn(1, 31))
        return WEEKDAYS_BN[cal.get(Calendar.DAY_OF_WEEK)].orEmpty()
    }

    fun parseIsoDate(dateIso: String): Triple<Int, Int, Int>? {
        val parts = dateIso.trim().split('-')
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (y !in 2000..2100 || m !in 1..12) return null
        val maxDay = daysInGregorianMonth(y, m)
        if (d !in 1..maxDay) return null
        return Triple(y, m, d)
    }

    private fun civilToEpochDay(y: Int, m: Int, d: Int): Int {
        val yr = y - if (m <= 2) 1 else 0
        val era = (if (yr >= 0) yr else yr - 399) / 400
        val yoe = yr - era * 400
        val doy = (153 * (m + if (m > 2) -3 else 9) + 2) / 5 + d - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097 + doe - 719468
    }

    private fun epochDayToCivil(z: Int): Triple<Int, Int, Int> {
        val zShifted = z + 719468
        val era = (if (zShifted >= 0) zShifted else zShifted - 146096) / 146097
        val doe = zShifted - era * 146097
        val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
        val y = yoe + era * 400
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val d = doy - (153 * mp + 2) / 5 + 1
        val m = mp + if (mp < 10) 3 else -9
        return Triple(y + if (m <= 2) 1 else 0, m, d)
    }

    private val EPOCH_DAY_MIN = civilToEpochDay(2020, 1, 1)
    private val EPOCH_DAY_MAX = civilToEpochDay(2050, 12, 31)
    val DAY_PAGER_TOTAL_DAYS: Int = (EPOCH_DAY_MAX - EPOCH_DAY_MIN) + 1

    fun dayIndexForIsoDate(dateIso: String): Int {
        val parsed = parseIsoDate(dateIso) ?: return 0
        val idx = civilToEpochDay(parsed.first, parsed.second, parsed.third) - EPOCH_DAY_MIN
        return idx.coerceIn(0, DAY_PAGER_TOTAL_DAYS - 1)
    }

    fun isoDateForDayIndex(index: Int): String {
        val clamped = index.coerceIn(0, DAY_PAGER_TOTAL_DAYS - 1)
        val (y, m, d) = epochDayToCivil(EPOCH_DAY_MIN + clamped)
        return returnIsoDateKey(y, m, d)
    }

    fun formatPercentBn(value: Double): String {
        val clamped = if (value.isFinite()) value.coerceIn(0.0, 100.0) else 0.0
        val rounded = (clamped * 10.0).roundToInt() / 10.0
        return bn(String.format(Locale.US, "%.1f", rounded)) + "%"
    }

    fun formatDecimal1Bn(value: Double): String {
        val safe = if (value.isFinite()) value.coerceAtLeast(0.0) else 0.0
        val rounded = (safe * 10.0).roundToInt() / 10.0
        return bn(String.format(Locale.US, "%.1f", rounded))
    }

    fun formatCountBn(value: Int): String = bn(value.coerceAtLeast(0).toString())

    fun bucketsFor(settings: Settings): List<AttendanceBucketDef> {
        val preId = prePrimaryClassIdFor(settings.customClasses)
        val core = listOf(
            AttendanceBucketDef(
                id = "pre4",
                labelBn = "প্রাক প্রাথমিক ৪+",
                shortBn = "প্রাক ৪+",
                classId = preId,
                prePrimaryTier = PrePrimaryAgeTier.AGE_4_PLUS,
                isCore = true
            ),
            AttendanceBucketDef(
                id = "pre5",
                labelBn = "প্রাক প্রাথমিক ৫+",
                shortBn = "প্রাক ৫+",
                classId = preId,
                prePrimaryTier = PrePrimaryAgeTier.AGE_5_PLUS,
                isCore = true
            ),
            AttendanceBucketDef("1", "১ম", "১ম", classId = 1, isCore = true),
            AttendanceBucketDef("2", "২য়", "২য়", classId = 2, isCore = true),
            AttendanceBucketDef("3", "৩য়", "৩য়", classId = 3, isCore = true),
            AttendanceBucketDef("4", "৪র্থ", "৪র্থ", classId = 4, isCore = true),
            AttendanceBucketDef("5", "৫ম", "৫ম", classId = 5, isCore = true)
        )
        val custom = trueCustomClasses(settings.customClasses).map { cc ->
            AttendanceBucketDef(
                id = "c_${cc.id}",
                labelBn = cc.nameBn.trim(),
                shortBn = cc.shortBn.trim().ifBlank { cc.nameBn.trim() },
                classId = cc.id,
                prePrimaryTier = null,
                isCore = false
            )
        }
        return core + custom
    }

    fun studentsForBucket(
        bucket: AttendanceBucketDef,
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

        val matched = when (bucket.id) {
            "pre4" -> students.filter {
                (it.cls in preIds || it.cls == 0) &&
                    StudentProfileHelper.resolvePrePrimaryTier(it, settings) == PrePrimaryAgeTier.AGE_4_PLUS
            }
            "pre5" -> students.filter {
                (it.cls in preIds || it.cls == 0) &&
                    StudentProfileHelper.resolvePrePrimaryTier(it, settings) == PrePrimaryAgeTier.AGE_5_PLUS
            }
            else -> students.filter { it.cls == bucket.classId }
        }
        return matched.sortedWith(compareBy<Student>({ if (it.roll > 0) it.roll else Int.MAX_VALUE }, { it.name }))
    }

    fun splitBoysGirls(students: List<Student>, settings: Settings): AttendanceMetricTriple {
        var boys = 0
        var girls = 0
        students.forEach { st ->
            if (!st.hasName) return@forEach
            if (StudentProfileHelper.isStudentGirl(st, settings)) girls++ else boys++
        }
        return AttendanceMetricTriple(boys = boys, girls = girls)
    }

    fun resolveStudentWiseCounts(
        record: DailyClassAttendanceRecord?,
        enrolledStudents: List<Student>,
        settings: Settings
    ): AttendanceMetricTriple? {
        if (record == null || !record.hasStudentWiseData) return null
        val namedEnrolled = enrolledStudents.namedStudents()
        val byId = namedEnrolled.associateBy { it.id }
        var boys = 0
        var girls = 0
        record.presentStudentIds.forEach { sid ->
            val st = byId[sid]
            if (st != null) {
                if (StudentProfileHelper.isStudentGirl(st, settings)) girls++ else boys++
            }
        }
        return if (namedEnrolled.isEmpty() && record.mode == AttendanceEntryMode.STUDENT_WISE && (record.presentBoys > 0 || record.presentGirls > 0)) {
            AttendanceMetricTriple(boys = record.presentBoys.coerceAtLeast(0), girls = record.presentGirls.coerceAtLeast(0))
        } else {
            AttendanceMetricTriple(boys = boys, girls = girls)
        }
    }

    fun resolveSummaryTotalCounts(record: DailyClassAttendanceRecord?): AttendanceMetricTriple? {
        if (record == null || !record.hasSummaryTotalData) return null
        val b = (record.summaryBoys ?: if (record.mode == AttendanceEntryMode.SUMMARY_TOTAL) record.presentBoys else 0).coerceAtLeast(0)
        val g = (record.summaryGirls ?: if (record.mode == AttendanceEntryMode.SUMMARY_TOTAL) record.presentGirls else 0).coerceAtLeast(0)
        return AttendanceMetricTriple(boys = b, girls = g)
    }

    fun resolveConflictInfo(
        record: DailyClassAttendanceRecord?,
        enrolledStudents: List<Student>,
        settings: Settings
    ): AttendanceModeConflictInfo? {
        if (record == null) return null
        val hasSw = record.hasStudentWiseData
        val hasSum = record.hasSummaryTotalData
        if (!hasSw && !hasSum) return null
        return AttendanceModeConflictInfo(
            activeMode = record.mode,
            hasStudentWiseData = hasSw,
            hasSummaryTotalData = hasSum,
            studentWiseCounts = resolveStudentWiseCounts(record, enrolledStudents, settings),
            summaryCounts = resolveSummaryTotalCounts(record)
        )
    }

    fun resolveRecordPresentCounts(
        record: DailyClassAttendanceRecord?,
        enrolledStudents: List<Student>,
        settings: Settings
    ): AttendanceMetricTriple {
        if (record == null) return AttendanceMetricTriple()
        return when (record.mode) {
            AttendanceEntryMode.STUDENT_WISE ->
                resolveStudentWiseCounts(record, enrolledStudents, settings) ?: AttendanceMetricTriple()
            AttendanceEntryMode.SUMMARY_TOTAL ->
                resolveSummaryTotalCounts(record) ?: AttendanceMetricTriple(
                    boys = record.presentBoys.coerceAtLeast(0),
                    girls = record.presentGirls.coerceAtLeast(0)
                )
        }
    }

    fun mergeWithExistingRecord(
        incoming: DailyClassAttendanceRecord,
        existing: DailyClassAttendanceRecord?
    ): DailyClassAttendanceRecord {
        if (existing == null) return incoming
        return when (incoming.mode) {
            AttendanceEntryMode.SUMMARY_TOTAL -> {
                val keepStudentIds = if (incoming.presentStudentIds.isNotEmpty() || incoming.absentStudentIds.isNotEmpty()) {
                    incoming.presentStudentIds to incoming.absentStudentIds
                } else {
                    existing.presentStudentIds to existing.absentStudentIds
                }
                val keepSwTs = maxOf(incoming.studentWiseUpdatedAtMs, existing.studentWiseUpdatedAtMs).let {
                    if (it > 0L) it else if (existing.hasStudentWiseData) existing.updatedAtMs else 0L
                }
                val sBoys = (incoming.summaryBoys ?: incoming.presentBoys).coerceAtLeast(0)
                val sGirls = (incoming.summaryGirls ?: incoming.presentGirls).coerceAtLeast(0)
                val sumTs = if (incoming.summaryUpdatedAtMs > 0L) incoming.summaryUpdatedAtMs else incoming.updatedAtMs
                incoming.copy(
                    presentStudentIds = keepStudentIds.first,
                    absentStudentIds = keepStudentIds.second,
                    presentBoys = sBoys,
                    presentGirls = sGirls,
                    summaryBoys = sBoys,
                    summaryGirls = sGirls,
                    summaryUpdatedAtMs = sumTs,
                    studentWiseUpdatedAtMs = keepSwTs
                )
            }
            AttendanceEntryMode.STUDENT_WISE -> {
                val keepSumBoys = incoming.summaryBoys ?: existing.summaryBoys ?: if (existing.mode == AttendanceEntryMode.SUMMARY_TOTAL) existing.presentBoys else null
                val keepSumGirls = incoming.summaryGirls ?: existing.summaryGirls ?: if (existing.mode == AttendanceEntryMode.SUMMARY_TOTAL) existing.presentGirls else null
                val keepSumTs = maxOf(incoming.summaryUpdatedAtMs, existing.summaryUpdatedAtMs).let {
                    if (it > 0L) it else if (existing.mode == AttendanceEntryMode.SUMMARY_TOTAL) existing.updatedAtMs else 0L
                }
                val swTs = if (incoming.studentWiseUpdatedAtMs > 0L) incoming.studentWiseUpdatedAtMs else incoming.updatedAtMs
                incoming.copy(
                    summaryBoys = keepSumBoys,
                    summaryGirls = keepSumGirls,
                    summaryUpdatedAtMs = keepSumTs,
                    studentWiseUpdatedAtMs = swTs
                )
            }
        }
    }

    fun buildStudentWiseRecord(
        dateIso: String,
        bucketId: String,
        enrolledStudents: List<Student>,
        presentStudentIds: Set<String>,
        settings: Settings,
        note: String = "",
        nowMs: Long = System.currentTimeMillis(),
        existingRecord: DailyClassAttendanceRecord? = null
    ): DailyClassAttendanceRecord {
        val namedEnrolled = enrolledStudents.namedStudents()
        val validIds = namedEnrolled.map { it.id }.toSet()
        val normalizedPresent = presentStudentIds.intersect(validIds)
        val normalizedAbsent = validIds - normalizedPresent
        var boys = 0
        var girls = 0
        namedEnrolled.forEach { st ->
            if (st.id in normalizedPresent) {
                if (StudentProfileHelper.isStudentGirl(st, settings)) girls++ else boys++
            }
        }
        val built = DailyClassAttendanceRecord(
            dateIso = dateIso,
            bucketId = bucketId,
            mode = AttendanceEntryMode.STUDENT_WISE,
            presentStudentIds = normalizedPresent,
            absentStudentIds = normalizedAbsent,
            presentBoys = boys,
            presentGirls = girls,
            note = note.trim(),
            updatedAtMs = nowMs,
            studentWiseUpdatedAtMs = nowMs
        )
        return mergeWithExistingRecord(built, existingRecord)
    }

    fun buildSummaryTotalRecord(
        dateIso: String,
        bucketId: String,
        presentBoys: Int,
        presentGirls: Int,
        enrolledBoysOverride: Int? = null,
        enrolledGirlsOverride: Int? = null,
        note: String = "",
        nowMs: Long = System.currentTimeMillis(),
        existingRecord: DailyClassAttendanceRecord? = null
    ): DailyClassAttendanceRecord {
        val safeBoys = presentBoys.coerceAtLeast(0)
        val safeGirls = presentGirls.coerceAtLeast(0)
        val built = DailyClassAttendanceRecord(
            dateIso = dateIso,
            bucketId = bucketId,
            mode = AttendanceEntryMode.SUMMARY_TOTAL,
            presentStudentIds = emptySet(),
            absentStudentIds = emptySet(),
            presentBoys = safeBoys,
            presentGirls = safeGirls,
            enrolledBoysOverride = enrolledBoysOverride?.coerceAtLeast(0),
            enrolledGirlsOverride = enrolledGirlsOverride?.coerceAtLeast(0),
            note = note.trim(),
            updatedAtMs = nowMs,
            summaryBoys = safeBoys,
            summaryGirls = safeGirls,
            summaryUpdatedAtMs = nowMs
        )
        return mergeWithExistingRecord(built, existingRecord)
    }

    fun resolveMonthlySummary(
        year: Int,
        month: Int,
        monthFile: MonthlyAttendanceFile,
        students: List<Student>,
        settings: Settings,
        includeEmptyCustomBuckets: Boolean = false
    ): AttendanceMonthReportSummary {
        val monthPrefix = "%04d-%02d-".format(year.coerceIn(2000, 2100), month.coerceIn(1, 12))
        val monthRecordsByDate = monthFile.records
            .filterKeys { it.startsWith(monthPrefix) }
            .toSortedMap()

        val allBuckets = bucketsFor(settings)
        val bucketsToRender = allBuckets.filter { b ->
            if (b.isCore || includeEmptyCustomBuckets) {
                true
            } else {
                studentsForBucket(b, students, settings).isNotEmpty() ||
                    monthRecordsByDate.values.any { dayMap -> b.id in dayMap }
            }
        }

        val distinctWorkingDates = monthRecordsByDate.entries
            .filter { (_, dayMap) -> dayMap.isNotEmpty() }
            .map { it.key }
            .sorted()

        val classRows = bucketsToRender.map { bucket ->
            val bucketStudents = studentsForBucket(bucket, students, settings)
            val rosterEnrolled = splitBoysGirls(bucketStudents, settings)
            val studentById = bucketStudents.associateBy { it.id }

            // এই শ্রেণিতে সর্বশেষ কাস্টম ভর্তি ওভাররাইড (যদি রোস্টার শূন্য হয় এবং SUMMARY_TOTAL এন্ট্রিতে ওভাররাইড দেওয়া থাকে)
            val latestOverrideRec = monthRecordsByDate.values
                .mapNotNull { it[bucket.id] }
                .lastOrNull { it.mode == AttendanceEntryMode.SUMMARY_TOTAL && (it.enrolledBoysOverride != null || it.enrolledGirlsOverride != null) }

            val effectiveEnrolled = if (rosterEnrolled.total > 0) {
                rosterEnrolled
            } else if (latestOverrideRec != null) {
                AttendanceMetricTriple(
                    boys = latestOverrideRec.enrolledBoysOverride ?: 0,
                    girls = latestOverrideRec.enrolledGirlsOverride ?: 0
                )
            } else {
                rosterEnrolled
            }

            var sumBoys = 0
            var sumGirls = 0
            val dailyItems = mutableListOf<AttendanceDailyDrilldownItem>()

            monthRecordsByDate.forEach { (dateIso, dayMap) ->
                val rec = dayMap[bucket.id] ?: return@forEach
                val triple = parseIsoDate(dateIso) ?: return@forEach
                val dayEnrolled = if (rosterEnrolled.total > 0) {
                    rosterEnrolled
                } else if (rec.enrolledBoysOverride != null || rec.enrolledGirlsOverride != null) {
                    AttendanceMetricTriple(
                        boys = rec.enrolledBoysOverride ?: 0,
                        girls = rec.enrolledGirlsOverride ?: 0
                    )
                } else {
                    effectiveEnrolled
                }
                val presentCounts = resolveRecordPresentCounts(rec, bucketStudents, settings)
                sumBoys += presentCounts.boys
                sumGirls += presentCounts.girls

                val absentNames = if (rec.hasStudentWiseData) {
                    bucketStudents
                        .filter { it.hasName && it.id !in rec.presentStudentIds }
                        .map { st ->
                            val r = if (st.roll > 0) "${bn(st.roll.toString())}. " else ""
                            "$r${st.name.trim()}"
                        }
                } else {
                    emptyList()
                }
                val conflictInfo = resolveConflictInfo(rec, bucketStudents, settings)

                dailyItems += AttendanceDailyDrilldownItem(
                    dateIso = dateIso,
                    dayOfMonth = triple.third,
                    dateLabelBn = formatIsoDateBn(triple.first, triple.second, triple.third),
                    weekdayBn = weekdayShortBn(triple.first, triple.second, triple.third),
                    mode = rec.mode,
                    enrolled = dayEnrolled,
                    present = presentCounts,
                    absentStudentNames = absentNames,
                    note = rec.note,
                    conflict = conflictInfo
                )
            }

            val classWorkingDays = dailyItems.size
            val totalPresent = AttendanceMetricTriple(boys = sumBoys, girls = sumGirls)
            val avgBoys = if (classWorkingDays > 0) sumBoys.toDouble() / classWorkingDays else 0.0
            val avgGirls = if (classWorkingDays > 0) sumGirls.toDouble() / classWorkingDays else 0.0
            val avgTotal = if (classWorkingDays > 0) totalPresent.total.toDouble() / classWorkingDays else 0.0

            val rateBoys = if (effectiveEnrolled.boys > 0 && classWorkingDays > 0) {
                ((avgBoys / effectiveEnrolled.boys.toDouble()) * 100.0).coerceIn(0.0, 100.0)
            } else 0.0
            val rateGirls = if (effectiveEnrolled.girls > 0 && classWorkingDays > 0) {
                ((avgGirls / effectiveEnrolled.girls.toDouble()) * 100.0).coerceIn(0.0, 100.0)
            } else 0.0
            val rateTotal = if (effectiveEnrolled.total > 0 && classWorkingDays > 0) {
                ((avgTotal / effectiveEnrolled.total.toDouble()) * 100.0).coerceIn(0.0, 100.0)
            } else 0.0

            AttendanceClassMonthlySummary(
                bucket = bucket,
                enrolled = effectiveEnrolled,
                totalPresent = totalPresent,
                workingDays = classWorkingDays,
                avgPresent = AttendanceAvgTriple(boys = avgBoys, girls = avgGirls, total = avgTotal),
                ratePct = AttendanceRateTriple(boysPct = rateBoys, girlsPct = rateGirls, totalPct = rateTotal),
                dailyItems = dailyItems
            )
        }

        val totalEnrolledBoys = classRows.sumOf { it.enrolled.boys }
        val totalEnrolledGirls = classRows.sumOf { it.enrolled.girls }
        val totalEnrolled = AttendanceMetricTriple(boys = totalEnrolledBoys, girls = totalEnrolledGirls)

        val totalPresentBoys = classRows.sumOf { it.totalPresent.boys }
        val totalPresentGirls = classRows.sumOf { it.totalPresent.girls }
        val totalPresentSum = AttendanceMetricTriple(boys = totalPresentBoys, girls = totalPresentGirls)

        val schoolWorkingDays = distinctWorkingDates.size
        val grandAvgBoys = if (schoolWorkingDays > 0) totalPresentBoys.toDouble() / schoolWorkingDays else 0.0
        val grandAvgGirls = if (schoolWorkingDays > 0) totalPresentGirls.toDouble() / schoolWorkingDays else 0.0
        val grandAvgTotal = if (schoolWorkingDays > 0) totalPresentSum.total.toDouble() / schoolWorkingDays else 0.0

        val grandRateBoys = if (totalEnrolled.boys > 0 && schoolWorkingDays > 0) {
            ((grandAvgBoys / totalEnrolled.boys.toDouble()) * 100.0).coerceIn(0.0, 100.0)
        } else 0.0
        val grandRateGirls = if (totalEnrolled.girls > 0 && schoolWorkingDays > 0) {
            ((grandAvgGirls / totalEnrolled.girls.toDouble()) * 100.0).coerceIn(0.0, 100.0)
        } else 0.0
        val grandRateTotal = if (totalEnrolled.total > 0 && schoolWorkingDays > 0) {
            ((grandAvgTotal / totalEnrolled.total.toDouble()) * 100.0).coerceIn(0.0, 100.0)
        } else 0.0

        val dailySummaries = distinctWorkingDates.mapNotNull { dateIso ->
            val triple = parseIsoDate(dateIso) ?: return@mapNotNull null
            val dayMap = monthRecordsByDate[dateIso].orEmpty()
            var pBoys = 0
            var pGirls = 0
            var dayEnrolledTotal = 0
            classRows.forEach { cr ->
                val rec = dayMap[cr.bucket.id]
                if (rec != null) {
                    val bucketStudents = studentsForBucket(cr.bucket, students, settings)
                    val counts = resolveRecordPresentCounts(rec, bucketStudents, settings)
                    pBoys += counts.boys
                    pGirls += counts.girls
                }
                dayEnrolledTotal += cr.enrolled.total
            }
            val pTotal = pBoys + pGirls
            val pct = if (dayEnrolledTotal > 0) ((pTotal.toDouble() / dayEnrolledTotal.toDouble()) * 100.0).coerceIn(0.0, 100.0) else 0.0
            AttendanceDailySchoolSummary(
                dateIso = dateIso,
                dayOfMonth = triple.third,
                dateLabelBn = formatIsoDateBn(triple.first, triple.second, triple.third),
                weekdayBn = weekdayShortBn(triple.first, triple.second, triple.third),
                classesEnteredCount = dayMap.size,
                enrolledTotal = dayEnrolledTotal,
                present = AttendanceMetricTriple(boys = pBoys, girls = pGirls),
                ratePct = pct
            )
        }

        val monthTitleBn = "${returnMonthNameBn(month)} ${bn(year.toString())}"
        return AttendanceMonthReportSummary(
            year = year,
            month = month,
            monthTitleBn = monthTitleBn,
            workingDays = schoolWorkingDays,
            totalEnrolled = totalEnrolled,
            totalPresentSum = totalPresentSum,
            avgPresent = AttendanceAvgTriple(boys = grandAvgBoys, girls = grandAvgGirls, total = grandAvgTotal),
            avgRatePct = AttendanceRateTriple(boysPct = grandRateBoys, girlsPct = grandRateGirls, totalPct = grandRateTotal),
            classRows = classRows,
            dailySummaries = dailySummaries
        )
    }

    /**
     * হাজিরার মাসিক ফলাফল ওই মাসের মাসিক রিটার্ন রিপোর্টে (ছাত্র-ছাত্রী সংখ্যা ও মাসিক উপস্থিতি যোগফল) সিঙ্ক করে।
     */
    fun syncSummaryToMonthlyReturn(
        report: MonthlyReturnReport,
        summary: AttendanceMonthReportSummary,
        students: List<Student>,
        settings: Settings
    ): MonthlyReturnReport {
        val byBucketId = summary.classRows.associateBy { it.bucket.id }
        val nextRows = report.studentRows.map { row ->
            val attRow = byBucketId[row.classId] ?: return@map row
            val bucketStudents = studentsForBucket(attRow.bucket, students, settings).namedStudents()
            var hinduB = row.hinduBoys
            var hinduG = row.hinduGirls
            var specB = row.specialBoys
            var specG = row.specialGirls
            if (bucketStudents.isNotEmpty()) {
                hinduB = 0
                hinduG = 0
                specB = 0
                specG = 0
                bucketStudents.forEach { st ->
                    val girl = StudentProfileHelper.isStudentGirl(st, settings)
                    if (st.religion.trim().contains("হিন্দু")) {
                        if (girl) hinduG++ else hinduB++
                    }
                    if (st.isSpecialNeeds) {
                        if (girl) specG++ else specB++
                    }
                }
            }
            row.copy(
                boys = attRow.enrolled.boys,
                girls = attRow.enrolled.girls,
                hinduBoys = hinduB,
                hinduGirls = hinduG,
                specialBoys = specB,
                specialGirls = specG,
                monthlyPresentBoysSum = attRow.totalPresent.boys,
                monthlyPresentGirlsSum = attRow.totalPresent.girls,
                classTeachingDaysOverride = attRow.workingDays.takeIf { it > 0 },
                useManualAverage = false
            )
        }
        return report.copy(
            studentRows = nextRows,
            manualTeachingDays = summary.workingDays.takeIf { it > 0 } ?: report.manualTeachingDays,
            updatedAtMs = System.currentTimeMillis()
        )
    }

    fun resolveDailySchoolSnapshot(
        dateIso: String,
        monthFile: MonthlyAttendanceFile,
        students: List<Student>,
        settings: Settings,
        buckets: List<AttendanceBucketDef> = bucketsFor(settings)
    ): AttendanceDailySchoolSnapshot {
        val parsed = parseIsoDate(dateIso) ?: Triple(monthFile.year, monthFile.month, 1)
        val dayRecords = monthFile.records[dateIso].orEmpty()
        val classDetails = buckets.map { b ->
            val rec = dayRecords[b.id]
            val bucketStudents = studentsForBucket(b, students, settings)
            val rosterSplit = splitBoysGirls(bucketStudents, settings)
            val effBoys = if (rosterSplit.boys > 0) rosterSplit.boys else (rec?.enrolledBoysOverride ?: 0)
            val effGirls = if (rosterSplit.girls > 0) rosterSplit.girls else (rec?.enrolledGirlsOverride ?: 0)
            val enrolled = AttendanceMetricTriple(boys = effBoys, girls = effGirls)
            val present = resolveRecordPresentCounts(rec, bucketStudents, settings)
            val absent = if (rec != null) {
                AttendanceMetricTriple(
                    boys = (enrolled.boys - present.boys).coerceAtLeast(0),
                    girls = (enrolled.girls - present.girls).coerceAtLeast(0)
                )
            } else {
                AttendanceMetricTriple()
            }
            val bRate = if (rec != null && enrolled.boys > 0) ((present.boys * 100.0) / enrolled.boys).coerceIn(0.0, 100.0) else 0.0
            val gRate = if (rec != null && enrolled.girls > 0) ((present.girls * 100.0) / enrolled.girls).coerceIn(0.0, 100.0) else 0.0
            val tRate = if (rec != null && enrolled.total > 0) ((present.total * 100.0) / enrolled.total).coerceIn(0.0, 100.0) else 0.0
            val conflictInfo = resolveConflictInfo(rec, bucketStudents, settings)
            val absentNames = if (rec?.hasStudentWiseData == true) {
                bucketStudents
                    .filter { it.hasName && it.id !in rec.presentStudentIds }
                    .map { st ->
                        val r = if (st.roll > 0) "${bn(st.roll.toString())}. " else ""
                        "$r${st.name.trim()}"
                    }
            } else {
                emptyList()
            }
            AttendanceDailyBucketDetail(
                bucket = b,
                record = rec,
                enrolled = enrolled,
                present = present,
                absent = absent,
                ratePct = AttendanceRateTriple(boysPct = bRate, girlsPct = gRate, totalPct = tRate),
                conflict = conflictInfo,
                absentStudentNames = absentNames
            )
        }

        val enteredClassCount = classDetails.count { it.isEntered }
        val conflictErrorCount = classDetails.count { detail ->
            detail.conflict?.let { it.hasBothModes && (it.isMismatch || it.isSummaryOverridingStudentWise) } == true
        }
        val totalEnrolled = AttendanceMetricTriple(
            boys = classDetails.sumOf { it.enrolled.boys },
            girls = classDetails.sumOf { it.enrolled.girls }
        )
        val totalPresent = AttendanceMetricTriple(
            boys = classDetails.sumOf { it.present.boys },
            girls = classDetails.sumOf { it.present.girls }
        )
        val totalAbsent = if (enteredClassCount > 0) {
            AttendanceMetricTriple(
                boys = (totalEnrolled.boys - totalPresent.boys).coerceAtLeast(0),
                girls = (totalEnrolled.girls - totalPresent.girls).coerceAtLeast(0)
            )
        } else {
            AttendanceMetricTriple()
        }
        val schoolBoyRate = if (enteredClassCount > 0 && totalEnrolled.boys > 0) {
            ((totalPresent.boys * 100.0) / totalEnrolled.boys).coerceIn(0.0, 100.0)
        } else 0.0
        val schoolGirlRate = if (enteredClassCount > 0 && totalEnrolled.girls > 0) {
            ((totalPresent.girls * 100.0) / totalEnrolled.girls).coerceIn(0.0, 100.0)
        } else 0.0
        val schoolTotalRate = if (enteredClassCount > 0 && totalEnrolled.total > 0) {
            ((totalPresent.total * 100.0) / totalEnrolled.total).coerceIn(0.0, 100.0)
        } else 0.0

        return AttendanceDailySchoolSnapshot(
            dateIso = dateIso,
            dateLabelBn = formatIsoDateBn(parsed.first, parsed.second, parsed.third),
            weekdayBn = weekdayShortBn(parsed.first, parsed.second, parsed.third),
            enteredClassCount = enteredClassCount,
            totalClassCount = classDetails.size,
            enrolled = totalEnrolled,
            present = totalPresent,
            absent = totalAbsent,
            ratePct = AttendanceRateTriple(boysPct = schoolBoyRate, girlsPct = schoolGirlRate, totalPct = schoolTotalRate),
            conflictErrorCount = conflictErrorCount,
            classDetails = classDetails
        )
    }
}
