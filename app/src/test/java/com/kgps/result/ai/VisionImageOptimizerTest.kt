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

    @Test
    fun `estimateDocumentSkewDegrees detects tilted table lines and ignores level lines`() {
        val w = 200
        val h = 160

        // 1. Level lines -> should return 0f
        val levelLum = IntArray(w * h) { 242 }
        for (lineY in listOf(35, 55, 75, 95, 115)) {
            for (x in 25 until 175) {
                levelLum[lineY * w + x] = 30
                levelLum[(lineY + 1) * w + x] = 30
            }
        }
        assertEquals(0f, VisionImageOptimizer.estimateDocumentSkewDegrees(levelLum, w, h), 0.01f)

        // 2. Tilted down-to-the-right by ~4.5 degrees -> correction should rotate counter-clockwise (negative deg)
        val tiltedDownRight = IntArray(w * h) { 242 }
        val slope = kotlin.math.tan(Math.toRadians(4.5))
        for (baseY in listOf(35, 55, 75, 95, 115)) {
            for (x in 25 until 175) {
                val y = (baseY + (x - w / 2.0) * slope).toInt()
                if (y in 2 until h - 2) {
                    tiltedDownRight[y * w + x] = 25
                    tiltedDownRight[(y + 1) * w + x] = 25
                }
            }
        }
        val corr = VisionImageOptimizer.estimateDocumentSkewDegrees(tiltedDownRight, w, h)
        assertTrue("Expected corrective angle around -4.5 deg, got $corr", corr in -6.0f..-3.0f)
    }

    @Test
    fun `detectDocumentCropFractions trims dark desk border around bright marksheet`() {
        val w = 200
        val h = 240
        // Dark wooden desk (lum ~45) with centered bright marksheet (lum ~235) inside [28..172, 34..206]
        // Dark border occupies ~14-15% per side, well above darkRef threshold and sheet spans >60%
        val lum = IntArray(w * h) { 45 }
        for (y in 34 until 206) {
            for (x in 28 until 172) {
                lum[y * w + x] = 235
            }
        }
        val detected = VisionImageOptimizer.detectDocumentCropFractions(lum, w, h)
        assertTrue("Expected crop bounds to be detected", detected != null)
        val bounds = detected!!
        // Left/top trimmed inward from 0, right/bottom trimmed inward from 1, with 2.5% safety margin
        assertTrue("Expected leftFrac in 0.08..0.16, got ${bounds.leftFrac}", bounds.leftFrac in 0.08f..0.16f)
        assertTrue("Expected topFrac in 0.08..0.16, got ${bounds.topFrac}", bounds.topFrac in 0.08f..0.16f)
        assertTrue("Expected rightFrac in 0.84..0.92, got ${bounds.rightFrac}", bounds.rightFrac in 0.84f..0.92f)
        assertTrue("Expected bottomFrac in 0.84..0.92, got ${bounds.bottomFrac}", bounds.bottomFrac in 0.84f..0.92f)

        // Uniform light sheet should return null (no unnecessary crop)
        val uniform = IntArray(w * h) { 235 }
        assertEquals(null, VisionImageOptimizer.detectDocumentCropFractions(uniform, w, h))
    }

    @Test
    fun `enhanceBrightTextArgbPixelsInPlace sharpens faint pencil marks and lifts shadows`() {
        val w = 140
        val h = 100
        val brightPixels = IntArray(w * h) { argb(175, 170, 160) } // dim paper (~170 lum)
        // Medium pencil mark (~95 lum on 170 paper) & faint pencil mark (~108 lum)
        for (y in 45..47) {
            for (x in 40..70) {
                brightPixels[y * w + x] = argb(96, 95, 93)
            }
            for (x in 71..95) {
                brightPixels[y * w + x] = argb(110, 108, 106)
            }
        }
        val cleanPixels = brightPixels.copyOf()

        VisionImageOptimizer.enhanceBrightTextArgbPixelsInPlace(brightPixels, w, h)
        VisionImageOptimizer.enhanceDocumentArgbPixelsInPlace(cleanPixels, w, h)

        val paper = channel(brightPixels[10 * w + 10])
        val medPencilBright = channel(brightPixels[46 * w + 55])
        val faintPencilBright = channel(brightPixels[46 * w + 82])
        val faintPencilClean = channel(cleanPixels[46 * w + 82])

        assertTrue("Expected bright white paper (>= 248), got $paper", paper >= 248)
        assertTrue("Expected dark legible medium pencil stroke (<= 85), got $medPencilBright", medPencilBright <= 85)
        assertTrue(
            "Bright-text mode ($faintPencilBright) should darken faint ink further than clean mode ($faintPencilClean)",
            faintPencilBright < faintPencilClean
        )
    }
}

