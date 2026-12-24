package com.kgps.result

import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

const val X_KEY_PROMO_STATUS = "PROMO_STATUS"
const val X_KEY_PROMO_PREV_YEAR = "PROMO_PREV_YEAR"
const val X_KEY_PROMO_PREV_CLS = "PROMO_PREV_CLS"
const val X_KEY_PROMO_PREV_ROLL = "PROMO_PREV_ROLL"
const val X_KEY_PROMO_PREV_RANK = "PROMO_PREV_RANK"
const val X_KEY_PROMO_NOTE = "PROMO_NOTE"

const val PROMO_STATUS_PROMOTED = "PROMOTED"
const val PROMO_STATUS_REPEATER = "REPEATER"
const val PROMO_STATUS_NEW = "NEW"
const val PROMO_STATUS_TRANSFERRED = "TRANSFERRED"
const val PROMO_STATUS_HOLD = "HOLD"

enum class LeaverCategory(
    val id: String,
    val labelBn: String,
    val badgeSummaryBn: String
) {
    ALUMNI(
        id = "alumni",
        labelBn = "প্রাক্তন",
        badgeSummaryBn = "৫ম শ্রেণি সমাপ্ত / প্রাক্তন"
    ),
    TRANSFERRED(
        id = "transferred",
        labelBn = "অন্যত্র",
        badgeSummaryBn = "৫ম-এর পূর্বে বিদ্যালয় ত্যাগ / অন্যত্র"
    );

    companion object {
        fun fromId(raw: String?): LeaverCategory =
            entries.firstOrNull { it.id == raw?.trim() } ?: TRANSFERRED
    }
}

enum class PromotionOutcome(
    val id: String,
    val labelBn: String
) {
    PROMOTED("promoted", "উত্তীর্ণ"),
    REPEATER("repeater", "রিপিটার"),
    ALUMNI("alumni", "প্রাক্তন"),
    TRANSFERRED("transferred", "অন্যত্র");

    val isLeavingSchool: Boolean
        get() = this == ALUMNI || this == TRANSFERRED
}

enum class PromotionPresetMode(
    val id: String,
    val labelBn: String
) {
    BY_RESULT("by_result", "ফলাফল অনুযায়ী"),
    PROMOTE_ALL("promote_all", "সবাইকে উত্তীর্ণ করুন")
}

data class ArchivedStudentRecord(
    val student: Student,
    val category: LeaverCategory,
    val sourceCls: Int,
    val finalRoll: Int,
    val exitYear: String,
    val note: String = "",
    val recordedAtMs: Long = System.currentTimeMillis()
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("student", Repo.studentToJsonObject(student))
        put("category", category.id)
        put("sourceCls", sourceCls)
        put("finalRoll", finalRoll)
        put("exitYear", exitYear)
        put("note", note)
        put("recordedAtMs", recordedAtMs)
    }

    companion object {
        fun fromJsonObject(obj: JSONObject?): ArchivedStudentRecord? {
            if (obj == null) return null
            val stObj = obj.optJSONObject("student") ?: return null
            val st = Repo.studentFromJsonObject(stObj) ?: return null
            val srcCls = obj.optInt("sourceCls", st.cls).coerceIn(0, 20)
            val defaultCat = AcademicYearEngine.resolveLeaverCategoryForExit(srcCls)
            val catRaw = obj.optString("category", "")
            val cat = if (catRaw.isBlank()) defaultCat else LeaverCategory.fromId(catRaw)
            return ArchivedStudentRecord(
                student = st,
                category = cat,
                sourceCls = srcCls,
                finalRoll = obj.optInt("finalRoll", st.roll).coerceAtLeast(0),
                exitYear = obj.optString("exitYear", "").trim(),
                note = obj.optString("note", "").trim(),
                recordedAtMs = obj.optLong("recordedAtMs", 0L).coerceAtLeast(0L)
            )
        }
    }
}

