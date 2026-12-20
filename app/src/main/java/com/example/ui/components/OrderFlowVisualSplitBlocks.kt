package com.example.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.model.BookEventData
import com.example.model.BookmapVisualSummaryCalculator
import com.example.model.CvdSeriesCalculator
import com.example.model.CvdVisualSummaryCalculator
import com.example.model.EntryLocationVsValueArea
import com.example.model.FootprintCandleData
import com.example.model.FootprintVisualSummaryCalculator
import com.example.model.InstrumentNormalizer
import com.example.model.LiquidityLadderRangeCalculator
import com.example.model.LiquidityLevelData
import com.example.model.LiquiditySummary
import com.example.model.LiquidityVisualSummaryCalculator
import com.example.model.OrderFlowFieldCatalog
import com.example.model.OrderFlowInputValue
import com.example.model.OrderFlowNumberParser
import com.example.model.TradeCalculator
import com.example.model.TradeFlowItem
import com.example.model.TradeFlowSource
import com.example.model.TradePhoto
import com.example.model.TradeSessionClassifier
import com.example.model.VolumeProfileVisualSummaryCalculator
import com.example.ui.theme.LocalTradeColors
import java.math.BigDecimal

@Composable
internal fun FootprintVisualDataSplit(
  candles: List<Pair<TradeFlowItem, FootprintCandleData>>,
  valuesByKey: Map<String, OrderFlowInputValue>,
  chartTimezone: String,
  screenshots: List<TradePhoto>,
  aiDraftOrderFlowKeys: Set<String>,
  editExpanded: Boolean,
  onToggleEdit: () -> Unit,
) {
  val tradeColors = LocalTradeColors.current
  val missing = stringResource(R.string.vds_missing_value)
  val title = stringResource(R.string.order_flow_section_footprint)
  val nakedPocRaw = if (OrderFlowFieldCatalog.KEY_FOOTPRINT_NAKED_POC_LEVELS in aiDraftOrderFlowKeys) {
    null
  } else {
    valuesByKey[OrderFlowFieldCatalog.KEY_FOOTPRINT_NAKED_POC_LEVELS]?.textValue
  }
  val draftKeyCount = aiDraftOrderFlowKeys.size

  val summary = remember(candles, nakedPocRaw, chartTimezone, draftKeyCount) {
    FootprintVisualSummaryCalculator.compute(
      candles = candles,
      nakedPocRaw = nakedPocRaw,
      draftKeyCount = draftKeyCount,
      labelFormatter = { _, candle, index ->
        candle.timeMillis?.let { TradeSessionClassifier.formatTimeInZone(it, chartTimezone) }
          ?: candle.label?.trim()?.ifEmpty { null }
          ?: "#${index + 1}"
      },
    )
  }

  val deltaColor = when {
    summary.totalDelta == null -> MaterialTheme.colorScheme.onSurface
    summary.totalDelta.compareTo(BigDecimal.ZERO) > 0 -> tradeColors.profit
    summary.totalDelta.compareTo(BigDecimal.ZERO) < 0 -> tradeColors.loss
    else -> MaterialTheme.colorScheme.onSurface
  }

  VisualDataSplit(
    visual = {
      OrderFlowVisualPane(
        sectionKey = "footprint",
        title = title,
        hasChart = summary.hasChartData,
        emptyChartHint = stringResource(R.string.vds_fp_empty_chart_hint),
        screenshots = screenshots,
        chartContent = { isFullScreen ->
          FootprintMiniChart(
            bars = summary.bars,
            isFullScreen = isFullScreen,
            modifier = Modifier.fillMaxSize(),
          )
        },
      )
    },
    data = {
      OrderFlowDataPane(
        sectionKey = "footprint",
        draftCount = summary.draftCount,
        editExpanded = editExpanded,
        onToggleEdit = onToggleEdit,
      ) {
        VisualDataRow(
          label = stringResource(R.string.vds_fp_candles),
          value = if (summary.candleCount > 0) summary.candleCount.toString() else missing,
        )
        VisualDataRow(
          label = stringResource(R.string.vds_fp_total_volume),
          value = summary.totalVolume?.let { OrderFlowNumberParser.formatCompact(it) } ?: missing,
        )
        VisualDataRow(
          label = stringResource(R.string.vds_fp_total_delta),
          value = summary.totalDelta?.let { OrderFlowNumberParser.formatSignedCompact(it) } ?: missing,
          valueColor = deltaColor,
        )
        VisualDataRow(
          label = stringResource(R.string.vds_fp_delta_pct),
          value = summary.totalDeltaPct?.let { OrderFlowNumberParser.formatPercent(it) } ?: missing,
          valueColor = deltaColor,
        )
        VisualDataRow(
          label = stringResource(R.string.vds_fp_strongest_delta),
          value = if (summary.strongestDeltaValue != null) {
            "${OrderFlowNumberParser.formatSignedCompact(summary.strongestDeltaValue)} (${summary.strongestDeltaLabel.orEmpty()})"
          } else {
            missing
          },
          valueColor = if (summary.strongestDeltaValue != null && summary.strongestDeltaValue > BigDecimal.ZERO) {
            tradeColors.profit
          } else {
            MaterialTheme.colorScheme.onSurface
          },
        )
        VisualDataRow(
          label = stringResource(R.string.vds_fp_weakest_delta),
          value = if (summary.weakestDeltaValue != null) {
            "${OrderFlowNumberParser.formatSignedCompact(summary.weakestDeltaValue)} (${summary.weakestDeltaLabel.orEmpty()})"
          } else {
            missing
          },
          valueColor = if (summary.weakestDeltaValue != null && summary.weakestDeltaValue < BigDecimal.ZERO) {
            tradeColors.loss
          } else {
            MaterialTheme.colorScheme.onSurface
          },
        )
        VisualDataRow(
          label = stringResource(R.string.vds_fp_naked_poc),
          value = summary.nakedPocLevels ?: missing,
        )
        VisualDataRow(
          label = stringResource(R.string.vds_fp_exhaustion_flags),
          value = if (summary.candleCount > 0) summary.exhaustionCount.toString() else missing,
        )
        VisualDataRow(
          label = stringResource(R.string.vds_fp_absorption_flags),
          value = if (summary.candleCount > 0) summary.absorptionCount.toString() else missing,
        )
      }
    },
  )
}

