package com.example.data.remote

import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.JsonClass
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter
import com.squareup.moshi.Moshi
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

@JsonClass(generateAdapter = true)
data class ChartAutofillImageDto(
  val mimeType: String = "image/jpeg",
  val data: String,
)

@JsonClass(generateAdapter = true)
data class ChartAutofillRequestDto(
  val kind: String = "FOOTPRINT",
  val timeframe: String = "5m",
  val images: List<ChartAutofillImageDto>,
)

data class AutofillCandleDto(
  val time_hhmm: String? = null,
  val volume: String? = null,
  val delta: String? = null,
  val delta_pct: String? = null,
  val max_delta: String? = null,
  val min_delta: String? = null,
  val trades: String? = null,
  val avg_size: String? = null,
  val buy_sell_ratio: String? = null,
  val exhaustion: String? = null,
  val overlap_checked: Boolean? = null,
  val conflict: Boolean = false,
  val conflict_fields: List<String> = emptyList(),
  val conflict_detail: String? = null,
  val null_count: Int? = null,
  val needs_review: Boolean = false,
)

data class AutofillChartDto(
  val symbol: String? = null,
  val scope: String? = null,
  val timeframe: String? = null,
)

data class AutofillCvdShownDto(
  val image: String? = null,
  val value: String? = null,
)

data class AutofillConflictDto(
  val time_hhmm: String? = null,
  val field: String? = null,
  val message: String? = null,
)

data class ChartAutofillResponseDto(
  val candles: List<AutofillCandleDto> = emptyList(),
  val naked_pocs: List<String> = emptyList(),
  val chart: AutofillChartDto? = null,
  val cvd_shown: List<AutofillCvdShownDto> = emptyList(),
  val conflicts: List<AutofillConflictDto> = emptyList(),
  val warnings: List<String> = emptyList(),
  val error: String? = null,
)

interface SupabaseChartAutofillApi {
  @POST("functions/v1/chart-autofill")
  suspend fun autofillChart(
    @Header("apikey") apiKey: String,
    @Header("Authorization") authorization: String,
    @Body request: ChartAutofillRequestDto,
  ): Response<ChartAutofillResponseDto>
}

fun buildChartAutofillMoshi(base: Moshi): Moshi =
  base.newBuilder()
    .add(ChartAutofillResponseDto::class.java, ChartAutofillResponseDtoJsonAdapter.nullSafe())
    .build()

object ChartAutofillResponseDtoJsonAdapter : JsonAdapter<ChartAutofillResponseDto>() {
  private val rootOptions = JsonReader.Options.of(
    "candles",
    "naked_pocs",
    "chart",
    "cvd_shown",
    "conflicts",
    "warnings",
    "error",
  )

  private val candleOptions = JsonReader.Options.of(
    "time_hhmm",
    "volume",
    "delta",
    "delta_pct",
    "max_delta",
    "min_delta",
    "trades",
    "avg_size",
    "buy_sell_ratio",
    "exhaustion",
    "overlap_checked",
    "conflict",
    "conflict_fields",
    "null_count",
    "needs_review",
    "conflict_detail",
  )

  private val chartOptions = JsonReader.Options.of(
    "symbol",
    "scope",
    "timeframe",
  )

  private val cvdShownOptions = JsonReader.Options.of(
    "image",
    "value",
  )

  private val conflictOptions = JsonReader.Options.of(
    "time_hhmm",
    "time",
    "field",
    "fields",
    "message",
    "reason",
    "detail",
  )