data class AcademicYearSession(
    val year: String,
    val students: List<Student>,
    val settings: Settings,
    val archivedLeavers: List<ArchivedStudentRecord> = emptyList(),
    val promotedFromYear: String = "",
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val canonicalKey: String
        get() = AcademicYearEngine.canonicalYearKey(year)

    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("year", year)
        put("settings", Repo.settingsToJsonObject(settings.copy(year = year)))
        put("students", JSONArray().also { arr ->
            students.forEach { arr.put(Repo.studentToJsonObject(it)) }
        })
        put("archivedLeavers", JSONArray().also { arr ->
            archivedLeavers.forEach { arr.put(it.toJsonObject()) }
        })
        put("promotedFromYear", promotedFromYear)
        put("updatedAtMs", updatedAtMs)
    }

    companion object {
        fun fromJsonObject(obj: JSONObject?): AcademicYearSession? {
            if (obj == null) return null
            val st = Repo.settingsFromJsonObject(obj.optJSONObject("settings"))
            val rawYear = obj.optString("year", st.year).trim().ifBlank { st.year }.ifBlank { "২০২৬" }
            val normalizedSettings = st.copy(year = rawYear)
            val stuArr = obj.optJSONArray("students") ?: JSONArray()
            val stuList = (0 until stuArr.length()).mapNotNull { idx ->
                Repo.studentFromJsonObject(stuArr.optJSONObject(idx))
            }
            val leaverArr = obj.optJSONArray("archivedLeavers") ?: JSONArray()
            val leaverList = (0 until leaverArr.length()).mapNotNull { idx ->
                ArchivedStudentRecord.fromJsonObject(leaverArr.optJSONObject(idx))
            }
            return AcademicYearSession(
                year = rawYear,
                students = stuList,
                settings = normalizedSettings,
                archivedLeavers = leaverList,
                promotedFromYear = obj.optString("promotedFromYear", "").trim(),
                updatedAtMs = obj.optLong("updatedAtMs", 0L).coerceAtLeast(0L)
            )
        }
    }
}

data class MultiYearWorkspaceState(
    val currentAcademicYear: String = "২০২৬",
    val selectedAcademicYear: String = "২০২৬",
    val sessions: List<AcademicYearSession> = emptyList()
)

data class PromotionDraftRow(
    val student: Student,
    val eval: StudentEvalSummary,
    val meritRank: Int,
    val isJointRank: Boolean,
    val sourceCls: Int,
    val defaultOutcome: PromotionOutcome,
    val selectedOutcome: PromotionOutcome,
    val defaultTargetCls: Int?,
    val selectedTargetCls: Int?,
    val previewNewRoll: Int? = null,
    val manualRollOverride: Int? = null,
    val note: String = ""
)

data class PromotionExecutionResult(
    val archivedSourceSession: AcademicYearSession,
    val newActiveSession: AcademicYearSession,
    val promotedCount: Int,
    val repeaterCount: Int,
    val alumniCount: Int,
    val transferredCount: Int
)

object AcademicYearEngine {
    private val TERM_SCOPED_X_REGEX = Regex("^(DAYS|PRES|ACT|DISC|COND|REM)_[1-3]$")
    private val TRAILING_DIGITS_REGEX = Regex("(\\d+)\\s*$")

    fun canonicalYearKey(raw: String?): String =
        fromBn(raw.orEmpty()).trim().replace(Regex("\\s+"), " ")

    fun displayYearBn(raw: String?): String {
        val cleaned = raw.orEmpty().trim()
        return if (cleaned.isBlank()) "২০২৬" else bn(cleaned)
    }

    fun isSameYear(a: String?, b: String?): Boolean {
        val ca = canonicalYearKey(a)
        val cb = canonicalYearKey(b)
        return ca.isNotEmpty() && ca.equals(cb, ignoreCase = true)
    }

    fun suggestNextAcademicYear(currentYear: String): String {
        val trimmed = currentYear.trim()
        val hadEnglishDigits = trimmed.any { it in '0'..'9' } && trimmed.none { it in '০'..'৯' }
        val ascii = canonicalYearKey(trimmed)
        val match = TRAILING_DIGITS_REGEX.find(ascii)
        val currentNum = match?.groupValues?.getOrNull(1)?.toIntOrNull()
        val nextNum = if (currentNum != null && currentNum in 1900..2999) {
            currentNum + 1
        } else {
            Calendar.getInstance().get(Calendar.YEAR) + 1
        }
        return if (hadEnglishDigits) nextNum.toString() else bn(nextNum.toString())
    }

    fun canonicalUnlockPhrasePrompt(year: String): String {
        val asciiYear = canonicalYearKey(year).ifBlank { year.trim().ifBlank { "2026" } }
        return "Unlock $asciiYear"
    }

    fun normalizeUnlockInput(raw: String): String =
        fromBn(raw)
            .trim()
            .replace(Regex("\\s+"), " ")
            .lowercase()

    fun matchesUnlockPhrase(input: String, year: String): Boolean {
        val key = canonicalYearKey(year).lowercase()
        if (key.isEmpty()) return false
        val normalized = normalizeUnlockInput(input)
        return normalized == "unlock $key" || normalized == "unlock$key"
    }

    fun canonicalArchivePhrasePrompt(year: String): String {
        val asciiYear = canonicalYearKey(year).ifBlank { year.trim().ifBlank { "2026" } }
        return "Archive $asciiYear"
    }

