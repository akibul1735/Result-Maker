package com.kgps.result

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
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
    val totalBudgetMinor: Long,
    val totalActualMinor: Long,
    val unpaidCount: Int,
    val lowStockCount: Int,
    val fieldTotals: Map<String, Double>,
    val fieldAverages: Map<String, Double>,
    val fieldTrueCounts: Map<String, Int>,
    val categoryBreakdown: List<CategoryBreakdownItem>
) {
    val budgetUsedPercent: Int
        get() = if (totalBudgetMinor <= 0L) 0 else ((totalActualMinor * 100.0) / totalBudgetMinor).roundToLong().toInt()
}

/**
 * নিরাপদ ফর্মুলা ও হিসাব ইঞ্জিন (কোনো eval/reflection নেই)।
 * সমর্থিত: +, -, *, /, %, (), {field_id}, min(a,b), max(a,b), abs(a), round(a).
 * টাকা সংক্রান্ত মান Long minor-unit (পয়সা = ×100) এ সংরক্ষণ ও যোগ-বিয়োগ করা হয়।
 */
object LedgerEngine {

    private val BN_DIGITS = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    private val BN_0_99 = arrayOf(
        "শূন্য", "এক", "দুই", "তিন", "চার", "পাঁচ", "ছয়", "সাত", "আট", "নয়",
        "দশ", "এগারো", "বারো", "তেরো", "চৌদ্দ", "পনেরো", "ষোলো", "সতেরো", "আঠারো", "উনিশ",
        "বিশ", "একুশ", "বাইশ", "তেইশ", "চব্বিশ", "পঁচিশ", "ছাব্বিশ", "সাতাশ", "আটাশ", "ঊনত্রিশ",
        "ত্রিশ", "একত্রিশ", "বত্রিশ", "তেত্রিশ", "চৌত্রিশ", "পঁয়ত্রিশ", "ছত্রিশ", "সাঁইত্রিশ", "আটত্রিশ", "ঊনচল্লিশ",
        "চল্লিশ", "একচল্লিশ", "বিয়াল্লিশ", "তেতাল্লিশ", "চুয়াল্লিশ", "পঁয়তাল্লিশ", "ছেচল্লিশ", "সাতচল্লিশ", "আটচল্লিশ", "ঊনপঞ্চাশ",
        "পঞ্চাশ", "একান্ন", "বায়ান্ন", "তিপ্পান্ন", "চুয়ান্ন", "পঞ্চান্ন", "ছাপ্পান্ন", "সাতান্ন", "আটান্ন", "ঊনষাট",
        "ষাট", "একষট্টি", "বাষট্টি", "তেষট্টি", "চৌষট্টি", "পঁয়ষট্টি", "ছেষট্টি", "সাতষট্টি", "আটষট্টি", "ঊনসত্তর",
        "সত্তর", "একাত্তর", "বাহাত্তর", "তিয়াত্তর", "চুয়াত্তর", "পঁচাত্তর", "ছিয়াত্তর", "সাতাত্তর", "আটাত্তর", "ঊনআশি",
        "আশি", "একাশি", "বিরাশি", "তিরাশি", "চুরাশি", "পঁচাশি", "ছিয়াশি", "সাতাশি", "আটাশি", "ঊননব্বই",
        "নব্বই", "একানব্বই", "বিরানব্বই", "তিরানব্বই", "চুরানব্বই", "পঁচানব্বই", "ছিয়ানব্বই", "সাতানব্বই", "আটানব্বই", "নিরানব্বই"
    )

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

    /**
     * ইনলাইন ক্যালকুলেটর: "500+320" বা "৫০০*৩-১০০" মূল্যায়ন করে।
     * কোনো অপারেটর না থাকলে null রিটার্ন করে যাতে সাধারণ ইনপুটে UI ক্লিন থাকে।
     */
    fun tryEvaluateInlineCalc(raw: String): Double? {
        val clean = normalizeDigits(raw)
            .replace(",", "")
            .replace("৳", "")
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .trim()
        if (clean.isEmpty()) return null
        val hasOp = clean.drop(1).any { it == '+' || it == '-' || it == '*' || it == '/' || it == '(' || it == ')' }
        if (!hasOp) return null
        return runCatching {
            val p = SafeFormulaParser(clean, emptyMap())
            val res = p.parseExpression()
            if (p.isAtEnd() && res.isFinite()) res else null
        }.getOrNull()
    }

