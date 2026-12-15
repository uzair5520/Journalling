package com.example.model

import android.annotation.SuppressLint
import android.os.Build
import androidx.annotation.StringRes
import com.example.R
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

object TradeStatsCalculator {
  private const val MONEY_SCALE = 2
  private const val PCT_SCALE = 1
  private const val RATIO_SCALE = 2
  private const val SCORE_SCALE = 1
  private val HUNDRED = BigDecimal("100")

  private const val KEY_STACKED_IMBALANCE = "footprint_stacked_imbalance"
  private const val KEY_LIQUIDITY_SWEEP = "liquidity_sweep"
  private const val KEY_INTERP_BIAS = "interp_order_flow_bias"
  private const val KEY_INTERP_SIGNAL_STATUS = "interp_signal_status"
  private const val KEY_INTERP_CONFLICTING = "interp_conflicting_signals"

  private data class EvaluatedTrade(
    val trade: Trade,
    val netPnl: BigDecimal,
    val outcome: TradeOutcome,
    val effectiveTimeMillis: Long,
    val karachiParts: KarachiDateTimeParts,
    val karachiDateKey: String,
    val karachiShortDate: String,
    val dayOfWeekIso: Int, // 1=Mon .. 7=Sun
    val holdingDurationMillis: Long?,
  )

  fun effectiveTimestampMillis(trade: Trade): Long =
    trade.exitTimeMillis ?: trade.entryTimeMillis ?: trade.tradeDateMillis

  fun resolveTradeOutcome(trade: Trade, netPnl: BigDecimal): TradeOutcome =
    trade.outcome ?: when {
      netPnl.compareTo(BigDecimal.ZERO) > 0 -> TradeOutcome.WIN
      netPnl.compareTo(BigDecimal.ZERO) < 0 -> TradeOutcome.LOSS
      else -> TradeOutcome.BREAKEVEN
    }

  fun karachiPeriodBounds(
    period: TradeStatsPeriod,
    customFromMillis: Long? = null,
    customToMillis: Long? = null,
    nowMillis: Long = System.currentTimeMillis(),
  ): Pair<Long?, Long?> {
    return when (period) {
      TradeStatsPeriod.ALL -> null to null
      TradeStatsPeriod.CUSTOM -> customFromMillis to customToMillis
      TradeStatsPeriod.THIS_WEEK -> {
        val parts = TradeSessionClassifier.toKarachiParts(nowMillis)
        val dayOfWeekIso = karachiDayOfWeekIso(nowMillis)
        val daysSinceMonday = dayOfWeekIso - 1
        val startMillis = TradeSessionClassifier.fromZoneDatePlusDays(
          year = parts.year,
          month = parts.month,
          dayOfMonth = parts.dayOfMonth,
          addDays = -daysSinceMonday,
          hour = 0,
          minute = 0,
          zoneId = KARACHI_ZONE_ID,
        )
        val endMillis = TradeSessionClassifier.fromZoneDatePlusDays(
          year = parts.year,
          month = parts.month,
          dayOfMonth = parts.dayOfMonth,
          addDays = -daysSinceMonday + 6,
          hour = 23,
          minute = 59,
          zoneId = KARACHI_ZONE_ID,
        ) + 59_999L
        startMillis to endMillis
      }
      TradeStatsPeriod.THIS_MONTH -> {
        val parts = TradeSessionClassifier.toKarachiParts(nowMillis)
        val startMillis = TradeSessionClassifier.fromKarachiParts(
          year = parts.year,
          month = parts.month,
          dayOfMonth = 1,
          hour = 0,
          minute = 0,
        )
        val lastDay = lastDayOfMonth(parts.year, parts.month)
        val endMillis = TradeSessionClassifier.fromKarachiParts(
          year = parts.year,
          month = parts.month,
          dayOfMonth = lastDay,
          hour = 23,
          minute = 59,
        ) + 59_999L
        startMillis to endMillis
      }
      TradeStatsPeriod.THIS_YEAR -> {
        val parts = TradeSessionClassifier.toKarachiParts(nowMillis)
        val startMillis = TradeSessionClassifier.fromKarachiParts(
          year = parts.year,
          month = 1,
          dayOfMonth = 1,
          hour = 0,
          minute = 0,
        )
        val endMillis = TradeSessionClassifier.fromKarachiParts(
          year = parts.year,
          month = 12,
          dayOfMonth = 31,
          hour = 23,
          minute = 59,
        ) + 59_999L
        startMillis to endMillis
      }
    }
  }

