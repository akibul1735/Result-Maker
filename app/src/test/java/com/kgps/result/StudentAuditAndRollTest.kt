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

        // Re-assign alphabetically from 1 later
        val renumbered = RollAssignmentPlanner.autoAssignAlphabeticalFromOne(updatedAll)
        assertEquals(4, renumbered.size)
        assertEquals(setOf(1, 2, 3, 4), renumbered.values.toSet())
    }

    @Test
    fun `roll zero prints blank in testimonial and seat plan instead of double zero`() {
        assertEquals("", TestimonialPlanner.formatRoll(0, TestimonialConfig()))
        assertEquals("..........", SeatPlanPlanner.formatRoll(0, SeatPlanConfig()))
    }
}
