package com.kgps.result

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import kotlin.math.abs

enum class ChangeLogSource(val id: String, val labelBn: String) {
    MANUAL_EDIT("manual_edit", "ম্যানুয়াল এডিট"),
    SCAN_PREVIEW("scan_preview", "স্ক্যান প্রিভিউ"),
    AI_IMPORT("ai_import", "AI স্ক্যান ইমপোর্ট"),
    CSV_PREVIEW("csv_preview", "স্মার্ট CSV প্রিভিউ"),
    CSV_IMPORT("csv_import", "স্মার্ট CSV ইমপোর্ট"),
    BATCH_EDIT("batch_edit", "ব্যাচ এডিট"),
    UNDO("undo", "আনডু"),
    LOG_RESTORE("log_restore", "রিস্টোর"),
    LOG_EDIT("log_edit", "লগ এডিট"),
    DATA_CHANGE("data_change", "ডেটা পরিবর্তন");

    companion object {
        fun fromId(raw: String): ChangeLogSource =
            entries.firstOrNull { it.id == raw } ?: DATA_CHANGE
    }
}

data class ActivityChangeLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val schoolId: String,
    val timestampMs: Long,
    val source: ChangeLogSource,
    val studentId: String,
    val cls: Int,
    val roll: Int,
    val studentName: String,
    val fieldType: String,   // standard | mark | text | absent | student_added | student_removed
    val fieldKey: String,
    val fieldLabelBn: String,
    val oldValue: String,
    val newValue: String,
    val restoredAtMs: Long? = null,
    val isPreviewOnly: Boolean = false,
    val deletedStudentJson: String? = null
)

object ActivityChangeLogStore {
    private const val MAX_ENTRIES_PER_SCHOOL = 600
    private const val PREVIEW_COALESCE_WINDOW_MS = 8_000L
    private const val FILE_PREFIX = "change_history_"
    private val fileLock = Any()

