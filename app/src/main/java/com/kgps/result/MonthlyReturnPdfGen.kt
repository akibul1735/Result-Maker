package com.kgps.result

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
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

object MonthlyReturnPdfGen {
    // Legal Landscape (14 x 8.5 inch at 72 dpi)
    const val PAGE_W = 1008
    const val PAGE_H = 612

    private const val INK = Color.BLACK

    private data class ReturnDrawStyle(
        val ink: Int,
        val borderPaint: Paint,
        val thickBorderPaint: Paint
    )

    private fun styleFor(darkPreview: Boolean): ReturnDrawStyle {
        val pal = DocPreviewTheme.palette(darkPreview)
        return ReturnDrawStyle(
            ink = if (darkPreview) pal.inkBlack else INK,
            borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (darkPreview) pal.borderMedium else INK
                style = Paint.Style.STROKE
                strokeWidth = 0.38f
            },
            thickBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (darkPreview) pal.borderStrong else INK
                style = Paint.Style.STROKE
                strokeWidth = 0.55f
            }
        )
    }

    fun renderPageBitmap(
        ctx: Context,
        resolved: ResolvedMonthlyReturn,
        pageIndex: Int, // 0 or 1
        scale: Float = 2.0f,
        darkPreview: Boolean = false
    ): Bitmap {
        val pal = DocPreviewTheme.palette(darkPreview)
        val bmp = Bitmap.createBitmap(
            (PAGE_W * scale).toInt(),
            (PAGE_H * scale).toInt(),
            Bitmap.Config.ARGB_8888
        )
        val c = Canvas(bmp)
        c.drawColor(pal.paperBg)
        c.scale(scale, scale)
        if (pageIndex == 0) {
            drawPage1(ctx, c, resolved, darkPreview = darkPreview)
        } else {
            drawPage2(ctx, c, resolved, darkPreview = darkPreview)
        }
        return bmp
    }

    fun renderPageRegionBitmap(
        ctx: Context,
        resolved: ResolvedMonthlyReturn,
        pageIndex: Int, // 0 or 1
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
        if (pageIndex == 0) {
            drawPage1(ctx, c, resolved, darkPreview = darkPreview)
        } else {
            drawPage2(ctx, c, resolved, darkPreview = darkPreview)
        }
        return bmp
    }

    fun write(
        ctx: Context,
        resolved: ResolvedMonthlyReturn,
        out: OutputStream
    ) {
        val doc = PdfDocument()
        try {
            val p1 = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create())
            p1.canvas.drawColor(Color.WHITE)
            drawPage1(ctx, p1.canvas, resolved, darkPreview = false)
            doc.finishPage(p1)

            val p2 = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 2).create())
            p2.canvas.drawColor(Color.WHITE)
            drawPage2(ctx, p2.canvas, resolved, darkPreview = false)
            doc.finishPage(p2)

            doc.writeTo(out)
        } finally {
            doc.close()
        }
    }

    fun print(
        ctx: Context,
        resolved: ResolvedMonthlyReturn,
        jobName: String
    ) {
        val printManager = ctx.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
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
                    .setPageCount(2)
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
                        write(ctx, resolved, out)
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
                .setMediaSize(PrintAttributes.MediaSize.NA_LEGAL.asLandscape())
                .build()
        )
    }

    // ==================== PAGE 1 ====================

    private fun drawPage1(
        ctx: Context?,
        c: Canvas,
        resolved: ResolvedMonthlyReturn,
        darkPreview: Boolean = false
    ) {
        val r = resolved.report
        val m = r.meta
        val fs = m.fontSizes
        val bnFont = m.bnFontId.ifBlank { "sutonny_mj" }
        val enFont = m.enFontId.ifBlank { "arimo" }
        val style = styleFor(darkPreview)

        // 1. Header Band (x = 18..723.4, y = 18..58.7) — no outer page margin frame, matching reference
        val hideHeaderSchool = m.isPdfPartHidden("SCHOOL_PROFILE", "SCHOOL_PROFILE:school_name")
        val upazilaTxt = m.upazila.ifBlank { DEFAULT_UPAZILA }
        val districtTxt = m.district.ifBlank { DEFAULT_DISTRICT }
        val topHeaderTitle = if (hideHeaderSchool) {
            "বিদ্যালয়ের মাসিক বিবরণী (রিটার্ন), উপজেলা শিক্ষা অফিস ।"
        } else {
            "বিদ্যালয়ের মাসিক বিবরণী (রিটার্ন), উপজেলা শিক্ষা অফিস, $upazilaTxt, $districtTxt ।"
        }
        drawCellTextOnly(
            ctx, c,
            topHeaderTitle,
            18.0f, 18.5f, 705.4f, 18.0f, fs.topHeaderTitlePt,
            bold = m.isBoldFor(ReturnBoldKeys.PAGE1_HEADER_TITLE, true),
            bnFont = bnFont, enFont = enFont, style = style
        )
        drawCellTextOnly(
            ctx, c,
            if (hideHeaderSchool) "" else m.formatTextForPdf(
                m.schoolName.ifBlank { "বিদ্যালয়ের নাম" },
                "SCHOOL_PROFILE", "SCHOOL_PROFILE:school_name"
            ),
            18.0f, 36.5f, 705.4f, 21.5f, fs.topSchoolNamePt,
            bold = m.isBoldFor(ReturnBoldKeys.PAGE1_SCHOOL_NAME, true),
            bnFont = bnFont, enFont = enFont, style = style
        )

        // Top-right 3-row status box (x = 723.4..990.2, y = 18.0..58.7) — outer border only, matching reference
        val bx = 723.4f
        val by = 18.0f
        val bw = 266.8f
        val r1H = 15.5f
        val r2H = 12.6f
        val r3H = 12.6f
        val monthBoxPt = fs.topMonthBoxPt.coerceIn(5.0f, 14.0f)
        val schoolNoValPt = fs.topSchoolNoPt.coerceIn(7.0f, 22.0f)
        val statusRowPt = fs.topStatusRowPt.coerceIn(5.0f, 14.0f)
        val topBoxCols = m.resolveScaledWidths(
            floatArrayOf(146f, bw - 154f),
            bw - 8f,
            listOf(ReturnColWidthKeys.TOP_MONTH_BOX, ReturnColWidthKeys.TOP_SCHOOL_NO_BOX)
        )
        val hideMonth = m.isPdfPartHidden("THIS_MONTH", "THIS_MONTH:month")
        val hideSchoolNo = m.isPdfPartHidden("THIS_MONTH", "THIS_MONTH:school_no")
        val hideDistance = m.isPdfPartHidden("THIS_MONTH", "THIS_MONTH:distance")
        val hideWorkingDays = m.isPdfPartHidden("THIS_MONTH", "THIS_MONTH:working_days")
        val hideTeachingDays = m.isPdfPartHidden("THIS_MONTH", "THIS_MONTH:teaching_days")
        val boldMonthSchoolNo = m.isBoldFor(ReturnBoldKeys.PAGE1_MONTH_SCHOOL_NO, true)
        val boldStatusRows = m.isBoldFor(ReturnBoldKeys.PAGE1_STATUS_DIST_DAYS, false)

        drawCellTextOnly(
            ctx, c,
            if (hideMonth) "মাস : " else "মাস : ${m.formatMonthTitleForPdf(r.year, r.month)}",
            bx + 6f, by, topBoxCols[0], r1H, monthBoxPt, bold = boldMonthSchoolNo, align = Paint.Align.LEFT,
            bnFont = bnFont, enFont = enFont, style = style
        )
        drawSchoolNoTextOnly(
            ctx, c,
            if (hideSchoolNo) "" else m.formatTextForPdf(m.schoolNumber, "THIS_MONTH", "THIS_MONTH:school_no"),
            bx + 6f + topBoxCols[0], by, topBoxCols[1], r1H,
            labelPt = monthBoxPt,
            valPt = schoolNoValPt,
            bold = boldMonthSchoolNo,
            bnFont = bnFont, enFont = enFont, style = style
        )
        drawCellTextOnly(
            ctx, c,
            if (hideDistance) "উপজেলা থেকে বিদ্যালয়ের দূরত্ব : " else "উপজেলা থেকে বিদ্যালয়ের দূরত্ব : ${m.formatTextForPdf(m.distanceFromUpazila, "THIS_MONTH", "THIS_MONTH:distance")}",
            bx, by + r1H, bw, r2H, statusRowPt, bold = boldStatusRows, align = Paint.Align.CENTER,
            bnFont = bnFont, enFont = enFont, style = style
        )
        drawCellTextOnly(
            ctx, c,
            if (hideWorkingDays) "কার্য দিবস সংখ্যা:" else "কার্য দিবস সংখ্যা: ${m.formatIntForPdf(resolved.workingDayStats.effectiveWorkingDays, false, true, "THIS_MONTH", "THIS_MONTH:working_days")}",
            bx, by + r1H + r2H, bw / 2f, r3H, statusRowPt, bold = boldStatusRows, align = Paint.Align.CENTER,
            bnFont = bnFont, enFont = enFont, style = style
        )
        drawCellTextOnly(
            ctx, c,
            if (hideTeachingDays) "পাঠ দিবস সংখ্যা :" else "পাঠ দিবস সংখ্যা : ${m.formatIntForPdf(resolved.workingDayStats.effectiveTeachingDays, false, true, "THIS_MONTH", "THIS_MONTH:teaching_days")}",
            bx + bw / 2f, by + r1H + r2H, bw / 2f, r3H, statusRowPt, bold = boldStatusRows, align = Paint.Align.CENTER,
            bnFont = bnFont, enFont = enFont, style = style
        )
        c.drawRect(bx, by, bx + bw, by + r1H + r2H + r3H, style.thickBorderPaint)

        // Address strip (x = 18.0..990.2, y = 59.5..75.5) with exact base dotted spans
        drawAddressStrip(ctx, c, m, 18.0f, 59.5f, 972.2f, 16.0f, fs.addressStripPt, fs.addressStripValuePt, bnFont, enFont, style)

        // 2. Upper Metadata Strip (Left 6 cols x = 18.0..817.3 + 17.2pt gutter + Right col x = 834.5..990.1, y = 76.9..129.0)
        drawUpperMetadataGrid(ctx, c, m, 18.0f, 76.9f, 799.3f, 52.1f, 834.5f, 155.6f, fs.upperMeta, fs.scholarshipTable, bnFont, enFont, style)

        // 3. Right Full-Height Column: বিদ্যালয়ের তথ্যাবলী (x = 834.5..990.1, y = 138.1..593.1)
        drawSchoolInfoSidebar(ctx, c, m, m.schoolInfoItems, 834.5f, 138.1f, 155.6f, 455.0f, fs.schoolInfoTable, fs.cubLeadersPt, bnFont, enFont, style)

        // 4. Middle-Left: শিক্ষক তথ্য (x = 18.0..817.3, y = 138.0..383.1)
        drawTeacherInfoTable(ctx, c, resolved, 18.0f, 138.0f, 799.3f, 245.1f, fs.teacherTable, fs.teacherBannerStatsPt, bnFont, enFont, style)

        // 5. Lower-Left Middle Row (flush-joined at x = 375.2):
        //    ছাত্র-ছাত্রীর তথ্য (x = 18.0..375.2) & জরিপ তথ্য (x = 375.2..817.3), y = 392.2..510.1
        drawStudentStatsTable(ctx, c, resolved, 18.0f, 392.2f, 357.2f, 117.9f, fs.studentTable, bnFont, enFont, style)
        drawSurveyTable(ctx, c, m, r.surveyRows, 375.2f, 392.2f, 442.1f, 117.9f, fs.surveyTable, bnFont, enFont, style)

        // 6. Bottom-Left Row (y = 519.2..593.1, h = 73.9) — Land/Tree/Tubewell joined flush at x = 18.0..375.2
        drawLandTable(ctx, c, m, 18.0f, 519.2f, 144.4f, 73.9f, fs.landTable, bnFont, enFont, style)
        drawTreeTable(ctx, c, m, 162.4f, 519.2f, 116.6f, 73.9f, fs.treeTable, bnFont, enFont, style)
        drawTubewellTable(ctx, c, m, 279.0f, 519.2f, 96.2f, 73.9f, fs.tubewellTable, bnFont, enFont, style)
        drawDropoutTable(ctx, c, m, r.dropoutSummary, 402.6f, 519.2f, 414.7f, 73.9f, fs.dropoutTable, bnFont, enFont, style)
    }

    private fun drawSchoolNoTextOnly(
        ctx: Context?,
        c: Canvas,
        schoolNo: String,
        l: Float,
        top: Float,
        w: Float,
        h: Float,
        labelPt: Float = 9.8f,
        valPt: Float = 14.2f,
        bold: Boolean = true,
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle
    ) {
        val label = "বিদ্যালয় নং : "
        val dpLabel = PdfGen.dualPaint(ctx, labelPt, bold, bnFont, enFont, style.ink)
        val dpVal = PdfGen.dualPaint(ctx, valPt, bold, bnFont, enFont, style.ink)
        val labelW = PdfGen.measureMixedText(label, dpLabel)
        val padX = 4f
        val baseline = top + h * 0.72f
        c.save()
        c.clipRect(RectF(l + 0.5f, top + 0.5f, l + w - 0.5f, top + h - 0.5f))
        PdfGen.drawMixedText(c, label, l + padX, baseline, dpLabel, Paint.Align.LEFT)
        if (schoolNo.isNotBlank()) {
            val avail = (w - labelW - padX * 2f).coerceAtLeast(16f)
            PdfGen.shrinkMixedToFit(dpVal, schoolNo, avail, minSize = 7.5f)
            PdfGen.drawMixedText(c, schoolNo, l + padX + labelW + 2f, baseline, dpVal, Paint.Align.LEFT)
        }
        c.restore()
    }

    private fun drawAddressStrip(
        ctx: Context?,
        c: Canvas,
        m: MonthlyReturnSchoolMeta,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        labelSizePt: Float,
        valueSizePt: Float,
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle
    ) {
        data class AddressFieldSpec(
            val label: String,
            val value: String,
            val labelX: Float,
            val dotStartX: Float,
            val dotEndX: Float
        )
        val hideAddress = m.isPdfPartHidden("SCHOOL_PROFILE", "SCHOOL_PROFILE:address_strip")
        fun cleanSingle(s: String) = s.replace("\n", " ").trim()
        // Exact Base PDF label starts & dotted span coordinates (aligned to table columns underneath)
        val specs = listOf(
            AddressFieldSpec("গ্রাম :", if (hideAddress) "" else cleanSingle(m.formatTextForPdf(m.village, "SCHOOL_PROFILE", "SCHOOL_PROFILE:address_strip", "SCHOOL_PROFILE:village")), 29.1f, 45.5f, 162.5f),
            AddressFieldSpec("ডাকঘর :", if (hideAddress) "" else cleanSingle(m.formatTextForPdf(m.postOffice, "SCHOOL_PROFILE", "SCHOOL_PROFILE:address_strip", "SCHOOL_PROFILE:post_office")), 207.7f, 233.0f, 324.9f),
            AddressFieldSpec("ইউনিয়ন/ পৌরসভা :", if (hideAddress) "" else cleanSingle(m.formatTextForPdf(m.unionOrPourashava, "SCHOOL_PROFILE", "SCHOOL_PROFILE:address_strip", "SCHOOL_PROFILE:union")), 343.7f, 402.5f, 494.4f),
            AddressFieldSpec("ওয়ার্ড নং :", if (hideAddress) "" else cleanSingle(m.formatTextForPdf(m.wardNo, "SCHOOL_PROFILE", "SCHOOL_PROFILE:address_strip", "SCHOOL_PROFILE:ward_no")), 508.2f, 540.0f, 586.0f),
            AddressFieldSpec("উপজেলা :", if (hideAddress) "" else cleanSingle(m.formatTextForPdf(m.upazila, "SCHOOL_PROFILE", "SCHOOL_PROFILE:address_strip", "SCHOOL_PROFILE:upazila")), 599.1f, 631.6f, 677.6f),
            AddressFieldSpec("জেলা :", if (hideAddress) "" else cleanSingle(m.formatTextForPdf(m.district, "SCHOOL_PROFILE", "SCHOOL_PROFILE:address_strip", "SCHOOL_PROFILE:district")), 702.6f, 723.2f, 771.6f),
            AddressFieldSpec("বিদ্যালয়ের ই-মেইল :", if (hideAddress) "" else cleanSingle(m.email), 777.5f, 834.4f, x + w)
        )
        val boldLabels = m.isBoldFor(ReturnBoldKeys.ADDRESS_STRIP_LABELS, true)
        val boldValues = m.isBoldFor(ReturnBoldKeys.ADDRESS_STRIP_VALUES, true)
        val boldEmail = m.isBoldFor(ReturnBoldKeys.ADDRESS_STRIP_EMAIL, false)
        val dpLabel = PdfGen.dualPaint(ctx, labelSizePt, boldLabels, bnFont, enFont, style.ink)
        val baseline = y + h * 0.66f
        val dotY = baseline + 2.2f
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.ink
            setStyle(Paint.Style.STROKE)
            strokeWidth = 0.35f
            pathEffect = DashPathEffect(floatArrayOf(0.9f, 1.1f), 0f)
        }
        specs.forEachIndexed { idx, spec ->
            val labelW = PdfGen.measureMixedText(spec.label, dpLabel)
            val safeLabelX = spec.labelX.coerceAtLeast(x)
            PdfGen.drawMixedText(c, spec.label, safeLabelX, baseline, dpLabel, Paint.Align.LEFT)
            val dotStart = maxOf(spec.dotStartX, safeLabelX + labelW + 2.5f).coerceAtMost(spec.dotEndX - 6f)
            val dotEnd = spec.dotEndX.coerceAtLeast(dotStart + 6f)
            val dotPath = Path().apply {
                moveTo(dotStart, dotY)
                lineTo(dotEnd, dotY)
            }
            c.drawPath(dotPath, dotPaint)

            if (spec.value.isNotBlank()) {
                val avail = (dotEnd - dotStart - 2f).coerceAtLeast(16f)
                val isEmail = idx == specs.lastIndex
                val valPaint = PdfGen.dualPaint(ctx, valueSizePt, if (isEmail) boldEmail else boldValues, bnFont, enFont, style.ink)
                PdfGen.shrinkMixedToFit(valPaint, spec.value, avail, minSize = 4.6f)
                val centerX = dotStart + (dotEnd - dotStart) / 2f
                PdfGen.drawMixedText(c, spec.value, centerX, baseline, valPaint, Paint.Align.CENTER)
            }
        }
    }

    private fun drawUpperMetadataGrid(
        ctx: Context?,
        c: Canvas,
        m: MonthlyReturnSchoolMeta,
        x: Float,
        y: Float,
        leftW: Float,
        h: Float,
        rightBoxX: Float,
        rightBoxW: Float,
        cfg: ReturnTableFontConfig,
        scholarshipCfg: ReturnTableFontConfig,
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle
    ) {
        // Cols 0..5 span 18.0..817.3 (799.3), Col 6 spans 834.5..990.1 (155.6)
        val widths = m.resolveScaledWidths(
            floatArrayOf(119.1f, 118.9f, 146.5f, 137.5f, 137.4f, 139.9f),
            leftW,
            listOf(
                ReturnColWidthKeys.META_COL_CLUSTER,
                ReturnColWidthKeys.META_COL_ESTABLISHED,
                ReturnColWidthKeys.META_COL_CODES,
                ReturnColWidthKeys.META_COL_MEETINGS,
                ReturnColWidthKeys.META_COL_BANK,
                ReturnColWidthKeys.META_COL_SCHOLARSHIP
            )
        )
        val labelRatioScale = m.colScaleFor(ReturnColWidthKeys.META_LABEL_RATIO)
        val boldMetaLabels = m.isBoldFor(ReturnBoldKeys.UPPER_META_LABELS, false)
        val boldMetaValues = m.isBoldFor(ReturnBoldKeys.UPPER_META_VALUES, false)
        val boldScholHeader = m.isBoldFor(ReturnBoldKeys.SCHOLARSHIP_HEADER, false)
        val boldScholBody = m.isBoldFor(ReturnBoldKeys.SCHOLARSHIP_BODY, false)
        val slotH = h / 3f
        var curX = x

        val hideClusterUapeo = m.isPdfPartHidden("OFFICERS_INSPECTION", "OFFICERS_INSPECTION:cluster_uapeo")
        val hideEstablished = m.isPdfPartHidden("SCHOOL_PROFILE", "SCHOOL_PROFILE:established_box")
        val hideCodes = m.isPdfPartHidden("SCHOOL_PROFILE", "SCHOOL_PROFILE:codes_box")
        val hideMeetings = m.isPdfPartHidden("OFFICERS_INSPECTION", "OFFICERS_INSPECTION:meetings")
        val hideBank = m.isPdfPartHidden("SCHOOL_PROFILE", "SCHOOL_PROFILE:bank_box")
        val hideScholarship = m.isPdfPartHidden("OFFICERS_INSPECTION", "OFFICERS_INSPECTION:scholarship")
        val hideInspection = m.isPdfPartHidden("OFFICERS_INSPECTION", "OFFICERS_INSPECTION:inspection")

        fun drawThreeLineBox(
            boxX: Float,
            colW: Float,
            rows: List<Pair<String, String>>,
            labelColFrac: Float,
            centerRightValue: Boolean = false
        ) {
            c.drawRect(boxX, y, boxX + colW, y + h, style.borderPaint)
            val scaledFrac = (labelColFrac * labelRatioScale).coerceIn(0.16f, 0.72f)
            rows.forEachIndexed { idx, (label, value) ->
                drawLabelValueSlot(
                    ctx, c, label, value,
                    boxX, y + idx * slotH, colW, slotH,
                    labelColFrac = scaledFrac,
                    centerRightValue = centerRightValue,
                    labelSize = cfg.headerPt,
                    valueSize = cfg.bodyPt,
                    labelBold = boldMetaLabels,
                    valueBold = boldMetaValues,
                    bnFont = bnFont, enFont = enFont, style = style
                )
            }
        }

        drawThreeLineBox(
            curX, widths[0],
            listOf(
                "ক্লাস্টার:" to if (hideClusterUapeo) "" else m.formatTextForPdf(m.cluster, "OFFICERS_INSPECTION", "OFFICERS_INSPECTION:cluster_uapeo", "OFFICERS_INSPECTION:cluster"),
                "UAPEO:" to if (hideClusterUapeo) "" else m.formatTextForPdf(m.uapeoName, "OFFICERS_INSPECTION", "OFFICERS_INSPECTION:cluster_uapeo", "OFFICERS_INSPECTION:uapeo_name"),
                "মোবাইল:" to if (hideClusterUapeo) "" else m.formatTextForPdf(m.uapeoMobile, "OFFICERS_INSPECTION", "OFFICERS_INSPECTION:cluster_uapeo", "OFFICERS_INSPECTION:uapeo_mobile")
            ),
            labelColFrac = 0.25f
        )
        curX += widths[0]
        drawThreeLineBox(
            curX, widths[1],
            listOf(
                "স্থাপিত :" to if (hideEstablished) "" else m.formatTextForPdf(m.establishedYear, "SCHOOL_PROFILE", "SCHOOL_PROFILE:established_box", "SCHOOL_PROFILE:established_year"),
                "নির্মাণ সন :" to if (hideEstablished) "" else m.formatTextForPdf(m.constructionYears, "SCHOOL_PROFILE", "SCHOOL_PROFILE:established_box", "SCHOOL_PROFILE:construction_years"),
                "পুনঃনির্মাণ সন :" to if (hideEstablished) "" else m.formatTextForPdf(m.reconstructionYears, "SCHOOL_PROFILE", "SCHOOL_PROFILE:established_box", "SCHOOL_PROFILE:reconstruction_years")
            ),
            labelColFrac = 0.42f
        )
        curX += widths[1]
        drawThreeLineBox(
            curX, widths[2],
            listOf(
                "EMIS কোড:" to if (hideCodes) "" else m.formatTextForPdf(m.emisCode, "SCHOOL_PROFILE", "SCHOOL_PROFILE:codes_box", "SCHOOL_PROFILE:emis_code"),
                "বিদ্যালয়ের কোড:" to if (hideCodes) "" else m.formatTextForPdf(m.schoolCode, "SCHOOL_PROFILE", "SCHOOL_PROFILE:codes_box", "SCHOOL_PROFILE:school_code"),
                "বিদ্যালয়ের গ্রেড:" to if (hideCodes) "" else m.formatTextForPdf(m.schoolGrade, "SCHOOL_PROFILE", "SCHOOL_PROFILE:codes_box", "SCHOOL_PROFILE:school_grade")
            ),
            labelColFrac = 0.34f
        )
        curX += widths[2]
        drawThreeLineBox(
            curX, widths[3],
            listOf(
                "SMC অনুমোদনের তারিখ:" to if (hideMeetings) "" else m.formatTextForPdf(m.smcApprovalDate, "OFFICERS_INSPECTION", "OFFICERS_INSPECTION:meetings", "OFFICERS_INSPECTION:smc_approval"),
                "SMC শেষ সভার তারিখ:" to if (hideMeetings) "" else m.formatTextForPdf(m.smcLastMeetingDate, "OFFICERS_INSPECTION", "OFFICERS_INSPECTION:meetings", "OFFICERS_INSPECTION:smc_meeting"),
                "স্টাফ শেষ সভার তারিখ:" to if (hideMeetings) "" else m.formatTextForPdf(m.staffLastMeetingDate, "OFFICERS_INSPECTION", "OFFICERS_INSPECTION:meetings", "OFFICERS_INSPECTION:staff_meeting")
            ),
            labelColFrac = 0.51f
        )
        curX += widths[3]
        drawThreeLineBox(
            curX, widths[4],
            listOf(
                "স্লিপ হিসাব নম্বর :" to if (hideBank) "" else m.formatTextForPdf(m.slipAccountNo, "SCHOOL_PROFILE", "SCHOOL_PROFILE:bank_box", "SCHOOL_PROFILE:slip_account"),
                "বিদ্যালয়ের হিসাব নম্বর :" to if (hideBank) "" else m.formatTextForPdf(m.schoolAccountNo, "SCHOOL_PROFILE", "SCHOOL_PROFILE:bank_box", "SCHOOL_PROFILE:school_account"),
                "প্রধান শিক্ষকের হিসাব নম্বর:" to if (hideBank) "" else m.formatTextForPdf(m.headTeacherAccountNo, "SCHOOL_PROFILE", "SCHOOL_PROFILE:bank_box", "SCHOOL_PROFILE:head_account")
            ),
            labelColFrac = 0.50f
        )
        curX += widths[4]

        // Col 5 (বৃত্তি পরীক্ষা ফলাফল mini 4x4 table — ONLY column with inner gridlines)
        val sc = m.scholarship
        val srHeights = floatArrayOf(11.3f, 11.3f, 11.3f, h - 33.9f)
        val scCols = m.resolveScaledWidths(
            floatArrayOf(46.0f, 22.9f, 48.1f, (139.9f - 46.0f - 22.9f - 48.1f)),
            widths[5],
            listOf(
                ReturnColWidthKeys.SCHOLARSHIP_LABEL_COLS,
                ReturnColWidthKeys.SCHOLARSHIP_VAL_COLS,
                ReturnColWidthKeys.SCHOLARSHIP_LABEL_COLS,
                ReturnColWidthKeys.SCHOLARSHIP_VAL_COLS
            )
        )
        val c1 = scCols[0]
        val c2 = scCols[1]
        val c3 = scCols[2]
        val c4 = scCols[3]
        cell(ctx, c, "বৃত্তি পরীক্ষা", curX, y, c1 + c2, srHeights[0], scholarshipCfg.titlePt, bold = boldScholHeader, bnFont = bnFont, enFont = enFont, style = style)
        cell(ctx, c, "ফলাফল", curX + c1 + c2, y, c3 + c4, srHeights[0], scholarshipCfg.headerPt, bold = boldScholHeader, bnFont = bnFont, enFont = enFont, style = style)

        val scRows = listOf(
            listOf("ডি আর ভুক্ত", if (hideScholarship) "" else m.formatTextForPdf(sc.drCount, "OFFICERS_INSPECTION", "OFFICERS_INSPECTION:scholarship", "OFFICERS_INSPECTION:sc_dr"), "ট্যালেন্ট", if (hideScholarship) "" else m.formatTextForPdf(sc.talentCount, "OFFICERS_INSPECTION", "OFFICERS_INSPECTION:scholarship", "OFFICERS_INSPECTION:sc_talent")),
            listOf("অংশগ্রহণ", if (hideScholarship) "" else m.formatTextForPdf(sc.appearedCount, "OFFICERS_INSPECTION", "OFFICERS_INSPECTION:scholarship", "OFFICERS_INSPECTION:sc_appeared"), "সাধারণ", if (hideScholarship) "" else m.formatTextForPdf(sc.generalCount, "OFFICERS_INSPECTION", "OFFICERS_INSPECTION:scholarship", "OFFICERS_INSPECTION:sc_general")),
            listOf("পাশ", if (hideScholarship) "" else m.formatTextForPdf(sc.passedCount, "OFFICERS_INSPECTION", "OFFICERS_INSPECTION:scholarship", "OFFICERS_INSPECTION:sc_passed"), "সম্পূরক", if (hideScholarship) "" else m.formatTextForPdf(sc.supplementaryCount, "OFFICERS_INSPECTION", "OFFICERS_INSPECTION:scholarship", "OFFICERS_INSPECTION:sc_supp"))
        )
        val scBodyPt = scholarshipCfg.bodyPt.coerceAtLeast(4.5f)
        var scY = y + srHeights[0]
        scRows.forEachIndexed { idx, row ->
            val rh = srHeights[idx + 1]
            cell(ctx, c, row[0], curX, scY, c1, rh, scBodyPt, bold = boldScholBody, align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont, padX = 1.2f, style = style)
            cell(ctx, c, row[1], curX + c1, scY, c2, rh, scBodyPt, bold = boldScholBody, align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)
            cell(ctx, c, row[2], curX + c1 + c2, scY, c3, rh, scBodyPt, bold = boldScholBody, align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont, padX = 1.2f, style = style)
            cell(ctx, c, row[3], curX + c1 + c2 + c3, scY, c4, rh, scBodyPt, bold = boldScholBody, align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)
            scY += rh
        }
        c.drawRect(x, y, x + leftW, y + h, style.thickBorderPaint)

        // Right box (Col 6): শেষ পরিদর্শন / পরিদর্শক / পদবী aligned cleanly with sidebar columns
        drawThreeLineBox(
            rightBoxX, rightBoxW,
            listOf(
                "শেষ পরিদর্শন :" to if (hideInspection) "" else m.formatTextForPdf(m.lastInspectionDate, "OFFICERS_INSPECTION", "OFFICERS_INSPECTION:inspection", "OFFICERS_INSPECTION:last_inspection"),
                "পরিদর্শক :" to if (hideInspection) "" else m.formatTextForPdf(m.inspectorName, "OFFICERS_INSPECTION", "OFFICERS_INSPECTION:inspection", "OFFICERS_INSPECTION:inspector_name"),
                "পদবী :" to if (hideInspection) "" else m.formatTextForPdf(m.inspectorDesignation, "OFFICERS_INSPECTION", "OFFICERS_INSPECTION:inspection", "OFFICERS_INSPECTION:inspector_desig")
            ),
            labelColFrac = 82.1f / rightBoxW,
            centerRightValue = true
        )
        c.drawRect(rightBoxX, y, rightBoxX + rightBoxW, y + h, style.thickBorderPaint)
    }

    private fun drawLabelValueSlot(
        ctx: Context?,
        c: Canvas,
        label: String,
        value: String,
        l: Float,
        top: Float,
        w: Float,
        h: Float,
        labelColFrac: Float,
        centerRightValue: Boolean = false,
        labelSize: Float,
        valueSize: Float,
        labelBold: Boolean = false,
        valueBold: Boolean = false,
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle
    ) {
        val padX = 2.5f
        val dpLabelProbe = PdfGen.dualPaint(ctx, labelSize, labelBold, bnFont, enFont, style.ink)
        val dpValProbe = PdfGen.dualPaint(ctx, valueSize, valueBold, bnFont, enFont, style.ink)
        val splitX = l + w * labelColFrac
        val labelColW = (splitX - l - 1.5f).coerceAtLeast(18f)
        val valColW = (l + w - splitX).coerceAtLeast(18f)
        val labelFitsSingle = PdfGen.measureMixedText(label, dpLabelProbe) <= (labelColW - padX)
        val hasLineBreak = value.contains('\n')
        val valueMaxLineW = value.split("\n").maxOfOrNull { PdfGen.measureMixedText(it, dpValProbe) } ?: 0f
        val valueFitsRight = value.isBlank() || valueMaxLineW <= (valColW - 2f)

        if (value.isBlank()) {
            drawWrappedOrShrunkCell(
                ctx, c, label, l, top, w, h,
                size = labelSize, bold = labelBold, align = Paint.Align.LEFT,
                bnFont = bnFont, enFont = enFont, padX = padX, allowSingleLineWrap = true, style = style
            )
            return
        }

        if ((valueFitsRight || hasLineBreak) && (labelFitsSingle || label.contains(" "))) {
            drawWrappedOrShrunkCell(
                ctx, c, label, l, top, labelColW + 1.5f, h,
                size = labelSize, bold = labelBold, align = Paint.Align.LEFT,
                bnFont = bnFont, enFont = enFont, padX = padX, allowSingleLineWrap = true, style = style
            )
            drawWrappedOrShrunkCell(
                ctx, c, value, splitX, top, valColW, h,
                size = valueSize, bold = valueBold,
                align = if (centerRightValue) Paint.Align.CENTER else Paint.Align.LEFT,
                bnFont = bnFont, enFont = enFont, padX = 1.5f, allowSingleLineWrap = hasLineBreak, style = style
            )
            return
        }

        val combined = "$label $value"
        drawWrappedOrShrunkCell(
            ctx, c, combined, l, top, w, h,
            size = valueSize, bold = valueBold || labelBold, align = Paint.Align.LEFT,
            bnFont = bnFont, enFont = enFont, padX = padX, allowSingleLineWrap = true, style = style
        )
    }

    private fun drawTeacherInfoTable(
        ctx: Context?,
        c: Canvas,
        resolved: ResolvedMonthlyReturn,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        cfg: ReturnTableFontConfig,
        bannerStatsPt: Float,
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle
    ) {
        val r = resolved.report
        val m = r.meta
        val hideBannerStats = m.isPdfPartHidden("TEACHERS_INFO", "TEACHERS_INFO:banner_stats")
        val boldBanner = m.isBoldFor(ReturnBoldKeys.TEACHER_TITLE_BANNER, true)
        val boldColHeaders = m.isBoldFor(ReturnBoldKeys.TEACHER_COL_HEADERS, false)
        val boldDataNames = m.isBoldFor(ReturnBoldKeys.TEACHER_DATA_NAMES, false)
        val boldDataOther = m.isBoldFor(ReturnBoldKeys.TEACHER_DATA_OTHER, false)

        val topH = 11.5f
        val barWidths = floatArrayOf(270f, 155f, 92f, 146f, w - 663f)
        val barTexts = if (hideBannerStats) {
            listOf(
                "শিক্ষক তথ্য",
                "অনুমোদিত শিক্ষক পদসংখ্যা:",
                "কর্মরত:",
                "শূন্যপদ (প্রধান শিক্ষক) :",
                "শূন্যপদ (সহকারী শিক্ষক):"
            )
        } else {
            listOf(
                "শিক্ষক তথ্য",
                "অনুমোদিত শিক্ষক পদসংখ্যা: ${m.formatIntForPdf(m.sanctionedTeacherPosts, false, true, "TEACHERS_INFO", "TEACHERS_INFO:banner_stats", "TEACHERS_INFO:sanctioned_posts")}",
                "কর্মরত: ${m.formatIntForPdf(r.teachers.size, false, true, "TEACHERS_INFO", "TEACHERS_INFO:banner_stats")}",
                "শূন্যপদ (প্রধান শিক্ষক) : ${m.formatIntForPdf(m.vacantHeadTeacher, false, true, "TEACHERS_INFO", "TEACHERS_INFO:banner_stats", "TEACHERS_INFO:vacant_head")}",
                "শূন্যপদ (সহকারী শিক্ষক): ${m.formatIntForPdf(m.vacantAssistantTeacher, false, true, "TEACHERS_INFO", "TEACHERS_INFO:banner_stats", "TEACHERS_INFO:vacant_asst")}"
            )
        }
        var bx = x
        val sectionTitlePt = cfg.titlePt.coerceIn(5.0f, 14.0f)
        val statsPt = bannerStatsPt.coerceIn(5.0f, 13.0f)
        barTexts.forEachIndexed { idx, txt ->
            val cw = barWidths[idx]
            val align = when (idx) {
                0 -> Paint.Align.CENTER
                barTexts.lastIndex -> Paint.Align.RIGHT
                else -> Paint.Align.CENTER
            }
            drawCellTextOnly(
                ctx, c, txt, bx, y, cw, topH,
                size = if (idx == 0) sectionTitlePt else statsPt,
                bold = boldBanner,
                align = align,
                bnFont = bnFont, enFont = enFont, style = style
            )
            bx += cw
        }

        // Column headers (149.5..183.5, hh = 34.0)
        val hy = y + topH
        val hh = 34.0f
        val colW = m.resolveScaledWidths(
            floatArrayOf(
                27.6f, // ক্র. নং
                91.6f, // নাম ও মোবাইল
                25.2f, // পদবী
                70.8f, // ব্যাংক হিসাব
                68.7f, // শিক্ষাগত যোগ্যতা
                45.8f, // জন্মতারিখ
                27.5f, // নৈমিত্তিক: চলতি মাস
                27.4f, // নৈমিত্তিক: এ পর্যন্ত
                45.8f, // চাকুরীতে প্রথম
                45.8f, // সরকারি চাকুরীতে প্রথম
                45.9f, // এ বিদ্যালয়ে
                45.8f, // বর্তমান পদে
                45.8f, // মূল বেতন
                68.7f, // বিষয়ভিত্তিক প্রশিক্ষণ
                w - 682.4f // পূর্ণ নাম স্বাক্ষর (116.9)
            ),
            w,
            listOf(
                ReturnColWidthKeys.TEACHER_COL_SERIAL,
                ReturnColWidthKeys.TEACHER_COL_NAME,
                ReturnColWidthKeys.TEACHER_COL_DESIG,
                ReturnColWidthKeys.TEACHER_COL_BANK,
                ReturnColWidthKeys.TEACHER_COL_QUAL,
                ReturnColWidthKeys.TEACHER_COL_DOB,
                ReturnColWidthKeys.TEACHER_GRP_CL,
                ReturnColWidthKeys.TEACHER_GRP_CL,
                ReturnColWidthKeys.TEACHER_GRP_JOINING,
                ReturnColWidthKeys.TEACHER_GRP_JOINING,
                ReturnColWidthKeys.TEACHER_GRP_JOINING,
                ReturnColWidthKeys.TEACHER_GRP_JOINING,
                ReturnColWidthKeys.TEACHER_COL_PAY,
                ReturnColWidthKeys.TEACHER_COL_TRAINING,
                ReturnColWidthKeys.TEACHER_COL_SIG
            )
        )
        val singleHeaders = listOf(
            0 to "ক্র. নং",
            1 to "শিক্ষকের নাম ও মোবাইল নম্বর\n(এসএসসি সনদ অনুযায়ী)",
            2 to "পদবী",
            3 to "ব্যাংক হিসাব নম্বর",
            4 to "সর্বোচ্চ শিক্ষাগত\nযোগ্যতাসহ পেশাগত\nপ্রশিক্ষণ",
            5 to "জন্মতারিখ",
            8 to "চাকুরীতে প্রথম\nযোগদান",
            9 to "সরকারি\nচাকুরীতে প্রথম\nযোগদান",
            10 to "এ বিদ্যালয়ে\nযোগদান",
            11 to "বর্তমান পদে\nযোগদান",
            12 to "মূল বেতন",
            13 to "বিষয়ভিত্তিক প্রশিক্ষণ\n(ICT সহ)",
            14 to "পূর্ণ নাম স্বাক্ষর (অনু স্বাক্ষর নয়)"
        )

        var cx = x
        val subHeaderPt = (cfg.headerPt - 0.1f).coerceAtLeast(4.5f)
        for (i in colW.indices) {
            val cw = colW[i]
            when (i) {
                6 -> {
                    val subHTop = 17.0f
                    val subHBot = hh - subHTop
                    val combinedW = colW[6] + colW[7]
                    cell(ctx, c, "নৈমিত্তিক ছুটি", cx, hy, combinedW, subHTop, cfg.headerPt, bold = boldColHeaders, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)
                    cell(ctx, c, "চলতি মাস", cx, hy + subHTop, colW[6], subHBot, subHeaderPt, bold = boldColHeaders, bnFont = bnFont, enFont = enFont, padX = 0.8f, allowSingleLineWrap = true, style = style)
                    cell(ctx, c, "এ পর্যন্ত", cx + colW[6], hy + subHTop, colW[7], subHBot, subHeaderPt, bold = boldColHeaders, bnFont = bnFont, enFont = enFont, padX = 0.8f, allowSingleLineWrap = true, style = style)
                }
                7 -> Unit
                else -> {
                    val label = singleHeaders.first { it.first == i }.second
                    cell(ctx, c, label, cx, hy, cw, hh, cfg.headerPt, bold = boldColHeaders, bnFont = bnFont, enFont = enFont, preventWrap = (i == 14), style = style)
                }
            }
            cx += cw
        }

        // Blank 15-cell spacer row directly under header (183.5..192.6, 9.1pt matching base)
        val spacerY = hy + hh
        val spacerH = 9.1f
        var spX = x
        colW.forEach { cw ->
            c.drawRect(spX, spacerY, spX + cw, spacerY + spacerH, style.borderPaint)
            spX += cw
        }

        // Data rows (192.6..383.1)
        val rowsCount = resolved.displayTeacherSlots.coerceAtLeast(1)
        val bodyY = spacerY + spacerH
        val bodyH = (y + h) - bodyY
        val rowH = bodyH / rowsCount.toFloat()

        for (slotIdx in 0 until rowsCount) {
            val ry = bodyY + slotIdx * rowH
            val summary = resolved.teacherSummaries.getOrNull(slotIdx)
            val t = summary?.teacher
            val hideRow = m.isPdfPartHidden("TEACHERS_INFO", "TEACHERS_INFO:row_$slotIdx")
            val tid = t?.id.orEmpty()
            val values = if (t != null && !hideRow) {
                listOf(
                    pad2Bn(slotIdx + 1),
                    if (m.isPdfPartHidden("TEACHERS_INFO", "TEACHERS_INFO:col_name_mobile")) "" else m.formatTextForPdf(t.nameAndMobile, "TEACHERS_INFO", "TEACHERS_INFO:col_name_mobile", "TEACHERS_INFO:t_${tid}:name_mobile"),
                    if (m.isPdfPartHidden("TEACHERS_INFO", "TEACHERS_INFO:col_designation")) "" else m.formatTextForPdf(t.designation, "TEACHERS_INFO", "TEACHERS_INFO:col_designation", "TEACHERS_INFO:t_${tid}:designation"),
                    if (m.isPdfPartHidden("TEACHERS_INFO", "TEACHERS_INFO:col_bank")) "" else m.formatTextForPdf(t.bankAccount, "TEACHERS_INFO", "TEACHERS_INFO:col_bank", "TEACHERS_INFO:t_${tid}:bank"),
                    if (m.isPdfPartHidden("TEACHERS_INFO", "TEACHERS_INFO:col_qualification")) "" else m.formatTextForPdf(t.qualificationAndTraining, "TEACHERS_INFO", "TEACHERS_INFO:col_qualification", "TEACHERS_INFO:t_${tid}:qual"),
                    if (m.isPdfPartHidden("TEACHERS_INFO", "TEACHERS_INFO:col_dob")) "" else m.formatTextForPdf(t.birthDate, "TEACHERS_INFO", "TEACHERS_INFO:col_dob", "TEACHERS_INFO:t_${tid}:dob"),
                    if (m.isPdfPartHidden("HOLIDAY_LEAVE", "HOLIDAY_LEAVE:cl_current")) "" else m.formatIntForPdf(summary.casualLeaveCurrentMonth, false, true, "HOLIDAY_LEAVE", "TEACHERS_INFO"),
                    if (m.isPdfPartHidden("HOLIDAY_LEAVE", "HOLIDAY_LEAVE:cl_ytd")) "" else m.formatIntForPdf(summary.casualLeaveYtd, false, true, "HOLIDAY_LEAVE", "TEACHERS_INFO"),
                    if (m.isPdfPartHidden("TEACHERS_INFO", "TEACHERS_INFO:col_joining")) "" else m.formatTextForPdf(t.firstJoiningDate, "TEACHERS_INFO", "TEACHERS_INFO:col_joining", "TEACHERS_INFO:t_${tid}:first_join"),
                    if (m.isPdfPartHidden("TEACHERS_INFO", "TEACHERS_INFO:col_joining")) "" else m.formatTextForPdf(t.govtJoiningDate, "TEACHERS_INFO", "TEACHERS_INFO:col_joining", "TEACHERS_INFO:t_${tid}:govt_join"),
                    if (m.isPdfPartHidden("TEACHERS_INFO", "TEACHERS_INFO:col_joining")) "" else m.formatTextForPdf(t.currentSchoolJoiningDate, "TEACHERS_INFO", "TEACHERS_INFO:col_joining", "TEACHERS_INFO:t_${tid}:school_join"),
                    if (m.isPdfPartHidden("TEACHERS_INFO", "TEACHERS_INFO:col_joining")) "" else m.formatTextForPdf(t.currentPostJoiningDate, "TEACHERS_INFO", "TEACHERS_INFO:col_joining", "TEACHERS_INFO:t_${tid}:post_join"),
                    if (m.isPdfPartHidden("TEACHERS_INFO", "TEACHERS_INFO:col_pay")) "" else m.formatTextForPdf(t.basicPay, "TEACHERS_INFO", "TEACHERS_INFO:col_pay", "TEACHERS_INFO:t_${tid}:pay"),
                    if (m.isPdfPartHidden("TEACHERS_INFO", "TEACHERS_INFO:col_training")) "" else m.formatTextForPdf(t.subjectTraining, "TEACHERS_INFO", "TEACHERS_INFO:col_training", "TEACHERS_INFO:t_${tid}:training"),
                    ""
                )
            } else {
                listOf(pad2Bn(slotIdx + 1)) + List(14) { "" }
            }

            var cellX = x
            values.forEachIndexed { colIdx, text ->
                val cw = colW[colIdx]
                cell(
                    ctx, c, text, cellX, ry, cw, rowH,
                    size = cfg.bodyPt,
                    bold = if (colIdx == 1) boldDataNames else boldDataOther,
                    align = Paint.Align.CENTER,
                    bnFont = bnFont,
                    enFont = enFont,
                    allowSingleLineWrap = true,
                    style = style
                )
                cellX += cw
            }
        }
        c.drawRect(x, hy, x + w, y + h, style.thickBorderPaint)
    }

    private fun drawSchoolInfoSidebar(
        ctx: Context?,
        c: Canvas,
        m: MonthlyReturnSchoolMeta,
        items: List<MonthlyReturnSchoolItem>,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        cfg: ReturnTableFontConfig,
        cubLeadersPt: Float,
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle
    ) {
        val titleH = 11.4f
        val headH = 34.0f
        val boldTitle = m.isBoldFor(ReturnBoldKeys.SCHOOL_INFO_TITLE, true)
        val boldHeaders = m.isBoldFor(ReturnBoldKeys.SCHOOL_INFO_HEADERS, false)
        val boldLabels = m.isBoldFor(ReturnBoldKeys.SCHOOL_INFO_LABELS, false)
        val boldValues = m.isBoldFor(ReturnBoldKeys.SCHOOL_INFO_VALUES, false)
        val sectionTitlePt = cfg.titlePt.coerceIn(5.0f, 14.0f)
        cell(ctx, c, "বিদ্যালয়ের তথ্যাবলী", x, y, w, titleH, sectionTitlePt, bold = boldTitle, bnFont = bnFont, enFont = enFont, style = style)

        val hy = y + titleH
        val sideCols = m.resolveScaledWidths(
            floatArrayOf(82.1f, w - 82.1f),
            w,
            listOf(ReturnColWidthKeys.INFO_COL_LABEL, ReturnColWidthKeys.INFO_COL_VALUE)
        )
        val c1 = sideCols[0]
        val c2 = sideCols[1]
        cell(ctx, c, "বিবরণ", x, hy, c1, headH, cfg.headerPt, bold = boldHeaders, bnFont = bnFont, enFont = enFont, padX = 1.5f, style = style)
        cell(ctx, c, "সাল/ সংখ্যা/ সচল/ অচল/\nআছে/ নাই/ অন্যান্য", x + c1, hy, c2, headH, (cfg.headerPt - 0.1f).coerceAtLeast(4.8f), bold = boldHeaders, bnFont = bnFont, enFont = enFont, padX = 1.2f, style = style)

        val rowsY = hy + headH
        val rowsH = (y + h) - rowsY
        if (items.isEmpty()) {
            c.drawRect(x, y, x + w, y + h, style.thickBorderPaint)
            return
        }

        fun itemRangeSubId(idx: Int): String = when {
            idx < 13 -> "SCHOOL_FACILITIES:part_infra"
            idx < 25 -> "SCHOOL_FACILITIES:part_digital"
            else -> "SCHOOL_FACILITIES:part_activities"
        }

        fun resolvedItemVal(idx: Int, item: MonthlyReturnSchoolItem): String {
            val rangeSub = itemRangeSubId(idx)
            if (m.isPdfPartHidden("SCHOOL_FACILITIES", rangeSub, "SCHOOL_FACILITIES:item_${item.key}")) return ""
            return m.formatTextForPdf(item.value, "SCHOOL_FACILITIES", "SCHOOL_FACILITIES:item_${item.key}")
        }

        // Measure how many wrapped lines each item needs at ~bodyPt so tall items match base proportions
        val probePt = cfg.bodyPt.coerceIn(5.4f, 6.8f)
        val dpProbe = PdfGen.dualPaint(ctx, probePt, false, bnFont, enFont, style.ink)
        val availL = (c1 - 3.0f).coerceAtLeast(16f)
        val availR = (c2 - 3.0f).coerceAtLeast(16f)
        val rowHeights = FloatArray(items.size)
        val isTallFlags = BooleanArray(items.size)
        items.forEachIndexed { idx, item ->
            val lLines = wrapMixedText(item.label, dpProbe, availL).size.coerceAtLeast(1)
            val valText = resolvedItemVal(idx, item)
            val rLines = wrapMixedText(valText, dpProbe, availR).size.coerceAtLeast(1)
            val maxLines = max(lLines, rLines)
            val isCub = item.key == "cub_scouts_leaders"
            isTallFlags[idx] = isCub || maxLines > 1
            rowHeights[idx] = when {
                isCub -> max(27.2f, maxLines * (probePt * 1.12f) + 2.0f)
                maxLines >= 3 -> maxLines * (probePt * 1.15f) + 2.0f
                maxLines == 2 -> 11.4f
                else -> 9.07f
            }
        }
        val rawSum = rowHeights.sum().coerceAtLeast(1f)
        val scale = rowsH / rawSum

        var curY = rowsY
        items.forEachIndexed { idx, item ->
            val rh = rowHeights[idx] * scale
            val isCub = item.key == "cub_scouts_leaders"
            val labelText = if (isCub && item.label == "কাব স্কাউটস লিডারের নাম ও মোবাইল নম্বর") {
                "কাব স্কাউটস লিডারের নাম ও\nমোবাইল নম্বর"
            } else {
                item.label
            }
            val valText = resolvedItemVal(idx, item)
            val allowWrap = isTallFlags[idx] || rh >= 11.2f || valText.contains('\n')
            val valPt = if (isCub) cubLeadersPt.coerceIn(4.5f, 12.0f) else cfg.bodyPt
            cell(
                ctx, c, labelText, x, curY, c1, rh,
                size = cfg.bodyPt, bold = boldLabels, align = Paint.Align.CENTER,
                bnFont = bnFont, enFont = enFont, padX = 1.5f, allowSingleLineWrap = allowWrap, style = style
            )
            cell(
                ctx, c, valText, x + c1, curY, c2, rh,
                size = valPt, bold = boldValues, align = Paint.Align.CENTER,
                bnFont = bnFont, enFont = enFont, padX = 1.2f, allowSingleLineWrap = allowWrap, style = style
            )
            curY += rh
        }
        c.drawRect(x, y, x + w, y + h, style.thickBorderPaint)
    }

    private fun drawStudentStatsTable(
        ctx: Context?,
        c: Canvas,
        resolved: ResolvedMonthlyReturn,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        cfg: ReturnTableFontConfig,
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle
    ) {
        val m = resolved.report.meta
        val boldTitle = m.isBoldFor(ReturnBoldKeys.STUDENT_TITLE, true)
        val boldHeaders = m.isBoldFor(ReturnBoldKeys.STUDENT_HEADERS, false)
        val boldClassLabels = m.isBoldFor(ReturnBoldKeys.STUDENT_CLASS_LABELS, false)
        val boldData = m.isBoldFor(ReturnBoldKeys.STUDENT_DATA, false)
        val boldTotal = m.isBoldFor(ReturnBoldKeys.STUDENT_TOTAL_ROW, false)
        val titleH = 11.3f
        val sectionTitlePt = cfg.titlePt.coerceIn(5.0f, 14.0f)
        cell(ctx, c, "ছাত্র-ছাত্রীর তথ্য", x, y, w, titleH, sectionTitlePt, bold = boldTitle, bnFont = bnFont, enFont = enFont, style = style)

        val hy = y + titleH
        val hh = 34.0f
        // 14 columns grouped into 6 logical blocks (শ্রেণি, মোট ছাত্র-ছাত্রী [3], মোট হিন্দু, বিশেষ [3], গড় [3], হার [3])
        val baseBlockW = floatArrayOf(27.7f, 68.7f, 22.9f, 96.0f, 68.7f, w - 284.0f)
        val scaledBlockW = m.resolveScaledWidths(
            baseBlockW,
            w,
            listOf(
                ReturnColWidthKeys.STUDENT_COL_CLASS,
                ReturnColWidthKeys.STUDENT_GRP_TOTAL,
                ReturnColWidthKeys.STUDENT_COL_HINDU,
                ReturnColWidthKeys.STUDENT_GRP_SPECIAL,
                ReturnColWidthKeys.STUDENT_GRP_AVG,
                ReturnColWidthKeys.STUDENT_GRP_RATE
            )
        )
        fun split3(targetW: Float, r0: Float, r1: Float, r2: Float): FloatArray {
            val s = r0 + r1 + r2
            return floatArrayOf(targetW * r0 / s, targetW * r1 / s, targetW - targetW * r0 / s - targetW * r1 / s)
        }
        val bTot = split3(scaledBlockW[1], 22.9f, 22.9f, 22.9f)
        val bSp = split3(scaledBlockW[3], 25.2f, 25.2f, 45.6f)
        val bAvg = split3(scaledBlockW[4], 22.9f, 22.9f, 22.9f)
        val bRate = split3(scaledBlockW[5], 22.9f, 22.9f, (w - 329.9f).coerceAtLeast(18f))
        val colW = floatArrayOf(
            scaledBlockW[0],
            bTot[0], bTot[1], bTot[2],
            scaledBlockW[2],
            bSp[0], bSp[1], bSp[2],
            bAvg[0], bAvg[1], bAvg[2],
            bRate[0], bRate[1], bRate[2]
        )

        val t1H = 11.4f
        val t2H = 11.3f
        val t3H = hh - t1H - t2H
        val hSub = (cfg.headerPt - 0.1f).coerceAtLeast(4.5f)

        cell(ctx, c, "শ্রেণি", x, hy, colW[0], hh, cfg.headerPt, bold = boldHeaders, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)

        val group1X = x + colW[0]
        val wTotalStudents = colW[1] + colW[2] + colW[3]
        val wHindu = colW[4]
        val wSpecial = colW[5] + colW[6] + colW[7]
        cell(ctx, c, "ছাত্র-ছাত্রীর সংখ্যা", group1X, hy, wTotalStudents + wHindu + wSpecial, t1H, cfg.headerPt, bold = boldHeaders, bnFont = bnFont, enFont = enFont, style = style)
        cell(ctx, c, "মোট ছাত্র-ছাত্রী", group1X, hy + t1H, wTotalStudents, t2H, hSub, bold = boldHeaders, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)
        // Single "মোট\nহিন্দু" header spanning t2H + t3H down to the data rows
        cell(ctx, c, "মোট\nহিন্দু", group1X + wTotalStudents, hy + t1H, wHindu, t2H + t3H, hSub, bold = boldHeaders, bnFont = bnFont, enFont = enFont, padX = 0.8f, allowSingleLineWrap = true, style = style)
        cell(ctx, c, "বিশেষ চাহিদা সম্পন্ন", group1X + wTotalStudents + wHindu, hy + t1H, wSpecial, t2H, hSub, bold = boldHeaders, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)

        val group2X = group1X + wTotalStudents + wHindu + wSpecial
        val wAvg = colW[8] + colW[9] + colW[10]
        cell(ctx, c, "গড় উপস্থিতি", group2X, hy, wAvg, t1H + t2H, cfg.headerPt, bold = boldHeaders, bnFont = bnFont, enFont = enFont, padX = 1.0f, allowSingleLineWrap = true, style = style)

        val group3X = group2X + wAvg
        val wRate = colW[11] + colW[12] + colW[13]
        cell(ctx, c, "গড় উপস্থিতির হার", group3X, hy, wRate, t1H + t2H, hSub, bold = boldHeaders, bnFont = bnFont, enFont = enFont, padX = 1.0f, allowSingleLineWrap = true, style = style)

        // Sub-labels on t3H (skipping col 4 which is spanned vertically by মোট হিন্দু)
        val subSpecs = listOf(
            1 to "ছাত্র", 2 to "ছাত্রী", 3 to "মোট",
            5 to "ছাত্র", 6 to "ছাত্রী", 7 to "মোট",
            8 to "ছাত্র", 9 to "ছাত্রী", 10 to "মোট",
            11 to "ছাত্র", 12 to "ছাত্রী", 13 to "মোট"
        )
        val colOffsets = FloatArray(colW.size)
        var accX = x
        for (i in colW.indices) {
            colOffsets[i] = accX
            accX += colW[i]
        }
        subSpecs.forEach { (cIdx, lbl) ->
            cell(ctx, c, lbl, colOffsets[cIdx], hy + t1H + t2H, colW[cIdx], t3H, hSub, bold = boldHeaders, bnFont = bnFont, enFont = enFont, padX = 0.8f, style = style)
        }

        val bodyY = hy + hh
        val bodyH = (y + h) - bodyY
        val rowCount = resolved.studentStats.size + 1
        val rowH = bodyH / rowCount.toFloat()

        fun pctText(pct: Int?, vararg keys: String): String {
            if (pct == null) return "-"
            val num = if (m.isEnglishPreserved(*keys)) pct.toString() else bn(pct.toString())
            return "$num%"
        }

        val hideColBoysGirls = m.isPdfPartHidden("STUDENTS_COUNT", "STUDENTS_COUNT:col_boys_girls")
        val hideColHindu = m.isPdfPartHidden("STUDENTS_COUNT", "STUDENTS_COUNT:col_hindu")
        val hideColSpecial = m.isPdfPartHidden("STUDENTS_COUNT", "STUDENTS_COUNT:col_special")
        val hideColAvg = m.isPdfPartHidden("STUDENTS_ATTENDANCE", "STUDENTS_ATTENDANCE:col_avg")
        val hideColRate = m.isPdfPartHidden("STUDENTS_ATTENDANCE", "STUDENTS_ATTENDANCE:col_rate")

        resolved.studentStats.forEachIndexed { idx, st ->
            val ry = bodyY + idx * rowH
            val row = st.row
            val cntRowKey = "STUDENTS_COUNT:row_${row.classId}"
            val attRowKey = "STUDENTS_ATTENDANCE:row_${row.classId}"
            val hideRowCnt = m.isPdfPartHidden("STUDENTS_COUNT", cntRowKey)
            val hideRowAtt = m.isPdfPartHidden("STUDENTS_ATTENDANCE", attRowKey)
            val hideBG = hideRowCnt || hideColBoysGirls
            val hideH = hideRowCnt || hideColHindu
            val hideSp = hideRowCnt || hideColSpecial
            val hideA = hideRowAtt || hideColAvg
            val hideR = hideRowAtt || hideColRate

            val cells = listOf(
                row.classLabel,
                if (hideBG) "" else m.formatIntForPdf(row.boys, true, true, "STUDENTS_COUNT", cntRowKey, "STUDENTS_COUNT:col_boys_girls"),
                if (hideBG) "" else m.formatIntForPdf(row.girls, true, true, "STUDENTS_COUNT", cntRowKey, "STUDENTS_COUNT:col_boys_girls"),
                if (hideBG) "" else m.formatIntForPdf(st.totalStudents, true, true, "STUDENTS_COUNT", cntRowKey, "STUDENTS_COUNT:col_boys_girls"),
                if (hideH) "" else m.formatIntForPdf(row.hinduBoys + row.hinduGirls, true, true, "STUDENTS_COUNT", cntRowKey, "STUDENTS_COUNT:col_hindu"),
                if (hideSp) "" else m.formatIntForPdf(row.specialBoys, true, true, "STUDENTS_COUNT", cntRowKey, "STUDENTS_COUNT:col_special"),
                if (hideSp) "" else m.formatIntForPdf(row.specialGirls, true, true, "STUDENTS_COUNT", cntRowKey, "STUDENTS_COUNT:col_special"),
                if (hideSp) "" else m.formatIntForPdf(st.specialTotal, true, true, "STUDENTS_COUNT", cntRowKey, "STUDENTS_COUNT:col_special"),
                if (hideA) "" else m.formatIntForPdf(st.avgBoys, true, true, "STUDENTS_ATTENDANCE", attRowKey, "STUDENTS_ATTENDANCE:col_avg"),
                if (hideA) "" else m.formatIntForPdf(st.avgGirls, true, true, "STUDENTS_ATTENDANCE", attRowKey, "STUDENTS_ATTENDANCE:col_avg"),
                if (hideA) "" else m.formatIntForPdf(st.avgTotal, true, true, "STUDENTS_ATTENDANCE", attRowKey, "STUDENTS_ATTENDANCE:col_avg"),
                if (hideR) "" else pctText(st.rateBoysPct, "STUDENTS_ATTENDANCE", attRowKey, "STUDENTS_ATTENDANCE:col_rate"),
                if (hideR) "" else pctText(st.rateGirlsPct, "STUDENTS_ATTENDANCE", attRowKey, "STUDENTS_ATTENDANCE:col_rate"),
                if (hideR) "" else pctText(st.rateTotalPct, "STUDENTS_ATTENDANCE", attRowKey, "STUDENTS_ATTENDANCE:col_rate")
            )
            cells.forEachIndexed { cIdx, txt ->
                cell(
                    ctx, c, txt, colOffsets[cIdx], ry, colW[cIdx], rowH, cfg.bodyPt,
                    bold = if (cIdx == 0) boldClassLabels else boldData,
                    bnFont = bnFont, enFont = enFont, style = style
                )
            }
        }

        val g = resolved.studentGrandTotal
        val gy = bodyY + resolved.studentStats.size * rowH
        val hideTotCnt = m.isPdfPartHidden("STUDENTS_COUNT", "STUDENTS_COUNT:row_total")
        val hideTotAtt = m.isPdfPartHidden("STUDENTS_ATTENDANCE", "STUDENTS_ATTENDANCE:row_total")
        val hideTotBG = hideTotCnt || hideColBoysGirls
        val hideTotH = hideTotCnt || hideColHindu
        val hideTotSp = hideTotCnt || hideColSpecial
        val hideTotA = hideTotAtt || hideColAvg
        val hideTotR = hideTotAtt || hideColRate
        val totalCells = listOf(
            "মোট",
            if (hideTotBG) "" else m.formatIntForPdf(g.boys, true, true, "STUDENTS_COUNT", "STUDENTS_COUNT:row_total", "STUDENTS_COUNT:col_boys_girls"),
            if (hideTotBG) "" else m.formatIntForPdf(g.girls, true, true, "STUDENTS_COUNT", "STUDENTS_COUNT:row_total", "STUDENTS_COUNT:col_boys_girls"),
            if (hideTotBG) "" else m.formatIntForPdf(g.total, true, true, "STUDENTS_COUNT", "STUDENTS_COUNT:row_total", "STUDENTS_COUNT:col_boys_girls"),
            if (hideTotH) "" else m.formatIntForPdf(g.hinduBoys + g.hinduGirls, true, true, "STUDENTS_COUNT", "STUDENTS_COUNT:row_total", "STUDENTS_COUNT:col_hindu"),
            if (hideTotSp) "" else m.formatIntForPdf(g.specialBoys, true, true, "STUDENTS_COUNT", "STUDENTS_COUNT:row_total", "STUDENTS_COUNT:col_special"),
            if (hideTotSp) "" else m.formatIntForPdf(g.specialGirls, true, true, "STUDENTS_COUNT", "STUDENTS_COUNT:row_total", "STUDENTS_COUNT:col_special"),
            if (hideTotSp) "" else m.formatIntForPdf(g.specialTotal, true, true, "STUDENTS_COUNT", "STUDENTS_COUNT:row_total", "STUDENTS_COUNT:col_special"),
            if (hideTotA) "" else m.formatIntForPdf(g.avgBoys, true, true, "STUDENTS_ATTENDANCE", "STUDENTS_ATTENDANCE:row_total", "STUDENTS_ATTENDANCE:col_avg"),
            if (hideTotA) "" else m.formatIntForPdf(g.avgGirls, true, true, "STUDENTS_ATTENDANCE", "STUDENTS_ATTENDANCE:row_total", "STUDENTS_ATTENDANCE:col_avg"),
            if (hideTotA) "" else m.formatIntForPdf(g.avgTotal, true, true, "STUDENTS_ATTENDANCE", "STUDENTS_ATTENDANCE:row_total", "STUDENTS_ATTENDANCE:col_avg"),
            if (hideTotR) "" else pctText(g.rateBoysPct, "STUDENTS_ATTENDANCE", "STUDENTS_ATTENDANCE:row_total", "STUDENTS_ATTENDANCE:col_rate"),
            if (hideTotR) "" else pctText(g.rateGirlsPct, "STUDENTS_ATTENDANCE", "STUDENTS_ATTENDANCE:row_total", "STUDENTS_ATTENDANCE:col_rate"),
            if (hideTotR) "" else pctText(g.rateTotalPct, "STUDENTS_ATTENDANCE", "STUDENTS_ATTENDANCE:row_total", "STUDENTS_ATTENDANCE:col_rate")
        )
        totalCells.forEachIndexed { cIdx, txt ->
            cell(ctx, c, txt, colOffsets[cIdx], gy, colW[cIdx], rowH, cfg.bodyPt, bold = boldTotal, bnFont = bnFont, enFont = enFont, style = style)
        }
        c.drawRect(x, y, x + w, y + h, style.thickBorderPaint)
    }

    private fun drawSurveyTable(
        ctx: Context?,
        c: Canvas,
        m: MonthlyReturnSchoolMeta,
        surveyRows: List<MonthlyReturnSurveyRow>,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        cfg: ReturnTableFontConfig,
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle
    ) {
        val boldTitle = m.isBoldFor(ReturnBoldKeys.SURVEY_TITLE, true)
        val boldHeaders = m.isBoldFor(ReturnBoldKeys.SURVEY_HEADERS, false)
        val boldData = m.isBoldFor(ReturnBoldKeys.SURVEY_DATA, false)
        val boldTotal = m.isBoldFor(ReturnBoldKeys.SURVEY_TOTAL_ROW, false)
        val titleH = 11.3f
        val sectionTitlePt = cfg.titlePt.coerceIn(5.0f, 14.0f)
        cell(ctx, c, "জরিপ তথ্য", x, y, w, titleH, sectionTitlePt, bold = boldTitle, bnFont = bnFont, enFont = enFont, style = style)

        val hy = y + titleH
        val hh = 34.0f
        val baseBlocks = floatArrayOf(27.4f, 68.7f, 68.8f, 68.7f, 68.7f, 68.8f, w - 27.4f - 343.7f)
        val scaledBlocks = m.resolveScaledWidths(
            baseBlocks,
            w,
            listOf(
                ReturnColWidthKeys.SURVEY_COL_AGE,
                ReturnColWidthKeys.SURVEY_GRP_SURVEYED,
                ReturnColWidthKeys.SURVEY_GRP_OWN,
                ReturnColWidthKeys.SURVEY_GRP_OTHER,
                ReturnColWidthKeys.SURVEY_GRP_UNADMITTED,
                ReturnColWidthKeys.SURVEY_GRP_DROPOUT,
                ReturnColWidthKeys.SURVEY_GRP_OUTSIDE
            )
        )
        val ageW = scaledBlocks[0]
        val groupWidths = FloatArray(6) { idx -> scaledBlocks[idx + 1] }
        fun splitGroupSub(gw: Float, r0: Float, r1: Float, r2: Float): FloatArray {
            val s = r0 + r1 + r2
            return floatArrayOf(gw * r0 / s, gw * r1 / s, gw - gw * r0 / s - gw * r1 / s)
        }
        val lastBaseW = w - 27.4f - 343.7f
        val subColWidths = arrayOf(
            splitGroupSub(groupWidths[0], 22.9f, 22.9f, 22.9f),
            splitGroupSub(groupWidths[1], 22.9f, 22.9f, 23.0f),
            splitGroupSub(groupWidths[2], 22.9f, 22.9f, 22.9f),
            splitGroupSub(groupWidths[3], 22.9f, 22.9f, 22.9f),
            splitGroupSub(groupWidths[4], 22.9f, 22.9f, 23.0f),
            splitGroupSub(groupWidths[5], 25.1f, 23.0f, (lastBaseW - 48.1f).coerceAtLeast(18f))
        )
        val allSubW = subColWidths.flatMap { it.toList() }
        val hSub = (cfg.headerPt - 0.1f).coerceAtLeast(4.5f)

        cell(ctx, c, "বয়স", x, hy, ageW, hh, cfg.headerPt, bold = boldHeaders, bnFont = bnFont, enFont = enFont, padX = 0.8f, style = style)
        val groupSpecs = listOf(
            "জরিপকৃত শিশু" to listOf("বালক", "বালিকা", "মোট"),
            "জরিপ থেকে নিজ\nবিদ্যালয়ে ভর্তি" to listOf("ছাত্র", "ছাত্রী", "মোট"),
            "জরিপ থেকে অন্য\nবিদ্যালয়ে ভর্তি" to listOf("ছাত্র", "ছাত্রী", "মোট"),
            "অভর্তি" to listOf("বালক", "বালিকা", "মোট"),
            "এ বছরে ঝরে পড়া" to listOf("ছাত্র", "ছাত্রী", "মোট"),
            "জরিপের বাহির থেকে\nআগত" to listOf("ছাত্র", "ছাত্রী", "মোট")
        )
        val topH = 22.7f
        val botH = hh - topH
        var gx = x + ageW
        groupSpecs.forEachIndexed { gIdx, (gTitle, subs) ->
            val gw = groupWidths[gIdx]
            cell(ctx, c, gTitle, gx, hy, gw, topH, cfg.headerPt, bold = boldHeaders, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)
            var sx = gx
            subs.forEachIndexed { sIdx, sLabel ->
                val sw = subColWidths[gIdx][sIdx]
                cell(ctx, c, sLabel, sx, hy + topH, sw, botH, hSub, bold = boldHeaders, bnFont = bnFont, enFont = enFont, padX = 0.8f, style = style)
                sx += sw
            }
            gx += gw
        }

        val surveyColIds = listOf(
            "SURVEY_INFO:col_surveyed",
            "SURVEY_INFO:col_own",
            "SURVEY_INFO:col_other",
            "SURVEY_INFO:col_unadmitted",
            "SURVEY_INFO:col_dropout",
            "SURVEY_INFO:col_outside"
        )
        val bodyY = hy + hh
        val rowCount = surveyRows.size + 1
        val rowH = ((y + h) - bodyY) / rowCount.toFloat()

        surveyRows.forEachIndexed { idx, sv ->
            val ry = bodyY + idx * rowH
            val rowKey = "SURVEY_INFO:row_${4 + idx}"
            val rawNums = listOf(
                sv.surveyedBoys, sv.surveyedGirls, sv.surveyedBoys + sv.surveyedGirls,
                sv.admittedOwnBoys, sv.admittedOwnGirls, sv.admittedOwnBoys + sv.admittedOwnGirls,
                sv.admittedOtherBoys, sv.admittedOtherGirls, sv.admittedOtherBoys + sv.admittedOtherGirls,
                sv.unadmittedBoys, sv.unadmittedGirls, sv.unadmittedBoys + sv.unadmittedGirls,
                sv.dropoutBoys, sv.dropoutGirls, sv.dropoutBoys + sv.dropoutGirls,
                sv.outsideIncomingBoys, sv.outsideIncomingGirls, sv.outsideIncomingBoys + sv.outsideIncomingGirls
            )
            cell(ctx, c, sv.ageLabel, x, ry, ageW, rowH, cfg.bodyPt, bold = boldData, bnFont = bnFont, enFont = enFont, style = style)
            var cx = x + ageW
            rawNums.forEachIndexed { vIdx, numVal ->
                val cw = allSubW[vIdx]
                val colKey = surveyColIds[vIdx / 3]
                val disp = if (m.isPdfPartHidden("SURVEY_INFO", rowKey, colKey)) {
                    ""
                } else {
                    m.formatIntForPdf(numVal, true, true, "SURVEY_INFO", rowKey, colKey)
                }
                cell(ctx, c, disp, cx, ry, cw, rowH, cfg.bodyPt, bold = boldData, bnFont = bnFont, enFont = enFont, style = style)
                cx += cw
            }
        }

        val ty = bodyY + surveyRows.size * rowH
        val sb = surveyRows.sumOf { it.surveyedBoys }
        val sg = surveyRows.sumOf { it.surveyedGirls }
        val aob = surveyRows.sumOf { it.admittedOwnBoys }
        val aog = surveyRows.sumOf { it.admittedOwnGirls }
        val aotb = surveyRows.sumOf { it.admittedOtherBoys }
        val aotg = surveyRows.sumOf { it.admittedOtherGirls }
        val ub = surveyRows.sumOf { it.unadmittedBoys }
        val ug = surveyRows.sumOf { it.unadmittedGirls }
        val db = surveyRows.sumOf { it.dropoutBoys }
        val dg = surveyRows.sumOf { it.dropoutGirls }
        val oib = surveyRows.sumOf { it.outsideIncomingBoys }
        val oig = surveyRows.sumOf { it.outsideIncomingGirls }

        val totNums = listOf(
            sb, sg, sb + sg,
            aob, aog, aob + aog,
            aotb, aotg, aotb + aotg,
            ub, ug, ub + ug,
            db, dg, db + dg,
            oib, oig, oib + oig
        )
        cell(ctx, c, "মোট", x, ty, ageW, rowH, cfg.bodyPt, bold = boldTotal, bnFont = bnFont, enFont = enFont, style = style)
        var tx = x + ageW
        totNums.forEachIndexed { vIdx, numVal ->
            val cw = allSubW[vIdx]
            val colKey = surveyColIds[vIdx / 3]
            val disp = if (m.isPdfPartHidden("SURVEY_INFO", "SURVEY_INFO:row_total", colKey)) {
                ""
            } else {
                m.formatIntForPdf(numVal, true, true, "SURVEY_INFO", "SURVEY_INFO:row_total", colKey)
            }
            cell(ctx, c, disp, tx, ty, cw, rowH, cfg.bodyPt, bold = boldTotal, bnFont = bnFont, enFont = enFont, style = style)
            tx += cw
        }
        c.drawRect(x, y, x + w, y + h, style.thickBorderPaint)
    }

    private fun bottomLeftRowHeights(totalH: Float): Pair<Float, FloatArray> {
        val titleH = totalH * (11.3f / 73.9f)
        val rawRows = floatArrayOf(11.8f, 11.8f, 11.8f, 13.6f, 13.6f)
        val scale = (totalH - titleH) / rawRows.sum()
        val scaled = FloatArray(rawRows.size) { i -> rawRows[i] * scale }
        return titleH to scaled
    }

    private fun drawLandTable(
        ctx: Context?,
        c: Canvas,
        m: MonthlyReturnSchoolMeta,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        cfg: ReturnTableFontConfig,
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle
    ) {
        val (titleH, rowHeights) = bottomLeftRowHeights(h)
        val boldTitle = m.isBoldFor(ReturnBoldKeys.SMALL_TABLES_TITLES, true)
        val boldHeader = m.isBoldFor(ReturnBoldKeys.SMALL_TABLES_HEADERS, false)
        val boldVal = m.isBoldFor(ReturnBoldKeys.SMALL_TABLES_VALUES, false)
        val titlePt = cfg.titlePt.coerceIn(5.0f, 14.0f)
        cell(ctx, c, "জমি সংক্রান্ত তথ্য", x, y, w, titleH, titlePt, bold = boldTitle, bnFont = bnFont, enFont = enFont, style = style)
        val hideLand = m.isPdfPartHidden("LAND_TREE_TUBEWELL", "LAND_TREE_TUBEWELL:table_land")
        val rows = listOf(
            "জমির পরিমাণ" to if (hideLand || m.isPdfSubHidden("LAND_TREE_TUBEWELL:land_amount")) "" else m.formatTextForPdf(m.landAmount, "LAND_TREE_TUBEWELL", "LAND_TREE_TUBEWELL:table_land", "LAND_TREE_TUBEWELL:land_amount"),
            "দলিল নং" to if (hideLand || m.isPdfSubHidden("LAND_TREE_TUBEWELL:deed_no")) "" else m.formatTextForPdf(m.deedNo, "LAND_TREE_TUBEWELL", "LAND_TREE_TUBEWELL:table_land", "LAND_TREE_TUBEWELL:deed_no"),
            "খতিয়ান নং" to if (hideLand || m.isPdfSubHidden("LAND_TREE_TUBEWELL:khatian_no")) "" else m.formatTextForPdf(m.khatianNo, "LAND_TREE_TUBEWELL", "LAND_TREE_TUBEWELL:table_land", "LAND_TREE_TUBEWELL:khatian_no"),
            "দাগ নং" to if (hideLand || m.isPdfSubHidden("LAND_TREE_TUBEWELL:dag_no")) "" else m.formatTextForPdf(m.dagNo, "LAND_TREE_TUBEWELL", "LAND_TREE_TUBEWELL:table_land", "LAND_TREE_TUBEWELL:dag_no"),
            "নামজারী হয়েছে কিনা" to if (hideLand || m.isPdfSubHidden("LAND_TREE_TUBEWELL:mutation_done")) "" else m.mutationDone
        )
        val cols = m.resolveScaledWidths(
            floatArrayOf(73.4f, w - 73.4f),
            w,
            listOf(ReturnColWidthKeys.LAND_COL_LABEL, ReturnColWidthKeys.LAND_COL_VAL)
        )
        val c1 = cols[0]
        val c2 = cols[1]
        var ry = y + titleH
        rows.forEachIndexed { idx, (k, v) ->
            val rh = rowHeights[idx]
            cell(ctx, c, k, x, ry, c1, rh, cfg.headerPt, bold = boldHeader, align = Paint.Align.LEFT, bnFont = bnFont, enFont = enFont, padX = 2.5f, style = style)
            cell(ctx, c, v, x + c1, ry, c2, rh, cfg.bodyPt, bold = boldVal, bnFont = bnFont, enFont = enFont, style = style)
            ry += rh
        }
        c.drawRect(x, y, x + w, y + h, style.thickBorderPaint)
    }

    private fun drawTreeTable(
        ctx: Context?,
        c: Canvas,
        m: MonthlyReturnSchoolMeta,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        cfg: ReturnTableFontConfig,
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle
    ) {
        val (titleH, rowHeights) = bottomLeftRowHeights(h)
        val boldTitle = m.isBoldFor(ReturnBoldKeys.SMALL_TABLES_TITLES, true)
        val boldHeader = m.isBoldFor(ReturnBoldKeys.SMALL_TABLES_HEADERS, false)
        val boldVal = m.isBoldFor(ReturnBoldKeys.SMALL_TABLES_VALUES, false)
        val titlePt = cfg.titlePt.coerceIn(5.0f, 14.0f)
        cell(ctx, c, "বৃক্ষ সংক্রান্ত তথ্য", x, y, w, titleH, titlePt, bold = boldTitle, bnFont = bnFont, enFont = enFont, style = style)
        val cols = m.resolveScaledWidths(
            floatArrayOf(70.8f, w - 70.8f),
            w,
            listOf(ReturnColWidthKeys.TREE_COL_LABEL, ReturnColWidthKeys.TREE_COL_VAL)
        )
        val c1 = cols[0]
        val c2 = cols[1]
        var ry = y + titleH
        cell(ctx, c, "ধরণ", x, ry, c1, rowHeights[0], cfg.headerPt, bold = boldHeader, bnFont = bnFont, enFont = enFont, style = style)
        cell(ctx, c, "মোট", x + c1, ry, c2, rowHeights[0], cfg.headerPt, bold = boldHeader, bnFont = bnFont, enFont = enFont, style = style)
        ry += rowHeights[0]
        val hideTree = m.isPdfPartHidden("LAND_TREE_TUBEWELL", "LAND_TREE_TUBEWELL:table_tree")
        val rows = listOf(
            "ফলজ" to if (hideTree) "" else m.formatIntForPdf(m.treesFruit, false, true, "LAND_TREE_TUBEWELL", "LAND_TREE_TUBEWELL:table_tree", "LAND_TREE_TUBEWELL:trees_fruit"),
            "বনজ" to if (hideTree) "" else m.formatIntForPdf(m.treesTimber, false, true, "LAND_TREE_TUBEWELL", "LAND_TREE_TUBEWELL:table_tree", "LAND_TREE_TUBEWELL:trees_timber"),
            "ঔষধি" to if (hideTree) "" else m.formatIntForPdf(m.treesMedicinal, false, true, "LAND_TREE_TUBEWELL", "LAND_TREE_TUBEWELL:table_tree", "LAND_TREE_TUBEWELL:trees_medicinal"),
            "সৌন্দর্য বর্ধক" to if (hideTree) "" else m.formatIntForPdf(m.treesOrnamental, false, true, "LAND_TREE_TUBEWELL", "LAND_TREE_TUBEWELL:table_tree", "LAND_TREE_TUBEWELL:trees_ornamental")
        )
        rows.forEachIndexed { idx, (k, v) ->
            val rh = rowHeights[idx + 1]
            cell(ctx, c, k, x, ry, c1, rh, cfg.bodyPt, bold = boldHeader, align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont, style = style)
            cell(ctx, c, v, x + c1, ry, c2, rh, cfg.bodyPt, bold = boldVal, bnFont = bnFont, enFont = enFont, style = style)
            ry += rh
        }
        c.drawRect(x, y, x + w, y + h, style.thickBorderPaint)
    }

    private fun drawTubewellTable(
        ctx: Context?,
        c: Canvas,
        m: MonthlyReturnSchoolMeta,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        cfg: ReturnTableFontConfig,
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle
    ) {
        val (titleH, rowHeights) = bottomLeftRowHeights(h)
        val boldTitle = m.isBoldFor(ReturnBoldKeys.SMALL_TABLES_TITLES, true)
        val boldHeader = m.isBoldFor(ReturnBoldKeys.SMALL_TABLES_HEADERS, false)
        val boldVal = m.isBoldFor(ReturnBoldKeys.SMALL_TABLES_VALUES, false)
        val titlePt = cfg.titlePt.coerceIn(5.0f, 14.0f)
        cell(ctx, c, "নলকূপ", x, y, w, titleH, titlePt, bold = boldTitle, bnFont = bnFont, enFont = enFont, style = style)
        val cols = m.resolveScaledWidths(
            floatArrayOf(45.8f, w - 45.8f),
            w,
            listOf(ReturnColWidthKeys.TUBEWELL_COL_LABEL, ReturnColWidthKeys.TUBEWELL_COL_VAL)
        )
        val c1 = cols[0]
        val c2 = cols[1]
        var ry = y + titleH
        cell(ctx, c, "ধরণ", x, ry, c1, rowHeights[0], cfg.headerPt, bold = boldHeader, bnFont = bnFont, enFont = enFont, style = style)
        cell(ctx, c, "সংখ্যা", x + c1, ry, c2, rowHeights[0], cfg.headerPt, bold = boldHeader, bnFont = bnFont, enFont = enFont, style = style)
        ry += rowHeights[0]
        val hideWell = m.isPdfPartHidden("LAND_TREE_TUBEWELL", "LAND_TREE_TUBEWELL:table_tubewell")
        val rows = listOf(
            "সচল" to if (hideWell) "" else m.formatIntForPdf(m.tubewellWorking, true, true, "LAND_TREE_TUBEWELL", "LAND_TREE_TUBEWELL:table_tubewell", "LAND_TREE_TUBEWELL:well_working"),
            "অচল" to if (hideWell) "" else m.formatIntForPdf(m.tubewellBroken, true, true, "LAND_TREE_TUBEWELL", "LAND_TREE_TUBEWELL:table_tubewell", "LAND_TREE_TUBEWELL:well_broken"),
            "নিরাপদ (গভীর)" to if (hideWell) "" else m.formatIntForPdf(m.tubewellDeepSafe, true, true, "LAND_TREE_TUBEWELL", "LAND_TREE_TUBEWELL:table_tubewell", "LAND_TREE_TUBEWELL:well_deep"),
            "সাবমার্সিবল" to if (hideWell) "" else m.formatIntForPdf(m.tubewellSubmersible, true, true, "LAND_TREE_TUBEWELL", "LAND_TREE_TUBEWELL:table_tubewell", "LAND_TREE_TUBEWELL:well_sub")
        )
        rows.forEachIndexed { idx, (k, v) ->
            val rh = rowHeights[idx + 1]
            cell(ctx, c, k, x, ry, c1, rh, cfg.bodyPt, bold = boldHeader, align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont, style = style)
            cell(ctx, c, v, x + c1, ry, c2, rh, cfg.bodyPt, bold = boldVal, bnFont = bnFont, enFont = enFont, style = style)
            ry += rh
        }
        c.drawRect(x, y, x + w, y + h, style.thickBorderPaint)
    }

    private fun drawDropoutTable(
        ctx: Context?,
        c: Canvas,
        m: MonthlyReturnSchoolMeta,
        d: MonthlyReturnDropoutSummary,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        cfg: ReturnTableFontConfig,
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle
    ) {
        val boldTitle = m.isBoldFor(ReturnBoldKeys.DROPOUT_TITLE, true)
        val boldHeader = m.isBoldFor(ReturnBoldKeys.DROPOUT_HEADERS, false)
        val boldData = m.isBoldFor(ReturnBoldKeys.DROPOUT_DATA, false)
        val titleH = 11.3f
        val titlePt = cfg.titlePt.coerceIn(5.0f, 14.0f)
        cell(ctx, c, "ঝরে পড়ার তথ্য", x, y, w, titleH, titlePt, bold = boldTitle, bnFont = bnFont, enFont = enFont, style = style)

        val head1H = 35.4f
        val head2H = 13.6f
        val dataH = h - titleH - head1H - head2H
        val lastBaseW = w - 343.7f
        val groupWidths = m.resolveScaledWidths(
            floatArrayOf(68.7f, 68.8f, 68.7f, 68.7f, 68.8f, lastBaseW),
            w,
            listOf(
                ReturnColWidthKeys.DROPOUT_GRP_5Y,
                ReturnColWidthKeys.DROPOUT_GRP_EXAM,
                ReturnColWidthKeys.DROPOUT_GRP_REP,
                ReturnColWidthKeys.DROPOUT_GRP_TRANS,
                ReturnColWidthKeys.DROPOUT_GRP_COUNT,
                ReturnColWidthKeys.DROPOUT_GRP_RATE
            )
        )
        fun splitGroupSub(gw: Float, r0: Float, r1: Float, r2: Float): FloatArray {
            val s = r0 + r1 + r2
            return floatArrayOf(gw * r0 / s, gw * r1 / s, gw - gw * r0 / s - gw * r1 / s)
        }
        val subColWidths = arrayOf(
            splitGroupSub(groupWidths[0], 22.9f, 22.9f, 22.9f),
            splitGroupSub(groupWidths[1], 22.9f, 22.9f, 23.0f),
            splitGroupSub(groupWidths[2], 22.9f, 22.9f, 22.9f),
            splitGroupSub(groupWidths[3], 22.9f, 22.9f, 22.9f),
            splitGroupSub(groupWidths[4], 22.9f, 22.9f, 23.0f),
            splitGroupSub(groupWidths[5], 25.1f, 23.0f, (lastBaseW - 48.1f).coerceAtLeast(18f))
        )
        val allSubW = subColWidths.flatMap { it.toList() }

        val titles = listOf(
            "৫ বছর আগে ১ম শ্রেণিতে\nভর্তিকৃত শিশুর সংখ্যা",
            "গত বছর চূড়ান্ত মূল্যায়নে\nঅংশগ্রহণকারী শিশুর সংখ্যা",
            "পুনরাবৃত্তি শিশুর সংখ্যা",
            "গত ৫ বছরে অন্য\nবিদ্যালয়ে গমনকৃত শিশুর\nসংখ্যা",
            "ঝরে পড়া শিশুর সংখ্যা",
            "ঝরে পড়ার হার"
        )
        var gx = x
        titles.forEachIndexed { gIdx, t ->
            val gw = groupWidths[gIdx]
            cell(ctx, c, t, gx, y + titleH, gw, head1H, cfg.headerPt, bold = boldHeader, bnFont = bnFont, enFont = enFont, padX = 1.2f, style = style)
            var sx = gx
            listOf("ছাত্র", "ছাত্রী", "মোট").forEachIndexed { sIdx, sLbl ->
                val sw = subColWidths[gIdx][sIdx]
                cell(ctx, c, sLbl, sx, y + titleH + head1H, sw, head2H, cfg.headerPt, bold = boldHeader, bnFont = bnFont, enFont = enFont, padX = 0.8f, style = style)
                sx += sw
            }
            gx += gw
        }

        val dy = y + titleH + head1H + head2H
        val h5y = m.isPdfPartHidden("DROPOUT_INFO", "DROPOUT_INFO:col_enrolled_5y")
        val hExam = m.isPdfPartHidden("DROPOUT_INFO", "DROPOUT_INFO:col_last_exam")
        val hRep = m.isPdfPartHidden("DROPOUT_INFO", "DROPOUT_INFO:col_repeater")
        val hTr = m.isPdfPartHidden("DROPOUT_INFO", "DROPOUT_INFO:col_transferred")
        val hCnt = m.isPdfPartHidden("DROPOUT_INFO", "DROPOUT_INFO:col_dropout_count")
        val hRate = m.isPdfPartHidden("DROPOUT_INFO", "DROPOUT_INFO:col_dropout_rate")

        val vals = listOf(
            if (h5y) "" else m.formatIntForPdf(d.enrolled5YearsAgoBoys, true, true, "DROPOUT_INFO", "DROPOUT_INFO:col_enrolled_5y"),
            if (h5y) "" else m.formatIntForPdf(d.enrolled5YearsAgoGirls, true, true, "DROPOUT_INFO", "DROPOUT_INFO:col_enrolled_5y"),
            if (h5y) "" else m.formatIntForPdf(d.enrolled5YearsAgoBoys + d.enrolled5YearsAgoGirls, true, true, "DROPOUT_INFO", "DROPOUT_INFO:col_enrolled_5y"),
            if (hExam) "" else m.formatIntForPdf(d.lastYearFinalExamBoys, true, true, "DROPOUT_INFO", "DROPOUT_INFO:col_last_exam"),
            if (hExam) "" else m.formatIntForPdf(d.lastYearFinalExamGirls, true, true, "DROPOUT_INFO", "DROPOUT_INFO:col_last_exam"),
            if (hExam) "" else m.formatIntForPdf(d.lastYearFinalExamBoys + d.lastYearFinalExamGirls, true, true, "DROPOUT_INFO", "DROPOUT_INFO:col_last_exam"),
            if (hRep) "" else m.formatIntForPdf(d.repeaterBoys, true, true, "DROPOUT_INFO", "DROPOUT_INFO:col_repeater"),
            if (hRep) "" else m.formatIntForPdf(d.repeaterGirls, true, true, "DROPOUT_INFO", "DROPOUT_INFO:col_repeater"),
            if (hRep) "" else m.formatIntForPdf(d.repeaterBoys + d.repeaterGirls, true, true, "DROPOUT_INFO", "DROPOUT_INFO:col_repeater"),
            if (hTr) "" else m.formatIntForPdf(d.transferredOut5YearsBoys, true, true, "DROPOUT_INFO", "DROPOUT_INFO:col_transferred"),
            if (hTr) "" else m.formatIntForPdf(d.transferredOut5YearsGirls, true, true, "DROPOUT_INFO", "DROPOUT_INFO:col_transferred"),
            if (hTr) "" else m.formatIntForPdf(d.transferredOut5YearsBoys + d.transferredOut5YearsGirls, true, true, "DROPOUT_INFO", "DROPOUT_INFO:col_transferred"),
            if (hCnt) "" else m.formatIntForPdf(d.dropoutCountBoys, true, true, "DROPOUT_INFO", "DROPOUT_INFO:col_dropout_count"),
            if (hCnt) "" else m.formatIntForPdf(d.dropoutCountGirls, true, true, "DROPOUT_INFO", "DROPOUT_INFO:col_dropout_count"),
            if (hCnt) "" else m.formatIntForPdf(d.dropoutCountBoys + d.dropoutCountGirls, true, true, "DROPOUT_INFO", "DROPOUT_INFO:col_dropout_count"),
            if (hRate) "" else m.formatTextForPdf(d.dropoutRateBoys.ifBlank { "-" }, "DROPOUT_INFO", "DROPOUT_INFO:col_dropout_rate", "DROPOUT_INFO:rate_boys"),
            if (hRate) "" else m.formatTextForPdf(d.dropoutRateGirls.ifBlank { "-" }, "DROPOUT_INFO", "DROPOUT_INFO:col_dropout_rate", "DROPOUT_INFO:rate_girls"),
            if (hRate) "" else m.formatTextForPdf(d.dropoutRateTotal.ifBlank { "-" }, "DROPOUT_INFO", "DROPOUT_INFO:col_dropout_rate", "DROPOUT_INFO:rate_total")
        )
        var cx = x
        vals.forEachIndexed { idx, v ->
            val sw = allSubW[idx]
            cell(ctx, c, v, cx, dy, sw, dataH, cfg.bodyPt, bold = boldData, bnFont = bnFont, enFont = enFont, style = style)
            cx += sw
        }
        c.drawRect(x, y, x + w, y + h, style.thickBorderPaint)
    }

    // ==================== PAGE 2 ====================

    private fun drawPage2(
        ctx: Context?,
        c: Canvas,
        resolved: ResolvedMonthlyReturn,
        darkPreview: Boolean = false
    ) {
        val r = resolved.report
        val m = r.meta
        val fs = m.fontSizes
        val bnFont = m.bnFontId.ifBlank { "sutonny_mj" }
        val enFont = m.enFontId.ifBlank { "arimo" }
        val style = styleFor(darkPreview)

        // Left block: Teacher Attendance (x = 18.0..695.9, width = 677.9, table ends exact y = 513.0) — no outer margin frame
        drawTeacherAttendanceMatrix(ctx, c, resolved, 18.0f, 20.0f, 677.9f, 493.0f, fs.attendanceTable, bnFont, enFont, style)

        // Bottom 3 Signatures under Left Table (y = 515.0..590.6)
        drawPage2Signatures(ctx, c, m, 18.0f, 515.0f, 677.9f, 75.6f, fs.page2SignaturesPt, bnFont, enFont, style)

        // Right block (x = 707.4..990.2, width = 282.8, 11.5pt gutter)
        val rx = 707.4f
        val rw = 282.8f
        drawReadingFluencyTable(ctx, c, m, r.readingRows, rx, 38.5f, rw, 124.4f, fs.readingTable, bnFont, enFont, style)
        drawLastExamResultTable(ctx, c, m, r.lastExamRows, rx, 176.7f, rw, 165.8f, fs.lastExamTable, bnFont, enFont, style)
        drawBaselineSurveyTable(ctx, c, m, r.baselineRows, rx, 356.4f, rw, 156.6f, fs.baselineTable, bnFont, enFont, style)
        drawPage2Attestation(ctx, c, m, r.attestationText, rx, 515.0f, rw, 75.6f, fs.footerAndAttestationPt, fs.page2SignaturesPt, bnFont, enFont, style)
    }

    private fun drawTeacherAttendanceMatrix(
        ctx: Context?,
        c: Canvas,
        resolved: ResolvedMonthlyReturn,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        cfg: ReturnTableFontConfig,
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle
    ) {
        val r = resolved.report
        val m = r.meta
        val boldTitle = m.isBoldFor(ReturnBoldKeys.ATTENDANCE_TITLE, true)
        val boldHeader = m.isBoldFor(ReturnBoldKeys.ATTENDANCE_HEADERS, false)
        val boldData = m.isBoldFor(ReturnBoldKeys.ATTENDANCE_DATA, false)
        val hideCycleTitle = m.isPdfPartHidden("TEACHER_ATTENDANCE_11_10", "TEACHER_ATTENDANCE_11_10:cycle_title")
        val hideInTime = m.isPdfPartHidden("TEACHER_ATTENDANCE_11_10", "TEACHER_ATTENDANCE_11_10:in_time")
        val hideOutTime = m.isPdfPartHidden("TEACHER_ATTENDANCE_11_10", "TEACHER_ATTENDANCE_11_10:out_time")
        val hideTeacherNames = m.isPdfPartHidden("TEACHERS_INFO") ||
            m.isPdfPartHidden("TEACHER_ATTENDANCE_11_10", "TEACHER_ATTENDANCE_11_10:teacher_names_p2")
        val hideDates11End = m.isPdfPartHidden("TEACHER_ATTENDANCE_11_10", "TEACHER_ATTENDANCE_11_10:dates_11_end")
        val hideDates1To10 = m.isPdfPartHidden("TEACHER_ATTENDANCE_11_10", "TEACHER_ATTENDANCE_11_10:dates_1_10")

        // Title above table (20.0..38.5, ~8.4pt bold matching reference 8.38pt)
        val titleH = 18.5f
        val titlePt = cfg.titlePt.coerceIn(5.0f, 16.0f)
        val titleTxt = if (hideCycleTitle) {
            "মাসিক শিক্ষক উপস্থিতি তালিকা"
        } else {
            resolved.cycleTitleBn
        }
        drawCellTextOnly(ctx, c, titleTxt, x, y, w, titleH, titlePt, bold = boldTitle, bnFont = bnFont, enFont = enFont, style = style)

        val ty = y + titleH
        val headerH = 41.5f
        val r1H = 13.8f
        val r2H = headerH - r1H

        // Leftmost 1 column: তারিখ (vertical rotated -90°) + grouped teacher blocks
        val baseDateColW = 23.3f
        val slots = resolved.displayTeacherSlots.coerceAtLeast(1)
        val baseTeacherBlockW = (w - baseDateColW) / slots.toFloat()
        val baseInW = (baseTeacherBlockW * 0.202f).coerceIn(13f, 20f)
        val baseOutW = baseInW
        val baseSigW = (baseTeacherBlockW - baseInW - baseOutW).coerceAtLeast(24f)
        val scaledGroupW = m.resolveScaledWidths(
            floatArrayOf(baseDateColW, baseInW * slots, baseOutW * slots, baseSigW * slots),
            w,
            listOf(
                ReturnColWidthKeys.ATT_COL_DATE,
                ReturnColWidthKeys.ATT_GRP_IN,
                ReturnColWidthKeys.ATT_GRP_OUT,
                ReturnColWidthKeys.ATT_GRP_SIG
            )
        )
        val dateColW = scaledGroupW[0]
        val inW = scaledGroupW[1] / slots.toFloat()
        val outW = scaledGroupW[2] / slots.toFloat()
        val sigW = scaledGroupW[3] / slots.toFloat()
        val teacherBlockW = inW + outW + sigW

        val rotHeaderPt = (cfg.headerPt + 0.2f).coerceIn(5.5f, 13.5f)
        drawVerticalHeaderCell(ctx, c, "তারিখ", x, ty, dateColW, headerH, rotHeaderPt, boldHeader, bnFont, enFont, style)

        // Each teacher block: [আগমন (-90°)] [প্রস্থান (-90°)] [পদবী / নাম (signature column)]
        var tx = x + dateColW
        for (slotIdx in 0 until slots) {
            val t = resolved.teacherSummaries.getOrNull(slotIdx)?.teacher
            val hideSlot = m.isPdfPartHidden(
                "TEACHER_ATTENDANCE_11_10",
                "TEACHER_ATTENDANCE_11_10:slot_$slotIdx"
            ) || m.isPdfSubHidden("TEACHERS_INFO:row_$slotIdx")
            val hideHeaderName = hideTeacherNames || hideSlot || m.isPdfSubHidden("TEACHERS_INFO:col_name_mobile")
            val topTitle = if (t != null && !hideHeaderName && !m.isPdfSubHidden("TEACHERS_INFO:col_designation")) {
                "${bn((slotIdx + 1).toString())}. ${t.shortDesignationForHeader()}"
            } else {
                val emptyRole = if (slotIdx == 0) "প্রধান শিক্ষক" else "সহকারী শিক্ষক"
                "${bn((slotIdx + 1).toString())}. $emptyRole"
            }
            val tName = if (hideHeaderName) "" else m.formatTextForPdf(
                t?.splitLinesNameAndMobile()?.first.orEmpty(),
                "TEACHER_ATTENDANCE_11_10", "TEACHERS_INFO", "TEACHERS_INFO:col_name_mobile"
            )

            drawVerticalHeaderCell(ctx, c, "আগমন", tx, ty, inW, headerH, rotHeaderPt, boldHeader, bnFont, enFont, style)
            drawVerticalHeaderCell(ctx, c, "প্রস্থান", tx + inW, ty, outW, headerH, rotHeaderPt, boldHeader, bnFont, enFont, style)
            cell(ctx, c, topTitle, tx + inW + outW, ty, sigW, r1H, cfg.headerPt, bold = boldHeader, bnFont = bnFont, enFont = enFont, style = style)
            cell(ctx, c, tName, tx + inW + outW, ty + r1H, sigW, r2H, cfg.headerPt, bold = boldHeader, bnFont = bnFont, enFont = enFont, allowSingleLineWrap = true, style = style)
            tx += teacherBlockW
        }

        // Date rows (11th of month to 10th of next month) — pure white cells matching reference
        val cycleDays = resolved.attendanceCycleDays
        val rowsY = ty + headerH
        val rowsH = (y + h) - rowsY
        val rowH = rowsH / max(1, cycleDays.size).toFloat()

        cycleDays.forEachIndexed { dIdx, day ->
            val ry = rowsY + dIdx * rowH
            val dateTxt = if (m.isEnglishPreserved("TEACHER_ATTENDANCE_11_10")) {
                "${day.day.toString().padStart(2, '0')}/${day.month.toString().padStart(2, '0')}/${day.year % 100}"
            } else {
                day.dayLabelBn
            }
            cell(ctx, c, dateTxt, x, ry, dateColW, rowH, cfg.bodyPt, bold = boldData, bnFont = bnFont, enFont = enFont, style = style)

            val hideDayRow = (day.month == r.month && hideDates11End) || (day.month != r.month && hideDates1To10)
            var tCellX = x + dateColW
            for (slotIdx in 0 until slots) {
                val t = resolved.teacherSummaries.getOrNull(slotIdx)?.teacher
                val hideSlot = m.isPdfPartHidden(
                    "TEACHER_ATTENDANCE_11_10",
                    "TEACHER_ATTENDANCE_11_10:slot_$slotIdx"
                ) || m.isPdfSubHidden("TEACHERS_INFO:row_$slotIdx")
                val cellData = if (t != null) resolved.teacherGrid[t.id]?.get(day.dateIso) else null
                val inTxt = if (!hideDayRow && !hideSlot && !hideInTime && cellData != null) {
                    m.formatTextForPdf(cellData.inTime, "TEACHER_ATTENDANCE_11_10", "TEACHER_ATTENDANCE_11_10:in_time")
                } else ""
                val outTxt = if (!hideDayRow && !hideSlot && !hideOutTime && cellData != null) {
                    m.formatTextForPdf(cellData.outTime, "TEACHER_ATTENDANCE_11_10", "TEACHER_ATTENDANCE_11_10:out_time")
                } else ""
                cell(ctx, c, inTxt, tCellX, ry, inW, rowH, cfg.bodyPt, bold = boldData, bnFont = bnFont, enFont = enFont, style = style)
                cell(ctx, c, outTxt, tCellX + inW, ry, outW, rowH, cfg.bodyPt, bold = boldData, bnFont = bnFont, enFont = enFont, style = style)
                // Signature space under teacher name
                c.drawRect(tCellX + inW + outW, ry, tCellX + teacherBlockW, ry + rowH, style.borderPaint)
                tCellX += teacherBlockW
            }
        }
        c.drawRect(x, ty, x + w, y + h, style.thickBorderPaint)
    }

    private fun drawVerticalHeaderCell(
        ctx: Context?,
        c: Canvas,
        text: String,
        l: Float,
        top: Float,
        w: Float,
        h: Float,
        size: Float,
        bold: Boolean = false,
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle
    ) {
        c.drawRect(l, top, l + w, top + h, style.borderPaint)
        if (text.isBlank()) return
        val dp = PdfGen.dualPaint(ctx, size, bold, bnFont, enFont, style.ink)
        val availAlongHeight = (h - 4f).coerceAtLeast(8f)
        PdfGen.shrinkMixedToFit(dp, text, availAlongHeight, minSize = 4.2f)
        val fm = dp.bn.fontMetrics
        val baselineOffset = if (fm.descent > 0f) -(fm.ascent + fm.descent) / 2f else dp.textSize * 0.27f
        c.save()
        c.clipRect(RectF(l + 0.4f, top + 0.4f, l + w - 0.4f, top + h - 0.4f))
        c.translate(l + w / 2f, top + h / 2f)
        c.rotate(-90f)
        PdfGen.drawMixedText(c, text, 0f, baselineOffset, dp, Paint.Align.CENTER)
        c.restore()
    }

    private fun drawPage2Signatures(
        ctx: Context?,
        c: Canvas,
        m: MonthlyReturnSchoolMeta,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        basePt: Float,
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle
    ) {
        val boldSig = m.isBoldFor(ReturnBoldKeys.PAGE2_SIGNATURES, false)
        val sigPt = basePt.coerceIn(5.0f, 14.5f)
        val topPt = (sigPt + 0.1f).coerceIn(5.0f, 14.5f)
        // Exact Base horizontal centers across 18..695.9: [0..176], [260..476], [486..656]
        val c1X = x
        val c1W = 176f
        val c2X = x + 260f
        val c2W = 216f
        val c3X = x + 486f
        val c3W = (w - 486f).coerceAtLeast(140f)

        val topY = y + 19f
        drawCellTextOnly(ctx, c, "প্রতিস্বাক্ষরিত", c1X, topY, c1W, 13f, topPt, bold = boldSig, bnFont = bnFont, enFont = enFont, style = style)
        drawCellTextOnly(ctx, c, "যাচাইকৃত", c2X, topY, c2W, 13f, topPt, bold = boldSig, bnFont = bnFont, enFont = enFont, style = style)

        val bottomY = y + h - 10f
        drawCellTextOnly(ctx, c, "উপজেলা প্রাথমিক শিক্ষা অফিসার", c1X, bottomY, c1W, 12f, sigPt, bold = boldSig, bnFont = bnFont, enFont = enFont, style = style)
        drawCellTextOnly(ctx, c, "উপজেলা সহকারী প্রাথমিক শিক্ষা অফিসার", c2X, bottomY, c2W, 12f, sigPt, bold = boldSig, bnFont = bnFont, enFont = enFont, style = style)
        drawCellTextOnly(ctx, c, "এসএমসি সভাপতির স্বাক্ষর ও সীল", c3X, bottomY, c3W, 12f, sigPt, bold = boldSig, bnFont = bnFont, enFont = enFont, style = style)
    }

    private fun drawReadingFluencyTable(
        ctx: Context?,
        c: Canvas,
        m: MonthlyReturnSchoolMeta,
        rows: List<MonthlyReturnReadingRow>,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        cfg: ReturnTableFontConfig,
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle
    ) {
        val boldTitle = m.isBoldFor(ReturnBoldKeys.READING_TITLE, true)
        val boldHeader = m.isBoldFor(ReturnBoldKeys.READING_HEADERS, false)
        val boldData = m.isBoldFor(ReturnBoldKeys.READING_DATA, false)
        val titleH = 13.8f
        val titlePt = cfg.titlePt.coerceIn(5.0f, 15.0f)
        cell(ctx, c, "পঠন দক্ষতা সংক্রান্ত তথ্য", x, y, w, titleH, titlePt, bold = boldTitle, bnFont = bnFont, enFont = enFont, style = style)

        val hy = y + titleH
        val hh = 41.5f
        val r1H = 27.7f
        val r2H = hh - r1H
        val colW = m.resolveScaledWidths(
            floatArrayOf(30.4f, 30.4f, 30.4f, 30.4f, 32.7f, 30.4f, 30.4f, w - 215.1f),
            w,
            listOf(
                ReturnColWidthKeys.READ_COL_CLASS,
                ReturnColWidthKeys.READ_COL_COUNT,
                ReturnColWidthKeys.READ_GRP_FLUENT,
                ReturnColWidthKeys.READ_GRP_FLUENT,
                ReturnColWidthKeys.READ_GRP_ASSISTED,
                ReturnColWidthKeys.READ_GRP_ASSISTED,
                ReturnColWidthKeys.READ_GRP_UNABLE,
                ReturnColWidthKeys.READ_GRP_UNABLE
            )
        )
        val hSub = cfg.headerPt.coerceAtLeast(4.5f)

        cell(ctx, c, "শ্রেণি", x, hy, colW[0], hh, cfg.headerPt, bold = boldHeader, bnFont = bnFont, enFont = enFont, style = style)
        cell(ctx, c, "শিক্ষার্থী\nসংখ্যা", x + colW[0], hy, colW[1], hh, hSub, bold = boldHeader, bnFont = bnFont, enFont = enFont, style = style)

        val groupSpecs = listOf(
            Triple("সাবলীলভাবে পড়তে\nপারে", colW[2], colW[3]),
            Triple("শিক্ষকের সহায়তায়\nপড়তে পারে", colW[4], colW[5]),
            Triple("একেবারেই পড়তে পারে\nনা", colW[6], colW[7])
        )
        var gx = x + colW[0] + colW[1]
        groupSpecs.forEach { (t, wBn, wEn) ->
            cell(ctx, c, t, gx, hy, wBn + wEn, r1H, hSub, bold = boldHeader, bnFont = bnFont, enFont = enFont, allowSingleLineWrap = true, style = style)
            cell(ctx, c, "বাংলা", gx, hy + r1H, wBn, r2H, hSub, bold = boldHeader, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)
            cell(ctx, c, "ইংরেজি", gx + wBn, hy + r1H, wEn, r2H, hSub, bold = boldHeader, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)
            gx += wBn + wEn
        }

        val hideCount = m.isPdfPartHidden("READING_FLUENCY", "READING_FLUENCY:col_count")
        val hideFluent = m.isPdfPartHidden("READING_FLUENCY", "READING_FLUENCY:col_fluent")
        val hideAssisted = m.isPdfPartHidden("READING_FLUENCY", "READING_FLUENCY:col_assisted")
        val hideUnable = m.isPdfPartHidden("READING_FLUENCY", "READING_FLUENCY:col_unable")

        val bodyY = hy + hh
        val rowH = ((y + h) - bodyY) / max(1, rows.size).toFloat()
        rows.forEachIndexed { idx, rr ->
            val ry = bodyY + idx * rowH
            val rowKey = "READING_FLUENCY:row_${idx + 1}"
            val hideRow = m.isPdfPartHidden("READING_FLUENCY", rowKey)
            val vals = listOf(
                rr.classLabel,
                if (hideRow || hideCount) "" else m.formatIntForPdf(rr.studentCount, false, true, "READING_FLUENCY", rowKey, "READING_FLUENCY:col_count"),
                if (hideRow || hideFluent) "" else m.formatIntForPdf(rr.fluentBn, false, true, "READING_FLUENCY", rowKey, "READING_FLUENCY:col_fluent"),
                if (hideRow || hideFluent) "" else m.formatIntForPdf(rr.fluentEn, false, true, "READING_FLUENCY", rowKey, "READING_FLUENCY:col_fluent"),
                if (hideRow || hideAssisted) "" else m.formatIntForPdf(rr.assistedBn, false, true, "READING_FLUENCY", rowKey, "READING_FLUENCY:col_assisted"),
                if (hideRow || hideAssisted) "" else m.formatIntForPdf(rr.assistedEn, false, true, "READING_FLUENCY", rowKey, "READING_FLUENCY:col_assisted"),
                if (hideRow || hideUnable) "" else m.formatIntForPdf(rr.unableBn, false, true, "READING_FLUENCY", rowKey, "READING_FLUENCY:col_unable"),
                if (hideRow || hideUnable) "" else m.formatIntForPdf(rr.unableEn, false, true, "READING_FLUENCY", rowKey, "READING_FLUENCY:col_unable")
            )
            var cx = x
            vals.forEachIndexed { cIdx, txt ->
                cell(ctx, c, txt, cx, ry, colW[cIdx], rowH, cfg.bodyPt, bold = boldData, bnFont = bnFont, enFont = enFont, style = style)
                cx += colW[cIdx]
            }
        }
        c.drawRect(x, y, x + w, y + h, style.thickBorderPaint)
    }

    private fun drawLastExamResultTable(
        ctx: Context?,
        c: Canvas,
        m: MonthlyReturnSchoolMeta,
        rows: List<MonthlyReturnLastExamRow>,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        cfg: ReturnTableFontConfig,
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle
    ) {
        val boldTitle = m.isBoldFor(ReturnBoldKeys.LAST_EXAM_TITLE, true)
        val boldHeader = m.isBoldFor(ReturnBoldKeys.LAST_EXAM_HEADERS, false)
        val boldData = m.isBoldFor(ReturnBoldKeys.LAST_EXAM_DATA, false)
        val titleH = 13.8f
        val titlePt = cfg.titlePt.coerceIn(5.0f, 15.0f)
        cell(ctx, c, "গত চূড়ান্ত মূল্যায়নের ফলাফল", x, y, w, titleH, titlePt, bold = boldTitle, bnFont = bnFont, enFont = enFont, style = style)

        val hy = y + titleH
        val hh = 41.5f
        val r1H = 27.7f
        val r2H = hh - r1H
        val colW = m.resolveScaledWidths(
            floatArrayOf(30.4f, 30.4f, 30.4f, 30.4f, 32.7f, 30.4f, 30.4f, 37.3f, w - 252.4f),
            w,
            listOf(
                ReturnColWidthKeys.EXAM_COL_CLASS,
                ReturnColWidthKeys.EXAM_GRP_ADMITTED,
                ReturnColWidthKeys.EXAM_GRP_ADMITTED,
                ReturnColWidthKeys.EXAM_GRP_APPEARED,
                ReturnColWidthKeys.EXAM_GRP_APPEARED,
                ReturnColWidthKeys.EXAM_GRP_PASSED,
                ReturnColWidthKeys.EXAM_GRP_PASSED,
                ReturnColWidthKeys.EXAM_GRP_FAILED,
                ReturnColWidthKeys.EXAM_GRP_FAILED
            )
        )
        val hSub = cfg.headerPt.coerceAtLeast(4.5f)

        cell(ctx, c, "শ্রেণি", x, hy, colW[0], hh, cfg.headerPt, bold = boldHeader, bnFont = bnFont, enFont = enFont, style = style)
        val groups = listOf("মোট ভর্তিকৃত", "পরীক্ষায়\nঅংশগ্রহণকারী", "উত্তীর্ণ", "অনুত্তীর্ণ")
        var gx = x + colW[0]
        groups.forEachIndexed { gIdx, g ->
            val w1 = colW[1 + gIdx * 2]
            val w2 = colW[2 + gIdx * 2]
            cell(ctx, c, g, gx, hy, w1 + w2, r1H, hSub, bold = boldHeader, bnFont = bnFont, enFont = enFont, allowSingleLineWrap = true, style = style)
            cell(ctx, c, "মোট", gx, hy + r1H, w1, r2H, hSub, bold = boldHeader, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)
            cell(ctx, c, "ছাত্রী", gx + w1, hy + r1H, w2, r2H, hSub, bold = boldHeader, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)
            gx += w1 + w2
        }

        val hAdm = m.isPdfPartHidden("LAST_FINAL_EXAM", "LAST_FINAL_EXAM:col_admitted")
        val hApp = m.isPdfPartHidden("LAST_FINAL_EXAM", "LAST_FINAL_EXAM:col_appeared")
        val hPass = m.isPdfPartHidden("LAST_FINAL_EXAM", "LAST_FINAL_EXAM:col_passed")
        val hFail = m.isPdfPartHidden("LAST_FINAL_EXAM", "LAST_FINAL_EXAM:col_failed")

        val bodyY = hy + hh
        val rowCount = rows.size + 1
        val rowH = ((y + h) - bodyY) / rowCount.toFloat()

        rows.forEachIndexed { idx, er ->
            val ry = bodyY + idx * rowH
            val rowKey = "LAST_FINAL_EXAM:row_${er.classId}"
            val hideRow = m.isPdfPartHidden("LAST_FINAL_EXAM", rowKey)
            val vals = listOf(
                er.classLabel,
                if (hideRow || hAdm) "" else m.formatIntForPdf(er.admittedTotal, true, true, "LAST_FINAL_EXAM", rowKey, "LAST_FINAL_EXAM:col_admitted"),
                if (hideRow || hAdm) "" else m.formatIntForPdf(er.admittedGirls, true, true, "LAST_FINAL_EXAM", rowKey, "LAST_FINAL_EXAM:col_admitted"),
                if (hideRow || hApp) "" else m.formatIntForPdf(er.appearedTotal, true, true, "LAST_FINAL_EXAM", rowKey, "LAST_FINAL_EXAM:col_appeared"),
                if (hideRow || hApp) "" else m.formatIntForPdf(er.appearedGirls, true, true, "LAST_FINAL_EXAM", rowKey, "LAST_FINAL_EXAM:col_appeared"),
                if (hideRow || hPass) "" else m.formatIntForPdf(er.passedTotal, true, true, "LAST_FINAL_EXAM", rowKey, "LAST_FINAL_EXAM:col_passed"),
                if (hideRow || hPass) "" else m.formatIntForPdf(er.passedGirls, true, true, "LAST_FINAL_EXAM", rowKey, "LAST_FINAL_EXAM:col_passed"),
                if (hideRow || hFail) "" else m.formatIntForPdf(er.failedTotal, true, true, "LAST_FINAL_EXAM", rowKey, "LAST_FINAL_EXAM:col_failed"),
                if (hideRow || hFail) "" else m.formatIntForPdf(er.failedGirls, true, true, "LAST_FINAL_EXAM", rowKey, "LAST_FINAL_EXAM:col_failed")
            )
            var cx = x
            vals.forEachIndexed { cIdx, txt ->
                cell(ctx, c, txt, cx, ry, colW[cIdx], rowH, cfg.bodyPt, bold = boldData, bnFont = bnFont, enFont = enFont, style = style)
                cx += colW[cIdx]
            }
        }

        val ty = bodyY + rows.size * rowH
        val hTot = m.isPdfPartHidden("LAST_FINAL_EXAM", "LAST_FINAL_EXAM:row_total")
        val totVals = listOf(
            "মোট",
            if (hTot || hAdm) "" else m.formatIntForPdf(rows.sumOf { it.admittedTotal }, true, true, "LAST_FINAL_EXAM", "LAST_FINAL_EXAM:row_total", "LAST_FINAL_EXAM:col_admitted"),
            if (hTot || hAdm) "" else m.formatIntForPdf(rows.sumOf { it.admittedGirls }, true, true, "LAST_FINAL_EXAM", "LAST_FINAL_EXAM:row_total", "LAST_FINAL_EXAM:col_admitted"),
            if (hTot || hApp) "" else m.formatIntForPdf(rows.sumOf { it.appearedTotal }, true, true, "LAST_FINAL_EXAM", "LAST_FINAL_EXAM:row_total", "LAST_FINAL_EXAM:col_appeared"),
            if (hTot || hApp) "" else m.formatIntForPdf(rows.sumOf { it.appearedGirls }, true, true, "LAST_FINAL_EXAM", "LAST_FINAL_EXAM:row_total", "LAST_FINAL_EXAM:col_appeared"),
            if (hTot || hPass) "" else m.formatIntForPdf(rows.sumOf { it.passedTotal }, true, true, "LAST_FINAL_EXAM", "LAST_FINAL_EXAM:row_total", "LAST_FINAL_EXAM:col_passed"),
            if (hTot || hPass) "" else m.formatIntForPdf(rows.sumOf { it.passedGirls }, true, true, "LAST_FINAL_EXAM", "LAST_FINAL_EXAM:row_total", "LAST_FINAL_EXAM:col_passed"),
            if (hTot || hFail) "" else m.formatIntForPdf(rows.sumOf { it.failedTotal }, true, true, "LAST_FINAL_EXAM", "LAST_FINAL_EXAM:row_total", "LAST_FINAL_EXAM:col_failed"),
            if (hTot || hFail) "" else m.formatIntForPdf(rows.sumOf { it.failedGirls }, true, true, "LAST_FINAL_EXAM", "LAST_FINAL_EXAM:row_total", "LAST_FINAL_EXAM:col_failed")
        )
        var tx = x
        totVals.forEachIndexed { cIdx, txt ->
            cell(ctx, c, txt, tx, ty, colW[cIdx], rowH, cfg.bodyPt, bold = boldData, bnFont = bnFont, enFont = enFont, style = style)
            tx += colW[cIdx]
        }
        c.drawRect(x, y, x + w, y + h, style.thickBorderPaint)
    }

    private fun drawBaselineSurveyTable(
        ctx: Context?,
        c: Canvas,
        m: MonthlyReturnSchoolMeta,
        rows: List<MonthlyReturnBaselineClassRow>,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        cfg: ReturnTableFontConfig,
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle
    ) {
        val boldTitle = m.isBoldFor(ReturnBoldKeys.BASELINE_TITLE, true)
        val boldHeader = m.isBoldFor(ReturnBoldKeys.BASELINE_HEADERS, false)
        val boldData = m.isBoldFor(ReturnBoldKeys.BASELINE_DATA, false)
        val titleH = 13.8f
        val titlePt = cfg.titlePt.coerceIn(5.0f, 15.0f)
        cell(ctx, c, "বেস লাইন সার্ভে বিবরণী", x, y, w, titleH, titlePt, bold = boldTitle, bnFont = bnFont, enFont = enFont, style = style)

        val hy = y + titleH
        val hh = 18.4f
        val colW = m.resolveScaledWidths(
            floatArrayOf(30.4f, 30.4f, 60.8f, 32.7f, 30.4f, 30.4f, 37.3f, w - 252.4f),
            w,
            listOf(
                ReturnColWidthKeys.BASE_COL_CLASS,
                ReturnColWidthKeys.BASE_COL_ADMITTED,
                ReturnColWidthKeys.BASE_COL_SUBJECT,
                ReturnColWidthKeys.BASE_COL_COMPLETED,
                ReturnColWidthKeys.BASE_COL_GOOD,
                ReturnColWidthKeys.BASE_COL_AVERAGE,
                ReturnColWidthKeys.BASE_COL_BELOW,
                ReturnColWidthKeys.BASE_COL_EXCLUDED
            )
        )
        val headers = listOf(
            "শ্রেণি",
            "ভর্তিকৃত\nশিক্ষার্থী",
            "বিষয়",
            "বেসলাইন\nসম্পূর্ণকারী",
            "উত্তম",
            "চলতিমান",
            "চলতিমানের\nনিচে",
            "বেসলাইন\nবহির্ভূত"
        )
        var hx = x
        headers.forEachIndexed { idx, hdr ->
            cell(ctx, c, hdr, hx, hy, colW[idx], hh, cfg.headerPt, bold = boldHeader, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)
            hx += colW[idx]
        }

        val hAdm = m.isPdfPartHidden("BASELINE_SURVEY", "BASELINE_SURVEY:col_admitted")
        val hComp = m.isPdfPartHidden("BASELINE_SURVEY", "BASELINE_SURVEY:col_completed")
        val hGood = m.isPdfPartHidden("BASELINE_SURVEY", "BASELINE_SURVEY:col_good")
        val hAvg = m.isPdfPartHidden("BASELINE_SURVEY", "BASELINE_SURVEY:col_average")
        val hBelow = m.isPdfPartHidden("BASELINE_SURVEY", "BASELINE_SURVEY:col_below")
        val hExcl = m.isPdfPartHidden("BASELINE_SURVEY", "BASELINE_SURVEY:col_excluded")
        val subKeys = listOf("BASELINE_SURVEY:sub_bn", "BASELINE_SURVEY:sub_math", "BASELINE_SURVEY:sub_en")

        val bodyY = hy + hh
        val totalSubRows = rows.sumOf { max(1, it.subjects.size) }.coerceAtLeast(1)
        val subH = ((y + h) - bodyY) / totalSubRows.toFloat()

        var curY = bodyY
        rows.forEachIndexed { clsIdx, br ->
            val subs = br.subjects.ifEmpty { defaultBaselineRows().first().subjects }
            val clsSpanH = subH * subs.size
            val clsRowKey = "BASELINE_SURVEY:row_class_${clsIdx + 3}"
            val hideClassRow = m.isPdfPartHidden("BASELINE_SURVEY", clsRowKey)
            cell(ctx, c, br.classLabel, x, curY, colW[0], clsSpanH, cfg.bodyPt, bold = boldData, bnFont = bnFont, enFont = enFont, style = style)
            cell(
                ctx, c,
                if (hideClassRow || hAdm) "" else m.formatIntForPdf(br.admittedCount, true, true, "BASELINE_SURVEY", clsRowKey, "BASELINE_SURVEY:col_admitted"),
                x + colW[0], curY, colW[1], clsSpanH, cfg.bodyPt, bold = boldData, bnFont = bnFont, enFont = enFont, style = style
            )

            subs.forEachIndexed { sIdx, sub ->
                val sy = curY + sIdx * subH
                var sx = x + colW[0] + colW[1]
                val subKey = subKeys.getOrElse(sIdx) { "BASELINE_SURVEY:sub_bn" }
                val hideSubRow = hideClassRow || m.isPdfSubHidden(subKey)
                val vals = listOf(
                    sub.subjectLabel,
                    if (hideSubRow || hComp) "" else m.formatTextForPdf(sub.completed, "BASELINE_SURVEY", clsRowKey, subKey, "BASELINE_SURVEY:col_completed"),
                    if (hideSubRow || hGood) "" else m.formatTextForPdf(sub.good, "BASELINE_SURVEY", clsRowKey, subKey, "BASELINE_SURVEY:col_good"),
                    if (hideSubRow || hAvg) "" else m.formatTextForPdf(sub.average, "BASELINE_SURVEY", clsRowKey, subKey, "BASELINE_SURVEY:col_average"),
                    if (hideSubRow || hBelow) "" else m.formatTextForPdf(sub.belowAverage, "BASELINE_SURVEY", clsRowKey, subKey, "BASELINE_SURVEY:col_below"),
                    if (hideSubRow || hExcl) "" else m.formatTextForPdf(sub.excluded, "BASELINE_SURVEY", clsRowKey, subKey, "BASELINE_SURVEY:col_excluded")
                )
                vals.forEachIndexed { vIdx, v ->
                    cell(ctx, c, v, sx, sy, colW[vIdx + 2], subH, cfg.bodyPt, bold = boldData, bnFont = bnFont, enFont = enFont, style = style)
                    sx += colW[vIdx + 2]
                }
            }
            curY += clsSpanH
        }
        c.drawRect(x, y, x + w, y + h, style.thickBorderPaint)
    }

    private fun drawPage2Attestation(
        ctx: Context?,
        c: Canvas,
        m: MonthlyReturnSchoolMeta,
        attestationBody: String,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        basePt: Float,
        sigBasePt: Float,
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle
    ) {
        val boldBody = m.isBoldFor(ReturnBoldKeys.PAGE2_ATTESTATION, false)
        val boldSig = m.isBoldFor(ReturnBoldKeys.PAGE2_SIGNATURES, false)
        val textPt = basePt.coerceIn(5.0f, 14.5f)
        val sigPt = sigBasePt.coerceIn(5.0f, 14.5f)
        val dpBody = PdfGen.dualPaint(ctx, textPt, boldBody, bnFont, enFont, style.ink)
        val sigBottomY = y + h - 10f
        val hideBody = m.isPdfPartHidden("MISC_SETTINGS", "MISC_SETTINGS:attestation_body")
        if (!hideBody) {
            val formattedBody = m.formatTextForPdf(attestationBody, "MISC_SETTINGS", "MISC_SETTINGS:attestation_body")
            val availLinesH = (sigBottomY - 6f - (y + textPt)).coerceAtLeast(18f)
            val paraCount = formattedBody.split("\n").size.coerceAtLeast(1)
            var lines = wrapMixedText(formattedBody, dpBody, w - 4f)
            while (dpBody.textSize > 5.0f) {
                val lhTest = dpBody.textSize * 1.38f
                val fitsHeight = lines.size * lhTest <= availLinesH
                val fitsBulletsOneLine = dpBody.textSize <= 5.5f || lines.size <= paraCount
                if (fitsHeight && fitsBulletsOneLine) break
                dpBody.textSize = max(5.0f, dpBody.textSize - 0.25f)
                lines = wrapMixedText(formattedBody, dpBody, w - 4f)
            }
            val lh = (dpBody.textSize * 1.42f).coerceAtMost(availLinesH / (lines.size + 1).coerceAtLeast(1))
            var curY = y + dpBody.textSize * 1.05f
            PdfGen.drawMixedText(c, "এই মর্মে প্রত্যয়ন করছি যে,", x + 2f, curY, dpBody, Paint.Align.LEFT)
            curY += lh
            lines.forEach { line ->
                if (curY <= sigBottomY - 4f) {
                    PdfGen.drawMixedText(c, line, x + 2f, curY, dpBody, Paint.Align.LEFT)
                }
                curY += lh
            }
        }
        drawCellTextOnly(
            ctx, c,
            "প্রধান শিক্ষকের স্বাক্ষর ও সীল",
            x, sigBottomY, w, 12f,
            size = sigPt, bold = boldSig, bnFont = bnFont, enFont = enFont, style = style
        )
    }

    // ==================== TEXT & CELL HELPERS ====================

    private fun cell(
        ctx: Context?,
        c: Canvas,
        text: String,
        l: Float,
        top: Float,
        w: Float,
        h: Float,
        size: Float = 7.3f,
        bold: Boolean = false,
        align: Paint.Align = Paint.Align.CENTER,
        bnFont: String = "sutonny_mj",
        enFont: String = "arimo",
        padX: Float = 1.6f,
        allowSingleLineWrap: Boolean = false,
        preventWrap: Boolean = false,
        style: ReturnDrawStyle
    ) {
        c.drawRect(l, top, l + w, top + h, style.borderPaint)
        if (text.isBlank()) return
        drawWrappedOrShrunkCell(
            ctx, c, text, l, top, w, h, size, bold, align, bnFont, enFont,
            padX = padX, allowSingleLineWrap = allowSingleLineWrap, preventWrap = preventWrap, style = style
        )
    }

    private fun drawCellTextOnly(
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
        style: ReturnDrawStyle
    ) {
        if (text.isBlank()) return
        drawWrappedOrShrunkCell(ctx, c, text, l, top, w, h, size, bold, align, bnFont, enFont, padX = 1.6f, style = style)
    }

    private fun drawWrappedOrShrunkCell(
        ctx: Context?,
        c: Canvas,
        text: String,
        l: Float,
        top: Float,
        w: Float,
        h: Float,
        size: Float,
        bold: Boolean,
        align: Paint.Align,
        bnFont: String,
        enFont: String,
        padX: Float,
        allowSingleLineWrap: Boolean = false,
        preventWrap: Boolean = false,
        style: ReturnDrawStyle
    ) {
        val effectivePadX = if (align == Paint.Align.CENTER && w <= 32f) {
            minOf(padX, 0.9f)
        } else {
            minOf(padX, (w * 0.10f).coerceAtLeast(0.9f))
        }
        val availW = (w - effectivePadX * 2f).coerceAtLeast(4f)
        val availH = (h - 0.8f).coerceAtLeast(4f)
        val dp = PdfGen.dualPaint(ctx, size, bold, bnFont, enFont, style.ink)

        val explicitLines = text.split("\n").map { it.trimEnd() }
        val hasExplicitBreak = explicitLines.size > 1
        val canWrap = !preventWrap && ((allowSingleLineWrap && h >= 11.2f) || h >= 14.0f || hasExplicitBreak)
        var lines = if (canWrap) {
            wrapMixedText(text, dp, availW)
        } else {
            explicitLines
        }

        val minShrinkPt = if (hasExplicitBreak) 3.4f else 4.2f
        // Shrink only when text exceeds cell bounds; use tighter single-line glyph height so short rows keep full pt size
        while (dp.textSize > minShrinkPt) {
            val maxLineW = lines.maxOfOrNull { PdfGen.measureMixedText(it, dp) } ?: 0f
            val totalH = if (lines.size == 1) dp.textSize * 0.90f else lines.size * dp.textSize * 1.08f
            if (maxLineW <= availW && totalH <= availH) break
            dp.textSize = max(minShrinkPt, dp.textSize - 0.25f)
            if (canWrap && (text.contains(" ") || hasExplicitBreak)) {
                lines = wrapMixedText(text, dp, availW)
            }
        }

        val lh = dp.textSize * 1.08f
        var curY = if (lines.size == 1) {
            top + h / 2f + dp.textSize * 0.27f
        } else {
            top + (h - lh * (lines.size - 1)) / 2f + dp.textSize * 0.27f
        }
        val xPos = when (align) {
            Paint.Align.LEFT -> l + effectivePadX
            Paint.Align.CENTER -> l + w / 2f
            Paint.Align.RIGHT -> l + w - effectivePadX
        }
        c.save()
        c.clipRect(RectF(l + 0.3f, top + 0.3f, l + w - 0.3f, top + h - 0.3f))
        lines.forEach { ln ->
            PdfGen.drawMixedText(c, ln, xPos, curY, dp, align)
            curY += lh
        }
        c.restore()
    }

    private fun wrapMixedText(text: String, dp: PdfGen.DualPaint, maxW: Float): List<String> {
        val out = mutableListOf<String>()
        text.split("\n").forEach { para ->
            val words = para.split(" ")
            var cur = ""
            words.forEach { word ->
                val candidate = if (cur.isEmpty()) word else "$cur $word"
                if (PdfGen.measureMixedText(candidate, dp) <= maxW || cur.isEmpty()) {
                    cur = candidate
                } else {
                    out += cur
                    cur = word
                }
            }
            if (cur.isNotEmpty() || para.isEmpty()) out += cur
        }
        return out
    }
}
