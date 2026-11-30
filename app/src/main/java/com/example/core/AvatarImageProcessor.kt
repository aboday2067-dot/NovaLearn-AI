package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream
import kotlin.math.max

private const val MAX_AVATAR_BYTES = 5 * 1024 * 1024L // 5 MB limit per spec
private val ALLOWED_MIME_TYPES = setOf("image/jpeg", "image/jpg", "image/png", "image/webp")

sealed interface AvatarProcessResult {
    data class Success(val dataUri: String) : AvatarProcessResult
    data class Error(val messageEn: String, val messageAr: String) : AvatarProcessResult
}

object AvatarImageProcessor {

    fun processPickedImage(context: Context, uri: Uri): AvatarProcessResult {
        return try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri)?.lowercase()
            if (mimeType != null && mimeType !in ALLOWED_MIME_TYPES) {
                return AvatarProcessResult.Error(
                    messageEn = "Unsupported format. Please choose JPEG, PNG, or WebP.",
                    messageAr = "صيغة غير مدعومة. يرجى اختيار صورة JPEG أو PNG أو WebP."
                )
            }

            var fileSize = -1L
            resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0) fileSize = cursor.getLong(idx)
                }
            }
            if (fileSize > MAX_AVATAR_BYTES) {
                return AvatarProcessResult.Error(
                    messageEn = "Image exceeds the 5 MB size limit.",
                    messageAr = "حجم الصورة يتجاوز الحد الأقصى المسموح (5 ميجابايت)."
                )
            }

            val rawBytes = resolver.openInputStream(uri)?.use { stream ->
                val buffer = ByteArrayOutputStream()
                val chunk = ByteArray(8192)
                var total = 0L
                while (true) {
                    val read = stream.read(chunk)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_AVATAR_BYTES) {
                        return AvatarProcessResult.Error(
                            messageEn = "Image exceeds the 5 MB size limit.",
                            messageAr = "حجم الصورة يتجاوز الحد الأقصى المسموح (5 ميجابايت)."
                        )
                    }
                    buffer.write(chunk, 0, read)
                }
                buffer.toByteArray()
            } ?: return AvatarProcessResult.Error(
                messageEn = "Could not read selected image.",
                messageAr = "تعذر قراءة الصورة المختارة."
            )

            // Decode bounds first to downsample safely
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return AvatarProcessResult.Error(
                    messageEn = "Invalid or corrupted image file.",
                    messageAr = "ملف الصورة غير صالح."
                )
            }

            var sampleSize = 1
            val targetDim = 256
            while (bounds.outWidth / sampleSize > targetDim * 2 && bounds.outHeight / sampleSize > targetDim * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                ?: return AvatarProcessResult.Error(
                    messageEn = "Failed to decode image.",
                    messageAr = "تعذر معالجة الصورة."
                )

            // Center-crop square and scale to 256x256
            val side = minOf(decoded.width, decoded.height)
            val xOff = max(0, (decoded.width - side) / 2)
            val yOff = max(0, (decoded.height - side) / 2)
            val cropped = Bitmap.createBitmap(decoded, xOff, yOff, side, side)
            val scaled = Bitmap.createScaledBitmap(cropped, targetDim, targetDim, true)
            if (cropped !== decoded) decoded.recycle()
            if (scaled !== cropped) cropped.recycle()

            val out = ByteArrayOutputStream()
            var quality = 82
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            while (out.size() > 85_000 && quality > 40) {
                out.reset()
                quality -= 12
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            }
            scaled.recycle()

            val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            AvatarProcessResult.Success("data:image/jpeg;base64,$encoded")
        } catch (e: Exception) {
            AvatarProcessResult.Error(
                messageEn = e.localizedMessage ?: "Failed to process image.",
                messageAr = "حدث خطأ أثناء معالجة الصورة."
            )
        }
    }

    fun processChatPhoto(context: Context, uri: Uri): AvatarProcessResult {
        return try {
            val resolver = context.contentResolver
            val rawBytes = resolver.openInputStream(uri)?.use { stream ->
                val buffer = ByteArrayOutputStream()
                val chunk = ByteArray(8192)
                var total = 0L
                while (true) {
                    val read = stream.read(chunk)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_AVATAR_BYTES) {
                        return AvatarProcessResult.Error(
                            messageEn = "Photo exceeds the 5 MB size limit.",
                            messageAr = "حجم الصورة يتجاوز الحد الأقصى المسموح (5 ميجابايت)."
                        )
                    }
                    buffer.write(chunk, 0, read)
                }
                buffer.toByteArray()
            } ?: return AvatarProcessResult.Error(
                messageEn = "Could not read selected photo.",
                messageAr = "تعذر قراءة الصورة المختارة."
            )

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return AvatarProcessResult.Error(
                    messageEn = "Invalid image file.",
                    messageAr = "ملف الصورة غير صالح."
                )
            }

            val maxDim = 800
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxDim * 2 || bounds.outHeight / sampleSize > maxDim * 2) {
                sampleSize *= 2
            }
            val decoded = BitmapFactory.decodeByteArray(
                rawBytes,
                0,
                rawBytes.size,
                BitmapFactory.Options().apply { inSampleSize = sampleSize }
            ) ?: return AvatarProcessResult.Error(
                messageEn = "Failed to decode photo.",
                messageAr = "تعذر فك ترميز الصورة."
            )

            val scaleRatio = maxDim.toFloat() / max(decoded.width, decoded.height).coerceAtLeast(1)
            val scaled = if (scaleRatio < 1f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    max(1, (decoded.width * scaleRatio).toInt()),
                    max(1, (decoded.height * scaleRatio).toInt()),
                    true
                ).also { if (it !== decoded) decoded.recycle() }
            } else {
                decoded
            }

            val out = ByteArrayOutputStream()
            var quality = 78
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            while (out.size() > 95_000 && quality > 30) {
                out.reset()
                quality -= 12
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            }
            scaled.recycle()

            val dataUri = "data:image/jpeg;base64,${Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)}"
            if (dataUri.length > 138_000) {
                return AvatarProcessResult.Error(
                    messageEn = "Image too complex to compress cleanly.",
                    messageAr = "الصورة كبيرة جداً بعد الضغط، اختر صورة أبسط."
                )
            }
            AvatarProcessResult.Success(dataUri)
        } catch (e: Exception) {
            AvatarProcessResult.Error(
                messageEn = e.localizedMessage ?: "Failed to process photo.",
                messageAr = "حدث خطأ أثناء معالجة الصورة."
            )
        }
    }

    fun decodeAvatarBitmap(dataUri: String?): ImageBitmap? {
        if (dataUri.isNullOrBlank()) return null
        return try {
            val base64Part = dataUri.substringAfter("base64,", dataUri)
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }
}
