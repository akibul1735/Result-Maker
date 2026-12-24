package com.kgps.result.ai

import android.graphics.Bitmap
import com.kgps.result.DEFAULT_DISTRICT
import com.kgps.result.DEFAULT_UPAZILA
import com.kgps.result.CustomFieldDef
import com.kgps.result.PrePrimaryAgeTier
import com.kgps.result.RELIGIONS
import com.kgps.result.Repo
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.StudentProfileHelper
import com.kgps.result.X_KEY_ACADEMIC_YEAR
import com.kgps.result.X_KEY_ADMISSION_DATE
import com.kgps.result.X_KEY_BRN
import com.kgps.result.X_KEY_DOB
import com.kgps.result.X_KEY_GENDER
import com.kgps.result.X_KEY_MOTHER
import com.kgps.result.X_KEY_PROMO_STATUS
import com.kgps.result.X_KEY_STUDENT_CODE
import com.kgps.result.bn
import com.kgps.result.createEmptyStudent
import com.kgps.result.fromBn
import com.kgps.result.prePrimaryClassIdFor
import com.kgps.result.withSpecialNeeds
import org.json.JSONObject
import java.util.Locale

/**
 * Manual student-entry fields that are not printed on a birth certificate but can be entered
 * inside the Birth Certificate Scan dialog to match the New Student Entry form.
 */
data class BirthCertManualExtras(
    val email: String = "",
    val isSpecialNeeds: Boolean = false,
    val prePrimaryTier: PrePrimaryAgeTier? = null,
    val promoStatus: String = "",
    val admissionDate: String = "",
    val academicYear: String = "",
    val studentCode: String = ""
)

enum class BirthCertFormat(val labelBn: String) {
    BDRIS_DIGITAL_RULE_9_10("ডিজিটাল BDRIS সনদ (Rule 9, 10)"),
    BENGALI_FORM_3("ডিজিটাল বাংলা ফর্ম (জমনি ফরম-৩)"),
    LEGACY_PAPER_FORM_3("পুরোনো বাংলা ফর্ম (ইউপিজমনি ফরম-৩)"),
    EVERIFY_WEB_SCREENSHOT("অনলাইন যাচাই স্ক্রিনশট (everify)"),
    TEXT_PASTE("টেক্সট পেস্ট (অফলাইন)"),
    UNKNOWN("জন্ম নিবন্ধন সনদ");

    companion object {
        fun fromWire(raw: String): BirthCertFormat {
            val clean = raw.trim().uppercase(Locale.ENGLISH)
            return when {
                clean.contains("RULE_9") || clean.contains("BDRIS_DIGITAL") || clean == "1" -> BDRIS_DIGITAL_RULE_9_10
                clean.contains("BENGALI_FORM_3") || clean.contains("JOMONI") || clean == "2" -> BENGALI_FORM_3
                clean.contains("LEGACY") || clean.contains("UPJOMONI") || clean == "3" -> LEGACY_PAPER_FORM_3
                clean.contains("EVERIFY") || clean.contains("WEB") || clean == "4" -> EVERIFY_WEB_SCREENSHOT
                clean.contains("TEXT") -> TEXT_PASTE
                else -> UNKNOWN
            }
        }
    }
}

data class BirthCertBarcodeHints(
    val barcodeBrn17: String = "",
    val qrVerifyUrl: String = "",
    val qrTexts: List<String> = emptyList()
)

data class ExtractedBirthCertificate(
    val format: BirthCertFormat = BirthCertFormat.UNKNOWN,
    val birthRegNo: String = "",
    val dob: String = "",
    val dobWords: String = "",
    val sex: String = "",
    val nameBn: String = "",
    val nameEn: String = "",
    val fatherBn: String = "",
    val fatherEn: String = "",
    val motherBn: String = "",
    val motherEn: String = "",
    val birthPlaceBn: String = "",
    val birthPlaceEn: String = "",
    val village: String = "",
    val post: String = "",
    val union: String = "",
    val upazila: String = "",
    val district: String = "",
    val regOffice: String = "",
    val permanentAddressRaw: String = "",
    val verifiedByBarcodeBrn: String = "",
    val qrVerifyUrl: String = "",
    val darkThemeDetected: Boolean = false,
    val confidenceNotes: List<String> = emptyList(),
    val isSample: Boolean = false
) {
    val hasAnyCoreData: Boolean
        get() = nameBn.isNotBlank() ||
            nameEn.isNotBlank() ||
            birthRegNo.isNotBlank() ||
            fatherBn.isNotBlank() ||
            fatherEn.isNotBlank() ||
            motherBn.isNotBlank() ||
            motherEn.isNotBlank() ||
            dob.isNotBlank()

    val hasAnyEnglishField: Boolean
        get() = nameEn.isNotBlank() || fatherEn.isNotBlank() || motherEn.isNotBlank()

    val isBarcodeVerified: Boolean
        get() = verifiedByBarcodeBrn.isNotBlank() && verifiedByBarcodeBrn == birthRegNo

    val hasBarcodeMismatch: Boolean
        get() = verifiedByBarcodeBrn.isNotBlank() && birthRegNo.isNotBlank() && verifiedByBarcodeBrn != birthRegNo
}

data class BirthCertSavePlan(
    val student: Student,
    val updatedSettings: Settings,
    val createdFields: List<CustomFieldDef>,
    val settingsChanged: Boolean,
    val autoSavedEnglishLabels: List<String>
)

object BirthCertPreprocessor {

    private val BRN_17_REGEX = Regex("(?<!\\d)(\\d{17})(?!\\d)")

    /**
     * Detects dark-background screenshots (e.g. everify.bdris.gov.bd dark mode)
     * so document contrast/paper-lift enhancement is skipped and white text stays crisp.
     */
    fun isDarkThemeImage(bitmap: Bitmap): Boolean {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return false
        val stepX = (w / 32).coerceAtLeast(1)
        val stepY = (h / 32).coerceAtLeast(1)
        var sumLuma = 0L
        var darkCount = 0
        var total = 0
        var y = stepY / 2
        while (y < h) {
            var x = stepX / 2
            while (x < w) {
                val p = bitmap.getPixel(x, y)
                val r = (p ushr 16) and 0xFF
                val g = (p ushr 8) and 0xFF
                val b = p and 0xFF
                val luma = (r * 299 + g * 587 + b * 114) / 1000
                sumLuma += luma
                if (luma < 110) darkCount++
                total++
                x += stepX
            }
            y += stepY
        }
        if (total == 0) return false
        val meanLuma = sumLuma.toFloat() / total
        val darkRatio = darkCount.toFloat() / total
        return meanLuma < 115f || darkRatio > 0.55f
    }

    fun shouldEnhanceDocument(bitmap: Bitmap): Boolean = !isDarkThemeImage(bitmap)

