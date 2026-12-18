package com.example.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.example.R
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter
import okio.Buffer
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID

const val MAX_FOOTPRINT_CANDLES_PER_TRADE = 40
const val MAX_LIQUIDITY_LEVELS_PER_TRADE = 40
const val MAX_BOOK_EVENTS_PER_TRADE = 60
const val DEFAULT_CHART_TIMEZONE = KARACHI_ZONE_ID
const val CVD_VISIBLE_WINDOW_NOTE =
  "CoinGlass CVD depends on the chart's visible window, so values from different screenshots may not match."

val FOOTPRINT_TIMEFRAME_PRESETS: List<String> = listOf("1m", "5m", "15m", "30m", "1h", "4h")

val CHART_TIMEZONE_PRESETS: List<String> = listOf(
  "Asia/Karachi",
  "UTC",
  "America/New_York",
  "Europe/London",
  "Asia/Dubai",
  "Asia/Tokyo",
)

enum class TradeFlowItemType {
  FOOTPRINT_CANDLE,
  CVD_POINT,
  LIQUIDITY_LEVEL,
  LIQUIDITY_SNAPSHOT,
  BOOK_EVENT,
  ;

  companion object {
    fun fromWire(value: String?): TradeFlowItemType? =
      entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) }
  }
}

enum class TradeFlowSource {
  USER,
  AI_DRAFT,
  AI_ACCEPTED,
  ;

  companion object {
    fun fromWire(value: String?): TradeFlowSource =
      entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) } ?: USER
  }
}

enum class FootprintChartSource(
  val wireValue: String,
  @StringRes val labelRes: Int,
) {
  COINGLASS("CoinGlass", R.string.of_fp_source_coinglass),
  OTHER("Other", R.string.of_fp_source_other),
  ;

  companion object {
    fun fromWire(value: String?): FootprintChartSource? =
      entries.firstOrNull { it.wireValue.equals(value?.trim(), ignoreCase = true) }
  }
}

enum class CvdType(
  val wireValue: String,
  @StringRes val labelRes: Int,
) {
  SPOT("Spot", R.string.of_cvd_type_spot),
  FUTURES("Futures", R.string.of_cvd_type_futures),
  AGGREGATED("Aggregated", R.string.of_cvd_type_aggregated),
  ;

  companion object {
    fun fromWire(value: String?): CvdType? =
      entries.firstOrNull { it.wireValue.equals(value?.trim(), ignoreCase = true) }
  }
}

enum class CvdDirection(
  val wireValue: String,
  @StringRes val labelRes: Int,
) {
  RISING("Rising", R.string.of_cvd_dir_rising),
  FALLING("Falling", R.string.of_cvd_dir_falling),
  FLAT("Flat", R.string.of_cvd_dir_flat),
  ;

  companion object {
    fun fromWire(value: String?): CvdDirection? =
      entries.firstOrNull { it.wireValue.equals(value?.trim(), ignoreCase = true) }
  }
}

enum class LiquiditySide(
  @StringRes val labelRes: Int,
) {
  BUY_SIDE(R.string.of_liq_buy_side_group),
  SELL_SIDE(R.string.of_liq_sell_side_group),
  ;

  companion object {
    fun fromWire(value: String?): LiquiditySide =
      fromWireOrNull(value) ?: BUY_SIDE

    fun fromWireOrNull(value: String?): LiquiditySide? =
      entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) }
  }
}

enum class LiquidityLevelType(
  @StringRes val labelRes: Int,
) {
  EQUAL_HIGHS(R.string.of_liq_type_equal_highs),
  EQUAL_LOWS(R.string.of_liq_type_equal_lows),
  PREV_DAY_HIGH(R.string.of_liq_type_prev_day_high),
  PREV_DAY_LOW(R.string.of_liq_type_prev_day_low),
  PREV_SESSION_HIGH(R.string.of_liq_type_prev_session_high),
  PREV_SESSION_LOW(R.string.of_liq_type_prev_session_low),
  LIQUIDATION_CLUSTER(R.string.of_liq_type_liquidation_cluster),
  RESTING_WALL(R.string.of_liq_type_resting_wall),
  STOP_POOL(R.string.of_liq_type_stop_pool),
  NAKED_POC(R.string.of_liq_type_naked_poc),
  OTHER(R.string.of_liq_type_other),
  ;

  companion object {
    fun fromWire(value: String?): LiquidityLevelType? =
      entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) }

    fun commonPresetsFor(side: LiquiditySide): List<LiquidityLevelType> = when (side) {
      LiquiditySide.BUY_SIDE -> listOf(
        EQUAL_HIGHS,
        PREV_DAY_HIGH,
        PREV_SESSION_HIGH,
        LIQUIDATION_CLUSTER,
        RESTING_WALL,
        STOP_POOL,
      )
      LiquiditySide.SELL_SIDE -> listOf(
        EQUAL_LOWS,
        PREV_DAY_LOW,
        PREV_SESSION_LOW,
        LIQUIDATION_CLUSTER,
        RESTING_WALL,
        STOP_POOL,
      )
    }
  }
}

enum class LiquiditySizeUnit(
  @StringRes val labelRes: Int,
) {
  USD(R.string.of_liq_unit_usd),
  CONTRACTS(R.string.of_liq_unit_contracts),
  OTHER(R.string.of_liq_unit_other),
  ;

  companion object {
    fun fromWire(value: String?): LiquiditySizeUnit? =
      entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) }
  }
}

enum class LiquidityIntensity(
  @StringRes val labelRes: Int,
) {
  LOW(R.string.of_liq_intensity_low),
  MEDIUM(R.string.of_liq_intensity_medium),
  HIGH(R.string.of_liq_intensity_high),
  ;

  companion object {
    fun fromWire(value: String?): LiquidityIntensity? =
      entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) }
  }
}

enum class LiquidityStatus(
  @StringRes val labelRes: Int,
) {
  UNTOUCHED(R.string.of_liq_status_untouched),
  SWEPT(R.string.of_liq_status_swept),
  ABSORBED(R.string.of_liq_status_absorbed),
  PULLED(R.string.of_liq_status_pulled),
  HELD(R.string.of_liq_status_held),
  TARGET_HIT(R.string.of_liq_status_target_hit),
  SPOOF_SUSPECTED(R.string.of_liq_status_spoof_suspected),
  ICEBERG(R.string.of_liq_status_iceberg),
  ;

  companion object {
    val RESTING_WALL_STATUSES: List<LiquidityStatus> = listOf(
      HELD,
      PULLED,
      ABSORBED,
      SPOOF_SUSPECTED,
      ICEBERG,
    )

    fun fromWire(value: String?): LiquidityStatus? =
      entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) }
  }
}

enum class BookEventType(
  @StringRes val labelRes: Int,
) {
  WALL_PLACED(R.string.of_bm_event_wall_placed),
  WALL_PULLED(R.string.of_bm_event_wall_pulled),
  WALL_HIT(R.string.of_bm_event_wall_hit),
  WALL_ABSORBED(R.string.of_bm_event_wall_absorbed),
  ICEBERG(R.string.of_bm_event_iceberg),
  SPOOF_SUSPECTED(R.string.of_bm_event_spoof_suspected),
  LARGE_BUY_ORDER(R.string.of_bm_event_large_buy_order),
  LARGE_SELL_ORDER(R.string.of_bm_event_large_sell_order),
  STOP_RUN(R.string.of_bm_event_stop_run),
  LIQUIDITY_VACUUM(R.string.of_bm_event_liquidity_vacuum),
  OTHER(R.string.of_bm_event_other),
  ;

  companion object {
    fun fromWire(value: String?): BookEventType? =
      entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) }
  }
}

enum class BookEventSide(
  @StringRes val labelRes: Int,
) {
  BUY(R.string.of_bm_side_buy),
  SELL(R.string.of_bm_side_sell),
  ;

  companion object {
    fun fromWire(value: String?): BookEventSide? =
      entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) }
  }
}

enum class LiquidityRole(
  @StringRes val labelRes: Int,
) {
  TARGET(R.string.of_liq_role_target),
  ENTRY_SUPPORT(R.string.of_liq_role_entry_support),
  INVALIDATION(R.string.of_liq_role_invalidation),
  CONTEXT(R.string.of_liq_role_context),
  ;

  companion object {
    fun fromWire(value: String?): LiquidityRole? =
      entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) }
  }
}

object OrderFlowNumberParser {
  sealed interface ParseResult {
    data object Empty : ParseResult
    data class Valid(val value: BigDecimal, val wasRoundedUnit: Boolean) : ParseResult
    data object Invalid : ParseResult
  }

  private val THOUSAND = BigDecimal("1000")
  private val MILLION = BigDecimal("1000000")
  private val BILLION = BigDecimal("1000000000")
  private val HUNDRED = BigDecimal("100")
  private val NUMBER_CORE_REGEX = Regex("^[+-]?(?:\\d+(?:\\.\\d+)?|\\.\\d+)$")