    fun matchesArchivePhrase(input: String, year: String): Boolean {
        val key = canonicalYearKey(year).lowercase()
        if (key.isEmpty()) return false
        val normalized = normalizeUnlockInput(input)
        return normalized == "archive $key" || normalized == "archive$key"
    }

    fun resolveLeaverCategoryForExit(sourceCls: Int): LeaverCategory =
        if (sourceCls == 5) LeaverCategory.ALUMNI else LeaverCategory.TRANSFERRED

    fun leaverOutcomeForSourceClass(sourceCls: Int): PromotionOutcome =
        if (sourceCls == 5) PromotionOutcome.ALUMNI else PromotionOutcome.TRANSFERRED

    fun nextStandardClassAfter(cls: Int, settings: Settings): Int? = when {
        cls <= 0 -> PRE_PRIMARY_CLASS_ID
        cls == PRE_PRIMARY_CLASS_ID -> 1
        cls in 1..4 -> cls + 1
        cls == 5 -> null // ৫ম সমাপ্ত -> প্রাক্তন
        else -> {
            // কাস্টম শ্রেণি (>৬): তালিকায় পরের কোনো কাস্টম শ্রেণি থাকলে সেটি, নাহলে null নয় বরং একই শ্রেণি বা কাস্টম নির্বাচনযোগ্য
            val ordered = activeClassIds(settings).filter { it > PRE_PRIMARY_CLASS_ID }
            val idx = ordered.indexOf(cls)
            if (idx >= 0 && idx + 1 < ordered.size) ordered[idx + 1] else cls
        }
    }

    fun defaultOutcomeForStudent(
        cls: Int,
        eval: StudentEvalSummary,
        mode: PromotionPresetMode,
        settings: Settings
    ): Pair<PromotionOutcome, Int?> {
        val nextCls = nextStandardClassAfter(cls, settings)
        if (cls == 5) {
            return when (mode) {
                PromotionPresetMode.PROMOTE_ALL -> PromotionOutcome.ALUMNI to null
                PromotionPresetMode.BY_RESULT -> {
                    if (!eval.hasAnyData || eval.isPromoted) PromotionOutcome.ALUMNI to null
                    else PromotionOutcome.REPEATER to 5
                }
            }
        }
        return when (mode) {
            PromotionPresetMode.PROMOTE_ALL -> PromotionOutcome.PROMOTED to nextCls
            PromotionPresetMode.BY_RESULT -> {
                if (!eval.hasAnyData || eval.isPromoted) {
                    PromotionOutcome.PROMOTED to nextCls
                } else {
                    PromotionOutcome.REPEATER to cls
                }
            }
        }
    }

    fun buildPromotionDraft(
        students: List<Student>,
        settings: Settings,
        mode: PromotionPresetMode = PromotionPresetMode.BY_RESULT,
        rollOrderSequence: RollOrderSequence = settings.resultRules.rollOrderSequence
    ): List<PromotionDraftRow> {
        val classOrder = activeClassIds(settings)
        val extraClasses = students.map { it.cls }.filter { it !in classOrder }.distinct().sorted()
        val allClasses = (classOrder + extraClasses).filter { c -> students.any { it.cls == c } }

        val draft = mutableListOf<PromotionDraftRow>()
        allClasses.forEach { c ->
            val clsStudents = students.filter { it.cls == c }.sortedWith(compareBy({ it.roll }, { it.id }))
            val rankedList = ResultRulesEngine.rankClassStudents(
                classStudents = clsStudents,
                rules = settings.resultRules,
                scopedTerm = 0,
                settings = settings
            )
            rankedList.forEach { r ->
                val (defOutcome, defTarget) = defaultOutcomeForStudent(
                    cls = c,
                    eval = r.eval,
                    mode = mode,
                    settings = settings
                )
                draft += PromotionDraftRow(
                    student = r.student,
                    eval = r.eval,
                    meritRank = r.rank,
                    isJointRank = r.isJointRank,
                    sourceCls = c,
                    defaultOutcome = defOutcome,
                    selectedOutcome = defOutcome,
                    defaultTargetCls = defTarget,
                    selectedTargetCls = defTarget
                )
            }
        }
        return recomputePreviewRolls(draft, rollOrderSequence, settings)
    }

