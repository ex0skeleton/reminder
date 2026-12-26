package com.ex0skeleton.remwiz.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val RemWizDarkColorScheme = darkColorScheme(
  primary = PureWhite,
  onPrimary = ObsidianBlack,
  primaryContainer = CharcoalElevated,
  onPrimaryContainer = PureWhite,
  secondary = CoolSilver,
  onSecondary = ObsidianBlack,
  secondaryContainer = CarbonSurface,
  onSecondaryContainer = SoftWhite,
  background = ObsidianBlack,
  onBackground = PureWhite,
  surface = CarbonSurface,
  onSurface = PureWhite,
  surfaceVariant = CharcoalElevated,
  onSurfaceVariant = CoolSilver,
  outline = GlassBorderBright,
  outlineVariant = GlassBorderSubtle,
)

@Composable
fun RemWizTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = RemWizDarkColorScheme,
    typography = Typography,
    content = content,
  )
}