  override fun fromJson(reader: JsonReader): ChartAutofillResponseDto {
    var candles = emptyList<AutofillCandleDto>()
    var nakedPocs = emptyList<String>()
    var chart: AutofillChartDto? = null
    var cvdShown = emptyList<AutofillCvdShownDto>()
    var conflicts = emptyList<AutofillConflictDto>()
    var warnings = emptyList<String>()
    var error: String? = null

    if (reader.peek() != JsonReader.Token.BEGIN_OBJECT) {
      reader.skipValue()
      return ChartAutofillResponseDto()
    }

    reader.beginObject()
    while (reader.hasNext()) {
      when (reader.selectName(rootOptions)) {
        0 -> candles = readCandlesArray(reader)
        1 -> nakedPocs = readFlexibleStringArray(reader)
        2 -> chart = readChartObject(reader)
        3 -> cvdShown = readCvdShownArray(reader)
        4 -> conflicts = readConflictsArray(reader)
        5 -> warnings = readFlexibleStringArray(reader)
        6 -> error = reader.readFlexibleString()
        else -> {
          reader.skipName()
          reader.skipValue()
        }
      }
    }
    reader.endObject()

    return ChartAutofillResponseDto(
      candles = candles,
      naked_pocs = nakedPocs,
      chart = chart,
      cvd_shown = cvdShown,
      conflicts = conflicts,
      warnings = warnings,
      error = error,
    )
  }

  override fun toJson(writer: JsonWriter, value: ChartAutofillResponseDto?) {
    if (value == null) {
      writer.nullValue()
      return
    }
    writer.beginObject()
    writer.name("candles")
    writer.beginArray()
    value.candles.forEach { candle ->
      writer.beginObject()
      candle.time_hhmm?.let { writer.name("time_hhmm").value(it) }
      candle.volume?.let { writer.name("volume").value(it) }
      candle.delta?.let { writer.name("delta").value(it) }
      candle.delta_pct?.let { writer.name("delta_pct").value(it) }
      candle.max_delta?.let { writer.name("max_delta").value(it) }
      candle.min_delta?.let { writer.name("min_delta").value(it) }
      candle.trades?.let { writer.name("trades").value(it) }
      candle.avg_size?.let { writer.name("avg_size").value(it) }
      candle.buy_sell_ratio?.let { writer.name("buy_sell_ratio").value(it) }
      candle.exhaustion?.let { writer.name("exhaustion").value(it) }
      candle.overlap_checked?.let { writer.name("overlap_checked").value(it) }
      writer.name("conflict").value(candle.conflict)
      if (candle.conflict_fields.isNotEmpty()) {
        writer.name("conflict_fields")
        writer.beginArray()
        candle.conflict_fields.forEach { writer.value(it) }
        writer.endArray()
      }
      candle.conflict_detail?.let { writer.name("conflict_detail").value(it) }
      candle.null_count?.let { writer.name("null_count").value(it) }
      writer.name("needs_review").value(candle.needs_review)
      writer.endObject()
    }
    writer.endArray()
    writer.name("naked_pocs")
    writer.beginArray()
    value.naked_pocs.forEach { writer.value(it) }
    writer.endArray()
    value.chart?.let { c ->
      writer.name("chart")
      writer.beginObject()
      c.symbol?.let { writer.name("symbol").value(it) }
      c.scope?.let { writer.name("scope").value(it) }
      c.timeframe?.let { writer.name("timeframe").value(it) }
      writer.endObject()
    }
    writer.name("cvd_shown")
    writer.beginArray()
    value.cvd_shown.forEach { item ->
      writer.beginObject()
      item.image?.let { writer.name("image").value(it) }
      item.value?.let { writer.name("value").value(it) }
      writer.endObject()
    }
    writer.endArray()
    writer.name("conflicts")
    writer.beginArray()
    value.conflicts.forEach { item ->
      writer.beginObject()
      item.time_hhmm?.let { writer.name("time_hhmm").value(it) }
      item.field?.let { writer.name("field").value(it) }
      item.message?.let { writer.name("message").value(it) }
      writer.endObject()
    }
    writer.endArray()
    writer.name("warnings")
    writer.beginArray()
    value.warnings.forEach { writer.value(it) }
    writer.endArray()
    value.error?.let { writer.name("error").value(it) }
    writer.endObject()
  }

