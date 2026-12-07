package com.kgps.result.ui.screens

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.core.content.FileProvider
import com.kgps.result.Repo
import com.kgps.result.ai.VisionImageOptimizer
import com.kgps.result.bn
import java.io.File
import java.io.FileOutputStream

enum class ExternalAiTarget(
    val id: String,
    val labelBn: String,
    val packageName: String?
) {
    GEMINI("gemini", "Gemini", ExternalAiBridgeHelper.GEMINI_PACKAGE),
    CHATGPT("chatgpt", "ChatGPT", ExternalAiBridgeHelper.CHATGPT_PACKAGE),
    OTHER("other", "অন্য AI / শেয়ার", null)
}

data class ExternalAiInstalledState(
    val geminiInstalled: Boolean = false,
    val chatGptInstalled: Boolean = false
)

data class ExternalAiLaunchResult(
    val launched: Boolean,
    val attachedPhotoCount: Int,
    val usedFallbackChooser: Boolean,
    val promptCopied: Boolean,
    val messageBn: String
)

data class PreparedSheetImage(
    val fullBitmapForQr: Bitmap,
    val thumbnail: Bitmap,
    val shareUri: Uri,
    val masterCachePath: String = "",
    val originalCachePath: String = ""
)

data class RebuiltShareImage(
    val shareUri: Uri,
    val thumbnail: Bitmap
)

data class EditedShareSheetImage(
    val masterCachePath: String,
    val shareUri: Uri,
    val thumbnail: Bitmap,
    val decodedMasterForQr: Bitmap
)

object ExternalAiBridgeHelper {
    const val GEMINI_PACKAGE = "com.google.android.apps.bard"
    const val CHATGPT_PACKAGE = "com.openai.chatgpt"
    const val MAX_ATTACHED_PHOTOS = 10
    private const val SHARE_FILE_PREFIX = "csv_ai_share_"
    private const val MASTER_FILE_PREFIX = "csv_ai_master_"
    private const val SCAN_FILE_PREFIX = "csv_sheet_scan_"

    fun createScanTempUri(context: Context): Uri {
        cleanupOldCacheFiles(context.cacheDir)
        val imgFile = File(context.cacheDir, "${SCAN_FILE_PREFIX}${System.currentTimeMillis()}_${(100..999).random()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", imgFile)
    }

    fun cleanupOldCacheFiles(
        cacheDir: File,
        nowMs: Long = System.currentTimeMillis(),
        maxAgeMs: Long = 3_600_000L
    ) {
        runCatching {
            cacheDir.listFiles()?.forEach { file ->
                if (file.isFile &&
                    (file.name.startsWith(SHARE_FILE_PREFIX) ||
                        file.name.startsWith(MASTER_FILE_PREFIX) ||
                        file.name.startsWith(SCAN_FILE_PREFIX)) &&
                    (nowMs - file.lastModified() > maxAgeMs)
                ) {
                    file.delete()
                }
            }
        }
    }