    /**
     * Decodes on-device QR & Code-128 barcode hints (0 API calls) so 17-digit BRN and
     * everify verification URLs can cross-check Gemini OCR.
     */
    fun extractBarcodeAndQrHints(bitmap: Bitmap): BirthCertBarcodeHints {
        val qrTexts = linkedSetOf<String>()
        var barcodeBrn = ""

        val qrBmp = VisionImageOptimizer.scaleDownIfNeeded(bitmap, 1600)
        runCatching {
            val pixels = IntArray(qrBmp.width * qrBmp.height)
            qrBmp.getPixels(pixels, 0, qrBmp.width, 0, 0, qrBmp.width, qrBmp.height)
            val luma = BarcodeLuminanceDecoder.argbToLuminance(pixels)
            QrLuminanceDecoder.decodeAllQrs(qrBmp.width, qrBmp.height, luma)
                .forEach { qrTexts.add(it) }
            BarcodeLuminanceDecoder.decodeCode128(qrBmp.width, qrBmp.height, luma)
                ?.let { raw ->
                    BRN_17_REGEX.find(fromBn(raw))?.groupValues?.getOrNull(1)?.let {
                        barcodeBrn = it
                    }
                }
        }

        // Format 1 places a Code-128 17-digit BRN barcode in the top-right header strip.
        if (barcodeBrn.isBlank() && bitmap.width >= 160 && bitmap.height >= 160) {
            val cropRegions = listOf(
                floatArrayOf(0.45f, 0.02f, 0.99f, 0.25f),
                floatArrayOf(0.02f, 0.02f, 0.99f, 0.28f)
            )
            for (r in cropRegions) {
                if (barcodeBrn.isNotBlank()) break
                runCatching {
                    val crop = VisionImageOptimizer.cropNormalized(bitmap, r[0], r[1], r[2], r[3])
                    val pixels = IntArray(crop.width * crop.height)
                    crop.getPixels(pixels, 0, crop.width, 0, 0, crop.width, crop.height)
                    val luma = BarcodeLuminanceDecoder.argbToLuminance(pixels)
                    BarcodeLuminanceDecoder.decodeCode128(crop.width, crop.height, luma)
                        ?.let { raw ->
                            BRN_17_REGEX.find(fromBn(raw))?.groupValues?.getOrNull(1)?.let {
                                barcodeBrn = it
                            }
                        }
                    if (qrTexts.isEmpty()) {
                        QrLuminanceDecoder.decodeAllQrs(crop.width, crop.height, luma)
                            .forEach { qrTexts.add(it) }
                    }
                    if (crop !== bitmap) crop.recycle()
                }
            }
        }

        // Also check right-middle crop for Format 4 dark everify screenshot QR
        if (qrTexts.isEmpty() && bitmap.width >= 160 && bitmap.height >= 160) {
            runCatching {
                val crop = VisionImageOptimizer.cropNormalized(bitmap, 0.55f, 0.25f, 0.99f, 0.80f)
                val pixels = IntArray(crop.width * crop.height)
                crop.getPixels(pixels, 0, crop.width, 0, 0, crop.width, crop.height)
                val luma = BarcodeLuminanceDecoder.argbToLuminance(pixels)
                QrLuminanceDecoder.decodeAllQrs(crop.width, crop.height, luma)
                    .forEach { qrTexts.add(it) }
                if (crop !== bitmap) crop.recycle()
            }
        }

        val qrUrl = qrTexts.firstOrNull {
            it.contains("bdris", ignoreCase = true) || it.startsWith("http", ignoreCase = true)
        } ?: qrTexts.firstOrNull().orEmpty()

        if (barcodeBrn.isBlank()) {
            barcodeBrn = qrTexts.firstNotNullOfOrNull { txt ->
                BRN_17_REGEX.find(fromBn(txt))?.groupValues?.getOrNull(1)
            }.orEmpty()
        }

        return BirthCertBarcodeHints(
            barcodeBrn17 = barcodeBrn,
            qrVerifyUrl = qrUrl,
            qrTexts = qrTexts.toList()
        )
    }
}

object BirthCertPostProcessor {

    private val EN_MONTHS = mapOf(
        "jan" to 1, "january" to 1,
        "feb" to 2, "february" to 2,
        "mar" to 3, "march" to 3,
        "apr" to 4, "april" to 4,
        "may" to 5,
        "jun" to 6, "june" to 6,
        "jul" to 7, "july" to 7,
        "aug" to 8, "august" to 8,
        "sep" to 9, "sept" to 9, "september" to 9,
        "oct" to 10, "october" to 10,
        "nov" to 11, "november" to 11,
        "dec" to 12, "december" to 12
    )

    private val BN_MONTHS = mapOf(
        "জানুয়ারি" to 1, "জানুয়ারি" to 1, "জানুয়ারী" to 1, "জানুয়ারী" to 1,
        "ফেব্রুয়ারি" to 2, "ফেব্রুয়ারি" to 2, "ফেব্রুয়ারী" to 2, "ফেব্রুয়ারী" to 2,
        "মার্চ" to 3,
        "এপ্রিল" to 4,
        "মে" to 5,
        "জুন" to 6,
        "জুলাই" to 7,
        "আগস্ট" to 8, "আগষ্ট" to 8,
        "সেপ্টেম্বর" to 9,
        "অক্টোবর" to 10,
        "নভেম্বর" to 11,
        "ডিসেম্বর" to 12
    )

    private val BN_DAY_WORDS = mapOf(
        "এক" to 1, "পহেলা" to 1, "১" to 1,
        "দুই" to 2, "দোসরা" to 2,
        "তিন" to 3, "তেসরা" to 3,
        "চার" to 4, "চৌঠা" to 4,
        "পাঁচ" to 5, "পাচ" to 5,
        "ছয়" to 6, "ছয়" to 6,
        "সাত" to 7,
        "আট" to 8,
        "নয়" to 9, "নয়" to 9,
        "দশ" to 10,
        "এগারো" to 11, "এগার" to 11,
        "বারো" to 12, "বার" to 12,
        "তেরো" to 13, "তের" to 13,
        "চৌদ্দ" to 14,
        "পনেরো" to 15, "পনের" to 15,
        "ষোল" to 16, "ষোলো" to 16,
        "সতেরো" to 17, "সতের" to 17,
        "আঠারো" to 18, "আঠার" to 18, "আঠারই" to 18,
        "উনিশ" to 19, "উনিশে" to 19,
        "বিশ" to 20, "বিশে" to 20,
        "একুশ" to 21, "একুশে" to 21,
        "বাইশ" to 22, "বাইশে" to 22,
        "তেইশ" to 23, "তেইশে" to 23,
        "চব্বিশ" to 24, "চব্বিশে" to 24,
        "পঁচিশ" to 25, "পঁচিশে" to 25,
        "ছাব্বিশ" to 26, "ছাব্বিশে" to 26,
        "সাতাশ" to 27, "সাতাশে" to 27,
        "আটাশ" to 28, "আটাশে" to 28,
        "ঊনত্রিশ" to 29, "উনত্রিশ" to 29,
        "ত্রিশ" to 30, "তিরিশ" to 30,
        "একত্রিশ" to 31
    )

    private val BN_UNIT_DIGITS = mapOf(
        "শূন্য" to 0, "এক" to 1, "দুই" to 2, "তিন" to 3, "চার" to 4,
        "পাঁচ" to 5, "ছয়" to 6, "ছয়" to 6, "সাত" to 7, "আট" to 8,
        "নয়" to 9, "নয়" to 9,
        "দশ" to 10, "এগারো" to 11, "এগার" to 11, "বারো" to 12, "বার" to 12,
        "তেরো" to 13, "তের" to 13, "চৌদ্দ" to 14, "পনেরো" to 15, "পনের" to 15,
        "ষোল" to 16, "সতেরো" to 17, "সতের" to 17, "আঠারো" to 18, "আঠার" to 18,
        "উনিশ" to 19, "বিশ" to 20, "একুশ" to 21, "বাইশ" to 22, "তেইশ" to 23,
        "চব্বিশ" to 24, "পঁচিশ" to 25,
        "আশি" to 80, "নব্বই" to 90, "নিরানব্বই" to 99,
        "বিরানব্বই" to 92, "তিরানব্বই" to 93, "চুরানব্বই" to 94,
        "পঁচানব্বই" to 95, "ছিয়ানব্বই" to 96, "সাতানব্বই" to 97, "আটানব্বই" to 98
    )

    private val EN_PLACE_TO_BN = mapOf(
        "alfadanga" to "আলফাডাঙ্গা",
        "faridpur" to "ফরিদপুর",
        "bana" to "বানা",
        "gauripur" to "গৌরীপুর",
        "mymensingh" to "ময়মনসিংহ",
        "maoha" to "মাওহা",
        "khulna" to "খুলনা",
        "khalishpur" to "খালিশপুর",
        "doulatpur" to "দৌলতপুর",
        "daulatpur" to "দৌলতপুর",
        "dhaka" to "ঢাকা",
        "chattogram" to "চট্টগ্রাম",
        "chittagong" to "চট্টগ্রাম",
        "rajshahi" to "রাজশাহী",
        "sylhet" to "সিলেট",
        "rangpur" to "রংপুর",
        "barishal" to "বরিশাল",
        "barisal" to "বরিশাল",
        "feni" to "ফেনী",
        "habiganj" to "হবিগঞ্জ"
    )

    data class AddressParts(
        val village: String = "",
        val post: String = "",
        val union: String = "",
        val upazila: String = "",
        val district: String = ""
    )

    private data class DateTriple(
        val day: Int? = null,
        val month: Int? = null,
        val year: Int? = null
    ) {
        val isComplete: Boolean
            get() = day != null && month != null && year != null &&
                day in 1..31 && month in 1..12 && year in 1900..2100

        fun formatBn(): String {
            if (!isComplete) return ""
            val dStr = day!!.toString().padStart(2, '0')
            val mStr = month!!.toString().padStart(2, '0')
            val yStr = year!!.toString().padStart(4, '0')
            return bn("$dStr/$mStr/$yStr")
        }
    }

