package com.example

import com.example.data.local.ObservationChoicesCodec
import com.example.model.ObservationKind
import com.example.model.ObservationSection
import com.example.model.ObservationSource
import com.example.model.ObservationValueType
import com.example.model.OrderFlowFieldCatalog
import com.example.model.OrderFlowInputValue
import com.example.model.StarterPack
import com.example.ui.OrderFlowDraftValue
import com.example.ui.TradeDraftDto
import com.example.ui.TradeDraftJsonAdapter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class OrderFlowLogicTest {

  @Test
  fun builtInFields_haveUniqueKeysAndProperObservationKinds() {
    val fields = OrderFlowFieldCatalog.builtInFields
    assertEquals(44, fields.size)

    val uniqueKeys = fields.map { it.key }.toSet()
    assertEquals(fields.size, uniqueKeys.size)
    assertTrue(uniqueKeys.all { it.isNotBlank() && !it.startsWith("custom_") })

    fields.forEach { field ->
      if (field.section == ObservationSection.INTERPRETATION) {
        assertEquals(ObservationKind.INTERPRETATION, field.kind)
      } else {
        assertEquals(ObservationKind.OBSERVED, field.kind)
      }
      if (field.valueType == ObservationValueType.CHOICE) {
        assertTrue("Choice field ${field.key} must have options", field.choices.isNotEmpty())
      }
    }
  }

  @Test
  fun starterPacks_haveExpectedCountsUniqueKeysAndNoCollisions() {
    val builtInKeys = OrderFlowFieldCatalog.builtInByKey.keys
    val cgDefs = OrderFlowFieldCatalog.starterPackDefs(StarterPack.COINGLASS, startingSortOrder = 0)
    val bmDefs = OrderFlowFieldCatalog.starterPackDefs(StarterPack.BOOKMAP, startingSortOrder = 20)

    assertEquals(11, cgDefs.size)
    assertEquals(9, bmDefs.size)

    assertTrue(cgDefs.all { it.key.startsWith(StarterPack.COINGLASS.keyPrefix) })
    assertTrue(bmDefs.all { it.key.startsWith(StarterPack.BOOKMAP.keyPrefix) })
    assertTrue((cgDefs + bmDefs).all {
      it.section == ObservationSection.LIQUIDITY && it.kind == ObservationKind.OBSERVED
    })

    val allKeys = cgDefs.map { it.key } + bmDefs.map { it.key }
    assertEquals(allKeys.size, allKeys.toSet().size)
    assertTrue(allKeys.none { it in builtInKeys })
  }

  @Test
  fun customFieldKey_matchesShortPrefixFormat() {
    val k1 = OrderFlowFieldCatalog.newCustomFieldKey()
    val k2 = OrderFlowFieldCatalog.newCustomFieldKey()

    assertNotEquals(k1, k2)
    assertTrue(k1.matches(Regex("^custom_[0-9a-f]{8}$")))
    assertTrue(k2.matches(Regex("^custom_[0-9a-f]{8}$")))
  }

  @Test
  fun suggestedFootprintDelta_computesAskMinusBidAndHandlesMissing() {
    val positive = OrderFlowFieldCatalog.suggestedFootprintDelta(bidRaw = "120.5", askRaw = "155.75")
    assertEquals(0, BigDecimal("35.25").compareTo(positive))

    val negative = OrderFlowFieldCatalog.suggestedFootprintDelta(bidRaw = "200", askRaw = "150")
    assertEquals(0, BigDecimal("-50").compareTo(negative))

    val zero = OrderFlowFieldCatalog.suggestedFootprintDelta(bidRaw = "100.00", askRaw = "100")
    assertEquals(0, BigDecimal.ZERO.compareTo(zero))

    assertNull(OrderFlowFieldCatalog.suggestedFootprintDelta(bidRaw = "", askRaw = "100"))
    assertNull(OrderFlowFieldCatalog.suggestedFootprintDelta(bidRaw = "100", askRaw = ""))
    assertNull(OrderFlowFieldCatalog.suggestedFootprintDelta(bidRaw = "-", askRaw = "100"))
  }

  @Test
  fun orderFlowInputValue_missingIsNeverZero() {
    assertTrue(OrderFlowInputValue(textValue = "").isEmptyFor(ObservationValueType.NUMBER))
    assertTrue(OrderFlowInputValue(textValue = "  ").isEmptyFor(ObservationValueType.NUMBER))
    assertTrue(OrderFlowInputValue(textValue = "-").isEmptyFor(ObservationValueType.NUMBER))
    assertTrue(OrderFlowInputValue(textValue = ".").isEmptyFor(ObservationValueType.NUMBER))
    assertFalse(OrderFlowInputValue(textValue = "0").isEmptyFor(ObservationValueType.NUMBER))
    assertFalse(OrderFlowInputValue(textValue = "-12.5").isEmptyFor(ObservationValueType.NUMBER))

    assertTrue(OrderFlowInputValue(textValue = "   ").isEmptyFor(ObservationValueType.TEXT))
    assertFalse(OrderFlowInputValue(textValue = "ok").isEmptyFor(ObservationValueType.TEXT))

    assertTrue(OrderFlowInputValue(textValue = "").isEmptyFor(ObservationValueType.CHOICE))
    assertFalse(OrderFlowInputValue(textValue = "Bullish").isEmptyFor(ObservationValueType.CHOICE))

    assertTrue(OrderFlowInputValue(boolValue = null).isEmptyFor(ObservationValueType.YES_NO))
    assertFalse(OrderFlowInputValue(boolValue = false).isEmptyFor(ObservationValueType.YES_NO))
    assertFalse(OrderFlowInputValue(boolValue = true).isEmptyFor(ObservationValueType.YES_NO))
  }

  @Test
  fun choicesCodec_andDraftAdapter_roundTripCleanly() {
    val choices = listOf("Low", "Medium", "High")
    val encoded = ObservationChoicesCodec.encode(choices)
    assertEquals(choices, ObservationChoicesCodec.decode(encoded))
    assertEquals(emptyList<String>(), ObservationChoicesCodec.decode(null))
    assertEquals(emptyList<String>(), ObservationChoicesCodec.decode("not json"))

    val draft = TradeDraftDto(
      tradeDateMillis = 1_700_000_000_000L,
      instrument = "NQ",
      orderFlowValues = mapOf(
        "footprint_bid_volume" to OrderFlowDraftValue(textValue = "450"),
        "footprint_absorption" to OrderFlowDraftValue(boolValue = true),
        "interp_order_flow_bias" to OrderFlowDraftValue(
          textValue = "Bullish",
          note = "manual note",
          source = ObservationSource.USER.name,
        ),
      ),
    )
    val json = TradeDraftJsonAdapter.toJson(draft)
    val restored = TradeDraftJsonAdapter.fromJson(json)
    assertEquals(draft, restored)
  }
}
