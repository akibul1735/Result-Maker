package com.kgps.result

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

data class SignatureHubPrefs(
    val headTeacherName: String = "",
    val headTeacherTitle: String = "প্রধান শিক্ষক",
    val classTeacherTitle: String = "শ্রেণি শিক্ষক",
    val updatedAtMs: Long = 0L
)

/**
 * কেন্দ্রীয় স্বাক্ষর ও কাস্টম জলছাপ স্টোর:
 * - প্রধান শিক্ষকের স্বাক্ষরের ছবি `AdmitCardLocalStore` (admit_head_signature.png)-এর সাথেই একীভূত,
 *   যাতে প্রবেশপত্র, প্রশংসাপত্র, একক প্রান্তিক এবং বুকলেট রিপোর্ট কার্ডে একই স্বাক্ষর কাজ করে।
 * - প্রতিটি শ্রেণির (১..২০) শ্রেণি শিক্ষকের স্বাক্ষর আলাদা PNG হিসেবে সংরক্ষিত হয়।
 * - একক প্রান্তিক রিপোর্ট কার্ডের কাস্টম জলছাপ লোগোও এখানে সংরক্ষিত ও ব্যাকআপযোগ্য।
 */
object SignatureHubStore {
    private const val PREFS_NAME = "kgps_signature_hub_prefs"
    private const val KEY_HEAD_TEACHER_NAME = "head_teacher_name"
    private const val KEY_HEAD_TEACHER_TITLE = "head_teacher_title"
    private const val KEY_CLASS_TEACHER_TITLE = "class_teacher_title"
    private const val KEY_UPDATED_AT_MS = "hub_updated_at_ms"

    private const val CLASS_SIG_PREFIX = "class_teacher_sig_"
    private const val CLASS_SIG_SUFFIX = ".png"
    private const val SINGLE_TERM_WATERMARK_FILE = "single_term_custom_watermark.png"
    private const val MAX_ASSET_BYTES = 768_000L

    fun loadHubPrefs(ctx: Context): SignatureHubPrefs {
        val prefs = ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return SignatureHubPrefs(
            headTeacherName = prefs.getString(KEY_HEAD_TEACHER_NAME, "").orEmpty(),
            headTeacherTitle = prefs.getString(KEY_HEAD_TEACHER_TITLE, "প্রধান শিক্ষক")
                ?.takeIf { it.isNotBlank() } ?: "প্রধান শিক্ষক",
            classTeacherTitle = prefs.getString(KEY_CLASS_TEACHER_TITLE, "শ্রেণি শিক্ষক")
                ?.takeIf { it.isNotBlank() } ?: "শ্রেণি শিক্ষক",
            updatedAtMs = prefs.getLong(KEY_UPDATED_AT_MS, 0L)
        )
    }