  fun compute(
    allTrades: List<Trade>,
    allObservations: List<TradeObservation>,
    filterState: TradeStatsFilterState = TradeStatsFilterState(),
    nowMillis: Long = System.currentTimeMillis(),
  ): TradeStatsSnapshot {
    val eligibleEvaluated = allTrades
      .asSequence()
      .filter { !it.isDeleted && it.status == TradeStatus.CLOSED && it.netPnl != null }
      .map { trade ->
        val netPnl = trade.netPnl!!
        val effTime = effectiveTimestampMillis(trade)
        val parts = TradeSessionClassifier.toKarachiParts(effTime)
        val dateKey = String.format(Locale.US, "%04d-%02d-%02d", parts.year, parts.month, parts.dayOfMonth)
        val shortDate = formatShortKarachiDate(parts)
        val dowIso = karachiDayOfWeekIso(effTime)
        val holdMillis = if (
          trade.entryTimeMillis != null &&
          trade.exitTimeMillis != null &&
          trade.exitTimeMillis >= trade.entryTimeMillis
        ) {
          trade.exitTimeMillis - trade.entryTimeMillis
        } else {
          null
        }
        EvaluatedTrade(
          trade = trade,
          netPnl = netPnl,
          outcome = resolveTradeOutcome(trade, netPnl),
          effectiveTimeMillis = effTime,
          karachiParts = parts,
          karachiDateKey = dateKey,
          karachiShortDate = shortDate,
          dayOfWeekIso = dowIso,
          holdingDurationMillis = holdMillis,
        )
      }
      .toList()

    val filterOptions = buildFilterOptions(eligibleEvaluated)

    val (periodStart, periodEnd) = karachiPeriodBounds(
      period = filterState.period,
      customFromMillis = filterState.customFromMillis,
      customToMillis = filterState.customToMillis,
      nowMillis = nowMillis,
    )

    val filtered = eligibleEvaluated
      .filter { item ->
        val t = item.trade
        if (periodStart != null && item.effectiveTimeMillis < periodStart) return@filter false
        if (periodEnd != null && item.effectiveTimeMillis > periodEnd) return@filter false
        if (filterState.instrument != null &&
          !t.instrument.trim().equals(filterState.instrument.trim(), ignoreCase = true)
        ) {
          return@filter false
        }
        when (filterState.session) {
          SessionFilterOption.ALL -> Unit
          SessionFilterOption.ASIA -> if (t.session != TradingSession.ASIA) return@filter false
          SessionFilterOption.LONDON -> if (t.session != TradingSession.LONDON) return@filter false
          SessionFilterOption.NEW_YORK -> if (t.session != TradingSession.NEW_YORK) return@filter false
          SessionFilterOption.OFF_SESSION -> if (t.session != null) return@filter false
        }
        if (filterState.direction != null && t.direction != filterState.direction) {
          return@filter false
        }
        if (filterState.strategy != null &&
          !t.strategy?.trim().equals(filterState.strategy.trim(), ignoreCase = true)
        ) {
          return@filter false
        }
        if (filterState.setup != null &&
          !t.setup?.trim().equals(filterState.setup.trim(), ignoreCase = true)
        ) {
          return@filter false
        }
        true
      }
      .sortedWith(
        compareBy<EvaluatedTrade>(
          { it.effectiveTimeMillis },
          { it.trade.entryTimeMillis ?: it.effectiveTimeMillis },
          { it.trade.tradeDateMillis },
          { it.trade.updatedAt },
          { it.trade.id },
        ),
      )

    if (filtered.isEmpty()) {
      return TradeStatsSnapshot(
        totalEligibleClosedTrades = eligibleEvaluated.size,
        filteredClosedTrades = 0,
        filterOptions = filterOptions,
      )
    }

    val filteredIds = filtered.mapTo(HashSet(filtered.size)) { it.trade.id }
    val obsByTradeAndKey: Map<String, Map<String, TradeObservation>> = allObservations
      .asSequence()
      .filter { !it.isDeleted && it.tradeId in filteredIds }
      .groupBy { it.tradeId }
      .mapValues { (_, list) -> list.associateBy { it.fieldKey } }

    val (headline, equityCurve) = computeHeadlineAndEquity(filtered)
    val dailyBars = computeDailyPnlBars(filtered)

    return TradeStatsSnapshot(
      totalEligibleClosedTrades = eligibleEvaluated.size,
      filteredClosedTrades = filtered.size,
      filterOptions = filterOptions,
      headline = headline,
      equityCurve = equityCurve,
      dailyPnlBars = dailyBars,
      bySession = computeSessionBreakdown(filtered),
      byKillZone = computeKillZoneBreakdown(filtered),
      byInstrument = computeInstrumentBreakdown(filtered),
      byDirection = computeDirectionBreakdown(filtered),
      byStrategy = computeStrategyBreakdown(filtered),
      bySetup = computeSetupBreakdown(filtered),
      byDayOfWeek = computeDayOfWeekBreakdown(filtered),
      byHourOfDay = computeHourOfDayBreakdown(filtered),
      orderFlowWithVsWithout = computeOrderFlowYesNoComparisons(filtered, obsByTradeAndKey),
      orderFlowInterpretation = computeOrderFlowInterpretation(filtered, obsByTradeAndKey),
      psychology = computePsychology(filtered),
    )
  }

