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

    private val HEX_COLOR_RE = Regex("^#[0-9A-Fa-f]{6}$")

    private fun makeStyledDualPaint(
        ctx: Context?,
        size: Float,
        bold: Boolean,
        italic: Boolean,
        bnFontId: String,
        enFontId: String,
        color: Int
    ): PdfGen.DualPaint = PdfGen.dualPaint(ctx, size, bold, bnFontId, enFontId, color).apply {
        if (italic) {
            bn.textSkewX = -0.22f
            en.textSkewX = -0.22f
        }
    }

    private fun resolveInkHex(hex: String, fallback: Int, isBw: Boolean, darkPreview: Boolean): Int {
        if (isBw || hex.isBlank()) return fallback
        val clean = hex.trim()
        if (!HEX_COLOR_RE.matches(clean)) return fallback
        val parsed = runCatching { Color.parseColor(clean) }.getOrNull() ?: return fallback
        return DocPreviewTheme.adaptInkColor(parsed, darkPreview)
    }

    private fun TemplateAlign.toPaintAlign(): Paint.Align = when (this) {
        TemplateAlign.LEFT -> Paint.Align.LEFT
        TemplateAlign.CENTER -> Paint.Align.CENTER
        TemplateAlign.RIGHT -> Paint.Align.RIGHT
        TemplateAlign.JUSTIFY -> Paint.Align.LEFT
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

    private fun loadSlotAsset(ctx: Context?, slot: TemplateLogoSlot, isLogoBw: Boolean): LoadedAsset? {
        if (ctx == null || !slot.hasRenderableSource) return null
        return when (slot.source) {
            TemplateLogoSource.GOVT_SEAL ->
                loadBundledAsset(ctx, "testimonial/govt_seal.png")?.let { LoadedAsset(it, false, false) }
            TemplateLogoSource.DPE_LOGO ->
                PdfGen.resolveLogoBitmap(ctx, if (isLogoBw) "simple" else "color")?.let { LoadedAsset(it, false, isLogoBw) }
            TemplateLogoSource.CUSTOM_SEAL ->
                ResultSummaryLocalStore.loadCustomSealBitmap(ctx)?.let { LoadedAsset(it, true, false) }
            TemplateLogoSource.HUB_WATERMARK ->
                SignatureHubStore.loadSingleTermWatermarkBitmap(ctx)?.let { LoadedAsset(it, true, false) }
            TemplateLogoSource.ATTACHED_IMAGE ->
                TemplateMakerLocalStore.loadLogoBitmap(ctx, slot.localFileName)?.let { LoadedAsset(it, true, false) }
            TemplateLogoSource.UNATTACHED_NEW -> null
        }
    }

    /**
     * Loads a safe thumbnail bitmap for Compose UI previews. Callers must NOT manually recycle
     * the returned bitmap because bundled assets may be cached and Compose may still render a frame.
     */
    fun loadSlotThumbnailBitmap(ctx: Context, slot: TemplateLogoSlot): Bitmap? = when (slot.source) {
        TemplateLogoSource.GOVT_SEAL -> loadBundledAsset(ctx, "testimonial/govt_seal.png")
        TemplateLogoSource.DPE_LOGO -> PdfGen.resolveLogoBitmap(ctx, "color")
        TemplateLogoSource.CUSTOM_SEAL -> ResultSummaryLocalStore.loadCustomSealBitmap(ctx)
        TemplateLogoSource.HUB_WATERMARK -> SignatureHubStore.loadSingleTermWatermarkBitmap(ctx)
        TemplateLogoSource.ATTACHED_IMAGE -> TemplateMakerLocalStore.loadLogoBitmap(ctx, slot.localFileName, maxSidePx = 128)
        TemplateLogoSource.UNATTACHED_NEW -> null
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
        val footerReserve = if (t.showFooter || t.showPageNumbers) (t.safeFooterFontPt + 10f) else 0f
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

        val loadedLogos = t.resolvedLogoSlots()
            .filter { slot ->
                if (!slot.hasRenderableSource) return@filter false
                when (slot.position) {
                    TemplateLogoPosition.TOP_LEFT,
                    TemplateLogoPosition.TOP_CENTER,
                    TemplateLogoPosition.TOP_RIGHT -> slice.includeHeader && t.showHeader
                    TemplateLogoPosition.BOTTOM_LEFT,
                    TemplateLogoPosition.BOTTOM_CENTER,
                    TemplateLogoPosition.BOTTOM_RIGHT -> slice.includeClosingAndSignatures
                    TemplateLogoPosition.CUSTOM -> slice.includeHeader
                }
            }
            .mapNotNull { slot -> loadSlotAsset(ctx, slot, isLogoBw)?.let { slot to it } }

        val sigBmp = if (slice.includeClosingAndSignatures && t.showSignatures && doc.signatureSlots.any { it.useHeadSignatureImage } && ctx != null) {
            if (SignatureHubStore.hasHeadmasterSignature(ctx)) SignatureHubStore.loadHeadmasterSignatureBitmap(ctx) else null
        } else null

        fun drawLoadedLogo(slot: TemplateLogoSlot, asset: LoadedAsset, x: Float, yPos: Float) {
            val w = slot.safeWidthPt
            val h = slot.safeHeightPt
            val safeX = x.coerceIn(6f, (doc.pageWidthPt - w - 6f).coerceAtLeast(6f))
            val safeY = yPos.coerceIn(6f, (doc.pageHeightPt - h - 6f).coerceAtLeast(6f))
            val cf = if (asset.isLineArt) DocPreviewTheme.resolveLineArtFilter(darkPreview, isLogoBw)
            else DocPreviewTheme.resolveColorAssetFilter(darkPreview, isLogoBw)
            drawFittedBitmap(c, asset.bitmap, safeX, safeY, w, h, cf)
        }

        try {
            var y = top

            // 1. Header Band + Logos + Pad Divider
            if (slice.includeHeader && t.showHeader) {
                val topCenter = loadedLogos.filter { it.first.position == TemplateLogoPosition.TOP_CENTER }
                val topLeft = loadedLogos.filter { it.first.position == TemplateLogoPosition.TOP_LEFT }
                val topRight = loadedLogos.filter { it.first.position == TemplateLogoPosition.TOP_RIGHT }

                if (topCenter.isNotEmpty()) {
                    val gap = 10f
                    val totalRowW = topCenter.sumOf { it.first.safeWidthPt.toDouble() }.toFloat() + gap * (topCenter.size - 1)
                    val maxRowH = topCenter.maxOf { it.first.safeHeightPt + it.first.offsetYPt.coerceAtLeast(0f) }
                    var cx = (left + right - totalRowW) / 2f
                    topCenter.forEach { (slot, asset) ->
                        drawLoadedLogo(slot, asset, cx + slot.offsetXPt, y + slot.offsetYPt)
                        cx += slot.safeWidthPt + gap
                    }
                    y += maxRowH + 6f
                }

                // Compute horizontal coordinates and text reserves for TOP_LEFT & TOP_RIGHT
                val sideGap = 6f
                val leftPlacements = mutableListOf<Triple<TemplateLogoSlot, LoadedAsset, Float>>()
                var leftCursor = left
                var leftReserve = 0f
                topLeft.forEach { (slot, asset) ->
                    val drawX = (leftCursor + slot.offsetXPt.coerceAtLeast(0f))
                        .coerceIn(left, (right - slot.safeWidthPt).coerceAtLeast(left))
                    leftPlacements.add(Triple(slot, asset, drawX))
                    leftCursor = drawX + slot.safeWidthPt + sideGap
                    leftReserve = max(leftReserve, (drawX - left) + slot.safeWidthPt + 10f)
                }

                val rightPlacements = mutableListOf<Triple<TemplateLogoSlot, LoadedAsset, Float>>()
                var rightCursor = right
                var rightReserve = 0f
                topRight.forEach { (slot, asset) ->
                    val drawX = (rightCursor - slot.safeWidthPt - slot.offsetXPt.coerceAtLeast(0f))
                        .coerceIn(left, (right - slot.safeWidthPt).coerceAtLeast(left))
                    rightPlacements.add(Triple(slot, asset, drawX))
                    rightCursor = drawX - sideGap
                    rightReserve = max(rightReserve, (right - drawX) + 10f)
                }

                val allHeaderCentered = doc.headerLines.isEmpty() || doc.headerLines.all { it.align == TemplateAlign.CENTER }
                val maxReserve = max(leftReserve, rightReserve)
                val (textLeftPad, textRightPad) = if (allHeaderCentered && maxReserve > 0f && contentW - 2f * maxReserve >= 160f) {
                    maxReserve to maxReserve
                } else {
                    val sumRes = leftReserve + rightReserve
                    val maxAllowed = (contentW - 140f).coerceAtLeast(0f)
                    if (sumRes > maxAllowed && sumRes > 0f) {
                        val s = maxAllowed / sumRes
                        (leftReserve * s) to (rightReserve * s)
                    } else {
                        leftReserve to rightReserve
                    }
                }
                val textLeft = left + textLeftPad
                val textRight = right - textRightPad
                val textW = (textRight - textLeft).coerceAtLeast(80f)

                val measuredLines = doc.headerLines.mapIndexed { idx, line ->
                    val defaultCol = if (idx == 0 && !isBw) accentColor else inkPrimary
                    val lineCol = resolveInkHex(line.colorHex, defaultCol, isBw, darkPreview)
                    val dp = makeStyledDualPaint(
                        ctx,
                        line.fontPt.coerceIn(6f, 34f),
                        line.bold,
                        line.italic,
                        doc.bnFontId,
                        doc.enFontId,
                        lineCol
                    )
                    val cleanText = TemplateMakerDataBindings.stripUnresolvedTokens(line.text)
                    val wrapped = wrapToLines(cleanText, dp, textW, maxLines = 3)
                    if (wrapped.size == 1 && PdfGen.measureMixedText(wrapped[0], dp) > textW) {
                        PdfGen.shrinkMixedToFit(dp, wrapped[0], textW, step = 0.25f, minSize = 7f)
                    }
                    Triple(line, dp, wrapped)
                }
                val textBlockH = measuredLines.sumOf { (line, dp, wrapped) ->
                    val lh = lineHeightFor(dp, line.lineHeightMult.coerceIn(1.0f, 2.2f))
                    (line.spaceBeforePt.coerceIn(0f, 48f) + wrapped.size * lh + line.spaceAfterPt.coerceIn(0f, 48f)).toDouble()
                }.toFloat()
                val maxSideLogoH = max(
                    topLeft.maxOfOrNull { it.first.safeHeightPt } ?: 0f,
                    topRight.maxOfOrNull { it.first.safeHeightPt } ?: 0f
                )
                val bandH = max(textBlockH, maxSideLogoH)

                (leftPlacements + rightPlacements).forEach { (slot, asset, drawX) ->
                    val baseY = when (slot.verticalAlign) {
                        TemplateLogoVAlign.TOP -> y
                        TemplateLogoVAlign.CENTER -> y + (bandH - slot.safeHeightPt) / 2f
                        TemplateLogoVAlign.BOTTOM -> y + (bandH - slot.safeHeightPt)
                    } + slot.offsetYPt
                    drawLoadedLogo(slot, asset, drawX, baseY)
                }

                var ly = y + (bandH - textBlockH) / 2f
                measuredLines.forEach { (line, dp, wrapped) ->
                    ly += line.spaceBeforePt.coerceIn(0f, 48f)
                    val lh = lineHeightFor(dp, line.lineHeightMult.coerceIn(1.0f, 2.2f))
                    val align = line.align.toPaintAlign()
                    val x = alignX(textLeft, textRight, align)
                    wrapped.forEachIndexed { wIdx, wLine ->
                        val baseline = ly + baselineOffsetInBand(dp, lh)
                        val isLast = wIdx == wrapped.lastIndex
                        if (line.align == TemplateAlign.JUSTIFY && !isLast) {
                            drawJustifiedMixedLine(c, wLine, textLeft, textW, baseline, dp, line.underline, dp.bn.color)
                        } else {
                            PdfGen.drawMixedText(c, wLine, x, baseline, dp, align)
                            if (line.underline) drawUnderline(c, wLine, x, baseline + 2f, dp, align, dp.bn.color)
                        }
                        ly += lh
                    }
                    ly += line.spaceAfterPt.coerceIn(0f, 48f)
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
                    val lineCol = resolveInkHex(line.colorHex, inkPrimary, isBw, darkPreview)
                    val dp = makeStyledDualPaint(ctx, line.fontPt.coerceIn(6f, 34f), line.bold, line.italic, doc.bnFontId, doc.enFontId, lineCol)
                    val cleanText = TemplateMakerDataBindings.stripUnresolvedTokens(line.text)
                    val wrapped = wrapToLines(cleanText, dp, contentW, maxLines = 3)
                    y += line.spaceBeforePt.coerceIn(0f, 48f)
                    val lh = lineHeightFor(dp, line.lineHeightMult.coerceIn(1.0f, 2.2f))
                    val align = line.align.toPaintAlign()
                    val x = alignX(left, right, align)
                    wrapped.forEachIndexed { wIdx, wLine ->
                        val baseline = y + baselineOffsetInBand(dp, lh)
                        if (line.align == TemplateAlign.JUSTIFY && wIdx < wrapped.lastIndex) {
                            drawJustifiedMixedLine(c, wLine, left, contentW, baseline, dp, line.underline, lineCol)
                        } else {
                            PdfGen.drawMixedText(c, wLine, x, baseline, dp, align)
                            if (line.underline) drawUnderline(c, wLine, x, baseline + 2f, dp, align, lineCol)
                        }
                        y += lh
                    }
                    y += line.spaceAfterPt.coerceIn(0f, 48f)
                }
            }

            // 3. Meta Rows
            if (slice.includeHeader && doc.metaRows.isNotEmpty()) {
                doc.metaRows.forEach { row ->
                    y += row.spaceBeforePt.coerceIn(0f, 48f)
                    val rowFontPt = row.fontPt.coerceIn(6.5f, 18f)
                    val totalW = row.items.sumOf { it.weight.coerceAtLeast(0.4f).toDouble() }.toFloat().coerceAtLeast(1f)
                    var mx = left
                    val rowH = max(14f, rowFontPt * 1.48f)
                    row.items.forEach { item ->
                        val cellW = contentW * (item.weight.coerceAtLeast(0.4f) / totalW)
                        val lbl = TemplateMakerDataBindings.stripUnresolvedTokens(item.label).trim()
                        val valTxt = TemplateMakerDataBindings.stripUnresolvedTokens(item.valueTemplate).trim()
                        if (lbl.isNotEmpty() || valTxt.isNotEmpty()) {
                            val itemPt = if (item.fontPt > 0f) item.fontPt.coerceIn(6.5f, 18f) else rowFontPt
                            val lblDp = PdfGen.dualPaint(ctx, itemPt, item.boldLabel, doc.bnFontId, doc.enFontId, inkPrimary)
                            val valDp = PdfGen.dualPaint(ctx, itemPt, item.boldValue, doc.bnFontId, doc.enFontId, inkPrimary)
                            val availW = (cellW - 6f).coerceAtLeast(24f)
                            val spaceW = if (lbl.isNotEmpty() && valTxt.isNotEmpty()) 3.0f else 0f
                            fun pairWidth(): Float =
                                (if (lbl.isNotEmpty()) PdfGen.measureMixedText(lbl, lblDp) else 0f) +
                                    spaceW +
                                    (if (valTxt.isNotEmpty()) PdfGen.measureMixedText(valTxt, valDp) else 0f)
                            while (lblDp.textSize > 6.5f && pairWidth() > availW) {
                                val nextSz = max(6.5f, lblDp.textSize - 0.25f)
                                lblDp.textSize = nextSz
                                valDp.textSize = nextSz
                            }
                            val lblW = if (lbl.isNotEmpty()) PdfGen.measureMixedText(lbl, lblDp) else 0f
                            val valW = if (valTxt.isNotEmpty()) PdfGen.measureMixedText(valTxt, valDp) else 0f
                            val totalPairW = lblW + spaceW + valW
                            val startX = when (item.align.toPaintAlign()) {
                                Paint.Align.LEFT -> mx + 1f
                                Paint.Align.CENTER -> mx + (cellW - totalPairW) / 2f
                                Paint.Align.RIGHT -> mx + cellW - 1f - totalPairW
                            }
                            val baseline = y + baselineOffsetInBand(if (lbl.isNotEmpty()) lblDp else valDp, rowH)
                            var curX = startX
                            if (lbl.isNotEmpty()) {
                                PdfGen.drawMixedText(c, lbl, curX, baseline, lblDp, Paint.Align.LEFT)
                                curX += lblW + spaceW
                            }
                            if (valTxt.isNotEmpty()) {
                                PdfGen.drawMixedText(c, valTxt, curX, baseline, valDp, Paint.Align.LEFT)
                                if (item.underlineValue) {
                                    c.drawLine(curX, baseline + 2f, curX + valW, baseline + 2f, makeStrokePaint(inkPrimary, 0.7f))
                                }
                            }
                        }
                        mx += cellW
                    }
                    y += rowH + row.spaceAfterPt.coerceIn(0f, 48f)
                }
            }

            // 4. Intro Blocks
            if (slice.includeHeader && doc.introBlocks.isNotEmpty()) {
                y = drawTextBlocks(ctx, c, doc.introBlocks, left, right, y, doc.bnFontId, doc.enFontId, inkSecondary, isBw, darkPreview)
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
                    y = drawTextBlocks(ctx, c, doc.closingBlocks, left, right, y, doc.bnFontId, doc.enFontId, inkSecondary, isBw, darkPreview)
                }
                if (t.showSignatures && doc.signatureSlots.isNotEmpty()) {
                    drawSignatures(ctx, c, doc, sigBmp, left, right, y, bottomLimit, inkPrimary, inkSecondary, darkPreview, isBw)
                }
            }

            // 6b. Bottom & Custom-positioned Logos
            val bottomAnchorY = bottomLimit - 6f
            var bLeftCursor = left
            var bRightCursor = right
            val bCenter = loadedLogos.filter { it.first.position == TemplateLogoPosition.BOTTOM_CENTER }
            if (bCenter.isNotEmpty()) {
                val gap = 10f
                val totalW = bCenter.sumOf { it.first.safeWidthPt.toDouble() }.toFloat() + gap * (bCenter.size - 1)
                var cx = (left + right - totalW) / 2f
                bCenter.forEach { (slot, asset) ->
                    drawLoadedLogo(slot, asset, cx + slot.offsetXPt, bottomAnchorY - slot.safeHeightPt + slot.offsetYPt)
                    cx += slot.safeWidthPt + gap
                }
            }
            loadedLogos.forEach { (slot, asset) ->
                when (slot.position) {
                    TemplateLogoPosition.BOTTOM_LEFT -> {
                        val drawX = bLeftCursor + slot.offsetXPt.coerceAtLeast(0f)
                        drawLoadedLogo(slot, asset, drawX, bottomAnchorY - slot.safeHeightPt + slot.offsetYPt)
                        bLeftCursor = drawX + slot.safeWidthPt + 6f
                    }
                    TemplateLogoPosition.BOTTOM_RIGHT -> {
                        val drawX = bRightCursor - slot.safeWidthPt - slot.offsetXPt.coerceAtLeast(0f)
                        drawLoadedLogo(slot, asset, drawX, bottomAnchorY - slot.safeHeightPt + slot.offsetYPt)
                        bRightCursor = drawX - 6f
                    }
                    TemplateLogoPosition.CUSTOM -> {
                        val drawX = slot.freeXFrac.coerceIn(0f, 1f) * doc.pageWidthPt
                        val drawY = slot.freeYFrac.coerceIn(0f, 1f) * doc.pageHeightPt
                        drawLoadedLogo(slot, asset, drawX, drawY)
                    }
                    else -> Unit
                }
            }

            // 7. Footer
            if (t.showFooter || t.showPageNumbers) {
                val fy = doc.pageHeightPt - t.safeMarginBottomPt - 4f
                val pageMap = mapOf(
                    "page_num" to ResultSummaryPlanner.formatDigits((pageIndex + 1).toString(), t.numeralMode),
                    "page_count" to ResultSummaryPlanner.formatDigits(slice.totalPages.toString(), t.numeralMode)
                )
                val fLeft = TemplateMakerPlanner.resolvePlaceholders(doc.footerLeft, pageMap, preservePageTokens = false)
                val fCenter = TemplateMakerPlanner.resolvePlaceholders(doc.footerCenter, pageMap, preservePageTokens = false)
                val fRightRaw = TemplateMakerPlanner.resolvePlaceholders(doc.footerRight, pageMap, preservePageTokens = false)
                val fRight = when {
                    fRightRaw.isNotBlank() -> fRightRaw
                    t.showPageNumbers && (slice.totalPages > 1 || fLeft.isNotBlank() || fCenter.isNotBlank()) ->
                        "পৃষ্ঠা ${pageMap["page_num"]} / ${pageMap["page_count"]}"
                    else -> ""
                }
                if (fLeft.isNotEmpty() || fCenter.isNotEmpty() || fRight.isNotEmpty()) {
                    val fDp = PdfGen.dualPaint(ctx, t.safeFooterFontPt, t.footerBold, doc.bnFontId, doc.enFontId, pal.inkMuted)
                    if (fLeft.isNotEmpty()) PdfGen.drawMixedText(c, fLeft, left, fy, fDp, Paint.Align.LEFT)
                    if (fCenter.isNotEmpty()) PdfGen.drawMixedText(c, fCenter, (left + right) / 2f, fy, fDp, Paint.Align.CENTER)
                    if (fRight.isNotEmpty()) PdfGen.drawMixedText(c, fRight, right, fy, fDp, Paint.Align.RIGHT)
                }
            }
        } finally {
            loadedLogos.forEach { (_, asset) ->
                if (asset.shouldRecycle && !asset.bitmap.isRecycled) asset.bitmap.recycle()
            }
            if (sigBmp != null && !sigBmp.isRecycled) sigBmp.recycle()
        }
    }

    private data class WrappedParaLine(val text: String, val isParaStart: Boolean, val isParaEnd: Boolean, val isBlank: Boolean = false)

    private fun wrapParagraphLines(
        text: String,
        dp: PdfGen.DualPaint,
        firstLineW: Float,
        normalW: Float,
        maxLines: Int
    ): List<WrappedParaLine> {
        val clean = TemplateMakerDataBindings.stripUnresolvedTokens(text)
        if (clean.isBlank()) return emptyList()
        val out = mutableListOf<WrappedParaLine>()
        val paras = clean.split("\n")
        for (pIdx in paras.indices) {
            if (out.size >= maxLines) break
            val para = paras[pIdx].trim()
            if (para.isEmpty()) {
                if (out.isNotEmpty() && !out.last().isBlank) {
                    out.add(WrappedParaLine("", isParaStart = true, isParaEnd = true, isBlank = true))
                }
                continue
            }
            val words = para.split(Regex("\\s+")).filter { it.isNotEmpty() }
            var cur = ""
            var isFirst = true
            for (word in words) {
                val limit = if (isFirst) firstLineW else normalW
                val cand = if (cur.isEmpty()) word else "$cur $word"
                if (PdfGen.measureMixedText(cand, dp) <= limit || cur.isEmpty()) {
                    cur = cand
                } else {
                    out.add(WrappedParaLine(cur, isParaStart = isFirst, isParaEnd = false))
                    cur = word
                    isFirst = false
                    if (out.size >= maxLines - 1) break
                }
            }
            if (cur.isNotEmpty() && out.size < maxLines) {
                out.add(WrappedParaLine(cur, isParaStart = isFirst, isParaEnd = true))
            }
        }
        return out
    }

    private fun drawJustifiedMixedLine(
        c: Canvas,
        line: String,
        left: Float,
        maxW: Float,
        baseline: Float,
        dp: PdfGen.DualPaint,
        underline: Boolean,
        color: Int
    ) {
        val words = line.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.size <= 1) {
            PdfGen.drawMixedText(c, line, left, baseline, dp, Paint.Align.LEFT)
            if (underline) drawUnderline(c, line, left, baseline + 2f, dp, Paint.Align.LEFT, color)
            return
        }
        val widths = words.map { PdfGen.measureMixedText(it, dp) }
        val totalWordW = widths.sum()
        if (totalWordW < maxW * 0.56f || totalWordW >= maxW) {
            PdfGen.drawMixedText(c, line, left, baseline, dp, Paint.Align.LEFT)
            if (underline) drawUnderline(c, line, left, baseline + 2f, dp, Paint.Align.LEFT, color)
            return
        }
        val gap = (maxW - totalWordW) / (words.size - 1).toFloat()
        var curX = left
        words.forEachIndexed { idx, w ->
            PdfGen.drawMixedText(c, w, curX, baseline, dp, Paint.Align.LEFT)
            curX += widths[idx] + gap
        }
        if (underline) {
            c.drawLine(left, baseline + 2f, left + maxW, baseline + 2f, makeStrokePaint(color, 0.7f))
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
        defaultColor: Int,
        isBw: Boolean,
        darkPreview: Boolean
    ): Float {
        var y = startY
        val contentW = (right - left).coerceAtLeast(80f)
        blocks.forEach { b ->
            val col = resolveInkHex(b.colorHex, defaultColor, isBw, darkPreview)
            val dp = makeStyledDualPaint(ctx, b.fontPt.coerceIn(6f, 30f), b.bold, b.italic, bnFontId, enFontId, col)
            val blkLeft = left + b.leftIndentPt.coerceIn(0f, contentW * 0.35f)
            val blkRight = right - b.rightIndentPt.coerceIn(0f, contentW * 0.35f)
            val blkW = (blkRight - blkLeft).coerceAtLeast(60f)
            val usesFirstIndent = b.align == TemplateAlign.LEFT || b.align == TemplateAlign.JUSTIFY
            val firstIndent = if (usesFirstIndent) b.firstLineIndentPt.coerceIn(0f, blkW * 0.4f) else 0f
            val lines = wrapParagraphLines(b.text, dp, (blkW - firstIndent).coerceAtLeast(48f), blkW, maxLines = 48)
            if (lines.isEmpty()) return@forEach
            y += b.spaceBeforePt.coerceIn(0f, 48f)
            val lh = lineHeightFor(dp, b.lineHeightMult.coerceIn(1.0f, 2.4f))
            val align = b.align.toPaintAlign()
            lines.forEach { wl ->
                if (wl.isBlank) {
                    y += lh * 0.55f
                    return@forEach
                }
                val baseline = y + baselineOffsetInBand(dp, lh)
                val indent = if (wl.isParaStart) firstIndent else 0f
                val lineLeft = blkLeft + indent
                val lineW = (blkRight - lineLeft).coerceAtLeast(40f)
                if (b.align == TemplateAlign.JUSTIFY && !wl.isParaEnd) {
                    drawJustifiedMixedLine(c, wl.text, lineLeft, lineW, baseline, dp, b.underline, col)
                } else {
                    val x = alignX(lineLeft, blkRight, align)
                    PdfGen.drawMixedText(c, wl.text, x, baseline, dp, align)
                    if (b.underline) drawUnderline(c, wl.text, x, baseline + 2f, dp, align, col)
                }
                y += lh
            }
            y += b.spaceAfterPt.coerceIn(0f, 48f)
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
                count == 1 && slot.align == TemplateAlign.CENTER -> (left + right) / 2f
                count == 1 -> right - slotW / 2f
                else -> left + slotW * idx + slotW / 2f
            }
            val maxTextW = (slotW - 10f).coerceAtLeast(44f)
            val titlePt = slot.fontPt.coerceIn(6.5f, 16f)
            val subPt = (titlePt - 0.8f).coerceAtLeast(6.2f)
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
                val cleanDate = TemplateMakerDataBindings.stripUnresolvedTokens(slot.dateText).trim()
                if (cleanDate.isNotEmpty()) {
                    val dDp = PdfGen.dualPaint(ctx, subPt, false, doc.bnFontId, doc.enFontId, inkSecondary)
                    PdfGen.drawMixedText(c, cleanDate, centerX, sy + baselineOffsetInBand(dDp, subPt + 3.5f), dDp, Paint.Align.CENTER)
                    sy += subPt + 3.5f
                }
            }
            if (slot.showLine) {
                val half = min(maxTextW * 0.44f, 76f)
                c.drawLine(centerX - half, sy + 2f, centerX + half, sy + 2f, makeStrokePaint(inkPrimary, 0.75f))
                sy += 5f
            }
            val cleanTitle = TemplateMakerDataBindings.stripUnresolvedTokens(slot.title).trim()
            if (cleanTitle.isNotEmpty()) {
                val tDp = PdfGen.dualPaint(ctx, titlePt, slot.boldTitle, doc.bnFontId, doc.enFontId, inkPrimary)
                PdfGen.shrinkMixedToFit(tDp, cleanTitle, maxTextW, step = 0.2f, minSize = 6.5f)
                val band = titlePt * 1.35f
                PdfGen.drawMixedText(c, cleanTitle, centerX, sy + baselineOffsetInBand(tDp, band), tDp, Paint.Align.CENTER)
                sy += band
            }
            slot.subtitleLines.forEachIndexed { sIdx, sub ->
                val cleanSub = TemplateMakerDataBindings.stripUnresolvedTokens(sub).trim()
                if (cleanSub.isEmpty()) return@forEachIndexed
                val sDp = makeStyledDualPaint(ctx, subPt, sIdx == 0, slot.italicSubtitle, doc.bnFontId, doc.enFontId, inkSecondary)
                PdfGen.shrinkMixedToFit(sDp, cleanSub, maxTextW, step = 0.2f, minSize = 6.2f)
                val band = subPt * 1.28f
                PdfGen.drawMixedText(c, cleanSub, centerX, sy + baselineOffsetInBand(sDp, band), sDp, Paint.Align.CENTER)
                sy += band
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
        val clean = TemplateMakerDataBindings.stripUnresolvedTokens(text).trim()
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
