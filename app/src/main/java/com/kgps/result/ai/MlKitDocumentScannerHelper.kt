package com.kgps.result.ai

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.google.android.gms.common.moduleinstall.InstallStatusListener
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import com.google.android.gms.common.moduleinstall.ModuleInstallStatusUpdate
import com.google.mlkit.vision.documentscanner.GmsDocumentScanner
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Wrapper around Google ML Kit Document Scanner (`SCANNER_MODE_FULL`, JPEG output, gallery import +
 * multi-page support) with background `ModuleInstall` pre-warming, single-flight module install,
 * and clean Activity fallback handling on devices where Play Services scanner is unsupported.
 */
object MlKitDocumentScannerHelper {

    private const val LAUNCH_LOCK_TIMEOUT_MS = 20_000L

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
        launcher: ActivityResultLauncher<IntentSenderRequest>,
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
                        launcher.launch(IntentSenderRequest.Builder(intentSender).build())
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
                                launcher = launcher,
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
                                                    launcher = launcher,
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
                                                    launcher = launcher,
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
                                            launcher = launcher,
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
                        launcher = launcher,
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
