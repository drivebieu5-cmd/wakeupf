package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val Context.wakeUpDataStore: DataStore<Preferences> by preferencesDataStore(name = "wakeup_settings")

class WakeUpRepository(private val context: Context) {

  private object Keys {
    // Alarm 1 (default 05:30)
    val A1_LABEL = stringPreferencesKey("alarm1_label")
    val A1_HOUR = intPreferencesKey("alarm1_hour")
    val A1_MINUTE = intPreferencesKey("alarm1_minute")
    val A1_ENABLED = booleanPreferencesKey("alarm1_enabled")
    val A1_URI = stringPreferencesKey("alarm1_ringtone_uri")
    val A1_NAME = stringPreferencesKey("alarm1_ringtone_name")
    val A1_MODE = stringPreferencesKey("alarm1_playback_mode")
    val A1_AUTO_STOP = intPreferencesKey("alarm1_auto_stop_seconds")

    // Alarm 2 (default 06:00)
    val A2_LABEL = stringPreferencesKey("alarm2_label")
    val A2_HOUR = intPreferencesKey("alarm2_hour")
    val A2_MINUTE = intPreferencesKey("alarm2_minute")
    val A2_ENABLED = booleanPreferencesKey("alarm2_enabled")
    val A2_URI = stringPreferencesKey("alarm2_ringtone_uri")
    val A2_NAME = stringPreferencesKey("alarm2_ringtone_name")
    val A2_MODE = stringPreferencesKey("alarm2_playback_mode")
    val A2_AUTO_STOP = intPreferencesKey("alarm2_auto_stop_seconds")

    // Crescendo volume
    val VOL_CRESCENDO = booleanPreferencesKey("vol_crescendo_enabled")
    val VOL_START = intPreferencesKey("vol_start_percent")
    val VOL_INTERVAL = intPreferencesKey("vol_interval_seconds")
    val VOL_STEP = intPreferencesKey("vol_step_percent")

    // Appearance
    val BG_PRESET = stringPreferencesKey("bg_preset_id")
    val BG_COLOR = longPreferencesKey("bg_color_argb")
    val IS_DARK = booleanPreferencesKey("is_dark_theme")
    val ACCENT_COLOR = longPreferencesKey("accent_color_argb")
    val CLOCK_FONT = stringPreferencesKey("clock_font_id")
    val DATE_FONT = stringPreferencesKey("date_font_id")
    val CLOCK_SIZE = floatPreferencesKey("clock_size_sp")
    val DATE_SIZE = floatPreferencesKey("date_size_sp")
    val TEXT_COLOR = longPreferencesKey("text_color_argb")
    val FONT_WEIGHT = intPreferencesKey("font_weight_level")

    // Voice dismiss
    val VOICE_DISMISS = booleanPreferencesKey("voice_dismiss_enabled")

    // Clock display schedule mode
    val DISP_ENABLED = booleanPreferencesKey("display_schedule_enabled")
    val DISP_MODE = stringPreferencesKey("display_schedule_mode")
    val DISP_SINGLE = stringPreferencesKey("display_single_window")
    val DISP_MULTI = stringPreferencesKey("display_multiple_windows")
    val DISP_BG_PRESET = stringPreferencesKey("display_bg_preset_id")
    val DISP_BG_COLOR = longPreferencesKey("display_bg_color_argb")
    val DISP_TEXT_COLOR = longPreferencesKey("display_text_color_argb")
    val DISP_ACCENT_COLOR = longPreferencesKey("display_accent_color_argb")
    val DISP_IS_DARK = booleanPreferencesKey("display_is_dark_theme")
    val DISP_CLOCK_FONT = stringPreferencesKey("display_clock_font_id")
    val DISP_CLOCK_SIZE = floatPreferencesKey("display_clock_size_sp")
    val DISP_BRIGHTNESS = intPreferencesKey("display_brightness_percent")
    val DISP_LANDSCAPE = booleanPreferencesKey("display_landscape_mode")
  }

