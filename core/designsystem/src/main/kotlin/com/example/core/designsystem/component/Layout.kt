package com.example.core.designsystem.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.theme.AppShapes

/** Adds two paddings side by side, e.g. a list's own padding plus the space under the floating bars. */
@Stable
operator fun PaddingValues.plus(other: PaddingValues): PaddingValues = object : PaddingValues {
  override fun calculateLeftPadding(layoutDirection: LayoutDirection) =
    this@plus.calculateLeftPadding(layoutDirection) + other.calculateLeftPadding(layoutDirection)
  override fun calculateTopPadding() = this@plus.calculateTopPadding() + other.calculateTopPadding()
  override fun calculateRightPadding(layoutDirection: LayoutDirection) =
    this@plus.calculateRightPadding(layoutDirection) + other.calculateRightPadding(layoutDirection)
  override fun calculateBottomPadding() = this@plus.calculateBottomPadding() + other.calculateBottomPadding()
}

/**
 * A tinted note inside a card: icon, optional bold title, body. Every hint, trigger, pitfall and
 * error box in the app is one of these, so they share spacing, radius and type.
 */
@Composable
fun Callout(
  icon: ImageVector,
  container: Color,
  content: Color,
  modifier: Modifier = Modifier,
  title: String? = null,
  body: String? = null,
  onClick: (() -> Unit)? = null,
  trailing: (@Composable () -> Unit)? = null
) {
  val inner: @Composable () -> Unit = {
    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
      Icon(icon, contentDescription = null, tint = content, modifier = Modifier.padding(top = 1.dp).size(18.dp))
      Spacer(Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        title?.let {
          Text(it, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = content)
        }
        body?.let {
          Text(
            it,
            style = if (title == null) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
            color = content.copy(alpha = if (title == null) 1f else 0.85f)
          )
        }
      }
      trailing?.let {
        Spacer(Modifier.width(6.dp))
        it()
      }
    }
  }
  if (onClick != null) {
    Surface(onClick = onClick, shape = AppShapes.callout, color = container, modifier = modifier.fillMaxWidth(), content = inner)
  } else {
    Surface(shape = AppShapes.callout, color = container, modifier = modifier.fillMaxWidth(), content = inner)
  }
}
