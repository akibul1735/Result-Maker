package com.kgps.result

import com.kgps.result.photo.BatchPhotoExporter
import com.kgps.result.photo.FloatBox
import com.kgps.result.photo.PassportBgColor
import com.kgps.result.photo.PassportCustomBgStore
import com.kgps.result.photo.PassportEditSettings
import com.kgps.result.photo.PassportPhotoEngine
import com.kgps.result.photo.PhotoNamePattern
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PassportPhotoAndBatchExporterTest {

    @Test
    fun buildFileNameSupportsBanglaAndEnglishPatterns() {
        val bnFull = BatchPhotoExporter.buildFileName(
            yearLabel = "২০২৬",
            classLabel = "পঞ্চম",
            roll = 1,
            name = "রাফি হাসান",
            pattern = PhotoNamePattern.YEAR_CLASS_ROLL_NAME,
            useBanglaDigits = true
        )
        assertEquals("২০২৬_পঞ্চম_০১_রাফি_হাসান.jpg", bnFull)

        val enFull = BatchPhotoExporter.buildFileName(
            yearLabel = "২০২৬",
            classLabel = "Class5",
            roll = 7,
            name = "Rafi/Hasan",
            pattern = PhotoNamePattern.YEAR_CLASS_ROLL_NAME,
            useBanglaDigits = false
        )
        assertEquals("2026_Class5_07_RafiHasan.jpg", enFull)

        val rollName = BatchPhotoExporter.buildFileName(
            yearLabel = "2026",
            classLabel = "পঞ্চম",
            roll = 12,
            name = "মীম",
            pattern = PhotoNamePattern.ROLL_NAME,
            useBanglaDigits = true
        )
        assertEquals("১২_মীম.jpg", rollName)
    }

    @Test
    fun ensureUniqueEntryNameAppendsSuffixOnCollisions() {
        val used = mutableSetOf<String>()
        val first = BatchPhotoExporter.ensureUniqueEntryName("2026/পঞ্চম/০১_রাফি.jpg", used)
        val second = BatchPhotoExporter.ensureUniqueEntryName("2026/পঞ্চম/০১_রাফি.jpg", used)
        val third = BatchPhotoExporter.ensureUniqueEntryName("2026/পঞ্চম/০১_রাফি.jpg", used)

        assertEquals("2026/পঞ্চম/০১_রাফি.jpg", first)
        assertEquals("2026/পঞ্চম/০১_রাফি_2.jpg", second)
        assertEquals("2026/পঞ্চম/০১_রাফি_3.jpg", third)
        assertTrue(used.size == 3)
    }

    @Test
    fun combineHeadAndNeckRollDegBlendsAndClampsProperly() {
        val aligned = PassportPhotoEngine.combineHeadAndNeckRollDeg(
            eyeRollDeg = 6f,
            jawRollDeg = 6f,
            shoulderRollDeg = 4f,
            neckLeanDeg = 0f
        )
        assertTrue("Expected blended angle between 4 and 6, got $aligned", aligned in 4.5f..6.0f)

        val opposite = PassportPhotoEngine.combineHeadAndNeckRollDeg(
            eyeRollDeg = 8f,
            jawRollDeg = 8f,
            shoulderRollDeg = -4f,
            neckLeanDeg = 0f
        )
        assertTrue("Expected balanced angle closer to eyes, got $opposite", opposite in 3.5f..6.5f)

        val clamped = PassportPhotoEngine.combineHeadAndNeckRollDeg(
            eyeRollDeg = 35f,
            jawRollDeg = 30f,
            shoulderRollDeg = 28f,
            neckLeanDeg = 10f
        )
        assertEquals(22f, clamped, 0.01f)
    }

    @Test
    fun resolveStableFaceRollDegAppliesDeadZoneAndIgnoresDisagreeingAngles() {
        // Near-level photos stay completely straight (0°)
        assertEquals(0f, PassportPhotoEngine.resolveStableFaceRollDeg(eyeRollDeg = 1.2f, headEulerRollDeg = 1.0f, jawRollDeg = 1.1f), 0.001f)
        assertEquals(0f, PassportPhotoEngine.resolveStableFaceRollDeg(eyeRollDeg = -1.5f, headEulerRollDeg = -1.0f, jawRollDeg = -1.4f), 0.001f)

        // Agreeing signals blend smoothly
        val blended = PassportPhotoEngine.resolveStableFaceRollDeg(
            eyeRollDeg = 6f,
            headEulerRollDeg = 5f,
            jawRollDeg = 5.5f
        )
        assertTrue("Expected blended roll around 5.6°, got $blended", blended in 5.2f..5.9f)

        // Strongly disagreeing Euler Z and jaw roll are ignored in favor of eye line
        val ignoresNoise = PassportPhotoEngine.resolveStableFaceRollDeg(
            eyeRollDeg = 4f,
            headEulerRollDeg = -10f,
            jawRollDeg = 14f
        )
        assertEquals(4f, ignoresNoise, 0.01f)

        // Clamps extreme angles cleanly to ±18°
        assertEquals(18f, PassportPhotoEngine.resolveStableFaceRollDeg(eyeRollDeg = 28f, headEulerRollDeg = 25f), 0.01f)
        assertEquals(-18f, PassportPhotoEngine.resolveStableFaceRollDeg(eyeRollDeg = -28f, headEulerRollDeg = -25f), 0.01f)
    }

    @Test
    fun computeAutoPassportCropBoundsStaysInsideRotatedAndSwappedBounds() {
        val face = FloatBox(left = 200f, top = 160f, right = 400f, bottom = 380f)
        val rotated = PassportPhotoEngine.computeAutoPassportCropBounds(
            imageW = 600f,
            imageH = 800f,
            rotatedFace = face,
            autoCrop = true,
            keepInsideBounds = true,
            rotationDeg = 5f
        )
        assertTrue("left ${rotated.left} < 0", rotated.left >= 0f)
        assertTrue("top ${rotated.top} < 0", rotated.top >= 0f)
        assertTrue("right ${rotated.right} > 600", rotated.right <= 600f)
        assertTrue("bottom ${rotated.bottom} > 800", rotated.bottom <= 800f)
        assertEquals(PassportPhotoEngine.PASSPORT_ASPECT, rotated.width / rotated.height, 0.01f)

        // 90°-swapped landscape dimensions keep crop strictly inside bounds
        val swappedFace = FloatBox(left = 300f, top = 120f, right = 500f, bottom = 360f)
        val swapped = PassportPhotoEngine.computeAutoPassportCropBounds(
            imageW = 800f,
            imageH = 600f,
            rotatedFace = swappedFace,
            autoCrop = true,
            keepInsideBounds = true,
            rotationDeg = 0f
        )
        assertTrue("left ${swapped.left} < 0", swapped.left >= 0f)
        assertTrue("top ${swapped.top} < 0", swapped.top >= 0f)
        assertTrue("right ${swapped.right} > 800", swapped.right <= 800f)
        assertTrue("bottom ${swapped.bottom} > 600", swapped.bottom <= 600f)
        assertEquals(PassportPhotoEngine.PASSPORT_ASPECT, swapped.width / swapped.height, 0.01f)
    }

    @Test
    fun isMaskUsableAndFallbackPortraitMaskSeparateWallFromSubjectWithoutWhiteOval() {
        val w = 80
        val h = 100
        // Slightly generous ML Kit face box like the real student portrait screenshot
        val face = FloatBox(left = 24f, top = 22f, right = 56f, bottom = 58f)

        // Degenerate masks rejected
        assertFalse(PassportPhotoEngine.isMaskUsableBounds(FloatArray(w * h) { 0f }, w, h, face))
        assertFalse(PassportPhotoEngine.isMaskUsableBounds(FloatArray(w * h) { 1f }, w, h, face))

        // Face-erased mask rejected even though overall foreground ratio looks plausible
        val faceErased = FloatArray(w * h) { idx ->
            val y = idx / w
            if (y > 60) 1f else 0f
        }
        assertFalse(PassportPhotoEngine.isMaskUsableBounds(faceErased, w, h, face))

        // Synthetic white wall with warm skin head, narrower neck, and dark purple shoulders
        val wallColor = (0xFF shl 24) or (246 shl 16) or (246 shl 8) or 246
        val skinColor = (0xFF shl 24) or (210 shl 16) or (165 shl 8) or 132
        val hairColor = (0xFF shl 24) or (30 shl 16) or (28 shl 8) or 32
        val uniformColor = (0xFF shl 24) or (112 shl 16) or (46 shl 8) or 98
        val pixels = IntArray(w * h) { idx ->
            val x = idx % w
            val y = idx / w
            when {
                x in 34..46 && y in 52..64 -> skinColor // neck
                x in 30..50 && y in 26..52 -> skinColor // face narrower than face box
                x in 28..52 && y in 18..36 -> hairColor // hair crown
                x in 10..70 && y in 64 until h -> uniformColor // shoulders/uniform
                else -> wallColor
            }
        }

        val fallback = PassportPhotoEngine.computeFallbackPortraitMaskForBounds(pixels, w, h, face)
        assertNotNull("Expected valid fallback portrait mask", fallback)
        val mask = fallback!!
        assertTrue(PassportPhotoEngine.isMaskUsableBounds(mask, w, h, face))

        // Corners should be background (<= 0.1f)
        assertTrue("Top-left corner mask=${mask[0]}", mask[0] <= 0.1f)
        assertTrue("Top-right corner mask=${mask[w - 1]}", mask[w - 1] <= 0.1f)
        // White wall right beside the face & neck (inside old giant oval!) MUST be removed (<= 0.1f)
        val besideCheekLeft = 44 * w + 24
        val besideNeckRight = 56 * w + 54
        assertTrue("Wall beside left cheek should be removed, got ${mask[besideCheekLeft]}", mask[besideCheekLeft] <= 0.1f)
        assertTrue("Wall beside right neck should be removed, got ${mask[besideNeckRight]}", mask[besideNeckRight] <= 0.1f)
        // Center of face and purple uniform should remain solid foreground (>= 0.9f)
        assertTrue("Face center mask=${mask[40 * w + 40]}", mask[40 * w + 40] >= 0.9f)
        assertTrue("Uniform center mask=${mask[80 * w + 40]}", mask[80 * w + 40] >= 0.9f)
    }

    @Test
    fun customBgStoreHandlesHexRoundTripHsvAndSavedPalette() {
        val sampleBlue = 0xFF1E73BE.toInt()
        assertEquals("#1E73BE", PassportCustomBgStore.formatHexColor(sampleBlue))
        assertEquals(sampleBlue, PassportCustomBgStore.parseHexColor("#1e73be"))
        assertEquals(sampleBlue, PassportCustomBgStore.parseHexColor("1E73BE"))
        assertEquals(0xFF00FFAA.toInt(), PassportCustomBgStore.parseHexColor("#0FA"))
        assertNull(PassportCustomBgStore.parseHexColor("not-a-color"))

        // HSV round-trip preserves RGB closely
        val (h, s, v) = PassportCustomBgStore.argbToHsv(sampleBlue)
        assertEquals(sampleBlue, PassportCustomBgStore.hsvToArgb(h, s, v))

        // Saved colors deduplicate newest-first, serialize/deserialize, and remove cleanly
        var list = emptyList<Int>()
        list = PassportCustomBgStore.addColor(list, 0xFF112233.toInt())
        list = PassportCustomBgStore.addColor(list, 0xFF445566.toInt())
        list = PassportCustomBgStore.addColor(list, 0xFF112233.toInt())
        assertEquals(listOf(0xFF112233.toInt(), 0xFF445566.toInt()), list)

        val serialized = PassportCustomBgStore.serializeColors(list)
        assertEquals(list, PassportCustomBgStore.deserializeColors(serialized))

        val removed = PassportCustomBgStore.removeColor(list, 0xFF112233.toInt())
        assertEquals(listOf(0xFF445566.toInt()), removed)

        // Contrast helper distinguishes light and dark colors
        assertTrue(PassportCustomBgStore.isLightColor(0xFFFFFFFF.toInt()))
        assertFalse(PassportCustomBgStore.isLightColor(0xFF1A4E8A.toInt()))

        // PassportEditSettings resolves custom and preset colors accurately
        val customSettings = PassportEditSettings(
            removeBg = true,
            bgColor = PassportBgColor.CUSTOM,
            customBgColorInt = sampleBlue
        )
        assertEquals(sampleBlue, customSettings.resolvedBgColorInt())
        assertNull(customSettings.copy(bgColor = PassportBgColor.ORIGINAL).resolvedBgColorInt())
        assertNull(customSettings.copy(removeBg = false).resolvedBgColorInt())
        assertEquals(PassportBgColor.SKY_BLUE.colorInt, customSettings.copy(bgColor = PassportBgColor.SKY_BLUE).resolvedBgColorInt())
    }

    @Test
    fun passportPhotoSizeResolvesIdsAndAspects() {
        assertEquals(com.kgps.result.photo.PassportPhotoSize.MM_35X45, com.kgps.result.photo.PassportPhotoSize.fromId("35x45"))
        assertEquals(com.kgps.result.photo.PassportPhotoSize.MM_45X55, com.kgps.result.photo.PassportPhotoSize.fromId("45x55"))
        assertEquals(com.kgps.result.photo.PassportPhotoSize.MM_35X45, com.kgps.result.photo.PassportPhotoSize.fromId("unknown"))
        assertEquals(com.kgps.result.photo.PassportPhotoSize.MM_35X45, com.kgps.result.photo.PassportPhotoSize.fromId(null))

        val s35 = com.kgps.result.photo.PassportPhotoSize.MM_35X45
        val s45 = com.kgps.result.photo.PassportPhotoSize.MM_45X55
        assertEquals(35f / 45f, s35.aspect, 0.0001f)
        assertEquals(45f / 55f, s45.aspect, 0.0001f)
        assertEquals(s35.aspect, s35.outputWidth.toFloat() / s35.outputHeight.toFloat(), 0.001f)
        assertEquals(s45.aspect, s45.outputWidth.toFloat() / s45.outputHeight.toFloat(), 0.001f)
    }

    @Test
    fun passportPhotoExporterDpiKbAndEnhancerWorkAccurately() {
        val s35 = com.kgps.result.photo.PassportPhotoSize.MM_35X45
        val s45 = com.kgps.result.photo.PassportPhotoSize.MM_45X55

        // Exact physical mm -> pixel dimensions at 150 / 300 / 600 DPI
        assertEquals(207 to 266, com.kgps.result.photo.PassportPhotoExporter.pixelDimensions(s35, com.kgps.result.photo.PassportExportDpi.DPI_150))
        assertEquals(413 to 531, com.kgps.result.photo.PassportPhotoExporter.pixelDimensions(s35, com.kgps.result.photo.PassportExportDpi.DPI_300))
        assertEquals(827 to 1063, com.kgps.result.photo.PassportPhotoExporter.pixelDimensions(s35, com.kgps.result.photo.PassportExportDpi.DPI_600))
        assertEquals(531 to 650, com.kgps.result.photo.PassportPhotoExporter.pixelDimensions(s45, com.kgps.result.photo.PassportExportDpi.DPI_300))

        // JFIF APP0 DPI injection (insertion case when no APP0 exists)
        val bareJpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xDB.toByte(), 0x00, 0x04, 0x00, 0x00)
        val injected300 = com.kgps.result.photo.PassportPhotoExporter.injectJpegDpi(bareJpeg, 300)
        assertEquals(300 to 300, com.kgps.result.photo.PassportPhotoExporter.readJpegDpi(injected300))

        // JFIF APP0 DPI patching (in-place update when APP0 already exists)
        val patched600 = com.kgps.result.photo.PassportPhotoExporter.injectJpegDpi(injected300, 600)
        assertEquals(600 to 600, com.kgps.result.photo.PassportPhotoExporter.readJpegDpi(patched600))
        assertEquals(injected300.size, patched600.size)

        // Binary-search JPEG quality picks highest quality strictly under byte limit
        val (bestQ, bestBytes) = com.kgps.result.photo.PassportPhotoExporter.findMaxQualityUnderLimit(
            maxBytes = 50_000,
            encodeAtQuality = { q -> ByteArray(q * 600) }
        )
        assertEquals(83, bestQ) // 83 * 600 = 49,800 <= 50,000; 84 * 600 = 50,400 > 50,000
        assertTrue(bestBytes.size <= 50_000)

        // Lightweight portrait enhancer preserves dimensions and lifts dark midtones slightly
        val w = 8
        val h = 8
        val darkPx = (0xFF shl 24) or (80 shl 16) or (70 shl 8) or 60
        val pixels = IntArray(w * h) { darkPx }
        val enhanced = com.kgps.result.photo.PassportPhotoExporter.enhancePortraitPixels(pixels, w, h)
        assertEquals(pixels.size, enhanced.size)
        val centerR = (enhanced[4 * w + 4] shr 16) and 0xFF
        assertTrue("Expected subtle shadow lift above 80, got $centerR", centerR > 80)

        // Filename builder sanitizes unsafe path characters cleanly
        val spec = com.kgps.result.photo.PassportExportSpec(
            size = s35,
            dpi = com.kgps.result.photo.PassportExportDpi.DPI_300,
            format = com.kgps.result.photo.PassportExportFormat.JPEG
        )
        val name = com.kgps.result.photo.PassportPhotoExporter.buildSuggestedFileName("রাফি / ইসলাম?", spec, 82_000)
        assertTrue(name.endsWith("_35x45_300dpi_81kb.jpg"))
        assertFalse(name.contains("/"))
        assertFalse(name.contains("?"))
    }

    @Test
    fun passportPhotoExporterResizePresetsAndCustomPixelsWork() {
        val exporter = com.kgps.result.photo.PassportPhotoExporter
        val p300 = com.kgps.result.photo.PassportExportResizePreset.PX_300X300
        val pSig = com.kgps.result.photo.PassportExportResizePreset.PX_300X80
        val p600 = com.kgps.result.photo.PassportExportResizePreset.PX_600X600

        val spec300 = com.kgps.result.photo.PassportExportSpec(
            customWidthPx = p300.widthPx,
            customHeightPx = p300.heightPx,
            resizeFitMode = p300.defaultFitMode
        )
        val specSig = com.kgps.result.photo.PassportExportSpec(
            customWidthPx = pSig.widthPx,
            customHeightPx = pSig.heightPx,
            resizeFitMode = pSig.defaultFitMode
        )
        val spec600 = com.kgps.result.photo.PassportExportSpec(
            customWidthPx = p600.widthPx,
            customHeightPx = p600.heightPx,
            resizeFitMode = p600.defaultFitMode
        )
        assertEquals(300 to 300, exporter.pixelDimensions(spec300))
        assertEquals(300 to 80, exporter.pixelDimensions(specSig))
        assertEquals(600 to 600, exporter.pixelDimensions(spec600))
        assertEquals(com.kgps.result.photo.PassportResizeFitMode.FIT_WHITE_PAD, pSig.defaultFitMode)
        assertEquals(com.kgps.result.photo.PassportResizeFitMode.CROP_FILL, p300.defaultFitMode)

        // Clamping guards extreme values safely
        val clamped = com.kgps.result.photo.PassportExportSpec(customWidthPx = 5, customHeightPx = 99999)
        assertEquals(32 to 4096, exporter.pixelDimensions(clamped))

        // Suggested filename reflects exact pixel resize dimensions
        val fileName = exporter.buildSuggestedFileName("তানভীর", specSig, 12_000)
        assertEquals("Photo_তানভীর_300x80px_12kb.jpg", fileName)
        assertTrue(exporter.KB_LIMIT_PRESETS.contains(60))
    }

    @Test
    fun master1080DefaultsBrightnessLevel4AndCleanUpscaleWork() {
        // Default brightness is level 4 (4% = 0.04f)
        assertEquals(0.04f, PassportEditSettings.DEFAULT_BRIGHTNESS, 0.0001f)
        assertEquals(0.04f, PassportEditSettings().brightness, 0.0001f)

        // Storage constants follow 1080px / 82% JPEG spec
        assertEquals(1080, StudentPhotoStore.MAX_PORTRAIT_PX)
        assertEquals(1080, StudentPhotoStore.MAX_MASTER_PX)
        assertEquals(82, StudentPhotoStore.JPEG_QUALITY)
        assertEquals(82, StudentPhotoStore.MASTER_JPEG_QUALITY)

        // High-res save dimensions preserve exact passport aspect ratios
        val s35 = com.kgps.result.photo.PassportPhotoSize.MM_35X45
        val s45 = com.kgps.result.photo.PassportPhotoSize.MM_45X55
        assertEquals(840, s35.saveWidth)
        assertEquals(1080, s35.saveHeight)
        assertEquals(s35.aspect, s35.saveWidth.toFloat() / s35.saveHeight.toFloat(), 0.0005f)
        assertEquals(s45.aspect, s45.saveWidth.toFloat() / s45.saveHeight.toFloat(), 0.0005f)
        assertTrue(kotlin.math.max(s45.saveWidth, s45.saveHeight) <= 1080)

        // Bilinear 2x upscaler doubles dimensions and interpolates smoothly
        val black = (0xFF shl 24)
        val white = (0xFF shl 24) or (255 shl 16) or (255 shl 8) or 255
        val small = intArrayOf(
            black, white,
            black, white
        )
        val upscaled = com.kgps.result.photo.PassportPhotoExporter.upscalePixelsBilinear(
            pixels = small,
            srcW = 2,
            srcH = 2,
            dstW = 4,
            dstH = 4
        )
        assertEquals(16, upscaled.size)
        val leftR = (upscaled[0] shr 16) and 0xFF
        val midR = (upscaled[1] shr 16) and 0xFF
        val rightR = (upscaled[3] shr 16) and 0xFF
        assertEquals(0, leftR)
        assertEquals(255, rightR)
        assertTrue("Expected smooth midpoint between 0 and 255, got $midR", midR in 70..100)

        // Edge-preserving enhancer softens isolated 2-step speckle on flat bright surface (no amplification)
        val flat = IntArray(8 * 8) { (0xFF shl 24) or (240 shl 16) or (240 shl 8) or 240 }
        flat[4 * 8 + 4] = (0xFF shl 24) or (242 shl 16) or (242 shl 8) or 242
        val smoothed = com.kgps.result.photo.PassportPhotoExporter.enhancePortraitPixels(
            pixels = flat,
            width = 8,
            height = 8,
            sharpenAmount = 0.5f,
            clarityLift = 0f
        )
        val speckleR = (smoothed[4 * 8 + 4] shr 16) and 0xFF
        assertTrue("Expected speckle <= 242 (not amplified), got $speckleR", speckleR <= 242)
    }

    @Test
    fun edgeBackgroundMatchingAndSmartTopCropBalanceSquareResize() {
        val exporter = com.kgps.result.photo.PassportPhotoExporter
        val w = 32
        val h = 100
        val studioBlue = (0xFF shl 24) or (217 shl 16) or (236 shl 8) or 255 // #D9ECFF
        val hair = (0xFF shl 24) or (30 shl 16) or (28 shl 8) or 30
        val pixels = IntArray(w * h) { idx ->
            val y = idx / w
            val x = idx % w
            if (y >= 22 && x in 8..24) hair else studioBlue
        }

        // Detects uniform studio background seamlessly
        val detectedBg = exporter.detectEdgeBackgroundColor(pixels, w, h)
        assertEquals(studioBlue, detectedBg)

        // Detects exact excess top blank rows (22 rows before hair starts)
        val blankRows = exporter.detectTopBlankRows(pixels, w, h, studioBlue)
        assertEquals(22, blankRows)

        // Smart top crop trims excess headroom while leaving ~6% margin (6px) above hair -> cropY = 16
        val cropY = exporter.computeSmartTopCropY(srcH = h, cropH = 78, topBlankRows = blankRows)
        assertEquals(16, cropY)

        // Fallback safely returns null for busy mixed-color edges
        val busy = IntArray(w * h) { idx ->
            val r = (idx * 37) and 0xFF
            val g = (idx * 91) and 0xFF
            val b = (idx * 17) and 0xFF
            (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
        assertNull(exporter.detectEdgeBackgroundColor(busy, w, h))

        // Without excess top blank rows, keeps gentle 20% anchor
        assertEquals(4, exporter.computeSmartTopCropY(srcH = 100, cropH = 80, topBlankRows = 4))
    }
}
