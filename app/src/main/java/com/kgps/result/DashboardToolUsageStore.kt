package com.kgps.result

import android.content.Context
import org.json.JSONObject

enum class DashboardQuickToolId(
    val key: String,
    val defaultPriority: Int
) {
    TABULATION_PDF("tabulation_pdf", 0),
    ADMIT_CARD_PDF("admit_card_pdf", 1),
    BLANK_SHEET_PDF("blank_sheet_pdf", 2),
    AI_SCAN("ai_scan", 3),
    REPORT_CARD("report_card", 4),
    SEAT_PLAN_PDF("seat_plan_pdf", 5),
    TESTIMONIAL_PDF("testimonial_pdf", 6),
    BATCH_EDIT("batch_edit", 7),
    DATA_IMPORT("data_import", 8),
    BIRTH_CERT_SCAN("birth_cert_scan", 9),
    MONTHLY_RETURN_PDF("monthly_return_pdf", 10),
    CHILD_SURVEY("child_survey", 11),
    ATTENDANCE("attendance", 12),
    AGE_CALCULATOR("age_calculator", 13)
}

data class ToolUsageStat(
    val count: Int = 0,
    val lastUsedMs: Long = 0L
)

fun partitionQuickTools(
    availableIds: List<DashboardQuickToolId>,
    stats: Map<DashboardQuickToolId, ToolUsageStat>,
    primaryLimit: Int = 4
): Pair<List<DashboardQuickToolId>, List<DashboardQuickToolId>> {
    val sorted = availableIds.sortedWith(
        compareByDescending<DashboardQuickToolId> { stats[it]?.count ?: 0 }
            .thenByDescending { stats[it]?.lastUsedMs ?: 0L }
            .thenBy { it.defaultPriority }
    )
    return sorted.take(primaryLimit) to sorted.drop(primaryLimit)
}

object DashboardToolUsageStore {
    private const val PREFS_NAME = "kgps_dashboard_tool_usage"
    private const val KEY_COUNT_PREFIX = "count_"
    private const val KEY_LAST_PREFIX = "last_"
    private const val KEY_UPDATED_AT_MS = "usage_updated_at_ms"

    @Volatile
    private var sessionSnapshot: Map<DashboardQuickToolId, ToolUsageStat>? = null

    /**
     * Loads and freezes tool usage stats for the current app session so quick-action positions
     * remain stable while working, and updates take effect on the next app session.
     */
    fun getSessionSnapshotStats(context: Context): Map<DashboardQuickToolId, ToolUsageStat> {
        sessionSnapshot?.let { return it }
        return synchronized(this) {
            sessionSnapshot ?: loadFromPrefs(context).also { sessionSnapshot = it }
        }
    }

