package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

class PhotoStorageManager(private val context: Context) {
  private val photosDir: File
    get() = File(context.filesDir, "journal_photos").apply { mkdirs() }

  private val tempCameraDir: File
    get() = File(context.cacheDir, "camera_temp").apply { mkdirs() }

  fun localPhotoFile(photoId: String): File = File(photosDir, "$photoId.jpg")

  fun localPhotoPath(photoId: String): String = localPhotoFile(photoId).absolutePath

  fun hasLocalPhoto(path: String): Boolean {
    val file = File(path)
    return file.exists() && file.length() > 0L
  }

  suspend fun writeStreamToPhoto(photoId: String, inputStream: InputStream): String =
    withContext(Dispatchers.IO) {
      val destFile = localPhotoFile(photoId)
      val tempFile = File(photosDir, "$photoId.tmp")
      try {
        FileOutputStream(tempFile).use { output ->
          inputStream.copyTo(output)
          output.fd.sync()
        }
        if (destFile.exists()) {
          destFile.delete()
        }
        if (!tempFile.renameTo(destFile)) {
          tempFile.copyTo(destFile, overwrite = true)
          tempFile.delete()
        }
        destFile.absolutePath
      } catch (e: Exception) {
        runCatching { tempFile.delete() }
        throw e
      }
    }

  fun createTempCameraCapture(): Pair<File, Uri> {
    val tempFile = File(tempCameraDir, "capture_${UUID.randomUUID()}.jpg")
    val uri = FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      tempFile,
    )
    return tempFile to uri
  }

  suspend fun saveResizedPhoto(sourceUri: Uri, photoId: String): String = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    val boundsStream = resolver.openInputStream(sourceUri)
      ?: throw IllegalArgumentException("Cannot open photo stream")
    boundsStream.use { stream ->
      BitmapFactory.decodeStream(stream, null, bounds)
    }

    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
      throw IllegalArgumentException("Invalid image dimensions")
    }

    val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION)
    val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val sampledBitmap = resolver.openInputStream(sourceUri)?.use { stream ->
      BitmapFactory.decodeStream(stream, null, decodeOptions)
    } ?: throw IllegalArgumentException("Cannot decode photo")

    val orientation = runCatching {
      resolver.openInputStream(sourceUri)?.use { stream ->
        ExifInterface(stream).getAttributeInt(
          ExifInterface.TAG_ORIENTATION,
          ExifInterface.ORIENTATION_NORMAL,
        )
      }
    }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

    val orientedBitmap = applyExifOrientation(sampledBitmap, orientation)
    if (orientedBitmap !== sampledBitmap) {
      sampledBitmap.recycle()
    }

    val finalBitmap = scaleDownIfNeeded(orientedBitmap, MAX_DIMENSION)
    if (finalBitmap !== orientedBitmap) {
      orientedBitmap.recycle()
    }

    val destFile = localPhotoFile(photoId)
    try {
      FileOutputStream(destFile).use { out ->
        if (!finalBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)) {
          throw IllegalStateException("Failed to compress JPEG")
        }
      }
    } finally {
      finalBitmap.recycle()
    }

    destFile.absolutePath
  }

  suspend fun encodePhotoForCaption(filePath: String): String? = withContext(Dispatchers.IO) {
    val file = File(filePath)
    if (!file.exists() || file.length() == 0L) return@withContext null

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(filePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

    val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, CAPTION_MAX_DIMENSION)
    val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val sampledBitmap = BitmapFactory.decodeFile(filePath, decodeOptions) ?: return@withContext null

    val orientation = runCatching {
      ExifInterface(filePath).getAttributeInt(
        ExifInterface.TAG_ORIENTATION,
        ExifInterface.ORIENTATION_NORMAL,
      )
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    val orientedBitmap = applyExifOrientation(sampledBitmap, orientation)
    if (orientedBitmap !== sampledBitmap) {
      sampledBitmap.recycle()
    }

    val finalBitmap = scaleDownIfNeeded(orientedBitmap, CAPTION_MAX_DIMENSION)
    if (finalBitmap !== orientedBitmap) {
      orientedBitmap.recycle()
    }

    try {
      val stream = ByteArrayOutputStream()
      if (!finalBitmap.compress(Bitmap.CompressFormat.JPEG, CAPTION_JPEG_QUALITY, stream)) {
        return@withContext null
      }
      var bytes = stream.toByteArray()
      if (bytes.size > CAPTION_TARGET_MAX_BYTES) {
        stream.reset()
        if (!finalBitmap.compress(Bitmap.CompressFormat.JPEG, CAPTION_FALLBACK_QUALITY, stream)) {
          return@withContext null
        }
        bytes = stream.toByteArray()
      }
      if (bytes.isEmpty() || bytes.size > CAPTION_HARD_MAX_BYTES) {
        return@withContext null
      }
      Base64.encodeToString(bytes, Base64.NO_WRAP)
    } finally {
      finalBitmap.recycle()
    }
  }

  fun deleteFileQuietly(pathOrFile: File?) {
    runCatching { pathOrFile?.delete() }
  }

  fun deletePathQuietly(path: String) {
    runCatching { File(path).delete() }
  }

  private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
    var inSampleSize = 1
    var currentMax = max(width, height)
    while (currentMax / 2 >= maxDim) {
      inSampleSize *= 2
      currentMax /= 2
    }
    return inSampleSize
  }

  private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
      ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
      ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
      ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
      ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
      ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
      ExifInterface.ORIENTATION_TRANSPOSE -> {
        matrix.postRotate(90f)
        matrix.postScale(-1f, 1f)
      }
      ExifInterface.ORIENTATION_TRANSVERSE -> {
        matrix.postRotate(270f)
        matrix.postScale(-1f, 1f)
      }
      else -> return bitmap
    }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
  }

  private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
    val largest = max(bitmap.width, bitmap.height)
    if (largest <= maxDim) return bitmap
    val ratio = maxDim.toFloat() / largest.toFloat()
    val targetWidth = max(1, (bitmap.width * ratio).roundToInt())
    val targetHeight = max(1, (bitmap.height * ratio).roundToInt())
    return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
  }

  private companion object {
    const val MAX_DIMENSION = 1600
    const val JPEG_QUALITY = 85
    const val CAPTION_MAX_DIMENSION = 1024
    const val CAPTION_JPEG_QUALITY = 80
    const val CAPTION_FALLBACK_QUALITY = 65
    const val CAPTION_TARGET_MAX_BYTES = 500 * 1024
    const val CAPTION_HARD_MAX_BYTES = 1024 * 1024
  }
}
