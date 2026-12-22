package com.kgps.result.ui.theme

import android.content.Context
import android.graphics.Typeface as AndroidTypeface
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.kgps.result.R
import com.kgps.result.splitMixedScriptRuns

enum class AppThemeMode(
    val id: String,
    val labelBn: String,
    val descriptionBn: String
) {
    SYSTEM("system", "সিস্টেম", "ফোনের ডে/নাইট মোড অনুযায়ী স্বয়ংক্রিয়"),
    LIGHT("light", "ডে মোড", "উজ্জ্বল দিনের আলোর জন্য সাধারণ থিম"),
    DARK("dark", "নাইট মোড", "চোখের আরামের জন্য নরম চারকোল থিম");

    companion object {
        fun fromId(raw: String?): AppThemeMode {
            val clean = raw?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull { it.id == clean } ?: SYSTEM
        }
    }
}

object AppThemeState {
    var isDark by mutableStateOf(false)
}

// Light palette (original crisp academic palette)
private val LightTealPrimary = Color(0xFF0F766E)
private val LightTealDark = Color(0xFF115E59)
private val LightTealContainer = Color(0xFFCCFBF1)
private val LightTealSoft = Color(0xFFF0FDFA)
private val LightSlateBg = Color(0xFFF8FAFC)
private val LightSlateSurface = Color(0xFFFFFFFF)
private val LightSlateSurfaceVariant = Color(0xFFF1F5F9)
private val LightSlateOutline = Color(0xFFE2E8F0)
private val LightSlateOutlineVariant = Color(0xFFCBD5E1)
private val LightSlateText = Color(0xFF0F172A)
private val LightSlateMuted = Color(0xFF64748B)
private val LightEmeraldGrade = Color(0xFF047857)
private val LightEmeraldSoft = Color(0xFFECFDF5)
private val LightIndigoOffice = Color(0xFF1D4ED8)
private val LightIndigoSoft = Color(0xFFEFF6FF)
private val LightSkyInfo = Color(0xFF0369A1)
private val LightSkySoft = Color(0xFFF0F9FF)
private val LightAmberNotice = Color(0xFFB45309)
private val LightAmberBg = Color(0xFFFFFBEB)
private val LightAmberBorder = Color(0xFFFCD34D)
private val LightRoseDanger = Color(0xFFBE123C)
private val LightRoseBg = Color(0xFFFFF1F2)
private val LightGirlCardBg = Color(0xFFFFF6F8)
private val LightGirlCardBorder = Color(0xFFF4D3DC)
private val LightVioletAccent = Color(0xFF6D28D9)
private val LightVioletSoft = Color(0xFFF5F3FF)
private val LightOrangeAccent = Color(0xFFC2410C)
private val LightOrangeSoft = Color(0xFFFFF7ED)

// Eye-friendly soft charcoal dark palette (avoids pure #000000 / #FFFFFF halation on small text)
private val DarkTealPrimary = Color(0xFF14857B)
private val DarkTealDark = Color(0xFF6CD6CA)
private val DarkTealContainer = Color(0xFF173D3A)
private val DarkTealSoft = Color(0xFF142B2A)
private val DarkSlateBg = Color(0xFF12171E)
private val DarkSlateSurface = Color(0xFF1A212B)
private val DarkSlateSurfaceVariant = Color(0xFF222B37)
private val DarkSlateOutline = Color(0xFF323E4F)
private val DarkSlateOutlineVariant = Color(0xFF3E4C61)
private val DarkSlateText = Color(0xFFE3E8EF)
private val DarkSlateMuted = Color(0xFF9AA8BC)
private val DarkEmeraldGrade = Color(0xFF34B88A)
private val DarkEmeraldSoft = Color(0xFF132C23)
private val DarkIndigoOffice = Color(0xFF7CA7F8)
private val DarkIndigoSoft = Color(0xFF17243A)
private val DarkSkyInfo = Color(0xFF60BCEB)
private val DarkSkySoft = Color(0xFF132635)
private val DarkAmberNotice = Color(0xFFE5A032)
private val DarkAmberBg = Color(0xFF2A2112)
private val DarkAmberBorder = Color(0xFF8C6920)
private val DarkRoseDanger = Color(0xFFD9415D)
private val DarkRoseBg = Color(0xFF2F1720)
private val DarkGirlCardBg = Color(0xFF22181D)
private val DarkGirlCardBorder = Color(0xFF452B36)
private val DarkVioletAccent = Color(0xFFA78BFA)
private val DarkVioletSoft = Color(0xFF221A36)
private val DarkOrangeAccent = Color(0xFFFB923C)
private val DarkOrangeSoft = Color(0xFF2E1E12)

