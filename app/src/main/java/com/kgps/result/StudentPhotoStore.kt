package com.kgps.result

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * শিক্ষার্থীর পাসপোর্ট/প্রোফাইল ছবির লোকাল স্টোরেজ ও হালকা ক্যাশ।
 * - প্রোফাইল/ডিসপ্লে ও Drive সিঙ্কের ছবি `filesDir/student_photos/<safeId>.jpg` (সর্বোচ্চ 1080px, JPEG 82%)।
 * - পুনরায় রিসাইজ ও ক্রপ করার জন্য মূল আনক্রপড মাস্টার ছবি `filesDir/student_photo_masters/<safeId>.jpg` (সর্বোচ্চ 1080px, JPEG 82%) হিসেবে আলাদাভাবে সংরক্ষিত থাকে।
 * - ছবি তথ্য ব্যাকআপ (JSON/sync_chunks) থেকে সম্পূর্ণ আলাদা রাখা হয় এবং পৃথকভাবে Drive-এ সিঙ্ক হয়।
 */
object StudentPhotoStore {
    private const val DIR_NAME = "student_photos"
    private const val MASTER_DIR_NAME = "student_photo_masters"
    private const val ARCHIVE_CACHE_DIR_NAME = "student_photo_archive_cache"
    const val MAX_PORTRAIT_PX = 1080
    const val JPEG_QUALITY = 82
    const val MAX_MASTER_PX = 1080
    const val MASTER_JPEG_QUALITY = 82
    private const val MAX_ARCHIVE_CACHE_FILES = 80

    private val _photoVersion = MutableStateFlow(0)
    val photoVersion: StateFlow<Int> = _photoVersion.asStateFlow()

    private const val MAX_MEMORY_CACHE_BYTES = 16 * 1024 * 1024 // 16 MB max

