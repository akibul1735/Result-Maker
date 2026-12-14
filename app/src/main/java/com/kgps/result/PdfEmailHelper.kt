package com.kgps.result

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

object PdfEmailHelper {
    private const val EMAIL_PDF_CACHE_SUBDIR = "email_pdfs"
    private const val MAX_CACHE_AGE_MS = 2L * 60L * 60L * 1000L

    fun sanitizePdfFileName(rawName: String, fallbackStem: String = "document"): String {
        val trimmed = rawName.trim()
        val withoutExt = if (trimmed.endsWith(".pdf", ignoreCase = true)) {
            trimmed.dropLast(4)
        } else {
            trimmed
        }
        val cleanedStem = withoutExt
            .replace(Regex("[/\\\\:*?\"<>|\\r\\n\\t]+"), "_")
            .replace(Regex("\\s+"), "-")
            .trim('_', '-', '.')
        val safeStem = cleanedStem.ifBlank { fallbackStem }
        return "$safeStem.pdf"
    }

    fun buildPdfEmailSubject(titleBn: String, schoolName: String = ""): String {
        val cleanTitle = titleBn.trim().ifBlank { "PDF নথি" }
        val cleanSchool = schoolName.trim()
        return if (cleanSchool.isNotBlank()) "$cleanTitle — $cleanSchool" else cleanTitle
    }

    fun buildPdfEmailBody(
        titleBn: String,
        detailLines: List<String> = emptyList(),
        schoolName: String = ""
    ): String = buildString {
        appendLine("সংযুক্ত PDF: ${titleBn.trim().ifBlank { "নথি" }}")
        detailLines.map { it.trim() }.filter { it.isNotEmpty() }.forEach { line ->
            appendLine(line)
        }
        val cleanSchool = schoolName.trim()
        if (cleanSchool.isNotBlank()) {
            appendLine()
            append(cleanSchool)
        }
    }.trimEnd()

    fun cleanExpiredCachedEmailPdfs(
        dir: File,
        nowMs: Long = System.currentTimeMillis(),
        maxAgeMs: Long = MAX_CACHE_AGE_MS,
        excludeFileName: String? = null
    ) {
        if (!dir.exists() || !dir.isDirectory) return
        val files = dir.listFiles() ?: return
        for (file in files) {
            if (!file.isFile) continue
            if (excludeFileName != null && file.name == excludeFileName) continue
            if (nowMs - file.lastModified() > maxAgeMs) {
                runCatching { file.delete() }
            }
        }
    }

    fun buildEmailPdfChooserIntent(
        context: Context,
        pdfUri: Uri,
        fileName: String,
        subject: String,
        body: String,
        recipientEmail: String = ""
    ): Intent {
        val cleanRecipient = recipientEmail.trim()
        val baseSendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, pdfUri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            if (cleanRecipient.isNotBlank()) {
                putExtra(Intent.EXTRA_EMAIL, arrayOf(cleanRecipient))
            }
            clipData = ClipData.newRawUri(fileName, pdfUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val emailSelector = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
        val emailOnlyIntent = Intent(baseSendIntent).apply {
            selector = emailSelector
        }

        val pm = context.packageManager
        val emailHandlers = runCatching {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(emailOnlyIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }.getOrDefault(emptyList())

        val targetIntent = if (emailHandlers.isNotEmpty()) emailOnlyIntent else baseSendIntent
        return Intent.createChooser(targetIntent, "PDF শেয়ার / ইমেইল করুন").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    suspend fun exportAndEmailPdf(
        context: Context,
        fileName: String,
        subject: String,
        body: String,
        recipientEmail: String = "",
        onFeedback: (String) -> Unit = {},
        writePdf: (OutputStream) -> Unit
    ): Boolean {
        val safeFileName = sanitizePdfFileName(fileName)
        val writeResult = runCatching {
            withContext(Dispatchers.IO) {
                val outDir = File(context.cacheDir, EMAIL_PDF_CACHE_SUBDIR)
                if (!outDir.exists()) outDir.mkdirs()
                cleanExpiredCachedEmailPdfs(outDir, excludeFileName = safeFileName)
                val outFile = File(outDir, safeFileName)
                if (outFile.exists()) {
                    outFile.delete()
                }
                FileOutputStream(outFile).buffered().use { out ->
                    writePdf(out)
                    out.flush()
                }
                check(outFile.exists() && outFile.length() > 0L) {
                    "PDF ফাইল খালি হয়েছে"
                }
                outFile
            }
        }

        val pdfFile = writeResult.getOrElse { err ->
            onFeedback("ইমেইলের জন্য PDF তৈরি করা যায়নি: ${err.message ?: "ত্রুটি"}")
            return false
        }

        val uriResult = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
        }
        val pdfUri = uriResult.getOrElse { err ->
            onFeedback("PDF শেয়ার লিংক তৈরি করা যায়নি: ${err.message ?: "ত্রুটি"}")
            return false
        }

        val chooserIntent = buildEmailPdfChooserIntent(
            context = context,
            pdfUri = pdfUri,
            fileName = safeFileName,
            subject = subject,
            body = body,
            recipientEmail = recipientEmail
        )
        return runCatching {
            context.startActivity(chooserIntent)
            true
        }.getOrElse {
            val genericFallback = Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, pdfUri)
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                    putExtra(Intent.EXTRA_TEXT, body)
                    if (recipientEmail.trim().isNotBlank()) {
                        putExtra(Intent.EXTRA_EMAIL, arrayOf(recipientEmail.trim()))
                    }
                    clipData = ClipData.newRawUri(safeFileName, pdfUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                },
                "PDF শেয়ার / ইমেইল করুন"
            ).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            runCatching {
                context.startActivity(genericFallback)
                true
            }.getOrElse {
                onFeedback("ইমেইল অ্যাপ পাওয়া যায়নি")
                false
            }
        }
    }
}
