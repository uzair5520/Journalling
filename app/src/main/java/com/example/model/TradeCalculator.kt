package com.example.model

import androidx.compose.runtime.Immutable
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

@Immutable
data class TradeCalculationInput(
  val direction: TradeDirection,
  val entryPrice: BigDecimal?,
  val exitPrice: BigDecimal?,
  val stopLoss: BigDecimal?,
  val takeProfit: BigDecimal?,
  val size: BigDecimal?,
  val pointValue: BigDecimal?,
  val fees: BigDecimal?,
  val accountSize: BigDecimal?,
  val entryTimeMillis: Long?,
  val exitTimeMillis: Long?,
  val pnlIsManual: Boolean,
  val manualGrossPnl: BigDecimal?,
)

@Immutable
data class TradeComputedMetrics(
  val durationMillis: Long? = null,
  val initialRisk: BigDecimal? = null,
  val plannedRr: BigDecimal? = null,
  val grossPnl: BigDecimal? = null,
  val netPnl: BigDecimal? = null,
  val realisedR: BigDecimal? = null,
  val returnPct: BigDecimal? = null,
  val outcome: TradeOutcome? = null,
)

@Immutable
data class TradeScorecardSummary(
  val total: Int? = null,
  val answeredCount: Int = 0,
  val maxTotal: Int = 40,
)

@Immutable
data class TradePsychologyChecklistSummary(
  val keptCount: Int = 0,
  val totalPositiveCount: Int = 5,
  val violationCount: Int = 0,
)

object TradeCalculator {
  const val MISSING_DISPLAY = "-"
  private const val RATIO_SCALE = 4
  private const val PCT_SCALE = 4
  private const val PNL_SCALE = 6
  private val HUNDRED = BigDecimal("100")

  fun parseDecimal(raw: String?): BigDecimal? {
    val cleaned = raw?.trim().orEmpty().replace(",", "")
    if (cleaned.isEmpty() || cleaned == "." || cleaned == "-" || cleaned == "+" || cleaned == "-." || cleaned == "+.") {
      return null
    }
    return runCatching { BigDecimal(cleaned) }.getOrNull()
  }

  /**
   * Parses an optional field that has a numeric default when left blank,
   * while returning null when the text is non-blank and unparseable.
   */
  fun parseDecimalWithBlankDefault(raw: String?, blankDefault: BigDecimal): BigDecimal? {
    if (raw.isNullOrBlank()) return blankDefault
    return parseDecimal(raw)
  }

  fun normalizeForStorage(value: BigDecimal?): String? {
    if (value == null) return null
    val normalized = value.stripTrailingZeros()
    return if (normalized.compareTo(BigDecimal.ZERO) == 0) "0" else normalized.toPlainString()
  }

  fun compute(input: TradeCalculationInput): TradeComputedMetrics {
    val durationMillis = if (
      input.entryTimeMillis != null &&
      input.exitTimeMillis != null &&
      input.exitTimeMillis >= input.entryTimeMillis
    ) {
      input.exitTimeMillis - input.entryTimeMillis
    } else {
      null
    }

    val validSize = input.size?.takeIf { it.compareTo(BigDecimal.ZERO) > 0 }
    val validPointValue = input.pointValue?.takeIf { it.compareTo(BigDecimal.ZERO) > 0 }

    val priceRiskDistance = if (input.entryPrice != null && input.stopLoss != null) {
      input.entryPrice.subtract(input.stopLoss).abs()
    } else {
      null
    }

    val initialRisk = if (priceRiskDistance != null && validSize != null && validPointValue != null) {
      priceRiskDistance
        .multiply(validSize)
        .multiply(validPointValue)
        .setScale(PNL_SCALE, RoundingMode.HALF_UP)
        .cleanZero()
    } else {
      null
    }

    val plannedRr = if (
      input.entryPrice != null &&
      input.takeProfit != null &&
      priceRiskDistance != null &&
      priceRiskDistance.compareTo(BigDecimal.ZERO) > 0
    ) {
      val rewardDistance = when (input.direction) {
        TradeDirection.LONG -> input.takeProfit.subtract(input.entryPrice)
        TradeDirection.SHORT -> input.entryPrice.subtract(input.takeProfit)
      }
      rewardDistance
        .divide(priceRiskDistance, RATIO_SCALE, RoundingMode.HALF_UP)
        .cleanZero()
    } else {
      null
    }

    // Slippage is explicitly NOT subtracted again from gross or net P&L.
    val grossPnl = if (input.pnlIsManual) {
      input.manualGrossPnl?.cleanZero()
    } else if (
      input.entryPrice != null &&
      input.exitPrice != null &&
      validSize != null &&
      validPointValue != null
    ) {
      val priceDiff = when (input.direction) {
        TradeDirection.LONG -> input.exitPrice.subtract(input.entryPrice)
        TradeDirection.SHORT -> input.entryPrice.subtract(input.exitPrice)
      }
      priceDiff
        .multiply(validSize)
        .multiply(validPointValue)
        .setScale(PNL_SCALE, RoundingMode.HALF_UP)
        .cleanZero()
    } else {
      null
    }

    val netPnl = if (grossPnl != null && input.fees != null) {
      grossPnl
        .subtract(input.fees)
        .setScale(PNL_SCALE, RoundingMode.HALF_UP)
        .cleanZero()
    } else {
      null
    }

    val realisedR = if (
      netPnl != null &&
      initialRisk != null &&
      initialRisk.compareTo(BigDecimal.ZERO) > 0
    ) {
      netPnl
        .divide(initialRisk, RATIO_SCALE, RoundingMode.HALF_UP)
        .cleanZero()
    } else {
      null
    }

    val returnPct = if (
      netPnl != null &&
      input.accountSize != null &&
      input.accountSize.compareTo(BigDecimal.ZERO) > 0
    ) {
      netPnl
        .multiply(HUNDRED)
        .divide(input.accountSize, PCT_SCALE, RoundingMode.HALF_UP)
        .cleanZero()
    } else {
      null
    }

    val outcome = netPnl?.let {
      when {
        it.compareTo(BigDecimal.ZERO) > 0 -> TradeOutcome.WIN
        it.compareTo(BigDecimal.ZERO) < 0 -> TradeOutcome.LOSS
        else -> TradeOutcome.BREAKEVEN
      }
    }

    return TradeComputedMetrics(
      durationMillis = durationMillis,
      initialRisk = initialRisk,
      plannedRr = plannedRr,
      grossPnl = grossPnl,
      netPnl = netPnl,
      realisedR = realisedR,
      returnPct = returnPct,
      outcome = outcome,
    )
  }

