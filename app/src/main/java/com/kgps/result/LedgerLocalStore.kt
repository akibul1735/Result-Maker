package com.kgps.result

import android.content.Context
import org.json.JSONObject
import java.io.File

/**
 * সম্পূর্ণ ব্যক্তিগত (শুধু নিজের ফোনে, অ্যাকাউন্টভিত্তিক আলাদা ফাইল) লোকাল স্টোরেজ।
 * অ্যাটমিক .tmp রাইট ব্যবহার করে যাতে ফাইল করাপ্ট না হয়।
 */
object LedgerLocalStore {
    private const val DIR_NAME = "personal_ledger"

    private fun safeOwnerKey(ownerId: String): String =
        ownerId.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "local" }

    private fun dbFile(ctx: Context, ownerId: String): File {
        val dir = File(ctx.applicationContext.filesDir, DIR_NAME).apply {
            if (!exists()) mkdirs()
        }
        return File(dir, "ledger_${safeOwnerKey(ownerId)}_v1.json")
    }

    fun load(ctx: Context, ownerId: String): LedgerDatabase {
        val file = dbFile(ctx, ownerId)
        if (!file.exists()) return LedgerDatabase()
        return runCatching {
            val raw = file.readText(Charsets.UTF_8)
            LedgerDatabase.fromJsonObject(JSONObject(raw))
        }.getOrElse {
            LedgerDatabase()
        }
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

    fun exportBookBackupJson(book: LedgerBook): String =
        JSONObject().apply {
            put("type", "kgps_personal_ledger_book_v1")
            put("exportedAtMs", System.currentTimeMillis())
            put("book", book.toJsonObject())
        }.toString(2)

    fun importBookBackupJson(raw: String): LedgerBook? = runCatching {
        val obj = JSONObject(raw)
        val bookObj = obj.optJSONObject("book") ?: obj
        if (!bookObj.has("title") && !bookObj.has("fields")) return null
        val parsed = LedgerBook.fromJsonObject(bookObj)
        // ইমপোর্ট করলে নতুন ইউনিক ID দেওয়া হয় যাতে আগের বইয়ের ওপর ওভাররাইট না হয়
        parsed.copy(
            id = "bk_${System.currentTimeMillis().toString(36)}_${(100..999).random()}",
            updatedAtMs = System.currentTimeMillis()
        )
    }.getOrNull()
}
