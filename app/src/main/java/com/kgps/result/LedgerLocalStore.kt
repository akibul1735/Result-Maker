package com.kgps.result

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * সম্পূর্ণ ব্যক্তিগত (শুধু নিজের ফোনে, অ্যাকাউন্টভিত্তিক আলাদা ফাইল) লোকাল স্টোরেজ।
 * অ্যাটমিক .tmp রাইট, রসিদের ছবি সংরক্ষণ, পূর্ণ ব্যাকআপ/ইমপোর্ট এবং ঐচ্ছিক বায়োমেট্রিক লক প্রেফারেন্স।
 */
object LedgerLocalStore {
    private const val DIR_NAME = "personal_ledger"
    private const val RECEIPTS_DIR_NAME = "receipts"
    private const val PREFS_NAME = "kgps_personal_ledger_prefs"
    private const val KEY_APP_LOCK_PREFIX = "ledger_app_lock_"

    private fun safeOwnerKey(ownerId: String): String =
        ownerId.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "local" }

    private fun dbFile(ctx: Context, ownerId: String): File {
        val dir = File(ctx.applicationContext.filesDir, DIR_NAME).apply {
            if (!exists()) mkdirs()
        }
        return File(dir, "ledger_${safeOwnerKey(ownerId)}_v1.json")
    }

    fun receiptsDir(ctx: Context): File =
        File(File(ctx.applicationContext.filesDir, DIR_NAME), RECEIPTS_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    fun load(ctx: Context, ownerId: String): LedgerDatabase {
        val file = dbFile(ctx, ownerId)
        if (!file.exists()) return LedgerDatabase()
        return runCatching {
            val raw = file.readText(Charsets.UTF_8)
            LedgerDatabase.fromJsonObject(JSONObject(raw))
        }.getOrElse { LedgerDatabase() }
    }

    fun save(ctx: Context, ownerId: String, db: LedgerDatabase): LedgerDatabase {
        val nowMs = System.currentTimeMillis()
        val updated = db.copy(updatedAtMs = nowMs)
        val encoded = updated.toJsonObject().toString()
        val file = dbFile(ctx, ownerId)
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeText(encoded, Charsets.UTF_8)
        if (!tmp.renameTo(file)) {
            file.writeText(encoded, Charsets.UTF_8)
            runCatching { tmp.delete() }
        }
        return updated
    }

    fun isAppLockEnabled(ctx: Context, ownerId: String): Boolean =
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean("$KEY_APP_LOCK_PREFIX${safeOwnerKey(ownerId)}", false)

    fun setAppLockEnabled(ctx: Context, ownerId: String, enabled: Boolean) {
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean("$KEY_APP_LOCK_PREFIX${safeOwnerKey(ownerId)}", enabled)
            .apply()
    }

    /**
     * রসিদ/ভাউচার ছবি সংরক্ষণ (সর্বোচ্চ ১২৮০ পিক্সেল JPEG কমপ্রেশন যাতে জায়গা বাঁচে ও অডিটে স্পষ্ট থাকে)।
     */
    fun saveReceiptImageFromUri(ctx: Context, uri: Uri): String? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val maxSide = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sample = 1
        while (maxSide / sample > 1280) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: return null
        val outFile = File(receiptsDir(ctx), "rcpt_${UUID.randomUUID().toString().take(10)}.jpg")
        FileOutputStream(outFile).use { fos ->
            bmp.compress(Bitmap.CompressFormat.JPEG, 82, fos)
        }
        if (!bmp.isRecycled) bmp.recycle()
        outFile.absolutePath
    }.getOrNull()

    fun createCameraReceiptTempFile(ctx: Context): File {
        val dir = File(ctx.cacheDir, "ledger_camera_tmp").apply { if (!exists()) mkdirs() }
        return File(dir, "cam_rcpt_${System.currentTimeMillis()}.jpg")
    }

    fun deleteReceiptFile(path: String) {
        runCatching { File(path).takeIf { it.exists() }?.delete() }
    }

    fun exportBookBackupJson(book: LedgerBook): String =
        JSONObject().apply {
            put("type", "kgps_personal_ledger_book_v2")
            put("exportedAtMs", System.currentTimeMillis())
            put("book", book.toJsonObject())
        }.toString(2)

    fun importBookBackupJson(raw: String): LedgerBook? = runCatching {
        val obj = JSONObject(raw)
        val bookObj = obj.optJSONObject("book") ?: obj
        if (!bookObj.has("title") && !bookObj.has("fields")) return null
        val parsed = LedgerBook.fromJsonObject(bookObj)
        parsed.copy(
            id = "bk_${System.currentTimeMillis().toString(36)}_${(100..999).random()}",
            updatedAtMs = System.currentTimeMillis()
        )
    }.getOrNull()

    fun exportFullDatabaseBackupJson(db: LedgerDatabase): String =
        JSONObject().apply {
            put("type", "kgps_personal_ledger_full_v2")
            put("exportedAtMs", System.currentTimeMillis())
            put("database", db.toJsonObject())
        }.toString(2)

    fun importFullDatabaseBackupJson(raw: String): List<LedgerBook>? = runCatching {
        val obj = JSONObject(raw)
        val dbObj = obj.optJSONObject("database") ?: obj
        if (dbObj.has("books")) {
            LedgerDatabase.fromJsonObject(dbObj).books
        } else {
            importBookBackupJson(raw)?.let { listOf(it) }
        }
    }.getOrNull()

    fun importFullBackupBundle(raw: String): Pair<List<LedgerBook>, List<LedgerStaffMember>>? = runCatching {
        val obj = JSONObject(raw)
        val dbObj = obj.optJSONObject("database") ?: obj
        if (dbObj.has("books") || dbObj.has("staffMembers")) {
            val parsed = LedgerDatabase.fromJsonObject(dbObj)
            val reIdBooks = parsed.books.mapIndexed { idx, b ->
                b.copy(
                    id = "bk_${System.currentTimeMillis().toString(36)}_${idx}_${(100..999).random()}",
                    updatedAtMs = System.currentTimeMillis()
                )
            }
            reIdBooks to parsed.staffMembers
        } else {
            importBookBackupJson(raw)?.let { listOf(it) to emptyList() }
        }
    }.getOrNull()
}
