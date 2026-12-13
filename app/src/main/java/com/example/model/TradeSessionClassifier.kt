package com.example.model

import android.annotation.SuppressLint
import android.os.Build
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class KarachiDateTimeParts(
  val year: Int,
  val month: Int, // 1..12
  val dayOfMonth: Int,
  val hour: Int, // 0..23
  val minute: Int, // 0..59
) {
  val minuteOfDay: Int
    get() = (hour * 60) + minute
}

object TradeSessionClassifier {
  private val karachiTimeZone: TimeZone
    get() = TimeZone.getTimeZone(KARACHI_ZONE_ID)

  /**
   * Classifies [entryTimeMillis] using strictly the [KARACHI_ZONE_ID] ("Asia/Karachi") zone:
   * 1. If inside any kill zone, returns that session with inKillZone = true
   *    (earliest-started kill zone wins on ties, handling midnight wraps accurately).
   * 2. Otherwise, if inside any regular session, returns that session with inKillZone = false
   *    (latest-started session wins on overlap, handling midnight wraps accurately).
   * 3. Otherwise returns Off-session (session = null, inKillZone = false).
   */
  fun classifyEpochMillis(
    entryTimeMillis: Long?,
    config: TradingSessionsConfig = TradingSessionsConfig.DEFAULT,
  ): SessionClassification {
    if (entryTimeMillis == null) {
      return SessionClassification(session = null, inKillZone = false)
    }
    val parts = toKarachiParts(entryTimeMillis)
    return classifyMinuteOfDay(parts.minuteOfDay, config)
  }

  fun classifyMinuteOfDay(
    minuteOfDay: Int,
    config: TradingSessionsConfig = TradingSessionsConfig.DEFAULT,
  ): SessionClassification {
    val rules = config.rules

    val matchingKillZones = rules.filter { it.killZoneWindow.contains(minuteOfDay) }
    if (matchingKillZones.isNotEmpty()) {
      val winner = matchingKillZones.maxWith(
        compareBy<SessionRule> { it.killZoneWindow.elapsedMinutesSinceStart(minuteOfDay) }
          .thenByDescending { it.session.ordinal },
      )
      return SessionClassification(session = winner.session, inKillZone = true)
    }

    val matchingSessions = rules.filter { it.sessionWindow.contains(minuteOfDay) }
    if (matchingSessions.isNotEmpty()) {
      val winner = matchingSessions.minWith(
        compareBy<SessionRule> { it.sessionWindow.elapsedMinutesSinceStart(minuteOfDay) }
          .thenBy { it.session.ordinal },
      )
      return SessionClassification(session = winner.session, inKillZone = false)
    }

    return SessionClassification(session = null, inKillZone = false)
  }

  fun generateTradeCode(epochMillis: Long): String {
    val p = toKarachiParts(epochMillis)
    return String.format(
      Locale.US,
      "TRD-%04d%02d%02d-%02d%02d",
      p.year,
      p.month,
      p.dayOfMonth,
      p.hour,
      p.minute,
    )
  }

  fun formatMinuteOfDay(minuteOfDay: Int): String {
    val clamped = ((minuteOfDay % SessionWindow.MINUTES_PER_DAY) + SessionWindow.MINUTES_PER_DAY) %
      SessionWindow.MINUTES_PER_DAY
    val hour = clamped / 60
    val minute = clamped % 60
    return String.format(Locale.US, "%02d:%02d", hour, minute)
  }

