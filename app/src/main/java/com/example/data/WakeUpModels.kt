package com.example.data

import androidx.annotation.FontRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.example.R

enum class RingtonePlaybackMode(val key: String, val labelVi: String, val shortLabelVi: String) {
  FIRST_10_SECONDS(
    key = "first_10s",
    labelVi = "Phát 10 giây đầu tiên",
    shortLabelVi = "10 giây đầu",
  ),
  FULL_FILE(
    key = "full_file",
    labelVi = "Phát toàn bộ file",
    shortLabelVi = "Toàn bộ file",
  );

  companion object {
    fun fromKey(key: String?): RingtonePlaybackMode =
      entries.firstOrNull { it.key == key } ?: FULL_FILE
  }
}

enum class ClockFontOption(
  val id: String,
  val displayName: String,
  val styleNote: String,
  @param:FontRes val fontRes: Int,
) {
  SPACE_GROTESK("space_grotesk", "Space Grotesk", "Hiện đại", R.font.space_grotesk),
  JETBRAINS_MONO("jetbrains_mono", "JetBrains Mono", "Điện tử", R.font.jetbrains_mono),
  BARLOW_CONDENSED("barlow_condensed", "Barlow Condensed", "Đồng hồ LED", R.font.barlow_condensed),
  OSWALD("oswald", "Oswald", "Cô đọng", R.font.oswald),
  BE_VIETNAM_PRO("be_vietnam_pro", "Be Vietnam Pro", "Tối giản", R.font.be_vietnam_pro),
  PLAYFAIR_DISPLAY("playfair_display", "Playfair Display", "Cổ điển", R.font.playfair_display);

  companion object {
    fun fromId(id: String?): ClockFontOption =
      entries.firstOrNull { it.id == id } ?: SPACE_GROTESK
  }
}

enum class DateFontOption(
  val id: String,
  val displayName: String,
  @param:FontRes val fontRes: Int,
) {
  BE_VIETNAM_PRO("be_vietnam_pro", "Be Vietnam Pro", R.font.be_vietnam_pro),
  PLUS_JAKARTA_SANS("plus_jakarta_sans", "Plus Jakarta Sans", R.font.plus_jakarta_sans),
  SPACE_GROTESK("space_grotesk", "Space Grotesk", R.font.space_grotesk),
  JETBRAINS_MONO("jetbrains_mono", "JetBrains Mono", R.font.jetbrains_mono),
  PLAYFAIR_DISPLAY("playfair_display", "Playfair Display", R.font.playfair_display);

  companion object {
    fun fromId(id: String?): DateFontOption =
      entries.firstOrNull { it.id == id } ?: BE_VIETNAM_PRO
  }
}

enum class FontWeightOption(val level: Int, val labelVi: String, val composeWeight: FontWeight) {
  LIGHT(0, "Mỏng", FontWeight.Light),
  NORMAL(1, "Thường", FontWeight.Normal),
  MEDIUM(2, "Vừa", FontWeight.Medium),
  SEMI_BOLD(3, "Hơi đậm", FontWeight.SemiBold),
  BOLD(4, "Đậm", FontWeight.Bold),
  EXTRA_BOLD(5, "Rất đậm", FontWeight.ExtraBold);

  companion object {
    fun fromLevel(level: Int?): FontWeightOption =
      entries.firstOrNull { it.level == level } ?: SEMI_BOLD
  }
}

enum class BackgroundCategory(val labelVi: String) {
  DARK("Nền tối"),
  LIGHT("Nền sáng"),
  SOLID("Màu đơn sắc"),
}

data class BackgroundPreset(
  val id: String,
  val nameVi: String,
  val category: BackgroundCategory,
  val bgColorArgb: Long,
  val suggestedTextArgb: Long,
  val accentArgb: Long,
  val isDark: Boolean,
)