  fun parse(raw: String?, allowSuffixes: Boolean = true): ParseResult {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return ParseResult.Empty

    var cleaned = trimmed
      .replace('\u2212', '-') // Unicode minus −
      .replace('\u2013', '-') // En dash –
      .replace('\u2014', '-') // Em dash —
      .replace(",", "")
      .replace(" ", "")

    while (cleaned.startsWith("\u2248") || cleaned.startsWith("~")) {
      cleaned = cleaned.drop(1)
    }

    if (cleaned.endsWith("%")) {
      cleaned = cleaned.dropLast(1)
    }

    if (cleaned.isEmpty()) return ParseResult.Invalid

    var multiplier = BigDecimal.ONE
    var wasRoundedUnit = false
    if (allowSuffixes && cleaned.length >= 2) {
      val suffix = cleaned.last().uppercaseChar()
      val suffixMultiplier = when (suffix) {
        'K' -> THOUSAND
        'M' -> MILLION
        'B' -> BILLION
        else -> null
      }
      if (suffixMultiplier != null) {
        multiplier = suffixMultiplier
        wasRoundedUnit = suffix == 'K' || suffix == 'M'
        cleaned = cleaned.dropLast(1)
      }
    }

    if (!NUMBER_CORE_REGEX.matches(cleaned)) {
      return ParseResult.Invalid
    }

    val base = runCatching { BigDecimal(cleaned) }.getOrNull() ?: return ParseResult.Invalid
    val scaled = base.multiply(multiplier).stripTrailingZeros()
    val normalized = when {
      scaled.compareTo(BigDecimal.ZERO) == 0 -> BigDecimal.ZERO
      scaled.scale() < 0 -> scaled.setScale(0)
      else -> scaled
    }
    return ParseResult.Valid(value = normalized, wasRoundedUnit = wasRoundedUnit)
  }

  fun parseDecimal(raw: String?, allowSuffixes: Boolean = true): BigDecimal? =
    (parse(raw, allowSuffixes) as? ParseResult.Valid)?.value

  fun formatCompact(value: BigDecimal?, approx: Boolean = false): String {
    if (value == null) return TradeCalculator.MISSING_DISPLAY
    val cmp = value.compareTo(BigDecimal.ZERO)
    if (cmp == 0) return if (approx) "\u22480" else "0"
    val absVal = value.abs()
    val sign = if (cmp < 0) "-" else ""
    val prefix = if (approx) "\u2248" else ""
    val body = formatAbsCompactBody(absVal)
    return "$prefix$sign$body"
  }

  fun formatSignedCompact(value: BigDecimal?, approx: Boolean = false): String {
    if (value == null) return TradeCalculator.MISSING_DISPLAY
    val cmp = value.compareTo(BigDecimal.ZERO)
    if (cmp == 0) return if (approx) "\u22480" else "0"
    val sign = if (cmp > 0) "+" else "-"
    val prefix = if (approx) "\u2248" else ""
    val body = formatAbsCompactBody(value.abs())
    return "$prefix$sign$body"
  }

  fun formatPercent(value: BigDecimal?, signed: Boolean = true): String {
    if (value == null) return TradeCalculator.MISSING_DISPLAY
    val rounded = value.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros()
    val cmp = rounded.compareTo(BigDecimal.ZERO)
    if (cmp == 0) return "0%"
    val sign = when {
      cmp < 0 -> "-"
      signed && cmp > 0 -> "+"
      else -> ""
    }
    return "$sign${rounded.abs().toPlainString()}%"
  }

  fun formatRawEditable(value: BigDecimal?): String {
    if (value == null) return ""
    val stripped = value.stripTrailingZeros()
    return if (stripped.compareTo(BigDecimal.ZERO) == 0) "0" else stripped.toPlainString()
  }

  fun suggestDeltaPct(volume: BigDecimal?, delta: BigDecimal?): BigDecimal? {
    if (volume == null || delta == null || volume.compareTo(BigDecimal.ZERO) == 0) return null
    val pct = delta.multiply(HUNDRED)
      .divide(volume.abs(), 2, RoundingMode.HALF_UP)
      .stripTrailingZeros()
    return if (pct.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else pct
  }

  fun heatIntensityFraction(deltaPct: BigDecimal?): Float {
    if (deltaPct == null) return 0f
    val absPct = deltaPct.abs().toFloat()
    return (absPct / 40f).coerceIn(0f, 1f)
  }

  private fun formatAbsCompactBody(absVal: BigDecimal): String {
    return when {
      absVal >= BILLION -> "${formatShortScale(absVal, BILLION)}B"
      absVal >= MILLION -> "${formatShortScale(absVal, MILLION)}M"
      absVal >= THOUSAND -> "${formatShortScale(absVal, THOUSAND)}K"
      else -> {
        val scale = if (absVal >= BigDecimal("10")) 2 else 4
        val rounded = absVal.setScale(scale, RoundingMode.HALF_UP).stripTrailingZeros()
        if (rounded.compareTo(BigDecimal.ZERO) == 0) "0" else rounded.toPlainString()
      }
    }
  }

  private fun formatShortScale(absVal: BigDecimal, divisor: BigDecimal): String {
    val scaled = absVal.divide(divisor, 2, RoundingMode.HALF_UP).stripTrailingZeros()
    return if (scaled.compareTo(BigDecimal.ZERO) == 0) "0" else scaled.toPlainString()
  }
}

@Immutable
data class FootprintCandleData(
  val timeMillis: Long? = null,
  val label: String? = null,
  val volume: BigDecimal? = null,
  val volumeIsApprox: Boolean = false,
  val delta: BigDecimal? = null,
  val deltaPct: BigDecimal? = null,
  val maxDelta: BigDecimal? = null,
  val minDelta: BigDecimal? = null,
  val trades: BigDecimal? = null,
  val avgSize: BigDecimal? = null,
  val buySellRatio: BigDecimal? = null,
  val buyVolume: BigDecimal? = null,
  val sellVolume: BigDecimal? = null,
  val cvdShown: BigDecimal? = null,
  val oiChange: BigDecimal? = null,
  val pocPrice: BigDecimal? = null,
  val exhaustion: String? = null,
  val absorption: String? = null,
  val stackedImbalance: String? = null,
  val unfinishedAuction: Boolean? = null,
  val notes: String? = null,
  val aiConflict: Boolean = false,
  val aiNeedsReview: Boolean = false,
  val aiConflictFields: List<String> = emptyList(),
  val aiConflictNote: String? = null,
) {
  fun clearAiDraftFlags(): FootprintCandleData = copy(
    aiConflict = false,
    aiNeedsReview = false,
    aiConflictFields = emptyList(),
    aiConflictNote = null,
  )

  fun hasAnyData(): Boolean =
    timeMillis != null ||
      !label.isNullOrBlank() ||
      volume != null ||
      delta != null ||
      deltaPct != null ||
      maxDelta != null ||
      minDelta != null ||
      trades != null ||
      avgSize != null ||
      buySellRatio != null ||
      buyVolume != null ||
      sellVolume != null ||
      cvdShown != null ||
      oiChange != null ||
      pocPrice != null ||
      !exhaustion.isNullOrBlank() ||
      !absorption.isNullOrBlank() ||
      !stackedImbalance.isNullOrBlank() ||
      unfinishedAuction != null ||
      !notes.isNullOrBlank()
}

@Immutable
data class CvdPointData(
  val timeMillis: Long? = null,
  val value: BigDecimal? = null,
  val label: String? = null,
)

@Immutable
data class LiquidityLevelData(
  val side: LiquiditySide? = null,
  val levelType: LiquidityLevelType? = null,
  val priceFrom: BigDecimal? = null,
  val priceTo: BigDecimal? = null,
  val size: BigDecimal? = null,
  val sizeUnit: LiquiditySizeUnit? = null,
  val intensity: LiquidityIntensity? = null,
  val status: LiquidityStatus? = null,
  val timeMillis: Long? = null,
  val role: LiquidityRole? = null,
  val wallSide: String? = null,
  val liqSide: String? = null,
  val origin: String? = null,
  val notes: String? = null,
  val age: String? = null,
  val pulledBeforeTouch: Boolean? = null,
  val symbol: String? = null,
) {
  fun normalizedBounds(): Pair<BigDecimal, BigDecimal>? {
    val from = priceFrom
    val to = priceTo
    return when {
      from != null && to != null -> minOf(from, to) to maxOf(from, to)
      from != null -> from to from
      to != null -> to to to
      else -> null
    }
  }

  fun hasRange(): Boolean {
    val from = priceFrom ?: return false
    val to = priceTo ?: return false
    return from.compareTo(to) != 0
  }

  fun representativePrice(): BigDecimal? {
    val (low, high) = normalizedBounds() ?: return null
    return if (low.compareTo(high) == 0) {
      low
    } else {
      cleanNumber(low.add(high).divide(BigDecimal("2"), 8, RoundingMode.HALF_UP))
    }
  }

  fun resolvedWallSide(): String? {
    val explicit = wallSide?.trim()?.uppercase()?.ifEmpty { null }
    if (explicit == "BID" || explicit == "ASK") return explicit
    return when (side) {
      LiquiditySide.BUY_SIDE -> "BID"
      LiquiditySide.SELL_SIDE -> "ASK"
      null -> null
    }
  }

  fun hasAnyData(): Boolean =
    side != null ||
      levelType != null ||
      priceFrom != null ||
      priceTo != null ||
      size != null ||
      sizeUnit != null ||
      intensity != null ||
      status != null ||
      timeMillis != null ||
      role != null ||
      !wallSide.isNullOrBlank() ||
      !liqSide.isNullOrBlank() ||
      !origin.isNullOrBlank() ||
      !notes.isNullOrBlank() ||
      !age.isNullOrBlank() ||
      pulledBeforeTouch != null ||
      !symbol.isNullOrBlank()
}

@Immutable
data class BookEventData(
  val timeMillis: Long? = null,
  val eventType: BookEventType? = null,
  val side: BookEventSide? = null,
  val price: BigDecimal? = null,
  val size: BigDecimal? = null,
  val sizeUnit: LiquiditySizeUnit? = null,
  val note: String? = null,
) {
  fun hasAnyData(): Boolean =
    timeMillis != null ||
      eventType != null ||
      side != null ||
      price != null ||
      size != null ||
      sizeUnit != null ||
      !note.isNullOrBlank()
}

sealed interface BookEventTimelineEntry {
  @Immutable
  data class Event(
    val item: TradeFlowItem,
    val data: BookEventData,
  ) : BookEventTimelineEntry

