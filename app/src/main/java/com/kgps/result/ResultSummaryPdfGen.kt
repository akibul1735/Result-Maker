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
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.min

object ResultSummaryPdfGen {

    private val COL_WEIGHTS = floatArrayOf(
        0.078f, // ক্রমিক নং
        0.088f, // শ্রেণি
        0.124f, // মোট শিক্ষার্থী
        0.168f, // অংশগ্রহণকারী শিক্ষার্থী
        0.106f, // কৃতকার্য
        0.114f, // অকৃতকার্য
        0.126f, // কৃতকার্যের হার
        0.196f  // মন্তব্য
    )

    private val COL_HEADERS = listOf(
        listOf("ক্রমিক", "নং"),
        listOf("শ্রেণি"),
        listOf("মোট", "শিক্ষার্থী"),
        listOf("অংশগ্রহণকারী", "শিক্ষার্থী"),
        listOf("কৃতকার্য"),
        listOf("অকৃতকার্য"),
        listOf("কৃতকার্যের", "হার"),
        listOf("মন্তব্য")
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

    fun renderPageBitmap(
        ctx: Context,
        doc: ResultSummaryDocumentSpec,
        scale: Float = 2.5f,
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
        drawPage(ctx, canvas, doc, darkPreview = darkPreview)
        return bmp
    }

    fun renderPageRegionBitmap(
        ctx: Context,
        doc: ResultSummaryDocumentSpec,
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
        val maxDim = 3072f
        val clampRatio = minOf(1f, maxDim / rawW.toFloat(), maxDim / rawH.toFloat())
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
        drawPage(ctx, canvas, doc, darkPreview = darkPreview)
        return bmp
    }

    fun write(
        ctx: Context,
        doc: ResultSummaryDocumentSpec,
        out: OutputStream
    ) {
        val pdf = PdfDocument()
        try {
            val page = pdf.startPage(
                PdfDocument.PageInfo.Builder(doc.pageWidthPt, doc.pageHeightPt, 1).create()
            )
            page.canvas.drawColor(Color.WHITE)
            drawPage(ctx, page.canvas, doc, darkPreview = false)
            pdf.finishPage(page)
            pdf.writeTo(out)
        } finally {
            pdf.close()
        }
    }

    fun print(
        ctx: Context,
        doc: ResultSummaryDocumentSpec,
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
                    .setPageCount(1)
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
        printManager.print(
            jobName,
            adapter,
            PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4.asPortrait())
                .build()
        )
    }

    private val bundledAssetCache = ConcurrentHashMap<String, Bitmap>()

    private fun loadBundledAsset(ctx: Context, assetPath: String): Bitmap? {
        bundledAssetCache[assetPath]?.takeIf { !it.isRecycled }?.let { return it }
        return runCatching {
            ctx.assets.open(assetPath).use { stream -> BitmapFactory.decodeStream(stream) }
        }.getOrNull()?.also { bmp ->
            bundledAssetCache[assetPath] = bmp
        }
    }

    private data class LoadedAsset(
        val bitmap: Bitmap,
        val shouldRecycle: Boolean,
        val isLineArt: Boolean
    )

    private fun loadHeaderAsset(
        ctx: Context?,
        asset: ResultSummaryHeaderAsset,
        isLogoBw: Boolean
    ): LoadedAsset? {
        if (ctx == null) return null
        return when (asset) {
            ResultSummaryHeaderAsset.GOVT_SEAL ->
                loadBundledAsset(ctx, "testimonial/govt_seal.png")?.let {
                    LoadedAsset(it, shouldRecycle = false, isLineArt = false)
                }

            ResultSummaryHeaderAsset.DPE_LOGO ->
                PdfGen.resolveLogoBitmap(ctx, if (isLogoBw) "simple" else "color")?.let {
                    LoadedAsset(it, shouldRecycle = false, isLineArt = isLogoBw)
                }

            ResultSummaryHeaderAsset.CUSTOM_SEAL ->
                ResultSummaryLocalStore.loadCustomSealBitmap(ctx)?.let {
                    LoadedAsset(it, shouldRecycle = true, isLineArt = false)
                }

            ResultSummaryHeaderAsset.HUB_WATERMARK ->
                SignatureHubStore.loadSingleTermWatermarkBitmap(ctx)?.let {
                    LoadedAsset(it, shouldRecycle = true, isLineArt = false)
                }
        }
    }

