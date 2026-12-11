package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val Book3DColorScheme = darkColorScheme(
  primary = WarmAmber,
  onPrimary = MidnightBg,
  primaryContainer = DeepAmber.copy(alpha = 0.22f),
  onPrimaryContainer = SoftAmber,
  secondary = ElectricIndigo,
  onSecondary = Color.White,
  secondaryContainer = ElectricIndigo.copy(alpha = 0.2f),
  onSecondaryContainer = SoftIndigo,
  tertiary = EmeraldAccent,
  onTertiary = MidnightBg,
  background = MidnightBg,
  onBackground = TextLight,
  surface = SlateSurface,
  onSurface = TextLight,
  surfaceVariant = SlateSurfaceElevated,
  onSurfaceVariant = TextMutedLight,
  outline = SlateOutline,
  error = RoseError,
  onError = Color.White,
)

private val Book3DShapes = Shapes(
  small = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
  medium = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
  large = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
)

@Composable
fun Book3DTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = Book3DColorScheme,
    typography = Book3DTypography,
    shapes = Book3DShapes,
    content = content,
  )
}
