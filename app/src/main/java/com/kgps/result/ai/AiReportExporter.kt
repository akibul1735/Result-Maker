package com.kgps.result.ai

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.kgps.result.PdfGen
import com.kgps.result.Settings
import com.kgps.result.bn
import com.kgps.result.fmtEn
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * AI চ্যাটের ছক ও চার্ট কপি, টেক্সট শেয়ার, CSV/Excel (UTF-8 BOM) এবং বাংলা ফন্টসহ A4 PDF এক্সপোর্ট ইঞ্জিন।
 */
object AiReportExporter {

    private val PALETTE = intArrayOf(
        0xFF0F766E.toInt(), // Teal
        0xFF4338CA.toInt(), // Indigo
        0xFF059669.toInt(), // Emerald
        0xFFD97706.toInt(), // Amber
        0xFFE11D48.toInt(), // Rose
        0xFF0284C7.toInt()  // Sky
    )

    private fun colorForKey(key: String, idx: Int): Int = when (key.lowercase().trim()) {
        "teal" -> PALETTE[0]
        "indigo" -> PALETTE[1]
        "emerald", "green" -> PALETTE[2]
        "amber", "orange" -> PALETTE[3]
        "rose", "red" -> PALETTE[4]
        "sky", "blue" -> PALETTE[5]
        else -> PALETTE[idx % PALETTE.size]
    }

    private fun numText(v: Double, unit: String): String {
        val core = if (v % 1.0 == 0.0) bn(v.roundToInt().toString()) else bn(fmtEn(v))
        return if (unit.isNotBlank()) "$core$unit" else core
    }

    fun formatAsShareText(
        structured: StructuredAiResponse,
        schoolName: String = ""
    ): String = buildString {
        if (schoolName.isNotBlank()) appendLine(schoolName)
        appendLine("তারিখ: ${SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())}")
        appendLine()
        appendLine(structured.summaryText)
        if (structured.kpis.isNotEmpty()) {
            appendLine()
            appendLine("— মূল পরিসংখ্যান —")
            structured.kpis.forEach { k ->
                append("• ${k.label}: ${k.value}")
                if (k.subtitle.isNotBlank()) append(" (${k.subtitle})")
                appendLine()
            }
        }
        structured.tables.forEach { t ->
            appendLine()
            appendLine("— ${t.title} —")
            appendLine(t.headers.joinToString(" | "))
            t.rows.forEach { r -> appendLine(r.joinToString(" | ")) }
            if (t.footnote.isNotBlank()) appendLine(t.footnote)
        }
        structured.charts.forEach { c ->
            appendLine()
            appendLine("— ${c.title} (${c.type.labelBn}) —")
            if (c.points.isNotEmpty()) {
                c.points.forEach { p -> appendLine("• ${p.label}: ${numText(p.value, c.unit)}") }
            } else if (c.labels.isNotEmpty() && c.series.isNotEmpty()) {
                c.series.forEach { s ->
                    val line = c.labels.mapIndexed { i, lbl -> "$lbl=${numText(s.values.getOrElse(i) { 0.0 }, c.unit)}" }.joinToString(", ")
                    appendLine("• ${s.name}: $line")
                }
            }
        }
    }.trim()