    fun applyPresetToDraft(
        rows: List<PromotionDraftRow>,
        mode: PromotionPresetMode,
        rollOrderSequence: RollOrderSequence,
        settings: Settings
    ): List<PromotionDraftRow> {
        val updated = rows.map { row ->
            val (outcome, target) = defaultOutcomeForStudent(
                cls = row.sourceCls,
                eval = row.eval,
                mode = mode,
                settings = settings
            )
            row.copy(
                defaultOutcome = outcome,
                selectedOutcome = outcome,
                defaultTargetCls = target,
                selectedTargetCls = target,
                manualRollOverride = null
            )
        }
        return recomputePreviewRolls(updated, rollOrderSequence, settings)
    }

    fun recomputePreviewRolls(
        rows: List<PromotionDraftRow>,
        rollOrderSequence: RollOrderSequence,
        settings: Settings
    ): List<PromotionDraftRow> {
        val byTargetClass = mutableMapOf<Int, MutableList<PromotionDraftRow>>()
        rows.forEach { row ->
            val targetCls = row.selectedTargetCls
            if (!row.selectedOutcome.isLeavingSchool && targetCls != null && targetCls > 0) {
                byTargetClass.getOrPut(targetCls) { mutableListOf() }.add(row)
            }
        }

        val assignedRollsById = mutableMapOf<String, Int>()
        byTargetClass.forEach { (_, group) ->
            val orderedGroup = orderCohortForTargetClass(group, rollOrderSequence)
            val usedRolls = mutableSetOf<Int>()
            orderedGroup.forEach { r ->
                val manual = r.manualRollOverride?.takeIf { it > 0 && it !in usedRolls }
                if (manual != null) {
                    assignedRollsById[r.student.id] = manual
                    usedRolls.add(manual)
                }
            }
            var cursor = 1
            orderedGroup.forEach { r ->
                if (!assignedRollsById.containsKey(r.student.id)) {
                    while (cursor in usedRolls) cursor++
                    assignedRollsById[r.student.id] = cursor
                    usedRolls.add(cursor)
                    cursor++
                }
            }
        }

        return rows.map { row ->
            val roll = if (row.selectedOutcome.isLeavingSchool) null else assignedRollsById[row.student.id]
            row.copy(previewNewRoll = roll)
        }
    }

    private fun orderCohortForTargetClass(
        group: List<PromotionDraftRow>,
        sequence: RollOrderSequence
    ): List<PromotionDraftRow> {
        val repeaters = group.filter { it.selectedOutcome == PromotionOutcome.REPEATER }
            .sortedWith(compareBy({ it.student.roll.takeIf { r -> r > 0 } ?: Int.MAX_VALUE }, { it.student.name }, { it.student.id }))

        val others = group.filter { it.selectedOutcome != PromotionOutcome.REPEATER }
        val meritFirstComparator = compareBy<PromotionDraftRow>(
            { if (it.meritRank > 0) 0 else 1 },
            { if (it.meritRank > 0) it.meritRank else Int.MAX_VALUE },
            { it.student.roll.takeIf { r -> r > 0 } ?: Int.MAX_VALUE },
            { it.student.name },
            { it.student.id }
        )
        val prevRollComparator = compareBy<PromotionDraftRow>(
            { it.student.roll.takeIf { r -> r > 0 } ?: Int.MAX_VALUE },
            { if (it.meritRank > 0) it.meritRank else Int.MAX_VALUE },
            { it.student.name },
            { it.student.id }
        )

        return when (sequence) {
            RollOrderSequence.MERIT_REPEATER_NEW ->
                others.sortedWith(meritFirstComparator) + repeaters
            RollOrderSequence.REPEATER_MERIT_NEW ->
                repeaters + others.sortedWith(meritFirstComparator)
            RollOrderSequence.PREV_ROLL_REPEATER_NEW ->
                others.sortedWith(prevRollComparator) + repeaters
            RollOrderSequence.REPEATER_PREV_ROLL_NEW ->
                repeaters + others.sortedWith(prevRollComparator)
        }
    }

    fun assignRollsForPromotedCohort(
        cohortStudents: List<Student>,
        sequence: RollOrderSequence
    ): Map<String, Int> {
        val ordered = when (sequence) {
            RollOrderSequence.MERIT_REPEATER_NEW,
            RollOrderSequence.PREV_ROLL_REPEATER_NEW -> {
                val promoted = cohortStudents.filter { promoStatusOf(it) == PROMO_STATUS_PROMOTED }
                val repeaters = cohortStudents.filter { promoStatusOf(it) == PROMO_STATUS_REPEATER }
                val newAdmissions = cohortStudents.filter {
                    val st = promoStatusOf(it)
                    st != PROMO_STATUS_PROMOTED && st != PROMO_STATUS_REPEATER
                }
                sortCohortSubgroup(promoted, sequence) +
                    sortCohortSubgroup(repeaters, sequence) +
                    sortNewSubgroup(newAdmissions)
            }
            RollOrderSequence.REPEATER_MERIT_NEW,
            RollOrderSequence.REPEATER_PREV_ROLL_NEW -> {
                val repeaters = cohortStudents.filter { promoStatusOf(it) == PROMO_STATUS_REPEATER }
                val promoted = cohortStudents.filter { promoStatusOf(it) == PROMO_STATUS_PROMOTED }
                val newAdmissions = cohortStudents.filter {
                    val st = promoStatusOf(it)
                    st != PROMO_STATUS_PROMOTED && st != PROMO_STATUS_REPEATER
                }
                sortCohortSubgroup(repeaters, sequence) +
                    sortCohortSubgroup(promoted, sequence) +
                    sortNewSubgroup(newAdmissions)
            }
        }
        return ordered.mapIndexed { index, student -> student.id to (index + 1) }.toMap()
    }

