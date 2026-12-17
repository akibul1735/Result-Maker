package com.kgps.result

import com.kgps.result.backup.XlsxExporter
import com.kgps.result.backup.XlsxImporter
import org.json.JSONObject
import java.util.Locale

data class AttendanceCsvImportOutcome(
    val importedRecordsCount: Int,
    val updatedMonthsCount: Int,
    val skippedRowsCount: Int
)

object AttendanceSyncCodec {

    const val SHEET_ATTENDANCE_SUMMARY = "হাজিরা সারসংক্ষেপ"
    const val SHEET_ATTENDANCE_DAILY = "দৈনিক হাজিরা"

    private val SUMMARY_HEADERS = listOf(
        "সাল",
        "মাস",
        "শ্রেণি",
        "ভর্তি ছাত্র",
        "ভর্তি ছাত্রী",
        "মোট ভর্তি",
        "কার্যদিবস",
        "মোট উপস্থিত ছাত্র",
        "মোট উপস্থিত ছাত্রী",
        "সর্বমোট উপস্থিত",
        "গড় উপস্থিতি",
        "উপস্থিতির হার (%)"
    )

    private val DAILY_HEADERS = listOf(
        "তারিখ",
        "শ্রেণি আইডি",
        "শ্রেণি",
        "এন্ট্রি ধরন",
        "ভর্তি ছাত্র",
        "ভর্তি ছাত্রী",
        "উপস্থিত ছাত্র",
        "উপস্থিত ছাত্রী",
        "মোট উপস্থিত",
        "অনুপস্থিত",
        "উপস্থিতির হার (%)",
        "অনুপস্থিত শিক্ষার্থী",
        "মন্তব্য",
        "উপস্থিত আইডি",
        "দৈনিক মোট ছাত্র",
        "দৈনিক মোট ছাত্রী"
    )

    fun buildSummarySheetData(
        months: List<MonthlyAttendanceFile>,
        students: List<Student>,
        settings: Settings
    ): XlsxExporter.SheetData {
        val sorted = months
            .filter { it.records.isNotEmpty() }
            .sortedWith(compareBy<MonthlyAttendanceFile> { it.year }.thenBy { it.month })
        val rows = mutableListOf<List<String>>()
        sorted.forEach { mf ->
            val summary = AttendanceEngine.resolveMonthlySummary(
                year = mf.year,
                month = mf.month,
                monthFile = mf,
                students = students,
                settings = settings
            )
            val monthBn = returnMonthNameBn(mf.month)
            summary.classRows.forEach { cr ->
                rows += listOf(
                    mf.year.toString(),
                    monthBn,
                    cr.bucket.labelBn,
                    cr.enrolled.boys.toString(),
                    cr.enrolled.girls.toString(),
                    cr.enrolled.total.toString(),
                    cr.workingDays.toString(),
                    cr.totalPresent.boys.toString(),
                    cr.totalPresent.girls.toString(),
                    cr.totalPresent.total.toString(),
                    String.format(Locale.US, "%.1f", cr.avgPresent.total),
                    String.format(Locale.US, "%.1f", cr.ratePct.totalPct)
                )
            }
            rows += listOf(
                mf.year.toString(),
                monthBn,
                "সর্বমোট",
                summary.totalEnrolled.boys.toString(),
                summary.totalEnrolled.girls.toString(),
                summary.totalEnrolled.total.toString(),
                summary.workingDays.toString(),
                summary.totalPresentSum.boys.toString(),
                summary.totalPresentSum.girls.toString(),
                summary.totalPresentSum.total.toString(),
                String.format(Locale.US, "%.1f", summary.avgPresent.total),
                String.format(Locale.US, "%.1f", summary.avgRatePct.totalPct)
            )
        }
        return XlsxExporter.SheetData(
            name = SHEET_ATTENDANCE_SUMMARY,
            headers = SUMMARY_HEADERS,
            rows = rows
        )
    }

