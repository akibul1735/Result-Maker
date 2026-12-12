package com.kgps.result

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar

data class SavedMonthlyReturnSummary(
    val year: Int,
    val month: Int,
    val monthKey: String,
    val schoolName: String,
    val teacherCount: Int,
    val totalStudents: Int,
    val updatedAtMs: Long
)

object MonthlyReturnLocalStore {
    private const val DIR_NAME = "monthly_returns"
    private const val PREFS_NAME = "monthly_return_prefs_v1"
    private const val KEY_ACTIVE_YEAR = "active_year"
    private const val KEY_ACTIVE_MONTH = "active_month"
    private const val KEY_SAMPLE_PREFILL_APPLIED = "sample_prefill_applied_v1"
    private const val KEY_SAMPLE_PREFILL_APPLIED_V2 = "sample_prefill_applied_v2"
    private const val KEY_SAMPLE_PREFILL_CLEARED = "sample_prefill_cleared_v1"
    private const val KEY_META_UPDATED_AT_MS = "meta_updated_at_ms"
    private const val KEY_FISCAL_YEAR_START_MONTH = "fiscal_year_start_month"
    private const val KEY_RESTORE_SHAHNAZ_V1 = "restore_shahnaz_parvin_v1"

    private fun dir(ctx: Context): File =
        File(ctx.applicationContext.filesDir, DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    private fun monthFile(ctx: Context, year: Int, month: Int): File =
        File(dir(ctx), "return_${returnMonthKey(year, month)}.json")

    fun loadActiveYearMonth(ctx: Context): Pair<Int, Int> {
        val prefs = ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val cal = Calendar.getInstance()
        val defY = cal.get(Calendar.YEAR)
        val defM = cal.get(Calendar.MONTH) + 1
        val y = prefs.getInt(KEY_ACTIVE_YEAR, defY).coerceIn(2020, 2050)
        val m = prefs.getInt(KEY_ACTIVE_MONTH, defM).coerceIn(1, 12)
        return y to m
    }

    fun saveActiveYearMonth(ctx: Context, year: Int, month: Int) {
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_ACTIVE_YEAR, year.coerceIn(2020, 2050))
            .putInt(KEY_ACTIVE_MONTH, month.coerceIn(1, 12))
            .putLong(KEY_META_UPDATED_AT_MS, System.currentTimeMillis())
            .apply()
        LocalDataChangeBus.emitAreaChanged(LocalDataArea.MONTHLY_RETURN)
    }

    internal fun restoreShahnazIntoReportIfMissing(
        existing: MonthlyReturnReport,
        nowMs: Long = System.currentTimeMillis()
    ): MonthlyReturnReport? {
        val shahnazTemplate = samplePrefilledMonthlyReturn(2026, 5).teachers.first()
        val hasShahnaz = existing.teachers.any { t ->
            t.id == shahnazTemplate.id || normalizeTeacherKeyName(t) == "শাহনাজ পারভীন"
        }
        val shouldRestoreIntoReport = !hasShahnaz && (
            !isSubstantivelyEmptyDraft(existing) ||
                existing.meta.schoolName.contains("কটুরাকান্দি")
            )
        if (!shouldRestoreIntoReport) return null
        return existing.copy(
            teachers = listOf(shahnazTemplate) + existing.teachers,
            updatedAtMs = nowMs
        )
    }

