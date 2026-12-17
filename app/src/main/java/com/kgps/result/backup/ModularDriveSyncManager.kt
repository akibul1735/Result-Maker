package com.kgps.result.backup

import android.content.Context
import com.kgps.result.AcademicYearSession
import com.kgps.result.AdmitCardLocalStore
import com.kgps.result.AttendanceLocalStore
import com.kgps.result.BlankSheetLocalStore
import com.kgps.result.BlankSheetQrMeta
import com.kgps.result.ChildSurveyLocalStore
import com.kgps.result.CustomClassDef
import com.kgps.result.CustomFieldDef
import com.kgps.result.CustomFormLocalStore
import com.kgps.result.DEFAULT_DISTRICT
import com.kgps.result.DEFAULT_FISCAL_YEAR_START_MONTH
import com.kgps.result.DEFAULT_SETTINGS
import com.kgps.result.DEFAULT_UPAZILA
import com.kgps.result.DashboardToolUsageStore
import com.kgps.result.LocalDataChangeBus
import com.kgps.result.MonthlyReturnLocalStore
import com.kgps.result.MonthlyReturnReport
import com.kgps.result.Repo
import com.kgps.result.ReportBackupPrefs
import com.kgps.result.ResultEvaluationRules
import com.kgps.result.SeatPlanLocalStore
import com.kgps.result.Settings
import com.kgps.result.SignatureHubStore
import com.kgps.result.Student
import com.kgps.result.TestimonialLocalStore
import com.kgps.result.activeClassIds
import com.kgps.result.cloud.SheetTemplateCache
import com.kgps.result.cloud.SheetTemplateJson
import com.kgps.result.decodePdfFontPair
import com.kgps.result.defaultShortClassLabel
import com.kgps.result.fiscalYearKey
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.UUID

data class ModularChunkPayload(
    val fileName: String,
    val kind: String,
    val jsonContent: String,
    val hash: String,
    val updatedAtMs: Long,
    val sizeBytes: Int
)

data class ModularManifestEntry(
    val fileName: String,
    val kind: String,
    val hash: String,
    val updatedAtMs: Long,
    val sizeBytes: Int
)

data class ModularSyncManifest(
    val schemaVersion: Int = 1,
    val schoolCode: String = "SCHOOL",
    val schoolName: String = "",
    val schoolYear: String = "",
    val studentCount: Int = 0,
    val fiscalYearStartMonth: Int = DEFAULT_FISCAL_YEAR_START_MONTH,
    val updatedAtMs: Long = 0L,
    val chunks: Map<String, ModularManifestEntry> = emptyMap()
)

data class RemoteDriveBackupDiscovery(
    val hasModularSync: Boolean,
    val hasFullBackup: Boolean,
    val schoolName: String,
    val schoolYear: String,
    val studentCount: Int,
    val chunkCount: Int,
    val remoteUpdatedAtMs: Long,
    val latestFullBackupFile: DriveBackupFile?
) {
    val hasAnyBackup: Boolean get() = hasModularSync || hasFullBackup
}

data class RestoredSchoolSnapshot(
    val students: List<Student>,
    val settings: Settings,
    val reportPrefs: ReportBackupPrefs?,
    val sheetTemplates: List<BlankSheetQrMeta>,
    val sourceLabel: String,
    val currentAcademicYear: String = "",
    val academicSessions: List<AcademicYearSession> = emptyList()
)

data class ModularSyncOutcome(
    val uploadedFiles: List<String>,
    val totalChunksTracked: Int
)

/**
 * গুগল ড্রাইভের `Result Maker Backups/sync_chunks/` ফোল্ডারে মডুলার ও ইনক্রিমেন্টাল সিঙ্ক:
 * - শুধুমাত্র যে অংশ বদলাবে (যেমন এক শ্রেণির একটি প্রান্তিকের নম্বর বা একটি টুলের সেটিংস), কেবল সেই ফাইল আপলোড হবে।
 * - ডিভাইস পরিবর্তন হলে রিমোট ম্যানিফেস্ট মার্জ করা হয় যাতে পুরোনো ডিভাইসের কোনো ডেটা/অর্থবছর/শ্রেণি মুছে না যায়।
 */
object ModularDriveSyncManager {

    const val MANIFEST_FILE = "manifest.json"
    const val CHUNK_SCHOOL_PROFILE = "school_profile.json"
    const val CHUNK_ACADEMIC_SESSIONS = "academic_sessions.json"
    const val CHUNK_RETURN_META = "return_meta.json"
    const val CHUNK_TOOL_ADMIT = "tool_admit_card.json"
    const val CHUNK_TOOL_SEAT = "tool_seat_plan.json"
    const val CHUNK_TOOL_TESTIMONIAL = "tool_testimonial.json"
    const val CHUNK_TOOL_BLANK = "tool_blank_sheet.json"
    const val CHUNK_TOOL_CUSTOM_FORMS = "tool_custom_forms.json"
    const val CHUNK_TOOL_CHILD_SURVEY = "tool_child_survey.json"
    const val CHUNK_TOOL_ATTENDANCE = "tool_attendance.json"
    const val CHUNK_TOOL_PREFS = "tool_prefs.json"
    const val CHUNK_ASSET_SIGNATURE = "asset_signature.json"
    const val CHUNK_ASSET_CUSTOM_LOGOS = "asset_custom_logos.json"
    const val CHUNK_ASSET_SIGNATURES_HUB = "asset_signatures_hub.json"

    private const val PREFS_HASHES_PREFIX = "rm_modular_sync_hashes_"

