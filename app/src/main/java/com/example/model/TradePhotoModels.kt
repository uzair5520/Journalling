package com.example.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.example.R
import java.util.UUID

const val MAX_TRADE_PHOTOS_PER_CATEGORY = 4
const val MAX_TRADE_PHOTOS_PER_TRADE = 20

enum class TradePhotoCategory(
  val sortOrder: Int,
  @StringRes val labelRes: Int,
  val isSelectableBuiltIn: Boolean = true,
  val isLegacy: Boolean = false,
) {
  PRE_ENTRY(1, R.string.trade_photo_cat_pre_entry),
  ENTRY(2, R.string.trade_photo_cat_entry),
  FOOTPRINT(3, R.string.trade_photo_cat_footprint),
  DELTA(4, R.string.trade_photo_cat_delta),
  CVD(5, R.string.trade_photo_cat_cvd),
  VOLUME_PROFILE(6, R.string.trade_photo_cat_volume_profile),
  DOM(7, R.string.trade_photo_cat_dom),
  LIQUIDITY_HEATMAP(8, R.string.trade_photo_cat_liquidity_heatmap),
  BOOKMAP(9, R.string.trade_photo_cat_bookmap),
  OPEN_INTEREST(10, R.string.trade_photo_cat_open_interest),
  EXIT(11, R.string.trade_photo_cat_exit),
  BEFORE_AFTER(12, R.string.trade_photo_cat_before_after),
  REFERENCE(13, R.string.trade_photo_cat_reference),
  CVD_VP_DOM(
    sortOrder = 14,
    labelRes = R.string.trade_photo_cat_cvd_vp_dom_legacy,
    isSelectableBuiltIn = false,
    isLegacy = true,
  ),
  CUSTOM(
    sortOrder = 15,
    labelRes = R.string.trade_photo_cat_custom_fallback,
    isSelectableBuiltIn = false,
  ),
  ;

  companion object {
    val STANDARD_CATEGORIES: List<TradePhotoCategory> =
      entries.filter { it.isSelectableBuiltIn }.sortedBy { it.sortOrder }

    fun fromWire(value: String?): TradePhotoCategory? =
      entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) }

    fun normalizeCustomLabel(category: TradePhotoCategory, rawLabel: String?): String =
      if (category == CUSTOM) rawLabel.orEmpty().trim() else ""
  }
}

@Immutable
data class TradePhoto(
  val id: String = UUID.randomUUID().toString(),
  val tradeId: String,
  val category: TradePhotoCategory,
  val customLabel: String = "",
  val description: String? = null,
  val takenTimeMillis: Long = System.currentTimeMillis(),
  val filePath: String,
  val updatedAt: Long = System.currentTimeMillis(),
  val isDeleted: Boolean = false,
  val annotations: String = AnnotationCodec.EMPTY_JSON,
) {
  val hasAnnotations: Boolean
    get() = AnnotationCodec.hasAnnotations(annotations)
}

@Immutable
data class TradePhotoSlotGroup(
  val category: TradePhotoCategory,
  val customLabel: String,
  val photos: List<TradePhoto>,
)

object TradePhotoValidation {
  fun remainingSlotsForCategory(
    existingActivePhotos: List<TradePhoto>,
    category: TradePhotoCategory,
    customLabel: String = "",
  ): Int {
    val totalRemaining = (MAX_TRADE_PHOTOS_PER_TRADE - existingActivePhotos.size).coerceAtLeast(0)
    val categoryCount = if (category == TradePhotoCategory.CUSTOM) {
      val targetKey = customLabel.trim().lowercase()
      existingActivePhotos.count {
        it.category == TradePhotoCategory.CUSTOM &&
          it.customLabel.trim().lowercase() == targetKey
      }
    } else {
      existingActivePhotos.count { it.category == category }
    }
    val categoryRemaining = (MAX_TRADE_PHOTOS_PER_CATEGORY - categoryCount).coerceAtLeast(0)
    return minOf(totalRemaining, categoryRemaining)
  }

  fun buildDisplayGroups(
    activePhotos: List<TradePhoto>,
  ): Pair<List<TradePhotoSlotGroup>, List<TradePhotoCategory>> {
    val nonDeleted = activePhotos.filterNot { it.isDeleted }
    val filledStandard = TradePhotoCategory.STANDARD_CATEGORIES.mapNotNull { cat ->
      val groupPhotos = nonDeleted.filter { it.category == cat }
      if (groupPhotos.isNotEmpty()) {
        TradePhotoSlotGroup(category = cat, customLabel = "", photos = groupPhotos)
      } else {
        null
      }
    }
    val legacyPhotos = nonDeleted.filter { it.category == TradePhotoCategory.CVD_VP_DOM }
    val legacyGroup = if (legacyPhotos.isNotEmpty()) {
      listOf(
        TradePhotoSlotGroup(
          category = TradePhotoCategory.CVD_VP_DOM,
          customLabel = "",
          photos = legacyPhotos,
        ),
      )
    } else {
      emptyList()
    }
    val customGroups = linkedMapOf<String, MutableList<TradePhoto>>()
    nonDeleted
      .filter { it.category == TradePhotoCategory.CUSTOM }
      .forEach { photo ->
        val key = photo.customLabel.trim().lowercase()
        customGroups.getOrPut(key) { mutableListOf() }.add(photo)
      }
    val filledCustom = customGroups.values.map { groupPhotos ->
      val displayLabel = groupPhotos.firstNotNullOfOrNull {
        it.customLabel.trim().takeIf(String::isNotEmpty)
      }.orEmpty()
      TradePhotoSlotGroup(
        category = TradePhotoCategory.CUSTOM,
        customLabel = displayLabel,
        photos = groupPhotos.toList(),
      )
    }
    val filledBuiltInSet = filledStandard.mapTo(hashSetOf()) { it.category }
    val emptyStandard = TradePhotoCategory.STANDARD_CATEGORIES.filter { it !in filledBuiltInSet }
    return (filledStandard + legacyGroup + filledCustom) to emptyStandard
  }
}
