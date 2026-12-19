package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AssetClass
import com.example.model.ForgivingNumberParser
import com.example.model.STANDARD_TRADE_EMOTIONS
import com.example.model.STANDARD_TRADE_MISTAKES
import com.example.model.TradeCalculator
import com.example.model.TradeComputedMetrics
import com.example.model.TradeDirection
import com.example.model.TradeEmotionCodec
import com.example.model.TradeEmotionSlot
import com.example.model.TradeOutcome
import com.example.model.TradeSessionClassifier
import com.example.model.TradeStatus
import com.example.model.TradingSession
import com.example.ui.TradeExecSectionState
import com.example.ui.TradeFormState
import com.example.ui.TradeIdSectionState
import com.example.ui.TradePsychSectionState
import com.example.ui.TradeReviewSectionState
import com.example.ui.theme.LocalTradeColors
import java.math.BigDecimal
import kotlin.math.roundToInt

@Composable
fun CollapsibleTradeSectionCard(
  stepNumber: Int,
  title: String,
  summary: String?,
  expanded: Boolean,
  onToggleExpanded: () -> Unit,
  headerTestTag: String,
  content: @Composable ColumnScope.() -> Unit,
) {
  val rotation by animateFloatAsState(
    targetValue = if (expanded) 180f else 0f,
    animationSpec = tween(durationMillis = 200),
    label = "section_chevron_rotation",
  )

  Card(
    modifier = Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    shape = MaterialTheme.shapes.medium,
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .defaultMinSize(minHeight = 56.dp)
          .clickable(onClick = onToggleExpanded)
          .padding(horizontal = 16.dp, vertical = 14.dp)
          .testTag(headerTestTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = stepNumber.toString(),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          if (!expanded && !summary.isNullOrBlank()) {
            Text(
              text = summary,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Icon(
          imageVector = Icons.Outlined.ExpandMore,
          contentDescription = stringResource(
            if (expanded) R.string.trade_section_collapse_cd else R.string.trade_section_expand_cd,
          ),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.rotate(rotation),
        )
      }

      if (expanded) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 18.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          content()
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TradeIdentificationSectionContent(
  state: TradeIdSectionState,
  formResetKey: Any,
  onOpenTradeDatePicker: () -> Unit,
  onUpdate: ((TradeFormState) -> TradeFormState) -> Unit,
  onSelectSessionManual: (TradingSession?) -> Unit,
  onSetInKillZoneManual: (Boolean) -> Unit,
  onResetSessionToAuto: () -> Unit,
) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(MaterialTheme.shapes.small)
      .clickable(onClick = onOpenTradeDatePicker)
      .testTag("trade_date_picker_row"),
    color = MaterialTheme.colorScheme.surfaceContainer,
    shape = MaterialTheme.shapes.small,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 52.dp)
        .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = Icons.Outlined.CalendarToday,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(18.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.trade_field_date_required),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = TradeSessionClassifier.formatKarachiDate(state.tradeDateMillis),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      Text(
        text = stringResource(R.string.entries_custom_date_pick),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
      )
    }
  }

  DebouncedOutlinedTextField(
    value = state.instrument,
    onCommit = { value ->
      onUpdate { it.copy(instrument = value, showInstrumentError = false) }
    },
    resetKey = formResetKey,
    label = { Text(text = stringResource(R.string.trade_field_instrument_required)) },
    placeholder = { Text(text = stringResource(R.string.trade_field_instrument_hint)) },
    isError = state.showInstrumentError,
    supportingText = if (state.showInstrumentError) {
      { Text(text = stringResource(R.string.trade_instrument_required_error)) }
    } else {
      null
    },
    singleLine = true,
    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("trade_instrument_input"),
  )

  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(
      text = stringResource(R.string.trade_field_direction_required),
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    SingleChoiceSegmentedButtonRow(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("trade_direction_selector"),
    ) {
      TradeDirection.entries.forEachIndexed { index, direction ->
        SegmentedButton(
          selected = state.direction == direction,
          onClick = { onUpdate { it.copy(direction = direction) } },
          shape = SegmentedButtonDefaults.itemShape(
            index = index,
            count = TradeDirection.entries.size,
          ),
          label = { Text(text = stringResource(direction.labelRes)) },
          modifier = Modifier.testTag("trade_direction_${direction.name.lowercase()}"),
        )
      }
    }
  }

  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(
      text = stringResource(R.string.trade_field_asset_class),
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      AssetClass.entries.forEach { assetClass ->
        val selected = state.assetClass == assetClass
        FilterChip(
          selected = selected,
          onClick = {
            onUpdate { it.copy(assetClass = if (selected) null else assetClass) }
          },
          label = { Text(text = stringResource(assetClass.labelRes)) },
          modifier = Modifier.testTag("trade_asset_${assetClass.name.lowercase()}"),
        )
      }
    }
  }

  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(
      text = stringResource(R.string.trade_field_status),
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      TradeStatus.entries.forEach { status ->
        FilterChip(
          selected = state.status == status,
          onClick = { onUpdate { it.copy(status = status) } },
          label = { Text(text = stringResource(status.labelRes)) },
          modifier = Modifier.testTag("trade_status_${status.name.lowercase()}"),
        )
      }
    }
  }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    DebouncedOutlinedTextField(
      value = state.broker,
      onCommit = { value -> onUpdate { it.copy(broker = value) } },
      resetKey = formResetKey,
      label = { Text(text = stringResource(R.string.trade_field_broker)) },
      singleLine = true,
      modifier = Modifier
        .weight(1f)
        .testTag("trade_broker_input"),
    )
    DebouncedOutlinedTextField(
      value = state.account,
      onCommit = { value -> onUpdate { it.copy(account = value) } },
      resetKey = formResetKey,
      label = { Text(text = stringResource(R.string.trade_field_account)) },
      singleLine = true,
      modifier = Modifier
        .weight(1f)
        .testTag("trade_account_input"),
    )
  }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    DebouncedOutlinedTextField(
      value = state.strategy,
      onCommit = { value -> onUpdate { it.copy(strategy = value) } },
      resetKey = formResetKey,
      label = { Text(text = stringResource(R.string.trade_field_strategy)) },
      singleLine = true,
      modifier = Modifier
        .weight(1f)
        .testTag("trade_strategy_input"),
    )
    DebouncedOutlinedTextField(
      value = state.setup,
      onCommit = { value -> onUpdate { it.copy(setup = value) } },
      resetKey = formResetKey,
      label = { Text(text = stringResource(R.string.trade_field_setup)) },
      singleLine = true,
      modifier = Modifier
        .weight(1f)
        .testTag("trade_setup_input"),
    )
  }

  DebouncedOutlinedTextField(
    value = state.tradeCode,
    onCommit = { value -> onUpdate { it.copy(tradeCode = value) } },
    resetKey = formResetKey,
    label = { Text(text = stringResource(R.string.trade_field_code)) },
    singleLine = true,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("trade_code_input"),
  )

  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.trade_field_session),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = stringResource(
            if (state.isSessionOverridden) {
              R.string.trade_session_mode_manual
            } else {
              R.string.trade_session_mode_auto
            },
          ),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (state.isSessionOverridden) {
        TextButton(
          onClick = onResetSessionToAuto,
          modifier = Modifier.testTag("trade_session_auto_button"),
        ) {
          Text(text = stringResource(R.string.trade_session_reset_auto))
        }
      }
    }

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      FilterChip(
        selected = state.session == null,
        onClick = { onSelectSessionManual(null) },
        label = { Text(text = stringResource(R.string.trade_session_off)) },
        modifier = Modifier.testTag("trade_session_chip_off"),
      )
      TradingSession.entries.forEach { session ->
        FilterChip(
          selected = state.session == session,
          onClick = { onSelectSessionManual(session) },
          label = { Text(text = stringResource(session.labelRes)) },
          modifier = Modifier.testTag("trade_session_chip_${session.name.lowercase()}"),
        )
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 48.dp)
        .toggleable(
          value = state.inKillZone,
          role = Role.Switch,
          onValueChange = onSetInKillZoneManual,
        ),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = stringResource(R.string.trade_field_in_kill_zone),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Switch(
        checked = state.inKillZone,
        onCheckedChange = null,
        modifier = Modifier.testTag("trade_in_kill_zone_switch"),
      )
    }
  }
}

