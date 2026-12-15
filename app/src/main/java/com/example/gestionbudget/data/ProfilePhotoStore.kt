package com.example.gestionbudget.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.min

/**
 * Saves the profile picture inside the app's private folder.
 *
 * Why copy it? The photo picker only lends us the picture temporarily. Copying it means
 * the avatar survives even if the original is deleted from the gallery.
 * We also shrink it: a 12-megapixel photo for a 56dp circle would waste memory.
 */
class ProfilePhotoStore(private val context: Context) {

    val file: File get() = File(context.filesDir, "avatar.jpg")

    suspend fun save(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver

            // 1. Read only the size (no pixels) to decide how much to shrink while decoding.
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= 512 && bounds.outHeight / (sample * 2) >= 512) sample *= 2

            // 2. Decode for real, already shrunk.
            val decoded = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return@runCatching false

            // 3. Phones often store photos sideways + a note saying "rotate me". Apply that note.
            val rotation = resolver.openInputStream(uri)?.use { input ->
                when (ExifInterface(input).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f

            // 4. Crop the center square (avatars are round) and rotate in one step.
            val side = min(decoded.width, decoded.height)
            val matrix = Matrix().apply { postRotate(rotation) }
            val square = Bitmap.createBitmap(
                decoded, (decoded.width - side) / 2, (decoded.height - side) / 2, side, side, matrix, true
            )

            // 5. Save as JPEG at 90% quality.
            file.outputStream().use { square.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            true
        }.getOrDefault(false)
    }

    suspend fun delete() = withContext(Dispatchers.IO) { file.delete() }

    /** Raw JPEG bytes, for uploading (null = no photo). */
    suspend fun readBytes(): ByteArray? = withContext(Dispatchers.IO) { file.takeIf { it.exists() }?.readBytes() }

    /** Saves a photo that was downloaded from the cloud or restored from a saved account. */
    suspend fun writeBytes(bytes: ByteArray) = withContext(Dispatchers.IO) { file.writeBytes(bytes) }
}
