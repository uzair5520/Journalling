package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.example.data.local.PhotoThumbnailCache
import com.example.model.JournalPhoto
import kotlin.math.roundToInt

@Composable
fun PhotoThumbnail(
  photo: JournalPhoto,
  thumbnailSize: Dp,
  contentDescription: String?,
  modifier: Modifier = Modifier,
) {
  PhotoThumbnail(
    photoId = photo.id,
    filePath = photo.filePath,
    updatedAt = photo.updatedAt,
    thumbnailSize = thumbnailSize,
    contentDescription = contentDescription,
    modifier = modifier,
  )
}

@Composable
fun PhotoThumbnail(
  photoId: String,
  filePath: String,
  updatedAt: Long,
  thumbnailSize: Dp,
  contentDescription: String?,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  val targetMaxPx = remember(thumbnailSize, density.density) {
    with(density) { (thumbnailSize.toPx() * 1.25f).roundToInt() }.coerceIn(96, 360)
  }
  val cacheKey = remember(photoId, updatedAt, targetMaxPx) {
    PhotoThumbnailCache.buildKey(photoId, updatedAt, targetMaxPx)
  }

  var bitmap by remember(cacheKey) {
    mutableStateOf(PhotoThumbnailCache.getCached(cacheKey))
  }

  LaunchedEffect(filePath, cacheKey, targetMaxPx) {
    if (bitmap == null) {
      bitmap = PhotoThumbnailCache.loadThumbnail(
        filePath = filePath,
        cacheKey = cacheKey,
        maxDimPx = targetMaxPx,
      )
    }
  }

  val loadedBitmap = bitmap
  if (loadedBitmap != null) {
    Image(
      bitmap = loadedBitmap,
      contentDescription = contentDescription,
      contentScale = ContentScale.Crop,
      modifier = modifier,
    )
  } else {
    Box(
      modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
    )
  }
}
