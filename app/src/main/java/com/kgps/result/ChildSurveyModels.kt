package com.kgps.result

import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer
import java.util.Locale

enum class SurveyGender(
    val id: String,
    val labelBn: String
) {
    BOY("boy", "বালক"),
    GIRL("girl", "বালিকা"),
    OTHER("other", "অন্যান্য"),
    UNKNOWN("unknown", "অজানা");

    companion object {
        fun fromIdOrLabel(raw: String?): SurveyGender {
            val clean = raw?.trim().orEmpty().lowercase()
            if (clean.isEmpty()) return UNKNOWN
            return when {
                clean == "boy" || clean == "m" || clean == "male" ||
                    clean.contains("বালক") || clean.contains("ছাত্র") && !clean.contains("ছাত্রী") -> BOY
                clean == "girl" || clean == "f" || clean == "female" ||
                    clean.contains("বালিকা") || clean.contains("ছাত্রী") || clean.contains("মেয়ে") || clean.contains("মেয়ে") -> GIRL
                clean == "other" || clean.contains("অন্যান্য") -> OTHER
                else -> UNKNOWN
            }
        }
    }
}

enum class SurveySpecialNeedsType(
    val id: String,
    val shortBn: String,
    val labelBn: String
) {
    NONE("none", "না", "সাধারণ (বিশেষ চাহিদা নেই)"),
    MILD_ELIGIBLE("mild_eligible", "সহনশীল (ভর্তিযোগ্য)", "সহনশীল মাত্রায় বিশেষ চাহিদাসম্পন্ন (ভর্তিযোগ্য)"),
    SEVERE_INELIGIBLE("severe_ineligible", "তীব্র (ভর্তিযোগ্য নয়)", "তীব্রমাত্রায় বিশেষ চাহিদাসম্পন্ন (ভর্তিযোগ্য নয়)");

    val isSpecialNeeds: Boolean get() = this != NONE

    companion object {
        fun fromIdOrLabel(raw: String?): SurveySpecialNeedsType {
            val nfc = Normalizer.normalize(raw?.trim().orEmpty(), Normalizer.Form.NFC)
                .replace("\u200B", "")
                .replace("\u200C", "")
                .replace("\u200D", "")
                .replace("\uFEFF", "")
                .replace(Regex("\\s+"), " ")
                .trim()
                .lowercase(Locale.ROOT)
            val ascii = fromBn(nfc)
            if (ascii.isEmpty() ||
                ascii in setOf(
                    "none", "no", "n", "false", "0", "-", "—", "na", "n/a", "nil",
                    "normal", "general", "regular",
                    "না", "নাই", "নেই", "নহে", "সাধারণ", "স্বাভাবিক", "নয়", "নয়"
                )
            ) {
                return NONE
            }
            if (ascii.contains("প্রযোজ্য নয়") ||
                ascii.contains("প্রযোজ্য নয়") ||
                ascii.contains("চাহিদা নেই") ||
                ascii.contains("চাহিদাসম্পন্ন নয়") ||
                ascii.contains("চাহিদাসম্পন্ন নয়") ||
                ascii.contains("প্রতিবন্ধী নয়") ||
                ascii.contains("প্রতিবন্ধী নয়") ||
                ascii.contains("no special") ||
                ascii.contains("not disabled")
            ) {
                return NONE
            }
            if (ascii == "severe_ineligible" ||
                ascii.contains("তীব্র") ||
                ascii.contains("গুরুতর") ||
                ascii.contains("ineligible") ||
                ascii.contains("not eligible") ||
                ascii.contains("অযোগ্য") ||
                ascii.contains("যোগ্য নয়") ||
                ascii.contains("যোগ্য নয়") ||
                ascii.contains("severe")
            ) {
                return SEVERE_INELIGIBLE
            }
            if (ascii == "mild_eligible" ||
                ascii.contains("সহনশীল") ||
                ascii.contains("ভর্তিযোগ্য") ||
                ascii.contains("হ্যাঁ") ||
                ascii.contains("হাঁ") ||
                ascii == "হ্যা" ||
                ascii == "ha" ||
                ascii == "haa" ||
                ascii == "yes" ||
                ascii == "y" ||
                ascii == "true" ||
                ascii == "t" ||
                ascii == "1" ||
                ascii == "আছে" ||
                ascii == "প্রযোজ্য" ||
                ascii.contains("eligible") ||
                ascii.contains("mild") ||
                ascii.contains("cwsn") ||
                ascii.contains("special") ||
                ascii.contains("বিশেষ") ||
                ascii.contains("প্রতিবন্ধী") ||
                ascii.contains("স্বতন্ত্র") ||
                ascii.contains("অটিজম") ||
                ascii.contains("autism") ||
                ascii.contains("দৃষ্টি") ||
                ascii.contains("শ্রবণ") ||
                ascii.contains("বাক") ||
                ascii.contains("শারীরিক") ||
                ascii.contains("বুদ্ধি") ||
                ascii.contains("মানসিক") ||
                ascii.contains("বহুবিধ") ||
                ascii.contains("disabled") ||
                ascii.contains("disability")
            ) {
                return MILD_ELIGIBLE
            }
            return NONE
        }
    }
}

enum class SurveyEducationStatus(
    val id: String,
    val labelBn: String,
    val shortBn: String
) {
    OWN_SCHOOL("own_school", "নিজ বিদ্যালয়ে অধ্যয়নরত", "নিজ বিদ্যালয়"),
    OTHER_SCHOOL("other_school", "অন্য বিদ্যালয় / মাদ্রাসায় অধ্যয়নরত", "অন্য বিদ্যালয়"),
    NOT_ENROLLED("not_enrolled", "অভর্তি (বিদ্যালয়ের বাইরে)", "অভর্তি"),
    DROPOUT("dropout", "এ বছরে ঝরে পড়া", "ঝরে পড়া"),
    HOLD_OR_COMPLETED("hold_completed", "ভাসমান / হদিস পাওয়া যায়নি (Hold)", "ভাসমান (Hold)");

    companion object {
        fun fromId(raw: String?): SurveyEducationStatus =
            entries.firstOrNull { it.id == raw?.trim()?.lowercase() } ?: OWN_SCHOOL
    }
}

enum class SurveyEnrollmentSource(
    val id: String,
    val labelBn: String
) {
    IN_CATCHMENT_SURVEY("in_survey", "জরিপ এলাকার শিশু"),
    OUTSIDE_SURVEY("outside_survey", "জরিপের বাহির থেকে আগত");

    companion object {
        fun fromId(raw: String?): SurveyEnrollmentSource =
            entries.firstOrNull { it.id == raw?.trim()?.lowercase() } ?: IN_CATCHMENT_SURVEY
    }
}

enum class SurveyOwnSchoolLevel(
    val id: String,
    val maxClassRank: Int,
    val labelBn: String,
    val shortBn: String,
    val subtitleBn: String
) {
    PRIMARY_5(
        id = "primary_5",
        maxClassRank = 5,
        labelBn = "৫ম শ্রেণি পর্যন্ত (প্রাথমিক)",
        shortBn = "৫ম পর্যন্ত",
        subtitleBn = "৫ম শেষ হলে ৬ষ্ঠ শ্রেণি অন্য বিদ্যালয় / মাধ্যমিক হিসেবে ধরা হবে"
    ),
    JUNIOR_8(
        id = "junior_8",
        maxClassRank = 8,
        labelBn = "৮ম শ্রেণি পর্যন্ত (নিম্ন মাধ্যমিক/সংযুক্ত)",
        shortBn = "৮ম পর্যন্ত",
        subtitleBn = "৬ষ্ঠ–৮ম শ্রেণিও নিজ বিদ্যালয়ে ধরা হবে; ৮ম শেষ হলে ৯ম অন্য বিদ্যালয়"
    );

    companion object {
        fun fromId(raw: String?): SurveyOwnSchoolLevel =
            entries.firstOrNull { it.id == raw?.trim()?.lowercase() } ?: PRIMARY_5
    }
}

