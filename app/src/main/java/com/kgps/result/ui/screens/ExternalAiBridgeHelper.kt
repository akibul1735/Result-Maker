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
    val attachedImage: Boolean,
    val usedFallbackChooser: Boolean,
    val promptCopied: Boolean,
    val messageBn: String
)

object ExternalAiBridgeHelper {
    const val GEMINI_PACKAGE = "com.google.android.apps.bard"
    const val CHATGPT_PACKAGE = "com.openai.chatgpt"
    private const val SHARE_FILE_PREFIX = "csv_ai_share_"
    private const val SCAN_FILE_PREFIX = "csv_sheet_scan_"

    fun createScanTempUri(context: Context): Uri {
        cleanupOldCacheFiles(context.cacheDir)
        val imgFile = File(context.cacheDir, "${SCAN_FILE_PREFIX}${System.currentTimeMillis()}.jpg")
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
                    (file.name.startsWith(SHARE_FILE_PREFIX) || file.name.startsWith(SCAN_FILE_PREFIX)) &&
                    (nowMs - file.lastModified() > maxAgeMs)
                ) {
                    file.delete()
                }
            }
        }
    }

    /**
     * Decodes a camera or gallery image URI into an upright, AI-friendly JPEG stored inside
     * [Context.getCacheDir] and returns a [FileProvider] URI so external AI apps can reliably
     * read it via FLAG_GRANT_READ_URI_PERMISSION even when the origin was Photo Picker.
     */
    fun prepareShareableSheetImage(
        context: Context,
        sourceUri: Uri,
        maxDim: Int = 2400
    ): Pair<Bitmap?, Uri?> {
        val decoded = VisionImageOptimizer.decodeUriBitmap(context, sourceUri, maxDim) ?: return null to null
        val shareUri = runCatching {
            val outFile = File(context.cacheDir, "${SHARE_FILE_PREFIX}${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                decoded.compress(Bitmap.CompressFormat.JPEG, 90, fos)
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        }.getOrNull()
        return decoded to shareUri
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
        imageUri: Uri?,
        targetPackage: String?
    ): Intent {
        return Intent(Intent.ACTION_SEND).apply {
            if (imageUri != null) {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, imageUri)
                putExtra(Intent.EXTRA_TEXT, promptText)
                putExtra(Intent.EXTRA_SUBJECT, "KGPS Sheet Extract")
                clipData = ClipData.newRawUri("sheet_image", imageUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } else {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, promptText)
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
        imageUri: Uri?,
        target: ExternalAiTarget,
        attachImage: Boolean = true
    ): ExternalAiLaunchResult {
        clipboard.setText(AnnotatedString(promptText))
        val effectiveImageUri = if (attachImage) imageUri else null
        val pm = context.packageManager

        // 1. Direct targeted share (Gemini / ChatGPT)
        val pkg = target.packageName
        if (pkg != null) {
            val targetedSend = buildAiShareIntent(promptText, effectiveImageUri, pkg)
            val resolvesSend = runCatching { targetedSend.resolveActivity(pm) != null }.getOrDefault(false)
            if (resolvesSend) {
                val started = runCatching { context.startActivity(targetedSend) }.isSuccess
                if (started) {
                    val msg = if (effectiveImageUri != null) {
                        "${target.labelBn}-তে ছবি ও প্রম্পট পাঠানো হচ্ছে (ব্যাকআপ কপিও করা হয়েছে)"
                    } else {
                        "${target.labelBn}-তে প্রম্পট পাঠানো হচ্ছে (ক্লিপবোর্ডেও কপি আছে)"
                    }
                    return ExternalAiLaunchResult(
                        launched = true,
                        attachedImage = effectiveImageUri != null,
                        usedFallbackChooser = false,
                        promptCopied = true,
                        messageBn = msg
                    )
                }
            }

            // 2. Installed app didn't accept ACTION_SEND with current MIME: open app directly (prompt is already in clipboard)
            val launchOnly = runCatching { pm.getLaunchIntentForPackage(pkg) }.getOrNull()
            if (launchOnly != null) {
                launchOnly.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                val opened = runCatching { context.startActivity(launchOnly) }.isSuccess
                if (opened) {
                    return ExternalAiLaunchResult(
                        launched = true,
                        attachedImage = false,
                        usedFallbackChooser = false,
                        promptCopied = true,
                        messageBn = "${target.labelBn} খোলা হয়েছে — প্রম্পট কপি করা আছে, সেখানে পেস্ট করুন"
                    )
                }
            }
        }

        // 3. Fallback chooser (for OTHER target, or when Gemini/ChatGPT wasn't resolved directly)
        val chooserBase = buildAiShareIntent(promptText, effectiveImageUri, targetPackage = null)
        val chooserTitle = if (target == ExternalAiTarget.OTHER) {
            "AI অ্যাপ বেছে নিন"
        } else {
            "${target.labelBn} পাওয়া যায়নি — অন্য অ্যাপে শেয়ার করুন"
        }
        val chooser = Intent.createChooser(chooserBase, chooserTitle).apply {
            if (effectiveImageUri != null) {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooserStarted = runCatching { context.startActivity(chooser) }.isSuccess
        return if (chooserStarted) {
            ExternalAiLaunchResult(
                launched = true,
                attachedImage = effectiveImageUri != null,
                usedFallbackChooser = true,
                promptCopied = true,
                messageBn = if (target == ExternalAiTarget.OTHER) {
                    "শেয়ার তালিকা থেকে AI অ্যাপ বেছে নিন (প্রম্পট কপিও আছে)"
                } else {
                    "${target.labelBn} ইনস্টল না থাকায় শেয়ার তালিকা খোলা হয়েছে (প্রম্পট কপি আছে)"
                }
            )
        } else {
            ExternalAiLaunchResult(
                launched = false,
                attachedImage = false,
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
        // Ignore our own prompt if user copied it directly
        if (trimmed.startsWith("ছবি/তালিকা থেকে নিচের মতো ডাটা দিন") &&
            trimmed.contains("শুধু ```csv ব্লকে আউটপুট দিন। নমুনা:")
        ) {
            // Only accept if someone appended extra lines beyond a single sample line, otherwise it's just the prompt
            val afterMarker = trimmed.substringAfter("```csv").trim()
            val linesInside = afterMarker.substringBefore("```").lines().filter { it.isNotBlank() }
            if (linesInside.size <= 3) return false
        }
        val parsed = Repo.parseSmartCsvSheet(trimmed)
        if (parsed.rows.size < 2) return false
        val firstRowCols = parsed.rows.firstOrNull()?.size ?: 0
        val secondRowCols = parsed.rows.getOrNull(1)?.size ?: 0
        return firstRowCols >= 2 && secondRowCols >= 2
    }
}
