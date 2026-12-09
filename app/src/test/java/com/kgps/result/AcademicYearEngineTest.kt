package com.kgps.result

import com.kgps.result.backup.ModularDriveSyncManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AcademicYearEngineTest {

    @Test
    fun canonicalYearKeyAndUnlockAndArchivePhrasesHandleBnAndAscii() {
        assertEquals("2026", AcademicYearEngine.canonicalYearKey("২০২৬"))
        assertEquals("2026", AcademicYearEngine.canonicalYearKey("  2026  "))
        assertTrue(AcademicYearEngine.isSameYear("২০২৬", "2026"))
        assertFalse(AcademicYearEngine.isSameYear("২০২৬", "২০২৫"))

        assertEquals("২০২৭", AcademicYearEngine.suggestNextAcademicYear("২০২৬"))
        assertEquals("2027", AcademicYearEngine.suggestNextAcademicYear("2026"))

        // Unlock phrase checks
        assertEquals("Unlock 2026", AcademicYearEngine.canonicalUnlockPhrasePrompt("২০২৬"))
        assertTrue(AcademicYearEngine.matchesUnlockPhrase("Unlock 2026", "২০২৬"))
        assertTrue(AcademicYearEngine.matchesUnlockPhrase("unlock ২০২৬", "2026"))
        assertTrue(AcademicYearEngine.matchesUnlockPhrase("  UNLOCK   2026 ", "২০২৬"))
        assertFalse(AcademicYearEngine.matchesUnlockPhrase("Unlock 2025", "২০২৬"))
        assertFalse(AcademicYearEngine.matchesUnlockPhrase("2026", "২০২৬"))
        assertFalse(AcademicYearEngine.matchesUnlockPhrase("Archive 2026", "২০২৬"))

        // Archive phrase checks
        assertEquals("Archive 2026", AcademicYearEngine.canonicalArchivePhrasePrompt("২০২৬"))
        assertTrue(AcademicYearEngine.matchesArchivePhrase("Archive 2026", "২০২৬"))
        assertTrue(AcademicYearEngine.matchesArchivePhrase("archive ২০২৬", "2026"))
        assertTrue(AcademicYearEngine.matchesArchivePhrase("  ARCHIVE  ২০২৬ ", "2026"))
        assertFalse(AcademicYearEngine.matchesArchivePhrase("Archive 2025", "২০২৬"))
        assertFalse(AcademicYearEngine.matchesArchivePhrase("Unlock 2026", "২০২৬"))
        assertFalse(AcademicYearEngine.matchesArchivePhrase("2026", "২০২৬"))
    }

    @Test
    fun classProgressionAndLeaverCategoryResolveCorrectly() {
        val settings = DEFAULT_SETTINGS
        assertEquals(1, AcademicYearEngine.nextStandardClassAfter(PRE_PRIMARY_CLASS_ID, settings))
        assertEquals(2, AcademicYearEngine.nextStandardClassAfter(1, settings))
        assertEquals(3, AcademicYearEngine.nextStandardClassAfter(2, settings))
        assertEquals(4, AcademicYearEngine.nextStandardClassAfter(3, settings))
        assertEquals(5, AcademicYearEngine.nextStandardClassAfter(4, settings))
        assertNull(AcademicYearEngine.nextStandardClassAfter(5, settings))

        assertEquals(LeaverCategory.ALUMNI, AcademicYearEngine.resolveLeaverCategoryForExit(5))
        assertEquals(PromotionOutcome.ALUMNI, AcademicYearEngine.leaverOutcomeForSourceClass(5))
        for (c in listOf(PRE_PRIMARY_CLASS_ID, 1, 2, 3, 4)) {
            assertEquals(LeaverCategory.TRANSFERRED, AcademicYearEngine.resolveLeaverCategoryForExit(c))
            assertEquals(PromotionOutcome.TRANSFERRED, AcademicYearEngine.leaverOutcomeForSourceClass(c))
        }
    }

    @Test
    fun promotionRollsRespectAllFourRollOrderSequences() {
        val settings = DEFAULT_SETTINGS
        // Two students promoted from Class 1 -> Class 2 (student b has higher merit than student a)
        val c1PrevRoll1LowMerit = Student(
            id = "c1-a",
            cls = 1,
            roll = 1,
            name = "রাকিব",
            m = mapOf("BAN_1_WR" to 45.0, "ENG_1_WR" to 45.0)
        )
        val c1PrevRoll2HighMerit = Student(
            id = "c1-b",
            cls = 1,
            roll = 2,
            name = "তানিয়া",
            m = mapOf("BAN_1_WR" to 85.0, "ENG_1_WR" to 85.0)
        )
        // One student repeating Class 2 (previous roll 4 in Class 2)
        val c2Repeater = Student(
            id = "c2-rep",
            cls = 2,
            roll = 4,
            name = "সাগর",
            m = mapOf("BAN_1_WR" to 10.0)
        )

        val baseDraft = AcademicYearEngine.buildPromotionDraft(
            students = listOf(c1PrevRoll1LowMerit, c1PrevRoll2HighMerit, c2Repeater),
            settings = settings,
            mode = PromotionPresetMode.PROMOTE_ALL
        ).map { row ->
            when (row.student.id) {
                "c2-rep" -> row.copy(
                    selectedOutcome = PromotionOutcome.REPEATER,
                    selectedTargetCls = 2
                )
                else -> row.copy(
                    selectedOutcome = PromotionOutcome.PROMOTED,
                    selectedTargetCls = 2
                )
            }
        }

        fun previewRollsFor(seq: RollOrderSequence): Map<String, Int?> =
            AcademicYearEngine.recomputePreviewRolls(baseDraft, seq, settings)
                .associate { it.student.id to it.previewNewRoll }

        // 1. MERIT_REPEATER_NEW: Promoted by merit (c1-b #1, c1-a #2) then Repeater (c2-rep #3)
        val meritFirst = previewRollsFor(RollOrderSequence.MERIT_REPEATER_NEW)
        assertEquals(1, meritFirst["c1-b"])
        assertEquals(2, meritFirst["c1-a"])
        assertEquals(3, meritFirst["c2-rep"])

        // 2. REPEATER_MERIT_NEW: Repeater first (c2-rep #1) then Promoted by merit (c1-b #2, c1-a #3)
        val repMerit = previewRollsFor(RollOrderSequence.REPEATER_MERIT_NEW)
        assertEquals(1, repMerit["c2-rep"])
        assertEquals(2, repMerit["c1-b"])
        assertEquals(3, repMerit["c1-a"])

        // 3. PREV_ROLL_REPEATER_NEW: Promoted by prev roll (c1-a #1, c1-b #2) then Repeater (c2-rep #3)
        val prevRollFirst = previewRollsFor(RollOrderSequence.PREV_ROLL_REPEATER_NEW)
        assertEquals(1, prevRollFirst["c1-a"])
        assertEquals(2, prevRollFirst["c1-b"])
        assertEquals(3, prevRollFirst["c2-rep"])

        // 4. REPEATER_PREV_ROLL_NEW: Repeater first (c2-rep #1) then Promoted by prev roll (c1-a #2, c1-b #3)
        val repPrevRoll = previewRollsFor(RollOrderSequence.REPEATER_PREV_ROLL_NEW)
        assertEquals(1, repPrevRoll["c2-rep"])
        assertEquals(2, repPrevRoll["c1-a"])
        assertEquals(3, repPrevRoll["c1-b"])

        // Also test post-promotion cohort roll reassignment including newly admitted student
        val cohortStudents = listOf(
            Student(
                id = "c1-a",
                cls = 2,
                roll = 1,
                name = "রাকিব",
                x = mapOf(
                    X_KEY_PROMO_STATUS to PROMO_STATUS_PROMOTED,
                    X_KEY_PROMO_PREV_RANK to "2",
                    X_KEY_PROMO_PREV_ROLL to "1"
                )
            ),
            Student(
                id = "c1-b",
                cls = 2,
                roll = 2,
                name = "তানিয়া",
                x = mapOf(
                    X_KEY_PROMO_STATUS to PROMO_STATUS_PROMOTED,
                    X_KEY_PROMO_PREV_RANK to "1",
                    X_KEY_PROMO_PREV_ROLL to "2"
                )
            ),
            Student(
                id = "c2-rep",
                cls = 2,
                roll = 3,
                name = "সাগর",
                x = mapOf(
                    X_KEY_PROMO_STATUS to PROMO_STATUS_REPEATER,
                    X_KEY_PROMO_PREV_ROLL to "4"
                )
            ),
            Student(
                id = "new-1",
                cls = 2,
                roll = 4,
                name = "মীম",
                x = mapOf(X_KEY_PROMO_STATUS to PROMO_STATUS_NEW)
            )
        )
        val cohortRolls = AcademicYearEngine.assignRollsForPromotedCohort(
            cohortStudents = cohortStudents,
            sequence = RollOrderSequence.REPEATER_MERIT_NEW
        )
        assertEquals(1, cohortRolls["c2-rep"])
        assertEquals(2, cohortRolls["c1-b"])
        assertEquals(3, cohortRolls["c1-a"])
        assertEquals(4, cohortRolls["new-1"])
        assertEquals(5, AcademicYearEngine.nextNewAdmissionRoll(cohortStudents))
    }

    @Test
    fun executePromotionPlanSanitizesMarksSeparatesAlumniAndTransfersAndArchivesSourceSession() {
        val rules = DEFAULT_SETTINGS.resultRules.copy(ageBaseDate = "01/01/2026")
        val sourceSettings = DEFAULT_SETTINGS.copy(year = "২০২৬", resultRules = rules)
        val c4Student = Student(
            id = "s-4",
            cls = 4,
            roll = 1,
            name = "নুসরাত",
            guardian = "হাসান",
            m = mapOf("BAN_1_WR" to 70.0, "MATH_3_TOTAL" to 88.0),
            x = mapOf(
                "DAYS_1" to "58",
                "PRES_1" to "56",
                "REM_1" to "চমৎকার",
                "ABS_BAN_2_WR" to "1",
                "CF_BLOOD" to "B+"
            )
        )
        val c5Graduate = Student(
            id = "s-5",
            cls = 5,
            roll = 1,
            name = "তানভীর",
            m = mapOf("BAN_1_WR" to 80.0),
            x = mapOf("CF_BIRTH_REG" to "123456789")
        )
        val c3Transfer = Student(
            id = "s-3",
            cls = 3,
            roll = 2,
            name = "আরিফ"
        )

        val srcSession = AcademicYearSession(
            year = "২০২৬",
            students = listOf(c4Student, c5Graduate, c3Transfer),
            settings = sourceSettings
        )
        val draft = AcademicYearEngine.buildPromotionDraft(
            students = srcSession.students,
            settings = sourceSettings,
            mode = PromotionPresetMode.PROMOTE_ALL
        ).map { row ->
            if (row.student.id == "s-3") {
                row.copy(
                    selectedOutcome = PromotionOutcome.TRANSFERRED,
                    selectedTargetCls = null,
                    note = "বদলি"
                )
            } else {
                row
            }
        }

        val res = AcademicYearEngine.executePromotionPlan(
            sourceSession = srcSession,
            targetYearRaw = "২০২৭",
            draftRows = draft,
            rollOrderSequence = RollOrderSequence.MERIT_REPEATER_NEW,
            nowMs = 9_999_000L
        )

        assertEquals(1, res.promotedCount)
        assertEquals(0, res.repeaterCount)
        assertEquals(1, res.alumniCount)
        assertEquals(1, res.transferredCount)

        // Source session retains original students & marks, and stores leavers by category
        assertEquals(3, res.archivedSourceSession.students.size)
        assertEquals(2, res.archivedSourceSession.archivedLeavers.size)
        val alumniRecord = res.archivedSourceSession.archivedLeavers.first { it.student.id == "s-5" }
        assertEquals(LeaverCategory.ALUMNI, alumniRecord.category)
        assertEquals(5, alumniRecord.sourceCls)
        val transferRecord = res.archivedSourceSession.archivedLeavers.first { it.student.id == "s-3" }
        assertEquals(LeaverCategory.TRANSFERRED, transferRecord.category)
        assertEquals("বদলি", transferRecord.note)

        // New active session has sanitized marks/attendance, promoted class 5, preserved CF_* custom fields
        assertEquals("২০২৭", res.newActiveSession.year)
        assertEquals("২০২৬", res.newActiveSession.promotedFromYear)
        assertEquals("", res.newActiveSession.settings.resultRules.ageBaseDate)
        assertEquals(1, res.newActiveSession.students.size)
        val promoted = res.newActiveSession.students.single()
        assertEquals(5, promoted.cls)
        assertEquals(1, promoted.roll)
        assertTrue(promoted.m.isEmpty())
        assertFalse(promoted.x.containsKey("DAYS_1"))
        assertFalse(promoted.x.containsKey("PRES_1"))
        assertFalse(promoted.x.containsKey("REM_1"))
        assertFalse(promoted.x.containsKey("ABS_BAN_2_WR"))
        assertEquals("B+", promoted.x["CF_BLOOD"])
        assertEquals(PROMO_STATUS_PROMOTED, promoted.x[X_KEY_PROMO_STATUS])
        assertEquals("২০২৬", promoted.x[X_KEY_PROMO_PREV_YEAR])
        assertEquals("4", promoted.x[X_KEY_PROMO_PREV_CLS])
    }

    @Test
    fun workspaceStateSwitchAndLeaverRestoreWorkAcrossYears() {
        val s2026 = AcademicYearSession(
            year = "২০২৬",
            students = listOf(Student(id = "st1", cls = 3, roll = 1, name = "মালিহা")),
            settings = DEFAULT_SETTINGS.copy(year = "২০২৬"),
            updatedAtMs = 100L
        )
        val initial = MultiYearWorkspaceState(
            currentAcademicYear = "২০২৬",
            selectedAcademicYear = "২০২৬",
            sessions = listOf(s2026)
        )

        val (afterLeaver, updated2026) = AcademicYearEngine.recordLeaverInState(
            state = initial,
            year = "২০২৬",
            leaver = ArchivedStudentRecord(
                student = s2026.students.single(),
                category = LeaverCategory.TRANSFERRED,
                sourceCls = 3,
                finalRoll = 1,
                exitYear = "২০২৬",
                note = "অন্যত্র"
            ),
            removeFromActive = true
        )
        assertNotNull(updated2026)
        assertEquals(0, afterLeaver.sessions.single().students.size)
        assertEquals(1, afterLeaver.sessions.single().archivedLeavers.size)

        val (switchedTo2027, _) = AcademicYearEngine.switchOrCreateActiveYearState(
            state = afterLeaver,
            currentStudents = updated2026!!.students,
            currentSettings = updated2026.settings,
            nextYearRaw = "২০২৭",
            carryStudents = false
        )
        assertEquals("২০২৭", switchedTo2027.currentAcademicYear)
        assertEquals("২০২৭", switchedTo2027.selectedAcademicYear)
        assertEquals(2, switchedTo2027.sessions.size)

        // Restore transferred student from 2026 into currently active 2027
        val (afterRestore, restoredStudent) = AcademicYearEngine.restoreLeaverInState(
            state = switchedTo2027,
            exitYear = "২০২৬",
            studentId = "st1",
            targetCls = 4,
            targetRoll = 2
        )
        assertNotNull(restoredStudent)
        assertEquals(4, restoredStudent!!.cls)
        assertEquals(2, restoredStudent.roll)
        assertEquals(0, afterRestore.sessions.first { AcademicYearEngine.isSameYear(it.year, "২০২৬") }.archivedLeavers.size)
        assertEquals(1, afterRestore.sessions.first { AcademicYearEngine.isSameYear(it.year, "২০২৭") }.students.size)
    }

    @Test
    fun backupBundleAndModularSessionsChunkRoundTripMultiYearData() {
        val rules2026 = DEFAULT_SETTINGS.resultRules.copy(rollOrderSequence = RollOrderSequence.REPEATER_MERIT_NEW)
        val sess2026 = AcademicYearSession(
            year = "২০২৬",
            students = listOf(Student(id = "a1", cls = 2, roll = 1, name = "ফাহিম", m = mapOf("BAN_1_WR" to 55.0))),
            settings = DEFAULT_SETTINGS.copy(school = "টেস্ট বিদ্যালয়", year = "২০২৬", resultRules = rules2026),
            archivedLeavers = listOf(
                ArchivedStudentRecord(
                    student = Student(id = "al1", cls = 5, roll = 2, name = "নাদিয়া"),
                    category = LeaverCategory.ALUMNI,
                    sourceCls = 5,
                    finalRoll = 2,
                    exitYear = "২০২৬",
                    note = "৫ম সমাপ্ত"
                )
            ),
            promotedFromYear = "২০২৫",
            updatedAtMs = 1700000000000L
        )
        val sess2027 = AcademicYearSession(
            year = "২০২৭",
            students = listOf(Student(id = "a1", cls = 3, roll = 2, name = "ফাহিম")),
            settings = DEFAULT_SETTINGS.copy(school = "টেস্ট বিদ্যালয়", year = "২০২৭", resultRules = rules2026),
            promotedFromYear = "২০২৬",
            updatedAtMs = 1700000500000L
        )

        val json = Repo.toJson(
            list = sess2027.students,
            st = sess2027.settings,
            currentAcademicYear = "২০২৭",
            academicSessions = listOf(sess2026, sess2027)
        )
        val restored = Repo.fromBackupJson(json)
        assertEquals("২০২৭", restored.currentAcademicYear)
        assertEquals(2, restored.academicSessions.size)
        val r2026 = restored.academicSessions.first { AcademicYearEngine.isSameYear(it.year, "২০২৬") }
        assertEquals(1, r2026.students.size)
        assertEquals(55.0, r2026.students.single().m["BAN_1_WR"]!!, 0.001)
        assertEquals(1, r2026.archivedLeavers.size)
        assertEquals(LeaverCategory.ALUMNI, r2026.archivedLeavers.single().category)
        assertEquals(RollOrderSequence.REPEATER_MERIT_NEW, r2026.settings.resultRules.rollOrderSequence)

        val chunkJson = ModularDriveSyncManager.buildAcademicSessionsJson("২০২৭", listOf(sess2026, sess2027))
        val parsedChunk = ModularDriveSyncManager.parseAcademicSessionsJson(chunkJson)
        assertNotNull(parsedChunk)
        assertEquals("২০২৭", parsedChunk!!.first)
        assertEquals(2, parsedChunk.second.size)
    }
}
