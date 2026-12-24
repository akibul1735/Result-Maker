package com.kgps.result

import com.kgps.result.cloud.StudentSyncMeta
import java.util.Calendar
import java.util.TimeZone

enum class RollChangeStatus(
    val code: String,
    val labelBn: String,
    val shortBn: String
) {
    PROMOTED(PROMO_STATUS_PROMOTED, "প্রমোশন", "প্রমোশন"),
    REPEATER(PROMO_STATUS_REPEATER, "রিপিটার", "রিপিটার"),
    NEW(PROMO_STATUS_NEW, "নতুন ভর্তি", "নতুন"),
    TRANSFERRED(PROMO_STATUS_TRANSFERRED, "অন্যত্র", "অন্যত্র"),
    HOLD(PROMO_STATUS_HOLD, "Hold (সিদ্ধান্ত বাকি)", "Hold");

    val assignsNewActiveRoll: Boolean
        get() = this == PROMOTED || this == REPEATER || this == NEW

    companion object {
        fun fromCode(raw: String?): RollChangeStatus? =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) }
    }
}

data class RollChangeDraftRow(
    val student: Student,
    val sourceCls: Int,
    val initialStatus: RollChangeStatus,
    val status: RollChangeStatus,
    val initialTargetCls: Int?,
    val targetCls: Int?,
    val finalMeritRank: Int,
    val isJointRank: Boolean,
    val hasExamData: Boolean,
    val isPassedByResult: Boolean,
    val repeaterSerial: Int,
    val initialAdmissionDate: String,
    val admissionDate: String,
    val admissionSortMillis: Long,
    val initialNote: String,
    val note: String,
    val suggestedRoll: Int?,
    val manualRollOverride: Int? = null
) {
    val effectiveRoll: Int
        get() = if (!status.assignsNewActiveRoll || targetCls == null || targetCls <= 0) {
            student.roll
        } else {
            (manualRollOverride ?: suggestedRoll ?: student.roll).coerceAtLeast(0)
        }

    val isModified: Boolean
        get() {
            val rollChanged = status.assignsNewActiveRoll &&
                targetCls != null &&
                targetCls > 0 &&
                effectiveRoll > 0 &&
                effectiveRoll != student.roll
            val clsChanged = status.assignsNewActiveRoll &&
                targetCls != null &&
                targetCls > 0 &&
                targetCls != sourceCls
            val statusChanged = status != initialStatus
            val noteChanged = note.trim() != initialNote.trim()
            val admChanged = admissionDate.trim() != initialAdmissionDate.trim()
            return rollChanged || clsChanged || statusChanged || noteChanged || admChanged
        }
}

object RollAssignmentPlanner {

    fun maxExistingRoll(classStudents: List<Student>): Int =
        classStudents.maxOfOrNull { it.roll } ?: 0

    fun sortForRollManager(
        classStudents: List<Student>,
        syncMeta: Map<String, StudentSyncMeta> = emptyMap()
    ): List<Student> =
        classStudents.sortedWith(
            compareBy<Student> { it.roll <= 0 }
                .thenBy { if (it.roll > 0) it.roll else Int.MAX_VALUE }
                .thenBy { st ->
                    parseAdmissionSortMillis(st, syncMeta[st.id])
                }
                .thenBy { it.name.trim() }
        )

