package com.kgps.result.ai

import com.kgps.result.BlankSheetCatalog
import com.kgps.result.RELIGIONS
import com.kgps.result.Repo
import com.kgps.result.SavedCustomFormRecord
import com.kgps.result.SavedCustomFormRow
import com.kgps.result.SavedFormColumn
import com.kgps.result.Student
import com.kgps.result.absKey
import com.kgps.result.createEmptyStudent
import com.kgps.result.fromBn
import com.kgps.result.isAbsentToken
import com.kgps.result.isCompAbsent
import com.kgps.result.mk
import com.kgps.result.parseMarkNumberOrNull
import com.kgps.result.subjectsFor

data class ScannedRowMergeResult(
    val candidate: Student,
    val newlyFilledCount: Int,
    val changed: Boolean
)

data class CustomFormMergeResult(
    val record: SavedCustomFormRecord,
    val newlyFilledCells: Int,
    val addedRows: Int
)

object ScannedSheetMergeHelper {

    fun applyScannedRowToStudent(
        base: Student,
        isExistingStudent: Boolean,
        row: ScannedStudentRow,
        sheet: ExtractedClassSheet,
        cls: Int,
        term: Int,
        subKey: String,
        canManageStudents: Boolean,
        canEditAttendance: Boolean,
        onlyFillEmptyCells: Boolean
    ): ScannedRowMergeResult {
        val nextM = base.m.toMutableMap()
        val nextX = base.x.toMutableMap()
        val subDef = subjectsFor(cls, RELIGIONS.first()).find { it.key == subKey }
        val compKeys = subDef?.comps?.map { it.key } ?: emptyList()
        val hasWritten = (subDef?.written ?: 0) > 0
        val isArt = compKeys == listOf("TOTAL") && !hasWritten

        val saveContinuous = sheet.scope != ClassSheetImportScope.WR_ONLY
        val saveWritten = sheet.scope != ClassSheetImportScope.CONT_ONLY

        var newlyFilledCount = 0

        fun putMarkIfAllowed(key: String, value: Double) {
            val prev = nextM[key]
            if (onlyFillEmptyCells) {
                if (prev == null) {
                    nextM[key] = value
                    newlyFilledCount++
                }
            } else {
                if (prev == null) newlyFilledCount++
                nextM[key] = value
            }
        }

        fun removeMarkIfAllowed(key: String) {
            if (!onlyFillEmptyCells) {
                nextM.remove(key)
            }
        }

        fun putTraitIfAllowed(key: String, value: String) {
            val existing = nextX[key]
            if (onlyFillEmptyCells) {
                if (existing.isNullOrBlank()) {
                    nextX[key] = value
                    newlyFilledCount++
                }
            } else {
                if (existing.isNullOrBlank()) newlyFilledCount++
                nextX[key] = value
            }
        }

        fun markAbsentIfAllowed(compType: String, targetTerm: Int) {
            if (subDef == null) return
            val aKey = absKey(subKey, targetTerm, compType)
            val hasExistingMark = if (compType == "WR") {
                base.m.containsKey(mk(subKey, targetTerm, "WR")) ||
                    base.m.containsKey(mk(subKey, targetTerm, "TOTAL"))
            } else {
                compKeys.any { base.m.containsKey(mk(subKey, targetTerm, it)) } ||
                    base.m.containsKey(mk(subKey, targetTerm, "CONT")) ||
                    base.m.containsKey(mk(subKey, targetTerm, "TOTAL"))
            }
            val alreadyAbsent = base.isCompAbsent(subKey, targetTerm, compType)
            if (onlyFillEmptyCells && (hasExistingMark || alreadyAbsent)) return
            if (!alreadyAbsent) newlyFilledCount++
            nextX[aKey] = "1"
            if (!onlyFillEmptyCells) {
                if (compType == "WR") {
                    nextM.remove(mk(subKey, targetTerm, "WR"))
                } else {
                    (compKeys + listOf("CONT", "TOTAL")).forEach { nextM.remove(mk(subKey, targetTerm, it)) }
                }
            }
        }

        fun clearAbsentIfNumeric(compType: String, targetTerm: Int) {
            if (!onlyFillEmptyCells) {
                nextX.remove(absKey(subKey, targetTerm, compType))
            }
        }

        when (sheet.sheetKind) {
            ClassSheetKind.ATTENDANCE_TRAITS -> {
                (1..3).forEach { t ->
                    val rowDays = row.traitValues["DAYS_$t"]?.trim().orEmpty()
                        .let { fromBn(it).filter { c -> c.isDigit() } }
                    val rowPres = row.traitValues["PRES_$t"]?.trim().orEmpty()
                        .let { fromBn(it).filter { c -> c.isDigit() } }
                    val rowAct = row.traitValues["ACT_$t"]?.trim().orEmpty()
                        .takeUnless { Repo.isBlankOrDashPlaceholder(it) }
                        ?.let { ScanConstraintSolver.normalizeTraitCode(it) }.orEmpty()
                    val rowDisc = row.traitValues["DISC_$t"]?.trim().orEmpty()
                        .takeUnless { Repo.isBlankOrDashPlaceholder(it) }
                        ?.let { ScanConstraintSolver.normalizeTraitCode(it) }.orEmpty()
                    val rowCond = row.traitValues["COND_$t"]?.trim().orEmpty()
                        .takeUnless { Repo.isBlankOrDashPlaceholder(it) }
                        ?.let { ScanConstraintSolver.normalizeTraitCode(it) }.orEmpty()
                    val rowRem = row.traitValues["REM_$t"]?.trim().orEmpty()
                        .takeUnless { Repo.isBlankOrDashPlaceholder(it) }.orEmpty()
                    val sharedDays = sheet.sharedWorkingDaysByTerm[t]?.trim().orEmpty()
                        .let { fromBn(it).filter { c -> c.isDigit() } }

                    val hasTermActivity = rowDays.isNotEmpty() || rowPres.isNotEmpty() ||
                        rowAct.isNotEmpty() || rowDisc.isNotEmpty() || rowCond.isNotEmpty() || rowRem.isNotEmpty()

                    if (rowDays.isNotEmpty()) {
                        putTraitIfAllowed("DAYS_$t", rowDays)
                    } else if (hasTermActivity && sharedDays.isNotEmpty()) {
                        putTraitIfAllowed("DAYS_$t", sharedDays)
                    }
                    if (rowPres.isNotEmpty()) putTraitIfAllowed("PRES_$t", rowPres)
                    if (rowAct.isNotEmpty()) putTraitIfAllowed("ACT_$t", rowAct)
                    if (rowDisc.isNotEmpty()) putTraitIfAllowed("DISC_$t", rowDisc)
                    if (rowCond.isNotEmpty()) putTraitIfAllowed("COND_$t", rowCond)
                    if (rowRem.isNotEmpty()) putTraitIfAllowed("REM_$t", rowRem)
                }
                if (row.remark.isNotBlank() && !Repo.isBlankOrDashPlaceholder(row.remark) && row.traitValues["REM_$term"].isNullOrBlank()) {
                    putTraitIfAllowed("REM_$term", row.remark.trim())
                }
            }

            ClassSheetKind.THREE_TERM_MARKS -> {
                (1..3).forEach { t ->
                    val rawCont = row.marksText["T${t}_CONT"]?.trim().orEmpty().takeUnless { Repo.isBlankOrDashPlaceholder(it) }.orEmpty()
                    val rawWr = row.marksText["T${t}_WR"]?.trim().orEmpty().takeUnless { Repo.isBlankOrDashPlaceholder(it) }.orEmpty()
                    val rawTot = row.marksText["T${t}_TOTAL"]?.trim().orEmpty().takeUnless { Repo.isBlankOrDashPlaceholder(it) }.orEmpty()
                    if (rawCont.isEmpty() && rawWr.isEmpty() && rawTot.isEmpty()) return@forEach

                    val existingHasBreakdown = compKeys.any { base.m.containsKey(mk(subKey, t, it)) }
                    val existingHasCont = existingHasBreakdown || base.m.containsKey(mk(subKey, t, "CONT")) || base.isCompAbsent(subKey, t, "CONT")
                    val existingHasWr = base.m.containsKey(mk(subKey, t, "WR")) || base.isCompAbsent(subKey, t, "WR")
                    val existingHasTot = base.m.containsKey(mk(subKey, t, "TOTAL"))

                    if (isArt) {
                        if (isAbsentToken(rawTot)) {
                            markAbsentIfAllowed("CONT", t)
                        } else {
                            parseMarkNumberOrNull(rawTot)?.let { d ->
                                putMarkIfAllowed(mk(subKey, t, "TOTAL"), d)
                                clearAbsentIfNumeric("CONT", t)
                            }
                        }
                    } else if (!hasWritten) {
                        val chosen = rawCont.ifEmpty { rawTot }
                        if (isAbsentToken(chosen)) {
                            markAbsentIfAllowed("CONT", t)
                        } else {
                            compKeys.forEach { removeMarkIfAllowed(mk(subKey, t, it)) }
                            parseMarkNumberOrNull(chosen)?.let { d ->
                                if (!onlyFillEmptyCells || (!existingHasCont && !existingHasTot)) {
                                    putMarkIfAllowed(mk(subKey, t, "CONT"), d)
                                    clearAbsentIfNumeric("CONT", t)
                                }
                                removeMarkIfAllowed(mk(subKey, t, "TOTAL"))
                            }
                        }
                    } else if (rawCont.isNotEmpty() || rawWr.isNotEmpty()) {
                        if (rawCont.isNotEmpty()) {
                            if (isAbsentToken(rawCont)) {
                                markAbsentIfAllowed("CONT", t)
                            } else {
                                compKeys.forEach { removeMarkIfAllowed(mk(subKey, t, it)) }
                                parseMarkNumberOrNull(rawCont)?.let { d ->
                                    if (!onlyFillEmptyCells || (!existingHasCont && !existingHasTot)) {
                                        putMarkIfAllowed(mk(subKey, t, "CONT"), d)
                                        clearAbsentIfNumeric("CONT", t)
                                    }
                                }
                            }
                        }
                        if (rawWr.isNotEmpty()) {
                            if (isAbsentToken(rawWr)) {
                                markAbsentIfAllowed("WR", t)
                            } else {
                                parseMarkNumberOrNull(rawWr)?.let { d ->
                                    if (!onlyFillEmptyCells || (!existingHasWr && !existingHasTot)) {
                                        putMarkIfAllowed(mk(subKey, t, "WR"), d)
                                        clearAbsentIfNumeric("WR", t)
                                    }
                                }
                            }
                        }
                        removeMarkIfAllowed(mk(subKey, t, "TOTAL"))
                    } else if (rawTot.isNotEmpty()) {
                        if (isAbsentToken(rawTot)) {
                            markAbsentIfAllowed("CONT", t)
                            if (hasWritten) markAbsentIfAllowed("WR", t)
                        } else {
                            compKeys.forEach { removeMarkIfAllowed(mk(subKey, t, it)) }
                            removeMarkIfAllowed(mk(subKey, t, "CONT"))
                            removeMarkIfAllowed(mk(subKey, t, "WR"))
                            parseMarkNumberOrNull(rawTot)?.let { d ->
                                if (!onlyFillEmptyCells || (!existingHasCont && !existingHasWr && !existingHasTot)) {
                                    putMarkIfAllowed(mk(subKey, t, "TOTAL"), d)
                                    clearAbsentIfNumeric("CONT", t)
                                    if (hasWritten) clearAbsentIfNumeric("WR", t)
                                }
                            }
                        }
                    }
                }
                if (row.remark.isNotBlank() && !Repo.isBlankOrDashPlaceholder(row.remark) && canEditAttendance) {
                    putTraitIfAllowed("REM_$term", row.remark.trim())
                }
            }

            ClassSheetKind.MONTHLY_ATTENDANCE, ClassSheetKind.CUSTOM_FORM -> Unit

            ClassSheetKind.SINGLE_TERM_MARKS -> {
                val cleanContRaw = row.sheetContinuousTotal?.trim().orEmpty().takeUnless { Repo.isBlankOrDashPlaceholder(it) }.orEmpty()
                val cleanGrandRaw = row.sheetGrandTotal?.trim().orEmpty().takeUnless { Repo.isBlankOrDashPlaceholder(it) }.orEmpty()
                val cleanWrRaw = row.marksText["WR"]?.trim().orEmpty().takeUnless { Repo.isBlankOrDashPlaceholder(it) }.orEmpty()

                val hasBreakdown = compKeys.any { ck ->
                    val raw = row.marksText[ck]?.trim().orEmpty()
                    raw.isNotEmpty() && !Repo.isBlankOrDashPlaceholder(raw)
                }
                val isGrandTotalOnly = !isArt &&
                    !hasBreakdown &&
                    cleanContRaw.isEmpty() &&
                    cleanWrRaw.isEmpty() &&
                    cleanGrandRaw.isNotEmpty() &&
                    sheet.scope == ClassSheetImportScope.BOTH

                val existingHasBreakdown = compKeys.any { base.m.containsKey(mk(subKey, term, it)) }
                val existingHasCont = existingHasBreakdown || base.m.containsKey(mk(subKey, term, "CONT")) || base.isCompAbsent(subKey, term, "CONT")
                val existingHasWr = base.m.containsKey(mk(subKey, term, "WR")) || base.isCompAbsent(subKey, term, "WR")
                val existingHasTot = base.m.containsKey(mk(subKey, term, "TOTAL"))

                if (isGrandTotalOnly) {
                    if (isAbsentToken(cleanGrandRaw)) {
                        markAbsentIfAllowed("CONT", term)
                        if (hasWritten) markAbsentIfAllowed("WR", term)
                    } else {
                        compKeys.forEach { removeMarkIfAllowed(mk(subKey, term, it)) }
                        removeMarkIfAllowed(mk(subKey, term, "CONT"))
                        removeMarkIfAllowed(mk(subKey, term, "WR"))
                        parseMarkNumberOrNull(cleanGrandRaw)?.let { d ->
                            if (!onlyFillEmptyCells || (!existingHasCont && !existingHasWr && !existingHasTot)) {
                                putMarkIfAllowed(mk(subKey, term, "TOTAL"), d)
                                clearAbsentIfNumeric("CONT", term)
                                if (hasWritten) clearAbsentIfNumeric("WR", term)
                            }
                        }
                    }
                } else {
                    if (saveContinuous) {
                        if (isArt) {
                            val totalRaw = row.marksText["TOTAL"]?.trim().orEmpty()
                                .takeUnless { Repo.isBlankOrDashPlaceholder(it) }
                                ?.ifEmpty { cleanGrandRaw }
                                ?: cleanGrandRaw
                            val fullKey = mk(subKey, term, "TOTAL")
                            if (totalRaw.isEmpty()) {
                                removeMarkIfAllowed(fullKey)
                            } else if (isAbsentToken(totalRaw)) {
                                markAbsentIfAllowed("CONT", term)
                            } else {
                                parseMarkNumberOrNull(totalRaw)?.let { d ->
                                    putMarkIfAllowed(fullKey, d)
                                    clearAbsentIfNumeric("CONT", term)
                                }
                            }
                        } else if (hasBreakdown) {
                            val canFillComps = !onlyFillEmptyCells ||
                                (!base.m.containsKey(mk(subKey, term, "CONT")) && !existingHasTot && !base.isCompAbsent(subKey, term, "CONT"))
                            val compRawList = compKeys.map { ck ->
                                ck to row.marksText[ck]?.trim().orEmpty().takeUnless { Repo.isBlankOrDashPlaceholder(it) }.orEmpty()
                            }
                            val allAbsentOrBlank = compRawList.any { isAbsentToken(it.second) } &&
                                compRawList.none { it.second.isNotEmpty() && !isAbsentToken(it.second) }
                            if (allAbsentOrBlank) {
                                markAbsentIfAllowed("CONT", term)
                            } else {
                                removeMarkIfAllowed(mk(subKey, term, "CONT"))
                                removeMarkIfAllowed(mk(subKey, term, "TOTAL"))
                                compRawList.forEach { (compKey, raw) ->
                                    val fullKey = mk(subKey, term, compKey)
                                    if (raw.isEmpty() || isAbsentToken(raw)) {
                                        removeMarkIfAllowed(fullKey)
                                    } else if (canFillComps) {
                                        parseMarkNumberOrNull(raw)?.let { d ->
                                            putMarkIfAllowed(fullKey, d)
                                            clearAbsentIfNumeric("CONT", term)
                                        }
                                    }
                                }
                            }
                        } else {
                            val rawCont = cleanContRaw.ifEmpty { if (!hasWritten) cleanGrandRaw else "" }
                            val contKey = mk(subKey, term, "CONT")
                            if (rawCont.isEmpty()) {
                                removeMarkIfAllowed(contKey)
                            } else if (isAbsentToken(rawCont)) {
                                markAbsentIfAllowed("CONT", term)
                            } else if (!onlyFillEmptyCells || (!existingHasCont && !existingHasTot)) {
                                compKeys.forEach { removeMarkIfAllowed(mk(subKey, term, it)) }
                                removeMarkIfAllowed(mk(subKey, term, "TOTAL"))
                                parseMarkNumberOrNull(rawCont)?.let { d ->
                                    putMarkIfAllowed(contKey, d)
                                    clearAbsentIfNumeric("CONT", term)
                                }
                            }
                        }
                    }

                    if (hasWritten && saveWritten) {
                        val wrKey = mk(subKey, term, "WR")
                        if (cleanWrRaw.isEmpty()) {
                            removeMarkIfAllowed(wrKey)
                        } else if (isAbsentToken(cleanWrRaw)) {
                            markAbsentIfAllowed("WR", term)
                        } else if (!onlyFillEmptyCells || (!existingHasWr && !existingHasTot)) {
                            removeMarkIfAllowed(mk(subKey, term, "TOTAL"))
                            parseMarkNumberOrNull(cleanWrRaw)?.let { d ->
                                putMarkIfAllowed(wrKey, d)
                                clearAbsentIfNumeric("WR", term)
                            }
                        }
                    }
                }

                if (row.remark.isNotBlank() && !Repo.isBlankOrDashPlaceholder(row.remark) && canEditAttendance) {
                    putTraitIfAllowed("REM_$term", row.remark.trim())
                }
            }
        }

        val cleanScannedName = row.name.trim()
        val shouldKeepDbName = isExistingStudent &&
            base.name.isNotBlank() &&
            (onlyFillEmptyCells || !row.useScannedNameForExisting)
        val candidate = if (!shouldKeepDbName && canManageStudents && cleanScannedName.isNotBlank()) {
            if (base.name.isBlank()) newlyFilledCount++
            base.copy(name = cleanScannedName, m = nextM, x = nextX)
        } else {
            base.copy(m = nextM, x = nextX)
        }

        val changed = candidate != base
        return ScannedRowMergeResult(
            candidate = candidate,
            newlyFilledCount = newlyFilledCount,
            changed = changed
        )
    }

