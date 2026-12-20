package com.example.model

import androidx.compose.runtime.Immutable
import java.math.BigDecimal
import java.math.RoundingMode

private val TWO = BigDecimal("2")
private val HUNDRED = BigDecimal("100")

/**
 * Splits a free-text list of price levels (e.g. HVN, LVN, naked POC) into parsed BigDecimals,
 * skipping any token that cannot be parsed as a valid non-negative number.
 */
fun parsePriceLevelList(raw: String?): List<BigDecimal> {
  val text = raw?.trim().orEmpty()
  if (text.isEmpty()) return emptyList()
  // Replace separators that break multi-value lists while preserving thousands commas inside digits
  val tokens = text
    .replace(';', '\n')
    .replace('|', '\n')
    .replace('/', '\n')
    .split(Regex("[\n\t]+|(?<=\\d)\\s*,\\s+(?=\\d)|(?<![\\d.,+-])\\s+|,\\s+"))
  val result = mutableListOf<BigDecimal>()
  for (rawToken in tokens) {
    val cleaned = rawToken.trim().trimEnd(',', '.')
    if (cleaned.isEmpty()) continue
    // Handle comma-separated values without spaces like "100,200,300" when chunks aren't 3-digit groups
    val subTokens = splitCompactCommaPrices(cleaned)
    for (sub in subTokens) {
      val candidate = sub.trim().replace(Regex("^[^0-9۰-۹٠-٩.+-]+"), "")
        .replace(Regex("[^0-9۰-۹٠-٩kKmMbB]+$"), "")
      if (candidate.isEmpty()) continue
      val parsed = ForgivingNumberParser.parse(
        raw = candidate,
        allowNegative = false,
        allowSuffixes = true,
        allowApproxAndPercent = true,
      )
      if (parsed is ForgivingNumberParser.ParseResult.Valid) {
        result += cleanNumber(parsed.value)
      }
    }
  }
  return result
}

private fun splitCompactCommaPrices(token: String): List<String> {
  if (',' !in token) return listOf(token)
  // If it looks like a single number with thousands separator(s) (e.g. 64,200 or 1,234.5), keep whole
  if (Regex("^\\d{1,3}(,\\d{3})+(\\.\\d+)?[kKmMbB]?$").matches(token)) return listOf(token)
  // If it looks like a single decimal comma (e.g. 64,5 or 64,25), keep whole
  if (Regex("^\\d+,\\d{1,2}$").matches(token)) return listOf(token)
  return token.split(',').filter { it.isNotBlank() }
}

@Immutable
data class FootprintBarSummary(
  val id: String,
  val label: String,
  val volume: BigDecimal?,
  val delta: BigDecimal?,
  val buyVolume: BigDecimal?,
  val sellVolume: BigDecimal?,
  val pocPrice: BigDecimal?,
  val timeMillis: Long?,
)

@Immutable
data class FootprintVisualSummary(
  val bars: List<FootprintBarSummary>,
  val candleCount: Int,
  val totalVolume: BigDecimal?,
  val totalDelta: BigDecimal?,
  val totalDeltaPct: BigDecimal?,
  val strongestDeltaLabel: String?,
  val strongestDeltaValue: BigDecimal?,
  val weakestDeltaLabel: String?,
  val weakestDeltaValue: BigDecimal?,
  val nakedPocLevels: String?,
  val exhaustionCount: Int,
  val absorptionCount: Int,
  val draftCount: Int,
) {
  val hasChartData: Boolean get() = bars.any {
    (it.buyVolume != null && it.sellVolume != null) || it.volume != null || it.delta != null
  }
}

