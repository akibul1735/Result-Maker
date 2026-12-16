package com.kgps.result.ai

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.IBinder
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.google.android.gms.common.moduleinstall.InstallStatusListener
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import com.google.android.gms.common.moduleinstall.ModuleInstallStatusUpdate
import com.google.android.gms.internal.mlkit_vision_document_scanner.zzuc
import com.google.android.gms.internal.mlkit_vision_document_scanner.zzug
import com.google.mlkit.vision.documentscanner.GmsDocumentScanner
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.google.mlkit.vision.documentscanner.internal.GmsDocumentScanningDelegateActivity
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Wrapper around Google ML Kit Document Scanner (`SCANNER_MODE_FULL`, JPEG output, gallery import +
 * multi-page support) with background `ModuleInstall` pre-warming, single-flight module install,
 * optional manual-default capture mode (`CAPTURE_MODE_MANUAL`) with live edge detection, and clean
 * fallback handling on devices where Play Services scanner is unsupported.
 */
object MlKitDocumentScannerHelper {

    private const val LAUNCH_LOCK_TIMEOUT_MS = 20_000L

    private const val EXTRA_REQUEST_URIS_IN_RESULT_INTENT = "boolean_extra_request_uris_in_result_intent"
    private const val EXTRA_DEFAULT_CAPTURE_MODE = "int_extra_default_capture_mode"
    private const val EXTRA_FLASH_MODE_CHANGE_ALLOWED = "boolean_extra_flash_mode_change_allowed"
    private const val EXTRA_GALLERY_IMPORT_ALLOWED = "boolean_extra_gallery_import_allowed"
    private const val EXTRA_ENABLE_GALLERY_IMPORT_AUTO_TRANSFORM = "boolean_extra_enable_gallery_import_auto_transform"
    private const val EXTRA_PAGE_LIMIT_MAX = "int_extra_page_limit_max"
    private const val EXTRA_PAGE_EDIT_LISTENER_ENABLED = "boolean_extra_page_edit_listener_enabled"
    private const val EXTRA_RESULT_FORMATS = "int_array_extra_result_formats"
    private const val EXTRA_ENABLE_ALL_NEW_FEATURES_BY_DEFAULT = "boolean_extra_enable_all_new_features_by_default"
    private const val EXTRA_FILTER_ALLOWED = "boolean_extra_filter_allowed"
    private const val EXTRA_SHADOW_REMOVAL_ALLOWED = "boolean_extra_shadow_removal_allowed"
    private const val EXTRA_STAIN_REMOVAL_ALLOWED = "boolean_extra_stain_removal_allowed"
    private const val EXTRA_ENABLE_COMPUTE_HASH_FOR_GALLERY_IMAGE = "boolean_extra_enable_compute_hash_for_gallery_image"
    private const val EXTRA_ENABLE_AUTO_ENHANCEMENTS = "boolean_extra_enable_auto_enhancements"
    private const val EXTRA_CAMERA_ID = "string_extra_camera_id"
    private const val EXTRA_CALLBACKS_BUNDLE = "bundle_binder_extra_callbacks"

    @Volatile
    private var prewarmStarted = false

    private val launchInProgress = AtomicBoolean(false)
    private val launchStartedAtMs = AtomicLong(0L)