    private fun sortCohortSubgroup(
        list: List<Student>,
        sequence: RollOrderSequence
    ): List<Student> = list.sortedWith(
        compareBy<Student>(
            {
                if (sequence == RollOrderSequence.MERIT_REPEATER_NEW || sequence == RollOrderSequence.REPEATER_MERIT_NEW) {
                    it.x[X_KEY_PROMO_PREV_RANK]?.toIntOrNull()?.takeIf { r -> r > 0 } ?: Int.MAX_VALUE
                } else {
                    it.x[X_KEY_PROMO_PREV_ROLL]?.toIntOrNull()?.takeIf { r -> r > 0 } ?: it.roll.takeIf { r -> r > 0 } ?: Int.MAX_VALUE
                }
            },
            { it.x[X_KEY_PROMO_PREV_ROLL]?.toIntOrNull()?.takeIf { r -> r > 0 } ?: it.roll.takeIf { r -> r > 0 } ?: Int.MAX_VALUE },
            { it.name },
            { it.id }
        )
    )

    private fun sortNewSubgroup(list: List<Student>): List<Student> =
        list.sortedWith(compareBy({ it.roll.takeIf { r -> r > 0 } ?: Int.MAX_VALUE }, { it.name }, { it.id }))

    fun promoStatusOf(student: Student): String =
        student.x[X_KEY_PROMO_STATUS]?.trim()?.uppercase().orEmpty()

    fun nextNewAdmissionRoll(existingClassStudents: List<Student>): Int =
        (existingClassStudents.maxOfOrNull { it.roll } ?: 0).coerceAtLeast(0) + 1

    fun sanitizeStudentForFreshYear(
        source: Student,
        targetCls: Int,
        newRoll: Int,
        promoStatus: String,
        sourceYear: String,
        meritRank: Int,
        note: String = ""
    ): Student {
        val cleanedX = source.x.filterKeys { k ->
            !TERM_SCOPED_X_REGEX.matches(k) &&
                !isAbsentXKey(k) &&
                k != X_KEY_PROMO_STATUS &&
                k != X_KEY_PROMO_PREV_YEAR &&
                k != X_KEY_PROMO_PREV_CLS &&
                k != X_KEY_PROMO_PREV_ROLL &&
                k != X_KEY_PROMO_PREV_RANK &&
                k != X_KEY_PROMO_NOTE
        }.toMutableMap()

        cleanedX[X_KEY_PROMO_STATUS] = promoStatus
        if (sourceYear.isNotBlank()) cleanedX[X_KEY_PROMO_PREV_YEAR] = sourceYear.trim()
        if (source.cls > 0) cleanedX[X_KEY_PROMO_PREV_CLS] = source.cls.toString()
        if (source.roll > 0) cleanedX[X_KEY_PROMO_PREV_ROLL] = source.roll.toString()
        if (meritRank > 0) cleanedX[X_KEY_PROMO_PREV_RANK] = meritRank.toString()
        if (note.isNotBlank()) cleanedX[X_KEY_PROMO_NOTE] = note.trim()

        return source.copy(
            cls = targetCls,
            roll = newRoll,
            m = emptyMap(),
            x = cleanedX
        )
    }