  private fun buildFilterOptions(eligible: List<EvaluatedTrade>): TradeStatsFilterOptions {
    val instruments = eligible
      .mapNotNull { it.trade.instrument.trim().ifEmpty { null } }
      .distinctBy { it.lowercase(Locale.ROOT) }
      .sortedBy { it.lowercase(Locale.ROOT) }
    val strategies = eligible
      .mapNotNull { it.trade.strategy?.trim()?.ifEmpty { null } }
      .distinctBy { it.lowercase(Locale.ROOT) }
      .sortedBy { it.lowercase(Locale.ROOT) }
    val setups = eligible
      .mapNotNull { it.trade.setup?.trim()?.ifEmpty { null } }
      .distinctBy { it.lowercase(Locale.ROOT) }
      .sortedBy { it.lowercase(Locale.ROOT) }
    val hasOffSession = eligible.any { it.trade.session == null }
    return TradeStatsFilterOptions(
      instruments = instruments,
      strategies = strategies,
      setups = setups,
      hasOffSessionTrades = hasOffSession,
    )
  }

  private fun computeHeadlineAndEquity(
    trades: List<EvaluatedTrade>,
  ): Pair<TradeStatsHeadline, List<EquityCurvePoint>> {
    var wins = 0
    var losses = 0
    var breakevens = 0
    var netSum = BigDecimal.ZERO
    var grossProfit = BigDecimal.ZERO
    var grossProfitCount = 0
    var grossLoss = BigDecimal.ZERO
    var grossLossCount = 0
    var largestWin: BigDecimal? = null
    var largestLoss: BigDecimal? = null

    var rSum = BigDecimal.ZERO
    var rCount = 0
    var durationSum = 0L
    var durationCount = 0

    var curWinStreak = 0
    var maxWinStreak = 0
    var curLossStreak = 0
    var maxLossStreak = 0

    var cumPnl = BigDecimal.ZERO
    var peakPnl = BigDecimal.ZERO
    var maxDrawdown = BigDecimal.ZERO
    val equityPoints = ArrayList<EquityCurvePoint>(trades.size)

    for (item in trades) {
      val pnl = item.netPnl
      netSum = netSum.add(pnl)

      when (item.outcome) {
        TradeOutcome.WIN -> {
          wins += 1
          curWinStreak += 1
          curLossStreak = 0
          if (curWinStreak > maxWinStreak) maxWinStreak = curWinStreak
        }
        TradeOutcome.LOSS -> {
          losses += 1
          curLossStreak += 1
          curWinStreak = 0
          if (curLossStreak > maxLossStreak) maxLossStreak = curLossStreak
        }
        TradeOutcome.BREAKEVEN -> {
          breakevens += 1
          curWinStreak = 0
          curLossStreak = 0
        }
      }

      val pnlCmp = pnl.compareTo(BigDecimal.ZERO)
      if (pnlCmp > 0) {
        grossProfit = grossProfit.add(pnl)
        grossProfitCount += 1
        if (largestWin == null || pnl > largestWin) largestWin = pnl
      } else if (pnlCmp < 0) {
        grossLoss = grossLoss.add(pnl)
        grossLossCount += 1
        if (largestLoss == null || pnl < largestLoss) largestLoss = pnl
      }

      item.trade.realisedR?.let { r ->
        rSum = rSum.add(r)
        rCount += 1
      }

      item.holdingDurationMillis?.let { dur ->
        durationSum += dur
        durationCount += 1
      }

      cumPnl = cumPnl.add(pnl)
      if (cumPnl > peakPnl) peakPnl = cumPnl
      val dd = peakPnl.subtract(cumPnl)
      if (dd > maxDrawdown) maxDrawdown = dd

      equityPoints += EquityCurvePoint(
        tradeId = item.trade.id,
        effectiveTimeMillis = item.effectiveTimeMillis,
        karachiDateKey = item.karachiDateKey,
        tradeNetPnl = pnl,
        cumulativeNetPnl = cumPnl,
        drawdownFromPeak = dd,
      )
    }

    val total = trades.size
    val winRate = BigDecimal(wins)
      .multiply(HUNDRED)
      .divide(BigDecimal(total), PCT_SCALE, RoundingMode.HALF_UP)

    val grossLossAbs = grossLoss.abs()
    val profitFactor = if (grossLossAbs.compareTo(BigDecimal.ZERO) > 0) {
      grossProfit.divide(grossLossAbs, RATIO_SCALE, RoundingMode.HALF_UP)
    } else {
      null
    }

    val expectancy = netSum.divide(BigDecimal(total), MONEY_SCALE, RoundingMode.HALF_UP)
    val avgR = if (rCount > 0) {
      rSum.divide(BigDecimal(rCount), RATIO_SCALE, RoundingMode.HALF_UP)
    } else {
      null
    }
    val avgWin = if (grossProfitCount > 0) {
      grossProfit.divide(BigDecimal(grossProfitCount), MONEY_SCALE, RoundingMode.HALF_UP)
    } else {
      null
    }
    val avgLoss = if (grossLossCount > 0) {
      grossLoss.divide(BigDecimal(grossLossCount), MONEY_SCALE, RoundingMode.HALF_UP)
    } else {
      null
    }
    val avgHoldMillis = if (durationCount > 0) durationSum / durationCount else null

    val headline = TradeStatsHeadline(
      closedTrades = total,
      wins = wins,
      losses = losses,
      breakevens = breakevens,
      winRatePct = winRate,
      netPnl = netSum,
      grossProfit = grossProfit,
      grossProfitCount = grossProfitCount,
      grossLoss = grossLoss,
      grossLossCount = grossLossCount,
      profitFactor = profitFactor,
      expectancy = expectancy,
      averageRealisedR = avgR,
      realisedRCount = rCount,
      averageWin = avgWin,
      averageLoss = avgLoss,
      largestWin = largestWin,
      largestLoss = largestLoss,
      maxConsecutiveWins = maxWinStreak,
      maxConsecutiveLosses = maxLossStreak,
      maxDrawdown = maxDrawdown,
      averageHoldingTimeMillis = avgHoldMillis,
      holdingTimeCount = durationCount,
    )
    return headline to equityPoints
  }