  fun formatKarachiDate(epochMillis: Long): String {
    val p = toKarachiParts(epochMillis)
    val cal = Calendar.getInstance(karachiTimeZone, Locale.US).apply {
      clear()
      set(p.year, p.month - 1, p.dayOfMonth, 12, 0, 0)
    }
    val dayOfWeek = cal.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.SHORT, Locale.getDefault()) ?: ""
    val monthName = cal.getDisplayName(Calendar.MONTH, Calendar.SHORT, Locale.getDefault()) ?: ""
    return "$dayOfWeek, $monthName ${p.dayOfMonth}, ${p.year}"
  }

  fun formatKarachiDateTime(epochMillis: Long): String {
    val p = toKarachiParts(epochMillis)
    val cal = Calendar.getInstance(karachiTimeZone, Locale.US).apply {
      clear()
      set(p.year, p.month - 1, p.dayOfMonth, 12, 0, 0)
    }
    val monthName = cal.getDisplayName(Calendar.MONTH, Calendar.SHORT, Locale.getDefault()) ?: ""
    return String.format(
      Locale.getDefault(),
      "%s %d, %04d · %02d:%02d PKT",
      monthName,
      p.dayOfMonth,
      p.year,
      p.hour,
      p.minute,
    )
  }

  @SuppressLint("NewApi")
  fun toKarachiParts(epochMillis: Long): KarachiDateTimeParts {
    return if (supportsJavaTime()) {
      val zdt = Instant.ofEpochMilli(epochMillis).atZone(ZoneId.of(KARACHI_ZONE_ID))
      KarachiDateTimeParts(
        year = zdt.year,
        month = zdt.monthValue,
        dayOfMonth = zdt.dayOfMonth,
        hour = zdt.hour,
        minute = zdt.minute,
      )
    } else {
      val cal = Calendar.getInstance(karachiTimeZone).apply {
        timeInMillis = epochMillis
      }
      KarachiDateTimeParts(
        year = cal.get(Calendar.YEAR),
        month = cal.get(Calendar.MONTH) + 1,
        dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
        hour = cal.get(Calendar.HOUR_OF_DAY),
        minute = cal.get(Calendar.MINUTE),
      )
    }
  }

  @SuppressLint("NewApi")
  fun fromKarachiParts(
    year: Int,
    month: Int,
    dayOfMonth: Int,
    hour: Int = 0,
    minute: Int = 0,
  ): Long {
    return if (supportsJavaTime()) {
      ZonedDateTime.of(
        year,
        month.coerceIn(1, 12),
        dayOfMonth.coerceIn(1, 31),
        hour.coerceIn(0, 23),
        minute.coerceIn(0, 59),
        0,
        0,
        ZoneId.of(KARACHI_ZONE_ID),
      ).toInstant().toEpochMilli()
    } else {
      Calendar.getInstance(karachiTimeZone).apply {
        clear()
        set(year, month.coerceIn(1, 12) - 1, dayOfMonth.coerceIn(1, 31), hour.coerceIn(0, 23), minute.coerceIn(0, 59), 0)
        set(Calendar.MILLISECOND, 0)
      }.timeInMillis
    }
  }

  fun karachiMillisToUtcPickerMillis(epochMillis: Long): Long {
    val p = toKarachiParts(epochMillis)
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
      clear()
      set(p.year, p.month - 1, p.dayOfMonth)
    }.timeInMillis
  }

  fun utcPickerMillisToKarachiStartOfDay(utcMillis: Long): Long {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
      timeInMillis = utcMillis
    }
    return fromKarachiParts(
      year = utc.get(Calendar.YEAR),
      month = utc.get(Calendar.MONTH) + 1,
      dayOfMonth = utc.get(Calendar.DAY_OF_MONTH),
      hour = 0,
      minute = 0,
    )
  }

  fun utcPickerDateWithKarachiTime(utcDateMillis: Long, hour: Int, minute: Int): Long {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
      timeInMillis = utcDateMillis
    }
    return fromKarachiParts(
      year = utc.get(Calendar.YEAR),
      month = utc.get(Calendar.MONTH) + 1,
      dayOfMonth = utc.get(Calendar.DAY_OF_MONTH),
      hour = hour,
      minute = minute,
    )
  }

  @SuppressLint("NewApi")
  fun toZoneParts(epochMillis: Long, zoneId: String = KARACHI_ZONE_ID): KarachiDateTimeParts {
    val safeZone = sanitizeZoneId(zoneId)
    return if (supportsJavaTime()) {
      val zdt = Instant.ofEpochMilli(epochMillis).atZone(ZoneId.of(safeZone))
      KarachiDateTimeParts(
        year = zdt.year,
        month = zdt.monthValue,
        dayOfMonth = zdt.dayOfMonth,
        hour = zdt.hour,
        minute = zdt.minute,
      )
    } else {
      val cal = Calendar.getInstance(TimeZone.getTimeZone(safeZone)).apply {
        timeInMillis = epochMillis
      }
      KarachiDateTimeParts(
        year = cal.get(Calendar.YEAR),
        month = cal.get(Calendar.MONTH) + 1,
        dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
        hour = cal.get(Calendar.HOUR_OF_DAY),
        minute = cal.get(Calendar.MINUTE),
      )
    }
  }

  @SuppressLint("NewApi")
  fun fromZoneParts(
    year: Int,
    month: Int,
    dayOfMonth: Int,
    hour: Int = 0,
    minute: Int = 0,
    zoneId: String = KARACHI_ZONE_ID,
  ): Long {
    val safeZone = sanitizeZoneId(zoneId)
    return if (supportsJavaTime()) {
      ZonedDateTime.of(
        year,
        month.coerceIn(1, 12),
        dayOfMonth.coerceIn(1, 31),
        hour.coerceIn(0, 23),
        minute.coerceIn(0, 59),
        0,
        0,
        ZoneId.of(safeZone),
      ).toInstant().toEpochMilli()
    } else {
      Calendar.getInstance(TimeZone.getTimeZone(safeZone)).apply {
        clear()
        set(year, month.coerceIn(1, 12) - 1, dayOfMonth.coerceIn(1, 31), hour.coerceIn(0, 23), minute.coerceIn(0, 59), 0)
        set(Calendar.MILLISECOND, 0)
      }.timeInMillis
    }
  }

  @SuppressLint("NewApi")
  fun fromZoneDatePlusDays(
    year: Int,
    month: Int,
    dayOfMonth: Int,
    addDays: Int,
    hour: Int = 0,
    minute: Int = 0,
    zoneId: String = KARACHI_ZONE_ID,
  ): Long {
    val safeZone = sanitizeZoneId(zoneId)
    return if (supportsJavaTime()) {
      val baseDate = LocalDate.of(year, month.coerceIn(1, 12), dayOfMonth.coerceIn(1, 31))
        .plusDays(addDays.toLong())
      ZonedDateTime.of(
        baseDate.year,
        baseDate.monthValue,
        baseDate.dayOfMonth,
        hour.coerceIn(0, 23),
        minute.coerceIn(0, 59),
        0,
        0,
        ZoneId.of(safeZone),
      ).toInstant().toEpochMilli()
    } else {
      Calendar.getInstance(TimeZone.getTimeZone(safeZone)).apply {
        clear()
        set(year, month.coerceIn(1, 12) - 1, dayOfMonth.coerceIn(1, 31), hour.coerceIn(0, 23), minute.coerceIn(0, 59), 0)
        set(Calendar.MILLISECOND, 0)
        if (addDays != 0) {
          add(Calendar.DAY_OF_MONTH, addDays)
        }
      }.timeInMillis
    }
  }

  fun zoneMillisToUtcPickerMillis(epochMillis: Long, zoneId: String = KARACHI_ZONE_ID): Long {
    val p = toZoneParts(epochMillis, zoneId)
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
      clear()
      set(p.year, p.month - 1, p.dayOfMonth)
    }.timeInMillis
  }

  fun utcPickerDateWithZoneTime(
    utcDateMillis: Long,
    hour: Int,
    minute: Int,
    zoneId: String = KARACHI_ZONE_ID,
  ): Long {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
      timeInMillis = utcDateMillis
    }
    return fromZoneParts(
      year = utc.get(Calendar.YEAR),
      month = utc.get(Calendar.MONTH) + 1,
      dayOfMonth = utc.get(Calendar.DAY_OF_MONTH),
      hour = hour,
      minute = minute,
      zoneId = zoneId,
    )
  }

  fun formatTimeInZone(epochMillis: Long, zoneId: String = KARACHI_ZONE_ID): String {
    val p = toZoneParts(epochMillis, zoneId)
    return String.format(Locale.US, "%02d:%02d", p.hour, p.minute)
  }

  fun formatDateInZone(epochMillis: Long, zoneId: String = KARACHI_ZONE_ID): String {
    val p = toZoneParts(epochMillis, zoneId)
    val safeZone = sanitizeZoneId(zoneId)
    val cal = Calendar.getInstance(TimeZone.getTimeZone(safeZone), Locale.US).apply {
      clear()
      set(p.year, p.month - 1, p.dayOfMonth, 12, 0, 0)
    }
    val monthName = cal.getDisplayName(Calendar.MONTH, Calendar.SHORT, Locale.getDefault()) ?: ""
    return "$monthName ${p.dayOfMonth}, ${p.year}"
  }

  fun formatDateTimeCompactInZone(epochMillis: Long, zoneId: String = KARACHI_ZONE_ID): String {
    val p = toZoneParts(epochMillis, zoneId)
    val safeZone = sanitizeZoneId(zoneId)
    val cal = Calendar.getInstance(TimeZone.getTimeZone(safeZone), Locale.US).apply {
      clear()
      set(p.year, p.month - 1, p.dayOfMonth, 12, 0, 0)
    }
    val monthName = cal.getDisplayName(Calendar.MONTH, Calendar.SHORT, Locale.getDefault()) ?: ""
    return String.format(Locale.getDefault(), "%s %d · %02d:%02d", monthName, p.dayOfMonth, p.hour, p.minute)
  }

  @SuppressLint("NewApi")
  fun sanitizeZoneId(zoneId: String?): String {
    val candidate = zoneId?.trim().orEmpty()
    if (candidate.isEmpty()) return KARACHI_ZONE_ID
    return if (supportsJavaTime()) {
      runCatching { ZoneId.of(candidate).id }.getOrDefault(KARACHI_ZONE_ID)
    } else {
      val tz = TimeZone.getTimeZone(candidate)
      if (tz.id == "GMT" && !candidate.equals("GMT", ignoreCase = true) && !candidate.equals("UTC", ignoreCase = true)) {
        KARACHI_ZONE_ID
      } else {
        tz.id
      }
    }
  }

  private fun supportsJavaTime(): Boolean {
    // On host JVM tests Build.VERSION.SDK_INT is 0 and java.time is present on JDK 11+.
    return Build.VERSION.SDK_INT == 0 || Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
  }
}
