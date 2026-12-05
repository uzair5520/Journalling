package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.JournalEntry
import com.example.model.Mood

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
  @PrimaryKey val id: String,
  val title: String,
  val body: String,
  val dateMillis: Long,
  val updatedAt: Long,
  val mood: String,
  val isDeleted: Boolean = false,
)

fun JournalEntryEntity.toDomain(): JournalEntry {
  val parsedMood = Mood.entries.firstOrNull { it.name == mood } ?: Mood.CALM
  return JournalEntry(
    id = id,
    title = title,
    body = body,
    dateMillis = dateMillis,
    updatedAt = updatedAt,
    mood = parsedMood,
    isDeleted = isDeleted,
  )
}

fun JournalEntry.toEntity(): JournalEntryEntity =
  JournalEntryEntity(
    id = id,
    title = title,
    body = body,
    dateMillis = dateMillis,
    updatedAt = updatedAt,
    mood = mood.name,
    isDeleted = isDeleted,
  )