data class SurveyHousehold(
    val id: String,
    val houseNo: String = "",
    val headName: String = "",
    val village: String = "",
    val union: String = "",
    val upazila: String = DEFAULT_UPAZILA,
    val district: String = DEFAULT_DISTRICT,
    val mobile: String = "",
    val totalFamilyMembers: Int = 4,
    val isCatchmentArea: Boolean = true,
    val addressNote: String = "",
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("id", id)
        put("houseNo", houseNo)
        put("headName", headName)
        put("village", village)
        put("union", union)
        put("upazila", upazila)
        put("district", district)
        put("mobile", mobile)
        put("totalFamilyMembers", totalFamilyMembers)
        put("isCatchmentArea", isCatchmentArea)
        put("addressNote", addressNote)
        put("updatedAtMs", updatedAtMs)
    }

    companion object {
        fun fromJsonObject(obj: JSONObject?): SurveyHousehold? {
            if (obj == null) return null
            val id = obj.optString("id").trim()
            if (id.isEmpty()) return null
            return SurveyHousehold(
                id = id,
                houseNo = obj.optString("houseNo").trim(),
                headName = obj.optString("headName").trim(),
                village = obj.optString("village").trim(),
                union = obj.optString("union").trim(),
                upazila = obj.optString("upazila", DEFAULT_UPAZILA).trim().ifBlank { DEFAULT_UPAZILA },
                district = obj.optString("district", DEFAULT_DISTRICT).trim().ifBlank { DEFAULT_DISTRICT },
                mobile = obj.optString("mobile").trim(),
                totalFamilyMembers = obj.optInt("totalFamilyMembers", 4).coerceIn(1, 50),
                isCatchmentArea = obj.optBoolean("isCatchmentArea", true),
                addressNote = obj.optString("addressNote").trim(),
                updatedAtMs = obj.optLong("updatedAtMs", 0L).coerceAtLeast(0L)
            )
        }
    }
}

data class SurveyChildRecord(
    val id: String, // স্থায়ী Unique ID (যেমন hhfx4367)
    val householdId: String = "",
    val name: String,
    val fatherName: String = "",
    val motherName: String = "",
    val dob: String = "",
    val birthRegNo: String = "",
    val gender: SurveyGender = SurveyGender.UNKNOWN,
    val specialNeeds: SurveySpecialNeedsType = SurveySpecialNeedsType.NONE,
    val religion: String = "ইসলাম",
    val village: String = "",
    val mobile: String = "",
    val addressNote: String = "",
    val linkedStudentId: String = "", // নিজ বিদ্যালয়ের Student.id এর সাথে ঐচ্ছিক সংযোগ
    val createdYear: Int = 2026,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val nameEn: String = "",
    val fatherEn: String = "",
    val motherEn: String = "",
    val post: String = "",
    val union: String = "",
    val upazila: String = "",
    val district: String = "",
    val birthPlace: String = "",
    val customValues: Map<String, String> = emptyMap()
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("id", id)
        put("householdId", householdId)
        put("name", name)
        put("fatherName", fatherName)
        put("motherName", motherName)
        put("dob", dob)
        put("birthRegNo", birthRegNo)
        put("gender", gender.id)
        put("specialNeeds", specialNeeds.id)
        put("religion", religion)
        put("village", village)
        put("mobile", mobile)
        put("addressNote", addressNote)
        put("linkedStudentId", linkedStudentId)
        put("createdYear", createdYear)
        put("updatedAtMs", updatedAtMs)
        if (nameEn.isNotBlank()) put("nameEn", nameEn)
        if (fatherEn.isNotBlank()) put("fatherEn", fatherEn)
        if (motherEn.isNotBlank()) put("motherEn", motherEn)
        if (post.isNotBlank()) put("post", post)
        if (union.isNotBlank()) put("union", union)
        if (upazila.isNotBlank()) put("upazila", upazila)
        if (district.isNotBlank()) put("district", district)
        if (birthPlace.isNotBlank()) put("birthPlace", birthPlace)
        if (customValues.isNotEmpty()) {
            put("customValues", JSONObject().also { cvObj ->
                customValues.forEach { (k, v) ->
                    if (k.isNotBlank() && v.isNotBlank()) cvObj.put(k, v)
                }
            })
        }
    }

    companion object {
        fun fromJsonObject(obj: JSONObject?): SurveyChildRecord? {
            if (obj == null) return null
            val id = obj.optString("id").trim()
            val name = obj.optString("name").trim()
            if (id.isEmpty() || name.isEmpty()) return null
            val cvObj = obj.optJSONObject("customValues")
            val customValues = linkedMapOf<String, String>()
            cvObj?.keys()?.forEach { k ->
                val v = cvObj.optString(k).trim()
                if (v.isNotEmpty()) customValues[k] = v
            }
            return SurveyChildRecord(
                id = id,
                householdId = obj.optString("householdId").trim(),
                name = name,
                fatherName = obj.optString("fatherName").trim(),
                motherName = obj.optString("motherName").trim(),
                dob = obj.optString("dob").trim(),
                birthRegNo = obj.optString("birthRegNo").trim(),
                gender = SurveyGender.fromIdOrLabel(obj.optString("gender")),
                specialNeeds = SurveySpecialNeedsType.fromIdOrLabel(obj.optString("specialNeeds")),
                religion = obj.optString("religion", "ইসলাম").trim().ifBlank { "ইসলাম" },
                village = obj.optString("village").trim(),
                mobile = obj.optString("mobile").trim(),
                addressNote = obj.optString("addressNote").trim(),
                linkedStudentId = obj.optString("linkedStudentId").trim(),
                createdYear = obj.optInt("createdYear", 2026).coerceIn(2010, 2100),
                updatedAtMs = obj.optLong("updatedAtMs", 0L).coerceAtLeast(0L),
                nameEn = obj.optString("nameEn").trim(),
                fatherEn = obj.optString("fatherEn").trim(),
                motherEn = obj.optString("motherEn").trim(),
                post = obj.optString("post").trim(),
                union = obj.optString("union").trim(),
                upazila = obj.optString("upazila").trim(),
                district = obj.optString("district").trim(),
                birthPlace = obj.optString("birthPlace").trim(),
                customValues = customValues
            )
        }
    }
}

