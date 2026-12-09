package com.kgps.result.ai

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

data class ConfirmedImageRecord(
    val hash: String,
    val confirmedAtMs: Long,
    val labelBn: String,
    val rowCount: Int,
    val sourceType: String
)

/**
 * ডিভাইস-লোকাল স্টোর: যে ছবির স্ক্যান ডেটা শিক্ষক চূড়ান্তভাবে সংরক্ষণ/যুক্ত করেছেন,
 * তার SHA-256 ফিঙ্গারপ্রিন্ট সংরক্ষণ করে রাখে—যাতে বর্তমান সেশনে ও পরবর্তীতে গ্যালারি থেকে
 * একই ছবি পুনরায় বাছাই করলেও "✓ যুক্ত হয়েছে" চিহ্ন দেখায়।
 */
object ConfirmedImageStore {
    private const val PREF_NAME = "confirmed_sheet_images_prefs"
    private const val KEY_RECORDS_JSON = "confirmed_records_v1"
    private const val MAX_RECORDS = 500
    private val lock = Any()

    fun computeUriHash(context: Context, uri: Uri): String? {
        return runCatching {
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(64 * 1024)
            context.contentResolver.openInputStream(uri)?.use { input ->
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    digest.update(buffer, 0, read)
                }
            } ?: return null
            digest.digest().joinToString("") { "%02x".format(it) }
        }.getOrNull()
    }

    fun computeFileHash(path: String?): String? {
        val clean = path?.trim().orEmpty()
        if (clean.isEmpty()) return null
        val file = File(clean)
        if (!file.exists() || !file.isFile) return null
        return runCatching {
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(64 * 1024)
            FileInputStream(file).use { input ->
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    digest.update(buffer, 0, read)
                }
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        }.getOrNull()
    }

    fun computeBitmapHash(bitmap: Bitmap): String? {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return null
        return runCatching {
            val scaled = if (maxOf(bitmap.width, bitmap.height) > 256) {
                val ratio = 256f / maxOf(bitmap.width, bitmap.height).toFloat()
                Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * ratio).toInt().coerceAtLeast(1),
                    (bitmap.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                bitmap
            }
            try {
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 75, out)
                val digest = MessageDigest.getInstance("SHA-256")
                digest.digest(out.toByteArray()).joinToString("") { "%02x".format(it) }
            } finally {
                if (scaled !== bitmap && !scaled.isRecycled) {
                    scaled.recycle()
                }
            }
        }.getOrNull()
    }

    fun getAllRecords(context: Context): Map<String, ConfirmedImageRecord> {
        synchronized(lock) {
            return readMapLocked(context)
        }
    }

    fun getRecord(context: Context, hash: String?): ConfirmedImageRecord? {
        val clean = hash?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        synchronized(lock) {
            return readMapLocked(context)[clean]
        }
    }

    fun markConfirmed(
        context: Context,
        hashes: Collection<String>,
        labelBn: String,
        rowCount: Int,
        sourceType: String
    ) {
        val cleanHashes = hashes.mapNotNull { it.trim().takeIf { h -> h.isNotEmpty() } }.distinct()
        if (cleanHashes.isEmpty()) return
        val now = System.currentTimeMillis()
        synchronized(lock) {
            val map = readMapLocked(context).toMutableMap()
            for (h in cleanHashes) {
                map[h] = ConfirmedImageRecord(
                    hash = h,
                    confirmedAtMs = now,
                    labelBn = labelBn.trim().ifBlank { "যুক্ত হয়েছে" },
                    rowCount = rowCount.coerceAtLeast(0),
                    sourceType = sourceType.trim().ifBlank { "SCAN" }
                )
            }
            writeMapLocked(context, map)
        }
    }

    fun unmarkConfirmed(context: Context, hash: String?) {
        val clean = hash?.trim()?.takeIf { it.isNotEmpty() } ?: return
        synchronized(lock) {
            val map = readMapLocked(context).toMutableMap()
            if (map.remove(clean) != null) {
                writeMapLocked(context, map)
            }
        }
    }

    private fun readMapLocked(context: Context): Map<String, ConfirmedImageRecord> {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_RECORDS_JSON, null).orEmpty()
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val arr = JSONArray(raw)
            val out = LinkedHashMap<String, ConfirmedImageRecord>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val hash = obj.optString("hash", "").trim()
                if (hash.isEmpty()) continue
                out[hash] = ConfirmedImageRecord(
                    hash = hash,
                    confirmedAtMs = obj.optLong("confirmedAtMs", 0L),
                    labelBn = obj.optString("labelBn", "যুক্ত হয়েছে"),
                    rowCount = obj.optInt("rowCount", 0),
                    sourceType = obj.optString("sourceType", "SCAN")
                )
            }
            out
        }.getOrElse { emptyMap() }
    }

    private fun writeMapLocked(context: Context, map: Map<String, ConfirmedImageRecord>) {
        val trimmed = map.values
            .sortedByDescending { it.confirmedAtMs }
            .take(MAX_RECORDS)
        val arr = JSONArray()
        for (rec in trimmed) {
            arr.put(
                JSONObject().apply {
                    put("hash", rec.hash)
                    put("confirmedAtMs", rec.confirmedAtMs)
                    put("labelBn", rec.labelBn)
                    put("rowCount", rec.rowCount)
                    put("sourceType", rec.sourceType)
                }
            )
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RECORDS_JSON, arr.toString())
            .apply()
    }
}
