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
import java.io.FileOutputStream
import java.io.OutputStream
import java.lang.ref.WeakReference
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * একক প্রান্তিক (১ম / ২য় / ৩য় প্রান্তিক) A4 Portrait শিখন অগ্রগতি প্রতিবেদন জেনারেটর।
 * অ্যাপের বিদ্যমান নম্বর ব্যবস্থাপনা (ধারাবাহিক + সামষ্টিক, পূর্ণমান ও মূল্যায়ন নিয়ম) অক্ষুণ্ণ রেখে
 * প্রতিটি প্রান্তিকের জন্য পৃথক ১-পাতার আনুষ্ঠানিক প্রতিবেদন তৈরি করে।
 */
object SingleTermReportPdfGen {
    const val W = 595
    const val H = 842

    private const val INK_DARK = 0xFF111827.toInt()
    private const val INK_MUTED = 0xFF1F2937.toInt()
    private const val INK_FAIL = 0xFFB91C1C.toInt()

    @Volatile
    private var cachedBorderRef: WeakReference<Bitmap>? = null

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
        val precision = rules.markDecimalPrecision
        val subs = subjectsFor(student.cls, student.religion, settings)
        val evalSubs = ResultRulesEngine.evaluatedSubjectsFor(student, rules, settings)
        val classPeers = allStudents
            .filter { it.cls == student.cls }
            .ifEmpty { listOf(student) }
            .let { peers -> if (peers.any { it.id == student.id }) peers else peers + student }

        val rankMap = ResultRulesEngine.rankMapForClass(classPeers, rules, scopedTerm = safeTerm, settings = settings)
        val ranked = rankMap[student.id]
        val eval = ranked?.eval ?: ResultRulesEngine.evaluateStudent(
            student = student,
            rules = rules,
            classActiveTerms = listOf(safeTerm),
            scopedTerm = safeTerm,
            settings = settings
        )

        val rows = subs.mapIndexed { idx, sub ->
            val hasSub = student.hasSub(sub, safeTerm)
            val contAbs = student.isCompAbsent(sub.key, safeTerm, "CONT")
            val wrAbs = sub.written > 0 && student.isCompAbsent(sub.key, safeTerm, "WR")
            val subAbs = student.isSubFullyAbsent(sub, safeTerm)
            val showAbsAsFail = ResultRulesEngine.shouldShowAbsentAsFail(student.cls, sub.key, rules, settings)
            val subFailed = ResultRulesEngine.isSubjectTermDisplayFailed(student, sub, safeTerm, rules, settings)

            val contText = when {
                contAbs -> "A"
                hasSub -> fmt(student.cont(sub, safeTerm, precision), precision)
                else -> ""
            }
            val wrText = when {
                sub.written == 0 -> "......"
                wrAbs -> "A"
                hasSub -> fmt(student.wr(sub, safeTerm, precision), precision)
                else -> ""
            }
            val rawTot = when {
                subAbs -> "A"
                hasSub -> fmt(student.total(sub, safeTerm, precision), precision)
                else -> ""
            }
            val totText = if (hasSub) {
                ResultRulesEngine.formatTermTotalCell(rawTot, subFailed, rules)
            } else {
                ""
            }
            val classHighestSub = classPeers
                .filter { it.hasSub(sub, safeTerm) }
                .maxOfOrNull { it.total(sub, safeTerm, precision) }

            SubjectTermRowData(
                serialNo = idx + 1,
                subject = sub,
                fullMarks = sub.max,
                continuousText = contText,
                summativeText = wrText,
                totalText = totText,
                classHighestText = classHighestSub?.let { fmt(it, precision) }.orEmpty(),
                contAbsent = contAbs && showAbsAsFail,
                summativeAbsent = wrAbs && showAbsAsFail,
                totalFailedOrAbsent = (subFailed && rules.showFailIndicator) || (subAbs && showAbsAsFail)
            )
        }

        val totMax = evalSubs.sumOf { it.max }
        val hasTermData = evalSubs.any { student.hasSub(it, safeTerm) }
        val totalContText = if (hasTermData) fmt(evalSubs.sumOf { student.cont(it, safeTerm, precision) }, precision) else ""
        val totalWrText = if (hasTermData) fmt(evalSubs.sumOf { if (it.written > 0) student.wr(it, safeTerm, precision) else 0.0 }, precision) else ""
        val totalObtText = if (hasTermData) fmt(evalSubs.sumOf { student.total(it, safeTerm, precision) }, precision) else ""
        val classHighestTotal = classPeers
            .filter { peer ->
                ResultRulesEngine.evaluatedSubjectsFor(peer, rules, settings)
                    .any { peer.hasSub(it, safeTerm) }
            }
            .maxOfOrNull { peer ->
                roundMark(
                    ResultRulesEngine.evaluatedSubjectsFor(peer, rules, settings)
                        .sumOf { peer.total(it, safeTerm, precision) },
                    precision
                )
            }

