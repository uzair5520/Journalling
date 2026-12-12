package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BuiltInObservationField
import com.example.model.ObservationFieldDef
import com.example.model.ObservationKind
import com.example.model.ObservationSection
import com.example.model.ObservationValueType
import com.example.model.OrderFlowFieldCatalog
import com.example.model.OrderFlowInputValue
import com.example.model.TradeCalculator

@Composable
fun OrderFlowSectionContent(
  valuesByKey: Map<String, OrderFlowInputValue>,
  customFieldDefs: List<ObservationFieldDef>,
  onFieldTextChange: (String, String) -> Unit,
  onFieldBoolChange: (String, Boolean?) -> Unit,
  onOpenAddFieldDialog: (ObservationSection) -> Unit,
  onMoveCustomField: (ObservationSection, String, Boolean) -> Unit,
  onRenameCustomField: (ObservationFieldDef) -> Unit,
  onHideCustomField: (String) -> Unit,
) {
  val customBySection = remember(customFieldDefs) {
    customFieldDefs.groupBy { it.section }
  }

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    ObservationSection.entries.forEach { section ->
      val builtIns = OrderFlowFieldCatalog.builtInBySection[section].orEmpty()
      val customs = customBySection[section].orEmpty()
      val filledCount = remember(valuesByKey, builtIns, customs) {
        builtIns.count { field ->
          !(valuesByKey[field.key] ?: OrderFlowInputValue()).isEmptyFor(field.valueType)
        } + customs.count { def ->
          !(valuesByKey[def.key] ?: OrderFlowInputValue()).isEmptyFor(def.valueType)
        }
      }

      OrderFlowSubSectionCard(
        section = section,
        filledCount = filledCount,
        builtInFields = builtIns,
        customFields = customs,
        valuesByKey = valuesByKey,
        onFieldTextChange = onFieldTextChange,
        onFieldBoolChange = onFieldBoolChange,
        onOpenAddFieldDialog = { onOpenAddFieldDialog(section) },
        onMoveCustomField = { id, moveUp -> onMoveCustomField(section, id, moveUp) },
        onRenameCustomField = onRenameCustomField,
        onHideCustomField = onHideCustomField,
      )
    }
  }
}

