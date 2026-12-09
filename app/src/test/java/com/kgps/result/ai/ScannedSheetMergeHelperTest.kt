package com.kgps.result.ai

import com.kgps.result.BlankSheetCatalog
import com.kgps.result.SavedCustomFormRecord
import com.kgps.result.SavedCustomFormRow
import com.kgps.result.SavedFormColumn
import com.kgps.result.Student
import com.kgps.result.mk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScannedSheetMergeHelperTest {

    @Test
    fun singleTermMarks_onlyFillEmptyCells_preservesExistingAndFillsMissing() {
        val existing = Student(
            id = "s1",
            cls = 3,
            roll = 1,
            name = "রাফি",
            m = mapOf(
                mk("BAN", 1, "TB") to 8.0,
                mk("BAN", 1, "ACT") to 4.0,
                mk("BAN", 1, "WR") to 55.0
            ),
            x = mapOf("REM_1" to "ভালো")
        )
        val row = ScannedStudentRow(
            rollText = "১",
            name = "নতুন নাম",
            marksText = mapOf(
                "TB" to "9",      // already exists -> must NOT overwrite 8.0
                "ACT" to "",      // blank in scan -> must NOT remove 4.0
                "LANG" to "5",    // missing in DB -> MUST fill
                "CT" to "7",      // missing in DB -> MUST fill
                "WR" to "60"      // already exists -> must NOT overwrite 55.0
            ),
            remark = "অন্য মন্তব্য" // REM_1 already exists -> must NOT overwrite
        )
        val sheet = ExtractedClassSheet(
            cls = 3,
            term = 1,
            subKey = "BAN",
            summary = "test",
            rows = listOf(row),
            sheetKind = ClassSheetKind.SINGLE_TERM_MARKS
        )

        val res = ScannedSheetMergeHelper.applyScannedRowToStudent(
            base = existing,
            isExistingStudent = true,
            row = row,
            sheet = sheet,
            cls = 3,
            term = 1,
            subKey = "BAN",
            canManageStudents = true,
            canEditAttendance = true,
            onlyFillEmptyCells = true
        )

        assertTrue(res.changed)
        assertEquals(2, res.newlyFilledCount)
        assertEquals("রাফি", res.candidate.name)
        assertEquals(8.0, res.candidate.m[mk("BAN", 1, "TB")]!!, 0.001)
        assertEquals(4.0, res.candidate.m[mk("BAN", 1, "ACT")]!!, 0.001)
        assertEquals(5.0, res.candidate.m[mk("BAN", 1, "LANG")]!!, 0.001)
        assertEquals(7.0, res.candidate.m[mk("BAN", 1, "CT")]!!, 0.001)
        assertEquals(55.0, res.candidate.m[mk("BAN", 1, "WR")]!!, 0.001)
        assertEquals("ভালো", res.candidate.x["REM_1"])

        // When everything is already filled, countNewCellsForPreview returns 0 and changed is false
        val zeroCount = ScannedSheetMergeHelper.countNewCellsForPreview(
            existingStudent = res.candidate,
            row = row,
            sheet = sheet
        )
        assertEquals(0, zeroCount)

        val noChangeRes = ScannedSheetMergeHelper.applyScannedRowToStudent(
            base = res.candidate,
            isExistingStudent = true,
            row = row,
            sheet = sheet,
            cls = 3,
            term = 1,
            subKey = "BAN",
            canManageStudents = true,
            canEditAttendance = true,
            onlyFillEmptyCells = true
        )
        assertFalse(noChangeRes.changed)
        assertEquals(0, noChangeRes.newlyFilledCount)
    }

    @Test
    fun singleTermMarks_normalMode_overwritesAndRemovesClearedComps() {
        val existing = Student(
            id = "s1",
            cls = 3,
            roll = 1,
            name = "রাফি",
            m = mapOf(
                mk("BAN", 1, "TB") to 8.0,
                mk("BAN", 1, "ACT") to 4.0,
                mk("BAN", 1, "WR") to 55.0
            ),
            x = mapOf("REM_1" to "ভালো")
        )
        val row = ScannedStudentRow(
            rollText = "1",
            name = "রাফি আপডেট",
            marksText = mapOf(
                "TB" to "9",
                "ACT" to "",
                "LANG" to "5",
                "WR" to "60"
            ),
            remark = "খুব ভালো",
            useScannedNameForExisting = true
        )
        val sheet = ExtractedClassSheet(
            cls = 3,
            term = 1,
            subKey = "BAN",
            summary = "test",
            rows = listOf(row),
            sheetKind = ClassSheetKind.SINGLE_TERM_MARKS
        )

        val res = ScannedSheetMergeHelper.applyScannedRowToStudent(
            base = existing,
            isExistingStudent = true,
            row = row,
            sheet = sheet,
            cls = 3,
            term = 1,
            subKey = "BAN",
            canManageStudents = true,
            canEditAttendance = true,
            onlyFillEmptyCells = false
        )

        assertTrue(res.changed)
        assertEquals("রাফি আপডেট", res.candidate.name)
        assertEquals(9.0, res.candidate.m[mk("BAN", 1, "TB")]!!, 0.001)
        assertNull(res.candidate.m[mk("BAN", 1, "ACT")])
        assertEquals(5.0, res.candidate.m[mk("BAN", 1, "LANG")]!!, 0.001)
        assertEquals(60.0, res.candidate.m[mk("BAN", 1, "WR")]!!, 0.001)
        assertEquals("খুব ভালো", res.candidate.x["REM_1"])
    }

    @Test
    fun threeTermMarks_onlyFillEmptyCells_addsMissingTermsAndComponentsWithoutOverwriting() {
        val existing = Student(
            id = "s2",
            cls = 4,
            roll = 2,
            name = "তানহা",
            m = mapOf(
                mk("MATH", 1, "CONT") to 26.0,
                mk("MATH", 1, "WR") to 60.0,
                mk("MATH", 2, "CONT") to 24.0
            )
        )
        val row = ScannedStudentRow(
            rollText = "২",
            name = "তানহা",
            marksText = mapOf(
                "T1_CONT" to "30", // exists -> keep 26.0
                "T1_WR" to "70",   // exists -> keep 60.0
                "T2_CONT" to "28", // exists -> keep 24.0
                "T2_WR" to "62",   // missing -> fill 62.0
                "T3_CONT" to "27", // missing -> fill 27.0
                "T3_WR" to "64"    // missing -> fill 64.0
            )
        )
        val sheet = ExtractedClassSheet(
            cls = 4,
            term = 1,
            subKey = "MATH",
            summary = "3 term",
            rows = listOf(row),
            sheetKind = ClassSheetKind.THREE_TERM_MARKS
        )

        val previewCount = ScannedSheetMergeHelper.countNewCellsForPreview(existing, row, sheet)
        assertEquals(3, previewCount)

        val res = ScannedSheetMergeHelper.applyScannedRowToStudent(
            base = existing,
            isExistingStudent = true,
            row = row,
            sheet = sheet,
            cls = 4,
            term = 1,
            subKey = "MATH",
            canManageStudents = true,
            canEditAttendance = true,
            onlyFillEmptyCells = true
        )

        assertEquals(3, res.newlyFilledCount)
        assertEquals(26.0, res.candidate.m[mk("MATH", 1, "CONT")]!!, 0.001)
        assertEquals(60.0, res.candidate.m[mk("MATH", 1, "WR")]!!, 0.001)
        assertEquals(24.0, res.candidate.m[mk("MATH", 2, "CONT")]!!, 0.001)
        assertEquals(62.0, res.candidate.m[mk("MATH", 2, "WR")]!!, 0.001)
        assertEquals(27.0, res.candidate.m[mk("MATH", 3, "CONT")]!!, 0.001)
        assertEquals(64.0, res.candidate.m[mk("MATH", 3, "WR")]!!, 0.001)
    }

    @Test
    fun attendanceTraits_onlyFillEmptyCells_onlyFillsBlankTraitKeys() {
        val existing = Student(
            id = "s3",
            cls = 5,
            roll = 3,
            name = "আরিফ",
            x = mapOf(
                "DAYS_1" to "60",
                "PRES_1" to "55",
                "ACT_1" to "ক"
            )
        )
        val row = ScannedStudentRow(
            rollText = "3",
            name = "আরিফ",
            marksText = emptyMap(),
            traitValues = mapOf(
                "DAYS_1" to "65",  // already set -> keep 60
                "PRES_1" to "59",  // already set -> keep 55
                "ACT_1" to "খ",    // already set -> keep ক
                "DISC_1" to "ক",   // missing -> fill
                "COND_1" to "খ",   // missing -> fill
                "PRES_2" to "58"   // missing -> fill (along with shared DAYS_2)
            )
        )
        val sheet = ExtractedClassSheet(
            cls = 5,
            term = 1,
            subKey = "",
            summary = "traits",
            rows = listOf(row),
            sheetKind = ClassSheetKind.ATTENDANCE_TRAITS,
            sharedWorkingDaysByTerm = mapOf(2 to "62")
        )

        val res = ScannedSheetMergeHelper.applyScannedRowToStudent(
            base = existing,
            isExistingStudent = true,
            row = row,
            sheet = sheet,
            cls = 5,
            term = 1,
            subKey = "",
            canManageStudents = true,
            canEditAttendance = true,
            onlyFillEmptyCells = true
        )

        assertEquals(4, res.newlyFilledCount)
        assertEquals("60", res.candidate.x["DAYS_1"])
        assertEquals("55", res.candidate.x["PRES_1"])
        assertEquals("ক", res.candidate.x["ACT_1"])
        assertEquals("ক", res.candidate.x["DISC_1"])
        assertEquals("খ", res.candidate.x["COND_1"])
        assertEquals("62", res.candidate.x["DAYS_2"])
        assertEquals("58", res.candidate.x["PRES_2"])
    }

    @Test
    fun mergeCustomFormRecordEmptyCellsOnly_fillsBlankMonthsAndAddsNewStudentRow() {
        val existing = SavedCustomFormRecord(
            id = "rec1",
            cls = 3,
            term = 1,
            titleBn = "মাসিক উপস্থিতি",
            sheetKindName = ClassSheetKind.MONTHLY_ATTENDANCE.name,
            columns = listOf(
                SavedFormColumn("M_ATT_01", "জানু", 20),
                SavedFormColumn("M_ATT_02", "ফেব", null)
            ),
            termWorkingDays = 40,
            rows = listOf(
                SavedCustomFormRow(
                    rowKey = "s1",
                    studentId = "s1",
                    roll = 1,
                    name = "রহিম",
                    values = mapOf("M_ATT_01" to "18"),
                    totalPresent = 18
                )
            )
        )
        val incoming = SavedCustomFormRecord(
            id = "rec_new",
            cls = 3,
            term = 1,
            titleBn = "মাসিক উপস্থিতি",
            sheetKindName = ClassSheetKind.MONTHLY_ATTENDANCE.name,
            columns = listOf(
                SavedFormColumn("M_ATT_01", "জানু", 22),
                SavedFormColumn("M_ATT_02", "ফেব", 19)
            ),
            termWorkingDays = 41,
            rows = listOf(
                SavedCustomFormRow(
                    rowKey = "s1",
                    studentId = "s1",
                    roll = 1,
                    name = "রহিম",
                    values = mapOf("M_ATT_01" to "20", "M_ATT_02" to "17"),
                    totalPresent = 37
                ),
                SavedCustomFormRow(
                    rowKey = "s2",
                    studentId = "s2",
                    roll = 2,
                    name = "করিম",
                    values = mapOf("M_ATT_01" to "19", "M_ATT_02" to "18"),
                    totalPresent = 37
                )
            )
        )

        val merged = ScannedSheetMergeHelper.mergeCustomFormRecordEmptyCellsOnly(existing, incoming)
        assertEquals(1, merged.addedRows)
        assertEquals(3, merged.newlyFilledCells) // 1 blank cell on row 1 + 2 cells on row 2
        assertEquals(20, merged.record.columns.first { it.id == "M_ATT_01" }.workingDays)
        assertEquals(19, merged.record.columns.first { it.id == "M_ATT_02" }.workingDays)
        assertEquals(40, merged.record.termWorkingDays)

        val row1 = merged.record.rows.first { it.roll == 1 }
        assertEquals("18", row1.values["M_ATT_01"]) // preserved existing
        assertEquals("17", row1.values["M_ATT_02"]) // filled blank
        assertEquals("35", row1.values[BlankSheetCatalog.MONTHLY_TOTAL_ID])
        assertEquals(35, row1.totalPresent)

        val row2 = merged.record.rows.first { it.roll == 2 }
        assertEquals("করিম", row2.name)
        assertEquals("19", row2.values["M_ATT_01"])
    }
}