        val pctText = if (eval.hasAnyData) "${fmt(eval.pct, precision)}%" else ""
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
            totalClassHighestText = classHighestTotal?.let { fmt(it, precision) }.orEmpty(),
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
        scale: Float = 2.4f,
        watermarkConfig: SingleTermWatermarkConfig = SingleTermWatermarkConfig(),
        customWatermarkBitmap: Bitmap? = SignatureHubStore.loadSingleTermWatermarkBitmap(ctx),
        showClassTeacherSignature: Boolean = true,
        classTeacherSignatureBitmap: Bitmap? = SignatureHubStore.loadClassTeacherSignatureBitmap(ctx, student.cls),
        fontConfig: SingleTermFontConfig = SingleTermFontConfig(),
        darkPreview: Boolean = false
    ): Bitmap {
        val pal = DocPreviewTheme.palette(darkPreview)
        val bmp = Bitmap.createBitmap(
            (W * scale).toInt(),
            (H * scale).toInt(),
            Bitmap.Config.ARGB_8888
        )
        val c = Canvas(bmp)
        c.drawColor(pal.paperBg)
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
            signatureBitmap = signatureBitmap,
            watermarkConfig = watermarkConfig,
            customWatermarkBitmap = customWatermarkBitmap,
            showClassTeacherSignature = showClassTeacherSignature,
            classTeacherSignatureBitmap = classTeacherSignatureBitmap,
            fontConfig = fontConfig,
            darkPreview = darkPreview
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
        scale: Float,
        watermarkConfig: SingleTermWatermarkConfig = SingleTermWatermarkConfig(),
        customWatermarkBitmap: Bitmap? = SignatureHubStore.loadSingleTermWatermarkBitmap(ctx),
        showClassTeacherSignature: Boolean = true,
        classTeacherSignatureBitmap: Bitmap? = SignatureHubStore.loadClassTeacherSignatureBitmap(ctx, student.cls),
        fontConfig: SingleTermFontConfig = SingleTermFontConfig(),
        darkPreview: Boolean = false
    ): Bitmap? {
        val pal = DocPreviewTheme.palette(darkPreview)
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
        c.drawColor(pal.paperBg)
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
            signatureBitmap = signatureBitmap,
            watermarkConfig = watermarkConfig,
            customWatermarkBitmap = customWatermarkBitmap,
            showClassTeacherSignature = showClassTeacherSignature,
            classTeacherSignatureBitmap = classTeacherSignatureBitmap,
            fontConfig = fontConfig,
            darkPreview = darkPreview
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
        signatureBitmap: Bitmap? = AdmitCardLocalStore.loadSignatureBitmap(ctx),
        watermarkConfig: SingleTermWatermarkConfig = SingleTermWatermarkConfig(),
        customWatermarkBitmap: Bitmap? = SignatureHubStore.loadSingleTermWatermarkBitmap(ctx),
        showClassTeacherSignature: Boolean = true,
        fontConfig: SingleTermFontConfig = SingleTermFontConfig(),
        stepOptions: BatchPdfStepOptions = BatchPdfStepOptions()
    ) {
        if (students.isEmpty()) return
        val classSigCache = mutableMapOf<Int, Bitmap?>()
        val doc = PdfDocument()
        try {
            var pageNo = 1
            fun writeStudentPage(s: Student) {
                val ctSigBmp = if (showClassTeacherSignature) {
                    classSigCache.getOrPut(s.cls) {
                        SignatureHubStore.loadClassTeacherSignatureBitmap(ctx, s.cls)
                    }
                } else {
                    null
                }
                val page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, pageNo++).create())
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
                    signatureBitmap = signatureBitmap,
                    watermarkConfig = watermarkConfig,
                    customWatermarkBitmap = customWatermarkBitmap,
                    showClassTeacherSignature = showClassTeacherSignature,
                    classTeacherSignatureBitmap = ctSigBmp,
                    fontConfig = fontConfig,
                    darkPreview = false,
                    stepColorInitial = stepOptions.initialFor(s.id)
                )
                doc.finishPage(page)
            }

            val sepGroups = stepOptions.activeSeparatorGroups(students)
            if (sepGroups.isNotEmpty()) {
                sepGroups.forEach { (groupInfo, groupStudents) ->
                    val sepPage = doc.startPage(PdfDocument.PageInfo.Builder(W, H, pageNo++).create())
                    sepPage.canvas.drawColor(Color.WHITE)
                    drawSingleTermSeparatorPage(ctx, sepPage.canvas, groupInfo, groupStudents, st, term)
                    doc.finishPage(sepPage)

                    groupStudents.forEach { writeStudentPage(it) }
                }
                stepOptions.remainingStudentsWithoutGroup(students).forEach { writeStudentPage(it) }
            } else {
                students.forEach { writeStudentPage(it) }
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
        signatureBitmap: Bitmap? = AdmitCardLocalStore.loadSignatureBitmap(ctx),
        watermarkConfig: SingleTermWatermarkConfig = SingleTermWatermarkConfig(),
        customWatermarkBitmap: Bitmap? = SignatureHubStore.loadSingleTermWatermarkBitmap(ctx),
        showClassTeacherSignature: Boolean = true,
        fontConfig: SingleTermFontConfig = SingleTermFontConfig(),
        stepOptions: BatchPdfStepOptions = BatchPdfStepOptions()
    ) {
        if (students.isEmpty()) return
        val totalPageCount = stepOptions.singleTermPageCount(students)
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
                            signatureBitmap = signatureBitmap,
                            watermarkConfig = watermarkConfig,
                            customWatermarkBitmap = customWatermarkBitmap,
                            showClassTeacherSignature = showClassTeacherSignature,
                            fontConfig = fontConfig,
                            stepOptions = stepOptions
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

    private fun drawSingleTermSeparatorPage(
        ctx: Context?,
        c: Canvas,
        group: BatchPdfStepGroupInfo,
        groupStudents: List<Student>,
        st: Settings,
        term: Int
    ) {
        val f = st.pdfFont.ifBlank { "noto_serif" }
        val fe = st.pdfEnglishFont.ifBlank { "times_new_roman" }
        val cx = W / 2f
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF94A3B8.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
            pathEffect = DashPathEffect(floatArrayOf(6f, 4f), 0f)
        }
        c.drawRoundRect(RectF(28f, 28f, W - 28f, H - 28f), 14f, 14f, borderPaint)

        val schoolTitle = st.school.trim().ifBlank { "সরকারি প্রাথমিক বিদ্যালয়" }
        val yearBn = bn(st.year.trim().ifBlank { "২০২৬" })
        drawCenterText(ctx, c, schoolTitle, cx, 110f, 15f, true, 500f, f, fe, INK_DARK)
        drawCenterText(
            ctx,
            c,
            "${termNameBn(term.coerceIn(1, 3))} মূল্যায়ন · শিক্ষাবর্ষ $yearBn",
            cx,
            138f,
            12f,
            false,
            480f,
            f,
            fe,
            0xFF475569.toInt()
        )
        drawCenterText(
            ctx,
            c,
            "ব্যাচ রিপোর্ট কার্ড · ধাপ বিভাজক পাতা",
            cx,
            174f,
            15f,
            true,
            480f,
            f,
            fe,
            INK_DARK
        )

        val badgeR = 52f
        val badgeCy = 290f
        val badgeStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_DARK
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
        }
        c.drawCircle(cx, badgeCy, badgeR, badgeStroke)
        val badgeText = group.colorInitial.ifBlank { bn(group.stepNumber.toString()) }
        drawCenterText(ctx, c, badgeText, cx, badgeCy + 15f, 42f, true, 90f, f, fe, INK_DARK)

        drawCenterText(
            ctx,
            c,
            "ধাপ ${bn(group.stepNumber.toString())} / ${bn(group.totalSteps.toString())} · ${group.colorLabelBn}",
            cx,
            390f,
            21f,
            true,
            500f,
            f,
            fe,
            INK_DARK
        )
        drawCenterText(ctx, c, group.stepTitleBn, cx, 434f, 16.5f, true, 500f, f, fe, 0xFF1E293B.toInt())
        if (group.conditionSummaryBn.isNotBlank()) {
            drawCenterText(ctx, c, group.conditionSummaryBn, cx, 468f, 12.5f, false, 500f, f, fe, 0xFF475569.toInt())
        }

        val countLine = "শিক্ষার্থী: ${bn(groupStudents.size.toString())} জন (${bn(groupStudents.size.toString())} পৃষ্ঠা)"
        drawCenterText(ctx, c, countLine, cx, 530f, 14f, true, 500f, f, fe, INK_DARK)

        if (group.classBreakdownBn.isNotBlank()) {
            drawCenterText(ctx, c, group.classBreakdownBn, cx, 562f, 12f, false, 500f, f, fe, 0xFF334155.toInt())
        }

        val first = groupStudents.firstOrNull()
        val last = groupStudents.lastOrNull()
        if (first != null && last != null) {
            val rangeText = if (groupStudents.size == 1) {
                "প্রথম/একমাত্র: ${first.name} (রোল ${bn(first.roll.toString())})"
            } else {
                "শুরু: ${first.name} (রোল ${bn(first.roll.toString())})\nশেষ: ${last.name} (রোল ${bn(last.roll.toString())})"
            }
            rangeText.split("\n").forEachIndexed { lineIdx, line ->
                drawCenterText(ctx, c, line, cx, 610f + lineIdx * 20f, 11.5f, false, 500f, f, fe, 0xFF475569.toInt())
            }
        }

        drawCenterText(
            ctx,
            c,
            "পরের পাতা থেকে উপরে উল্লিখিত রঙের কাগজে এই ধাপের প্রতিবেদন শুরু হবে।",
            cx,
            766f,
            10.5f,
            false,
            510f,
            f,
            fe,
            0xFF64748B.toInt()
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
        signatureBitmap: Bitmap? = null,
        watermarkConfig: SingleTermWatermarkConfig = SingleTermWatermarkConfig(),
        customWatermarkBitmap: Bitmap? = null,
        showClassTeacherSignature: Boolean = true,
        classTeacherSignatureBitmap: Bitmap? = null,
        fontConfig: SingleTermFontConfig = SingleTermFontConfig(),
        darkPreview: Boolean = false,
        stepColorInitial: String = ""
    ) {
        val pal = DocPreviewTheme.palette(darkPreview)
        val inkDark = if (darkPreview) pal.inkPrimary else INK_DARK
        val inkMuted = if (darkPreview) pal.inkSecondary else INK_MUTED
        val inkFail = if (darkPreview) pal.failText else INK_FAIL
        val gridStroke = if (darkPreview) pal.borderMedium else INK_DARK

        val safeTerm = term.coerceIn(1, 3)
        val f = st.pdfFont.ifBlank { "noto_serif" }
        val fe = st.pdfEnglishFont.ifBlank { "times_new_roman" }
        val summary = computeTermSummary(student, safeTerm, st, allStudents)
        val hScale = fontConfig.safeHeaderScale
        val sScale = fontConfig.safeStudentInfoScale
        val tScale = fontConfig.safeTableScale
        val fScale = fontConfig.safeFooterScale

        // ১. অলঙ্কৃত পোর্ট্রেট বর্ডার ফ্রেম (ব্যবহারকারীর ৩০০ ডিপিআই নমুনা বর্ডার)
        drawOrnamentalPortraitFrame(ctx, c, darkPreview)

        val leftX = 42f
        val rightX = W - 42f
        val contentW = rightX - leftX // 511pt
        val cx = W / 2f

        // ২. শীর্ষ সরকারি ও বিদ্যালয়ের শিরোনাম
        drawCenterText(ctx, c, "গণপ্রজাতন্ত্রী বাংলাদেশ সরকার", cx, 45f, 9.5f * hScale, false, 360f, f, fe, inkMuted)
        drawCenterText(ctx, c, "প্রাথমিক শিক্ষা অধিদপ্তর", cx, 58.5f, 9.5f * hScale, false, 360f, f, fe, inkMuted)
        drawCenterText(ctx, c, "প্রাথমিক ও গণশিক্ষা মন্ত্রণালয়", cx, 72f, 9.5f * hScale, false, 360f, f, fe, inkMuted)

        val schoolName = st.school.trim().ifBlank { "সরকারি প্রাথমিক বিদ্যালয়" }
        drawCenterText(ctx, c, schoolName, cx, 95f, 19.2f * hScale, true, contentW - 8f, f, fe, inkDark)

        val legendW = 146f
        val legendX = rightX - legendW
        val legendY = 104f
        val centerStripMaxW = max(160f, (legendX - cx) * 2f - 14f)

        val fallbackAddr = buildString {
            val u = student.upazila.trim().ifBlank { DEFAULT_UPAZILA }
            val d = student.district.trim().ifBlank { DEFAULT_DISTRICT }
            if (u.isNotBlank()) append("উপজেলা: ").append(u)
            if (u.isNotBlank() && d.isNotBlank()) append(", ")
            if (d.isNotBlank()) append("জেলা: ").append(d).append("।")
        }
        val addressLine = st.schoolAddress.trim().ifBlank { fallbackAddr }
        val estd = establishedYear.trim()
        if (addressLine.isNotBlank()) {
            drawCenterText(ctx, c, addressLine, cx, 112f, 9.4f * hScale, false, centerStripMaxW, f, fe, inkMuted)
        }
        if (estd.isNotBlank()) {
            val estdY = if (addressLine.isNotBlank()) 125.5f else 114f
            drawCenterText(ctx, c, "স্থাপিত: ${bn(estd)}", cx, estdY, 9.4f * hScale, false, centerStripMaxW, f, fe, inkMuted)
        }

        // ৩. মাঝখানে প্রান্তিক মূল্যায়নের ক্যাপসুল ব্যানার ও ডানে গ্রেড স্কেল সারণি
        val bannerW = 192f
        val bannerLeft = cx - bannerW / 2f
        val bannerTop = 141f
        val bannerH = 44f
        val bannerRect = RectF(bannerLeft, bannerTop, bannerLeft + bannerW, bannerTop + bannerH)
        val bannerStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (darkPreview) pal.borderStrong else INK_DARK
            style = Paint.Style.STROKE
            strokeWidth = 1.65f
        }
        c.drawRoundRect(bannerRect, 22f, 22f, bannerStroke)

        drawCenterText(
            ctx,
            c,
            "${termNameBn(safeTerm)} মূল্যায়নের",
            cx,
            bannerTop + 17.5f,
            11.2f * hScale,
            true,
            bannerW - 18f,
            f,
            fe,
            inkDark
        )
        drawCenterText(
            ctx,
            c,
            "শিখন অগ্রগতি প্রতিবেদন",
            cx,
            bannerTop + 34.5f,
            11.5f * hScale,
            true,
            bannerW - 18f,
            f,
            fe,
            inkDark
        )

        // ডান পাশের অবস্থানগত মান নির্দেশিকা বক্স
        val lCols = floatArrayOf(24f, 48f, 74f)
        val lHdrH = 22f
        val lRowH = 15.5f
        drawCell(ctx, c, "ক্র.নং", legendX, legendY, lCols[0], lHdrH, 6.8f * hScale, true, null, f, fe, textColor = inkDark, strokeW = 0.65f, strokeColor = gridStroke)
        drawCell(ctx, c, "শতকরা\nনম্বর", legendX + lCols[0], legendY, lCols[1], lHdrH, 6.8f * hScale, true, null, f, fe, textColor = inkDark, strokeW = 0.65f, strokeColor = gridStroke)
        drawCell(ctx, c, "অবস্থানগত মান", legendX + lCols[0] + lCols[1], legendY, lCols[2], lHdrH, 6.8f * hScale, true, null, f, fe, textColor = inkDark, strokeW = 0.65f, strokeColor = gridStroke)

        val legendRows = listOf(
            Triple("১", "৮০-১০০%", "অতি উত্তম"),
            Triple("২", "৬০-৭৯%", "উত্তম"),
            Triple("৩", "৪০-৫৯%", "সন্তোষজনক"),
            Triple("৪", "০-৩৯%", "সহায়তা প্রয়োজন")
        )
        legendRows.forEachIndexed { idx, (sl, range, pos) ->
            val ry = legendY + lHdrH + idx * lRowH
            drawCell(ctx, c, sl, legendX, ry, lCols[0], lRowH, 6.8f * hScale, false, null, f, fe, textColor = inkDark, strokeW = 0.65f, strokeColor = gridStroke)
            drawCell(ctx, c, range, legendX + lCols[0], ry, lCols[1], lRowH, 6.8f * hScale, false, null, f, fe, textColor = inkDark, strokeW = 0.65f, strokeColor = gridStroke)
            drawCell(ctx, c, pos, legendX + lCols[0] + lCols[1], ry, lCols[2], lRowH, 6.8f * hScale, false, null, f, fe, textColor = inkDark, strokeW = 0.65f, strokeColor = gridStroke)
        }

        // ৪. শিক্ষার্থীর তথ্য সারি (নাম, শ্রেণি, রোল নম্বর, শিক্ষাবর্ষ — মাঝে পাশাপাশি বিন্যাস)
        val infoY = 219f
        val yearText = bn(st.year.trim().ifBlank { "২০২৬" })
        val rollText = bn(student.roll.toString().padStart(2, '0'))
        val classText = classNameBn(student.cls, st)

        val nameVal = student.name.trim().ifBlank { "........................" }
        val nameFullLabel = "শিক্ষার্থীর নাম: $nameVal"
        val classLabel = "শ্রেণি: $classText"
        val rollLabel = "রোল নম্বর: $rollText"
        val yearLabel = "শিক্ষাবর্ষ: $yearText"

        val infoPaint = PdfGen.dualPaint(ctx, 10.0f * sScale, true, f, fe, inkDark)
        var itemGap = 14f
        val maxRowW = contentW - 4f
        fun measureRowTotal(gap: Float): Float =
            PdfGen.measureMixedText(nameFullLabel, infoPaint) +
                PdfGen.measureMixedText(classLabel, infoPaint) +
                PdfGen.measureMixedText(rollLabel, infoPaint) +
                PdfGen.measureMixedText(yearLabel, infoPaint) +
                gap * 3f

        if (measureRowTotal(itemGap) > maxRowW) {
            itemGap = 8f
        }
        while (measureRowTotal(itemGap) > maxRowW && infoPaint.textSize > 6.2f) {
            infoPaint.textSize -= 0.25f
        }
        val nameW = PdfGen.measureMixedText(nameFullLabel, infoPaint)
        val classW = PdfGen.measureMixedText(classLabel, infoPaint)
        val rollW = PdfGen.measureMixedText(rollLabel, infoPaint)
        val yearW = PdfGen.measureMixedText(yearLabel, infoPaint)
        val finalTotalW = (nameW + classW + rollW + yearW + itemGap * 3f).coerceAtMost(maxRowW)
        var curX = computeCenteredRowX(pageWidth = W.toFloat(), totalRowWidth = finalTotalW, minLeftX = leftX)

        PdfGen.drawMixedText(c, nameFullLabel, curX, infoY, infoPaint, Paint.Align.LEFT)
        curX += nameW + itemGap
        PdfGen.drawMixedText(c, classLabel, curX, infoY, infoPaint, Paint.Align.LEFT)
        curX += classW + itemGap
        PdfGen.drawMixedText(c, rollLabel, curX, infoY, infoPaint, Paint.Align.LEFT)
        curX += rollW + itemGap
        PdfGen.drawMixedText(c, yearLabel, curX, infoY, infoPaint, Paint.Align.LEFT)

        // ৫. মূল নম্বর সারণি ও জলছাপ (Watermark)
        val tableTop = 236f
        val hdrH = 42f
        val rowCount = summary.rows.size.coerceAtLeast(1)
        val rowH = (232f / rowCount).coerceIn(26f, 33f)
        val totalRowH = 30f
        val bodyHeight = rowCount * rowH
        val tableBottom = tableTop + hdrH + bodyHeight + totalRowH

        // জলছাপ লোগো মূল নম্বর সারণির মাঝখানে কাস্টমাইজেবল আকার, অবস্থান ও স্ট্রেচসহ
        if (watermarkConfig.showWatermark) {
            val resolvedCustomWm = if (watermarkConfig.useCustomWatermark) {
                customWatermarkBitmap ?: ctx?.let { SignatureHubStore.loadSingleTermWatermarkBitmap(it) }
            } else {
                null
            }
            val logoBmp = resolvedCustomWm ?: PdfGen.resolveLogoBitmap(ctx, st.dpeLogo)
            if (logoBmp != null && !logoBmp.isRecycled && logoBmp.width > 0 && logoBmp.height > 0) {
                val baseWmH = min(204f, bodyHeight * 0.88f)
                val aspect = logoBmp.width.toFloat() / logoBmp.height.toFloat()
                val wmH = (baseWmH * watermarkConfig.safeScale * watermarkConfig.safeStretchY).coerceIn(28f, 540f)
                val wmW = (aspect * baseWmH * watermarkConfig.safeScale * watermarkConfig.safeStretchX).coerceIn(28f, 500f)
                val wmCx = cx + watermarkConfig.safeOffsetXPt
                val wmCy = (tableTop + hdrH + bodyHeight / 2f) + watermarkConfig.safeOffsetYPt
                val wmRect = RectF(wmCx - wmW / 2f, wmCy - wmH / 2f, wmCx + wmW / 2f, wmCy + wmH / 2f)
                val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    alpha = (watermarkConfig.safeAlpha * 255f).roundToInt().coerceIn(8, 130)
                    colorFilter = if (resolvedCustomWm == null && st.dpeLogo == "color") {
                        DocPreviewTheme.resolveColorAssetFilter(darkPreview)
                    } else {
                        DocPreviewTheme.resolveLineArtFilter(darkPreview)
                    }
                }
                c.save()
                c.clipRect(24f, 24f, W - 24f, H - 24f)
                c.drawBitmap(logoBmp, null, wmRect, wmPaint)
                c.restore()
            }
        }

        // ৭ কলাম প্রস্থ (মোট = 511pt)
        val colW = floatArrayOf(34f, 145f, 52f, 76f, 76f, 66f, 62f)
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
                size = 8.4f * tScale,
                bold = false,
                fillColor = if (darkPreview) pal.headerFill else null,
                fontId = f,
                enFontId = fe,
                textColor = inkDark,
                strokeW = 0.65f,
                strokeColor = gridStroke
            )
        }

        // বিষয়ভিত্তিক সারি
        summary.rows.forEachIndexed { idx, row ->
            val ry = tableTop + hdrH + idx * rowH
            drawCell(ctx, c, bn(row.serialNo.toString()), colX[0], ry, colW[0], rowH, 9.2f * tScale, false, null, f, fe, textColor = inkDark, strokeW = 0.65f, strokeColor = gridStroke)
            drawWrappedLeftCell(ctx, c, row.subject.bn, colX[1], ry, colW[1], rowH, 9.0f * tScale, false, f, fe, textColor = inkDark, strokeW = 0.65f, strokeColor = gridStroke)
            drawCell(ctx, c, bn(row.fullMarks.toString()), colX[2], ry, colW[2], rowH, 9.2f * tScale, false, null, f, fe, textColor = inkDark, strokeW = 0.65f, strokeColor = gridStroke)
            drawCell(
                ctx, c, row.continuousText, colX[3], ry, colW[3], rowH, 9.2f * tScale,
                row.contAbsent, null, f, fe,
                textColor = if (row.contAbsent) inkFail else inkDark,
                strokeW = 0.65f,
                strokeColor = gridStroke
            )
            drawCell(
                ctx, c, row.summativeText, colX[4], ry, colW[4], rowH, 9.2f * tScale,
                row.summativeAbsent, null, f, fe,
                textColor = if (row.summativeAbsent) inkFail else inkDark,
                strokeW = 0.65f,
                strokeColor = gridStroke
            )
            drawCell(
                ctx, c, row.totalText, colX[5], ry, colW[5], rowH, 9.3f * tScale,
                row.totalFailedOrAbsent, null, f, fe,
                textColor = if (row.totalFailedOrAbsent) inkFail else inkDark,
                strokeW = 0.65f,
                strokeColor = gridStroke
            )
            drawCell(ctx, c, row.classHighestText, colX[6], ry, colW[6], rowH, 9.2f * tScale, false, null, f, fe, textColor = inkDark, strokeW = 0.65f, strokeColor = gridStroke)
        }

        // সর্বমোট সারি
        val totalY = tableTop + hdrH + bodyHeight
        val mergedLabelW = colW[0] + colW[1]
        val totalFill = if (darkPreview) pal.subHeaderFill else null
        drawCell(ctx, c, "সর্বমোট =", colX[0], totalY, mergedLabelW, totalRowH, 9.4f * tScale, false, totalFill, f, fe, textColor = inkDark, align = Paint.Align.CENTER, strokeW = 0.65f, strokeColor = gridStroke)
        drawCell(ctx, c, bn(summary.totalFullMarks.toString()), colX[2], totalY, colW[2], totalRowH, 9.4f * tScale, false, totalFill, f, fe, textColor = inkDark, strokeW = 0.65f, strokeColor = gridStroke)
        drawCell(ctx, c, summary.totalContinuousText, colX[3], totalY, colW[3], totalRowH, 9.4f * tScale, false, totalFill, f, fe, textColor = inkDark, strokeW = 0.65f, strokeColor = gridStroke)
        drawCell(ctx, c, summary.totalSummativeText, colX[4], totalY, colW[4], totalRowH, 9.4f * tScale, false, totalFill, f, fe, textColor = inkDark, strokeW = 0.65f, strokeColor = gridStroke)
        drawCell(ctx, c, summary.totalObtainedText, colX[5], totalY, colW[5], totalRowH, 9.6f * tScale, false, totalFill, f, fe, textColor = inkDark, strokeW = 0.65f, strokeColor = gridStroke)
        drawCell(ctx, c, summary.totalClassHighestText, colX[6], totalY, colW[6], totalRowH, 9.4f * tScale, false, totalFill, f, fe, textColor = inkDark, strokeW = 0.65f, strokeColor = gridStroke)

        // ৬. যদি শুধু মূল/নির্বাচিত বিষয়ে মোট হিসাব হয়, তবে নিচে সংক্ষিপ্ত নোট
        val coreNote = ResultRulesEngine.coreSubjectsSummaryNote(student, st.resultRules, st)
        val termPfNote = if (st.resultRules.showTermPassFailInReportCard && summary.hasTermData) {
            val breakdown = ResultRulesEngine.termPassFailBreakdown(
                student = student,
                rules = st.resultRules,
                activeTerms = listOf(summary.term),
                settings = st
            )
            breakdown.firstOrNull()?.let { item ->
                "উক্ত প্রান্তিকে বিষয়ভিত্তিক: " + ResultRulesEngine.formatTermPassFailItem(
                    summary = item,
                    format = st.resultRules.termPassFailFormat,
                    useBengaliDigits = true
                )
            }
        } else {
            null
        }
        var noteTop = tableBottom + 5f
        if (coreNote != null) {
            drawNoteStrip(
                ctx = ctx,
                c = c,
                text = coreNote,
                l = leftX,
                top = noteTop,
                w = contentW,
                h = 22f,
                size = 7.8f * tScale,
                fontId = f,
                enFontId = fe,
                darkPreview = darkPreview
            )
            noteTop += 25f
        }
        if (termPfNote != null) {
            val pfStripH = if (coreNote != null) 18f else 20f
            drawNoteStrip(
                ctx = ctx,
                c = c,
                text = termPfNote,
                l = leftX,
                top = noteTop,
                w = contentW,
                h = pfStripH,
                size = 8.0f * tScale,
                fontId = f,
                enFontId = fe,
                darkPreview = darkPreview
            )
            noteTop += pfStripH + 4f
        }

        // ৬খ. নিচে ৩-কলামের ফলাফল সারসংক্ষেপ টেবিল
        val hasAnyNote = coreNote != null || termPfNote != null
        val sumTop = max(if (hasAnyNote) noteTop + 2f else tableBottom + 24f, 578f)
        val sumHdrH = 36f
        val sumValH = 28f
        val sumCols = floatArrayOf(175f, 173f, 163f)
        var sx = leftX
        listOf(
            "প্রাপ্ত মোট নম্বরের\nশতকরা হার" to summary.percentageText,
            "অবস্থানগত মান" to summary.gradePositionText,
            "শ্রেণিতে মেধাক্রম" to summary.meritRankText
        ).forEachIndexed { idx, (hdr, value) ->
            val cw = sumCols[idx]
            drawCell(ctx, c, hdr, sx, sumTop, cw, sumHdrH, 9.0f * tScale, false, if (darkPreview) pal.headerFill else null, f, fe, textColor = inkDark, strokeW = 0.65f, strokeColor = gridStroke)
            drawCell(ctx, c, value, sx, sumTop + sumHdrH, cw, sumValH, 10.4f * tScale, false, null, f, fe, textColor = inkDark, strokeW = 0.65f, strokeColor = gridStroke)
            sx += cw
        }

        // ৭. নিচে স্বাক্ষর অংশ (বামে শ্রেণি শিক্ষক, ডানে প্রধান শিক্ষক)
        val sigLineY = 758f
        val sigLabelY = 774f
        val hubPrefs = ctx?.let { SignatureHubStore.loadHubPrefs(it) }
        val customCtTitle = ctx?.let { SignatureHubStore.resolveClassTeacherTitle(it, student.cls) }
            ?.trim()
            ?.takeIf { it.isNotBlank() && it != "শ্রেণি শিক্ষক" }
        val customHmTitle = hubPrefs?.headTeacherTitle?.trim()?.takeIf { it.isNotBlank() && it != "প্রধান শিক্ষক" }

        val sigDashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkDark
            style = Paint.Style.STROKE
            strokeWidth = 0.85f
            pathEffect = DashPathEffect(floatArrayOf(2.4f, 2.2f), 0f)
        }
        val leftSigLeft = 58f
        val leftSigRight = 186f
        val leftSigCx = (leftSigLeft + leftSigRight) / 2f
        val resolvedCtSig = classTeacherSignatureBitmap ?: ctx?.let {
            SignatureHubStore.loadClassTeacherSignatureBitmap(it, student.cls)
        }
        if (showClassTeacherSignature && resolvedCtSig != null && !resolvedCtSig.isRecycled &&
            resolvedCtSig.width > 0 && resolvedCtSig.height > 0
        ) {
            val maxSigW = 122f
            val maxSigH = 44f
            val ratio = resolvedCtSig.width.toFloat() / resolvedCtSig.height.toFloat()
            var drawW = maxSigW
            var drawH = drawW / ratio
            if (drawH > maxSigH) {
                drawH = maxSigH
                drawW = drawH * ratio
            }
            val sigRect = RectF(
                leftSigCx - drawW / 2f,
                sigLineY - 2f - drawH,
                leftSigCx + drawW / 2f,
                sigLineY - 2f
            )
            val sigPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = DocPreviewTheme.resolveLineArtFilter(darkPreview)
            }
            c.drawBitmap(resolvedCtSig, null, sigRect, sigPaint)
        }
        c.drawLine(leftSigLeft, sigLineY, leftSigRight, sigLineY, sigDashPaint)
        drawCenterText(
            ctx,
            c,
            customCtTitle ?: "শ্রেণি শিক্ষকের স্বাক্ষর",
            leftSigCx,
            sigLabelY,
            9.5f * fScale,
            false,
            148f,
            f,
            fe,
            inkDark
        )

        val rightSigLeft = W - 186f
        val rightSigRight = W - 58f
        val rightSigCx = (rightSigLeft + rightSigRight) / 2f
        if (showHeadmasterSignature && signatureBitmap != null && !signatureBitmap.isRecycled &&
            signatureBitmap.width > 0 && signatureBitmap.height > 0
        ) {
            val maxSigW = 122f
            val maxSigH = 44f
            val ratio = signatureBitmap.width.toFloat() / signatureBitmap.height.toFloat()
            var drawW = maxSigW
            var drawH = drawW / ratio
            if (drawH > maxSigH) {
                drawH = maxSigH
                drawW = drawH * ratio
            }
            val sigRect = RectF(
                rightSigCx - drawW / 2f,
                sigLineY - 2f - drawH,
                rightSigCx + drawW / 2f,
                sigLineY - 2f
            )
            val sigPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = DocPreviewTheme.resolveLineArtFilter(darkPreview)
            }
            c.drawBitmap(signatureBitmap, null, sigRect, sigPaint)
        }
        c.drawLine(rightSigLeft, sigLineY, rightSigRight, sigLineY, sigDashPaint)
        drawCenterText(
            ctx,
            c,
            customHmTitle ?: "প্রধান শিক্ষকের স্বাক্ষর",
            rightSigCx,
            sigLabelY,
            9.5f * fScale,
            false,
            148f,
            f,
            fe,
            inkDark
        )
        val cleanStepInitial = stepColorInitial.trim()
        if (cleanStepInitial.isNotEmpty()) {
            val markColor = if (darkPreview) {
                Color.argb(145, Color.red(pal.inkMuted), Color.green(pal.inkMuted), Color.blue(pal.inkMuted))
            } else {
                Color.argb(135, 100, 116, 139)
            }
            val markPaint = PdfGen.dualPaint(ctx, 7.5f, true, f, fe, markColor)
            PdfGen.drawMixedText(c, cleanStepInitial, rightSigCx, sigLabelY + 14f, markPaint, Paint.Align.CENTER)
        }
    }

    internal fun computeCenteredRowX(
        pageWidth: Float,
        totalRowWidth: Float,
        minLeftX: Float
    ): Float = ((pageWidth - totalRowWidth) / 2f).coerceAtLeast(minLeftX)

    private fun getOrLoadBorderBitmap(ctx: Context?): Bitmap? {
        if (ctx == null) return null
        cachedBorderRef?.get()?.let { cached ->
            if (!cached.isRecycled) return cached
        }
        val decoded = runCatching {
            val opts = BitmapFactory.Options().apply {
                inScaled = false
            }
            BitmapFactory.decodeResource(ctx.resources, R.drawable.single_term_report_border, opts)
        }.getOrNull()
        if (decoded != null && !decoded.isRecycled) {
            cachedBorderRef = WeakReference(decoded)
        }
        return decoded
    }

    private fun drawOrnamentalPortraitFrame(ctx: Context?, c: Canvas, darkPreview: Boolean = false) {
        val pal = DocPreviewTheme.palette(darkPreview)
        val borderBmp = getOrLoadBorderBitmap(ctx)
        if (borderBmp != null && borderBmp.width > 0 && borderBmp.height > 0) {
            val dst = RectF(6f, 6f, W - 6f, H - 6f)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = DocPreviewTheme.resolveLineArtFilter(darkPreview)
            }
            c.drawBitmap(borderBmp, null, dst, paint)
            return
        }

        // ব্যাকআপ ভেক্টর বর্ডার (যখন রিসোর্স কনটেক্সট অনুপলব্ধ থাকে)
        val frameColor = if (darkPreview) pal.borderStrong else INK_DARK
        val outerRect = RectF(16f, 16f, W - 16f, H - 16f)
        val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frameColor
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frameColor
            style = Paint.Style.STROKE
            strokeWidth = 0.75f
        }
        c.drawRect(outerRect, outerPaint)
        c.drawRect(
            RectF(outerRect.left + 3.5f, outerRect.top + 3.5f, outerRect.right - 3.5f, outerRect.bottom - 3.5f),
            innerPaint
        )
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
        align: Paint.Align = Paint.Align.CENTER,
        strokeW: Float = 0.65f,
        strokeColor: Int = INK_DARK
    ) {
        if (fillColor != null) {
            c.drawRect(l, top, l + w, top + h, Paint().apply {
                color = fillColor
                style = Paint.Style.FILL
            })
        }
        c.drawRect(l, top, l + w, top + h, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = strokeColor
            style = Paint.Style.STROKE
            strokeWidth = strokeW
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
        enFontId: String,
        textColor: Int = INK_DARK,
        strokeW: Float = 0.65f,
        strokeColor: Int = INK_DARK
    ) {
        c.drawRect(l, top, l + w, top + h, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = strokeColor
            style = Paint.Style.STROKE
            strokeWidth = strokeW
        })
        if (text.isEmpty()) return
        val dp = PdfGen.dualPaint(ctx, size, bold, fontId, enFontId, textColor)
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

    private fun drawNoteStrip(
        ctx: Context?,
        c: Canvas,
        text: String,
        l: Float,
        top: Float,
        w: Float,
        h: Float,
        size: Float,
        fontId: String,
        enFontId: String,
        darkPreview: Boolean = false
    ) {
        if (text.isBlank()) return
        val pal = DocPreviewTheme.palette(darkPreview)
        val bgPaint = Paint().apply {
            color = if (darkPreview) pal.subHeaderFill else 0xFFF1F5F9.toInt()
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (darkPreview) pal.borderMedium else 0xFF94A3B8.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 0.55f
        }
        val rect = RectF(l, top, l + w, top + h)
        c.drawRoundRect(rect, 3f, 3f, bgPaint)
        c.drawRoundRect(rect, 3f, 3f, borderPaint)

        val dp = PdfGen.dualPaint(ctx, size, false, fontId, enFontId, if (darkPreview) pal.inkSecondary else INK_MUTED)
        val availW = (w - 10f).coerceAtLeast(24f)
        val availH = (h - 3f).coerceAtLeast(10f)
        var lines = wrapMixedText(text, dp, availW)
        while (lines.size * (dp.textSize * 1.18f) > availH && dp.textSize > 5.0f) {
            dp.textSize -= 0.25f
            lines = wrapMixedText(text, dp, availW)
        }
        val lh = dp.textSize * 1.18f
        val totalTextH = lines.size * lh
        var y = top + (h - totalTextH) / 2f + dp.textSize * 0.88f
        lines.forEach { line ->
            PdfGen.drawMixedText(c, line, l + w / 2f, y, dp, Paint.Align.CENTER)
            y += lh
        }
    }
}
