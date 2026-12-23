package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ZemenLightColorScheme = lightColorScheme(
  primary = ZemenGreen,
  onPrimary = Color.White,
  primaryContainer = ZemenGreenSoftLight,
  onPrimaryContainer = ZemenGreenDark,
  secondary = BingoBlue,
  onSecondary = Color.White,
  tertiary = WinGold,
  onTertiary = WinGoldText,
  background = LightBackground,
  onBackground = LightTextPrimary,
  surface = LightSurface,
  onSurface = LightTextPrimary,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = LightTextSecondary,
  outline = LightBorder,
  outlineVariant = LightBorder,
  error = BingoRed,
  onError = Color.White,
)

private val ZemenDarkColorScheme = darkColorScheme(
  primary = ZemenGreen,
  onPrimary = Color.White,
  primaryContainer = ZemenGreenSoftDark,
  onPrimaryContainer = ZemenGreenLight,
  secondary = BingoBlue,
  onSecondary = Color.White,
  tertiary = WinGold,
  onTertiary = WinGoldText,
  background = DarkBackground,
  onBackground = DarkTextPrimary,
  surface = DarkSurface,
  onSurface = DarkTextPrimary,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = DarkTextSecondary,
  outline = DarkBorder,
  outlineVariant = DarkBorder,
  error = MarkBrightRed,
  onError = Color.White,
)

private val ZemenShapes = Shapes(
  small = RoundedCornerShape(8.dp),
  medium = RoundedCornerShape(12.dp),
  large = RoundedCornerShape(18.dp),
  extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun ZemenBingoTheme(
  darkTheme: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) ZemenDarkColorScheme else ZemenLightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = ZemenShapes,
    content = content,
  )
}