  private fun computeDailyPnlBars(trades: List<EvaluatedTrade>): List<DailyPnlBar> {
    val byDate = LinkedHashMap<String, MutableList<EvaluatedTrade>>()
    for (item in trades) {
      byDate.getOrPut(item.karachiDateKey) { mutableListOf() }.add(item)
    }
    return byDate.entries
      .sortedBy { it.key }
      .map { (dateKey, dayTrades) ->
        var daySum = BigDecimal.ZERO
        for (t in dayTrades) {
          daySum = daySum.add(t.netPnl)
        }
        DailyPnlBar(
          dateKey = dateKey,
          displayDate = dayTrades.first().karachiShortDate,
          netPnl = daySum,
          tradeCount = dayTrades.size,
        )
      }
  }

  private fun computeSessionBreakdown(trades: List<EvaluatedTrade>): List<TradeStatsBucketRow> {
    val groups = trades.groupBy { it.trade.session }
    val orderedKeys = listOf(
      TradingSession.ASIA,
      TradingSession.LONDON,
      TradingSession.NEW_YORK,
      null,
    )
    return orderedKeys.mapNotNull { session ->
      val list = groups[session] ?: return@mapNotNull null
      buildBucketRow(
        key = session?.name ?: "OFF_SESSION",
        labelRes = session?.labelRes ?: R.string.trade_session_off,
        trades = list,
      )
    }
  }

  private fun computeKillZoneBreakdown(trades: List<EvaluatedTrade>): List<TradeStatsBucketRow> {
    val inKz = trades.filter { it.trade.inKillZone }
    val outKz = trades.filter { !it.trade.inKillZone }
    return buildList {
      if (inKz.isNotEmpty()) {
        add(
          buildBucketRow(
            key = "in_kill_zone",
            labelRes = R.string.stats_kz_inside,
            trades = inKz,
          ),
        )
      }
      if (outKz.isNotEmpty()) {
        add(
          buildBucketRow(
            key = "outside_kill_zone",
            labelRes = R.string.stats_kz_outside,
            trades = outKz,
          ),
        )
      }
    }
  }

  private fun computeInstrumentBreakdown(trades: List<EvaluatedTrade>): List<TradeStatsBucketRow> {
    return groupByNormalizedLabel(
      trades = trades,
      extractor = { it.trade.instrument.trim().ifEmpty { null } },
      missingLabelRes = R.string.stats_not_set,
    )
  }

  private fun computeDirectionBreakdown(trades: List<EvaluatedTrade>): List<TradeStatsBucketRow> {
    val groups = trades.groupBy { it.trade.direction }
    return TradeDirection.entries.mapNotNull { dir ->
      val list = groups[dir] ?: return@mapNotNull null
      buildBucketRow(
        key = dir.name,
        labelRes = dir.labelRes,
        trades = list,
      )
    }
  }

  private fun computeStrategyBreakdown(trades: List<EvaluatedTrade>): List<TradeStatsBucketRow> {
    return groupByNormalizedLabel(
      trades = trades,
      extractor = { it.trade.strategy?.trim()?.ifEmpty { null } },
      missingLabelRes = R.string.stats_not_set,
    )
  }

  private fun computeSetupBreakdown(trades: List<EvaluatedTrade>): List<TradeStatsBucketRow> {
    return groupByNormalizedLabel(
      trades = trades,
      extractor = { it.trade.setup?.trim()?.ifEmpty { null } },
      missingLabelRes = R.string.stats_not_set,
    )
  }