  @Immutable
  data class TradeMarker(
    val isEntry: Boolean,
    val timeMillis: Long,
  ) : BookEventTimelineEntry
}

object BookEventTimelineBuilder {
  fun buildEntries(
    events: List<Pair<TradeFlowItem, BookEventData>>,
    entryTimeMillis: Long?,
    exitTimeMillis: Long?,
  ): List<BookEventTimelineEntry> {
    if (events.isEmpty() && entryTimeMillis == null && exitTimeMillis == null) {
      return emptyList()
    }
    data class Keyed(
      val timeKey: Long,
      val priority: Int,
      val order: Int,
      val entry: BookEventTimelineEntry,
    )

    val combined = mutableListOf<Keyed>()
    var seq = 0
    events.forEach { (item, data) ->
      combined += Keyed(
        timeKey = data.timeMillis ?: Long.MAX_VALUE,
        priority = 1,
        order = seq++,
        entry = BookEventTimelineEntry.Event(item = item, data = data),
      )
    }
    if (entryTimeMillis != null) {
      combined += Keyed(
        timeKey = entryTimeMillis,
        priority = 0,
        order = seq++,
        entry = BookEventTimelineEntry.TradeMarker(isEntry = true, timeMillis = entryTimeMillis),
      )
    }
    if (exitTimeMillis != null) {
      combined += Keyed(
        timeKey = exitTimeMillis,
        priority = 2,
        order = seq++,
        entry = BookEventTimelineEntry.TradeMarker(isEntry = false, timeMillis = exitTimeMillis),
      )
    }

    return combined
      .sortedWith(compareBy<Keyed>({ it.timeKey }, { it.priority }, { it.order }))
      .map { it.entry }
  }
}

@Immutable
data class LiquiditySnapshotChartData(
  val symbol: String? = null,
  val venue: String? = null,
  val timeframeOrWindow: String? = null,
  val model: String? = null,
  val lastPrice: String? = null,
  val lastPriceNum: BigDecimal? = null,
) {
  fun resolvedLastPriceNum(): BigDecimal? =
    lastPriceNum ?: OrderFlowNumberParser.parseDecimal(lastPrice)

  fun hasAnyData(): Boolean =
    !symbol.isNullOrBlank() ||
      !venue.isNullOrBlank() ||
      !timeframeOrWindow.isNullOrBlank() ||
      !model.isNullOrBlank() ||
      !lastPrice.isNullOrBlank() ||
      lastPriceNum != null
}

@Immutable
data class LiquiditySnapshotSummaryPair(
  val label: String,
  val value: String,
)

@Immutable
data class LiquiditySnapshotData(
  val chartType: String? = null,
  val chart: LiquiditySnapshotChartData? = null,
  val summary: List<LiquiditySnapshotSummaryPair> = emptyList(),
) {
  fun hasAnyData(): Boolean =
    !chartType.isNullOrBlank() ||
      (chart?.hasAnyData() == true) ||
      summary.isNotEmpty()

  fun toNotesLines(): String {
    if (summary.isNotEmpty()) {
      return summary.joinToString("\n") { "${it.label}: ${it.value}" }
    }
    val fallbackLines = mutableListOf<String>()
    chart?.symbol?.trim()?.ifEmpty { null }?.let { fallbackLines += "Symbol: $it" }
    chart?.venue?.trim()?.ifEmpty { null }?.let { fallbackLines += "Venue: $it" }
    chart?.timeframeOrWindow?.trim()?.ifEmpty { null }?.let { fallbackLines += "Timeframe / window: $it" }
    chart?.model?.trim()?.ifEmpty { null }?.let { fallbackLines += "Model: $it" }
    chart?.lastPrice?.trim()?.ifEmpty { null }?.let { fallbackLines += "Last price: $it" }
    return fallbackLines.joinToString("\n")
  }
}

@Immutable
data class LiquiditySnapshotDraft(
  val id: String = UUID.randomUUID().toString(),
  val snapshot: LiquiditySnapshotData,
)

@Immutable
data class LiquiditySnapshotRatioSplit(
  val firstFraction: Float,
  val secondFraction: Float,
)

enum class LiquiditySnapshotTileAccent {
  NONE,
  BID_GREEN,
  ASK_RED,
}

enum class LiquiditySnapshotValueSign {
  NEUTRAL,
  POSITIVE,
  NEGATIVE,
}

object LiquiditySnapshotHelpers {
  private val RATIO_REGEX = Regex(
    """^\s*(\d+(?:\.\d+)?)\s*%?\s*:\s*(\d+(?:\.\d+)?)\s*%?\s*$""",
  )

  fun parseRatioSplit(value: String, label: String = ""): LiquiditySnapshotRatioSplit? {
    val trimmed = value.trim()
    val match = RATIO_REGEX.matchEntire(trimmed) ?: return null
    val hasSpaceOrPercent = trimmed.contains(' ') || trimmed.contains('%')
    val looksLikeTimeLabel = label.contains("time", ignoreCase = true) ||
      label.contains("updated", ignoreCase = true) ||
      label.contains("clock", ignoreCase = true)
    if (!hasSpaceOrPercent && looksLikeTimeLabel) return null

    val first = match.groupValues[1].toFloatOrNull() ?: return null
    val second = match.groupValues[2].toFloatOrNull() ?: return null
    val total = first + second
    if (first < 0f || second < 0f || total <= 0f) return null
    return LiquiditySnapshotRatioSplit(
      firstFraction = (first / total).coerceIn(0f, 1f),
      secondFraction = (second / total).coerceIn(0f, 1f),
    )
  }

  fun detectValueSign(value: String): LiquiditySnapshotValueSign {
    val trimmed = value.trim()
    return when {
      trimmed.startsWith("+") && trimmed.length > 1 -> LiquiditySnapshotValueSign.POSITIVE
      trimmed.startsWith("-") && trimmed.length > 1 -> LiquiditySnapshotValueSign.NEGATIVE
      else -> LiquiditySnapshotValueSign.NEUTRAL
    }
  }

  fun detectTileAccent(label: String): LiquiditySnapshotTileAccent {
    val hasBid = label.contains("bid", ignoreCase = true)
    val hasAsk = label.contains("ask", ignoreCase = true)
    return when {
      hasBid && !hasAsk -> LiquiditySnapshotTileAccent.BID_GREEN
      hasAsk && !hasBid -> LiquiditySnapshotTileAccent.ASK_RED
      else -> LiquiditySnapshotTileAccent.NONE
    }
  }

  fun isBookmapChartType(raw: String?): Boolean {
    val normalized = raw?.trim()?.uppercase()?.replace('-', '_')?.replace(' ', '_') ?: return false
    return normalized == "ORDERBOOK_HEATMAP" ||
      normalized == "ORDER_BOOK_HEATMAP" ||
      normalized == "BOOKMAP" ||
      normalized == "LARGE_ORDERS" ||
      normalized == "DOM"
  }

