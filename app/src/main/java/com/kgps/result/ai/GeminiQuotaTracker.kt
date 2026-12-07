package com.kgps.result.ai

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ModelRateUsageSnapshot(
    val modelId: String,
    val defaultRpmLimit: Int,
    val effectiveRpmLimit: Int,
    val isCustomRpmLimit: Boolean,
    val rpmUsedLastMinute: Int,
    val dailyRequests: Int,
    val dailyTokens: Int,
    val lastPromptTokens: Int,
    val lastCandidatesTokens: Int,
    val lastTotalTokens: Int,
    val nextWindowFreeInSec: Int
)

/**
 * ডিভাইস-লোকাল মডেল-ভিত্তিক রেট লিমিট গার্ড ও লাইভ ব্যবহার ট্র্যাকার:
 * - ডিফল্ট প্রতি মিনিট সীমা:
 *   • Flash Lite -> ৬টি / মিনিট
 *   • Flash (নন-লাইট) -> ৩টি / মিনিট
 *   • অন্যান্য (Pro/Hydrogen ইত্যাদি) -> ২টি / মিনিট
 * - নির্বাচিত প্রতিটি মডেলের জন্য কাস্টম লিমিট (১..৩০/মিনিট) সংরক্ষণ ও রিসেট সমর্থন।
 * - Google API রেসপন্সের `usageMetadata` থেকে আসল টোকেন ও ৬০-সেকেন্ড স্লাইডিং RPM ট্র্যাক করে।
 */
object GeminiQuotaTracker {
    const val MIN_CUSTOM_RPM = 1
    const val MAX_CUSTOM_RPM = 30
    const val SLIDING_WINDOW_MS = 60_000L
    private const val SAFETY_PAD_MS = 250L

    private const val PREF_NAME = "gemini_api_prefs"
    private const val KEY_CUSTOM_RPM_LIMITS = "gemini_custom_rpm_limits_json"
    private const val KEY_DAILY_USAGE_DATE = "gemini_usage_daily_date"
    private const val KEY_DAILY_USAGE_JSON = "gemini_usage_daily_json"

    private val lock = Any()
    private val requestTimestampsByModel = HashMap<String, MutableList<Long>>()
    private val lastTokenStatsByModel = HashMap<String, Triple<Int, Int, Int>>() // prompt, candidates, total

    private val _usageVersion = MutableStateFlow(0L)
    val usageVersion: StateFlow<Long> = _usageVersion.asStateFlow()

    private fun cleanModelId(raw: String): String =
        raw.trim().removePrefix("models/").trim()

    fun defaultRpmLimitForModel(modelId: String): Int {
        val lower = cleanModelId(modelId).lowercase(Locale.ROOT)
        return when {
            lower.contains("lite") -> 6
            lower.contains("flash") -> 3
            else -> 2
        }
    }

    fun getCustomRpmLimits(context: Context): Map<String, Int> {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val raw = sp.getString(KEY_CUSTOM_RPM_LIMITS, null).orEmpty()
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = cleanModelId(keys.next())
                    val valInt = obj.optInt(key, -1)
                    if (key.isNotBlank() && valInt in MIN_CUSTOM_RPM..MAX_CUSTOM_RPM) {
                        put(key, valInt)
                    }
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun getEffectiveRpmLimit(context: Context, modelId: String): Int {
        val clean = cleanModelId(modelId)
        if (clean.isBlank()) return 3
        val custom = getCustomRpmLimits(context)[clean]
        return custom?.coerceIn(MIN_CUSTOM_RPM, MAX_CUSTOM_RPM) ?: defaultRpmLimitForModel(clean)
    }

    fun setCustomRpmLimit(context: Context, modelId: String, newLimit: Int?): Int {
        val clean = cleanModelId(modelId)
        if (clean.isBlank()) return 3
        val def = defaultRpmLimitForModel(clean)
        val clamped = newLimit?.coerceIn(MIN_CUSTOM_RPM, MAX_CUSTOM_RPM)
        synchronized(lock) {
            val current = getCustomRpmLimits(context).toMutableMap()
            if (clamped == null || clamped == def) {
                current.remove(clean)
            } else {
                current[clean] = clamped
            }
            val obj = JSONObject()
            current.forEach { (k, v) -> obj.put(k, v) }
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_CUSTOM_RPM_LIMITS, obj.toString())
                .apply()
            _usageVersion.value++
        }
        return clamped ?: def
    }

