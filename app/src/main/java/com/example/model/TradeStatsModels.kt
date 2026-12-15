package com.example.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.example.R
import java.math.BigDecimal

const val TRADE_STATS_LOW_SAMPLE_THRESHOLD = 10

enum class TradeStatsPeriod(
  @StringRes val labelRes: Int,
) {
  THIS_WEEK(R.string.stats_period_this_week),
  THIS_MONTH(R.string.stats_period_this_month),
  THIS_YEAR(R.string.stats_period_this_year),
  ALL(R.string.stats_period_all),
  CUSTOM(R.string.stats_period_custom),
}

enum class SessionFilterOption(
  @StringRes val labelRes: Int,
) {
  ALL(R.string.stats_filter_all),
  ASIA(R.string.trade_session_asia),
  LONDON(R.string.trade_session_london),
  NEW_YORK(R.string.trade_session_new_york),
  OFF_SESSION(R.string.trade_session_off),
}

@Immutable
data class TradeStatsFilterState(
  val period: TradeStatsPeriod = TradeStatsPeriod.ALL,
  val customFromMillis: Long? = null,
  val customToMillis: Long? = null,
  val instrument: String? = null,
  val session: SessionFilterOption = SessionFilterOption.ALL,
  val direction: TradeDirection? = null,
  val strategy: String? = null,
  val setup: String? = null,
) {
  val hasActiveFilters: Boolean
    get() = period != TradeStatsPeriod.ALL ||
      instrument != null ||
      session != SessionFilterOption.ALL ||
      direction != null ||
      strategy != null ||
      setup != null
}

@Immutable
data class TradeStatsFilterOptions(
  val instruments: List<String> = emptyList(),
  val strategies: List<String> = emptyList(),
  val setups: List<String> = emptyList(),
  val hasOffSessionTrades: Boolean = false,
)

@Immutable
data class TradeStatsHeadline(
  val closedTrades: Int = 0,
  val wins: Int = 0,
  val losses: Int = 0,
  val breakevens: Int = 0,
  val winRatePct: BigDecimal? = null,
  val netPnl: BigDecimal? = null,
  val grossProfit: BigDecimal? = null,
  val grossProfitCount: Int = 0,
  val grossLoss: BigDecimal? = null,
  val grossLossCount: Int = 0,
  val profitFactor: BigDecimal? = null,
  val expectancy: BigDecimal? = null,
  val averageRealisedR: BigDecimal? = null,
  val realisedRCount: Int = 0,
  val averageWin: BigDecimal? = null,
  val averageLoss: BigDecimal? = null,
  val largestWin: BigDecimal? = null,
  val largestLoss: BigDecimal? = null,
  val maxConsecutiveWins: Int = 0,
  val maxConsecutiveLosses: Int = 0,
  val maxDrawdown: BigDecimal? = null,
  val averageHoldingTimeMillis: Long? = null,
  val holdingTimeCount: Int = 0,
) {
  val isLowSample: Boolean
    get() = closedTrades in 1 until TRADE_STATS_LOW_SAMPLE_THRESHOLD
}

@Immutable
data class EquityCurvePoint(
  val tradeId: String,
  val effectiveTimeMillis: Long,
  val karachiDateKey: String,
  val tradeNetPnl: BigDecimal,
  val cumulativeNetPnl: BigDecimal,
  val drawdownFromPeak: BigDecimal,
)

@Immutable
data class DailyPnlBar(
  val dateKey: String,
  val displayDate: String,
  val netPnl: BigDecimal,
  val tradeCount: Int,
)

@Immutable
data class TradeStatsBucketRow(
  val key: String,
  val rawLabel: String = "",
  @StringRes val labelRes: Int? = null,
  val tradeCount: Int = 0,
  val wins: Int = 0,
  val losses: Int = 0,
  val breakevens: Int = 0,
  val winRatePct: BigDecimal? = null,
  val netPnl: BigDecimal? = null,
  val averageRealisedR: BigDecimal? = null,
  val realisedRCount: Int = 0,
) {
  val isLowSample: Boolean
    get() = tradeCount in 1 until TRADE_STATS_LOW_SAMPLE_THRESHOLD
}

@Immutable
data class OrderFlowComparisonGroup(
  val key: String,
  @StringRes val titleRes: Int,
  val rows: List<TradeStatsBucketRow>,
  val documentedCount: Int,
  val totalClosedTrades: Int,
)

@Immutable
data class PsychologyRatingRow(
  val key: String,
  @StringRes val labelRes: Int,
  val winAverage: BigDecimal? = null,
  val winCount: Int = 0,
  val lossAverage: BigDecimal? = null,
  val lossCount: Int = 0,
  val maxScore: Int = 10,
) {
  val isWinLowSample: Boolean
    get() = winCount in 1 until TRADE_STATS_LOW_SAMPLE_THRESHOLD

  val isLossLowSample: Boolean
    get() = lossCount in 1 until TRADE_STATS_LOW_SAMPLE_THRESHOLD
}

@Immutable
data class MistakeFrequencyRow(
  val name: String,
  val tradeCount: Int,
  val totalImpact: BigDecimal? = null,
  val impactTradeCount: Int = 0,
) {
  val isLowSample: Boolean
    get() = tradeCount in 1 until TRADE_STATS_LOW_SAMPLE_THRESHOLD
}

@Immutable
data class TradeStatsPsychology(
  val ratingRows: List<PsychologyRatingRow> = emptyList(),
  val scorecardRow: PsychologyRatingRow = PsychologyRatingRow(
    key = "scorecard_total",
    labelRes = R.string.stats_psych_scorecard,
    maxScore = 40,
  ),
  val behaviorComparisons: List<OrderFlowComparisonGroup> = emptyList(),
  val mistakeRows: List<MistakeFrequencyRow> = emptyList(),
  val totalMistakeImpact: BigDecimal? = null,
  val mistakeImpactCount: Int = 0,
)

@Immutable
data class TradeStatsSnapshot(
  val totalEligibleClosedTrades: Int = 0,
  val filteredClosedTrades: Int = 0,
  val filterOptions: TradeStatsFilterOptions = TradeStatsFilterOptions(),
  val headline: TradeStatsHeadline = TradeStatsHeadline(),
  val equityCurve: List<EquityCurvePoint> = emptyList(),
  val dailyPnlBars: List<DailyPnlBar> = emptyList(),
  val bySession: List<TradeStatsBucketRow> = emptyList(),
  val byKillZone: List<TradeStatsBucketRow> = emptyList(),
  val byInstrument: List<TradeStatsBucketRow> = emptyList(),
  val byDirection: List<TradeStatsBucketRow> = emptyList(),
  val byStrategy: List<TradeStatsBucketRow> = emptyList(),
  val bySetup: List<TradeStatsBucketRow> = emptyList(),
  val byDayOfWeek: List<TradeStatsBucketRow> = emptyList(),
  val byHourOfDay: List<TradeStatsBucketRow> = emptyList(),
  val orderFlowWithVsWithout: List<OrderFlowComparisonGroup> = emptyList(),
  val orderFlowInterpretation: List<OrderFlowComparisonGroup> = emptyList(),
  val psychology: TradeStatsPsychology = TradeStatsPsychology(),
)
