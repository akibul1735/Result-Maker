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

        val hideThisMonth = m.isPdfGroupHidden("THIS_MONTH")
        val hideSchoolProfile = m.isPdfGroupHidden("SCHOOL_PROFILE")
        val hideOfficers = m.isPdfGroupHidden("OFFICERS_INSPECTION")
        val hideSchoolInfo = m.isPdfGroupHidden("SCHOOL_FACILITIES")
        val hideTeachers = m.isPdfGroupHidden("TEACHERS_INFO")
        val hideLeave = m.isPdfGroupHidden("HOLIDAY_LEAVE")
        val hideStudentCounts = m.isPdfGroupHidden("STUDENTS_COUNT")
        val hideStudentAttendance = m.isPdfGroupHidden("STUDENTS_ATTENDANCE")
        val hideSurvey = m.isPdfGroupHidden("SURVEY_INFO")
        val hideLandTreeWell = m.isPdfGroupHidden("LAND_TREE_TUBEWELL")
        val hideDropout = m.isPdfGroupHidden("DROPOUT_INFO")

        // 1. Header Band (x = 18..723.4, y = 18..58.7) — no outer page margin frame, matching reference
        val upazilaTxt = m.upazila.ifBlank { DEFAULT_UPAZILA }
        val districtTxt = m.district.ifBlank { DEFAULT_DISTRICT }
        val topHeaderTitle = if (hideSchoolProfile) {
            "বিদ্যালয়ের মাসিক বিবরণী (রিটার্ন), উপজেলা শিক্ষা অফিস ।"
        } else {
            "বিদ্যালয়ের মাসিক বিবরণী (রিটার্ন), উপজেলা শিক্ষা অফিস, $upazilaTxt, $districtTxt ।"
        }
        drawCellTextOnly(
            ctx, c,
            topHeaderTitle,
            18.0f, 18.5f, 705.4f, 18.0f, fs.topHeaderTitlePt, bold = true, bnFont = bnFont, enFont = enFont, style = style
        )
        drawCellTextOnly(
            ctx, c,
            if (hideSchoolProfile) "" else m.schoolName.ifBlank { "বিদ্যালয়ের নাম" },
            18.0f, 36.5f, 705.4f, 21.5f, fs.topSchoolNamePt, bold = true, bnFont = bnFont, enFont = enFont, style = style
        )

        // Top-right 3-row status box (x = 723.4..990.2, y = 18.0..58.7) — outer border only, matching reference
        val bx = 723.4f
        val by = 18.0f
        val bw = 266.8f
        val r1H = 15.5f
        val r2H = 12.6f
        val r3H = 12.6f
        val monthBoxPt = (fs.topHeaderTitlePt * 0.80f).coerceIn(6.2f, 12.0f)
        val schoolNoValPt = (fs.topHeaderTitlePt * 1.49f).coerceIn(10.0f, 19.0f)
        val statusRowPt = (fs.topHeaderTitlePt * 0.80f).coerceIn(6.2f, 11.0f)
        drawCellTextOnly(
            ctx, c,
            if (hideThisMonth) "মাস : " else "মাস : ${r.monthTitleBn}",
            bx + 6f, by, 146f, r1H, monthBoxPt, bold = true, align = Paint.Align.LEFT,
            bnFont = bnFont, enFont = enFont, style = style
        )
        drawSchoolNoTextOnly(
            ctx, c,
            if (hideThisMonth) "" else bn(m.schoolNumber),
            bx + 152f, by, bw - 154f, r1H,
            labelPt = monthBoxPt,
            valPt = schoolNoValPt,
            bnFont = bnFont, enFont = enFont, style = style
        )
        drawCellTextOnly(
            ctx, c,
            if (hideThisMonth) "উপজেলা থেকে বিদ্যালয়ের দূরত্ব : " else "উপজেলা থেকে বিদ্যালয়ের দূরত্ব : ${bn(m.distanceFromUpazila)}",
            bx, by + r1H, bw, r2H, statusRowPt, bold = false, align = Paint.Align.CENTER,
            bnFont = bnFont, enFont = enFont, style = style
        )
        drawCellTextOnly(
            ctx, c,
            if (hideThisMonth) "কার্য দিবস সংখ্যা:" else "কার্য দিবস সংখ্যা: ${pad2Bn(resolved.workingDayStats.effectiveWorkingDays)}",
            bx, by + r1H + r2H, bw / 2f, r3H, statusRowPt, bold = false, align = Paint.Align.CENTER,
            bnFont = bnFont, enFont = enFont, style = style
        )
        drawCellTextOnly(
            ctx, c,
            if (hideThisMonth) "পাঠ দিবস সংখ্যা :" else "পাঠ দিবস সংখ্যা : ${pad2Bn(resolved.workingDayStats.effectiveTeachingDays)}",
            bx + bw / 2f, by + r1H + r2H, bw / 2f, r3H, statusRowPt, bold = false, align = Paint.Align.CENTER,
            bnFont = bnFont, enFont = enFont, style = style
        )
        c.drawRect(bx, by, bx + bw, by + r1H + r2H + r3H, style.thickBorderPaint)

        // Address strip (x = 18.0..990.2, y = 59.5..75.5) with exact base dotted spans
        drawAddressStrip(ctx, c, m, 18.0f, 59.5f, 972.2f, 16.0f, fs.addressStripPt, bnFont, enFont, style, hideValues = hideSchoolProfile)

        // 2. Upper Metadata Strip (Left 6 cols x = 18.0..817.3 + 17.2pt gutter + Right col x = 834.5..990.1, y = 76.9..129.0)
        drawUpperMetadataGrid(
            ctx, c, m, 18.0f, 76.9f, 799.3f, 52.1f, 834.5f, 155.6f, fs.upperMeta, bnFont, enFont, style,
            hideSchoolProfile = hideSchoolProfile,
            hideOfficers = hideOfficers
        )

        // 3. Right Full-Height Column: বিদ্যালয়ের তথ্যাবলী (x = 834.5..990.1, y = 138.1..593.1)
        drawSchoolInfoSidebar(ctx, c, m.schoolInfoItems, 834.5f, 138.1f, 155.6f, 455.0f, fs.schoolInfoTable, bnFont, enFont, style, hideValues = hideSchoolInfo)

        // 4. Middle-Left: শিক্ষক তথ্য (x = 18.0..817.3, y = 138.0..383.1)
        drawTeacherInfoTable(ctx, c, resolved, 18.0f, 138.0f, 799.3f, 245.1f, fs.teacherTable, bnFont, enFont, style, hideValues = hideTeachers, hideCasualLeave = hideLeave)

        // 5. Lower-Left Middle Row (flush-joined at x = 375.2):
        //    ছাত্র-ছাত্রীর তথ্য (x = 18.0..375.2) & জরিপ তথ্য (x = 375.2..817.3), y = 392.2..510.1
        drawStudentStatsTable(ctx, c, resolved, 18.0f, 392.2f, 357.2f, 117.9f, fs.studentTable, bnFont, enFont, style, hideCounts = hideStudentCounts, hideAttendance = hideStudentAttendance)
        drawSurveyTable(ctx, c, r.surveyRows, 375.2f, 392.2f, 442.1f, 117.9f, fs.surveyTable, bnFont, enFont, style, hideValues = hideSurvey)

        // 6. Bottom-Left Row (y = 519.2..593.1, h = 73.9) — Land/Tree/Tubewell joined flush at x = 18.0..375.2
        drawLandTable(ctx, c, m, 18.0f, 519.2f, 144.4f, 73.9f, fs.bottomSmallTables, bnFont, enFont, style, hideValues = hideLandTreeWell)
        drawTreeTable(ctx, c, m, 162.4f, 519.2f, 116.6f, 73.9f, fs.bottomSmallTables, bnFont, enFont, style, hideValues = hideLandTreeWell)
        drawTubewellTable(ctx, c, m, 279.0f, 519.2f, 96.2f, 73.9f, fs.bottomSmallTables, bnFont, enFont, style, hideValues = hideLandTreeWell)
        drawDropoutTable(ctx, c, r.dropoutSummary, 402.6f, 519.2f, 414.7f, 73.9f, fs.dropoutTable, bnFont, enFont, style, hideValues = hideDropout)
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
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle
    ) {
        val label = "বিদ্যালয় নং : "
        val dpLabel = PdfGen.dualPaint(ctx, labelPt, true, bnFont, enFont, style.ink)
        val dpVal = PdfGen.dualPaint(ctx, valPt, true, bnFont, enFont, style.ink)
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
        fontSizePt: Float,
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle,
        hideValues: Boolean = false
    ) {
        data class AddressFieldSpec(
            val label: String,
            val value: String,
            val labelX: Float,
            val dotStartX: Float,
            val dotEndX: Float
        )
        // Exact Base PDF label starts & dotted span coordinates (aligned to table columns underneath)
        val specs = listOf(
            AddressFieldSpec("গ্রাম :", if (hideValues) "" else m.village, 29.1f, 45.5f, 162.5f),
            AddressFieldSpec("ডাকঘর :", if (hideValues) "" else m.postOffice, 207.7f, 233.0f, 324.9f),
            AddressFieldSpec("ইউনিয়ন/ পৌরসভা :", if (hideValues) "" else m.unionOrPourashava, 343.7f, 402.5f, 494.4f),
            AddressFieldSpec("ওয়ার্ড নং :", if (hideValues) "" else bn(m.wardNo), 508.2f, 540.0f, 586.0f),
            AddressFieldSpec("উপজেলা :", if (hideValues) "" else m.upazila, 599.1f, 631.6f, 677.6f),
            AddressFieldSpec("জেলা :", if (hideValues) "" else m.district, 702.6f, 723.2f, 771.6f),
            AddressFieldSpec("বিদ্যালয়ের ই-মেইল :", if (hideValues) "" else m.email, 777.5f, 834.4f, x + w)
        )
        val dpBold = PdfGen.dualPaint(ctx, fontSizePt, true, bnFont, enFont, style.ink)
        val baseline = y + h * 0.66f
        val dotY = baseline + 2.2f
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.ink
            setStyle(Paint.Style.STROKE)
            strokeWidth = 0.35f
            pathEffect = DashPathEffect(floatArrayOf(0.9f, 1.1f), 0f)
        }
        specs.forEachIndexed { idx, spec ->
            val labelW = PdfGen.measureMixedText(spec.label, dpBold)
            val safeLabelX = spec.labelX.coerceAtLeast(x)
            PdfGen.drawMixedText(c, spec.label, safeLabelX, baseline, dpBold, Paint.Align.LEFT)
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
                val valPaint = PdfGen.dualPaint(ctx, fontSizePt, !isEmail, bnFont, enFont, style.ink)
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
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle,
        hideSchoolProfile: Boolean = false,
        hideOfficers: Boolean = false
    ) {
        // Cols 0..5 span 18.0..817.3 (799.3), Col 6 spans 834.5..990.1 (155.6)
        val widths = floatArrayOf(119.1f, 118.9f, 146.5f, 137.5f, 137.4f, 139.9f)
        val slotH = h / 3f
        var curX = x

        fun drawThreeLineBox(
            boxX: Float,
            colW: Float,
            rows: List<Pair<String, String>>,
            labelColFrac: Float,
            centerRightValue: Boolean = false
        ) {
            c.drawRect(boxX, y, boxX + colW, y + h, style.borderPaint)
            rows.forEachIndexed { idx, (label, value) ->
                drawLabelValueSlot(
                    ctx, c, label, value,
                    boxX, y + idx * slotH, colW, slotH,
                    labelColFrac = labelColFrac,
                    centerRightValue = centerRightValue,
                    size = cfg.bodyPt, bnFont = bnFont, enFont = enFont, style = style
                )
            }
        }

        drawThreeLineBox(
            curX, widths[0],
            listOf(
                "ক্লাস্টার:" to if (hideOfficers) "" else m.cluster,
                "UAPEO:" to if (hideOfficers) "" else m.uapeoName,
                "মোবাইল:" to if (hideOfficers) "" else bn(m.uapeoMobile)
            ),
            labelColFrac = 0.25f
        )
        curX += widths[0]
        drawThreeLineBox(
            curX, widths[1],
            listOf(
                "স্থাপিত :" to if (hideSchoolProfile) "" else bn(m.establishedYear),
                "নির্মাণ সন :" to if (hideSchoolProfile) "" else bn(m.constructionYears),
                "পুনঃনির্মাণ সন :" to if (hideSchoolProfile) "" else bn(m.reconstructionYears)
            ),
            labelColFrac = 0.42f
        )
        curX += widths[1]
        drawThreeLineBox(
            curX, widths[2],
            listOf(
                "EMIS কোড:" to if (hideSchoolProfile) "" else bn(m.emisCode),
                "বিদ্যালয়ের কোড:" to if (hideSchoolProfile) "" else bn(m.schoolCode),
                "বিদ্যালয়ের গ্রেড:" to if (hideSchoolProfile) "" else m.schoolGrade
            ),
            labelColFrac = 0.34f
        )
        curX += widths[2]
        drawThreeLineBox(
            curX, widths[3],
            listOf(
                "SMC অনুমোদনের তারিখ:" to if (hideOfficers) "" else bn(m.smcApprovalDate),
                "SMC শেষ সভার তারিখ:" to if (hideOfficers) "" else bn(m.smcLastMeetingDate),
                "স্টাফ শেষ সভার তারিখ:" to if (hideOfficers) "" else bn(m.staffLastMeetingDate)
            ),
            labelColFrac = 0.51f
        )
        curX += widths[3]
        drawThreeLineBox(
            curX, widths[4],
            listOf(
                "স্লিপ হিসাব নম্বর :" to if (hideSchoolProfile) "" else bn(m.slipAccountNo),
                "বিদ্যালয়ের হিসাব নম্বর :" to if (hideSchoolProfile) "" else bn(m.schoolAccountNo),
                "প্রধান শিক্ষকের হিসাব নম্বর:" to if (hideSchoolProfile) "" else bn(m.headTeacherAccountNo)
            ),
            labelColFrac = 0.50f
        )
        curX += widths[4]

        // Col 5 (বৃত্তি পরীক্ষা ফলাফল mini 4x4 table — ONLY column with inner gridlines)
        val sc = m.scholarship
        val srHeights = floatArrayOf(11.3f, 11.3f, 11.3f, h - 33.9f)
        val c1 = 46.0f
        val c2 = 22.9f
        val c3 = 48.1f
        val c4 = widths[5] - c1 - c2 - c3
        cell(ctx, c, "বৃত্তি পরীক্ষা", curX, y, c1 + c2, srHeights[0], cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
        cell(ctx, c, "ফলাফল", curX + c1 + c2, y, c3 + c4, srHeights[0], cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)

        val scRows = listOf(
            listOf("ডি আর ভুক্ত", if (hideOfficers) "" else bn(sc.drCount), "ট্যালেন্ট", if (hideOfficers) "" else bn(sc.talentCount)),
            listOf("অংশগ্রহণ", if (hideOfficers) "" else bn(sc.appearedCount), "সাধারণ", if (hideOfficers) "" else bn(sc.generalCount)),
            listOf("পাশ", if (hideOfficers) "" else bn(sc.passedCount), "সম্পূরক", if (hideOfficers) "" else bn(sc.supplementaryCount))
        )
        val scBodyPt = (cfg.bodyPt - 0.1f).coerceAtLeast(4.5f)
        var scY = y + srHeights[0]
        scRows.forEachIndexed { idx, row ->
            val rh = srHeights[idx + 1]
            cell(ctx, c, row[0], curX, scY, c1, rh, scBodyPt, align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont, padX = 1.2f, style = style)
            cell(ctx, c, row[1], curX + c1, scY, c2, rh, scBodyPt, align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)
            cell(ctx, c, row[2], curX + c1 + c2, scY, c3, rh, scBodyPt, align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont, padX = 1.2f, style = style)
            cell(ctx, c, row[3], curX + c1 + c2 + c3, scY, c4, rh, scBodyPt, align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)
            scY += rh
        }
        c.drawRect(x, y, x + leftW, y + h, style.thickBorderPaint)

        // Right box (Col 6): শেষ পরিদর্শন / পরিদর্শক / পদবী aligned cleanly with sidebar columns
        drawThreeLineBox(
            rightBoxX, rightBoxW,
            listOf(
                "শেষ পরিদর্শন :" to if (hideOfficers) "" else bn(m.lastInspectionDate),
                "পরিদর্শক :" to if (hideOfficers) "" else m.inspectorName,
                "পদবী :" to if (hideOfficers) "" else m.inspectorDesignation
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
        size: Float,
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle
    ) {
        val padX = 2.5f
        val dpProbe = PdfGen.dualPaint(ctx, size, false, bnFont, enFont, style.ink)
        val splitX = l + w * labelColFrac
        val labelColW = (splitX - l - 1.5f).coerceAtLeast(18f)
        val valColW = (l + w - splitX).coerceAtLeast(18f)
        val labelFitsSingle = PdfGen.measureMixedText(label, dpProbe) <= (labelColW - padX)
        val valueFitsRight = value.isBlank() || PdfGen.measureMixedText(value, dpProbe) <= (valColW - 2f)

        if (value.isBlank()) {
            drawWrappedOrShrunkCell(
                ctx, c, label, l, top, w, h,
                size = size, bold = false, align = Paint.Align.LEFT,
                bnFont = bnFont, enFont = enFont, padX = padX, allowSingleLineWrap = true, style = style
            )
            return
        }

        if (valueFitsRight && (labelFitsSingle || label.contains(" "))) {
            drawWrappedOrShrunkCell(
                ctx, c, label, l, top, labelColW + 1.5f, h,
                size = size, bold = false, align = Paint.Align.LEFT,
                bnFont = bnFont, enFont = enFont, padX = padX, allowSingleLineWrap = true, style = style
            )
            drawWrappedOrShrunkCell(
                ctx, c, value, splitX, top, valColW, h,
                size = size, bold = false,
                align = if (centerRightValue) Paint.Align.CENTER else Paint.Align.LEFT,
                bnFont = bnFont, enFont = enFont, padX = 1.5f, allowSingleLineWrap = false, style = style
            )
            return
        }

        val combined = "$label $value"
        drawWrappedOrShrunkCell(
            ctx, c, combined, l, top, w, h,
            size = size, bold = false, align = Paint.Align.LEFT,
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
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle,
        hideValues: Boolean = false,
        hideCasualLeave: Boolean = false
    ) {
        val r = resolved.report
        val m = r.meta

        val topH = 11.5f
        val barWidths = floatArrayOf(270f, 155f, 92f, 146f, w - 663f)
        val barTexts = if (hideValues) {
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
                "অনুমোদিত শিক্ষক পদসংখ্যা: ${pad2Bn(m.sanctionedTeacherPosts)}",
                "কর্মরত: ${pad2Bn(r.teachers.size)}",
                "শূন্যপদ (প্রধান শিক্ষক) : ${pad2Bn(m.vacantHeadTeacher)}",
                "শূন্যপদ (সহকারী শিক্ষক): ${pad2Bn(m.vacantAssistantTeacher)}"
            )
        }
        var bx = x
        val sectionTitlePt = (cfg.headerPt + 0.1f).coerceIn(6.8f, 12.0f)
        val bannerStatPt = (cfg.headerPt - 0.1f).coerceIn(6.5f, 11.5f)
        barTexts.forEachIndexed { idx, txt ->
            val cw = barWidths[idx]
            val align = when (idx) {
                0 -> Paint.Align.CENTER
                barTexts.lastIndex -> Paint.Align.RIGHT
                else -> Paint.Align.CENTER
            }
            drawCellTextOnly(
                ctx, c, txt, bx, y, cw, topH,
                size = if (idx == 0) sectionTitlePt else bannerStatPt,
                bold = true,
                align = align,
                bnFont = bnFont, enFont = enFont, style = style
            )
            bx += cw
        }

        // Column headers (149.5..183.5, hh = 34.0)
        val hy = y + topH
        val hh = 34.0f
        val colW = floatArrayOf(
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
                    cell(ctx, c, "নৈমিত্তিক ছুটি", cx, hy, combinedW, subHTop, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)
                    cell(ctx, c, "চলতি মাস", cx, hy + subHTop, colW[6], subHBot, subHeaderPt, bold = false, bnFont = bnFont, enFont = enFont, padX = 0.8f, allowSingleLineWrap = true, style = style)
                    cell(ctx, c, "এ পর্যন্ত", cx + colW[6], hy + subHTop, colW[7], subHBot, subHeaderPt, bold = false, bnFont = bnFont, enFont = enFont, padX = 0.8f, allowSingleLineWrap = true, style = style)
                }
                7 -> Unit
                else -> {
                    val label = singleHeaders.first { it.first == i }.second
                    cell(ctx, c, label, cx, hy, cw, hh, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, preventWrap = (i == 14), style = style)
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
            val values = if (t != null && !hideValues) {
                listOf(
                    pad2Bn(slotIdx + 1),
                    bn(t.nameAndMobile),
                    t.designation,
                    bn(t.bankAccount),
                    t.qualificationAndTraining,
                    bn(t.birthDate),
                    if (hideCasualLeave) "" else pad2Bn(summary.casualLeaveCurrentMonth),
                    if (hideCasualLeave) "" else pad2Bn(summary.casualLeaveYtd),
                    bn(t.firstJoiningDate),
                    bn(t.govtJoiningDate),
                    bn(t.currentSchoolJoiningDate),
                    bn(t.currentPostJoiningDate),
                    bn(t.basicPay),
                    t.subjectTraining,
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
                    bold = false,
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
        items: List<MonthlyReturnSchoolItem>,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        cfg: ReturnTableFontConfig,
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle,
        hideValues: Boolean = false
    ) {
        val titleH = 11.4f
        val headH = 34.0f
        val sectionTitlePt = cfg.headerPt.coerceIn(6.5f, 12.0f)
        cell(ctx, c, "বিদ্যালয়ের তথ্যাবলী", x, y, w, titleH, sectionTitlePt, bold = true, bnFont = bnFont, enFont = enFont, style = style)

        val hy = y + titleH
        val c1 = 82.1f
        val c2 = w - c1
        cell(ctx, c, "বিবরণ", x, hy, c1, headH, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, padX = 1.5f, style = style)
        cell(ctx, c, "সাল/ সংখ্যা/ সচল/ অচল/\nআছে/ নাই/ অন্যান্য", x + c1, hy, c2, headH, (cfg.headerPt - 0.1f).coerceAtLeast(4.8f), bold = false, bnFont = bnFont, enFont = enFont, padX = 1.2f, style = style)

        val rowsY = hy + headH
        val rowsH = (y + h) - rowsY
        if (items.isEmpty()) {
            c.drawRect(x, y, x + w, y + h, style.thickBorderPaint)
            return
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
            val valText = if (hideValues) "" else bn(item.value)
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
            val allowWrap = isTallFlags[idx] || rh >= 11.2f
            val valPt = if (isCub) (cfg.bodyPt - 1.1f).coerceAtLeast(5.2f) else cfg.bodyPt
            cell(
                ctx, c, labelText, x, curY, c1, rh,
                size = cfg.bodyPt, bold = false, align = Paint.Align.CENTER,
                bnFont = bnFont, enFont = enFont, padX = 1.5f, allowSingleLineWrap = allowWrap, style = style
            )
            cell(
                ctx, c, if (hideValues) "" else bn(item.value), x + c1, curY, c2, rh,
                size = valPt, bold = false, align = Paint.Align.CENTER,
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
        style: ReturnDrawStyle,
        hideCounts: Boolean = false,
        hideAttendance: Boolean = false
    ) {
        val titleH = 11.3f
        val sectionTitlePt = cfg.headerPt.coerceIn(6.5f, 12.0f)
        cell(ctx, c, "ছাত্র-ছাত্রীর তথ্য", x, y, w, titleH, sectionTitlePt, bold = true, bnFont = bnFont, enFont = enFont, style = style)

        val hy = y + titleH
        val hh = 34.0f
        // 14 columns matching base PDF exactly (single মোট হিন্দু column at index 4)
        val colW = floatArrayOf(
            27.7f, // শ্রেণি
            22.9f, 22.9f, 22.9f, // মোট ছাত্র-ছাত্রী (68.7)
            22.9f, // মোট হিন্দু (single col)
            25.2f, 25.2f, 45.6f, // বিশেষ চাহিদা সম্পন্ন (96.0)
            22.9f, 22.9f, 22.9f, // গড় উপস্থিতি (68.7)
            22.9f, 22.9f, w - 329.9f // গড় উপস্থিতির হার (73.1 -> total 357.2)
        )

        val t1H = 11.4f
        val t2H = 11.3f
        val t3H = hh - t1H - t2H
        val hSub = (cfg.headerPt - 0.1f).coerceAtLeast(4.5f)

        cell(ctx, c, "শ্রেণি", x, hy, colW[0], hh, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)

        val group1X = x + colW[0]
        val wTotalStudents = colW[1] + colW[2] + colW[3]
        val wHindu = colW[4]
        val wSpecial = colW[5] + colW[6] + colW[7]
        cell(ctx, c, "ছাত্র-ছাত্রীর সংখ্যা", group1X, hy, wTotalStudents + wHindu + wSpecial, t1H, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
        cell(ctx, c, "মোট ছাত্র-ছাত্রী", group1X, hy + t1H, wTotalStudents, t2H, hSub, bold = false, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)
        // Single "মোট\nহিন্দু" header spanning t2H + t3H down to the data rows
        cell(ctx, c, "মোট\nহিন্দু", group1X + wTotalStudents, hy + t1H, wHindu, t2H + t3H, hSub, bold = false, bnFont = bnFont, enFont = enFont, padX = 0.8f, allowSingleLineWrap = true, style = style)
        cell(ctx, c, "বিশেষ চাহিদা সম্পন্ন", group1X + wTotalStudents + wHindu, hy + t1H, wSpecial, t2H, hSub, bold = false, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)

        val group2X = group1X + wTotalStudents + wHindu + wSpecial
        val wAvg = colW[8] + colW[9] + colW[10]
        cell(ctx, c, "গড় উপস্থিতি", group2X, hy, wAvg, t1H + t2H, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, padX = 1.0f, allowSingleLineWrap = true, style = style)

        val group3X = group2X + wAvg
        val wRate = colW[11] + colW[12] + colW[13]
        cell(ctx, c, "গড় উপস্থিতির হার", group3X, hy, wRate, t1H + t2H, hSub, bold = false, bnFont = bnFont, enFont = enFont, padX = 1.0f, allowSingleLineWrap = true, style = style)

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
            cell(ctx, c, lbl, colOffsets[cIdx], hy + t1H + t2H, colW[cIdx], t3H, hSub, bold = false, bnFont = bnFont, enFont = enFont, padX = 0.8f, style = style)
        }

        val bodyY = hy + hh
        val bodyH = (y + h) - bodyY
        val rowCount = resolved.studentStats.size + 1
        val rowH = bodyH / rowCount.toFloat()

        fun pctText(pct: Int?): String = if (pct == null) "-" else "${bn(pct.toString())}%"

        resolved.studentStats.forEachIndexed { idx, st ->
            val ry = bodyY + idx * rowH
            val row = st.row
            val cells = listOf(
                row.classLabel,
                if (hideCounts) "" else formatIntReturnBn(row.boys, dashIfZero = true),
                if (hideCounts) "" else formatIntReturnBn(row.girls, dashIfZero = true),
                if (hideCounts) "" else formatIntReturnBn(st.totalStudents, dashIfZero = true),
                if (hideCounts) "" else formatIntReturnBn(row.hinduBoys + row.hinduGirls, dashIfZero = true),
                if (hideCounts) "" else formatIntReturnBn(row.specialBoys, dashIfZero = true),
                if (hideCounts) "" else formatIntReturnBn(row.specialGirls, dashIfZero = true),
                if (hideCounts) "" else formatIntReturnBn(st.specialTotal, dashIfZero = true),
                if (hideAttendance) "" else formatIntReturnBn(st.avgBoys, dashIfZero = true),
                if (hideAttendance) "" else formatIntReturnBn(st.avgGirls, dashIfZero = true),
                if (hideAttendance) "" else formatIntReturnBn(st.avgTotal, dashIfZero = true),
                if (hideAttendance) "" else pctText(st.rateBoysPct),
                if (hideAttendance) "" else pctText(st.rateGirlsPct),
                if (hideAttendance) "" else pctText(st.rateTotalPct)
            )
            cells.forEachIndexed { cIdx, txt ->
                cell(ctx, c, txt, colOffsets[cIdx], ry, colW[cIdx], rowH, cfg.bodyPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
            }
        }

        val g = resolved.studentGrandTotal
        val gy = bodyY + resolved.studentStats.size * rowH
        val totalCells = listOf(
            "মোট",
            if (hideCounts) "" else formatIntReturnBn(g.boys, dashIfZero = true),
            if (hideCounts) "" else formatIntReturnBn(g.girls, dashIfZero = true),
            if (hideCounts) "" else formatIntReturnBn(g.total, dashIfZero = true),
            if (hideCounts) "" else formatIntReturnBn(g.hinduBoys + g.hinduGirls, dashIfZero = true),
            if (hideCounts) "" else formatIntReturnBn(g.specialBoys, dashIfZero = true),
            if (hideCounts) "" else formatIntReturnBn(g.specialGirls, dashIfZero = true),
            if (hideCounts) "" else formatIntReturnBn(g.specialTotal, dashIfZero = true),
            if (hideAttendance) "" else formatIntReturnBn(g.avgBoys, dashIfZero = true),
            if (hideAttendance) "" else formatIntReturnBn(g.avgGirls, dashIfZero = true),
            if (hideAttendance) "" else formatIntReturnBn(g.avgTotal, dashIfZero = true),
            if (hideAttendance) "" else pctText(g.rateBoysPct),
            if (hideAttendance) "" else pctText(g.rateGirlsPct),
            if (hideAttendance) "" else pctText(g.rateTotalPct)
        )
        totalCells.forEachIndexed { cIdx, txt ->
            cell(ctx, c, txt, colOffsets[cIdx], gy, colW[cIdx], rowH, cfg.bodyPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
        }
        c.drawRect(x, y, x + w, y + h, style.thickBorderPaint)
    }

    private fun drawSurveyTable(
        ctx: Context?,
        c: Canvas,
        surveyRows: List<MonthlyReturnSurveyRow>,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        cfg: ReturnTableFontConfig,
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle,
        hideValues: Boolean = false
    ) {
        val titleH = 11.3f
        val sectionTitlePt = cfg.headerPt.coerceIn(6.5f, 12.0f)
        cell(ctx, c, "জরিপ তথ্য", x, y, w, titleH, sectionTitlePt, bold = true, bnFont = bnFont, enFont = enFont, style = style)

        val hy = y + titleH
        val hh = 34.0f
        val ageW = 27.4f
        val groupWidths = floatArrayOf(68.7f, 68.8f, 68.7f, 68.7f, 68.8f, w - ageW - 343.7f)
        val subColWidths = arrayOf(
            floatArrayOf(22.9f, 22.9f, 22.9f),
            floatArrayOf(22.9f, 22.9f, 23.0f),
            floatArrayOf(22.9f, 22.9f, 22.9f),
            floatArrayOf(22.9f, 22.9f, 22.9f),
            floatArrayOf(22.9f, 22.9f, 23.0f),
            floatArrayOf(25.1f, 23.0f, groupWidths[5] - 48.1f)
        )
        val allSubW = subColWidths.flatMap { it.toList() }
        val hSub = (cfg.headerPt - 0.1f).coerceAtLeast(4.5f)

        cell(ctx, c, "বয়স", x, hy, ageW, hh, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, padX = 0.8f, style = style)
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
            cell(ctx, c, gTitle, gx, hy, gw, topH, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)
            var sx = gx
            subs.forEachIndexed { sIdx, sLabel ->
                val sw = subColWidths[gIdx][sIdx]
                cell(ctx, c, sLabel, sx, hy + topH, sw, botH, hSub, bold = false, bnFont = bnFont, enFont = enFont, padX = 0.8f, style = style)
                sx += sw
            }
            gx += gw
        }

        val bodyY = hy + hh
        val rowCount = surveyRows.size + 1
        val rowH = ((y + h) - bodyY) / rowCount.toFloat()

        surveyRows.forEachIndexed { idx, sv ->
            val ry = bodyY + idx * rowH
            val vals = listOf(
                sv.ageLabel,
                formatIntReturnBn(sv.surveyedBoys, true),
                formatIntReturnBn(sv.surveyedGirls, true),
                formatIntReturnBn(sv.surveyedBoys + sv.surveyedGirls, true),
                formatIntReturnBn(sv.admittedOwnBoys, true),
                formatIntReturnBn(sv.admittedOwnGirls, true),
                formatIntReturnBn(sv.admittedOwnBoys + sv.admittedOwnGirls, true),
                formatIntReturnBn(sv.admittedOtherBoys, true),
                formatIntReturnBn(sv.admittedOtherGirls, true),
                formatIntReturnBn(sv.admittedOtherBoys + sv.admittedOtherGirls, true),
                formatIntReturnBn(sv.unadmittedBoys, true),
                formatIntReturnBn(sv.unadmittedGirls, true),
                formatIntReturnBn(sv.unadmittedBoys + sv.unadmittedGirls, true),
                formatIntReturnBn(sv.dropoutBoys, true),
                formatIntReturnBn(sv.dropoutGirls, true),
                formatIntReturnBn(sv.dropoutBoys + sv.dropoutGirls, true),
                formatIntReturnBn(sv.outsideIncomingBoys, true),
                formatIntReturnBn(sv.outsideIncomingGirls, true),
                formatIntReturnBn(sv.outsideIncomingBoys + sv.outsideIncomingGirls, true)
            )
            var cx = x
            vals.forEachIndexed { cIdx, txt ->
                val cw = if (cIdx == 0) ageW else allSubW[cIdx - 1]
                val disp = if (cIdx == 0 || !hideValues) txt else ""
                cell(ctx, c, disp, cx, ry, cw, rowH, cfg.bodyPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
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

        val totVals = listOf(
            "মোট",
            formatIntReturnBn(sb, true), formatIntReturnBn(sg, true), formatIntReturnBn(sb + sg, true),
            formatIntReturnBn(aob, true), formatIntReturnBn(aog, true), formatIntReturnBn(aob + aog, true),
            formatIntReturnBn(aotb, true), formatIntReturnBn(aotg, true), formatIntReturnBn(aotb + aotg, true),
            formatIntReturnBn(ub, true), formatIntReturnBn(ug, true), formatIntReturnBn(ub + ug, true),
            formatIntReturnBn(db, true), formatIntReturnBn(dg, true), formatIntReturnBn(db + dg, true),
            formatIntReturnBn(oib, true), formatIntReturnBn(oig, true), formatIntReturnBn(oib + oig, true)
        )
        var tx = x
        totVals.forEachIndexed { cIdx, txt ->
            val cw = if (cIdx == 0) ageW else allSubW[cIdx - 1]
            val disp = if (cIdx == 0 || !hideValues) txt else ""
            cell(ctx, c, disp, tx, ty, cw, rowH, cfg.bodyPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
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
        style: ReturnDrawStyle,
        hideValues: Boolean = false
    ) {
        val (titleH, rowHeights) = bottomLeftRowHeights(h)
        val titlePt = cfg.headerPt.coerceIn(6.5f, 12.0f)
        cell(ctx, c, "জমি সংক্রান্ত তথ্য", x, y, w, titleH, titlePt, bold = true, bnFont = bnFont, enFont = enFont, style = style)
        val rows = listOf(
            "জমির পরিমাণ" to if (hideValues) "" else bn(m.landAmount),
            "দলিল নং" to if (hideValues) "" else bn(m.deedNo),
            "খতিয়ান নং" to if (hideValues) "" else bn(m.khatianNo),
            "দাগ নং" to if (hideValues) "" else bn(m.dagNo),
            "নামজারী হয়েছে কিনা" to if (hideValues) "" else m.mutationDone
        )
        val c1 = 73.4f
        val c2 = w - c1
        var ry = y + titleH
        rows.forEachIndexed { idx, (k, v) ->
            val rh = rowHeights[idx]
            cell(ctx, c, k, x, ry, c1, rh, cfg.bodyPt, bold = false, align = Paint.Align.LEFT, bnFont = bnFont, enFont = enFont, padX = 2.5f, style = style)
            cell(ctx, c, v, x + c1, ry, c2, rh, cfg.bodyPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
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
        style: ReturnDrawStyle,
        hideValues: Boolean = false
    ) {
        val (titleH, rowHeights) = bottomLeftRowHeights(h)
        val titlePt = cfg.headerPt.coerceIn(6.5f, 12.0f)
        cell(ctx, c, "বৃক্ষ সংক্রান্ত তথ্য", x, y, w, titleH, titlePt, bold = true, bnFont = bnFont, enFont = enFont, style = style)
        val c1 = 70.8f
        val c2 = w - c1
        var ry = y + titleH
        cell(ctx, c, "ধরণ", x, ry, c1, rowHeights[0], cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
        cell(ctx, c, "মোট", x + c1, ry, c2, rowHeights[0], cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
        ry += rowHeights[0]
        val rows = listOf(
            "ফলজ" to if (hideValues) "" else pad2Bn(m.treesFruit),
            "বনজ" to if (hideValues) "" else pad2Bn(m.treesTimber),
            "ঔষধি" to if (hideValues) "" else pad2Bn(m.treesMedicinal),
            "সৌন্দর্য বর্ধক" to if (hideValues) "" else pad2Bn(m.treesOrnamental)
        )
        rows.forEachIndexed { idx, (k, v) ->
            val rh = rowHeights[idx + 1]
            cell(ctx, c, k, x, ry, c1, rh, cfg.bodyPt, bold = false, align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont, style = style)
            cell(ctx, c, v, x + c1, ry, c2, rh, cfg.bodyPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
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
        style: ReturnDrawStyle,
        hideValues: Boolean = false
    ) {
        val (titleH, rowHeights) = bottomLeftRowHeights(h)
        val titlePt = cfg.headerPt.coerceIn(6.5f, 12.0f)
        cell(ctx, c, "নলকূপ", x, y, w, titleH, titlePt, bold = true, bnFont = bnFont, enFont = enFont, style = style)
        val c1 = 45.8f
        val c2 = w - c1
        var ry = y + titleH
        cell(ctx, c, "ধরণ", x, ry, c1, rowHeights[0], cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
        cell(ctx, c, "সংখ্যা", x + c1, ry, c2, rowHeights[0], cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
        ry += rowHeights[0]
        val rows = listOf(
            "সচল" to if (hideValues) "" else formatIntReturnBn(m.tubewellWorking, true),
            "অচল" to if (hideValues) "" else formatIntReturnBn(m.tubewellBroken, true),
            "নিরাপদ (গভীর)" to if (hideValues) "" else formatIntReturnBn(m.tubewellDeepSafe, true),
            "সাবমার্সিবল" to if (hideValues) "" else formatIntReturnBn(m.tubewellSubmersible, true)
        )
        rows.forEachIndexed { idx, (k, v) ->
            val rh = rowHeights[idx + 1]
            cell(ctx, c, k, x, ry, c1, rh, cfg.bodyPt, bold = false, align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont, style = style)
            cell(ctx, c, v, x + c1, ry, c2, rh, cfg.bodyPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
            ry += rh
        }
        c.drawRect(x, y, x + w, y + h, style.thickBorderPaint)
    }

    private fun drawDropoutTable(
        ctx: Context?,
        c: Canvas,
        d: MonthlyReturnDropoutSummary,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        cfg: ReturnTableFontConfig,
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle,
        hideValues: Boolean = false
    ) {
        val titleH = 11.3f
        val titlePt = cfg.headerPt.coerceIn(6.5f, 12.0f)
        cell(ctx, c, "ঝরে পড়ার তথ্য", x, y, w, titleH, titlePt, bold = true, bnFont = bnFont, enFont = enFont, style = style)

        val head1H = 35.4f
        val head2H = 13.6f
        val dataH = h - titleH - head1H - head2H
        val groupWidths = floatArrayOf(68.7f, 68.8f, 68.7f, 68.7f, 68.8f, w - 343.7f)
        val subColWidths = arrayOf(
            floatArrayOf(22.9f, 22.9f, 22.9f),
            floatArrayOf(22.9f, 22.9f, 23.0f),
            floatArrayOf(22.9f, 22.9f, 22.9f),
            floatArrayOf(22.9f, 22.9f, 22.9f),
            floatArrayOf(22.9f, 22.9f, 23.0f),
            floatArrayOf(25.1f, 23.0f, groupWidths[5] - 48.1f)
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
            cell(ctx, c, t, gx, y + titleH, gw, head1H, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, padX = 1.2f, style = style)
            var sx = gx
            listOf("ছাত্র", "ছাত্রী", "মোট").forEachIndexed { sIdx, sLbl ->
                val sw = subColWidths[gIdx][sIdx]
                cell(ctx, c, sLbl, sx, y + titleH + head1H, sw, head2H, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, padX = 0.8f, style = style)
                sx += sw
            }
            gx += gw
        }

        val dy = y + titleH + head1H + head2H
        val vals = if (hideValues) {
            List(allSubW.size) { "" }
        } else {
            listOf(
                formatIntReturnBn(d.enrolled5YearsAgoBoys, true),
                formatIntReturnBn(d.enrolled5YearsAgoGirls, true),
                formatIntReturnBn(d.enrolled5YearsAgoBoys + d.enrolled5YearsAgoGirls, true),
                formatIntReturnBn(d.lastYearFinalExamBoys, true),
                formatIntReturnBn(d.lastYearFinalExamGirls, true),
                formatIntReturnBn(d.lastYearFinalExamBoys + d.lastYearFinalExamGirls, true),
                formatIntReturnBn(d.repeaterBoys, true),
                formatIntReturnBn(d.repeaterGirls, true),
                formatIntReturnBn(d.repeaterBoys + d.repeaterGirls, true),
                formatIntReturnBn(d.transferredOut5YearsBoys, true),
                formatIntReturnBn(d.transferredOut5YearsGirls, true),
                formatIntReturnBn(d.transferredOut5YearsBoys + d.transferredOut5YearsGirls, true),
                formatIntReturnBn(d.dropoutCountBoys, true),
                formatIntReturnBn(d.dropoutCountGirls, true),
                formatIntReturnBn(d.dropoutCountBoys + d.dropoutCountGirls, true),
                d.dropoutRateBoys.ifBlank { "-" }.let { bn(it) },
                d.dropoutRateGirls.ifBlank { "-" }.let { bn(it) },
                d.dropoutRateTotal.ifBlank { "-" }.let { bn(it) }
            )
        }
        var cx = x
        vals.forEachIndexed { idx, v ->
            val sw = allSubW[idx]
            cell(ctx, c, v, cx, dy, sw, dataH, cfg.bodyPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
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

        val hideAttendance = m.isPdfGroupHidden("TEACHER_ATTENDANCE_11_10")
        val hideTeachers = m.isPdfGroupHidden("TEACHERS_INFO")
        val hideReading = m.isPdfGroupHidden("READING_FLUENCY")
        val hideLastExam = m.isPdfGroupHidden("LAST_FINAL_EXAM")
        val hideBaseline = m.isPdfGroupHidden("BASELINE_SURVEY")
        val hideAttestation = m.isPdfGroupHidden("MISC_SETTINGS")

        // Left block: Teacher Attendance (x = 18.0..695.9, width = 677.9, table ends exact y = 513.0) — no outer margin frame
        drawTeacherAttendanceMatrix(
            ctx, c, resolved, 18.0f, 20.0f, 677.9f, 493.0f, fs.attendanceTable, bnFont, enFont, style,
            hideAttendanceValues = hideAttendance,
            hideTeacherNames = hideTeachers
        )

        // Bottom 3 Signatures under Left Table (y = 515.0..590.6)
        drawPage2Signatures(ctx, c, 18.0f, 515.0f, 677.9f, 75.6f, fs.footerAndAttestationPt, bnFont, enFont, style)

        // Right block (x = 707.4..990.2, width = 282.8, 11.5pt gutter)
        val rx = 707.4f
        val rw = 282.8f
        drawReadingFluencyTable(ctx, c, r.readingRows, rx, 38.5f, rw, 124.4f, fs.readingTable, bnFont, enFont, style, hideValues = hideReading)
        drawLastExamResultTable(ctx, c, r.lastExamRows, rx, 176.7f, rw, 165.8f, fs.lastExamTable, bnFont, enFont, style, hideValues = hideLastExam)
        drawBaselineSurveyTable(ctx, c, r.baselineRows, rx, 356.4f, rw, 156.6f, fs.baselineTable, bnFont, enFont, style, hideValues = hideBaseline)
        drawPage2Attestation(ctx, c, r.attestationText, rx, 515.0f, rw, 75.6f, fs.footerAndAttestationPt, bnFont, enFont, style, hideBody = hideAttestation)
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
        style: ReturnDrawStyle,
        hideAttendanceValues: Boolean = false,
        hideTeacherNames: Boolean = false
    ) {
        // Title above table (20.0..38.5, ~8.4pt bold matching reference 8.38pt)
        val titleH = 18.5f
        val titlePt = (cfg.headerPt + 0.6f).coerceIn(6.8f, 10.5f)
        drawCellTextOnly(ctx, c, resolved.cycleTitleBn, x, y, w, titleH, titlePt, bold = true, bnFont = bnFont, enFont = enFont, style = style)

        val ty = y + titleH
        val headerH = 41.5f
        val r1H = 13.8f
        val r2H = headerH - r1H

        // Leftmost 1 column: তারিখ (vertical rotated -90°)
        val dateColW = 23.3f
        val slots = resolved.displayTeacherSlots.coerceAtLeast(1)
        val teacherBlockW = (w - dateColW) / slots.toFloat()
        val inW = (teacherBlockW * 0.202f).coerceIn(13f, 20f)
        val outW = inW
        val sigW = (teacherBlockW - inW - outW).coerceAtLeast(24f)

        val rotHeaderPt = (cfg.headerPt + 0.2f).coerceIn(5.5f, 11.5f)
        drawVerticalHeaderCell(ctx, c, "তারিখ", x, ty, dateColW, headerH, rotHeaderPt, bnFont, enFont, style)

        // Each teacher block: [আগমন (-90°)] [প্রস্থান (-90°)] [পদবী / নাম (signature column)]
        var tx = x + dateColW
        for (slotIdx in 0 until slots) {
            val t = resolved.teacherSummaries.getOrNull(slotIdx)?.teacher
            val topTitle = if (t != null && !hideTeacherNames) {
                "${bn((slotIdx + 1).toString())}. ${t.shortDesignationForHeader()}"
            } else {
                val emptyRole = if (slotIdx == 0) "প্রধান শিক্ষক" else "সহকারী শিক্ষক"
                "${bn((slotIdx + 1).toString())}. $emptyRole"
            }
            val tName = if (hideTeacherNames) "" else t?.splitLinesNameAndMobile()?.first.orEmpty()

            drawVerticalHeaderCell(ctx, c, "আগমন", tx, ty, inW, headerH, rotHeaderPt, bnFont, enFont, style)
            drawVerticalHeaderCell(ctx, c, "প্রস্থান", tx + inW, ty, outW, headerH, rotHeaderPt, bnFont, enFont, style)
            cell(ctx, c, topTitle, tx + inW + outW, ty, sigW, r1H, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
            cell(ctx, c, tName, tx + inW + outW, ty + r1H, sigW, r2H, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, allowSingleLineWrap = true, style = style)
            tx += teacherBlockW
        }

        // Date rows (11th of month to 10th of next month) — pure white cells matching reference
        val cycleDays = resolved.attendanceCycleDays
        val rowsY = ty + headerH
        val rowsH = (y + h) - rowsY
        val rowH = rowsH / max(1, cycleDays.size).toFloat()

        cycleDays.forEachIndexed { dIdx, day ->
            val ry = rowsY + dIdx * rowH
            cell(ctx, c, day.dayLabelBn, x, ry, dateColW, rowH, cfg.bodyPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)

            var tCellX = x + dateColW
            for (slotIdx in 0 until slots) {
                val t = resolved.teacherSummaries.getOrNull(slotIdx)?.teacher
                val cellData = if (t != null) resolved.teacherGrid[t.id]?.get(day.dateIso) else null
                val inTxt = if (!hideAttendanceValues && cellData != null) bn(cellData.inTime) else ""
                val outTxt = if (!hideAttendanceValues && cellData != null) bn(cellData.outTime) else ""
                cell(ctx, c, inTxt, tCellX, ry, inW, rowH, cfg.bodyPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
                cell(ctx, c, outTxt, tCellX + inW, ry, outW, rowH, cfg.bodyPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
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
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle
    ) {
        c.drawRect(l, top, l + w, top + h, style.borderPaint)
        if (text.isBlank()) return
        val dp = PdfGen.dualPaint(ctx, size, false, bnFont, enFont, style.ink)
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
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        basePt: Float,
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle
    ) {
        val sigPt = basePt.coerceIn(5.5f, 13.5f)
        val topPt = (sigPt + 0.1f).coerceIn(5.5f, 13.5f)
        // Exact Base horizontal centers across 18..695.9: [0..176], [260..476], [486..656]
        val c1X = x
        val c1W = 176f
        val c2X = x + 260f
        val c2W = 216f
        val c3X = x + 486f
        val c3W = (w - 486f).coerceAtLeast(140f)

        val topY = y + 19f
        drawCellTextOnly(ctx, c, "প্রতিস্বাক্ষরিত", c1X, topY, c1W, 13f, topPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
        drawCellTextOnly(ctx, c, "যাচাইকৃত", c2X, topY, c2W, 13f, topPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)

        val bottomY = y + h - 10f
        drawCellTextOnly(ctx, c, "উপজেলা প্রাথমিক শিক্ষা অফিসার", c1X, bottomY, c1W, 12f, sigPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
        drawCellTextOnly(ctx, c, "উপজেলা সহকারী প্রাথমিক শিক্ষা অফিসার", c2X, bottomY, c2W, 12f, sigPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
        drawCellTextOnly(ctx, c, "এসএমসি সভাপতির স্বাক্ষর ও সীল", c3X, bottomY, c3W, 12f, sigPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
    }

    private fun drawReadingFluencyTable(
        ctx: Context?,
        c: Canvas,
        rows: List<MonthlyReturnReadingRow>,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        cfg: ReturnTableFontConfig,
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle,
        hideValues: Boolean = false
    ) {
        val titleH = 13.8f
        val titlePt = (cfg.headerPt + 0.6f).coerceIn(6.8f, 11.5f)
        cell(ctx, c, "পঠন দক্ষতা সংক্রান্ত তথ্য", x, y, w, titleH, titlePt, bold = true, bnFont = bnFont, enFont = enFont, style = style)

        val hy = y + titleH
        val hh = 41.5f
        val r1H = 27.7f
        val r2H = hh - r1H
        val colW = floatArrayOf(30.4f, 30.4f, 30.4f, 30.4f, 32.7f, 30.4f, 30.4f, w - 215.1f)
        val hSub = cfg.headerPt.coerceAtLeast(4.5f)

        cell(ctx, c, "শ্রেণি", x, hy, colW[0], hh, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
        cell(ctx, c, "শিক্ষার্থী\nসংখ্যা", x + colW[0], hy, colW[1], hh, hSub, bold = false, bnFont = bnFont, enFont = enFont, style = style)

        val groupSpecs = listOf(
            Triple("সাবলীলভাবে পড়তে\nপারে", colW[2], colW[3]),
            Triple("শিক্ষকের সহায়তায়\nপড়তে পারে", colW[4], colW[5]),
            Triple("একেবারেই পড়তে পারে\nনা", colW[6], colW[7])
        )
        var gx = x + colW[0] + colW[1]
        groupSpecs.forEach { (t, wBn, wEn) ->
            cell(ctx, c, t, gx, hy, wBn + wEn, r1H, hSub, bold = false, bnFont = bnFont, enFont = enFont, allowSingleLineWrap = true, style = style)
            cell(ctx, c, "বাংলা", gx, hy + r1H, wBn, r2H, hSub, bold = false, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)
            cell(ctx, c, "ইংরেজি", gx + wBn, hy + r1H, wEn, r2H, hSub, bold = false, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)
            gx += wBn + wEn
        }

        val bodyY = hy + hh
        val rowH = ((y + h) - bodyY) / max(1, rows.size).toFloat()
        rows.forEachIndexed { idx, rr ->
            val ry = bodyY + idx * rowH
            val vals = if (hideValues) {
                listOf(rr.classLabel, "", "", "", "", "", "", "")
            } else {
                listOf(
                    rr.classLabel,
                    pad2Bn(rr.studentCount),
                    pad2Bn(rr.fluentBn),
                    pad2Bn(rr.fluentEn),
                    pad2Bn(rr.assistedBn),
                    pad2Bn(rr.assistedEn),
                    pad2Bn(rr.unableBn),
                    pad2Bn(rr.unableEn)
                )
            }
            var cx = x
            vals.forEachIndexed { cIdx, txt ->
                cell(ctx, c, txt, cx, ry, colW[cIdx], rowH, cfg.bodyPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
                cx += colW[cIdx]
            }
        }
        c.drawRect(x, y, x + w, y + h, style.thickBorderPaint)
    }

    private fun drawLastExamResultTable(
        ctx: Context?,
        c: Canvas,
        rows: List<MonthlyReturnLastExamRow>,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        cfg: ReturnTableFontConfig,
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle,
        hideValues: Boolean = false
    ) {
        val titleH = 13.8f
        val titlePt = (cfg.headerPt + 0.6f).coerceIn(6.8f, 11.5f)
        cell(ctx, c, "গত চূড়ান্ত মূল্যায়নের ফলাফল", x, y, w, titleH, titlePt, bold = true, bnFont = bnFont, enFont = enFont, style = style)

        val hy = y + titleH
        val hh = 41.5f
        val r1H = 27.7f
        val r2H = hh - r1H
        val colW = floatArrayOf(30.4f, 30.4f, 30.4f, 30.4f, 32.7f, 30.4f, 30.4f, 37.3f, w - 252.4f)
        val hSub = cfg.headerPt.coerceAtLeast(4.5f)

        cell(ctx, c, "শ্রেণি", x, hy, colW[0], hh, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
        val groups = listOf("মোট ভর্তিকৃত", "পরীক্ষায়\nঅংশগ্রহণকারী", "উত্তীর্ণ", "অনুত্তীর্ণ")
        var gx = x + colW[0]
        groups.forEachIndexed { gIdx, g ->
            val w1 = colW[1 + gIdx * 2]
            val w2 = colW[2 + gIdx * 2]
            cell(ctx, c, g, gx, hy, w1 + w2, r1H, hSub, bold = false, bnFont = bnFont, enFont = enFont, allowSingleLineWrap = true, style = style)
            cell(ctx, c, "মোট", gx, hy + r1H, w1, r2H, hSub, bold = false, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)
            cell(ctx, c, "ছাত্রী", gx + w1, hy + r1H, w2, r2H, hSub, bold = false, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)
            gx += w1 + w2
        }

        val bodyY = hy + hh
        val rowCount = rows.size + 1
        val rowH = ((y + h) - bodyY) / rowCount.toFloat()

        rows.forEachIndexed { idx, er ->
            val ry = bodyY + idx * rowH
            val vals = if (hideValues) {
                listOf(er.classLabel) + List(8) { "" }
            } else {
                listOf(
                    er.classLabel,
                    formatIntReturnBn(er.admittedTotal, true),
                    formatIntReturnBn(er.admittedGirls, true),
                    formatIntReturnBn(er.appearedTotal, true),
                    formatIntReturnBn(er.appearedGirls, true),
                    formatIntReturnBn(er.passedTotal, true),
                    formatIntReturnBn(er.passedGirls, true),
                    formatIntReturnBn(er.failedTotal, true),
                    formatIntReturnBn(er.failedGirls, true)
                )
            }
            var cx = x
            vals.forEachIndexed { cIdx, txt ->
                cell(ctx, c, txt, cx, ry, colW[cIdx], rowH, cfg.bodyPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
                cx += colW[cIdx]
            }
        }

        val ty = bodyY + rows.size * rowH
        val totVals = if (hideValues) {
            listOf("মোট") + List(8) { "" }
        } else {
            listOf(
                "মোট",
                formatIntReturnBn(rows.sumOf { it.admittedTotal }, true),
                formatIntReturnBn(rows.sumOf { it.admittedGirls }, true),
                formatIntReturnBn(rows.sumOf { it.appearedTotal }, true),
                formatIntReturnBn(rows.sumOf { it.appearedGirls }, true),
                formatIntReturnBn(rows.sumOf { it.passedTotal }, true),
                formatIntReturnBn(rows.sumOf { it.passedGirls }, true),
                formatIntReturnBn(rows.sumOf { it.failedTotal }, true),
                formatIntReturnBn(rows.sumOf { it.failedGirls }, true)
            )
        }
        var tx = x
        totVals.forEachIndexed { cIdx, txt ->
            cell(ctx, c, txt, tx, ty, colW[cIdx], rowH, cfg.bodyPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
            tx += colW[cIdx]
        }
        c.drawRect(x, y, x + w, y + h, style.thickBorderPaint)
    }

    private fun drawBaselineSurveyTable(
        ctx: Context?,
        c: Canvas,
        rows: List<MonthlyReturnBaselineClassRow>,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        cfg: ReturnTableFontConfig,
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle,
        hideValues: Boolean = false
    ) {
        val titleH = 13.8f
        val titlePt = (cfg.headerPt + 0.6f).coerceIn(6.8f, 11.5f)
        cell(ctx, c, "বেস লাইন সার্ভে বিবরণী", x, y, w, titleH, titlePt, bold = true, bnFont = bnFont, enFont = enFont, style = style)

        val hy = y + titleH
        val hh = 18.4f
        val colW = floatArrayOf(30.4f, 30.4f, 60.8f, 32.7f, 30.4f, 30.4f, 37.3f, w - 252.4f)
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
            cell(ctx, c, hdr, hx, hy, colW[idx], hh, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)
            hx += colW[idx]
        }

        val bodyY = hy + hh
        val totalSubRows = rows.sumOf { max(1, it.subjects.size) }.coerceAtLeast(1)
        val subH = ((y + h) - bodyY) / totalSubRows.toFloat()

        var curY = bodyY
        rows.forEach { br ->
            val subs = br.subjects.ifEmpty { defaultBaselineRows().first().subjects }
            val clsSpanH = subH * subs.size
            cell(ctx, c, br.classLabel, x, curY, colW[0], clsSpanH, cfg.bodyPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
            cell(ctx, c, if (hideValues) "" else formatIntReturnBn(br.admittedCount, true), x + colW[0], curY, colW[1], clsSpanH, cfg.bodyPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)

            subs.forEachIndexed { sIdx, sub ->
                val sy = curY + sIdx * subH
                var sx = x + colW[0] + colW[1]
                val vals = if (hideValues) {
                    listOf(sub.subjectLabel, "", "", "", "", "")
                } else {
                    listOf(
                        sub.subjectLabel,
                        bn(sub.completed),
                        bn(sub.good),
                        bn(sub.average),
                        bn(sub.belowAverage),
                        bn(sub.excluded)
                    )
                }
                vals.forEachIndexed { vIdx, v ->
                    cell(ctx, c, v, sx, sy, colW[vIdx + 2], subH, cfg.bodyPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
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
        attestationBody: String,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        basePt: Float,
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle,
        hideBody: Boolean = false
    ) {
        val textPt = basePt.coerceIn(5.5f, 13.5f)
        val dpBody = PdfGen.dualPaint(ctx, textPt, false, bnFont, enFont, style.ink)
        val sigBottomY = y + h - 10f
        if (!hideBody) {
            val availLinesH = (sigBottomY - 6f - (y + textPt)).coerceAtLeast(18f)
            val paraCount = attestationBody.split("\n").size.coerceAtLeast(1)
            var lines = wrapMixedText(attestationBody, dpBody, w - 4f)
            while (dpBody.textSize > 5.0f) {
                val lhTest = dpBody.textSize * 1.38f
                val fitsHeight = lines.size * lhTest <= availLinesH
                val fitsBulletsOneLine = dpBody.textSize <= 5.5f || lines.size <= paraCount
                if (fitsHeight && fitsBulletsOneLine) break
                dpBody.textSize = max(5.0f, dpBody.textSize - 0.25f)
                lines = wrapMixedText(attestationBody, dpBody, w - 4f)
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
            size = textPt, bold = false, bnFont = bnFont, enFont = enFont, style = style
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
        val canWrap = !preventWrap && ((allowSingleLineWrap && h >= 11.2f) || h >= 14.0f)
        var lines = if (canWrap) {
            wrapMixedText(text, dp, availW)
        } else {
            explicitLines
        }

        // Shrink only when text exceeds cell bounds; use tighter single-line glyph height so short rows keep full pt size
        while (dp.textSize > 4.2f) {
            val maxLineW = lines.maxOfOrNull { PdfGen.measureMixedText(it, dp) } ?: 0f
            val totalH = if (lines.size == 1) dp.textSize * 0.90f else lines.size * dp.textSize * 1.08f
            if (maxLineW <= availW && totalH <= availH) break
            dp.textSize = max(4.2f, dp.textSize - 0.25f)
            if (canWrap && text.contains(" ")) {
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
