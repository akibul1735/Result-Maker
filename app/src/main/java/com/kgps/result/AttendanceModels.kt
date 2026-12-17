package com.kgps.result

enum class AttendanceEntryMode(val id: String, val labelBn: String, val shortBn: String) {
    STUDENT_WISE("STUDENT_WISE", "শিক্ষার্থীভিত্তিক", "শিক্ষার্থী"),
    SUMMARY_TOTAL("SUMMARY_TOTAL", "মোট ছাত্র ও ছাত্রী", "মোট সংখ্যা");

    companion object {
        fun fromId(raw: String?): AttendanceEntryMode =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: STUDENT_WISE
    }
}

data class AttendanceBucketDef(
    val id: String,
    val labelBn: String,
    val shortBn: String,
    val classId: Int,
    val prePrimaryTier: PrePrimaryAgeTier? = null,
    val isCore: Boolean = true
)

data class DailyClassAttendanceRecord(
    val dateIso: String,
    val bucketId: String,
    val mode: AttendanceEntryMode = AttendanceEntryMode.STUDENT_WISE,
    val presentStudentIds: Set<String> = emptySet(),
    val absentStudentIds: Set<String> = emptySet(),
    val presentBoys: Int = 0,
    val presentGirls: Int = 0,
    val enrolledBoysOverride: Int? = null,
    val enrolledGirlsOverride: Int? = null,
    val note: String = "",
    val updatedAtMs: Long = 0L,
    val summaryBoys: Int? = null,
    val summaryGirls: Int? = null,
    val summaryUpdatedAtMs: Long = 0L,
    val studentWiseUpdatedAtMs: Long = 0L
) {
    val totalPresentInput: Int get() = presentBoys + presentGirls

    val hasStudentWiseData: Boolean
        get() = studentWiseUpdatedAtMs > 0L ||
            (mode == AttendanceEntryMode.STUDENT_WISE && (presentStudentIds.isNotEmpty() || absentStudentIds.isNotEmpty() || updatedAtMs > 0L))

    val hasSummaryTotalData: Boolean
        get() = summaryUpdatedAtMs > 0L ||
            (mode == AttendanceEntryMode.SUMMARY_TOTAL) ||
            (summaryBoys != null || summaryGirls != null)
}

data class AttendanceModeConflictInfo(
    val activeMode: AttendanceEntryMode,
    val hasStudentWiseData: Boolean,
    val hasSummaryTotalData: Boolean,
    val studentWiseCounts: AttendanceMetricTriple? = null,
    val summaryCounts: AttendanceMetricTriple? = null
) {
    val hasBothModes: Boolean get() = hasStudentWiseData && hasSummaryTotalData

    val isMismatch: Boolean
        get() = hasBothModes &&
            studentWiseCounts != null &&
            summaryCounts != null &&
            (studentWiseCounts.boys != summaryCounts.boys || studentWiseCounts.girls != summaryCounts.girls)

    val isSummaryOverridingStudentWise: Boolean
        get() = hasBothModes && activeMode == AttendanceEntryMode.SUMMARY_TOTAL
}

data class MonthlyAttendanceFile(
    val year: Int,
    val month: Int,
    val records: Map<String, Map<String, DailyClassAttendanceRecord>> = emptyMap(), // dateIso -> bucketId -> record
    val updatedAtMs: Long = 0L
) {
    val monthKey: String get() = returnMonthKey(year, month)

    fun recordFor(dateIso: String, bucketId: String): DailyClassAttendanceRecord? =
        records[dateIso]?.get(bucketId)

    fun withRecord(record: DailyClassAttendanceRecord): MonthlyAttendanceFile {
        val nextRecords = records.toMutableMap()
        val dayMap = nextRecords[record.dateIso]?.toMutableMap() ?: linkedMapOf()
        dayMap[record.bucketId] = record
        nextRecords[record.dateIso] = dayMap
        return copy(records = nextRecords, updatedAtMs = maxOf(updatedAtMs, record.updatedAtMs))
    }

    fun withoutRecord(dateIso: String, bucketId: String): MonthlyAttendanceFile {
        val existingDay = records[dateIso] ?: return this
        if (bucketId !in existingDay) return this
        val nextRecords = records.toMutableMap()
        val dayMap = existingDay.toMutableMap()
        dayMap.remove(bucketId)
        if (dayMap.isEmpty()) {
            nextRecords.remove(dateIso)
        } else {
            nextRecords[dateIso] = dayMap
        }
        return copy(records = nextRecords, updatedAtMs = System.currentTimeMillis())
    }
}

