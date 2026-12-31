package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ClockFontOption
import com.example.data.DateFontOption

val SpaceGroteskFamily = FontFamily(Font(R.font.space_grotesk, FontWeight.Normal))
val JetBrainsMonoFamily = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))
val BeVietnamProFamily = FontFamily(Font(R.font.be_vietnam_pro, FontWeight.Normal))
val PlayfairDisplayFamily = FontFamily(Font(R.font.playfair_display, FontWeight.Normal))
val OswaldFamily = FontFamily(Font(R.font.oswald, FontWeight.Normal))
val BarlowCondensedFamily = FontFamily(Font(R.font.barlow_condensed, FontWeight.Normal))
val PlusJakartaSansFamily = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))

fun ClockFontOption.toFontFamily(): FontFamily = when (this) {
  ClockFontOption.SPACE_GROTESK -> SpaceGroteskFamily
  ClockFontOption.JETBRAINS_MONO -> JetBrainsMonoFamily
  ClockFontOption.BARLOW_CONDENSED -> BarlowCondensedFamily
  ClockFontOption.OSWALD -> OswaldFamily
  ClockFontOption.BE_VIETNAM_PRO -> BeVietnamProFamily
  ClockFontOption.PLAYFAIR_DISPLAY -> PlayfairDisplayFamily
}

fun DateFontOption.toFontFamily(): FontFamily = when (this) {
  DateFontOption.BE_VIETNAM_PRO -> BeVietnamProFamily
  DateFontOption.PLUS_JAKARTA_SANS -> PlusJakartaSansFamily
  DateFontOption.SPACE_GROTESK -> SpaceGroteskFamily
  DateFontOption.JETBRAINS_MONO -> JetBrainsMonoFamily
  DateFontOption.PLAYFAIR_DISPLAY -> PlayfairDisplayFamily
}

val WakeUpTypography = Typography(
  displayLarge = TextStyle(
    fontFamily = SpaceGroteskFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 56.sp,
    lineHeight = 62.sp,
    letterSpacing = (-1.5).sp,
  ),
  headlineMedium = TextStyle(
    fontFamily = BeVietnamProFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 24.sp,
    lineHeight = 32.sp,
    letterSpacing = (-0.3).sp,
  ),
  titleLarge = TextStyle(
    fontFamily = BeVietnamProFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 20.sp,
    lineHeight = 28.sp,
  ),
  titleMedium = TextStyle(
    fontFamily = BeVietnamProFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 16.sp,
    lineHeight = 22.sp,
  ),
  bodyLarge = TextStyle(
    fontFamily = BeVietnamProFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 15.sp,
    lineHeight = 22.sp,
  ),
  bodyMedium = TextStyle(
    fontFamily = BeVietnamProFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 13.sp,
    lineHeight = 19.sp,
  ),
  labelLarge = TextStyle(
    fontFamily = BeVietnamProFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 14.sp,
    lineHeight = 20.sp,
  ),
  labelMedium = TextStyle(
    fontFamily = BeVietnamProFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 16.sp,
  ),
)
