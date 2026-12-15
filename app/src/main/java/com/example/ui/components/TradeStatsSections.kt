package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.FilterAltOff
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.OrderFlowComparisonGroup
import com.example.model.SessionFilterOption
import com.example.model.TradeCalculator
import com.example.model.TradeDirection
import com.example.model.TradeStatsBucketRow
import com.example.model.TradeStatsCalculator
import com.example.model.TradeStatsFilterOptions
import com.example.model.TradeStatsFilterState
import com.example.model.TradeStatsHeadline
import com.example.model.TradeStatsPeriod
import com.example.model.TradeStatsPsychology
import com.example.ui.theme.LocalTradeColors
import java.math.BigDecimal

@Composable
fun TradeStatsDisclaimerBanner(
  onInfoClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("stats_disclaimer_banner"),
    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
    shape = MaterialTheme.shapes.medium,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = stringResource(R.string.stats_disclaimer),
        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.weight(1f),
      )
      IconButton(
        onClick = onInfoClick,
        modifier = Modifier.testTag("stats_info_button"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Info,
          contentDescription = stringResource(R.string.stats_info_cd),
          tint = MaterialTheme.colorScheme.onSecondaryContainer,
        )
      }
    }
  }
}

@Composable
fun TradeStatsFilterBar(
  filterState: TradeStatsFilterState,
  options: TradeStatsFilterOptions,
  onSelectPeriod: (TradeStatsPeriod) -> Unit,
  onOpenCustomDates: () -> Unit,
  onSelectInstrument: (String?) -> Unit,
  onSelectSession: (SessionFilterOption) -> Unit,
  onSelectDirection: (TradeDirection?) -> Unit,
  onSelectStrategy: (String?) -> Unit,
  onSelectSetup: (String?) -> Unit,
  onResetFilters: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("stats_filter_bar"),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      TradeStatsPeriod.entries.forEach { period ->
        val selected = filterState.period == period
        FilterChip(
          selected = selected,
          onClick = {
            if (period == TradeStatsPeriod.CUSTOM) {
              onOpenCustomDates()
            } else {
              onSelectPeriod(period)
            }
          },
          leadingIcon = if (period == TradeStatsPeriod.CUSTOM) {
            {
              Icon(
                imageVector = Icons.Outlined.DateRange,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            }
          } else {
            null
          },
          label = { Text(text = stringResource(period.labelRes)) },
          modifier = Modifier.testTag("stats_period_chip_${period.name.lowercase()}"),
        )
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      DropdownFilterChip(
        selected = filterState.instrument != null,
        label = stringResource(
          R.string.stats_filter_instrument,
          filterState.instrument ?: stringResource(R.string.stats_filter_all),
        ),
        testTag = "stats_filter_instrument_chip",
        allLabel = stringResource(R.string.stats_filter_all),
        items = options.instruments.map { it to it },
        onSelectAll = { onSelectInstrument(null) },
        onSelectItem = { onSelectInstrument(it) },
      )

      val sessionItems = buildList {
        add(SessionFilterOption.ASIA to stringResource(SessionFilterOption.ASIA.labelRes))
        add(SessionFilterOption.LONDON to stringResource(SessionFilterOption.LONDON.labelRes))
        add(SessionFilterOption.NEW_YORK to stringResource(SessionFilterOption.NEW_YORK.labelRes))
        if (options.hasOffSessionTrades || filterState.session == SessionFilterOption.OFF_SESSION) {
          add(SessionFilterOption.OFF_SESSION to stringResource(SessionFilterOption.OFF_SESSION.labelRes))
        }
      }
      DropdownFilterChip(
        selected = filterState.session != SessionFilterOption.ALL,
        label = stringResource(
          R.string.stats_filter_session,
          stringResource(filterState.session.labelRes),
        ),
        testTag = "stats_filter_session_chip",
        allLabel = stringResource(R.string.stats_filter_all),
        items = sessionItems,
        onSelectAll = { onSelectSession(SessionFilterOption.ALL) },
        onSelectItem = { onSelectSession(it) },
      )

      val directionItems = listOf(
        TradeDirection.LONG to stringResource(TradeDirection.LONG.labelRes),
        TradeDirection.SHORT to stringResource(TradeDirection.SHORT.labelRes),
      )
      DropdownFilterChip(
        selected = filterState.direction != null,
        label = stringResource(
          R.string.stats_filter_direction,
          filterState.direction?.let { stringResource(it.labelRes) }
            ?: stringResource(R.string.stats_filter_all),
        ),
        testTag = "stats_filter_direction_chip",
        allLabel = stringResource(R.string.stats_filter_all),
        items = directionItems,
        onSelectAll = { onSelectDirection(null) },
        onSelectItem = { onSelectDirection(it) },
      )

      DropdownFilterChip(
        selected = filterState.strategy != null,
        label = stringResource(
          R.string.stats_filter_strategy,
          filterState.strategy ?: stringResource(R.string.stats_filter_all),
        ),
        testTag = "stats_filter_strategy_chip",
        allLabel = stringResource(R.string.stats_filter_all),
        items = options.strategies.map { it to it },
        onSelectAll = { onSelectStrategy(null) },
        onSelectItem = { onSelectStrategy(it) },
      )

      DropdownFilterChip(
        selected = filterState.setup != null,
        label = stringResource(
          R.string.stats_filter_setup,
          filterState.setup ?: stringResource(R.string.stats_filter_all),
        ),
        testTag = "stats_filter_setup_chip",
        allLabel = stringResource(R.string.stats_filter_all),
        items = options.setups.map { it to it },
        onSelectAll = { onSelectSetup(null) },
        onSelectItem = { onSelectSetup(it) },
      )

      if (filterState.hasActiveFilters) {
        TextButton(
          onClick = onResetFilters,
          modifier = Modifier.testTag("stats_filter_reset_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.RestartAlt,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(text = stringResource(R.string.stats_filter_reset))
        }
      }
    }
  }
}

@Composable
private fun <T> DropdownFilterChip(
  selected: Boolean,
  label: String,
  testTag: String,
  allLabel: String,
  items: List<Pair<T, String>>,
  onSelectAll: () -> Unit,
  onSelectItem: (T) -> Unit,
) {
  var expanded by remember { mutableStateOf(false) }
  Box {
    FilterChip(
      selected = selected,
      onClick = { expanded = true },
      label = {
        Text(
          text = label,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      },
      trailingIcon = {
        Icon(
          imageVector = Icons.Outlined.ArrowDropDown,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
      },
      modifier = Modifier.testTag(testTag),
    )
    DropdownMenu(
      expanded = expanded,
      onDismissRequest = { expanded = false },
    ) {
      DropdownMenuItem(
        text = { Text(text = allLabel) },
        onClick = {
          expanded = false
          onSelectAll()
        },
      )
      items.forEach { (value, text) ->
        DropdownMenuItem(
          text = { Text(text = text) },
          onClick = {
            expanded = false
            onSelectItem(value)
          },
        )
      }
    }
  }
}

@Composable
fun LowSampleBadge(
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.testTag("stats_low_sample_badge"),
    color = MaterialTheme.colorScheme.tertiaryContainer,
    shape = MaterialTheme.shapes.small,
  ) {
    Text(
      text = stringResource(R.string.stats_low_sample),
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
      color = MaterialTheme.colorScheme.onTertiaryContainer,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    )
  }
}

@Composable
fun TradeStatsHeadlineGrid(
  headline: TradeStatsHeadline,
  modifier: Modifier = Modifier,
) {
  val tradeColors = LocalTradeColors.current

  val netColor = signedAmountColor(headline.netPnl, tradeColors.profit, tradeColors.loss)
  val expColor = signedAmountColor(headline.expectancy, tradeColors.profit, tradeColors.loss)
  val rColor = signedAmountColor(headline.averageRealisedR, tradeColors.profit, tradeColors.loss)
  val pfColor = when {
    headline.profitFactor == null -> MaterialTheme.colorScheme.onSurfaceVariant
    headline.profitFactor >= BigDecimal.ONE -> tradeColors.profit
    else -> tradeColors.loss
  }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("stats_headline_grid"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = stringResource(R.string.stats_section_headline),
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onBackground,
      )
      if (headline.isLowSample) {
        LowSampleBadge()
      }
    }

    HeadlinePairRow(
      left = HeadlineMetricSpec(
        title = stringResource(R.string.stats_metric_closed_trades),
        value = headline.closedTrades.toString(),
        subtitle = stringResource(R.string.stats_based_on_trades, headline.closedTrades),
        valueColor = MaterialTheme.colorScheme.onSurface,
        testTag = "stats_card_closed_trades",
      ),
      right = HeadlineMetricSpec(
        title = stringResource(R.string.stats_metric_w_l_be),
        value = stringResource(
          R.string.stats_metric_w_l_be_value,
          headline.wins,
          headline.losses,
          headline.breakevens,
        ),
        subtitle = stringResource(R.string.stats_based_on_trades, headline.closedTrades),
        valueColor = MaterialTheme.colorScheme.onSurface,
        testTag = "stats_card_w_l_be",
      ),
    )

    HeadlinePairRow(
      left = HeadlineMetricSpec(
        title = stringResource(R.string.stats_metric_win_rate),
        value = TradeStatsCalculator.formatWinRate(headline.winRatePct),
        subtitle = stringResource(R.string.stats_based_on_trades, headline.closedTrades),
        valueColor = MaterialTheme.colorScheme.onSurface,
        testTag = "stats_card_win_rate",
      ),
      right = HeadlineMetricSpec(
        title = stringResource(R.string.stats_metric_net_pnl),
        value = TradeCalculator.formatAmount(headline.netPnl, signed = true),
        subtitle = stringResource(R.string.stats_based_on_trades, headline.closedTrades),
        valueColor = netColor,
        testTag = "stats_card_net_pnl",
      ),
    )

    HeadlinePairRow(
      left = HeadlineMetricSpec(
        title = stringResource(R.string.stats_metric_gross_profit),
        value = TradeCalculator.formatAmount(headline.grossProfit, signed = false),
        subtitle = stringResource(
          R.string.stats_based_on_of_trades,
          headline.grossProfitCount,
          headline.closedTrades,
        ),
        valueColor = if (headline.grossProfitCount > 0) tradeColors.profit else MaterialTheme.colorScheme.onSurfaceVariant,
        testTag = "stats_card_gross_profit",
      ),
      right = HeadlineMetricSpec(
        title = stringResource(R.string.stats_metric_gross_loss),
        value = TradeCalculator.formatAmount(headline.grossLoss, signed = true),
        subtitle = stringResource(
          R.string.stats_based_on_of_trades,
          headline.grossLossCount,
          headline.closedTrades,
        ),
        valueColor = if (headline.grossLossCount > 0) tradeColors.loss else MaterialTheme.colorScheme.onSurfaceVariant,
        testTag = "stats_card_gross_loss",
      ),
    )

    HeadlinePairRow(
      left = HeadlineMetricSpec(
        title = stringResource(R.string.stats_metric_profit_factor),
        value = TradeStatsCalculator.formatProfitFactor(headline.profitFactor),
        subtitle = stringResource(R.string.stats_based_on_trades, headline.closedTrades),
        valueColor = pfColor,
        testTag = "stats_card_profit_factor",
      ),
      right = HeadlineMetricSpec(
        title = stringResource(R.string.stats_metric_expectancy),
        value = TradeCalculator.formatAmount(headline.expectancy, signed = true),
        subtitle = stringResource(R.string.stats_based_on_trades, headline.closedTrades),
        valueColor = expColor,
        testTag = "stats_card_expectancy",
      ),
    )

    HeadlinePairRow(
      left = HeadlineMetricSpec(
        title = stringResource(R.string.stats_metric_avg_r),
        value = TradeCalculator.formatR(headline.averageRealisedR, signed = true),
        subtitle = stringResource(
          R.string.stats_based_on_of_trades,
          headline.realisedRCount,
          headline.closedTrades,
        ),
        valueColor = rColor,
        testTag = "stats_card_avg_r",
      ),
      right = HeadlineMetricSpec(
        title = stringResource(R.string.stats_metric_max_drawdown),
        value = TradeCalculator.formatAmount(headline.maxDrawdown, signed = false),
        subtitle = stringResource(R.string.stats_based_on_trades, headline.closedTrades),
        valueColor = if (headline.maxDrawdown != null && headline.maxDrawdown.compareTo(BigDecimal.ZERO) > 0) {
          tradeColors.loss
        } else {
          MaterialTheme.colorScheme.onSurface
        },
        testTag = "stats_card_max_drawdown",
      ),
    )

    HeadlinePairRow(
      left = HeadlineMetricSpec(
        title = stringResource(R.string.stats_metric_avg_win),
        value = TradeCalculator.formatAmount(headline.averageWin, signed = true),
        subtitle = stringResource(
          R.string.stats_based_on_of_trades,
          headline.grossProfitCount,
          headline.closedTrades,
        ),
        valueColor = if (headline.averageWin != null) tradeColors.profit else MaterialTheme.colorScheme.onSurfaceVariant,
        testTag = "stats_card_avg_win",
      ),
      right = HeadlineMetricSpec(
        title = stringResource(R.string.stats_metric_avg_loss),
        value = TradeCalculator.formatAmount(headline.averageLoss, signed = true),
        subtitle = stringResource(
          R.string.stats_based_on_of_trades,
          headline.grossLossCount,
          headline.closedTrades,
        ),
        valueColor = if (headline.averageLoss != null) tradeColors.loss else MaterialTheme.colorScheme.onSurfaceVariant,
        testTag = "stats_card_avg_loss",
      ),
    )

    HeadlinePairRow(
      left = HeadlineMetricSpec(
        title = stringResource(R.string.stats_metric_largest_win),
        value = TradeCalculator.formatAmount(headline.largestWin, signed = true),
        subtitle = stringResource(
          R.string.stats_based_on_of_trades,
          headline.grossProfitCount,
          headline.closedTrades,
        ),
        valueColor = if (headline.largestWin != null) tradeColors.profit else MaterialTheme.colorScheme.onSurfaceVariant,
        testTag = "stats_card_largest_win",
      ),
      right = HeadlineMetricSpec(
        title = stringResource(R.string.stats_metric_largest_loss),
        value = TradeCalculator.formatAmount(headline.largestLoss, signed = true),
        subtitle = stringResource(
          R.string.stats_based_on_of_trades,
          headline.grossLossCount,
          headline.closedTrades,
        ),
        valueColor = if (headline.largestLoss != null) tradeColors.loss else MaterialTheme.colorScheme.onSurfaceVariant,
        testTag = "stats_card_largest_loss",
      ),
    )

    HeadlinePairRow(
      left = HeadlineMetricSpec(
        title = stringResource(R.string.stats_metric_max_streaks),
        value = stringResource(
          R.string.stats_metric_max_streaks_value,
          headline.maxConsecutiveWins,
          headline.maxConsecutiveLosses,
        ),
        subtitle = stringResource(R.string.stats_based_on_trades, headline.closedTrades),
        valueColor = MaterialTheme.colorScheme.onSurface,
        testTag = "stats_card_max_streaks",
      ),
      right = HeadlineMetricSpec(
        title = stringResource(R.string.stats_metric_avg_hold_time),
        value = TradeCalculator.formatDuration(headline.averageHoldingTimeMillis),
        subtitle = stringResource(
          R.string.stats_based_on_of_trades,
          headline.holdingTimeCount,
          headline.closedTrades,
        ),
        valueColor = if (headline.averageHoldingTimeMillis != null) {
          MaterialTheme.colorScheme.onSurface
        } else {
          MaterialTheme.colorScheme.onSurfaceVariant
        },
        testTag = "stats_card_avg_hold_time",
      ),
    )
  }
}