    fun parseNumberDouble(raw: String?): Double {
        if (raw.isNullOrBlank()) return 0.0
        val inline = tryEvaluateInlineCalc(raw)
        if (inline != null) return inline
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
     * বাংলাদেশি কোটি/লক্ষ/হাজার/শত পদ্ধতিতে বাংলা কথায় টাকা।
     */
    fun amountInWordsBn(minor: Long, unitLabel: String = "৳"): String {
        val isMoney = unitLabel == "৳"
        val neg = minor < 0L
        val absMinor = abs(minor)
        val whole = absMinor / 100L
        val poisha = (absMinor % 100L).toInt()
        if (whole == 0L && poisha == 0) {
            return if (isMoney) "শূন্য টাকা মাত্র" else "শূন্য $unitLabel"
        }
        val parts = mutableListOf<String>()
        if (neg) parts.add("ঋণাত্মক")
        if (whole > 0L) {
            parts.add(integerToWordsBn(whole))
            parts.add(if (isMoney) "টাকা" else unitLabel)
        }
        if (poisha > 0 && isMoney) {
            parts.add(BN_0_99[poisha])
            parts.add("পয়সা")
        }
        if (isMoney) parts.add("মাত্র")
        return parts.joinToString(" ")
    }

    private fun integerToWordsBn(n: Long): String {
        if (n == 0L) return ""
        if (n < 100L) return BN_0_99[n.toInt()]
        val parts = mutableListOf<String>()
        val crore = n / 10_000_000L
        var rem = n % 10_000_000L
        if (crore > 0L) parts.add("${integerToWordsBn(crore)} কোটি")
        val lakh = rem / 100_000L
        rem %= 100_000L
        if (lakh > 0L) parts.add("${BN_0_99[lakh.toInt()]} লক্ষ")
        val thousand = rem / 1_000L
        rem %= 1_000L
        if (thousand > 0L) parts.add("${BN_0_99[thousand.toInt()]} হাজার")
        val hundred = rem / 100L
        rem %= 100L
        if (hundred > 0L) parts.add("${BN_0_99[hundred.toInt()]} শত")
        if (rem > 0L) parts.add(BN_0_99[rem.toInt()])
        return parts.joinToString(" ")
    }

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
        for (m in refRegex.findAll(expr)) {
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

    fun resolveDateRange(
        preset: LedgerDatePreset,
        customStart: String = "",
        customEnd: String = "",
        nowMs: Long = System.currentTimeMillis()
    ): Pair<String, String>? {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        return when (preset) {
            LedgerDatePreset.ALL -> null
            LedgerDatePreset.THIS_MONTH -> {
                val start = (cal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
                val end = (cal.clone() as Calendar).apply {
                    set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
                }
                fmt.format(start.time) to fmt.format(end.time)
            }
            LedgerDatePreset.LAST_MONTH -> {
                val start = (cal.clone() as Calendar).apply {
                    add(Calendar.MONTH, -1)
                    set(Calendar.DAY_OF_MONTH, 1)
                }
                val end = (start.clone() as Calendar).apply {
                    set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
                }
                fmt.format(start.time) to fmt.format(end.time)
            }
            LedgerDatePreset.FISCAL_YEAR -> {
                // বাংলাদেশ অর্থবছর: জুলাই ১ – জুন ৩০
                val year = cal.get(Calendar.YEAR)
                val month = cal.get(Calendar.MONTH) // 0=Jan..6=July
                val startYear = if (month >= Calendar.JULY) year else year - 1
                "$startYear-07-01" to "${startYear + 1}-06-30"
            }
            LedgerDatePreset.CUSTOM -> {
                val s = normalizeDigits(customStart).trim().ifBlank { "0000-01-01" }
                val e = normalizeDigits(customEnd).trim().ifBlank { "9999-12-31" }
                s to e
            }
        }
    }

    fun filterBookByDateRange(book: LedgerBook, range: Pair<String, String>?): LedgerBook {
        if (range == null || book.dateFieldId.isBlank()) return book
        val (start, end) = range
        val filtered = book.entries.filter { entry ->
            val d = normalizeDigits(entry.values[book.dateFieldId].orEmpty()).trim()
            if (d.isBlank()) false else d in start..end
        }
        return book.copy(entries = filtered)
    }

    fun buildRolloverBookForNextYear(
        source: LedgerBook,
        nextYear: String
    ): LedgerBook {
        val summary = summarizeBook(source)
        val now = System.currentTimeMillis()
        return source.copy(
            id = "bk_${UUID.randomUUID().toString().replace("-", "").take(10)}",
            title = "${source.title.replace(source.academicYear, "").trim()} ($nextYear)",
            academicYear = nextYear,
            openingBalanceMinor = if (source.balanceMode != LedgerBalanceMode.NONE) summary.closingBalanceMinor else 0L,
            entries = emptyList(),
            locked = false,
            archived = false,
            createdAtMs = now,
            updatedAtMs = now
        )
    }

    fun buildReminderMessageBn(
        schoolName: String,
        bookTitle: String,
        personName: String,
        paidMinor: Long,
        dueMinor: Long,
        unitLabel: String = "৳"
    ): String = buildString {
        appendLine("আসসালামু আলাইকুম,")
        appendLine("$schoolName — $bookTitle")
        if (personName.isNotBlank()) appendLine("নাম: $personName")
        appendLine("জমা: ${formatMoneyBn(paidMinor, unitLabel)}")
        if (dueMinor > 0L) {
            appendLine("বাকি: ${formatMoneyBn(dueMinor, unitLabel)}")
            append("বাকি টাকা পরিশোধ করার জন্য বিনীত অনুরোধ রইল। ধন্যবাদ।")
        } else {
            append("সম্পূর্ণ পরিশোধিত। ধন্যবাদ।")
        }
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
            repeat(2) {
                for (ff in formulaFields) {
                    val value = evaluateFormula(ff.formulaExpr, vars)
                    computed[ff.id] = value
                    vars[ff.id] = value
                }
            }

            val rowIncome = incomeIds.sumOf { id -> parseMoneyMinor(entry.values[id]) }
            val rowExpense = expenseIds.sumOf { id -> parseMoneyMinor(entry.values[id]) }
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
        val totalBudget = if (book.budgetFieldId.isNotBlank()) {
            rows.sumOf { parseMoneyMinor(it.entry.values[book.budgetFieldId]) }
        } else 0L
        val totalActual = if (book.actualFieldId.isNotBlank()) {
            rows.sumOf { parseMoneyMinor(it.entry.values[book.actualFieldId]) }
        } else 0L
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
            totalBudgetMinor = totalBudget,
            totalActualMinor = totalActual,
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
        settings: Settings? = null,
        teachersById: Map<String, LinkedTeacherOption> = emptyMap()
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
            LedgerFieldType.TEACHER, LedgerFieldType.STAFF -> {
                val tc = teachersById[raw]
                if (tc != null) {
                    if (tc.designation.isNotBlank()) "${tc.name} (${tc.designation})" else tc.name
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
        settings: Settings? = null,
        teachers: List<LinkedTeacherOption> = emptyList()
    ): String {
        val rows = evaluateRows(book)
        val studentsById = students.associateBy { it.id }
        val teachersById = teachers.associateBy { it.id }
        val fields = book.visibleFields
        val sb = StringBuilder()
        sb.append('\uFEFF')

        val headers = mutableListOf("ক্রমিক")
        headers.addAll(fields.map { it.label })
        if (book.balanceMode != LedgerBalanceMode.NONE) {
            headers.add(if (book.balanceMode == LedgerBalanceMode.STOCK_FLOW) "চলমান স্টক" else "চলমান জের")
        }
        headers.add("কিস্তি সংখ্যা")
        headers.add("রসিদ ছবি")
        sb.appendLine(headers.joinToString(",") { csvCell(it) })

        rows.forEachIndexed { idx, row ->
            val line = mutableListOf((idx + 1).toString())
            for (f in fields) {
                val text = when (f.type) {
                    LedgerFieldType.FORMULA -> formatAmountRaw(doubleToMinor(row.computedNumbers[f.id] ?: 0.0))
                    LedgerFieldType.MONEY, LedgerFieldType.INCOME, LedgerFieldType.EXPENSE -> {
                        val m = parseMoneyMinor(row.entry.values[f.id])
                        if (m == 0L) "" else formatAmountRaw(m)
                    }
                    LedgerFieldType.STUDENT -> {
                        val st = studentsById[row.entry.values[f.id].orEmpty()]
                        st?.let { "${it.name} (রোল ${it.roll})" } ?: row.entry.values[f.id].orEmpty()
                    }
                    LedgerFieldType.TEACHER, LedgerFieldType.STAFF -> {
                        val tc = teachersById[row.entry.values[f.id].orEmpty()]
                        tc?.let { if (it.designation.isNotBlank()) "${it.name} (${it.designation})" else it.name }
                            ?: row.entry.values[f.id].orEmpty()
                    }
                    LedgerFieldType.BOOLEAN -> if (row.entry.values[f.id] == "true") "হ্যাঁ" else "না"
                    else -> row.entry.values[f.id].orEmpty()
                }
                line.add(text)
            }
            if (book.balanceMode != LedgerBalanceMode.NONE) {
                line.add(formatAmountRaw(row.runningBalanceMinor))
            }
            line.add(row.entry.installments.size.toString())
            line.add(row.entry.receiptPaths.size.toString())
            sb.appendLine(line.joinToString(",") { csvCell(it) })
        }
        return sb.toString()
    }

    private fun csvCell(raw: String): String {
        val safe = raw.replace("\r", " ").replace("\n", " ")
        return if (safe.contains(',') || safe.contains('"')) {
            "\"${safe.replace("\"", "\"\"")}\""
        } else safe
    }

    val BANGLA_MONTHS = listOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )

    fun currentBanglaMonthName(nowMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        return BANGLA_MONTHS.getOrElse(cal.get(Calendar.MONTH)) { "জানুয়ারি" }
    }

    fun nextBanglaMonthName(currentLabel: String): String {
        val idx = BANGLA_MONTHS.indexOfFirst { currentLabel.trim().startsWith(it) }
        return if (idx >= 0) BANGLA_MONTHS[(idx + 1) % 12] else currentBanglaMonthName()
    }

    /**
     * মোট বিল সবার মাঝে ভাগ করে — বিলদাতার (যেমন হেড ম্যাডাম) জন্য আলাদা/বেশি ভাগ রাখা যাবে।
     * উদাহরণ: মোট ৫০০, ম্যাডাম ৮০, বাকি ৭ জন = (৫০০ - ৮০) / ৭ = ৬০ করে।
     * দশমিক/ভাগশেষ থাকলে তা বিলদাতার সারিতে সমন্বয় করে মোট EXACT রাখা হয়।
     */
    fun splitSharedBill(
        rows: List<SharedBillMemberRow>,
        totalBillMinor: Long,
        payerRowId: String?,
        customPayerShareMinor: Long?
    ): List<SharedBillMemberRow> {
        if (rows.isEmpty() || totalBillMinor <= 0L) return rows
        val payerIndex = if (!payerRowId.isNullOrBlank()) rows.indexOfFirst { it.id == payerRowId } else -1
        if (payerIndex >= 0 && customPayerShareMinor != null && customPayerShareMinor >= 0L && rows.size > 1) {
            val remaining = (totalBillMinor - customPayerShareMinor).coerceAtLeast(0L)
            val otherCount = rows.size - 1
            // পূর্ণ টাকায় ভাগ করলে দেখতে সুন্দর হয় (যেমন ৬০, ৬০, ৬০); পয়সা থাকলে তাও ঠিক থাকে
            val eachWhole = (remaining / 100L) / otherCount
            val exactWholeCheck = eachWhole * otherCount * 100L == remaining
            val eachShare = if (exactWholeCheck) eachWhole * 100L else remaining / otherCount
            val totalOthers = eachShare * otherCount
            val payerShare = totalBillMinor - totalOthers
            return rows.mapIndexed { idx, row ->
                row.copy(shareMinor = if (idx == payerIndex) payerShare else eachShare)
            }
        }
        val count = rows.size
        val eachWhole = (totalBillMinor / 100L) / count
        val exactWholeCheck = eachWhole * count * 100L == totalBillMinor
        val eachShare = if (exactWholeCheck) eachWhole * 100L else totalBillMinor / count
        val remainder = totalBillMinor - eachShare * count
        val adjustIdx = if (payerIndex >= 0) payerIndex else 0
        return rows.mapIndexed { idx, row ->
            row.copy(shareMinor = if (idx == adjustIdx) eachShare + remainder else eachShare)
        }
    }

    /**
     * আগের মাসের 'নতুন ব্যালান্স' কে নতুন মাসের 'আগের ব্যালান্স' হিসেবে নিয়ে নতুন মাস তৈরি করে।
     * বিলদাতা, মোট বিল এবং সবার ভাগের পরিমাণ (যেমন ম্যাডাম ৮০, বাকিরা ৬০) বহাল থাকে।
     */
    fun rolloverSharedBillNextMonth(
        source: SharedBillMonth,
        nextMonthLabel: String = nextBanglaMonthName(source.monthLabel),
        dateLabel: String = LedgerTemplates.todayIso()
    ): SharedBillMonth = SharedBillMonth(
        monthLabel = nextMonthLabel,
        dateLabel = dateLabel,
        payerName = source.payerName,
        payerPersonId = source.payerPersonId,
        totalBillMinor = source.totalBillMinor,
        settledToPayerMinor = 0L,
        autoSettleToCollected = source.autoSettleToCollected,
        note = "",
        rows = source.rows.map { r ->
            SharedBillMemberRow(
                personId = r.personId,
                name = r.name,
                prevBalanceMinor = r.newBalanceMinor,
                paidMinor = 0L,
                shareMinor = r.shareMinor
            )
        }
    )

    fun exportSharedBillCsv(book: LedgerBook, month: SharedBillMonth): String {
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.appendLine("${csvCell(book.title)},${csvCell(month.monthLabel)},${csvCell(month.dateLabel)}")
        sb.appendLine(listOf("নাম", "আগের ব্যালান্স", "এই মাসে দিয়েছি", "এই মাসের ভাগ", "নতুন ব্যালান্স").joinToString(",") { csvCell(it) })
        month.rows.forEach { r ->
            sb.appendLine(
                listOf(
                    r.name,
                    formatAmountRaw(r.prevBalanceMinor),
                    if (r.paidMinor == 0L) "" else formatAmountRaw(r.paidMinor),
                    if (r.shareMinor == 0L) "" else formatAmountRaw(r.shareMinor),
                    formatAmountRaw(r.newBalanceMinor)
                ).joinToString(",") { csvCell(it) }
            )
        }
        sb.appendLine(
            listOf(
                "মোট",
                formatAmountRaw(month.totalPrevBalanceMinor),
                formatAmountRaw(month.totalPaidMinor),
                formatAmountRaw(month.totalShareMinor),
                formatAmountRaw(month.totalNewBalanceMinor)
            ).joinToString(",") { csvCell(it) }
        )
        sb.appendLine(
            listOf(
                "To ${month.payerName}",
                "",
                formatAmountRaw(month.effectiveSettledToPayerMinor),
                "দেয়া বাকি",
                formatAmountRaw(month.remainingToPayerMinor)
            ).joinToString(",") { csvCell(it) }
        )
        return sb.toString()
    }

    fun buildSharedBillReminderBn(
        schoolName: String,
        bookTitle: String,
        month: SharedBillMonth,
        member: SharedBillMemberRow,
        unitLabel: String = "৳"
    ): String = buildString {
        appendLine("আসসালামু আলাইকুম,")
        appendLine("$schoolName — $bookTitle (${month.monthLabel})")
        appendLine("নাম: ${member.name}")
        appendLine("আগের ব্যালান্স: ${formatMoneyBn(member.prevBalanceMinor, unitLabel)}")
        appendLine("এই মাসের ভাগ: ${formatMoneyBn(member.shareMinor, unitLabel)}")
        appendLine("এই মাসে দিয়েছেন: ${formatMoneyBn(member.paidMinor, unitLabel)}")
        if (member.newBalanceMinor < 0L) {
            appendLine("বর্তমান বাকি: ${formatMoneyBn(-member.newBalanceMinor, unitLabel)}")
            append("বিল পরিশোধকারী (${month.payerName}) কে বাকি টাকা পরিশোধ করার অনুরোধ রইল। ধন্যবাদ।")
        } else {
            append("নতুন ব্যালান্স: ${formatMoneyBn(member.newBalanceMinor, unitLabel)}। ধন্যবাদ।")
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
                    if (pos < input.length && input[pos].isLetter()) parseFunction() else parseNumber()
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
                if (c.isDigit()) pos++
                else if (c == '.' && !hasDot) { hasDot = true; pos++ }
                else break
            }
            if (start == pos) throw IllegalArgumentException("expected number")
            return input.substring(start, pos).toDouble()
        }
    }
}
