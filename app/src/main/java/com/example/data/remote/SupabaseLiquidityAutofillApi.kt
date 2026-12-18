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
import java.math.BigDecimal

@JsonClass(generateAdapter = true)
data class LiquidityAutofillRequestDto(
  val kind: String = "LIQUIDITY",
  val images: List<ChartAutofillImageDto>,
)

data class LiquidityAutofillChartDto(
  val symbol: String? = null,
  val venue: String? = null,
  val timeframe_or_window: String? = null,
  val model: String? = null,
  val last_price: String? = null,
  val last_price_num: BigDecimal? = null,
)

data class LiquidityAutofillSummaryPairDto(
  val label: String? = null,
  val value: String? = null,
)

data class LiquidityAutofillScreenshotDto(
  val image: String? = null,
  val chart_type: String? = null,
  val chart: LiquidityAutofillChartDto? = null,
  val summary: List<LiquidityAutofillSummaryPairDto> = emptyList(),
)

data class LiquidityAutofillLevelDto(
  val kind: String? = null,
  val price: String? = null,
  val price_num: BigDecimal? = null,
  val size: String? = null,
  val size_usd: BigDecimal? = null,
  val distance: String? = null,
  val distance_pct: BigDecimal? = null,
  val age: String? = null,
  val venue: String? = null,
  val image: String? = null,
  val symbol: String? = null,
)

data class LiquidityAutofillResponseDto(
  val screenshots: List<LiquidityAutofillScreenshotDto> = emptyList(),
  val levels: List<LiquidityAutofillLevelDto> = emptyList(),
  val warnings: List<String> = emptyList(),
  val error: String? = null,
)

interface SupabaseLiquidityAutofillApi {
  @POST("functions/v1/liquidity-autofill")
  suspend fun autofillLiquidity(
    @Header("apikey") apiKey: String,
    @Header("Authorization") authorization: String,
    @Body request: LiquidityAutofillRequestDto,
  ): Response<LiquidityAutofillResponseDto>
}

fun buildLiquidityAutofillMoshi(base: Moshi): Moshi =
  base.newBuilder()
    .add(LiquidityAutofillResponseDto::class.java, LiquidityAutofillResponseDtoJsonAdapter.nullSafe())
    .build()

object LiquidityAutofillResponseDtoJsonAdapter : JsonAdapter<LiquidityAutofillResponseDto>() {
  private val rootOptions = JsonReader.Options.of(
    "screenshots",
    "levels",
    "warnings",
    "error",
  )

  private val screenshotOptions = JsonReader.Options.of(
    "image",
    "chart_type",
    "chart",
    "summary",
  )

  private val chartOptions = JsonReader.Options.of(
    "symbol",
    "venue",
    "timeframe_or_window",
    "model",
    "last_price",
    "last_price_num",
  )

  private val summaryPairOptions = JsonReader.Options.of(
    "label",
    "value",
  )

  private val levelOptions = JsonReader.Options.of(
    "kind",
    "price",
    "price_num",
    "size",
    "size_usd",
    "distance",
    "distance_pct",
    "age",
    "venue",
    "image",
    "symbol",
  )

  override fun fromJson(reader: JsonReader): LiquidityAutofillResponseDto {
    var screenshots = emptyList<LiquidityAutofillScreenshotDto>()
    var levels = emptyList<LiquidityAutofillLevelDto>()
    var warnings = emptyList<String>()
    var error: String? = null

    if (reader.peek() != JsonReader.Token.BEGIN_OBJECT) {
      reader.skipValue()
      return LiquidityAutofillResponseDto()
    }

    reader.beginObject()
    while (reader.hasNext()) {
      when (reader.selectName(rootOptions)) {
        0 -> screenshots = readScreenshotsArray(reader)
        1 -> levels = readLevelsArray(reader)
        2 -> warnings = readFlexibleStringArray(reader)
        3 -> error = reader.readFlexibleString()
        else -> {
          reader.skipName()
          reader.skipValue()
        }
      }
    }
    reader.endObject()

    return LiquidityAutofillResponseDto(
      screenshots = screenshots,
      levels = levels,
      warnings = warnings,
      error = error,
    )
  }

