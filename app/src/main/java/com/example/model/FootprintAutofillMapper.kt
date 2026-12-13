package com.example.model

import androidx.compose.runtime.Immutable
import com.example.data.remote.AutofillCandleDto
import com.example.data.remote.AutofillConflictDto
import com.example.data.remote.AutofillCvdShownDto
import com.example.data.remote.ChartAutofillResponseDto
import java.math.BigDecimal
import java.util.Locale
import java.util.UUID

@Immutable
data class AutofillTimestampCollision(
  val id: String = UUID.randomUUID().toString(),
  val scannedCandle: FootprintCandleData,
  val existingItemId: String,
  val existingTimeMillis: Long,
  val timeLabel: String,
)

@Immutable
data class FootprintAutofillMappedResult(
  val nonConflictingCandles: List<FootprintCandleData> = emptyList(),
  val timestampCollisions: List<AutofillTimestampCollision> = emptyList(),
  val prefillScope: String? = null,
  val prefillTimeframe: String? = null,
  val prefillNakedPocs: String? = null,
  val cvdShown: List<AutofillCvdShownDto> = emptyList(),
  val warnings: List<String> = emptyList(),
)

object FootprintAutofillMapper {
  fun parseHhMm(raw: String?): Pair<Int, Int>? {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    val parts = trimmed.split(":")
    if (parts.size < 2 || parts.size > 3) return null
    val hour = parts[0].trim().toIntOrNull() ?: return null
    val minute = parts[1].trim().toIntOrNull() ?: return null
    if (hour !in 0..23 || minute !in 0..59) return null
    return hour to minute
  }

  fun normalizeHhMm(raw: String?): String? {
    val (h, m) = parseHhMm(raw) ?: return null
    return String.format(Locale.US, "%02d:%02d", h, m)
  }

  fun mapResponse(
    response: ChartAutofillResponseDto,
    tradeDateMillis: Long,
    chartTimezone: String,
    existingCandles: List<Pair<TradeFlowItem, FootprintCandleData>>,
  ): FootprintAutofillMappedResult {
    val safeZone = TradeSessionClassifier.sanitizeZoneId(chartTimezone)
    val baseDate = TradeSessionClassifier.toKarachiParts(tradeDateMillis)

    val existingByMillis = existingCandles
      .mapNotNull { (item, candle) ->
        val ts = candle.timeMillis ?: return@mapNotNull null
        ts to item.id
      }
      .toMap()

    val conflictsByTime = response.conflicts.groupBy { normalizeHhMm(it.time_hhmm) ?: it.time_hhmm?.trim().orEmpty() }
    val globalConflicts = response.conflicts.filter { it.time_hhmm.isNullOrBlank() }

    val nonConflicting = mutableListOf<FootprintCandleData>()
    val collisions = mutableListOf<AutofillTimestampCollision>()
    val seenGeneratedMillis = mutableSetOf<Long>()

    var prevMinuteOfDay: Int? = null
    var dayOffset = 0

    response.candles.forEach { dto ->
      val hhMm = parseHhMm(dto.time_hhmm)
      val timeMillis = if (hhMm != null) {
        val (hour, minute) = hhMm
        val minuteOfDay = hour * 60 + minute
        val prevMin = prevMinuteOfDay
        if (prevMin != null && minuteOfDay < prevMin) {
          dayOffset += 1
        }
        prevMinuteOfDay = minuteOfDay
        TradeSessionClassifier.fromZoneDatePlusDays(
          year = baseDate.year,
          month = baseDate.month,
          dayOfMonth = baseDate.dayOfMonth,
          addDays = dayOffset,
          hour = hour,
          minute = minute,
          zoneId = safeZone,
        )
      } else {
        null
      }

      val normalizedKey = normalizeHhMm(dto.time_hhmm) ?: dto.time_hhmm?.trim().orEmpty()
      val matchingConflicts: List<AutofillConflictDto> =
        if (normalizedKey.isNotEmpty()) conflictsByTime[normalizedKey].orEmpty() else emptyList()

      val conflictFields = buildList {
        dto.conflict_fields.forEach { fieldName ->
          fieldName.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach(::add)
        }
        matchingConflicts.forEach { c ->
          c.field?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }?.forEach(::add)
        }
      }.distinct()

      val conflictNote = listOfNotNull(
        dto.conflict_detail?.trim()?.takeIf { it.isNotEmpty() },
        *matchingConflicts.mapNotNull { it.message?.trim()?.takeIf { msg -> msg.isNotEmpty() } }.toTypedArray(),
      ).distinct().joinToString(" · ").ifEmpty { null }

      val hasDuplicateInBatch = timeMillis != null && !seenGeneratedMillis.add(timeMillis)
      val mapped = mapSingleCandle(
        dto = dto,
        timeMillis = timeMillis,
        hasConflict = dto.conflict || matchingConflicts.isNotEmpty() || hasDuplicateInBatch,
        conflictFields = conflictFields,
        conflictNote = conflictNote,
      )

      val existingMatchId = timeMillis?.let { existingByMillis[it] }
      if (timeMillis != null && existingMatchId != null) {
        collisions += AutofillTimestampCollision(
          scannedCandle = mapped,
          existingItemId = existingMatchId,
          existingTimeMillis = timeMillis,
          timeLabel = TradeSessionClassifier.formatTimeInZone(timeMillis, safeZone),
        )
      } else {
        nonConflicting += mapped
      }
    }