    internal fun drawPage(
        ctx: Context?,
        c: Canvas,
        doc: ResultSummaryDocumentSpec,
        darkPreview: Boolean = false
    ) {
        val cfg = doc.config
        val pal = DocPreviewTheme.palette(darkPreview)
        val isBw = cfg.colorMode == ResultSummaryColorMode.BW

        val inkPrimary = if (isBw && !darkPreview) Color.BLACK else pal.inkPrimary
        val inkSecondary = if (isBw && !darkPreview) 0xFF1A1A1A.toInt() else pal.inkSecondary
        val accentColor = when {
            isBw -> pal.borderStrong
            darkPreview -> pal.tealAccent
            else -> pal.tealDark
        }

        val outerBorderPaint = makeStrokePaint(
            if (isBw && !darkPreview) Color.BLACK else pal.borderStrong,
            1.15f
        )
        val innerBorderPaint = makeStrokePaint(
            if (isBw && !darkPreview) 0xFF1F2937.toInt() else pal.borderMedium,
            0.70f
        )
        val sectionRulePaint = makeStrokePaint(
            if (isBw && !darkPreview) Color.BLACK else pal.borderStrong,
            0.95f
        )
        val headerBgPaint = makeFillPaint(
            when {
                isBw && !darkPreview -> 0xFFECEFF3.toInt()
                isBw && darkPreview -> pal.headerFill
                darkPreview -> pal.softTealFill
                else -> 0xFFE6F4F1.toInt()
            }
        )
        val totalBgPaint = makeFillPaint(
            when {
                isBw && !darkPreview -> 0xFFF3F4F6.toInt()
                isBw && darkPreview -> pal.subHeaderFill
                darkPreview -> pal.subHeaderFill
                else -> 0xFFF2FBF9.toInt()
            }
        )
        val zebraBgPaint = makeFillPaint(pal.zebraFill)

        val pageW = doc.pageWidthPt.toFloat()
        val pageH = doc.pageHeightPt.toFloat()
        val left = cfg.safeMarginLeftPt
        val right = (pageW - cfg.safeMarginRightPt).coerceAtLeast(left + 260f)
        val contentW = right - left
        val centerX = left + contentW / 2f
        val topStart = cfg.safeMarginTopPt + cfg.safeHeaderTopGapPt
        val bottomLimit = (pageH - cfg.safeMarginBottomPt).coerceAtLeast(topStart + 260f)

        val isLogoBw = cfg.logoColorMode == ResultSummaryLogoColorMode.BW
        val leftLogoAsset = if (cfg.showLeftLogo) loadHeaderAsset(ctx, cfg.leftLogoAsset, isLogoBw) else null
        val rightLogoAsset = if (cfg.showRightLogo) loadHeaderAsset(ctx, cfg.rightLogoAsset, isLogoBw) else null
        val sigBitmap = if (ctx != null && cfg.showSignatureBlock && cfg.showSignatureImage) {
            SignatureHubStore.loadHeadmasterSignatureBitmap(ctx)
        } else {
            null
        }

        try {
            // ---------- 1. Letterhead Pad Header (Left Seal · School Name/Address · Right Logo) ----------
            val logoSize = cfg.safeLogoSizePt
            val hasAnySideLogo = leftLogoAsset != null || rightLogoAsset != null
            val sideReserve = if (hasAnySideLogo) logoSize + 10f else 0f
            val padTextMaxW = (contentW - sideReserve * 2f).coerceAtLeast(contentW * 0.56f)

            val schoolDp = PdfGen.dualPaint(ctx, 16.5f, true, doc.bnFontId, doc.enFontId, inkPrimary)
            PdfGen.shrinkMixedToFit(schoolDp, doc.schoolName, padTextMaxW, step = 0.25f, minSize = 10.5f)
            val schoolLines = wrapToLines(doc.schoolName, schoolDp, padTextMaxW, maxLines = 2)
            val schoolLineH = lineHeightFor(schoolDp, 1.24f)

            val addressDp = PdfGen.dualPaint(ctx, 12.0f, false, doc.bnFontId, doc.enFontId, inkSecondary)
            val addressText = doc.schoolAddress.trim()
            if (addressText.isNotEmpty()) {
                PdfGen.shrinkMixedToFit(addressDp, addressText, padTextMaxW, step = 0.25f, minSize = 8.6f)
            }
            val addressLineH = if (addressText.isNotEmpty()) lineHeightFor(addressDp, 1.24f) else 0f

            val identityTextH = schoolLines.size * schoolLineH +
                if (addressText.isNotEmpty()) addressLineH + 2f else 0f
            val padBandH = max(identityTextH, if (hasAnySideLogo) logoSize else 0f)
            val padBandTop = topStart
            val padBandBottom = padBandTop + padBandH

            if (leftLogoAsset != null) {
                drawFittedBitmap(
                    c = c,
                    bmp = leftLogoAsset.bitmap,
                    boxLeft = left,
                    boxTop = padBandTop + (padBandH - logoSize) / 2f,
                    boxW = logoSize,
                    boxH = logoSize,
                    colorFilter = if (leftLogoAsset.isLineArt) {
                        DocPreviewTheme.resolveLineArtFilter(darkPreview, isLogoBw)
                    } else {
                        DocPreviewTheme.resolveColorAssetFilter(darkPreview, isLogoBw)
                    }
                )
            }
            if (rightLogoAsset != null) {
                drawFittedBitmap(
                    c = c,
                    bmp = rightLogoAsset.bitmap,
                    boxLeft = right - logoSize,
                    boxTop = padBandTop + (padBandH - logoSize) / 2f,
                    boxW = logoSize,
                    boxH = logoSize,
                    colorFilter = if (rightLogoAsset.isLineArt) {
                        DocPreviewTheme.resolveLineArtFilter(darkPreview, isLogoBw)
                    } else {
                        DocPreviewTheme.resolveColorAssetFilter(darkPreview, isLogoBw)
                    }
                )
            }

            var textY = padBandTop + (padBandH - identityTextH) / 2f
            schoolLines.forEach { line ->
                val baseline = textY + baselineOffsetInBand(schoolDp, schoolLineH)
                PdfGen.drawMixedText(c, line, centerX, baseline, schoolDp, Paint.Align.CENTER)
                textY += schoolLineH
            }
            if (addressText.isNotEmpty()) {
                val baseline = textY + 1f + baselineOffsetInBand(addressDp, addressLineH)
                PdfGen.drawMixedText(c, addressText, centerX, baseline, addressDp, Paint.Align.CENTER)
            }

            var curY = padBandBottom
            if (cfg.showPadDivider) {
                val divY = curY + 7f
                val padInk = pal.inkBlack
                when (cfg.padDividerStyle) {
                    ResultSummaryPadLineStyle.SINGLE -> {
                        c.drawLine(left, divY, right, divY, makeStrokePaint(padInk, 1.35f))
                        curY = divY + 1.5f
                    }

                    ResultSummaryPadLineStyle.DOUBLE -> {
                        c.drawLine(left, divY, right, divY, makeStrokePaint(padInk, 1.75f))
                        c.drawLine(left, divY + 3.1f, right, divY + 3.1f, makeStrokePaint(padInk, 0.70f))
                        curY = divY + 4.0f
                    }

                    ResultSummaryPadLineStyle.THICK -> {
                        c.drawLine(left, divY, right, divY, makeStrokePaint(padInk, 2.50f))
                        curY = divY + 2.0f
                    }
                }
            }
            curY += cfg.safePadDividerGapBelowPt

            // Exam Title Line (centered across full content width below pad divider)
            val titleDp = PdfGen.dualPaint(ctx, 13.2f, true, doc.bnFontId, doc.enFontId, accentColor)
            PdfGen.shrinkMixedToFit(titleDp, doc.titleLine, contentW, step = 0.25f, minSize = 9.2f)
            val titleLines = wrapToLines(doc.titleLine, titleDp, contentW, maxLines = 2)
            val titleLineH = lineHeightFor(titleDp, 1.24f)
            var widestTitleLine = 0f
            titleLines.forEach { line ->
                widestTitleLine = max(widestTitleLine, PdfGen.measureMixedText(line, titleDp))
                val baseline = curY + baselineOffsetInBand(titleDp, titleLineH)
                PdfGen.drawMixedText(c, line, centerX, baseline, titleDp, Paint.Align.CENTER)
                curY += titleLineH
            }
            if (cfg.showTitleRule) {
                val ruleY = curY + 2.5f
                val ruleHalf = ((widestTitleLine + 24f) / 2f)
                    .coerceIn(contentW * 0.22f, contentW * 0.50f)
                c.drawLine(centerX - ruleHalf, ruleY, centerX + ruleHalf, ruleY, makeStrokePaint(accentColor, 1.2f))
                c.drawLine(
                    centerX - ruleHalf * 0.82f,
                    ruleY + 2.5f,
                    centerX + ruleHalf * 0.82f,
                    ruleY + 2.5f,
                    makeStrokePaint(accentColor, 0.45f)
                )
                curY += 7f
            }

            val tableTop = curY + 14f

            // ---------- 2. Signature Block Metrics (for safe page fit) ----------
            val sigBlockW = (contentW * 0.45f).coerceIn(176f, 240f)
            val hasSigImg = cfg.showSignatureImage &&
                sigBitmap != null && !sigBitmap.isRecycled &&
                sigBitmap.width > 0 && sigBitmap.height > 0
            val sigScale = cfg.safeSignatureScale
            val sigDrawBoxW = (118f * sigScale).coerceIn(64f, sigBlockW * 0.90f)
            val sigDrawBoxH = (38f * sigScale).coerceIn(22f, 68f)
            val sigDateText = if (cfg.showSignatureDate) {
                ResultSummaryPlanner.formatDigits(cfg.signatureDateText.trim(), cfg.numeralMode)
            } else {
                ""
            }
            val sigTitleText = if (cfg.showSignatureTitle) {
                cfg.signatureTitle.trim().ifBlank { "প্রধান শিক্ষকের স্বাক্ষর" }
            } else {
                ""
            }
            val hasUpperSigParts = hasSigImg || sigDateText.isNotEmpty() || cfg.showSignatureLine || sigTitleText.isNotEmpty()
            val sigAreaH = when {
                hasSigImg -> sigDrawBoxH + 4f
                cfg.showSignatureLine || sigTitleText.isNotEmpty() || sigDateText.isNotEmpty() -> 26f
                else -> 0f
            }
            val sigDateH = if (sigDateText.isNotEmpty()) 14f else 0f
            val sigLineH = if (cfg.showSignatureLine) 6f else if (sigTitleText.isNotEmpty() || sigDateText.isNotEmpty()) 2f else 0f
            val sigTitleH = if (sigTitleText.isNotEmpty()) 16f else 0f
            val stampLines = if (cfg.showStampBlock) doc.stampLines else emptyList()
            val stampLineSpacing = 14.5f
            val stampTopGap = if (stampLines.isNotEmpty() && hasUpperSigParts) 14f else 0f
            val stampBlockH = if (stampLines.isNotEmpty()) {
                stampTopGap + stampLines.size * stampLineSpacing
            } else {
                0f
            }
            val hasAnySigContent = hasUpperSigParts || stampLines.isNotEmpty()
            val totalSigBlockH = if (cfg.showSignatureBlock && hasAnySigContent) {
                sigAreaH + sigDateH + sigLineH + sigTitleH + stampBlockH
            } else {
                0f
            }

            // ---------- 3. 8-Column Centered Table ----------
            val colX = FloatArray(COL_WEIGHTS.size + 1)
            colX[0] = left
            for (i in COL_WEIGHTS.indices) {
                colX[i + 1] = colX[i] + contentW * COL_WEIGHTS[i]
            }
            colX[COL_WEIGHTS.size] = right

            val baseFontPt = cfg.safeTableFontPt
            val headerFontPt = (baseFontPt * 0.94f).coerceIn(7.8f, 13.0f)
            val headerRowH = (headerFontPt * 3.85f).coerceIn(36f, 54f)

            val reserveAfterTable = if (cfg.showSignatureBlock) totalSigBlockH + 22f else 8f
            val availRowsH = (bottomLimit - tableTop - headerRowH - reserveAfterTable).coerceAtLeast(110f)
            val rowSlots = (doc.rows.size + 1).coerceAtLeast(1)
            val effRowH = min(cfg.safeRowHeightPt, availRowsH / rowSlots).coerceAtLeast(20f)
            val effTotalRowH = min(cfg.safeRowHeightPt, effRowH * 1.04f).coerceAtLeast(22f)
            val effBodyFontPt = min(baseFontPt, effRowH * 0.44f).coerceIn(7.5f, 15.0f)

            val headerBottom = tableTop + headerRowH
            if (cfg.headerShading) {
                c.drawRect(left, tableTop, right, headerBottom, headerBgPaint)
            }

            val headerTextColor = if (!isBw && !darkPreview) pal.tealDark else inkPrimary
            for (colIdx in COL_HEADERS.indices) {
                val cellL = colX[colIdx]
                val cellR = colX[colIdx + 1]
                val lines = COL_HEADERS[colIdx]
                val hDp = PdfGen.dualPaint(ctx, headerFontPt, true, doc.bnFontId, doc.enFontId, headerTextColor)
                val maxLineW = lines.maxOfOrNull { PdfGen.measureMixedText(it, hDp) } ?: 0f
                if (maxLineW > (cellR - cellL - 5f)) {
                    val widest = lines.maxBy { PdfGen.measureMixedText(it, hDp) }
                    PdfGen.shrinkMixedToFit(hDp, widest, (cellR - cellL - 5f).coerceAtLeast(12f), step = 0.2f, minSize = 6.2f)
                }
                drawLinesInCell(
                    c = c,
                    lines = lines,
                    cellL = cellL,
                    cellT = tableTop,
                    cellR = cellR,
                    cellB = headerBottom,
                    dp = hDp,
                    align = Paint.Align.CENTER,
                    padX = 2.5f
                )
            }

            val remarkAlign = if (cfg.remarkAlign == ResultSummaryRemarkAlign.LEFT) {
                Paint.Align.LEFT
            } else {
                Paint.Align.CENTER
            }

            var rowTop = headerBottom
            doc.rows.forEachIndexed { idx, row ->
                val rowBottom = rowTop + effRowH
                if (cfg.zebraStriping && idx % 2 == 1) {
                    c.drawRect(left, rowTop, right, rowBottom, zebraBgPaint)
                }
                val values = listOf(
                    row.serialText,
                    row.classLabelText,
                    row.totalDisplay,
                    row.appearedDisplay,
                    row.passedDisplay,
                    row.failedDisplay,
                    row.passRateDisplay
                )
                for (colIdx in values.indices) {
                    val txt = values[colIdx]
                    if (txt.isEmpty()) continue
                    val cellL = colX[colIdx]
                    val cellR = colX[colIdx + 1]
                    val dp = PdfGen.dualPaint(
                        ctx,
                        effBodyFontPt,
                        bold = (colIdx == 6), // crisp emphasis on pass rate
                        doc.bnFontId,
                        doc.enFontId,
                        inkPrimary
                    )
                    PdfGen.shrinkMixedToFit(dp, txt, (cellR - cellL - 5f).coerceAtLeast(10f), step = 0.2f, minSize = 6.4f)
                    drawLinesInCell(
                        c = c,
                        lines = listOf(txt),
                        cellL = cellL,
                        cellT = rowTop,
                        cellR = cellR,
                        cellB = rowBottom,
                        dp = dp,
                        align = Paint.Align.CENTER,
                        padX = 2.5f
                    )
                }
                drawRemarkCell(
                    ctx = ctx,
                    c = c,
                    text = row.remarkDisplay,
                    cellL = colX[7],
                    cellT = rowTop,
                    cellR = colX[8],
                    cellB = rowBottom,
                    fontPt = (effBodyFontPt * 0.90f).coerceAtLeast(7.0f),
                    bnFontId = doc.bnFontId,
                    enFontId = doc.enFontId,
                    color = inkSecondary,
                    align = remarkAlign,
                    bold = false
                )
                c.drawLine(left, rowBottom, right, rowBottom, innerBorderPaint)
                rowTop = rowBottom
            }

            // Total Row ("মোট" centered across merged columns 0..1)
            val totalRowTop = rowTop
            val totalRowBottom = totalRowTop + effTotalRowH
            if (cfg.headerShading) {
                c.drawRect(left, totalRowTop, right, totalRowBottom, totalBgPaint)
            }
            val totalLabelDp = PdfGen.dualPaint(ctx, effBodyFontPt, true, doc.bnFontId, doc.enFontId, inkPrimary)
            drawLinesInCell(
                c = c,
                lines = listOf("মোট"),
                cellL = colX[0],
                cellT = totalRowTop,
                cellR = colX[2],
                cellB = totalRowBottom,
                dp = totalLabelDp,
                align = Paint.Align.CENTER,
                padX = 3f
            )
            val totalValues = listOf(
                2 to doc.totals.totalDisplay,
                3 to doc.totals.appearedDisplay,
                4 to doc.totals.passedDisplay,
                5 to doc.totals.failedDisplay,
                6 to doc.totals.passRateDisplay
            )
            totalValues.forEach { (colIdx, txt) ->
                if (txt.isEmpty()) return@forEach
                val cellL = colX[colIdx]
                val cellR = colX[colIdx + 1]
                val dp = PdfGen.dualPaint(ctx, effBodyFontPt, true, doc.bnFontId, doc.enFontId, inkPrimary)
                PdfGen.shrinkMixedToFit(dp, txt, (cellR - cellL - 5f).coerceAtLeast(10f), step = 0.2f, minSize = 6.4f)
                drawLinesInCell(
                    c = c,
                    lines = listOf(txt),
                    cellL = cellL,
                    cellT = totalRowTop,
                    cellR = cellR,
                    cellB = totalRowBottom,
                    dp = dp,
                    align = Paint.Align.CENTER,
                    padX = 2.5f
                )
            }
            drawRemarkCell(
                ctx = ctx,
                c = c,
                text = doc.totals.remarkDisplay,
                cellL = colX[7],
                cellT = totalRowTop,
                cellR = colX[8],
                cellB = totalRowBottom,
                fontPt = (effBodyFontPt * 0.88f).coerceAtLeast(7.0f),
                bnFontId = doc.bnFontId,
                enFontId = doc.enFontId,
                color = inkPrimary,
                align = remarkAlign,
                bold = true
            )

            // Crisp Table Borders
            c.drawLine(left, headerBottom, right, headerBottom, sectionRulePaint)
            c.drawLine(left, totalRowTop, right, totalRowTop, sectionRulePaint)
            // Column 1 divider stops at total row so "মোট" spans ক্রমিক নং + শ্রেণি
            c.drawLine(colX[1], tableTop, colX[1], totalRowTop, innerBorderPaint)
            for (i in 2 until COL_WEIGHTS.size) {
                c.drawLine(colX[i], tableTop, colX[i], totalRowBottom, innerBorderPaint)
            }
            c.drawRect(left, tableTop, right, totalRowBottom, outerBorderPaint)

            // ---------- 4. Bottom-Right Signature & Stamp Block ----------
            if (cfg.showSignatureBlock && hasAnySigContent) {
                val sigCenterX = right - sigBlockW / 2f - 4f
                val maxBlockTop = (bottomLimit - totalSigBlockH - 4f).coerceAtLeast(totalRowBottom + 12f)
                val desiredTop = totalRowBottom + cfg.safeSignatureTopGapPt - sigAreaH + 20f
                val blockTop = desiredTop.coerceIn(totalRowBottom + 12f, maxBlockTop)

                var sy = blockTop
                if (hasSigImg && sigBitmap != null) {
                    drawFittedBitmap(
                        c = c,
                        bmp = sigBitmap,
                        boxLeft = sigCenterX - sigDrawBoxW / 2f,
                        boxTop = sy + (sigAreaH - sigDrawBoxH - 2f).coerceAtLeast(0f),
                        boxW = sigDrawBoxW,
                        boxH = sigDrawBoxH,
                        colorFilter = DocPreviewTheme.resolveLineArtFilter(darkPreview, isBw),
                        alignBottom = true
                    )
                }
                sy += sigAreaH

                if (sigDateText.isNotEmpty()) {
                    val dateDp = PdfGen.dualPaint(ctx, 9.2f, false, doc.bnFontId, doc.enFontId, inkSecondary)
                    PdfGen.shrinkMixedToFit(dateDp, sigDateText, sigBlockW, step = 0.2f, minSize = 7.0f)
                    PdfGen.drawMixedText(
                        c,
                        sigDateText,
                        sigCenterX,
                        sy + baselineOffsetInBand(dateDp, sigDateH),
                        dateDp,
                        Paint.Align.CENTER
                    )
                    sy += sigDateH
                }

                if (cfg.showSignatureLine) {
                    val lineHalf = min(sigBlockW * 0.42f, 84f)
                    val linePaint = makeStrokePaint(inkPrimary, 0.85f)
                    c.drawLine(sigCenterX - lineHalf, sy + 1.5f, sigCenterX + lineHalf, sy + 1.5f, linePaint)
                }
                sy += sigLineH

                if (sigTitleText.isNotEmpty()) {
                    val sigTitleDp = PdfGen.dualPaint(ctx, 10.6f, true, doc.bnFontId, doc.enFontId, inkPrimary)
                    PdfGen.shrinkMixedToFit(sigTitleDp, sigTitleText, sigBlockW, step = 0.2f, minSize = 7.5f)
                    PdfGen.drawMixedText(
                        c,
                        sigTitleText,
                        sigCenterX,
                        sy + baselineOffsetInBand(sigTitleDp, sigTitleH),
                        sigTitleDp,
                        Paint.Align.CENTER
                    )
                    sy += sigTitleH
                }

                if (stampLines.isNotEmpty()) {
                    sy += stampTopGap
                    val stampMaxW = sigBlockW + 14f
                    stampLines.forEach { stampLine ->
                        val stDp = PdfGen.dualPaint(
                            ctx,
                            if (stampLine.isBold) 10.6f else 9.8f,
                            bold = stampLine.isBold,
                            doc.bnFontId,
                            doc.enFontId,
                            if (stampLine.isBold) inkPrimary else inkSecondary
                        )
                        PdfGen.shrinkMixedToFit(stDp, stampLine.text, stampMaxW, step = 0.2f, minSize = 7.0f)
                        PdfGen.drawMixedText(
                            c,
                            stampLine.text,
                            sigCenterX,
                            sy + baselineOffsetInBand(stDp, stampLineSpacing),
                            stDp,
                            Paint.Align.CENTER
                        )
                        sy += stampLineSpacing
                    }
                }
            }
        } finally {
            if (leftLogoAsset != null && leftLogoAsset.shouldRecycle && !leftLogoAsset.bitmap.isRecycled) {
                leftLogoAsset.bitmap.recycle()
            }
            if (rightLogoAsset != null && rightLogoAsset.shouldRecycle && !rightLogoAsset.bitmap.isRecycled) {
                rightLogoAsset.bitmap.recycle()
            }
            if (sigBitmap != null && !sigBitmap.isRecycled) {
                sigBitmap.recycle()
            }
        }
    }

