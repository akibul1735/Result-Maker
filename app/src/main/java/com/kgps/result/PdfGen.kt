package com.kgps.result

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.res.ResourcesCompat
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * প্রতি শিক্ষার্থীর জন্য ২টি A4 Landscape পাতা (মাঝখানে x=421 বরাবর ভাঁজ করলে ৪-পাতার A5 বুকলেট):
 *  পাতা-১ (বাইরের পাশ):
 *    - বাম অর্ধেক (পৃষ্ঠা-৪ / ব্যাক কভার): মতামত ও স্বাক্ষর, গ্রেড স্কেল, শ্রেণি শিক্ষক ও NCTB মনোগ্রাম
 *    - ডান অর্ধেক (পৃষ্ঠা-১ / ফ্রন্ট কভার): শিখন অগ্রগতি প্রতিবেদন ব্যানার, প্রাথমিক শিক্ষা অধিদপ্তর সিল, বিদ্যালয় ও শিক্ষার্থীর তথ্য (পোস্টসহ)
 *  পাতা-২ (ভেতরের পাশ):
 *    - বাম অর্ধেক (পৃষ্ঠা-২): বিষয় + ১ম ও ২য় প্রান্তিকের নম্বর এবং নিচে ব্যক্তিগত ও সামাজিক গুণাবলি
 *    - ডান অর্ধেক (পৃষ্ঠা-৩): ৩য় প্রান্তিক + চূড়ান্ত ফলাফল এবং নিচে উপস্থিতি সারণি
 */
object PdfGen {
    const val W = 842
    const val H = 595
    private const val FOLD_X = W / 2f
    internal const val SUBTLE_BENGALI_LETTER_SPACING_EM = 0.022f
    internal const val SUBTLE_ENGLISH_LETTER_SPACING_EM = 0.012f

    private data class BookletDrawStyle(
        val darkPreview: Boolean,
        val pal: DocPreviewPalette,
        val stroke: Paint,
        val thickFrame: Paint,
        val gray: Paint,
        val foldPaint: Paint,
        val dottedPaint: Paint
    )

