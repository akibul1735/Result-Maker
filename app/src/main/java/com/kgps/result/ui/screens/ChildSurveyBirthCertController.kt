package com.kgps.result.ui.screens

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.ai.BirthCertBarcodeHints
import com.kgps.result.ai.BirthCertFormat
import com.kgps.result.ai.BirthCertOfflineTextParser
import com.kgps.result.ai.BirthCertPostProcessor
import com.kgps.result.ai.BirthCertPreprocessor
import com.kgps.result.ai.ConfirmedImageStore
import com.kgps.result.ai.DirectGeminiAiRepository
import com.kgps.result.ai.ExtractedBirthCertificate
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.kgps.result.ai.GeminiApiConfig
import com.kgps.result.ai.MlKitDocumentScannerHelper
import com.kgps.result.ai.NormalizedCropQuad
import com.kgps.result.ai.PreparedImageStats
import com.kgps.result.ai.VisionFilterMode
import com.kgps.result.ai.VisionImageOptimizer
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.fromBn
import com.kgps.result.ui.components.BatchDocumentCameraDialog
import com.kgps.result.ui.components.CameraCaptureMode
import com.kgps.result.ui.components.ImageCropDialog
import com.kgps.result.ui.components.rememberGalleryPickerLauncher
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

data class PendingSurveyBirthCertScan(
    val uri: Uri,
    val fromDocumentScanner: Boolean,
    val scanToken: Long = System.currentTimeMillis()
)

internal data class SurveyBirthCertScanUiState(
    val loadingImage: Boolean = false,
    val scanning: Boolean = false,
    val progressStepBn: String? = null,
    val previewBitmap: Bitmap? = null,
    val cropSourceBitmap: Bitmap? = null,
    val hasOriginalBackup: Boolean = false,
    val autoCleaned: Boolean = false,
    val didAutoTransform: Boolean = false,
    val usedOriginalFallback: Boolean = false,
    val fromDocumentScanner: Boolean = false,
    val isDarkThemeDetected: Boolean = false,
    val filterMode: VisionFilterMode = VisionFilterMode.DOCUMENT_CLEAN,
    val preparedStats: PreparedImageStats? = null,
    val imageHash: String? = null,
    val isConfirmedAdded: Boolean = false,
    val confirmedNote: String? = null,
    val barcodeHints: BirthCertBarcodeHints = BirthCertBarcodeHints(),
    val extracted: ExtractedBirthCertificate? = null,
    val duplicateMatch: Student? = null,
    val error: String? = null,
    val isGeminiConfigured: Boolean = true,
    val resultNonce: Long = 0L
)

internal object SurveyBirthCertScanEvaluator {

    internal const val NOTE_ORIGINAL_FALLBACK =
        "স্বয়ংক্রিয় ক্রপ-এ কিছু তথ্য অসম্পূর্ণ থাকায় মূল ছবি দিয়ে পুনরায় স্ক্যান করা হয়েছে।"
    internal const val NOTE_NO_API_BARCODE_ONLY =
        "বারকোড/QR থেকে ১৭ সংখ্যার নিবন্ধন নম্বর পাওয়া গেছে (অফলাইন)। বাকি তথ্যের জন্য Gemini API Key দিন বা 'পেস্ট' ব্যবহার করুন।"
    internal const val NOTE_NO_API_IMAGE_READY =
        "Gemini API Key সেট করা নেই — ছবি প্রস্তুত আছে; AI স্ক্যানের জন্য সেটিংসে API Key দিন বা 'পেস্ট' ব্যবহার করুন।"

    internal fun shouldRetryWithOriginalAfterAutoCrop(
        didAutoTransform: Boolean,
        firstResult: ExtractedBirthCertificate?,
        firstError: Throwable?
    ): Boolean {
        if (!didAutoTransform) return false
        if (firstError != null || firstResult == null) return true
        if (!firstResult.hasAnyCoreData) return true
        val missingName = firstResult.nameBn.isBlank() && firstResult.nameEn.isBlank()
        val missingBrn = fromBn(firstResult.birthRegNo).filter { it.isDigit() }.length != 17
        val missingDob = firstResult.dob.isBlank()
        return missingName || missingBrn || missingDob
    }

    internal fun scoreExtractionCompleteness(cert: ExtractedBirthCertificate?): Int {
        if (cert == null || !cert.hasAnyCoreData) return 0
        var score = 0
        val brnDigits = fromBn(cert.birthRegNo).filter { it.isDigit() }
        if (brnDigits.length == 17) score += 35 else if (brnDigits.isNotEmpty()) score += 10
        if (cert.nameBn.isNotBlank()) score += 25
        if (cert.nameEn.isNotBlank()) score += 10
        if (cert.dob.isNotBlank()) score += 15
        if (cert.fatherBn.isNotBlank() || cert.fatherEn.isNotBlank()) score += 10
        if (cert.motherBn.isNotBlank() || cert.motherEn.isNotBlank()) score += 10
        if (cert.sex.isNotBlank()) score += 5
        if (cert.village.isNotBlank() || cert.permanentAddressRaw.isNotBlank()) score += 5
        if (cert.isBarcodeVerified) score += 10
        if (cert.hasBarcodeMismatch) score -= 5
        return score
    }

    internal fun pickBetterExtractionResult(
        first: ExtractedBirthCertificate?,
        retry: ExtractedBirthCertificate?
    ): Pair<ExtractedBirthCertificate?, Boolean> {
        val firstScore = scoreExtractionCompleteness(first)
        val retryScore = scoreExtractionCompleteness(retry)
        if (retry != null && retryScore > firstScore) {
            val existingNotes = retry.confidenceNotes
            val nextNotes = if (NOTE_ORIGINAL_FALLBACK in existingNotes) {
                existingNotes
            } else {
                existingNotes + NOTE_ORIGINAL_FALLBACK
            }
            return retry.copy(confidenceNotes = nextNotes.distinct()) to true
        }
        return first to false
    }

