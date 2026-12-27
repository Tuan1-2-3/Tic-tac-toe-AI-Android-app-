package com.example.ui.components

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.example.game.AppLanguage
import com.example.game.ColorPalette
import com.example.game.ORIGINAL_WEB_URL
import com.example.game.Player
import com.example.game.ThemeMode
import com.example.i18n.AppStrings
import com.example.ui.theme.GameTheme
import com.example.ui.theme.staticSwatchPair
import com.example.ui.theme.supportsDynamicWallpaperColor

/**
 * Multi-element vector Tic-Tac-Toe brand logo whose container, border, 3x3 grid,
 * X marks, O marks, and diagonal winning strike line dynamically adapt to the active
 * light/dark mode and Material You color palette.
 */
@Composable
fun BrandLogoCard(size: Dp = 68.dp, modifier: Modifier = Modifier) {
  val colors = GameTheme.colors
  val gridColor = colors.textSecondary.copy(alpha = if (colors.isDark) 0.58f else 0.45f)
  val xColor = colors.xColor
  val oColor = colors.oColor
  val winColor = colors.winColor

  Surface(
    modifier =
      modifier
        .size(size)
        .semantics { contentDescription = "Tic-Tac-Toe AI" }
        .testTag("brand_logo_card"),
    shape = RoundedCornerShape(18.dp),
    color = colors.surface,
    border = BorderStroke(1.dp, colors.border),
    shadowElevation = if (colors.isDark) 0.dp else 2.dp,
  ) {
    Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.17f)) {
      val w = this.size.width
      val h = this.size.height
      val cellW = w / 3f
      val cellH = h / 3f
      val gridStroke = (w * 0.055f).coerceAtLeast(1.5f)
      val markStroke = (w * 0.088f).coerceAtLeast(2.2f)
      val winStroke = (w * 0.07f).coerceAtLeast(1.8f)

      // 1. 3x3 Grid Lines (2 vertical + 2 horizontal)
      drawLine(
        color = gridColor,
        start = Offset(cellW, 0f),
        end = Offset(cellW, h),
        strokeWidth = gridStroke,
        cap = StrokeCap.Round,
      )
      drawLine(
        color = gridColor,
        start = Offset(cellW * 2f, 0f),
        end = Offset(cellW * 2f, h),
        strokeWidth = gridStroke,
        cap = StrokeCap.Round,
      )
      drawLine(
        color = gridColor,
        start = Offset(0f, cellH),
        end = Offset(w, cellH),
        strokeWidth = gridStroke,
        cap = StrokeCap.Round,
      )
      drawLine(
        color = gridColor,
        start = Offset(0f, cellH * 2f),
        end = Offset(w, cellH * 2f),
        strokeWidth = gridStroke,
        cap = StrokeCap.Round,
      )

      // Helper to draw X inside (row, col)
      fun drawX(row: Int, col: Int) {
        val cx = (col + 0.5f) * cellW
        val cy = (row + 0.5f) * cellH
        val r = cellW * 0.27f
        drawLine(
          color = xColor,
          start = Offset(cx - r, cy - r),
          end = Offset(cx + r, cy + r),
          strokeWidth = markStroke,
          cap = StrokeCap.Round,
        )
        drawLine(
          color = xColor,
          start = Offset(cx + r, cy - r),
          end = Offset(cx - r, cy + r),
          strokeWidth = markStroke,
          cap = StrokeCap.Round,
        )
      }

      // Helper to draw O inside (row, col)
      fun drawO(row: Int, col: Int) {
        val cx = (col + 0.5f) * cellW
        val cy = (row + 0.5f) * cellH
        val r = cellW * 0.28f
        drawCircle(
          color = oColor,
          radius = r,
          center = Offset(cx, cy),
          style = Stroke(width = markStroke),
        )
      }

      // 2. X marks along winning main diagonal: (0,0), (1,1), (2,2)
      drawX(0, 0)
      drawX(1, 1)
      drawX(2, 2)

      // 3. O marks in opposing corners: (0,2), (2,0)
      drawO(0, 2)
      drawO(2, 0)

      // 4. Diagonal winning strike line across the three X marks
      val pad = w * 0.04f
      drawLine(
        color = winColor,
        start = Offset(pad, pad),
        end = Offset(w - pad, h - pad),
        strokeWidth = winStroke,
        cap = StrokeCap.Round,
      )
    }
  }
}

