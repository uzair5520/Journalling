package com.example.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.example.R
import java.util.UUID

const val MAX_TRADE_PHOTOS_PER_CATEGORY = 4
const val MAX_TRADE_PHOTOS_PER_TRADE = 12

enum class TradePhotoCategory(
  val slotNumber: Int,
  @StringRes val labelRes: Int,
) {
  PRE_ENTRY(1, R.string.trade_photo_cat_pre_entry),
  ENTRY(2, R.string.trade_photo_cat_entry),
  FOOTPRINT(3, R.string.trade_photo_cat_footprint),
  CVD_VP_DOM(4, R.string.trade_photo_cat_cvd_vp_dom),
  EXIT(5, R.string.trade_photo_cat_exit),
  REFERENCE(6, R.string.trade_photo_cat_reference),
  ;

  companion object {
    fun fromWire(value: String?): TradePhotoCategory? =
      entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) }
  }
}

@Immutable
data class TradePhoto(
  val id: String = UUID.randomUUID().toString(),
  val tradeId: String,
  val category: TradePhotoCategory,
  val description: String? = null,
  val takenTimeMillis: Long = System.currentTimeMillis(),
  val filePath: String,
  val updatedAt: Long = System.currentTimeMillis(),
  val isDeleted: Boolean = false,
)

object TradePhotoValidation {
  fun remainingSlotsForCategory(
    existingActivePhotos: List<TradePhoto>,
    category: TradePhotoCategory,
  ): Int {
    val totalRemaining = (MAX_TRADE_PHOTOS_PER_TRADE - existingActivePhotos.size).coerceAtLeast(0)
    val categoryCount = existingActivePhotos.count { it.category == category }
    val categoryRemaining = (MAX_TRADE_PHOTOS_PER_CATEGORY - categoryCount).coerceAtLeast(0)
    return minOf(totalRemaining, categoryRemaining)
  }
}
