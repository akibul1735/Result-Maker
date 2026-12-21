package com.kgps.result.photo

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.kgps.result.bn
import com.kgps.result.fromBn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class PhotoNamePattern(val labelBn: String) {
    YEAR_CLASS_ROLL_NAME("শিক্ষাবর্ষ_শ্রেণি_রোল_নাম"),
    CLASS_ROLL_NAME("শ্রেণি_রোল_নাম"),
    ROLL_NAME("রোল_নাম"),
    YEAR_ROLL_NAME("শিক্ষাবর্ষ_রোল_নাম"),
    NAME_ROLL_CLASS("নাম_রোল_শ্রেণি")
}

data class ExportableStudentPhoto(
    val key: String,
    val studentId: String,
    val name: String,
    val yearLabel: String,
    val classLabel: String,
    val roll: Int,
    val archived: Boolean = false,
    val bytesLoader: suspend () -> ByteArray?
)

data class BatchPhotoExportResult(
    val exportedCount: Int,
    val missingNames: List<String>
)

object BatchPhotoExporter {

    private fun sanitizePart(raw: String, fallback: String): String {
        val cleaned = raw.trim()
            .replace(Regex("[/\\\\:*?\"<>|]+"), "")
            .replace(Regex("\\s+"), "_")
            .trim('_', '.')
            .take(36)
        return cleaned.ifBlank { fallback }
    }

    private fun formatNum(value: String, useBanglaDigits: Boolean): String {
        return if (useBanglaDigits) bn(fromBn(value)) else fromBn(value)
    }

    fun buildFileName(
        yearLabel: String,
        classLabel: String,
        roll: Int,
        name: String,
        pattern: PhotoNamePattern,
        useBanglaDigits: Boolean
    ): String {
        val yr = sanitizePart(formatNum(yearLabel, useBanglaDigits), if (useBanglaDigits) "২০২৬" else "2026")
        val cls = sanitizePart(classLabel, "শ্রেণি")
        val rollRaw = roll.coerceIn(0, 9999).toString().padStart(2, '0')
        val rollStr = formatNum(rollRaw, useBanglaDigits)
        val nm = sanitizePart(name, "শিক্ষার্থী")

        val base = when (pattern) {
            PhotoNamePattern.YEAR_CLASS_ROLL_NAME -> "${yr}_${cls}_${rollStr}_${nm}"
            PhotoNamePattern.CLASS_ROLL_NAME -> "${cls}_${rollStr}_${nm}"
            PhotoNamePattern.ROLL_NAME -> "${rollStr}_${nm}"
            PhotoNamePattern.YEAR_ROLL_NAME -> "${yr}_${rollStr}_${nm}"
            PhotoNamePattern.NAME_ROLL_CLASS -> "${nm}_${rollStr}_${cls}"
        }
        return "$base.jpg"
    }

    fun ensureUniqueEntryName(rawName: String, usedLower: MutableSet<String>): String {
        val candidate = rawName.ifBlank { "student.jpg" }
        if (usedLower.add(candidate.lowercase())) return candidate
        val dotIdx = candidate.lastIndexOf('.')
        val stem = if (dotIdx > 0) candidate.substring(0, dotIdx) else candidate
        val ext = if (dotIdx > 0) candidate.substring(dotIdx) else ".jpg"
        var n = 2
        while (true) {
            val next = "${stem}_${n}${ext}"
            if (usedLower.add(next.lowercase())) return next
            n++
        }
    }

    suspend fun exportToZip(
        context: Context,
        targetUri: Uri,
        items: List<ExportableStudentPhoto>,
        pattern: PhotoNamePattern,
        useBanglaDigits: Boolean,
        groupBySubFolders: Boolean,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }
    ): BatchPhotoExportResult = withContext(Dispatchers.IO) {
        val missing = mutableListOf<String>()
        val usedPaths = mutableSetOf<String>()
        var exported = 0

        context.contentResolver.openOutputStream(targetUri)?.use { outStream ->
            ZipOutputStream(outStream.buffered()).use { zip ->
                items.forEachIndexed { idx, item ->
                    val bytes = runCatching { item.bytesLoader() }.getOrNull()
                    if (bytes == null || bytes.isEmpty()) {
                        missing.add("${item.name.ifBlank { "নামহীন" }} (রোল ${bn(item.roll.toString())})")
                    } else {
                        val fileName = buildFileName(
                            yearLabel = item.yearLabel,
                            classLabel = item.classLabel,
                            roll = item.roll,
                            name = item.name,
                            pattern = pattern,
                            useBanglaDigits = useBanglaDigits
                        )
                        val rawPath = if (groupBySubFolders) {
                            val yrFolder = sanitizePart(formatNum(item.yearLabel, useBanglaDigits), "Year")
                            val clsFolder = sanitizePart(item.classLabel, "Class")
                            "$yrFolder/$clsFolder/$fileName"
                        } else {
                            fileName
                        }
                        val entryPath = ensureUniqueEntryName(rawPath, usedPaths)
                        zip.putNextEntry(ZipEntry(entryPath))
                        zip.write(bytes)
                        zip.closeEntry()
                        exported++
                    }
                    onProgress(idx + 1, items.size)
                }
            }
        } ?: error("ফাইলটি তৈরি করা যায়নি")

        BatchPhotoExportResult(exportedCount = exported, missingNames = missing)
    }

    suspend fun exportToFolder(
        context: Context,
        treeUri: Uri,
        items: List<ExportableStudentPhoto>,
        pattern: PhotoNamePattern,
        useBanglaDigits: Boolean,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }
    ): BatchPhotoExportResult = withContext(Dispatchers.IO) {
        val rootDir = DocumentFile.fromTreeUri(context, treeUri)
            ?: error("নির্বাচিত ফোল্ডারে লেখা যাচ্ছে না")
        val missing = mutableListOf<String>()
        val usedNames = mutableSetOf<String>()
        var exported = 0

        items.forEachIndexed { idx, item ->
            val bytes = runCatching { item.bytesLoader() }.getOrNull()
            if (bytes == null || bytes.isEmpty()) {
                missing.add("${item.name.ifBlank { "নামহীন" }} (রোল ${bn(item.roll.toString())})")
            } else {
                val baseName = buildFileName(
                    yearLabel = item.yearLabel,
                    classLabel = item.classLabel,
                    roll = item.roll,
                    name = item.name,
                    pattern = pattern,
                    useBanglaDigits = useBanglaDigits
                )
                val finalName = ensureUniqueEntryName(baseName, usedNames)
                val existing = rootDir.findFile(finalName)
                existing?.delete()
                val doc = rootDir.createFile("image/jpeg", finalName.removeSuffix(".jpg"))
                if (doc != null) {
                    val wrote = runCatching {
                        context.contentResolver.openOutputStream(doc.uri)?.use { out ->
                            out.write(bytes)
                        } != null
                    }.getOrDefault(false)
                    if (wrote) exported++ else missing.add("${item.name.ifBlank { "নামহীন" }} (রোল ${bn(item.roll.toString())})")
                } else {
                    missing.add("${item.name.ifBlank { "নামহীন" }} (রোল ${bn(item.roll.toString())})")
                }
            }
            onProgress(idx + 1, items.size)
        }

        BatchPhotoExportResult(exportedCount = exported, missingNames = missing)
    }
}
