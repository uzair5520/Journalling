package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DateFilterOption
import com.example.model.EntriesDateFilter
import com.example.model.EntriesFilterState
import com.example.model.EntriesFilterUtils
import com.example.model.JournalEntry
import com.example.model.JournalPhoto
import com.example.model.Mood
import com.example.ui.components.PhotoThumbnail
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun EntriesScreen(
  entries: List<JournalEntry>,
  filterState: EntriesFilterState,
  photosByEntry: Map<String, List<JournalPhoto>>,
  onSearchQueryChange: (String) -> Unit,
  onToggleMoodFilter: (Mood) -> Unit,
  onSelectDateFilter: (EntriesDateFilter) -> Unit,
  onClearFilters: () -> Unit,
  onEntryClick: (String) -> Unit,
  onDeleteEntry: (JournalEntry) -> Unit,
  onNavigateToNewEntry: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showCustomDateDialog by rememberSaveable { mutableStateOf(false) }
  val entryDateFormatter = remember { SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault()) }

  Column(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = 24.dp)
      .padding(top = 20.dp)
      .testTag("entries_screen"),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 600.dp),
    ) {
      Text(
        text = stringResource(R.string.entries_title),
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = stringResource(R.string.entries_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Spacer(modifier = Modifier.height(14.dp))

      OutlinedTextField(
        value = filterState.searchQuery,
        onValueChange = onSearchQueryChange,
        placeholder = { Text(text = stringResource(R.string.entries_search_placeholder)) },
        leadingIcon = {
          Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = null,
          )
        },
        trailingIcon = {
          if (filterState.searchQuery.isNotEmpty()) {
            IconButton(
              onClick = { onSearchQueryChange("") },
              modifier = Modifier.testTag("entries_search_clear_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.entries_search_clear_cd),
              )
            }
          }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("entries_search_input"),
      )

      Spacer(modifier = Modifier.height(10.dp))

      DateFilterChipRow(
        dateFilter = filterState.dateFilter,
        onSelectDateFilter = onSelectDateFilter,
        onOpenCustomDatePicker = { showCustomDateDialog = true },
      )

      Spacer(modifier = Modifier.height(4.dp))

      MoodFilterChipRow(
        selectedMoods = filterState.selectedMoods,
        onToggleMoodFilter = onToggleMoodFilter,
      )

      if (entries.isNotEmpty() || filterState.hasActiveFilters) {
        Spacer(modifier = Modifier.height(6.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = pluralStringResource(
              R.plurals.entries_result_count,
              entries.size,
              entries.size,
            ),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("entries_result_count"),
          )

          if (filterState.hasActiveFilters) {
            TextButton(
              onClick = onClearFilters,
              modifier = Modifier.testTag("entries_clear_filters_button"),
            ) {
              Text(text = stringResource(R.string.entries_filter_clear))
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(8.dp))

    if (entries.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .padding(bottom = 20.dp),
        contentAlignment = Alignment.Center,
      ) {
        if (filterState.hasActiveFilters) {
          FilteredEmptyCard(onClearFilters = onClearFilters)
        } else {
          NoEntriesEmptyCard(onNavigateToNewEntry = onNavigateToNewEntry)
        }
      }
    } else {
      val currentOnEntryClick by rememberUpdatedState(onEntryClick)
      val currentOnDeleteEntry by rememberUpdatedState(onDeleteEntry)
      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 600.dp)
          .weight(1f)
          .testTag("entries_list"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(
          items = entries,
          key = { it.id },
          contentType = { "journal_entry" },
        ) { entry ->
          val entryPhotos = photosByEntry[entry.id].orEmpty()
          val formattedDate = remember(entry.dateMillis, entryDateFormatter) {
            entryDateFormatter.format(Date(entry.dateMillis))
          }
          val onItemClick = remember(entry.id) { { currentOnEntryClick(entry.id) } }
          val onItemDelete = remember(entry) { { currentOnDeleteEntry(entry) } }
          SwipeableEntryItem(
            entry = entry,
            formattedDate = formattedDate,
            photos = entryPhotos,
            onClick = onItemClick,
            onDelete = onItemDelete,
          )
        }
      }
    }
  }

  if (showCustomDateDialog) {
    val initialCustom = filterState.dateFilter as? EntriesDateFilter.Custom
    CustomDateRangeDialog(
      initialFromMillis = initialCustom?.fromMillis,
      initialToMillis = initialCustom?.toMillis,
      onDismiss = { showCustomDateDialog = false },
      onApply = { fromMillis, toMillis ->
        showCustomDateDialog = false
        if (fromMillis == null && toMillis == null) {
          onSelectDateFilter(EntriesDateFilter.All)
        } else {
          onSelectDateFilter(EntriesDateFilter.Custom(fromMillis = fromMillis, toMillis = toMillis))
        }
      },
    )
  }
}

@Composable
private fun DateFilterChipRow(
  dateFilter: EntriesDateFilter,
  onSelectDateFilter: (EntriesDateFilter) -> Unit,
  onOpenCustomDatePicker: () -> Unit,
) {
  val customLabel = formatCustomDateChipLabel(dateFilter as? EntriesDateFilter.Custom)

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    DateFilterOption.entries.forEach { option ->
      val selected = dateFilter == EntriesDateFilter.Quick(option)
      FilterChip(
        selected = selected,
        onClick = {
          onSelectDateFilter(
            if (selected) EntriesDateFilter.All else EntriesDateFilter.Quick(option),
          )
        },
        label = { Text(text = stringResource(option.labelRes)) },
        modifier = Modifier.testTag("entries_date_chip_${option.name.lowercase()}"),
      )
    }

    val customSelected = dateFilter is EntriesDateFilter.Custom
    FilterChip(
      selected = customSelected,
      onClick = onOpenCustomDatePicker,
      leadingIcon = {
        Icon(
          imageVector = Icons.Outlined.DateRange,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
      },
      label = {
        Text(
          text = customLabel ?: stringResource(R.string.entries_filter_custom_date),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      },
      modifier = Modifier.testTag("entries_date_chip_custom"),
    )
  }
}

@Composable
private fun formatCustomDateChipLabel(custom: EntriesDateFilter.Custom?): String? {
  if (custom == null) return null
  val formatter = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }
  val fromText = custom.fromMillis?.let { formatter.format(Date(it)) }
  val toText = custom.toMillis?.let { formatter.format(Date(it)) }
  return when {
    fromText != null && toText != null ->
      stringResource(R.string.entries_custom_date_range_label, fromText, toText)
    fromText != null ->
      stringResource(R.string.entries_custom_date_from_label, fromText)
    toText != null ->
      stringResource(R.string.entries_custom_date_to_label, toText)
    else -> null
  }
}

@Composable
private fun MoodFilterChipRow(
  selectedMoods: Set<Mood>,
  onToggleMoodFilter: (Mood) -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Mood.entries.forEach { mood ->
      val selected = mood in selectedMoods
      FilterChip(
        selected = selected,
        onClick = { onToggleMoodFilter(mood) },
        leadingIcon = {
          Icon(
            imageVector = mood.icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
        },
        label = { Text(text = stringResource(mood.labelRes)) },
        modifier = Modifier.testTag("entries_mood_chip_${mood.name.lowercase()}"),
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomDateRangeDialog(
  initialFromMillis: Long?,
  initialToMillis: Long?,
  onDismiss: () -> Unit,
  onApply: (Long?, Long?) -> Unit,
) {
  var draftFromMillis by rememberSaveable { mutableStateOf(initialFromMillis) }
  var draftToMillis by rememberSaveable { mutableStateOf(initialToMillis) }
  var pickingFrom by rememberSaveable { mutableStateOf(false) }
  var pickingTo by rememberSaveable { mutableStateOf(false) }
  val dateFormatter = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(text = stringResource(R.string.entries_custom_date_dialog_title)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DateRangePickerRow(
          label = stringResource(R.string.entries_custom_date_from),
          valueText = draftFromMillis?.let { dateFormatter.format(Date(it)) }
            ?: stringResource(R.string.entries_custom_date_any),
          hasValue = draftFromMillis != null,
          pickTag = "custom_date_pick_from",
          clearTag = "custom_date_clear_from",
          onPickClick = { pickingFrom = true },
          onClearClick = { draftFromMillis = null },
        )

        DateRangePickerRow(
          label = stringResource(R.string.entries_custom_date_to),
          valueText = draftToMillis?.let { dateFormatter.format(Date(it)) }
            ?: stringResource(R.string.entries_custom_date_any),
          hasValue = draftToMillis != null,
          pickTag = "custom_date_pick_to",
          clearTag = "custom_date_clear_to",
          onPickClick = { pickingTo = true },
          onClearClick = { draftToMillis = null },
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onApply(draftFromMillis, draftToMillis) },
        modifier = Modifier.testTag("custom_date_apply_button"),
      ) {
        Text(text = stringResource(R.string.entries_custom_date_apply))
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("custom_date_cancel_button"),
      ) {
        Text(text = stringResource(R.string.action_cancel))
      }
    },
  )

  if (pickingFrom) {
    val pickerState = rememberDatePickerState(
      initialSelectedDateMillis = draftFromMillis?.let {
        EntriesFilterUtils.localMillisToUtcPickerMillis(it)
      },
    )
    DatePickerDialog(
      onDismissRequest = { pickingFrom = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickingFrom = false
            pickerState.selectedDateMillis?.let { utcMillis ->
              val localStart = EntriesFilterUtils.utcPickerMillisToLocalStartOfDay(utcMillis)
              draftFromMillis = localStart
              val currentTo = draftToMillis
              if (currentTo != null && localStart > currentTo) {
                draftToMillis = EntriesFilterUtils.utcPickerMillisToLocalEndOfDay(utcMillis)
              }
            }
          },
        ) {
          Text(text = stringResource(R.string.entries_custom_date_apply))
        }
      },
      dismissButton = {
        TextButton(onClick = { pickingFrom = false }) {
          Text(text = stringResource(R.string.action_cancel))
        }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }

  if (pickingTo) {
    val pickerState = rememberDatePickerState(
      initialSelectedDateMillis = draftToMillis?.let {
        EntriesFilterUtils.localMillisToUtcPickerMillis(it)
      },
    )
    DatePickerDialog(
      onDismissRequest = { pickingTo = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickingTo = false
            pickerState.selectedDateMillis?.let { utcMillis ->
              val localEnd = EntriesFilterUtils.utcPickerMillisToLocalEndOfDay(utcMillis)
              draftToMillis = localEnd
              val currentFrom = draftFromMillis
              if (currentFrom != null && localEnd < currentFrom) {
                draftFromMillis = EntriesFilterUtils.utcPickerMillisToLocalStartOfDay(utcMillis)
              }
            }
          },
        ) {
          Text(text = stringResource(R.string.entries_custom_date_apply))
        }
      },
      dismissButton = {
        TextButton(onClick = { pickingTo = false }) {
          Text(text = stringResource(R.string.action_cancel))
        }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }
}

@Composable
private fun DateRangePickerRow(
  label: String,
  valueText: String,
  hasValue: Boolean,
  pickTag: String,
  clearTag: String,
  onPickClick: () -> Unit,
  onClearClick: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = valueText,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
    if (hasValue) {
      IconButton(
        onClick = onClearClick,
        modifier = Modifier.testTag(clearTag),
      ) {
        Icon(
          imageVector = Icons.Outlined.Close,
          contentDescription = stringResource(R.string.entries_clear_date_cd),
        )
      }
    }
    OutlinedButton(
      onClick = onPickClick,
      modifier = Modifier.testTag(pickTag),
    ) {
      Text(text = stringResource(R.string.entries_custom_date_pick))
    }
  }
}

@Composable
private fun NoEntriesEmptyCard(onNavigateToNewEntry: () -> Unit) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .widthIn(max = 480.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ),
    shape = MaterialTheme.shapes.large,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 28.dp, vertical = 32.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(64.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Outlined.AutoStories,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.size(30.dp),
        )
      }

      Text(
        text = stringResource(R.string.entries_empty_title),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )

      Text(
        text = stringResource(R.string.entries_empty_body),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(4.dp))

      Button(
        onClick = onNavigateToNewEntry,
        modifier = Modifier.testTag("start_writing_button"),
      ) {
        Text(text = stringResource(R.string.entries_start_writing))
      }
    }
  }
}

