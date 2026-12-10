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
                strokeWidth = 0.55f
            },
            thickBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (darkPreview) pal.borderStrong else INK
                style = Paint.Style.STROKE
                strokeWidth = 0.90f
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

        // 1. Header Band (x = 16..992, y = 14..56)
        val upazilaTxt = m.upazila.ifBlank { DEFAULT_UPAZILA }
        val districtTxt = m.district.ifBlank { DEFAULT_DISTRICT }
        drawCellTextOnly(
            ctx, c,
            "বিদ্যালয়ের মাসিক বিবরণী (রিটার্ন), উপজেলা শিক্ষা অফিস, $upazilaTxt, $districtTxt ।",
            16f, 14f, 692f, 19f, fs.topHeaderTitlePt, bold = true, bnFont = bnFont, enFont = enFont, style = style
        )
        drawCellTextOnly(
            ctx, c,
            m.schoolName.ifBlank { "বিদ্যালয়ের নাম" },
            16f, 33f, 692f, 23f, fs.topSchoolNamePt, bold = true, bnFont = bnFont, enFont = enFont, style = style
        )

        // Top-right 3-row status box (x = 714..992, y = 14..56) — outer border only, matching reference
        val bx = 714f
        val bw = 278f
        val r1H = 15.5f
        val r2H = 13.25f
        val r3H = 13.25f
        val monthBoxPt = (fs.topHeaderTitlePt * 0.80f).coerceIn(8.5f, 13.5f)
        val schoolNoValPt = (fs.topSchoolNamePt * 0.92f).coerceIn(12.0f, 19.0f)
        val statusRowPt = (fs.topHeaderTitlePt * 0.68f).coerceIn(7.5f, 11.5f)
        drawCellTextOnly(
            ctx, c,
            "মাস : ${r.monthTitleBn}",
            bx + 2f, 14f, 166f, r1H, monthBoxPt, bold = true, align = Paint.Align.LEFT,
            bnFont = bnFont, enFont = enFont, style = style
        )
        drawSchoolNoTextOnly(
            ctx, c,
            bn(m.schoolNumber),
            bx + 168f, 14f, 108f, r1H,
            labelPt = monthBoxPt,
            valPt = schoolNoValPt,
            bnFont = bnFont, enFont = enFont, style = style
        )
        drawCellTextOnly(
            ctx, c,
            "উপজেলা থেকে বিদ্যালয়ের দূরত্ব : ${bn(m.distanceFromUpazila)}",
            bx, 14f + r1H, bw, r2H, statusRowPt, bold = false, align = Paint.Align.CENTER,
            bnFont = bnFont, enFont = enFont, style = style
        )
        drawCellTextOnly(
            ctx, c,
            "কার্য দিবস সংখ্যা: ${pad2Bn(resolved.workingDayStats.effectiveWorkingDays)}",
            bx, 14f + r1H + r2H, bw / 2f, r3H, statusRowPt, bold = false, align = Paint.Align.CENTER,
            bnFont = bnFont, enFont = enFont, style = style
        )
        drawCellTextOnly(
            ctx, c,
            "পাঠ দিবস সংখ্যা : ${pad2Bn(resolved.workingDayStats.effectiveTeachingDays)}",
            bx + bw / 2f, 14f + r1H + r2H, bw / 2f, r3H, statusRowPt, bold = false, align = Paint.Align.CENTER,
            bnFont = bnFont, enFont = enFont, style = style
        )
        c.drawRect(bx, 14f, bx + bw, 14f + r1H + r2H + r3H, style.thickBorderPaint)

        // Address strip (y = 57..74)
        drawAddressStrip(ctx, c, m, 16f, 57f, 976f, 16f, fs.addressStripPt, bnFont, enFont, style)

        // 2. Upper 7-Column Metadata Strip (y = 75..131, h = 56)
        drawUpperMetadataGrid(ctx, c, m, 16f, 75f, 976f, 56f, fs.upperMeta, bnFont, enFont, style)

        // 3. Right Full-Height Column: বিদ্যালয়ের তথ্যাবলী (x = 804..992, y = 135..597)
        drawSchoolInfoSidebar(ctx, c, m.schoolInfoItems, 804f, 135f, 188f, 462f, fs.schoolInfoTable, bnFont, enFont, style)

        // 4. Middle-Left: শিক্ষক তথ্য (x = 16..798, y = 135..371)
        drawTeacherInfoTable(ctx, c, resolved, 16f, 135f, 782f, 236f, fs.teacherTable, bnFont, enFont, style)

        // 5. Lower-Left Middle Row: ছাত্র-ছাত্রীর তথ্য (x = 16..374) & জরিপ তথ্য (x = 378..798), y = 375..503
        drawStudentStatsTable(ctx, c, resolved, 16f, 375f, 358f, 128f, fs.studentTable, bnFont, enFont, style)
        drawSurveyTable(ctx, c, r.surveyRows, 378f, 375f, 420f, 128f, fs.surveyTable, bnFont, enFont, style)

        // 6. Bottom-Left Row (y = 507..597, h = 90)
        drawLandTable(ctx, c, m, 16f, 507f, 142f, 90f, fs.bottomSmallTables, bnFont, enFont, style)
        drawTreeTable(ctx, c, m, 162f, 507f, 96f, 90f, fs.bottomSmallTables, bnFont, enFont, style)
        drawTubewellTable(ctx, c, m, 262f, 507f, 100f, 90f, fs.bottomSmallTables, bnFont, enFont, style)
        drawDropoutTable(ctx, c, r.dropoutSummary, 366f, 507f, 432f, 90f, fs.dropoutTable, bnFont, enFont, style)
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
        style: ReturnDrawStyle
    ) {
        val parts = listOf(
            "গ্রাম :" to m.village,
            "ডাকঘর :" to m.postOffice,
            "ইউনিয়ন/ পৌরসভা :" to m.unionOrPourashava,
            "ওয়ার্ড নং :" to bn(m.wardNo),
            "উপজেলা :" to m.upazila,
            "জেলা :" to m.district,
            "বিদ্যালয়ের ই-মেইল :" to m.email
        )
        val weights = floatArrayOf(1.15f, 1.15f, 1.65f, 0.90f, 1.15f, 1.05f, 2.35f)
        val totalWeight = weights.sum()
        var curX = x
        val dpBold = PdfGen.dualPaint(ctx, fontSizePt, true, bnFont, enFont, style.ink)
        val baseline = y + h * 0.72f
        parts.forEachIndexed { idx, (label, valStr) ->
            val colW = w * (weights[idx] / totalWeight)
            val labelW = PdfGen.measureMixedText(label, dpBold)
            PdfGen.drawMixedText(c, label, curX + 2f, baseline, dpBold, Paint.Align.LEFT)
            if (valStr.isNotBlank()) {
                val avail = (colW - labelW - 6f).coerceAtLeast(18f)
                val isEmail = idx == parts.lastIndex
                val valPaint = PdfGen.dualPaint(ctx, fontSizePt, !isEmail, bnFont, enFont, style.ink)
                PdfGen.shrinkMixedToFit(valPaint, valStr, avail, minSize = 4.8f)
                if (isEmail) {
                    PdfGen.drawMixedText(c, valStr, curX + labelW + 5f, baseline, valPaint, Paint.Align.LEFT)
                } else {
                    val centerX = curX + labelW + 4f + avail / 2f
                    PdfGen.drawMixedText(c, valStr, centerX, baseline, valPaint, Paint.Align.CENTER)
                }
            }
            curX += colW
        }
    }

    private fun drawUpperMetadataGrid(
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
        val widths = floatArrayOf(92f, 115f, 116f, 170f, 172f, 156f, 155f)
        val slotH = h / 3f
        var curX = x

        fun drawThreeLineBox(colW: Float, rows: List<Pair<String, String>>) {
            c.drawRect(curX, y, curX + colW, y + h, style.borderPaint)
            rows.forEachIndexed { idx, (label, value) ->
                drawLabelValueSlot(
                    ctx, c, label, value,
                    curX, y + idx * slotH, colW, slotH,
                    size = cfg.bodyPt, bnFont = bnFont, enFont = enFont, style = style
                )
            }
            curX += colW
        }

        drawThreeLineBox(
            widths[0],
            listOf(
                "ক্লাস্টার:" to m.cluster,
                "UAPEO:" to m.uapeoName,
                "মোবাইল:" to bn(m.uapeoMobile)
            )
        )
        drawThreeLineBox(
            widths[1],
            listOf(
                "স্থাপিত :" to bn(m.establishedYear),
                "নির্মাণ সন :" to bn(m.constructionYears),
                "পুনঃনির্মাণ সন :" to bn(m.reconstructionYears)
            )
        )
        drawThreeLineBox(
            widths[2],
            listOf(
                "EMIS কোড:" to bn(m.emisCode),
                "বিদ্যালয়ের কোড:" to bn(m.schoolCode),
                "বিদ্যালয়ের গ্রেড:" to m.schoolGrade
            )
        )
        drawThreeLineBox(
            widths[3],
            listOf(
                "SMC অনুমোদনের তারিখ:" to bn(m.smcApprovalDate),
                "SMC শেষ সভার তারিখ:" to bn(m.smcLastMeetingDate),
                "স্টাফ শেষ সভার তারিখ:" to bn(m.staffLastMeetingDate)
            )
        )
        drawThreeLineBox(
            widths[4],
            listOf(
                "স্লিপ হিসাব নম্বর :" to bn(m.slipAccountNo),
                "বিদ্যালয়ের হিসাব নম্বর :" to bn(m.schoolAccountNo),
                "প্রধান শিক্ষকের হিসাব নম্বর:" to bn(m.headTeacherAccountNo)
            )
        )

        // Col 6 (বৃত্তি পরীক্ষা ফলাফল mini 4x4 table — ONLY column with inner gridlines)
        val sc = m.scholarship
        val srH = h / 4f
        val c1 = 46f
        val c2 = 32f
        val c3 = 46f
        val c4 = widths[5] - c1 - c2 - c3
        cell(ctx, c, "বৃত্তি পরীক্ষা", curX, y, c1 + c2, srH, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
        cell(ctx, c, "ফলাফল", curX + c1 + c2, y, c3 + c4, srH, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)

        val scRows = listOf(
            listOf("ডি আর ভুক্ত", bn(sc.drCount), "ট্যালেন্ট", bn(sc.talentCount)),
            listOf("অংশগ্রহণ", bn(sc.appearedCount), "সাধারণ", bn(sc.generalCount)),
            listOf("পাশ", bn(sc.passedCount), "সম্পূরক", bn(sc.supplementaryCount))
        )
        val scBodyPt = (cfg.bodyPt - 0.1f).coerceAtLeast(4.5f)
        scRows.forEachIndexed { idx, row ->
            val ry = y + srH * (idx + 1)
            cell(ctx, c, row[0], curX, ry, c1, srH, scBodyPt, align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont, padX = 1.2f, style = style)
            cell(ctx, c, row[1], curX + c1, ry, c2, srH, scBodyPt, align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)
            cell(ctx, c, row[2], curX + c1 + c2, ry, c3, srH, scBodyPt, align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont, padX = 1.2f, style = style)
            cell(ctx, c, row[3], curX + c1 + c2 + c3, ry, c4, srH, scBodyPt, align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)
        }
        curX += widths[5]

        drawThreeLineBox(
            widths[6],
            listOf(
                "শেষ পরিদর্শন :" to bn(m.lastInspectionDate),
                "পরিদর্শক :" to m.inspectorName,
                "পদবী :" to m.inspectorDesignation
            )
        )

        c.drawRect(x, y, x + w, y + h, style.thickBorderPaint)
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
        size: Float,
        bnFont: String,
        enFont: String,
        style: ReturnDrawStyle
    ) {
        val padX = 3f
        val availW = (w - padX * 2f).coerceAtLeast(10f)
        val combined = if (value.isBlank()) label else "$label $value"
        val dpProbe = PdfGen.dualPaint(ctx, size, false, bnFont, enFont, style.ink)

        if (value.isBlank() || PdfGen.measureMixedText(combined, dpProbe) <= availW) {
            drawWrappedOrShrunkCell(
                ctx, c, combined, l, top, w, h,
                size = size, bold = false, align = Paint.Align.LEFT,
                bnFont = bnFont, enFont = enFont, padX = padX, allowSingleLineWrap = true, style = style
            )
            return
        }

        // Long label + value: wrap label neatly on left (~54% width) and center value beside it
        val valW = PdfGen.measureMixedText(value, dpProbe)
        if (valW <= availW * 0.50f && label.contains(" ")) {
            val labelColW = (w - valW - padX * 3f).coerceAtLeast(w * 0.42f)
            drawWrappedOrShrunkCell(
                ctx, c, label, l, top, labelColW + padX, h,
                size = size, bold = false, align = Paint.Align.LEFT,
                bnFont = bnFont, enFont = enFont, padX = padX, allowSingleLineWrap = true, style = style
            )
            drawWrappedOrShrunkCell(
                ctx, c, value, l + labelColW + padX, top, w - labelColW - padX, h,
                size = size, bold = false, align = Paint.Align.CENTER,
                bnFont = bnFont, enFont = enFont, padX = 1.5f, allowSingleLineWrap = false, style = style
            )
        } else {
            drawWrappedOrShrunkCell(
                ctx, c, combined, l, top, w, h,
                size = size, bold = false, align = Paint.Align.LEFT,
                bnFont = bnFont, enFont = enFont, padX = padX, allowSingleLineWrap = true, style = style
            )
        }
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
        style: ReturnDrawStyle
    ) {
        val r = resolved.report
        val m = r.meta

        val topH = 14f
        val barWidths = floatArrayOf(104f, 188f, 100f, 195f, 195f)
        val barTexts = listOf(
            "শিক্ষক তথ্য",
            "অনুমোদিত শিক্ষক পদসংখ্যা:   ${pad2Bn(m.sanctionedTeacherPosts)}",
            "কর্মরত:   ${pad2Bn(r.teachers.size)}",
            "শূন্যপদ (প্রধান শিক্ষক) :   ${pad2Bn(m.vacantHeadTeacher)}",
            "শূন্যপদ (সহকারী শিক্ষক):   ${pad2Bn(m.vacantAssistantTeacher)}"
        )
        var bx = x
        val sectionTitlePt = (cfg.headerPt + 2.2f).coerceIn(7.5f, 13.5f)
        val bannerStatPt = (cfg.headerPt + 1.4f).coerceIn(7.0f, 12.5f)
        barTexts.forEachIndexed { idx, txt ->
            val cw = barWidths[idx]
            drawCellTextOnly(
                ctx, c, txt, bx, y, cw, topH,
                size = if (idx == 0) sectionTitlePt else bannerStatPt,
                bold = idx == 0,
                align = if (idx == 0) Paint.Align.LEFT else Paint.Align.CENTER,
                bnFont = bnFont, enFont = enFont, style = style
            )
            bx += cw
        }

        // Column headers (y + 14 .. y + 53, h = 39)
        val hy = y + topH
        val hh = 39f
        val colW = floatArrayOf(
            22f,  // ক্র. নং
            110f, // নাম ও মোবাইল
            32f,  // পদবী
            60f,  // ব্যাংক হিসাব
            72f,  // শিক্ষাগত যোগ্যতা
            44f,  // জন্মতারিখ
            25f,  // নৈমিত্তিক: চলতি মাস
            25f,  // নৈমিত্তিক: এ পর্যন্ত
            45f,  // চাকুরীতে প্রথম
            45f,  // সরকারি চাকুরীতে প্রথম
            45f,  // এ বিদ্যালয়ে
            45f,  // বর্তমান পদে
            42f,  // মূল বেতন
            72f,  // বিষয়ভিত্তিক প্রশিক্ষণ
            98f   // পূর্ণ নাম স্বাক্ষর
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
        val subHeaderPt = (cfg.headerPt - 0.2f).coerceAtLeast(4.5f)
        for (i in colW.indices) {
            val cw = colW[i]
            when (i) {
                6 -> {
                    val subHTop = 18f
                    val subHBot = hh - subHTop
                    val combinedW = colW[6] + colW[7]
                    cell(ctx, c, "নৈমিত্তিক ছুটি", cx, hy, combinedW, subHTop, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, padX = 1.2f, style = style)
                    cell(ctx, c, "চলতি মাস", cx, hy + subHTop, colW[6], subHBot, subHeaderPt, bold = false, bnFont = bnFont, enFont = enFont, padX = 1.0f, allowSingleLineWrap = true, style = style)
                    cell(ctx, c, "এ পর্যন্ত", cx + colW[6], hy + subHTop, colW[7], subHBot, subHeaderPt, bold = false, bnFont = bnFont, enFont = enFont, padX = 1.0f, allowSingleLineWrap = true, style = style)
                }
                7 -> Unit
                else -> {
                    val label = singleHeaders.first { it.first == i }.second
                    cell(ctx, c, label, cx, hy, cw, hh, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
                }
            }
            cx += cw
        }

        // Data rows
        val rowsCount = resolved.displayTeacherSlots.coerceAtLeast(1)
        val bodyY = hy + hh
        val bodyH = (y + h) - bodyY
        val rowH = bodyH / rowsCount.toFloat()

        for (slotIdx in 0 until rowsCount) {
            val ry = bodyY + slotIdx * rowH
            val summary = resolved.teacherSummaries.getOrNull(slotIdx)
            val t = summary?.teacher
            val values = if (t != null) {
                listOf(
                    pad2Bn(slotIdx + 1),
                    bn(t.nameAndMobile),
                    t.designation,
                    bn(t.bankAccount),
                    t.qualificationAndTraining,
                    bn(t.birthDate),
                    pad2Bn(summary.casualLeaveCurrentMonth),
                    pad2Bn(summary.casualLeaveYtd),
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
        style: ReturnDrawStyle
    ) {
        val titleH = 14f
        val headH = 26f
        val sectionTitlePt = (cfg.headerPt + 2.0f).coerceIn(7.5f, 13.5f)
        drawCellTextOnly(ctx, c, "বিদ্যালয়ের তথ্যাবলী", x, y, w, titleH, sectionTitlePt, bold = true, bnFont = bnFont, enFont = enFont, style = style)

        val hy = y + titleH
        val c1 = 122f
        val c2 = w - c1
        cell(ctx, c, "বিবরণ", x, hy, c1, headH, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, padX = 1.5f, style = style)
        cell(ctx, c, "সাল/ সংখ্যা/ সচল/ অচল/\nআছে/ নাই/ অন্যান্য", x + c1, hy, c2, headH, (cfg.headerPt - 0.2f).coerceAtLeast(4.8f), bold = false, bnFont = bnFont, enFont = enFont, padX = 1.2f, style = style)

        val rowsY = hy + headH
        val rowsH = (y + h) - rowsY
        val count = items.size.coerceAtLeast(1)
        val hasTallLast = items.lastOrNull()?.key == "cub_scouts_leaders" && count > 1
        val lastRowExtra = if (hasTallLast) 15f else 0f
        val stdRowH = (rowsH - lastRowExtra) / count.toFloat()

        var curY = rowsY
        items.forEachIndexed { idx, item ->
            val isLastTall = hasTallLast && idx == count - 1
            val rh = if (isLastTall) stdRowH + lastRowExtra else stdRowH
            cell(
                ctx, c, item.label, x, curY, c1, rh,
                size = cfg.bodyPt, bold = false, align = Paint.Align.CENTER,
                bnFont = bnFont, enFont = enFont, padX = 1.5f, allowSingleLineWrap = isLastTall, style = style
            )
            cell(
                ctx, c, bn(item.value), x + c1, curY, c2, rh,
                size = cfg.bodyPt, bold = false, align = Paint.Align.CENTER,
                bnFont = bnFont, enFont = enFont, padX = 1.5f, allowSingleLineWrap = isLastTall, style = style
            )
            curY += rh
        }
        c.drawRect(x, hy, x + w, y + h, style.thickBorderPaint)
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
        val titleH = 14f
        val sectionTitlePt = (cfg.headerPt + 2.2f).coerceIn(7.5f, 13.5f)
        drawCellTextOnly(ctx, c, "ছাত্র-ছাত্রীর তথ্য", x, y, w, titleH, sectionTitlePt, bold = true, bnFont = bnFont, enFont = enFont, style = style)

        val hy = y + titleH
        val hh = 36f
        val colW = floatArrayOf(
            30f, // শ্রেণি
            23f, 23f, 23f, // মোট ছাত্র-ছাত্রী (69)
            23f, 23f, // মোট হিন্দু (46)
            24f, 24f, 25f, // বিশেষ চাহিদা (73)
            23f, 23f, 23f, // গড় উপস্থিতি (69)
            23f, 24f, 24f  // গড় উপস্থিতির হার (71)
        )

        val t1H = 11f
        val t2H = 15.5f
        val t3H = hh - t1H - t2H
        val hSub = (cfg.headerPt - 0.1f).coerceAtLeast(4.5f)

        cell(ctx, c, "শ্রেণি", x, hy, colW[0], hh, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)

        val group1X = x + colW[0]
        val wTotalStudents = colW[1] + colW[2] + colW[3]
        val wHindu = colW[4] + colW[5]
        val wSpecial = colW[6] + colW[7] + colW[8]
        cell(ctx, c, "ছাত্র-ছাত্রীর সংখ্যা", group1X, hy, wTotalStudents + wHindu + wSpecial, t1H, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
        cell(ctx, c, "মোট ছাত্র-ছাত্রী", group1X, hy + t1H, wTotalStudents, t2H, hSub, bold = false, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)
        cell(ctx, c, "মোট\nহিন্দু", group1X + wTotalStudents, hy + t1H, wHindu, t2H, hSub, bold = false, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)
        cell(ctx, c, "বিশেষ চাহিদা সম্পন্ন", group1X + wTotalStudents + wHindu, hy + t1H, wSpecial, t2H, hSub, bold = false, bnFont = bnFont, enFont = enFont, padX = 1.0f, allowSingleLineWrap = true, style = style)

        val group2X = group1X + wTotalStudents + wHindu + wSpecial
        val wAvg = colW[9] + colW[10] + colW[11]
        cell(ctx, c, "গড় উপস্থিতি", group2X, hy, wAvg, t1H + t2H, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)

        val group3X = group2X + wAvg
        val wRate = colW[12] + colW[13] + colW[14]
        cell(ctx, c, "গড় উপস্থিতির হার", group3X, hy, wRate, t1H + t2H, hSub, bold = false, bnFont = bnFont, enFont = enFont, padX = 1.0f, allowSingleLineWrap = true, style = style)

        val subLabels = listOf(
            "ছাত্র", "ছাত্রী", "মোট",
            "ছাত্র", "ছাত্রী",
            "ছাত্র", "ছাত্রী", "মোট",
            "ছাত্র", "ছাত্রী", "মোট",
            "ছাত্র", "ছাত্রী", "মোট"
        )
        var sx = group1X
        subLabels.forEachIndexed { idx, lbl ->
            val cw = colW[idx + 1]
            cell(ctx, c, lbl, sx, hy + t1H + t2H, cw, t3H, hSub, bold = false, bnFont = bnFont, enFont = enFont, padX = 0.8f, style = style)
            sx += cw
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
                formatIntReturnBn(row.boys, dashIfZero = true),
                formatIntReturnBn(row.girls, dashIfZero = true),
                formatIntReturnBn(st.totalStudents, dashIfZero = true),
                formatIntReturnBn(row.hinduBoys, dashIfZero = true),
                formatIntReturnBn(row.hinduGirls, dashIfZero = true),
                formatIntReturnBn(row.specialBoys, dashIfZero = true),
                formatIntReturnBn(row.specialGirls, dashIfZero = true),
                formatIntReturnBn(st.specialTotal, dashIfZero = true),
                formatIntReturnBn(st.avgBoys, dashIfZero = true),
                formatIntReturnBn(st.avgGirls, dashIfZero = true),
                formatIntReturnBn(st.avgTotal, dashIfZero = true),
                pctText(st.rateBoysPct),
                pctText(st.rateGirlsPct),
                pctText(st.rateTotalPct)
            )
            var cx = x
            cells.forEachIndexed { cIdx, txt ->
                cell(ctx, c, txt, cx, ry, colW[cIdx], rowH, cfg.bodyPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
                cx += colW[cIdx]
            }
        }

        val g = resolved.studentGrandTotal
        val gy = bodyY + resolved.studentStats.size * rowH
        val totalCells = listOf(
            "মোট",
            formatIntReturnBn(g.boys, dashIfZero = true),
            formatIntReturnBn(g.girls, dashIfZero = true),
            formatIntReturnBn(g.total, dashIfZero = true),
            formatIntReturnBn(g.hinduBoys, dashIfZero = true),
            formatIntReturnBn(g.hinduGirls, dashIfZero = true),
            formatIntReturnBn(g.specialBoys, dashIfZero = true),
            formatIntReturnBn(g.specialGirls, dashIfZero = true),
            formatIntReturnBn(g.specialTotal, dashIfZero = true),
            formatIntReturnBn(g.avgBoys, dashIfZero = true),
            formatIntReturnBn(g.avgGirls, dashIfZero = true),
            formatIntReturnBn(g.avgTotal, dashIfZero = true),
            pctText(g.rateBoysPct),
            pctText(g.rateGirlsPct),
            pctText(g.rateTotalPct)
        )
        var gx = x
        totalCells.forEachIndexed { cIdx, txt ->
            cell(ctx, c, txt, gx, gy, colW[cIdx], rowH, cfg.bodyPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
            gx += colW[cIdx]
        }
        c.drawRect(x, hy, x + w, y + h, style.thickBorderPaint)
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
        style: ReturnDrawStyle
    ) {
        val titleH = 14f
        val sectionTitlePt = (cfg.headerPt + 2.2f).coerceIn(7.5f, 13.5f)
        drawCellTextOnly(ctx, c, "জরিপ তথ্য", x, y, w, titleH, sectionTitlePt, bold = true, bnFont = bnFont, enFont = enFont, style = style)

        val hy = y + titleH
        val hh = 36f
        val ageW = 24f
        val groupW = (w - ageW) / 6f
        val subW = groupW / 3f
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
        val topH = 24f
        val botH = hh - topH
        var gx = x + ageW
        groupSpecs.forEach { (gTitle, subs) ->
            cell(ctx, c, gTitle, gx, hy, groupW, topH, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, padX = 1.0f, style = style)
            subs.forEachIndexed { sIdx, sLabel ->
                cell(ctx, c, sLabel, gx + sIdx * subW, hy + topH, subW, botH, hSub, bold = false, bnFont = bnFont, enFont = enFont, padX = 0.8f, style = style)
            }
            gx += groupW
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
                val cw = if (cIdx == 0) ageW else subW
                cell(ctx, c, txt, cx, ry, cw, rowH, cfg.bodyPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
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
            val cw = if (cIdx == 0) ageW else subW
            cell(ctx, c, txt, tx, ty, cw, rowH, cfg.bodyPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
            tx += cw
        }
        c.drawRect(x, hy, x + w, y + h, style.thickBorderPaint)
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
        val titleH = 15f
        val titlePt = (cfg.headerPt + 1.6f).coerceIn(7.2f, 13.2f)
        cell(ctx, c, "জমি সংক্রান্ত তথ্য", x, y, w, titleH, titlePt, bold = true, bnFont = bnFont, enFont = enFont, style = style)
        val rows = listOf(
            "জমির পরিমাণ" to bn(m.landAmount),
            "দলিল নং" to bn(m.deedNo),
            "খতিয়ান নং" to bn(m.khatianNo),
            "দাগ নং" to bn(m.dagNo),
            "নামজারী হয়েছে কিনা" to m.mutationDone
        )
        val c1 = w * 0.56f
        val c2 = w - c1
        val rh = (h - titleH) / rows.size.toFloat()
        rows.forEachIndexed { idx, (k, v) ->
            val ry = y + titleH + idx * rh
            cell(ctx, c, k, x, ry, c1, rh, cfg.bodyPt, bold = false, align = Paint.Align.LEFT, bnFont = bnFont, enFont = enFont, padX = 3.5f, style = style)
            cell(ctx, c, v, x + c1, ry, c2, rh, cfg.bodyPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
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
        val titleH = 15f
        val titlePt = (cfg.headerPt + 1.6f).coerceIn(7.2f, 13.2f)
        cell(ctx, c, "বৃক্ষ সংক্রান্ত তথ্য", x, y, w, titleH, titlePt, bold = true, bnFont = bnFont, enFont = enFont, style = style)
        val rh = (h - titleH) / 5f
        val c1 = w * 0.62f
        val c2 = w - c1
        cell(ctx, c, "ধরণ", x, y + titleH, c1, rh, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
        cell(ctx, c, "মোট", x + c1, y + titleH, c2, rh, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
        val rows = listOf(
            "ফলজ" to pad2Bn(m.treesFruit),
            "বনজ" to pad2Bn(m.treesTimber),
            "ঔষধি" to pad2Bn(m.treesMedicinal),
            "সৌন্দর্য বর্ধক" to pad2Bn(m.treesOrnamental)
        )
        rows.forEachIndexed { idx, (k, v) ->
            val ry = y + titleH + (idx + 1) * rh
            cell(ctx, c, k, x, ry, c1, rh, cfg.bodyPt, bold = false, align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont, style = style)
            cell(ctx, c, v, x + c1, ry, c2, rh, cfg.bodyPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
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
        val titleH = 15f
        val titlePt = (cfg.headerPt + 1.6f).coerceIn(7.2f, 13.2f)
        cell(ctx, c, "নলকূপ", x, y, w, titleH, titlePt, bold = true, bnFont = bnFont, enFont = enFont, style = style)
        val rh = (h - titleH) / 5f
        val c1 = w * 0.64f
        val c2 = w - c1
        cell(ctx, c, "ধরণ", x, y + titleH, c1, rh, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
        cell(ctx, c, "সংখ্যা", x + c1, y + titleH, c2, rh, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
        val rows = listOf(
            "সচল" to formatIntReturnBn(m.tubewellWorking, true),
            "অচল" to formatIntReturnBn(m.tubewellBroken, true),
            "নিরাপদ (গভীর)" to formatIntReturnBn(m.tubewellDeepSafe, true),
            "সাবমার্সিবল" to formatIntReturnBn(m.tubewellSubmersible, true)
        )
        rows.forEachIndexed { idx, (k, v) ->
            val ry = y + titleH + (idx + 1) * rh
            cell(ctx, c, k, x, ry, c1, rh, cfg.bodyPt, bold = false, align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont, style = style)
            cell(ctx, c, v, x + c1, ry, c2, rh, cfg.bodyPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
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
        style: ReturnDrawStyle
    ) {
        val titleH = 15f
        val titlePt = (cfg.headerPt + 2.0f).coerceIn(7.2f, 13.5f)
        cell(ctx, c, "ঝরে পড়ার তথ্য", x, y, w, titleH, titlePt, bold = true, bnFont = bnFont, enFont = enFont, style = style)

        val head1H = 40f
        val head2H = 14f
        val dataH = h - titleH - head1H - head2H
        val groupW = w / 6f
        val subW = groupW / 3f

        val titles = listOf(
            "৫ বছর আগে ১ম শ্রেণিতে\nভর্তিকৃত শিশুর সংখ্যা",
            "গত বছর চূড়ান্ত মূল্যায়নে\nঅংশগ্রহণকারী শিশুর সংখ্যা",
            "পুনরাবৃত্তি শিশুর সংখ্যা",
            "গত ৫ বছরে অন্য\nবিদ্যালয়ে গমনকৃত শিশুর\nসংখ্যা",
            "ঝরে পড়া শিশুর সংখ্যা",
            "ঝরে পড়ার হার"
        )
        var gx = x
        titles.forEach { t ->
            cell(ctx, c, t, gx, y + titleH, groupW, head1H, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, padX = 1.2f, style = style)
            listOf("ছাত্র", "ছাত্রী", "মোট").forEachIndexed { sIdx, sLbl ->
                cell(ctx, c, sLbl, gx + sIdx * subW, y + titleH + head1H, subW, head2H, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, padX = 0.8f, style = style)
            }
            gx += groupW
        }

        val dy = y + titleH + head1H + head2H
        val vals = listOf(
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
        var cx = x
        vals.forEach { v ->
            cell(ctx, c, v, cx, dy, subW, dataH, cfg.bodyPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
            cx += subW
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

        // Left block: Teacher Attendance (x = 16..684, width = 668, ends y = 506 for generous signature area)
        drawTeacherAttendanceMatrix(ctx, c, resolved, 16f, 14f, 668f, 492f, fs.attendanceTable, bnFont, enFont, style)

        // Bottom 3 Signatures under Left Table (y = 512..596)
        drawPage2Signatures(ctx, c, 16f, 512f, 668f, 84f, fs.footerAndAttestationPt, bnFont, enFont, style)

        // Right block (x = 692..992, width = 300)
        val rx = 692f
        val rw = 300f
        drawReadingFluencyTable(ctx, c, r.readingRows, rx, 18f, rw, 122f, fs.readingTable, bnFont, enFont, style)
        drawLastExamResultTable(ctx, c, r.lastExamRows, rx, 148f, rw, 146f, fs.lastExamTable, bnFont, enFont, style)
        drawBaselineSurveyTable(ctx, c, r.baselineRows, rx, 302f, rw, 170f, fs.baselineTable, bnFont, enFont, style)
        drawPage2Attestation(ctx, c, r.attestationText, rx, 478f, rw, 118f, fs.footerAndAttestationPt, bnFont, enFont, style)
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
        // Title above table (h = 16)
        val titleH = 16f
        val titlePt = (cfg.headerPt + 2.2f).coerceIn(7.5f, 13.5f)
        drawCellTextOnly(ctx, c, resolved.cycleTitleBn, x, y, w, titleH, titlePt, bold = true, bnFont = bnFont, enFont = enFont, style = style)

        val ty = y + titleH
        val headerH = 42f
        val r1H = 14.5f
        val r2H = headerH - r1H

        // Leftmost 1 column: তারিখ (vertical rotated -90°)
        val dateColW = 20f
        val slots = resolved.displayTeacherSlots.coerceAtLeast(1)
        val teacherBlockW = (w - dateColW) / slots.toFloat()
        val inW = (teacherBlockW * 0.185f).coerceIn(13f, 21f)
        val outW = inW
        val sigW = (teacherBlockW - inW - outW).coerceAtLeast(24f)

        val rotHeaderPt = (cfg.headerPt + 0.5f).coerceIn(5.5f, 12.0f)
        drawVerticalHeaderCell(ctx, c, "তারিখ", x, ty, dateColW, headerH, rotHeaderPt, bnFont, enFont, style)

        // Each teacher block: [আগমন (-90°)] [প্রস্থান (-90°)] [পদবী / নাম (signature column)]
        var tx = x + dateColW
        for (slotIdx in 0 until slots) {
            val t = resolved.teacherSummaries.getOrNull(slotIdx)?.teacher
            val topTitle = if (t != null) {
                "${bn((slotIdx + 1).toString())}. ${t.shortDesignationForHeader()}"
            } else {
                "${bn((slotIdx + 1).toString())}. সহকারী শিক্ষক"
            }
            val tName = t?.splitLinesNameAndMobile()?.first.orEmpty()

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
                val inTxt = if (cellData != null) bn(cellData.inTime) else ""
                val outTxt = if (cellData != null) bn(cellData.outTime) else ""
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
        val colW = w / 3f
        val topPt = (sigPt + 0.4f).coerceIn(5.5f, 13.5f)
        drawCellTextOnly(ctx, c, "প্রতিস্বাক্ষরিত", x, y + 10f, colW, 14f, topPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
        drawCellTextOnly(ctx, c, "যাচাইকৃত", x + colW, y + 10f, colW, 14f, topPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)

        val bottomY = y + h - 14f
        val labels = listOf(
            "উপজেলা প্রাথমিক শিক্ষা অফিসার",
            "উপজেলা সহকারী প্রাথমিক শিক্ষা অফিসার",
            "এসএমসি সভাপতির স্বাক্ষর ও সীল"
        )
        labels.forEachIndexed { idx, lbl ->
            drawCellTextOnly(ctx, c, lbl, x + idx * colW, bottomY, colW, 14f, sigPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
        }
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
        style: ReturnDrawStyle
    ) {
        val titleH = 14f
        val titlePt = (cfg.headerPt + 2.0f).coerceIn(7.5f, 13.5f)
        drawCellTextOnly(ctx, c, "পঠন দক্ষতা সংক্রান্ত তথ্য", x, y, w, titleH, titlePt, bold = true, bnFont = bnFont, enFont = enFont, style = style)

        val hy = y + titleH
        val hh = 34f
        val r1H = 21f
        val r2H = hh - r1H
        val colW = floatArrayOf(28f, 38f, 39f, 39f, 39f, 39f, 39f, 39f)
        val hSub = cfg.headerPt.coerceAtLeast(4.5f)

        cell(ctx, c, "শ্রেণি", x, hy, colW[0], hh, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
        cell(ctx, c, "শিক্ষার্থী\nসংখ্যা", x + colW[0], hy, colW[1], hh, hSub, bold = false, bnFont = bnFont, enFont = enFont, style = style)

        val titles = listOf(
            "সাবলীলভাবে পড়তে\nপারে",
            "শিক্ষকের সহায়তায়\nপড়তে পারে",
            "একেবারেই পড়তে\nপারে না"
        )
        var gx = x + colW[0] + colW[1]
        titles.forEach { t ->
            cell(ctx, c, t, gx, hy, 78f, r1H, hSub, bold = false, bnFont = bnFont, enFont = enFont, style = style)
            cell(ctx, c, "বাংলা", gx, hy + r1H, 39f, r2H, hSub, bold = false, bnFont = bnFont, enFont = enFont, style = style)
            cell(ctx, c, "ইংরেজি", gx + 39f, hy + r1H, 39f, r2H, hSub, bold = false, bnFont = bnFont, enFont = enFont, style = style)
            gx += 78f
        }

        val bodyY = hy + hh
        val rowH = ((y + h) - bodyY) / max(1, rows.size).toFloat()
        rows.forEachIndexed { idx, rr ->
            val ry = bodyY + idx * rowH
            val vals = listOf(
                rr.classLabel,
                pad2Bn(rr.studentCount),
                pad2Bn(rr.fluentBn),
                pad2Bn(rr.fluentEn),
                pad2Bn(rr.assistedBn),
                pad2Bn(rr.assistedEn),
                pad2Bn(rr.unableBn),
                pad2Bn(rr.unableEn)
            )
            var cx = x
            vals.forEachIndexed { cIdx, txt ->
                cell(ctx, c, txt, cx, ry, colW[cIdx], rowH, cfg.bodyPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
                cx += colW[cIdx]
            }
        }
        c.drawRect(x, hy, x + w, y + h, style.thickBorderPaint)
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
        style: ReturnDrawStyle
    ) {
        val titleH = 14f
        val titlePt = (cfg.headerPt + 2.0f).coerceIn(7.5f, 13.5f)
        drawCellTextOnly(ctx, c, "গত চূড়ান্ত মূল্যায়নের ফলাফল", x, y, w, titleH, titlePt, bold = true, bnFont = bnFont, enFont = enFont, style = style)

        val hy = y + titleH
        val hh = 30f
        val r1H = 18.5f
        val r2H = hh - r1H
        val c0 = 36f
        val subW = (w - c0) / 8f
        val hSub = cfg.headerPt.coerceAtLeast(4.5f)

        cell(ctx, c, "শ্রেণি", x, hy, c0, hh, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
        val groups = listOf("মোট ভর্তিকৃত", "পরীক্ষায়\nঅংশগ্রহণকারী", "উত্তীর্ণ", "অনুত্তীর্ণ")
        var gx = x + c0
        groups.forEach { g ->
            cell(ctx, c, g, gx, hy, subW * 2f, r1H, hSub, bold = false, bnFont = bnFont, enFont = enFont, style = style)
            cell(ctx, c, "মোট", gx, hy + r1H, subW, r2H, hSub, bold = false, bnFont = bnFont, enFont = enFont, style = style)
            cell(ctx, c, "ছাত্রী", gx + subW, hy + r1H, subW, r2H, hSub, bold = false, bnFont = bnFont, enFont = enFont, style = style)
            gx += subW * 2f
        }

        val bodyY = hy + hh
        val rowCount = rows.size + 1
        val rowH = ((y + h) - bodyY) / rowCount.toFloat()

        rows.forEachIndexed { idx, er ->
            val ry = bodyY + idx * rowH
            val vals = listOf(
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
            var cx = x
            vals.forEachIndexed { cIdx, txt ->
                val cw = if (cIdx == 0) c0 else subW
                cell(ctx, c, txt, cx, ry, cw, rowH, cfg.bodyPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
                cx += cw
            }
        }

        val ty = bodyY + rows.size * rowH
        val totVals = listOf(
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
        var tx = x
        totVals.forEachIndexed { cIdx, txt ->
            val cw = if (cIdx == 0) c0 else subW
            cell(ctx, c, txt, tx, ty, cw, rowH, cfg.bodyPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
            tx += cw
        }
        c.drawRect(x, hy, x + w, y + h, style.thickBorderPaint)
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
        style: ReturnDrawStyle
    ) {
        val titleH = 14f
        val titlePt = (cfg.headerPt + 2.0f).coerceIn(7.5f, 13.5f)
        drawCellTextOnly(ctx, c, "বেস লাইন সার্ভে বিবরণী", x, y, w, titleH, titlePt, bold = true, bnFont = bnFont, enFont = enFont, style = style)

        val hy = y + titleH
        val hh = 25f
        val colW = floatArrayOf(26f, 34f, 36f, 44f, 32f, 40f, 44f, 44f)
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
            cell(ctx, c, hdr, hx, hy, colW[idx], hh, cfg.headerPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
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
            cell(ctx, c, formatIntReturnBn(br.admittedCount, true), x + colW[0], curY, colW[1], clsSpanH, cfg.bodyPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)

            subs.forEachIndexed { sIdx, sub ->
                val sy = curY + sIdx * subH
                var sx = x + colW[0] + colW[1]
                val vals = listOf(
                    sub.subjectLabel,
                    bn(sub.completed),
                    bn(sub.good),
                    bn(sub.average),
                    bn(sub.belowAverage),
                    bn(sub.excluded)
                )
                vals.forEachIndexed { vIdx, v ->
                    cell(ctx, c, v, sx, sy, colW[vIdx + 2], subH, cfg.bodyPt, bold = false, bnFont = bnFont, enFont = enFont, style = style)
                    sx += colW[vIdx + 2]
                }
            }
            curY += clsSpanH
        }
        c.drawRect(x, hy, x + w, y + h, style.thickBorderPaint)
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
        style: ReturnDrawStyle
    ) {
        val textPt = basePt.coerceIn(5.5f, 13.5f)
        val dpBody = PdfGen.dualPaint(ctx, textPt, false, bnFont, enFont, style.ink)
        val lh = textPt * 1.32f
        val sigBottomY = y + h - 14f
        val maxAttestY = sigBottomY - 28f
        var curY = y + lh * 0.9f
        PdfGen.drawMixedText(c, "এই মর্মে প্রত্যয়ন করছি যে,", x + 2f, curY, dpBody, Paint.Align.LEFT)
        curY += lh
        val lines = wrapMixedText(attestationBody, dpBody, w - 4f)
        lines.forEach { line ->
            if (curY <= maxAttestY) {
                PdfGen.drawMixedText(c, line, x + 2f, curY, dpBody, Paint.Align.LEFT)
            }
            curY += lh
        }
        drawCellTextOnly(
            ctx, c,
            "প্রধান শিক্ষকের স্বাক্ষর ও সীল",
            x, sigBottomY, w, 14f,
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
        style: ReturnDrawStyle
    ) {
        c.drawRect(l, top, l + w, top + h, style.borderPaint)
        if (text.isBlank()) return
        drawWrappedOrShrunkCell(
            ctx, c, text, l, top, w, h, size, bold, align, bnFont, enFont,
            padX = padX, allowSingleLineWrap = allowSingleLineWrap, style = style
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
        val canWrapSingle = (allowSingleLineWrap && h >= 13.0f) || h >= 14f
        var lines = if (explicitLines.size > 1) {
            explicitLines
        } else {
            val singleW = PdfGen.measureMixedText(text, dp)
            if (singleW <= availW || !text.contains(" ") || !canWrapSingle) {
                listOf(text)
            } else {
                wrapMixedText(text, dp, availW)
            }
        }

        // Shrink only when text exceeds cell bounds; use tighter single-line glyph height so short rows keep full pt size
        while (dp.textSize > 4.2f) {
            val maxLineW = lines.maxOfOrNull { PdfGen.measureMixedText(it, dp) } ?: 0f
            val totalH = if (lines.size == 1) dp.textSize * 0.90f else lines.size * dp.textSize * 1.08f
            if (maxLineW <= availW && totalH <= availH) break
            dp.textSize = max(4.2f, dp.textSize - 0.25f)
            if (explicitLines.size == 1 && canWrapSingle && text.contains(" ")) {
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