  override fun toJson(writer: JsonWriter, value: LiquidityAutofillResponseDto?) {
    if (value == null) {
      writer.nullValue()
      return
    }
    writer.beginObject()
    writer.name("screenshots")
    writer.beginArray()
    value.screenshots.forEach { screenshot ->
      writer.beginObject()
      screenshot.image?.let { writer.name("image").value(it) }
      screenshot.chart_type?.let { writer.name("chart_type").value(it) }
      screenshot.chart?.let { c ->
        writer.name("chart")
        writer.beginObject()
        c.symbol?.let { writer.name("symbol").value(it) }
        c.venue?.let { writer.name("venue").value(it) }
        c.timeframe_or_window?.let { writer.name("timeframe_or_window").value(it) }
        c.model?.let { writer.name("model").value(it) }
        c.last_price?.let { writer.name("last_price").value(it) }
        c.last_price_num?.let { writer.name("last_price_num").jsonValue(cleanPlainBigDecimal(it)) }
        writer.endObject()
      }
      writer.name("summary")
      writer.beginArray()
      screenshot.summary.forEach { pair ->
        writer.beginObject()
        pair.label?.let { writer.name("label").value(it) }
        pair.value?.let { writer.name("value").value(it) }
        writer.endObject()
      }
      writer.endArray()
      writer.endObject()
    }
    writer.endArray()
    writer.name("levels")
    writer.beginArray()
    value.levels.forEach { lvl ->
      writer.beginObject()
      lvl.kind?.let { writer.name("kind").value(it) }
      lvl.price?.let { writer.name("price").value(it) }
      lvl.price_num?.let { writer.name("price_num").jsonValue(cleanPlainBigDecimal(it)) }
      lvl.size?.let { writer.name("size").value(it) }
      lvl.size_usd?.let { writer.name("size_usd").jsonValue(cleanPlainBigDecimal(it)) }
      lvl.distance?.let { writer.name("distance").value(it) }
      lvl.distance_pct?.let { writer.name("distance_pct").jsonValue(cleanPlainBigDecimal(it)) }
      lvl.age?.let { writer.name("age").value(it) }
      lvl.venue?.let { writer.name("venue").value(it) }
      lvl.image?.let { writer.name("image").value(it) }
      lvl.symbol?.let { writer.name("symbol").value(it) }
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

  private fun readScreenshotsArray(reader: JsonReader): List<LiquidityAutofillScreenshotDto> {
    if (reader.peek() != JsonReader.Token.BEGIN_ARRAY) {
      reader.skipValue()
      return emptyList()
    }
    val list = mutableListOf<LiquidityAutofillScreenshotDto>()
    reader.beginArray()
    while (reader.hasNext()) {
      if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
        list += readScreenshotObject(reader)
      } else {
        reader.skipValue()
      }
    }
    reader.endArray()
    return list
  }

  private fun readScreenshotObject(reader: JsonReader): LiquidityAutofillScreenshotDto {
    var image: String? = null
    var chartType: String? = null
    var chart: LiquidityAutofillChartDto? = null
    var summary = emptyList<LiquidityAutofillSummaryPairDto>()

    reader.beginObject()
    while (reader.hasNext()) {
      when (reader.selectName(screenshotOptions)) {
        0 -> image = reader.readFlexibleString()
        1 -> chartType = reader.readFlexibleString()
        2 -> chart = readChartObject(reader)
        3 -> summary = readSummaryArray(reader)
        else -> {
          reader.skipName()
          reader.skipValue()
        }
      }
    }
    reader.endObject()

    return LiquidityAutofillScreenshotDto(
      image = image,
      chart_type = chartType,
      chart = chart,
      summary = summary,
    )
  }

  private fun readChartObject(reader: JsonReader): LiquidityAutofillChartDto? {
    if (reader.peek() != JsonReader.Token.BEGIN_OBJECT) {
      reader.skipValue()
      return null
    }
    var symbol: String? = null
    var venue: String? = null
    var timeframeOrWindow: String? = null
    var model: String? = null
    var lastPrice: String? = null
    var lastPriceNum: BigDecimal? = null

    reader.beginObject()
    while (reader.hasNext()) {
      when (reader.selectName(chartOptions)) {
        0 -> symbol = reader.readFlexibleString()
        1 -> venue = reader.readFlexibleString()
        2 -> timeframeOrWindow = reader.readFlexibleString()
        3 -> model = reader.readFlexibleString()
        4 -> lastPrice = reader.readFlexibleString()
        5 -> lastPriceNum = reader.readFlexibleBigDecimal()
        else -> {
          reader.skipName()
          reader.skipValue()
        }
      }
    }
    reader.endObject()

    return LiquidityAutofillChartDto(
      symbol = symbol,
      venue = venue,
      timeframe_or_window = timeframeOrWindow,
      model = model,
      last_price = lastPrice,
      last_price_num = lastPriceNum,
    )
  }

  private fun readSummaryArray(reader: JsonReader): List<LiquidityAutofillSummaryPairDto> {
    if (reader.peek() != JsonReader.Token.BEGIN_ARRAY) {
      reader.skipValue()
      return emptyList()
    }
    val list = mutableListOf<LiquidityAutofillSummaryPairDto>()
    reader.beginArray()
    while (reader.hasNext()) {
      if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
        var label: String? = null
        var value: String? = null
        reader.beginObject()
        while (reader.hasNext()) {
          when (reader.selectName(summaryPairOptions)) {
            0 -> label = reader.readFlexibleString()
            1 -> value = reader.readFlexibleString()
            else -> {
              reader.skipName()
              reader.skipValue()
            }
          }
        }
        reader.endObject()
        if (label != null || value != null) {
          list += LiquidityAutofillSummaryPairDto(label = label, value = value)
        }
      } else {
        reader.skipValue()
      }
    }
    reader.endArray()
    return list
  }