private data class HeadlineMetricSpec(
  val title: String,
  val value: String,
  val subtitle: String,
  val valueColor: Color,
  val testTag: String,
)

@Composable
private fun HeadlinePairRow(
  left: HeadlineMetricSpec,
  right: HeadlineMetricSpec,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    HeadlineMetricCard(spec = left, modifier = Modifier.weight(1f))
    HeadlineMetricCard(spec = right, modifier = Modifier.weight(1f))
  }
}

@Composable
private fun HeadlineMetricCard(
  spec: HeadlineMetricSpec,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.testTag(spec.testTag),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = spec.title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = spec.value,
        style = MaterialTheme.typography.titleMedium.copy(
          fontWeight = FontWeight.Bold,
          fontFeatureSettings = "tnum",
        ),
        color = spec.valueColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = spec.subtitle,
        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
    }
  }
}

@Composable
fun TradeStatsBreakdownCard(
  title: String,
  rows: List<TradeStatsBucketRow>,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
) {
  if (rows.isEmpty()) return

  Card(
    modifier = modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.onSurface,
        )
        if (!subtitle.isNullOrBlank()) {
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      BucketTableHeader()
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      rows.forEachIndexed { index, row ->
        BucketTableRow(row = row)
        if (index < rows.lastIndex) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        }
      }
    }
  }
}

