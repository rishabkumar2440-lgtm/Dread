package com.example.data.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

object ImageEncodeUtil {
    private const val MAX_DIMENSION = 640
    private const val MAX_BYTES = 75_000 // stays well within 120KB Firestore rule limit

    suspend fun compressUriToBase64Thumbnail(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                }
                val longest = max(boundsOpts.outWidth, boundsOpts.outHeight)
                var sampleSize = 1
                while (longest / sampleSize > MAX_DIMENSION) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@runCatching null

                val scale = if (max(decoded.width, decoded.height) > MAX_DIMENSION) {
                    MAX_DIMENSION.toFloat() / max(decoded.width, decoded.height).toFloat()
                } else 1f
                val target = if (scale < 1f) {
                    Bitmap.createScaledBitmap(
                        decoded,
                        (decoded.width * scale).toInt().coerceAtLeast(1),
                        (decoded.height * scale).toInt().coerceAtLeast(1),
                        true
                    )
                } else decoded

                var quality = 78
                val out = ByteArrayOutputStream()
                do {
                    out.reset()
                    target.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    quality -= 12
                } while (out.size() > MAX_BYTES && quality >= 25)

                if (target !== decoded) target.recycle()
                decoded.recycle()

                if (out.size() > MAX_BYTES) null
                else Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            }.getOrNull()
        }

    fun decodeThumbnailBitmap(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        return runCatching {
            val clean = base64.substringAfter("base64,", base64)
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }
}