    fun buildGeminiVisionPrompt(hintNote: String = ""): String = buildString {
        appendLine("বাংলাদেশ জন্ম নিবন্ধন সনদ OCR। ৪টি সাধারণ ফরম্যাটের যেকোনো একটি থেকে তথ্য বের করে শুধু JSON দিন:")
        appendLine("• Format1(BDRIS_DIGITAL_RULE_9_10): সাদা ২-কলাম বাংলা+ইংরেজি, উপরে ১৭ সংখ্যার BRN ও Barcode/QR।")
        appendLine("• Format2(BENGALI_FORM_3): 'জমনি ফরম-৩', ঘরকাটা ১৭ সংখ্যার জন্ম নিবন্ধন নম্বর, ঘরকাটা ৮ সংখ্যার জন্ম তারিখ + 'কথায়:', নিচে বক্সে পিতা/মাতার নাম (পিতা/মাতার নিজেদের নিবন্ধন নম্বর শিক্ষার্থীর সাথে মেলাবেন না)।")
        appendLine("• Format3(LEGACY_PAPER_FORM_3): '(ইউপিজমনি ফরম-৩)' পুরোনো কাগজ, ঘরকাটা ১৭ বাংলা অঙ্ক, DD-MM-YYYY + কথায়, সংক্ষিপ্ত ঠিকানা 'গ্রাম:...,ডাক:...,থানা:...। উপজেলা:...,জেলা:...।'")
        appendLine("• Format4(EVERIFY_WEB_SCREENSHOT): কালো ব্যাকগ্রাউন্ড everify.bdris.gov.bd, ইংরেজি মাস ('12 APRIL 2001'), ১৭ সংখ্যার BRN, ৪-কলাম বাংলা+ইংরেজি, নিচে 'Location of the Register office : ...'")
        if (hintNote.isNotBlank()) {
            appendLine("ইঙ্গিত: $hintNote")
        }
        appendLine("নিয়ম: সব ইংরেজি অঙ্কে (brn অবশ্যই উপরের মূল ১৭ অঙ্ক), dob যেমন আছে, dobWords ('কথায়'/'In Word' থাকলে), বাংলা ও ইংরেজি নাম/পিতা/মাতা/জন্মস্থান আলাদা রাখুন। অস্পষ্ট/অনুপস্থিত হলে \"\" দিন।")
        append("JSON: {\"fmt\":\"BDRIS_DIGITAL_RULE_9_10|BENGALI_FORM_3|LEGACY_PAPER_FORM_3|EVERIFY_WEB_SCREENSHOT\",\"brn\":\"\",\"dob\":\"\",\"dobWords\":\"\",\"sex\":\"\",\"nameBn\":\"\",\"nameEn\":\"\",\"fatherBn\":\"\",\"fatherEn\":\"\",\"motherBn\":\"\",\"motherEn\":\"\",\"birthPlaceBn\":\"\",\"birthPlaceEn\":\"\",\"addressBn\":\"\",\"addressEn\":\"\",\"regOffice\":\"\"}")
    }

    fun normalizeDigitsToEn(raw: String): String = fromBn(raw).trim()

    fun normalizeBrn17(
        rawBrn: String,
        barcodeBrn: String = "",
        dobYear: Int? = null
    ): Pair<String, List<String>> {
        val notes = mutableListOf<String>()
        val barcodeDigits = fromBn(barcodeBrn).filter { it.isDigit() }
        val ocrDigits = fromBn(rawBrn).filter { it.isDigit() }

        if (barcodeDigits.length == 17 && ocrDigits.length == 17) {
            if (ocrDigits == barcodeDigits) {
                return ocrDigits to notes
            }
            val ocrYear = ocrDigits.take(4).toIntOrNull()
            val barYear = barcodeDigits.take(4).toIntOrNull()
            val diffCount = ocrDigits.indices.count { ocrDigits[it] != barcodeDigits[it] }

            return when {
                dobYear != null && ocrYear == dobYear && barYear != dobYear -> {
                    notes += "সতর্কতা: ছবির লিখিত জন্ম নিবন্ধন নম্বর ($ocrDigits) ও বারকোডের নম্বর ($barcodeDigits) ভিন্ন। জন্মসাল (${bn(dobYear.toString())}) অনুযায়ী লিখিত নম্বর রাখা হয়েছে — অনুগ্রহ করে সনদটি যাচাই করুন।"
                    ocrDigits to notes
                }
                dobYear != null && barYear == dobYear && ocrYear != dobYear -> {
                    notes += "সতর্কতা: লিখিত নম্বর ($ocrDigits) ও বারকোডের নম্বর ($barcodeDigits) ভিন্ন। জন্মসাল (${bn(dobYear.toString())}) অনুযায়ী বারকোডের নম্বর নেওয়া হয়েছে — অনুগ্রহ করে যাচাই করুন।"
                    barcodeDigits to notes
                }
                ocrDigits.take(4) == barcodeDigits.take(4) && diffCount <= 2 -> {
                    notes += "বারকোড/QR থেকে ১৭ সংখ্যার নিবন্ধন নম্বর ($barcodeDigits) নিশ্চিত করা হয়েছে (লিখিত পাঠে সামান্য পার্থক্য ছিল: $ocrDigits)।"
                    barcodeDigits to notes
                }
                else -> {
                    notes += "সতর্কতা: ছবির লিখিত জন্ম নিবন্ধন নম্বর ($ocrDigits) ও বারকোডের নম্বর ($barcodeDigits) মিলছে না — অনুগ্রহ করে মূল সনদ যাচাই করুন।"
                    ocrDigits to notes
                }
            }
        }

        if (barcodeDigits.length == 17) {
            if (dobYear != null && barcodeDigits.take(4).toIntOrNull() != dobYear) {
                notes += "সতর্কতা: বারকোডের নম্বর ($barcodeDigits) ও জন্মতারিখের সাল (${bn(dobYear.toString())}) মিলছে না — অনুগ্রহ করে যাচাই করুন।"
            } else if (ocrDigits.isNotBlank() && ocrDigits != barcodeDigits) {
                notes += "বারকোড/QR থেকে ১৭ সংখ্যার নিবন্ধন নম্বর স্বয়ংক্রিয়ভাবে নিশ্চিত করা হয়েছে।"
            }
            return barcodeDigits to notes
        }

        if (ocrDigits.length == 17) {
            if (dobYear != null && ocrDigits.take(4).toIntOrNull() != dobYear) {
                notes += "সতর্কতা: জন্ম নিবন্ধন নম্বরের প্রথম ৪ অঙ্ক (${ocrDigits.take(4)}) ও জন্মতারিখের সাল (${bn(dobYear.toString())}) ভিন্ন — অনুগ্রহ করে যাচাই করুন।"
            }
            return ocrDigits to notes
        }

        if (ocrDigits.isNotBlank()) {
            notes += "জন্ম নিবন্ধন নম্বর ১৭ সংখ্যার কম বা বেশি (${bn(ocrDigits.length.toString())} অঙ্ক) — অনুগ্রহ করে যাচাই করুন।"
        }
        return ocrDigits to notes
    }

    fun normalizeSex(raw: String): String {
        val clean = raw.trim()
        if (clean.isBlank()) return ""
        val lower = clean.lowercase(Locale.ENGLISH)
        return when {
            lower == "m" || lower == "male" || clean.contains("পুরুষ") || clean.contains("ছেলে") || clean.contains("বালক") -> "পুরুষ"
            lower == "f" || lower == "female" || clean.contains("নারী") || clean.contains("মহিলা") || clean.contains("মেয়ে") || clean.contains("মেয়ে") || clean.contains("বালিকা") -> "নারী"
            lower.contains("other") || clean.contains("অন্যান্য") || clean.contains("তৃতীয়") -> "অন্যান্য"
            else -> clean
        }
    }