    fun executePromotionPlan(
        sourceSession: AcademicYearSession,
        targetYearRaw: String,
        draftRows: List<PromotionDraftRow>,
        rollOrderSequence: RollOrderSequence,
        nowMs: Long = System.currentTimeMillis()
    ): PromotionExecutionResult {
        val targetYear = targetYearRaw.trim().ifBlank { suggestNextAcademicYear(sourceSession.year) }
        val finalizedDraft = recomputePreviewRolls(draftRows, rollOrderSequence, sourceSession.settings)

        val newActiveStudents = mutableListOf<Student>()
        val newLeavers = mutableListOf<ArchivedStudentRecord>()
        var promotedCount = 0
        var repeaterCount = 0
        var alumniCount = 0
        var transferredCount = 0

        finalizedDraft.forEach { row ->
            when (row.selectedOutcome) {
                PromotionOutcome.PROMOTED -> {
                    val nextCls = (row.selectedTargetCls ?: nextStandardClassAfter(row.sourceCls, sourceSession.settings) ?: 1)
                        .coerceIn(1, 20)
                    val assignedRoll = row.previewNewRoll ?: nextNewAdmissionRoll(newActiveStudents.filter { it.cls == nextCls })
                    newActiveStudents += sanitizeStudentForFreshYear(
                        source = row.student,
                        targetCls = nextCls,
                        newRoll = assignedRoll,
                        promoStatus = PROMO_STATUS_PROMOTED,
                        sourceYear = sourceSession.year,
                        meritRank = row.meritRank,
                        note = row.note
                    )
                    promotedCount++
                }
                PromotionOutcome.REPEATER -> {
                    val stayCls = (row.selectedTargetCls ?: row.sourceCls).coerceIn(1, 20)
                    val assignedRoll = row.previewNewRoll ?: nextNewAdmissionRoll(newActiveStudents.filter { it.cls == stayCls })
                    newActiveStudents += sanitizeStudentForFreshYear(
                        source = row.student,
                        targetCls = stayCls,
                        newRoll = assignedRoll,
                        promoStatus = PROMO_STATUS_REPEATER,
                        sourceYear = sourceSession.year,
                        meritRank = 0,
                        note = row.note
                    )
                    repeaterCount++
                }
                PromotionOutcome.ALUMNI,
                PromotionOutcome.TRANSFERRED -> {
                    val category = if (row.selectedOutcome == PromotionOutcome.ALUMNI || row.sourceCls == 5) {
                        LeaverCategory.ALUMNI
                    } else {
                        LeaverCategory.TRANSFERRED
                    }
                    newLeavers += ArchivedStudentRecord(
                        student = row.student,
                        category = category,
                        sourceCls = row.sourceCls,
                        finalRoll = row.student.roll,
                        exitYear = sourceSession.year,
                        note = row.note.trim(),
                        recordedAtMs = nowMs
                    )
                    if (category == LeaverCategory.ALUMNI) alumniCount++ else transferredCount++
                }
            }
        }

        val sortedActive = newActiveStudents.sortedWith(
            compareBy({ classSortOrder(it.cls, sourceSession.settings) }, { it.roll }, { it.id })
        )

        val mergedSourceLeavers = (sourceSession.archivedLeavers + newLeavers)
            .distinctBy { "${it.student.id}|${canonicalYearKey(it.exitYear)}" }

        val archivedSource = sourceSession.copy(
            archivedLeavers = mergedSourceLeavers,
            updatedAtMs = nowMs
        )

        val nextRules = sourceSession.settings.resultRules.copy(
            ageBaseDate = "",
            rollOrderSequence = rollOrderSequence
        )
        val nextSettings = sourceSession.settings.copy(
            year = targetYear,
            resultRules = nextRules
        )

        val newActiveSession = AcademicYearSession(
            year = targetYear,
            students = sortedActive,
            settings = nextSettings,
            archivedLeavers = emptyList(),
            promotedFromYear = sourceSession.year,
            updatedAtMs = nowMs
        )

        return PromotionExecutionResult(
            archivedSourceSession = archivedSource,
            newActiveSession = newActiveSession,
            promotedCount = promotedCount,
            repeaterCount = repeaterCount,
            alumniCount = alumniCount,
            transferredCount = transferredCount
        )
    }

    fun normalizeSessions(
        sessions: List<AcademicYearSession>,
        fallbackStudents: List<Student>,
        fallbackSettings: Settings,
        preferredCurrentYear: String = ""
    ): Pair<String, List<AcademicYearSession>> {
        val byKey = linkedMapOf<String, AcademicYearSession>()
        sessions.forEach { sess ->
            val key = canonicalYearKey(sess.year).ifBlank { canonicalYearKey(fallbackSettings.year) }.ifBlank { "2026" }
            val cleanSess = sess.copy(
                year = sess.year.trim().ifBlank { fallbackSettings.year.ifBlank { "২০২৬" } },
                settings = sess.settings.copy(year = sess.year.trim().ifBlank { fallbackSettings.year.ifBlank { "২০২৬" } })
            )
            val existing = byKey[key]
            if (existing == null || cleanSess.updatedAtMs >= existing.updatedAtMs) {
                byKey[key] = cleanSess
            }
        }
        if (byKey.isEmpty()) {
            val baseYear = fallbackSettings.year.trim().ifBlank { "২০২৬" }
            val key = canonicalYearKey(baseYear).ifBlank { "2026" }
            byKey[key] = AcademicYearSession(
                year = baseYear,
                students = fallbackStudents,
                settings = fallbackSettings.copy(year = baseYear),
                updatedAtMs = System.currentTimeMillis()
            )
        }
        val sortedSessions = byKey.values.sortedByDescending {
            canonicalYearKey(it.year).toIntOrNull() ?: 0
        }
        val resolvedCurrent = sortedSessions.firstOrNull {
            preferredCurrentYear.isNotBlank() && isSameYear(it.year, preferredCurrentYear)
        }?.year ?: sortedSessions.firstOrNull {
            isSameYear(it.year, fallbackSettings.year)
        }?.year ?: sortedSessions.first().year

        return resolvedCurrent to sortedSessions
    }