@Composable
internal fun CvdVisualDataSplit(
  valuesByKey: Map<String, OrderFlowInputValue>,
  series: List<CvdSeriesCalculator.CvdChartPoint>,
  manualPoints: List<Pair<TradeFlowItem, com.example.model.CvdPointData>>,
  screenshots: List<TradePhoto>,
  aiDraftOrderFlowKeys: Set<String>,
  editExpanded: Boolean,
  onToggleEdit: () -> Unit,
) {
  val tradeColors = LocalTradeColors.current
  val missing = stringResource(R.string.vds_missing_value)
  val yesText = stringResource(R.string.vds_yes)
  val noText = stringResource(R.string.vds_no)
  val title = stringResource(R.string.order_flow_section_cvd)

  val summary = remember(valuesByKey, manualPoints, aiDraftOrderFlowKeys) {
    CvdVisualSummaryCalculator.compute(
      valuesByKey = valuesByKey,
      manualPoints = manualPoints,
      aiDraftKeys = aiDraftOrderFlowKeys,
    )
  }

  val changeColor = when {
    summary.change == null -> MaterialTheme.colorScheme.onSurface
    summary.change.compareTo(BigDecimal.ZERO) > 0 -> tradeColors.profit
    summary.change.compareTo(BigDecimal.ZERO) < 0 -> tradeColors.loss
    else -> MaterialTheme.colorScheme.onSurface
  }

  VisualDataSplit(
    visual = {
      OrderFlowVisualPane(
        sectionKey = "cvd",
        title = title,
        hasChart = series.isNotEmpty(),
        emptyChartHint = stringResource(R.string.vds_cvd_empty_chart_hint),
        screenshots = screenshots,
        chartContent = { _ ->
          CvdLineChart(
            points = series,
            modifier = Modifier.fillMaxSize(),
          )
        },
      )
    },
    data = {
      OrderFlowDataPane(
        sectionKey = "cvd",
        draftCount = summary.draftCount,
        editExpanded = editExpanded,
        onToggleEdit = onToggleEdit,
      ) {
        VisualDataRow(
          label = stringResource(R.string.vds_cvd_at_entry),
          value = summary.cvdAtEntry?.let { OrderFlowNumberParser.formatSignedCompact(it) } ?: missing,
        )
        VisualDataRow(
          label = stringResource(R.string.vds_cvd_at_exit),
          value = summary.cvdAtExit?.let { OrderFlowNumberParser.formatSignedCompact(it) } ?: missing,
        )
        VisualDataRow(
          label = stringResource(R.string.vds_cvd_change),
          value = summary.change?.let { OrderFlowNumberParser.formatSignedCompact(it) } ?: missing,
          valueColor = changeColor,
        )
        VisualDataRow(
          label = stringResource(R.string.vds_cvd_direction),
          value = summary.direction ?: missing,
        )
        VisualDataRow(
          label = stringResource(R.string.vds_cvd_delta_div),
          value = when (summary.deltaDivergence) {
            true -> yesText
            false -> noText
            null -> missing
          },
        )
        VisualDataRow(
          label = stringResource(R.string.vds_cvd_price_div),
          value = when (summary.priceCvdDivergence) {
            true -> yesText
            false -> noText
            null -> missing
          },
        )
      }
    },
  )
}

