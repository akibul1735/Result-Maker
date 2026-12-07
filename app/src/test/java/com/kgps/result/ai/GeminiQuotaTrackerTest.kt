package com.kgps.result.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiQuotaTrackerTest {

    @Test
    fun `defaultRpmLimitForModel assigns 6 for flash lite, 3 for flash, and 2 for others`() {
        assertEquals(6, GeminiQuotaTracker.defaultRpmLimitForModel("gemini-3.5-flash-lite"))
        assertEquals(6, GeminiQuotaTracker.defaultRpmLimitForModel("models/gemini-3.1-flash-lite-preview"))
        assertEquals(6, GeminiQuotaTracker.defaultRpmLimitForModel("gemini-2.5-flash-lite"))

        assertEquals(3, GeminiQuotaTracker.defaultRpmLimitForModel("gemini-2.5-flash"))
        assertEquals(3, GeminiQuotaTracker.defaultRpmLimitForModel("models/gemini-3-flash"))

        assertEquals(2, GeminiQuotaTracker.defaultRpmLimitForModel("gemini-2.5-pro"))
        assertEquals(2, GeminiQuotaTracker.defaultRpmLimitForModel("gemini-4-hydrogen"))
    }

    @Test
    fun `computeWaitMsFromTimestamps respects 60s sliding window for Option A pacing`() {
        val t0 = 1_000_000L
        val limit = 6
        // 5 requests in last 20 seconds -> 0 wait (under limit 6)
        val underLimit = listOf(t0, t0 + 4_000L, t0 + 8_000L, t0 + 12_000L, t0 + 16_000L)
        assertEquals(0L, GeminiQuotaTracker.computeWaitMsFromTimestamps(underLimit, limit, t0 + 20_000L))

        // 6th request made at t0 + 20s -> at t0 + 22s, 6 active -> must wait until t0 + 60_250
        val atLimit = underLimit + (t0 + 20_000L)
        val waitMs = GeminiQuotaTracker.computeWaitMsFromTimestamps(atLimit, limit, t0 + 22_000L)
        assertEquals(38_250L, waitMs)

        // Once t0 exits 60s window (now = t0 + 61s), 5 active remain -> 0 wait
        assertEquals(0L, GeminiQuotaTracker.computeWaitMsFromTimestamps(atLimit, limit, t0 + 61_000L))
    }

    @Test
    fun `countRequestsInWindow ignores expired timestamps`() {
        val now = 200_000L
        val timestamps = listOf(100_000L, 139_999L, 140_000L, 175_000L, 199_500L)
        assertEquals(3, GeminiQuotaTracker.countRequestsInWindow(timestamps, now, windowMs = 60_000L))
        assertTrue(GeminiQuotaTracker.computeWaitMsFromTimestamps(timestamps, rpmLimit = 3, nowMs = now) > 0L)
    }
}