    fun syncSelectedSessionSnapshot(
        state: MultiYearWorkspaceState,
        students: List<Student>,
        settings: Settings,
        nowMs: Long = System.currentTimeMillis()
    ): MultiYearWorkspaceState {
        val targetYear = state.selectedAcademicYear.ifBlank { settings.year }.ifBlank { "২০২৬" }
        val key = canonicalYearKey(targetYear)
        val existingIdx = state.sessions.indexOfFirst { canonicalYearKey(it.year) == key }
        val updatedSettings = settings.copy(year = if (existingIdx >= 0) state.sessions[existingIdx].year else targetYear)
        val updatedSess = if (existingIdx >= 0) {
            state.sessions[existingIdx].copy(
                students = students,
                settings = updatedSettings,
                updatedAtMs = nowMs
            )
        } else {
            AcademicYearSession(
                year = targetYear,
                students = students,
                settings = updatedSettings,
                updatedAtMs = nowMs
            )
        }
        val nextList = if (existingIdx >= 0) {
            state.sessions.toMutableList().apply { set(existingIdx, updatedSess) }
        } else {
            (state.sessions + updatedSess)
        }
        val (curYear, sorted) = normalizeSessions(
            sessions = nextList,
            fallbackStudents = students,
            fallbackSettings = updatedSettings,
            preferredCurrentYear = state.currentAcademicYear.ifBlank { targetYear }
        )
        return state.copy(
            currentAcademicYear = curYear,
            selectedAcademicYear = updatedSess.year,
            sessions = sorted
        )
    }

    fun selectSessionForView(
        state: MultiYearWorkspaceState,
        year: String
    ): Pair<MultiYearWorkspaceState, AcademicYearSession>? {
        val key = canonicalYearKey(year)
        val target = state.sessions.firstOrNull { canonicalYearKey(it.year) == key } ?: return null
        return state.copy(selectedAcademicYear = target.year) to target
    }

