package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.EntriesFilterUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportCustomDateRangeDialog(
  initialFromMillis: Long?,
  initialToMillis: Long?,
  onDismiss: () -> Unit,
  onApply: (Long?, Long?) -> Unit,
) {
  var draftFromMillis by rememberSaveable(initialFromMillis) { mutableStateOf(initialFromMillis) }
  var draftToMillis by rememberSaveable(initialToMillis) { mutableStateOf(initialToMillis) }
  var pickingFrom by rememberSaveable { mutableStateOf(false) }
  var pickingTo by rememberSaveable { mutableStateOf(false) }
  val dateFormatter = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(text = stringResource(R.string.export_custom_date_dialog_title)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ExportDateRow(
          label = stringResource(R.string.entries_custom_date_from),
          valueText = draftFromMillis?.let { dateFormatter.format(Date(it)) }
            ?: stringResource(R.string.entries_custom_date_any),
          hasValue = draftFromMillis != null,
          pickTag = "export_custom_date_pick_from",
          clearTag = "export_custom_date_clear_from",
          onPickClick = { pickingFrom = true },
          onClearClick = { draftFromMillis = null },
        )

        ExportDateRow(
          label = stringResource(R.string.entries_custom_date_to),
          valueText = draftToMillis?.let { dateFormatter.format(Date(it)) }
            ?: stringResource(R.string.entries_custom_date_any),
          hasValue = draftToMillis != null,
          pickTag = "export_custom_date_pick_to",
          clearTag = "export_custom_date_clear_to",
          onPickClick = { pickingTo = true },
          onClearClick = { draftToMillis = null },
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onApply(draftFromMillis, draftToMillis) },
        modifier = Modifier.testTag("export_custom_date_apply_button"),
      ) {
        Text(text = stringResource(R.string.entries_custom_date_apply))
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("export_custom_date_cancel_button"),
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
private fun ExportDateRow(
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
