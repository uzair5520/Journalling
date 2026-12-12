package com.example

import com.example.data.remote.RemoteTradeFlowItemDto
import com.example.data.remote.RemoteTradeFlowItemDtoJsonAdapter
import com.example.model.LiquidityIntensity
import com.example.model.LiquidityLevelCodec
import com.example.model.LiquidityLevelData
import com.example.model.LiquidityLevelType
import com.example.model.LiquidityRole
import com.example.model.LiquiditySide
import com.example.model.LiquiditySizeUnit
import com.example.model.LiquidityStatus
import com.example.model.LiquiditySummaryCalculator
import com.example.model.OrderFlowNumberParser
import com.example.model.TradeFlowItem
import com.example.model.TradeFlowItemType
import com.example.model.TradeFlowSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class LiquidityLevelLogicTest {

  @Test
  fun codec_roundTripsFullLevelAndOmitsMissingFieldsNeverZero() {
    val full = LiquidityLevelData(
      side = LiquiditySide.BUY_SIDE,
      levelType = LiquidityLevelType.EQUAL_HIGHS,
      priceFrom = BigDecimal("98500.5"),
      priceTo = BigDecimal("98620"),
      size = BigDecimal("2400000"),
      sizeUnit = LiquiditySizeUnit.USD,
      intensity = LiquidityIntensity.HIGH,
      status = LiquidityStatus.SWEPT,
      timeMillis = 1_700_000_500_000L,
      role = LiquidityRole.TARGET,
      notes = "Clean sweep into London close",
    )

    val encoded = LiquidityLevelCodec.encode(full)
    assertFalse(encoded.contains("null"))
    val decoded = LiquidityLevelCodec.decode(encoded)
    assertEquals(full, decoded)

    val minimal = LiquidityLevelData(side = LiquiditySide.SELL_SIDE)
    val minimalJson = LiquidityLevelCodec.encode(minimal)
    assertFalse(minimalJson.contains("null"))
    assertFalse(minimalJson.contains("price_from"))
    assertFalse(minimalJson.contains("price_to"))
    assertFalse(minimalJson.contains("size"))
    assertEquals(minimal, LiquidityLevelCodec.decode(minimalJson))
  }

  @Test
  fun remoteTradeFlowAdapter_roundTripsLiquidityLevelAsJsonObject() {
    val sizeParsed = OrderFlowNumberParser.parse("2.4M") as OrderFlowNumberParser.ParseResult.Valid
    val level = LiquidityLevelData(
      side = LiquiditySide.SELL_SIDE,
      levelType = LiquidityLevelType.LIQUIDATION_CLUSTER,
      priceFrom = BigDecimal("96200"),
      size = sizeParsed.value,
      sizeUnit = LiquiditySizeUnit.USD,
      intensity = LiquidityIntensity.MEDIUM,
      status = LiquidityStatus.UNTOUCHED,
      role = LiquidityRole.INVALIDATION,
    )
    val dto = RemoteTradeFlowItemDto(
      id = "liq-1",
      trade_id = "trade-9",
      item_type = TradeFlowItemType.LIQUIDITY_LEVEL.name,
      sort_order = 0,
      data = LiquidityLevelCodec.encode(level),
      source = TradeFlowSource.USER.name,
      updated_at = 1_700_000_111_000L,
      is_deleted = false,
    )

    val wire = RemoteTradeFlowItemDtoJsonAdapter.toJson(dto)
    assertTrue(wire.contains("\"data\":{"))
    assertFalse(wire.contains("\"data\":\"{"))
    assertFalse(wire.contains("user_id"))
    assertFalse(wire.contains(":null"))

    val restored = RemoteTradeFlowItemDtoJsonAdapter.fromJson(wire)
    assertNotNull(restored)
    assertEquals(TradeFlowItemType.LIQUIDITY_LEVEL.name, restored!!.item_type)
    assertEquals(level, LiquidityLevelCodec.decode(restored.data))
  }

  @Test
  fun sortLiquidityLevels_ordersDescendingByRepresentativePriceAndSkipsDeleted() {
    val low = TradeFlowItem.fromLiquidityLevel(
      LiquidityLevelData(side = LiquiditySide.SELL_SIDE, priceFrom = BigDecimal("95000")),
      id = "low",
    )
    val rangeMid = TradeFlowItem.fromLiquidityLevel(
      LiquidityLevelData(
        side = LiquiditySide.BUY_SIDE,
        priceFrom = BigDecimal("97000"),
        priceTo = BigDecimal("97200"),
      ),
      id = "mid",
    )
    val high = TradeFlowItem.fromLiquidityLevel(
      LiquidityLevelData(side = LiquiditySide.BUY_SIDE, priceFrom = BigDecimal("99000")),
      id = "high",
    )
    val noPrice = TradeFlowItem.fromLiquidityLevel(
      LiquidityLevelData(side = LiquiditySide.SELL_SIDE, notes = "No price yet"),
      id = "none",
    )
    val deleted = TradeFlowItem.fromLiquidityLevel(
      LiquidityLevelData(side = LiquiditySide.BUY_SIDE, priceFrom = BigDecimal("99500")),
      id = "deleted",
      isDeleted = true,
    )

    val sorted = TradeFlowItem.sortLiquidityLevels(listOf(low, noPrice, high, deleted, rangeMid))
    assertEquals(listOf("high", "mid", "low", "none"), sorted.map { it.first.id })
  }

  @Test
  fun liquiditySummaryCalculator_findsNearestAboveAndBelowWithDistanceAndR() {
    val entry = BigDecimal("100")
    val stopLoss = BigDecimal("95") // risk = 5

    val levels = TradeFlowItem.sortLiquidityLevels(
      listOf(
        TradeFlowItem.fromLiquidityLevel(
          LiquidityLevelData(
            side = LiquiditySide.BUY_SIDE,
            levelType = LiquidityLevelType.PREV_DAY_HIGH,
            priceFrom = BigDecimal("120"),
          ),
          id = "far_above",
        ),
        TradeFlowItem.fromLiquidityLevel(
          LiquidityLevelData(
            side = LiquiditySide.BUY_SIDE,
            levelType = LiquidityLevelType.EQUAL_HIGHS,
            priceFrom = BigDecimal("110"),
            priceTo = BigDecimal("112"),
          ),
          id = "near_above",
        ),
        TradeFlowItem.fromLiquidityLevel(
          LiquidityLevelData(
            side = LiquiditySide.SELL_SIDE,
            levelType = LiquidityLevelType.STOP_POOL,
            priceFrom = BigDecimal("92"),
            priceTo = BigDecimal("94"),
          ),
          id = "near_below",
        ),
        TradeFlowItem.fromLiquidityLevel(
          LiquidityLevelData(
            side = LiquiditySide.SELL_SIDE,
            levelType = LiquidityLevelType.PREV_DAY_LOW,
            priceFrom = BigDecimal("85"),
          ),
          id = "far_below",
        ),
      ),
    )

    val summary = LiquiditySummaryCalculator.compute(
      entryPrice = entry,
      stopLoss = stopLoss,
      levels = levels,
    )

    assertTrue(summary.hasEntryPrice)
    assertTrue(summary.hasStopLossRisk)
    val nearAbove = summary.nearestAbove!!
    assertEquals("near_above", nearAbove.itemId)
    assertEquals(0, BigDecimal("10").compareTo(nearAbove.distance))
    assertEquals(0, BigDecimal("2").compareTo(nearAbove.distanceR!!))

    val nearBelow = summary.nearestBelow!!
    assertEquals("near_below", nearBelow.itemId)
    assertEquals(0, BigDecimal("6").compareTo(nearBelow.distance))
    assertEquals(0, BigDecimal("1.2").compareTo(nearBelow.distanceR!!))
  }

  @Test
  fun liquiditySummaryCalculator_handlesStraddlingRangeAndMissingEntryOrStop() {
    val levels = TradeFlowItem.sortLiquidityLevels(
      listOf(
        TradeFlowItem.fromLiquidityLevel(
          LiquidityLevelData(
            side = LiquiditySide.BUY_SIDE,
            priceFrom = BigDecimal("98"),
            priceTo = BigDecimal("104"),
          ),
          id = "straddle",
        ),
        TradeFlowItem.fromLiquidityLevel(
          LiquidityLevelData(
            side = LiquiditySide.SELL_SIDE,
            priceFrom = BigDecimal("90"),
          ),
          id = "below",
        ),
      ),
    )

    val noEntry = LiquiditySummaryCalculator.compute(null, BigDecimal("95"), levels)
    assertFalse(noEntry.hasEntryPrice)
    assertNull(noEntry.nearestAbove)
    assertNull(noEntry.nearestBelow)

    val noStop = LiquiditySummaryCalculator.compute(BigDecimal("100"), null, levels)
    assertTrue(noStop.hasEntryPrice)
    assertFalse(noStop.hasStopLossRisk)
    val noStopAbove = noStop.nearestAbove!!
    assertEquals("straddle", noStopAbove.itemId)
    assertEquals(0, BigDecimal.ZERO.compareTo(noStopAbove.distance))
    assertNull(noStopAbove.distanceR)
    val noStopBelow = noStop.nearestBelow!!
    assertEquals("below", noStopBelow.itemId)
    assertEquals(0, BigDecimal("10").compareTo(noStopBelow.distance))
    assertNull(noStopBelow.distanceR)

    val zeroRisk = LiquiditySummaryCalculator.compute(BigDecimal("100"), BigDecimal("100"), levels)
    assertFalse(zeroRisk.hasStopLossRisk)
    assertNull(zeroRisk.nearestBelow?.distanceR)
  }
}
