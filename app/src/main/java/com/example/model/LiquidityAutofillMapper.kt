package com.example.model

import androidx.compose.runtime.Immutable
import com.example.data.remote.LiquidityAutofillLevelDto
import com.example.data.remote.LiquidityAutofillResponseDto
import com.example.data.remote.LiquidityAutofillScreenshotDto
import java.math.BigDecimal

const val DEFAULT_REVIEW_LIQUIDITY_SELECT_LIMIT = 20
const val AI_LIQUIDITY_ORIGIN = "AI_LIQUIDITY"

@Immutable
data class LiquidityAutofillMappedResult(
  val mappedLevels: List<LiquidityLevelData> = emptyList(),
  val skippedDuplicatesCount: Int = 0,
  val snapshots: List<LiquiditySnapshotData> = emptyList(),
  val snapshotBlock: String? = null,
  val referenceLastPrice: BigDecimal? = null,
  val bookmapPrefills: Map<String, String> = emptyMap(),
  val warnings: List<String> = emptyList(),
)

object LiquidityAutofillMapper {

  fun mapResponse(
    response: LiquidityAutofillResponseDto,
    entryPrice: BigDecimal?,
    existingConfirmedLevels: List<Pair<TradeFlowItem, LiquidityLevelData>>,
    installedCustomKeys: Set<String> = emptySet(),
  ): LiquidityAutofillMappedResult {
    val referenceLastPrice = response.screenshots
      .firstNotNullOfOrNull { it.chart?.last_price_num }

    val sortReferencePrice = entryPrice ?: referenceLastPrice

    val confirmedList = existingConfirmedLevels
      .filter { !it.first.isDeleted && it.first.source != TradeFlowSource.AI_DRAFT }
      .map { it.second }

    val symbolByImage = response.screenshots.mapNotNull { screenshot ->
      val imgKey = screenshot.image?.trim()?.lowercase()?.ifEmpty { null }
      val sym = screenshot.chart?.symbol?.trim()?.ifEmpty { null }
      if (imgKey != null && sym != null) imgKey to sym else null
    }.toMap()
    val distinctScreenshotSymbols = response.screenshots
      .mapNotNull { it.chart?.symbol?.trim()?.ifEmpty { null } }
      .distinct()
    val singleFallbackSymbol = distinctScreenshotSymbols.singleOrNull()

    val keptLevels = mutableListOf<LiquidityLevelData>()
    var skippedDuplicates = 0

    for (dto in response.levels) {
      val resolvedSymbol = dto.symbol?.trim()?.ifEmpty { null }
        ?: dto.image?.trim()?.lowercase()?.let { symbolByImage[it] }
        ?: singleFallbackSymbol
      val mapped = mapSingleLevel(dto, fallbackSymbol = resolvedSymbol) ?: continue
      val alreadyInConfirmed = confirmedList.any { isDuplicateLevel(it, mapped) }
      val alreadyInBatch = keptLevels.any { isDuplicateLevel(it, mapped) }
      if (alreadyInConfirmed || alreadyInBatch) {
        skippedDuplicates += 1
        continue
      }
      keptLevels += mapped
    }

    val sortedLevels = if (sortReferencePrice != null) {
      keptLevels.sortedWith(
        compareBy<LiquidityLevelData>(
          { distanceTo(it, sortReferencePrice) == null },
          { distanceTo(it, sortReferencePrice) },
        ),
      )
    } else {
      keptLevels
    }

    val snapshots = mapScreenshotsToSnapshots(response.screenshots)
    val snapshotBlock = buildSnapshotBlock(response.screenshots)
    val bookmapPrefills = buildBookmapPrefills(
      levels = response.levels,
      installedCustomKeys = installedCustomKeys,
    )
    val warnings = response.warnings
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .distinct()

    return LiquidityAutofillMappedResult(
      mappedLevels = sortedLevels,
      skippedDuplicatesCount = skippedDuplicates,
      snapshots = snapshots,
      snapshotBlock = snapshotBlock,
      referenceLastPrice = referenceLastPrice,
      bookmapPrefills = bookmapPrefills,
      warnings = warnings,
    )
  }

