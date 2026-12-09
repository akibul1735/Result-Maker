package com.kgps.result.ai

import android.content.Context
import android.graphics.Bitmap
import com.kgps.result.BlankSheetQrMeta
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.fromBn
import com.kgps.result.termNameBn
import java.io.File
import java.io.FileOutputStream

enum class QueuedPageStatus {
    PENDING,
    SCANNING,
    DONE,
    FAILED
}

data class QueuedScanPage(
    val id: String,
    val sourceCachePath: String,
    val originalCachePath: String,
    val hasEditBackup: Boolean = false,
    val autoCleaned: Boolean = false,
    val appliedSkewDeg: Float = 0f,
    val thumbnail: Bitmap? = null,
    val detection: SheetScanDetection = SheetScanDetection(),
    val resolvedQrMeta: BlankSheetQrMeta? = null,
    val resolvedSource: String? = null,
    val status: QueuedPageStatus = QueuedPageStatus.PENDING,
    val errorMessage: String? = null,
    val extractedClassSheet: ExtractedClassSheet? = null,
    val extractedSingle: ExtractedMarksheet? = null,
    val imageHash: String? = null,
    val isConfirmedAdded: Boolean = false,
    val confirmedNote: String? = null
) {
    val scannedRowCount: Int
        get() = extractedClassSheet?.rows?.size ?: if (extractedSingle != null) 1 else 0
}

data class MultiScanProgressState(
    val isRunning: Boolean = false,
    val currentPageNum: Int = 0,
    val totalToScan: Int = 0,
    val completedInRun: Int = 0,
    val failedInRun: Int = 0,
    val pauseCooldownSec: Int = 0,
    val statusMessage: String = ""
)

object MultiPageScanQueue {
    const val MAX_QUEUED_PAGES = 15
    private const val QUEUE_DIR_NAME = "ai_scan_queue"

