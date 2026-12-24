package com.kgps.result

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

const val X_KEY_BRN = "BRN"
const val X_KEY_STUDENT_CODE = "STU_ID"
const val X_KEY_ACADEMIC_YEAR = "ACAD_YEAR"

data class StudentIdPatternPreset(
    val pattern: String,
    val labelBn: String
)

data class StudentIdConfig(
    val pattern: String = StudentIdGenerator.DEFAULT_PATTERN,
    val useBanglaDigits: Boolean = true
)

object StudentIdGenerator {
    const val DEFAULT_PATTERN = "{YY}{C}{RR}"

    val TOKENS = listOf(
        "{YY}" to "সালের শেষ ২ অঙ্ক (২৬)",
        "{YYYY}" to "পূর্ণ সাল (২০২৬)",
        "{C}" to "শ্রেণি (৫)",
        "{CC}" to "২ অঙ্কের শ্রেণি (০৫)",
        "{R}" to "রোল (৩)",
        "{RR}" to "২ অঙ্কের রোল (০৩)",
        "{RRR}" to "৩ অঙ্কের রোল (০০৩)"
    )

    val PRESETS = listOf(
        StudentIdPatternPreset("{YY}{C}{RR}", "ডিফল্ট (২৬৫০৩)"),
        StudentIdPatternPreset("{YY}-{C}-{RR}", "ড্যাশসহ (২৬-৫-০৩)"),
        StudentIdPatternPreset("{YYYY}{CC}{RR}", "পূর্ণ সাল (২০২৬০৫০৩)"),
        StudentIdPatternPreset("{YY}{CC}{RRR}", "৩ অঙ্ক রোল (২৬০৫০০৩)"),
        StudentIdPatternPreset("{C}{RR}", "সংক্ষিপ্ত (৫০৩)")
    )

    fun normalizedPattern(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.isEmpty()) DEFAULT_PATTERN else trimmed
    }

    /**
     * Generates a student ID code from academic year, class id, and roll using [config].
     * Example: year="২০২৬", cls=5, roll=3, pattern="{YY}{C}{RR}" -> "২৬৫০৩" (or "26503").
     *
     * Returns empty string if [cls] <= 0 or ([roll] <= 0 and ![allowZeroRoll]).
     */
    fun format(
        yearRaw: String,
        cls: Int,
        roll: Int,
        config: StudentIdConfig = StudentIdConfig(),
        prePrimaryClassId: Int = prePrimaryClassIdFor(),
        allowZeroRoll: Boolean = false
    ): String {
        if (cls <= 0) return ""
        if (roll <= 0 && !allowZeroRoll) return ""

        val yearDigits = fromBn(yearRaw).filter { it in '0'..'9' }
        val fullYear = when {
            yearDigits.length >= 4 -> yearDigits.take(4)
            yearDigits.length == 2 -> "20$yearDigits"
            else -> "2026"
        }
        val shortYear = fullYear.takeLast(2)

        val classNum = if (cls == prePrimaryClassId) 0 else cls
        val classOne = classNum.toString()
        val classTwo = classNum.toString().padStart(2, '0')

        val safeRoll = roll.coerceAtLeast(0)
        val rollOne = safeRoll.toString()
        val rollTwo = safeRoll.toString().padStart(2, '0')
        val rollThree = safeRoll.toString().padStart(3, '0')

        val pattern = normalizedPattern(config.pattern)
        val asciiResult = pattern
            .replace("{YYYY}", fullYear, ignoreCase = true)
            .replace("{YY}", shortYear, ignoreCase = true)
            .replace("{CC}", classTwo, ignoreCase = true)
            .replace("{C}", classOne, ignoreCase = true)
            .replace("{RRR}", rollThree, ignoreCase = true)
            .replace("{RR}", rollTwo, ignoreCase = true)
            .replace("{R}", rollOne, ignoreCase = true)
            .trim()

        return if (config.useBanglaDigits) bn(asciiResult) else fromBn(asciiResult)
    }

    fun preview(
        config: StudentIdConfig,
        yearRaw: String = "২০২৬",
        cls: Int = 5,
        roll: Int = 3,
        prePrimaryClassId: Int = prePrimaryClassIdFor()
    ): String = format(
        yearRaw = yearRaw.ifBlank { "২০২৬" },
        cls = cls,
        roll = roll,
        config = config,
        prePrimaryClassId = prePrimaryClassId,
        allowZeroRoll = true
    )

    fun isSameIdIgnoringNumeralSystem(a: String, b: String): Boolean =
        fromBn(a).trim() == fromBn(b).trim()
}

object StudentIdPrefsStore {
    private const val PREFS_NAME = "student_id_prefs"
    private const val KEY_PATTERN = "student_id_pattern"
    private const val KEY_USE_BANGLA = "student_id_use_bangla"

    private val _configFlow = MutableStateFlow(StudentIdConfig())
    val configFlow: StateFlow<StudentIdConfig> = _configFlow.asStateFlow()

    @Volatile
    private var loaded = false

    fun load(context: Context): StudentIdConfig {
        if (loaded) return _configFlow.value
        val prefs = runCatching {
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }.getOrNull()
        val pattern = StudentIdGenerator.normalizedPattern(
            prefs?.getString(KEY_PATTERN, StudentIdGenerator.DEFAULT_PATTERN).orEmpty()
        )
        val useBangla = prefs?.getBoolean(KEY_USE_BANGLA, true) ?: true
        val resolved = StudentIdConfig(pattern = pattern, useBanglaDigits = useBangla)
        _configFlow.value = resolved
        loaded = true
        return resolved
    }

    fun update(context: Context, config: StudentIdConfig) {
        val cleaned = config.copy(pattern = StudentIdGenerator.normalizedPattern(config.pattern))
        _configFlow.value = cleaned
        loaded = true
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_PATTERN, cleaned.pattern)
                .putBoolean(KEY_USE_BANGLA, cleaned.useBanglaDigits)
                .apply()
        }
    }
}