    private fun saveBitmapJpegToCache(context: Context, bitmap: Bitmap, prefix: String, quality: Int): File? {
        return runCatching {
            val outFile = File(
                context.cacheDir,
                "${prefix}${System.currentTimeMillis()}_${(1000..9999).random()}.jpg"
            )
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, fos)
            }
            outFile
        }.getOrNull()
    }

    private fun buildThumbBitmap(source: Bitmap, thumbMaxDim: Int): Bitmap {
        val w = source.width.coerceAtLeast(1)
        val h = source.height.coerceAtLeast(1)
        val maxSide = maxOf(w, h)
        return if (maxSide <= thumbMaxDim) {
            source.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            val ratio = thumbMaxDim.toFloat() / maxSide.toFloat()
            val tw = (w * ratio).toInt().coerceAtLeast(1)
            val th = (h * ratio).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(source, tw, th, true)
        }
    }

    private fun exportShareUriAndThumb(
        context: Context,
        master: Bitmap,
        documentClean: Boolean,
        thumbMaxDim: Int
    ): RebuiltShareImage? {
        val processed = if (documentClean) {
            VisionImageOptimizer.buildPreviewOrCleanBitmap(
                src = master,
                documentEnhance = true,
                maxLongestSide = 2200
            )
        } else {
            master
        }
        val outFile = saveBitmapJpegToCache(
            context = context,
            bitmap = processed,
            prefix = SHARE_FILE_PREFIX,
            quality = if (documentClean) 88 else 90
        )
        if (outFile == null) {
            if (processed !== master && !processed.isRecycled) processed.recycle()
            return null
        }
        val uri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        }.getOrNull()
        val thumb = buildThumbBitmap(processed, thumbMaxDim)
        if (processed !== master && !processed.isRecycled) processed.recycle()
        return uri?.let { RebuiltShareImage(shareUri = it, thumbnail = thumb) }
    }

    /**
     * Decodes a camera or gallery image URI into a disk-cached master JPEG plus an optionally
     * adaptive-cleaned shareable JPEG exposed via [FileProvider] and a lightweight thumbnail.
     * Caller should recycle [PreparedSheetImage.fullBitmapForQr] once QR decoding finishes.
     */
    fun prepareShareableSheetImage(
        context: Context,
        sourceUri: Uri,
        maxDim: Int = 2400,
        thumbMaxDim: Int = 360,
        documentClean: Boolean = true
    ): PreparedSheetImage? {
        val decoded = VisionImageOptimizer.decodeUriBitmap(context, sourceUri, maxDim) ?: return null
        val masterFile = saveBitmapJpegToCache(context, decoded, MASTER_FILE_PREFIX, 92)
        val exported = exportShareUriAndThumb(context, decoded, documentClean, thumbMaxDim)
        if (masterFile == null || exported == null) {
            if (!decoded.isRecycled) decoded.recycle()
            return null
        }
        return PreparedSheetImage(
            fullBitmapForQr = decoded,
            thumbnail = exported.thumbnail,
            shareUri = exported.shareUri,
            masterCachePath = masterFile.absolutePath,
            originalCachePath = masterFile.absolutePath
        )
    }

    fun rebuildShareFromMaster(
        context: Context,
        masterCachePath: String,
        documentClean: Boolean,
        thumbMaxDim: Int = 360
    ): RebuiltShareImage? {
        if (masterCachePath.isBlank()) return null
        val file = File(masterCachePath)
        if (!file.exists()) return null
        val master = android.graphics.BitmapFactory.decodeFile(file.absolutePath) ?: return null
        return try {
            exportShareUriAndThumb(context, master, documentClean, thumbMaxDim)
        } finally {
            if (!master.isRecycled) master.recycle()
        }
    }

    fun rotateMasterInCache(
        context: Context,
        masterCachePath: String,
        documentClean: Boolean,
        thumbMaxDim: Int = 360
    ): EditedShareSheetImage? {
        if (masterCachePath.isBlank()) return null
        val file = File(masterCachePath)
        if (!file.exists()) return null
        val master = android.graphics.BitmapFactory.decodeFile(file.absolutePath) ?: return null
        val rotated = VisionImageOptimizer.rotate90Clockwise(master)
        if (rotated !== master && !master.isRecycled) master.recycle()
        val newMaster = saveBitmapJpegToCache(context, rotated, MASTER_FILE_PREFIX, 92)
        val exported = exportShareUriAndThumb(context, rotated, documentClean, thumbMaxDim)
        if (newMaster == null || exported == null) {
            if (!rotated.isRecycled) rotated.recycle()
            return null
        }
        return EditedShareSheetImage(
            masterCachePath = newMaster.absolutePath,
            shareUri = exported.shareUri,
            thumbnail = exported.thumbnail,
            decodedMasterForQr = rotated
        )
    }

    fun cropMasterInCache(
        context: Context,
        masterCachePath: String,
        leftFrac: Float,
        topFrac: Float,
        rightFrac: Float,
        bottomFrac: Float,
        documentClean: Boolean,
        thumbMaxDim: Int = 360
    ): EditedShareSheetImage? {
        if (masterCachePath.isBlank()) return null
        val file = File(masterCachePath)
        if (!file.exists()) return null
        val master = android.graphics.BitmapFactory.decodeFile(file.absolutePath) ?: return null
        val cropped = VisionImageOptimizer.cropNormalized(master, leftFrac, topFrac, rightFrac, bottomFrac)
        if (cropped !== master && !master.isRecycled) master.recycle()
        val newMaster = saveBitmapJpegToCache(context, cropped, MASTER_FILE_PREFIX, 92)
        val exported = exportShareUriAndThumb(context, cropped, documentClean, thumbMaxDim)
        if (newMaster == null || exported == null) {
            if (!cropped.isRecycled) cropped.recycle()
            return null
        }
        return EditedShareSheetImage(
            masterCachePath = newMaster.absolutePath,
            shareUri = exported.shareUri,
            thumbnail = exported.thumbnail,
            decodedMasterForQr = cropped
        )
    }

    fun decodeMasterBitmapForEdit(masterCachePath: String): Bitmap? {
        if (masterCachePath.isBlank()) return null
        val file = File(masterCachePath)
        if (!file.exists()) return null
        return runCatching { android.graphics.BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    fun buildPromptWithPhotoCount(basePrompt: String, attachedPhotoCount: Int): String {
        if (attachedPhotoCount <= 1) return basePrompt
        val multiNote = "মোট ${bn(attachedPhotoCount.toString())}টি পাতার ছবি সংযুক্ত আছে — সব পাতার সব শিক্ষার্থীকে ধারাবাহিকভাবে মিলিয়ে একটিই ```csv ব্লকে আউটপুট দিন।"
        return "$multiNote\n$basePrompt"
    }

    fun detectInstalledTargets(context: Context): ExternalAiInstalledState {
        return ExternalAiInstalledState(
            geminiInstalled = isPackageInstalled(context, GEMINI_PACKAGE),
            chatGptInstalled = isPackageInstalled(context, CHATGPT_PACKAGE)
        )
    }

    fun isPackageInstalled(context: Context, packageName: String): Boolean {
        val pm = context.packageManager
        if (runCatching { pm.getLaunchIntentForPackage(packageName) != null }.getOrDefault(false)) {
            return true
        }
        val probe = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            setPackage(packageName)
        }
        return runCatching { probe.resolveActivity(pm) != null }.getOrDefault(false)
    }

    fun buildAiShareIntent(
        promptText: String,
        imageUris: List<Uri>,
        targetPackage: String?
    ): Intent {
        val action = if (imageUris.size > 1) Intent.ACTION_SEND_MULTIPLE else Intent.ACTION_SEND
        return Intent(action).apply {
            when {
                imageUris.size > 1 -> {
                    type = "image/jpeg"
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(imageUris))
                    putExtra(Intent.EXTRA_TEXT, promptText)
                    putExtra(Intent.EXTRA_SUBJECT, "KGPS Sheet Extract (${imageUris.size} pages)")
                    val cd = ClipData.newRawUri("sheet_images", imageUris.first())
                    imageUris.drop(1).forEach { cd.addItem(ClipData.Item(it)) }
                    clipData = cd
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                imageUris.size == 1 -> {
                    val single = imageUris.first()
                    type = "image/jpeg"
                    putExtra(Intent.EXTRA_STREAM, single)
                    putExtra(Intent.EXTRA_TEXT, promptText)
                    putExtra(Intent.EXTRA_SUBJECT, "KGPS Sheet Extract")
                    clipData = ClipData.newRawUri("sheet_image", single)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                else -> {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, promptText)
                }
            }
            if (!targetPackage.isNullOrBlank()) {
                setPackage(targetPackage)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun launchExternalAi(
        context: Context,
        clipboard: ClipboardManager,
        promptText: String,
        imageUris: List<Uri>,
        target: ExternalAiTarget,
        attachImages: Boolean = true
    ): ExternalAiLaunchResult {
        val effectiveUris = if (attachImages) imageUris else emptyList()
        val effectivePrompt = buildPromptWithPhotoCount(promptText, effectiveUris.size)
        clipboard.setText(AnnotatedString(effectivePrompt))
        val pm = context.packageManager

        val pkg = target.packageName
        if (pkg != null) {
            val targetedSend = buildAiShareIntent(effectivePrompt, effectiveUris, pkg)
            val resolvesSend = runCatching { targetedSend.resolveActivity(pm) != null }.getOrDefault(false)
            if (resolvesSend) {
                val started = runCatching { context.startActivity(targetedSend) }.isSuccess
                if (started) {
                    val msg = when {
                        effectiveUris.size > 1 -> "${target.labelBn}-তে ${bn(effectiveUris.size.toString())}টি ছবি ও প্রম্পট পাঠানো হচ্ছে (ব্যাকআপ কপি আছে)"
                        effectiveUris.size == 1 -> "${target.labelBn}-তে ছবি ও প্রম্পট পাঠানো হচ্ছে (ব্যাকআপ কপি আছে)"
                        else -> "${target.labelBn}-তে প্রম্পট পাঠানো হচ্ছে (ক্লিপবোর্ডেও কপি আছে)"
                    }
                    return ExternalAiLaunchResult(
                        launched = true,
                        attachedPhotoCount = effectiveUris.size,
                        usedFallbackChooser = false,
                        promptCopied = true,
                        messageBn = msg
                    )
                }
            }

            // Installed app exists, but may not resolve ACTION_SEND_MULTIPLE: offer share chooser if multi-image, else open app
            if (effectiveUris.isEmpty()) {
                val launchOnly = runCatching { pm.getLaunchIntentForPackage(pkg) }.getOrNull()
                if (launchOnly != null) {
                    launchOnly.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    if (runCatching { context.startActivity(launchOnly) }.isSuccess) {
                        return ExternalAiLaunchResult(
                            launched = true,
                            attachedPhotoCount = 0,
                            usedFallbackChooser = false,
                            promptCopied = true,
                            messageBn = "${target.labelBn} খোলা হয়েছে — প্রম্পট কপি করা আছে, সেখানে পেস্ট করুন"
                        )
                    }
                }
            }
        }

        // Fallback chooser (allows sending 1 or multiple images + prompt to any compatible AI app)
        val chooserBase = buildAiShareIntent(effectivePrompt, effectiveUris, targetPackage = null)
        val chooserTitle = if (target == ExternalAiTarget.OTHER) {
            "AI অ্যাপ বেছে নিন"
        } else {
            "${target.labelBn}-এ শেয়ার তালিকা থেকে পাঠান"
        }
        val chooser = Intent.createChooser(chooserBase, chooserTitle).apply {
            if (effectiveUris.isNotEmpty()) {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooserStarted = runCatching { context.startActivity(chooser) }.isSuccess
        return if (chooserStarted) {
            ExternalAiLaunchResult(
                launched = true,
                attachedPhotoCount = effectiveUris.size,
                usedFallbackChooser = true,
                promptCopied = true,
                messageBn = if (effectiveUris.size > 1) {
                    "${bn(effectiveUris.size.toString())}টি ছবি শেয়ার করা হচ্ছে — AI অ্যাপ বেছে নিন (প্রম্পট কপি আছে)"
                } else {
                    "শেয়ার তালিকা থেকে AI অ্যাপ বেছে নিন (প্রম্পট কপি আছে)"
                }
            )
        } else {
            ExternalAiLaunchResult(
                launched = false,
                attachedPhotoCount = 0,
                usedFallbackChooser = false,
                promptCopied = true,
                messageBn = "প্রম্পট ক্লিপবোর্ডে কপি হয়েছে — আপনার AI অ্যাপে গিয়ে পেস্ট করুন"
            )
        }
    }

    /**
     * Checks whether clipboard text appears to be extracted CSV/table output from an AI app
     * rather than our own prompt instructions or unrelated casual text.
     */
    fun looksLikeExtractableTableOrCsv(
        clipboardText: String,
        lastCopiedPrompt: String = ""
    ): Boolean {
        val trimmed = clipboardText.trim()
        if (trimmed.isBlank()) return false
        if (lastCopiedPrompt.isNotBlank() && trimmed == lastCopiedPrompt.trim()) return false
        if (trimmed.contains("ছবি/তালিকা থেকে নিচের মতো ডাটা দিন") &&
            trimmed.contains("শুধু ```csv ব্লকে আউটপুট দিন। নমুনা:")
        ) {
            val sampleBlock = trimmed
                .substringAfter("শুধু ```csv ব্লকে আউটপুট দিন। নমুনা:")
                .substringAfter("```csv")
                .substringBefore("```")
                .trim()
            val linesInside = sampleBlock.lines().filter { it.isNotBlank() }
            if (linesInside.size <= 4) return false
        }
        val parsed = Repo.parseSmartCsvSheet(trimmed)
        if (parsed.rows.size < 2) return false
        val firstRowCols = parsed.rows.firstOrNull()?.size ?: 0
        val secondRowCols = parsed.rows.getOrNull(1)?.size ?: 0
        return firstRowCols >= 2 && secondRowCols >= 2
    }
}
