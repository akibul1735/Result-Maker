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

            // Migrate legacy single marginInches if 4-side margins aren't stored yet
            val legacyMargin = if (o.has("marginInches")) {
                o.optDouble("marginInches", defaultConfig.marginLeftInches.toDouble()).toFloat()
            } else {
                null
            }
            val marginTop = o.optDouble("marginTopInches", (legacyMargin ?: defaultConfig.marginTopInches).toDouble()).toFloat()
            val marginBottom = o.optDouble("marginBottomInches", (legacyMargin ?: defaultConfig.marginBottomInches).toDouble()).toFloat()
            val marginLeft = o.optDouble("marginLeftInches", (legacyMargin ?: defaultConfig.marginLeftInches).toDouble()).toFloat()
            val marginRight = o.optDouble("marginRightInches", (legacyMargin ?: defaultConfig.marginRightInches).toDouble()).toFloat()

            // Migrate legacy single logoMode/logoPosition if dual-logo keys aren't stored yet
            var showLeft = defaultConfig.showLeftLogo
            var leftAsset = defaultConfig.leftLogoAsset
            var showRight = defaultConfig.showRightLogo
            var rightAsset = defaultConfig.rightLogoAsset
            var logoColor = defaultConfig.logoColorMode
            if (o.has("showLeftLogo") || o.has("showRightLogo")) {
                showLeft = o.optBoolean("showLeftLogo", defaultConfig.showLeftLogo)
                leftAsset = parseEnum(o.optString("leftLogoAsset"), defaultConfig.leftLogoAsset)
                showRight = o.optBoolean("showRightLogo", defaultConfig.showRightLogo)
                rightAsset = parseEnum(o.optString("rightLogoAsset"), defaultConfig.rightLogoAsset)
                logoColor = parseEnum(o.optString("logoColorMode"), defaultConfig.logoColorMode)
            } else if (o.has("logoMode")) {
                val mappedAsset = when (o.optString("logoMode")) {
                    "CUSTOM_SEAL" -> ResultSummaryHeaderAsset.CUSTOM_SEAL
                    "HUB_WATERMARK" -> ResultSummaryHeaderAsset.HUB_WATERMARK
                    "DPE_SIMPLE" -> {
                        logoColor = ResultSummaryLogoColorMode.BW
                        ResultSummaryHeaderAsset.DPE_LOGO
                    }
                    "DPE_COLOR" -> ResultSummaryHeaderAsset.DPE_LOGO
                    else -> null
                }
                if (mappedAsset != null) {
                    val pos = o.optString("logoPosition", "LEFT")
                    if (pos == "RIGHT") {
                        showRight = true
                        rightAsset = mappedAsset
                    } else {
                        showLeft = true
                        leftAsset = mappedAsset
                    }
                }
            }

            // Migrate legacy signatureMode -> showSignatureImage
            val showSigImage = if (o.has("showSignatureImage")) {
                o.optBoolean("showSignatureImage", defaultConfig.showSignatureImage)
            } else {
                o.optString("signatureMode", "IMAGE_AND_TITLE") != "TITLE_ONLY"
            }

            // Migrate legacy multiline stampLinesText -> 4 individual overrides
            val legacyStampLines = o.optString("stampLinesText", "")
                .takeIf { it.isNotBlank() }
                ?.lines()
                ?.map { it.trim() }
                .orEmpty()
            val stampName = if (o.has("stampNameOverride")) {
                o.optString("stampNameOverride", "")
            } else {
                legacyStampLines.getOrElse(0) { "" }
            }
            val stampDesig = if (o.has("stampDesignationOverride")) {
                o.optString("stampDesignationOverride", "")
            } else {
                legacyStampLines.getOrElse(1) { "" }
            }
            val stampSchool = if (o.has("stampSchoolOverride")) {
                o.optString("stampSchoolOverride", "")
            } else {
                legacyStampLines.getOrElse(2) { "" }
            }
            val stampAddr = if (o.has("stampAddressOverride")) {
                o.optString("stampAddressOverride", "")
            } else {
                legacyStampLines.getOrElse(3) { "" }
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
                linkMargins = o.optBoolean("linkMargins", defaultConfig.linkMargins),
                marginTopInches = marginTop,
                marginBottomInches = marginBottom,
                marginLeftInches = marginLeft,
                marginRightInches = marginRight,
                headerTopGapPt = o.optDouble("headerTopGapPt", defaultConfig.headerTopGapPt.toDouble()).toFloat(),
                tableFontPt = o.optDouble("tableFontPt", defaultConfig.tableFontPt.toDouble()).toFloat(),
                rowHeightPt = o.optDouble("rowHeightPt", defaultConfig.rowHeightPt.toDouble()).toFloat(),
                headerShading = o.optBoolean("headerShading", defaultConfig.headerShading),
                zebraStriping = o.optBoolean("zebraStriping", defaultConfig.zebraStriping),
                showPadDivider = o.optBoolean("showPadDivider", defaultConfig.showPadDivider),
                padDividerStyle = parseEnum(o.optString("padDividerStyle"), defaultConfig.padDividerStyle),
                padDividerGapBelowPt = o.optDouble("padDividerGapBelowPt", defaultConfig.padDividerGapBelowPt.toDouble()).toFloat(),
                showTitleRule = if (o.has("showPadDivider")) {
                    o.optBoolean("showTitleRule", defaultConfig.showTitleRule)
                } else {
                    defaultConfig.showTitleRule
                },
                colorMode = parseEnum(o.optString("colorMode"), defaultConfig.colorMode),
                showLeftLogo = showLeft,
                leftLogoAsset = leftAsset,
                showRightLogo = showRight,
                rightLogoAsset = rightAsset,
                logoColorMode = logoColor,
                logoSizePt = o.optDouble("logoSizePt", defaultConfig.logoSizePt.toDouble()).toFloat(),
                showSignatureBlock = o.optBoolean("showSignatureBlock", defaultConfig.showSignatureBlock),
                showSignatureImage = showSigImage,
                showSignatureTitle = o.optBoolean("showSignatureTitle", defaultConfig.showSignatureTitle),
                signatureTitle = o.optString("signatureTitle", defaultConfig.signatureTitle)
                    .ifBlank { defaultConfig.signatureTitle },
                signatureScale = o.optDouble("signatureScale", defaultConfig.signatureScale.toDouble()).toFloat(),
                showSignatureLine = o.optBoolean("showSignatureLine", defaultConfig.showSignatureLine),
                showSignatureDate = o.optBoolean("showSignatureDate", defaultConfig.showSignatureDate),
                signatureDateText = o.optString("signatureDateText", ""),
                signatureTopGapPt = o.optDouble("signatureTopGapPt", defaultConfig.signatureTopGapPt.toDouble()).toFloat(),
                showStampBlock = o.optBoolean("showStampBlock", defaultConfig.showStampBlock),
                showStampName = o.optBoolean("showStampName", defaultConfig.showStampName),
                showStampDesignation = o.optBoolean("showStampDesignation", defaultConfig.showStampDesignation),
                showStampSchool = o.optBoolean("showStampSchool", defaultConfig.showStampSchool),
                showStampAddress = o.optBoolean("showStampAddress", defaultConfig.showStampAddress),
                stampNameOverride = stampName,
                stampDesignationOverride = stampDesig,
                stampSchoolOverride = stampSchool,
                stampAddressOverride = stampAddr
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
            put("linkMargins", config.linkMargins)
            put("marginTopInches", config.marginTopInches.toDouble())
            put("marginBottomInches", config.marginBottomInches.toDouble())
            put("marginLeftInches", config.marginLeftInches.toDouble())
            put("marginRightInches", config.marginRightInches.toDouble())
            put("headerTopGapPt", config.headerTopGapPt.toDouble())
            put("tableFontPt", config.tableFontPt.toDouble())
            put("rowHeightPt", config.rowHeightPt.toDouble())
            put("headerShading", config.headerShading)
            put("zebraStriping", config.zebraStriping)
            put("showPadDivider", config.showPadDivider)
            put("padDividerStyle", config.padDividerStyle.name)
            put("padDividerGapBelowPt", config.padDividerGapBelowPt.toDouble())
            put("showTitleRule", config.showTitleRule)
            put("colorMode", config.colorMode.name)
            put("showLeftLogo", config.showLeftLogo)
            put("leftLogoAsset", config.leftLogoAsset.name)
            put("showRightLogo", config.showRightLogo)
            put("rightLogoAsset", config.rightLogoAsset.name)
            put("logoColorMode", config.logoColorMode.name)
            put("logoSizePt", config.logoSizePt.toDouble())
            put("showSignatureBlock", config.showSignatureBlock)
            put("showSignatureImage", config.showSignatureImage)
            put("showSignatureTitle", config.showSignatureTitle)
            put("signatureTitle", config.signatureTitle)
            put("signatureScale", config.signatureScale.toDouble())
            put("showSignatureLine", config.showSignatureLine)
            put("showSignatureDate", config.showSignatureDate)
            put("signatureDateText", config.signatureDateText)
            put("signatureTopGapPt", config.signatureTopGapPt.toDouble())
            put("showStampBlock", config.showStampBlock)
            put("showStampName", config.showStampName)
            put("showStampDesignation", config.showStampDesignation)
            put("showStampSchool", config.showStampSchool)
            put("showStampAddress", config.showStampAddress)
            put("stampNameOverride", config.stampNameOverride)
            put("stampDesignationOverride", config.stampDesignationOverride)
            put("stampSchoolOverride", config.stampSchoolOverride)
            put("stampAddressOverride", config.stampAddressOverride)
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