    fun studentsChunkName(cls: Int): String = "students_c$cls.json"
    fun marksChunkName(cls: Int, term: Int): String = "marks_c${cls}_t${term}.json"
    fun returnFiscalYearChunkName(fyKey: String): String = "return_fy_${fyKey}.json"

    internal fun extractTermFromMarkKey(key: String): Int {
        val parts = key.split('_')
        val t = parts.getOrNull(1)?.toIntOrNull()
        return if (t != null && t in 1..3) t else 1
    }

    internal fun extractTermFromXKey(key: String): Int? {
        if (key.startsWith("ABS_")) {
            val parts = key.split('_')
            val t = parts.getOrNull(2)?.toIntOrNull()
            return if (t != null && t in 1..3) t else null
        }
        val suffix = key.substringAfterLast('_', "")
        val t = suffix.toIntOrNull()
        return if (t != null && t in 1..3 && key.contains('_')) t else null
    }

    fun sha256(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun buildSchoolProfileJson(settings: Settings): String {
        return JSONObject().apply {
            put("schemaVersion", 1)
            put("school", settings.school)
            put("schoolAddress", settings.schoolAddress)
            put("year", settings.year)
            put("teachers", JSONObject().apply {
                settings.teachers.toSortedMap().forEach { (k, v) -> put(k.toString(), v) }
            })
            put("teacherMobiles", JSONObject().apply {
                settings.teacherMobiles.toSortedMap().forEach { (k, v) -> put(k.toString(), v) }
            })
            put("pdfFont", settings.pdfFont)
            put("pdfEnglishFont", settings.pdfEnglishFont)
            // Built-in logo identifier only; drawable stays bundled in APK
            put("dpeLogo", settings.dpeLogo)
            put("resultRules", settings.resultRules.toJsonObject())
            put("customFields", JSONArray().apply {
                settings.customFields.forEach { cf ->
                    put(JSONObject().apply {
                        put("key", cf.key)
                        put("label", cf.label)
                    })
                }
            })
            put("customClasses", JSONArray().apply {
                settings.customClasses.sortedBy { it.id }.forEach { cc ->
                    put(JSONObject().apply {
                        put("id", cc.id)
                        put("nameBn", cc.nameBn)
                        put("shortBn", cc.shortBn)
                        put("syllabusTier", cc.syllabusTier)
                    })
                }
            })
        }.toString()
    }

    fun parseSchoolProfileJson(raw: String): Settings {
        val o = JSONObject(raw)
        val rawLogo = o.optString("dpeLogo", "simple")
        val cfArr = o.optJSONArray("customFields")
        val customFields = if (cfArr != null) {
            (0 until cfArr.length()).mapNotNull { idx ->
                val obj = cfArr.optJSONObject(idx) ?: return@mapNotNull null
                val k = obj.optString("key")
                val l = obj.optString("label")
                if (k.isNotBlank() && l.isNotBlank()) CustomFieldDef(k, l) else null
            }
        } else emptyList()
        val ccArr = o.optJSONArray("customClasses")
        val customClasses = if (ccArr != null) {
            (0 until ccArr.length()).mapNotNull { idx ->
                val obj = ccArr.optJSONObject(idx) ?: return@mapNotNull null
                val id = obj.optInt("id", -1).takeIf { it in 6..20 } ?: return@mapNotNull null
                val nameBn = obj.optString("nameBn").trim().takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val shortBn = obj.optString("shortBn").trim().ifBlank { defaultShortClassLabel(nameBn, id) }
                val tier = obj.optInt("syllabusTier", 3).let { if (it <= 2) 1 else 3 }
                CustomClassDef(id, nameBn, shortBn, tier)
            }.distinctBy { it.id }.sortedBy { it.id }
        } else emptyList()
        val decodedFonts = decodePdfFontPair(
            rawPdfFont = o.optString("pdfFont"),
            explicitEnglishFont = o.optString("pdfEnglishFont").takeIf { it.isNotBlank() }
        )
        fun intMap(j: JSONObject?): Map<Int, String> =
            j?.keys()?.asSequence()?.mapNotNull { k -> k.toIntOrNull()?.let { it to j.optString(k) } }?.toMap() ?: emptyMap()

        return Settings(
            school = o.optString("school"),
            schoolAddress = o.optString("schoolAddress"),
            year = o.optString("year", "২০২৬").ifBlank { "২০২৬" },
            teachers = intMap(o.optJSONObject("teachers")),
            teacherMobiles = intMap(o.optJSONObject("teacherMobiles")),
            pdfFont = decodedFonts.bengaliFontId,
            pdfEnglishFont = decodedFonts.englishFontId,
            dpeLogo = if (rawLogo == "color") "color" else "simple",
            customFields = customFields,
            customClasses = customClasses,
            resultRules = ResultEvaluationRules.fromJsonObject(o.optJSONObject("resultRules"))
        )
    }

    fun buildStudentRosterChunks(
        students: List<Student>,
        settings: Settings
    ): List<ModularChunkPayload> {
        val nowMs = System.currentTimeMillis()
        val chunks = mutableListOf<ModularChunkPayload>()
        val classIds = (activeClassIds(settings) + students.map { it.cls }.filter { it in 0..20 })
            .distinct()
            .sorted()

        classIds.forEach { cls ->
            val clsStudents = students.filter { it.cls == cls }.sortedWith(compareBy({ it.roll }, { it.id }))
            if (clsStudents.isEmpty()) return@forEach

            // 1. Class student database (basic profile + non-term custom x fields)
            val rosterObj = JSONObject().apply {
                put("schemaVersion", 1)
                put("cls", cls)
                put("students", JSONArray().apply {
                    clsStudents.forEach { s ->
                        put(JSONObject().apply {
                            put("id", s.id)
                            put("cls", s.cls)
                            put("roll", s.roll)
                            put("name", s.name)
                            put("guardian", s.guardian)
                            put("village", s.village)
                            put("union", s.union)
                            put("post", s.post)
                            put("upazila", s.upazila.ifBlank { DEFAULT_UPAZILA })
                            put("district", s.district.ifBlank { DEFAULT_DISTRICT })
                            put("mobile", s.mobile)
                            put("religion", s.religion)
                            val nonTermX = JSONObject()
                            s.x.toSortedMap().forEach { (k, v) ->
                                if (extractTermFromXKey(k) == null) {
                                    nonTermX.put(k, v)
                                }
                            }
                            put("x", nonTermX)
                        })
                    }
                })
            }.toString()
            chunks += makeChunk(studentsChunkName(cls), "students", rosterObj, nowMs)

            // 2. Per-class + per-term marks & term-scoped x fields (t = 1..3)
            for (term in 1..3) {
                val perStudentMarks = JSONObject()
                clsStudents.forEach { s ->
                    val termM = JSONObject()
                    s.m.toSortedMap().forEach { (k, v) ->
                        if (v.isFinite() && extractTermFromMarkKey(k) == term) {
                            termM.put(k, v)
                        }
                    }
                    val termX = JSONObject()
                    s.x.toSortedMap().forEach { (k, v) ->
                        if (extractTermFromXKey(k) == term) {
                            termX.put(k, v)
                        }
                    }
                    if (termM.length() > 0 || termX.length() > 0) {
                        perStudentMarks.put(s.id, JSONObject().apply {
                            put("m", termM)
                            put("x", termX)
                        })
                    }
                }
                if (perStudentMarks.length() > 0) {
                    val marksObj = JSONObject().apply {
                        put("schemaVersion", 1)
                        put("cls", cls)
                        put("term", term)
                        put("students", perStudentMarks)
                    }.toString()
                    chunks += makeChunk(marksChunkName(cls, term), "marks", marksObj, nowMs)
                }
            }
        }
        return chunks
    }

    fun reassembleStudentsFromChunks(
        rosterJsonList: List<String>,
        marksJsonList: List<String>
    ): List<Student> {
        val baseById = linkedMapOf<String, Student>()
        val usedIds = mutableSetOf<String>()

        rosterJsonList.forEach { raw ->
            val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return@forEach
            val arr = obj.optJSONArray("students") ?: return@forEach
            for (i in 0 until arr.length()) {
                val j = arr.optJSONObject(i) ?: continue
                var idVal = j.optString("id").trim().ifBlank { UUID.randomUUID().toString() }
                if (!usedIds.add(idVal)) {
                    idVal = UUID.randomUUID().toString()
                    usedIds.add(idVal)
                }
                val xj = j.optJSONObject("x")
                val xMap = xj?.keys()?.asSequence()?.associateWith { xj.optString(it) } ?: emptyMap()
                baseById[idVal] = Student(
                    id = idVal,
                    cls = j.optInt("cls", obj.optInt("cls", 1)).coerceIn(0, 20),
                    roll = j.optInt("roll", i + 1).coerceIn(0, 9999),
                    name = j.optString("name"),
                    guardian = j.optString("guardian"),
                    village = j.optString("village"),
                    union = j.optString("union"),
                    post = j.optString("post"),
                    upazila = j.optString("upazila").ifBlank { DEFAULT_UPAZILA },
                    district = j.optString("district").ifBlank { DEFAULT_DISTRICT },
                    mobile = j.optString("mobile"),
                    religion = j.optString("religion", "ইসলাম").ifBlank { "ইসলাম" },
                    m = emptyMap(),
                    x = xMap
                )
            }
        }

        val marksByStudent = mutableMapOf<String, MutableMap<String, Double>>()
        val xByStudent = mutableMapOf<String, MutableMap<String, String>>()

        marksJsonList.forEach { raw ->
            val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return@forEach
            val stObj = obj.optJSONObject("students") ?: return@forEach
            val keys = stObj.keys()
            while (keys.hasNext()) {
                val sid = keys.next()
                val entry = stObj.optJSONObject(sid) ?: continue
                val mj = entry.optJSONObject("m")
                if (mj != null) {
                    val mTarget = marksByStudent.getOrPut(sid) { mutableMapOf() }
                    val mKeys = mj.keys()
                    while (mKeys.hasNext()) {
                        val mk = mKeys.next()
                        val d = mj.optDouble(mk, Double.NaN)
                        if (d.isFinite()) mTarget[mk] = d
                    }
                }
                val xj = entry.optJSONObject("x")
                if (xj != null) {
                    val xTarget = xByStudent.getOrPut(sid) { mutableMapOf() }
                    val xKeys = xj.keys()
                    while (xKeys.hasNext()) {
                        val xk = xKeys.next()
                        val v = xj.optString(xk)
                        if (v.isNotBlank()) xTarget[xk] = v
                    }
                }
            }
        }

        return baseById.values.map { s ->
            val mergedM = marksByStudent[s.id]?.toMap() ?: s.m
            val mergedX = s.x + (xByStudent[s.id] ?: emptyMap())
            s.copy(m = mergedM, x = mergedX)
        }.sortedWith(compareBy({ it.cls }, { it.roll }))
    }

    fun buildMonthlyReturnFiscalYearChunks(
        reports: List<MonthlyReturnReport>,
        fiscalStartMonth: Int,
        nowMs: Long = System.currentTimeMillis()
    ): List<ModularChunkPayload> {
        val grouped = reports.groupBy { r ->
            fiscalYearKey(r.year, r.month, fiscalStartMonth)
        }
        return grouped.toSortedMap().map { (fyKey, fyReports) ->
            val sorted = fyReports.sortedWith(compareBy<MonthlyReturnReport> { it.year }.thenBy { it.month })
            val json = JSONObject().apply {
                put("schemaVersion", 1)
                put("fiscalYearKey", fyKey)
                put("fiscalYearStartMonth", fiscalStartMonth)
                put("months", JSONArray().apply {
                    sorted.forEach { put(MonthlyReturnLocalStore.encodeReportJson(it)) }
                })
            }.toString()
            makeChunk(returnFiscalYearChunkName(fyKey), "return_fy", json, nowMs)
        }
    }

    fun parseMonthlyReturnFiscalYearChunk(raw: String): List<MonthlyReturnReport> {
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyList()
        val arr = obj.optJSONArray("months") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { idx ->
            val mObj = arr.optJSONObject(idx) ?: return@mapNotNull null
            runCatching { MonthlyReturnLocalStore.decodeReportJson(mObj.toString()) }.getOrNull()
        }
    }

    fun buildToolPrefsJson(
        ctx: Context,
        reportPrefs: ReportBackupPrefs = Repo.loadReportBackupPrefs(ctx),
        sheetTemplates: List<BlankSheetQrMeta> = SheetTemplateCache(ctx).getAll()
    ): String {
        val rpJson = Repo.reportBackupPrefsToJson(reportPrefs)
        return JSONObject().apply {
            put("schemaVersion", 1)
            put("reportPrefs", rpJson)
            put("appUiPrefs", Repo.exportAppUiPrefsJson(ctx))
            put("toolUsage", DashboardToolUsageStore.exportAllJson(ctx))
            put("sheetTemplates", JSONArray().apply {
                sheetTemplates.distinctBy { it.templateId.trim().uppercase() }.forEach { tmpl ->
                    put(SheetTemplateJson.serialize(tmpl))
                }
            })
        }.toString()
    }

    fun buildAcademicSessionsJson(
        currentAcademicYear: String,
        academicSessions: List<AcademicYearSession>
    ): String = JSONObject().apply {
        put("schemaVersion", 1)
        put("currentAcademicYear", currentAcademicYear.trim())
        put("sessions", JSONArray().apply {
            academicSessions.forEach { put(it.toJsonObject()) }
        })
    }.toString()

    fun parseAcademicSessionsJson(raw: String): Pair<String, List<AcademicYearSession>>? = runCatching {
        val obj = JSONObject(raw)
        val cur = obj.optString("currentAcademicYear", "").trim()
        val arr = obj.optJSONArray("sessions") ?: JSONArray()
        val sessions = (0 until arr.length()).mapNotNull { idx ->
            AcademicYearSession.fromJsonObject(arr.optJSONObject(idx))
        }
        cur to sessions
    }.getOrNull()

    fun buildAllLocalChunks(
        ctx: Context,
        students: List<Student>,
        settings: Settings,
        reportPrefs: ReportBackupPrefs = Repo.loadReportBackupPrefs(ctx),
        sheetTemplates: List<BlankSheetQrMeta> = SheetTemplateCache(ctx).getAll(),
        currentAcademicYear: String = settings.year,
        academicSessions: List<AcademicYearSession> = emptyList()
    ): List<ModularChunkPayload> {
        val nowMs = System.currentTimeMillis()
        val list = mutableListOf<ModularChunkPayload>()

        // 1. School profile (includes dpeLogo id, customFields, customClasses, resultRules)
        list += makeChunk(CHUNK_SCHOOL_PROFILE, "school_profile", buildSchoolProfileJson(settings), nowMs)
        if (academicSessions.size > 1 || academicSessions.any { it.archivedLeavers.isNotEmpty() }) {
            list += makeChunk(
                CHUNK_ACADEMIC_SESSIONS,
                "academic_sessions",
                buildAcademicSessionsJson(currentAcademicYear, academicSessions),
                nowMs
            )
        }

        // 2. Per-class students + per-class-per-term marks
        list += buildStudentRosterChunks(students, settings)

        // 3. Monthly return meta + per-fiscal-year annual chunks
        val fyStart = MonthlyReturnLocalStore.loadFiscalYearStartMonth(ctx)
        list += makeChunk(
            CHUNK_RETURN_META,
            "return_meta",
            MonthlyReturnLocalStore.exportMetaJson(ctx).toString(),
            nowMs
        )
        val reports = MonthlyReturnLocalStore.loadAllSavedReports(ctx)
        list += buildMonthlyReturnFiscalYearChunks(reports, fyStart, nowMs)

        // 4. Separate tool configs (NO binary images inside tool JSONs)
        list += makeChunk(
            CHUNK_TOOL_ADMIT,
            "tool_admit",
            AdmitCardLocalStore.exportAllJson(ctx, includeSignatureBase64 = false).toString(),
            nowMs
        )
        list += makeChunk(
            CHUNK_TOOL_SEAT,
            "tool_seat",
            SeatPlanLocalStore.exportAllJson(ctx).toString(),
            nowMs
        )
        list += makeChunk(
            CHUNK_TOOL_TESTIMONIAL,
            "tool_testimonial",
            TestimonialLocalStore.exportAllJson(ctx, includeAssetsBase64 = false).toString(),
            nowMs
        )
        list += makeChunk(
            CHUNK_TOOL_BLANK,
            "tool_blank",
            BlankSheetLocalStore.exportAllJson(ctx).toString(),
            nowMs
        )
        list += makeChunk(
            CHUNK_TOOL_CUSTOM_FORMS,
            "tool_custom_forms",
            CustomFormLocalStore.exportBackupJson(ctx).toString(),
            nowMs
        )
        list += makeChunk(
            CHUNK_TOOL_CHILD_SURVEY,
            "tool_child_survey",
            ChildSurveyLocalStore.exportBackupJson(ctx).toString(),
            nowMs
        )
        list += makeChunk(
            CHUNK_TOOL_ATTENDANCE,
            "tool_attendance",
            AttendanceLocalStore.exportBackupJson(ctx).toString(),
            nowMs
        )
        list += makeChunk(
            CHUNK_TOOL_PREFS,
            "tool_prefs",
            buildToolPrefsJson(ctx, reportPrefs, sheetTemplates),
            nowMs
        )

        // 5. Binary assets ONLY if user actually added custom signature, testimonial logos, or hub signatures
        AdmitCardLocalStore.exportSignatureAssetJson(ctx)?.let { sigObj ->
            list += makeChunk(CHUNK_ASSET_SIGNATURE, "asset_signature", sigObj.toString(), nowMs)
        }
        TestimonialLocalStore.exportCustomLogosAssetJson(ctx)?.let { logosObj ->
            list += makeChunk(CHUNK_ASSET_CUSTOM_LOGOS, "asset_custom_logos", logosObj.toString(), nowMs)
        }
        SignatureHubStore.exportModularAssetsJson(ctx)?.let { hubObj ->
            list += makeChunk(CHUNK_ASSET_SIGNATURES_HUB, "asset_signatures_hub", hubObj.toString(), nowMs)
        }

        return list
    }

    fun encodeManifest(manifest: ModularSyncManifest): String {
        val chunksObj = JSONObject()
        manifest.chunks.toSortedMap().forEach { (name, entry) ->
            chunksObj.put(name, JSONObject().apply {
                put("fileName", entry.fileName)
                put("kind", entry.kind)
                put("hash", entry.hash)
                put("updatedAtMs", entry.updatedAtMs)
                put("sizeBytes", entry.sizeBytes)
            })
        }
        return JSONObject().apply {
            put("schemaVersion", manifest.schemaVersion)
            put("schoolCode", manifest.schoolCode)
            put("schoolName", manifest.schoolName)
            put("schoolYear", manifest.schoolYear)
            put("studentCount", manifest.studentCount)
            put("fiscalYearStartMonth", manifest.fiscalYearStartMonth)
            put("updatedAtMs", manifest.updatedAtMs)
            put("chunks", chunksObj)
        }.toString()
    }

    fun decodeManifest(raw: String): ModularSyncManifest? = runCatching {
        val o = JSONObject(raw)
        val chunksObj = o.optJSONObject("chunks") ?: JSONObject()
        val entries = linkedMapOf<String, ModularManifestEntry>()
        val keys = chunksObj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val e = chunksObj.optJSONObject(k) ?: continue
            val fn = e.optString("fileName", k).ifBlank { k }
            entries[fn] = ModularManifestEntry(
                fileName = fn,
                kind = e.optString("kind"),
                hash = e.optString("hash"),
                updatedAtMs = e.optLong("updatedAtMs", 0L),
                sizeBytes = e.optInt("sizeBytes", 0)
            )
        }
        ModularSyncManifest(
            schemaVersion = o.optInt("schemaVersion", 1),
            schoolCode = o.optString("schoolCode", "SCHOOL"),
            schoolName = o.optString("schoolName"),
            schoolYear = o.optString("schoolYear"),
            studentCount = o.optInt("studentCount", 0),
            fiscalYearStartMonth = o.optInt("fiscalYearStartMonth", DEFAULT_FISCAL_YEAR_START_MONTH),
            updatedAtMs = o.optLong("updatedAtMs", 0L),
            chunks = entries
        )
    }.getOrNull()

