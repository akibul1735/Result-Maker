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

    @Test
    fun `estimateDocumentSkewDegrees handles steep 11-degree tilt despite dense vertical column lines`() {
        val w = 240
        val h = 200
        val angleDeg = 11.2
        val rad = Math.toRadians(angleDeg)
        val sinA = kotlin.math.sin(rad)
        val cosA = kotlin.math.cos(rad)
        val lum = IntArray(w * h) { 232 }
        val cx = w / 2.0
        val cy = h / 2.0

        // Draw tilted marksheet grid: 6 horizontal table lines + 8 heavy vertical column lines
        fun drawRotPixel(x0: Int, y0: Int) {
            val rx = (cx + (x0 - cx) * cosA - (y0 - cy) * sinA).toInt()
            val ry = (cy + (x0 - cx) * sinA + (y0 - cy) * cosA).toInt()
            if (rx in 1 until w - 1 && ry in 1 until h - 1) {
                lum[ry * w + rx] = 28
                lum[(ry + 1) * w + rx] = 28
            }
        }
        for (lineY in listOf(35, 60, 85, 110, 135, 160)) {
            for (x in 30 until 210) drawRotPixel(x, lineY)
        }
        for (colX in listOf(35, 60, 85, 110, 135, 160, 185, 205)) {
            for (y in 35 until 162) drawRotPixel(colX, y)
        }

        val corr = VisionImageOptimizer.estimateDocumentSkewDegrees(lum, w, h)
        assertTrue(
            "Expected corrective angle near -11.2 deg despite vertical column lines, got $corr",
            corr in -13.0f..-9.5f
        )
    }

    @Test
    fun `detectDocumentCropBoundsFromArgb separates warm wooden table and narrow 8pct borders while keeping shadowed paper`() {
        val w = 200
        val h = 240

        // 1. Warm brown wooden table (lum ~125, high chroma) with dim white paper (lum ~170, neutral chroma)
        val woodPx = IntArray(w * h)
        val woodLum = IntArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val onPaper = x in 20 until 180 && y in 24 until 216
                val r = if (onPaper) 172 else 166
                val g = if (onPaper) 170 else 112
                val b = if (onPaper) 166 else 68
                woodPx[y * w + x] = argb(r, g, b)
                woodLum[y * w + x] = (77 * r + 150 * g + 29 * b) shr 8
            }
        }
        val woodBounds = VisionImageOptimizer.detectDocumentCropBoundsFromArgb(woodPx, woodLum, w, h)
        assertTrue("Expected colored wooden desk border to be detected", woodBounds != null)
        assertTrue("Expected leftFrac in 0.05..0.12, got ${woodBounds!!.leftFrac}", woodBounds.leftFrac in 0.05f..0.12f)
        assertTrue("Expected topFrac in 0.05..0.12, got ${woodBounds.topFrac}", woodBounds.topFrac in 0.05f..0.12f)
        assertTrue("Expected rightFrac in 0.88..0.95, got ${woodBounds.rightFrac}", woodBounds.rightFrac in 0.88f..0.95f)
        assertTrue("Expected bottomFrac in 0.88..0.95, got ${woodBounds.bottomFrac}", woodBounds.bottomFrac in 0.88f..0.95f)

        // 2. Narrow ~8% dark border on only bottom-left sides (smaller than old 15th percentile floor)
        val narrowPx = IntArray(w * h)
        val narrowLum = IntArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val inDesk = x < 16 || y >= 220
                val c = if (inDesk) argb(35, 35, 35) else argb(232, 232, 228)
                narrowPx[y * w + x] = c
                narrowLum[y * w + x] = if (inDesk) 35 else 231
            }
        }
        val narrowBounds = VisionImageOptimizer.detectDocumentCropBoundsFromArgb(narrowPx, narrowLum, w, h, padFrac = 0.015f)
        assertTrue("Expected narrow 8% border on 2 sides to be cropped", narrowBounds != null)
        assertTrue("Expected left trim >= 0.04, got ${narrowBounds!!.leftFrac}", narrowBounds.leftFrac >= 0.04f)
        assertTrue("Expected bottom trim <= 0.96, got ${narrowBounds.bottomFrac}", narrowBounds.bottomFrac <= 0.96f)

        // 3. Soft hand shadow on one corner of full-bleed white marksheet should NOT crop paper
        val shadowPx = IntArray(w * h)
        val shadowLum = IntArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val inShadowCorner = x < 75 && y < 85
                val r = if (inShadowCorner) 156 else 234
                val g = if (inShadowCorner) 154 else 232
                val b = if (inShadowCorner) 148 else 228
                shadowPx[y * w + x] = argb(r, g, b)
                shadowLum[y * w + x] = (77 * r + 150 * g + 29 * b) shr 8
            }
        }
        val shadowBounds = VisionImageOptimizer.detectDocumentCropBoundsFromArgb(shadowPx, shadowLum, w, h)
        assertEquals("Soft hand shadow corner should not trigger false inward crop", null, shadowBounds)
    }

    @Test
    fun `estimateDocumentSkewDegrees detects gentle 1_4 degree tilt on single-pixel table rules`() {
        val w = 360
        val h = 280
        val angleDeg = 1.4
        val slope = kotlin.math.tan(Math.toRadians(angleDeg))
        val lum = IntArray(w * h) { 236 }

        // Draw strictly 1px-thick horizontal rules across the page (previously cancelled by central diff!)
        for (baseY in listOf(42, 74, 106, 138, 170, 202, 234)) {
            for (x in 30 until 330) {
                val y = kotlin.math.round(baseY + (x - w / 2.0) * slope).toInt()
                if (y in 2 until h - 2) {
                    lum[y * w + x] = 48
                }
            }
        }

        val corr = VisionImageOptimizer.estimateDocumentSkewDegrees(lum, w, h)
        assertTrue("Expected fine 1px-line corrective angle around -1.4 deg, got $corr", corr in -2.1f..-0.8f)
    }

    @Test
    fun `enhanceDocumentArgbPixelsInPlace keeps pen core jet black and preserves stroke shoulder thickness`() {
        val w = 120
        val h = 100
        val pixels = IntArray(w * h) { argb(226, 224, 220) }

        // Simulate realistic blurred 3px camera stroke: shoulder (y=40,42) + ink core (y=41)
        for (x in 30..85) {
            pixels[40 * w + x] = argb(128, 130, 140) // antialiased outer edge shoulder
            pixels[41 * w + x] = argb(76, 80, 96)    // real ballpoint ink core
            pixels[42 * w + x] = argb(128, 130, 140)
        }

        VisionImageOptimizer.enhanceDocumentArgbPixelsInPlace(pixels, w, h)

        val paper = channel(pixels[15 * w + 50])
        val core = channel(pixels[41 * w + 55])
        val shoulder = channel(pixels[40 * w + 55])

        assertTrue("Paper should remain clean white (>= 248), got $paper", paper >= 248)
        assertTrue("Real pen core should map to jet black (<= 10), got $core", core <= 10)
        assertTrue("Antialiased stroke shoulder must remain dark (<= 85) to keep stroke thickness, got $shoulder", shoulder <= 85)
    }

    @Test
    fun `detectDocumentQuadFromArgb recovers angled trapezoidal paper corners over desk`() {
        val w = 240
        val h = 280
        val px = IntArray(w * h)
        val lum = IntArray(w * h)

        // Trapezoidal bright sheet:
        // Top edge tapers from (36, 28) to (204, 42)
        // Bottom edge flares from (18, 250) to (222, 238)
        for (y in 0 until h) {
            val yt = ((y - 28f) / 222f).coerceIn(0f, 1f)
            val leftEdge = 36f + (18f - 36f) * yt
            val rightEdge = 204f + (222f - 204f) * yt
            for (x in 0 until w) {
                val xt = ((x - 24f) / 192f).coerceIn(0f, 1f)
                val topEdge = 28f + (42f - 28f) * xt
                val botEdge = 250f + (238f - 250f) * xt
                val onPaper = x >= leftEdge && x <= rightEdge && y >= topEdge && y <= botEdge
                val r = if (onPaper) 232 else 150
                val g = if (onPaper) 230 else 108
                val b = if (onPaper) 225 else 72
                px[y * w + x] = argb(r, g, b)
                lum[y * w + x] = (77 * r + 150 * g + 29 * b) shr 8
            }
        }

        val quad = VisionImageOptimizer.detectDocumentQuadFromArgb(px, lum, w, h)
        assertTrue("Expected trapezoidal 4-corner quad to be detected", quad != null)
        val q = quad!!
        assertTrue("Expected top-left X near 36/240 (0.10..0.20), got ${q.tlX}", q.tlX in 0.10f..0.20f)
        assertTrue("Expected bottom-left X wider than top-left X", q.blX < q.tlX - 0.03f)
        assertTrue("Expected top-right Y noticeably lower than top-left Y", q.trY > q.tlY + 0.025f)
        assertTrue("Expected bottom-right X wider than top-right X", q.brX > q.trX + 0.03f)
    }

    @Test
    fun `detectDocumentCropBoundsFromArgb rejects cool-tinted desk while keeping neutral shadow`() {
        val w = 180
        val h = 220
        val px = IntArray(w * h)
        val lum = IntArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val onPaper = x in 18 until 162 && y in 22 until 198
                // Cool blue-gray slate desk (chroma ~20, tint diff >= 18) surrounding white paper
                val r = if (onPaper) 228 else 155
                val g = if (onPaper) 226 else 166
                val b = if (onPaper) 222 else 182
                px[y * w + x] = argb(r, g, b)
                lum[y * w + x] = (77 * r + 150 * g + 29 * b) shr 8
            }
        }
        val bounds = VisionImageOptimizer.detectDocumentCropBoundsFromArgb(px, lum, w, h)
        assertTrue("Cool-tinted slate desk should be trimmed cleanly", bounds != null)
        assertTrue("Left border trimmed inward", bounds!!.leftFrac in 0.04f..0.14f)
        assertTrue("Right border trimmed inward", bounds.rightFrac in 0.86f..0.96f)
    }

    @Test
    fun `findInscribedOpaqueBounds eliminates transparent corner wedges after rotation`() {
        val w = 200
        val h = 240
        val cx = w / 2.0
        val cy = h / 2.0
        val rad = Math.toRadians(-7.0)
        val cosA = kotlin.math.cos(rad)
        val sinA = kotlin.math.sin(rad)
        val pixels = IntArray(w * h)

        // Simulate a 170x210 sheet rotated 7 degrees into a 200x240 transparent canvas
        for (y in 0 until h) {
            for (x in 0 until w) {
                val ox = (x - cx) * cosA - (y - cy) * sinA + 85.0
                val oy = (x - cx) * sinA + (y - cy) * cosA + 105.0
                val inside = ox >= 0.0 && ox < 170.0 && oy >= 0.0 && oy < 210.0
                pixels[y * w + x] = if (inside) argb(240, 240, 240, 255) else argb(0, 0, 0, 0)
            }
        }

        val bounds = VisionImageOptimizer.findInscribedOpaqueBounds(pixels, w, h)
        assertTrue("Expected inscribed opaque rectangle to be found", bounds != null)
        val b = bounds!!
        val x0 = kotlin.math.ceil((b.leftFrac * w).toDouble()).toInt()
        val y0 = kotlin.math.ceil((b.topFrac * h).toDouble()).toInt()
        val x1 = kotlin.math.floor((b.rightFrac * w).toDouble()).toInt() - 1
        val y1 = kotlin.math.floor((b.bottomFrac * h).toDouble()).toInt() - 1

        assertTrue("Inscribed box should retain substantial width (> 0.65)", b.rightFrac - b.leftFrac > 0.65f)
        assertTrue("Inscribed box should retain substantial height (> 0.65)", b.bottomFrac - b.topFrac > 0.65f)
        for ((tx, ty) in listOf(x0 to y0, x1 to y0, x0 to y1, x1 to y1)) {
            val alpha = (pixels[ty * w + tx] ushr 24) and 0xFF
            assertTrue("Corner ($tx,$ty) inside inscribed bounds must be 100% opaque, got alpha=$alpha", alpha == 255)
        }
    }

    @Test
    fun `enhanceDocumentArgbPixelsInPlace keeps printed stroke thick and white loop counters open`() {
        val w = 120
        val h = 100
        val pixels = IntArray(w * h) { argb(228, 226, 222) }

        // Draw a small Bengali-like box glyph outline around a 3px-wide bright white counter (x=54..56, y=44..46)
        // Outer shoulders at distance 1px have antialiased lum ~136; solid core lum ~52
        for (y in 40..50) {
            for (x in 50..60) {
                val onStroke = (y in 41..42 || y in 48..49 || x in 51..52 || x in 58..59) &&
                    x in 51..59 && y in 41..49
                val inCounter = x in 54..56 && y in 44..46
                val isShoulder = !onStroke && !inCounter && x in 50..60 && y in 40..50 &&
                    (y == 43 || y == 47 || x == 53 || x == 57)
                pixels[y * w + x] = when {
                    onStroke -> argb(52, 52, 56)
                    isShoulder -> argb(136, 136, 140)
                    inCounter -> argb(218, 216, 212) // light gray anti-ringed white hole inside glyph
                    else -> argb(228, 226, 222)
                }
            }
        }

        VisionImageOptimizer.enhanceDocumentArgbPixelsInPlace(pixels, w, h)

        val strokeCore = channel(pixels[41 * w + 55])
        val shoulder = channel(pixels[43 * w + 55])
        val loopCenter = channel(pixels[45 * w + 55])

        assertTrue("Printed black core should be jet black (<= 10), got $strokeCore", strokeCore <= 10)
        assertTrue("Printed stroke shoulder should stay dark (<= 85) preserving stroke thickness, got $shoulder", shoulder <= 85)
        assertTrue("Interior white character loop must stay open/bright (>= 225), got $loopCenter", loopCenter >= 225)
    }

    @Test
    fun `enhanceMagicColorArgbPixelsInPlace whitens shadowed warm paper while preserving blue and red ink colors`() {
        val w = 140
        val h = 100
        val pixels = IntArray(w * h)

        // Left half: warm yellowish classroom paper; right half: shadowed warm paper
        for (y in 0 until h) {
            for (x in 0 until w) {
                pixels[y * w + x] = if (x < w / 2) {
                    argb(232, 224, 198)
                } else {
                    argb(148, 142, 122)
                }
            }
        }
        // Blue ballpoint stroke on left side
        for (y in 35..38) {
            for (x in 20..50) {
                pixels[y * w + x] = argb(26, 62, 178)
            }
        }
        // Red rubber-stamp stroke in shadow on right side
        for (y in 60..63) {
            for (x in 90..120) {
                pixels[y * w + x] = argb(150, 32, 34)
            }
        }

        VisionImageOptimizer.enhanceMagicColorArgbPixelsInPlace(pixels, w, h)

        val warmPaper = pixels[15 * w + 25]
        val shadowedPaper = pixels[15 * w + 115]
        val wpR = (warmPaper ushr 16) and 0xFF
        val wpG = (warmPaper ushr 8) and 0xFF
        val wpB = warmPaper and 0xFF
        val spR = (shadowedPaper ushr 16) and 0xFF
        val spG = (shadowedPaper ushr 8) and 0xFF
        val spB = shadowedPaper and 0xFF

        assertTrue("Warm paper should whiten (>= 245 across channels), got ($wpR,$wpG,$wpB)", wpR >= 245 && wpG >= 245 && wpB >= 245)
        assertTrue("Shadowed paper should whiten (>= 240 across channels), got ($spR,$spG,$spB)", spR >= 240 && spG >= 240 && spB >= 240)

        val blueInk = pixels[36 * w + 35]
        val biR = (blueInk ushr 16) and 0xFF
        val biB = blueInk and 0xFF
        assertTrue("Blue pen ink must preserve strong blue dominance (B - R >= 70), got R=$biR, B=$biB", biB - biR >= 70)

        val redStamp = pixels[61 * w + 105]
        val rsR = (redStamp ushr 16) and 0xFF
        val rsB = redStamp and 0xFF
        assertTrue("Red stamp in shadow must preserve strong red dominance (R - B >= 70), got R=$rsR, B=$rsB", rsR - rsB >= 70)
    }

    @Test
    fun `applyCrispUnsharpInPlace sharpens soft stroke edge without altering uniform background`() {
        val w = 32
        val h = 32
        val pixels = IntArray(w * h) { argb(230, 230, 230) }
        for (y in 12..18) {
            for (x in 10..20) {
                pixels[y * w + x] = argb(40, 40, 40)
            }
        }
        for (x in 10..20) {
            pixels[11 * w + x] = argb(120, 120, 120)
        }
        val beforeBg = channel(pixels[4 * w + 4])
        val beforeDarkEdge = channel(pixels[12 * w + 15])
        val beforeLightEdge = channel(pixels[11 * w + 15])

        VisionImageOptimizer.applyCrispUnsharpInPlace(pixels, w, h, strength = 0.28f)

        val afterBg = channel(pixels[4 * w + 4])
        val afterDarkEdge = channel(pixels[12 * w + 15])
        val afterLightEdge = channel(pixels[11 * w + 15])

        assertEquals("Uniform paper should stay untouched", beforeBg, afterBg)
        assertTrue("Dark stroke edge should crisp darker ($beforeDarkEdge -> $afterDarkEdge)", afterDarkEdge < beforeDarkEdge)
        assertTrue("Edge contrast separation should increase", (afterLightEdge - afterDarkEdge) > (beforeLightEdge - beforeDarkEdge))
    }

    @Test
    fun `detectDocumentQuadFromArgb detects front sheet when stacked over other white sheets with narrow desk corners`() {
        val w = 240
        val h = 320
        val px = IntArray(w * h)
        val lum = IntArray(w * h)

        // Simulate screenshot geometry:
        // Front sheet occupies x in [18..216] (7.5%..90%), y in [10..308] (3.1%..96.25%)
        // Underlying white back sheets poke out to x in [2..18] on left (y in 25..240),
        // x in [216..237] on right (y in 45..200), and y in [308..319] on bottom (x in 30..205),
        // leaving dark wooden/black desk at corners and top edge, with 2px shadow seams between sheets.
        for (y in 0 until h) {
            for (x in 0 until w) {
                val onFront = x in 18..216 && y in 10..308
                val onBackLeft = !onFront && x in 2..17 && y in 26..245
                val onBackRight = !onFront && x in 217..237 && y in 46..198
                val onBackBot = !onFront && y in 309 until h && x in 32..204
                val onSeam = (onFront && (x == 18 || x == 216 || y == 10 || y == 308)) ||
                    (onBackLeft && x == 17) ||
                    (onBackRight && x == 217) ||
                    (onBackBot && y == 309)

                val (r, g, b) = when {
                    onSeam -> Triple(132, 130, 128)
                    onFront -> Triple(236, 234, 230)
                    onBackLeft || onBackRight || onBackBot -> Triple(216, 214, 210)
                    else -> Triple(54, 34, 30) // dark reddish-brown desk/edge
                }
                px[y * w + x] = argb(r, g, b)
                lum[y * w + x] = (77 * r + 150 * g + 29 * b) shr 8
            }
        }

        // Draw printed table lines inside the front sheet to verify interior borders don't hijack outer paper edge
        for (y in 44..245) {
            px[y * w + 32] = argb(30, 30, 30)
            lum[y * w + 32] = 30
            px[y * w + 202] = argb(30, 30, 30)
            lum[y * w + 202] = 30
        }
        for (x in 32..202) {
            px[44 * w + x] = argb(30, 30, 30)
            lum[44 * w + x] = 30
            px[245 * w + x] = argb(30, 30, 30)
            lum[245 * w + x] = 30
        }

        val quad = VisionImageOptimizer.detectDocumentQuadFromArgb(px, lum, w, h)
        assertTrue("Expected stacked front sheet quad to be detected", quad != null)
        val q = quad!!
        assertTrue("Expected tlX near 18/240 (0.05..0.11), got ${q.tlX}", q.tlX in 0.05f..0.11f)
        assertTrue("Expected trX near 216/240 (0.86..0.93), got ${q.trX}", q.trX in 0.86f..0.93f)
        assertTrue("Expected tlY near 10/320 (0.015..0.06), got ${q.tlY}", q.tlY in 0.015f..0.06f)
        assertTrue("Expected brY near 308/320 (0.935..0.985), got ${q.brY}", q.brY in 0.935f..0.985f)
    }

    @Test
    fun `detectDocumentQuadFromArgb does not falsely crop printed table border on full-bleed white sheet with corner shadow`() {
        val w = 220
        val h = 280
        val px = IntArray(w * h)
        val lum = IntArray(w * h)

        for (y in 0 until h) {
            for (x in 0 until w) {
                val inShadow = x < 48 && y < 52
                val r = if (inShadow) 130 else 232
                val g = if (inShadow) 128 else 230
                val b = if (inShadow) 124 else 226
                px[y * w + x] = argb(r, g, b)
                lum[y * w + x] = (77 * r + 150 * g + 29 * b) shr 8
            }
        }
        // Printed table box inside the sheet at ~8.5% margin (inside seamBand 13%!)
        val tx0 = 18
        val tx1 = 200
        val ty0 = 24
        val ty1 = 252
        for (y in ty0..ty1) {
            px[y * w + tx0] = argb(26, 26, 26)
            lum[y * w + tx0] = 26
            px[y * w + tx1] = argb(26, 26, 26)
            lum[y * w + tx1] = 26
        }
        for (x in tx0..tx1) {
            px[ty0 * w + x] = argb(26, 26, 26)
            lum[ty0 * w + x] = 26
            px[ty1 * w + x] = argb(26, 26, 26)
            lum[ty1 * w + x] = 26
        }

        val quad = VisionImageOptimizer.detectDocumentQuadFromArgb(px, lum, w, h)
        assertEquals("Printed black table rules on a full-bleed white sheet must not trigger false quad crop", null, quad)
    }

    @Test
    fun `enhanceDocumentArgbPixelsInPlace erases isolated noise and paper creases while keeping 1px lines crisp`() {
        val w = 120
        val h = 100
        val pixels = IntArray(w * h) { argb(228, 226, 222) }

        // Isolated single-pixel camera grain / dust speck at (30, 30)
        pixels[30 * w + 30] = argb(122, 122, 122)

        // Light paper fold / crease line (~72% of paper luminance, 2px wide, y = 45..46) with no dark ink core
        for (x in 15..100) {
            pixels[45 * w + x] = argb(164, 162, 160)
            pixels[46 * w + x] = argb(168, 166, 164)
        }

        // Real 1px printed table line at y = 75 (dark ink, must stay dark and continuous)
        for (x in 15..105) {
            pixels[75 * w + x] = argb(42, 42, 44)
        }

        VisionImageOptimizer.enhanceDocumentArgbPixelsInPlace(pixels, w, h)

        val grainPixel = channel(pixels[30 * w + 30])
        val creasePixel = channel(pixels[45 * w + 55])
        val linePixel = channel(pixels[75 * w + 55])

        assertTrue("Isolated 1px noise speck must be erased to crisp white (>= 250), got $grainPixel", grainPixel >= 250)
        assertTrue("Paper crease/fold artifact must lift cleanly to white (>= 248), got $creasePixel", creasePixel >= 248)
        assertTrue("Real 1px printed line must stay dark and crisp (<= 15), got $linePixel", linePixel <= 15)
        assertEquals(listOf(VisionFilterMode.ORIGINAL, VisionFilterMode.DOCUMENT_CLEAN), VisionFilterMode.uiModes)
    }
}
