package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.game.ColorPalette
import com.example.game.ThemeMode

@Immutable
data class SemanticGameColors(
  val isDark: Boolean,
  val background: Color,
  val surface: Color,
  val surfaceMuted: Color,
  val surfaceSubtle: Color,
  val boardTray: Color,
  val cellSurface: Color,
  val cellBorder: Color,
  val border: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val primaryButton: Color,
  val onPrimaryButton: Color,
  val xColor: Color,
  val xSoft: Color,
  val oColor: Color,
  val oSoft: Color,
  val winColor: Color,
  val winSoft: Color,
  val winBorder: Color,
  val drawColor: Color,
  val drawSoft: Color,
  val loseColor: Color,
  val loseSoft: Color,
)

private val DefaultLightGameColors =
  SemanticGameColors(
    isDark = false,
    background = DefaultLightBg,
    surface = DefaultLightSurface,
    surfaceMuted = DefaultLightSurfaceMuted,
    surfaceSubtle = DefaultLightSurfaceSubtle,
    boardTray = DefaultLightBoardTray,
    cellSurface = DefaultLightCell,
    cellBorder = DefaultLightCellBorder,
    border = DefaultLightBorder,
    textPrimary = DefaultLightTextPrimary,
    textSecondary = DefaultLightTextSecondary,
    primaryButton = DefaultLightPrimaryBtn,
    onPrimaryButton = DefaultLightOnPrimaryBtn,
    xColor = DefaultLightX,
    xSoft = DefaultLightXSoft,
    oColor = DefaultLightO,
    oSoft = DefaultLightOSoft,
    winColor = DefaultLightAccent,
    winSoft = DefaultLightAccentSoft,
    winBorder = DefaultLightAccentBorder,
    drawColor = DefaultLightDraw,
    drawSoft = DefaultLightDrawSoft,
    loseColor = DefaultLightX,
    loseSoft = DefaultLightXSoft,
  )

private val DefaultDarkGameColors =
  SemanticGameColors(
    isDark = true,
    background = DefaultDarkBg,
    surface = DefaultDarkSurface,
    surfaceMuted = DefaultDarkSurfaceMuted,
    surfaceSubtle = DefaultDarkSurfaceSubtle,
    boardTray = DefaultDarkBoardTray,
    cellSurface = DefaultDarkCell,
    cellBorder = DefaultDarkCellBorder,
    border = DefaultDarkBorder,
    textPrimary = DefaultDarkTextPrimary,
    textSecondary = DefaultDarkTextSecondary,
    primaryButton = DefaultDarkPrimaryBtn,
    onPrimaryButton = DefaultDarkOnPrimaryBtn,
    xColor = DefaultDarkX,
    xSoft = DefaultDarkXSoft,
    oColor = DefaultDarkO,
    oSoft = DefaultDarkOSoft,
    winColor = DefaultDarkAccent,
    winSoft = DefaultDarkAccentSoft,
    winBorder = DefaultDarkAccentBorder,
    drawColor = DefaultDarkDraw,
    drawSoft = DefaultDarkDrawSoft,
    loseColor = DefaultDarkX,
    loseSoft = DefaultDarkXSoft,
  )

private val OceanLightGameColors =
  SemanticGameColors(
    isDark = false,
    background = OceanLightBg,
    surface = OceanLightSurface,
    surfaceMuted = OceanLightSurfaceMuted,
    surfaceSubtle = OceanLightSurfaceSubtle,
    boardTray = OceanLightBoardTray,
    cellSurface = OceanLightCell,
    cellBorder = OceanLightCellBorder,
    border = OceanLightBorder,
    textPrimary = OceanLightTextPrimary,
    textSecondary = OceanLightTextSecondary,
    primaryButton = OceanLightPrimaryBtn,
    onPrimaryButton = OceanLightOnPrimaryBtn,
    xColor = OceanLightX,
    xSoft = OceanLightXSoft,
    oColor = OceanLightO,
    oSoft = OceanLightOSoft,
    winColor = OceanLightAccent,
    winSoft = OceanLightAccentSoft,
    winBorder = OceanLightAccentBorder,
    drawColor = OceanLightDraw,
    drawSoft = OceanLightDrawSoft,
    loseColor = OceanLightX,
    loseSoft = OceanLightXSoft,
  )