    /**
     * Merges remote manifest entries with new local entries non-destructively so
     * data created on previous devices is never erased from manifest.json.
     */
    fun mergeManifestEntriesNonDestructively(
        remoteManifest: ModularSyncManifest?,
        localPayloads: List<ModularChunkPayload>,
        schoolCode: String,
        settings: Settings,
        studentCount: Int,
        fiscalStartMonth: Int,
        nowMs: Long = System.currentTimeMillis()
    ): ModularSyncManifest {
        val merged = linkedMapOf<String, ModularManifestEntry>()
        remoteManifest?.chunks?.forEach { (name, entry) ->
            merged[name] = entry
        }
        localPayloads.forEach { p ->
            val prev = merged[p.fileName]
            val keptUpdatedAt = if (prev != null && prev.hash == p.hash) prev.updatedAtMs else p.updatedAtMs
            merged[p.fileName] = ModularManifestEntry(
                fileName = p.fileName,
                kind = p.kind,
                hash = p.hash,
                updatedAtMs = keptUpdatedAt,
                sizeBytes = p.sizeBytes
            )
        }
        return ModularSyncManifest(
            schemaVersion = 1,
            schoolCode = schoolCode,
            schoolName = settings.school,
            schoolYear = settings.year,
            studentCount = studentCount,
            fiscalYearStartMonth = fiscalStartMonth,
            updatedAtMs = nowMs,
            chunks = merged
        )
    }