    fun normalizeDob(rawDob: String, dobWords: String = ""): Pair<String, List<String>> {
        val notes = mutableListOf<String>()
        val numericParsed = parseNumericDob(rawDob)
        val wordsParsed = parseDobFromWords(dobWords)

        if (numericParsed != null && numericParsed.isComplete) {
            if (wordsParsed != null && wordsParsed.isComplete && wordsParsed != numericParsed) {
                // Trust words for occluded/obscured Form-3 month/day digits when lengths suggest box glitches
                val hasBoxMask = rawDob.contains('?') || rawDob.contains('*') || rawDob.contains('_')
                if (hasBoxMask) {
                    return wordsParsed.formatBn() to notes
                }
                notes += "জন্মতারিখের অঙ্ক (${numericParsed.formatBn()}) ও কথায় (${wordsParsed.formatBn()}) কিছুটা ভিন্ন — অনুগ্রহ করে মিলিয়ে নিন।"
            }
            return numericParsed.formatBn() to notes
        }

        if (wordsParsed != null && wordsParsed.isComplete) {
            notes += "'কথায়' লেখা থেকে জন্মতারিখ পুনরুদ্ধার করা হয়েছে।"
            return wordsParsed.formatBn() to notes
        }

        val partial = DateTriple(
            day = numericParsed?.day ?: wordsParsed?.day,
            month = numericParsed?.month ?: wordsParsed?.month,
            year = numericParsed?.year ?: wordsParsed?.year
        )
        if (partial.isComplete) {
            notes += "অঙ্ক ও 'কথায়' অংশ সমন্বয় করে জন্মতারিখ সম্পূর্ণ করা হয়েছে।"
            return partial.formatBn() to notes
        }

        val fallback = rawDob.trim()
        if (fallback.isNotBlank()) {
            notes += "জন্মতারিখের ফরম্যাট যাচাই করুন ($fallback)।"
        }
        return fallback to notes
    }

    private fun parseNumericDob(raw: String): DateTriple? {
        val en = fromBn(raw).trim()
        if (en.isBlank()) return null

        // Standard DD/MM/YYYY or DD-MM-YYYY or DD.MM.YYYY
        Regex("^(\\d{1,2})[/\\-.](\\d{1,2})[/\\-.](\\d{4})$").find(en)?.let { m ->
            val d = m.groupValues[1].toIntOrNull()
            val mo = m.groupValues[2].toIntOrNull()
            val y = m.groupValues[3].toIntOrNull()
            if (d in 1..31 && mo in 1..12 && y in 1900..2100) {
                return DateTriple(d, mo, y)
            }
        }

        // ISO YYYY-MM-DD
        Regex("^(\\d{4})[/\\-.](\\d{1,2})[/\\-.](\\d{1,2})$").find(en)?.let { m ->
            val y = m.groupValues[1].toIntOrNull()
            val mo = m.groupValues[2].toIntOrNull()
            val d = m.groupValues[3].toIntOrNull()
            if (d in 1..31 && mo in 1..12 && y in 1900..2100) {
                return DateTriple(d, mo, y)
            }
        }

        // Boxed 8-digit DDMMYYYY (with optional spaces between boxes)
        val compactDigits = en.filter { it.isDigit() }
        if (compactDigits.length == 8 && !en.any { it.isLetter() }) {
            val d = compactDigits.substring(0, 2).toIntOrNull()
            val mo = compactDigits.substring(2, 4).toIntOrNull()
            val y = compactDigits.substring(4, 8).toIntOrNull()
            if (d in 1..31 && mo in 1..12 && y in 1900..2100) {
                return DateTriple(d, mo, y)
            }
        }

        // English month text: "12 APRIL 2001" or "APRIL 12, 2001"
        val cleanedText = en.replace(",", " ").replace(Regex("\\s+"), " ").trim()
        Regex("^(\\d{1,2})\\s+([A-Za-z]+)\\s+(\\d{4})$").find(cleanedText)?.let { m ->
            val d = m.groupValues[1].toIntOrNull()
            val mo = EN_MONTHS[m.groupValues[2].lowercase(Locale.ENGLISH)]
            val y = m.groupValues[3].toIntOrNull()
            if (d in 1..31 && mo != null && y in 1900..2100) {
                return DateTriple(d, mo, y)
            }
        }
        Regex("^([A-Za-z]+)\\s+(\\d{1,2})\\s+(\\d{4})$").find(cleanedText)?.let { m ->
            val mo = EN_MONTHS[m.groupValues[1].lowercase(Locale.ENGLISH)]
            val d = m.groupValues[2].toIntOrNull()
            val y = m.groupValues[3].toIntOrNull()
            if (d in 1..31 && mo != null && y in 1900..2100) {
                return DateTriple(d, mo, y)
            }
        }

        // Bengali month text: "১৮ জুন ১৯৯৯"
        val parts = cleanedText.split(" ").filter { it.isNotBlank() }
        if (parts.size >= 3) {
            val d = parts[0].filter { it.isDigit() }.toIntOrNull()
            val mo = BN_MONTHS[parts[1]]
            val y = parts.last().filter { it.isDigit() }.toIntOrNull()
            if (d in 1..31 && mo != null && y in 1900..2100) {
                return DateTriple(d, mo, y)
            }
        }

        // Partial day & year if middle digits occluded (e.g. "20??2007")
        val partialYear = Regex("((?:19|20)\\d{2})\\s*$").find(en)?.groupValues?.getOrNull(1)?.toIntOrNull()
        val partialDay = Regex("^\\s*(\\d{1,2})").find(en)?.groupValues?.getOrNull(1)?.toIntOrNull()?.takeIf { it in 1..31 }
        return if (partialDay != null || partialYear != null) DateTriple(day = partialDay, year = partialYear) else null
    }

