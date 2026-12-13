package com.roadwatch.nativeapp.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.InputStream
import kotlin.math.max

object ImageUtils {
    /**
     * Compresses an image from a URI and encodes it to a Base64 string.
     * Matches the web app's strategy: max 800x600, quality 0.3 (30%).
     */
    fun compressToBase64(context: Context, uri: Uri): String? {
        return try {
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            val originalBitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()

            if (originalBitmap == null) return null

            // Scale down matching web constraints (max 800px width/height for simplicity)
            val maxWidth = 800
            val maxHeight = 600
            
            val widthRatio = originalBitmap.width.toFloat() / maxWidth
            val heightRatio = originalBitmap.height.toFloat() / maxHeight
            val maxRatio = max(widthRatio, heightRatio)

            val scaledBitmap = if (maxRatio > 1) {
                Bitmap.createScaledBitmap(
                    originalBitmap,
                    (originalBitmap.width / maxRatio).toInt(),
                    (originalBitmap.height / maxRatio).toInt(),
                    true
                )
            } else {
                originalBitmap
            }

            val outputStream = ByteArrayOutputStream()
            // Compress to JPEG with 30% quality (matching web quality 0.3)
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 30, outputStream)
            val byteArray = outputStream.toByteArray()

            val base64Prefix = "data:image/jpeg;base64,"
            val base64Data = Base64.encodeToString(byteArray, Base64.NO_WRAP)
            
            base64Prefix + base64Data
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