data class SurveyYearSnapshot(
    val snapshotId: String,
    val childId: String,
    val surveyYear: Int,
    val ageYearsOverride: Int? = null, // DOB না থাকলে ম্যানুয়াল বয়স+
    val educationStatus: SurveyEducationStatus = SurveyEducationStatus.OWN_SCHOOL,
    val institutionName: String = "",
    val classLabel: String = "",
    val rollNo: String = "",
    val enrollmentSource: SurveyEnrollmentSource = SurveyEnrollmentSource.IN_CATCHMENT_SURVEY,
    val isRepeater: Boolean = false,
    val attendsRegularly: String = "", // "হ্যাঁ" / "না" / "প্রযোজ্য নয়" / ""
    val dropoutReason: String = "",    // লেখাপড়া ছেড়ে দেওয়ার কারণ
    val entryDate: String = "",        // দৈনিক এন্ট্রির তারিখ (dd/MM/yyyy)
    val remarks: String = "",
    val confirmedAtMs: Long = 0L,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val classProgressionOverride: String = "" // "" = অটো, "promoted" = পরবর্তী শ্রেণি, "same" = একই শ্রেণি
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("snapshotId", snapshotId)
        put("childId", childId)
        put("surveyYear", surveyYear)
        if (ageYearsOverride != null) put("ageYearsOverride", ageYearsOverride)
        put("educationStatus", educationStatus.id)
        put("institutionName", institutionName)
        put("classLabel", classLabel)
        put("rollNo", rollNo)
        put("enrollmentSource", enrollmentSource.id)
        put("isRepeater", isRepeater)
        put("attendsRegularly", attendsRegularly)
        put("dropoutReason", dropoutReason)
        put("entryDate", entryDate)
        put("remarks", remarks)
        put("confirmedAtMs", confirmedAtMs)
        put("updatedAtMs", updatedAtMs)
        if (classProgressionOverride.isNotBlank()) put("classProgressionOverride", classProgressionOverride)
    }

    companion object {
        fun fromJsonObject(obj: JSONObject?): SurveyYearSnapshot? {
            if (obj == null) return null
            val childId = obj.optString("childId").trim()
            val surveyYear = obj.optInt("surveyYear", 0)
            if (childId.isEmpty() || surveyYear !in 2010..2100) return null
            val snapshotId = obj.optString("snapshotId").trim().ifBlank { "${surveyYear}_$childId" }
            val ageOverride = if (obj.has("ageYearsOverride") && !obj.isNull("ageYearsOverride")) {
                obj.optInt("ageYearsOverride", -1).takeIf { it in 0..25 }
            } else null
            return SurveyYearSnapshot(
                snapshotId = snapshotId,
                childId = childId,
                surveyYear = surveyYear,
                ageYearsOverride = ageOverride,
                educationStatus = SurveyEducationStatus.fromId(obj.optString("educationStatus")),
                institutionName = obj.optString("institutionName").trim(),
                classLabel = obj.optString("classLabel").trim(),
                rollNo = obj.optString("rollNo").trim(),
                enrollmentSource = SurveyEnrollmentSource.fromId(obj.optString("enrollmentSource")),
                isRepeater = obj.optBoolean("isRepeater", false),
                attendsRegularly = obj.optString("attendsRegularly").trim(),
                dropoutReason = obj.optString("dropoutReason").trim(),
                entryDate = obj.optString("entryDate").trim(),
                remarks = obj.optString("remarks").trim(),
                confirmedAtMs = obj.optLong("confirmedAtMs", 0L).coerceAtLeast(0L),
                updatedAtMs = obj.optLong("updatedAtMs", 0L).coerceAtLeast(0L),
                classProgressionOverride = obj.optString("classProgressionOverride").trim()
            )
        }
    }
}

data class SurveyDropoutCohortOverride(
    val enrolled5YearsAgoBoys: Int? = null,
    val enrolled5YearsAgoGirls: Int? = null,
    val appearedLastYearFinalBoys: Int? = null,
    val appearedLastYearFinalGirls: Int? = null,
    val repeaterBoys: Int? = null,
    val repeaterGirls: Int? = null,
    val transferred5YearsBoys: Int? = null,
    val transferred5YearsGirls: Int? = null,
    val droppedOutBoys: Int? = null,
    val droppedOutGirls: Int? = null
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        enrolled5YearsAgoBoys?.let { put("enrolled5YearsAgoBoys", it) }
        enrolled5YearsAgoGirls?.let { put("enrolled5YearsAgoGirls", it) }
        appearedLastYearFinalBoys?.let { put("appearedLastYearFinalBoys", it) }
        appearedLastYearFinalGirls?.let { put("appearedLastYearFinalGirls", it) }
        repeaterBoys?.let { put("repeaterBoys", it) }
        repeaterGirls?.let { put("repeaterGirls", it) }
        transferred5YearsBoys?.let { put("transferred5YearsBoys", it) }
        transferred5YearsGirls?.let { put("transferred5YearsGirls", it) }
        droppedOutBoys?.let { put("droppedOutBoys", it) }
        droppedOutGirls?.let { put("droppedOutGirls", it) }
    }

    companion object {
        private fun optIntOrNull(obj: JSONObject, key: String): Int? =
            if (obj.has(key) && !obj.isNull(key)) obj.optInt(key, -1).takeIf { it >= 0 } else null

        fun fromJsonObject(obj: JSONObject?): SurveyDropoutCohortOverride {
            if (obj == null) return SurveyDropoutCohortOverride()
            return SurveyDropoutCohortOverride(
                enrolled5YearsAgoBoys = optIntOrNull(obj, "enrolled5YearsAgoBoys"),
                enrolled5YearsAgoGirls = optIntOrNull(obj, "enrolled5YearsAgoGirls"),
                appearedLastYearFinalBoys = optIntOrNull(obj, "appearedLastYearFinalBoys"),
                appearedLastYearFinalGirls = optIntOrNull(obj, "appearedLastYearFinalGirls"),
                repeaterBoys = optIntOrNull(obj, "repeaterBoys"),
                repeaterGirls = optIntOrNull(obj, "repeaterGirls"),
                transferred5YearsBoys = optIntOrNull(obj, "transferred5YearsBoys"),
                transferred5YearsGirls = optIntOrNull(obj, "transferred5YearsGirls"),
                droppedOutBoys = optIntOrNull(obj, "droppedOutBoys"),
                droppedOutGirls = optIntOrNull(obj, "droppedOutGirls")
            )
        }
    }
}

enum class SurveyHouseholdSerialStyle(val id: String, val labelBn: String) {
    KHANA_PREFIX("khana_prefix", "খানা-০১, খানা-০২"),
    PLAIN_NUMBER("plain_number", "১, ২, ৩"),
    PADDED_2("padded_2", "০১, ০২, ০৩"),
    PADDED_3("padded_3", "০০১, ০০২, ০০৩"),
    BARI_PREFIX("bari_prefix", "বাড়ি-০১, বাড়ি-০২"),
    NO_SUFFIX("no_suffix", "১ নং খানা"),
    CUSTOM_PREFIX("custom_prefix", "নিজস্ব প্রিফিক্স");

    companion object {
        fun fromId(raw: String?): SurveyHouseholdSerialStyle =
            entries.firstOrNull { it.id == raw?.trim()?.lowercase() } ?: KHANA_PREFIX
    }
}

enum class SurveyHouseholdSerialOrder(val id: String, val labelBn: String) {
    VILLAGE_HEAD("village_head", "গ্রাম ও প্রধান অনুযায়ী"),
    ENTRY_ORDER("entry_order", "এন্ট্রির ক্রম অনুযায়ী"),
    HOUSE_NO("house_no", "বাড়ি নং অনুযায়ী"),
    HEAD_NAME("head_name", "প্রধানের নাম অনুযায়ী");

    companion object {
        fun fromId(raw: String?): SurveyHouseholdSerialOrder =
            entries.firstOrNull { it.id == raw?.trim()?.lowercase() } ?: VILLAGE_HEAD
    }
}