object FootprintVisualSummaryCalculator {
  fun compute(
    candles: List<Pair<TradeFlowItem, FootprintCandleData>>,
    nakedPocRaw: String?,
    draftKeyCount: Int = 0,
    labelFormatter: (TradeFlowItem, FootprintCandleData, Int) -> String = { _, candle, index ->
      candle.label?.trim()?.ifEmpty { null } ?: "#${index + 1}"
    },
  ): FootprintVisualSummary {
    val active = mutableListOf<Pair<TradeFlowItem, FootprintCandleData>>()
    var draftCandles = 0
    for (entry in candles) {
      val (item, _) = entry
      if (item.isDeleted) continue
      if (item.source == TradeFlowSource.AI_DRAFT) {
        draftCandles += 1
      } else {
        active += entry
      }
    }

    var volumeSum = BigDecimal.ZERO
    var hasAnyVolume = false
    var deltaSum = BigDecimal.ZERO
    var hasAnyDelta = false

    var strongestLabel: String? = null
    var strongestDelta: BigDecimal? = null
    var weakestLabel: String? = null
    var weakestDelta: BigDecimal? = null

    var exhaustionCount = 0
    var absorptionCount = 0

    val bars = active.mapIndexed { index, (item, candle) ->
      val lbl = labelFormatter(item, candle, index)
      val vol = candle.volume
      val dlt = candle.delta

      if (vol != null) {
        volumeSum = volumeSum.add(vol)
        hasAnyVolume = true
      }
      if (dlt != null) {
        deltaSum = deltaSum.add(dlt)
        hasAnyDelta = true
        if (strongestDelta == null || dlt > strongestDelta) {
          strongestDelta = dlt
          strongestLabel = lbl
        }
        if (weakestDelta == null || dlt < weakestDelta) {
          weakestDelta = dlt
          weakestLabel = lbl
        }
      }

      if (!candle.exhaustion.isNullOrBlank()) exhaustionCount += 1
      if (!candle.absorption.isNullOrBlank()) absorptionCount += 1

      val (buyVol, sellVol) = computeBuySellSplit(candle)
      FootprintBarSummary(
        id = item.id,
        label = lbl,
        volume = vol,
        delta = dlt,
        buyVolume = buyVol,
        sellVolume = sellVol,
        pocPrice = candle.pocPrice,
        timeMillis = candle.timeMillis,
      )
    }

    val totalVol = if (hasAnyVolume) cleanNumber(volumeSum) else null
    val totalDelta = if (hasAnyDelta) cleanNumber(deltaSum) else null
    val totalDeltaPct = if (totalVol != null && totalDelta != null && totalVol.compareTo(BigDecimal.ZERO) > 0) {
      cleanNumber(totalDelta.multiply(HUNDRED).divide(totalVol, 2, RoundingMode.HALF_UP))
    } else {
      null
    }

    return FootprintVisualSummary(
      bars = bars,
      candleCount = active.size,
      totalVolume = totalVol,
      totalDelta = totalDelta,
      totalDeltaPct = totalDeltaPct,
      strongestDeltaLabel = strongestLabel,
      strongestDeltaValue = strongestDelta?.let(::cleanNumber),
      weakestDeltaLabel = weakestLabel,
      weakestDeltaValue = weakestDelta?.let(::cleanNumber),
      nakedPocLevels = nakedPocRaw?.trim()?.ifEmpty { null },
      exhaustionCount = exhaustionCount,
      absorptionCount = absorptionCount,
      draftCount = draftCandles + draftKeyCount,
    )
  }

  /**
   * Computes buy and sell volume from (volume + delta) / 2 and (volume - delta) / 2.
   * Falls back to explicit buyVolume/sellVolume when volume or delta is missing.
   */
  fun computeBuySellSplit(candle: FootprintCandleData): Pair<BigDecimal?, BigDecimal?> {
    val vol = candle.volume
    val dlt = candle.delta
    if (vol != null && dlt != null) {
      val buy = vol.add(dlt).divide(TWO, 4, RoundingMode.HALF_UP).max(BigDecimal.ZERO)
      val sell = vol.subtract(dlt).divide(TWO, 4, RoundingMode.HALF_UP).max(BigDecimal.ZERO)
      return cleanNumber(buy) to cleanNumber(sell)
    }
    return candle.buyVolume?.max(BigDecimal.ZERO)?.let(::cleanNumber) to
      candle.sellVolume?.max(BigDecimal.ZERO)?.let(::cleanNumber)
  }
}

@Immutable
data class CvdVisualSummary(
  val cvdAtEntry: BigDecimal?,
  val cvdAtExit: BigDecimal?,
  val change: BigDecimal?,
  val direction: String?,
  val deltaDivergence: Boolean?,
  val priceCvdDivergence: Boolean?,
  val draftCount: Int,
)

