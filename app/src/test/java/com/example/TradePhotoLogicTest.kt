package com.example

import com.example.data.remote.RemoteTradePhotoDto
import com.example.data.remote.RemoteTradePhotoDtoJsonAdapter
import com.example.data.remote.buildTradePhotosMoshi
import com.example.model.MAX_TRADE_PHOTOS_PER_CATEGORY
import com.example.model.MAX_TRADE_PHOTOS_PER_TRADE
import com.example.model.TradePhoto
import com.example.model.TradePhotoCategory
import com.example.model.TradePhotoValidation
import com.example.ui.TradeDraftDto
import com.example.ui.TradeDraftJsonAdapter
import com.example.ui.TradePhotoDraftDto
import com.squareup.moshi.Moshi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TradePhotoLogicTest {

  @Test
  fun categories_followTemplateSlotOrder1Through6() {
    val ordered = TradePhotoCategory.entries
    assertEquals(
      listOf(
        TradePhotoCategory.PRE_ENTRY,
        TradePhotoCategory.ENTRY,
        TradePhotoCategory.FOOTPRINT,
        TradePhotoCategory.CVD_VP_DOM,
        TradePhotoCategory.EXIT,
        TradePhotoCategory.REFERENCE,
      ),
      ordered,
    )
    assertEquals(listOf(1, 2, 3, 4, 5, 6), ordered.map { it.slotNumber })
    assertEquals(TradePhotoCategory.CVD_VP_DOM, TradePhotoCategory.fromWire("cvd_vp_dom"))
    assertNull(TradePhotoCategory.fromWire("unknown_slot"))
  }

  @Test
  fun remainingSlotsForCategory_enforcesPerCategoryAndPerTradeLimits() {
    val threeInPreEntry = (1..3).map { index ->
      TradePhoto(
        id = "pre-$index",
        tradeId = "trade-1",
        category = TradePhotoCategory.PRE_ENTRY,
        takenTimeMillis = 1_700_000_000_000L + index,
        filePath = "/tmp/pre-$index.jpg",
      )
    }
    assertEquals(
      1,
      TradePhotoValidation.remainingSlotsForCategory(threeInPreEntry, TradePhotoCategory.PRE_ENTRY),
    )
    assertEquals(
      MAX_TRADE_PHOTOS_PER_CATEGORY,
      TradePhotoValidation.remainingSlotsForCategory(threeInPreEntry, TradePhotoCategory.FOOTPRINT),
    )

    // Fill trade up to 11 total across 3 categories -> only 1 slot left globally for any category
    val elevenAcrossThree = buildList {
      addAll(threeInPreEntry)
      add(
        TradePhoto(
          id = "pre-4",
          tradeId = "trade-1",
          category = TradePhotoCategory.PRE_ENTRY,
          filePath = "/tmp/pre-4.jpg",
        ),
      )
      (1..4).forEach { i ->
        add(
          TradePhoto(
            id = "entry-$i",
            tradeId = "trade-1",
            category = TradePhotoCategory.ENTRY,
            filePath = "/tmp/entry-$i.jpg",
          ),
        )
      }
      (1..3).forEach { i ->
        add(
          TradePhoto(
            id = "exit-$i",
            tradeId = "trade-1",
            category = TradePhotoCategory.EXIT,
            filePath = "/tmp/exit-$i.jpg",
          ),
        )
      }
    }
    assertEquals(11, elevenAcrossThree.size)
    assertEquals(
      0,
      TradePhotoValidation.remainingSlotsForCategory(elevenAcrossThree, TradePhotoCategory.PRE_ENTRY),
    )
    assertEquals(
      1,
      TradePhotoValidation.remainingSlotsForCategory(elevenAcrossThree, TradePhotoCategory.EXIT),
    )
    assertEquals(
      1,
      TradePhotoValidation.remainingSlotsForCategory(elevenAcrossThree, TradePhotoCategory.FOOTPRINT),
    )

    val twelvePhotos = elevenAcrossThree + TradePhoto(
      id = "ref-1",
      tradeId = "trade-1",
      category = TradePhotoCategory.REFERENCE,
      filePath = "/tmp/ref-1.jpg",
    )
    assertEquals(MAX_TRADE_PHOTOS_PER_TRADE, twelvePhotos.size)
    TradePhotoCategory.entries.forEach { cat ->
      assertEquals(0, TradePhotoValidation.remainingSlotsForCategory(twelvePhotos, cat))
    }
  }

  @Test
  fun tradeDraftJsonAdapter_roundTripsPhotosList() {
    val draft = TradeDraftDto(
      editingTradeId = "trade-abc",
      tradeDateMillis = 1_700_000_000_000L,
      instrument = "XAUUSD",
      photos = listOf(
        TradePhotoDraftDto(
          id = "photo-1",
          tradeId = "trade-abc",
          category = TradePhotoCategory.FOOTPRINT.name,
          description = "Bid absorption at 2642.5",
          takenTimeMillis = 1_700_000_100_000L,
          filePath = "/data/user/0/com.example/files/trade_photos/photo-1.jpg",
          updatedAt = 1_700_000_200_000L,
        ),
        TradePhotoDraftDto(
          id = "photo-2",
          tradeId = "trade-abc",
          category = TradePhotoCategory.EXIT.name,
          description = null,
          takenTimeMillis = 1_700_000_300_000L,
          filePath = "/data/user/0/com.example/files/trade_photos/photo-2.jpg",
          updatedAt = 1_700_000_300_000L,
        ),
      ),
    )

    val json = TradeDraftJsonAdapter.toJson(draft)
    val decoded = TradeDraftJsonAdapter.fromJson(json)
    assertEquals(draft, decoded)
  }

  @Test
  fun remoteTradePhotoDtoAdapter_roundTripsAndSerializesNullDescriptionWithoutUserId() {
    val moshi = buildTradePhotosMoshi(Moshi.Builder().build())
    val adapter = moshi.adapter(RemoteTradePhotoDto::class.java)

    val dtoWithNullDesc = RemoteTradePhotoDto(
      id = "photo-123",
      trade_id = "trade-456",
      category = TradePhotoCategory.CVD_VP_DOM.name,
      description = null,
      taken_time_millis = 1_700_000_000_000L,
      file_path = "user-1/photo-123.jpg",
      updated_at = 1_700_000_500_000L,
      is_deleted = false,
    )

    val json = RemoteTradePhotoDtoJsonAdapter.toJson(dtoWithNullDesc)
    assertTrue(json.contains("\"description\":null"))
    assertFalse(json.contains("\"user_id\""))

    val parsed = adapter.fromJson(json)
    assertEquals(dtoWithNullDesc, parsed)
  }
}