enum class SurveyExternalInstitutionCategory(
    val id: String,
    val labelBn: String,
    val shortBn: String
) {
    KINDERGARTEN("kindergarten", "কিন্ডারগার্টেন", "কেজি"),
    MADRASA("madrasa", "মাদ্রাসা", "মাদ্রাসা"),
    OTHER_GOVT_PRIMARY("other_govt_primary", "অন্য সপ্রাবি", "অন্য সপ্রাবি"),
    NGO("ngo", "এনজিও স্কুল", "এনজিও"),
    SECONDARY_HIGH("secondary_high", "মাধ্যমিক / উচ্চতর", "মাধ্যমিক"),
    OTHER("other", "অন্যান্য", "অন্যান্য");

    companion object {
        fun fromId(raw: String?): SurveyExternalInstitutionCategory? =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) }
    }
}

enum class SurveyAgeReportTemplatePreset(
    val id: String,
    val labelBn: String,
    val descBn: String
) {
    CLASSIC(
        id = "classic",
        labelBn = "প্রচলিত ছক (ডিফল্ট)",
        descBn = "নিজ বিদ্যালয়, কেজি, মাদ্রাসা, অন্যান্য, বহির্ভূত ও সর্বমোট"
    ),
    UNIFIED_FORM_KHA(
        id = "unified_form_kha",
        labelBn = "একীভূত সারসংক্ষেপ ছক (ছক-খ)",
        descBn = "মোট জরিপকৃত, অত্র সপ্রাবি, অন্যান্য সপ্রাবি/কেজি/মাদ্রাসা/এনজিও, মাধ্যমিক, বহির্ভূত/ঝরে পড়া, বিশেষ চাহিদা"
    ),
    CUSTOM(
        id = "custom",
        labelBn = "কাস্টম বিন্যাস",
        descBn = "কলাম একসাথে বা আলাদা করে নিজের মতো সাজান"
    )
}

enum class SurveyAgeReportAtomicBucket(
    val id: String,
    val labelBn: String
) {
    OWN_SCHOOL("own_school", "নিজ বিদ্যালয় (অত্র সপ্রাবি)"),
    OTHER_GOVT_PRIMARY("other_govt_primary", "অন্য সপ্রাবি"),
    KINDERGARTEN("kindergarten", "কিন্ডারগার্টেন"),
    MADRASA("madrasa", "মাদ্রাসা"),
    NGO("ngo", "এনজিও স্কুল"),
    SECONDARY_HIGH("secondary_high", "মাধ্যমিক বা উচ্চতর"),
    OTHER_INSTITUTION("other_institution", "অন্যান্য প্রতিষ্ঠান"),
    NOT_ENROLLED("not_enrolled", "অভর্তি"),
    DROPOUT("dropout", "ঝরে পড়া")
}

enum class SurveyAgeReportTotalPosition(val labelBn: String) {
    RIGHT_ONLY("ডানে (সর্বমোট)"),
    LEFT_ONLY("বামে (মোট জরিপকৃত)"),
    BOTH("দুই পাশেই"),
    NONE("বাদ")
}

enum class SurveyAgeReportExternalMode(val labelBn: String) {
    ALL_MERGED("একত্রে (অন্য সপ্রাবি/কেজি/মাদ্রাসা/এনজিও)"),
    PRIVATE_MERGED("বেসরকারি একত্রে (কেজি/মাদ্রাসা/এনজিও)"),
    SPLIT_SELECTED("আলাদা আলাদা (বাছাইকৃত)")
}

enum class SurveyAgeReportOutOfSchoolMode(val labelBn: String) {
    MERGED("একত্রে (বহির্ভূত / ঝরে পড়া)"),
    SPLIT("আলাদা (অভর্তি ও ঝরে পড়া)"),
    INTO_OTHER("অন্যান্য কলামে যুক্ত")
}

enum class SurveyAgeReportFooterMode(val labelBn: String) {
    HEADMASTER_ONLY("শুধু প্রধান শিক্ষক"),
    THREE_OFFICERS("৩ কর্মকর্তার স্বাক্ষর (ছক-খ)"),
    NONE("স্বাক্ষর ছাড়া")
}

enum class SurveyAgeReportColumnKind {
    TOTAL_SURVEYED,
    PARTITION,
    FALLBACK_OTHER,
    SPECIAL_NEEDS
}

data class SurveyAgeReportColumnSpec(
    val id: String,
    val titleBn: String,
    val kind: SurveyAgeReportColumnKind,
    val buckets: Set<SurveyAgeReportAtomicBucket> = emptySet()
)