@Composable
fun TradeExecutionSectionContent(
  state: TradeExecSectionState,
  metrics: TradeComputedMetrics,
  formResetKey: Any,
  onUpdate: ((TradeFormState) -> TradeFormState) -> Unit,
  onPickEntryTime: () -> Unit,
  onClearEntryTime: () -> Unit,
  onPickExitTime: () -> Unit,
  onClearExitTime: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    DecimalInputField(
      value = state.entryPriceText,
      onValueChange = { v -> onUpdate { it.copy(entryPriceText = v) } },
      resetKey = formResetKey,
      label = stringResource(R.string.trade_field_entry_price),
      allowNegative = false,
      modifier = Modifier
        .weight(1f)
        .testTag("trade_entry_price_input"),
    )
    DecimalInputField(
      value = state.exitPriceText,
      onValueChange = { v -> onUpdate { it.copy(exitPriceText = v) } },
      resetKey = formResetKey,
      label = stringResource(R.string.trade_field_exit_price),
      allowNegative = false,
      modifier = Modifier
        .weight(1f)
        .testTag("trade_exit_price_input"),
    )
  }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    DecimalInputField(
      value = state.stopLossText,
      onValueChange = { v -> onUpdate { it.copy(stopLossText = v) } },
      resetKey = formResetKey,
      label = stringResource(R.string.trade_field_stop_loss),
      allowNegative = false,
      modifier = Modifier
        .weight(1f)
        .testTag("trade_stop_loss_input"),
    )
    DecimalInputField(
      value = state.takeProfitText,
      onValueChange = { v -> onUpdate { it.copy(takeProfitText = v) } },
      resetKey = formResetKey,
      label = stringResource(R.string.trade_field_take_profit),
      allowNegative = false,
      modifier = Modifier
        .weight(1f)
        .testTag("trade_take_profit_input"),
    )
  }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    DecimalInputField(
      value = state.sizeText,
      onValueChange = { v -> onUpdate { it.copy(sizeText = v) } },
      resetKey = formResetKey,
      label = stringResource(R.string.trade_field_size),
      allowNegative = false,
      allowSuffixes = true,
      modifier = Modifier
        .weight(1f)
        .testTag("trade_size_input"),
    )
    DecimalInputField(
      value = state.pointValueText,
      onValueChange = { v -> onUpdate { it.copy(pointValueText = v) } },
      resetKey = formResetKey,
      label = stringResource(R.string.trade_field_point_value),
      allowNegative = false,
      modifier = Modifier
        .weight(1f)
        .testTag("trade_point_value_input"),
    )
  }

  DateTimePickerRow(
    label = stringResource(R.string.trade_field_entry_time),
    valueMillis = state.entryTimeMillis,
    onPick = onPickEntryTime,
    onClear = onClearEntryTime,
    rowTestTag = "trade_entry_time_row",
    clearCd = stringResource(R.string.trade_clear_entry_time_cd),
  )

  DateTimePickerRow(
    label = stringResource(R.string.trade_field_exit_time),
    valueMillis = state.exitTimeMillis,
    onPick = onPickExitTime,
    onClear = onClearExitTime,
    rowTestTag = "trade_exit_time_row",
    clearCd = stringResource(R.string.trade_clear_exit_time_cd),
  )

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    DecimalInputField(
      value = state.feesText,
      onValueChange = { v -> onUpdate { it.copy(feesText = v) } },
      resetKey = formResetKey,
      label = stringResource(R.string.trade_field_fees),
      allowNegative = false,
      allowSuffixes = true,
      modifier = Modifier
        .weight(1f)
        .testTag("trade_fees_input"),
    )
    DecimalInputField(
      value = state.slippageText,
      onValueChange = { v -> onUpdate { it.copy(slippageText = v) } },
      resetKey = formResetKey,
      label = stringResource(R.string.trade_field_slippage),
      allowNegative = true,
      modifier = Modifier
        .weight(1f)
        .testTag("trade_slippage_input"),
    )
  }

  Text(
    text = stringResource(R.string.trade_slippage_note),
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
  )

  DecimalInputField(
    value = state.accountSizeText,
    onValueChange = { v -> onUpdate { it.copy(accountSizeText = v) } },
    resetKey = formResetKey,
    label = stringResource(R.string.trade_field_account_size),
    allowNegative = false,
    allowSuffixes = true,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("trade_account_size_input"),
  )

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .defaultMinSize(minHeight = 48.dp)
      .toggleable(
        value = state.pnlIsManual,
        role = Role.Switch,
        onValueChange = { checked ->
          onUpdate { current ->
            val seed = if (checked && current.manualGrossPnlText.isBlank()) {
              TradeCalculator.normalizeForStorage(metrics.grossPnl).orEmpty()
            } else {
              current.manualGrossPnlText
            }
            current.copy(pnlIsManual = checked, manualGrossPnlText = seed)
          }
        },
      ),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = stringResource(R.string.trade_field_manual_pnl_switch),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Switch(
      checked = state.pnlIsManual,
      onCheckedChange = null,
      modifier = Modifier.testTag("trade_manual_pnl_switch"),
    )
  }

  if (state.pnlIsManual) {
    DecimalInputField(
      value = state.manualGrossPnlText,
      onValueChange = { v -> onUpdate { it.copy(manualGrossPnlText = v) } },
      resetKey = formResetKey,
      label = stringResource(R.string.trade_field_manual_gross_pnl),
      allowNegative = true,
      allowSuffixes = true,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("trade_manual_gross_pnl_input"),
    )
  }

  LiveMetricsSummaryPanel(
    metrics = metrics,
    pnlIsManual = state.pnlIsManual,
  )
}