  private fun groupByNormalizedLabel(
    trades: List<EvaluatedTrade>,
    extractor: (EvaluatedTrade) -> String?,
    @StringRes missingLabelRes: Int,
  ): List<TradeStatsBucketRow> {
    val byLowerKey = LinkedHashMap<String, MutableList<EvaluatedTrade>>()
    val displayByKey = HashMap<String, String>()
    for (item in trades) {
      val raw = extractor(item)
      val mapKey = raw?.lowercase(Locale.ROOT) ?: "__unset__"
      byLowerKey.getOrPut(mapKey) { mutableListOf() }.add(item)
      if (raw != null && mapKey !in displayByKey) {
        displayByKey[mapKey] = raw
      }
    }
    return byLowerKey.entries
      .map { (key, list) ->
        if (key == "__unset__") {
          buildBucketRow(
            key = key,
            labelRes = missingLabelRes,
            trades = list,
          )
        } else {
          buildBucketRow(
            key = key,
            rawLabel = displayByKey[key].orEmpty(),
            trades = list,
          )
        }
      }
      .sortedWith(
        compareByDescending<TradeStatsBucketRow> { it.tradeCount }
          .thenByDescending { it.netPnl ?: BigDecimal.ZERO }
          .thenBy { it.rawLabel.lowercase(Locale.ROOT) },
      )
  }

  private fun computeDayOfWeekBreakdown(trades: List<EvaluatedTrade>): List<TradeStatsBucketRow> {
    val groups = trades.groupBy { it.dayOfWeekIso }
    val dayLabelRes = mapOf(
      1 to R.string.stats_dow_mon,
      2 to R.string.stats_dow_tue,
      3 to R.string.stats_dow_wed,
      4 to R.string.stats_dow_thu,
      5 to R.string.stats_dow_fri,
      6 to R.string.stats_dow_sat,
      7 to R.string.stats_dow_sun,
    )
    return (1..7).mapNotNull { dow ->
      val list = groups[dow] ?: return@mapNotNull null
      buildBucketRow(
        key = "dow_$dow",
        labelRes = dayLabelRes[dow],
        trades = list,
      )
    }
  }

  private fun computeHourOfDayBreakdown(trades: List<EvaluatedTrade>): List<TradeStatsBucketRow> {
    val groups = trades.groupBy { it.karachiParts.hour }
    return (0..23).mapNotNull { hour ->
      val list = groups[hour] ?: return@mapNotNull null
      buildBucketRow(
        key = "hour_$hour",
        rawLabel = String.format(Locale.US, "%02d:00 PKT", hour),
        trades = list,
      )
    }
  }

  private fun computeOrderFlowYesNoComparisons(
    trades: List<EvaluatedTrade>,
    obsByTradeAndKey: Map<String, Map<String, TradeObservation>>,
  ): List<OrderFlowComparisonGroup> {
    return listOf(
      buildBoolObservationGroup(
        key = "of_absorption",
        titleRes = R.string.of_cvd_absorption_seen,
        trades = trades,
        obsByTradeAndKey = obsByTradeAndKey,
        extractor = { map -> map[OrderFlowFieldCatalog.KEY_CVD_ABSORPTION_SEEN]?.valueBool },
      ),
      buildBoolObservationGroup(
        key = "of_delta_confirmation",
        titleRes = R.string.of_cvd_delta_confirmation,
        trades = trades,
        obsByTradeAndKey = obsByTradeAndKey,
        extractor = { map -> map[OrderFlowFieldCatalog.KEY_CVD_DELTA_CONFIRMATION]?.valueBool },
      ),
      buildBoolObservationGroup(
        key = "of_cvd_divergence",
        titleRes = R.string.stats_of_cvd_conf_or_div,
        trades = trades,
        obsByTradeAndKey = obsByTradeAndKey,
        extractor = { map ->
          val priceCvd = map[OrderFlowFieldCatalog.KEY_CVD_PRICE_CVD_DIVERGENCE]?.valueBool
          val deltaDiv = map[OrderFlowFieldCatalog.KEY_CVD_DELTA_DIVERGENCE]?.valueBool
          if (priceCvd != null || deltaDiv != null) {
            priceCvd == true || deltaDiv == true
          } else {
            null
          }
        },
      ),
      buildBoolObservationGroup(
        key = "of_stacked_imbalance",
        titleRes = R.string.of_footprint_stacked_imbalance,
        trades = trades,
        obsByTradeAndKey = obsByTradeAndKey,
        extractor = { map -> map[KEY_STACKED_IMBALANCE]?.valueBool },
      ),
      buildBoolObservationGroup(
        key = "of_liquidity_sweep",
        titleRes = R.string.stats_of_liquidity_sweep,
        trades = trades,
        obsByTradeAndKey = obsByTradeAndKey,
        extractor = { map -> map[KEY_LIQUIDITY_SWEEP]?.valueBool },
      ),
    )
  }

