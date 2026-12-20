package com.example.data.remote

import com.example.model.AnnotationCodec
import com.example.model.AnnotationColor
import com.example.model.AnnotationMark
import com.example.model.AnnotationType
import com.example.model.NormalizedPoint
import com.example.model.TradePhoto
import com.example.model.TradePhotoCategory
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.JsonDataException
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter
import com.squareup.moshi.Moshi
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

private const val TRADE_PHOTOS_SELECT_COLUMNS =
  "id,trade_id,category,custom_label,description,taken_time_millis,file_path,updated_at,is_deleted,annotations"

interface SupabaseTradePhotosApi {
  @GET("rest/v1/trade_photos")
  suspend fun fetchTradePhotos(
    @Header("apikey") apiKey: String,
    @Header("Authorization") authorization: String,
    @Query("select") select: String = TRADE_PHOTOS_SELECT_COLUMNS,
    @Query("order") order: String = "updated_at.asc",
  ): Response<List<RemoteTradePhotoDto>>

  @POST("rest/v1/trade_photos")
  suspend fun upsertTradePhotos(
    @Header("apikey") apiKey: String,
    @Header("Authorization") authorization: String,
    @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=minimal",
    @Query("on_conflict") onConflict: String = "id",
    @Body photos: List<RemoteTradePhotoDto>,
  ): Response<Unit>
}

fun buildTradePhotosMoshi(base: Moshi): Moshi =
  base.newBuilder()
    .add(RemoteTradePhotoDto::class.java, RemoteTradePhotoDtoJsonAdapter.nullSafe())
    .build()

data class RemoteTradePhotoDto(
  val id: String,
  val trade_id: String,
  val category: String,
  val custom_label: String = "",
  val description: String? = null,
  val taken_time_millis: Long,
  val file_path: String,
  val updated_at: Long,
  val is_deleted: Boolean = false,
  val annotations: String = AnnotationCodec.EMPTY_JSON,
)

object RemoteTradePhotoDtoJsonAdapter : JsonAdapter<RemoteTradePhotoDto>() {
  private val options = JsonReader.Options.of(
    "id",
    "trade_id",
    "category",
    "custom_label",
    "description",
    "taken_time_millis",
    "file_path",
    "updated_at",
    "is_deleted",
    "annotations",
  )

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

  override fun fromJson(reader: JsonReader): RemoteTradePhotoDto {
    var id: String? = null
    var tradeId: String? = null
    var category: String? = null
    var customLabel: String? = null
    var description: String? = null
    var takenTimeMillis: Long? = null
    var filePath: String? = null
    var updatedAt: Long? = null
    var isDeleted = false
    var annotations = AnnotationCodec.EMPTY_JSON

    reader.beginObject()
    while (reader.hasNext()) {
      when (reader.selectName(options)) {
        0 -> id = reader.readNullableString()
        1 -> tradeId = reader.readNullableString()
        2 -> category = reader.readNullableString()
        3 -> customLabel = reader.readNullableString()
        4 -> description = reader.readNullableString()
        5 -> takenTimeMillis = reader.readNullableLong()
        6 -> filePath = reader.readNullableString()
        7 -> updatedAt = reader.readNullableLong()
        8 -> isDeleted = reader.readNullableBoolean() ?: false
        9 -> annotations = reader.readAnnotationsJson()
        else -> {
          reader.skipName()
          reader.skipValue()
        }
      }
    }
    reader.endObject()

    return RemoteTradePhotoDto(
      id = id ?: throw JsonDataException("Missing required field 'id'"),
      trade_id = tradeId ?: throw JsonDataException("Missing required field 'trade_id'"),
      category = category ?: TradePhotoCategory.REFERENCE.name,
      custom_label = customLabel ?: "",
      description = description,
      taken_time_millis = takenTimeMillis ?: 0L,
      file_path = filePath ?: "",
      updated_at = updatedAt ?: throw JsonDataException("Missing required field 'updated_at'"),
      is_deleted = isDeleted,
      annotations = AnnotationCodec.normalizeJson(annotations),
    )
  }

