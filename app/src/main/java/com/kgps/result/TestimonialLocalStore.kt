package com.kgps.result

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

object TestimonialLocalStore {
    private const val PREFS_NAME = "testimonial_maker_prefs"
    private const val CONFIG_KEY = "testimonial_config_v1"
    private const val CLASSIC_CONFIG_KEY = "testimonial_config_classic_v1"
    private const val CORNER_CONFIG_KEY = "testimonial_config_corner_v1"
    private const val COMPLETION_CLASSIC_CONFIG_KEY = "testimonial_completion_classic_v1"
    private const val COMPLETION_CORNER_CONFIG_KEY = "testimonial_completion_corner_v1"
    private const val LAST_TEMPLATE_KEY = "testimonial_last_template_v1"
    private const val LAST_DOC_MODE_KEY = "testimonial_last_doc_mode_v1"
    private const val OVERRIDES_KEY = "testimonial_overrides_v1"
    private const val KEY_UPDATED_AT_MS = "testimonial_updated_at_ms"

    private const val CURRENT_SCHEMA_VERSION = 9

    private fun bucketKeyFor(
        template: TestimonialLayoutTemplate,
        isCompletion: Boolean = false
    ): String = if (isCompletion) {
        if (template.isClassic) COMPLETION_CLASSIC_CONFIG_KEY else COMPLETION_CORNER_CONFIG_KEY
    } else {
        if (template.isClassic) CLASSIC_CONFIG_KEY else CORNER_CONFIG_KEY
    }

    private fun encodeConfigJson(cfg: TestimonialConfig): JSONObject = JSONObject().apply {
        put("schemaVersion", CURRENT_SCHEMA_VERSION)
        put("selectedClass", cfg.selectedClass)
        put("selectedClasses", JSONArray(cfg.resolvedSelectedClasses))
        put("selectionMode", cfg.selectionMode.name)
        put("singleStudentId", cfg.singleStudentId)
        put("rollOrder", cfg.rollOrder.name)
        put("rollFrom", cfg.rollFrom ?: JSONObject.NULL)
        put("rollTo", cfg.rollTo ?: JSONObject.NULL)
        put("extraBlankCount", cfg.extraBlankCount)
        put("testimonialType", cfg.testimonialType.name)
        put("customBannerTitle", cfg.customBannerTitle)
        put("bodyPreset", cfg.bodyPreset.name)
        put("customBodyTemplate", cfg.customBodyTemplate)
        put("customClosingLine", cfg.customClosingLine)
        put("issueDate", cfg.issueDate)
        put("sessionYear", cfg.sessionYear)
        put("establishedYear", cfg.establishedYear)
        put("customSchoolName", cfg.customSchoolName)
        put("customSchoolAddress", cfg.customSchoolAddress)
        put("customSignPlace", cfg.customSignPlace)
        put("showGovtHeader", cfg.showGovtHeader)
        put("govtLine1", cfg.govtLine1)
        put("govtLine2", cfg.govtLine2)
        put("govtLine3", cfg.govtLine3)
        put("showGovtSeal", cfg.showGovtSeal)
        put("showDpeLogo", cfg.showDpeLogo)
        put("showWatermark", cfg.showWatermark)
        put("showCounterfoil", cfg.showCounterfoil)
        put("layoutTemplate", cfg.layoutTemplate.name)
        put("cornerAcademicStyle", cfg.cornerAcademicStyle.name)
        put("borderStyle", cfg.borderStyle.name)
        put("sideDesignMode", cfg.sideDesignMode.name)
        put("sideDesignSizePt", cfg.sideDesignSizePt.toDouble())
        put("logoSizePt", cfg.logoSizePt.toDouble())
        put("logoCenterPullPt", cfg.logoCenterPullPt.toDouble())
        put("logoOffsetYPt", cfg.logoOffsetYPt.toDouble())
        put("watermarkAlpha", cfg.watermarkAlpha.toDouble())
        put("watermarkOffsetYPt", cfg.watermarkOffsetYPt.toDouble())
        put("watermarkScale", cfg.watermarkScale.toDouble())
        put("watermarkStretchX", cfg.watermarkStretchX.toDouble())
        put("watermarkStretchY", cfg.watermarkStretchY.toDouble())
        put("watermarkUseRightLogo", cfg.watermarkUseRightLogo)
        put("bodyTopGapPt", cfg.bodyTopGapPt.toDouble())
        put("schoolFontPt", cfg.schoolFontPt.toDouble())
        put("bannerFontPt", cfg.bannerFontPt.toDouble())
        put("govtHeaderFontPt", cfg.govtHeaderFontPt.toDouble())
        put("addressFontPt", cfg.addressFontPt.toDouble())
        put("serialFontPt", cfg.serialFontPt.toDouble())
        put("dateFontPt", cfg.dateFontPt.toDouble())
        put("bodyFontPt", cfg.bodyFontPt.toDouble())
        put("signatureTextFontPt", cfg.signatureTextFontPt.toDouble())
        put("counterfoilSchoolFontPt", cfg.counterfoilSchoolFontPt.toDouble())
        put("counterfoilBannerFontPt", cfg.counterfoilBannerFontPt.toDouble())
        put("counterfoilBodyFontPt", cfg.counterfoilBodyFontPt.toDouble())
        put("serialMode", cfg.serialMode.name)
        put("serialStartOrPrefix", cfg.serialStartOrPrefix)
        put("padRollTwoDigits", cfg.padRollTwoDigits)
        put("numeralMode", cfg.numeralMode.name)
        put("bnFontId", cfg.bnFontId)
        put("enFontId", cfg.enFontId)
        put("pageSize", cfg.pageSize.name)
        put("marginInches", cfg.marginInches.toDouble())
        put("useBindingMargin", cfg.useBindingMargin)
        put("leftBindingMarginInches", cfg.leftBindingMarginInches.toDouble())
        put("headTeacherName", cfg.headTeacherName)
        put("headTeacherTitle", cfg.headTeacherTitle)
        put("boldSignatureText", cfg.boldSignatureText)
        put("showSignatureLine", cfg.showSignatureLine)
        put("showSignatureImage", cfg.showSignatureImage)
        put("signatureScale", cfg.signatureScale.toDouble())
        put("signatureHorizontalInsetPt", cfg.signatureHorizontalInsetPt.toDouble())
        put("signatureLabelToLineGapPt", cfg.signatureLabelToLineGapPt.toDouble())
        put("signatureLineToImageGapPt", cfg.signatureLineToImageGapPt.toDouble())
        put("textBoldnessLevel", cfg.textBoldnessLevel.toDouble())
        put("boldGovtAndAddress", cfg.boldGovtAndAddress)
        put("boldBodyText", cfg.boldBodyText)
        put("boldFieldValues", cfg.boldFieldValues)
        put("boldCounterfoilText", cfg.boldCounterfoilText)
        put("showTopMetaRow", cfg.showTopMetaRow)
        put("showClassTeacherSignature", cfg.showClassTeacherSignature)
        put("classTeacherName", cfg.classTeacherName)
        put("classTeacherTitle", cfg.classTeacherTitle)
        put("showSignatureDateLine", cfg.showSignatureDateLine)
        put("showSchoolNameInSignature", cfg.showSchoolNameInSignature)
        put("showSchoolAddressInSignature", cfg.showSchoolAddressInSignature)
        put("showSchoolInSignature", cfg.showSchoolInSignature)
        put("motherFieldKeyHint", cfg.motherFieldKeyHint)
        put("guardianFieldKeyHint", cfg.guardianFieldKeyHint)
        put("dobFieldKeyHint", cfg.dobFieldKeyHint)
    }