  private fun buildBoolObservationGroup(
    key: String,
    @StringRes titleRes: Int,
    trades: List<EvaluatedTrade>,
    obsByTradeAndKey: Map<String, Map<String, TradeObservation>>,
    extractor: (Map<String, TradeObservation>) -> Boolean?,
  ): OrderFlowComparisonGroup {
    val withTrades = mutableListOf<EvaluatedTrade>()
    val withoutTrades = mutableListOf<EvaluatedTrade>()
    for (item in trades) {
      val map = obsByTradeAndKey[item.trade.id].orEmpty()
      when (extractor(map)) {
        true -> withTrades += item
        false -> withoutTrades += item
        null -> Unit
      }
    }
    return OrderFlowComparisonGroup(
      key = key,
      titleRes = titleRes,
      rows = listOf(
        buildBucketRow(
          key = "${key}_with",
          labelRes = R.string.stats_with_label,
          trades = withTrades,
        ),
        buildBucketRow(
          key = "${key}_without",
          labelRes = R.string.stats_without_label,
          trades = withoutTrades,
        ),
      ),
      documentedCount = withTrades.size + withoutTrades.size,
      totalClosedTrades = trades.size,
    )
  }

  private fun computeOrderFlowInterpretation(
    trades: List<EvaluatedTrade>,
    obsByTradeAndKey: Map<String, Map<String, TradeObservation>>,
  ): List<OrderFlowComparisonGroup> {
    val biasChoices = listOf(
      "Bullish" to R.string.stats_of_choice_bullish,
      "Bearish" to R.string.stats_of_choice_bearish,
      "Neutral" to R.string.stats_of_choice_neutral,
    )
    val biasBuckets = biasChoices.map { (choice, labelRes) ->
      val matched = trades.filter { item ->
        obsByTradeAndKey[item.trade.id]?.get(KEY_INTERP_BIAS)?.valueText
          ?.trim()
          ?.equals(choice, ignoreCase = true) == true
      }
      buildBucketRow(
        key = "bias_${choice.lowercase(Locale.ROOT)}",
        labelRes = labelRes,
        trades = matched,
      )
    }
    val biasGroup = OrderFlowComparisonGroup(
      key = KEY_INTERP_BIAS,
      titleRes = R.string.of_interp_order_flow_bias,
      rows = biasBuckets,
      documentedCount = biasBuckets.sumOf { it.tradeCount },
      totalClosedTrades = trades.size,
    )

    val statusChoices = listOf(
      "Confirmed" to R.string.stats_of_choice_confirmed,
      "Unconfirmed" to R.string.stats_of_choice_unconfirmed,
    )
    val statusBuckets = statusChoices.map { (choice, labelRes) ->
      val matched = trades.filter { item ->
        obsByTradeAndKey[item.trade.id]?.get(KEY_INTERP_SIGNAL_STATUS)?.valueText
          ?.trim()
          ?.equals(choice, ignoreCase = true) == true
      }
      buildBucketRow(
        key = "status_${choice.lowercase(Locale.ROOT)}",
        labelRes = labelRes,
        trades = matched,
      )
    }
    val statusGroup = OrderFlowComparisonGroup(
      key = KEY_INTERP_SIGNAL_STATUS,
      titleRes = R.string.of_interp_signal_status,
      rows = statusBuckets,
      documentedCount = statusBuckets.sumOf { it.tradeCount },
      totalClosedTrades = trades.size,
    )

    val conflictYes = mutableListOf<EvaluatedTrade>()
    val conflictNo = mutableListOf<EvaluatedTrade>()
    for (item in trades) {
      when (obsByTradeAndKey[item.trade.id]?.get(KEY_INTERP_CONFLICTING)?.valueBool) {
        true -> conflictYes += item
        false -> conflictNo += item
        null -> Unit
      }
    }
    val conflictGroup = OrderFlowComparisonGroup(
      key = KEY_INTERP_CONFLICTING,
      titleRes = R.string.of_interp_conflicting_signals,
      rows = listOf(
        buildBucketRow(
          key = "conflict_yes",
          labelRes = R.string.stats_yes,
          trades = conflictYes,
        ),
        buildBucketRow(
          key = "conflict_no",
          labelRes = R.string.stats_no,
          trades = conflictNo,
        ),
      ),
      documentedCount = conflictYes.size + conflictNo.size,
      totalClosedTrades = trades.size,
    )

    return listOf(biasGroup, statusGroup, conflictGroup)
  }

