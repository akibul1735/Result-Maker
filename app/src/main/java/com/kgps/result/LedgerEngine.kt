package com.kgps.result

import kotlin.math.abs
import kotlin.math.roundToLong

data class EvaluatedLedgerRow(
    val entry: LedgerEntry,
    val computedNumbers: Map<String, Double>,
    val incomeMinor: Long,
    val expenseMinor: Long,
    val runningBalanceMinor: Long,
    val dueMinor: Long,
    val isLowStock: Boolean,
    val isUnpaid: Boolean
)

data class CategoryBreakdownItem(
    val category: String,
    val incomeMinor: Long,
    val expenseMinor: Long,
    val totalMinor: Long,
    val count: Int
)

data class LedgerBookSummary(
    val entryCount: Int,
    val openingBalanceMinor: Long,
    val totalIncomeMinor: Long,
    val totalExpenseMinor: Long,
    val netChangeMinor: Long,
    val closingBalanceMinor: Long,
    val totalDueMinor: Long,
    val unpaidCount: Int,
    val lowStockCount: Int,
    val fieldTotals: Map<String, Double>,
    val fieldAverages: Map<String, Double>,
    val fieldTrueCounts: Map<String, Int>,
    val categoryBreakdown: List<CategoryBreakdownItem>
)

/**
 * নিরাপদ ফর্মুলা ও হিসাব ইঞ্জিন (কোনো eval/reflection নেই)।
 * সমর্থিত: +, -, *, /, %, (), {field_id}, min(a,b), max(a,b), abs(a), round(a).
 * টাকা সংক্রান্ত মান Long minor-unit (পয়সা = ×100) এ সংরক্ষণ ও যোগ-বিয়োগ করা হয়।
 */
object LedgerEngine {

