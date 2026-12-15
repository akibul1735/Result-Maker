package com.kgps.result

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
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

data class ChildSurveyRegisterPdfPayload(
    val surveyYear: Int,
    val items: List<SurveyResolvedItem>,
    val settings: Settings,
    val subtitleNote: String = "",
    val rowsPerPage: Int = 16,
    val padEmptyRowsToFullPage: Boolean = true
)

object ChildSurveyRegisterPdfGen {
    const val PAGE_W = 842
    const val PAGE_H = 595

    private data class DrawStyle(
        val ink: Int,
        val mutedInk: Int,
        val headerBg: Paint,
        val zebraBg: Paint,
        val borderPaint: Paint,
        val thickBorderPaint: Paint,
        val checkPaint: Paint
    )

    private fun styleFor(darkPreview: Boolean): DrawStyle {
        val pal = DocPreviewTheme.palette(darkPreview)
        return DrawStyle(
            ink = pal.inkPrimary,
            mutedInk = pal.inkMuted,
            headerBg = Paint().apply {
                color = if (darkPreview) pal.headerFill else Color.WHITE
                style = Paint.Style.FILL
            },
            zebraBg = Paint().apply {
                color = if (darkPreview) pal.zebraFill else Color.parseColor("#FAFAFA")
                style = Paint.Style.FILL
            },
            borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (darkPreview) pal.borderMedium else Color.BLACK
                style = Paint.Style.STROKE
                strokeWidth = 0.7f
            },
            thickBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (darkPreview) pal.borderStrong else Color.BLACK
                style = Paint.Style.STROKE
                strokeWidth = 1.05f
            },
            checkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.inkPrimary
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                strokeWidth = 1.55f
            }
        )
    }

    fun pageCount(payload: ChildSurveyRegisterPdfPayload): Int {
        val perPage = payload.rowsPerPage.coerceIn(1, 24)
        if (payload.items.isEmpty()) return 1
        return ((payload.items.size + perPage - 1) / perPage).coerceAtLeast(1)
    }

    fun renderPageBitmap(
        ctx: Context?,
        payload: ChildSurveyRegisterPdfPayload,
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
        payload: ChildSurveyRegisterPdfPayload,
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
        payload: ChildSurveyRegisterPdfPayload,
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
        payload: ChildSurveyRegisterPdfPayload,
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

    fun registerSpecialNeedsLabel(type: SurveySpecialNeedsType): String = when (type) {
        SurveySpecialNeedsType.NONE -> "না"
        SurveySpecialNeedsType.MILD_ELIGIBLE -> "হ্যাঁ (সহনশীল)"
        SurveySpecialNeedsType.SEVERE_INELIGIBLE -> "হ্যাঁ (তীব্র)"
    }

    private fun drawPage(
        ctx: Context?,
        c: Canvas,
        payload: ChildSurveyRegisterPdfPayload,
        pageIndex: Int,
        darkPreview: Boolean
    ) {
        val style = styleFor(darkPreview)
        val bnFont = payload.settings.pdfFont.ifBlank { "noto_serif" }
        val enFont = payload.settings.pdfEnglishFont.ifBlank { "times_new_roman" }
        val totalPages = pageCount(payload)
        val perPage = payload.rowsPerPage.coerceIn(1, 24)
        val startOffset = pageIndex * perPage
        val pageItems = payload.items.drop(startOffset).take(perPage)

        val marginX = 20f
        val tableW = PAGE_W - marginX * 2f

        val hasSub = payload.subtitleNote.isNotBlank()
        var curY = if (hasSub) 16f else 22f
        val titleText = "শিশু জরিপ-${bn(payload.surveyYear.toString())}"
        drawTextOnly(
            ctx = ctx,
            c = c,
            text = titleText,
            l = marginX,
            top = curY,
            w = tableW,
            h = 19f,
            size = 13.5f,
            bold = true,
            align = Paint.Align.CENTER,
            bnFont = bnFont,
            enFont = enFont,
            style = style
        )
        curY += 20f

        if (hasSub) {
            drawTextOnly(
                ctx = ctx,
                c = c,
                text = payload.subtitleNote,
                l = marginX,
                top = curY,
                w = tableW,
                h = 13f,
                size = 8.2f,
                bold = false,
                align = Paint.Align.CENTER,
                bnFont = bnFont,
                enFont = enFont,
                style = style,
                inkColor = style.mutedInk
            )
            curY += 15f
        } else {
            curY += 4f
        }

        // Exact 13-column layout matching shishu-jorip-2026 reference PDF
        val weights = floatArrayOf(
            0.036f, // 0: ক্র. নং
            0.115f, // 1: শিশুর নাম
            0.115f, // 2: পিতার নাম
            0.110f, // 3: মাতার নাম
            0.044f, // 4: বয়স
            0.038f, // 5: বালক
            0.038f, // 6: বালিকা
            0.048f, // 7: শ্রেণি
            0.145f, // 8: বিদ্যালয়ের নাম
            0.072f, // 9: বিশেষ চাহিদা সম্পন্ন কিনা
            0.074f, // 10: বিদ্যালয়ে নিয়মিত আসে কিনা
            0.095f, // 11: লেখাপড়া ছেড়ে দেওয়ার কারণ
            0.070f  // 12: মন্তব্য
        )
        val colWidths = FloatArray(weights.size) { idx -> tableW * weights[idx] }
        val colStarts = FloatArray(weights.size).apply {
            var acc = marginX
            for (i in indices) {
                this[i] = acc
                acc += colWidths[i]
            }
        }

        val headers = listOf(
            "ক্র.\nনং",
            "শিশুর নাম",
            "পিতার নাম",
            "মাতার নাম",
            "বয়স",
            "বালক",
            "বালিকা",
            "শ্রেণি",
            "বিদ্যালয়ের নাম",
            "বিশেষ\nচাহিদা\nসম্পন্ন\nকিনা",
            "বিদ্যালয়ে\nনিয়মিত\nআসে\nকিনা",
            "লেখাপড়া ছেড়ে\nদেওয়ার কারণ",
            "মন্তব্য"
        )

        val headerH = 52f
        val footerReserve = 22f
        val availRowsH = (PAGE_H - curY - headerH - footerReserve).coerceAtLeast(perPage * 18f)
        val rowH = (availRowsH / perPage.toFloat()).coerceIn(22f, 32f)

        // Draw Header Row
        c.drawRect(marginX, curY, marginX + tableW, curY + headerH, style.headerBg)
        headers.forEachIndexed { idx, label ->
            cell(
                ctx = ctx,
                c = c,
                text = label,
                l = colStarts[idx],
                top = curY,
                w = colWidths[idx],
                h = headerH,
                size = 8.4f,
                bold = true,
                align = Paint.Align.CENTER,
                bnFont = bnFont,
                enFont = enFont,
                style = style
            )
        }

        var ry = curY + headerH
        val rowsToDraw = if (payload.padEmptyRowsToFullPage) perPage else pageItems.size.coerceAtLeast(1)
        val ownSchoolFallback = payload.settings.school.trim()

        for (rIdx in 0 until rowsToDraw) {
            val item = pageItems.getOrNull(rIdx)
            if (rIdx % 2 == 1 && item != null) {
                c.drawRect(marginX, ry, marginX + tableW, ry + rowH, style.zebraBg)
            }

            if (item == null) {
                for (cIdx in colStarts.indices) {
                    c.drawRect(colStarts[cIdx], ry, colStarts[cIdx] + colWidths[cIdx], ry + rowH, style.borderPaint)
                }
            } else {
                val serial = bn((startOffset + rIdx + 1).toString())
                val ageTxt = item.resolvedAgeYears?.let { "${bn(it.toString())}+" }.orEmpty()
                val clsTxt = bn(
                    item.snapshot.classLabel.ifBlank {
                        when (item.snapshot.educationStatus) {
                            SurveyEducationStatus.NOT_ENROLLED -> "অভর্তি"
                            SurveyEducationStatus.DROPOUT -> "ঝরে পড়া"
                            else -> ""
                        }
                    }
                )
                val instTxt = item.snapshot.institutionName.ifBlank {
                    if (item.snapshot.educationStatus == SurveyEducationStatus.OWN_SCHOOL) ownSchoolFallback else ""
                }
                val specialTxt = registerSpecialNeedsLabel(item.child.specialNeeds)
                val regularTxt = item.snapshot.attendsRegularly.trim()
                val dropoutTxt = item.snapshot.dropoutReason.trim()
                val remarksTxt = item.snapshot.remarks.trim()

                val cellTexts = arrayOf(
                    serial,
                    item.child.name,
                    item.child.fatherName,
                    item.child.motherName,
                    ageTxt,
                    "",
                    "",
                    clsTxt,
                    instTxt,
                    specialTxt,
                    regularTxt,
                    dropoutTxt,
                    remarksTxt
                )
                val aligns = arrayOf(
                    Paint.Align.CENTER,
                    Paint.Align.LEFT,
                    Paint.Align.LEFT,
                    Paint.Align.LEFT,
                    Paint.Align.CENTER,
                    Paint.Align.CENTER,
                    Paint.Align.CENTER,
                    Paint.Align.CENTER,
                    Paint.Align.LEFT,
                    Paint.Align.CENTER,
                    Paint.Align.CENTER,
                    Paint.Align.LEFT,
                    Paint.Align.LEFT
                )

                for (cIdx in colStarts.indices) {
                    cell(
                        ctx = ctx,
                        c = c,
                        text = cellTexts[cIdx],
                        l = colStarts[cIdx],
                        top = ry,
                        w = colWidths[cIdx],
                        h = rowH,
                        size = if (cIdx in listOf(1, 2, 3, 8)) 7.8f else 7.5f,
                        bold = false,
                        align = aligns[cIdx],
                        bnFont = bnFont,
                        enFont = enFont,
                        style = style
                    )
                }

                // Draw vector checkmark in বালক (5) or বালিকা (6)
                when (item.child.gender) {
                    SurveyGender.BOY -> drawCheckmark(
                        c = c,
                        cx = colStarts[5] + colWidths[5] / 2f,
                        cy = ry + rowH / 2f,
                        size = 9.5f,
                        paint = style.checkPaint
                    )
                    SurveyGender.GIRL -> drawCheckmark(
                        c = c,
                        cx = colStarts[6] + colWidths[6] / 2f,
                        cy = ry + rowH / 2f,
                        size = 9.5f,
                        paint = style.checkPaint
                    )
                    else -> Unit
                }
            }
            ry += rowH
        }

        // Crisp outer border
        c.drawRect(marginX, curY, marginX + tableW, ry, style.thickBorderPaint)

        // Subtle footer info & page count
        val footerY = ry + 3f
        val footerH = (PAGE_H - footerY - 2f).coerceAtLeast(10f)
        if (payload.items.isNotEmpty()) {
            drawTextOnly(
                ctx = ctx,
                c = c,
                text = "মোট তালিকাবদ্ধ শিশু: ${bn(payload.items.size.toString())} জন",
                l = marginX,
                top = footerY,
                w = tableW * 0.6f,
                h = footerH,
                size = 7.4f,
                bold = false,
                align = Paint.Align.LEFT,
                bnFont = bnFont,
                enFont = enFont,
                style = style,
                inkColor = style.mutedInk
            )
        }
        if (totalPages > 1 || payload.items.isNotEmpty()) {
            drawTextOnly(
                ctx = ctx,
                c = c,
                text = "পৃষ্ঠা ${bn((pageIndex + 1).toString())} / ${bn(totalPages.toString())}",
                l = marginX + tableW * 0.6f,
                top = footerY,
                w = tableW * 0.4f,
                h = footerH,
                size = 7.4f,
                bold = false,
                align = Paint.Align.RIGHT,
                bnFont = bnFont,
                enFont = enFont,
                style = style,
                inkColor = style.mutedInk
            )
        }
    }

    private fun drawCheckmark(c: Canvas, cx: Float, cy: Float, size: Float, paint: Paint) {
        val path = Path().apply {
            moveTo(cx - size * 0.42f, cy + size * 0.04f)
            lineTo(cx - size * 0.10f, cy + size * 0.38f)
            lineTo(cx + size * 0.46f, cy - size * 0.36f)
        }
        c.drawPath(path, paint)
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
        style: DrawStyle,
        inkColor: Int = style.ink
    ) {
        if (text.isBlank()) return
        val padX = if (w <= 32f) 1.5f else 3.0f
        val availW = (w - padX * 2f).coerceAtLeast(4f)
        val availH = (h - 2.0f).coerceAtLeast(4f)
        val dp = PdfGen.dualPaint(ctx, size, bold, bnFont, enFont, inkColor)

        val hasBreak = text.contains("\n")
        val canWrap = hasBreak || h >= 20f
        var lines = if (canWrap) wrapText(text, dp, availW) else listOf(text)

        while (dp.textSize > 4.6f) {
            val maxLineW = lines.maxOfOrNull { PdfGen.measureMixedText(it, dp) } ?: 0f
            val totalH = if (lines.size == 1) dp.textSize * 0.95f else lines.size * dp.textSize * 1.15f
            if (maxLineW <= availW && totalH <= availH) break
            dp.textSize = max(4.6f, dp.textSize - 0.25f)
            if (canWrap) lines = wrapText(text, dp, availW)
        }

        val lh = dp.textSize * 1.15f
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
        c.clipRect(RectF(l + 0.4f, top + 0.4f, l + w - 0.4f, top + h - 0.4f))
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
