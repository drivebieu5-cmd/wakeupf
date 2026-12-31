package com.example.alarm

import com.example.data.AlarmConfig
import com.example.data.VolumeSettings
import java.text.Normalizer
import java.util.Calendar
import java.util.Locale

data class CrescendoStep(
  val elapsedSeconds: Int,
  val volumePercent: Int,
)

object AlarmTimeCalculator {

  /**
   * Computes the next exact epoch millis when [hour]:[minute]:00 will fire strictly after [nowMillis].
   */
  fun computeNextTriggerMillis(hour: Int, minute: Int, nowMillis: Long): Long {
    val safeHour = hour.coerceIn(0, 23)
    val safeMinute = minute.coerceIn(0, 59)
    val cal = Calendar.getInstance().apply {
      timeInMillis = nowMillis
      set(Calendar.HOUR_OF_DAY, safeHour)
      set(Calendar.MINUTE, safeMinute)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
      if (timeInMillis <= nowMillis) {
        add(Calendar.DAY_OF_YEAR, 1)
      }
    }
    return cal.timeInMillis
  }

  /**
   * Returns a concise Vietnamese countdown string like "Còn 5 giờ 12 phút".
   */
  fun formatCountdownVi(triggerMillis: Long, nowMillis: Long): String {
    val diffMillis = (triggerMillis - nowMillis).coerceAtLeast(0L)
    val totalSeconds = (diffMillis + 999L) / 1000L
    if (totalSeconds < 60L) {
      return "Còn $totalSeconds giây"
    }
    val totalMinutes = totalSeconds / 60L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
      hours == 0L -> "Còn $minutes phút"
      minutes == 0L -> "Còn $hours giờ"
      else -> "Còn $hours giờ $minutes phút"
    }
  }

  /**
   * Formats full Vietnamese day of week, day, month, year from [epochMillis].
   * Example: "Thứ Năm, 31 tháng 12, 2026"
   */
  fun formatVietnameseDate(epochMillis: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = epochMillis }
    val dayOfWeek = when (cal.get(Calendar.DAY_OF_WEEK)) {
      Calendar.SUNDAY -> "Chủ Nhật"
      Calendar.MONDAY -> "Thứ Hai"
      Calendar.TUESDAY -> "Thứ Ba"
      Calendar.WEDNESDAY -> "Thứ Tư"
      Calendar.THURSDAY -> "Thứ Năm"
      Calendar.FRIDAY -> "Thứ Sáu"
      Calendar.SATURDAY -> "Thứ Bảy"
      else -> ""
    }
    val day = cal.get(Calendar.DAY_OF_MONTH)
    val month = cal.get(Calendar.MONTH) + 1
    val year = cal.get(Calendar.YEAR)
    return "$dayOfWeek, $day tháng $month, $year"
  }

  fun formatVietnameseShortDay(epochMillis: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = epochMillis }
    val day = cal.get(Calendar.DAY_OF_MONTH)
    val month = cal.get(Calendar.MONTH) + 1
    val year = cal.get(Calendar.YEAR)
    return "%02d/%02d/%04d".format(day, month, year)
  }

  /**
   * Finds the soonest upcoming enabled alarm.
   */
  fun findNextEnabledAlarm(alarms: List<AlarmConfig>, nowMillis: Long): Pair<AlarmConfig, Long>? =
    alarms
      .filter { it.enabled }
      .map { alarm -> alarm to computeNextTriggerMillis(alarm.hour, alarm.minute, nowMillis) }
      .minByOrNull { it.second }

  /**
   * Calculates volume percentage (10..100) for a given elapsed second count during alarm playback.
   */
  fun computeVolumePercentAt(elapsedSeconds: Int, settings: VolumeSettings): Int {
    val safe = settings.normalized()
    if (!safe.crescendoEnabled) return 100
    val steps = (elapsedSeconds.coerceAtLeast(0)) / safe.intervalSeconds
    return (safe.startVolumePercent + steps * safe.stepPercent).coerceIn(1, 100)
  }

  /**
   * Generates the full ramp schedule from start volume up to 100%.
   */
  fun buildCrescendoTimeline(settings: VolumeSettings): List<CrescendoStep> {
    val safe = settings.normalized()
    if (!safe.crescendoEnabled) {
      return listOf(CrescendoStep(0, 100))
    }
    val result = mutableListOf<CrescendoStep>()
    var currentVol = safe.startVolumePercent
    var elapsed = 0
    while (currentVol < 100 && result.size < 30) {
      result.add(CrescendoStep(elapsed, currentVol))
      elapsed += safe.intervalSeconds
      currentVol = (currentVol + safe.stepPercent).coerceAtMost(100)
    }
    result.add(CrescendoStep(elapsed, 100))
    return result
  }

  /**
   * Strips Vietnamese diacritics and punctuation before matching voice commands.
   */
  fun normalizeVietnamese(input: String): String {
    val decomposed = Normalizer.normalize(input.lowercase(Locale.ROOT), Normalizer.Form.NFD)
    return decomposed
      .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
      .replace('đ', 'd')
      .replace(Regex("[^a-z0-9\\s]"), " ")
      .replace(Regex("\\s+"), " ")
      .trim()
  }

  /**
   * Stops the alarm whenever speech recognition hears "tắt" or the common
   * misrecognition "tết". Match as a substring so punctuation and attached words
   * do not prevent dismissal.
   */
  fun matchesDismissPhrase(candidates: List<String>): Boolean {
    // Android returns alternative hypotheses after the primary result. Never
    // dismiss because a lower-confidence alternative happens to contain tat/tet.
    val primary = candidates.firstOrNull() ?: return false
    val normalized = normalizeVietnamese(primary)
    return normalized.contains("tat") || normalized.contains("tet")
  }
}
