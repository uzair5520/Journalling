package com.example.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.example.R
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter
import okio.Buffer
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Drawing tools supported in the non-destructive screenshot annotator.
 * Note: UNDO, REDO, and ERASER are viewer actions rather than persisted mark types.
 */
enum class AnnotationType(val wire: String) {
  HORIZONTAL_LINE("horizontal_line"),
  VERTICAL_LINE("vertical_line"),
  TRENDLINE("trendline"),
  RECTANGLE("rectangle"),
  ARROW("arrow"),
  TEXT("text"),
  FREEHAND("freehand"),
  MARKER("marker"),
  ;

  companion object {
    fun fromWire(raw: String?): AnnotationType? {
      val normalized = raw?.trim()?.lowercase()?.replace('-', '_') ?: return null
      return when (normalized) {
        "horizontal_line", "hline", "horizontal" -> HORIZONTAL_LINE
        "vertical_line", "vline", "vertical" -> VERTICAL_LINE
        "trendline", "line" -> TRENDLINE
        "rectangle", "rect", "box" -> RECTANGLE
        "arrow" -> ARROW
        "text", "note" -> TEXT
        "freehand", "draw", "pen" -> FREEHAND
        "marker", "dot", "pin" -> MARKER
        else -> null
      }
    }
  }
}

enum class AnnotationColor(
  val wire: String,
  val argb: Int,
  @StringRes val labelRes: Int,
) {
  GREEN("green", 0xFF22C55E.toInt(), R.string.annotation_color_green),
  RED("red", 0xFFEF4444.toInt(), R.string.annotation_color_red),
  YELLOW("yellow", 0xFFEAB308.toInt(), R.string.annotation_color_yellow),
  WHITE("white", 0xFFFFFFFF.toInt(), R.string.annotation_color_white),
  ;

  companion object {
    fun fromWire(raw: String?): AnnotationColor {
      val normalized = raw?.trim()?.lowercase() ?: return YELLOW
      return when (normalized) {
        "green", "#22c55e", "#16a34a", "#00ff00" -> GREEN
        "red", "#ef4444", "#dc2626", "#ff0000" -> RED
        "yellow", "#eab308", "#facc15", "#ffff00" -> YELLOW
        "white", "#ffffff", "#fff" -> WHITE
        else -> YELLOW
      }
    }
  }
}

@Immutable
data class NormalizedPoint(
  val x: Float,
  val y: Float,
) {
  fun clamped(): NormalizedPoint = NormalizedPoint(
    x = x.coerceIn(0f, 1f),
    y = y.coerceIn(0f, 1f),
  )
}

/**
 * Single non-destructive mark stored in trade_photos.annotations JSON array.
 * Coordinates are normalized to 0..1 relative to the original image width and height.
 */
@Immutable
data class AnnotationMark(
  val type: AnnotationType,
  val x1: Float,
  val y1: Float,
  val x2: Float = x1,
  val y2: Float = y1,
  val text: String? = null,
  val color: AnnotationColor = AnnotationColor.YELLOW,
  val label: String? = null,
  val price: String? = null,
  val points: List<NormalizedPoint> = emptyList(),
) {
  fun normalized(): AnnotationMark = copy(
    x1 = x1.coerceIn(0f, 1f),
    y1 = y1.coerceIn(0f, 1f),
    x2 = x2.coerceIn(0f, 1f),
    y2 = y2.coerceIn(0f, 1f),
    text = text?.trim()?.ifEmpty { null },
    label = label?.trim()?.ifEmpty { null },
    price = price?.trim()?.ifEmpty { null },
    points = points.map { it.clamped() },
  )

  fun displayTag(): String? {
    val parts = buildList {
      label?.trim()?.takeIf(String::isNotEmpty)?.let(this::add)
      price?.trim()?.takeIf(String::isNotEmpty)?.let(this::add)
      if (isEmpty()) {
        text?.trim()?.takeIf(String::isNotEmpty)?.let(this::add)
      }
    }
    return parts.joinToString(" · ").ifEmpty { null }
  }
}

