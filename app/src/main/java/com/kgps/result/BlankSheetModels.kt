package com.kgps.result

enum class BlankColFill {
    NONE,
    ROLL,
    NAME
}

enum class BlankColAlign {
    LEFT,
    CENTER
}

enum class BlankRollNameMode(val labelBn: String) {
    BOTH("রোল+নাম"),
    ROLL_ONLY("শুধু রোল"),
    NAME_ONLY("শুধু নাম"),
    NONE("নেই")
}

enum class BlankSheetOrientation(val labelBn: String) {
    PORTRAIT("খাড়া A4"),
    LANDSCAPE("আড়াআড়ি A4")
}

enum class BlankNumeralStyle(val shortLabelBn: String, val labelBn: String) {
    BENGALI("বাংলা (১২৩)", "বাংলা সংখ্যা (১, ২, ৩)"),
    ENGLISH("English (123)", "ইংরেজি সংখ্যা (1, 2, 3)")
}

enum class BlankBottomCodeStyle(val labelBn: String) {
    THIN_QR("নিচে ছোট QR"),
    CODE_128("নিচে বারকোড")
}

enum class BlankSheetRowFitMode(val labelBn: String) {
    FIXED_ROWS("নির্দিষ্ট সারি"),
    AUTO_FIT_PAGES("অটোফিট পেজ")
}

enum class BlankHeaderSplitMode(val labelBn: String) {
    NONE("সাধারণ"),
    HORIZONTAL("উপর-নিচ"),
    VERTICAL("পাশাপাশি")
}

data class BlankSheetColumn(
    val id: String,
    val titleBn: String,
    val widthWeight: Float = 1f,
    val fillWith: BlankColFill = BlankColFill.NONE,
    val align: BlankColAlign = BlankColAlign.CENTER,
    val compKey: String? = null,
    val isCustom: Boolean = false,
    val groupBn: String? = null,
    val pickerLabelBn: String = titleBn,
    val headerSplitMode: BlankHeaderSplitMode = BlankHeaderSplitMode.NONE,
    val headerSplitParts: List<String> = emptyList()
) {
    fun resolvedHeaderParts(): List<String> {
        if (headerSplitMode == BlankHeaderSplitMode.NONE) return emptyList()
        val explicit = headerSplitParts.map { it.trim() }
        if (explicit.size >= 2 && explicit.any { it.isNotEmpty() }) {
            return explicit.take(4)
        }
        val fromTitle = titleBn.split('\n', '|', '/')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (fromTitle.size >= 2) return fromTitle.take(4)
        val first = explicit.firstOrNull { it.isNotEmpty() } ?: titleBn.trim()
        return listOf(first, "")
    }

    fun resolvedHeaderLabel(): String {
        if (headerSplitMode == BlankHeaderSplitMode.NONE) return titleBn
        val nonEmpty = resolvedHeaderParts().filter { it.isNotBlank() }
        return if (nonEmpty.isNotEmpty()) nonEmpty.joinToString(" / ") else titleBn
    }
}

enum class BlankSheetPreset(val labelBn: String, val columnIds: List<String>) {
    THREE_TERM_MARKS(
        "৩ প্রান্তিক নম্বর",
        listOf(
            "ROLL", "NAME",
            "T1_CONT", "T1_WR",
            "T2_CONT", "T2_WR",
            "T3_CONT", "T3_WR"
        )
    ),
    MONTHLY_ATTENDANCE(
        "মাসিক উপস্থিতি",
        listOf(
            "ROLL", "NAME",
            "M_ATT_01", "M_ATT_02", "M_ATT_03", "M_ATT_04", "M_ATT_05",
            "M_ATT_TOTAL"
        )
    ),
    CUSTOM_FORM(
        "কাস্টম ফর্ম",
        listOf("ROLL", "NAME", "CUSTOM_DEFAULT_1", "CUSTOM_DEFAULT_2")
    ),
    THREE_TERM_ATTENDANCE_TRAITS(
        "৩ প্রান্তিক উপস্থিতি ও গুণাবলি",
        listOf(
            "ROLL", "NAME",
            "T1_PRES", "T1_ACT", "T1_DISC", "T1_COND",
            "T2_PRES", "T2_ACT", "T2_DISC", "T2_COND",
            "T3_PRES", "T3_ACT", "T3_DISC", "T3_COND"
        )
    ),
    SINGLE_TERM_ATTENDANCE_TRAITS(
        "উপস্থিতি ও গুণাবলি",
        listOf("ROLL", "NAME", "ATT", "TRAIT_ACT", "TRAIT_DISC", "TRAIT_COND")
    ),
    FULL_MARKS(
        "পূর্ণাঙ্গ নম্বর",
        listOf("ROLL", "NAME", "TB", "ACT", "LANG", "CT", "CONT", "WR", "TOTAL")
    ),
    COMPACT_MARKS(
        "সংক্ষিপ্ত নম্বর",
        listOf("ROLL", "NAME", "CONT", "WR", "TOTAL", "REMARK")
    ),
    ROLL_NAME_TOTAL(
        "সহজ মোট",
        listOf("ROLL", "NAME", "TOTAL", "REMARK")
    ),
    ATTENDANCE_SIGN(
        "হাজিরা/স্বাক্ষর",
        listOf("ROLL", "NAME", "ATT", "REMARK", "SIGN")
    )
}

data class BlankSubjectOption(
    val key: String?,
    val labelBn: String
)

object BlankSheetCatalog {
    const val ALL_SUBJECTS_KEY = "__ALL__"

    val THREE_TERM_MARK_IDS: Set<String> = setOf(
        "T1_CONT", "T1_WR", "T1_TOTAL",
        "T2_CONT", "T2_WR", "T2_TOTAL",
        "T3_CONT", "T3_WR", "T3_TOTAL"
    )

    val THREE_TERM_TOTAL_IDS: Set<String> = setOf("T1_TOTAL", "T2_TOTAL", "T3_TOTAL")

    val THREE_TERM_TRAIT_IDS: Set<String> = setOf(
        "T1_DAYS", "T1_PRES", "T1_ACT", "T1_DISC", "T1_COND",
        "T2_DAYS", "T2_PRES", "T2_ACT", "T2_DISC", "T2_COND",
        "T3_DAYS", "T3_PRES", "T3_ACT", "T3_DISC", "T3_COND"
    )

    val SINGLE_TERM_TRAIT_IDS: Set<String> = setOf("TRAIT_ACT", "TRAIT_DISC", "TRAIT_COND")

    private fun threeTermMarkColsFor(term: Int): List<BlankSheetColumn> {
        val tOrd = termOrdinalBn(term)
        val grp = termNameBn(term)
        return listOf(
            BlankSheetColumn("T${term}_CONT", "ধারাবাহিক", widthWeight = 1.00f, compKey = "CONT", groupBn = grp, pickerLabelBn = "$tOrd-ধারাবাহিক"),
            BlankSheetColumn("T${term}_WR", "সামষ্টিক", widthWeight = 0.92f, compKey = "WR", groupBn = grp, pickerLabelBn = "$tOrd-সামষ্টিক"),
            BlankSheetColumn("T${term}_TOTAL", "মোট", widthWeight = 0.84f, compKey = "TOTAL", groupBn = grp, pickerLabelBn = "$tOrd-মোট")
        )
    }