    val chartScope = response.chart?.scope?.trim()?.ifEmpty { null }
    val chartSymbol = response.chart?.symbol?.trim()?.ifEmpty { null }
    val prefillScope = when {
      chartScope != null && chartSymbol != null -> {
        if (chartScope.contains(chartSymbol, ignoreCase = true)) {
          chartScope
        } else {
          "$chartSymbol · $chartScope"
        }
      }
      chartScope != null -> chartScope
      chartSymbol != null -> chartSymbol
      else -> null
    }
    val prefillTimeframe = response.chart?.timeframe?.trim()?.ifEmpty { null }
    val prefillNakedPocs = response.naked_pocs
      .mapNotNull { raw ->
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return@mapNotNull null
        val parsed = OrderFlowNumberParser.parseDecimal(trimmed)
        parsed?.let { OrderFlowNumberParser.formatRawEditable(it) } ?: trimmed
      }
      .distinct()
      .joinToString(", ")
      .ifEmpty { null }

    val combinedWarnings = buildList {
      response.warnings.map { it.trim() }.filter { it.isNotEmpty() }.forEach(::add)
      globalConflicts.mapNotNull { it.message?.trim()?.takeIf { m -> m.isNotEmpty() } }.forEach(::add)
    }.distinct()

    return FootprintAutofillMappedResult(
      nonConflictingCandles = nonConflicting,
      timestampCollisions = collisions,
      prefillScope = prefillScope,
      prefillTimeframe = prefillTimeframe,
      prefillNakedPocs = prefillNakedPocs,
      cvdShown = response.cvd_shown.filter { !it.value.isNullOrBlank() || !it.image.isNullOrBlank() },
      warnings = combinedWarnings,
    )
  }

  private fun mapSingleCandle(
    dto: AutofillCandleDto,
    timeMillis: Long?,
    hasConflict: Boolean,
    conflictFields: List<String>,
    conflictNote: String?,
  ): FootprintCandleData {
    val volParsed = OrderFlowNumberParser.parse(dto.volume)
    val volValid = volParsed as? OrderFlowNumberParser.ParseResult.Valid
    val rawVol = dto.volume.orEmpty()
    val volApprox = (volValid?.wasRoundedUnit == true) || rawVol.contains('\u2248') || rawVol.contains('~')

    return FootprintCandleData(
      timeMillis = timeMillis,
      volume = volValid?.value,
      volumeIsApprox = volApprox && volValid != null,
      delta = parseDecimal(dto.delta),
      deltaPct = parseDecimal(dto.delta_pct),
      maxDelta = parseDecimal(dto.max_delta),
      minDelta = parseDecimal(dto.min_delta),
      trades = parseDecimal(dto.trades),
      avgSize = parseDecimal(dto.avg_size),
      buySellRatio = parseDecimal(dto.buy_sell_ratio),
      exhaustion = dto.exhaustion?.trim()?.ifEmpty { null },
      aiConflict = hasConflict,
      aiNeedsReview = dto.needs_review || (dto.null_count ?: 0) > 0 || timeMillis == null,
      aiConflictFields = conflictFields,
      aiConflictNote = conflictNote,
    )
  }

  private fun parseDecimal(raw: String?): BigDecimal? = OrderFlowNumberParser.parseDecimal(raw)
}
