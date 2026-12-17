package com.kgps.result

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar

object AttendanceLocalStore {
    private const val DIR_NAME = "attendance_records"
    private const val PREFS_NAME = "attendance_prefs_v1"
    private const val KEY_ACTIVE_YEAR = "active_year"
    private const val KEY_ACTIVE_MONTH = "active_month"
    private const val KEY_ACTIVE_DATE_ISO = "active_date_iso"
    private const val KEY_META_UPDATED_AT_MS = "meta_updated_at_ms"

    private fun dir(ctx: Context): File =
        File(ctx.applicationContext.filesDir, DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    private fun monthFile(ctx: Context, year: Int, month: Int): File =
        File(dir(ctx), "att_${returnMonthKey(year, month)}.json")

    fun loadActiveDateIso(ctx: Context): String {
        val prefs = ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_ACTIVE_DATE_ISO, null)
        if (!saved.isNullOrBlank() && AttendanceEngine.parseIsoDate(saved) != null) {
            return saved
        }
        val cal = Calendar.getInstance()
        return returnIsoDateKey(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun saveActiveDateIso(ctx: Context, dateIso: String) {
        val parsed = AttendanceEngine.parseIsoDate(dateIso) ?: return
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ACTIVE_DATE_ISO, dateIso)
            .putInt(KEY_ACTIVE_YEAR, parsed.first)
            .putInt(KEY_ACTIVE_MONTH, parsed.second)
            .putLong(KEY_META_UPDATED_AT_MS, System.currentTimeMillis())
            .apply()
    }

    fun loadActiveYearMonth(ctx: Context): Pair<Int, Int> {
        val prefs = ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val cal = Calendar.getInstance()
        val defY = cal.get(Calendar.YEAR)
        val defM = cal.get(Calendar.MONTH) + 1
        val y = prefs.getInt(KEY_ACTIVE_YEAR, defY).coerceIn(2020, 2050)
        val m = prefs.getInt(KEY_ACTIVE_MONTH, defM).coerceIn(1, 12)
        return y to m
    }

    fun saveActiveYearMonth(ctx: Context, year: Int, month: Int) {
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_ACTIVE_YEAR, year.coerceIn(2020, 2050))
            .putInt(KEY_ACTIVE_MONTH, month.coerceIn(1, 12))
            .putLong(KEY_META_UPDATED_AT_MS, System.currentTimeMillis())
            .apply()
    }

    fun loadMonth(ctx: Context, year: Int, month: Int): MonthlyAttendanceFile {
        val file = monthFile(ctx, year, month)
        if (!file.exists()) return MonthlyAttendanceFile(year = year, month = month)
        return runCatching {
            decodeMonthJson(file.readText(Charsets.UTF_8), year, month)
        }.getOrElse {
            MonthlyAttendanceFile(year = year, month = month)
        }
    }

    fun saveMonth(ctx: Context, monthFileObj: MonthlyAttendanceFile, emitSignal: Boolean = true) {
        val appCtx = ctx.applicationContext
        val target = monthFile(appCtx, monthFileObj.year, monthFileObj.month)
        val tmp = File(target.parentFile, "${target.name}.tmp")
        val normalized = if (monthFileObj.updatedAtMs > 0L) monthFileObj else {
            monthFileObj.copy(updatedAtMs = System.currentTimeMillis())
        }
        tmp.writeText(encodeMonthJson(normalized).toString(2), Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
            tmp.delete()
        }
        if (emitSignal) {
            LocalDataChangeBus.emitAreaChanged(LocalDataArea.ATTENDANCE)
        }
    }

    fun saveDailyRecord(
        ctx: Context,
        record: DailyClassAttendanceRecord,
        emitSignal: Boolean = true
    ): MonthlyAttendanceFile {
        val parsed = AttendanceEngine.parseIsoDate(record.dateIso)
            ?: return MonthlyAttendanceFile(2026, 1)
        val current = loadMonth(ctx, parsed.first, parsed.second)
        val existing = current.recordFor(record.dateIso, record.bucketId)
        val now = if (record.updatedAtMs > 0L) record.updatedAtMs else System.currentTimeMillis()
        val merged = AttendanceEngine.mergeWithExistingRecord(
            incoming = record.copy(updatedAtMs = now),
            existing = existing
        )
        val updated = current.withRecord(merged)
        saveMonth(ctx, updated, emitSignal = emitSignal)
        return updated
    }

    fun deleteDailyRecord(
        ctx: Context,
        dateIso: String,
        bucketId: String,
        emitSignal: Boolean = true
    ): MonthlyAttendanceFile? {
        val parsed = AttendanceEngine.parseIsoDate(dateIso) ?: return null
        val current = loadMonth(ctx, parsed.first, parsed.second)
        val updated = current.withoutRecord(dateIso, bucketId)
        saveMonth(ctx, updated, emitSignal = emitSignal)
        return updated
    }