    private fun threeTermTraitColsFor(term: Int): List<BlankSheetColumn> {
        val tOrd = termOrdinalBn(term)
        val grp = termNameBn(term)
        return listOf(
            BlankSheetColumn("T${term}_DAYS", "কার্যদিবস", widthWeight = 0.86f, groupBn = grp, pickerLabelBn = "$tOrd-কার্যদিবস"),
            BlankSheetColumn("T${term}_PRES", "উপস্থিতি", widthWeight = 0.78f, groupBn = grp, pickerLabelBn = "$tOrd-উপস্থিতি"),
            BlankSheetColumn("T${term}_ACT", "সক্রিয়তা", widthWeight = 0.85f, groupBn = grp, pickerLabelBn = "$tOrd-সক্রিয়তা"),
            BlankSheetColumn("T${term}_DISC", "শৃঙ্খলা", widthWeight = 0.82f, groupBn = grp, pickerLabelBn = "$tOrd-শৃঙ্খলা"),
            BlankSheetColumn("T${term}_COND", "আচরণ", widthWeight = 0.82f, groupBn = grp, pickerLabelBn = "$tOrd-আচরণ")
        )
    }

    val MONTH_SHORT_NAMES_BN: List<String> = listOf(
        "জানু", "ফেব", "মার্চ", "এপ্রি", "মে", "জুন",
        "জুলা", "আগ", "সেপ্টে", "অক্টো", "নভে", "ডিসে"
    )

