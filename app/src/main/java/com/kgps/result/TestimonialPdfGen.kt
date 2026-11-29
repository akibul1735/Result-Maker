package com.kgps.result

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

object TestimonialPdfGen {
    const val A4_LANDSCAPE_W = 842
    const val A4_LANDSCAPE_H = 595

    private const val INK_PRIMARY = 0xFF0F172A.toInt()
    private const val INK_SECONDARY = 0xFF334155.toInt()
    private const val FRAME_DARK = 0xFF111827.toInt()
    private const val FRAME_MUTED = 0xFF475569.toInt()

    private val assetCache = ConcurrentHashMap<String, Bitmap>()

    private fun loadBundledAsset(ctx: Context?, assetPath: String): Bitmap? {
        if (ctx == null) return null
        assetCache[assetPath]?.takeIf { !it.isRecycled }?.let { return it }
        return try {
            ctx.assets.open(assetPath).use { inp ->
                BitmapFactory.decodeStream(inp)
            }?.also { bmp ->
                assetCache[assetPath] = bmp
            }
        } catch (_: Exception) {
            null
        }
    }

    fun renderPageBitmap(
        ctx: Context,
        page: TestimonialPageSpec,
        settings: Settings,
        students: List<Student>,
        signatureBitmap: Bitmap?,
        customAssets: TestimonialCustomAssets = TestimonialCustomAssets(),
        scale: Float = 2.0f
    ): Bitmap {
        val pageW = page.config.pageSize.widthPt
        val pageH = page.config.pageSize.heightPt
        val bmp = Bitmap.createBitmap(
            (pageW * scale).toInt(),
            (pageH * scale).toInt(),
            Bitmap.Config.ARGB_8888
        )
        val c = Canvas(bmp)
        c.drawColor(Color.WHITE)
        c.scale(scale, scale)
        drawPage(ctx, c, page, settings, students, signatureBitmap, customAssets)
        return bmp
    }

    fun write(
        ctx: Context,
        pages: List<TestimonialPageSpec>,
        settings: Settings,
        students: List<Student>,
        signatureBitmap: Bitmap?,
        out: OutputStream,
        customAssets: TestimonialCustomAssets = TestimonialCustomAssets()
    ) {
        if (pages.isEmpty()) return
        val doc = PdfDocument()
        try {
            pages.forEachIndexed { idx, page ->
                val pageW = page.config.pageSize.widthPt
                val pageH = page.config.pageSize.heightPt
                val pdfPage = doc.startPage(
                    PdfDocument.PageInfo.Builder(pageW, pageH, idx + 1).create()
                )
                pdfPage.canvas.drawColor(Color.WHITE)
                drawPage(ctx, pdfPage.canvas, page, settings, students, signatureBitmap, customAssets)
                doc.finishPage(pdfPage)
            }
            doc.writeTo(out)
        } finally {
            doc.close()
        }
    }

    fun print(
        ctx: Context,
        pages: List<TestimonialPageSpec>,
        settings: Settings,
        students: List<Student>,
        signatureBitmap: Bitmap?,
        jobName: String,
        customAssets: TestimonialCustomAssets = TestimonialCustomAssets()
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
                try {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        write(ctx, pages, settings, students, signatureBitmap, out, customAssets)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        val mediaSize = when (pages.first().config.pageSize) {
            TestimonialPageSize.US_LEGAL -> PrintAttributes.MediaSize.NA_LEGAL.asLandscape()
            TestimonialPageSize.A4 -> PrintAttributes.MediaSize.ISO_A4.asLandscape()
        }
        printManager.print(
            jobName,
            adapter,
            PrintAttributes.Builder()
                .setMediaSize(mediaSize)
                .build()
        )
    }

    internal fun drawPage(
        ctx: Context?,
        c: Canvas,
        page: TestimonialPageSpec,
        settings: Settings,
        students: List<Student>,
        signatureBitmap: Bitmap?,
        customAssets: TestimonialCustomAssets = TestimonialCustomAssets()
    ) {
        val cfg = page.config
        val pageW = cfg.pageSize.widthPt.toFloat()
        val pageH = cfg.pageSize.heightPt.toFloat()
        val margin = cfg.safeMarginPt
        val leftMargin = max(margin, cfg.safeLeftBindingMarginPt)
        val pageRect = RectF(
            leftMargin,
            margin,
            (pageW - margin).coerceAtLeast(leftMargin + 260f),
            (pageH - margin).coerceAtLeast(margin + 180f)
        )

        val bnFont = cfg.bnFontId.ifBlank { settings.pdfFont }
        val enFont = cfg.enFontId.ifBlank { settings.pdfEnglishFont }

        if (cfg.showCounterfoil) {
            val maxStubW = if (cfg.pageSize == TestimonialPageSize.US_LEGAL) 216f else 180f
            val counterfoilW = min(maxStubW, pageRect.width() * 0.24f)
            val gapBeforeCut = if (cfg.pageSize == TestimonialPageSize.US_LEGAL) 16f else 13f
            val gapAfterCut = if (cfg.pageSize == TestimonialPageSize.US_LEGAL) 18f else 15f
            val gapW = gapBeforeCut + gapAfterCut
            val counterfoilRect = RectF(
                pageRect.left,
                pageRect.top,
                pageRect.left + counterfoilW,
                pageRect.bottom
            )
            val cutX = counterfoilRect.right + gapBeforeCut
            val cutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = FRAME_MUTED
                style = Paint.Style.STROKE
                strokeWidth = 0.85f
                pathEffect = DashPathEffect(floatArrayOf(3.0f, 2.8f), 0f)
            }
            c.drawLine(cutX, pageRect.top - 4f, cutX, pageRect.bottom + 4f, cutPaint)

            drawCounterfoil(
                ctx = ctx,
                c = c,
                rect = counterfoilRect,
                page = page,
                settings = settings,
                students = students,
                bnFont = bnFont,
                enFont = enFont
            )

            val mainRect = RectF(
                counterfoilRect.right + gapW,
                pageRect.top,
                pageRect.right,
                pageRect.bottom
            )
            drawMainCertificate(
                ctx = ctx,
                c = c,
                rect = mainRect,
                page = page,
                settings = settings,
                students = students,
                signatureBitmap = signatureBitmap,
                customAssets = customAssets,
                bnFont = bnFont,
                enFont = enFont
            )
        } else {
            drawMainCertificate(
                ctx = ctx,
                c = c,
                rect = pageRect,
                page = page,
                settings = settings,
                students = students,
                signatureBitmap = signatureBitmap,
                customAssets = customAssets,
                bnFont = bnFont,
                enFont = enFont
            )
        }
    }

    private fun drawCounterfoil(
        ctx: Context?,
        c: Canvas,
        rect: RectF,
        page: TestimonialPageSpec,
        settings: Settings,
        students: List<Student>,
        bnFont: String,
        enFont: String
    ) {
        val cfg = page.config
        val item = page.item
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = FRAME_DARK
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        }
        c.drawRect(rect, borderPaint)

        val hScale = (rect.height() / 594f).coerceIn(0.62f, 1.0f)
        val isLegal = cfg.pageSize == TestimonialPageSize.US_LEGAL
        val padX = 8.5f
        val innerLeft = rect.left + padX
        val innerRight = rect.right - padX
        val innerW = innerRight - innerLeft
        val cx = rect.centerX()
        var y = rect.top + (16f * hScale).coerceAtLeast(11f)

        val schoolPt = cfg.safeCounterfoilSchoolFontPt * (0.86f + 0.14f * hScale)
        val stubBodyPt = cfg.safeCounterfoilBodyFontPt * (0.86f + 0.14f * hScale)
        val bannerStubPt = cfg.safeCounterfoilBannerFontPt * (0.90f + 0.10f * hScale)