    /**
     * প্রিভিউ কার্ড এবং ইমপ্যাক্ট বার-এর জন্য: একটি সারিতে কয়টি নতুন/ফাঁকা ঘর পূরণ হবে তা দ্রুত হিসাব করে।
     */
    fun countNewCellsForPreview(
        existingStudent: Student?,
        row: ScannedStudentRow,
        sheet: ExtractedClassSheet,
        existingCustomRecord: SavedCustomFormRecord? = null,
        canManageStudents: Boolean = true,
        canEditAttendance: Boolean = true
    ): Int {
        if (sheet.sheetKind == ClassSheetKind.MONTHLY_ATTENDANCE || sheet.sheetKind == ClassSheetKind.CUSTOM_FORM) {
            if (existingCustomRecord == null) {
                return row.marksText.values.count { it.isNotBlank() } +
                    if (row.remark.isNotBlank()) 1 else 0
            }
            val rollNum = fromBn(row.rollText.trim()).toIntOrNull()?.takeIf { it > 0 }
            val existingRow = existingCustomRecord.rows.firstOrNull { er ->
                (rollNum != null && er.roll == rollNum) ||
                    (existingStudent != null && er.studentId == existingStudent.id)
            } ?: return row.marksText.values.count { it.isNotBlank() } + if (row.remark.isNotBlank()) 1 else 0

            var count = 0
            row.marksText.forEach { (k, v) ->
                if (v.isNotBlank() && existingRow.values[k].isNullOrBlank()) count++
            }
            if (row.remark.isNotBlank() && existingRow.values["REMARK"].isNullOrBlank()) count++
            return count
        }

        val cls = sheet.cls.coerceIn(1, 20)
        val term = sheet.term.coerceIn(1, 3)
        val roll = fromBn(row.rollText.trim()).toIntOrNull() ?: 0
        val base = existingStudent ?: createEmptyStudent(cls, roll)
        val res = applyScannedRowToStudent(
            base = base,
            isExistingStudent = existingStudent != null,
            row = row,
            sheet = sheet,
            cls = cls,
            term = term,
            subKey = sheet.subKey,
            canManageStudents = canManageStudents,
            canEditAttendance = canEditAttendance,
            onlyFillEmptyCells = true
        )
        return res.newlyFilledCount
    }