    internal fun mergePreScanBarcodeHints(
        extracted: ExtractedBirthCertificate,
        preHints: BirthCertBarcodeHints,
        darkThemeDetected: Boolean = false
    ): ExtractedBirthCertificate {
        val mergedBrnHint = extracted.verifiedByBarcodeBrn.ifBlank { preHints.barcodeBrn17 }
        val mergedQrUrl = extracted.qrVerifyUrl.ifBlank { preHints.qrVerifyUrl }
        val dobYear = Regex("(\\d{4})\\s*$")
            .find(fromBn(extracted.dob))
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull()

        val notes = extracted.confidenceNotes.toMutableList()
        var finalBrn = extracted.birthRegNo
        if (extracted.verifiedByBarcodeBrn.isBlank() && mergedBrnHint.isNotBlank()) {
            val (reconciledBrn, brnNotes) = BirthCertPostProcessor.normalizeBrn17(
                rawBrn = extracted.birthRegNo,
                barcodeBrn = mergedBrnHint,
                dobYear = dobYear
            )
            finalBrn = reconciledBrn
            brnNotes.forEach { n ->
                if (n !in notes) notes.add(n)
            }
        }
        return extracted.copy(
            birthRegNo = finalBrn,
            verifiedByBarcodeBrn = mergedBrnHint,
            qrVerifyUrl = mergedQrUrl,
            darkThemeDetected = extracted.darkThemeDetected || darkThemeDetected,
            confidenceNotes = notes.distinct()
        )
    }
}