val TealPrimary: Color get() = if (AppThemeState.isDark) DarkTealPrimary else LightTealPrimary
val TealDark: Color get() = if (AppThemeState.isDark) DarkTealDark else LightTealDark
val TealContainer: Color get() = if (AppThemeState.isDark) DarkTealContainer else LightTealContainer
val TealSoft: Color get() = if (AppThemeState.isDark) DarkTealSoft else LightTealSoft
val SlateBg: Color get() = if (AppThemeState.isDark) DarkSlateBg else LightSlateBg
val SlateSurfaceVariant: Color get() = if (AppThemeState.isDark) DarkSlateSurfaceVariant else LightSlateSurfaceVariant
val SlateOutline: Color get() = if (AppThemeState.isDark) DarkSlateOutline else LightSlateOutline
val SlateText: Color get() = if (AppThemeState.isDark) DarkSlateText else LightSlateText
val SlateMuted: Color get() = if (AppThemeState.isDark) DarkSlateMuted else LightSlateMuted
val EmeraldGrade: Color get() = if (AppThemeState.isDark) DarkEmeraldGrade else LightEmeraldGrade
val EmeraldSoft: Color get() = if (AppThemeState.isDark) DarkEmeraldSoft else LightEmeraldSoft
val IndigoOffice: Color get() = if (AppThemeState.isDark) DarkIndigoOffice else LightIndigoOffice
val IndigoSoft: Color get() = if (AppThemeState.isDark) DarkIndigoSoft else LightIndigoSoft
val SkyInfo: Color get() = if (AppThemeState.isDark) DarkSkyInfo else LightSkyInfo
val SkySoft: Color get() = if (AppThemeState.isDark) DarkSkySoft else LightSkySoft
val AmberNotice: Color get() = if (AppThemeState.isDark) DarkAmberNotice else LightAmberNotice
val AmberBg: Color get() = if (AppThemeState.isDark) DarkAmberBg else LightAmberBg
val AmberBorder: Color get() = if (AppThemeState.isDark) DarkAmberBorder else LightAmberBorder
val RoseDanger: Color get() = if (AppThemeState.isDark) DarkRoseDanger else LightRoseDanger
val RoseBg: Color get() = if (AppThemeState.isDark) DarkRoseBg else LightRoseBg
val GirlCardBg: Color get() = if (AppThemeState.isDark) DarkGirlCardBg else LightGirlCardBg
val GirlCardBorder: Color get() = if (AppThemeState.isDark) DarkGirlCardBorder else LightGirlCardBorder
val VioletAccent: Color get() = if (AppThemeState.isDark) DarkVioletAccent else LightVioletAccent
val VioletSoft: Color get() = if (AppThemeState.isDark) DarkVioletSoft else LightVioletSoft
val OrangeAccent: Color get() = if (AppThemeState.isDark) DarkOrangeAccent else LightOrangeAccent
val OrangeSoft: Color get() = if (AppThemeState.isDark) DarkOrangeSoft else LightOrangeSoft

/** Dark text on bright pastel accent buttons (AmberNotice / EmeraldGrade) in Dark Mode, white in Light Mode */
val OnSoftAccentContent: Color get() = if (AppThemeState.isDark) Color(0xFF11161D) else Color.White

/** Deep atmospheric hero banner gradient colors that keep white foreground text crisp in both Light & Dark mode */
val HeroTealGradientColors: List<Color>
    get() = if (AppThemeState.isDark) {
        listOf(Color(0xFF0E2C36), Color(0xFF11403D), Color(0xFF145650))
    } else {
        listOf(Color(0xFF0F4C5C), LightTealDark, LightTealPrimary)
    }

val HeroOfficeGradientColors: List<Color>
    get() = if (AppThemeState.isDark) {
        listOf(Color(0xFF10283E), Color(0xFF114242))
    } else {
        listOf(Color(0xFF0F3D5E), LightTealDark)
    }

