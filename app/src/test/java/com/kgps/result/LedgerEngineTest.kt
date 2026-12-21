package com.kgps.result

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LedgerEngineTest {

    @Test
    fun safeFormulaParserHandlesPrecedenceAndDivisionByZero() {
        val vars = mapOf("a" to 10.0, "b" to 5.0, "c" to 0.0)
        assertEquals(20.0, LedgerEngine.evaluateFormula("{a} + {b} * 2", vars), 0.001)
        assertEquals(30.0, LedgerEngine.evaluateFormula("({a} + {b}) * 2", vars), 0.001)
        assertEquals(0.0, LedgerEngine.evaluateFormula("{a} / {c}", vars), 0.001)
        assertEquals(0.0, LedgerEngine.evaluateFormula("max(0, {b} - {a})", vars), 0.001)
        assertEquals(15.0, LedgerEngine.evaluateFormula("১0 + ৫", vars), 0.001)
    }

    @Test
    fun validateFormulaRejectsUnknownFieldOrBadSyntax() {
        val valid = setOf("qty", "rate")
        assertNull(LedgerEngine.validateFormula("{qty} * {rate}", valid))
        assertNotNull(LedgerEngine.validateFormula("{unknown} + 1", valid))
        assertNotNull(LedgerEngine.validateFormula("({qty} + 1", valid))
    }

    @Test
    fun slipCashbookComputesAccurateRunningBalanceAndTotals() {
        val book = LedgerTemplates.createBookFromTemplate(
            kind = LedgerTemplateKind.SLIP_CASHBOOK,
            openingBalanceMinor = LedgerEngine.parseMoneyMinor("5000")
        ).copy(
            entries = listOf(
                LedgerEntry(
                    id = "e1",
                    values = mapOf("date" to "2026-01-10", "particulars" to "স্লিপ অনুদান", "category" to "সরকারি স্লিপ অনুদান", "income" to "20000"),
                    createdAtMs = 1L
                ),
                LedgerEntry(
                    id = "e2",
                    values = mapOf("date" to "2026-01-12", "particulars" to "হোয়াইটবোর্ড", "category" to "শিক্ষা উপকরণ", "expense" to "3500.50"),
                    createdAtMs = 2L
                )
            )
        )
        val rows = LedgerEngine.evaluateRows(book)
        val summary = LedgerEngine.summarizeBook(book, rows)
        assertEquals(2500000L, rows[0].runningBalanceMinor)
        assertEquals(2149950L, rows[1].runningBalanceMinor)
        assertEquals(2000000L, summary.totalIncomeMinor)
        assertEquals(350050L, summary.totalExpenseMinor)
        assertEquals(2149950L, summary.closingBalanceMinor)
    }

    @Test
    fun studentFeeTemplateComputesDueAndUnpaidCount() {
        val book = LedgerTemplates.createBookFromTemplate(LedgerTemplateKind.STUDENT_FEE).copy(
            entries = listOf(
                LedgerEntry(
                    id = "s1",
                    values = mapOf("student" to "st1", "total_fee" to "500", "discount" to "100", "paid" to "250"),
                    createdAtMs = 1L
                ),
                LedgerEntry(
                    id = "s2",
                    values = mapOf("student" to "st2", "total_fee" to "500", "discount" to "0", "paid" to "500"),
                    createdAtMs = 2L
                )
            )
        )
        val summary = LedgerEngine.summarizeBook(book)
        assertEquals(15000L, summary.totalDueMinor)
        assertEquals(1, summary.unpaidCount)
    }

    @Test
    fun jsonRoundTripPreservesAllTemplateBooks() {
        LedgerTemplateKind.entries.forEach { kind ->
            val original = LedgerTemplates.createBookFromTemplate(kind)
            val parsed = LedgerBook.fromJsonObject(original.toJsonObject())
            assertEquals(original.templateKind, parsed.templateKind)
            assertEquals(original.fields.size, parsed.fields.size)
            assertTrue(parsed.title.isNotBlank())
        }
    }

    @Test
    fun banglaMoneyFormattingUsesCroreLakhGrouping() {
        assertEquals("৳১,২৫,০০০", LedgerEngine.formatMoneyBn(12500000L))
        assertEquals("−৳৩,৫০০.৫০", LedgerEngine.formatMoneyBn(-350050L))
    }

    @Test
    fun inlineCalculatorParsesEnglishAndBanglaExpressions() {
        assertEquals(820.0, LedgerEngine.tryEvaluateInlineCalc("500+320")!!, 0.001)
        assertEquals(1400.0, LedgerEngine.tryEvaluateInlineCalc("৫০০×৩−১০০")!!, 0.001)
        assertNull(LedgerEngine.tryEvaluateInlineCalc("500"))
        assertEquals(82000L, LedgerEngine.parseMoneyMinor("500+320"))
    }

    @Test
    fun amountInWordsBnUsesCroreLakhThousand() {
        assertEquals("শূন্য টাকা মাত্র", LedgerEngine.amountInWordsBn(0L))
        assertEquals("এক লক্ষ পঁচিশ হাজার টাকা মাত্র", LedgerEngine.amountInWordsBn(12500000L))
        assertEquals("পাঁচ শত টাকা পঞ্চাশ পয়সা মাত্র", LedgerEngine.amountInWordsBn(50050L))
    }

    @Test
    fun fiscalYearAndDateRangeFilteringWorkAccurately() {
        val calJul = java.util.Calendar.getInstance().apply { set(2026, java.util.Calendar.JULY, 15) }
        assertEquals("2026-07-01" to "2027-06-30", LedgerEngine.resolveDateRange(LedgerDatePreset.FISCAL_YEAR, nowMs = calJul.timeInMillis))

        val calMar = java.util.Calendar.getInstance().apply { set(2026, java.util.Calendar.MARCH, 10) }
        assertEquals("2025-07-01" to "2026-06-30", LedgerEngine.resolveDateRange(LedgerDatePreset.FISCAL_YEAR, nowMs = calMar.timeInMillis))

        val book = LedgerTemplates.createBookFromTemplate(LedgerTemplateKind.SLIP_CASHBOOK).copy(
            entries = listOf(
                LedgerEntry(id = "e1", values = mapOf("date" to "2026-01-10", "income" to "100")),
                LedgerEntry(id = "e2", values = mapOf("date" to "2026-08-15", "income" to "200"))
            )
        )
        val filtered = LedgerEngine.filterBookByDateRange(book, "2026-07-01" to "2027-06-30")
        assertEquals(1, filtered.entries.size)
        assertEquals("e2", filtered.entries.first().id)
    }

    @Test
    fun yearRolloverCarriesClosingBalanceToNewBook() {
        val source = LedgerTemplates.createBookFromTemplate(
            kind = LedgerTemplateKind.SLIP_CASHBOOK,
            academicYear = "২০২৬",
            openingBalanceMinor = 50000L
        ).copy(
            entries = listOf(
                LedgerEntry(id = "e1", values = mapOf("date" to "2026-02-01", "income" to "1000", "expense" to "200"))
            )
        )
        val next = LedgerEngine.buildRolloverBookForNextYear(source, "২০২৭")
        assertEquals("২০২৭", next.academicYear)
        assertEquals(130000L, next.openingBalanceMinor)
        assertTrue(next.entries.isEmpty())
    }

    @Test
    fun staffLinkingAndV2DatabaseJsonRoundTrip() {
        val staff = LedgerStaffMember(id = "stf_1", name = "করিম মিয়া", designation = "দপ্তরি", mobile = "01711000000")
        val ins = LedgerInstallment(id = "ins_1", date = "2026-05-01", amountMinor = 25000L, method = "বিকাশ", note = "১ম কিস্তি")
        val entry = LedgerEntry(
            id = "e1",
            values = mapOf("person" to "stf_1", "qty" to "2", "rate" to "300"),
            receiptPaths = listOf("/tmp/r1.jpg"),
            installments = listOf(ins)
        )
        val book = LedgerTemplates.createBookFromTemplate(LedgerTemplateKind.HONORARIUM_BILL).copy(entries = listOf(entry))
        val db = LedgerDatabase(books = listOf(book), staffMembers = listOf(staff))
        val parsed = LedgerDatabase.fromJsonObject(db.toJsonObject())

        assertEquals(1, parsed.staffMembers.size)
        assertEquals("করিম মিয়া", parsed.staffMembers.first().name)
        assertEquals(listOf("/tmp/r1.jpg"), parsed.books.first().entries.first().receiptPaths)
        assertEquals(25000L, parsed.books.first().entries.first().installments.first().amountMinor)

        val row = LedgerEngine.evaluateRows(parsed.books.first()).first()
        val personField = parsed.books.first().fields.first { it.type == LedgerFieldType.TEACHER }
        val formatted = LedgerEngine.formatCellDisplay(
            book = parsed.books.first(),
            field = personField,
            row = row,
            studentsById = emptyMap(),
            teachersById = mapOf("stf_1" to LinkedTeacherOption("stf_1", "করিম মিয়া", "দপ্তরি", "01711000000", isStaffOrOfficial = true))
        )
        assertEquals("করিম মিয়া (দপ্তরি)", formatted)
    }
}
