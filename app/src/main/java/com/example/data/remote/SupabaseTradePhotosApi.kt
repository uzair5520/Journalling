package com.example.data.remote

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
  "id,trade_id,category,custom_label,description,taken_time_millis,file_path,updated_at,is_deleted"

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
  )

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
      writer.endObject()
    } finally {
      writer.serializeNulls = previousSerializeNulls
    }
  }

  private fun JsonReader.readNullableString(): String? = when (peek()) {
    JsonReader.Token.NULL -> nextNull()
    JsonReader.Token.STRING, JsonReader.Token.NUMBER, JsonReader.Token.BOOLEAN -> nextString()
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
)
