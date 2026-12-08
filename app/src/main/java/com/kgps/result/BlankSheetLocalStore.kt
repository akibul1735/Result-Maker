package com.kgps.result

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object BlankSheetLocalStore {
    private const val PREFS_NAME = "blank_sheet_prefs"
    private const val CONFIG_KEY = "blank_sheet_config_v1"
    private const val CUSTOM_PRESETS_KEY = "blank_sheet_custom_presets_v1"
    private const val KEY_UPDATED_AT_MS = "blank_updated_at_ms"

    fun encodeConfigJson(cfg: BlankSheetConfig): JSONObject {
        val colsArray = JSONArray().apply {
            cfg.columns.forEach { col ->
                put(
                    JSONObject().apply {
                        put("id", col.id)
                        put("titleBn", col.titleBn)
                        put("widthWeight", col.widthWeight.toDouble())
                        put("fillWith", col.fillWith.name)
                        put("align", col.align.name)
                        if (col.compKey != null) put("compKey", col.compKey)
                        put("isCustom", col.isCustom)
                        put("groupBn", col.groupBn ?: "")
                        put("pickerLabelBn", col.pickerLabelBn)
                        put("headerSplitMode", col.headerSplitMode.name)
                        put("headerSplitParts", JSONArray(col.headerSplitParts))
                    }
                )
            }
        }
        val wdObj = JSONObject().apply {
            cfg.workingDaysByTerm.forEach { (k, v) ->
                put(k.toString(), v)
            }
        }
        val monthWdObj = JSONObject().apply {
            cfg.monthlyWorkingDays.forEach { (m, v) ->
                if (v.isNotBlank()) put(m.toString(), v)
            }
        }
        val fitPagesObj = JSONObject().apply {
            cfg.autoFitPagesByClass.forEach { (clsId, pages) ->
                put(clsId.toString(), pages.coerceIn(1, 20))
            }
        }
        return JSONObject().apply {
            if (cfg.subjectKey != null) put("subjectKey", cfg.subjectKey) else put("subjectKeyIsNull", true)
            put("customSubjectTitle", cfg.customSubjectTitle)
            put("term", cfg.term)
            put("customTermTitle", cfg.customTermTitle)
            put("columns", colsArray)
            put("rowsPerPage", cfg.rowsPerPage)
            put("rowFitMode", cfg.rowFitMode.name)
            put("autoFitPageCount", cfg.autoFitPageCount.coerceIn(1, 20))
            put("autoFitPagesByClass", fitPagesObj)
            put("orientation", cfg.orientation.name)
            put("numeralStyle", cfg.numeralStyle.name)
            put("autoFillRollAndName", cfg.autoFillRollAndName)
            put("showSubjectMaxInHeader", cfg.showSubjectMaxInHeader)
            put("extraBlankRowsPerClass", cfg.extraBlankRowsPerClass)
            put("fillRemainingPageRows", cfg.fillRemainingPageRows)
            put("showSharedWorkingDaysHeader", cfg.showSharedWorkingDaysHeader)
            put("workingDaysByTerm", wdObj)
            put("includeQrCode", cfg.includeQrCode)
            put("includeBarcode", cfg.includeBarcode)
            put("bottomCodeStyle", cfg.bottomCodeStyle.name)
            put("hideTermInHeader", cfg.hideTermInHeader)
            put("monthlyWorkingDays", monthWdObj)
        }
    }

    fun decodeConfigJson(o: JSONObject, fallback: BlankSheetConfig): BlankSheetConfig {
        return try {
            val restoredCols = mutableListOf<BlankSheetColumn>()
            val colsArr = o.optJSONArray("columns")
            if (colsArr != null) {
                for (i in 0 until colsArr.length()) {
                    val cObj = colsArr.optJSONObject(i) ?: continue
                    val id = cObj.optString("id")
                    if (id.isBlank()) continue
                    val catalogCol = BlankSheetCatalog.byId(id)
                    val savedSplitMode = runCatching {
                        BlankHeaderSplitMode.valueOf(cObj.optString("headerSplitMode"))
                    }.getOrDefault(BlankHeaderSplitMode.NONE)
                    val savedSplitParts = buildList {
                        val arr = cObj.optJSONArray("headerSplitParts")
                        if (arr != null) {
                            for (j in 0 until arr.length()) {
                                add(arr.optString(j))
                            }
                        }
                    }
                    if (catalogCol != null && !cObj.optBoolean("isCustom", false)) {
                        val savedWeight = cObj.optDouble("widthWeight", catalogCol.widthWeight.toDouble())
                            .toFloat()
                            .coerceIn(0.4f, 4.0f)
                        val savedTitle = cObj.optString("titleBn").takeIf { it.isNotBlank() } ?: catalogCol.titleBn
                        val savedGroup = if (cObj.has("groupBn")) {
                            cObj.optString("groupBn").takeIf { it.isNotBlank() }
                        } else {
                            catalogCol.groupBn
                        }
                        val savedPicker = cObj.optString("pickerLabelBn").takeIf { it.isNotBlank() }
                            ?: catalogCol.pickerLabelBn
                        val legacyMonthNum = BlankSheetCatalog.monthFromColId(catalogCol.id)
                        val isLegacyUntouchedMonthly = savedSplitMode == BlankHeaderSplitMode.NONE &&
                            savedSplitParts.isEmpty() && (
                            (legacyMonthNum != null &&
                                savedTitle == "${BlankSheetCatalog.MONTH_SHORT_NAMES_BN[legacyMonthNum - 1]}\nউপস্থিত") ||
                                (catalogCol.id == BlankSheetCatalog.MONTHLY_TOTAL_ID && savedTitle == "মোট")
                            )
                        restoredCols.add(
                            catalogCol.copy(
                                titleBn = if (isLegacyUntouchedMonthly) catalogCol.titleBn else savedTitle,
                                widthWeight = savedWeight,
                                groupBn = savedGroup,
                                pickerLabelBn = savedPicker,
                                headerSplitMode = if (isLegacyUntouchedMonthly) catalogCol.headerSplitMode else savedSplitMode,
                                headerSplitParts = if (isLegacyUntouchedMonthly) catalogCol.headerSplitParts else savedSplitParts
                            )
                        )
                    } else {
                        val title = cObj.optString("titleBn")
                        if (title.isNotBlank()) {
                            restoredCols.add(
                                BlankSheetColumn(
                                    id = id,
                                    titleBn = title,
                                    widthWeight = cObj.optDouble("widthWeight", 1.0).toFloat().coerceIn(0.4f, 4.0f),
                                    fillWith = runCatching { BlankColFill.valueOf(cObj.optString("fillWith")) }
                                        .getOrDefault(BlankColFill.NONE),
                                    align = runCatching { BlankColAlign.valueOf(cObj.optString("align")) }
                                        .getOrDefault(BlankColAlign.CENTER),
                                    compKey = cObj.optString("compKey").takeIf { it.isNotBlank() },
                                    isCustom = cObj.optBoolean("isCustom", true),
                                    groupBn = cObj.optString("groupBn").takeIf { it.isNotBlank() },
                                    pickerLabelBn = cObj.optString("pickerLabelBn", title).ifBlank { title },
                                    headerSplitMode = savedSplitMode,
                                    headerSplitParts = savedSplitParts
                                )
                            )
                        }
                    }
                }
            }
            val wdMap = mutableMapOf<Int, String>()
            o.optJSONObject("workingDaysByTerm")?.let { wdObj ->
                val keys = wdObj.keys()
                while (keys.hasNext()) {
                    val kStr = keys.next()
                    val kInt = kStr.toIntOrNull() ?: continue
                    val v = wdObj.optString(kStr)
                    if (v.isNotBlank()) wdMap[kInt] = v
                }
            }
            val monthWdMap = mutableMapOf<Int, String>()
            o.optJSONObject("monthlyWorkingDays")?.let { mObj ->
                val keys = mObj.keys()
                while (keys.hasNext()) {
                    val kStr = keys.next()
                    val mInt = kStr.toIntOrNull() ?: continue
                    val v = mObj.optString(kStr)
                    if (mInt in 1..12 && v.isNotBlank()) monthWdMap[mInt] = v
                }
            }
            val fitPagesMap = mutableMapOf<Int, Int>()
            o.optJSONObject("autoFitPagesByClass")?.let { fObj ->
                val keys = fObj.keys()
                while (keys.hasNext()) {
                    val kStr = keys.next()
                    val clsId = kStr.toIntOrNull() ?: continue
                    val pages = fObj.optInt(kStr, -1)
                    if (pages in 1..20) fitPagesMap[clsId] = pages
                }
            }
            val subjectKey = if (o.optBoolean("subjectKeyIsNull", false)) {
                null
            } else {
                o.optString("subjectKey", fallback.subjectKey ?: "BAN").ifBlank { null }
            }
            fallback.copy(
                subjectKey = subjectKey,
                customSubjectTitle = o.optString("customSubjectTitle", fallback.customSubjectTitle),
                term = o.optInt("term", fallback.term).coerceIn(-1, 3),
                customTermTitle = o.optString("customTermTitle", fallback.customTermTitle),
                columns = restoredCols.ifEmpty { fallback.columns },
                rowsPerPage = o.optInt("rowsPerPage", fallback.rowsPerPage).coerceIn(5, 50),
                rowFitMode = runCatching { BlankSheetRowFitMode.valueOf(o.optString("rowFitMode")) }
                    .getOrDefault(fallback.rowFitMode),
                autoFitPageCount = o.optInt("autoFitPageCount", fallback.autoFitPageCount).coerceIn(1, 20),
                autoFitPagesByClass = fitPagesMap.ifEmpty { fallback.autoFitPagesByClass },
                orientation = runCatching { BlankSheetOrientation.valueOf(o.optString("orientation")) }
                    .getOrDefault(fallback.orientation),
                numeralStyle = runCatching { BlankNumeralStyle.valueOf(o.optString("numeralStyle")) }
                    .getOrDefault(fallback.numeralStyle),
                autoFillRollAndName = o.optBoolean("autoFillRollAndName", fallback.autoFillRollAndName),
                showSubjectMaxInHeader = o.optBoolean("showSubjectMaxInHeader", fallback.showSubjectMaxInHeader),
                extraBlankRowsPerClass = o.optInt("extraBlankRowsPerClass", fallback.extraBlankRowsPerClass).coerceIn(0, 20),
                fillRemainingPageRows = o.optBoolean("fillRemainingPageRows", fallback.fillRemainingPageRows),
                showSharedWorkingDaysHeader = o.optBoolean("showSharedWorkingDaysHeader", fallback.showSharedWorkingDaysHeader),
                workingDaysByTerm = wdMap.ifEmpty { fallback.workingDaysByTerm },
                includeQrCode = o.optBoolean("includeQrCode", fallback.includeQrCode),
                includeBarcode = o.optBoolean("includeBarcode", fallback.includeBarcode),
                bottomCodeStyle = runCatching { BlankBottomCodeStyle.valueOf(o.optString("bottomCodeStyle")) }
                    .getOrDefault(fallback.bottomCodeStyle),
                hideTermInHeader = o.optBoolean("hideTermInHeader", fallback.hideTermInHeader),
                monthlyWorkingDays = monthWdMap.ifEmpty { fallback.monthlyWorkingDays }
            )
        } catch (_: Exception) {
            fallback
        }
    }

    fun encodeCustomPresetsJson(presets: List<SavedBlankSheetPreset>): JSONArray = JSONArray().apply {
        presets.forEach { preset ->
            put(
                JSONObject().apply {
                    put("id", preset.id)
                    put("nameBn", preset.nameBn)
                    put("updatedAtMs", preset.updatedAtMs)
                    put("config", encodeConfigJson(preset.config))
                }
            )
        }
    }

    fun decodeCustomPresetsJson(
        arr: JSONArray?,
        fallbackConfig: BlankSheetConfig = BlankSheetConfig()
    ): List<SavedBlankSheetPreset> {
        if (arr == null) return emptyList()
        val out = mutableListOf<SavedBlankSheetPreset>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val id = item.optString("id").trim()
            val nameBn = item.optString("nameBn").trim()
            val cfgObj = item.optJSONObject("config") ?: continue
            if (id.isEmpty() || nameBn.isEmpty()) continue
            out.add(
                SavedBlankSheetPreset(
                    id = id,
                    nameBn = nameBn,
                    config = decodeConfigJson(cfgObj, fallbackConfig),
                    updatedAtMs = item.optLong("updatedAtMs", 0L)
                )
            )
        }
        return out
    }

    fun saveConfig(ctx: Context, cfg: BlankSheetConfig) {
        val encoded = encodeConfigJson(cfg).toString()
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getString(CONFIG_KEY, null) == encoded) return
        prefs.edit()
            .putString(CONFIG_KEY, encoded)
            .putLong(KEY_UPDATED_AT_MS, System.currentTimeMillis())
            .apply()
    }

    fun loadCustomPresets(
        ctx: Context,
        fallbackConfig: BlankSheetConfig = BlankSheetConfig()
    ): List<SavedBlankSheetPreset> {
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(CUSTOM_PRESETS_KEY, null) ?: return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return decodeCustomPresetsJson(arr, fallbackConfig)
    }

    fun saveCustomPresets(ctx: Context, presets: List<SavedBlankSheetPreset>) {
        val encoded = encodeCustomPresetsJson(presets).toString()
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(CUSTOM_PRESETS_KEY, encoded)
            .putLong(KEY_UPDATED_AT_MS, System.currentTimeMillis())
            .apply()
        LocalDataChangeBus.emitAreaChanged(LocalDataArea.BLANK_SHEET)
    }

    fun upsertCustomPreset(
        ctx: Context,
        preset: SavedBlankSheetPreset
    ): List<SavedBlankSheetPreset> {
        val current = loadCustomPresets(ctx).toMutableList()
        val clean = preset.copy(
            id = preset.id.ifBlank { "BP_${System.currentTimeMillis()}" },
            nameBn = preset.nameBn.trim().ifBlank { "কাস্টম প্রিসেট" },
            updatedAtMs = System.currentTimeMillis()
        )
        val idx = current.indexOfFirst { it.id == clean.id }
        if (idx >= 0) {
            current[idx] = clean
        } else {
            current.add(0, clean)
        }
        saveCustomPresets(ctx, current)
        return current
    }

    fun deleteCustomPreset(ctx: Context, presetId: String): List<SavedBlankSheetPreset> {
        if (presetId.startsWith("DEFAULT_")) return loadCustomPresets(ctx)
        val next = loadCustomPresets(ctx).filterNot { it.id == presetId }
        saveCustomPresets(ctx, next)
        return next
    }

    fun exportAllJson(ctx: Context): JSONObject {
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return JSONObject().apply {
            prefs.getString(CONFIG_KEY, null)?.takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { put("config", JSONObject(raw)) }
            }
            prefs.getString(CUSTOM_PRESETS_KEY, null)?.takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { put("customPresets", JSONArray(raw)) }
            }
            put("updatedAtMs", prefs.getLong(KEY_UPDATED_AT_MS, 0L))
        }
    }

    fun importAllJson(
        ctx: Context,
        obj: JSONObject?,
        onlyIfNewer: Boolean = false
    ) {
        if (obj == null) return
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val localUpdated = prefs.getLong(KEY_UPDATED_AT_MS, 0L)
        val remoteUpdated = obj.optLong("updatedAtMs", 0L)
        if (onlyIfNewer && localUpdated > 0L && remoteUpdated in 1L until localUpdated) return

        val cfg = obj.optJSONObject("config")
        val customPresets = obj.optJSONArray("customPresets")
        if (cfg == null && customPresets == null) return

        LocalDataChangeBus.runWithoutEmitting {
            val editor = prefs.edit()
            if (cfg != null) editor.putString(CONFIG_KEY, cfg.toString())
            if (customPresets != null) editor.putString(CUSTOM_PRESETS_KEY, customPresets.toString())
            editor.putLong(KEY_UPDATED_AT_MS, if (remoteUpdated > 0L) remoteUpdated else System.currentTimeMillis())
            editor.apply()
        }
    }

    fun loadConfig(ctx: Context, fallback: BlankSheetConfig): BlankSheetConfig {
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(CONFIG_KEY, null) ?: return fallback
        return try {
            decodeConfigJson(JSONObject(raw), fallback)
        } catch (_: Exception) {
            fallback
        }
    }
}
