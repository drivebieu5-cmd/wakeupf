package com.example

import com.example.data.ClockDisplayMode
import com.example.data.ClockDisplaySettings
import com.example.data.DisplayTimeWindow
import com.example.display.ClockDisplayScheduleCalculator
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClockDisplayScheduleTest {

  @Test
  fun serializationRoundTrip_preservesMultipleWindows() {
    val windows = listOf(
      DisplayTimeWindow(1, 5, 0, 7, 0, enabled = true),
      DisplayTimeWindow(2, 22, 15, 6, 30, enabled = false),
    )
    val serialized = DisplayTimeWindow.serializeList(windows)
    val restored = DisplayTimeWindow.deserializeList(serialized)
    assertEquals(windows, restored)
  }

  @Test
  fun singleWindow_detectsActiveAndInactiveTimes() {
    val settings = ClockDisplaySettings(
      enabled = true,
      mode = ClockDisplayMode.SINGLE_WINDOW,
      singleWindow = DisplayTimeWindow(1, 5, 0, 7, 0, true),
    )

    val inside = Calendar.getInstance().apply {
      set(2026, Calendar.DECEMBER, 31, 6, 0, 0)
    }.timeInMillis
    val outside = Calendar.getInstance().apply {
      set(2026, Calendar.DECEMBER, 31, 10, 0, 0)
    }.timeInMillis

    assertTrue(ClockDisplayScheduleCalculator.isDisplayActiveNow(settings, inside))
    assertFalse(ClockDisplayScheduleCalculator.isDisplayActiveNow(settings, outside))
  }

  @Test
  fun overnightWindow_handlesMidnightCrossing() {
    val settings = ClockDisplaySettings(
      enabled = true,
      mode = ClockDisplayMode.SINGLE_WINDOW,
      singleWindow = DisplayTimeWindow(1, 22, 0, 6, 0, true),
    )

    val lateNight = Calendar.getInstance().apply {
      set(2026, Calendar.DECEMBER, 31, 23, 30, 0)
    }.timeInMillis
    val earlyMorning = Calendar.getInstance().apply {
      set(2027, Calendar.JANUARY, 1, 2, 15, 0)
    }.timeInMillis
    val afternoon = Calendar.getInstance().apply {
      set(2027, Calendar.JANUARY, 1, 14, 0, 0)
    }.timeInMillis

    assertTrue(ClockDisplayScheduleCalculator.isDisplayActiveNow(settings, lateNight))
    assertTrue(ClockDisplayScheduleCalculator.isDisplayActiveNow(settings, earlyMorning))
    assertFalse(ClockDisplayScheduleCalculator.isDisplayActiveNow(settings, afternoon))
  }

  @Test
  fun multipleWindows_selectsSoonestEnabledStartEvent() {
    val settings = ClockDisplaySettings(
      enabled = true,
      mode = ClockDisplayMode.MULTIPLE_WINDOWS,
      multipleWindows = listOf(
        DisplayTimeWindow(1, 5, 0, 7, 0, enabled = true),
        DisplayTimeWindow(2, 12, 0, 13, 0, enabled = false),
        DisplayTimeWindow(3, 18, 30, 20, 0, enabled = true),
      ),
    )

    val now = Calendar.getInstance().apply {
      set(2026, Calendar.DECEMBER, 31, 9, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val nextStart = ClockDisplayScheduleCalculator.findNextStartEvent(settings, now)
    assertNotNull(nextStart)
    assertEquals(3, nextStart?.window?.id) // 12:00 disabled, so 18:30 is next
  }

  @Test
  fun alwaysOnMode_isAlwaysActiveWhenEnabled() {
    val settings = ClockDisplaySettings(enabled = true, mode = ClockDisplayMode.ALWAYS_ON)
    assertTrue(ClockDisplayScheduleCalculator.isDisplayActiveNow(settings, System.currentTimeMillis()))

    val disabled = settings.copy(enabled = false)
    assertFalse(ClockDisplayScheduleCalculator.isDisplayActiveNow(disabled, System.currentTimeMillis()))
  }

  @Test
  fun contiguousWindows_chainEndTimeSeamlessly() {
    val settings = ClockDisplaySettings(
      enabled = true,
      mode = ClockDisplayMode.MULTIPLE_WINDOWS,
      multipleWindows = listOf(
        DisplayTimeWindow(1, 5, 0, 7, 0, enabled = true),
        DisplayTimeWindow(2, 7, 0, 9, 0, enabled = true),
      ),
    )
    val now = Calendar.getInstance().apply {
      set(2026, Calendar.DECEMBER, 31, 6, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val expectedEnd = Calendar.getInstance().apply {
      set(2026, Calendar.DECEMBER, 31, 9, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val endEvent = ClockDisplayScheduleCalculator.findNextEndEvent(settings, now)
    assertEquals(expectedEnd, endEvent?.triggerMillis)
  }
}