    fun switchOrCreateActiveYearState(
        state: MultiYearWorkspaceState,
        currentStudents: List<Student>,
        currentSettings: Settings,
        nextYearRaw: String,
        carryStudents: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<MultiYearWorkspaceState, AcademicYearSession> {
        val synced = syncSelectedSessionSnapshot(state, currentStudents, currentSettings, nowMs)
        val cleanNextYear = nextYearRaw.trim().ifBlank { suggestNextAcademicYear(synced.currentAcademicYear) }
        val targetKey = canonicalYearKey(cleanNextYear)
        val existing = synced.sessions.firstOrNull { canonicalYearKey(it.year) == targetKey }
        if (existing != null) {
            val (cur, sorted) = normalizeSessions(
                sessions = synced.sessions,
                fallbackStudents = existing.students,
                fallbackSettings = existing.settings,
                preferredCurrentYear = existing.year
            )
            return MultiYearWorkspaceState(
                currentAcademicYear = cur,
                selectedAcademicYear = cur,
                sessions = sorted
            ) to existing
        }

        val baseSession = synced.sessions.firstOrNull { isSameYear(it.year, synced.currentAcademicYear) }
        val baseStudents = baseSession?.students ?: currentStudents
        val baseSettings = baseSession?.settings ?: currentSettings

        val carriedStudents = if (carryStudents) {
            baseStudents.map { st ->
                sanitizeStudentForFreshYear(
                    source = st,
                    targetCls = st.cls.coerceIn(0, 20),
                    newRoll = st.roll,
                    promoStatus = PROMO_STATUS_NEW,
                    sourceYear = baseSettings.year,
                    meritRank = 0
                )
            }
        } else {
            emptyList()
        }
        val nextSettings = baseSettings.copy(
            year = cleanNextYear,
            resultRules = baseSettings.resultRules.copy(ageBaseDate = "")
        )
        val created = AcademicYearSession(
            year = cleanNextYear,
            students = carriedStudents,
            settings = nextSettings,
            archivedLeavers = emptyList(),
            promotedFromYear = if (carryStudents) synced.currentAcademicYear else "",
            updatedAtMs = nowMs
        )
        val (cur, sorted) = normalizeSessions(
            sessions = synced.sessions + created,
            fallbackStudents = created.students,
            fallbackSettings = created.settings,
            preferredCurrentYear = created.year
        )
        return MultiYearWorkspaceState(
            currentAcademicYear = cur,
            selectedAcademicYear = cur,
            sessions = sorted
        ) to created
    }

    fun applyPromotionCommit(
        state: MultiYearWorkspaceState,
        archivedSourceSession: AcademicYearSession,
        newActiveSession: AcademicYearSession
    ): MultiYearWorkspaceState {
        val srcKey = canonicalYearKey(archivedSourceSession.year)
        val dstKey = canonicalYearKey(newActiveSession.year)
        val remaining = state.sessions.filterNot {
            val k = canonicalYearKey(it.year)
            k == srcKey || k == dstKey
        }
        val (_, sorted) = normalizeSessions(
            sessions = remaining + archivedSourceSession + newActiveSession,
            fallbackStudents = newActiveSession.students,
            fallbackSettings = newActiveSession.settings,
            preferredCurrentYear = newActiveSession.year
        )
        return MultiYearWorkspaceState(
            currentAcademicYear = newActiveSession.year,
            selectedAcademicYear = newActiveSession.year,
            sessions = sorted
        )
    }

    fun recordLeaverInState(
        state: MultiYearWorkspaceState,
        year: String,
        leaver: ArchivedStudentRecord,
        removeFromActive: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<MultiYearWorkspaceState, AcademicYearSession?> {
        val key = canonicalYearKey(year)
        val idx = state.sessions.indexOfFirst { canonicalYearKey(it.year) == key }
        if (idx < 0) return state to null
        val target = state.sessions[idx]
        val nextStudents = if (removeFromActive) {
            target.students.filterNot { it.id == leaver.student.id }
        } else {
            target.students
        }
        val nextLeavers = (target.archivedLeavers.filterNot {
            it.student.id == leaver.student.id && isSameYear(it.exitYear, leaver.exitYear)
        } + leaver)
        val updatedSess = target.copy(
            students = nextStudents,
            archivedLeavers = nextLeavers,
            updatedAtMs = nowMs
        )
        val nextSessions = state.sessions.toMutableList().apply { set(idx, updatedSess) }
        return state.copy(sessions = nextSessions) to updatedSess
    }

    fun restoreLeaverInState(
        state: MultiYearWorkspaceState,
        exitYear: String,
        studentId: String,
        targetCls: Int,
        targetRoll: Int,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<MultiYearWorkspaceState, Student?> {
        val exitKey = canonicalYearKey(exitYear)
        val srcIdx = state.sessions.indexOfFirst { canonicalYearKey(it.year) == exitKey }
        if (srcIdx < 0) return state to null
        val srcSession = state.sessions[srcIdx]
        val leaver = srcSession.archivedLeavers.firstOrNull { it.student.id == studentId } ?: return state to null

        val activeKey = canonicalYearKey(state.selectedAcademicYear.ifBlank { state.currentAcademicYear })
        val dstIdx = state.sessions.indexOfFirst { canonicalYearKey(it.year) == activeKey }.takeIf { it >= 0 } ?: srcIdx

        val restoredStudent = if (dstIdx == srcIdx) {
            leaver.student.copy(cls = targetCls, roll = targetRoll)
        } else {
            sanitizeStudentForFreshYear(
                source = leaver.student,
                targetCls = targetCls,
                newRoll = targetRoll,
                promoStatus = PROMO_STATUS_NEW,
                sourceYear = exitYear,
                meritRank = 0
            )
        }

        val nextSessions = state.sessions.toMutableList()
        nextSessions[srcIdx] = nextSessions[srcIdx].copy(
            archivedLeavers = nextSessions[srcIdx].archivedLeavers.filterNot { it.student.id == studentId },
            updatedAtMs = nowMs
        )
        val dstSession = nextSessions[dstIdx]
        val mergedDst = (dstSession.students.filterNot { it.id == studentId } + restoredStudent)
            .sortedWith(compareBy({ it.cls }, { it.roll }))
        nextSessions[dstIdx] = dstSession.copy(students = mergedDst, updatedAtMs = nowMs)

        return state.copy(sessions = nextSessions) to restoredStudent
    }
}