  private fun readLevelsArray(reader: JsonReader): List<LiquidityAutofillLevelDto> {
    if (reader.peek() != JsonReader.Token.BEGIN_ARRAY) {
      reader.skipValue()
      return emptyList()
    }
    val list = mutableListOf<LiquidityAutofillLevelDto>()
    reader.beginArray()
    while (reader.hasNext()) {
      if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
        list += readLevelObject(reader)
      } else {
        reader.skipValue()
      }
    }
    reader.endArray()
    return list
  }

  private fun readLevelObject(reader: JsonReader): LiquidityAutofillLevelDto {
    var kind: String? = null
    var price: String? = null
    var priceNum: BigDecimal? = null
    var size: String? = null
    var sizeUsd: BigDecimal? = null
    var distance: String? = null
    var distancePct: BigDecimal? = null
    var age: String? = null
    var venue: String? = null
    var image: String? = null
    var symbol: String? = null

    reader.beginObject()
    while (reader.hasNext()) {
      when (reader.selectName(levelOptions)) {
        0 -> kind = reader.readFlexibleString()
        1 -> price = reader.readFlexibleString()
        2 -> priceNum = reader.readFlexibleBigDecimal()
        3 -> size = reader.readFlexibleString()
        4 -> sizeUsd = reader.readFlexibleBigDecimal()
        5 -> distance = reader.readFlexibleString()
        6 -> distancePct = reader.readFlexibleBigDecimal()
        7 -> age = reader.readFlexibleString()
        8 -> venue = reader.readFlexibleString()
        9 -> image = reader.readFlexibleString()
        10 -> symbol = reader.readFlexibleString()
        else -> {
          reader.skipName()
          reader.skipValue()
        }
      }
    }
    reader.endObject()

    return LiquidityAutofillLevelDto(
      kind = kind,
      price = price,
      price_num = priceNum,
      size = size,
      size_usd = sizeUsd,
      distance = distance,
      distance_pct = distancePct,
      age = age,
      venue = venue,
      image = image,
      symbol = symbol,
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

  private fun JsonReader.readFlexibleBigDecimal(): BigDecimal? = when (peek()) {
    JsonReader.Token.NULL -> {
      nextNull<Unit>()
      null
    }
    JsonReader.Token.NUMBER, JsonReader.Token.STRING -> {
      val raw = nextString().trim()
      if (raw.isEmpty() || raw.equals("null", ignoreCase = true) || raw == "-") {
        null
      } else {
        runCatching { cleanBigDecimal(BigDecimal(raw)) }.getOrNull()
      }
    }
    else -> {
      skipValue()
      null
    }
  }

  private fun cleanBigDecimal(value: BigDecimal): BigDecimal {
    if (value.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO
    val stripped = value.stripTrailingZeros()
    return if (stripped.scale() < 0) stripped.setScale(0) else stripped
  }

  private fun cleanPlainBigDecimal(value: BigDecimal): String =
    cleanBigDecimal(value).toPlainString()
}
