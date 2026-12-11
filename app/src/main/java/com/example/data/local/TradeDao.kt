package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TradeDao {
  @Query(
    """
    SELECT * FROM trades
    WHERE is_deleted = 0
    ORDER BY trade_date_millis DESC, COALESCE(entry_time_millis, trade_date_millis) DESC, updated_at DESC
    """,
  )
  fun getActiveTrades(): Flow<List<TradeEntity>>

  @Query("SELECT * FROM trades WHERE id = :id AND is_deleted = 0 LIMIT 1")
  suspend fun getActiveTradeById(id: String): TradeEntity?

  @Query("SELECT * FROM trades")
  suspend fun getAllTradesIncludingDeleted(): List<TradeEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertTrade(trade: TradeEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertTrades(trades: List<TradeEntity>)

  @Query("UPDATE trades SET is_deleted = :isDeleted, updated_at = :updatedAt WHERE id = :id")
  suspend fun setDeleted(id: String, isDeleted: Boolean, updatedAt: Long)
}