  val stateFlow: Flow<WakeUpState> =
    context.wakeUpDataStore.data
      .catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
      }
      .map { prefs -> prefs.toWakeUpState() }

  suspend fun getCurrentState(): WakeUpState = stateFlow.first()

  suspend fun saveAlarm(alarm: AlarmConfig) {
    context.wakeUpDataStore.edit { prefs ->
      if (alarm.id == WakeUpState.ALARM_ID_1) {
        prefs[Keys.A1_LABEL] = alarm.label
        prefs[Keys.A1_HOUR] = alarm.hour.coerceIn(0, 23)
        prefs[Keys.A1_MINUTE] = alarm.minute.coerceIn(0, 59)
        prefs[Keys.A1_ENABLED] = alarm.enabled
        prefs[Keys.A1_URI] = alarm.ringtoneUri
        prefs[Keys.A1_NAME] = alarm.ringtoneName
        prefs[Keys.A1_MODE] = alarm.playbackMode.key
        prefs[Keys.A1_AUTO_STOP] = alarm.autoDismissAfterSeconds.coerceIn(0, 3600)
      } else {
        prefs[Keys.A2_LABEL] = alarm.label
        prefs[Keys.A2_HOUR] = alarm.hour.coerceIn(0, 23)
        prefs[Keys.A2_MINUTE] = alarm.minute.coerceIn(0, 59)
        prefs[Keys.A2_ENABLED] = alarm.enabled
        prefs[Keys.A2_URI] = alarm.ringtoneUri
        prefs[Keys.A2_NAME] = alarm.ringtoneName
        prefs[Keys.A2_MODE] = alarm.playbackMode.key
        prefs[Keys.A2_AUTO_STOP] = alarm.autoDismissAfterSeconds.coerceIn(0, 3600)
      }
    }
  }

  suspend fun saveVolumeSettings(settings: VolumeSettings) {
    val safe = settings.normalized()
    context.wakeUpDataStore.edit { prefs ->
      prefs[Keys.VOL_CRESCENDO] = safe.crescendoEnabled
      prefs[Keys.VOL_START] = safe.startVolumePercent
      prefs[Keys.VOL_INTERVAL] = safe.intervalSeconds
      prefs[Keys.VOL_STEP] = safe.stepPercent
    }
  }

  suspend fun saveAppearanceSettings(settings: AppearanceSettings) {
    context.wakeUpDataStore.edit { prefs ->
      prefs[Keys.BG_PRESET] = settings.backgroundPresetId
      prefs[Keys.BG_COLOR] = settings.backgroundColorArgb
      prefs[Keys.IS_DARK] = settings.isDarkTheme
      prefs[Keys.ACCENT_COLOR] = settings.accentColorArgb
      prefs[Keys.CLOCK_FONT] = settings.clockFontId
      prefs[Keys.DATE_FONT] = settings.dateFontId
      prefs[Keys.CLOCK_SIZE] = settings.clockSizeSp.coerceIn(40f, 180f)
      prefs[Keys.DATE_SIZE] = settings.dateSizeSp.coerceIn(13f, 26f)
      prefs[Keys.TEXT_COLOR] = settings.textColorArgb
      prefs[Keys.FONT_WEIGHT] = settings.fontWeightLevel.coerceIn(0, 5)
    }
  }

  suspend fun setVoiceDismissEnabled(enabled: Boolean) {
    context.wakeUpDataStore.edit { prefs ->
      prefs[Keys.VOICE_DISMISS] = enabled
    }
  }

  suspend fun saveClockDisplaySettings(settings: ClockDisplaySettings) {
    context.wakeUpDataStore.edit { prefs ->
      prefs[Keys.DISP_ENABLED] = settings.enabled
      prefs[Keys.DISP_MODE] = settings.mode.key
      prefs[Keys.DISP_SINGLE] = settings.singleWindow.serialize()
      prefs[Keys.DISP_MULTI] = DisplayTimeWindow.serializeList(settings.multipleWindows)
      prefs[Keys.DISP_BG_PRESET] = settings.backgroundPresetId
      prefs[Keys.DISP_BG_COLOR] = settings.backgroundColorArgb
      prefs[Keys.DISP_TEXT_COLOR] = settings.textColorArgb
      prefs[Keys.DISP_ACCENT_COLOR] = settings.accentColorArgb
      prefs[Keys.DISP_IS_DARK] = settings.isDarkTheme
      prefs[Keys.DISP_CLOCK_FONT] = settings.clockFontId
      prefs[Keys.DISP_CLOCK_SIZE] = settings.clockSizeSp.coerceIn(40f, 220f)
      prefs[Keys.DISP_BRIGHTNESS] = settings.brightnessPercent.coerceIn(1, 100)
      prefs[Keys.DISP_LANDSCAPE] = settings.landscapeMode
    }
  }

  private fun Preferences.toWakeUpState(): WakeUpState {
    val default1 = WakeUpState.defaultAlarm1()
    val default2 = WakeUpState.defaultAlarm2()
    val defaultVol = VolumeSettings()
    val defaultApp = AppearanceSettings()

    return WakeUpState(
      alarm1 = AlarmConfig(
        id = WakeUpState.ALARM_ID_1,
        label = this[Keys.A1_LABEL] ?: default1.label,
        hour = (this[Keys.A1_HOUR] ?: default1.hour).coerceIn(0, 23),
        minute = (this[Keys.A1_MINUTE] ?: default1.minute).coerceIn(0, 59),
        enabled = this[Keys.A1_ENABLED] ?: default1.enabled,
        ringtoneUri = this[Keys.A1_URI] ?: default1.ringtoneUri,
        ringtoneName = this[Keys.A1_NAME] ?: default1.ringtoneName,
        playbackMode = RingtonePlaybackMode.fromKey(this[Keys.A1_MODE]),
        autoDismissAfterSeconds = (this[Keys.A1_AUTO_STOP] ?: default1.autoDismissAfterSeconds).coerceIn(0, 3600),
      ),
      alarm2 = AlarmConfig(
        id = WakeUpState.ALARM_ID_2,
        label = this[Keys.A2_LABEL] ?: default2.label,
        hour = (this[Keys.A2_HOUR] ?: default2.hour).coerceIn(0, 23),
        minute = (this[Keys.A2_MINUTE] ?: default2.minute).coerceIn(0, 59),
        enabled = this[Keys.A2_ENABLED] ?: default2.enabled,
        ringtoneUri = this[Keys.A2_URI] ?: default2.ringtoneUri,
        ringtoneName = this[Keys.A2_NAME] ?: default2.ringtoneName,
        playbackMode = RingtonePlaybackMode.fromKey(this[Keys.A2_MODE]),
        autoDismissAfterSeconds = (this[Keys.A2_AUTO_STOP] ?: default2.autoDismissAfterSeconds).coerceIn(0, 3600),
      ),
      volumeSettings = VolumeSettings(
        crescendoEnabled = this[Keys.VOL_CRESCENDO] ?: defaultVol.crescendoEnabled,
        startVolumePercent = (this[Keys.VOL_START] ?: defaultVol.startVolumePercent).coerceIn(10, 100),
        intervalSeconds = (this[Keys.VOL_INTERVAL] ?: defaultVol.intervalSeconds).coerceIn(1, 60),
        stepPercent = (this[Keys.VOL_STEP] ?: defaultVol.stepPercent).coerceIn(5, 50),
      ),
      appearanceSettings = AppearanceSettings(
        backgroundPresetId = this[Keys.BG_PRESET] ?: defaultApp.backgroundPresetId,
        backgroundColorArgb = this[Keys.BG_COLOR] ?: defaultApp.backgroundColorArgb,
        isDarkTheme = this[Keys.IS_DARK] ?: defaultApp.isDarkTheme,
        accentColorArgb = this[Keys.ACCENT_COLOR] ?: defaultApp.accentColorArgb,
        clockFontId = this[Keys.CLOCK_FONT] ?: defaultApp.clockFontId,
        dateFontId = this[Keys.DATE_FONT] ?: defaultApp.dateFontId,
        clockSizeSp = (this[Keys.CLOCK_SIZE] ?: defaultApp.clockSizeSp).coerceIn(40f, 180f),
        dateSizeSp = (this[Keys.DATE_SIZE] ?: defaultApp.dateSizeSp).coerceIn(13f, 26f),
        textColorArgb = this[Keys.TEXT_COLOR] ?: defaultApp.textColorArgb,
        fontWeightLevel = (this[Keys.FONT_WEIGHT] ?: defaultApp.fontWeightLevel).coerceIn(0, 5),
      ),
      clockDisplaySettings = ClockDisplaySettings(
        enabled = this[Keys.DISP_ENABLED] ?: true,
        mode = ClockDisplayMode.fromKey(this[Keys.DISP_MODE]),
        singleWindow = DisplayTimeWindow.deserializeList(this[Keys.DISP_SINGLE])
          .firstOrNull() ?: DisplayTimeWindow.defaultSingleWindow(),
        multipleWindows = DisplayTimeWindow.deserializeList(this[Keys.DISP_MULTI]),
        backgroundPresetId = this[Keys.DISP_BG_PRESET] ?: "amoled",
        backgroundColorArgb = this[Keys.DISP_BG_COLOR] ?: 0xFF000000,
        textColorArgb = this[Keys.DISP_TEXT_COLOR] ?: 0xFFF5F2EA,
        accentColorArgb = this[Keys.DISP_ACCENT_COLOR] ?: 0xFFFFB74D,
        isDarkTheme = this[Keys.DISP_IS_DARK] ?: true,
        clockFontId = this[Keys.DISP_CLOCK_FONT] ?: ClockFontOption.BARLOW_CONDENSED.id,
        clockSizeSp = (this[Keys.DISP_CLOCK_SIZE] ?: 110f).coerceIn(40f, 220f),
        brightnessPercent = (this[Keys.DISP_BRIGHTNESS] ?: 15).coerceIn(1, 100),
        landscapeMode = this[Keys.DISP_LANDSCAPE] ?: false,
      ),
      voiceDismissEnabled = this[Keys.VOICE_DISMISS] ?: true,
    )
  }
}