data class SurveyAgeReportLayoutConfig(
    val preset: SurveyAgeReportTemplatePreset = SurveyAgeReportTemplatePreset.CLASSIC,
    val totalPosition: SurveyAgeReportTotalPosition = SurveyAgeReportTotalPosition.RIGHT_ONLY,
    val leftTotalTitle: String = "মোট জরিপকৃত শিশু",
    val rightTotalTitle: String = "সর্বমোট",
    val showOwnSchool: Boolean = true,
    val ownSchoolTitle: String = "নিজ বিদ্যালয়ে",
    val externalMode: SurveyAgeReportExternalMode = SurveyAgeReportExternalMode.SPLIT_SELECTED,
    val mergedExternalTitle: String = "অন্যান্য সপ্রাবি/কেজি/মাদ্রাসা/এনজিও স্কুলে ভর্তিকৃত",
    val mergedPrivateTitle: String = "কেজি/মাদ্রাসা/এনজিও (সকল বেসরকারি)",
    val showOtherGovtPrimarySeparate: Boolean = false,
    val showKindergartenSeparate: Boolean = true,
    val showMadrasaSeparate: Boolean = true,
    val showNgoSeparate: Boolean = false,
    val showSecondarySeparate: Boolean = false,
    val secondaryTitle: String = "মাধ্যমিক বা উচ্চতর শ্রেণিতে অধ্যয়নরত",
    val outOfSchoolMode: SurveyAgeReportOutOfSchoolMode = SurveyAgeReportOutOfSchoolMode.MERGED,
    val mergedOutOfSchoolTitle: String = "বিদ্যালয় বহির্ভূত",
    val showSpecialNeedsColumn: Boolean = false,
    val specialNeedsTitle: String = "বিশেষ চাহিদা সম্পন্ন শিশু (মোটের মধ্যে)",
    val showFallbackOtherColumn: Boolean = true,
    val fallbackOtherTitle: String = "অন্যান্য",
    val useBalokBalikaLabels: Boolean = false,
    val showPrePrimaryAgeHint: Boolean = false,
    val showYearSuffixOnAgeRows: Boolean = false,
    val catchmentOnly: Boolean = false,
    val footerMode: SurveyAgeReportFooterMode = SurveyAgeReportFooterMode.HEADMASTER_ONLY,
    val customReportTitle: String = "",
    val customReportSubtitle: String = "",
    val emisCode: String = ""
) {
    fun resolveColumns(): List<SurveyAgeReportColumnSpec> {
        val cols = mutableListOf<SurveyAgeReportColumnSpec>()
        val covered = mutableSetOf<SurveyAgeReportAtomicBucket>()

        if (totalPosition == SurveyAgeReportTotalPosition.LEFT_ONLY || totalPosition == SurveyAgeReportTotalPosition.BOTH) {
            cols += SurveyAgeReportColumnSpec(
                id = "total_left",
                titleBn = leftTotalTitle.trim().ifBlank { "মোট জরিপকৃত শিশু" },
                kind = SurveyAgeReportColumnKind.TOTAL_SURVEYED
            )
        }

        if (showOwnSchool) {
            cols += SurveyAgeReportColumnSpec(
                id = "own_school",
                titleBn = ownSchoolTitle.trim().ifBlank { "নিজ বিদ্যালয়ে" },
                kind = SurveyAgeReportColumnKind.PARTITION,
                buckets = setOf(SurveyAgeReportAtomicBucket.OWN_SCHOOL)
            )
            covered += SurveyAgeReportAtomicBucket.OWN_SCHOOL
        }

        when (externalMode) {
            SurveyAgeReportExternalMode.ALL_MERGED -> {
                val extBuckets = setOf(
                    SurveyAgeReportAtomicBucket.OTHER_GOVT_PRIMARY,
                    SurveyAgeReportAtomicBucket.KINDERGARTEN,
                    SurveyAgeReportAtomicBucket.MADRASA,
                    SurveyAgeReportAtomicBucket.NGO,
                    SurveyAgeReportAtomicBucket.OTHER_INSTITUTION
                )
                cols += SurveyAgeReportColumnSpec(
                    id = "ext_all_merged",
                    titleBn = mergedExternalTitle.trim().ifBlank { "অন্যান্য সপ্রাবি/কেজি/মাদ্রাসা/এনজিও স্কুলে ভর্তিকৃত" },
                    kind = SurveyAgeReportColumnKind.PARTITION,
                    buckets = extBuckets
                )
                covered += extBuckets
            }
            SurveyAgeReportExternalMode.PRIVATE_MERGED -> {
                if (showOtherGovtPrimarySeparate) {
                    cols += SurveyAgeReportColumnSpec(
                        id = "other_govt_primary",
                        titleBn = "অন্য সপ্রাবি",
                        kind = SurveyAgeReportColumnKind.PARTITION,
                        buckets = setOf(SurveyAgeReportAtomicBucket.OTHER_GOVT_PRIMARY)
                    )
                    covered += SurveyAgeReportAtomicBucket.OTHER_GOVT_PRIMARY
                }
                val privateBuckets = setOf(
                    SurveyAgeReportAtomicBucket.KINDERGARTEN,
                    SurveyAgeReportAtomicBucket.MADRASA,
                    SurveyAgeReportAtomicBucket.NGO
                )
                cols += SurveyAgeReportColumnSpec(
                    id = "ext_private_merged",
                    titleBn = mergedPrivateTitle.trim().ifBlank { "কেজি/মাদ্রাসা/এনজিও (বেসরকারি)" },
                    kind = SurveyAgeReportColumnKind.PARTITION,
                    buckets = privateBuckets
                )
                covered += privateBuckets
            }
            SurveyAgeReportExternalMode.SPLIT_SELECTED -> {
                if (showOtherGovtPrimarySeparate) {
                    cols += SurveyAgeReportColumnSpec(
                        id = "other_govt_primary",
                        titleBn = "অন্য সপ্রাবি",
                        kind = SurveyAgeReportColumnKind.PARTITION,
                        buckets = setOf(SurveyAgeReportAtomicBucket.OTHER_GOVT_PRIMARY)
                    )
                    covered += SurveyAgeReportAtomicBucket.OTHER_GOVT_PRIMARY
                }
                if (showKindergartenSeparate) {
                    cols += SurveyAgeReportColumnSpec(
                        id = "kindergarten",
                        titleBn = "কিন্ডারগার্টেন",
                        kind = SurveyAgeReportColumnKind.PARTITION,
                        buckets = setOf(SurveyAgeReportAtomicBucket.KINDERGARTEN)
                    )
                    covered += SurveyAgeReportAtomicBucket.KINDERGARTEN
                }
                if (showMadrasaSeparate) {
                    cols += SurveyAgeReportColumnSpec(
                        id = "madrasa",
                        titleBn = "মাদ্রাসা",
                        kind = SurveyAgeReportColumnKind.PARTITION,
                        buckets = setOf(SurveyAgeReportAtomicBucket.MADRASA)
                    )
                    covered += SurveyAgeReportAtomicBucket.MADRASA
                }
                if (showNgoSeparate) {
                    cols += SurveyAgeReportColumnSpec(
                        id = "ngo",
                        titleBn = "এনজিও স্কুল",
                        kind = SurveyAgeReportColumnKind.PARTITION,
                        buckets = setOf(SurveyAgeReportAtomicBucket.NGO)
                    )
                    covered += SurveyAgeReportAtomicBucket.NGO
                }
            }
        }

        if (showSecondarySeparate) {
            cols += SurveyAgeReportColumnSpec(
                id = "secondary_high",
                titleBn = secondaryTitle.trim().ifBlank { "মাধ্যমিক বা উচ্চতর শ্রেণিতে অধ্যয়নরত" },
                kind = SurveyAgeReportColumnKind.PARTITION,
                buckets = setOf(SurveyAgeReportAtomicBucket.SECONDARY_HIGH)
            )
            covered += SurveyAgeReportAtomicBucket.SECONDARY_HIGH
        }

        when (outOfSchoolMode) {
            SurveyAgeReportOutOfSchoolMode.MERGED -> {
                val oosBuckets = setOf(
                    SurveyAgeReportAtomicBucket.NOT_ENROLLED,
                    SurveyAgeReportAtomicBucket.DROPOUT
                )
                cols += SurveyAgeReportColumnSpec(
                    id = "out_of_school_merged",
                    titleBn = mergedOutOfSchoolTitle.trim().ifBlank { "বিদ্যালয় বহির্ভূত" },
                    kind = SurveyAgeReportColumnKind.PARTITION,
                    buckets = oosBuckets
                )
                covered += oosBuckets
            }
            SurveyAgeReportOutOfSchoolMode.SPLIT -> {
                cols += SurveyAgeReportColumnSpec(
                    id = "not_enrolled",
                    titleBn = "অভর্তি",
                    kind = SurveyAgeReportColumnKind.PARTITION,
                    buckets = setOf(SurveyAgeReportAtomicBucket.NOT_ENROLLED)
                )
                cols += SurveyAgeReportColumnSpec(
                    id = "dropout",
                    titleBn = "ঝরে পড়া",
                    kind = SurveyAgeReportColumnKind.PARTITION,
                    buckets = setOf(SurveyAgeReportAtomicBucket.DROPOUT)
                )
                covered += SurveyAgeReportAtomicBucket.NOT_ENROLLED
                covered += SurveyAgeReportAtomicBucket.DROPOUT
            }
            SurveyAgeReportOutOfSchoolMode.INTO_OTHER -> Unit
        }

        val hasUncoveredBuckets = SurveyAgeReportAtomicBucket.entries.any { it !in covered }
        if (showFallbackOtherColumn || hasUncoveredBuckets) {
            // Ensure fallback "অন্যান্য" is placed before out-of-school / total if classic, or right before total/special needs
            val fallbackSpec = SurveyAgeReportColumnSpec(
                id = "fallback_other",
                titleBn = fallbackOtherTitle.trim().ifBlank { "অন্যান্য" },
                kind = SurveyAgeReportColumnKind.FALLBACK_OTHER
            )
            val insertBeforeIdx = cols.indexOfFirst {
                it.id == "out_of_school_merged" || it.id == "not_enrolled" || it.id == "secondary_high"
            }
            if (insertBeforeIdx >= 0 && preset == SurveyAgeReportTemplatePreset.CLASSIC) {
                cols.add(insertBeforeIdx, fallbackSpec)
            } else {
                cols += fallbackSpec
            }
        }

        if (showSpecialNeedsColumn) {
            cols += SurveyAgeReportColumnSpec(
                id = "special_needs_subset",
                titleBn = specialNeedsTitle.trim().ifBlank { "বিশেষ চাহিদা সম্পন্ন শিশু (মোটের মধ্যে)" },
                kind = SurveyAgeReportColumnKind.SPECIAL_NEEDS
            )
        }

        if (totalPosition == SurveyAgeReportTotalPosition.RIGHT_ONLY || totalPosition == SurveyAgeReportTotalPosition.BOTH) {
            cols += SurveyAgeReportColumnSpec(
                id = "total_right",
                titleBn = rightTotalTitle.trim().ifBlank { "সর্বমোট" },
                kind = SurveyAgeReportColumnKind.TOTAL_SURVEYED
            )
        }

        return cols
    }

    fun hasUncoveredBucketsWithoutFallback(): Boolean {
        val cols = copy(showFallbackOtherColumn = false).resolveColumns()
        val covered = cols.filter { it.kind == SurveyAgeReportColumnKind.PARTITION }
            .flatMapTo(HashSet()) { it.buckets }
        return SurveyAgeReportAtomicBucket.entries.any { it !in covered }
    }

    companion object {
        fun classicDefault(emisCode: String = ""): SurveyAgeReportLayoutConfig =
            SurveyAgeReportLayoutConfig(
                preset = SurveyAgeReportTemplatePreset.CLASSIC,
                totalPosition = SurveyAgeReportTotalPosition.RIGHT_ONLY,
                rightTotalTitle = "সর্বমোট",
                showOwnSchool = true,
                ownSchoolTitle = "নিজ বিদ্যালয়ে",
                externalMode = SurveyAgeReportExternalMode.SPLIT_SELECTED,
                showOtherGovtPrimarySeparate = false,
                showKindergartenSeparate = true,
                showMadrasaSeparate = true,
                showNgoSeparate = false,
                showSecondarySeparate = false,
                outOfSchoolMode = SurveyAgeReportOutOfSchoolMode.MERGED,
                mergedOutOfSchoolTitle = "বিদ্যালয় বহির্ভূত",
                showSpecialNeedsColumn = false,
                showFallbackOtherColumn = true,
                fallbackOtherTitle = "অন্যান্য",
                useBalokBalikaLabels = false,
                showPrePrimaryAgeHint = false,
                showYearSuffixOnAgeRows = false,
                catchmentOnly = false,
                footerMode = SurveyAgeReportFooterMode.HEADMASTER_ONLY,
                emisCode = emisCode
            )

        fun unifiedFormKha(emisCode: String = ""): SurveyAgeReportLayoutConfig =
            SurveyAgeReportLayoutConfig(
                preset = SurveyAgeReportTemplatePreset.UNIFIED_FORM_KHA,
                totalPosition = SurveyAgeReportTotalPosition.LEFT_ONLY,
                leftTotalTitle = "মোট জরিপকৃত শিশু",
                showOwnSchool = true,
                ownSchoolTitle = "অত্র সরকারি প্রাথমিক বিদ্যালয়ে ভর্তিকৃত",
                externalMode = SurveyAgeReportExternalMode.ALL_MERGED,
                mergedExternalTitle = "অন্যান্য সপ্রাবি/কেজি/মাদ্রাসা/এনজিও স্কুলে ভর্তিকৃত",
                showOtherGovtPrimarySeparate = false,
                showKindergartenSeparate = false,
                showMadrasaSeparate = false,
                showNgoSeparate = false,
                showSecondarySeparate = true,
                secondaryTitle = "মাধ্যমিক বা উচ্চতর শ্রেণিতে অধ্যয়নরত",
                outOfSchoolMode = SurveyAgeReportOutOfSchoolMode.MERGED,
                mergedOutOfSchoolTitle = "বিদ্যালয় বহির্ভূত / ঝরে পড়া শিশু",
                showSpecialNeedsColumn = true,
                specialNeedsTitle = "বিশেষ চাহিদা সম্পন্ন শিশু (মোটের মধ্যে)",
                showFallbackOtherColumn = false,
                fallbackOtherTitle = "অন্যান্য",
                useBalokBalikaLabels = true,
                showPrePrimaryAgeHint = true,
                showYearSuffixOnAgeRows = true,
                catchmentOnly = false,
                footerMode = SurveyAgeReportFooterMode.THREE_OFFICERS,
                emisCode = emisCode
            )
    }
}