    fun mergeCustomFormRecordEmptyCellsOnly(
        existing: SavedCustomFormRecord?,
        incoming: SavedCustomFormRecord
    ): CustomFormMergeResult {
        if (existing == null) {
            val totalCells = incoming.rows.sumOf { r -> r.values.count { it.value.isNotBlank() } }
            return CustomFormMergeResult(
                record = incoming,
                newlyFilledCells = totalCells,
                addedRows = incoming.rows.size
            )
        }

        val mergedColsMap = LinkedHashMap<String, SavedFormColumn>()
        existing.columns.forEach { mergedColsMap[it.id] = it }
        incoming.columns.forEach { col ->
            val prev = mergedColsMap[col.id]
            if (prev == null) {
                mergedColsMap[col.id] = col
            } else if (prev.workingDays == null && col.workingDays != null) {
                mergedColsMap[col.id] = prev.copy(workingDays = col.workingDays)
            }
        }

        val outRows = existing.rows.toMutableList()
        var newlyFilledCells = 0
        var addedRows = 0

        incoming.rows.forEach { incRow ->
            val matchIdx = outRows.indexOfFirst { er ->
                (!incRow.studentId.isNullOrBlank() && er.studentId == incRow.studentId) ||
                    (incRow.roll != null && er.roll == incRow.roll) ||
                    (incRow.rowKey.isNotBlank() && er.rowKey == incRow.rowKey)
            }
            if (matchIdx < 0) {
                outRows.add(incRow)
                addedRows++
                newlyFilledCells += incRow.values.count { it.value.isNotBlank() }
            } else {
                val baseRow = outRows[matchIdx]
                val nextValues = baseRow.values.toMutableMap()
                var monthCellAdded = false
                incRow.values.forEach { (k, v) ->
                    if (v.isNotBlank() && nextValues[k].isNullOrBlank()) {
                        nextValues[k] = v
                        newlyFilledCells++
                        if (k in BlankSheetCatalog.MONTHLY_ATTENDANCE_IDS) {
                            monthCellAdded = true
                        }
                    }
                }
                val recomputedTotal = if (incoming.sheetKindName == ClassSheetKind.MONTHLY_ATTENDANCE.name) {
                    val monthNums = BlankSheetCatalog.MONTHLY_ATTENDANCE_IDS
                        .mapNotNull { k -> fromBn(nextValues[k].orEmpty()).toDoubleOrNull() }
                    if (monthNums.isNotEmpty()) {
                        val sumInt = kotlin.math.round(monthNums.sum()).toInt()
                        if (monthCellAdded || nextValues[BlankSheetCatalog.MONTHLY_TOTAL_ID].isNullOrBlank()) {
                            nextValues[BlankSheetCatalog.MONTHLY_TOTAL_ID] = sumInt.toString()
                        }
                        if (monthCellAdded) sumInt else (baseRow.totalPresent ?: sumInt)
                    } else {
                        baseRow.totalPresent ?: incRow.totalPresent
                    }
                } else {
                    baseRow.totalPresent ?: incRow.totalPresent
                }

                outRows[matchIdx] = baseRow.copy(
                    studentId = baseRow.studentId ?: incRow.studentId,
                    roll = baseRow.roll ?: incRow.roll,
                    name = baseRow.name.ifBlank { incRow.name },
                    values = nextValues,
                    totalPresent = recomputedTotal
                )
            }
        }

        val mergedRecord = existing.copy(
            columns = mergedColsMap.values.toList(),
            termWorkingDays = existing.termWorkingDays ?: incoming.termWorkingDays,
            rows = outRows.sortedWith(compareBy({ it.roll ?: Int.MAX_VALUE }, { it.name })),
            syncedToResultCardAtMs = existing.syncedToResultCardAtMs ?: incoming.syncedToResultCardAtMs,
            updatedAtMs = System.currentTimeMillis()
        )
        return CustomFormMergeResult(
            record = mergedRecord,
            newlyFilledCells = newlyFilledCells,
            addedRows = addedRows
        )
    }
}
