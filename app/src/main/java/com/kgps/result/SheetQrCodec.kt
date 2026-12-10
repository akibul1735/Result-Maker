package com.kgps.result

import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.oned.Code128Writer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.kgps.result.ai.ClassSheetImportScope
import com.kgps.result.ai.ClassSheetKind
import java.security.MessageDigest

/**
 * ফাঁকা শীটে এম্বেড করা QR কোড ও বারকোডের মেটাডেটা এবং কাঠামো।
 * এটি পিওর-কটলিন (android.* বা org.json.* ছাড়া) যাতে অ্যান্ড্রয়েড এবং JVM ইউনিট টেস্ট উভয় স্থানেই নির্বিঘ্নে চলে।
 */
data class BlankSheetQrMeta(
    val version: Int = 2,
    val templateId: String = "",
    val cls: Int,
    val subjectKey: String?,
    val term: Int,
    val sheetKind: ClassSheetKind,
    val importScope: ClassSheetImportScope = ClassSheetImportScope.AUTO,
    val columnIds: List<String>,
    val customColumnTitles: List<String> = emptyList(),
    val numeralStyle: BlankNumeralStyle = BlankNumeralStyle.BENGALI,
    val showSubjectMaxInHeader: Boolean = true,
    val workingDaysByTerm: Map<Int, String> = emptyMap(),
    val pageIndex: Int = 1,
    val totalPages: Int = 1,
    val refCode: String = "",
    val hideTermInHeader: Boolean = false,
    val monthlyWorkingDays: Map<Int, String> = emptyMap()
)

data class DecodedSheetChannel(
    val templateId: String? = null,
    val meta: BlankSheetQrMeta? = null
)

object SheetQrCodec {

    private const val BASE32_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private const val QR_ALPHA_44 = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ\$%*+-./:"
    private const val CUSTOM_TITLES_PACKED_PREFIX = "\$4:"
    private val customIdPrefixRegex = Regex("^CUS:(\\d+)$")
    private val customRangeTokenRegex = Regex("^\\*(\\d+)-(\\d+)$")
    private val thinQrRegex = Regex("^KT1:([A-Z0-9]{6,24})$", RegexOption.IGNORE_CASE)
    private val barcodeRegex = Regex(
        "^(?:REF\\s*:\\s*)?C(\\d{1,2})-([A-Z0-9_]+)-([A-Z0-9]+)(?:-([A-Z0-9]+))?(?:-([A-Z0-9]{6,24}))?$",
        RegexOption.IGNORE_CASE
    )
    private val refInlineRegex = Regex(
        "REF\\s*:\\s*C(\\d{1,2})-([A-Z0-9_]+)-([A-Z0-9]+)(?:-([A-Z0-9]+))?",
        RegexOption.IGNORE_CASE
    )

    // ১–২ অক্ষরের QR Alphanumeric কলাম কোড (JSON-এর তুলনায় ~৭০% ছোট এবং পাতলা QR তৈরি করে)
    private val colToShort = mapOf(
        "ROLL" to "R",
        "NAME" to "N",
        "TB" to "B",
        "ACT" to "A",
        "LANG" to "L",
        "CT" to "C",
        "CONT" to "K",
        "WR" to "W",
        "TOTAL" to "T",
        "T1_CONT" to "1K",
        "T1_WR" to "1W",
        "T1_TOTAL" to "1T",
        "T2_CONT" to "2K",
        "T2_WR" to "2W",
        "T2_TOTAL" to "2T",
        "T3_CONT" to "3K",
        "T3_WR" to "3W",
        "T3_TOTAL" to "3T",
        "T1_DAYS" to "1D",
        "T1_PRES" to "1P",
        "T1_ACT" to "1A",
        "T1_DISC" to "1S",
        "T1_COND" to "1O",
        "T2_DAYS" to "2D",
        "T2_PRES" to "2P",
        "T2_ACT" to "2A",
        "T2_DISC" to "2S",
        "T2_COND" to "2O",
        "T3_DAYS" to "3D",
        "T3_PRES" to "3P",
        "T3_ACT" to "3A",
        "T3_DISC" to "3S",
        "T3_COND" to "3O",
        "GRADE" to "G",
        "GP" to "P",
        "MERIT" to "M",
        "ATT" to "U",
        "TRAIT_ACT" to "TA",
        "TRAIT_DISC" to "TD",
        "TRAIT_COND" to "TC",
        "M_ATT_01" to "M1",
        "M_ATT_02" to "M2",
        "M_ATT_03" to "M3",
        "M_ATT_04" to "M4",
        "M_ATT_05" to "M5",
        "M_ATT_06" to "M6",
        "M_ATT_07" to "M7",
        "M_ATT_08" to "M8",
        "M_ATT_09" to "M9",
        "M_ATT_10" to "MA",
        "M_ATT_11" to "MB",
        "M_ATT_12" to "MC",
        "M_ATT_TOTAL" to "MT",
        "REMARK" to "E",
        "SIGN" to "Z"
    )
    private val shortToCol = colToShort.entries.associate { (k, v) -> v to k }

    private val presetShortcuts: List<Pair<String, List<String>>> = listOf(
        "\$F" to BlankSheetPreset.FULL_MARKS.columnIds,
        "\$C" to BlankSheetPreset.COMPACT_MARKS.columnIds,
        "\$T" to BlankSheetPreset.ROLL_NAME_TOTAL.columnIds,
        "\$A" to BlankSheetPreset.ATTENDANCE_SIGN.columnIds,
        "\$G" to BlankSheetPreset.SINGLE_TERM_ATTENDANCE_TRAITS.columnIds,
        "\$3" to BlankSheetPreset.THREE_TERM_MARKS.columnIds,
        "\$4" to BlankSheetCatalog.threeTermMarksColumns(includeTotal = true).map { it.id },
        "\$R" to BlankSheetPreset.THREE_TERM_ATTENDANCE_TRAITS.columnIds,
        "\$M" to BlankSheetPreset.MONTHLY_ATTENDANCE.columnIds,
        "\$U" to listOf("ROLL", "NAME", "CUS:0", "CUS:1")
    )
    private val presetCodeToCols = presetShortcuts.toMap()

    fun inferSheetKindAndScope(
        columns: List<BlankSheetColumn>
    ): Pair<ClassSheetKind, ClassSheetImportScope> {
        val is3TMarks = BlankSheetCatalog.isThreeTermMarksActive(columns)
        val is3TTraits = BlankSheetCatalog.isThreeTermAttendanceTraitsActive(columns)
        val isMonthlyAtt = BlankSheetCatalog.isMonthlyAttendanceActive(columns)
        val hasMarks = columns.any { it.compKey != null }
        val isCustomForm = BlankSheetCatalog.isCustomOnlyForm(columns)
        val hasSingleTraits = BlankSheetCatalog.hasSingleTermTraitColumns(columns) && !is3TTraits && !hasMarks
        val hasAttSingle = (columns.any { it.id == "ATT" } || hasSingleTraits) && !is3TTraits && !isMonthlyAtt && !hasMarks

        if (isMonthlyAtt && !is3TMarks && !hasMarks) {
            return ClassSheetKind.MONTHLY_ATTENDANCE to ClassSheetImportScope.BOTH
        }
        if (is3TTraits && !is3TMarks && !hasMarks) {
            return ClassSheetKind.ATTENDANCE_TRAITS to ClassSheetImportScope.BOTH
        }
        if (hasAttSingle) {
            return ClassSheetKind.ATTENDANCE_TRAITS to ClassSheetImportScope.BOTH
        }
        if (is3TMarks) {
            return ClassSheetKind.THREE_TERM_MARKS to ClassSheetImportScope.BOTH
        }
        if (isCustomForm) {
            return ClassSheetKind.CUSTOM_FORM to ClassSheetImportScope.BOTH
        }

        val hasCont = columns.any { it.compKey in setOf("TB", "ACT", "LANG", "CT", "CONT") }
        val hasWr = columns.any { it.compKey == "WR" }
        val hasTotal = columns.any { it.compKey == "TOTAL" }

        val scope = when {
            hasCont && !hasWr && !hasTotal -> ClassSheetImportScope.CONT_ONLY
            hasWr && !hasCont && !hasTotal -> ClassSheetImportScope.WR_ONLY
            else -> ClassSheetImportScope.BOTH
        }
        return ClassSheetKind.SINGLE_TERM_MARKS to scope
    }