data class SurveyYearConfig(
    val surveyYear: Int,
    val ageCutoffDate: String = "01/01/${surveyYear}",
    val ownSchoolName: String = "",
    val ownSchoolLevel: SurveyOwnSchoolLevel = SurveyOwnSchoolLevel.PRIMARY_5,
    val emisCode: String = "",
    val targetAdmissionAges: List<Int> = DEFAULT_ADMISSION_AGES,
    val maxSurveyAge: Int = DEFAULT_MAX_SURVEY_AGE,
    val clusterName: String = "",
    val upazilaName: String = DEFAULT_UPAZILA,
    val districtName: String = DEFAULT_DISTRICT,
    val catchmentVillages: List<String> = emptyList(),
    val headmasterName: String = "",
    val dropoutCohort: SurveyDropoutCohortOverride = SurveyDropoutCohortOverride(),
    val customFields: List<CustomFieldDef> = emptyList(),
    val householdSerialStyle: SurveyHouseholdSerialStyle = SurveyHouseholdSerialStyle.KHANA_PREFIX,
    val householdSerialPrefix: String = "",
    val householdSerialOrder: SurveyHouseholdSerialOrder = SurveyHouseholdSerialOrder.VILLAGE_HEAD,
    val householdSerialStart: Int = 1,
    val householdSerialUseEnglishDigits: Boolean = false,
    val externalInstitutionCategories: Map<String, SurveyExternalInstitutionCategory> = emptyMap()
) {
    fun effectiveOwnSchoolName(settings: Settings? = null): String =
        ownSchoolName.trim().ifBlank { settings?.school?.trim().orEmpty() }.ifBlank { "নিজ বিদ্যালয়" }

    fun effectiveAdmissionAges(): List<Int> =
        targetAdmissionAges.filter { it in 1..18 }.distinct().sorted().ifEmpty { DEFAULT_ADMISSION_AGES }

    fun effectiveMaxSurveyAge(): Int =
        maxSurveyAge.coerceIn(8, 25)

    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("surveyYear", surveyYear)
        put("ageCutoffDate", ageCutoffDate)
        put("ownSchoolName", ownSchoolName)
        if (ownSchoolLevel != SurveyOwnSchoolLevel.PRIMARY_5) {
            put("ownSchoolLevel", ownSchoolLevel.id)
        }
        if (emisCode.isNotBlank()) put("emisCode", emisCode)
        put("targetAdmissionAges", JSONArray().also { arr ->
            effectiveAdmissionAges().forEach { arr.put(it) }
        })
        if (effectiveMaxSurveyAge() != DEFAULT_MAX_SURVEY_AGE) {
            put("maxSurveyAge", effectiveMaxSurveyAge())
        }
        put("clusterName", clusterName)
        put("upazilaName", upazilaName)
        put("districtName", districtName)
        put("catchmentVillages", JSONArray().also { arr ->
            catchmentVillages.forEach { arr.put(it) }
        })
        put("headmasterName", headmasterName)
        put("dropoutCohort", dropoutCohort.toJsonObject())
        if (customFields.isNotEmpty()) {
            put("customFields", JSONArray().also { arr ->
                customFields.forEach { cf ->
                    arr.put(JSONObject().apply {
                        put("key", cf.key)
                        put("label", cf.label)
                    })
                }
            })
        }
        put("householdSerialStyle", householdSerialStyle.id)
        if (householdSerialPrefix.isNotBlank()) put("householdSerialPrefix", householdSerialPrefix)
        put("householdSerialOrder", householdSerialOrder.id)
        put("householdSerialStart", householdSerialStart.coerceIn(1, 99999))
        put("householdSerialUseEnglishDigits", householdSerialUseEnglishDigits)
        if (externalInstitutionCategories.isNotEmpty()) {
            put("externalInstitutionCategories", JSONObject().also { mapObj ->
                externalInstitutionCategories.forEach { (name, cat) ->
                    val clean = name.trim()
                    if (clean.isNotEmpty()) {
                        mapObj.put(clean, cat.id)
                    }
                }
            })
        }
    }

    companion object {
        val DEFAULT_ADMISSION_AGES = listOf(4, 5, 6)
        const val DEFAULT_MAX_SURVEY_AGE = 15

        fun defaultForYear(year: Int, settings: Settings? = null): SurveyYearConfig =
            SurveyYearConfig(
                surveyYear = year,
                ageCutoffDate = "01/01/${year}",
                ownSchoolName = settings?.school?.trim().orEmpty(),
                ownSchoolLevel = SurveyOwnSchoolLevel.PRIMARY_5,
                targetAdmissionAges = DEFAULT_ADMISSION_AGES,
                maxSurveyAge = DEFAULT_MAX_SURVEY_AGE,
                clusterName = "",
                upazilaName = DEFAULT_UPAZILA,
                districtName = DEFAULT_DISTRICT,
                catchmentVillages = emptyList(),
                headmasterName = settings?.teachers?.get(0).orEmpty()
            )

        fun fromJsonObject(obj: JSONObject?): SurveyYearConfig? {
            if (obj == null) return null
            val year = obj.optInt("surveyYear", 0)
            if (year !in 2010..2100) return null
            val vArr = obj.optJSONArray("catchmentVillages") ?: JSONArray()
            val villages = (0 until vArr.length()).mapNotNull { idx ->
                vArr.optString(idx).trim().takeIf { it.isNotEmpty() }
            }.distinct()
            val agesArr = obj.optJSONArray("targetAdmissionAges")
            val parsedAges = if (agesArr != null) {
                (0 until agesArr.length()).mapNotNull { idx ->
                    agesArr.optInt(idx, -1).takeIf { it in 1..18 }
                }.distinct().sorted()
            } else emptyList()
            val cfArr = obj.optJSONArray("customFields") ?: JSONArray()
            val customFields = (0 until cfArr.length()).mapNotNull { idx ->
                val cfObj = cfArr.optJSONObject(idx) ?: return@mapNotNull null
                val key = cfObj.optString("key").trim()
                val label = cfObj.optString("label").trim()
                if (key.isEmpty() || label.isEmpty()) null else CustomFieldDef(key = key, label = label)
            }.distinctBy { it.key }
            val extInstObj = obj.optJSONObject("externalInstitutionCategories")
            val extInstCategories = buildMap {
                if (extInstObj != null) {
                    val keys = extInstObj.keys()
                    while (keys.hasNext()) {
                        val instName = keys.next().trim()
                        val cat = SurveyExternalInstitutionCategory.fromId(extInstObj.optString(instName))
                        if (instName.isNotEmpty() && cat != null) {
                            put(instName, cat)
                        }
                    }
                }
            }
            return SurveyYearConfig(
                surveyYear = year,
                ageCutoffDate = obj.optString("ageCutoffDate", "01/01/${year}").trim().ifBlank { "01/01/${year}" },
                ownSchoolName = obj.optString("ownSchoolName").trim(),
                ownSchoolLevel = SurveyOwnSchoolLevel.fromId(obj.optString("ownSchoolLevel")),
                emisCode = obj.optString("emisCode").trim(),
                targetAdmissionAges = parsedAges.ifEmpty { DEFAULT_ADMISSION_AGES },
                maxSurveyAge = obj.optInt("maxSurveyAge", DEFAULT_MAX_SURVEY_AGE).coerceIn(8, 25),
                clusterName = obj.optString("clusterName").trim(),
                upazilaName = obj.optString("upazilaName", DEFAULT_UPAZILA).trim().ifBlank { DEFAULT_UPAZILA },
                districtName = obj.optString("districtName", DEFAULT_DISTRICT).trim().ifBlank { DEFAULT_DISTRICT },
                catchmentVillages = villages,
                headmasterName = obj.optString("headmasterName").trim(),
                dropoutCohort = SurveyDropoutCohortOverride.fromJsonObject(obj.optJSONObject("dropoutCohort")),
                customFields = customFields,
                householdSerialStyle = SurveyHouseholdSerialStyle.fromId(obj.optString("householdSerialStyle")),
                householdSerialPrefix = obj.optString("householdSerialPrefix").trim(),
                householdSerialOrder = SurveyHouseholdSerialOrder.fromId(obj.optString("householdSerialOrder")),
                householdSerialStart = obj.optInt("householdSerialStart", 1).coerceIn(1, 99999),
                householdSerialUseEnglishDigits = obj.optBoolean("householdSerialUseEnglishDigits", false),
                externalInstitutionCategories = extInstCategories
            )
        }
    }
}