  fun formatChartTypeLabel(raw: String?): String? {
    val clean = raw?.trim()?.ifEmpty { null } ?: return null
    return when (clean.uppercase().replace('-', '_').replace(' ', '_')) {
      "LIQUIDATION_HEATMAP", "LIQUIDITY_HEATMAP" -> "Liquidation heatmap"
      "ORDER_BOOK_HEATMAP", "ORDERBOOK_HEATMAP", "BOOKMAP" -> "Order book heatmap"
      "LARGE_ORDERS", "DOM" -> "Large orders"
      else -> {
        val spaced = clean.replace('_', ' ').lowercase()
        spaced.replaceFirstChar { ch ->
          if (ch.isLowerCase()) ch.titlecase() else ch.toString()
        }
      }
    }
  }
}

@Immutable
data class TradeFlowItem(
  val id: String = UUID.randomUUID().toString(),
  val tradeId: String = "",
  val itemType: TradeFlowItemType,
  val sortOrder: Int = 0,
  val dataJson: String = "{}",
  val source: TradeFlowSource = TradeFlowSource.USER,
  val updatedAt: Long = System.currentTimeMillis(),
  val isDeleted: Boolean = false,
) {
  fun asFootprintCandleOrNull(): FootprintCandleData? =
    if (itemType == TradeFlowItemType.FOOTPRINT_CANDLE) FootprintCandleCodec.decode(dataJson) else null

  fun asCvdPointOrNull(): CvdPointData? =
    if (itemType == TradeFlowItemType.CVD_POINT) CvdPointCodec.decode(dataJson) else null

  fun asLiquidityLevelOrNull(): LiquidityLevelData? =
    if (itemType == TradeFlowItemType.LIQUIDITY_LEVEL) LiquidityLevelCodec.decode(dataJson) else null

  fun asLiquiditySnapshotOrNull(): LiquiditySnapshotData? =
    if (itemType == TradeFlowItemType.LIQUIDITY_SNAPSHOT) LiquiditySnapshotCodec.decode(dataJson) else null

  fun asBookEventOrNull(): BookEventData? =
    if (itemType == TradeFlowItemType.BOOK_EVENT) BookEventCodec.decode(dataJson) else null

  companion object {
    fun fromFootprintCandle(
      candle: FootprintCandleData,
      id: String = UUID.randomUUID().toString(),
      tradeId: String = "",
      sortOrder: Int = 0,
      source: TradeFlowSource = TradeFlowSource.USER,
      updatedAt: Long = System.currentTimeMillis(),
      isDeleted: Boolean = false,
    ): TradeFlowItem = TradeFlowItem(
      id = id,
      tradeId = tradeId,
      itemType = TradeFlowItemType.FOOTPRINT_CANDLE,
      sortOrder = sortOrder,
      dataJson = FootprintCandleCodec.encode(candle),
      source = source,
      updatedAt = updatedAt,
      isDeleted = isDeleted,
    )

    fun fromCvdPoint(
      point: CvdPointData,
      id: String = UUID.randomUUID().toString(),
      tradeId: String = "",
      sortOrder: Int = 0,
      source: TradeFlowSource = TradeFlowSource.USER,
      updatedAt: Long = System.currentTimeMillis(),
      isDeleted: Boolean = false,
    ): TradeFlowItem = TradeFlowItem(
      id = id,
      tradeId = tradeId,
      itemType = TradeFlowItemType.CVD_POINT,
      sortOrder = sortOrder,
      dataJson = CvdPointCodec.encode(point),
      source = source,
      updatedAt = updatedAt,
      isDeleted = isDeleted,
    )

    fun fromLiquidityLevel(
      level: LiquidityLevelData,
      id: String = UUID.randomUUID().toString(),
      tradeId: String = "",
      sortOrder: Int = 0,
      source: TradeFlowSource = TradeFlowSource.USER,
      updatedAt: Long = System.currentTimeMillis(),
      isDeleted: Boolean = false,
    ): TradeFlowItem = TradeFlowItem(
      id = id,
      tradeId = tradeId,
      itemType = TradeFlowItemType.LIQUIDITY_LEVEL,
      sortOrder = sortOrder,
      dataJson = LiquidityLevelCodec.encode(level),
      source = source,
      updatedAt = updatedAt,
      isDeleted = isDeleted,
    )

    fun fromLiquiditySnapshot(
      snapshot: LiquiditySnapshotData,
      id: String = UUID.randomUUID().toString(),
      tradeId: String = "",
      sortOrder: Int = 0,
      source: TradeFlowSource = TradeFlowSource.AI_ACCEPTED,
      updatedAt: Long = System.currentTimeMillis(),
      isDeleted: Boolean = false,
    ): TradeFlowItem = TradeFlowItem(
      id = id,
      tradeId = tradeId,
      itemType = TradeFlowItemType.LIQUIDITY_SNAPSHOT,
      sortOrder = sortOrder,
      dataJson = LiquiditySnapshotCodec.encode(snapshot),
      source = source,
      updatedAt = updatedAt,
      isDeleted = isDeleted,
    )

    fun fromBookEvent(
      event: BookEventData,
      id: String = UUID.randomUUID().toString(),
      tradeId: String = "",
      sortOrder: Int = 0,
      source: TradeFlowSource = TradeFlowSource.USER,
      updatedAt: Long = System.currentTimeMillis(),
      isDeleted: Boolean = false,
    ): TradeFlowItem = TradeFlowItem(
      id = id,
      tradeId = tradeId,
      itemType = TradeFlowItemType.BOOK_EVENT,
      sortOrder = sortOrder,
      dataJson = BookEventCodec.encode(event),
      source = source,
      updatedAt = updatedAt,
      isDeleted = isDeleted,
    )

    fun sortFootprintCandles(items: List<TradeFlowItem>): List<Pair<TradeFlowItem, FootprintCandleData>> =
      items
        .asSequence()
        .filter { !it.isDeleted && it.itemType == TradeFlowItemType.FOOTPRINT_CANDLE }
        .map { it to FootprintCandleCodec.decode(it.dataJson) }
        .sortedWith(
          compareBy<Pair<TradeFlowItem, FootprintCandleData>>(
            { it.second.timeMillis ?: Long.MAX_VALUE },
            { it.first.sortOrder },
            { it.first.updatedAt },
            { it.first.id },
          ),
        )
        .toList()

    fun sortCvdPoints(items: List<TradeFlowItem>): List<Pair<TradeFlowItem, CvdPointData>> =
      items
        .asSequence()
        .filter { !it.isDeleted && it.itemType == TradeFlowItemType.CVD_POINT }
        .map { it to CvdPointCodec.decode(it.dataJson) }
        .sortedWith(
          compareBy<Pair<TradeFlowItem, CvdPointData>>(
            { it.second.timeMillis ?: Long.MAX_VALUE },
            { it.first.sortOrder },
            { it.first.updatedAt },
            { it.first.id },
          ),
        )
        .toList()

    fun sortLiquidityLevels(items: List<TradeFlowItem>): List<Pair<TradeFlowItem, LiquidityLevelData>> =
      items
        .asSequence()
        .filter { !it.isDeleted && it.itemType == TradeFlowItemType.LIQUIDITY_LEVEL }
        .map { it to LiquidityLevelCodec.decode(it.dataJson) }
        .sortedWith { a, b ->
          val pa = a.second.representativePrice()
          val pb = b.second.representativePrice()
          when {
            pa != null && pb != null -> {
              val cmp = pb.compareTo(pa) // descending price
              if (cmp != 0) return@sortedWith cmp
            }
            pa != null -> return@sortedWith -1
            pb != null -> return@sortedWith 1
          }
          val sortCmp = a.first.sortOrder.compareTo(b.first.sortOrder)
          if (sortCmp != 0) return@sortedWith sortCmp
          val updatedCmp = a.first.updatedAt.compareTo(b.first.updatedAt)
          if (updatedCmp != 0) return@sortedWith updatedCmp
          a.first.id.compareTo(b.first.id)
        }
        .toList()

    fun sortLiquiditySnapshots(items: List<TradeFlowItem>): List<Pair<TradeFlowItem, LiquiditySnapshotData>> =
      items
        .asSequence()
        .filter { !it.isDeleted && it.itemType == TradeFlowItemType.LIQUIDITY_SNAPSHOT }
        .map { it to LiquiditySnapshotCodec.decode(it.dataJson) }
        .sortedWith(
          compareBy<Pair<TradeFlowItem, LiquiditySnapshotData>>(
            { it.first.sortOrder },
            { it.first.updatedAt },
            { it.first.id },
          ),
        )
        .toList()

    fun sortBookEvents(items: List<TradeFlowItem>): List<Pair<TradeFlowItem, BookEventData>> =
      items
        .asSequence()
        .filter { !it.isDeleted && it.itemType == TradeFlowItemType.BOOK_EVENT }
        .map { it to BookEventCodec.decode(it.dataJson) }
        .sortedWith(
          compareBy<Pair<TradeFlowItem, BookEventData>>(
            { it.second.timeMillis ?: Long.MAX_VALUE },
            { it.first.sortOrder },
            { it.first.updatedAt },
            { it.first.id },
          ),
        )
        .toList()
  }
}

object LiquiditySnapshotCodec {
  private val rootOptions = JsonReader.Options.of(
    "chart_type",
    "chart",
    "summary",
  )

  private val chartOptions = JsonReader.Options.of(
    "symbol",
    "venue",
    "timeframe_or_window",
    "model",
    "last_price",
    "last_price_num",
  )

  private val summaryPairOptions = JsonReader.Options.of(
    "label",
    "value",
  )

