package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.data.ServerTheme

private val EmeraldScheme = darkColorScheme(
  primary = EmeraldPrimary,
  onPrimary = EmeraldOnPrimary,
  primaryContainer = EmeraldPrimaryContainer,
  onPrimaryContainer = EmeraldOnPrimaryContainer,
  secondary = EmeraldSecondary,
  background = EmeraldBg,
  onBackground = EmeraldOnBg,
  surface = EmeraldSurface,
  onSurface = EmeraldOnBg,
  surfaceVariant = EmeraldSurfaceHigh,
  onSurfaceVariant = EmeraldOnSurfaceMuted,
  surfaceContainerLow = EmeraldSurface,
  surfaceContainer = EmeraldSurfaceHigh,
  surfaceContainerHigh = EmeraldSurfaceHighest,
  outline = EmeraldOutline,
  outlineVariant = EmeraldOutline,
  error = StatusError,
)

private val OledScheme = darkColorScheme(
  primary = EmeraldPrimary,
  onPrimary = EmeraldOnPrimary,
  primaryContainer = EmeraldPrimaryContainer,
  onPrimaryContainer = EmeraldOnPrimaryContainer,
  secondary = EmeraldSecondary,
  background = OledBg,
  onBackground = EmeraldOnBg,
  surface = OledSurface,
  onSurface = EmeraldOnBg,
  surfaceVariant = OledSurfaceHigh,
  onSurfaceVariant = EmeraldOnSurfaceMuted,
  surfaceContainerLow = OledSurface,
  surfaceContainer = OledSurfaceHigh,
  surfaceContainerHigh = OledSurfaceHighest,
  outline = OledOutline,
  outlineVariant = OledOutline,
  error = StatusError,
)

private val OceanScheme = darkColorScheme(
  primary = OceanPrimary,
  onPrimary = OceanOnPrimary,
  primaryContainer = OceanPrimaryContainer,
  onPrimaryContainer = OceanOnPrimaryContainer,
  secondary = EmeraldPrimary,
  background = OceanBg,
  onBackground = OceanOnBg,
  surface = OceanSurface,
  onSurface = OceanOnBg,
  surfaceVariant = OceanSurfaceHigh,
  onSurfaceVariant = OceanOnSurfaceMuted,
  surfaceContainerLow = OceanSurface,
  surfaceContainer = OceanSurfaceHigh,
  surfaceContainerHigh = OceanSurfaceHighest,
  outline = OceanOutline,
  outlineVariant = OceanOutline,
  error = StatusError,
)

private val LightScheme = lightColorScheme(
  primary = LightPrimary,
  onPrimary = LightOnPrimary,
  primaryContainer = LightPrimaryContainer,
  onPrimaryContainer = LightOnPrimaryContainer,
  secondary = EmeraldSecondary,
  background = LightBg,
  onBackground = LightOnBg,
  surface = LightSurface,
  onSurface = LightOnBg,
  surfaceVariant = LightSurfaceHigh,
  onSurfaceVariant = LightOnSurfaceMuted,
  surfaceContainerLow = LightSurface,
  surfaceContainer = LightSurfaceHigh,
  surfaceContainerHigh = LightSurfaceHighest,
  outline = LightOutline,
  outlineVariant = LightOutline,
  error = StatusError,
)

val HomedroidShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun HomedroidTheme(
  serverTheme: ServerTheme = ServerTheme.EMERALD,
  content: @Composable () -> Unit,
) {
  val colorScheme = when (serverTheme) {
    ServerTheme.EMERALD -> EmeraldScheme
    ServerTheme.OLED -> OledScheme
    ServerTheme.OCEAN -> OceanScheme
    ServerTheme.LIGHT -> LightScheme
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = HomedroidTypography,
    shapes = HomedroidShapes,
    content = content,
  )
}