    fun hasLocalChunkChanges(
        ctx: Context,
        userId: String,
        students: List<Student>,
        settings: Settings,
        reportPrefs: ReportBackupPrefs = Repo.loadReportBackupPrefs(ctx),
        sheetTemplates: List<BlankSheetQrMeta> = SheetTemplateCache(ctx).getAll(),
        currentAcademicYear: String = settings.year,
        academicSessions: List<AcademicYearSession> = emptyList()
    ): Boolean {
        val localHashes = loadSyncedHashes(ctx, userId)
        if (localHashes[MANIFEST_FILE].isNullOrBlank()) return true
        val payloads = buildAllLocalChunks(
            ctx = ctx,
            students = students,
            settings = settings,
            reportPrefs = reportPrefs,
            sheetTemplates = sheetTemplates,
            currentAcademicYear = currentAcademicYear,
            academicSessions = academicSessions
        )
        if (payloads.isEmpty()) return false
        return payloads.any { localHashes[it.fileName] != it.hash }
    }

    suspend fun syncChangedChunks(
        ctx: Context,
        userId: String,
        accessToken: String,
        schoolCode: String,
        students: List<Student>,
        settings: Settings,
        reportPrefs: ReportBackupPrefs = Repo.loadReportBackupPrefs(ctx),
        sheetTemplates: List<BlankSheetQrMeta> = SheetTemplateCache(ctx).getAll(),
        forceAll: Boolean = false,
        currentAcademicYear: String = settings.year,
        academicSessions: List<AcademicYearSession> = emptyList()
    ): Result<ModularSyncOutcome> = runCatching {
        val payloads = buildAllLocalChunks(
            ctx = ctx,
            students = students,
            settings = settings,
            reportPrefs = reportPrefs,
            sheetTemplates = sheetTemplates,
            currentAcademicYear = currentAcademicYear,
            academicSessions = academicSessions
        )
        val localHashes = loadSyncedHashes(ctx, userId).toMutableMap()
        if (!forceAll &&
            !localHashes[MANIFEST_FILE].isNullOrBlank() &&
            payloads.isNotEmpty() &&
            payloads.all { localHashes[it.fileName] == it.hash }
        ) {
            return@runCatching ModularSyncOutcome(
                uploadedFiles = emptyList(),
                totalChunksTracked = payloads.size
            )
        }
        val chunksFolderId = GoogleDriveBackupClient.ensureSyncChunksFolder(accessToken).getOrThrow()
        val remoteManifestRaw = GoogleDriveBackupClient.downloadFileByNameInFolder(
            accessToken,
            chunksFolderId,
            MANIFEST_FILE
        ).getOrNull()
        val remoteManifest = remoteManifestRaw?.let(::decodeManifest)

        val toUpload = payloads.filter { p ->
            val remoteEntry = remoteManifest?.chunks?.get(p.fileName)
            forceAll ||
                localHashes[p.fileName] != p.hash ||
                remoteEntry == null ||
                remoteEntry.hash != p.hash
        }

        val uploadedNames = mutableListOf<String>()
        toUpload.forEach { chunk ->
            GoogleDriveBackupClient.uploadJsonToFolder(
                accessToken = accessToken,
                folderId = chunksFolderId,
                fileName = chunk.fileName,
                jsonContent = chunk.jsonContent
            ).getOrThrow()
            localHashes[chunk.fileName] = chunk.hash
            uploadedNames += chunk.fileName
        }

        val fyStart = MonthlyReturnLocalStore.loadFiscalYearStartMonth(ctx)
        val nextManifest = mergeManifestEntriesNonDestructively(
            remoteManifest = remoteManifest,
            localPayloads = payloads,
            schoolCode = schoolCode,
            settings = settings,
            studentCount = students.size,
            fiscalStartMonth = fyStart
        )
        val manifestJson = encodeManifest(nextManifest)
        val manifestHash = sha256(manifestJson)
        if (uploadedNames.isNotEmpty() || forceAll || localHashes[MANIFEST_FILE] != manifestHash || remoteManifest == null) {
            GoogleDriveBackupClient.uploadJsonToFolder(
                accessToken = accessToken,
                folderId = chunksFolderId,
                fileName = MANIFEST_FILE,
                jsonContent = manifestJson
            ).getOrThrow()
            localHashes[MANIFEST_FILE] = manifestHash
        }

        saveSyncedHashes(ctx, userId, localHashes)
        ModularSyncOutcome(
            uploadedFiles = uploadedNames,
            totalChunksTracked = nextManifest.chunks.size
        )
    }