    private fun drawRemarkCell(
        ctx: Context?,
        c: Canvas,
        text: String,
        cellL: Float,
        cellT: Float,
        cellR: Float,
        cellB: Float,
        fontPt: Float,
        bnFontId: String,
        enFontId: String,
        color: Int,
        align: Paint.Align,
        bold: Boolean
    ) {
        if (text.isBlank()) return
        val padX = 4.5f
        val maxW = (cellR - cellL - padX * 2f).coerceAtLeast(14f)
        val dp = PdfGen.dualPaint(ctx, fontPt, bold, bnFontId, enFontId, color)
        var lines = wrapToLines(text, dp, maxW, maxLines = 2)
        while (dp.textSize > 6.4f && (
                lines.any { PdfGen.measureMixedText(it, dp) > maxW } ||
                    lines.size * lineHeightFor(dp, 1.15f) > (cellB - cellT - 4f)
                )
        ) {
            dp.textSize = max(6.4f, dp.textSize - 0.3f)
            lines = wrapToLines(text, dp, maxW, maxLines = 2)
        }
        c.save()
        c.clipRect(cellL + 1f, cellT + 1f, cellR - 1f, cellB - 1f)
        drawLinesInCell(c, lines, cellL, cellT, cellR, cellB, dp, align, padX)
        c.restore()
    }