object ThemePresets {
  val backgrounds: List<BackgroundPreset> = listOf(
    // Dark presets
    BackgroundPreset("obsidian", "Đêm sâu", BackgroundCategory.DARK, 0xFF0B0D12, 0xFFF5F2EA, 0xFFFFB74D, true),
    BackgroundPreset("amoled", "Đen tuyền", BackgroundCategory.DARK, 0xFF000000, 0xFFFFFFFF, 0xFFFFB74D, true),
    BackgroundPreset("navy", "Hải quân", BackgroundCategory.DARK, 0xFF0A1628, 0xFFF0F4FA, 0xFF64B5F6, true),
    BackgroundPreset("forest", "Rừng đêm", BackgroundCategory.DARK, 0xFF0B1A15, 0xFFEDF7F2, 0xFF66BB9A, true),
    BackgroundPreset("warm_charcoal", "Than ấm", BackgroundCategory.DARK, 0xFF161210, 0xFFFBF3E8, 0xFFFFA756, true),
    BackgroundPreset("plum", "Mận trầm", BackgroundCategory.DARK, 0xFF1A0F1D, 0xFFF8EEF9, 0xFFE598D6, true),
    // Light presets
    BackgroundPreset("ivory", "Giấy ngà", BackgroundCategory.LIGHT, 0xFFFAF6F0, 0xFF1B1917, 0xFFD97706, false),
    BackgroundPreset("pure_light", "Trắng tinh", BackgroundCategory.LIGHT, 0xFFFFFFFF, 0xFF121417, 0xFFEA580C, false),
    BackgroundPreset("mist_blue", "Sương xanh", BackgroundCategory.LIGHT, 0xFFEDF3F8, 0xFF102030, 0xFF2563EB, false),
    BackgroundPreset("warm_sand", "Cát ấm", BackgroundCategory.LIGHT, 0xFFF4ECE1, 0xFF261C14, 0xFFC2410C, false),
    BackgroundPreset("cool_silver", "Bạc mát", BackgroundCategory.LIGHT, 0xFFEEF1F4, 0xFF17202A, 0xFF0F766E, false),
    BackgroundPreset("soft_lavender", "Oải hương", BackgroundCategory.LIGHT, 0xFFF3EFFA, 0xFF231934, 0xFF7C3AED, false),
    // Solid colors
    BackgroundPreset("solid_crimson", "Đỏ rượu", BackgroundCategory.SOLID, 0xFF3E121A, 0xFFFFF1F2, 0xFFFB7185, true),
    BackgroundPreset("solid_teal", "Xanh cổ vịt", BackgroundCategory.SOLID, 0xFF0E3A40, 0xFFECFDFB, 0xFF5EEAD4, true),
    BackgroundPreset("solid_cobalt", "Xanh coban", BackgroundCategory.SOLID, 0xFF142F6E, 0xFFEFF6FF, 0xFF93C5FD, true),
    BackgroundPreset("solid_amber", "Hổ phách", BackgroundCategory.SOLID, 0xFF4A2809, 0xFFFFF7ED, 0xFFFDBA74, true),
    BackgroundPreset("solid_olive", "Xanh ô liu", BackgroundCategory.SOLID, 0xFF2A3618, 0xFFF7FEE7, 0xFFBEF264, true),
    BackgroundPreset("solid_slate", "Xám đá", BackgroundCategory.SOLID, 0xFF2B323C, 0xFFF8FAFC, 0xFFFBBF24, true),
  )

  val textColors: List<Pair<String, Long>> = listOf(
    "Trắng ngà" to 0xFFF5F2EA,
    "Trắng sáng" to 0xFFFFFFFF,
    "Vàng hổ phách" to 0xFFFFC15E,
    "Xanh băng" to 0xFF9AD5FF,
    "Xanh bạc hà" to 0xFF8BE4BE,
    "Hồng phấn" to 0xFFFBB6CE,
    "Cam bình minh" to 0xFFFF9F68,
    "Đen than" to 0xFF16181D,
    "Nâu đậm" to 0xFF2B1F16,
    "Xanh navy" to 0xFF10243E,
    "Đỏ trầm" to 0xFF5C1520,
    "Tím đậm" to 0xFF2E1A47,
  )

  fun findPreset(id: String): BackgroundPreset =
    backgrounds.firstOrNull { it.id == id } ?: backgrounds.first()
}

data class AlarmConfig(
  val id: Int,
  val label: String,
  val hour: Int,
  val minute: Int,
  val enabled: Boolean,
  val ringtoneUri: String = "",
  val ringtoneName: String = "",
  val playbackMode: RingtonePlaybackMode = RingtonePlaybackMode.FULL_FILE,
  val autoDismissAfterSeconds: Int = 0,
) {
  val formattedTime: String
    get() = "%02d:%02d".format(hour, minute)
}