private val OceanDarkGameColors =
  SemanticGameColors(
    isDark = true,
    background = OceanDarkBg,
    surface = OceanDarkSurface,
    surfaceMuted = OceanDarkSurfaceMuted,
    surfaceSubtle = OceanDarkSurfaceSubtle,
    boardTray = OceanDarkBoardTray,
    cellSurface = OceanDarkCell,
    cellBorder = OceanDarkCellBorder,
    border = OceanDarkBorder,
    textPrimary = OceanDarkTextPrimary,
    textSecondary = OceanDarkTextSecondary,
    primaryButton = OceanDarkPrimaryBtn,
    onPrimaryButton = OceanDarkOnPrimaryBtn,
    xColor = OceanDarkX,
    xSoft = OceanDarkXSoft,
    oColor = OceanDarkO,
    oSoft = OceanDarkOSoft,
    winColor = OceanDarkAccent,
    winSoft = OceanDarkAccentSoft,
    winBorder = OceanDarkAccentBorder,
    drawColor = OceanDarkDraw,
    drawSoft = OceanDarkDrawSoft,
    loseColor = OceanDarkX,
    loseSoft = OceanDarkXSoft,
  )

private val ForestLightGameColors =
  SemanticGameColors(
    isDark = false,
    background = ForestLightBg,
    surface = ForestLightSurface,
    surfaceMuted = ForestLightSurfaceMuted,
    surfaceSubtle = ForestLightSurfaceSubtle,
    boardTray = ForestLightBoardTray,
    cellSurface = ForestLightCell,
    cellBorder = ForestLightCellBorder,
    border = ForestLightBorder,
    textPrimary = ForestLightTextPrimary,
    textSecondary = ForestLightTextSecondary,
    primaryButton = ForestLightPrimaryBtn,
    onPrimaryButton = ForestLightOnPrimaryBtn,
    xColor = ForestLightX,
    xSoft = ForestLightXSoft,
    oColor = ForestLightO,
    oSoft = ForestLightOSoft,
    winColor = ForestLightAccent,
    winSoft = ForestLightAccentSoft,
    winBorder = ForestLightAccentBorder,
    drawColor = ForestLightDraw,
    drawSoft = ForestLightDrawSoft,
    loseColor = ForestLightX,
    loseSoft = ForestLightXSoft,
  )

private val ForestDarkGameColors =
  SemanticGameColors(
    isDark = true,
    background = ForestDarkBg,
    surface = ForestDarkSurface,
    surfaceMuted = ForestDarkSurfaceMuted,
    surfaceSubtle = ForestDarkSurfaceSubtle,
    boardTray = ForestDarkBoardTray,
    cellSurface = ForestDarkCell,
    cellBorder = ForestDarkCellBorder,
    border = ForestDarkBorder,
    textPrimary = ForestDarkTextPrimary,
    textSecondary = ForestDarkTextSecondary,
    primaryButton = ForestDarkPrimaryBtn,
    onPrimaryButton = ForestDarkOnPrimaryBtn,
    xColor = ForestDarkX,
    xSoft = ForestDarkXSoft,
    oColor = ForestDarkO,
    oSoft = ForestDarkOSoft,
    winColor = ForestDarkAccent,
    winSoft = ForestDarkAccentSoft,
    winBorder = ForestDarkAccentBorder,
    drawColor = ForestDarkDraw,
    drawSoft = ForestDarkDrawSoft,
    loseColor = ForestDarkX,
    loseSoft = ForestDarkXSoft,
  )

private val LavenderLightGameColors =
  SemanticGameColors(
    isDark = false,
    background = LavenderLightBg,
    surface = LavenderLightSurface,
    surfaceMuted = LavenderLightSurfaceMuted,
    surfaceSubtle = LavenderLightSurfaceSubtle,
    boardTray = LavenderLightBoardTray,
    cellSurface = LavenderLightCell,
    cellBorder = LavenderLightCellBorder,
    border = LavenderLightBorder,
    textPrimary = LavenderLightTextPrimary,
    textSecondary = LavenderLightTextSecondary,
    primaryButton = LavenderLightPrimaryBtn,
    onPrimaryButton = LavenderLightOnPrimaryBtn,
    xColor = LavenderLightX,
    xSoft = LavenderLightXSoft,
    oColor = LavenderLightO,
    oSoft = LavenderLightOSoft,
    winColor = LavenderLightAccent,
    winSoft = LavenderLightAccentSoft,
    winBorder = LavenderLightAccentBorder,
    drawColor = LavenderLightDraw,
    drawSoft = LavenderLightDrawSoft,
    loseColor = LavenderLightX,
    loseSoft = LavenderLightXSoft,
  )

