package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
  primary = NavyPrimary,
  onPrimary = Color.White,
  primaryContainer = NavyContainer,
  onPrimaryContainer = OnNavyContainer,
  secondary = CopperAccent,
  onSecondary = Color.White,
  secondaryContainer = CopperContainer,
  onSecondaryContainer = OnCopperContainer,
  tertiary = TealSecondary,
  onTertiary = Color.White,
  tertiaryContainer = TealContainer,
  onTertiaryContainer = NavyPrimary,
  background = SurfaceBackground,
  onBackground = InkPrimary,
  surface = SurfaceWhite,
  onSurface = InkPrimary,
  surfaceVariant = SurfaceSubtle,
  onSurfaceVariant = InkSecondary,
  outline = BorderHairline,
  outlineVariant = BorderHairline,
  error = StatusRed,
  onError = Color.White,
  errorContainer = StatusRedBg,
  onErrorContainer = StatusRed,
)

private val DarkColorScheme = darkColorScheme(
  primary = DarkPrimary,
  onPrimary = NavyPrimaryDark,
  primaryContainer = NavyPrimary,
  onPrimaryContainer = Color.White,
  secondary = DarkCopper,
  onSecondary = NavyPrimaryDark,
  secondaryContainer = Color(0xFF4A250E),
  onSecondaryContainer = Color(0xFFFFD8C2),
  tertiary = Color(0xFF7BB3CE),
  onTertiary = NavyPrimaryDark,
  background = DarkBg,
  onBackground = Color(0xFFF1F5F9),
  surface = DarkSurface,
  onSurface = Color(0xFFF1F5F9),
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = Color(0xFFCBD5E1),
  outline = DarkBorder,
  outlineVariant = DarkBorder,
  error = Color(0xFFF87171),
  onError = NavyPrimaryDark,
  errorContainer = Color(0xFF450A0A),
  onErrorContainer = Color(0xFFFECACA),
)

// Disciplined, professional POS shapes (avoiding overly rounded bubbly cards)
val ClyoShapes = Shapes(
  extraSmall = RoundedCornerShape(4.dp),
  small = RoundedCornerShape(6.dp),
  medium = RoundedCornerShape(8.dp),
  large = RoundedCornerShape(10.dp),
  extraLarge = RoundedCornerShape(12.dp),
)

@Composable
fun ClyoTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = AppTypography,
    shapes = ClyoShapes,
    content = content,
  )
}