    val MONTH_FULL_NAMES_BN: List<String> = listOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )

    val MONTHLY_ATTENDANCE_IDS: Set<String> = (1..12).map { m ->
        "M_ATT_${m.toString().padStart(2, '0')}"
    }.toSet()

    const val MONTHLY_TOTAL_ID: String = "M_ATT_TOTAL"

    private fun monthlyAttColumns(): List<BlankSheetColumn> = (1..12).map { m ->
        val mStr = m.toString().padStart(2, '0')
        val fullName = MONTH_FULL_NAMES_BN[m - 1]
        BlankSheetColumn(
            id = "M_ATT_$mStr",
            titleBn = fullName,
            widthWeight = 0.95f,
            pickerLabelBn = fullName,
            headerSplitMode = BlankHeaderSplitMode.HORIZONTAL,
            headerSplitParts = listOf(fullName, "কার্যদিবস")
        )
    } + BlankSheetColumn(
        id = MONTHLY_TOTAL_ID,
        titleBn = "মোট",
        widthWeight = 0.92f,
        pickerLabelBn = "মোট উপস্থিত",
        headerSplitMode = BlankHeaderSplitMode.HORIZONTAL,
        headerSplitParts = listOf("মোট", "কার্যদিবস")
    )

    val ALL_COLUMNS: List<BlankSheetColumn> = listOf(
        BlankSheetColumn("ROLL", "রোল", widthWeight = 0.65f, fillWith = BlankColFill.ROLL, align = BlankColAlign.CENTER),
        BlankSheetColumn("NAME", "নাম", widthWeight = 2.35f, fillWith = BlankColFill.NAME, align = BlankColAlign.LEFT),
        BlankSheetColumn("TB", "পাঠ্যবই", widthWeight = 0.90f, compKey = "TB"),
        BlankSheetColumn("ACT", "কাজ", widthWeight = 0.80f, compKey = "ACT"),
        BlankSheetColumn("LANG", "ভাষা", widthWeight = 0.80f, compKey = "LANG"),
        BlankSheetColumn("CT", "অভীক্ষা", widthWeight = 0.90f, compKey = "CT"),
        BlankSheetColumn("CONT", "ধারাবাহিক", widthWeight = 1.05f, compKey = "CONT"),
        BlankSheetColumn("WR", "লিখিত", widthWeight = 0.88f, compKey = "WR"),
        BlankSheetColumn("TOTAL", "মোট", widthWeight = 0.88f, compKey = "TOTAL")
    ) +
        threeTermMarkColsFor(1) + threeTermMarkColsFor(2) + threeTermMarkColsFor(3) +
        threeTermTraitColsFor(1) + threeTermTraitColsFor(2) + threeTermTraitColsFor(3) +
        monthlyAttColumns() +
        listOf(
            BlankSheetColumn("GRADE", "গ্রেড", widthWeight = 0.78f),
            BlankSheetColumn("GP", "জিপি", widthWeight = 0.72f),
            BlankSheetColumn("MERIT", "মেধাক্রম", widthWeight = 0.88f),
            BlankSheetColumn("ATT", "উপস্থিতি", widthWeight = 0.90f),
            BlankSheetColumn("TRAIT_ACT", "সক্রিয়তা", widthWeight = 0.90f, pickerLabelBn = "সহপাঠ/সক্রিয়তা"),
            BlankSheetColumn("TRAIT_DISC", "শৃঙ্খলা", widthWeight = 0.88f),
            BlankSheetColumn("TRAIT_COND", "আচরণ", widthWeight = 0.88f),
            BlankSheetColumn("REMARK", "মন্তব্য", widthWeight = 1.50f, align = BlankColAlign.LEFT),
            BlankSheetColumn("SIGN", "স্বাক্ষর", widthWeight = 1.00f)
        )

    val DEFAULT_COLUMNS: List<BlankSheetColumn> =
        BlankSheetPreset.THREE_TERM_MARKS.columnIds.mapNotNull { id -> ALL_COLUMNS.find { it.id == id } }

    val SUBJECT_OPTIONS: List<BlankSubjectOption> = listOf(
        BlankSubjectOption(ALL_SUBJECTS_KEY, "সব বিষয় (একসাথে সব)"),
        BlankSubjectOption("BAN", "বাংলা"),
        BlankSubjectOption("ENG", "ইংরেজি"),
        BlankSubjectOption("MATH", "গণিত"),
        BlankSubjectOption("SOC", "সমাজ ও বিজ্ঞান"),
        BlankSubjectOption("SCI", "বিজ্ঞান"),
        BlankSubjectOption("BGW", "বাংলাদেশ ও বিশ্বপরিচয়"),
        BlankSubjectOption("REL", "ধর্ম ও নৈতিক শিক্ষা"),
        BlankSubjectOption("PE", "শারীরিক শিক্ষা"),
        BlankSubjectOption("ART", "শিল্পকলা"),
        BlankSubjectOption(null, "সাধারণ / কাস্টম")
    )

    fun byId(id: String): BlankSheetColumn? = ALL_COLUMNS.find { it.id == id }

    fun presetColumns(preset: BlankSheetPreset): List<BlankSheetColumn> {
        if (preset == BlankSheetPreset.CUSTOM_FORM) {
            return listOfNotNull(
                byId("ROLL"),
                byId("NAME"),
                BlankSheetColumn(
                    id = "CUSTOM_DEFAULT_1",
                    titleBn = "কলাম-১",
                    widthWeight = 1.0f,
                    isCustom = true
                ),
                BlankSheetColumn(
                    id = "CUSTOM_DEFAULT_2",
                    titleBn = "কলাম-২",
                    widthWeight = 1.0f,
                    isCustom = true
                )
            )
        }
        return preset.columnIds.mapNotNull { byId(it) }
    }

    fun threeTermMarksColumns(includeTotal: Boolean): List<BlankSheetColumn> {
        val ids = buildList {
            add("ROLL")
            add("NAME")
            for (t in 1..3) {
                add("T${t}_CONT")
                add("T${t}_WR")
                if (includeTotal) add("T${t}_TOTAL")
            }
        }
        return ids.mapNotNull { byId(it) }
    }

    fun isThreeTermMarksActive(columns: List<BlankSheetColumn>): Boolean =
        columns.any { it.id in THREE_TERM_MARK_IDS }

    fun hasThreeTermTotals(columns: List<BlankSheetColumn>): Boolean =
        columns.any { it.id in THREE_TERM_TOTAL_IDS }

    fun isThreeTermAttendanceTraitsActive(columns: List<BlankSheetColumn>): Boolean =
        columns.any { it.id in THREE_TERM_TRAIT_IDS }

    fun hasSingleTermTraitColumns(columns: List<BlankSheetColumn>): Boolean =
        columns.any { it.id in SINGLE_TERM_TRAIT_IDS }

    fun monthColId(month: Int): String = "M_ATT_${month.coerceIn(1, 12).toString().padStart(2, '0')}"

    fun monthFromColId(id: String): Int? {
        val m = Regex("^M_ATT_(\\d{2})$").matchEntire(id.trim().uppercase()) ?: return null
        return m.groupValues[1].toIntOrNull()?.takeIf { it in 1..12 }
    }

    fun isMonthlyAttendanceActive(columns: List<BlankSheetColumn>): Boolean =
        columns.any { it.id in MONTHLY_ATTENDANCE_IDS || it.id == MONTHLY_TOTAL_ID }

    fun activeMonthlyNumbers(columns: List<BlankSheetColumn>): List<Int> =
        columns.mapNotNull { monthFromColId(it.id) }.distinct().sorted()

    fun sumActiveMonthWorkingDays(
        columns: List<BlankSheetColumn>,
        monthlyWorkingDays: Map<Int, String>
    ): Int? {
        val activeMonths = activeMonthlyNumbers(columns)
        if (activeMonths.isEmpty()) return null
        var sum = 0
        var hasAny = false
        activeMonths.forEach { m ->
            val digits = fromBn(monthlyWorkingDays[m].orEmpty()).filter { it.isDigit() }
            val num = digits.toIntOrNull()
            if (num != null && num > 0) {
                sum += num
                hasAny = true
            }
        }
        return if (hasAny) sum else null
    }

    fun isCustomOnlyForm(columns: List<BlankSheetColumn>): Boolean =
        !isThreeTermMarksActive(columns) &&
            !isThreeTermAttendanceTraitsActive(columns) &&
            !isMonthlyAttendanceActive(columns) &&
            !isSingleTermAttendanceTraitsActive(columns) &&
            columns.none { it.compKey != null } &&
            columns.any { it.isCustom || it.id.startsWith("CUSTOM_") || it.id.startsWith("CUS:") }

    fun rollNameMode(columns: List<BlankSheetColumn>): BlankRollNameMode {
        val hasRoll = columns.any { it.id == "ROLL" }
        val hasName = columns.any { it.id == "NAME" }
        return when {
            hasRoll && hasName -> BlankRollNameMode.BOTH
            hasRoll -> BlankRollNameMode.ROLL_ONLY
            hasName -> BlankRollNameMode.NAME_ONLY
            else -> BlankRollNameMode.NONE
        }
    }

    fun withRollNameMode(
        columns: List<BlankSheetColumn>,
        mode: BlankRollNameMode
    ): List<BlankSheetColumn> {
        val existingRoll = columns.find { it.id == "ROLL" } ?: byId("ROLL")!!
        val existingName = columns.find { it.id == "NAME" } ?: byId("NAME")!!
        val rest = columns.filterNot { it.id == "ROLL" || it.id == "NAME" }
        return buildList {
            if (mode == BlankRollNameMode.BOTH || mode == BlankRollNameMode.ROLL_ONLY) {
                add(existingRoll)
            }
            if (mode == BlankRollNameMode.BOTH || mode == BlankRollNameMode.NAME_ONLY) {
                add(existingName)
            }
            addAll(rest)
        }
    }

    fun toggleMonthlyColumn(
        columns: List<BlankSheetColumn>,
        month: Int
    ): List<BlankSheetColumn> {
        val cleanMonth = month.coerceIn(1, 12)
        val colId = monthColId(cleanMonth)
        val exists = columns.any { it.id == colId }
        if (exists) {
            val remaining = columns.filterNot { it.id == colId }
            return if (remaining.any { it.id in MONTHLY_ATTENDANCE_IDS }) remaining else columns
        }
        val newCol = byId(colId) ?: return columns
        val insertIdx = columns.indexOfFirst { existing ->
            val existingMonth = monthFromColId(existing.id)
            (existingMonth != null && existingMonth > cleanMonth) ||
                existing.id in setOf(MONTHLY_TOTAL_ID, "REMARK", "SIGN", "GRADE", "GP", "MERIT") ||
                existing.isCustom
        }.let { if (it < 0) columns.size else it }
        return columns.toMutableList().apply { add(insertIdx, newCol) }
    }

    fun toggleMonthlyTotalColumn(
        columns: List<BlankSheetColumn>,
        includeTotal: Boolean
    ): List<BlankSheetColumn> {
        val hasTotal = columns.any { it.id == MONTHLY_TOTAL_ID }
        if (includeTotal && hasTotal) return columns
        if (!includeTotal) return columns.filterNot { it.id == MONTHLY_TOTAL_ID }
        val totalCol = byId(MONTHLY_TOTAL_ID) ?: return columns
        val lastMonthIdx = columns.indexOfLast { it.id in MONTHLY_ATTENDANCE_IDS }
        val insertIdx = if (lastMonthIdx >= 0) lastMonthIdx + 1 else columns.size
        return columns.toMutableList().apply { add(insertIdx, totalCol) }
    }

    fun isSingleTermAttendanceTraitsActive(columns: List<BlankSheetColumn>): Boolean =
        !isThreeTermMarksActive(columns) &&
            !isThreeTermAttendanceTraitsActive(columns) &&
            !isMonthlyAttendanceActive(columns) &&
            columns.none { it.compKey != null } &&
            (hasSingleTermTraitColumns(columns) || columns.any { it.id == "ATT" })

    fun isThreeTermGroupedActive(columns: List<BlankSheetColumn>): Boolean =
        isThreeTermMarksActive(columns) || isThreeTermAttendanceTraitsActive(columns)

    fun toggleThreeTermTotals(columns: List<BlankSheetColumn>, includeTotal: Boolean): List<BlankSheetColumn> {
        val withoutTotals = columns.filterNot { it.id in THREE_TERM_TOTAL_IDS }
        if (!includeTotal) return withoutTotals
        val out = mutableListOf<BlankSheetColumn>()
        val catalogIdx = ALL_COLUMNS.mapIndexed { idx, col -> col.id to idx }.toMap()
        val extraTotals = mutableListOf<BlankSheetColumn>()
        for (t in 1..3) {
            val hasTermCol = withoutTotals.any { it.id.startsWith("T${t}_") }
            if (hasTermCol) byId("T${t}_TOTAL")?.let { extraTotals.add(it) }
        }
        out.addAll(withoutTotals)
        extraTotals.forEach { totCol ->
            val targetPos = catalogIdx[totCol.id] ?: return@forEach
            val insertAt = out.indexOfFirst { (catalogIdx[it.id] ?: Int.MAX_VALUE) > targetPos }
            if (insertAt < 0) out.add(totCol) else out.add(insertAt, totCol)
        }
        return out
    }

    fun pickerColumnsFor(current: List<BlankSheetColumn>): List<BlankSheetColumn> = when {
        isThreeTermAttendanceTraitsActive(current) -> ALL_COLUMNS.filter { col ->
            col.id in setOf("ROLL", "NAME", "REMARK", "SIGN") || col.id in THREE_TERM_TRAIT_IDS
        }
        isThreeTermMarksActive(current) -> ALL_COLUMNS.filter { col ->
            col.id in setOf("ROLL", "NAME", "GRADE", "GP", "MERIT", "REMARK", "SIGN") || col.id in THREE_TERM_MARK_IDS
        }
        isMonthlyAttendanceActive(current) -> ALL_COLUMNS.filter { col ->
            col.id in setOf("ROLL", "NAME", "REMARK", "SIGN") ||
                col.id in MONTHLY_ATTENDANCE_IDS ||
                col.id == MONTHLY_TOTAL_ID
        }
        else -> ALL_COLUMNS.filter { col ->
            col.id !in THREE_TERM_MARK_IDS &&
                col.id !in THREE_TERM_TRAIT_IDS &&
                col.id !in MONTHLY_ATTENDANCE_IDS &&
                col.id != MONTHLY_TOTAL_ID
        }
    }

    fun createCustomColumn(title: String): BlankSheetColumn {
        val clean = title.trim()
        val weight = when {
            clean.length >= 12 -> 1.45f
            clean.length >= 7 -> 1.15f
            else -> 0.95f
        }
        return BlankSheetColumn(
            id = "CUSTOM_${System.nanoTime()}_${clean.hashCode()}",
            titleBn = clean,
            widthWeight = weight,
            fillWith = BlankColFill.NONE,
            align = BlankColAlign.CENTER,
            compKey = null,
            isCustom = true
        )
    }

    fun formatDigits(raw: String, style: BlankNumeralStyle): String = when (style) {
        BlankNumeralStyle.BENGALI -> bn(fromBn(raw))
        BlankNumeralStyle.ENGLISH -> fromBn(raw)
    }

    fun formatInt(value: Int, style: BlankNumeralStyle, padTwo: Boolean = false): String {
        val en = if (padTwo) value.toString().padStart(2, '0') else value.toString()
        return if (style == BlankNumeralStyle.BENGALI) bn(en) else en
    }

    fun subjectTitleFor(subjectKey: String?, customTitle: String): String {
        val custom = customTitle.trim()
        if (subjectKey == null) return custom
        if (subjectKey == ALL_SUBJECTS_KEY) return "সব বিষয়"
        return SUBJECT_OPTIONS.find { it.key == subjectKey }?.labelBn ?: custom
    }

    fun shortSubjectTitleForSub(sub: Sub): String = when (sub.key) {
        "SOC" -> "সমাজ ও বিজ্ঞান"
        "REL" -> "ধর্ম ও নৈতিক শিক্ষা"
        "PE" -> "শারীরিক শিক্ষা"
        else -> SUBJECT_OPTIONS.find { it.key == sub.key }?.labelBn ?: sub.bn.substringBefore(" (")
    }

    fun termLabelFor(
        term: Int,
        customTermTitle: String = ""
    ): String = when (term) {
        1, 2, 3 -> termNameBn(term)
        0 -> "চূড়ান্ত মূল্যায়ন"
        -1 -> customTermTitle.trim()
        else -> ""
    }

    fun resolveMaxHint(cls: Int, subjectKey: String?, compKey: String?): Int? {
        if (subjectKey.isNullOrBlank() || subjectKey == ALL_SUBJECTS_KEY || compKey.isNullOrBlank()) return null
        val sub = subjectsFor(cls, "ইসলাম").find { it.key == subjectKey }
            ?: subjectsFor(3, "ইসলাম").find { it.key == subjectKey }
            ?: return null
        val maxVal = when (compKey) {
            "CONT" -> sub.comps.sumOf { it.max }
            "WR" -> sub.written
            "TOTAL" -> sub.max
            else -> sub.comps.find { it.key == compKey }?.max ?: 0
        }
        return maxVal.takeIf { it > 0 }
    }

    fun resolveCommonWorkingDaysByTerm(
        students: List<Student>,
        selectedClass: Int?
    ): Map<Int, String> {
        val pool = if (selectedClass != null) {
            students.filter { it.cls == selectedClass }.ifEmpty { students }
        } else {
            students
        }
        val out = linkedMapOf<Int, String>()
        for (t in 1..3) {
            val counts = pool.mapNotNull { st ->
                val clean = fromBn(st.x["DAYS_$t"].orEmpty()).filter { it.isDigit() }
                clean.takeIf { it.isNotEmpty() }
            }.groupingBy { it }.eachCount()
            val top = counts.maxByOrNull { it.value }?.key
            if (!top.isNullOrBlank()) out[t] = top
        }
        return out
    }
    fun buildSheetRefCode(
        cls: Int,
        subjectKey: String?,
        term: Int,
        columns: List<BlankSheetColumn>,
        hideTermInHeader: Boolean = false
    ): String {
        val is3TMarks = isThreeTermMarksActive(columns)
        val is3TTraits = isThreeTermAttendanceTraitsActive(columns)
        val isMonthlyAtt = isMonthlyAttendanceActive(columns)
        val hasAtt = columns.any { it.id == "ATT" }
        val hasSingleTraits = hasSingleTermTraitColumns(columns)
        val hasMarks = columns.any { it.compKey != null }
        val subPart = when {
            isMonthlyAtt && !hasMarks -> "MATT"
            is3TTraits && !is3TMarks && !hasMarks -> "ATT"
            !is3TTraits && (hasAtt || hasSingleTraits) && !hasMarks -> "ATT"
            !subjectKey.isNullOrBlank() && subjectKey != ALL_SUBJECTS_KEY -> subjectKey
            else -> "GEN"
        }
        val termPart = when {
            hideTermInHeader && !is3TMarks && !is3TTraits -> "NT"
            is3TMarks || is3TTraits -> "3T"
            term in 1..3 -> "T$term"
            term == 0 -> "ANN"
            else -> "TC"
        }
        val layoutPart = when {
            isMonthlyAtt && !hasMarks -> "MATT"
            is3TTraits && !is3TMarks -> "TRAITS"
            is3TMarks -> "3MARKS"
            !is3TTraits && hasSingleTraits && !hasMarks -> "TRAITS"
            hasAtt && !hasMarks -> "ATT"
            columns.any { it.compKey in setOf("TB", "ACT", "LANG", "CT") } -> "FULL"
            columns.any { it.compKey in setOf("CONT", "WR") } -> "COMPACT"
            columns.any { it.compKey == "TOTAL" } -> "TOTAL"
            else -> "CUSTOM"
        }
        return "REF:C$cls-$subPart-$termPart-$layoutPart"
    }

    fun buildExternalAiCsvPrompt(
        config: BlankSheetConfig,
        settings: Settings,
        allowedClassIds: List<Int>
    ): String {
        val cols = config.columns.ifEmpty { DEFAULT_COLUMNS }
        val is3TMarks = isThreeTermMarksActive(cols)
        val is3TTraits = isThreeTermAttendanceTraitsActive(cols)
        val isMonthlyAtt = isMonthlyAttendanceActive(cols)
        val hasMarks = cols.any { it.compKey != null }
        val isCustomForm = isCustomOnlyForm(cols)
        val hasSingleTraits = hasSingleTermTraitColumns(cols) && !is3TTraits && !hasMarks
        val hasAttSingle = (cols.any { it.id == "ATT" } || hasSingleTraits) && !is3TTraits && !isMonthlyAtt && !hasMarks
        val hasRoll = cols.any { it.id == "ROLL" }
        val hasName = cols.any { it.id == "NAME" }
        val primaryCls = config.primarySelectedClass
        val clsLabel = when {
            config.selectedClasses.size > 1 ->
                "নির্বাচিত শ্রেণি (${config.selectedClasses.joinToString(", ") { classNameBn(it, settings) }})"
            primaryCls != null -> "${classNameBn(primaryCls, settings)} শ্রেণি ($primaryCls)"
            else -> "ছবির উপরের ব্যানার অনুযায়ী শ্রেণি (${allowedClassIds.joinToString("/")})"
        }
        val termNum = if (config.term in 1..3) config.term else 1
        val subName = subjectTitleFor(config.subjectKey, config.customSubjectTitle).ifBlank { "ছবি অনুযায়ী" }
        val subKeyLabel = config.subjectKey?.takeIf { it != ALL_SUBJECTS_KEY } ?: "AUTO"

        val headers = mutableListOf<String>()
        if (!is3TMarks) headers.add("শ্রেণি")
        if (hasRoll) headers.add("রোল নম্বর")
        if (hasName) headers.add("শিক্ষার্থীর নাম")

        cols.forEach { col ->
            val monthNum = monthFromColId(col.id)
            when {
                col.id in setOf("ROLL", "NAME", "GRADE", "GP", "MERIT", "SIGN") -> {}
                monthNum != null -> {
                    val mName = MONTH_FULL_NAMES_BN.getOrNull(monthNum - 1) ?: col.pickerLabelBn
                    headers.add("$mName উপস্থিত")
                }
                col.id == MONTHLY_TOTAL_ID -> headers.add("মোট উপস্থিত")
                col.id == "TB" -> headers.add("পাঠ্যবই")
                col.id == "ACT" -> headers.add("কাজ")
                col.id == "LANG" -> headers.add("ভাষা")
                col.id == "CT" -> headers.add("অভীক্ষা")
                col.id == "CONT" -> headers.add("ধারাবাহিক")
                col.id == "WR" -> headers.add("লিখিত")
                col.id == "TOTAL" -> headers.add("মোট")
                col.id == "ATT" -> headers.add("${termNameBn(termNum)} - মোট উপস্থিতি")
                col.id == "TRAIT_ACT" -> headers.add("${termNameBn(termNum)} - সহপাঠক্রমিক")
                col.id == "TRAIT_DISC" -> headers.add("${termNameBn(termNum)} - শৃঙ্খলাবোধ")
                col.id == "TRAIT_COND" -> headers.add("${termNameBn(termNum)} - আচরণ")
                col.id == "REMARK" -> headers.add("${termNameBn(termNum)} - শিক্ষকের মন্তব্য")
                col.id == "T1_CONT" -> headers.add("১ম প্রান্তিক - ধারাবাহিক")
                col.id == "T1_WR" -> headers.add("১ম প্রান্তিক - সামষ্টিক")
                col.id == "T1_TOTAL" -> headers.add("১ম প্রান্তিক - মোট")
                col.id == "T2_CONT" -> headers.add("২য় প্রান্তিক - ধারাবাহিক")
                col.id == "T2_WR" -> headers.add("২য় প্রান্তিক - সামষ্টিক")
                col.id == "T2_TOTAL" -> headers.add("২য় প্রান্তিক - মোট")
                col.id == "T3_CONT" -> headers.add("৩য় প্রান্তিক - ধারাবাহিক")
                col.id == "T3_WR" -> headers.add("৩য় প্রান্তিক - সামষ্টিক")
                col.id == "T3_TOTAL" -> headers.add("৩য় প্রান্তিক - মোট")
                col.id == "T1_DAYS" -> headers.add("১ম প্রান্তিক - মোট কার্যদিবস")
                col.id == "T1_PRES" -> headers.add("১ম প্রান্তিক - মোট উপস্থিতি")
                col.id == "T1_ACT" -> headers.add("১ম প্রান্তিক - সহপাঠক্রমিক")
                col.id == "T1_DISC" -> headers.add("১ম প্রান্তিক - শৃঙ্খলাবোধ")
                col.id == "T1_COND" -> headers.add("১ম প্রান্তিক - আচরণ")
                col.id == "T2_DAYS" -> headers.add("২য় প্রান্তিক - মোট কার্যদিবস")
                col.id == "T2_PRES" -> headers.add("২য় প্রান্তিক - মোট উপস্থিতি")
                col.id == "T2_ACT" -> headers.add("২য় প্রান্তিক - সহপাঠক্রমিক")
                col.id == "T2_DISC" -> headers.add("২য় প্রান্তিক - শৃঙ্খলাবোধ")
                col.id == "T2_COND" -> headers.add("২য় প্রান্তিক - আচরণ")
                col.id == "T3_DAYS" -> headers.add("৩য় প্রান্তিক - মোট কার্যদিবস")
                col.id == "T3_PRES" -> headers.add("৩য় প্রান্তিক - মোট উপস্থিতি")
                col.id == "T3_ACT" -> headers.add("৩য় প্রান্তিক - সহপাঠক্রমিক")
                col.id == "T3_DISC" -> headers.add("৩য় প্রান্তিক - শৃঙ্খলাবোধ")
                col.id == "T3_COND" -> headers.add("৩য় প্রান্তিক - আচরণ")
                col.isCustom -> {
                    val colTitle = col.resolvedHeaderLabel()
                    val lbl = if (!col.groupBn.isNullOrBlank()) "${col.groupBn} - $colTitle" else colTitle
                    headers.add(lbl)
                }
            }
        }

        val effectiveSubLabel = when {
            isMonthlyAtt -> "মাসিক উপস্থিতি (MATT)"
            is3TTraits || hasAttSingle -> "উপস্থিতি ও গুণাবলি (ATT)"
            isCustomForm -> "${subName.ifBlank { "কাস্টম ফর্ম" }} (CUSTOM)"
            else -> "$subName ($subKeyLabel)"
        }
        val effectiveMetaSub = when {
            isMonthlyAtt -> if (config.subjectKey == null && config.customSubjectTitle.isNotBlank()) config.customSubjectTitle.trim() else "মাসিক উপস্থিতি"
            is3TTraits || hasAttSingle -> "উপস্থিতি ও গুণাবলি"
            else -> subName
        }
        val termDisplayLabel = when {
            config.hideTermInHeader -> "প্রযোজ্য নয়"
            is3TMarks || is3TTraits -> "৩ প্রান্তিক"
            else -> termNameBn(termNum)
        }

        return buildString {
            appendLine("আমি একটি প্রাথমিক বিদ্যালয়ের পূরণকৃত ফর্মের ছবি/PDF দিচ্ছি। ছবির সব সারির তথ্য হুবহু পড়ে কেবল একটি ```csv কোড ব্লকের ভেতরে CSV দিন।")
            appendLine("তথ্য: শ্রেণি: $clsLabel | বিষয়: $effectiveSubLabel | প্রান্তিক: $termDisplayLabel")
            appendLine("নিয়ম:")
            appendLine("১) প্রথম সারিতে মেটা-তথ্য হিসেবে লিখুন: শ্রেণি: ${primaryCls ?: "<ছবি থেকে>"}, বিষয়: $effectiveMetaSub, প্রান্তিক: $termDisplayLabel")
            if (isMonthlyAtt) {
                val activeMonths = activeMonthlyNumbers(cols)
                val wdLine = activeMonths.mapNotNull { m ->
                    val wd = fromBn(config.monthlyWorkingDays[m].orEmpty()).filter { it.isDigit() }
                    if (wd.isNotEmpty()) "${MONTH_SHORT_NAMES_BN[m - 1]}: $wd" else null
                }
                val sumWd = sumActiveMonthWorkingDays(cols, config.monthlyWorkingDays)
                if (wdLine.isNotEmpty()) {
                    appendLine("২) মাসিক কার্যদিবস: ${wdLine.joinToString(", ")}${sumWd?.let { " | মোট: $it দিন" }.orEmpty()}। 'মোট উপস্থিত' কলাম না থাকলে কেবল মাসগুলো দিন।")
                } else {
                    appendLine("২) ছবির উপরের কার্যদিবস থাকলে উল্লেখ করুন; আর মোট কলাম ফাঁকা বা অনুপস্থিত থাকলে অনুমান করবেন না।")
                }
            } else if (is3TTraits || hasAttSingle) {
                appendLine("২) ছবির উপরে 'মোট কার্যদিবস' লেখা থাকলে দ্বিতীয় সারিতে 'মোট কার্যদিবস — ১ম প্রান্তিক: <দিন> দিন ...' লিখুন। গুণাবলির (সক্রিয়তা/সহপাঠ, শৃঙ্খলা, আচরণ) ঘরে কেবল ক (উত্তম), খ (সন্তোষজনক) বা গ (উন্নতি প্রয়োজন) দিন।")
            }
            if (!hasRoll || !hasName) {
                appendLine("• দ্রষ্টব্য: এই শিটে ${if (!hasRoll) "রোল কলাম নেই" else ""}${if (!hasRoll && !hasName) " ও " else ""}${if (!hasName) "নাম কলাম নেই" else ""} — টেবিলের ক্রম অনুযায়ী সারি দিন।")
            }
            appendLine("৩) এরপর টেবিলের হেডার হুবহু এই কলামে রাখুন:")
            appendLine(headers.joinToString(","))
            appendLine("৪) সব সংখ্যা ইংরেজি অঙ্কে (0-9) দিন; ফাঁকা ঘর ফাঁকা রাখুন এবং গ্রেড/জিপি/স্বাক্ষর কলাম বাদ দিন।")
            if (config.includeQrCode || config.includeBarcode) {
                appendLine("৫) ছবির উপরে বাম/ডান কোণায় থাকা QR কোড বা নিচের বারকোডে কলাম-ক্রম ও ফর্মের মেটাডেটা দেওয়া আছে — প্রয়োজনে সেটিও মিলিয়ে নিন।")
                append("৬) কেবল ```csv ... ``` ব্লকের ভেতর আউটপুট দিন, বাড়তি ব্যাখ্যা নয়।")
            } else {
                append("৫) কেবল ```csv ... ``` ব্লকের ভেতর আউটপুট দিন, বাড়তি ব্যাখ্যা নয়।")
            }
        }.trim()
    }
}

