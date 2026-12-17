package com.example

import com.example.model.BookEventCodec
import com.example.model.BookEventData
import com.example.model.BookEventSide
import com.example.model.BookEventTimelineBuilder
import com.example.model.BookEventTimelineEntry
import com.example.model.BookEventType
import com.example.model.LiquidityLevelCodec
import com.example.model.LiquidityLevelData
import com.example.model.LiquidityLevelType
import com.example.model.LiquiditySide
import com.example.model.LiquiditySizeUnit
import com.example.model.LiquiditySnapshotHelpers
import com.example.model.LiquidityStatus
import com.example.model.MAX_BOOK_EVENTS_PER_TRADE
import com.example.model.ObservationSection
import com.example.model.OrderFlowFieldCatalog
import com.example.model.TradeFlowItem
import com.example.model.TradeFlowItemType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class BookmapLogicTest {

  @Test
  fun bookmapSection_containsAllExpectedObservationKeys() {
    val bookmapFields = OrderFlowFieldCatalog.builtInBySection[ObservationSection.BOOKMAP].orEmpty()
    val keys = bookmapFields.map { it.key }.toSet()
    val expectedKeys = setOf(
      "bookmap_source",
      "bookmap_venue",
      "bookmap_window",
      "bookmap_price_at_entry",
      "bookmap_bid_depth_1pct",
      "bookmap_ask_depth_1pct",
      "bookmap_book_imbalance_pct",
      "bookmap_largest_bid_wall",
      "bookmap_largest_ask_wall",
      "bookmap_wall_imbalance",
      "bookmap_cum_net_walls",
      "bookmap_large_trade_net_flow",
      "bookmap_wall_pulled_before_touch",
      "bookmap_iceberg_seen",
      "bookmap_absorption_at_wall",
      "bookmap_spoof_suspected",
      "bookmap_large_orders_against_move",
      "bookmap_stop_run_before_entry",
      "bookmap_thin_book_above",
      "bookmap_thin_book_below",
      "bookmap_heatmap_intensity",
      "bookmap_notes",
    )
    assertEquals(expectedKeys, keys)
    assertEquals(60, MAX_BOOK_EVENTS_PER_TRADE)
  }

  @Test
  fun bookEventCodec_roundTripsExactJsonKeysAndLeavesMissingNull() {
    val full = BookEventData(
      timeMillis = 1_715_000_100_000L,
      eventType = BookEventType.WALL_PULLED,
      side = BookEventSide.SELL,
      price = BigDecimal("96500.5"),
      size = BigDecimal("2500000"),
      sizeUnit = LiquiditySizeUnit.USD,
      note = "Pulled 2 ticks before touch",
    )
    val encoded = BookEventCodec.encode(full)
    assertTrue(encoded.contains("\"time_millis\""))
    assertTrue(encoded.contains("\"event_type\":\"WALL_PULLED\""))
    assertTrue(encoded.contains("\"side\":\"SELL\""))
    assertTrue(encoded.contains("\"price\":\"96500.5\""))
    assertTrue(encoded.contains("\"size\":\"2500000\""))
    assertTrue(encoded.contains("\"size_unit\":\"USD\""))
    assertTrue(encoded.contains("\"note\":\"Pulled 2 ticks before touch\""))

    val decoded = BookEventCodec.decode(encoded)
    assertEquals(full, decoded)

    val decodedFromNumbers = BookEventCodec.decode("{\"price\":96500.5,\"size\":2500000}")
    assertEquals(0, BigDecimal("96500.5").compareTo(decodedFromNumbers.price))
    assertEquals(0, BigDecimal("2500000").compareTo(decodedFromNumbers.size))

    val sparse = BookEventCodec.decode("{\"event_type\":\"ICEBERG\"}")
    assertEquals(BookEventType.ICEBERG, sparse.eventType)
    assertNull(sparse.timeMillis)
    assertNull(sparse.side)
    assertNull(sparse.price)
    assertNull(sparse.size)
    assertNull(sparse.sizeUnit)
    assertNull(sparse.note)

    assertEquals(11, BookEventType.entries.size)
    BookEventType.entries.forEach { type ->
      assertEquals(type, BookEventType.fromWire(type.name))
    }
  }

  @Test
  fun bookEventTimelineBuilder_sortsByTimeAndInterleavesEntryAndExitMarkers() {
    val e1 = TradeFlowItem.fromBookEvent(
      event = BookEventData(timeMillis = 1_000L, eventType = BookEventType.WALL_PLACED, side = BookEventSide.BUY),
      id = "e1",
      sortOrder = 2,
    )
    val e2 = TradeFlowItem.fromBookEvent(
      event = BookEventData(timeMillis = 3_000L, eventType = BookEventType.WALL_HIT, side = BookEventSide.SELL),
      id = "e2",
      sortOrder = 0,
    )
    val e3 = TradeFlowItem.fromBookEvent(
      event = BookEventData(timeMillis = 5_000L, eventType = BookEventType.LARGE_BUY_ORDER, side = BookEventSide.BUY),
      id = "e3",
      sortOrder = 1,
    )
    val untimed = TradeFlowItem.fromBookEvent(
      event = BookEventData(timeMillis = null, eventType = BookEventType.SPOOF_SUSPECTED),
      id = "e4",
      sortOrder = 3,
    )

    val sorted = TradeFlowItem.sortBookEvents(listOf(e3, untimed, e2, e1))
    assertEquals(listOf("e1", "e2", "e3", "e4"), sorted.map { it.first.id })
    assertEquals(TradeFlowItemType.BOOK_EVENT, sorted.first().first.itemType)

    val timeline = BookEventTimelineBuilder.buildEntries(
      events = sorted,
      entryTimeMillis = 2_000L,
      exitTimeMillis = 4_000L,
    )
    assertEquals(6, timeline.size)
    assertEquals("e1", (timeline[0] as BookEventTimelineEntry.Event).item.id)
    val entryMarker = timeline[1] as BookEventTimelineEntry.TradeMarker
    assertTrue(entryMarker.isEntry)
    assertEquals(2_000L, entryMarker.timeMillis)
    assertEquals("e2", (timeline[2] as BookEventTimelineEntry.Event).item.id)
    val exitMarker = timeline[3] as BookEventTimelineEntry.TradeMarker
    assertFalse(exitMarker.isEntry)
    assertEquals(4_000L, exitMarker.timeMillis)
    assertEquals("e3", (timeline[4] as BookEventTimelineEntry.Event).item.id)
    assertEquals("e4", (timeline[5] as BookEventTimelineEntry.Event).item.id)
  }

  @Test
  fun liquidityLevelCodec_preservesRestingWallAgePulledAndNewStatuses() {
    val wall = LiquidityLevelData(
      side = LiquiditySide.BUY_SIDE,
      levelType = LiquidityLevelType.RESTING_WALL,
      priceFrom = BigDecimal("94200"),
      size = BigDecimal("1800000"),
      sizeUnit = LiquiditySizeUnit.USD,
      age = "3h 20m",
      status = LiquidityStatus.SPOOF_SUSPECTED,
      pulledBeforeTouch = true,
      wallSide = "BID",
    )
    val encoded = LiquidityLevelCodec.encode(wall)
    assertTrue(encoded.contains("\"age\":\"3h 20m\""))
    assertTrue(encoded.contains("\"pulled_before_touch\":true"))
    assertTrue(encoded.contains("\"status\":\"SPOOF_SUSPECTED\""))

    val decoded = LiquidityLevelCodec.decode(encoded)
    assertEquals(wall, decoded)
    assertEquals("BID", decoded.resolvedWallSide())

    val iceberg = LiquidityLevelCodec.decode("{\"status\":\"ICEBERG\",\"side\":\"SELL_SIDE\"}")
    assertEquals(LiquidityStatus.ICEBERG, iceberg.status)
    assertEquals("ASK", iceberg.resolvedWallSide())
  }

  @Test
  fun liquiditySnapshotRouting_splitsBookmapAndLiquidationChartTypes() {
    assertTrue(LiquiditySnapshotHelpers.isBookmapChartType("ORDERBOOK_HEATMAP"))
    assertTrue(LiquiditySnapshotHelpers.isBookmapChartType("ORDER_BOOK_HEATMAP"))
    assertTrue(LiquiditySnapshotHelpers.isBookmapChartType("LARGE_ORDERS"))
    assertTrue(LiquiditySnapshotHelpers.isBookmapChartType("BOOKMAP"))
    assertTrue(LiquiditySnapshotHelpers.isBookmapChartType("DOM"))

    assertFalse(LiquiditySnapshotHelpers.isBookmapChartType("LIQUIDATION_HEATMAP"))
    assertFalse(LiquiditySnapshotHelpers.isBookmapChartType(null))
    assertFalse(LiquiditySnapshotHelpers.isBookmapChartType(""))
  }
}
