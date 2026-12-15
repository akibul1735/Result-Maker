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

enum class SurveyHouseholdPdfLayoutMode(
    val id: String,
    val labelBn: String,
    val shortDescBn: String,
    val isLandscape: Boolean
) {
    COMPACT(
        id = "compact",
        labelBn = "কমপ্যাক্ট (নমুনা ২)",
        shortDescBn = "প্রতি খানায় আলাদা বক্স ও স্বাক্ষর · ডাইনামিক সারি · A4 লম্বা",
        isLandscape = false
    ),
    ULTRA_MINI_CARD(
        id = "ultra_mini_card",
        labelBn = "আল্ট্রা মিনি-কার্ড (নমুনা ৩)",
        shortDescBn = "১-লাইন খানা স্ট্রিপ · ৫–৮ খানা/পৃষ্ঠা · A4 আড়াআড়ি",
        isLandscape = true
    ),
    ULTRA_CONTINUOUS_TABLE(
        id = "ultra_continuous",
        labelBn = "আল্ট্রা অবিচ্ছিন্ন টেবিল (নমুনা ৪)",
        shortDescBn = "এক টেবিলে খানা গ্রুপ · ৮–১২+ খানা/পৃষ্ঠা · A4 আড়াআড়ি",
        isLandscape = true
    )
}

enum class SurveyHouseholdBlockFieldMode(
    val id: String,
    val labelBn: String
) {
    VILLAGE_NAME("village_name", "গ্রামের নাম দেখাও"),
    VILLAGE_AS_BLOCK("village_as_block", "ব্লকের নাম হিসেবে গ্রাম"),
    CUSTOM_OR_BLANK("custom_or_blank", "কাস্টম ব্লক / ফাঁকা ঘর")
}

data class ChildSurveyHouseholdPdfPayload(
    val surveyYear: Int,
    val households: List<SurveyHouseholdSummary>,
    val settings: Settings,
    val config: SurveyYearConfig = SurveyYearConfig.defaultForYear(surveyYear, settings),
    val layoutMode: SurveyHouseholdPdfLayoutMode = SurveyHouseholdPdfLayoutMode.COMPACT,
    val blockFieldMode: SurveyHouseholdBlockFieldMode = SurveyHouseholdBlockFieldMode.VILLAGE_NAME,
    val customBlockLabel: String = "",
    val addExtraBlankRowPerHousehold: Boolean = false,
    val includeHeadmasterNameInSignature: Boolean = false,
    val subtitleNote: String = ""
)

object ChildSurveyHouseholdPdfGen {
    const val PORTRAIT_W = 595
    const val PORTRAIT_H = 842
    const val LANDSCAPE_W = 842
    const val LANDSCAPE_H = 595

    internal data class PlannedHouseholdSlice(
        val summary: SurveyHouseholdSummary,
        val items: List<SurveyResolvedItem>,
        val startIndexInHousehold: Int,
        val extraBlankRows: Int,
        val isContinuation: Boolean,
        val isEmptyTemplate: Boolean = false
    ) {
        val totalRowsToDraw: Int
            get() = if (isEmptyTemplate) {
                2
            } else {
                (items.size + extraBlankRows).coerceAtLeast(1)
            }
    }

    internal data class PlannedPage(
        val slices: List<PlannedHouseholdSlice>
    )

    private data class DrawStyle(
        val ink: Int,
        val mutedInk: Int,
        val headerBg: Paint,
        val groupBannerBg: Paint,
        val zebraBg: Paint,
        val borderPaint: Paint,
        val thickBorderPaint: Paint,
        val hairlinePaint: Paint,
        val checkPaint: Paint
    )

