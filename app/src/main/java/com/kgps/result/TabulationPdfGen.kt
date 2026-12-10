package com.kgps.result

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import java.io.FileOutputStream
import java.io.OutputStream
import kotlin.math.min

object TabulationPdfGen {

    private fun makeStrokePaint(color: Int, width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = width
    }

    private fun makeFillPaint(color: Int) = Paint().apply {
        this.color = color
        style = Paint.Style.FILL
    }

    fun renderPageBitmap(
        ctx: Context,
        page: TabulationPageSpec,
        settings: Settings,
        scale: Float = 2.0f,
        darkPreview: Boolean = false
    ): Bitmap {
        val pal = DocPreviewTheme.palette(darkPreview)
        val w = page.config.pageSize.widthPt
        val h = page.config.pageSize.heightPt
        val maxDim = 3072f
        val clampRatio = minOf(1f, maxDim / (w * scale), maxDim / (h * scale))
        val effScale = (scale * clampRatio).coerceAtLeast(1f)
        val bmp = Bitmap.createBitmap(
            (w * effScale).toInt().coerceAtLeast(1),
            (h * effScale).toInt().coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        val c = Canvas(bmp)
        c.drawColor(pal.paperBg)
        c.scale(effScale, effScale)
        drawPage(ctx, c, page, settings, darkPreview = darkPreview)
        return bmp
    }

    fun renderPageRegionBitmap(
        ctx: Context,
        page: TabulationPageSpec,
        settings: Settings,
        srcLeftNorm: Float,
        srcTopNorm: Float,
        srcRightNorm: Float,
        srcBottomNorm: Float,
        scale: Float,
        darkPreview: Boolean = false
    ): Bitmap? {
        val pal = DocPreviewTheme.palette(darkPreview)
        val u0 = srcLeftNorm.coerceIn(0f, 1f)
        val v0 = srcTopNorm.coerceIn(0f, 1f)
        val u1 = srcRightNorm.coerceIn(0f, 1f)
        val v1 = srcBottomNorm.coerceIn(0f, 1f)
        if (u1 - u0 < 0.01f || v1 - v0 < 0.01f) return null

        val pageW = page.config.pageSize.widthPt.toFloat()
        val pageH = page.config.pageSize.heightPt.toFloat()
        val srcX = u0 * pageW
        val srcY = v0 * pageH
        val srcW = (u1 - u0) * pageW
        val srcH = (v1 - v0) * pageH

        val rawW = (srcW * scale).toInt().coerceAtLeast(1)
        val rawH = (srcH * scale).toInt().coerceAtLeast(1)
        val maxDim = 3072f
        val clampRatio = minOf(1f, maxDim / rawW.toFloat(), maxDim / rawH.toFloat())
        val effScale = (scale * clampRatio).coerceAtLeast(1f)

        val bmpW = (srcW * effScale).toInt().coerceAtLeast(1)
        val bmpH = (srcH * effScale).toInt().coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(pal.paperBg)
        c.scale(effScale, effScale)
        c.translate(-srcX, -srcY)
        c.clipRect(srcX, srcY, srcX + srcW, srcY + srcH)
        drawPage(ctx, c, page, settings, darkPreview = darkPreview)
        return bmp
    }

    fun write(
        ctx: Context,
        pages: List<TabulationPageSpec>,
        settings: Settings,
        out: OutputStream
    ) {
        if (pages.isEmpty()) return
        val doc = PdfDocument()
        try {
            pages.forEachIndexed { idx, page ->
                val w = page.config.pageSize.widthPt
                val h = page.config.pageSize.heightPt
                val pdfPage = doc.startPage(PdfDocument.PageInfo.Builder(w, h, idx + 1).create())
                pdfPage.canvas.drawColor(Color.WHITE)
                drawPage(ctx, pdfPage.canvas, page, settings, darkPreview = false)
                doc.finishPage(pdfPage)
            }
            doc.writeTo(out)
        } finally {
            doc.close()
        }
    }

    fun print(
        ctx: Context,
        pages: List<TabulationPageSpec>,
        settings: Settings,
        jobName: String
    ) {
        if (pages.isEmpty()) return
        val printManager = ctx.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val firstSize = pages.first().config.pageSize
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(jobName)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(pages.size)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pageRanges: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        write(ctx, pages, settings, out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        val mediaSize = when (firstSize) {
            TabulationPageSize.A4_LANDSCAPE -> PrintAttributes.MediaSize.ISO_A4.asLandscape()
            TabulationPageSize.LEGAL_LANDSCAPE -> PrintAttributes.MediaSize.NA_LEGAL.asLandscape()
            TabulationPageSize.A4_PORTRAIT -> PrintAttributes.MediaSize.ISO_A4.asPortrait()
        }
        printManager.print(
            jobName,
            adapter,
            PrintAttributes.Builder().setMediaSize(mediaSize).build()
        )
    }

    private data class SummaryColSpec(
        val id: String,
        val headerBn: String,
        val width: Float
    )

    internal fun drawPage(
        ctx: Context?,
        c: Canvas,
        page: TabulationPageSpec,
        settings: Settings,
        darkPreview: Boolean = false
    ) {
        val pal = DocPreviewTheme.palette(darkPreview)
        val borderPaint = makeStrokePaint(pal.borderMedium, 0.65f)
        val strongBorderPaint = makeStrokePaint(pal.borderStrong, 0.95f)
        val headerBgPaint = makeFillPaint(pal.headerFill)
        val subHeaderBgPaint = makeFillPaint(pal.subHeaderFill)
        val zebraBgPaint = makeFillPaint(pal.zebraFill)
        val summaryBgPaint = makeFillPaint(if (darkPreview) pal.softTealFill else 0xFFCCFBF1.toInt())
        val inkDark = pal.inkPrimary
        val inkMuted = if (darkPreview) pal.inkMuted else 0xFF475569.toInt()
        val inkFail = pal.failText

        val cfg = page.config
        val w = cfg.pageSize.widthPt.toFloat()
        val h = cfg.pageSize.heightPt.toFloat()
        val margin = cfg.safeMarginPt
        val left = margin
        val right = (w - margin).coerceAtLeast(left + 200f)
        val top = margin
        val bottom = (h - margin).coerceAtLeast(top + 200f)
        val tableW = right - left

        val bnFont = cfg.bnFontId.ifBlank { settings.pdfFont }
        val enFont = cfg.enFontId.ifBlank { settings.pdfEnglishFont }

        // 1. Page Header
        val schoolTitle = settings.school.ifBlank { "প্রাথমিক বিদ্যালয়" } +
            settings.schoolAddress.trim().takeIf { it.isNotEmpty() }?.let { " — $it" }.orEmpty()
        val schoolDp = PdfGen.dualPaint(ctx, 11.2f, true, bnFont, enFont, inkDark)
        PdfGen.shrinkMixedToFit(schoolDp, schoolTitle, tableW, step = 0.25f, minSize = 7.5f)
        PdfGen.drawMixedText(c, schoolTitle, left + tableW / 2f, top + 12f, schoolDp, Paint.Align.CENTER)

        val pageLabel = "পৃষ্ঠা ${TabulationPlanner.formatDigits(page.pageNumber.toString(), cfg.numeralMode)}/${TabulationPlanner.formatDigits(page.totalPages.toString(), cfg.numeralMode)}"
        val subHeaderLine = "${page.classNameBn} · ${page.scopeTitleBn}   ($pageLabel)"
        val subDp = PdfGen.dualPaint(ctx, 9.2f, false, bnFont, enFont, inkMuted)
        PdfGen.shrinkMixedToFit(subDp, subHeaderLine, tableW, step = 0.2f, minSize = 6.5f)
        PdfGen.drawMixedText(c, subHeaderLine, left + tableW / 2f, top + 25f, subDp, Paint.Align.CENTER)

        val tableTop = top + 33f
        val isLastPage = page.pageNumber == page.totalPages
        val footerReserve = if (cfg.showSummaryFooter && isLastPage) 24f else 4f
        val tableBottom = (bottom - footerReserve).coerceAtLeast(tableTop + 100f)

        // 2. Column Width Distribution
        val summaryCols = buildList {
            if (cfg.showTotal) add(SummaryColSpec("TOTAL", "মোট", if (cfg.pageSize == TabulationPageSize.LEGAL_LANDSCAPE) 34f else 28f))
            if (cfg.showHighest) add(SummaryColSpec("HIGH", "সর্বোচ্চ", if (cfg.pageSize == TabulationPageSize.LEGAL_LANDSCAPE) 34f else 28f))
            if (cfg.showPercentage) add(SummaryColSpec("PCT", "শতকরা\n(%)", if (cfg.pageSize == TabulationPageSize.LEGAL_LANDSCAPE) 34f else 28f))
            if (cfg.showGrade) add(SummaryColSpec("GRADE", "গ্রেড", if (cfg.pageSize == TabulationPageSize.LEGAL_LANDSCAPE) 28f else 23f))
            if (cfg.showMeritRank) add(SummaryColSpec("RANK", "মেধা\nক্রম", if (cfg.pageSize == TabulationPageSize.LEGAL_LANDSCAPE) 30f else 25f))
            if (cfg.showFailCount) add(SummaryColSpec("FAIL_COUNT", "ফেইল\nকাউন্ট", if (cfg.pageSize == TabulationPageSize.LEGAL_LANDSCAPE) 30f else 26f))
        }

        val totalSubCols = page.subjectGroups.sumOf { it.subCols.size }.coerceAtLeast(1)
        val rollW = when {
            cfg.pageSize == TabulationPageSize.LEGAL_LANDSCAPE -> 25f
            cfg.pageSize == TabulationPageSize.A4_LANDSCAPE && totalSubCols >= 26 -> 19f
            cfg.pageSize == TabulationPageSize.A4_LANDSCAPE -> 22f
            else -> 20f
        }
        val nameW = when {
            cfg.pageSize == TabulationPageSize.LEGAL_LANDSCAPE && totalSubCols >= 26 -> 100f
            cfg.pageSize == TabulationPageSize.LEGAL_LANDSCAPE -> 108f
            cfg.pageSize == TabulationPageSize.A4_PORTRAIT && totalSubCols <= 10 -> 105f
            totalSubCols <= 10 -> 125f
            totalSubCols >= 26 -> 74f
            else -> 82f
        }
        val summaryTotalW = summaryCols.sumOf { it.width.toDouble() }.toFloat()
        val rawSubjAreaW = (tableW - rollW - nameW - summaryTotalW).coerceAtLeast(100f)
        val subColW = rawSubjAreaW / totalSubCols.toFloat()

        val isTwoTierHeader = page.subjectGroups.any { it.subCols.size > 1 }
        val hdr1H = 18f
        val hdr2H = if (!isTwoTierHeader) 0f else if (cfg.headerStyle == TabulationHeaderStyle.VERTICAL_SUB) 36f else 17f
        val totalHdrH = hdr1H + hdr2H

        val rowsAvailH = (tableBottom - tableTop - totalHdrH).coerceAtLeast(40f)
        val rowCount = page.rows.size.coerceAtLeast(1)
        val rowH = (rowsAvailH / rowCount.toFloat()).coerceIn(13.5f, 22f)

        // 3. Draw Table Headers
        c.drawRect(left, tableTop, right, tableTop + hdr1H, headerBgPaint)
        if (hdr2H > 0f) {
            c.drawRect(left, tableTop + hdr1H, right, tableTop + totalHdrH, subHeaderBgPaint)
        } else {
            c.drawRect(left, tableTop, right, tableTop + totalHdrH, headerBgPaint)
        }

        var curX = left
        // রোল
        drawCenteredCell(ctx, c, "রোল", curX, tableTop, rollW, totalHdrH, 7.5f, true, bnFont, enFont, inkDark, borderPaint)
        curX += rollW

        // নাম
        drawCenteredCell(ctx, c, "শিক্ষার্থীর নাম", curX, tableTop, nameW, totalHdrH, 8.0f, true, bnFont, enFont, inkDark, borderPaint)
        curX += nameW

        // Subject groups + sub-columns
        page.subjectGroups.forEach { grp ->
            val grpW = subColW * grp.subCols.size
            val maxStr = TabulationPlanner.formatDigits(grp.maxMarks.toString(), cfg.numeralMode)
            if (isTwoTierHeader) {
                val subjHeaderText = if (grp.subCols.size == 1 && subColW < 34f) {
                    grp.shortTitleBn
                } else {
                    "${grp.shortTitleBn} ($maxStr)"
                }
                drawCenteredCell(ctx, c, subjHeaderText, curX, tableTop, grpW, hdr1H, 7.2f, true, bnFont, enFont, inkDark, borderPaint)
                var subX = curX
                grp.subCols.forEach { subCol ->
                    if (cfg.headerStyle == TabulationHeaderStyle.VERTICAL_SUB) {
                        drawVerticalHeaderCell(
                            ctx, c, subCol.fullBn, subX, tableTop + hdr1H, subColW, hdr2H, 6.8f, bnFont, enFont, inkDark, borderPaint
                        )
                    } else {
                        drawCenteredCell(
                            ctx, c, subCol.shortBn, subX, tableTop + hdr1H, subColW, hdr2H, 6.6f, true, bnFont, enFont, inkDark, borderPaint
                        )
                    }
                    subX += subColW
                }
            } else {
                val multilineSubj = "${grp.shortTitleBn}\n($maxStr)"
                drawMultilineCenteredCell(ctx, c, multilineSubj, curX, tableTop, grpW, totalHdrH, 7.2f, true, bnFont, enFont, inkDark, borderPaint)
            }
            curX += grpW
        }

        // Right Summary Headers
        summaryCols.forEach { sc ->
            drawMultilineCenteredCell(ctx, c, sc.headerBn, curX, tableTop, sc.width, totalHdrH, 7.0f, true, bnFont, enFont, inkDark, borderPaint)
            curX += sc.width
        }

        c.drawRect(left, tableTop, right, tableTop + totalHdrH, strongBorderPaint)

        // 4. Draw Student Rows
        val dataFontBase = when {
            subColW >= 30f -> 8.0f
            subColW >= 24f -> 7.3f
            subColW >= 20f -> 6.8f
            else -> 6.2f
        }

        page.rows.forEachIndexed { rIdx, row ->
            val ry = tableTop + totalHdrH + rIdx * rowH
            if (rIdx % 2 == 1) {
                c.drawRect(left, ry, right, ry + rowH, zebraBgPaint)
            }

            var x = left
            // Roll
            drawCenteredCell(ctx, c, row.rollText, x, ry, rollW, rowH, dataFontBase, true, bnFont, enFont, inkDark, borderPaint)
            x += rollW

            // Name (left aligned with gentle shrink)
            drawLeftCell(ctx, c, row.student.name, x, ry, nameW, rowH, dataFontBase + 0.3f, false, bnFont, enFont, inkDark, borderPaint)
            x += nameW

            // Subject marks
            row.subjectCells.forEach { cells ->
                cells.forEach { cell ->
                    val ink = when {
                        cell.isAbsent || cell.isFailed -> inkFail
                        else -> inkDark
                    }
                    drawCenteredCell(
                        ctx, c, cell.text, x, ry, subColW, rowH,
                        dataFontBase, cell.isBold, bnFont, enFont, ink, borderPaint
                    )
                    x += subColW
                }
            }

            // Summary cells
            summaryCols.forEach { sc ->
                val txt = when (sc.id) {
                    "TOTAL" -> row.totalText
                    "HIGH" -> row.highestText
                    "PCT" -> row.pctText
                    "GRADE" -> row.gradeText
                    "RANK" -> row.meritRankText
                    "FAIL_COUNT" -> row.failCountText
                    else -> ""
                }
                val isBold = sc.id == "TOTAL" ||
                    sc.id == "GRADE" ||
                    sc.id == "RANK" ||
                    (sc.id == "FAIL_COUNT" && row.coreFailCount > 0)
                val ink = when {
                    sc.id == "FAIL_COUNT" && row.coreFailCount > 0 -> inkFail
                    !row.isPromoted && row.hasAnyData && (sc.id == "GRADE" || sc.id == "TOTAL") -> inkFail
                    else -> inkDark
                }
                drawCenteredCell(ctx, c, txt, x, ry, sc.width, rowH, dataFontBase, isBold, bnFont, enFont, ink, borderPaint)
                x += sc.width
            }

            c.drawLine(left, ry + rowH, right, ry + rowH, borderPaint)
        }

        // Re-draw outer box & strong subject separators cleanly on top
        val tableEndY = tableTop + totalHdrH + rowCount * rowH
        c.drawRect(left, tableTop, right, tableEndY, strongBorderPaint)

        // Re-stroke subject separators cleanly
        var sepX = left + rollW + nameW
        page.subjectGroups.forEach { grp ->
            c.drawLine(sepX, tableTop, sepX, tableEndY, strongBorderPaint)
            sepX += grp.subCols.size * subColW
        }
        c.drawLine(sepX, tableTop, sepX, tableEndY, strongBorderPaint)

        // 5. Summary Footer on last page
        if (cfg.showSummaryFooter && isLastPage) {
            val fTop = (tableEndY + 5f).coerceAtMost(bottom - 18f)
            val fH = 18f
            c.drawRect(left, fTop, right, fTop + fH, summaryBgPaint)
            c.drawRect(left, fTop, right, fTop + fH, borderPaint)

            val st = page.classStats
            val footerText = buildString {
                append("মোট শিক্ষার্থী: ${TabulationPlanner.formatDigits(st.totalStudents.toString(), cfg.numeralMode)}")
                append("   |   মূল্যায়িত: ${TabulationPlanner.formatDigits(st.evaluatedStudents.toString(), cfg.numeralMode)}")
                append("   |   উত্তীর্ণ: ${TabulationPlanner.formatDigits(st.promotedStudents.toString(), cfg.numeralMode)}")
                append("   |   অনুত্তীর্ণ: ${TabulationPlanner.formatDigits(st.notPromotedStudents.toString(), cfg.numeralMode)}")
                append("   |   পাসের হার: ${st.passRateText}")
                append("   |   সর্বোচ্চ গড়: ${st.highestTotalText}")
            }
            val fDp = PdfGen.dualPaint(ctx, 8.0f, true, bnFont, enFont, inkDark)
            PdfGen.shrinkMixedToFit(fDp, footerText, tableW - 12f, step = 0.2f, minSize = 6.0f)
            val fm = fDp.bn.fontMetrics
            val ty = fTop + fH / 2f - (fm.ascent + fm.descent) / 2f
            PdfGen.drawMixedText(c, footerText, left + tableW / 2f, ty, fDp, Paint.Align.CENTER)
        }
    }

    private fun drawCenteredCell(
        ctx: Context?,
        c: Canvas,
        text: String,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        size: Float,
        bold: Boolean,
        bnFont: String,
        enFont: String,
        color: Int,
        borderPaint: Paint
    ) {
        c.drawRect(x, y, x + w, y + h, borderPaint)
        if (text.isBlank()) return
        val pad = if (w < 20f) 2.2f else 3.2f
        val dp = PdfGen.dualPaint(ctx, size, bold, bnFont, enFont, color)
        PdfGen.shrinkMixedToFit(dp, text, (w - pad).coerceAtLeast(6f), step = 0.2f, minSize = 4.2f)
        val fm = dp.bn.fontMetrics
        val ty = y + h / 2f - (fm.ascent + fm.descent) / 2f
        PdfGen.drawMixedText(c, text, x + w / 2f, ty, dp, Paint.Align.CENTER)
    }

    private fun drawMultilineCenteredCell(
        ctx: Context?,
        c: Canvas,
        text: String,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        size: Float,
        bold: Boolean,
        bnFont: String,
        enFont: String,
        color: Int,
        borderPaint: Paint
    ) {
        c.drawRect(x, y, x + w, y + h, borderPaint)
        if (text.isBlank()) return
        val lines = text.split('\n').filter { it.isNotBlank() }
        if (lines.size <= 1) {
            drawCenteredCell(ctx, c, text, x, y, w, h, size, bold, bnFont, enFont, color, borderPaint)
            return
        }
        val dp = PdfGen.dualPaint(ctx, size, bold, bnFont, enFont, color)
        val maxLineW = (w - 3.2f).coerceAtLeast(6f)
        lines.forEach { ln ->
            PdfGen.shrinkMixedToFit(dp, ln, maxLineW, step = 0.2f, minSize = 4.6f)
        }
        val step = min(dp.bn.textSize * 1.15f, h / lines.size.toFloat())
        val fm = dp.bn.fontMetrics
        val totalBlockH = step * (lines.size - 1) + (fm.descent - fm.ascent)
        var baseY = y + (h - totalBlockH) / 2f - fm.ascent
        lines.forEach { ln ->
            PdfGen.drawMixedText(c, ln, x + w / 2f, baseY, dp, Paint.Align.CENTER)
            baseY += step
        }
    }

    private fun drawLeftCell(
        ctx: Context?,
        c: Canvas,
        text: String,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        size: Float,
        bold: Boolean,
        bnFont: String,
        enFont: String,
        color: Int,
        borderPaint: Paint
    ) {
        c.drawRect(x, y, x + w, y + h, borderPaint)
        if (text.isBlank()) return
        val dp = PdfGen.dualPaint(ctx, size, bold, bnFont, enFont, color)
        PdfGen.shrinkMixedToFit(dp, text, (w - 5f).coerceAtLeast(10f), step = 0.2f, minSize = 4.8f)
        val fm = dp.bn.fontMetrics
        val ty = y + h / 2f - (fm.ascent + fm.descent) / 2f
        PdfGen.drawMixedText(c, text, x + 3f, ty, dp, Paint.Align.LEFT)
    }

    private fun drawVerticalHeaderCell(
        ctx: Context?,
        c: Canvas,
        text: String,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        size: Float,
        bnFont: String,
        enFont: String,
        inkColor: Int,
        borderPaint: Paint
    ) {
        c.drawRect(x, y, x + w, y + h, borderPaint)
        if (text.isBlank()) return
        val dp = PdfGen.dualPaint(ctx, size, true, bnFont, enFont, inkColor)
        PdfGen.shrinkMixedToFit(dp, text, (h - 4f).coerceAtLeast(12f), step = 0.2f, minSize = 4.6f)
        val fm = dp.bn.fontMetrics
        c.save()
        c.rotate(-90f, x + w / 2f, y + h / 2f)
        val baselineY = y + h / 2f - (fm.ascent + fm.descent) / 2f
        PdfGen.drawMixedText(c, text, x + w / 2f, baselineY, dp, Paint.Align.CENTER)
        c.restore()
    }
}