  override fun toJson(writer: JsonWriter, value: RemoteTradePhotoDto?) {
    if (value == null) {
      writer.nullValue()
      return
    }
    val previousSerializeNulls = writer.serializeNulls
    writer.serializeNulls = true
    try {
      writer.beginObject()
      writer.name("id").value(value.id)
      writer.name("trade_id").value(value.trade_id)
      writer.name("category").value(value.category)
      writer.name("custom_label").value(value.custom_label)
      writer.name("description").value(value.description)
      writer.name("taken_time_millis").value(value.taken_time_millis)
      writer.name("file_path").value(value.file_path)
      writer.name("updated_at").value(value.updated_at)
      writer.name("is_deleted").value(value.is_deleted)
      // Supabase column is JSON: always send a JSON array, never null and never a string.
      writer.name("annotations")
      writer.beginArray()
      for (mark in AnnotationCodec.decode(value.annotations)) {
        writeAnnotationMark(writer, mark)
      }
      writer.endArray()
      writer.endObject()
    } finally {
      writer.serializeNulls = previousSerializeNulls
    }
  }

  private fun writeAnnotationMark(writer: JsonWriter, raw: AnnotationMark) {
    val mark = raw.normalized()
    writer.beginObject()
    writer.name("type").value(mark.type.wire)
    writer.name("x1").value(mark.x1.toDouble())
    writer.name("y1").value(mark.y1.toDouble())
    writer.name("x2").value(mark.x2.toDouble())
    writer.name("y2").value(mark.y2.toDouble())
    writer.name("text").value(mark.text)
    writer.name("color").value(mark.color.wire)
    writer.name("label").value(mark.label)
    writer.name("price").value(mark.price)
    if (mark.type == AnnotationType.FREEHAND && mark.points.isNotEmpty()) {
      writer.name("points")
      writer.beginArray()
      for (pt in mark.points) {
        writer.beginObject()
        writer.name("x").value(pt.x.toDouble())
        writer.name("y").value(pt.y.toDouble())
        writer.endObject()
      }
      writer.endArray()
    }
    writer.endObject()
  }

  private fun JsonReader.readAnnotationsJson(): String = when (peek()) {
    JsonReader.Token.NULL -> {
      nextNull<Unit>()
      AnnotationCodec.EMPTY_JSON
    }
    JsonReader.Token.STRING -> AnnotationCodec.normalizeJson(nextString())
    JsonReader.Token.BEGIN_ARRAY -> {
      val marks = mutableListOf<AnnotationMark>()
      beginArray()
      while (hasNext()) {
        if (peek() == JsonReader.Token.BEGIN_OBJECT) {
          readAnnotationMark()?.let(marks::add)
        } else {
          skipValue()
        }
      }
      endArray()
      AnnotationCodec.encode(marks)
    }
    else -> {
      skipValue()
      AnnotationCodec.EMPTY_JSON
    }
  }

  private fun JsonReader.readAnnotationMark(): AnnotationMark? {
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
    JsonReader.Token.STRING, JsonReader.Token.NUMBER, JsonReader.Token.BOOLEAN -> nextString()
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

  private fun JsonReader.readNullableLong(): Long? = when (peek()) {
    JsonReader.Token.NULL -> nextNull()
    JsonReader.Token.NUMBER, JsonReader.Token.STRING ->
      runCatching { nextString().trim().toLong() }.getOrNull()
    else -> {
      skipValue()
      null
    }
  }

  private fun JsonReader.readNullableBoolean(): Boolean? = when (peek()) {
    JsonReader.Token.NULL -> nextNull()
    JsonReader.Token.BOOLEAN -> nextBoolean()
    JsonReader.Token.STRING -> nextString().trim().toBooleanStrictOrNull()
    else -> {
      skipValue()
      null
    }
  }
}

fun RemoteTradePhotoDto.toDomain(localFilePath: String): TradePhoto {
  val parsedCategory = TradePhotoCategory.fromWire(category) ?: TradePhotoCategory.REFERENCE
  return TradePhoto(
    id = id,
    tradeId = trade_id,
    category = parsedCategory,
    customLabel = TradePhotoCategory.normalizeCustomLabel(parsedCategory, custom_label),
    description = description,
    takenTimeMillis = if (taken_time_millis > 0L) taken_time_millis else updated_at,
    filePath = localFilePath,
    updatedAt = updated_at,
    isDeleted = is_deleted,
    annotations = AnnotationCodec.normalizeJson(annotations),
  )
}

fun TradePhoto.toRemoteDto(storagePath: String): RemoteTradePhotoDto = RemoteTradePhotoDto(
  id = id,
  trade_id = tradeId,
  category = category.name,
  custom_label = TradePhotoCategory.normalizeCustomLabel(category, customLabel),
  description = description?.trim()?.ifEmpty { null },
  taken_time_millis = takenTimeMillis,
  file_path = storagePath,
  updated_at = updatedAt,
  is_deleted = isDeleted,
  annotations = AnnotationCodec.normalizeJson(annotations),
)
