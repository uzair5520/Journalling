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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.key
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.AnnotationCodec
import com.example.model.AnnotationColor
import com.example.model.AnnotationGeometry
import com.example.model.AnnotationHistory
import com.example.model.AnnotationMark
import com.example.model.AnnotationPreset
import com.example.model.AnnotationPresets
import com.example.model.MAX_TRADE_PHOTOS_PER_CATEGORY
import com.example.model.MAX_TRADE_PHOTOS_PER_TRADE
import com.example.model.TradePhoto
import com.example.model.TradePhotoCategory
import com.example.model.TradePhotoSlotGroup
import com.example.model.TradePhotoValidation
import com.example.model.TradeSessionClassifier
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChartDocumentationSectionContent(
  photos: List<TradePhoto>,
  isProcessingPhoto: Boolean,
  formResetKey: Any = 0,
  onAddPhotos: (TradePhotoCategory, List<Uri>, String) -> Unit,
  onReplacePhoto: (String, Uri) -> Unit,
  onDeletePhoto: (String) -> Unit,
  onUpdateDescription: (String, String) -> Unit,
  onPickPhotoTime: (TradePhoto) -> Unit,
  onShowMessage: (Int) -> Unit,
  onExternalAppFlowStarting: () -> Unit,
  onCancelExternalAppFlow: () -> Unit,
  vpFieldValues: Map<String, String> = emptyMap(),
  onSaveAnnotations: (String, String) -> Unit = { _, _ -> },
  onUpdateVpField: (String, String) -> Unit = { _, _ -> },
) {
  var pendingAddCategoryName by rememberSaveable { mutableStateOf<String?>(null) }
  var pendingAddCustomLabel by rememberSaveable { mutableStateOf("") }
  var pendingReplacePhotoId by rememberSaveable { mutableStateOf<String?>(null) }
  var viewerPhotoId by rememberSaveable { mutableStateOf<String?>(null) }
  var emptyCategoriesExpanded by rememberSaveable(formResetKey) { mutableStateOf(false) }
  var showCustomCategoryDialog by rememberSaveable(formResetKey) { mutableStateOf(false) }
  var customCategoryInput by rememberSaveable(formResetKey) { mutableStateOf("") }

  val singleAddLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    val category = pendingAddCategoryName?.let { TradePhotoCategory.fromWire(it) }
    val customLabel = pendingAddCustomLabel
    pendingAddCategoryName = null
    pendingAddCustomLabel = ""
    if (uri != null && category != null) {
      onAddPhotos(category, listOf(uri), customLabel)
    }
  }

  val multiAddLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickMultipleVisualMedia(MAX_TRADE_PHOTOS_PER_CATEGORY),
  ) { uris ->
    val category = pendingAddCategoryName?.let { TradePhotoCategory.fromWire(it) }
    val customLabel = pendingAddCustomLabel
    pendingAddCategoryName = null
    pendingAddCustomLabel = ""
    if (uris.isNotEmpty() && category != null) {
      onAddPhotos(category, uris, customLabel)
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

  val launchAddForCategory: (TradePhotoCategory, String) -> Unit = { category, rawCustomLabel ->
    val customLabel = TradePhotoCategory.normalizeCustomLabel(category, rawCustomLabel)
    val remaining = TradePhotoValidation.remainingSlotsForCategory(
      existingActivePhotos = photos,
      category = category,
      customLabel = customLabel,
    )
    when {
      photos.size >= MAX_TRADE_PHOTOS_PER_TRADE -> onShowMessage(R.string.trade_photos_limit_total)
      remaining <= 0 -> onShowMessage(R.string.trade_photos_limit_category)
      remaining == 1 -> {
        pendingAddCategoryName = category.name
        pendingAddCustomLabel = customLabel
        try {
          onExternalAppFlowStarting()
          singleAddLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
          )
        } catch (_: ActivityNotFoundException) {
          onCancelExternalAppFlow()
          pendingAddCategoryName = null
          pendingAddCustomLabel = ""
          onShowMessage(R.string.trade_photos_picker_unavailable)
        }
      }
      else -> {
        pendingAddCategoryName = category.name
        pendingAddCustomLabel = customLabel
        try {
          onExternalAppFlowStarting()
          multiAddLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
          )
        } catch (_: ActivityNotFoundException) {
          onCancelExternalAppFlow()
          pendingAddCategoryName = null
          pendingAddCustomLabel = ""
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

  val (filledGroups, emptyCategories) = remember(photos) {
    TradePhotoValidation.buildDisplayGroups(photos)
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

    filledGroups.forEach { group ->
      val groupKey = if (group.category == TradePhotoCategory.CUSTOM) {
        "CUSTOM|${group.customLabel.trim().lowercase()}"
      } else {
        group.category.name
      }
      key(groupKey) {
        val canAdd = !group.category.isLegacy &&
          group.photos.size < MAX_TRADE_PHOTOS_PER_CATEGORY &&
          photos.size < MAX_TRADE_PHOTOS_PER_TRADE &&
          !isProcessingPhoto

        TradePhotoCategorySlotCard(
          group = group,
          canAdd = canAdd,
          isProcessing = isProcessingPhoto,
          formResetKey = formResetKey,
          onAddClick = { launchAddForCategory(group.category, group.customLabel) },
          onOpenViewer = { photoId -> viewerPhotoId = photoId },
          onReplaceClick = launchReplaceForPhoto,
          onDeleteClick = onDeletePhoto,
          onUpdateDescription = onUpdateDescription,
          onPickPhotoTime = onPickPhotoTime,
        )
      }
    }

    EmptyCategoriesCompactRow(
      emptyCategories = emptyCategories,
      expanded = emptyCategoriesExpanded,
      canAddMorePhotos = photos.size < MAX_TRADE_PHOTOS_PER_TRADE && !isProcessingPhoto,
      onToggleExpanded = { emptyCategoriesExpanded = !emptyCategoriesExpanded },
      onSelectEmptyCategory = { category -> launchAddForCategory(category, "") },
      onAddCustomCategory = {
        if (photos.size >= MAX_TRADE_PHOTOS_PER_TRADE) {
          onShowMessage(R.string.trade_photos_limit_total)
        } else {
          customCategoryInput = ""
          showCustomCategoryDialog = true
        }
      },
    )
  }

  if (showCustomCategoryDialog) {
    val trimmedLabel = customCategoryInput.trim()
    val exceedsMaxLength = customCategoryInput.length > 48
    AlertDialog(
      onDismissRequest = { showCustomCategoryDialog = false },
      title = { Text(text = stringResource(R.string.trade_photo_custom_dialog_title)) },
      text = {
        OutlinedTextField(
          value = customCategoryInput,
          onValueChange = { customCategoryInput = it },
          label = { Text(text = stringResource(R.string.trade_photo_custom_dialog_label)) },
          placeholder = { Text(text = stringResource(R.string.trade_photo_custom_dialog_hint)) },
          isError = exceedsMaxLength,
          supportingText = if (exceedsMaxLength) {
            {
              Text(
                text = stringResource(R.string.trade_photo_custom_dialog_max_length),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          } else {
            null
          },
          singleLine = true,
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("trade_photo_custom_category_input"),
        )
      },
      confirmButton = {
        TextButton(
          enabled = trimmedLabel.isNotEmpty() && !exceedsMaxLength && !isProcessingPhoto,
          onClick = {
            showCustomCategoryDialog = false
            customCategoryInput = ""
            launchAddForCategory(TradePhotoCategory.CUSTOM, trimmedLabel)
          },
          modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag("trade_photo_custom_category_confirm"),
        ) {
          Text(text = stringResource(R.string.trade_photo_custom_dialog_confirm))
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showCustomCategoryDialog = false },
          modifier = Modifier.defaultMinSize(minHeight = 48.dp),
        ) {
          Text(text = stringResource(R.string.action_cancel))
        }
      },
    )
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
      allTradePhotos = photos,
      vpFieldValues = vpFieldValues,
      onSaveAnnotations = { json ->
        onSaveAnnotations(activeViewerPhoto.id, json)
      },
      onUpdateVpField = onUpdateVpField,
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyCategoriesCompactRow(
  emptyCategories: List<TradePhotoCategory>,
  expanded: Boolean,
  canAddMorePhotos: Boolean,
  onToggleExpanded: () -> Unit,
  onSelectEmptyCategory: (TradePhotoCategory) -> Unit,
  onAddCustomCategory: () -> Unit,
) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("trade_photo_empty_categories_card"),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      FlowRow(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
      ) {
        if (emptyCategories.isNotEmpty()) {
          Row(
            modifier = Modifier
              .defaultMinSize(minHeight = 48.dp)
              .clip(MaterialTheme.shapes.small)
              .clickable(onClick = onToggleExpanded)
              .padding(horizontal = 8.dp, vertical = 8.dp)
              .testTag("trade_photo_empty_categories_toggle"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.AddPhotoAlternate,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = stringResource(R.string.trade_photos_empty_row_label, emptyCategories.size),
              style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Icon(
              imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
              contentDescription = stringResource(
                if (expanded) {
                  R.string.trade_photos_empty_row_collapse_cd
                } else {
                  R.string.trade_photos_empty_row_expand_cd
                },
              ),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
          }
        } else {
          Box(
            modifier = Modifier
              .defaultMinSize(minHeight = 48.dp)
              .padding(horizontal = 8.dp),
            contentAlignment = Alignment.CenterStart,
          ) {
            Text(
              text = stringResource(R.string.trade_photos_all_standard_filled),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        TextButton(
          onClick = onAddCustomCategory,
          enabled = canAddMorePhotos,
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
          modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag("trade_photo_add_custom_category_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Add,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = stringResource(R.string.trade_photo_add_custom_category),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      if (expanded && emptyCategories.isNotEmpty()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        FlowRow(
          modifier = Modifier
            .fillMaxWidth()
            .padding(10.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          emptyCategories.forEach { category ->
            Surface(
              modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(enabled = canAddMorePhotos) { onSelectEmptyCategory(category) }
                .testTag("trade_photo_empty_chip_${category.name.lowercase()}"),
              color = MaterialTheme.colorScheme.surfaceContainer,
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Add,
                  contentDescription = null,
                  tint = if (canAddMorePhotos) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                  },
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = stringResource(category.labelRes),
                  style = MaterialTheme.typography.labelLarge,
                  color = if (canAddMorePhotos) {
                    MaterialTheme.colorScheme.onSurface
                  } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                  },
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TradePhotoCategorySlotCard(
  group: TradePhotoSlotGroup,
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
  val category = group.category
  val slotPhotos = group.photos
  val slotTitle = tradePhotoCategoryLabel(category = category, customLabel = group.customLabel)
  val tagSuffix = if (category == TradePhotoCategory.CUSTOM) {
    val cleanTag = group.customLabel.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
    if (cleanTag.isNotEmpty()) "custom_$cleanTag" else "custom"
  } else {
    category.name.lowercase()
  }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("trade_photo_slot_$tagSuffix"),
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
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = slotTitle,
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.weight(1f, fill = false),
            )
            if (category == TradePhotoCategory.CUSTOM) {
              Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(6.dp),
              ) {
                Text(
                  text = stringResource(R.string.trade_photo_custom_badge),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            } else if (category.isLegacy) {
              Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                shape = RoundedCornerShape(6.dp),
              ) {
                Text(
                  text = stringResource(R.string.trade_photo_legacy_badge),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            }
          }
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

        if (!category.isLegacy) {
          Spacer(modifier = Modifier.width(8.dp))

          OutlinedButton(
            onClick = onAddClick,
            enabled = canAdd && !isProcessing,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier
              .defaultMinSize(minHeight = 48.dp)
              .testTag("trade_photo_add_$tagSuffix"),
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
      }

      if (slotPhotos.isNotEmpty()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          slotPhotos.forEach { photo ->
            key(photo.id) {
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
          val marks = remember(photo.annotations) { AnnotationCodec.decode(photo.annotations) }
          val aspect = rememberImageAspectRatio(photo.filePath, photo.updatedAt)
          PhotoThumbnail(
            photoId = photo.id,
            filePath = photo.filePath,
            updatedAt = photo.updatedAt,
            thumbnailSize = 88.dp,
            contentDescription = stringResource(R.string.trade_photo_open_viewer_cd),
            modifier = Modifier.fillMaxSize(),
          )
          if (marks.isNotEmpty()) {
            AnnotationOverlayCanvas(
              marks = marks,
              imageAspectRatio = aspect,
              cropToFill = true,
              compact = true,
              modifier = Modifier.fillMaxSize(),
            )
            AnnotatedThumbnailBadge(
              modifier = Modifier
                .align(Alignment.TopStart)
                .padding(4.dp)
                .testTag("trade_photo_annotated_badge_${photo.id}"),
            )
          }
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
internal fun ZoomableTradePhotoDialog(
  photo: TradePhoto,
  onDismiss: () -> Unit,
  onReplace: (() -> Unit)? = null,
  onDelete: (() -> Unit)? = null,
  allTradePhotos: List<TradePhoto> = emptyList(),
  vpFieldValues: Map<String, String> = emptyMap(),
  onSaveAnnotations: ((String) -> Unit)? = null,
  onUpdateVpField: ((fieldKey: String, value: String) -> Unit)? = null,
) {
  val context = LocalContext.current
  val imageRequest = remember(photo.filePath, photo.updatedAt, context) {
    ImageRequest.Builder(context)
      .data(File(photo.filePath))
      .memoryCacheKey("trade_photo_full|${photo.id}|${photo.updatedAt}")
      .build()
  }
  val imageAspectRatio = rememberImageAspectRatio(photo.filePath, photo.updatedAt)

  var scale by remember(photo.id) { mutableFloatStateOf(1f) }
  var offset by remember(photo.id) { mutableStateOf(Offset.Zero) }
  var containerSize by remember { mutableStateOf(IntSize.Zero) }

  var isAnnotating by rememberSaveable(photo.id) { mutableStateOf(false) }
  var selectedTool by rememberSaveable(photo.id) { mutableStateOf(AnnotatorTool.HORIZONTAL_LINE) }
  var selectedColor by rememberSaveable(photo.id) { mutableStateOf(AnnotationColor.YELLOW) }
  var selectedPresetId by rememberSaveable(photo.id) { mutableStateOf<String?>(null) }
  val categoryPresets = remember(photo.category) { AnnotationPresets.forCategory(photo.category) }
  val selectedPreset = remember(categoryPresets, selectedPresetId) {
    categoryPresets.firstOrNull { it.id == selectedPresetId }
  }

  var history by remember(photo.id) {
    mutableStateOf(AnnotationHistory(current = AnnotationCodec.decode(photo.annotations)))
  }
  var previewMark by remember(photo.id) { mutableStateOf<AnnotationMark?>(null) }
  var pendingPrompt by remember(photo.id) { mutableStateOf<PendingMarkPrompt?>(null) }
  var pendingVpOverwrite by remember(photo.id) { mutableStateOf<PendingVpOverwrite?>(null) }

  var showBeforeAfterPicker by rememberSaveable(photo.id) { mutableStateOf(false) }
  var comparePhotoId by rememberSaveable(photo.id) { mutableStateOf<String?>(null) }

  val compareCandidates = remember(allTradePhotos, photo.id) {
    allTradePhotos.filter { !it.isDeleted && it.id != photo.id }
  }
  val supportsBeforeAfter = remember(photo.category) {
    AnnotationPresets.supportsBeforeAfter(photo.category)
  }

  fun commitAnnotations(nextMarks: List<AnnotationMark>) {
    history = history.push(nextMarks)
    onSaveAnnotations?.invoke(AnnotationCodec.encode(nextMarks))
  }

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

  val vpLabelMap = mapOf(
    AnnotationPresets.VP_POC_KEY to stringResource(R.string.annotation_vp_field_poc),
    AnnotationPresets.VP_VAH_KEY to stringResource(R.string.annotation_vp_field_vah),
    AnnotationPresets.VP_VAL_KEY to stringResource(R.string.annotation_vp_field_val),
    AnnotationPresets.VP_NAKED_POC_KEY to stringResource(R.string.annotation_vp_field_naked_poc),
  )

  fun applyVpFieldIfNeeded(preset: AnnotationPreset?, price: String?) {
    val fieldKey = preset?.vpFieldKey ?: return
    val cleanPrice = price?.trim()?.ifEmpty { null } ?: return
    if (photo.category != TradePhotoCategory.VOLUME_PROFILE || onUpdateVpField == null) return
    val existing = vpFieldValues[fieldKey]?.trim().orEmpty()
    if (existing.isEmpty() || existing == cleanPrice) {
      onUpdateVpField(fieldKey, cleanPrice)
    } else {
      pendingVpOverwrite = PendingVpOverwrite(
        fieldKey = fieldKey,
        fieldLabel = vpLabelMap[fieldKey] ?: preset.label,
        existingValue = existing,
        newValue = cleanPrice,
      )
    }
  }

  val comparePhoto = remember(compareCandidates, comparePhotoId) {
    comparePhotoId?.let { id -> compareCandidates.firstOrNull { it.id == id } }
  }

  if (comparePhoto != null) {
    BeforeAfterComparisonDialog(
      initialLeft = comparePhoto,
      initialRight = photo.copy(annotations = AnnotationCodec.encode(history.current)),
      onChangeComparison = {
        comparePhotoId = null
        showBeforeAfterPicker = true
      },
      onDismiss = { comparePhotoId = null },
    )
    return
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
          .pointerInput(photo.id, isAnnotating, selectedTool, selectedColor, selectedPresetId, imageAspectRatio, history.current) {
            if (isAnnotating && onSaveAnnotations != null) {
              detectAnnotateGestures(
                activeTool = { selectedTool },
                activeColor = { selectedColor },
                activePreset = { selectedPreset },
                toNorm = { pt ->
                  screenToNormalizedImagePoint(
                    screenPoint = pt,
                    containerSize = containerSize,
                    scale = scale,
                    offset = offset,
                    imageAspectRatio = imageAspectRatio,
                  )
                },
                currentScale = { scale },
                onTransform = { zoom, pan ->
                  val nextScale = (scale * zoom).coerceIn(1f, 5f)
                  val nextOffset = if (nextScale <= 1f) {
                    Offset.Zero
                  } else {
                    clampOffset(offset + pan, nextScale)
                  }
                  scale = nextScale
                  offset = nextOffset
                },
                onPreviewChange = { previewMark = it },
                onEraseAt = { norm, tolerance ->
                  val hitIndex = AnnotationGeometry.findHitIndex(history.current, norm.x, norm.y, tolerance)
                  if (hitIndex >= 0) {
                    val next = history.current.toMutableList().apply { removeAt(hitIndex) }
                    commitAnnotations(next)
                  }
                },
                onMarkCompleted = { mark, preset ->
                  if (preset != null || mark.type == com.example.model.AnnotationType.TEXT) {
                    pendingPrompt = PendingMarkPrompt(mark = mark, preset = preset)
                  } else {
                    commitAnnotations(history.current + mark)
                  }
                },
              )
            } else {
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
          }
          .pointerInput(photo.id, isAnnotating) {
            if (!isAnnotating) {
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
            }
          },
      ) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
              scaleX = scale
              scaleY = scale
              translationX = offset.x
              translationY = offset.y
            },
        ) {
          AsyncImage(
            model = imageRequest,
            contentDescription = stringResource(R.string.trade_photo_viewer_image_cd),
            contentScale = ContentScale.Fit,
            modifier = Modifier
              .fillMaxSize()
              .testTag("trade_photo_fullscreen_image"),
          )
          AnnotationOverlayCanvas(
            marks = history.current,
            imageAspectRatio = imageAspectRatio,
            cropToFill = false,
            compact = false,
            previewMark = previewMark,
            modifier = Modifier.fillMaxSize(),
          )
        }

        // Top bar
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.TopCenter)
            .background(Color.Black.copy(alpha = 0.65f))
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = tradePhotoCategoryLabel(
                category = photo.category,
                customLabel = photo.customLabel,
              ),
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

          if (onSaveAnnotations != null) {
            TextButton(
              onClick = {
                isAnnotating = !isAnnotating
                if (!isAnnotating) {
                  previewMark = null
                  selectedPresetId = null
                }
              },
              modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .testTag("trade_photo_annotate_toggle_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Edit,
                contentDescription = null,
                tint = if (isAnnotating) Color(0xFFFACC15) else Color.White,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = stringResource(
                  if (isAnnotating) R.string.trade_photo_annotate_done else R.string.trade_photo_annotate_button,
                ),
                color = if (isAnnotating) Color(0xFFFACC15) else Color.White,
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

        // Bottom controls
        if (isAnnotating && onSaveAnnotations != null) {
          AnnotateBottomToolbar(
            category = photo.category,
            selectedTool = selectedTool,
            selectedColor = selectedColor,
            selectedPreset = selectedPreset,
            canUndo = history.canUndo,
            canRedo = history.canRedo,
            onSelectPreset = { preset ->
              selectedPresetId = preset?.id
              if (preset != null) {
                selectedColor = preset.defaultColor
                selectedTool = AnnotatorTool.fromMarkType(preset.type)
              }
            },
            onSelectTool = { tool ->
              selectedPresetId = null
              selectedTool = tool
            },
            onSelectColor = { color -> selectedColor = color },
            onUndo = {
              history = history.undo()
              onSaveAnnotations(AnnotationCodec.encode(history.current))
            },
            onRedo = {
              history = history.redo()
              onSaveAnnotations(AnnotationCodec.encode(history.current))
            },
            modifier = Modifier.align(Alignment.BottomCenter),
          )
        } else {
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
                modifier = Modifier.weight(1f),
              )
              Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (supportsBeforeAfter) {
                  TextButton(
                    onClick = { showBeforeAfterPicker = true },
                    modifier = Modifier
                      .defaultMinSize(minHeight = 48.dp)
                      .testTag("trade_photo_before_after_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.Compare,
                      contentDescription = null,
                      tint = Color.White,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = stringResource(R.string.trade_photo_before_after_button),
                      color = Color.White,
                    )
                  }
                }
                if (onReplace != null) {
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
                }
                if (onDelete != null) {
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
  }

  pendingPrompt?.let { prompt ->
    AnnotationMarkPromptDialog(
      prompt = prompt,
      onDismiss = { pendingPrompt = null },
      onConfirm = { price, noteText ->
        val finalMark = prompt.mark.copy(
          price = price ?: prompt.mark.price,
          text = noteText ?: prompt.mark.text,
          label = prompt.preset?.label ?: prompt.mark.label,
        ).normalized()
        commitAnnotations(history.current + finalMark)
        applyVpFieldIfNeeded(prompt.preset, price)
        pendingPrompt = null
      },
    )
  }

  pendingVpOverwrite?.let { overwrite ->
    VpFieldOverwriteConfirmDialog(
      overwrite = overwrite,
      onConfirmOverwrite = {
        onUpdateVpField?.invoke(overwrite.fieldKey, overwrite.newValue)
        pendingVpOverwrite = null
      },
      onKeepExisting = { pendingVpOverwrite = null },
    )
  }

  if (showBeforeAfterPicker) {
    BeforeAfterPickerDialog(
      candidates = compareCandidates,
      onSelect = { chosen ->
        showBeforeAfterPicker = false
        comparePhotoId = chosen.id
      },
      onDismiss = { showBeforeAfterPicker = false },
    )
  }
}

@Composable
private fun tradePhotoCategoryLabel(
  category: TradePhotoCategory,
  customLabel: String,
): String = if (category == TradePhotoCategory.CUSTOM) {
  customLabel.trim().ifBlank { stringResource(R.string.trade_photo_cat_custom_fallback) }
} else {
  stringResource(category.labelRes)
}

internal fun formatTradePhotoTimePkt(epochMillis: Long): String {
  val date = TradeSessionClassifier.formatKarachiDate(epochMillis)
  val parts = TradeSessionClassifier.toKarachiParts(epochMillis)
  val time = TradeSessionClassifier.formatMinuteOfDay((parts.hour * 60) + parts.minute)
  return "$date · $time PKT"
}