private val LavenderDarkGameColors =
  SemanticGameColors(
    isDark = true,
    background = LavenderDarkBg,
    surface = LavenderDarkSurface,
    surfaceMuted = LavenderDarkSurfaceMuted,
    surfaceSubtle = LavenderDarkSurfaceSubtle,
    boardTray = LavenderDarkBoardTray,
    cellSurface = LavenderDarkCell,
    cellBorder = LavenderDarkCellBorder,
    border = LavenderDarkBorder,
    textPrimary = LavenderDarkTextPrimary,
    textSecondary = LavenderDarkTextSecondary,
    primaryButton = LavenderDarkPrimaryBtn,
    onPrimaryButton = LavenderDarkOnPrimaryBtn,
    xColor = LavenderDarkX,
    xSoft = LavenderDarkXSoft,
    oColor = LavenderDarkO,
    oSoft = LavenderDarkOSoft,
    winColor = LavenderDarkAccent,
    winSoft = LavenderDarkAccentSoft,
    winBorder = LavenderDarkAccentBorder,
    drawColor = LavenderDarkDraw,
    drawSoft = LavenderDarkDrawSoft,
    loseColor = LavenderDarkX,
    loseSoft = LavenderDarkXSoft,
  )

private val SunsetLightGameColors =
  SemanticGameColors(
    isDark = false,
    background = SunsetLightBg,
    surface = SunsetLightSurface,
    surfaceMuted = SunsetLightSurfaceMuted,
    surfaceSubtle = SunsetLightSurfaceSubtle,
    boardTray = SunsetLightBoardTray,
    cellSurface = SunsetLightCell,
    cellBorder = SunsetLightCellBorder,
    border = SunsetLightBorder,
    textPrimary = SunsetLightTextPrimary,
    textSecondary = SunsetLightTextSecondary,
    primaryButton = SunsetLightPrimaryBtn,
    onPrimaryButton = SunsetLightOnPrimaryBtn,
    xColor = SunsetLightX,
    xSoft = SunsetLightXSoft,
    oColor = SunsetLightO,
    oSoft = SunsetLightOSoft,
    winColor = SunsetLightAccent,
    winSoft = SunsetLightAccentSoft,
    winBorder = SunsetLightAccentBorder,
    drawColor = SunsetLightDraw,
    drawSoft = SunsetLightDrawSoft,
    loseColor = SunsetLightX,
    loseSoft = SunsetLightXSoft,
  )

private val SunsetDarkGameColors =
  SemanticGameColors(
    isDark = true,
    background = SunsetDarkBg,
    surface = SunsetDarkSurface,
    surfaceMuted = SunsetDarkSurfaceMuted,
    surfaceSubtle = SunsetDarkSurfaceSubtle,
    boardTray = SunsetDarkBoardTray,
    cellSurface = SunsetDarkCell,
    cellBorder = SunsetDarkCellBorder,
    border = SunsetDarkBorder,
    textPrimary = SunsetDarkTextPrimary,
    textSecondary = SunsetDarkTextSecondary,
    primaryButton = SunsetDarkPrimaryBtn,
    onPrimaryButton = SunsetDarkOnPrimaryBtn,
    xColor = SunsetDarkX,
    xSoft = SunsetDarkXSoft,
    oColor = SunsetDarkO,
    oSoft = SunsetDarkOSoft,
    winColor = SunsetDarkAccent,
    winSoft = SunsetDarkAccentSoft,
    winBorder = SunsetDarkAccentBorder,
    drawColor = SunsetDarkDraw,
    drawSoft = SunsetDarkDrawSoft,
    loseColor = SunsetDarkX,
    loseSoft = SunsetDarkXSoft,
  )

fun staticSwatchPair(palette: ColorPalette, isDark: Boolean): Pair<Color, Color> =
  when (palette) {
    ColorPalette.DEFAULT ->
      if (isDark) DefaultDarkX to DefaultDarkO else DefaultLightX to DefaultLightO
    ColorPalette.OCEAN -> if (isDark) OceanDarkX to OceanDarkO else OceanLightX to OceanLightO
    ColorPalette.FOREST -> if (isDark) ForestDarkX to ForestDarkO else ForestLightX to ForestLightO
    ColorPalette.LAVENDER ->
      if (isDark) LavenderDarkX to LavenderDarkO else LavenderLightX to LavenderLightO
    ColorPalette.SUNSET -> if (isDark) SunsetDarkX to SunsetDarkO else SunsetLightX to SunsetLightO
    ColorPalette.DYNAMIC ->
      if (isDark) DefaultDarkAccent to DefaultDarkO else DefaultLightAccent to DefaultLightO
  }

/**
 * Maps an Android 12+ (API 31+) Material You wallpaper ColorScheme across the entire game UI,
 * including X (primary), O (tertiary), win highlight (secondary), board tray, and tiles.
 */
