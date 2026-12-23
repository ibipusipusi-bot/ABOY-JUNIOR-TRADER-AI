package com.example.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.InputStream
import kotlin.math.max

data class ExtractedDocumentResult(
    val extractedText: String,
    val pageCount: Int,
    val previewBitmaps: List<Bitmap>,
    val note: String
)

class OcrService(private val context: Context) {
    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun recognizeBitmap(bitmap: Bitmap): String = withContext(Dispatchers.IO) {
        val image = InputImage.fromBitmap(bitmap, 0)
        val result = recognizer.process(image).await()
        result.text.trim()
    }

    suspend fun decodeScaledBitmap(uri: Uri, maxDimension: Int = 1280): Bitmap? = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val largest = max(bounds.outWidth, bounds.outHeight)
        var sampleSize = 1
        while (largest / sampleSize > maxDimension) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        resolver.openInputStream(uri)?.use { stream: InputStream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    }

    fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    fun cropCenter(bitmap: Bitmap, insetFraction: Float = 0.08f): Bitmap {
        val x = (bitmap.width * insetFraction).toInt().coerceAtLeast(0)
        val y = (bitmap.height * insetFraction).toInt().coerceAtLeast(0)
        val w = (bitmap.width - 2 * x).coerceAtLeast(1)
        val h = (bitmap.height - 2 * y).coerceAtLeast(1)
        return Bitmap.createBitmap(bitmap, x, y, w, h)
    }

    suspend fun extractFromPdf(uri: Uri, maxPages: Int = 4): ExtractedDocumentResult = withContext(Dispatchers.IO) {
        val pfd: ParcelFileDescriptor = context.contentResolver.openFileDescriptor(uri, "r")
            ?: throw IllegalStateException("Unable to open PDF document.")
        pfd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                val totalPages = renderer.pageCount
                val pagesToProcess = totalPages.coerceAtMost(maxPages)
                val bitmaps = mutableListOf<Bitmap>()
                val sb = StringBuilder()
                for (i in 0 until pagesToProcess) {
                    renderer.openPage(i).use { page ->
                        val scale = 2
                        val width = (page.width * scale).coerceAtMost(1400)
                        val height = (page.height * scale).coerceAtMost(1980)
                        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(android.graphics.Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmaps.add(bmp)
                        val pageText = try {
                            recognizeBitmap(bmp)
                        } catch (_: Exception) {
                            ""
                        }
                        if (pageText.isNotBlank()) {
                            sb.append("--- Page ${i + 1} ---\n").append(pageText).append("\n\n")
                        }
                    }
                }
                val note = if (totalPages > maxPages) {
                    "Processed first $pagesToProcess of $totalPages pages on-device. OCR may omit dense tables or handwriting."
                } else {
                    "Processed $totalPages page(s) via on-device ML Kit OCR. Always verify extracted figures against the original document."
                }
                ExtractedDocumentResult(
                    extractedText = sb.toString().trim(),
                    pageCount = totalPages,
                    previewBitmaps = bitmaps,
                    note = note
                )
            }
        }
    }
}