@Composable
private fun OrderFlowSubSectionCard(
  section: ObservationSection,
  filledCount: Int,
  builtInFields: List<BuiltInObservationField>,
  customFields: List<ObservationFieldDef>,
  valuesByKey: Map<String, OrderFlowInputValue>,
  onFieldTextChange: (String, String) -> Unit,
  onFieldBoolChange: (String, Boolean?) -> Unit,
  onOpenAddFieldDialog: () -> Unit,
  onMoveCustomField: (String, Boolean) -> Unit,
  onRenameCustomField: (ObservationFieldDef) -> Unit,
  onHideCustomField: (String) -> Unit,
) {
  val isInterpretation = section.defaultKind == ObservationKind.INTERPRETATION
  var expanded by rememberSaveable(section.name) { mutableStateOf(true) }
  val chevronRotation by animateFloatAsState(
    targetValue = if (expanded) 180f else 0f,
    animationSpec = tween(durationMillis = 180),
    label = "of_subsection_chevron_${section.name}",
  )

  val containerColor = if (isInterpretation) {
    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.24f)
  } else {
    MaterialTheme.colorScheme.surfaceContainer
  }
  val borderStroke = if (isInterpretation) {
    BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f))
  } else {
    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("order_flow_section_${section.name.lowercase()}"),
    color = containerColor,
    shape = MaterialTheme.shapes.medium,
    border = borderStroke,
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .defaultMinSize(minHeight = 52.dp)
          .clickable { expanded = !expanded }
          .padding(horizontal = 14.dp, vertical = 10.dp)
          .testTag("order_flow_subsection_header_${section.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = "${section.letterCode} · ${stringResource(section.labelRes)}",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
          )
          if (isInterpretation) {
            Text(
              text = stringResource(R.string.order_flow_interpretation_hint),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        if (filledCount > 0) {
          Text(
            text = filledCount.toString(),
            style = MaterialTheme.typography.labelMedium.copy(
              fontWeight = FontWeight.SemiBold,
              fontFeatureSettings = "tnum",
            ),
            color = if (isInterpretation) {
              MaterialTheme.colorScheme.tertiary
            } else {
              MaterialTheme.colorScheme.primary
            },
          )
        }

        KindBadge(isInterpretation = isInterpretation)

        Icon(
          imageVector = Icons.Outlined.ExpandMore,
          contentDescription = stringResource(
            if (expanded) R.string.trade_section_collapse_cd else R.string.trade_section_expand_cd,
          ),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.rotate(chevronRotation),
        )
      }

      AnimatedVisibility(visible = expanded) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          HorizontalDivider(
            color = if (isInterpretation) {
              MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)
            } else {
              MaterialTheme.colorScheme.outlineVariant
            },
          )

          builtInFields.forEach { field ->
            val currentValue = valuesByKey[field.key] ?: OrderFlowInputValue()
            val label = stringResource(field.labelRes)
            OrderFlowFieldControl(
              fieldKey = field.key,
              label = label,
              valueType = field.valueType,
              choices = field.choices,
              multiline = field.multiline,
              currentValue = currentValue,
              suggestedDeltaText = if (field.key == OrderFlowFieldCatalog.KEY_FOOTPRINT_VOLUME_DELTA) {
                OrderFlowFieldCatalog.suggestedFootprintDelta(
                  bidRaw = valuesByKey[OrderFlowFieldCatalog.KEY_FOOTPRINT_BID_VOLUME]?.textValue,
                  askRaw = valuesByKey[OrderFlowFieldCatalog.KEY_FOOTPRINT_ASK_VOLUME]?.textValue,
                )?.let { TradeCalculator.normalizeForStorage(it) }
              } else {
                null
              },
              onTextChange = { text -> onFieldTextChange(field.key, text) },
              onBoolChange = { bool -> onFieldBoolChange(field.key, bool) },
            )
          }

          if (customFields.isNotEmpty()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            customFields.forEachIndexed { index, custom ->
              val currentValue = valuesByKey[custom.key] ?: OrderFlowInputValue()
              val badgeText = when {
                custom.key.startsWith("pack_cg_") -> stringResource(R.string.order_flow_badge_coinglass)
                custom.key.startsWith("pack_bm_") -> stringResource(R.string.order_flow_badge_bookmap)
                else -> stringResource(R.string.order_flow_badge_custom)
              }
              CustomOrderFlowFieldRow(
                fieldDef = custom,
                badgeText = badgeText,
                canMoveUp = index > 0,
                canMoveDown = index < customFields.lastIndex,
                currentValue = currentValue,
                onTextChange = { text -> onFieldTextChange(custom.key, text) },
                onBoolChange = { bool -> onFieldBoolChange(custom.key, bool) },
                onMoveUp = { onMoveCustomField(custom.id, true) },
                onMoveDown = { onMoveCustomField(custom.id, false) },
                onRename = { onRenameCustomField(custom) },
                onHide = { onHideCustomField(custom.id) },
              )
            }
          }

          OutlinedButton(
            onClick = onOpenAddFieldDialog,
            modifier = Modifier
              .fillMaxWidth()
              .defaultMinSize(minHeight = 48.dp)
              .testTag("add_custom_field_${section.name.lowercase()}"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Add,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = stringResource(R.string.order_flow_add_custom_field))
          }
        }
      }
    }
  }
}

@Composable
private fun KindBadge(isInterpretation: Boolean) {
  val bg = if (isInterpretation) {
    MaterialTheme.colorScheme.tertiary
  } else {
    MaterialTheme.colorScheme.primaryContainer
  }
  val fg = if (isInterpretation) {
    MaterialTheme.colorScheme.onTertiary
  } else {
    MaterialTheme.colorScheme.onPrimaryContainer
  }
  Surface(
    color = bg,
    shape = RoundedCornerShape(999.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = if (isInterpretation) Icons.Outlined.Psychology else Icons.Outlined.Visibility,
        contentDescription = null,
        tint = fg,
        modifier = Modifier.size(13.dp),
      )
      Text(
        text = stringResource(
          if (isInterpretation) R.string.order_flow_kind_interpretation else R.string.order_flow_kind_observed,
        ),
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = fg,
      )
    }
  }
}