    private fun styleFor(darkPreview: Boolean): DrawStyle {
        val pal = DocPreviewTheme.palette(darkPreview)
        return DrawStyle(
            ink = pal.inkPrimary,
            mutedInk = pal.inkMuted,
            headerBg = Paint().apply {
                color = if (darkPreview) pal.headerFill else Color.parseColor("#F5F8F8")
                style = Paint.Style.FILL
            },
            groupBannerBg = Paint().apply {
                color = if (darkPreview) pal.softTealFill else Color.parseColor("#EAF4F4")
                style = Paint.Style.FILL
            },
            zebraBg = Paint().apply {
                color = if (darkPreview) pal.zebraFill else Color.parseColor("#FAFAFA")
                style = Paint.Style.FILL
            },
            borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (darkPreview) pal.borderMedium else Color.BLACK
                style = Paint.Style.STROKE
                strokeWidth = 0.65f
            },
            thickBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (darkPreview) pal.borderStrong else Color.BLACK
                style = Paint.Style.STROKE
                strokeWidth = 1.05f
            },
            hairlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (darkPreview) pal.borderMedium else Color.parseColor("#444444")
                style = Paint.Style.STROKE
                strokeWidth = 0.55f
            },
            checkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.inkPrimary
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                strokeWidth = 1.45f
            }
        )
    }

    fun pageWidth(payload: ChildSurveyHouseholdPdfPayload): Int =
        if (payload.layoutMode.isLandscape) LANDSCAPE_W else PORTRAIT_W

    fun pageHeight(payload: ChildSurveyHouseholdPdfPayload): Int =
        if (payload.layoutMode.isLandscape) LANDSCAPE_H else PORTRAIT_H

    fun pageCount(payload: ChildSurveyHouseholdPdfPayload): Int =
        planPages(payload).size.coerceAtLeast(1)

    internal fun resolveBlockLabelAndValue(
        summary: SurveyHouseholdSummary,
        payload: ChildSurveyHouseholdPdfPayload
    ): Pair<String, String> {
        val custom = payload.customBlockLabel.trim()
        val village = summary.household.village.trim()
        return when (payload.blockFieldMode) {
            SurveyHouseholdBlockFieldMode.VILLAGE_NAME -> {
                "গ্রামের নাম" to village.ifBlank { custom }
            }
            SurveyHouseholdBlockFieldMode.VILLAGE_AS_BLOCK -> {
                "ব্লকের নাম" to custom.ifBlank { village }
            }
            SurveyHouseholdBlockFieldMode.CUSTOM_OR_BLANK -> {
                "ব্লকের নাম" to custom
            }
        }
    }

    internal fun resolveChildRemark(item: SurveyResolvedItem): String {
        val explicit = item.snapshot.remarks.trim()
        if (explicit.isNotEmpty()) return explicit
        val dropReason = item.snapshot.dropoutReason.trim()
        if (dropReason.isNotEmpty()) return dropReason
        val age = item.resolvedAgeYears
        return when (item.snapshot.educationStatus) {
            SurveyEducationStatus.NOT_ENROLLED -> {
                if (age != null && age < 4) "ভর্তির বয়স হয়নি" else "ভর্তি নয়"
            }
            SurveyEducationStatus.DROPOUT -> "ঝরে পড়া"
            SurveyEducationStatus.HOLD_OR_COMPLETED -> "ভাসমান / হদিস নেই (Hold)"
            else -> if (item.child.specialNeeds != SurveySpecialNeedsType.NONE) {
                item.child.specialNeeds.shortBn
            } else {
                ""
            }
        }
    }

    internal fun planPages(payload: ChildSurveyHouseholdPdfPayload): List<PlannedPage> {
        if (payload.households.isEmpty()) {
            val emptyHh = SurveyHousehold(id = "empty_tpl")
            val emptySummary = SurveyHouseholdSummary(
                household = emptyHh,
                items = emptyList(),
                ownSchoolCount = 0,
                otherSchoolCount = 0,
                notEnrolledCount = 0,
                dropoutCount = 0,
                serialNumber = 1,
                serialLabel = bn("1")
            )
            return listOf(
                PlannedPage(
                    slices = listOf(
                        PlannedHouseholdSlice(
                            summary = emptySummary,
                            items = emptyList(),
                            startIndexInHousehold = 0,
                            extraBlankRows = if (payload.addExtraBlankRowPerHousehold) 1 else 0,
                            isContinuation = false,
                            isEmptyTemplate = true
                        )
                    )
                )
            )
        }

        val extraBlank = if (payload.addExtraBlankRowPerHousehold) 1 else 0
        return when (payload.layoutMode) {
            SurveyHouseholdPdfLayoutMode.COMPACT -> planCompactPages(payload, extraBlank)
            SurveyHouseholdPdfLayoutMode.ULTRA_MINI_CARD -> planUltraMiniCardPages(payload, extraBlank)
            SurveyHouseholdPdfLayoutMode.ULTRA_CONTINUOUS_TABLE -> planUltraContinuousPages(payload, extraBlank)
        }
    }

    private fun planCompactPages(
        payload: ChildSurveyHouseholdPdfPayload,
        extraBlank: Int
    ): List<PlannedPage> {
        val topMargin = 14f
        val bottomReserve = 16f
        val availH = PORTRAIT_H - topMargin - bottomReserve // ~812f
        val cardGap = 8f
        val cardChromeH = 6f + 49f + 22f + 16f + 4f // topPad + meta + tableHeader + sigFooter + bottomPad = 97f
        val rowH = 21f

        val pages = mutableListOf<PlannedPage>()
        var currentSlices = mutableListOf<PlannedHouseholdSlice>()
        var usedH = 0f

        payload.households.forEach { summary ->
            val items = summary.items
            var offset = 0
            var continuation = false
            do {
                val remainingItems = items.size - offset
                val isLastPartCandidate = true
                val gapBefore = if (currentSlices.isEmpty()) 0f else cardGap
                var freeForRows = availH - usedH - gapBefore - cardChromeH
                var maxRowsHere = (freeForRows / rowH).toInt()
                if (maxRowsHere < 1 && currentSlices.isNotEmpty()) {
                    pages += PlannedPage(currentSlices.toList())
                    currentSlices = mutableListOf()
                    usedH = 0f
                    freeForRows = availH - cardChromeH
                    maxRowsHere = (freeForRows / rowH).toInt().coerceAtLeast(1)
                } else if (maxRowsHere < 1) {
                    maxRowsHere = 1
                }

                val takeCount = if (remainingItems <= 0) 0 else minOf(remainingItems, maxRowsHere)
                val isLastPart = offset + takeCount >= items.size
                val addBlankHere = if (isLastPart) {
                    val roomLeftAfterData = maxRowsHere - takeCount
                    if (items.isEmpty()) {
                        (1 + extraBlank).coerceAtMost(maxRowsHere.coerceAtLeast(1))
                    } else if (extraBlank > 0 && roomLeftAfterData >= extraBlank) {
                        extraBlank
                    } else if (extraBlank > 0 && currentSlices.isEmpty() && takeCount == remainingItems) {
                        0
                    } else {
                        0
                    }
                } else {
                    0
                }

                // If extraBlank was requested and it fits cleanly on next page when card only needs 1 more row
                if (isLastPart && extraBlank > 0 && items.isNotEmpty() && addBlankHere == 0 && currentSlices.isNotEmpty() && remainingItems <= maxRowsHere && remainingItems + extraBlank <= ((availH - cardChromeH) / rowH).toInt()) {
                    pages += PlannedPage(currentSlices.toList())
                    currentSlices = mutableListOf()
                    usedH = 0f
                    val slice = PlannedHouseholdSlice(
                        summary = summary,
                        items = items.subList(offset, offset + remainingItems),
                        startIndexInHousehold = offset,
                        extraBlankRows = extraBlank,
                        isContinuation = continuation
                    )
                    val cardH = cardChromeH + slice.totalRowsToDraw * rowH
                    currentSlices += slice
                    usedH = cardH
                    offset += remainingItems
                } else {
                    val sliceItems = if (takeCount > 0) items.subList(offset, offset + takeCount) else emptyList()
                    val slice = PlannedHouseholdSlice(
                        summary = summary,
                        items = sliceItems,
                        startIndexInHousehold = offset,
                        extraBlankRows = addBlankHere,
                        isContinuation = continuation
                    )
                    val cardH = cardChromeH + slice.totalRowsToDraw * rowH
                    currentSlices += slice
                    usedH += (if (currentSlices.size > 1) cardGap else 0f) + cardH
                    offset += takeCount
                    continuation = true

                    // If more items remain OR extraBlank still needs to be placed on next page
                    val needTrailingBlankSlice = offset >= items.size && isLastPartCandidate && extraBlank > 0 && addBlankHere == 0 && items.isNotEmpty()
                    if (offset < items.size) {
                        pages += PlannedPage(currentSlices.toList())
                        currentSlices = mutableListOf()
                        usedH = 0f
                    } else if (needTrailingBlankSlice && ((availH - usedH - cardGap - cardChromeH) / rowH).toInt() < 1) {
                        // Ignore extra blank if single huge card barely filled the page
                    }
                }
            } while (offset < items.size)
        }

        if (currentSlices.isNotEmpty()) {
            pages += PlannedPage(currentSlices.toList())
        }
        return pages.ifEmpty { listOf(PlannedPage(emptyList())) }
    }

    private fun planUltraMiniCardPages(
        payload: ChildSurveyHouseholdPdfPayload,
        extraBlank: Int
    ): List<PlannedPage> {
        val topMargin = 12f
        val pageHeaderH = 38f
        val footerReserve = 24f
        val availH = LANDSCAPE_H - topMargin - pageHeaderH - footerReserve // ~521f
        val cardGap = 6f
        val cardStripH = 16.5f
        val tableHeaderH = 18.5f
        val cardChromeH = cardStripH + tableHeaderH + 1f
        val rowH = 18.5f

        val pages = mutableListOf<PlannedPage>()
        var currentSlices = mutableListOf<PlannedHouseholdSlice>()
        var usedH = 0f

        payload.households.forEach { summary ->
            val items = summary.items
            var offset = 0
            var continuation = false
            do {
                val remaining = items.size - offset
                val gapBefore = if (currentSlices.isEmpty()) 0f else cardGap
                var freeForRows = availH - usedH - gapBefore - cardChromeH
                var maxRowsHere = (freeForRows / rowH).toInt()
                if (maxRowsHere < 1 && currentSlices.isNotEmpty()) {
                    pages += PlannedPage(currentSlices.toList())
                    currentSlices = mutableListOf()
                    usedH = 0f
                    freeForRows = availH - cardChromeH
                    maxRowsHere = (freeForRows / rowH).toInt().coerceAtLeast(1)
                } else if (maxRowsHere < 1) {
                    maxRowsHere = 1
                }

                val takeCount = if (remaining <= 0) 0 else minOf(remaining, maxRowsHere)
                val isLastPart = offset + takeCount >= items.size
                val addBlankHere = if (isLastPart) {
                    if (items.isEmpty()) 1 + extraBlank
                    else if (extraBlank > 0 && (maxRowsHere - takeCount) >= extraBlank) extraBlank
                    else 0
                } else 0

                if (isLastPart && extraBlank > 0 && items.isNotEmpty() && addBlankHere == 0 && currentSlices.isNotEmpty() && remaining + extraBlank <= ((availH - cardChromeH) / rowH).toInt()) {
                    pages += PlannedPage(currentSlices.toList())
                    currentSlices = mutableListOf()
                    val slice = PlannedHouseholdSlice(
                        summary = summary,
                        items = items.subList(offset, offset + remaining),
                        startIndexInHousehold = offset,
                        extraBlankRows = extraBlank,
                        isContinuation = continuation
                    )
                    currentSlices += slice
                    usedH = cardChromeH + slice.totalRowsToDraw * rowH
                    offset += remaining
                } else {
                    val sliceItems = if (takeCount > 0) items.subList(offset, offset + takeCount) else emptyList()
                    val slice = PlannedHouseholdSlice(
                        summary = summary,
                        items = sliceItems,
                        startIndexInHousehold = offset,
                        extraBlankRows = addBlankHere,
                        isContinuation = continuation
                    )
                    val cardH = cardChromeH + slice.totalRowsToDraw * rowH
                    currentSlices += slice
                    usedH += (if (currentSlices.size > 1) cardGap else 0f) + cardH
                    offset += takeCount
                    continuation = true

                    if (offset < items.size) {
                        pages += PlannedPage(currentSlices.toList())
                        currentSlices = mutableListOf()
                        usedH = 0f
                    }
                }
            } while (offset < items.size)
        }

        if (currentSlices.isNotEmpty()) {
            pages += PlannedPage(currentSlices.toList())
        }
        return pages.ifEmpty { listOf(PlannedPage(emptyList())) }
    }

    private fun planUltraContinuousPages(
        payload: ChildSurveyHouseholdPdfPayload,
        extraBlank: Int
    ): List<PlannedPage> {
        val topMargin = 12f
        val pageHeaderH = 36f
        val tableHeaderH = 22f
        val footerReserve = 24f
        val availBodyH = LANDSCAPE_H - topMargin - pageHeaderH - tableHeaderH - footerReserve // ~501f
        val groupBannerH = 16.5f
        val rowH = 18.5f

        val pages = mutableListOf<PlannedPage>()
        var currentSlices = mutableListOf<PlannedHouseholdSlice>()
        var usedH = 0f

        payload.households.forEach { summary ->
            val items = summary.items
            var offset = 0
            var continuation = false
            do {
                val remaining = items.size - offset
                var freeForRows = availBodyH - usedH - groupBannerH
                var maxRowsHere = (freeForRows / rowH).toInt()
                if (maxRowsHere < 1 && currentSlices.isNotEmpty()) {
                    pages += PlannedPage(currentSlices.toList())
                    currentSlices = mutableListOf()
                    usedH = 0f
                    freeForRows = availBodyH - groupBannerH
                    maxRowsHere = (freeForRows / rowH).toInt().coerceAtLeast(1)
                } else if (maxRowsHere < 1) {
                    maxRowsHere = 1
                }

                val takeCount = if (remaining <= 0) 0 else minOf(remaining, maxRowsHere)
                val isLastPart = offset + takeCount >= items.size
                val addBlankHere = if (isLastPart) {
                    if (items.isEmpty()) 1 + extraBlank
                    else if (extraBlank > 0 && (maxRowsHere - takeCount) >= extraBlank) extraBlank
                    else 0
                } else 0

                if (isLastPart && extraBlank > 0 && items.isNotEmpty() && addBlankHere == 0 && currentSlices.isNotEmpty() && remaining + extraBlank <= ((availBodyH - groupBannerH) / rowH).toInt()) {
                    pages += PlannedPage(currentSlices.toList())
                    currentSlices = mutableListOf()
                    val slice = PlannedHouseholdSlice(
                        summary = summary,
                        items = items.subList(offset, offset + remaining),
                        startIndexInHousehold = offset,
                        extraBlankRows = extraBlank,
                        isContinuation = continuation
                    )
                    currentSlices += slice
                    usedH = groupBannerH + slice.totalRowsToDraw * rowH
                    offset += remaining
                } else {
                    val sliceItems = if (takeCount > 0) items.subList(offset, offset + takeCount) else emptyList()
                    val slice = PlannedHouseholdSlice(
                        summary = summary,
                        items = sliceItems,
                        startIndexInHousehold = offset,
                        extraBlankRows = addBlankHere,
                        isContinuation = continuation
                    )
                    val sliceH = groupBannerH + slice.totalRowsToDraw * rowH
                    currentSlices += slice
                    usedH += sliceH
                    offset += takeCount
                    continuation = true

                    if (offset < items.size) {
                        pages += PlannedPage(currentSlices.toList())
                        currentSlices = mutableListOf()
                        usedH = 0f
                    }
                }
            } while (offset < items.size)
        }

        if (currentSlices.isNotEmpty()) {
            pages += PlannedPage(currentSlices.toList())
        }
        return pages.ifEmpty { listOf(PlannedPage(emptyList())) }
    }

    fun renderPageBitmap(
        ctx: Context?,
        payload: ChildSurveyHouseholdPdfPayload,
        pageIndex: Int,
        scale: Float = 3f,
        darkPreview: Boolean = false
    ): Bitmap {
        val effScale = scale.coerceIn(1f, 5f)
        val pw = pageWidth(payload)
        val ph = pageHeight(payload)
        val bmpW = (pw * effScale).toInt().coerceAtLeast(1)
        val bmpH = (ph * effScale).toInt().coerceAtLeast(1)
        val pal = DocPreviewTheme.palette(darkPreview)
        val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(pal.paperBg)
        c.scale(effScale, effScale)
        val pages = planPages(payload)
        val safeIdx = pageIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
        drawPage(ctx, c, payload, pages, safeIdx, darkPreview)
        return bmp
    }

    fun renderPageRegionBitmap(
        ctx: Context?,
        payload: ChildSurveyHouseholdPdfPayload,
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

        val pw = pageWidth(payload).toFloat()
        val ph = pageHeight(payload).toFloat()
        val srcX = u0 * pw
        val srcY = v0 * ph
        val srcW = (u1 - u0) * pw
        val srcH = (v1 - v0) * ph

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
        val pages = planPages(payload)
        val safeIdx = pageIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
        drawPage(ctx, c, payload, pages, safeIdx, darkPreview)
        return bmp
    }

    fun write(
        ctx: Context,
        payload: ChildSurveyHouseholdPdfPayload,
        out: OutputStream
    ) {
        val doc = PdfDocument()
        val pages = planPages(payload)
        val pw = pageWidth(payload)
        val ph = pageHeight(payload)
        try {
            pages.forEachIndexed { idx, _ ->
                val page = doc.startPage(PdfDocument.PageInfo.Builder(pw, ph, idx + 1).create())
                page.canvas.drawColor(Color.WHITE)
                drawPage(ctx, page.canvas, payload, pages, idx, darkPreview = false)
                doc.finishPage(page)
            }
            doc.writeTo(out)
        } finally {
            doc.close()
        }
    }

    fun print(
        ctx: Context,
        payload: ChildSurveyHouseholdPdfPayload,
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
                val info = PrintDocumentInfo.Builder(jobName)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(total)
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
                        write(ctx, payload, out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        val mediaSize = if (payload.layoutMode.isLandscape) {
            PrintAttributes.MediaSize.ISO_A4.asLandscape()
        } else {
            PrintAttributes.MediaSize.ISO_A4.asPortrait()
        }
        printManager.print(
            jobName,
            adapter,
            PrintAttributes.Builder()
                .setMediaSize(mediaSize)
                .build()
        )
    }

    private fun drawPage(
        ctx: Context?,
        c: Canvas,
        payload: ChildSurveyHouseholdPdfPayload,
        pages: List<PlannedPage>,
        pageIndex: Int,
        darkPreview: Boolean
    ) {
        val page = pages.getOrNull(pageIndex) ?: return
        val style = styleFor(darkPreview)
        val bnFont = payload.settings.pdfFont.ifBlank { "noto_serif" }
        val enFont = payload.settings.pdfEnglishFont.ifBlank { "times_new_roman" }
        val totalPages = pages.size.coerceAtLeast(1)

        when (payload.layoutMode) {
            SurveyHouseholdPdfLayoutMode.COMPACT -> drawCompactPage(
                ctx, c, payload, page, pageIndex, totalPages, bnFont, enFont, style
            )
            SurveyHouseholdPdfLayoutMode.ULTRA_MINI_CARD -> drawUltraMiniCardPage(
                ctx, c, payload, page, pageIndex, totalPages, bnFont, enFont, style
            )
            SurveyHouseholdPdfLayoutMode.ULTRA_CONTINUOUS_TABLE -> drawUltraContinuousPage(
                ctx, c, payload, page, pageIndex, totalPages, bnFont, enFont, style
            )
        }
    }

    private val PORTRAIT_WEIGHTS = floatArrayOf(
        0.038f, // 0: ক্র. নং
        0.135f, // 1: শিশুর নাম
        0.042f, // 2: বালক ১
        0.044f, // 3: বালিকা ২
        0.125f, // 4: পিতার নাম
        0.120f, // 5: মাতার নাম
        0.046f, // 6: বয়স
        0.070f, // 7: শ্রেণি
        0.175f, // 8: অধ্যয়নরত প্রতিষ্ঠানের নাম
        0.105f, // 9: মোবাইল নম্বর
        0.100f  // 10: মন্তব্য
    )

    private val LANDSCAPE_WEIGHTS = floatArrayOf(
        0.034f, // 0: ক্র. নং
        0.132f, // 1: শিশুর নাম
        0.040f, // 2: বালক ১
        0.042f, // 3: বালিকা ২
        0.122f, // 4: পিতার নাম
        0.118f, // 5: মাতার নাম
        0.042f, // 6: বয়স
        0.068f, // 7: শ্রেণি
        0.192f, // 8: অধ্যয়নরত প্রতিষ্ঠানের নাম
        0.100f, // 9: মোবাইল নম্বর
        0.110f  // 10: মন্তব্য
    )

    private val HEADERS_11 = listOf(
        "ক্র.\nনং",
        "শিশুর নাম",
        "বালক\n১",
        "বালিকা\n২",
        "পিতার নাম",
        "মাতার নাম",
        "বয়স",
        "শ্রেণি",
        "অধ্যয়নরত প্রতিষ্ঠানের নাম",
        "মোবাইল নম্বর",
        "মন্তব্য"
    )

    private fun computeColBounds(startX: Float, tableW: Float, weights: FloatArray): Pair<FloatArray, FloatArray> {
        val widths = FloatArray(weights.size) { idx -> tableW * weights[idx] }
        val starts = FloatArray(weights.size)
        var acc = startX
        for (i in weights.indices) {
            starts[i] = acc
            acc += widths[i]
        }
        return starts to widths
    }

    private fun signatureTexts(payload: ChildSurveyHouseholdPdfPayload): Pair<String, String> {
        val hm = payload.config.headmasterName.trim()
        val left = if (payload.includeHeadmasterNameInSignature && hm.isNotBlank()) {
            "প্রধান শিক্ষকের নাম স্বাক্ষর ও তারিখ ($hm)"
        } else {
            "প্রধান শিক্ষকের নাম স্বাক্ষর ও তারিখ"
        }
        val right = "সহকারী শিক্ষকের নাম স্বাক্ষর ও তারিখ"
        return left to right
    }

    private fun drawCompactPage(
        ctx: Context?,
        c: Canvas,
        payload: ChildSurveyHouseholdPdfPayload,
        page: PlannedPage,
        pageIndex: Int,
        totalPages: Int,
        bnFont: String,
        enFont: String,
        style: DrawStyle
    ) {
        val marginX = 16f
        val cardW = PORTRAIT_W - marginX * 2f
        val innerPadX = 7f
        val tableW = cardW - innerPadX * 2f
        val (colStarts, colWidths) = computeColBounds(marginX + innerPadX, tableW, PORTRAIT_WEIGHTS)
        val ownSchool = payload.config.ownSchoolName.ifBlank { payload.settings.school.trim() }
        val yearBn = bn(payload.surveyYear.toString())
        val (sigLeft, sigRight) = signatureTexts(payload)

        val rowH = 21f
        val headerH = 22f
        val topBandH = 49f
        val sigH = 16f
        val cardGap = 8f
        var curY = 14f

        page.slices.forEach { slice ->
            val rowsCount = slice.totalRowsToDraw
            val cardH = 6f + topBandH + headerH + rowsCount * rowH + sigH + 4f

            // Outer card frame
            c.drawRect(marginX, curY, marginX + cardW, curY + cardH, style.thickBorderPaint)

            val innerL = marginX + innerPadX
            val innerR = marginX + cardW - innerPadX
            val metaTop = curY + 5f

            // Right 3 stacked boxes: ক্রমিক নং, গ্রাম/ব্লক, খানা নম্বর
            val boxW = 68f
            val boxLabelW = 54f
            val boxH = 13.5f
            val boxGap = 2.5f
            val boxX = innerR - boxW
            val labelX = boxX - boxLabelW
            val serialTxt = if (slice.isEmptyTemplate) "" else slice.summary.serialLabel.ifBlank { bn(slice.summary.serialNumber.toString()) }
            val (blockLabel, blockValRaw) = resolveBlockLabelAndValue(slice.summary, payload)
            val blockVal = if (slice.isEmptyTemplate) "" else blockValRaw
            val houseNoVal = if (slice.isEmptyTemplate) "" else slice.summary.household.houseNo.trim().let { if (it.isBlank()) "-" else bn(it) }

            val boxSpecs = listOf(
                "ক্রমিক নং :" to serialTxt,
                "$blockLabel :" to blockVal,
                "খানা নম্বর :" to houseNoVal
            )
            boxSpecs.forEachIndexed { bIdx, (lbl, valTxt) ->
                val by = metaTop + bIdx * (boxH + boxGap)
                drawTextOnly(
                    ctx, c, lbl, labelX, by, boxLabelW - 3f, boxH,
                    size = 7.4f, bold = false, align = Paint.Align.RIGHT,
                    bnFont = bnFont, enFont = enFont, style = style
                )
                c.drawRect(boxX, by, boxX + boxW, by + boxH, style.borderPaint)
                if (valTxt.isNotBlank()) {
                    drawTextOnly(
                        ctx, c, valTxt, boxX, by, boxW, boxH,
                        size = 7.5f, bold = true, align = Paint.Align.CENTER,
                        bnFont = bnFont, enFont = enFont, style = style
                    )
                }
            }

            // Center-top Title & Subtitle (within left of boxes or centered across card)
            val titleW = (labelX - innerL - 4f).coerceAtLeast(180f)
            val contTag = if (slice.isContinuation) " (চলমান)" else ""
            drawTextOnly(
                ctx, c, "শিশু জরিপ তথ্য/$yearBn$contTag",
                innerL, metaTop, titleW, 13f,
                size = 9.5f, bold = true, align = Paint.Align.CENTER,
                bnFont = bnFont, enFont = enFont, style = style
            )
            drawTextOnly(
                ctx, c, "০+ থেকে ১৪+ বছর বয়সী শিশুর তথ্য",
                innerL, metaTop + 12f, titleW, 10.5f,
                size = 7.1f, bold = false, align = Paint.Align.CENTER,
                bnFont = bnFont, enFont = enFont, style = style, inkColor = style.mutedInk
            )

            // Left meta underlined rows
            val metaLineL = innerL
            val metaLineR = labelX - 8f
            val metaRow1Y = metaTop + 23.5f
            val metaRow2Y = metaTop + 36.5f
            drawLabelledUnderline(
                ctx, c,
                label = "বিদ্যালয়ের নাম :",
                value = ownSchool,
                l = metaLineL, top = metaRow1Y, totalW = (metaLineR - metaLineL).coerceAtLeast(120f),
                h = 12f, labelW = 58f, size = 7.6f, bnFont = bnFont, enFont = enFont, style = style
            )
            drawLabelledUnderline(
                ctx, c,
                label = "খানা প্রধানের নাম :",
                value = if (slice.isEmptyTemplate) "" else slice.summary.household.headName.trim(),
                l = metaLineL, top = metaRow2Y, totalW = (metaLineR - metaLineL).coerceAtLeast(120f),
                h = 12f, labelW = 63f, size = 7.6f, bnFont = bnFont, enFont = enFont, style = style
            )

            // 11-column Table
            val tableTop = curY + 6f + topBandH
            c.drawRect(innerL, tableTop, innerL + tableW, tableTop + headerH, style.headerBg)
            HEADERS_11.forEachIndexed { idx, hText ->
                cell(
                    ctx, c, hText, colStarts[idx], tableTop, colWidths[idx], headerH,
                    size = 6.9f, bold = true, align = Paint.Align.CENTER,
                    bnFont = bnFont, enFont = enFont, style = style
                )
            }

            var ry = tableTop + headerH
            for (rIdx in 0 until rowsCount) {
                val item = slice.items.getOrNull(rIdx)
                if (item == null) {
                    for (cIdx in colStarts.indices) {
                        c.drawRect(colStarts[cIdx], ry, colStarts[cIdx] + colWidths[cIdx], ry + rowH, style.borderPaint)
                    }
                } else {
                    if (rIdx % 2 == 1) {
                        c.drawRect(innerL, ry, innerL + tableW, ry + rowH, style.zebraBg)
                    }
                    drawChildRow11(
                        ctx = ctx,
                        c = c,
                        rowNumber = slice.startIndexInHousehold + rIdx + 1,
                        item = item,
                        household = slice.summary.household,
                        ownSchool = ownSchool,
                        colStarts = colStarts,
                        colWidths = colWidths,
                        top = ry,
                        rowH = rowH,
                        fontSize = 6.8f,
                        checkSize = 8.0f,
                        bnFont = bnFont,
                        enFont = enFont,
                        style = style
                    )
                }
                ry += rowH
            }
            c.drawRect(innerL, tableTop, innerL + tableW, ry, style.borderPaint)

            // Card Signature Footer
            val sigY = ry + 3f
            drawTextOnly(
                ctx, c, sigLeft, innerL, sigY, tableW * 0.55f, sigH,
                size = 6.7f, bold = false, align = Paint.Align.LEFT,
                bnFont = bnFont, enFont = enFont, style = style, inkColor = style.mutedInk
            )
            drawTextOnly(
                ctx, c, sigRight, innerL + tableW * 0.48f, sigY, tableW * 0.52f, sigH,
                size = 6.7f, bold = false, align = Paint.Align.RIGHT,
                bnFont = bnFont, enFont = enFont, style = style, inkColor = style.mutedInk
            )

            curY += cardH + cardGap
        }

        drawPageFooterMeta(ctx, c, payload, pageIndex, totalPages, marginX, PORTRAIT_W - marginX * 2f, PORTRAIT_H - 13f, bnFont, enFont, style)
    }

    private fun drawUltraMiniCardPage(
        ctx: Context?,
        c: Canvas,
        payload: ChildSurveyHouseholdPdfPayload,
        page: PlannedPage,
        pageIndex: Int,
        totalPages: Int,
        bnFont: String,
        enFont: String,
        style: DrawStyle
    ) {
        val marginX = 18f
        val tableW = LANDSCAPE_W - marginX * 2f
        val (colStarts, colWidths) = computeColBounds(marginX, tableW, LANDSCAPE_WEIGHTS)
        val ownSchool = payload.config.ownSchoolName.ifBlank { payload.settings.school.trim() }
        val yearBn = bn(payload.surveyYear.toString())

        // Once-per-page top header
        var curY = 12f
        drawTextOnly(
            ctx, c, "শিশু জরিপ তথ্য/$yearBn  (০+ থেকে ১৪+ বছর বয়সী শিশুর তথ্য)",
            marginX, curY, tableW, 15f,
            size = 11.2f, bold = true, align = Paint.Align.CENTER,
            bnFont = bnFont, enFont = enFont, style = style
        )
        curY += 15f

        val schoolDisplay = ownSchool.ifBlank { "বিদ্যালয়ের নাম" }
        val metaRight = buildList {
            payload.subtitleNote.trim().takeIf { it.isNotEmpty() }?.let { add(it) }
            add("মোট খানা: ${bn(payload.households.size.toString())}টি")
            add("পৃষ্ঠা ${bn((pageIndex + 1).toString())}/${bn(totalPages.toString())}")
        }.joinToString("  •  ")

        drawTextOnly(
            ctx, c, "বিদ্যালয়ের নাম : $schoolDisplay",
            marginX, curY, tableW * 0.58f, 13f,
            size = 8.2f, bold = true, align = Paint.Align.LEFT,
            bnFont = bnFont, enFont = enFont, style = style
        )
        drawTextOnly(
            ctx, c, metaRight,
            marginX + tableW * 0.55f, curY, tableW * 0.45f, 13f,
            size = 7.5f, bold = false, align = Paint.Align.RIGHT,
            bnFont = bnFont, enFont = enFont, style = style, inkColor = style.mutedInk
        )
        curY += 15f
        c.drawLine(marginX, curY, marginX + tableW, curY, style.thickBorderPaint)
        curY += 6f

        val stripH = 16.5f
        val headerH = 18.5f
        val rowH = 18.5f
        val cardGap = 6f

        page.slices.forEach { slice ->
            val rowsCount = slice.totalRowsToDraw
            val cardH = stripH + headerH + rowsCount * rowH

            // Mini-card 1-line shaded household header strip
            c.drawRect(marginX, curY, marginX + tableW, curY + stripH, style.groupBannerBg)
            c.drawRect(marginX, curY, marginX + tableW, curY + stripH, style.borderPaint)

            val stripText = buildHouseholdBannerText(slice, payload)
            drawTextOnly(
                ctx, c, stripText,
                marginX + 4f, curY, tableW - 8f, stripH,
                size = 7.7f, bold = true, align = Paint.Align.LEFT,
                bnFont = bnFont, enFont = enFont, style = style
            )

            // Column headers
            val tTop = curY + stripH
            c.drawRect(marginX, tTop, marginX + tableW, tTop + headerH, style.headerBg)
            HEADERS_11.forEachIndexed { idx, hText ->
                cell(
                    ctx, c, hText, colStarts[idx], tTop, colWidths[idx], headerH,
                    size = 6.9f, bold = true, align = Paint.Align.CENTER,
                    bnFont = bnFont, enFont = enFont, style = style
                )
            }

            var ry = tTop + headerH
            for (rIdx in 0 until rowsCount) {
                val item = slice.items.getOrNull(rIdx)
                if (item == null) {
                    for (cIdx in colStarts.indices) {
                        c.drawRect(colStarts[cIdx], ry, colStarts[cIdx] + colWidths[cIdx], ry + rowH, style.borderPaint)
                    }
                } else {
                    if (rIdx % 2 == 1) {
                        c.drawRect(marginX, ry, marginX + tableW, ry + rowH, style.zebraBg)
                    }
                    drawChildRow11(
                        ctx = ctx,
                        c = c,
                        rowNumber = slice.startIndexInHousehold + rIdx + 1,
                        item = item,
                        household = slice.summary.household,
                        ownSchool = ownSchool,
                        colStarts = colStarts,
                        colWidths = colWidths,
                        top = ry,
                        rowH = rowH,
                        fontSize = 7.1f,
                        checkSize = 8.4f,
                        bnFont = bnFont,
                        enFont = enFont,
                        style = style
                    )
                }
                ry += rowH
            }
            c.drawRect(marginX, curY, marginX + tableW, ry, style.thickBorderPaint)

            curY = ry + cardGap
        }

        // Once-per-page bottom signature footer
        drawLandscapeSignatureFooter(ctx, c, payload, marginX, tableW, LANDSCAPE_H - 22f, bnFont, enFont, style)
    }

    private fun drawUltraContinuousPage(
        ctx: Context?,
        c: Canvas,
        payload: ChildSurveyHouseholdPdfPayload,
        page: PlannedPage,
        pageIndex: Int,
        totalPages: Int,
        bnFont: String,
        enFont: String,
        style: DrawStyle
    ) {
        val marginX = 18f
        val tableW = LANDSCAPE_W - marginX * 2f
        val (colStarts, colWidths) = computeColBounds(marginX, tableW, LANDSCAPE_WEIGHTS)
        val ownSchool = payload.config.ownSchoolName.ifBlank { payload.settings.school.trim() }
        val yearBn = bn(payload.surveyYear.toString())

        var curY = 12f
        drawTextOnly(
            ctx, c, "শিশু জরিপ তথ্য/$yearBn — খানা-ভিত্তিক তালিকা  (০+ থেকে ১৪+ বছর বয়সী শিশুর তথ্য)",
            marginX, curY, tableW, 15f,
            size = 11.0f, bold = true, align = Paint.Align.CENTER,
            bnFont = bnFont, enFont = enFont, style = style
        )
        curY += 15f

        val schoolDisplay = ownSchool.ifBlank { "বিদ্যালয়ের নাম" }
        val totalChildren = payload.households.sumOf { it.items.size }
        val metaRight = buildList {
            payload.subtitleNote.trim().takeIf { it.isNotEmpty() }?.let { add(it) }
            add("খানা: ${bn(payload.households.size.toString())}টি · শিশু: ${bn(totalChildren.toString())} জন")
            add("পৃষ্ঠা ${bn((pageIndex + 1).toString())}/${bn(totalPages.toString())}")
        }.joinToString("  •  ")

        drawTextOnly(
            ctx, c, "বিদ্যালয়ের নাম : $schoolDisplay",
            marginX, curY, tableW * 0.52f, 13f,
            size = 8.2f, bold = true, align = Paint.Align.LEFT,
            bnFont = bnFont, enFont = enFont, style = style
        )
        drawTextOnly(
            ctx, c, metaRight,
            marginX + tableW * 0.48f, curY, tableW * 0.52f, 13f,
            size = 7.4f, bold = false, align = Paint.Align.RIGHT,
            bnFont = bnFont, enFont = enFont, style = style, inkColor = style.mutedInk
        )
        curY += 16f

        val tableTop = curY
        val headerH = 22f
        val groupBannerH = 16.5f
        val rowH = 18.5f

        // Single 11-column header at top of page table
        c.drawRect(marginX, curY, marginX + tableW, curY + headerH, style.headerBg)
        HEADERS_11.forEachIndexed { idx, hText ->
            cell(
                ctx, c, hText, colStarts[idx], curY, colWidths[idx], headerH,
                size = 7.2f, bold = true, align = Paint.Align.CENTER,
                bnFont = bnFont, enFont = enFont, style = style
            )
        }
        curY += headerH

        page.slices.forEach { slice ->
            // Tinted group separator row for this household
            c.drawRect(marginX, curY, marginX + tableW, curY + groupBannerH, style.groupBannerBg)
            c.drawRect(marginX, curY, marginX + tableW, curY + groupBannerH, style.borderPaint)

            val bannerText = buildHouseholdBannerText(slice, payload)
            drawTextOnly(
                ctx, c, bannerText,
                marginX + 5f, curY, tableW - 10f, groupBannerH,
                size = 7.7f, bold = true, align = Paint.Align.LEFT,
                bnFont = bnFont, enFont = enFont, style = style
            )
            curY += groupBannerH

            val rowsCount = slice.totalRowsToDraw
            for (rIdx in 0 until rowsCount) {
                val item = slice.items.getOrNull(rIdx)
                if (item == null) {
                    for (cIdx in colStarts.indices) {
                        c.drawRect(colStarts[cIdx], curY, colStarts[cIdx] + colWidths[cIdx], curY + rowH, style.borderPaint)
                    }
                } else {
                    if (rIdx % 2 == 1) {
                        c.drawRect(marginX, curY, marginX + tableW, curY + rowH, style.zebraBg)
                    }
                    drawChildRow11(
                        ctx = ctx,
                        c = c,
                        rowNumber = slice.startIndexInHousehold + rIdx + 1,
                        item = item,
                        household = slice.summary.household,
                        ownSchool = ownSchool,
                        colStarts = colStarts,
                        colWidths = colWidths,
                        top = curY,
                        rowH = rowH,
                        fontSize = 7.1f,
                        checkSize = 8.4f,
                        bnFont = bnFont,
                        enFont = enFont,
                        style = style
                    )
                }
                curY += rowH
            }
        }

        c.drawRect(marginX, tableTop, marginX + tableW, curY, style.thickBorderPaint)
        drawLandscapeSignatureFooter(ctx, c, payload, marginX, tableW, LANDSCAPE_H - 22f, bnFont, enFont, style)
    }

    private fun buildHouseholdBannerText(
        slice: PlannedHouseholdSlice,
        payload: ChildSurveyHouseholdPdfPayload
    ): String {
        if (slice.isEmptyTemplate) {
            val (blockLabel, blockVal) = resolveBlockLabelAndValue(slice.summary, payload)
            val blkTxt = if (blockVal.isNotBlank()) "  •  $blockLabel: $blockVal" else "  •  $blockLabel: ...................."
            return "ক্রমিক নং: ........  •  খানা নম্বর: ........  •  খানা প্রধানের নাম: ................................$blkTxt"
        }
        val hh = slice.summary.household
        val serial = slice.summary.serialLabel.ifBlank { bn(slice.summary.serialNumber.toString()) }
        val houseNo = hh.houseNo.trim().let { if (it.isBlank()) "-" else bn(it) }
        val headName = hh.headName.trim().ifBlank { "—" }
        val (blockLabel, blockVal) = resolveBlockLabelAndValue(slice.summary, payload)
        val mob = hh.mobile.trim().takeIf { it.isNotBlank() }?.let(::bn).orEmpty()
        val childCount = slice.summary.items.size
        val cont = if (slice.isContinuation) " (চলমান)" else ""
        return buildList {
            add("ক্রমিক: $serial$cont")
            add("খানা নম্বর: $houseNo")
            add("খানা প্রধান: $headName")
            if (blockVal.isNotBlank()) {
                add("$blockLabel: $blockVal")
            } else if (payload.blockFieldMode == SurveyHouseholdBlockFieldMode.CUSTOM_OR_BLANK) {
                add("$blockLabel: ..........")
            }
            if (mob.isNotBlank()) add("মোবাইল: $mob")
            add("শিশু: ${bn(childCount.toString())} জন")
        }.joinToString("   •   ")
    }

    private fun drawChildRow11(
        ctx: Context?,
        c: Canvas,
        rowNumber: Int,
        item: SurveyResolvedItem,
        household: SurveyHousehold,
        ownSchool: String,
        colStarts: FloatArray,
        colWidths: FloatArray,
        top: Float,
        rowH: Float,
        fontSize: Float,
        checkSize: Float,
        bnFont: String,
        enFont: String,
        style: DrawStyle
    ) {
        val serial = bn(rowNumber.toString())
        val ageTxt = item.resolvedAgeYears?.let { "${bn(it.toString())}+" }.orEmpty()
        val clsTxt = item.snapshot.classLabel.trim()
        val instTxt = item.snapshot.institutionName.trim().ifBlank {
            if (item.snapshot.educationStatus == SurveyEducationStatus.OWN_SCHOOL) ownSchool else ""
        }
        val mobileTxt = item.child.mobile.trim().ifBlank { household.mobile.trim() }.let(::bn)
        val remarkTxt = resolveChildRemark(item)

        val texts = arrayOf(
            serial,
            item.child.name.trim(),
            "",
            "",
            item.child.fatherName.trim(),
            item.child.motherName.trim(),
            ageTxt,
            clsTxt,
            instTxt,
            mobileTxt,
            remarkTxt
        )
        val aligns = arrayOf(
            Paint.Align.CENTER,
            Paint.Align.LEFT,
            Paint.Align.CENTER,
            Paint.Align.CENTER,
            Paint.Align.LEFT,
            Paint.Align.LEFT,
            Paint.Align.CENTER,
            Paint.Align.CENTER,
            Paint.Align.LEFT,
            Paint.Align.CENTER,
            Paint.Align.LEFT
        )

        for (cIdx in colStarts.indices) {
            cell(
                ctx = ctx,
                c = c,
                text = texts[cIdx],
                l = colStarts[cIdx],
                top = top,
                w = colWidths[cIdx],
                h = rowH,
                size = fontSize,
                bold = false,
                align = aligns[cIdx],
                bnFont = bnFont,
                enFont = enFont,
                style = style
            )
        }

        when (item.child.gender) {
            SurveyGender.BOY -> drawCheckmark(
                c = c,
                cx = colStarts[2] + colWidths[2] / 2f,
                cy = top + rowH / 2f,
                size = checkSize,
                paint = style.checkPaint
            )
            SurveyGender.GIRL -> drawCheckmark(
                c = c,
                cx = colStarts[3] + colWidths[3] / 2f,
                cy = top + rowH / 2f,
                size = checkSize,
                paint = style.checkPaint
            )
            else -> Unit
        }
    }

    private fun drawLandscapeSignatureFooter(
        ctx: Context?,
        c: Canvas,
        payload: ChildSurveyHouseholdPdfPayload,
        marginX: Float,
        tableW: Float,
        y: Float,
        bnFont: String,
        enFont: String,
        style: DrawStyle
    ) {
        val (sigLeft, sigRight) = signatureTexts(payload)
        drawTextOnly(
            ctx, c, sigLeft, marginX, y, tableW * 0.52f, 16f,
            size = 7.4f, bold = false, align = Paint.Align.LEFT,
            bnFont = bnFont, enFont = enFont, style = style, inkColor = style.mutedInk
        )
        drawTextOnly(
            ctx, c, sigRight, marginX + tableW * 0.48f, y, tableW * 0.52f, 16f,
            size = 7.4f, bold = false, align = Paint.Align.RIGHT,
            bnFont = bnFont, enFont = enFont, style = style, inkColor = style.mutedInk
        )
    }

    private fun drawPageFooterMeta(
        ctx: Context?,
        c: Canvas,
        payload: ChildSurveyHouseholdPdfPayload,
        pageIndex: Int,
        totalPages: Int,
        marginX: Float,
        width: Float,
        y: Float,
        bnFont: String,
        enFont: String,
        style: DrawStyle
    ) {
        val leftTxt = buildList {
            add("মোট খানা: ${bn(payload.households.size.toString())}টি")
            payload.subtitleNote.trim().takeIf { it.isNotEmpty() }?.let { add(it) }
        }.joinToString("  •  ")
        drawTextOnly(
            ctx, c, leftTxt, marginX, y, width * 0.7f, 11f,
            size = 6.8f, bold = false, align = Paint.Align.LEFT,
            bnFont = bnFont, enFont = enFont, style = style, inkColor = style.mutedInk
        )
        drawTextOnly(
            ctx, c, "পৃষ্ঠা ${bn((pageIndex + 1).toString())} / ${bn(totalPages.toString())}",
            marginX + width * 0.7f, y, width * 0.3f, 11f,
            size = 6.8f, bold = false, align = Paint.Align.RIGHT,
            bnFont = bnFont, enFont = enFont, style = style, inkColor = style.mutedInk
        )
    }

    private fun drawLabelledUnderline(
        ctx: Context?,
        c: Canvas,
        label: String,
        value: String,
        l: Float,
        top: Float,
        totalW: Float,
        h: Float,
        labelW: Float,
        size: Float,
        bnFont: String,
        enFont: String,
        style: DrawStyle
    ) {
        val safeLabelW = labelW.coerceAtMost(totalW * 0.55f)
        drawTextOnly(
            ctx, c, label, l, top, safeLabelW, h,
            size = size, bold = false, align = Paint.Align.LEFT,
            bnFont = bnFont, enFont = enFont, style = style
        )
        val lineL = l + safeLabelW + 2f
        val lineR = l + totalW
        if (value.isNotBlank()) {
            drawTextOnly(
                ctx, c, value, lineL, top, (lineR - lineL).coerceAtLeast(10f), h - 1f,
                size = size, bold = true, align = Paint.Align.LEFT,
                bnFont = bnFont, enFont = enFont, style = style
            )
        }
        c.drawLine(lineL, top + h - 0.5f, lineR, top + h - 0.5f, style.hairlinePaint)
    }

    private fun drawCheckmark(c: Canvas, cx: Float, cy: Float, size: Float, paint: Paint) {
        val path = Path().apply {
            moveTo(cx - size * 0.42f, cy + size * 0.04f)
            lineTo(cx - size * 0.10f, cy + size * 0.38f)
            lineTo(cx + size * 0.46f, cy - size * 0.36f)
        }
        c.drawPath(path, paint)
    }

    private fun cell(
        ctx: Context?,
        c: Canvas,
        text: String,
        l: Float,
        top: Float,
        w: Float,
        h: Float,
        size: Float,
        bold: Boolean = false,
        align: Paint.Align = Paint.Align.CENTER,
        bnFont: String,
        enFont: String,
        style: DrawStyle
    ) {
        c.drawRect(l, top, l + w, top + h, style.borderPaint)
        if (text.isNotBlank()) {
            drawTextOnly(ctx, c, text, l, top, w, h, size, bold, align, bnFont, enFont, style)
        }
    }

    private fun drawTextOnly(
        ctx: Context?,
        c: Canvas,
        text: String,
        l: Float,
        top: Float,
        w: Float,
        h: Float,
        size: Float,
        bold: Boolean,
        align: Paint.Align = Paint.Align.CENTER,
        bnFont: String,
        enFont: String,
        style: DrawStyle,
        inkColor: Int = style.ink
    ) {
        if (text.isBlank()) return
        val padX = if (w <= 28f) 1.2f else 2.5f
        val availW = (w - padX * 2f).coerceAtLeast(4f)
        val availH = (h - 1.5f).coerceAtLeast(4f)
        val dp = PdfGen.dualPaint(ctx, size, bold, bnFont, enFont, inkColor)

        val hasBreak = text.contains("\n")
        val canWrap = hasBreak || h >= 16.5f
        var lines = if (canWrap) wrapText(text, dp, availW) else listOf(text)

        while (dp.textSize > 4.4f) {
            val maxLineW = lines.maxOfOrNull { PdfGen.measureMixedText(it, dp) } ?: 0f
            val totalH = if (lines.size == 1) dp.textSize * 0.92f else lines.size * dp.textSize * 1.12f
            if (maxLineW <= availW && totalH <= availH) break
            dp.textSize = max(4.4f, dp.textSize - 0.25f)
            if (canWrap) lines = wrapText(text, dp, availW)
        }

        val lh = dp.textSize * 1.12f
        var curY = if (lines.size == 1) {
            top + h / 2f + dp.textSize * 0.30f
        } else {
            top + (h - lh * (lines.size - 1)) / 2f + dp.textSize * 0.30f
        }
        val xPos = when (align) {
            Paint.Align.LEFT -> l + padX
            Paint.Align.CENTER -> l + w / 2f
            Paint.Align.RIGHT -> l + w - padX
        }
        c.save()
        c.clipRect(RectF(l + 0.3f, top + 0.3f, l + w - 0.3f, top + h - 0.3f))
        lines.forEach { ln ->
            PdfGen.drawMixedText(c, ln, xPos, curY, dp, align)
            curY += lh
        }
        c.restore()
    }

    private fun wrapText(text: String, dp: PdfGen.DualPaint, maxW: Float): List<String> {
        val out = mutableListOf<String>()
        text.split("\n").forEach { para ->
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
            if (cur.isNotEmpty() || para.isEmpty()) out += cur
        }
        return out
    }
}