    private fun parseDobFromWords(rawWords: String): DateTriple? {
        val clean = rawWords.trim()
        if (clean.isBlank()) return null
        val tokens = clean.replace(",", " ").replace("।", " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
        if (tokens.isEmpty()) return null

        // Check Bengali month
        val bnMonthIdx = tokens.indexOfFirst { BN_MONTHS.containsKey(it) }
        if (bnMonthIdx >= 0) {
            val month = BN_MONTHS[tokens[bnMonthIdx]]
            val dayToken = tokens.getOrNull(bnMonthIdx - 1)
            val day = dayToken?.let { BN_DAY_WORDS[it] ?: fromBn(it).toIntOrNull() }?.takeIf { it in 1..31 }
            val yearTokens = tokens.drop(bnMonthIdx + 1)
            val year = parseBanglaYearWords(yearTokens)
            if (day != null || month != null || year != null) {
                return DateTriple(day, month, year)
            }
        }

        // Check English month
        val enMonthIdx = tokens.indexOfFirst { EN_MONTHS.containsKey(it.lowercase(Locale.ENGLISH)) }
        if (enMonthIdx >= 0) {
            val month = EN_MONTHS[tokens[enMonthIdx].lowercase(Locale.ENGLISH)]
            val dayToken = tokens.getOrNull(enMonthIdx - 1)?.lowercase(Locale.ENGLISH)
            val day = dayToken?.let { parseEnglishDayWord(it) }
            val year = parseEnglishYearWords(tokens.drop(enMonthIdx + 1))
            if (day != null || month != null || year != null) {
                return DateTriple(day, month, year)
            }
        }

        return null
    }

    private fun parseBanglaYearWords(tokens: List<String>): Int? {
        if (tokens.isEmpty()) return null
        val numeric = fromBn(tokens.joinToString("")).filter { it.isDigit() }
        if (numeric.length == 4) return numeric.toIntOrNull()

        var year = 0
        var i = 0
        while (i < tokens.size) {
            val t = tokens[i]
            val next = tokens.getOrNull(i + 1)
            when {
                next == "হাজার" -> {
                    val mult = BN_UNIT_DIGITS[t] ?: return null
                    year += mult * 1000
                    i += 2
                }
                next == "শত" || next == "শ" -> {
                    val mult = BN_UNIT_DIGITS[t] ?: return null
                    year += mult * 100
                    i += 2
                }
                t == "শত" -> i++
                else -> {
                    val v = BN_UNIT_DIGITS[t]
                    if (v != null) year += v
                    i++
                }
            }
        }
        return year.takeIf { it in 1900..2100 }
    }

    private fun parseEnglishDayWord(token: String): Int? {
        token.filter { it.isDigit() }.toIntOrNull()?.takeIf { it in 1..31 }?.let { return it }
        val map = mapOf(
            "one" to 1, "first" to 1, "two" to 2, "second" to 2, "three" to 3, "third" to 3,
            "four" to 4, "fourth" to 4, "five" to 5, "fifth" to 5, "six" to 6, "sixth" to 6,
            "seven" to 7, "seventh" to 7, "eight" to 8, "eighth" to 8, "nine" to 9, "ninth" to 9,
            "ten" to 10, "tenth" to 10, "eleven" to 11, "eleventh" to 11, "twelve" to 12, "twelfth" to 12,
            "thirteen" to 13, "thirteenth" to 13, "fourteen" to 14, "fourteenth" to 14,
            "fifteen" to 15, "fifteenth" to 15, "sixteen" to 16, "sixteenth" to 16,
            "seventeen" to 17, "seventeenth" to 17, "eighteen" to 18, "eighteenth" to 18,
            "nineteen" to 19, "nineteenth" to 19, "twenty" to 20, "twentieth" to 20,
            "thirty" to 30, "thirtieth" to 30
        )
        return map[token]
    }

    private fun parseEnglishYearWords(tokens: List<String>): Int? {
        if (tokens.isEmpty()) return null
        val joinedDigits = tokens.joinToString("").filter { it.isDigit() }
        if (joinedDigits.length == 4) return joinedDigits.toIntOrNull()

        val small = mapOf(
            "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5,
            "six" to 6, "seven" to 7, "eight" to 8, "nine" to 9, "ten" to 10,
            "eleven" to 11, "twelve" to 12, "thirteen" to 13, "fourteen" to 14,
            "fifteen" to 15, "sixteen" to 16, "seventeen" to 17, "eighteen" to 18,
            "nineteen" to 19, "nienteen" to 19, "twenteen" to 20,
            "twenty" to 20, "thirty" to 30, "forty" to 40, "fifty" to 50,
            "sixty" to 60, "seventy" to 70, "eighty" to 80, "ninety" to 90
        )
        val lower = tokens.map { it.lowercase(Locale.ENGLISH) }
        if (lower.contains("thousand")) {
            val tIdx = lower.indexOf("thousand")
            val th = small[lower.getOrNull(tIdx - 1)] ?: 2
            var rem = 0
            lower.drop(tIdx + 1).forEach { tok ->
                if (tok != "and") rem += small[tok] ?: 0
            }
            return (th * 1000 + rem).takeIf { it in 1900..2100 }
        }
        if (lower.size >= 2) {
            val century = small[lower[0]]
            if (century != null && century in 19..20) {
                val tail = lower.drop(1).sumOf { small[it] ?: 0 }
                return (century * 100 + tail).takeIf { it in 1900..2100 }
            }
        }
        return null
    }

    private fun normalizePlaceToken(raw: String): String {
        val cleaned = raw.trim()
            .removeSuffix("।")
            .removeSuffix(".")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleaned.isBlank()) return ""
        val enLower = cleaned.lowercase(Locale.ENGLISH)
            .removeSuffix(" union parishad")
            .removeSuffix(" municipality")
            .removeSuffix(" pourashava")
            .removeSuffix(" upazila")
            .removeSuffix(" district")
            .trim()
        EN_PLACE_TO_BN[enLower]?.let { return it }
        return cleaned
            .replace(Regex("(?i)\\s*union\\s*parishad$"), "")
            .replace(Regex("\\s*ইউনিয়ন\\s*পরিষদ$"), "")
            .replace(Regex("\\s*পৌরসভা$"), "")
            .trim()
    }

    fun parseAddressAndOfficeFallback(
        addressBn: String,
        addressEn: String = "",
        regOffice: String = ""
    ): AddressParts {
        var village = ""
        var post = ""
        var union = ""
        var upazila = ""
        var district = ""

        val normalizedBn = addressBn
            .replace("।", ",")
            .replace(";", ",")
            .replace("\n", ",")
            .trim()

        if (normalizedBn.isNotBlank()) {
            // Labeled extraction for Format 1 & Format 3 ("গ্রামঃ ...", "ডাকঘরঃ ...", "থানা:", "উপজেলা:", "জেলা:")
            Regex("(?:^|[,;।\\s])(?:গ্রাম|মহল্লা|বাড়ি|বাসা)\\s*[:ঃ]\\s*([^,।]+)").find(normalizedBn)?.let {
                village = normalizePlaceToken(it.groupValues[1])
            }
            Regex("(?:^|[,;।\\s])(?:ডাকঘর|ডাক|পোস্ট|পোঃ)\\s*[:ঃ]\\s*([^,।]+)").find(normalizedBn)?.let {
                post = normalizePlaceToken(it.groupValues[1])
            }
            Regex("(?:^|[,;।\\s])(?:ইউনিয়ন|পৌরসভা|সিটি)\\s*[:ঃ]\\s*([^,।]+)").find(normalizedBn)?.let {
                union = normalizePlaceToken(it.groupValues[1])
            }
            Regex("(?:^|[,;।\\s])(?:উপজেলা|থানা)\\s*[:ঃ]\\s*([^,।]+)").find(normalizedBn)?.let {
                val cand = normalizePlaceToken(it.groupValues[1])
                if (upazila.isBlank()) upazila = cand
            }
            Regex("(?:^|[,;।\\s])(?:উপজেলা)\\s*[:ঃ]\\s*([^,।]+)").find(normalizedBn)?.let {
                upazila = normalizePlaceToken(it.groupValues[1])
            }
            Regex("(?:^|[,;।\\s])(?:জেলা)\\s*[:ঃ]\\s*([^,।]+)").find(normalizedBn)?.let {
                district = normalizePlaceToken(it.groupValues[1])
            }

            // Positional tokens fallback (Format 1 tail & Format 2 comma-separated)
            val unlabelledTokens = normalizedBn.split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .mapNotNull { tok ->
                    val stripped = tok
                        .replace(Regex("^(?:গ্রাম|মহল্লা|ডাকঘর|ডাক|পোস্ট|পোঃ|ইউনিয়ন|থানা|উপজেলা|জেলা)\\s*[:ঃ]\\s*"), "")
                        .trim()
                    stripped.takeIf { it.isNotBlank() }
                }
                .filterNot { tok ->
                    tok.contains("বিভাগ") ||
                        tok.equals("বাংলাদেশ", ignoreCase = true) ||
                        tok.equals("Bangladesh", ignoreCase = true) ||
                        tok.startsWith("ওয়ার্ড") ||
                        tok.startsWith("Ward", ignoreCase = true)
                }

            if (unlabelledTokens.isNotEmpty()) {
                if (district.isBlank()) {
                    district = normalizePlaceToken(unlabelledTokens.last())
                }
                if (upazila.isBlank() && unlabelledTokens.size >= 2) {
                    val cand = normalizePlaceToken(unlabelledTokens[unlabelledTokens.size - 2])
                    if (cand != district) upazila = cand
                }
                if (union.isBlank() && unlabelledTokens.size >= 3) {
                    val cand = normalizePlaceToken(unlabelledTokens[unlabelledTokens.size - 3])
                    if (cand != upazila && cand != district && cand != post) union = cand
                }
                if (village.isBlank()) {
                    val cand = normalizePlaceToken(unlabelledTokens.first())
                    if (cand != upazila && cand != district) village = cand
                }
            }
        }

        // Format 4 & Format 1 Register Office fallback (e.g., "BANA, ALFADANGA, FARIDPUR" or "Maoha Union Parishad, Gauripur, Mymensingh")
        if (regOffice.isNotBlank()) {
            val cleanOffice = regOffice
                .removePrefix("Location of the Register office")
                .removePrefix("Location of the Register Office")
                .trim()
                .trimStart(':', ' ')
                .removeSuffix(".")
            val officeTokens = cleanOffice.split(",", "\n")
                .map { normalizePlaceToken(it) }
                .filter {
                    it.isNotBlank() &&
                        !it.contains("Office of the Registrar", ignoreCase = true) &&
                        !it.contains("Bangladesh", ignoreCase = true)
                }
            if (officeTokens.size >= 3) {
                if (district.isBlank()) district = officeTokens.last()
                if (upazila.isBlank()) upazila = officeTokens[officeTokens.size - 2]
                if (union.isBlank()) union = officeTokens[officeTokens.size - 3]
            } else if (officeTokens.size == 2) {
                if (district.isBlank()) district = officeTokens.last()
                if (upazila.isBlank()) upazila = officeTokens.first()
            } else if (officeTokens.size == 1 && union.isBlank()) {
                union = officeTokens.first()
            }
        }

        // Address EN fallback if BN address was completely empty
        if (addressBn.isBlank() && addressEn.isNotBlank()) {
            val enTokens = addressEn.split(",", "\n")
                .map { normalizePlaceToken(it) }
                .filter { it.isNotBlank() && !it.equals("Bangladesh", ignoreCase = true) }
            if (enTokens.isNotEmpty()) {
                if (district.isBlank()) district = enTokens.last()
                if (upazila.isBlank() && enTokens.size >= 2) upazila = enTokens[enTokens.size - 2]
                if (village.isBlank()) village = enTokens.first()
            }
        }

        return AddressParts(
            village = village,
            post = post,
            union = union,
            upazila = upazila,
            district = district
        )
    }

