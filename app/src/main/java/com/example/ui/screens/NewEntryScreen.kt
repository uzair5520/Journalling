package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.JournalPhoto
import com.example.model.Mood
import com.example.ui.NewEntryUiState
import com.example.ui.components.PhotoGallerySection
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewEntryScreen(
  uiState: NewEntryUiState,
  showSuggestCaption: Boolean,
  isSuggestingCaption: Boolean,
  onSuggestCaptionForPhoto: (String, Mood, JournalPhoto) -> Unit,
  onTitleChange: (String) -> Unit,
  onBodyChange: (String) -> Unit,
  onMoodSelected: (Mood) -> Unit,
  onAddPhotos: (List<Uri>) -> Unit,
  onCreateCameraCapture: () -> Pair<File, Uri>,
  onCameraCaptured: (File, Uri, Boolean) -> Unit,
  onRemovePhoto: (JournalPhoto) -> Unit,
  onShowMessage: (Int) -> Unit,
  onExternalAppFlowStarting: () -> Unit,
  onCancelExternalAppFlow: () -> Unit,
  onSaveClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val formattedDate = remember(uiState.dateMillis) {
    SimpleDateFormat("EEEE, MMM d, yyyy", Locale.getDefault()).format(Date(uiState.dateMillis))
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
      .padding(horizontal = 24.dp, vertical = 20.dp)
      .testTag("new_entry_screen"),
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
        Text(
          text = stringResource(R.string.new_entry_title),
          style = MaterialTheme.typography.headlineLarge,
          color = MaterialTheme.colorScheme.onBackground,
        )

        Button(
          onClick = onSaveClick,
          enabled = !uiState.isProcessingPhoto,
          modifier = Modifier.testTag("save_entry_button"),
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

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.testTag("entry_auto_date"),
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

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = stringResource(R.string.new_entry_mood_label),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        FlowRow(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("mood_selector"),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Mood.entries.forEach { mood ->
            val selected = uiState.selectedMood == mood
            FilterChip(
              selected = selected,
              onClick = { onMoodSelected(mood) },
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
              modifier = Modifier.testTag("mood_chip_${mood.name.lowercase()}"),
            )
          }
        }
      }

      PhotoGallerySection(
        photos = uiState.photos,
        isProcessingPhoto = uiState.isProcessingPhoto,
        showSuggestCaption = showSuggestCaption,
        isSuggestingCaption = isSuggestingCaption,
        onSuggestCaptionForPhoto = { photo ->
          onSuggestCaptionForPhoto(uiState.draftEntryId, uiState.selectedMood, photo)
        },
        onAddPhotoUris = onAddPhotos,
        onCreateCameraCapture = onCreateCameraCapture,
        onCameraCaptured = onCameraCaptured,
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
            value = uiState.title,
            onValueChange = onTitleChange,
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
              .testTag("entry_title_input"),
          )

          HorizontalDivider(
            modifier = Modifier.padding(horizontal = 12.dp),
            color = MaterialTheme.colorScheme.outlineVariant,
          )

          TextField(
            value = uiState.body,
            onValueChange = onBodyChange,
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
              .testTag("entry_body_input"),
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}
