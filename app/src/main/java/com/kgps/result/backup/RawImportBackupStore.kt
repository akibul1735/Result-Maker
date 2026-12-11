package com.kgps.result.backup

import android.content.Context
import com.kgps.result.ai.ExtractedClassSheet
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

enum class RawImportSource(val id: String, val labelBn: String) {
    AI_SCAN("ai_scan", "AI নম্বরপত্র স্ক্যান"),
    SMART_CSV("smart_csv", "স্মার্ট CSV ইমপোর্ট");

    companion object {
        fun fromId(raw: String): RawImportSource =
            entries.firstOrNull { it.id == raw } ?: SMART_CSV
    }
}

data class RawImportRecord(
    val id: String = UUID.randomUUID().toString(),
    val schoolId: String,
    val createdAtMs: Long,
    val source: RawImportSource,
    val labelBn: String,
    val rawText: String
)

data class RawImportDriveStatus(
    val retentionDays: Int = RawImportBackupStore.DEFAULT_RETENTION_DAYS,
    val syncing: Boolean = false,
    val lastSyncedMs: Long = 0L,
    val lastFileName: String = "",
    val lastError: String? = null,
    val recordCount: Int = 0
)

object RawImportBackupStore {
    const val DEFAULT_RETENTION_DAYS = 30
    val RETENTION_OPTIONS_DAYS = listOf(7, 15, 30, 60, 90)
    private const val DAY_MS = 86_400_000L
    private const val MAX_RECORDS = 300
    private const val PREFS_NAME = "kgps_raw_import_backup_prefs"
    private const val KEY_RETENTION_DAYS = "retention_days"
    private const val KEY_LAST_SYNC_MS_PREFIX = "last_sync_ms_"
    private const val KEY_LAST_FILE_PREFIX = "last_file_"
    private const val FILE_PREFIX = "raw_import_text_"
    private val fileLock = Any()

