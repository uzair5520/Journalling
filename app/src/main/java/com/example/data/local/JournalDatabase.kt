package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [JournalEntryEntity::class, JournalPhotoEntity::class, TradeEntity::class],
  version = 3,
  exportSchema = false,
)
abstract class JournalDatabase : RoomDatabase() {
  abstract fun journalEntryDao(): JournalEntryDao
  abstract fun journalPhotoDao(): JournalPhotoDao
  abstract fun tradeDao(): TradeDao

  companion object {
    val MIGRATION_2_3 = object : Migration(2, 3) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `trades` (
            `id` TEXT NOT NULL,
            `updated_at` INTEGER NOT NULL,
            `is_deleted` INTEGER NOT NULL,
            `trade_code` TEXT,
            `trade_date_millis` INTEGER NOT NULL,
            `timezone` TEXT NOT NULL,
            `account` TEXT,
            `instrument` TEXT NOT NULL,
            `broker` TEXT,
            `asset_class` TEXT,
            `direction` TEXT NOT NULL,
            `session` TEXT,
            `in_kill_zone` INTEGER NOT NULL,
            `status` TEXT NOT NULL,
            `strategy` TEXT,
            `setup` TEXT,
            `entry_price` TEXT,
            `exit_price` TEXT,
            `stop_loss` TEXT,
            `take_profit` TEXT,
            `size` TEXT,
            `point_value` TEXT NOT NULL,
            `entry_time_millis` INTEGER,
            `exit_time_millis` INTEGER,
            `fees` TEXT NOT NULL,
            `slippage` TEXT,
            `account_size` TEXT,
            `gross_pnl` TEXT,
            `net_pnl` TEXT,
            `initial_risk` TEXT,
            `planned_rr` TEXT,
            `realised_r` TEXT,
            `return_pct` TEXT,
            `outcome` TEXT,
            `pnl_is_manual` INTEGER NOT NULL,
            `pre_trade_emotion` TEXT,
            `confidence` INTEGER,
            `patience` INTEGER,
            `plan_confirmed` INTEGER NOT NULL,
            `market_prep_done` INTEGER NOT NULL,
            `setup_valid` INTEGER NOT NULL,
            `sizing_discipline` INTEGER NOT NULL,
            `sl_adherence` INTEGER NOT NULL,
            `rule_violation` INTEGER NOT NULL,
            `fomo` INTEGER NOT NULL,
            `revenge_trading` INTEGER NOT NULL,
            `overtrading` INTEGER NOT NULL,
            `execution_notes` TEXT,
            `mistakes` TEXT NOT NULL,
            `mistake_impact` TEXT,
            `daily_risk_limit_status` TEXT,
            `post_trade_emotion` TEXT,
            `did_well` TEXT,
            `mistakes_root_cause` TEXT,
            `lessons_next_action` TEXT,
            PRIMARY KEY(`id`)
          )
          """.trimIndent(),
        )
        db.execSQL(
          "CREATE INDEX IF NOT EXISTS `index_trades_trade_date_millis` ON `trades` (`trade_date_millis`)",
        )
        db.execSQL(
          "CREATE INDEX IF NOT EXISTS `index_trades_updated_at` ON `trades` (`updated_at`)",
        )
        db.execSQL(
          "CREATE INDEX IF NOT EXISTS `index_trades_is_deleted` ON `trades` (`is_deleted`)",
        )
      }
    }

    @Volatile
    private var INSTANCE: JournalDatabase? = null

    fun getInstance(context: Context): JournalDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          JournalDatabase::class.java,
          "journal_database",
        )
          .addMigrations(MIGRATION_2_3)
          .build()
          .also { INSTANCE = it }
      }
    }
  }
}