data class BlankSheetConfig(
    val selectedClass: Int? = null, // null = সব শ্রেণি
    val selectedClasses: List<Int> = emptyList(), // non-empty overrides selectedClass with multi-class list
    val subjectKey: String? = "BAN", // BlankSheetCatalog.ALL_SUBJECTS_KEY = সব বিষয়
    val customSubjectTitle: String = "",
    val term: Int = 1, // 1..3, 0 = বার্ষিক, -1 = কাস্টম/ফাঁকা
    val customTermTitle: String = "",
    val columns: List<BlankSheetColumn> = BlankSheetCatalog.DEFAULT_COLUMNS,
    val rowsPerPage: Int = 20,
    val orientation: BlankSheetOrientation = BlankSheetOrientation.PORTRAIT,
    val numeralStyle: BlankNumeralStyle = BlankNumeralStyle.ENGLISH,
    val autoFillRollAndName: Boolean = true,
    val showSubjectMaxInHeader: Boolean = true,
    val extraBlankRowsPerClass: Int = 0,
    val fillRemainingPageRows: Boolean = false,
    val showSharedWorkingDaysHeader: Boolean = true,
    val workingDaysByTerm: Map<Int, String> = emptyMap(),
    val includeQrCode: Boolean = true,
    val includeBarcode: Boolean = true,
    val bottomCodeStyle: BlankBottomCodeStyle = BlankBottomCodeStyle.THIN_QR,
    val rowFitMode: BlankSheetRowFitMode = BlankSheetRowFitMode.FIXED_ROWS,
    val autoFitPageCount: Int = 2,
    val autoFitPagesByClass: Map<Int, Int> = emptyMap(),
    val hideTermInHeader: Boolean = false,
    val monthlyWorkingDays: Map<Int, String> = emptyMap()
) {
    val primarySelectedClass: Int?
        get() = when {
            selectedClasses.size == 1 -> selectedClasses.first()
            selectedClasses.size > 1 -> null
            else -> selectedClass
        }

    fun effectiveAutoFitPagesFor(cls: Int): Int =
        (autoFitPagesByClass[cls] ?: autoFitPageCount).coerceIn(1, 20)

    fun autoFitSummaryBn(activeClasses: List<Int> = emptyList()): String {
        val singleCls = primarySelectedClass
        if (singleCls != null) {
            return "${bn(effectiveAutoFitPagesFor(singleCls).toString())} পেজ ফিট"
        }
        val counts = if (activeClasses.isNotEmpty()) {
            activeClasses.map { effectiveAutoFitPagesFor(it) }
        } else {
            (listOf(autoFitPageCount.coerceIn(1, 20)) + autoFitPagesByClass.values.map { it.coerceIn(1, 20) })
        }.distinct().sorted()
        return if (counts.size > 1) {
            "${bn(counts.first().toString())}–${bn(counts.last().toString())} পেজ ফিট"
        } else {
            "${bn((counts.firstOrNull() ?: autoFitPageCount.coerceIn(1, 20)).toString())} পেজ ফিট"
        }
    }

    fun resolvedClasses(allowedClassIds: List<Int>): List<Int> = when {
        selectedClasses.isNotEmpty() -> {
            val valid = allowedClassIds.filter { it in selectedClasses }
            valid.ifEmpty { selectedClasses.distinct() }
        }
        selectedClass != null -> listOf(selectedClass)
        else -> emptyList()
    }
}