data class SurveyFormerStudent(
    val id: String,
    val name: String,
    val nameEn: String = "",
    val fatherName: String = "",
    val fatherEn: String = "",
    val motherName: String = "",
    val motherEn: String = "",
    val dob: String = "",
    val birthRegNo: String = "",
    val gender: SurveyGender = SurveyGender.UNKNOWN,
    val specialNeeds: SurveySpecialNeedsType = SurveySpecialNeedsType.NONE,
    val religion: String = "ইসলাম",
    val village: String = "",
    val post: String = "",
    val union: String = "",
    val upazila: String = "",
    val district: String = "",
    val birthPlace: String = "",
    val mobile: String = "",
    val addressNote: String = "",
    val exitYear: String = "",
    val lastClassLabel: String = "৫ম",
    val lastRollNo: String = "",
    val currentStatusNote: String = "",
    val linkedStudentId: String = "",
    val sourceChildId: String = "",
    val sourceHouseholdId: String = "",
    val sourceEducationStatusId: String = "",
    val sourceInstitutionName: String = "",
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val sessionLabel: String get() = exitYear

    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        if (nameEn.isNotBlank()) put("nameEn", nameEn)
        put("fatherName", fatherName)
        if (fatherEn.isNotBlank()) put("fatherEn", fatherEn)
        put("motherName", motherName)
        if (motherEn.isNotBlank()) put("motherEn", motherEn)
        put("dob", dob)
        put("birthRegNo", birthRegNo)
        put("gender", gender.id)
        if (specialNeeds != SurveySpecialNeedsType.NONE) put("specialNeeds", specialNeeds.id)
        put("religion", religion)
        put("village", village)
        if (post.isNotBlank()) put("post", post)
        if (union.isNotBlank()) put("union", union)
        if (upazila.isNotBlank()) put("upazila", upazila)
        if (district.isNotBlank()) put("district", district)
        if (birthPlace.isNotBlank()) put("birthPlace", birthPlace)
        put("mobile", mobile)
        if (addressNote.isNotBlank()) put("addressNote", addressNote)
        put("exitYear", exitYear)
        put("lastClassLabel", lastClassLabel)
        if (lastRollNo.isNotBlank()) put("lastRollNo", lastRollNo)
        if (currentStatusNote.isNotBlank()) put("currentStatusNote", currentStatusNote)
        if (linkedStudentId.isNotBlank()) put("linkedStudentId", linkedStudentId)
        if (sourceChildId.isNotBlank()) put("sourceChildId", sourceChildId)
        if (sourceHouseholdId.isNotBlank()) put("sourceHouseholdId", sourceHouseholdId)
        if (sourceEducationStatusId.isNotBlank()) put("sourceEducationStatusId", sourceEducationStatusId)
        if (sourceInstitutionName.isNotBlank()) put("sourceInstitutionName", sourceInstitutionName)
        put("updatedAtMs", updatedAtMs)
    }

    companion object {
        fun fromJsonObject(obj: JSONObject?): SurveyFormerStudent? {
            if (obj == null) return null
            val id = obj.optString("id").trim()
            val name = obj.optString("name").trim().ifBlank { obj.optString("nameEn").trim() }
            if (id.isEmpty() || name.isEmpty()) return null
            val resolvedLastClass = if (obj.has("lastClassLabel")) {
                obj.optString("lastClassLabel").trim()
            } else {
                "৫ম"
            }
            val resolvedSession = obj.optString("exitYear").trim()
                .ifBlank { obj.optString("session").trim() }
            return SurveyFormerStudent(
                id = id,
                name = name,
                nameEn = obj.optString("nameEn").trim(),
                fatherName = obj.optString("fatherName").trim(),
                fatherEn = obj.optString("fatherEn").trim(),
                motherName = obj.optString("motherName").trim(),
                motherEn = obj.optString("motherEn").trim(),
                dob = obj.optString("dob").trim(),
                birthRegNo = obj.optString("birthRegNo").trim(),
                gender = SurveyGender.fromIdOrLabel(obj.optString("gender")),
                specialNeeds = SurveySpecialNeedsType.fromIdOrLabel(obj.optString("specialNeeds")),
                religion = obj.optString("religion", "ইসলাম").trim().ifBlank { "ইসলাম" },
                village = obj.optString("village").trim(),
                post = obj.optString("post").trim(),
                union = obj.optString("union").trim(),
                upazila = obj.optString("upazila").trim(),
                district = obj.optString("district").trim(),
                birthPlace = obj.optString("birthPlace").trim(),
                mobile = obj.optString("mobile").trim(),
                addressNote = obj.optString("addressNote").trim(),
                exitYear = resolvedSession,
                lastClassLabel = resolvedLastClass,
                lastRollNo = obj.optString("lastRollNo").trim(),
                currentStatusNote = obj.optString("currentStatusNote").trim(),
                linkedStudentId = obj.optString("linkedStudentId").trim(),
                sourceChildId = obj.optString("sourceChildId").trim(),
                sourceHouseholdId = obj.optString("sourceHouseholdId").trim(),
                sourceEducationStatusId = obj.optString("sourceEducationStatusId").trim(),
                sourceInstitutionName = obj.optString("sourceInstitutionName").trim(),
                updatedAtMs = obj.optLong("updatedAtMs", 0L).coerceAtLeast(0L)
            )
        }
    }
}