    suspend fun discoverRemoteBackups(accessToken: String): Result<RemoteDriveBackupDiscovery> = runCatching {
        val syncFolderId = GoogleDriveBackupClient.findSyncChunksFolder(accessToken).getOrNull()
        var manifest: ModularSyncManifest? = null
        var chunkFileCount = 0
        if (syncFolderId != null) {
            val manifestRaw = GoogleDriveBackupClient.downloadFileByNameInFolder(
                accessToken,
                syncFolderId,
                MANIFEST_FILE
            ).getOrNull()
            manifest = manifestRaw?.let(::decodeManifest)
            if (manifest != null) {
                chunkFileCount = manifest.chunks.size
            } else {
                val files = GoogleDriveBackupClient.listFilesInFolder(accessToken, syncFolderId).getOrNull().orEmpty()
                chunkFileCount = files.count { it.name != MANIFEST_FILE }
            }
        }

        val fullBackups = GoogleDriveBackupClient.listBackupFiles(accessToken).getOrNull().orEmpty()
            .filter { it.name.endsWith(".json", ignoreCase = true) }
        val latestFull = fullBackups.firstOrNull()

        RemoteDriveBackupDiscovery(
            hasModularSync = manifest != null || chunkFileCount > 0,
            hasFullBackup = latestFull != null,
            schoolName = manifest?.schoolName.orEmpty(),
            schoolYear = manifest?.schoolYear.orEmpty(),
            studentCount = manifest?.studentCount ?: 0,
            chunkCount = chunkFileCount,
            remoteUpdatedAtMs = manifest?.updatedAtMs ?: 0L,
            latestFullBackupFile = latestFull
        )
    }