@Composable
internal fun VolumeProfileVisualDataSplit(
  valuesByKey: Map<String, OrderFlowInputValue>,
  entryPrice: BigDecimal?,
  stopLoss: BigDecimal?,
  takeProfit: BigDecimal?,
  screenshots: List<TradePhoto>,
  aiDraftOrderFlowKeys: Set<String>,
  editExpanded: Boolean,
  onToggleEdit: () -> Unit,
) {
  val tradeColors = LocalTradeColors.current
  val missing = stringResource(R.string.vds_missing_value)
  val title = stringResource(R.string.order_flow_section_volume_profile)

  val summary = remember(valuesByKey, entryPrice, stopLoss, aiDraftOrderFlowKeys) {
    VolumeProfileVisualSummaryCalculator.compute(
      valuesByKey = valuesByKey,
      entryPrice = entryPrice,
      stopLoss = stopLoss,
      aiDraftKeys = aiDraftOrderFlowKeys,
    )
  }

  val entryLocationText = when (summary.entryLocation) {
    EntryLocationVsValueArea.INSIDE_VALUE_AREA -> stringResource(R.string.vds_vp_loc_inside)
    EntryLocationVsValueArea.ABOVE_VAH -> stringResource(R.string.vds_vp_loc_above)
    EntryLocationVsValueArea.BELOW_VAL -> stringResource(R.string.vds_vp_loc_below)
    null -> missing
  }

  val distPriceText = summary.distanceFromPocPrice?.let { dist ->
    val sign = if (dist > BigDecimal.ZERO) "+" else ""
    "$sign${TradeCalculator.formatAmount(dist)}"
  } ?: missing

  val distRText = summary.distanceFromPocR?.let { r ->
    val sign = if (r > BigDecimal.ZERO) "+" else ""
    "$sign${TradeCalculator.formatAmount(r)}R"
  } ?: missing

  val distColor = when {
    summary.distanceFromPocPrice == null -> MaterialTheme.colorScheme.onSurface
    summary.distanceFromPocPrice > BigDecimal.ZERO -> tradeColors.profit
    summary.distanceFromPocPrice < BigDecimal.ZERO -> tradeColors.loss
    else -> MaterialTheme.colorScheme.onSurface
  }

  VisualDataSplit(
    visual = {
      OrderFlowVisualPane(
        sectionKey = "volume_profile",
        title = title,
        hasChart = summary.hasChartData,
        emptyChartHint = stringResource(R.string.vds_vp_empty_chart_hint),
        screenshots = screenshots,
        chartContent = { _ ->
          VolumeProfileValueAreaMap(
            summary = summary,
            entryPrice = entryPrice,
            stopLoss = stopLoss,
            takeProfit = takeProfit,
            modifier = Modifier.fillMaxSize(),
          )
        },
      )
    },
    data = {
      OrderFlowDataPane(
        sectionKey = "volume_profile",
        draftCount = summary.draftCount,
        editExpanded = editExpanded,
        onToggleEdit = onToggleEdit,
      ) {
        VisualDataRow(
          label = stringResource(R.string.vds_vp_poc),
          value = summary.poc?.let(TradeCalculator::formatAmount) ?: missing,
        )
        VisualDataRow(
          label = stringResource(R.string.vds_vp_vah),
          value = summary.vah?.let(TradeCalculator::formatAmount) ?: missing,
        )
        VisualDataRow(
          label = stringResource(R.string.vds_vp_val),
          value = summary.valPrice?.let(TradeCalculator::formatAmount) ?: missing,
        )
        VisualDataRow(
          label = stringResource(R.string.vds_vp_va_width),
          value = summary.valueAreaWidth?.let(TradeCalculator::formatAmount) ?: missing,
        )
        VisualDataRow(
          label = stringResource(R.string.vds_vp_hvn),
          value = summary.hvnRaw ?: missing,
        )
        VisualDataRow(
          label = stringResource(R.string.vds_vp_lvn),
          value = summary.lvnRaw ?: missing,
        )
        VisualDataRow(
          label = stringResource(R.string.vds_vp_profile_type),
          value = summary.profileType ?: missing,
        )
        VisualDataRow(
          label = stringResource(R.string.vds_vp_entry_location),
          value = entryLocationText,
        )
        VisualDataRow(
          label = stringResource(R.string.vds_vp_dist_poc),
          value = distPriceText,
          valueColor = distColor,
        )
        VisualDataRow(
          label = stringResource(R.string.vds_vp_dist_poc_r),
          value = distRText,
          valueColor = distColor,
        )
      }
    },
  )
}

