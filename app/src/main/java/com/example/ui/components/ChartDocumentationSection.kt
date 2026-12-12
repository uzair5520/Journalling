package com.example.ui.components

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.MAX_TRADE_PHOTOS_PER_CATEGORY
import com.example.model.MAX_TRADE_PHOTOS_PER_TRADE
import com.example.model.TradePhoto
import com.example.model.TradePhotoCategory
import com.example.model.TradePhotoValidation
import com.example.model.TradeSessionClassifier
import java.io.File

@Composable
fun ChartDocumentationSectionContent(
  photos: List<TradePhoto>,
  isProcessingPhoto: Boolean,
  formResetKey: Any = 0,
  onAddPhotos: (TradePhotoCategory, List<Uri>) -> Unit,
  onReplacePhoto: (String, Uri) -> Unit,
  onDeletePhoto: (String) -> Unit,
  onUpdateDescription: (String, String) -> Unit,
  onPickPhotoTime: (TradePhoto) -> Unit,
  onShowMessage: (Int) -> Unit,
  onExternalAppFlowStarting: () -> Unit,
  onCancelExternalAppFlow: () -> Unit,
) {
  var pendingAddCategoryName by rememberSaveable { mutableStateOf<String?>(null) }
  var pendingReplacePhotoId by rememberSaveable { mutableStateOf<String?>(null) }
  var viewerPhotoId by rememberSaveable { mutableStateOf<String?>(null) }

  val singleAddLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    val category = pendingAddCategoryName?.let { TradePhotoCategory.fromWire(it) }
    pendingAddCategoryName = null
    if (uri != null && category != null) {
      onAddPhotos(category, listOf(uri))
    }
  }

  val multiAddLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickMultipleVisualMedia(MAX_TRADE_PHOTOS_PER_CATEGORY),
  ) { uris ->
    val category = pendingAddCategoryName?.let { TradePhotoCategory.fromWire(it) }
    pendingAddCategoryName = null
    if (uris.isNotEmpty() && category != null) {
      onAddPhotos(category, uris)
    }
  }

  val replaceLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    val photoId = pendingReplacePhotoId
    pendingReplacePhotoId = null
    if (uri != null && photoId != null) {
      onReplacePhoto(photoId, uri)
    }
  }

  val launchAddForCategory: (TradePhotoCategory) -> Unit = { category ->
    val remaining = TradePhotoValidation.remainingSlotsForCategory(photos, category)
    when {
      photos.size >= MAX_TRADE_PHOTOS_PER_TRADE -> onShowMessage(R.string.trade_photos_limit_total)
      remaining <= 0 -> onShowMessage(R.string.trade_photos_limit_category)
      remaining == 1 -> {
        pendingAddCategoryName = category.name
        try {
          onExternalAppFlowStarting()
          singleAddLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
          )
        } catch (_: ActivityNotFoundException) {
          onCancelExternalAppFlow()
          pendingAddCategoryName = null
          onShowMessage(R.string.trade_photos_picker_unavailable)
        }
      }
      else -> {
        pendingAddCategoryName = category.name
        try {
          onExternalAppFlowStarting()
          multiAddLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
          )
        } catch (_: ActivityNotFoundException) {
          onCancelExternalAppFlow()
          pendingAddCategoryName = null
          onShowMessage(R.string.trade_photos_picker_unavailable)
        }
      }
    }
  }

  val launchReplaceForPhoto: (String) -> Unit = { photoId ->
    pendingReplacePhotoId = photoId
    try {
      onExternalAppFlowStarting()
      replaceLauncher.launch(
        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
      )
    } catch (_: ActivityNotFoundException) {
      onCancelExternalAppFlow()
      pendingReplacePhotoId = null
      onShowMessage(R.string.trade_photos_picker_unavailable)
    }
  }

  val photosByCategory = remember(photos) {
    photos.groupBy { it.category }
  }

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = stringResource(
          R.string.trade_photos_total_counter,
          photos.size,
          MAX_TRADE_PHOTOS_PER_TRADE,
        ),
        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (isProcessingPhoto) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
          )
          Text(
            text = stringResource(R.string.trade_photos_processing),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }

    TradePhotoCategory.entries.forEach { category ->
      val categoryPhotos = photosByCategory[category].orEmpty()
      val canAdd = categoryPhotos.size < MAX_TRADE_PHOTOS_PER_CATEGORY &&
        photos.size < MAX_TRADE_PHOTOS_PER_TRADE &&
        !isProcessingPhoto

      TradePhotoCategorySlotCard(
        category = category,
        slotPhotos = categoryPhotos,
        canAdd = canAdd,
        isProcessing = isProcessingPhoto,
        formResetKey = formResetKey,
        onAddClick = { launchAddForCategory(category) },
        onOpenViewer = { photoId -> viewerPhotoId = photoId },
        onReplaceClick = launchReplaceForPhoto,
        onDeleteClick = onDeletePhoto,
        onUpdateDescription = onUpdateDescription,
        onPickPhotoTime = onPickPhotoTime,
      )
    }
  }

  val activeViewerPhoto = remember(photos, viewerPhotoId) {
    viewerPhotoId?.let { id -> photos.firstOrNull { it.id == id } }
  }
  if (activeViewerPhoto != null) {
    ZoomableTradePhotoDialog(
      photo = activeViewerPhoto,
      onDismiss = { viewerPhotoId = null },
      onReplace = {
        launchReplaceForPhoto(activeViewerPhoto.id)
      },
      onDelete = {
        viewerPhotoId = null
        onDeletePhoto(activeViewerPhoto.id)
      },
    )
  }
}

