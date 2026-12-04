package com.kgps.result

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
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
import kotlin.math.min

/**
 * একক প্রান্তিক (১ম / ২য় / ৩য় প্রান্তিক) A4 Portrait শিখন অগ্রগতি প্রতিবেদন জেনারেটর।
 * অ্যাপের বিদ্যমান নম্বর ব্যবস্থাপনা (ধারাবাহিক + সামষ্টিক, পূর্ণমান ও মূল্যায়ন নিয়ম) অক্ষুণ্ণ রেখে
 * প্রতিটি প্রান্তিকের জন্য পৃথক ১-পাতার আনুষ্ঠানিক প্রতিবেদন তৈরি করে।
 */
object SingleTermReportPdfGen {
    const val W = 595
    const val H = 842

    private const val INK_DARK = 0xFF0F172A.toInt()
    private const val INK_MUTED = 0xFF1E293B.toInt()
    private const val INK_FAIL = 0xFFB91C1C.toInt()
    private const val HEADER_FILL = 0xFFE2E8F0.toInt()
    private const val TOTAL_FILL = 0xFFF1F5F9.toInt()
    private const val BANNER_FILL = 0xFFF8FAFC.toInt()

    data class SubjectTermRowData(
        val serialNo: Int,
        val subject: Sub,
        val fullMarks: Int,
        val continuousText: String,
        val summativeText: String,
        val totalText: String,
        val classHighestText: String,
        val contAbsent: Boolean,
        val summativeAbsent: Boolean,
        val totalFailedOrAbsent: Boolean
    )

    data class SingleTermSummaryData(
        val term: Int,
        val rows: List<SubjectTermRowData>,
        val totalFullMarks: Int,
        val hasTermData: Boolean,
        val totalContinuousText: String,
        val totalSummativeText: String,
        val totalObtainedText: String,
        val totalClassHighestText: String,
        val percentageText: String,
        val gradePositionText: String,
        val meritRankText: String
    )

    fun computeTermSummary(
        student: Student,
        term: Int,
        settings: Settings,
        allStudents: List<Student>
    ): SingleTermSummaryData {
        val safeTerm = term.coerceIn(1, 3)
        val rules = settings.resultRules
        val subs = subjectsFor(student.cls, student.religion, settings)
        val classPeers = allStudents
            .filter { it.cls == student.cls }
            .ifEmpty { listOf(student) }
            .let { peers -> if (peers.any { it.id == student.id }) peers else peers + student }

        val rankMap = ResultRulesEngine.rankMapForClass(classPeers, rules, scopedTerm = safeTerm)
        val ranked = rankMap[student.id]
        val eval = ranked?.eval ?: ResultRulesEngine.evaluateStudent(
            student = student,
            rules = rules,
            classActiveTerms = listOf(safeTerm),
            scopedTerm = safeTerm
        )

        val rows = subs.mapIndexed { idx, sub ->
            val hasSub = student.hasSub(sub, safeTerm)
            val contAbs = student.isCompAbsent(sub.key, safeTerm, "CONT")
            val wrAbs = sub.written > 0 && student.isCompAbsent(sub.key, safeTerm, "WR")
            val subAbs = student.isSubFullyAbsent(sub, safeTerm)
            val subFailed = ResultRulesEngine.isSubjectTermFailed(student, sub, safeTerm, rules)

            val contText = when {
                contAbs -> "A"
                hasSub -> fmt(student.cont(sub, safeTerm))
                else -> ""
            }
            val wrText = when {
                sub.written == 0 -> "......"
                wrAbs -> "A"
                hasSub -> fmt(student.wr(sub, safeTerm))
                else -> ""
            }
            val rawTot = when {
                subAbs -> "A"
                hasSub -> fmt(student.total(sub, safeTerm))
                else -> ""
            }
            val totText = if (hasSub) {
                ResultRulesEngine.formatTermTotalCell(rawTot, subFailed, rules)
            } else {
                ""
            }
            val classHighestSub = classPeers
                .filter { it.hasSub(sub, safeTerm) }
                .maxOfOrNull { it.total(sub, safeTerm) }

            SubjectTermRowData(
                serialNo = idx + 1,
                subject = sub,
                fullMarks = sub.max,
                continuousText = contText,
                summativeText = wrText,
                totalText = totText,
                classHighestText = classHighestSub?.let { fmt(it) }.orEmpty(),
                contAbsent = contAbs,
                summativeAbsent = wrAbs,
                totalFailedOrAbsent = (subFailed && rules.showFailIndicator) || subAbs
            )
        }

        val totMax = subs.sumOf { it.max }
        val hasTermData = student.hasTerm(safeTerm)
        val totalContText = if (hasTermData) fmt(subs.sumOf { student.cont(it, safeTerm) }) else ""
        val totalWrText = if (hasTermData) fmt(subs.sumOf { if (it.written > 0) student.wr(it, safeTerm) else 0.0 }) else ""
        val totalObtText = if (hasTermData) fmt(subs.sumOf { student.total(it, safeTerm) }) else ""
        val classHighestTotal = classPeers
            .filter { it.hasTerm(safeTerm) }
            .maxOfOrNull { peer ->
                subjectsFor(peer.cls, peer.religion, settings).sumOf { peer.total(it, safeTerm) }
            }

        val pctText = if (eval.hasAnyData) "${fmt(eval.pct)}%" else ""
        val posLabel = if (eval.hasAnyData) gradeLabelBn(eval.grade) else ""
        val meritLabel = ranked?.takeIf { eval.hasAnyData && it.rank > 0 }?.let { r ->
            val base = bn(r.rank.toString())
            if (r.isJointRank) "$base (যৌথ)" else base
        }.orEmpty()

        return SingleTermSummaryData(
            term = safeTerm,
            rows = rows,
            totalFullMarks = totMax,
            hasTermData = hasTermData,
            totalContinuousText = totalContText,
            totalSummativeText = totalWrText,
            totalObtainedText = totalObtText,
            totalClassHighestText = classHighestTotal?.let { fmt(it) }.orEmpty(),
            percentageText = pctText,
            gradePositionText = posLabel,
            meritRankText = meritLabel
        )
    }