@Composable
internal fun LiquidityVisualDataSplit(
  levels: List<Pair<TradeFlowItem, LiquidityLevelData>>,
  liquiditySummary: LiquiditySummary,
  entryPrice: BigDecimal?,
  stopLoss: BigDecimal?,
  takeProfit: BigDecimal?,
  snapshotLastPrice: BigDecimal?,
  tradeInstrument: String,
  includedMismatchedLevelIds: Set<String>,
  screenshots: List<TradePhoto>,
  snapshotDraftCount: Int,
  draftKeyCount: Int,
  editExpanded: Boolean,
  onToggleEdit: () -> Unit,
  onOpenEditor: () -> Unit,
) {
  val missing = stringResource(R.string.vds_missing_value)
  val title = stringResource(R.string.order_flow_section_liquidity)

  val activeEligibleLevels = remember(levels, tradeInstrument, includedMismatchedLevelIds) {
    levels.filter { (item, level) ->
      !item.isDeleted &&
        item.source != TradeFlowSource.AI_DRAFT &&
        (!InstrumentNormalizer.isMismatch(tradeInstrument, level.symbol) || item.id in includedMismatchedLevelIds)
    }
  }

  val rangeResult = remember(activeEligibleLevels, entryPrice, stopLoss, takeProfit, snapshotLastPrice) {
    LiquidityLadderRangeCalculator.compute(
      levels = activeEligibleLevels,
      entryPrice = entryPrice,
      stopLoss = stopLoss,
      takeProfit = takeProfit,
      snapshotLastPrice = snapshotLastPrice,
      showAllRange = false,
    )
  }

  val visualSummary = remember(liquiditySummary, levels, snapshotDraftCount, draftKeyCount) {
    LiquidityVisualSummaryCalculator.compute(
      summary = liquiditySummary,
      levels = levels,
      snapshotDraftCount = snapshotDraftCount,
      draftKeyCount = draftKeyCount,
    )
  }

  VisualDataSplit(
    visual = {
      OrderFlowVisualPane(
        sectionKey = "liquidity",
        title = title,
        hasChart = rangeResult.hasPlottableRange,
        emptyChartHint = stringResource(R.string.vds_liq_empty_chart_hint),
        screenshots = screenshots,
        chartContent = { _ ->
          LiquidityLadderCanvas(
            pricedLevels = rangeResult.visibleLevels,
            domainMin = rangeResult.domainMin,
            domainMax = rangeResult.domainMax,
            entryPrice = entryPrice,
            stopLoss = stopLoss,
            takeProfit = takeProfit,
            onLevelClick = { onOpenEditor() },
            modifier = Modifier.fillMaxSize(),
          )
        },
      )
    },
    data = {
      OrderFlowDataPane(
        sectionKey = "liquidity",
        draftCount = visualSummary.draftCount,
        editExpanded = editExpanded,
        onToggleEdit = onToggleEdit,
      ) {
        VisualDataRow(
          label = stringResource(R.string.vds_liq_nearest_above),
          value = visualSummary.nearestAbove?.let {
            TradeCalculator.formatAmount(it.distance)
          } ?: missing,
        )
        VisualDataRow(
          label = stringResource(R.string.vds_liq_nearest_below),
          value = visualSummary.nearestBelow?.let {
            TradeCalculator.formatAmount(it.distance)
          } ?: missing,
        )
        VisualDataRow(
          label = stringResource(R.string.vds_liq_buy_side_count),
          value = if (visualSummary.buySideCount + visualSummary.sellSideCount > 0) {
            visualSummary.buySideCount.toString()
          } else {
            missing
          },
        )
        VisualDataRow(
          label = stringResource(R.string.vds_liq_sell_side_count),
          value = if (visualSummary.buySideCount + visualSummary.sellSideCount > 0) {
            visualSummary.sellSideCount.toString()
          } else {
            missing
          },
        )
      }
    },
  )
}

