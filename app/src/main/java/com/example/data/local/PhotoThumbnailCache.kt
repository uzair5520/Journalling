package com.example.data.local

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

object PhotoThumbnailCache {
  private val maxCacheKb: Int = run {
    val maxMemKb = (Runtime.getRuntime().maxMemory() / 1024L).toInt()
    (maxMemKb / 8).coerceIn(8 * 1024, 32 * 1024)
  }

  private val cache = object : LruCache<String, ImageBitmap>(maxCacheKb) {
    override fun sizeOf(key: String, value: ImageBitmap): Int {
      val bytes = value.width.toLong() * value.height.toLong() * 4L
      return (bytes / 1024L).toInt().coerceAtLeast(1)
    }
  }

  fun buildKey(photoId: String, updatedAt: Long, maxDimPx: Int): String =
    "$photoId|$updatedAt|$maxDimPx"

  fun getCached(key: String): ImageBitmap? = cache.get(key)

  suspend fun loadThumbnail(
    filePath: String,
    cacheKey: String,
    maxDimPx: Int,
  ): ImageBitmap? = withContext(Dispatchers.IO) {
    cache.get(cacheKey)?.let { return@withContext it }

    val decoded = decodeDownsampled(filePath = filePath, maxDimPx = maxDimPx)
      ?: return@withContext null
    val imageBitmap = decoded.asImageBitmap()
    cache.put(cacheKey, imageBitmap)
    imageBitmap
  }

  private fun decodeDownsampled(filePath: String, maxDimPx: Int): Bitmap? {
    val file = File(filePath)
    if (!file.exists() || file.length() <= 0L) return null

    return runCatching {
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeFile(filePath, bounds)
      if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

      val sampleSize = calculateInSampleSize(
        width = bounds.outWidth,
        height = bounds.outHeight,
        maxDim = maxDimPx,
      )
      val decodeOpts = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.RGB_565
      }
      val sampled = BitmapFactory.decodeFile(filePath, decodeOpts) ?: return@runCatching null

      val orientation = runCatching {
        ExifInterface(filePath).getAttributeInt(
          ExifInterface.TAG_ORIENTATION,
          ExifInterface.ORIENTATION_NORMAL,
        )
      }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

      val oriented = applyExifOrientation(sampled, orientation)
      if (oriented !== sampled) {
        sampled.recycle()
      }

      val scaled = scaleDownIfNeeded(oriented, maxDimPx)
      if (scaled !== oriented) {
        oriented.recycle()
      }
      scaled
    }.getOrNull()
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
}
