package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

val WakeUpAmber = Color(0xFFFFB74D)
val WakeUpObsidian = Color(0xFF0B0D12)
val WakeUpIvory = Color(0xFFF5F2EA)
val WakeUpDanger = Color(0xFFFF6B6B)
val WakeUpSuccess = Color(0xFF66BB9A)

fun Color.contrastTextColor(): Color =
  if (luminance() > 0.45f) Color(0xFF121417) else Color(0xFFF8F6F0)

fun Color.subtleSurface(isDark: Boolean): Color =
  if (isDark) {
    Color(
      red = (red + 0.055f).coerceAtMost(1f),
      green = (green + 0.055f).coerceAtMost(1f),
      blue = (blue + 0.068f).coerceAtMost(1f),
      alpha = 0.88f,
    )
  } else {
    Color(
      red = (red - 0.032f).coerceAtLeast(0f),
      green = (green - 0.032f).coerceAtLeast(0f),
      blue = (blue - 0.025f).coerceAtLeast(0f),
      alpha = 0.92f,
    )
  }

fun Color.elevatedSurface(isDark: Boolean): Color =
  if (isDark) {
    Color(
      red = (red + 0.095f).coerceAtMost(1f),
      green = (green + 0.095f).coerceAtMost(1f),
      blue = (blue + 0.115f).coerceAtMost(1f),
      alpha = 0.95f,
    )
  } else {
    Color(
      red = (red - 0.055f).coerceAtLeast(0f),
      green = (green - 0.055f).coerceAtLeast(0f),
      blue = (blue - 0.045f).coerceAtLeast(0f),
      alpha = 0.96f,
    )
  }
