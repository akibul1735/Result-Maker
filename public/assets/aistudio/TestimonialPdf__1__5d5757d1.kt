package com.kgps.result.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.OutputStream

/**
 * প্রত্যয়নপত্র (Testimonial) PDF.
 *
 * Design = assets/testimonial_bg.jpg (exported from the original PPTX with all text removed).
 * Text    = drawn here at the exact coordinates taken from the PPTX.
 * Page    = 14 x 8.5 inch (1008 x 612 pt), one page per student.
 * All X/Y values below are in INCHES (same numbers as the PPTX); Y is the text baseline.
 */
data class TestimonialData(
    val serial: String,
    val date: String,
    val name: String,
    val father: String,
    val mother: String,
    val dob: String,
    val roll: String,
    val cls: String,
    val session: String
)

object TestimonialPdf {

    private const val PAGE_W = 1008 // 14 in * 72
    private const val PAGE_H = 612  // 8.5 in * 72

    /** Writes one page per item. Caller owns/closes [out]. */
    fun write(context: Context, items: List<TestimonialData>, out: OutputStream) {
        val regular = Typeface.createFromAsset(context.assets, "fonts/NotoSerifBengali-Regular.ttf")
        val bold = Typeface.createFromAsset(context.assets, "fonts/NotoSerifBengali-Bold.ttf")
        val bg = loadBackground(context)
        val doc = PdfDocument()
        try {
            items.forEachIndexed { i, d ->
                val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, i + 1).create())
                drawPage(page.canvas, bg, Pen(page.canvas, regular, bold), d)
                doc.finishPage(page)
            }
            doc.writeTo(out)
        } finally {
            doc.close()
            bg.recycle()
        }
    }

    /** 300 dpi background (4200x2550). Falls back to half size if the phone runs out of memory. */
    private fun loadBackground(context: Context): Bitmap {
        fun decode(sample: Int): Bitmap =
            context.assets.open("testimonial_bg.jpg").use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })!!
            }
        return try { decode(1) } catch (e: OutOfMemoryError) { decode(2) }
    }

    private fun drawPage(c: Canvas, bg: Bitmap, p: Pen, d: TestimonialData) {
        c.drawBitmap(bg, null, RectF(0f, 0f, PAGE_W.toFloat(), PAGE_H.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG))
        val ctr = Paint.Align.CENTER
        val right = Paint.Align.RIGHT

        // ---------- Left stub (x 0.95 .. 3.81) ----------
        p.text("৩৮ নং কটুরাকান্দি সরকারি প্রাথমিক বিদ্যালয়", 2.38f, 0.35f, 12f, true, ctr, 3.1f)
        p.text("উপজেলা: আলফাডাঙ্গা, জেলা: ফরিদপুর।", 2.38f, 0.64f, 12f, false, ctr, 2.9f)
        p.text("স্থাপিত: ১৯৭৩", 2.38f, 0.84f, 12f, false, ctr)
        p.text("প্রত্যয়নপত্র", 2.385f, 1.16f, 14f, true, ctr, 2.4f)

        val stubX = 1.05f
        val stubW = 2.7f
        p.text("সিরিয়াল নম্বর:  ${d.serial}", stubX, 2.25f, 12f, maxWIn = stubW)
        p.text("তারিখ:  ${d.date}", stubX, 2.53f, 12f, maxWIn = stubW)
        p.text("নাম:  ${d.name}", stubX, 3.15f, 12f, maxWIn = stubW)
        p.text("পিতার নাম:  ${d.father}", stubX, 3.45f, 12f, maxWIn = stubW)
        p.text("মাতার নাম:  ${d.mother}", stubX, 3.75f, 12f, maxWIn = stubW)
        p.text("জন্মতারিখ:  ${d.dob}", stubX, 4.05f, 12f, maxWIn = stubW)
        p.text("শ্রেণি:  ${d.cls}", stubX, 4.65f, 12f, maxWIn = stubW)
        p.text("রোল নম্বর:  ${d.roll}", stubX, 4.95f, 12f, maxWIn = stubW)
        p.text("শিক্ষাবর্ষ:  ${d.session}", stubX, 5.25f, 12f, maxWIn = stubW)

        p.text("ছাত্র/ছাত্রীর স্বাক্ষর:", 1.12f, 6.33f, 12f)
        p.text("তারিখ:", 1.12f, 6.65f, 12f)
        p.text("প্রদানকারী শিক্ষকের স্বাক্ষর:", 1.12f, 7.73f, 12f)
        p.text("তারিখ:", 1.12f, 8.05f, 12f)

        // ---------- Certificate header ----------
        p.text("গণপ্রজাতন্ত্রী বাংলাদেশ সরকার", 9.0f, 0.96f, 14f, false, ctr)
        p.text("প্রাথমিক শিক্ষা অধিদপ্তর", 9.0f, 1.18f, 14f, false, ctr)
        p.text("প্রাথমিক ও গণশিক্ষা মন্ত্রণালয়", 9.0f, 1.40f, 14f, false, ctr)
        p.text("৩৮ নং কটুরাকান্দি সরকারি প্রাথমিক বিদ্যালয়", 9.0f, 1.90f, 24f, true, ctr, 8.2f)
        p.text("উপজেলা: আলফাডাঙ্গা, জেলা: ফরিদপুর।", 9.0f, 2.19f, 14f, false, ctr)
        p.text("স্থাপিত: ১৯৭৩", 9.0f, 2.44f, 14f, false, ctr)
        p.text("প্রত্যয়নপত্র", 9.04f, 3.14f, 30f, true, ctr, 3.2f) // inside the scroll banner

        p.text("সিরিয়াল নম্বর:", 4.56f, 3.55f, 14f)
        p.text(d.serial, 5.58f, 3.55f, 12f)
        p.text("তারিখ:", 11.66f, 3.55f, 14f)
        p.text(d.date, 12.15f, 3.55f, 12f)

        // ---------- Body (baselines sit just above the dashed lines) ----------
        val y1 = 4.38f; val y2 = 4.74f; val y3 = 5.09f; val y4 = 5.45f; val y5 = 5.80f

        p.text("এই মর্মে প্রত্যয়ন করা যাচ্ছে যে,", 5.45f, y1)
        p.value(d.name, 7.73f, 13.14f, y1)
        p.text(",", 13.16f, y1)

        p.text("পিতা:", 4.64f, y2)
        p.value(d.father, 5.12f, 8.95f, y2)
        p.text(", মাতা:", 8.97f, y2)
        p.value(d.mother, 9.68f, 13.26f, y2)
        p.text(",", 13.28f, y2)

        p.text("জন্মতারিখ:", 4.64f, y3)
        p.value(d.dob, 5.42f, 7.29f, y3)
        p.text(",", 7.31f, y3)
        p.text("রোল নম্বর:", 8.22f, y3, 14f, false, right)
        p.value(d.roll, 8.24f, 9.23f, y3)
        p.text("এই বিদ্যালয়ে", 10.33f, y3, 14f, false, right)
        p.value(d.session, 10.37f, 11.58f, y3)
        p.text("শিক্ষাবর্ষে", 12.35f, y3, 14f, false, right)
        p.value(d.cls, 12.37f, 13.32f, y3)

        p.text("শ্রেণিতে অধ্যয়ন করেছে। তার স্বভাব চরিত্র ভালো।", 4.64f, y4)
        p.text("আমি তার সর্বাঙ্গীণ সাফল্য কামনা করি।", 5.45f, y5)

        // ---------- Head teacher block ----------
        p.text("(প্রধান শিক্ষক)", 11.39f, 7.00f, 14f, false, ctr)
        p.text("৩৮ নং কটুরাকান্দি সরকারি প্রাথমিক বিদ্যালয়", 11.39f, 7.26f, 14f, false, ctr, 4.2f)
        p.text("আলফাডাঙ্গা, ফরিদপুর।", 11.39f, 7.50f, 14f, false, ctr)
    }

    /** Small helper: text in inches, auto-shrinks to [maxWIn] if given. */
    private class Pen(private val c: Canvas, private val reg: Typeface, private val bold: Typeface) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply { color = Color.BLACK }

        fun text(
            s: String, xIn: Float, yIn: Float, size: Float = 14f, isBold: Boolean = false,
            align: Paint.Align = Paint.Align.LEFT, maxWIn: Float? = null
        ) {
            if (s.isBlank()) return
            paint.typeface = if (isBold) bold else reg
            paint.textSize = size
            paint.textAlign = align
            if (maxWIn != null) {
                val maxPt = maxWIn * 72f
                while (paint.measureText(s) > maxPt && paint.textSize > 8f) paint.textSize -= 0.5f
            }
            c.drawText(s, xIn * 72f, yIn * 72f, paint)
        }

        /** Centered on a dashed line that spans [x1In]..[x2In]. */
        fun value(s: String, x1In: Float, x2In: Float, yIn: Float) =
            text(s, (x1In + x2In) / 2f, yIn, 14f, false, Paint.Align.CENTER, (x2In - x1In) + 0.1f)
    }
}