  fun mapSingleLevel(
    dto: LiquidityAutofillLevelDto,
    fallbackSymbol: String? = null,
  ): LiquidityLevelData? {
    val kindUpper = dto.kind?.trim()?.uppercase().orEmpty()
    val side: LiquiditySide?
    val levelType: LiquidityLevelType
    var wallSide: String? = null
    var liqSide: String? = null

    when (kindUpper) {
      "BID_WALL" -> {
        side = LiquiditySide.BUY_SIDE
        levelType = LiquidityLevelType.RESTING_WALL
        wallSide = "BID"
      }
      "ASK_WALL" -> {
        side = LiquiditySide.SELL_SIDE
        levelType = LiquidityLevelType.RESTING_WALL
        wallSide = "ASK"
      }
      "LIQUIDATION_ABOVE", "MAX_SHORT_LIQUIDATION" -> {
        side = LiquiditySide.BUY_SIDE
        levelType = LiquidityLevelType.LIQUIDATION_CLUSTER
        liqSide = "SHORT"
      }
      "LIQUIDATION_BELOW", "MAX_LONG_LIQUIDATION" -> {
        side = LiquiditySide.SELL_SIDE
        levelType = LiquidityLevelType.LIQUIDATION_CLUSTER
        liqSide = "LONG"
      }
      else -> {
        side = null
        levelType = LiquidityLevelType.OTHER
      }
    }

    val noteParts = listOfNotNull(
      dto.distance?.trim()?.ifEmpty { null },
      dto.age?.trim()?.ifEmpty { null },
      dto.venue?.trim()?.ifEmpty { null },
    )
    val notes = if (noteParts.isNotEmpty()) {
      "AI read: ${noteParts.joinToString(", ")}"
    } else {
      null
    }

    val symbol = dto.symbol?.trim()?.ifEmpty { null }
      ?: fallbackSymbol?.trim()?.ifEmpty { null }

    val candidate = LiquidityLevelData(
      side = side,
      levelType = levelType,
      priceFrom = dto.price_num,
      priceTo = null,
      size = dto.size_usd,
      sizeUnit = LiquiditySizeUnit.USD,
      intensity = null,
      status = null,
      timeMillis = null,
      role = null,
      wallSide = wallSide,
      liqSide = liqSide,
      origin = AI_LIQUIDITY_ORIGIN,
      notes = notes,
      age = dto.age?.trim()?.ifEmpty { null },
      symbol = symbol,
    )

    if (candidate.priceFrom == null && candidate.size == null && candidate.notes == null) {
      return null
    }
    return candidate
  }

  fun isDuplicateLevel(a: LiquidityLevelData, b: LiquidityLevelData): Boolean {
    if (a.side != b.side) return false
    if (a.levelType != b.levelType) return false
    return decimalsEqual(a.priceFrom, b.priceFrom)
  }

  fun sortDraftsAndSelectNearest(
    draftLevels: List<Pair<TradeFlowItem, LiquidityLevelData>>,
    referencePrice: BigDecimal?,
    limit: Int = DEFAULT_REVIEW_LIQUIDITY_SELECT_LIMIT,
    tradeInstrument: String? = null,
    skipWithoutSize: Boolean = false,
  ): Pair<List<Pair<TradeFlowItem, LiquidityLevelData>>, Set<String>> {
    val candidates = if (skipWithoutSize) {
      draftLevels.filter { it.second.size != null }
    } else {
      draftLevels
    }
    if (candidates.isEmpty()) return emptyList<Pair<TradeFlowItem, LiquidityLevelData>>() to emptySet()
    val sorted = if (referencePrice != null) {
      candidates.sortedWith(
        compareBy<Pair<TradeFlowItem, LiquidityLevelData>>(
          { distanceTo(it.second, referencePrice) == null },
          { distanceTo(it.second, referencePrice) },
          { it.first.sortOrder },
          { it.first.updatedAt },
          { it.first.id },
        ),
      )
    } else {
      candidates.sortedWith(
        compareBy<Pair<TradeFlowItem, LiquidityLevelData>>(
          { it.first.sortOrder },
          { it.first.updatedAt },
          { it.first.id },
        ),
      )
    }
    val selectedIds = sorted
      .asSequence()
      .filter { !InstrumentNormalizer.isMismatch(tradeInstrument, it.second.symbol) }
      .take(limit.coerceAtLeast(0))
      .map { it.first.id }
      .toSet()
    return sorted to selectedIds
  }

  fun distanceTo(level: LiquidityLevelData, referencePrice: BigDecimal?): BigDecimal? {
    if (referencePrice == null) return null
    val bounds = level.normalizedBounds() ?: return null
    val low = bounds.first
    val high = bounds.second
    return when {
      low.compareTo(referencePrice) > 0 -> low.subtract(referencePrice)
      high.compareTo(referencePrice) < 0 -> referencePrice.subtract(high)
      else -> BigDecimal.ZERO
    }
  }