private val LightColorScheme = lightColorScheme(
    primary = LightTealPrimary,
    onPrimary = Color.White,
    primaryContainer = LightTealContainer,
    onPrimaryContainer = LightTealDark,
    secondary = Color(0xFF334155),
    onSecondary = Color.White,
    secondaryContainer = LightTealContainer,
    onSecondaryContainer = LightTealDark,
    tertiary = LightAmberNotice,
    onTertiary = Color.White,
    tertiaryContainer = LightAmberBg,
    onTertiaryContainer = Color(0xFF78350F),
    background = LightSlateBg,
    onBackground = LightSlateText,
    surface = LightSlateSurface,
    onSurface = LightSlateText,
    surfaceVariant = LightSlateSurfaceVariant,
    onSurfaceVariant = LightSlateMuted,
    outline = LightSlateOutline,
    outlineVariant = LightSlateOutlineVariant,
    error = LightRoseDanger,
    onError = Color.White,
    errorContainer = LightRoseBg,
    onErrorContainer = LightRoseDanger,
    inverseSurface = Color(0xFF1E293B),
    inverseOnSurface = Color.White,
    inversePrimary = LightTealContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkTealPrimary,
    onPrimary = Color.White,
    primaryContainer = DarkTealContainer,
    onPrimaryContainer = DarkTealDark,
    secondary = Color(0xFF94A3B8),
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = DarkTealContainer,
    onSecondaryContainer = DarkTealDark,
    tertiary = DarkAmberNotice,
    onTertiary = Color(0xFF1F1606),
    tertiaryContainer = DarkAmberBg,
    onTertiaryContainer = Color(0xFFFDE68A),
    background = DarkSlateBg,
    onBackground = DarkSlateText,
    surface = DarkSlateSurface,
    onSurface = DarkSlateText,
    surfaceVariant = DarkSlateSurfaceVariant,
    onSurfaceVariant = DarkSlateMuted,
    outline = DarkSlateOutline,
    outlineVariant = DarkSlateOutlineVariant,
    error = DarkRoseDanger,
    onError = Color.White,
    errorContainer = DarkRoseBg,
    onErrorContainer = Color(0xFFFDA4AF),
    inverseSurface = Color(0xFFE3E8EF),
    inverseOnSurface = Color(0xFF12171E),
    inversePrimary = LightTealPrimary
)

private fun fontResIdFor(fontId: String): Int? = when (fontId) {
    "nikosh" -> R.font.nikosh
    "sutonny_mj" -> R.font.sutonny_mj
    "kalpurush" -> R.font.kalpurush
    "solaiman_lipi" -> R.font.solaiman_lipi
    "noto_serif" -> R.font.noto_serif_bengali
    "tiro_bangla" -> R.font.tiro_bangla
    "noto_sans" -> R.font.noto_sans_bengali
    "hind_siliguri" -> R.font.hind_siliguri
    "anek_bangla" -> R.font.anek_bangla
    "mina" -> R.font.mina
    "baloo_da_2" -> R.font.baloo_da_2
    "roboto" -> R.font.roboto
    "times_new_roman" -> R.font.times_new_roman
    "tinos" -> R.font.tinos
    "arimo" -> R.font.arimo
    "plus_jakarta_sans" -> R.font.plus_jakarta_sans
    "merriweather" -> R.font.merriweather
    else -> null
}

fun appComposeFontFamily(fontId: String): FontFamily =
    fontResIdFor(fontId)?.let { FontFamily(Font(it, FontWeight.Normal)) } ?: FontFamily.Default

fun appComposeFontFamily(
    bnFontId: String,
    enFontId: String,
    context: Context?
): FontFamily {
    val cleanBn = bnFontId.trim().ifBlank { "system" }
    val cleanEn = enFontId.trim().ifBlank { "system" }
    val resolvedBn = if (cleanBn == "system") "hind_siliguri" else cleanBn
    val resolvedEn = if (cleanEn == "system") "plus_jakarta_sans" else cleanEn

    if (context != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        try {
            val enResId = fontResIdFor(resolvedEn)
            val bnResId = fontResIdFor(resolvedBn)
            if (enResId != null) {
                val enSysFamily = android.graphics.fonts.FontFamily.Builder(
                    android.graphics.fonts.Font.Builder(context.resources, enResId).build()
                ).build()
                val builder = AndroidTypeface.CustomFallbackBuilder(enSysFamily)
                if (bnResId != null) {
                    val bnSysFamily = android.graphics.fonts.FontFamily.Builder(
                        android.graphics.fonts.Font.Builder(context.resources, bnResId).build()
                    ).build()
                    builder.addCustomFallback(bnSysFamily)
                }
                return FontFamily(androidx.compose.ui.text.font.Typeface(builder.build()))
            }
        } catch (_: Exception) {
            // Fall back below
        }
    }

    return when {
        cleanBn != "system" -> appComposeFontFamily(cleanBn)
        cleanEn != "system" -> appComposeFontFamily(cleanEn)
        else -> appComposeFontFamily("hind_siliguri")
    }
}