    fun parseAdmissionSortMillis(
        student: Student,
        syncMeta: StudentSyncMeta? = null,
        explicitDateOverride: String? = null
    ): Long {
        val audit = StudentAuditHelper.resolveDisplay(student, syncMeta)
        val rawDate = (explicitDateOverride ?: student.x[X_KEY_ADMISSION_DATE] ?: audit.admissionDateBn).trim()
        val parsedDate = StudentProfileHelper.parseDateTriple(rawDate)
        val rawTimestamp = audit.admissionMillis

        if (parsedDate != null) {
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(parsedDate.year, parsedDate.month - 1, parsedDate.day, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val dateStartUtc = cal.timeInMillis
            // Preserve exact time-of-day ordering when timestamp is recorded on the same day or close to it.
            val timeOfDayOffset = if (rawTimestamp != null && rawTimestamp > 0L) {
                val tsCal = Calendar.getInstance(TimeZone.getDefault()).apply { timeInMillis = rawTimestamp }
                val sameDay = tsCal.get(Calendar.YEAR) == parsedDate.year &&
                    (tsCal.get(Calendar.MONTH) + 1) == parsedDate.month &&
                    tsCal.get(Calendar.DAY_OF_MONTH) == parsedDate.day
                if (sameDay) {
                    (tsCal.get(Calendar.HOUR_OF_DAY) * 3_600_000L) +
                        (tsCal.get(Calendar.MINUTE) * 60_000L) +
                        (tsCal.get(Calendar.SECOND) * 1_000L) +
                        tsCal.get(Calendar.MILLISECOND)
                } else {
                    0L
                }
            } else {
                0L
            }
            return dateStartUtc + timeOfDayOffset
        }

        return rawTimestamp ?: Long.MAX_VALUE
    }

    fun autoAssignAfterMax(
        classStudents: List<Student>,
        currentRolls: Map<String, Int>,
        syncMeta: Map<String, StudentSyncMeta> = emptyMap()
    ): Map<String, Int> {
        val nextMap = LinkedHashMap<String, Int>(classStudents.size)
        var maxRoll = 0
        classStudents.forEach { st ->
            val r = (currentRolls[st.id] ?: st.roll).coerceIn(0, 9999)
            nextMap[st.id] = r
            if (r > maxRoll) maxRoll = r
        }

        val rolllessOrdered = classStudents
            .filter { (nextMap[it.id] ?: 0) <= 0 }
            .sortedWith(
                compareBy<Student> { st ->
                    parseAdmissionSortMillis(st, syncMeta[st.id])
                }.thenBy { it.name.trim() }
            )

        var cursor = maxRoll + 1
        rolllessOrdered.forEach { st ->
            nextMap[st.id] = cursor.coerceAtMost(9999)
            cursor++
        }
        return nextMap
    }

    fun defaultTargetClassForStatus(
        sourceCls: Int,
        status: RollChangeStatus,
        settings: Settings
    ): Int? = when (status) {
        RollChangeStatus.PROMOTED -> {
            if (sourceCls <= 0) PRE_PRIMARY_CLASS_ID
            else AcademicYearEngine.nextStandardClassAfter(sourceCls, settings)
        }
        RollChangeStatus.REPEATER,
        RollChangeStatus.NEW,
        RollChangeStatus.TRANSFERRED,
        RollChangeStatus.HOLD -> sourceCls.takeIf { it > 0 }
    }

    fun buildInitialDraftRows(
        allStudents: List<Student>,
        settings: Settings,
        syncMeta: Map<String, StudentSyncMeta> = emptyMap(),
        clearExistingRollsInPreview: Boolean = false
    ): List<RollChangeDraftRow> {
        val byClass = allStudents.groupBy { it.cls }
        val draft = ArrayList<RollChangeDraftRow>(allStudents.size)

        val classOrder = activeClassIds(settings)
        val extraClasses = byClass.keys.filter { it !in classOrder }.sorted()
        val orderedClasses = (classOrder + extraClasses).filter { byClass.containsKey(it) }

        orderedClasses.forEach { cls ->
            val clsStudents = byClass[cls].orEmpty()
                .sortedWith(compareBy({ it.roll <= 0 }, { if (it.roll > 0) it.roll else Int.MAX_VALUE }, { it.id }))
            val rankedList = if (cls > 0) {
                ResultRulesEngine.rankClassStudents(
                    classStudents = clsStudents,
                    rules = settings.resultRules,
                    scopedTerm = 0,
                    settings = settings
                )
            } else {
                emptyList()
            }
            val rankedById = rankedList.associateBy { it.student.id }

            clsStudents.forEach { st ->
                val ranked = rankedById[st.id]
                val eval = ranked?.eval
                val hasData = eval?.hasAnyData == true
                val isPassed = eval?.isPromoted == true
                val meritRank = if (hasData && (ranked?.rank ?: 0) > 0) ranked?.rank ?: 0 else 0

                val savedStatus = RollChangeStatus.fromCode(st.x[X_KEY_PROMO_STATUS])
                val resolvedStatus = when {
                    savedStatus != null -> savedStatus
                    st.roll <= 0 -> RollChangeStatus.NEW
                    hasData && !isPassed -> RollChangeStatus.REPEATER
                    else -> RollChangeStatus.PROMOTED
                }
                val targetCls = defaultTargetClassForStatus(cls, resolvedStatus, settings)
                val audit = StudentAuditHelper.resolveDisplay(st, syncMeta[st.id])
                val admDate = (st.x[X_KEY_ADMISSION_DATE] ?: audit.admissionDateBn).trim()
                val admMillis = parseAdmissionSortMillis(st, syncMeta[st.id], admDate)
                val savedNote = st.x[X_KEY_PROMO_NOTE].orEmpty().trim()
                val repSerial = if (st.roll > 0) st.roll else 9999

                draft += RollChangeDraftRow(
                    student = st,
                    sourceCls = cls,
                    initialStatus = savedStatus ?: resolvedStatus,
                    status = resolvedStatus,
                    initialTargetCls = targetCls,
                    targetCls = targetCls,
                    finalMeritRank = meritRank,
                    isJointRank = ranked?.isJointRank == true,
                    hasExamData = hasData,
                    isPassedByResult = isPassed,
                    repeaterSerial = repSerial,
                    initialAdmissionDate = admDate,
                    admissionDate = admDate,
                    admissionSortMillis = admMillis,
                    initialNote = savedNote,
                    note = savedNote,
                    suggestedRoll = if (clearExistingRollsInPreview) null else st.roll.takeIf { it > 0 },
                    manualRollOverride = null
                )
            }
        }

        return recomputeSuggestedRolls(draft, clearManualOverrides = true)
    }

    /**
     * Exact 3-tier roll order for every target class:
     * 1. Promoted students (by final exam merit rank ascending)
     * 2. Repeaters (after promoted students, in serial order)
     * 3. New Admissions (after repeaters, by admission date/time FCFS)
     * Transferred and Hold students are never deleted and do not compete for active new rolls.
     */
    fun recomputeSuggestedRolls(
        rows: List<RollChangeDraftRow>,
        clearManualOverrides: Boolean = false
    ): List<RollChangeDraftRow> {
        val working = if (clearManualOverrides) {
            rows.map { it.copy(manualRollOverride = null) }
        } else {
            rows
        }

        val activeByTarget = linkedMapOf<Int, MutableList<RollChangeDraftRow>>()
        working.forEach { row ->
            val tgt = row.targetCls
            if (row.status.assignsNewActiveRoll && tgt != null && tgt > 0) {
                activeByTarget.getOrPut(tgt) { mutableListOf() }.add(row)
            }
        }

        val assignedById = HashMap<String, Int>(working.size)
        activeByTarget.forEach { (_, cohort) ->
            val ordered = sortTargetClassCohort(cohort)
            val usedRolls = mutableSetOf<Int>()

            // Reserve valid explicit manual overrides first
            ordered.forEach { row ->
                val manual = row.manualRollOverride?.takeIf { it > 0 }
                if (manual != null) {
                    assignedById[row.student.id] = manual
                    usedRolls.add(manual)
                }
            }

            var cursor = 1
            ordered.forEach { row ->
                if (!assignedById.containsKey(row.student.id)) {
                    while (cursor in usedRolls) cursor++
                    assignedById[row.student.id] = cursor.coerceAtMost(9999)
                    usedRolls.add(cursor)
                    cursor++
                }
            }
        }

        return working.map { row ->
            if (!row.status.assignsNewActiveRoll || row.targetCls == null || row.targetCls <= 0) {
                row.copy(suggestedRoll = null)
            } else {
                row.copy(suggestedRoll = assignedById[row.student.id])
            }
        }
    }

    fun sortTargetClassCohort(cohort: List<RollChangeDraftRow>): List<RollChangeDraftRow> {
        val promoted = cohort.filter { it.status == RollChangeStatus.PROMOTED }
            .sortedWith(
                compareBy<RollChangeDraftRow>(
                    { if (it.finalMeritRank > 0) 0 else 1 },
                    { if (it.finalMeritRank > 0) it.finalMeritRank else Int.MAX_VALUE },
                    { it.student.roll.takeIf { r -> r > 0 } ?: Int.MAX_VALUE },
                    { it.admissionSortMillis },
                    { it.student.name.trim() },
                    { it.student.id }
                )
            )

        val repeaters = cohort.filter { it.status == RollChangeStatus.REPEATER }
            .sortedWith(
                compareBy<RollChangeDraftRow>(
                    { if (it.repeaterSerial > 0) it.repeaterSerial else Int.MAX_VALUE },
                    { it.student.roll.takeIf { r -> r > 0 } ?: Int.MAX_VALUE },
                    { it.admissionSortMillis },
                    { it.student.name.trim() },
                    { it.student.id }
                )
            )

        val newAdmissions = cohort.filter { it.status == RollChangeStatus.NEW }
            .sortedWith(
                compareBy<RollChangeDraftRow>(
                    { it.admissionSortMillis },
                    { it.student.roll.takeIf { r -> r > 0 } ?: Int.MAX_VALUE },
                    { it.student.name.trim() },
                    { it.student.id }
                )
            )

        return promoted + repeaters + newAdmissions
    }

    fun findTargetClassDuplicateRolls(
        rows: List<RollChangeDraftRow>
    ): Map<Int, Map<Int, List<RollChangeDraftRow>>> {
        val result = linkedMapOf<Int, Map<Int, List<RollChangeDraftRow>>>()
        val byTarget = rows
            .filter { it.status.assignsNewActiveRoll && it.targetCls != null && it.targetCls > 0 }
            .groupBy { it.targetCls!! }

        byTarget.forEach { (tgtCls, cohort) ->
            val byRoll = linkedMapOf<Int, MutableList<RollChangeDraftRow>>()
            cohort.forEach { row ->
                val r = row.effectiveRoll
                if (r > 0) {
                    byRoll.getOrPut(r) { mutableListOf() }.add(row)
                }
            }
            val dups = byRoll.filterValues { it.size > 1 }
            if (dups.isNotEmpty()) {
                result[tgtCls] = dups
            }
        }
        return result
    }

    fun buildShortRuleNoteBn(
        row: RollChangeDraftRow,
        settings: Settings
    ): String {
        val customNote = row.note.trim()
        val baseNote = when (row.status) {
            RollChangeStatus.PROMOTED -> {
                val tgt = row.targetCls
                if (tgt == null || tgt <= 0) {
                    "৫ম সমাপ্ত · প্রাক্তন হিসেবে সংরক্ষিত (রোল মুছে যাবে না)"
                } else {
                    val rankText = if (row.finalMeritRank > 0) {
                        val joint = if (row.isJointRank) " (যৌথ)" else ""
                        "ফাইনাল মেধাক্রম ${bn(row.finalMeritRank.toString())}$joint"
                    } else {
                        "ফাইনাল ফল নেই · আগের ক্রম"
                    }
                    "$rankText → ${classNameBn(tgt, settings)} শ্রেণিতে রোল ${bn(row.effectiveRoll.toString())}"
                }
            }
            RollChangeStatus.REPEATER -> {
                val clsLabel = row.targetCls?.let { "${classNameBn(it, settings)} শ্রেণিতে " }.orEmpty()
                "প্রমোশনকৃতদের পরে · সিরিয়াল ${bn(row.repeaterSerial.toString())} → ${clsLabel}রোল ${bn(row.effectiveRoll.toString())}"
            }
            RollChangeStatus.NEW -> {
                val datePart = row.admissionDate.ifBlank { "তারিখ নেই" }
                "ভর্তির তারিখ: $datePart (আগে আসলে আগে) → রোল ${bn(row.effectiveRoll.toString())}"
            }
            RollChangeStatus.TRANSFERRED -> {
                "অন্যত্র · কোনো রোল বা তথ্য মুছে ফেলা হবে না"
            }
            RollChangeStatus.HOLD -> {
                "সিদ্ধান্ত বাকি · পূর্বের রোল ও তথ্য সংরক্ষিত"
            }
        }
        return if (customNote.isNotBlank()) "$baseNote · $customNote" else baseNote
    }

    fun applyRollChangeDecisions(
        allStudents: List<Student>,
        rows: List<RollChangeDraftRow>,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<List<Student>, Int> {
        val rowById = rows.associateBy { it.student.id }
        var changedCount = 0
        val updated = allStudents.map { st ->
            val row = rowById[st.id] ?: return@map st
            val nextX = st.x.toMutableMap()
            nextX[X_KEY_PROMO_STATUS] = row.status.code

            val trimmedNote = row.note.trim()
            if (trimmedNote.isNotEmpty()) {
                nextX[X_KEY_PROMO_NOTE] = trimmedNote
            } else {
                nextX.remove(X_KEY_PROMO_NOTE)
            }

            val trimmedAdmDate = row.admissionDate.trim()
            if (trimmedAdmDate.isNotEmpty()) {
                nextX[X_KEY_ADMISSION_DATE] = trimmedAdmDate
            }

            // Preserve previous snapshot when class or roll changes (never delete anything).
            val targetCls = if (row.status.assignsNewActiveRoll && row.targetCls != null && row.targetCls > 0) {
                row.targetCls
            } else {
                st.cls
            }
            val targetRoll = if (row.status.assignsNewActiveRoll && row.targetCls != null && row.targetCls > 0 && row.effectiveRoll > 0) {
                row.effectiveRoll
            } else {
                st.roll // Keep previous roll intact for Transferred / Hold / Top-class alumni
            }

            if (targetCls != st.cls || targetRoll != st.roll) {
                nextX[X_KEY_PROMO_PREV_CLS] = st.cls.toString()
                nextX[X_KEY_PROMO_PREV_ROLL] = st.roll.toString()
                if (row.finalMeritRank > 0) {
                    nextX[X_KEY_PROMO_PREV_RANK] = row.finalMeritRank.toString()
                }
            }

            val candidate = st.copy(
                cls = targetCls,
                roll = targetRoll,
                x = nextX
            )
            if (candidate == st) {
                st
            } else {
                changedCount++
                StudentAuditHelper.stampForSave(
                    candidate = candidate,
                    existing = st,
                    canManageStudents = true,
                    nowMillis = nowMillis
                )
            }
        }
        return updated to changedCount
    }

    fun findDuplicateRolls(
        classStudents: List<Student>,
        draftRolls: Map<String, Int>
    ): Map<Int, List<Student>> {
        val byRoll = LinkedHashMap<Int, MutableList<Student>>()
        classStudents.forEach { st ->
            val roll = (draftRolls[st.id] ?: st.roll).coerceIn(0, 9999)
            if (roll > 0) {
                byRoll.getOrPut(roll) { mutableListOf() }.add(st)
            }
        }
        return byRoll.filterValues { it.size > 1 }
    }

    fun applyRollUpdates(
        allStudents: List<Student>,
        cls: Int,
        draftRolls: Map<String, Int>,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<List<Student>, Int> {
        var changedCount = 0
        val updated = allStudents.map { st ->
            if (st.cls != cls) {
                st
            } else {
                val targetRoll = if (cls <= 0) 0 else (draftRolls[st.id] ?: st.roll).coerceIn(0, 9999)
                if (targetRoll == st.roll || targetRoll <= 0) {
                    st
                } else {
                    changedCount++
                    val candidate = st.copy(roll = targetRoll)
                    StudentAuditHelper.stampForSave(
                        candidate = candidate,
                        existing = st,
                        canManageStudents = true,
                        nowMillis = nowMillis
                    )
                }
            }
        }
        return updated to changedCount
    }
}
