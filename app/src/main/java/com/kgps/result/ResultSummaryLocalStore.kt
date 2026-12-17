package com.kgps.result

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

object ResultSummaryLocalStore {
    private const val PREFS_NAME = "kgps_result_summary_prefs"
    private const val KEY_CONFIG_JSON = "config_json"
    private const val CUSTOM_SEAL_FILE = "result_summary_school_seal.png"
    private const val MAX_SEAL_BYTES = 1_500_000L

    fun loadConfig(
        ctx: Context,
        defaultConfig: ResultSummaryConfig
    ): ResultSummaryConfig {
        val prefs = ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CONFIG_JSON, null)
        if (raw.isNullOrBlank()) return defaultConfig
        return runCatching {
            val o = JSONObject(raw)
            val rowsArr = o.optJSONArray("rows")
            val parsedRows = buildList {
                if (rowsArr != null) {
                    for (i in 0 until rowsArr.length()) {
                        val r = rowsArr.optJSONObject(i) ?: continue
                        val clsId = r.optInt("classId", -1)
                        if (clsId !in 0..20) continue
                        add(
                            ResultSummaryRowEntry(
                                classId = clsId,
                                classLabel = r.optString("classLabel", ""),
                                included = r.optBoolean("included", clsId in 1..5),
                                totalText = r.optString("totalText", ""),
                                appearedText = r.optString("appearedText", ""),
                                passedText = r.optString("passedText", ""),
                                failedOverrideText = r.optString("failedOverrideText", ""),
                                passRateOverrideText = r.optString("passRateOverrideText", ""),
                                remark = r.optString("remark", ""),
                                isManuallyEdited = r.optBoolean("isManuallyEdited", false),
                                hasFetchedMarks = r.optBoolean("hasFetchedMarks", false)
                            )
                        )
                    }
                }
            }
            ResultSummaryConfig(
                selectedYearKey = o.optString("selectedYearKey", defaultConfig.selectedYearKey),
                customYearText = o.optString("customYearText", ""),
                examPreset = parseEnum(o.optString("examPreset"), defaultConfig.examPreset),
                customExamName = o.optString("customExamName", ""),
                dataSourceTerm = parseEnum(o.optString("dataSourceTerm"), defaultConfig.dataSourceTerm),
                schoolNameOverride = o.optString("schoolNameOverride", ""),
                schoolAddressOverride = o.optString("schoolAddressOverride", ""),
                customTitle = o.optString("customTitle", ""),
                rows = parsedRows,
                rowsInitialized = o.optBoolean("rowsInitialized", parsedRows.isNotEmpty()),
                numeralMode = parseEnum(o.optString("numeralMode"), defaultConfig.numeralMode),
                zeroPadTwoDigits = o.optBoolean("zeroPadTwoDigits", defaultConfig.zeroPadTwoDigits),
                rateBase = parseEnum(o.optString("rateBase"), defaultConfig.rateBase),
                ratePrecision = parseEnum(o.optString("ratePrecision"), defaultConfig.ratePrecision),
                showTotalPassRate = o.optBoolean("showTotalPassRate", defaultConfig.showTotalPassRate),
                totalPassRateOverrideText = o.optString("totalPassRateOverrideText", ""),
                totalRemarkText = o.optString("totalRemarkText", ""),
                remarkAlign = parseEnum(o.optString("remarkAlign"), defaultConfig.remarkAlign),
                bnFontId = o.optString("bnFontId", defaultConfig.bnFontId),
                enFontId = o.optString("enFontId", defaultConfig.enFontId),
                marginInches = o.optDouble("marginInches", defaultConfig.marginInches.toDouble()).toFloat(),
                headerTopGapPt = o.optDouble("headerTopGapPt", defaultConfig.headerTopGapPt.toDouble()).toFloat(),
                tableFontPt = o.optDouble("tableFontPt", defaultConfig.tableFontPt.toDouble()).toFloat(),
                rowHeightPt = o.optDouble("rowHeightPt", defaultConfig.rowHeightPt.toDouble()).toFloat(),
                headerShading = o.optBoolean("headerShading", defaultConfig.headerShading),
                zebraStriping = o.optBoolean("zebraStriping", defaultConfig.zebraStriping),
                showTitleRule = o.optBoolean("showTitleRule", defaultConfig.showTitleRule),
                colorMode = parseEnum(o.optString("colorMode"), defaultConfig.colorMode),
                logoMode = parseEnum(o.optString("logoMode"), defaultConfig.logoMode),
                logoPosition = parseEnum(o.optString("logoPosition"), defaultConfig.logoPosition),
                logoSizePt = o.optDouble("logoSizePt", defaultConfig.logoSizePt.toDouble()).toFloat(),
                showSignatureBlock = o.optBoolean("showSignatureBlock", defaultConfig.showSignatureBlock),
                signatureMode = parseEnum(o.optString("signatureMode"), defaultConfig.signatureMode),
                signatureTitle = o.optString("signatureTitle", defaultConfig.signatureTitle)
                    .ifBlank { defaultConfig.signatureTitle },
                signatureScale = o.optDouble("signatureScale", defaultConfig.signatureScale.toDouble()).toFloat(),
                showSignatureLine = o.optBoolean("showSignatureLine", defaultConfig.showSignatureLine),
                showSignatureDate = o.optBoolean("showSignatureDate", defaultConfig.showSignatureDate),
                signatureDateText = o.optString("signatureDateText", ""),
                signatureTopGapPt = o.optDouble("signatureTopGapPt", defaultConfig.signatureTopGapPt.toDouble()).toFloat(),
                showStampBlock = o.optBoolean("showStampBlock", defaultConfig.showStampBlock),
                stampLinesText = o.optString("stampLinesText", "")
            )
        }.getOrDefault(defaultConfig)
    }

    fun saveConfig(ctx: Context, config: ResultSummaryConfig) {
        val rowsArr = JSONArray().apply {
            config.rows.forEach { r ->
                put(
                    JSONObject().apply {
                        put("classId", r.classId)
                        put("classLabel", r.classLabel)
                        put("included", r.included)
                        put("totalText", r.totalText)
                        put("appearedText", r.appearedText)
                        put("passedText", r.passedText)
                        put("failedOverrideText", r.failedOverrideText)
                        put("passRateOverrideText", r.passRateOverrideText)
                        put("remark", r.remark)
                        put("isManuallyEdited", r.isManuallyEdited)
                        put("hasFetchedMarks", r.hasFetchedMarks)
                    }
                )
            }
        }
        val obj = JSONObject().apply {
            put("selectedYearKey", config.selectedYearKey)
            put("customYearText", config.customYearText)
            put("examPreset", config.examPreset.name)
            put("customExamName", config.customExamName)
            put("dataSourceTerm", config.dataSourceTerm.name)
            put("schoolNameOverride", config.schoolNameOverride)
            put("schoolAddressOverride", config.schoolAddressOverride)
            put("customTitle", config.customTitle)
            put("rows", rowsArr)
            put("rowsInitialized", config.rowsInitialized)
            put("numeralMode", config.numeralMode.name)
            put("zeroPadTwoDigits", config.zeroPadTwoDigits)
            put("rateBase", config.rateBase.name)
            put("ratePrecision", config.ratePrecision.name)
            put("showTotalPassRate", config.showTotalPassRate)
            put("totalPassRateOverrideText", config.totalPassRateOverrideText)
            put("totalRemarkText", config.totalRemarkText)
            put("remarkAlign", config.remarkAlign.name)
            put("bnFontId", config.bnFontId)
            put("enFontId", config.enFontId)
            put("marginInches", config.marginInches.toDouble())
            put("headerTopGapPt", config.headerTopGapPt.toDouble())
            put("tableFontPt", config.tableFontPt.toDouble())
            put("rowHeightPt", config.rowHeightPt.toDouble())
            put("headerShading", config.headerShading)
            put("zebraStriping", config.zebraStriping)
            put("showTitleRule", config.showTitleRule)
            put("colorMode", config.colorMode.name)
            put("logoMode", config.logoMode.name)
            put("logoPosition", config.logoPosition.name)
            put("logoSizePt", config.logoSizePt.toDouble())
            put("showSignatureBlock", config.showSignatureBlock)
            put("signatureMode", config.signatureMode.name)
            put("signatureTitle", config.signatureTitle)
            put("signatureScale", config.signatureScale.toDouble())
            put("showSignatureLine", config.showSignatureLine)
            put("showSignatureDate", config.showSignatureDate)
            put("signatureDateText", config.signatureDateText)
            put("signatureTopGapPt", config.signatureTopGapPt.toDouble())
            put("showStampBlock", config.showStampBlock)
            put("stampLinesText", config.stampLinesText)
        }
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CONFIG_JSON, obj.toString())
            .apply()
    }

    fun clearConfig(ctx: Context) {
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_CONFIG_JSON)
            .apply()
    }

    // ---------- Offline School Seal PNG ----------

    fun customSealFile(ctx: Context): File =
        File(ctx.applicationContext.filesDir, CUSTOM_SEAL_FILE)

    fun hasCustomSeal(ctx: Context): Boolean {
        val f = customSealFile(ctx)
        return f.exists() && f.length() in 1L..MAX_SEAL_BYTES
    }

    fun loadCustomSealBitmap(ctx: Context): Bitmap? {
        val f = customSealFile(ctx)
        if (!f.exists() || f.length() <= 0L) return null
        return runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull()
    }

    fun saveCustomSealFromUri(ctx: Context, uri: Uri): Boolean {
        val cleaned = AdmitCardLocalStore.decodeAndCleanSignatureFromUri(
            ctx = ctx,
            uri = uri,
            maxW = 720,
            maxH = 720
        ) ?: return false
        return try {
            FileOutputStream(customSealFile(ctx)).use { out ->
                cleaned.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            true
        } catch (_: Exception) {
            false
        } finally {
            if (!cleaned.isRecycled) cleaned.recycle()
        }
    }

    fun clearCustomSeal(ctx: Context) {
        runCatching {
            val f = customSealFile(ctx)
            if (f.exists()) f.delete()
        }
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, fallback: T): T {
        if (raw.isNullOrBlank()) return fallback
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
    }
}
