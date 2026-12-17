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

data class AttendancePdfPayload(
    val summary: AttendanceMonthReportSummary,
    val settings: Settings,
    val students: List<Student>,
    val includeDailyBreakdownPage: Boolean = true
)

object AttendancePdfGen {
    const val PAGE_W = 595
    const val PAGE_H = 842

    private data class DrawStyle(
        val ink: Int,
        val mutedInk: Int,
        val boyInk: Int,
        val girlInk: Int,
        val emeraldInk: Int,
        val roseInk: Int,
        val tealInk: Int,
        val headerBg: Paint,
        val subHeaderBg: Paint,
        val kpiBg: Paint,
        val mintHeaderBg: Paint,
        val grandBg: Paint,
        val grandTotalRowBg: Paint,
        val zebraBg: Paint,
        val borderPaint: Paint,
        val hairlinePaint: Paint,
        val thickBorderPaint: Paint
    )

    private fun styleFor(darkPreview: Boolean): DrawStyle {
        if (!darkPreview) {
            return DrawStyle(
                ink = 0xFF000000.toInt(),
                mutedInk = 0xFF262626.toInt(),
                boyInk = 0xFF171717.toInt(),
                girlInk = 0xFF171717.toInt(),
                emeraldInk = 0xFF000000.toInt(),
                roseInk = 0xFF000000.toInt(),
                tealInk = 0xFF000000.toInt(),
                headerBg = Paint().apply { color = 0xFFE5E5E5.toInt(); style = Paint.Style.FILL },
                subHeaderBg = Paint().apply { color = 0xFFF2F2F2.toInt(); style = Paint.Style.FILL },
                kpiBg = Paint().apply { color = 0xFFFAFAFA.toInt(); style = Paint.Style.FILL },
                mintHeaderBg = Paint().apply { color = 0xFFE5E5E5.toInt(); style = Paint.Style.FILL },
                grandBg = Paint().apply { color = 0xFFEAEAEA.toInt(); style = Paint.Style.FILL },
                grandTotalRowBg = Paint().apply { color = 0xFFD4D4D4.toInt(); style = Paint.Style.FILL },
                zebraBg = Paint().apply { color = 0xFFF3F3F3.toInt(); style = Paint.Style.FILL },
                borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF262626.toInt()
                    style = Paint.Style.STROKE
                    strokeWidth = 0.75f
                },
                hairlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF737373.toInt()
                    style = Paint.Style.STROKE
                    strokeWidth = 0.55f
                },
                thickBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF000000.toInt()
                    style = Paint.Style.STROKE
                    strokeWidth = 1.25f
                }
            )
        }
        return DrawStyle(
            ink = 0xFFF5F5F5.toInt(),
            mutedInk = 0xFFD4D4D4.toInt(),
            boyInk = 0xFFE5E5E5.toInt(),
            girlInk = 0xFFE5E5E5.toInt(),
            emeraldInk = 0xFFFFFFFF.toInt(),
            roseInk = 0xFFFFFFFF.toInt(),
            tealInk = 0xFFFFFFFF.toInt(),
            headerBg = Paint().apply { color = 0xFF262626.toInt(); style = Paint.Style.FILL },
            subHeaderBg = Paint().apply { color = 0xFF1F1F1F.toInt(); style = Paint.Style.FILL },
            kpiBg = Paint().apply { color = 0xFF171717.toInt(); style = Paint.Style.FILL },
            mintHeaderBg = Paint().apply { color = 0xFF2A2A2A.toInt(); style = Paint.Style.FILL },
            grandBg = Paint().apply { color = 0xFF262626.toInt(); style = Paint.Style.FILL },
            grandTotalRowBg = Paint().apply { color = 0xFF383838.toInt(); style = Paint.Style.FILL },
            zebraBg = Paint().apply { color = 0xFF202020.toInt(); style = Paint.Style.FILL },
            borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFA3A3A3.toInt()
                style = Paint.Style.STROKE
                strokeWidth = 0.75f
            },
            hairlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF525252.toInt()
                style = Paint.Style.STROKE
                strokeWidth = 0.55f
            },
            thickBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFE5E5E5.toInt()
                style = Paint.Style.STROKE
                strokeWidth = 1.15f
            }
        )
    }

    fun pageCount(payload: AttendancePdfPayload): Int =
        if (payload.includeDailyBreakdownPage && payload.summary.dailySummaries.isNotEmpty()) 2 else 1

    fun renderPageBitmap(
        ctx: Context?,
        payload: AttendancePdfPayload,
        pageIndex: Int,
        scale: Float = 2.6f,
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

    fun write(
        ctx: Context,
        payload: AttendancePdfPayload,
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
        payload: AttendancePdfPayload,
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
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4.asPortrait())
                .build()
        )
    }

    private fun drawPage(
        ctx: Context?,
        c: Canvas,
        payload: AttendancePdfPayload,
        pageIndex: Int,
        darkPreview: Boolean
    ) {
        if (pageIndex == 0) {
            drawPage1MonthlyReport(ctx, c, payload, darkPreview)
        } else {
            drawPage2DailyBreakdown(ctx, c, payload, darkPreview)
        }
    }

    private fun drawPage1MonthlyReport(
        ctx: Context?,
        c: Canvas,
        payload: AttendancePdfPayload,
        darkPreview: Boolean
    ) {
        val style = styleFor(darkPreview)
        val bnFont = payload.settings.pdfFont.ifBlank { "noto_serif" }
        val enFont = payload.settings.pdfEnglishFont.ifBlank { "times_new_roman" }
        val sum = payload.summary

        val marginX = 28f
        val contentW = PAGE_W - marginX * 2f
        var y = 26f

        val schoolName = payload.settings.school.trim().ifBlank { "সরকারি প্রাথমিক বিদ্যালয়" }
        drawText(
            ctx, c, schoolName,
            marginX, y, contentW, 18f, 13.5f, bold = true, color = style.ink,
            align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont
        )
        y += 18f

        val firstSt = payload.students.firstOrNull()
        val upazila = firstSt?.upazila?.trim().orEmpty().ifBlank { DEFAULT_UPAZILA }
        val district = firstSt?.district?.trim().orEmpty().ifBlank { DEFAULT_DISTRICT }
        drawText(
            ctx, c, "উপজেলা: $upazila  |  জেলা: $district",
            marginX, y, contentW, 13f, 8.6f, bold = false, color = style.mutedInk,
            align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont
        )
        y += 15f

        drawText(
            ctx, c, "মাসিক শিক্ষার্থী হাজিরা প্রতিবেদন (${sum.monthTitleBn})",
            marginX, y, contentW, 16f, 11.2f, bold = true, color = style.tealInk,
            align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont
        )
        y += 20f

        // 4 Top KPI cards
        val kpiGap = 8f
        val kpiW = (contentW - kpiGap * 3f) / 4f
        val kpiH = 40f
        val kpiItems = listOf(
            Triple("কার্যদিবস", "${AttendanceEngine.formatCountBn(sum.workingDays)} দিন", style.ink),
            Triple("মোট শিক্ষার্থী", "${AttendanceEngine.formatCountBn(sum.totalEnrolled.total)} জন", style.ink),
            Triple("গড় উপস্থিতি", "${AttendanceEngine.formatDecimal1Bn(sum.avgPresent.total)} জন", style.ink),
            Triple("মাসিক গড় হার", AttendanceEngine.formatPercentBn(sum.avgRatePct.totalPct), style.boyInk)
        )
        kpiItems.forEachIndexed { idx, (label, value, valColor) ->
            val kx = marginX + idx * (kpiW + kpiGap)
            val rect = RectF(kx, y, kx + kpiW, y + kpiH)
            c.drawRoundRect(rect, 5f, 5f, style.kpiBg)
            c.drawRoundRect(rect, 5f, 5f, style.borderPaint)
            drawText(
                ctx, c, label, kx + 4f, y + 5f, kpiW - 8f, 12f, 7.6f,
                bold = false, color = style.mutedInk, align = Paint.Align.CENTER,
                bnFont = bnFont, enFont = enFont
            )
            drawText(
                ctx, c, value, kx + 4f, y + 18f, kpiW - 8f, 16f, 10.2f,
                bold = true, color = valColor, align = Paint.Align.CENTER,
                bnFont = bnFont, enFont = enFont
            )
        }
        y += kpiH + 12f

        // Main table container
        val tableTop = y
        val titleStripH = 22f
        c.drawRect(marginX, y, marginX + contentW, y + titleStripH, style.subHeaderBg)
        drawText(
            ctx, c, "মাসিক বিবরণী (${sum.monthTitleBn})",
            marginX + 8f, y, contentW * 0.65f, titleStripH, 9.5f,
            bold = true, color = style.ink, align = Paint.Align.LEFT,
            bnFont = bnFont, enFont = enFont
        )
        drawText(
            ctx, c, "শিক্ষাবর্ষ: ${payload.settings.year.ifBlank { bn(sum.year.toString()) }}",
            marginX + contentW * 0.65f, y, contentW * 0.35f - 8f, titleStripH, 8.2f,
            bold = false, color = style.tealInk, align = Paint.Align.RIGHT,
            bnFont = bnFont, enFont = enFont
        )
        y += titleStripH

        // 6 columns: শ্রেণি | ধরন | ভর্তি | মোট উপস্থিতি | গড় উপস্থিতি | গড় হার (%)
        val colW = floatArrayOf(
            contentW * 0.24f,
            contentW * 0.14f,
            contentW * 0.13f,
            contentW * 0.17f,
            contentW * 0.16f,
            contentW * 0.16f
        )
        val hdrH = 26f
        c.drawRect(marginX, y, marginX + contentW, y + hdrH, style.mintHeaderBg)
        val headers = listOf("শ্রেণি", "ধরন", "ভর্তি", "মোট উপস্থিতি", "গড় উপস্থিতি", "গড় হার\n(%)")
        var cx = marginX
        headers.forEachIndexed { idx, h ->
            c.drawRect(cx, y, cx + colW[idx], y + hdrH, style.hairlinePaint)
            drawText(
                ctx, c, h, cx, y, colW[idx], hdrH, 8.4f,
                bold = true, color = style.ink, align = Paint.Align.CENTER,
                bnFont = bnFont, enFont = enFont
            )
            cx += colW[idx]
        }
        y += hdrH

        val availForRows = (PAGE_H - 72f) - y
        val totalBlockCount = sum.classRows.size + 1 // +1 for সর্বমোট
        val subRowH = (availForRows / (totalBlockCount * 3f)).coerceIn(13.5f, 20.5f)
        val blockH = subRowH * 3f

        sum.classRows.forEach { cr ->
            // Class merged cell on left
            c.drawRect(marginX, y, marginX + colW[0], y + blockH, style.hairlinePaint)
            drawText(
                ctx, c, cr.bucket.labelBn, marginX + 2f, y, colW[0] - 4f, blockH, 8.4f,
                bold = true, color = style.ink, align = Paint.Align.CENTER,
                bnFont = bnFont, enFont = enFont
            )

            val subRows = listOf(
                Triple(
                    "ছাত্র",
                    style.boyInk,
                    listOf(
                        AttendanceEngine.formatCountBn(cr.enrolled.boys),
                        AttendanceEngine.formatCountBn(cr.totalPresent.boys),
                        AttendanceEngine.formatDecimal1Bn(cr.avgPresent.boys),
                        AttendanceEngine.formatPercentBn(cr.ratePct.boysPct)
                    )
                ),
                Triple(
                    "ছাত্রী",
                    style.girlInk,
                    listOf(
                        AttendanceEngine.formatCountBn(cr.enrolled.girls),
                        AttendanceEngine.formatCountBn(cr.totalPresent.girls),
                        AttendanceEngine.formatDecimal1Bn(cr.avgPresent.girls),
                        AttendanceEngine.formatPercentBn(cr.ratePct.girlsPct)
                    )
                ),
                Triple(
                    "মোট",
                    style.ink,
                    listOf(
                        AttendanceEngine.formatCountBn(cr.enrolled.total),
                        AttendanceEngine.formatCountBn(cr.totalPresent.total),
                        AttendanceEngine.formatDecimal1Bn(cr.avgPresent.total),
                        AttendanceEngine.formatPercentBn(cr.ratePct.totalPct)
                    )
                )
            )

            subRows.forEachIndexed { sIdx, (typeLabel, typeColor, vals) ->
                val sy = y + sIdx * subRowH
                val isTotal = sIdx == 2
                if (isTotal) {
                    c.drawRect(marginX + colW[0], sy, marginX + contentW, sy + subRowH, style.zebraBg)
                }
                var sx = marginX + colW[0]
                c.drawRect(sx, sy, sx + colW[1], sy + subRowH, style.hairlinePaint)
                drawText(
                    ctx, c, typeLabel, sx, sy, colW[1], subRowH, 8.0f,
                    bold = isTotal, color = typeColor, align = Paint.Align.CENTER,
                    bnFont = bnFont, enFont = enFont
                )
                sx += colW[1]

                vals.forEachIndexed { vIdx, txt ->
                    val cIdx = vIdx + 2
                    val cellColor = if (isTotal && vIdx == 3) style.emeraldInk else style.ink
                    c.drawRect(sx, sy, sx + colW[cIdx], sy + subRowH, style.hairlinePaint)
                    drawText(
                        ctx, c, txt, sx, sy, colW[cIdx], subRowH, 8.1f,
                        bold = isTotal, color = cellColor, align = Paint.Align.CENTER,
                        bnFont = bnFont, enFont = enFont
                    )
                    sx += colW[cIdx]
                }
            }

            c.drawLine(marginX, y + blockH, marginX + contentW, y + blockH, style.borderPaint)
            y += blockH
        }

        // Grand total block ("সর্বমোট")
        c.drawRect(marginX, y, marginX + contentW, y + blockH, style.grandBg)
        c.drawRect(marginX, y + subRowH * 2f, marginX + contentW, y + blockH, style.grandTotalRowBg)

        c.drawRect(marginX, y, marginX + colW[0], y + blockH, style.hairlinePaint)
        drawText(
            ctx, c, "সর্বমোট", marginX + 2f, y, colW[0] - 4f, blockH, 9.0f,
            bold = true, color = style.roseInk, align = Paint.Align.CENTER,
            bnFont = bnFont, enFont = enFont
        )

        val grandSubRows = listOf(
            Triple(
                "ছাত্র",
                style.boyInk,
                listOf(
                    AttendanceEngine.formatCountBn(sum.totalEnrolled.boys),
                    AttendanceEngine.formatCountBn(sum.totalPresentSum.boys),
                    AttendanceEngine.formatDecimal1Bn(sum.avgPresent.boys),
                    AttendanceEngine.formatPercentBn(sum.avgRatePct.boysPct)
                )
            ),
            Triple(
                "ছাত্রী",
                style.girlInk,
                listOf(
                    AttendanceEngine.formatCountBn(sum.totalEnrolled.girls),
                    AttendanceEngine.formatCountBn(sum.totalPresentSum.girls),
                    AttendanceEngine.formatDecimal1Bn(sum.avgPresent.girls),
                    AttendanceEngine.formatPercentBn(sum.avgRatePct.girlsPct)
                )
            ),
            Triple(
                "মোট",
                style.roseInk,
                listOf(
                    AttendanceEngine.formatCountBn(sum.totalEnrolled.total),
                    AttendanceEngine.formatCountBn(sum.totalPresentSum.total),
                    AttendanceEngine.formatDecimal1Bn(sum.avgPresent.total),
                    AttendanceEngine.formatPercentBn(sum.avgRatePct.totalPct)
                )
            )
        )

        grandSubRows.forEachIndexed { sIdx, (typeLabel, typeColor, vals) ->
            val sy = y + sIdx * subRowH
            val isTotal = sIdx == 2
            var sx = marginX + colW[0]
            c.drawRect(sx, sy, sx + colW[1], sy + subRowH, style.hairlinePaint)
            drawText(
                ctx, c, typeLabel, sx, sy, colW[1], subRowH, 8.2f,
                bold = isTotal, color = typeColor, align = Paint.Align.CENTER,
                bnFont = bnFont, enFont = enFont
            )
            sx += colW[1]
            vals.forEachIndexed { vIdx, txt ->
                val cIdx = vIdx + 2
                val cellColor = if (isTotal) style.roseInk else style.ink
                c.drawRect(sx, sy, sx + colW[cIdx], sy + subRowH, style.hairlinePaint)
                drawText(
                    ctx, c, txt, sx, sy, colW[cIdx], subRowH, 8.3f,
                    bold = true, color = cellColor, align = Paint.Align.CENTER,
                    bnFont = bnFont, enFont = enFont
                )
                sx += colW[cIdx]
            }
        }
        y += blockH

        c.drawRect(marginX, tableTop, marginX + contentW, y, style.thickBorderPaint)

        // Footer signatures
        val sigY = max(y + 24f, PAGE_H - 52f)
        val sigW = 160f
        c.drawLine(marginX + 12f, sigY, marginX + 12f + sigW, sigY, style.borderPaint)
        drawText(
            ctx, c, "দায়িত্বপ্রাপ্ত শিক্ষকের স্বাক্ষর",
            marginX + 12f, sigY + 3f, sigW, 14f, 8.0f,
            bold = false, color = style.mutedInk, align = Paint.Align.CENTER,
            bnFont = bnFont, enFont = enFont
        )

        val hmX = PAGE_W - marginX - 12f - sigW
        c.drawLine(hmX, sigY, hmX + sigW, sigY, style.borderPaint)
        drawText(
            ctx, c, "প্রধান শিক্ষকের স্বাক্ষর ও সিল",
            hmX, sigY + 3f, sigW, 14f, 8.0f,
            bold = false, color = style.mutedInk, align = Paint.Align.CENTER,
            bnFont = bnFont, enFont = enFont
        )
    }

    private fun drawPage2DailyBreakdown(
        ctx: Context?,
        c: Canvas,
        payload: AttendancePdfPayload,
        darkPreview: Boolean
    ) {
        val style = styleFor(darkPreview)
        val bnFont = payload.settings.pdfFont.ifBlank { "noto_serif" }
        val enFont = payload.settings.pdfEnglishFont.ifBlank { "times_new_roman" }
        val sum = payload.summary

        val marginX = 28f
        val contentW = PAGE_W - marginX * 2f
        var y = 26f

        drawText(
            ctx, c, "তারিখভিত্তিক দৈনিক হাজিরা সারসংক্ষেপ — ${sum.monthTitleBn}",
            marginX, y, contentW, 16f, 11.2f, bold = true, color = style.ink,
            align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont
        )
        y += 17f
        drawText(
            ctx, c, payload.settings.school.trim().ifBlank { "সরকারি প্রাথমিক বিদ্যালয়" },
            marginX, y, contentW, 13f, 8.6f, bold = false, color = style.mutedInk,
            align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont
        )
        y += 18f

        val colW = floatArrayOf(
            contentW * 0.08f, // ক্রম
            contentW * 0.18f, // তারিখ
            contentW * 0.11f, // বার
            contentW * 0.13f, // এন্ট্রি শ্রেণি
            contentW * 0.11f, // মোট ভর্তি
            contentW * 0.10f, // ছাত্র
            contentW * 0.10f, // ছাত্রী
            contentW * 0.10f, // মোট উপস্থিতি
            contentW * 0.09f  // হার (%)
        )
        val headers = listOf("ক্রম", "তারিখ", "বার", "শ্রেণি", "ভর্তি", "ছাত্র", "ছাত্রী", "মোট", "হার (%)")
        val hdrH = 22f
        val tableTop = y
        c.drawRect(marginX, y, marginX + contentW, y + hdrH, style.mintHeaderBg)
        var cx = marginX
        headers.forEachIndexed { idx, h ->
            c.drawRect(cx, y, cx + colW[idx], y + hdrH, style.hairlinePaint)
            drawText(
                ctx, c, h, cx, y, colW[idx], hdrH, 7.8f,
                bold = true, color = style.ink, align = Paint.Align.CENTER,
                bnFont = bnFont, enFont = enFont
            )
            cx += colW[idx]
        }
        y += hdrH

        val rowH = 18.5f
        val maxRows = ((PAGE_H - 64f - y) / rowH).toInt().coerceAtLeast(1)
        val rows = sum.dailySummaries.take(maxRows)

        rows.forEachIndexed { idx, d ->
            if (idx % 2 == 1) {
                c.drawRect(marginX, y, marginX + contentW, y + rowH, style.zebraBg)
            }
            val vals = listOf(
                AttendanceEngine.formatCountBn(idx + 1),
                d.dateLabelBn,
                d.weekdayBn,
                "${AttendanceEngine.formatCountBn(d.classesEnteredCount)}টি",
                AttendanceEngine.formatCountBn(d.enrolledTotal),
                AttendanceEngine.formatCountBn(d.present.boys),
                AttendanceEngine.formatCountBn(d.present.girls),
                AttendanceEngine.formatCountBn(d.present.total),
                AttendanceEngine.formatPercentBn(d.ratePct)
            )
            var rx = marginX
            vals.forEachIndexed { cIdx, txt ->
                c.drawRect(rx, y, rx + colW[cIdx], y + rowH, style.hairlinePaint)
                val clr = when (cIdx) {
                    5 -> style.boyInk
                    6 -> style.girlInk
                    7 -> style.ink
                    8 -> style.emeraldInk
                    else -> style.ink
                }
                drawText(
                    ctx, c, txt, rx, y, colW[cIdx], rowH, 7.9f,
                    bold = (cIdx == 7 || cIdx == 8), color = clr, align = Paint.Align.CENTER,
                    bnFont = bnFont, enFont = enFont
                )
                rx += colW[cIdx]
            }
            y += rowH
        }
        c.drawRect(marginX, tableTop, marginX + contentW, y, style.thickBorderPaint)

        if (sum.dailySummaries.size > maxRows) {
            drawText(
                ctx, c, "মোট ${AttendanceEngine.formatCountBn(sum.dailySummaries.size)} কর্মদিবসের মধ্যে প্রথম ${AttendanceEngine.formatCountBn(maxRows)}টি প্রদর্শিত",
                marginX, y + 6f, contentW, 13f, 7.5f, bold = false, color = style.mutedInk,
                align = Paint.Align.CENTER, bnFont = bnFont, enFont = enFont
            )
        }
    }

    private fun drawText(
        ctx: Context?,
        c: Canvas,
        text: String,
        l: Float,
        top: Float,
        w: Float,
        h: Float,
        size: Float,
        bold: Boolean,
        color: Int,
        align: Paint.Align,
        bnFont: String,
        enFont: String
    ) {
        if (text.isBlank()) return
        val padX = if (w <= 28f) 1.0f else 2.2f
        val availW = (w - padX * 2f).coerceAtLeast(4f)
        val availH = (h - 1.2f).coerceAtLeast(4f)
        val dp = PdfGen.dualPaint(ctx, size, bold, bnFont, enFont, color)
        val hasBreak = text.contains("\n")
        val canWrap = hasBreak || h >= 19f
        var lines = if (canWrap) wrapText(text, dp, availW) else listOf(text)

        while (dp.textSize > 4.4f) {
            val maxLineW = lines.maxOfOrNull { PdfGen.measureMixedText(it, dp) } ?: 0f
            val totalH = if (lines.size == 1) dp.textSize * 0.92f else lines.size * dp.textSize * 1.12f
            if (maxLineW <= availW && totalH <= availH) break
            dp.textSize = max(4.4f, dp.textSize - 0.25f)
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