@Composable
private fun LiveMetricsSummaryPanel(
  metrics: TradeComputedMetrics,
  pnlIsManual: Boolean,
) {
  val tradeColors = LocalTradeColors.current

  fun signedColor(value: BigDecimal?): Color = when {
    value == null -> Color.Unspecified
    value.compareTo(BigDecimal.ZERO) > 0 -> tradeColors.profit
    value.compareTo(BigDecimal.ZERO) < 0 -> tradeColors.loss
    else -> Color.Unspecified
  }

  val outcomeColor = when (metrics.outcome) {
    TradeOutcome.WIN -> tradeColors.profit
    TradeOutcome.LOSS -> tradeColors.loss
    TradeOutcome.BREAKEVEN, null -> Color.Unspecified
  }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("trade_live_metrics_panel"),
    color = MaterialTheme.colorScheme.surfaceContainer,
    shape = MaterialTheme.shapes.small,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = stringResource(R.string.trade_live_metrics_title),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
      )

      MetricPairRow(
        leftLabel = stringResource(R.string.trade_metric_duration),
        leftValue = TradeCalculator.formatDuration(metrics.durationMillis),
        rightLabel = stringResource(R.string.trade_metric_outcome),
        rightValue = metrics.outcome?.let { stringResource(it.labelRes) }
          ?: TradeCalculator.MISSING_DISPLAY,
        rightColor = outcomeColor,
      )

      MetricPairRow(
        leftLabel = stringResource(R.string.trade_metric_initial_risk),
        leftValue = TradeCalculator.formatAmount(metrics.initialRisk),
        rightLabel = stringResource(R.string.trade_metric_planned_rr),
        rightValue = TradeCalculator.formatR(metrics.plannedRr),
      )

      MetricPairRow(
        leftLabel = stringResource(
          if (pnlIsManual) R.string.trade_metric_gross_pnl_manual else R.string.trade_metric_gross_pnl,
        ),
        leftValue = TradeCalculator.formatAmount(metrics.grossPnl, signed = true),
        leftColor = signedColor(metrics.grossPnl),
        rightLabel = stringResource(R.string.trade_metric_net_pnl),
        rightValue = TradeCalculator.formatAmount(metrics.netPnl, signed = true),
        rightColor = signedColor(metrics.netPnl),
      )

      MetricPairRow(
        leftLabel = stringResource(R.string.trade_metric_realised_r),
        leftValue = TradeCalculator.formatR(metrics.realisedR, signed = true),
        leftColor = signedColor(metrics.realisedR),
        rightLabel = stringResource(R.string.trade_metric_return_pct),
        rightValue = TradeCalculator.formatPercent(metrics.returnPct),
        rightColor = signedColor(metrics.returnPct),
      )
    }
  }
}

