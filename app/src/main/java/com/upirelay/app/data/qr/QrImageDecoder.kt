package com.upirelay.app.data.qr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Decodes QR codes from image URIs completely offline using ZXing.
 */
class QrImageDecoder {

    suspend fun decodeFromUri(context: Context, imageUri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val bitmap = loadScaledBitmap(context, imageUri)
                    ?: error("Could not read selected image.")
                try {
                    decodeBitmap(bitmap)
                } finally {
                    bitmap.recycle()
                }
            }
        }

    private fun loadScaledBitmap(context: Context, uri: Uri): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }

        val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
        val sampleSize = if (maxDim > 1600) (maxDim / 1000).coerceAtLeast(2) else 1

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    }

    private fun decodeBitmap(bitmap: Bitmap): String {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        val source = RGBLuminanceSource(width, height, pixels)
        val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
        val hints = mapOf(DecodeHintType.TRY_HARDER to true)

        val result = MultiFormatReader().decode(binaryBitmap, hints)
        return result.text
    }
}
