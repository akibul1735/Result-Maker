package com.kgps.result

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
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

data class ChildSurveyGuidePdfPayload(
    val surveyYear: Int,
    val settings: Settings
)

object ChildSurveyGuidePdfGen {
    const val PAGE_W = 595
    const val PAGE_H = 842

    private data class GuidePalette(
        val paperBg: Int,
        val ink: Int,
        val mutedInk: Int,
        val teal: Int,
        val tealSoft: Int,
        val indigo: Int,
        val indigoSoft: Int,
        val emerald: Int,
        val emeraldSoft: Int,
        val amber: Int,
        val amberSoft: Int,
        val rose: Int,
        val roseSoft: Int,
        val cardBg: Int,
        val cardBorder: Int
    )

    private fun palette(darkPreview: Boolean): GuidePalette {
        val docPal = DocPreviewTheme.palette(darkPreview)
        return if (darkPreview) {
            GuidePalette(
                paperBg = docPal.paperBg,
                ink = docPal.inkPrimary,
                mutedInk = docPal.inkMuted,
                teal = 0xFF2DD4BF.toInt(),
                tealSoft = 0xFF134E4A.toInt(),
                indigo = 0xFF818CF8.toInt(),
                indigoSoft = 0xFF1E1B4B.toInt(),
                emerald = 0xFF34D399.toInt(),
                emeraldSoft = 0xFF064E3B.toInt(),
                amber = 0xFFFBBF24.toInt(),
                amberSoft = 0xFF451A03.toInt(),
                rose = 0xFFFB7185.toInt(),
                roseSoft = 0xFF4C0519.toInt(),
                cardBg = 0xFF1E293B.toInt(),
                cardBorder = docPal.borderMedium
            )
        } else {
            GuidePalette(
                paperBg = Color.WHITE,
                ink = 0xFF0F172A.toInt(),
                mutedInk = 0xFF475569.toInt(),
                teal = 0xFF0F766E.toInt(),
                tealSoft = 0xFFCCFBF1.toInt(),
                indigo = 0xFF4338CA.toInt(),
                indigoSoft = 0xFFE0E7FF.toInt(),
                emerald = 0xFF047857.toInt(),
                emeraldSoft = 0xFFD1FAE5.toInt(),
                amber = 0xFFB45309.toInt(),
                amberSoft = 0xFFFEF3C7.toInt(),
                rose = 0xFFBE123C.toInt(),
                roseSoft = 0xFFFFE4E6.toInt(),
                cardBg = 0xFFF8FAFC.toInt(),
                cardBorder = 0xFFCBD5E1.toInt()
            )
        }
    }

    fun pageCount(@Suppress("UNUSED_PARAMETER") payload: ChildSurveyGuidePdfPayload): Int = 2

    fun renderPageBitmap(
        ctx: Context?,
        payload: ChildSurveyGuidePdfPayload,
        pageIndex: Int,
        scale: Float = 2.5f,
        darkPreview: Boolean = false
    ): Bitmap {
        val effScale = scale.coerceIn(1f, 4f)
        val bmpW = (PAGE_W * effScale).toInt().coerceAtLeast(1)
        val bmpH = (PAGE_H * effScale).toInt().coerceAtLeast(1)
        val pal = palette(darkPreview)
        val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(pal.paperBg)
        c.scale(effScale, effScale)
        drawPage(ctx, c, payload, pageIndex, darkPreview)
        return bmp
    }

    fun renderPageRegionBitmap(
        ctx: Context?,
        payload: ChildSurveyGuidePdfPayload,
        pageIndex: Int,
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

        val srcX = u0 * PAGE_W
        val srcY = v0 * PAGE_H
        val srcW = (u1 - u0) * PAGE_W
        val srcH = (v1 - v0) * PAGE_H
        val rawW = (srcW * scale).toInt().coerceAtLeast(1)
        val rawH = (srcH * scale).toInt().coerceAtLeast(1)
        val maxDim = 3072f
        val clampRatio = minOf(1f, maxDim / rawW.toFloat(), maxDim / rawH.toFloat())
        val effScale = (scale * clampRatio).coerceAtLeast(1f)

        val bmpW = (srcW * effScale).toInt().coerceAtLeast(1)
        val bmpH = (srcH * effScale).toInt().coerceAtLeast(1)
        val pal = palette(darkPreview)
        val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(pal.paperBg)
        c.scale(effScale, effScale)
        c.translate(-srcX, -srcY)
        drawPage(ctx, c, payload, pageIndex, darkPreview)
        return bmp
    }

