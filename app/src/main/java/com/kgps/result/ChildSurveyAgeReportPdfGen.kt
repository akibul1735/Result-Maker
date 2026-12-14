package com.kgps.result

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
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
import java.util.Locale
import kotlin.math.max

data class ChildSurveyAgeReportPdfPayload(
    val report: SurveyAgeWiseReport,
    val settings: Settings,
    val includeLogo: Boolean = true,
    val includeYearInTitle: Boolean = false,
    val includeInstitutionSummaryPage: Boolean = true,
    val includeSignatureFooter: Boolean = true
)

object ChildSurveyAgeReportPdfGen {
    const val PAGE_W = 842
    const val PAGE_H = 595

    private data class DrawStyle(
        val ink: Int,
        val mutedInk: Int,
        val headerBg: Paint,
        val subHeaderBg: Paint,
        val totalBg: Paint,
        val zebraBg: Paint,
        val subBorderPaint: Paint,
        val rowBorderPaint: Paint,
        val groupBorderPaint: Paint,
        val thickBorderPaint: Paint
    )

    private fun styleFor(darkPreview: Boolean): DrawStyle {
        val pal = DocPreviewTheme.palette(darkPreview)
        return DrawStyle(
            ink = pal.inkPrimary,
            mutedInk = pal.inkMuted,
            headerBg = Paint().apply {
                color = if (darkPreview) pal.headerFill else Color.parseColor("#F5F7FA")
                style = Paint.Style.FILL
            },
            subHeaderBg = Paint().apply {
                color = if (darkPreview) pal.subHeaderFill else Color.parseColor("#FAFBFD")
                style = Paint.Style.FILL
            },
            totalBg = Paint().apply {
                color = if (darkPreview) pal.softTealFill else Color.parseColor("#F1F5F9")
                style = Paint.Style.FILL
            },
            zebraBg = Paint().apply {
                color = if (darkPreview) pal.zebraFill else Color.parseColor("#FCFCFD")
                style = Paint.Style.FILL
            },
            subBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (darkPreview) pal.borderMedium else Color.parseColor("#CBD5E1")
                style = Paint.Style.STROKE
                strokeWidth = 0.45f
            },
            rowBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (darkPreview) pal.borderMedium else Color.parseColor("#94A3B8")
                style = Paint.Style.STROKE
                strokeWidth = 0.55f
            },
            groupBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (darkPreview) pal.borderStrong else Color.parseColor("#1E293B")
                style = Paint.Style.STROKE
                strokeWidth = 0.85f
            },
            thickBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (darkPreview) pal.borderStrong else Color.BLACK
                style = Paint.Style.STROKE
                strokeWidth = 1.1f
            }
        )
    }

    fun pageCount(payload: ChildSurveyAgeReportPdfPayload): Int =
        if (payload.includeInstitutionSummaryPage) 2 else 1

    fun renderPageBitmap(
        ctx: Context?,
        payload: ChildSurveyAgeReportPdfPayload,
        pageIndex: Int,
        scale: Float = 3.5f,
        darkPreview: Boolean = false
    ): Bitmap {
        val effScale = scale.coerceIn(1f, 5f)
        val bmpW = (PAGE_W * effScale).toInt().coerceAtLeast(1)
        val bmpH = (PAGE_H * effScale).toInt().coerceAtLeast(1)
        val pal = DocPreviewTheme.palette(darkPreview)
        val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(pal.paperBg)
        c.scale(effScale, effScale)
        drawPage(ctx, c, payload, pageIndex, darkPreview)
        return bmp
    }

    fun renderPageRegionBitmap(
        ctx: Context?,
        payload: ChildSurveyAgeReportPdfPayload,
        pageIndex: Int,
        srcLeftNorm: Float,
        srcTopNorm: Float,
        srcRightNorm: Float,
        srcBottomNorm: Float,
        scale: Float,
        darkPreview: Boolean = false
    ): Bitmap? {
        val u0 = srcLeftNorm.coerceIn(0f, 1f)
        val v0 = srcTopNorm.coerceIn(0f, 1f)
        val u1 = srcRightNorm.coerceIn(0f, 1f)
        val v1 = srcBottomNorm.coerceIn(0f, 1f)
        if (u1 - u0 < 0.01f || v1 - v0 < 0.01f) return null

        val srcX = u0 * PAGE_W
        val srcY = v0 * PAGE_H
        val srcW = (u1 - u0) * PAGE_W
        val srcH = (v1 - v0) * PAGE_H

        val rawW = (srcW * scale).toInt().coerceAtLeast(1)
        val rawH = (srcH * scale).toInt().coerceAtLeast(1)
        val maxDim = 3200f
        val clampRatio = minOf(1f, maxDim / rawW.toFloat(), maxDim / rawH.toFloat())
        val effScale = (scale * clampRatio).coerceAtLeast(1f)

        val bmpW = (srcW * effScale).toInt().coerceAtLeast(1)
        val bmpH = (srcH * effScale).toInt().coerceAtLeast(1)
        val pal = DocPreviewTheme.palette(darkPreview)
        val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(pal.paperBg)
        c.scale(effScale, effScale)
        c.translate(-srcX, -srcY)
        drawPage(ctx, c, payload, pageIndex, darkPreview)
        return bmp
    }

    fun write(
        ctx: Context,
        payload: ChildSurveyAgeReportPdfPayload,
        out: OutputStream
    ) {
        val doc = PdfDocument()
        try {
            val total = pageCount(payload)
            for (idx in 0 until total) {
                val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, idx + 1).create())
                page.canvas.drawColor(Color.WHITE)
                drawPage(ctx, page.canvas, payload, idx, darkPreview = false)
                doc.finishPage(page)
            }
            doc.writeTo(out)
        } finally {
            doc.close()
        }
    }

    fun print(
        ctx: Context,
        payload: ChildSurveyAgeReportPdfPayload,
        jobName: String
    ) {
        val printManager = ctx.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val total = pageCount(payload)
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
                    .setPageCount(total)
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
                        write(ctx, payload, out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(
            jobName,
            adapter,
            PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4.asLandscape())
                .build()
        )
    }

    private fun drawPage(
        ctx: Context?,
        c: Canvas,
        payload: ChildSurveyAgeReportPdfPayload,
        pageIndex: Int,
        darkPreview: Boolean
    ) {
        if (pageIndex == 0) {
            drawPage1AgeWiseReport(ctx, c, payload, darkPreview)
        } else {
            drawPage2InstitutionSummary(ctx, c, payload, darkPreview)
        }
    }

    private fun drawHeaderBanner(
        ctx: Context?,
        c: Canvas,
        payload: ChildSurveyAgeReportPdfPayload,
        marginX: Float,
        contentW: Float,
        titleBoxText: String,
        bnFont: String,
        enFont: String,
        style: DrawStyle
    ): Float {
        val r = payload.report
        val cfg = r.config
        val schoolName = cfg.effectiveOwnSchoolName(payload.settings)
        val upazila = cfg.upazilaName.trim().ifBlank { DEFAULT_UPAZILA }
        val district = cfg.districtName.trim().ifBlank { DEFAULT_DISTRICT }
        val addrParts = buildList {
            add("$upazila, $district")
            if (r.villageFilter.isNotBlank()) add("গ্রাম: ${r.villageFilter}")
        }.joinToString("  •  ")

        val topY = 16f
        val logoSize = 38f
        if (payload.includeLogo) {
            val logoBmp = PdfGen.resolveLogoBitmap(ctx, "color")
            if (logoBmp != null) {
                val src = Rect(0, 0, logoBmp.width, logoBmp.height)
                val dst = RectF(marginX, topY, marginX + logoSize, topY + logoSize)
                c.drawBitmap(logoBmp, src, dst, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
            }
        }

        drawTextOnly(
            ctx = ctx,
            c = c,
            text = schoolName,
            l = marginX,
            top = topY + 2f,
            w = contentW,
            h = 20f,
            size = 14.5f,
            bold = true,
            align = Paint.Align.CENTER,
            bnFont = bnFont,
            enFont = enFont,
            style = style
        )
        drawTextOnly(
            ctx = ctx,
            c = c,
            text = addrParts,
            l = marginX,
            top = topY + 22f,
            w = contentW,
            h = 14f,
            size = 9.0f,
            bold = false,
            align = Paint.Align.CENTER,
            bnFont = bnFont,
            enFont = enFont,
            style = style,
            inkColor = style.mutedInk
        )

        val dividerY = topY + logoSize + 4f
        c.drawLine(marginX, dividerY, marginX + contentW, dividerY, style.thickBorderPaint)

        val boxW = 216f
        val boxH = 23f
        val boxL = marginX + (contentW - boxW) / 2f
        val boxTop = dividerY + 6f
        c.drawRect(boxL, boxTop, boxL + boxW, boxTop + boxH, style.thickBorderPaint)
        drawTextOnly(
            ctx = ctx,
            c = c,
            text = titleBoxText,
            l = boxL,
            top = boxTop,
            w = boxW,
            h = boxH,
            size = 12.2f,
            bold = true,
            align = Paint.Align.CENTER,
            bnFont = bnFont,
            enFont = enFont,
            style = style
        )
        return boxTop + boxH
    }

    private fun drawPage1AgeWiseReport(
        ctx: Context?,
        c: Canvas,
        payload: ChildSurveyAgeReportPdfPayload,
        darkPreview: Boolean
    ) {
        val style = styleFor(darkPreview)
        val bnFont = payload.settings.pdfFont.ifBlank { "noto_serif" }
        val enFont = payload.settings.pdfEnglishFont.ifBlank { "times_new_roman" }
        val r = payload.report
        val yearBn = bn(r.surveyYear.toString())
        val marginX = 34f
        val tableW = PAGE_W - marginX * 2f

        val titleText = if (payload.includeYearInTitle) {
            "বয়সভিত্তিক জরিপ রিপোর্ট ($yearBn)"
        } else {
            "বয়সভিত্তিক জরিপ রিপোর্ট"
        }

        var curY = drawHeaderBanner(ctx, c, payload, marginX, tableW, titleText, bnFont, enFont, style)
        curY += 6f

        val summaryLine = buildString {
            append("মোট খানা: ${bn(r.totalHouseholds.toString())}")
            append("  |  মোট শিশু: ${bn(r.totalChildren.toString())} (ছেলে ${bn(r.totalBoys.toString())}, মেয়ে ${bn(r.totalGirls.toString())})")
            append("  |  ঝরে পড়া: ${bn(r.dropoutTotal.toString())} (ছেলে ${bn(r.dropoutBoys.toString())}, মেয়ে ${bn(r.dropoutGirls.toString())})")
        }
        drawTextOnly(
            ctx = ctx,
            c = c,
            text = summaryLine,
            l = marginX,
            top = curY,
            w = tableW,
            h = 13f,
            size = 8.4f,
            bold = false,
            align = Paint.Align.LEFT,
            bnFont = bnFont,
            enFont = enFont,
            style = style
        )
        curY += 13f

        drawTextOnly(
            ctx = ctx,
            c = c,
            text = "বয়সভিত্তিক রিপোর্ট",
            l = marginX,
            top = curY,
            w = tableW * 0.6f,
            h = 14f,
            size = 9.4f,
            bold = true,
            align = Paint.Align.LEFT,
            bnFont = bnFont,
            enFont = enFont,
            style = style
        )
        drawTextOnly(
            ctx = ctx,
            c = c,
            text = "জরিপ বছর: $yearBn",
            l = marginX + tableW * 0.6f,
            top = curY,
            w = tableW * 0.4f,
            h = 14f,
            size = 8.0f,
            bold = false,
            align = Paint.Align.RIGHT,
            bnFont = bnFont,
            enFont = enFont,
            style = style,
            inkColor = style.mutedInk
        )
        curY += 15f

        val ageW = 48f
        val groupW = (tableW - ageW) / 6f
        val subW = groupW / 3f
        val h1 = 17f
        val h2 = 16f
        val headerH = h1 + h2
        val rowH = 21.6f
        val totalH = 23f

        val tableTop = curY
        c.drawRect(marginX, tableTop, marginX + tableW, tableTop + headerH, style.headerBg)

        // Age header spanning 2 rows
        drawTextOnly(
            ctx, c, "বয়স", marginX, tableTop, ageW, headerH,
            size = 8.6f, bold = true, align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont, style = style
        )

        val groupTitles = listOf(
            "নিজ বিদ্যালয়ে",
            "কিন্ডারগার্টেন",
            "মাদ্রাসা",
            "অন্যান্য",
            "বিদ্যালয় বহির্ভূত",
            "সর্বমোট"
        )
        groupTitles.forEachIndexed { gIdx, title ->
            val gx = marginX + ageW + gIdx * groupW
            drawTextOnly(
                ctx, c, title, gx, tableTop, groupW, h1,
                size = 8.3f, bold = true, align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont, style = style
            )
            c.drawLine(gx, tableTop + h1, gx + groupW, tableTop + h1, style.rowBorderPaint)
            val subTitles = listOf("ছেলে", "মেয়ে", "মোট")
            subTitles.forEachIndexed { sIdx, sub ->
                val sx = gx + sIdx * subW
                drawTextOnly(
                    ctx, c, sub, sx, tableTop + h1, subW, h2,
                    size = 7.7f, bold = true, align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont, style = style
                )
            }
        }
        c.drawLine(marginX, tableTop + headerH, marginX + tableW, tableTop + headerH, style.groupBorderPaint)

        curY = tableTop + headerH
        r.rows.forEachIndexed { rIdx, row ->
            if (rIdx % 2 == 1) {
                c.drawRect(marginX, curY, marginX + tableW, curY + rowH, style.zebraBg)
            }
            drawAgeRowCells(ctx, c, row, marginX, curY, ageW, groupW, subW, rowH, bold = false, bnFont = bnFont, enFont = enFont, style = style)
            curY += rowH
            c.drawLine(marginX, curY, marginX + tableW, curY, style.rowBorderPaint)
        }

        // Total row
        c.drawRect(marginX, curY, marginX + tableW, curY + totalH, style.totalBg)
        c.drawLine(marginX, curY, marginX + tableW, curY, style.groupBorderPaint)
        drawAgeRowCells(ctx, c, r.totalRow, marginX, curY, ageW, groupW, subW, totalH, bold = true, bnFont = bnFont, enFont = enFont, style = style)
        val tableBottom = curY + totalH

        // Draw crisp vertical borders (sub-columns light, group boundaries medium/strong, outer box thick)
        for (gIdx in 0..5) {
            val gx = marginX + ageW + gIdx * groupW
            c.drawLine(gx, tableTop, gx, tableBottom, style.groupBorderPaint)
            c.drawLine(gx + subW, tableTop + h1, gx + subW, tableBottom, style.subBorderPaint)
            c.drawLine(gx + subW * 2f, tableTop + h1, gx + subW * 2f, tableBottom, style.subBorderPaint)
        }
        c.drawRect(marginX, tableTop, marginX + tableW, tableBottom, style.thickBorderPaint)

        drawPageFooter(ctx, c, payload, pageIndex = 0, marginX = marginX, tableW = tableW, bottomY = PAGE_H - 16f, bnFont = bnFont, enFont = enFont, style = style)
    }

    private fun drawAgeRowCells(
        ctx: Context?,
        c: Canvas,
        row: SurveyAgeWiseReportRow,
        marginX: Float,
        top: Float,
        ageW: Float,
        groupW: Float,
        subW: Float,
        rowH: Float,
        bold: Boolean,
        bnFont: String,
        enFont: String,
        style: DrawStyle
    ) {
        val textSize = if (bold) 8.4f else 8.0f
        drawTextOnly(
            ctx, c, row.ageLabel, marginX, top, ageW, rowH,
            size = textSize, bold = bold, align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont, style = style
        )
        val groups = listOf(
            row.ownSchool,
            row.kindergarten,
            row.madrasa,
            row.otherInstitution,
            row.outOfSchool,
            row.rowTotal
        )
        groups.forEachIndexed { gIdx, bg ->
            val gx = marginX + ageW + gIdx * groupW
            val vals = listOf(bg.boys, bg.girls, bg.total)
            vals.forEachIndexed { sIdx, n ->
                drawTextOnly(
                    ctx, c, bn(n.toString()), gx + sIdx * subW, top, subW, rowH,
                    size = textSize, bold = bold, align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont, style = style
                )
            }
        }
    }

    private fun drawPage2InstitutionSummary(
        ctx: Context?,
        c: Canvas,
        payload: ChildSurveyAgeReportPdfPayload,
        darkPreview: Boolean
    ) {
        val style = styleFor(darkPreview)
        val bnFont = payload.settings.pdfFont.ifBlank { "noto_serif" }
        val enFont = payload.settings.pdfEnglishFont.ifBlank { "times_new_roman" }
        val r = payload.report
        val yearBn = bn(r.surveyYear.toString())
        val marginX = 34f
        val tableW = PAGE_W - marginX * 2f

        var curY = drawHeaderBanner(
            ctx, c, payload, marginX, tableW,
            titleBoxText = "প্রতিষ্ঠানভিত্তিক সারসংক্ষেপ ($yearBn)",
            bnFont = bnFont, enFont = enFont, style = style
        )
        curY += 8f

        // 1. Category distribution table
        drawTextOnly(
            ctx, c, "ধরন অনুযায়ী শিশু সংখ্যা ও শতকরা হার",
            marginX, curY, tableW, 14f, size = 9.4f, bold = true, align = Paint.Align.LEFT,
            bnFont = bnFont, enFont = enFont, style = style
        )
        curY += 15f

        val catColWidths = floatArrayOf(240f, 110f, 110f, 120f, tableW - 580f)
        val catHeaders = listOf("প্রতিষ্ঠান / অবস্থান", "ছেলে", "মেয়ে", "মোট", "শতকরা হার")
        val catHeaderH = 20f
        c.drawRect(marginX, curY, marginX + tableW, curY + catHeaderH, style.headerBg)
        var cx = marginX
        catHeaders.forEachIndexed { idx, label ->
            val w = catColWidths[idx]
            drawTextOnly(ctx, c, label, cx, curY, w, catHeaderH, size = 8.4f, bold = true, align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont, style = style)
            if (idx > 0) c.drawLine(cx, curY, cx, curY + catHeaderH, style.rowBorderPaint)
            cx += w
        }
        c.drawRect(marginX, curY, marginX + tableW, curY + catHeaderH, style.groupBorderPaint)
        curY += catHeaderH

        val tr = r.totalRow
        val totalBase = tr.rowTotal.total.coerceAtLeast(1)
        val catRows = listOf(
            "নিজ বিদ্যালয়ে" to tr.ownSchool,
            "কিন্ডারগার্টেন" to tr.kindergarten,
            "মাদ্রাসা" to tr.madrasa,
            "অন্যান্য প্রতিষ্ঠান" to tr.otherInstitution,
            "বিদ্যালয় বহির্ভূত (অভর্তি ও ঝরে পড়া)" to tr.outOfSchool,
            "সর্বমোট" to tr.rowTotal
        )
        val catRowH = 19.5f
        catRows.forEachIndexed { rIdx, (label, bg) ->
            val isTotal = rIdx == catRows.lastIndex
            if (isTotal) {
                c.drawRect(marginX, curY, marginX + tableW, curY + catRowH, style.totalBg)
            } else if (rIdx % 2 == 1) {
                c.drawRect(marginX, curY, marginX + tableW, curY + catRowH, style.zebraBg)
            }
            val pct = if (tr.rowTotal.total > 0) {
                bn(String.format(Locale.US, "%.1f%%", bg.total * 100.0 / totalBase))
            } else "০.০%"
            val vals = listOf(label, bn(bg.boys.toString()), bn(bg.girls.toString()), bn(bg.total.toString()), pct)
            var x = marginX
            vals.forEachIndexed { cIdx, txt ->
                val w = catColWidths[cIdx]
                drawTextOnly(
                    ctx, c, txt, x, curY, w, catRowH,
                    size = if (isTotal) 8.4f else 8.1f,
                    bold = isTotal,
                    align = if (cIdx == 0) Paint.Align.LEFT else Paint.Align.CENTER,
                    bnFont = bnFont, enFont = enFont, style = style
                )
                if (cIdx > 0) c.drawLine(x, curY, x, curY + catRowH, style.subBorderPaint)
                x += w
            }
            c.drawRect(marginX, curY, marginX + tableW, curY + catRowH, if (isTotal) style.groupBorderPaint else style.rowBorderPaint)
            curY += catRowH
        }

        curY += 12f
        drawTextOnly(
            ctx, c, "জরিপকৃত বহিরাগত প্রতিষ্ঠানের শ্রেণিবিন্যাস (অটো-ডিটেক্ট ও সেটিংস অনুযায়ী)",
            marginX, curY, tableW, 14f, size = 9.4f, bold = true, align = Paint.Align.LEFT,
            bnFont = bnFont, enFont = enFont, style = style
        )
        curY += 15f

        val extWidths = floatArrayOf(42f, 290f, 120f, 110f, 65f, 65f, tableW - 692f)
        val extHeaders = listOf("ক্রমিক", "প্রতিষ্ঠানের নাম", "গণ্য ধরন", "নির্ধারণ উৎস", "ছেলে", "মেয়ে", "মোট")
        val extHeaderH = 20f
        c.drawRect(marginX, curY, marginX + tableW, curY + extHeaderH, style.headerBg)
        cx = marginX
        extHeaders.forEachIndexed { idx, label ->
            val w = extWidths[idx]
            drawTextOnly(ctx, c, label, cx, curY, w, extHeaderH, size = 8.2f, bold = true, align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont, style = style)
            if (idx > 0) c.drawLine(cx, curY, cx, curY + extHeaderH, style.rowBorderPaint)
            cx += w
        }
        c.drawRect(marginX, curY, marginX + tableW, curY + extHeaderH, style.groupBorderPaint)
        curY += extHeaderH

        val stats = r.externalInstitutionStats
        val availBottom = PAGE_H - 36f
        val extRowH = 19f
        if (stats.isEmpty()) {
            c.drawRect(marginX, curY, marginX + tableW, curY + 26f, style.rowBorderPaint)
            drawTextOnly(
                ctx, c, "এই ফিল্টারে কোনো বহিরাগত প্রতিষ্ঠানের (কিন্ডারগার্টেন/মাদ্রাসা/অন্যান্য) শিশু পাওয়া যায়নি।",
                marginX, curY, tableW, 26f, size = 8.4f, bold = false, align = Paint.Align.CENTER,
                bnFont = bnFont, enFont = enFont, style = style, inkColor = style.mutedInk
            )
        } else {
            val maxRows = ((availBottom - curY) / extRowH).toInt().coerceAtLeast(1)
            val displayStats = stats.take(maxRows)
            displayStats.forEachIndexed { idx, st ->
                if (idx % 2 == 1) {
                    c.drawRect(marginX, curY, marginX + tableW, curY + extRowH, style.zebraBg)
                }
                val sourceTxt = if (st.isManualOverride) "সেটিংস নির্ধারিত" else "অটো-ডিটেক্ট"
                val vals = listOf(
                    bn((idx + 1).toString()),
                    st.institutionName,
                    st.resolvedCategory.labelBn,
                    sourceTxt,
                    bn(st.count.boys.toString()),
                    bn(st.count.girls.toString()),
                    bn(st.count.total.toString())
                )
                var x = marginX
                vals.forEachIndexed { cIdx, txt ->
                    val w = extWidths[cIdx]
                    drawTextOnly(
                        ctx, c, txt, x, curY, w, extRowH,
                        size = 8.0f,
                        bold = cIdx == 2,
                        align = if (cIdx == 1) Paint.Align.LEFT else Paint.Align.CENTER,
                        bnFont = bnFont, enFont = enFont, style = style
                    )
                    if (cIdx > 0) c.drawLine(x, curY, x, curY + extRowH, style.subBorderPaint)
                    x += w
                }
                c.drawRect(marginX, curY, marginX + tableW, curY + extRowH, style.rowBorderPaint)
                curY += extRowH
            }
            if (stats.size > displayStats.size) {
                drawTextOnly(
                    ctx, c, "... এবং আরও ${bn((stats.size - displayStats.size).toString())}টি প্রতিষ্ঠান",
                    marginX, curY + 2f, tableW, 13f, size = 7.6f, bold = false, align = Paint.Align.LEFT,
                    bnFont = bnFont, enFont = enFont, style = style, inkColor = style.mutedInk
                )
            }
        }

        drawPageFooter(ctx, c, payload, pageIndex = 1, marginX = marginX, tableW = tableW, bottomY = PAGE_H - 16f, bnFont = bnFont, enFont = enFont, style = style)
    }

    private fun drawPageFooter(
        ctx: Context?,
        c: Canvas,
        payload: ChildSurveyAgeReportPdfPayload,
        pageIndex: Int,
        marginX: Float,
        tableW: Float,
        bottomY: Float,
        bnFont: String,
        enFont: String,
        style: DrawStyle
    ) {
        val totalPages = pageCount(payload)
        val hmName = payload.report.config.headmasterName.trim()
        val leftSig = if (payload.includeSignatureFooter) {
            if (hmName.isNotBlank()) "প্রধান শিক্ষক: $hmName (স্বাক্ষর ও সিল)" else "প্রধান শিক্ষকের স্বাক্ষর ও সিল"
        } else ""
        if (leftSig.isNotEmpty()) {
            drawTextOnly(
                ctx, c, leftSig, marginX, bottomY - 11f, tableW * 0.65f, 13f,
                size = 7.4f, bold = false, align = Paint.Align.LEFT,
                bnFont = bnFont, enFont = enFont, style = style, inkColor = style.mutedInk
            )
        }
        val rightTxt = buildString {
            append("তারিখ: ${bn(ChildSurveyEngine.todayEntryDateStr())}")
            if (totalPages > 1) append("  •  পৃষ্ঠা ${bn((pageIndex + 1).toString())}/${bn(totalPages.toString())}")
        }
        drawTextOnly(
            ctx, c, rightTxt, marginX + tableW * 0.55f, bottomY - 11f, tableW * 0.45f, 13f,
            size = 7.4f, bold = false, align = Paint.Align.RIGHT,
            bnFont = bnFont, enFont = enFont, style = style, inkColor = style.mutedInk
        )
    }

    private fun drawTextOnly(
        ctx: Context?,
        c: Canvas,
        text: String,
        l: Float,
        top: Float,
        w: Float,
        h: Float,
        size: Float,
        bold: Boolean,
        align: Paint.Align = Paint.Align.CENTER,
        bnFont: String,
        enFont: String,
        style: DrawStyle,
        inkColor: Int = style.ink
    ) {
        if (text.isBlank()) return
        val padX = if (w <= 36f) 1.5f else 3f
        val availW = (w - padX * 2f).coerceAtLeast(4f)
        val availH = (h - 1.5f).coerceAtLeast(4f)
        val dp = PdfGen.dualPaint(ctx, size, bold, bnFont, enFont, inkColor)

        val hasBreak = text.contains("\n")
        val canWrap = hasBreak || h >= 18f && w >= 60f
        var lines = if (canWrap) wrapText(text, dp, availW) else listOf(text)

        while (dp.textSize > 4.6f) {
            val maxLineW = lines.maxOfOrNull { PdfGen.measureMixedText(it, dp) } ?: 0f
            val totalH = if (lines.size == 1) dp.textSize * 0.92f else lines.size * dp.textSize * 1.12f
            if (maxLineW <= availW && totalH <= availH) break
            dp.textSize = max(4.6f, dp.textSize - 0.25f)
            if (canWrap) lines = wrapText(text, dp, availW)
        }

        val lh = dp.textSize * 1.12f
        var curY = if (lines.size == 1) {
            top + h / 2f + dp.textSize * 0.30f
        } else {
            top + (h - lh * (lines.size - 1)) / 2f + dp.textSize * 0.30f
        }
        val xPos = when (align) {
            Paint.Align.LEFT -> l + padX
            Paint.Align.CENTER -> l + w / 2f
            Paint.Align.RIGHT -> l + w - padX
        }
        c.save()
        c.clipRect(RectF(l + 0.3f, top + 0.3f, l + w - 0.3f, top + h - 0.3f))
        lines.forEach { ln ->
            PdfGen.drawMixedText(c, ln, xPos, curY, dp, align)
            curY += lh
        }
        c.restore()
    }

    private fun wrapText(text: String, dp: PdfGen.DualPaint, maxW: Float): List<String> {
        val out = mutableListOf<String>()
        text.split("\n").forEach { para ->
            val words = para.split(" ")
            var cur = ""
            words.forEach { w ->
                val cand = if (cur.isEmpty()) w else "$cur $w"
                if (PdfGen.measureMixedText(cand, dp) <= maxW || cur.isEmpty()) {
                    cur = cand
                } else {
                    out += cur
                    cur = w
                }
            }
            if (cur.isNotEmpty() || para.isEmpty()) out += cur
        }
        return out
    }
}