/**
 * Preset labeled annotation available as chips above the toolbar for each screenshot category.
 */
@Immutable
data class AnnotationPreset(
  val id: String,
  val label: String,
  val type: AnnotationType,
  val defaultColor: AnnotationColor,
  val vpFieldKey: String? = null,
  val asksForText: Boolean = false,
  val asksForPrice: Boolean = true,
)

object AnnotationPresets {
  const val VP_POC_KEY = "vp_poc"
  const val VP_VAH_KEY = "vp_vah"
  const val VP_VAL_KEY = "vp_val"
  const val VP_NAKED_POC_KEY = "vp_naked_poc"

  private val VOLUME_PROFILE_PRESETS = listOf(
    AnnotationPreset("vp_poc", "POC", AnnotationType.HORIZONTAL_LINE, AnnotationColor.YELLOW, vpFieldKey = VP_POC_KEY),
    AnnotationPreset("vp_vah", "VAH", AnnotationType.HORIZONTAL_LINE, AnnotationColor.RED, vpFieldKey = VP_VAH_KEY),
    AnnotationPreset("vp_val", "VAL", AnnotationType.HORIZONTAL_LINE, AnnotationColor.GREEN, vpFieldKey = VP_VAL_KEY),
    AnnotationPreset("vp_hvn", "HVN", AnnotationType.HORIZONTAL_LINE, AnnotationColor.WHITE),
    AnnotationPreset("vp_lvn", "LVN", AnnotationType.HORIZONTAL_LINE, AnnotationColor.WHITE),
    AnnotationPreset("vp_naked_poc", "Naked POC", AnnotationType.HORIZONTAL_LINE, AnnotationColor.YELLOW, vpFieldKey = VP_NAKED_POC_KEY),
  )

  private val FOOTPRINT_PRESETS = listOf(
    AnnotationPreset("fp_stacked_imbalance", "Stacked imbalance", AnnotationType.RECTANGLE, AnnotationColor.YELLOW),
    AnnotationPreset("fp_absorption", "Absorption", AnnotationType.RECTANGLE, AnnotationColor.GREEN),
    AnnotationPreset("fp_exhaustion", "Exhaustion", AnnotationType.ARROW, AnnotationColor.RED),
    AnnotationPreset("fp_unfinished_auction", "Unfinished auction", AnnotationType.HORIZONTAL_LINE, AnnotationColor.WHITE),
  )

  private val CVD_DELTA_PRESETS = listOf(
    AnnotationPreset("cvd_divergence", "Divergence", AnnotationType.TRENDLINE, AnnotationColor.YELLOW),
    AnnotationPreset("cvd_delta_flip", "Delta flip", AnnotationType.VERTICAL_LINE, AnnotationColor.WHITE),
  )

  private val LIQUIDITY_BOOKMAP_PRESETS = listOf(
    AnnotationPreset("liq_bid_wall", "Bid wall", AnnotationType.HORIZONTAL_LINE, AnnotationColor.GREEN),
    AnnotationPreset("liq_ask_wall", "Ask wall", AnnotationType.HORIZONTAL_LINE, AnnotationColor.RED),
    AnnotationPreset("liq_zone", "Liquidity zone", AnnotationType.RECTANGLE, AnnotationColor.YELLOW),
    AnnotationPreset("liq_sweep", "Sweep", AnnotationType.ARROW, AnnotationColor.YELLOW),
    AnnotationPreset("liq_absorption", "Absorption", AnnotationType.HORIZONTAL_LINE, AnnotationColor.WHITE),
  )