        val schoolName = TestimonialPlanner.resolvedSchoolName(cfg, settings)
        val schoolPaint = PdfGen.dualPaint(ctx, schoolPt, true, bnFont, enFont, INK_PRIMARY)
        if (PdfGen.measureMixedText(schoolName, schoolPaint) <= innerW + 2f) {
            PdfGen.drawMixedText(c, schoolName, cx, y, schoolPaint, Paint.Align.CENTER)
            y += schoolPt * 1.24f
        } else {
            val singleLineTry = PdfGen.dualPaint(ctx, schoolPt, true, bnFont, enFont, INK_PRIMARY)
            PdfGen.shrinkMixedToFit(singleLineTry, schoolName, innerW, minSize = min(7.0f, schoolPt * 0.78f))
            if (PdfGen.measureMixedText(schoolName, singleLineTry) <= innerW) {
                PdfGen.drawMixedText(c, schoolName, cx, y, singleLineTry, Paint.Align.CENTER)
                y += schoolPt * 1.24f
            } else {
                wrapText(schoolName, schoolPaint, innerW).take(2).forEach { line ->
                    val lp = PdfGen.dualPaint(ctx, schoolPt * 0.94f, true, bnFont, enFont, INK_PRIMARY)
                    PdfGen.shrinkMixedToFit(lp, line, innerW, minSize = min(6.5f, schoolPt * 0.74f))
                    PdfGen.drawMixedText(c, line, cx, y, lp, Paint.Align.CENTER)
                    y += schoolPt * 1.18f
                }
            }
        }

        val address = TestimonialPlanner.resolvedSchoolAddress(cfg, settings, students)
        if (address.isNotBlank()) {
            val addrPaint = PdfGen.dualPaint(ctx, stubBodyPt, false, bnFont, enFont, INK_SECONDARY)
            wrapText(address, addrPaint, innerW).take(2).forEach { line ->
                val lp = PdfGen.dualPaint(ctx, stubBodyPt, false, bnFont, enFont, INK_SECONDARY)
                PdfGen.shrinkMixedToFit(lp, line, innerW, minSize = min(6.2f, stubBodyPt * 0.78f))
                PdfGen.drawMixedText(c, line, cx, y, lp, Paint.Align.CENTER)
                y += stubBodyPt * 1.24f
            }
        }

        val estd = cfg.establishedYear.trim()
        if (estd.isNotBlank()) {
            val estdText = "স্থাপিত: ${TestimonialPlanner.formatDigits(estd, cfg.numeralMode)}"
            val estdPaint = PdfGen.dualPaint(ctx, stubBodyPt, false, bnFont, enFont, INK_SECONDARY)
            PdfGen.shrinkMixedToFit(estdPaint, estdText, innerW, minSize = min(6.2f, stubBodyPt * 0.78f))
            PdfGen.drawMixedText(c, estdText, cx, y, estdPaint, Paint.Align.CENTER)
            y += stubBodyPt * 1.24f
        } else {
            y += 2f
        }

        // Authentic scroll banner in counterfoil (preserving exact PNG aspect ratio)
        val bannerW = ((innerW - 4f) * (0.85f + 0.15f * hScale)).coerceIn(88f, 142f)
        val bannerH = bannerW / 2.737f
        drawScrollBanner(
            ctx = ctx,
            c = c,
            cx = cx,
            topY = y - 2f,
            w = bannerW,
            h = bannerH,
            title = TestimonialPlanner.resolvedBannerTitle(cfg),
            fontSize = bannerStubPt,
            bnFont = bnFont,
            enFont = enFont
        )
        y += bannerH

        // Bottom two rounded signature boxes (fixed at bottom of stub)
        val boxH = (55f * hScale).coerceIn(38f, 55f)
        val boxGap = (10f * hScale).coerceIn(6f, 10f)
        val bottomPad = (12f * hScale).coerceIn(7f, 12f)
        val box2Bottom = rect.bottom - bottomPad
        val box2Top = box2Bottom - boxH
        val box1Bottom = box2Top - boxGap
        val box1Top = box1Bottom - boxH

        // Distribute the 3 info blocks cleanly down through the middle of the office copy
        val stubTextAreaTop = y
        val stubAvailableMid = (box1Top - stubTextAreaTop).coerceAtLeast(110f)
        val estTextLinesH = stubBodyPt * 1.38f * 10.5f
        val remainingMid = (stubAvailableMid - estTextLinesH).coerceAtLeast(14f)
        val topLeadGap = (remainingMid * 0.22f).coerceIn(6f, 28f)
        val groupGap1 = (remainingMid * 0.18f).coerceIn(5f, 22f)
        val groupGap2 = (remainingMid * 0.18f).coerceIn(5f, 22f)
        val lineExtra = (remainingMid * 0.025f).coerceIn(1.0f, 3.6f)

        y = stubTextAreaTop + topLeadGap

        val metaPaint = PdfGen.dualPaint(ctx, stubBodyPt, false, bnFont, enFont, INK_PRIMARY)
        val serialVal = if (item.serialText.isBlank()) "...................." else item.serialText
        val serialLine = "সিরিয়াল নম্বর: $serialVal"
        val serialP = PdfGen.dualPaint(ctx, stubBodyPt, false, bnFont, enFont, INK_PRIMARY)
        PdfGen.shrinkMixedToFit(serialP, serialLine, innerW, minSize = min(6.2f, stubBodyPt * 0.78f))
        PdfGen.drawMixedText(c, serialLine, innerLeft, y, serialP, Paint.Align.LEFT)
        y += stubBodyPt * 1.55f
        val dateLine = "তারিখ: ${TestimonialPlanner.resolvedIssueDate(cfg)}"
        PdfGen.shrinkMixedToFit(metaPaint, dateLine, innerW, minSize = min(6.2f, stubBodyPt * 0.78f))
        PdfGen.drawMixedText(c, dateLine, innerLeft, y, metaPaint, Paint.Align.LEFT)
        y += groupGap1 + stubBodyPt * 1.15f

        val infoPairs = listOf(
            "নাম:" to item.studentName,
            "পিতার নাম:" to item.fatherName,
            "মাতার নাম:" to item.motherName,
            "জন্মতারিখ:" to item.dateOfBirth
        )
        infoPairs.forEach { (label, value) ->
            y = drawCounterfoilLabeledLine(
                ctx = ctx,
                c = c,
                x = innerLeft,
                y = y,
                maxW = innerW,
                label = label,
                value = value,
                fontSize = stubBodyPt,
                bnFont = bnFont,
                enFont = enFont
            )
            y += lineExtra
        }

