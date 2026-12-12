package com.example.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.example.R
import java.util.Calendar
import java.util.TimeZone

enum class DateFilterOption(
  @StringRes val labelRes: Int,
) {
  THIS_WEEK(R.string.entries_filter_this_week),
  THIS_MONTH(R.string.entries_filter_this_month),
  THIS_YEAR(R.string.entries_filter_this_year),
}

@Immutable
sealed interface EntriesDateFilter {
  data object All : EntriesDateFilter
  @Immutable
  data class Quick(val option: DateFilterOption) : EntriesDateFilter
  @Immutable
  data class Custom(
    val fromMillis: Long? = null,
    val toMillis: Long? = null,
  ) : EntriesDateFilter
}

@Immutable
data class EntriesFilterState(
  val searchQuery: String = "",
  val selectedMoods: Set<Mood> = emptySet(),
  val dateFilter: EntriesDateFilter = EntriesDateFilter.All,
) {
  val hasActiveFilters: Boolean
    get() = searchQuery.isNotBlank() ||
      selectedMoods.isNotEmpty() ||
      dateFilter != EntriesDateFilter.All
}

object EntriesFilterUtils {
  fun escapeLikeQuery(raw: String): String {
    return raw.trim()
      .replace("\\", "\\\\")
      .replace("%", "\\%")
      .replace("_", "\\_")
  }

  fun resolveDateBounds(
    dateFilter: EntriesDateFilter,
    nowMillis: Long = System.currentTimeMillis(),
  ): Pair<Long?, Long?> {
    return when (dateFilter) {
      EntriesDateFilter.All -> null to null
      is EntriesDateFilter.Quick -> {
        val period = when (dateFilter.option) {
          DateFilterOption.THIS_WEEK -> ReviewPeriod.WEEK
          DateFilterOption.THIS_MONTH -> ReviewPeriod.MONTH
          DateFilterOption.THIS_YEAR -> ReviewPeriod.YEAR
        }
        val window = ReviewPeriodCalculator.buildWindow(period = period, offset = 0, nowMillis = nowMillis)
        window.startMillis to window.endMillis
      }
      is EntriesDateFilter.Custom -> dateFilter.fromMillis to dateFilter.toMillis
    }
  }

  fun utcPickerMillisToLocalStartOfDay(utcMillis: Long): Long {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
      timeInMillis = utcMillis
    }
    val local = Calendar.getInstance().apply {
      set(Calendar.YEAR, utc.get(Calendar.YEAR))
      set(Calendar.MONTH, utc.get(Calendar.MONTH))
      set(Calendar.DAY_OF_MONTH, utc.get(Calendar.DAY_OF_MONTH))
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    return local.timeInMillis
  }

  fun utcPickerMillisToLocalEndOfDay(utcMillis: Long): Long {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
      timeInMillis = utcMillis
    }
    val local = Calendar.getInstance().apply {
      set(Calendar.YEAR, utc.get(Calendar.YEAR))
      set(Calendar.MONTH, utc.get(Calendar.MONTH))
      set(Calendar.DAY_OF_MONTH, utc.get(Calendar.DAY_OF_MONTH))
      set(Calendar.HOUR_OF_DAY, 23)
      set(Calendar.MINUTE, 59)
      set(Calendar.SECOND, 59)
      set(Calendar.MILLISECOND, 999)
    }
    return local.timeInMillis
  }

  fun localMillisToUtcPickerMillis(localMillis: Long): Long {
    val local = Calendar.getInstance().apply {
      timeInMillis = localMillis
    }
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
      clear()
      set(
        local.get(Calendar.YEAR),
        local.get(Calendar.MONTH),
        local.get(Calendar.DAY_OF_MONTH),
      )
    }
    return utc.timeInMillis
  }
}
