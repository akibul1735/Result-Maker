package com.kgps.result

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * ইউনিভার্সাল হিসাব খাতার জন্য অডিট-রেডি PDF (স্বাক্ষর হাব + বাংলা কথায় টাকা + ঐচ্ছিক রসিদ ছবি),
 * একক মানি রসিদ PDF এবং CSV/JSON শেয়ার হেল্পার।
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
        settings: Settings,
        teachers: List<LinkedTeacherOption> = emptyList(),
        dateRangeLabel: String = "",
        includeReceipts: Boolean = true
    ): File {
        val rows = LedgerEngine.evaluateRows(book)
        val summary = LedgerEngine.summarizeBook(book, rows)
        val studentsById = students.associateBy { it.id }
        val teachersById = teachers.associateBy { it.id }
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
        val hubPrefs = SignatureHubStore.loadHubPrefs(ctx)
        val headSigBmp = SignatureHubStore.loadHeadmasterSignatureBitmap(ctx)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTf; textSize = 13.5f; color = INK; textAlign = Paint.Align.CENTER
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = regularTf; textSize = 8.4f; color = MUTED; textAlign = Paint.Align.CENTER
        }
        val leftBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTf; textSize = 8.3f; color = INK; textAlign = Paint.Align.LEFT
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

        val weights = mutableListOf(0.55f)
        for (f in fields) {
            weights.add(
                when (f.type) {
                    LedgerFieldType.TEXT, LedgerFieldType.STUDENT, LedgerFieldType.TEACHER, LedgerFieldType.STAFF -> 1.8f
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
            val rangePart = if (dateRangeLabel.isNotBlank()) "  ·  $dateRangeLabel" else ""
            c.drawText(
                "${book.title}  ·  শিক্ষাবর্ষ: ${book.academicYear}$rangePart  ·  প্রিন্ট: $dateStr",
                pageW / 2f, y + 9f, subPaint
            )
            y += 15f

            if (isFirstPage) {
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
            if (isFirst || pageNum >= 2) drawTableHeader(canvas!!)
        }

        startPage(isFirst = true)

        val rowH = 18.5f
        rows.forEachIndexed { idx, row ->
            if (y + rowH > pageH - marginBottom) startPage(isFirst = false)
            val c = canvas!!
            if (idx % 2 == 1) {
                fillPaint.color = ZEBRA_BG
                c.drawRect(marginX, y, marginX + contentW, y + rowH, fillPaint)
            }
            var x = marginX
            val w0 = colWidths[0]
            cellPaint.textAlign = Paint.Align.CENTER
            c.drawText(LedgerEngine.toBnDigits((idx + 1).toString()), x + w0 / 2f, y + 12f, cellPaint)
            c.drawLine(x, y, x, y + rowH, borderPaint)
            x += w0

            fields.forEachIndexed { fi, f ->
                val cw = colWidths[fi + 1]
                val txt = LedgerEngine.formatCellDisplay(book, f, row, studentsById, settings, teachersById)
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

        if (y + rowH + 86f > pageH - marginBottom) startPage(isFirst = false)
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
                    LedgerSummaryMode.SUM -> LedgerEngine.formatNumberBn(summary.fieldTotals[f.id] ?: 0.0, isMoney = f.isMoneyFormatted, unitLabel = book.unitLabel, suffix = f.suffix)
                    LedgerSummaryMode.AVG -> "গড় ${LedgerEngine.formatNumberBn(summary.fieldAverages[f.id] ?: 0.0, isMoney = f.isMoneyFormatted, unitLabel = book.unitLabel, suffix = f.suffix)}"
                    LedgerSummaryMode.COUNT_TRUE -> "${LedgerEngine.toBnDigits((summary.fieldTrueCounts[f.id] ?: 0).toString())}টি"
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
            y += rowH + 14f

            val wordsTarget = when {
                book.balanceMode != LedgerBalanceMode.NONE -> summary.closingBalanceMinor
                summary.totalIncomeMinor > 0L -> summary.totalIncomeMinor
                else -> summary.totalExpenseMinor
            }
            val wordsLabel = when {
                book.balanceMode == LedgerBalanceMode.STOCK_FLOW -> "সমাপনী স্টক (কথায়): "
                book.balanceMode == LedgerBalanceMode.MONEY_FLOW -> "সমাপনী জের (কথায়): "
                summary.totalIncomeMinor > 0L -> "মোট আদায়/জমা (কথায়): "
                else -> "মোট খরচ/বিল (কথায়): "
            }
            c.drawText(
                wordsLabel + LedgerEngine.amountInWordsBn(wordsTarget, book.unitLabel),
                marginX, y + 8f, leftBoldPaint
            )
            y += 42f

            // স্বাক্ষর লাইন ও সংরক্ষিত প্রধান শিক্ষক স্বাক্ষর
            val sigLineW = 148f
            val leftSigX = marginX + 20f
            val rightSigX = pageW - marginX - sigLineW - 20f
            if (headSigBmp != null && !headSigBmp.isRecycled) {
                val targetH = 28f
                val targetW = (headSigBmp.width.toFloat() / headSigBmp.height.coerceAtLeast(1)) * targetH
                val drawW = targetW.coerceAtMost(sigLineW - 16f)
                val dest = RectF(
                    rightSigX + (sigLineW - drawW) / 2f,
                    y - targetH - 2f,
                    rightSigX + (sigLineW + drawW) / 2f,
                    y - 2f
                )
                c.drawBitmap(headSigBmp, null, dest, null)
            }
            c.drawLine(leftSigX, y, leftSigX + sigLineW, y, borderPaint)
            c.drawLine(rightSigX, y, rightSigX + sigLineW, y, borderPaint)
            subPaint.textAlign = Paint.Align.CENTER
            c.drawText("হিসাব প্রস্তুতকারী", leftSigX + sigLineW / 2f, y + 12f, subPaint)
            val headTitle = hubPrefs.headTeacherTitle.ifBlank { "প্রধান শিক্ষক" }
            val headLine = if (hubPrefs.headTeacherName.isNotBlank()) "${hubPrefs.headTeacherName} · $headTitle" else "$headTitle / সভাপতি"
            c.drawText(ellipsize(headLine, subPaint, sigLineW + 30f), rightSigX + sigLineW / 2f, y + 12f, subPaint)
        }

        // রসিদ/ভাউচার ছবি সংযুক্তি পৃষ্ঠা
        if (includeReceipts) {
            val receiptItems = rows.flatMapIndexed { idx, row ->
                row.entry.receiptPaths.mapNotNull { path ->
                    val f = File(path)
                    if (f.exists()) Triple(idx + 1, row, f) else null
                }
            }
            if (receiptItems.isNotEmpty()) {
                page?.let { doc.finishPage(it) }
                val cols = 2
                val perPage = 4
                receiptItems.chunked(perPage).forEach { chunk ->
                    pageNum++
                    val info = PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create()
                    page = doc.startPage(info)
                    val c = page!!.canvas
                    y = marginTop
                    c.drawText("${book.title} — রসিদ / ভাউচার সংযুক্তি", pageW / 2f, y + 12f, titlePaint)
                    y += 26f
                    val cellGap = 14f
                    val cellW = (contentW - cellGap) / cols
                    val cellH = (pageH - y - marginBottom - cellGap) / 2f
                    chunk.forEachIndexed { ci, (serial, row, file) ->
                        val col = ci % cols
                        val rIdx = ci / cols
                        val left = marginX + col * (cellW + cellGap)
                        val top = y + rIdx * (cellH + cellGap)
                        c.drawRect(left, top, left + cellW, top + cellH, borderPaint)
                        val labelField = book.fields.firstOrNull { it.id == book.primaryTitleFieldId }
                        val lbl = labelField?.let { LedgerEngine.formatCellDisplay(book, it, row, studentsById, settings, teachersById) } ?: "এন্ট্রি"
                        cellPaint.textAlign = Paint.Align.LEFT
                        c.drawText(ellipsize("ক্রমিক ${LedgerEngine.toBnDigits(serial.toString())}: $lbl", cellPaint, cellW - 12f), left + 6f, top + 14f, cellPaint)
                        val bmp = runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
                        if (bmp != null && !bmp.isRecycled) {
                            val imgTop = top + 20f
                            val availW = cellW - 12f
                            val availH = cellH - 26f
                            val scale = minOf(availW / bmp.width.coerceAtLeast(1), availH / bmp.height.coerceAtLeast(1))
                            val dw = bmp.width * scale
                            val dh = bmp.height * scale
                            val dst = RectF(left + (cellW - dw) / 2f, imgTop + (availH - dh) / 2f, left + (cellW + dw) / 2f, imgTop + (availH + dh) / 2f)
                            c.drawBitmap(bmp, Rect(0, 0, bmp.width, bmp.height), dst, null)
                            bmp.recycle()
                        }
                    }
                }
            }
        }

        page?.let { doc.finishPage(it) }
        val dir = File(ctx.cacheDir, "ledger_exports").apply { if (!exists()) mkdirs() }
        val safeName = book.title.replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_").take(32).ifBlank { "ledger" }
        val outFile = File(dir, "${safeName}_${System.currentTimeMillis() / 1000L}.pdf")
        FileOutputStream(outFile).use { fos -> doc.writeTo(fos) }
        doc.close()
        return outFile
    }

    /**
     * একক শিক্ষার্থী/শিক্ষক/কর্মচারীর জন্য প্রিন্টযোগ্য মানি রসিদ PDF (A5/Half-A4 মাপে পরিপাটি ডিজাইন)।
     */
    fun generateMoneyReceiptPdf(
        ctx: Context,
        book: LedgerBook,
        row: EvaluatedLedgerRow,
        personName: String,
        personMeta: String,
        settings: Settings
    ): File {
        val pageW = 420
        val pageH = 340
        val margin = 20f
        val bnFont = settings.pdfFont.ifBlank { "noto_serif" }
        val regularTf = PdfGen.resolveTypeface(ctx, bnFont, bold = false)
        val boldTf = PdfGen.resolveTypeface(ctx, bnFont, bold = true)
        val hubPrefs = SignatureHubStore.loadHubPrefs(ctx)
        val headSigBmp = SignatureHubStore.loadHeadmasterSignatureBitmap(ctx)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = boldTf; textSize = 13f; color = INK; textAlign = Paint.Align.CENTER }
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = boldTf; textSize = 10f; color = Color.WHITE; textAlign = Paint.Align.CENTER }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = regularTf; textSize = 9.2f; color = MUTED }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = boldTf; textSize = 9.8f; color = INK }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = HEADER_BG; style = Paint.Style.STROKE; strokeWidth = 1.2f }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BORDER; style = Paint.Style.STROKE; strokeWidth = 0.7f }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
        val c = page.canvas

        c.drawRoundRect(RectF(margin, margin, pageW - margin, pageH - margin), 8f, 8f, borderPaint)
        var y = margin + 22f
        val schoolName = settings.school.trim().ifBlank { "বিদ্যালয় হিসাব খাতা" }
        c.drawText(schoolName, pageW / 2f, y, titlePaint)
        y += 14f
        fillPaint.color = HEADER_BG
        c.drawRoundRect(RectF(pageW / 2f - 78f, y, pageW / 2f + 78f, y + 18f), 9f, 9f, fillPaint)
        c.drawText("টাকা জমার রসিদ (Money Receipt)", pageW / 2f, y + 12.5f, badgePaint)
        y += 34f

        val dateStr = row.entry.values[book.dateFieldId]?.takeIf { it.isNotBlank() }
            ?.let { LedgerEngine.toBnDigits(it) }
            ?: LedgerEngine.toBnDigits(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()))
        c.drawText("রসিদ নং: ${row.entry.id.takeLast(6).uppercase()}", margin + 14f, y, labelPaint)
        val dtRight = Paint(labelPaint).apply { textAlign = Paint.Align.RIGHT }
        c.drawText("তারিখ: $dateStr", pageW - margin - 14f, y, dtRight)
        y += 10f
        c.drawLine(margin + 12f, y, pageW - margin - 12f, y, linePaint)
        y += 18f

        c.drawText("খাত / বিবরণ: ${book.title}", margin + 14f, y, labelPaint)
        y += 18f
        c.drawText("নাম: ", margin + 14f, y, labelPaint)
        c.drawText(ellipsize(personName.ifBlank { "—" }, valPaint, 290f), margin + 44f, y, valPaint)
        if (personMeta.isNotBlank()) {
            y += 14f
            c.drawText(ellipsize(personMeta, labelPaint, 340f), margin + 14f, y, labelPaint)
        }
        y += 18f

        val paidMinor = if (row.incomeMinor > 0L) row.incomeMinor else row.expenseMinor
        fillPaint.color = SUMMARY_BG
        c.drawRoundRect(RectF(margin + 12f, y, pageW - margin - 12f, y + 48f), 6f, 6f, fillPaint)
        c.drawRoundRect(RectF(margin + 12f, y, pageW - margin - 12f, y + 48f), 6f, 6f, linePaint)
        c.drawText("জমা / প্রদত্ত টাকা:", margin + 22f, y + 18f, labelPaint)
        c.drawText(LedgerEngine.formatMoneyBn(paidMinor, book.unitLabel), margin + 120f, y + 18f, valPaint)
        if (book.dueFormulaFieldId.isNotBlank()) {
            val dueRight = Paint(valPaint).apply { textAlign = Paint.Align.RIGHT; color = if (row.dueMinor > 0L) 0xFFB45309.toInt() else HEADER_BG }
            c.drawText("বাকি: ${LedgerEngine.formatMoneyBn(row.dueMinor, book.unitLabel)}", pageW - margin - 22f, y + 18f, dueRight)
        }
        c.drawText("কথায়: ${ellipsize(LedgerEngine.amountInWordsBn(paidMinor, book.unitLabel), labelPaint, 330f)}", margin + 22f, y + 36f, labelPaint)
        y += 66f

        if (row.entry.installments.isNotEmpty()) {
            val insSummary = row.entry.installments.joinToString(", ") {
                "${LedgerEngine.toBnDigits(it.date)}: ${LedgerEngine.formatMoneyBn(it.amountMinor, book.unitLabel)}"
            }
            c.drawText(ellipsize("কিস্তি: $insSummary", labelPaint, 352f), margin + 14f, y, labelPaint)
        }

        val sigY = pageH - margin - 24f
        if (headSigBmp != null && !headSigBmp.isRecycled) {
            val th = 24f
            val tw = ((headSigBmp.width.toFloat() / headSigBmp.height.coerceAtLeast(1)) * th).coerceAtMost(95f)
            c.drawBitmap(headSigBmp, null, RectF(pageW - margin - 70f - tw / 2f, sigY - th - 2f, pageW - margin - 70f + tw / 2f, sigY - 2f), null)
        }
        c.drawLine(margin + 18f, sigY, margin + 125f, sigY, linePaint)
        c.drawLine(pageW - margin - 125f, sigY, pageW - margin - 18f, sigY, linePaint)
        val centerLbl = Paint(labelPaint).apply { textAlign = Paint.Align.CENTER; textSize = 8.2f }
        c.drawText("আদায়কারীর স্বাক্ষর", margin + 71f, sigY + 12f, centerLbl)
        c.drawText(hubPrefs.headTeacherTitle.ifBlank { "প্রধান শিক্ষক" }, pageW - margin - 71f, sigY + 12f, centerLbl)

        doc.finishPage(page)
        val dir = File(ctx.cacheDir, "ledger_exports").apply { if (!exists()) mkdirs() }
        val outFile = File(dir, "receipt_${row.entry.id.takeLast(6)}_${System.currentTimeMillis() / 1000L}.pdf")
        FileOutputStream(outFile).use { fos -> doc.writeTo(fos) }
        doc.close()
        return outFile
    }

    /**
     * মাসিক যৌথ বিল / বণ্টন শিট PDF — ঠিক স্প্রেডশিট ছকের মতো:
     * নাম | আগের ব্যালান্স | এই মাসে দিয়েছি | এই মাসের ভাগ | নতুন ব্যালান্স
     * মোট সারি + To <বিলদাতা> / দেয়া বাকি সারি + বাংলা কথায় টাকা + স্বাক্ষর।
     */
    fun generateSharedBillPdf(
        ctx: Context,
        book: LedgerBook,
        month: SharedBillMonth,
        settings: Settings
    ): File {
        val pageW = 595
        val pageH = 842
        val marginX = 36f
        val contentW = pageW - marginX * 2f

        val bnFont = settings.pdfFont.ifBlank { "noto_serif" }
        val regularTf = PdfGen.resolveTypeface(ctx, bnFont, bold = false)
        val boldTf = PdfGen.resolveTypeface(ctx, bnFont, bold = true)
        val hubPrefs = SignatureHubStore.loadHubPrefs(ctx)
        val headSigBmp = SignatureHubStore.loadHeadmasterSignatureBitmap(ctx)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = boldTf; textSize = 14f; color = INK; textAlign = Paint.Align.CENTER }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = regularTf; textSize = 9.5f; color = MUTED; textAlign = Paint.Align.CENTER }
        val hdrPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = boldTf; textSize = 9.5f; color = Color.WHITE; textAlign = Paint.Align.CENTER }
        val cellLeft = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = regularTf; textSize = 9.5f; color = INK; textAlign = Paint.Align.LEFT }
        val cellRight = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = regularTf; textSize = 9.5f; color = INK; textAlign = Paint.Align.RIGHT }
        val boldLeft = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = boldTf; textSize = 9.8f; color = INK; textAlign = Paint.Align.LEFT }
        val boldRight = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = boldTf; textSize = 9.8f; color = INK; textAlign = Paint.Align.RIGHT }
        val boldCenter = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = boldTf; textSize = 10f; color = INK; textAlign = Paint.Align.CENTER }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; style = Paint.Style.STROKE; strokeWidth = 0.8f }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        val colWidths = listOf(contentW * 0.28f, contentW * 0.18f, contentW * 0.18f, contentW * 0.18f, contentW * 0.18f)
        val headers = listOf("নাম", "আগের ব্যালান্স", "এই মাসে দিয়েছি", "এই মাসের ভাগ", "নতুন ব্যালান্স")

        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
        val c = page.canvas

        var y = 38f
        val schoolName = settings.school.trim().ifBlank { "বিদ্যালয় হিসাব খাতা" }
        c.drawText(schoolName, pageW / 2f, y, titlePaint)
        y += 18f
        c.drawText("${book.title} · ${book.academicYear}", pageW / 2f, y, subPaint)
        y += 18f

        // মাস ব্যানার (ঠিক ছবির মতো বক্সে)
        val badgeW = 240f
        val badgeLeft = pageW / 2f - badgeW / 2f
        fillPaint.color = SUMMARY_BG
        c.drawRect(badgeLeft, y, badgeLeft + badgeW, y + 26f, fillPaint)
        c.drawRect(badgeLeft, y, badgeLeft + badgeW, y + 26f, borderPaint)
        c.drawText(month.monthLabel, pageW / 2f, y + 17f, boldCenter)
        if (month.dateLabel.isNotBlank()) {
            val dtP = Paint(subPaint).apply { textAlign = Paint.Align.RIGHT }
            c.drawText(LedgerEngine.toBnDigits(month.dateLabel), pageW - marginX, y + 17f, dtP)
        }
        y += 38f

        // টেবিল হেডার
        val hdrH = 28f
        fillPaint.color = HEADER_BG
        c.drawRect(marginX, y, marginX + contentW, y + hdrH, fillPaint)
        var x = marginX
        headers.forEachIndexed { idx, h ->
            c.drawText(h, x + colWidths[idx] / 2f, y + 18f, hdrPaint)
            c.drawRect(x, y, x + colWidths[idx], y + hdrH, borderPaint)
            x += colWidths[idx]
        }
        y += hdrH

        // সদস্য সারি
        val rowH = 23f
        month.rows.forEachIndexed { i, r ->
            if (i % 2 == 1) {
                fillPaint.color = ZEBRA_BG
                c.drawRect(marginX, y, marginX + contentW, y + rowH, fillPaint)
            }
            x = marginX
            c.drawText(ellipsize(r.name, cellLeft, colWidths[0] - 10f), x + 6f, y + 15.5f, cellLeft)
            c.drawRect(x, y, x + colWidths[0], y + rowH, borderPaint); x += colWidths[0]

            val vals = listOf(
                LedgerEngine.formatMoneyBn(r.prevBalanceMinor, book.unitLabel),
                if (r.paidMinor == 0L) "" else LedgerEngine.formatMoneyBn(r.paidMinor, book.unitLabel),
                if (r.shareMinor == 0L) "" else LedgerEngine.formatMoneyBn(r.shareMinor, book.unitLabel),
                LedgerEngine.formatMoneyBn(r.newBalanceMinor, book.unitLabel)
            )
            vals.forEachIndexed { vi, v ->
                val p = if (vi == 3 && r.newBalanceMinor < 0L) Paint(cellRight).apply { color = 0xFFB91C1C.toInt(); typeface = boldTf } else cellRight
                if (v.isNotBlank()) c.drawText(v, x + colWidths[vi + 1] - 6f, y + 15.5f, p)
                c.drawRect(x, y, x + colWidths[vi + 1], y + rowH, borderPaint)
                x += colWidths[vi + 1]
            }
            y += rowH
        }

        // মোট সারি
        fillPaint.color = SUMMARY_BG
        c.drawRect(marginX, y, marginX + contentW, y + rowH + 2f, fillPaint)
        x = marginX
        val mergeW = colWidths[0] + colWidths[1]
        c.drawText("মোট", x + mergeW / 2f, y + 16.5f, boldCenter)
        c.drawRect(x, y, x + mergeW, y + rowH + 2f, borderPaint); x += mergeW
        listOf(
            LedgerEngine.formatMoneyBn(month.totalPaidMinor, book.unitLabel),
            LedgerEngine.formatMoneyBn(month.totalShareMinor, book.unitLabel),
            LedgerEngine.formatMoneyBn(month.totalNewBalanceMinor, book.unitLabel)
        ).forEachIndexed { idx, txt ->
            val cw = colWidths[idx + 2]
            val p = if (idx == 2 && month.totalNewBalanceMinor < 0L) Paint(boldRight).apply { color = 0xFFB91C1C.toInt() } else boldRight
            c.drawText(txt, x + cw - 6f, y + 16.5f, p)
            c.drawRect(x, y, x + cw, y + rowH + 2f, borderPaint); x += cw
        }
        y += rowH + 2f

        // To Madam (বিলদাতা) সারি
        fillPaint.color = 0xFFEFF6FF.toInt()
        c.drawRect(marginX, y, marginX + contentW, y + rowH + 2f, fillPaint)
        x = marginX
        c.drawText("To ${month.payerName}", x + mergeW / 2f, y + 16.5f, boldCenter)
        c.drawRect(x, y, x + mergeW, y + rowH + 2f, borderPaint); x += mergeW
        c.drawText(LedgerEngine.formatMoneyBn(month.effectiveSettledToPayerMinor, book.unitLabel), x + colWidths[2] - 6f, y + 16.5f, boldRight)
        c.drawRect(x, y, x + colWidths[2], y + rowH + 2f, borderPaint); x += colWidths[2]
        c.drawText("দেয়া বাকি", x + colWidths[3] / 2f, y + 16.5f, boldCenter)
        c.drawRect(x, y, x + colWidths[3], y + rowH + 2f, borderPaint); x += colWidths[3]
        c.drawText(LedgerEngine.formatMoneyBn(month.remainingToPayerMinor, book.unitLabel), x + colWidths[4] - 6f, y + 16.5f, boldRight)
        c.drawRect(x, y, x + colWidths[4], y + rowH + 2f, borderPaint)
        y += rowH + 22f

        c.drawText("মোট আদায় (কথায়): ${LedgerEngine.amountInWordsBn(month.totalPaidMinor, book.unitLabel)}", marginX, y, boldLeft)
        y += 16f
        if (month.totalMemberDueMinor > 0L) {
            c.drawText(
                "সদস্যদের মোট বাকি: ${LedgerEngine.formatMoneyBn(month.totalMemberDueMinor, book.unitLabel)} (${LedgerEngine.toBnDigits(month.unpaidMemberCount.toString())} জন)",
                marginX, y, Paint(subPaint).apply { textAlign = Paint.Align.LEFT; color = 0xFFB91C1C.toInt() }
            )
            y += 16f
        }

        // স্বাক্ষর ব্লক
        y = maxOf(y + 42f, pageH - 92f)
        val sigLineW = 148f
        val leftX = marginX + 16f
        val rightX = pageW - marginX - sigLineW - 16f
        if (headSigBmp != null && !headSigBmp.isRecycled) {
            val th = 26f
            val tw = ((headSigBmp.width.toFloat() / headSigBmp.height.coerceAtLeast(1)) * th).coerceAtMost(sigLineW - 12f)
            c.drawBitmap(headSigBmp, null, RectF(rightX + (sigLineW - tw) / 2f, y - th - 2f, rightX + (sigLineW + tw) / 2f, y - 2f), null)
        }
        val sigLine = Paint(borderPaint).apply { strokeWidth = 0.6f; color = MUTED }
        c.drawLine(leftX, y, leftX + sigLineW, y, sigLine)
        c.drawLine(rightX, y, rightX + sigLineW, y, sigLine)
        c.drawText("হিসাব প্রস্তুতকারী", leftX + sigLineW / 2f, y + 13f, subPaint)
        val headTitle = hubPrefs.headTeacherTitle.ifBlank { "প্রধান শিক্ষক" }
        c.drawText(ellipsize(hubPrefs.headTeacherName.ifBlank { headTitle }, subPaint, sigLineW + 24f), rightX + sigLineW / 2f, y + 13f, subPaint)

        doc.finishPage(page)
        val dir = File(ctx.cacheDir, "ledger_exports").apply { if (!exists()) mkdirs() }
        val safeName = "${book.title}_${month.monthLabel}".replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_").take(36)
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
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxW) end--
        return text.substring(0, end.coerceAtLeast(1)) + "…"
    }
}
