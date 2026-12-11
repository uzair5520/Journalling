package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.JournalEntry
import com.example.model.JournalPhoto
import com.example.model.Mood
import com.example.ui.PendingDetailCaption
import com.example.ui.components.PhotoGallerySection
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EntryDetailScreen(
  entry: JournalEntry?,
  photos: List<JournalPhoto>,
  isProcessingPhoto: Boolean,
  showSuggestCaption: Boolean,
  isSuggestingCaption: Boolean,
  pendingCaption: PendingDetailCaption?,
  onConsumePendingCaption: () -> Unit,
  onSuggestCaptionForPhoto: (String, Mood, JournalPhoto) -> Unit,
  onBackClick: () -> Unit,
  onAddPhotos: (String, Int, List<Uri>) -> Unit,
  onCreateCameraCapture: () -> Pair<File, Uri>,
  onCameraCaptured: (String, Int, File, Uri, Boolean) -> Unit,
  onRemovePhoto: (JournalPhoto) -> Unit,
  onShowMessage: (Int) -> Unit,
  onExternalAppFlowStarting: () -> Unit,
  onCancelExternalAppFlow: () -> Unit,
  onSaveClick: (JournalEntry, String, String, Mood, Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBackClick)

  if (entry == null) {
    Box(
      modifier = modifier.fillMaxSize(),
      contentAlignment = Alignment.Center,
    ) {
      IconButton(
        onClick = onBackClick,
        modifier = Modifier
          .align(Alignment.TopStart)
          .padding(16.dp),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
          contentDescription = stringResource(R.string.action_back),
        )
      }
    }
    return
  }

  var title by rememberSaveable(entry.id) { mutableStateOf(entry.title) }
  var body by rememberSaveable(entry.id) { mutableStateOf(entry.body) }
  var selectedMood by rememberSaveable(entry.id) { mutableStateOf(entry.mood) }

  LaunchedEffect(entry.id, pendingCaption) {
    if (pendingCaption != null && pendingCaption.entryId == entry.id) {
      val trimmedCaption = pendingCaption.caption.trim()
      if (trimmedCaption.isNotEmpty()) {
        body = if (body.isBlank()) trimmedCaption else "${body.trimEnd()}\n\n$trimmedCaption"
      }
      onConsumePendingCaption()
    }
  }

  val formattedDate = remember(entry.dateMillis) {
    SimpleDateFormat("EEEE, MMM d, yyyy", Locale.getDefault()).format(Date(entry.dateMillis))
  }
  val formattedUpdatedAt = remember(entry.updatedAt) {
    SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(entry.updatedAt))
  }

  val transparentFieldColors = TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    disabledContainerColor = Color.Transparent,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    disabledIndicatorColor = Color.Transparent,
    focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
  )

  Column(
    modifier = modifier
      .fillMaxSize()
      .imePadding()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 24.dp, vertical = 16.dp)
      .testTag("entry_detail_screen"),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 600.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          IconButton(
            onClick = onBackClick,
            modifier = Modifier.testTag("entry_detail_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
              contentDescription = stringResource(R.string.action_back),
            )
          }

          Text(
            text = stringResource(R.string.entry_detail_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
        }

        Button(
          onClick = { onSaveClick(entry, title, body, selectedMood, photos.isNotEmpty()) },
          enabled = !isProcessingPhoto,
          modifier = Modifier.testTag("entry_detail_save_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Check,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.size(6.dp))
          Text(text = stringResource(R.string.new_entry_save))
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.CalendarToday,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = formattedDate,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
          )
        }

        Text(
          text = stringResource(R.string.entry_last_edited, formattedUpdatedAt),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = stringResource(R.string.new_entry_mood_label),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Mood.entries.forEach { mood ->
            FilterChip(
              selected = selectedMood == mood,
              onClick = { selectedMood = mood },
              label = { Text(text = stringResource(mood.labelRes)) },
              leadingIcon = {
                Icon(
                  imageVector = mood.icon,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
              },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
              ),
              modifier = Modifier.testTag("detail_mood_chip_${mood.name.lowercase()}"),
            )
          }
        }
      }

      PhotoGallerySection(
        photos = photos,
        isProcessingPhoto = isProcessingPhoto,
        showSuggestCaption = showSuggestCaption,
        isSuggestingCaption = isSuggestingCaption,
        onSuggestCaptionForPhoto = { photo ->
          onSuggestCaptionForPhoto(entry.id, selectedMood, photo)
        },
        onAddPhotoUris = { uris -> onAddPhotos(entry.id, photos.size, uris) },
        onCreateCameraCapture = onCreateCameraCapture,
        onCameraCaptured = { file, uri, success ->
          onCameraCaptured(entry.id, photos.size, file, uri, success)
        },
        onRemovePhoto = onRemovePhoto,
        onShowMessage = onShowMessage,
        onExternalAppFlowStarting = onExternalAppFlowStarting,
        onCancelExternalAppFlow = onCancelExternalAppFlow,
      )

      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = MaterialTheme.shapes.medium,
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        ) {
          TextField(
            value = title,
            onValueChange = { title = it },
            placeholder = {
              Text(
                text = stringResource(R.string.new_entry_title_hint),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            },
            textStyle = MaterialTheme.typography.headlineMedium.copy(
              color = MaterialTheme.colorScheme.onSurface,
            ),
            singleLine = true,
            colors = transparentFieldColors,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("entry_detail_title_input"),
          )

          HorizontalDivider(
            modifier = Modifier.padding(horizontal = 12.dp),
            color = MaterialTheme.colorScheme.outlineVariant,
          )

          TextField(
            value = body,
            onValueChange = { body = it },
            placeholder = {
              Text(
                text = stringResource(R.string.new_entry_body_hint),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            },
            textStyle = MaterialTheme.typography.bodyLarge.copy(
              color = MaterialTheme.colorScheme.onSurface,
            ),
            colors = transparentFieldColors,
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 200.dp)
              .testTag("entry_detail_body_input"),
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}