    private fun bookletStyle(darkPreview: Boolean): BookletDrawStyle {
        val pal = DocPreviewTheme.palette(darkPreview)
        return BookletDrawStyle(
            darkPreview = darkPreview,
            pal = pal,
            stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.borderStrong
                style = Paint.Style.STROKE
                strokeWidth = 0.75f
            },
            thickFrame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.borderStrong
                style = Paint.Style.STROKE
                strokeWidth = 2.4f
            },
            gray = Paint().apply {
                color = pal.headerFill
                style = Paint.Style.FILL
            },
            foldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.inkMuted
                style = Paint.Style.STROKE
                strokeWidth = 1f
                pathEffect = DashPathEffect(floatArrayOf(4f, 4f), 0f)
            },
            dottedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.inkSecondary
                style = Paint.Style.STROKE
                strokeWidth = 0.85f
                pathEffect = DashPathEffect(floatArrayOf(1.6f, 2.4f), 0f)
            }
        )
    }

    private val fontCache = ConcurrentHashMap<String, Typeface>()
    private val logoCache = ConcurrentHashMap<String, Bitmap>()

    fun resolveLogoBitmap(ctx: Context?, logoId: String): Bitmap? {
        if (ctx == null) return null
        val path = if (logoId == "color") "logos/dpe_logo_color.png" else "logos/dpe_logo_simple.png"
        logoCache[path]?.let { return it }
        return try {
            ctx.assets.open(path).use { stream ->
                BitmapFactory.decodeStream(stream)
            }?.also { bmp ->
                logoCache[path] = bmp
            }
        } catch (_: Exception) {
            null
        }
    }

    fun resolveTypeface(ctx: Context?, fontId: String, bold: Boolean): Typeface {
        val isSerif = fontId in setOf("noto_serif", "tiro_bangla", "nikosh", "sutonny_mj", "kalpurush", "solaiman_lipi", "times_new_roman", "tinos", "merriweather")
        val fallbackBase = when {
            isSerif -> Typeface.SERIF
            fontId == "system" -> Typeface.DEFAULT
            else -> Typeface.SANS_SERIF
        }
        val fallback = Typeface.create(fallbackBase, if (bold) Typeface.BOLD else Typeface.NORMAL)
        if (ctx == null || fontId == "system") return fallback

        val cacheKey = "$fontId:$bold"
        return fontCache.getOrPut(cacheKey) {
            try {
                val assetPath = when (fontId) {
                    "noto_serif" -> if (bold) "fonts/NotoSerifBengali-Bold.ttf" else "fonts/NotoSerifBengali-Regular.ttf"
                    "noto_sans" -> if (bold) "fonts/NotoSansBengali-Bold.ttf" else "fonts/NotoSansBengali-Regular.ttf"
                    else -> null
                }
                if (assetPath != null) {
                    Typeface.createFromAsset(ctx.assets, assetPath)
                } else {
                    val resId = when (fontId) {
                        "nikosh" -> R.font.nikosh
                        "sutonny_mj" -> R.font.sutonny_mj
                        "kalpurush" -> R.font.kalpurush
                        "solaiman_lipi" -> R.font.solaiman_lipi
                        "tiro_bangla" -> R.font.tiro_bangla
                        "hind_siliguri" -> R.font.hind_siliguri
                        "anek_bangla" -> R.font.anek_bangla
                        "mina" -> R.font.mina
                        "baloo_da_2" -> R.font.baloo_da_2
                        "times_new_roman" -> R.font.times_new_roman
                        "tinos" -> R.font.tinos
                        "arimo" -> R.font.arimo
                        "roboto" -> R.font.roboto
                        "merriweather" -> R.font.merriweather
                        "plus_jakarta_sans" -> R.font.plus_jakarta_sans
                        else -> R.font.noto_serif_bengali
                    }
                    val loaded = ResourcesCompat.getFont(ctx, resId) ?: fallbackBase
                    if (bold) Typeface.create(loaded, Typeface.BOLD) else loaded
                }
            } catch (_: Exception) {
                fallback
            }
        }
    }

    private fun tp(
        ctx: Context?,
        size: Float,
        bold: Boolean = false,
        fontId: String = "noto_serif",
        textColor: Int = 0xFF0F172A.toInt(),
        letterSpacingEm: Float = SUBTLE_BENGALI_LETTER_SPACING_EM
    ) = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG).apply {
        textSize = size
        color = textColor
        typeface = resolveTypeface(ctx, fontId, bold)
        letterSpacing = letterSpacingEm
    }

    internal class DualPaint(
        val bn: Paint,
        val en: Paint
    ) {
        var textSize: Float
            get() = bn.textSize
            set(value) {
                bn.textSize = value
                en.textSize = value
            }
    }

    internal fun dualPaint(
        ctx: Context?,
        size: Float,
        bold: Boolean = false,
        bnFontId: String = "noto_serif",
        enFontId: String = "times_new_roman",
        textColor: Int = 0xFF0F172A.toInt()
    ): DualPaint = DualPaint(
        bn = tp(ctx, size, bold, bnFontId, textColor, SUBTLE_BENGALI_LETTER_SPACING_EM),
        en = tp(ctx, size, bold, enFontId, textColor, SUBTLE_ENGLISH_LETTER_SPACING_EM)
    )

    internal fun measureMixedText(text: String, dp: DualPaint): Float {
        if (text.isEmpty()) return 0f
        var width = 0f
        splitMixedScriptRuns(text).forEach { run ->
            val p = if (run.isBengali) dp.bn else dp.en
            width += p.measureText(run.text)
        }
        return width
    }

    internal fun drawMixedText(
        c: Canvas,
        text: String,
        x: Float,
        y: Float,
        dp: DualPaint,
        align: Paint.Align = Paint.Align.LEFT
    ) {
        if (text.isEmpty()) return
        val runs = splitMixedScriptRuns(text)
        val totalW = if (align == Paint.Align.LEFT) 0f else runs.sumOf {
            (if (it.isBengali) dp.bn else dp.en).measureText(it.text).toDouble()
        }.toFloat()
        var curX = when (align) {
            Paint.Align.LEFT -> x
            Paint.Align.CENTER -> x - totalW / 2f
            Paint.Align.RIGHT -> x - totalW
        }
        runs.forEach { run ->
            val p = if (run.isBengali) dp.bn else dp.en
            c.drawText(run.text, curX, y, p)
            curX += p.measureText(run.text)
        }
    }

    internal fun shrinkMixedToFit(
        dp: DualPaint,
        text: String,
        maxW: Float,
        step: Float = 0.3f,
        minSize: Float = 5f
    ) {
        while (measureMixedText(text, dp) > maxW && dp.textSize > minSize) {
            dp.textSize = max(minSize, dp.textSize - step)
        }
    }

    private fun wrapMixed(text: String, dp: DualPaint, w: Float): List<String> {
        val out = mutableListOf<String>()
        text.split("\n").forEach { para ->
            var cur = ""
            para.split(" ").forEach { word ->
                val t = if (cur.isEmpty()) word else "$cur $word"
                if (measureMixedText(t, dp) <= w || cur.isEmpty()) cur = t else {
                    out.add(cur)
                    cur = word
                }
            }
            out.add(cur)
        }
        return out
    }

    private fun drawPanelFrames(c: Canvas, showFoldGuide: Boolean, style: BookletDrawStyle) {
        if (showFoldGuide) {
            c.drawLine(FOLD_X, 6f, FOLD_X, H - 6f, style.foldPaint)
        }
        // বাম A5 ফ্রেম (18..409)
        c.drawRect(18f, 18f, 409f, 577f, style.thickFrame)
        c.drawRect(24f, 24f, 403f, 571f, style.stroke)

        // ডান A5 ফ্রেম (433..824)
        c.drawRect(433f, 18f, 824f, 577f, style.thickFrame)
        c.drawRect(439f, 24f, 818f, 571f, style.stroke)
    }

    private fun cell(
        ctx: Context?,
        c: Canvas,
        t: String,
        l: Float,
        top: Float,
        w: Float,
        h: Float,
        size: Float = 9f,
        bold: Boolean = false,
        fill: Boolean = false,
        fontId: String = "noto_serif",
        enFontId: String = "times_new_roman",
        style: BookletDrawStyle,
        textColor: Int = style.pal.inkPrimary
    ) {
        if (fill) c.drawRect(l, top, l + w, top + h, style.gray)
        c.drawRect(l, top, l + w, top + h, style.stroke)
        if (t.isEmpty()) return
        val dp = dualPaint(ctx, size, bold, fontId, enFontId, textColor)
        val lines = t.split("\n")
        while (lines.maxOf { measureMixedText(it, dp) } > w - 4 && dp.textSize > 4.5f) {
            dp.textSize -= 0.4f
        }
        val lh = dp.textSize * 1.24f
        var y = top + (h - lh * lines.size) / 2 + dp.textSize * 0.92f
        lines.forEach {
            drawMixedText(c, it, l + w / 2, y, dp, Paint.Align.CENTER)
            y += lh
        }
    }

    private fun box(
        ctx: Context?,
        c: Canvas,
        t: String,
        l: Float,
        top: Float,
        w: Float,
        h: Float,
        size: Float = 7.2f,
        fontId: String = "noto_serif",
        enFontId: String = "times_new_roman",
        style: BookletDrawStyle
    ) {
        c.drawRect(l, top, l + w, top + h, style.stroke)
        if (t.isEmpty()) return
        val dp = dualPaint(ctx, size, false, fontId, enFontId, style.pal.inkPrimary)
        val availW = w - 6f
        val availH = h - 4f
        fun lineHeightFor(textSize: Float): Float =
            textSize * if (textSize < 6.8f) 1.18f else 1.24f

        var lines = wrapMixed(t, dp, availW)
        while (lines.size * lineHeightFor(dp.textSize) > availH && dp.textSize > 4.4f) {
            dp.textSize -= 0.25f
            lines = wrapMixed(t, dp, availW)
        }
        val lh = lineHeightFor(dp.textSize)
        val totalH = lines.size * lh
        var y = top + max(dp.textSize + 1.5f, (h - totalH) / 2f + dp.textSize * 0.88f)
        lines.forEach {
            if (y <= top + h - 1.5f) drawMixedText(c, it, l + 3f, y, dp, Paint.Align.LEFT)
            y += lh
        }
    }

    private fun center(
        ctx: Context?,
        c: Canvas,
        t: String,
        cx: Float,
        y: Float,
        size: Float,
        bold: Boolean = false,
        maxW: Float = 340f,
        fontId: String = "noto_serif",
        textColor: Int = 0xFF0F172A.toInt(),
        enFontId: String = "times_new_roman"
    ) {
        val dp = dualPaint(ctx, size, bold, fontId, enFontId, textColor)
        shrinkMixedToFit(dp, t, maxW, step = 0.5f, minSize = 5.5f)
        drawMixedText(c, t, cx, y, dp, Paint.Align.CENTER)
    }

    private fun dottedField(
        ctx: Context?,
        c: Canvas,
        label: String,
        value: String,
        x: Float,
        y: Float,
        maxX: Float,
        fontSize: Float = 10.5f,
        fontId: String = "noto_serif",
        enFontId: String = "times_new_roman",
        style: BookletDrawStyle
    ) {
        val lp = dualPaint(ctx, fontSize, false, fontId, enFontId, style.pal.inkPrimary)
        drawMixedText(c, label, x, y, lp, Paint.Align.LEFT)
        val lineStart = x + measureMixedText(label, lp) + 5f
        c.drawLine(lineStart, y + 3f, maxX, y + 3f, style.dottedPaint)

        val v = value.trim()
        if (v.isNotEmpty()) {
            val vp = dualPaint(ctx, fontSize, true, fontId, enFontId, style.pal.inkPrimary)
            val avail = max(20f, maxX - lineStart - 4f)
            shrinkMixedToFit(vp, v, avail, step = 0.4f, minSize = 6.5f)
            drawMixedText(c, v, lineStart + 3f, y - 0.5f, vp, Paint.Align.LEFT)
        }
    }

    private fun drawDpeLogo(
        ctx: Context?,
        c: Canvas,
        cx: Float,
        topY: Float,
        targetH: Float,
        logoId: String,
        fontId: String,
        enFontId: String = "times_new_roman",
        style: BookletDrawStyle
    ) {
        val bmp = resolveLogoBitmap(ctx, logoId)
        if (bmp != null && bmp.width > 0 && bmp.height > 0) {
            val w = (bmp.width.toFloat() / bmp.height.toFloat()) * targetH
            val dst = RectF(cx - w / 2f, topY, cx + w / 2f, topY + targetH)
            val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = if (logoId == "color") {
                    DocPreviewTheme.resolveColorAssetFilter(style.darkPreview)
                } else {
                    DocPreviewTheme.resolveLineArtFilter(style.darkPreview)
                }
            }
            c.drawBitmap(bmp, null, dst, paint)
            return
        }
        val cy = topY + targetH / 2f - 4f
        val r = 34f
        val sealStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.pal.borderStrong
            setStyle(Paint.Style.STROKE)
            strokeWidth = 1.6f
        }
        c.drawCircle(cx, cy, r, sealStroke)
        center(ctx, c, "প্রাথমিক শিক্ষা অধিদপ্তর", cx, cy + r + 12f, 8.5f, true, 160f, fontId, style.pal.inkPrimary, enFontId = enFontId)
    }

    fun renderCoverBitmap(
        ctx: Context,
        s: Student,
        st: Settings,
        showFoldGuide: Boolean = true,
        scale: Float = 2f,
        showCoverAddress: Boolean = true,
        showHeadmasterSignature: Boolean = false,
        showClassTeacherSignature: Boolean = false,
        headmasterSignatureBitmap: Bitmap? = if (showHeadmasterSignature) AdmitCardLocalStore.loadSignatureBitmap(ctx) else null,
        classTeacherSignatureBitmap: Bitmap? = if (showClassTeacherSignature) SignatureHubStore.loadClassTeacherSignatureBitmap(ctx, s.cls) else null,
        darkPreview: Boolean = false
    ): Bitmap {
        val pal = DocPreviewTheme.palette(darkPreview)
        val bmp = Bitmap.createBitmap((W * scale).toInt(), (H * scale).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(pal.paperBg)
        c.scale(scale, scale)
        cover(
            ctx = ctx,
            c = c,
            s = s,
            st = st,
            showFoldGuide = showFoldGuide,
            showCoverAddress = showCoverAddress,
            showHeadmasterSignature = showHeadmasterSignature,
            showClassTeacherSignature = showClassTeacherSignature,
            headmasterSignatureBitmap = headmasterSignatureBitmap,
            classTeacherSignatureBitmap = classTeacherSignatureBitmap,
            darkPreview = darkPreview
        )
        return bmp
    }

    fun renderMarksBitmap(
        ctx: Context,
        s: Student,
        st: Settings,
        showFoldGuide: Boolean = true,
        scale: Float = 2f,
        allStudents: List<Student> = listOf(s),
        showClassHighest: Boolean = false,
        showSummaryTable: Boolean = false,
        summaryColumns: List<ReportSummaryColumn> = ReportSummaryColumn.DEFAULT_SELECTED,
        darkPreview: Boolean = false
    ): Bitmap {
        val pal = DocPreviewTheme.palette(darkPreview)
        val bmp = Bitmap.createBitmap((W * scale).toInt(), (H * scale).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(pal.paperBg)
        c.scale(scale, scale)
        marks(ctx, c, s, st, showFoldGuide, allStudents, showClassHighest, showSummaryTable, summaryColumns, darkPreview = darkPreview)
        return bmp
    }

    fun renderBookletPageBitmap(
        ctx: Context,
        s: Student,
        st: Settings,
        pageKey: String,
        showFoldGuide: Boolean = true,
        scale: Float = 2.8f,
        showCoverAddress: Boolean = true,
        allStudents: List<Student> = listOf(s),
        showClassHighest: Boolean = false,
        showSummaryTable: Boolean = false,
        summaryColumns: List<ReportSummaryColumn> = ReportSummaryColumn.DEFAULT_SELECTED,
        showHeadmasterSignature: Boolean = false,
        showClassTeacherSignature: Boolean = false,
        headmasterSignatureBitmap: Bitmap? = if (showHeadmasterSignature) AdmitCardLocalStore.loadSignatureBitmap(ctx) else null,
        classTeacherSignatureBitmap: Bitmap? = if (showClassTeacherSignature) SignatureHubStore.loadClassTeacherSignatureBitmap(ctx, s.cls) else null,
        darkPreview: Boolean = false
    ): Bitmap {
        val baseX = when (pageKey) {
            "p1", "p3" -> FOLD_X
            else -> 0f
        }
        val baseW = when (pageKey) {
            "p1", "p2", "p3", "p4" -> FOLD_X
            else -> W.toFloat()
        }
        val maxDim = 3072f
        val clampRatio = minOf(1f, maxDim / (baseW * scale), maxDim / (H * scale))
        val effScale = (scale * clampRatio).coerceAtLeast(1f)
        val bmpW = (baseW * effScale).toInt().coerceAtLeast(1)
        val bmpH = (H * effScale).toInt().coerceAtLeast(1)
        val pal = DocPreviewTheme.palette(darkPreview)
        val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(pal.paperBg)
        c.scale(effScale, effScale)
        c.translate(-baseX, 0f)
        c.clipRect(baseX, 0f, baseX + baseW, H.toFloat())
        if (pageKey == "p1" || pageKey == "p4" || pageKey == "sheet1") {
            cover(
                ctx = ctx,
                c = c,
                s = s,
                st = st,
                showFoldGuide = showFoldGuide,
                showCoverAddress = showCoverAddress,
                showHeadmasterSignature = showHeadmasterSignature,
                showClassTeacherSignature = showClassTeacherSignature,
                headmasterSignatureBitmap = headmasterSignatureBitmap,
                classTeacherSignatureBitmap = classTeacherSignatureBitmap,
                darkPreview = darkPreview
            )
        } else {
            marks(ctx, c, s, st, showFoldGuide, allStudents, showClassHighest, showSummaryTable, summaryColumns, darkPreview = darkPreview)
        }
        return bmp
    }

    fun renderPageRegionBitmap(
        ctx: Context,
        s: Student,
        st: Settings,
        pageKey: String,
        srcLeftNorm: Float,
        srcTopNorm: Float,
        srcRightNorm: Float,
        srcBottomNorm: Float,
        scale: Float,
        showFoldGuide: Boolean = true,
        showCoverAddress: Boolean = true,
        allStudents: List<Student> = listOf(s),
        showClassHighest: Boolean = false,
        showSummaryTable: Boolean = false,
        summaryColumns: List<ReportSummaryColumn> = ReportSummaryColumn.DEFAULT_SELECTED,
        showHeadmasterSignature: Boolean = false,
        showClassTeacherSignature: Boolean = false,
        headmasterSignatureBitmap: Bitmap? = if (showHeadmasterSignature) AdmitCardLocalStore.loadSignatureBitmap(ctx) else null,
        classTeacherSignatureBitmap: Bitmap? = if (showClassTeacherSignature) SignatureHubStore.loadClassTeacherSignatureBitmap(ctx, s.cls) else null,
        darkPreview: Boolean = false
    ): Bitmap? {
        val u0 = srcLeftNorm.coerceIn(0f, 1f)
        val v0 = srcTopNorm.coerceIn(0f, 1f)
        val u1 = srcRightNorm.coerceIn(0f, 1f)
        val v1 = srcBottomNorm.coerceIn(0f, 1f)
        if (u1 - u0 < 0.01f || v1 - v0 < 0.01f) return null

        val baseX = when (pageKey) {
            "p1", "p3" -> FOLD_X
            else -> 0f
        }
        val baseW = when (pageKey) {
            "p1", "p2", "p3", "p4" -> FOLD_X
            else -> W.toFloat()
        }
        val srcX = baseX + u0 * baseW
        val srcY = v0 * H.toFloat()
        val srcW = (u1 - u0) * baseW
        val srcH = (v1 - v0) * H.toFloat()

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
        c.clipRect(baseX, 0f, baseX + baseW, H.toFloat())
        if (pageKey == "p1" || pageKey == "p4" || pageKey == "sheet1") {
            cover(
                ctx = ctx,
                c = c,
                s = s,
                st = st,
                showFoldGuide = showFoldGuide,
                showCoverAddress = showCoverAddress,
                showHeadmasterSignature = showHeadmasterSignature,
                showClassTeacherSignature = showClassTeacherSignature,
                headmasterSignatureBitmap = headmasterSignatureBitmap,
                classTeacherSignatureBitmap = classTeacherSignatureBitmap,
                darkPreview = darkPreview
            )
        } else {
            marks(ctx, c, s, st, showFoldGuide, allStudents, showClassHighest, showSummaryTable, summaryColumns, darkPreview = darkPreview)
        }
        return bmp
    }

    fun write(
        ctx: Context,
        students: List<Student>,
        st: Settings,
        out: OutputStream,
        allStudents: List<Student> = students,
        showClassHighest: Boolean = false,
        showSummaryTable: Boolean = false,
        summaryColumns: List<ReportSummaryColumn> = ReportSummaryColumn.DEFAULT_SELECTED,
        showCoverAddress: Boolean = true,
        showHeadmasterSignature: Boolean = false,
        showClassTeacherSignature: Boolean = false,
        stepOptions: BatchPdfStepOptions = BatchPdfStepOptions()
    ) {
        val hmBmp = if (showHeadmasterSignature) AdmitCardLocalStore.loadSignatureBitmap(ctx) else null
        val ctSigCache = mutableMapOf<Int, Bitmap?>()
        val doc = PdfDocument()
        try {
            var n = 1
            fun writeStudentBooklet(s: Student) {
                val ctBmp = if (showClassTeacherSignature) {
                    ctSigCache.getOrPut(s.cls) {
                        SignatureHubStore.loadClassTeacherSignatureBitmap(ctx, s.cls)
                    }
                } else {
                    null
                }
                val stepInitial = stepOptions.initialFor(s.id)
                val p1 = doc.startPage(PdfDocument.PageInfo.Builder(W, H, n++).create())
                p1.canvas.drawColor(Color.WHITE)
                cover(
                    ctx = ctx,
                    c = p1.canvas,
                    s = s,
                    st = st,
                    showFoldGuide = false,
                    showCoverAddress = showCoverAddress,
                    showHeadmasterSignature = showHeadmasterSignature,
                    showClassTeacherSignature = showClassTeacherSignature,
                    headmasterSignatureBitmap = hmBmp,
                    classTeacherSignatureBitmap = ctBmp,
                    darkPreview = false,
                    stepColorInitial = stepInitial
                )
                doc.finishPage(p1)

                val p2 = doc.startPage(PdfDocument.PageInfo.Builder(W, H, n++).create())
                p2.canvas.drawColor(Color.WHITE)
                marks(
                    ctx,
                    p2.canvas,
                    s,
                    st,
                    showFoldGuide = false,
                    allStudents = allStudents,
                    showClassHighest = showClassHighest,
                    showSummaryTable = showSummaryTable,
                    summaryColumns = summaryColumns,
                    darkPreview = false
                )
                doc.finishPage(p2)
            }

            val sepGroups = stepOptions.activeSeparatorGroups(students)
            if (sepGroups.isNotEmpty()) {
                sepGroups.forEach { (groupInfo, groupStudents) ->
                    val pSep = doc.startPage(PdfDocument.PageInfo.Builder(W, H, n++).create())
                    pSep.canvas.drawColor(Color.WHITE)
                    drawBookletSeparatorPage(ctx, pSep.canvas, groupInfo, groupStudents, st)
                    doc.finishPage(pSep)

                    // ডুপ্লেক্স প্রিন্টে পরের শিক্ষার্থীর কভার যেন এই বিভাজকের পেছনে না চলে যায়,
                    // সেজন্য বিভাজকের পেছনের পাতাটি খালি রেখে শীটের জোড় ঠিক রাখা হয়েছে।
                    val pBlank = doc.startPage(PdfDocument.PageInfo.Builder(W, H, n++).create())
                    pBlank.canvas.drawColor(Color.WHITE)
                    drawBookletDuplexBlankPage(ctx, pBlank.canvas, st)
                    doc.finishPage(pBlank)

                    groupStudents.forEach { writeStudentBooklet(it) }
                }
                stepOptions.remainingStudentsWithoutGroup(students).forEach { writeStudentBooklet(it) }
            } else {
                students.forEach { writeStudentBooklet(it) }
            }
            doc.writeTo(out)
        } finally {
            doc.close()
        }
    }

    fun printStudents(
        ctx: Context,
        students: List<Student>,
        st: Settings,
        jobName: String,
        allStudents: List<Student> = students,
        showClassHighest: Boolean = false,
        showSummaryTable: Boolean = false,
        summaryColumns: List<ReportSummaryColumn> = ReportSummaryColumn.DEFAULT_SELECTED,
        showCoverAddress: Boolean = true,
        showHeadmasterSignature: Boolean = false,
        showClassTeacherSignature: Boolean = false,
        stepOptions: BatchPdfStepOptions = BatchPdfStepOptions()
    ) {
        if (students.isEmpty()) return
        val totalPageCount = stepOptions.bookletPageCount(students)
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
                    .setPageCount(totalPageCount)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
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
                        write(
                            ctx,
                            students,
                            st,
                            fos,
                            allStudents = allStudents,
                            showClassHighest = showClassHighest,
                            showSummaryTable = showSummaryTable,
                            summaryColumns = summaryColumns,
                            showCoverAddress = showCoverAddress,
                            showHeadmasterSignature = showHeadmasterSignature,
                            showClassTeacherSignature = showClassTeacherSignature,
                            stepOptions = stepOptions
                        )
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        val attrs = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4.asLandscape())
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
        printManager.print(jobName, adapter, attrs)
    }

    private fun drawBookletSeparatorPage(
        ctx: Context?,
        c: Canvas,
        group: BatchPdfStepGroupInfo,
        groupStudents: List<Student>,
        st: Settings
    ) {
        val f = st.pdfFont
        val fe = st.pdfEnglishFont
        val cx = W / 2f
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF94A3B8.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
            pathEffect = DashPathEffect(floatArrayOf(6f, 4f), 0f)
        }
        c.drawRoundRect(RectF(28f, 28f, W - 28f, H - 28f), 14f, 14f, borderPaint)

        val schoolTitle = st.school.trim().ifBlank { "বিদ্যালয়" }
        val yearBn = bn(st.year.trim().ifBlank { "২০২৬" })
        center(ctx, c, "$schoolTitle · শিক্ষাবর্ষ $yearBn", cx, 78f, 12f, false, 680f, f, 0xFF475569.toInt(), fe)
        center(
            ctx,
            c,
            "ব্যাচ রিপোর্ট কার্ড · ধাপ বিভাজক পাতা (ডুপ্লেক্স)",
            cx,
            106f,
            15f,
            true,
            680f,
            f,
            0xFF0F172A.toInt(),
            fe
        )

        val badgeR = 46f
        val badgeCy = 194f
        val badgeStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF0F172A.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
        }
        c.drawCircle(cx, badgeCy, badgeR, badgeStroke)
        val badgeText = group.colorInitial.ifBlank { bn(group.stepNumber.toString()) }
        center(ctx, c, badgeText, cx, badgeCy + 14f, 38f, true, 80f, f, 0xFF0F172A.toInt(), fe)

        center(
            ctx,
            c,
            "ধাপ ${bn(group.stepNumber.toString())} / ${bn(group.totalSteps.toString())} · ${group.colorLabelBn}",
            cx,
            274f,
            20f,
            true,
            700f,
            f,
            0xFF0F172A.toInt(),
            fe
        )
        center(ctx, c, group.stepTitleBn, cx, 310f, 16f, true, 700f, f, 0xFF1E293B.toInt(), fe)
        if (group.conditionSummaryBn.isNotBlank()) {
            center(ctx, c, group.conditionSummaryBn, cx, 340f, 12.5f, false, 700f, f, 0xFF475569.toInt(), fe)
        }

        val countLine = "শিক্ষার্থী: ${bn(groupStudents.size.toString())} জন · শীট: ${bn(groupStudents.size.toString())}টি (${bn((groupStudents.size * 2).toString())} পৃষ্ঠা)"
        center(ctx, c, countLine, cx, 392f, 13.5f, true, 700f, f, 0xFF0F172A.toInt(), fe)

        if (group.classBreakdownBn.isNotBlank()) {
            center(ctx, c, group.classBreakdownBn, cx, 422f, 11.5f, false, 700f, f, 0xFF334155.toInt(), fe)
        }

        val first = groupStudents.firstOrNull()
        val last = groupStudents.lastOrNull()
        if (first != null && last != null) {
            val rangeText = if (groupStudents.size == 1) {
                "প্রথম/একমাত্র: ${first.name} (রোল ${bn(first.roll.toString())})"
            } else {
                "শুরু: ${first.name} (রোল ${bn(first.roll.toString())})  →  শেষ: ${last.name} (রোল ${bn(last.roll.toString())})"
            }
            center(ctx, c, rangeText, cx, 456f, 11f, false, 720f, f, 0xFF475569.toInt(), fe)
        }

        center(
            ctx,
            c,
            "পরের পাতাটি ডুপ্লেক্স প্রিন্টের জোড় ঠিক রাখতে খালি রাখা হয়েছে — তার পরের শীট থেকে এই ধাপের রিপোর্ট কার্ড শুরু হবে।",
            cx,
            536f,
            10f,
            false,
            740f,
            f,
            0xFF64748B.toInt(),
            fe
        )
    }

    private fun drawBookletDuplexBlankPage(
        ctx: Context?,
        c: Canvas,
        st: Settings
    ) {
        center(
            ctx,
            c,
            "ডুপ্লেক্স প্রিন্টের জোড় ঠিক রাখতে এই পৃষ্ঠাটি খালি রাখা হয়েছে",
            W / 2f,
            H / 2f,
            8.5f,
            false,
            520f,
            st.pdfFont,
            0xFF94A3B8.toInt(),
            st.pdfEnglishFont
        )
    }

    // ================= পাতা-১: বাইরের পাশ (বাম = ব্যাক কভার, ডান = ফ্রন্ট কভার) =================
    private fun cover(
        ctx: Context?,
        c: Canvas,
        s: Student,
        st: Settings,
        showFoldGuide: Boolean,
        showCoverAddress: Boolean = true,
        showHeadmasterSignature: Boolean = false,
        showClassTeacherSignature: Boolean = false,
        headmasterSignatureBitmap: Bitmap? = null,
        classTeacherSignatureBitmap: Bitmap? = null,
        darkPreview: Boolean = false,
        stepColorInitial: String = ""
    ) {
        val style = bookletStyle(darkPreview)
        val pal = style.pal
        val f = st.pdfFont
        val fe = st.pdfEnglishFont
        drawPanelFrames(c, showFoldGuide, style)

        // ---- বাম অর্ধেক (x: 18..409): ব্যাক কভার ----
        val bx0 = 32f
        val bCw = floatArrayOf(34f, 134f, 65f, 65f, 65f) // 363
        val bHd = listOf(
            "প্রান্তিক",
            "শ্রেণি শিক্ষকের\nসার্বিক মতামত",
            "শ্রেণি শিক্ষকের\nস্বাক্ষর",
            "প্রধান শিক্ষকের\nস্বাক্ষর",
            "অভিভাবকের\nস্বাক্ষর"
        )
        var x = bx0
        bHd.forEachIndexed { i, h ->
            cell(ctx, c, h, x, 36f, bCw[i], 30f, 8f, true, true, f, fe, style)
            x += bCw[i]
        }
        val tl = listOf("১ম\nপ্রান্তিক", "২য়\nপ্রান্তিক", "৩য়\nপ্রান্তিক")
        for (t in 1..3) {
            val y = 66f + (t - 1) * 66f
            x = bx0
            cell(ctx, c, tl[t - 1], x, y, bCw[0], 66f, 8f, true, false, f, fe, style); x += bCw[0]
            box(ctx, c, TeacherRemarkEngine.resolveTermRemark(s, t, st), x, y, bCw[1], 66f, 7.5f, f, fe, style); x += bCw[1]
            for (i in 2..4) {
                cell(ctx, c, "", x, y, bCw[i], 66f, 9f, false, false, f, fe, style)
                val sigBmp = when {
                    i == 2 && s.hasTerm(t) && showClassTeacherSignature -> classTeacherSignatureBitmap
                    i == 3 && s.hasTerm(t) && showHeadmasterSignature -> headmasterSignatureBitmap
                    else -> null
                }
                if (sigBmp != null && !sigBmp.isRecycled && sigBmp.width > 0 && sigBmp.height > 0) {
                    val padX = 5f
                    val padY = 8f
                    val boxW = (bCw[i] - padX * 2f).coerceAtLeast(10f)
                    val boxH = (66f - padY * 2f).coerceAtLeast(10f)
                    val ratio = sigBmp.width.toFloat() / sigBmp.height.toFloat()
                    var drawW = boxW
                    var drawH = drawW / ratio
                    if (drawH > boxH) {
                        drawH = boxH
                        drawW = drawH * ratio
                    }
                    val cxCell = x + bCw[i] / 2f
                    val cyCell = y + 33f
                    val dst = RectF(
                        cxCell - drawW / 2f,
                        cyCell - drawH / 2f,
                        cxCell + drawW / 2f,
                        cyCell + drawH / 2f
                    )
                    val sigPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                        colorFilter = DocPreviewTheme.resolveLineArtFilter(style.darkPreview)
                    }
                    c.drawBitmap(sigBmp, null, dst, sigPaint)
                }
                x += bCw[i]
            }
        }

        val gy = 282f
        val gw = floatArrayOf(102f, 54f, 140f) // 296
        val gx = bx0 + (363f - 296f) / 2f
        x = gx
        listOf("প্রাপ্ত নম্বর", "গ্রেড", "শিখন অর্জন").forEachIndexed { i, h ->
            cell(ctx, c, h, x, gy, gw[i], 22f, 9f, true, true, f, fe, style)
            x += gw[i]
        }
        val scale = listOf(
            Triple("৮০%-১০০%", "A", "অতি উত্তম"),
            Triple("৬০%-৭৯%", "B", "উত্তম"),
            Triple("৪০%-৫৯%", "C", "সন্তোষজনক"),
            Triple("০%-৩৯%", "D", "সহায়তা প্রয়োজন")
        )
        scale.forEachIndexed { r, (a, g, d) ->
            x = gx
            val y = gy + 22f + r * 23f
            drawCellRow(ctx, c, a, g, d, x, y, gw, f, fe, style)
        }

        val tn = st.teachers[s.cls] ?: ""
        val tm = st.teacherMobiles[s.cls] ?: ""
        dottedField(ctx, c, "শ্রেণি শিক্ষকের নাম:", tn, 32f, 438f, 240f, 9.5f, f, fe, style)
        dottedField(ctx, c, "মোবাইল নম্বর:", bn(tm), 246f, 438f, 395f, 9.5f, f, fe, style)

        val backCx = 18f + 391f / 2f
        c.drawLine(48f, 468f, 379f, 468f, style.stroke)

        val effectiveUpazila = s.upazila.ifBlank { DEFAULT_UPAZILA }
        val effectiveDistrict = s.district.ifBlank { DEFAULT_DISTRICT }
        val schoolName = st.school.ifBlank { "বিদ্যালয়ের নাম" }
        val fallbackAddr = listOf(effectiveUpazila, effectiveDistrict).filter { it.isNotBlank() }.joinToString(", ")
        val schoolAddr = st.schoolAddress.ifBlank { fallbackAddr }

        center(ctx, c, schoolName, backCx, 496f, 12.5f, true, 350f, f, pal.inkPrimary, fe)
        if (schoolAddr.isNotBlank()) {
            center(ctx, c, schoolAddr, backCx, 518f, 10f, false, 350f, f, pal.inkPrimary, fe)
        }
        val cleanStepInitial = stepColorInitial.trim()
        if (cleanStepInitial.isNotEmpty()) {
            val markColor = if (darkPreview) {
                Color.argb(145, Color.red(pal.inkMuted), Color.green(pal.inkMuted), Color.blue(pal.inkMuted))
            } else {
                Color.argb(135, 100, 116, 139)
            }
            val markPaint = dualPaint(ctx, 7.5f, true, f, fe, markColor)
            drawMixedText(c, cleanStepInitial, 396f, 564f, markPaint, Paint.Align.RIGHT)
        }

        // ---- ডান অর্ধেক (x: 433..824): ফ্রন্ট কভার ----
        val frontCx = 433f + 391f / 2f // 628.5
        val pillW = 312f
        val pillH = 44f
        val pillX = frontCx - pillW / 2f
        val pillY = 46f
        val pillOuter = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.borderStrong
            setStyle(Paint.Style.STROKE)
            strokeWidth = 1.6f
        }
        val pillInner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.borderStrong
            setStyle(Paint.Style.STROKE)
            strokeWidth = 0.6f
        }
        c.drawRoundRect(RectF(pillX, pillY, pillX + pillW, pillY + pillH), 22f, 22f, pillOuter)
        c.drawRoundRect(RectF(pillX + 3f, pillY + 3f, pillX + pillW - 3f, pillY + pillH - 3f), 19f, 19f, pillInner)
        center(ctx, c, "শিখন অগ্রগতি প্রতিবেদন", frontCx, 75f, 20f, true, 290f, f, pal.inkPrimary, fe)

        drawDpeLogo(ctx, c, frontCx, 102f, 104f, st.dpeLogo, f, fe, style)

        val schoolTitle = st.school.ifBlank { "বিদ্যালয়ের নাম" }
        val schoolPaint = dualPaint(ctx, 16.5f, true, f, fe, pal.inkPrimary)
        while (measureMixedText(schoolTitle, schoolPaint) > 354f && schoolPaint.textSize > 13.5f) {
            schoolPaint.textSize -= 0.4f
        }
        val renderedSchoolSize = schoolPaint.textSize
        val schoolLines = if (measureMixedText(schoolTitle, schoolPaint) > 354f) {
            wrapMixed(schoolTitle, schoolPaint, 354f).take(2)
        } else {
            listOf(schoolTitle)
        }
        var schoolY = 238f
        val schoolLh = renderedSchoolSize * 1.24f
        schoolLines.forEach { line ->
            drawMixedText(c, line, frontCx, schoolY, schoolPaint, Paint.Align.CENTER)
            schoolY += schoolLh
        }
        var headerBottomY = (schoolY - schoolLh) + renderedSchoolSize * 0.25f

        val coverAddress = st.schoolAddress.trim()
        if (showCoverAddress && coverAddress.isNotBlank()) {
            val addrSize = (renderedSchoolSize - 2f).coerceAtLeast(10f)
            val addrPaint = dualPaint(ctx, addrSize, false, f, fe, pal.inkSecondary)
            val addrLines = wrapMixed(coverAddress, addrPaint, 348f).take(2)
            var addrY = headerBottomY + addrSize + 6f
            val addrLh = addrSize * 1.22f
            addrLines.forEach { line ->
                drawMixedText(c, line, frontCx, addrY, addrPaint, Paint.Align.CENTER)
                addrY += addrLh
            }
            headerBottomY = (addrY - addrLh) + addrSize * 0.25f
        }

        val formY0 = max(326f, headerBottomY + 40f)
        val formDy = 33f
        dottedField(ctx, c, "শিক্ষার্থীর নাম:", s.name, 456f, formY0, 801f, 10.5f, f, fe, style)

        dottedField(ctx, c, "শ্রেণি:", classNameBn(s.cls, st), 456f, formY0 + formDy, 574f, 10.5f, f, fe, style)
        dottedField(ctx, c, "রোল/আইডি:", bn(s.roll.toString()), 582f, formY0 + formDy, 690f, 10.5f, f, fe, style)
        dottedField(ctx, c, "শিক্ষাবর্ষ:", bn(st.year), 698f, formY0 + formDy, 801f, 10.5f, f, fe, style)

        val unionText = s.union.trim()
        if (unionText.isNotBlank()) {
            dottedField(ctx, c, "গ্রাম:", s.village, 456f, formY0 + formDy * 2, 622f, 10.5f, f, fe, style)
            dottedField(ctx, c, "ইউনিয়ন:", unionText, 632f, formY0 + formDy * 2, 801f, 10.5f, f, fe, style)
        } else {
            dottedField(ctx, c, "গ্রাম:", s.village, 456f, formY0 + formDy * 2, 801f, 10.5f, f, fe, style)
        }

        dottedField(ctx, c, "উপজেলা/থানা:", effectiveUpazila, 456f, formY0 + formDy * 3, 636f, 10.5f, f, fe, style)
        dottedField(ctx, c, "জেলা:", effectiveDistrict, 646f, formY0 + formDy * 3, 801f, 10.5f, f, fe, style)

        dottedField(ctx, c, "অভিভাবকের নাম:", s.guardian, 456f, formY0 + formDy * 4, 656f, 10.5f, f, fe, style)
        dottedField(ctx, c, "মোবাইল:", bn(s.mobile), 664f, formY0 + formDy * 4, 801f, 10.5f, f, fe, style)
    }

    private fun drawCellRow(
        ctx: Context?,
        c: Canvas,
        a: String,
        g: String,
        d: String,
        x: Float,
        y: Float,
        gw: FloatArray,
        f: String,
        fe: String,
        style: BookletDrawStyle
    ) {
        cell(ctx, c, a, x, y, gw[0], 23f, 9f, false, false, f, fe, style)
        cell(ctx, c, g, x + gw[0], y, gw[1], 23f, 10f, true, false, f, fe, style)
        cell(ctx, c, d, x + gw[0] + gw[1], y, gw[2], 23f, 9f, false, false, f, fe, style)
    }

    // ================= পাতা-২: ভেতরের পাশ (বাম = ১ম+২য় ও গুণাবলি, ডান = ৩য়+চূড়ান্ত ও উপস্থিতি) =================
    private fun marks(
        ctx: Context?,
        c: Canvas,
        s: Student,
        st: Settings,
        showFoldGuide: Boolean,
        allStudents: List<Student>,
        showClassHighest: Boolean,
        showSummaryTable: Boolean,
        summaryColumns: List<ReportSummaryColumn>,
        darkPreview: Boolean = false
    ) {
        val style = bookletStyle(darkPreview)
        val pal = style.pal
        val f = st.pdfFont
        val fe = st.pdfEnglishFont
        drawPanelFrames(c, showFoldGuide, style)

        val rules = st.resultRules
        val precision = rules.markDecimalPrecision
        val classPeers = (allStudents + s).distinctBy { it.id }.filter { it.cls == s.cls }
        val activeTerms = ResultRulesEngine.activeTermsForClass(classPeers, rules, st)
            .ifEmpty { ResultRulesEngine.activeTermsForStudent(s, rules, st) }
        val eval = ResultRulesEngine.evaluateStudent(s, rules, activeTerms, settings = st)
        val rankedResult = ResultRulesEngine.rankMapForClass(classPeers, rules, settings = st)[s.id]

        val subs = subjectsFor(s.cls, s.religion, st)
        val evalSubs = ResultRulesEngine.evaluatedSubjectsFor(s, rules, st)
        val anyData = eval.hasAnyData
        val totMax = evalSubs.sumOf { it.max }
        val failColor = pal.failText
        val normalColor = pal.inkPrimary

        // উভয় ভেতরের পাতার শীর্ষে সংক্ষিপ্ত পরিচিতি (মাঝ বরাবর)
        val page2Cx = 18f + 391f / 2f
        val page3Cx = 433f + 391f / 2f
        val page2NameText = "শিক্ষার্থীর নাম: ${s.name}"
        center(ctx, c, page2NameText, page2Cx, 38f, 8.8f, true, 368f, f, pal.inkSecondary, fe)

        val specialSuffix = if (s.isSpecialNeeds && rules.specialNeedsRuleEnabled) "   ·   বিশেষ (৩৩%)" else ""
        val page3InfoText = "শ্রেণি: ${classNameBn(s.cls, st)}   ·   রোল/আইডি: ${bn(s.roll.toString())}$specialSuffix"
        center(ctx, c, page3InfoText, page3Cx, 38f, 8.8f, true, 368f, f, pal.inkSecondary, fe)

        // ---- বাম ভেতরের অর্ধেক (x: 28..399) ----
        val lx = 28f
        val sw = 125f
        val lcw = 41f // 125 + 6*41 = 371
        val ty0 = 46f
        val hdr1H = 19f
        val hdr2H = 27f
        val hdrH = hdr1H + hdr2H // 46
        val rh = if (subs.size <= 7) 31f else 27.5f
        val targetBottom = 561f

        cell(ctx, c, "বিষয় (পূর্ণমান)", lx, ty0, sw, hdrH, 8.5f, true, true, f, fe, style)
        cell(ctx, c, "১ম প্রান্তিক", lx + sw, ty0, 3 * lcw, hdr1H, 8.5f, true, true, f, fe, style)
        cell(ctx, c, "২য় প্রান্তিক", lx + sw + 3 * lcw, ty0, 3 * lcw, hdr1H, 8.5f, true, true, f, fe, style)

        val termSubHdr = listOf("ধারাবাহিক\nনম্বর", "সামষ্টিক\nনম্বর", "মোট\nনম্বর")
        for (t in 0..1) {
            for (i in 0..2) {
                cell(ctx, c, termSubHdr[i], lx + sw + (t * 3 + i) * lcw, ty0 + hdr1H, lcw, hdr2H, 7f, true, true, f, fe, style)
            }
        }

        val rowsStartY = ty0 + hdrH
        subs.forEachIndexed { i, sub ->
            val ry = rowsStartY + i * rh
            cell(ctx, c, "${sub.bn} (${bn(sub.max.toString())})", lx, ry, sw, rh, 8f, false, false, f, fe, style)
            val showAbsAsFail = ResultRulesEngine.shouldShowAbsentAsFail(s.cls, sub.key, rules, st)
            for (t in 1..2) {
                val has = s.hasSub(sub, t)
                val contAbs = s.isCompAbsent(sub.key, t, "CONT")
                val wrAbs = sub.written > 0 && s.isCompAbsent(sub.key, t, "WR")
                val subAbs = s.isSubFullyAbsent(sub, t)
                val subFailed = ResultRulesEngine.isSubjectTermDisplayFailed(s, sub, t, rules, st)
                val b = lx + sw + (t - 1) * 3 * lcw
                val contTxt = if (contAbs) "A" else if (has) fmt(s.cont(sub, t, precision), precision) else ""
                val wrTxt = if (sub.written == 0) "......" else if (wrAbs) "A" else if (has) fmt(s.wr(sub, t, precision), precision) else ""
                val rawTotTxt = if (subAbs) "A" else if (has) fmt(s.total(sub, t, precision), precision) else ""
                val totTxt = if (has) ResultRulesEngine.formatTermTotalCell(rawTotTxt, subFailed, rules) else ""

                cell(ctx, c, contTxt, b, ry, lcw, rh, 8f, contAbs && showAbsAsFail, false, f, fe, style, if (contAbs && showAbsAsFail) failColor else normalColor)
                cell(ctx, c, wrTxt, b + lcw, ry, lcw, rh, 8f, wrAbs && showAbsAsFail, false, f, fe, style, if (wrAbs && showAbsAsFail) failColor else normalColor)
                cell(
                    ctx,
                    c,
                    totTxt,
                    b + 2 * lcw,
                    ry,
                    lcw,
                    rh,
                    8.5f,
                    true,
                    false,
                    f,
                    fe,
                    style,
                    if ((subFailed && rules.showFailIndicator) || (subAbs && showAbsAsFail)) failColor else normalColor
                )
            }
        }

        // বাম মোট সারি
        val ty = rowsStartY + subs.size * rh
        val totalH = 27f
        cell(ctx, c, "সর্বমোট নম্বর (${bn(totMax.toString())})", lx, ty, sw, totalH, 8f, true, true, f, fe, style)
        for (t in 1..2) {
            val b = lx + sw + (t - 1) * 3 * lcw
            val has = ResultRulesEngine.hasEvaluatedTerm(s, t, rules, st)
            val label = if (t == 1) "১ম প্রান্তিকে মোট" else "২য় প্রান্তিকে মোট"
            cell(ctx, c, label, b, ty, 2 * lcw, totalH, 7.5f, true, true, f, fe, style)
            cell(
                ctx,
                c,
                if (has) fmt(roundMark(evalSubs.sumOf { s.total(it, t, precision) }, precision), precision) else "",
                b + 2 * lcw,
                ty,
                lcw,
                totalH,
                8.5f,
                true,
                true,
                f,
                fe,
                style
            )
        }

        // ---- নিচে বামে: ব্যক্তিগত ও সামাজিক গুণাবলি (width = 371) ----
        val marksBottom = ty + totalH
        val coreNote = ResultRulesEngine.coreSubjectsSummaryNote(s, rules, st)
        val baseSectionGap = if (coreNote != null) 26f else 20f
        val traitsMinH = 30f + 12f + 23f + 3f * 42f
        val maxLeftGap = (targetBottom - marksBottom - traitsMinH).coerceAtLeast(18f)
        val sectionGap = minOf(baseSectionGap, maxLeftGap)
        val noteBandH = (sectionGap - 7f).coerceIn(14f, 19f)
        if (coreNote != null) {
            drawCoreNoteStrip(ctx, c, coreNote, lx, marksBottom + 3f, 371f, noteBandH, f, fe, style)
        }
        val by = marksBottom + sectionGap
        val qw = floatArrayOf(50f, 189f, 44f, 44f, 44f)
        val qTop1H = 16f
        val qTop2H = 14f
        val qLegendH = qTop1H + qTop2H // 30
        val qGap = 12f
        val qMainY = by + qLegendH + qGap // 42
        val qMainHdrH = 23f
        val qRowsY = qMainY + qMainHdrH
        val qRowH = ((targetBottom - qRowsY) / 3f).coerceAtLeast(42f)

        // ১. উপরের নির্দেশনামূলক ছক (আলাদা ছক)
        cell(ctx, c, "ব্যক্তিগত ও সামাজিক গুণাবলি", lx, by, 177f, qLegendH, 8f, true, true, f, fe, style)
        cell(ctx, c, "অবস্থান", lx + 177f, by, 62f, qLegendH, 8f, true, true, f, fe, style)
        val kkgLabels = listOf("উত্তম", "সন্তোষজনক", "উন্নতি প্রয়োজন")
        val kkgCodes = listOf("ক", "খ", "গ")
        val kkgSizes = floatArrayOf(7.5f, 7.0f, 6.8f)
        for (i in 0..2) {
            val cx = lx + 239f + i * qw[2 + i]
            cell(ctx, c, kkgLabels[i], cx, by, qw[2 + i], qTop1H, kkgSizes[i], true, true, f, fe, style)
            cell(ctx, c, kkgCodes[i], cx, by + qTop1H, qw[2 + i], qTop2H, 8f, true, true, f, fe, style)
        }

        // ২. মূল গুণাবলি ছক (মাঝখানে 12pt ফাঁকা জায়গা রেখে)
        cell(ctx, c, "গুণাবলি", lx, qMainY, qw[0], qMainHdrH, 8.5f, true, true, f, fe, style)
        cell(ctx, c, "বর্ণনা", lx + qw[0], qMainY, qw[1], qMainHdrH, 8.5f, true, true, f, fe, style)
        val termShort = listOf("১ম প্রান্তিক", "২য় প্রান্তিক", "৩য় প্রান্তিক")
        for (i in 0..2) {
            val cx = lx + qw[0] + qw[1] + i * qw[2 + i]
            cell(ctx, c, termShort[i], cx, qMainY, qw[2 + i], qMainHdrH, 7.4f, true, true, f, fe, style)
        }

        val traits = listOf(
            Triple("সক্রিয়তা", "ACT", "শিক্ষকের নির্দেশনামতো পাঠ্যপুস্তকের কাজ/ওয়ার্কশিট সম্পন্ন করা; বাড়ির কাজ সময়মতো সম্পন্ন করা; জোড়ায়/দলগত কাজে কার্যকরভাবে অংশগ্রহণ করা; প্রশ্নোত্তরে অংশ নেওয়া ইত্যাদি"),
            Triple("শৃঙ্খলা", "DISC", "বিদ্যালয়ে নিয়মিত উপস্থিত থাকা; বিদ্যালয়ের সকল নিয়ম-শৃঙ্খলা মেনে চলা; পরিষ্কার-পরিচ্ছন্ন থাকা ইত্যাদি"),
            Triple("আচরণ", "COND", "শিক্ষক/বড়োদের সম্মান করা; ছোটদের স্নেহ করা; অন্যের প্রতি সমানুভূতিশীল হওয়া; সহযোগিতা করা; ভুল হলে স্বীকার করা; অন্যকে কষ্ট না দেওয়া; মিলেমিশে থাকা ইত্যাদি")
        )
        traits.forEachIndexed { r, (lab, k, d) ->
            val yy = qRowsY + r * qRowH
            var cx = lx
            cell(ctx, c, lab, cx, yy, qw[0], qRowH, 9f, true, false, f, fe, style); cx += qw[0]
            box(ctx, c, d, cx, yy, qw[1], qRowH, 9.2f, f, fe, style); cx += qw[1]
            for (t in 1..3) {
                cell(ctx, c, s.x["${k}_$t"] ?: "", cx, yy, qw[1 + t], qRowH, 10.5f, true, false, f, fe, style)
                cx += qw[1 + t]
            }
        }

        // ---- ডান ভেতরের অর্ধেক (x: 443..814) ----
        val rx = 443f
        val rW = 371f
        val pct = eval.pct

        if (!showClassHighest) {
            val rcw = rW / 6f

            cell(ctx, c, "৩য় প্রান্তিক", rx, ty0, 3 * rcw, hdr1H, 8.5f, true, true, f, fe, style)
            cell(ctx, c, "চূড়ান্ত ফলাফল", rx + 3 * rcw, ty0, 3 * rcw, hdr1H, 8.5f, true, true, f, fe, style)

            val finalSubHdr = listOf("প্রান্তিকের\nগড় নম্বর", "বিষয়\nগ্রেড", "সমন্বিত\nগ্রেড")
            for (i in 0..2) {
                cell(ctx, c, termSubHdr[i], rx + i * rcw, ty0 + hdr1H, rcw, hdr2H, 7f, true, true, f, fe, style)
                cell(ctx, c, finalSubHdr[i], rx + (3 + i) * rcw, ty0 + hdr1H, rcw, hdr2H, 7f, true, true, f, fe, style)
            }

            subs.forEachIndexed { i, sub ->
                val ry = rowsStartY + i * rh
                val showAbsAsFail = ResultRulesEngine.shouldShowAbsentAsFail(s.cls, sub.key, rules, st)
                val has3 = s.hasSub(sub, 3)
                val contAbs3 = s.isCompAbsent(sub.key, 3, "CONT")
                val wrAbs3 = sub.written > 0 && s.isCompAbsent(sub.key, 3, "WR")
                val subAbs3 = s.isSubFullyAbsent(sub, 3)
                val subFailed3 = ResultRulesEngine.isSubjectTermDisplayFailed(s, sub, 3, rules, st)
                val cont3 = if (contAbs3) "A" else if (has3) fmt(s.cont(sub, 3, precision), precision) else ""
                val wr3 = if (sub.written == 0) "......" else if (wrAbs3) "A" else if (has3) fmt(s.wr(sub, 3, precision), precision) else ""
                val rawTot3 = if (subAbs3) "A" else if (has3) fmt(s.total(sub, 3, precision), precision) else ""
                val tot3 = if (has3) ResultRulesEngine.formatTermTotalCell(rawTot3, subFailed3, rules) else ""

                cell(ctx, c, cont3, rx, ry, rcw, rh, 8f, contAbs3 && showAbsAsFail, false, f, fe, style, if (contAbs3 && showAbsAsFail) failColor else normalColor)
                cell(ctx, c, wr3, rx + rcw, ry, rcw, rh, 8f, wrAbs3 && showAbsAsFail, false, f, fe, style, if (wrAbs3 && showAbsAsFail) failColor else normalColor)
                cell(
                    ctx,
                    c,
                    tot3,
                    rx + 2 * rcw,
                    ry,
                    rcw,
                    rh,
                    8.5f,
                    true,
                    false,
                    f,
                    fe,
                    style,
                    if ((subFailed3 && rules.showFailIndicator) || (subAbs3 && showAbsAsFail)) failColor else normalColor
                )

                val a = ResultRulesEngine.subjectAvg(s, sub, activeTerms, precision)
                cell(ctx, c, if (anyData) fmt(a, precision) else "", rx + 3 * rcw, ry, rcw, rh, 8.5f, true, false, f, fe, style)
                cell(ctx, c, if (anyData) gradeOf(a / sub.max * 100) else "", rx + 4 * rcw, ry, rcw, rh, 9.5f, true, false, f, fe, style)
            }

            cell(
                ctx,
                c,
                if (anyData) "${eval.grade}\n${fmt(pct, precision)}%" else "",
                rx + 5 * rcw,
                rowsStartY,
                rcw,
                rh * subs.size,
                11.5f,
                true,
                false,
                f,
                fe,
                style
            )

            val has3Term = ResultRulesEngine.hasEvaluatedTerm(s, 3, rules, st)
            cell(ctx, c, "৩য় প্রান্তিকে মোট", rx, ty, 2 * rcw, totalH, 7.5f, true, true, f, fe, style)
            cell(
                ctx,
                c,
                if (has3Term) fmt(roundMark(evalSubs.sumOf { s.total(it, 3, precision) }, precision), precision) else "",
                rx + 2 * rcw,
                ty,
                rcw,
                totalH,
                8.5f,
                true,
                true,
                f,
                fe,
                style
            )
            cell(ctx, c, "প্রান্তিকের গড় মোট", rx + 3 * rcw, ty, rcw, totalH, 7f, true, true, f, fe, style)
            cell(
                ctx,
                c,
                if (anyData) fmt(eval.obtainedAvgTotal, precision) else "",
                rx + 4 * rcw,
                ty,
                rcw,
                totalH,
                8.5f,
                true,
                true,
                f,
                fe,
                style
            )
            cell(ctx, c, "", rx + 5 * rcw, ty, rcw, totalH, 8f, false, true, f, fe, style)
        } else {
            // 7 columns: 3 for ৩য় প্রান্তিক (49x3 = 147) + 4 for চূড়ান্ত ফলাফল (54+60+52+58 = 224) = 371
            val rw = floatArrayOf(49f, 49f, 49f, 54f, 60f, 52f, 58f)
            val rxCols = FloatArray(7).apply {
                var acc = rx
                for (i in 0..6) {
                    this[i] = acc
                    acc += rw[i]
                }
            }
            val term3W = rw[0] + rw[1] + rw[2] // 147
            val finalW = rw[3] + rw[4] + rw[5] + rw[6] // 224

            cell(ctx, c, "৩য় প্রান্তিক", rx, ty0, term3W, hdr1H, 8.5f, true, true, f, fe, style)
            cell(ctx, c, "চূড়ান্ত ফলাফল", rxCols[3], ty0, finalW, hdr1H, 8.5f, true, true, f, fe, style)

            for (i in 0..2) {
                cell(ctx, c, termSubHdr[i], rxCols[i], ty0 + hdr1H, rw[i], hdr2H, 6.8f, true, true, f, fe, style)
            }
            val finalSubHdr4 = listOf(
                "প্রান্তিকের\nগড় নম্বর",
                "সর্বোচ্চ\nগড় নম্বর",
                "বিষয়\nগ্রেড",
                "সমন্বিত\nগ্রেড"
            )
            for (i in 0..3) {
                cell(
                    ctx,
                    c,
                    finalSubHdr4[i],
                    rxCols[3 + i],
                    ty0 + hdr1H,
                    rw[3 + i],
                    hdr2H,
                    if (i == 1) 6.5f else 6.8f,
                    true,
                    true,
                    f,
                    fe,
                    style
                )
            }

            val classHighestTotal = classPeers
                .filter { peer -> activeTerms.any { ResultRulesEngine.hasEvaluatedTerm(peer, it, rules, st) } }
                .maxOfOrNull { peer ->
                    roundMark(
                        ResultRulesEngine.evaluatedSubjectsFor(peer, rules, st)
                            .sumOf { ResultRulesEngine.subjectAvg(peer, it, activeTerms, precision) },
                        precision
                    )
                }

            subs.forEachIndexed { i, sub ->
                val ry = rowsStartY + i * rh
                val showAbsAsFail = ResultRulesEngine.shouldShowAbsentAsFail(s.cls, sub.key, rules, st)
                val has3 = s.hasSub(sub, 3)
                val contAbs3 = s.isCompAbsent(sub.key, 3, "CONT")
                val wrAbs3 = sub.written > 0 && s.isCompAbsent(sub.key, 3, "WR")
                val subAbs3 = s.isSubFullyAbsent(sub, 3)
                val subFailed3 = ResultRulesEngine.isSubjectTermDisplayFailed(s, sub, 3, rules, st)
                val cont3 = if (contAbs3) "A" else if (has3) fmt(s.cont(sub, 3, precision), precision) else ""
                val wr3 = if (sub.written == 0) "......" else if (wrAbs3) "A" else if (has3) fmt(s.wr(sub, 3, precision), precision) else ""
                val rawTot3 = if (subAbs3) "A" else if (has3) fmt(s.total(sub, 3, precision), precision) else ""
                val tot3 = if (has3) ResultRulesEngine.formatTermTotalCell(rawTot3, subFailed3, rules) else ""

                cell(ctx, c, cont3, rxCols[0], ry, rw[0], rh, 7.8f, contAbs3 && showAbsAsFail, false, f, fe, style, if (contAbs3 && showAbsAsFail) failColor else normalColor)
                cell(ctx, c, wr3, rxCols[1], ry, rw[1], rh, 7.8f, wrAbs3 && showAbsAsFail, false, f, fe, style, if (wrAbs3 && showAbsAsFail) failColor else normalColor)
                cell(
                    ctx,
                    c,
                    tot3,
                    rxCols[2],
                    ry,
                    rw[2],
                    rh,
                    8.2f,
                    true,
                    false,
                    f,
                    fe,
                    style,
                    if ((subFailed3 && rules.showFailIndicator) || (subAbs3 && showAbsAsFail)) failColor else normalColor
                )

                val a = ResultRulesEngine.subjectAvg(s, sub, activeTerms, precision)
                val classMaxSub = classPeers
                    .filter { peer -> activeTerms.any { peer.hasSub(sub, it) } }
                    .maxOfOrNull { peer -> ResultRulesEngine.subjectAvg(peer, sub, activeTerms, precision) }

                cell(ctx, c, if (anyData) fmt(a, precision) else "", rxCols[3], ry, rw[3], rh, 8.2f, true, false, f, fe, style)
                cell(ctx, c, if (classMaxSub != null) fmt(classMaxSub, precision) else "", rxCols[4], ry, rw[4], rh, 8.2f, true, false, f, fe, style)
                cell(ctx, c, if (anyData) gradeOf(a / sub.max * 100) else "", rxCols[5], ry, rw[5], rh, 9f, true, false, f, fe, style)
            }

            cell(
                ctx,
                c,
                if (anyData) "${eval.grade}\n${fmt(pct, precision)}%" else "",
                rxCols[6],
                rowsStartY,
                rw[6],
                rh * subs.size,
                11f,
                true,
                false,
                f,
                fe,
                style
            )

            val has3Term = ResultRulesEngine.hasEvaluatedTerm(s, 3, rules, st)
            cell(ctx, c, "৩য় প্রান্তিকে মোট", rxCols[0], ty, rw[0] + rw[1], totalH, 7.2f, true, true, f, fe, style)
            cell(
                ctx,
                c,
                if (has3Term) fmt(roundMark(evalSubs.sumOf { s.total(it, 3, precision) }, precision), precision) else "",
                rxCols[2],
                ty,
                rw[2],
                totalH,
                8.2f,
                true,
                true,
                f,
                fe,
                style
            )
            cell(
                ctx,
                c,
                if (anyData) "গড় মোট\n${fmt(eval.obtainedAvgTotal, precision)}" else "গড় মোট",
                rxCols[3],
                ty,
                rw[3],
                totalH,
                6.8f,
                true,
                true,
                f,
                fe,
                style
            )
            cell(
                ctx,
                c,
                if (classHighestTotal != null) "সর্বোচ্চ মোট\n${fmt(classHighestTotal, precision)}" else "সর্বোচ্চ মোট",
                rxCols[4],
                ty,
                rw[4],
                totalH,
                6.6f,
                true,
                true,
                f,
                fe,
                style
            )
            cell(ctx, c, "", rxCols[5], ty, rw[5] + rw[6], totalH, 7f, false, true, f, fe, style)
        }

        // ---- নিচে ডানে: ঐচ্ছিক ফলাফল সারাংশ টেবিল + উপস্থিতি ----
        val termPfNote = if (rules.showTermPassFailInReportCard && anyData) {
            val breakdown = ResultRulesEngine.termPassFailBreakdown(s, rules, activeTerms, st)
            if (breakdown.isNotEmpty()) {
                "প্রান্তিক পাশ/ফেল: " + ResultRulesEngine.formatTermPassFailLine(
                    breakdown = breakdown,
                    format = rules.termPassFailFormat,
                    useBengaliDigits = true
                )
            } else {
                null
            }
        } else {
            null
        }
        var rightOffsetAfterMarks = 3f
        if (coreNote != null) {
            drawCoreNoteStrip(ctx, c, coreNote, rx, marksBottom + rightOffsetAfterMarks, rW, noteBandH, f, fe, style)
            rightOffsetAfterMarks += noteBandH + 3f
        }
        if (termPfNote != null) {
            val termPfBandH = if (coreNote != null) 15.5f else 17.5f
            drawCoreNoteStrip(ctx, c, termPfNote, rx, marksBottom + rightOffsetAfterMarks, rW, termPfBandH, f, fe, style)
            rightOffsetAfterMarks += termPfBandH + 3f
        }
        val hasRightNote = coreNote != null || termPfNote != null
        val activeSummaryCols = if (showSummaryTable) summaryColumns.distinct() else emptyList()
        val aw = floatArrayOf(125f, 82f, 82f, 82f)

        val attStartY: Float
        val attTopH: Float
        val attSubH: Float
        val attRowsStartY: Float
        val attRowH: Float

        if (activeSummaryCols.isNotEmpty()) {
            val summaryTopGap = if (hasRightNote) (rightOffsetAfterMarks + 2f) else 14f
            val summaryGap = if (hasRightNote) 9f else 14f
            val summaryY = marksBottom + summaryTopGap
            val sumHdrH = 25f
            val sumValH = 22f

            val totalWeight = activeSummaryCols.sumOf { it.tableWeight.toDouble() }.toFloat().coerceAtLeast(1f)
            val useCompactHeaders = activeSummaryCols.size >= 4
            val hdrFontSize = when (activeSummaryCols.size) {
                1, 2, 3 -> 7.8f
                4 -> 7.2f
                else -> 6.6f
            }
            val valFontSize = when (activeSummaryCols.size) {
                1, 2, 3 -> 9.2f
                4 -> 8.6f
                else -> 8.0f
            }

            val totalAvgObtained = eval.obtainedAvgTotal
            val meritRankLabel = rankedResult?.takeIf { anyData && it.rank > 0 }?.let { r ->
                val base = bn(r.rank.toString())
                if (r.isJointRank) "$base (যৌথ)" else base
            } ?: ""
            val attendanceAvgPct = eval.attendancePct

            var sx = rx
            activeSummaryCols.forEachIndexed { idx, col ->
                val colW = if (idx == activeSummaryCols.lastIndex) {
                    (rx + rW) - sx
                } else {
                    rW * (col.tableWeight / totalWeight)
                }
                val hdrLabel = if (useCompactHeaders) col.compactHeaderBn else col.headerBn
                val valueLabel = when (col) {
                    ReportSummaryColumn.PERCENTAGE -> if (anyData) "${fmt(pct, precision)}%" else ""
                    ReportSummaryColumn.GRADE_POSITION -> if (anyData) gradeLabelBn(eval.grade) else ""
                    ReportSummaryColumn.MERIT_RANK -> meritRankLabel
                    ReportSummaryColumn.OVERALL_GRADE -> if (anyData) eval.grade else ""
                    ReportSummaryColumn.ATTENDANCE_RATE -> attendanceAvgPct?.let { "${fmt(it, precision)}%" } ?: ""
                    ReportSummaryColumn.TOTAL_AVERAGE -> if (anyData) "${fmt(totalAvgObtained, precision)} / ${bn(totMax.toString())}" else ""
                    ReportSummaryColumn.PROMOTION_STATUS -> if (!anyData) "" else if (eval.isPromoted) "উত্তীর্ণ" else "অনুত্তীর্ণ"
                }
                val valColor = if (col == ReportSummaryColumn.PROMOTION_STATUS && anyData && !eval.isPromoted) {
                    failColor
                } else {
                    normalColor
                }
                cell(ctx, c, hdrLabel, sx, summaryY, colW, sumHdrH, hdrFontSize, true, true, f, fe, style)
                cell(ctx, c, valueLabel, sx, summaryY + sumHdrH, colW, sumValH, valFontSize, true, false, f, fe, style, valColor)
                sx += colW
            }

            attStartY = summaryY + sumHdrH + sumValH + summaryGap
            attTopH = 21f
            attSubH = 24f
            attRowsStartY = attStartY + attTopH + attSubH
            attRowH = ((targetBottom - attRowsStartY) / 3f).coerceAtLeast(24f)
        } else {
            attStartY = if (termPfNote != null) max(by, marksBottom + rightOffsetAfterMarks + 2f) else by
            attTopH = 28f
            attSubH = 34f
            attRowsStartY = attStartY + attTopH + attSubH
            attRowH = ((targetBottom - attRowsStartY) / 3f).coerceAtLeast(42f)
        }

        cell(ctx, c, "উপস্থিতি", rx, attStartY, rW, attTopH, if (activeSummaryCols.isNotEmpty()) 9f else 9.5f, true, true, f, fe, style)
        var ax = rx
        listOf("বিবরণ", "১ম প্রান্তিক", "২য় প্রান্তিক", "৩য় প্রান্তিক").forEachIndexed { i, h ->
            cell(ctx, c, h, ax, attStartY + attTopH, aw[i], attSubH, if (activeSummaryCols.isNotEmpty()) 8f else 8.5f, true, true, f, fe, style)
            ax += aw[i]
        }

        val attLabels = listOf("মোট কার্যদিবস", "শিক্ষার্থীর উপস্থিতি", "উপস্থিতির হার")
        attLabels.forEachIndexed { r, lab ->
            val yy = attRowsStartY + r * attRowH
            ax = rx
            cell(ctx, c, lab, ax, yy, aw[0], attRowH, 8.5f, true, false, f, fe, style)
            ax += aw[0]
            for (t in 1..3) {
                val d = s.x["DAYS_$t"]?.let { fromBn(it).toDoubleOrNull() }
                val p = s.x["PRES_$t"]?.let { fromBn(it).toDoubleOrNull() }
                val txt = when (r) {
                    0 -> d?.let { fmt(it, precision) } ?: ""
                    1 -> p?.let { fmt(it, precision) } ?: ""
                    else -> if (d != null && p != null && d > 0) "${fmt(p / d * 100, precision)}%" else ""
                }
                cell(ctx, c, txt, ax, yy, aw[t], attRowH, 9.2f, r == 2, false, f, fe, style)
                ax += aw[t]
            }
        }
    }

    private fun drawCoreNoteStrip(
        ctx: Context?,
        c: Canvas,
        text: String,
        l: Float,
        top: Float,
        w: Float,
        h: Float,
        fontId: String,
        enFontId: String,
        style: BookletDrawStyle
    ) {
        if (text.isBlank()) return
        val pal = style.pal
        val bgPaint = Paint().apply {
            color = pal.subHeaderFill
            setStyle(Paint.Style.FILL)
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.borderMedium
            setStyle(Paint.Style.STROKE)
            strokeWidth = 0.55f
        }
        val rect = RectF(l, top, l + w, top + h)
        c.drawRoundRect(rect, 3f, 3f, bgPaint)
        c.drawRoundRect(rect, 3f, 3f, borderPaint)

        val dp = dualPaint(ctx, 7.0f, false, fontId, enFontId, pal.inkSecondary)
        val availW = (w - 8f).coerceAtLeast(24f)
        val availH = (h - 2.5f).coerceAtLeast(10f)
        var lines = wrapMixed(text, dp, availW)
        while (lines.size * (dp.textSize * 1.18f) > availH && dp.textSize > 4.6f) {
            dp.textSize -= 0.2f
            lines = wrapMixed(text, dp, availW)
        }
        val lh = dp.textSize * 1.18f
        val totalTextH = lines.size * lh
        var y = top + (h - totalTextH) / 2f + dp.textSize * 0.88f
        lines.forEach { line ->
            drawMixedText(c, line, l + 4f, y, dp, Paint.Align.LEFT)
            y += lh
        }
    }
}