    fun buildDailySheetData(
        months: List<MonthlyAttendanceFile>,
        students: List<Student>,
        settings: Settings
    ): XlsxExporter.SheetData {
        val buckets = AttendanceEngine.bucketsFor(settings)
        val bucketById = buckets.associateBy { it.id }
        val rows = mutableListOf<List<String>>()
        val sortedMonths = months.sortedWith(compareBy<MonthlyAttendanceFile> { it.year }.thenBy { it.month })

        sortedMonths.forEach { mf ->
            mf.records.toSortedMap().forEach { (dateIso, dayMap) ->
                dayMap.toSortedMap().forEach { (bucketId, rec) ->
                    val bucket = bucketById[bucketId] ?: AttendanceBucketDef(
                        id = bucketId,
                        labelBn = bucketId,
                        shortBn = bucketId,
                        classId = bucketId.removePrefix("c_").toIntOrNull() ?: 1,
                        isCore = false
                    )
                    val bucketStudents = AttendanceEngine.studentsForBucket(bucket, students, settings)
                    val rosterSplit = AttendanceEngine.splitBoysGirls(bucketStudents, settings)
                    val effBoys = if (rosterSplit.boys > 0) rosterSplit.boys else (rec.enrolledBoysOverride ?: 0)
                    val effGirls = if (rosterSplit.girls > 0) rosterSplit.girls else (rec.enrolledGirlsOverride ?: 0)
                    val enrolledTotal = effBoys + effGirls
                    val present = AttendanceEngine.resolveRecordPresentCounts(rec, bucketStudents, settings)
                    val absentTotal = (enrolledTotal - present.total).coerceAtLeast(0)
                    val ratePct = if (enrolledTotal > 0) {
                        ((present.total.toDouble() / enrolledTotal.toDouble()) * 100.0).coerceIn(0.0, 100.0)
                    } else 0.0
                    val absentNames = if (rec.hasStudentWiseData) {
                        bucketStudents
                            .filter { it.id !in rec.presentStudentIds }
                            .joinToString("; ") { st ->
                                val r = if (st.roll > 0) "${bn(st.roll.toString())}. " else ""
                                "$r${st.name.ifBlank { "অজ্ঞাত" }}"
                            }
                    } else ""
                    val sumCounts = AttendanceEngine.resolveSummaryTotalCounts(rec)

                    rows += listOf(
                        dateIso,
                        bucketId,
                        bucket.labelBn,
                        rec.mode.id,
                        effBoys.toString(),
                        effGirls.toString(),
                        present.boys.toString(),
                        present.girls.toString(),
                        present.total.toString(),
                        absentTotal.toString(),
                        String.format(Locale.US, "%.1f", ratePct),
                        absentNames,
                        rec.note,
                        rec.presentStudentIds.sorted().joinToString("|"),
                        sumCounts?.boys?.toString().orEmpty(),
                        sumCounts?.girls?.toString().orEmpty()
                    )
                }
            }
        }
        return XlsxExporter.SheetData(
            name = SHEET_ATTENDANCE_DAILY,
            headers = DAILY_HEADERS,
            rows = rows
        )
    }

