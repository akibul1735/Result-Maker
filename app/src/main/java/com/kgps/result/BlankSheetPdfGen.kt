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
import kotlin.math.min

object BlankSheetPdfGen {
    private const val A4_SHORT = 595
    private const val A4_LONG = 842

    fun pageDimensions(orientation: BlankSheetOrientation): Pair<Int, Int> = when (orientation) {
        BlankSheetOrientation.PORTRAIT -> A4_SHORT to A4_LONG
        BlankSheetOrientation.LANDSCAPE -> A4_LONG to A4_SHORT
    }

    private fun makeStrokePaint(color: Int, width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = width
    }

    private fun makeFillPaint(color: Int) = Paint().apply {
        this.color = color
        style = Paint.Style.FILL
    }

    private fun dualTextPaint(
        ctx: Context?,
        size: Float,
        bold: Boolean,
        bnFontId: String,
        enFontId: String,
        color: Int = 0xFF000000.toInt()
    ): PdfGen.DualPaint = PdfGen.dualPaint(
        ctx = ctx,
        size = size,
        bold = bold,
        bnFontId = bnFontId,
        enFontId = enFontId,
        textColor = color
    )

    fun renderPageBitmap(
        ctx: Context,
        page: BlankSheetPageSpec,
        settings: Settings,
        orientation: BlankSheetOrientation,
        scale: Float = 2.0f,
        darkPreview: Boolean = false
    ): Bitmap {
        val effScale = scale.coerceIn(1f, 5f)
        val pal = DocPreviewTheme.palette(darkPreview)
        val (w, h) = pageDimensions(orientation)
        val bmp = Bitmap.createBitmap((w * effScale).toInt().coerceAtLeast(1), (h * effScale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(pal.paperBg)
        canvas.scale(effScale, effScale)
        drawPage(ctx, canvas, page, settings, orientation, darkPreview = darkPreview)
        return bmp
    }

    fun renderPageRegionBitmap(
        ctx: Context,
        page: BlankSheetPageSpec,
        settings: Settings,
        orientation: BlankSheetOrientation,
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

        val (w, h) = pageDimensions(orientation)
        val srcX = u0 * w
        val srcY = v0 * h
        val srcW = (u1 - u0) * w
        val srcH = (v1 - v0) * h

        val rawW = (srcW * scale).toInt().coerceAtLeast(1)
        val rawH = (srcH * scale).toInt().coerceAtLeast(1)
        val maxDim = 3072f
        val clampRatio = minOf(1f, maxDim / rawW.toFloat(), maxDim / rawH.toFloat())
        val effScale = (scale * clampRatio).coerceAtLeast(1f)

        val bmpW = (srcW * effScale).toInt().coerceAtLeast(1)
        val bmpH = (srcH * effScale).toInt().coerceAtLeast(1)
        val pal = DocPreviewTheme.palette(darkPreview)
        val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(pal.paperBg)
        canvas.scale(effScale, effScale)
        canvas.translate(-srcX, -srcY)
        drawPage(ctx, canvas, page, settings, orientation, darkPreview = darkPreview)
        return bmp
    }

    fun write(
        ctx: Context,
        pages: List<BlankSheetPageSpec>,
        settings: Settings,
        orientation: BlankSheetOrientation,
        out: OutputStream
    ) {
        if (pages.isEmpty()) return
        val (w, h) = pageDimensions(orientation)
        val doc = PdfDocument()
        try {
            pages.forEachIndexed { idx, page ->
                val pdfPage = doc.startPage(PdfDocument.PageInfo.Builder(w, h, idx + 1).create())
                pdfPage.canvas.drawColor(Color.WHITE)
                drawPage(ctx, pdfPage.canvas, page, settings, orientation, darkPreview = false)
                doc.finishPage(pdfPage)
            }
            doc.writeTo(out)
        } finally {
            doc.close()
        }
    }

    fun print(
        ctx: Context,
        pages: List<BlankSheetPageSpec>,
        settings: Settings,
        orientation: BlankSheetOrientation,
        jobName: String
    ) {
        if (pages.isEmpty()) return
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
                    .setPageCount(pages.size)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pageRanges: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    return
                }
                try {
                    FileOutputStream(destination.fileDescriptor).use { fos ->
                        write(ctx, pages, settings, orientation, fos)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        val media = if (orientation == BlankSheetOrientation.LANDSCAPE) {
            PrintAttributes.MediaSize.ISO_A4.asLandscape()
        } else {
            PrintAttributes.MediaSize.ISO_A4.asPortrait()
        }
        val attrs = PrintAttributes.Builder()
            .setMediaSize(media)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
        printManager.print(jobName, adapter, attrs)
    }

    private fun drawPage(
        ctx: Context?,
        c: Canvas,
        page: BlankSheetPageSpec,
        st: Settings,
        orientation: BlankSheetOrientation,
        darkPreview: Boolean = false
    ) {
        val pal = DocPreviewTheme.palette(darkPreview)
        val inkPrimary = pal.inkBlack
        val inkSecondary = pal.inkSecondary
        val inkMuted = pal.inkMuted
        val borderPaint = makeStrokePaint(if (darkPreview) pal.borderMedium else 0xFF000000.toInt(), 0.7f)
        val headerStrokePaint = makeStrokePaint(if (darkPreview) pal.borderStrong else 0xFF000000.toInt(), 1.0f)
        val headerFillPaint = makeFillPaint(if (darkPreview) pal.headerFill else 0xFFF2F2F2.toInt())
        val metaFillPaint = makeFillPaint(if (darkPreview) pal.metaFill else 0xFFF7F7F7.toInt())
        val metaStrokePaint = makeStrokePaint(if (darkPreview) pal.borderStrong else 0xFF000000.toInt(), 0.75f)
        val altRowFillPaint = makeFillPaint(if (darkPreview) pal.zebraFill else 0xFFFAFAFA.toInt())
        val qrBorderPaint = makeStrokePaint(if (darkPreview) pal.borderMedium else 0xFF333333.toInt(), 0.55f)

        val (pageWInt, pageHInt) = pageDimensions(orientation)
        val pageW = pageWInt.toFloat()
        val pageH = pageHInt.toFloat()

        val marginX = 24f
        val marginTop = 22f
        val marginBottom = 20f
        val contentW = pageW - marginX * 2f
        val fontId = st.pdfFont
        val enFontId = st.pdfEnglishFont
        val numStyle = page.numeralStyle

        // 1. Far-Left Thin Firestore/Cache QR + Centered [DPE Logo + School Title & Subtitle] + Far-Right Compact Offline QR
        val leftQrMatrix = if (page.thinQrPayload.isNotBlank()) SheetQrCodec.encodeQrMatrix(page.thinQrPayload) else null
        val rightQrMatrix = if (page.qrPayload.isNotBlank()) SheetQrCodec.encodeDenseSafeQrMatrix(page.qrPayload) else null
        val leftQrBoxSize = 48f
        val rightQrBoxSize = when {
            rightQrMatrix == null -> 48f
            rightQrMatrix.width >= 41 -> 64f
            rightQrMatrix.width >= 37 -> 60f
            rightQrMatrix.width >= 33 -> 56f
            rightQrMatrix.width >= 29 -> 53f
            else -> 50f
        }
        val maxTopQrBox = max(
            if (leftQrMatrix != null) leftQrBoxSize else 0f,
            if (rightQrMatrix != null) rightQrBoxSize else 0f
        )
        val qrTop = marginTop - 6f

        fun drawQrBox(
            matrix: com.google.zxing.common.BitMatrix,
            qrLeft: Float,
            topY: Float = qrTop,
            boxSize: Float = leftQrBoxSize,
            minQuietPad: Float = 2.2f
        ) {
            val qrBox = RectF(qrLeft, topY, qrLeft + boxSize, topY + boxSize)
            val quietPaint = Paint().apply {
                color = pal.qrQuietZoneBg
                style = Paint.Style.FILL
            }
            val qrModulePaint = Paint().apply {
                color = pal.qrModuleInk
                style = Paint.Style.FILL
                isAntiAlias = false
            }
            // Crisp quiet margin (~1.5 modules) inside thin rounded border hugs the QR closely while separating finder patterns from frame
            c.drawRoundRect(qrBox, 2f, 2f, quietPaint)

            val matrixW = matrix.width.coerceAtLeast(1)
            val matrixH = matrix.height.coerceAtLeast(1)
            val quietPad = max(minQuietPad, (boxSize / (matrixW + 3.0f)) * 1.5f)
            val drawArea = max(8f, boxSize - quietPad * 2f)
            val modW = drawArea / matrixW.toFloat()
            val modH = drawArea / matrixH.toFloat()
            val originX = qrLeft + quietPad
            val originY = topY + quietPad
            for (my in 0 until matrixH) {
                val cellTopY = originY + my * modH
                val cellBottomY = originY + (my + 1) * modH
                var mx = 0
                while (mx < matrixW) {
                    if (matrix.get(mx, my)) {
                        var runEnd = mx + 1
                        while (runEnd < matrixW && matrix.get(runEnd, my)) runEnd++
                        val leftX = originX + mx * modW
                        val rightX = originX + runEnd * modW
                        c.drawRect(leftX, cellTopY, rightX, cellBottomY, qrModulePaint)
                        mx = runEnd
                    } else {
                        mx++
                    }
                }
            }
            c.drawRoundRect(qrBox, 2f, 2f, qrBorderPaint)
        }

        if (leftQrMatrix != null) {
            drawQrBox(leftQrMatrix, marginX, boxSize = leftQrBoxSize, minQuietPad = 2.2f)
        }
        if (rightQrMatrix != null) {
            drawQrBox(rightQrMatrix, marginX + contentW - rightQrBoxSize, boxSize = rightQrBoxSize, minQuietPad = 2.3f)
        }

        val hasAnyQr = leftQrMatrix != null || rightQrMatrix != null
        val qrSideClearance = if (hasAnyQr) maxTopQrBox + 10f else 0f
        val centerAvailW = max(130f, contentW - qrSideClearance * 2f)

        val logoSize = 25f
        val logoGap = 7f
        val logoBmp = PdfGen.resolveLogoBitmap(ctx, "simple")
        val logoReserve = if (logoBmp != null) logoSize + logoGap else 0f
        val titleMaxW = max(95f, centerAvailW - logoReserve)

        val schoolName = st.school.trim().ifBlank { "প্রাথমিক বিদ্যালয়" }
        val schoolPaint = dualTextPaint(ctx, 13.5f, bold = true, bnFontId = fontId, enFontId = enFontId, color = inkPrimary)
        PdfGen.shrinkMixedToFit(schoolPaint, schoolName, titleMaxW, step = 0.5f, minSize = 8.5f)

        val yearFormatted = BlankSheetCatalog.formatDigits(st.year.ifBlank { "২০২৬" }, numStyle)
        val addressAndYear = buildString {
            val addr = st.schoolAddress.trim()
            if (addr.isNotEmpty()) {
                append(addr)
                append(" · ")
            }
            append("শিক্ষাবর্ষ: ")
            append(yearFormatted)
        }
        val subPaint = dualTextPaint(ctx, 8.8f, bold = false, bnFontId = fontId, enFontId = enFontId, color = inkSecondary)
        PdfGen.shrinkMixedToFit(subPaint, addressAndYear, titleMaxW, step = 0.3f, minSize = 6.6f)

        val textBlockW = max(
            PdfGen.measureMixedText(schoolName, schoolPaint),
            PdfGen.measureMixedText(addressAndYear, subPaint)
        )
        val groupW = min(centerAvailW, logoReserve + textBlockW)
        val groupStartX = pageW / 2f - groupW / 2f
        val textCenterX = if (logoBmp != null) {
            val textAreaStart = groupStartX + logoReserve
            val actualTextW = max(20f, groupW - logoReserve)
            val logoPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = DocPreviewTheme.resolveLineArtFilter(darkPreview)
            }
            c.drawBitmap(
                logoBmp,
                null,
                RectF(groupStartX, marginTop + 3f, groupStartX + logoSize, marginTop + 3f + logoSize),
                logoPaint
            )
            textAreaStart + actualTextW / 2f
        } else {
            pageW / 2f
        }

        PdfGen.drawMixedText(c, schoolName, textCenterX, marginTop + 14.5f, schoolPaint, Paint.Align.CENTER)
        PdfGen.drawMixedText(c, addressAndYear, textCenterX, marginTop + 27.5f, subPaint, Paint.Align.CENTER)

        // 2. Concise Bengali Class + Subject + Term Title Banner
        val metaTop = if (hasAnyQr) max(marginTop + 42f, qrTop + maxTopQrBox + 4f) else marginTop + 34f
        val metaH = 24f
        val metaRect = RectF(marginX, metaTop, marginX + contentW, metaTop + metaH)
        c.drawRoundRect(metaRect, 3f, 3f, metaFillPaint)
        c.drawRoundRect(metaRect, 3f, 3f, metaStrokePaint)

        val classBannerText = "শ্রেণি: ${page.classTitleBn}"
        val subjectBannerText = when {
            page.isClassLevelForm -> page.subjectTitleBn
            page.subjectTitleBn.isNotBlank() -> "বিষয়: ${page.subjectTitleBn}"
            else -> "বিষয়: ......................"
        }
        val termBannerText = when {
            page.hideTermInHeader -> ""
            page.termTitleBn.isNotBlank() -> "প্রান্তিক: ${page.termTitleBn}"
            else -> "প্রান্তিক: ......................"
        }

        val bannerPaint = dualTextPaint(
            ctx = ctx,
            size = 9.8f,
            bold = true,
            bnFontId = fontId,
            enFontId = enFontId,
            color = inkPrimary
        )
        val bannerPadX = (contentW * 0.06f).coerceIn(24f, 44f)
        val minBannerGap = 10f
        val innerBannerW = max(60f, contentW - bannerPadX * 2f)

        if (page.hideTermInHeader) {
            while (bannerPaint.textSize > 5.8f) {
                val lw = PdfGen.measureMixedText(classBannerText, bannerPaint)
                val rw = PdfGen.measureMixedText(subjectBannerText, bannerPaint)
                if (lw + rw + minBannerGap <= innerBannerW) break
                bannerPaint.textSize -= 0.25f
            }
            val metaY = metaTop + (metaH + bannerPaint.textSize * 0.72f) / 2f
            val leftX = marginX + bannerPadX
            val rightX = marginX + contentW - bannerPadX
            PdfGen.drawMixedText(c, classBannerText, leftX, metaY, bannerPaint, Paint.Align.LEFT)
            PdfGen.drawMixedText(c, subjectBannerText, rightX, metaY, bannerPaint, Paint.Align.RIGHT)
        } else {
            var useTrueCenter = true
            while (bannerPaint.textSize > 6.6f) {
                val lw = PdfGen.measureMixedText(classBannerText, bannerPaint)
                val cw = PdfGen.measureMixedText(subjectBannerText, bannerPaint)
                val rw = PdfGen.measureMixedText(termBannerText, bannerPaint)
                val fitsCentered = (lw + minBannerGap + cw / 2f <= innerBannerW / 2f) &&
                    (rw + minBannerGap + cw / 2f <= innerBannerW / 2f)
                if (fitsCentered) break
                if (bannerPaint.textSize <= 7.8f && lw + cw + rw + minBannerGap * 2f <= innerBannerW) {
                    useTrueCenter = false
                    break
                }
                bannerPaint.textSize -= 0.25f
            }
            while (bannerPaint.textSize > 5.8f) {
                val lw = PdfGen.measureMixedText(classBannerText, bannerPaint)
                val cw = PdfGen.measureMixedText(subjectBannerText, bannerPaint)
                val rw = PdfGen.measureMixedText(termBannerText, bannerPaint)
                if (lw + cw + rw + minBannerGap * 2f <= innerBannerW) break
                useTrueCenter = false
                bannerPaint.textSize -= 0.25f
            }

            val metaY = metaTop + (metaH + bannerPaint.textSize * 0.72f) / 2f
            val lwFinal = PdfGen.measureMixedText(classBannerText, bannerPaint)
            val rwFinal = PdfGen.measureMixedText(termBannerText, bannerPaint)
            val leftX = marginX + bannerPadX
            val rightX = marginX + contentW - bannerPadX
            val centerX = if (useTrueCenter) {
                pageW / 2f
            } else {
                val gapStart = leftX + lwFinal + minBannerGap
                val gapEnd = rightX - rwFinal - minBannerGap
                (gapStart + gapEnd) / 2f
            }

            PdfGen.drawMixedText(c, classBannerText, leftX, metaY, bannerPaint, Paint.Align.LEFT)
            PdfGen.drawMixedText(c, subjectBannerText, centerX, metaY, bannerPaint, Paint.Align.CENTER)
            PdfGen.drawMixedText(c, termBannerText, rightX, metaY, bannerPaint, Paint.Align.RIGHT)
        }

        val cols = page.columns.ifEmpty { BlankSheetCatalog.DEFAULT_COLUMNS }
        val hasGroupedHeader = cols.any { !it.groupBn.isNullOrBlank() }

        // Optional shared single-place মোট কার্যদিবস strip (replaces repeating কার্যদিবস on every row)
        val tableTop = if (page.showSharedWorkingDaysStrip) {
            val wdTop = metaTop + metaH + 7f
            val wdH = 22f
            val wdRect = RectF(marginX, wdTop, marginX + contentW, wdTop + wdH)
            c.drawRoundRect(wdRect, 2.5f, 2.5f, metaFillPaint)
            c.drawRoundRect(wdRect, 2.5f, 2.5f, borderPaint)

            val wdText = if (page.showMonthlyWorkingDaysStrip) {
                val activeMonths = BlankSheetCatalog.activeMonthlyNumbers(cols)
                val monthParts = activeMonths.mapNotNull { m ->
                    val raw = page.monthlyWorkingDays[m]?.let { fromBn(it).filter(Char::isDigit) }.orEmpty()
                    if (raw.isEmpty()) null
                    else "${BlankSheetCatalog.MONTH_SHORT_NAMES_BN[m - 1]} ${BlankSheetCatalog.formatDigits(raw, numStyle)}"
                }
                val sumWd = BlankSheetCatalog.sumActiveMonthWorkingDays(cols, page.monthlyWorkingDays)
                val prefix = if (!page.hideTermInHeader && page.term in 1..3) {
                    "কার্যদিবস (${termNameBn(page.term)}): "
                } else {
                    "কার্যদিবস: "
                }
                val sumPart = sumWd?.let { "  |  মোট: ${BlankSheetCatalog.formatInt(it, numStyle)} দিন" }.orEmpty()
                prefix + monthParts.joinToString(" · ") + sumPart
            } else if (page.sharedWorkingDaysTerms.size == 1) {
                val t = page.sharedWorkingDaysTerms.first()
                val raw = page.workingDaysByTerm[t]?.let { fromBn(it).trim() }.orEmpty()
                val valStr = if (raw.isNotEmpty()) {
                    "${BlankSheetCatalog.formatDigits(raw, numStyle)} দিন"
                } else {
                    ".............. দিন"
                }
                "মোট কার্যদিবস (${termNameBn(t)}): $valStr"
            } else {
                val termParts = page.sharedWorkingDaysTerms.joinToString("       |       ") { t ->
                    val raw = page.workingDaysByTerm[t]?.let { fromBn(it).trim() }.orEmpty()
                    val valStr = if (raw.isNotEmpty()) {
                        "${BlankSheetCatalog.formatDigits(raw, numStyle)} দিন"
                    } else {
                        "......... দিন"
                    }
                    "${termNameBn(t)}: $valStr"
                }
                "মোট কার্যদিবস —    $termParts"
            }

            val wdPaint = dualTextPaint(ctx, 8.8f, bold = true, bnFontId = fontId, enFontId = enFontId, color = inkPrimary)
            val maxWdTextW = max(40f, contentW - 14f)
            PdfGen.shrinkMixedToFit(wdPaint, wdText, maxWdTextW, step = 0.25f, minSize = 6.2f)
            val wdBaseline = wdTop + (wdH + wdPaint.textSize * 0.72f) / 2f
            PdfGen.drawMixedText(c, wdText, pageW / 2f, wdBaseline, wdPaint, Paint.Align.CENTER)
            wdTop + wdH + 7f
        } else {
            metaTop + metaH + 7f
        }

        // 3. Table Geometry
        val bottomQrMatrix = if (
            page.bottomCodeStyle == BlankBottomCodeStyle.THIN_QR &&
            page.bottomThinQrPayload.isNotBlank()
        ) {
            SheetQrCodec.encodeQrMatrix(page.bottomThinQrPayload)
        } else null
        val barcodeMatrix = if (
            page.bottomCodeStyle == BlankBottomCodeStyle.CODE_128 &&
            bottomQrMatrix == null &&
            page.barcodeText.isNotBlank()
        ) {
            SheetQrCodec.encodeBarcodeMatrix(page.barcodeText)
        } else null
        val footerReservedH = when {
            bottomQrMatrix != null -> 53f
            barcodeMatrix != null -> 56f
            else -> 22f
        }
        val tableBottomLimit = pageH - marginBottom - footerReservedH
        val hasMonthlyWdHeader = BlankSheetCatalog.isMonthlyAttendanceActive(cols) &&
            (page.monthlyWorkingDays.isNotEmpty() || cols.any { it.titleBn.contains('\n') })
        val hasMaxSubHeader = (page.showSubjectMaxInHeader && cols.any { col ->
            BlankSheetCatalog.resolveMaxHint(page.cls, page.subjectKey, col.compKey) != null
        }) || hasMonthlyWdHeader
        val maxHorizontalParts = cols.maxOfOrNull { col ->
            if (col.headerSplitMode == BlankHeaderSplitMode.HORIZONTAL) {
                col.resolvedHeaderParts().size
            } else {
                1
            }
        } ?: 1
        val maxGroupedHorizontalParts = cols.maxOfOrNull { col ->
            if (!col.groupBn.isNullOrBlank() && col.headerSplitMode == BlankHeaderSplitMode.HORIZONTAL) {
                col.resolvedHeaderParts().size
            } else {
                1
            }
        } ?: 1
        val groupRowH = 17f
        val baseSubRowH = if (hasMaxSubHeader) 27f else 21f
        val subRowH = when {
            maxGroupedHorizontalParts >= 3 -> max(baseSubRowH, 40f)
            maxGroupedHorizontalParts == 2 -> max(baseSubRowH, 32f)
            else -> baseSubRowH
        }
        val tableHeaderH = if (hasGroupedHeader) {
            groupRowH + subRowH
        } else {
            val baseSingleH = if (hasMaxSubHeader) 34f else 24f
            when {
                maxHorizontalParts >= 3 -> max(baseSingleH, 44f)
                maxHorizontalParts == 2 -> max(baseSingleH, 36f)
                else -> baseSingleH
            }
        }
        val bodyAvailH = max(80f, tableBottomLimit - tableTop - tableHeaderH)

        val capacity = page.rowsPerPageCapacity.coerceIn(5, 80)
        val displayRows = page.rows.take(capacity)
        val rowCount = displayRows.size.coerceAtLeast(1)
        val minRowFloor = if (capacity > 38) 9.5f else 16f
        val rowH = min(
            bodyAvailH / rowCount.toFloat(),
            max(minRowFloor, min(38f, bodyAvailH / capacity.toFloat()))
        )

        val totalWeight = cols.sumOf { it.widthWeight.toDouble() }.toFloat().coerceAtLeast(1f)
        val colWidths = cols.map { (it.widthWeight / totalWeight) * contentW }

        fun drawHeaderLines(
            lines: List<String>,
            cellX: Float,
            cellY: Float,
            cellW: Float,
            cellH: Float,
            baseTextSize: Float
        ) {
            val cleanLines = lines.map { it.trim() }.filter { it.isNotEmpty() }
            if (cleanLines.isEmpty()) return
            val hp = dualTextPaint(
                ctx = ctx,
                size = baseTextSize,
                bold = true,
                bnFontId = fontId,
                enFontId = enFontId,
                color = inkPrimary
            )
            val maxLineW = max(6f, cellW - 3.0f)
            val maxBlockH = max(5f, cellH - 2.0f)
            while (
                (cleanLines.maxOf { PdfGen.measureMixedText(it, hp) } > maxLineW ||
                    (hp.textSize * 1.16f * cleanLines.size) > maxBlockH) &&
                hp.textSize > 3.5f
            ) {
                hp.textSize -= 0.25f
            }
            val lineH = hp.textSize * 1.16f
            var ty = cellY + (cellH - lineH * cleanLines.size) / 2f + hp.textSize * 0.88f
            cleanLines.forEach { line ->
                PdfGen.drawMixedText(c, line, cellX + cellW / 2f, ty, hp, Paint.Align.CENTER)
                ty += lineH
            }
        }

        // 4. Draw Table Header Row(s) (Very Light Gray Shade + Black Borders + Concise Bengali Text)
        c.drawRect(marginX, tableTop, marginX + contentW, tableTop + tableHeaderH, headerFillPaint)
        val colXPositions = FloatArray(cols.size)
        run {
            var accX = marginX
            cols.indices.forEach { i ->
                colXPositions[i] = accX
                accX += colWidths[i]
            }
        }

        fun monthlyWorkingDaysValueText(col: BlankSheetColumn): String? {
            val monthNum = BlankSheetCatalog.monthFromColId(col.id)
            if (monthNum != null) {
                val wd = page.monthlyWorkingDays[monthNum]?.let { fromBn(it).filter(Char::isDigit) }.orEmpty()
                return if (wd.isNotEmpty()) BlankSheetCatalog.formatDigits(wd, numStyle) else null
            }
            if (col.id == BlankSheetCatalog.MONTHLY_TOTAL_ID) {
                val sumWd = BlankSheetCatalog.sumActiveMonthWorkingDays(cols, page.monthlyWorkingDays)
                return sumWd?.let { BlankSheetCatalog.formatInt(it, numStyle) }
            }
            return null
        }

        fun columnExtraHintLine(col: BlankSheetColumn): String? {
            val monthNum = BlankSheetCatalog.monthFromColId(col.id)
            if (monthNum != null || col.id == BlankSheetCatalog.MONTHLY_TOTAL_ID) {
                return monthlyWorkingDaysValueText(col)?.let { "(কা: $it)" }
            }
            val maxHint = if (page.showSubjectMaxInHeader) {
                BlankSheetCatalog.resolveMaxHint(page.cls, page.subjectKey, col.compKey)
            } else {
                null
            }
            return maxHint?.let { "(${BlankSheetCatalog.formatInt(it, numStyle)})" }
        }

        fun columnHeaderLines(col: BlankSheetColumn): List<String> {
            val baseLines = col.titleBn.split("\n")
            val hint = columnExtraHintLine(col)
            return if (hint != null) baseLines + hint else baseLines
        }

        fun drawColumnHeaderCell(
            col: BlankSheetColumn,
            cellX: Float,
            cellY: Float,
            cellW: Float,
            cellH: Float,
            baseTextSize: Float
        ) {
            c.drawRect(cellX, cellY, cellX + cellW, cellY + cellH, headerStrokePaint)
            when (col.headerSplitMode) {
                BlankHeaderSplitMode.NONE -> {
                    drawHeaderLines(columnHeaderLines(col), cellX, cellY, cellW, cellH, baseTextSize)
                }
                BlankHeaderSplitMode.HORIZONTAL -> {
                    val parts = col.resolvedHeaderParts()
                    val count = parts.size.coerceAtLeast(2)
                    val partH = cellH / count.toFloat()
                    val isMonthlyCol = BlankSheetCatalog.monthFromColId(col.id) != null ||
                        col.id == BlankSheetCatalog.MONTHLY_TOTAL_ID
                    val monthlyWdVal = if (isMonthlyCol) monthlyWorkingDaysValueText(col) else null
                    val hint = columnExtraHintLine(col)
                    for (i in 0 until count) {
                        val partTop = cellY + i * partH
                        if (i > 0) {
                            c.drawLine(cellX, partTop, cellX + cellW, partTop, headerStrokePaint)
                        }
                        val rawPart = parts.getOrNull(i).orEmpty()
                        val partLines = if (
                            isMonthlyCol &&
                            i == count - 1 &&
                            (rawPart.trim().isEmpty() || rawPart.trim() == "কার্যদিবস")
                        ) {
                            listOf(if (monthlyWdVal != null) "কার্যদিবস: $monthlyWdVal" else "কার্যদিবস")
                        } else {
                            rawPart.split("\n").let { lines ->
                                if (i == count - 1 && hint != null) lines + hint else lines
                            }
                        }
                        drawHeaderLines(partLines, cellX, partTop, cellW, partH, baseTextSize)
                    }
                }
                BlankHeaderSplitMode.VERTICAL -> {
                    val parts = col.resolvedHeaderParts()
                    val count = parts.size.coerceAtLeast(2)
                    val partW = cellW / count.toFloat()
                    for (i in 0 until count) {
                        val partLeft = cellX + i * partW
                        if (i > 0) {
                            c.drawLine(partLeft, cellY, partLeft, cellY + cellH, headerStrokePaint)
                        }
                        val partLines = parts.getOrNull(i).orEmpty().split("\n")
                        drawHeaderLines(partLines, partLeft, cellY, partW, cellH, baseTextSize)
                    }
                }
            }
        }

        if (!hasGroupedHeader) {
            cols.forEachIndexed { idx, col ->
                val cx = colXPositions[idx]
                val w = colWidths[idx]
                val baseSize = if (cols.size >= 9) 8.2f else 9.0f
                drawColumnHeaderCell(col, cx, tableTop, w, tableHeaderH, baseSize)
            }
        } else {
            val baseSubSize = when {
                cols.size >= 15 -> 7.6f
                cols.size >= 10 -> 8.2f
                else -> 8.8f
            }
            var idx = 0
            while (idx < cols.size) {
                val col = cols[idx]
                val grp = col.groupBn?.trim().orEmpty()
                if (grp.isEmpty()) {
                    val cx = colXPositions[idx]
                    val w = colWidths[idx]
                    drawColumnHeaderCell(col, cx, tableTop, w, tableHeaderH, 9.0f)
                    idx++
                } else {
                    var endIdx = idx
                    while (endIdx + 1 < cols.size && cols[endIdx + 1].groupBn?.trim() == grp) {
                        endIdx++
                    }
                    val groupX = colXPositions[idx]
                    var groupW = 0f
                    for (k in idx..endIdx) groupW += colWidths[k]
                    c.drawRect(groupX, tableTop, groupX + groupW, tableTop + groupRowH, headerStrokePaint)
                    drawHeaderLines(listOf(grp), groupX, tableTop, groupW, groupRowH, 9.0f)

                    for (k in idx..endIdx) {
                        val subCol = cols[k]
                        val subX = colXPositions[k]
                        val subW = colWidths[k]
                        drawColumnHeaderCell(subCol, subX, tableTop + groupRowH, subW, subRowH, baseSubSize)
                    }
                    idx = endIdx + 1
                }
            }
        }

        // 5. Draw Table Body Rows (Only Roll & Name filled; all other cells blank)
        var curY = tableTop + tableHeaderH
        val baseCellFont = when {
            rowH >= 28f -> 9.8f
            rowH >= 22f -> 9.0f
            rowH >= 18f -> 8.2f
            rowH >= 14f -> 7.4f
            rowH >= 11f -> 6.5f
            else -> 5.6f
        }
        val minCellFont = if (rowH < 14f) 4.2f else 5.2f

        displayRows.forEachIndexed { rIdx, row ->
            if (rIdx % 2 == 1) {
                c.drawRect(marginX, curY, marginX + contentW, curY + rowH, altRowFillPaint)
            }
            var cx = marginX
            cols.forEachIndexed { cIdx, col ->
                val w = colWidths[cIdx]
                c.drawRect(cx, curY, cx + w, curY + rowH, borderPaint)

                val cellValue = when (col.fillWith) {
                    BlankColFill.ROLL -> row.rollText
                    BlankColFill.NAME -> row.nameText
                    BlankColFill.NONE -> ""
                }
                if (cellValue.isNotBlank()) {
                    val isRoll = col.fillWith == BlankColFill.ROLL
                    val cp = dualTextPaint(
                        ctx = ctx,
                        size = baseCellFont,
                        bold = isRoll,
                        bnFontId = fontId,
                        enFontId = enFontId,
                        color = inkPrimary
                    )
                    val padX = if (col.align == BlankColAlign.LEFT) 5f else 3f
                    val availW = max(8f, w - padX * 2f)
                    PdfGen.shrinkMixedToFit(cp, cellValue, availW, step = 0.3f, minSize = minCellFont)
                    val textBaseline = curY + (rowH + cp.textSize * 0.72f) / 2f
                    if (col.align == BlankColAlign.LEFT) {
                        PdfGen.drawMixedText(c, cellValue, cx + padX, textBaseline, cp, Paint.Align.LEFT)
                    } else {
                        PdfGen.drawMixedText(c, cellValue, cx + w / 2f, textBaseline, cp, Paint.Align.CENTER)
                    }
                }
                cx += w
            }
            curY += rowH
        }

        c.drawRect(marginX, tableTop, marginX + contentW, curY, headerStrokePaint)

        // 6. Optional Bottom-Left Thin Cache/Cloud QR or Code-128 Barcode + Monochrome Footer Line
        val footerY = pageH - marginBottom + 2f

        if (bottomQrMatrix != null) {
            val bottomQrSize = 38f
            val bottomQrTop = footerY - 47f
            drawQrBox(
                matrix = bottomQrMatrix,
                qrLeft = marginX,
                topY = bottomQrTop,
                boxSize = bottomQrSize,
                minQuietPad = 2.0f
            )
            val infoX = marginX + bottomQrSize + 8f
            val refLine = page.sheetRefCode.ifBlank { "REF:${page.barcodeText.substringBeforeLast('-')}" }
            val refPaint = dualTextPaint(ctx, 7.2f, bold = true, bnFontId = fontId, enFontId = enFontId, color = inkPrimary)
            val idPaint = dualTextPaint(ctx, 6.5f, bold = false, bnFontId = fontId, enFontId = enFontId, color = inkMuted)
            PdfGen.drawMixedText(c, refLine, infoX, bottomQrTop + 15.5f, refPaint, Paint.Align.LEFT)
            val tidSuffix = page.templateId.takeIf { it.isNotBlank() }?.let { "ID: $it · " }.orEmpty()
            PdfGen.drawMixedText(c, "${tidSuffix}অফলাইন ক্যাশ/ক্লাউড QR", infoX, bottomQrTop + 27.5f, idPaint, Paint.Align.LEFT)
        } else if (barcodeMatrix != null) {
            val barH = 22f
            val barQuietX = 12f
            val maxAvailBarW = max(120f, contentW - barQuietX * 2f)
            val barW = min(maxAvailBarW, max(196f, barcodeMatrix.width * 1.45f))
            val barLeft = marginX + barQuietX
            val barTop = footerY - 43f
            val barBox = RectF(
                barLeft - barQuietX,
                barTop - 4f,
                barLeft + barW + barQuietX,
                barTop + barH + 10.5f
            )
            val quietPaint = Paint().apply {
                color = pal.qrQuietZoneBg
                style = Paint.Style.FILL
            }
            val barPaint = Paint().apply {
                color = pal.qrModuleInk
                style = Paint.Style.FILL
                isAntiAlias = false
            }
            c.drawRect(barBox, quietPaint)
            val mw = barcodeMatrix.width.coerceAtLeast(1)
            val unitW = barW / mw.toFloat()
            var bx = 0
            while (bx < mw) {
                if (barcodeMatrix.get(bx, 0)) {
                    var runEnd = bx + 1
                    while (runEnd < mw && barcodeMatrix.get(runEnd, 0)) runEnd++
                    val rx1 = barLeft + bx * unitW
                    val rx2 = barLeft + runEnd * unitW
                    c.drawRect(rx1, barTop, rx2, barTop + barH, barPaint)
                    bx = runEnd
                } else {
                    bx++
                }
            }
            val barLabelPaint = dualTextPaint(ctx, 6.2f, bold = false, bnFontId = fontId, enFontId = enFontId, color = pal.qrModuleInk)
            PdfGen.drawMixedText(c, page.barcodeText, barLeft + barW / 2f, barTop + barH + 8.5f, barLabelPaint, Paint.Align.CENTER)
        }

        val footerLeftPaint = dualTextPaint(ctx, 7.8f, bold = false, bnFontId = fontId, enFontId = enFontId, color = inkSecondary)
        val footerRightPaint = dualTextPaint(ctx, 8.2f, bold = false, bnFontId = fontId, enFontId = enFontId, color = inkPrimary)
        val pageStudentsCount = if (displayRows.any { it.isStudentRow }) {
            displayRows.count { it.isStudentRow }
        } else {
            page.studentCountOnPage.coerceIn(0, displayRows.size)
        }
        val countPart = if (pageStudentsCount > 0) {
            if (page.classTotalPages > 1 || pageStudentsCount != page.totalStudentsInClass) {
                "এই পেজে: ${BlankSheetCatalog.formatInt(pageStudentsCount, numStyle)} জন (মোট ${BlankSheetCatalog.formatInt(page.totalStudentsInClass, numStyle)})"
            } else {
                "এই পেজে: ${BlankSheetCatalog.formatInt(pageStudentsCount, numStyle)} জন"
            }
        } else {
            "এই পেজে: ${BlankSheetCatalog.formatInt(displayRows.size, numStyle)} সারি"
        }
        val pagePart = if (page.totalPages != page.classTotalPages) {
            "পৃষ্ঠা ${BlankSheetCatalog.formatInt(page.classPageIndex, numStyle)}/${BlankSheetCatalog.formatInt(page.classTotalPages, numStyle)} (${BlankSheetCatalog.formatInt(page.globalPageNumber, numStyle)}/${BlankSheetCatalog.formatInt(page.totalPages, numStyle)})"
        } else {
            "পৃষ্ঠা ${BlankSheetCatalog.formatInt(page.classPageIndex, numStyle)}/${BlankSheetCatalog.formatInt(page.classTotalPages, numStyle)}"
        }
        val refSuffix = if (page.sheetRefCode.isNotBlank()) " · ${page.sheetRefCode}" else ""
        val leftFooter = "$countPart · $pagePart$refSuffix"
        val rightFooter = "তারিখ: ......................   শিক্ষকের স্বাক্ষর: ..........................."
        val rightW = PdfGen.measureMixedText(rightFooter, footerRightPaint)
        val hasTraitsLegend = BlankSheetCatalog.isThreeTermAttendanceTraitsActive(cols) || BlankSheetCatalog.isSingleTermAttendanceTraitsActive(cols)
        val maxLeftW = if (hasTraitsLegend) {
            max(110f, contentW - rightW - 110f)
        } else {
            max(120f, contentW - rightW - 14f)
        }
        PdfGen.shrinkMixedToFit(footerLeftPaint, leftFooter, maxLeftW, step = 0.2f, minSize = 5.6f)
        PdfGen.drawMixedText(c, leftFooter, marginX, footerY, footerLeftPaint, Paint.Align.LEFT)
        PdfGen.drawMixedText(c, rightFooter, marginX + contentW, footerY, footerRightPaint, Paint.Align.RIGHT)

        if (hasTraitsLegend) {
            val legendText = "গুণাবলি: ক = উত্তম · খ = সন্তোষজনক · গ = উন্নতি প্রয়োজন"
            val legendPaint = dualTextPaint(ctx, 7.6f, bold = false, bnFontId = fontId, enFontId = enFontId, color = inkMuted)
            val leftW = PdfGen.measureMixedText(leftFooter, footerLeftPaint)
            val freeCenterW = contentW - leftW - rightW - 20f
            if (freeCenterW > 80f) {
                PdfGen.shrinkMixedToFit(legendPaint, legendText, freeCenterW, step = 0.2f, minSize = 5.8f)
                val centerX = marginX + leftW + 10f + freeCenterW / 2f
                PdfGen.drawMixedText(c, legendText, centerX, footerY, legendPaint, Paint.Align.CENTER)
            }
        }
    }
}