  private val TRADE_EXECUTION_PRESETS = listOf(
    AnnotationPreset("tr_entry", "Entry", AnnotationType.HORIZONTAL_LINE, AnnotationColor.GREEN),
    AnnotationPreset("tr_exit", "Exit", AnnotationType.HORIZONTAL_LINE, AnnotationColor.WHITE),
    AnnotationPreset("tr_sl", "Stop loss", AnnotationType.HORIZONTAL_LINE, AnnotationColor.RED),
    AnnotationPreset("tr_tp", "Take profit", AnnotationType.HORIZONTAL_LINE, AnnotationColor.GREEN),
    AnnotationPreset("tr_note", "Note", AnnotationType.TEXT, AnnotationColor.YELLOW, asksForText = true, asksForPrice = false),
  )

  fun forCategory(category: TradePhotoCategory): List<AnnotationPreset> = when (category) {
    TradePhotoCategory.VOLUME_PROFILE -> VOLUME_PROFILE_PRESETS
    TradePhotoCategory.FOOTPRINT -> FOOTPRINT_PRESETS
    TradePhotoCategory.CVD, TradePhotoCategory.DELTA -> CVD_DELTA_PRESETS
    TradePhotoCategory.DOM,
    TradePhotoCategory.BOOKMAP,
    TradePhotoCategory.LIQUIDITY_HEATMAP,
    -> LIQUIDITY_BOOKMAP_PRESETS
    TradePhotoCategory.ENTRY,
    TradePhotoCategory.EXIT,
    TradePhotoCategory.PRE_ENTRY,
    TradePhotoCategory.BEFORE_AFTER,
    TradePhotoCategory.REFERENCE,
    -> TRADE_EXECUTION_PRESETS
    else -> emptyList()
  }

  /**
   * Returns true if the given category supports the side-by-side Before and After viewer.
   */
  fun supportsBeforeAfter(category: TradePhotoCategory): Boolean =
    category == TradePhotoCategory.BEFORE_AFTER || category == TradePhotoCategory.EXIT
}

object AnnotationCodec {
  const val EMPTY_JSON = "[]"

  private val markOptions = JsonReader.Options.of(
    "type",
    "x1",
    "y1",
    "x2",
    "y2",
    "text",
    "color",
    "label",
    "price",
    "points",
  )

  private val pointOptions = JsonReader.Options.of("x", "y")