@Composable
private fun CustomOrderFlowFieldRow(
  fieldDef: ObservationFieldDef,
  badgeText: String,
  canMoveUp: Boolean,
  canMoveDown: Boolean,
  currentValue: OrderFlowInputValue,
  onTextChange: (String) -> Unit,
  onBoolChange: (Boolean?) -> Unit,
  onMoveUp: () -> Unit,
  onMoveDown: () -> Unit,
  onRename: () -> Unit,
  onHide: () -> Unit,
) {
  var menuExpanded by remember { mutableStateOf(false) }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("custom_field_row_${fieldDef.key}"),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = RoundedCornerShape(6.dp),
        ) {
          Text(
            text = badgeText,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }
        Text(
          text = fieldDef.label,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Box {
        IconButton(
          onClick = { menuExpanded = true },
          modifier = Modifier.testTag("custom_field_menu_${fieldDef.key}"),
        ) {
          Icon(
            imageVector = Icons.Outlined.MoreVert,
            contentDescription = stringResource(R.string.order_flow_manage_field_cd, fieldDef.label),
          )
        }
        DropdownMenu(
          expanded = menuExpanded,
          onDismissRequest = { menuExpanded = false },
        ) {
          DropdownMenuItem(
            text = { Text(text = stringResource(R.string.order_flow_action_move_up)) },
            leadingIcon = { Icon(Icons.Outlined.ArrowUpward, contentDescription = null) },
            enabled = canMoveUp,
            onClick = {
              menuExpanded = false
              onMoveUp()
            },
          )
          DropdownMenuItem(
            text = { Text(text = stringResource(R.string.order_flow_action_move_down)) },
            leadingIcon = { Icon(Icons.Outlined.ArrowDownward, contentDescription = null) },
            enabled = canMoveDown,
            onClick = {
              menuExpanded = false
              onMoveDown()
            },
          )
          DropdownMenuItem(
            text = { Text(text = stringResource(R.string.order_flow_action_rename)) },
            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
            onClick = {
              menuExpanded = false
              onRename()
            },
          )
          DropdownMenuItem(
            text = { Text(text = stringResource(R.string.order_flow_action_hide)) },
            leadingIcon = { Icon(Icons.Outlined.VisibilityOff, contentDescription = null) },
            onClick = {
              menuExpanded = false
              onHide()
            },
          )
        }
      }
    }

    OrderFlowFieldControl(
      fieldKey = fieldDef.key,
      label = fieldDef.label,
      valueType = fieldDef.valueType,
      choices = fieldDef.choices,
      multiline = false,
      currentValue = currentValue,
      suggestedDeltaText = null,
      onTextChange = onTextChange,
      onBoolChange = onBoolChange,
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun OrderFlowFieldControl(
  fieldKey: String,
  label: String,
  valueType: ObservationValueType,
  choices: List<String>,
  multiline: Boolean,
  currentValue: OrderFlowInputValue,
  suggestedDeltaText: String?,
  onTextChange: (String) -> Unit,
  onBoolChange: (Boolean?) -> Unit,
) {
  when (valueType) {
    ObservationValueType.NUMBER -> {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        OutlinedTextField(
          value = currentValue.textValue,
          onValueChange = { raw -> onTextChange(sanitizeDecimalInput(raw, allowNegative = true)) },
          label = { Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("of_field_$fieldKey"),
        )
        if (suggestedDeltaText != null) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = stringResource(R.string.order_flow_suggested_delta, suggestedDeltaText),
              style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier
                .weight(1f)
                .testTag("of_suggested_delta_text"),
            )
            TextButton(
              onClick = { onTextChange(suggestedDeltaText) },
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .testTag("of_use_suggested_delta_button"),
            ) {
              Text(text = stringResource(R.string.order_flow_use_suggested))
            }
          }
        }
      }
    }

    ObservationValueType.TEXT -> {
      OutlinedTextField(
        value = currentValue.textValue,
        onValueChange = onTextChange,
        label = { Text(text = label) },
        singleLine = !multiline,
        modifier = Modifier
          .fillMaxWidth()
          .then(if (multiline) Modifier.heightIn(min = 84.dp) else Modifier)
          .testTag("of_field_$fieldKey"),
      )
    }

    ObservationValueType.YES_NO -> {
      val options = listOf<Pair<Boolean?, Int>>(
        null to R.string.order_flow_bool_unset,
        true to R.string.order_flow_bool_yes,
        false to R.string.order_flow_bool_no,
      )
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        SingleChoiceSegmentedButtonRow(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("of_field_$fieldKey"),
        ) {
          options.forEachIndexed { index, (optionValue, labelRes) ->
            SegmentedButton(
              selected = currentValue.boolValue == optionValue,
              onClick = { onBoolChange(optionValue) },
              shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
              label = {
                Text(
                  text = stringResource(labelRes),
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              modifier = Modifier.testTag("of_field_${fieldKey}_${optionValue?.toString() ?: "unset"}"),
            )
          }
        }
      }
    }

    ObservationValueType.CHOICE -> {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
          modifier = Modifier.testTag("of_field_$fieldKey"),
        ) {
          choices.forEach { choice ->
            val selected = currentValue.textValue.equals(choice, ignoreCase = true)
            FilterChip(
              selected = selected,
              onClick = { onTextChange(if (selected) "" else choice) },
              label = { Text(text = choice) },
            )
          }
        }
      }
    }
  }
}