data class VolumeSettings(
  val crescendoEnabled: Boolean = true,
  val startVolumePercent: Int = 10,
  val intervalSeconds: Int = 5,
  val stepPercent: Int = 10,
) {
  fun normalized(): VolumeSettings = copy(
    startVolumePercent = startVolumePercent.coerceIn(10, 100),
    intervalSeconds = intervalSeconds.coerceIn(1, 60),
    stepPercent = stepPercent.coerceIn(5, 50),
  )
}

data class AppearanceSettings(
  val backgroundPresetId: String = "obsidian",
  val backgroundColorArgb: Long = 0xFF0B0D12,
  val isDarkTheme: Boolean = true,
  val accentColorArgb: Long = 0xFFFFB74D,
  val clockFontId: String = ClockFontOption.SPACE_GROTESK.id,
  val dateFontId: String = DateFontOption.BE_VIETNAM_PRO.id,
  val clockSizeSp: Float = 72f,
  val dateSizeSp: Float = 17f,
  val textColorArgb: Long = 0xFFF5F2EA,
  val fontWeightLevel: Int = FontWeightOption.SEMI_BOLD.level,
) {
  val backgroundColor: Color get() = Color(backgroundColorArgb)
  val textColor: Color get() = Color(textColorArgb)
  val accentColor: Color get() = Color(accentColorArgb)
  val clockFont: ClockFontOption get() = ClockFontOption.fromId(clockFontId)
  val dateFont: DateFontOption get() = DateFontOption.fromId(dateFontId)
  val fontWeight: FontWeightOption get() = FontWeightOption.fromLevel(fontWeightLevel)
}

enum class ClockDisplayMode(
  val key: String,
  val labelVi: String,
  val descriptionVi: String,
) {
  ALWAYS_ON(
    key = "always_on",
    labelVi = "Cả ngày",
    descriptionVi = "Đồng hồ luôn hiển thị 24/24 giờ",
  ),
  SINGLE_WINDOW(
    key = "single_window",
    labelVi = "Theo khung giờ",
    descriptionVi = "Tự động bật và tắt trong một khoảng giờ cố định",
  ),
  MULTIPLE_WINDOWS(
    key = "multiple_windows",
    labelVi = "Nhiều khung giờ",
    descriptionVi = "Tạo nhiều khoảng thời gian hiển thị trong ngày",
  );

  companion object {
    fun fromKey(key: String?): ClockDisplayMode =
      entries.firstOrNull { it.key == key } ?: SINGLE_WINDOW
  }
}

data class DisplayTimeWindow(
  val id: Int,
  val startHour: Int,
  val startMinute: Int,
  val endHour: Int,
  val endMinute: Int,
  val enabled: Boolean = true,
) {
  val startFormatted: String
    get() = "%02d:%02d".format(startHour.coerceIn(0, 23), startMinute.coerceIn(0, 59))

  val endFormatted: String
    get() = "%02d:%02d".format(endHour.coerceIn(0, 23), endMinute.coerceIn(0, 59))

  val formattedRange: String
    get() = "$startFormatted – $endFormatted"

  val startMinutesOfDay: Int
    get() = startHour.coerceIn(0, 23) * 60 + startMinute.coerceIn(0, 59)

  val endMinutesOfDay: Int
    get() = endHour.coerceIn(0, 23) * 60 + endMinute.coerceIn(0, 59)

  val spansMidnight: Boolean
    get() = endMinutesOfDay <= startMinutesOfDay

  fun serialize(): String =
    "$id|${startHour.coerceIn(0, 23)}|${startMinute.coerceIn(0, 59)}|${endHour.coerceIn(0, 23)}|${endMinute.coerceIn(0, 59)}|${if (enabled) 1 else 0}"

  companion object {
    fun deserializeList(raw: String?): List<DisplayTimeWindow> {
      if (raw.isNullOrBlank()) return defaultMultipleWindows()
      val parsed = raw.split(";")
        .mapNotNull { entry ->
          val parts = entry.split("|")
          if (parts.size != 6) return@mapNotNull null
          val id = parts[0].toIntOrNull() ?: return@mapNotNull null
          val sh = parts[1].toIntOrNull() ?: return@mapNotNull null
          val sm = parts[2].toIntOrNull() ?: return@mapNotNull null
          val eh = parts[3].toIntOrNull() ?: return@mapNotNull null
          val em = parts[4].toIntOrNull() ?: return@mapNotNull null
          val enabled = parts[5] == "1"
          DisplayTimeWindow(
            id = id,
            startHour = sh.coerceIn(0, 23),
            startMinute = sm.coerceIn(0, 59),
            endHour = eh.coerceIn(0, 23),
            endMinute = em.coerceIn(0, 59),
            enabled = enabled,
          )
        }
      return parsed.ifEmpty { defaultMultipleWindows() }
    }

    fun serializeList(windows: List<DisplayTimeWindow>): String =
      windows.joinToString(";") { it.serialize() }

    fun defaultSingleWindow() = DisplayTimeWindow(
      id = 1,
      startHour = 5,
      startMinute = 0,
      endHour = 7,
      endMinute = 0,
      enabled = true,
    )

    fun defaultMultipleWindows() = listOf(
      DisplayTimeWindow(id = 1, startHour = 5, startMinute = 0, endHour = 7, endMinute = 0, enabled = true),
      DisplayTimeWindow(id = 2, startHour = 21, startMinute = 30, endHour = 23, endMinute = 0, enabled = true),
    )
  }
}