  fun decode(json: String?): List<AnnotationMark> {
    val trimmed = json?.trim().orEmpty()
    if (trimmed.isEmpty() || trimmed == EMPTY_JSON) return emptyList()
    return runCatching {
      JsonReader.of(Buffer().writeUtf8(trimmed)).use { reader ->
        reader.isLenient = true
        if (reader.peek() != JsonReader.Token.BEGIN_ARRAY) return emptyList()
        val out = mutableListOf<AnnotationMark>()
        reader.beginArray()
        while (reader.hasNext()) {
          if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
            reader.readMark()?.let(out::add)
          } else {
            reader.skipValue()
          }
        }
        reader.endArray()
        out
      }
    }.getOrDefault(emptyList())
  }

  fun encode(marks: List<AnnotationMark>): String {
    if (marks.isEmpty()) return EMPTY_JSON
    val buffer = Buffer()
    JsonWriter.of(buffer).use { writer ->
      writer.serializeNulls = true
      writer.beginArray()
      for (mark in marks) {
        writer.writeMark(mark)
      }
      writer.endArray()
    }
    return buffer.readUtf8()
  }

  fun hasAnnotations(json: String?): Boolean = decode(json).isNotEmpty()

  fun normalizeJson(json: String?): String = encode(decode(json))

  private fun JsonWriter.writeMark(raw: AnnotationMark) {
    val mark = raw.normalized()
    beginObject()
    name("type").value(mark.type.wire)
    name("x1").value(mark.x1.toDouble())
    name("y1").value(mark.y1.toDouble())
    name("x2").value(mark.x2.toDouble())
    name("y2").value(mark.y2.toDouble())
    name("text").value(mark.text)
    name("color").value(mark.color.wire)
    name("label").value(mark.label)
    name("price").value(mark.price)
    if (mark.type == AnnotationType.FREEHAND && mark.points.isNotEmpty()) {
      name("points")
      beginArray()
      for (pt in mark.points) {
        beginObject()
        name("x").value(pt.x.toDouble())
        name("y").value(pt.y.toDouble())
        endObject()
      }
      endArray()
    }
    endObject()
  }

  private fun JsonReader.readMark(): AnnotationMark? {
    var typeRaw: String? = null
    var x1: Float? = null
    var y1: Float? = null
    var x2: Float? = null
    var y2: Float? = null
    var text: String? = null
    var colorRaw: String? = null
    var label: String? = null
    var price: String? = null
    var points: List<NormalizedPoint> = emptyList()

    beginObject()
    while (hasNext()) {
      when (selectName(markOptions)) {
        0 -> typeRaw = readNullableString()
        1 -> x1 = readNullableDouble()?.toFloat()
        2 -> y1 = readNullableDouble()?.toFloat()
        3 -> x2 = readNullableDouble()?.toFloat()
        4 -> y2 = readNullableDouble()?.toFloat()
        5 -> text = readNullableString()
        6 -> colorRaw = readNullableString()
        7 -> label = readNullableString()
        8 -> price = readNullableString()
        9 -> points = readPointList()
        else -> {
          skipName()
          skipValue()
        }
      }
    }
    endObject()

    val type = AnnotationType.fromWire(typeRaw) ?: return null
    val startX = x1 ?: return null
    val startY = y1 ?: return null
    return AnnotationMark(
      type = type,
      x1 = startX,
      y1 = startY,
      x2 = x2 ?: startX,
      y2 = y2 ?: startY,
      text = text,
      color = AnnotationColor.fromWire(colorRaw),
      label = label,
      price = price,
      points = points,
    ).normalized()
  }

  private fun JsonReader.readPointList(): List<NormalizedPoint> {
    if (peek() != JsonReader.Token.BEGIN_ARRAY) {
      skipValue()
      return emptyList()
    }
    val out = mutableListOf<NormalizedPoint>()
    beginArray()
    while (hasNext()) {
      if (peek() == JsonReader.Token.BEGIN_OBJECT) {
        var px: Float? = null
        var py: Float? = null
        beginObject()
        while (hasNext()) {
          when (selectName(pointOptions)) {
            0 -> px = readNullableDouble()?.toFloat()
            1 -> py = readNullableDouble()?.toFloat()
            else -> {
              skipName()
              skipValue()
            }
          }
        }
        endObject()
        if (px != null && py != null) {
          out += NormalizedPoint(px, py).clamped()
        }
      } else {
        skipValue()
      }
    }
    endArray()
    return out
  }

  private fun JsonReader.readNullableString(): String? = when (peek()) {
    JsonReader.Token.NULL -> nextNull()
    JsonReader.Token.STRING, JsonReader.Token.NUMBER, JsonReader.Token.BOOLEAN ->
      nextString().trim().ifEmpty { null }
    else -> {
      skipValue()
      null
    }
  }

  private fun JsonReader.readNullableDouble(): Double? = when (peek()) {
    JsonReader.Token.NULL -> nextNull()
    JsonReader.Token.NUMBER, JsonReader.Token.STRING ->
      runCatching { nextString().trim().toDouble() }.getOrNull()?.takeIf { it.isFinite() }
    else -> {
      skipValue()
      null
    }
  }
}

/**
 * Pure normalized-space hit-testing and undo/redo helpers for screenshot annotations.
 */
object AnnotationGeometry {
  const val DEFAULT_ERASER_RADIUS_NORM = 0.045f

  /**
   * Returns the index of the topmost mark within [tolerance] (normalized 0..1 coordinates)
   * of ([px], [py]), or -1 if none matches.
   */
  fun findHitIndex(
    marks: List<AnnotationMark>,
    px: Float,
    py: Float,
    tolerance: Float = DEFAULT_ERASER_RADIUS_NORM,
  ): Int {
    for (index in marks.indices.reversed()) {
      if (isHit(marks[index], px, py, tolerance)) {
        return index
      }
    }
    return -1
  }

