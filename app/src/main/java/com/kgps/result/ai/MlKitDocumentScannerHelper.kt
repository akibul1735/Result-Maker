package com.kgps.result.ai

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult

/**
 * Wrapper around Google ML Kit Document Scanner (`SCANNER_MODE_FULL`, JPEG output, gallery import +
 * multi-page support) with clean Activity lookup and error callback for graceful fallback to the
 * in-app CameraX / Gallery pipeline on unsupported devices.
 */
object MlKitDocumentScannerHelper {

    fun findActivity(context: Context): Activity? {
        var current: Context? = context
        while (current is ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return null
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
            val options = GmsDocumentScannerOptions.Builder()
                .setGalleryImportAllowed(galleryImportAllowed)
                .setPageLimit(pageLimit.coerceIn(1, 20))
                .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
                .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
                .build()
            val scanner = GmsDocumentScanning.getClient(options)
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
