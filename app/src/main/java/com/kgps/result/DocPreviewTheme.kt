package com.kgps.result

import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import androidx.core.graphics.ColorUtils
import kotlin.math.abs

/**
 * Shared eye-friendly soft-charcoal vs crisp-light paper palette and bitmap filters
 * strictly for in-app document previews (`darkPreview = true`).
 *
 * PDF file exports (`write`) and Print jobs (`print`) MUST always use `darkPreview = false`.
 */
data class DocPreviewPalette(
    val isDark: Boolean,
    val paperBg: Int,
    val inkPrimary: Int,
    val inkBlack: Int,
    val inkSecondary: Int,
    val inkMuted: Int,
    val borderStrong: Int,
    val borderMedium: Int,
    val borderHairline: Int,
    val headerFill: Int,
    val subHeaderFill: Int,
    val zebraFill: Int,
    val metaFill: Int,
    val softTealFill: Int,
    val tealAccent: Int,
    val tealDark: Int,
    val tealBorder: Int,
    val emeraldText: Int,
    val emeraldFill: Int,
    val failText: Int,
    val failFill: Int,
    val indigoText: Int,
    val indigoFill: Int,
    val amberText: Int,
    val amberFill: Int,
    val qrQuietZoneBg: Int,
    val qrModuleInk: Int
)

object DocPreviewTheme {
    const val DARK_PAPER_BG: Int = 0xFF161D26.toInt()
    const val DARK_INK_PRIMARY: Int = 0xFFE3E8EF.toInt()
    const val DARK_INK_SECONDARY: Int = 0xFFBAC5D4.toInt()
    const val DARK_INK_MUTED: Int = 0xFF9AA8BC.toInt()

    val Light = DocPreviewPalette(
        isDark = false,
        paperBg = Color.WHITE,
        inkPrimary = 0xFF0F172A.toInt(),
        inkBlack = 0xFF000000.toInt(),
        inkSecondary = 0xFF334155.toInt(),
        inkMuted = 0xFF64748B.toInt(),
        borderStrong = 0xFF0F172A.toInt(),
        borderMedium = 0xFF334155.toInt(),
        borderHairline = 0xFFCBD5E1.toInt(),
        headerFill = 0xFFE2E8F0.toInt(),
        subHeaderFill = 0xFFF1F5F9.toInt(),
        zebraFill = 0xFFF8FAFC.toInt(),
        metaFill = 0xFFF8FAFC.toInt(),
        softTealFill = 0xFFF0FDFA.toInt(),
        tealAccent = 0xFF0F766E.toInt(),
        tealDark = 0xFF115E59.toInt(),
        tealBorder = 0xFF99F6E4.toInt(),
        emeraldText = 0xFF047857.toInt(),
        emeraldFill = 0xFFECFDF5.toInt(),
        failText = 0xFFDC2626.toInt(),
        failFill = 0xFFFEF2F2.toInt(),
        indigoText = 0xFF1D4ED8.toInt(),
        indigoFill = 0xFFEFF6FF.toInt(),
        amberText = 0xFFB45309.toInt(),
        amberFill = 0xFFFFFBEB.toInt(),
        qrQuietZoneBg = Color.WHITE,
        qrModuleInk = 0xFF0F172A.toInt()
    )

    val Dark = DocPreviewPalette(
        isDark = true,
        paperBg = DARK_PAPER_BG,
        inkPrimary = DARK_INK_PRIMARY,
        inkBlack = 0xFFE6ECF4.toInt(),
        inkSecondary = DARK_INK_SECONDARY,
        inkMuted = DARK_INK_MUTED,
        borderStrong = 0xFF7E92AA.toInt(),
        borderMedium = 0xFF56677D.toInt(),
        borderHairline = 0xFF324052.toInt(),
        headerFill = 0xFF232E3D.toInt(),
        subHeaderFill = 0xFF1C2532.toInt(),
        zebraFill = 0xFF1A222E.toInt(),
        metaFill = 0xFF1D2633.toInt(),
        softTealFill = 0xFF152C2B.toInt(),
        tealAccent = 0xFF5EEAD4.toInt(),
        tealDark = 0xFF8BEAD9.toInt(),
        tealBorder = 0xFF265A55.toInt(),
        emeraldText = 0xFF4ADEA8.toInt(),
        emeraldFill = 0xFF132E24.toInt(),
        failText = 0xFFFF7A90.toInt(),
        failFill = 0xFF331A23.toInt(),
        indigoText = 0xFF93B8FA.toInt(),
        indigoFill = 0xFF18263D.toInt(),
        amberText = 0xFFF2B649.toInt(),
        amberFill = 0xFF2C2313.toInt(),
        qrQuietZoneBg = 0xFFDCE3ED.toInt(),
        qrModuleInk = 0xFF0F172A.toInt()
    )

    fun palette(darkPreview: Boolean): DocPreviewPalette = if (darkPreview) Dark else Light

