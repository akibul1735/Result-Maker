package com.kgps.result

import android.content.Context
import org.json.JSONObject

object TabulationLocalStore {
    private const val PREFS_NAME = "tabulation_prefs"
    private const val CONFIG_KEY = "tabulation_config_v1"
    private const val KEY_UPDATED_AT_MS = "tabulation_updated_at_ms"

    fun encodeConfigJson(cfg: TabulationConfig): JSONObject = JSONObject().apply {
        put("selectedClass", cfg.selectedClass)
        put("termScope", cfg.termScope.name)
        put("subjectDisplay", cfg.subjectDisplay.name)
        put("finalDisplay", cfg.finalDisplay.name)
        put("headerStyle", cfg.headerStyle.name)
        put("pageSize", cfg.pageSize.name)
        put("sortOrder", cfg.sortOrder.name)
        put("numeralMode", cfg.numeralMode.name)
        put("bnFontId", cfg.bnFontId)
        put("enFontId", cfg.enFontId)
        put("marginInches", cfg.safeMarginInches.toDouble())
        put("rowsPerPage", cfg.safeRowsPerPage)
        put("skipWrittenOnHalfSubjects", cfg.skipWrittenOnHalfSubjects)
        put("showTotal", cfg.showTotal)
        put("showHighest", cfg.showHighest)
        put("showPercentage", cfg.showPercentage)
        put("showGrade", cfg.showGrade)
        put("showMeritRank", cfg.showMeritRank)
        put("showFailCount", cfg.showFailCount)
        put("showSummaryFooter", cfg.showSummaryFooter)
        put("customTitle", cfg.customTitle)
        put("printColorMode", cfg.printColorMode.name)
        put("failMarkMode", cfg.failMarkMode.name)
        put("failCellShading", cfg.failCellShading)
        put("failCellUnderline", cfg.failCellUnderline)
        put("failCellBox", cfg.failCellBox)
        if (cfg.showTermPassFailOverride != null) {
            put("showTermPassFailOverride", cfg.showTermPassFailOverride)
        }
    }

    fun decodeConfigJson(
        o: JSONObject,
        fallback: TabulationConfig,
        allowedClasses: List<Int>? = null
    ): TabulationConfig {
        return try {
            val rawClass = o.optInt("selectedClass", fallback.selectedClass)
            val resolvedClass = if (allowedClasses != null && allowedClasses.isNotEmpty()) {
                rawClass.takeIf { it in allowedClasses } ?: fallback.selectedClass
            } else {
                rawClass
            }
            fallback.copy(
                selectedClass = resolvedClass,
                termScope = runCatching { TabulationTermScope.valueOf(o.optString("termScope")) }
                    .getOrDefault(fallback.termScope),
                subjectDisplay = runCatching { TabulationSubjectDisplay.valueOf(o.optString("subjectDisplay")) }
                    .getOrDefault(fallback.subjectDisplay),
                finalDisplay = runCatching { TabulationFinalDisplay.valueOf(o.optString("finalDisplay")) }
                    .getOrDefault(fallback.finalDisplay),
                headerStyle = runCatching { TabulationHeaderStyle.valueOf(o.optString("headerStyle")) }
                    .getOrDefault(fallback.headerStyle),
                pageSize = runCatching { TabulationPageSize.valueOf(o.optString("pageSize")) }
                    .getOrDefault(fallback.pageSize),
                sortOrder = runCatching { TabulationSortOrder.valueOf(o.optString("sortOrder")) }
                    .getOrDefault(fallback.sortOrder),
                numeralMode = runCatching { TabulationNumeralMode.valueOf(o.optString("numeralMode")) }
                    .getOrDefault(fallback.numeralMode),
                bnFontId = o.optString("bnFontId", fallback.bnFontId).ifBlank { fallback.bnFontId },
                enFontId = o.optString("enFontId", fallback.enFontId).ifBlank { fallback.enFontId },
                marginInches = o.optDouble("marginInches", fallback.marginInches.toDouble())
                    .toFloat()
                    .coerceIn(0.15f, 0.75f),
                rowsPerPage = o.optInt("rowsPerPage", fallback.rowsPerPage).coerceIn(12, 36),
                skipWrittenOnHalfSubjects = o.optBoolean(
                    "skipWrittenOnHalfSubjects",
                    fallback.skipWrittenOnHalfSubjects
                ),
                showTotal = o.optBoolean("showTotal", fallback.showTotal),
                showHighest = o.optBoolean("showHighest", fallback.showHighest),
                showPercentage = o.optBoolean("showPercentage", fallback.showPercentage),
                showGrade = o.optBoolean("showGrade", fallback.showGrade),
                showMeritRank = o.optBoolean("showMeritRank", fallback.showMeritRank),
                showFailCount = o.optBoolean("showFailCount", fallback.showFailCount),
                showSummaryFooter = o.optBoolean("showSummaryFooter", fallback.showSummaryFooter),
                customTitle = o.optString("customTitle", fallback.customTitle),
                printColorMode = runCatching { TabulationPrintColorMode.valueOf(o.optString("printColorMode")) }
                    .getOrDefault(fallback.printColorMode),
                failMarkMode = runCatching { TabulationFailMarkMode.valueOf(o.optString("failMarkMode")) }
                    .getOrDefault(fallback.failMarkMode),
                failCellShading = o.optBoolean("failCellShading", fallback.failCellShading),
                failCellUnderline = o.optBoolean("failCellUnderline", fallback.failCellUnderline),
                failCellBox = o.optBoolean("failCellBox", fallback.failCellBox),
                showTermPassFailOverride = if (o.has("showTermPassFailOverride")) {
                    o.optBoolean("showTermPassFailOverride")
                } else {
                    fallback.showTermPassFailOverride
                }
            )
        } catch (_: Exception) {
            fallback
        }
    }

    fun saveConfig(ctx: Context, cfg: TabulationConfig) {
        val encoded = encodeConfigJson(cfg).toString()
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getString(CONFIG_KEY, null) == encoded) return
        prefs.edit()
            .putString(CONFIG_KEY, encoded)
            .putLong(KEY_UPDATED_AT_MS, System.currentTimeMillis())
            .apply()
    }

    fun loadConfig(
        ctx: Context,
        fallback: TabulationConfig,
        allowedClasses: List<Int>? = null
    ): TabulationConfig {
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(CONFIG_KEY, null) ?: return fallback
        return try {
            decodeConfigJson(JSONObject(raw), fallback, allowedClasses)
        } catch (_: Exception) {
            fallback
        }
    }

    fun clearConfig(ctx: Context) {
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(CONFIG_KEY)
            .putLong(KEY_UPDATED_AT_MS, System.currentTimeMillis())
            .apply()
    }
}