    fun saveHubPrefs(
        ctx: Context,
        prefs: SignatureHubPrefs,
        updatedAtMs: Long = System.currentTimeMillis()
    ) {
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_HEAD_TEACHER_NAME, prefs.headTeacherName.trim())
            .putString(
                KEY_HEAD_TEACHER_TITLE,
                prefs.headTeacherTitle.trim().ifBlank { "প্রধান শিক্ষক" }
            )
            .putString(
                KEY_CLASS_TEACHER_TITLE,
                prefs.classTeacherTitle.trim().ifBlank { "শ্রেণি শিক্ষক" }
            )
            .putLong(KEY_UPDATED_AT_MS, updatedAtMs)
            .apply()
        LocalDataChangeBus.emitAreaChanged(LocalDataArea.SIGNATURES)
    }

    fun updateMeta(
        ctx: Context,
        headTeacherName: String,
        headTeacherTitle: String,
        classTeacherTitle: String
    ): SignatureHubPrefs {
        val next = SignatureHubPrefs(
            headTeacherName = headTeacherName.trim(),
            headTeacherTitle = headTeacherTitle.trim().ifBlank { "প্রধান শিক্ষক" },
            classTeacherTitle = classTeacherTitle.trim().ifBlank { "শ্রেণি শিক্ষক" },
            updatedAtMs = System.currentTimeMillis()
        )
        saveHubPrefs(ctx, next, next.updatedAtMs)
        return loadHubPrefs(ctx)
    }

    // ---------- Headmaster Signature (shared with AdmitCardLocalStore) ----------

    fun hasHeadmasterSignature(ctx: Context): Boolean =
        AdmitCardLocalStore.hasSignatureFile(ctx)

    fun loadHeadmasterSignatureBitmap(ctx: Context): Bitmap? =
        AdmitCardLocalStore.loadSignatureBitmap(ctx)

    fun saveHeadmasterSignatureFromUri(ctx: Context, uri: Uri): Bitmap? {
        val bmp = AdmitCardLocalStore.saveSignatureFromUri(ctx, uri)
        if (bmp != null) touchUpdatedAt(ctx)
        return bmp
    }

    fun saveHeadmasterSignatureBitmap(ctx: Context, rawBmp: Bitmap): Bitmap? {
        val bmp = AdmitCardLocalStore.saveSignatureBitmap(ctx, rawBmp)
        if (bmp != null) touchUpdatedAt(ctx)
        return bmp
    }

    fun clearHeadmasterSignature(ctx: Context) {
        AdmitCardLocalStore.clearSignature(ctx)
        touchUpdatedAt(ctx)
    }

    // ---------- Class Teacher Signatures (per class ID 1..20) ----------

    fun classTeacherSignatureFile(ctx: Context, cls: Int): File =
        File(ctx.filesDir, "$CLASS_SIG_PREFIX${cls.coerceIn(0, 20)}$CLASS_SIG_SUFFIX")

    fun hasClassTeacherSignature(ctx: Context, cls: Int): Boolean {
        val f = classTeacherSignatureFile(ctx, cls)
        return f.exists() && f.length() in 1L..MAX_ASSET_BYTES
    }

    fun loadClassTeacherSignatureBitmap(ctx: Context, cls: Int): Bitmap? {
        val f = classTeacherSignatureFile(ctx, cls)
        if (!f.exists() || f.length() <= 0L) return null
        return try {
            BitmapFactory.decodeFile(f.absolutePath)
        } catch (_: Exception) {
            null
        }
    }

    fun saveClassTeacherSignatureFromUri(ctx: Context, cls: Int, uri: Uri): Bitmap? {
        return try {
            val cleaned = AdmitCardLocalStore.decodeAndCleanSignatureFromUri(ctx, uri) ?: return null
            persistClassTeacherSignatureBitmap(ctx, cls, cleaned)
        } catch (_: Exception) {
            null
        }
    }

    fun saveClassTeacherSignatureBitmap(ctx: Context, cls: Int, rawBmp: Bitmap): Bitmap? {
        return try {
            val cleaned = AdmitCardLocalStore.cleanSignatureBitmap(rawBmp) ?: return null
            persistClassTeacherSignatureBitmap(ctx, cls, cleaned)
        } catch (_: Exception) {
            null
        }
    }

    private fun persistClassTeacherSignatureBitmap(ctx: Context, cls: Int, cleaned: Bitmap): Bitmap {
        FileOutputStream(classTeacherSignatureFile(ctx, cls)).use { out ->
            cleaned.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        touchUpdatedAt(ctx)
        LocalDataChangeBus.emitAreaChanged(LocalDataArea.SIGNATURES)
        return cleaned
    }

    fun clearClassTeacherSignature(ctx: Context, cls: Int) {
        val deleted = runCatching {
            val f = classTeacherSignatureFile(ctx, cls)
            if (f.exists()) f.delete() else false
        }.getOrDefault(false)
        if (deleted) {
            touchUpdatedAt(ctx)
            LocalDataChangeBus.emitAreaChanged(LocalDataArea.SIGNATURES)
        }
    }

    fun configuredClassSignatureIds(ctx: Context): Set<Int> {
        val dir = ctx.filesDir ?: return emptySet()
        val files = dir.listFiles() ?: return emptySet()
        return files.mapNotNull { file ->
            val name = file.name
            if (name.startsWith(CLASS_SIG_PREFIX) &&
                name.endsWith(CLASS_SIG_SUFFIX) &&
                file.length() in 1L..MAX_ASSET_BYTES
            ) {
                name.removePrefix(CLASS_SIG_PREFIX).removeSuffix(CLASS_SIG_SUFFIX).toIntOrNull()
            } else {
                null
            }
        }.toSet()
    }

    // ---------- Single-Term Custom Watermark Image ----------

    fun singleTermWatermarkFile(ctx: Context): File =
        File(ctx.filesDir, SINGLE_TERM_WATERMARK_FILE)

    fun hasSingleTermWatermark(ctx: Context): Boolean {
        val f = singleTermWatermarkFile(ctx)
        return f.exists() && f.length() in 1L..MAX_ASSET_BYTES
    }

    fun loadSingleTermWatermarkBitmap(ctx: Context): Bitmap? {
        val f = singleTermWatermarkFile(ctx)
        if (!f.exists() || f.length() <= 0L) return null
        return try {
            BitmapFactory.decodeFile(f.absolutePath)
        } catch (_: Exception) {
            null
        }
    }

    fun saveSingleTermWatermarkFromUri(ctx: Context, uri: Uri): Bitmap? {
        return try {
            val cleaned = AdmitCardLocalStore.decodeAndCleanSignatureFromUri(
                ctx = ctx,
                uri = uri,
                maxW = 640,
                maxH = 640
            ) ?: return null
            persistSingleTermWatermarkBitmap(ctx, cleaned)
        } catch (_: Exception) {
            null
        }
    }

    fun saveSingleTermWatermarkBitmap(ctx: Context, rawBmp: Bitmap): Bitmap? {
        return try {
            val cleaned = AdmitCardLocalStore.cleanSignatureBitmap(
                rawBmp = rawBmp,
                maxW = 640,
                maxH = 640
            ) ?: return null
            persistSingleTermWatermarkBitmap(ctx, cleaned)
        } catch (_: Exception) {
            null
        }
    }

    private fun persistSingleTermWatermarkBitmap(ctx: Context, cleaned: Bitmap): Bitmap {
        FileOutputStream(singleTermWatermarkFile(ctx)).use { out ->
            cleaned.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        touchUpdatedAt(ctx)
        LocalDataChangeBus.emitAreaChanged(LocalDataArea.SIGNATURES)
        return cleaned
    }

    fun clearSingleTermWatermark(ctx: Context) {
        val deleted = runCatching {
            val f = singleTermWatermarkFile(ctx)
            if (f.exists()) f.delete() else false
        }.getOrDefault(false)
        if (deleted) {
            touchUpdatedAt(ctx)
            LocalDataChangeBus.emitAreaChanged(LocalDataArea.SIGNATURES)
        }
    }

    private fun touchUpdatedAt(ctx: Context, atMs: Long = System.currentTimeMillis()) {
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_UPDATED_AT_MS, atMs)
            .apply()
    }

    // ---------- Backup & Modular Sync Serialization ----------

    fun exportHubJson(ctx: Context, includeBinaryAssets: Boolean = true): JSONObject {
        val hubPrefs = loadHubPrefs(ctx)
        return JSONObject().apply {
            put("headTeacherName", hubPrefs.headTeacherName)
            put("headTeacherTitle", hubPrefs.headTeacherTitle)
            put("classTeacherTitle", hubPrefs.classTeacherTitle)
            put("updatedAtMs", hubPrefs.updatedAtMs)
            if (includeBinaryAssets) {
                val hmFile = AdmitCardLocalStore.signatureFile(ctx)
                if (hmFile.exists() && hmFile.length() in 1L..MAX_ASSET_BYTES) {
                    runCatching {
                        put("headmasterSignaturePngBase64", FirestoreNativeCodec.encodeBase64(hmFile.readBytes()))
                    }
                }
                val classSigs = JSONObject()
                configuredClassSignatureIds(ctx).sorted().forEach { cls ->
                    val f = classTeacherSignatureFile(ctx, cls)
                    if (f.exists() && f.length() in 1L..MAX_ASSET_BYTES) {
                        runCatching {
                            classSigs.put(cls.toString(), FirestoreNativeCodec.encodeBase64(f.readBytes()))
                        }
                    }
                }
                if (classSigs.length() > 0) {
                    put("classTeacherSignatures", classSigs)
                }
                val wmFile = singleTermWatermarkFile(ctx)
                if (wmFile.exists() && wmFile.length() in 1L..MAX_ASSET_BYTES) {
                    runCatching {
                        put("singleTermWatermarkPngBase64", FirestoreNativeCodec.encodeBase64(wmFile.readBytes()))
                    }
                }
            }
        }
    }

    fun importHubJson(
        ctx: Context,
        obj: JSONObject?,
        onlyIfNewer: Boolean = false
    ) {
        if (obj == null) return
        val prefs = ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val localUpdated = prefs.getLong(KEY_UPDATED_AT_MS, 0L)
        val remoteUpdated = obj.optLong("updatedAtMs", 0L)
        if (onlyIfNewer && localUpdated > 0L && remoteUpdated in 1L until localUpdated) return

        LocalDataChangeBus.runWithoutEmitting {
            val nextPrefs = SignatureHubPrefs(
                headTeacherName = obj.optString("headTeacherName", ""),
                headTeacherTitle = obj.optString("headTeacherTitle", "প্রধান শিক্ষক").ifBlank { "প্রধান শিক্ষক" },
                classTeacherTitle = obj.optString("classTeacherTitle", "শ্রেণি শিক্ষক").ifBlank { "শ্রেণি শিক্ষক" },
                updatedAtMs = if (remoteUpdated > 0L) remoteUpdated else System.currentTimeMillis()
            )
            saveHubPrefs(ctx, nextPrefs, nextPrefs.updatedAtMs)

            obj.optString("headmasterSignaturePngBase64").takeIf { it.isNotBlank() }?.let { b64 ->
                val decoded = FirestoreNativeCodec.decodeBase64(b64)
                if (decoded != null && decoded.isNotEmpty() && decoded.size <= MAX_ASSET_BYTES) {
                    runCatching { AdmitCardLocalStore.signatureFile(ctx).writeBytes(decoded) }
                }
            }

            obj.optJSONObject("classTeacherSignatures")?.let { classObj ->
                val keys = classObj.keys()
                while (keys.hasNext()) {
                    val clsKey = keys.next()
                    val clsId = clsKey.toIntOrNull()?.takeIf { it in 0..20 } ?: continue
                    val b64 = classObj.optString(clsKey)
                    if (b64.isBlank()) continue
                    val decoded = FirestoreNativeCodec.decodeBase64(b64) ?: continue
                    if (decoded.isNotEmpty() && decoded.size <= MAX_ASSET_BYTES) {
                        runCatching { classTeacherSignatureFile(ctx, clsId).writeBytes(decoded) }
                    }
                }
            }

            obj.optString("singleTermWatermarkPngBase64").takeIf { it.isNotBlank() }?.let { b64 ->
                val decoded = FirestoreNativeCodec.decodeBase64(b64)
                if (decoded != null && decoded.isNotEmpty() && decoded.size <= MAX_ASSET_BYTES) {
                    runCatching { singleTermWatermarkFile(ctx).writeBytes(decoded) }
                }
            }
        }
    }

    /**
     * Modular Drive sync chunk payload (excluding headmaster PNG which stays in `asset_signature.json`).
     */
    fun exportModularAssetsJson(ctx: Context): JSONObject? {
        val hubPrefs = loadHubPrefs(ctx)
        val classIds = configuredClassSignatureIds(ctx).sorted()
        val hasWm = hasSingleTermWatermark(ctx)
        val hasMeta = hubPrefs.headTeacherName.isNotBlank() ||
            hubPrefs.headTeacherTitle != "প্রধান শিক্ষক" ||
            hubPrefs.classTeacherTitle != "শ্রেণি শিক্ষক"
        if (!hasMeta && classIds.isEmpty() && !hasWm) return null

        return JSONObject().apply {
            put("headTeacherName", hubPrefs.headTeacherName)
            put("headTeacherTitle", hubPrefs.headTeacherTitle)
            put("classTeacherTitle", hubPrefs.classTeacherTitle)
            put("updatedAtMs", hubPrefs.updatedAtMs)
            val classSigs = JSONObject()
            classIds.forEach { cls ->
                val f = classTeacherSignatureFile(ctx, cls)
                if (f.exists() && f.length() in 1L..MAX_ASSET_BYTES) {
                    runCatching {
                        classSigs.put(cls.toString(), FirestoreNativeCodec.encodeBase64(f.readBytes()))
                    }
                }
            }
            if (classSigs.length() > 0) {
                put("classTeacherSignatures", classSigs)
            }
            if (hasWm) {
                val wmFile = singleTermWatermarkFile(ctx)
                runCatching {
                    put("singleTermWatermarkPngBase64", FirestoreNativeCodec.encodeBase64(wmFile.readBytes()))
                }
            }
        }
    }
}