    private fun todayKey(nowMs: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date(nowMs))
    }

    private fun loadDailyCountersLocked(context: Context, today: String): MutableMap<String, Pair<Int, Int>> {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val storedDate = sp.getString(KEY_DAILY_USAGE_DATE, "").orEmpty()
        if (storedDate != today) {
            return mutableMapOf()
        }
        val raw = sp.getString(KEY_DAILY_USAGE_JSON, null).orEmpty()
        if (raw.isBlank()) return mutableMapOf()
        return runCatching {
            val obj = JSONObject(raw)
            val out = mutableMapOf<String, Pair<Int, Int>>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = cleanModelId(keys.next())
                val item = obj.optJSONObject(k) ?: continue
                val reqs = item.optInt("req", 0).coerceAtLeast(0)
                val toks = item.optInt("tok", 0).coerceAtLeast(0)
                if (k.isNotBlank()) out[k] = reqs to toks
            }
            out
        }.getOrDefault(mutableMapOf())
    }

    private fun saveDailyCountersLocked(
        context: Context,
        today: String,
        counters: Map<String, Pair<Int, Int>>
    ) {
        val obj = JSONObject()
        counters.forEach { (k, pair) ->
            obj.put(
                k,
                JSONObject().apply {
                    put("req", pair.first)
                    put("tok", pair.second)
                }
            )
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DAILY_USAGE_DATE, today)
            .putString(KEY_DAILY_USAGE_JSON, obj.toString())
            .apply()
    }

    fun recordRequestAttempt(
        context: Context,
        modelId: String,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val clean = cleanModelId(modelId)
        if (clean.isBlank()) return
        synchronized(lock) {
            val list = requestTimestampsByModel.getOrPut(clean) { mutableListOf() }
            list.removeAll { it < nowMs - SLIDING_WINDOW_MS }
            list.add(nowMs)

            val today = todayKey(nowMs)
            val daily = loadDailyCountersLocked(context, today)
            val prev = daily[clean] ?: (0 to 0)
            daily[clean] = (prev.first + 1) to prev.second
            saveDailyCountersLocked(context, today, daily)
            _usageVersion.value++
        }
    }

    fun recordResponseTokens(
        context: Context,
        modelId: String,
        promptTokens: Int,
        candidatesTokens: Int,
        totalTokens: Int,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val clean = cleanModelId(modelId)
        if (clean.isBlank()) return
        val safePrompt = promptTokens.coerceAtLeast(0)
        val safeCand = candidatesTokens.coerceAtLeast(0)
        val safeTotal = totalTokens.coerceAtLeast(safePrompt + safeCand)
        if (safeTotal <= 0) return

        synchronized(lock) {
            lastTokenStatsByModel[clean] = Triple(safePrompt, safeCand, safeTotal)
            val today = todayKey(nowMs)
            val daily = loadDailyCountersLocked(context, today)
            val prev = daily[clean] ?: (0 to 0)
            daily[clean] = prev.first to (prev.second + safeTotal)
            saveDailyCountersLocked(context, today, daily)
            _usageVersion.value++
        }
    }

    fun computeWaitMsBeforeNextRequest(
        context: Context,
        modelId: String,
        nowMs: Long = System.currentTimeMillis()
    ): Long {
        val clean = cleanModelId(modelId)
        if (clean.isBlank()) return 0L
        val limit = getEffectiveRpmLimit(context, clean)
        synchronized(lock) {
            val list = requestTimestampsByModel[clean] ?: return 0L
            list.removeAll { it < nowMs - SLIDING_WINDOW_MS }
            return computeWaitMsFromTimestamps(list, limit, nowMs)
        }
    }

    fun snapshotForModel(
        context: Context,
        modelId: String,
        nowMs: Long = System.currentTimeMillis()
    ): ModelRateUsageSnapshot {
        val clean = cleanModelId(modelId)
        val defLimit = defaultRpmLimitForModel(clean)
        val customMap = getCustomRpmLimits(context)
        val customVal = customMap[clean]
        val effLimit = customVal ?: defLimit
        synchronized(lock) {
            val list = requestTimestampsByModel[clean]
            list?.removeAll { it < nowMs - SLIDING_WINDOW_MS }
            val recentList = list?.toList().orEmpty()
            val rpmUsed = recentList.size
            val waitMs = computeWaitMsFromTimestamps(recentList, effLimit, nowMs)
            val waitSec = if (waitMs <= 0L) 0 else ((waitMs + 999L) / 1000L).toInt()
            val today = todayKey(nowMs)
            val daily = loadDailyCountersLocked(context, today)[clean] ?: (0 to 0)
            val lastTok = lastTokenStatsByModel[clean] ?: Triple(0, 0, 0)
            return ModelRateUsageSnapshot(
                modelId = clean,
                defaultRpmLimit = defLimit,
                effectiveRpmLimit = effLimit,
                isCustomRpmLimit = customVal != null,
                rpmUsedLastMinute = rpmUsed,
                dailyRequests = daily.first,
                dailyTokens = daily.second,
                lastPromptTokens = lastTok.first,
                lastCandidatesTokens = lastTok.second,
                lastTotalTokens = lastTok.third,
                nextWindowFreeInSec = waitSec
            )
        }
    }

    fun snapshotForAllModels(
        context: Context,
        modelIds: List<String>,
        nowMs: Long = System.currentTimeMillis()
    ): Map<String, ModelRateUsageSnapshot> {
        val distinctClean = modelIds.map { cleanModelId(it) }.filter { it.isNotBlank() }.distinct()
        return distinctClean.associateWith { id -> snapshotForModel(context, id, nowMs) }
    }

    internal fun countRequestsInWindow(
        timestamps: List<Long>,
        nowMs: Long,
        windowMs: Long = SLIDING_WINDOW_MS
    ): Int {
        val cutoff = nowMs - windowMs
        return timestamps.count { it in cutoff..nowMs }
    }

    internal fun computeWaitMsFromTimestamps(
        timestamps: List<Long>,
        rpmLimit: Int,
        nowMs: Long,
        windowMs: Long = SLIDING_WINDOW_MS
    ): Long {
        val safeLimit = rpmLimit.coerceAtLeast(1)
        val cutoff = nowMs - windowMs
        val active = timestamps.filter { it in cutoff..nowMs }.sorted()
        if (active.size < safeLimit) return 0L
        val oldestBlockingIdx = active.size - safeLimit
        val blockingTs = active[oldestBlockingIdx]
        val unlockAt = blockingTs + windowMs + SAFETY_PAD_MS
        return (unlockAt - nowMs).coerceAtLeast(0L)
    }
}