/**
 * Dual X/O diagonal swatch circle previewing each Material You color palette.
 * On Android 12+ (API 31+), the DYNAMIC swatch previews the device's live wallpaper colors.
 */
@Composable
fun DualPaletteSwatch(palette: ColorPalette, modifier: Modifier = Modifier) {
  val colors = GameTheme.colors
  val context = LocalContext.current
  val hasDynamic = supportsDynamicWallpaperColor()

  val (leftColor, rightColor) =
    if (palette == ColorPalette.DYNAMIC && hasDynamic) {
      remember(colors.isDark, context) {
        val scheme =
          if (colors.isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        scheme.primary to scheme.tertiary
      }
    } else {
      staticSwatchPair(palette, colors.isDark)
    }

  Canvas(modifier = modifier.size(15.dp).clip(CircleShape)) {
    val diameter = size.minDimension
    val center = Offset(size.width / 2f, size.height / 2f)
    val radius = diameter / 2f
    // Solid anti-aliased circle base prevents hairline seam or corner flattening
    drawCircle(color = leftColor, radius = radius, center = center)
    drawArc(
      color = rightColor,
      startAngle = -45f,
      sweepAngle = 180f,
      useCenter = true,
      topLeft = Offset(center.x - radius, center.y - radius),
      size = Size(diameter, diameter),
    )
    drawCircle(
      color = colors.border.copy(alpha = 0.65f),
      radius = radius - 0.5.dp.toPx(),
      center = center,
      style = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.9.dp.toPx()),
    )
  }
}

@Composable
fun ThemeModePickerBar(
  selectedMode: ThemeMode,
  strings: AppStrings,
  onSelectMode: (ThemeMode) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = GameTheme.colors
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = colors.surfaceMuted,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      ThemeMode.entries.forEach { mode ->
        val isSelected = mode == selectedMode
        val icon =
          when (mode) {
            ThemeMode.LIGHT -> Icons.Outlined.LightMode
            ThemeMode.DARK -> Icons.Outlined.DarkMode
            ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
          }
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = if (isSelected) colors.surface else Color.Transparent,
          shadowElevation = if (isSelected && !colors.isDark) 1.dp else 0.dp,
          modifier =
            Modifier.weight(1f)
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(10.dp))
              .semantics { selected = isSelected }
              .clickable(role = Role.RadioButton) { onSelectMode(mode) }
              .testTag("theme_mode_${mode.name.lowercase()}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = icon,
              contentDescription = null,
              tint = if (isSelected) colors.textPrimary else colors.textSecondary,
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = strings.themeModeLabel(mode),
              style =
                MaterialTheme.typography.labelMedium.copy(
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                  fontSize = 12.sp,
                ),
              color = if (isSelected) colors.textPrimary else colors.textSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
fun ColorPalettePickerGrid(
  selectedPalette: ColorPalette,
  strings: AppStrings,
  onSelectPalette: (ColorPalette) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = GameTheme.colors
  val hasDynamic = supportsDynamicWallpaperColor()

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    ColorPalette.entries.chunked(3).forEach { rowItems ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        rowItems.forEach { palette ->
          val isSelected = palette == selectedPalette
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isSelected) colors.surface else colors.surfaceMuted,
            border =
              BorderStroke(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) colors.primaryButton else colors.border,
              ),
            shadowElevation = if (isSelected && !colors.isDark) 1.dp else 0.dp,
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(12.dp))
                .semantics { selected = isSelected }
                .clickable(role = Role.RadioButton) { onSelectPalette(palette) }
                .testTag("palette_option_${palette.name.lowercase()}"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              if (palette == ColorPalette.DYNAMIC && !hasDynamic) {
                Icon(
                  imageVector = Icons.Outlined.Wallpaper,
                  contentDescription = null,
                  tint = if (isSelected) colors.textPrimary else colors.textSecondary,
                  modifier = Modifier.size(13.dp),
                )
              } else {
                DualPaletteSwatch(palette = palette)
              }
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text = strings.paletteLabel(palette),
                style =
                  MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 11.5.sp,
                  ),
                color = if (isSelected) colors.textPrimary else colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    if (selectedPalette == ColorPalette.DYNAMIC && !hasDynamic) {
      Text(
        text = strings.paletteDynamicFallbackHint,
        style = MaterialTheme.typography.bodySmall,
        color = colors.textSecondary,
        modifier = Modifier.padding(horizontal = 4.dp).testTag("dynamic_fallback_hint"),
      )
    }
  }
}