@Composable
private fun FilteredEmptyCard(onClearFilters: () -> Unit) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .widthIn(max = 480.dp)
      .testTag("entries_filtered_empty_card"),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ),
    shape = MaterialTheme.shapes.large,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 28.dp, vertical = 32.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(64.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Outlined.SearchOff,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSecondaryContainer,
          modifier = Modifier.size(30.dp),
        )
      }

      Text(
        text = stringResource(R.string.entries_filter_empty_title),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )

      Text(
        text = stringResource(R.string.entries_filter_empty_body),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(4.dp))

      OutlinedButton(
        onClick = onClearFilters,
        modifier = Modifier.testTag("entries_empty_clear_filters_button"),
      ) {
        Text(text = stringResource(R.string.entries_filter_clear))
      }
    }
  }
}

@Composable
private fun SwipeableEntryItem(
  entry: JournalEntry,
  formattedDate: String,
  photos: List<JournalPhoto>,
  onClick: () -> Unit,
  onDelete: () -> Unit,
) {
  val dismissState = rememberSwipeToDismissBoxState(
    confirmValueChange = { value ->
      if (value == SwipeToDismissBoxValue.EndToStart) {
        onDelete()
        true
      } else {
        false
      }
    },
  )

  LaunchedEffect(entry.updatedAt) {
    if (dismissState.currentValue != SwipeToDismissBoxValue.Settled) {
      dismissState.reset()
    }
  }

  SwipeToDismissBox(
    state = dismissState,
    enableDismissFromStartToEnd = false,
    enableDismissFromEndToStart = true,
    backgroundContent = {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .clip(MaterialTheme.shapes.medium)
          .background(MaterialTheme.colorScheme.errorContainer)
          .padding(horizontal = 24.dp),
        contentAlignment = Alignment.CenterEnd,
      ) {
        Icon(
          imageVector = Icons.Outlined.Delete,
          contentDescription = stringResource(R.string.action_delete),
          tint = MaterialTheme.colorScheme.onErrorContainer,
        )
      }
    },
  ) {
    EntryCard(
      entry = entry,
      formattedDate = formattedDate,
      photos = photos,
      onClick = onClick,
    )
  }
}

