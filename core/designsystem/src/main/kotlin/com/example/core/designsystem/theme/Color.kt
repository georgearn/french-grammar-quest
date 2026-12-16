package com.example.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// "Cahier" palette: a French school notebook. Violet school ink on lilac-ruled paper, with the
// red margin line kept for mistakes only. Dark ("Ardoise") is a neutral slate board, never navy.

internal object Cahier {
  val Ink = Color(0xFF5B3FA8)
  val InkContainer = Color(0xFFE9E2FA)
  val OnInkContainer = Color(0xFF24145A)
  val Slate = Color(0xFF5E5A71)
  val SlateContainer = Color(0xFFE4E1EE)
  val OnSlateContainer = Color(0xFF1B1928)
  val Ochre = Color(0xFF7F5300)
  val OchreContainer = Color(0xFFFFDDB0)
  val OnOchreContainer = Color(0xFF291800)
  val Margin = Color(0xFFB3261E)
  val MarginContainer = Color(0xFFF9DEDC)
  val OnMarginContainer = Color(0xFF410E0B)
  val Paper = Color(0xFFF2EFF8)
  val OnPaper = Color(0xFF1C1B21)
  val PaperVariant = Color(0xFFE6E2EF)
  val OnPaperVariant = Color(0xFF49455A)
  val Rule = Color(0xFF7A7590)
  val RuleFaint = Color(0xFFCBC6DA)
}

internal object Ardoise {
  val Ink = Color(0xFFCDBDFF)
  val OnInk = Color(0xFF33206E)
  val InkContainer = Color(0xFF4A3787)
  val OnInkContainer = Color(0xFFE9E2FA)
  val Slate = Color(0xFFC8C3D9)
  val OnSlate = Color(0xFF302D40)
  val SlateContainer = Color(0xFF474458)
  val OnSlateContainer = Color(0xFFE4E1EE)
  val Ochre = Color(0xFFF2BE6A)
  val OnOchre = Color(0xFF452B00)
  val OchreContainer = Color(0xFF5F4000)
  val OnOchreContainer = Color(0xFFFFDDB0)
  val Margin = Color(0xFFFFB4AB)
  val OnMargin = Color(0xFF690005)
  val MarginContainer = Color(0xFF93000A)
  val OnMarginContainer = Color(0xFFFFDAD6)
  val Board = Color(0xFF141317)
  val OnBoard = Color(0xFFE6E1E9)
  val BoardVariant = Color(0xFF48454F)
  val OnBoardVariant = Color(0xFFCAC4D3)
  val Rule = Color(0xFF948F9D)
  val RuleFaint = Color(0xFF48454F)
}

/**
 * Colours Material 3 has no slot for: grammar-token categories, success, and the warm accents.
 * They stay fixed under Material You, so a token keeps its meaning whatever the wallpaper.
 */
@Immutable
data class ExtendedColors(
  val success: Color,
  val successContainer: Color,
  val onSuccessContainer: Color,
  val ochre: Color,
  val ochreContainer: Color,
  val onOchreContainer: Color,
  val flame: Color,
  val flameContainer: Color,
  val onFlameContainer: Color,
  val teal: Color,
  val tealContainer: Color,
  val onTealContainer: Color,
  val margin: Color,
  val marginContainer: Color,
  val onMarginContainer: Color
)

internal val LightExtendedColors = ExtendedColors(
  success = Color(0xFF2E6B35),
  successContainer = Color(0xFFCDEBCF),
  onSuccessContainer = Color(0xFF0B3D17),
  ochre = Cahier.Ochre,
  ochreContainer = Cahier.OchreContainer,
  onOchreContainer = Cahier.OnOchreContainer,
  flame = Color(0xFF9C4320),
  flameContainer = Color(0xFFFFDBCC),
  onFlameContainer = Color(0xFF3A0E00),
  teal = Color(0xFF006A64),
  tealContainer = Color(0xFFB2EEE7),
  onTealContainer = Color(0xFF00201E),
  margin = Cahier.Margin,
  marginContainer = Cahier.MarginContainer,
  onMarginContainer = Cahier.OnMarginContainer
)

internal val DarkExtendedColors = ExtendedColors(
  success = Color(0xFF8FD694),
  successContainer = Color(0xFF1E4D26),
  onSuccessContainer = Color(0xFFCDEBCF),
  ochre = Ardoise.Ochre,
  ochreContainer = Ardoise.OchreContainer,
  onOchreContainer = Ardoise.OnOchreContainer,
  flame = Color(0xFFFFB59A),
  flameContainer = Color(0xFF73290B),
  onFlameContainer = Color(0xFFFFDBCC),
  teal = Color(0xFF84D6CE),
  tealContainer = Color(0xFF00504B),
  onTealContainer = Color(0xFFB2EEE7),
  margin = Ardoise.Margin,
  marginContainer = Ardoise.MarginContainer,
  onMarginContainer = Ardoise.OnMarginContainer
)

internal val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

/** The app's extra semantic colours: `AppColors.success`, `AppColors.tealContainer`… */
val AppColors: ExtendedColors
  @Composable
  @ReadOnlyComposable
  get() = LocalExtendedColors.current

/** One colour per rule family on the grammar map (see RuleGraph.family). */
object MapFamilyColors {
  private val light = mapOf(
    "cat-nom" to Color(0xFF00708F),
    "cat-c1" to Color(0xFF8A4F7D),
    "cat-pronoms" to Color(0xFF6A4FC4),
    "cat-adv" to Color(0xFF8F6300),
    "cat-verbes" to Color(0xFFB04A1E),
    "cat-avance" to Color(0xFF2E7A47)
  )
  private val dark = mapOf(
    "cat-nom" to Color(0xFF6FCFEA),
    "cat-c1" to Color(0xFFE39BD2),
    "cat-pronoms" to Color(0xFFB9A6FF),
    "cat-adv" to Color(0xFFF2BE6A),
    "cat-verbes" to Color(0xFFFF9E73),
    "cat-avance" to Color(0xFF8FD6A4)
  )
  private val fallbackLight = Color(0xFF7A7590)
  private val fallbackDark = Color(0xFFACA6BB)

  @Composable
  @ReadOnlyComposable
  fun forFamily(family: String): Color =
    if (LocalIsDarkTheme.current) dark[family] ?: fallbackDark else light[family] ?: fallbackLight
}