@Composable
private fun BucketTableHeader() {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Text(
      text = stringResource(R.string.stats_col_bucket),
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.weight(1.3f),
    )
    Text(
      text = stringResource(R.string.stats_col_trades),
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.End,
      modifier = Modifier.weight(0.55f),
    )
    Text(
      text = stringResource(R.string.stats_col_win_rate),
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.End,
      modifier = Modifier.weight(0.75f),
    )
    Text(
      text = stringResource(R.string.stats_col_net_pnl),
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.End,
      modifier = Modifier.weight(0.95f),
    )
    Text(
      text = stringResource(R.string.stats_col_avg_r),
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.End,
      modifier = Modifier.weight(0.8f),
    )
  }
}

@Composable
private fun BucketTableRow(row: TradeStatsBucketRow) {
  val tradeColors = LocalTradeColors.current
  val label = row.labelRes?.let { stringResource(it) } ?: row.rawLabel
  val pnlColor = signedAmountColor(row.netPnl, tradeColors.profit, tradeColors.loss)
  val rColor = signedAmountColor(row.averageRealisedR, tradeColors.profit, tradeColors.loss)

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Column(
      modifier = Modifier.weight(1.3f),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      if (row.isLowSample) {
        LowSampleBadge()
      }
    }

    Text(
      text = row.tradeCount.toString(),
      style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
      color = MaterialTheme.colorScheme.onSurface,
      textAlign = TextAlign.End,
      modifier = Modifier.weight(0.55f),
    )

    Text(
      text = TradeStatsCalculator.formatWinRate(row.winRatePct),
      style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
      color = MaterialTheme.colorScheme.onSurface,
      textAlign = TextAlign.End,
      modifier = Modifier.weight(0.75f),
    )

    Text(
      text = TradeCalculator.formatAmount(row.netPnl, signed = true),
      style = MaterialTheme.typography.bodySmall.copy(
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum",
      ),
      color = pnlColor,
      textAlign = TextAlign.End,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(0.95f),
    )

    Column(
      modifier = Modifier.weight(0.8f),
      horizontalAlignment = Alignment.End,
    ) {
      Text(
        text = TradeCalculator.formatR(row.averageRealisedR, signed = true),
        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
        color = rColor,
        textAlign = TextAlign.End,
        maxLines = 1,
      )
      if (row.tradeCount > 0 && row.realisedRCount < row.tradeCount) {
        Text(
          text = stringResource(R.string.stats_based_on_trades, row.realisedRCount),
          style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
fun TradeStatsComparisonGroupCard(
  group: OrderFlowComparisonGroup,
  modifier: Modifier = Modifier,
) {
  TradeStatsBreakdownCard(
    title = stringResource(group.titleRes),
    subtitle = stringResource(
      R.string.stats_based_on_of_trades,
      group.documentedCount,
      group.totalClosedTrades,
    ),
    rows = group.rows,
    modifier = modifier.testTag("stats_comparison_${group.key}"),
  )
}

@Composable
fun TradeStatsPsychologyRatingsCard(
  psychology: TradeStatsPsychology,
  modifier: Modifier = Modifier,
) {
  val tradeColors = LocalTradeColors.current
  val rows = remember(psychology) {
    psychology.ratingRows + psychology.scorecardRow
  }

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("stats_psychology_ratings_card"),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = stringResource(R.string.stats_psych_ratings_title),
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Spacer(modifier = Modifier.weight(1.3f))
        Text(
          text = stringResource(R.string.stats_psych_wins_col),
          style = MaterialTheme.typography.labelSmall,
          color = tradeColors.profit,
          textAlign = TextAlign.End,
          modifier = Modifier.weight(1f),
        )
        Text(
          text = stringResource(R.string.stats_psych_losses_col),
          style = MaterialTheme.typography.labelSmall,
          color = tradeColors.loss,
          textAlign = TextAlign.End,
          modifier = Modifier.weight(1f),
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      rows.forEachIndexed { idx, row ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = stringResource(row.labelRes),
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1.3f),
          )
          Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Text(
              text = TradeStatsCalculator.formatRatingAverage(row.winAverage, row.maxScore),
              style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
              ),
              color = if (row.winAverage != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = stringResource(R.string.stats_based_on_trades, row.winCount),
              style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (row.isWinLowSample) LowSampleBadge()
          }
          Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Text(
              text = TradeStatsCalculator.formatRatingAverage(row.lossAverage, row.maxScore),
              style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
              ),
              color = if (row.lossAverage != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = stringResource(R.string.stats_based_on_trades, row.lossCount),
              style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (row.isLossLowSample) LowSampleBadge()
          }
        }
        if (idx < rows.lastIndex) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        }
      }
    }
  }
}