  fun encode(snapshot: LiquiditySnapshotData): String {
    val buffer = Buffer()
    JsonWriter.of(buffer).use { writer ->
      writer.beginObject()
      snapshot.chartType?.trim()?.takeIf { it.isNotEmpty() }?.let {
        writer.name("chart_type").value(it)
      }
      val chart = snapshot.chart
      if (chart != null && chart.hasAnyData()) {
        writer.name("chart")
        writer.beginObject()
        chart.symbol?.trim()?.takeIf { it.isNotEmpty() }?.let { writer.name("symbol").value(it) }
        chart.venue?.trim()?.takeIf { it.isNotEmpty() }?.let { writer.name("venue").value(it) }
        chart.timeframeOrWindow?.trim()?.takeIf { it.isNotEmpty() }?.let {
          writer.name("timeframe_or_window").value(it)
        }
        chart.model?.trim()?.takeIf { it.isNotEmpty() }?.let { writer.name("model").value(it) }
        chart.lastPrice?.trim()?.takeIf { it.isNotEmpty() }?.let { writer.name("last_price").value(it) }
        chart.lastPriceNum?.let { writer.name("last_price_num").jsonValue(cleanPlainString(it)) }
        writer.endObject()
      }
      if (snapshot.summary.isNotEmpty()) {
        writer.name("summary")
        writer.beginArray()
        snapshot.summary.forEach { pair ->
          val cleanLabel = pair.label.trim()
          val cleanValue = pair.value.trim()
          if (cleanLabel.isNotEmpty() && cleanValue.isNotEmpty()) {
            writer.beginObject()
            writer.name("label").value(cleanLabel)
            writer.name("value").value(cleanValue)
            writer.endObject()
          }
        }
        writer.endArray()
      }
      writer.endObject()
    }
    return buffer.readUtf8()
  }

  fun decode(rawJson: String?): LiquiditySnapshotData {
    val clean = rawJson?.trim()?.ifEmpty { null } ?: return LiquiditySnapshotData()
    return runCatching {
      var chartType: String? = null
      var chart: LiquiditySnapshotChartData? = null
      val summary = mutableListOf<LiquiditySnapshotSummaryPair>()

      JsonReader.of(Buffer().writeUtf8(clean)).use { reader ->
        if (reader.peek() != JsonReader.Token.BEGIN_OBJECT) {
          return LiquiditySnapshotData()
        }
        reader.beginObject()
        while (reader.hasNext()) {
          when (reader.selectName(rootOptions)) {
            0 -> chartType = reader.readNullableNonBlankString()
            1 -> {
              if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                var symbol: String? = null
                var venue: String? = null
                var timeframeOrWindow: String? = null
                var model: String? = null
                var lastPrice: String? = null
                var lastPriceNum: BigDecimal? = null
                reader.beginObject()
                while (reader.hasNext()) {
                  when (reader.selectName(chartOptions)) {
                    0 -> symbol = reader.readNullableNonBlankString()
                    1 -> venue = reader.readNullableNonBlankString()
                    2 -> timeframeOrWindow = reader.readNullableNonBlankString()
                    3 -> model = reader.readNullableNonBlankString()
                    4 -> lastPrice = reader.readNullableNonBlankString()
                    5 -> lastPriceNum = reader.readNullableBigDecimal()
                    else -> {
                      reader.skipName()
                      reader.skipValue()
                    }
                  }
                }
                reader.endObject()
                val parsedChart = LiquiditySnapshotChartData(
                  symbol = symbol,
                  venue = venue,
                  timeframeOrWindow = timeframeOrWindow,
                  model = model,
                  lastPrice = lastPrice,
                  lastPriceNum = lastPriceNum,
                )
                if (parsedChart.hasAnyData()) {
                  chart = parsedChart
                }
              } else {
                reader.skipValue()
              }
            }
            2 -> {
              if (reader.peek() == JsonReader.Token.BEGIN_ARRAY) {
                reader.beginArray()
                while (reader.hasNext()) {
                  if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                    var label: String? = null
                    var value: String? = null
                    reader.beginObject()
                    while (reader.hasNext()) {
                      when (reader.selectName(summaryPairOptions)) {
                        0 -> label = reader.readNullableNonBlankString()
                        1 -> value = reader.readNullableNonBlankString()
                        else -> {
                          reader.skipName()
                          reader.skipValue()
                        }
                      }
                    }
                    reader.endObject()
                    if (!label.isNullOrEmpty() && !value.isNullOrEmpty()) {
                      summary += LiquiditySnapshotSummaryPair(label = label, value = value)
                    }
                  } else {
                    reader.skipValue()
                  }
                }
                reader.endArray()
              } else {
                reader.skipValue()
              }
            }
            else -> {
              reader.skipName()
              reader.skipValue()
            }
          }
        }
        reader.endObject()
      }

      LiquiditySnapshotData(
        chartType = chartType,
        chart = chart,
        summary = summary,
      )
    }.getOrDefault(LiquiditySnapshotData())
  }
}

object FootprintCandleCodec {
  private val options = JsonReader.Options.of(
    "time_millis",
    "label",
    "volume",
    "volume_approx",
    "delta",
    "delta_pct",
    "max_delta",
    "min_delta",
    "trades",
    "avg_size",
    "buy_sell_ratio",
    "buy_volume",
    "sell_volume",
    "cvd_shown",
    "oi_change",
    "poc_price",
    "exhaustion",
    "absorption",
    "stacked_imbalance",
    "unfinished_auction",
    "notes",
    "ai_conflict",
    "ai_needs_review",
    "ai_conflict_fields",
    "ai_conflict_note",
  )

  fun encode(candle: FootprintCandleData): String {
    val buffer = Buffer()
    JsonWriter.of(buffer).use { writer ->
      writer.beginObject()
      candle.timeMillis?.let { writer.name("time_millis").value(it) }
      candle.label?.trim()?.takeIf { it.isNotEmpty() }?.let { writer.name("label").value(it) }
      candle.volume?.let { writer.name("volume").jsonValue(cleanPlainString(it)) }
      if (candle.volumeIsApprox && candle.volume != null) {
        writer.name("volume_approx").value(true)
      }
      candle.delta?.let { writer.name("delta").jsonValue(cleanPlainString(it)) }
      candle.deltaPct?.let { writer.name("delta_pct").jsonValue(cleanPlainString(it)) }
      candle.maxDelta?.let { writer.name("max_delta").jsonValue(cleanPlainString(it)) }
      candle.minDelta?.let { writer.name("min_delta").jsonValue(cleanPlainString(it)) }
      candle.trades?.let { writer.name("trades").jsonValue(cleanPlainString(it)) }
      candle.avgSize?.let { writer.name("avg_size").jsonValue(cleanPlainString(it)) }
      candle.buySellRatio?.let { writer.name("buy_sell_ratio").jsonValue(cleanPlainString(it)) }
      candle.buyVolume?.let { writer.name("buy_volume").jsonValue(cleanPlainString(it)) }
      candle.sellVolume?.let { writer.name("sell_volume").jsonValue(cleanPlainString(it)) }
      candle.cvdShown?.let { writer.name("cvd_shown").jsonValue(cleanPlainString(it)) }
      candle.oiChange?.let { writer.name("oi_change").jsonValue(cleanPlainString(it)) }
      candle.pocPrice?.let { writer.name("poc_price").jsonValue(cleanPlainString(it)) }
      candle.exhaustion?.trim()?.takeIf { it.isNotEmpty() }?.let { writer.name("exhaustion").value(it) }
      candle.absorption?.trim()?.takeIf { it.isNotEmpty() }?.let { writer.name("absorption").value(it) }
      candle.stackedImbalance?.trim()?.takeIf { it.isNotEmpty() }?.let { writer.name("stacked_imbalance").value(it) }
      candle.unfinishedAuction?.let { writer.name("unfinished_auction").value(it) }
      candle.notes?.trim()?.takeIf { it.isNotEmpty() }?.let { writer.name("notes").value(it) }
      if (candle.aiConflict) writer.name("ai_conflict").value(true)
      if (candle.aiNeedsReview) writer.name("ai_needs_review").value(true)
      if (candle.aiConflictFields.isNotEmpty()) {
        writer.name("ai_conflict_fields")
        writer.beginArray()
        candle.aiConflictFields.forEach { writer.value(it) }
        writer.endArray()
      }
      candle.aiConflictNote?.trim()?.takeIf { it.isNotEmpty() }?.let {
        writer.name("ai_conflict_note").value(it)
      }
      writer.endObject()
    }
    return buffer.readUtf8()
  }

