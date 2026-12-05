package com.example.core.designsystem.theme

import com.example.core.model.Appearance
import com.example.core.model.GlassStyle
import com.example.core.model.ThemeMode
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/** Whether the applied theme is dark (resolves [ThemeMode.SYSTEM]). */
internal val LocalIsDarkTheme = staticCompositionLocalOf { false }

internal val LocalGlassStyle = staticCompositionLocalOf { GlassStyle() }

@Composable
fun ThemeMode.isDark(): Boolean = when (this) {
  ThemeMode.SYSTEM -> isSystemInDarkTheme()
  ThemeMode.LIGHT -> false
  ThemeMode.DARK -> true
}

private val CahierLight = lightColorScheme(
  primary = Cahier.Ink,
  onPrimary = Color.White,
  primaryContainer = Cahier.InkContainer,
  onPrimaryContainer = Cahier.OnInkContainer,
  secondary = Cahier.Slate,
  onSecondary = Color.White,
  secondaryContainer = Cahier.SlateContainer,
  onSecondaryContainer = Cahier.OnSlateContainer,
  tertiary = Cahier.Ochre,
  onTertiary = Color.White,
  tertiaryContainer = Cahier.OchreContainer,
  onTertiaryContainer = Cahier.OnOchreContainer,
  error = Cahier.Margin,
  onError = Color.White,
  errorContainer = Cahier.MarginContainer,
  onErrorContainer = Cahier.OnMarginContainer,
  background = Cahier.Paper,
  onBackground = Cahier.OnPaper,
  surface = Cahier.Paper,
  onSurface = Cahier.OnPaper,
  surfaceVariant = Cahier.PaperVariant,
  onSurfaceVariant = Cahier.OnPaperVariant,
  outline = Cahier.Rule,
  outlineVariant = Cahier.RuleFaint,
  surfaceTint = Cahier.Ink,
  inverseSurface = Color(0xFF312F37),
  inverseOnSurface = Color(0xFFF4EFF7),
  inversePrimary = Ardoise.Ink,
  surfaceContainerLowest = Color.White,
  surfaceContainerLow = Color(0xFFF6F4FA),
  surfaceContainer = Color(0xFFF1EEF6),
  surfaceContainerHigh = Color(0xFFEBE8F1),
  surfaceContainerHighest = Color(0xFFE5E2EB),
  surfaceDim = Color(0xFFDDD9E3),
  surfaceBright = Cahier.Paper
)

private val ArdoiseDark = darkColorScheme(
  primary = Ardoise.Ink,
  onPrimary = Ardoise.OnInk,
  primaryContainer = Ardoise.InkContainer,
  onPrimaryContainer = Ardoise.OnInkContainer,
  secondary = Ardoise.Slate,
  onSecondary = Ardoise.OnSlate,
  secondaryContainer = Ardoise.SlateContainer,
  onSecondaryContainer = Ardoise.OnSlateContainer,
  tertiary = Ardoise.Ochre,
  onTertiary = Ardoise.OnOchre,
  tertiaryContainer = Ardoise.OchreContainer,
  onTertiaryContainer = Ardoise.OnOchreContainer,
  error = Ardoise.Margin,
  onError = Ardoise.OnMargin,
  errorContainer = Ardoise.MarginContainer,
  onErrorContainer = Ardoise.OnMarginContainer,
  background = Ardoise.Board,
  onBackground = Ardoise.OnBoard,
  surface = Ardoise.Board,
  onSurface = Ardoise.OnBoard,
  surfaceVariant = Ardoise.BoardVariant,
  onSurfaceVariant = Ardoise.OnBoardVariant,
  outline = Ardoise.Rule,
  outlineVariant = Ardoise.RuleFaint,
  surfaceTint = Ardoise.Ink,
  inverseSurface = Ardoise.OnBoard,
  inverseOnSurface = Color(0xFF312F37),
  inversePrimary = Cahier.Ink,
  surfaceContainerLowest = Color(0xFF0F0E12),
  surfaceContainerLow = Color(0xFF1C1B20),
  surfaceContainer = Color(0xFF201F25),
  surfaceContainerHigh = Color(0xFF2B2930),
  surfaceContainerHighest = Color(0xFF36343B),
  surfaceDim = Ardoise.Board,
  surfaceBright = Color(0xFF3A383F)
)

/** OLED: true black canvas; containers keep small lifts so cards still read as cards. */
private fun ColorScheme.toPureBlack(): ColorScheme = copy(
  background = Color.Black,
  surface = Color.Black,
  surfaceDim = Color.Black,
  surfaceContainerLowest = Color.Black,
  surfaceContainerLow = Color(0xFF0D0C10),
  surfaceContainer = Color(0xFF131216),
  surfaceContainerHigh = Color(0xFF1B1A1F),
  surfaceContainerHighest = Color(0xFF242228),
  surfaceBright = Color(0xFF2C2A31)
)

@Composable
fun FrenchGrammarTheme(
  appearance: Appearance = Appearance(),
  content: @Composable () -> Unit
) {
  val dark = appearance.themeMode.isDark()
  val context = LocalContext.current
  val useDynamic = appearance.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
  val colorScheme = remember(dark, useDynamic, appearance.pureBlack, context) {
    val base = when {
      useDynamic && dark -> dynamicDarkColorScheme(context)
      useDynamic -> dynamicLightColorScheme(context)
      dark -> ArdoiseDark
      else -> CahierLight
    }
    if (dark && appearance.pureBlack) base.toPureBlack() else base
  }

  CompositionLocalProvider(
    LocalIsDarkTheme provides dark,
    LocalExtendedColors provides if (dark) DarkExtendedColors else LightExtendedColors,
    LocalGlassStyle provides appearance.glass
  ) {
    MaterialTheme(colorScheme = colorScheme, typography = Typography, shapes = MaterialShapes, content = content)
  }
}