    private fun safeSchoolFile(context: Context, schoolId: String): File {
        val clean = schoolId.trim().replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "default" }
        return File(context.applicationContext.filesDir, "$FILE_PREFIX$clean.json")
    }

    fun load(context: Context, schoolId: String): List<ActivityChangeLogEntry> {
        if (schoolId.isBlank()) return emptyList()
        return synchronized(fileLock) {
            val file = safeSchoolFile(context, schoolId)
            if (!file.exists()) return emptyList()
            runCatching { decodeEntriesJson(file.readText(Charsets.UTF_8)) }.getOrDefault(emptyList())
        }
    }

    private fun writeLocked(context: Context, schoolId: String, entries: List<ActivityChangeLogEntry>) {
        val trimmed = entries.sortedByDescending { it.timestampMs }.take(MAX_ENTRIES_PER_SCHOOL)
        val file = safeSchoolFile(context, schoolId)
        val tmp = File(file.parentFile, "${file.name}.tmp")
        runCatching {
            tmp.writeText(encodeEntriesJson(trimmed), Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
                tmp.delete()
            }
        }
    }

    fun append(
        context: Context,
        schoolId: String,
        newEntries: List<ActivityChangeLogEntry>
    ): List<ActivityChangeLogEntry> {
        if (schoolId.isBlank() || newEntries.isEmpty()) return load(context, schoolId)
        return synchronized(fileLock) {
            val existing = load(context, schoolId)
            val merged = (newEntries + existing)
                .sortedByDescending { it.timestampMs }
                .take(MAX_ENTRIES_PER_SCHOOL)
            writeLocked(context, schoolId, merged)
            merged
        }
    }

    fun appendPreviewCoalesced(
        context: Context,
        schoolId: String,
        entry: ActivityChangeLogEntry
    ): List<ActivityChangeLogEntry> {
        if (schoolId.isBlank()) return emptyList()
        if (entry.oldValue.trim() == entry.newValue.trim()) return load(context, schoolId)
        return synchronized(fileLock) {
            val current = load(context, schoolId).toMutableList()
            val matchIdx = current.indexOfFirst { existing ->
                existing.isPreviewOnly &&
                    existing.source == entry.source &&
                    existing.cls == entry.cls &&
                    existing.roll == entry.roll &&
                    existing.fieldKey == entry.fieldKey &&
                    abs(entry.timestampMs - existing.timestampMs) <= PREVIEW_COALESCE_WINDOW_MS
            }
            if (matchIdx >= 0) {
                val prior = current[matchIdx]
                if (prior.oldValue.trim() == entry.newValue.trim()) {
                    current.removeAt(matchIdx)
                } else {
                    current[matchIdx] = prior.copy(
                        timestampMs = entry.timestampMs,
                        studentName = entry.studentName.ifBlank { prior.studentName },
                        studentId = entry.studentId.ifBlank { prior.studentId },
                        newValue = entry.newValue
                    )
                }
            } else {
                current.add(0, entry)
            }
            val finalList = current.sortedByDescending { it.timestampMs }.take(MAX_ENTRIES_PER_SCHOOL)
            writeLocked(context, schoolId, finalList)
            finalList
        }
    }

    fun markRestoredAndAppend(
        context: Context,
        schoolId: String,
        restoredEntryId: String,
        followUpEntries: List<ActivityChangeLogEntry>,
        restoredAtMs: Long = System.currentTimeMillis()
    ): List<ActivityChangeLogEntry> {
        if (schoolId.isBlank()) return emptyList()
        return synchronized(fileLock) {
            val updated = load(context, schoolId).map { item ->
                if (item.id == restoredEntryId) item.copy(restoredAtMs = restoredAtMs) else item
            }
            val merged = (followUpEntries + updated)
                .sortedByDescending { it.timestampMs }
                .take(MAX_ENTRIES_PER_SCHOOL)
            writeLocked(context, schoolId, merged)
            merged
        }
    }

    fun friendlyFieldLabelBn(
        fieldType: String,
        fieldKey: String,
        settings: Settings = Settings()
    ): String {
        return when (fieldType) {
            "student_added" -> "নতুন শিক্ষার্থী যোগ"
            "student_removed" -> "শিক্ষার্থী মুছে ফেলা"
            "standard" -> when (fieldKey) {
                "name" -> "নাম"
                "roll" -> "রোল"
                "cls" -> "শ্রেণি"
                "guardian" -> "অভিভাবকের নাম"
                "village" -> "গ্রাম"
                "union" -> "ইউনিয়ন"
                "post" -> "ডাকঘর"
                "upazila" -> "উপজেলা"
                "district" -> "জেলা"
                "mobile" -> "মোবাইল"
                "religion" -> "ধর্ম"
                else -> fieldKey
            }
            "absent" -> {
                val parts = fieldKey.split('_')
                if (parts.size == 4 && parts[0] == "ABS") {
                    "${Repo.friendlyCsvPreviewLabelBn("mark", "${parts[1]}_${parts[2]}_${parts[3]}")} (অনুপস্থিতি)"
                } else {
                    "অনুপস্থিতি ($fieldKey)"
                }
            }
            "mark" -> Repo.friendlyCsvPreviewLabelBn("mark", fieldKey)
            else -> {
                settings.customFields.firstOrNull { it.key == fieldKey }?.label?.takeIf { it.isNotBlank() }
                    ?: Repo.friendlyCsvPreviewLabelBn("text", fieldKey)
            }
        }
    }

    fun formatMarkForLog(value: Double?): String =
        if (value == null) "" else bn(fmtExactEn(value))

    fun formatAbsentForLog(raw: String?): String {
        val clean = raw?.trim().orEmpty()
        return if (clean == "1" || clean.equals("true", ignoreCase = true) || isAbsentToken(clean)) {
            "A"
        } else {
            ""
        }
    }

    fun diffStudents(
        schoolId: String,
        prevList: List<Student>,
        nextList: List<Student>,
        source: ChangeLogSource,
        settings: Settings = Settings(),
        timestampMs: Long = System.currentTimeMillis()
    ): List<ActivityChangeLogEntry> {
        if (schoolId.isBlank()) return emptyList()
        val prevById = prevList.associateBy { it.id }
        val nextById = nextList.associateBy { it.id }
        val out = mutableListOf<ActivityChangeLogEntry>()

        nextList.forEach { next ->
            val prev = prevById[next.id]
            val displayName = next.name.ifBlank { prev?.name.orEmpty() }
            if (prev == null) {
                val markCount = next.m.size
                val summary = buildString {
                    append(displayName.ifBlank { "নামহীন" })
                    if (markCount > 0) append(" (${bn(markCount.toString())}টি নম্বর)")
                }
                out.add(
                    ActivityChangeLogEntry(
                        schoolId = schoolId,
                        timestampMs = timestampMs,
                        source = source,
                        studentId = next.id,
                        cls = next.cls,
                        roll = next.roll,
                        studentName = displayName,
                        fieldType = "student_added",
                        fieldKey = "student",
                        fieldLabelBn = "নতুন শিক্ষার্থী যোগ",
                        oldValue = "",
                        newValue = summary
                    )
                )
            } else {
                diffSingleStudent(
                    schoolId = schoolId,
                    prev = prev,
                    next = next,
                    source = source,
                    settings = settings,
                    timestampMs = timestampMs,
                    out = out
                )
            }
        }

        prevList.forEach { prev ->
            if (!nextById.containsKey(prev.id)) {
                out.add(
                    ActivityChangeLogEntry(
                        schoolId = schoolId,
                        timestampMs = timestampMs,
                        source = source,
                        studentId = prev.id,
                        cls = prev.cls,
                        roll = prev.roll,
                        studentName = prev.name,
                        fieldType = "student_removed",
                        fieldKey = "student",
                        fieldLabelBn = "শিক্ষার্থী মুছে ফেলা",
                        oldValue = prev.name.ifBlank { "রোল ${bn(prev.roll.toString())}" },
                        newValue = "",
                        deletedStudentJson = encodeStudentJson(prev)
                    )
                )
            }
        }

        return out
    }

    private fun diffSingleStudent(
        schoolId: String,
        prev: Student,
        next: Student,
        source: ChangeLogSource,
        settings: Settings,
        timestampMs: Long,
        out: MutableList<ActivityChangeLogEntry>
    ) {
        val displayName = next.name.ifBlank { prev.name }
        fun record(fieldType: String, key: String, oldVal: String, newVal: String) {
            if (oldVal == newVal) return
            out.add(
                ActivityChangeLogEntry(
                    schoolId = schoolId,
                    timestampMs = timestampMs,
                    source = source,
                    studentId = next.id,
                    cls = next.cls,
                    roll = next.roll,
                    studentName = displayName,
                    fieldType = fieldType,
                    fieldKey = key,
                    fieldLabelBn = friendlyFieldLabelBn(fieldType, key, settings),
                    oldValue = oldVal,
                    newValue = newVal
                )
            )
        }

        if (prev.cls != next.cls) {
            record("standard", "cls", classNameBn(prev.cls, settings), classNameBn(next.cls, settings))
        }
        if (prev.roll != next.roll) {
            record("standard", "roll", if (prev.roll > 0) bn(prev.roll.toString()) else "", if (next.roll > 0) bn(next.roll.toString()) else "")
        }
        record("standard", "name", prev.name, next.name)
        record("standard", "guardian", prev.guardian, next.guardian)
        record("standard", "village", prev.village, next.village)
        record("standard", "union", prev.union, next.union)
        record("standard", "post", prev.post, next.post)
        record("standard", "upazila", prev.upazila, next.upazila)
        record("standard", "district", prev.district, next.district)
        record("standard", "mobile", prev.mobile, next.mobile)
        record("standard", "religion", prev.religion, next.religion)

        val allMarkKeys = (prev.m.keys + next.m.keys).sorted()
        allMarkKeys.forEach { k ->
            val oldNum = prev.m[k]
            val newNum = next.m[k]
            val changed = when {
                oldNum == null && newNum == null -> false
                oldNum == null || newNum == null -> true
                else -> abs(oldNum - newNum) > 0.0001
            }
            if (changed) {
                record("mark", k, formatMarkForLog(oldNum), formatMarkForLog(newNum))
            }
        }

        val allXKeys = (prev.x.keys + next.x.keys).sorted()
        allXKeys.forEach { k ->
            if (isSystemAuditXKey(k)) return@forEach
            if (isAbsentXKey(k)) {
                record("absent", k, formatAbsentForLog(prev.x[k]), formatAbsentForLog(next.x[k]))
            } else {
                val oldV = prev.x[k]?.trim().orEmpty()
                val newV = next.x[k]?.trim().orEmpty()
                record("text", k, oldV, newV)
            }
        }
    }

    fun applyFieldChangeToStudent(
        student: Student,
        entry: ActivityChangeLogEntry,
        targetRawValue: String,
        settings: Settings = Settings()
    ): Result<Student> {
        val trimmed = targetRawValue.trim()
        return when (entry.fieldType) {
            "standard" -> when (entry.fieldKey) {
                "name" -> Result.success(student.copy(name = trimmed))
                "roll" -> {
                    val rollInt = if (trimmed.isEmpty()) 0 else fromBn(trimmed).toIntOrNull()
                        ?: return Result.failure(IllegalArgumentException("সঠিক রোল নম্বর লিখুন"))
                    if (rollInt < 0) return Result.failure(IllegalArgumentException("রোল নম্বর ঋণাত্মক হতে পারবে না"))
                    Result.success(student.copy(roll = rollInt))
                }
                "cls" -> {
                    val parsedCls = Repo.parseClassNum(trimmed, settings.customClasses)
                        ?: fromBn(trimmed).toIntOrNull()
                        ?: return Result.failure(IllegalArgumentException("সঠিক শ্রেণি লিখুন"))
                    Result.success(student.copy(cls = parsedCls))
                }
                "guardian" -> Result.success(student.copy(guardian = trimmed))
                "village" -> Result.success(student.copy(village = trimmed))
                "union" -> Result.success(student.copy(union = trimmed))
                "post" -> Result.success(student.copy(post = trimmed))
                "upazila" -> Result.success(student.copy(upazila = trimmed))
                "district" -> Result.success(student.copy(district = trimmed))
                "mobile" -> Result.success(student.copy(mobile = trimmed))
                "religion" -> Result.success(student.copy(religion = trimmed.ifBlank { student.religion }))
                else -> Result.failure(IllegalArgumentException("এই ফিল্ডটি সরাসরি পরিবর্তন করা যাবে না"))
            }

            "mark" -> {
                val nextM = student.m.toMutableMap()
                val nextX = student.x.toMutableMap()
                val parts = entry.fieldKey.split('_')
                val subKey = parts.getOrNull(0)
                val term = parts.getOrNull(1)?.toIntOrNull()
                val comp = parts.getOrNull(2)
                val linkedAbsKey = if (subKey != null && term != null && comp != null) {
                    absKey(subKey, term, if (comp == "WR") "WR" else "CONT")
                } else {
                    null
                }
                when {
                    trimmed.isEmpty() || Repo.isBlankOrDashPlaceholder(trimmed) -> {
                        nextM.remove(entry.fieldKey)
                        linkedAbsKey?.let { nextX.remove(it) }
                        Result.success(student.copy(m = nextM, x = nextX))
                    }
                    isAbsentToken(trimmed) -> {
                        nextM.remove(entry.fieldKey)
                        linkedAbsKey?.let { nextX[it] = "1" }
                        Result.success(student.copy(m = nextM, x = nextX))
                    }
                    else -> {
                        val num = parseMarkNumberOrNull(trimmed)
                            ?: return Result.failure(IllegalArgumentException("অপরিচিত মান \"$trimmed\" — সংখ্যা, A/Ab বা ফাঁকা লিখুন"))
                        if (num < 0.0) {
                            return Result.failure(IllegalArgumentException("নম্বর ঋণাত্মক হতে পারবে না"))
                        }
                        nextM[entry.fieldKey] = roundMark(num, settings.resultRules.markDecimalPrecision)
                        linkedAbsKey?.let { nextX.remove(it) }
                        Result.success(student.copy(m = nextM, x = nextX))
                    }
                }
            }

            "absent" -> {
                val nextX = student.x.toMutableMap()
                val setAbsent = trimmed == "1" || trimmed.equals("true", ignoreCase = true) || isAbsentToken(trimmed)
                if (setAbsent) nextX[entry.fieldKey] = "1" else nextX.remove(entry.fieldKey)
                Result.success(student.copy(x = nextX))
            }

            "text" -> {
                val nextX = student.x.toMutableMap()
                if (trimmed.isEmpty() || Repo.isBlankOrDashPlaceholder(trimmed)) {
                    nextX.remove(entry.fieldKey)
                } else {
                    nextX[entry.fieldKey] = trimmed
                }
                Result.success(student.copy(x = nextX))
            }

            else -> Result.failure(IllegalArgumentException("এই পরিবর্তনটি সরাসরি সম্পাদনা করা যাবে না"))
        }
    }

    fun encodeStudentJson(s: Student): String = JSONObject().apply {
        put("id", s.id)
        put("cls", s.cls)
        put("roll", s.roll)
        put("name", s.name)
        put("guardian", s.guardian)
        put("village", s.village)
        put("union", s.union)
        put("post", s.post)
        put("upazila", s.upazila)
        put("district", s.district)
        put("mobile", s.mobile)
        put("religion", s.religion)
        put("m", JSONObject().apply { s.m.forEach { (k, v) -> put(k, v) } })
        put("x", JSONObject().apply { s.x.forEach { (k, v) -> put(k, v) } })
    }.toString()

    fun decodeStudentJson(raw: String): Student? = runCatching {
        val o = JSONObject(raw)
        val mObj = o.optJSONObject("m")
        val mMap = linkedMapOf<String, Double>()
        if (mObj != null) {
            val keys = mObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = mObj.optDouble(k, Double.NaN)
                if (!v.isNaN()) mMap[k] = v
            }
        }
        val xObj = o.optJSONObject("x")
        val xMap = linkedMapOf<String, String>()
        if (xObj != null) {
            val keys = xObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                xMap[k] = xObj.optString(k, "")
            }
        }
        Student(
            id = o.getString("id"),
            cls = o.optInt("cls", 1),
            roll = o.optInt("roll", 0),
            name = o.optString("name", ""),
            guardian = o.optString("guardian", ""),
            village = o.optString("village", ""),
            union = o.optString("union", ""),
            post = o.optString("post", ""),
            upazila = o.optString("upazila", DEFAULT_UPAZILA),
            district = o.optString("district", DEFAULT_DISTRICT),
            mobile = o.optString("mobile", ""),
            religion = o.optString("religion", "ইসলাম"),
            m = mMap,
            x = xMap
        )
    }.getOrNull()

    fun encodeEntriesJson(entries: List<ActivityChangeLogEntry>): String {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("schoolId", e.schoolId)
                    put("timestampMs", e.timestampMs)
                    put("source", e.source.id)
                    put("studentId", e.studentId)
                    put("cls", e.cls)
                    put("roll", e.roll)
                    put("studentName", e.studentName)
                    put("fieldType", e.fieldType)
                    put("fieldKey", e.fieldKey)
                    put("fieldLabelBn", e.fieldLabelBn)
                    put("oldValue", e.oldValue)
                    put("newValue", e.newValue)
                    if (e.restoredAtMs != null) put("restoredAtMs", e.restoredAtMs)
                    if (e.isPreviewOnly) put("isPreviewOnly", true)
                    if (!e.deletedStudentJson.isNullOrEmpty()) put("deletedStudentJson", e.deletedStudentJson)
                }
            )
        }
        return arr.toString()
    }

    fun decodeEntriesJson(raw: String): List<ActivityChangeLogEntry> {
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        val out = ArrayList<ActivityChangeLogEntry>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id", "").trim()
            if (id.isEmpty()) continue
            val schoolId = o.optString("schoolId", "")
            out.add(
                ActivityChangeLogEntry(
                    id = id,
                    schoolId = schoolId,
                    timestampMs = o.optLong("timestampMs", 0L),
                    source = ChangeLogSource.fromId(o.optString("source", "")),
                    studentId = o.optString("studentId", ""),
                    cls = o.optInt("cls", 0),
                    roll = o.optInt("roll", 0),
                    studentName = o.optString("studentName", ""),
                    fieldType = o.optString("fieldType", "text"),
                    fieldKey = o.optString("fieldKey", ""),
                    fieldLabelBn = o.optString("fieldLabelBn", ""),
                    oldValue = o.optString("oldValue", ""),
                    newValue = o.optString("newValue", ""),
                    restoredAtMs = if (o.has("restoredAtMs") && !o.isNull("restoredAtMs")) o.optLong("restoredAtMs") else null,
                    isPreviewOnly = o.optBoolean("isPreviewOnly", false),
                    deletedStudentJson = o.optString("deletedStudentJson", "").takeIf { it.isNotEmpty() }
                )
            )
        }
        return out
    }
}
