package com.kgps.result.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ConfirmedImageStoreTest {

    @Test
    fun `computeFileHash returns stable sha256 for identical bytes and null when missing`() {
        val tempA = File.createTempFile("sheet_a_", ".jpg")
        val tempB = File.createTempFile("sheet_b_", ".jpg")
        val tempDiff = File.createTempFile("sheet_diff_", ".jpg")
        try {
            val payload = "kgps-marksheet-image-bytes-v1".toByteArray()
            tempA.writeBytes(payload)
            tempB.writeBytes(payload)
            tempDiff.writeBytes("kgps-marksheet-image-bytes-v2".toByteArray())

            val hashA = ConfirmedImageStore.computeFileHash(tempA.absolutePath)
            val hashB = ConfirmedImageStore.computeFileHash(tempB.absolutePath)
            val hashDiff = ConfirmedImageStore.computeFileHash(tempDiff.absolutePath)

            assertNotNull(hashA)
            assertEquals(64, hashA!!.length)
            assertEquals(hashA, hashB)
            assertNotEquals(hashA, hashDiff)
            assertNull(ConfirmedImageStore.computeFileHash(null))
            assertNull(ConfirmedImageStore.computeFileHash("${tempA.absolutePath}_nonexistent"))
        } finally {
            tempA.delete()
            tempB.delete()
            tempDiff.delete()
        }
    }

    @Test
    fun `QueuedScanPage preserves confirmation metadata across copy`() {
        val page = QueuedScanPage(
            id = "p1",
            sourceCachePath = "/tmp/p1.jpg",
            originalCachePath = "/tmp/p1_orig.jpg",
            imageHash = "abc123",
            isConfirmedAdded = false,
            confirmedNote = null
        )
        assertFalse(page.isConfirmedAdded)

        val confirmed = page.copy(
            isConfirmedAdded = true,
            confirmedNote = "তৃতীয় শ্রেণি · গণিত · ১২ জন"
        )
        assertTrue(confirmed.isConfirmedAdded)
        assertEquals("abc123", confirmed.imageHash)
        assertEquals("তৃতীয় শ্রেণি · গণিত · ১২ জন", confirmed.confirmedNote)
    }
}
