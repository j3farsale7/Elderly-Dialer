package com.example.elderlydialer.util

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Turns any picked/captured image into a small square JPEG that the Contacts provider accepts.
 *
 * Why: a camera photo is often 3–8 MB. Writing it straight into the Contacts provider goes over
 * the ~1 MB Binder limit and fails silently, and camera photos also come rotated (EXIF).
 * ImageDecoder applies EXIF rotation for us; we then center-crop to a square and downscale.
 */
object ContactPhotoProcessor {

    /** Android's own display-photo size is 720px; larger gains nothing. */
    private const val TARGET_SIZE_PX = 720

    /** Stay far below the Binder transaction limit. */
    private const val MAX_BYTES = 400 * 1024

    fun process(contentResolver: ContentResolver, uri: Uri): ByteArray {
        val source = ImageDecoder.createSource(contentResolver, uri)

        val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val width = info.size.width
            val height = info.size.height
            // Decode just big enough that the *short* side is ~TARGET_SIZE_PX (saves memory on huge photos).
            val scale = min(1f, TARGET_SIZE_PX.toFloat() / min(width, height).coerceAtLeast(1))
            decoder.setTargetSize(
                max(1, (width * scale).roundToInt()),
                max(1, (height * scale).roundToInt())
            )
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }

        val square = centerCropSquare(decoded)
        val scaled = if (square.width > TARGET_SIZE_PX) {
            Bitmap.createScaledBitmap(square, TARGET_SIZE_PX, TARGET_SIZE_PX, true)
        } else {
            square
        }

        var quality = 90
        var bytes: ByteArray
        do {
            bytes = ByteArrayOutputStream().use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                out.toByteArray()
            }
            quality -= 10
        } while (bytes.size > MAX_BYTES && quality >= 40)

        if (scaled !== square) scaled.recycle()
        if (square !== decoded) square.recycle()
        decoded.recycle()

        return bytes
    }

    private fun centerCropSquare(bitmap: Bitmap): Bitmap {
        val size = min(bitmap.width, bitmap.height)
        if (bitmap.width == bitmap.height) return bitmap
        val x = (bitmap.width - size) / 2
        val y = (bitmap.height - size) / 2
        return Bitmap.createBitmap(bitmap, x, y, size, size)
    }
}