    /**
     * একই শীট-কাঠামোর জন্য সব সময় একই Deterministic ১০-অক্ষরের [A-Z0-9] Template ID তৈরি করে
     * (যাতে অপ্রয়োজনীয় ডুপ্লিকেট Firestore ডকুমেন্ট তৈরি না হয়)।
     */
    fun computeTemplateId(meta: BlankSheetQrMeta): String {
        val canonical = buildString {
            append(meta.cls).append('|')
            append(meta.subjectKey.orEmpty().uppercase()).append('|')
            append(meta.term).append('|')
            append(meta.sheetKind.name).append('|')
            append(meta.importScope.name).append('|')
            append(meta.numeralStyle.name).append('|')
            append(if (meta.showSubjectMaxInHeader) '1' else '0').append('|')
            append(meta.columnIds.joinToString(",")).append('|')
            append(meta.customColumnTitles.joinToString(",")).append('|')
            meta.workingDaysByTerm.toSortedMap().entries.forEach { (k, v) ->
                append(k).append(':').append(v).append(';')
            }
            if (meta.hideTermInHeader) append("|HT")
            meta.monthlyWorkingDays.toSortedMap().entries.forEach { (m, v) ->
                append('M').append(m).append(':').append(v).append(';')
            }
        }
        val digest = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8))
        return buildString(10) {
            var acc = 0
            var bits = 0
            for (b in digest) {
                acc = (acc shl 8) or (b.toInt() and 0xFF)
                bits += 8
                while (bits >= 5 && length < 10) {
                    bits -= 5
                    append(BASE32_ALPHABET[(acc ushr bits) and 0x1F])
                }
                if (length >= 10) break
            }
        }
    }

    fun fromPageConfig(
        page: BlankSheetPageSpec,
        term: Int
    ): BlankSheetQrMeta {
        val (kind, scope) = inferSheetKindAndScope(page.columns)
        val customTitles = mutableListOf<String>()
        val encodedColIds = page.columns.map { col ->
            if (col.isCustom || col.id.startsWith("CUSTOM_")) {
                val idx = customTitles.size
                val colTitle = col.resolvedHeaderLabel().trim()
                val fullTitle = if (!col.groupBn.isNullOrBlank()) {
                    "${col.groupBn.trim()}-$colTitle"
                } else {
                    colTitle
                }
                customTitles.add(fullTitle.take(28))
                "CUS:$idx"
            } else {
                col.id
            }
        }
        val cleanSub = page.subjectKey?.takeIf {
            it.isNotBlank() && it != BlankSheetCatalog.ALL_SUBJECTS_KEY
        }
        val cleanWd = page.workingDaysByTerm
            .mapValues { (_, v) -> fromBn(v).filter { it.isDigit() } }
            .filterValues { it.isNotEmpty() }
        val cleanMonthWd = page.monthlyWorkingDays
            .filterKeys { it in 1..12 }
            .mapValues { (_, v) -> fromBn(v).filter { it.isDigit() } }
            .filterValues { it.isNotEmpty() }

        val draft = BlankSheetQrMeta(
            version = 2,
            cls = page.cls,
            subjectKey = cleanSub,
            term = term,
            sheetKind = kind,
            importScope = scope,
            columnIds = encodedColIds,
            customColumnTitles = customTitles,
            numeralStyle = page.numeralStyle,
            showSubjectMaxInHeader = page.showSubjectMaxInHeader,
            workingDaysByTerm = cleanWd,
            pageIndex = page.classPageIndex,
            totalPages = page.classTotalPages,
            refCode = page.sheetRefCode,
            hideTermInHeader = page.hideTermInHeader,
            monthlyWorkingDays = cleanMonthWd
        )
        val tid = page.templateId.takeIf { it.isNotBlank() } ?: computeTemplateId(draft)
        return draft.copy(templateId = tid)
    }

    /**
     * সর্ব-বামের অতি পাতলা (Version 1, 21×21 মডিউল) Firestore/Cache মেটাডেটা QR পেলোড।
     */
    fun encodeThinTemplateQr(templateId: String): String {
        val clean = templateId.trim().uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }
        return if (clean.length >= 6) "KT1:$clean" else ""
    }

    fun decodeTemplateId(rawText: String): String? {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return null
        thinQrRegex.matchEntire(trimmed)?.let { return it.groupValues[1].uppercase() }
        barcodeRegex.matchEntire(trimmed)?.let { m ->
            val tid = m.groupValues.getOrNull(5)?.trim().orEmpty()
            if (tid.length >= 6) return tid.uppercase()
        }
        if (trimmed.startsWith("K2/")) {
            decodeCompactK2(trimmed)?.templateId?.takeIf { it.length >= 6 }?.let { return it }
        }
        return null
    }

    /**
     * সর্ব-ডানের পাতলা অফলাইন QR পেলোড (K2/... আলফানিউমেরিক ফরম্যাট)।
     */
    fun encodePayload(meta: BlankSheetQrMeta): String {
        val kindCode = when (meta.sheetKind) {
            ClassSheetKind.SINGLE_TERM_MARKS -> "1M"
            ClassSheetKind.THREE_TERM_MARKS -> "3M"
            ClassSheetKind.ATTENDANCE_TRAITS -> "AT"
            ClassSheetKind.MONTHLY_ATTENDANCE -> "MA"
            ClassSheetKind.CUSTOM_FORM -> "CF"
        }
        val scopeCode = when (meta.importScope) {
            ClassSheetImportScope.AUTO -> "A"
            ClassSheetImportScope.BOTH -> "B"
            ClassSheetImportScope.CONT_ONLY -> "C"
            ClassSheetImportScope.WR_ONLY -> "W"
        }
        val numCode = if (meta.numeralStyle == BlankNumeralStyle.ENGLISH) "E" else "B"
        val mxCode = if (meta.showSubjectMaxInHeader) "1" else "0"
        val subCode = meta.subjectKey
            ?.trim()
            ?.uppercase()
            ?.takeIf { it.isNotBlank() && it != BlankSheetCatalog.ALL_SUBJECTS_KEY }
            ?: "."
        val pageCode = if (meta.pageIndex == 1 && meta.totalPages == 1) "." else "${meta.pageIndex}:${meta.totalPages}"

        val colsCode = presetShortcuts.firstOrNull { (_, presetIds) -> presetIds == meta.columnIds }?.first
            ?: encodeColumnIdList(meta.columnIds)

        val wdTokens = buildList {
            meta.workingDaysByTerm.toSortedMap().entries.forEach { (t, d) ->
                val digits = fromBn(d).filter(Char::isDigit)
                if (digits.isNotEmpty()) add("$t:$digits")
            }
            meta.monthlyWorkingDays.toSortedMap().entries.forEach { (m, d) ->
                val digits = fromBn(d).filter(Char::isDigit)
                if (m in 1..12 && digits.isNotEmpty()) add("M$m:$digits")
            }
            if (meta.hideTermInHeader) add("H")
        }
        val wdCode = if (wdTokens.isEmpty()) "." else wdTokens.joinToString("+")

        val base = listOf(
            "K2",
            meta.cls.toString(),
            subCode,
            meta.term.toString(),
            kindCode,
            scopeCode,
            numCode,
            mxCode,
            pageCode,
            colsCode,
            wdCode
        ).joinToString("/")

        return if (meta.customColumnTitles.isNotEmpty()) {
            val packed = encodeCustomTitlesAlpha(meta.customColumnTitles)
            "$base/$packed"
        } else {
            base
        }
    }

    private fun encodeColumnIdList(columnIds: List<String>): String {
        val tokens = mutableListOf<String>()
        var i = 0
        while (i < columnIds.size) {
            val id = columnIds[i]
            val m = customIdPrefixRegex.matchEntire(id)
            if (m != null) {
                val startIdx = m.groupValues[1].toInt()
                var endIdx = startIdx
                var j = i + 1
                while (j < columnIds.size) {
                    val nextM = customIdPrefixRegex.matchEntire(columnIds[j])
                    val nextIdx = nextM?.groupValues?.get(1)?.toIntOrNull()
                    if (nextIdx == endIdx + 1) {
                        endIdx = nextIdx
                        j++
                    } else {
                        break
                    }
                }
                if (endIdx - startIdx >= 2) {
                    tokens.add("*$startIdx-$endIdx")
                } else {
                    for (k in startIdx..endIdx) tokens.add("*$k")
                }
                i = j
            } else {
                tokens.add(colToShort[id] ?: id.replace('/', '.'))
                i++
            }
        }
        return tokens.joinToString("+")
    }

    /**
     * বাংলা কাস্টম কলাম শিরোনামকে Pure QR-Alphanumeric (Base44 + ৮-বিট বাংলা প্যাকিং) স্ট্রিংয়ে রূপান্তর করে।
     * এতে ZXing UTF-8 Byte মোডের (২৪ বিট/অক্ষর) বদলে Alphanumeric মোডে (৫.৫ বিট/অক্ষর) ~৩ গুণ পাতলা QR তৈরি হয়।
     */
    internal fun encodeCustomTitlesAlpha(titles: List<String>): String {
        val bits = StringBuilder(titles.size * 64)
        titles.forEachIndexed { idx, raw ->
            if (idx > 0) {
                // SEP token: 10 + 0000000
                bits.append("100000000")
            }
            val clean = raw.trim().take(28)
            for (ch in clean) {
                val code = ch.code
                when {
                    code in 0x0980..0x09FF -> {
                        bits.append('0')
                        val offset = code - 0x0980
                        for (b in 6 downTo 0) bits.append(if (((offset ushr b) and 1) != 0) '1' else '0')
                    }
                    code in 1..127 -> {
                        bits.append("10")
                        for (b in 6 downTo 0) bits.append(if (((code ushr b) and 1) != 0) '1' else '0')
                    }
                    else -> {
                        bits.append("11")
                        val bmp = code and 0xFFFF
                        for (b in 15 downTo 0) bits.append(if (((bmp ushr b) and 1) != 0) '1' else '0')
                    }
                }
            }
        }
        val byteLen = (bits.length + 7) / 8
        val bytes = ByteArray(byteLen)
        for (bitIdx in 0 until bits.length) {
            if (bits[bitIdx] == '1') {
                bytes[bitIdx / 8] = (bytes[bitIdx / 8].toInt() or (1 shl (7 - (bitIdx % 8)))).toByte()
            }
        }
        return CUSTOM_TITLES_PACKED_PREFIX + encodeBase44(bytes)
    }

    internal fun decodeCustomTitlesAlpha(rawPacked: String): List<String>? {
        if (!rawPacked.startsWith(CUSTOM_TITLES_PACKED_PREFIX)) return null
        val b44 = rawPacked.removePrefix(CUSTOM_TITLES_PACKED_PREFIX)
        val bytes = decodeBase44(b44) ?: return null
        val totalBits = bytes.size * 8
        var bitPos = 0
        fun readBit(): Int {
            val b = (bytes[bitPos / 8].toInt() ushr (7 - (bitPos % 8))) and 1
            bitPos++
            return b
        }
        fun readBits(count: Int): Int {
            var v = 0
            repeat(count) {
                v = (v shl 1) or readBit()
            }
            return v
        }

        val titles = mutableListOf<String>()
        var current = StringBuilder()
        while (totalBits - bitPos >= 8) {
            val flag = readBit()
            if (flag == 0) {
                val offset = readBits(7)
                current.append((0x0980 + offset).toChar())
            } else {
                val subFlag = readBit()
                if (subFlag == 0) {
                    if (totalBits - bitPos < 7) break
                    val ascii = readBits(7)
                    if (ascii == 0) {
                        titles.add(current.toString().trim())
                        current = StringBuilder()
                    } else {
                        current.append(ascii.toChar())
                    }
                } else {
                    if (totalBits - bitPos < 16) break
                    val u16 = readBits(16)
                    current.append(u16.toChar())
                }
            }
        }
        titles.add(current.toString().trim())
        return titles
    }

    private fun encodeBase44(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        val sb = StringBuilder(((bytes.size + 1) / 2) * 3)
        var i = 0
        while (i + 1 < bytes.size) {
            val v = ((bytes[i].toInt() and 0xFF) shl 8) or (bytes[i + 1].toInt() and 0xFF)
            val c0 = v % 44
            val c1 = (v / 44) % 44
            val c2 = (v / 1936) % 44
            sb.append(QR_ALPHA_44[c0]).append(QR_ALPHA_44[c1]).append(QR_ALPHA_44[c2])
            i += 2
        }
        if (i < bytes.size) {
            val v = bytes[i].toInt() and 0xFF
            val c0 = v % 44
            val c1 = (v / 44) % 44
            sb.append(QR_ALPHA_44[c0]).append(QR_ALPHA_44[c1])
        }
        return sb.toString()
    }

    private fun decodeBase44(encoded: String): ByteArray? {
        if (encoded.isEmpty()) return ByteArray(0)
        if (encoded.length % 3 == 1) return null
        val out = ArrayList<Byte>((encoded.length / 3) * 2 + 1)
        fun idxOf(ch: Char): Int = QR_ALPHA_44.indexOf(ch)
        var i = 0
        while (i + 2 < encoded.length) {
            val d0 = idxOf(encoded[i])
            val d1 = idxOf(encoded[i + 1])
            val d2 = idxOf(encoded[i + 2])
            if (d0 < 0 || d1 < 0 || d2 < 0) return null
            val v = d0 + d1 * 44 + d2 * 1936
            if (v > 0xFFFF) return null
            out.add((v ushr 8).toByte())
            out.add((v and 0xFF).toByte())
            i += 3
        }
        if (i + 1 < encoded.length) {
            val d0 = idxOf(encoded[i])
            val d1 = idxOf(encoded[i + 1])
            if (d0 < 0 || d1 < 0) return null
            val v = d0 + d1 * 44
            if (v > 0xFF) return null
            out.add(v.toByte())
        }
        return out.toByteArray()
    }

    /**
     * নিচের ফুটারে Code-128 বারকোডের কমপ্যাক্ট ASCII স্ট্রিং।
     */
    fun encodeBarcodeText(
        cls: Int,
        subjectKey: String?,
        term: Int,
        columns: List<BlankSheetColumn>,
        templateId: String = "",
        hideTermInHeader: Boolean = false
    ): String {
        val baseRef = BlankSheetCatalog.buildSheetRefCode(cls, subjectKey, term, columns, hideTermInHeader)
            .removePrefix("REF:")
            .uppercase()
        val cleanTid = templateId.trim().uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }
        return if (cleanTid.length >= 6) "$baseRef-$cleanTid" else baseRef
    }

    fun decodeChannel(rawText: String): DecodedSheetChannel {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return DecodedSheetChannel()
        val tid = decodeTemplateId(trimmed)
        val meta = decodePayload(trimmed)?.let { m ->
            if (tid != null && m.templateId.isBlank()) m.copy(templateId = tid) else m
        }
        return DecodedSheetChannel(templateId = tid, meta = meta)
    }

    fun decodePayload(rawText: String): BlankSheetQrMeta? {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return null

        // ১. কমপ্যাক্ট K2/... অফলাইন ফরম্যাট
        if (trimmed.startsWith("K2/")) {
            decodeCompactK2(trimmed)?.let { return it }
        }

        // ২. পুরনো v1 JSON পেলোড (ব্যাকওয়ার্ড কম্প্যাটিবিলিটি)
        if (trimmed.startsWith("{")) {
            decodeLegacyJson(trimmed)?.let { return it }
        }

        // ৩. নিচের বারকোড (C3-BAN-T1-FULL-TEMPLATEID) অথবা REF:C3-BAN-T1-FULL টেক্সট
        barcodeRegex.matchEntire(trimmed)?.let { m ->
            return buildMetaFromRefGroups(
                clsRaw = m.groupValues[1],
                subRaw = m.groupValues[2],
                termRaw = m.groupValues[3],
                layoutRaw = m.groupValues.getOrNull(4).orEmpty(),
                templateIdRaw = m.groupValues.getOrNull(5).orEmpty(),
                refText = "REF:C${m.groupValues[1]}-${m.groupValues[2].uppercase()}-${m.groupValues[3].uppercase()}" +
                    (m.groupValues.getOrNull(4)?.takeIf { it.isNotBlank() }?.let { "-${it.uppercase()}" }.orEmpty())
            )
        }

        val refMatch = refInlineRegex.find(trimmed) ?: return null
        return buildMetaFromRefGroups(
            clsRaw = refMatch.groupValues[1],
            subRaw = refMatch.groupValues[2],
            termRaw = refMatch.groupValues[3],
            layoutRaw = refMatch.groupValues.getOrNull(4).orEmpty(),
            templateIdRaw = "",
            refText = refMatch.value.uppercase()
        )
    }

    private fun decodeCompactK2(raw: String): BlankSheetQrMeta? {
        val parts = raw.split('/', limit = 12)
        if (parts.size < 11 || parts[0] != "K2") return null
        val cls = parts[1].toIntOrNull()?.takeIf { it in 1..20 } ?: return null
        val sub = parts[2].trim().uppercase().takeIf { it.isNotBlank() && it != "." }
        val term = parts[3].toIntOrNull()?.takeIf { it in -1..3 } ?: 1
        val kind = when (parts[4].trim().uppercase()) {
            "3M" -> ClassSheetKind.THREE_TERM_MARKS
            "AT" -> ClassSheetKind.ATTENDANCE_TRAITS
            "MA" -> ClassSheetKind.MONTHLY_ATTENDANCE
            "CF" -> ClassSheetKind.CUSTOM_FORM
            else -> ClassSheetKind.SINGLE_TERM_MARKS
        }
        val scope = when (parts[5].trim().uppercase()) {
            "B" -> ClassSheetImportScope.BOTH
            "C" -> ClassSheetImportScope.CONT_ONLY
            "W" -> ClassSheetImportScope.WR_ONLY
            else -> ClassSheetImportScope.AUTO
        }
        val numStyle = if (parts[6].trim().equals("E", ignoreCase = true)) {
            BlankNumeralStyle.ENGLISH
        } else {
            BlankNumeralStyle.BENGALI
        }
        val showMax = parts[7].trim() != "0"

        val pagePart = parts[8].trim()
        val (pageIdx, totalPages) = if (pagePart == "." || pagePart.isEmpty()) {
            1 to 1
        } else {
            val ps = pagePart.split(':')
            val pi = ps.getOrNull(0)?.toIntOrNull()?.coerceAtLeast(1) ?: 1
            val tp = ps.getOrNull(1)?.toIntOrNull()?.coerceAtLeast(pi) ?: pi
            pi to tp
        }

        val colsRaw = parts[9].trim()
        val colIds = presetCodeToCols[colsRaw] ?: colsRaw.split('+').flatMap { token ->
            val clean = token.trim()
            if (clean.isEmpty()) {
                emptyList()
            } else {
                val rangeMatch = customRangeTokenRegex.matchEntire(clean)
                if (rangeMatch != null) {
                    val s = rangeMatch.groupValues[1].toIntOrNull()
                    val e = rangeMatch.groupValues[2].toIntOrNull()
                    if (s != null && e != null && e >= s && (e - s) <= 24) {
                        (s..e).map { "CUS:$it" }
                    } else {
                        listOf(clean)
                    }
                } else {
                    val resolved = shortToCol[clean] ?: if (clean.startsWith("*")) {
                        val idx = clean.drop(1).toIntOrNull()
                        if (idx != null) "CUS:$idx" else null
                    } else {
                        clean
                    }
                    listOfNotNull(resolved)
                }
            }
        }.ifEmpty { BlankSheetCatalog.DEFAULT_COLUMNS.map { it.id } }

        val wdMap = linkedMapOf<Int, String>()
        val monthWdMap = linkedMapOf<Int, String>()
        var hideTerm = false
        val wdRaw = parts[10].trim()
        if (wdRaw.isNotEmpty() && wdRaw != ".") {
            wdRaw.split('+').forEach { token ->
                val cleanTok = token.trim().uppercase()
                when {
                    cleanTok == "H" -> hideTerm = true
                    cleanTok.startsWith("M") -> {
                        val kv = cleanTok.drop(1).split(':')
                        val m = kv.getOrNull(0)?.toIntOrNull()
                        val d = kv.getOrNull(1)?.filter { it.isDigit() }
                        if (m in 1..12 && !d.isNullOrEmpty()) {
                            monthWdMap[m!!] = d
                        }
                    }
                    else -> {
                        val kv = cleanTok.split(':')
                        val t = kv.getOrNull(0)?.toIntOrNull()
                        val d = kv.getOrNull(1)?.filter { it.isDigit() }
                        if (t in 1..3 && !d.isNullOrEmpty()) {
                            wdMap[t!!] = d
                        }
                    }
                }
            }
        }

        val customTitles = if (parts.size > 11) {
            val rawTail = parts[11]
            if (rawTail.isBlank()) {
                emptyList()
            } else {
                decodeCustomTitlesAlpha(rawTail) ?: rawTail.split('~').map { enc ->
                    enc.replace("%7E", "~").replace("%2F", "/").replace("%25", "%").trim()
                }
            }
        } else {
            emptyList()
        }

        val colsForRef = resolveColumnsForRef(colIds, customTitles)
        val draft = BlankSheetQrMeta(
            version = 2,
            cls = cls,
            subjectKey = sub,
            term = term,
            sheetKind = kind,
            importScope = scope,
            columnIds = colIds,
            customColumnTitles = customTitles,
            numeralStyle = numStyle,
            showSubjectMaxInHeader = showMax,
            workingDaysByTerm = wdMap,
            pageIndex = pageIdx,
            totalPages = totalPages,
            refCode = BlankSheetCatalog.buildSheetRefCode(cls, sub, term, colsForRef, hideTerm),
            hideTermInHeader = hideTerm,
            monthlyWorkingDays = monthWdMap
        )
        return draft.copy(templateId = computeTemplateId(draft))
    }

    private fun decodeLegacyJson(trimmed: String): BlankSheetQrMeta? {
        val root = runCatching { MiniJsonParser(trimmed).parseObject() }.getOrNull() ?: return null
        val cls = (root["c"] as? Number)?.toInt()?.takeIf { it in 1..20 } ?: return null
        val rawSub = (root["s"] as? String)?.trim()?.uppercase()?.takeIf { it.isNotBlank() }
        val term = (root["t"] as? Number)?.toInt() ?: 1
        val kind = when ((root["k"] as? String)?.trim()?.uppercase()) {
            "3M", "THREE_TERM_MARKS" -> ClassSheetKind.THREE_TERM_MARKS
            "AT", "ATTENDANCE_TRAITS" -> ClassSheetKind.ATTENDANCE_TRAITS
            else -> ClassSheetKind.SINGLE_TERM_MARKS
        }
        val scope = when ((root["sc"] as? String)?.trim()?.uppercase()) {
            "B", "BOTH" -> ClassSheetImportScope.BOTH
            "C", "CONT_ONLY" -> ClassSheetImportScope.CONT_ONLY
            "W", "WR_ONLY" -> ClassSheetImportScope.WR_ONLY
            else -> ClassSheetImportScope.AUTO
        }
        val numStyle = when ((root["n"] as? String)?.trim()?.uppercase()) {
            "E", "ENGLISH" -> BlankNumeralStyle.ENGLISH
            else -> BlankNumeralStyle.BENGALI
        }
        val showMax = when (val mx = root["mx"]) {
            is Boolean -> mx
            is Number -> mx.toInt() != 0
            else -> true
        }
        val pageParts = (root["p"] as? String)?.split('/')
        val pageIdx = pageParts?.getOrNull(0)?.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val totalPages = pageParts?.getOrNull(1)?.toIntOrNull()?.coerceAtLeast(pageIdx) ?: 1

        val rawCols = (root["cols"] as? List<*>)
            ?.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotEmpty) }
            .orEmpty()
        val customTitles = (root["cu"] as? List<*>)
            ?.mapNotNull { it?.toString()?.trim() }
            .orEmpty()

        val wdMap = linkedMapOf<Int, String>()
        val wdRaw = root["wd"] as? Map<*, *>
        wdRaw?.forEach { (k, v) ->
            val t = k?.toString()?.trim()?.toIntOrNull()
            val d = v?.toString()?.trim()?.filter { it.isDigit() }
            if (t in 1..3 && !d.isNullOrEmpty()) {
                wdMap[t!!] = d
            }
        }

        val colsForRef = resolveColumnsForRef(rawCols, customTitles)
        val ref = (root["ref"] as? String)?.takeIf { it.isNotBlank() }
            ?: BlankSheetCatalog.buildSheetRefCode(cls, rawSub, term, colsForRef)

        return BlankSheetQrMeta(
            version = (root["v"] as? Number)?.toInt() ?: 1,
            cls = cls,
            subjectKey = rawSub,
            term = term,
            sheetKind = kind,
            importScope = scope,
            columnIds = rawCols.ifEmpty { colsForRef.map { it.id } },
            customColumnTitles = customTitles,
            numeralStyle = numStyle,
            showSubjectMaxInHeader = showMax,
            workingDaysByTerm = wdMap,
            pageIndex = pageIdx,
            totalPages = totalPages,
            refCode = ref
        )
    }

    private fun buildMetaFromRefGroups(
        clsRaw: String,
        subRaw: String,
        termRaw: String,
        layoutRaw: String,
        templateIdRaw: String,
        refText: String
    ): BlankSheetQrMeta? {
        val cls = clsRaw.toIntOrNull()?.takeIf { it in 1..20 } ?: return null
        val subUpper = subRaw.uppercase()
        val sub = subUpper.takeIf { it != "ATT" && it != "MATT" && it != "GEN" }
        val hideTerm = termRaw.equals("NT", ignoreCase = true)
        val term = when (termRaw.uppercase()) {
            "T1" -> 1
            "T2" -> 2
            "T3" -> 3
            "ANN" -> 0
            "TC", "NT" -> -1
            else -> 1
        }
        val isThreeTermRef = termRaw.equals("3T", ignoreCase = true)
        val (kind, presetCols) = when (layoutRaw.uppercase()) {
            "MATT" -> ClassSheetKind.MONTHLY_ATTENDANCE to BlankSheetCatalog.presetColumns(BlankSheetPreset.MONTHLY_ATTENDANCE)
            "CUSTOM" -> ClassSheetKind.CUSTOM_FORM to listOfNotNull(
                BlankSheetCatalog.byId("ROLL"),
                BlankSheetCatalog.byId("NAME")
            )
            "TRAITS" -> ClassSheetKind.ATTENDANCE_TRAITS to BlankSheetCatalog.presetColumns(
                if (isThreeTermRef) BlankSheetPreset.THREE_TERM_ATTENDANCE_TRAITS
                else BlankSheetPreset.SINGLE_TERM_ATTENDANCE_TRAITS
            )
            "ATT" -> ClassSheetKind.ATTENDANCE_TRAITS to BlankSheetCatalog.presetColumns(
                if (isThreeTermRef) BlankSheetPreset.THREE_TERM_ATTENDANCE_TRAITS
                else BlankSheetPreset.ATTENDANCE_SIGN
            )
            "3MARKS" -> ClassSheetKind.THREE_TERM_MARKS to BlankSheetCatalog.presetColumns(BlankSheetPreset.THREE_TERM_MARKS)
            "FULL" -> ClassSheetKind.SINGLE_TERM_MARKS to BlankSheetCatalog.presetColumns(BlankSheetPreset.FULL_MARKS)
            "TOTAL" -> ClassSheetKind.SINGLE_TERM_MARKS to BlankSheetCatalog.presetColumns(BlankSheetPreset.ROLL_NAME_TOTAL)
            else -> ClassSheetKind.SINGLE_TERM_MARKS to BlankSheetCatalog.presetColumns(BlankSheetPreset.COMPACT_MARKS)
        }
        return BlankSheetQrMeta(
            version = 2,
            templateId = templateIdRaw.uppercase(),
            cls = cls,
            subjectKey = sub,
            term = term,
            sheetKind = kind,
            importScope = ClassSheetImportScope.BOTH,
            columnIds = presetCols.map { it.id },
            refCode = refText,
            hideTermInHeader = hideTerm
        )
    }

    private fun resolveColumnsForRef(
        colIds: List<String>,
        customTitles: List<String>
    ): List<BlankSheetColumn> = colIds.mapNotNull { colToken ->
        val customMatch = customIdPrefixRegex.matchEntire(colToken)
        if (customMatch != null) {
            val cIdx = customMatch.groupValues[1].toIntOrNull() ?: 0
            val cTitle = customTitles.getOrNull(cIdx).orEmpty().ifBlank { "কাস্টম" }
            BlankSheetColumn(id = colToken, titleBn = cTitle, isCustom = true)
        } else {
            BlankSheetCatalog.byId(colToken)
        }
    }.ifEmpty { BlankSheetCatalog.DEFAULT_COLUMNS }

    fun encodeQrMatrix(
        payload: String,
        ecLevel: ErrorCorrectionLevel = ErrorCorrectionLevel.M
    ): BitMatrix? {
        if (payload.isBlank()) return null
        return runCatching {
            val hints = buildMap {
                put(EncodeHintType.ERROR_CORRECTION, ecLevel)
                if (payload.any { it.code > 127 }) {
                    put(EncodeHintType.CHARACTER_SET, "UTF-8")
                }
                put(EncodeHintType.MARGIN, 0)
            }
            QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, 0, 0, hints)
        }.getOrNull()
    }

    /**
     * কাস্টম কলামসহ বড় অফলাইন পেলোডের জন্য ঘনত্ব কমাতে স্বয়ংক্রিয়ভাবে EC লেভেল অপ্টিমাইজ করে
     * (৩৩x৩৩ মডিউলের বেশি হলে L লেভেলে পাতলা রাখে; বাম/নিচে KT1 ব্যাকআপ থাকে)।
     */
    fun encodeDenseSafeQrMatrix(payload: String): BitMatrix? {
        if (payload.isBlank()) return null
        val mMatrix = encodeQrMatrix(payload, ErrorCorrectionLevel.M) ?: return null
        return if (mMatrix.width > 33) {
            encodeQrMatrix(payload, ErrorCorrectionLevel.L) ?: mMatrix
        } else {
            mMatrix
        }
    }

    fun encodeBarcodeMatrix(text: String): BitMatrix? {
        val clean = text.trim()
        if (clean.isEmpty()) return null
        return runCatching {
            val hints = mapOf(EncodeHintType.MARGIN to 0)
            Code128Writer().encode(clean, BarcodeFormat.CODE_128, 0, 1, hints)
        }.getOrNull()
    }

    fun buildSummaryLabelBn(
        meta: BlankSheetQrMeta,
        settings: Settings? = null
    ): String {
        val clsLabel = if (settings != null) {
            "${classNameBn(meta.cls, settings)} শ্রেণি"
        } else {
            "${classNameBn(meta.cls)} শ্রেণি"
        }
        val parts = mutableListOf(clsLabel)
        val isClassLevel = meta.sheetKind in setOf(
            ClassSheetKind.ATTENDANCE_TRAITS,
            ClassSheetKind.MONTHLY_ATTENDANCE
        )
        if (!isClassLevel && !meta.subjectKey.isNullOrBlank()) {
            val subLabel = BlankSheetCatalog.subjectTitleFor(meta.subjectKey, "").ifBlank { meta.subjectKey }
            parts.add(subLabel)
        }
        when (meta.sheetKind) {
            ClassSheetKind.THREE_TERM_MARKS -> parts.add("৩ প্রান্তিক নম্বর")
            ClassSheetKind.ATTENDANCE_TRAITS -> {
                val isMultiTerm = meta.columnIds.any { it.startsWith("T2_") || it.startsWith("T3_") } || meta.term !in 1..3
                if (!isMultiTerm && !meta.hideTermInHeader) parts.add(termNameBn(meta.term))
                parts.add("উপস্থিতি ও গুণাবলি")
            }
            ClassSheetKind.MONTHLY_ATTENDANCE -> {
                if (meta.term in 1..3 && !meta.hideTermInHeader) parts.add(termNameBn(meta.term))
                parts.add("মাসিক উপস্থিতি")
            }
            ClassSheetKind.CUSTOM_FORM -> {
                if (meta.term in 1..3 && !meta.hideTermInHeader) parts.add(termNameBn(meta.term))
                parts.add("কাস্টম ফর্ম")
            }
            ClassSheetKind.SINGLE_TERM_MARKS -> {
                if (meta.term in 1..3 && !meta.hideTermInHeader) parts.add(termNameBn(meta.term))
                when (meta.importScope) {
                    ClassSheetImportScope.CONT_ONLY -> parts.add("শুধু ধারাবাহিক")
                    ClassSheetImportScope.WR_ONLY -> parts.add("শুধু সামষ্টিক")
                    else -> Unit
                }
            }
        }
        if (meta.columnIds.isNotEmpty()) {
            parts.add("${bn(meta.columnIds.size.toString())} কলাম")
        }
        return parts.joinToString(" · ")
    }

    fun shortColumnsPreviewBn(meta: BlankSheetQrMeta, maxItems: Int = 8): String {
        val labels = meta.columnIds.take(maxItems).map { colToken ->
            val customMatch = customIdPrefixRegex.matchEntire(colToken)
            if (customMatch != null) {
                val cIdx = customMatch.groupValues[1].toIntOrNull() ?: 0
                meta.customColumnTitles.getOrNull(cIdx).orEmpty().ifBlank { "কাস্টম" }
            } else {
                BlankSheetCatalog.byId(colToken)?.pickerLabelBn ?: colToken
            }
        }
        val suffix = if (meta.columnIds.size > maxItems) "…" else ""
        return labels.joinToString(", ") + suffix
    }

    fun columnHeaderDescription(meta: BlankSheetQrMeta): List<String> {
        return meta.columnIds.mapIndexed { idx, colToken ->
            val customMatch = customIdPrefixRegex.matchEntire(colToken)
            val label = if (customMatch != null) {
                val cIdx = customMatch.groupValues[1].toIntOrNull() ?: 0
                val customTitle = meta.customColumnTitles.getOrNull(cIdx).orEmpty().ifBlank { "কাস্টম" }
                "$customTitle -> marks.CUS_$cIdx"
            } else {
                val col = BlankSheetCatalog.byId(colToken)
                val monthNum = BlankSheetCatalog.monthFromColId(colToken)
                val maxHint = if (meta.showSubjectMaxInHeader && col?.compKey != null) {
                    BlankSheetCatalog.resolveMaxHint(meta.cls, meta.subjectKey, col.compKey)
                } else {
                    null
                }
                val jsonTarget = when {
                    colToken == "ROLL" -> "roll"
                    colToken == "NAME" -> "name"
                    monthNum != null -> "marks.$colToken"
                    colToken == BlankSheetCatalog.MONTHLY_TOTAL_ID -> "marks.M_ATT_TOTAL"
                    colToken in setOf(
                        "TB", "ACT", "LANG", "CT", "WR",
                        "T1_CONT", "T1_WR", "T1_TOTAL",
                        "T2_CONT", "T2_WR", "T2_TOTAL",
                        "T3_CONT", "T3_WR", "T3_TOTAL"
                    ) -> "marks.$colToken"
                    colToken == "CONT" -> "sheetContinuousTotal"
                    colToken == "TOTAL" -> "sheetGrandTotal"
                    colToken == "REMARK" -> "remark"
                    colToken == "ATT" -> "traits.PRES_${meta.term.coerceIn(1, 3)}"
                    colToken == "TRAIT_ACT" -> "traits.ACT_${meta.term.coerceIn(1, 3)}"
                    colToken == "TRAIT_DISC" -> "traits.DISC_${meta.term.coerceIn(1, 3)}"
                    colToken == "TRAIT_COND" -> "traits.COND_${meta.term.coerceIn(1, 3)}"
                    colToken == "T1_DAYS" -> "traits.DAYS_1"
                    colToken == "T2_DAYS" -> "traits.DAYS_2"
                    colToken == "T3_DAYS" -> "traits.DAYS_3"
                    colToken == "T1_PRES" -> "traits.PRES_1"
                    colToken == "T2_PRES" -> "traits.PRES_2"
                    colToken == "T3_PRES" -> "traits.PRES_3"
                    colToken == "T1_ACT" -> "traits.ACT_1"
                    colToken == "T2_ACT" -> "traits.ACT_2"
                    colToken == "T3_ACT" -> "traits.ACT_3"
                    colToken == "T1_DISC" -> "traits.DISC_1"
                    colToken == "T2_DISC" -> "traits.DISC_2"
                    colToken == "T3_DISC" -> "traits.DISC_3"
                    colToken == "T1_COND" -> "traits.COND_1"
                    colToken == "T2_COND" -> "traits.COND_2"
                    colToken == "T3_COND" -> "traits.COND_3"
                    colToken in setOf("GRADE", "GP", "MERIT", "SIGN") -> "উপেক্ষা করুন"
                    else -> colToken
                }
                val title = col?.pickerLabelBn ?: colToken
                val extraHint = when {
                    monthNum != null -> meta.monthlyWorkingDays[monthNum]?.takeIf { it.isNotBlank() }?.let { " [কার্যদিবস $it]" }.orEmpty()
                    colToken == BlankSheetCatalog.MONTHLY_TOTAL_ID -> {
                        val activeMonths = meta.columnIds.mapNotNull { BlankSheetCatalog.monthFromColId(it) }
                        val sum = activeMonths.mapNotNull { meta.monthlyWorkingDays[it]?.toIntOrNull() }.sum()
                        if (sum > 0) " [মোট কার্যদিবস $sum]" else ""
                    }
                    else -> maxHint?.let { " [সর্বোচ্চ $it]" }.orEmpty()
                }
                "$title$extraHint -> $jsonTarget"
            }
            "${idx + 1}) $label"
        }
    }

    fun buildAiPromptInstructions(meta: BlankSheetQrMeta): String {
        val cleanSubKey = meta.subjectKey?.trim()?.takeIf {
            it.isNotBlank() && !it.equals(BlankSheetCatalog.ALL_SUBJECTS_KEY, ignoreCase = true)
        }
        val subName = cleanSubKey?.let { BlankSheetCatalog.subjectTitleFor(it, "") }.orEmpty()
        val subStr = when {
            meta.sheetKind == ClassSheetKind.MONTHLY_ATTENDANCE -> "মাসিক উপস্থিতি"
            meta.sheetKind == ClassSheetKind.ATTENDANCE_TRAITS -> "উপস্থিতি ও গুণাবলি"
            meta.sheetKind == ClassSheetKind.CUSTOM_FORM -> subName.ifBlank { "কাস্টম ফর্ম" }
            cleanSubKey != null -> "$subName ($cleanSubKey)"
            else -> "ছবির উপরের শিরোনাম বা REF থেকে শনাক্ত করুন (BAN/ENG/MATH/SOC/SCI/BGW/REL/PE/ART)"
        }
        val isMultiTermTraits = meta.sheetKind == ClassSheetKind.ATTENDANCE_TRAITS &&
            (meta.columnIds.any { it.startsWith("T2_") || it.startsWith("T3_") } || meta.term !in 1..3)
        val termLabel = when {
            meta.hideTermInHeader -> "প্রান্তিক ছাড়া (নেই)"
            meta.sheetKind == ClassSheetKind.THREE_TERM_MARKS -> "৩ প্রান্তিক"
            isMultiTermTraits -> "৩ প্রান্তিক"
            meta.term in 1..3 -> termNameBn(meta.term)
            else -> "চূড়ান্ত মূল্যায়ন/সাধারণ"
        }
        val colListStr = columnHeaderDescription(meta).joinToString(" | ")
        val hasRoll = "ROLL" in meta.columnIds
        val hasName = "NAME" in meta.columnIds
        val hasBreakdown = meta.columnIds.any { it in setOf("TB", "ACT", "LANG", "CT") }
        val hasCont = meta.columnIds.any { it == "CONT" }
        val hasWr = meta.columnIds.any { it == "WR" }
        val hasTotal = meta.columnIds.any { it == "TOTAL" }

        return buildString {
            appendLine("[নিশ্চিত শিট কাঠামো — QR কোড ও টেমপ্লেট থেকে প্রাপ্ত]:")
            appendLine("- নিশ্চিত তথ্য: cls=${meta.cls}, subKey=${cleanSubKey ?: "ছবি_থেকে_শনাক্ত"}, term=${if (meta.term in 1..3 && !meta.hideTermInHeader) meta.term else "প্রযোজ্য_নয়"}, sheetKind=${meta.sheetKind.name}, বিষয়=$subStr, প্রান্তিক=$termLabel, পৃষ্ঠা=${meta.pageIndex}/${meta.totalPages}।")
            appendLine("- টেবিলের বাম থেকে ডান কলাম ক্রম (হুবহু এই কলামগুলোই টেবিলে আছে): $colListStr।")
            if (!hasRoll || !hasName) {
                appendLine("- দ্রষ্টব্য: টেবিলে ${if (!hasRoll) "রোল কলাম নেই" else ""}${if (!hasRoll && !hasName) " এবং " else ""}${if (!hasName) "নাম কলাম নেই" else ""} — টেবিলের ক্রম অনুযায়ী প্রতিটি সারি দিন (`roll` না থাকলে \"\" দিন)।")
            }
            appendLine("- মুদ্রিত সংখ্যা ধরন: ${meta.numeralStyle.labelBn}; তবে আউটপুট JSON-এ সব সংখ্যা ইংরেজি অঙ্কে (0-9) দিন।")
            appendLine("- হাতে লেখা মিশ্র ভগ্নাংশ (`45 1/2`, `47½`) ও উপরের/মাঝের দশমিক বিন্দু (`49·5`, `28·5`) দশমিকে (`45.5`, `47.5`, `49.5`, `28.5`) লিখুন এবং ২ ঘর পর্যন্ত দশমিক (`39.16`) রাউন্ড না করে হুবহু রাখুন।")
            if (meta.monthlyWorkingDays.isNotEmpty()) {
                val mWdStr = meta.monthlyWorkingDays.entries.sortedBy { it.key }.joinToString(", ") { (m, d) ->
                    "${BlankSheetCatalog.MONTH_SHORT_NAMES_BN.getOrElse(m - 1) { m.toString() }}=$d"
                }
                appendLine("- মাসিক কার্যদিবস: $mWdStr (monthlyWorkingDays-এ বসান)।")
            }
            if (meta.workingDaysByTerm.isNotEmpty()) {
                val wdStr = meta.workingDaysByTerm.entries.joinToString(", ") { (t, d) -> "${termNameBn(t)}=$d দিন" }
                appendLine("- প্রাপ্ত মোট কার্যদিবস: $wdStr (sharedWorkingDays-এ বসান)।")
            }
            if (meta.sheetKind == ClassSheetKind.MONTHLY_ATTENDANCE) {
                appendLine("- এটি মাসিক উপস্থিতি ফর্ম: প্রতিটি মাসের উপস্থিতি `marks.M_ATT_01`..`M_ATT_12` এবং মোট উপস্থিতি কলাম থাকলে তবেই `marks.M_ATT_TOTAL`-এ দিন; মোট কলাম না থাকলে বা ফাঁকা থাকলে অনুমান করবেন না।")
            }
            if (meta.sheetKind == ClassSheetKind.CUSTOM_FORM) {
                appendLine("- এটি কাস্টম ফর্ম: প্রতিটি কাস্টম কলামের মান `marks.CUS_0`, `marks.CUS_1`, ... কী-তে হুবহু দিন এবং শিরোনাম পেলে `sheetTitle`-এ দিন।")
            }
            if (meta.sheetKind == ClassSheetKind.ATTENDANCE_TRAITS) {
                val tSuffix = if (isMultiTermTraits) "1..3" else meta.term.coerceIn(1, 3).toString()
                appendLine("- এটি উপস্থিতি ও গুণাবলি ফর্ম: উপস্থিতি সংখ্যা `PRES_$tSuffix` এবং গুণাবলি (`ACT_$tSuffix`, `DISC_$tSuffix`, `COND_$tSuffix`) কেবল ক (উত্তম), খ (সন্তোষজনক) বা গ (উন্নতি প্রয়োজন) দিন।")
            }
            if (meta.sheetKind == ClassSheetKind.SINGLE_TERM_MARKS) {
                if (!hasBreakdown && !hasCont && !hasWr && hasTotal) {
                    appendLine("- এটি 'সহজ মোট' ফর্ম: কেবল `sheetGrandTotal` (ও থাকলে `remark`) দিন; `TB/ACT/LANG/CT/WR/sheetContinuousTotal` অনুমান করবেন না।")
                } else if (!hasBreakdown && hasCont && hasWr) {
                    appendLine("- এটি সংক্ষিপ্ত ফর্ম: আলাদা `TB/ACT/LANG/CT` নেই — কেবল `sheetContinuousTotal`, `marks.WR`, ও থাকলে `sheetGrandTotal` দিন।")
                } else if (hasCont && !hasWr && !hasTotal) {
                    appendLine("- এটি শুধু ধারাবাহিক নম্বর ফর্ম: কেবল `sheetContinuousTotal` দিন; `WR` বা `sheetGrandTotal` অনুমান করবেন না।")
                } else if (!hasBreakdown && !hasCont && hasWr && !hasTotal) {
                    appendLine("- এটি শুধু সামষ্টিক/লিখিত নম্বর ফর্ম: কেবল `marks.WR` দিন; ধারাবাহিক বা `sheetGrandTotal` অনুমান করবেন না।")
                }
            }
            if (meta.customColumnTitles.isNotEmpty() && meta.sheetKind != ClassSheetKind.CUSTOM_FORM) {
                append("- কাস্টম কলাম (${meta.customColumnTitles.joinToString(", ")}) `marks.CUS_0`, `marks.CUS_1`... কী-তে রাখুন।")
            }
        }.trim()
    }

    /**
     * QR/টেমপ্লেট কলাম অনুযায়ী হুবহু সামঞ্জস্যপূর্ণ JSON স্কিমা উদাহরণ তৈরি করে,
     * যাতে অপ্রাসঙ্গিক কলাম (যেমন সংক্ষিপ্ত শিটে TB/CT বা নম্বর শিটে traits) জেমিনিকে বিভ্রান্ত না করে।
     */
    fun buildDynamicRowJsonSchema(
        meta: BlankSheetQrMeta?,
        kind: ClassSheetKind?,
        effCls: Int?,
        effTerm: Int?,
        effSub: String?,
        effScope: ClassSheetImportScope
    ): String {
        val resolvedKind = kind ?: meta?.sheetKind ?: ClassSheetKind.SINGLE_TERM_MARKS
        val cleanMetaSub = meta?.subjectKey?.trim()?.takeIf {
            it.isNotBlank() && !it.equals(BlankSheetCatalog.ALL_SUBJECTS_KEY, ignoreCase = true)
        }
        val cleanSub = effSub?.trim()?.takeIf {
            it.isNotBlank() && !it.equals(BlankSheetCatalog.ALL_SUBJECTS_KEY, ignoreCase = true)
        } ?: cleanMetaSub
        val safeCls = effCls ?: meta?.cls ?: 3
        val safeTerm = effTerm ?: meta?.term?.takeIf { it in 1..3 } ?: 1
        val cols = meta?.columnIds?.takeIf { it.isNotEmpty() }
        val hasRoll = cols == null || "ROLL" in cols
        val hasName = cols == null || "NAME" in cols
        val hasRem = cols == null || "REMARK" in cols
        val customColsInOrder = cols?.filter { it.startsWith("CUS:") }
            ?.map { "CUS_" + it.removePrefix("CUS:") }
            .orEmpty()

        val rowExample = when (resolvedKind) {
            ClassSheetKind.MONTHLY_ATTENDANCE -> {
                val monthKeys = cols?.filter { it in BlankSheetCatalog.MONTHLY_ATTENDANCE_IDS || it == BlankSheetCatalog.MONTHLY_TOTAL_ID }
                    .orEmpty()
                    .ifEmpty {
                        listOf("M_ATT_01", "M_ATT_02", "M_ATT_03", "M_ATT_04", "M_ATT_05", "M_ATT_TOTAL")
                    }
                val allMarkKeys = monthKeys + customColsInOrder
                val marksJson = allMarkKeys.joinToString(",") { "\"$it\":\"\"" }
                buildString {
                    append("{")
                    val parts = mutableListOf<String>()
                    if (hasRoll) parts.add("\"roll\":\"1\"")
                    if (hasName) parts.add("\"name\":\"\"")
                    parts.add("\"marks\":{$marksJson}")
                    if (hasRem) parts.add("\"remark\":\"\"")
                    parts.add("\"rawNotes\":\"\"")
                    parts.add("\"uncertainFields\":{}")
                    append(parts.joinToString(","))
                    append("}")
                }
            }

            ClassSheetKind.CUSTOM_FORM -> {
                val customKeys = customColsInOrder.ifEmpty { listOf("CUS_0", "CUS_1") }
                val marksJson = customKeys.joinToString(",") { "\"$it\":\"\"" }
                buildString {
                    append("{")
                    val parts = mutableListOf<String>()
                    if (hasRoll) parts.add("\"roll\":\"1\"")
                    if (hasName) parts.add("\"name\":\"\"")
                    parts.add("\"marks\":{$marksJson}")
                    if (hasRem) parts.add("\"remark\":\"\"")
                    parts.add("\"rawNotes\":\"\"")
                    parts.add("\"uncertainFields\":{}")
                    append(parts.joinToString(","))
                    append("}")
                }
            }

            ClassSheetKind.ATTENDANCE_TRAITS -> {
                val traitKeys = if (cols != null) {
                    buildList {
                        val t = safeTerm.coerceIn(1, 3)
                        cols.forEach { c ->
                            when (c) {
                                "ATT" -> add("PRES_$t")
                                "TRAIT_ACT" -> add("ACT_$t")
                                "TRAIT_DISC" -> add("DISC_$t")
                                "TRAIT_COND" -> add("COND_$t")
                                "T1_DAYS" -> add("DAYS_1")
                                "T2_DAYS" -> add("DAYS_2")
                                "T3_DAYS" -> add("DAYS_3")
                                "T1_PRES" -> add("PRES_1")
                                "T2_PRES" -> add("PRES_2")
                                "T3_PRES" -> add("PRES_3")
                                "T1_ACT" -> add("ACT_1")
                                "T2_ACT" -> add("ACT_2")
                                "T3_ACT" -> add("ACT_3")
                                "T1_DISC" -> add("DISC_1")
                                "T2_DISC" -> add("DISC_2")
                                "T3_DISC" -> add("DISC_3")
                                "T1_COND" -> add("COND_1")
                                "T2_COND" -> add("COND_2")
                                "T3_COND" -> add("COND_3")
                            }
                        }
                    }.distinct().ifEmpty { listOf("PRES_$safeTerm", "ACT_$safeTerm", "DISC_$safeTerm", "COND_$safeTerm") }
                } else {
                    listOf("PRES_$safeTerm", "ACT_$safeTerm", "DISC_$safeTerm", "COND_$safeTerm", "REM_$safeTerm")
                }
                val traitsJson = traitKeys.joinToString(",") { "\"$it\":\"\"" }
                buildString {
                    append("{\"roll\":\"1\"")
                    if (hasName) append(",\"name\":\"\"")
                    append(",\"traits\":{$traitsJson}")
                    if (hasRem) append(",\"remark\":\"\"")
                    append(",\"rawNotes\":\"\",\"uncertainFields\":{}}")
                }
            }

            ClassSheetKind.THREE_TERM_MARKS -> {
                val threeTermKeys = if (cols != null) {
                    cols.filter {
                        it.startsWith("T1_") || it.startsWith("T2_") || it.startsWith("T3_")
                    }.ifEmpty {
                        listOf("T1_CONT", "T1_WR", "T1_TOTAL", "T2_CONT", "T2_WR", "T2_TOTAL", "T3_CONT", "T3_WR", "T3_TOTAL")
                    }
                } else {
                    listOf("T1_CONT", "T1_WR", "T1_TOTAL", "T2_CONT", "T2_WR", "T2_TOTAL", "T3_CONT", "T3_WR", "T3_TOTAL")
                }
                val marksJson = (threeTermKeys + customColsInOrder).joinToString(",") { "\"$it\":\"\"" }
                buildString {
                    append("{\"roll\":\"1\"")
                    if (hasName) append(",\"name\":\"\"")
                    append(",\"marks\":{$marksJson}")
                    if (hasRem) append(",\"remark\":\"\"")
                    append(",\"rawNotes\":\"\",\"uncertainFields\":{}}")
                }
            }

            ClassSheetKind.SINGLE_TERM_MARKS -> {
                val markKeys = if (cols != null) {
                    cols.filter { it in setOf("TB", "ACT", "LANG", "CT", "WR") }
                } else {
                    when (effScope) {
                        ClassSheetImportScope.CONT_ONLY -> listOf("TB", "ACT", "LANG", "CT")
                        ClassSheetImportScope.WR_ONLY -> listOf("WR")
                        else -> listOf("TB", "ACT", "LANG", "CT", "WR")
                    }
                }
                val allMarkKeys = markKeys + customColsInOrder
                val includeCont = if (cols != null) "CONT" in cols else effScope != ClassSheetImportScope.WR_ONLY
                val includeGrand = if (cols != null) "TOTAL" in cols else effScope == ClassSheetImportScope.BOTH
                buildString {
                    append("{\"roll\":\"1\"")
                    if (hasName) append(",\"name\":\"\"")
                    if (allMarkKeys.isNotEmpty()) {
                        append(",\"marks\":{${allMarkKeys.joinToString(",") { "\"$it\":\"\"" }}}")
                    }
                    if (includeCont) append(",\"sheetContinuousTotal\":\"\"")
                    if (includeGrand) append(",\"sheetGrandTotal\":\"\"")
                    if (hasRem) append(",\"remark\":\"\"")
                    append(",\"rawNotes\":\"\",\"uncertainFields\":{}}")
                }
            }
        }

        val workingDaysExample = when (resolvedKind) {
            ClassSheetKind.ATTENDANCE_TRAITS -> {
                val terms = meta?.workingDaysByTerm?.keys?.sorted()?.takeIf { it.isNotEmpty() }
                    ?: if (meta != null && meta.columnIds.any { it.startsWith("T2_") || it.startsWith("T3_") }) listOf(1, 2, 3)
                    else listOf(safeTerm.coerceIn(1, 3))
                "\"sharedWorkingDays\":{${terms.joinToString(",") { "\"$it\":\"${meta?.workingDaysByTerm?.get(it).orEmpty()}\"" }}},"
            }
            ClassSheetKind.MONTHLY_ATTENDANCE -> {
                val mKeys = cols?.mapNotNull { BlankSheetCatalog.monthFromColId(it) }.orEmpty().ifEmpty { (1..5).toList() }
                "\"monthlyWorkingDays\":{${mKeys.joinToString(",") { "\"$it\":\"${meta?.monthlyWorkingDays?.get(it).orEmpty()}\"" }}},"
            }
            else -> ""
        }

        val subExample = if (resolvedKind in setOf(ClassSheetKind.ATTENDANCE_TRAITS, ClassSheetKind.MONTHLY_ATTENDANCE, ClassSheetKind.CUSTOM_FORM)) "" else (cleanSub ?: "BAN")
        return "{\"sheetKind\":\"${resolvedKind.name}\",\"refCode\":\"${meta?.refCode.orEmpty()}\",\"sheetTitle\":\"\",\"cls\":$safeCls,\"term\":$safeTerm,\"subKey\":\"$subExample\",\"metaFound\":{\"cls\":${effCls != null || meta != null},\"term\":${effTerm != null || (meta?.term in 1..3)},\"sub\":${cleanSub != null}},${workingDaysExample}\"summary\":\"\",\"warnings\":[],\"rows\":[$rowExample]}"
    }

    /**
     * ন্যূনতম pure-Kotlin JSON পার্সার (পুরনো QR পেলোড ডিকোড করার জন্য)।
     */
    private class MiniJsonParser(private val src: String) {
        private var pos = 0

        fun parseObject(): Map<String, Any?> {
            skipWhitespace()
            if (peek() != '{') throw IllegalArgumentException("Expected '{'")
            pos++
            val map = linkedMapOf<String, Any?>()
            skipWhitespace()
            if (peek() == '}') {
                pos++
                return map
            }
            while (pos < src.length) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                if (peek() != ':') throw IllegalArgumentException("Expected ':'")
                pos++
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}'")
                }
            }
            return map
        }

        private fun parseArray(): List<Any?> {
            pos++
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (peek() == ']') {
                pos++
                return list
            }
            while (pos < src.length) {
                list.add(parseValue())
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']'")
                }
            }
            return list
        }

        private fun parseValue(): Any? {
            skipWhitespace()
            return when (val ch = peek()) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> parseLiteral("true", true)
                'f' -> parseLiteral("false", false)
                'n' -> parseLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected char '$ch' at $pos")
            }
        }

        private fun parseString(): String {
            if (peek() != '"') throw IllegalArgumentException("Expected '\"'")
            pos++
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) break
                        when (val esc = src[pos++]) {
                            '"', '\\', '/' -> sb.append(esc)
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 <= src.length) {
                                    val hex = src.substring(pos, pos + 4)
                                    hex.toIntOrNull(16)?.let { sb.append(it.toChar()) }
                                    pos += 4
                                }
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            return sb.toString()
        }

        private fun parseLiteral(expected: String, result: Any?): Any? {
            if (!src.regionMatches(pos, expected, 0, expected.length)) {
                throw IllegalArgumentException("Invalid literal at $pos")
            }
            pos += expected.length
            return result
        }

        private fun parseNumber(): Number {
            val start = pos
            if (src[pos] == '-') pos++
            while (pos < src.length && (src[pos].isDigit() || src[pos] == '.' || src[pos] == 'e' || src[pos] == 'E' || src[pos] == '+' || src[pos] == '-')) {
                if ((src[pos] == '+' || src[pos] == '-') && pos > start && src[pos - 1] != 'e' && src[pos - 1] != 'E') {
                    break
                }
                pos++
            }
            val token = src.substring(start, pos)
            return if (token.contains('.') || token.contains('e', ignoreCase = true)) {
                token.toDouble()
            } else {
                token.toLong()
            }
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        private fun peek(): Char = if (pos < src.length) src[pos] else '\u0000'
    }
}
