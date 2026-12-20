package com.example

import com.example.data.remote.RemoteTradePhotoDto
import com.example.data.remote.RemoteTradePhotoDtoJsonAdapter
import com.example.data.remote.buildTradePhotosMoshi
import com.example.model.AnnotationCodec
import com.example.model.AnnotationColor
import com.example.model.AnnotationGeometry
import com.example.model.AnnotationHistory
import com.example.model.AnnotationMark
import com.example.model.AnnotationPresets
import com.example.model.AnnotationType
import com.example.model.NormalizedPoint
import com.example.model.TradePhotoCategory
import com.squareup.moshi.Moshi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenshotAnnotationTest {

  private val moshi = buildTradePhotosMoshi(Moshi.Builder().build())
  private val adapter = moshi.adapter(RemoteTradePhotoDto::class.java)

  @Test
  fun codec_roundTripsAllMarkTypesAndClampsNormalizedCoordinates() {
    val marks = listOf(
      AnnotationMark(
        type = AnnotationType.HORIZONTAL_LINE,
        x1 = -0.2f,
        y1 = 0.42f,
        x2 = 1.4f,
        y2 = 0.42f,
        color = AnnotationColor.YELLOW,
        label = "POC",
        price = "64250",
      ),
      AnnotationMark(
        type = AnnotationType.VERTICAL_LINE,
        x1 = 0.5f,
        y1 = 0f,
        x2 = 0.5f,
        y2 = 1f,
        color = AnnotationColor.WHITE,
        label = "Delta flip",
      ),
      AnnotationMark(
        type = AnnotationType.TRENDLINE,
        x1 = 0.1f,
        y1 = 0.8f,
        x2 = 0.9f,
        y2 = 0.2f,
        color = AnnotationColor.YELLOW,
        label = "Divergence",
      ),
      AnnotationMark(
        type = AnnotationType.RECTANGLE,
        x1 = 0.2f,
        y1 = 0.3f,
        x2 = 0.4f,
        y2 = 0.6f,
        color = AnnotationColor.GREEN,
        label = "Absorption",
      ),
      AnnotationMark(
        type = AnnotationType.ARROW,
        x1 = 0.3f,
        y1 = 0.7f,
        x2 = 0.6f,
        y2 = 0.4f,
        color = AnnotationColor.RED,
        label = "Exhaustion",
      ),
      AnnotationMark(
        type = AnnotationType.TEXT,
        x1 = 0.5f,
        y1 = 0.5f,
        text = "Watch bid refill",
        color = AnnotationColor.WHITE,
      ),
      AnnotationMark(
        type = AnnotationType.MARKER,
        x1 = 0.25f,
        y1 = 0.75f,
        color = AnnotationColor.RED,
      ),
      AnnotationMark(
        type = AnnotationType.FREEHAND,
        x1 = 0.1f,
        y1 = 0.1f,
        x2 = 0.3f,
        y2 = 0.3f,
        color = AnnotationColor.GREEN,
        points = listOf(
          NormalizedPoint(-0.5f, 0.1f),
          NormalizedPoint(0.2f, 0.2f),
          NormalizedPoint(1.5f, 0.3f),
        ),
      ),
    )

    val json = AnnotationCodec.encode(marks)
    assertTrue(json.startsWith("["))
    val decoded = AnnotationCodec.decode(json)
    assertEquals(marks.size, decoded.size)

    // Coordinates clamped into 0..1
    assertEquals(0f, decoded[0].x1, 1e-5f)
    assertEquals(1f, decoded[0].x2, 1e-5f)
    assertEquals("POC", decoded[0].label)
    assertEquals("64250", decoded[0].price)
    assertEquals(AnnotationColor.YELLOW, decoded[0].color)

    assertEquals("Watch bid refill", decoded[5].text)

    val freehand = decoded[7]
    assertEquals(3, freehand.points.size)
    assertEquals(0f, freehand.points[0].x, 1e-5f)
    assertEquals(1f, freehand.points[2].x, 1e-5f)
  }

  @Test
  fun codec_handlesNullEmptyAndMalformedInputsSafely() {
    assertEquals(emptyList<AnnotationMark>(), AnnotationCodec.decode(null))
    assertEquals(emptyList<AnnotationMark>(), AnnotationCodec.decode(""))
    assertEquals(emptyList<AnnotationMark>(), AnnotationCodec.decode("[]"))
    assertEquals(emptyList<AnnotationMark>(), AnnotationCodec.decode("not json"))
    assertEquals(emptyList<AnnotationMark>(), AnnotationCodec.decode("{}"))
    assertEquals("[]", AnnotationCodec.encode(emptyList()))
    assertFalse(AnnotationCodec.hasAnnotations("[]"))
  }

  @Test
  fun remoteDtoAdapter_alwaysEncodesAnnotationsAsJsonArrayAndDecodesVariants() {
    val emptyDto = RemoteTradePhotoDto(
      id = "p1",
      trade_id = "t1",
      category = TradePhotoCategory.VOLUME_PROFILE.name,
      taken_time_millis = 1_700_000_000_000L,
      file_path = "/tmp/p1.jpg",
      updated_at = 1_700_000_000_100L,
      annotations = "",
    )
    val emptyJson = adapter.toJson(emptyDto)
    assertTrue("Empty annotations must serialize as JSON array, got: $emptyJson", emptyJson.contains("\"annotations\":[]"))
    assertFalse("Must never serialize annotations as null", emptyJson.contains("\"annotations\":null"))

    val markJson = AnnotationCodec.encode(
      listOf(
        AnnotationMark(
          type = AnnotationType.HORIZONTAL_LINE,
          x1 = 0f,
          y1 = 0.5f,
          x2 = 1f,
          y2 = 0.5f,
          color = AnnotationColor.RED,
          label = "VAH",
          price = "65000",
        ),
      ),
    )
    val withMark = emptyDto.copy(annotations = markJson)
    val serialized = adapter.toJson(withMark)
    assertTrue("Annotations must be raw JSON array, not stringified: $serialized", serialized.contains("\"annotations\":[{"))
    assertFalse("Annotations must not be quoted string: $serialized", serialized.contains("\"annotations\":\"["))

    val roundTripped = adapter.fromJson(serialized)!!
    val decoded = AnnotationCodec.decode(roundTripped.annotations)
    assertEquals(1, decoded.size)
    assertEquals("VAH", decoded[0].label)
    assertEquals("65000", decoded[0].price)

    // Null from server -> "[]"
    val nullAnnotationsJson = """
      {"id":"p2","trade_id":"t1","category":"ENTRY","taken_time_millis":1,"file_path":"/a.jpg","updated_at":2,"annotations":null}
    """.trimIndent()
    assertEquals("[]", adapter.fromJson(nullAnnotationsJson)!!.annotations)

    // Stringified array from server -> normalized JSON array
    val escaped = markJson.replace("\"", "\\\"")
    val stringAnnotationsJson = """
      {"id":"p3","trade_id":"t1","category":"ENTRY","taken_time_millis":1,"file_path":"/a.jpg","updated_at":2,"annotations":"$escaped"}
    """.trimIndent()
    val fromString = AnnotationCodec.decode(adapter.fromJson(stringAnnotationsJson)!!.annotations)
    assertEquals(1, fromString.size)
    assertEquals("VAH", fromString[0].label)
  }

  @Test
  fun geometry_hitTestingFindsTopmostMarkAcrossTypes() {
    val hline = AnnotationMark(AnnotationType.HORIZONTAL_LINE, 0f, 0.2f, 1f, 0.2f)
    val vline = AnnotationMark(AnnotationType.VERTICAL_LINE, 0.8f, 0f, 0.8f, 1f)
    val trend = AnnotationMark(AnnotationType.TRENDLINE, 0.1f, 0.1f, 0.5f, 0.5f)
    val rect = AnnotationMark(AnnotationType.RECTANGLE, 0.2f, 0.6f, 0.6f, 0.9f)
    val marker = AnnotationMark(AnnotationType.MARKER, 0.7f, 0.7f)
    val text = AnnotationMark(AnnotationType.TEXT, 0.3f, 0.3f, text = "Note")
    val freehand = AnnotationMark(
      AnnotationType.FREEHAND,
      0.05f,
      0.85f,
      0.25f,
      0.85f,
      points = listOf(NormalizedPoint(0.05f, 0.85f), NormalizedPoint(0.25f, 0.85f)),
    )

    val list = listOf(hline, vline, trend, rect, marker, text, freehand)
    assertEquals(0, AnnotationGeometry.findHitIndex(list, 0.4f, 0.21f))
    assertEquals(1, AnnotationGeometry.findHitIndex(list, 0.79f, 0.5f))
    assertEquals(2, AnnotationGeometry.findHitIndex(list, 0.4f, 0.4f))
    assertEquals(3, AnnotationGeometry.findHitIndex(list, 0.4f, 0.61f)) // rect top edge
    assertEquals(4, AnnotationGeometry.findHitIndex(list, 0.71f, 0.71f))
    assertEquals(5, AnnotationGeometry.findHitIndex(list, 0.31f, 0.31f))
    assertEquals(6, AnnotationGeometry.findHitIndex(list, 0.15f, 0.86f))
    assertEquals(-1, AnnotationGeometry.findHitIndex(list, 0.95f, 0.05f))

    // Overlap returns topmost (last) index
    val overlap = listOf(hline, AnnotationMark(AnnotationType.HORIZONTAL_LINE, 0f, 0.2f, 1f, 0.2f, label = "Top"))
    assertEquals(1, AnnotationGeometry.findHitIndex(overlap, 0.5f, 0.2f))
  }

  @Test
  fun history_supportsUndoRedoAndClearsRedoOnNewPush() {
    val m1 = AnnotationMark(AnnotationType.HORIZONTAL_LINE, 0f, 0.2f, 1f, 0.2f, label = "POC")
    val m2 = AnnotationMark(AnnotationType.HORIZONTAL_LINE, 0f, 0.4f, 1f, 0.4f, label = "VAH")
    val m3 = AnnotationMark(AnnotationType.HORIZONTAL_LINE, 0f, 0.6f, 1f, 0.6f, label = "VAL")

    var history = AnnotationHistory()
    assertFalse(history.canUndo)
    assertFalse(history.canRedo)

    history = history.push(listOf(m1)).push(listOf(m1, m2))
    assertEquals(2, history.current.size)
    assertTrue(history.canUndo)

    history = history.undo()
    assertEquals(listOf(m1), history.current)
    assertTrue(history.canRedo)

    history = history.redo()
    assertEquals(listOf(m1, m2), history.current)
    assertFalse(history.canRedo)

    history = history.undo().push(listOf(m1, m3))
    assertEquals(listOf(m1, m3), history.current)
    assertFalse(history.canRedo)
  }

  @Test
  fun presets_matchRequiredCategoriesAndVpMappingsAndBeforeAfterSupport() {
    val vp = AnnotationPresets.forCategory(TradePhotoCategory.VOLUME_PROFILE)
    assertEquals(listOf("POC", "VAH", "VAL", "HVN", "LVN", "Naked POC"), vp.map { it.label })
    assertEquals(AnnotationPresets.VP_POC_KEY, vp.first { it.label == "POC" }.vpFieldKey)
    assertEquals(AnnotationPresets.VP_VAH_KEY, vp.first { it.label == "VAH" }.vpFieldKey)
    assertEquals(AnnotationPresets.VP_VAL_KEY, vp.first { it.label == "VAL" }.vpFieldKey)
    assertEquals(AnnotationPresets.VP_NAKED_POC_KEY, vp.first { it.label == "Naked POC" }.vpFieldKey)

    val fp = AnnotationPresets.forCategory(TradePhotoCategory.FOOTPRINT)
    assertEquals(listOf("Stacked imbalance", "Absorption", "Exhaustion", "Unfinished auction"), fp.map { it.label })
    assertEquals(AnnotationType.RECTANGLE, fp.first { it.label == "Stacked imbalance" }.type)
    assertEquals(AnnotationType.RECTANGLE, fp.first { it.label == "Absorption" }.type)
    assertEquals(AnnotationType.ARROW, fp.first { it.label == "Exhaustion" }.type)

    val cvd = AnnotationPresets.forCategory(TradePhotoCategory.CVD)
    assertEquals(listOf("Divergence", "Delta flip"), cvd.map { it.label })
    assertEquals(AnnotationType.TRENDLINE, cvd.first { it.label == "Divergence" }.type)
    assertEquals(AnnotationType.VERTICAL_LINE, cvd.first { it.label == "Delta flip" }.type)
    assertEquals(cvd, AnnotationPresets.forCategory(TradePhotoCategory.DELTA))

    val liqLabels = listOf("Bid wall", "Ask wall", "Liquidity zone", "Sweep", "Absorption")
    assertEquals(liqLabels, AnnotationPresets.forCategory(TradePhotoCategory.DOM).map { it.label })
    assertEquals(liqLabels, AnnotationPresets.forCategory(TradePhotoCategory.BOOKMAP).map { it.label })
    assertEquals(liqLabels, AnnotationPresets.forCategory(TradePhotoCategory.LIQUIDITY_HEATMAP).map { it.label })

    val execLabels = listOf("Entry", "Exit", "Stop loss", "Take profit", "Note")
    for (cat in listOf(
      TradePhotoCategory.ENTRY,
      TradePhotoCategory.EXIT,
      TradePhotoCategory.PRE_ENTRY,
      TradePhotoCategory.BEFORE_AFTER,
      TradePhotoCategory.REFERENCE,
    )) {
      assertEquals(execLabels, AnnotationPresets.forCategory(cat).map { it.label })
    }

    assertTrue(AnnotationPresets.supportsBeforeAfter(TradePhotoCategory.BEFORE_AFTER))
    assertTrue(AnnotationPresets.supportsBeforeAfter(TradePhotoCategory.EXIT))
    assertFalse(AnnotationPresets.supportsBeforeAfter(TradePhotoCategory.FOOTPRINT))
    assertFalse(AnnotationPresets.supportsBeforeAfter(TradePhotoCategory.VOLUME_PROFILE))
  }
}