    fun parseFromJson(
        rawText: String,
        hints: BirthCertBarcodeHints = BirthCertBarcodeHints(),
        darkThemeDetected: Boolean = false
    ): ExtractedBirthCertificate {
        val payload = extractBalancedJsonObject(rawText)
        val json = JSONObject(payload)
        return parseFromJsonObject(json, hints, darkThemeDetected)
    }

    fun parseFromJsonObject(
        json: JSONObject,
        hints: BirthCertBarcodeHints = BirthCertBarcodeHints(),
        darkThemeDetected: Boolean = false
    ): ExtractedBirthCertificate {
        fun clean(key: String): String {
            if (!json.has(key) || json.isNull(key)) return ""
            val v = json.optString(key, "").trim()
            return if (v.equals("null", ignoreCase = true)) "" else v
        }

        val rawFmt = clean("fmt").ifBlank { clean("format") }
        val fmt = BirthCertFormat.fromWire(rawFmt).let { parsed ->
            if (parsed == BirthCertFormat.UNKNOWN && darkThemeDetected) BirthCertFormat.EVERIFY_WEB_SCREENSHOT else parsed
        }
        val dobWords = clean("dobWords")
        val (dob, dobNotes) = normalizeDob(clean("dob"), dobWords)
        val dobYear = Regex("(\\d{4})\\s*$").find(fromBn(dob))?.groupValues?.getOrNull(1)?.toIntOrNull()
        val (brn, brnNotes) = normalizeBrn17(
            rawBrn = clean("brn").ifBlank { clean("birthRegNo") },
            barcodeBrn = hints.barcodeBrn17,
            dobYear = dobYear
        )
        val sex = normalizeSex(clean("sex"))
        val addressBn = clean("addressBn").ifBlank { clean("permanentAddress") }
        val addressEn = clean("addressEn")
        val regOffice = clean("regOffice")
        val addr = parseAddressAndOfficeFallback(addressBn, addressEn, regOffice)

        return ExtractedBirthCertificate(
            format = fmt,
            birthRegNo = brn,
            dob = dob,
            dobWords = dobWords,
            sex = sex,
            nameBn = clean("nameBn"),
            nameEn = clean("nameEn"),
            fatherBn = clean("fatherBn"),
            fatherEn = clean("fatherEn"),
            motherBn = clean("motherBn"),
            motherEn = clean("motherEn"),
            birthPlaceBn = clean("birthPlaceBn"),
            birthPlaceEn = clean("birthPlaceEn"),
            village = addr.village,
            post = addr.post,
            union = addr.union,
            upazila = addr.upazila,
            district = addr.district,
            regOffice = regOffice,
            permanentAddressRaw = addressBn.ifBlank { addressEn },
            verifiedByBarcodeBrn = hints.barcodeBrn17,
            qrVerifyUrl = hints.qrVerifyUrl,
            darkThemeDetected = darkThemeDetected,
            confidenceNotes = (brnNotes + dobNotes).distinct()
        )
    }

    fun validateClassRollRule(cls: Int, roll: Int): String? {
        if (cls <= 0 && roll > 0) {
            return "রোল দিতে হলে আগে শ্রেণি নির্বাচন করুন (শুধু রোল দেওয়া যাবে না)।"
        }
        return null
    }

    private fun normalizePersonNameForMatch(raw: String): String =
        raw.trim()
            .lowercase(Locale.ENGLISH)
            .replace("মোঃ", "মো")
            .replace("মো.", "মো")
            .replace("মো:", "মো")
            .replace("মোছাঃ", "মোছা")
            .replace("মোসাঃ", "মোছা")
            .replace(Regex("[.\\-_,।\\s]+"), "")

    fun findDuplicateStudent(
        extracted: ExtractedBirthCertificate,
        existingStudents: List<Student>,
        settings: Settings
    ): Student? {
        val cleanBrn = fromBn(extracted.birthRegNo).filter { it.isDigit() }
        if (cleanBrn.length == 17) {
            val brnFieldKeys = settings.customFields
                .filter { cf ->
                    val l = cf.label.lowercase(Locale.ENGLISH)
                    l.contains("নিবন্ধন") || l.contains("registration") || l.contains("brn")
                }
                .map { it.key }
                .toSet()

            existingStudents.firstOrNull { st ->
                st.x.entries.any { (k, v) ->
                    val isBrnCandidate = k in brnFieldKeys || k.contains("brn", ignoreCase = true) || k.contains("nid", ignoreCase = true)
                    val digits = fromBn(v).filter { it.isDigit() }
                    digits == cleanBrn && (isBrnCandidate || digits.length == 17)
                }
            }?.let { return it }
        }

        val targetName = normalizePersonNameForMatch(extracted.nameBn.ifBlank { extracted.nameEn })
        if (targetName.isBlank()) return null
        val targetFather = normalizePersonNameForMatch(extracted.fatherBn.ifBlank { extracted.fatherEn })
        val targetDob = fromBn(extracted.dob).filter { it.isDigit() }

        return existingStudents.firstOrNull { st ->
            val stName = normalizePersonNameForMatch(st.name)
            if (stName != targetName) return@firstOrNull false
            val fatherMatch = targetFather.isNotBlank() &&
                normalizePersonNameForMatch(st.guardian) == targetFather
            val dobMatch = targetDob.length >= 8 && st.x.values.any { v ->
                fromBn(v).filter { it.isDigit() } == targetDob
            }
            fatherMatch || dobMatch
        }
    }

    private fun isEnglishCustomFieldLabel(label: String): Boolean {
        val l = label.lowercase(Locale.ENGLISH)
        return l.contains("ইংরেজি") || l.contains("english") || l.contains("(en)")
    }

    private fun findExistingFieldKey(
        settings: Settings,
        canonicalLabel: String,
        englishField: Boolean,
        keywords: List<String>
    ): String? {
        settings.customFields.firstOrNull {
            it.label.trim().equals(canonicalLabel, ignoreCase = true)
        }?.let { return it.key }

        return settings.customFields.firstOrNull { cf ->
            val l = cf.label.trim().lowercase(Locale.ENGLISH)
            val matchesKw = keywords.any { kw -> l.contains(kw) }
            if (!matchesKw) false
            else if (englishField) isEnglishCustomFieldLabel(l) || cf.label.all { it.code < 128 }
            else !isEnglishCustomFieldLabel(l)
        }?.key
    }