  fun decode(raw: String?): FootprintCandleData {
    if (raw.isNullOrBlank()) return FootprintCandleData()
    return runCatching {
      var timeMillis: Long? = null
      var label: String? = null
      var volume: BigDecimal? = null
      var volumeIsApprox = false
      var delta: BigDecimal? = null
      var deltaPct: BigDecimal? = null
      var maxDelta: BigDecimal? = null
      var minDelta: BigDecimal? = null
      var trades: BigDecimal? = null
      var avgSize: BigDecimal? = null
      var buySellRatio: BigDecimal? = null
      var buyVolume: BigDecimal? = null
      var sellVolume: BigDecimal? = null
      var cvdShown: BigDecimal? = null
      var oiChange: BigDecimal? = null
      var pocPrice: BigDecimal? = null
      var exhaustion: String? = null
      var absorption: String? = null
      var stackedImbalance: String? = null
      var unfinishedAuction: Boolean? = null
      var notes: String? = null
      var aiConflict = false
      var aiNeedsReview = false
      val aiConflictFields = mutableListOf<String>()
      var aiConflictNote: String? = null

      JsonReader.of(Buffer().writeUtf8(raw)).use { reader ->
        if (reader.peek() != JsonReader.Token.BEGIN_OBJECT) return FootprintCandleData()
        reader.beginObject()
        while (reader.hasNext()) {
          when (reader.selectName(options)) {
            0 -> timeMillis = reader.readNullableLong()
            1 -> label = reader.readNullableNonBlankString()
            2 -> volume = reader.readNullableBigDecimal()
            3 -> volumeIsApprox = reader.readNullableBoolean() ?: false
            4 -> delta = reader.readNullableBigDecimal()
            5 -> deltaPct = reader.readNullableBigDecimal()
            6 -> maxDelta = reader.readNullableBigDecimal()
            7 -> minDelta = reader.readNullableBigDecimal()
            8 -> trades = reader.readNullableBigDecimal()
            9 -> avgSize = reader.readNullableBigDecimal()
            10 -> buySellRatio = reader.readNullableBigDecimal()
            11 -> buyVolume = reader.readNullableBigDecimal()
            12 -> sellVolume = reader.readNullableBigDecimal()
            13 -> cvdShown = reader.readNullableBigDecimal()
            14 -> oiChange = reader.readNullableBigDecimal()
            15 -> pocPrice = reader.readNullableBigDecimal()
            16 -> exhaustion = reader.readNullableNonBlankString()
            17 -> absorption = reader.readNullableNonBlankString()
            18 -> stackedImbalance = reader.readNullableNonBlankString()
            19 -> unfinishedAuction = reader.readNullableBoolean()
            20 -> notes = reader.readNullableNonBlankString()
            21 -> aiConflict = reader.readNullableBoolean() ?: false
            22 -> aiNeedsReview = reader.readNullableBoolean() ?: false
            23 -> {
              if (reader.peek() == JsonReader.Token.BEGIN_ARRAY) {
                reader.beginArray()
                while (reader.hasNext()) {
                  reader.readNullableNonBlankString()?.let(aiConflictFields::add)
                }
                reader.endArray()
              } else {
                reader.skipValue()
              }
            }
            24 -> aiConflictNote = reader.readNullableNonBlankString()
            else -> {
              reader.skipName()
              reader.skipValue()
            }
          }
        }
        reader.endObject()
      }

      FootprintCandleData(
        timeMillis = timeMillis,
        label = label,
        volume = volume,
        volumeIsApprox = volumeIsApprox,
        delta = delta,
        deltaPct = deltaPct,
        maxDelta = maxDelta,
        minDelta = minDelta,
        trades = trades,
        avgSize = avgSize,
        buySellRatio = buySellRatio,
        buyVolume = buyVolume,
        sellVolume = sellVolume,
        cvdShown = cvdShown,
        oiChange = oiChange,
        pocPrice = pocPrice,
        exhaustion = exhaustion,
        absorption = absorption,
        stackedImbalance = stackedImbalance,
        unfinishedAuction = unfinishedAuction,
        notes = notes,
        aiConflict = aiConflict,
        aiNeedsReview = aiNeedsReview,
        aiConflictFields = aiConflictFields.distinct(),
        aiConflictNote = aiConflictNote,
      )
    }.getOrDefault(FootprintCandleData())
  }
}

object CvdPointCodec {
  private val options = JsonReader.Options.of("time_millis", "value", "label")

  fun encode(point: CvdPointData): String {
    val buffer = Buffer()
    JsonWriter.of(buffer).use { writer ->
      writer.beginObject()
      point.timeMillis?.let { writer.name("time_millis").value(it) }
      point.value?.let { writer.name("value").jsonValue(cleanPlainString(it)) }
      point.label?.trim()?.takeIf { it.isNotEmpty() }?.let { writer.name("label").value(it) }
      writer.endObject()
    }
    return buffer.readUtf8()
  }

  fun decode(raw: String?): CvdPointData {
    if (raw.isNullOrBlank()) return CvdPointData()
    return runCatching {
      var timeMillis: Long? = null
      var value: BigDecimal? = null
      var label: String? = null
      JsonReader.of(Buffer().writeUtf8(raw)).use { reader ->
        if (reader.peek() != JsonReader.Token.BEGIN_OBJECT) return CvdPointData()
        reader.beginObject()
        while (reader.hasNext()) {
          when (reader.selectName(options)) {
            0 -> timeMillis = reader.readNullableLong()
            1 -> value = reader.readNullableBigDecimal()
            2 -> label = reader.readNullableNonBlankString()
            else -> {
              reader.skipName()
              reader.skipValue()
            }
          }
        }
        reader.endObject()
      }
      CvdPointData(timeMillis = timeMillis, value = value, label = label)
    }.getOrDefault(CvdPointData())
  }
}

object LiquidityLevelCodec {
  private val options = JsonReader.Options.of(
    "side",
    "level_type",
    "price_from",
    "price_to",
    "size",
    "size_unit",
    "intensity",
    "status",
    "time_millis",
    "role",
    "wall_side",
    "liq_side",
    "origin",
    "notes",
    "age",
    "pulled_before_touch",
    "symbol",
  )

  fun encode(level: LiquidityLevelData): String {
    val buffer = Buffer()
    JsonWriter.of(buffer).use { writer ->
      writer.beginObject()
      level.side?.let { writer.name("side").value(it.name) }
      level.levelType?.let { writer.name("level_type").value(it.name) }
      level.priceFrom?.let { writer.name("price_from").jsonValue(cleanPlainString(it)) }
      level.priceTo?.let { writer.name("price_to").jsonValue(cleanPlainString(it)) }
      level.size?.let { writer.name("size").jsonValue(cleanPlainString(it)) }
      level.sizeUnit?.let { writer.name("size_unit").value(it.name) }
      level.intensity?.let { writer.name("intensity").value(it.name) }
      level.status?.let { writer.name("status").value(it.name) }
      level.timeMillis?.let { writer.name("time_millis").value(it) }
      level.role?.let { writer.name("role").value(it.name) }
      level.wallSide?.trim()?.takeIf { it.isNotEmpty() }?.let { writer.name("wall_side").value(it) }
      level.liqSide?.trim()?.takeIf { it.isNotEmpty() }?.let { writer.name("liq_side").value(it) }
      level.origin?.trim()?.takeIf { it.isNotEmpty() }?.let { writer.name("origin").value(it) }
      level.notes?.trim()?.takeIf { it.isNotEmpty() }?.let { writer.name("notes").value(it) }
      level.age?.trim()?.takeIf { it.isNotEmpty() }?.let { writer.name("age").value(it) }
      level.pulledBeforeTouch?.let { writer.name("pulled_before_touch").value(it) }
      level.symbol?.trim()?.takeIf { it.isNotEmpty() }?.let { writer.name("symbol").value(it) }
      writer.endObject()
    }
    return buffer.readUtf8()
  }

  fun decode(raw: String?): LiquidityLevelData {
    if (raw.isNullOrBlank()) return LiquidityLevelData()
    return runCatching {
      var side: LiquiditySide? = null
      var levelType: LiquidityLevelType? = null
      var priceFrom: BigDecimal? = null
      var priceTo: BigDecimal? = null
      var size: BigDecimal? = null
      var sizeUnit: LiquiditySizeUnit? = null
      var intensity: LiquidityIntensity? = null
      var status: LiquidityStatus? = null
      var timeMillis: Long? = null
      var role: LiquidityRole? = null
      var wallSide: String? = null
      var liqSide: String? = null
      var origin: String? = null
      var notes: String? = null
      var age: String? = null
      var pulledBeforeTouch: Boolean? = null
      var symbol: String? = null

      JsonReader.of(Buffer().writeUtf8(raw)).use { reader ->
        if (reader.peek() != JsonReader.Token.BEGIN_OBJECT) return LiquidityLevelData()
        reader.beginObject()
        while (reader.hasNext()) {
          when (reader.selectName(options)) {
            0 -> side = LiquiditySide.fromWireOrNull(reader.readNullableNonBlankString())
            1 -> levelType = LiquidityLevelType.fromWire(reader.readNullableNonBlankString())
            2 -> priceFrom = reader.readNullableBigDecimal()
            3 -> priceTo = reader.readNullableBigDecimal()
            4 -> size = reader.readNullableBigDecimal()
            5 -> sizeUnit = LiquiditySizeUnit.fromWire(reader.readNullableNonBlankString())
            6 -> intensity = LiquidityIntensity.fromWire(reader.readNullableNonBlankString())
            7 -> status = LiquidityStatus.fromWire(reader.readNullableNonBlankString())
            8 -> timeMillis = reader.readNullableLong()
            9 -> role = LiquidityRole.fromWire(reader.readNullableNonBlankString())
            10 -> wallSide = reader.readNullableNonBlankString()
            11 -> liqSide = reader.readNullableNonBlankString()
            12 -> origin = reader.readNullableNonBlankString()
            13 -> notes = reader.readNullableNonBlankString()
            14 -> age = reader.readNullableNonBlankString()
            15 -> pulledBeforeTouch = reader.readNullableBoolean()
            16 -> symbol = reader.readNullableNonBlankString()
            else -> {
              reader.skipName()
              reader.skipValue()
            }
          }
        }
        reader.endObject()
      }

      LiquidityLevelData(
        side = side,
        levelType = levelType,
        priceFrom = priceFrom,
        priceTo = priceTo,
        size = size,
        sizeUnit = sizeUnit,
        intensity = intensity,
        status = status,
        timeMillis = timeMillis,
        role = role,
        wallSide = wallSide,
        liqSide = liqSide,
        origin = origin,
        notes = notes,
        age = age,
        pulledBeforeTouch = pulledBeforeTouch,
        symbol = symbol,
      )
    }.getOrDefault(LiquidityLevelData())
  }
}