  fun formatAmount(value: BigDecimal?, signed: Boolean = false): String {
    if (value == null) return MISSING_DISPLAY
    val rounded = value.setScale(2, RoundingMode.HALF_UP)
    val cmp = rounded.compareTo(BigDecimal.ZERO)
    val absValue = rounded.abs()
    val formatter = DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.getDefault()))
    val formatted = formatter.format(absValue)
    return when {
      cmp > 0 -> if (signed) "+$formatted" else formatted
      cmp < 0 -> "-$formatted"
      else -> formatted
    }
  }

  fun formatR(value: BigDecimal?, signed: Boolean = false): String {
    if (value == null) return MISSING_DISPLAY
    val rounded = value.setScale(2, RoundingMode.HALF_UP)
    val cmp = rounded.compareTo(BigDecimal.ZERO)
    val absText = rounded.abs().toPlainString()
    return when {
      cmp > 0 -> if (signed) "+${absText}R" else "${absText}R"
      cmp < 0 -> "-${absText}R"
      else -> "0.00R"
    }
  }

  fun formatPercent(value: BigDecimal?): String {
    if (value == null) return MISSING_DISPLAY
    val rounded = value.setScale(2, RoundingMode.HALF_UP)
    val cmp = rounded.compareTo(BigDecimal.ZERO)
    val absText = rounded.abs().toPlainString()
    return when {
      cmp > 0 -> "+$absText%"
      cmp < 0 -> "-$absText%"
      else -> "0.00%"
    }
  }

  fun formatDuration(durationMillis: Long?): String {
    if (durationMillis == null || durationMillis < 0L) return MISSING_DISPLAY
    val totalMinutes = durationMillis / 60_000L
    if (totalMinutes == 0L) return "< 1m"
    val days = totalMinutes / (24L * 60L)
    val hours = (totalMinutes % (24L * 60L)) / 60L
    val minutes = totalMinutes % 60L
    return buildString {
      if (days > 0L) append("${days}d ")
      if (hours > 0L) append("${hours}h ")
      if (minutes > 0L || isEmpty()) append("${minutes}m")
    }.trim()
  }

  fun computeScorecard(
    setupQuality: Int?,
    orderFlowConfidence: Int?,
    executionQuality: Int?,
    discipline: Int?,
  ): TradeScorecardSummary {
    val setValues = listOfNotNull(
      setupQuality?.coerceIn(0, 10),
      orderFlowConfidence?.coerceIn(0, 10),
      executionQuality?.coerceIn(0, 10),
      discipline?.coerceIn(0, 10),
    )
    return TradeScorecardSummary(
      total = if (setValues.isEmpty()) null else setValues.sum(),
      answeredCount = setValues.size,
      maxTotal = 40,
    )
  }

  fun computeChecklistSummary(
    planConfirmed: Boolean,
    marketPrepDone: Boolean,
    setupValid: Boolean,
    sizingDiscipline: Boolean,
    slAdherence: Boolean,
    ruleViolation: Boolean,
    fomo: Boolean,
    revengeTrading: Boolean,
    overtrading: Boolean,
  ): TradePsychologyChecklistSummary {
    val kept = listOf(
      planConfirmed,
      marketPrepDone,
      setupValid,
      sizingDiscipline,
      slAdherence,
    ).count { it }
    val violations = listOf(
      ruleViolation,
      fomo,
      revengeTrading,
      overtrading,
    ).count { it }
    return TradePsychologyChecklistSummary(
      keptCount = kept,
      totalPositiveCount = 5,
      violationCount = violations,
    )
  }

  fun resolveOutcome(
    outcomeManual: Boolean,
    manualOutcome: TradeOutcome?,
    computedOutcome: TradeOutcome?,
  ): TradeOutcome? = if (outcomeManual) manualOutcome else computedOutcome

  private fun BigDecimal.cleanZero(): BigDecimal {
    val stripped = stripTrailingZeros()
    return if (stripped.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else stripped
  }
}
