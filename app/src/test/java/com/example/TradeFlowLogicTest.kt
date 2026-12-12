package com.example

import com.example.data.remote.RemoteTradeFlowItemDto
import com.example.data.remote.RemoteTradeFlowItemDtoJsonAdapter
import com.example.model.CvdDirection
import com.example.model.CvdPointCodec
import com.example.model.CvdPointData
import com.example.model.CvdSeriesCalculator
import com.example.model.FootprintCandleCodec
import com.example.model.FootprintCandleData
import com.example.model.OrderFlowNumberParser
import com.example.model.TradeFlowItem
import com.example.model.TradeFlowItemType
import com.example.model.TradeFlowSource
import com.example.model.TradeSessionClassifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class TradeFlowLogicTest {

  @Test
  fun numberParser_handlesShorthandUnitsUnicodeMinusCommasAndInvalidInputs() {
    val kVal = OrderFlowNumberParser.parse("22K") as OrderFlowNumberParser.ParseResult.Valid
    assertEquals(0, BigDecimal("22000").compareTo(kVal.value))
    assertTrue(kVal.wasRoundedUnit)

    val mVal = OrderFlowNumberParser.parse("1.2M") as OrderFlowNumberParser.ParseResult.Valid
    assertEquals(0, BigDecimal("1200000").compareTo(mVal.value))
    assertTrue(mVal.wasRoundedUnit)

    val negK = OrderFlowNumberParser.parse("-6.8K") as OrderFlowNumberParser.ParseResult.Valid
    assertEquals(0, BigDecimal("-6800").compareTo(negK.value))
    assertTrue(negK.wasRoundedUnit)

    val unicodeMinus = OrderFlowNumberParser.parse("\u22126.8K") as OrderFlowNumberParser.ParseResult.Valid
    assertEquals(0, BigDecimal("-6800").compareTo(unicodeMinus.value))
    assertTrue(unicodeMinus.wasRoundedUnit)

    val approxPct = OrderFlowNumberParser.parse("\u2248+12.5%") as OrderFlowNumberParser.ParseResult.Valid
    assertEquals(0, BigDecimal("12.5").compareTo(approxPct.value))
    assertFalse(approxPct.wasRoundedUnit)

    val commaVal = OrderFlowNumberParser.parse("1,250.5") as OrderFlowNumberParser.ParseResult.Valid
    assertEquals(0, BigDecimal("1250.5").compareTo(commaVal.value))
    assertFalse(commaVal.wasRoundedUnit)

    assertEquals(OrderFlowNumberParser.ParseResult.Empty, OrderFlowNumberParser.parse(""))
    assertEquals(OrderFlowNumberParser.ParseResult.Empty, OrderFlowNumberParser.parse("   "))
    assertEquals(OrderFlowNumberParser.ParseResult.Invalid, OrderFlowNumberParser.parse("abc"))
    assertEquals(OrderFlowNumberParser.ParseResult.Invalid, OrderFlowNumberParser.parse("12X"))
    assertEquals(OrderFlowNumberParser.ParseResult.Invalid, OrderFlowNumberParser.parse("--5"))
  }

  @Test
  fun suggestDeltaPct_computesPercentageAndRejectsZeroVolume() {
    val pct = OrderFlowNumberParser.suggestDeltaPct(
      volume = BigDecimal("20000"),
      delta = BigDecimal("-5000"),
    )
    assertNotNull(pct)
    assertEquals(0, BigDecimal("-25").compareTo(pct!!))
    assertNull(OrderFlowNumberParser.suggestDeltaPct(BigDecimal.ZERO, BigDecimal("100")))
    assertNull(OrderFlowNumberParser.suggestDeltaPct(null, BigDecimal("100")))
  }

  @Test
  fun candleCodec_roundTripsAllFieldsAndOmitsNullsNeverEmittingZero() {
    val fullCandle = FootprintCandleData(
      timeMillis = 1_700_000_120_000L,
      label = "Entry candle",
      volume = BigDecimal("22000"),
      volumeIsApprox = true,
      delta = BigDecimal("-6800"),
      deltaPct = BigDecimal("-30.91"),
      maxDelta = BigDecimal("1200"),
      minDelta = BigDecimal("-8100"),
      trades = BigDecimal("412"),
      avgSize = BigDecimal("53.4"),
      buySellRatio = BigDecimal("0.62"),
      buyVolume = BigDecimal("7600"),
      sellVolume = BigDecimal("14400"),
      cvdShown = BigDecimal("-19200"),
      oiChange = BigDecimal("350"),
      pocPrice = BigDecimal("96540.5"),
      exhaustion = "Passive buyers",
      absorption = "Bid wall",
      stackedImbalance = "3x ask",
      unfinishedAuction = true,
      notes = "Clean sweep",
    )

    val encoded = FootprintCandleCodec.encode(fullCandle)
    val decoded = FootprintCandleCodec.decode(encoded)
    assertEquals(fullCandle, decoded)

    val minimal = FootprintCandleData(label = "Only label")
    val minimalJson = FootprintCandleCodec.encode(minimal)
    assertFalse(minimalJson.contains("null"))
    assertFalse(minimalJson.contains("\"volume\""))
    assertFalse(minimalJson.contains("\"delta\""))
    assertEquals(minimal, FootprintCandleCodec.decode(minimalJson))
  }

  @Test
  fun buySellSplit_usesExplicitOrDerivesAndMarksApproxWhenVolumeRounded() {
    val derivedApprox = FootprintCandleData(
      volume = BigDecimal("22000"),
      volumeIsApprox = true,
      delta = BigDecimal("-6800"),
    )
    val split = CvdSeriesCalculator.computeBuySellSplit(derivedApprox)!!
    assertEquals(0, BigDecimal("7600").compareTo(split.buyVolume))
    assertEquals(0, BigDecimal("14400").compareTo(split.sellVolume))
    assertTrue(split.isApprox)

    val explicitVolumeAndSplit = FootprintCandleData(
      volume = BigDecimal("22000"),
      volumeIsApprox = true,
      delta = BigDecimal("-6800"),
      buyVolume = BigDecimal("7500"),
      sellVolume = BigDecimal("14500"),
    )
    val explicitSplit = CvdSeriesCalculator.computeBuySellSplit(explicitVolumeAndSplit)!!
    assertEquals(0, BigDecimal("7500").compareTo(explicitSplit.buyVolume))
    assertEquals(0, BigDecimal("14500").compareTo(explicitSplit.sellVolume))
    assertFalse(explicitSplit.isApprox)
  }

  @Test
  fun cvdSeriesCalculator_accumulatesDeltasOverridesWithCvdShownAndFindsNearest() {
    val c1 = TradeFlowItem.fromFootprintCandle(
      FootprintCandleData(timeMillis = 1_000_000L, delta = BigDecimal("500")),
      id = "c1",
      sortOrder = 0,
    )
    val c2 = TradeFlowItem.fromFootprintCandle(
      FootprintCandleData(
        timeMillis = 1_060_000L,
        delta = BigDecimal("300"),
        cvdShown = BigDecimal("-1200"),
      ),
      id = "c2",
      sortOrder = 1,
    )
    val c3 = TradeFlowItem.fromFootprintCandle(
      FootprintCandleData(timeMillis = 1_120_000L, delta = BigDecimal("-200")),
      id = "c3",
      sortOrder = 2,
    )
    val sortedCandles = TradeFlowItem.sortFootprintCandles(listOf(c3, c1, c2))
    val series = CvdSeriesCalculator.buildSeries(sortedCandles, emptyList())

    assertEquals(3, series.size)
    assertEquals(0, BigDecimal("500").compareTo(series[0].value))
    assertFalse(series[0].isChartShown)
    assertEquals(0, BigDecimal("-1200").compareTo(series[1].value))
    assertTrue(series[1].isChartShown)
    assertEquals(0, BigDecimal("-1400").compareTo(series[2].value))
    assertFalse(series[2].isChartShown)

    assertEquals(
      0,
      BigDecimal("-1200").compareTo(CvdSeriesCalculator.findNearestValue(series, 1_065_000L)!!),
    )
    assertEquals(
      CvdDirection.FALLING,
      CvdSeriesCalculator.suggestDirection(series[0].value, series[2].value, series),
    )
  }

  @Test
  fun cvdSeriesCalculator_fallsBackToManualPointsWhenNoCandlesHaveDeltas() {
    val p1 = TradeFlowItem.fromCvdPoint(
      CvdPointData(timeMillis = 2_000_000L, value = BigDecimal("100"), label = "Entry"),
      id = "p1",
    )
    val p2 = TradeFlowItem.fromCvdPoint(
      CvdPointData(timeMillis = 2_300_000L, value = BigDecimal("450"), label = "Exit"),
      id = "p2",
    )
    val sorted = TradeFlowItem.sortCvdPoints(listOf(p2, p1))
    val series = CvdSeriesCalculator.buildSeries(emptyList(), sorted)

    assertEquals(2, series.size)
    assertTrue(series.all { it.isManualPoint })
    assertEquals(0, BigDecimal("100").compareTo(series[0].value))
    assertEquals(0, BigDecimal("450").compareTo(series[1].value))
    assertEquals(CvdDirection.RISING, CvdSeriesCalculator.suggestDirection(null, null, series))

    val encoded = CvdPointCodec.encode(sorted[0].second)
    assertEquals(sorted[0].second, CvdPointCodec.decode(encoded))
  }

  @Test
  fun remoteTradeFlowAdapter_serializesDataAsJsonObjectWithoutUserIdOrNullStrings() {
    val dto = RemoteTradeFlowItemDto(
      id = "item-1",
      trade_id = "trade-1",
      item_type = TradeFlowItemType.FOOTPRINT_CANDLE.name,
      sort_order = 0,
      data = "{\"volume\":22000,\"delta\":-6800,\"label\":\"Entry\"}",
      source = TradeFlowSource.USER.name,
      updated_at = 1_700_000_000_000L,
      is_deleted = false,
    )
    val wire = RemoteTradeFlowItemDtoJsonAdapter.toJson(dto)

    assertTrue(wire.contains("\"data\":{"))
    assertFalse(wire.contains("\"data\":\"{"))
    assertFalse(wire.contains("user_id"))
    assertFalse(wire.contains(":null"))

    val restored = RemoteTradeFlowItemDtoJsonAdapter.fromJson(wire)
    assertNotNull(restored)
    assertEquals(dto.id, restored!!.id)
    assertEquals(dto.trade_id, restored.trade_id)
    assertEquals(dto.item_type, restored.item_type)
    assertEquals(dto.source, restored.source)
    assertEquals(dto.updated_at, restored.updated_at)
    assertEquals(dto.is_deleted, restored.is_deleted)

    val decodedData = FootprintCandleCodec.decode(restored.data)
    assertEquals(0, BigDecimal("22000").compareTo(decodedData.volume!!))
    assertEquals(0, BigDecimal("-6800").compareTo(decodedData.delta!!))
    assertEquals("Entry", decodedData.label)
  }

  @Test
  fun zoneDateTimeHelpers_roundTripAcrossTimezones() {
    val millis = TradeSessionClassifier.fromZoneParts(
      year = 2025,
      month = 5,
      dayOfMonth = 15,
      hour = 14,
      minute = 30,
      zoneId = "America/New_York",
    )
    val parts = TradeSessionClassifier.toZoneParts(millis, "America/New_York")
    assertEquals(2025, parts.year)
    assertEquals(5, parts.month)
    assertEquals(15, parts.dayOfMonth)
    assertEquals(14, parts.hour)
    assertEquals(30, parts.minute)
    assertEquals("America/New_York", TradeSessionClassifier.sanitizeZoneId("America/New_York"))
    assertEquals(TradeSessionClassifier.sanitizeZoneId(null), "Asia/Karachi")
  }
}