object BookEventCodec {
  private val options = JsonReader.Options.of(
    "time_millis",
    "event_type",
    "side",
    "price",
    "size",
    "size_unit",
    "note",
  )

  fun encode(event: BookEventData): String {
    val buffer = Buffer()
    JsonWriter.of(buffer).use { writer ->
      writer.beginObject()
      event.timeMillis?.let { writer.name("time_millis").value(it) }
      event.eventType?.let { writer.name("event_type").value(it.name) }
      event.side?.let { writer.name("side").value(it.name) }
      event.price?.let { writer.name("price").jsonValue(cleanPlainString(it)) }
      event.size?.let { writer.name("size").jsonValue(cleanPlainString(it)) }
      event.sizeUnit?.let { writer.name("size_unit").value(it.name) }
      event.note?.trim()?.takeIf { it.isNotEmpty() }?.let { writer.name("note").value(it) }
      writer.endObject()
    }
    return buffer.readUtf8()
  }

  fun decode(raw: String?): BookEventData {
    if (raw.isNullOrBlank()) return BookEventData()
    return runCatching {
      var timeMillis: Long? = null
      var eventType: BookEventType? = null
      var side: BookEventSide? = null
      var price: BigDecimal? = null
      var size: BigDecimal? = null
      var sizeUnit: LiquiditySizeUnit? = null
      var note: String? = null

      JsonReader.of(Buffer().writeUtf8(raw)).use { reader ->
        if (reader.peek() != JsonReader.Token.BEGIN_OBJECT) return BookEventData()
        reader.beginObject()
        while (reader.hasNext()) {
          when (reader.selectName(options)) {
            0 -> timeMillis = reader.readNullableLong()
            1 -> eventType = BookEventType.fromWire(reader.readNullableNonBlankString())
            2 -> side = BookEventSide.fromWire(reader.readNullableNonBlankString())
            3 -> price = reader.readNullableBigDecimal()
            4 -> size = reader.readNullableBigDecimal()
            5 -> sizeUnit = LiquiditySizeUnit.fromWire(reader.readNullableNonBlankString())
            6 -> note = reader.readNullableNonBlankString()
            else -> {
              reader.skipName()
              reader.skipValue()
            }
          }
        }
        reader.endObject()
      }

      BookEventData(
        timeMillis = timeMillis,
        eventType = eventType,
        side = side,
        price = price,
        size = size,
        sizeUnit = sizeUnit,
        note = note,
      )
    }.getOrDefault(BookEventData())
  }
}

object InstrumentNormalizer {
  private val SEPARATORS_REGEX = Regex("[\\s\\-/_]+")

  fun normalize(raw: String?): String {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return ""
    var value = trimmed.uppercase().replace(SEPARATORS_REGEX, "")
    value = value
      .replace("USDT", "")
      .replace("USDC", "")
      .replace("PERP", "")
      .replace("USD", "")
    return value
  }

  fun isMismatch(tradeInstrument: String?, itemSymbol: String?): Boolean {
    val normTrade = normalize(tradeInstrument)
    val normItem = normalize(itemSymbol)
    if (normTrade.isEmpty() || normItem.isEmpty()) return false
    return normTrade != normItem
  }
}

@Immutable
data class LiquidityLadderRangeResult(
  val referencePrice: BigDecimal?,
  val visibleLevels: List<Pair<TradeFlowItem, LiquidityLevelData>>,
  val hiddenOutsideRangeCount: Int,
  val outsideRangeTotalCount: Int,
  val domainMin: Double,
  val domainMax: Double,
  val hasPlottableRange: Boolean,
)

object LiquidityLadderRangeCalculator {
  private val LOWER_FACTOR = BigDecimal("0.90")
  private val UPPER_FACTOR = BigDecimal("1.10")
  private val TWO = BigDecimal("2")

  fun resolveReferencePrice(
    entryPrice: BigDecimal?,
    snapshotLastPrice: BigDecimal?,
    levels: List<Pair<TradeFlowItem, LiquidityLevelData>>,
  ): BigDecimal? {
    if (entryPrice != null) return entryPrice
    if (snapshotLastPrice != null) return snapshotLastPrice
    val prices = levels.mapNotNull { it.second.representativePrice() }.sorted()
    if (prices.isEmpty()) return null
    val mid = prices.size / 2
    return if (prices.size % 2 == 1) {
      prices[mid]
    } else {
      cleanNumber(prices[mid - 1].add(prices[mid]).divide(TWO, 8, RoundingMode.HALF_UP))
    }
  }

  fun compute(
    levels: List<Pair<TradeFlowItem, LiquidityLevelData>>,
    entryPrice: BigDecimal?,
    stopLoss: BigDecimal?,
    takeProfit: BigDecimal?,
    snapshotLastPrice: BigDecimal?,
    showAllRange: Boolean = false,
  ): LiquidityLadderRangeResult {
    val pricedLevels = levels.filter { it.second.normalizedBounds() != null }
    val referencePrice = resolveReferencePrice(
      entryPrice = entryPrice,
      snapshotLastPrice = snapshotLastPrice,
      levels = pricedLevels,
    )

    val canFilterByRange = referencePrice != null && referencePrice.compareTo(BigDecimal.ZERO) > 0
    val lowerBound = if (canFilterByRange) referencePrice!!.multiply(LOWER_FACTOR) else null
    val upperBound = if (canFilterByRange) referencePrice!!.multiply(UPPER_FACTOR) else null

    val inRangeLevels = mutableListOf<Pair<TradeFlowItem, LiquidityLevelData>>()
    var outsideCount = 0
    for (entry in pricedLevels) {
      val (low, high) = entry.second.normalizedBounds() ?: continue
      val isWithin = if (lowerBound != null && upperBound != null) {
        high.compareTo(lowerBound) >= 0 && low.compareTo(upperBound) <= 0
      } else {
        true
      }
      if (isWithin) {
        inRangeLevels += entry
      } else {
        outsideCount += 1
      }
    }

    val visibleLevels = if (showAllRange) pricedLevels else inRangeLevels
    val hiddenOutsideRangeCount = if (showAllRange) 0 else outsideCount

    val shownPrices = buildList {
      visibleLevels.forEach { (_, level) ->
        level.normalizedBounds()?.let { (lo, hi) ->
          add(maxOf(0.0, lo.toDouble()))
          add(maxOf(0.0, hi.toDouble()))
        }
      }
      entryPrice?.let { add(maxOf(0.0, it.toDouble())) }
      stopLoss?.let { add(maxOf(0.0, it.toDouble())) }
      takeProfit?.let { add(maxOf(0.0, it.toDouble())) }
    }

    if (shownPrices.isEmpty()) {
      return LiquidityLadderRangeResult(
        referencePrice = referencePrice,
        visibleLevels = visibleLevels,
        hiddenOutsideRangeCount = hiddenOutsideRangeCount,
        outsideRangeTotalCount = outsideCount,
        domainMin = 0.0,
        domainMax = 0.0,
        hasPlottableRange = false,
      )
    }

    val rawMin = maxOf(0.0, shownPrices.min())
    val rawMax = maxOf(rawMin, shownPrices.max())
    val rawSpan = rawMax - rawMin
    val halfPad = when {
      rawSpan > 0.0 -> rawSpan * 0.025
      rawMax > 0.0 -> rawMax * 0.025
      else -> 0.5
    }
    val domainMin = maxOf(0.0, rawMin - halfPad)
    val domainMax = rawMax + halfPad

    return LiquidityLadderRangeResult(
      referencePrice = referencePrice,
      visibleLevels = visibleLevels,
      hiddenOutsideRangeCount = hiddenOutsideRangeCount,
      outsideRangeTotalCount = outsideCount,
      domainMin = domainMin,
      domainMax = domainMax,
      hasPlottableRange = domainMax > domainMin,
    )
  }
}

@Immutable
data class NearestLiquidityLevel(
  val itemId: String,
  val level: LiquidityLevelData,
  val distance: BigDecimal,
  val distanceR: BigDecimal?,
)

@Immutable
data class LiquiditySummary(
  val hasEntryPrice: Boolean = false,
  val hasStopLossRisk: Boolean = false,
  val nearestAbove: NearestLiquidityLevel? = null,
  val nearestBelow: NearestLiquidityLevel? = null,
  val excludedMismatchedCount: Int = 0,
)

object LiquiditySummaryCalculator {
  private val TWO = BigDecimal("2")

