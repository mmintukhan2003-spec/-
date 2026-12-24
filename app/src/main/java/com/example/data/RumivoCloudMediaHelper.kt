package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.storage.storage
import com.google.firebase.storage.storageMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

/**
 * Compresses user-selected images and uploads them to Firebase Cloud Storage so that
 * Profile DPs, Room DPs, Moments photos, and VIP chat images are visible across all devices.
 * Safely falls back to the local URI if the Storage bucket is offline or not yet activated.
 */
object RumivoCloudMediaHelper {
    private const val TAG = "RumivoCloudMedia"
    private const val MAX_DIM_PX = 720
    private const val JPEG_QUALITY = 82
    private const val MAX_GIF_BYTES = 6 * 1024 * 1024 // 6 MB cap

    data class UploadOutcome(
        val url: String,
        val uploadedToCloud: Boolean,
        val errorNote: String? = null
    )

    suspend fun uploadImageOrFallback(
        context: Context,
        rawUriString: String,
        storagePath: String,
        isAnimatedGif: Boolean = false
    ): UploadOutcome = withContext(Dispatchers.IO) {
        val trimmed = rawUriString.trim()
        if (trimmed.isBlank()) {
            return@withContext UploadOutcome(url = "", uploadedToCloud = false)
        }
        if (trimmed.startsWith("https://", ignoreCase = true) || trimmed.startsWith("http://", ignoreCase = true)) {
            return@withContext UploadOutcome(url = trimmed.take(600), uploadedToCloud = true)
        }

        val uri = runCatching { Uri.parse(trimmed) }.getOrNull()
            ?: return@withContext UploadOutcome(url = trimmed.take(600), uploadedToCloud = false, errorNote = "Invalid URI")

        try {
            val bytes: ByteArray
            val contentType: String
            if (isAnimatedGif) {
                val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw IllegalStateException("Cannot read selected GIF.")
                if (raw.size > MAX_GIF_BYTES) {
                    throw IllegalStateException("GIF is larger than 6 MB.")
                }
                bytes = raw
                contentType = "image/gif"
            } else {
                bytes = compressToJpeg(context, uri)
                contentType = "image/jpeg"
            }

            val ref = Firebase.storage.reference.child(storagePath)
            val meta = storageMetadata { this.contentType = contentType }
            ref.putBytes(bytes, meta).await()
            val downloadUrl = ref.downloadUrl.await().toString().take(600)
            UploadOutcome(url = downloadUrl, uploadedToCloud = true)
        } catch (e: Exception) {
            Log.w(TAG, "Cloud Storage upload fallback for $storagePath: ${e.message}")
            UploadOutcome(
                url = trimmed.take(600),
                uploadedToCloud = false,
                errorNote = e.localizedMessage
            )
        }
    }

    private fun compressToJpeg(context: Context, uri: Uri): ByteArray {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        }
        var sampleSize = 1
        val maxSource = max(boundsOpts.outWidth, boundsOpts.outHeight)
        while (maxSource / sampleSize > MAX_DIM_PX * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: throw IllegalStateException("Cannot decode selected image.")

        val maxSide = max(decoded.width, decoded.height)
        val scaled = if (maxSide > MAX_DIM_PX) {
            val ratio = MAX_DIM_PX.toFloat() / maxSide.toFloat()
            val w = (decoded.width * ratio).toInt().coerceAtLeast(1)
            val h = (decoded.height * ratio).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(decoded, w, h, true).also {
                if (it != decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
        scaled.recycle()
        return out.toByteArray()
    }
}
