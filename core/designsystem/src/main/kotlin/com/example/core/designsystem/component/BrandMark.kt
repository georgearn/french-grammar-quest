package com.example.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The app's mark: a speech bubble holding the French guillemets « ». Quoting, speaking and
 * example sentences are what the app teaches grammar through. The same geometry is the launcher
 * icon (`res/drawable/ic_launcher_foreground.xml`); keep the two in step.
 */
@Composable
fun BrandMark(
  modifier: Modifier = Modifier,
  size: Dp = 32.dp,
  bubble: Color = MaterialTheme.colorScheme.primary,
  quotes: Color = MaterialTheme.colorScheme.onPrimary
) {
  val bubblePath = remember { PathParser().parsePathString(BUBBLE).toPath() }
  val quotePaths = remember { QUOTES.map { PathParser().parsePathString(it).toPath() } }
  Canvas(modifier = modifier.size(size).semantics { contentDescription = "" }) {
    scale(this.size.width / VIEWPORT, pivot = androidx.compose.ui.geometry.Offset.Zero) {
      drawPath(bubblePath, bubble)
      quotePaths.forEach { drawPath(it, quotes) }
    }
  }
}

private const val VIEWPORT = 24f

/** Rounded bubble with a tail at its lower left, in a 24 × 24 box. */
private const val BUBBLE =
  "M6,3 H18 A4,4 0 0 1 22,7 V13 A4,4 0 0 1 18,17 H10.5 L6.5,21.2 L6.5,17 H6 A4,4 0 0 1 2,13 V7 A4,4 0 0 1 6,3 Z"

/** « (two chevrons pointing left) then » (two pointing right), centred in the bubble. */
private val QUOTES = listOf(
  "M7.1,7.6 L5.2,10 L7.1,12.4 L8.2,12.4 L6.3,10 L8.2,7.6 Z",
  "M9.4,7.6 L7.5,10 L9.4,12.4 L10.5,12.4 L8.6,10 L10.5,7.6 Z",
  "M14.6,7.6 L16.5,10 L14.6,12.4 L13.5,12.4 L15.4,10 L13.5,7.6 Z",
  "M16.9,7.6 L18.8,10 L16.9,12.4 L15.8,12.4 L17.7,10 L15.8,7.6 Z"
)