    fun csvEscape(raw: String): String {
        val cleaned = raw.replace("\r\n", " ").replace("\n", " ")
        return if (cleaned.contains(",") || cleaned.contains("\"") || cleaned.contains(";")) {
            "\"${cleaned.replace("\"", "\"\"")}\""
        } else cleaned
    }

    /**
     * Excel-এ বাংলা ঠিকমতো খোলার জন্য UTF-8 BOM (\uFEFF) সহ CSV তৈরি করে।
     */
    fun buildCsvContent(
        structured: StructuredAiResponse,
        schoolName: String = ""
    ): String = buildString {
        append('\uFEFF')
        if (schoolName.isNotBlank()) appendLine(csvEscape(schoolName))
        appendLine("তারিখ,${csvEscape(SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date()))}")
        appendLine()
        if (structured.kpis.isNotEmpty()) {
            appendLine("মূল পরিসংখ্যান")
            appendLine("শিরোনাম,মান,বিবরণ")
            structured.kpis.forEach { k ->
                appendLine("${csvEscape(k.label)},${csvEscape(k.value)},${csvEscape(k.subtitle)}")
            }
            appendLine()
        }
        structured.tables.forEach { t ->
            appendLine(csvEscape(t.title))
            appendLine(t.headers.joinToString(",") { csvEscape(it) })
            t.rows.forEach { r -> appendLine(r.joinToString(",") { csvEscape(it) }) }
            if (t.footnote.isNotBlank()) appendLine(csvEscape(t.footnote))
            appendLine()
        }
        structured.charts.forEach { c ->
            appendLine("${csvEscape(c.title)} (${csvEscape(c.type.labelBn)})")
            if (c.points.isNotEmpty()) {
                appendLine("লেবেল,মান")
                c.points.forEach { p -> appendLine("${csvEscape(p.label)},${csvEscape(numText(p.value, c.unit))}") }
            } else if (c.labels.isNotEmpty() && c.series.isNotEmpty()) {
                appendLine((listOf("ধারা") + c.labels).joinToString(",") { csvEscape(it) })
                c.series.forEach { s ->
                    val vals = c.labels.indices.map { i -> numText(s.values.getOrElse(i) { 0.0 }, c.unit) }
                    appendLine((listOf(s.name) + vals).joinToString(",") { csvEscape(it) })
                }
            }
            appendLine()
        }
    }

    fun copyToClipboard(ctx: Context, structured: StructuredAiResponse, schoolName: String) {
        val text = formatAsShareText(structured, schoolName)
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("AI Report", text))
    }

    fun shareText(ctx: Context, structured: StructuredAiResponse, schoolName: String) {
        val text = formatAsShareText(structured, schoolName)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        ctx.startActivity(Intent.createChooser(intent, "রিপোর্ট শেয়ার করুন"))
    }

    private fun reportsDir(ctx: Context): File =
        File(ctx.cacheDir, "ai_reports").apply { if (!exists()) mkdirs() }

    fun shareCsv(ctx: Context, structured: StructuredAiResponse, schoolName: String): File {
        val file = File(reportsDir(ctx), "ai_report_${System.currentTimeMillis()}.csv")
        file.writeText(buildCsvContent(structured, schoolName), Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(intent, "CSV / Excel ফাইল শেয়ার করুন"))
        return file
    }

    fun exportAndSharePdf(
        ctx: Context,
        structured: StructuredAiResponse,
        settings: Settings
    ): File {
        val pageW = 595
        val pageH = 842
        val margin = 34f
        val contentW = pageW - margin * 2

        val regularTf = PdfGen.resolveTypeface(ctx, settings.pdfFont, false)
        val boldTf = PdfGen.resolveTypeface(ctx, settings.pdfFont, true)

        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
        var canvas = page.canvas
        var y = margin

        fun newPage() {
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
            canvas = page.canvas
            y = margin
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > pageH - margin) newPage()
        }

        // Header banner
        val headerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F766E") }
        canvas.drawRoundRect(RectF(margin, y, margin + contentW, y + 54f), 8f, 8f, headerBg)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = boldTf
            textSize = 15f
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CCFBF1")
            typeface = regularTf
            textSize = 9.5f
        }
        val schoolTitle = settings.school.ifBlank { "বিদ্যালয়ের স্মার্ট AI প্রতিবেদন" }
        canvas.drawText(schoolTitle, margin + 14f, y + 24f, titlePaint)
        val dateStr = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
        canvas.drawText("তৈরির তারিখ: $dateStr · স্মার্ট ডেটা বিশ্লেষণ প্রতিবেদন", margin + 14f, y + 41f, subPaint)
        y += 68f

        // Summary text block (multi-line StaticLayout)
        val bodyTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            typeface = regularTf
            textSize = 10.5f
        }
        @Suppress("DEPRECATION")
        val summaryLayout = StaticLayout.Builder.obtain(
            structured.summaryText, 0, structured.summaryText.length, bodyTp, contentW.toInt()
        ).setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(2f, 1.15f).build()
        ensureSpace(summaryLayout.height + 10f)
        canvas.save()
        canvas.translate(margin, y)
        summaryLayout.draw(canvas)
        canvas.restore()
        y += summaryLayout.height + 14f

        // KPI Cards
        if (structured.kpis.isNotEmpty()) {
            val cols = minOf(3, structured.kpis.size)
            val gap = 8f
            val cardW = (contentW - gap * (cols - 1)) / cols
            structured.kpis.chunked(cols).forEach { row ->
                ensureSpace(52f)
                row.forEachIndexed { idx, kpi ->
                    val x = margin + idx * (cardW + gap)
                    val accent = colorForKey(kpi.tone.id, idx)
                    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(24, Color.red(accent), Color.green(accent), Color.blue(accent))
                    }
                    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = accent
                        style = Paint.Style.STROKE
                        strokeWidth = 0.8f
                    }
                    val r = RectF(x, y, x + cardW, y + 44f)
                    canvas.drawRoundRect(r, 6f, 6f, bgPaint)
                    canvas.drawRoundRect(r, 6f, 6f, borderPaint)
                    canvas.drawText(kpi.label.take(22), x + 8f, y + 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#475569"); typeface = regularTf; textSize = 8.5f
                    })
                    canvas.drawText(kpi.value.take(18), x + 8f, y + 34f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = accent; typeface = boldTf; textSize = 13f
                    })
                }
                y += 54f
            }
        }

        // Charts rendered as crisp Bitmaps
        structured.charts.filter { it.hasRenderableData }.forEach { chart ->
            val bmp = renderChartBitmap(chart, regularTf, boldTf)
            if (bmp != null) {
                val drawH = contentW * (bmp.height.toFloat() / bmp.width.toFloat())
                ensureSpace(drawH + 14f)
                canvas.drawBitmap(bmp, null, RectF(margin, y, margin + contentW, y + drawH), Paint(Paint.FILTER_BITMAP_FLAG))
                bmp.recycle()
                y += drawH + 14f
            }
        }

        // Tables with auto-pagination
        structured.tables.forEach { table ->
            val accent = colorForKey(table.tone.id, 0)
            val cols = table.headers.size.coerceAtLeast(1)
            val colW = contentW / cols
            val rowH = 22f
            ensureSpace(rowH * 3)

            canvas.drawText(table.title, margin, y + 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accent; typeface = boldTf; textSize = 11.5f
            })
            y += 18f

            fun drawHeaderRow() {
                canvas.drawRect(margin, y, margin + contentW, y + rowH, Paint().apply { color = accent })
                val hp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE; typeface = boldTf; textSize = 8.8f
                }
                table.headers.forEachIndexed { idx, h ->
                    canvas.drawText(h.take(16), margin + idx * colW + 5f, y + 14.5f, hp)
                }
                y += rowH
            }

            drawHeaderRow()
            val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E293B"); typeface = regularTf; textSize = 8.6f
            }
            val linePaint = Paint().apply { color = Color.parseColor("#CBD5E1"); strokeWidth = 0.6f }
            table.rows.forEachIndexed { rIdx, row ->
                if (y + rowH > pageH - margin) {
                    newPage()
                    drawHeaderRow()
                }
                if (rIdx % 2 == 1) {
                    canvas.drawRect(
                        margin, y, margin + contentW, y + rowH,
                        Paint().apply { color = Color.argb(14, Color.red(accent), Color.green(accent), Color.blue(accent)) }
                    )
                }
                table.headers.indices.forEach { cIdx ->
                    val cell = row.getOrElse(cIdx) { "" }
                    canvas.drawText(cell.take(18), margin + cIdx * colW + 5f, y + 14.5f, cellPaint)
                }
                canvas.drawLine(margin, y + rowH, margin + contentW, y + rowH, linePaint)
                y += rowH
            }
            y += 14f
        }

        doc.finishPage(page)
        val outFile = File(reportsDir(ctx), "ai_report_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()

        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", outFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(intent, "PDF প্রিন্ট / শেয়ার করুন"))
        return outFile
    }

    private fun renderChartBitmap(chart: AiChartBlock, regularTf: Typeface, boldTf: Typeface): Bitmap? {
        val w = 1040
        val h = 440
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.WHITE)

        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1"); style = Paint.Style.STROKE; strokeWidth = 2f
        }
        c.drawRoundRect(RectF(2f, 2f, w - 2f, h - 2f), 16f, 16f, border)
        c.drawText(chart.title, 28f, 44f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A"); typeface = boldTf; textSize = 26f
        })

        when (chart.type) {
            AiChartType.BAR -> {
                val pts = if (chart.points.isNotEmpty()) chart.points else {
                    val s = chart.series.firstOrNull()
                    chart.labels.mapIndexed { i, lbl -> AiChartPoint(lbl, s?.values?.getOrElse(i) { 0.0 } ?: 0.0) }
                }
                if (pts.isEmpty()) return bmp
                val maxVal = pts.maxOf { max(0.0, it.value) }.takeIf { it > 0.0 } ?: 1.0
                val left = 48f; val right = w - 48f; val top = 84f; val bottom = h - 72f
                val slot = (right - left) / pts.size
                val barW = (slot * 0.56f).coerceIn(24f, 100f)
                pts.forEachIndexed { idx, pt ->
                    val ratio = (max(0.0, pt.value) / maxVal).toFloat().coerceIn(0f, 1f)
                    val bh = max(ratio * (bottom - top), if (pt.value > 0) 8f else 0f)
                    val bx = left + idx * slot + (slot - barW) / 2f
                    val col = colorForKey(pt.colorKey, idx)
                    c.drawRoundRect(RectF(bx, bottom - bh, bx + barW, bottom), 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col })
                    c.drawText(numText(pt.value, chart.unit), bx + barW / 2f, bottom - bh - 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = col; typeface = boldTf; textSize = 18f; textAlign = Paint.Align.CENTER
                    })
                    c.drawText(pt.label.take(10), bx + barW / 2f, bottom + 28f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#334155"); typeface = regularTf; textSize = 18f; textAlign = Paint.Align.CENTER
                    })
                }
            }
            AiChartType.PIE, AiChartType.DONUT -> {
                val pts = chart.points.filter { it.value > 0 }
                if (pts.isEmpty()) return bmp
                val total = pts.sumOf { it.value }.takeIf { it > 0 } ?: 1.0
                val cx = 250f; val cy = 240f; val rad = 140f
                val oval = RectF(cx - rad, cy - rad, cx + rad, cy + rad)
                var start = -90f
                pts.forEachIndexed { idx, pt ->
                    val sweep = ((pt.value / total) * 360.0).toFloat()
                    val col = colorForKey(pt.colorKey, idx)
                    c.drawArc(oval, start + 0.5f, (sweep - 1f).coerceAtLeast(1f), true, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col })
                    start += sweep
                }
                if (chart.type == AiChartType.DONUT) {
                    c.drawCircle(cx, cy, rad * 0.54f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
                    c.drawText(chart.centerLabel.ifBlank { bn(fmtEn(total)) }, cx, cy + 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#0F172A"); typeface = boldTf; textSize = 22f; textAlign = Paint.Align.CENTER
                    })
                }
                var ly = 115f
                pts.take(8).forEachIndexed { idx, pt ->
                    val col = colorForKey(pt.colorKey, idx)
                    val pct = (pt.value * 100.0 / total)
                    c.drawCircle(470f, ly - 7f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col })
                    c.drawText("${pt.label}: ${numText(pt.value, chart.unit)} (${bn(fmtEn(pct))}%)", 492f, ly, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#1E293B"); typeface = regularTf; textSize = 21f
                    })
                    ly += 38f
                }
            }
            AiChartType.LINE -> {
                val labels = if (chart.labels.isNotEmpty()) chart.labels else chart.points.map { it.label }
                val series = if (chart.series.isNotEmpty()) chart.series else listOf(AiChartSeries(chart.title, AiTone.SKY, chart.points.map { it.value }))
                if (labels.isEmpty() || series.isEmpty()) return bmp
                val maxVal = series.flatMap { it.values }.maxOrNull()?.takeIf { it > 0 } ?: 1.0
                val left = 56f; val right = w - 56f; val top = 88f; val bottom = h - 72f
                val count = labels.size
                val gridPaint = Paint().apply { color = Color.parseColor("#E2E8F0"); strokeWidth = 1.5f }
                for (g in 0..3) {
                    val gy = top + (bottom - top) * g / 3f
                    c.drawLine(left, gy, right, gy, gridPaint)
                }
                series.forEachIndexed { sIdx, s ->
                    val col = colorForKey(s.tone.id, sIdx)
                    val path = Path()
                    labels.indices.forEach { idx ->
                        val v = s.values.getOrElse(idx) { 0.0 }
                        val px = if (count <= 1) (left + right) / 2f else left + ((right - left) * idx / (count - 1))
                        val py = bottom - ((max(0.0, v) / maxVal).toFloat().coerceIn(0f, 1f) * (bottom - top))
                        if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = col; style = Paint.Style.STROKE; strokeWidth = 5f
                    })
                    labels.indices.forEach { idx ->
                        val v = s.values.getOrElse(idx) { 0.0 }
                        val px = if (count <= 1) (left + right) / 2f else left + ((right - left) * idx / (count - 1))
                        val py = bottom - ((max(0.0, v) / maxVal).toFloat().coerceIn(0f, 1f) * (bottom - top))
                        c.drawCircle(px, py, 7f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col })
                        if (sIdx == 0) {
                            c.drawText(labels[idx].take(8), px, bottom + 30f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = Color.parseColor("#334155"); typeface = regularTf; textSize = 18f; textAlign = Paint.Align.CENTER
                            })
                        }
                    }
                }
            }
        }
        return bmp
    }
}
