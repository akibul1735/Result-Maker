package com.kgps.result.ai

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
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

/**
 * Wrapper around Google ML Kit Document Scanner (`SCANNER_MODE_FULL`, JPEG output, gallery import +
 * multi-page support) with background `ModuleInstall` pre-warming, on-demand module install, and
 * clean Activity fallback handling on devices where Play Services scanner is unsupported.
 */
object MlKitDocumentScannerHelper {

    @Volatile
    private var prewarmStarted = false

    fun findActivity(context: Context): Activity? {
        var current: Context? = context
        while (current is ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return null
    }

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
                    if (!avail.areModulesAvailable()) {
                        val req = ModuleInstallRequest.newBuilder()
                            .addApi(scanner)
                            .build()
                        installClient.installModules(req)
                    }
                }
        }
    }

    private fun startScanIntent(
        activity: Activity,
        scanner: GmsDocumentScanner,
        launcher: ActivityResultLauncher<IntentSenderRequest>,
        onUnsupportedOrError: (Throwable) -> Unit
    ) {
        if (activity.isFinishing || activity.isDestroyed) return
        scanner.getStartScanIntent(activity)
            .addOnSuccessListener { intentSender ->
                runCatching {
                    launcher.launch(IntentSenderRequest.Builder(intentSender).build())
                }.onFailure { err ->
                    onUnsupportedOrError(err)
                }
            }
            .addOnFailureListener { err ->
                onUnsupportedOrError(err)
            }
    }

    fun launchDocumentScanner(
        context: Context,
        launcher: ActivityResultLauncher<IntentSenderRequest>,
        pageLimit: Int,
        galleryImportAllowed: Boolean = true,
        onUnsupportedOrError: (Throwable) -> Unit
    ) {
        val activity = findActivity(context)
        if (activity == null) {
            onUnsupportedOrError(IllegalStateException("Activity context required for document scanner"))
            return
        }
        try {
            val scanner = buildScanner(pageLimit, galleryImportAllowed)
            val installClient = ModuleInstall.getClient(activity)
            installClient.areModulesAvailable(scanner)
                .addOnSuccessListener { avail ->
                    if (avail.areModulesAvailable()) {
                        startScanIntent(activity, scanner, launcher, onUnsupportedOrError)
                    } else {
                        Toast.makeText(
                            activity,
                            "প্রথমবার স্মার্ট ডকুমেন্ট স্ক্যানার প্রস্তুত হচ্ছে...",
                            Toast.LENGTH_SHORT
                        ).show()
                        var listener: InstallStatusListener? = null
                        val statusListener = InstallStatusListener { update ->
                            when (update.installState) {
                                ModuleInstallStatusUpdate.InstallState.STATE_COMPLETED -> {
                                    listener?.let { installClient.unregisterListener(it) }
                                    startScanIntent(activity, scanner, launcher, onUnsupportedOrError)
                                }
                                ModuleInstallStatusUpdate.InstallState.STATE_FAILED,
                                ModuleInstallStatusUpdate.InstallState.STATE_CANCELED -> {
                                    listener?.let { installClient.unregisterListener(it) }
                                    onUnsupportedOrError(
                                        IllegalStateException("ML Kit document scanner install state ${update.installState}")
                                    )
                                }
                            }
                        }
                        listener = statusListener
                        val req = ModuleInstallRequest.newBuilder()
                            .addApi(scanner)
                            .setListener(statusListener)
                            .build()
                        installClient.installModules(req)
                            .addOnSuccessListener { resp ->
                                if (resp.areModulesAlreadyInstalled()) {
                                    installClient.unregisterListener(statusListener)
                                    startScanIntent(activity, scanner, launcher, onUnsupportedOrError)
                                }
                            }
                            .addOnFailureListener { err ->
                                installClient.unregisterListener(statusListener)
                                // Try direct intent once before falling back
                                startScanIntent(activity, scanner, launcher, onUnsupportedOrError)
                            }
                    }
                }
                .addOnFailureListener {
                    startScanIntent(activity, scanner, launcher, onUnsupportedOrError)
                }
        } catch (t: Throwable) {
            onUnsupportedOrError(t)
        }
    }

    fun extractScannedPageUris(data: Intent?): List<Uri> {
        if (data == null) return emptyList()
        val result = GmsDocumentScanningResult.fromActivityResultIntent(data) ?: return emptyList()
        return result.pages?.mapNotNull { it.imageUri } ?: emptyList()
    }
}