  fun isHit(
    mark: AnnotationMark,
    px: Float,
    py: Float,
    tolerance: Float = DEFAULT_ERASER_RADIUS_NORM,
  ): Boolean = when (mark.type) {
    AnnotationType.HORIZONTAL_LINE -> abs(py - mark.y1) <= tolerance
    AnnotationType.VERTICAL_LINE -> abs(px - mark.x1) <= tolerance
    AnnotationType.TRENDLINE, AnnotationType.ARROW ->
      distanceToSegment(px, py, mark.x1, mark.y1, mark.x2, mark.y2) <= tolerance
    AnnotationType.RECTANGLE -> {
      val minX = minOf(mark.x1, mark.x2)
      val maxX = maxOf(mark.x1, mark.x2)
      val minY = minOf(mark.y1, mark.y2)
      val maxY = maxOf(mark.y1, mark.y2)
      val nearLeftOrRight = (abs(px - minX) <= tolerance || abs(px - maxX) <= tolerance) &&
        py in (minY - tolerance)..(maxY + tolerance)
      val nearTopOrBottom = (abs(py - minY) <= tolerance || abs(py - maxY) <= tolerance) &&
        px in (minX - tolerance)..(maxX + tolerance)
      nearLeftOrRight || nearTopOrBottom
    }
    AnnotationType.MARKER, AnnotationType.TEXT ->
      hypot((px - mark.x1).toDouble(), (py - mark.y1).toDouble()) <= tolerance * 1.4
    AnnotationType.FREEHAND -> {
      if (mark.points.isEmpty()) {
        hypot((px - mark.x1).toDouble(), (py - mark.y1).toDouble()) <= tolerance
      } else if (mark.points.size == 1) {
        hypot((px - mark.points[0].x).toDouble(), (py - mark.points[0].y).toDouble()) <= tolerance
      } else {
        var hit = false
        for (i in 0 until mark.points.lastIndex) {
          val a = mark.points[i]
          val b = mark.points[i + 1]
          if (distanceToSegment(px, py, a.x, a.y, b.x, b.y) <= tolerance) {
            hit = true
            break
          }
        }
        hit
      }
    }
  }

  private fun distanceToSegment(
    px: Float,
    py: Float,
    x1: Float,
    y1: Float,
    x2: Float,
    y2: Float,
  ): Float {
    val dx = x2 - x1
    val dy = y2 - y1
    val lenSq = dx * dx + dy * dy
    if (lenSq <= 1e-8f) {
      return hypot((px - x1).toDouble(), (py - y1).toDouble()).toFloat()
    }
    val t = (((px - x1) * dx + (py - y1) * dy) / lenSq).coerceIn(0f, 1f)
    val projX = x1 + t * dx
    val projY = y1 + t * dy
    return hypot((px - projX).toDouble(), (py - projY).toDouble()).toFloat()
  }
}

/**
 * Simple immutable history stack for undo/redo in the annotation editor.
 */
data class AnnotationHistory(
  val past: List<List<AnnotationMark>> = emptyList(),
  val current: List<AnnotationMark> = emptyList(),
  val future: List<List<AnnotationMark>> = emptyList(),
) {
  val canUndo: Boolean get() = past.isNotEmpty()
  val canRedo: Boolean get() = future.isNotEmpty()

  fun push(next: List<AnnotationMark>): AnnotationHistory {
    if (next == current) return this
    return AnnotationHistory(
      past = (past + listOf(current)).takeLast(40),
      current = next,
      future = emptyList(),
    )
  }

  fun undo(): AnnotationHistory {
    if (past.isEmpty()) return this
    val previous = past.last()
    return AnnotationHistory(
      past = past.dropLast(1),
      current = previous,
      future = listOf(current) + future,
    )
  }

  fun redo(): AnnotationHistory {
    if (future.isEmpty()) return this
    val next = future.first()
    return AnnotationHistory(
      past = past + listOf(current),
      current = next,
      future = future.drop(1),
    )
  }
}