@Composable
fun TradeStatsMistakesCard(
  psychology: TradeStatsPsychology,
  totalClosedTrades: Int,
  modifier: Modifier = Modifier,
) {
  val tradeColors = LocalTradeColors.current

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("stats_mistakes_card"),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = stringResource(R.string.stats_psych_mistakes_title),
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
      )

      Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.small,
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.stats_psych_total_impact),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = stringResource(
                R.string.stats_based_on_of_trades,
                psychology.mistakeImpactCount,
                totalClosedTrades,
              ),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Text(
            text = TradeCalculator.formatAmount(psychology.totalMistakeImpact, signed = true),
            style = MaterialTheme.typography.titleSmall.copy(
              fontWeight = FontWeight.SemiBold,
              fontFeatureSettings = "tnum",
            ),
            color = signedAmountColor(psychology.totalMistakeImpact, tradeColors.profit, tradeColors.loss),
          )
        }
      }

      if (psychology.mistakeRows.isEmpty()) {
        Text(
          text = stringResource(R.string.stats_psych_mistakes_empty),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        psychology.mistakeRows.forEachIndexed { idx, row ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Text(
                text = row.name,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
              )
              if (row.isLowSample) LowSampleBadge()
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = stringResource(R.string.stats_based_on_trades, row.tradeCount),
                style = MaterialTheme.typography.labelMedium.copy(
                  fontWeight = FontWeight.SemiBold,
                  fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = stringResource(
                  R.string.stats_psych_impact_value,
                  TradeCalculator.formatAmount(row.totalImpact, signed = true),
                ),
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = signedAmountColor(row.totalImpact, tradeColors.profit, tradeColors.loss),
              )
            }
          }
          if (idx < psychology.mistakeRows.lastIndex) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
          }
        }
      }
    }
  }
}

