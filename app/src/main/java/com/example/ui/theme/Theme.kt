package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ArqovenColorScheme =
  darkColorScheme(
    primary = ArqAmber,
    onPrimary = VoidBlack,
    primaryContainer = ArqAmberContainer,
    onPrimaryContainer = ArqAmberBright,
    secondary = ArqAzure,
    onSecondary = TextPrimary,
    secondaryContainer = ArqAzureContainer,
    onSecondaryContainer = ArqAzureLight,
    tertiary = GreentextLime,
    onTertiary = VoidBlack,
    background = VoidBlack,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = CharcoalElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = VoidBlack,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = CharcoalElevated,
    surfaceContainerHigh = SlateHighlight,
    surfaceContainerHighest = HairlineBorder,
    outline = HairlineBorder,
    outlineVariant = HairlineBorder,
    error = FireCoral,
    onError = VoidBlack,
    errorContainer = FireCoralContainer,
    onErrorContainer = FireCoral,
  )

val ArqShapes =
  Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp),
  )

@Composable
fun VoidBoardTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = ArqovenColorScheme,
    typography = Typography,
    shapes = ArqShapes,
    content = content,
  )
}