@Composable
private fun TradePhotoCategorySlotCard(
  category: TradePhotoCategory,
  slotPhotos: List<TradePhoto>,
  canAdd: Boolean,
  isProcessing: Boolean,
  formResetKey: Any,
  onAddClick: () -> Unit,
  onOpenViewer: (String) -> Unit,
  onReplaceClick: (String) -> Unit,
  onDeleteClick: (String) -> Unit,
  onUpdateDescription: (String, String) -> Unit,
  onPickPhotoTime: (TradePhoto) -> Unit,
) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("trade_photo_slot_${category.name.lowercase()}"),
    color = MaterialTheme.colorScheme.surfaceContainer,
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = "${category.slotNumber} · ${stringResource(category.labelRes)}",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = stringResource(
              R.string.trade_photos_slot_counter,
              slotPhotos.size,
              MAX_TRADE_PHOTOS_PER_CATEGORY,
            ),
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Spacer(modifier = Modifier.width(8.dp))

        OutlinedButton(
          onClick = onAddClick,
          enabled = canAdd && !isProcessing,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag("trade_photo_add_${category.name.lowercase()}"),
        ) {
          Icon(
            imageVector = Icons.Outlined.AddPhotoAlternate,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(text = stringResource(R.string.trade_photos_add_button))
        }
      }

      if (slotPhotos.isNotEmpty()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          slotPhotos.forEach { photo ->
            TradePhotoItemCard(
              photo = photo,
              formResetKey = formResetKey,
              onOpenViewer = { onOpenViewer(photo.id) },
              onReplace = { onReplaceClick(photo.id) },
              onDelete = { onDeleteClick(photo.id) },
              onUpdateDescription = { desc -> onUpdateDescription(photo.id, desc) },
              onPickTime = { onPickPhotoTime(photo) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun TradePhotoItemCard(
  photo: TradePhoto,
  formResetKey: Any,
  onOpenViewer: () -> Unit,
  onReplace: () -> Unit,
  onDelete: () -> Unit,
  onUpdateDescription: (String) -> Unit,
  onPickTime: () -> Unit,
) {
  val formattedTime = remember(photo.takenTimeMillis) {
    formatTradePhotoTimePkt(photo.takenTimeMillis)
  }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("trade_photo_item_${photo.id}"),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = MaterialTheme.shapes.small,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
      ) {
        Box(
          modifier = Modifier
            .size(88.dp)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onOpenViewer)
            .testTag("trade_photo_thumb_${photo.id}"),
        ) {
          PhotoThumbnail(
            photoId = photo.id,
            filePath = photo.filePath,
            updatedAt = photo.updatedAt,
            thumbnailSize = 88.dp,
            contentDescription = stringResource(R.string.trade_photo_open_viewer_cd),
            modifier = Modifier.fillMaxSize(),
          )
          Box(
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .padding(4.dp)
              .size(24.dp)
              .clip(CircleShape)
              .background(Color.Black.copy(alpha = 0.65f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Outlined.ZoomIn,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(14.dp),
            )
          }
        }

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(8.dp))
              .clickable(onClick = onPickTime)
              .testTag("trade_photo_time_${photo.id}"),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(8.dp),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.Schedule,
                contentDescription = stringResource(R.string.trade_photo_edit_time_cd),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = formattedTime,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            TextButton(
              onClick = onReplace,
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .testTag("trade_photo_replace_${photo.id}"),
            ) {
              Icon(
                imageVector = Icons.Outlined.SwapHoriz,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(text = stringResource(R.string.trade_photo_replace_button))
            }

            IconButton(
              onClick = onDelete,
              modifier = Modifier
                .size(48.dp)
                .testTag("trade_photo_delete_${photo.id}"),
            ) {
              Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = stringResource(R.string.trade_photo_delete_cd),
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        }
      }

      DebouncedOutlinedTextField(
        value = photo.description.orEmpty(),
        onCommit = onUpdateDescription,
        resetKey = formResetKey,
        label = { Text(text = stringResource(R.string.trade_photo_description_label)) },
        placeholder = { Text(text = stringResource(R.string.trade_photo_description_hint)) },
        maxLines = 3,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("trade_photo_desc_${photo.id}"),
      )
    }
  }
}

@Composable
private fun ZoomableTradePhotoDialog(
  photo: TradePhoto,
  onDismiss: () -> Unit,
  onReplace: () -> Unit,
  onDelete: () -> Unit,
) {
  val context = LocalContext.current
  val imageRequest = remember(photo.filePath, photo.updatedAt, context) {
    ImageRequest.Builder(context)
      .data(File(photo.filePath))
      .memoryCacheKey("trade_photo_full|${photo.id}|${photo.updatedAt}")
      .build()
  }

  var scale by remember(photo.id, photo.updatedAt) { mutableFloatStateOf(1f) }
  var offset by remember(photo.id, photo.updatedAt) { mutableStateOf(Offset.Zero) }
  var containerSize by remember { mutableStateOf(IntSize.Zero) }

  fun clampOffset(raw: Offset, currentScale: Float): Offset {
    if (currentScale <= 1f || containerSize.width == 0 || containerSize.height == 0) {
      return Offset.Zero
    }
    val maxX = (containerSize.width * (currentScale - 1f)) / 2f
    val maxY = (containerSize.height * (currentScale - 1f)) / 2f
    return Offset(
      x = raw.x.coerceIn(-maxX, maxX),
      y = raw.y.coerceIn(-maxY, maxY),
    )
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier.fillMaxSize(),
      color = Color.Black,
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .clipToBounds()
          .onSizeChanged { containerSize = it }
          .pointerInput(photo.id, photo.updatedAt) {
            detectTapGestures(
              onDoubleTap = {
                if (scale > 1.2f) {
                  scale = 1f
                  offset = Offset.Zero
                } else {
                  scale = 2.5f
                }
              },
            )
          }
          .pointerInput(photo.id, photo.updatedAt) {
            detectTransformGestures { _, pan, zoom, _ ->
              val nextScale = (scale * zoom).coerceIn(1f, 5f)
              val nextOffset = if (nextScale <= 1f) {
                Offset.Zero
              } else {
                clampOffset(offset + pan, nextScale)
              }
              scale = nextScale
              offset = nextOffset
            }
          },
      ) {
        AsyncImage(
          model = imageRequest,
          contentDescription = stringResource(R.string.trade_photo_viewer_image_cd),
          contentScale = ContentScale.Fit,
          modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
              scaleX = scale
              scaleY = scale
              translationX = offset.x
              translationY = offset.y
            }
            .testTag("trade_photo_fullscreen_image"),
        )

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.TopCenter)
            .background(Color.Black.copy(alpha = 0.55f))
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "${photo.category.slotNumber} · ${stringResource(photo.category.labelRes)}",
              style = MaterialTheme.typography.titleSmall,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = formatTradePhotoTimePkt(photo.takenTimeMillis),
              style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
              color = Color.White.copy(alpha = 0.8f),
            )
          }

          if (scale > 1.05f) {
            TextButton(
              onClick = {
                scale = 1f
                offset = Offset.Zero
              },
              modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .testTag("trade_photo_reset_zoom_button"),
            ) {
              Text(
                text = stringResource(R.string.trade_photo_reset_zoom),
                color = Color.White,
              )
            }
          }

          IconButton(
            onClick = onDismiss,
            modifier = Modifier
              .size(48.dp)
              .testTag("close_trade_photo_viewer_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Close,
              contentDescription = stringResource(R.string.photos_close_preview_cd),
              tint = Color.White,
            )
          }
        }

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.BottomCenter)
            .background(Color.Black.copy(alpha = 0.65f))
            .padding(horizontal = 16.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          val desc = photo.description?.trim()
          if (!desc.isNullOrEmpty()) {
            Text(
              text = desc,
              style = MaterialTheme.typography.bodySmall,
              color = Color.White,
              maxLines = 3,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.trade_photo_pinch_hint),
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.7f),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              TextButton(
                onClick = onReplace,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
              ) {
                Icon(
                  imageVector = Icons.Outlined.SwapHoriz,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = stringResource(R.string.trade_photo_replace_button),
                  color = Color.White,
                )
              }
              TextButton(
                onClick = onDelete,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
              ) {
                Icon(
                  imageVector = Icons.Outlined.DeleteOutline,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.errorContainer,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = stringResource(R.string.action_delete),
                  color = MaterialTheme.colorScheme.errorContainer,
                )
              }
            }
          }
        }
      }
    }
  }
}

private fun formatTradePhotoTimePkt(epochMillis: Long): String {
  val date = TradeSessionClassifier.formatKarachiDate(epochMillis)
  val parts = TradeSessionClassifier.toKarachiParts(epochMillis)
  val time = TradeSessionClassifier.formatMinuteOfDay((parts.hour * 60) + parts.minute)
  return "$date · $time PKT"
}
