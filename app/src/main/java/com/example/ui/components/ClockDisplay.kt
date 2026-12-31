package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alarm.AlarmTimeCalculator
import com.example.data.AppearanceSettings
import com.example.ui.theme.toFontFamily
import java.util.Calendar

@Composable
fun DigitalClockDisplay(
  nowMillis: Long,
  appearance: AppearanceSettings,
  modifier: Modifier = Modifier,
  sizeScale: Float = 1f,
  showSecondsInline: Boolean = true,
) {
  val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
  val hourMinute = "%02d:%02d".format(
    cal.get(Calendar.HOUR_OF_DAY),
    cal.get(Calendar.MINUTE),
  )
  val seconds = "%02d".format(cal.get(Calendar.SECOND))
  val dateText = AlarmTimeCalculator.formatVietnameseDate(nowMillis)

  val clockFont = appearance.clockFont.toFontFamily()
  val dateFont = appearance.dateFont.toFontFamily()
  val weight = appearance.fontWeight.composeWeight
  val mainSize = (appearance.clockSizeSp * sizeScale).sp
  val secSize = (appearance.clockSizeSp * sizeScale * 0.42f).coerceAtLeast(18f).sp
  val dateSize = (appearance.dateSizeSp * sizeScale.coerceAtLeast(0.75f)).sp

  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    if (showSecondsInline) {
      Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.Center,
      ) {
        Text(
          text = hourMinute,
          style = TextStyle(
            fontFamily = clockFont,
            fontWeight = weight,
            fontSize = mainSize,
            lineHeight = mainSize * 1.02f,
            letterSpacing = (-2f * sizeScale).sp,
            fontFeatureSettings = "tnum",
            color = appearance.textColor,
          ),
          maxLines = 1,
        )
        Text(
          text = ":$seconds",
          modifier = Modifier.padding(bottom = (appearance.clockSizeSp * sizeScale * 0.10f).dp),
          style = TextStyle(
            fontFamily = clockFont,
            fontWeight = FontWeight.Normal,
            fontSize = secSize,
            lineHeight = secSize,
            fontFeatureSettings = "tnum",
            color = appearance.accentColor,
          ),
          maxLines = 1,
        )
      }
    } else {
      Text(
        text = "$hourMinute:$seconds",
        style = TextStyle(
          fontFamily = clockFont,
          fontWeight = weight,
          fontSize = mainSize,
          lineHeight = mainSize * 1.05f,
          letterSpacing = (-1.5f * sizeScale).sp,
          fontFeatureSettings = "tnum",
          color = appearance.textColor,
        ),
        maxLines = 1,
      )
    }

    Spacer(modifier = Modifier.height((10f * sizeScale).dp))

    Text(
      text = dateText,
      textAlign = TextAlign.Center,
      style = TextStyle(
        fontFamily = dateFont,
        fontWeight = FontWeight.Medium,
        fontSize = dateSize,
        lineHeight = dateSize * 1.35f,
        letterSpacing = 0.2.sp,
        color = appearance.textColor.copy(alpha = 0.78f),
      ),
    )
  }
}