    fun write(
        ctx: Context,
        payload: ChildSurveyGuidePdfPayload,
        out: OutputStream
    ) {
        val doc = PdfDocument()
        try {
            val total = pageCount(payload)
            for (idx in 0 until total) {
                val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, idx + 1).create())
                page.canvas.drawColor(Color.WHITE)
                drawPage(ctx, page.canvas, payload, idx, darkPreview = false)
                doc.finishPage(page)
            }
            doc.writeTo(out)
        } finally {
            doc.close()
        }
    }

    fun print(
        ctx: Context,
        payload: ChildSurveyGuidePdfPayload,
        jobName: String
    ) {
        val printManager = ctx.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val total = pageCount(payload)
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
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(total)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        write(ctx, payload, out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        val attrs = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .build()
        printManager.print(jobName, adapter, attrs)
    }

    private fun drawPage(
        ctx: Context?,
        c: Canvas,
        payload: ChildSurveyGuidePdfPayload,
        pageIndex: Int,
        darkPreview: Boolean
    ) {
        val pal = palette(darkPreview)
        val bnFont = payload.settings.pdfFont.ifBlank { "noto_serif" }
        val enFont = payload.settings.pdfEnglishFont.ifBlank { "times_new_roman" }
        if (pageIndex == 0) {
            drawPage1Workflow(ctx, c, payload, pal, bnFont, enFont)
        } else {
            drawPage2SchoolMatch(ctx, c, payload, pal, bnFont, enFont)
        }
    }

    private fun drawPage1Workflow(
        ctx: Context?,
        c: Canvas,
        payload: ChildSurveyGuidePdfPayload,
        pal: GuidePalette,
        bnFont: String,
        enFont: String
    ) {
        val marginX = 24f
        val contentW = PAGE_W - marginX * 2f
        val school = payload.settings.school.trim().ifBlank { "বিদ্যালয় জরিপ নির্দেশিকা" }
        val yearBn = bn(payload.surveyYear.toString())

        // 1. Header Banner
        var y = 20f
        drawRoundedBox(c, marginX, y, contentW, 56f, 10f, pal.tealSoft, pal.teal, 1.2f)
        drawTextBlock(
            ctx, c, "মাঠ জরিপ পরবর্তী ধাপ ও ব্যবহার নির্দেশিকা (চিত্র ও উদাহরণসহ)",
            marginX + 12f, y + 7f, contentW - 24f, 18f, 12.2f,
            bold = true, color = pal.teal, bnFont = bnFont, enFont = enFont
        )
        drawTextBlock(
            ctx, c, "$school   |   জরিপ শিক্ষাবর্ষ: $yearBn   |   পৃষ্ঠা ১/২",
            marginX + 12f, y + 29f, contentW - 24f, 16f, 8.8f,
            bold = false, color = pal.ink, bnFont = bnFont, enFont = enFont
        )
        y += 66f

        // 2. Visual 4-Step Flowchart Diagram
        drawRoundedBox(c, marginX, y, contentW, 92f, 10f, pal.cardBg, pal.cardBorder, 0.9f)
        drawTextBlock(
            ctx, c, "এক নজরে জরিপ সম্পন্ন করার ৪টি ধাপ (প্রবাহচিত্র)",
            marginX + 10f, y + 6f, contentW - 20f, 14f, 9.2f,
            bold = true, color = pal.ink, bnFont = bnFont, enFont = enFont
        )

        val steps = listOf(
            Triple("১", "এন্ট্রি / আমদানি", pal.teal to pal.tealSoft),
            Triple("২", "স্কুল মিল (মিলাও)", pal.indigo to pal.indigoSoft),
            Triple("৩", "অডিট ও নিশ্চিত", pal.amber to pal.amberSoft),
            Triple("৪", "ছক ও PDF বের", pal.emerald to pal.emeraldSoft)
        )
        val subLabels = listOf(
            "শিশু ও খানা যোগ",
            "মূল তালিকার সাথে মিল",
            "অসম্পূর্ণ ০ করা",
            "ছক-১, ছক-২, গতিবিধি"
        )
        val boxGap = 14f
        val boxW = (contentW - 20f - boxGap * 3f) / 4f
        val boxY = y + 25f
        val boxH = 56f
        steps.forEachIndexed { idx, (num, title, colors) ->
            val bx = marginX + 10f + idx * (boxW + boxGap)
            drawRoundedBox(c, bx, boxY, boxW, boxH, 8f, colors.second, colors.first, 1.1f)
            // Circle badge
            val badgeR = 10f
            val badgeCx = bx + boxW / 2f
            val badgeCy = boxY + 13f
            c.drawCircle(badgeCx, badgeCy, badgeR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors.first })
            drawCenteredSingleLine(ctx, c, num, badgeCx, badgeCy + 3.5f, 9.5f, true, Color.WHITE, bnFont, enFont)
            drawTextBlock(
                ctx, c, title,
                bx + 4f, boxY + 25f, boxW - 8f, 14f, 8.0f,
                bold = true, align = Paint.Align.CENTER, color = colors.first, bnFont = bnFont, enFont = enFont
            )
            drawTextBlock(
                ctx, c, subLabels[idx],
                bx + 4f, boxY + 39f, boxW - 8f, 13f, 7.0f,
                bold = false, align = Paint.Align.CENTER, color = pal.mutedInk, bnFont = bnFont, enFont = enFont
            )
            if (idx < 3) {
                drawRightArrow(c, bx + boxW + 2f, boxY + boxH / 2f, bx + boxW + boxGap - 2f, pal.mutedInk)
            }
        }
        y += 102f

        // 3. Detailed Step Cards with Real Examples
        data class StepGuide(
            val badge: String,
            val title: String,
            val accent: Int,
            val soft: Int,
            val actionText: String,
            val exampleText: String
        )
        val cards = listOf(
            StepGuide(
                badge = "ধাপ ১",
                title = "মাঠের তথ্য জরিপে তোলা (শিশু ও খানা)",
                accent = pal.teal,
                soft = pal.tealSoft,
                actionText = "• 'শিশু' ট্যাবের '+' বাটনে অথবা মেনুর 'জন্ম সনদ স্ক্যান' / 'Excel-CSV আমদানি' দিয়ে সব শিশুর নাম, পিতা, মাতা, জন্মতারিখ/বয়স, লিঙ্গ, গ্রাম, বিশেষ চাহিদা ও অবস্থা (নিজ বিদ্যালয় / অন্য বিদ্যালয় / অভর্তি / ঝরে পড়া) দিন।",
                exampleText = "উদাহরণ: 'রোহান' ও 'মীম'—দুইজনেরই পিতা মোঃ লিয়াকত শেখ, মাতা হীরা খাতুন ও গ্রাম হেলেঞ্চাহাটি দিলে অ্যাপ নিজেই ১টি খানা (সদস্য ৪ জন) তৈরি করে একসাথে জুড়ে দেবে।"
            ),
            StepGuide(
                badge = "ধাপ ২",
                title = "স্কুল মিল / মিলাও দিয়ে নিজ বিদ্যালয় সমন্বয় করা",
                accent = pal.indigo,
                soft = pal.indigoSoft,
                actionText = "• 'মিলাও' বাটন চেপে 'মিল পাওয়া গেছে' ট্যাব থেকে নিজ বিদ্যালয়ের শিশুদের 'বয়স ও শ্রেণি আপডেট' করুন এবং 'জরিপে নেই' ট্যাব থেকে বাদ পড়া ছাত্র-ছাত্রীদের 'জরিপ এলাকায় যোগ' বা 'বাহির থেকে আগত' হিসেবে যুক্ত করুন।",
                exampleText = "উদাহরণ: জরিপে তানভীর ৩য় শ্রেণিতে ছিল, কিন্তু স্কুলে ৪র্থ শ্রেণিতে উঠেছে—'মিলাও' চাপলে মূল স্কুলের ডেটা ঠিক রেখে শুধু জরিপে শ্রেণি ৪র্থ, রোল ও বয়স আপডেট হয়ে যাবে।"
            ),
            StepGuide(
                badge = "ধাপ ৩",
                title = "অসম্পূর্ণ তথ্য ঠিক করা, অডিট ও হোল্ড/নিশ্চিত",
                accent = pal.amber,
                soft = pal.amberSoft,
                actionText = "• উপরের 'তথ্য অসম্পূর্ণ' কার্ডে ক্লিক করে যাদের বয়স বা শ্রেণি বাকি আছে সেগুলো পূরণ করুন। 'বিশ্লেষণ' ট্যাবে অডিট দেখুন। হদিস না পাওয়া শিশুদের 'ভাসমান (হোল্ড)' এ রাখুন এবং যাচাই শেষে কার্ডের টিক চিহ্নে 'নিশ্চিত' করুন।",
                exampleText = "উদাহরণ: ২টি শিশুর জন্মতারিখ ছিল না বলে 'অসম্পূর্ণ' দেখাচ্ছিল; জন্মতারিখ বসাতেই অসম্পূর্ণ ০ হবে এবং তারা বয়সভিত্তিক ছকে (যেমন ৭+) ঠিক ঘরে চলে যাবে।"
            ),
            StepGuide(
                badge = "ধাপ ৪",
                title = "সরকারি ছক দেখা, কোহর্ট ও চূড়ান্ত PDF তৈরি",
                accent = pal.emerald,
                soft = pal.emeraldSoft,
                actionText = "• 'ছক' ট্যাবে ছক-১ (সাধারণ), ছক-২ (CWSN), গতিবিধি ছক এবং ঝরে পড়ার কোহর্ট তথ্য যাচাই ও সংরক্ষণ করুন। এরপর 'PDF' ট্যাব থেকে বয়সভিত্তিক রিপোর্ট, খানা ছক, ১৩ কলাম ফর্ম ও সরকারি ছক প্রিন্ট/সেভ করুন।",
                exampleText = "উদাহরণ: 'PDF' ট্যাবে গিয়ে 'বয়সভিত্তিক রিপোর্ট ও প্রিভিউ' বা 'সরকারি ছক PDF সেভ' করলে জেলা/উপজেলা ও ক্লাস্টারের নামসহ প্রস্তুত রিপোর্ট ফোনে সেভ হবে।"
            )
        )

        cards.forEach { card ->
            val cardH = 118f
            drawRoundedBox(c, marginX, y, contentW, cardH, 9f, Color.WHITE, card.accent, 0.9f)
            // Left accent stripe
            drawRoundedBox(c, marginX, y, 6f, cardH, 3f, card.accent, card.accent, 0f)
            // Badge + Title
            drawRoundedBox(c, marginX + 14f, y + 8f, 44f, 16f, 5f, card.soft, card.accent, 0.8f)
            drawTextBlock(
                ctx, c, card.badge,
                marginX + 14f, y + 8f, 44f, 16f, 8.0f,
                bold = true, align = Paint.Align.CENTER, color = card.accent, bnFont = bnFont, enFont = enFont
            )
            drawTextBlock(
                ctx, c, card.title,
                marginX + 64f, y + 8f, contentW - 76f, 17f, 9.6f,
                bold = true, color = pal.ink, bnFont = bnFont, enFont = enFont
            )
            // Action
            drawTextBlock(
                ctx, c, card.actionText,
                marginX + 14f, y + 29f, contentW - 24f, 42f, 8.2f,
                bold = false, color = pal.ink, bnFont = bnFont, enFont = enFont
            )
            // Example highlight box
            drawRoundedBox(c, marginX + 14f, y + 73f, contentW - 24f, 38f, 6f, card.soft, pal.cardBorder, 0.5f)
            drawTextBlock(
                ctx, c, card.exampleText,
                marginX + 20f, y + 76f, contentW - 36f, 32f, 7.8f,
                bold = false, color = pal.ink, bnFont = bnFont, enFont = enFont
            )
            y += cardH + 8f
        }

        // 4. Mandatory Checklist Footer Box
        val checkH = 114f
        drawRoundedBox(c, marginX, y, contentW, checkH, 9f, pal.roseSoft, pal.rose, 1.0f)
        drawTextBlock(
            ctx, c, "অবশ্যই করণীয় চেকলিস্ট (চূড়ান্ত PDF বের করার আগে)",
            marginX + 12f, y + 7f, contentW - 24f, 16f, 9.5f,
            bold = true, color = pal.rose, bnFont = bnFont, enFont = enFont
        )
        val checks = listOf(
            "✓ 'তথ্য অসম্পূর্ণ' সংখ্যা ০ করুন (সবার বয়স/জন্মতারিখ ও শ্রেণি পূরণ করুন)",
            "✓ 'মিলাও' থেকে নিজ বিদ্যালয়ের শিশুদের আপডেট করুন এবং জরিপে বাদ পড়া ছাত্রদের যোগ করুন",
            "✓ ৬+ বছর বয়সী অভর্তি বা ঝরে পড়া শিশুদের কারণ লিখুন (অডিটে সতর্কতা থাকলে ঠিক করুন)",
            "✓ 'ছক' ট্যাবের নিচে ৫ বছর কোহর্ট (ঝরে পড়া) ঘর পূরণ থাকলে সংরক্ষণ করে তবেই PDF বের করুন"
        )
        var cy = y + 27f
        checks.forEach { line ->
            drawTextBlock(
                ctx, c, line,
                marginX + 14f, cy, contentW - 28f, 18f, 8.2f,
                bold = false, color = pal.ink, bnFont = bnFont, enFont = enFont
            )
            cy += 19f
        }
    }

    private fun drawPage2SchoolMatch(
        ctx: Context?,
        c: Canvas,
        payload: ChildSurveyGuidePdfPayload,
        pal: GuidePalette,
        bnFont: String,
        enFont: String
    ) {
        val marginX = 24f
        val contentW = PAGE_W - marginX * 2f

        var y = 20f
        drawRoundedBox(c, marginX, y, contentW, 48f, 10f, pal.indigoSoft, pal.indigo, 1.2f)
        drawTextBlock(
            ctx, c, "'স্কুল মিল / মিলাও' ও বিশেষ ব্যবস্থাপনা — চিত্রসহ উদাহরণ",
            marginX + 12f, y + 6f, contentW - 24f, 18f, 12.0f,
            bold = true, color = pal.indigo, bnFont = bnFont, enFont = enFont
        )
        drawTextBlock(
            ctx, c, "গুরুত্বপূর্ণ: 'মিলাও' শুধু জরিপের তথ্য আপডেট করে — আপনার বিদ্যালয়ের মূল শিক্ষার্থী তালিকা অপরিবর্তিত থাকে (পৃষ্ঠা ২/২)",
            marginX + 12f, y + 27f, contentW - 24f, 15f, 8.2f,
            bold = false, color = pal.ink, bnFont = bnFont, enFont = enFont
        )
        y += 58f

        // Section A: Tab 1 (মিল পাওয়া গেছে)
        val secAH = 296f
        drawRoundedBox(c, marginX, y, contentW, secAH, 10f, pal.cardBg, pal.indigo, 1.0f)
        drawTextBlock(
            ctx, c, "১. ট্যাব-১: 'মিল পাওয়া গেছে' (যারা জরিপেও আছে, স্কুলেও ভর্তি আছে)",
            marginX + 12f, y + 8f, contentW - 24f, 16f, 10.0f,
            bold = true, color = pal.indigo, bnFont = bnFont, enFont = enFont
        )
        drawTextBlock(
            ctx, c, "অ্যাপ স্বয়ংক্রিয়ভাবে জন্মনিবন্ধন, নাম+পিতা অথবা নাম+মোবাইল/জন্মতারিখ মিলিয়ে তালিকা দেখায়। নিচে উদাহরণ দেখুন:",
            marginX + 12f, y + 26f, contentW - 24f, 15f, 8.1f,
            bold = false, color = pal.mutedInk, bnFont = bnFont, enFont = enFont
        )

        // Mock Match Card
        val mockY = y + 46f
        drawRoundedBox(c, marginX + 14f, mockY, contentW - 28f, 68f, 8f, Color.WHITE, pal.cardBorder, 0.9f)
        drawTextBlock(
            ctx, c, "তানভীর শেখ",
            marginX + 24f, mockY + 7f, 200f, 15f, 9.6f, bold = true, color = pal.ink, bnFont = bnFont, enFont = enFont
        )
        drawRoundedBox(c, marginX + contentW - 150f, mockY + 6f, 126f, 16f, 5f, pal.tealSoft, pal.teal, 0.7f)
        drawTextBlock(
            ctx, c, "নাম ও পিতার নাম মিলেছে",
            marginX + contentW - 150f, mockY + 6f, 126f, 16f, 7.6f, bold = true, align = Paint.Align.CENTER, color = pal.teal, bnFont = bnFont, enFont = enFont
        )
        drawTextBlock(
            ctx, c, "জরিপ: ৩য় (রোল ৩৩), বয়স ৭+   --->   স্কুল: ৪র্থ (রোল ৭), বয়স ৮+",
            marginX + 24f, mockY + 25f, contentW - 48f, 15f, 8.4f, bold = true, color = pal.indigo, bnFont = bnFont, enFont = enFont
        )
        // Mock Buttons inside card
        val mBtnW = (contentW - 60f) / 2f
        drawRoundedBox(c, marginX + 24f, mockY + 43f, mBtnW, 19f, 5f, Color.WHITE, pal.mutedInk, 0.9f)
        drawTextBlock(
            ctx, c, "শুধু বয়স আপডেট",
            marginX + 24f, mockY + 43f, mBtnW, 19f, 8.0f, bold = true, align = Paint.Align.CENTER, color = pal.ink, bnFont = bnFont, enFont = enFont
        )
        drawRoundedBox(c, marginX + 36f + mBtnW, mockY + 43f, mBtnW, 19f, 5f, pal.indigo, pal.indigo, 0f)
        drawTextBlock(
            ctx, c, "বয়স ও শ্রেণি আপডেট (প্রস্তাবিত)",
            marginX + 36f + mBtnW, mockY + 43f, mBtnW, 19f, 8.0f, bold = true, align = Paint.Align.CENTER, color = Color.WHITE, bnFont = bnFont, enFont = enFont
        )

        // Two comparison result boxes below mock card
        val compY = mockY + 78f
        val compW = (contentW - 36f) / 2f
        val compH = 158f

        // Left: Age Only
        drawRoundedBox(c, marginX + 14f, compY, compW, compH, 8f, Color.WHITE, pal.mutedInk, 0.85f)
        drawTextBlock(
            ctx, c, "'শুধু বয়স আপডেট' চাপলে কী হবে?",
            marginX + 22f, compY + 8f, compW - 16f, 15f, 8.7f, bold = true, color = pal.ink, bnFont = bnFont, enFont = enFont
        )
        drawTextBlock(
            ctx, c,
            "• স্কুলের জন্মতারিখ অনুযায়ী জরিপে বয়স ৮+ বসবে।\n" +
                "• জন্মনিবন্ধন/লিঙ্গ/CWSN ফাঁকা থাকলে পূরণ হবে।\n" +
                "• শিশুটি স্কুলের সাথে লিংক ও 'নিশ্চিত' হবে।\n" +
                "• কিন্তু শ্রেণি (৩য়) ও রোল (৩৩) বদলাবে না।\n\n" +
                "কখন ব্যবহার করবেন: আগের শ্রেণি অপরিবর্তিত রেখে শুধু বয়স ও লিংক ঠিক করতে চাইলে।",
            marginX + 22f, compY + 26f, compW - 16f, 124f, 7.8f, bold = false, color = pal.ink, bnFont = bnFont, enFont = enFont
        )

        // Right: Age + Class
        drawRoundedBox(c, marginX + 22f + compW, compY, compW, compH, 8f, pal.emeraldSoft, pal.emerald, 1.0f)
        drawTextBlock(
            ctx, c, "'বয়স ও শ্রেণি আপডেট' চাপলে কী হবে?",
            marginX + 30f, compY + 8f, compW - 16f, 15f, 8.7f, bold = true, color = pal.emerald, bnFont = bnFont, enFont = enFont
        )
        drawTextBlock(
            ctx, c,
            "• উপরের সব তথ্যের সাথে অবস্থা 'নিজ বিদ্যালয়' হবে।\n" +
                "• জরিপের শ্রেণি ৪র্থ এবং রোল ৭ হয়ে যাবে।\n" +
                "• নিয়মিত উপস্থিতি 'হ্যাঁ' ও শিশু 'নিশ্চিত' হবে।\n" +
                "• উপরে 'সবার বয়স ও শ্রেণি নিন' চাপলে এক ক্লিকে সবার আপডেট সম্পন্ন হবে।\n\n" +
                "কখন ব্যবহার করবেন: মাঠ জরিপের পর নিজ স্কুলের সবার তথ্য বর্তমান শ্রেণি অনুযায়ী হালনাগাদ করতে।",
            marginX + 30f, compY + 26f, compW - 16f, 124f, 7.8f, bold = false, color = pal.ink, bnFont = bnFont, enFont = enFont
        )
        y += secAH + 12f

        // Section B: Tab 2 (জরিপে নেই)
        val secBH = 204f
        drawRoundedBox(c, marginX, y, contentW, secBH, 10f, pal.cardBg, pal.teal, 1.0f)
        drawTextBlock(
            ctx, c, "২. ট্যাব-২: 'জরিপে নেই' (স্কুলে ভর্তি আছে, কিন্তু মাঠ জরিপে নাম ওঠেনি)",
            marginX + 12f, y + 8f, contentW - 24f, 16f, 10.0f,
            bold = true, color = pal.teal, bnFont = bnFont, enFont = enFont
        )
        val mock2Y = y + 30f
        drawRoundedBox(c, marginX + 14f, mock2Y, contentW - 28f, 44f, 8f, Color.WHITE, pal.cardBorder, 0.9f)
        drawTextBlock(
            ctx, c, "নাবিলা আক্তার — ২য় (রোল ৫)  |  গ্রাম: কটুরাকান্দি",
            marginX + 24f, mock2Y + 6f, contentW - 48f, 14f, 8.6f, bold = true, color = pal.ink, bnFont = bnFont, enFont = enFont
        )
        drawRoundedBox(c, marginX + 24f, mock2Y + 22f, mBtnW, 17f, 5f, Color.WHITE, pal.teal, 0.9f)
        drawTextBlock(
            ctx, c, "জরিপের বাহির থেকে আগত",
            marginX + 24f, mock2Y + 22f, mBtnW, 17f, 7.8f, bold = true, align = Paint.Align.CENTER, color = pal.teal, bnFont = bnFont, enFont = enFont
        )
        drawRoundedBox(c, marginX + 36f + mBtnW, mock2Y + 22f, mBtnW, 17f, 5f, pal.teal, pal.teal, 0f)
        drawTextBlock(
            ctx, c, "জরিপ এলাকায় যোগ",
            marginX + 36f + mBtnW, mock2Y + 22f, mBtnW, 17f, 7.8f, bold = true, align = Paint.Align.CENTER, color = Color.WHITE, bnFont = bnFont, enFont = enFont
        )

        val comp2Y = mock2Y + 52f
        val comp2H = 110f
        drawRoundedBox(c, marginX + 14f, comp2Y, compW, comp2H, 8f, pal.amberSoft, pal.amber, 0.85f)
        drawTextBlock(
            ctx, c, "'জরিপের বাহির থেকে আগত' দিলে কী হবে?",
            marginX + 22f, comp2Y + 7f, compW - 16f, 15f, 8.4f, bold = true, color = pal.amber, bnFont = bnFont, enFont = enFont
        )
        drawTextBlock(
            ctx, c,
            "• শিশুটি আপনার ক্যাচমেন্ট/জরিপ এলাকার বাইরের গ্রাম থেকে এসে পড়েছে বলে চিহ্নিত হবে।\n" +
                "• গতিবিধি ছকের 'বাহির থেকে' কলামে আলাদা দেখাবে এবং এলাকার জরিপকৃত শিশুর সাথে মিশবে না।",
            marginX + 22f, comp2Y + 25f, compW - 16f, 78f, 7.8f, bold = false, color = pal.ink, bnFont = bnFont, enFont = enFont
        )

        drawRoundedBox(c, marginX + 22f + compW, comp2Y, compW, comp2H, 8f, pal.tealSoft, pal.teal, 0.9f)
        drawTextBlock(
            ctx, c, "'জরিপ এলাকায় যোগ' দিলে কী হবে?",
            marginX + 30f, comp2Y + 7f, compW - 16f, 15f, 8.4f, bold = true, color = pal.teal, bnFont = bnFont, enFont = enFont
        )
        drawTextBlock(
            ctx, c,
            "• শিশুটি আপনার নিজ জরিপ এলাকার বাসিন্দা হিসেবে খানা ও জরিপে যুক্ত হবে।\n" +
                "• সরকারি ছক-১ / ছক-২ এবং গতিবিধি ছকে 'জরিপ এলাকার শিশু' হিসেবে গণনা হবে।",
            marginX + 30f, comp2Y + 25f, compW - 16f, 78f, 7.8f, bold = false, color = pal.ink, bnFont = bnFont, enFont = enFont
        )
        y += secBH + 12f

        // Section C: Hold vs Former + CWSN
        val secCH = 200f
        drawRoundedBox(c, marginX, y, contentW, secCH, 10f, Color.WHITE, pal.cardBorder, 0.9f)
        drawTextBlock(
            ctx, c, "৩. ভাসমান (হোল্ড), প্রাক্তন তথ্য ও বিশেষ চাহিদা (CWSN) — কখন কী ব্যবহার করবেন?",
            marginX + 12f, y + 8f, contentW - 24f, 16f, 9.6f, bold = true, color = pal.ink, bnFont = bnFont, enFont = enFont
        )
        val col2Y = y + 30f
        val col2H = 158f
        drawRoundedBox(c, marginX + 14f, col2Y, compW, col2H, 8f, pal.amberSoft, pal.amber, 0.9f)
        drawTextBlock(
            ctx, c, "ভাসমান / হোল্ড (সংরক্ষিত)",
            marginX + 22f, col2Y + 7f, compW - 16f, 15f, 8.6f, bold = true, color = pal.amber, bnFont = bnFont, enFont = enFont
        )
        drawTextBlock(
            ctx, c,
            "• কাদের জন্য: যাদের হদিস পাওয়া যাচ্ছে না বা যোগাযোগ বিচ্ছিন্ন।\n" +
                "• প্রভাব: শ্রেণি ও সক্রিয় জরিপ তালিকা/ছক থেকে সরে যাবে, কিন্তু ডেটা মুছে যাবে না।\n" +
                "• কোথায় পাবেন: উপরের মেনু বা 'বিশ্লেষণ' ট্যাবে। ফিরে এলে সক্রিয় করা বা প্রাক্তনে নেওয়া যাবে।",
            marginX + 22f, col2Y + 26f, compW - 16f, 124f, 7.8f, bold = false, color = pal.ink, bnFont = bnFont, enFont = enFont
        )

        drawRoundedBox(c, marginX + 22f + compW, col2Y, compW, col2H, 8f, pal.indigoSoft, pal.indigo, 0.9f)
        drawTextBlock(
            ctx, c, "প্রাক্তন তথ্য ও বিশেষ চাহিদা (CWSN)",
            marginX + 30f, col2Y + 7f, compW - 16f, 15f, 8.6f, bold = true, color = pal.indigo, bnFont = bnFont, enFont = enFont
        )
        drawTextBlock(
            ctx, c,
            "• প্রাক্তন তথ্য: আগে পড়েছে বা চলে গেছে এমন শিক্ষার্থী—সেশন ও শ্রেণি অনুসারে Excel/CSV ইমপোর্ট করা যায় ও প্রি-ফিলে কাজে লাগে।\n" +
                "• বিশেষ চাহিদা: ইমপোর্টে 'হ্যাঁ/সহনশীল/তীব্র/CWSN' লিখলে সরাসরি ছক-২ এ গণনা হয়।\n" +
                "• ডুপ্লিকেট মিল: 'মো.', 'মোঃ', 'মো,,,' বাদ দিয়ে মূল নাম+পিতা+মাতা+গ্রাম দেখা হয়।",
            marginX + 30f, col2Y + 26f, compW - 16f, 124f, 7.8f, bold = false, color = pal.ink, bnFont = bnFont, enFont = enFont
        )
    }

    private fun drawRoundedBox(
        c: Canvas,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        r: Float,
        fillColor: Int,
        strokeColor: Int,
        strokeWidth: Float
    ) {
        val rect = RectF(x, y, x + w, y + h)
        c.drawRoundRect(rect, r, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            style = Paint.Style.FILL
        })
        if (strokeWidth > 0f) {
            c.drawRoundRect(rect, r, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = strokeColor
                style = Paint.Style.STROKE
                this.strokeWidth = strokeWidth
            })
        }
    }

    private fun drawRightArrow(c: Canvas, x1: Float, y: Float, x2: Float, color: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
        }
        c.drawLine(x1, y, x2 - 4f, y, p)
        val head = Path().apply {
            moveTo(x2, y)
            lineTo(x2 - 5f, y - 3.5f)
            lineTo(x2 - 5f, y + 3.5f)
            close()
        }
        c.drawPath(head, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        })
    }

    private fun drawCenteredSingleLine(
        ctx: Context?,
        c: Canvas,
        text: String,
        cx: Float,
        baselineY: Float,
        size: Float,
        bold: Boolean,
        color: Int,
        bnFont: String,
        enFont: String
    ) {
        val dp = PdfGen.dualPaint(ctx, size, bold, bnFont, enFont, color)
        PdfGen.drawMixedText(c, text, cx, baselineY, dp, Paint.Align.CENTER)
    }

    private fun drawTextBlock(
        ctx: Context?,
        c: Canvas,
        text: String,
        x: Float,
        top: Float,
        w: Float,
        h: Float,
        size: Float,
        bold: Boolean,
        align: Paint.Align = Paint.Align.LEFT,
        color: Int,
        bnFont: String,
        enFont: String
    ) {
        if (text.isBlank()) return
        val dp = PdfGen.dualPaint(ctx, size, bold, bnFont, enFont, color)
        var lines = wrapText(text, dp, w.coerceAtLeast(10f))
        while (dp.textSize > 5.0f) {
            val lh = dp.textSize * 1.24f
            val totalH = lines.size * lh
            val maxW = lines.maxOfOrNull { PdfGen.measureMixedText(it, dp) } ?: 0f
            if (totalH <= h && maxW <= w) break
            dp.textSize = max(5.0f, dp.textSize - 0.35f)
            lines = wrapText(text, dp, w.coerceAtLeast(10f))
        }
        val lh = dp.textSize * 1.24f
        var curY = if (lines.size == 1 && h >= dp.textSize) {
            top + (h - dp.textSize) / 2f + dp.textSize * 0.82f
        } else {
            top + dp.textSize * 0.92f
        }
        val xPos = when (align) {
            Paint.Align.LEFT -> x
            Paint.Align.CENTER -> x + w / 2f
            Paint.Align.RIGHT -> x + w
        }
        c.save()
        c.clipRect(RectF(x - 1f, top - 1f, x + w + 1f, top + h + 2f))
        lines.forEach { ln ->
            PdfGen.drawMixedText(c, ln, xPos, curY, dp, align)
            curY += lh
        }
        c.restore()
    }

    private fun wrapText(text: String, dp: PdfGen.DualPaint, maxW: Float): List<String> {
        val out = mutableListOf<String>()
        text.split("\n").forEach { para ->
            if (para.isBlank()) {
                out += ""
                return@forEach
            }
            val words = para.split(" ")
            var cur = ""
            words.forEach { w ->
                val cand = if (cur.isEmpty()) w else "$cur $w"
                if (PdfGen.measureMixedText(cand, dp) <= maxW || cur.isEmpty()) {
                    cur = cand
                } else {
                    out += cur
                    cur = w
                }
            }
            if (cur.isNotEmpty()) out += cur
        }
        return out
    }
}
