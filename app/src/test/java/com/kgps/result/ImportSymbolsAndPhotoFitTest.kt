package com.kgps.result

import com.kgps.result.ai.AutoScanResult
import com.kgps.result.ai.ClassSheetImportScope
import com.kgps.result.ai.ClassSheetKind
import com.kgps.result.ai.ExtractedClassSheet
import com.kgps.result.ai.ScanConstraintSolver
import com.kgps.result.ai.ScannedSheetMergeHelper
import com.kgps.result.ai.ScannedStudentRow
import com.kgps.result.ai.parseAutoScanJson
import com.kgps.result.ai.validateScannedStudentRow
import com.kgps.result.ui.components.computeHorizontalFitRenderSizePx
import com.kgps.result.ui.components.computePhotoPanBoundsPx
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportSymbolsAndPhotoFitTest {

    @Test
    fun blankPlaceholderAndAbsentTokensAreClassifiedDistinctly() {
        val placeholders = listOf(
            "", "   ", "-", "--", "---", "—", "–",
            "_", "__", "___", ".", "..", "...",
            "N/A", "na", "nil", "none", "null", "নাই", "নেই", "প্রযোজ্য নয়", "ফাঁকা"
        )
        placeholders.forEach { token ->
            assertTrue("Expected placeholder: '$token'", Repo.isBlankOrDashPlaceholder(token))
            assertFalse("Placeholder must not be treated as absent: '$token'", isAbsentToken(token))
        }

        val nonPlaceholders = listOf("0", "-5", ".5", "8.5", "A", "AB", "Abs", "অনু")
        nonPlaceholders.forEach { token ->
            assertFalse("Expected NOT placeholder: '$token'", Repo.isBlankOrDashPlaceholder(token))
        }

        val absentTokens = listOf("A", "a", "AB", "ab", "Abs", "Abs.", "Absent", "অনু", "অনু.", "অনুপস্থিত", "অনুপস্থিতি")
        absentTokens.forEach { token ->
            assertTrue("Expected absent token: '$token'", isAbsentToken(token))
        }

        val nonAbsent = listOf("0", "10", "-", "_", "...", "রাফি", "ক", "A+")
        nonAbsent.forEach { token ->
            assertFalse("Expected NOT absent token: '$token'", isAbsentToken(token))
        }
    }

    @Test
    fun csvValidationAndImportHandleAbsentAndPlaceholderSymbolsCleanly() {
        val csv = """
            "REF:C3-BAN-T1-FULL"
            "রোল","নাম","ধারাবাহিক","লিখিত"
            1,"রাফি",25,AB
            2,"সাদিয়া",_,0
            3,"মিতু",-,A
        """.trimIndent()

        val parsed = Repo.parseSmartCsvSheet(csv)
        val cols = Repo.detectCsvColumns(
            rows = parsed.rows,
            existingCustomFields = emptyList(),
            contextSubjectKey = parsed.detectedSubjectKey ?: "BAN",
            contextTerm = parsed.detectedTerm ?: 1
        )

        val validation = CsvImportAssistant.validateCsvData(
            parsedRows = parsed.rows,
            columns = cols,
            existingStudents = emptyList(),
            fallbackCls = 3
        )
        assertEquals(3, validation.validAddCount)
        assertEquals(0, validation.errorCount)
        assertEquals(0, validation.warningCount)
        assertTrue(validation.rows.all { it.messages.isEmpty() && it.status == CsvRowStatus.VALID })

        // Pre-seed roll 2 with an existing continuous mark to verify "_" leaves it untouched
        val seedStudent2 = Student(
            id = "s2",
            cls = 3,
            roll = 2,
            name = "সাদিয়া",
            m = mapOf("BAN_1_CONT" to 22.0)
        )
        val imported = Repo.applyMappedCsvImport(
            rows = parsed.rows,
            columns = cols,
            existingStudents = listOf(seedStudent2),
            existingSettings = Settings(),
            defaultCls = 3
        )

        val st1 = imported.students.first { it.roll == 1 }
        assertEquals(25.0, st1.m["BAN_1_CONT"]!!, 0.001)
        assertTrue(st1.isCompAbsent("BAN", 1, "WR"))
        assertFalse(st1.m.containsKey("BAN_1_WR"))

        val st2 = imported.students.first { it.roll == 2 }
        assertEquals(22.0, st2.m["BAN_1_CONT"]!!, 0.001)
        assertFalse(st2.isCompAbsent("BAN", 1, "CONT"))
        assertEquals(0.0, st2.m["BAN_1_WR"]!!, 0.001)
        assertFalse(st2.isCompAbsent("BAN", 1, "WR"))

        val st3 = imported.students.first { it.roll == 3 }
        assertFalse(st3.m.containsKey("BAN_1_CONT"))
        assertFalse(st3.isCompAbsent("BAN", 1, "CONT"))
        assertTrue(st3.isCompAbsent("BAN", 1, "WR"))
        assertFalse(st3.m.containsKey("BAN_1_WR"))

        // Verify trait column "a" stays trait "ক" (never absent) and "_" is skipped
        val traitsCsv = """
            "REF:C3-ATT-T1-TRAITS"
            "রোল","নাম","উপস্থিতি","সক্রিয়তা","শৃঙ্খলা"
            1,"রাফি",55,a,_
        """.trimIndent()
        val parsedTraits = Repo.parseSmartCsvSheet(traitsCsv)
        val traitCols = Repo.detectCsvColumns(
            rows = parsedTraits.rows,
            existingCustomFields = emptyList(),
            contextSubjectKey = "BAN",
            contextTerm = 1
        )
        val traitImport = Repo.applyMappedCsvImport(
            rows = parsedTraits.rows,
            columns = traitCols,
            existingStudents = emptyList(),
            existingSettings = Settings(),
            defaultCls = 3
        )
        val traitStudent = traitImport.students.single()
        assertEquals("ক", traitStudent.x["ACT_1"])
        assertFalse(traitStudent.x.containsKey("DISC_1"))
    }

    @Test
    fun aiScanSolverAndMergeHandleAbsentAndPlaceholderSymbolsCleanly() {
        val aiJson = """
            {
              "scanMode": "CLASS",
              "sheetKind": "SINGLE_TERM_MARKS",
              "cls": 3,
              "term": 1,
              "subKey": "BAN",
              "rows": [
                {
                  "roll": "1",
                  "name": "রাফি",
                  "marks": {"TB": "8", "ACT": "_", "WR": "AB"}
                },
                {
                  "roll": "2",
                  "name": "নাবিলা",
                  "sheetContinuousTotal": "-",
                  "marks": {"WR": "0"}
                }
              ]
            }
        """.trimIndent()

        val parsed = parseAutoScanJson(
            raw = aiJson,
            clsHint = 3,
            termHint = 1,
            subKeyHint = "BAN"
        ) as AutoScanResult.ClassSheet

        val row1 = ScanConstraintSolver.reconcileInterdependencies(
            row = parsed.sheet.rows[0],
            cls = 3,
            subKey = "BAN",
            sheetKind = ClassSheetKind.SINGLE_TERM_MARKS
        )
        assertEquals("8", row1.marksText["TB"])
        assertFalse(row1.marksText.containsKey("ACT"))
        assertEquals("A", row1.marksText["WR"])

        val report1 = validateScannedStudentRow(
            row = row1,
            cls = 3,
            subKey = "BAN",
            duplicateRolls = emptySet(),
            sheetKind = ClassSheetKind.SINGLE_TERM_MARKS
        )
        assertFalse(report1.hasHardError)
        assertFalse(report1.hardErrors.containsKey("WR"))

        val merged1 = ScannedSheetMergeHelper.applyScannedRowToStudent(
            base = createEmptyStudent(3, 1, "রাফি"),
            isExistingStudent = false,
            row = row1,
            sheet = parsed.sheet,
            cls = 3,
            term = 1,
            subKey = "BAN",
            canManageStudents = true,
            canEditAttendance = true,
            onlyFillEmptyCells = false
        ).candidate
        assertEquals(8.0, merged1.m["BAN_1_TB"]!!, 0.001)
        assertFalse(merged1.m.containsKey("BAN_1_ACT"))
        assertTrue(merged1.isCompAbsent("BAN", 1, "WR"))
        assertFalse(merged1.m.containsKey("BAN_1_WR"))

        val row2 = parsed.sheet.rows[1]
        assertTrue(row2.sheetContinuousTotal.isNullOrEmpty())
        val merged2 = ScannedSheetMergeHelper.applyScannedRowToStudent(
            base = createEmptyStudent(3, 2, "নাবিলা"),
            isExistingStudent = false,
            row = row2,
            sheet = parsed.sheet,
            cls = 3,
            term = 1,
            subKey = "BAN",
            canManageStudents = true,
            canEditAttendance = true,
            onlyFillEmptyCells = false
        ).candidate
        assertEquals(0.0, merged2.m["BAN_1_WR"]!!, 0.001)
        assertFalse(merged2.isCompAbsent("BAN", 1, "WR"))

        // Three-term marks: "AB" on Term 2 WR and "_" on Term 3 CONT
        val threeTermSheet = ExtractedClassSheet(
            cls = 3,
            term = 2,
            subKey = "MATH",
            summary = "",
            sheetKind = ClassSheetKind.THREE_TERM_MARKS,
            scope = ClassSheetImportScope.BOTH,
            rows = listOf(
                ScannedStudentRow(
                    rollText = "4",
                    name = "আরিফ",
                    marksText = mapOf(
                        "T1_CONT" to "24",
                        "T1_WR" to "58",
                        "T2_CONT" to "AB",
                        "T2_WR" to "Abs",
                        "T3_CONT" to "_"
                    )
                )
            )
        )
        val reconciledThreeTerm = ScanConstraintSolver.reconcileInterdependencies(
            row = threeTermSheet.rows.single(),
            cls = 3,
            subKey = "MATH",
            sheetKind = ClassSheetKind.THREE_TERM_MARKS
        )
        val threeTermReport = validateScannedStudentRow(
            row = reconciledThreeTerm,
            cls = 3,
            subKey = "MATH",
            duplicateRolls = emptySet(),
            sheetKind = ClassSheetKind.THREE_TERM_MARKS
        )
        assertFalse(threeTermReport.hasHardError)
        assertEquals("A", reconciledThreeTerm.marksText["T2_CONT"])
        assertEquals("A", reconciledThreeTerm.marksText["T2_WR"])
        assertFalse(reconciledThreeTerm.marksText.containsKey("T3_CONT"))

        val mergedThreeTerm = ScannedSheetMergeHelper.applyScannedRowToStudent(
            base = createEmptyStudent(3, 4, "আরিফ"),
            isExistingStudent = false,
            row = reconciledThreeTerm,
            sheet = threeTermSheet,
            cls = 3,
            term = 2,
            subKey = "MATH",
            canManageStudents = true,
            canEditAttendance = true,
            onlyFillEmptyCells = false
        ).candidate
        assertEquals(24.0, mergedThreeTerm.m["MATH_1_CONT"]!!, 0.001)
        assertEquals(58.0, mergedThreeTerm.m["MATH_1_WR"]!!, 0.001)
        assertTrue(mergedThreeTerm.isCompAbsent("MATH", 2, "CONT"))
        assertTrue(mergedThreeTerm.isCompAbsent("MATH", 2, "WR"))
        assertFalse(mergedThreeTerm.m.containsKey("MATH_3_CONT"))
        assertFalse(mergedThreeTerm.isCompAbsent("MATH", 3, "CONT"))
    }

    @Test
    fun floatingPhotoViewerFitsHorizontallyAndSupportsVerticalScrollBounds() {
        // Portrait photo (1000x1400) inside compact docked panel (1000x600):
        // fits full width (1000px) and scales height proportionally (1400px), not shrunk to 600px tall.
        val (portraitW, portraitH) = computeHorizontalFitRenderSizePx(
            containerWidthPx = 1000f,
            containerHeightPx = 600f,
            bitmapWidth = 1000,
            bitmapHeight = 1400
        )
        assertEquals(1000f, portraitW, 0.01f)
        assertEquals(1400f, portraitH, 0.01f)

        val (maxX1x, maxY1x) = computePhotoPanBoundsPx(
            containerWidthPx = 1000f,
            containerHeightPx = 600f,
            baseRenderWidthPx = portraitW,
            baseRenderHeightPx = portraitH,
            scale = 1f
        )
        assertEquals(0f, maxX1x, 0.01f)
        assertEquals(400f, maxY1x, 0.01f)

        // Wide photo (1600x800) inside docked panel (1000x600):
        // fills full width (1000x500), no vertical scroll at 1x, allows X/Y pan when zoomed to 2x.
        val (wideW, wideH) = computeHorizontalFitRenderSizePx(
            containerWidthPx = 1000f,
            containerHeightPx = 600f,
            bitmapWidth = 1600,
            bitmapHeight = 800
        )
        assertEquals(1000f, wideW, 0.01f)
        assertEquals(500f, wideH, 0.01f)

        val (wideMaxX1x, wideMaxY1x) = computePhotoPanBoundsPx(
            containerWidthPx = 1000f,
            containerHeightPx = 600f,
            baseRenderWidthPx = wideW,
            baseRenderHeightPx = wideH,
            scale = 1f
        )
        assertEquals(0f, wideMaxX1x, 0.01f)
        assertEquals(0f, wideMaxY1x, 0.01f)

        val (wideMaxX2x, wideMaxY2x) = computePhotoPanBoundsPx(
            containerWidthPx = 1000f,
            containerHeightPx = 600f,
            baseRenderWidthPx = wideW,
            baseRenderHeightPx = wideH,
            scale = 2f
        )
        assertEquals(500f, wideMaxX2x, 0.01f)
        assertEquals(200f, wideMaxY2x, 0.01f)
    }
}