data class SavedBlankSheetPreset(
    val id: String,
    val nameBn: String,
    val config: BlankSheetConfig,
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class BlankSheetRow(
    val rollText: String,
    val nameText: String,
    val isStudentRow: Boolean = false
)

data class BlankSheetPageSpec(
    val cls: Int,
    val term: Int = 1,
    val classTitleBn: String,
    val subjectTitleBn: String,
    val termTitleBn: String,
    val classPageIndex: Int,
    val classTotalPages: Int,
    val globalPageNumber: Int,
    val totalPages: Int,
    val totalStudentsInClass: Int,
    val rowsPerPageCapacity: Int,
    val rows: List<BlankSheetRow>,
    val columns: List<BlankSheetColumn>,
    val showSubjectMaxInHeader: Boolean,
    val subjectKey: String?,
    val numeralStyle: BlankNumeralStyle = BlankNumeralStyle.ENGLISH,
    val studentCountOnPage: Int = rows.count { it.isStudentRow },
    val isClassLevelForm: Boolean = false,
    val sharedWorkingDaysTerms: List<Int> = emptyList(),
    val workingDaysByTerm: Map<Int, String> = emptyMap(),
    val sheetRefCode: String = "",
    val templateId: String = "",
    val thinQrPayload: String = "",
    val qrPayload: String = "",
    val bottomThinQrPayload: String = "",
    val bottomCodeStyle: BlankBottomCodeStyle = BlankBottomCodeStyle.THIN_QR,
    val barcodeText: String = "",
    val hideTermInHeader: Boolean = false,
    val monthlyWorkingDays: Map<Int, String> = emptyMap(),
    val showMonthlyWorkingDaysStrip: Boolean = false
) {
    val showSharedWorkingDaysStrip: Boolean
        get() = sharedWorkingDaysTerms.isNotEmpty() || showMonthlyWorkingDaysStrip
}

object BlankSheetPlanner {

    fun buildPages(
        students: List<Student>,
        settings: Settings,
        config: BlankSheetConfig,
        allowedClassIds: List<Int>
    ): List<BlankSheetPageSpec> {
        val safeCols = config.columns.ifEmpty { BlankSheetCatalog.DEFAULT_COLUMNS }
        val fixedPerPage = config.rowsPerPage.coerceIn(5, 50)
        val autoTargetPages = config.autoFitPageCount.coerceIn(1, 20)
        val extraBlank = config.extraBlankRowsPerClass.coerceIn(0, 20)
        val isThreeTermMarks = BlankSheetCatalog.isThreeTermMarksActive(safeCols)
        val isThreeTermTraits = BlankSheetCatalog.isThreeTermAttendanceTraitsActive(safeCols)
        val isMonthlyAttendance = BlankSheetCatalog.isMonthlyAttendanceActive(safeCols)
        val isSingleTermTraits = BlankSheetCatalog.isSingleTermAttendanceTraitsActive(safeCols)
        val isCustomFormOnly = BlankSheetCatalog.isCustomOnlyForm(safeCols)
        val isClassLevelTraitsOnly = (isThreeTermTraits || isSingleTermTraits) && !isThreeTermMarks && safeCols.none { it.compKey != null }
        val isClassLevelMonthlyOnly = isMonthlyAttendance && !isThreeTermMarks && safeCols.none { it.compKey != null }
        val hasPerRowDaysCol = safeCols.any { it.id in setOf("T1_DAYS", "T2_DAYS", "T3_DAYS") }
        val hasSingleAttCol = safeCols.any { it.id == "ATT" } || BlankSheetCatalog.hasSingleTermTraitColumns(safeCols)
        val sharedWorkingDaysTerms = if (config.showSharedWorkingDaysHeader && !isMonthlyAttendance) {
            when {
                isThreeTermTraits && !hasPerRowDaysCol -> listOf(1, 2, 3)
                !isThreeTermTraits && hasSingleAttCol && config.term in 1..3 -> listOf(config.term)
                else -> emptyList()
            }
        } else {
            emptyList()
        }
        val activeMonthNums = BlankSheetCatalog.activeMonthlyNumbers(safeCols)
        val cleanMonthlyWd = config.monthlyWorkingDays
            .filterKeys { it in activeMonthNums }
            .mapValues { (_, v) -> fromBn(v).filter { it.isDigit() } }
            .filterValues { it.isNotEmpty() }
        val showMonthlyStrip = config.showSharedWorkingDaysHeader && isMonthlyAttendance && cleanMonthlyWd.isNotEmpty()

        val termTitle = when {
            isThreeTermMarks || isThreeTermTraits -> "৩ প্রান্তিক"
            config.hideTermInHeader -> ""
            else -> BlankSheetCatalog.termLabelFor(config.term, config.customTermTitle)
        }
        val isAllSubjects = config.subjectKey == BlankSheetCatalog.ALL_SUBJECTS_KEY &&
            !isClassLevelTraitsOnly && !isClassLevelMonthlyOnly && !isCustomFormOnly

        val effectiveAllowed = sortClassIds(allowedClassIds, settings)
        val isAllClassesMode = config.selectedClasses.isEmpty() && config.selectedClass == null
        val targetClasses = when {
            config.selectedClasses.isNotEmpty() -> {
                val filtered = effectiveAllowed.filter { it in config.selectedClasses }
                filtered.ifEmpty { sortClassIds(config.selectedClasses, settings) }
            }
            config.selectedClass != null -> listOf(config.selectedClass)
            else -> {
                val classesWithStudents = sortClassIds(
                    students.map { it.cls }.filter { effectiveAllowed.isEmpty() || it in effectiveAllowed },
                    settings
                )
                if (classesWithStudents.isNotEmpty()) classesWithStudents
                else effectiveAllowed.ifEmpty { activeClassIds(settings) }
            }
        }

        val sortedByClass = students.groupBy { it.cls }.mapValues { (_, list) ->
            list.sortedBy { it.roll }
        }

        data class RawSheetPage(
            val cls: Int,
            val subjectKey: String?,
            val subjectTitleBn: String,
            val totalStudentsInClass: Int,
            val classPageIndex: Int,
            val classTotalPages: Int,
            val rowsPerPageCapacity: Int,
            val rows: List<BlankSheetRow>
        )

        val rawPages = mutableListOf<RawSheetPage>()

        targetClasses.forEach { cls ->
            val clsStudents = sortedByClass[cls].orEmpty()
            // When exporting All Classes, skip completely empty classes unless no class has any students
            if (isAllClassesMode && clsStudents.isEmpty() && students.any { effectiveAllowed.isEmpty() || it.cls in effectiveAllowed }) {
                return@forEach
            }

            val mappedRows = clsStudents.map { s ->
                if (config.autoFillRollAndName) {
                    BlankSheetRow(
                        rollText = BlankSheetCatalog.formatInt(s.roll, config.numeralStyle, padTwo = true),
                        nameText = s.name,
                        isStudentRow = true
                    )
                } else {
                    BlankSheetRow(rollText = "", nameText = "", isStudentRow = true)
                }
            }.toMutableList()

            repeat(extraBlank) {
                mappedRows.add(BlankSheetRow(rollText = "", nameText = "", isStudentRow = false))
            }

            val classPerPage: Int
            val chunks: List<List<BlankSheetRow>>
            if (config.rowFitMode == BlankSheetRowFitMode.AUTO_FIT_PAGES) {
                val classTargetPages = config.effectiveAutoFitPagesFor(cls)
                if (mappedRows.isEmpty()) {
                    repeat(fixedPerPage * classTargetPages) {
                        mappedRows.add(BlankSheetRow(rollText = "", nameText = "", isStudentRow = false))
                    }
                }
                val (balancedCap, balancedChunks) = partitionBalancedPages(
                    rows = mappedRows,
                    targetPages = classTargetPages,
                    fillRemaining = config.fillRemainingPageRows
                )
                classPerPage = balancedCap
                chunks = balancedChunks
            } else {
                classPerPage = fixedPerPage
                if (mappedRows.isEmpty()) {
                    repeat(fixedPerPage) {
                        mappedRows.add(BlankSheetRow(rollText = "", nameText = "", isStudentRow = false))
                    }
                } else if (config.fillRemainingPageRows) {
                    val remainder = mappedRows.size % fixedPerPage
                    if (remainder != 0) {
                        repeat(fixedPerPage - remainder) {
                            mappedRows.add(BlankSheetRow(rollText = "", nameText = "", isStudentRow = false))
                        }
                    }
                }
                chunks = mappedRows.chunked(fixedPerPage)
            }

            val subjectPairs: List<Pair<String?, String>> = when {
                isClassLevelTraitsOnly -> listOf(null to "উপস্থিতি ও গুণাবলি")
                isClassLevelMonthlyOnly -> {
                    val customMonthly = if (config.subjectKey == null && config.customSubjectTitle.isNotBlank()) {
                        config.customSubjectTitle.trim()
                    } else {
                        "মাসিক উপস্থিতি"
                    }
                    listOf(null to customMonthly)
                }
                isAllSubjects -> subjectsFor(cls, "ইসলাম").map { sub ->
                    sub.key to BlankSheetCatalog.shortSubjectTitleForSub(sub)
                }
                else -> listOf(config.subjectKey to BlankSheetCatalog.subjectTitleFor(config.subjectKey, config.customSubjectTitle))
            }

            subjectPairs.forEach { (subKey, subTitle) ->
                chunks.forEachIndexed { idx, chunk ->
                    rawPages.add(
                        RawSheetPage(
                            cls = cls,
                            subjectKey = subKey,
                            subjectTitleBn = subTitle,
                            totalStudentsInClass = clsStudents.countNamed(),
                            classPageIndex = idx + 1,
                            classTotalPages = chunks.size,
                            rowsPerPageCapacity = classPerPage,
                            rows = chunk
                        )
                    )
                }
            }
        }

        val totalPages = rawPages.size
        val effectiveWorkingDaysByTerm = if (isMonthlyAttendance && cleanMonthlyWd.isNotEmpty()) {
            val sumWd = BlankSheetCatalog.sumActiveMonthWorkingDays(safeCols, cleanMonthlyWd)
            if (sumWd != null && config.term in 1..3) {
                config.workingDaysByTerm + (config.term to sumWd.toString())
            } else {
                config.workingDaysByTerm
            }
        } else {
            config.workingDaysByTerm
        }

        return rawPages.mapIndexed { idx, raw ->
            val clsShort = classShortBn(raw.cls, settings)
            val baseSpec = BlankSheetPageSpec(
                cls = raw.cls,
                term = config.term,
                classTitleBn = clsShort,
                subjectTitleBn = raw.subjectTitleBn,
                termTitleBn = termTitle,
                classPageIndex = raw.classPageIndex,
                classTotalPages = raw.classTotalPages,
                globalPageNumber = idx + 1,
                totalPages = totalPages,
                totalStudentsInClass = raw.totalStudentsInClass,
                rowsPerPageCapacity = raw.rowsPerPageCapacity,
                rows = raw.rows,
                columns = safeCols,
                showSubjectMaxInHeader = if (isClassLevelTraitsOnly || isClassLevelMonthlyOnly) false else config.showSubjectMaxInHeader,
                subjectKey = raw.subjectKey,
                numeralStyle = config.numeralStyle,
                studentCountOnPage = raw.rows.count { it.isStudentRow },
                isClassLevelForm = isClassLevelTraitsOnly || isClassLevelMonthlyOnly,
                sharedWorkingDaysTerms = sharedWorkingDaysTerms,
                workingDaysByTerm = effectiveWorkingDaysByTerm,
                sheetRefCode = BlankSheetCatalog.buildSheetRefCode(
                    cls = raw.cls,
                    subjectKey = raw.subjectKey,
                    term = config.term,
                    columns = safeCols,
                    hideTermInHeader = config.hideTermInHeader && !isThreeTermMarks && !isThreeTermTraits
                ),
                hideTermInHeader = config.hideTermInHeader && !isThreeTermMarks && !isThreeTermTraits,
                monthlyWorkingDays = cleanMonthlyWd,
                showMonthlyWorkingDaysStrip = showMonthlyStrip
            )
            val meta = SheetQrCodec.fromPageConfig(baseSpec, config.term)
            val thinPayload = SheetQrCodec.encodeThinTemplateQr(meta.templateId)
            baseSpec.copy(
                templateId = meta.templateId,
                thinQrPayload = if (config.includeQrCode) thinPayload else "",
                qrPayload = if (config.includeQrCode) SheetQrCodec.encodePayload(meta) else "",
                bottomThinQrPayload = if (config.includeBarcode && config.bottomCodeStyle == BlankBottomCodeStyle.THIN_QR) thinPayload else "",
                bottomCodeStyle = config.bottomCodeStyle,
                barcodeText = if (config.includeBarcode) {
                    SheetQrCodec.encodeBarcodeText(
                        cls = raw.cls,
                        subjectKey = raw.subjectKey,
                        term = config.term,
                        columns = safeCols,
                        templateId = meta.templateId,
                        hideTermInHeader = baseSpec.hideTermInHeader
                    )
                } else ""
            )
        }
    }

    /**
     * মোট সারিকে নির্ধারিত ১..২০টি পেজের মধ্যে সমানভাবে ভাগ করে।
     * যেমন ৩৭টি সারি ২ পেজে দিলে ১৯ + ১৮, ৩ পেজে দিলে ১৩ + ১২ + ১২ হয়।
     */
    fun partitionBalancedPages(
        rows: List<BlankSheetRow>,
        targetPages: Int,
        fillRemaining: Boolean = false
    ): Pair<Int, List<List<BlankSheetRow>>> {
        val safeTarget = targetPages.coerceIn(1, 20)
        if (rows.isEmpty()) return 5 to emptyList()
        val effectivePages = minOf(safeTarget, rows.size).coerceAtLeast(1)
        val baseSize = rows.size / effectivePages
        val remainder = rows.size % effectivePages
        val maxPageSize = (baseSize + if (remainder > 0) 1 else 0).coerceIn(5, 80)

        val pages = mutableListOf<List<BlankSheetRow>>()
        var cursor = 0
        for (p in 0 until effectivePages) {
            val count = baseSize + if (p < remainder) 1 else 0
            val slice = rows.subList(cursor, cursor + count).toMutableList()
            cursor += count
            if (fillRemaining) {
                while (slice.size < maxPageSize) {
                    slice.add(BlankSheetRow(rollText = "", nameText = "", isStudentRow = false))
                }
            }
            pages.add(slice)
        }
        return maxPageSize to pages
    }

    /**
     * প্রতিটি শ্রেণির শিক্ষার্থী সংখ্যার ওপর ভিত্তি করে আরামদায়ক পেজ সংখ্যা (১..২০) নির্ধারণ করে:
     * খাড়া A4-এ সর্বোচ্চ ~৩০ সারি/পেজ এবং আড়াআড়ি A4-এ ~২০ সারি/পেজ ধরে সমানভাবে ভাগ করে।
     */
    fun suggestAutoFitPagesByClass(
        students: List<Student>,
        config: BlankSheetConfig,
        activeClasses: List<Int>
    ): Pair<Int, Map<Int, Int>> {
        if (activeClasses.isEmpty()) return config.autoFitPageCount.coerceIn(1, 20) to emptyMap()
        val comfortablePerPage = if (config.orientation == BlankSheetOrientation.LANDSCAPE) 20 else 30
        val extraBlank = config.extraBlankRowsPerClass.coerceIn(0, 20)
        val perClass = activeClasses.associateWith { cls ->
            val totalRows = students.count { it.cls == cls } + extraBlank
            if (totalRows <= 0) {
                1
            } else {
                ((totalRows + comfortablePerPage - 1) / comfortablePerPage).coerceIn(1, 20)
            }
        }
        val modeCount = perClass.values
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedWith(compareByDescending<Map.Entry<Int, Int>> { it.value }.thenBy { it.key })
            .firstOrNull()
            ?.key
            ?: config.autoFitPageCount.coerceIn(1, 20)
        val overrides = perClass.filterValues { it != modeCount }
        return modeCount to overrides
    }
}
