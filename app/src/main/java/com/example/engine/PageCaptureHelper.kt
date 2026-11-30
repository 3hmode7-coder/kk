package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Environment
import android.print.PrintAttributes
import android.print.PrintManager
import android.provider.MediaStore
import android.webkit.WebView
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Zero-permission utilities for WebView screenshot capture (MediaStore),
 * Save Page as PDF (Android PrintManager), and QR Code scanning (Google Code Scanner).
 */
object PageCaptureHelper {

    fun captureWebViewBitmap(webView: WebView): Bitmap? {
        val width = webView.width
        val height = webView.height
        if (width <= 0 || height <= 0) return null
        return runCatching {
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.translate(-webView.scrollX.toFloat(), -webView.scrollY.toFloat())
            webView.draw(canvas)
            bitmap
        }.getOrNull()
    }

    suspend fun saveScreenshotBitmap(
        context: Context,
        bitmap: Bitmap,
        pageTitle: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val safeTitle = pageTitle
                .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                .take(24)
                .trim('_')
                .ifBlank { "page" }
            val fileName = "Vulpis_${safeTitle}_$timestamp.png"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/VulpisDev")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create MediaStore entry")
                try {
                    resolver.openOutputStream(uri)?.use { out ->
                        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                            error("PNG compression failed")
                        }
                    } ?: error("Could not open output stream")
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                } catch (e: Exception) {
                    resolver.delete(uri, null, null)
                    throw e
                }
            } else {
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                    ?: context.filesDir
                val targetDir = File(dir, "VulpisDev").apply { mkdirs() }
                val file = File(targetDir, fileName)
                FileOutputStream(file).use { out ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                        error("PNG compression failed")
                    }
                }
            }
            fileName
        }.also {
            bitmap.recycle()
        }
    }

    fun printWebViewToPdf(context: Context, webView: WebView, pageTitle: String): Boolean {
        return runCatching {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                ?: return false
            val jobName = "Vulpis Dev - ${pageTitle.ifBlank { "WebPage" }}"
            val adapter = webView.createPrintDocumentAdapter(jobName)
            printManager.print(jobName, adapter, PrintAttributes.Builder().build())
            true
        }.getOrDefault(false)
    }

    fun launchQrScanner(
        context: Context,
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        runCatching {
            val options = GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .enableAutoZoom()
                .build()
            val scanner = GmsBarcodeScanning.getClient(context, options)
            scanner.startScan()
                .addOnSuccessListener { barcode ->
                    val rawValue = barcode.rawValue?.trim().orEmpty()
                    if (rawValue.isNotEmpty()) {
                        onResult(rawValue)
                    }
                }
                .addOnFailureListener { error ->
                    onError(error.localizedMessage ?: "QR scanner unavailable")
                }
        }.onFailure { error ->
            onError(error.localizedMessage ?: "QR scanner unavailable")
        }
    }
}
