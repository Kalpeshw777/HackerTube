package org.hackertube.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
  primary = HackerOrange,
  onPrimary = Color.White,
  primaryContainer = Color(0x55FF6600),
  onPrimaryContainer = Color(0xFFFFD8C2),
  secondary = GoodBlueDark,
  onSecondary = Color(0xFF00254D),
  secondaryContainer = Bg2Dark,
  onSecondaryContainer = TextDark,
  tertiary = GoodBlueDark,
  background = BgDark,
  onBackground = TextDark,
  surface = Color(0xFF111520),
  onSurface = TextDark,
  surfaceVariant = Color(0xFF1B2130),
  onSurfaceVariant = MutedDark,
  surfaceContainer = Color(0xFF161B28),
  surfaceContainerLow = Color(0xFF10141E),
  surfaceContainerHigh = Bg3Dark,
  outline = Color(0xFF394257),
  outlineVariant = Color(0x28FFFFFF),
)

private val LightColorScheme = lightColorScheme(
  primary = HackerOrange,
  onPrimary = Color.White,
  primaryContainer = Color(0xFFFFE2CF),
  onPrimaryContainer = Color(0xFF5C2200),
  secondary = GoodBlueLight,
  onSecondary = Color.White,
  secondaryContainer = Bg2Light,
  onSecondaryContainer = TextLight,
  tertiary = GoodBlueLight,
  background = BgLight,
  onBackground = TextLight,
  surface = Color(0xFFF7FAFF),
  onSurface = TextLight,
  surfaceVariant = Color(0xFFE2E9F4),
  onSurfaceVariant = MutedLight,
  surfaceContainer = Color(0xFFEBF1FA),
  surfaceContainerLow = Color(0xFFF2F6FC),
  surfaceContainerHigh = Bg3Light,
  outline = Color(0xFFBFCADB),
  outlineVariant = Color(0x1C0F172A),
)

@Composable
fun HackerTubeTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  performanceConfig: PerformanceConfig = PerformanceConfig(),
  content: @Composable () -> Unit,
) {
  val glassPalette = if (darkTheme) DarkLiquidGlassPalette else LightLiquidGlassPalette
  CompositionLocalProvider(
    LocalLiquidGlassPalette provides glassPalette,
    LocalPerformanceConfig provides performanceConfig,
  ) {
    MaterialTheme(
      colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
      typography = Typography,
      content = content,
    )
  }
}
