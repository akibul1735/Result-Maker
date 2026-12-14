package com.kgps.result

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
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
import kotlin.math.max

data class ChildSurveyPdfPayload(
    val tables: SurveyResolvedTables,
    val settings: Settings,
    val institutions: List<SurveyInstitutionGroup> = emptyList(),
    val households: List<SurveyHouseholdSummary> = emptyList(),
    val includeBreakdownPage: Boolean = true
)

object ChildSurveyPdfGen {
    const val PAGE_W = 842
    const val PAGE_H = 595

    private data class DrawStyle(
        val ink: Int,
        val mutedInk: Int,
        val headerBg: Paint,
        val subHeaderBg: Paint,
        val totalBg: Paint,
        val zebraBg: Paint,
        val borderPaint: Paint,
        val thickBorderPaint: Paint
    )

    private fun styleFor(darkPreview: Boolean): DrawStyle {
        val pal = DocPreviewTheme.palette(darkPreview)
        return DrawStyle(
            ink = pal.inkPrimary,
            mutedInk = pal.inkMuted,
            headerBg = Paint().apply { color = pal.headerFill; style = Paint.Style.FILL },
            subHeaderBg = Paint().apply { color = pal.subHeaderFill; style = Paint.Style.FILL },
            totalBg = Paint().apply { color = pal.softTealFill; style = Paint.Style.FILL },
            zebraBg = Paint().apply { color = pal.zebraFill; style = Paint.Style.FILL },
            borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.borderMedium
                style = Paint.Style.STROKE
                strokeWidth = 0.65f
            },
            thickBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.borderStrong
                style = Paint.Style.STROKE
                strokeWidth = 1.05f
            }
        )
    }

    fun pageCount(payload: ChildSurveyPdfPayload): Int =
        if (payload.includeBreakdownPage && (payload.institutions.isNotEmpty() || payload.households.isNotEmpty())) 3 else 2

    fun renderPageBitmap(
        ctx: Context?,
        payload: ChildSurveyPdfPayload,
        pageIndex: Int,
        scale: Float = 3f,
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
        payload: ChildSurveyPdfPayload,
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
        val maxDim = 3072f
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
        payload: ChildSurveyPdfPayload,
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
        payload: ChildSurveyPdfPayload,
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
        payload: ChildSurveyPdfPayload,
        pageIndex: Int,
        darkPreview: Boolean
    ) {
        when (pageIndex) {
            0 -> drawPage1(ctx, c, payload, darkPreview)
            1 -> drawPage2(ctx, c, payload, darkPreview)
            else -> drawPage3Breakdown(ctx, c, payload, darkPreview)
        }
    }

    private fun drawPage1(
        ctx: Context?,
        c: Canvas,
        payload: ChildSurveyPdfPayload,
        darkPreview: Boolean
    ) {
        val style = styleFor(darkPreview)
        val bnFont = payload.settings.pdfFont.ifBlank { "noto_serif" }
        val enFont = payload.settings.pdfEnglishFont.ifBlank { "times_new_roman" }
        val t = payload.tables
        val cfg = t.config
        val yearBn = bn(t.surveyYear.toString())
        val marginX = 18f
        val tableW = PAGE_W - marginX * 2f

        var curY = 14f
        drawTextOnly(
            ctx, c,
            "$yearBn শিক্ষাবছরের শিশুর জরিপ ও ভর্তিকৃত শিশুর তথ্য সম্পর্কিত ছক",
            marginX, curY, tableW, 16f, 10.2f, bold = true, bnFont = bnFont, enFont = enFont, style = style
        )
        curY += 17f

        val schoolTxt = payload.settings.school.trim().ifBlank { "বিদ্যালয়ের নাম" }
        val clusterTxt = cfg.clusterName.ifBlank { "—" }
        val upazilaTxt = cfg.upazilaName.ifBlank { DEFAULT_UPAZILA }
        val districtTxt = cfg.districtName.ifBlank { DEFAULT_DISTRICT }
        val metaLine = "বিদ্যালয় : $schoolTxt   |   ক্লাস্টার : $clusterTxt   |   উপজেলা : $upazilaTxt   |   জেলা : $districtTxt   |   জরিপ সাল : $yearBn   |   বয়স ভিত্তি: ${bn(cfg.ageCutoffDate)}"
        drawTextOnly(
            ctx, c, metaLine, marginX, curY, tableW, 14f, 7.6f,
            bold = false, align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont, style = style
        )
        curY += 15f

        drawTextOnly(
            ctx, c, "ছক-১", marginX, curY, tableW, 13f, 8.8f,
            bold = true, align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont, style = style
        )
        curY += 13f

        curY = drawTable1(ctx, c, t, marginX, curY, tableW, bnFont, enFont, style)
        curY += 8f

        drawTextOnly(
            ctx, c,
            "$yearBn শিক্ষাবছরের বিশেষ চাহিদাসম্পন্ন শিশুর জরিপ ও ভর্তিকৃত শিশুর তথ্য সম্পর্কিত ছক",
            marginX, curY, tableW, 14f, 9.2f, bold = true, bnFont = bnFont, enFont = enFont, style = style
        )
        curY += 14f
        drawTextOnly(
            ctx, c, "ছক-২", marginX, curY, tableW, 12f, 8.5f,
            bold = true, align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont, style = style
        )
        curY += 12f

        drawTable2(ctx, c, t, marginX, curY, tableW, bnFont, enFont, style)
    }

    private fun drawTable1(
        ctx: Context?,
        c: Canvas,
        t: SurveyResolvedTables,
        x: Float,
        y: Float,
        w: Float,
        bnFont: String,
        enFont: String,
        style: DrawStyle
    ): Float {
        val ageW = 26f
        val subW = (w - ageW) / 24f
        val h1 = 13.5f
        val h2 = 17.5f
        val h3 = 12.5f
        val headerH = h1 + h2 + h3
        val rowH = 13.6f

        // Header bands
        c.drawRect(x, y, x + w, y + headerH, style.headerBg)
        cell(ctx, c, "জরিপ অনুযায়ী শিশুর সংখ্যা\n(বিশেষ চাহিদাসম্পন্ন শিশু ব্যতিত)", x, y, ageW + subW * 3f, h1 + h2, 6.2f, true, bnFont = bnFont, enFont = enFont, style = style)
        cell(ctx, c, "প্রাক-প্রাথমিক শিক্ষা\n(বিশেষ চাহিদা ব্যতিত)", x + ageW + subW * 3f, y, subW * 3f, h1 + h2, 6.1f, true, bnFont = bnFont, enFont = enFont, style = style)
        cell(ctx, c, "ভর্তিকৃত শিশুর সংখ্যা (বিশেষ চাহিদাসম্পন্ন শিশু ব্যতিত) ${bn(t.surveyYear.toString())}", x + ageW + subW * 6f, y, subW * 18f, h1, 6.8f, true, bnFont = bnFont, enFont = enFont, style = style)

        val classLabels = listOf("১ম শ্রেণি", "২য় শ্রেণি", "৩য় শ্রেণি", "৪র্থ শ্রেণি", "৫ম শ্রেণি", "মোট (১ম-৫ম)")
        classLabels.forEachIndexed { idx, lbl ->
            val cx = x + ageW + subW * (6 + idx * 3)
            cell(ctx, c, lbl, cx, y + h1, subW * 3f, h2, 6.4f, true, bnFont = bnFont, enFont = enFont, style = style)
        }

        val y3 = y + h1 + h2
        cell(ctx, c, "বয়স", x, y3, ageW, h3, 6.3f, true, bnFont = bnFont, enFont = enFont, style = style)
        repeat(8) { grpIdx ->
            val gx = x + ageW + grpIdx * subW * 3f
            cell(ctx, c, "বালক", gx, y3, subW, h3, 5.7f, true, bnFont = bnFont, enFont = enFont, style = style)
            cell(ctx, c, "বালিকা", gx + subW, y3, subW, h3, 5.7f, true, bnFont = bnFont, enFont = enFont, style = style)
            cell(ctx, c, "মোট", gx + subW * 2f, y3, subW, h3, 5.7f, true, bnFont = bnFont, enFont = enFont, style = style)
        }

        var ry = y + headerH
        val allRows = t.table1Rows + t.table1Total
        allRows.forEachIndexed { rIdx, row ->
            val isTotal = row.ageYears < 0
            if (isTotal) {
                c.drawRect(x, ry, x + w, ry + rowH, style.totalBg)
            } else if (rIdx % 2 == 1) {
                c.drawRect(x, ry, x + w, ry + rowH, style.zebraBg)
            }
            cell(ctx, c, row.ageLabel, x, ry, ageW, rowH, 6.6f, bold = true, bnFont = bnFont, enFont = enFont, style = style)
            val groups = listOf(
                row.surveyedGeneral,
                row.prePrimary,
                row.cls1,
                row.cls2,
                row.cls3,
                row.cls4,
                row.cls5,
                row.total1To5
            )
            groups.forEachIndexed { gIdx, bg ->
                val gx = x + ageW + gIdx * subW * 3f
                val isBoldTotal = isTotal || gIdx == 7
                cell(ctx, c, bn(bg.boys.toString()), gx, ry, subW, rowH, 6.5f, isTotal, bnFont = bnFont, enFont = enFont, style = style)
                cell(ctx, c, bn(bg.girls.toString()), gx + subW, ry, subW, rowH, 6.5f, isTotal, bnFont = bnFont, enFont = enFont, style = style)
                cell(ctx, c, bn(bg.total.toString()), gx + subW * 2f, ry, subW, rowH, 6.6f, isBoldTotal || true, bnFont = bnFont, enFont = enFont, style = style)
            }
            ry += rowH
        }
        c.drawRect(x, y, x + w, ry, style.thickBorderPaint)
        return ry
    }

    private fun drawTable2(
        ctx: Context?,
        c: Canvas,
        t: SurveyResolvedTables,
        x: Float,
        y: Float,
        w: Float,
        bnFont: String,
        enFont: String,
        style: DrawStyle
    ): Float {
        val ageW = 26f
        val subW = (w - ageW) / 27f
        val h1 = 13.5f
        val h2 = 21.5f
        val h3 = 12f
        val headerH = h1 + h2 + h3
        val rowH = 13.2f

        c.drawRect(x, y, x + w, y + headerH, style.headerBg)
        cell(ctx, c, "জরিপ অনুযায়ী বিশেষ\nচাহিদাসম্পন্ন শিশুর সংখ্যা", x, y, ageW + subW * 3f, h1 + h2, 6.0f, true, bnFont = bnFont, enFont = enFont, style = style)
        cell(ctx, c, "বিশেষ চাহিদাসম্পন্ন শিশুর প্রকার", x + ageW + subW * 3f, y, subW * 6f, h1, 6.2f, true, bnFont = bnFont, enFont = enFont, style = style)
        cell(ctx, c, "সহনশীল মাত্রায়\n(ভর্তিযোগ্য)", x + ageW + subW * 3f, y + h1, subW * 3f, h2, 5.7f, true, bnFont = bnFont, enFont = enFont, style = style)
        cell(ctx, c, "তীব্রমাত্রায়\n(ভর্তিযোগ্য নয়)", x + ageW + subW * 6f, y + h1, subW * 3f, h2, 5.7f, true, bnFont = bnFont, enFont = enFont, style = style)

        cell(ctx, c, "ভর্তিকৃত বিশেষ চাহিদাসম্পন্ন শিশু ${bn(t.surveyYear.toString())}", x + ageW + subW * 9f, y, subW * 18f, h1, 6.6f, true, bnFont = bnFont, enFont = enFont, style = style)
        val classLabels = listOf("১ম শ্রেণি", "২য় শ্রেণি", "৩য় শ্রেণি", "৪র্থ শ্রেণি", "৫ম শ্রেণি", "মোট (১ম-৫ম)")
        classLabels.forEachIndexed { idx, lbl ->
            val cx = x + ageW + subW * (9 + idx * 3)
            cell(ctx, c, lbl, cx, y + h1, subW * 3f, h2, 6.1f, true, bnFont = bnFont, enFont = enFont, style = style)
        }

        val y3 = y + h1 + h2
        cell(ctx, c, "বয়স", x, y3, ageW, h3, 6.1f, true, bnFont = bnFont, enFont = enFont, style = style)
        repeat(9) { grpIdx ->
            val gx = x + ageW + grpIdx * subW * 3f
            cell(ctx, c, "বালক", gx, y3, subW, h3, 5.4f, true, bnFont = bnFont, enFont = enFont, style = style)
            cell(ctx, c, "বালিকা", gx + subW, y3, subW, h3, 5.4f, true, bnFont = bnFont, enFont = enFont, style = style)
            cell(ctx, c, "মোট", gx + subW * 2f, y3, subW, h3, 5.4f, true, bnFont = bnFont, enFont = enFont, style = style)
        }

        var ry = y + headerH
        val allRows = t.table2Rows + t.table2Total
        allRows.forEachIndexed { rIdx, row ->
            val isTotal = row.ageYears < 0
            if (isTotal) {
                c.drawRect(x, ry, x + w, ry + rowH, style.totalBg)
            } else if (rIdx % 2 == 1) {
                c.drawRect(x, ry, x + w, ry + rowH, style.zebraBg)
            }
            cell(ctx, c, row.ageLabel, x, ry, ageW, rowH, 6.4f, bold = true, bnFont = bnFont, enFont = enFont, style = style)
            val groups = listOf(
                row.surveyedCwsn,
                row.mildEligible,
                row.severeIneligible,
                row.cls1,
                row.cls2,
                row.cls3,
                row.cls4,
                row.cls5,
                row.total1To5
            )
            groups.forEachIndexed { gIdx, bg ->
                val gx = x + ageW + gIdx * subW * 3f
                cell(ctx, c, bn(bg.boys.toString()), gx, ry, subW, rowH, 6.2f, isTotal, bnFont = bnFont, enFont = enFont, style = style)
                cell(ctx, c, bn(bg.girls.toString()), gx + subW, ry, subW, rowH, 6.2f, isTotal, bnFont = bnFont, enFont = enFont, style = style)
                cell(ctx, c, bn(bg.total.toString()), gx + subW * 2f, ry, subW, rowH, 6.3f, true, bnFont = bnFont, enFont = enFont, style = style)
            }
            ry += rowH
        }
        c.drawRect(x, y, x + w, ry, style.thickBorderPaint)
        return ry
    }

    private fun drawPage2(
        ctx: Context?,
        c: Canvas,
        payload: ChildSurveyPdfPayload,
        darkPreview: Boolean
    ) {
        val style = styleFor(darkPreview)
        val bnFont = payload.settings.pdfFont.ifBlank { "noto_serif" }
        val enFont = payload.settings.pdfEnglishFont.ifBlank { "times_new_roman" }
        val t = payload.tables
        val yearBn = bn(t.surveyYear.toString())
        val schoolTxt = payload.settings.school.trim().ifBlank { "বিদ্যালয়ের নাম" }
        val marginX = 24f
        val tableW = PAGE_W - marginX * 2f

        var curY = 20f
        drawTextOnly(
            ctx, c,
            "$schoolTxt — শিশু জরিপ গতিবিধি ও ঝরে পড়ার তথ্য ($yearBn)",
            marginX, curY, tableW, 18f, 10.5f, bold = true, bnFont = bnFont, enFont = enFont, style = style
        )
        curY += 22f

        // 1. Movement table (4+..10+ + মোট)
        drawTextOnly(
            ctx, c,
            "বয়স ভিত্তিক ভর্তির গতিবিধি (৪+ থেকে ১০+)",
            marginX, curY, tableW, 14f, 8.8f, bold = true, align = Paint.Align.LEFT, bnFont = bnFont, enFont = enFont, style = style
        )
        curY += 16f

        val ageW = 36f
        val mvSubW = (tableW - ageW) / 18f
        val mh1 = 26f
        val mh2 = 15f
        val mvRowH = 18.5f
        c.drawRect(marginX, curY, marginX + tableW, curY + mh1 + mh2, style.headerBg)
        cell(ctx, c, "বয়স", marginX, curY, ageW, mh1 + mh2, 7.2f, true, bnFont = bnFont, enFont = enFont, style = style)

        val mvHeaders = listOf(
            "জরিপকৃত শিশু" to listOf("বালক", "বালিকা", "মোট"),
            "জরিপ থেকে নিজ বিদ্যালয়ে ভর্তি" to listOf("ছাত্র", "ছাত্রী", "মোট"),
            "জরিপ থেকে অন্য বিদ্যালয়ে ভর্তি" to listOf("ছাত্র", "ছাত্রী", "মোট"),
            "অভর্তি" to listOf("বালক", "বালিকা", "মোট"),
            "এ বছরে ঝরে পড়া" to listOf("ছাত্র", "ছাত্রী", "মোট"),
            "জরিপের বাহির থেকে আগত" to listOf("ছাত্র", "ছাত্রী", "মোট")
        )
        mvHeaders.forEachIndexed { idx, (title, subs) ->
            val gx = marginX + ageW + idx * mvSubW * 3f
            cell(ctx, c, title, gx, curY, mvSubW * 3f, mh1, 6.7f, true, bnFont = bnFont, enFont = enFont, style = style)
            subs.forEachIndexed { sIdx, sLbl ->
                cell(ctx, c, sLbl, gx + sIdx * mvSubW, curY + mh1, mvSubW, mh2, 6.4f, true, bnFont = bnFont, enFont = enFont, style = style)
            }
        }
        var ry = curY + mh1 + mh2
        (t.movementRows + t.movementTotal).forEachIndexed { idx, row ->
            val isTotal = row.ageYears < 0
            if (isTotal) {
                c.drawRect(marginX, ry, marginX + tableW, ry + mvRowH, style.totalBg)
            } else if (idx % 2 == 1) {
                c.drawRect(marginX, ry, marginX + tableW, ry + mvRowH, style.zebraBg)
            }
            cell(ctx, c, row.ageLabel, marginX, ry, ageW, mvRowH, 7.2f, true, bnFont = bnFont, enFont = enFont, style = style)
            val groups = listOf(row.surveyed, row.ownSchool, row.otherSchool, row.notEnrolled, row.dropoutThisYear, row.fromOutsideSurvey)
            groups.forEachIndexed { gIdx, bg ->
                val gx = marginX + ageW + gIdx * mvSubW * 3f
                cell(ctx, c, bn(bg.boys.toString()), gx, ry, mvSubW, mvRowH, 7.1f, isTotal, bnFont = bnFont, enFont = enFont, style = style)
                cell(ctx, c, bn(bg.girls.toString()), gx + mvSubW, ry, mvSubW, mvRowH, 7.1f, isTotal, bnFont = bnFont, enFont = enFont, style = style)
                cell(ctx, c, bn(bg.total.toString()), gx + mvSubW * 2f, ry, mvSubW, mvRowH, 7.2f, true, bnFont = bnFont, enFont = enFont, style = style)
            }
            ry += mvRowH
        }
        c.drawRect(marginX, curY, marginX + tableW, ry, style.thickBorderPaint)
        curY = ry + 20f

        // 2. Dropout Cohort Table (Page 8)
        val dhTitle = 16f
        val dh1 = 34f
        val dh2 = 16f
        val dRowH = 24f
        val dSubW = tableW / 18f

        c.drawRect(marginX, curY, marginX + tableW, curY + dhTitle + dh1 + dh2, style.headerBg)
        cell(ctx, c, "ঝরে পড়ার তথ্য (৫ বছর মেয়াদী কোহর্ট)", marginX, curY, tableW, dhTitle, 8.2f, true, bnFont = bnFont, enFont = enFont, style = style)
        val cohortHeaders = listOf(
            "৫ বছর আগে ১ম শ্রেণিতে\nভর্তিকৃত শিশুর সংখ্যা",
            "গত বছর চূড়ান্ত মূল্যায়নে\nঅংশগ্রহণকারী শিশুর সংখ্যা",
            "পুনরাবৃত্তি শিশুর সংখ্যা",
            "গত ৫ বছরে অন্য বিদ্যালয়ে\nগমনকৃত শিশুর সংখ্যা",
            "ঝরে পড়া শিশুর সংখ্যা",
            "ঝরে পড়ার হার (%)"
        )
        val dSubLabels = listOf("ছাত্র", "ছাত্রী", "মোট")
        cohortHeaders.forEachIndexed { idx, title ->
            val gx = marginX + idx * dSubW * 3f
            cell(ctx, c, title, gx, curY + dhTitle, dSubW * 3f, dh1, 6.5f, true, bnFont = bnFont, enFont = enFont, style = style)
            dSubLabels.forEachIndexed { sIdx, sLbl ->
                cell(ctx, c, sLbl, gx + sIdx * dSubW, curY + dhTitle + dh1, dSubW, dh2, 6.5f, true, bnFont = bnFont, enFont = enFont, style = style)
            }
        }
        val dValY = curY + dhTitle + dh1 + dh2
        val ds = t.dropoutSummary
        val cohortVals = listOf(
            Triple(bn(ds.enrolled5YearsAgo.boys.toString()), bn(ds.enrolled5YearsAgo.girls.toString()), bn(ds.enrolled5YearsAgo.total.toString())),
            Triple(bn(ds.appearedLastYearFinal.boys.toString()), bn(ds.appearedLastYearFinal.girls.toString()), bn(ds.appearedLastYearFinal.total.toString())),
            Triple(bn(ds.repeaters.boys.toString()), bn(ds.repeaters.girls.toString()), bn(ds.repeaters.total.toString())),
            Triple(bn(ds.transferred5Years.boys.toString()), bn(ds.transferred5Years.girls.toString()), bn(ds.transferred5Years.total.toString())),
            Triple(bn(ds.droppedOut.boys.toString()), bn(ds.droppedOut.girls.toString()), bn(ds.droppedOut.total.toString())),
            Triple(
                ChildSurveyEngine.formatPctBn(ds.dropoutRateBoysPct),
                ChildSurveyEngine.formatPctBn(ds.dropoutRateGirlsPct),
                ChildSurveyEngine.formatPctBn(ds.dropoutRateTotalPct)
            )
        )
        cohortVals.forEachIndexed { idx, (v1, v2, v3) ->
            val gx = marginX + idx * dSubW * 3f
            cell(ctx, c, v1, gx, dValY, dSubW, dRowH, 7.6f, false, bnFont = bnFont, enFont = enFont, style = style)
            cell(ctx, c, v2, gx + dSubW, dValY, dSubW, dRowH, 7.6f, false, bnFont = bnFont, enFont = enFont, style = style)
            cell(ctx, c, v3, gx + dSubW * 2f, dValY, dSubW, dRowH, 7.8f, true, bnFont = bnFont, enFont = enFont, style = style)
        }
        c.drawRect(marginX, curY, marginX + tableW, dValY + dRowH, style.thickBorderPaint)
        curY = dValY + dRowH + 18f

        // 3. Household & Institution quick stats summary box
        val totalHh = payload.households.size
        val totalMembers = payload.households.sumOf { it.household.totalFamilyMembers }
        val ownCount = payload.institutions.filter { it.isOwnSchool }.sumOf { it.items.size }
        val otherInstCount = payload.institutions.count { it.status == SurveyEducationStatus.OTHER_SCHOOL }
        val otherStudents = payload.institutions.filter { it.status == SurveyEducationStatus.OTHER_SCHOOL }.sumOf { it.items.size }
        val summaryText = "মোট খানা : ${bn(totalHh.toString())}টি (পরিবারের মোট সদস্য : ${bn(totalMembers.toString())} জন)   |   " +
            "নিজ বিদ্যালয় : ${bn(ownCount.toString())} জন   |   অন্য ${bn(otherInstCount.toString())}টি প্রতিষ্ঠান : ${bn(otherStudents.toString())} জন"
        c.drawRect(marginX, curY, marginX + tableW, curY + 26f, style.subHeaderBg)
        cell(ctx, c, summaryText, marginX, curY, tableW, 26f, 7.8f, true, bnFont = bnFont, enFont = enFont, style = style)

        // Signature footer
        val sigY = PAGE_H - 58f
        drawTextOnly(
            ctx, c,
            "জরিপকারীর স্বাক্ষর ও তারিখ\n__________________________",
            marginX + 16f, sigY, 210f, 34f, 8.0f, bold = false, align = Paint.Align.CENTER,
            bnFont = bnFont, enFont = enFont, style = style
        )
        val hmName = t.config.headmasterName.trim()
        val hmLabel = if (hmName.isNotEmpty()) {
            "প্রধান শিক্ষকের স্বাক্ষর ও সীল\n$hmName"
        } else {
            "প্রধান শিক্ষকের স্বাক্ষর ও সীল\n__________________________"
        }
        drawTextOnly(
            ctx, c,
            hmLabel,
            PAGE_W - marginX - 230f, sigY, 220f, 34f, 8.0f, bold = true, align = Paint.Align.CENTER,
            bnFont = bnFont, enFont = enFont, style = style
        )
    }

    private fun drawPage3Breakdown(
        ctx: Context?,
        c: Canvas,
        payload: ChildSurveyPdfPayload,
        darkPreview: Boolean
    ) {
        val style = styleFor(darkPreview)
        val bnFont = payload.settings.pdfFont.ifBlank { "noto_serif" }
        val enFont = payload.settings.pdfEnglishFont.ifBlank { "times_new_roman" }
        val t = payload.tables
        val marginX = 24f
        val fullW = PAGE_W - marginX * 2f
        val colGap = 16f
        val leftW = (fullW - colGap) * 0.46f
        val rightW = (fullW - colGap) * 0.54f

        var curY = 20f
        drawTextOnly(
            ctx, c,
            "প্রতিষ্ঠান ভেদে ও খানা ভিত্তিক শিশু জরিপের সারসংক্ষেপ (${bn(t.surveyYear.toString())})",
            marginX, curY, fullW, 18f, 10.2f, bold = true, bnFont = bnFont, enFont = enFont, style = style
        )
        curY += 24f

        // Left: Institutions breakdown (up to 22 rows)
        drawTextOnly(
            ctx, c, "১. বিদ্যালয় / প্রতিষ্ঠান ভেদে বিবরণ",
            marginX, curY, leftW, 14f, 8.5f, bold = true, align = Paint.Align.LEFT, bnFont = bnFont, enFont = enFont, style = style
        )
        val ly0 = curY + 16f
        val lw = floatArrayOf(leftW * 0.48f, leftW * 0.22f, leftW * 0.10f, leftW * 0.10f, leftW * 0.10f)
        c.drawRect(marginX, ly0, marginX + leftW, ly0 + 18f, style.headerBg)
        listOf("প্রতিষ্ঠান / অবস্থা", "ধরন", "বালক", "বালিকা", "মোট").forEachIndexed { idx, h ->
            val cx = marginX + lw.take(idx).sum()
            cell(ctx, c, h, cx, ly0, lw[idx], 18f, 6.8f, true, bnFont = bnFont, enFont = enFont, style = style)
        }
        var ly = ly0 + 18f
        val rowH = 17f
        val instSlice = payload.institutions.take(26)
        instSlice.forEachIndexed { idx, grp ->
            if (idx % 2 == 1) c.drawRect(marginX, ly, marginX + leftW, ly + rowH, style.zebraBg)
            cell(ctx, c, grp.institutionName, marginX, ly, lw[0], rowH, 6.8f, grp.isOwnSchool, Paint.Align.LEFT, bnFont, enFont, style = style)
            cell(ctx, c, grp.status.shortBn, marginX + lw[0], ly, lw[1], rowH, 6.5f, false, Paint.Align.CENTER, bnFont, enFont, style = style)
            cell(ctx, c, bn(grp.boys.toString()), marginX + lw[0] + lw[1], ly, lw[2], rowH, 6.8f, false, Paint.Align.CENTER, bnFont, enFont, style = style)
            cell(ctx, c, bn(grp.girls.toString()), marginX + lw[0] + lw[1] + lw[2], ly, lw[3], rowH, 6.8f, false, Paint.Align.CENTER, bnFont, enFont, style = style)
            cell(ctx, c, bn(grp.items.size.toString()), marginX + lw[0] + lw[1] + lw[2] + lw[3], ly, lw[4], rowH, 6.9f, true, Paint.Align.CENTER, bnFont, enFont, style = style)
            ly += rowH
        }
        c.drawRect(marginX, ly0, marginX + leftW, ly, style.thickBorderPaint)

        // Right: Households breakdown (top 26 households)
        val rx0 = marginX + leftW + colGap
        drawTextOnly(
            ctx, c, "২. খানা ও পরিবারের সদস্য বিবরণ (প্রথম ${bn(payload.households.take(26).size.toString())}টি খানা)",
            rx0, curY, rightW, 14f, 8.5f, bold = true, align = Paint.Align.LEFT, bnFont = bnFont, enFont = enFont, style = style
        )
        val rw = floatArrayOf(rightW * 0.14f, rightW * 0.28f, rightW * 0.17f, rightW * 0.12f, rightW * 0.11f, rightW * 0.18f)
        c.drawRect(rx0, ly0, rx0 + rightW, ly0 + 18f, style.headerBg)
        listOf("সিরিয়াল", "খানা প্রধান", "গ্রাম", "সদস্য", "শিশু", "নিজ/অন্য/অভর্তি").forEachIndexed { idx, h ->
            val cx = rx0 + rw.take(idx).sum()
            cell(ctx, c, h, cx, ly0, rw[idx], 18f, 6.5f, true, bnFont = bnFont, enFont = enFont, style = style)
        }
        var ry = ly0 + 18f
        payload.households.take(26).forEachIndexed { idx, hhSum ->
            if (idx % 2 == 1) c.drawRect(rx0, ry, rx0 + rightW, ry + rowH, style.zebraBg)
            val hh = hhSum.household
            val serialTxt = hhSum.serialLabel.ifBlank { bn((idx + 1).toString()) }
            val headTxt = if (hh.houseNo.isNotBlank()) "${hh.houseNo}: ${hh.headName}" else hh.headName.ifBlank { hh.id }
            val splitTxt = "${bn(hhSum.ownSchoolCount.toString())}/${bn(hhSum.otherSchoolCount.toString())}/${bn(hhSum.notEnrolledCount.toString())}"
            cell(ctx, c, serialTxt, rx0, ry, rw[0], rowH, 6.4f, true, Paint.Align.CENTER, bnFont, enFont, style = style)
            cell(ctx, c, headTxt, rx0 + rw[0], ry, rw[1], rowH, 6.5f, false, Paint.Align.LEFT, bnFont, enFont, style = style)
            cell(ctx, c, hh.village.ifBlank { "-" }, rx0 + rw[0] + rw[1], ry, rw[2], rowH, 6.4f, false, Paint.Align.LEFT, bnFont, enFont, style = style)
            cell(ctx, c, "${bn(hh.totalFamilyMembers.toString())} জন", rx0 + rw[0] + rw[1] + rw[2], ry, rw[3], rowH, 6.6f, true, Paint.Align.CENTER, bnFont, enFont, style = style)
            cell(ctx, c, bn(hhSum.items.size.toString()), rx0 + rw[0] + rw[1] + rw[2] + rw[3], ry, rw[4], rowH, 6.6f, false, Paint.Align.CENTER, bnFont, enFont, style = style)
            cell(ctx, c, splitTxt, rx0 + rw[0] + rw[1] + rw[2] + rw[3] + rw[4], ry, rw[5], rowH, 6.5f, false, Paint.Align.CENTER, bnFont, enFont, style = style)
            ry += rowH
        }
        c.drawRect(rx0, ly0, rx0 + rightW, ry, style.thickBorderPaint)
    }

    private fun cell(
        ctx: Context?,
        c: Canvas,
        text: String,
        l: Float,
        top: Float,
        w: Float,
        h: Float,
        size: Float,
        bold: Boolean = false,
        align: Paint.Align = Paint.Align.CENTER,
        bnFont: String,
        enFont: String,
        style: DrawStyle
    ) {
        c.drawRect(l, top, l + w, top + h, style.borderPaint)
        if (text.isNotBlank()) {
            drawTextOnly(ctx, c, text, l, top, w, h, size, bold, align, bnFont, enFont, style)
        }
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
        style: DrawStyle
    ) {
        if (text.isBlank()) return
        val padX = if (w <= 30f) 1.0f else 2.2f
        val availW = (w - padX * 2f).coerceAtLeast(4f)
        val availH = (h - 1.2f).coerceAtLeast(4f)
        val dp = PdfGen.dualPaint(ctx, size, bold, bnFont, enFont, style.ink)

        val hasBreak = text.contains("\n")
        val canWrap = hasBreak || h >= 17f
        var lines = if (canWrap) wrapText(text, dp, availW) else listOf(text)

        while (dp.textSize > 4.2f) {
            val maxLineW = lines.maxOfOrNull { PdfGen.measureMixedText(it, dp) } ?: 0f
            val totalH = if (lines.size == 1) dp.textSize * 0.92f else lines.size * dp.textSize * 1.12f
            if (maxLineW <= availW && totalH <= availH) break
            dp.textSize = max(4.2f, dp.textSize - 0.25f)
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