@Stable
internal class SurveyBirthCertScanController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val studentsProvider: () -> List<Student>,
    private val settingsProvider: () -> Settings,
    private val onExtractionReady: (
        cert: ExtractedBirthCertificate,
        duplicateStudent: Student?,
        fromBackgroundScan: Boolean
    ) -> Unit
) {
    private val appCtx = context.applicationContext ?: context
    private val aiRepository by lazy { DirectGeminiAiRepository(appCtx) }

    var state by mutableStateOf(
        SurveyBirthCertScanUiState(isGeminiConfigured = GeminiApiConfig.isConfigured(appCtx))
    )
        private set

    private var originalBitmap: Bitmap? = null
    private var masterBitmap: Bitmap? = null
    private var pipelineJob: Job? = null
    private var activeToken: Long = 0L

    fun dispose() {
        pipelineJob?.cancel()
        pipelineJob = null
    }

    fun clearError() {
        state = state.copy(error = null)
    }

    fun clearImageAndScan() {
        pipelineJob?.cancel()
        originalBitmap = null
        masterBitmap = null
        state = SurveyBirthCertScanUiState(isGeminiConfigured = GeminiApiConfig.isConfigured(appCtx))
    }

    fun loadAndScanInBackground(
        uri: Uri,
        fromDocumentScanner: Boolean
    ) {
        pipelineJob?.cancel()
        val token = System.currentTimeMillis()
        activeToken = token
        val configured = GeminiApiConfig.isConfigured(appCtx)

        state = state.copy(
            loadingImage = true,
            scanning = false,
            progressStepBn = "ধাপ ১/২: ছবি প্রস্তুত ও বারকোড দেখা হচ্ছে...",
            fromDocumentScanner = fromDocumentScanner,
            usedOriginalFallback = false,
            isGeminiConfigured = configured,
            extracted = null,
            duplicateMatch = null,
            error = null
        )

        pipelineJob = scope.launch {
            try {
                val (decoded, imgHash, priorConfirmed) = withContext(Dispatchers.IO) {
                    val bmp = VisionImageOptimizer.decodeUriBitmap(appCtx, uri, 2200)
                    val hash = ConfirmedImageStore.computeUriHash(appCtx, uri)
                        ?: bmp?.let { ConfirmedImageStore.computeBitmapHash(it) }
                    val rec = ConfirmedImageStore.getRecord(appCtx, hash)
                    Triple(bmp, hash, rec)
                }

                if (token != activeToken) return@launch
                if (decoded == null) {
                    state = state.copy(
                        loadingImage = false,
                        scanning = false,
                        progressStepBn = null,
                        error = "ছবিটি পড়া যায়নি — স্পষ্ট ছবি বা স্ক্রিনশট নির্বাচন করে আবার চেষ্টা করুন।"
                    )
                    return@launch
                }

                val prepared = withContext(Dispatchers.Default) {
                    val dark = BirthCertPreprocessor.isDarkThemeImage(decoded)
                    val preHints = BirthCertPreprocessor.extractBarcodeAndQrHints(decoded)
                    val autoPrepared = if (!fromDocumentScanner && !dark) {
                        VisionImageOptimizer.autoStraightenAndCrop(decoded)
                    } else null
                    val master = autoPrepared?.bitmap ?: decoded
                    val didAuto = (autoPrepared?.anyAutoTransformApplied == true) && (master !== decoded)
                    val filter = if (dark || fromDocumentScanner) {
                        VisionFilterMode.ORIGINAL
                    } else {
                        VisionFilterMode.DOCUMENT_CLEAN
                    }
                    val disp = VisionImageOptimizer.buildFilteredBitmap(master, filter, 2048)
                    val cropSrc = VisionImageOptimizer.scaleDownIfNeeded(master, 2048)
                    val st = VisionImageOptimizer.computeStatsOnly(master, filter)
                    PreparedLoadBundle(
                        decoded = decoded,
                        master = master,
                        display = disp,
                        cropSource = cropSrc,
                        isDark = dark,
                        preHints = preHints,
                        didAuto = didAuto,
                        filter = filter,
                        stats = st
                    )
                }

                if (token != activeToken) return@launch
                originalBitmap = prepared.decoded
                masterBitmap = prepared.master

                state = state.copy(
                    loadingImage = false,
                    scanning = configured,
                    progressStepBn = if (configured) "ধাপ ২/২: AI ব্যাকগ্রাউন্ডে তথ্য পড়ছে..." else null,
                    previewBitmap = prepared.display,
                    cropSourceBitmap = prepared.cropSource,
                    hasOriginalBackup = prepared.didAuto,
                    autoCleaned = prepared.didAuto,
                    didAutoTransform = prepared.didAuto,
                    usedOriginalFallback = false,
                    fromDocumentScanner = fromDocumentScanner,
                    isDarkThemeDetected = prepared.isDark,
                    filterMode = prepared.filter,
                    preparedStats = prepared.stats,
                    imageHash = imgHash,
                    isConfirmedAdded = priorConfirmed != null,
                    confirmedNote = priorConfirmed?.labelBn,
                    barcodeHints = prepared.preHints,
                    isGeminiConfigured = configured,
                    error = null
                )

                if (!configured) {
                    if (prepared.preHints.barcodeBrn17.isNotBlank()) {
                        val partial = ExtractedBirthCertificate(
                            birthRegNo = prepared.preHints.barcodeBrn17,
                            verifiedByBarcodeBrn = prepared.preHints.barcodeBrn17,
                            qrVerifyUrl = prepared.preHints.qrVerifyUrl,
                            darkThemeDetected = prepared.isDark,
                            confidenceNotes = listOf(SurveyBirthCertScanEvaluator.NOTE_NO_API_BARCODE_ONLY)
                        )
                        val dup = BirthCertPostProcessor.findDuplicateStudent(
                            partial,
                            studentsProvider(),
                            settingsProvider()
                        )
                        state = state.copy(
                            extracted = partial,
                            duplicateMatch = dup,
                            resultNonce = token
                        )
                        onExtractionReady(partial, dup, true)
                    } else {
                        state = state.copy(error = SurveyBirthCertScanEvaluator.NOTE_NO_API_IMAGE_READY)
                    }
                    return@launch
                }

                runAiExtractionWithAutoCropFallback(
                    token = token,
                    scanBitmap = prepared.master,
                    originalFallbackBitmap = prepared.decoded,
                    didAutoTransform = prepared.didAuto,
                    filterMode = prepared.filter,
                    preHints = prepared.preHints,
                    isDark = prepared.isDark,
                    hintNote = ""
                )
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                if (token == activeToken) {
                    state = state.copy(
                        loadingImage = false,
                        scanning = false,
                        progressStepBn = null,
                        error = t.message ?: "ছবি লোড বা স্ক্যান করা যায়নি।"
                    )
                }
            }
        }
    }

    private suspend fun runAiExtractionWithAutoCropFallback(
        token: Long,
        scanBitmap: Bitmap,
        originalFallbackBitmap: Bitmap?,
        didAutoTransform: Boolean,
        filterMode: VisionFilterMode,
        preHints: BirthCertBarcodeHints,
        isDark: Boolean,
        hintNote: String
    ) {
        var firstErr: Throwable? = null
        val firstRaw = try {
            aiRepository.analyzeBirthCertificateImage(
                bitmap = scanBitmap,
                hintNote = hintNote,
                filterMode = filterMode
            )
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            firstErr = t
            null
        }
        if (token != activeToken) return

        val firstMerged = firstRaw?.let {
            SurveyBirthCertScanEvaluator.mergePreScanBarcodeHints(it, preHints, isDark)
        }

        val canRetryOriginal = originalFallbackBitmap != null &&
            !originalFallbackBitmap.isRecycled &&
            originalFallbackBitmap !== scanBitmap &&
            SurveyBirthCertScanEvaluator.shouldRetryWithOriginalAfterAutoCrop(
                didAutoTransform = didAutoTransform,
                firstResult = firstMerged,
                firstError = firstErr
            )

        var chosen = firstMerged
        var finalErr = firstErr
        var usedFallback = false

        if (canRetryOriginal && originalFallbackBitmap != null) {
            state = state.copy(
                progressStepBn = "অটো-ক্রপ-এ তথ্য অসম্পূর্ণ — মূল ছবি দিয়ে পুনরায় দেখা হচ্ছে..."
            )
            val retryFilter = if (isDark) VisionFilterMode.ORIGINAL else filterMode
            var retryErr: Throwable? = null
            val retryRaw = try {
                aiRepository.analyzeBirthCertificateImage(
                    bitmap = originalFallbackBitmap,
                    hintNote = hintNote,
                    filterMode = retryFilter
                )
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                retryErr = t
                null
            }
            if (token != activeToken) return

            val retryMerged = retryRaw?.let {
                SurveyBirthCertScanEvaluator.mergePreScanBarcodeHints(it, preHints, isDark)
            }
            val (picked, switchedToOrig) = SurveyBirthCertScanEvaluator.pickBetterExtractionResult(
                first = firstMerged,
                retry = retryMerged
            )
            if (picked != null) {
                chosen = picked
                finalErr = null
                usedFallback = switchedToOrig
                if (switchedToOrig) {
                    val refreshed = withContext(Dispatchers.Default) {
                        val disp = VisionImageOptimizer.buildFilteredBitmap(originalFallbackBitmap, retryFilter, 2048)
                        val cropSrc = VisionImageOptimizer.scaleDownIfNeeded(originalFallbackBitmap, 2048)
                        val st = VisionImageOptimizer.computeStatsOnly(originalFallbackBitmap, retryFilter)
                        Triple(disp, cropSrc, st)
                    }
                    if (token != activeToken) return
                    masterBitmap = originalFallbackBitmap
                    state = state.copy(
                        previewBitmap = refreshed.first,
                        cropSourceBitmap = refreshed.second,
                        preparedStats = refreshed.third,
                        autoCleaned = false,
                        hasOriginalBackup = false,
                        didAutoTransform = false,
                        usedOriginalFallback = true
                    )
                }
            } else if (firstMerged == null) {
                finalErr = retryErr ?: firstErr
            }
        }

        if (token != activeToken) return

        if (chosen == null) {
            state = state.copy(
                scanning = false,
                progressStepBn = null,
                error = finalErr?.message ?: "জন্ম নিবন্ধন সনদ স্ক্যান করা যায়নি।"
            )
            return
        }

        val dup = withContext(Dispatchers.Default) {
            if (!chosen.hasAnyCoreData) null
            else BirthCertPostProcessor.findDuplicateStudent(chosen, studentsProvider(), settingsProvider())
        }
        if (token != activeToken) return

        val incompleteError = if (!chosen.hasAnyCoreData) {
            "ছবি থেকে জন্ম নিবন্ধনের তথ্য স্পষ্টভাবে পড়া যায়নি। নিচের 'ক্রপ ও সোজা' বা 'ফিল্টার' বদলে পুনরায় স্ক্যান করুন।"
        } else null

        state = state.copy(
            scanning = false,
            progressStepBn = null,
            extracted = chosen,
            duplicateMatch = dup,
            usedOriginalFallback = state.usedOriginalFallback || usedFallback,
            isDarkThemeDetected = state.isDarkThemeDetected || chosen.darkThemeDetected,
            error = incompleteError,
            resultNonce = token
        )
        if (chosen.hasAnyCoreData) {
            onExtractionReady(chosen, dup, true)
        }
    }

    fun rescanCurrentImage(hintNote: String = "") {
        val currentMaster = masterBitmap?.takeIf { !it.isRecycled }
            ?: state.previewBitmap?.takeIf { !it.isRecycled }
            ?: run {
                state = state.copy(error = "আগে জন্ম নিবন্ধন সনদের ছবি তুলুন বা নির্বাচন করুন।")
                return
            }
        if (state.loadingImage || state.scanning) return
        val configured = GeminiApiConfig.isConfigured(appCtx)
        if (!configured) {
            state = state.copy(
                isGeminiConfigured = false,
                error = SurveyBirthCertScanEvaluator.NOTE_NO_API_IMAGE_READY
            )
            return
        }
        pipelineJob?.cancel()
        val token = System.currentTimeMillis()
        activeToken = token
        state = state.copy(
            scanning = true,
            progressStepBn = "AI দিয়ে পুনরায় পড়া হচ্ছে...",
            isGeminiConfigured = true,
            error = null
        )
        pipelineJob = scope.launch {
            try {
                runAiExtractionWithAutoCropFallback(
                    token = token,
                    scanBitmap = currentMaster,
                    originalFallbackBitmap = originalBitmap,
                    didAutoTransform = state.didAutoTransform,
                    filterMode = state.filterMode,
                    preHints = state.barcodeHints,
                    isDark = state.isDarkThemeDetected,
                    hintNote = hintNote
                )
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                if (token == activeToken) {
                    state = state.copy(
                        scanning = false,
                        progressStepBn = null,
                        error = t.message ?: "জন্ম নিবন্ধন সনদ স্ক্যান করা যায়নি।"
                    )
                }
            }
        }
    }

    fun selectFilterMode(mode: VisionFilterMode, autoRescan: Boolean = true) {
        val master = masterBitmap?.takeIf { !it.isRecycled }
            ?: state.previewBitmap?.takeIf { !it.isRecycled }
            ?: return
        if (state.loadingImage || state.scanning) return
        val token = System.currentTimeMillis()
        activeToken = token
        state = state.copy(filterMode = mode, error = null)
        pipelineJob?.cancel()
        pipelineJob = scope.launch {
            try {
                val (dispBmp, stats) = withContext(Dispatchers.Default) {
                    val disp = VisionImageOptimizer.buildFilteredBitmap(master, mode, 2048)
                    val st = VisionImageOptimizer.computeStatsOnly(master, mode)
                    disp to st
                }
                if (token != activeToken) return@launch
                state = state.copy(previewBitmap = dispBmp, preparedStats = stats)
                if (autoRescan && GeminiApiConfig.isConfigured(appCtx)) {
                    rescanCurrentImage()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                if (token == activeToken) {
                    state = state.copy(error = "ফিল্টার পরিবর্তন করা যায়নি।")
                }
            }
        }
    }

    fun rotate90AndRescan() {
        val currentMaster = masterBitmap?.takeIf { !it.isRecycled }
            ?: state.previewBitmap?.takeIf { !it.isRecycled }
            ?: return
        if (state.loadingImage || state.scanning) return
        val mode = state.filterMode
        val token = System.currentTimeMillis()
        activeToken = token
        pipelineJob?.cancel()
        pipelineJob = scope.launch {
            try {
                val (rotMaster, dispBmp, cropSrc, stats) = withContext(Dispatchers.Default) {
                    val rotated = VisionImageOptimizer.rotate90Clockwise(currentMaster)
                    val disp = VisionImageOptimizer.buildFilteredBitmap(rotated, mode, 2048)
                    val cSrc = VisionImageOptimizer.scaleDownIfNeeded(rotated, 2048)
                    val st = VisionImageOptimizer.computeStatsOnly(rotated, mode)
                    QuadResult(rotated, disp, cSrc, st)
                }
                if (token != activeToken) return@launch
                masterBitmap = rotMaster
                state = state.copy(
                    previewBitmap = dispBmp,
                    cropSourceBitmap = cropSrc,
                    preparedStats = stats,
                    hasOriginalBackup = originalBitmap != null,
                    autoCleaned = false,
                    didAutoTransform = false,
                    error = null
                )
                if (GeminiApiConfig.isConfigured(appCtx)) {
                    rescanCurrentImage()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                if (token == activeToken) {
                    state = state.copy(error = "ছবি ঘোরানো যায়নি।")
                }
            }
        }
    }

    fun applyManualQuadEditAndRescan(
        rotate90Steps: Int,
        straightenDegrees: Float,
        cropQuad: NormalizedCropQuad,
        filterMode: VisionFilterMode
    ) {
        val currentMaster = masterBitmap?.takeIf { !it.isRecycled }
            ?: state.previewBitmap?.takeIf { !it.isRecycled }
            ?: return
        if (state.loadingImage || state.scanning) return
        val didGeometryChange = (rotate90Steps % 4 != 0) ||
            abs(straightenDegrees) > 0.1f ||
            !cropQuad.isFullFrame
        val token = System.currentTimeMillis()
        activeToken = token
        state = state.copy(filterMode = filterMode, error = null)
        pipelineJob?.cancel()
        pipelineJob = scope.launch {
            try {
                val (transformed, dispBmp, cropSrc, stats) = withContext(Dispatchers.Default) {
                    val t = VisionImageOptimizer.transformQuadBitmap(
                        src = currentMaster,
                        rotate90Steps = rotate90Steps,
                        straightenDegrees = straightenDegrees,
                        cropQuad = cropQuad
                    )
                    val disp = VisionImageOptimizer.buildFilteredBitmap(t, filterMode, 2048)
                    val cSrc = VisionImageOptimizer.scaleDownIfNeeded(t, 2048)
                    val st = VisionImageOptimizer.computeStatsOnly(t, filterMode)
                    QuadResult(t, disp, cSrc, st)
                }
                if (token != activeToken) return@launch
                masterBitmap = transformed
                state = state.copy(
                    previewBitmap = dispBmp,
                    cropSourceBitmap = cropSrc,
                    filterMode = filterMode,
                    preparedStats = stats,
                    hasOriginalBackup = didGeometryChange || originalBitmap != null,
                    autoCleaned = false,
                    didAutoTransform = false,
                    usedOriginalFallback = false,
                    error = null
                )
                if (GeminiApiConfig.isConfigured(appCtx)) {
                    rescanCurrentImage()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                if (token == activeToken) {
                    state = state.copy(error = "ছবি ক্রপ বা সোজা করা যায়নি।")
                }
            }
        }
    }

    fun restoreOriginalAndRescan() {
        val orig = originalBitmap?.takeIf { !it.isRecycled } ?: return
        if (state.loadingImage || state.scanning) return
        val token = System.currentTimeMillis()
        activeToken = token
        pipelineJob?.cancel()
        pipelineJob = scope.launch {
            try {
                val (dark, resetFilter, dispBmp, cropSrc, stats) = withContext(Dispatchers.Default) {
                    val isDark = BirthCertPreprocessor.isDarkThemeImage(orig)
                    val filter = if (isDark) VisionFilterMode.ORIGINAL else VisionFilterMode.DOCUMENT_CLEAN
                    val disp = VisionImageOptimizer.buildFilteredBitmap(orig, filter, 2048)
                    val cSrc = VisionImageOptimizer.scaleDownIfNeeded(orig, 2048)
                    val st = VisionImageOptimizer.computeStatsOnly(orig, filter)
                    RestoreResult(isDark, filter, disp, cSrc, st)
                }
                if (token != activeToken) return@launch
                masterBitmap = orig
                state = state.copy(
                    previewBitmap = dispBmp,
                    cropSourceBitmap = cropSrc,
                    filterMode = resetFilter,
                    isDarkThemeDetected = dark,
                    preparedStats = stats,
                    hasOriginalBackup = false,
                    autoCleaned = false,
                    didAutoTransform = false,
                    usedOriginalFallback = false,
                    error = null
                )
                if (GeminiApiConfig.isConfigured(appCtx)) {
                    rescanCurrentImage()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                if (token == activeToken) {
                    state = state.copy(error = "আসল ছবি পুনরুদ্ধার করা যায়নি।")
                }
            }
        }
    }

    fun parseOfflineText(rawText: String) {
        val clean = rawText.trim()
        if (clean.isEmpty()) {
            state = state.copy(error = "পেস্ট করার মতো কোনো টেক্সট পাওয়া যায়নি।")
            return
        }
        val parsed = BirthCertOfflineTextParser.parse(clean)
        val dup = if (parsed.hasAnyCoreData) {
            BirthCertPostProcessor.findDuplicateStudent(parsed, studentsProvider(), settingsProvider())
        } else null
        val token = System.currentTimeMillis()
        state = state.copy(
            extracted = parsed,
            duplicateMatch = dup,
            resultNonce = token,
            error = if (!parsed.hasAnyCoreData) {
                "টেক্সট থেকে জন্ম নিবন্ধন তথ্য শনাক্ত হয়নি — নিচের ঘরে হাতে সম্পাদনা করতে পারেন।"
            } else null
        )
        if (parsed.hasAnyCoreData) {
            onExtractionReady(parsed, dup, false)
        }
    }

    fun markImageConfirmedIfPresent(childLabel: String) {
        val hash = state.imageHash?.takeIf { it.isNotBlank() } ?: return
        ConfirmedImageStore.markConfirmed(
            context = appCtx,
            hashes = listOf(hash),
            labelBn = childLabel,
            rowCount = 1,
            sourceType = "SURVEY_BIRTH_CERT"
        )
    }

    private data class PreparedLoadBundle(
        val decoded: Bitmap,
        val master: Bitmap,
        val display: Bitmap,
        val cropSource: Bitmap,
        val isDark: Boolean,
        val preHints: BirthCertBarcodeHints,
        val didAuto: Boolean,
        val filter: VisionFilterMode,
        val stats: PreparedImageStats
    )

    private data class QuadResult(
        val master: Bitmap,
        val display: Bitmap,
        val cropSource: Bitmap,
        val stats: PreparedImageStats
    )

    private data class RestoreResult(
        val isDark: Boolean,
        val filter: VisionFilterMode,
        val display: Bitmap,
        val cropSource: Bitmap,
        val stats: PreparedImageStats
    )
}

@Composable
internal fun rememberSurveyBirthCertController(
    students: List<Student>,
    settings: Settings,
    onExtractionReady: (
        cert: ExtractedBirthCertificate,
        duplicateStudent: Student?,
        fromBackgroundScan: Boolean
    ) -> Unit
): SurveyBirthCertScanController {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val studentsRef = rememberUpdatedStateCompat(students)
    val settingsRef = rememberUpdatedStateCompat(settings)
    val callbackRef = rememberUpdatedStateCompat(onExtractionReady)

    val controller = remember(ctx, scope) {
        SurveyBirthCertScanController(
            context = ctx,
            scope = scope,
            studentsProvider = { studentsRef.value },
            settingsProvider = { settingsRef.value },
            onExtractionReady = { cert, dup, fromBg ->
                callbackRef.value(cert, dup, fromBg)
            }
        )
    }
    DisposableEffect(controller) {
        onDispose { controller.dispose() }
    }
    return controller
}

@Composable
private fun <T> rememberUpdatedStateCompat(value: T): androidx.compose.runtime.State<T> {
    val holder = remember { mutableStateOf(value) }
    holder.value = value
    return holder
}

@Composable
internal fun SurveyBirthCertScanCard(
    controller: SurveyBirthCertScanController,
    settings: Settings,
    onOpenAiSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val state = controller.state

    var mlKitPrepStatus by remember { mutableStateOf<String?>(null) }
    var showFallbackCamera by remember { mutableStateOf(false) }
    var showPasteBox by remember { mutableStateOf(false) }
    var pasteInput by remember { mutableStateOf("") }
    var showZoomDialog by remember { mutableStateOf(false) }
    var showCropDialog by remember { mutableStateOf(false) }

    val mlKitScannerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = MlKitDocumentScannerHelper.extractScannedPageUris(result.data).firstOrNull()
            if (uri != null) {
                controller.loadAndScanInBackground(uri = uri, fromDocumentScanner = true)
            }
        }
    }

    val mlKitFallbackIntentSenderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = MlKitDocumentScannerHelper.extractScannedPageUris(result.data).firstOrNull()
            if (uri != null) {
                controller.loadAndScanInBackground(uri = uri, fromDocumentScanner = true)
            }
        }
    }

    val galleryController = rememberGalleryPickerLauncher(
        maxMultiple = 1,
        allowMultiple = false
    ) { uris ->
        uris.firstOrNull()?.let { picked ->
            controller.loadAndScanInBackground(uri = picked, fromDocumentScanner = false)
        }
    }

    val launchMlKitScan: () -> Unit = {
        controller.clearError()
        MlKitDocumentScannerHelper.launchManualDefaultDocumentScanner(
            context = ctx,
            launcher = mlKitScannerLauncher,
            fallbackIntentSenderLauncher = mlKitFallbackIntentSenderLauncher,
            pageLimit = 1,
            galleryImportAllowed = true,
            defaultCaptureMode = GmsDocumentScannerOptions.CAPTURE_MODE_MANUAL,
            onPreparingStatus = { mlKitPrepStatus = it },
            onUnsupportedOrError = {
                Toast.makeText(
                    ctx,
                    "ডকুমেন্ট স্ক্যানার পাওয়া যায়নি — ক্যামেরা চালু হচ্ছে",
                    Toast.LENGTH_SHORT
                ).show()
                showFallbackCamera = true
            }
        )
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = SurveyThemeTokens.cardSurface()),
        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.42f)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("survey_birth_cert_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Top action buttons: ML Kit Scanner (Camera+Gallery), Direct Gallery, Offline Paste
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = launchMlKitScan,
                    colors = ButtonDefaults.buttonColors(containerColor = surveySelectedFillColor()),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier
                        .weight(1.35f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("survey_birth_cert_mlkit_btn")
                ) {
                    Icon(Icons.Rounded.DocumentScanner, contentDescription = "ML Kit ডকুমেন্ট স্ক্যান", modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        "ML Kit স্ক্যান",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = {
                        controller.clearError()
                        galleryController.launchPhotoPicker()
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("survey_birth_cert_gallery_btn")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = "গ্যালারি থেকে ছবি বাছুন", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("গ্যালারি", fontSize = 11.sp, maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        controller.clearError()
                        val clip = clipboard.getText()?.text.orEmpty()
                        if (clip.isNotBlank() && pasteInput.isBlank()) {
                            pasteInput = clip
                        }
                        showPasteBox = !showPasteBox
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier
                        .weight(0.9f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("survey_birth_cert_paste_btn")
                ) {
                    Icon(Icons.Rounded.ContentPaste, contentDescription = "টেক্সট পেস্ট", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("পেস্ট", fontSize = 11.sp, maxLines = 1)
                }
            }

            // Missing Gemini API Key notice
            if (!state.isGeminiConfigured) {
                Surface(
                    color = AmberBg,
                    border = BorderStroke(1.dp, AmberBorder),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberNotice, modifier = Modifier.size(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Gemini API Key সেট করা নেই",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = AmberNotice
                            )
                            Text(
                                "ছবি থেকে সম্পূর্ণ AI তথ্যের জন্য API Key দিন অথবা 'পেস্ট' দিয়ে অফলাইনে নিন।",
                                fontSize = 10.sp,
                                color = SlateText
                            )
                        }
                        if (onOpenAiSettings != null) {
                            TextButton(
                                onClick = onOpenAiSettings,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("সেটিংস", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Offline paste input box
            AnimatedVisibility(visible = showPasteBox) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    OutlinedTextField(
                        value = pasteInput,
                        onValueChange = { pasteInput = it },
                        label = { Text("everify বা জন্ম নিবন্ধন টেক্সট পেস্ট করুন", fontSize = 11.sp) },
                        textStyle = LocalTextStyle.current.copy(fontSize = 12.sp),
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
                    ) {
                        TextButton(
                            onClick = { showPasteBox = false },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("বন্ধ", fontSize = 11.5.sp)
                        }
                        Button(
                            onClick = {
                                controller.parseOfflineText(pasteInput)
                                showPasteBox = false
                            },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("survey_birth_cert_parse_paste_btn")
                        ) {
                            Text("তথ্য বসান (০ API)", fontSize = 11.5.sp)
                        }
                    }
                }
            }

            // Live non-blocking background progress indicator
            val statusMsg = mlKitPrepStatus ?: state.progressStepBn
            if (state.loadingImage || state.scanning || !statusMsg.isNullOrBlank()) {
                Surface(
                    color = TealSoft.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("survey_birth_cert_progress_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = TealDark
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = statusMsg ?: if (state.loadingImage) "ছবি প্রস্তুত হচ্ছে..." else "AI তথ্য পড়ছে...",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TealDark
                                )
                                Text(
                                    text = "আপনি এখনই নিচে খানা, শ্রেণি ও অন্যান্য ঘর পূরণ করতে পারেন",
                                    fontSize = 10.sp,
                                    color = SlateText
                                )
                            }
                        }
                        LinearProgressIndicator(
                            color = TealPrimary,
                            trackColor = Color.White.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(50))
                        )
                    }
                }
            }

            // Preview thumbnail & on-demand recovery controls (Crop / Rotate / Filter / Original / Rescan)
            state.previewBitmap?.takeIf { !it.isRecycled }?.let { bmp ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 88.dp, height = 68.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (state.isDarkThemeDetected) Color(0xFF182224) else SlateSurfaceVariant)
                            .clickable { showZoomDialog = true }
                            .testTag("survey_birth_cert_thumb_box")
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "জন্ম নিবন্ধন সনদ প্রিভিউ — জুম করতে ট্যাপ করুন",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().padding(2.dp)
                        )
                        Surface(
                            color = Color(0xBF0F172A),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.align(Alignment.BottomEnd).padding(3.dp)
                        ) {
                            Icon(
                                Icons.Rounded.OpenInFull,
                                contentDescription = "পূর্ণ স্ক্রিনে দেখুন",
                                tint = Color.White,
                                modifier = Modifier.padding(3.dp).size(12.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (state.isConfirmedAdded) {
                                SurveyStatusPill(
                                    text = "যুক্ত",
                                    bg = EmeraldGrade,
                                    fg = Color.White,
                                    icon = Icons.Rounded.CheckCircle
                                )
                            }
                            if (state.fromDocumentScanner) {
                                SurveyStatusPill(
                                    text = "ML Kit",
                                    bg = TealDark,
                                    fg = Color.White,
                                    icon = Icons.Rounded.DocumentScanner
                                )
                            } else if (state.autoCleaned) {
                                SurveyStatusPill(
                                    text = "অটো-ক্রপ",
                                    bg = TealDark,
                                    fg = Color.White,
                                    icon = Icons.Rounded.AutoFixHigh
                                )
                            } else if (state.usedOriginalFallback) {
                                SurveyStatusPill(
                                    text = "মূল ছবি",
                                    bg = AmberNotice,
                                    fg = Color.White,
                                    icon = Icons.Rounded.Restore
                                )
                            }
                            if (state.isDarkThemeDetected) {
                                SurveyStatusPill(
                                    text = "ডার্ক মোড",
                                    bg = Color(0xFF0F172A),
                                    fg = Color.White,
                                    icon = Icons.Rounded.DarkMode
                                )
                            }
                        }

                        state.preparedStats?.let { st ->
                            val kb = (st.byteSize / 1024).coerceAtLeast(1)
                            Text(
                                text = "${bn(st.width.toString())}×${bn(st.height.toString())} · ~${bn(kb.toString())} KB · ${st.filterMode.labelBn}",
                                fontSize = 10.sp,
                                color = SlateMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VisionFilterMode.uiModes.forEach { mode ->
                                val selected = if (mode == VisionFilterMode.ORIGINAL) {
                                    state.filterMode == VisionFilterMode.ORIGINAL
                                } else {
                                    state.filterMode != VisionFilterMode.ORIGINAL
                                }
                                FilterChip(
                                    selected = selected,
                                    onClick = { controller.selectFilterMode(mode, autoRescan = true) },
                                    enabled = !state.loadingImage && !state.scanning,
                                    label = { Text(mode.labelBn, fontSize = 10.5.sp, maxLines = 1) },
                                    colors = surveyFilterChipColors(),
                                    border = surveyFilterChipBorder(selected),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { controller.clearImageAndScan() },
                        enabled = !state.loadingImage && !state.scanning,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "ছবি সরান", tint = SlateMuted, modifier = Modifier.size(18.dp))
                    }
                }

                // On-demand recovery buttons: Crop & Straighten, Rotate 90, Restore Original, Rescan
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { showCropDialog = true },
                        enabled = !state.loadingImage && !state.scanning,
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("survey_birth_cert_crop_btn")
                    ) {
                        Icon(Icons.Rounded.CropFree, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ক্রপ ও সোজা", fontSize = 11.sp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { controller.rotate90AndRescan() },
                        enabled = !state.loadingImage && !state.scanning,
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ঘোরান", fontSize = 11.sp, maxLines = 1)
                    }
                    if (state.hasOriginalBackup) {
                        OutlinedButton(
                            onClick = { controller.restoreOriginalAndRescan() },
                            enabled = !state.loadingImage && !state.scanning,
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("survey_birth_cert_restore_orig_btn")
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("আসল ছবি", fontSize = 11.sp, maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = { controller.rescanCurrentImage() },
                        enabled = state.isGeminiConfigured && !state.loadingImage && !state.scanning,
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("survey_birth_cert_rescan_btn")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("পুনরায় AI স্ক্যান", fontSize = 11.sp, maxLines = 1)
                    }
                }
            }

            // Error banner with quick retry
            state.error?.let { err ->
                Surface(
                    color = RoseBg,
                    border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.42f)),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("survey_birth_cert_error_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(17.dp))
                        Text(err, fontSize = 11.sp, color = RoseDanger, modifier = Modifier.weight(1f))
                        if (state.previewBitmap != null && state.isGeminiConfigured && !state.scanning) {
                            IconButton(
                                onClick = { controller.rescanCurrentImage() },
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "পুনরায় চেষ্টা করুন", tint = RoseDanger, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Format, QR/Barcode Verification, and ALL AI/Barcode Warning Banners
            state.extracted?.let { ext ->
                if (ext.format != BirthCertFormat.UNKNOWN || ext.isBarcodeVerified || ext.hasBarcodeMismatch) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (ext.format != BirthCertFormat.UNKNOWN) {
                            Surface(
                                color = TealSoft,
                                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    ext.format.labelBn,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TealDark,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (ext.isBarcodeVerified) {
                            Surface(
                                color = EmeraldSoft,
                                border = BorderStroke(1.dp, EmeraldGrade.copy(alpha = 0.42f)),
                                shape = RoundedCornerShape(50)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldGrade, modifier = Modifier.size(13.dp))
                                    Text(
                                        "QR/Barcode যাচাইকৃত",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = EmeraldGrade
                                    )
                                }
                            }
                        } else if (ext.hasBarcodeMismatch) {
                            Surface(
                                color = RoseBg,
                                border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.testTag("survey_birth_cert_barcode_mismatch_badge")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(13.dp))
                                    Text(
                                        "বারকোড অমিল",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RoseDanger
                                    )
                                }
                            }
                        }
                    }
                }

                if (ext.confidenceNotes.isNotEmpty()) {
                    val hasCriticalWarning = ext.hasBarcodeMismatch ||
                        ext.confidenceNotes.any { it.startsWith("সতর্কতা") }
                    Surface(
                        color = if (hasCriticalWarning) RoseBg else AmberBg,
                        border = BorderStroke(1.dp, if (hasCriticalWarning) RoseDanger.copy(alpha = 0.45f) else AmberBorder),
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("survey_birth_cert_notes_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ext.confidenceNotes.forEach { note ->
                                val isWarn = note.startsWith("সতর্কতা")
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = if (isWarn) Icons.Rounded.WarningAmber else Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = if (isWarn) RoseDanger else AmberNotice,
                                        modifier = Modifier.size(15.dp).padding(top = 2.dp)
                                    )
                                    Text(
                                        text = note,
                                        fontSize = 11.sp,
                                        color = if (isWarn) RoseDanger else SlateText,
                                        fontWeight = if (isWarn) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Duplicate school student match info
            state.duplicateMatch?.let { dup ->
                val dupClsLabel = if (dup.cls <= 0) "অনির্ধারিত শ্রেণি" else "${classNameBn(dup.cls, settings)} শ্রেণি"
                val dupRollLabel = if (dup.roll <= 0) "রোল বিহীন" else "রোল ${bn(dup.roll.toString())}"
                Surface(
                    color = TealSoft.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = TealDark, modifier = Modifier.size(15.dp))
                        Text(
                            text = "বিদ্যালয়ের তালিকায় মিলেছে: ${dup.name} ($dupClsLabel · $dupRollLabel)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TealDark
                        )
                    }
                }
            }
        }
    }

    // Full-screen pinch-zoom dialog
    val zoomBitmap = state.previewBitmap?.takeIf { !it.isRecycled }
    if (showZoomDialog && zoomBitmap != null) {
        BirthCertFullScreenZoomDialog(
            bitmap = zoomBitmap,
            onDismiss = { showZoomDialog = false }
        )
    }

    // On-demand manual crop & straighten dialog -> auto re-scans
    val cropTargetBitmap = state.cropSourceBitmap?.takeIf { !it.isRecycled }
        ?: state.previewBitmap?.takeIf { !it.isRecycled }
    if (showCropDialog && cropTargetBitmap != null) {
        androidx.compose.runtime.key(cropTargetBitmap) {
            ImageCropDialog(
                bitmap = cropTargetBitmap,
                canRestoreOriginal = state.hasOriginalBackup,
                initialFilterMode = state.filterMode,
                onRotate90 = { controller.rotate90AndRescan() },
                onRestoreOriginal = {
                    controller.restoreOriginalAndRescan()
                    showCropDialog = false
                },
                onApplyQuadEdit = { rot90, deg, quad, nextMode ->
                    controller.applyManualQuadEditAndRescan(rot90, deg, quad, nextMode)
                    showCropDialog = false
                },
                onDismiss = { showCropDialog = false }
            )
        }
    }

    // Fallback in-app camera when device doesn't support Google ML Kit Document Scanner
    if (showFallbackCamera) {
        BatchDocumentCameraDialog(
            maxPhotos = 1,
            initialMode = CameraCaptureMode.SINGLE,
            enableEdgeDetection = true,
            onPhotosCaptured = { capturedUris ->
                showFallbackCamera = false
                capturedUris.firstOrNull()?.let { uri ->
                    controller.loadAndScanInBackground(uri = uri, fromDocumentScanner = false)
                }
            },
            onDismiss = { showFallbackCamera = false }
        )
    }
}

@Composable
private fun SurveyStatusPill(
    text: String,
    bg: Color,
    fg: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(50)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(11.dp))
            Text(text, fontSize = 9.5.sp, color = fg, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}
