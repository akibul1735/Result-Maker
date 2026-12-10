package com.kgps.result

import android.graphics.Color
import com.kgps.result.ui.theme.AppThemeState
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DocPreviewAndSheetTabulationTest {

    @After
    fun tearDown() {
        AppThemeState.isDark = false
    }

    @Test
    fun docPreviewTheme_darkPreviewUsesSoftCharcoalAndLightStaysPureWhite() {
        val lightPal = DocPreviewTheme.palette(darkPreview = false)
        val darkPal = DocPreviewTheme.palette(darkPreview = true)

        assertFalse(lightPal.isDark)
        assertEquals(Color.WHITE, lightPal.paperBg)
        assertEquals(Color.WHITE, lightPal.qrQuietZoneBg)

        assertTrue(darkPal.isDark)
        assertEquals(DocPreviewTheme.DARK_PAPER_BG, darkPal.paperBg)
        assertEquals(DocPreviewTheme.DARK_INK_PRIMARY, darkPal.inkPrimary)
        assertNotEquals(Color.BLACK, darkPal.paperBg)
        assertNotEquals(Color.WHITE, darkPal.inkPrimary)
        assertNotEquals(Color.WHITE, darkPal.paperBg)
        assertNull(DocPreviewTheme.resolveLineArtFilter(darkPreview = false, isBw = false))
    }

    @Test
    fun resolveSheetTabulationTermScope_mapsModesAndTermsCorrectly() {
        assertEquals(
            TabulationTermScope.TERM_1,
            resolveSheetTabulationTermScope(mode = "subject", term = 1)
        )
        assertEquals(
            TabulationTermScope.TERM_2,
            resolveSheetTabulationTermScope(mode = "term_summary", term = 2)
        )
        assertEquals(
            TabulationTermScope.TERM_3,
            resolveSheetTabulationTermScope(mode = "all", term = 3)
        )
        assertEquals(
            TabulationTermScope.FINAL_AVG,
            resolveSheetTabulationTermScope(mode = "three_term", term = 1)
        )
        assertEquals(
            TabulationTermScope.FINAL_AVG,
            resolveSheetTabulationTermScope(mode = "final_view", term = 2)
        )
    }

    @Test
    fun tabulationLaunchOverride_appliesActiveSheetClassAndScopeToPlanner() {
        val students = listOf(
            Student(
                id = "s1",
                cls = 4,
                roll = 1,
                name = "আরাফাত",
                m = mapOf("BAN_1_CONT" to 25.0, "BAN_1_WR" to 60.0)
            ),
            Student(
                id = "s2",
                cls = 5,
                roll = 1,
                name = "মিথিলা",
                m = mapOf("BAN_2_CONT" to 28.0, "BAN_2_WR" to 62.0)
            )
        )
        val storedConfig = TabulationConfig(
            selectedClass = 5,
            termScope = TabulationTermScope.TERM_3
        )
        val launchOverride = TabulationLaunchOverride(
            selectedClass = 4,
            termScope = resolveSheetTabulationTermScope(mode = "three_term", term = 1)
        )

        val effectiveConfig = storedConfig.copy(
            selectedClass = launchOverride.selectedClass,
            termScope = launchOverride.termScope
        )
        val pages = TabulationPlanner.buildPages(
            students = students,
            settings = DEFAULT_SETTINGS,
            config = effectiveConfig,
            allowedClassIds = activeClassIds(DEFAULT_SETTINGS)
        )

        assertTrue(pages.isNotEmpty())
        assertEquals(4, pages.first().classId)
        assertEquals(TabulationTermScope.FINAL_AVG, pages.first().config.termScope)
        assertEquals(1, pages.first().rows.size)
        assertEquals("আরাফাত", pages.first().rows.first().student.name)
    }
}