    suspend fun restoreAllFromDrive(
        ctx: Context,
        userId: String,
        accessToken: String
    ): Result<RestoredSchoolSnapshot> = runCatching {
        val syncFolderId = GoogleDriveBackupClient.findSyncChunksFolder(accessToken).getOrNull()
        val syncFiles = if (syncFolderId != null) {
            GoogleDriveBackupClient.listFilesInFolder(accessToken, syncFolderId, pageSize = 200).getOrNull().orEmpty()
        } else emptyList()

        val chunkFiles = syncFiles.filter { it.name != MANIFEST_FILE && it.name.endsWith(".json", ignoreCase = true) }
        if (syncFolderId != null && chunkFiles.isNotEmpty()) {
            val contentByName = linkedMapOf<String, String>()
            chunkFiles.forEach { file ->
                GoogleDriveBackupClient.downloadBackupJson(accessToken, file.id).onSuccess { raw ->
                    contentByName[file.name] = raw
                }
            }
            val manifestRaw = syncFiles.firstOrNull { it.name == MANIFEST_FILE }?.let { mf ->
                GoogleDriveBackupClient.downloadBackupJson(accessToken, mf.id).getOrNull()
            }
            val restored = applyModularChunksToLocal(ctx, userId, contentByName, manifestRaw)
            return@runCatching restored
        }

        // Fallback to top-level full JSON backup if modular sync chunks don't exist yet
        val fullBackups = GoogleDriveBackupClient.listBackupFiles(accessToken).getOrThrow()
            .filter { it.name.endsWith(".json", ignoreCase = true) }
        val targetFull = fullBackups.firstOrNull { it.name.contains("_full_", ignoreCase = true) }
            ?: fullBackups.firstOrNull()
            ?: throw IllegalStateException("Google Drive-এ কোনো রিস্টোরযোগ্য ব্যাকআপ পাওয়া যায়নি")

        val jsonText = GoogleDriveBackupClient.downloadBackupJson(accessToken, targetFull.id).getOrThrow()
        val bundle = Repo.fromBackupJson(jsonText)
        LocalDataChangeBus.runWithoutEmitting {
            Repo.restoreExtraBackupSections(ctx, bundle, replaceToolUsage = true)
            if (bundle.sheetTemplates.isNotEmpty()) {
                SheetTemplateCache(ctx).putAll(bundle.sheetTemplates)
            }
        }
        RestoredSchoolSnapshot(
            students = bundle.students,
            settings = bundle.settings,
            reportPrefs = bundle.reportPrefs,
            sheetTemplates = bundle.sheetTemplates,
            sourceLabel = "Google Drive পূর্ণ ব্যাকআপ (${targetFull.name})",
            currentAcademicYear = bundle.currentAcademicYear,
            academicSessions = bundle.academicSessions
        )
    }