    private fun parseConfigJson(raw: String, fallback: TestimonialConfig): TestimonialConfig {
        return try {
            val o = JSONObject(raw)
            val clsArr = o.optJSONArray("selectedClasses")
            val parsedClasses = if (clsArr != null && clsArr.length() > 0) {
                buildList {
                    for (i in 0 until clsArr.length()) {
                        val v = clsArr.optInt(i, -1)
                        if (v > 0) add(v)
                    }
                }.distinct()
            } else {
                emptyList()
            }
            val selCls = o.optInt("selectedClass", fallback.selectedClass).coerceAtLeast(1)
            val savedSchema = o.optInt("schemaVersion", 1)
            val rawMargin = o.optDouble("marginInches", fallback.marginInches.toDouble()).toFloat()
            val resolvedMargin = when {
                savedSchema < 2 && kotlin.math.abs(rawMargin - 0.28f) < 0.01f -> fallback.marginInches
                savedSchema < 4 && kotlin.math.abs(rawMargin - 0.10f) < 0.01f -> fallback.marginInches
                else -> rawMargin
            }.coerceIn(0.125f, 2.00f)

            val loadedSerialMode = runCatching { TestimonialSerialMode.valueOf(o.optString("serialMode")) }
                .getOrDefault(fallback.serialMode)
            val loadedSerialPrefix = o.optString("serialStartOrPrefix", fallback.serialStartOrPrefix)
            val resolvedSerialMode = if (savedSchema < 3 &&
                loadedSerialMode == TestimonialSerialMode.BASE_PLUS_ROLL &&
                loadedSerialPrefix == "২০২৬৫"
            ) {
                TestimonialSerialMode.SESSION_CLASS_ROLL
            } else {
                loadedSerialMode
            }

            val loadedType = runCatching { TestimonialType.valueOf(o.optString("testimonialType")) }
                .getOrDefault(fallback.testimonialType)
            val loadedPreset = runCatching { TestimonialBodyPreset.valueOf(o.optString("bodyPreset")) }
                .getOrDefault(fallback.bodyPreset)
            val loadedCustomBanner = o.optString("customBannerTitle", fallback.customBannerTitle)
            val loadedCustomBody = o.optString("customBodyTemplate", fallback.customBodyTemplate)
            val loadedCustomClosing = o.optString("customClosingLine", fallback.customClosingLine)
            val migrateToReferenceText = savedSchema < 8 &&
                loadedType == TestimonialType.PROSHONGSHAPATRA &&
                loadedPreset == TestimonialBodyPreset.PASSED_CHARACTER &&
                loadedCustomBanner.isBlank() &&
                loadedCustomBody.isBlank() &&
                loadedCustomClosing.isBlank()

            val rawHeadTitle = o.optString("headTeacherTitle", fallback.headTeacherTitle)
            val migratedHeadTitle = if (savedSchema < 9 && (rawHeadTitle == "(প্রধান শিক্ষক)" || rawHeadTitle == "প্রধান শিক্ষকের স্বাক্ষর ও সিল")) {
                "প্রধান শিক্ষক"
            } else {
                rawHeadTitle
            }
            val rawClassTitle = o.optString("classTeacherTitle", fallback.classTeacherTitle)
            val migratedClassTitle = if (savedSchema < 9 && rawClassTitle == "শ্রেণি শিক্ষকের নাম ও স্বাক্ষর") {
                "শ্রেণি শিক্ষক"
            } else {
                rawClassTitle
            }
            val legacyShowSchool = o.optBoolean("showSchoolInSignature", fallback.showSchoolNameInSignature)
            val showSchoolNameInSig = if (o.has("showSchoolNameInSignature")) {
                o.optBoolean("showSchoolNameInSignature", fallback.showSchoolNameInSignature)
            } else {
                legacyShowSchool
            }
            val showSchoolAddressInSig = if (o.has("showSchoolAddressInSignature")) {
                o.optBoolean("showSchoolAddressInSignature", fallback.showSchoolAddressInSignature)
            } else {
                legacyShowSchool
            }

            TestimonialConfig(
                selectedClass = selCls,
                selectedClasses = parsedClasses.ifEmpty { listOf(selCls) },
                selectionMode = runCatching { TestimonialSelectionMode.valueOf(o.optString("selectionMode")) }
                    .getOrDefault(fallback.selectionMode),
                singleStudentId = o.optString("singleStudentId", fallback.singleStudentId),
                rollOrder = runCatching { SeatPlanRollOrder.valueOf(o.optString("rollOrder")) }
                    .getOrDefault(fallback.rollOrder),
                rollFrom = if (o.isNull("rollFrom")) null else o.optInt("rollFrom", -1).takeIf { it >= 1 },
                rollTo = if (o.isNull("rollTo")) null else o.optInt("rollTo", -1).takeIf { it >= 1 },
                extraBlankCount = o.optInt("extraBlankCount", fallback.extraBlankCount).coerceIn(0, 100),
                testimonialType = if (migrateToReferenceText) TestimonialType.PROTTAYONPATRA else loadedType,
                customBannerTitle = loadedCustomBanner,
                bodyPreset = if (migrateToReferenceText) TestimonialBodyPreset.STUDIED_CLASSIC else loadedPreset,
                customBodyTemplate = loadedCustomBody,
                customClosingLine = loadedCustomClosing,
                issueDate = o.optString("issueDate", fallback.issueDate),
                sessionYear = o.optString("sessionYear", fallback.sessionYear),
                establishedYear = o.optString("establishedYear", fallback.establishedYear),
                customSchoolName = o.optString("customSchoolName", fallback.customSchoolName),
                customSchoolAddress = o.optString("customSchoolAddress", fallback.customSchoolAddress),
                customSignPlace = o.optString("customSignPlace", fallback.customSignPlace),
                showGovtHeader = o.optBoolean("showGovtHeader", fallback.showGovtHeader),
                govtLine1 = o.optString("govtLine1", fallback.govtLine1),
                govtLine2 = o.optString("govtLine2", fallback.govtLine2),
                govtLine3 = o.optString("govtLine3", fallback.govtLine3),
                showGovtSeal = o.optBoolean("showGovtSeal", fallback.showGovtSeal),
                showDpeLogo = o.optBoolean("showDpeLogo", fallback.showDpeLogo),
                showWatermark = o.optBoolean("showWatermark", fallback.showWatermark),
                showCounterfoil = o.optBoolean("showCounterfoil", fallback.showCounterfoil),
                layoutTemplate = runCatching { TestimonialLayoutTemplate.valueOf(o.optString("layoutTemplate")) }
                    .getOrDefault(fallback.layoutTemplate),
                cornerAcademicStyle = runCatching { CornerAcademicDisplayStyle.valueOf(o.optString("cornerAcademicStyle")) }
                    .getOrDefault(fallback.cornerAcademicStyle),
                borderStyle = runCatching { TestimonialBorderStyle.valueOf(o.optString("borderStyle")) }
                    .getOrDefault(fallback.borderStyle),
                sideDesignMode = runCatching { TestimonialSideDesignMode.valueOf(o.optString("sideDesignMode")) }
                    .getOrDefault(fallback.sideDesignMode),
                sideDesignSizePt = o.optDouble("sideDesignSizePt", fallback.sideDesignSizePt.toDouble()).toFloat().coerceIn(48f, 160f),
                logoSizePt = o.optDouble("logoSizePt", fallback.logoSizePt.toDouble()).toFloat().coerceIn(34f, 80f),
                logoCenterPullPt = o.optDouble("logoCenterPullPt", fallback.logoCenterPullPt.toDouble()).toFloat().coerceIn(0f, 110f),
                logoOffsetYPt = o.optDouble("logoOffsetYPt", fallback.logoOffsetYPt.toDouble()).toFloat().coerceIn(-16f, 40f),
                watermarkAlpha = o.optDouble("watermarkAlpha", fallback.watermarkAlpha.toDouble()).toFloat().coerceIn(0.04f, 0.30f),
                watermarkOffsetYPt = o.optDouble("watermarkOffsetYPt", fallback.watermarkOffsetYPt.toDouble()).toFloat().coerceIn(-110f, 90f),
                watermarkScale = o.optDouble("watermarkScale", fallback.watermarkScale.toDouble()).toFloat().coerceIn(0.45f, 1.80f),
                watermarkStretchX = o.optDouble("watermarkStretchX", fallback.watermarkStretchX.toDouble()).toFloat().coerceIn(0.50f, 1.80f),
                watermarkStretchY = o.optDouble("watermarkStretchY", fallback.watermarkStretchY.toDouble()).toFloat().coerceIn(0.50f, 1.80f),
                watermarkUseRightLogo = o.optBoolean("watermarkUseRightLogo", fallback.watermarkUseRightLogo),
                bodyTopGapPt = o.optDouble("bodyTopGapPt", fallback.bodyTopGapPt.toDouble()).toFloat().coerceIn(22f, 130f),
                schoolFontPt = o.optDouble("schoolFontPt", fallback.schoolFontPt.toDouble()).toFloat().coerceIn(11f, 28f),
                bannerFontPt = o.optDouble("bannerFontPt", fallback.bannerFontPt.toDouble()).toFloat().coerceIn(12f, 28f),
                govtHeaderFontPt = o.optDouble("govtHeaderFontPt", fallback.govtHeaderFontPt.toDouble()).toFloat().coerceIn(7f, 18f),
                addressFontPt = o.optDouble("addressFontPt", fallback.addressFontPt.toDouble()).toFloat().coerceIn(7f, 18f),
                serialFontPt = o.optDouble("serialFontPt", fallback.serialFontPt.toDouble()).toFloat().coerceIn(7f, 18f),
                dateFontPt = o.optDouble("dateFontPt", fallback.dateFontPt.toDouble()).toFloat().coerceIn(7f, 18f),
                bodyFontPt = o.optDouble("bodyFontPt", fallback.bodyFontPt.toDouble()).toFloat().coerceIn(8f, 18f),
                signatureTextFontPt = o.optDouble("signatureTextFontPt", fallback.signatureTextFontPt.toDouble()).toFloat().coerceIn(7f, 18f),
                counterfoilSchoolFontPt = o.optDouble("counterfoilSchoolFontPt", fallback.counterfoilSchoolFontPt.toDouble()).toFloat().coerceIn(7f, 16f),
                counterfoilBannerFontPt = o.optDouble("counterfoilBannerFontPt", fallback.counterfoilBannerFontPt.toDouble()).toFloat().coerceIn(7f, 16f),
                counterfoilBodyFontPt = o.optDouble("counterfoilBodyFontPt", fallback.counterfoilBodyFontPt.toDouble()).toFloat().coerceIn(6.5f, 13.5f),
                serialMode = resolvedSerialMode,
                serialStartOrPrefix = loadedSerialPrefix,
                padRollTwoDigits = o.optBoolean("padRollTwoDigits", fallback.padRollTwoDigits),
                numeralMode = runCatching { SeatPlanNumeralMode.valueOf(o.optString("numeralMode")) }
                    .getOrDefault(fallback.numeralMode),
                bnFontId = o.optString("bnFontId", fallback.bnFontId).ifBlank { fallback.bnFontId },
                enFontId = o.optString("enFontId", fallback.enFontId).ifBlank { fallback.enFontId },
                pageSize = runCatching { TestimonialPageSize.valueOf(o.optString("pageSize")) }
                    .getOrDefault(fallback.pageSize),
                marginInches = resolvedMargin,
                useBindingMargin = o.optBoolean("useBindingMargin", fallback.useBindingMargin),
                leftBindingMarginInches = o.optDouble("leftBindingMarginInches", fallback.leftBindingMarginInches.toDouble())
                    .toFloat()
                    .coerceIn(0.50f, 2.00f),
                headTeacherName = o.optString("headTeacherName", fallback.headTeacherName),
                headTeacherTitle = migratedHeadTitle,
                boldSignatureText = o.optBoolean("boldSignatureText", fallback.boldSignatureText),
                showSignatureLine = o.optBoolean("showSignatureLine", fallback.showSignatureLine),
                showSignatureImage = o.optBoolean("showSignatureImage", fallback.showSignatureImage),
                signatureScale = o.optDouble("signatureScale", fallback.signatureScale.toDouble()).toFloat().coerceIn(0.35f, 2.5f),
                signatureHorizontalInsetPt = o.optDouble("signatureHorizontalInsetPt", fallback.signatureHorizontalInsetPt.toDouble())
                    .toFloat()
                    .coerceIn(0f, 140f),
                signatureLabelToLineGapPt = o.optDouble("signatureLabelToLineGapPt", fallback.signatureLabelToLineGapPt.toDouble())
                    .toFloat()
                    .coerceIn(0f, 24f),
                signatureLineToImageGapPt = o.optDouble("signatureLineToImageGapPt", fallback.signatureLineToImageGapPt.toDouble())
                    .toFloat()
                    .coerceIn(0f, 24f),
                textBoldnessLevel = o.optDouble("textBoldnessLevel", fallback.textBoldnessLevel.toDouble())
                    .toFloat()
                    .coerceIn(0f, 1.0f),
                boldGovtAndAddress = o.optBoolean("boldGovtAndAddress", fallback.boldGovtAndAddress),
                boldBodyText = o.optBoolean("boldBodyText", fallback.boldBodyText),
                boldFieldValues = o.optBoolean("boldFieldValues", fallback.boldFieldValues),
                boldCounterfoilText = o.optBoolean("boldCounterfoilText", fallback.boldCounterfoilText),
                showTopMetaRow = o.optBoolean("showTopMetaRow", fallback.showTopMetaRow),
                showClassTeacherSignature = o.optBoolean("showClassTeacherSignature", fallback.showClassTeacherSignature),
                classTeacherName = o.optString("classTeacherName", fallback.classTeacherName),
                classTeacherTitle = migratedClassTitle,
                showSignatureDateLine = o.optBoolean("showSignatureDateLine", fallback.showSignatureDateLine),
                showSchoolNameInSignature = showSchoolNameInSig,
                showSchoolAddressInSignature = showSchoolAddressInSig,
                motherFieldKeyHint = o.optString("motherFieldKeyHint", fallback.motherFieldKeyHint),
                guardianFieldKeyHint = o.optString("guardianFieldKeyHint", fallback.guardianFieldKeyHint),
                dobFieldKeyHint = o.optString("dobFieldKeyHint", fallback.dobFieldKeyHint)
            )
        } catch (_: Exception) {
            fallback
        }
    }