  private fun computePsychology(trades: List<EvaluatedTrade>): TradeStatsPsychology {
    val wins = trades.filter { it.outcome == TradeOutcome.WIN }
    val losses = trades.filter { it.outcome == TradeOutcome.LOSS }

    val ratingRows = listOf(
      buildRatingRow("confidence", R.string.trade_field_confidence, wins, losses) { it.confidence },
      buildRatingRow("patience", R.string.trade_field_patience, wins, losses) { it.patience },
      buildRatingRow("focus", R.string.trade_field_focus, wins, losses) { it.focus },
      buildRatingRow("stress", R.string.trade_field_stress, wins, losses) { it.stress },
    )

    val scorecardRow = buildRatingRow(
      key = "scorecard_total",
      labelRes = R.string.stats_psych_scorecard,
      wins = wins,
      losses = losses,
      maxScore = 40,
    ) { trade ->
      TradeCalculator.computeScorecard(
        setupQuality = trade.setupQuality,
        orderFlowConfidence = trade.orderFlowConfidence,
        executionQuality = trade.executionQuality,
        discipline = trade.discipline,
      ).total
    }

    val behaviorComparisons = listOf(
      buildBoolFlagGroup("rule_violation", R.string.trade_check_rule_violation, trades) { it.ruleViolation },
      buildBoolFlagGroup("fomo", R.string.trade_check_fomo, trades) { it.fomo },
      buildBoolFlagGroup("revenge_trading", R.string.trade_check_revenge, trades) { it.revengeTrading },
      buildBoolFlagGroup("overtrading", R.string.trade_check_overtrading, trades) { it.overtrading },
    )

    val mistakeMap = LinkedHashMap<String, MutableList<EvaluatedTrade>>()
    val mistakeDisplayNames = HashMap<String, String>()
    for (item in trades) {
      val uniqueTradeMistakes = item.trade.mistakes
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinctBy { it.lowercase(Locale.ROOT) }
      for (mistake in uniqueTradeMistakes) {
        val key = mistake.lowercase(Locale.ROOT)
        mistakeMap.getOrPut(key) { mutableListOf() }.add(item)
        if (key !in mistakeDisplayNames) {
          mistakeDisplayNames[key] = mistake
        }
      }
    }

    val mistakeRows = mistakeMap.entries
      .map { (key, list) ->
        var impactSum = BigDecimal.ZERO
        var impactCount = 0
        for (item in list) {
          item.trade.mistakeImpact?.let { impact ->
            impactSum = impactSum.add(impact)
            impactCount += 1
          }
        }
        MistakeFrequencyRow(
          name = mistakeDisplayNames[key].orEmpty(),
          tradeCount = list.size,
          totalImpact = if (impactCount > 0) impactSum else null,
          impactTradeCount = impactCount,
        )
      }
      .sortedWith(
        compareByDescending<MistakeFrequencyRow> { it.tradeCount }
          .thenBy { it.name.lowercase(Locale.ROOT) },
      )

    var totalImpactSum = BigDecimal.ZERO
    var totalImpactCount = 0
    for (item in trades) {
      item.trade.mistakeImpact?.let { impact ->
        totalImpactSum = totalImpactSum.add(impact)
        totalImpactCount += 1
      }
    }

    return TradeStatsPsychology(
      ratingRows = ratingRows,
      scorecardRow = scorecardRow,
      behaviorComparisons = behaviorComparisons,
      mistakeRows = mistakeRows,
      totalMistakeImpact = if (totalImpactCount > 0) totalImpactSum else null,
      mistakeImpactCount = totalImpactCount,
    )
  }

  private fun buildRatingRow(
    key: String,
    @StringRes labelRes: Int,
    wins: List<EvaluatedTrade>,
    losses: List<EvaluatedTrade>,
    maxScore: Int = 10,
    extractor: (Trade) -> Int?,
  ): PsychologyRatingRow {
    val winVals = wins.mapNotNull { extractor(it.trade) }
    val lossVals = losses.mapNotNull { extractor(it.trade) }
    val winAvg = if (winVals.isNotEmpty()) {
      BigDecimal(winVals.sum()).divide(BigDecimal(winVals.size), SCORE_SCALE, RoundingMode.HALF_UP)
    } else {
      null
    }
    val lossAvg = if (lossVals.isNotEmpty()) {
      BigDecimal(lossVals.sum()).divide(BigDecimal(lossVals.size), SCORE_SCALE, RoundingMode.HALF_UP)
    } else {
      null
    }
    return PsychologyRatingRow(
      key = key,
      labelRes = labelRes,
      winAverage = winAvg,
      winCount = winVals.size,
      lossAverage = lossAvg,
      lossCount = lossVals.size,
      maxScore = maxScore,
    )
  }

  private fun buildBoolFlagGroup(
    key: String,
    @StringRes titleRes: Int,
    trades: List<EvaluatedTrade>,
    predicate: (Trade) -> Boolean,
  ): OrderFlowComparisonGroup {
    val withFlag = trades.filter { predicate(it.trade) }
    val withoutFlag = trades.filter { !predicate(it.trade) }
    return OrderFlowComparisonGroup(
      key = key,
      titleRes = titleRes,
      rows = listOf(
        buildBucketRow(
          key = "${key}_with",
          labelRes = R.string.stats_with_label,
          trades = withFlag,
        ),
        buildBucketRow(
          key = "${key}_without",
          labelRes = R.string.stats_without_label,
          trades = withoutFlag,
        ),
      ),
      documentedCount = trades.size,
      totalClosedTrades = trades.size,
    )
  }