    /**
     * Maps scanned Birth Certificate data into a Student + Settings update plan.
     * English fields (`নাম (ইংরেজি)`, `পিতার নাম (ইংরেজি)`, `মাতার নাম (ইংরেজি)`) are ALWAYS
     * auto-saved whenever present.
     */
    fun buildStudentSavePlan(
        extracted: ExtractedBirthCertificate,
        cls: Int,
        roll: Int,
        religion: String,
        mobile: String,
        existingTarget: Student?,
        settings: Settings,
        isAdmin: Boolean,
        extras: BirthCertManualExtras = BirthCertManualExtras()
    ): BirthCertSavePlan {
        val safeCls = cls.coerceIn(0, 20)
        val safeRoll = if (safeCls <= 0) 0 else roll.coerceIn(0, 9999)
        val safeReligion = religion.trim().ifBlank { existingTarget?.religion ?: RELIGIONS.first() }
        val safeMobile = fromBn(mobile).trim()

        val workingFields = settings.customFields.toMutableList()
        val createdFields = mutableListOf<CustomFieldDef>()
        val usedKeys = workingFields.map { it.key }.toMutableSet()
        existingTarget?.x?.keys?.let { usedKeys.addAll(it) }

        fun ensureFieldKey(
            canonicalLabel: String,
            englishField: Boolean,
            keywords: List<String>,
            preferredKeySeed: String
        ): String {
            val found = findExistingFieldKey(
                settings.copy(customFields = workingFields),
                canonicalLabel,
                englishField,
                keywords
            )
            if (found != null) return found

            val newKey = Repo.makeCustomFieldKey(preferredKeySeed, usedKeys)
            usedKeys.add(newKey)
            val def = CustomFieldDef(key = newKey, label = canonicalLabel)
            workingFields.add(def)
            createdFields.add(def)
            return newKey
        }

        val nextX = existingTarget?.x?.toMutableMap() ?: mutableMapOf()
        val autoSavedEnglishLabels = mutableListOf<String>()

        fun putIfNotBlank(
            value: String,
            canonicalLabel: String,
            englishField: Boolean,
            keywords: List<String>,
            preferredKeySeed: String
        ) {
            val cleanVal = value.trim()
            if (cleanVal.isBlank()) return
            val key = ensureFieldKey(canonicalLabel, englishField, keywords, preferredKeySeed)
            nextX[key] = cleanVal
            if (englishField) {
                autoSavedEnglishLabels += canonicalLabel
            }
        }

        fun putBuiltInOrExisting(
            value: String,
            directKey: String,
            canonicalLabel: String,
            keywords: List<String>
        ) {
            val cleanVal = value.trim()
            if (cleanVal.isBlank()) return
            val existingCfKey = findExistingFieldKey(
                settings.copy(customFields = workingFields),
                canonicalLabel,
                englishField = false,
                keywords = keywords
            )
            // Always prefer built-in main key when no legacy custom field exists (never auto-create custom field)
            val key = existingCfKey ?: directKey
            nextX[key] = cleanVal
        }

        // Essential built-in main fields (never auto-created as custom fields)
        putBuiltInOrExisting(
            value = extracted.motherBn,
            directKey = X_KEY_MOTHER,
            canonicalLabel = "মাতার নাম",
            keywords = listOf("মাতা", "মায়ের", "mother")
        )
        putBuiltInOrExisting(
            value = extracted.dob,
            directKey = X_KEY_DOB,
            canonicalLabel = "জন্মতারিখ",
            keywords = listOf("জন্মতারিখ", "জন্ম তারিখ", "dob", "birth")
        )
        putBuiltInOrExisting(
            value = extracted.birthRegNo,
            directKey = X_KEY_BRN,
            canonicalLabel = "জন্ম নিবন্ধন নম্বর",
            keywords = listOf("নিবন্ধন", "registration", "brn")
        )
        putBuiltInOrExisting(
            value = extracted.sex,
            directKey = X_KEY_GENDER,
            canonicalLabel = "লিঙ্গ",
            keywords = listOf("লিঙ্গ", "sex", "gender")
        )
        putIfNotBlank(
            value = extracted.birthPlaceBn.ifBlank { extracted.birthPlaceEn },
            canonicalLabel = "জন্মস্থান",
            englishField = false,
            keywords = listOf("জন্মস্থান", "birth place", "birthplace"),
            preferredKeySeed = "birth_place"
        )

        // Auto-save English fields
        putIfNotBlank(
            value = extracted.nameEn,
            canonicalLabel = "নাম (ইংরেজি)",
            englishField = true,
            keywords = listOf("নাম", "name", "student"),
            preferredKeySeed = "name_en"
        )
        putIfNotBlank(
            value = extracted.fatherEn,
            canonicalLabel = "পিতার নাম (ইংরেজি)",
            englishField = true,
            keywords = listOf("পিতা", "পিতার", "father"),
            preferredKeySeed = "father_name_en"
        )
        putIfNotBlank(
            value = extracted.motherEn,
            canonicalLabel = "মাতার নাম (ইংরেজি)",
            englishField = true,
            keywords = listOf("মাতা", "মাতার", "mother"),
            preferredKeySeed = "mother_name_en"
        )

        val primaryName = extracted.nameBn.trim().ifBlank { extracted.nameEn.trim() }
        val primaryFather = extracted.fatherBn.trim().ifBlank { extracted.fatherEn.trim() }

        var finalStudent = if (existingTarget != null) {
            existingTarget.copy(
                cls = safeCls,
                roll = safeRoll,
                name = primaryName.ifBlank { existingTarget.name },
                guardian = primaryFather.ifBlank { existingTarget.guardian },
                village = extracted.village.trim().ifBlank { existingTarget.village },
                union = extracted.union.trim().ifBlank { existingTarget.union },
                post = extracted.post.trim().ifBlank { existingTarget.post },
                upazila = extracted.upazila.trim().ifBlank { existingTarget.upazila },
                district = extracted.district.trim().ifBlank { existingTarget.district },
                mobile = safeMobile.ifBlank { existingTarget.mobile },
                religion = safeReligion,
                x = nextX
            )
        } else {
            createEmptyStudent(safeCls, safeRoll, safeReligion).copy(
                name = primaryName,
                guardian = primaryFather,
                village = extracted.village.trim(),
                union = extracted.union.trim(),
                post = extracted.post.trim(),
                upazila = extracted.upazila.trim().ifBlank { DEFAULT_UPAZILA },
                district = extracted.district.trim().ifBlank { DEFAULT_DISTRICT },
                mobile = safeMobile,
                x = nextX
            )
        }

        // Apply manual student-entry extras (email, special needs, pre-primary tier, status, admission date)
        if (extras.email.isNotBlank()) {
            finalStudent = StudentProfileHelper.withEmail(finalStudent, settings, extras.email.trim())
        }
        if (extras.isSpecialNeeds || existingTarget == null) {
            finalStudent = finalStudent.withSpecialNeeds(extras.isSpecialNeeds)
        }
        if (extras.prePrimaryTier != null && safeCls == prePrimaryClassIdFor(settings.customClasses)) {
            finalStudent = StudentProfileHelper.withPrePrimaryTier(finalStudent, extras.prePrimaryTier)
        }
        val cleanPromo = extras.promoStatus.trim().uppercase()
        val cleanAdmDate = extras.admissionDate.trim().ifBlank {
            if (existingTarget == null) StudentProfileHelper.todayDateBn() else ""
        }
        val cleanYear = extras.academicYear.trim()
        val cleanStudentCode = extras.studentCode.trim()
        if (cleanPromo.isNotEmpty() || cleanAdmDate.isNotEmpty() || cleanYear.isNotEmpty() || cleanStudentCode.isNotEmpty()) {
            val extraX = finalStudent.x.toMutableMap()
            if (cleanPromo.isNotEmpty()) extraX[X_KEY_PROMO_STATUS] = cleanPromo
            if (cleanAdmDate.isNotEmpty()) extraX[X_KEY_ADMISSION_DATE] = cleanAdmDate
            if (cleanYear.isNotEmpty()) extraX[X_KEY_ACADEMIC_YEAR] = cleanYear
            if (cleanStudentCode.isNotEmpty()) extraX[X_KEY_STUDENT_CODE] = cleanStudentCode
            finalStudent = finalStudent.copy(x = extraX)
        }

        val updatedSettings = if (isAdmin && createdFields.isNotEmpty()) {
            settings.copy(customFields = workingFields)
        } else {
            settings
        }

        return BirthCertSavePlan(
            student = finalStudent,
            updatedSettings = updatedSettings,
            createdFields = if (isAdmin) createdFields else emptyList(),
            settingsChanged = updatedSettings != settings,
            autoSavedEnglishLabels = autoSavedEnglishLabels
        )
    }
}

/**
 * Offline zero-API parser for pasted BDRIS / everify verification text or copied certificate text.
 */
object BirthCertOfflineTextParser {

    fun parse(rawText: String): ExtractedBirthCertificate {
        val text = rawText.trim()
        if (text.isBlank()) return ExtractedBirthCertificate(format = BirthCertFormat.TEXT_PASTE)

        val lines = text.lines().map { it.trim() }.filter { it.isNotBlank() }

        fun findAfterLabel(vararg regexes: Regex): String {
            for (re in regexes) {
                re.find(text)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }?.let {
                    return it
                }
            }
            return ""
        }

        val isEverify = text.contains("BIRTH REGISTRATION RECORD VERIFICATION", ignoreCase = true) ||
            text.contains("REGISTERED PERSON NAME", ignoreCase = true) ||
            text.contains("everify.bdris", ignoreCase = true)

