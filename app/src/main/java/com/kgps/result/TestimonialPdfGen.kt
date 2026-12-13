package com.kgps.result

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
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

    private const val INK_PRIMARY = 0xFF090D16.toInt()
    private const val INK_SECONDARY = 0xFF1E293B.toInt()
    private const val FRAME_DARK = 0xFF0F172A.toInt()
    private const val FRAME_MUTED = 0xFF334155.toInt()

    private fun styledDualPaint(
        ctx: Context?,
        size: Float,
        bold: Boolean,
        boldnessLevel: Float,
        bnFont: String,
        enFont: String,
        textColor: Int
    ): PdfGen.DualPaint {
        val dp = PdfGen.dualPaint(ctx, size, bold, bnFont, enFont, textColor)
        val level = boldnessLevel.coerceIn(0f, 1.0f)
        if (level > 0.01f) {
            val strokeW = (size * (if (bold) 0.015f else 0.028f) * level).coerceAtMost(0.65f)
            listOf(dp.bn, dp.en).forEach { p ->
                p.style = Paint.Style.FILL_AND_STROKE
                p.strokeWidth = strokeW
                p.strokeJoin = Paint.Join.ROUND
                p.strokeCap = Paint.Cap.ROUND
            }
        }
        return dp
    }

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
        scale: Float = 2.0f,
        darkPreview: Boolean = false
    ): Bitmap {
        val effScale = scale.coerceIn(1f, 5f)
        val pageW = page.config.pageSize.widthPt
        val pageH = page.config.pageSize.heightPt
        val bmp = Bitmap.createBitmap(
            (pageW * effScale).toInt().coerceAtLeast(1),
            (pageH * effScale).toInt().coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        val c = Canvas(bmp)
        c.drawColor(DocPreviewTheme.palette(darkPreview).paperBg)
        c.scale(effScale, effScale)
        drawPage(ctx, c, page, settings, students, signatureBitmap, customAssets, darkPreview = darkPreview)
        return bmp
    }

    fun renderPageRegionBitmap(
        ctx: Context,
        page: TestimonialPageSpec,
        settings: Settings,
        students: List<Student>,
        signatureBitmap: Bitmap?,
        customAssets: TestimonialCustomAssets = TestimonialCustomAssets(),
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

        val pageW = page.config.pageSize.widthPt.toFloat()
        val pageH = page.config.pageSize.heightPt.toFloat()
        val srcX = u0 * pageW
        val srcY = v0 * pageH
        val srcW = (u1 - u0) * pageW
        val srcH = (v1 - v0) * pageH

        val rawW = (srcW * scale).toInt().coerceAtLeast(1)
        val rawH = (srcH * scale).toInt().coerceAtLeast(1)
        val maxDim = 3072f
        val clampRatio = minOf(1f, maxDim / rawW.toFloat(), maxDim / rawH.toFloat())
        val effScale = (scale * clampRatio).coerceAtLeast(1f)

        val bmpW = (srcW * effScale).toInt().coerceAtLeast(1)
        val bmpH = (srcH * effScale).toInt().coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(DocPreviewTheme.palette(darkPreview).paperBg)
        c.scale(effScale, effScale)
        c.translate(-srcX, -srcY)
        drawPage(ctx, c, page, settings, students, signatureBitmap, customAssets, darkPreview = darkPreview)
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
                drawPage(ctx, pdfPage.canvas, page, settings, students, signatureBitmap, customAssets, darkPreview = false)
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
        customAssets: TestimonialCustomAssets = TestimonialCustomAssets(),
        darkPreview: Boolean = false
    ) {
        val cfg = page.config
        val pal = DocPreviewTheme.palette(darkPreview)
        val pageW = cfg.pageSize.widthPt.toFloat()
        val pageH = cfg.pageSize.heightPt.toFloat()
        val margin = cfg.safeMarginPt
        val leftMargin = cfg.effectiveLeftMarginPt
        val pageRect = RectF(
            leftMargin,
            margin,
            (pageW - margin).coerceAtLeast(leftMargin + 260f),
            (pageH - margin).coerceAtLeast(margin + 180f)
        )

        val bnFont = cfg.bnFontId.ifBlank { settings.pdfFont }
        val enFont = cfg.enFontId.ifBlank { settings.pdfEnglishFont }

        if (!cfg.layoutTemplate.isClassic) {
            drawCornerFormatPage(
                ctx = ctx,
                c = c,
                pageRect = pageRect,
                page = page,
                settings = settings,
                students = students,
                signatureBitmap = signatureBitmap,
                customAssets = customAssets,
                isColor = !cfg.layoutTemplate.isBw,
                bnFont = bnFont,
                enFont = enFont,
                darkPreview = darkPreview
            )
            return
        }

        val isBw = cfg.layoutTemplate.isBw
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
                color = if (darkPreview) pal.inkMuted else if (isBw) 0xFF555555.toInt() else FRAME_MUTED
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
                enFont = enFont,
                isBw = isBw,
                darkPreview = darkPreview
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
                enFont = enFont,
                isBw = isBw,
                darkPreview = darkPreview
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
                enFont = enFont,
                isBw = isBw,
                darkPreview = darkPreview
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
        enFont: String,
        isBw: Boolean = false,
        darkPreview: Boolean = false
    ) {
        val cfg = page.config
        val item = page.item
        val pal = DocPreviewTheme.palette(darkPreview)
        val lineArtFilter = DocPreviewTheme.resolveLineArtFilter(darkPreview, isBw)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (darkPreview) pal.borderStrong else if (isBw) 0xFF111111.toInt() else FRAME_DARK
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

        val stubInk = if (darkPreview) pal.inkPrimary else if (isBw) 0xFF000000.toInt() else INK_PRIMARY
        val stubSecondaryInk = if (darkPreview) pal.inkSecondary else if (isBw) 0xFF1A1A1A.toInt() else INK_SECONDARY
        val stubBold = cfg.boldCounterfoilText
        val stubValBold = cfg.boldCounterfoilText || cfg.boldFieldValues
        val boldness = cfg.safeTextBoldnessLevel

        val schoolName = TestimonialPlanner.resolvedSchoolName(cfg, settings)
        val schoolPaint = styledDualPaint(ctx, schoolPt, true, boldness, bnFont, enFont, stubInk)
        if (PdfGen.measureMixedText(schoolName, schoolPaint) <= innerW + 2f) {
            PdfGen.drawMixedText(c, schoolName, cx, y, schoolPaint, Paint.Align.CENTER)
            y += schoolPt * 1.24f
        } else {
            val singleLineTry = styledDualPaint(ctx, schoolPt, true, boldness, bnFont, enFont, stubInk)
            PdfGen.shrinkMixedToFit(singleLineTry, schoolName, innerW, minSize = min(7.0f, schoolPt * 0.78f))
            if (PdfGen.measureMixedText(schoolName, singleLineTry) <= innerW) {
                PdfGen.drawMixedText(c, schoolName, cx, y, singleLineTry, Paint.Align.CENTER)
                y += schoolPt * 1.24f
            } else {
                wrapText(schoolName, schoolPaint, innerW).take(2).forEach { line ->
                    val lp = styledDualPaint(ctx, schoolPt * 0.94f, true, boldness, bnFont, enFont, stubInk)
                    PdfGen.shrinkMixedToFit(lp, line, innerW, minSize = min(6.5f, schoolPt * 0.74f))
                    PdfGen.drawMixedText(c, line, cx, y, lp, Paint.Align.CENTER)
                    y += schoolPt * 1.18f
                }
            }
        }

        val address = TestimonialPlanner.resolvedSchoolAddress(cfg, settings, students)
        if (address.isNotBlank()) {
            val addrPaint = styledDualPaint(ctx, stubBodyPt, stubBold || cfg.boldGovtAndAddress, boldness, bnFont, enFont, stubSecondaryInk)
            wrapText(address, addrPaint, innerW).take(2).forEach { line ->
                val lp = styledDualPaint(ctx, stubBodyPt, stubBold || cfg.boldGovtAndAddress, boldness, bnFont, enFont, stubSecondaryInk)
                PdfGen.shrinkMixedToFit(lp, line, innerW, minSize = min(6.2f, stubBodyPt * 0.78f))
                PdfGen.drawMixedText(c, line, cx, y, lp, Paint.Align.CENTER)
                y += stubBodyPt * 1.24f
            }
        }

        val estd = cfg.establishedYear.trim()
        if (estd.isNotBlank()) {
            val estdText = "স্থাপিত: ${TestimonialPlanner.formatDigits(estd, cfg.numeralMode)}"
            val estdPaint = styledDualPaint(ctx, stubBodyPt, stubBold || cfg.boldGovtAndAddress, boldness, bnFont, enFont, stubSecondaryInk)
            PdfGen.shrinkMixedToFit(estdPaint, estdText, innerW, minSize = min(6.2f, stubBodyPt * 0.78f))
            PdfGen.drawMixedText(c, estdText, cx, y, estdPaint, Paint.Align.CENTER)
            y += stubBodyPt * 1.24f
        } else {
            y += 2f
        }

        // Authentic scroll banner in counterfoil (preserving exact PNG aspect ratio)
        val stubBannerTitle = TestimonialPlanner.resolvedBannerTitle(cfg)
        val isStubMultiLine = stubBannerTitle.contains("\n")
        val bannerW = if (isStubMultiLine) {
            ((innerW - 2f) * (0.90f + 0.10f * hScale)).coerceIn(96f, 152f)
        } else {
            ((innerW - 4f) * (0.85f + 0.15f * hScale)).coerceIn(88f, 142f)
        }
        val bannerH = if (isStubMultiLine) bannerW / 2.38f else bannerW / 2.737f
        drawScrollBanner(
            ctx = ctx,
            c = c,
            cx = cx,
            topY = y - 2f,
            w = bannerW,
            h = bannerH,
            title = stubBannerTitle,
            fontSize = bannerStubPt,
            bnFont = bnFont,
            enFont = enFont,
            colorFilter = lineArtFilter,
            textColor = stubInk,
            boldnessLevel = boldness,
            darkPreview = darkPreview
        )
        y += bannerH

        // Bottom two rounded signature boxes (fixed at bottom of stub)
        val boxH = (60f * hScale).coerceIn(44f, 60f)
        val boxGap = (9f * hScale).coerceIn(6f, 9f)
        val bottomPad = (12f * hScale).coerceIn(7f, 12f)
        val box2Bottom = rect.bottom - bottomPad
        val box2Top = box2Bottom - boxH
        val box1Bottom = box2Top - boxGap
        val box1Top = box1Bottom - boxH

        // Distribute the 3 info blocks lower below the scroll banner, balanced above the signature boxes
        val stubTextAreaTop = y
        val stubAvailableMid = (box1Top - stubTextAreaTop).coerceAtLeast(110f)
        val estTextLinesH = stubBodyPt * 1.38f * 10.5f
        val remainingMid = (stubAvailableMid - estTextLinesH).coerceAtLeast(14f)
        val topLeadGap = (remainingMid * 0.44f).coerceAtMost(68f).coerceAtLeast(min(18f, remainingMid))
        val groupGap1 = (remainingMid * 0.16f).coerceIn(5f, 20f)
        val groupGap2 = (remainingMid * 0.16f).coerceIn(5f, 20f)
        val lineExtra = (remainingMid * 0.022f).coerceIn(1.0f, 3.4f)

        y = stubTextAreaTop + topLeadGap

        val metaPaint = styledDualPaint(ctx, stubBodyPt, stubBold, boldness, bnFont, enFont, stubInk)
        val serialVal = if (item.serialText.isBlank()) "...................." else item.serialText
        val serialLine = "সিরিয়াল নম্বর: $serialVal"
        val serialP = styledDualPaint(ctx, stubBodyPt, stubBold, boldness, bnFont, enFont, stubInk)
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
            if (cfg.isCompletionMode) "অভিভাবকের নাম:" to item.guardianName else "জন্মতারিখ:" to item.dateOfBirth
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
                enFont = enFont,
                textColor = stubInk,
                labelBold = stubBold,
                valueBold = stubValBold,
                boldnessLevel = boldness
            )
            y += lineExtra
        }

        y += groupGap2
        val classLabel = if (cfg.isCompletionMode) {
            "প্রাক-প্রাথমিক (৫+)"
        } else {
            classShortBn(item.cls, settings).ifBlank { classNameBn(item.cls, settings) }
        }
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
                enFont = enFont,
                textColor = stubInk,
                labelBold = stubBold,
                valueBold = stubValBold,
                boldnessLevel = boldness
            )
            y += lineExtra
        }

        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (darkPreview) pal.borderMedium else FRAME_MUTED
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stubSecondaryInk
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
            pathEffect = DashPathEffect(floatArrayOf(1.8f, 1.8f), 0f)
        }

        if (box1Top >= y + 2f) {
            val r1 = RectF(innerLeft + 1f, box1Top, innerRight - 1f, box1Bottom)
            drawCounterfoilSignatureBox(
                ctx = ctx,
                c = c,
                rect = r1,
                cornerRadius = 9f,
                boxPaint = boxPaint,
                dotPaint = dotPaint,
                sigLabel = "ছাত্র/ছাত্রীর স্বাক্ষর:",
                fontSize = stubBodyPt,
                textColor = stubInk,
                bnFont = bnFont,
                enFont = enFont,
                bold = stubBold,
                boldnessLevel = boldness
            )
            val r2 = RectF(innerLeft + 1f, box2Top, innerRight - 1f, box2Bottom)
            drawCounterfoilSignatureBox(
                ctx = ctx,
                c = c,
                rect = r2,
                cornerRadius = 9f,
                boxPaint = boxPaint,
                dotPaint = dotPaint,
                sigLabel = "প্রদানকারী শিক্ষকের স্বাক্ষর:",
                fontSize = stubBodyPt,
                textColor = stubInk,
                bnFont = bnFont,
                enFont = enFont,
                bold = stubBold,
                boldnessLevel = boldness
            )
        } else if (box2Top >= y + 2f) {
            // Fallback: draw at least issuer signature box if tall stub content encroaches slightly
            val r2 = RectF(innerLeft + 1f, box2Top, innerRight - 1f, box2Bottom)
            drawCounterfoilSignatureBox(
                ctx = ctx,
                c = c,
                rect = r2,
                cornerRadius = 9f,
                boxPaint = boxPaint,
                dotPaint = dotPaint,
                sigLabel = "প্রদানকারী শিক্ষকের স্বাক্ষর:",
                fontSize = stubBodyPt,
                textColor = stubInk,
                bnFont = bnFont,
                enFont = enFont,
                bold = stubBold,
                boldnessLevel = boldness
            )
        }
    }

    private fun drawCounterfoilSignatureBox(
        ctx: Context?,
        c: Canvas,
        rect: RectF,
        cornerRadius: Float,
        boxPaint: Paint,
        dotPaint: Paint,
        sigLabel: String,
        fontSize: Float,
        textColor: Int,
        bnFont: String,
        enFont: String,
        bold: Boolean = false,
        boldnessLevel: Float = 0f
    ) {
        c.drawRoundRect(rect, cornerRadius, cornerRadius, boxPaint)
        val boxH = rect.height()
        val padH = 8.5f
        val row1Y = rect.top + boxH * 0.37f
        val row2Y = rect.top + boxH * 0.76f

        val sigPaint = styledDualPaint(ctx, fontSize, bold, boldnessLevel, bnFont, enFont, textColor)
        PdfGen.shrinkMixedToFit(sigPaint, sigLabel, rect.width() - 34f, minSize = min(6.0f, fontSize * 0.75f))
        PdfGen.drawMixedText(c, sigLabel, rect.left + padH, row1Y, sigPaint, Paint.Align.LEFT)
        val sigLineStart = rect.left + padH + PdfGen.measureMixedText(sigLabel, sigPaint) + 4f
        if (sigLineStart < rect.right - padH) {
            c.drawLine(sigLineStart, row1Y + 1.2f, rect.right - padH, row1Y + 1.2f, dotPaint)
        }

        val dateLabel = "তারিখ:"
        val datePaint = styledDualPaint(ctx, fontSize, bold, boldnessLevel, bnFont, enFont, textColor)
        PdfGen.shrinkMixedToFit(datePaint, dateLabel, rect.width() - 40f, minSize = min(6.0f, fontSize * 0.75f))
        PdfGen.drawMixedText(c, dateLabel, rect.left + padH, row2Y, datePaint, Paint.Align.LEFT)
        val dateLineStart = rect.left + padH + PdfGen.measureMixedText(dateLabel, datePaint) + 4f
        if (dateLineStart < rect.right - padH) {
            c.drawLine(dateLineStart, row2Y + 1.2f, rect.right - padH, row2Y + 1.2f, dotPaint)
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
        enFont: String,
        textColor: Int = INK_PRIMARY,
        labelBold: Boolean = false,
        valueBold: Boolean = false,
        boldnessLevel: Float = 0f
    ): Float {
        val cleanVal = value.trim()
        val labelPrefix = "$label "
        val labelPaint = styledDualPaint(ctx, fontSize, labelBold, boldnessLevel, bnFont, enFont, textColor)
        if (cleanVal.isEmpty() || !valueBold || valueBold == labelBold) {
            val text = if (cleanVal.isBlank()) "$label ................" else "$label $cleanVal"
            val p = styledDualPaint(ctx, fontSize, labelBold, boldnessLevel, bnFont, enFont, textColor)
            val lines = wrapText(text, p, maxW).take(2)
            var curY = y
            val step = fontSize * 1.38f
            lines.forEach { line ->
                val lp = styledDualPaint(ctx, fontSize, labelBold, boldnessLevel, bnFont, enFont, textColor)
                PdfGen.shrinkMixedToFit(lp, line, maxW, minSize = min(6.2f, fontSize * 0.78f))
                PdfGen.drawMixedText(c, line, x, curY, lp, Paint.Align.LEFT)
                curY += step
            }
            return curY
        } else {
            val valPaint = styledDualPaint(ctx, fontSize, true, boldnessLevel, bnFont, enFont, textColor)
            val labelW = PdfGen.measureMixedText(labelPrefix, labelPaint)
            val step = fontSize * 1.38f
            if (labelW + PdfGen.measureMixedText(cleanVal, valPaint) <= maxW) {
                PdfGen.drawMixedText(c, labelPrefix, x, y, labelPaint, Paint.Align.LEFT)
                PdfGen.drawMixedText(c, cleanVal, x + labelW, y, valPaint, Paint.Align.LEFT)
                return y + step
            } else {
                val remW = (maxW - labelW).coerceAtLeast(maxW * 0.45f)
                val wrapped = wrapText(cleanVal, valPaint, remW).take(2)
                PdfGen.drawMixedText(c, labelPrefix, x, y, labelPaint, Paint.Align.LEFT)
                var curY = y
                wrapped.forEachIndexed { idx, line ->
                    val lp = styledDualPaint(ctx, fontSize, true, boldnessLevel, bnFont, enFont, textColor)
                    val targetW = if (idx == 0) remW else maxW
                    val drawX = if (idx == 0) x + labelW else x + 6f
                    PdfGen.shrinkMixedToFit(lp, line, targetW, minSize = min(6.2f, fontSize * 0.78f))
                    PdfGen.drawMixedText(c, line, drawX, curY, lp, Paint.Align.LEFT)
                    curY += step
                }
                return curY
            }
        }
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
        enFont: String,
        isBw: Boolean = false,
        darkPreview: Boolean = false
    ) {
        val cfg = page.config
        val item = page.item
        val pal = DocPreviewTheme.palette(darkPreview)
        val lineArtFilter = DocPreviewTheme.resolveLineArtFilter(darkPreview, isBw)
        val colorAssetFilter = DocPreviewTheme.resolveColorAssetFilter(darkPreview, isBw)
        val borderFilter = if (customAssets.sideOrnament != null && !isBw) colorAssetFilter else lineArtFilter
        val mainInkPrimary = if (darkPreview) pal.inkPrimary else if (isBw) 0xFF000000.toInt() else INK_PRIMARY
        val mainInkSecondary = if (darkPreview) pal.inkSecondary else if (isBw) 0xFF1F1F1F.toInt() else INK_SECONDARY
        val boldness = cfg.safeTextBoldnessLevel

        drawCertificateBorder(
            ctx = ctx,
            c = c,
            rect = rect,
            style = cfg.borderStyle,
            customSideOrnament = customAssets.sideOrnament,
            sideDesignMode = cfg.sideDesignMode,
            sideDesignSizePt = cfg.safeSideDesignSizePt,
            colorFilter = borderFilter,
            isBw = isBw,
            darkPreview = darkPreview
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
                ?: PdfGen.resolveLogoBitmap(ctx, if (isBw) "bw" else "color")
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
                val wmPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                    alpha = wmAlphaInt
                    if (colorAssetFilter != null) colorFilter = colorAssetFilter
                }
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
                drawBitmapCenteredFit(c, leftBmp, leftSealCx, logoCy, logoSize, logoSize, colorFilter = colorAssetFilter)
            } else {
                drawBangladeshGovtSeal(ctx, c, leftSealCx, logoCy, logoSize / 2f, bnFont, isBw = isBw, darkPreview = darkPreview)
            }
        }
        if (cfg.showDpeLogo) {
            val rightBmp = customAssets.rightLogo
                ?: loadBundledAsset(ctx, "testimonial/dpe_logo_official.png")
                ?: PdfGen.resolveLogoBitmap(ctx, if (isBw) "bw" else "color")
                ?: PdfGen.resolveLogoBitmap(ctx, settings.dpeLogo)
            if (rightBmp != null && rightBmp.width > 0 && rightBmp.height > 0) {
                drawBitmapCenteredFit(c, rightBmp, rightLogoCx, logoCy, logoSize, logoSize, colorFilter = colorAssetFilter)
            }
        }

        val leftReserve = if (cfg.showGovtSeal) logoSize + 20f + pull else 0f
        val rightReserve = if (cfg.showDpeLogo) logoSize + 20f + pull else 0f
        val centerMaxW = (contentW - leftReserve - rightReserve).coerceAtLeast(160f)
        var y = headerTop + 11f

        val govtPt = cfg.safeGovtHeaderFontPt
        var lastGovtBottomY = headerTop
        if (cfg.showGovtHeader) {
            val govtLines = listOf(cfg.govtLine1, cfg.govtLine2, cfg.govtLine3)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            govtLines.forEach { line ->
                val gp = styledDualPaint(ctx, govtPt, cfg.boldGovtAndAddress, boldness, bnFont, enFont, mainInkPrimary)
                PdfGen.shrinkMixedToFit(gp, line, centerMaxW, minSize = 6.5f)
                PdfGen.drawMixedText(c, line, cx, y, gp, Paint.Align.CENTER)
                lastGovtBottomY = y + gp.bn.fontMetrics.descent
                y += govtPt * 1.24f
            }
            y += 4.0f
        } else {
            y += 8f
        }

        val schoolPt = cfg.safeSchoolFontPt
        val schoolName = TestimonialPlanner.resolvedSchoolName(cfg, settings)
        val schoolPaint = styledDualPaint(ctx, schoolPt, true, boldness, bnFont, enFont, mainInkPrimary)
        val schoolMaxW = if (logoCy + logoSize / 2f < y - 4f) {
            (contentW - 24f).coerceAtLeast(centerMaxW)
        } else {
            (centerMaxW + 18f).coerceAtMost(contentW - 16f)
        }
        PdfGen.shrinkMixedToFit(schoolPaint, schoolName, schoolMaxW, step = 0.4f, minSize = 9.0f)
        val schoolY = max(y + 3f, lastGovtBottomY + 4.5f - schoolPaint.bn.fontMetrics.ascent)
        PdfGen.drawMixedText(c, schoolName, cx, schoolY, schoolPaint, Paint.Align.CENTER)
        y = schoolY + (schoolPt * 1.08f).coerceAtLeast(14f)

        val addrPt = cfg.safeAddressFontPt
        val schoolAddress = TestimonialPlanner.resolvedSchoolAddress(cfg, settings, students)
        if (schoolAddress.isNotBlank()) {
            val addrPaint = styledDualPaint(ctx, addrPt, cfg.boldGovtAndAddress, boldness, bnFont, enFont, mainInkPrimary)
            PdfGen.shrinkMixedToFit(addrPaint, schoolAddress, centerMaxW, minSize = 6.5f)
            PdfGen.drawMixedText(c, schoolAddress, cx, y, addrPaint, Paint.Align.CENTER)
            y += addrPt * 1.24f
        }

        val estd = cfg.establishedYear.trim()
        if (estd.isNotBlank()) {
            val estdText = "স্থাপিত: ${TestimonialPlanner.formatDigits(estd, cfg.numeralMode)}"
            val estdPaint = styledDualPaint(ctx, addrPt, cfg.boldGovtAndAddress, boldness, bnFont, enFont, mainInkPrimary)
            PdfGen.shrinkMixedToFit(estdPaint, estdText, centerMaxW, minSize = 6.5f)
            PdfGen.drawMixedText(c, estdText, cx, y, estdPaint, Paint.Align.CENTER)
            y += addrPt * 1.18f
        }

        // Centered Scroll Ribbon Banner using authentic bundled scroll asset
        val bannerTitle = TestimonialPlanner.resolvedBannerTitle(cfg)
        val isMultiLineBanner = bannerTitle.contains("\n")
        val bannerW = if (isMultiLineBanner) {
            (contentW * 0.45f).coerceIn(220f, 326f)
        } else {
            (contentW * 0.37f).coerceIn(184f, 256f)
        }
        val bannerH = if (isMultiLineBanner) bannerW / 2.38f else bannerW / 2.737f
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
            title = bannerTitle,
            fontSize = bannerTitlePt,
            bnFont = bnFont,
            enFont = enFont,
            colorFilter = lineArtFilter,
            textColor = mainInkPrimary,
            boldnessLevel = boldness,
            darkPreview = darkPreview
        )
        y = bannerTopY + bannerH + 6f

        // Serial Number (left) & Date (right)
        if (cfg.showTopMetaRow) {
            val serialPt = cfg.safeSerialFontPt
            val serialLabelPaint = styledDualPaint(ctx, serialPt, cfg.boldBodyText, boldness, bnFont, enFont, mainInkPrimary)
            val serialValPaint = styledDualPaint(ctx, serialPt, cfg.boldBodyText || cfg.boldFieldValues, boldness, bnFont, enFont, mainInkPrimary)
            val serialPrefix = "সিরিয়াল নম্বর: "
            PdfGen.drawMixedText(c, serialPrefix, contentLeft, y, serialLabelPaint, Paint.Align.LEFT)
            val prefixW = PdfGen.measureMixedText(serialPrefix, serialLabelPaint)
            if (item.serialText.isBlank()) {
                val dotP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = mainInkSecondary
                    style = Paint.Style.STROKE
                    strokeWidth = 0.75f
                    pathEffect = DashPathEffect(floatArrayOf(2.0f, 1.8f), 0f)
                }
                c.drawLine(contentLeft + prefixW + 2f, y + 2f, contentLeft + prefixW + 88f, y + 2f, dotP)
            } else {
                PdfGen.drawMixedText(c, item.serialText, contentLeft + prefixW, y, serialValPaint, Paint.Align.LEFT)
            }

            val datePt = cfg.safeDateFontPt
            val dateLabelPaint = styledDualPaint(ctx, datePt, cfg.boldBodyText, boldness, bnFont, enFont, mainInkPrimary)
            val dateValPaint = styledDualPaint(ctx, datePt, cfg.boldBodyText || cfg.boldFieldValues, boldness, bnFont, enFont, mainInkPrimary)
            val dateText = TestimonialPlanner.resolvedIssueDate(cfg)
            val datePrefix = "তারিখ: "
            val dateValueW = PdfGen.measureMixedText(dateText, dateValPaint)
            PdfGen.drawMixedText(c, dateText, contentRight, y, dateValPaint, Paint.Align.RIGHT)
            PdfGen.drawMixedText(c, datePrefix, contentRight - dateValueW, y, dateLabelPaint, Paint.Align.RIGHT)
        }

        val bodyTopGap = if (cfg.pageSize == TestimonialPageSize.US_LEGAL) {
            cfg.safeBodyTopGapPt
        } else {
            cfg.safeBodyTopGapPt * 0.88f
        }
        y += bodyTopGap

        // Pre-compute bottom signature geometry & body font sizes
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
        val hubPrefs = ctx?.let { SignatureHubStore.loadHubPrefs(it) }
        val rightFooterLines = TestimonialPlanner.resolveHeadTeacherFooterLines(
            cfg = cfg,
            schoolName = schoolName,
            signPlace = signPlace,
            fallbackHeadTeacherName = hubPrefs?.headTeacherName.orEmpty(),
            fallbackHeadTeacherTitle = hubPrefs?.headTeacherTitle?.takeIf { it != "প্রধান শিক্ষক" }.orEmpty()
        )
        val leftFooterLines = TestimonialPlanner.resolveClassTeacherFooterLines(
            cfg = cfg,
            settings = settings,
            itemCls = item.cls,
            fallbackClassTeacherTitle = ctx?.let { SignatureHubStore.resolveClassTeacherTitle(it, item.cls) }
                ?.takeIf { it != "শ্রেণি শিক্ষক" }.orEmpty()
        )

        val maxSigW = min(240f, contentW * 0.45f)
        val sigLineStep = sigTextPt * 1.32f
        val maxFooterLineCount = max(rightFooterLines.size, leftFooterLines.size).coerceAtLeast(1)
        val lastSigBaseline = frameBottomClearY - 10f
        val sigTextStartY = lastSigBaseline - (maxFooterLineCount - 1) * sigLineStep

        val topSigPaint = styledDualPaint(ctx, sigTextPt, cfg.boldSignatureText, boldness, bnFont, enFont, mainInkPrimary)
        PdfGen.shrinkMixedToFit(topSigPaint, rightFooterLines.first(), maxSigW, minSize = 6.5f)
        val sigTextTopY = sigTextStartY + topSigPaint.bn.fontMetrics.ascent

        val rightMeasureMaxW = rightFooterLines.maxOf { line ->
            val mp = styledDualPaint(ctx, sigTextPt, cfg.boldSignatureText, boldness, bnFont, enFont, mainInkPrimary)
            PdfGen.shrinkMixedToFit(mp, line, maxSigW, minSize = 6.5f)
            PdfGen.measureMixedText(line, mp)
        }
        val rightLineW = (rightMeasureMaxW + 28f).coerceIn(136f, maxSigW)
        val leftMeasureMaxW = leftFooterLines.maxOfOrNull { line ->
            val mp = styledDualPaint(ctx, sigTextPt, cfg.boldSignatureText, boldness, bnFont, enFont, mainInkPrimary)
            PdfGen.shrinkMixedToFit(mp, line, maxSigW, minSize = 6.5f)
            PdfGen.measureMixedText(line, mp)
        } ?: 120f
        val leftLineW = (leftMeasureMaxW + 28f).coerceIn(136f, maxSigW)

        val sigInset = cfg.safeSignatureHorizontalInsetPt
        val leftCenterX = (contentLeft + sigInset + leftLineW / 2f).coerceAtMost(contentLeft + contentW * 0.45f)
        val sigCenterX = (contentRight - sigInset - rightLineW / 2f).coerceAtLeast(contentLeft + contentW * 0.55f)

        val sigAreaBottom = if (cfg.showSignatureLine) {
            val sigLineY = sigTextTopY - cfg.safeSignatureLabelToLineGapPt
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mainInkPrimary
                style = Paint.Style.STROKE
                strokeWidth = 0.85f
            }
            c.drawLine(sigCenterX - rightLineW / 2f, sigLineY, sigCenterX + rightLineW / 2f, sigLineY, linePaint)
            if (cfg.showClassTeacherSignature) {
                c.drawLine(leftCenterX - leftLineW / 2f, sigLineY, leftCenterX + leftLineW / 2f, sigLineY, linePaint)
            }
            sigLineY - cfg.safeSignatureLineToImageGapPt
        } else {
            sigTextTopY - cfg.safeSignatureLineToImageGapPt
        }

        val hasSigImg = cfg.showSignatureImage && signatureBitmap != null && !signatureBitmap.isRecycled &&
            signatureBitmap.width > 0 && signatureBitmap.height > 0
        var sigDrawW = 0f
        var sigDrawH = 0f
        if (hasSigImg && signatureBitmap != null) {
            val maxW = 92f * cfg.safeSignatureScale
            val maxH = 34f * cfg.safeSignatureScale
            val scaleRatio = min(maxW / signatureBitmap.width, maxH / signatureBitmap.height)
            sigDrawW = (signatureBitmap.width * scaleRatio).coerceAtLeast(14f)
            sigDrawH = (signatureBitmap.height * scaleRatio).coerceAtLeast(8f)
        }
        val classTeacherSigBmp = if (cfg.showClassTeacherSignature && cfg.showSignatureImage) {
            ctx?.let { SignatureHubStore.loadClassTeacherSignatureBitmap(it, item.cls) }
        } else {
            null
        }
        val hasCtSigImg = classTeacherSigBmp != null && !classTeacherSigBmp.isRecycled &&
            classTeacherSigBmp.width > 0 && classTeacherSigBmp.height > 0
        var ctSigDrawW = 0f
        var ctSigDrawH = 0f
        if (hasCtSigImg && classTeacherSigBmp != null) {
            val maxW = 92f * cfg.safeSignatureScale
            val maxH = 34f * cfg.safeSignatureScale
            val scaleRatio = min(maxW / classTeacherSigBmp.width, maxH / classTeacherSigBmp.height)
            ctSigDrawW = (classTeacherSigBmp.width * scaleRatio).coerceAtLeast(14f)
            ctSigDrawH = (classTeacherSigBmp.height * scaleRatio).coerceAtLeast(8f)
        }
        val sigBlockTop = sigAreaBottom - max(sigDrawH, ctSigDrawH)
        val bodyBottomLimit = (sigBlockTop - 20f).coerceAtMost(frameBottomClearY - 96f)

        // Certificate Body with Exact Reference Inline Dashed Underlines & Stretch Justification
        val firstLineIndent = if (cfg.isCompletionMode) 0f else 46f
        val tokens = TestimonialPlanner.parseBodyTokens(item, cfg, settings)
        val afterBodyY = drawInlineTokenParagraph(
            ctx = ctx,
            c = c,
            tokens = tokens,
            left = contentLeft + 2f,
            right = contentRight - 2f,
            startY = y,
            maxBottomY = bodyBottomLimit.coerceAtLeast(y + 40f),
            firstLineIndent = firstLineIndent,
            baseFontSize = bodyFontPt,
            lineHeight = bodyLineH,
            bnFont = bnFont,
            enFont = enFont,
            bodyBold = cfg.boldBodyText,
            fieldBold = cfg.boldFieldValues || cfg.boldBodyText,
            boldnessLevel = boldness,
            textColor = mainInkPrimary,
            dashColor = mainInkSecondary
        )

        val closingLine = TestimonialPlanner.resolvedClosingLine(cfg)
        if (closingLine.isNotBlank() && afterBodyY + 8f < sigBlockTop - 4f) {
            val closePaint = styledDualPaint(ctx, bodyFontPt, cfg.boldBodyText, boldness, bnFont, enFont, mainInkPrimary)
            val closeLines = wrapText(closingLine, closePaint, contentW - 48f)
            var closeY = afterBodyY + 10f
            val closeStep = (bodyFontPt * 1.55f).coerceAtLeast(14f)
            closeLines.forEachIndexed { idx, line ->
                val xOff = if (idx == 0 && !cfg.isCompletionMode) contentLeft + 46f else contentLeft + 2f
                PdfGen.drawMixedText(c, line, xOff, closeY, closePaint, Paint.Align.LEFT)
                closeY += closeStep
            }
        }

        val roleLineIdx = if (cfg.showSignatureDateLine) 1 else 0
        if (cfg.showClassTeacherSignature) {
            if (hasCtSigImg && classTeacherSigBmp != null) {
                val dst = RectF(
                    leftCenterX - ctSigDrawW / 2f,
                    sigAreaBottom - ctSigDrawH,
                    leftCenterX + ctSigDrawW / 2f,
                    sigAreaBottom
                )
                val sigPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                    if (lineArtFilter != null) colorFilter = lineArtFilter
                }
                c.drawBitmap(classTeacherSigBmp, null, dst, sigPaint)
            }
            leftFooterLines.forEachIndexed { idx, line ->
                val p = styledDualPaint(
                    ctx = ctx,
                    size = sigTextPt,
                    bold = cfg.boldSignatureText && idx == roleLineIdx,
                    boldnessLevel = boldness,
                    bnFont = bnFont,
                    enFont = enFont,
                    textColor = mainInkPrimary
                )
                PdfGen.shrinkMixedToFit(p, line, maxSigW, minSize = 6.5f)
                PdfGen.drawMixedText(c, line, leftCenterX, sigTextStartY + idx * sigLineStep, p, Paint.Align.CENTER)
            }
        }

        if (hasSigImg && signatureBitmap != null) {
            val dst = RectF(
                sigCenterX - sigDrawW / 2f,
                sigAreaBottom - sigDrawH,
                sigCenterX + sigDrawW / 2f,
                sigAreaBottom
            )
            val sigPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                if (lineArtFilter != null) colorFilter = lineArtFilter
            }
            c.drawBitmap(signatureBitmap, null, dst, sigPaint)
        }

        rightFooterLines.forEachIndexed { idx, line ->
            val p = styledDualPaint(
                ctx = ctx,
                size = sigTextPt,
                bold = cfg.boldSignatureText && idx == roleLineIdx,
                boldnessLevel = boldness,
                bnFont = bnFont,
                enFont = enFont,
                textColor = mainInkPrimary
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
        boxH: Float,
        colorFilter: ColorFilter? = null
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
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            if (colorFilter != null) this.colorFilter = colorFilter
        }
        c.drawBitmap(bmp, null, dst, paint)
    }

    private data class CornerPalette(
        val stubBg: Int,
        val stubDivider: Int,
        val stubSchoolText: Int,
        val stubBadgeBg: Int,
        val stubBadgeBorder: Int,
        val stubBadgeText: Int,
        val stubSigBoxBorder: Int,
        val primaryAccent: Int,
        val secondaryAccent: Int,
        val cornerArcColor: Int,
        val cornersFilled: Boolean,
        val diamondsFilled: Boolean,
        val cardBg: Int,
        val cardOuterBorder: Int?,
        val cardBottomBorder: Int,
        val cardCornerRadius: Float,
        val labelMuted: Int,
        val inkDark: Int,
        val introInk: Int,
        val closingInk: Int,
        val sigLineColor: Int,
        val sealDashColor: Int
    )

    private fun cornerPaletteFor(isColor: Boolean, darkPreview: Boolean = false): CornerPalette {
        val pal = DocPreviewTheme.palette(darkPreview)
        return when {
            darkPreview && isColor -> CornerPalette(
                stubBg = pal.paperBg,
                stubDivider = pal.borderMedium,
                stubSchoolText = 0xFFEFA3AD.toInt(),
                stubBadgeBg = 0xFF7A1F2B.toInt(),
                stubBadgeBorder = 0xFFD9B25F.toInt(),
                stubBadgeText = 0xFFFBF5EA.toInt(),
                stubSigBoxBorder = pal.borderMedium,
                primaryAccent = 0xFFE58A96.toInt(),
                secondaryAccent = 0xFFD9B25F.toInt(),
                cornerArcColor = 0xFFD9B25F.toInt(),
                cornersFilled = true,
                diamondsFilled = true,
                cardBg = 0xFF1E2631.toInt(),
                cardOuterBorder = pal.borderHairline,
                cardBottomBorder = 0xFFD9B25F.toInt(),
                cardCornerRadius = 0f,
                labelMuted = pal.inkMuted,
                inkDark = pal.inkPrimary,
                introInk = pal.inkSecondary,
                closingInk = pal.inkSecondary,
                sigLineColor = pal.inkPrimary,
                sealDashColor = pal.borderMedium
            )
            darkPreview && !isColor -> CornerPalette(
                stubBg = pal.paperBg,
                stubDivider = pal.borderMedium,
                stubSchoolText = pal.inkPrimary,
                stubBadgeBg = pal.subHeaderFill,
                stubBadgeBorder = pal.borderStrong,
                stubBadgeText = pal.inkPrimary,
                stubSigBoxBorder = pal.borderMedium,
                primaryAccent = pal.inkPrimary,
                secondaryAccent = pal.borderStrong,
                cornerArcColor = pal.borderMedium,
                cornersFilled = false,
                diamondsFilled = false,
                cardBg = pal.subHeaderFill,
                cardOuterBorder = pal.borderMedium,
                cardBottomBorder = pal.borderStrong,
                cardCornerRadius = 4.5f,
                labelMuted = pal.inkSecondary,
                inkDark = pal.inkPrimary,
                introInk = pal.inkPrimary,
                closingInk = pal.inkPrimary,
                sigLineColor = pal.inkPrimary,
                sealDashColor = pal.borderMedium
            )
            isColor -> CornerPalette(
                stubBg = 0xFFFBF5EA.toInt(),
                stubDivider = 0xFF7D5F64.toInt(),
                stubSchoolText = 0xFF6B1520.toInt(),
                stubBadgeBg = 0xFF7A1F2B.toInt(),
                stubBadgeBorder = 0xFF7A1F2B.toInt(),
                stubBadgeText = 0xFFFBF5EA.toInt(),
                stubSigBoxBorder = 0xFFBFA392.toInt(),
                primaryAccent = 0xFF7A1F2B.toInt(),
                secondaryAccent = 0xFFB8913A.toInt(),
                cornerArcColor = 0xFFB8913A.toInt(),
                cornersFilled = true,
                diamondsFilled = true,
                cardBg = 0xFFFBF5EA.toInt(),
                cardOuterBorder = null,
                cardBottomBorder = 0xFFB8913A.toInt(),
                cardCornerRadius = 0f,
                labelMuted = 0xFF332225.toInt(),
                inkDark = 0xFF14080A.toInt(),
                introInk = 0xFF1A0D10.toInt(),
                closingInk = 0xFF1A0D10.toInt(),
                sigLineColor = 0xFF14080A.toInt(),
                sealDashColor = 0xFF8C6E73.toInt()
            )
            else -> CornerPalette(
                stubBg = Color.WHITE,
                stubDivider = 0xFF555555.toInt(),
                stubSchoolText = 0xFF0A0A0A.toInt(),
                stubBadgeBg = Color.WHITE,
                stubBadgeBorder = 0xFF111111.toInt(),
                stubBadgeText = 0xFF0A0A0A.toInt(),
                stubSigBoxBorder = 0xFF7A7A7A.toInt(),
                primaryAccent = 0xFF111111.toInt(),
                secondaryAccent = 0xFF666666.toInt(),
                cornerArcColor = 0xFF333333.toInt(),
                cornersFilled = false,
                diamondsFilled = false,
                cardBg = Color.WHITE,
                cardOuterBorder = 0xFF9E9E9E.toInt(),
                cardBottomBorder = 0xFF222222.toInt(),
                cardCornerRadius = 4.5f,
                labelMuted = 0xFF1F1F1F.toInt(),
                inkDark = 0xFF000000.toInt(),
                introInk = 0xFF0A0A0A.toInt(),
                closingInk = 0xFF0A0A0A.toInt(),
                sigLineColor = 0xFF000000.toInt(),
                sealDashColor = 0xFF666666.toInt()
            )
        }
    }

    private fun drawCornerFormatPage(
        ctx: Context?,
        c: Canvas,
        pageRect: RectF,
        page: TestimonialPageSpec,
        settings: Settings,
        students: List<Student>,
        signatureBitmap: Bitmap?,
        customAssets: TestimonialCustomAssets,
        isColor: Boolean,
        bnFont: String,
        enFont: String,
        darkPreview: Boolean = false
    ) {
        val cfg = page.config
        val palette = cornerPaletteFor(isColor, darkPreview)

        if (cfg.showCounterfoil) {
            val maxStubW = if (cfg.pageSize == TestimonialPageSize.US_LEGAL) 224f else 204f
            val counterfoilW = min(maxStubW, pageRect.width() * 0.265f)
            val gapBeforeCut = if (cfg.pageSize == TestimonialPageSize.US_LEGAL) 7.5f else 6.5f
            val gapAfterCut = gapBeforeCut
            val counterfoilRect = RectF(
                pageRect.left,
                pageRect.top,
                pageRect.left + counterfoilW,
                pageRect.bottom
            )
            drawCornerCounterfoil(
                ctx = ctx,
                c = c,
                rect = counterfoilRect,
                page = page,
                settings = settings,
                students = students,
                palette = palette,
                bnFont = bnFont,
                enFont = enFont
            )
            val cutX = counterfoilRect.right + gapBeforeCut
            val cutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.stubDivider
                style = Paint.Style.STROKE
                strokeWidth = 1.0f
                pathEffect = DashPathEffect(floatArrayOf(4.0f, 3.0f), 0f)
            }
            c.drawLine(cutX, pageRect.top - 3f, cutX, pageRect.bottom + 3f, cutPaint)

            val mainRect = RectF(
                counterfoilRect.right + gapBeforeCut + gapAfterCut,
                pageRect.top,
                pageRect.right,
                pageRect.bottom
            )
            drawCornerMainCertificate(
                ctx = ctx,
                c = c,
                rect = mainRect,
                page = page,
                settings = settings,
                students = students,
                signatureBitmap = signatureBitmap,
                customAssets = customAssets,
                palette = palette,
                isColor = isColor,
                bnFont = bnFont,
                enFont = enFont,
                darkPreview = darkPreview
            )
        } else {
            drawCornerMainCertificate(
                ctx = ctx,
                c = c,
                rect = pageRect,
                page = page,
                settings = settings,
                students = students,
                signatureBitmap = signatureBitmap,
                customAssets = customAssets,
                palette = palette,
                isColor = isColor,
                bnFont = bnFont,
                enFont = enFont,
                darkPreview = darkPreview
            )
        }
    }

    private fun drawCornerCounterfoil(
        ctx: Context?,
        c: Canvas,
        rect: RectF,
        page: TestimonialPageSpec,
        settings: Settings,
        students: List<Student>,
        palette: CornerPalette,
        bnFont: String,
        enFont: String
    ) {
        val cfg = page.config
        val item = page.item

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.stubBg
            style = Paint.Style.FILL
        }
        c.drawRect(rect, bgPaint)

        // Matching outer border, inner hairline & scaled 4 corner ornaments (like main certificate)
        val outerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryAccent
            style = Paint.Style.STROKE
            strokeWidth = 1.9f
        }
        c.drawRect(rect, outerBorderPaint)

        val innerInset = 4.8f
        val innerFrame = RectF(
            rect.left + innerInset,
            rect.top + innerInset,
            rect.right - innerInset,
            rect.bottom - innerInset
        )
        val innerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.secondaryAccent
            style = Paint.Style.STROKE
            strokeWidth = 0.85f
        }
        c.drawRect(innerFrame, innerBorderPaint)

        drawCornerQuarterCircles(c, rect, palette, r = 15.5f, off = 2.0f)

        val hScale = (rect.height() / 594f).coerceIn(0.62f, 1.0f)
        val padX = 14f
        val innerLeft = rect.left + padX
        val innerRight = rect.right - padX
        val innerW = (innerRight - innerLeft).coerceAtLeast(80f)
        val cx = rect.centerX()
        var y = rect.top + (26f * hScale).coerceAtLeast(16f)

        val schoolPt = cfg.safeCounterfoilSchoolFontPt * (0.88f + 0.12f * hScale)
        val badgePt = (cfg.safeCounterfoilBannerFontPt * 1.05f * (0.90f + 0.10f * hScale)).coerceIn(8f, 16f)
        val bodyPt = cfg.safeCounterfoilBodyFontPt * (0.88f + 0.12f * hScale)
        val boldness = cfg.safeTextBoldnessLevel
        val stubBold = cfg.boldCounterfoilText
        val stubValBold = cfg.boldCounterfoilText || cfg.boldFieldValues

        val schoolName = TestimonialPlanner.resolvedSchoolName(cfg, settings)
        val schoolPaint = styledDualPaint(ctx, schoolPt, true, boldness, bnFont, enFont, palette.stubSchoolText)
        wrapText(schoolName, schoolPaint, innerW).take(2).forEach { line ->
            val lp = styledDualPaint(ctx, schoolPt, true, boldness, bnFont, enFont, palette.stubSchoolText)
            PdfGen.shrinkMixedToFit(lp, line, innerW, minSize = min(6.8f, schoolPt * 0.78f))
            PdfGen.drawMixedText(c, line, cx, y, lp, Paint.Align.CENTER)
            y += schoolPt * 1.28f
        }

        val stubAddrPt = (bodyPt * 0.90f).coerceIn(6.4f, 10.5f)
        val schoolAddress = TestimonialPlanner.resolvedSchoolAddress(cfg, settings, students)
        if (schoolAddress.isNotBlank()) {
            val addrPaint = styledDualPaint(ctx, stubAddrPt, stubBold || cfg.boldGovtAndAddress, boldness, bnFont, enFont, palette.labelMuted)
            wrapText(schoolAddress, addrPaint, innerW).take(2).forEach { line ->
                val lp = styledDualPaint(ctx, stubAddrPt, stubBold || cfg.boldGovtAndAddress, boldness, bnFont, enFont, palette.labelMuted)
                PdfGen.shrinkMixedToFit(lp, line, innerW, minSize = min(6.0f, stubAddrPt * 0.80f))
                PdfGen.drawMixedText(c, line, cx, y, lp, Paint.Align.CENTER)
                y += stubAddrPt * 1.24f
            }
        }
        val estd = cfg.establishedYear.trim()
        if (estd.isNotBlank()) {
            val estdText = "স্থাপিত: ${TestimonialPlanner.formatDigits(estd, cfg.numeralMode)}"
            val ep = styledDualPaint(ctx, stubAddrPt, stubBold || cfg.boldGovtAndAddress, boldness, bnFont, enFont, palette.labelMuted)
            PdfGen.shrinkMixedToFit(ep, estdText, innerW, minSize = min(6.0f, stubAddrPt * 0.80f))
            PdfGen.drawMixedText(c, estdText, cx, y, ep, Paint.Align.CENTER)
            y += stubAddrPt * 1.20f
        }

        // "অফিস কপি" pill badge
        val badgeText = "অফিস কপি"
        val badgePaint = styledDualPaint(ctx, badgePt, true, boldness, bnFont, enFont, palette.stubBadgeText)
        PdfGen.shrinkMixedToFit(badgePaint, badgeText, innerW - 24f, minSize = 7.5f)
        val badgeTextW = PdfGen.measureMixedText(badgeText, badgePaint)
        val pillW = (badgeTextW + 34f).coerceAtMost(innerW - 4f)
        val pillH = (badgePt * 1.85f).coerceIn(20f, 30f)
        val pillTop = y + 3.5f
        val pillRect = RectF(cx - pillW / 2f, pillTop, cx + pillW / 2f, pillTop + pillH)
        val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.stubBadgeBg
            style = Paint.Style.FILL
        }
        c.drawRoundRect(pillRect, 4.5f, 4.5f, pillBgPaint)
        if (palette.stubBadgeBg != palette.stubBadgeBorder) {
            val pillBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.stubBadgeBorder
                style = Paint.Style.STROKE
                strokeWidth = 1.15f
            }
            c.drawRoundRect(pillRect, 4.5f, 4.5f, pillBorderPaint)
        }
        val badgeBaseline = pillRect.centerY() - (badgePaint.bn.ascent() + badgePaint.bn.descent()) / 2f
        PdfGen.drawMixedText(c, badgeText, cx, badgeBaseline, badgePaint, Paint.Align.CENTER)

        // Bottom signature boxes (taller to fit 2 dotted lines cleanly, inset to clear corner ornaments)
        val boxH = (58f * hScale).coerceIn(42f, 58f)
        val boxGap = (9f * hScale).coerceIn(5f, 10f)
        val bottomPad = (18f * hScale).coerceIn(13f, 20f)
        val box2Bottom = rect.bottom - bottomPad
        val box2Top = box2Bottom - boxH
        val box1Bottom = box2Top - boxGap
        val box1Top = box1Bottom - boxH

        val lineStep = (bodyPt * 1.70f).coerceAtLeast(12.0f)
        val blockGap = (7.5f * hScale).coerceAtLeast(4f)
        // Push info block noticeably lower below the "অফিস কপি" pill, balanced above the signature boxes
        val estInfoHeight = lineStep * 8.6f + blockGap * 2f
        val remainingMid = (box1Top - pillRect.bottom - estInfoHeight).coerceAtLeast(10f)
        val topLeadOffset = (remainingMid * 0.56f).coerceAtMost(96f).coerceAtLeast(min(28f, remainingMid))
        y = pillRect.bottom + topLeadOffset

        val classLabel = if (cfg.isCompletionMode) {
            "প্রাক-প্রাথমিক (৫+)"
        } else {
            classShortBn(item.cls, settings).ifBlank { classNameBn(item.cls, settings) }
        }
        val rollLabel = if (item.isBlank) "...." else TestimonialPlanner.formatRoll(item.roll, cfg)
        val yearLabel = if (item.isBlank) "...." else item.sessionYear

        y = drawCornerStubKeyValue(
            ctx, c, innerLeft, y, innerW,
            "সিরিয়াল নম্বর:", if (item.serialText.isBlank()) "................" else item.serialText,
            bodyPt, lineStep, palette, bnFont, enFont,
            labelBold = stubBold, valueBold = stubValBold, boldnessLevel = boldness
        )
        y = drawCornerStubKeyValue(
            ctx, c, innerLeft, y, innerW,
            "তারিখ:", TestimonialPlanner.resolvedIssueDate(cfg),
            bodyPt, lineStep, palette, bnFont, enFont,
            labelBold = stubBold, valueBold = stubValBold, boldnessLevel = boldness
        )
        y += blockGap

        y = drawCornerStubKeyValue(
            ctx, c, innerLeft, y, innerW,
            "নাম:", item.studentName,
            bodyPt, lineStep, palette, bnFont, enFont,
            labelBold = stubBold, valueBold = stubValBold, boldnessLevel = boldness
        )
        if (cfg.isCompletionMode) {
            y = drawCornerStubKeyValue(
                ctx, c, innerLeft, y, innerW,
                "মাতার নাম:", item.motherName,
                bodyPt, lineStep, palette, bnFont, enFont,
                labelBold = stubBold, valueBold = stubValBold, boldnessLevel = boldness
            )
            y = drawCornerStubKeyValue(
                ctx, c, innerLeft, y, innerW,
                "পিতার নাম:", item.fatherName,
                bodyPt, lineStep, palette, bnFont, enFont,
                labelBold = stubBold, valueBold = stubValBold, boldnessLevel = boldness
            )
            y = drawCornerStubKeyValue(
                ctx, c, innerLeft, y, innerW,
                "অভিভাবকের নাম:", item.guardianName,
                bodyPt, lineStep, palette, bnFont, enFont,
                labelBold = stubBold, valueBold = stubValBold, boldnessLevel = boldness
            )
        } else {
            y = drawCornerStubKeyValue(
                ctx, c, innerLeft, y, innerW,
                "পিতার নাম:", item.fatherName,
                bodyPt, lineStep, palette, bnFont, enFont,
                labelBold = stubBold, valueBold = stubValBold, boldnessLevel = boldness
            )
            y = drawCornerStubKeyValue(
                ctx, c, innerLeft, y, innerW,
                "মাতার নাম:", item.motherName,
                bodyPt, lineStep, palette, bnFont, enFont,
                labelBold = stubBold, valueBold = stubValBold, boldnessLevel = boldness
            )
            y = drawCornerStubKeyValue(
                ctx, c, innerLeft, y, innerW,
                "জন্মতারিখ:", item.dateOfBirth,
                bodyPt, lineStep, palette, bnFont, enFont,
                labelBold = stubBold, valueBold = stubValBold, boldnessLevel = boldness
            )
        }
        y += blockGap

        // Class + Roll combined line ("শ্রেণি: ৫ম · রোল: ০১")
        run {
            val labelP = styledDualPaint(ctx, bodyPt, stubBold, boldness, bnFont, enFont, palette.labelMuted)
            val valP = styledDualPaint(ctx, bodyPt, stubValBold, boldness, bnFont, enFont, palette.inkDark)
            val clsPrefix = "শ্রেণি: "
            val midPrefix = " · রোল: "
            val fullSample = "$clsPrefix$classLabel$midPrefix$rollLabel"
            val testP = styledDualPaint(ctx, bodyPt, stubValBold, boldness, bnFont, enFont, palette.inkDark)
            PdfGen.shrinkMixedToFit(testP, fullSample, innerW, minSize = 6.2f)
            val scaleFactor = testP.bn.textSize / bodyPt.coerceAtLeast(1f)
            labelP.bn.textSize = bodyPt * scaleFactor
            labelP.en.textSize = bodyPt * scaleFactor
            valP.bn.textSize = bodyPt * scaleFactor
            valP.en.textSize = bodyPt * scaleFactor

            var cxCursor = innerLeft
            PdfGen.drawMixedText(c, clsPrefix, cxCursor, y, labelP, Paint.Align.LEFT)
            cxCursor += PdfGen.measureMixedText(clsPrefix, labelP)
            PdfGen.drawMixedText(c, classLabel, cxCursor, y, valP, Paint.Align.LEFT)
            cxCursor += PdfGen.measureMixedText(classLabel, valP)
            PdfGen.drawMixedText(c, midPrefix, cxCursor, y, labelP, Paint.Align.LEFT)
            cxCursor += PdfGen.measureMixedText(midPrefix, labelP)
            PdfGen.drawMixedText(c, rollLabel, cxCursor, y, valP, Paint.Align.LEFT)
            y += lineStep
        }

        y = drawCornerStubKeyValue(
            ctx, c, innerLeft, y, innerW,
            "শিক্ষাবর্ষ:", yearLabel,
            bodyPt, lineStep, palette, bnFont, enFont,
            labelBold = stubBold, valueBold = stubValBold, boldnessLevel = boldness
        )

        val sigBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.stubSigBoxBorder
            style = Paint.Style.STROKE
            strokeWidth = 1.05f
        }
        val sigDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.labelMuted
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
            pathEffect = DashPathEffect(floatArrayOf(1.8f, 1.8f), 0f)
        }
        val sigBoxTextPt = (bodyPt * 0.92f).coerceIn(6.5f, 11.2f)
        if (box1Top >= y + 2f) {
            val r1 = RectF(innerLeft, box1Top, innerRight, box1Bottom)
            drawCounterfoilSignatureBox(
                ctx = ctx,
                c = c,
                rect = r1,
                cornerRadius = 10f,
                boxPaint = sigBoxPaint,
                dotPaint = sigDotPaint,
                sigLabel = "ছাত্র/ছাত্রীর স্বাক্ষর:",
                fontSize = sigBoxTextPt,
                textColor = palette.inkDark,
                bnFont = bnFont,
                enFont = enFont,
                bold = stubBold,
                boldnessLevel = boldness
            )
        }
        if (box2Top >= y + 2f) {
            val r2 = RectF(innerLeft, box2Top, innerRight, box2Bottom)
            drawCounterfoilSignatureBox(
                ctx = ctx,
                c = c,
                rect = r2,
                cornerRadius = 10f,
                boxPaint = sigBoxPaint,
                dotPaint = sigDotPaint,
                sigLabel = "প্রদানকারী শিক্ষকের স্বাক্ষর:",
                fontSize = sigBoxTextPt,
                textColor = palette.inkDark,
                bnFont = bnFont,
                enFont = enFont,
                bold = stubBold,
                boldnessLevel = boldness
            )
        }
    }

    private fun drawCornerStubKeyValue(
        ctx: Context?,
        c: Canvas,
        x: Float,
        y: Float,
        maxW: Float,
        label: String,
        value: String,
        fontSize: Float,
        lineStep: Float,
        palette: CornerPalette,
        bnFont: String,
        enFont: String,
        labelBold: Boolean = false,
        valueBold: Boolean = false,
        boldnessLevel: Float = 0f
    ): Float {
        val cleanVal = value.trim().ifBlank { "................" }
        val valColor = if (value.isBlank()) palette.labelMuted else palette.inkDark
        val labelPrefix = "$label "
        val labelPaint = styledDualPaint(ctx, fontSize, labelBold, boldnessLevel, bnFont, enFont, palette.labelMuted)
        val valPaint = styledDualPaint(ctx, fontSize, valueBold, boldnessLevel, bnFont, enFont, valColor)
        val labelW = PdfGen.measureMixedText(labelPrefix, labelPaint)
        val combinedW = labelW + PdfGen.measureMixedText(cleanVal, valPaint)
        return if (combinedW <= maxW) {
            PdfGen.drawMixedText(c, labelPrefix, x, y, labelPaint, Paint.Align.LEFT)
            PdfGen.drawMixedText(c, cleanVal, x + labelW, y, valPaint, Paint.Align.LEFT)
            y + lineStep
        } else {
            val remW = (maxW - labelW).coerceAtLeast(maxW * 0.45f)
            val wrapped = wrapText(cleanVal, valPaint, remW).take(2)
            PdfGen.drawMixedText(c, labelPrefix, x, y, labelPaint, Paint.Align.LEFT)
            var curY = y
            wrapped.forEachIndexed { idx, line ->
                val lp = styledDualPaint(ctx, fontSize, valueBold, boldnessLevel, bnFont, enFont, valColor)
                val targetW = if (idx == 0) remW else maxW
                val drawX = if (idx == 0) x + labelW else x + 6f
                PdfGen.shrinkMixedToFit(lp, line, targetW, minSize = 6.0f)
                PdfGen.drawMixedText(c, line, drawX, curY, lp, Paint.Align.LEFT)
                curY += lineStep * 0.92f
            }
            curY + lineStep * 0.08f
        }
    }

    private fun drawCornerMainCertificate(
        ctx: Context?,
        c: Canvas,
        rect: RectF,
        page: TestimonialPageSpec,
        settings: Settings,
        students: List<Student>,
        signatureBitmap: Bitmap?,
        customAssets: TestimonialCustomAssets,
        palette: CornerPalette,
        isColor: Boolean,
        bnFont: String,
        enFont: String,
        darkPreview: Boolean = false
    ) {
        val cfg = page.config
        val item = page.item
        val colorAssetFilter = DocPreviewTheme.resolveColorAssetFilter(darkPreview, isBw = !isColor)
        val sigFilter = DocPreviewTheme.resolveLineArtFilter(darkPreview, isBw = !isColor)

        // Outer border + inner hairline + 4 quarter-circle corner arcs
        val outerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryAccent
            style = Paint.Style.STROKE
            strokeWidth = 1.9f
        }
        c.drawRect(rect, outerBorderPaint)

        val innerInset = 5.25f
        val innerFrame = RectF(
            rect.left + innerInset,
            rect.top + innerInset,
            rect.right - innerInset,
            rect.bottom - innerInset
        )
        val innerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.secondaryAccent
            style = Paint.Style.STROKE
            strokeWidth = 0.85f
        }
        c.drawRect(innerFrame, innerBorderPaint)

        drawCornerQuarterCircles(c, rect, palette)

        // Optional centered Watermark (respecting showWatermark & user watermark sliders)
        val cx = rect.centerX()
        if (cfg.showWatermark) {
            val wmBmp = customAssets.watermarkLogo
                ?: (if (cfg.watermarkUseRightLogo) customAssets.rightLogo else null)
                ?: loadBundledAsset(ctx, "testimonial/dpe_logo_official.png")
                ?: PdfGen.resolveLogoBitmap(ctx, if (isColor) "color" else "bw")
                ?: PdfGen.resolveLogoBitmap(ctx, settings.dpeLogo)
            if (wmBmp != null && wmBmp.width > 0 && wmBmp.height > 0) {
                val baseWmSize = min(rect.width() * 0.44f, rect.height() * 0.52f) * cfg.safeWatermarkScale
                val wmAspect = wmBmp.width.toFloat() / wmBmp.height.toFloat()
                val naturalW = if (wmAspect >= 1f) baseWmSize else baseWmSize * wmAspect
                val naturalH = if (wmAspect >= 1f) baseWmSize / wmAspect else baseWmSize
                val wmW = naturalW * cfg.safeWatermarkStretchX
                val wmH = naturalH * cfg.safeWatermarkStretchY
                val wmCy = rect.top + rect.height() * 0.56f + cfg.safeWatermarkOffsetYPt
                val wmRect = RectF(cx - wmW / 2f, wmCy - wmH / 2f, cx + wmW / 2f, wmCy + wmH / 2f)
                val wmAlphaInt = (cfg.safeWatermarkAlpha * 0.75f * 255f).toInt().coerceIn(6, 70)
                val wmPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                    alpha = wmAlphaInt
                    if (colorAssetFilter != null) colorFilter = colorAssetFilter
                }
                c.drawBitmap(wmBmp, null, wmRect, wmPaint)
            }
        }

        val hScale = (rect.height() / 594f).coerceIn(0.65f, 1.0f)
        val sidePad = (rect.width() * 0.056f).coerceIn(22f, 44f)
        val topPad = (rect.height() * 0.043f).coerceIn(14f, 26f)
        val bottomPad = (rect.height() * 0.036f).coerceIn(14f, 24f)

        val contentLeft = rect.left + sidePad
        val contentRight = rect.right - sidePad
        val contentW = (contentRight - contentLeft).coerceAtLeast(220f)
        val contentTop = rect.top + topPad
        val contentBottom = rect.bottom - bottomPad

        // Header Row: Left Seal + Center Titles + Right DPE Logo
        val logoSize = (cfg.safeLogoSizePt * 0.94f).coerceIn(34f, 64f) * (0.85f + 0.15f * hScale)
        val minCenterGap = if (cfg.pageSize == TestimonialPageSize.US_LEGAL) 260f else 220f
        val maxPull = ((contentW - logoSize * 2f - minCenterGap) / 2f).coerceAtLeast(0f)
        val pull = (cfg.safeLogoCenterPullPt * 0.45f).coerceAtMost(maxPull)
        val leftSealCx = contentLeft + logoSize / 2f + pull
        val rightLogoCx = contentRight - logoSize / 2f - pull
        val logoCy = contentTop + logoSize / 2f + cfg.safeLogoOffsetYPt

        if (cfg.showGovtSeal) {
            val leftBmp = customAssets.leftLogo ?: loadBundledAsset(ctx, "testimonial/govt_seal.png")
            if (leftBmp != null && leftBmp.width > 0 && leftBmp.height > 0) {
                drawBitmapCenteredFit(c, leftBmp, leftSealCx, logoCy, logoSize, logoSize, colorFilter = colorAssetFilter)
            } else {
                drawBangladeshGovtSeal(ctx, c, leftSealCx, logoCy, logoSize / 2f, bnFont, isBw = !isColor, darkPreview = darkPreview)
            }
        }
        if (cfg.showDpeLogo) {
            val rightBmp = customAssets.rightLogo
                ?: loadBundledAsset(ctx, "testimonial/dpe_logo_official.png")
                ?: PdfGen.resolveLogoBitmap(ctx, if (isColor) "color" else "bw")
                ?: PdfGen.resolveLogoBitmap(ctx, settings.dpeLogo)
            if (rightBmp != null && rightBmp.width > 0 && rightBmp.height > 0) {
                drawBitmapCenteredFit(c, rightBmp, rightLogoCx, logoCy, logoSize, logoSize, colorFilter = colorAssetFilter)
            }
        }

        val leftReserve = if (cfg.showGovtSeal) logoSize + 10f + pull else 0f
        val rightReserve = if (cfg.showDpeLogo) logoSize + 10f + pull else 0f
        val centerMaxW = (contentW - leftReserve - rightReserve).coerceAtLeast(160f)

        val boldness = cfg.safeTextBoldnessLevel
        var y = contentTop + 11f * hScale
        val govtPt = (cfg.safeGovtHeaderFontPt * 0.85f * (0.88f + 0.12f * hScale)).coerceIn(7.0f, 15f)
        var headerTextBottomY = contentTop + 4f * hScale
        if (cfg.showGovtHeader) {
            val govtJoined = listOf(cfg.govtLine1, cfg.govtLine2)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .joinToString(" · ")
            if (govtJoined.isNotEmpty()) {
                val gp = styledDualPaint(ctx, govtPt, cfg.boldGovtAndAddress, boldness, bnFont, enFont, palette.labelMuted)
                PdfGen.shrinkMixedToFit(gp, govtJoined, centerMaxW, minSize = 6.5f)
                PdfGen.drawMixedText(c, govtJoined, cx, y, gp, Paint.Align.CENTER)
                headerTextBottomY = y + gp.bn.fontMetrics.descent
            }
        }

        val schoolPt = cfg.safeSchoolFontPt * (0.86f + 0.14f * hScale)
        val schoolName = TestimonialPlanner.resolvedSchoolName(cfg, settings)
        val schoolPaint = styledDualPaint(ctx, schoolPt, true, boldness, bnFont, enFont, palette.primaryAccent)
        PdfGen.shrinkMixedToFit(schoolPaint, schoolName, centerMaxW, step = 0.4f, minSize = 9.0f)
        val schoolY = headerTextBottomY + 6.5f * hScale - schoolPaint.bn.fontMetrics.ascent
        PdfGen.drawMixedText(c, schoolName, cx, schoolY, schoolPaint, Paint.Align.CENTER)
        y = schoolY + schoolPaint.bn.fontMetrics.descent + 4.5f * hScale

        val addrPt = (cfg.safeAddressFontPt * 0.85f * (0.88f + 0.12f * hScale)).coerceIn(7.0f, 15f)
        val schoolAddress = TestimonialPlanner.resolvedSchoolAddress(cfg, settings, students)
        val estd = cfg.establishedYear.trim()
        val addrWithEstd = buildString {
            if (schoolAddress.isNotBlank()) append(schoolAddress)
            if (estd.isNotBlank()) {
                if (isNotEmpty()) append(" · ")
                append("স্থাপিত: ${TestimonialPlanner.formatDigits(estd, cfg.numeralMode)}")
            }
        }
        if (addrWithEstd.isNotBlank()) {
            val ap = styledDualPaint(ctx, addrPt, cfg.boldGovtAndAddress, boldness, bnFont, enFont, palette.labelMuted)
            PdfGen.shrinkMixedToFit(ap, addrWithEstd, centerMaxW, minSize = 6.5f)
            val addrY = y - ap.bn.fontMetrics.ascent
            PdfGen.drawMixedText(c, addrWithEstd, cx, addrY, ap, Paint.Align.CENTER)
            y = addrY + ap.bn.fontMetrics.descent + 4f
        }

        val headerBottomY = max(y, logoCy + logoSize / 2f + 2f)

        // Title Divider Row: line — ◇ — Title — ◇ — line (supports multi-line titles)
        val titlePt = (cfg.safeBannerFontPt * 1.26f * (0.86f + 0.14f * hScale)).coerceIn(15f, 32f)
        val titleText = TestimonialPlanner.resolvedBannerTitle(cfg)
        val rawTitleLines = titleText.split("\n").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf(titleText.trim()) }
        val maxTitleZoneW = contentW * 0.64f
        val titleLines = if (rawTitleLines.size > 1) {
            rawTitleLines
        } else {
            val singleTest = styledDualPaint(ctx, titlePt, true, boldness, bnFont, enFont, palette.primaryAccent)
            if (PdfGen.measureMixedText(rawTitleLines.first(), singleTest) > maxTitleZoneW && rawTitleLines.first().contains(" ")) {
                wrapText(rawTitleLines.first(), singleTest, maxTitleZoneW).take(2)
            } else {
                rawTitleLines
            }
        }
        val titleStartSize = if (titleLines.size > 1) (titlePt * 0.84f).coerceAtLeast(13f) else titlePt
        val fittedTitleSize = titleLines.minOf { line ->
            val tp = styledDualPaint(ctx, titleStartSize, true, boldness, bnFont, enFont, palette.primaryAccent)
            PdfGen.shrinkMixedToFit(tp, line, maxTitleZoneW, minSize = 11f)
            tp.bn.textSize
        }
        val titlePaint = styledDualPaint(ctx, fittedTitleSize, true, boldness, bnFont, enFont, palette.primaryAccent)
        val maxLineW = titleLines.maxOf { PdfGen.measureMixedText(it, titlePaint) }
        val titleLineStep = fittedTitleSize * 1.24f
        val firstTitleBaseline = headerBottomY + (13f * hScale) + fittedTitleSize * 0.78f
        val lastTitleBaseline = firstTitleBaseline + (titleLines.size - 1) * titleLineStep
        val titleBlockTopY = firstTitleBaseline + titlePaint.bn.ascent()
        val titleBlockBotY = lastTitleBaseline + titlePaint.bn.descent()
        val titleCenterY = (titleBlockTopY + titleBlockBotY) / 2f

        val dividerLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.secondaryAccent
            style = Paint.Style.STROKE
            strokeWidth = 1.15f
        }
        val diamondHalf = 4.6f
        val diamondOffset = maxLineW / 2f + 13f
        val leftDiamondX = cx - diamondOffset
        val rightDiamondX = cx + diamondOffset

        if (leftDiamondX - 9f > contentLeft) {
            c.drawLine(contentLeft, titleCenterY, leftDiamondX - 9f, titleCenterY, dividerLinePaint)
        }
        if (rightDiamondX + 9f < contentRight) {
            c.drawLine(rightDiamondX + 9f, titleCenterY, contentRight, titleCenterY, dividerLinePaint)
        }
        drawCornerDiamond(c, leftDiamondX, titleCenterY, diamondHalf, palette)
        drawCornerDiamond(c, rightDiamondX, titleCenterY, diamondHalf, palette)
        titleLines.forEachIndexed { idx, line ->
            PdfGen.drawMixedText(c, line, cx, firstTitleBaseline + idx * titleLineStep, titlePaint, Paint.Align.CENTER)
        }

        y = lastTitleBaseline + (if (cfg.showTopMetaRow) 20f else 10f) * hScale

        // Meta Row: Serial (left) & Date (right)
        if (cfg.showTopMetaRow) {
            val serialPt = (cfg.safeSerialFontPt * 0.88f * (0.88f + 0.12f * hScale)).coerceIn(7f, 16f)
            val serialText = if (item.serialText.isBlank()) "................" else item.serialText
            val serialPaint = styledDualPaint(ctx, serialPt, cfg.boldBodyText, boldness, bnFont, enFont, palette.labelMuted)
            PdfGen.drawMixedText(c, "সিরিয়াল নম্বর: $serialText", contentLeft, y, serialPaint, Paint.Align.LEFT)

            val datePt = (cfg.safeDateFontPt * 0.88f * (0.88f + 0.12f * hScale)).coerceIn(7f, 16f)
            val datePaint = styledDualPaint(ctx, datePt, cfg.boldBodyText, boldness, bnFont, enFont, palette.labelMuted)
            PdfGen.drawMixedText(c, "তারিখ: ${TestimonialPlanner.resolvedIssueDate(cfg)}", contentRight, y, datePaint, Paint.Align.RIGHT)
        }

        // Pre-compute Footer Height so middle body fits cleanly without collision (no seal circle)
        val sigTextPt = (cfg.safeSignatureTextFontPt * 0.90f * (0.88f + 0.12f * hScale)).coerceIn(6.8f, 15.5f)
        val signPlace = TestimonialPlanner.resolvedSignPlace(cfg, settings, students)
        val hubPrefs = ctx?.let { SignatureHubStore.loadHubPrefs(it) }
        val rightFooterLines = TestimonialPlanner.resolveHeadTeacherFooterLines(
            cfg = cfg,
            schoolName = schoolName,
            signPlace = signPlace,
            fallbackHeadTeacherName = hubPrefs?.headTeacherName.orEmpty(),
            fallbackHeadTeacherTitle = hubPrefs?.headTeacherTitle?.takeIf { it != "প্রধান শিক্ষক" }.orEmpty()
        )
        val leftFooterLines = TestimonialPlanner.resolveClassTeacherFooterLines(
            cfg = cfg,
            settings = settings,
            itemCls = item.cls,
            fallbackClassTeacherTitle = ctx?.let { SignatureHubStore.resolveClassTeacherTitle(it, item.cls) }
                ?.takeIf { it != "শ্রেণি শিক্ষক" }.orEmpty()
        )

        val maxSigW = min(230f, contentW * 0.45f)
        val sigLineStep = sigTextPt * 1.30f
        val maxFooterLineCount = max(rightFooterLines.size, leftFooterLines.size).coerceAtLeast(1)
        val lastSigBaseline = contentBottom - 4f
        val sigTextStartY = lastSigBaseline - (maxFooterLineCount - 1) * sigLineStep

        val topSigPaint = styledDualPaint(ctx, sigTextPt, cfg.boldSignatureText, boldness, bnFont, enFont, palette.inkDark)
        PdfGen.shrinkMixedToFit(topSigPaint, rightFooterLines.first(), maxSigW, minSize = 6.5f)
        val sigTextTopY = sigTextStartY + topSigPaint.bn.fontMetrics.ascent

        val rightMeasureMaxW = rightFooterLines.maxOf { line ->
            val mp = styledDualPaint(ctx, sigTextPt, cfg.boldSignatureText, boldness, bnFont, enFont, palette.inkDark)
            PdfGen.shrinkMixedToFit(mp, line, maxSigW, minSize = 6.5f)
            PdfGen.measureMixedText(line, mp)
        }
        val rightLineW = (rightMeasureMaxW + 28f).coerceIn(136f, maxSigW)
        val leftMeasureMaxW = leftFooterLines.maxOfOrNull { line ->
            val mp = styledDualPaint(ctx, sigTextPt, cfg.boldSignatureText, boldness, bnFont, enFont, palette.inkDark)
            PdfGen.shrinkMixedToFit(mp, line, maxSigW, minSize = 6.5f)
            PdfGen.measureMixedText(line, mp)
        } ?: 120f
        val leftLineW = (leftMeasureMaxW + 28f).coerceIn(136f, maxSigW)

        val cornerSigInset = (cfg.safeSignatureHorizontalInsetPt * 0.55f).coerceIn(6f, 82f)
        val leftCenterX = (contentLeft + cornerSigInset + leftLineW / 2f).coerceAtMost(contentLeft + contentW * 0.45f)
        val sigCenterX = (contentRight - cornerSigInset - rightLineW / 2f).coerceAtLeast(contentLeft + contentW * 0.55f)

        val sigAreaBottom = if (cfg.showSignatureLine) {
            val sigLineY = sigTextTopY - cfg.safeSignatureLabelToLineGapPt
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.sigLineColor
                style = Paint.Style.STROKE
                strokeWidth = 1.05f
            }
            c.drawLine(sigCenterX - rightLineW / 2f, sigLineY, sigCenterX + rightLineW / 2f, sigLineY, linePaint)
            if (cfg.showClassTeacherSignature) {
                c.drawLine(leftCenterX - leftLineW / 2f, sigLineY, leftCenterX + leftLineW / 2f, sigLineY, linePaint)
            }
            sigLineY - cfg.safeSignatureLineToImageGapPt
        } else {
            sigTextTopY - cfg.safeSignatureLineToImageGapPt
        }

        val hasSigImg = cfg.showSignatureImage && signatureBitmap != null && !signatureBitmap.isRecycled &&
            signatureBitmap.width > 0 && signatureBitmap.height > 0
        var sigDrawW = 0f
        var sigDrawH = 0f
        if (hasSigImg && signatureBitmap != null) {
            val maxW = 86f * cfg.safeSignatureScale
            val maxH = 30f * cfg.safeSignatureScale
            val scaleRatio = min(maxW / signatureBitmap.width, maxH / signatureBitmap.height)
            sigDrawW = (signatureBitmap.width * scaleRatio).coerceAtLeast(14f)
            sigDrawH = (signatureBitmap.height * scaleRatio).coerceAtLeast(8f)
        }
        val classTeacherSigBmp = if (cfg.showClassTeacherSignature && cfg.showSignatureImage) {
            ctx?.let { SignatureHubStore.loadClassTeacherSignatureBitmap(it, item.cls) }
        } else {
            null
        }
        val hasCtSigImg = classTeacherSigBmp != null && !classTeacherSigBmp.isRecycled &&
            classTeacherSigBmp.width > 0 && classTeacherSigBmp.height > 0
        var ctSigDrawW = 0f
        var ctSigDrawH = 0f
        if (hasCtSigImg && classTeacherSigBmp != null) {
            val maxW = 86f * cfg.safeSignatureScale
            val maxH = 30f * cfg.safeSignatureScale
            val scaleRatio = min(maxW / classTeacherSigBmp.width, maxH / classTeacherSigBmp.height)
            ctSigDrawW = (classTeacherSigBmp.width * scaleRatio).coerceAtLeast(14f)
            ctSigDrawH = (classTeacherSigBmp.height * scaleRatio).coerceAtLeast(8f)
        }
        val sigBlockTop = sigAreaBottom - max(sigDrawH, ctSigDrawH)
        val footerTopLimit = sigBlockTop - 10f

        // Compute middle content sizes based on selected CornerAcademicDisplayStyle
        val baseBodyPt = (cfg.safeBodyFontPt * 1.00f * (0.86f + 0.14f * hScale)).coerceIn(7.8f, 16.0f)
        val heroNamePt = (cfg.safeBodyFontPt * 2.08f * (0.85f + 0.15f * hScale)).coerceIn(14.5f, 29f)
        val cardLabelPt = (baseBodyPt * 0.74f).coerceIn(6.6f, 11.8f)
        val cardValuePt = baseBodyPt
        val academicStyle = cfg.cornerAcademicStyle
        val isThreeRowStyle = academicStyle == CornerAcademicDisplayStyle.SIX_CARDS_GRID ||
            academicStyle == CornerAcademicDisplayStyle.SEVEN_CARDS_WITH_SERIAL ||
            academicStyle == CornerAcademicDisplayStyle.EIGHT_CARDS_FULL
        val cardH = when {
            isThreeRowStyle ->
                (cardLabelPt * 1.25f + cardValuePt * 1.35f + 8f).coerceIn(26f, 35f)
            else ->
                (cardLabelPt * 1.35f + cardValuePt * 1.45f + 10f).coerceIn(29f, 42f)
        }
        val cardRowGap = if (isThreeRowStyle) 5.5f * hScale else 7.5f * hScale
        val badgeBelowH = if (academicStyle == CornerAcademicDisplayStyle.BADGE_BELOW_NAME) {
            (baseBodyPt * 1.68f).coerceIn(20f, 27f)
        } else {
            0f
        }
        val badgeGapBelowName = if (academicStyle == CornerAcademicDisplayStyle.BADGE_BELOW_NAME) 9f * hScale else 0f
        val totalCardsHeight = when {
            academicStyle == CornerAcademicDisplayStyle.BADGE_BELOW_NAME -> badgeGapBelowName + badgeBelowH + cardH
            isThreeRowStyle -> cardH * 3f + cardRowGap * 2f
            else -> cardH * 2f + cardRowGap
        }

        val remarkText = TestimonialPlanner.resolvedCornerRemarkLine(cfg, item, settings)
        val closingText = TestimonialPlanner.resolvedClosingLine(cfg)
        val closingPaint = styledDualPaint(ctx, baseBodyPt, cfg.boldBodyText, boldness, bnFont, enFont, palette.closingInk)
        val remarkLines = if (remarkText.isNotBlank()) wrapText(remarkText, closingPaint, contentW * 0.94f) else emptyList()
        val closingLines = if (closingText.isNotBlank()) wrapText(closingText, closingPaint, contentW * 0.94f) else emptyList()
        val allClosingLines = remarkLines + closingLines
        val closingStep = (baseBodyPt * 1.58f).coerceIn(11.5f, 23f)
        val totalClosingH = allClosingLines.size * closingStep

        val introGap = 14f * hScale
        val nameGap = (heroNamePt * 1.05f).coerceAtLeast(17f)
        val cardsAfterNameGap = if (academicStyle == CornerAcademicDisplayStyle.BADGE_BELOW_NAME) {
            10f * hScale
        } else {
            12f * hScale
        }
        val closingTopGap = if (isThreeRowStyle) {
            11f * hScale
        } else {
            14f * hScale
        }
        val neededMiddleH = introGap + nameGap + cardsAfterNameGap + totalCardsHeight + closingTopGap + totalClosingH
        val availableMiddleH = (footerTopLimit - y).coerceAtLeast(110f)
        val extraSlack = (availableMiddleH - neededMiddleH).coerceAtLeast(0f)

        // Intro Line ("শিশুর নাম" for completion mode, intro phrase otherwise)
        y += introGap + extraSlack * 0.12f
        val introText = TestimonialPlanner.resolvedCornerIntroLine(cfg)
        val introPaint = styledDualPaint(ctx, baseBodyPt, cfg.boldBodyText, boldness, bnFont, enFont, palette.introInk)
        PdfGen.shrinkMixedToFit(introPaint, introText, contentW * 0.94f, minSize = 7.5f)
        PdfGen.drawMixedText(c, introText, cx, y, introPaint, Paint.Align.CENTER)

        // Hero Student Name
        y += nameGap + extraSlack * 0.08f
        if (item.isBlank) {
            val blankLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.labelMuted
                style = Paint.Style.STROKE
                strokeWidth = 0.9f
                pathEffect = DashPathEffect(floatArrayOf(3f, 2.5f), 0f)
            }
            c.drawLine(cx - 105f, y + 2f, cx + 105f, y + 2f, blankLinePaint)
        } else {
            val namePaint = styledDualPaint(ctx, heroNamePt, true, boldness, bnFont, enFont, palette.inkDark)
            PdfGen.shrinkMixedToFit(namePaint, item.studentName, contentW * 0.94f, minSize = 11f)
            PdfGen.drawMixedText(c, item.studentName, cx, y, namePaint, Paint.Align.CENTER)
        }

        val classLabel = classShortBn(item.cls, settings).ifBlank { classNameBn(item.cls, settings) }
        val rollLabel = if (item.isBlank) "......" else TestimonialPlanner.formatRoll(item.roll, cfg)
        val yrLabel = if (item.isBlank) "......" else item.sessionYear

        val cardsStartY: Float
        if (academicStyle == CornerAcademicDisplayStyle.BADGE_BELOW_NAME) {
            val badgeTop = y + badgeGapBelowName + extraSlack * 0.05f
            val badgeText = if (cfg.isCompletionMode) {
                "রোল নম্বর: $rollLabel   ·   শিক্ষাবর্ষ: $yrLabel"
            } else {
                "শ্রেণি: $classLabel   ·   রোল নম্বর: $rollLabel   ·   শিক্ষাবর্ষ: $yrLabel"
            }
            val badgePt = (baseBodyPt * 0.94f).coerceIn(7.5f, 14f)
            val badgePaint = styledDualPaint(ctx, badgePt, true, boldness, bnFont, enFont, palette.primaryAccent)
            PdfGen.shrinkMixedToFit(badgePaint, badgeText, contentW * 0.88f, minSize = 7.0f)
            val badgeTextW = PdfGen.measureMixedText(badgeText, badgePaint)
            val badgeW = (badgeTextW + 38f).coerceIn(min(contentW * 0.56f, 220f), contentW * 0.92f)
            val badgeRect = RectF(cx - badgeW / 2f, badgeTop, cx + badgeW / 2f, badgeTop + badgeBelowH)
            val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.cardBg
                style = Paint.Style.FILL
            }
            val badgeRad = if (palette.cardCornerRadius > 0f) palette.cardCornerRadius else 4f
            c.drawRoundRect(badgeRect, badgeRad, badgeRad, badgeBgPaint)
            val badgeStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.secondaryAccent
                style = Paint.Style.STROKE
                strokeWidth = 1.0f
            }
            c.drawRoundRect(badgeRect, badgeRad, badgeRad, badgeStrokePaint)
            val badgeBaseline = badgeRect.centerY() - (badgePaint.bn.ascent() + badgePaint.bn.descent()) / 2f
            PdfGen.drawMixedText(c, badgeText, cx, badgeBaseline, badgePaint, Paint.Align.CENTER)
            cardsStartY = badgeRect.bottom + cardsAfterNameGap + extraSlack * 0.09f
        } else {
            cardsStartY = y + cardsAfterNameGap + extraSlack * 0.14f
        }

        val cardLabelBold = cfg.boldBodyText
        val cardValueBold = cfg.boldFieldValues || cfg.boldBodyText
        val afterCardsY: Float
        when (academicStyle) {
            CornerAcademicDisplayStyle.COMBINED_DOTS -> {
                val cardColGap = 12f
                val cardW = (contentW - cardColGap) / 2f
                val cards = if (cfg.isCompletionMode) {
                    listOf(
                        "মাতার নাম" to item.motherName,
                        "পিতার নাম" to item.fatherName,
                        "অভিভাবকের নাম" to item.guardianName,
                        "রোল নম্বর ও শিক্ষাবর্ষ" to "রোল: $rollLabel · শিক্ষাবর্ষ: $yrLabel"
                    )
                } else {
                    listOf(
                        "পিতার নাম" to item.fatherName,
                        "মাতার নাম" to item.motherName,
                        "জন্মতারিখ" to item.dateOfBirth,
                        "শ্রেণি · রোল · বর্ষ" to "$classLabel · $rollLabel · $yrLabel"
                    )
                }
                cards.forEachIndexed { idx, (label, value) ->
                    val col = idx % 2
                    val row = idx / 2
                    val cLeft = contentLeft + col * (cardW + cardColGap)
                    val cTop = cardsStartY + row * (cardH + cardRowGap)
                    drawCornerInfoCard(
                        ctx, c, RectF(cLeft, cTop, cLeft + cardW, cTop + cardH),
                        label, value, cardLabelPt, cardValuePt, palette, bnFont, enFont,
                        labelBold = cardLabelBold, valueBold = cardValueBold, boldnessLevel = boldness
                    )
                }
                afterCardsY = cardsStartY + cardH * 2f + cardRowGap
            }
            CornerAcademicDisplayStyle.COMBINED_LABELED -> {
                val cardColGap = 12f
                val cardW = (contentW - cardColGap) / 2f
                val cards = if (cfg.isCompletionMode) {
                    listOf(
                        "মাতার নাম" to item.motherName,
                        "পিতার নাম" to item.fatherName,
                        "অভিভাবকের নাম" to item.guardianName,
                        "অংশগ্রহণ তথ্য" to "রোল নম্বর: $rollLabel  |  শিক্ষাবর্ষ: $yrLabel"
                    )
                } else {
                    listOf(
                        "পিতার নাম" to item.fatherName,
                        "মাতার নাম" to item.motherName,
                        "জন্মতারিখ" to item.dateOfBirth,
                        "অধ্যয়ন তথ্য" to "শ্রেণি: $classLabel  |  রোল: $rollLabel  |  বর্ষ: $yrLabel"
                    )
                }
                cards.forEachIndexed { idx, (label, value) ->
                    val col = idx % 2
                    val row = idx / 2
                    val cLeft = contentLeft + col * (cardW + cardColGap)
                    val cTop = cardsStartY + row * (cardH + cardRowGap)
                    drawCornerInfoCard(
                        ctx, c, RectF(cLeft, cTop, cLeft + cardW, cTop + cardH),
                        label, value, cardLabelPt, cardValuePt, palette, bnFont, enFont,
                        labelBold = cardLabelBold, valueBold = cardValueBold, boldnessLevel = boldness
                    )
                }
                afterCardsY = cardsStartY + cardH * 2f + cardRowGap
            }
            CornerAcademicDisplayStyle.SPLIT_SECOND_ROW -> {
                val row1Gap = 12f
                val row1W = (contentW - row1Gap) / 2f
                val row1Cards = if (cfg.isCompletionMode) {
                    listOf("মাতার নাম" to item.motherName, "পিতার নাম" to item.fatherName)
                } else {
                    listOf("পিতার নাম" to item.fatherName, "মাতার নাম" to item.motherName)
                }
                row1Cards.forEachIndexed { col, (label, value) ->
                    val cLeft = contentLeft + col * (row1W + row1Gap)
                    drawCornerInfoCard(
                        ctx, c, RectF(cLeft, cardsStartY, cLeft + row1W, cardsStartY + cardH),
                        label, value, cardLabelPt, cardValuePt, palette, bnFont, enFont,
                        labelBold = cardLabelBold, valueBold = cardValueBold, boldnessLevel = boldness
                    )
                }
                val row2Specs = if (cfg.isCompletionMode) {
                    listOf(
                        Triple("অভিভাবকের নাম", item.guardianName, 1.55f),
                        Triple("রোল নম্বর", rollLabel, 0.85f),
                        Triple("শিক্ষাবর্ষ", yrLabel, 0.95f)
                    )
                } else {
                    listOf(
                        Triple("জন্মতারিখ", item.dateOfBirth, 1.48f),
                        Triple("শ্রেণি", classLabel, 0.84f),
                        Triple("রোল নম্বর", rollLabel, 0.76f),
                        Triple("শিক্ষাবর্ষ", yrLabel, 0.92f)
                    )
                }
                val row2Gap = 8f
                val row2AvailW = contentW - row2Gap * (row2Specs.size - 1)
                val totalWeight = row2Specs.sumOf { it.third.toDouble() }.toFloat()
                val row2Top = cardsStartY + cardH + cardRowGap
                var curLeft = contentLeft
                row2Specs.forEach { (label, value, weight) ->
                    val cw = row2AvailW * (weight / totalWeight)
                    drawCornerInfoCard(
                        ctx, c, RectF(curLeft, row2Top, curLeft + cw, row2Top + cardH),
                        label, value, cardLabelPt, cardValuePt, palette, bnFont, enFont,
                        labelBold = cardLabelBold, valueBold = cardValueBold, boldnessLevel = boldness
                    )
                    curLeft += cw + row2Gap
                }
                afterCardsY = row2Top + cardH
            }
            CornerAcademicDisplayStyle.BADGE_BELOW_NAME -> {
                val colGap = 10f
                val cardW = (contentW - colGap * 2f) / 3f
                val cards = if (cfg.isCompletionMode) {
                    listOf(
                        "মাতার নাম" to item.motherName,
                        "পিতার নাম" to item.fatherName,
                        "অভিভাবকের নাম" to item.guardianName
                    )
                } else {
                    listOf(
                        "পিতার নাম" to item.fatherName,
                        "মাতার নাম" to item.motherName,
                        "জন্মতারিখ" to item.dateOfBirth
                    )
                }
                cards.forEachIndexed { col, (label, value) ->
                    val cLeft = contentLeft + col * (cardW + colGap)
                    drawCornerInfoCard(
                        ctx, c, RectF(cLeft, cardsStartY, cLeft + cardW, cardsStartY + cardH),
                        label, value, cardLabelPt, cardValuePt, palette, bnFont, enFont,
                        labelBold = cardLabelBold, valueBold = cardValueBold, boldnessLevel = boldness
                    )
                }
                afterCardsY = cardsStartY + cardH
            }
            CornerAcademicDisplayStyle.SIX_CARDS_GRID -> {
                val cardColGap = 12f
                val cardW = (contentW - cardColGap) / 2f
                val cards = if (cfg.isCompletionMode) {
                    listOf(
                        "মাতার নাম" to item.motherName,
                        "পিতার নাম" to item.fatherName,
                        "অভিভাবকের নাম" to item.guardianName,
                        "কার্যক্রম" to "প্রাক-প্রাথমিক (৫+ বয়সী)",
                        "রোল নম্বর" to rollLabel,
                        "শিক্ষাবর্ষ" to yrLabel
                    )
                } else {
                    listOf(
                        "পিতার নাম" to item.fatherName,
                        "মাতার নাম" to item.motherName,
                        "জন্মতারিখ" to item.dateOfBirth,
                        "শ্রেণি" to classLabel,
                        "রোল নম্বর" to rollLabel,
                        "শিক্ষাবর্ষ" to yrLabel
                    )
                }
                cards.forEachIndexed { idx, (label, value) ->
                    val col = idx % 2
                    val row = idx / 2
                    val cLeft = contentLeft + col * (cardW + cardColGap)
                    val cTop = cardsStartY + row * (cardH + cardRowGap)
                    drawCornerInfoCard(
                        ctx, c, RectF(cLeft, cTop, cLeft + cardW, cTop + cardH),
                        label, value, cardLabelPt, cardValuePt, palette, bnFont, enFont,
                        labelBold = cardLabelBold, valueBold = cardValueBold, boldnessLevel = boldness
                    )
                }
                afterCardsY = cardsStartY + cardH * 3f + cardRowGap * 2f
            }
            CornerAcademicDisplayStyle.SIX_CARDS_THREE_COLS -> {
                val colGap = 10f
                val cardW = (contentW - colGap * 2f) / 3f
                val row1 = if (cfg.isCompletionMode) {
                    listOf(
                        "মাতার নাম" to item.motherName,
                        "পিতার নাম" to item.fatherName,
                        "অভিভাবকের নাম" to item.guardianName
                    )
                } else {
                    listOf(
                        "পিতার নাম" to item.fatherName,
                        "মাতার নাম" to item.motherName,
                        "জন্মতারিখ" to item.dateOfBirth
                    )
                }
                val row2 = if (cfg.isCompletionMode) {
                    listOf(
                        "কার্যক্রম" to "প্রাক-প্রাথমিক (৫+ বয়সী)",
                        "রোল নম্বর" to rollLabel,
                        "শিক্ষাবর্ষ" to yrLabel
                    )
                } else {
                    listOf(
                        "শ্রেণি" to classLabel,
                        "রোল নম্বর" to rollLabel,
                        "শিক্ষাবর্ষ" to yrLabel
                    )
                }
                row1.forEachIndexed { col, (label, value) ->
                    val cLeft = contentLeft + col * (cardW + colGap)
                    drawCornerInfoCard(
                        ctx, c, RectF(cLeft, cardsStartY, cLeft + cardW, cardsStartY + cardH),
                        label, value, cardLabelPt, cardValuePt, palette, bnFont, enFont,
                        labelBold = cardLabelBold, valueBold = cardValueBold, boldnessLevel = boldness
                    )
                }
                val row2Top = cardsStartY + cardH + cardRowGap
                row2.forEachIndexed { col, (label, value) ->
                    val cLeft = contentLeft + col * (cardW + colGap)
                    drawCornerInfoCard(
                        ctx, c, RectF(cLeft, row2Top, cLeft + cardW, row2Top + cardH),
                        label, value, cardLabelPt, cardValuePt, palette, bnFont, enFont,
                        labelBold = cardLabelBold, valueBold = cardValueBold, boldnessLevel = boldness
                    )
                }
                afterCardsY = row2Top + cardH
            }
            CornerAcademicDisplayStyle.THREE_CARDS_PLUS_STRIP -> {
                val colGap = 10f
                val cardW = (contentW - colGap * 2f) / 3f
                val row1 = if (cfg.isCompletionMode) {
                    listOf(
                        "মাতার নাম" to item.motherName,
                        "পিতার নাম" to item.fatherName,
                        "অভিভাবকের নাম" to item.guardianName
                    )
                } else {
                    listOf(
                        "পিতার নাম" to item.fatherName,
                        "মাতার নাম" to item.motherName,
                        "জন্মতারিখ" to item.dateOfBirth
                    )
                }
                row1.forEachIndexed { col, (label, value) ->
                    val cLeft = contentLeft + col * (cardW + colGap)
                    drawCornerInfoCard(
                        ctx, c, RectF(cLeft, cardsStartY, cLeft + cardW, cardsStartY + cardH),
                        label, value, cardLabelPt, cardValuePt, palette, bnFont, enFont,
                        labelBold = cardLabelBold, valueBold = cardValueBold, boldnessLevel = boldness
                    )
                }
                val row2Top = cardsStartY + cardH + cardRowGap
                drawCornerInfoCard(
                    ctx, c, RectF(contentLeft, row2Top, contentRight, row2Top + cardH),
                    if (cfg.isCompletionMode) "অংশগ্রহণ তথ্য" else "অধ্যয়ন ও পরীক্ষা তথ্য",
                    if (cfg.isCompletionMode) {
                        "রোল নম্বর: $rollLabel   ·   শিক্ষাবর্ষ: $yrLabel"
                    } else {
                        "শ্রেণি: $classLabel   ·   রোল নম্বর: $rollLabel   ·   শিক্ষাবর্ষ: $yrLabel"
                    },
                    cardLabelPt, cardValuePt, palette, bnFont, enFont,
                    labelBold = cardLabelBold, valueBold = cardValueBold, boldnessLevel = boldness
                )
                afterCardsY = row2Top + cardH
            }
            CornerAcademicDisplayStyle.SEVEN_CARDS_WITH_SERIAL -> {
                val row1Gap = 12f
                val row1W = (contentW - row1Gap) / 2f
                val row1Cards = if (cfg.isCompletionMode) {
                    listOf("মাতার নাম" to item.motherName, "পিতার নাম" to item.fatherName)
                } else {
                    listOf("পিতার নাম" to item.fatherName, "মাতার নাম" to item.motherName)
                }
                row1Cards.forEachIndexed { col, (label, value) ->
                    val cLeft = contentLeft + col * (row1W + row1Gap)
                    drawCornerInfoCard(
                        ctx, c, RectF(cLeft, cardsStartY, cLeft + row1W, cardsStartY + cardH),
                        label, value, cardLabelPt, cardValuePt, palette, bnFont, enFont,
                        labelBold = cardLabelBold, valueBold = cardValueBold, boldnessLevel = boldness
                    )
                }
                val row2Gap = 9f
                val row2AvailW = contentW - row2Gap * 2f
                val row2Specs = if (cfg.isCompletionMode) {
                    listOf(
                        Triple("অভিভাবকের নাম", item.guardianName, 1.35f),
                        Triple("রোল নম্বর", rollLabel, 0.80f),
                        Triple("শিক্ষাবর্ষ", yrLabel, 0.85f)
                    )
                } else {
                    listOf(
                        Triple("জন্মতারিখ", item.dateOfBirth, 1.35f),
                        Triple("শ্রেণি", classLabel, 0.85f),
                        Triple("রোল নম্বর", rollLabel, 0.80f)
                    )
                }
                val wSum = row2Specs.sumOf { it.third.toDouble() }.toFloat()
                val row2Top = cardsStartY + cardH + cardRowGap
                var curLeft = contentLeft
                row2Specs.forEach { (label, value, weight) ->
                    val cw = row2AvailW * (weight / wSum)
                    drawCornerInfoCard(
                        ctx, c, RectF(curLeft, row2Top, curLeft + cw, row2Top + cardH),
                        label, value, cardLabelPt, cardValuePt, palette, bnFont, enFont,
                        labelBold = cardLabelBold, valueBold = cardValueBold, boldnessLevel = boldness
                    )
                    curLeft += cw + row2Gap
                }
                val row3Top = row2Top + cardH + cardRowGap
                val row3Cards = if (cfg.isCompletionMode) {
                    listOf(
                        "কার্যক্রম" to "প্রাক-প্রাথমিক (৫+ বয়সী)",
                        "সিরিয়াল নম্বর" to item.serialText
                    )
                } else {
                    listOf(
                        "শিক্ষাবর্ষ" to yrLabel,
                        "সিরিয়াল নম্বর" to item.serialText
                    )
                }
                row3Cards.forEachIndexed { col, (label, value) ->
                    val cLeft = contentLeft + col * (row1W + row1Gap)
                    drawCornerInfoCard(
                        ctx, c, RectF(cLeft, row3Top, cLeft + row1W, row3Top + cardH),
                        label, value, cardLabelPt, cardValuePt, palette, bnFont, enFont,
                        labelBold = cardLabelBold, valueBold = cardValueBold, boldnessLevel = boldness
                    )
                }
                afterCardsY = row3Top + cardH
            }
            CornerAcademicDisplayStyle.EIGHT_CARDS_FULL -> {
                val row1Gap = 12f
                val row1W = (contentW - row1Gap) / 2f
                val row1Cards = if (cfg.isCompletionMode) {
                    listOf("মাতার নাম" to item.motherName, "পিতার নাম" to item.fatherName)
                } else {
                    listOf("পিতার নাম" to item.fatherName, "মাতার নাম" to item.motherName)
                }
                row1Cards.forEachIndexed { col, (label, value) ->
                    val cLeft = contentLeft + col * (row1W + row1Gap)
                    drawCornerInfoCard(
                        ctx, c, RectF(cLeft, cardsStartY, cLeft + row1W, cardsStartY + cardH),
                        label, value, cardLabelPt, cardValuePt, palette, bnFont, enFont,
                        labelBold = cardLabelBold, valueBold = cardValueBold, boldnessLevel = boldness
                    )
                }
                val row2Gap = 9f
                val row2AvailW = contentW - row2Gap * 2f
                val row2Specs = if (cfg.isCompletionMode) {
                    listOf(
                        Triple("অভিভাবকের নাম", item.guardianName, 1.35f),
                        Triple("রোল নম্বর", rollLabel, 0.80f),
                        Triple("শিক্ষাবর্ষ", yrLabel, 0.85f)
                    )
                } else {
                    listOf(
                        Triple("জন্মতারিখ", item.dateOfBirth, 1.35f),
                        Triple("শ্রেণি", classLabel, 0.85f),
                        Triple("রোল নম্বর", rollLabel, 0.80f)
                    )
                }
                val w2Sum = row2Specs.sumOf { it.third.toDouble() }.toFloat()
                val row2Top = cardsStartY + cardH + cardRowGap
                var curLeft = contentLeft
                row2Specs.forEach { (label, value, weight) ->
                    val cw = row2AvailW * (weight / w2Sum)
                    drawCornerInfoCard(
                        ctx, c, RectF(curLeft, row2Top, curLeft + cw, row2Top + cardH),
                        label, value, cardLabelPt, cardValuePt, palette, bnFont, enFont,
                        labelBold = cardLabelBold, valueBold = cardValueBold, boldnessLevel = boldness
                    )
                    curLeft += cw + row2Gap
                }
                val row3Specs = if (cfg.isCompletionMode) {
                    listOf(
                        Triple("কার্যক্রম", "প্রাক-প্রাথমিক (৫+ বয়সী)", 0.90f),
                        Triple("ঠিকানা", if (item.isBlank) "" else item.studentAddress, 1.20f),
                        Triple("প্রস্তুতি", if (item.isBlank) "" else "১ম শ্রেণিতে ভর্তির জন্য প্রস্তুত", 0.90f)
                    )
                } else {
                    listOf(
                        Triple("শিক্ষাবর্ষ", yrLabel, 0.80f),
                        Triple("ঠিকানা", if (item.isBlank) "" else item.studentAddress, 1.30f),
                        Triple("স্বভাব ও চরিত্র", if (item.isBlank) "" else "উত্তম ও শৃঙ্খলাপূর্ণ", 0.90f)
                    )
                }
                val w3Sum = row3Specs.sumOf { it.third.toDouble() }.toFloat()
                val row3Top = row2Top + cardH + cardRowGap
                curLeft = contentLeft
                row3Specs.forEach { (label, value, weight) ->
                    val cw = row2AvailW * (weight / w3Sum)
                    drawCornerInfoCard(
                        ctx, c, RectF(curLeft, row3Top, curLeft + cw, row3Top + cardH),
                        label, value, cardLabelPt, cardValuePt, palette, bnFont, enFont,
                        labelBold = cardLabelBold, valueBold = cardValueBold, boldnessLevel = boldness
                    )
                    curLeft += cw + row2Gap
                }
                afterCardsY = row3Top + cardH
            }
        }

        // Closing Statement Lines
        var closeY = afterCardsY + closingTopGap + extraSlack * 0.16f
        val maxCloseLines = ((footerTopLimit - closeY) / closingStep).toInt().coerceAtLeast(1)
        allClosingLines.take(maxCloseLines).forEach { line ->
            val lp = styledDualPaint(ctx, baseBodyPt, cfg.boldBodyText, boldness, bnFont, enFont, palette.closingInk)
            PdfGen.shrinkMixedToFit(lp, line, contentW * 0.96f, minSize = 7.5f)
            PdfGen.drawMixedText(c, line, cx, closeY, lp, Paint.Align.CENTER)
            closeY += closingStep
        }

        // Bottom-left Class Teacher Signature (when enabled)
        val roleLineIdx = if (cfg.showSignatureDateLine) 1 else 0
        if (cfg.showClassTeacherSignature) {
            if (hasCtSigImg && classTeacherSigBmp != null) {
                val dst = RectF(
                    leftCenterX - ctSigDrawW / 2f,
                    sigAreaBottom - ctSigDrawH,
                    leftCenterX + ctSigDrawW / 2f,
                    sigAreaBottom
                )
                val sigPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                    if (sigFilter != null) colorFilter = sigFilter
                }
                c.drawBitmap(classTeacherSigBmp, null, dst, sigPaint)
            }
            leftFooterLines.forEachIndexed { idx, line ->
                val isRoleLine = idx == roleLineIdx
                val p = styledDualPaint(
                    ctx = ctx,
                    size = sigTextPt,
                    bold = cfg.boldSignatureText && isRoleLine,
                    boldnessLevel = boldness,
                    bnFont = bnFont,
                    enFont = enFont,
                    textColor = if (isRoleLine) palette.inkDark else palette.closingInk
                )
                PdfGen.shrinkMixedToFit(p, line, maxSigW, minSize = 6.2f)
                PdfGen.drawMixedText(c, line, leftCenterX, sigTextStartY + idx * sigLineStep, p, Paint.Align.CENTER)
            }
        }

        // Bottom-right Signature Image & Labels (Head Teacher Option 1 + optional School Name + Place)
        if (hasSigImg && signatureBitmap != null) {
            val dst = RectF(
                sigCenterX - sigDrawW / 2f,
                sigAreaBottom - sigDrawH,
                sigCenterX + sigDrawW / 2f,
                sigAreaBottom
            )
            val sigPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                if (sigFilter != null) colorFilter = sigFilter
            }
            c.drawBitmap(signatureBitmap, null, dst, sigPaint)
        }

        rightFooterLines.forEachIndexed { idx, line ->
            val isRoleLine = idx == roleLineIdx
            val p = styledDualPaint(
                ctx = ctx,
                size = sigTextPt,
                bold = cfg.boldSignatureText && isRoleLine,
                boldnessLevel = boldness,
                bnFont = bnFont,
                enFont = enFont,
                textColor = if (isRoleLine) palette.inkDark else palette.closingInk
            )
            PdfGen.shrinkMixedToFit(p, line, maxSigW, minSize = 6.2f)
            PdfGen.drawMixedText(c, line, sigCenterX, sigTextStartY + idx * sigLineStep, p, Paint.Align.CENTER)
        }
    }

    private fun drawCornerQuarterCircles(
        c: Canvas,
        rect: RectF,
        palette: CornerPalette,
        r: Float = 28.5f,
        off: Float = 2.6f
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.cornerArcColor
            if (palette.cornersFilled) {
                style = Paint.Style.FILL
            } else {
                style = Paint.Style.STROKE
                strokeWidth = 1.4f
                strokeJoin = Paint.Join.MITER
            }
        }
        val corners = listOf(
            Triple(rect.left + off, rect.top + off, 0f),
            Triple(rect.right - off, rect.top + off, 90f),
            Triple(rect.right - off, rect.bottom - off, 180f),
            Triple(rect.left + off, rect.bottom - off, 270f)
        )
        corners.forEach { (ox, oy, startAngle) ->
            val oval = RectF(ox - r, oy - r, ox + r, oy + r)
            c.drawArc(oval, startAngle, 90f, true, paint)
        }
    }

    private fun drawCornerDiamond(
        c: Canvas,
        cx: Float,
        cy: Float,
        halfDiag: Float,
        palette: CornerPalette
    ) {
        val path = Path().apply {
            moveTo(cx, cy - halfDiag)
            lineTo(cx + halfDiag, cy)
            lineTo(cx, cy + halfDiag)
            lineTo(cx - halfDiag, cy)
            close()
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryAccent
            if (palette.diamondsFilled) {
                style = Paint.Style.FILL
            } else {
                style = Paint.Style.STROKE
                strokeWidth = 1.1f
            }
        }
        c.drawPath(path, paint)
    }

    private fun drawCornerInfoCard(
        ctx: Context?,
        c: Canvas,
        cardRect: RectF,
        label: String,
        value: String,
        labelPt: Float,
        valuePt: Float,
        palette: CornerPalette,
        bnFont: String,
        enFont: String,
        labelBold: Boolean = false,
        valueBold: Boolean = false,
        boldnessLevel: Float = 0f
    ) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.cardBg
            style = Paint.Style.FILL
        }
        if (palette.cardCornerRadius > 0f) {
            c.drawRoundRect(cardRect, palette.cardCornerRadius, palette.cardCornerRadius, bgPaint)
        } else {
            c.drawRect(cardRect, bgPaint)
        }

        if (palette.cardOuterBorder != null) {
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.cardOuterBorder
                style = Paint.Style.STROKE
                strokeWidth = 0.75f
            }
            if (palette.cardCornerRadius > 0f) {
                c.drawRoundRect(cardRect, palette.cardCornerRadius, palette.cardCornerRadius, borderPaint)
            } else {
                c.drawRect(cardRect, borderPaint)
            }
        }

        // Accent bottom line
        val bottomStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.cardBottomBorder
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        val radInset = if (palette.cardCornerRadius > 0f) 2.2f else 0f
        c.drawLine(
            cardRect.left + radInset,
            cardRect.bottom,
            cardRect.right - radInset,
            cardRect.bottom,
            bottomStroke
        )

        val padH = if (cardRect.width() < 130f) 8.5f else 12f
        val textMaxW = (cardRect.width() - padH * 2f).coerceAtLeast(36f)
        val labelPaint = styledDualPaint(ctx, labelPt, labelBold, boldnessLevel, bnFont, enFont, palette.labelMuted)
        PdfGen.shrinkMixedToFit(labelPaint, label, textMaxW, minSize = 5.8f)
        val labelY = cardRect.top + 5.5f + labelPt * 0.92f
        PdfGen.drawMixedText(c, label, cardRect.left + padH, labelY, labelPaint, Paint.Align.LEFT)

        val cleanVal = value.trim()
        val valueY = cardRect.bottom - 7.5f
        if (cleanVal.isBlank()) {
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.labelMuted
                style = Paint.Style.STROKE
                strokeWidth = 0.75f
                pathEffect = DashPathEffect(floatArrayOf(2.2f, 2.0f), 0f)
            }
            c.drawLine(cardRect.left + padH, valueY - 1f, cardRect.right - padH, valueY - 1f, dotPaint)
        } else {
            val valPaint = styledDualPaint(ctx, valuePt, valueBold, boldnessLevel, bnFont, enFont, palette.inkDark)
            PdfGen.shrinkMixedToFit(valPaint, cleanVal, textMaxW, minSize = 7.0f)
            PdfGen.drawMixedText(c, cleanVal, cardRect.left + padH, valueY, valPaint, Paint.Align.LEFT)
        }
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
        enFont: String,
        bodyBold: Boolean = false,
        fieldBold: Boolean = false,
        boldnessLevel: Float = 0f,
        textColor: Int = INK_PRIMARY,
        dashColor: Int = INK_SECONDARY
    ): Float {
        val textPaint = styledDualPaint(ctx, baseFontSize, bodyBold, boldnessLevel, bnFont, enFont, textColor)
        val fieldPaint = styledDualPaint(ctx, baseFontSize, fieldBold, boldnessLevel, bnFont, enFont, textColor)
        val spaceW = PdfGen.measureMixedText(" ", textPaint).coerceAtLeast(3.2f)
        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = dashColor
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
                    val widthScale = ((right - left) / 612f).coerceIn(0.74f, 1.38f)
                    val scaledMinW = tok.minWidthPt * widthScale
                    val measured = if (v.isEmpty()) 0f else PdfGen.measureMixedText(v, fieldPaint) + 26f
                    val boxW = max(scaledMinW, measured).coerceAtMost(right - left - 20f)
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

            // Bind single-word or 2-word field labels (e.g. "রোল নম্বর:" or "শিশুর নাম:") to their following BlankField
            val next1 = rawAtoms.getOrNull(idx)
            val next2 = rawAtoms.getOrNull(idx + 1)
            if (first is LayoutAtom.Word && first.text.endsWith(":") && next1 is LayoutAtom.BlankField) {
                group.add(next1)
                idx++
            } else if (
                first is LayoutAtom.Word &&
                first.text in setOf("রোল", "জন্ম", "পিতার", "মাতার", "শিশুর", "অভিভাবকের", "ছাত্র/ছাত্রীর", "শিক্ষার্থীর", "ক্রমিক", "সিরিয়াল", "প্রদত্ত") &&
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
                    val extraTotal = (slack * 0.96f).coerceAtMost(fieldAtoms.size * 340f)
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
                            val vp = styledDualPaint(ctx, baseFontSize, fieldBold, boldnessLevel, bnFont, enFont, textColor)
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
        enFont: String,
        colorFilter: ColorFilter? = null,
        textColor: Int = INK_PRIMARY,
        boldnessLevel: Float = 0f,
        darkPreview: Boolean = false
    ) {
        val pal = DocPreviewTheme.palette(darkPreview)
        val left = cx - w / 2f
        val right = cx + w / 2f
        val bottom = topY + h
        val scrollBmp = loadBundledAsset(ctx, "testimonial/scroll_banner.png")

        val titleLines = title.split("\n").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf(title.trim()) }

        if (scrollBmp != null && scrollBmp.width > 0 && scrollBmp.height > 0) {
            val dst = RectF(left, topY, right, bottom)
            val bmpPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                if (colorFilter != null) this.colorFilter = colorFilter
            }
            c.drawBitmap(scrollBmp, null, dst, bmpPaint)

            // The flat horizontal strip inside scroll_banner.png sits at y in [0.256..0.742] -> center at 0.499 * h
            val faceCenterY = topY + h * 0.498f
            val maxTextW = w * 0.72f
            if (titleLines.size == 1) {
                val tp = styledDualPaint(ctx, fontSize, true, boldnessLevel, bnFont, enFont, textColor)
                PdfGen.shrinkMixedToFit(tp, titleLines.first(), maxTextW, minSize = 7.0f)
                val textY = faceCenterY - (tp.bn.ascent() + tp.bn.descent()) / 2f
                PdfGen.drawMixedText(c, titleLines.first(), cx, textY, tp, Paint.Align.CENTER)
            } else {
                val startSize = (fontSize * 0.84f).coerceAtLeast(6.5f)
                val fittedSize = titleLines.minOf { line ->
                    val lp = styledDualPaint(ctx, startSize, true, boldnessLevel, bnFont, enFont, textColor)
                    PdfGen.shrinkMixedToFit(lp, line, maxTextW, minSize = 5.5f)
                    lp.bn.textSize
                }
                val lp = styledDualPaint(ctx, fittedSize, true, boldnessLevel, bnFont, enFont, textColor)
                val lineStep = (fittedSize * 1.24f).coerceAtMost((h * 0.42f) / titleLines.size.coerceAtLeast(1))
                val blockSpan = (titleLines.size - 1) * lineStep
                val firstBaseline = faceCenterY - blockSpan / 2f - (lp.bn.ascent() + lp.bn.descent()) / 2f
                titleLines.forEachIndexed { idx, line ->
                    PdfGen.drawMixedText(c, line, cx, firstBaseline + idx * lineStep, lp, Paint.Align.CENTER)
                }
            }
            return
        }

        val curlW = (h * 0.19f).coerceIn(6.5f, 13f)
        val curlOffset = (h * 0.14f).coerceIn(2.8f, 6.5f)
        val faceTop = topY + h * 0.25f
        val faceBottom = topY + h * 0.74f

        val faceColors = if (darkPreview) {
            intArrayOf(0xFF232E3D.toInt(), 0xFF1D2633.toInt(), 0xFF18202B.toInt())
        } else {
            intArrayOf(0xFFFFFFFF.toInt(), 0xFFF3F6FA.toInt(), 0xFFE9EEF5.toInt())
        }
        val curlColors = if (darkPreview) {
            intArrayOf(0xFF283444.toInt(), 0xFF1E2836.toInt(), 0xFF18202B.toInt())
        } else {
            intArrayOf(0xFFF8FAFC.toInt(), 0xFFE2E8F0.toInt(), 0xFFCBD5E1.toInt())
        }

        val faceFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                left, faceTop, left, faceBottom,
                faceColors,
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            style = Paint.Style.FILL
        }
        val curlFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                left, topY, left, bottom,
                curlColors,
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            style = Paint.Style.FILL
        }
        val foldShadowFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (darkPreview) 0xFF324052.toInt() else 0xFFC5CED9.toInt()
            style = Paint.Style.FILL
        }
        val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (darkPreview) pal.borderStrong else 0xFF1E293B.toInt()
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

        val vecMaxW = bodyRect.width() - 16f
        if (titleLines.size == 1) {
            val tp = styledDualPaint(ctx, fontSize, true, boldnessLevel, bnFont, enFont, textColor)
            PdfGen.shrinkMixedToFit(tp, titleLines.first(), vecMaxW, minSize = 7.0f)
            val textY = bodyRect.centerY() - (tp.bn.ascent() + tp.bn.descent()) / 2f
            PdfGen.drawMixedText(c, titleLines.first(), cx, textY, tp, Paint.Align.CENTER)
        } else {
            val startSize = (fontSize * 0.84f).coerceAtLeast(6.5f)
            val fittedSize = titleLines.minOf { line ->
                val lp = styledDualPaint(ctx, startSize, true, boldnessLevel, bnFont, enFont, textColor)
                PdfGen.shrinkMixedToFit(lp, line, vecMaxW, minSize = 5.5f)
                lp.bn.textSize
            }
            val lp = styledDualPaint(ctx, fittedSize, true, boldnessLevel, bnFont, enFont, textColor)
            val lineStep = (fittedSize * 1.24f).coerceAtMost((bodyRect.height() * 0.86f) / titleLines.size.coerceAtLeast(1))
            val blockSpan = (titleLines.size - 1) * lineStep
            val firstBaseline = bodyRect.centerY() - blockSpan / 2f - (lp.bn.ascent() + lp.bn.descent()) / 2f
            titleLines.forEachIndexed { idx, line ->
                PdfGen.drawMixedText(c, line, cx, firstBaseline + idx * lineStep, lp, Paint.Align.CENTER)
            }
        }
    }

    private fun drawCertificateBorder(
        ctx: Context?,
        c: Canvas,
        rect: RectF,
        style: TestimonialBorderStyle,
        customSideOrnament: Bitmap? = null,
        sideDesignMode: TestimonialSideDesignMode = TestimonialSideDesignMode.FOUR_CORNERS,
        sideDesignSizePt: Float = 88f,
        colorFilter: ColorFilter? = null,
        isBw: Boolean = false,
        darkPreview: Boolean = false
    ) {
        val pal = DocPreviewTheme.palette(darkPreview)
        val frameDarkColor = if (darkPreview) pal.borderStrong else if (isBw) 0xFF111111.toInt() else FRAME_DARK
        val frameMutedColor = if (darkPreview) pal.borderMedium else if (isBw) 0xFF555555.toInt() else FRAME_MUTED
        if (customSideOrnament != null && customSideOrnament.width > 0 && customSideOrnament.height > 0 &&
            sideDesignMode == TestimonialSideDesignMode.FULL_FRAME
        ) {
            val bmpPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                if (colorFilter != null) this.colorFilter = colorFilter
            }
            c.drawBitmap(customSideOrnament, null, rect, bmpPaint)
            return
        }

        if (style == TestimonialBorderStyle.NONE) {
            if (customSideOrnament != null && customSideOrnament.width > 0 && customSideOrnament.height > 0) {
                drawCustomCornerOrnaments(c, rect, customSideOrnament, sideDesignSizePt, colorFilter)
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
                val bmpPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                    if (colorFilter != null) this.colorFilter = colorFilter
                }
                c.drawBitmap(ornateBmp, null, dstRect, bmpPaint)
                return
            }
        }

        val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frameDarkColor
            this.style = Paint.Style.STROKE
            strokeWidth = if (style == TestimonialBorderStyle.SIMPLE_CLEAN) 1.35f else 2.2f
        }
        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frameDarkColor
            this.style = Paint.Style.STROKE
            strokeWidth = 0.85f
        }

        c.drawRect(rect, outerPaint)
        val inset = if (style == TestimonialBorderStyle.SIMPLE_CLEAN) 3.5f else 5.2f
        val innerRect = RectF(rect.left + inset, rect.top + inset, rect.right - inset, rect.bottom - inset)

        if (style == TestimonialBorderStyle.SIMPLE_CLEAN) {
            val hairline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = frameMutedColor
                this.style = Paint.Style.STROKE
                strokeWidth = 0.45f
            }
            c.drawRect(innerRect, hairline)
            if (customSideOrnament != null && customSideOrnament.width > 0 && customSideOrnament.height > 0) {
                drawCustomCornerOrnaments(c, innerRect, customSideOrnament, sideDesignSizePt, colorFilter)
            }
            return
        }

        // For DOUBLE_CLASSIC & ORNAMENTAL_CLASSIC, draw clean double frame with notched corner pockets if ornamental
        if (style == TestimonialBorderStyle.DOUBLE_CLASSIC) {
            c.drawRect(innerRect, innerPaint)
            if (customSideOrnament != null && customSideOrnament.width > 0 && customSideOrnament.height > 0) {
                drawCustomCornerOrnaments(c, innerRect, customSideOrnament, sideDesignSizePt, colorFilter)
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
            drawCustomCornerOrnaments(c, innerRect, customSideOrnament, sideDesignSizePt, colorFilter)
            return
        }

        // Rich symmetrical baroque acanthus & scroll corner flourishes matching the reference PDF
        val boldStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frameDarkColor
            this.style = Paint.Style.STROKE
            strokeWidth = 1.6f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val midStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (darkPreview) pal.borderMedium else if (isBw) 0xFF333333.toInt() else 0xFF334155.toInt()
            this.style = Paint.Style.STROKE
            strokeWidth = 0.95f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val fillDark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frameDarkColor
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

            // Inner highlight rib inside diagonal leaf
            val ribPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.paperBg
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
        sizePt: Float,
        colorFilter: ColorFilter? = null
    ) {
        val aspect = ornamentBmp.width.toFloat() / ornamentBmp.height.toFloat().coerceAtLeast(1f)
        val drawW = if (aspect >= 1f) sizePt else sizePt * aspect
        val drawH = if (aspect >= 1f) sizePt / aspect else sizePt
        val pad = 4f
        val dst = RectF(pad, pad, pad + drawW, pad + drawH)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            if (colorFilter != null) this.colorFilter = colorFilter
        }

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
        bnFont: String,
        isBw: Boolean = false,
        darkPreview: Boolean = false
    ) {
        val pal = DocPreviewTheme.palette(darkPreview)
        val outerGreen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = when {
                isBw && darkPreview -> 0xFF394657.toInt()
                isBw -> 0xFF333333.toInt()
                else -> 0xFF006A4E.toInt()
            }
            style = Paint.Style.FILL
        }
        val whiteRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (darkPreview) pal.paperBg else Color.WHITE
            style = Paint.Style.FILL
        }
        val innerRed = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = when {
                isBw && darkPreview -> 0xFF56677D.toInt()
                isBw -> 0xFF555555.toInt()
                else -> 0xFFF42A41.toInt()
            }
            style = Paint.Style.FILL
        }
        val goldBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isBw) 0xFFCCCCCC.toInt() else 0xFFD97706.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val mapGold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isBw) 0xFFEEEEEE.toInt() else 0xFFFACC15.toInt()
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
            color = if (isBw) 0xFFEEEEEE.toInt() else 0xFFFACC15.toInt()
            style = Paint.Style.FILL
        }
        listOf(-18f, 18f, 162f, 198f).forEach { deg ->
            val rad = deg * PI.toFloat() / 180f
            val sx = cx + radius * 0.79f * cos(rad)
            val sy = cy + radius * 0.79f * sin(rad)
            c.drawCircle(sx, sy, 1.4f, starPaint)
        }

        val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG).apply {
            color = if (darkPreview) pal.inkPrimary else Color.WHITE
            textSize = (radius * 0.175f).coerceAtLeast(4.0f)
            textAlign = Paint.Align.CENTER
            typeface = PdfGen.resolveTypeface(ctx, bnFont, true)
            letterSpacing = PdfGen.SUBTLE_BENGALI_LETTER_SPACING_EM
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