object CvdVisualSummaryCalculator {
  fun compute(
    valuesByKey: Map<String, OrderFlowInputValue>,
    manualPoints: List<Pair<TradeFlowItem, CvdPointData>>,
    aiDraftKeys: Set<String> = emptySet(),
  ): CvdVisualSummary {
    val entry = if (OrderFlowFieldCatalog.KEY_CVD_AT_ENTRY in aiDraftKeys) {
      null
    } else {
      OrderFlowNumberParser.parseDecimal(valuesByKey[OrderFlowFieldCatalog.KEY_CVD_AT_ENTRY]?.textValue)
    }
    val exit = if (OrderFlowFieldCatalog.KEY_CVD_AT_EXIT in aiDraftKeys) {
      null
    } else {
      OrderFlowNumberParser.parseDecimal(valuesByKey[OrderFlowFieldCatalog.KEY_CVD_AT_EXIT]?.textValue)
    }
    val change = if (entry != null && exit != null) {
      cleanNumber(exit.subtract(entry))
    } else {
      null
    }
    val direction = if (OrderFlowFieldCatalog.KEY_CVD_DIRECTION in aiDraftKeys) {
      null
    } else {
      valuesByKey[OrderFlowFieldCatalog.KEY_CVD_DIRECTION]?.textValue?.trim()?.ifEmpty { null }
    }
    val deltaDiv = if (OrderFlowFieldCatalog.KEY_CVD_DELTA_DIVERGENCE in aiDraftKeys) {
      null
    } else {
      valuesByKey[OrderFlowFieldCatalog.KEY_CVD_DELTA_DIVERGENCE]?.boolValue
    }
    val priceCvdDiv = if (OrderFlowFieldCatalog.KEY_CVD_PRICE_CVD_DIVERGENCE in aiDraftKeys) {
      null
    } else {
      valuesByKey[OrderFlowFieldCatalog.KEY_CVD_PRICE_CVD_DIVERGENCE]?.boolValue
    }
    val draftPoints = manualPoints.count { !it.first.isDeleted && it.first.source == TradeFlowSource.AI_DRAFT }
    val draftKeyCount = aiDraftKeys.count { it.startsWith("cvd_") }
    return CvdVisualSummary(
      cvdAtEntry = entry,
      cvdAtExit = exit,
      change = change,
      direction = direction,
      deltaDivergence = deltaDiv,
      priceCvdDivergence = priceCvdDiv,
      draftCount = draftPoints + draftKeyCount,
    )
  }
}

enum class EntryLocationVsValueArea {
  ABOVE_VAH,
  INSIDE_VALUE_AREA,
  BELOW_VAL,
}

@Immutable
data class VolumeProfileVisualSummary(
  val poc: BigDecimal?,
  val vah: BigDecimal?,
  val valPrice: BigDecimal?,
  val valueAreaWidth: BigDecimal?,
  val hvnLevels: List<BigDecimal>,
  val lvnLevels: List<BigDecimal>,
  val hvnRaw: String?,
  val lvnRaw: String?,
  val developingPocLevels: List<BigDecimal>,
  val nakedPocLevels: List<BigDecimal>,
  val profileType: String?,
  val entryLocation: EntryLocationVsValueArea?,
  val distanceFromPocPrice: BigDecimal?,
  val distanceFromPocR: BigDecimal?,
  val draftCount: Int,
) {
  val hasChartData: Boolean
    get() = poc != null ||
      vah != null ||
      valPrice != null ||
      hvnLevels.isNotEmpty() ||
      lvnLevels.isNotEmpty() ||
      developingPocLevels.isNotEmpty() ||
      nakedPocLevels.isNotEmpty()
}

object VolumeProfileVisualSummaryCalculator {
  fun compute(
    valuesByKey: Map<String, OrderFlowInputValue>,
    entryPrice: BigDecimal?,
    stopLoss: BigDecimal?,
    aiDraftKeys: Set<String> = emptySet(),
  ): VolumeProfileVisualSummary {
    fun number(key: String): BigDecimal? =
      if (key in aiDraftKeys) null else OrderFlowNumberParser.parseDecimal(valuesByKey[key]?.textValue)

    fun text(key: String): String? =
      if (key in aiDraftKeys) null else valuesByKey[key]?.textValue?.trim()?.ifEmpty { null }

    val poc = number("vp_poc")
    val vah = number("vp_vah")
    val valPrice = number("vp_val")
    val vaWidth = if (vah != null && valPrice != null) {
      cleanNumber(vah.subtract(valPrice).abs())
    } else {
      null
    }

    val hvnRaw = text("vp_hvn_levels")
    val lvnRaw = text("vp_lvn_levels")
    val devPocRaw = text("vp_developing_poc_va")
    val nakedPocRaw = text("vp_naked_poc")
    val profileType = text("vp_profile_type")

    val entryLocation = computeEntryLocation(entryPrice = entryPrice, vah = vah, valPrice = valPrice)
    val distancePrice = computeDistanceFromPocPrice(entryPrice = entryPrice, poc = poc)
    val distanceR = computeDistanceFromPocR(entryPrice = entryPrice, stopLoss = stopLoss, poc = poc)
    val draftCount = aiDraftKeys.count { it.startsWith("vp_") }

    return VolumeProfileVisualSummary(
      poc = poc,
      vah = vah,
      valPrice = valPrice,
      valueAreaWidth = vaWidth,
      hvnLevels = parsePriceLevelList(hvnRaw),
      lvnLevels = parsePriceLevelList(lvnRaw),
      hvnRaw = hvnRaw,
      lvnRaw = lvnRaw,
      developingPocLevels = parsePriceLevelList(devPocRaw),
      nakedPocLevels = parsePriceLevelList(nakedPocRaw),
      profileType = profileType,
      entryLocation = entryLocation,
      distanceFromPocPrice = distancePrice,
      distanceFromPocR = distanceR,
      draftCount = draftCount,
    )
  }

