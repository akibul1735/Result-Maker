package com.kgps.result.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VisionImageOptimizerTest {

    private fun argb(r: Int, g: Int, b: Int, a: Int = 255): Int {
        return ((a and 0xFF) shl 24) or
            ((r and 0xFF) shl 16) or
            ((g and 0xFF) shl 8) or
            (b and 0xFF)
    }

    private fun channel(pixel: Int): Int = pixel and 0xFF

    @Test
    fun `adaptive cleaner lifts shadowed paper to white while preserving dark pen strokes`() {
        val w = 160
        val h = 120
        val pixels = IntArray(w * h)

        // Left half: bright classroom light (warm white 235, 232, 222)
        // Right half: hand shadow (dim gray 132, 128, 120)
        for (y in 0 until h) {
            for (x in 0 until w) {
                pixels[y * w + x] = if (x < w / 2) {
                    argb(235, 232, 222)
                } else {
                    argb(132, 128, 120)
                }
            }
        }

        // Draw a 3px pen stroke in the bright region (x = 30..46, y = 40..42)
        for (y in 40..42) {
            for (x in 30..46) {
                pixels[y * w + x] = argb(40, 45, 70)
            }
        }
        // Draw a 3px pen stroke in the shadowed region (x = 115..131, y = 40..42)
        for (y in 40..42) {
            for (x in 115..131) {
                pixels[y * w + x] = argb(25, 28, 42)
            }
        }

        VisionImageOptimizer.enhanceDocumentArgbPixelsInPlace(pixels, w, h)

        val brightPaperSample = channel(pixels[10 * w + 15])
        val shadowedPaperSample = channel(pixels[10 * w + 140])
        val brightInkSample = channel(pixels[41 * w + 38])
        val shadowedInkSample = channel(pixels[41 * w + 122])

        assertTrue("Bright paper should become crisp white (>= 248), got $brightPaperSample", brightPaperSample >= 248)
        assertTrue("Shadowed paper should be lifted clean (>= 240), got $shadowedPaperSample", shadowedPaperSample >= 240)
        assertTrue("Ink on bright side must stay dark (<= 60), got $brightInkSample", brightInkSample <= 60)
        assertTrue("Ink inside shadow must stay dark (<= 65), got $shadowedInkSample", shadowedInkSample <= 65)
    }

    @Test
    fun `adaptive cleaner preserves grayscale neutrality and handles tiny arrays safely`() {
        val tiny = intArrayOf(argb(120, 80, 40), argb(200, 200, 200))
        VisionImageOptimizer.enhanceDocumentArgbPixelsInPlace(tiny, 2, 1)
        assertEquals(2, tiny.size)

        val w = 64
        val h = 64
        val pixels = IntArray(w * h) { argb(210, 200, 175) }
        for (y in 20..24) {
            for (x in 20..40) {
                pixels[y * w + x] = argb(15, 15, 25)
            }
        }
        VisionImageOptimizer.enhanceDocumentArgbPixelsInPlace(pixels, w, h)
        val p = pixels[22 * w + 30]
        val r = (p ushr 16) and 0xFF
        val g = (p ushr 8) and 0xFF
        val b = p and 0xFF
        assertEquals(r, g)
        assertEquals(g, b)
        assertTrue(r <= 25)
    }
}