    private fun lineHeightFor(dp: PdfGen.DualPaint, multiplier: Float): Float {
        val fm = dp.bn.fontMetrics
        val natural = (fm.descent - fm.ascent).coerceAtLeast(dp.textSize)
        return natural * multiplier
    }

    private fun baselineOffsetInBand(dp: PdfGen.DualPaint, bandH: Float): Float {
        val fm = dp.bn.fontMetrics
        return bandH / 2f - (fm.ascent + fm.descent) / 2f
    }

    private fun drawLinesInCell(
        c: Canvas,
        lines: List<String>,
        cellL: Float,
        cellT: Float,
        cellR: Float,
        cellB: Float,
        dp: PdfGen.DualPaint,
        align: Paint.Align,
        padX: Float
    ) {
        if (lines.isEmpty()) return
        val lineH = lineHeightFor(dp, 1.18f)
        val totalH = lineH * lines.size
        val startY = cellT + ((cellB - cellT) - totalH) / 2f
        val x = when (align) {
            Paint.Align.LEFT -> cellL + padX
            Paint.Align.CENTER -> (cellL + cellR) / 2f
            Paint.Align.RIGHT -> cellR - padX
        }
        lines.forEachIndexed { idx, line ->
            val baseline = startY + idx * lineH + baselineOffsetInBand(dp, lineH)
            PdfGen.drawMixedText(c, line, x, baseline, dp, align)
        }
    }