    fun loadAllSavedMonths(ctx: Context): List<MonthlyAttendanceFile> {
        val files = dir(ctx).listFiles { _, name ->
            name.startsWith("att_") && name.endsWith(".json")
        } ?: return emptyList()
        return files.mapNotNull { file ->
            runCatching {
                val obj = JSONObject(file.readText(Charsets.UTF_8))
                val y = obj.optInt("year", 2026)
                val m = obj.optInt("month", 1)
                decodeMonthJson(obj.toString(), y, m)
            }.getOrNull()
        }.sortedWith(compareBy<MonthlyAttendanceFile> { it.year }.thenBy { it.month })
    }

    fun listSavedMonthSummaries(ctx: Context): List<SavedAttendanceMonthSummary> =
        loadAllSavedMonths(ctx).map { mf ->
            val workDays = mf.records.values.count { it.isNotEmpty() }
            val entries = mf.records.values.sumOf { it.size }
            SavedAttendanceMonthSummary(
                year = mf.year,
                month = mf.month,
                monthKey = mf.monthKey,
                workingDays = workDays,
                entryCount = entries,
                updatedAtMs = mf.updatedAtMs
            )
        }

    fun exportBackupJson(ctx: Context): JSONObject {
        val (y, m) = loadActiveYearMonth(ctx)
        val monthsArr = JSONArray()
        loadAllSavedMonths(ctx).forEach { mf ->
            if (mf.records.isNotEmpty()) {
                monthsArr.put(encodeMonthJson(mf))
            }
        }
        return JSONObject().apply {
            put("version", 1)
            put("activeYear", y)
            put("activeMonth", m)
            put("activeDateIso", loadActiveDateIso(ctx))
            put("months", monthsArr)
            put("updatedAtMs", System.currentTimeMillis())
        }
    }

    fun restoreFromBackupJson(
        ctx: Context,
        obj: JSONObject?,
        onlyIfNewer: Boolean = false
    ) {
        if (obj == null) return
        val appCtx = ctx.applicationContext
        val monthsArr = obj.optJSONArray("months") ?: return
        LocalDataChangeBus.runWithoutEmitting {
            for (i in 0 until monthsArr.length()) {
                val mObj = monthsArr.optJSONObject(i) ?: continue
                val y = mObj.optInt("year", 0)
                val m = mObj.optInt("month", 0)
                if (y !in 2020..2050 || m !in 1..12) continue
                val incoming = decodeMonthJson(mObj.toString(), y, m)
                val existing = loadMonth(appCtx, y, m)
                if (!onlyIfNewer || incoming.updatedAtMs > existing.updatedAtMs) {
                    saveMonth(appCtx, incoming, emitSignal = false)
                }
            }
            val activeDate = obj.optString("activeDateIso", "")
            if (activeDate.isNotBlank() && AttendanceEngine.parseIsoDate(activeDate) != null) {
                saveActiveDateIso(appCtx, activeDate)
            }
        }
    }

    fun clearAll(ctx: Context, emitSignal: Boolean = true) {
        dir(ctx).listFiles()?.forEach { runCatching { it.delete() } }
        if (emitSignal) {
            LocalDataChangeBus.emitAreaChanged(LocalDataArea.ATTENDANCE)
        }
    }

    fun encodeMonthJson(mf: MonthlyAttendanceFile): JSONObject {
        val recordsObj = JSONObject()
        mf.records.toSortedMap().forEach { (dateIso, dayMap) ->
            val dayObj = JSONObject()
            dayMap.toSortedMap().forEach { (bucketId, rec) ->
                dayObj.put(bucketId, encodeRecordJson(rec))
            }
            if (dayObj.length() > 0) {
                recordsObj.put(dateIso, dayObj)
            }
        }
        return JSONObject().apply {
            put("year", mf.year)
            put("month", mf.month)
            put("updatedAtMs", mf.updatedAtMs)
            put("records", recordsObj)
        }
    }

    fun decodeMonthJson(raw: String, fallbackYear: Int, fallbackMonth: Int): MonthlyAttendanceFile {
        val obj = JSONObject(raw)
        val year = obj.optInt("year", fallbackYear).coerceIn(2020, 2050)
        val month = obj.optInt("month", fallbackMonth).coerceIn(1, 12)
        val updatedAtMs = obj.optLong("updatedAtMs", 0L)
        val recordsObj = obj.optJSONObject("records")
        val records = linkedMapOf<String, Map<String, DailyClassAttendanceRecord>>()
        if (recordsObj != null) {
            val dateKeys = recordsObj.keys()
            while (dateKeys.hasNext()) {
                val dateIso = dateKeys.next()
                val dayObj = recordsObj.optJSONObject(dateIso) ?: continue
                val dayMap = linkedMapOf<String, DailyClassAttendanceRecord>()
                val bucketKeys = dayObj.keys()
                while (bucketKeys.hasNext()) {
                    val bucketId = bucketKeys.next()
                    val recObj = dayObj.optJSONObject(bucketId) ?: continue
                    dayMap[bucketId] = decodeRecordJson(recObj, dateIso, bucketId)
                }
                if (dayMap.isNotEmpty()) {
                    records[dateIso] = dayMap
                }
            }
        }
        return MonthlyAttendanceFile(
            year = year,
            month = month,
            records = records,
            updatedAtMs = updatedAtMs
        )
    }