    fun findActivity(context: Context): Activity? {
        var current: Context? = context
        while (current is ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return null
    }

    internal fun shouldResetStaleLock(
        isLocked: Boolean,
        startedAtMs: Long,
        nowMs: Long,
        timeoutMs: Long = LAUNCH_LOCK_TIMEOUT_MS
    ): Boolean {
        if (!isLocked) return false
        if (startedAtMs <= 0L) return true
        return (nowMs - startedAtMs) >= timeoutMs
    }

    private fun acquireLaunchLock(nowMs: Long = SystemClock.elapsedRealtime()): Boolean {
        if (shouldResetStaleLock(launchInProgress.get(), launchStartedAtMs.get(), nowMs)) {
            launchInProgress.set(false)
        }
        return if (launchInProgress.compareAndSet(false, true)) {
            launchStartedAtMs.set(nowMs)
            true
        } else {
            false
        }
    }

    private fun releaseLaunchLock() {
        launchStartedAtMs.set(0L)
        launchInProgress.set(false)
    }

    private fun isActivityUsable(activity: Activity): Boolean =
        !activity.isFinishing && !activity.isDestroyed

    private fun buildScanner(pageLimit: Int, galleryImportAllowed: Boolean): GmsDocumentScanner {
        val options = GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(galleryImportAllowed)
            .setPageLimit(pageLimit.coerceIn(1, 20))
            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .build()
        return GmsDocumentScanning.getClient(options)
    }

    private fun createNoOpCallbacksBinder(): IBinder = object : zzug() {
        override fun zzb(payload: zzuc?) {
            runCatching { payload?.zza()?.get() }
        }
    }

    internal fun buildDelegateScanIntent(
        context: Context,
        pageLimit: Int,
        galleryImportAllowed: Boolean,
        defaultCaptureMode: Int = GmsDocumentScannerOptions.CAPTURE_MODE_MANUAL
    ): Intent {
        val callbacksBundle = Bundle().apply {
            putBinder(EXTRA_CALLBACKS_BUNDLE, createNoOpCallbacksBinder())
        }
        return Intent(context, GmsDocumentScanningDelegateActivity::class.java).apply {
            putExtra(EXTRA_REQUEST_URIS_IN_RESULT_INTENT, true)
            putExtra(EXTRA_DEFAULT_CAPTURE_MODE, defaultCaptureMode)
            putExtra(EXTRA_FLASH_MODE_CHANGE_ALLOWED, true)
            putExtra(EXTRA_GALLERY_IMPORT_ALLOWED, galleryImportAllowed)
            putExtra(EXTRA_ENABLE_GALLERY_IMPORT_AUTO_TRANSFORM, true)
            putExtra(EXTRA_PAGE_LIMIT_MAX, pageLimit.coerceIn(1, 20))
            putExtra(EXTRA_PAGE_EDIT_LISTENER_ENABLED, false)
            putExtra(EXTRA_RESULT_FORMATS, intArrayOf(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG))
            putExtra(EXTRA_ENABLE_ALL_NEW_FEATURES_BY_DEFAULT, true)
            putExtra(EXTRA_FILTER_ALLOWED, true)
            putExtra(EXTRA_SHADOW_REMOVAL_ALLOWED, true)
            putExtra(EXTRA_STAIN_REMOVAL_ALLOWED, true)
            putExtra(EXTRA_ENABLE_COMPUTE_HASH_FOR_GALLERY_IMAGE, false)
            putExtra(EXTRA_ENABLE_AUTO_ENHANCEMENTS, true)
            putExtra(EXTRA_CAMERA_ID, "")
            putExtra(EXTRA_CALLBACKS_BUNDLE, callbacksBundle)
        }
    }

    fun prewarmScanner(context: Context) {
        if (prewarmStarted) return
        prewarmStarted = true
        runCatching {
            val appCtx = context.applicationContext ?: context
            val scanner = buildScanner(pageLimit = 10, galleryImportAllowed = true)
            val installClient = ModuleInstall.getClient(appCtx)
            installClient.areModulesAvailable(scanner)
                .addOnSuccessListener { avail ->
                    runCatching {
                        if (!avail.areModulesAvailable()) {
                            val req = ModuleInstallRequest.newBuilder()
                                .addApi(scanner)
                                .build()
                            installClient.installModules(req)
                                .addOnFailureListener { /* Ignore background prewarm failures */ }
                        }
                    }
                }
                .addOnFailureListener { /* Ignore prewarm availability check failures */ }
        }
    }

    private fun startScanIntent(
        activity: Activity,
        scanner: GmsDocumentScanner,
        onIntentSenderReady: (android.content.IntentSender) -> Unit,
        onReadyOrCleared: () -> Unit,
        onUnsupportedOrError: (Throwable) -> Unit
    ) {
        if (!isActivityUsable(activity)) {
            releaseLaunchLock()
            runCatching { onReadyOrCleared() }
            return
        }
        try {
            scanner.getStartScanIntent(activity)
                .addOnSuccessListener { intentSender ->
                    releaseLaunchLock()
                    runCatching { onReadyOrCleared() }
                    if (!isActivityUsable(activity)) return@addOnSuccessListener
                    runCatching {
                        onIntentSenderReady(intentSender)
                    }.onFailure { err ->
                        runCatching { onUnsupportedOrError(err) }
                    }
                }
                .addOnFailureListener { err ->
                    releaseLaunchLock()
                    runCatching { onReadyOrCleared() }
                    if (isActivityUsable(activity)) {
                        runCatching { onUnsupportedOrError(err) }
                    }
                }
                .addOnCanceledListener {
                    releaseLaunchLock()
                    runCatching { onReadyOrCleared() }
                }
        } catch (t: Throwable) {
            releaseLaunchLock()
            runCatching { onReadyOrCleared() }
            if (isActivityUsable(activity)) {
                runCatching { onUnsupportedOrError(t) }
            }
        }
    }

    fun launchDocumentScanner(
        context: Context,
        launcher: ActivityResultLauncher<IntentSenderRequest>,
        pageLimit: Int,
        galleryImportAllowed: Boolean = true,
        onPreparingStatus: ((String?) -> Unit)? = null,
        onUnsupportedOrError: (Throwable) -> Unit
    ) {
        launchWithModuleInstall(
            context = context,
            pageLimit = pageLimit,
            galleryImportAllowed = galleryImportAllowed,
            onPreparingStatus = onPreparingStatus,
            onUnsupportedOrError = onUnsupportedOrError,
            onIntentSenderReady = { intentSender ->
                launcher.launch(IntentSenderRequest.Builder(intentSender).build())
            }
        )
    }

    /**
     * Google ML Kit ডকুমেন্ট স্ক্যানার চালু করে, যেখানে ডিফল্ট ক্যাপচার মোড ম্যানুয়াল
     * (`CAPTURE_MODE_MANUAL`) থাকে — অর্থাৎ অটো ক্যাপচার বন্ধ থাকে কিন্তু লাইভ কিনারা (edge) শনাক্ত হয়।
     */
    fun launchManualDefaultDocumentScanner(
        context: Context,
        launcher: ActivityResultLauncher<Intent>,
        fallbackIntentSenderLauncher: ActivityResultLauncher<IntentSenderRequest>? = null,
        pageLimit: Int,
        galleryImportAllowed: Boolean = true,
        defaultCaptureMode: Int = GmsDocumentScannerOptions.CAPTURE_MODE_MANUAL,
        onPreparingStatus: ((String?) -> Unit)? = null,
        onUnsupportedOrError: (Throwable) -> Unit
    ) {
        val activity = findActivity(context)
        if (activity == null || !isActivityUsable(activity)) {
            runCatching { onPreparingStatus?.invoke(null) }
            runCatching {
                onUnsupportedOrError(IllegalStateException("Activity context required for document scanner"))
            }
            return
        }
        launchWithModuleInstall(
            context = activity,
            pageLimit = pageLimit,
            galleryImportAllowed = galleryImportAllowed,
            onPreparingStatus = onPreparingStatus,
            onUnsupportedOrError = onUnsupportedOrError,
            onIntentSenderReady = { intentSender ->
                val delegateIntent = buildDelegateScanIntent(
                    context = activity,
                    pageLimit = pageLimit,
                    galleryImportAllowed = galleryImportAllowed,
                    defaultCaptureMode = defaultCaptureMode
                )
                val launchedCustom = runCatching {
                    launcher.launch(delegateIntent)
                }.isSuccess
                if (!launchedCustom) {
                    if (fallbackIntentSenderLauncher != null) {
                        fallbackIntentSenderLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
                    } else {
                        throw IllegalStateException("Failed to launch manual ML Kit document scanner")
                    }
                }
            }
        )
    }

    private fun launchWithModuleInstall(
        context: Context,
        pageLimit: Int,
        galleryImportAllowed: Boolean,
        onPreparingStatus: ((String?) -> Unit)?,
        onUnsupportedOrError: (Throwable) -> Unit,
        onIntentSenderReady: (android.content.IntentSender) -> Unit
    ) {
        val activity = findActivity(context)
        if (activity == null || !isActivityUsable(activity)) {
            runCatching { onPreparingStatus?.invoke(null) }
            runCatching {
                onUnsupportedOrError(IllegalStateException("Activity context required for document scanner"))
            }
            return
        }
        if (!acquireLaunchLock()) {
            return
        }
        val clearStatus = {
            runCatching { onPreparingStatus?.invoke(null) }
            Unit
        }
        runCatching { onPreparingStatus?.invoke("ধাপ ১/৪: Google ML Kit ডকুমেন্ট স্ক্যানার চালু হচ্ছে...") }
        try {
            val scanner = buildScanner(pageLimit, galleryImportAllowed)
            val installClient = ModuleInstall.getClient(activity)
            installClient.areModulesAvailable(scanner)
                .addOnSuccessListener { avail ->
                    try {
                        if (!isActivityUsable(activity)) {
                            releaseLaunchLock()
                            clearStatus()
                            return@addOnSuccessListener
                        }
                        if (avail.areModulesAvailable()) {
                            startScanIntent(
                                activity = activity,
                                scanner = scanner,
                                onIntentSenderReady = onIntentSenderReady,
                                onReadyOrCleared = clearStatus,
                                onUnsupportedOrError = onUnsupportedOrError
                            )
                        } else {
                            runCatching {
                                onPreparingStatus?.invoke("প্রথমবার Google ML Kit ডকুমেন্ট স্ক্যানার ডাউনলোড হচ্ছে...")
                            }
                            runCatching {
                                Toast.makeText(
                                    activity,
                                    "প্রথমবার স্মার্ট ডকুমেন্ট স্ক্যানার প্রস্তুত হচ্ছে...",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            val settled = AtomicBoolean(false)
                            var listenerRef: InstallStatusListener? = null
                            val statusListener = InstallStatusListener { update ->
                                try {
                                    when (update.installState) {
                                        ModuleInstallStatusUpdate.InstallState.STATE_COMPLETED -> {
                                            listenerRef?.let { l -> runCatching { installClient.unregisterListener(l) } }
                                            if (settled.compareAndSet(false, true)) {
                                                startScanIntent(
                                                    activity = activity,
                                                    scanner = scanner,
                                                    onIntentSenderReady = onIntentSenderReady,
                                                    onReadyOrCleared = clearStatus,
                                                    onUnsupportedOrError = onUnsupportedOrError
                                                )
                                            }
                                        }
                                        ModuleInstallStatusUpdate.InstallState.STATE_FAILED,
                                        ModuleInstallStatusUpdate.InstallState.STATE_CANCELED -> {
                                            listenerRef?.let { l -> runCatching { installClient.unregisterListener(l) } }
                                            if (settled.compareAndSet(false, true)) {
                                                releaseLaunchLock()
                                                clearStatus()
                                                if (isActivityUsable(activity)) {
                                                    runCatching {
                                                        onUnsupportedOrError(
                                                            IllegalStateException("ML Kit document scanner install state ${update.installState}")
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } catch (t: Throwable) {
                                    listenerRef?.let { l -> runCatching { installClient.unregisterListener(l) } }
                                    if (settled.compareAndSet(false, true)) {
                                        releaseLaunchLock()
                                        clearStatus()
                                        if (isActivityUsable(activity)) {
                                            runCatching { onUnsupportedOrError(t) }
                                        }
                                    }
                                }
                            }
                            listenerRef = statusListener
                            val req = ModuleInstallRequest.newBuilder()
                                .addApi(scanner)
                                .setListener(statusListener)
                                .build()
                            installClient.installModules(req)
                                .addOnSuccessListener { resp ->
                                    try {
                                        if (resp.areModulesAlreadyInstalled()) {
                                            runCatching { installClient.unregisterListener(statusListener) }
                                            if (settled.compareAndSet(false, true)) {
                                                startScanIntent(
                                                    activity = activity,
                                                    scanner = scanner,
                                                    onIntentSenderReady = onIntentSenderReady,
                                                    onReadyOrCleared = clearStatus,
                                                    onUnsupportedOrError = onUnsupportedOrError
                                                )
                                            }
                                        }
                                    } catch (t: Throwable) {
                                        runCatching { installClient.unregisterListener(statusListener) }
                                        if (settled.compareAndSet(false, true)) {
                                            releaseLaunchLock()
                                            clearStatus()
                                            if (isActivityUsable(activity)) {
                                                runCatching { onUnsupportedOrError(t) }
                                            }
                                        }
                                    }
                                }
                                .addOnFailureListener {
                                    runCatching { installClient.unregisterListener(statusListener) }
                                    if (settled.compareAndSet(false, true)) {
                                        // Try direct intent once before falling back
                                        startScanIntent(
                                            activity = activity,
                                            scanner = scanner,
                                            onIntentSenderReady = onIntentSenderReady,
                                            onReadyOrCleared = clearStatus,
                                            onUnsupportedOrError = onUnsupportedOrError
                                        )
                                    }
                                }
                                .addOnCanceledListener {
                                    runCatching { installClient.unregisterListener(statusListener) }
                                    if (settled.compareAndSet(false, true)) {
                                        releaseLaunchLock()
                                        clearStatus()
                                        if (isActivityUsable(activity)) {
                                            runCatching {
                                                onUnsupportedOrError(IllegalStateException("ML Kit module install canceled"))
                                            }
                                        }
                                    }
                                }
                        }
                    } catch (t: Throwable) {
                        releaseLaunchLock()
                        clearStatus()
                        if (isActivityUsable(activity)) {
                            runCatching { onUnsupportedOrError(t) }
                        }
                    }
                }
                .addOnFailureListener {
                    startScanIntent(
                        activity = activity,
                        scanner = scanner,
                        onIntentSenderReady = onIntentSenderReady,
                        onReadyOrCleared = clearStatus,
                        onUnsupportedOrError = onUnsupportedOrError
                    )
                }
                .addOnCanceledListener {
                    releaseLaunchLock()
                    clearStatus()
                }
        } catch (t: Throwable) {
            releaseLaunchLock()
            clearStatus()
            if (isActivityUsable(activity)) {
                runCatching { onUnsupportedOrError(t) }
            }
        }
    }

    fun extractScannedPageUris(data: Intent?): List<Uri> {
        if (data == null) return emptyList()
        return runCatching {
            val result = GmsDocumentScanningResult.fromActivityResultIntent(data) ?: return emptyList()
            result.pages?.mapNotNull { it.imageUri }.orEmpty()
        }.getOrElse { emptyList() }
    }
}