  private fun readCandlesArray(reader: JsonReader): List<AutofillCandleDto> {
    if (reader.peek() != JsonReader.Token.BEGIN_ARRAY) {
      reader.skipValue()
      return emptyList()
    }
    val list = mutableListOf<AutofillCandleDto>()
    reader.beginArray()
    while (reader.hasNext()) {
      if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
        list += readCandleObject(reader)
      } else {
        reader.skipValue()
      }
    }
    reader.endArray()
    return list
  }

  private fun readCandleObject(reader: JsonReader): AutofillCandleDto {
    var timeHhmm: String? = null
    var volume: String? = null
    var delta: String? = null
    var deltaPct: String? = null
    var maxDelta: String? = null
    var minDelta: String? = null
    var trades: String? = null
    var avgSize: String? = null
    var buySellRatio: String? = null
    var exhaustion: String? = null
    var overlapChecked: Boolean? = null
    var conflict = false
    val conflictFields = mutableListOf<String>()
    var conflictDetail: String? = null
    var nullCount: Int? = null
    var needsReview = false

    reader.beginObject()
    while (reader.hasNext()) {
      when (reader.selectName(candleOptions)) {
        0 -> timeHhmm = reader.readFlexibleString()
        1 -> volume = reader.readFlexibleString()
        2 -> delta = reader.readFlexibleString()
        3 -> deltaPct = reader.readFlexibleString()
        4 -> maxDelta = reader.readFlexibleString()
        5 -> minDelta = reader.readFlexibleString()
        6 -> trades = reader.readFlexibleString()
        7 -> avgSize = reader.readFlexibleString()
        8 -> buySellRatio = reader.readFlexibleString()
        9 -> exhaustion = reader.readFlexibleString()
        10 -> overlapChecked = reader.readFlexibleBoolean()
        11 -> {
          when (reader.peek()) {
            JsonReader.Token.NULL -> {
              reader.nextNull<Unit>()
            }
            JsonReader.Token.BOOLEAN -> {
              conflict = reader.nextBoolean()
            }
            JsonReader.Token.STRING -> {
              val s = reader.nextString().trim()
              if (s.equals("true", ignoreCase = true)) {
                conflict = true
              } else if (s.equals("false", ignoreCase = true) || s.isEmpty()) {
                conflict = false
              } else {
                conflict = true
                conflictDetail = s
              }
            }
            JsonReader.Token.BEGIN_ARRAY -> {
              val items = readFlexibleStringArray(reader)
              if (items.isNotEmpty()) {
                conflict = true
                conflictFields += items
              }
            }
            JsonReader.Token.BEGIN_OBJECT -> {
              conflict = true
              val c = readConflictObject(reader)
              c.field?.let { conflictFields += it }
              conflictDetail = c.message
            }
            else -> {
              reader.skipValue()
            }
          }
        }
        12 -> conflictFields += readFlexibleStringArray(reader)
        13 -> nullCount = reader.readFlexibleInt()
        14 -> needsReview = reader.readFlexibleBoolean() ?: false
        else -> {
          reader.skipName()
          reader.skipValue()
        }
      }
    }
    reader.endObject()

    return AutofillCandleDto(
      time_hhmm = timeHhmm,
      volume = volume,
      delta = delta,
      delta_pct = deltaPct,
      max_delta = maxDelta,
      min_delta = minDelta,
      trades = trades,
      avg_size = avgSize,
      buy_sell_ratio = buySellRatio,
      exhaustion = exhaustion,
      overlap_checked = overlapChecked,
      conflict = conflict,
      conflict_fields = conflictFields.distinct(),
      conflict_detail = conflictDetail,
      null_count = nullCount,
      needs_review = needsReview,
    )
  }

  private fun readChartObject(reader: JsonReader): AutofillChartDto? {
    if (reader.peek() != JsonReader.Token.BEGIN_OBJECT) {
      reader.skipValue()
      return null
    }
    var symbol: String? = null
    var scope: String? = null
    var timeframe: String? = null

    reader.beginObject()
    while (reader.hasNext()) {
      when (reader.selectName(chartOptions)) {
        0 -> symbol = reader.readFlexibleString()
        1 -> scope = reader.readFlexibleString()
        2 -> timeframe = reader.readFlexibleString()
        else -> {
          reader.skipName()
          reader.skipValue()
        }
      }
    }
    reader.endObject()
    return AutofillChartDto(symbol = symbol, scope = scope, timeframe = timeframe)
  }

  private fun readCvdShownArray(reader: JsonReader): List<AutofillCvdShownDto> {
    if (reader.peek() != JsonReader.Token.BEGIN_ARRAY) {
      reader.skipValue()
      return emptyList()
    }
    val list = mutableListOf<AutofillCvdShownDto>()
    reader.beginArray()
    while (reader.hasNext()) {
      when (reader.peek()) {
        JsonReader.Token.BEGIN_OBJECT -> {
          var image: String? = null
          var value: String? = null
          reader.beginObject()
          while (reader.hasNext()) {
            when (reader.selectName(cvdShownOptions)) {
              0 -> image = reader.readFlexibleString()
              1 -> value = reader.readFlexibleString()
              else -> {
                reader.skipName()
                reader.skipValue()
              }
            }
          }
          reader.endObject()
          if (image != null || value != null) {
            list += AutofillCvdShownDto(image = image, value = value)
          }
        }
        JsonReader.Token.STRING, JsonReader.Token.NUMBER -> {
          reader.readFlexibleString()?.let { list += AutofillCvdShownDto(value = it) }
        }
        else -> reader.skipValue()
      }
    }
    reader.endArray()
    return list
  }

  private fun readConflictsArray(reader: JsonReader): List<AutofillConflictDto> {
    if (reader.peek() != JsonReader.Token.BEGIN_ARRAY) {
      reader.skipValue()
      return emptyList()
    }
    val list = mutableListOf<AutofillConflictDto>()
    reader.beginArray()
    while (reader.hasNext()) {
      when (reader.peek()) {
        JsonReader.Token.BEGIN_OBJECT -> list += readConflictObject(reader)
        JsonReader.Token.STRING, JsonReader.Token.NUMBER -> {
          reader.readFlexibleString()?.let { msg ->
            list += AutofillConflictDto(message = msg)
          }
        }
        else -> reader.skipValue()
      }
    }
    reader.endArray()
    return list
  }

  private fun readConflictObject(reader: JsonReader): AutofillConflictDto {
    var timeHhmm: String? = null
    var field: String? = null
    var message: String? = null
    reader.beginObject()
    while (reader.hasNext()) {
      when (reader.selectName(conflictOptions)) {
        0, 1 -> timeHhmm = reader.readFlexibleString()
        2 -> field = reader.readFlexibleString()
        3 -> {
          val fields = readFlexibleStringArray(reader)
          if (fields.isNotEmpty() && field == null) {
            field = fields.joinToString(",")
          }
        }
        4, 5, 6 -> message = message ?: reader.readFlexibleString()
        else -> {
          reader.skipName()
          reader.skipValue()
        }
      }
    }
    reader.endObject()
    return AutofillConflictDto(
      time_hhmm = timeHhmm,
      field = field,
      message = message,
    )
  }

  private fun readFlexibleStringArray(reader: JsonReader): List<String> {
    if (reader.peek() != JsonReader.Token.BEGIN_ARRAY) {
      reader.skipValue()
      return emptyList()
    }
    val list = mutableListOf<String>()
    reader.beginArray()
    while (reader.hasNext()) {
      reader.readFlexibleString()?.let(list::add)
    }
    reader.endArray()
    return list
  }

  private fun JsonReader.readFlexibleString(): String? = when (peek()) {
    JsonReader.Token.NULL -> {
      nextNull<Unit>()
      null
    }
    JsonReader.Token.STRING, JsonReader.Token.NUMBER -> nextString().trim().ifEmpty { null }
    JsonReader.Token.BOOLEAN -> nextBoolean().toString()
    else -> {
      skipValue()
      null
    }
  }

  private fun JsonReader.readFlexibleBoolean(): Boolean? = when (peek()) {
    JsonReader.Token.NULL -> {
      nextNull<Unit>()
      null
    }
    JsonReader.Token.BOOLEAN -> nextBoolean()
    JsonReader.Token.STRING -> nextString().trim().toBooleanStrictOrNull()
    else -> {
      skipValue()
      null
    }
  }

  private fun JsonReader.readFlexibleInt(): Int? = when (peek()) {
    JsonReader.Token.NULL -> {
      nextNull<Unit>()
      null
    }
    JsonReader.Token.NUMBER, JsonReader.Token.STRING ->
      runCatching { nextString().trim().toInt() }.getOrNull()
    else -> {
      skipValue()
      null
    }
  }
}
