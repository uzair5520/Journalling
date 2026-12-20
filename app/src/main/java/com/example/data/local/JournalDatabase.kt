package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [
    JournalEntryEntity::class,
    JournalPhotoEntity::class,
    TradeEntity::class,
    TradeObservationEntity::class,
    ObservationFieldDefEntity::class,
    TradePhotoEntity::class,
    TradeFlowItemEntity::class,
  ],
  version = 9,
  exportSchema = false,
)
abstract class JournalDatabase : RoomDatabase() {
  abstract fun journalEntryDao(): JournalEntryDao
  abstract fun journalPhotoDao(): JournalPhotoDao
  abstract fun tradeDao(): TradeDao
  abstract fun tradeObservationDao(): TradeObservationDao
  abstract fun observationFieldDefDao(): ObservationFieldDefDao
  abstract fun tradePhotoDao(): TradePhotoDao
  abstract fun tradeFlowItemDao(): TradeFlowItemDao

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

    val MIGRATION_3_4 = object : Migration(3, 4) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `trade_observations` (
            `id` TEXT NOT NULL,
            `trade_id` TEXT NOT NULL,
            `section` TEXT NOT NULL,
            `field_key` TEXT NOT NULL,
            `kind` TEXT NOT NULL,
            `value_text` TEXT,
            `value_num` TEXT,
            `value_bool` INTEGER,
            `note` TEXT,
            `source` TEXT NOT NULL,
            `updated_at` INTEGER NOT NULL,
            `is_deleted` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent(),
        )
        db.execSQL(
          "CREATE UNIQUE INDEX IF NOT EXISTS `index_trade_observations_trade_id_field_key` ON `trade_observations` (`trade_id`, `field_key`)",
        )
        db.execSQL(
          "CREATE INDEX IF NOT EXISTS `index_trade_observations_trade_id` ON `trade_observations` (`trade_id`)",
        )
        db.execSQL(
          "CREATE INDEX IF NOT EXISTS `index_trade_observations_updated_at` ON `trade_observations` (`updated_at`)",
        )
        db.execSQL(
          "CREATE INDEX IF NOT EXISTS `index_trade_observations_is_deleted` ON `trade_observations` (`is_deleted`)",
        )

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `observation_field_defs` (
            `id` TEXT NOT NULL,
            `section` TEXT NOT NULL,
            `key` TEXT NOT NULL,
            `label` TEXT NOT NULL,
            `value_type` TEXT NOT NULL,
            `kind` TEXT NOT NULL,
            `choices` TEXT NOT NULL,
            `sort_order` INTEGER NOT NULL,
            `updated_at` INTEGER NOT NULL,
            `is_deleted` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent(),
        )
        db.execSQL(
          "CREATE INDEX IF NOT EXISTS `index_observation_field_defs_section_sort_order` ON `observation_field_defs` (`section`, `sort_order`)",
        )
        db.execSQL(
          "CREATE INDEX IF NOT EXISTS `index_observation_field_defs_key` ON `observation_field_defs` (`key`)",
        )
        db.execSQL(
          "CREATE INDEX IF NOT EXISTS `index_observation_field_defs_updated_at` ON `observation_field_defs` (`updated_at`)",
        )
        db.execSQL(
          "CREATE INDEX IF NOT EXISTS `index_observation_field_defs_is_deleted` ON `observation_field_defs` (`is_deleted`)",
        )
      }
    }

    val MIGRATION_4_5 = object : Migration(4, 5) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `trade_photos` (
            `id` TEXT NOT NULL,
            `trade_id` TEXT NOT NULL,
            `category` TEXT NOT NULL,
            `description` TEXT,
            `taken_time_millis` INTEGER NOT NULL,
            `file_path` TEXT NOT NULL,
            `updated_at` INTEGER NOT NULL,
            `is_deleted` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent(),
        )
        db.execSQL(
          "CREATE INDEX IF NOT EXISTS `index_trade_photos_trade_id` ON `trade_photos` (`trade_id`)",
        )
        db.execSQL(
          "CREATE INDEX IF NOT EXISTS `index_trade_photos_trade_id_category` ON `trade_photos` (`trade_id`, `category`)",
        )
        db.execSQL(
          "CREATE INDEX IF NOT EXISTS `index_trade_photos_updated_at` ON `trade_photos` (`updated_at`)",
        )
        db.execSQL(
          "CREATE INDEX IF NOT EXISTS `index_trade_photos_is_deleted` ON `trade_photos` (`is_deleted`)",
        )
      }
    }

    val MIGRATION_5_6 = object : Migration(5, 6) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `trade_flow_items` (
            `id` TEXT NOT NULL,
            `trade_id` TEXT NOT NULL,
            `item_type` TEXT NOT NULL,
            `sort_order` INTEGER NOT NULL,
            `data` TEXT NOT NULL,
            `source` TEXT NOT NULL,
            `updated_at` INTEGER NOT NULL,
            `is_deleted` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent(),
        )
        db.execSQL(
          "CREATE INDEX IF NOT EXISTS `index_trade_flow_items_trade_id` ON `trade_flow_items` (`trade_id`)",
        )
        db.execSQL(
          "CREATE INDEX IF NOT EXISTS `index_trade_flow_items_trade_id_item_type` ON `trade_flow_items` (`trade_id`, `item_type`)",
        )
        db.execSQL(
          "CREATE INDEX IF NOT EXISTS `index_trade_flow_items_updated_at` ON `trade_flow_items` (`updated_at`)",
        )
        db.execSQL(
          "CREATE INDEX IF NOT EXISTS `index_trade_flow_items_is_deleted` ON `trade_flow_items` (`is_deleted`)",
        )
      }
    }

    val MIGRATION_6_7 = object : Migration(6, 7) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `trades` ADD COLUMN `outcome_manual` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `trades` ADD COLUMN `plan_followed` TEXT")
        db.execSQL("ALTER TABLE `trades` ADD COLUMN `would_retake` TEXT")
        db.execSQL("ALTER TABLE `trades` ADD COLUMN `trade_grade` TEXT")
        db.execSQL("ALTER TABLE `trades` ADD COLUMN `overall_review` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `trades` ADD COLUMN `setup_quality` INTEGER")
        db.execSQL("ALTER TABLE `trades` ADD COLUMN `order_flow_confidence` INTEGER")
        db.execSQL("ALTER TABLE `trades` ADD COLUMN `execution_quality` INTEGER")
        db.execSQL("ALTER TABLE `trades` ADD COLUMN `discipline` INTEGER")
        db.execSQL("ALTER TABLE `trades` ADD COLUMN `scorecard_comments` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `trades` ADD COLUMN `during_trade_emotion` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `trades` ADD COLUMN `focus` INTEGER")
        db.execSQL("ALTER TABLE `trades` ADD COLUMN `stress` INTEGER")
        db.execSQL("ALTER TABLE `trades` ADD COLUMN `energy` INTEGER")
        db.execSQL("ALTER TABLE `trades` ADD COLUMN `emotional_trigger` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `trades` ADD COLUMN `would_change` TEXT NOT NULL DEFAULT ''")
      }
    }

    val MIGRATION_7_8 = object : Migration(7, 8) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `trade_photos` ADD COLUMN `custom_label` TEXT NOT NULL DEFAULT ''")
      }
    }

    val MIGRATION_8_9 = object : Migration(8, 9) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `trade_photos` ADD COLUMN `annotations` TEXT NOT NULL DEFAULT '[]'")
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
          .addMigrations(
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_6,
            MIGRATION_6_7,
            MIGRATION_7_8,
            MIGRATION_8_9,
          )
          .build()
          .also { INSTANCE = it }
      }
    }
  }
}
