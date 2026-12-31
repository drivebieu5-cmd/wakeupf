package com.example

import com.example.alarm.AlarmTimeCalculator
import com.example.data.AlarmConfig
import com.example.data.VolumeSettings
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WakeUpAlarmLogicTest {

  @Test
  fun computeNextTrigger_sameDayWhenInFuture() {
    val now = Calendar.getInstance().apply {
      set(2026, Calendar.DECEMBER, 31, 4, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val trigger = AlarmTimeCalculator.computeNextTriggerMillis(5, 30, now)
    val expected = Calendar.getInstance().apply {
      set(2026, Calendar.DECEMBER, 31, 5, 30, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    assertEquals(expected, trigger)
  }

  @Test
  fun computeNextTrigger_nextDayWhenAlreadyPassed() {
    val now = Calendar.getInstance().apply {
      set(2026, Calendar.DECEMBER, 31, 7, 15, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val trigger = AlarmTimeCalculator.computeNextTriggerMillis(6, 0, now)
    val expected = Calendar.getInstance().apply {
      set(2027, Calendar.JANUARY, 1, 6, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    assertEquals(expected, trigger)
  }

  @Test
  fun crescendoVolume_defaultRampFrom10By10Every5Seconds() {
    val defaults = VolumeSettings()
    assertEquals(10, AlarmTimeCalculator.computeVolumePercentAt(0, defaults))
    assertEquals(10, AlarmTimeCalculator.computeVolumePercentAt(4, defaults))
    assertEquals(20, AlarmTimeCalculator.computeVolumePercentAt(5, defaults))
    assertEquals(30, AlarmTimeCalculator.computeVolumePercentAt(10, defaults))
    assertEquals(100, AlarmTimeCalculator.computeVolumePercentAt(45, defaults))
    assertEquals(100, AlarmTimeCalculator.computeVolumePercentAt(120, defaults))

    val timeline = AlarmTimeCalculator.buildCrescendoTimeline(defaults)
    assertEquals(10, timeline.first().volumePercent)
    assertEquals(0, timeline.first().elapsedSeconds)
    assertEquals(100, timeline.last().volumePercent)
    assertEquals(45, timeline.last().elapsedSeconds)
  }

  @Test
  fun crescendoVolume_disabledPlaysAt100Percent() {
    val disabled = VolumeSettings(crescendoEnabled = false, startVolumePercent = 10)
    assertEquals(100, AlarmTimeCalculator.computeVolumePercentAt(0, disabled))
    assertEquals(1, AlarmTimeCalculator.buildCrescendoTimeline(disabled).size)
  }

  @Test
  fun voiceDismissMatcher_acceptsVietnameseWithOrWithoutDiacritics() {
    assertTrue(AlarmTimeCalculator.matchesDismissPhrase(listOf("ok tắt chuông đi")))
    assertTrue(AlarmTimeCalculator.matchesDismissPhrase(listOf("được rồi, tắt giúp tôi")))
    assertTrue(AlarmTimeCalculator.matchesDismissPhrase(listOf("làm ơn tắt đi")))
    assertTrue(AlarmTimeCalculator.matchesDismissPhrase(listOf("tết")))
    assertTrue(AlarmTimeCalculator.matchesDismissPhrase(listOf("xin tết giúp tôi")))
    assertTrue(AlarmTimeCalculator.matchesDismissPhrase(listOf("nghe thấy từ tắt nhé")))
    assertFalse(AlarmTimeCalculator.matchesDismissPhrase(listOf("xin chào buổi sáng")))
    assertFalse(AlarmTimeCalculator.matchesDismissPhrase(listOf("tôi biết rồi")))
    assertFalse(
      AlarmTimeCalculator.matchesDismissPhrase(listOf("tôi biết rồi", "tắt")),
    )
    assertTrue(
      AlarmTimeCalculator.matchesDismissPhrase(listOf("tắt", "tôi biết rồi")),
    )
    assertFalse(AlarmTimeCalculator.matchesDismissPhrase(listOf("bật đèn lên")))
    assertFalse(AlarmTimeCalculator.matchesDismissPhrase(emptyList()))
  }

  @Test
  fun formatVietnameseDate_matchesExpectedFormat() {
    val cal = Calendar.getInstance().apply {
      set(2026, Calendar.DECEMBER, 31, 6, 0, 0)
    }
    assertEquals("Thứ Năm, 31 tháng 12, 2026", AlarmTimeCalculator.formatVietnameseDate(cal.timeInMillis))
  }

  @Test
  fun findNextEnabledAlarm_ignoresDisabledAlarms() {
    val now = Calendar.getInstance().apply {
      set(2026, Calendar.DECEMBER, 31, 5, 0, 0)
    }.timeInMillis
    val a1 = AlarmConfig(1, "Nhắc nhở lần 1", 5, 30, enabled = false)
    val a2 = AlarmConfig(2, "Báo thức chính", 6, 0, enabled = true)
    val next = AlarmTimeCalculator.findNextEnabledAlarm(listOf(a1, a2), now)
    assertEquals(2, next?.first?.id)
  }
}
