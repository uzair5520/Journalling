package com.example.model

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R
import java.util.UUID

enum class Mood(
  @StringRes val labelRes: Int,
  val icon: ImageVector,
) {
  CALM(R.string.mood_calm, Icons.Outlined.Spa),
  HAPPY(R.string.mood_happy, Icons.Outlined.SentimentSatisfied),
  GRATEFUL(R.string.mood_grateful, Icons.Outlined.FavoriteBorder),
  REFLECTIVE(R.string.mood_reflective, Icons.Outlined.SelfImprovement),
  TIRED(R.string.mood_tired, Icons.Outlined.BatteryChargingFull),
  STRESSED(R.string.mood_stressed, Icons.Outlined.Cloud),
}

@Immutable
data class JournalEntry(
  val id: String = UUID.randomUUID().toString(),
  val title: String,
  val body: String,
  val dateMillis: Long,
  val updatedAt: Long = dateMillis,
  val mood: Mood,
  val isDeleted: Boolean = false,
)