  private fun buildBucketRow(
    key: String,
    rawLabel: String = "",
    @StringRes labelRes: Int? = null,
    trades: List<EvaluatedTrade>,
  ): TradeStatsBucketRow {
    if (trades.isEmpty()) {
      return TradeStatsBucketRow(
        key = key,
        rawLabel = rawLabel,
        labelRes = labelRes,
        tradeCount = 0,
      )
    }
    var wins = 0
    var losses = 0
    var breakevens = 0
    var netSum = BigDecimal.ZERO
    var rSum = BigDecimal.ZERO
    var rCount = 0
    for (item in trades) {
      when (item.outcome) {
        TradeOutcome.WIN -> wins += 1
        TradeOutcome.LOSS -> losses += 1
        TradeOutcome.BREAKEVEN -> breakevens += 1
      }
      netSum = netSum.add(item.netPnl)
      item.trade.realisedR?.let { r ->
        rSum = rSum.add(r)
        rCount += 1
      }
    }
    val total = trades.size
    val winRate = BigDecimal(wins)
      .multiply(HUNDRED)
      .divide(BigDecimal(total), PCT_SCALE, RoundingMode.HALF_UP)
    val avgR = if (rCount > 0) {
      rSum.divide(BigDecimal(rCount), RATIO_SCALE, RoundingMode.HALF_UP)
    } else {
      null
    }
    return TradeStatsBucketRow(
      key = key,
      rawLabel = rawLabel,
      labelRes = labelRes,
      tradeCount = total,
      wins = wins,
      losses = losses,
      breakevens = breakevens,
      winRatePct = winRate,
      netPnl = netSum,
      averageRealisedR = avgR,
      realisedRCount = rCount,
    )
  }

  fun formatWinRate(value: BigDecimal?): String {
    if (value == null) return TradeCalculator.MISSING_DISPLAY
    val rounded = value.setScale(1, RoundingMode.HALF_UP)
    return "${rounded.toPlainString()}%"
  }

  fun formatProfitFactor(value: BigDecimal?): String {
    if (value == null) return TradeCalculator.MISSING_DISPLAY
    val rounded = value.setScale(2, RoundingMode.HALF_UP)
    val formatter = DecimalFormat("0.00", DecimalFormatSymbols.getInstance(Locale.getDefault()))
    return formatter.format(rounded)
  }

  fun formatRatingAverage(value: BigDecimal?, maxScore: Int): String {
    if (value == null) return TradeCalculator.MISSING_DISPLAY
    val rounded = value.setScale(1, RoundingMode.HALF_UP)
    return "${rounded.toPlainString()} / $maxScore"
  }

  @SuppressLint("NewApi")
  private fun karachiDayOfWeekIso(epochMillis: Long): Int {
    return if (Build.VERSION.SDK_INT == 0 || Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.of(KARACHI_ZONE_ID))
        .dayOfWeek
        .value
    } else {
      val cal = Calendar.getInstance(TimeZone.getTimeZone(KARACHI_ZONE_ID)).apply {
        timeInMillis = epochMillis
      }
      when (cal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> DayOfWeek.MONDAY.value
        Calendar.TUESDAY -> DayOfWeek.TUESDAY.value
        Calendar.WEDNESDAY -> DayOfWeek.WEDNESDAY.value
        Calendar.THURSDAY -> DayOfWeek.THURSDAY.value
        Calendar.FRIDAY -> DayOfWeek.FRIDAY.value
        Calendar.SATURDAY -> DayOfWeek.SATURDAY.value
        else -> DayOfWeek.SUNDAY.value
      }
    }
  }

  @SuppressLint("NewApi")
  private fun lastDayOfMonth(year: Int, month: Int): Int {
    return if (Build.VERSION.SDK_INT == 0 || Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      LocalDate.of(year, month.coerceIn(1, 12), 1).lengthOfMonth()
    } else {
      Calendar.getInstance(TimeZone.getTimeZone(KARACHI_ZONE_ID)).apply {
        clear()
        set(year, month.coerceIn(1, 12) - 1, 1)
      }.getActualMaximum(Calendar.DAY_OF_MONTH)
    }
  }

  private fun formatShortKarachiDate(parts: KarachiDateTimeParts): String {
    val cal = Calendar.getInstance(TimeZone.getTimeZone(KARACHI_ZONE_ID), Locale.US).apply {
      clear()
      set(parts.year, parts.month - 1, parts.dayOfMonth, 12, 0, 0)
    }
    val monthName = cal.getDisplayName(Calendar.MONTH, Calendar.SHORT, Locale.getDefault()) ?: ""
    return "$monthName ${parts.dayOfMonth}"
  }
}
