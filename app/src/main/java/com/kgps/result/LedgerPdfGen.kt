package com.kgps.result

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * ইউনিভার্সাল হিসাব খাতার জন্য প্রিন্ট/অডিট-রেডি PDF ও CSV/JSON শেয়ার হেল্পার।
 * ৬টির বেশি কলাম থাকলে স্বয়ংক্রিয়ভাবে Landscape (A4) লেআউট ব্যবহার করে।
 */
object LedgerPdfGen {

    private const val INK = 0xFF0F172A.toInt()
    private const val MUTED = 0xFF475569.toInt()
    private const val BORDER = 0xFFCBD5E1.toInt()
    private const val HEADER_BG = 0xFF0F766E.toInt()
    private const val ZEBRA_BG = 0xFFF8FAFC.toInt()
    private const val SUMMARY_BG = 0xFFF0FDFA.toInt()

    fun generateBookPdf(
        ctx: Context,
        book: LedgerBook,
        students: List<Student>,
        settings: Settings
    ): File {
        val rows = LedgerEngine.evaluateRows(book)
        val summary = LedgerEngine.summarizeBook(book, rows)
        val studentsById = students.associateBy { it.id }
        val fields = book.visibleFields
        val showBalance = book.balanceMode != LedgerBalanceMode.NONE
        val totalCols = 1 + fields.size + if (showBalance) 1 else 0
        val isLandscape = totalCols >= 7

        val pageW = if (isLandscape) 842 else 595
        val pageH = if (isLandscape) 595 else 842
        val marginX = 28f
        val marginTop = 28f
        val marginBottom = 42f
        val contentW = pageW - marginX * 2f

        val bnFont = settings.pdfFont.ifBlank { "noto_serif" }
        val regularTf = PdfGen.resolveTypeface(ctx, bnFont, bold = false)
        val boldTf = PdfGen.resolveTypeface(ctx, bnFont, bold = true)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTf; textSize = 13.5f; color = INK; textAlign = Paint.Align.CENTER
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = regularTf; textSize = 8.6f; color = MUTED; textAlign = Paint.Align.CENTER
        }
        val kpiLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = regularTf; textSize = 7.4f; color = MUTED; textAlign = Paint.Align.CENTER
        }
        val kpiValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTf; textSize = 9.5f; color = HEADER_BG; textAlign = Paint.Align.CENTER
        }
        val hdrPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTf; textSize = 7.4f; color = Color.WHITE
        }
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = regularTf; textSize = 7.1f; color = INK
        }
        val totalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTf; textSize = 7.3f; color = INK
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BORDER; style = Paint.Style.STROKE; strokeWidth = 0.6f
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        // কলাম প্রস্থ হিসাব (ওয়েট-ভিত্তিক)
        val weights = mutableListOf(0.55f) // ক্রমিক
        for (f in fields) {
            weights.add(
                when (f.type) {
                    LedgerFieldType.TEXT, LedgerFieldType.STUDENT -> 1.8f
                    LedgerFieldType.DATE -> 0.95f
                    LedgerFieldType.BOOLEAN -> 0.72f
                    LedgerFieldType.CATEGORY -> 1.15f
                    else -> 1.0f
                }
            )
        }
        if (showBalance) weights.add(1.1f)
        val weightSum = weights.sum().coerceAtLeast(1f)
        val colWidths = weights.map { contentW * (it / weightSum) }

        val headers = mutableListOf("ক্র.")
        headers.addAll(fields.map { it.label })
        if (showBalance) {
            headers.add(if (book.balanceMode == LedgerBalanceMode.STOCK_FLOW) "চলমান স্টক" else "চলমান জের")
        }

        val doc = PdfDocument()
        var pageNum = 0
        var page: PdfDocument.Page? = null
        var canvas: Canvas? = null
        var y = 0f

        fun drawHeaderBlock(c: Canvas, isFirstPage: Boolean) {
            y = marginTop
            val schoolName = settings.school.trim().ifBlank { "বিদ্যালয়ের ব্যক্তিগত হিসাব খাতা" }
            c.drawText(schoolName, pageW / 2f, y + 12f, titlePaint)
            y += 16f
            val dateStr = LedgerEngine.toBnDigits(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()))
            c.drawText(
                "${book.title}  ·  শিক্ষাবর্ষ: ${book.academicYear}  ·  প্রিন্ট তারিখ: $dateStr",
                pageW / 2f, y + 9f, subPaint
            )
            y += 15f

            if (isFirstPage) {
                // সারাংশ KPI কার্ড সারি
                val kpis = buildList {
                    if (book.balanceMode != LedgerBalanceMode.NONE) {
                        add("প্রারম্ভিক" to LedgerEngine.formatMoneyBn(summary.openingBalanceMinor, book.unitLabel))
                    }
                    if (summary.totalIncomeMinor > 0L || book.incomeFieldId.isNotBlank()) {
                        add(
                            (if (book.balanceMode == LedgerBalanceMode.STOCK_FLOW) "মোট গ্রহণ" else "মোট জমা") to
                                LedgerEngine.formatMoneyBn(summary.totalIncomeMinor, book.unitLabel)
                        )
                    }
                    if (summary.totalExpenseMinor > 0L || book.expenseFieldId.isNotBlank()) {
                        add(
                            (if (book.balanceMode == LedgerBalanceMode.STOCK_FLOW) "মোট বিতরণ" else "মোট খরচ") to
                                LedgerEngine.formatMoneyBn(summary.totalExpenseMinor, book.unitLabel)
                        )
                    }
                    if (book.balanceMode != LedgerBalanceMode.NONE) {
                        add(
                            (if (book.balanceMode == LedgerBalanceMode.STOCK_FLOW) "বর্তমান স্টক" else "সমাপনী জের") to
                                LedgerEngine.formatMoneyBn(summary.closingBalanceMinor, book.unitLabel)
                        )
                    }
                    if (book.dueFormulaFieldId.isNotBlank()) {
                        add("মোট বাকি" to LedgerEngine.formatMoneyBn(summary.totalDueMinor, book.unitLabel))
                    }
                    add("এন্ট্রি" to LedgerEngine.toBnDigits(summary.entryCount.toString()))
                }
                val boxH = 30f
                val gap = 6f
                val boxW = (contentW - gap * (kpis.size - 1)) / kpis.size.coerceAtLeast(1)
                kpis.forEachIndexed { i, (lbl, valTxt) ->
                    val left = marginX + i * (boxW + gap)
                    val rect = RectF(left, y, left + boxW, y + boxH)
                    fillPaint.color = SUMMARY_BG
                    c.drawRoundRect(rect, 5f, 5f, fillPaint)
                    c.drawRoundRect(rect, 5f, 5f, borderPaint)
                    c.drawText(lbl, left + boxW / 2f, y + 11f, kpiLabelPaint)
                    c.drawText(valTxt, left + boxW / 2f, y + 23f, kpiValPaint)
                }
                y += boxH + 10f
            }
        }

        fun drawTableHeader(c: Canvas) {
            val h = 21f
            fillPaint.color = HEADER_BG
            c.drawRect(marginX, y, marginX + contentW, y + h, fillPaint)
            var x = marginX
            headers.forEachIndexed { i, title ->
                val cw = colWidths[i]
                hdrPaint.textAlign = if (i == 0) Paint.Align.CENTER else Paint.Align.LEFT
                val tx = if (i == 0) x + cw / 2f else x + 3f
                c.drawText(ellipsize(title, hdrPaint, cw - 6f), tx, y + 13.5f, hdrPaint)
                c.drawLine(x, y, x, y + h, borderPaint)
                x += cw
            }
            c.drawLine(marginX + contentW, y, marginX + contentW, y + h, borderPaint)
            c.drawRect(marginX, y, marginX + contentW, y + h, borderPaint)
            y += h
        }

        fun startPage(isFirst: Boolean) {
            page?.let { doc.finishPage(it) }
            pageNum++
            val info = PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create()
            page = doc.startPage(info)
            canvas = page!!.canvas
            drawHeaderBlock(canvas!!, isFirst)
            drawTableHeader(canvas!!)
        }

        startPage(isFirst = true)

        val rowH = 18.5f
        rows.forEachIndexed { idx, row ->
            if (y + rowH > pageH - marginBottom) {
                startPage(isFirst = false)
            }
            val c = canvas!!
            if (idx % 2 == 1) {
                fillPaint.color = ZEBRA_BG
                c.drawRect(marginX, y, marginX + contentW, y + rowH, fillPaint)
            }
            var x = marginX
            // ক্রমিক
            val w0 = colWidths[0]
            cellPaint.textAlign = Paint.Align.CENTER
            c.drawText(LedgerEngine.toBnDigits((idx + 1).toString()), x + w0 / 2f, y + 12f, cellPaint)
            c.drawLine(x, y, x, y + rowH, borderPaint)
            x += w0

            fields.forEachIndexed { fi, f ->
                val cw = colWidths[fi + 1]
                val txt = LedgerEngine.formatCellDisplay(book, f, row, studentsById, settings)
                val alignRight = f.type.isNumericForFormula
                cellPaint.textAlign = if (alignRight) Paint.Align.RIGHT else Paint.Align.LEFT
                val tx = if (alignRight) x + cw - 3f else x + 3f
                c.drawText(ellipsize(txt, cellPaint, cw - 6f), tx, y + 12f, cellPaint)
                c.drawLine(x, y, x, y + rowH, borderPaint)
                x += cw
            }

            if (showBalance) {
                val cw = colWidths.last()
                val balTxt = LedgerEngine.formatMoneyBn(row.runningBalanceMinor, book.unitLabel)
                cellPaint.textAlign = Paint.Align.RIGHT
                c.drawText(ellipsize(balTxt, cellPaint, cw - 6f), x + cw - 3f, y + 12f, cellPaint)
                c.drawLine(x, y, x, y + rowH, borderPaint)
                x += cw
            }
            c.drawLine(marginX + contentW, y, marginX + contentW, y + rowH, borderPaint)
            c.drawLine(marginX, y + rowH, marginX + contentW, y + rowH, borderPaint)
            y += rowH
        }

        // মোট ফুটার সারি
        if (y + rowH + 46f > pageH - marginBottom) {
            startPage(isFirst = false)
        }
        run {
            val c = canvas!!
            fillPaint.color = SUMMARY_BG
            c.drawRect(marginX, y, marginX + contentW, y + rowH, fillPaint)
            var x = marginX
            val w0 = colWidths[0]
            totalPaint.textAlign = Paint.Align.CENTER
            c.drawText("মোট", x + w0 / 2f, y + 12.2f, totalPaint)
            c.drawLine(x, y, x, y + rowH, borderPaint)
            x += w0

            fields.forEachIndexed { fi, f ->
                val cw = colWidths[fi + 1]
                val sumTxt = when (f.summaryMode) {
                    LedgerSummaryMode.SUM -> {
                        val v = summary.fieldTotals[f.id] ?: 0.0
                        LedgerEngine.formatNumberBn(v, isMoney = f.isMoneyFormatted, unitLabel = book.unitLabel, suffix = f.suffix)
                    }
                    LedgerSummaryMode.AVG -> {
                        val v = summary.fieldAverages[f.id] ?: 0.0
                        "গড় ${LedgerEngine.formatNumberBn(v, isMoney = f.isMoneyFormatted, unitLabel = book.unitLabel, suffix = f.suffix)}"
                    }
                    LedgerSummaryMode.COUNT_TRUE -> {
                        "${LedgerEngine.toBnDigits((summary.fieldTrueCounts[f.id] ?: 0).toString())}টি"
                    }
                    LedgerSummaryMode.NONE -> ""
                }
                totalPaint.textAlign = Paint.Align.RIGHT
                c.drawText(ellipsize(sumTxt, totalPaint, cw - 6f), x + cw - 3f, y + 12.2f, totalPaint)
                c.drawLine(x, y, x, y + rowH, borderPaint)
                x += cw
            }
            if (showBalance) {
                val cw = colWidths.last()
                totalPaint.textAlign = Paint.Align.RIGHT
                c.drawText(
                    ellipsize(LedgerEngine.formatMoneyBn(summary.closingBalanceMinor, book.unitLabel), totalPaint, cw - 6f),
                    x + cw - 3f, y + 12.2f, totalPaint
                )
                c.drawLine(x, y, x, y + rowH, borderPaint)
            }
            c.drawLine(marginX + contentW, y, marginX + contentW, y + rowH, borderPaint)
            c.drawLine(marginX, y + rowH, marginX + contentW, y + rowH, borderPaint)
            y += rowH + 34f

            // স্বাক্ষর লাইন
            val sigLineW = 140f
            val leftSigX = marginX + 20f
            val rightSigX = pageW - marginX - sigLineW - 20f
            c.drawLine(leftSigX, y, leftSigX + sigLineW, y, borderPaint)
            c.drawLine(rightSigX, y, rightSigX + sigLineW, y, borderPaint)
            subPaint.textAlign = Paint.Align.CENTER
            c.drawText("হিসাব প্রস্তুতকারী", leftSigX + sigLineW / 2f, y + 12f, subPaint)
            c.drawText("প্রধান শিক্ষক / সভাপতি", rightSigX + sigLineW / 2f, y + 12f, subPaint)
        }

        // শেষ পৃষ্ঠা ক্লোজ
        page?.let { doc.finishPage(it) }

        val dir = File(ctx.cacheDir, "ledger_exports").apply { if (!exists()) mkdirs() }
        val safeName = book.title.replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_").take(32).ifBlank { "ledger" }
        val outFile = File(dir, "${safeName}_${System.currentTimeMillis() / 1000L}.pdf")
        FileOutputStream(outFile).use { fos -> doc.writeTo(fos) }
        doc.close()
        return outFile
    }

    fun writeExportFile(ctx: Context, baseName: String, ext: String, content: String): File {
        val dir = File(ctx.cacheDir, "ledger_exports").apply { if (!exists()) mkdirs() }
        val safeName = baseName.replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_").take(32).ifBlank { "ledger" }
        val file = File(dir, "${safeName}_${System.currentTimeMillis() / 1000L}.$ext")
        file.writeText(content, Charsets.UTF_8)
        return file
    }

    fun shareFile(ctx: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    private fun ellipsize(text: String, paint: Paint, maxW: Float): String {
        if (maxW <= 4f) return ""
        if (paint.measureText(text) <= maxW) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxW) {
            end--
        }
        return text.substring(0, end.coerceAtLeast(1)) + "…"
    }
}
