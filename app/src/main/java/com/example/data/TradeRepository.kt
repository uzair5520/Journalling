package com.example.data

import com.example.data.local.SessionStore
import com.example.data.local.TradeDao
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.model.Trade
import com.example.model.TradingSessionsConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class TradeRepository(
  private val tradeDao: TradeDao,
  private val sessionStore: SessionStore,
) {
  val activeTrades: Flow<List<Trade>> =
    tradeDao.getActiveTrades().map { entities ->
      entities.map { it.toDomain() }
    }

  val sessionsConfig: Flow<TradingSessionsConfig> =
    sessionStore.tradingSessionsConfigFlow

  val draftJson: Flow<String?> =
    sessionStore.tradeDraftJsonFlow

  suspend fun getActiveTradeById(id: String): Trade? =
    tradeDao.getActiveTradeById(id)?.toDomain()

  suspend fun saveTrade(trade: Trade) {
    tradeDao.upsertTrade(trade.toEntity())
  }

  suspend fun softDeleteTrade(id: String, updatedAt: Long = System.currentTimeMillis()) {
    tradeDao.setDeleted(id = id, isDeleted = true, updatedAt = updatedAt)
  }

  suspend fun restoreTrade(id: String, updatedAt: Long = System.currentTimeMillis()) {
    tradeDao.setDeleted(id = id, isDeleted = false, updatedAt = updatedAt)
  }

  suspend fun getAllTradesForSync(): List<Trade> =
    tradeDao.getAllTradesIncludingDeleted().map { it.toDomain() }

  suspend fun upsertSyncedTrades(trades: List<Trade>) {
    if (trades.isNotEmpty()) {
      tradeDao.upsertTrades(trades.map { it.toEntity() })
    }
  }

  suspend fun saveSessionsConfig(config: TradingSessionsConfig) {
    sessionStore.saveTradingSessionsConfig(config)
  }

  suspend fun resetSessionsConfig() {
    sessionStore.resetTradingSessionsConfig()
  }

  suspend fun readDraftJsonOnce(): String? =
    sessionStore.tradeDraftJsonFlow.first()

  suspend fun saveDraftJson(json: String) {
    sessionStore.saveTradeDraftJson(json)
  }

  suspend fun clearDraftJson() {
    sessionStore.clearTradeDraftJson()
  }
}