    fun loadFromPrefs(context: Context): Map<DashboardQuickToolId, ToolUsageStat> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return DashboardQuickToolId.entries.associateWith { id ->
            when (id) {
                DashboardQuickToolId.REPORT_CARD -> {
                    val c = prefs.getInt(KEY_COUNT_PREFIX + id.key, 0).coerceAtLeast(0) +
                        prefs.getInt(KEY_COUNT_PREFIX + "batch_print", 0).coerceAtLeast(0) +
                        prefs.getInt(KEY_COUNT_PREFIX + "all_pdf", 0).coerceAtLeast(0)
                    val l = maxOf(
                        prefs.getLong(KEY_LAST_PREFIX + id.key, 0L).coerceAtLeast(0L),
                        prefs.getLong(KEY_LAST_PREFIX + "batch_print", 0L).coerceAtLeast(0L),
                        prefs.getLong(KEY_LAST_PREFIX + "all_pdf", 0L).coerceAtLeast(0L)
                    )
                    ToolUsageStat(count = c, lastUsedMs = l)
                }

                DashboardQuickToolId.DATA_IMPORT -> {
                    val c = prefs.getInt(KEY_COUNT_PREFIX + id.key, 0).coerceAtLeast(0) +
                        prefs.getInt(KEY_COUNT_PREFIX + "csv_import", 0).coerceAtLeast(0) +
                        prefs.getInt(KEY_COUNT_PREFIX + "basic_import", 0).coerceAtLeast(0)
                    val l = maxOf(
                        prefs.getLong(KEY_LAST_PREFIX + id.key, 0L).coerceAtLeast(0L),
                        prefs.getLong(KEY_LAST_PREFIX + "csv_import", 0L).coerceAtLeast(0L),
                        prefs.getLong(KEY_LAST_PREFIX + "basic_import", 0L).coerceAtLeast(0L)
                    )
                    ToolUsageStat(count = c, lastUsedMs = l)
                }

                else -> ToolUsageStat(
                    count = prefs.getInt(KEY_COUNT_PREFIX + id.key, 0).coerceAtLeast(0),
                    lastUsedMs = prefs.getLong(KEY_LAST_PREFIX + id.key, 0L).coerceAtLeast(0L)
                )
            }
        }
    }

    /**
     * Persists the incremented usage count to SharedPreferences without mutating the current
     * session snapshot, so reordering only applies on the next session.
     */
    fun recordUsage(
        context: Context,
        toolId: DashboardQuickToolId,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val nextCount = prefs.getInt(KEY_COUNT_PREFIX + toolId.key, 0).coerceAtLeast(0) + 1
        prefs.edit()
            .putInt(KEY_COUNT_PREFIX + toolId.key, nextCount)
            .putLong(KEY_LAST_PREFIX + toolId.key, nowMs)
            .putLong(KEY_UPDATED_AT_MS, nowMs)
            .apply()
    }

    fun exportAllJson(context: Context): JSONObject {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val stats = loadFromPrefs(context)
        val itemsObj = JSONObject()
        stats.forEach { (id, st) ->
            if (st.count > 0 || st.lastUsedMs > 0L) {
                itemsObj.put(
                    id.key,
                    JSONObject().apply {
                        put("count", st.count)
                        put("lastUsedMs", st.lastUsedMs)
                    }
                )
            }
        }
        return JSONObject().apply {
            put("items", itemsObj)
            put("updatedAtMs", prefs.getLong(KEY_UPDATED_AT_MS, 0L))
        }
    }

    fun importAllJson(context: Context, obj: JSONObject?, replaceExisting: Boolean = false) {
        if (obj == null) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val itemsObj = obj.optJSONObject("items") ?: obj
        LocalDataChangeBus.runWithoutEmitting {
            val editor = prefs.edit()
            if (replaceExisting) {
                DashboardQuickToolId.entries.forEach { id ->
                    editor.remove(KEY_COUNT_PREFIX + id.key)
                    editor.remove(KEY_LAST_PREFIX + id.key)
                }
            }
            DashboardQuickToolId.entries.forEach { id ->
                val item = itemsObj.optJSONObject(id.key) ?: return@forEach
                val remoteCount = item.optInt("count", 0).coerceAtLeast(0)
                val remoteLast = item.optLong("lastUsedMs", 0L).coerceAtLeast(0L)
                val localCount = if (replaceExisting) 0 else prefs.getInt(KEY_COUNT_PREFIX + id.key, 0).coerceAtLeast(0)
                val localLast = if (replaceExisting) 0L else prefs.getLong(KEY_LAST_PREFIX + id.key, 0L).coerceAtLeast(0L)
                val finalCount = if (replaceExisting) remoteCount else maxOf(localCount, remoteCount)
                val finalLast = if (replaceExisting) remoteLast else maxOf(localLast, remoteLast)
                if (finalCount > 0 || finalLast > 0L) {
                    editor.putInt(KEY_COUNT_PREFIX + id.key, finalCount)
                    editor.putLong(KEY_LAST_PREFIX + id.key, finalLast)
                }
            }
            val remoteUpdated = obj.optLong("updatedAtMs", System.currentTimeMillis())
            editor.putLong(KEY_UPDATED_AT_MS, remoteUpdated)
            editor.apply()
            sessionSnapshot = null
        }
    }

    internal fun resetSessionSnapshotForTest() {
        sessionSnapshot = null
    }
}
