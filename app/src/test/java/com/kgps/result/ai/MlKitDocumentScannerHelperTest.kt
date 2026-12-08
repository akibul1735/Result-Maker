package com.kgps.result.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MlKitDocumentScannerHelperTest {

    @Test
    fun `shouldResetStaleLock handles unlocked, missing timestamp, active, and expired states`() {
        assertFalse(
            MlKitDocumentScannerHelper.shouldResetStaleLock(
                isLocked = false,
                startedAtMs = 0L,
                nowMs = 50_000L,
                timeoutMs = 20_000L
            )
        )
        assertTrue(
            MlKitDocumentScannerHelper.shouldResetStaleLock(
                isLocked = true,
                startedAtMs = 0L,
                nowMs = 1_000L,
                timeoutMs = 20_000L
            )
        )
        assertFalse(
            MlKitDocumentScannerHelper.shouldResetStaleLock(
                isLocked = true,
                startedAtMs = 10_000L,
                nowMs = 29_999L,
                timeoutMs = 20_000L
            )
        )
        assertTrue(
            MlKitDocumentScannerHelper.shouldResetStaleLock(
                isLocked = true,
                startedAtMs = 10_000L,
                nowMs = 30_000L,
                timeoutMs = 20_000L
            )
        )
    }

    @Test
    fun `extractScannedPageUris returns empty list safely for null intent`() {
        assertEquals(emptyList<Any>(), MlKitDocumentScannerHelper.extractScannedPageUris(null))
    }
}
