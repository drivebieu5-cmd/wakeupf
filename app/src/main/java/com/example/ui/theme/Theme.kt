package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.example.data.AppearanceSettings

val WakeUpShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(20.dp),
  large = RoundedCornerShape(28.dp),
)

@Composable
fun WakeUpTheme(
  appearance: AppearanceSettings = AppearanceSettings(),
  content: @Composable () -> Unit,
) {
  val bg = appearance.backgroundColor
  val isDark = bg.luminance() < 0.45f
  val accent = appearance.accentColor
  val surface = bg.subtleSurface(isDark)
  val surfaceHigh = bg.elevatedSurface(isDark)
  val onBg = appearance.textColor
  val onSurface = if (isDark) Color(0xFFF3F0E8) else Color(0xFF17191E)
  val onSurfaceVariant = if (isDark) onSurface.copy(alpha = 0.68f) else onSurface.copy(alpha = 0.65f)
  val outline = if (isDark) onSurface.copy(alpha = 0.14f) else onSurface.copy(alpha = 0.12f)

  val colorScheme = if (isDark) {
    darkColorScheme(
      primary = accent,
      onPrimary = accent.contrastTextColor(),
      primaryContainer = accent.copy(alpha = 0.18f),
      onPrimaryContainer = accent,
      secondary = accent.copy(alpha = 0.85f),
      onSecondary = accent.contrastTextColor(),
      background = bg,
      onBackground = onBg,
      surface = bg,
      onSurface = onSurface,
      surfaceVariant = surface,
      onSurfaceVariant = onSurfaceVariant,
      surfaceContainerLowest = bg,
      surfaceContainerLow = surface,
      surfaceContainer = surface,
      surfaceContainerHigh = surfaceHigh,
      surfaceContainerHighest = surfaceHigh,
      outline = outline,
      outlineVariant = outline.copy(alpha = 0.6f),
      error = WakeUpDanger,
      onError = Color(0xFF1A0909),
    )
  } else {
    lightColorScheme(
      primary = accent,
      onPrimary = accent.contrastTextColor(),
      primaryContainer = accent.copy(alpha = 0.15f),
      onPrimaryContainer = accent,
      secondary = accent.copy(alpha = 0.85f),
      onSecondary = accent.contrastTextColor(),
      background = bg,
      onBackground = onBg,
      surface = bg,
      onSurface = onSurface,
      surfaceVariant = surface,
      onSurfaceVariant = onSurfaceVariant,
      surfaceContainerLowest = bg,
      surfaceContainerLow = surface,
      surfaceContainer = surface,
      surfaceContainerHigh = surfaceHigh,
      surfaceContainerHighest = surfaceHigh,
      outline = outline,
      outlineVariant = outline.copy(alpha = 0.6f),
      error = Color(0xFFDC2626),
      onError = Color.White,
    )
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = WakeUpTypography,
    shapes = WakeUpShapes,
    content = content,
  )
}
