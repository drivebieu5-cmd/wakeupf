package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppearanceSettings
import com.example.data.BackgroundCategory
import com.example.data.ClockFontOption
import com.example.data.DateFontOption
import com.example.data.FontWeightOption
import com.example.data.ThemePresets
import com.example.ui.components.DigitalClockDisplay
import com.example.ui.theme.contrastTextColor
import com.example.ui.theme.toFontFamily
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsAppearanceTab(
  savedAppearance: AppearanceSettings,
  nowMillis: Long,
  onApply: (AppearanceSettings) -> Unit,
  onResetDefault: () -> Unit,
) {
  var draft by remember(savedAppearance) { mutableStateOf(savedAppearance) }
  var selectedCategory by remember { mutableStateOf(BackgroundCategory.DARK) }
  val hasUnsavedChanges = draft != savedAppearance

  Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
    // Live Preview Card before applying
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("appearance_live_preview"),
      shape = RoundedCornerShape(24.dp),
      color = draft.backgroundColor,
      border = BorderStroke(
        width = 1.5.dp,
        color = if (hasUnsavedChanges) draft.accentColor.copy(alpha = 0.7f)
        else MaterialTheme.colorScheme.outline,
      ),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = if (hasUnsavedChanges) "XEM TRƯỚC TRỰC TIẾP (CHƯA ÁP DỤNG)" else "XEM TRƯỚC GIAO DIỆN",
          style = MaterialTheme.typography.labelMedium.copy(
            color = draft.accentColor,
            letterSpacing = 1.2.sp,
            fontWeight = FontWeight.Bold,
          ),
        )
        Spacer(modifier = Modifier.height(10.dp))
        DigitalClockDisplay(
          nowMillis = nowMillis,
          appearance = draft,
          sizeScale = 0.68f,
        )
      }
    }

    // Apply / Reset buttons
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedButton(
        onClick = {
          val defaultApp = AppearanceSettings()
          draft = defaultApp
          onResetDefault()
        },
        modifier = Modifier
          .weight(1f)
          .height(48.dp)
          .testTag("reset_appearance_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Refresh,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text("Mặc định")
      }
      Button(
        onClick = { onApply(draft) },
        enabled = hasUnsavedChanges,
        modifier = Modifier
          .weight(1f)
          .height(48.dp)
          .testTag("apply_appearance_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Check,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text("Áp dụng")
      }
    }

    // Background selection section
    SectionCard(title = "Phông nền") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        BackgroundCategory.entries.forEach { category ->
          FilterChip(
            selected = selectedCategory == category,
            onClick = { selectedCategory = category },
            modifier = Modifier
              .weight(1f)
              .testTag("bg_category_${category.name.lowercase()}"),
            label = {
              Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
              ) {
                Text(category.labelVi, style = MaterialTheme.typography.labelMedium)
              }
            },
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        ThemePresets.backgrounds
          .filter { it.category == selectedCategory }
          .forEach { preset ->
            val selected = draft.backgroundPresetId == preset.id
            val swatchColor = Color(preset.bgColorArgb)
            Surface(
              modifier = Modifier
                .width(100.dp)
                .height(64.dp)
                .testTag("bg_preset_${preset.id}")
                .clickable {
                  draft = draft.copy(
                    backgroundPresetId = preset.id,
                    backgroundColorArgb = preset.bgColorArgb,
                    isDarkTheme = preset.isDark,
                    accentColorArgb = preset.accentArgb,
                    textColorArgb = preset.suggestedTextArgb,
                  )
                },
              shape = RoundedCornerShape(14.dp),
              color = swatchColor,
              border = BorderStroke(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) Color(preset.accentArgb)
                else MaterialTheme.colorScheme.outline,
              ),
            ) {
              Box(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                Text(
                  text = preset.nameVi,
                  style = MaterialTheme.typography.labelMedium.copy(
                    color = Color(preset.suggestedTextArgb),
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  ),
                  modifier = Modifier.align(Alignment.BottomStart),
                )
                if (selected) {
                  Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Đang chọn",
                    tint = Color(preset.accentArgb),
                    modifier = Modifier
                      .size(16.dp)
                      .align(Alignment.TopEnd),
                  )
                }
              }
            }
          }
      }
    }

    // Clock digit font selector
    SectionCard(title = "Phông chữ số đồng hồ") {
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ClockFontOption.entries.forEach { fontOpt ->
          val selected = draft.clockFontId == fontOpt.id
          Surface(
            modifier = Modifier
              .clickable { draft = draft.copy(clockFontId = fontOpt.id) }
              .testTag("clock_font_${fontOpt.id}"),
            shape = RoundedCornerShape(14.dp),
            color = if (selected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(
              width = 1.dp,
              color = if (selected) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.outline,
            ),
          ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
              Text(
                text = "06:30",
                style = MaterialTheme.typography.titleLarge.copy(
                  fontFamily = fontOpt.toFontFamily(),
                  fontFeatureSettings = "tnum",
                  color = if (selected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurface,
                ),
              )
              Text(
                text = fontOpt.styleNote,
                style = MaterialTheme.typography.labelMedium.copy(
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
              )
            }
          }
        }
      }
    }

    // Date font selector
    SectionCard(title = "Phông chữ ngày tháng") {
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        DateFontOption.entries.forEach { fontOpt ->
          val selected = draft.dateFontId == fontOpt.id
          FilterChip(
            selected = selected,
            onClick = { draft = draft.copy(dateFontId = fontOpt.id) },
            modifier = Modifier.testTag("date_font_${fontOpt.id}"),
            label = {
              Text(
                text = fontOpt.displayName,
                fontFamily = fontOpt.toFontFamily(),
                style = MaterialTheme.typography.labelLarge,
              )
            },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
              selectedLabelColor = MaterialTheme.colorScheme.primary,
            ),
          )
        }
      }
    }

    // Size & weight sliders
    SectionCard(title = "Kích thước và độ đậm") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text("Cỡ chữ đồng hồ", style = MaterialTheme.typography.bodyLarge)
        Text(
          "${draft.clockSizeSp.roundToInt()} sp",
          style = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.primary),
        )
      }
      Slider(
        value = draft.clockSizeSp,
        onValueChange = { draft = draft.copy(clockSizeSp = it) },
        valueRange = 48f..96f,
        modifier = Modifier.testTag("clock_size_slider"),
      )

      Spacer(modifier = Modifier.height(6.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text("Cỡ chữ ngày tháng", style = MaterialTheme.typography.bodyLarge)
        Text(
          "${draft.dateSizeSp.roundToInt()} sp",
          style = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.primary),
        )
      }
      Slider(
        value = draft.dateSizeSp,
        onValueChange = { draft = draft.copy(dateSizeSp = it) },
        valueRange = 13f..24f,
        modifier = Modifier.testTag("date_size_slider"),
      )

      Spacer(modifier = Modifier.height(8.dp))
      Text("Độ đậm chữ số", style = MaterialTheme.typography.bodyLarge)
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FontWeightOption.entries.forEach { weightOpt ->
          val selected = draft.fontWeightLevel == weightOpt.level
          FilterChip(
            selected = selected,
            onClick = { draft = draft.copy(fontWeightLevel = weightOpt.level) },
            modifier = Modifier.testTag("font_weight_${weightOpt.level}"),
            label = {
              Text(
                text = weightOpt.labelVi,
                fontWeight = weightOpt.composeWeight,
              )
            },
          )
        }
      }
    }

    // Text color swatches
    SectionCard(title = "Màu chữ") {
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        ThemePresets.textColors.forEach { (label, argb) ->
          val selected = draft.textColorArgb == argb
          val color = Color(argb)
          Box(
            modifier = Modifier
              .size(48.dp)
              .clip(CircleShape)
              .background(color)
              .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline,
                shape = CircleShape,
              )
              .clickable { draft = draft.copy(textColorArgb = argb) }
              .testTag("text_color_$label"),
            contentAlignment = Alignment.Center,
          ) {
            if (selected) {
              Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = label,
                tint = color.contrastTextColor(),
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun SectionCard(
  title: String,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(
          color = MaterialTheme.colorScheme.onSurface,
          fontWeight = FontWeight.SemiBold,
        ),
      )
      Spacer(modifier = Modifier.height(12.dp))
      content()
    }
  }
}
