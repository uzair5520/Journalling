package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class TradePhotoCountRow(
  @ColumnInfo(name = "trade_id")
  val tradeId: String,
  @ColumnInfo(name = "photo_count")
  val photoCount: Int,
)

@Dao
interface TradePhotoDao {
  @Query(
    """
    SELECT trade_id, COUNT(*) AS photo_count
    FROM trade_photos
    WHERE is_deleted = 0
    GROUP BY trade_id
    """,
  )
  fun observeActivePhotoCountsByTrade(): Flow<List<TradePhotoCountRow>>

  @Query(
    """
    SELECT * FROM trade_photos
    WHERE trade_id = :tradeId AND is_deleted = 0
    ORDER BY taken_time_millis ASC, updated_at ASC, id ASC
    """,
  )
  suspend fun getActivePhotosForTrade(tradeId: String): List<TradePhotoEntity>

  @Query("SELECT * FROM trade_photos WHERE trade_id = :tradeId")
  suspend fun getAllPhotosForTrade(tradeId: String): List<TradePhotoEntity>

  @Query("SELECT * FROM trade_photos")
  suspend fun getAllPhotosIncludingDeleted(): List<TradePhotoEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPhotos(photos: List<TradePhotoEntity>)
}
