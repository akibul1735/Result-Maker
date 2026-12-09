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
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * শিক্ষার্থীর পাসপোর্ট/প্রোফাইল ছবির লোকাল স্টোরেজ ও হালকা ক্যাশ।
 * - প্রতিটি শিক্ষার্থীর ছবি `filesDir/student_photos/<safeId>.jpg` হিসেবে সর্বোচ্চ 512px এবং
 *   комপ্রেসড JPEG আকারে সংরক্ষিত থাকে (ডাটাবেস ডকুমেন্ট ভারী করে না)।
 */
object StudentPhotoStore {
    private const val DIR_NAME = "student_photos"
    private const val MAX_PORTRAIT_PX = 512
    private const val JPEG_QUALITY = 86

    private val _photoVersion = MutableStateFlow(0)
    val photoVersion: StateFlow<Int> = _photoVersion.asStateFlow()

    private val memoryCache = object : LruCache<String, Bitmap>(48) {}

    private fun safeFileName(studentId: String): String {
        val clean = studentId.trim().replace(Regex("[^A-Za-z0-9_-]"), "_")
        return (clean.ifBlank { "unknown" }) + ".jpg"
    }

    fun photoDir(ctx: Context): File =
        File(ctx.applicationContext.filesDir, DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    fun photoFile(ctx: Context, studentId: String): File =
        File(photoDir(ctx), safeFileName(studentId))

    fun hasPhoto(ctx: Context, studentId: String): Boolean {
        if (studentId.isBlank()) return false
        if (memoryCache.get(studentId) != null) return true
        val f = photoFile(ctx, studentId)
        return f.exists() && f.length() > 0L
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

    fun savePhotoBitmap(ctx: Context, studentId: String, rawBitmap: Bitmap): Bitmap? {
        if (studentId.isBlank() || rawBitmap.isRecycled || rawBitmap.width <= 0 || rawBitmap.height <= 0) {
            return null
        }
        return runCatching {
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
            scaled
        }.getOrNull()
    }

    fun deletePhoto(ctx: Context, studentId: String) {
        if (studentId.isBlank()) return
        memoryCache.remove(studentId)
        val deleted = runCatching {
            val f = photoFile(ctx, studentId)
            if (f.exists()) f.delete() else false
        }.getOrDefault(false)
        if (deleted) {
            _photoVersion.update { it + 1 }
        }
    }

    fun clearAllPhotos(ctx: Context) {
        memoryCache.evictAll()
        runCatching {
            val dir = photoDir(ctx)
            dir.listFiles()?.forEach { it.delete() }
        }
        _photoVersion.update { it + 1 }
    }

    private fun downscaleForPortrait(src: Bitmap, maxLongestSide: Int): Bitmap {
        val w = src.width
        val h = src.height
        val longest = max(w, h)
        if (longest <= maxLongestSide) {
            return if (src.config == Bitmap.Config.ARGB_8888) src.copy(Bitmap.Config.ARGB_8888, false)
            else src.copy(Bitmap.Config.ARGB_8888, false)
        }
        val ratio = maxLongestSide.toFloat() / longest.toFloat()
        val dstW = (w * ratio).roundToInt().coerceAtLeast(1)
        val dstH = (h * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, dstW, dstH, true)
    }
}