    private fun encodeRecordJson(rec: DailyClassAttendanceRecord): JSONObject {
        val presArr = JSONArray().apply { rec.presentStudentIds.sorted().forEach { put(it) } }
        val absArr = JSONArray().apply { rec.absentStudentIds.sorted().forEach { put(it) } }
        return JSONObject().apply {
            put("dateIso", rec.dateIso)
            put("bucketId", rec.bucketId)
            put("mode", rec.mode.id)
            put("presentStudentIds", presArr)
            put("absentStudentIds", absArr)
            put("presentBoys", rec.presentBoys)
            put("presentGirls", rec.presentGirls)
            if (rec.enrolledBoysOverride != null) put("enrolledBoysOverride", rec.enrolledBoysOverride)
            if (rec.enrolledGirlsOverride != null) put("enrolledGirlsOverride", rec.enrolledGirlsOverride)
            if (rec.note.isNotBlank()) put("note", rec.note)
            put("updatedAtMs", rec.updatedAtMs)
            if (rec.summaryBoys != null) put("summaryBoys", rec.summaryBoys)
            if (rec.summaryGirls != null) put("summaryGirls", rec.summaryGirls)
            if (rec.summaryUpdatedAtMs > 0L) put("summaryUpdatedAtMs", rec.summaryUpdatedAtMs)
            if (rec.studentWiseUpdatedAtMs > 0L) put("studentWiseUpdatedAtMs", rec.studentWiseUpdatedAtMs)
        }
    }

    private fun decodeRecordJson(obj: JSONObject, dateIso: String, bucketId: String): DailyClassAttendanceRecord {
        val presSet = linkedSetOf<String>()
        obj.optJSONArray("presentStudentIds")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr.optString(i).takeIf { it.isNotBlank() }?.let { presSet.add(it) }
            }
        }
        val absSet = linkedSetOf<String>()
        obj.optJSONArray("absentStudentIds")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr.optString(i).takeIf { it.isNotBlank() }?.let { absSet.add(it) }
            }
        }
        val eBoys = if (obj.has("enrolledBoysOverride") && !obj.isNull("enrolledBoysOverride")) {
            obj.optInt("enrolledBoysOverride", 0).coerceAtLeast(0)
        } else null
        val eGirls = if (obj.has("enrolledGirlsOverride") && !obj.isNull("enrolledGirlsOverride")) {
            obj.optInt("enrolledGirlsOverride", 0).coerceAtLeast(0)
        } else null
        val sBoys = if (obj.has("summaryBoys") && !obj.isNull("summaryBoys")) {
            obj.optInt("summaryBoys", 0).coerceAtLeast(0)
        } else null
        val sGirls = if (obj.has("summaryGirls") && !obj.isNull("summaryGirls")) {
            obj.optInt("summaryGirls", 0).coerceAtLeast(0)
        } else null
        val mode = AttendanceEntryMode.fromId(obj.optString("mode"))
        val updatedAtMs = obj.optLong("updatedAtMs", 0L)
        val summaryUpdatedAtMs = obj.optLong("summaryUpdatedAtMs", 0L)
        val studentWiseUpdatedAtMs = obj.optLong("studentWiseUpdatedAtMs", 0L)

        return DailyClassAttendanceRecord(
            dateIso = obj.optString("dateIso", dateIso).ifBlank { dateIso },
            bucketId = obj.optString("bucketId", bucketId).ifBlank { bucketId },
            mode = mode,
            presentStudentIds = presSet,
            absentStudentIds = absSet,
            presentBoys = obj.optInt("presentBoys", 0).coerceAtLeast(0),
            presentGirls = obj.optInt("presentGirls", 0).coerceAtLeast(0),
            enrolledBoysOverride = eBoys,
            enrolledGirlsOverride = eGirls,
            note = obj.optString("note", ""),
            updatedAtMs = updatedAtMs,
            summaryBoys = sBoys ?: if (mode == AttendanceEntryMode.SUMMARY_TOTAL) obj.optInt("presentBoys", 0).coerceAtLeast(0) else null,
            summaryGirls = sGirls ?: if (mode == AttendanceEntryMode.SUMMARY_TOTAL) obj.optInt("presentGirls", 0).coerceAtLeast(0) else null,
            summaryUpdatedAtMs = if (summaryUpdatedAtMs > 0L) summaryUpdatedAtMs else if (mode == AttendanceEntryMode.SUMMARY_TOTAL) updatedAtMs else 0L,
            studentWiseUpdatedAtMs = if (studentWiseUpdatedAtMs > 0L) studentWiseUpdatedAtMs else if (mode == AttendanceEntryMode.STUDENT_WISE && (presSet.isNotEmpty() || absSet.isNotEmpty() || updatedAtMs > 0L)) updatedAtMs else 0L
        )
    }
}