    private fun readBucketRaw(
        prefs: android.content.SharedPreferences,
        template: TestimonialLayoutTemplate,
        isCompletion: Boolean = false
    ): String? {
        val primary = prefs.getString(bucketKeyFor(template, isCompletion), null)
        if (!primary.isNullOrBlank()) return primary
        if (isCompletion) return null
        // Migrate legacy v1 config if its template family matches
        val legacyRaw = prefs.getString(CONFIG_KEY, null) ?: return null
        val legacyTpl = runCatching {
            TestimonialLayoutTemplate.valueOf(JSONObject(legacyRaw).optString("layoutTemplate"))
        }.getOrDefault(TestimonialLayoutTemplate.CLASSIC_SCROLL)
        return if (legacyTpl.isClassic == template.isClassic) legacyRaw else null
    }

    fun saveConfig(ctx: Context, cfg: TestimonialConfig) {
        val json = encodeConfigJson(cfg).toString()
        val bucketKey = bucketKeyFor(cfg.layoutTemplate, cfg.isCompletionMode)
        val targetDocMode = if (cfg.isCompletionMode) "COMPLETION" else "REGULAR"
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getString(LAST_TEMPLATE_KEY, null) == cfg.layoutTemplate.name &&
            prefs.getString(LAST_DOC_MODE_KEY, null) == targetDocMode &&
            prefs.getString(bucketKey, null) == json
        ) {
            return
        }
        prefs.edit()
            .putString(LAST_TEMPLATE_KEY, cfg.layoutTemplate.name)
            .putString(LAST_DOC_MODE_KEY, targetDocMode)
            .putString(bucketKey, json)
            .putLong(KEY_UPDATED_AT_MS, System.currentTimeMillis())
            .apply()
    }

    fun loadActiveConfig(
        ctx: Context,
        fallback: TestimonialConfig,
        settings: Settings = Settings(),
        allowedClassIds: List<Int> = activeClassIds(settings)
    ): TestimonialConfig {
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val isCompletion = prefs.getString(LAST_DOC_MODE_KEY, null) == "COMPLETION"
        val lastRaw = prefs.getString(LAST_TEMPLATE_KEY, null)
        val activeTemplate = if (!lastRaw.isNullOrBlank()) {
            runCatching { TestimonialLayoutTemplate.valueOf(lastRaw) }.getOrDefault(fallback.layoutTemplate)
        } else {
            val legacyRaw = prefs.getString(CONFIG_KEY, null)
            if (!legacyRaw.isNullOrBlank()) {
                runCatching {
                    TestimonialLayoutTemplate.valueOf(JSONObject(legacyRaw).optString("layoutTemplate"))
                }.getOrDefault(fallback.layoutTemplate)
            } else {
                fallback.layoutTemplate
            }
        }
        val effectiveFallback = if (isCompletion) {
            TestimonialPlanner.defaultCompletionConfig(fallback, settings, allowedClassIds)
                .copy(layoutTemplate = activeTemplate)
        } else {
            fallback.copy(layoutTemplate = activeTemplate)
        }
        val bucketRaw = readBucketRaw(prefs, activeTemplate, isCompletion)
        return if (bucketRaw != null) {
            parseConfigJson(bucketRaw, effectiveFallback).copy(layoutTemplate = activeTemplate)
        } else {
            effectiveFallback
        }
    }

    fun loadConfig(ctx: Context, fallback: TestimonialConfig): TestimonialConfig =
        loadActiveConfig(ctx, fallback)

    fun switchTemplate(
        ctx: Context,
        currentCfg: TestimonialConfig,
        nextTemplate: TestimonialLayoutTemplate,
        fallback: TestimonialConfig
    ): TestimonialConfig {
        saveConfig(ctx, currentCfg)

        if (currentCfg.layoutTemplate.isClassic == nextTemplate.isClassic) {
            val sameFamily = currentCfg.copy(layoutTemplate = nextTemplate)
            saveConfig(ctx, sameFamily)
            return sameFamily
        }

        val isCompletion = currentCfg.isCompletionMode
        val effectiveFallback = if (isCompletion) {
            fallback.copy(
                selectedClass = currentCfg.selectedClass,
                selectedClasses = currentCfg.resolvedSelectedClasses,
                selectionMode = currentCfg.selectionMode,
                singleStudentId = currentCfg.singleStudentId,
                rollOrder = currentCfg.rollOrder,
                rollFrom = currentCfg.rollFrom,
                rollTo = currentCfg.rollTo,
                extraBlankCount = currentCfg.extraBlankCount,
                testimonialType = TestimonialType.PRE_PRIMARY_COMPLETION,
                bodyPreset = TestimonialBodyPreset.PRE_PRIMARY_COMPLETION,
                customBannerTitle = currentCfg.customBannerTitle,
                customBodyTemplate = currentCfg.customBodyTemplate,
                customClosingLine = currentCfg.customClosingLine,
                showCounterfoil = false,
                showTopMetaRow = false,
                showClassTeacherSignature = true,
                classTeacherName = currentCfg.classTeacherName,
                classTeacherTitle = currentCfg.classTeacherTitle,
                headTeacherTitle = currentCfg.headTeacherTitle,
                showSignatureDateLine = currentCfg.showSignatureDateLine,
                showSchoolNameInSignature = currentCfg.showSchoolNameInSignature,
                showSchoolAddressInSignature = currentCfg.showSchoolAddressInSignature,
                bodyTopGapPt = 36f,
                marginInches = 0.25f,
                useBindingMargin = false,
                leftBindingMarginInches = 0.50f,
                showSignatureImage = currentCfg.showSignatureImage,
                signatureScale = currentCfg.signatureScale,
                showSignatureLine = currentCfg.showSignatureLine,
                signatureHorizontalInsetPt = currentCfg.signatureHorizontalInsetPt,
                textBoldnessLevel = currentCfg.textBoldnessLevel,
                boldGovtAndAddress = currentCfg.boldGovtAndAddress,
                boldBodyText = currentCfg.boldBodyText,
                boldFieldValues = currentCfg.boldFieldValues,
                boldCounterfoilText = currentCfg.boldCounterfoilText,
                boldSignatureText = currentCfg.boldSignatureText,
                layoutTemplate = nextTemplate
            )
        } else {
            fallback.copy(layoutTemplate = nextTemplate)
        }

        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val targetRaw = readBucketRaw(prefs, nextTemplate, isCompletion)
        val resolved = if (targetRaw != null) {
            parseConfigJson(targetRaw, effectiveFallback).copy(layoutTemplate = nextTemplate)
        } else {
            effectiveFallback.copy(
                selectedClass = currentCfg.selectedClass,
                selectedClasses = currentCfg.resolvedSelectedClasses,
                selectionMode = currentCfg.selectionMode,
                singleStudentId = currentCfg.singleStudentId,
                rollOrder = currentCfg.rollOrder,
                rollFrom = currentCfg.rollFrom,
                rollTo = currentCfg.rollTo,
                extraBlankCount = currentCfg.extraBlankCount,
                sessionYear = currentCfg.sessionYear,
                establishedYear = currentCfg.establishedYear,
                customSchoolName = currentCfg.customSchoolName,
                customSchoolAddress = currentCfg.customSchoolAddress,
                customSignPlace = currentCfg.customSignPlace,
                headTeacherName = currentCfg.headTeacherName,
                headTeacherTitle = if (isCompletion) currentCfg.headTeacherTitle else effectiveFallback.headTeacherTitle,
                showClassTeacherSignature = currentCfg.showClassTeacherSignature,
                classTeacherName = currentCfg.classTeacherName,
                classTeacherTitle = currentCfg.classTeacherTitle,
                showSignatureDateLine = currentCfg.showSignatureDateLine,
                showSchoolNameInSignature = currentCfg.showSchoolNameInSignature,
                showSchoolAddressInSignature = currentCfg.showSchoolAddressInSignature,
                showSignatureImage = currentCfg.showSignatureImage,
                signatureScale = currentCfg.signatureScale,
                showSignatureLine = currentCfg.showSignatureLine,
                signatureHorizontalInsetPt = currentCfg.signatureHorizontalInsetPt,
                textBoldnessLevel = currentCfg.textBoldnessLevel,
                boldGovtAndAddress = currentCfg.boldGovtAndAddress,
                boldBodyText = currentCfg.boldBodyText,
                boldFieldValues = currentCfg.boldFieldValues,
                boldCounterfoilText = currentCfg.boldCounterfoilText,
                boldSignatureText = currentCfg.boldSignatureText,
                bnFontId = currentCfg.bnFontId,
                enFontId = currentCfg.enFontId,
                pageSize = currentCfg.pageSize,
                layoutTemplate = nextTemplate
            )
        }
        saveConfig(ctx, resolved)
        return resolved
    }

    fun switchTestimonialType(
        ctx: Context,
        currentCfg: TestimonialConfig,
        nextType: TestimonialType,
        settings: Settings,
        allowedClassIds: List<Int>,
        fallbackRegular: TestimonialConfig
    ): TestimonialConfig {
        val nextIsCompletion = nextType == TestimonialType.PRE_PRIMARY_COMPLETION
        if (currentCfg.isCompletionMode == nextIsCompletion) {
            val shouldSwitchPreset = currentCfg.bodyPreset != TestimonialBodyPreset.CUSTOM &&
                currentCfg.bodyPreset == currentCfg.testimonialType.defaultPreset
            val updated = currentCfg.copy(
                testimonialType = nextType,
                bodyPreset = if (shouldSwitchPreset) nextType.defaultPreset else currentCfg.bodyPreset
            )
            saveConfig(ctx, updated)
            return updated
        }

        saveConfig(ctx, currentCfg)

        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val targetFallback = if (nextIsCompletion) {
            TestimonialPlanner.defaultCompletionConfig(fallbackRegular, settings, allowedClassIds).copy(
                sessionYear = currentCfg.sessionYear,
                establishedYear = currentCfg.establishedYear,
                customSchoolName = currentCfg.customSchoolName,
                customSchoolAddress = currentCfg.customSchoolAddress,
                customSignPlace = currentCfg.customSignPlace,
                headTeacherName = currentCfg.headTeacherName,
                showSignatureImage = currentCfg.showSignatureImage,
                signatureScale = currentCfg.signatureScale,
                showSignatureLine = currentCfg.showSignatureLine,
                signatureHorizontalInsetPt = currentCfg.signatureHorizontalInsetPt,
                textBoldnessLevel = currentCfg.textBoldnessLevel,
                boldGovtAndAddress = currentCfg.boldGovtAndAddress,
                boldBodyText = currentCfg.boldBodyText,
                boldFieldValues = currentCfg.boldFieldValues,
                boldCounterfoilText = currentCfg.boldCounterfoilText,
                boldSignatureText = currentCfg.boldSignatureText,
                bnFontId = currentCfg.bnFontId,
                enFontId = currentCfg.enFontId,
                pageSize = currentCfg.pageSize,
                rollOrder = currentCfg.rollOrder,
                layoutTemplate = currentCfg.layoutTemplate
            )
        } else {
            fallbackRegular.copy(
                testimonialType = nextType,
                bodyPreset = nextType.defaultPreset,
                sessionYear = currentCfg.sessionYear,
                establishedYear = currentCfg.establishedYear,
                customSchoolName = currentCfg.customSchoolName,
                customSchoolAddress = currentCfg.customSchoolAddress,
                customSignPlace = currentCfg.customSignPlace,
                headTeacherName = currentCfg.headTeacherName,
                showSignatureImage = currentCfg.showSignatureImage,
                signatureScale = currentCfg.signatureScale,
                showSignatureLine = currentCfg.showSignatureLine,
                signatureHorizontalInsetPt = currentCfg.signatureHorizontalInsetPt,
                textBoldnessLevel = currentCfg.textBoldnessLevel,
                boldGovtAndAddress = currentCfg.boldGovtAndAddress,
                boldBodyText = currentCfg.boldBodyText,
                boldFieldValues = currentCfg.boldFieldValues,
                boldCounterfoilText = currentCfg.boldCounterfoilText,
                boldSignatureText = currentCfg.boldSignatureText,
                bnFontId = currentCfg.bnFontId,
                enFontId = currentCfg.enFontId,
                pageSize = currentCfg.pageSize,
                rollOrder = currentCfg.rollOrder,
                layoutTemplate = currentCfg.layoutTemplate
            )
        }

        val targetRaw = readBucketRaw(prefs, currentCfg.layoutTemplate, nextIsCompletion)
        val resolved = if (targetRaw != null) {
            val parsed = parseConfigJson(targetRaw, targetFallback).copy(
                layoutTemplate = currentCfg.layoutTemplate
            )
            if (!nextIsCompletion) {
                val shouldSwitchPreset = parsed.bodyPreset != TestimonialBodyPreset.CUSTOM &&
                    parsed.bodyPreset == parsed.testimonialType.defaultPreset
                parsed.copy(
                    testimonialType = nextType,
                    bodyPreset = if (shouldSwitchPreset) nextType.defaultPreset else parsed.bodyPreset
                )
            } else {
                parsed.copy(testimonialType = TestimonialType.PRE_PRIMARY_COMPLETION)
            }
        } else {
            targetFallback
        }
        saveConfig(ctx, resolved)
        return resolved
    }

    fun saveOverrides(ctx: Context, overrides: Map<String, TestimonialStudentOverride>) {
        val root = JSONObject()
        overrides.forEach { (id, ov) ->
            if (ov.fatherName.isNotBlank() || ov.motherName.isNotBlank() || ov.guardianName.isNotBlank() || ov.dob.isNotBlank()) {
                root.put(
                    id,
                    JSONObject().apply {
                        put("fatherName", ov.fatherName)
                        put("motherName", ov.motherName)
                        put("guardianName", ov.guardianName)
                        put("dob", ov.dob)
                    }
                )
            }
        }
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(OVERRIDES_KEY, root.toString())
            .putLong(KEY_UPDATED_AT_MS, System.currentTimeMillis())
            .apply()
        LocalDataChangeBus.emitAreaChanged(LocalDataArea.TESTIMONIAL)
    }

    fun loadOverrides(ctx: Context): Map<String, TestimonialStudentOverride> {
        val raw = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(OVERRIDES_KEY, null)
            ?: return emptyMap()
        return try {
            val root = JSONObject(raw)
            buildMap {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val id = keys.next()
                    val obj = root.optJSONObject(id) ?: continue
                    put(
                        id,
                        TestimonialStudentOverride(
                            fatherName = obj.optString("fatherName", ""),
                            motherName = obj.optString("motherName", ""),
                            guardianName = obj.optString("guardianName", ""),
                            dob = obj.optString("dob", "")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun clearConfig(
        ctx: Context,
        activeTemplate: TestimonialLayoutTemplate,
        isCompletion: Boolean = false
    ) {
        val editor = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(bucketKeyFor(activeTemplate, isCompletion))
            .putString(LAST_TEMPLATE_KEY, activeTemplate.name)
            .putString(LAST_DOC_MODE_KEY, if (isCompletion) "COMPLETION" else "REGULAR")
        if (!isCompletion && activeTemplate.isClassic) {
            editor.remove(CONFIG_KEY)
        }
        editor
            .putLong(KEY_UPDATED_AT_MS, System.currentTimeMillis())
            .apply()
    }

    fun clearConfig(ctx: Context) {
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(CONFIG_KEY)
            .remove(CLASSIC_CONFIG_KEY)
            .remove(CORNER_CONFIG_KEY)
            .remove(COMPLETION_CLASSIC_CONFIG_KEY)
            .remove(COMPLETION_CORNER_CONFIG_KEY)
            .remove(LAST_TEMPLATE_KEY)
            .remove(LAST_DOC_MODE_KEY)
            .putLong(KEY_UPDATED_AT_MS, System.currentTimeMillis())
            .apply()
    }

    fun exportAllJson(ctx: Context, includeAssetsBase64: Boolean = false): JSONObject {
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        fun putJsonObj(out: JSONObject, jsonKey: String, prefKey: String) {
            prefs.getString(prefKey, null)?.takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { out.put(jsonKey, JSONObject(raw)) }
            }
        }
        return JSONObject().apply {
            prefs.getString(LAST_TEMPLATE_KEY, null)?.takeIf { it.isNotBlank() }?.let {
                put("lastTemplate", it)
            }
            prefs.getString(LAST_DOC_MODE_KEY, null)?.takeIf { it.isNotBlank() }?.let {
                put("lastDocMode", it)
            }
            putJsonObj(this, "configLegacy", CONFIG_KEY)
            putJsonObj(this, "classic", CLASSIC_CONFIG_KEY)
            putJsonObj(this, "corner", CORNER_CONFIG_KEY)
            putJsonObj(this, "completionClassic", COMPLETION_CLASSIC_CONFIG_KEY)
            putJsonObj(this, "completionCorner", COMPLETION_CORNER_CONFIG_KEY)
            putJsonObj(this, "overrides", OVERRIDES_KEY)
            put("updatedAtMs", prefs.getLong(KEY_UPDATED_AT_MS, 0L))
            if (includeAssetsBase64) {
                val assetsObj = JSONObject()
                TestimonialAssetSlot.entries.forEach { slot ->
                    val f = assetFile(ctx, slot)
                    if (f.exists() && f.length() in 1L..524_288L) {
                        runCatching {
                            assetsObj.put(slot.name, FirestoreNativeCodec.encodeBase64(f.readBytes()))
                        }
                    }
                }
                if (assetsObj.length() > 0) {
                    put("customAssetsBase64", assetsObj)
                }
            }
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

        LocalDataChangeBus.runWithoutEmitting {
            val editor = prefs.edit()
            obj.optString("lastTemplate").takeIf { it.isNotBlank() }?.let { editor.putString(LAST_TEMPLATE_KEY, it) }
            obj.optString("lastDocMode").takeIf { it.isNotBlank() }?.let { editor.putString(LAST_DOC_MODE_KEY, it) }
            obj.optJSONObject("configLegacy")?.let { editor.putString(CONFIG_KEY, it.toString()) }
            obj.optJSONObject("classic")?.let { editor.putString(CLASSIC_CONFIG_KEY, it.toString()) }
            obj.optJSONObject("corner")?.let { editor.putString(CORNER_CONFIG_KEY, it.toString()) }
            obj.optJSONObject("completionClassic")?.let { editor.putString(COMPLETION_CLASSIC_CONFIG_KEY, it.toString()) }
            obj.optJSONObject("completionCorner")?.let { editor.putString(COMPLETION_CORNER_CONFIG_KEY, it.toString()) }
            obj.optJSONObject("overrides")?.let { editor.putString(OVERRIDES_KEY, it.toString()) }
            editor.putLong(KEY_UPDATED_AT_MS, if (remoteUpdated > 0L) remoteUpdated else System.currentTimeMillis())
            editor.apply()

            obj.optJSONObject("customAssetsBase64")?.let { assetsObj ->
                TestimonialAssetSlot.entries.forEach { slot ->
                    val b64 = assetsObj.optString(slot.name)
                    if (b64.isNotBlank()) {
                        val decoded = FirestoreNativeCodec.decodeBase64(b64)
                        if (decoded != null && decoded.isNotEmpty() && decoded.size <= 524_288) {
                            runCatching { assetFile(ctx, slot).writeBytes(decoded) }
                        }
                    }
                }
            }
        }
    }

    private fun assetFile(ctx: Context, slot: TestimonialAssetSlot): File =
        File(ctx.filesDir, slot.fileName)

    fun hasAnyCustomAssets(ctx: Context): Boolean =
        TestimonialAssetSlot.entries.any { slot ->
            val f = assetFile(ctx, slot)
            f.exists() && f.length() in 1L..524_288L
        }

    fun exportCustomLogosAssetJson(ctx: Context): JSONObject? {
        val assetsObj = JSONObject()
        TestimonialAssetSlot.entries.forEach { slot ->
            val f = assetFile(ctx, slot)
            if (f.exists() && f.length() in 1L..524_288L) {
                runCatching {
                    assetsObj.put(slot.name, FirestoreNativeCodec.encodeBase64(f.readBytes()))
                }
            }
        }
        if (assetsObj.length() == 0) return null
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return JSONObject().apply {
            put("updatedAtMs", prefs.getLong(KEY_UPDATED_AT_MS, 0L))
            put("customAssetsBase64", assetsObj)
        }
    }

    fun importCustomLogosAssetJson(ctx: Context, obj: JSONObject?) {
        val assetsObj = obj?.optJSONObject("customAssetsBase64") ?: return
        LocalDataChangeBus.runWithoutEmitting {
            TestimonialAssetSlot.entries.forEach { slot ->
                val b64 = assetsObj.optString(slot.name)
                if (b64.isNotBlank()) {
                    val decoded = FirestoreNativeCodec.decodeBase64(b64)
                    if (decoded != null && decoded.isNotEmpty() && decoded.size <= 524_288) {
                        runCatching { assetFile(ctx, slot).writeBytes(decoded) }
                    }
                }
            }
        }
    }

    fun loadCustomAssets(ctx: Context): TestimonialCustomAssets {
        return TestimonialCustomAssets(
            leftLogo = decodeAssetFile(ctx, TestimonialAssetSlot.LEFT_LOGO),
            rightLogo = decodeAssetFile(ctx, TestimonialAssetSlot.RIGHT_LOGO),
            watermarkLogo = decodeAssetFile(ctx, TestimonialAssetSlot.WATERMARK),
            sideOrnament = decodeAssetFile(ctx, TestimonialAssetSlot.SIDE_ORNAMENT)
        )
    }

    private fun decodeAssetFile(ctx: Context, slot: TestimonialAssetSlot): Bitmap? {
        val f = assetFile(ctx, slot)
        if (!f.exists() || f.length() <= 0L) return null
        return try {
            BitmapFactory.decodeFile(f.absolutePath)
        } catch (_: Exception) {
            null
        }
    }

    fun clearCustomAsset(ctx: Context, slot: TestimonialAssetSlot) {
        val deleted = runCatching {
            val f = assetFile(ctx, slot)
            if (f.exists()) f.delete() else false
        }.getOrDefault(false)
        if (deleted) {
            ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putLong(KEY_UPDATED_AT_MS, System.currentTimeMillis())
                .apply()
            LocalDataChangeBus.emitAreaChanged(LocalDataArea.TESTIMONIAL)
        }
    }

    fun saveCustomAssetFromUri(ctx: Context, slot: TestimonialAssetSlot, uri: Uri): Bitmap? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            ctx.contentResolver.openInputStream(uri)?.use { inp ->
                BitmapFactory.decodeStream(inp, null, boundsOpts)
            }
            val srcW = boundsOpts.outWidth
            val srcH = boundsOpts.outHeight
            if (srcW <= 0 || srcH <= 0) return null

            val maxDim = slot.maxDimensionPx
            var sample = 1
            while ((srcW / sample) > maxDim * 2 || (srcH / sample) > maxDim * 2) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val rawBmp = ctx.contentResolver.openInputStream(uri)?.use { inp ->
                BitmapFactory.decodeStream(inp, null, decodeOpts)
            } ?: return null

            saveCustomAssetFromBitmap(ctx, slot, rawBmp, recycleInput = true)
        } catch (_: Exception) {
            null
        }
    }

    fun saveCustomAssetFromBitmap(
        ctx: Context,
        slot: TestimonialAssetSlot,
        rawBmp: Bitmap,
        recycleInput: Boolean = false
    ): Bitmap? {
        if (rawBmp.isRecycled || rawBmp.width <= 0 || rawBmp.height <= 0) return null
        return try {
            val maxDim = slot.maxDimensionPx
            val scale = min(maxDim.toFloat() / rawBmp.width, maxDim.toFloat() / rawBmp.height).coerceAtMost(1f)
            val targetW = (rawBmp.width * scale).toInt().coerceAtLeast(1)
            val targetH = (rawBmp.height * scale).toInt().coerceAtLeast(1)
            val scaled = if (targetW != rawBmp.width || targetH != rawBmp.height) {
                Bitmap.createScaledBitmap(rawBmp, targetW, targetH, true).also {
                    if (recycleInput && it !== rawBmp && !rawBmp.isRecycled) rawBmp.recycle()
                }
            } else {
                rawBmp
            }

            val finalBmp = if (slot.stripWhiteBackground) {
                stripPureWhiteBackground(scaled).also {
                    if ((scaled !== rawBmp || recycleInput) && it !== scaled && !scaled.isRecycled) {
                        scaled.recycle()
                    }
                }
            } else {
                scaled
            }

            FileOutputStream(assetFile(ctx, slot)).use { out ->
                finalBmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putLong(KEY_UPDATED_AT_MS, System.currentTimeMillis())
                .apply()
            LocalDataChangeBus.emitAreaChanged(LocalDataArea.TESTIMONIAL)
            finalBmp
        } catch (_: Exception) {
            null
        }
    }

    private fun stripPureWhiteBackground(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        for (i in pixels.indices) {
            val px = pixels[i]
            val a = Color.alpha(px)
            if (a == 0) continue
            val r = Color.red(px)
            val g = Color.green(px)
            val b = Color.blue(px)
            val maxC = max(r, max(g, b))
            val minC = min(r, min(g, b))
            val spread = maxC - minC
            val lum = (r + g + b) / 3
            if (lum >= 235 && spread <= 22) {
                pixels[i] = Color.TRANSPARENT
            } else if (lum >= 210 && spread <= 24) {
                val nextA = ((235 - lum).coerceIn(0, 25) * a / 25).coerceIn(0, a)
                pixels[i] = Color.argb(nextA, r, g, b)
            }
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }
}