    private fun queueDir(context: Context): File {
        val dir = File(context.cacheDir, QUEUE_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun cleanupQueueFiles(context: Context, keepPaths: Set<String> = emptySet()) {
        runCatching {
            val dir = File(context.cacheDir, QUEUE_DIR_NAME)
            if (!dir.exists()) return
            dir.listFiles()?.forEach { f ->
                if (f.isFile && f.absolutePath !in keepPaths) {
                    f.delete()
                }
            }
        }
    }

    fun saveMasterBitmapToCache(context: Context, bitmap: Bitmap, tag: String): String? {
        return runCatching {
            val file = File(queueDir(context), "page_${tag}_${System.currentTimeMillis()}_${(100..999).random()}.jpg")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            file.absolutePath
        }.getOrNull()
    }

    fun decodeCachedBitmap(path: String): Bitmap? {
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            android.graphics.BitmapFactory.decodeFile(file.absolutePath)
        }.getOrNull()
    }

    fun buildThumbnail(src: Bitmap, documentEnhance: Boolean, maxSide: Int = 260): Bitmap? {
        return buildThumbnail(src, VisionFilterMode.fromBoolean(documentEnhance), maxSide)
    }

    fun buildThumbnail(src: Bitmap, filterMode: VisionFilterMode, maxSide: Int = 260): Bitmap? {
        return runCatching {
            VisionImageOptimizer.buildFilteredBitmap(
                src = src,
                filterMode = filterMode,
                maxLongestSide = maxSide
            )
        }.getOrNull()
    }

    /**
     * একাধিক স্ক্যান করা শ্রেণি-নম্বরপত্র পাতার ফলাফল একত্রে একটি প্রিভিউ টেবিলে মার্জ করে:
     * - রোল নম্বর অনুযায়ী প্রাকৃতিক ক্রমে সাজায়।
     * - ভিন্ন শ্রেণি, প্রান্তিক বা বিষয় ধরা পড়লে সতর্কবার্তা যুক্ত করে।
     * - শেয়ার্ড কার্যদিবস ও টেমপ্লেট মেটাডাটা সমন্বয় করে।
     */
    fun mergeExtractedClassSheets(
        pageResults: List<Pair<Int, ExtractedClassSheet>>
    ): ExtractedClassSheet? {
        if (pageResults.isEmpty()) return null
        if (pageResults.size == 1) return pageResults.first().second

        val base = pageResults.first().second
        val warnings = base.warnings.toMutableList()
        val combinedWorkingDays = base.sharedWorkingDaysByTerm.toMutableMap()
        val combinedMonthWorkingDays = base.monthlyWorkingDays.toMutableMap()
        val combinedCustomTitles = base.customColumnTitles.toMutableList()
        var mergedHasRoll = base.hasRollColumn
        var mergedHasName = base.hasNameColumn
        var mergedHideTerm = base.hideTermInHeader

        val mismatchPages = mutableListOf<String>()
        val mergedRows = mutableListOf<ScannedStudentRow>()

        pageResults.forEachIndexed { idx, (pageNumber, sheet) ->
            if (idx > 0) {
                sheet.sharedWorkingDaysByTerm.forEach { (term, valStr) ->
                    if (valStr.isNotBlank() && combinedWorkingDays[term].isNullOrBlank()) {
                        combinedWorkingDays[term] = valStr
                    }
                }
                sheet.monthlyWorkingDays.forEach { (month, valStr) ->
                    if (valStr.isNotBlank() && combinedMonthWorkingDays[month].isNullOrBlank()) {
                        combinedMonthWorkingDays[month] = valStr
                    }
                }
                if (combinedCustomTitles.isEmpty() && sheet.customColumnTitles.isNotEmpty()) {
                    combinedCustomTitles.addAll(sheet.customColumnTitles)
                }
                if (sheet.hasRollColumn) mergedHasRoll = true
                if (sheet.hasNameColumn) mergedHasName = true
                if (sheet.hideTermInHeader) mergedHideTerm = true
                val clsDiff = sheet.cls != base.cls
                val termDiff = base.sheetKind == ClassSheetKind.SINGLE_TERM_MARKS && sheet.term != base.term
                val isClassLevel = base.sheetKind in setOf(
                    ClassSheetKind.ATTENDANCE_TRAITS,
                    ClassSheetKind.MONTHLY_ATTENDANCE,
                    ClassSheetKind.CUSTOM_FORM
                )
                val subDiff = !isClassLevel &&
                    sheet.subKey.isNotBlank() &&
                    base.subKey.isNotBlank() &&
                    sheet.subKey != base.subKey
                if (clsDiff || termDiff || subDiff) {
                    val desc = buildString {
                        append("পাতা ${bn(pageNumber.toString())} (${classNameBn(sheet.cls)}")
                        if (sheet.sheetKind == ClassSheetKind.SINGLE_TERM_MARKS) {
                            append(" · ${termNameBn(sheet.term)}")
                        }
                        if (sheet.subKey.isNotBlank() && sheet.sheetKind !in setOf(ClassSheetKind.ATTENDANCE_TRAITS, ClassSheetKind.MONTHLY_ATTENDANCE, ClassSheetKind.CUSTOM_FORM)) {
                            append(" · ${sheet.subKey}")
                        }
                        append(")")
                    }
                    mismatchPages.add(desc)
                }
                sheet.warnings.forEach { w ->
                    if (w !in warnings) warnings.add(w)
                }
            }
            mergedRows.addAll(sheet.rows)
        }

        if (mismatchPages.isNotEmpty()) {
            warnings.add(
                0,
                "সতর্কতা: মূল পাতার সাথে অমিল পাওয়া গেছে (${mismatchPages.joinToString(", ")}) — সংরক্ষণের আগে যাচাই করুন।"
            )
        }

        val sortedRows = mergedRows.sortedWith(
            compareBy<ScannedStudentRow> { row ->
                fromBn(row.rollText.trim()).toIntOrNull() ?: Int.MAX_VALUE
            }.thenBy { it.rollText.trim() }
        )

        val summary = "মোট ${bn(pageResults.size.toString())}টি পাতা থেকে ${bn(sortedRows.size.toString())} জন শিক্ষার্থীর তথ্য একত্রিত হয়েছে"

        return base.copy(
            rows = sortedRows,
            warnings = warnings.distinct(),
            sharedWorkingDaysByTerm = combinedWorkingDays,
            monthlyWorkingDays = combinedMonthWorkingDays,
            customColumnTitles = combinedCustomTitles,
            hasRollColumn = mergedHasRoll,
            hasNameColumn = mergedHasName,
            hideTermInHeader = mergedHideTerm,
            summary = summary
        )
    }

    fun buildGroupKey(sheet: ExtractedClassSheet): String {
        val safeCls = sheet.cls.coerceIn(1, 20)
        val effectiveTerm = when (sheet.sheetKind) {
            ClassSheetKind.THREE_TERM_MARKS,
            ClassSheetKind.ATTENDANCE_TRAITS -> 0
            ClassSheetKind.MONTHLY_ATTENDANCE,
            ClassSheetKind.CUSTOM_FORM -> if (sheet.hideTermInHeader) 0 else sheet.term.coerceIn(1, 3)
            ClassSheetKind.SINGLE_TERM_MARKS -> sheet.term.coerceIn(1, 3)
        }
        val effectiveSub = when (sheet.sheetKind) {
            ClassSheetKind.ATTENDANCE_TRAITS,
            ClassSheetKind.MONTHLY_ATTENDANCE,
            ClassSheetKind.CUSTOM_FORM -> ""
            ClassSheetKind.SINGLE_TERM_MARKS,
            ClassSheetKind.THREE_TERM_MARKS -> sheet.subKey.trim().uppercase()
        }
        val effectiveTitle = if (sheet.sheetKind == ClassSheetKind.CUSTOM_FORM) {
            sheet.sheetTitle.trim().lowercase()
        } else {
            ""
        }
        return "${sheet.sheetKind.name}|$safeCls|$effectiveTerm|$effectiveSub|$effectiveTitle"
    }

    fun groupExtractedClassSheets(
        pages: List<QueuedScanPage>,
        existingGroups: List<ScannedSheetGroup> = emptyList()
    ): List<ScannedSheetGroup> {
        val entriesByKey = linkedMapOf<String, MutableList<Pair<Int, QueuedScanPage>>>()
        pages.forEachIndexed { idx, page ->
            val sheet = page.extractedClassSheet ?: return@forEachIndexed
            val key = buildGroupKey(sheet)
            entriesByKey.getOrPut(key) { mutableListOf() }.add((idx + 1) to page)
        }
        if (entriesByKey.isEmpty()) return emptyList()

        val existingByKey = existingGroups.associateBy { it.groupKey }
        return entriesByKey.mapNotNull { (key, pageEntries) ->
            val pageIds = pageEntries.map { it.second.id }
            val pageNumbers = pageEntries.map { it.first }
            val existing = existingByKey[key]
            if (existing != null && existing.pageIds == pageIds) {
                existing.copy(pageNumbers = pageNumbers)
            } else {
                val merged = mergeExtractedClassSheets(
                    pageEntries.mapNotNull { (pageNum, page) ->
                        page.extractedClassSheet?.let { sheet -> pageNum to sheet }
                    }
                ) ?: return@mapNotNull null
                ScannedSheetGroup(
                    groupKey = key,
                    pageIds = pageIds,
                    pageNumbers = pageNumbers,
                    sheet = merged,
                    isSaved = existing?.isSaved == true && existing.pageIds == pageIds,
                    savedSummaryBn = if (existing?.isSaved == true && existing.pageIds == pageIds) existing.savedSummaryBn else null
                )
            }
        }
    }
}

data class ScannedSheetGroup(
    val groupKey: String,
    val pageIds: List<String>,
    val pageNumbers: List<Int>,
    val sheet: ExtractedClassSheet,
    val isSaved: Boolean = false,
    val savedSummaryBn: String? = null
)

