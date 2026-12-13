package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.PlanFollowed
import com.example.model.TradeCalculator
import com.example.model.TradeGrade
import com.example.model.TradeOutcome
import com.example.model.WouldRetake
import com.example.ui.TradeFormState
import com.example.ui.TradeResultReviewSectionState
import com.example.ui.TradeResultStripState
import com.example.ui.theme.LocalTradeColors
import java.math.BigDecimal

@Composable
fun TradeResultStrip(
  state: TradeResultStripState,
  modifier: Modifier = Modifier,
) {
  val tradeColors = LocalTradeColors.current

  val outcomeBg = when (state.outcome) {
    TradeOutcome.WIN -> tradeColors.profitContainer
    TradeOutcome.LOSS -> tradeColors.lossContainer
    TradeOutcome.BREAKEVEN, null -> MaterialTheme.colorScheme.surfaceContainerHigh
  }
  val outcomeFg = when (state.outcome) {
    TradeOutcome.WIN -> tradeColors.profit
    TradeOutcome.LOSS -> tradeColors.loss
    TradeOutcome.BREAKEVEN, null -> MaterialTheme.colorScheme.onSurfaceVariant
  }

  val pnlColor = when {
    state.netPnl == null -> MaterialTheme.colorScheme.onSurfaceVariant
    state.netPnl.compareTo(BigDecimal.ZERO) > 0 -> tradeColors.profit
    state.netPnl.compareTo(BigDecimal.ZERO) < 0 -> tradeColors.loss
    else -> MaterialTheme.colorScheme.onSurface
  }

  val (gradeBg, gradeFg) = gradeBadgeColors(state.tradeGrade)

  val sessionBase = state.session?.let { stringResource(it.labelRes) }
    ?: stringResource(R.string.trade_session_off)
  val sessionDisplay = if (state.inKillZone) {
    stringResource(R.string.trade_session_with_kz, sessionBase)
  } else {
    sessionBase
  }

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("trade_result_strip"),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            color = outcomeBg,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.testTag("trade_result_strip_outcome"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Text(
                text = state.outcome?.let { stringResource(it.labelRes) }
                  ?: TradeCalculator.MISSING_DISPLAY,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = outcomeFg,
              )
              if (state.outcomeManual && state.outcome != null) {
                Text(
                  text = stringResource(R.string.trade_outcome_manual_badge),
                  style = MaterialTheme.typography.labelSmall,
                  color = outcomeFg.copy(alpha = 0.85f),
                )
              }
            }
          }

          Surface(
            color = gradeBg,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.testTag("trade_result_strip_grade"),
          ) {
            Text(
              text = state.tradeGrade?.let {
                stringResource(R.string.trade_grade_badge, it.name)
              } ?: "${stringResource(R.string.trade_result_strip_grade)} ${TradeCalculator.MISSING_DISPLAY}",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = gradeFg,
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            )
          }
        }

        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = TradeCalculator.formatAmount(state.netPnl, signed = true),
            style = MaterialTheme.typography.titleMedium.copy(
              fontWeight = FontWeight.SemiBold,
              fontFeatureSettings = "tnum",
            ),
            color = pnlColor,
            maxLines = 1,
            modifier = Modifier.testTag("trade_result_strip_net_pnl"),
          )
          Text(
            text = TradeCalculator.formatR(state.realisedR, signed = true),
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            color = pnlColor,
            maxLines = 1,
            modifier = Modifier.testTag("trade_result_strip_realised_r"),
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.trade_result_strip_session),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = sessionDisplay,
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
          color = if (state.inKillZone) {
            MaterialTheme.colorScheme.primary
          } else {
            MaterialTheme.colorScheme.onSurface
          },
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.testTag("trade_result_strip_session"),
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TradeResultReviewSectionContent(
  state: TradeResultReviewSectionState,
  suggestedOutcome: TradeOutcome?,
  formResetKey: Any,
  onSelectManualOutcome: (TradeOutcome) -> Unit,
  onResetOutcomeToAuto: () -> Unit,
  onUpdate: ((TradeFormState) -> TradeFormState) -> Unit,
) {
  val tradeColors = LocalTradeColors.current

  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.trade_result_label),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = if (suggestedOutcome != null) {
            stringResource(R.string.trade_result_auto_hint, stringResource(suggestedOutcome.labelRes))
          } else {
            stringResource(R.string.trade_result_auto_unavailable)
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (state.outcomeManual) {
        TextButton(
          onClick = onResetOutcomeToAuto,
          modifier = Modifier.testTag("trade_outcome_use_auto_button"),
        ) {
          Text(text = stringResource(R.string.trade_session_reset_auto))
        }
      }
    }

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      TradeOutcome.entries.forEach { option ->
        val isSelected = if (state.outcomeManual) {
          state.manualOutcome == option
        } else {
          suggestedOutcome == option
        }
        val isAutoHighlighted = !state.outcomeManual && suggestedOutcome == option
        val (selectedBg, selectedFg) = when (option) {
          TradeOutcome.WIN -> tradeColors.profitContainer to tradeColors.profit
          TradeOutcome.LOSS -> tradeColors.lossContainer to tradeColors.loss
          TradeOutcome.BREAKEVEN ->
            MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        }
        val label = if (isAutoHighlighted) {
          "${stringResource(option.labelRes)} · ${stringResource(R.string.trade_outcome_auto_badge)}"
        } else {
          stringResource(option.labelRes)
        }
        FilterChip(
          selected = isSelected,
          onClick = { onSelectManualOutcome(option) },
          label = { Text(text = label) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = selectedBg,
            selectedLabelColor = selectedFg,
          ),
          modifier = Modifier.testTag("trade_outcome_chip_${option.name.lowercase()}"),
        )
      }
    }
  }

  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(
      text = stringResource(R.string.trade_plan_followed_label),
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      PlanFollowed.entries.forEach { option ->
        val selected = state.planFollowed == option
        FilterChip(
          selected = selected,
          onClick = {
            onUpdate { it.copy(planFollowed = if (selected) null else option) }
          },
          label = { Text(text = stringResource(option.labelRes)) },
          modifier = Modifier.testTag("trade_plan_followed_${option.name.lowercase()}"),
        )
      }
    }
  }

  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(
      text = stringResource(R.string.trade_would_retake_label),
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      WouldRetake.entries.forEach { option ->
        val selected = state.wouldRetake == option
        FilterChip(
          selected = selected,
          onClick = {
            onUpdate { it.copy(wouldRetake = if (selected) null else option) }
          },
          label = { Text(text = stringResource(option.labelRes)) },
          modifier = Modifier.testTag("trade_would_retake_${option.name.lowercase()}"),
        )
      }
    }
  }

  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(
      text = stringResource(R.string.trade_grade_label),
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      TradeGrade.entries.forEach { grade ->
        val selected = state.tradeGrade == grade
        val (gradeBg, gradeFg) = gradeBadgeColors(grade)
        FilterChip(
          selected = selected,
          onClick = {
            onUpdate { it.copy(tradeGrade = if (selected) null else grade) }
          },
          label = { Text(text = stringResource(grade.labelRes)) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = gradeBg,
            selectedLabelColor = gradeFg,
          ),
          modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag("trade_grade_chip_${grade.name.lowercase()}"),
        )
      }
    }
  }

  DebouncedOutlinedTextField(
    value = state.overallReview,
    onCommit = { v -> onUpdate { it.copy(overallReview = v) } },
    resetKey = formResetKey,
    label = { Text(text = stringResource(R.string.trade_field_overall_review)) },
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 96.dp)
      .testTag("trade_overall_review_input"),
  )

  DebouncedOutlinedTextField(
    value = state.didWell,
    onCommit = { v -> onUpdate { it.copy(didWell = v) } },
    resetKey = formResetKey,
    label = { Text(text = stringResource(R.string.trade_field_did_well)) },
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 96.dp)
      .testTag("trade_did_well_input"),
  )

  DebouncedOutlinedTextField(
    value = state.wouldChange,
    onCommit = { v -> onUpdate { it.copy(wouldChange = v) } },
    resetKey = formResetKey,
    label = { Text(text = stringResource(R.string.trade_field_would_change)) },
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 96.dp)
      .testTag("trade_would_change_input"),
  )

  DebouncedOutlinedTextField(
    value = state.lessonsNextAction,
    onCommit = { v -> onUpdate { it.copy(lessonsNextAction = v) } },
    resetKey = formResetKey,
    label = { Text(text = stringResource(R.string.trade_field_lessons)) },
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 96.dp)
      .testTag("trade_lessons_input"),
  )

  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

  val scorecard = state.scorecardSummary
  val (scoreBg, scoreFg) = when {
    scorecard.total == null ->
      MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
    scorecard.total >= 30 -> tradeColors.profitContainer to tradeColors.profit
    scorecard.total >= 20 ->
      MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    else -> tradeColors.lossContainer to tradeColors.loss
  }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = stringResource(R.string.trade_scorecard_title),
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
      )
      if (scorecard.answeredCount in 1..3) {
        Text(
          text = stringResource(R.string.trade_scorecard_rated_count, scorecard.answeredCount),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    Surface(
      color = scoreBg,
      shape = MaterialTheme.shapes.small,
      modifier = Modifier.testTag("trade_scorecard_total_badge"),
    ) {
      Text(
        text = if (scorecard.total != null) {
          stringResource(R.string.trade_scorecard_total, scorecard.total, scorecard.maxTotal)
        } else {
          stringResource(R.string.trade_scorecard_total_unset)
        },
        style = MaterialTheme.typography.titleSmall.copy(
          fontWeight = FontWeight.Bold,
          fontFeatureSettings = "tnum",
        ),
        color = scoreFg,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      )
    }
  }

  RatingSliderRow(
    label = stringResource(R.string.trade_scorecard_setup_quality),
    value = state.setupQuality,
    minValue = 0,
    maxValue = 10,
    onValueChange = { score -> onUpdate { it.copy(setupQuality = score) } },
    onClear = { onUpdate { it.copy(setupQuality = null) } },
    sliderTestTag = "trade_setup_quality_slider",
    clearCd = stringResource(R.string.trade_clear_setup_quality_cd),
  )

  RatingSliderRow(
    label = stringResource(R.string.trade_scorecard_order_flow_confidence),
    value = state.orderFlowConfidence,
    minValue = 0,
    maxValue = 10,
    onValueChange = { score -> onUpdate { it.copy(orderFlowConfidence = score) } },
    onClear = { onUpdate { it.copy(orderFlowConfidence = null) } },
    sliderTestTag = "trade_order_flow_confidence_slider",
    clearCd = stringResource(R.string.trade_clear_order_flow_confidence_cd),
  )

  RatingSliderRow(
    label = stringResource(R.string.trade_scorecard_execution_quality),
    value = state.executionQuality,
    minValue = 0,
    maxValue = 10,
    onValueChange = { score -> onUpdate { it.copy(executionQuality = score) } },
    onClear = { onUpdate { it.copy(executionQuality = null) } },
    sliderTestTag = "trade_execution_quality_slider",
    clearCd = stringResource(R.string.trade_clear_execution_quality_cd),
  )

  RatingSliderRow(
    label = stringResource(R.string.trade_scorecard_discipline),
    value = state.discipline,
    minValue = 0,
    maxValue = 10,
    onValueChange = { score -> onUpdate { it.copy(discipline = score) } },
    onClear = { onUpdate { it.copy(discipline = null) } },
    sliderTestTag = "trade_discipline_slider",
    clearCd = stringResource(R.string.trade_clear_discipline_cd),
  )

  DebouncedOutlinedTextField(
    value = state.scorecardComments,
    onCommit = { v -> onUpdate { it.copy(scorecardComments = v) } },
    resetKey = formResetKey,
    label = { Text(text = stringResource(R.string.trade_field_scorecard_comments)) },
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 96.dp)
      .testTag("trade_scorecard_comments_input"),
  )
}

@Composable
internal fun gradeBadgeColors(grade: TradeGrade?): Pair<Color, Color> {
  val tradeColors = LocalTradeColors.current
  return when (grade) {
    TradeGrade.A, TradeGrade.B -> tradeColors.profitContainer to tradeColors.profit
    TradeGrade.C ->
      MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    TradeGrade.D, TradeGrade.F -> tradeColors.lossContainer to tradeColors.loss
    null -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
  }
}