        var brnMatch = Regex("(?:Birth\\s*Registration\\s*Number|জন্ম\\s*নিবন্ধন\\s*নম্বর)[ \\t]*[:ঃ]?[ \\t]*([০-৯0-9]{17})", RegexOption.IGNORE_CASE)
            .find(text)?.groupValues?.getOrNull(1)
            ?: Regex("(?<!\\d)([০-৯0-9]{17})(?!\\d)").find(text)?.groupValues?.getOrNull(1).orEmpty()

        var rawDob = ""
        var rawSex = ""

        // Tabular header + next value row (e.g. everify: "DATE OF BIRTH   BIRTH REGISTRATION NUMBER   SEX")
        lines.forEachIndexed { idx, line ->
            val upper = line.uppercase(Locale.ENGLISH)
            if (upper.contains("DATE OF BIRTH") && (upper.contains("BIRTH REGISTRATION NUMBER") || upper.contains("SEX"))) {
                val headerCols = line.split(Regex("\\t+|\\s{2,}")).map { it.trim().uppercase(Locale.ENGLISH) }
                val valueLine = lines.getOrNull(idx + 1).orEmpty()
                val valueCols = valueLine.split(Regex("\\t+|\\s{2,}")).map { it.trim() }.filter { it.isNotBlank() }
                headerCols.forEachIndexed { colIdx, h ->
                    val v = valueCols.getOrNull(colIdx).orEmpty()
                    if (v.isNotBlank()) {
                        when {
                            h.contains("DATE OF BIRTH") && rawDob.isBlank() -> rawDob = v
                            h.contains("BIRTH REGISTRATION NUMBER") && brnMatch.isBlank() -> brnMatch = v
                            h == "SEX" && rawSex.isBlank() -> rawSex = v
                        }
                    }
                }
            }
        }

        if (rawDob.isBlank()) {
            rawDob = findAfterLabel(
                Regex("(?:DATE\\s*OF\\s*BIRTH|জন্ম\\s*তারিখ)[ \\t]*[:ঃ]?[ \\t]*([০-৯0-9][^\\n\\t]{5,25}?)(?=\\s{2,}|\\n|\\t|$)", RegexOption.IGNORE_CASE)
            )
        }
        val dobWords = findAfterLabel(
            Regex("(?:কথায়|কথায়|In\\s*Word)[ \\t]*[:ঃ]?[ \\t]*([^\\n]+)", RegexOption.IGNORE_CASE)
        )
        if (rawSex.isBlank()) {
            rawSex = findAfterLabel(
                Regex("(?:SEX|লিঙ্গ)[ \\t]*[:ঃ]?[ \\t]*(Male|Female|Other|পুরুষ|নারী|মহিলা|অন্যান্য)(?=[\\s,;।]|$)", RegexOption.IGNORE_CASE)
            )
        }

        var nameBn = ""
        var nameEn = ""
        var fatherBn = ""
        var fatherEn = ""
        var motherBn = ""
        var motherEn = ""
        var birthPlaceBn = ""
        var birthPlaceEn = ""
        var addressBn = ""
        var regOffice = ""

        // Handle tab-separated or multi-space bilingual lines from everify / PDF text copy
        lines.forEach { line ->
            val cols = line.split(Regex("\\t+|\\s{2,}")).map { it.trim() }.filter { it.isNotBlank() }
            if (cols.size >= 4) {
                val c0 = cols[0].lowercase(Locale.ENGLISH)
                val c2 = cols[2].lowercase(Locale.ENGLISH)
                when {
                    c0.contains("নিবন্ধিত ব্যক্তির নাম") || c0 == "নাম" -> {
                        nameBn = cols[1]
                        if (c2.contains("name")) nameEn = cols[3]
                    }
                    c0.contains("জন্মস্থান") || c0.contains("জন্ম স্থান") -> {
                        birthPlaceBn = cols[1]
                        if (c2.contains("place")) birthPlaceEn = cols[3]
                    }
                    c0.contains("মাতার নাম") || c0 == "মাতা" -> {
                        motherBn = cols[1]
                        if (c2.contains("mother")) motherEn = cols[3]
                    }
                    c0.contains("পিতার নাম") || c0 == "পিতা" -> {
                        fatherBn = cols[1]
                        if (c2.contains("father")) fatherEn = cols[3]
                    }
                }
            }
        }

        if (nameBn.isBlank()) {
            nameBn = findAfterLabel(
                Regex("(?:নিবন্ধিত\\s*ব্যক্তির\\s*নাম|শিশুর\\s*নাম|নাম)\\s*[:ঃ]\\s*([^\\n\\t]+)")
            )
        }
        if (nameEn.isBlank()) {
            nameEn = findAfterLabel(
                Regex("(?:REGISTERED\\s*PERSON\\s*NAME|Name)\\s*[:ঃ]\\s*([A-Za-z .'-]+)")
            )
        }
        if (fatherBn.isBlank()) {
            fatherBn = findAfterLabel(
                Regex("(?:পিতার\\s*নাম|পিতা)\\s*[:ঃ]\\s*([^\\n\\t]+)")
            )
        }
        if (fatherEn.isBlank()) {
            fatherEn = findAfterLabel(
                Regex("(?:FATHER'?S?\\s*NAME)\\s*[:ঃ]\\s*([A-Za-z .'-]+)", RegexOption.IGNORE_CASE)
            )
        }
        if (motherBn.isBlank()) {
            motherBn = findAfterLabel(
                Regex("(?:মাতার\\s*নাম|মাতা)\\s*[:ঃ]\\s*([^\\n\\t]+)")
            )
        }
        if (motherEn.isBlank()) {
            motherEn = findAfterLabel(
                Regex("(?:MOTHER'?S?\\s*NAME)\\s*[:ঃ]\\s*([A-Za-z .'-]+)", RegexOption.IGNORE_CASE)
            )
        }
        if (birthPlaceBn.isBlank()) {
            birthPlaceBn = findAfterLabel(
                Regex("(?:জন্মস্থান|জন্ম\\s*স্থান)\\s*[:ঃ]\\s*([^\\n\\t]+)")
            )
        }
        if (birthPlaceEn.isBlank()) {
            birthPlaceEn = findAfterLabel(
                Regex("(?:PLACE\\s*OF\\s*BIRTH)\\s*[:ঃ]\\s*([A-Za-z ,.'-]+)", RegexOption.IGNORE_CASE)
            )
        }
        addressBn = findAfterLabel(
            Regex("(?:স্থায়ী\\s*ঠিকানা|স্থায়ী\\s*ঠিকানা)\\s*[:ঃ]\\s*([^\\n]+)")
        )
        regOffice = findAfterLabel(
            Regex("Location\\s*of\\s*the\\s*Register\\s*office\\s*[:ঃ]?\\s*([^\\n]+)", RegexOption.IGNORE_CASE),
            Regex("(?:REGISTRATION\\s*OFFICE|নিবন্ধকের\\s*কার্যালয়)\\s*[:ঃ]?\\s*([^\\n]+)", RegexOption.IGNORE_CASE)
        )

        val (brn, brnNotes) = BirthCertPostProcessor.normalizeBrn17(brnMatch)
        val (dob, dobNotes) = BirthCertPostProcessor.normalizeDob(rawDob, dobWords)
        val addr = BirthCertPostProcessor.parseAddressAndOfficeFallback(addressBn, "", regOffice)

        return ExtractedBirthCertificate(
            format = if (isEverify) BirthCertFormat.EVERIFY_WEB_SCREENSHOT else BirthCertFormat.TEXT_PASTE,
            birthRegNo = brn,
            dob = dob,
            dobWords = dobWords,
            sex = BirthCertPostProcessor.normalizeSex(rawSex),
            nameBn = nameBn,
            nameEn = nameEn,
            fatherBn = fatherBn,
            fatherEn = fatherEn,
            motherBn = motherBn,
            motherEn = motherEn,
            birthPlaceBn = birthPlaceBn,
            birthPlaceEn = birthPlaceEn,
            village = addr.village,
            post = addr.post,
            union = addr.union,
            upazila = addr.upazila,
            district = addr.district,
            regOffice = regOffice,
            permanentAddressRaw = addressBn,
            confidenceNotes = (brnNotes + dobNotes).distinct()
        )
    }
}
