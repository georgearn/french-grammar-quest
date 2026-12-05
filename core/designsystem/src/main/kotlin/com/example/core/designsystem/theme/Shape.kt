package com.example.core.designsystem.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * One radius per level of hierarchy, so nesting reads at a glance: a card holds callouts,
 * a callout holds chips. The floating bar is a full pill.
 */
object AppShapes {
  val card = RoundedCornerShape(20.dp)
  val callout = RoundedCornerShape(14.dp)
  val chip = RoundedCornerShape(10.dp)
  val pill = CircleShape
}

internal val MaterialShapes = Shapes(
  extraSmall = RoundedCornerShape(6.dp),
  small = AppShapes.chip,
  medium = AppShapes.callout,
  large = AppShapes.card,
  extraLarge = RoundedCornerShape(28.dp)
)
