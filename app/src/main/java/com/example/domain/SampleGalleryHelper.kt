package com.example.domain

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.R

object SampleGalleryHelper {

    private const val SAMPLE_DISPLAY_NAME = "Contoh_Keripik_Pisang.jpg"
    private const val ALBUM_FOLDER = "SMARTPACK FOOD"

    /**
     * Copies the bundled sample product photo (Keripik Pisang) into the device
     * MediaStore Gallery (Pictures/SMARTPACK FOOD/) on Android 10+ without requiring
     * any broad storage permission. Skips if already present to prevent duplicates.
     */
    fun seedSampleProductToGallery(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return try {
            val resolver = context.contentResolver
            val projection = arrayOf(MediaStore.Images.Media._ID)
            val selection = "${MediaStore.Images.Media.DISPLAY_NAME} = ?"
            val args = arrayOf(SAMPLE_DISPLAY_NAME)
            val alreadyExists = resolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                args,
                null
            )?.use { cursor -> cursor.moveToFirst() } ?: false

            if (alreadyExists) return true

            val bitmap = BitmapFactory.decodeResource(context.resources, R.drawable.sample_keripik_pisang)
                ?: return false

            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, SAMPLE_DISPLAY_NAME)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$ALBUM_FOLDER")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }

            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return false

            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
            }

            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun loadSampleKeripikPisang(context: Context): Bitmap? {
        return try {
            BitmapFactory.decodeResource(context.resources, R.drawable.sample_keripik_pisang)
        } catch (_: Exception) {
            null
        }
    }
}
