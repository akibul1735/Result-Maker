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
}
