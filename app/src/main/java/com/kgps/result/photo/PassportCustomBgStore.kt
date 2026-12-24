package com.kgps.result.photo

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

/**
 * Persists teacher-saved custom passport background colors in local SharedPreferences.
 * Pure string/color helpers are separated so they can be unit-tested without Android stubs.
 */
object PassportCustomBgStore {
    private const val PREFS_NAME = "passport_custom_bg_prefs"
    private const val KEY_SAVED_COLORS = "saved_bg_colors_hex"
    const val MAX_SAVED_COLORS = 12

    val STUDIO_PRESETS: List<Int> = listOf(
        0xFF1E73BE.toInt(), // Classic Studio Blue
        0xFF1A4E8A.toInt(), // Deep Navy Blue
        0xFF4FA8E8.toInt(), // Bright Sky Blue
        0xFFCFEBF5.toInt(), // Soft Ice Cyan
        0xFFD8F3E5.toInt(), // Studio Mint
        0xFFFAF3E0.toInt(), // Warm Cream
        0xFFDDE3E8.toInt(), // Cool Studio Gray
        0xFFC62828.toInt()  // Passport Red
    )

    fun load(context: Context): List<Int> = runCatching {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SAVED_COLORS, null)
            .orEmpty()
        deserializeColors(raw)
    }.getOrDefault(emptyList())

    fun saveColor(context: Context, colorInt: Int): List<Int> {
        val updated = addColor(load(context), colorInt)
        persist(context, updated)
        return updated
    }

    fun deleteColor(context: Context, colorInt: Int): List<Int> {
        val updated = removeColor(load(context), colorInt)
        persist(context, updated)
        return updated
    }

    private fun persist(context: Context, colors: List<Int>) {
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_SAVED_COLORS, serializeColors(colors))
                .apply()
        }
    }

    internal fun normalizeOpaque(colorInt: Int): Int = (0xFF shl 24) or (colorInt and 0x00FFFFFF)

    internal fun addColor(existing: List<Int>, colorInt: Int): List<Int> {
        val normalized = normalizeOpaque(colorInt)
        return (listOf(normalized) + existing.map(::normalizeOpaque).filter { it != normalized })
            .take(MAX_SAVED_COLORS)
    }

    internal fun removeColor(existing: List<Int>, colorInt: Int): List<Int> {
        val normalized = normalizeOpaque(colorInt)
        return existing.map(::normalizeOpaque).filter { it != normalized }
    }

    internal fun formatHexColor(colorInt: Int): String {
        val rgb = colorInt and 0x00FFFFFF
        return String.format(java.util.Locale.US, "#%06X", rgb)
    }

    internal fun parseHexColor(input: String): Int? {
        val cleaned = input.trim().removePrefix("#").uppercase()
        val fullHex = when (cleaned.length) {
            3 -> buildString(6) {
                cleaned.forEach { ch ->
                    append(ch)
                    append(ch)
                }
            }
            6 -> cleaned
            8 -> cleaned.substring(2) // strip alpha if ARGB pasted
            else -> return null
        }
        val rgb = fullHex.toLongOrNull(16) ?: return null
        if (rgb !in 0..0xFFFFFF) return null
        return (0xFF shl 24) or rgb.toInt()
    }

    internal fun serializeColors(colors: List<Int>): String =
        colors.take(MAX_SAVED_COLORS).joinToString(",") { formatHexColor(it) }

    internal fun deserializeColors(raw: String): List<Int> {
        if (raw.isBlank()) return emptyList()
        return raw.split(",")
            .mapNotNull { parseHexColor(it) }
            .distinct()
            .take(MAX_SAVED_COLORS)
    }

    /**
     * Pure-Kotlin luminance helper (0f = black, 1f = white) for choosing high-contrast icon/text tint.
     */
    internal fun isLightColor(colorInt: Int): Boolean {
        val r = (colorInt shr 16) and 0xFF
        val g = (colorInt shr 8) and 0xFF
        val b = colorInt and 0xFF
        val luma = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
        return luma >= 0.62f
    }

    /**
     * Pure HSV (h in 0..360, s in 0..1, v in 0..1) to opaque ARGB int conversion.
     */
    internal fun hsvToArgb(h: Float, s: Float, v: Float): Int {
        val hue = ((h % 360f) + 360f) % 360f
        val sat = s.coerceIn(0f, 1f)
        val valC = v.coerceIn(0f, 1f)
        val c = valC * sat
        val x = c * (1f - kotlin.math.abs(((hue / 60f) % 2f) - 1f))
        val m = valC - c
        val (rp, gp, bp) = when {
            hue < 60f -> Triple(c, x, 0f)
            hue < 120f -> Triple(x, c, 0f)
            hue < 180f -> Triple(0f, c, x)
            hue < 240f -> Triple(0f, x, c)
            hue < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val r = ((rp + m) * 255f).roundToInt().coerceIn(0, 255)
        val g = ((gp + m) * 255f).roundToInt().coerceIn(0, 255)
        val b = ((bp + m) * 255f).roundToInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    /**
     * Pure opaque ARGB int to HSV Triple (h in 0..360, s in 0..1, v in 0..1).
     */
    internal fun argbToHsv(colorInt: Int): Triple<Float, Float, Float> {
        val r = ((colorInt shr 16) and 0xFF) / 255f
        val g = ((colorInt shr 8) and 0xFF) / 255f
        val b = (colorInt and 0xFF) / 255f
        val maxC = maxOf(r, g, b)
        val minC = minOf(r, g, b)
        val delta = maxC - minC
        val h = when {
            delta < 1e-5f -> 0f
            maxC == r -> 60f * (((g - b) / delta) % 6f)
            maxC == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }
        val s = if (maxC < 1e-5f) 0f else delta / maxC
        return Triple(h, s, maxC)
    }
}

enum class PassportPhotoSize(
    val id: String,
    val labelBn: String,
    val subtitleBn: String,
    val aspect: Float,
    val outputWidth: Int,
    val outputHeight: Int,
    val saveWidth: Int,
    val saveHeight: Int
) {
    MM_35X45(
        id = "35x45",
        labelBn = "৩৫×৪৫ মিমি",
        subtitleBn = "স্কুল আইডি ও ভিসা স্ট্যান্ডার্ড (৭:৯)",
        aspect = 35f / 45f,
        outputWidth = 420,
        outputHeight = 540,
        saveWidth = 840,
        saveHeight = 1080
    ),
    MM_45X55(
        id = "45x55",
        labelBn = "৪৫×৫৫ মিমি",
        subtitleBn = "বাংলাদেশ পাসপোর্ট স্ট্যান্ডার্ড (৯:১১)",
        aspect = 45f / 55f,
        outputWidth = 450,
        outputHeight = 550,
        saveWidth = 882,
        saveHeight = 1078
    );

    companion object {
        fun fromId(id: String?): PassportPhotoSize =
            entries.firstOrNull { it.id == id } ?: MM_35X45
    }
}

object PassportPhotoPrefsStore {
    private const val PREFS_NAME = "passport_photo_prefs"
    private const val KEY_PHOTO_SIZE = "passport_photo_size_id"

    private val _sizeFlow = MutableStateFlow(PassportPhotoSize.MM_35X45)
    val sizeFlow: StateFlow<PassportPhotoSize> = _sizeFlow.asStateFlow()

    @Volatile
    private var loaded = false

    fun load(context: Context): PassportPhotoSize {
        if (loaded) return _sizeFlow.value
        val saved = runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_PHOTO_SIZE, null)
        }.getOrNull()
        val resolved = PassportPhotoSize.fromId(saved)
        _sizeFlow.value = resolved
        loaded = true
        return resolved
    }

    fun setSize(context: Context, size: PassportPhotoSize) {
        _sizeFlow.value = size
        loaded = true
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_PHOTO_SIZE, size.id)
                .apply()
        }
    }
}
