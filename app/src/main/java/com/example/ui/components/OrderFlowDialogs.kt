package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ObservationFieldDef
import com.example.model.ObservationSection
import com.example.model.ObservationValueType
import com.example.model.StarterPack

private enum class AddCustomFieldMode {
  CUSTOM_FIELD,
  STARTER_PACK,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddCustomFieldDialog(
  section: ObservationSection,
  hiddenFieldsInSection: List<ObservationFieldDef>,
  hasCoinGlassPack: Boolean,
  hasBookmapPack: Boolean,
  onDismiss: () -> Unit,
  onCreateField: (String, ObservationValueType, List<String>) -> Unit,
  onAddStarterPack: (StarterPack) -> Unit,
  onRestoreHiddenField: (String) -> Unit,
) {
  var mode by rememberSaveable(section.name) { mutableStateOf(AddCustomFieldMode.CUSTOM_FIELD) }
  var label by rememberSaveable(section.name) { mutableStateOf("") }
  var valueType by rememberSaveable(section.name) { mutableStateOf(ObservationValueType.TEXT) }
  var optionsText by rememberSaveable(section.name) { mutableStateOf("") }
  var validationErrorRes by rememberSaveable(section.name) { mutableStateOf<Int?>(null) }

  val parsedOptions = remember(optionsText) {
    optionsText.split(",")
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .distinctBy { it.lowercase() }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = stringResource(
          if (mode == AddCustomFieldMode.CUSTOM_FIELD) {
            R.string.order_flow_add_custom_field
          } else {
            R.string.order_flow_add_starter_pack
          },
        ),
      )
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        val modes = listOf(
          AddCustomFieldMode.CUSTOM_FIELD to R.string.order_flow_dialog_tab_custom,
          AddCustomFieldMode.STARTER_PACK to R.string.order_flow_add_starter_pack,
        )
        SingleChoiceSegmentedButtonRow(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_field_dialog_mode_row"),
        ) {
          modes.forEachIndexed { index, (item, titleRes) ->
            SegmentedButton(
              selected = mode == item,
              onClick = {
                mode = item
                validationErrorRes = null
              },
              shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
              label = {
                Text(
                  text = stringResource(titleRes),
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              modifier = Modifier.testTag("custom_field_mode_${item.name.lowercase()}"),
            )
          }
        }

        if (mode == AddCustomFieldMode.CUSTOM_FIELD) {
          Text(
            text = "${section.letterCode} · ${stringResource(section.labelRes)}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
          )

          OutlinedTextField(
            value = label,
            onValueChange = {
              label = it
              validationErrorRes = null
            },
            label = { Text(text = stringResource(R.string.order_flow_custom_label_hint)) },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("custom_field_label_input"),
          )

          Text(
            text = stringResource(R.string.order_flow_custom_type_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            ObservationValueType.entries.forEach { type ->
              FilterChip(
                selected = valueType == type,
                onClick = {
                  valueType = type
                  validationErrorRes = null
                },
                label = { Text(text = stringResource(type.labelRes)) },
                modifier = Modifier.testTag("custom_field_type_${type.name.lowercase()}"),
              )
            }
          }

          if (valueType == ObservationValueType.CHOICE) {
            OutlinedTextField(
              value = optionsText,
              onValueChange = {
                optionsText = it
                validationErrorRes = null
              },
              label = { Text(text = stringResource(R.string.order_flow_custom_choices_label)) },
              placeholder = { Text(text = stringResource(R.string.order_flow_custom_choices_hint)) },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("custom_field_choices_input"),
            )
            if (parsedOptions.isNotEmpty()) {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                parsedOptions.forEach { option ->
                  FilterChip(
                    selected = false,
                    onClick = {},
                    label = { Text(text = option) },
                  )
                }
              }
            }
          }

          if (validationErrorRes != null) {
            Text(
              text = stringResource(validationErrorRes!!),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
            )
          }

          if (hiddenFieldsInSection.isNotEmpty()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
              text = stringResource(R.string.order_flow_hidden_fields_title),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              hiddenFieldsInSection.forEach { hidden ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = hidden.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                  TextButton(
                    onClick = { onRestoreHiddenField(hidden.id) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                  ) {
                    Text(text = stringResource(R.string.order_flow_action_restore))
                  }
                }
              }
            }
          }
        } else {
          Text(
            text = stringResource(R.string.order_flow_starter_pack_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          StarterPackOptionCard(
            pack = StarterPack.COINGLASS,
            alreadyAdded = hasCoinGlassPack,
            previewSummary = stringResource(R.string.order_flow_pack_coinglass_fields_summary),
            onAdd = {
              onAddStarterPack(StarterPack.COINGLASS)
              onDismiss()
            },
          )

          StarterPackOptionCard(
            pack = StarterPack.BOOKMAP,
            alreadyAdded = hasBookmapPack,
            previewSummary = stringResource(R.string.order_flow_pack_bookmap_fields_summary),
            onAdd = {
              onAddStarterPack(StarterPack.BOOKMAP)
              onDismiss()
            },
          )
        }
      }
    },
    confirmButton = {
      if (mode == AddCustomFieldMode.CUSTOM_FIELD) {
        Button(
          onClick = {
            when {
              label.trim().isEmpty() ->
                validationErrorRes = R.string.order_flow_custom_label_required
              valueType == ObservationValueType.CHOICE && parsedOptions.isEmpty() ->
                validationErrorRes = R.string.order_flow_custom_choices_required
              else -> {
                onCreateField(label.trim(), valueType, parsedOptions)
                onDismiss()
              }
            }
          },
          modifier = Modifier.testTag("custom_field_create_confirm_button"),
        ) {
          Text(text = stringResource(R.string.trade_add_mistake_button))
        }
      } else {
        TextButton(onClick = onDismiss) {
          Text(text = stringResource(R.string.action_close))
        }
      }
    },
    dismissButton = {
      if (mode == AddCustomFieldMode.CUSTOM_FIELD) {
        TextButton(onClick = onDismiss) {
          Text(text = stringResource(R.string.action_cancel))
        }
      }
    },
  )
}

@Composable
private fun StarterPackOptionCard(
  pack: StarterPack,
  alreadyAdded: Boolean,
  previewSummary: String,
  onAdd: () -> Unit,
) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("starter_pack_card_${pack.name.lowercase()}"),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = MaterialTheme.shapes.small,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(pack.titleRes),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = stringResource(pack.subtitleRes),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        OutlinedButton(
          onClick = onAdd,
          enabled = !alreadyAdded,
          modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag("add_starter_pack_${pack.name.lowercase()}"),
        ) {
          Text(
            text = stringResource(
              if (alreadyAdded) R.string.order_flow_pack_added else R.string.order_flow_pack_add_button,
            ),
          )
        }
      }
      Text(
        text = previewSummary,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun RenameCustomFieldDialog(
  fieldDef: ObservationFieldDef,
  onDismiss: () -> Unit,
  onConfirmRename: (String) -> Unit,
) {
  var nextLabel by rememberSaveable(fieldDef.id) { mutableStateOf(fieldDef.label) }
  var showError by rememberSaveable(fieldDef.id) { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(text = stringResource(R.string.order_flow_rename_dialog_title)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = nextLabel,
          onValueChange = {
            nextLabel = it
            showError = false
          },
          label = { Text(text = stringResource(R.string.order_flow_custom_label_hint)) },
          isError = showError,
          supportingText = if (showError) {
            { Text(text = stringResource(R.string.order_flow_custom_label_required)) }
          } else {
            null
          },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("rename_custom_field_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val trimmed = nextLabel.trim()
          if (trimmed.isEmpty()) {
            showError = true
          } else {
            onConfirmRename(trimmed)
            onDismiss()
          }
        },
        modifier = Modifier.testTag("rename_custom_field_confirm"),
      ) {
        Text(text = stringResource(R.string.new_entry_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(text = stringResource(R.string.action_cancel))
      }
    },
  )
}