@Composable
private fun EntryCard(
  entry: JournalEntry,
  formattedDate: String,
  photos: List<JournalPhoto>,
  onClick: () -> Unit,
) {

  Card(
    onClick = onClick,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("entry_card_${entry.id}"),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ),
    shape = MaterialTheme.shapes.medium,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = formattedDate,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )

        val moodChipBg = lerp(
          MaterialTheme.colorScheme.surfaceContainerLow,
          MaterialTheme.colorScheme.primaryContainer,
          0.65f,
        )
        Surface(
          color = moodChipBg,
          shape = MaterialTheme.shapes.small,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = entry.mood.icon,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = stringResource(entry.mood.labelRes),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }
      }

      Text(
        text = entry.title.ifBlank { stringResource(R.string.entry_untitled) },
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )

      if (entry.body.isNotBlank()) {
        Text(
          text = entry.body,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 3,
          overflow = TextOverflow.Ellipsis,
        )
      }

      if (photos.isNotEmpty()) {
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.padding(top = 4.dp),
        ) {
          items(
            items = photos,
            key = { it.id },
            contentType = { "entry_thumbnail" },
          ) { photo ->
            PhotoThumbnail(
              photo = photo,
              thumbnailSize = 56.dp,
              contentDescription = stringResource(R.string.photos_attached_cd),
              modifier = Modifier
                .size(56.dp)
                .clip(MaterialTheme.shapes.small),
            )
          }
        }
        Text(
          text = pluralStringResource(R.plurals.entries_photo_count, photos.size, photos.size),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