@Composable
fun TradeStatsEmptyCard(
  hasAnyClosedTrades: Boolean,
  onResetFilters: () -> Unit,
  onBackToList: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag(if (hasAnyClosedTrades) "stats_empty_filtered" else "stats_empty_no_closed"),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp, vertical = 32.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = if (hasAnyClosedTrades) Icons.Outlined.FilterAltOff else Icons.Outlined.BarChart,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(36.dp),
      )
      Text(
        text = stringResource(
          if (hasAnyClosedTrades) {
            R.string.stats_empty_filtered_title
          } else {
            R.string.stats_empty_no_closed_title
          },
        ),
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )
      Text(
        text = stringResource(
          if (hasAnyClosedTrades) {
            R.string.stats_empty_filtered_body
          } else {
            R.string.stats_empty_no_closed_body
          },
        ),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(4.dp))
      if (hasAnyClosedTrades) {
        Button(
          onClick = onResetFilters,
          modifier = Modifier.testTag("stats_empty_reset_filters_button"),
        ) {
          Text(text = stringResource(R.string.stats_filter_reset))
        }
      } else {
        OutlinedButton(
          onClick = onBackToList,
          modifier = Modifier.testTag("stats_empty_back_to_list_button"),
        ) {
          Text(text = stringResource(R.string.stats_back_to_list))
        }
      }
    }
  }
}

@Composable
private fun signedAmountColor(
  value: BigDecimal?,
  profitColor: Color,
  lossColor: Color,
): Color = when {
  value == null -> MaterialTheme.colorScheme.onSurfaceVariant
  value.compareTo(BigDecimal.ZERO) > 0 -> profitColor
  value.compareTo(BigDecimal.ZERO) < 0 -> lossColor
  else -> MaterialTheme.colorScheme.onSurface
}