@Composable
internal fun BookmapVisualDataSplit(
  valuesByKey: Map<String, OrderFlowInputValue>,
  restingWalls: List<Pair<TradeFlowItem, LiquidityLevelData>>,
  bookEvents: List<Pair<TradeFlowItem, BookEventData>>,
  entryPrice: BigDecimal?,
  stopLoss: BigDecimal?,
  takeProfit: BigDecimal?,
  screenshots: List<TradePhoto>,
  snapshotDraftCount: Int,
  editExpanded: Boolean,
  onToggleEdit: () -> Unit,
) {
  val missing = stringResource(R.string.vds_missing_value)
  val title = stringResource(R.string.order_flow_section_bookmap)

  val summary = remember(restingWalls, bookEvents, snapshotDraftCount) {
    BookmapVisualSummaryCalculator.compute(
      restingWalls = restingWalls,
      bookEvents = bookEvents,
      snapshotDraftCount = snapshotDraftCount,
    )
  }

  val hasChartData = remember(restingWalls, bookEvents) {
    restingWalls.any { (item, wall) ->
      !item.isDeleted && item.source != TradeFlowSource.AI_DRAFT && wall.representativePrice() != null
    } || bookEvents.any { (item, ev) ->
      !item.isDeleted && item.source != TradeFlowSource.AI_DRAFT && ev.price != null
    }
  }

  fun numberText(key: String): String {
    val num = OrderFlowNumberParser.parseDecimal(valuesByKey[key]?.textValue) ?: return missing
    return OrderFlowNumberParser.formatCompact(num)
  }

  VisualDataSplit(
    visual = {
      OrderFlowVisualPane(
        sectionKey = "bookmap",
        title = title,
        hasChart = hasChartData,
        emptyChartHint = stringResource(R.string.vds_bm_empty_chart_hint),
        screenshots = screenshots,
        chartContent = { _ ->
          BookmapOrderBookMapChart(
            restingWalls = restingWalls,
            bookEvents = bookEvents,
            entryPrice = entryPrice,
            stopLoss = stopLoss,
            takeProfit = takeProfit,
            modifier = Modifier.fillMaxSize(),
          )
        },
      )
    },
    data = {
      OrderFlowDataPane(
        sectionKey = "bookmap",
        draftCount = summary.draftCount,
        editExpanded = editExpanded,
        onToggleEdit = onToggleEdit,
      ) {
        VisualDataRow(
          label = stringResource(R.string.vds_bm_events),
          value = if (summary.eventCount > 0) summary.eventCount.toString() else missing,
        )
        VisualDataRow(
          label = stringResource(R.string.vds_bm_walls),
          value = if (summary.wallCount > 0) summary.wallCount.toString() else missing,
        )
        VisualDataRow(
          label = stringResource(R.string.vds_bm_bid_depth),
          value = numberText(OrderFlowFieldCatalog.KEY_BOOKMAP_BID_DEPTH_1PCT),
        )
        VisualDataRow(
          label = stringResource(R.string.vds_bm_ask_depth),
          value = numberText(OrderFlowFieldCatalog.KEY_BOOKMAP_ASK_DEPTH_1PCT),
        )
        VisualDataRow(
          label = stringResource(R.string.vds_bm_book_imbalance),
          value = OrderFlowNumberParser.parseDecimal(
            valuesByKey[OrderFlowFieldCatalog.KEY_BOOKMAP_BOOK_IMBALANCE_PCT]?.textValue,
          )?.let {
            OrderFlowNumberParser.formatPercent(it)
          } ?: missing,
        )
        VisualDataRow(
          label = stringResource(R.string.vds_bm_largest_bid_wall),
          value = numberText(OrderFlowFieldCatalog.KEY_BOOKMAP_LARGEST_BID_WALL),
        )
        VisualDataRow(
          label = stringResource(R.string.vds_bm_largest_ask_wall),
          value = numberText(OrderFlowFieldCatalog.KEY_BOOKMAP_LARGEST_ASK_WALL),
        )
        VisualDataRow(
          label = stringResource(R.string.vds_bm_wall_imbalance),
          value = numberText(OrderFlowFieldCatalog.KEY_BOOKMAP_WALL_IMBALANCE),
        )
        VisualDataRow(
          label = stringResource(R.string.vds_bm_cum_net_walls),
          value = OrderFlowNumberParser.parseDecimal(
            valuesByKey[OrderFlowFieldCatalog.KEY_BOOKMAP_CUM_NET_WALLS]?.textValue,
          )?.let {
            OrderFlowNumberParser.formatSignedCompact(it)
          } ?: missing,
        )
        VisualDataRow(
          label = stringResource(R.string.vds_bm_large_trade_net),
          value = OrderFlowNumberParser.parseDecimal(
            valuesByKey[OrderFlowFieldCatalog.KEY_BOOKMAP_LARGE_TRADE_NET_FLOW]?.textValue,
          )?.let {
            OrderFlowNumberParser.formatSignedCompact(it)
          } ?: missing,
        )
      }
    },
  )
}
