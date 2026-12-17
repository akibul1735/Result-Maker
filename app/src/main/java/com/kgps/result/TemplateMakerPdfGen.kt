package com.kgps.result

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import androidx.core.graphics.ColorUtils
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.min

object TemplateMakerPdfGen {

    private val bundledAssetCache = ConcurrentHashMap<String, Bitmap>()

    private data class LoadedAsset(
        val bitmap: Bitmap,
        val shouldRecycle: Boolean,
        val isLineArt: Boolean
    )

    private fun makeStrokePaint(color: Int, width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = width
    }

    private fun makeFillPaint(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }

    private fun TemplateAlign.toPaintAlign(): Paint.Align = when (this) {
        TemplateAlign.LEFT -> Paint.Align.LEFT
        TemplateAlign.CENTER -> Paint.Align.CENTER
        TemplateAlign.RIGHT -> Paint.Align.RIGHT
    }

    fun renderPageBitmap(
        ctx: Context,
        doc: TemplateDocumentSpec,
        pageIndex: Int,
        scale: Float = 2.4f,
        darkPreview: Boolean = false
    ): Bitmap {
        val pal = DocPreviewTheme.palette(darkPreview)
        val w = doc.pageWidthPt.toFloat()
        val h = doc.pageHeightPt.toFloat()
        val maxDim = 3072f
        val clampRatio = minOf(1f, maxDim / (w * scale), maxDim / (h * scale))
        val effScale = (scale * clampRatio).coerceAtLeast(1f)
        val bmp = Bitmap.createBitmap(
            (w * effScale).toInt().coerceAtLeast(1),
            (h * effScale).toInt().coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(bmp)
        canvas.drawColor(pal.paperBg)
        canvas.scale(effScale, effScale)
        drawPage(ctx, canvas, doc, pageIndex.coerceIn(0, (doc.pages.size - 1).coerceAtLeast(0)), darkPreview)
        return bmp
    }

    fun renderPageRegionBitmap(
        ctx: Context,
        doc: TemplateDocumentSpec,
        pageIndex: Int,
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

        val pageW = doc.pageWidthPt.toFloat()
        val pageH = doc.pageHeightPt.toFloat()
        val srcX = u0 * pageW
        val srcY = v0 * pageH
        val srcW = (u1 - u0) * pageW
        val srcH = (v1 - v0) * pageH

        val rawW = (srcW * scale).toInt().coerceAtLeast(1)
        val rawH = (srcH * scale).toInt().coerceAtLeast(1)
        val clampRatio = minOf(1f, 3072f / rawW.toFloat(), 3072f / rawH.toFloat())
        val effScale = (scale * clampRatio).coerceAtLeast(1f)

        val bmp = Bitmap.createBitmap(
            (srcW * effScale).toInt().coerceAtLeast(1),
            (srcH * effScale).toInt().coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(bmp)
        canvas.drawColor(pal.paperBg)
        canvas.scale(effScale, effScale)
        canvas.translate(-srcX, -srcY)
        canvas.clipRect(srcX, srcY, srcX + srcW, srcY + srcH)
        drawPage(ctx, canvas, doc, pageIndex.coerceIn(0, (doc.pages.size - 1).coerceAtLeast(0)), darkPreview)
        return bmp
    }

    fun write(ctx: Context, doc: TemplateDocumentSpec, out: OutputStream) {
        val pdf = PdfDocument()
        try {
            val pages = doc.pages.ifEmpty {
                listOf(TemplatePageSlice(0, 1, 0, 0, includeHeader = true, includeTotals = false, includeClosingAndSignatures = true))
            }
            pages.forEachIndexed { idx, _ ->
                val page = pdf.startPage(
                    PdfDocument.PageInfo.Builder(doc.pageWidthPt, doc.pageHeightPt, idx + 1).create()
                )
                page.canvas.drawColor(Color.WHITE)
                drawPage(ctx, page.canvas, doc, idx, darkPreview = false)
                pdf.finishPage(page)
            }
            pdf.writeTo(out)
        } finally {
            pdf.close()
        }
    }

    fun print(ctx: Context, doc: TemplateDocumentSpec, jobName: String) {
        val printManager = ctx.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val pageCount = doc.pages.size.coerceAtLeast(1)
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
                    .setPageCount(pageCount)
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
                        write(ctx, doc, out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        val baseMedia = when (doc.template.pageSize) {
            TemplatePageSize.A4 -> PrintAttributes.MediaSize.ISO_A4
            TemplatePageSize.LEGAL -> PrintAttributes.MediaSize.NA_LEGAL
        }
        val oriented = if (doc.template.orientation == TemplateOrientation.LANDSCAPE) {
            baseMedia.asLandscape()
        } else {
            baseMedia.asPortrait()
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().setMediaSize(oriented).build())
    }

    private fun loadBundledAsset(ctx: Context, path: String): Bitmap? {
        bundledAssetCache[path]?.takeIf { !it.isRecycled }?.let { return it }
        return runCatching {
            ctx.assets.open(path).use { BitmapFactory.decodeStream(it) }
        }.getOrNull()?.also { bundledAssetCache[path] = it }
    }

    private fun loadHeaderAsset(ctx: Context?, asset: ResultSummaryHeaderAsset, isLogoBw: Boolean): LoadedAsset? {
        if (ctx == null) return null
        return when (asset) {
            ResultSummaryHeaderAsset.GOVT_SEAL ->
                loadBundledAsset(ctx, "testimonial/govt_seal.png")?.let { LoadedAsset(it, false, false) }
            ResultSummaryHeaderAsset.DPE_LOGO ->
                PdfGen.resolveLogoBitmap(ctx, if (isLogoBw) "simple" else "color")?.let { LoadedAsset(it, false, isLogoBw) }
            ResultSummaryHeaderAsset.CUSTOM_SEAL ->
                ResultSummaryLocalStore.loadCustomSealBitmap(ctx)?.let { LoadedAsset(it, true, false) }
            ResultSummaryHeaderAsset.HUB_WATERMARK ->
                SignatureHubStore.loadSingleTermWatermarkBitmap(ctx)?.let { LoadedAsset(it, true, false) }
        }
    }

    private fun drawPage(
        ctx: Context?,
        c: Canvas,
        doc: TemplateDocumentSpec,
        pageIndex: Int,
        darkPreview: Boolean
    ) {
        val t = doc.template
        val slice = doc.pages.getOrNull(pageIndex) ?: return
        val pal = DocPreviewTheme.palette(darkPreview)
        val isBw = t.colorMode == ResultSummaryColorMode.BW
        val isLogoBw = t.logoColorMode == ResultSummaryLogoColorMode.BW

        val customAccentLight = runCatching {
            if (!isBw && t.accentHex.matches(Regex("^#[0-9A-Fa-f]{6}$"))) Color.parseColor(t.accentHex) else null
        }.getOrNull()
        val inkPrimary = if (isBw && !darkPreview) Color.BLACK else pal.inkPrimary
        val inkSecondary = if (isBw && !darkPreview) 0xFF1F2937.toInt() else pal.inkSecondary
        val accentColor = when {
            isBw -> pal.inkBlack
            customAccentLight != null -> DocPreviewTheme.adaptInkColor(customAccentLight, darkPreview)
            else -> pal.tealDark
        }
        val headerBgColor = when {
            isBw -> pal.headerFill
            customAccentLight != null -> DocPreviewTheme.adaptSurfaceFill(ColorUtils.setAlphaComponent(customAccentLight, 34), darkPreview)
            else -> pal.headerFill
        }
        val subHeaderBgColor = when {
            isBw -> pal.subHeaderFill
            customAccentLight != null -> DocPreviewTheme.adaptSurfaceFill(ColorUtils.setAlphaComponent(customAccentLight, 20), darkPreview)
            else -> pal.subHeaderFill
        }
        val borderColor = if (isBw && !darkPreview) Color.BLACK else pal.borderStrong
        val innerBorderColor = if (isBw && !darkPreview) 0xFF222222.toInt() else pal.borderMedium

        val left = t.safeMarginLeftPt
        val right = doc.pageWidthPt - t.safeMarginRightPt
        val contentW = (right - left).coerceAtLeast(120f)
        val top = t.safeMarginTopPt
        val footerReserve = if (t.showFooter || t.showPageNumbers) 18f else 0f
        val bottomLimit = doc.pageHeightPt - t.safeMarginBottomPt - footerReserve

        if (t.showPageBorder) {
            val pad = 8f
            c.drawRect(
                (left - pad).coerceAtLeast(10f),
                (top - pad).coerceAtLeast(10f),
                (right + pad).coerceAtMost(doc.pageWidthPt - 10f),
                (doc.pageHeightPt - t.safeMarginBottomPt + pad).coerceAtMost(doc.pageHeightPt - 10f),
                makeStrokePaint(borderColor, 0.9f)
            )
        }

        val leftLogo = if (slice.includeHeader && t.showHeader && t.showLeftLogo) loadHeaderAsset(ctx, t.leftLogoAsset, isLogoBw) else null
        val rightLogo = if (slice.includeHeader && t.showHeader && t.showRightLogo) loadHeaderAsset(ctx, t.rightLogoAsset, isLogoBw) else null
        val sigBmp = if (slice.includeClosingAndSignatures && t.showSignatures && doc.signatureSlots.any { it.useHeadSignatureImage } && ctx != null) {
            if (SignatureHubStore.hasHeadmasterSignature(ctx)) SignatureHubStore.loadHeadmasterSignatureBitmap(ctx) else null
        } else null

        try {
            var y = top

            // 1. Header Band + Logos + Pad Divider
            if (slice.includeHeader && t.showHeader) {
                val logoSize = t.safeLogoSizePt
                val sidePad = if (leftLogo != null || rightLogo != null) logoSize + 10f else 0f
                val textLeft = left + sidePad
                val textRight = right - sidePad
                val textW = (textRight - textLeft).coerceAtLeast(80f)

                val measuredLines = doc.headerLines.mapIndexed { idx, line ->
                    val dp = PdfGen.dualPaint(
                        ctx,
                        line.fontPt.coerceIn(7f, 22f),
                        line.bold,
                        doc.bnFontId,
                        doc.enFontId,
                        if (idx == 0 && !isBw) accentColor else inkPrimary
                    )
                    val wrapped = wrapToLines(line.text, dp, textW, maxLines = 2)
                    if (wrapped.size == 1) {
                        PdfGen.shrinkMixedToFit(dp, wrapped[0], textW, step = 0.25f, minSize = 7f)
                    }
                    Triple(line, dp, wrapped)
                }
                val textBlockH = measuredLines.sumOf { (line, dp, wrapped) ->
                    (wrapped.size * lineHeightFor(dp, 1.18f) + line.spaceAfterPt.coerceIn(0f, 24f)).toDouble()
                }.toFloat()
                val bandH = max(textBlockH, if (leftLogo != null || rightLogo != null) logoSize else 0f)

                if (leftLogo != null) {
                    val cf = if (leftLogo.isLineArt) DocPreviewTheme.resolveLineArtFilter(darkPreview, isLogoBw)
                    else DocPreviewTheme.resolveColorAssetFilter(darkPreview, isLogoBw)
                    drawFittedBitmap(c, leftLogo.bitmap, left, y + (bandH - logoSize) / 2f, logoSize, logoSize, cf)
                }
                if (rightLogo != null) {
                    val cf = if (rightLogo.isLineArt) DocPreviewTheme.resolveLineArtFilter(darkPreview, isLogoBw)
                    else DocPreviewTheme.resolveColorAssetFilter(darkPreview, isLogoBw)
                    drawFittedBitmap(c, rightLogo.bitmap, right - logoSize, y + (bandH - logoSize) / 2f, logoSize, logoSize, cf)
                }

                var ly = y + (bandH - textBlockH) / 2f
                measuredLines.forEach { (line, dp, wrapped) ->
                    val lh = lineHeightFor(dp, 1.18f)
                    val align = line.align.toPaintAlign()
                    val x = when (align) {
                        Paint.Align.LEFT -> textLeft
                        Paint.Align.CENTER -> (textLeft + textRight) / 2f
                        Paint.Align.RIGHT -> textRight
                    }
                    wrapped.forEach { wLine ->
                        val baseline = ly + baselineOffsetInBand(dp, lh)
                        PdfGen.drawMixedText(c, wLine, x, baseline, dp, align)
                        if (line.underline) {
                            drawUnderline(c, wLine, x, baseline + 2f, dp, align, dp.bn.color)
                        }
                        ly += lh
                    }
                    ly += line.spaceAfterPt.coerceIn(0f, 24f)
                }

                y += bandH
                if (t.showPadDivider) {
                    y += 4f
                    val ruleColor = pal.inkBlack
                    when (t.padDividerStyle) {
                        ResultSummaryPadLineStyle.DOUBLE -> {
                            c.drawLine(left, y, right, y, makeStrokePaint(ruleColor, 1.5f))
                            c.drawLine(left, y + 2.8f, right, y + 2.8f, makeStrokePaint(ruleColor, 0.7f))
                            y += 3.2f
                        }
                        ResultSummaryPadLineStyle.SINGLE -> {
                            c.drawLine(left, y, right, y, makeStrokePaint(ruleColor, 0.9f))
                            y += 1.0f
                        }
                        ResultSummaryPadLineStyle.THICK -> {
                            c.drawLine(left, y, right, y, makeStrokePaint(ruleColor, 2.0f))
                            y += 2.2f
                        }
                    }
                }
                y += t.safePadDividerGapBelowPt
            }

            // 2. Title Lines
            if (slice.includeHeader && doc.titleLines.isNotEmpty()) {
                doc.titleLines.forEach { line ->
                    val dp = PdfGen.dualPaint(ctx, line.fontPt.coerceIn(7f, 20f), line.bold, doc.bnFontId, doc.enFontId, inkPrimary)
                    val wrapped = wrapToLines(line.text, dp, contentW, maxLines = 2)
                    val lh = lineHeightFor(dp, 1.2f)
                    val align = line.align.toPaintAlign()
                    val x = alignX(left, right, align)
                    wrapped.forEach { wLine ->
                        val baseline = y + baselineOffsetInBand(dp, lh)
                        PdfGen.drawMixedText(c, wLine, x, baseline, dp, align)
                        if (line.underline) drawUnderline(c, wLine, x, baseline + 2f, dp, align, inkPrimary)
                        y += lh
                    }
                    y += line.spaceAfterPt.coerceIn(0f, 24f)
                }
            }

            // 3. Meta Rows
            if (slice.includeHeader && doc.metaRows.isNotEmpty()) {
                doc.metaRows.forEach { row ->
                    val totalW = row.items.sumOf { it.weight.coerceAtLeast(0.4f).toDouble() }.toFloat().coerceAtLeast(1f)
                    var mx = left
                    val rowH = 14.5f
                    row.items.forEach { item ->
                        val cellW = contentW * (item.weight.coerceAtLeast(0.4f) / totalW)
                        val text = listOf(item.label.trim(), item.valueTemplate.trim()).filter { it.isNotEmpty() }.joinToString(" ")
                        if (text.isNotEmpty()) {
                            val dp = PdfGen.dualPaint(ctx, 9.5f, false, doc.bnFontId, doc.enFontId, inkPrimary)
                            PdfGen.shrinkMixedToFit(dp, text, (cellW - 6f).coerceAtLeast(24f), step = 0.2f, minSize = 6.8f)
                            val align = item.align.toPaintAlign()
                            val x = when (align) {
                                Paint.Align.LEFT -> mx + 1f
                                Paint.Align.CENTER -> mx + cellW / 2f
                                Paint.Align.RIGHT -> mx + cellW - 1f
                            }
                            PdfGen.drawMixedText(c, text, x, y + baselineOffsetInBand(dp, rowH), dp, align)
                        }
                        mx += cellW
                    }
                    y += rowH + row.spaceAfterPt.coerceIn(0f, 24f)
                }
            }

            // 4. Intro Blocks
            if (slice.includeHeader && doc.introBlocks.isNotEmpty()) {
                y = drawTextBlocks(ctx, c, doc.introBlocks, left, right, y, doc.bnFontId, doc.enFontId, inkSecondary)
            }

            // 5. Data Table
            if (t.showTable && (slice.rowEndExclusive > slice.rowStart || slice.includeTotals || slice.includeHeader)) {
                if (slice.includeHeader) y += t.safeTableTopGapPt
                val cols = doc.columns
                val weightSum = cols.sumOf { it.widthWeight.coerceAtLeast(0.3f).toDouble() }.toFloat().coerceAtLeast(1f)
                val colX = FloatArray(cols.size + 1)
                colX[0] = left
                for (i in cols.indices) {
                    colX[i + 1] = colX[i] + contentW * (cols[i].widthWeight.coerceAtLeast(0.3f) / weightSum)
                }
                colX[cols.size] = right

                val hasGroups = doc.headerGroups.isNotEmpty()
                val totalHeaderH = if (hasGroups) max(t.safeHeaderHeightPt, 34f) else t.safeHeaderHeightPt
                val topHeaderH = if (hasGroups) totalHeaderH * 0.44f else totalHeaderH
                val tableTop = y
                val headerBottom = tableTop + totalHeaderH

                val outerPaint = makeStrokePaint(borderColor, max(t.safeBorderWidthPt, 0.8f))
                val innerPaint = makeStrokePaint(innerBorderColor, t.safeBorderWidthPt)
                val groupByCol = hashMapOf<Int, TemplateColumnGroup>()
                doc.headerGroups.forEach { g ->
                    for (ci in g.startCol until (g.startCol + g.span)) groupByCol[ci] = g
                }

                // Header background
                if (t.headerShading) {
                    if (hasGroups) {
                        c.drawRect(left, tableTop, right, tableTop + topHeaderH, makeFillPaint(headerBgColor))
                        c.drawRect(left, tableTop + topHeaderH, right, headerBottom, makeFillPaint(subHeaderBgColor))
                    } else {
                        c.drawRect(left, tableTop, right, headerBottom, makeFillPaint(headerBgColor))
                    }
                }

                // Group parent headers
                doc.headerGroups.forEach { g ->
                    val gl = colX[g.startCol]
                    val gr = colX[g.startCol + g.span]
                    drawCellText(
                        ctx, c, g.label, gl, tableTop, gr, tableTop + topHeaderH,
                        t.safeHeaderFontPt, true, doc.bnFontId, doc.enFontId, inkPrimary, Paint.Align.CENTER, maxLines = 2
                    )
                    c.drawLine(gl, tableTop + topHeaderH, gr, tableTop + topHeaderH, innerPaint)
                }

                // Leaf column headers
                cols.forEachIndexed { idx, col ->
                    val inGroup = groupByCol.containsKey(idx)
                    val cellT = if (hasGroups && inGroup) tableTop + topHeaderH else tableTop
                    drawCellText(
                        ctx, c, col.header, colX[idx], cellT, colX[idx + 1], headerBottom,
                        t.safeHeaderFontPt, true, doc.bnFontId, doc.enFontId, inkPrimary, Paint.Align.CENTER, maxLines = 3
                    )
                }

                // Vertical header dividers
                for (i in 1 until cols.size) {
                    val leftG = groupByCol[i - 1]
                    val rightG = groupByCol[i]
                    val startY = if (hasGroups && leftG != null && leftG === rightG) tableTop + topHeaderH else tableTop
                    c.drawLine(colX[i], startY, colX[i], headerBottom, innerPaint)
                }
                c.drawLine(left, headerBottom, right, headerBottom, outerPaint)

                // Body rows
                var rowTop = headerBottom
                val rowH = t.safeRowHeightPt
                val zebraPaint = makeFillPaint(pal.zebraFill)
                for (rIdx in slice.rowStart until slice.rowEndExclusive.coerceAtMost(doc.rows.size)) {
                    val row = doc.rows[rIdx]
                    val rowBottom = rowTop + rowH
                    if (t.zebraStriping && (rIdx - slice.rowStart) % 2 == 1) {
                        c.drawRect(left, rowTop, right, rowBottom, zebraPaint)
                    }
                    cols.forEachIndexed { cIdx, col ->
                        val cellText = row.cells.getOrNull(cIdx).orEmpty()
                        if (cellText.isNotEmpty()) {
                            drawCellText(
                                ctx, c, cellText, colX[cIdx], rowTop, colX[cIdx + 1], rowBottom,
                                t.safeTableFontPt, col.bold, doc.bnFontId, doc.enFontId, inkPrimary,
                                col.align.toPaintAlign(), maxLines = if (rowH >= 28f) 3 else 2
                            )
                        }
                    }
                    c.drawLine(left, rowBottom, right, rowBottom, innerPaint)
                    rowTop = rowBottom
                }
                val bodyBottom = rowTop

                // Body vertical lines
                for (i in 1 until cols.size) {
                    c.drawLine(colX[i], headerBottom, colX[i], bodyBottom, innerPaint)
                }

                // Total row
                var tableBottom = bodyBottom
                if (slice.includeTotals && t.showTotalRow && doc.totalCells.isNotEmpty()) {
                    val totTop = bodyBottom
                    val totH = max(rowH, 22f)
                    val totBottom = totTop + totH
                    if (t.headerShading) {
                        c.drawRect(left, totTop, right, totBottom, makeFillPaint(headerBgColor))
                    }
                    val span = doc.effectiveTotalLabelSpan.coerceIn(1, cols.size)
                    val labelText = t.totalLabel.ifBlank { "মোট" }
                    val hasExplicitLabel = cols.take(span).any { it.totalMode == TemplateTotalMode.LABEL || it.totalMode == TemplateTotalMode.NONE }
                    if (hasExplicitLabel && cols[0].totalMode in setOf(TemplateTotalMode.NONE, TemplateTotalMode.LABEL)) {
                        drawCellText(
                            ctx, c, labelText, colX[0], totTop, colX[span], totBottom,
                            t.safeTableFontPt, true, doc.bnFontId, doc.enFontId, inkPrimary, Paint.Align.CENTER, maxLines = 1
                        )
                    }
                    cols.forEachIndexed { cIdx, col ->
                        if (cIdx < span && col.totalMode in setOf(TemplateTotalMode.NONE, TemplateTotalMode.LABEL)) return@forEachIndexed
                        val valText = doc.totalCells.getOrNull(cIdx).orEmpty()
                        if (valText.isNotEmpty()) {
                            drawCellText(
                                ctx, c, valText, colX[cIdx], totTop, colX[cIdx + 1], totBottom,
                                t.safeTableFontPt, true, doc.bnFontId, doc.enFontId, inkPrimary,
                                col.align.toPaintAlign(), maxLines = 1
                            )
                        }
                    }
                    c.drawLine(left, totTop, right, totTop, outerPaint)
                    val firstDiv = if (cols[0].totalMode in setOf(TemplateTotalMode.NONE, TemplateTotalMode.LABEL)) span else 1
                    for (i in firstDiv until cols.size) {
                        c.drawLine(colX[i], totTop, colX[i], totBottom, innerPaint)
                    }
                    tableBottom = totBottom
                }

                c.drawRect(left, tableTop, right, tableBottom, outerPaint)
                y = tableBottom
            }

            // 6. Closing Blocks + Signature Row
            if (slice.includeClosingAndSignatures) {
                if (doc.closingBlocks.isNotEmpty()) {
                    y += 8f
                    y = drawTextBlocks(ctx, c, doc.closingBlocks, left, right, y, doc.bnFontId, doc.enFontId, inkSecondary)
                }
                if (t.showSignatures && doc.signatureSlots.isNotEmpty()) {
                    drawSignatures(ctx, c, doc, sigBmp, left, right, y, bottomLimit, inkPrimary, inkSecondary, darkPreview, isBw)
                }
            }

            // 7. Footer
            if (t.showFooter || t.showPageNumbers) {
                val fy = doc.pageHeightPt - t.safeMarginBottomPt - 4f
                val pageMap = mapOf(
                    "page_num" to ResultSummaryPlanner.formatDigits((pageIndex + 1).toString(), t.numeralMode),
                    "page_count" to ResultSummaryPlanner.formatDigits(slice.totalPages.toString(), t.numeralMode)
                )
                val fLeft = TemplateMakerPlanner.resolvePlaceholders(doc.footerLeft, pageMap)
                val fCenter = TemplateMakerPlanner.resolvePlaceholders(doc.footerCenter, pageMap)
                val fRightRaw = TemplateMakerPlanner.resolvePlaceholders(doc.footerRight, pageMap)
                val fRight = when {
                    fRightRaw.isNotBlank() -> fRightRaw
                    t.showPageNumbers && (slice.totalPages > 1 || fLeft.isNotBlank() || fCenter.isNotBlank()) ->
                        "পৃষ্ঠা ${pageMap["page_num"]} / ${pageMap["page_count"]}"
                    else -> ""
                }
                if (fLeft.isNotEmpty() || fCenter.isNotEmpty() || fRight.isNotEmpty()) {
                    val fDp = PdfGen.dualPaint(ctx, 8.2f, false, doc.bnFontId, doc.enFontId, pal.inkMuted)
                    if (fLeft.isNotEmpty()) PdfGen.drawMixedText(c, fLeft, left, fy, fDp, Paint.Align.LEFT)
                    if (fCenter.isNotEmpty()) PdfGen.drawMixedText(c, fCenter, (left + right) / 2f, fy, fDp, Paint.Align.CENTER)
                    if (fRight.isNotEmpty()) PdfGen.drawMixedText(c, fRight, right, fy, fDp, Paint.Align.RIGHT)
                }
            }
        } finally {
            if (leftLogo != null && leftLogo.shouldRecycle && !leftLogo.bitmap.isRecycled) leftLogo.bitmap.recycle()
            if (rightLogo != null && rightLogo.shouldRecycle && !rightLogo.bitmap.isRecycled) rightLogo.bitmap.recycle()
            if (sigBmp != null && !sigBmp.isRecycled) sigBmp.recycle()
        }
    }

    private fun drawTextBlocks(
        ctx: Context?,
        c: Canvas,
        blocks: List<TemplateTextBlock>,
        left: Float,
        right: Float,
        startY: Float,
        bnFontId: String,
        enFontId: String,
        color: Int
    ): Float {
        var y = startY
        val w = (right - left).coerceAtLeast(80f)
        blocks.forEach { b ->
            val dp = PdfGen.dualPaint(ctx, b.fontPt.coerceIn(7f, 16f), b.bold, bnFontId, enFontId, color)
            val lines = wrapToLines(b.text, dp, w, maxLines = 16)
            val lh = lineHeightFor(dp, 1.24f)
            val align = b.align.toPaintAlign()
            val x = alignX(left, right, align)
            lines.forEach { line ->
                PdfGen.drawMixedText(c, line, x, y + baselineOffsetInBand(dp, lh), dp, align)
                y += lh
            }
            y += b.spaceAfterPt.coerceIn(0f, 24f)
        }
        return y
    }

    private fun drawSignatures(
        ctx: Context?,
        c: Canvas,
        doc: TemplateDocumentSpec,
        sigBmp: Bitmap?,
        left: Float,
        right: Float,
        currentY: Float,
        bottomLimit: Float,
        inkPrimary: Int,
        inkSecondary: Int,
        darkPreview: Boolean,
        isBw: Boolean
    ) {
        val slots = doc.signatureSlots
        val count = slots.size
        val contentW = right - left
        val maxSubs = slots.maxOfOrNull { it.subtitleLines.size } ?: 0
        val imgAreaH = if (sigBmp != null && slots.any { it.useHeadSignatureImage }) 28f else 0f
        val blockH = imgAreaH + 14f + 16f + maxSubs * 11.5f
        val desiredTop = currentY + doc.template.safeSignatureTopGapPt - imgAreaH
        val maxTop = (bottomLimit - blockH - 4f).coerceAtLeast(currentY + 14f)
        val baseTop = desiredTop.coerceIn(currentY + 14f, maxTop)

        val slotW = if (count == 1) min(190f, contentW * 0.45f) else (contentW / count.toFloat())
        slots.forEachIndexed { idx, slot ->
            val centerX = when {
                count == 1 && slot.align == TemplateAlign.LEFT -> left + slotW / 2f
                count == 1 && slot.align == TemplateAlign.RIGHT -> right - slotW / 2f
                count == 1 -> right - slotW / 2f // standard single right-aligned head signature
                else -> left + slotW * idx + slotW / 2f
            }
            val maxTextW = (slotW - 10f).coerceAtLeast(44f)
            var sy = baseTop
            if (imgAreaH > 0f) {
                if (slot.useHeadSignatureImage && sigBmp != null) {
                    drawFittedBitmap(
                        c, sigBmp, centerX - 52f, sy, 104f, imgAreaH - 2f,
                        DocPreviewTheme.resolveLineArtFilter(darkPreview, isBw), alignBottom = true
                    )
                }
                sy += imgAreaH
            }
            if (slot.showDate && slot.dateText.isNotBlank()) {
                val dDp = PdfGen.dualPaint(ctx, 8.6f, false, doc.bnFontId, doc.enFontId, inkSecondary)
                PdfGen.drawMixedText(c, slot.dateText, centerX, sy + baselineOffsetInBand(dDp, 12f), dDp, Paint.Align.CENTER)
                sy += 12f
            }
            if (slot.showLine) {
                val half = min(maxTextW * 0.44f, 76f)
                c.drawLine(centerX - half, sy + 2f, centerX + half, sy + 2f, makeStrokePaint(inkPrimary, 0.75f))
                sy += 5f
            }
            if (slot.title.isNotBlank()) {
                val tDp = PdfGen.dualPaint(ctx, 9.6f, true, doc.bnFontId, doc.enFontId, inkPrimary)
                PdfGen.shrinkMixedToFit(tDp, slot.title, maxTextW, step = 0.2f, minSize = 6.8f)
                PdfGen.drawMixedText(c, slot.title, centerX, sy + baselineOffsetInBand(tDp, 13f), tDp, Paint.Align.CENTER)
                sy += 13f
            }
            slot.subtitleLines.forEachIndexed { sIdx, sub ->
                val sDp = PdfGen.dualPaint(ctx, 8.8f, sIdx == 0 && sub.isNotBlank(), doc.bnFontId, doc.enFontId, inkSecondary)
                PdfGen.shrinkMixedToFit(sDp, sub, maxTextW, step = 0.2f, minSize = 6.5f)
                PdfGen.drawMixedText(c, sub, centerX, sy + baselineOffsetInBand(sDp, 11.2f), sDp, Paint.Align.CENTER)
                sy += 11.2f
            }
        }
    }

    private fun drawCellText(
        ctx: Context?,
        c: Canvas,
        text: String,
        cellL: Float,
        cellT: Float,
        cellR: Float,
        cellB: Float,
        fontPt: Float,
        bold: Boolean,
        bnFontId: String,
        enFontId: String,
        color: Int,
        align: Paint.Align,
        maxLines: Int
    ) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val padX = 3.5f
        val maxW = (cellR - cellL - padX * 2f).coerceAtLeast(8f)
        val maxH = (cellB - cellT - 2.5f).coerceAtLeast(8f)
        val dp = PdfGen.dualPaint(ctx, fontPt, bold, bnFontId, enFontId, color)
        var lines = wrapToLines(clean, dp, maxW, maxLines)
        while (dp.textSize > 5.8f && (
                lines.any { PdfGen.measureMixedText(it, dp) > maxW } ||
                    lines.size * lineHeightFor(dp, 1.14f) > maxH
                )
        ) {
            dp.textSize = max(5.8f, dp.textSize - 0.3f)
            lines = wrapToLines(clean, dp, maxW, maxLines)
        }
        val lh = lineHeightFor(dp, 1.14f)
        val totalH = lh * lines.size
        val startY = cellT + ((cellB - cellT) - totalH) / 2f
        val x = when (align) {
            Paint.Align.LEFT -> cellL + padX
            Paint.Align.CENTER -> (cellL + cellR) / 2f
            Paint.Align.RIGHT -> cellR - padX
        }
        c.save()
        c.clipRect(cellL + 0.6f, cellT + 0.6f, cellR - 0.6f, cellB - 0.6f)
        lines.forEachIndexed { idx, line ->
            PdfGen.drawMixedText(c, line, x, startY + idx * lh + baselineOffsetInBand(dp, lh), dp, align)
        }
        c.restore()
    }

    private fun drawUnderline(c: Canvas, text: String, x: Float, y: Float, dp: PdfGen.DualPaint, align: Paint.Align, color: Int) {
        val w = PdfGen.measureMixedText(text, dp)
        val startX = when (align) {
            Paint.Align.LEFT -> x
            Paint.Align.CENTER -> x - w / 2f
            Paint.Align.RIGHT -> x - w
        }
        c.drawLine(startX, y, startX + w, y, makeStrokePaint(color, 0.7f))
    }

    private fun alignX(left: Float, right: Float, align: Paint.Align): Float = when (align) {
        Paint.Align.LEFT -> left
        Paint.Align.CENTER -> (left + right) / 2f
        Paint.Align.RIGHT -> right
    }

    private fun lineHeightFor(dp: PdfGen.DualPaint, multiplier: Float): Float {
        val fm = dp.bn.fontMetrics
        return (fm.descent - fm.ascent).coerceAtLeast(dp.textSize) * multiplier
    }

    private fun baselineOffsetInBand(dp: PdfGen.DualPaint, bandH: Float): Float {
        val fm = dp.bn.fontMetrics
        return bandH / 2f - (fm.ascent + fm.descent) / 2f
    }

    private fun wrapToLines(text: String, dp: PdfGen.DualPaint, maxW: Float, maxLines: Int): List<String> {
        val clean = text.trim()
        if (clean.isEmpty()) return emptyList()
        if (!clean.contains("\n") && (PdfGen.measureMixedText(clean, dp) <= maxW || maxLines <= 1)) return listOf(clean)
        val out = mutableListOf<String>()
        clean.split("\n").forEach { para ->
            var cur = ""
            para.trim().split(Regex("\\s+")).forEach { word ->
                if (word.isEmpty()) return@forEach
                val cand = if (cur.isEmpty()) word else "$cur $word"
                if (PdfGen.measureMixedText(cand, dp) <= maxW || cur.isEmpty()) {
                    cur = cand
                } else {
                    out.add(cur)
                    cur = word
                }
            }
            if (cur.isNotEmpty()) out.add(cur)
        }
        if (out.size <= maxLines) return out
        return out.take(maxLines - 1) + out.drop(maxLines - 1).joinToString(" ")
    }

    private fun drawFittedBitmap(
        c: Canvas,
        bmp: Bitmap,
        boxLeft: Float,
        boxTop: Float,
        boxW: Float,
        boxH: Float,
        colorFilter: android.graphics.ColorFilter?,
        alignBottom: Boolean = false
    ) {
        if (bmp.isRecycled || bmp.width <= 0 || bmp.height <= 0) return
        val scale = min(boxW / bmp.width.toFloat(), boxH / bmp.height.toFloat())
        val dw = bmp.width * scale
        val dh = bmp.height * scale
        val dl = boxLeft + (boxW - dw) / 2f
        val dt = if (alignBottom) boxTop + (boxH - dh) else boxTop + (boxH - dh) / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { this.colorFilter = colorFilter }
        c.drawBitmap(bmp, null, RectF(dl, dt, dl + dw, dt + dh), paint)
    }
}