@Composable
private fun MetricPairRow(
  leftLabel: String,
  leftValue: String,
  rightLabel: String,
  rightValue: String,
  leftColor: Color = Color.Unspecified,
  rightColor: Color = Color.Unspecified,
) {
  val defaultColor = MaterialTheme.colorScheme.onSurface
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = leftLabel,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = leftValue,
        style = MaterialTheme.typography.titleSmall.copy(
          fontWeight = FontWeight.SemiBold,
          fontFeatureSettings = "tnum",
        ),
        color = if (leftColor == Color.Unspecified) defaultColor else leftColor,
      )
    }
    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = rightLabel,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = rightValue,
        style = MaterialTheme.typography.titleSmall.copy(
          fontWeight = FontWeight.SemiBold,
          fontFeatureSettings = "tnum",
        ),
        color = if (rightColor == Color.Unspecified) defaultColor else rightColor,
      )
    }
  }
}

@Composable
fun TradePsychologySectionContent(
  state: TradePsychSectionState,
  formResetKey: Any,
  onToggleEmotion: (TradeEmotionSlot, String) -> Unit,
  onAddCustomEmotion: (TradeEmotionSlot, String) -> Unit,
  onUpdate: ((TradeFormState) -> TradeFormState) -> Unit,
) {
  val tradeColors = LocalTradeColors.current

  Text(
    text = stringResource(R.string.trade_emotions_group_label),
    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
    color = MaterialTheme.colorScheme.onSurface,
  )

  EmotionChipSelectorGroup(
    label = stringResource(R.string.trade_emotion_before),
    rawValue = state.preTradeEmotion,
    slot = TradeEmotionSlot.BEFORE,
    onToggleEmotion = onToggleEmotion,
    onAddCustomEmotion = onAddCustomEmotion,
  )

  EmotionChipSelectorGroup(
    label = stringResource(R.string.trade_emotion_during),
    rawValue = state.duringTradeEmotion,
    slot = TradeEmotionSlot.DURING,
    onToggleEmotion = onToggleEmotion,
    onAddCustomEmotion = onAddCustomEmotion,
  )

  EmotionChipSelectorGroup(
    label = stringResource(R.string.trade_emotion_after),
    rawValue = state.postTradeEmotion,
    slot = TradeEmotionSlot.AFTER,
    onToggleEmotion = onToggleEmotion,
    onAddCustomEmotion = onAddCustomEmotion,
  )

  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

  RatingSliderRow(
    label = stringResource(R.string.trade_field_confidence),
    value = state.confidence,
    minValue = 1,
    maxValue = 10,
    onValueChange = { score -> onUpdate { it.copy(confidence = score) } },
    onClear = { onUpdate { it.copy(confidence = null) } },
    sliderTestTag = "trade_confidence_slider",
    clearCd = stringResource(R.string.trade_clear_confidence_cd),
  )

  RatingSliderRow(
    label = stringResource(R.string.trade_field_patience),
    value = state.patience,
    minValue = 1,
    maxValue = 10,
    onValueChange = { score -> onUpdate { it.copy(patience = score) } },
    onClear = { onUpdate { it.copy(patience = null) } },
    sliderTestTag = "trade_patience_slider",
    clearCd = stringResource(R.string.trade_clear_patience_cd),
  )

  RatingSliderRow(
    label = stringResource(R.string.trade_field_focus),
    value = state.focus,
    minValue = 1,
    maxValue = 10,
    onValueChange = { score -> onUpdate { it.copy(focus = score) } },
    onClear = { onUpdate { it.copy(focus = null) } },
    sliderTestTag = "trade_focus_slider",
    clearCd = stringResource(R.string.trade_clear_focus_cd),
  )

  RatingSliderRow(
    label = stringResource(R.string.trade_field_stress),
    value = state.stress,
    minValue = 1,
    maxValue = 10,
    onValueChange = { score -> onUpdate { it.copy(stress = score) } },
    onClear = { onUpdate { it.copy(stress = null) } },
    sliderTestTag = "trade_stress_slider",
    clearCd = stringResource(R.string.trade_clear_stress_cd),
  )

  RatingSliderRow(
    label = stringResource(R.string.trade_field_energy),
    value = state.energy,
    minValue = 1,
    maxValue = 10,
    onValueChange = { score -> onUpdate { it.copy(energy = score) } },
    onClear = { onUpdate { it.copy(energy = null) } },
    sliderTestTag = "trade_energy_slider",
    clearCd = stringResource(R.string.trade_clear_energy_cd),
  )

  DebouncedOutlinedTextField(
    value = state.emotionalTrigger,
    onCommit = { v -> onUpdate { it.copy(emotionalTrigger = v) } },
    resetKey = formResetKey,
    label = { Text(text = stringResource(R.string.trade_field_emotional_trigger)) },
    singleLine = true,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("trade_emotional_trigger_input"),
  )

  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

  val checklistSummary = state.checklistSummary
  val counterContainer = when {
    checklistSummary.violationCount > 0 -> tradeColors.lossContainer
    checklistSummary.keptCount > 0 -> tradeColors.profitContainer
    else -> MaterialTheme.colorScheme.surfaceContainerHigh
  }
  val counterColor = when {
    checklistSummary.violationCount > 0 -> tradeColors.loss
    checklistSummary.keptCount > 0 -> tradeColors.profit
    else -> MaterialTheme.colorScheme.onSurfaceVariant
  }

  Surface(
    color = counterContainer,
    shape = MaterialTheme.shapes.small,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("trade_checklist_counter"),
  ) {
    Text(
      text = stringResource(
        R.string.trade_checklist_counter,
        checklistSummary.keptCount,
        checklistSummary.totalPositiveCount,
        checklistSummary.violationCount,
      ),
      style = MaterialTheme.typography.labelLarge.copy(
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum",
      ),
      color = counterColor,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
    )
  }

  Text(
    text = stringResource(R.string.trade_prep_group_label),
    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
    color = tradeColors.profit,
  )

  Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
    TradeCheckboxRow(
      label = stringResource(R.string.trade_check_plan_confirmed),
      checked = state.planConfirmed,
      accentColor = tradeColors.profit,
      onCheckedChange = { c -> onUpdate { it.copy(planConfirmed = c) } },
      testTag = "trade_check_plan_confirmed",
    )
    TradeCheckboxRow(
      label = stringResource(R.string.trade_check_market_prep),
      checked = state.marketPrepDone,
      accentColor = tradeColors.profit,
      onCheckedChange = { c -> onUpdate { it.copy(marketPrepDone = c) } },
      testTag = "trade_check_market_prep",
    )
    TradeCheckboxRow(
      label = stringResource(R.string.trade_check_setup_valid),
      checked = state.setupValid,
      accentColor = tradeColors.profit,
      onCheckedChange = { c -> onUpdate { it.copy(setupValid = c) } },
      testTag = "trade_check_setup_valid",
    )
  }

  Text(
    text = stringResource(R.string.trade_discipline_only_group_label),
    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
    color = tradeColors.profit,
  )

  Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
    TradeCheckboxRow(
      label = stringResource(R.string.trade_check_sizing_discipline),
      checked = state.sizingDiscipline,
      accentColor = tradeColors.profit,
      onCheckedChange = { c -> onUpdate { it.copy(sizingDiscipline = c) } },
      testTag = "trade_check_sizing_discipline",
    )
    TradeCheckboxRow(
      label = stringResource(R.string.trade_check_sl_adherence),
      checked = state.slAdherence,
      accentColor = tradeColors.profit,
      onCheckedChange = { c -> onUpdate { it.copy(slAdherence = c) } },
      testTag = "trade_check_sl_adherence",
    )
  }

  Text(
    text = stringResource(R.string.trade_violations_group_label),
    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
    color = tradeColors.loss,
  )

  Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
    TradeCheckboxRow(
      label = stringResource(R.string.trade_check_rule_violation),
      checked = state.ruleViolation,
      accentColor = tradeColors.loss,
      onCheckedChange = { c -> onUpdate { it.copy(ruleViolation = c) } },
      testTag = "trade_check_rule_violation",
    )
    TradeCheckboxRow(
      label = stringResource(R.string.trade_check_fomo),
      checked = state.fomo,
      accentColor = tradeColors.loss,
      onCheckedChange = { c -> onUpdate { it.copy(fomo = c) } },
      testTag = "trade_check_fomo",
    )
    TradeCheckboxRow(
      label = stringResource(R.string.trade_check_revenge),
      checked = state.revengeTrading,
      accentColor = tradeColors.loss,
      onCheckedChange = { c -> onUpdate { it.copy(revengeTrading = c) } },
      testTag = "trade_check_revenge",
    )
    TradeCheckboxRow(
      label = stringResource(R.string.trade_check_overtrading),
      checked = state.overtrading,
      accentColor = tradeColors.loss,
      onCheckedChange = { c -> onUpdate { it.copy(overtrading = c) } },
      testTag = "trade_check_overtrading",
    )
  }

  DebouncedOutlinedTextField(
    value = state.executionNotes,
    onCommit = { v -> onUpdate { it.copy(executionNotes = v) } },
    resetKey = formResetKey,
    label = { Text(text = stringResource(R.string.trade_field_execution_notes)) },
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 104.dp)
      .testTag("trade_execution_notes_input"),
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmotionChipSelectorGroup(
  label: String,
  rawValue: String,
  slot: TradeEmotionSlot,
  onToggleEmotion: (TradeEmotionSlot, String) -> Unit,
  onAddCustomEmotion: (TradeEmotionSlot, String) -> Unit,
) {
  val selectedList = remember(rawValue) { TradeEmotionCodec.parse(rawValue) }
  val customEmotions = remember(selectedList) {
    selectedList.filter { selected ->
      STANDARD_TRADE_EMOTIONS.none { it.equals(selected, ignoreCase = true) }
    }
  }
  var showCustomInput by rememberSaveable(slot.name) { mutableStateOf(false) }
  var customEmotionText by rememberSaveable(slot.name) { mutableStateOf("") }
  val slotTag = slot.name.lowercase()

  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (selectedList.isNotEmpty()) {
        Text(
          text = selectedList.size.toString(),
          style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = "tnum",
          ),
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      STANDARD_TRADE_EMOTIONS.forEach { emotion ->
        val selected = selectedList.any { it.equals(emotion, ignoreCase = true) }
        FilterChip(
          selected = selected,
          onClick = { onToggleEmotion(slot, emotion) },
          label = { Text(text = emotion) },
          modifier = Modifier.testTag("trade_emotion_${slotTag}_${emotion.lowercase()}"),
        )
      }
      customEmotions.forEach { custom ->
        FilterChip(
          selected = true,
          onClick = { onToggleEmotion(slot, custom) },
          label = { Text(text = custom) },
          trailingIcon = {
            Icon(
              imageVector = Icons.Outlined.Close,
              contentDescription = stringResource(R.string.trade_emotion_remove_cd, custom),
              modifier = Modifier.size(16.dp),
            )
          },
          modifier = Modifier.testTag("trade_emotion_${slotTag}_custom_${custom.lowercase()}"),
        )
      }
      FilterChip(
        selected = showCustomInput,
        onClick = { showCustomInput = !showCustomInput },
        leadingIcon = {
          Icon(
            imageVector = Icons.Outlined.Add,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
        },
        label = { Text(text = stringResource(R.string.trade_emotion_add_custom)) },
        modifier = Modifier.testTag("trade_emotion_${slotTag}_add_custom_toggle"),
      )
    }

    if (showCustomInput) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = customEmotionText,
          onValueChange = { customEmotionText = it },
          label = { Text(text = stringResource(R.string.trade_emotion_custom_hint)) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            imeAction = ImeAction.Done,
          ),
          keyboardActions = KeyboardActions(
            onDone = {
              if (customEmotionText.isNotBlank()) {
                onAddCustomEmotion(slot, customEmotionText)
                customEmotionText = ""
                showCustomInput = false
              }
            },
          ),
          modifier = Modifier
            .weight(1f)
            .testTag("trade_emotion_${slotTag}_custom_input"),
        )
        OutlinedButton(
          onClick = {
            onAddCustomEmotion(slot, customEmotionText)
            customEmotionText = ""
            showCustomInput = false
          },
          enabled = customEmotionText.isNotBlank(),
          modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag("trade_emotion_${slotTag}_custom_add_button"),
        ) {
          Text(text = stringResource(R.string.trade_add_mistake_button))
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TradeReviewSectionContent(
  state: TradeReviewSectionState,
  formResetKey: Any,
  onToggleMistake: (String) -> Unit,
  onAddCustomMistake: (String) -> Unit,
  onUpdate: ((TradeFormState) -> TradeFormState) -> Unit,
) {
  var customMistakeInput by rememberSaveable { mutableStateOf("") }
  val customMistakes = state.mistakes.filter { selected ->
    STANDARD_TRADE_MISTAKES.none { it.equals(selected, ignoreCase = true) }
  }

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(
      text = stringResource(R.string.trade_field_mistakes),
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      STANDARD_TRADE_MISTAKES.forEach { tag ->
        val selected = state.mistakes.any { it.equals(tag, ignoreCase = true) }
        FilterChip(
          selected = selected,
          onClick = { onToggleMistake(tag) },
          label = { Text(text = tag) },
        )
      }
      customMistakes.forEach { custom ->
        FilterChip(
          selected = true,
          onClick = { onToggleMistake(custom) },
          label = { Text(text = custom) },
          trailingIcon = {
            Icon(
              imageVector = Icons.Outlined.Close,
              contentDescription = stringResource(R.string.trade_remove_mistake_cd, custom),
              modifier = Modifier.size(16.dp),
            )
          },
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedTextField(
        value = customMistakeInput,
        onValueChange = { customMistakeInput = it },
        label = { Text(text = stringResource(R.string.trade_custom_mistake_hint)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(
          onDone = {
            if (customMistakeInput.isNotBlank()) {
              onAddCustomMistake(customMistakeInput)
              customMistakeInput = ""
            }
          },
        ),
        modifier = Modifier
          .weight(1f)
          .testTag("trade_custom_mistake_input"),
      )
      OutlinedButton(
        onClick = {
          onAddCustomMistake(customMistakeInput)
          customMistakeInput = ""
        },
        enabled = customMistakeInput.isNotBlank(),
        modifier = Modifier
          .defaultMinSize(minHeight = 48.dp)
          .testTag("trade_add_mistake_button"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Add,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = stringResource(R.string.trade_add_mistake_button))
      }
    }
  }

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
      text = stringResource(R.string.trade_field_mistake_impact),
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    SingleChoiceSegmentedButtonRow(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("trade_mistake_impact_sign_toggle"),
    ) {
      SegmentedButton(
        selected = state.mistakeImpactIsLoss,
        onClick = { onUpdate { it.copy(mistakeImpactIsLoss = true) } },
        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
        label = { Text(text = stringResource(R.string.trade_mistake_impact_loss)) },
        modifier = Modifier
          .defaultMinSize(minHeight = 48.dp)
          .testTag("trade_mistake_impact_loss"),
      )
      SegmentedButton(
        selected = !state.mistakeImpactIsLoss,
        onClick = { onUpdate { it.copy(mistakeImpactIsLoss = false) } },
        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
        label = { Text(text = stringResource(R.string.trade_mistake_impact_gain)) },
        modifier = Modifier
          .defaultMinSize(minHeight = 48.dp)
          .testTag("trade_mistake_impact_gain"),
      )
    }
    DecimalInputField(
      value = state.mistakeImpactText,
      onValueChange = { v -> onUpdate { it.copy(mistakeImpactText = v) } },
      resetKey = formResetKey,
      label = stringResource(R.string.trade_field_mistake_impact),
      allowNegative = false,
      allowSuffixes = true,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("trade_mistake_impact_input"),
    )
  }

  DebouncedOutlinedTextField(
    value = state.dailyRiskLimitStatus,
    onCommit = { v -> onUpdate { it.copy(dailyRiskLimitStatus = v) } },
    resetKey = formResetKey,
    label = { Text(text = stringResource(R.string.trade_field_daily_risk_status)) },
    placeholder = { Text(text = stringResource(R.string.trade_field_daily_risk_hint)) },
    singleLine = true,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("trade_daily_risk_status_input"),
  )

  DebouncedOutlinedTextField(
    value = state.mistakesRootCause,
    onCommit = { v -> onUpdate { it.copy(mistakesRootCause = v) } },
    resetKey = formResetKey,
    label = { Text(text = stringResource(R.string.trade_field_root_cause)) },
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 96.dp)
      .testTag("trade_root_cause_input"),
  )
}

@Composable
private fun DecimalInputField(
  value: String,
  onValueChange: (String) -> Unit,
  resetKey: Any,
  label: String,
  allowNegative: Boolean,
  allowSuffixes: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val hintState = rememberRejectedCharsHint()
  DebouncedOutlinedTextField(
    value = value,
    onCommit = onValueChange,
    onRawValueChange = { raw ->
      if (ForgivingNumberParser.sanitize(raw, allowNegative = allowNegative, allowSuffixes = allowSuffixes).hadRejectedChars) {
        hintState.trigger()
      }
    },
    onFocusLost = if (allowSuffixes) {
      { text -> ForgivingNumberParser.expandSuffixOnBlur(text, allowNegative = allowNegative) }
    } else {
      null
    },
    resetKey = resetKey,
    label = { Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
    supportingText = if (hintState.isVisible) {
      {
        Text(
          text = stringResource(R.string.numeric_input_hint_numbers_only),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    } else {
      null
    },
    singleLine = true,
    keyboardOptions = KeyboardOptions(
      keyboardType = if (allowNegative) KeyboardType.Text else KeyboardType.Decimal,
    ),
    modifier = modifier,
  )
}

@Composable
private fun DateTimePickerRow(
  label: String,
  valueMillis: Long?,
  onPick: () -> Unit,
  onClear: () -> Unit,
  rowTestTag: String,
  clearCd: String,
) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(MaterialTheme.shapes.small)
      .clickable(onClick = onPick)
      .testTag(rowTestTag),
    color = MaterialTheme.colorScheme.surfaceContainer,
    shape = MaterialTheme.shapes.small,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 52.dp)
        .padding(start = 14.dp, end = if (valueMillis != null) 4.dp else 14.dp, top = 8.dp, bottom = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = Icons.Outlined.Schedule,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(18.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = valueMillis?.let { TradeSessionClassifier.formatKarachiDateTime(it) }
            ?: stringResource(R.string.trade_time_not_set),
          style = MaterialTheme.typography.bodyMedium,
          color = if (valueMillis != null) {
            MaterialTheme.colorScheme.onSurface
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          },
        )
      }
      if (valueMillis != null) {
        IconButton(onClick = onClear) {
          Icon(
            imageVector = Icons.Outlined.Close,
            contentDescription = clearCd,
          )
        }
      } else {
        Text(
          text = stringResource(R.string.trade_time_set_button),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}

@Composable
internal fun RatingSliderRow(
  label: String,
  value: Int?,
  minValue: Int = 1,
  maxValue: Int = 10,
  onValueChange: (Int) -> Unit,
  onClear: () -> Unit,
  sliderTestTag: String,
  clearCd: String,
) {
  val midpoint = (minValue + maxValue) / 2f
  val steps = (maxValue - minValue - 1).coerceAtLeast(0)

  Column(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 40.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = if (value != null) {
            "$value/$maxValue"
          } else {
            stringResource(R.string.trade_rating_not_set)
          },
          style = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = "tnum",
          ),
          color = if (value != null) {
            MaterialTheme.colorScheme.primary
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          },
        )
        if (value != null) {
          IconButton(onClick = onClear) {
            Icon(
              imageVector = Icons.Outlined.Close,
              contentDescription = clearCd,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
    Slider(
      value = (value?.toFloat() ?: midpoint),
      onValueChange = { raw -> onValueChange(raw.roundToInt().coerceIn(minValue, maxValue)) },
      valueRange = minValue.toFloat()..maxValue.toFloat(),
      steps = steps,
      colors = if (value == null) {
        SliderDefaults.colors(
          thumbColor = MaterialTheme.colorScheme.outline,
          activeTrackColor = MaterialTheme.colorScheme.outlineVariant,
        )
      } else {
        SliderDefaults.colors()
      },
      modifier = Modifier
        .fillMaxWidth()
        .testTag(sliderTestTag),
    )
  }
}

@Composable
private fun TradeCheckboxRow(
  label: String,
  checked: Boolean,
  accentColor: Color,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .defaultMinSize(minHeight = 48.dp)
      .clip(MaterialTheme.shapes.small)
      .toggleable(
        value = checked,
        role = Role.Checkbox,
        onValueChange = onCheckedChange,
      )
      .padding(horizontal = 4.dp)
      .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Checkbox(
      checked = checked,
      onCheckedChange = null,
      colors = CheckboxDefaults.colors(
        checkedColor = accentColor,
        checkmarkColor = Color.White,
      ),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = if (checked) accentColor else MaterialTheme.colorScheme.onSurface,
    )
  }
}