data class ChildSurveyDatabase(
    val activeYear: Int = 2026,
    val households: List<SurveyHousehold> = emptyList(),
    val children: List<SurveyChildRecord> = emptyList(),
    val snapshots: List<SurveyYearSnapshot> = emptyList(),
    val yearConfigs: Map<Int, SurveyYearConfig> = emptyMap(),
    val formerStudents: List<SurveyFormerStudent> = emptyList(),
    val updatedAtMs: Long = 0L
) {
    fun configForYear(year: Int, settings: Settings? = null): SurveyYearConfig =
        yearConfigs[year] ?: SurveyYearConfig.defaultForYear(year, settings)

    fun availableYears(): List<Int> {
        val yrs = buildSet {
            add(activeYear)
            snapshots.forEach { add(it.surveyYear) }
            yearConfigs.keys.forEach { add(it) }
        }
        return yrs.sortedDescending()
    }

    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("schemaVersion", 1)
        put("activeYear", activeYear)
        put("updatedAtMs", updatedAtMs)
        put("households", JSONArray().also { arr ->
            households.forEach { arr.put(it.toJsonObject()) }
        })
        put("children", JSONArray().also { arr ->
            children.forEach { arr.put(it.toJsonObject()) }
        })
        put("snapshots", JSONArray().also { arr ->
            snapshots.forEach { arr.put(it.toJsonObject()) }
        })
        put("yearConfigs", JSONObject().also { cfgObj ->
            yearConfigs.toSortedMap().forEach { (yr, cfg) ->
                cfgObj.put(yr.toString(), cfg.toJsonObject())
            }
        })
        if (formerStudents.isNotEmpty()) {
            put("formerStudents", JSONArray().also { arr ->
                formerStudents.forEach { arr.put(it.toJsonObject()) }
            })
        }
    }

    companion object {
        fun fromJsonObject(obj: JSONObject?): ChildSurveyDatabase {
            if (obj == null) return ChildSurveyDatabase()
            val activeYr = obj.optInt("activeYear", 2026).coerceIn(2010, 2100)
            val hhArr = obj.optJSONArray("households") ?: JSONArray()
            val households = (0 until hhArr.length()).mapNotNull { idx ->
                SurveyHousehold.fromJsonObject(hhArr.optJSONObject(idx))
            }.distinctBy { it.id }

            val chArr = obj.optJSONArray("children") ?: JSONArray()
            val children = (0 until chArr.length()).mapNotNull { idx ->
                SurveyChildRecord.fromJsonObject(chArr.optJSONObject(idx))
            }.distinctBy { it.id }

            val snArr = obj.optJSONArray("snapshots") ?: JSONArray()
            val snapshots = (0 until snArr.length()).mapNotNull { idx ->
                SurveyYearSnapshot.fromJsonObject(snArr.optJSONObject(idx))
            }.distinctBy { "${it.surveyYear}_${it.childId}" }

            val cfgObj = obj.optJSONObject("yearConfigs")
            val configs = linkedMapOf<Int, SurveyYearConfig>()
            cfgObj?.keys()?.forEach { k ->
                val yr = k.toIntOrNull()
                val parsed = SurveyYearConfig.fromJsonObject(cfgObj.optJSONObject(k))
                if (yr != null && parsed != null) {
                    configs[yr] = parsed
                }
            }

            val frmArr = obj.optJSONArray("formerStudents") ?: JSONArray()
            val formerStudents = (0 until frmArr.length()).mapNotNull { idx ->
                SurveyFormerStudent.fromJsonObject(frmArr.optJSONObject(idx))
            }.distinctBy { it.id }

            return ChildSurveyDatabase(
                activeYear = activeYr,
                households = households,
                children = children,
                snapshots = snapshots,
                yearConfigs = configs,
                formerStudents = formerStudents,
                updatedAtMs = obj.optLong("updatedAtMs", 0L).coerceAtLeast(0L)
            )
        }
    }
}
