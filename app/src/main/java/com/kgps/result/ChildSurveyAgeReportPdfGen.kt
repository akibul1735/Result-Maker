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
import java.util.Locale
import kotlin.math.max

data class ChildSurveyAgeReportPdfPayload(
    val report: SurveyAgeWiseReport,
    val settings: Settings,
    val layout: SurveyAgeReportLayoutConfig = SurveyAgeReportLayoutConfig.classicDefault(),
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

    private fun effectiveEmisCode(payload: ChildSurveyAgeReportPdfPayload): String =
        payload.layout.emisCode.trim().ifBlank { payload.report.config.emisCode.trim() }

    private fun drawUnifiedHeader(
        ctx: Context?,
        c: Canvas,
        payload: ChildSurveyAgeReportPdfPayload,
        marginX: Float,
        contentW: Float,
        bnFont: String,
        enFont: String,
        style: DrawStyle
    ): Float {
        val r = payload.report
        val cfg = r.config
        val yearBn = bn(r.surveyYear.toString())
        val schoolName = cfg.effectiveOwnSchoolName(payload.settings)
        val upazila = cfg.upazilaName.trim().ifBlank { DEFAULT_UPAZILA }
        val district = cfg.districtName.trim().ifBlank { DEFAULT_DISTRICT }
        val emis = effectiveEmisCode(payload)

        var curY = 14f
        val defaultTitle = if (payload.includeYearInTitle) {
            "বয়স ভিত্তিক শিশু জরিপ একীভূত সারসংক্ষেপ ছক (ছক-খ) — $yearBn"
        } else {
            "বয়স ভিত্তিক শিশু জরিপ একীভূত সারসংক্ষেপ ছক (ছক-খ)"
        }
        val title = payload.layout.customReportTitle.trim().ifBlank { defaultTitle }
        drawTextOnly(
            ctx, c, title, marginX, curY, contentW, 18f,
            size = 13.6f, bold = true, align = Paint.Align.CENTER,
            bnFont = bnFont, enFont = enFont, style = style
        )
        curY += 18f

        val baseSub = buildString {
            append(
                payload.layout.customReportSubtitle.trim().ifBlank {
                    "ক্যাচমেন্ট এলাকার ০+ থেকে ১৪+ বছর বয়সী সকল শিশুর বয়স ও প্রতিষ্ঠানভিত্তিক পরিসংখ্যান"
                }
            )
            if (r.villageFilter.isNotBlank()) append("  •  গ্রাম: ${r.villageFilter}")
            if (!r.catchmentOnly && r.outsideCatchmentCount > 0) {
                append("  •  বাইরে থেকে আগতসহ")
            }
        }
        drawTextOnly(
            ctx, c, baseSub, marginX, curY, contentW, 13f,
            size = 9.0f, bold = false, align = Paint.Align.CENTER,
            bnFont = bnFont, enFont = enFont, style = style, inkColor = style.mutedInk
        )
        curY += 15f

        val emisDisplay = if (emis.isNotBlank()) bn(emis) else "......................."
        val infoH = 15f
        val seg1W = contentW * 0.40f
        val seg2W = contentW * 0.20f
        val seg3W = contentW * 0.22f
        val seg4W = contentW - seg1W - seg2W - seg3W

        drawTextOnly(
            ctx, c, "বিদ্যালয়ের নাম: $schoolName", marginX, curY, seg1W, infoH,
            size = 8.4f, bold = false, align = Paint.Align.LEFT,
            bnFont = bnFont, enFont = enFont, style = style
        )
        drawTextOnly(
            ctx, c, "EMIS কোড: $emisDisplay", marginX + seg1W, curY, seg2W, infoH,
            size = 8.4f, bold = false, align = Paint.Align.LEFT,
            bnFont = bnFont, enFont = enFont, style = style
        )
        drawTextOnly(
            ctx, c, "উপজেলা/থানা: $upazila", marginX + seg1W + seg2W, curY, seg3W, infoH,
            size = 8.4f, bold = false, align = Paint.Align.LEFT,
            bnFont = bnFont, enFont = enFont, style = style
        )
        drawTextOnly(
            ctx, c, "জেলা: $district", marginX + seg1W + seg2W + seg3W, curY, seg4W, infoH,
            size = 8.4f, bold = false, align = Paint.Align.RIGHT,
            bnFont = bnFont, enFont = enFont, style = style
        )
        return curY + infoH + 4f
    }

    private fun drawClassicNoLogoHeader(
        ctx: Context?,
        c: Canvas,
        payload: ChildSurveyAgeReportPdfPayload,
        marginX: Float,
        contentW: Float,
        titleBoxText: String,
        bnFont: String,
        enFont: String,
        style: DrawStyle,
        showSummaryLine: Boolean
    ): Float {
        val r = payload.report
        val cfg = r.config
        val schoolName = cfg.effectiveOwnSchoolName(payload.settings)
        val upazila = cfg.upazilaName.trim().ifBlank { DEFAULT_UPAZILA }
        val district = cfg.districtName.trim().ifBlank { DEFAULT_DISTRICT }
        val emis = effectiveEmisCode(payload)
        val addrParts = buildList {
            add("$upazila, $district")
            if (emis.isNotBlank()) add("EMIS কোড: ${bn(emis)}")
            if (r.villageFilter.isNotBlank()) add("গ্রাম: ${r.villageFilter}")
            if (r.catchmentOnly) add("শুধু ক্যাচমেন্ট এলাকা")
        }.joinToString("  •  ")

        var curY = 12f
        drawTextOnly(
            ctx = ctx,
            c = c,
            text = schoolName,
            l = marginX,
            top = curY,
            w = contentW,
            h = 18f,
            size = 14.0f,
            bold = true,
            align = Paint.Align.CENTER,
            bnFont = bnFont,
            enFont = enFont,
            style = style
        )
        curY += 17f
        drawTextOnly(
            ctx = ctx,
            c = c,
            text = addrParts,
            l = marginX,
            top = curY,
            w = contentW,
            h = 12f,
            size = 8.6f,
            bold = false,
            align = Paint.Align.CENTER,
            bnFont = bnFont,
            enFont = enFont,
            style = style,
            inkColor = style.mutedInk
        )
        curY += 13f
        c.drawLine(marginX, curY, marginX + contentW, curY, style.thickBorderPaint)
        curY += 4f

        val boxW = 248f
        val boxH = 20f
        val boxL = marginX + (contentW - boxW) / 2f
        c.drawRect(boxL, curY, boxL + boxW, curY + boxH, style.thickBorderPaint)
        drawTextOnly(
            ctx = ctx,
            c = c,
            text = titleBoxText,
            l = boxL,
            top = curY,
            w = boxW,
            h = boxH,
            size = 11.4f,
            bold = true,
            align = Paint.Align.CENTER,
            bnFont = bnFont,
            enFont = enFont,
            style = style
        )
        curY += boxH + 4f

        if (showSummaryLine) {
            val yearBn = bn(r.surveyYear.toString())
            val boyLabel = if (payload.layout.useBalokBalikaLabels) "বালক" else "ছেলে"
            val girlLabel = if (payload.layout.useBalokBalikaLabels) "বালিকা" else "মেয়ে"
            val summaryLeft = buildString {
                append("মোট খানা: ${bn(r.totalHouseholds.toString())}")
                append("  |  মোট শিশু: ${bn(r.totalChildren.toString())} ($boyLabel ${bn(r.totalBoys.toString())}, $girlLabel ${bn(r.totalGirls.toString())})")
                append("  |  ঝরে পড়া: ${bn(r.dropoutTotal.toString())}")
            }
            drawTextOnly(
                ctx, c, summaryLeft, marginX, curY, contentW * 0.78f, 13f,
                size = 8.2f, bold = false, align = Paint.Align.LEFT,
                bnFont = bnFont, enFont = enFont, style = style
            )
            drawTextOnly(
                ctx, c, "জরিপ বছর: $yearBn", marginX + contentW * 0.78f, curY, contentW * 0.22f, 13f,
                size = 8.2f, bold = false, align = Paint.Align.RIGHT,
                bnFont = bnFont, enFont = enFont, style = style, inkColor = style.mutedInk
            )
            curY += 14f
        }
        return curY
    }

    private fun formatAgeRowLabel(
        row: SurveyAgeWiseReportRow,
        layout: SurveyAgeReportLayoutConfig
    ): String {
        if (row.ageYears < 0) return row.ageLabel
        val base = if (layout.showYearSuffixOnAgeRows) {
            "${bn(row.ageYears.toString())}+ বছর"
        } else {
            row.ageLabel
        }
        return if (layout.showPrePrimaryAgeHint && (row.ageYears == 4 || row.ageYears == 5)) {
            "$base\n(প্রাক-প্রাথ.)"
        } else {
            base
        }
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
        val layout = payload.layout
        val yearBn = bn(r.surveyYear.toString())
        val marginX = 24f
        val tableW = PAGE_W - marginX * 2f

        val tableTop = if (layout.preset == SurveyAgeReportTemplatePreset.UNIFIED_FORM_KHA) {
            drawUnifiedHeader(ctx, c, payload, marginX, tableW, bnFont, enFont, style)
        } else {
            val defaultTitle = if (payload.includeYearInTitle) {
                "বয়সভিত্তিক জরিপ রিপোর্ট ($yearBn)"
            } else {
                "বয়সভিত্তিক জরিপ রিপোর্ট"
            }
            val titleText = layout.customReportTitle.trim().ifBlank { defaultTitle }
            drawClassicNoLogoHeader(
                ctx = ctx,
                c = c,
                payload = payload,
                marginX = marginX,
                contentW = tableW,
                titleBoxText = titleText,
                bnFont = bnFont,
                enFont = enFont,
                style = style,
                showSummaryLine = true
            )
        }

        val activeCols = layout.resolveColumns().ifEmpty {
            SurveyAgeReportLayoutConfig.classicDefault().resolveColumns()
        }

        val effectiveFooterMode = if (!payload.includeSignatureFooter) {
            SurveyAgeReportFooterMode.NONE
        } else {
            layout.footerMode
        }
        val footerReserve = when (effectiveFooterMode) {
            SurveyAgeReportFooterMode.THREE_OFFICERS -> 44f
            SurveyAgeReportFooterMode.HEADMASTER_ONLY -> 28f
            SurveyAgeReportFooterMode.NONE -> 22f
        }

        val ageW = when {
            layout.showPrePrimaryAgeHint -> 64f
            layout.showYearSuffixOnAgeRows -> 50f
            else -> 42f
        }
        val groupW = (tableW - ageW) / activeCols.size.toFloat()
        val subW = groupW / 3f

        val needsMultiLineHeader = activeCols.any { it.titleBn.length > 16 || groupW < 108f }
        val h1 = if (needsMultiLineHeader) 27f else 19f
        val h2 = 15f
        val headerH = h1 + h2

        val availBodyH = (PAGE_H - footerReserve - tableTop - headerH).coerceAtLeast(240f)
        val totalH = (availBodyH / 16f * 1.10f).coerceIn(20f, 26f)
        val rowH = ((availBodyH - totalH) / r.rows.size.coerceAtLeast(1)).coerceIn(15.5f, 26f)

        c.drawRect(marginX, tableTop, marginX + tableW, tableTop + headerH, style.headerBg)

        val ageHeaderText = if (layout.preset == SurveyAgeReportTemplatePreset.UNIFIED_FORM_KHA) {
            "বয়স\n(১ জানুয়ারি\nঅনুযায়ী)"
        } else {
            "বয়স"
        }
        drawTextOnly(
            ctx = ctx,
            c = c,
            text = ageHeaderText,
            l = marginX,
            top = tableTop,
            w = ageW,
            h = headerH,
            size = 8.2f,
            bold = true,
            align = Paint.Align.CENTER,
            bnFont = bnFont,
            enFont = enFont,
            style = style,
            forceWrap = true
        )

        val subTitles = if (layout.useBalokBalikaLabels) {
            listOf("বালক", "বালিকা", "মোট")
        } else {
            listOf("ছেলে", "মেয়ে", "মোট")
        }

        activeCols.forEachIndexed { gIdx, col ->
            val gx = marginX + ageW + gIdx * groupW
            drawTextOnly(
                ctx = ctx,
                c = c,
                text = col.titleBn,
                l = gx,
                top = tableTop,
                w = groupW,
                h = h1,
                size = if (groupW >= 118f) 8.3f else 7.6f,
                bold = true,
                align = Paint.Align.CENTER,
                bnFont = bnFont,
                enFont = enFont,
                style = style,
                forceWrap = true
            )
            c.drawLine(gx, tableTop + h1, gx + groupW, tableTop + h1, style.rowBorderPaint)
            subTitles.forEachIndexed { sIdx, sub ->
                val sx = gx + sIdx * subW
                drawTextOnly(
                    ctx = ctx,
                    c = c,
                    text = sub,
                    l = sx,
                    top = tableTop + h1,
                    w = subW,
                    h = h2,
                    size = if (subW >= 34f) 7.6f else 6.9f,
                    bold = true,
                    align = Paint.Align.CENTER,
                    bnFont = bnFont,
                    enFont = enFont,
                    style = style
                )
            }
        }
        c.drawLine(marginX, tableTop + headerH, marginX + tableW, tableTop + headerH, style.groupBorderPaint)

        var curY = tableTop + headerH
        r.rows.forEachIndexed { rIdx, row ->
            if (rIdx % 2 == 1) {
                c.drawRect(marginX, curY, marginX + tableW, curY + rowH, style.zebraBg)
            }
            drawDynamicAgeRowCells(
                ctx = ctx,
                c = c,
                row = row,
                columns = activeCols,
                layout = layout,
                marginX = marginX,
                top = curY,
                ageW = ageW,
                groupW = groupW,
                subW = subW,
                rowH = rowH,
                bold = false,
                bnFont = bnFont,
                enFont = enFont,
                style = style
            )
            curY += rowH
            c.drawLine(marginX, curY, marginX + tableW, curY, style.rowBorderPaint)
        }

        // Total row
        c.drawRect(marginX, curY, marginX + tableW, curY + totalH, style.totalBg)
        c.drawLine(marginX, curY, marginX + tableW, curY, style.groupBorderPaint)
        drawDynamicAgeRowCells(
            ctx = ctx,
            c = c,
            row = r.totalRow,
            columns = activeCols,
            layout = layout,
            marginX = marginX,
            top = curY,
            ageW = ageW,
            groupW = groupW,
            subW = subW,
            rowH = totalH,
            bold = true,
            bnFont = bnFont,
            enFont = enFont,
            style = style
        )
        val tableBottom = curY + totalH

        for (gIdx in 0 until activeCols.size) {
            val gx = marginX + ageW + gIdx * groupW
            c.drawLine(gx, tableTop, gx, tableBottom, style.groupBorderPaint)
            c.drawLine(gx + subW, tableTop + h1, gx + subW, tableBottom, style.subBorderPaint)
            c.drawLine(gx + subW * 2f, tableTop + h1, gx + subW * 2f, tableBottom, style.subBorderPaint)
        }
        c.drawRect(marginX, tableTop, marginX + tableW, tableBottom, style.thickBorderPaint)

        drawPageFooter(
            ctx = ctx,
            c = c,
            payload = payload,
            pageIndex = 0,
            marginX = marginX,
            tableW = tableW,
            bottomY = PAGE_H - 12f,
            bnFont = bnFont,
            enFont = enFont,
            style = style
        )
    }

    private fun drawDynamicAgeRowCells(
        ctx: Context?,
        c: Canvas,
        row: SurveyAgeWiseReportRow,
        columns: List<SurveyAgeReportColumnSpec>,
        layout: SurveyAgeReportLayoutConfig,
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
        val textSize = when {
            bold -> if (subW >= 34f) 8.4f else 7.6f
            subW >= 34f -> 8.0f
            else -> 7.2f
        }
        val ageLabel = formatAgeRowLabel(row, layout)
        drawTextOnly(
            ctx = ctx,
            c = c,
            text = ageLabel,
            l = marginX,
            top = top,
            w = ageW,
            h = rowH,
            size = if (ageLabel.contains('\n')) 7.0f else textSize,
            bold = bold,
            align = Paint.Align.CENTER,
            bnFont = bnFont,
            enFont = enFont,
            style = style,
            forceWrap = ageLabel.contains('\n')
        )
        val values = row.resolveColumnValues(columns)
        values.forEachIndexed { gIdx, bg ->
            val gx = marginX + ageW + gIdx * groupW
            val vals = listOf(bg.boys, bg.girls, bg.total)
            vals.forEachIndexed { sIdx, n ->
                drawTextOnly(
                    ctx = ctx,
                    c = c,
                    text = bn(n.toString()),
                    l = gx + sIdx * subW,
                    top = top,
                    w = subW,
                    h = rowH,
                    size = textSize,
                    bold = bold,
                    align = Paint.Align.CENTER,
                    bnFont = bnFont,
                    enFont = enFont,
                    style = style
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
        val layout = payload.layout
        val yearBn = bn(r.surveyYear.toString())
        val marginX = 24f
        val tableW = PAGE_W - marginX * 2f

        var curY = drawClassicNoLogoHeader(
            ctx = ctx,
            c = c,
            payload = payload,
            marginX = marginX,
            contentW = tableW,
            titleBoxText = "প্রতিষ্ঠানভিত্তিক সারসংক্ষেপ ($yearBn)",
            bnFont = bnFont,
            enFont = enFont,
            style = style,
            showSummaryLine = false
        )
        curY += 4f

        // 1. Category distribution table matching active layout columns
        drawTextOnly(
            ctx, c, "ধরন অনুযায়ী শিশু সংখ্যা ও শতকরা হার",
            marginX, curY, tableW, 14f, size = 9.4f, bold = true, align = Paint.Align.LEFT,
            bnFont = bnFont, enFont = enFont, style = style
        )
        curY += 15f

        val boyLabel = if (layout.useBalokBalikaLabels) "বালক" else "ছেলে"
        val girlLabel = if (layout.useBalokBalikaLabels) "বালিকা" else "মেয়ে"
        val catColWidths = floatArrayOf(280f, 100f, 100f, 110f, tableW - 590f)
        val catHeaders = listOf("প্রতিষ্ঠান / অবস্থান", boyLabel, girlLabel, "মোট", "শতকরা হার")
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
        val activeCols = layout.resolveColumns()
        val resolvedTotals = tr.resolveColumnValues(activeCols)
        val catRows = buildList {
            activeCols.forEachIndexed { idx, col ->
                if (col.kind != SurveyAgeReportColumnKind.TOTAL_SURVEYED) {
                    add(col.titleBn to resolvedTotals[idx])
                }
            }
            add("সর্বমোট" to tr.rowTotal)
        }
        val totalBase = tr.rowTotal.total.coerceAtLeast(1)
        val catRowH = if (catRows.size > 7) 17.5f else 19.5f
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

        curY += 10f
        drawTextOnly(
            ctx, c, "জরিপকৃত বহিরাগত প্রতিষ্ঠানের শ্রেণিবিন্যাস (অটো-ডিটেক্ট ও সেটিংস অনুযায়ী)",
            marginX, curY, tableW, 14f, size = 9.4f, bold = true, align = Paint.Align.LEFT,
            bnFont = bnFont, enFont = enFont, style = style
        )
        curY += 15f

        val extWidths = floatArrayOf(42f, 300f, 130f, 110f, 68f, 68f, tableW - 718f)
        val extHeaders = listOf("ক্রমিক", "প্রতিষ্ঠানের নাম", "গণ্য ধরন", "নির্ধারণ উৎস", boyLabel, girlLabel, "মোট")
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
        val footerReserve = if (!payload.includeSignatureFooter || layout.footerMode == SurveyAgeReportFooterMode.NONE) 22f else 42f
        val availBottom = PAGE_H - footerReserve
        val extRowH = 18.5f
        if (stats.isEmpty()) {
            c.drawRect(marginX, curY, marginX + tableW, curY + 26f, style.rowBorderPaint)
            drawTextOnly(
                ctx, c, "এই ফিল্টারে কোনো বহিরাগত প্রতিষ্ঠানের শিশু পাওয়া যায়নি।",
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

        drawPageFooter(
            ctx = ctx,
            c = c,
            payload = payload,
            pageIndex = 1,
            marginX = marginX,
            tableW = tableW,
            bottomY = PAGE_H - 12f,
            bnFont = bnFont,
            enFont = enFont,
            style = style
        )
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
        val effectiveMode = if (!payload.includeSignatureFooter) {
            SurveyAgeReportFooterMode.NONE
        } else {
            payload.layout.footerMode
        }
        val rightMeta = buildString {
            append("তারিখ: ${bn(ChildSurveyEngine.todayEntryDateStr())}")
            if (totalPages > 1) append("  •  পৃষ্ঠা ${bn((pageIndex + 1).toString())}/${bn(totalPages.toString())}")
        }

        when (effectiveMode) {
            SurveyAgeReportFooterMode.NONE -> {
                drawTextOnly(
                    ctx, c, rightMeta, marginX + tableW * 0.55f, bottomY - 12f, tableW * 0.45f, 13f,
                    size = 7.4f, bold = false, align = Paint.Align.RIGHT,
                    bnFont = bnFont, enFont = enFont, style = style, inkColor = style.mutedInk
                )
            }
            SurveyAgeReportFooterMode.HEADMASTER_ONLY -> {
                val hmName = payload.report.config.headmasterName.trim()
                val leftSig = if (hmName.isNotBlank()) {
                    "প্রধান শিক্ষক: $hmName (স্বাক্ষর ও সিল)"
                } else {
                    "প্রধান শিক্ষকের স্বাক্ষর ও সিল"
                }
                drawTextOnly(
                    ctx, c, leftSig, marginX, bottomY - 12f, tableW * 0.65f, 13f,
                    size = 7.6f, bold = false, align = Paint.Align.LEFT,
                    bnFont = bnFont, enFont = enFont, style = style, inkColor = style.mutedInk
                )
                drawTextOnly(
                    ctx, c, rightMeta, marginX + tableW * 0.55f, bottomY - 12f, tableW * 0.45f, 13f,
                    size = 7.4f, bold = false, align = Paint.Align.RIGHT,
                    bnFont = bnFont, enFont = enFont, style = style, inkColor = style.mutedInk
                )
            }
            SurveyAgeReportFooterMode.THREE_OFFICERS -> {
                val sigLineY = bottomY - 16f
                val sigW = 190f
                val leftCenter = marginX + tableW * 0.16f
                val midCenter = marginX + tableW * 0.50f
                val rightCenter = marginX + tableW * 0.84f

                val sigPairs = listOf(
                    leftCenter to "প্রধান শিক্ষকের স্বাক্ষর ও সিল",
                    midCenter to "সহকারী উপজেলা/থানা শিক্ষা অফিসারের স্বাক্ষর",
                    rightCenter to "উপজেলা/থানা শিক্ষা অফিসারের স্বাক্ষর"
                )
                sigPairs.forEach { (centerX, label) ->
                    c.drawLine(
                        centerX - sigW / 2f,
                        sigLineY,
                        centerX + sigW / 2f,
                        sigLineY,
                        style.groupBorderPaint
                    )
                    drawTextOnly(
                        ctx = ctx,
                        c = c,
                        text = label,
                        l = centerX - sigW / 2f - 8f,
                        top = sigLineY + 2f,
                        w = sigW + 16f,
                        h = 13f,
                        size = 7.6f,
                        bold = false,
                        align = Paint.Align.CENTER,
                        bnFont = bnFont,
                        enFont = enFont,
                        style = style
                    )
                }
                if (totalPages > 1) {
                    drawTextOnly(
                        ctx, c, "পৃষ্ঠা ${bn((pageIndex + 1).toString())}/${bn(totalPages.toString())}",
                        marginX + tableW - 70f, sigLineY - 14f, 70f, 12f,
                        size = 7.0f, bold = false, align = Paint.Align.RIGHT,
                        bnFont = bnFont, enFont = enFont, style = style, inkColor = style.mutedInk
                    )
                }
            }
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
        style: DrawStyle,
        inkColor: Int = style.ink,
        forceWrap: Boolean = false
    ) {
        if (text.isBlank()) return
        val padX = if (w <= 36f) 1.2f else 2.6f
        val availW = (w - padX * 2f).coerceAtLeast(4f)
        val availH = (h - 1.5f).coerceAtLeast(4f)
        val dp = PdfGen.dualPaint(ctx, size, bold, bnFont, enFont, inkColor)

        val hasBreak = text.contains("\n")
        val canWrap = forceWrap || hasBreak || (h >= 18f && w >= 60f)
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