    fun driveFileNameForSchool(schoolCode: String, schoolId: String): String {
        val seed = schoolCode.trim().ifBlank { schoolId.trim() }
        val clean = seed.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "default" }
        return "raw_scan_text_backup_$clean.json"
    }

    private fun localFile(context: Context, schoolId: String): File {
        val clean = schoolId.trim().replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "default" }
        return File(context.applicationContext.filesDir, "$FILE_PREFIX$clean.json")
    }

    fun loadRetentionDays(context: Context): Int {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_RETENTION_DAYS, DEFAULT_RETENTION_DAYS).coerceIn(1, 365)
    }

    fun saveRetentionDays(context: Context, days: Int): Int {
        val safe = days.coerceIn(1, 365)
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_RETENTION_DAYS, safe)
            .apply()
        return safe
    }

    fun loadLastSyncMeta(context: Context, schoolId: String, schoolCode: String): Pair<Long, String> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val ms = prefs.getLong(KEY_LAST_SYNC_MS_PREFIX + schoolId, 0L).coerceAtLeast(0L)
        val file = prefs.getString(KEY_LAST_FILE_PREFIX + schoolId, null)
            ?.takeIf { it.isNotBlank() }
            ?: driveFileNameForSchool(schoolCode, schoolId)
        return ms to file
    }

    fun saveLastSyncMeta(context: Context, schoolId: String, syncedMs: Long, fileName: String) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_LAST_SYNC_MS_PREFIX + schoolId, syncedMs)
            .putString(KEY_LAST_FILE_PREFIX + schoolId, fileName)
            .apply()
    }

    fun pruneExpired(
        records: List<RawImportRecord>,
        retentionDays: Int,
        nowMs: Long = System.currentTimeMillis()
    ): List<RawImportRecord> {
        val maxAgeMs = retentionDays.coerceIn(1, 365).toLong() * DAY_MS
        val cutoff = nowMs - maxAgeMs
        return records
            .filter { it.rawText.isNotBlank() && it.createdAtMs >= cutoff }
            .sortedByDescending { it.createdAtMs }
            .take(MAX_RECORDS)
    }

    fun mergeAndPrune(
        local: List<RawImportRecord>,
        remote: List<RawImportRecord>,
        retentionDays: Int,
        nowMs: Long = System.currentTimeMillis()
    ): List<RawImportRecord> {
        val byId = linkedMapOf<String, RawImportRecord>()
        (local + remote).forEach { rec ->
            if (!byId.containsKey(rec.id)) {
                byId[rec.id] = rec
            }
        }
        return pruneExpired(byId.values.toList(), retentionDays, nowMs)
    }

    fun loadPruned(
        context: Context,
        schoolId: String,
        retentionDays: Int = loadRetentionDays(context),
        nowMs: Long = System.currentTimeMillis()
    ): List<RawImportRecord> {
        if (schoolId.isBlank()) return emptyList()
        return synchronized(fileLock) {
            val file = localFile(context, schoolId)
            if (!file.exists()) return emptyList()
            val decoded = runCatching { decodeBackupJson(file.readText(Charsets.UTF_8)) }.getOrDefault(emptyList())
            val pruned = pruneExpired(decoded, retentionDays, nowMs)
            if (pruned.size != decoded.size) {
                writeLocked(context, schoolId, pruned, retentionDays, nowMs)
            }
            pruned
        }
    }

    fun append(
        context: Context,
        schoolId: String,
        source: RawImportSource,
        labelBn: String,
        rawText: String,
        retentionDays: Int = loadRetentionDays(context),
        nowMs: Long = System.currentTimeMillis()
    ): List<RawImportRecord> {
        if (schoolId.isBlank() || rawText.isBlank()) return loadPruned(context, schoolId, retentionDays, nowMs)
        return synchronized(fileLock) {
            val current = loadPruned(context, schoolId, retentionDays, nowMs)
            val record = RawImportRecord(
                schoolId = schoolId,
                createdAtMs = nowMs,
                source = source,
                labelBn = labelBn.trim(),
                rawText = rawText
            )
            val next = pruneExpired(listOf(record) + current, retentionDays, nowMs)
            writeLocked(context, schoolId, next, retentionDays, nowMs)
            next
        }
    }

    fun replaceAll(
        context: Context,
        schoolId: String,
        records: List<RawImportRecord>,
        retentionDays: Int = loadRetentionDays(context),
        nowMs: Long = System.currentTimeMillis()
    ): List<RawImportRecord> {
        if (schoolId.isBlank()) return emptyList()
        return synchronized(fileLock) {
            val pruned = pruneExpired(records, retentionDays, nowMs)
            writeLocked(context, schoolId, pruned, retentionDays, nowMs)
            pruned
        }
    }

    fun deleteById(
        context: Context,
        schoolId: String,
        recordId: String,
        retentionDays: Int = loadRetentionDays(context),
        nowMs: Long = System.currentTimeMillis()
    ): List<RawImportRecord> {
        if (schoolId.isBlank()) return emptyList()
        return synchronized(fileLock) {
            val current = loadPruned(context, schoolId, retentionDays, nowMs)
            val next = current.filterNot { it.id == recordId }
            writeLocked(context, schoolId, next, retentionDays, nowMs)
            next
        }
    }

    private fun writeLocked(
        context: Context,
        schoolId: String,
        records: List<RawImportRecord>,
        retentionDays: Int,
        nowMs: Long
    ) {
        val file = localFile(context, schoolId)
        val tmp = File(file.parentFile, "${file.name}.tmp")
        runCatching {
            tmp.writeText(encodeBackupJson(records, retentionDays, nowMs), Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
                tmp.delete()
            }
        }
    }

    fun serializeClassSheetRawText(sheet: ExtractedClassSheet): String {
        val direct = sheet.rawAiText.trim()
        if (direct.isNotEmpty()) return direct
        val markKeys = sheet.rows.flatMap { it.marksText.keys }.distinct()
        val traitKeys = sheet.rows.flatMap { it.traitValues.keys }.distinct()
        val includeCont = sheet.rows.any { !it.sheetContinuousTotal.isNullOrBlank() }
        val includeGrand = sheet.rows.any { !it.sheetGrandTotal.isNullOrBlank() }
        val includeRemark = sheet.rows.any { it.remark.isNotBlank() }

        fun esc(v: String): String {
            val needsQuotes = v.contains(',') || v.contains('"') || v.contains('\n') || v.contains('\r')
            return if (needsQuotes) "\"${v.replace("\"", "\"\"")}\"" else v
        }

        val header = buildList {
            add("roll")
            add("name")
            addAll(markKeys)
            if (includeCont && "CONT" !in markKeys) add("CONT")
            if (includeGrand && "GRAND" !in markKeys) add("GRAND")
            addAll(traitKeys)
            if (includeRemark) add("remark")
        }
        val lines = mutableListOf(header.joinToString(",") { esc(it) })
        sheet.rows.forEach { r ->
            val cells = buildList {
                add(r.rollText)
                add(r.name)
                markKeys.forEach { k -> add(r.marksText[k].orEmpty()) }
                if (includeCont && "CONT" !in markKeys) add(r.sheetContinuousTotal.orEmpty())
                if (includeGrand && "GRAND" !in markKeys) add(r.sheetGrandTotal.orEmpty())
                traitKeys.forEach { k -> add(r.traitValues[k].orEmpty()) }
                if (includeRemark) add(r.remark)
            }
            lines.add(cells.joinToString(",") { esc(it) })
        }
        return lines.joinToString("\n")
    }

    fun encodeBackupJson(
        records: List<RawImportRecord>,
        retentionDays: Int,
        updatedAtMs: Long = System.currentTimeMillis()
    ): String {
        val arr = JSONArray()
        records.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("schoolId", r.schoolId)
                    put("createdAtMs", r.createdAtMs)
                    put("source", r.source.id)
                    put("labelBn", r.labelBn)
                    put("rawText", r.rawText)
                }
            )
        }
        return JSONObject().apply {
            put("version", 1)
            put("retentionDays", retentionDays)
            put("updatedAtMs", updatedAtMs)
            put("records", arr)
        }.toString()
    }

    fun decodeBackupJson(raw: String): List<RawImportRecord> {
        if (raw.isBlank()) return emptyList()
        val root = JSONObject(raw)
        val arr = root.optJSONArray("records") ?: return emptyList()
        val out = ArrayList<RawImportRecord>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id", "").trim()
            if (id.isEmpty()) continue
            val text = o.optString("rawText", "")
            if (text.isBlank()) continue
            out.add(
                RawImportRecord(
                    id = id,
                    schoolId = o.optString("schoolId", ""),
                    createdAtMs = o.optLong("createdAtMs", 0L),
                    source = RawImportSource.fromId(o.optString("source", "")),
                    labelBn = o.optString("labelBn", ""),
                    rawText = text
                )
            )
        }
        return out
    }
}
