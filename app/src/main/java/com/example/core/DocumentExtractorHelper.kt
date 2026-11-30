package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max

data class ExtractedCurriculumDocument(
    val fileName: String,
    val rawText: String,
    val pageBitmaps: List<Bitmap>
)

object DocumentExtractorHelper {

    suspend fun extractFromUri(context: Context, uri: Uri): ExtractedCurriculumDocument =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val mime = resolver.getType(uri)?.lowercase().orEmpty()
            var displayName = "Document"
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        cursor.getString(idx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                    }
                }
            }

            val isPdf = mime.contains("pdf") || displayName.lowercase().endsWith(".pdf")
            if (isPdf) {
                val pages = mutableListOf<Bitmap>()
                resolver.openFileDescriptor(uri, "r")?.use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        val count = minOf(renderer.pageCount, 3)
                        for (i in 0 until count) {
                            renderer.openPage(i).use { page ->
                                val maxDim = 1024
                                val scale = maxDim.toFloat() / max(page.width, page.height).coerceAtLeast(1)
                                val w = (page.width * scale).toInt().coerceIn(200, maxDim)
                                val h = (page.height * scale).toInt().coerceIn(200, maxDim)
                                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                val canvas = Canvas(bmp)
                                canvas.drawColor(Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                pages += bmp
                            }
                        }
                    }
                }
                if (pages.isEmpty()) {
                    throw IllegalStateException("Could not read pages from selected PDF.")
                }
                ExtractedCurriculumDocument(
                    fileName = displayName,
                    rawText = "",
                    pageBitmaps = pages
                )
            } else {
                val text = resolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { reader ->
                    val buffer = CharArray(24_000)
                    val read = reader.read(buffer)
                    if (read > 0) String(buffer, 0, read) else ""
                }.orEmpty().trim()
                if (text.isBlank()) {
                    throw IllegalStateException("Selected text file is empty.")
                }
                ExtractedCurriculumDocument(
                    fileName = displayName,
                    rawText = text,
                    pageBitmaps = emptyList()
                )
            }
        }
}