    fun renderPageBitmap(
        ctx: Context,
        student: Student,
        st: Settings,
        term: Int = 1,
        allStudents: List<Student> = listOf(student),
        establishedYear: String = "",
        showHeadmasterSignature: Boolean = true,
        signatureBitmap: Bitmap? = AdmitCardLocalStore.loadSignatureBitmap(ctx),
        scale: Float = 2.4f
    ): Bitmap {
        val bmp = Bitmap.createBitmap(
            (W * scale).toInt(),
            (H * scale).toInt(),
            Bitmap.Config.ARGB_8888
        )
        val c = Canvas(bmp)
        c.drawColor(Color.WHITE)
        c.scale(scale, scale)
        drawSingleTermPage(
            ctx = ctx,
            c = c,
            student = student,
            st = st,
            term = term,
            allStudents = allStudents,
            establishedYear = establishedYear,
            showHeadmasterSignature = showHeadmasterSignature,
            signatureBitmap = signatureBitmap
        )
        return bmp
    }

    fun renderRegionBitmap(
        ctx: Context,
        student: Student,
        st: Settings,
        term: Int = 1,
        allStudents: List<Student> = listOf(student),
        establishedYear: String = "",
        showHeadmasterSignature: Boolean = true,
        signatureBitmap: Bitmap? = AdmitCardLocalStore.loadSignatureBitmap(ctx),
        srcLeftNorm: Float,
        srcTopNorm: Float,
        srcRightNorm: Float,
        srcBottomNorm: Float,
        scale: Float
    ): Bitmap? {
        val u0 = srcLeftNorm.coerceIn(0f, 1f)
        val v0 = srcTopNorm.coerceIn(0f, 1f)
        val u1 = srcRightNorm.coerceIn(0f, 1f)
        val v1 = srcBottomNorm.coerceIn(0f, 1f)
        if (u1 - u0 < 0.01f || v1 - v0 < 0.01f) return null

        val srcX = u0 * W.toFloat()
        val srcY = v0 * H.toFloat()
        val srcW = (u1 - u0) * W.toFloat()
        val srcH = (v1 - v0) * H.toFloat()

        val rawW = (srcW * scale).toInt().coerceAtLeast(1)
        val rawH = (srcH * scale).toInt().coerceAtLeast(1)
        val maxDim = 3072f
        val clampRatio = minOf(1f, maxDim / rawW.toFloat(), maxDim / rawH.toFloat())
        val effScale = (scale * clampRatio).coerceAtLeast(1f)

        val bmpW = (srcW * effScale).toInt().coerceAtLeast(1)
        val bmpH = (srcH * effScale).toInt().coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.WHITE)
        c.scale(effScale, effScale)
        c.translate(-srcX, -srcY)
        drawSingleTermPage(
            ctx = ctx,
            c = c,
            student = student,
            st = st,
            term = term,
            allStudents = allStudents,
            establishedYear = establishedYear,
            showHeadmasterSignature = showHeadmasterSignature,
            signatureBitmap = signatureBitmap
        )
        return bmp
    }

    fun write(
        ctx: Context,
        students: List<Student>,
        st: Settings,
        out: OutputStream,
        term: Int = 1,
        allStudents: List<Student> = students,
        establishedYear: String = "",
        showHeadmasterSignature: Boolean = true,
        signatureBitmap: Bitmap? = AdmitCardLocalStore.loadSignatureBitmap(ctx)
    ) {
        if (students.isEmpty()) return
        val doc = PdfDocument()
        try {
            students.forEachIndexed { idx, s ->
                val page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, idx + 1).create())
                page.canvas.drawColor(Color.WHITE)
                drawSingleTermPage(
                    ctx = ctx,
                    c = page.canvas,
                    student = s,
                    st = st,
                    term = term,
                    allStudents = allStudents,
                    establishedYear = establishedYear,
                    showHeadmasterSignature = showHeadmasterSignature,
                    signatureBitmap = signatureBitmap
                )
                doc.finishPage(page)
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
        term: Int = 1,
        allStudents: List<Student> = students,
        establishedYear: String = "",
        showHeadmasterSignature: Boolean = true,
        signatureBitmap: Bitmap? = AdmitCardLocalStore.loadSignatureBitmap(ctx)
    ) {
        if (students.isEmpty()) return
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
                    .setPageCount(students.size)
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
                        write(
                            ctx = ctx,
                            students = students,
                            st = st,
                            out = out,
                            term = term,
                            allStudents = allStudents,
                            establishedYear = establishedYear,
                            showHeadmasterSignature = showHeadmasterSignature,
                            signatureBitmap = signatureBitmap
                        )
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

    internal fun drawSingleTermPage(
        ctx: Context?,
        c: Canvas,
        student: Student,
        st: Settings,
        term: Int = 1,
        allStudents: List<Student> = listOf(student),
        establishedYear: String = "",
        showHeadmasterSignature: Boolean = true,
        signatureBitmap: Bitmap? = null
    ) {
        val safeTerm = term.coerceIn(1, 3)
        val f = st.pdfFont.ifBlank { "noto_serif" }
        val fe = st.pdfEnglishFont.ifBlank { "times_new_roman" }
        val summary = computeTermSummary(student, safeTerm, st, allStudents)

        // ১. চিরায়ত অলঙ্কৃত পোর্ট্রেট বর্ডার ফ্রেম
        drawOrnamentalPortraitFrame(c, RectF(20f, 20f, W - 20f, H - 20f))

        val leftX = 42f
        val rightX = W - 42f
        val contentW = rightX - leftX // 511pt
        val cx = W / 2f

        // ২. শীর্ষ সরকারি ও বিদ্যালয়ের শিরোনাম
        drawCenterText(ctx, c, "গণপ্রজাতন্ত্রী বাংলাদেশ সরকার", cx, 53f, 9.2f, false, 360f, f, fe, INK_MUTED)
        drawCenterText(ctx, c, "প্রাথমিক শিক্ষা অধিদপ্তর", cx, 66.5f, 9.2f, false, 360f, f, fe, INK_MUTED)
        drawCenterText(ctx, c, "প্রাথমিক ও গণশিক্ষা মন্ত্রণালয়", cx, 80f, 9.2f, false, 360f, f, fe, INK_MUTED)

        val schoolName = st.school.trim().ifBlank { "সরকারি প্রাথমিক বিদ্যালয়" }
        drawCenterText(ctx, c, schoolName, cx, 102f, 16.2f, true, contentW - 12f, f, fe, INK_DARK)

        val fallbackAddr = buildString {
            val u = student.upazila.trim().ifBlank { DEFAULT_UPAZILA }
            val d = student.district.trim().ifBlank { DEFAULT_DISTRICT }
            append(u)
            if (d.isNotBlank()) append(", ").append(d)
        }
        val addressLine = st.schoolAddress.trim().ifBlank { fallbackAddr }
        val estd = establishedYear.trim()
        val subHeaderLine = when {
            addressLine.isNotBlank() && estd.isNotBlank() -> "$addressLine  ·  স্থাপিত: ${bn(estd)}"
            estd.isNotBlank() -> "স্থাপিত: ${bn(estd)}"
            else -> addressLine
        }
        if (subHeaderLine.isNotBlank()) {
            drawCenterText(ctx, c, subHeaderLine, cx, 118.5f, 9.0f, false, contentW - 24f, f, fe, INK_MUTED)
        }

        // ৩. মাঝখানে প্রান্তিক মূল্যায়নের ক্যাপসুল ব্যানার ও ডানে গ্রেড স্কেল সারণি
        val bannerW = 192f
        val bannerLeft = cx - bannerW / 2f
        val bannerTop = 138f
        val bannerH = 44f
        val bannerRect = RectF(bannerLeft, bannerTop, bannerLeft + bannerW, bannerTop + bannerH)
        val bannerFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BANNER_FILL
            style = Paint.Style.FILL
        }
        val bannerStrokeOuter = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_DARK
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
        }
        val bannerStrokeInner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_DARK
            style = Paint.Style.STROKE
            strokeWidth = 0.55f
        }
        c.drawRoundRect(bannerRect, 22f, 22f, bannerFillPaint)
        c.drawRoundRect(bannerRect, 22f, 22f, bannerStrokeOuter)
        val innerBanner = RectF(bannerRect.left + 2.4f, bannerRect.top + 2.4f, bannerRect.right - 2.4f, bannerRect.bottom - 2.4f)
        c.drawRoundRect(innerBanner, 20f, 20f, bannerStrokeInner)

        drawCenterText(
            ctx,
            c,
            "${termNameBn(safeTerm)} মূল্যায়নের",
            cx,
            bannerTop + 17.5f,
            10.8f,
            true,
            bannerW - 18f,
            f,
            fe,
            INK_DARK
        )
        drawCenterText(
            ctx,
            c,
            "শিখন অগ্রগতি প্রতিবেদন",
            cx,
            bannerTop + 34.5f,
            11.4f,
            true,
            bannerW - 18f,
            f,
            fe,
            INK_DARK
        )

        // ডান পাশের অবস্থানগত মান নির্দেশিকা বক্স
        val legendW = 148f
        val legendX = rightX - legendW
        val legendY = 130f
        val lCols = floatArrayOf(24f, 56f, 68f)
        val lHdrH = 14.5f
        val lRowH = 12.2f
        drawCell(ctx, c, "ক্র.নং", legendX, legendY, lCols[0], lHdrH, 6.2f, true, HEADER_FILL, f, fe)
        drawCell(ctx, c, "শতকরা নম্বর", legendX + lCols[0], legendY, lCols[1], lHdrH, 6.2f, true, HEADER_FILL, f, fe)
        drawCell(ctx, c, "অবস্থানগত মান", legendX + lCols[0] + lCols[1], legendY, lCols[2], lHdrH, 6.2f, true, HEADER_FILL, f, fe)

        val legendRows = listOf(
            Triple("১", "৮০-১০০%", "অতি উত্তম"),
            Triple("২", "৬০-৭৯%", "উত্তম"),
            Triple("৩", "৪০-৫৯%", "সন্তোষজনক"),
            Triple("৪", "০-৩৯%", "সহায়তা প্রয়োজন")
        )
        legendRows.forEachIndexed { idx, (sl, range, pos) ->
            val ry = legendY + lHdrH + idx * lRowH
            drawCell(ctx, c, sl, legendX, ry, lCols[0], lRowH, 6.2f, false, null, f, fe)
            drawCell(ctx, c, range, legendX + lCols[0], ry, lCols[1], lRowH, 6.2f, false, null, f, fe)
            drawCell(ctx, c, pos, legendX + lCols[0] + lCols[1], ry, lCols[2], lRowH, 6.2f, false, null, f, fe)
        }

        // ৪. শিক্ষার্থীর তথ্য সারি (নাম, শ্রেণি, রোল নম্বর, শিক্ষাবর্ষ)
        val infoY = 216f
        val yearText = bn(st.year.trim().ifBlank { "২০২৬" })
        val rollText = bn(student.roll.toString().padStart(2, '0'))
        val classText = classNameBn(student.cls, st)

        val yearLabel = "শিক্ষাবর্ষ: $yearText"
        val rollLabel = "রোল নম্বর: $rollText"
        val classLabel = "শ্রেণি: $classText"

        val metaPaint = PdfGen.dualPaint(ctx, 9.8f, true, f, fe, INK_DARK)
        val yearW = PdfGen.measureMixedText(yearLabel, metaPaint)
        val rollW = PdfGen.measureMixedText(rollLabel, metaPaint)
        val classW = PdfGen.measureMixedText(classLabel, metaPaint)

        val yearX = rightX - yearW
        val rollX = yearX - 14f - rollW
        val classX = rollX - 14f - classW

        PdfGen.drawMixedText(c, classLabel, classX, infoY, metaPaint, Paint.Align.LEFT)
        PdfGen.drawMixedText(c, rollLabel, rollX, infoY, metaPaint, Paint.Align.LEFT)
        PdfGen.drawMixedText(c, yearLabel, yearX, infoY, metaPaint, Paint.Align.LEFT)

        val nameLabelPaint = PdfGen.dualPaint(ctx, 9.8f, true, f, fe, INK_DARK)
        val namePrefix = "শিক্ষার্থীর নাম: "
        val prefixW = PdfGen.measureMixedText(namePrefix, nameLabelPaint)
        PdfGen.drawMixedText(c, namePrefix, leftX, infoY, nameLabelPaint, Paint.Align.LEFT)
        val nameVal = student.name.trim().ifBlank { "........................" }
        val namePaint = PdfGen.dualPaint(ctx, 10.0f, true, f, fe, INK_DARK)
        val maxNameW = max(60f, classX - (leftX + prefixW) - 10f)
        PdfGen.shrinkMixedToFit(namePaint, nameVal, maxNameW, step = 0.3f, minSize = 6.5f)
        PdfGen.drawMixedText(c, nameVal, leftX + prefixW, infoY, namePaint, Paint.Align.LEFT)

        val infoRulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_DARK
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        }
        c.drawLine(leftX, infoY + 6f, rightX, infoY + 6f, infoRulePaint)

        // ৫. মূল নম্বর সারণি ও জলছাপ (Watermark)
        val tableTop = 234f
        val hdrH = 42f
        val rowCount = summary.rows.size.coerceAtLeast(1)
        val rowH = (320f / rowCount).coerceIn(32f, 44f)
        val totalRowH = 29f
        val bodyHeight = rowCount * rowH
        val tableBottom = tableTop + hdrH + bodyHeight + totalRowH

        // জলছাপ লোগো মূল নম্বর সারণির মাঝখানে হালকা আকারে
        PdfGen.resolveLogoBitmap(ctx, st.dpeLogo)?.let { logoBmp ->
            if (logoBmp.width > 0 && logoBmp.height > 0) {
                val wmH = min(168f, bodyHeight * 0.62f)
                val wmW = (logoBmp.width.toFloat() / logoBmp.height.toFloat()) * wmH
                val wmCy = tableTop + hdrH + bodyHeight / 2f
                val wmRect = RectF(cx - wmW / 2f, wmCy - wmH / 2f, cx + wmW / 2f, wmCy + wmH / 2f)
                val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    alpha = 26
                }
                c.drawBitmap(logoBmp, null, wmRect, wmPaint)
            }
        }

        // কলাম প্রস্থ (মোট = 511pt)
        val colW = floatArrayOf(38f, 143f, 56f, 72f, 72f, 66f, 64f)
        val colX = FloatArray(colW.size).apply {
            var acc = leftX
            for (i in colW.indices) {
                this[i] = acc
                acc += colW[i]
            }
        }

        val headers = listOf(
            "ক্রমিক\nনং",
            "বিষয়",
            "পূর্ণমান",
            "ধারাবাহিক\nমূল্যায়নে\nপ্রাপ্ত নম্বর",
            "সামষ্টিক\nমূল্যায়নে\nপ্রাপ্ত নম্বর",
            "মোট প্রাপ্ত\nনম্বর",
            "সর্বোচ্চ\nনম্বর"
        )
        headers.forEachIndexed { idx, hText ->
            drawCell(
                ctx = ctx,
                c = c,
                text = hText,
                l = colX[idx],
                top = tableTop,
                w = colW[idx],
                h = hdrH,
                size = 8.1f,
                bold = true,
                fillColor = HEADER_FILL,
                fontId = f,
                enFontId = fe
            )
        }

        // বিষয়ভিত্তিক সারি
        summary.rows.forEachIndexed { idx, row ->
            val ry = tableTop + hdrH + idx * rowH
            drawCell(ctx, c, bn(row.serialNo.toString()), colX[0], ry, colW[0], rowH, 9.2f, false, null, f, fe)
            drawWrappedLeftCell(ctx, c, row.subject.bn, colX[1], ry, colW[1], rowH, 9.0f, true, f, fe)
            drawCell(ctx, c, bn(row.fullMarks.toString()), colX[2], ry, colW[2], rowH, 9.2f, false, null, f, fe)
            drawCell(
                ctx, c, row.continuousText, colX[3], ry, colW[3], rowH, 9.2f,
                row.contAbsent, null, f, fe,
                textColor = if (row.contAbsent) INK_FAIL else INK_DARK
            )
            drawCell(
                ctx, c, row.summativeText, colX[4], ry, colW[4], rowH, 9.2f,
                row.summativeAbsent, null, f, fe,
                textColor = if (row.summativeAbsent) INK_FAIL else INK_DARK
            )
            drawCell(
                ctx, c, row.totalText, colX[5], ry, colW[5], rowH, 9.5f,
                true, null, f, fe,
                textColor = if (row.totalFailedOrAbsent) INK_FAIL else INK_DARK
            )
            drawCell(ctx, c, row.classHighestText, colX[6], ry, colW[6], rowH, 9.2f, false, null, f, fe)
        }

        // সর্বমোট সারি
        val totalY = tableTop + hdrH + bodyHeight
        val mergedLabelW = colW[0] + colW[1]
        drawCell(ctx, c, "সর্বমোট =", colX[0], totalY, mergedLabelW, totalRowH, 9.5f, true, TOTAL_FILL, f, fe, align = Paint.Align.RIGHT)
        drawCell(ctx, c, bn(summary.totalFullMarks.toString()), colX[2], totalY, colW[2], totalRowH, 9.5f, true, TOTAL_FILL, f, fe)
        drawCell(ctx, c, summary.totalContinuousText, colX[3], totalY, colW[3], totalRowH, 9.5f, true, TOTAL_FILL, f, fe)
        drawCell(ctx, c, summary.totalSummativeText, colX[4], totalY, colW[4], totalRowH, 9.5f, true, TOTAL_FILL, f, fe)
        drawCell(ctx, c, summary.totalObtainedText, colX[5], totalY, colW[5], totalRowH, 9.8f, true, TOTAL_FILL, f, fe)
        drawCell(ctx, c, summary.totalClassHighestText, colX[6], totalY, colW[6], totalRowH, 9.5f, true, TOTAL_FILL, f, fe)

        // ৬. নিচে ৩-কলামের ফলাফল সারসংক্ষেপ টেবিল
        val sumTop = max(tableBottom + 18f, 616f)
        val sumHdrH = 27f
        val sumValH = 29f
        val sumCols = floatArrayOf(180f, 171f, 160f)
        var sx = leftX
        listOf(
            "প্রাপ্ত মোট নম্বরের শতকরা হার" to summary.percentageText,
            "অবস্থানগত মান" to summary.gradePositionText,
            "শ্রেণিতে মেধাক্রম" to summary.meritRankText
        ).forEachIndexed { idx, (hdr, value) ->
            val cw = sumCols[idx]
            drawCell(ctx, c, hdr, sx, sumTop, cw, sumHdrH, 8.6f, true, HEADER_FILL, f, fe)
            drawCell(ctx, c, value, sx, sumTop + sumHdrH, cw, sumValH, 10.6f, true, null, f, fe)
            sx += cw
        }

        // ৭. নিচে স্বাক্ষর অংশ (বামে শ্রেণি শিক্ষক, ডানে প্রধান শিক্ষক)
        val sigLineY = 764f
        val sigLabelY = 779f
        val sigDashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_DARK
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
            pathEffect = DashPathEffect(floatArrayOf(2.4f, 2.2f), 0f)
        }
        val leftSigLeft = 56f
        val leftSigRight = 198f
        c.drawLine(leftSigLeft, sigLineY, leftSigRight, sigLineY, sigDashPaint)
        drawCenterText(
            ctx,
            c,
            "শ্রেণি শিক্ষকের স্বাক্ষর",
            (leftSigLeft + leftSigRight) / 2f,
            sigLabelY,
            9.2f,
            true,
            150f,
            f,
            fe,
            INK_DARK
        )

        val rightSigLeft = W - 198f
        val rightSigRight = W - 56f
        val rightSigCx = (rightSigLeft + rightSigRight) / 2f
        if (showHeadmasterSignature && signatureBitmap != null && !signatureBitmap.isRecycled &&
            signatureBitmap.width > 0 && signatureBitmap.height > 0
        ) {
            val maxSigW = 112f
            val maxSigH = 38f
            val ratio = signatureBitmap.width.toFloat() / signatureBitmap.height.toFloat()
            var drawW = maxSigW
            var drawH = drawW / ratio
            if (drawH > maxSigH) {
                drawH = maxSigH
                drawW = drawH * ratio
            }
            val sigRect = RectF(
                rightSigCx - drawW / 2f,
                sigLineY - 4f - drawH,
                rightSigCx + drawW / 2f,
                sigLineY - 4f
            )
            c.drawBitmap(signatureBitmap, null, sigRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }
        c.drawLine(rightSigLeft, sigLineY, rightSigRight, sigLineY, sigDashPaint)
        drawCenterText(
            ctx,
            c,
            "প্রধান শিক্ষকের স্বাক্ষর",
            rightSigCx,
            sigLabelY,
            9.2f,
            true,
            150f,
            f,
            fe,
            INK_DARK
        )
    }

    private fun drawOrnamentalPortraitFrame(c: Canvas, outerRect: RectF) {
        val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_DARK
            style = Paint.Style.STROKE
            strokeWidth = 2.1f
        }
        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_DARK
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        }
        val midAccentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_MUTED
            style = Paint.Style.STROKE
            strokeWidth = 1.25f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val fillInk = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_DARK
            style = Paint.Style.FILL
        }

        c.drawRect(outerRect, outerPaint)
        val inset = 5.5f
        val innerRect = RectF(
            outerRect.left + inset,
            outerRect.top + inset,
            outerRect.right - inset,
            outerRect.bottom - inset
        )

        val notch = 14f
        val notchedInner = Path().apply {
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
        c.drawPath(notchedInner, innerPaint)

        // কোণার অলঙ্করণ (৪ কোণ)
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

            val cornerLeaf = Path().apply {
                moveTo(5.5f, 5.5f)
                cubicTo(11f, 4.5f, 19f, 11f, 22.5f, 22.5f)
                cubicTo(11f, 19f, 4.5f, 11f, 5.5f, 5.5f)
                close()
            }
            c.drawPath(cornerLeaf, fillInk)

            val ribPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = 0.8f
                strokeCap = Paint.Cap.ROUND
            }
            c.drawLine(8f, 8f, 16.5f, 16.5f, ribPaint)

            val scrolls = Path().apply {
                moveTo(3f, 52f)
                cubicTo(3f, 36f, 15f, 31f, 13.5f, 21f)
                cubicTo(12f, 15f, 5f, 16f, 6.5f, 23f)
                moveTo(52f, 3f)
                cubicTo(36f, 3f, 31f, 15f, 21f, 13.5f)
                cubicTo(15f, 12f, 16f, 5f, 23f, 6.5f)
            }
            c.drawPath(scrolls, midAccentPaint)
            c.restore()
        }

        // ৪ বাহুর মাঝখানে ডায়মন্ড/পাপড়ি অলঙ্করণ
        fun drawSideDiamond(x: Float, y: Float, vertical: Boolean) {
            c.save()
            c.translate(x, y)
            if (vertical) c.rotate(90f)
            val diamond = Path().apply {
                moveTo(-9f, 0f)
                lineTo(0f, -4.2f)
                lineTo(9f, 0f)
                lineTo(0f, 4.2f)
                close()
            }
            c.drawPath(diamond, Paint().apply { color = Color.WHITE; style = Paint.Style.FILL })
            c.drawPath(diamond, innerPaint)
            c.drawCircle(0f, 0f, 1.8f, fillInk)
            c.restore()
        }

        val midX = (innerRect.left + innerRect.right) / 2f
        val midY = (innerRect.top + innerRect.bottom) / 2f
        drawSideDiamond(midX, innerRect.top, vertical = false)
        drawSideDiamond(midX, innerRect.bottom, vertical = false)
        drawSideDiamond(innerRect.left, midY, vertical = true)
        drawSideDiamond(innerRect.right, midY, vertical = true)
    }

    private fun drawCenterText(
        ctx: Context?,
        c: Canvas,
        text: String,
        cx: Float,
        y: Float,
        size: Float,
        bold: Boolean,
        maxW: Float,
        fontId: String,
        enFontId: String,
        textColor: Int
    ) {
        if (text.isEmpty()) return
        val dp = PdfGen.dualPaint(ctx, size, bold, fontId, enFontId, textColor)
        PdfGen.shrinkMixedToFit(dp, text, maxW, step = 0.35f, minSize = 5.5f)
        PdfGen.drawMixedText(c, text, cx, y, dp, Paint.Align.CENTER)
    }

    private fun drawCell(
        ctx: Context?,
        c: Canvas,
        text: String,
        l: Float,
        top: Float,
        w: Float,
        h: Float,
        size: Float,
        bold: Boolean,
        fillColor: Int?,
        fontId: String,
        enFontId: String,
        textColor: Int = INK_DARK,
        align: Paint.Align = Paint.Align.CENTER
    ) {
        if (fillColor != null) {
            c.drawRect(l, top, l + w, top + h, Paint().apply {
                color = fillColor
                style = Paint.Style.FILL
            })
        }
        c.drawRect(l, top, l + w, top + h, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_DARK
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        })
        if (text.isEmpty()) return
        val dp = PdfGen.dualPaint(ctx, size, bold, fontId, enFontId, textColor)
        val lines = text.split("\n")
        val maxLineW = (w - 6f).coerceAtLeast(10f)
        while (lines.maxOf { PdfGen.measureMixedText(it, dp) } > maxLineW && dp.textSize > 4.6f) {
            dp.textSize -= 0.35f
        }
        val lh = dp.textSize * 1.22f
        var y = top + (h - lh * lines.size) / 2f + dp.textSize * 0.90f
        val xPos = when (align) {
            Paint.Align.LEFT -> l + 6f
            Paint.Align.CENTER -> l + w / 2f
            Paint.Align.RIGHT -> l + w - 8f
        }
        lines.forEach { line ->
            PdfGen.drawMixedText(c, line, xPos, y, dp, align)
            y += lh
        }
    }

    private fun drawWrappedLeftCell(
        ctx: Context?,
        c: Canvas,
        text: String,
        l: Float,
        top: Float,
        w: Float,
        h: Float,
        size: Float,
        bold: Boolean,
        fontId: String,
        enFontId: String
    ) {
        c.drawRect(l, top, l + w, top + h, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_DARK
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        })
        if (text.isEmpty()) return
        val dp = PdfGen.dualPaint(ctx, size, bold, fontId, enFontId, INK_DARK)
        val availW = (w - 10f).coerceAtLeast(24f)
        val availH = (h - 4f).coerceAtLeast(12f)
        var lines = wrapMixedText(text, dp, availW)
        while (lines.size * (dp.textSize * 1.22f) > availH && dp.textSize > 5.2f) {
            dp.textSize -= 0.3f
            lines = wrapMixedText(text, dp, availW)
        }
        val lh = dp.textSize * 1.22f
        var y = top + (h - lh * lines.size) / 2f + dp.textSize * 0.90f
        lines.forEach { line ->
            PdfGen.drawMixedText(c, line, l + 5.5f, y, dp, Paint.Align.LEFT)
            y += lh
        }
    }

    private fun wrapMixedText(text: String, dp: PdfGen.DualPaint, maxW: Float): List<String> {
        val out = mutableListOf<String>()
        text.split("\n").forEach { para ->
            var cur = ""
            para.split(" ").forEach { word ->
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
        return out
    }
}