/**
 * Compact VI | EN toggle pill matching the exact web header pill with Translate icon.
 */
@Composable
fun WebLanguagePill(
  currentLanguage: AppLanguage,
  strings: AppStrings,
  onSelectLanguage: (AppLanguage) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = GameTheme.colors
  Surface(
    modifier =
      modifier
        .semantics { contentDescription = strings.langToggleCd }
        .testTag("language_toggle_pill"),
    shape = RoundedCornerShape(999.dp),
    color = colors.surfaceMuted,
    border = BorderStroke(1.dp, colors.border),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Outlined.Translate,
        contentDescription = null,
        tint = colors.textSecondary,
        modifier = Modifier.padding(start = 6.dp, end = 4.dp).size(14.dp),
      )
      AppLanguage.entries.forEach { lang ->
        val isSelected = lang == currentLanguage
        Box(
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(999.dp))
              .background(if (isSelected) colors.surface else Color.Transparent)
              .clickable(role = Role.Tab) { onSelectLanguage(lang) }
              .padding(horizontal = 9.dp, vertical = 5.dp)
              .testTag("lang_option_${lang.code.lowercase()}"),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = lang.code,
            style =
              MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 11.sp,
              ),
            color = if (isSelected) colors.textPrimary else colors.textSecondary,
            maxLines = 1,
          )
        }
      }
    }
  }
}

/**
 * Subtle clickable hint chip that opens the user's original web app URL in the default browser.
 */
@Composable
fun OriginalWebLinkChip(
  label: String,
  modifier: Modifier = Modifier,
) {
  val colors = GameTheme.colors
  val context = LocalContext.current
  Surface(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(999.dp))
        .clickable(role = Role.Button) { openExternalUrl(context, ORIGINAL_WEB_URL) }
        .testTag("open_web_version_link"),
    shape = RoundedCornerShape(999.dp),
    color = colors.surface.copy(alpha = 0.7f),
    border = BorderStroke(1.dp, colors.border),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
        color = colors.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
        contentDescription = null,
        tint = colors.winColor,
        modifier = Modifier.size(13.dp),
      )
    }
  }
}

@Composable
fun SoundToggleButton(
  enabled: Boolean,
  strings: AppStrings,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = GameTheme.colors
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = if (enabled) colors.surface else colors.surfaceMuted,
    border = BorderStroke(1.dp, colors.border),
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .size(40.dp)
        .clip(RoundedCornerShape(12.dp))
        .semantics {
          toggleableState = if (enabled) ToggleableState.On else ToggleableState.Off
        }
        .clickable(role = Role.Switch, onClick = onClick)
        .testTag("sound_toggle_button"),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector =
          if (enabled) Icons.AutoMirrored.Rounded.VolumeUp
          else Icons.AutoMirrored.Rounded.VolumeOff,
        contentDescription = strings.soundToggleCd,
        tint = if (enabled) colors.textPrimary else colors.textSecondary,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
fun SettingsIconButton(
  strings: AppStrings,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = GameTheme.colors
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = colors.surface,
    border = BorderStroke(1.dp, colors.border),
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .size(40.dp)
        .clip(RoundedCornerShape(12.dp))
        .clickable(role = Role.Button, onClick = onClick)
        .testTag("open_settings_button"),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = Icons.Outlined.Settings,
        contentDescription = strings.settingsOpenCd,
        tint = colors.textPrimary,
        modifier = Modifier.size(19.dp),
      )
    }
  }
}

@Composable
fun SymbolTurnBadge(player: Player?, modifier: Modifier = Modifier) {
  val colors = GameTheme.colors
  val symbolColor = if (player == Player.X) colors.xColor else colors.oColor
  Surface(
    modifier = modifier.size(38.dp),
    shape = RoundedCornerShape(12.dp),
    color = colors.surface,
    border = BorderStroke(1.dp, colors.border),
  ) {
    Box(contentAlignment = Alignment.Center) {
      if (player != null) {
        Text(
          text = player.symbol.toString(),
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = symbolColor,
        )
      } else {
        Text(
          text = "=",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = colors.drawColor,
        )
      }
    }
  }
}

private fun openExternalUrl(context: Context, url: String) {
  runCatching {
    val intent = Intent(Intent.ACTION_VIEW, url.toUri())
    context.startActivity(intent)
  }
}
