package com.example.ui.components

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.JournalPhoto
import com.example.model.MAX_PHOTOS_PER_ENTRY
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhotoGallerySection(
  photos: List<JournalPhoto>,
  isProcessingPhoto: Boolean,
  showSuggestCaption: Boolean,
  isSuggestingCaption: Boolean,
  onSuggestCaptionForPhoto: (JournalPhoto) -> Unit,
  onAddPhotoUris: (List<Uri>) -> Unit,
  onCreateCameraCapture: () -> Pair<File, Uri>,
  onCameraCaptured: (File, Uri, Boolean) -> Unit,
  onRemovePhoto: (JournalPhoto) -> Unit,
  onShowMessage: (Int) -> Unit,
  onExternalAppFlowStarting: () -> Unit,
  onCancelExternalAppFlow: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var pendingCameraPath by rememberSaveable { mutableStateOf<String?>(null) }
  var pendingCameraUriString by rememberSaveable { mutableStateOf<String?>(null) }
  var previewPhotoId by rememberSaveable { mutableStateOf<String?>(null) }
  var showCaptionPhotoChooser by rememberSaveable { mutableStateOf(false) }
  val previewPhoto = remember(photos, previewPhotoId) {
    previewPhotoId?.let { id -> photos.firstOrNull { it.id == id } }
  }

  val takePictureLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.TakePicture(),
  ) { success ->
    val path = pendingCameraPath
    val uriStr = pendingCameraUriString
    pendingCameraPath = null
    pendingCameraUriString = null
    if (path != null && uriStr != null) {
      onCameraCaptured(File(path), Uri.parse(uriStr), success)
    }
  }

  val launchCamera: () -> Unit = {
    if (photos.size >= MAX_PHOTOS_PER_ENTRY) {
      onShowMessage(R.string.photos_limit_reached)
    } else {
      val (tempFile, tempUri) = onCreateCameraCapture()
      pendingCameraPath = tempFile.absolutePath
      pendingCameraUriString = tempUri.toString()
      try {
        onExternalAppFlowStarting()
        takePictureLauncher.launch(tempUri)
      } catch (_: ActivityNotFoundException) {
        onCancelExternalAppFlow()
        pendingCameraPath = null
        pendingCameraUriString = null
        onCameraCaptured(tempFile, Uri.EMPTY, false)
        onShowMessage(R.string.photos_camera_unavailable)
      }
    }
  }

  val cameraPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) {
      launchCamera()
    } else {
      onShowMessage(R.string.photos_camera_permission_denied)
    }
  }

  val singlePhotoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      onAddPhotoUris(listOf(uri))
    }
  }

  val multiPhotoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickMultipleVisualMedia(MAX_PHOTOS_PER_ENTRY),
  ) { uris ->
    if (uris.isNotEmpty()) {
      onAddPhotoUris(uris)
    }
  }

  val canAddMore = photos.size < MAX_PHOTOS_PER_ENTRY && !isProcessingPhoto

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = stringResource(R.string.photos_section_label, photos.size, MAX_PHOTOS_PER_ENTRY),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      if (isProcessingPhoto) {
        CircularProgressIndicator(
          modifier = Modifier.size(18.dp),
          strokeWidth = 2.dp,
        )
      }
    }

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedButton(
        onClick = {
          val remaining = MAX_PHOTOS_PER_ENTRY - photos.size
          when {
            remaining <= 0 -> onShowMessage(R.string.photos_limit_reached)
            remaining == 1 -> {
              onExternalAppFlowStarting()
              singlePhotoPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
              )
            }
            else -> {
              onExternalAppFlowStarting()
              multiPhotoPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
              )
            }
          }
        },
        enabled = canAddMore,
        modifier = Modifier.testTag("add_photo_gallery_button"),
      ) {
        Icon(
          imageVector = Icons.Outlined.PhotoLibrary,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = stringResource(R.string.photos_add_gallery))
      }

      OutlinedButton(
        onClick = {
          val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA,
          ) == PackageManager.PERMISSION_GRANTED
          if (hasPermission) {
            launchCamera()
          } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
          }
        },
        enabled = canAddMore,
        modifier = Modifier.testTag("add_photo_camera_button"),
      ) {
        Icon(
          imageVector = Icons.Outlined.PhotoCamera,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = stringResource(R.string.photos_take_photo))
      }

      if (showSuggestCaption && photos.isNotEmpty()) {
        OutlinedButton(
          onClick = {
            if (photos.size == 1) {
              onSuggestCaptionForPhoto(photos.first())
            } else {
              showCaptionPhotoChooser = true
            }
          },
          enabled = !isProcessingPhoto && !isSuggestingCaption,
          modifier = Modifier.testTag("suggest_caption_button"),
        ) {
          if (isSuggestingCaption) {
            CircularProgressIndicator(
              modifier = Modifier.size(16.dp),
              strokeWidth = 2.dp,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = stringResource(R.string.photos_suggesting_caption))
          } else {
            Icon(
              imageVector = Icons.Outlined.AutoAwesome,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = stringResource(R.string.photos_suggest_caption))
          }
        }
      }
    }

    if (photos.isNotEmpty()) {
      LazyRow(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("photo_gallery_row"),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(
          items = photos,
          key = { it.id },
        ) { photo ->
          Box(
            modifier = Modifier
              .size(112.dp)
              .clip(MaterialTheme.shapes.medium)
              .background(MaterialTheme.colorScheme.surfaceVariant)
              .clickable { previewPhotoId = photo.id }
              .testTag("photo_thumbnail_${photo.id}"),
          ) {
            PhotoThumbnail(
              photo = photo,
              thumbnailSize = 112.dp,
              contentDescription = stringResource(R.string.photos_attached_cd),
              modifier = Modifier.fillMaxSize(),
            )

            IconButton(
              onClick = { onRemovePhoto(photo) },
              modifier = Modifier
                .align(Alignment.TopEnd)
                .size(48.dp)
                .testTag("remove_photo_${photo.id}"),
            ) {
              Box(
                modifier = Modifier
                  .size(26.dp)
                  .clip(CircleShape)
                  .background(Color.Black.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Outlined.Close,
                  contentDescription = stringResource(R.string.photos_remove_cd),
                  tint = Color.White,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
        }
      }
    }
  }

  val activePreview = previewPhoto
  if (activePreview != null) {
    val previewRequest = remember(activePreview.filePath, context) {
      ImageRequest.Builder(context)
        .data(File(activePreview.filePath))
        .size(1600)
        .build()
    }
    Dialog(
      onDismissRequest = { previewPhotoId = null },
      properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Black,
      ) {
        Box(modifier = Modifier.fillMaxSize()) {
          AsyncImage(
            model = previewRequest,
            contentDescription = stringResource(R.string.photos_attached_cd),
            contentScale = ContentScale.Fit,
            modifier = Modifier
              .fillMaxSize()
              .clickable { previewPhotoId = null },
          )

          IconButton(
            onClick = { previewPhotoId = null },
            modifier = Modifier
              .align(Alignment.TopEnd)
              .padding(16.dp)
              .size(48.dp)
              .clip(CircleShape)
              .background(Color.Black.copy(alpha = 0.6f))
              .testTag("close_photo_preview_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Close,
              contentDescription = stringResource(R.string.photos_close_preview_cd),
              tint = Color.White,
            )
          }
        }
      }
    }
  }

  if (showCaptionPhotoChooser && photos.size > 1) {
    AlertDialog(
      onDismissRequest = { showCaptionPhotoChooser = false },
      title = { Text(text = stringResource(R.string.caption_choose_photo_title)) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(
            text = stringResource(R.string.caption_choose_photo_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            items(
              items = photos,
              key = { it.id },
            ) { photo ->
              PhotoThumbnail(
                photo = photo,
                thumbnailSize = 80.dp,
                contentDescription = stringResource(R.string.photos_attached_cd),
                modifier = Modifier
                  .size(80.dp)
                  .clip(MaterialTheme.shapes.medium)
                  .clickable {
                    showCaptionPhotoChooser = false
                    onSuggestCaptionForPhoto(photo)
                  }
                  .testTag("choose_caption_photo_${photo.id}"),
              )
            }
          }
        }
      },
      confirmButton = {},
      dismissButton = {
        TextButton(onClick = { showCaptionPhotoChooser = false }) {
          Text(text = stringResource(R.string.action_cancel))
        }
      },
      modifier = Modifier.testTag("choose_caption_photo_dialog"),
    )
  }
}