    internal fun applyModularChunksToLocal(
        ctx: Context,
        userId: String,
        contentByName: Map<String, String>,
        manifestRaw: String? = null
    ): RestoredSchoolSnapshot {
        val settings = contentByName[CHUNK_SCHOOL_PROFILE]?.let { raw ->
            runCatching { parseSchoolProfileJson(raw) }.getOrNull()
        } ?: DEFAULT_SETTINGS
        val parsedSessionsPair = contentByName[CHUNK_ACADEMIC_SESSIONS]?.let(::parseAcademicSessionsJson)

        val rosterJsons = contentByName.entries
            .filter { it.key.startsWith("students_c") && it.key.endsWith(".json") }
            .sortedBy { it.key }
            .map { it.value }
        val marksJsons = contentByName.entries
            .filter { it.key.startsWith("marks_c") && it.key.endsWith(".json") }
            .sortedBy { it.key }
            .map { it.value }
        val students = reassembleStudentsFromChunks(rosterJsons, marksJsons)

        var restoredReportPrefs: ReportBackupPrefs? = null
        val restoredTemplates = mutableListOf<BlankSheetQrMeta>()

        LocalDataChangeBus.runWithoutEmitting {
            contentByName[CHUNK_RETURN_META]?.let { raw ->
                runCatching { MonthlyReturnLocalStore.importMetaFromRemote(ctx, JSONObject(raw), onlyIfNewer = false) }
            }
            val allReports = contentByName.entries
                .filter { it.key.startsWith("return_fy_") && it.key.endsWith(".json") }
                .sortedBy { it.key }
                .flatMap { parseMonthlyReturnFiscalYearChunk(it.value) }
            if (allReports.isNotEmpty()) {
                MonthlyReturnLocalStore.importMonthsFromRemote(
                    ctx = ctx,
                    reports = allReports,
                    clearExistingFirst = false,
                    onlyIfNewerOrMissing = false
                )
            }

            contentByName[CHUNK_TOOL_ADMIT]?.let { raw ->
                runCatching { AdmitCardLocalStore.importAllJson(ctx, JSONObject(raw), onlyIfNewer = false) }
            }
            contentByName[CHUNK_TOOL_SEAT]?.let { raw ->
                runCatching { SeatPlanLocalStore.importAllJson(ctx, JSONObject(raw), onlyIfNewer = false) }
            }
            contentByName[CHUNK_TOOL_TESTIMONIAL]?.let { raw ->
                runCatching { TestimonialLocalStore.importAllJson(ctx, JSONObject(raw), onlyIfNewer = false) }
            }
            contentByName[CHUNK_TOOL_BLANK]?.let { raw ->
                runCatching { BlankSheetLocalStore.importAllJson(ctx, JSONObject(raw), onlyIfNewer = false) }
            }
            contentByName[CHUNK_TOOL_CUSTOM_FORMS]?.let { raw ->
                runCatching { CustomFormLocalStore.restoreFromBackupJson(ctx, JSONObject(raw)) }
            }
            contentByName[CHUNK_TOOL_CHILD_SURVEY]?.let { raw ->
                runCatching { ChildSurveyLocalStore.restoreFromBackupJson(ctx, JSONObject(raw), onlyIfNewer = false) }
            }
            contentByName[CHUNK_TOOL_ATTENDANCE]?.let { raw ->
                runCatching { AttendanceLocalStore.restoreFromBackupJson(ctx, JSONObject(raw), onlyIfNewer = false) }
            }
            contentByName[CHUNK_TOOL_PREFS]?.let { raw ->
                runCatching {
                    val obj = JSONObject(raw)
                    obj.optJSONObject("reportPrefs")?.let { rpObj ->
                        restoredReportPrefs = Repo.importReportBackupPrefsJson(ctx, rpObj, onlyIfNewer = false)
                    }
                    obj.optJSONObject("appUiPrefs")?.let { uiObj ->
                        Repo.importAppUiPrefsJson(ctx, uiObj, onlyIfNewer = false)
                    }
                    obj.optJSONObject("toolUsage")?.let { usageObj ->
                        DashboardToolUsageStore.importAllJson(ctx, usageObj, replaceExisting = false)
                    }
                    obj.optJSONArray("sheetTemplates")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            val itemObj = arr.optJSONObject(i) ?: continue
                            SheetTemplateJson.parse("", itemObj)?.let(restoredTemplates::add)
                        }
                        if (restoredTemplates.isNotEmpty()) {
                            SheetTemplateCache(ctx).putAll(restoredTemplates)
                        }
                    }
                }
            }
            contentByName[CHUNK_ASSET_SIGNATURE]?.let { raw ->
                runCatching { AdmitCardLocalStore.importSignatureAssetJson(ctx, JSONObject(raw)) }
            }
            contentByName[CHUNK_ASSET_CUSTOM_LOGOS]?.let { raw ->
                runCatching { TestimonialLocalStore.importCustomLogosAssetJson(ctx, JSONObject(raw)) }
            }
            contentByName[CHUNK_ASSET_SIGNATURES_HUB]?.let { raw ->
                runCatching { SignatureHubStore.importHubJson(ctx, JSONObject(raw), onlyIfNewer = false) }
            }
        }

        val nextHashes = mutableMapOf<String, String>()
        contentByName.forEach { (name, raw) ->
            nextHashes[name] = sha256(raw)
        }
        if (!manifestRaw.isNullOrBlank()) {
            nextHashes[MANIFEST_FILE] = sha256(manifestRaw)
        }
        saveSyncedHashes(ctx, userId, nextHashes)

        return RestoredSchoolSnapshot(
            students = students,
            settings = settings,
            reportPrefs = restoredReportPrefs,
            sheetTemplates = restoredTemplates,
            sourceLabel = "Google Drive মডুলার সিঙ্ক (${contentByName.size}টি অংশ)",
            currentAcademicYear = parsedSessionsPair?.first.orEmpty().ifBlank { settings.year },
            academicSessions = parsedSessionsPair?.second.orEmpty()
        )
    }

    private fun loadSyncedHashes(ctx: Context, userId: String): Map<String, String> {
        val prefs = ctx.applicationContext.getSharedPreferences(PREFS_HASHES_PREFIX + userId, Context.MODE_PRIVATE)
        val raw = prefs.getString("hashes_json", null) ?: return emptyMap()
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyMap()
        val out = linkedMapOf<String, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            out[k] = obj.optString(k)
        }
        return out
    }

    private fun saveSyncedHashes(ctx: Context, userId: String, hashes: Map<String, String>) {
        val obj = JSONObject()
        hashes.forEach { (k, v) -> obj.put(k, v) }
        ctx.applicationContext.getSharedPreferences(PREFS_HASHES_PREFIX + userId, Context.MODE_PRIVATE)
            .edit()
            .putString("hashes_json", obj.toString())
            .apply()
    }

    private fun makeChunk(
        fileName: String,
        kind: String,
        jsonContent: String,
        nowMs: Long
    ): ModularChunkPayload {
        return ModularChunkPayload(
            fileName = fileName,
            kind = kind,
            jsonContent = jsonContent,
            hash = sha256(jsonContent),
            updatedAtMs = nowMs,
            sizeBytes = jsonContent.toByteArray(Charsets.UTF_8).size
        )
    }
}
