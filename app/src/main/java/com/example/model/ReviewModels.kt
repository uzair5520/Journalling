package com.example.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.example.R
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class ReviewPeriod(
  val apiValue: String,
  @StringRes val labelRes: Int,
) {
  WEEK("week", R.string.review_period_week),
  MONTH("month", R.string.review_period_month),
  YEAR("year", R.string.review_period_year),
}

@Immutable
data class ReviewPeriodWindow(
  val period: ReviewPeriod,
  val offset: Int,
  val periodKey: String,
  val label: String,
  val startMillis: Long,
  val endMillis: Long,
)

@Immutable
data class ReviewPeriodStats(
  val entryCount: Int,
  val activeDays: Int,
  val photoCount: Int,
  val moodCounts: Map<Mood, Int>,
)

@Immutable
data class PeriodReviewContent(
  val periodKey: String,
  val summary: String,
  val themes: List<String>,
  val moodPattern: String,
  val suggestions: List<String>,
  val generatedAtMillis: Long,
)

object ReviewPeriodCalculator {
  fun buildWindow(
    period: ReviewPeriod,
    offset: Int,
    nowMillis: Long = System.currentTimeMillis(),
    locale: Locale = Locale.getDefault(),
  ): ReviewPeriodWindow {
    val startCal = Calendar.getInstance().apply {
      timeInMillis = nowMillis
      setToStartOfDay()
    }
    val endCal = Calendar.getInstance()

    when (period) {
      ReviewPeriod.WEEK -> {
        startCal.firstDayOfWeek = Calendar.MONDAY
        val dayOfWeek = startCal.get(Calendar.DAY_OF_WEEK)
        val daysSinceMonday = (dayOfWeek - Calendar.MONDAY + 7) % 7
        startCal.add(Calendar.DAY_OF_YEAR, -daysSinceMonday + (offset * 7))
        startCal.setToStartOfDay()

        endCal.timeInMillis = startCal.timeInMillis
        endCal.add(Calendar.DAY_OF_YEAR, 6)
        endCal.setToEndOfDay()

        val sameYear = startCal.get(Calendar.YEAR) == endCal.get(Calendar.YEAR)
        val startPattern = if (sameYear) "MMM d" else "MMM d, yyyy"
        val startLabel = SimpleDateFormat(startPattern, locale).format(startCal.time)
        val endLabel = SimpleDateFormat("MMM d, yyyy", locale).format(endCal.time)
        val keyDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(startCal.time)

        return ReviewPeriodWindow(
          period = period,
          offset = offset,
          periodKey = "week:$keyDate",
          label = "$startLabel - $endLabel",
          startMillis = startCal.timeInMillis,
          endMillis = endCal.timeInMillis,
        )
      }

      ReviewPeriod.MONTH -> {
        startCal.set(Calendar.DAY_OF_MONTH, 1)
        startCal.add(Calendar.MONTH, offset)
        startCal.setToStartOfDay()

        endCal.timeInMillis = startCal.timeInMillis
        endCal.set(Calendar.DAY_OF_MONTH, endCal.getActualMaximum(Calendar.DAY_OF_MONTH))
        endCal.setToEndOfDay()

        val label = SimpleDateFormat("MMMM yyyy", locale).format(startCal.time)
        val keyMonth = SimpleDateFormat("yyyy-MM", Locale.US).format(startCal.time)

        return ReviewPeriodWindow(
          period = period,
          offset = offset,
          periodKey = "month:$keyMonth",
          label = label,
          startMillis = startCal.timeInMillis,
          endMillis = endCal.timeInMillis,
        )
      }

      ReviewPeriod.YEAR -> {
        startCal.set(Calendar.MONTH, Calendar.JANUARY)
        startCal.set(Calendar.DAY_OF_MONTH, 1)
        startCal.add(Calendar.YEAR, offset)
        startCal.setToStartOfDay()

        endCal.timeInMillis = startCal.timeInMillis
        endCal.set(Calendar.MONTH, Calendar.DECEMBER)
        endCal.set(Calendar.DAY_OF_MONTH, 31)
        endCal.setToEndOfDay()

        val label = SimpleDateFormat("yyyy", locale).format(startCal.time)
        val keyYear = SimpleDateFormat("yyyy", Locale.US).format(startCal.time)

        return ReviewPeriodWindow(
          period = period,
          offset = offset,
          periodKey = "year:$keyYear",
          label = label,
          startMillis = startCal.timeInMillis,
          endMillis = endCal.timeInMillis,
        )
      }
    }
  }

  fun filterEntries(
    entries: List<JournalEntry>,
    window: ReviewPeriodWindow,
  ): List<JournalEntry> {
    return entries.filter { entry ->
      !entry.isDeleted && entry.dateMillis in window.startMillis..window.endMillis
    }
  }

  fun computeStats(
    periodEntries: List<JournalEntry>,
    photosByEntry: Map<String, List<JournalPhoto>>,
  ): ReviewPeriodStats {
    val cal = Calendar.getInstance()
    val activeDayKeys = HashSet<Int>(periodEntries.size)
    val moodMap = LinkedHashMap<Mood, Int>()
    var totalPhotos = 0

    for (entry in periodEntries) {
      cal.timeInMillis = entry.dateMillis
      val dayKey = (cal.get(Calendar.YEAR) * 1000) + cal.get(Calendar.DAY_OF_YEAR)
      activeDayKeys += dayKey
      totalPhotos += photosByEntry[entry.id]?.size ?: 0
      moodMap[entry.mood] = (moodMap[entry.mood] ?: 0) + 1
    }

    return ReviewPeriodStats(
      entryCount = periodEntries.size,
      activeDays = activeDayKeys.size,
      photoCount = totalPhotos,
      moodCounts = moodMap,
    )
  }

  private fun Calendar.setToStartOfDay() {
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
  }

  private fun Calendar.setToEndOfDay() {
    set(Calendar.HOUR_OF_DAY, 23)
    set(Calendar.MINUTE, 59)
    set(Calendar.SECOND, 59)
    set(Calendar.MILLISECOND, 999)
  }
}
