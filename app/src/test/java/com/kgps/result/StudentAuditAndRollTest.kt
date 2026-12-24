package com.kgps.result

import com.google.firebase.Timestamp
import com.kgps.result.cloud.StudentSyncMeta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class StudentAuditAndRollTest {

    @Test
    fun `create stamps admission date and timestamp without premature edit timestamp`() {
        val tCreate = 1_764_640_518_000L
        val draft = createEmptyStudent(cls = 3, roll = 0).copy(name = "সাদিয়া আক্তার")

        val created = StudentAuditHelper.stampForSave(
            candidate = draft,
            existing = null,
            canManageStudents = true,
            nowMillis = tCreate
        )

        assertEquals(tCreate.toString(), created.x[X_KEY_ADMISSION_AT])
        assertTrue(created.x[X_KEY_ADMISSION_DATE]?.isNotBlank() == true)
        assertNull(created.x[X_KEY_EDITED_AT])

        val display = StudentAuditHelper.resolveDisplay(created, syncMeta = null)
        assertEquals(created.x[X_KEY_ADMISSION_DATE], display.admissionDateBn)
        assertTrue(display.admissionTimestampBn.isNotBlank())
        assertEquals("", display.editTimestampBn)
    }

    @Test
    fun `noop save does not stamp edit timestamp while real edit stamps edit timestamp and preserves admission`() {
        val tCreate = 1_764_640_000_000L
        val tEdit = 1_764_645_000_000L
        val existing = StudentAuditHelper.stampForCreate(
            createEmptyStudent(cls = 2, roll = 0).copy(name = "রাফি হাসান"),
            nowMillis = tCreate
        )

        val noopSaved = StudentAuditHelper.stampForSave(
            candidate = existing.copy(),
            existing = existing,
            canManageStudents = true,
            nowMillis = tEdit
        )
        assertNull(noopSaved.x[X_KEY_EDITED_AT])

        val edited = StudentAuditHelper.stampForSave(
            candidate = existing.copy(roll = 14, mobile = "01711223344"),
            existing = existing,
            canManageStudents = true,
            nowMillis = tEdit
        )
        assertEquals(tCreate.toString(), edited.x[X_KEY_ADMISSION_AT])
        assertEquals(existing.x[X_KEY_ADMISSION_DATE], edited.x[X_KEY_ADMISSION_DATE])
        assertEquals(tEdit.toString(), edited.x[X_KEY_EDITED_AT])

        val display = StudentAuditHelper.resolveDisplay(
            edited,
            StudentSyncMeta(updatedByName = "প্রধান শিক্ষক", updatedAt = Timestamp(Date(tEdit)))
        )
        assertTrue(display.editTimestampBn.isNotBlank())
        assertEquals("প্রধান শিক্ষক", display.lastEditorName)
    }

    @Test
    fun `non manager teacher save leaves system audit x keys untouched`() {
        val base = createEmptyStudent(cls = 4, roll = 2).copy(name = "আরিফ")
        val afterMarkEdit = StudentAuditHelper.stampForSave(
            candidate = base.copy(m = mapOf("BAN_1_WR" to 55.0)),
            existing = base,
            canManageStudents = false,
            nowMillis = 1_764_650_000_000L
        )
        assertNull(afterMarkEdit.x[X_KEY_EDITED_AT])
        assertNull(afterMarkEdit.x[X_KEY_ADMISSION_AT])

        assertTrue(isSystemAuditXKey(X_KEY_ADMISSION_DATE))
        assertTrue(isSystemAuditXKey(X_KEY_ADMISSION_AT))
        assertTrue(isSystemAuditXKey(X_KEY_EDITED_AT))
        assertFalse(isSystemAuditXKey("DAYS_1"))
    }

    @Test
    fun `auto assign after max orders rollless students by admission timestamp and supports later roll changes`() {
        val s1 = createEmptyStudent(1, 1).copy(id = "s1", name = "করিম")
        val s2 = createEmptyStudent(1, 2).copy(id = "s2", name = "রহিম")
        val sNewLate = createEmptyStudent(1, 0).copy(
            id = "s3",
            name = "অমি",
            x = mapOf(X_KEY_ADMISSION_AT to "2000")
        )
        val sNewEarly = createEmptyStudent(1, 0).copy(
            id = "s4",
            name = "তানিয়া",
            x = mapOf(X_KEY_ADMISSION_AT to "1000")
        )
        val classList = listOf(s1, s2, sNewLate, sNewEarly)

        val assigned = RollAssignmentPlanner.autoAssignAfterMax(
            classStudents = classList,
            currentRolls = classList.associate { it.id to it.roll }
        )
        assertEquals(1, assigned["s1"])
        assertEquals(2, assigned["s2"])
        // Earlier admission gets 3, later admission gets 4
        assertEquals(3, assigned["s4"])
        assertEquals(4, assigned["s3"])

        // Duplicate roll detection
        val dupMap = assigned + ("s3" to 2)
        val dups = RollAssignmentPlanner.findDuplicateRolls(classList, dupMap)
        assertTrue(dups.containsKey(2))
        assertEquals(2, dups[2]?.size)

        // Applying roll updates stamps EDIT_AT only on modified students while keeping ADM_AT
        val tUpdate = 1_764_660_000_000L
        val (updatedAll, changedCount) = RollAssignmentPlanner.applyRollUpdates(
            allStudents = classList,
            cls = 1,
            draftRolls = assigned,
            nowMillis = tUpdate
        )
        assertEquals(2, changedCount)
        val updatedS1 = updatedAll.first { it.id == "s1" }
        val updatedS4 = updatedAll.first { it.id == "s4" }
        assertNull(updatedS1.x[X_KEY_EDITED_AT])
        assertEquals(3, updatedS4.roll)
        assertEquals("1000", updatedS4.x[X_KEY_ADMISSION_AT])
        assertEquals(tUpdate.toString(), updatedS4.x[X_KEY_EDITED_AT])

        // Zero roll never wipes out an existing student's roll (non-destructive rule)
        val (afterZeroTry, zeroChanged) = RollAssignmentPlanner.applyRollUpdates(
            allStudents = updatedAll,
            cls = 1,
            draftRolls = mapOf("s1" to 0),
            nowMillis = tUpdate + 1000L
        )
        assertEquals(0, zeroChanged)
        assertEquals(1, afterZeroTry.first { it.id == "s1" }.roll)
    }

    @Test
    fun `three tier roll planner orders promoted merit then repeaters serial then new admissions by date time without deleting`() {
        val settings = Settings()
        // Class 1 students promoted to Class 2 (p2 has higher merit rank than p1)
        val p1 = createEmptyStudent(1, 1).copy(
            id = "p1",
            name = "রাফি",
            m = mapOf("BAN_1_WR" to 60.0, "ENG_1_WR" to 60.0, "MATH_1_WR" to 60.0),
            x = mapOf(X_KEY_PROMO_STATUS to PROMO_STATUS_PROMOTED)
        )
        val p2 = createEmptyStudent(1, 2).copy(
            id = "p2",
            name = "মীম",
            m = mapOf("BAN_1_WR" to 92.0, "ENG_1_WR" to 94.0, "MATH_1_WR" to 95.0),
            x = mapOf(X_KEY_PROMO_STATUS to PROMO_STATUS_PROMOTED)
        )

        // Class 2 repeaters (r2 has lower serial / roll 4 than r1 roll 9)
        val r1 = createEmptyStudent(2, 9).copy(
            id = "r1",
            name = "তানভীর",
            x = mapOf(X_KEY_PROMO_STATUS to PROMO_STATUS_REPEATER)
        )
        val r2 = createEmptyStudent(2, 4).copy(
            id = "r2",
            name = "সাদিয়া",
            x = mapOf(X_KEY_PROMO_STATUS to PROMO_STATUS_REPEATER)
        )

        // Class 2 new admissions (same day, earlier timestamp goes first; earlier day goes before both)
        val nLaterDay = createEmptyStudent(2, 0).copy(
            id = "n_late",
            name = "অমি",
            x = mapOf(
                X_KEY_PROMO_STATUS to PROMO_STATUS_NEW,
                X_KEY_ADMISSION_DATE to "05/01/2026",
                X_KEY_ADMISSION_AT to "1767571200000"
            )
        )
        val nEarlyDay = createEmptyStudent(2, 0).copy(
            id = "n_early",
            name = "নুসরাত",
            x = mapOf(
                X_KEY_PROMO_STATUS to PROMO_STATUS_NEW,
                X_KEY_ADMISSION_DATE to "02/01/2026",
                X_KEY_ADMISSION_AT to "1767312000000"
            )
        )

        // Class 2 Hold & Transferred students (must NOT be deleted and must NOT collide with rolls 1..6)
        val held = createEmptyStudent(2, 1).copy(
            id = "h1",
            name = "হাসান",
            x = mapOf(X_KEY_PROMO_STATUS to PROMO_STATUS_HOLD)
        )
        val moved = createEmptyStudent(2, 2).copy(
            id = "t1",
            name = "সুমাইয়া",
            x = mapOf(X_KEY_PROMO_STATUS to PROMO_STATUS_TRANSFERRED)
        )

        val all = listOf(p1, p2, r1, r2, nLaterDay, nEarlyDay, held, moved)
        val draft = RollAssignmentPlanner.buildInitialDraftRows(all, settings)
        val byId = draft.associateBy { it.student.id }

        // Tier 1: Promoted from Class 1 into Class 2 by final merit rank
        assertEquals(2, byId["p2"]?.targetCls)
        assertEquals(1, byId["p2"]?.effectiveRoll) // higher marks -> roll 1
        assertEquals(2, byId["p1"]?.targetCls)
        assertEquals(2, byId["p1"]?.effectiveRoll) // lower marks -> roll 2

        // Tier 2: Repeaters staying in Class 2 after promoted students, by serial/prev roll
        assertEquals(3, byId["r2"]?.effectiveRoll) // serial 4 -> roll 3
        assertEquals(4, byId["r1"]?.effectiveRoll) // serial 9 -> roll 4

        // Tier 3: New admissions after repeaters, FCFS by admission date
        assertEquals(5, byId["n_early"]?.effectiveRoll) // 02/01/2026 -> roll 5
        assertEquals(6, byId["n_late"]?.effectiveRoll) // 05/01/2026 -> roll 6

        // No duplicates despite Hold student keeping roll 1 and Transferred keeping roll 2
        assertTrue(RollAssignmentPlanner.findTargetClassDuplicateRolls(draft).isEmpty())

        // Short rule notes mention the logic cleanly in Bangla
        assertTrue(RollAssignmentPlanner.buildShortRuleNoteBn(byId["p2"]!!, settings).contains("মেধাক্রম"))
        assertTrue(RollAssignmentPlanner.buildShortRuleNoteBn(byId["r2"]!!, settings).contains("প্রমোশনকৃতদের পরে"))
        assertTrue(RollAssignmentPlanner.buildShortRuleNoteBn(byId["n_early"]!!, settings).contains("আগে আসলে আগে"))
        assertTrue(RollAssignmentPlanner.buildShortRuleNoteBn(byId["h1"]!!, settings).contains("সংরক্ষিত"))
        assertTrue(RollAssignmentPlanner.buildShortRuleNoteBn(byId["t1"]!!, settings).contains("মুছে ফেলা হবে না"))

        // Applying decisions keeps ALL 8 students intact and preserves old rolls for Hold & Transferred
        val (updated, changed) = RollAssignmentPlanner.applyRollChangeDecisions(all, draft, nowMillis = 1_800_000_000_000L)
        assertEquals(8, updated.size)
        assertTrue(changed > 0)
        assertEquals(1, updated.first { it.id == "h1" }.roll)
        assertEquals(2, updated.first { it.id == "t1" }.roll)
        assertEquals(2, updated.first { it.id == "p2" }.cls)
        assertEquals(1, updated.first { it.id == "p2" }.roll)
        assertEquals(6, updated.first { it.id == "n_late" }.roll)
    }

    @Test
    fun `roll zero prints blank in testimonial and seat plan instead of double zero`() {
        assertEquals("", TestimonialPlanner.formatRoll(0, TestimonialConfig()))
        assertEquals("..........", SeatPlanPlanner.formatRoll(0, SeatPlanConfig()))
    }
}