data class ClockDisplaySettings(
  val enabled: Boolean = false,
  val mode: ClockDisplayMode = ClockDisplayMode.SINGLE_WINDOW,
  val singleWindow: DisplayTimeWindow = DisplayTimeWindow.defaultSingleWindow(),
  val multipleWindows: List<DisplayTimeWindow> = DisplayTimeWindow.defaultMultipleWindows(),
  val backgroundPresetId: String = "amoled",
  val backgroundColorArgb: Long = 0xFF000000,
  val textColorArgb: Long = 0xFFF5F2EA,
  val accentColorArgb: Long = 0xFFFFB74D,
  val isDarkTheme: Boolean = true,
  val clockFontId: String = ClockFontOption.BARLOW_CONDENSED.id,
  val clockSizeSp: Float = 110f,
  val brightnessPercent: Int = 15,
  val landscapeMode: Boolean = false,
) {
  val backgroundColor: Color get() = Color(backgroundColorArgb)
  val textColor: Color get() = Color(textColorArgb)
  val accentColor: Color get() = Color(accentColorArgb)
  val clockFont: ClockFontOption get() = ClockFontOption.fromId(clockFontId)

  fun activeWindows(): List<DisplayTimeWindow> = when (mode) {
    ClockDisplayMode.ALWAYS_ON -> emptyList()
    ClockDisplayMode.SINGLE_WINDOW -> listOf(singleWindow.copy(enabled = true))
    ClockDisplayMode.MULTIPLE_WINDOWS -> multipleWindows.filter { it.enabled }
  }

  fun toAppearanceSettings(base: AppearanceSettings = AppearanceSettings()): AppearanceSettings =
    base.copy(
      backgroundPresetId = backgroundPresetId,
      backgroundColorArgb = backgroundColorArgb,
      textColorArgb = textColorArgb,
      accentColorArgb = accentColorArgb,
      isDarkTheme = isDarkTheme,
      clockFontId = clockFontId,
      clockSizeSp = clockSizeSp.coerceIn(40f, 220f),
    )
}

data class WakeUpState(
  val alarm1: AlarmConfig = defaultAlarm1(),
  val alarm2: AlarmConfig = defaultAlarm2(),
  val volumeSettings: VolumeSettings = VolumeSettings(),
  val appearanceSettings: AppearanceSettings = AppearanceSettings(),
  val clockDisplaySettings: ClockDisplaySettings = ClockDisplaySettings(),
  val voiceDismissEnabled: Boolean = true,
) {
  fun alarmById(id: Int): AlarmConfig = if (id == ALARM_ID_1) alarm1 else alarm2
  val allAlarms: List<AlarmConfig> get() = listOf(alarm1, alarm2)

  companion object {
    const val ALARM_ID_1 = 1
    const val ALARM_ID_2 = 2

    fun defaultAlarm1() = AlarmConfig(
      id = ALARM_ID_1,
      label = "Nhắc nhở lần 1",
      hour = 5,
      minute = 30,
      enabled = true,
      autoDismissAfterSeconds = 30,
    )

    fun defaultAlarm2() = AlarmConfig(
      id = ALARM_ID_2,
      label = "Báo thức chính",
      hour = 6,
      minute = 0,
      enabled = true,
      autoDismissAfterSeconds = 0,
    )
  }
}
