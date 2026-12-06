package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [JournalEntryEntity::class, JournalPhotoEntity::class],
  version = 2,
  exportSchema = false,
)
abstract class JournalDatabase : RoomDatabase() {
  abstract fun journalEntryDao(): JournalEntryDao
  abstract fun journalPhotoDao(): JournalPhotoDao

  companion object {
    @Volatile
    private var INSTANCE: JournalDatabase? = null

    fun getInstance(context: Context): JournalDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          JournalDatabase::class.java,
          "journal_database",
        ).build().also { INSTANCE = it }
      }
    }
  }
}