data class AttendanceMetricTriple(
    val boys: Int = 0,
    val girls: Int = 0
) {
    val total: Int get() = boys + girls
}

data class AttendanceAvgTriple(
    val boys: Double = 0.0,
    val girls: Double = 0.0,
    val total: Double = 0.0
)

data class AttendanceRateTriple(
    val boysPct: Double = 0.0,
    val girlsPct: Double = 0.0,
    val totalPct: Double = 0.0
)

data class AttendanceDailyDrilldownItem(
    val dateIso: String,
    val dayOfMonth: Int,
    val dateLabelBn: String,
    val weekdayBn: String,
    val mode: AttendanceEntryMode,
    val enrolled: AttendanceMetricTriple,
    val present: AttendanceMetricTriple,
    val absentStudentNames: List<String> = emptyList(),
    val note: String = "",
    val conflict: AttendanceModeConflictInfo? = null
) {
    val ratePct: Double
        get() = if (enrolled.total > 0) ((present.total.toDouble() / enrolled.total.toDouble()) * 100.0).coerceIn(0.0, 100.0) else 0.0
}

data class AttendanceClassMonthlySummary(
    val bucket: AttendanceBucketDef,
    val enrolled: AttendanceMetricTriple,
    val totalPresent: AttendanceMetricTriple,
    val workingDays: Int,
    val avgPresent: AttendanceAvgTriple,
    val ratePct: AttendanceRateTriple,
    val dailyItems: List<AttendanceDailyDrilldownItem>
)

data class AttendanceDailySchoolSummary(
    val dateIso: String,
    val dayOfMonth: Int,
    val dateLabelBn: String,
    val weekdayBn: String,
    val classesEnteredCount: Int,
    val enrolledTotal: Int,
    val present: AttendanceMetricTriple,
    val ratePct: Double
)

data class AttendanceMonthReportSummary(
    val year: Int,
    val month: Int,
    val monthTitleBn: String,
    val workingDays: Int,
    val totalEnrolled: AttendanceMetricTriple,
    val totalPresentSum: AttendanceMetricTriple,
    val avgPresent: AttendanceAvgTriple,
    val avgRatePct: AttendanceRateTriple,
    val classRows: List<AttendanceClassMonthlySummary>,
    val dailySummaries: List<AttendanceDailySchoolSummary>
)

data class SavedAttendanceMonthSummary(
    val year: Int,
    val month: Int,
    val monthKey: String,
    val workingDays: Int,
    val entryCount: Int,
    val updatedAtMs: Long
)

data class AttendanceDailyBucketDetail(
    val bucket: AttendanceBucketDef,
    val record: DailyClassAttendanceRecord?,
    val enrolled: AttendanceMetricTriple,
    val present: AttendanceMetricTriple,
    val absent: AttendanceMetricTriple,
    val ratePct: AttendanceRateTriple,
    val conflict: AttendanceModeConflictInfo? = null,
    val absentStudentNames: List<String> = emptyList()
) {
    val isEntered: Boolean get() = record != null
}

data class AttendanceDailySchoolSnapshot(
    val dateIso: String,
    val dateLabelBn: String,
    val weekdayBn: String,
    val enteredClassCount: Int,
    val totalClassCount: Int,
    val enrolled: AttendanceMetricTriple,
    val present: AttendanceMetricTriple,
    val absent: AttendanceMetricTriple,
    val ratePct: AttendanceRateTriple,
    val conflictErrorCount: Int,
    val classDetails: List<AttendanceDailyBucketDetail>
) {
    val hasAnyEntry: Boolean get() = enteredClassCount > 0
}