    private fun wrapToLines(
        text: String,
        dp: PdfGen.DualPaint,
        maxW: Float,
        maxLines: Int
    ): List<String> {
        val clean = text.trim()
        if (clean.isEmpty()) return emptyList()
        if (PdfGen.measureMixedText(clean, dp) <= maxW || maxLines <= 1) return listOf(clean)
        val out = mutableListOf<String>()
        clean.split("\n").forEach { para ->
            var cur = ""
            para.trim().split(Regex("\\s+")).forEach { word ->
                if (word.isEmpty()) return@forEach
                val candidate = if (cur.isEmpty()) word else "$cur $word"
                if (PdfGen.measureMixedText(candidate, dp) <= maxW || cur.isEmpty()) {
                    cur = candidate
                } else {
                    out.add(cur)
                    cur = word
                }
            }
            if (cur.isNotEmpty()) out.add(cur)
        }
        if (out.size <= maxLines) return out
        val head = out.take(maxLines - 1)
        val tail = out.drop(maxLines - 1).joinToString(" ")
        return head + tail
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
    ): Float {
        if (bmp.isRecycled || bmp.width <= 0 || bmp.height <= 0) return 0f
        val scale = min(boxW / bmp.width.toFloat(), boxH / bmp.height.toFloat())
        val dw = bmp.width * scale
        val dh = bmp.height * scale
        val dl = boxLeft + (boxW - dw) / 2f
        val dt = if (alignBottom) boxTop + (boxH - dh) else boxTop + (boxH - dh) / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            this.colorFilter = colorFilter
        }
        c.drawBitmap(bmp, null, RectF(dl, dt, dl + dw, dt + dh), paint)
        return dh
    }
}