internal val APP_UI_SUBTLE_BN_LETTER_SPACING = 0.015.em
internal val APP_UI_SUBTLE_EN_LETTER_SPACING = 0.010.em

fun buildMixedScriptAnnotatedString(
    text: String,
    bnFamily: FontFamily,
    enFamily: FontFamily
): AnnotatedString = buildAnnotatedString {
    splitMixedScriptRuns(text).forEach { run ->
        withStyle(
            SpanStyle(
                fontFamily = if (run.isBengali) bnFamily else enFamily,
                letterSpacing = if (run.isBengali) APP_UI_SUBTLE_BN_LETTER_SPACING else APP_UI_SUBTLE_EN_LETTER_SPACING
            )
        ) {
            append(run.text)
        }
    }
}

internal fun buildResultMakerTypography(fontFamily: FontFamily): Typography {
    val base = Typography()
    val subtleLs = APP_UI_SUBTLE_BN_LETTER_SPACING
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = fontFamily, letterSpacing = subtleLs),
        displayMedium = base.displayMedium.copy(fontFamily = fontFamily, letterSpacing = subtleLs),
        displaySmall = base.displaySmall.copy(fontFamily = fontFamily, letterSpacing = subtleLs),
        headlineLarge = base.headlineLarge.copy(fontFamily = fontFamily, letterSpacing = subtleLs),
        headlineMedium = base.headlineMedium.copy(fontFamily = fontFamily, letterSpacing = subtleLs),
        headlineSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 21.sp,
            lineHeight = 26.sp,
            letterSpacing = subtleLs
        ),
        titleLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 17.5.sp,
            lineHeight = 22.sp,
            letterSpacing = subtleLs
        ),
        titleMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.5.sp,
            lineHeight = 19.sp,
            letterSpacing = subtleLs
        ),
        titleSmall = base.titleSmall.copy(fontFamily = fontFamily, letterSpacing = subtleLs),
        bodyLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 14.5.sp,
            lineHeight = 20.sp,
            letterSpacing = subtleLs
        ),
        bodyMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 17.5.sp,
            letterSpacing = subtleLs
        ),
        bodySmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            letterSpacing = subtleLs
        ),
        labelLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.5.sp,
            lineHeight = 16.sp,
            letterSpacing = subtleLs
        ),
        labelMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.5.sp,
            lineHeight = 15.sp,
            letterSpacing = subtleLs
        ),
        labelSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 10.5.sp,
            lineHeight = 13.sp,
            letterSpacing = subtleLs
        )
    )
}

private val ResultMakerShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp)
)

@Composable
fun appFilterChipColors(): SelectableChipColors = FilterChipDefaults.filterChipColors(
    containerColor = MaterialTheme.colorScheme.surface,
    labelColor = SlateText,
    iconColor = SlateMuted,
    selectedContainerColor = TealPrimary,
    selectedLabelColor = Color.White,
    selectedLeadingIconColor = Color.White,
    selectedTrailingIconColor = Color.White,
    disabledContainerColor = SlateBg,
    disabledLabelColor = SlateMuted,
    disabledLeadingIconColor = SlateMuted,
    disabledTrailingIconColor = SlateMuted,
    disabledSelectedContainerColor = TealContainer
)

@Composable
fun appFilterChipBorder(
    selected: Boolean,
    enabled: Boolean = true
): BorderStroke = FilterChipDefaults.filterChipBorder(
    enabled = enabled,
    selected = selected,
    borderColor = SlateOutline,
    selectedBorderColor = TealPrimary,
    disabledBorderColor = SlateOutline,
    disabledSelectedBorderColor = TealPrimary.copy(alpha = 0.6f),
    borderWidth = 1.dp,
    selectedBorderWidth = 1.5.dp
)

@Composable
fun ResultMakerTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    appFontId: String = "system",
    appEnglishFontId: String = "system",
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDarkTheme = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> systemDark
    }
    AppThemeState.isDark = useDarkTheme

    val context = LocalContext.current
    val typography = remember(appFontId, appEnglishFontId, context) {
        buildResultMakerTypography(appComposeFontFamily(appFontId, appEnglishFontId, context))
    }
    MaterialTheme(
        colorScheme = if (useDarkTheme) DarkColorScheme else LightColorScheme,
        typography = typography,
        shapes = ResultMakerShapes,
        content = content
    )
}