private fun ColorScheme.toSemanticGameColors(isDark: Boolean): SemanticGameColors =
  SemanticGameColors(
    isDark = isDark,
    background = background,
    surface = if (isDark) surfaceContainer else surfaceContainerLowest,
    surfaceMuted = surfaceContainerHigh,
    surfaceSubtle = surfaceContainerLow,
    boardTray = surfaceContainerHighest,
    cellSurface = if (isDark) surfaceContainer else surfaceContainerLowest,
    cellBorder = outlineVariant,
    border = outlineVariant,
    textPrimary = onSurface,
    textSecondary = onSurfaceVariant,
    primaryButton = primary,
    onPrimaryButton = onPrimary,
    xColor = primary,
    xSoft = primaryContainer,
    oColor = tertiary,
    oSoft = tertiaryContainer,
    winColor = secondary,
    winSoft = secondaryContainer,
    winBorder = secondary.copy(alpha = 0.45f),
    drawColor = onSurfaceVariant,
    drawSoft = surfaceContainerHigh,
    loseColor = error,
    loseSoft = errorContainer,
  )

fun resolveStaticGameColors(palette: ColorPalette, isDark: Boolean): SemanticGameColors =
  when (palette) {
    ColorPalette.DEFAULT,
    ColorPalette.DYNAMIC -> if (isDark) DefaultDarkGameColors else DefaultLightGameColors
    ColorPalette.OCEAN -> if (isDark) OceanDarkGameColors else OceanLightGameColors
    ColorPalette.FOREST -> if (isDark) ForestDarkGameColors else ForestLightGameColors
    ColorPalette.LAVENDER -> if (isDark) LavenderDarkGameColors else LavenderLightGameColors
    ColorPalette.SUNSET -> if (isDark) SunsetDarkGameColors else SunsetLightGameColors
  }

fun supportsDynamicWallpaperColor(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

val LocalGameColors = staticCompositionLocalOf { DefaultLightGameColors }

val AppShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun TicTacToeTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  colorPalette: ColorPalette = ColorPalette.DEFAULT,
  content: @Composable () -> Unit,
) {
  val systemDark = isSystemInDarkTheme()
  val isDark =
    when (themeMode) {
      ThemeMode.LIGHT -> false
      ThemeMode.DARK -> true
      ThemeMode.SYSTEM -> systemDark
    }

  val context = LocalContext.current
  val useDynamic = colorPalette == ColorPalette.DYNAMIC && supportsDynamicWallpaperColor()

  val dynamicScheme =
    if (useDynamic) {
      if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
      null
    }

  val palette =
    if (dynamicScheme != null) {
      dynamicScheme.toSemanticGameColors(isDark = isDark)
    } else {
      resolveStaticGameColors(colorPalette, isDark = isDark)
    }

  val colorScheme =
    dynamicScheme
      ?: if (palette.isDark) {
        darkColorScheme(
          primary = palette.primaryButton,
          onPrimary = palette.onPrimaryButton,
          primaryContainer = palette.oSoft,
          onPrimaryContainer = palette.oColor,
          secondary = palette.xColor,
          onSecondary = Color.White,
          secondaryContainer = palette.xSoft,
          onSecondaryContainer = palette.xColor,
          tertiary = palette.winColor,
          onTertiary = Color(0xFF06251C),
          tertiaryContainer = palette.winSoft,
          onTertiaryContainer = palette.winColor,
          background = palette.background,
          onBackground = palette.textPrimary,
          surface = palette.surface,
          onSurface = palette.textPrimary,
          surfaceVariant = palette.surfaceMuted,
          onSurfaceVariant = palette.textSecondary,
          surfaceContainerLow = palette.surfaceSubtle,
          surfaceContainer = palette.surface,
          surfaceContainerHigh = palette.surfaceMuted,
          outline = palette.cellBorder,
          outlineVariant = palette.border,
        )
      } else {
        lightColorScheme(
          primary = palette.primaryButton,
          onPrimary = palette.onPrimaryButton,
          primaryContainer = palette.oSoft,
          onPrimaryContainer = palette.oColor,
          secondary = palette.xColor,
          onSecondary = Color.White,
          secondaryContainer = palette.xSoft,
          onSecondaryContainer = palette.xColor,
          tertiary = palette.winColor,
          onTertiary = Color.White,
          tertiaryContainer = palette.winSoft,
          onTertiaryContainer = palette.winColor,
          background = palette.background,
          onBackground = palette.textPrimary,
          surface = palette.surface,
          onSurface = palette.textPrimary,
          surfaceVariant = palette.surfaceMuted,
          onSurfaceVariant = palette.textSecondary,
          surfaceContainerLow = palette.surfaceSubtle,
          surfaceContainer = palette.surface,
          surfaceContainerHigh = palette.surfaceMuted,
          outline = palette.cellBorder,
          outlineVariant = palette.border,
        )
      }

  CompositionLocalProvider(LocalGameColors provides palette) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = AppTypography,
      shapes = AppShapes,
      content = content,
    )
  }
}

object GameTheme {
  val colors: SemanticGameColors
    @Composable get() = LocalGameColors.current
}