  fun compute(
    entryPrice: BigDecimal?,
    stopLoss: BigDecimal?,
    levels: List<Pair<TradeFlowItem, LiquidityLevelData>>,
    tradeInstrument: String? = null,
    includedMismatchedLevelIds: Set<String> = emptySet(),
  ): LiquiditySummary {
    if (entryPrice == null) {
      return LiquiditySummary(
        hasEntryPrice = false,
        hasStopLossRisk = false,
        nearestAbove = null,
        nearestBelow = null,
        excludedMismatchedCount = 0,
      )
    }

    val priceRisk = if (stopLoss != null) {
      entryPrice.subtract(stopLoss).abs().takeIf { it.compareTo(BigDecimal.ZERO) > 0 }
    } else {
      null
    }

    var bestAbove: NearestLiquidityLevel? = null
    var bestBelow: NearestLiquidityLevel? = null
    var excludedMismatchedCount = 0

    for ((item, level) in levels) {
      if (item.isDeleted || item.source == TradeFlowSource.AI_DRAFT) continue
      if (InstrumentNormalizer.isMismatch(tradeInstrument, level.symbol) &&
        item.id !in includedMismatchedLevelIds
      ) {
        excludedMismatchedCount += 1
        continue
      }
      val (low, high) = level.normalizedBounds() ?: continue
      val (isAbove, distance) = when {
        low.compareTo(entryPrice) > 0 -> true to cleanNumber(low.subtract(entryPrice))
        high.compareTo(entryPrice) < 0 -> false to cleanNumber(entryPrice.subtract(high))
        else -> {
          val midpoint = low.add(high).divide(TWO, 8, RoundingMode.HALF_UP)
          val aboveFlag = midpoint.compareTo(entryPrice) > 0 ||
            (midpoint.compareTo(entryPrice) == 0 && level.side == LiquiditySide.BUY_SIDE)
          aboveFlag to BigDecimal.ZERO
        }
      }

      val distR = priceRisk?.let { risk ->
        cleanNumber(distance.divide(risk, 4, RoundingMode.HALF_UP))
      }
      val candidate = NearestLiquidityLevel(
        itemId = item.id,
        level = level,
        distance = distance,
        distanceR = distR,
      )
      if (isAbove) {
        val prev = bestAbove
        if (prev == null || candidate.distance < prev.distance) {
          bestAbove = candidate
        }
      } else {
        val prev = bestBelow
        if (prev == null || candidate.distance < prev.distance) {
          bestBelow = candidate
        }
      }
    }

    return LiquiditySummary(
      hasEntryPrice = true,
      hasStopLossRisk = priceRisk != null,
      nearestAbove = bestAbove,
      nearestBelow = bestBelow,
      excludedMismatchedCount = excludedMismatchedCount,
    )
  }
}

object CvdSeriesCalculator {
  private val TWO = BigDecimal("2")

  @Immutable
  data class BuySellSplit(
    val buyVolume: BigDecimal,
    val sellVolume: BigDecimal,
    val isApprox: Boolean,
  )

  @Immutable
  data class CandleSeriesSummary(
    val count: Int,
    val totalVolume: BigDecimal?,
    val totalVolumeApprox: Boolean,
    val totalDelta: BigDecimal?,
  )

  @Immutable
  data class CvdChartPoint(
    val id: String,
    val timeMillis: Long?,
    val label: String?,
    val value: BigDecimal,
    val isChartShown: Boolean,
    val isManualPoint: Boolean,
  )

  fun computeBuySellSplit(candle: FootprintCandleData): BuySellSplit? {
    val vol = candle.volume
    val del = candle.delta
    val buy = candle.buyVolume ?: if (vol != null && del != null) {
      cleanNumber(vol.add(del).divide(TWO, 4, RoundingMode.HALF_UP))
    } else {
      null
    }
    val sell = candle.sellVolume ?: if (vol != null && del != null) {
      cleanNumber(vol.subtract(del).divide(TWO, 4, RoundingMode.HALF_UP))
    } else {
      null
    }
    if (buy == null || sell == null) return null
    val anyDerived = candle.buyVolume == null || candle.sellVolume == null
    return BuySellSplit(
      buyVolume = buy,
      sellVolume = sell,
      isApprox = anyDerived && candle.volumeIsApprox,
    )
  }

  fun summarizeCandles(candles: List<FootprintCandleData>): CandleSeriesSummary {
    val volumes = candles.mapNotNull { it.volume }
    val deltas = candles.mapNotNull { it.delta }
    val totalVol = if (volumes.isNotEmpty()) cleanNumber(volumes.fold(BigDecimal.ZERO, BigDecimal::add)) else null
    val totalDelta = if (deltas.isNotEmpty()) cleanNumber(deltas.fold(BigDecimal.ZERO, BigDecimal::add)) else null
    return CandleSeriesSummary(
      count = candles.size,
      totalVolume = totalVol,
      totalVolumeApprox = totalVol != null && candles.any { it.volume != null && it.volumeIsApprox },
      totalDelta = totalDelta,
    )
  }

  fun summarizeConfirmedCandles(candles: List<Pair<TradeFlowItem, FootprintCandleData>>): CandleSeriesSummary =
    summarizeCandles(
      candles
        .filter { !it.first.isDeleted && it.first.source != TradeFlowSource.AI_DRAFT }
        .map { it.second },
    )

  fun buildSeries(
    candles: List<Pair<TradeFlowItem, FootprintCandleData>>,
    manualPoints: List<Pair<TradeFlowItem, CvdPointData>>,
  ): List<CvdChartPoint> {
    var running = BigDecimal.ZERO
    val candlePoints = mutableListOf<CvdChartPoint>()
    for ((item, candle) in candles) {
      if (item.source == TradeFlowSource.AI_DRAFT) continue
      val shown = candle.cvdShown
      val delta = candle.delta
      if (shown != null) {
        running = cleanNumber(shown)
        candlePoints += CvdChartPoint(
          id = item.id,
          timeMillis = candle.timeMillis,
          label = candle.label,
          value = running,
          isChartShown = true,
          isManualPoint = false,
        )
      } else if (delta != null) {
        running = cleanNumber(running.add(delta))
        candlePoints += CvdChartPoint(
          id = item.id,
          timeMillis = candle.timeMillis,
          label = candle.label,
          value = running,
          isChartShown = false,
          isManualPoint = false,
        )
      }
    }
    if (candlePoints.isNotEmpty()) {
      return candlePoints
    }

    return manualPoints.mapNotNull { (item, point) ->
      if (item.source == TradeFlowSource.AI_DRAFT) return@mapNotNull null
      val v = point.value ?: return@mapNotNull null
      CvdChartPoint(
        id = item.id,
        timeMillis = point.timeMillis,
        label = point.label,
        value = cleanNumber(v),
        isChartShown = false,
        isManualPoint = true,
      )
    }
  }

  fun findNearestValue(series: List<CvdChartPoint>, targetTimeMillis: Long?): BigDecimal? {
    if (targetTimeMillis == null) return null
    val timestamped = series.filter { it.timeMillis != null }
    if (timestamped.isEmpty()) return null
    return timestamped.minByOrNull { point ->
      kotlin.math.abs(point.timeMillis!! - targetTimeMillis)
    }?.value
  }

  fun suggestDirection(
    cvdAtEntry: BigDecimal?,
    cvdAtExit: BigDecimal?,
    series: List<CvdChartPoint>,
  ): CvdDirection? {
    val diff = when {
      cvdAtEntry != null && cvdAtExit != null -> cvdAtExit.subtract(cvdAtEntry)
      series.size >= 2 -> series.last().value.subtract(series.first().value)
      series.size == 1 -> series.first().value
      else -> null
    } ?: return null

    val cmp = diff.compareTo(BigDecimal.ZERO)
    return when {
      cmp > 0 -> CvdDirection.RISING
      cmp < 0 -> CvdDirection.FALLING
      else -> CvdDirection.FLAT
    }
  }
}

private fun cleanNumber(value: BigDecimal): BigDecimal {
  if (value.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO
  val stripped = value.stripTrailingZeros()
  return if (stripped.scale() < 0) stripped.setScale(0) else stripped
}

private fun cleanPlainString(value: BigDecimal): String = cleanNumber(value).toPlainString()

private fun JsonReader.readNullableNonBlankString(): String? = when (peek()) {
  JsonReader.Token.NULL -> nextNull()
  JsonReader.Token.STRING, JsonReader.Token.NUMBER -> nextString().trim().ifEmpty { null }
  else -> {
    skipValue()
    null
  }
}

private fun JsonReader.readNullableLong(): Long? = when (peek()) {
  JsonReader.Token.NULL -> nextNull()
  JsonReader.Token.NUMBER, JsonReader.Token.STRING ->
    runCatching { nextString().trim().toLong() }.getOrNull()
  else -> {
    skipValue()
    null
  }
}

private fun JsonReader.readNullableBoolean(): Boolean? = when (peek()) {
  JsonReader.Token.NULL -> nextNull()
  JsonReader.Token.BOOLEAN -> nextBoolean()
  JsonReader.Token.STRING -> nextString().trim().toBooleanStrictOrNull()
  else -> {
    skipValue()
    null
  }
}

private fun JsonReader.readNullableBigDecimal(): BigDecimal? = when (peek()) {
  JsonReader.Token.NULL -> nextNull()
  JsonReader.Token.NUMBER, JsonReader.Token.STRING -> {
    val raw = nextString().trim()
    if (raw.isEmpty()) {
      null
    } else {
      OrderFlowNumberParser.parseDecimal(raw)
        ?: runCatching { cleanNumber(BigDecimal(raw)) }.getOrNull()
    }
  }
  else -> {
    skipValue()
    null
  }
}
