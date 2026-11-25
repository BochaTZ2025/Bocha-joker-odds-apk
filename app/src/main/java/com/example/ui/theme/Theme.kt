package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val BochaDarkColorScheme = darkColorScheme(
  primary = EmeraldNeon,
  onPrimary = Color(0xFF041F0C),
  primaryContainer = BochaGreen,
  onPrimaryContainer = Color.White,
  secondary = GoldAmber,
  onSecondary = Color(0xFF1F1400),
  secondaryContainer = Color(0xFF2B2210),
  onSecondaryContainer = GoldPromoText,
  tertiary = TelegramBlue,
  onTertiary = Color(0xFF001B29),
  background = ObsidianBg,
  onBackground = TextPrimary,
  surface = ObsidianSurface,
  onSurface = TextPrimary,
  surfaceVariant = ObsidianElevated,
  onSurfaceVariant = TextSecondary,
  outline = BorderSubtle,
  outlineVariant = BorderEmerald,
  error = LostRed,
  onError = Color.White,
  errorContainer = Color(0xFF3F1317),
  onErrorContainer = LostRedSoft
)

val BochaShapes = Shapes(
  small = RoundedCornerShape(8.dp),
  medium = RoundedCornerShape(12.dp),
  large = RoundedCornerShape(16.dp),
  extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun BochaOddsTheme(
  content: @Composable () -> Unit
) {
  MaterialTheme(
    colorScheme = BochaDarkColorScheme,
    typography = AppTypography,
    shapes = BochaShapes,
    content = content
  )
}
