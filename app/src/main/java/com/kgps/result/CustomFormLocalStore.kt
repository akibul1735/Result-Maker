package com.kgps.result

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class SavedFormColumn(
    val id: String,
    val label: String,
    val workingDays: Int? = null
)

data class SavedCustomFormRow(
    val rowKey: String,
    val studentId: String? = null,
    val roll: Int? = null,
    val name: String = "",
    val values: Map<String, String> = emptyMap(),
    val totalPresent: Int? = null
)

data class SavedCustomFormRecord(
    val id: String,
    val cls: Int,
    val term: Int,
    val titleBn: String,
    val sheetKindName: String,
    val columns: List<SavedFormColumn> = emptyList(),
    val termWorkingDays: Int? = null,
    val rows: List<SavedCustomFormRow> = emptyList(),
    val syncedToResultCardAtMs: Long? = null,
    val updatedAtMs: Long = System.currentTimeMillis()
)

object CustomFormLocalStore {
    private const val PREFS_NAME = "custom_form_records_v1"
    private const val KEY_RECORDS_JSON = "records_json"
    private const val KEY_UPDATED_AT_MS = "records_updated_at_ms"
    private const val MAX_RECORDS = 100

    fun loadRecords(ctx: Context): List<SavedCustomFormRecord> {
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_RECORDS_JSON, null) ?: return emptyList()
        return parseRecordsArray(raw)
    }

    fun upsertRecord(ctx: Context, record: SavedCustomFormRecord): List<SavedCustomFormRecord> {
        val existing = loadRecords(ctx).toMutableList()
        existing.removeAll { it.id == record.id }
        val normalized = record.copy(updatedAtMs = System.currentTimeMillis())
        existing.add(0, normalized)
        val trimmed = existing.take(MAX_RECORDS)
        saveRecords(ctx, trimmed)
        return trimmed
    }

    fun markSyncedToResultCard(
        ctx: Context,
        recordId: String,
        timestampMs: Long = System.currentTimeMillis()
    ): List<SavedCustomFormRecord> {
        val updated = loadRecords(ctx).map { rec ->
            if (rec.id == recordId) rec.copy(syncedToResultCardAtMs = timestampMs) else rec
        }
        saveRecords(ctx, updated)
        return updated
    }

    fun deleteRecord(ctx: Context, recordId: String): List<SavedCustomFormRecord> {
        val updated = loadRecords(ctx).filterNot { it.id == recordId }
        saveRecords(ctx, updated)
        return updated
    }

    fun clearAll(ctx: Context) {
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_RECORDS_JSON)
            .putLong(KEY_UPDATED_AT_MS, System.currentTimeMillis())
            .apply()
        LocalDataChangeBus.emitAreaChanged(LocalDataArea.CUSTOM_FORMS)
    }

    fun exportBackupJson(ctx: Context): JSONObject {
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val records = loadRecords(ctx)
        return JSONObject().apply {
            put("records", serializeRecordsArray(records))
            put("updatedAtMs", prefs.getLong(KEY_UPDATED_AT_MS, 0L))
        }
    }

    fun restoreFromBackupJson(ctx: Context, obj: JSONObject?) {
        if (obj == null) return
        val arr = obj.optJSONArray("records") ?: return
        val parsed = parseRecordsArray(arr.toString())
        LocalDataChangeBus.runWithoutEmitting {
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(KEY_RECORDS_JSON, serializeRecordsArray(parsed).toString())
                .putLong(
                    KEY_UPDATED_AT_MS,
                    obj.optLong("updatedAtMs", 0L).takeIf { it > 0L } ?: System.currentTimeMillis()
                )
                .apply()
        }
    }

    fun buildCsv(record: SavedCustomFormRecord, settings: Settings? = null): String {
        val clsLabel = if (settings != null) classNameBn(record.cls, settings) else classNameBn(record.cls)
        val termLabel = if (record.term in 1..3) termNameBn(record.term) else "প্রান্তিক ছাড়া"
        val headers = buildList {
            add("শ্রেণি")
            add("রোল")
            add("নাম")
            record.columns.forEach { col ->
                val lbl = if (col.workingDays != null) "${col.label} (কা:${col.workingDays})" else col.label
                add(lbl)
            }
            if (record.columns.none { it.id == BlankSheetCatalog.MONTHLY_TOTAL_ID } &&
                record.rows.any { it.totalPresent != null }
            ) {
                add("মোট উপস্থিত")
            }
        }
        fun esc(v: String): String {
            val clean = v.replace("\r", " ").replace("\n", " ")
            return if (clean.contains(',') || clean.contains('"')) "\"${clean.replace("\"", "\"\"")}\"" else clean
        }

        val includeExtraTotal = record.columns.none { it.id == BlankSheetCatalog.MONTHLY_TOTAL_ID } &&
            record.rows.any { it.totalPresent != null }

        return buildString {
            appendLine("# ${record.titleBn} | শ্রেণি: $clsLabel | $termLabel${record.termWorkingDays?.let { " | মোট কার্যদিবস: $it" }.orEmpty()}")
            appendLine(headers.joinToString(",") { esc(it) })
            record.rows.forEach { row ->
                val cells = buildList {
                    add(clsLabel)
                    add(row.roll?.toString().orEmpty())
                    add(row.name)
                    record.columns.forEach { col ->
                        add(row.values[col.id].orEmpty())
                    }
                    if (includeExtraTotal) {
                        add(row.totalPresent?.toString().orEmpty())
                    }
                }
                appendLine(cells.joinToString(",") { esc(it) })
            }
        }.trim()
    }

    private fun saveRecords(ctx: Context, records: List<SavedCustomFormRecord>) {
        val encoded = serializeRecordsArray(records).toString()
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getString(KEY_RECORDS_JSON, null) == encoded) return
        prefs.edit()
            .putString(KEY_RECORDS_JSON, encoded)
            .putLong(KEY_UPDATED_AT_MS, System.currentTimeMillis())
            .apply()
        LocalDataChangeBus.emitAreaChanged(LocalDataArea.CUSTOM_FORMS)
    }

    private fun serializeRecordsArray(records: List<SavedCustomFormRecord>): JSONArray = JSONArray().apply {
        records.forEach { rec ->
            put(JSONObject().apply {
                put("id", rec.id)
                put("cls", rec.cls)
                put("term", rec.term)
                put("titleBn", rec.titleBn)
                put("sheetKindName", rec.sheetKindName)
                if (rec.termWorkingDays != null) put("termWorkingDays", rec.termWorkingDays)
                if (rec.syncedToResultCardAtMs != null) put("syncedToResultCardAtMs", rec.syncedToResultCardAtMs)
                put("updatedAtMs", rec.updatedAtMs)
                put("columns", JSONArray().apply {
                    rec.columns.forEach { col ->
                        put(JSONObject().apply {
                            put("id", col.id)
                            put("label", col.label)
                            if (col.workingDays != null) put("workingDays", col.workingDays)
                        })
                    }
                })
                put("rows", JSONArray().apply {
                    rec.rows.forEach { row ->
                        put(JSONObject().apply {
                            put("rowKey", row.rowKey)
                            if (!row.studentId.isNullOrBlank()) put("studentId", row.studentId)
                            if (row.roll != null) put("roll", row.roll)
                            put("name", row.name)
                            if (row.totalPresent != null) put("totalPresent", row.totalPresent)
                            put("values", JSONObject().apply {
                                row.values.forEach { (k, v) -> put(k, v) }
                            })
                        })
                    }
                })
            })
        }
    }

    private fun parseRecordsArray(raw: String): List<SavedCustomFormRecord> {
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return (0 until arr.length()).mapNotNull { idx ->
            val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
            val id = obj.optString("id").trim()
            if (id.isBlank()) return@mapNotNull null
            val colsArr = obj.optJSONArray("columns") ?: JSONArray()
            val cols = (0 until colsArr.length()).mapNotNull { cIdx ->
                val cObj = colsArr.optJSONObject(cIdx) ?: return@mapNotNull null
                val cid = cObj.optString("id").trim()
                if (cid.isBlank()) return@mapNotNull null
                SavedFormColumn(
                    id = cid,
                    label = cObj.optString("label", cid).ifBlank { cid },
                    workingDays = if (cObj.has("workingDays") && !cObj.isNull("workingDays")) {
                        cObj.optInt("workingDays").takeIf { it > 0 }
                    } else null
                )
            }
            val rowsArr = obj.optJSONArray("rows") ?: JSONArray()
            val rows = (0 until rowsArr.length()).mapNotNull { rIdx ->
                val rObj = rowsArr.optJSONObject(rIdx) ?: return@mapNotNull null
                val valObj = rObj.optJSONObject("values") ?: JSONObject()
                val valMap = linkedMapOf<String, String>()
                val keys = valObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = valObj.optString(k)
                    if (v.isNotBlank()) valMap[k] = v
                }
                SavedCustomFormRow(
                    rowKey = rObj.optString("rowKey", "r_$rIdx"),
                    studentId = rObj.optString("studentId").takeIf { it.isNotBlank() },
                    roll = if (rObj.has("roll") && !rObj.isNull("roll")) rObj.optInt("roll").takeIf { it > 0 } else null,
                    name = rObj.optString("name", ""),
                    values = valMap,
                    totalPresent = if (rObj.has("totalPresent") && !rObj.isNull("totalPresent")) {
                        rObj.optInt("totalPresent").takeIf { it >= 0 }
                    } else null
                )
            }
            SavedCustomFormRecord(
                id = id,
                cls = obj.optInt("cls", 1).coerceIn(1, 20),
                term = obj.optInt("term", 1).coerceIn(-1, 3),
                titleBn = obj.optString("titleBn", "কাস্টম ফর্ম"),
                sheetKindName = obj.optString("sheetKindName", "CUSTOM_FORM"),
                columns = cols,
                termWorkingDays = if (obj.has("termWorkingDays") && !obj.isNull("termWorkingDays")) {
                    obj.optInt("termWorkingDays").takeIf { it > 0 }
                } else null,
                rows = rows,
                syncedToResultCardAtMs = if (obj.has("syncedToResultCardAtMs") && !obj.isNull("syncedToResultCardAtMs")) {
                    obj.optLong("syncedToResultCardAtMs").takeIf { it > 0L }
                } else null,
                updatedAtMs = obj.optLong("updatedAtMs", System.currentTimeMillis())
            )
        }.sortedByDescending { it.updatedAtMs }
    }
}