    /**
     * Maps dark monochrome line art / borders / signatures to crisp soft off-white (#E3E8EF)
     * while mapping bright paper whites down to charcoal (#161D26) and preserving alpha.
     */
    fun darkLineArtColorFilter(): ColorFilter {
        val satZero = ColorMatrix().apply { setSaturation(0f) }
        val invertToCharcoal = ColorMatrix(
            floatArrayOf(
                -0.804f, 0f, 0f, 0f, 227f,
                0f, -0.796f, 0f, 0f, 232f,
                0f, 0f, -0.788f, 0f, 239f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        invertToCharcoal.preConcat(satZero)
        return ColorMatrixColorFilter(invertToCharcoal)
    }

    /**
     * Softens bright white fills inside colorful seals/logos slightly when rendered on dark paper.
     */
    fun darkColorLogoFilter(): ColorFilter {
        val dim = ColorMatrix(
            floatArrayOf(
                0.88f, 0f, 0f, 0f, 4f,
                0f, 0.89f, 0f, 0f, 5f,
                0f, 0f, 0.91f, 0f, 7f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        return ColorMatrixColorFilter(dim)
    }

    fun resolveLineArtFilter(darkPreview: Boolean, isBw: Boolean = false): ColorFilter? = when {
        darkPreview -> darkLineArtColorFilter()
        isBw -> ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
        else -> null
    }

    fun resolveColorAssetFilter(darkPreview: Boolean, isBw: Boolean = false): ColorFilter? = when {
        darkPreview && isBw -> darkLineArtColorFilter()
        darkPreview -> darkColorLogoFilter()
        isBw -> ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
        else -> null
    }

    /**
     * Adapts custom foreground/accent ink colors so saturated dark inks (navy, maroon, forest)
     * remain hue-true and comfortably legible on #161D26 charcoal paper.
     */
    fun adaptInkColor(lightArgb: Int, darkPreview: Boolean): Int {
        if (!darkPreview) return lightArgb
        val alpha = Color.alpha(lightArgb)
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(lightArgb, hsl)
        val sat = hsl[1]
        val lit = hsl[2]
        if (sat < 0.14f) {
            // Neutral ink: invert high-darkness to soft off-white / muted slate
            val targetRgb = when {
                lit <= 0.16f -> DARK_INK_PRIMARY
                lit <= 0.35f -> DARK_INK_SECONDARY
                lit <= 0.62f -> DARK_INK_MUTED
                else -> 0xFF7D90A8.toInt()
            }
            return ColorUtils.setAlphaComponent(targetRgb, alpha)
        }
        // Chromatic accent: lift darkness smoothly without neon oversaturation
        val targetLit = when {
            lit < 0.25f -> 0.72f
            lit < 0.45f -> 0.68f
            lit < 0.60f -> 0.70f
            else -> lit.coerceAtMost(0.84f)
        }
        val targetSat = sat.coerceAtMost(0.76f)
        hsl[1] = targetSat
        hsl[2] = targetLit
        return ColorUtils.setAlphaComponent(ColorUtils.HSLToColor(hsl), alpha)
    }

    /**
     * Adapts light/pastel surface or card background fills for comfortable dark paper surfaces.
     */
    fun adaptSurfaceFill(lightArgb: Int, darkPreview: Boolean): Int {
        if (!darkPreview) return lightArgb
        val alpha = Color.alpha(lightArgb)
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(lightArgb, hsl)
        val sat = hsl[1]
        val lit = hsl[2]
        if (lit >= 0.96f && sat < 0.12f) {
            return ColorUtils.setAlphaComponent(DARK_PAPER_BG, alpha)
        }
        if (sat < 0.12f) {
            // Neutral gray fill (headers / zebra strips)
            val targetLit = when {
                lit >= 0.90f -> 0.145f
                lit >= 0.80f -> 0.19f
                lit >= 0.65f -> 0.23f
                else -> (lit * 0.45f).coerceIn(0.14f, 0.28f)
            }
            hsl[2] = targetLit
            return ColorUtils.setAlphaComponent(ColorUtils.HSLToColor(hsl), alpha)
        }
        // Colored badge / tinted fill: keep hue, use deep eye-friendly tint
        if (lit > 0.60f) {
            hsl[1] = (sat * 0.58f).coerceIn(0.18f, 0.52f)
            hsl[2] = (0.14f + (1f - lit) * 0.22f).coerceIn(0.14f, 0.24f)
        } else {
            // Dark filled pills (e.g., maroon/teal badges) stay rich & softened
            hsl[1] = sat.coerceAtMost(0.65f)
            hsl[2] = lit.coerceIn(0.24f, 0.42f)
        }
        return ColorUtils.setAlphaComponent(ColorUtils.HSLToColor(hsl), alpha)
    }

    /**
     * Adapts decorative border/rule/divider stroke colors for dark paper visibility.
     */
    fun adaptBorderColor(lightArgb: Int, darkPreview: Boolean): Int {
        if (!darkPreview) return lightArgb
        val alpha = Color.alpha(lightArgb)
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(lightArgb, hsl)
        val sat = hsl[1]
        val lit = hsl[2]
        if (sat < 0.14f) {
            val targetRgb = when {
                lit <= 0.25f -> 0xFF7E92AA.toInt()
                lit <= 0.50f -> 0xFF5A6D84.toInt()
                else -> 0xFF39485B.toInt()
            }
            return ColorUtils.setAlphaComponent(targetRgb, alpha)
        }
        hsl[1] = sat.coerceAtMost(0.68f)
        hsl[2] = if (lit < 0.50f) (0.56f + (0.50f - lit) * 0.2f).coerceAtMost(0.70f) else lit.coerceIn(0.45f, 0.70f)
        return ColorUtils.setAlphaComponent(ColorUtils.HSLToColor(hsl), alpha)
    }

    fun isNearNeutralWhite(argb: Int): Boolean {
        val r = Color.red(argb)
        val g = Color.green(argb)
        val b = Color.blue(argb)
        return r >= 235 && g >= 235 && b >= 235 && abs(r - g) < 16 && abs(g - b) < 16
    }
}