  /**
   * Classifies [entryPrice] relative to the value area bounded by [valPrice] and [vah].
   * Tolerates swapped bounds defensively by using min/max.
   */
  fun computeEntryLocation(
    entryPrice: BigDecimal?,
    vah: BigDecimal?,
    valPrice: BigDecimal?,
  ): EntryLocationVsValueArea? {
    if (entryPrice == null || vah == null || valPrice == null) return null
    val low = minOf(valPrice, vah)
    val high = maxOf(valPrice, vah)
    return when {
      entryPrice > high -> EntryLocationVsValueArea.ABOVE_VAH
      entryPrice < low -> EntryLocationVsValueArea.BELOW_VAL
      else -> EntryLocationVsValueArea.INSIDE_VALUE_AREA
    }
  }

  /**
   * Signed distance from POC to entry price (`entryPrice - poc`).
   */
  fun computeDistanceFromPocPrice(
    entryPrice: BigDecimal?,
    poc: BigDecimal?,
  ): BigDecimal? {
    if (entryPrice == null || poc == null) return null
    return cleanNumber(entryPrice.subtract(poc))
  }

  /**
   * Signed distance from POC to entry price expressed in R (`(entryPrice - poc) / |entryPrice - stopLoss|`).
   * Returns null when entry, stop, or POC is missing, or when risk (`|entry - stop|`) is zero.
   */
  fun computeDistanceFromPocR(
    entryPrice: BigDecimal?,
    stopLoss: BigDecimal?,
    poc: BigDecimal?,
  ): BigDecimal? {
    if (entryPrice == null || stopLoss == null || poc == null) return null
    val risk = entryPrice.subtract(stopLoss).abs()
    if (risk.compareTo(BigDecimal.ZERO) == 0) return null
    val distance = entryPrice.subtract(poc)
    return cleanNumber(distance.divide(risk, 2, RoundingMode.HALF_UP))
  }
}

@Immutable
data class LiquidityVisualSummary(
  val nearestAbove: NearestLiquidityLevel?,
  val nearestBelow: NearestLiquidityLevel?,
  val buySideCount: Int,
  val sellSideCount: Int,
  val draftCount: Int,
)

object LiquidityVisualSummaryCalculator {
  fun compute(
    summary: LiquiditySummary,
    levels: List<Pair<TradeFlowItem, LiquidityLevelData>>,
    snapshotDraftCount: Int = 0,
    draftKeyCount: Int = 0,
  ): LiquidityVisualSummary {
    var buyCount = 0
    var sellCount = 0
    var draftLevels = 0
    for ((item, level) in levels) {
      if (item.isDeleted) continue
      if (item.source == TradeFlowSource.AI_DRAFT) {
        draftLevels += 1
        continue
      }
      when (level.side) {
        LiquiditySide.BUY_SIDE -> buyCount += 1
        LiquiditySide.SELL_SIDE -> sellCount += 1
        null -> Unit
      }
    }
    return LiquidityVisualSummary(
      nearestAbove = summary.nearestAbove,
      nearestBelow = summary.nearestBelow,
      buySideCount = buyCount,
      sellSideCount = sellCount,
      draftCount = draftLevels + snapshotDraftCount + draftKeyCount,
    )
  }
}

@Immutable
data class BookmapVisualSummary(
  val eventCount: Int,
  val wallCount: Int,
  val bidWallCount: Int,
  val askWallCount: Int,
  val draftCount: Int,
)

object BookmapVisualSummaryCalculator {
  fun compute(
    restingWalls: List<Pair<TradeFlowItem, LiquidityLevelData>>,
    bookEvents: List<Pair<TradeFlowItem, BookEventData>>,
    snapshotDraftCount: Int = 0,
  ): BookmapVisualSummary {
    var activeWalls = 0
    var bidWalls = 0
    var askWalls = 0
    var draftWalls = 0
    for ((item, wall) in restingWalls) {
      if (item.isDeleted) continue
      if (item.source == TradeFlowSource.AI_DRAFT) {
        draftWalls += 1
        continue
      }
      activeWalls += 1
      when (wall.resolvedWallSide()) {
        "BID" -> bidWalls += 1
        "ASK" -> askWalls += 1
      }
    }
    var activeEvents = 0
    var draftEvents = 0
    for ((item, _) in bookEvents) {
      if (item.isDeleted) continue
      if (item.source == TradeFlowSource.AI_DRAFT) {
        draftEvents += 1
      } else {
        activeEvents += 1
      }
    }
    return BookmapVisualSummary(
      eventCount = activeEvents,
      wallCount = activeWalls,
      bidWallCount = bidWalls,
      askWallCount = askWalls,
      draftCount = draftWalls + draftEvents + snapshotDraftCount,
    )
  }
}
