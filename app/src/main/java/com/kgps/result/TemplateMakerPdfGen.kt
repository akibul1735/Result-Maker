package com.kgps.result

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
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

    private fun makeBorderPaint(color: Int, width: Float, style: TemplateBorderStyle = TemplateBorderStyle.SOLID) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.style = Paint.Style.STROKE
            strokeWidth = if (style == TemplateBorderStyle.NONE) 0f else width
            pathEffect = when (style) {
                TemplateBorderStyle.DASHED -> DashPathEffect(floatArrayOf(4.2f, 2.8f), 0f)
                TemplateBorderStyle.DOTTED -> DashPathEffect(floatArrayOf(1.2f, 2.2f), 0f)
                TemplateBorderStyle.SOLID, TemplateBorderStyle.NONE -> null
            }
        }

    private fun makeFillPaint(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }

    private val HEX_COLOR_RE = Regex("^#[0-9A-Fa-f]{6}$")
    private val HEX_SHORT_RE = Regex("^#[0-9A-Fa-f]{3}$")

    private fun parseHexLenient(hex: String): Int? {
        val clean = hex.trim()
        if (clean.isEmpty()) return null
        val expanded = when {
            HEX_COLOR_RE.matches(clean) -> clean
            HEX_SHORT_RE.matches(clean) -> buildString {
                append('#')
                clean.drop(1).forEach { append(it); append(it) }
            }
            else -> return null
        }
        return runCatching { Color.parseColor(expanded) }.getOrNull()
    }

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
        val parsed = parseHexLenient(hex) ?: return fallback
        return DocPreviewTheme.adaptInkColor(parsed, darkPreview)
    }

    private fun resolveFillHex(hex: String, fallback: Int, isBw: Boolean, darkPreview: Boolean): Int {
        if (isBw || hex.isBlank()) return fallback
        val parsed = parseHexLenient(hex) ?: return fallback
        return DocPreviewTheme.adaptSurfaceFill(parsed, darkPreview)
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

        val customAccentLight = if (!isBw) parseHexLenient(t.accentHex) else null
        val inkPrimary = if (isBw && !darkPreview) Color.BLACK else pal.inkPrimary
        val inkSecondary = if (isBw && !darkPreview) 0xFF1F2937.toInt() else pal.inkSecondary
        val accentColor = when {
            isBw -> pal.inkBlack
            customAccentLight != null -> DocPreviewTheme.adaptInkColor(customAccentLight, darkPreview)
            else -> pal.tealDark
        }
        val baseHeaderBg = when {
            isBw -> pal.headerFill
            customAccentLight != null -> DocPreviewTheme.adaptSurfaceFill(ColorUtils.setAlphaComponent(customAccentLight, 34), darkPreview)
            else -> pal.headerFill
        }
        val headerBgColor = resolveFillHex(t.tableHeaderBgHex, baseHeaderBg, isBw, darkPreview)
        val subHeaderBgColor = when {
            isBw -> pal.subHeaderFill
            t.tableHeaderBgHex.isNotBlank() -> DocPreviewTheme.adaptSurfaceFill(
                ColorUtils.setAlphaComponent(parseHexLenient(t.tableHeaderBgHex) ?: headerBgColor, 130),
                darkPreview
            )
            customAccentLight != null -> DocPreviewTheme.adaptSurfaceFill(ColorUtils.setAlphaComponent(customAccentLight, 20), darkPreview)
            else -> pal.subHeaderFill
        }
        val borderColor = if (isBw && !darkPreview) Color.BLACK else pal.borderStrong
        val innerBorderColor = if (isBw && !darkPreview) 0xFF222222.toInt() else pal.borderMedium

        val hasActualFooter = (t.showFooter && (doc.footerLeft.isNotBlank() || doc.footerCenter.isNotBlank() || doc.footerRight.isNotBlank())) ||
            (t.showPageNumbers && slice.totalPages > 1)
        val left = t.safeMarginLeftPt
        val right = doc.pageWidthPt - t.safeMarginRightPt
        val contentW = (right - left).coerceAtLeast(120f)
        val top = t.safeMarginTopPt
        val footerReserve = if (hasActualFooter) (t.safeFooterFontPt + 10f) else 0f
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
                if (slot.behindText) return@filter true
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
            drawFittedBitmap(c, asset.bitmap, safeX, safeY, w, h, cf, alpha = (slot.safeOpacity * 255f).toInt())
        }

        try {
            // 0. Watermark / behind-text logo layer
            loadedLogos.filter { it.first.behindText }.forEach { (slot, asset) ->
                val drawX = when (slot.position) {
                    TemplateLogoPosition.CUSTOM -> slot.freeXFrac.coerceIn(0f, 1f) * doc.pageWidthPt
                    TemplateLogoPosition.TOP_LEFT, TemplateLogoPosition.BOTTOM_LEFT -> left + slot.offsetXPt
                    TemplateLogoPosition.TOP_RIGHT, TemplateLogoPosition.BOTTOM_RIGHT -> right - slot.safeWidthPt - slot.offsetXPt
                    else -> (doc.pageWidthPt - slot.safeWidthPt) / 2f + slot.offsetXPt
                }
                val drawY = when (slot.position) {
                    TemplateLogoPosition.CUSTOM -> slot.freeYFrac.coerceIn(0f, 1f) * doc.pageHeightPt
                    TemplateLogoPosition.TOP_LEFT, TemplateLogoPosition.TOP_CENTER, TemplateLogoPosition.TOP_RIGHT -> top + slot.offsetYPt
                    TemplateLogoPosition.BOTTOM_LEFT, TemplateLogoPosition.BOTTOM_CENTER, TemplateLogoPosition.BOTTOM_RIGHT -> bottomLimit - slot.safeHeightPt - slot.offsetYPt
                }
                drawLoadedLogo(slot, asset, drawX, drawY)
            }

            var y = top
            val foregroundLogos = loadedLogos.filterNot { it.first.behindText }

            // 1. Header Band + Logos + Pad Divider
            if (slice.includeHeader && t.showHeader) {
                val topCenter = foregroundLogos.filter { it.first.position == TemplateLogoPosition.TOP_CENTER }
                val topLeft = foregroundLogos.filter { it.first.position == TemplateLogoPosition.TOP_LEFT }
                val topRight = foregroundLogos.filter { it.first.position == TemplateLogoPosition.TOP_RIGHT }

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

            // 2b. Optional Photo Box (for student/application forms)
            if (slice.includeHeader && t.showPhotoBox) {
                val boxW = 70f
                val boxH = 84f
                val bx = right - boxW
                val by = (y + 2f).coerceAtMost(bottomLimit - boxH)
                c.drawRect(bx, by, bx + boxW, by + boxH, makeBorderPaint(borderColor, 0.75f, TemplateBorderStyle.DASHED))
                drawCellText(
                    ctx, c, t.photoBoxLabel.ifBlank { "ছবি" }, bx, by, bx + boxW, by + boxH,
                    8.5f, false, doc.bnFontId, doc.enFontId, pal.inkMuted, Paint.Align.CENTER, maxLines = 2
                )
            }

            // 3. Meta Rows (supports blank dotted/solid fill lines & wrapping)
            if (slice.includeHeader && doc.metaRows.isNotEmpty()) {
                doc.metaRows.forEach { row ->
                    y += row.spaceBeforePt.coerceIn(0f, 48f)
                    val rowFontPt = row.fontPt.coerceIn(6.5f, 18f)
                    val totalW = row.items.sumOf { it.weight.coerceAtLeast(0.4f).toDouble() }.toFloat().coerceAtLeast(1f)
                    var mx = left
                    val baseRowH = max(14f, rowFontPt * 1.48f)
                    var rowUsedH = baseRowH
                    row.items.forEach { item ->
                        val cellW = contentW * (item.weight.coerceAtLeast(0.4f) / totalW)
                        val lbl = TemplateMakerDataBindings.stripUnresolvedTokens(item.label).trim()
                        val valTxt = TemplateMakerDataBindings.stripUnresolvedTokens(item.valueTemplate).trim()
                        val hasBlankFill = valTxt.isEmpty() && item.blankFillStyle != TemplateBlankFillStyle.NONE
                        if (lbl.isNotEmpty() || valTxt.isNotEmpty() || hasBlankFill) {
                            val itemPt = if (item.fontPt > 0f) item.fontPt.coerceIn(6.5f, 18f) else rowFontPt
                            val lblDp = PdfGen.dualPaint(ctx, itemPt, item.boldLabel, doc.bnFontId, doc.enFontId, inkPrimary)
                            val valDp = PdfGen.dualPaint(ctx, itemPt, item.boldValue, doc.bnFontId, doc.enFontId, inkPrimary)
                            val availW = (cellW - 6f).coerceAtLeast(24f)
                            val spaceW = if (lbl.isNotEmpty() && (valTxt.isNotEmpty() || hasBlankFill)) 3.5f else 0f
                            val blankW = if (hasBlankFill) {
                                val rem = (availW - (if (lbl.isNotEmpty()) PdfGen.measureMixedText(lbl, lblDp) else 0f) - spaceW)
                                max(item.minBlankWidthPt.coerceIn(20f, availW), rem.coerceAtLeast(20f)).coerceAtMost(availW)
                            } else 0f
                            val lblW = if (lbl.isNotEmpty()) PdfGen.measureMixedText(lbl, lblDp) else 0f
                            val valW = if (valTxt.isNotEmpty()) PdfGen.measureMixedText(valTxt, valDp) else blankW
                            val totalPairW = lblW + spaceW + valW

                            if (totalPairW <= availW || valTxt.isEmpty()) {
                                val startX = when (item.align.toPaintAlign()) {
                                    Paint.Align.LEFT -> mx + 1f
                                    Paint.Align.CENTER -> mx + ((cellW - totalPairW) / 2f).coerceAtLeast(1f)
                                    Paint.Align.RIGHT -> mx + (cellW - 1f - totalPairW).coerceAtLeast(1f)
                                }
                                val baseline = y + baselineOffsetInBand(if (lbl.isNotEmpty()) lblDp else valDp, baseRowH)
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
                                } else if (hasBlankFill) {
                                    val bStyle = if (item.blankFillStyle == TemplateBlankFillStyle.DOTTED_LINE) TemplateBorderStyle.DOTTED else TemplateBorderStyle.SOLID
                                    c.drawLine(curX, baseline + 1.8f, (curX + blankW).coerceAtMost(mx + cellW - 2f), baseline + 1.8f, makeBorderPaint(inkSecondary, 0.75f, bStyle))
                                }
                            } else {
                                // Wrap long meta item instead of shrinking to tiny text
                                val combined = if (lbl.isNotEmpty()) "$lbl $valTxt" else valTxt
                                val wrapped = wrapToLines(combined, valDp, availW, maxLines = 3)
                                val lh = lineHeightFor(valDp, 1.24f)
                                val neededH = wrapped.size * lh + 2f
                                if (neededH > rowUsedH) rowUsedH = neededH
                                val align = item.align.toPaintAlign()
                                val ax = alignX(mx + 1f, mx + cellW - 1f, align)
                                wrapped.forEachIndexed { idx, wLine ->
                                    val bl = y + idx * lh + baselineOffsetInBand(valDp, lh)
                                    PdfGen.drawMixedText(c, wLine, ax, bl, valDp, align)
                                    if (item.underlineValue && idx == wrapped.lastIndex) {
                                        drawUnderline(c, wLine, ax, bl + 2f, valDp, align, inkPrimary)
                                    }
                                }
                            }
                        }
                        mx += cellW
                    }
                    y += rowUsedH + row.spaceAfterPt.coerceIn(0f, 48f)
                }
            }

            // 4. Intro Blocks (supports multi-page slicing for non-table documents)
            if (doc.introBlocks.isNotEmpty()) {
                val blocksToDraw = if (!t.showTable) {
                    val s = slice.introBlockStart.coerceIn(0, doc.introBlocks.size)
                    val e = slice.introBlockEndExclusive.coerceIn(s, doc.introBlocks.size)
                    doc.introBlocks.subList(s, e)
                } else if (slice.includeHeader) {
                    doc.introBlocks
                } else {
                    emptyList()
                }
                if (blocksToDraw.isNotEmpty()) {
                    y = drawTextBlocks(ctx, c, blocksToDraw, left, right, y, doc.bnFontId, doc.enFontId, inkSecondary, isBw, darkPreview)
                }
            }

            // 5. Data Table (multi-level headers, body merges, auto row heights, border styles)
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

                val levels = doc.headerLevelCount.coerceIn(0, 3)
                val hasGroups = levels > 0
                val totalHeaderH = when {
                    levels >= 2 -> max(t.safeHeaderHeightPt, 24f + levels * 16f)
                    hasGroups -> max(t.safeHeaderHeightPt, 36f)
                    else -> t.safeHeaderHeightPt
                }
                val levelH = if (hasGroups) totalHeaderH / (levels + 1).toFloat() else totalHeaderH
                val tableTop = y
                val headerBottom = tableTop + totalHeaderH

                val bStyle = t.tableBorderStyle
                val outerPaint = makeBorderPaint(borderColor, max(t.safeBorderWidthPt, 0.8f), bStyle)
                val innerPaint = makeBorderPaint(innerBorderColor, t.safeBorderWidthPt, bStyle)

                // Group lookup per level (0 = top-most)
                val groupsByLevel = doc.headerGroups.groupBy { it.level.coerceIn(0, 2) }
                val minGroupLevelByCol = IntArray(cols.size) { Int.MAX_VALUE }
                doc.headerGroups.forEach { g ->
                    for (ci in g.startCol until (g.startCol + g.span).coerceAtMost(cols.size)) {
                        if (g.level < minGroupLevelByCol[ci]) minGroupLevelByCol[ci] = g.level
                    }
                }

                // Header background (table default + per-column tint)
                if (t.headerShading) {
                    if (hasGroups) {
                        c.drawRect(left, tableTop, right, tableTop + levels * levelH, makeFillPaint(headerBgColor))
                        c.drawRect(left, tableTop + levels * levelH, right, headerBottom, makeFillPaint(subHeaderBgColor))
                    } else {
                        c.drawRect(left, tableTop, right, headerBottom, makeFillPaint(headerBgColor))
                    }
                }
                cols.forEachIndexed { idx, col ->
                    if (col.headerBgHex.isNotBlank() && !isBw) {
                        val cFill = resolveFillHex(col.headerBgHex, headerBgColor, isBw, darkPreview)
                        val ct = if (hasGroups && minGroupLevelByCol[idx] != Int.MAX_VALUE) tableTop + levels * levelH else tableTop
                        c.drawRect(colX[idx], ct, colX[idx + 1], headerBottom, makeFillPaint(cFill))
                    }
                }

                // Draw group headers for each level (top -> inner)
                for (lvl in 0 until levels) {
                    val gTop = tableTop + lvl * levelH
                    val gBot = gTop + levelH
                    groupsByLevel[lvl].orEmpty().forEach { g ->
                        val gl = colX[g.startCol.coerceIn(0, cols.size)]
                        val gr = colX[(g.startCol + g.span).coerceIn(0, cols.size)]
                        drawCellText(
                            ctx, c, g.label, gl, gTop, gr, gBot,
                            t.safeHeaderFontPt, true, doc.bnFontId, doc.enFontId, inkPrimary, Paint.Align.CENTER, maxLines = 2
                        )
                        if (bStyle != TemplateBorderStyle.NONE) {
                            c.drawLine(gl, gBot, gr, gBot, innerPaint)
                        }
                    }
                }

                // Leaf column headers
                cols.forEachIndexed { idx, col ->
                    val cellT = if (hasGroups && minGroupLevelByCol[idx] != Int.MAX_VALUE) tableTop + levels * levelH else tableTop
                    drawCellText(
                        ctx, c, col.header, colX[idx], cellT, colX[idx + 1], headerBottom,
                        t.safeHeaderFontPt, true, doc.bnFontId, doc.enFontId, inkPrimary, Paint.Align.CENTER, maxLines = 3
                    )
                }

                // Vertical header dividers
                if (bStyle != TemplateBorderStyle.NONE) {
                    for (i in 1 until cols.size) {
                        var startY = tableTop
                        for (lvl in 0 until levels) {
                            val sameGroup = groupsByLevel[lvl].orEmpty().any { g -> i > g.startCol && i < g.startCol + g.span }
                            if (sameGroup) startY = tableTop + (lvl + 1) * levelH
                        }
                        c.drawLine(colX[i], startY, colX[i], headerBottom, innerPaint)
                    }
                    c.drawLine(left, headerBottom, right, headerBottom, outerPaint)
                }

                // Body rows with auto row heights & rowSpan/colSpan merges
                val sliceStart = slice.rowStart.coerceIn(0, doc.rows.size)
                val sliceEnd = slice.rowEndExclusive.coerceIn(sliceStart, doc.rows.size)
                val baseRowH = t.safeRowHeightPt
                val rowTops = HashMap<Int, Float>()
                val rowBots = HashMap<Int, Float>()
                var curY = headerBottom
                for (rIdx in sliceStart until sliceEnd) {
                    val rh = doc.rowHeights.getOrNull(rIdx) ?: baseRowH
                    rowTops[rIdx] = curY
                    rowBots[rIdx] = curY + rh
                    curY += rh
                }
                val bodyBottom = curY

                // Merge occupancy lookup (local to this page slice)
                val mergeByOrigin = hashMapOf<Pair<Int, Int>, TemplateCellMerge>()
                val skipCell = hashSetOf<Pair<Int, Int>>()
                doc.bodyMerges.forEach { m ->
                    if (m.rowIdx < sliceStart || m.rowIdx >= sliceEnd) return@forEach
                    val clippedRowSpan = m.rowSpan.coerceAtMost(sliceEnd - m.rowIdx)
                    val clippedColSpan = m.colSpan.coerceAtMost(cols.size - m.colIdx)
                    if (clippedRowSpan <= 1 && clippedColSpan <= 1) return@forEach
                    mergeByOrigin[m.rowIdx to m.colIdx] = m.copy(rowSpan = clippedRowSpan, colSpan = clippedColSpan)
                    for (r in m.rowIdx until m.rowIdx + clippedRowSpan) {
                        for (ci in m.colIdx until m.colIdx + clippedColSpan) {
                            if (r != m.rowIdx || ci != m.colIdx) skipCell.add(r to ci)
                        }
                    }
                }

                val zebraPaint = makeFillPaint(pal.zebraFill)
                for (rIdx in sliceStart until sliceEnd) {
                    val rTop = rowTops[rIdx] ?: continue
                    val rBot = rowBots[rIdx] ?: continue
                    if (t.zebraStriping && (rIdx - sliceStart) % 2 == 1) {
                        c.drawRect(left, rTop, right, rBot, zebraPaint)
                    }
                    cols.forEachIndexed { cIdx, col ->
                        if (col.cellBgHex.isNotBlank() && !isBw) {
                            val fill = resolveFillHex(col.cellBgHex, Color.TRANSPARENT, isBw, darkPreview)
                            if (fill != Color.TRANSPARENT) {
                                c.drawRect(colX[cIdx], rTop, colX[cIdx + 1], rBot, makeFillPaint(fill))
                            }
                        }
                    }
                }

                // Cell text (honoring merged spans)
                for (rIdx in sliceStart until sliceEnd) {
                    val row = doc.rows[rIdx]
                    cols.forEachIndexed { cIdx, col ->
                        if ((rIdx to cIdx) in skipCell) return@forEachIndexed
                        val cellText = row.cells.getOrNull(cIdx).orEmpty()
                        if (cellText.isNotEmpty()) {
                            val merge = mergeByOrigin[rIdx to cIdx]
                            val cL = colX[cIdx]
                            val cR = if (merge != null) colX[(cIdx + merge.colSpan).coerceAtMost(cols.size)] else colX[cIdx + 1]
                            val cT = rowTops[rIdx] ?: headerBottom
                            val cB = if (merge != null) rowBots[(rIdx + merge.rowSpan - 1).coerceAtMost(sliceEnd - 1)] ?: cT + baseRowH else rowBots[rIdx] ?: cT + baseRowH
                            val maxLinesAllowed = if (t.autoRowHeight) 10 else if ((cB - cT) >= 28f) 3 else 2
                            drawCellText(
                                ctx, c, cellText, cL, cT, cR, cB,
                                t.safeTableFontPt, col.bold, doc.bnFontId, doc.enFontId, inkPrimary,
                                col.align.toPaintAlign(), maxLines = maxLinesAllowed
                            )
                        }
                    }
                }

                // Body horizontal dividers (skipping segments inside rowSpan merges)
                if (bStyle != TemplateBorderStyle.NONE) {
                    for (rIdx in sliceStart until sliceEnd) {
                        val rBot = rowBots[rIdx] ?: continue
                        val isLast = rIdx == sliceEnd - 1
                        if (isLast) {
                            c.drawLine(left, rBot, right, rBot, innerPaint)
                        } else {
                            for (cIdx in cols.indices) {
                                val bridged = doc.bodyMerges.any { m ->
                                    rIdx >= m.rowIdx && rIdx < (m.rowIdx + m.rowSpan - 1) &&
                                        cIdx >= m.colIdx && cIdx < (m.colIdx + m.colSpan)
                                }
                                if (!bridged) {
                                    c.drawLine(colX[cIdx], rBot, colX[cIdx + 1], rBot, innerPaint)
                                }
                            }
                        }
                    }
                    // Body vertical dividers (skipping segments inside colSpan merges)
                    for (i in 1 until cols.size) {
                        for (rIdx in sliceStart until sliceEnd) {
                            val rTop = rowTops[rIdx] ?: continue
                            val rBot = rowBots[rIdx] ?: continue
                            val bridged = doc.bodyMerges.any { m ->
                                rIdx >= m.rowIdx && rIdx < (m.rowIdx + m.rowSpan) &&
                                    i > m.colIdx && i < (m.colIdx + m.colSpan)
                            }
                            if (!bridged) {
                                c.drawLine(colX[i], rTop, colX[i], rBot, innerPaint)
                            }
                        }
                    }
                }

                // Total row
                var tableBottom = bodyBottom
                if (slice.includeTotals && t.showTotalRow && doc.totalCells.isNotEmpty()) {
                    val totTop = bodyBottom
                    val totH = max(baseRowH, 22f)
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
                    if (bStyle != TemplateBorderStyle.NONE) {
                        c.drawLine(left, totTop, right, totTop, outerPaint)
                        val firstDiv = if (cols[0].totalMode in setOf(TemplateTotalMode.NONE, TemplateTotalMode.LABEL)) span else 1
                        for (i in firstDiv until cols.size) {
                            c.drawLine(colX[i], totTop, colX[i], totBottom, innerPaint)
                        }
                    }
                    tableBottom = totBottom
                }

                if (bStyle != TemplateBorderStyle.NONE) {
                    c.drawRect(left, tableTop, right, tableBottom, outerPaint)
                }
                y = tableBottom
            }

            // 6. Extra Sections + Closing Blocks + Signature Row
            if (slice.includeClosingAndSignatures) {
                if (doc.extraSections.isNotEmpty()) {
                    y = drawExtraSections(ctx, c, doc, left, right, y, bottomLimit, inkPrimary, inkSecondary, headerBgColor, borderColor, innerBorderColor, isBw, darkPreview)
                }
                if (doc.closingBlocks.isNotEmpty()) {
                    y += 8f
                    y = drawTextBlocks(ctx, c, doc.closingBlocks, left, right, y, doc.bnFontId, doc.enFontId, inkSecondary, isBw, darkPreview)
                }
                if (t.showSignatures && doc.signatureSlots.isNotEmpty()) {
                    drawSignatures(ctx, c, doc, sigBmp, left, right, y, bottomLimit, inkPrimary, inkSecondary, darkPreview, isBw)
                }
            }

            // 6b. Bottom & Custom-positioned Foreground Logos
            val bottomAnchorY = bottomLimit - 6f
            var bLeftCursor = left
            var bRightCursor = right
            val bCenter = foregroundLogos.filter { it.first.position == TemplateLogoPosition.BOTTOM_CENTER }
            if (bCenter.isNotEmpty()) {
                val gap = 10f
                val totalW = bCenter.sumOf { it.first.safeWidthPt.toDouble() }.toFloat() + gap * (bCenter.size - 1)
                var cx = (left + right - totalW) / 2f
                bCenter.forEach { (slot, asset) ->
                    drawLoadedLogo(slot, asset, cx + slot.offsetXPt, bottomAnchorY - slot.safeHeightPt + slot.offsetYPt)
                    cx += slot.safeWidthPt + gap
                }
            }
            foregroundLogos.forEach { (slot, asset) ->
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

    private fun drawExtraSections(
        ctx: Context?,
        c: Canvas,
        doc: TemplateDocumentSpec,
        left: Float,
        right: Float,
        startY: Float,
        bottomLimit: Float,
        inkPrimary: Int,
        inkSecondary: Int,
        headerBgColor: Int,
        borderColor: Int,
        innerBorderColor: Int,
        isBw: Boolean,
        darkPreview: Boolean
    ): Float {
        var y = startY
        val contentW = (right - left).coerceAtLeast(80f)
        val t = doc.template
        doc.extraSections.forEach { sec ->
            if (y > bottomLimit - 24f) return y
            y += sec.spaceBeforePt.coerceIn(0f, 48f)
            if (sec.title.isNotBlank()) {
                val tp = PdfGen.dualPaint(ctx, (t.safeTableFontPt + 0.8f).coerceAtMost(14f), true, doc.bnFontId, doc.enFontId, inkPrimary)
                val lh = lineHeightFor(tp, 1.28f)
                PdfGen.drawMixedText(c, TemplateMakerDataBindings.stripUnresolvedTokens(sec.title), left, y + baselineOffsetInBand(tp, lh), tp, Paint.Align.LEFT)
                y += lh + 2f
            }
            when (sec.kind) {
                TemplateExtraSectionKind.TEXT -> {
                    if (sec.bodyText.isNotBlank()) {
                        val blk = TemplateTextBlock(text = sec.bodyText, fontPt = t.safeTableFontPt, align = TemplateAlign.LEFT, spaceAfterPt = 4f)
                        y = drawTextBlocks(ctx, c, listOf(blk), left, right, y, doc.bnFontId, doc.enFontId, inkSecondary, isBw, darkPreview)
                    }
                }
                TemplateExtraSectionKind.CHECKLIST -> {
                    val dp = PdfGen.dualPaint(ctx, t.safeTableFontPt, false, doc.bnFontId, doc.enFontId, inkSecondary)
                    val lh = lineHeightFor(dp, 1.38f)
                    sec.items.forEach { rawItem ->
                        if (y + lh > bottomLimit) return@forEach
                        val boxSz = (t.safeTableFontPt * 0.85f).coerceIn(7f, 11f)
                        val boxY = y + (lh - boxSz) / 2f
                        c.drawRect(left + 2f, boxY, left + 2f + boxSz, boxY + boxSz, makeStrokePaint(inkPrimary, 0.75f))
                        PdfGen.drawMixedText(
                            c,
                            TemplateMakerDataBindings.stripUnresolvedTokens(rawItem),
                            left + boxSz + 7f,
                            y + baselineOffsetInBand(dp, lh),
                            dp,
                            Paint.Align.LEFT
                        )
                        y += lh
                    }
                }
                TemplateExtraSectionKind.PHOTO_BOX -> {
                    val bw = 72f
                    val bh = 86f
                    val bx = right - bw
                    c.drawRect(bx, y, bx + bw, y + bh, makeBorderPaint(borderColor, 0.75f, TemplateBorderStyle.DASHED))
                    drawCellText(
                        ctx, c, sec.bodyText.ifBlank { "ছবি" }, bx, y, bx + bw, y + bh,
                        8.5f, false, doc.bnFontId, doc.enFontId, inkSecondary, Paint.Align.CENTER, maxLines = 2
                    )
                    y += bh + 4f
                }
                TemplateExtraSectionKind.TABLE -> {
                    val cols = sec.columns.ifEmpty {
                        val maxCols = sec.rows.maxOfOrNull { it.size } ?: 2
                        List(maxCols.coerceAtLeast(1)) { TemplateColumnDef("sc_$it", "", 1f) }
                    }
                    val wSum = cols.sumOf { it.widthWeight.coerceAtLeast(0.3f).toDouble() }.toFloat().coerceAtLeast(1f)
                    val cx = FloatArray(cols.size + 1)
                    cx[0] = left
                    cols.forEachIndexed { idx, col -> cx[idx + 1] = cx[idx] + contentW * (col.widthWeight.coerceAtLeast(0.3f) / wSum) }
                    cx[cols.size] = right
                    val oPaint = makeBorderPaint(borderColor, 0.75f, sec.borderStyle)
                    val iPaint = makeBorderPaint(innerBorderColor, 0.6f, sec.borderStyle)
                    val topY = y
                    if (cols.any { it.header.isNotBlank() }) {
                        val hh = 22f
                        c.drawRect(left, y, right, y + hh, makeFillPaint(headerBgColor))
                        cols.forEachIndexed { idx, col ->
                            drawCellText(ctx, c, col.header, cx[idx], y, cx[idx + 1], y + hh, t.safeTableFontPt, true, doc.bnFontId, doc.enFontId, inkPrimary, Paint.Align.CENTER, maxLines = 2)
                            if (idx > 0 && sec.borderStyle != TemplateBorderStyle.NONE) c.drawLine(cx[idx], y, cx[idx], y + hh, iPaint)
                        }
                        if (sec.borderStyle != TemplateBorderStyle.NONE) c.drawLine(left, y + hh, right, y + hh, oPaint)
                        y += hh
                    }
                    val bodyStart = y
                    val rh = max(20f, t.safeRowHeightPt * 0.9f)
                    sec.rows.forEach { r ->
                        if (y + rh > bottomLimit) return@forEach
                        cols.forEachIndexed { cIdx, col ->
                            val txt = r.getOrNull(cIdx).orEmpty()
                            if (txt.isNotBlank()) {
                                drawCellText(ctx, c, txt, cx[cIdx], y, cx[cIdx + 1], y + rh, t.safeTableFontPt, col.bold, doc.bnFontId, doc.enFontId, inkPrimary, col.align.toPaintAlign(), maxLines = 3)
                            }
                        }
                        if (sec.borderStyle != TemplateBorderStyle.NONE) c.drawLine(left, y + rh, right, y + rh, iPaint)
                        y += rh
                    }
                    if (sec.borderStyle != TemplateBorderStyle.NONE) {
                        for (i in 1 until cols.size) c.drawLine(cx[i], bodyStart, cx[i], y, iPaint)
                        c.drawRect(left, topY, right, y, oPaint)
                    }
                }
            }
        }
        return y
    }

    private fun drawRichRunsLine(
        ctx: Context?,
        c: Canvas,
        rawLine: String,
        left: Float,
        right: Float,
        baseline: Float,
        fontPt: Float,
        baseBold: Boolean,
        baseItalic: Boolean,
        baseUnderline: Boolean,
        bnFontId: String,
        enFontId: String,
        color: Int,
        align: Paint.Align
    ) {
        val runs = TemplateMakerPlanner.parseInlineRichRuns(rawLine)
        if (runs.isEmpty()) return
        val segments = runs.map { run ->
            val dp = makeStyledDualPaint(ctx, fontPt, baseBold || run.bold, baseItalic || run.italic, bnFontId, enFontId, color)
            Triple(run, dp, PdfGen.measureMixedText(run.text, dp))
        }
        val totalW = segments.sumOf { it.third.toDouble() }.toFloat()
        var curX = when (align) {
            Paint.Align.LEFT -> left
            Paint.Align.CENTER -> (left + right - totalW) / 2f
            Paint.Align.RIGHT -> right - totalW
        }
        segments.forEach { (run, dp, w) ->
            PdfGen.drawMixedText(c, run.text, curX, baseline, dp, Paint.Align.LEFT)
            if (baseUnderline || run.underline) {
                c.drawLine(curX, baseline + 2f, curX + w, baseline + 2f, makeStrokePaint(color, 0.7f))
            }
            curX += w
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
            val fontPt = b.fontPt.coerceIn(6f, 30f)
            val col = resolveInkHex(b.colorHex, defaultColor, isBw, darkPreview)
            val dp = makeStyledDualPaint(ctx, fontPt, b.bold, b.italic, bnFontId, enFontId, col)
            val blkLeft = left + b.leftIndentPt.coerceIn(0f, contentW * 0.35f)
            val blkRight = right - b.rightIndentPt.coerceIn(0f, contentW * 0.35f)
            val blkW = (blkRight - blkLeft).coerceAtLeast(60f)
            val usesFirstIndent = b.align == TemplateAlign.LEFT || b.align == TemplateAlign.JUSTIFY
            val firstIndent = if (usesFirstIndent) b.firstLineIndentPt.coerceIn(0f, blkW * 0.4f) else 0f
            val hasMarkup = b.text.contains('*') || b.text.contains("__")
            val textForWrap = if (hasMarkup) TemplateMakerPlanner.stripInlineMarkup(b.text) else b.text
            val lines = wrapParagraphLines(
                if (hasMarkup) b.text else textForWrap,
                dp,
                (blkW - firstIndent).coerceAtLeast(48f),
                blkW,
                maxLines = 48
            )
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
                val lineHasMarkup = wl.text.contains('*') || wl.text.contains("__")
                if (lineHasMarkup) {
                    drawRichRunsLine(ctx, c, wl.text, lineLeft, blkRight, baseline, fontPt, b.bold, b.italic, b.underline, bnFontId, enFontId, col, if (b.align == TemplateAlign.JUSTIFY) Paint.Align.LEFT else align)
                } else if (b.align == TemplateAlign.JUSTIFY && !wl.isParaEnd) {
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
        alignBottom: Boolean = false,
        alpha: Int = 255
    ) {
        if (bmp.isRecycled || bmp.width <= 0 || bmp.height <= 0) return
        val scale = min(boxW / bmp.width.toFloat(), boxH / bmp.height.toFloat())
        val dw = bmp.width * scale
        val dh = bmp.height * scale
        val dl = boxLeft + (boxW - dw) / 2f
        val dt = if (alignBottom) boxTop + (boxH - dh) else boxTop + (boxH - dh) / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            this.colorFilter = colorFilter
            this.alpha = alpha.coerceIn(10, 255)
        }
        c.drawBitmap(bmp, null, RectF(dl, dt, dl + dw, dt + dh), paint)
    }
}