    private val BN_DIGITS = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    fun normalizeDigits(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            val idx = BN_DIGITS.indexOf(ch)
            if (idx >= 0) sb.append('0' + idx) else sb.append(ch)
        }
        return sb.toString()
    }

    fun toBnDigits(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            if (ch in '0'..'9') sb.append(BN_DIGITS[ch - '0']) else sb.append(ch)
        }
        return sb.toString()
    }

    fun parseNumberDouble(raw: String?): Double {
        if (raw.isNullOrBlank()) return 0.0
        val clean = normalizeDigits(raw)
            .replace(",", "")
            .replace("৳", "")
            .replace("%", "")
            .replace(" ", "")
            .trim()
        val parsed = clean.toDoubleOrNull() ?: return 0.0
        return if (parsed.isFinite()) parsed else 0.0
    }

    fun parseMoneyMinor(raw: String?): Long {
        val d = parseNumberDouble(raw)
        if (!d.isFinite()) return 0L
        return (d * 100.0).roundToLong()
    }

    fun minorToDouble(minor: Long): Double = minor / 100.0

    fun doubleToMinor(value: Double): Long =
        if (value.isFinite()) (value * 100.0).roundToLong() else 0L

    fun formatGrouping(intPartStr: String): String {
        if (intPartStr.length <= 3) return intPartStr
        // ভারতীয়/বাংলাদেশি কমা ফরম্যাট: শেষ ৩ ডিজিট, তারপর ২ ডিজিট করে
        val last3 = intPartStr.takeLast(3)
        var rest = intPartStr.dropLast(3)
        val chunks = mutableListOf<String>()
        while (rest.length > 2) {
            chunks.add(0, rest.takeLast(2))
            rest = rest.dropLast(2)
        }
        if (rest.isNotEmpty()) chunks.add(0, rest)
        return (chunks + last3).joinToString(",")
    }

    fun formatMoneyBn(minor: Long, unitLabel: String = "৳", showSign: Boolean = false): String {
        val neg = minor < 0L
        val absMinor = abs(minor)
        val whole = absMinor / 100L
        val frac = absMinor % 100L
        val grouped = formatGrouping(whole.toString())
        val numEn = if (frac == 0L) grouped else "$grouped.${frac.toString().padStart(2, '0')}"
        val numBn = toBnDigits(numEn)
        val sign = when {
            neg -> "−"
            showSign && minor > 0L -> "+"
            else -> ""
        }
        return if (unitLabel == "৳") "$sign৳$numBn" else "$sign$numBn $unitLabel"
    }

    fun formatAmountRaw(minor: Long): String {
        val neg = minor < 0L
        val absMinor = abs(minor)
        val whole = absMinor / 100L
        val frac = absMinor % 100L
        val body = if (frac == 0L) whole.toString() else "$whole.${frac.toString().padStart(2, '0')}"
        return if (neg) "-$body" else body
    }

    fun formatNumberBn(value: Double, isMoney: Boolean = false, unitLabel: String = "৳", suffix: String = ""): String {
        if (!value.isFinite()) return "০"
        if (isMoney) return formatMoneyBn(doubleToMinor(value), unitLabel)
        val neg = value < 0.0
        val absVal = abs(value)
        val rounded = (absVal * 100.0).roundToLong()
        val whole = rounded / 100L
        val frac = rounded % 100L
        val wholeStr = formatGrouping(whole.toString())
        val numEn = when {
            frac == 0L -> wholeStr
            frac % 10L == 0L -> "$wholeStr.${frac / 10L}"
            else -> "$wholeStr.${frac.toString().padStart(2, '0')}"
        }
        val sign = if (neg) "−" else ""
        return "$sign${toBnDigits(numEn)}$suffix"
    }

    /**
     * নিরাপদ রিকার্সিভ-ডিসেন্ট গাণিতিক পার্সার।
     * কোন কলাম থেকে রেফারেন্স নিচ্ছে তা `{fieldId}` দিয়ে নির্দেশ করা হয়।
     */
    fun evaluateFormula(expr: String, variables: Map<String, Double>): Double {
        if (expr.isBlank()) return 0.0
        val normalized = normalizeDigits(expr)
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .trim()
        return runCatching {
            val parser = SafeFormulaParser(normalized, variables)
            val result = parser.parseExpression()
            if (result.isFinite()) result else 0.0
        }.getOrDefault(0.0)
    }

    fun validateFormula(expr: String, validFieldIds: Set<String>): String? {
        if (expr.isBlank()) return null
        val refRegex = Regex("""\{([^}]+)\}""")
        val matches = refRegex.findAll(expr)
        for (m in matches) {
            val id = m.groupValues[1].trim()
            if (id !in validFieldIds) return "অজানা কলাম রেফারেন্স: $id"
        }
        val normalized = normalizeDigits(expr)
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .trim()
        val testVars = validFieldIds.associateWith { 1.0 }
        return runCatching {
            val p = SafeFormulaParser(normalized, testVars)
            val v = p.parseExpression()
            if (!p.isAtEnd()) return "অবৈধ চিহ্ন বা বাড়তি লেখা রয়েছে"
            if (!v.isFinite()) "ফর্মুলার মান সীমার বাইরে" else null
        }.getOrElse { "ফর্মুলার সিনট্যাক্স সঠিক নয়" }
    }

    fun evaluateRows(book: LedgerBook): List<EvaluatedLedgerRow> {
        val sortedEntries = if (book.dateFieldId.isNotBlank()) {
            book.entries.sortedWith(
                compareBy<LedgerEntry> { normalizeDigits(it.values[book.dateFieldId].orEmpty()).ifBlank { "9999-99-99" } }
                    .thenBy { it.createdAtMs }
            )
        } else {
            book.entries.sortedBy { it.createdAtMs }
        }

        val incomeIds = if (book.incomeFieldId.isNotBlank()) {
            listOf(book.incomeFieldId)
        } else {
            book.fields.filter { it.type == LedgerFieldType.INCOME }.map { it.id }
        }
        val expenseIds = if (book.expenseFieldId.isNotBlank()) {
            listOf(book.expenseFieldId)
        } else {
            book.fields.filter { it.type == LedgerFieldType.EXPENSE }.map { it.id }
        }

        val formulaFields = book.fields.filter { it.type == LedgerFieldType.FORMULA }
        var running = book.openingBalanceMinor

        return sortedEntries.map { entry ->
            val vars = linkedMapOf<String, Double>()
            for (f in book.fields) {
                if (f.type != LedgerFieldType.FORMULA && f.type.isNumericForFormula) {
                    vars[f.id] = if (f.type.isMoneyLike) {
                        minorToDouble(parseMoneyMinor(entry.values[f.id]))
                    } else {
                        parseNumberDouble(entry.values[f.id])
                    }
                }
            }
            val computed = linkedMapOf<String, Double>()
            // দুই পাস চালালে একটি ফর্মুলা কলাম অন্য ফর্মুলা কলামকেও রেফার করতে পারবে
            repeat(2) {
                for (ff in formulaFields) {
                    val value = evaluateFormula(ff.formulaExpr, vars)
                    computed[ff.id] = value
                    vars[ff.id] = value
                }
            }

            val rowIncome = incomeIds.sumOf { id ->
                parseMoneyMinor(entry.values[id])
            }
            val rowExpense = expenseIds.sumOf { id ->
                parseMoneyMinor(entry.values[id])
            }
            running += (rowIncome - rowExpense)

            val dueMinor = if (book.dueFormulaFieldId.isNotBlank()) {
                doubleToMinor(computed[book.dueFormulaFieldId] ?: parseNumberDouble(entry.values[book.dueFormulaFieldId]))
                    .coerceAtLeast(0L)
            } else {
                0L
            }

            val isUnpaid = when {
                book.dueFormulaFieldId.isNotBlank() -> dueMinor > 0L
                book.paidFieldId.isNotBlank() -> entry.values[book.paidFieldId] != "true"
                else -> false
            }

            val isLowStock = if (book.balanceMode == LedgerBalanceMode.STOCK_FLOW && book.reorderFieldId.isNotBlank()) {
                val threshold = parseMoneyMinor(entry.values[book.reorderFieldId])
                threshold > 0L && running <= threshold
            } else {
                false
            }

            EvaluatedLedgerRow(
                entry = entry,
                computedNumbers = computed,
                incomeMinor = rowIncome,
                expenseMinor = rowExpense,
                runningBalanceMinor = running,
                dueMinor = dueMinor,
                isLowStock = isLowStock,
                isUnpaid = isUnpaid
            )
        }
    }

    fun summarizeBook(book: LedgerBook, rows: List<EvaluatedLedgerRow> = evaluateRows(book)): LedgerBookSummary {
        val totalIncome = rows.sumOf { it.incomeMinor }
        val totalExpense = rows.sumOf { it.expenseMinor }
        val netChange = totalIncome - totalExpense
        val closing = book.openingBalanceMinor + netChange
        val totalDue = rows.sumOf { it.dueMinor }
        val unpaidCount = rows.count { it.isUnpaid }
        val lowStockCount = if (book.balanceMode == LedgerBalanceMode.STOCK_FLOW && book.reorderFieldId.isNotBlank()) {
            val minThreshold = rows.mapNotNull {
                val t = parseMoneyMinor(it.entry.values[book.reorderFieldId])
                if (t > 0L) t else null
            }.maxOrNull() ?: 0L
            if (minThreshold > 0L && closing <= minThreshold) 1 else 0
        } else 0

        val fieldTotals = linkedMapOf<String, Double>()
        val fieldAverages = linkedMapOf<String, Double>()
        val fieldTrueCounts = linkedMapOf<String, Int>()
        for (f in book.fields) {
            when (f.summaryMode) {
                LedgerSummaryMode.SUM -> {
                    val sum = if (f.type == LedgerFieldType.FORMULA) {
                        rows.sumOf { it.computedNumbers[f.id] ?: 0.0 }
                    } else if (f.type.isMoneyLike) {
                        minorToDouble(rows.sumOf { parseMoneyMinor(it.entry.values[f.id]) })
                    } else {
                        rows.sumOf { parseNumberDouble(it.entry.values[f.id]) }
                    }
                    fieldTotals[f.id] = sum
                }
                LedgerSummaryMode.AVG -> {
                    val nums = rows.map {
                        if (f.type == LedgerFieldType.FORMULA) it.computedNumbers[f.id] ?: 0.0
                        else parseNumberDouble(it.entry.values[f.id])
                    }
                    fieldAverages[f.id] = if (nums.isNotEmpty()) nums.average() else 0.0
                }
                LedgerSummaryMode.COUNT_TRUE -> {
                    fieldTrueCounts[f.id] = rows.count { it.entry.values[f.id] == "true" }
                }
                LedgerSummaryMode.NONE -> Unit
            }
        }

        val catMap = linkedMapOf<String, MutableList<EvaluatedLedgerRow>>()
        val catId = book.categoryFieldId
        for (row in rows) {
            val cat = if (catId.isNotBlank()) {
                row.entry.values[catId]?.trim().orEmpty().ifBlank { "অশ্রেণিকৃত" }
            } else {
                "সাধারণ"
            }
            catMap.getOrPut(cat) { mutableListOf() }.add(row)
        }
        val breakdown = catMap.map { (cat, list) ->
            val inc = list.sumOf { it.incomeMinor }
            val exp = list.sumOf { it.expenseMinor }
            val primaryTotal = when {
                exp > 0L -> exp
                inc > 0L -> inc
                else -> {
                    val firstSumField = book.fields.firstOrNull {
                        it.summaryMode == LedgerSummaryMode.SUM && !it.hidden
                    }
                    if (firstSumField != null) {
                        doubleToMinor(list.sumOf {
                            if (firstSumField.type == LedgerFieldType.FORMULA) it.computedNumbers[firstSumField.id] ?: 0.0
                            else parseNumberDouble(it.entry.values[firstSumField.id])
                        })
                    } else 0L
                }
            }
            CategoryBreakdownItem(
                category = cat,
                incomeMinor = inc,
                expenseMinor = exp,
                totalMinor = primaryTotal,
                count = list.size
            )
        }.sortedByDescending { it.totalMinor }

        return LedgerBookSummary(
            entryCount = rows.size,
            openingBalanceMinor = book.openingBalanceMinor,
            totalIncomeMinor = totalIncome,
            totalExpenseMinor = totalExpense,
            netChangeMinor = netChange,
            closingBalanceMinor = closing,
            totalDueMinor = totalDue,
            unpaidCount = unpaidCount,
            lowStockCount = lowStockCount,
            fieldTotals = fieldTotals,
            fieldAverages = fieldAverages,
            fieldTrueCounts = fieldTrueCounts,
            categoryBreakdown = breakdown
        )
    }

    fun formatCellDisplay(
        book: LedgerBook,
        field: LedgerFieldDef,
        row: EvaluatedLedgerRow,
        studentsById: Map<String, Student>,
        settings: Settings? = null
    ): String {
        val raw = row.entry.values[field.id].orEmpty()
        return when (field.type) {
            LedgerFieldType.FORMULA -> {
                val num = row.computedNumbers[field.id] ?: 0.0
                formatNumberBn(
                    value = num,
                    isMoney = field.isMoneyFormatted,
                    unitLabel = book.unitLabel,
                    suffix = field.suffix
                )
            }
            LedgerFieldType.MONEY, LedgerFieldType.INCOME, LedgerFieldType.EXPENSE -> {
                val minor = parseMoneyMinor(raw)
                if (raw.isBlank() || minor == 0L) "—" else formatMoneyBn(minor, book.unitLabel)
            }
            LedgerFieldType.NUMBER -> {
                if (raw.isBlank()) "—" else formatNumberBn(parseNumberDouble(raw), suffix = field.suffix)
            }
            LedgerFieldType.BOOLEAN -> if (raw == "true") "হ্যাঁ" else "না"
            LedgerFieldType.STUDENT -> {
                val st = studentsById[raw]
                if (st != null) {
                    val clsLbl = settings?.let { classNameBn(st.cls, it) } ?: "শ্রেণি ${toBnDigits(st.cls.toString())}"
                    "${st.name} (রোল ${toBnDigits(st.roll.toString())}, $clsLbl)"
                } else {
                    raw.ifBlank { "—" }
                }
            }
            LedgerFieldType.DATE -> if (raw.isBlank()) "—" else toBnDigits(raw)
            else -> raw.ifBlank { "—" }
        }
    }

    fun exportBookToCsv(
        book: LedgerBook,
        students: List<Student>,
        settings: Settings? = null
    ): String {
        val rows = evaluateRows(book)
        val studentsById = students.associateBy { it.id }
        val fields = book.visibleFields
        val sb = StringBuilder()
        // UTF-8 BOM যাতে Excel / Google Sheets-এ বাংলা ঠিকভাবে দেখায়
        sb.append('\uFEFF')

        val headers = mutableListOf("ক্রমিক")
        headers.addAll(fields.map { it.label })
        if (book.balanceMode != LedgerBalanceMode.NONE) {
            headers.add(if (book.balanceMode == LedgerBalanceMode.STOCK_FLOW) "চলমান স্টক" else "চলমান জের")
        }
        sb.appendLine(headers.joinToString(",") { csvCell(it) })

        rows.forEachIndexed { idx, row ->
            val line = mutableListOf((idx + 1).toString())
            for (f in fields) {
                val text = when (f.type) {
                    LedgerFieldType.FORMULA -> {
                        val v = row.computedNumbers[f.id] ?: 0.0
                        formatAmountRaw(doubleToMinor(v))
                    }
                    LedgerFieldType.MONEY, LedgerFieldType.INCOME, LedgerFieldType.EXPENSE -> {
                        val m = parseMoneyMinor(row.entry.values[f.id])
                        if (m == 0L) "" else formatAmountRaw(m)
                    }
                    LedgerFieldType.STUDENT -> {
                        val st = studentsById[row.entry.values[f.id].orEmpty()]
                        st?.let { "${it.name} (রোল ${it.roll})" } ?: row.entry.values[f.id].orEmpty()
                    }
                    LedgerFieldType.BOOLEAN -> if (row.entry.values[f.id] == "true") "হ্যাঁ" else "না"
                    else -> row.entry.values[f.id].orEmpty()
                }
                line.add(text)
            }
            if (book.balanceMode != LedgerBalanceMode.NONE) {
                line.add(formatAmountRaw(row.runningBalanceMinor))
            }
            sb.appendLine(line.joinToString(",") { csvCell(it) })
        }
        return sb.toString()
    }

    private fun csvCell(raw: String): String {
        val safe = raw.replace("\r", " ").replace("\n", " ")
        return if (safe.contains(',') || safe.contains('"')) {
            "\"${safe.replace("\"", "\"\"")}\""
        } else {
            safe
        }
    }

    private class SafeFormulaParser(
        private val input: String,
        private val variables: Map<String, Double>
    ) {
        private var pos = 0
        private var depth = 0

        fun isAtEnd(): Boolean {
            skipWhitespace()
            return pos >= input.length
        }

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }

        private fun peek(): Char? {
            skipWhitespace()
            return if (pos < input.length) input[pos] else null
        }

        fun parseExpression(): Double {
            if (++depth > 24) throw IllegalArgumentException("too deep")
            var value = parseTerm()
            while (true) {
                when (peek()) {
                    '+' -> { pos++; value += parseTerm() }
                    '-' -> { pos++; value -= parseTerm() }
                    else -> break
                }
            }
            depth--
            return value
        }

        private fun parseTerm(): Double {
            var value = parseFactor()
            while (true) {
                when (peek()) {
                    '*' -> { pos++; value *= parseFactor() }
                    '/' -> {
                        pos++
                        val d = parseFactor()
                        value = if (abs(d) < 1e-9) 0.0 else value / d
                    }
                    '%' -> {
                        pos++
                        val d = parseFactor()
                        value = if (abs(d) < 1e-9) 0.0 else value % d
                    }
                    else -> break
                }
            }
            return value
        }

        private fun parseFactor(): Double {
            return when (peek()) {
                '+' -> { pos++; parseFactor() }
                '-' -> { pos++; -parseFactor() }
                '(' -> {
                    pos++
                    val v = parseExpression()
                    if (peek() != ')') throw IllegalArgumentException("missing )")
                    pos++
                    v
                }
                '{' -> {
                    pos++
                    val start = pos
                    while (pos < input.length && input[pos] != '}') pos++
                    if (pos >= input.length) throw IllegalArgumentException("missing }")
                    val id = input.substring(start, pos).trim()
                    pos++
                    variables[id] ?: 0.0
                }
                else -> {
                    skipWhitespace()
                    if (pos < input.length && input[pos].isLetter()) {
                        parseFunction()
                    } else {
                        parseNumber()
                    }
                }
            }
        }

        private fun parseFunction(): Double {
            val start = pos
            while (pos < input.length && input[pos].isLetter()) pos++
            val name = input.substring(start, pos).lowercase()
            if (peek() != '(') throw IllegalArgumentException("expected (")
            pos++
            val args = mutableListOf<Double>()
            if (peek() != ')') {
                args.add(parseExpression())
                while (peek() == ',') {
                    pos++
                    args.add(parseExpression())
                }
            }
            if (peek() != ')') throw IllegalArgumentException("expected )")
            pos++
            return when (name) {
                "max" -> args.maxOrNull() ?: 0.0
                "min" -> args.minOrNull() ?: 0.0
                "abs" -> abs(args.firstOrNull() ?: 0.0)
                "round" -> (args.firstOrNull() ?: 0.0).roundToLong().toDouble()
                else -> throw IllegalArgumentException("unknown fn: $name")
            }
        }

        private fun parseNumber(): Double {
            skipWhitespace()
            val start = pos
            var hasDot = false
            while (pos < input.length) {
                val c = input[pos]
                if (c.isDigit()) {
                    pos++
                } else if (c == '.' && !hasDot) {
                    hasDot = true
                    pos++
                } else {
                    break
                }
            }
            if (start == pos) throw IllegalArgumentException("expected number")
            return input.substring(start, pos).toDouble()
        }
    }
}