    fun exportMonthsToCsv(
        months: List<MonthlyAttendanceFile>,
        students: List<Student>,
        settings: Settings
    ): String {
        val daily = buildDailySheetData(months, students, settings)
        fun esc(cell: String): String {
            val clean = cell.replace("\r", " ").replace("\n", " ")
            return if (clean.contains(',') || clean.contains('"')) {
                "\"${clean.replace("\"", "\"\"")}\""
            } else {
                clean
            }
        }
        return buildString {
            append('\uFEFF')
            appendLine(daily.headers.joinToString(",") { esc(it) })
            daily.rows.forEach { r ->
                appendLine(r.joinToString(",") { esc(it) })
            }
        }
    }

    fun exportAttendanceWorkbook(
        months: List<MonthlyAttendanceFile>,
        students: List<Student>,
        settings: Settings
    ): ByteArray {
        val summarySheet = buildSummarySheetData(months, students, settings)
        val dailySheet = buildDailySheetData(months, students, settings)
        return XlsxExporter.buildWorkbookFromSheets(listOf(summarySheet, dailySheet))
    }

    fun importSpreadsheetBytes(
        bytes: ByteArray,
        existingMonthsByKey: Map<String, MonthlyAttendanceFile>,
        students: List<Student>,
        settings: Settings
    ): Pair<Map<String, MonthlyAttendanceFile>, AttendanceCsvImportOutcome> {
        val rows: List<List<String>> = if (XlsxImporter.isXlsxBytes(bytes)) {
            val sheets = XlsxImporter.parseWorkbookSheets(bytes)
            val dailySheet = sheets.firstOrNull { s ->
                val norm = s.name.trim()
                norm.equals(SHEET_ATTENDANCE_DAILY, ignoreCase = true) ||
                    norm.contains("দৈনিক", ignoreCase = true) ||
                    norm.contains("daily", ignoreCase = true)
            } ?: sheets.firstOrNull { s ->
                s.rows.firstOrNull()?.any { h -> h.contains("তারিখ") || h.equals("date", ignoreCase = true) } == true
            } ?: sheets.firstOrNull()
            dailySheet?.rows.orEmpty()
        } else {
            val text = bytes.toString(Charsets.UTF_8).removePrefix("\uFEFF")
            ChildSurveyImportExport.parseDelimitedRows(text)
        }
        return importRows(rows, existingMonthsByKey, students, settings)
    }

    fun importRows(
        rows: List<List<String>>,
        existingMonthsByKey: Map<String, MonthlyAttendanceFile>,
        students: List<Student>,
        settings: Settings
    ): Pair<Map<String, MonthlyAttendanceFile>, AttendanceCsvImportOutcome> {
        if (rows.size < 2) {
            return existingMonthsByKey to AttendanceCsvImportOutcome(0, 0, rows.size)
        }
        val headers = rows.first().map { it.trim().lowercase(Locale.ROOT) }
        val dataRows = rows.drop(1)

        fun findCol(vararg keys: String): Int? =
            headers.indexOfFirst { h -> keys.any { k -> h.contains(k.lowercase(Locale.ROOT)) } }
                .takeIf { it >= 0 }

        val idxDate = findCol("তারিখ", "date") ?: 0
        val idxBucketId = findCol("শ্রেণি আইডি", "bucketid", "bucket_id", "classid")
        val idxBucketName = findCol("শ্রেণি", "class")
        val idxMode = findCol("এন্ট্রি ধরন", "mode")
        val idxEnrBoys = findCol("ভর্তি ছাত্র", "enrolled_boys")
        val idxEnrGirls = findCol("ভর্তি ছাত্রী", "enrolled_girls")
        val idxPresBoys = findCol("উপস্থিত ছাত্র", "present_boys")
        val idxPresGirls = findCol("উপস্থিত ছাত্রী", "present_girls")
        val idxNote = findCol("মন্তব্য", "note")
        val idxPresIds = findCol("উপস্থিত আইডি", "present_ids", "presentstudentids")
        val idxSumBoys = findCol("দৈনিক মোট ছাত্র", "summary_boys")
        val idxSumGirls = findCol("দৈনিক মোট ছাত্রী", "summary_girls")

        val buckets = AttendanceEngine.bucketsFor(settings)
        val updatedMonths = existingMonthsByKey.toMutableMap()
        val touchedMonthKeys = linkedSetOf<String>()
        var importedCount = 0
        var skippedCount = 0
        val nowBase = System.currentTimeMillis()

        dataRows.forEachIndexed { rIdx, row ->
            fun cell(idx: Int?): String = idx?.let { row.getOrNull(it) }?.trim().orEmpty()
            val rawDate = fromBn(cell(idxDate)).trim()
            val parsedDate = AttendanceEngine.parseIsoDate(rawDate)
            if (parsedDate == null) {
                skippedCount++
                return@forEachIndexed
            }

            val rawBucketId = cell(idxBucketId)
            val rawBucketName = cell(idxBucketName)
            val matchedBucket = buckets.firstOrNull { it.id.equals(rawBucketId, ignoreCase = true) }
                ?: buckets.firstOrNull {
                    rawBucketName.isNotBlank() && (
                        it.labelBn.equals(rawBucketName, ignoreCase = true) ||
                            it.shortBn.equals(rawBucketName, ignoreCase = true)
                        )
                }
                ?: Repo.parseClassNum(rawBucketName)?.let { clsNum ->
                    buckets.firstOrNull { it.classId == clsNum && it.prePrimaryTier == null }
                        ?: buckets.firstOrNull { it.classId == clsNum }
                }

            val bucketId = rawBucketId.ifBlank { matchedBucket?.id.orEmpty() }
            if (bucketId.isBlank()) {
                skippedCount++
                return@forEachIndexed
            }

            val monthKey = returnMonthKey(parsedDate.first, parsedDate.second)
            val curMonth = updatedMonths[monthKey] ?: MonthlyAttendanceFile(parsedDate.first, parsedDate.second)
            val existingRec = curMonth.recordFor(rawDate, bucketId)

            val modeRaw = cell(idxMode)
            val presentIdsRaw = cell(idxPresIds)
            val parsedPresentIds = presentIdsRaw
                .split('|', ';', ',')
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toSet()

            val bucketStudents = matchedBucket?.let {
                AttendanceEngine.studentsForBucket(it, students, settings)
            }.orEmpty()

            val eBoys = fromBn(cell(idxEnrBoys)).toIntOrNull()?.coerceAtLeast(0)
            val eGirls = fromBn(cell(idxEnrGirls)).toIntOrNull()?.coerceAtLeast(0)
            val pBoys = fromBn(cell(idxPresBoys)).toIntOrNull()?.coerceAtLeast(0) ?: 0
            val pGirls = fromBn(cell(idxPresGirls)).toIntOrNull()?.coerceAtLeast(0) ?: 0
            val sBoys = fromBn(cell(idxSumBoys)).toIntOrNull()?.coerceAtLeast(0)
            val sGirls = fromBn(cell(idxSumGirls)).toIntOrNull()?.coerceAtLeast(0)
            val note = cell(idxNote)
            val ts = nowBase + rIdx

            val builtRec = if (modeRaw.equals(AttendanceEntryMode.STUDENT_WISE.id, ignoreCase = true) &&
                (parsedPresentIds.isNotEmpty() || bucketStudents.isNotEmpty())
            ) {
                val baseWithSummary = if (sBoys != null || sGirls != null) {
                    AttendanceEngine.buildSummaryTotalRecord(
                        dateIso = rawDate,
                        bucketId = bucketId,
                        presentBoys = sBoys ?: pBoys,
                        presentGirls = sGirls ?: pGirls,
                        enrolledBoysOverride = if (bucketStudents.isEmpty()) eBoys else null,
                        enrolledGirlsOverride = if (bucketStudents.isEmpty()) eGirls else null,
                        note = note,
                        nowMs = ts - 1,
                        existingRecord = existingRec
                    )
                } else existingRec

                AttendanceEngine.buildStudentWiseRecord(
                    dateIso = rawDate,
                    bucketId = bucketId,
                    enrolledStudents = bucketStudents,
                    presentStudentIds = parsedPresentIds,
                    settings = settings,
                    note = note,
                    nowMs = ts,
                    existingRecord = baseWithSummary
                )
            } else {
                val baseWithSw = if (parsedPresentIds.isNotEmpty() && bucketStudents.isNotEmpty()) {
                    AttendanceEngine.buildStudentWiseRecord(
                        dateIso = rawDate,
                        bucketId = bucketId,
                        enrolledStudents = bucketStudents,
                        presentStudentIds = parsedPresentIds,
                        settings = settings,
                        note = note,
                        nowMs = ts - 1,
                        existingRecord = existingRec
                    )
                } else existingRec

                AttendanceEngine.buildSummaryTotalRecord(
                    dateIso = rawDate,
                    bucketId = bucketId,
                    presentBoys = sBoys ?: pBoys,
                    presentGirls = sGirls ?: pGirls,
                    enrolledBoysOverride = if (bucketStudents.isEmpty()) eBoys else null,
                    enrolledGirlsOverride = if (bucketStudents.isEmpty()) eGirls else null,
                    note = note,
                    nowMs = ts,
                    existingRecord = baseWithSw
                )
            }

            updatedMonths[monthKey] = curMonth.withRecord(builtRec)
            touchedMonthKeys += monthKey
            importedCount++
        }

        return updatedMonths to AttendanceCsvImportOutcome(
            importedRecordsCount = importedCount,
            updatedMonthsCount = touchedMonthKeys.size,
            skippedRowsCount = skippedCount
        )
    }

    fun exportAttendanceOnlyJsonString(months: List<MonthlyAttendanceFile>): String {
        val arr = org.json.JSONArray()
        months.sortedWith(compareBy<MonthlyAttendanceFile> { it.year }.thenBy { it.month }).forEach { mf ->
            if (mf.records.isNotEmpty()) {
                arr.put(AttendanceLocalStore.encodeMonthJson(mf))
            }
        }
        return JSONObject().apply {
            put("version", 1)
            put("kind", "attendance_backup")
            put("months", arr)
            put("updatedAtMs", System.currentTimeMillis())
        }.toString(2)
    }
}