        y += groupGap2
        val classLabel = classShortBn(item.cls, settings).ifBlank { classNameBn(item.cls, settings) }
        val rollLabel = if (item.isBlank) "" else TestimonialPlanner.formatRoll(item.roll, cfg)
        val academicPairs = listOf(
            "শ্রেণি:" to classLabel,
            "রোল নম্বর:" to rollLabel,
            "শিক্ষাবর্ষ:" to if (item.isBlank) "" else item.sessionYear
        )
        academicPairs.forEach { (label, value) ->
            y = drawCounterfoilLabeledLine(
                ctx = ctx,
                c = c,
                x = innerLeft,
                y = y,
                maxW = innerW,
                label = label,
                value = value,
                fontSize = stubBodyPt,
                bnFont = bnFont,
                enFont = enFont
            )
            y += lineExtra
        }

        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = FRAME_MUTED
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_SECONDARY
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
            pathEffect = DashPathEffect(floatArrayOf(1.8f, 1.8f), 0f)
        }
        val boxTextPaint = PdfGen.dualPaint(ctx, stubBodyPt, false, bnFont, enFont, INK_PRIMARY)

        if (box1Top >= y + 2f) {
            val r1 = RectF(innerLeft + 1f, box1Top, innerRight - 1f, box1Bottom)
            c.drawRoundRect(r1, 9f, 9f, boxPaint)
            val l1 = "ছাত্র/ছাত্রীর স্বাক্ষর:"
            val p1 = PdfGen.dualPaint(ctx, stubBodyPt, false, bnFont, enFont, INK_PRIMARY)
            PdfGen.shrinkMixedToFit(p1, l1, r1.width() - 32f, minSize = min(6.2f, stubBodyPt * 0.78f))
            val row1Y = r1.top + boxH * 0.42f
            val row2Y = r1.top + boxH * 0.76f
            PdfGen.drawMixedText(c, l1, r1.left + 8f, row1Y, p1, Paint.Align.LEFT)
            val l1End = r1.left + 8f + PdfGen.measureMixedText(l1, p1) + 4f
            if (l1End < r1.right - 8f) {
                c.drawLine(l1End, row1Y + 1f, r1.right - 8f, row1Y + 1f, dotPaint)
            }
            val dateBoxP = PdfGen.dualPaint(ctx, stubBodyPt, false, bnFont, enFont, INK_PRIMARY)
            PdfGen.shrinkMixedToFit(dateBoxP, "তারিখ:", r1.width() - 16f, minSize = min(6.2f, stubBodyPt * 0.78f))
            PdfGen.drawMixedText(c, "তারিখ:", r1.left + 8f, row2Y, dateBoxP, Paint.Align.LEFT)

            val r2 = RectF(innerLeft + 1f, box2Top, innerRight - 1f, box2Bottom)
            c.drawRoundRect(r2, 9f, 9f, boxPaint)
            val l2 = "প্রদানকারী শিক্ষকের স্বাক্ষর:"
            val p2 = PdfGen.dualPaint(ctx, stubBodyPt, false, bnFont, enFont, INK_PRIMARY)
            PdfGen.shrinkMixedToFit(p2, l2, r2.width() - 30f, minSize = min(6.0f, stubBodyPt * 0.75f))
            PdfGen.drawMixedText(c, l2, r2.left + 8f, r2.top + boxH * 0.42f, p2, Paint.Align.LEFT)
            val l2End = r2.left + 8f + PdfGen.measureMixedText(l2, p2) + 4f
            if (l2End < r2.right - 8f) {
                c.drawLine(l2End, r2.top + boxH * 0.42f + 1f, r2.right - 8f, r2.top + boxH * 0.42f + 1f, dotPaint)
            }
            PdfGen.drawMixedText(c, "তারিখ:", r2.left + 8f, r2.top + boxH * 0.76f, dateBoxP, Paint.Align.LEFT)
        } else if (box2Top >= y + 2f) {
            // Fallback: draw at least issuer signature box if tall stub content encroaches slightly
            val r2 = RectF(innerLeft + 1f, box2Top, innerRight - 1f, box2Bottom)
            c.drawRoundRect(r2, 9f, 9f, boxPaint)
            val l2 = "প্রদানকারী শিক্ষকের স্বাক্ষর:"
            val p2 = PdfGen.dualPaint(ctx, stubBodyPt, false, bnFont, enFont, INK_PRIMARY)
            PdfGen.shrinkMixedToFit(p2, l2, r2.width() - 30f, minSize = min(6.0f, stubBodyPt * 0.75f))
            PdfGen.drawMixedText(c, l2, r2.left + 8f, r2.top + boxH * 0.42f, p2, Paint.Align.LEFT)
            val l2End = r2.left + 8f + PdfGen.measureMixedText(l2, p2) + 4f
            if (l2End < r2.right - 8f) {
                c.drawLine(l2End, r2.top + boxH * 0.42f + 1f, r2.right - 8f, r2.top + boxH * 0.42f + 1f, dotPaint)
            }
            PdfGen.drawMixedText(c, "তারিখ:", r2.left + 8f, r2.top + boxH * 0.76f, boxTextPaint, Paint.Align.LEFT)
        }
    }

    private fun drawCounterfoilLabeledLine(
        ctx: Context?,
        c: Canvas,
        x: Float,
        y: Float,
        maxW: Float,
        label: String,
        value: String,
        fontSize: Float,
        bnFont: String,
        enFont: String
    ): Float {
        val text = if (value.isBlank()) "$label ................" else "$label $value"
        val p = PdfGen.dualPaint(ctx, fontSize, false, bnFont, enFont, INK_PRIMARY)
        val lines = wrapText(text, p, maxW).take(2)
        var curY = y
        val step = fontSize * 1.38f
        lines.forEach { line ->
            val lp = PdfGen.dualPaint(ctx, fontSize, false, bnFont, enFont, INK_PRIMARY)
            PdfGen.shrinkMixedToFit(lp, line, maxW, minSize = min(6.2f, fontSize * 0.78f))
            PdfGen.drawMixedText(c, line, x, curY, lp, Paint.Align.LEFT)
            curY += step
        }
        return curY
    }

    private fun drawMainCertificate(
        ctx: Context?,
        c: Canvas,
        rect: RectF,
        page: TestimonialPageSpec,
        settings: Settings,
        students: List<Student>,
        signatureBitmap: Bitmap?,
        customAssets: TestimonialCustomAssets,
        bnFont: String,
        enFont: String
    ) {
        val cfg = page.config
        val item = page.item

        drawCertificateBorder(
            ctx = ctx,
            c = c,
            rect = rect,
            style = cfg.borderStyle,
            customSideOrnament = customAssets.sideOrnament,
            sideDesignMode = cfg.sideDesignMode,
            sideDesignSizePt = cfg.safeSideDesignSizePt
        )

        val isBundledOrnateFrame = cfg.borderStyle == TestimonialBorderStyle.ORNAMENTAL_CLASSIC && customAssets.sideOrnament == null
        val isCustomFullFrame = customAssets.sideOrnament != null && cfg.sideDesignMode == TestimonialSideDesignMode.FULL_FRAME
        val frameTopClearY = when {
            isBundledOrnateFrame -> rect.top + rect.height() * 0.048f
            isCustomFullFrame -> rect.top + rect.height() * 0.072f
            else -> rect.top + 14f
        }
        val frameBottomClearY = when {
            isBundledOrnateFrame -> rect.bottom - rect.height() * 0.046f
            isCustomFullFrame -> rect.bottom - rect.height() * 0.073f
            else -> rect.bottom - 14f
        }
        val frameSidePad = when {
            isBundledOrnateFrame -> rect.width() * 0.033f + 8f
            isCustomFullFrame -> rect.width() * 0.048f + 10f
            else -> 24f
        }

        val contentLeft = rect.left + frameSidePad
        val contentRight = rect.right - frameSidePad
        val contentW = (contentRight - contentLeft).coerceAtLeast(200f)
        val cx = rect.centerX()

        // Centered Watermark behind body text (with Y-offset, uniform scale, and X/Y stretch)
        if (cfg.showWatermark) {
            val wmBmp = customAssets.watermarkLogo
                ?: (if (cfg.watermarkUseRightLogo) customAssets.rightLogo else null)
                ?: loadBundledAsset(ctx, "testimonial/dpe_logo_official.png")
                ?: PdfGen.resolveLogoBitmap(ctx, "color")
                ?: PdfGen.resolveLogoBitmap(ctx, settings.dpeLogo)
            if (wmBmp != null && wmBmp.width > 0 && wmBmp.height > 0) {
                val baseWmSize = min(rect.width() * 0.52f, rect.height() * 0.60f) * cfg.safeWatermarkScale
                val wmAspect = wmBmp.width.toFloat() / wmBmp.height.toFloat()
                val naturalW = if (wmAspect >= 1f) baseWmSize else baseWmSize * wmAspect
                val naturalH = if (wmAspect >= 1f) baseWmSize / wmAspect else baseWmSize
                val wmW = naturalW * cfg.safeWatermarkStretchX
                val wmH = naturalH * cfg.safeWatermarkStretchY
                val wmCx = cx
                val wmCy = rect.top + rect.height() * 0.54f + cfg.safeWatermarkOffsetYPt
                val wmRect = RectF(wmCx - wmW / 2f, wmCy - wmH / 2f, wmCx + wmW / 2f, wmCy + wmH / 2f)
                val wmAlphaInt = (cfg.safeWatermarkAlpha * 255f).toInt().coerceIn(8, 95)
                val wmPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = wmAlphaInt }
                c.drawBitmap(wmBmp, null, wmRect, wmPaint)
            }
        }

        // Top Header: Coordinated Left & Right Logos + Center Titles
        val logoSize = cfg.safeLogoSizePt
        val headerTop = frameTopClearY + 6f
        val minCenterGap = if (cfg.pageSize == TestimonialPageSize.US_LEGAL) 220f else 170f
        val maxPull = ((contentW - logoSize * 2f - minCenterGap) / 2f).coerceAtLeast(0f)
        val pull = cfg.safeLogoCenterPullPt.coerceAtMost(maxPull)
        val leftSealCx = contentLeft + logoSize / 2f + 10f + pull
        val rightLogoCx = contentRight - logoSize / 2f - 10f - pull
        val logoCy = headerTop + logoSize / 2f + cfg.safeLogoOffsetYPt

        if (cfg.showGovtSeal) {
            val leftBmp = customAssets.leftLogo ?: loadBundledAsset(ctx, "testimonial/govt_seal.png")
            if (leftBmp != null && leftBmp.width > 0 && leftBmp.height > 0) {
                drawBitmapCenteredFit(c, leftBmp, leftSealCx, logoCy, logoSize, logoSize)
            } else {
                drawBangladeshGovtSeal(ctx, c, leftSealCx, logoCy, logoSize / 2f, bnFont)
            }
        }
        if (cfg.showDpeLogo) {
            val rightBmp = customAssets.rightLogo
                ?: loadBundledAsset(ctx, "testimonial/dpe_logo_official.png")
                ?: PdfGen.resolveLogoBitmap(ctx, "color")
                ?: PdfGen.resolveLogoBitmap(ctx, settings.dpeLogo)
            if (rightBmp != null && rightBmp.width > 0 && rightBmp.height > 0) {
                drawBitmapCenteredFit(c, rightBmp, rightLogoCx, logoCy, logoSize, logoSize)
            }
        }

        val leftReserve = if (cfg.showGovtSeal) logoSize + 20f + pull else 0f
        val rightReserve = if (cfg.showDpeLogo) logoSize + 20f + pull else 0f
        val centerMaxW = (contentW - leftReserve - rightReserve).coerceAtLeast(160f)
        var y = headerTop + 11f

        val govtPt = cfg.safeGovtHeaderFontPt
        if (cfg.showGovtHeader) {
            val govtLines = listOf(cfg.govtLine1, cfg.govtLine2, cfg.govtLine3)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            govtLines.forEach { line ->
                val gp = PdfGen.dualPaint(ctx, govtPt, false, bnFont, enFont, INK_PRIMARY)
                PdfGen.shrinkMixedToFit(gp, line, centerMaxW, minSize = 6.5f)
                PdfGen.drawMixedText(c, line, cx, y, gp, Paint.Align.CENTER)
                y += govtPt * 1.24f
            }
            y += 4.0f
        } else {
            y += 8f
        }

        val schoolPt = cfg.safeSchoolFontPt
        val schoolName = TestimonialPlanner.resolvedSchoolName(cfg, settings)
        val schoolPaint = PdfGen.dualPaint(ctx, schoolPt, true, bnFont, enFont, INK_PRIMARY)
        val schoolMaxW = if (logoCy + logoSize / 2f < y - 4f) {
            (contentW - 24f).coerceAtLeast(centerMaxW)
        } else {
            (centerMaxW + 18f).coerceAtMost(contentW - 16f)
        }
        PdfGen.shrinkMixedToFit(schoolPaint, schoolName, schoolMaxW, step = 0.4f, minSize = 9.0f)
        PdfGen.drawMixedText(c, schoolName, cx, y + 3f, schoolPaint, Paint.Align.CENTER)
        y += (schoolPt * 1.12f).coerceAtLeast(16f)

        val addrPt = cfg.safeAddressFontPt
        val schoolAddress = TestimonialPlanner.resolvedSchoolAddress(cfg, settings, students)
        if (schoolAddress.isNotBlank()) {
            val addrPaint = PdfGen.dualPaint(ctx, addrPt, false, bnFont, enFont, INK_PRIMARY)
            PdfGen.shrinkMixedToFit(addrPaint, schoolAddress, centerMaxW, minSize = 6.5f)
            PdfGen.drawMixedText(c, schoolAddress, cx, y, addrPaint, Paint.Align.CENTER)
            y += addrPt * 1.24f
        }

        val estd = cfg.establishedYear.trim()
        if (estd.isNotBlank()) {
            val estdText = "স্থাপিত: ${TestimonialPlanner.formatDigits(estd, cfg.numeralMode)}"
            val estdPaint = PdfGen.dualPaint(ctx, addrPt, false, bnFont, enFont, INK_PRIMARY)
            PdfGen.shrinkMixedToFit(estdPaint, estdText, centerMaxW, minSize = 6.5f)
            PdfGen.drawMixedText(c, estdText, cx, y, estdPaint, Paint.Align.CENTER)
            y += addrPt * 1.18f
        }

        // Centered Scroll Ribbon Banner using authentic bundled scroll asset
        val bannerW = (contentW * 0.37f).coerceIn(184f, 256f)
        val bannerH = bannerW / 2.737f
        val bannerTopY = y - 2f
        val bannerTitlePt = if (cfg.pageSize == TestimonialPageSize.US_LEGAL) {
            cfg.safeBannerFontPt
        } else {
            (cfg.safeBannerFontPt * 0.90f).coerceAtLeast(10f)
        }
        drawScrollBanner(
            ctx = ctx,
            c = c,
            cx = cx,
            topY = bannerTopY,
            w = bannerW,
            h = bannerH,
            title = TestimonialPlanner.resolvedBannerTitle(cfg),
            fontSize = bannerTitlePt,
            bnFont = bnFont,
            enFont = enFont
        )
        y = bannerTopY + bannerH + 6f

        // Serial Number (left) & Date (right)
        val serialPt = cfg.safeSerialFontPt
        val serialLabelPaint = PdfGen.dualPaint(ctx, serialPt, true, bnFont, enFont, INK_PRIMARY)
        val serialValPaint = PdfGen.dualPaint(ctx, serialPt, false, bnFont, enFont, INK_PRIMARY)
        val serialPrefix = "সিরিয়াল নম্বর: "
        PdfGen.drawMixedText(c, serialPrefix, contentLeft, y, serialLabelPaint, Paint.Align.LEFT)
        val prefixW = PdfGen.measureMixedText(serialPrefix, serialLabelPaint)
        if (item.serialText.isBlank()) {
            val dotP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK_SECONDARY
                style = Paint.Style.STROKE
                strokeWidth = 0.75f
                pathEffect = DashPathEffect(floatArrayOf(2.0f, 1.8f), 0f)
            }
            c.drawLine(contentLeft + prefixW + 2f, y + 2f, contentLeft + prefixW + 88f, y + 2f, dotP)
        } else {
            PdfGen.drawMixedText(c, item.serialText, contentLeft + prefixW, y, serialValPaint, Paint.Align.LEFT)
        }

        val datePt = cfg.safeDateFontPt
        val dateLabelPaint = PdfGen.dualPaint(ctx, datePt, true, bnFont, enFont, INK_PRIMARY)
        val dateValPaint = PdfGen.dualPaint(ctx, datePt, false, bnFont, enFont, INK_PRIMARY)
        val dateText = TestimonialPlanner.resolvedIssueDate(cfg)
        val datePrefix = "তারিখ: "
        val dateValueW = PdfGen.measureMixedText(dateText, dateValPaint)
        PdfGen.drawMixedText(c, dateText, contentRight, y, dateValPaint, Paint.Align.RIGHT)
        PdfGen.drawMixedText(c, datePrefix, contentRight - dateValueW, y, dateLabelPaint, Paint.Align.RIGHT)

        val bodyTopGap = if (cfg.pageSize == TestimonialPageSize.US_LEGAL) {
            cfg.safeBodyTopGapPt
        } else {
            cfg.safeBodyTopGapPt * 0.88f
        }
        y += bodyTopGap

        // Pre-compute bottom-right signature geometry & body font sizes
        val bodyFontPt = if (cfg.pageSize == TestimonialPageSize.US_LEGAL) {
            cfg.safeBodyFontPt
        } else {
            (cfg.safeBodyFontPt * 0.94f).coerceAtLeast(7.5f)
        }
        val bodyLineH = (bodyFontPt * 2.18f).coerceIn(18f, 36f)
        val sigTextPt = if (cfg.pageSize == TestimonialPageSize.US_LEGAL) {
            cfg.safeSignatureTextFontPt
        } else {
            (cfg.safeSignatureTextFontPt * 0.94f).coerceAtLeast(7.0f)
        }

        val signPlace = TestimonialPlanner.resolvedSignPlace(cfg, settings, students)
        val sigTitle = cfg.headTeacherTitle.trim().ifBlank { "(প্রধান শিক্ষক)" }
        val sigLines = buildList {
            add(sigTitle)
            add(schoolName)
            if (signPlace.isNotBlank()) add(signPlace)
        }
        val maxSigW = min(240f, contentW * 0.45f)
        val sigLineStep = sigTextPt * 1.30f
        val sigCenterX = (contentRight - max(108f, maxSigW * 0.50f)).coerceAtLeast(contentLeft + contentW * 0.62f)
        val lastSigBaseline = frameBottomClearY - 10f
        val sigTextStartY = lastSigBaseline - (sigLines.size - 1) * sigLineStep

        val topSigPaint = PdfGen.dualPaint(ctx, sigTextPt, false, bnFont, enFont, INK_PRIMARY)
        PdfGen.shrinkMixedToFit(topSigPaint, sigLines.first(), maxSigW, minSize = 6.5f)
        val sigTextTopY = sigTextStartY + topSigPaint.bn.fontMetrics.ascent

        val sigAreaBottom = if (cfg.showSignatureLine) {
            val sigLineY = sigTextTopY - cfg.safeSignatureLabelToLineGapPt
            val titleW = PdfGen.measureMixedText(sigLines.first(), topSigPaint)
            val lineHalfW = (titleW / 2f + 24f).coerceIn(48f, maxSigW * 0.48f)
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK_PRIMARY
                style = Paint.Style.STROKE
                strokeWidth = 0.85f
            }
            c.drawLine(sigCenterX - lineHalfW, sigLineY, sigCenterX + lineHalfW, sigLineY, linePaint)
            sigLineY - cfg.safeSignatureLineToImageGapPt
        } else {
            sigTextTopY - cfg.safeSignatureLineToImageGapPt
        }

        val hasSigImg = cfg.showSignatureImage && signatureBitmap != null && signatureBitmap.width > 0 && signatureBitmap.height > 0
        var sigDrawW = 0f
        var sigDrawH = 0f
        if (hasSigImg && signatureBitmap != null) {
            val maxW = 92f * cfg.safeSignatureScale
            val maxH = 34f * cfg.safeSignatureScale
            val scaleRatio = min(maxW / signatureBitmap.width, maxH / signatureBitmap.height)
            sigDrawW = (signatureBitmap.width * scaleRatio).coerceAtLeast(14f)
            sigDrawH = (signatureBitmap.height * scaleRatio).coerceAtLeast(8f)
        }
        val sigBlockTop = sigAreaBottom - sigDrawH
        val bodyBottomLimit = (sigBlockTop - 20f).coerceAtMost(frameBottomClearY - 96f)

        // Certificate Body with Exact Reference Inline Dashed Underlines & Stretch Justification
        val tokens = TestimonialPlanner.parseBodyTokens(item, cfg, settings)
        val afterBodyY = drawInlineTokenParagraph(
            ctx = ctx,
            c = c,
            tokens = tokens,
            left = contentLeft + 2f,
            right = contentRight - 2f,
            startY = y,
            maxBottomY = bodyBottomLimit.coerceAtLeast(y + 40f),
            firstLineIndent = 46f,
            baseFontSize = bodyFontPt,
            lineHeight = bodyLineH,
            bnFont = bnFont,
            enFont = enFont
        )

        val closingLine = TestimonialPlanner.resolvedClosingLine(cfg)
        if (closingLine.isNotBlank() && afterBodyY + 8f < sigBlockTop - 4f) {
            val closePaint = PdfGen.dualPaint(ctx, bodyFontPt, false, bnFont, enFont, INK_PRIMARY)
            val closeLines = wrapText(closingLine, closePaint, contentW - 48f)
            var closeY = afterBodyY + 10f
            val closeStep = (bodyFontPt * 1.55f).coerceAtLeast(14f)
            closeLines.forEachIndexed { idx, line ->
                val xOff = if (idx == 0) contentLeft + 46f else contentLeft + 2f
                PdfGen.drawMixedText(c, line, xOff, closeY, closePaint, Paint.Align.LEFT)
                closeY += closeStep
            }
        }

        if (hasSigImg && signatureBitmap != null) {
            val dst = RectF(
                sigCenterX - sigDrawW / 2f,
                sigAreaBottom - sigDrawH,
                sigCenterX + sigDrawW / 2f,
                sigAreaBottom
            )
            c.drawBitmap(signatureBitmap, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
        }

        sigLines.forEachIndexed { idx, line ->
            val p = PdfGen.dualPaint(
                ctx = ctx,
                size = sigTextPt,
                bold = false,
                bnFontId = bnFont,
                enFontId = enFont,
                textColor = INK_PRIMARY
            )
            PdfGen.shrinkMixedToFit(p, line, maxSigW, minSize = 6.5f)
            PdfGen.drawMixedText(c, line, sigCenterX, sigTextStartY + idx * sigLineStep, p, Paint.Align.CENTER)
        }
    }

    private fun drawBitmapCenteredFit(
        c: Canvas,
        bmp: Bitmap,
        cx: Float,
        cy: Float,
        boxW: Float,
        boxH: Float
    ) {
        val aspect = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
        val drawW: Float
        val drawH: Float
        if (aspect >= boxW / boxH) {
            drawW = boxW
            drawH = boxW / aspect
        } else {
            drawH = boxH
            drawW = boxH * aspect
        }
        val dst = RectF(cx - drawW / 2f, cy - drawH / 2f, cx + drawW / 2f, cy + drawH / 2f)
        c.drawBitmap(bmp, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
    }

    private sealed interface LayoutAtom {
        data class Word(val text: String, val width: Float, val addSpaceBefore: Boolean) : LayoutAtom
        data class BlankField(val value: String, var width: Float, val addSpaceBefore: Boolean) : LayoutAtom
    }

    private data class AtomCluster(
        val atoms: List<LayoutAtom>,
        val totalWidth: Float,
        val leadingSpace: Boolean
    )

    private fun drawInlineTokenParagraph(
        ctx: Context?,
        c: Canvas,
        tokens: List<TestimonialBodyToken>,
        left: Float,
        right: Float,
        startY: Float,
        maxBottomY: Float,
        firstLineIndent: Float,
        baseFontSize: Float,
        lineHeight: Float,
        bnFont: String,
        enFont: String
    ): Float {
        val textPaint = PdfGen.dualPaint(ctx, baseFontSize, false, bnFont, enFont, INK_PRIMARY)
        val fieldPaint = PdfGen.dualPaint(ctx, baseFontSize, false, bnFont, enFont, INK_PRIMARY)
        val spaceW = PdfGen.measureMixedText(" ", textPaint).coerceAtLeast(3.2f)
        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_SECONDARY
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
            pathEffect = DashPathEffect(floatArrayOf(2.0f, 1.8f), 0f)
        }

        // Flatten tokens into raw atoms
        val rawAtoms = mutableListOf<LayoutAtom>()
        var pendingSpace = false
        tokens.forEach { tok ->
            when (tok) {
                is TestimonialBodyToken.Plain -> {
                    val parts = tok.text.split(Regex(" +"))
                    parts.forEachIndexed { idx, part ->
                        if (part.isEmpty()) {
                            pendingSpace = true
                        } else {
                            val isPunct = part in setOf(",", "।", ".", ";", ":")
                            val spaceBefore = (pendingSpace || idx > 0) && !isPunct
                            rawAtoms.add(
                                LayoutAtom.Word(
                                    text = part,
                                    width = PdfGen.measureMixedText(part, textPaint),
                                    addSpaceBefore = spaceBefore
                                )
                            )
                            pendingSpace = false
                        }
                    }
                    if (tok.text.endsWith(" ")) pendingSpace = true
                }
                is TestimonialBodyToken.Field -> {
                    val v = tok.value.trim()
                    val measured = if (v.isEmpty()) 0f else PdfGen.measureMixedText(v, fieldPaint) + 26f
                    val boxW = max(tok.minWidthPt, measured).coerceAtMost(right - left - 20f)
                    rawAtoms.add(
                        LayoutAtom.BlankField(
                            value = v,
                            width = boxW,
                            addSpaceBefore = pendingSpace
                        )
                    )
                    pendingSpace = false
                }
            }
        }

        // Group label words (ending with ":") with their immediately following BlankField,
        // and attach trailing punctuation (",", "।", etc.) so labels & commas never orphan across lines.
        val clusters = mutableListOf<AtomCluster>()
        var idx = 0
        while (idx < rawAtoms.size) {
            val group = mutableListOf<LayoutAtom>()
            val first = rawAtoms[idx]
            val leadingSpace = when (first) {
                is LayoutAtom.Word -> first.addSpaceBefore
                is LayoutAtom.BlankField -> first.addSpaceBefore
            }
            group.add(first)
            idx++

            // Bind single-word or 2-word field labels (e.g. "রোল নম্বর:" or "পিতা:") to their following BlankField
            val next1 = rawAtoms.getOrNull(idx)
            val next2 = rawAtoms.getOrNull(idx + 1)
            if (first is LayoutAtom.Word && first.text.endsWith(":") && next1 is LayoutAtom.BlankField) {
                group.add(next1)
                idx++
            } else if (
                first is LayoutAtom.Word &&
                first.text in setOf("রোল", "জন্ম", "পিতার", "মাতার", "ছাত্র/ছাত্রীর", "শিক্ষার্থীর", "ক্রমিক", "সিরিয়াল", "প্রদত্ত") &&
                next1 is LayoutAtom.Word &&
                next1.text.endsWith(":") &&
                next2 is LayoutAtom.BlankField
            ) {
                group.add(next1)
                group.add(next2)
                idx += 2
            }

            // Attach trailing standalone punctuation (like "," or "।")
            while (idx < rawAtoms.size) {
                val peek = rawAtoms[idx]
                if (peek is LayoutAtom.Word && peek.text in setOf(",", "।", ".", ";") && !peek.addSpaceBefore) {
                    group.add(peek)
                    idx++
                } else {
                    break
                }
            }

            var groupW = 0f
            group.forEachIndexed { gIdx, a ->
                if (gIdx > 0) {
                    val sp = when (a) {
                        is LayoutAtom.Word -> if (a.addSpaceBefore) spaceW else 2.2f
                        is LayoutAtom.BlankField -> if (a.addSpaceBefore) spaceW else 0f
                    }
                    groupW += sp
                }
                groupW += when (a) {
                    is LayoutAtom.Word -> a.width
                    is LayoutAtom.BlankField -> a.width
                }
            }
            clusters.add(AtomCluster(group, groupW, leadingSpace))
        }

        // Greedy wrap clusters into lines
        val lines = mutableListOf<MutableList<LayoutAtom>>()
        var currentLine = mutableListOf<LayoutAtom>()
        var curW = 0f

        fun maxWForLine(lineIdx: Int): Float = if (lineIdx == 0) (right - left - firstLineIndent) else (right - left)

        clusters.forEach { cluster ->
            val sp = if (currentLine.isNotEmpty() && cluster.leadingSpace) spaceW else 0f
            val limit = maxWForLine(lines.size)
            if (currentLine.isNotEmpty() && curW + sp + cluster.totalWidth > limit) {
                lines.add(currentLine)
                currentLine = mutableListOf()
                curW = 0f
            }
            val actualSp = if (currentLine.isNotEmpty() && cluster.leadingSpace) spaceW else 0f
            cluster.atoms.forEachIndexed { aIdx, atom ->
                val adjusted = if (currentLine.isEmpty() && aIdx == 0) {
                    when (atom) {
                        is LayoutAtom.Word -> atom.copy(addSpaceBefore = false)
                        is LayoutAtom.BlankField -> atom.copy(addSpaceBefore = false)
                    }
                } else {
                    atom
                }
                currentLine.add(adjusted)
            }
            curW += actualSp + cluster.totalWidth
        }
        if (currentLine.isNotEmpty()) lines.add(currentLine)

        // Expand BlankField dashed widths gently across lines with leftover slack
        lines.forEachIndexed { lIdx, lineAtoms ->
            val fieldAtoms = lineAtoms.filterIsInstance<LayoutAtom.BlankField>()
            if (fieldAtoms.isNotEmpty() && (lIdx < lines.lastIndex || fieldAtoms.size >= 2)) {
                val limit = maxWForLine(lIdx)
                val used = measureLineWidth(lineAtoms, spaceW)
                val slack = (limit - used).coerceAtLeast(0f)
                if (slack > 8f) {
                    val extraTotal = (slack * 0.92f).coerceAtMost(fieldAtoms.size * 115f)
                    val perField = extraTotal / fieldAtoms.size.toFloat()
                    fieldAtoms.forEach { it.width += perField }
                }
            }
        }

        val actualLineHeight = if (lines.size > 1 && startY + lines.size * lineHeight > maxBottomY) {
            ((maxBottomY - startY) / lines.size.toFloat()).coerceIn(17f, lineHeight)
        } else {
            lineHeight
        }

        var y = startY
        lines.forEachIndexed { lIdx, lineAtoms ->
            var x = if (lIdx == 0) left + firstLineIndent else left
            lineAtoms.forEachIndexed { atomIdx, atom ->
                if (atomIdx > 0) {
                    val needsFullSpace = when (atom) {
                        is LayoutAtom.Word -> atom.addSpaceBefore
                        is LayoutAtom.BlankField -> atom.addSpaceBefore
                    }
                    x += if (needsFullSpace) {
                        spaceW
                    } else if (atom is LayoutAtom.Word && atom.text in setOf(",", "।", ".", ";")) {
                        2.5f
                    } else {
                        0f
                    }
                }
                when (atom) {
                    is LayoutAtom.Word -> {
                        PdfGen.drawMixedText(c, atom.text, x, y, textPaint, Paint.Align.LEFT)
                        x += atom.width
                    }
                    is LayoutAtom.BlankField -> {
                        c.drawLine(x, y + 2.8f, x + atom.width, y + 2.8f, dashPaint)
                        if (atom.value.isNotBlank()) {
                            val vp = PdfGen.dualPaint(ctx, baseFontSize, false, bnFont, enFont, INK_PRIMARY)
                            PdfGen.shrinkMixedToFit(vp, atom.value, atom.width - 8f, minSize = 7.5f)
                            PdfGen.drawMixedText(c, atom.value, x + atom.width / 2f, y - 0.5f, vp, Paint.Align.CENTER)
                        }
                        x += atom.width
                    }
                }
            }
            y += actualLineHeight
        }
        return y
    }

    private fun measureLineWidth(lineAtoms: List<LayoutAtom>, spaceW: Float): Float {
        var total = 0f
        lineAtoms.forEachIndexed { idx, atom ->
            if (idx > 0) {
                val sp = when (atom) {
                    is LayoutAtom.Word -> if (atom.addSpaceBefore) spaceW else if (atom.text in setOf(",", "।", ".", ";")) 2.5f else 0f
                    is LayoutAtom.BlankField -> if (atom.addSpaceBefore) spaceW else 0f
                }
                total += sp
            }
            total += when (atom) {
                is LayoutAtom.Word -> atom.width
                is LayoutAtom.BlankField -> atom.width
            }
        }
        return total
    }

    /**
     * Renders the exact classic horizontal scroll banner using the bundled high-res transparent PNG,
     * falling back to crisp vector curves if assets are unavailable (e.g. unit tests).
     */
    private fun drawScrollBanner(
        ctx: Context?,
        c: Canvas,
        cx: Float,
        topY: Float,
        w: Float,
        h: Float,
        title: String,
        fontSize: Float,
        bnFont: String,
        enFont: String
    ) {
        val left = cx - w / 2f
        val right = cx + w / 2f
        val bottom = topY + h
        val scrollBmp = loadBundledAsset(ctx, "testimonial/scroll_banner.png")

        if (scrollBmp != null && scrollBmp.width > 0 && scrollBmp.height > 0) {
            val dst = RectF(left, topY, right, bottom)
            c.drawBitmap(scrollBmp, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))

            val tp = PdfGen.dualPaint(ctx, fontSize, true, bnFont, enFont, INK_PRIMARY)
            PdfGen.shrinkMixedToFit(tp, title, w * 0.74f, minSize = 7.0f)
            // The flat horizontal strip inside scroll_banner.png sits at y in [0.256..0.742] -> center at 0.499 * h
            val faceCenterY = topY + h * 0.498f
            val textY = faceCenterY - (tp.bn.ascent() + tp.bn.descent()) / 2f
            PdfGen.drawMixedText(c, title, cx, textY, tp, Paint.Align.CENTER)
            return
        }

        val curlW = (h * 0.19f).coerceIn(6.5f, 13f)
        val curlOffset = (h * 0.14f).coerceIn(2.8f, 6.5f)
        val faceTop = topY + h * 0.25f
        val faceBottom = topY + h * 0.74f

        val faceFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                left, faceTop, left, faceBottom,
                intArrayOf(0xFFFFFFFF.toInt(), 0xFFF3F6FA.toInt(), 0xFFE9EEF5.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            style = Paint.Style.FILL
        }
        val curlFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                left, topY, left, bottom,
                intArrayOf(0xFFF8FAFC.toInt(), 0xFFE2E8F0.toInt(), 0xFFCBD5E1.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            style = Paint.Style.FILL
        }
        val foldShadowFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFC5CED9.toInt()
            style = Paint.Style.FILL
        }
        val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1E293B.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 0.85f
            strokeJoin = Paint.Join.ROUND
        }

        val bodyLeft = left + curlW * 0.9f
        val bodyRight = right - curlW * 0.9f

        val leftCurlRect = RectF(left, faceTop + curlOffset, left + curlW * 1.45f, bottom)
        c.drawRoundRect(leftCurlRect, curlW * 0.6f, curlW * 0.6f, curlFill)
        c.drawRoundRect(leftCurlRect, curlW * 0.6f, curlW * 0.6f, outline)

        val rightCurlRect = RectF(right - curlW * 1.45f, topY, right, faceBottom - curlOffset)
        c.drawRoundRect(rightCurlRect, curlW * 0.6f, curlW * 0.6f, curlFill)
        c.drawRoundRect(rightCurlRect, curlW * 0.6f, curlW * 0.6f, outline)

        val bodyRect = RectF(bodyLeft, faceTop, bodyRight, faceBottom)
        c.drawRoundRect(bodyRect, 5f, 5f, faceFill)
        c.drawRoundRect(bodyRect, 5f, 5f, outline)

        val leftSpiral = RectF(bodyLeft - curlW * 0.45f, faceBottom - curlOffset * 0.2f, bodyLeft + curlW * 0.45f, faceBottom + curlOffset)
        c.drawRoundRect(leftSpiral, curlW * 0.35f, curlW * 0.35f, foldShadowFill)
        c.drawRoundRect(leftSpiral, curlW * 0.35f, curlW * 0.35f, outline)

        val rightSpiral = RectF(bodyRight - curlW * 0.45f, faceTop - curlOffset, bodyRight + curlW * 0.45f, faceTop + curlOffset * 0.2f)
        c.drawRoundRect(rightSpiral, curlW * 0.35f, curlW * 0.35f, foldShadowFill)
        c.drawRoundRect(rightSpiral, curlW * 0.35f, curlW * 0.35f, outline)

        val tp = PdfGen.dualPaint(ctx, fontSize, true, bnFont, enFont, INK_PRIMARY)
        PdfGen.shrinkMixedToFit(tp, title, bodyRect.width() - 16f, minSize = 7.0f)
        val textY = bodyRect.centerY() - (tp.bn.ascent() + tp.bn.descent()) / 2f
        PdfGen.drawMixedText(c, title, cx, textY, tp, Paint.Align.CENTER)
    }

    private fun drawCertificateBorder(
        ctx: Context?,
        c: Canvas,
        rect: RectF,
        style: TestimonialBorderStyle,
        customSideOrnament: Bitmap? = null,
        sideDesignMode: TestimonialSideDesignMode = TestimonialSideDesignMode.FOUR_CORNERS,
        sideDesignSizePt: Float = 88f
    ) {
        if (customSideOrnament != null && customSideOrnament.width > 0 && customSideOrnament.height > 0 &&
            sideDesignMode == TestimonialSideDesignMode.FULL_FRAME
        ) {
            c.drawBitmap(customSideOrnament, null, rect, Paint(Paint.FILTER_BITMAP_FLAG))
            return
        }

        if (style == TestimonialBorderStyle.NONE) {
            if (customSideOrnament != null && customSideOrnament.width > 0 && customSideOrnament.height > 0) {
                drawCustomCornerOrnaments(c, rect, customSideOrnament, sideDesignSizePt)
            }
            return
        }

        if (style == TestimonialBorderStyle.ORNAMENTAL_CLASSIC && customSideOrnament == null) {
            val ornateBmp = loadBundledAsset(ctx, "testimonial/border_ornate.png")
            if (ornateBmp != null && ornateBmp.width > 0 && ornateBmp.height > 0) {
                // Align the straight outer frame lines of border_ornate.png (1800x1317: x=29..1766, y=39..1273)
                // directly with rect so top/bottom borders line up flush with the left office copy.
                val outerLeftFrac = 29f / 1800f
                val outerRightFrac = 1766f / 1800f
                val outerTopFrac = 39f / 1317f
                val outerBotFrac = 1273f / 1317f
                val fullW = rect.width() / (outerRightFrac - outerLeftFrac)
                val fullH = rect.height() / (outerBotFrac - outerTopFrac)
                val dstLeft = rect.left - outerLeftFrac * fullW
                val dstTop = rect.top - outerTopFrac * fullH
                val dstRect = RectF(dstLeft, dstTop, dstLeft + fullW, dstTop + fullH)
                c.drawBitmap(ornateBmp, null, dstRect, Paint(Paint.FILTER_BITMAP_FLAG))
                return
            }
        }

        val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = FRAME_DARK
            this.style = Paint.Style.STROKE
            strokeWidth = if (style == TestimonialBorderStyle.SIMPLE_CLEAN) 1.35f else 2.2f
        }
        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = FRAME_DARK
            this.style = Paint.Style.STROKE
            strokeWidth = 0.85f
        }

        c.drawRect(rect, outerPaint)
        val inset = if (style == TestimonialBorderStyle.SIMPLE_CLEAN) 3.5f else 5.2f
        val innerRect = RectF(rect.left + inset, rect.top + inset, rect.right - inset, rect.bottom - inset)

        if (style == TestimonialBorderStyle.SIMPLE_CLEAN) {
            val hairline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = FRAME_MUTED
                this.style = Paint.Style.STROKE
                strokeWidth = 0.45f
            }
            c.drawRect(innerRect, hairline)
            if (customSideOrnament != null && customSideOrnament.width > 0 && customSideOrnament.height > 0) {
                drawCustomCornerOrnaments(c, innerRect, customSideOrnament, sideDesignSizePt)
            }
            return
        }

        // For DOUBLE_CLASSIC & ORNAMENTAL_CLASSIC, draw clean double frame with notched corner pockets if ornamental
        if (style == TestimonialBorderStyle.DOUBLE_CLASSIC) {
            c.drawRect(innerRect, innerPaint)
            if (customSideOrnament != null && customSideOrnament.width > 0 && customSideOrnament.height > 0) {
                drawCustomCornerOrnaments(c, innerRect, customSideOrnament, sideDesignSizePt)
            }
            return
        }

        // ORNAMENTAL_CLASSIC: Draw inner frame with classic subtle concave corner notches + rich baroque corner flourishes
        val notch = 16f
        val notchedFrame = Path().apply {
            moveTo(innerRect.left + notch, innerRect.top)
            lineTo(innerRect.right - notch, innerRect.top)
            quadTo(innerRect.right - notch * 0.45f, innerRect.top + notch * 0.45f, innerRect.right, innerRect.top + notch)
            lineTo(innerRect.right, innerRect.bottom - notch)
            quadTo(innerRect.right - notch * 0.45f, innerRect.bottom - notch * 0.45f, innerRect.right - notch, innerRect.bottom)
            lineTo(innerRect.left + notch, innerRect.bottom)
            quadTo(innerRect.left + notch * 0.45f, innerRect.bottom - notch * 0.45f, innerRect.left, innerRect.bottom - notch)
            lineTo(innerRect.left, innerRect.top + notch)
            quadTo(innerRect.left + notch * 0.45f, innerRect.top + notch * 0.45f, innerRect.left + notch, innerRect.top)
            close()
        }
        c.drawPath(notchedFrame, innerPaint)

        if (customSideOrnament != null && customSideOrnament.width > 0 && customSideOrnament.height > 0) {
            drawCustomCornerOrnaments(c, innerRect, customSideOrnament, sideDesignSizePt)
            return
        }

        // Rich symmetrical baroque acanthus & scroll corner flourishes matching the reference PDF
        val boldStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = FRAME_DARK
            this.style = Paint.Style.STROKE
            strokeWidth = 1.6f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val midStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF334155.toInt()
            this.style = Paint.Style.STROKE
            strokeWidth = 0.95f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val fillDark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = FRAME_DARK
            this.style = Paint.Style.FILL
        }

        val corners = listOf(
            Triple(innerRect.left, innerRect.top, 1f to 1f),
            Triple(innerRect.right, innerRect.top, -1f to 1f),
            Triple(innerRect.left, innerRect.bottom, 1f to -1f),
            Triple(innerRect.right, innerRect.bottom, -1f to -1f)
        )
        corners.forEach { (ox, oy, dir) ->
            c.save()
            c.translate(ox, oy)
            c.scale(dir.first, dir.second)

            // Diagonal corner leaf/fleur-de-lis spear
            val cornerLeaf = Path().apply {
                moveTo(7f, 7f)
                cubicTo(14f, 6f, 24f, 14f, 29f, 29f)
                cubicTo(14f, 24f, 6f, 14f, 7f, 7f)
                close()
            }
            c.drawPath(cornerLeaf, fillDark)

            // Inner white highlight rib inside diagonal leaf
            val ribPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                this.style = Paint.Style.STROKE
                strokeWidth = 0.9f
                strokeCap = Paint.Cap.ROUND
            }
            c.drawLine(10f, 10f, 21f, 21f, ribPaint)

            // Primary sweeping S-scrolls along vertical & horizontal edges
            val primaryScrolls = Path().apply {
                // Vertical arm
                moveTo(4f, 78f)
                cubicTo(4f, 52f, 20f, 44f, 18f, 30f)
                cubicTo(16f, 20f, 6f, 22f, 8f, 32f)
                cubicTo(10f, 39f, 18f, 36f, 15f, 28f)
                // Horizontal arm (mirror)
                moveTo(78f, 4f)
                cubicTo(52f, 4f, 44f, 20f, 30f, 18f)
                cubicTo(20f, 16f, 22f, 6f, 32f, 8f)
                cubicTo(39f, 10f, 36f, 18f, 28f, 15f)
            }
            c.drawPath(primaryScrolls, boldStroke)

            // Secondary filigree tendrils & outer spiral curls
            val filigree = Path().apply {
                // Vertical outer tendril
                moveTo(3f, 88f)
                cubicTo(9f, 72f, 16f, 64f, 12f, 52f)
                cubicTo(10f, 45f, 22f, 44f, 24f, 52f)
                // Horizontal outer tendril
                moveTo(88f, 3f)
                cubicTo(72f, 9f, 64f, 16f, 52f, 12f)
                cubicTo(45f, 10f, 44f, 22f, 52f, 24f)
                // Inner corner embrace arc
                moveTo(22f, 34f)
                cubicTo(26f, 28f, 28f, 26f, 34f, 22f)
            }
            c.drawPath(filigree, midStroke)

            // Filled acanthus tear-buds
            val vBud = Path().apply {
                moveTo(8f, 58f)
                cubicTo(14f, 53f, 16f, 47f, 11f, 45f)
                cubicTo(7f, 48f, 6f, 54f, 8f, 58f)
                close()
            }
            c.drawPath(vBud, fillDark)

            val hBud = Path().apply {
                moveTo(58f, 8f)
                cubicTo(53f, 14f, 47f, 16f, 45f, 11f)
                cubicTo(48f, 7f, 54f, 6f, 58f, 8f)
                close()
            }
            c.drawPath(hBud, fillDark)

            c.drawCircle(24f, 52f, 1.5f, fillDark)
            c.drawCircle(52f, 24f, 1.5f, fillDark)
            c.drawCircle(11f, 70f, 1.2f, fillDark)
            c.drawCircle(70f, 11f, 1.2f, fillDark)

            c.restore()
        }
    }

    private fun drawCustomCornerOrnaments(
        c: Canvas,
        frameRect: RectF,
        ornamentBmp: Bitmap,
        sizePt: Float
    ) {
        val aspect = ornamentBmp.width.toFloat() / ornamentBmp.height.toFloat().coerceAtLeast(1f)
        val drawW = if (aspect >= 1f) sizePt else sizePt * aspect
        val drawH = if (aspect >= 1f) sizePt / aspect else sizePt
        val pad = 4f
        val dst = RectF(pad, pad, pad + drawW, pad + drawH)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)

        val corners = listOf(
            Triple(frameRect.left, frameRect.top, 1f to 1f),
            Triple(frameRect.right, frameRect.top, -1f to 1f),
            Triple(frameRect.left, frameRect.bottom, 1f to -1f),
            Triple(frameRect.right, frameRect.bottom, -1f to -1f)
        )
        corners.forEach { (ox, oy, dir) ->
            c.save()
            c.translate(ox, oy)
            c.scale(dir.first, dir.second)
            c.drawBitmap(ornamentBmp, null, dst, paint)
            c.restore()
        }
    }

    private fun drawBangladeshGovtSeal(
        ctx: Context?,
        c: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        bnFont: String
    ) {
        val outerGreen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF006A4E.toInt()
            style = Paint.Style.FILL
        }
        val whiteRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val innerRed = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF42A41.toInt()
            style = Paint.Style.FILL
        }
        val goldBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFD97706.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val mapGold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFACC15.toInt()
            style = Paint.Style.FILL
        }

        c.drawCircle(cx, cy, radius, outerGreen)
        c.drawCircle(cx, cy, radius * 0.92f, goldBorder)
        c.drawCircle(cx, cy, radius * 0.65f, whiteRing)
        c.drawCircle(cx, cy, radius * 0.58f, innerRed)

        val s = radius * 0.36f
        val mapPath = Path().apply {
            moveTo(cx - 0.35f * s, cy - 0.85f * s)
            lineTo(cx + 0.10f * s, cy - 0.72f * s)
            lineTo(cx + 0.55f * s, cy - 0.42f * s)
            lineTo(cx + 0.68f * s, cy - 0.10f * s)
            lineTo(cx + 0.36f * s, cy + 0.12f * s)
            lineTo(cx + 0.58f * s, cy + 0.55f * s)
            lineTo(cx + 0.40f * s, cy + 0.85f * s)
            lineTo(cx + 0.18f * s, cy + 0.35f * s)
            lineTo(cx - 0.25f * s, cy + 0.52f * s)
            lineTo(cx - 0.52f * s, cy + 0.20f * s)
            lineTo(cx - 0.45f * s, cy - 0.25f * s)
            lineTo(cx - 0.62f * s, cy - 0.55f * s)
            close()
        }
        c.drawPath(mapPath, mapGold)

        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFACC15.toInt()
            style = Paint.Style.FILL
        }
        listOf(-18f, 18f, 162f, 198f).forEach { deg ->
            val rad = deg * PI.toFloat() / 180f
            val sx = cx + radius * 0.79f * cos(rad)
            val sy = cy + radius * 0.79f * sin(rad)
            c.drawCircle(sx, sy, 1.4f, starPaint)
        }

        val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = (radius * 0.175f).coerceAtLeast(4.0f)
            textAlign = Paint.Align.CENTER
            typeface = PdfGen.resolveTypeface(ctx, bnFont, true)
        }
        val textR = radius * 0.76f
        val topArc = Path().apply {
            addArc(
                RectF(cx - textR, cy - textR, cx + textR, cy + textR),
                -165f,
                150f
            )
        }
        c.drawTextOnPath("গণপ্রজাতন্ত্রী বাংলাদেশ", topArc, 0f, 1.8f, arcPaint)

        val bottomR = radius * 0.84f
        val bottomArc = Path().apply {
            addArc(
                RectF(cx - bottomR, cy - bottomR, cx + bottomR, cy + bottomR),
                148f,
                -116f
            )
        }
        c.drawTextOnPath("সরকার", bottomArc, 0f, -1f, arcPaint)
    }

    private fun wrapText(text: String, dp: PdfGen.DualPaint, maxW: Float): List<String> {
        val out = mutableListOf<String>()
        text.split("\n").forEach { para ->
            var cur = ""
            para.trim().split(Regex("\\s+")).forEach { word ->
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
        return out
    }
}