    private val memoryCache = object : LruCache<String, Bitmap>(MAX_MEMORY_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            if (value.isRecycled) return 1
            return value.allocationByteCount.coerceAtLeast(1)
        }
    }

    data class LocalPhotoSummary(
        val count: Int = 0,
        val totalBytes: Long = 0L
    )

    internal fun safeKey(studentId: String): String {
        val clean = studentId.trim().replace(Regex("[^A-Za-z0-9_-]"), "_")
        return clean.ifBlank { "unknown" }
    }

    private fun safeFileName(studentId: String): String = safeKey(studentId) + ".jpg"

    fun photoDir(ctx: Context): File =
        File(ctx.applicationContext.filesDir, DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    fun masterPhotoDir(ctx: Context): File =
        File(ctx.applicationContext.filesDir, MASTER_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    fun photoFile(ctx: Context, studentId: String): File =
        File(photoDir(ctx), safeFileName(studentId))

    fun masterPhotoFile(ctx: Context, studentId: String): File =
        File(masterPhotoDir(ctx), safeFileName(studentId))

    fun hasPhoto(ctx: Context, studentId: String): Boolean {
        if (studentId.isBlank()) return false
        if (memoryCache.get(studentId) != null) return true
        val f = photoFile(ctx, studentId)
        return f.exists() && f.length() > 0L
    }

    fun hasMasterPhoto(ctx: Context, studentId: String): Boolean {
        if (studentId.isBlank()) return false
        val f = masterPhotoFile(ctx, studentId)
        return f.exists() && f.length() > 0L
    }

    fun readPhotoBytes(ctx: Context, studentId: String): ByteArray? {
        if (studentId.isBlank()) return null
        val f = photoFile(ctx, studentId)
        if (!f.exists() || f.length() <= 0L) return null
        return runCatching { f.readBytes() }.getOrNull()?.takeIf { it.isNotEmpty() }
    }

    fun writePhotoBytes(ctx: Context, studentId: String, bytes: ByteArray): Boolean {
        if (studentId.isBlank() || bytes.isEmpty()) return false
        return runCatching {
            val target = photoFile(ctx, studentId)
            val tmp = File(target.parentFile, "${target.name}.tmp")
            tmp.writeBytes(bytes)
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            memoryCache.remove(studentId)
            _photoVersion.update { it + 1 }
            true
        }.getOrDefault(false)
    }

    fun computeSha256(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun computeLocalPhotoHash(ctx: Context, studentId: String): String? {
        val bytes = readPhotoBytes(ctx, studentId) ?: return null
        return computeSha256(bytes)
    }

    fun localPhotoSummary(ctx: Context): LocalPhotoSummary {
        val dir = File(ctx.applicationContext.filesDir, DIR_NAME)
        if (!dir.exists() || !dir.isDirectory) return LocalPhotoSummary()
        val files = dir.listFiles { f ->
            f.isFile && f.name.endsWith(".jpg", ignoreCase = true) && f.length() > 0L
        }.orEmpty()
        return LocalPhotoSummary(
            count = files.size,
            totalBytes = files.sumOf { it.length() }
        )
    }

    fun peekMemoryCache(studentId: String): Bitmap? {
        if (studentId.isBlank()) return null
        return memoryCache.get(studentId)?.takeIf { !it.isRecycled }
    }

    fun loadPhotoBitmap(ctx: Context, studentId: String): Bitmap? {
        if (studentId.isBlank()) return null
        memoryCache.get(studentId)?.takeIf { !it.isRecycled }?.let { return it }
        val f = photoFile(ctx, studentId)
        if (!f.exists() || f.length() <= 0L) return null
        return runCatching {
            BitmapFactory.decodeFile(f.absolutePath)?.also { bmp ->
                memoryCache.put(studentId, bmp)
            }
        }.getOrNull()
    }

    fun loadMasterPhotoBitmap(ctx: Context, studentId: String): Bitmap? {
        if (studentId.isBlank()) return null
        val f = masterPhotoFile(ctx, studentId)
        if (!f.exists() || f.length() <= 0L) return null
        return runCatching {
            BitmapFactory.decodeFile(f.absolutePath)
        }.getOrNull()?.takeIf { !it.isRecycled && it.width > 0 && it.height > 0 }
    }

    fun saveMasterPhotoBitmap(ctx: Context, studentId: String, rawBitmap: Bitmap): Boolean {
        if (studentId.isBlank() || rawBitmap.isRecycled || rawBitmap.width <= 0 || rawBitmap.height <= 0) {
            return false
        }
        return try {
            val scaled = downscaleForPortrait(rawBitmap, MAX_MASTER_PX)
            val target = masterPhotoFile(ctx, studentId)
            val tmp = File(target.parentFile, "${target.name}.tmp")
            FileOutputStream(tmp).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, MASTER_JPEG_QUALITY, out)
            }
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun savePhotoBitmap(ctx: Context, studentId: String, rawBitmap: Bitmap): Bitmap? {
        if (studentId.isBlank() || rawBitmap.isRecycled || rawBitmap.width <= 0 || rawBitmap.height <= 0) {
            return null
        }
        return try {
            val scaled = downscaleForPortrait(rawBitmap, MAX_PORTRAIT_PX)
            val target = photoFile(ctx, studentId)
            val tmp = File(target.parentFile, "${target.name}.tmp")
            FileOutputStream(tmp).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            memoryCache.put(studentId, scaled)
            _photoVersion.update { it + 1 }
            LocalDataChangeBus.emitStudentPhotoChanged(studentId = studentId, deleted = false)
            scaled
        } catch (_: Throwable) {
            null
        }
    }

    fun deletePhoto(ctx: Context, studentId: String, notifyCloudSync: Boolean = true) {
        if (studentId.isBlank()) return
        memoryCache.remove(studentId)
        val deleted = runCatching {
            val f = photoFile(ctx, studentId)
            val master = masterPhotoFile(ctx, studentId)
            val d1 = if (f.exists()) f.delete() else false
            if (master.exists()) master.delete()
            d1
        }.getOrDefault(false)
        if (deleted) {
            _photoVersion.update { it + 1 }
            if (notifyCloudSync) {
                LocalDataChangeBus.emitStudentPhotoChanged(studentId = studentId, deleted = true)
            }
        }
    }

    fun clearAllPhotos(ctx: Context) {
        memoryCache.evictAll()
        runCatching {
            val dir = photoDir(ctx)
            dir.listFiles()?.forEach { it.delete() }
            val masterDir = masterPhotoDir(ctx)
            masterDir.listFiles()?.forEach { it.delete() }
        }
        _photoVersion.update { it + 1 }
    }

    fun archiveCacheDir(ctx: Context): File =
        File(ctx.applicationContext.cacheDir, ARCHIVE_CACHE_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    fun readArchiveCachedBytes(ctx: Context, sha256: String): ByteArray? {
        val clean = sha256.trim().lowercase().replace(Regex("[^a-f0-9]"), "")
        if (clean.isBlank()) return null
        val file = File(archiveCacheDir(ctx), "$clean.jpg")
        if (!file.exists() || file.length() <= 0L) return null
        return runCatching { file.readBytes() }.getOrNull()?.takeIf { it.isNotEmpty() }
    }

    fun writeArchiveCachedBytes(ctx: Context, sha256: String, bytes: ByteArray) {
        val clean = sha256.trim().lowercase().replace(Regex("[^a-f0-9]"), "")
        if (clean.isBlank() || bytes.isEmpty()) return
        runCatching {
            val dir = archiveCacheDir(ctx)
            val file = File(dir, "$clean.jpg")
            file.writeBytes(bytes)
            val all = dir.listFiles()?.sortedByDescending { it.lastModified() }.orEmpty()
            if (all.size > MAX_ARCHIVE_CACHE_FILES) {
                all.drop(MAX_ARCHIVE_CACHE_FILES).forEach { it.delete() }
            }
        }
    }

    private fun downscaleForPortrait(src: Bitmap, maxLongestSide: Int): Bitmap {
        val w = src.width
        val h = src.height
        val longest = max(w, h)
        if (longest <= maxLongestSide) {
            return runCatching { src.copy(Bitmap.Config.ARGB_8888, false) }.getOrNull() ?: src
        }
        val ratio = maxLongestSide.toFloat() / longest.toFloat()
        val dstW = (w * ratio).roundToInt().coerceAtLeast(1)
        val dstH = (h * ratio).roundToInt().coerceAtLeast(1)
        return runCatching { Bitmap.createScaledBitmap(src, dstW, dstH, true) }.getOrNull() ?: src
    }
}
