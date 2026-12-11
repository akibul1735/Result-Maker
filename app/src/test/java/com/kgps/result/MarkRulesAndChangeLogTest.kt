package com.kgps.result

import com.kgps.result.ai.ClassSheetKind
import com.kgps.result.ai.ScanConstraintSolver
import com.kgps.result.ai.ScannedStudentRow
import com.kgps.result.ai.validateScannedStudentRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkRulesAndChangeLogTest {

    @Test
    fun singleSideMarksAndZeroLikePlaceholdersCalculateTotalWithoutErrors() {
        val placeholders = listOf("", " ", "A", "Ab", "ab", "_", "-", ",", "،", ";", ":", "/", "×", "অনুঃ")
        placeholders.forEach { token ->
            val isZeroLike = Repo.isBlankOrDashPlaceholder(token) || isAbsentToken(token)
            assertTrue("Expected zero-like token: '$token'", isZeroLike)
        }
        assertFalse(Repo.isBlankOrDashPlaceholder("15,5"))
        assertFalse(Repo.isBlankOrDashPlaceholder("xyz"))
        assertFalse(isAbsentToken("xyz"))

        // CONT blank, WR = 15 => deduced GRAND = 15, calcTotal = 15, no hard errors
        val rowWrOnly = ScanConstraintSolver.reconcileInterdependencies(
            row = ScannedStudentRow(
                rollText = "1",
                name = "তানহা",
                sheetContinuousTotal = "",
                marksText = mapOf("WR" to "15")
            ),
            cls = 3,
            subKey = "BAN",
            sheetKind = ClassSheetKind.SINGLE_TERM_MARKS
        )
        assertEquals("15", rowWrOnly.sheetGrandTotal)
        val reportWrOnly = validateScannedStudentRow(
            row = rowWrOnly,
            cls = 3,
            subKey = "BAN",
            duplicateRolls = emptySet(),
            sheetKind = ClassSheetKind.SINGLE_TERM_MARKS
        )
        assertFalse(reportWrOnly.hasHardError)
        assertEquals(15.0, reportWrOnly.calculatedGrandTotal!!, 0.001)

        // CONT = ",", WR = 15, GRAND = 15 => matches cleanly (0 + 15 = 15)
        val rowComma = ScanConstraintSolver.reconcileInterdependencies(
            row = ScannedStudentRow(
                rollText = "2",
                name = "রাফি",
                sheetContinuousTotal = ",",
                marksText = mapOf("WR" to "15"),
                sheetGrandTotal = "15"
            ),
            cls = 3,
            subKey = "BAN",
            sheetKind = ClassSheetKind.SINGLE_TERM_MARKS
        )
        val reportComma = validateScannedStudentRow(
            row = rowComma,
            cls = 3,
            subKey = "BAN",
            duplicateRolls = emptySet(),
            sheetKind = ClassSheetKind.SINGLE_TERM_MARKS
        )
        assertFalse(reportComma.hasHardError)
        assertEquals(15.0, reportComma.calculatedGrandTotal!!, 0.001)
        assertTrue(reportComma.arithmeticWarning.isNullOrEmpty())

        // CONT = 22, WR = "Ab" => deduced GRAND = 22, WR remains "A"
        val rowContOnly = ScanConstraintSolver.reconcileInterdependencies(
            row = ScannedStudentRow(
                rollText = "3",
                name = "নাবিলা",
                sheetContinuousTotal = "22",
                marksText = mapOf("WR" to "Ab")
            ),
            cls = 3,
            subKey = "BAN",
            sheetKind = ClassSheetKind.SINGLE_TERM_MARKS
        )
        assertEquals("A", rowContOnly.marksText["WR"])
        assertEquals("22", rowContOnly.sheetGrandTotal)

        // Unknown token prompts review
        val badRow = ScannedStudentRow(
            rollText = "4",
            name = "সিয়াম",
            sheetContinuousTotal = "xyz",
            marksText = mapOf("WR" to "15")
        )
        val badReport = validateScannedStudentRow(
            row = badRow,
            cls = 3,
            subKey = "BAN",
            duplicateRolls = emptySet(),
            sheetKind = ClassSheetKind.SINGLE_TERM_MARKS
        )
        assertTrue(badReport.hardErrors["CONT"]?.contains("রিভিউ") == true)

        // Smart CSV validation: comma, underscore, dash, A, Ab produce 0 errors & 0 warnings; unknown prompts review
        val csv = """
            "REF:C3-BAN-T1-FULL"
            "রোল","নাম","ধারাবাহিক","লিখিত"
            1,"তানহা",",",15
            2,"রাফি",Ab,18
            3,"সিয়াম",xyz,15
        """.trimIndent()
        val parsed = Repo.parseSmartCsvSheet(csv)
        val cols = Repo.detectCsvColumns(parsed.rows, emptyList(), "BAN", 1)
        val validation = CsvImportAssistant.validateCsvData(parsed.rows, cols, emptyList(), 3)
        assertEquals(0, validation.errorCount)
        assertEquals(CsvRowStatus.VALID, validation.rows[0].status)
        assertEquals(CsvRowStatus.VALID, validation.rows[1].status)
        assertEquals(CsvRowStatus.WARNING, validation.rows[2].status)
        assertTrue(validation.rows[2].messages.any { it.contains("রিভিউ") })
    }

    @Test
    fun threeTermSingleSideCalculatesLatestTotal() {
        val row = ScannedStudentRow(
            rollText = "1",
            name = "তানহা",
            marksText = mapOf("T1_CONT" to "A", "T1_WR" to "15")
        )
        val report = validateScannedStudentRow(
            row = row,
            cls = 3,
            subKey = "BAN",
            duplicateRolls = emptySet(),
            sheetKind = ClassSheetKind.THREE_TERM_MARKS
        )
        assertFalse(report.hasHardError)
        assertEquals(15.0, report.calculatedGrandTotal!!, 0.001)
    }

    @Test
    fun changeLogDiffRestoreEditAndJsonRoundTripWork() {
        val before = Student(
            id = "stu-1",
            cls = 3,
            roll = 1,
            name = "রাফি",
            m = mapOf("BAN_1_WR" to 15.0),
            x = mapOf(X_KEY_EDITED_AT to "1000")
        )
        val after = before.copy(
            m = mapOf("BAN_1_WR" to 25.0),
            x = mapOf(X_KEY_EDITED_AT to "2000") // system audit key must be ignored
        )
        val diffs = ActivityChangeLogStore.diffStudents(
            schoolId = "school-a",
            prevList = listOf(before),
            nextList = listOf(after),
            source = ChangeLogSource.MANUAL_EDIT,
            timestampMs = 1_700_000_000_000L
        )
        assertEquals(1, diffs.size)
        val entry = diffs.single()
        assertEquals("mark", entry.fieldType)
        assertEquals("BAN_1_WR", entry.fieldKey)
        assertEquals("১৫", entry.oldValue)
        assertEquals("২৫", entry.newValue)

        // Restore previous value
        val restored = ActivityChangeLogStore.applyFieldChangeToStudent(after, entry, entry.oldValue).getOrThrow()
        assertEquals(15.0, restored.m["BAN_1_WR"]!!, 0.001)

        // Inline edit to "Ab" marks absent and removes numeric value
        val markedAbsent = ActivityChangeLogStore.applyFieldChangeToStudent(restored, entry, "Ab").getOrThrow()
        assertFalse(markedAbsent.m.containsKey("BAN_1_WR"))
        assertTrue(markedAbsent.isCompAbsent("BAN", 1, "WR"))

        // Inline edit rejects unknown value
        val invalid = ActivityChangeLogStore.applyFieldChangeToStudent(restored, entry, "abc123")
        assertTrue(invalid.isFailure)

        // JSON round-trip preserves all fields including deletedStudentJson
        val deletedDiffs = ActivityChangeLogStore.diffStudents(
            schoolId = "school-a",
            prevList = listOf(before),
            nextList = emptyList(),
            source = ChangeLogSource.MANUAL_EDIT,
            timestampMs = 1_700_000_001_000L
        )
        val encoded = ActivityChangeLogStore.encodeEntriesJson(diffs + deletedDiffs)
        val decoded = ActivityChangeLogStore.decodeEntriesJson(encoded)
        assertEquals(2, decoded.size)
        assertEquals(entry.oldValue, decoded[0].oldValue)
        assertNotNull(decoded[1].deletedStudentJson)
        val recovered = ActivityChangeLogStore.decodeStudentJson(decoded[1].deletedStudentJson!!)
        assertEquals(before.id, recovered?.id)
        assertEquals(15.0, recovered?.m?.get("BAN_1_WR")!!, 0.001)
    }

    @Test
    fun rawImportBackupStorePrunesMergesAndRoundTrips() {
        val dayMs = 86_400_000L
        val nowMs = 1_750_000_000_000L
        assertEquals(30, com.kgps.result.backup.RawImportBackupStore.DEFAULT_RETENTION_DAYS)
        assertEquals(
            "raw_scan_text_backup_KGPS01.json",
            com.kgps.result.backup.RawImportBackupStore.driveFileNameForSchool("KGPS01", "id1")
        )

        val freshLocal = com.kgps.result.backup.RawImportRecord(
            id = "r1",
            schoolId = "s1",
            createdAtMs = nowMs - 5 * dayMs,
            source = com.kgps.result.backup.RawImportSource.SMART_CSV,
            labelBn = "৩য় শ্রেণি · বাংলা",
            rawText = "রোল,নাম,লিখিত\n1,তানহা,15"
        )
        val expiredLocal = com.kgps.result.backup.RawImportRecord(
            id = "r2",
            schoolId = "s1",
            createdAtMs = nowMs - 31 * dayMs,
            source = com.kgps.result.backup.RawImportSource.AI_SCAN,
            labelBn = "পুরোনো স্ক্যান",
            rawText = "{\"rows\":[]}"
        )
        val freshRemote = com.kgps.result.backup.RawImportRecord(
            id = "r3",
            schoolId = "s1",
            createdAtMs = nowMs - 2 * dayMs,
            source = com.kgps.result.backup.RawImportSource.AI_SCAN,
            labelBn = "৪র্থ শ্রেণি · গণিত",
            rawText = "{\"cls\":4,\"rows\":[{\"roll\":\"1\"}]}"
        )

        val merged = com.kgps.result.backup.RawImportBackupStore.mergeAndPrune(
            local = listOf(freshLocal, expiredLocal),
            remote = listOf(freshLocal, freshRemote),
            retentionDays = 30,
            nowMs = nowMs
        )
        assertEquals(listOf("r3", "r1"), merged.map { it.id })

        val encoded = com.kgps.result.backup.RawImportBackupStore.encodeBackupJson(merged, 30, nowMs)
        val decoded = com.kgps.result.backup.RawImportBackupStore.decodeBackupJson(encoded)
        assertEquals(2, decoded.size)
        assertEquals(freshRemote.rawText, decoded[0].rawText)
        assertEquals(freshLocal.rawText, decoded[1].rawText)
    }

    @Test
    fun scannedRowConflictDiffDetectsMismatchesAndIgnoresEqualOrBlankCells() {
        val existing = Student(
            id = "s-conflict-1",
            cls = 3,
            roll = 1,
            name = "তানহা",
            m = mapOf("BAN_1_WR" to 15.0, "BAN_1_CONT" to 20.0)
        )

        // Matching Bengali/English decimal and blank/placeholder produce 0 conflicts
        val matchingRow = ScannedStudentRow(
            rollText = "১",
            name = "তানহা",
            sheetContinuousTotal = "-",
            marksText = mapOf("WR" to "১৫")
        )
        val noConflicts = com.kgps.result.ui.components.computeScannedRowConflicts(
            row = matchingRow,
            existing = existing,
            subKey = "BAN",
            activeTerm = 1,
            sheetKind = ClassSheetKind.SINGLE_TERM_MARKS
        )
        assertTrue(noConflicts.isEmpty())

        // Numeric mismatch & absent mismatch both surface saved vs scanned values
        val mismatchedRow = ScannedStudentRow(
            rollText = "1",
            name = "তানহা",
            sheetContinuousTotal = "A",
            marksText = mapOf("WR" to "18")
        )
        val conflicts = com.kgps.result.ui.components.computeScannedRowConflicts(
            row = mismatchedRow,
            existing = existing,
            subKey = "BAN",
            activeTerm = 1,
            sheetKind = ClassSheetKind.SINGLE_TERM_MARKS
        ).associateBy { it.fieldKey }
        assertEquals("১৫", conflicts["WR"]?.savedDisplayBn)
        assertEquals("১৮", conflicts["WR"]?.scannedDisplayBn)
        assertEquals("15", conflicts["WR"]?.savedRawForApply)
        assertNotNull(conflicts["CONT"])
    }

    @Test
    fun scannerToggleBarShowsExactScannedVsTotalCounts() {
        assertEquals(
            "১/৮ পাতা স্ক্যান হয়েছে · ৭টি বাকি",
            com.kgps.result.ui.screens.formatScannerToggleBarText(
                expanded = false,
                totalPages = 8,
                scannedPages = 1,
                failedPages = 0,
                isScanning = false
            )
        )
        assertEquals(
            "২/৮ পাতা স্ক্যান হয়েছে · ১টি ব্যর্থ, ৫টি বাকি",
            com.kgps.result.ui.screens.formatScannerToggleBarText(
                expanded = false,
                totalPages = 8,
                scannedPages = 2,
                failedPages = 1,
                isScanning = false
            )
        )
        assertEquals(
            "১/৮ পাতা স্ক্যান হয়েছে · চলছে...",
            com.kgps.result.ui.screens.formatScannerToggleBarText(
                expanded = false,
                totalPages = 8,
                scannedPages = 1,
                failedPages = 0,
                isScanning = true
            )
        )
        assertEquals(
            "৮ পাতা স্ক্যান সম্পন্ন · ছবি ও সেটিংস",
            com.kgps.result.ui.screens.formatScannerToggleBarText(
                expanded = false,
                totalPages = 8,
                scannedPages = 8,
                failedPages = 0,
                isScanning = false
            )
        )
    }

    @Test
    fun bulkSheetRowFilterMatchesFailPassZeroAbsentEmptyAndPartial() {
        val settings = Settings()
        val passed = Student(
            id = "st-pass",
            cls = 3,
            roll = 1,
            name = "পাস শিক্ষার্থী",
            m = mapOf("BAN_1_CONT" to 25.0, "BAN_1_WR" to 45.0)
        )
        val zeroMark = Student(
            id = "st-zero",
            cls = 3,
            roll = 2,
            name = "শূন্য শিক্ষার্থী",
            m = mapOf("BAN_1_CONT" to 10.0, "BAN_1_WR" to 0.0)
        )
        val absent = Student(
            id = "st-abs",
            cls = 3,
            roll = 3,
            name = "অনুপস্থিত শিক্ষার্থী",
            m = emptyMap(),
            x = mapOf(absKey("BAN", 1, "CONT") to "1", absKey("BAN", 1, "WR") to "1")
        )
        val empty = Student(
            id = "st-empty",
            cls = 3,
            roll = 4,
            name = "ফাঁকা শিক্ষার্থী",
            m = emptyMap()
        )
        val partial = Student(
            id = "st-part",
            cls = 3,
            roll = 5,
            name = "আংশিক শিক্ষার্থী",
            m = mapOf("BAN_1_CONT" to 20.0)
        )

        fun matches(s: Student, f: com.kgps.result.ui.screens.SheetRowFilter): Boolean =
            com.kgps.result.ui.screens.matchesSheetRowFilter(
                student = s,
                filter = f,
                mode = "term_summary",
                term = 1,
                subKey = "BAN",
                visibleSubKeys = setOf("BAN"),
                classActiveTerms = listOf(1),
                settings = settings
            )

        assertTrue(matches(passed, com.kgps.result.ui.screens.SheetRowFilter.PASS))
        assertFalse(matches(passed, com.kgps.result.ui.screens.SheetRowFilter.FAIL))
        assertTrue(matches(zeroMark, com.kgps.result.ui.screens.SheetRowFilter.ZERO))
        assertTrue(matches(zeroMark, com.kgps.result.ui.screens.SheetRowFilter.FAIL))
        assertFalse(matches(absent, com.kgps.result.ui.screens.SheetRowFilter.ZERO))
        assertTrue(matches(absent, com.kgps.result.ui.screens.SheetRowFilter.ABSENT))
        assertTrue(matches(empty, com.kgps.result.ui.screens.SheetRowFilter.EMPTY))
        assertFalse(matches(empty, com.kgps.result.ui.screens.SheetRowFilter.FAIL))
        assertTrue(matches(partial, com.kgps.result.ui.screens.SheetRowFilter.PARTIAL))
        assertFalse(matches(passed, com.kgps.result.ui.screens.SheetRowFilter.PARTIAL))
    }

    @Test
    fun allSheetPresetsAndSwitchingMappingsAreConsistent() {
        val presets = com.kgps.result.ui.screens.ALL_SHEET_PRESETS
        assertEquals(18, presets.size)
        assertEquals(presets.size, presets.map { it.id }.toSet().size)

        assertEquals("all_cont", com.kgps.result.ui.screens.switchModeToAllSubjects("sub_cont_only"))
        assertEquals("all", com.kgps.result.ui.screens.switchModeToAllSubjects("sub_wr_only"))
        assertEquals("all_both", com.kgps.result.ui.screens.switchModeToAllSubjects("sub_both"))
        assertEquals("all_full_tab", com.kgps.result.ui.screens.switchModeToAllSubjects("term_summary"))

        assertEquals("sub_cont_only", com.kgps.result.ui.screens.switchModeToSingleSubject("all_cont"))
        assertEquals("sub_wr_only", com.kgps.result.ui.screens.switchModeToSingleSubject("all"))
        assertEquals("sub_both", com.kgps.result.ui.screens.switchModeToSingleSubject("all_both"))
        assertEquals("term_summary", com.kgps.result.ui.screens.switchModeToSingleSubject("all_full_tab"))

        assertEquals(TabulationTermScope.FINAL_AVG, resolveSheetTabulationTermScope("three_term_total", 1))
        assertTrue(com.kgps.result.ui.screens.isReadOnlySheetMode("all_total"))
        assertTrue(com.kgps.result.ui.screens.isReadOnlySheetMode("three_term_total"))
        assertFalse(com.kgps.result.ui.screens.isReadOnlySheetMode("all_full_tab"))
    }

    @Test
    fun chromeSettingsFocusAndDeepLinkStacks() {
        assertEquals(
            listOf(
                com.kgps.result.ui.screens.SettingsChromePage.ROOT,
                com.kgps.result.ui.screens.SettingsChromePage.RULES
            ),
            com.kgps.result.ui.screens.chromePageStackForFocus(tabIndex = 1, groupKey = "")
        )
        assertEquals(
            listOf(
                com.kgps.result.ui.screens.SettingsChromePage.ROOT,
                com.kgps.result.ui.screens.SettingsChromePage.SIGNATURES
            ),
            com.kgps.result.ui.screens.chromePageStackForFocus(tabIndex = 0, groupKey = "classes")
        )
        assertEquals(
            listOf(
                com.kgps.result.ui.screens.SettingsChromePage.ROOT,
                com.kgps.result.ui.screens.SettingsChromePage.SIGNATURES
            ),
            com.kgps.result.ui.screens.chromePageStackForFocus(tabIndex = 0, groupKey = "teachers")
        )
        assertEquals(
            listOf(
                com.kgps.result.ui.screens.SettingsChromePage.ROOT,
                com.kgps.result.ui.screens.SettingsChromePage.RULES,
                com.kgps.result.ui.screens.SettingsChromePage.RULES_PASS
            ),
            com.kgps.result.ui.screens.chromePageStackForFocus(tabIndex = 1, groupKey = "pass")
        )
        assertEquals(
            listOf(
                com.kgps.result.ui.screens.SettingsChromePage.ROOT,
                com.kgps.result.ui.screens.SettingsChromePage.FONTS_MENU,
                com.kgps.result.ui.screens.SettingsChromePage.PDF_FONT_BN
            ),
            com.kgps.result.ui.screens.chromePageStackForFocus(tabIndex = 0, groupKey = "font")
        )
        assertEquals(
            listOf(
                com.kgps.result.ui.screens.SettingsChromePage.ROOT,
                com.kgps.result.ui.screens.SettingsChromePage.FONTS_MENU,
                com.kgps.result.ui.screens.SettingsChromePage.APP_FONT_EN
            ),
            com.kgps.result.ui.screens.chromePageStackForFocus(tabIndex = 0, groupKey = "app_font_en")
        )
        assertEquals(
            listOf(
                com.kgps.result.ui.screens.SettingsChromePage.ROOT,
                com.kgps.result.ui.screens.SettingsChromePage.REPORTS_MENU,
                com.kgps.result.ui.screens.SettingsChromePage.LOGO
            ),
            com.kgps.result.ui.screens.chromePageStackForFocus(tabIndex = 0, groupKey = "logo")
        )
        assertEquals(
            listOf(
                com.kgps.result.ui.screens.SettingsChromePage.ROOT,
                com.kgps.result.ui.screens.SettingsChromePage.BACKUP
            ),
            com.kgps.result.ui.screens.chromePageStackForFocus(tabIndex = 0, groupKey = "backup")
        )
        assertEquals(
            listOf(com.kgps.result.ui.screens.SettingsChromePage.ROOT),
            com.kgps.result.ui.screens.chromePageStackForFocus(tabIndex = 0, groupKey = "unknown_key")
        )
    }
}



