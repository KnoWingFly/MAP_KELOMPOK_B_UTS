package com.example.map_kelompok_b_uts.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/*================================== Image Processor ==================================*/

/** Utility for processing images before API calls (grayscale conversion) */
object ImageProcessor {

    fun processImageForApi(context: Context, uri: Uri): File? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val originalBitmap = BitmapFactory.decodeStream(inputStream)
            inputStream.close()

            val grayscaleBitmap = convertToGrayscale(originalBitmap)

            val storageDir = File(context.cacheDir, "processed_images").apply { mkdirs() }
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val outputFile = File(storageDir, "PROCESSED_${timeStamp}.jpg")

            FileOutputStream(outputFile).use { out ->
                grayscaleBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }

            originalBitmap.recycle()
            grayscaleBitmap.recycle()

            outputFile
        } catch (e: Exception) {
            null
        }
    }

    private fun convertToGrayscale(source: Bitmap): Bitmap {
        val width = source.width
        val height = source.height

        val grayscaleBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(grayscaleBitmap)

        val paint = Paint()
        val colorMatrix = ColorMatrix()
        colorMatrix.setSaturation(0f)
        paint.colorFilter = ColorMatrixColorFilter(colorMatrix)

        canvas.drawBitmap(source, 0f, 0f, paint)

        return grayscaleBitmap
    }
}