    fun restoreShahnazParvinIfNeeded(ctx: Context): Int {
        val appCtx = ctx.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_RESTORE_SHAHNAZ_V1, false)) return 0
        if (prefs.getBoolean(KEY_SAMPLE_PREFILL_CLEARED, false)) {
            prefs.edit().putBoolean(KEY_RESTORE_SHAHNAZ_V1, true).apply()
            return 0
        }
        val files = dir(appCtx).listFiles { _, name ->
            name.startsWith("return_") && name.endsWith(".json")
        } ?: run {
            prefs.edit().putBoolean(KEY_RESTORE_SHAHNAZ_V1, true).apply()
            return 0
        }
        val nowMs = System.currentTimeMillis()
        var restoredCount = 0
        files.forEach { file ->
            val existing = runCatching { decodeReportJson(file.readText(Charsets.UTF_8)) }.getOrNull()
                ?: return@forEach
            val restoredReport = restoreShahnazIntoReportIfMissing(existing, nowMs)
            if (restoredReport != null) {
                saveMonthInternal(appCtx, restoredReport, emitSignal = false)
                restoredCount++
            }
        }
        prefs.edit().putBoolean(KEY_RESTORE_SHAHNAZ_V1, true).apply()
        if (restoredCount > 0) {
            LocalDataChangeBus.emitAreaChanged(LocalDataArea.MONTHLY_RETURN)
        }
        return restoredCount
    }

    fun loadAllSavedReports(ctx: Context): List<MonthlyReturnReport> {
        restoreShahnazParvinIfNeeded(ctx)
        val files = dir(ctx).listFiles { _, name ->
            name.startsWith("return_") && name.endsWith(".json")
        } ?: return emptyList()
        return files.mapNotNull { file ->
            runCatching { decodeReportJson(file.readText(Charsets.UTF_8)) }.getOrNull()
        }.sortedWith(compareBy<MonthlyReturnReport> { it.year }.thenBy { it.month })
    }

    fun loadFiscalYearStartMonth(ctx: Context): Int {
        val prefs = ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return normalizeFiscalYearStartMonth(
            prefs.getInt(KEY_FISCAL_YEAR_START_MONTH, DEFAULT_FISCAL_YEAR_START_MONTH)
        )
    }

    fun saveFiscalYearStartMonth(ctx: Context, startMonth: Int) {
        val valid = normalizeFiscalYearStartMonth(startMonth)
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_FISCAL_YEAR_START_MONTH, valid)
            .putLong(KEY_META_UPDATED_AT_MS, System.currentTimeMillis())
            .apply()
        LocalDataChangeBus.emitAreaChanged(LocalDataArea.MONTHLY_RETURN)
    }

    fun exportMetaJson(ctx: Context): JSONObject {
        val prefs = ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val (y, m) = loadActiveYearMonth(ctx)
        return JSONObject().apply {
            put("activeYear", y)
            put("activeMonth", m)
            put("fiscalYearStartMonth", loadFiscalYearStartMonth(ctx))
            put("samplePrefillAppliedV2", prefs.getBoolean(KEY_SAMPLE_PREFILL_APPLIED_V2, false))
            put("samplePrefillCleared", prefs.getBoolean(KEY_SAMPLE_PREFILL_CLEARED, false))
            put("updatedAtMs", prefs.getLong(KEY_META_UPDATED_AT_MS, 0L))
        }
    }

    fun isSamplePrefillCleared(ctx: Context): Boolean =
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_SAMPLE_PREFILL_CLEARED, false)

    fun importMetaFromRemote(
        ctx: Context,
        obj: JSONObject,
        onlyIfNewer: Boolean = false
    ) {
        val prefs = ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val localUpdated = prefs.getLong(KEY_META_UPDATED_AT_MS, 0L)
        val remoteUpdated = obj.optLong("updatedAtMs", 0L)
        if (onlyIfNewer && localUpdated > 0L && remoteUpdated in 1L until localUpdated) return

        val remoteCleared = obj.optBoolean("samplePrefillCleared", false)
        val remoteApplied = obj.optBoolean("samplePrefillAppliedV2", false)
        val cal = Calendar.getInstance()
        val y = obj.optInt("activeYear", cal.get(Calendar.YEAR)).coerceIn(2020, 2050)
        val m = obj.optInt("activeMonth", cal.get(Calendar.MONTH) + 1).coerceIn(1, 12)
        val fyStart = normalizeFiscalYearStartMonth(
            obj.optInt("fiscalYearStartMonth", loadFiscalYearStartMonth(ctx))
        )
        LocalDataChangeBus.runWithoutEmitting {
            prefs.edit()
                .putInt(KEY_ACTIVE_YEAR, y)
                .putInt(KEY_ACTIVE_MONTH, m)
                .putInt(KEY_FISCAL_YEAR_START_MONTH, fyStart)
                .putBoolean(KEY_SAMPLE_PREFILL_APPLIED, remoteApplied)
                .putBoolean(KEY_SAMPLE_PREFILL_APPLIED_V2, remoteApplied)
                .putBoolean(KEY_SAMPLE_PREFILL_CLEARED, remoteCleared)
                .putLong(KEY_META_UPDATED_AT_MS, if (remoteUpdated > 0L) remoteUpdated else System.currentTimeMillis())
                .apply()
            if (remoteCleared) {
                dir(ctx).listFiles { _, name ->
                    name.startsWith("return_") && name.endsWith(".json")
                }?.forEach { file ->
                    val existing = runCatching { decodeReportJson(file.readText(Charsets.UTF_8)) }.getOrNull()
                    if (existing != null && existing.updatedAtMs < remoteUpdated) {
                        file.delete()
                    }
                }
            }
        }
    }

    fun importMonthsFromRemote(
        ctx: Context,
        reports: List<MonthlyReturnReport>,
        clearExistingFirst: Boolean = false,
        onlyIfNewerOrMissing: Boolean = true
    ): Int {
        var applied = 0
        LocalDataChangeBus.runWithoutEmitting {
            if (clearExistingFirst) {
                dir(ctx).listFiles { _, name ->
                    name.startsWith("return_") && name.endsWith(".json")
                }?.forEach { it.delete() }
            }
            reports.forEach { remote ->
                val local = loadOrNull(ctx, remote.year, remote.month)
                val shouldWrite = !onlyIfNewerOrMissing ||
                    local == null ||
                    (remote.updatedAtMs > 0L && remote.updatedAtMs >= local.updatedAtMs)
                if (shouldWrite) {
                    saveMonthInternal(ctx, remote, emitSignal = false)
                    applied++
                }
            }
        }
        return applied
    }

    fun exportBackupJson(ctx: Context): JSONObject {
        val meta = exportMetaJson(ctx)
        val months = loadAllSavedReports(ctx)
        return JSONObject().apply {
            put("activeYear", meta.optInt("activeYear"))
            put("activeMonth", meta.optInt("activeMonth"))
            put("fiscalYearStartMonth", meta.optInt("fiscalYearStartMonth", DEFAULT_FISCAL_YEAR_START_MONTH))
            put("samplePrefillAppliedV2", meta.optBoolean("samplePrefillAppliedV2", false))
            put("samplePrefillCleared", meta.optBoolean("samplePrefillCleared", false))
            put("metaUpdatedAtMs", meta.optLong("updatedAtMs", 0L))
            put(
                "months",
                JSONArray().apply {
                    months.forEach { put(encodeReportJson(it)) }
                }
            )
        }
    }

    fun restoreFromBackupJson(ctx: Context, obj: JSONObject?) {
        if (obj == null) return
        val metaObj = JSONObject().apply {
            if (obj.has("activeYear")) put("activeYear", obj.optInt("activeYear"))
            if (obj.has("activeMonth")) put("activeMonth", obj.optInt("activeMonth"))
            if (obj.has("fiscalYearStartMonth")) put("fiscalYearStartMonth", obj.optInt("fiscalYearStartMonth"))
            put("samplePrefillAppliedV2", obj.optBoolean("samplePrefillAppliedV2", true))
            put("samplePrefillCleared", obj.optBoolean("samplePrefillCleared", false))
            put("updatedAtMs", obj.optLong("metaUpdatedAtMs", System.currentTimeMillis()))
        }
        val monthsArr = obj.optJSONArray("months") ?: JSONArray()
        val parsed = (0 until monthsArr.length()).mapNotNull { idx ->
            val mObj = monthsArr.optJSONObject(idx) ?: return@mapNotNull null
            runCatching { decodeReportJson(mObj.toString()) }.getOrNull()
        }
        LocalDataChangeBus.runWithoutEmitting {
            dir(ctx).listFiles { _, name ->
                name.startsWith("return_") && name.endsWith(".json")
            }?.forEach { it.delete() }
            importMetaFromRemote(ctx, metaObj, onlyIfNewer = false)
            importMonthsFromRemote(
                ctx = ctx,
                reports = parsed,
                clearExistingFirst = false,
                onlyIfNewerOrMissing = false
            )
        }
    }

    fun listSavedMonths(ctx: Context): List<SavedMonthlyReturnSummary> {
        restoreShahnazParvinIfNeeded(ctx)
        val files = dir(ctx).listFiles { _, name ->
            name.startsWith("return_") && name.endsWith(".json")
        } ?: return emptyList()
        return files.mapNotNull { file ->
            runCatching {
                val r = decodeReportJson(file.readText(Charsets.UTF_8))
                SavedMonthlyReturnSummary(
                    year = r.year,
                    month = r.month,
                    monthKey = r.monthKey,
                    schoolName = r.meta.schoolName,
                    teacherCount = r.teachers.size,
                    totalStudents = r.studentRows.sumOf { it.totalStudents },
                    updatedAtMs = r.updatedAtMs
                )
            }.getOrNull()
        }.sortedWith(compareByDescending<SavedMonthlyReturnSummary> { it.year }.thenByDescending { it.month })
    }

    fun hasSavedMonth(ctx: Context, year: Int, month: Int): Boolean =
        monthFile(ctx, year, month).exists()

    fun loadOrNull(ctx: Context, year: Int, month: Int): MonthlyReturnReport? {
        val f = monthFile(ctx, year, month)
        if (!f.exists()) return null
        return runCatching { decodeReportJson(f.readText(Charsets.UTF_8)) }.getOrNull()
    }

    @JvmOverloads
    fun loadSameYearEarlierMonths(
        ctx: Context,
        year: Int,
        month: Int,
        fiscalStartMonth: Int = loadFiscalYearStartMonth(ctx)
    ): List<MonthlyReturnReport> {
        val startM = normalizeFiscalYearStartMonth(fiscalStartMonth)
        return loadAllSavedReports(ctx).filter { r ->
            isMonthEarlierInSameFiscalYear(r.year, r.month, year, month, startM)
        }
    }

    internal fun isSubstantivelyEmptyDraft(r: MonthlyReturnReport): Boolean {
        val hasStudents = r.studentRows.any {
            it.totalStudents > 0 || it.monthlyPresentBoysSum > 0 || it.monthlyPresentGirlsSum > 0 ||
                it.manualAvgBoys > 0 || it.manualAvgGirls > 0
        }
        val hasSurvey = r.surveyRows.any { it.surveyedBoys > 0 || it.surveyedGirls > 0 }
        val hasReading = r.readingRows.any { it.studentCount > 0 }
        val hasExam = r.lastExamRows.any { it.admittedTotal > 0 || it.appearedTotal > 0 }
        val hasBaseline = r.baselineRows.any { it.admittedCount > 0 }
        val hasDropout = (r.dropoutSummary.enrolled5YearsAgoBoys + r.dropoutSummary.enrolled5YearsAgoGirls) > 0
        return r.teachers.isEmpty() && !hasStudents && !hasSurvey && !hasReading && !hasExam && !hasBaseline && !hasDropout
    }

    /**
     * নির্দিষ্ট মাস লোড করে; প্রথমবার ব্যবহারে (বা কেবল ফাঁকা/অসম্পূর্ণ ড্রাফট থাকলে)
     * নমুনা তথ্য স্বয়ংক্রিয়ভাবে প্রিফিল করে (সম্পাদনাযোগ্য),
     * নাহলে পূর্ববর্তী সংরক্ষিত মাস থেকে স্থায়ী তথ্য কপি করে অথবা ফাঁকা রিটার্ন তৈরি করে।
     */
    fun loadOrInitializeMonth(
        ctx: Context,
        year: Int,
        month: Int,
        fallbackSettings: Settings
    ): MonthlyReturnReport {
        restoreShahnazParvinIfNeeded(ctx)
        val prefs = ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val prefillAppliedV2 = prefs.getBoolean(KEY_SAMPLE_PREFILL_APPLIED_V2, false)
        val prefillCleared = prefs.getBoolean(KEY_SAMPLE_PREFILL_CLEARED, false)
        val existing = loadOrNull(ctx, year, month)

        if (!prefillAppliedV2 && !prefillCleared) {
            val isEmptyDraft = existing == null || isSubstantivelyEmptyDraft(existing)
            if (isEmptyDraft) {
                val baseSample = samplePrefilledMonthlyReturn(year, month)
                val seeded = if (existing != null) {
                    baseSample.copy(
                        meta = baseSample.meta.copy(
                            scheduleCode = existing.meta.scheduleCode.ifBlank { baseSample.meta.scheduleCode },
                            defaultInTime = existing.meta.defaultInTime.ifBlank { baseSample.meta.defaultInTime },
                            defaultOutTime = existing.meta.defaultOutTime.ifBlank { baseSample.meta.defaultOutTime },
                            minTeacherSlots = existing.meta.minTeacherSlots.coerceIn(1, 20),
                            trimEmptyTeacherSlots = existing.meta.trimEmptyTeacherSlots,
                            showEnglishMonthInAttendanceCorner = existing.meta.showEnglishMonthInAttendanceCorner,
                            bnFontId = existing.meta.bnFontId.ifBlank { baseSample.meta.bnFontId },
                            enFontId = existing.meta.enFontId.ifBlank { baseSample.meta.enFontId },
                            fontSizes = existing.meta.fontSizes
                        )
                    )
                } else {
                    baseSample
                }

                // পূর্বের অসম্পূর্ণ ফাঁকা ড্রাফট ফাইলগুলো পরিষ্কার করি যেন মাস বদলালে ফাঁকা ফাইল ফিরে না আসে
                val activeName = monthFile(ctx, year, month).name
                dir(ctx).listFiles { _, name ->
                    name.startsWith("return_") && name.endsWith(".json") && name != activeName
                }?.forEach { otherFile ->
                    val other = runCatching { decodeReportJson(otherFile.readText(Charsets.UTF_8)) }.getOrNull()
                    if (other != null && isSubstantivelyEmptyDraft(other)) {
                        otherFile.delete()
                    }
                }

                saveMonth(ctx, seeded)
                prefs.edit()
                    .putBoolean(KEY_SAMPLE_PREFILL_APPLIED, true)
                    .putBoolean(KEY_SAMPLE_PREFILL_APPLIED_V2, true)
                    .apply()
                return seeded
            }
            prefs.edit()
                .putBoolean(KEY_SAMPLE_PREFILL_APPLIED, true)
                .putBoolean(KEY_SAMPLE_PREFILL_APPLIED_V2, true)
                .apply()
        }

        if (existing != null) return existing

        val prevYm = MonthlyReturnPlanner.previousMonthYear(year, month)
        val nextYm = MonthlyReturnPlanner.nextMonthYear(year, month)
        val prevSaved = loadOrNull(ctx, prevYm.first, prevYm.second)
        val nextSaved = loadOrNull(ctx, nextYm.first, nextYm.second)
        val saved = listSavedMonths(ctx)
        val templateSource = prevSaved ?: saved.firstOrNull()?.let { loadOrNull(ctx, it.year, it.month) }
        val baseFresh = if (templateSource != null) {
            createMonthFromExisting(
                targetYear = year,
                targetMonth = month,
                source = templateSource,
                keepMonthlyCounts = true
            )
        } else if (prefillCleared) {
            blankMonthlyReturnReport(year, month)
        } else {
            MonthlyReturnReport(
                year = year,
                month = month,
                meta = MonthlyReturnSchoolMeta(
                    schoolName = fallbackSettings.school,
                    bnFontId = "sutonny_mj",
                    enFontId = "arimo"
                )
            )
        }
        val fresh = listOfNotNull(prevSaved, nextSaved).fold(baseFresh) { acc, neighbor ->
            mergeAdjacentNeighborIntoTargetMonth(target = acc, neighbor = neighbor)
        }
        saveMonth(ctx, fresh)
        return fresh
    }

    /**
     * ৩-ধাপ নিরাপত্তার মাধ্যমে সংরক্ষিত সকল মাস ও সক্রিয় মাসের রিটার্ন সম্পূর্ণ ফাঁকা করে।
     */
    fun resetAllReturnData(
        ctx: Context,
        activeYear: Int,
        activeMonth: Int
    ): MonthlyReturnReport {
        val d = dir(ctx)
        d.listFiles()?.forEach { file ->
            if (file.isFile && (file.name.startsWith("return_"))) {
                file.delete()
            }
        }
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SAMPLE_PREFILL_APPLIED, true)
            .putBoolean(KEY_SAMPLE_PREFILL_APPLIED_V2, true)
            .putBoolean(KEY_SAMPLE_PREFILL_CLEARED, true)
            .putInt(KEY_ACTIVE_YEAR, activeYear.coerceIn(2020, 2050))
            .putInt(KEY_ACTIVE_MONTH, activeMonth.coerceIn(1, 12))
            .putLong(KEY_META_UPDATED_AT_MS, System.currentTimeMillis())
            .apply()

        val blank = blankMonthlyReturnReport(activeYear, activeMonth)
        saveMonthInternal(ctx, blank, emitSignal = false)
        LocalDataChangeBus.emitMonthlyReturnResetAll()
        return blank
    }

    fun isIsoInYearMonth(
        dateIso: String,
        year: Int,
        month: Int,
        dayRange: IntRange? = null
    ): Boolean {
        val prefix = "%04d-%02d-".format(year, month)
        if (!dateIso.startsWith(prefix)) return false
        if (dayRange == null) return true
        val day = dateIso.removePrefix(prefix).toIntOrNull() ?: return false
        return day in dayRange
    }

    private fun isIsoInMonthOrNextCycle(
        dateIso: String,
        targetYear: Int,
        targetMonth: Int
    ): Boolean {
        val (nextY, nextM) = MonthlyReturnPlanner.nextMonthYear(targetYear, targetMonth)
        return isIsoInYearMonth(dateIso, targetYear, targetMonth, dayRange = null) ||
            isIsoInYearMonth(dateIso, nextY, nextM, dayRange = 1..10)
    }

    private fun normalizeTeacherKeyName(t: MonthlyReturnTeacher): String =
        t.splitLinesNameAndMobile().first.trim().lowercase().replace(Regex("\\s+"), " ")

    private fun findMatchingTeacher(
        target: MonthlyReturnTeacher,
        candidates: List<MonthlyReturnTeacher>
    ): MonthlyReturnTeacher? {
        candidates.firstOrNull { it.id == target.id }?.let { return it }
        val targetName = normalizeTeacherKeyName(target)
        if (targetName.isEmpty()) return null
        return candidates.firstOrNull { normalizeTeacherKeyName(it) == targetName }
    }

    private fun effectiveLeavesInWindow(
        teacher: MonthlyReturnTeacher?,
        year: Int,
        month: Int,
        dayRange: IntRange
    ): Set<String> {
        if (teacher == null) return emptySet()
        val candidateDates = teacher.personalLeaveDates + teacher.attendanceOverrides.keys
        return candidateDates.filterTo(mutableSetOf()) { iso ->
            if (!isIsoInYearMonth(iso, year, month, dayRange)) return@filterTo false
            val ov = teacher.attendanceOverrides[iso]
            ov?.status == AttendanceDayStatus.PERSONAL_LEAVE ||
                (ov == null && iso in teacher.personalLeaveDates)
        }
    }

    /**
     * নতুন মাসে যাওয়ার সময় সোর্স রিটার্নের স্থায়ী তথ্য রাখে এবং
     * নতুন মাসের ১–৩১ ও পরের মাসের ১–১০ সীমায় থাকা পূর্বনির্ধারিত ছুটি/হাজিরা ওভাররাইড স্বয়ংক্রিয়ভাবে ধরে রাখে।
     */
    fun createMonthFromExisting(
        targetYear: Int,
        targetMonth: Int,
        source: MonthlyReturnReport,
        keepMonthlyCounts: Boolean = true
    ): MonthlyReturnReport {
        val carriedHolidays = source.govtHolidays
            .filter { isIsoInMonthOrNextCycle(it.dateIso, targetYear, targetMonth) }
            .distinctBy { it.dateIso }
        val cleanTeachers = source.teachers.map { t ->
            t.copy(
                personalLeaveDates = t.personalLeaveDates
                    .filter { isIsoInMonthOrNextCycle(it, targetYear, targetMonth) }
                    .toSet(),
                attendanceOverrides = t.attendanceOverrides
                    .filterKeys { isIsoInMonthOrNextCycle(it, targetYear, targetMonth) }
            )
        }
        val nextStudents = if (keepMonthlyCounts) {
            source.studentRows
        } else {
            source.studentRows.map {
                it.copy(
                    monthlyPresentBoysSum = 0,
                    monthlyPresentGirlsSum = 0,
                    manualAvgBoys = 0,
                    manualAvgGirls = 0
                )
            }
        }
        return source.copy(
            year = targetYear,
            month = targetMonth,
            manualWorkingDays = null,
            manualTeachingDays = null,
            govtHolidays = carriedHolidays,
            teachers = cleanTeachers,
            studentRows = nextStudents,
            updatedAtMs = System.currentTimeMillis()
        )
    }

    /**
     * সদ্য তৈরি হওয়া কোনো মাসের সাথে সংরক্ষিত ঠিক আগের বা পরের মাসের ১–১০ তারিখের
     * ওভারল্যাপ (ব্যক্তিগত ছুটি, ওভাররাইড, সরকারি ছুটি) একীভূত করে।
     */
    fun mergeAdjacentNeighborIntoTargetMonth(
        target: MonthlyReturnReport,
        neighbor: MonthlyReturnReport
    ): MonthlyReturnReport {
        val prevYm = MonthlyReturnPlanner.previousMonthYear(target.year, target.month)
        val nextYm = MonthlyReturnPlanner.nextMonthYear(target.year, target.month)
        val overlapYm = when {
            neighbor.year == prevYm.first && neighbor.month == prevYm.second -> target.year to target.month
            neighbor.year == nextYm.first && neighbor.month == nextYm.second -> nextYm
            else -> return target
        }

        val existingHolidayIsos = target.govtHolidays.map { it.dateIso }.toSet()
        val extraHolidays = neighbor.govtHolidays.filter {
            isIsoInYearMonth(it.dateIso, overlapYm.first, overlapYm.second, 1..10) &&
                it.dateIso !in existingHolidayIsos
        }
        val mergedHolidays = target.govtHolidays + extraHolidays

        val mergedTeachers = target.teachers.map { t ->
            val nTeacher = findMatchingTeacher(t, neighbor.teachers) ?: return@map t
            val nLeaves = effectiveLeavesInWindow(nTeacher, overlapYm.first, overlapYm.second, 1..10)
            val nOverrides = nTeacher.attendanceOverrides.filterKeys {
                isIsoInYearMonth(it, overlapYm.first, overlapYm.second, 1..10)
            }
            val nextLeaves = t.personalLeaveDates + nLeaves
            val nextOverrides = nOverrides + t.attendanceOverrides
            if (nextLeaves == t.personalLeaveDates && nextOverrides == t.attendanceOverrides) {
                t
            } else {
                t.copy(personalLeaveDates = nextLeaves, attendanceOverrides = nextOverrides)
            }
        }
        return if (mergedHolidays == target.govtHolidays && mergedTeachers == target.teachers) {
            target
        } else {
            target.copy(govtHolidays = mergedHolidays, teachers = mergedTeachers)
        }
    }

    /**
     * পূর্ববর্তী/পরবর্তী সংরক্ষিত মাসের সাথে ১–১০ এবং পরের ১–১০ তারিখের ব্যক্তিগত ছুটি পরিবর্তন
     * ডেল্টা অনুযায়ী স্বয়ংক্রিয়ভাবে সিঙ্ক করে। কোনো পরিবর্তন না থাকলে null ফেরত দেয়।
     */
    fun propagateAdjacentMonthPersonalLeaves(
        previousReportState: MonthlyReturnReport,
        updatedReportState: MonthlyReturnReport,
        adjacentReport: MonthlyReturnReport
    ): MonthlyReturnReport? {
        if (previousReportState.year != updatedReportState.year ||
            previousReportState.month != updatedReportState.month
        ) {
            return null
        }
        val prevYm = MonthlyReturnPlanner.previousMonthYear(updatedReportState.year, updatedReportState.month)
        val nextYm = MonthlyReturnPlanner.nextMonthYear(updatedReportState.year, updatedReportState.month)
        val overlapYm = when {
            adjacentReport.year == prevYm.first && adjacentReport.month == prevYm.second ->
                updatedReportState.year to updatedReportState.month
            adjacentReport.year == nextYm.first && adjacentReport.month == nextYm.second ->
                nextYm
            else -> return null
        }

        var anyChanged = false
        val updatedAdjacentTeachers = adjacentReport.teachers.map { adjTeacher ->
            val updT = findMatchingTeacher(adjTeacher, updatedReportState.teachers)
                ?: return@map adjTeacher
            val prevT = findMatchingTeacher(adjTeacher, previousReportState.teachers)

            val oldSet = effectiveLeavesInWindow(prevT, overlapYm.first, overlapYm.second, 1..10)
            val newSet = effectiveLeavesInWindow(updT, overlapYm.first, overlapYm.second, 1..10)
            val added = newSet - oldSet
            val removed = oldSet - newSet
            if (added.isEmpty() && removed.isEmpty()) {
                adjTeacher
            } else {
                val nextLeaves = (adjTeacher.personalLeaveDates + added) - removed
                val nextOverrides = adjTeacher.attendanceOverrides.toMutableMap()
                added.forEach { d ->
                    if (nextOverrides[d]?.status != AttendanceDayStatus.PERSONAL_LEAVE) {
                        nextOverrides.remove(d)
                    }
                }
                removed.forEach { d ->
                    if (nextOverrides[d]?.status == AttendanceDayStatus.PERSONAL_LEAVE) {
                        nextOverrides.remove(d)
                    }
                }
                if (nextLeaves != adjTeacher.personalLeaveDates || nextOverrides != adjTeacher.attendanceOverrides) {
                    anyChanged = true
                    adjTeacher.copy(
                        personalLeaveDates = nextLeaves,
                        attendanceOverrides = nextOverrides
                    )
                } else {
                    adjTeacher
                }
            }
        }

        return if (anyChanged) {
            adjacentReport.copy(
                teachers = updatedAdjacentTeachers,
                updatedAtMs = System.currentTimeMillis()
            )
        } else {
            null
        }
    }

    fun syncCrossMonthPersonalLeaves(
        ctx: Context,
        previousReportState: MonthlyReturnReport,
        updatedReportState: MonthlyReturnReport
    ) {
        val prevYm = MonthlyReturnPlanner.previousMonthYear(updatedReportState.year, updatedReportState.month)
        val nextYm = MonthlyReturnPlanner.nextMonthYear(updatedReportState.year, updatedReportState.month)
        listOf(prevYm, nextYm).forEach { (adjY, adjM) ->
            val adjReport = loadOrNull(ctx, adjY, adjM) ?: return@forEach
            val synced = propagateAdjacentMonthPersonalLeaves(
                previousReportState = previousReportState,
                updatedReportState = updatedReportState,
                adjacentReport = adjReport
            )
            if (synced != null) {
                saveMonthInternal(ctx, synced, emitSignal = false)
            }
        }
    }

    fun seedNewMonthWithSavedNeighbors(
        ctx: Context,
        newReport: MonthlyReturnReport
    ): MonthlyReturnReport {
        val prevYm = MonthlyReturnPlanner.previousMonthYear(newReport.year, newReport.month)
        val nextYm = MonthlyReturnPlanner.nextMonthYear(newReport.year, newReport.month)
        val neighbors = listOfNotNull(
            loadOrNull(ctx, prevYm.first, prevYm.second),
            loadOrNull(ctx, nextYm.first, nextYm.second)
        )
        return neighbors.fold(newReport) { acc, neighbor ->
            mergeAdjacentNeighborIntoTargetMonth(target = acc, neighbor = neighbor)
        }
    }

    fun saveMonth(ctx: Context, report: MonthlyReturnReport) {
        saveMonthInternal(ctx, report, emitSignal = true)
    }

    private fun saveMonthInternal(ctx: Context, report: MonthlyReturnReport, emitSignal: Boolean) {
        val target = monthFile(ctx, report.year, report.month)
        val tmp = File(dir(ctx), "return_${report.monthKey}.tmp")
        tmp.writeText(encodeReportJson(report).toString(), Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
        }
        if (emitSignal) {
            LocalDataChangeBus.emitAreaChanged(LocalDataArea.MONTHLY_RETURN)
        }
    }

    fun deleteMonth(ctx: Context, year: Int, month: Int): Boolean {
        val f = monthFile(ctx, year, month)
        val deleted = if (f.exists()) f.delete() else false
        if (deleted) {
            LocalDataChangeBus.emitMonthlyReturnDeleted(returnMonthKey(year, month))
        }
        return deleted
    }

    fun encodeReportJson(r: MonthlyReturnReport): JSONObject = JSONObject().apply {
        put("schemaVersion", 6)
        put("year", r.year)
        put("month", r.month)
        put("manualWorkingDays", r.manualWorkingDays ?: JSONObject.NULL)
        put("manualTeachingDays", r.manualTeachingDays ?: JSONObject.NULL)
        put("updatedAtMs", r.updatedAtMs)
        put("attestationText", r.attestationText)

        put("govtHolidays", JSONArray().apply {
            r.govtHolidays.forEach { h ->
                put(JSONObject().apply {
                    put("dateIso", h.dateIso)
                    put("title", h.title)
                })
            }
        })

        put("meta", JSONObject().apply {
            val m = r.meta
            put("schoolName", m.schoolName)
            put("schoolNumber", m.schoolNumber)
            put("distanceFromUpazila", m.distanceFromUpazila)
            put("village", m.village)
            put("postOffice", m.postOffice)
            put("unionOrPourashava", m.unionOrPourashava)
            put("wardNo", m.wardNo)
            put("upazila", m.upazila)
            put("district", m.district)
            put("email", m.email)
            put("cluster", m.cluster)
            put("uapeoName", m.uapeoName)
            put("uapeoMobile", m.uapeoMobile)
            put("establishedYear", m.establishedYear)
            put("constructionYears", m.constructionYears)
            put("reconstructionYears", m.reconstructionYears)
            put("emisCode", m.emisCode)
            put("schoolCode", m.schoolCode)
            put("schoolGrade", m.schoolGrade)
            put("smcApprovalDate", m.smcApprovalDate)
            put("smcLastMeetingDate", m.smcLastMeetingDate)
            put("staffLastMeetingDate", m.staffLastMeetingDate)
            put("slipAccountNo", m.slipAccountNo)
            put("schoolAccountNo", m.schoolAccountNo)
            put("headTeacherAccountNo", m.headTeacherAccountNo)
            put("lastInspectionDate", m.lastInspectionDate)
            put("inspectorName", m.inspectorName)
            put("inspectorDesignation", m.inspectorDesignation)
            put("scholarship", JSONObject().apply {
                put("drCount", m.scholarship.drCount)
                put("appearedCount", m.scholarship.appearedCount)
                put("passedCount", m.scholarship.passedCount)
                put("talentCount", m.scholarship.talentCount)
                put("generalCount", m.scholarship.generalCount)
                put("supplementaryCount", m.scholarship.supplementaryCount)
            })
            put("sanctionedTeacherPosts", m.sanctionedTeacherPosts)
            put("vacantHeadTeacher", m.vacantHeadTeacher)
            put("vacantAssistantTeacher", m.vacantAssistantTeacher)
            put("landAmount", m.landAmount)
            put("deedNo", m.deedNo)
            put("khatianNo", m.khatianNo)
            put("dagNo", m.dagNo)
            put("mutationDone", m.mutationDone)
            put("treesFruit", m.treesFruit)
            put("treesTimber", m.treesTimber)
            put("treesMedicinal", m.treesMedicinal)
            put("treesOrnamental", m.treesOrnamental)
            put("tubewellWorking", m.tubewellWorking)
            put("tubewellBroken", m.tubewellBroken)
            put("tubewellDeepSafe", m.tubewellDeepSafe)
            put("tubewellSubmersible", m.tubewellSubmersible)
            put("schoolInfoItems", JSONArray().apply {
                m.schoolInfoItems.forEach { item ->
                    put(JSONObject().apply {
                        put("key", item.key)
                        put("label", item.label)
                        put("value", item.value)
                    })
                }
            })
            put("scheduleCode", m.scheduleCode)
            put("defaultInTime", m.defaultInTime)
            put("defaultOutTime", m.defaultOutTime)
            put("minTeacherSlots", m.minTeacherSlots)
            put("trimEmptyTeacherSlots", m.trimEmptyTeacherSlots)
            put("showEnglishMonthInAttendanceCorner", m.showEnglishMonthInAttendanceCorner)
            put("bnFontId", m.bnFontId)
            put("enFontId", m.enFontId)
            put("fontSizes", encodeFontSizes(m.fontSizes))
            put("hiddenPdfGroupIds", JSONArray(m.hiddenPdfGroupIds.sorted()))
            put("hiddenPdfSubIds", JSONArray(m.hiddenPdfSubIds.sorted()))
            put("englishDigitFieldIds", JSONArray(m.englishDigitFieldIds.sorted()))
            put("boldOverrides", JSONObject().apply {
                m.boldOverrides.toSortedMap().forEach { (k, v) -> put(k, v) }
            })
            put("colWidthScales", JSONObject().apply {
                m.colWidthScales.toSortedMap().forEach { (k, v) -> put(k, v.toDouble()) }
            })
        })

        put("teachers", JSONArray().apply {
            r.teachers.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("nameAndMobile", t.nameAndMobile)
                    put("designation", t.designation)
                    put("bankAccount", t.bankAccount)
                    put("qualificationAndTraining", t.qualificationAndTraining)
                    put("birthDate", t.birthDate)
                    put("priorCasualLeaveOffset", t.priorCasualLeaveOffset)
                    put("firstJoiningDate", t.firstJoiningDate)
                    put("govtJoiningDate", t.govtJoiningDate)
                    put("currentSchoolJoiningDate", t.currentSchoolJoiningDate)
                    put("currentPostJoiningDate", t.currentPostJoiningDate)
                    put("basicPay", t.basicPay)
                    put("subjectTraining", t.subjectTraining)
                    put("personalLeaveDates", JSONArray(t.personalLeaveDates.sorted()))
                    put("attendanceOverrides", JSONObject().apply {
                        t.attendanceOverrides.forEach { (dateIso, ov) ->
                            put(dateIso, JSONObject().apply {
                                put("status", ov.status.id)
                                put("inTime", ov.inTime)
                                put("outTime", ov.outTime)
                                put("note", ov.note)
                            })
                        }
                    })
                })
            }
        })

        put("studentRows", JSONArray().apply {
            r.studentRows.forEach { s ->
                put(JSONObject().apply {
                    put("classId", s.classId)
                    put("classLabel", s.classLabel)
                    put("boys", s.boys)
                    put("girls", s.girls)
                    put("hinduBoys", s.hinduBoys)
                    put("hinduGirls", s.hinduGirls)
                    put("specialBoys", s.specialBoys)
                    put("specialGirls", s.specialGirls)
                    put("monthlyPresentBoysSum", s.monthlyPresentBoysSum)
                    put("monthlyPresentGirlsSum", s.monthlyPresentGirlsSum)
                    put("classTeachingDaysOverride", s.classTeachingDaysOverride ?: JSONObject.NULL)
                    put("useManualAverage", s.useManualAverage)
                    put("manualAvgBoys", s.manualAvgBoys)
                    put("manualAvgGirls", s.manualAvgGirls)
                })
            }
        })

        put("surveyRows", JSONArray().apply {
            r.surveyRows.forEach { sv ->
                put(JSONObject().apply {
                    put("ageLabel", sv.ageLabel)
                    put("surveyedBoys", sv.surveyedBoys)
                    put("surveyedGirls", sv.surveyedGirls)
                    put("admittedOwnBoys", sv.admittedOwnBoys)
                    put("admittedOwnGirls", sv.admittedOwnGirls)
                    put("admittedOtherBoys", sv.admittedOtherBoys)
                    put("admittedOtherGirls", sv.admittedOtherGirls)
                    put("unadmittedBoys", sv.unadmittedBoys)
                    put("unadmittedGirls", sv.unadmittedGirls)
                    put("dropoutBoys", sv.dropoutBoys)
                    put("dropoutGirls", sv.dropoutGirls)
                    put("outsideIncomingBoys", sv.outsideIncomingBoys)
                    put("outsideIncomingGirls", sv.outsideIncomingGirls)
                })
            }
        })

        put("dropoutSummary", JSONObject().apply {
            val d = r.dropoutSummary
            put("enrolled5YearsAgoBoys", d.enrolled5YearsAgoBoys)
            put("enrolled5YearsAgoGirls", d.enrolled5YearsAgoGirls)
            put("lastYearFinalExamBoys", d.lastYearFinalExamBoys)
            put("lastYearFinalExamGirls", d.lastYearFinalExamGirls)
            put("repeaterBoys", d.repeaterBoys)
            put("repeaterGirls", d.repeaterGirls)
            put("transferredOut5YearsBoys", d.transferredOut5YearsBoys)
            put("transferredOut5YearsGirls", d.transferredOut5YearsGirls)
            put("dropoutCountBoys", d.dropoutCountBoys)
            put("dropoutCountGirls", d.dropoutCountGirls)
            put("dropoutRateBoys", d.dropoutRateBoys)
            put("dropoutRateGirls", d.dropoutRateGirls)
            put("dropoutRateTotal", d.dropoutRateTotal)
        })

        put("readingRows", JSONArray().apply {
            r.readingRows.forEach { rr ->
                put(JSONObject().apply {
                    put("classLabel", rr.classLabel)
                    put("studentCount", rr.studentCount)
                    put("fluentBn", rr.fluentBn)
                    put("fluentEn", rr.fluentEn)
                    put("assistedBn", rr.assistedBn)
                    put("assistedEn", rr.assistedEn)
                    put("unableBn", rr.unableBn)
                    put("unableEn", rr.unableEn)
                })
            }
        })

        put("lastExamRows", JSONArray().apply {
            r.lastExamRows.forEach { er ->
                put(JSONObject().apply {
                    put("classId", er.classId)
                    put("classLabel", er.classLabel)
                    put("admittedTotal", er.admittedTotal)
                    put("admittedGirls", er.admittedGirls)
                    put("appearedTotal", er.appearedTotal)
                    put("appearedGirls", er.appearedGirls)
                    put("passedTotal", er.passedTotal)
                    put("passedGirls", er.passedGirls)
                    put("failedTotal", er.failedTotal)
                    put("failedGirls", er.failedGirls)
                })
            }
        })

        put("baselineRows", JSONArray().apply {
            r.baselineRows.forEach { br ->
                put(JSONObject().apply {
                    put("classLabel", br.classLabel)
                    put("admittedCount", br.admittedCount)
                    put("subjects", JSONArray().apply {
                        br.subjects.forEach { sub ->
                            put(JSONObject().apply {
                                put("subjectLabel", sub.subjectLabel)
                                put("completed", sub.completed)
                                put("good", sub.good)
                                put("average", sub.average)
                                put("belowAverage", sub.belowAverage)
                                put("excluded", sub.excluded)
                            })
                        }
                    })
                })
            }
        })
    }

    fun decodeReportJson(raw: String): MonthlyReturnReport {
        val o = JSONObject(raw)
        val year = o.optInt("year", 2026).coerceIn(2020, 2050)
        val month = o.optInt("month", 1).coerceIn(1, 12)

        val holidays = buildList {
            val arr = o.optJSONArray("govtHolidays") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val d = obj.optString("dateIso").trim()
                if (d.isNotEmpty()) add(MonthlyReturnGovtHoliday(d, obj.optString("title", "সরকারি ছুটি")))
            }
        }

        val mo = o.optJSONObject("meta") ?: JSONObject()
        val sc = mo.optJSONObject("scholarship") ?: JSONObject()
        val rawInfoArr = mo.optJSONArray("schoolInfoItems")
        val savedItemsByKey = mutableMapOf<String, String>()
        if (rawInfoArr != null) {
            for (i in 0 until rawInfoArr.length()) {
                val itemObj = rawInfoArr.optJSONObject(i) ?: continue
                val k = itemObj.optString("key")
                if (k.isNotBlank()) savedItemsByKey[k] = itemObj.optString("value")
            }
        }
        val mergedItems = defaultSchoolInfoItems().map { def ->
            def.copy(value = savedItemsByKey[def.key] ?: def.value)
        }

        val schemaVersion = o.optInt("schemaVersion", 1)
        val rawBnFont = mo.optString("bnFontId", "sutonny_mj").ifBlank { "sutonny_mj" }
        val rawEnFont = mo.optString("enFontId", "arimo").ifBlank { "arimo" }
        val resolvedBnFont = if (schemaVersion < 3 && (rawBnFont == "noto_serif" || rawBnFont == "nikosh")) {
            "sutonny_mj"
        } else {
            rawBnFont
        }
        val resolvedEnFont = if (schemaVersion < 2 && rawEnFont == "times_new_roman") "arimo" else rawEnFont

        val meta = MonthlyReturnSchoolMeta(
            schoolName = mo.optString("schoolName"),
            schoolNumber = mo.optString("schoolNumber"),
            distanceFromUpazila = mo.optString("distanceFromUpazila"),
            village = mo.optString("village"),
            postOffice = mo.optString("postOffice"),
            unionOrPourashava = mo.optString("unionOrPourashava"),
            wardNo = mo.optString("wardNo"),
            upazila = mo.optString("upazila", DEFAULT_UPAZILA),
            district = mo.optString("district", DEFAULT_DISTRICT),
            email = mo.optString("email"),
            cluster = mo.optString("cluster"),
            uapeoName = mo.optString("uapeoName"),
            uapeoMobile = mo.optString("uapeoMobile"),
            establishedYear = mo.optString("establishedYear"),
            constructionYears = mo.optString("constructionYears"),
            reconstructionYears = mo.optString("reconstructionYears"),
            emisCode = mo.optString("emisCode"),
            schoolCode = mo.optString("schoolCode"),
            schoolGrade = mo.optString("schoolGrade", "\"এ\""),
            smcApprovalDate = mo.optString("smcApprovalDate"),
            smcLastMeetingDate = mo.optString("smcLastMeetingDate"),
            staffLastMeetingDate = mo.optString("staffLastMeetingDate"),
            slipAccountNo = mo.optString("slipAccountNo"),
            schoolAccountNo = mo.optString("schoolAccountNo"),
            headTeacherAccountNo = mo.optString("headTeacherAccountNo"),
            lastInspectionDate = mo.optString("lastInspectionDate"),
            inspectorName = mo.optString("inspectorName"),
            inspectorDesignation = mo.optString("inspectorDesignation", "UAPEO"),
            scholarship = MonthlyReturnScholarshipStats(
                drCount = sc.optString("drCount", "-"),
                appearedCount = sc.optString("appearedCount", "-"),
                passedCount = sc.optString("passedCount", "-"),
                talentCount = sc.optString("talentCount", "-"),
                generalCount = sc.optString("generalCount", "-"),
                supplementaryCount = sc.optString("supplementaryCount", "-")
            ),
            sanctionedTeacherPosts = mo.optInt("sanctionedTeacherPosts", 7).coerceAtLeast(0),
            vacantHeadTeacher = mo.optInt("vacantHeadTeacher", 0).coerceAtLeast(0),
            vacantAssistantTeacher = mo.optInt("vacantAssistantTeacher", 0).coerceAtLeast(0),
            landAmount = mo.optString("landAmount"),
            deedNo = mo.optString("deedNo"),
            khatianNo = mo.optString("khatianNo"),
            dagNo = mo.optString("dagNo"),
            mutationDone = mo.optString("mutationDone", "হ্যাঁ"),
            treesFruit = mo.optInt("treesFruit", 0).coerceAtLeast(0),
            treesTimber = mo.optInt("treesTimber", 0).coerceAtLeast(0),
            treesMedicinal = mo.optInt("treesMedicinal", 0).coerceAtLeast(0),
            treesOrnamental = mo.optInt("treesOrnamental", 0).coerceAtLeast(0),
            tubewellWorking = mo.optInt("tubewellWorking", 0).coerceAtLeast(0),
            tubewellBroken = mo.optInt("tubewellBroken", 0).coerceAtLeast(0),
            tubewellDeepSafe = mo.optInt("tubewellDeepSafe", 0).coerceAtLeast(0),
            tubewellSubmersible = mo.optInt("tubewellSubmersible", 0).coerceAtLeast(0),
            schoolInfoItems = mergedItems,
            scheduleCode = mo.optString("scheduleCode", "০২"),
            defaultInTime = mo.optString("defaultInTime", "০৯"),
            defaultOutTime = mo.optString("defaultOutTime", "০৪"),
            minTeacherSlots = mo.optInt("minTeacherSlots", 7).coerceIn(1, 20),
            trimEmptyTeacherSlots = mo.optBoolean("trimEmptyTeacherSlots", false),
            showEnglishMonthInAttendanceCorner = mo.optBoolean("showEnglishMonthInAttendanceCorner", false),
            bnFontId = resolvedBnFont,
            enFontId = resolvedEnFont,
            fontSizes = decodeFontSizes(mo.optJSONObject("fontSizes"), schemaVersion = schemaVersion),
            hiddenPdfGroupIds = buildSet {
                val hiddenArr = mo.optJSONArray("hiddenPdfGroupIds") ?: JSONArray()
                for (i in 0 until hiddenArr.length()) {
                    hiddenArr.optString(i).trim().takeIf { it.isNotEmpty() }?.let(::add)
                }
            },
            hiddenPdfSubIds = buildSet {
                val subArr = mo.optJSONArray("hiddenPdfSubIds") ?: JSONArray()
                for (i in 0 until subArr.length()) {
                    subArr.optString(i).trim().takeIf { it.isNotEmpty() }?.let(::add)
                }
            },
            englishDigitFieldIds = buildSet {
                val enArr = mo.optJSONArray("englishDigitFieldIds") ?: JSONArray()
                for (i in 0 until enArr.length()) {
                    enArr.optString(i).trim().takeIf { it.isNotEmpty() }?.let(::add)
                }
            },
            boldOverrides = buildMap {
                val bObj = mo.optJSONObject("boldOverrides")
                bObj?.keys()?.forEach { k ->
                    val clean = k.trim()
                    if (clean.isNotEmpty()) put(clean, bObj.optBoolean(k))
                }
            },
            colWidthScales = buildMap {
                val cObj = mo.optJSONObject("colWidthScales")
                cObj?.keys()?.forEach { k ->
                    val clean = k.trim()
                    val v = cObj.optDouble(k, 1.0).toFloat()
                    if (clean.isNotEmpty() && v in 0.45f..2.20f && kotlin.math.abs(v - 1.0f) >= 0.005f) {
                        put(clean, v.coerceIn(0.50f, 2.00f))
                    }
                }
            }
        )

        val teachers = buildList {
            val arr = o.optJSONArray("teachers") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val leaveArr = obj.optJSONArray("personalLeaveDates") ?: JSONArray()
                val leaves = buildSet {
                    for (j in 0 until leaveArr.length()) {
                        leaveArr.optString(j).trim().takeIf { it.isNotEmpty() }?.let(::add)
                    }
                }
                val ovObj = obj.optJSONObject("attendanceOverrides") ?: JSONObject()
                val overrides = buildMap {
                    ovObj.keys().forEach { dateIso ->
                        val cell = ovObj.optJSONObject(dateIso) ?: return@forEach
                        put(
                            dateIso,
                            MonthlyReturnTeacherDayOverride(
                                status = AttendanceDayStatus.fromId(cell.optString("status")),
                                inTime = cell.optString("inTime"),
                                outTime = cell.optString("outTime"),
                                note = cell.optString("note")
                            )
                        )
                    }
                }
                add(
                    MonthlyReturnTeacher(
                        id = obj.optString("id").ifBlank { "t-$i" },
                        nameAndMobile = obj.optString("nameAndMobile"),
                        designation = obj.optString("designation", "সহ. শি."),
                        bankAccount = obj.optString("bankAccount"),
                        qualificationAndTraining = obj.optString("qualificationAndTraining"),
                        birthDate = obj.optString("birthDate"),
                        priorCasualLeaveOffset = obj.optInt("priorCasualLeaveOffset", 0).coerceAtLeast(0),
                        firstJoiningDate = obj.optString("firstJoiningDate"),
                        govtJoiningDate = obj.optString("govtJoiningDate"),
                        currentSchoolJoiningDate = obj.optString("currentSchoolJoiningDate"),
                        currentPostJoiningDate = obj.optString("currentPostJoiningDate"),
                        basicPay = obj.optString("basicPay"),
                        subjectTraining = obj.optString("subjectTraining"),
                        personalLeaveDates = leaves,
                        attendanceOverrides = overrides
                    )
                )
            }
        }

        val stArr = o.optJSONArray("studentRows")
        val stById = mutableMapOf<String, JSONObject>()
        if (stArr != null) {
            for (i in 0 until stArr.length()) {
                val s = stArr.optJSONObject(i) ?: continue
                stById[s.optString("classId")] = s
            }
        }
        val studentRows = defaultStudentRows().map { def ->
            val s = stById[def.classId] ?: return@map def
            def.copy(
                boys = s.optInt("boys", 0).coerceAtLeast(0),
                girls = s.optInt("girls", 0).coerceAtLeast(0),
                hinduBoys = s.optInt("hinduBoys", 0).coerceAtLeast(0),
                hinduGirls = s.optInt("hinduGirls", 0).coerceAtLeast(0),
                specialBoys = s.optInt("specialBoys", 0).coerceAtLeast(0),
                specialGirls = s.optInt("specialGirls", 0).coerceAtLeast(0),
                monthlyPresentBoysSum = s.optInt("monthlyPresentBoysSum", 0).coerceAtLeast(0),
                monthlyPresentGirlsSum = s.optInt("monthlyPresentGirlsSum", 0).coerceAtLeast(0),
                classTeachingDaysOverride = if (s.has("classTeachingDaysOverride") && !s.isNull("classTeachingDaysOverride")) s.optInt("classTeachingDaysOverride").coerceAtLeast(0) else null,
                useManualAverage = s.optBoolean("useManualAverage", false),
                manualAvgBoys = s.optInt("manualAvgBoys", 0).coerceAtLeast(0),
                manualAvgGirls = s.optInt("manualAvgGirls", 0).coerceAtLeast(0)
            )
        }

        val svArr = o.optJSONArray("surveyRows")
        val svByAge = mutableMapOf<String, JSONObject>()
        if (svArr != null) {
            for (i in 0 until svArr.length()) {
                val sv = svArr.optJSONObject(i) ?: continue
                svByAge[sv.optString("ageLabel")] = sv
            }
        }
        val surveyRows = defaultSurveyRows().map { def ->
            val sv = svByAge[def.ageLabel] ?: return@map def
            def.copy(
                surveyedBoys = sv.optInt("surveyedBoys", 0).coerceAtLeast(0),
                surveyedGirls = sv.optInt("surveyedGirls", 0).coerceAtLeast(0),
                admittedOwnBoys = sv.optInt("admittedOwnBoys", 0).coerceAtLeast(0),
                admittedOwnGirls = sv.optInt("admittedOwnGirls", 0).coerceAtLeast(0),
                admittedOtherBoys = sv.optInt("admittedOtherBoys", 0).coerceAtLeast(0),
                admittedOtherGirls = sv.optInt("admittedOtherGirls", 0).coerceAtLeast(0),
                unadmittedBoys = sv.optInt("unadmittedBoys", 0).coerceAtLeast(0),
                unadmittedGirls = sv.optInt("unadmittedGirls", 0).coerceAtLeast(0),
                dropoutBoys = sv.optInt("dropoutBoys", 0).coerceAtLeast(0),
                dropoutGirls = sv.optInt("dropoutGirls", 0).coerceAtLeast(0),
                outsideIncomingBoys = sv.optInt("outsideIncomingBoys", 0).coerceAtLeast(0),
                outsideIncomingGirls = sv.optInt("outsideIncomingGirls", 0).coerceAtLeast(0)
            )
        }

        val dobj = o.optJSONObject("dropoutSummary") ?: JSONObject()
        val dropoutSummary = MonthlyReturnDropoutSummary(
            enrolled5YearsAgoBoys = dobj.optInt("enrolled5YearsAgoBoys", 0).coerceAtLeast(0),
            enrolled5YearsAgoGirls = dobj.optInt("enrolled5YearsAgoGirls", 0).coerceAtLeast(0),
            lastYearFinalExamBoys = dobj.optInt("lastYearFinalExamBoys", 0).coerceAtLeast(0),
            lastYearFinalExamGirls = dobj.optInt("lastYearFinalExamGirls", 0).coerceAtLeast(0),
            repeaterBoys = dobj.optInt("repeaterBoys", 0).coerceAtLeast(0),
            repeaterGirls = dobj.optInt("repeaterGirls", 0).coerceAtLeast(0),
            transferredOut5YearsBoys = dobj.optInt("transferredOut5YearsBoys", 0).coerceAtLeast(0),
            transferredOut5YearsGirls = dobj.optInt("transferredOut5YearsGirls", 0).coerceAtLeast(0),
            dropoutCountBoys = dobj.optInt("dropoutCountBoys", 0).coerceAtLeast(0),
            dropoutCountGirls = dobj.optInt("dropoutCountGirls", 0).coerceAtLeast(0),
            dropoutRateBoys = dobj.optString("dropoutRateBoys"),
            dropoutRateGirls = dobj.optString("dropoutRateGirls"),
            dropoutRateTotal = dobj.optString("dropoutRateTotal")
        )

        val rrArr = o.optJSONArray("readingRows")
        val rrByCls = mutableMapOf<String, JSONObject>()
        if (rrArr != null) {
            for (i in 0 until rrArr.length()) {
                val r = rrArr.optJSONObject(i) ?: continue
                rrByCls[r.optString("classLabel")] = r
            }
        }
        val readingRows = defaultReadingRows().map { def ->
            val r = rrByCls[def.classLabel] ?: return@map def
            def.copy(
                studentCount = r.optInt("studentCount", 0).coerceAtLeast(0),
                fluentBn = r.optInt("fluentBn", 0).coerceAtLeast(0),
                fluentEn = r.optInt("fluentEn", 0).coerceAtLeast(0),
                assistedBn = r.optInt("assistedBn", 0).coerceAtLeast(0),
                assistedEn = r.optInt("assistedEn", 0).coerceAtLeast(0),
                unableBn = r.optInt("unableBn", 0).coerceAtLeast(0),
                unableEn = r.optInt("unableEn", 0).coerceAtLeast(0)
            )
        }

        val erArr = o.optJSONArray("lastExamRows")
        val erById = mutableMapOf<String, JSONObject>()
        if (erArr != null) {
            for (i in 0 until erArr.length()) {
                val r = erArr.optJSONObject(i) ?: continue
                erById[r.optString("classId")] = r
            }
        }
        val lastExamRows = defaultLastExamRows().map { def ->
            val r = erById[def.classId] ?: return@map def
            def.copy(
                admittedTotal = r.optInt("admittedTotal", 0).coerceAtLeast(0),
                admittedGirls = r.optInt("admittedGirls", 0).coerceAtLeast(0),
                appearedTotal = r.optInt("appearedTotal", 0).coerceAtLeast(0),
                appearedGirls = r.optInt("appearedGirls", 0).coerceAtLeast(0),
                passedTotal = r.optInt("passedTotal", 0).coerceAtLeast(0),
                passedGirls = r.optInt("passedGirls", 0).coerceAtLeast(0),
                failedTotal = r.optInt("failedTotal", 0).coerceAtLeast(0),
                failedGirls = r.optInt("failedGirls", 0).coerceAtLeast(0)
            )
        }

        val brArr = o.optJSONArray("baselineRows")
        val brByCls = mutableMapOf<String, JSONObject>()
        if (brArr != null) {
            for (i in 0 until brArr.length()) {
                val b = brArr.optJSONObject(i) ?: continue
                brByCls[b.optString("classLabel")] = b
            }
        }
        val baselineRows = defaultBaselineRows().map { def ->
            val b = brByCls[def.classLabel] ?: return@map def
            val subArr = b.optJSONArray("subjects")
            val subMap = mutableMapOf<String, JSONObject>()
            if (subArr != null) {
                for (j in 0 until subArr.length()) {
                    val s = subArr.optJSONObject(j) ?: continue
                    subMap[s.optString("subjectLabel")] = s
                }
            }
            def.copy(
                admittedCount = b.optInt("admittedCount", 0).coerceAtLeast(0),
                subjects = def.subjects.map { ds ->
                    val s = subMap[ds.subjectLabel] ?: return@map ds
                    ds.copy(
                        completed = s.optString("completed"),
                        good = s.optString("good"),
                        average = s.optString("average"),
                        belowAverage = s.optString("belowAverage"),
                        excluded = s.optString("excluded")
                    )
                }
            )
        }

        return MonthlyReturnReport(
            year = year,
            month = month,
            manualWorkingDays = if (o.has("manualWorkingDays") && !o.isNull("manualWorkingDays")) o.optInt("manualWorkingDays") else null,
            manualTeachingDays = if (o.has("manualTeachingDays") && !o.isNull("manualTeachingDays")) o.optInt("manualTeachingDays") else null,
            govtHolidays = holidays,
            meta = meta,
            teachers = teachers,
            studentRows = studentRows,
            surveyRows = surveyRows,
            dropoutSummary = dropoutSummary,
            readingRows = readingRows,
            lastExamRows = lastExamRows,
            baselineRows = baselineRows,
            attestationText = o.optString("attestationText", DEFAULT_MONTHLY_RETURN_ATTESTATION)
                .ifBlank { DEFAULT_MONTHLY_RETURN_ATTESTATION },
            updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis())
        )
    }

    private fun encodeFontSizes(fs: MonthlyReturnFontSizeSettings): JSONObject {
        fun putCfg(key: String, cfg: ReturnTableFontConfig, obj: JSONObject) {
            obj.put(key, JSONObject().apply {
                put("h", cfg.headerPt.toDouble())
                put("b", cfg.bodyPt.toDouble())
                put("t", cfg.titlePt.toDouble())
            })
        }
        return JSONObject().apply {
            put("topHeaderTitlePt", fs.topHeaderTitlePt.toDouble())
            put("topSchoolNamePt", fs.topSchoolNamePt.toDouble())
            put("topMonthBoxPt", fs.topMonthBoxPt.toDouble())
            put("topSchoolNoPt", fs.topSchoolNoPt.toDouble())
            put("topStatusRowPt", fs.topStatusRowPt.toDouble())
            put("addressStripPt", fs.addressStripPt.toDouble())
            put("addressStripValuePt", fs.addressStripValuePt.toDouble())
            putCfg("upperMeta", fs.upperMeta, this)
            putCfg("scholarshipTable", fs.scholarshipTable, this)
            putCfg("teacherTable", fs.teacherTable, this)
            put("teacherBannerStatsPt", fs.teacherBannerStatsPt.toDouble())
            putCfg("schoolInfoTable", fs.schoolInfoTable, this)
            put("cubLeadersPt", fs.cubLeadersPt.toDouble())
            putCfg("studentTable", fs.studentTable, this)
            putCfg("surveyTable", fs.surveyTable, this)
            putCfg("bottomSmallTables", fs.bottomSmallTables, this)
            putCfg("landTable", fs.landTable, this)
            putCfg("treeTable", fs.treeTable, this)
            putCfg("tubewellTable", fs.tubewellTable, this)
            putCfg("dropoutTable", fs.dropoutTable, this)
            putCfg("attendanceTable", fs.attendanceTable, this)
            putCfg("readingTable", fs.readingTable, this)
            putCfg("lastExamTable", fs.lastExamTable, this)
            putCfg("baselineTable", fs.baselineTable, this)
            put("page2SignaturesPt", fs.page2SignaturesPt.toDouble())
            put("footerAndAttestationPt", fs.footerAndAttestationPt.toDouble())
        }
    }

    private fun decodeFontSizes(
        obj: JSONObject?,
        schemaVersion: Int = 6
    ): MonthlyReturnFontSizeSettings {
        val def = MonthlyReturnFontSizeSettings()
        if (obj == null || schemaVersion < 4) return def
        fun floatOf(key: String, fallback: Float): Float =
            obj.optDouble(key, fallback.toDouble()).toFloat().coerceIn(4.5f, 24.0f)
        fun cfgOf(key: String, fallback: ReturnTableFontConfig): ReturnTableFontConfig {
            val sub = obj.optJSONObject(key) ?: return fallback
            val hRaw = sub.optDouble("h", fallback.headerPt.toDouble()).toFloat().coerceIn(4.5f, 16.0f)
            val bRaw = sub.optDouble("b", fallback.bodyPt.toDouble()).toFloat().coerceIn(4.5f, 16.0f)
            val defaultDelta = fallback.titlePt - fallback.headerPt
            val fallbackTitle = (hRaw + defaultDelta).coerceIn(4.5f, 16.0f)
            val tRaw = if (sub.has("t")) {
                sub.optDouble("t", fallbackTitle.toDouble()).toFloat().coerceIn(4.5f, 16.0f)
            } else {
                fallbackTitle
            }
            return ReturnTableFontConfig(headerPt = hRaw, bodyPt = bRaw, titlePt = tRaw)
        }
        val topHeader = floatOf("topHeaderTitlePt", def.topHeaderTitlePt)
        val addressStrip = floatOf("addressStripPt", def.addressStripPt)
        val upperMeta = cfgOf("upperMeta", def.upperMeta)
        val teacherTbl = cfgOf("teacherTable", def.teacherTable)
        val schoolInfoTbl = cfgOf("schoolInfoTable", def.schoolInfoTable)
        val bottomSmall = cfgOf("bottomSmallTables", def.bottomSmallTables)
        val footerPt = floatOf("footerAndAttestationPt", def.footerAndAttestationPt)

        val defaultTopMonthFallback = if (kotlin.math.abs(topHeader - def.topHeaderTitlePt) < 0.05f) {
            def.topMonthBoxPt
        } else {
            (topHeader * 0.80f).coerceIn(5.0f, 14.0f)
        }
        val defaultSchoolNoFallback = if (kotlin.math.abs(topHeader - def.topHeaderTitlePt) < 0.05f) {
            def.topSchoolNoPt
        } else {
            (topHeader * 1.49f).coerceIn(7.0f, 22.0f)
        }
        val defaultScholarshipFallback = if (obj.has("upperMeta")) {
            ReturnTableFontConfig(
                headerPt = upperMeta.headerPt,
                bodyPt = (upperMeta.bodyPt - 0.1f).coerceAtLeast(4.5f),
                titlePt = upperMeta.headerPt
            )
        } else {
            def.scholarshipTable
        }
        val defaultTeacherStatsFallback = if (obj.has("teacherTable")) {
            (teacherTbl.headerPt - 0.1f).coerceIn(4.5f, 14.0f)
        } else {
            def.teacherBannerStatsPt
        }
        val defaultCubFallback = if (obj.has("schoolInfoTable")) {
            (schoolInfoTbl.bodyPt - 1.1f).coerceIn(4.5f, 12.0f)
        } else {
            def.cubLeadersPt
        }

        val parsed = MonthlyReturnFontSizeSettings(
            topHeaderTitlePt = topHeader,
            topSchoolNamePt = floatOf("topSchoolNamePt", def.topSchoolNamePt),
            topMonthBoxPt = floatOf("topMonthBoxPt", defaultTopMonthFallback),
            topSchoolNoPt = floatOf("topSchoolNoPt", defaultSchoolNoFallback),
            topStatusRowPt = floatOf("topStatusRowPt", defaultTopMonthFallback),
            addressStripPt = addressStrip,
            addressStripValuePt = floatOf("addressStripValuePt", addressStrip),
            upperMeta = upperMeta,
            scholarshipTable = cfgOf("scholarshipTable", defaultScholarshipFallback),
            teacherTable = teacherTbl,
            teacherBannerStatsPt = floatOf("teacherBannerStatsPt", defaultTeacherStatsFallback),
            schoolInfoTable = schoolInfoTbl,
            cubLeadersPt = floatOf("cubLeadersPt", defaultCubFallback),
            studentTable = cfgOf("studentTable", def.studentTable),
            surveyTable = cfgOf("surveyTable", def.surveyTable),
            bottomSmallTables = bottomSmall,
            landTable = cfgOf("landTable", bottomSmall),
            treeTable = cfgOf("treeTable", bottomSmall),
            tubewellTable = cfgOf("tubewellTable", bottomSmall),
            dropoutTable = cfgOf("dropoutTable", def.dropoutTable),
            attendanceTable = cfgOf("attendanceTable", def.attendanceTable),
            readingTable = cfgOf("readingTable", def.readingTable),
            lastExamTable = cfgOf("lastExamTable", def.lastExamTable),
            baselineTable = cfgOf("baselineTable", def.baselineTable),
            page2SignaturesPt = floatOf("page2SignaturesPt", footerPt),
            footerAndAttestationPt = footerPt
        )
        // Migrate unmodified v4/v5 default presets onto the exact base-aligned v6 defaults
        val isUnmodifiedV4 = schemaVersion == 4 &&
            kotlin.math.abs(parsed.topHeaderTitlePt - 13.6f) < 0.05f &&
            kotlin.math.abs(parsed.topSchoolNamePt - 17.2f) < 0.05f &&
            kotlin.math.abs(parsed.addressStripPt - 9.8f) < 0.05f &&
            kotlin.math.abs(parsed.teacherTable.headerPt - 8.2f) < 0.05f
        val isUnmodifiedV5 = schemaVersion == 5 &&
            kotlin.math.abs(parsed.topHeaderTitlePt - 9.2f) < 0.05f &&
            kotlin.math.abs(parsed.topSchoolNamePt - 10.6f) < 0.05f &&
            kotlin.math.abs(parsed.addressStripPt - 7.4f) < 0.05f &&
            kotlin.math.abs(parsed.teacherTable.headerPt - 7.1f) < 0.05f &&
            kotlin.math.abs(parsed.footerAndAttestationPt - 7.3f) < 0.05f
        if (isUnmodifiedV4 || isUnmodifiedV5) {
            return def
        }
        return parsed
    }
}
