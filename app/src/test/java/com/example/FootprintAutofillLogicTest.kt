package com.example

import com.example.data.remote.AutofillCvdShownDto
import com.example.data.remote.ChartAutofillResponseDto
import com.example.data.remote.buildChartAutofillMoshi
import com.example.model.AutofillTimestampCollision
import com.example.model.CvdSeriesCalculator
import com.example.model.FootprintAutofillMapper
import com.example.model.FootprintCandleCodec
import com.example.model.FootprintCandleData
import com.example.model.KARACHI_ZONE_ID
import com.example.model.TradeFlowItem
import com.example.model.TradeFlowSource
import com.example.model.TradeSessionClassifier
import com.example.ui.TradeDraftDto
import com.example.ui.TradeDraftJsonAdapter
import com.squareup.moshi.Moshi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class FootprintAutofillLogicTest {

  private val moshi = Moshi.Builder().build()

  @Test
  fun chartAutofillJsonAdapter_parsesFullPayloadIncludingNumericNakedPocs() {
    val json = """
      {
        "candles": [
          {
            "time_hhmm": "23:55",
            "volume": "22.5K",
            "delta": "\u22126.8K",
            "delta_pct": "-30.2%",
            "max_delta": "1.5K",
            "min_delta": "-7.2K",
            "trades": "420",
            "avg_size": "53.5",
            "buy_sell_ratio": "0.65",
            "exhaustion": "Bid exhaustion",
            "overlap_checked": true,
            "conflict": true,
            "conflict_fields": ["delta", "volume"],
            "null_count": 0,
            "needs_review": true
          }
        ],
        "naked_pocs": [95420.5, 96100],
        "chart": {
          "symbol": "BTCUSDT",
          "scope": "Aggregated futures: Binance, OKX",
          "timeframe": "5m"
        },
        "cvd_shown": [
          {"image": "img1", "value": "-12.4K"}
        ],
        "conflicts": [
          {"time_hhmm": "23:55", "field": "delta_pct", "message": "Overlap mismatch across screenshots"}
        ],
        "warnings": ["Low contrast on top row"]
      }
    """.trimIndent()

    val adapter = buildChartAutofillMoshi(moshi).adapter(ChartAutofillResponseDto::class.java)
    val dto = adapter.fromJson(json)
    assertNotNull(dto)
    dto!!
    assertEquals(1, dto.candles.size)
    assertEquals("23:55", dto.candles[0].time_hhmm)
    assertTrue(dto.candles[0].conflict)
    assertTrue(dto.candles[0].needs_review)
    assertEquals(listOf("delta", "volume"), dto.candles[0].conflict_fields)
    assertEquals(listOf("95420.5", "96100"), dto.naked_pocs)
    assertEquals("BTCUSDT", dto.chart?.symbol)
    assertEquals("5m", dto.chart?.timeframe)
    assertEquals(1, dto.cvd_shown.size)
    assertEquals("-12.4K", dto.cvd_shown[0].value)
    assertEquals(1, dto.conflicts.size)
    assertEquals(listOf("Low contrast on top row"), dto.warnings)
  }

  @Test
  fun mapper_rollsOverMidnightAndMonthBoundaryCorrectly() {
    val tradeDateMillis = TradeSessionClassifier.fromKarachiParts(
      year = 2025,
      month = 1,
      dayOfMonth = 31,
      hour = 0,
      minute = 0,
    )
    val json = """
      {
        "candles": [
          {"time_hhmm": "23:55", "volume": "22K", "delta": "4K"},
          {"time_hhmm": "00:05", "volume": "15K", "delta": "-3K"}
        ]
      }
    """.trimIndent()
    val dto = buildChartAutofillMoshi(moshi)
      .adapter(ChartAutofillResponseDto::class.java)
      .fromJson(json)!!

    val mapped = FootprintAutofillMapper.mapResponse(
      response = dto,
      tradeDateMillis = tradeDateMillis,
      chartTimezone = KARACHI_ZONE_ID,
      existingCandles = emptyList(),
    )

    assertEquals(2, mapped.nonConflictingCandles.size)
    assertTrue(mapped.timestampCollisions.isEmpty())

    val firstParts = TradeSessionClassifier.toZoneParts(
      mapped.nonConflictingCandles[0].timeMillis!!,
      KARACHI_ZONE_ID,
    )
    assertEquals(2025, firstParts.year)
    assertEquals(1, firstParts.month)
    assertEquals(31, firstParts.dayOfMonth)
    assertEquals(23, firstParts.hour)
    assertEquals(55, firstParts.minute)

    val secondParts = TradeSessionClassifier.toZoneParts(
      mapped.nonConflictingCandles[1].timeMillis!!,
      KARACHI_ZONE_ID,
    )
    assertEquals(2025, secondParts.year)
    assertEquals(2, secondParts.month)
    assertEquals(1, secondParts.dayOfMonth)
    assertEquals(0, secondParts.hour)
    assertEquals(5, secondParts.minute)
    assertTrue(mapped.nonConflictingCandles[0].volumeIsApprox)
  }

  @Test
  fun mapper_detectsTimestampCollisionAndNeverOverwritesExisting() {
    val tradeDateMillis = TradeSessionClassifier.fromKarachiParts(
      year = 2025,
      month = 3,
      dayOfMonth = 10,
      hour = 0,
      minute = 0,
    )
    val existingTime = TradeSessionClassifier.fromZoneParts(
      year = 2025,
      month = 3,
      dayOfMonth = 10,
      hour = 14,
      minute = 30,
      zoneId = "America/New_York",
    )
    val existingCandle = FootprintCandleData(
      timeMillis = existingTime,
      volume = BigDecimal("50000"),
      delta = BigDecimal("8000"),
    )
    val existingItem = TradeFlowItem.fromFootprintCandle(
      candle = existingCandle,
      id = "existing-1",
      source = TradeFlowSource.USER,
    )

    val json = """
      {
        "candles": [
          {"time_hhmm": "14:30", "volume": "25K", "delta": "-2K"},
          {"time_hhmm": "14:35", "volume": "18K", "delta": "3K"}
        ]
      }
    """.trimIndent()
    val dto = buildChartAutofillMoshi(moshi)
      .adapter(ChartAutofillResponseDto::class.java)
      .fromJson(json)!!

    val mapped = FootprintAutofillMapper.mapResponse(
      response = dto,
      tradeDateMillis = tradeDateMillis,
      chartTimezone = "America/New_York",
      existingCandles = listOf(existingItem to existingCandle),
    )

    assertEquals(1, mapped.timestampCollisions.size)
    assertEquals("existing-1", mapped.timestampCollisions[0].existingItemId)
    assertEquals(existingTime, mapped.timestampCollisions[0].existingTimeMillis)
    assertEquals(1, mapped.nonConflictingCandles.size)
    assertEquals(0, BigDecimal("18000").compareTo(mapped.nonConflictingCandles[0].volume!!))
  }

  @Test
  fun cvdAndSummary_excludeAiDraftsUntilAccepted() {
    val t1 = 1_740_000_000_000L
    val t2 = t1 + 300_000L
    val draftCandle = FootprintCandleData(
      timeMillis = t1,
      volume = BigDecimal("20000"),
      delta = BigDecimal("5000"),
      aiConflict = true,
      aiNeedsReview = true,
      aiConflictFields = listOf("delta"),
      aiConflictNote = "Check delta",
    )
    val confirmedCandle = FootprintCandleData(
      timeMillis = t2,
      volume = BigDecimal("10000"),
      delta = BigDecimal("-1500"),
    )
    val items = listOf(
      TradeFlowItem.fromFootprintCandle(draftCandle, id = "draft-1", source = TradeFlowSource.AI_DRAFT) to draftCandle,
      TradeFlowItem.fromFootprintCandle(confirmedCandle, id = "user-1", source = TradeFlowSource.USER) to confirmedCandle,
    )

    val draftExcludedSummary = CvdSeriesCalculator.summarizeConfirmedCandles(items)
    assertEquals(1, draftExcludedSummary.count)
    assertEquals(0, BigDecimal("10000").compareTo(draftExcludedSummary.totalVolume!!))
    assertEquals(0, BigDecimal("-1500").compareTo(draftExcludedSummary.totalDelta!!))

    val seriesWhileDraft = CvdSeriesCalculator.buildSeries(items, emptyList())
    assertEquals(1, seriesWhileDraft.size)
    assertEquals("user-1", seriesWhileDraft[0].id)

    val acceptedItems = listOf(
      TradeFlowItem.fromFootprintCandle(draftCandle.clearAiDraftFlags(), id = "draft-1", source = TradeFlowSource.AI_ACCEPTED) to draftCandle.clearAiDraftFlags(),
      TradeFlowItem.fromFootprintCandle(confirmedCandle, id = "user-1", source = TradeFlowSource.USER) to confirmedCandle,
    )
    val acceptedSummary = CvdSeriesCalculator.summarizeConfirmedCandles(acceptedItems)
    assertEquals(2, acceptedSummary.count)
    assertEquals(0, BigDecimal("30000").compareTo(acceptedSummary.totalVolume!!))
    assertEquals(0, BigDecimal("3500").compareTo(acceptedSummary.totalDelta!!))
    val seriesAfterAccept = CvdSeriesCalculator.buildSeries(acceptedItems, emptyList())
    assertEquals(2, seriesAfterAccept.size)
  }

  @Test
  fun codecAndDraftAdapter_roundTripAiDraftMetadataAndConflicts() {
    val candle = FootprintCandleData(
      timeMillis = 1_740_000_000_000L,
      volume = BigDecimal("12000"),
      volumeIsApprox = true,
      delta = BigDecimal("-3000"),
      aiConflict = true,
      aiNeedsReview = true,
      aiConflictFields = listOf("volume", "delta"),
      aiConflictNote = "Overlap mismatch",
    )
    val decodedCandle = FootprintCandleCodec.decode(FootprintCandleCodec.encode(candle))
    assertTrue(decodedCandle.aiConflict)
    assertTrue(decodedCandle.aiNeedsReview)
    assertEquals(listOf("volume", "delta"), decodedCandle.aiConflictFields)
    assertEquals("Overlap mismatch", decodedCandle.aiConflictNote)

    val cleared = decodedCandle.clearAiDraftFlags()
    assertFalse(cleared.aiConflict)
    assertFalse(cleared.aiNeedsReview)
    assertTrue(cleared.aiConflictFields.isEmpty())
    assertNull(cleared.aiConflictNote)

    val draft = TradeDraftDto(
      tradeDateMillis = 1_740_000_000_000L,
      aiDraftOrderFlowKeys = listOf("footprint_chart_scope", "footprint_naked_poc_levels"),
      aiAutofillWarnings = listOf("Partial footer cropped"),
      aiAutofillCvdShown = listOf(AutofillCvdShownDto(image = "1", value = "-4.2K")),
      pendingTimestampConflicts = listOf(
        AutofillTimestampCollision(
          id = "col-1",
          scannedCandle = candle,
          existingItemId = "existing-1",
          existingTimeMillis = 1_740_000_000_000L,
          timeLabel = "14:00",
        ),
      ),
    )
    val draftJson = TradeDraftJsonAdapter.toJson(draft)
    val restored = TradeDraftJsonAdapter.fromJson(draftJson)
    assertNotNull(restored)
    restored!!
    assertEquals(listOf("footprint_chart_scope", "footprint_naked_poc_levels"), restored.aiDraftOrderFlowKeys)
    assertEquals(listOf("Partial footer cropped"), restored.aiAutofillWarnings)
    assertEquals("-4.2K", restored.aiAutofillCvdShown.single().value)
    assertEquals(1, restored.pendingTimestampConflicts.size)
    assertEquals("col-1", restored.pendingTimestampConflicts.single().id)
    assertTrue(restored.pendingTimestampConflicts.single().scannedCandle.aiConflict)
  }
}