  fun mapScreenshotsToSnapshots(screenshots: List<LiquidityAutofillScreenshotDto>): List<LiquiditySnapshotData> {
    if (screenshots.isEmpty()) return emptyList()
    return screenshots.mapNotNull { screenshot ->
      val chartType = screenshot.chart_type?.trim()?.ifEmpty { null }
      val chartDto = screenshot.chart
      val chart = if (chartDto != null) {
        val candidate = LiquiditySnapshotChartData(
          symbol = chartDto.symbol?.trim()?.ifEmpty { null },
          venue = chartDto.venue?.trim()?.ifEmpty { null },
          timeframeOrWindow = chartDto.timeframe_or_window?.trim()?.ifEmpty { null },
          model = chartDto.model?.trim()?.ifEmpty { null },
          lastPrice = chartDto.last_price?.trim()?.ifEmpty { null }
            ?: chartDto.last_price_num?.let { OrderFlowNumberParser.formatRawEditable(it) }?.ifEmpty { null },
          lastPriceNum = chartDto.last_price_num,
        )
        candidate.takeIf { it.hasAnyData() }
      } else {
        null
      }

      val seenPairs = mutableSetOf<String>()
      val summary = screenshot.summary.mapNotNull { pair ->
        val label = pair.label?.trim()?.ifEmpty { null } ?: return@mapNotNull null
        val value = pair.value?.trim()?.ifEmpty { null } ?: return@mapNotNull null
        val dedupeKey = "${label.lowercase()}|${value.lowercase()}"
        if (!seenPairs.add(dedupeKey)) return@mapNotNull null
        LiquiditySnapshotSummaryPair(label = label, value = value)
      }

      val snapshot = LiquiditySnapshotData(
        chartType = chartType,
        chart = chart,
        summary = summary,
      )
      snapshot.takeIf { it.hasAnyData() }
    }
  }

  fun buildSnapshotBlock(screenshots: List<LiquidityAutofillScreenshotDto>): String? {
    if (screenshots.isEmpty()) return null
    val blocks = screenshots.mapNotNull { screenshot ->
      val lines = mutableListOf<String>()
      val seen = mutableSetOf<String>()

      fun addPair(rawLabel: String?, rawValue: String?) {
        val label = rawLabel?.trim()?.ifEmpty { null } ?: return
        val value = rawValue?.trim()?.ifEmpty { null } ?: return
        val line = "$label: $value"
        if (seen.add(line.lowercase())) {
          lines += line
        }
      }

      screenshot.chart?.let { chart ->
        addPair("Symbol", chart.symbol)
        addPair("Venue", chart.venue)
        addPair("Timeframe / window", chart.timeframe_or_window)
        addPair("Model", chart.model)
        addPair("Last price", chart.last_price)
      }
      screenshot.summary.forEach { pair ->
        addPair(pair.label, pair.value)
      }

      lines.takeIf { it.isNotEmpty() }?.joinToString("\n")
    }
    return blocks.takeIf { it.isNotEmpty() }?.joinToString("\n\n")
  }

  fun buildBookmapPrefills(
    levels: List<LiquidityAutofillLevelDto>,
    installedCustomKeys: Set<String>,
  ): Map<String, String> {
    val hasBookmapPack = installedCustomKeys.any { it.startsWith(StarterPack.BOOKMAP.keyPrefix) }
    if (!hasBookmapPack) return emptyMap()

    val result = linkedMapOf<String, String>()

    val largestBidWall = levels
      .filter { it.kind?.trim().equals("BID_WALL", ignoreCase = true) }
      .maxWithOrNull(
        compareBy<LiquidityAutofillLevelDto> { it.size_usd != null }
          .thenBy { it.size_usd },
      )

    if (largestBidWall != null) {
      val priceKey = resolveBookmapKey(
        installedCustomKeys,
        "pack_bm_bid_wall_price",
        "pack_bm_resting_bid_wall_price",
      )
      val sizeKey = resolveBookmapKey(
        installedCustomKeys,
        "pack_bm_bid_wall_size",
        "pack_bm_resting_bid_wall_size",
      )
      if (priceKey != null && largestBidWall.price_num != null) {
        result[priceKey] = OrderFlowNumberParser.formatRawEditable(largestBidWall.price_num)
      }
      if (sizeKey != null && largestBidWall.size_usd != null) {
        result[sizeKey] = OrderFlowNumberParser.formatRawEditable(largestBidWall.size_usd)
      }
    }

    val largestAskWall = levels
      .filter { it.kind?.trim().equals("ASK_WALL", ignoreCase = true) }
      .maxWithOrNull(
        compareBy<LiquidityAutofillLevelDto> { it.size_usd != null }
          .thenBy { it.size_usd },
      )

    if (largestAskWall != null) {
      val priceKey = resolveBookmapKey(
        installedCustomKeys,
        "pack_bm_ask_wall_price",
        "pack_bm_resting_ask_wall_price",
      )
      val sizeKey = resolveBookmapKey(
        installedCustomKeys,
        "pack_bm_ask_wall_size",
        "pack_bm_resting_ask_wall_size",
      )
      if (priceKey != null && largestAskWall.price_num != null) {
        result[priceKey] = OrderFlowNumberParser.formatRawEditable(largestAskWall.price_num)
      }
      if (sizeKey != null && largestAskWall.size_usd != null) {
        result[sizeKey] = OrderFlowNumberParser.formatRawEditable(largestAskWall.size_usd)
      }
    }

    return result
  }

  private fun resolveBookmapKey(installedKeys: Set<String>, vararg candidates: String): String? =
    candidates.firstOrNull { it in installedKeys }

  private fun decimalsEqual(a: BigDecimal?, b: BigDecimal?): Boolean = when {
    a == null && b == null -> true
    a == null || b == null -> false
    else -> a.compareTo(b) == 0
  }
}
