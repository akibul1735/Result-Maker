package com.kgps.result.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.AppThemeMode
import com.kgps.result.ui.theme.AppThemeState
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.OnSoftAccentContent
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SkyInfo
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min

class ThemeModeAndContrastTest {

    @After
    fun tearDown() {
        AppThemeState.isDark = false
    }

    private fun contrastRatio(a: Color, b: Color): Float {
        val l1 = a.luminance()
        val l2 = b.luminance()
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    @Test
    fun appThemeMode_parsesValidAndFallbackIds() {
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromId(null))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromId(""))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromId("unknown"))
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromId("light"))
        assertEquals(AppThemeMode.DARK, AppThemeMode.fromId(" DARK "))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromId("System"))
    }

    @Test
    fun darkPalette_avoidsHalationAndMaintainsReadableContrast() {
        AppThemeState.isDark = true
        val darkCardSurface = Color(0xFF1A212B)

        // Soft charcoal background & warm off-white text (never pure #000000 or #FFFFFF)
        assertNotEquals(Color.Black, SlateBg)
        assertNotEquals(Color.White, SlateText)

        // Primary & muted text meet strong WCAG contrast on dark surfaces for small Bengali fonts
        assertTrue(contrastRatio(SlateText, darkCardSurface) >= 10.0f)
        assertTrue(contrastRatio(SlateMuted, darkCardSurface) >= 4.5f)

        // Semantic accents remain clear against dark cards
        assertTrue(contrastRatio(TealDark, darkCardSurface) >= 7.0f)
        assertTrue(contrastRatio(EmeraldGrade, darkCardSurface) >= 5.0f)
        assertTrue(contrastRatio(IndigoOffice, darkCardSurface) >= 5.0f)
        assertTrue(contrastRatio(SkyInfo, darkCardSurface) >= 5.0f)
        assertTrue(contrastRatio(AmberNotice, darkCardSurface) >= 6.0f)
        assertTrue(contrastRatio(RoseDanger, darkCardSurface) >= 3.5f)

        // Filled buttons stay legible in dark mode
        assertTrue(contrastRatio(Color.White, TealPrimary) >= 4.0f)
        assertTrue(contrastRatio(Color.White, RoseDanger) >= 4.0f)
        assertTrue(contrastRatio(OnSoftAccentContent, AmberNotice) >= 7.0f)
        assertTrue(contrastRatio(OnSoftAccentContent, EmeraldGrade) >= 6.0f)
    }

    @Test
    fun lightPalette_preservesReadableContrast() {
        AppThemeState.isDark = false
        val lightSurface = Color.White

        assertTrue(contrastRatio(SlateText, lightSurface) >= 12.0f)
        assertTrue(contrastRatio(SlateMuted, lightSurface) >= 4.5f)
        assertTrue(contrastRatio(Color.White, TealPrimary) >= 4.5f)
        assertTrue(contrastRatio(Color.White, RoseDanger) >= 4.5f)
    }
}
