package com.example.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.theme.AppShapes
import com.example.core.model.GlassStyle
import com.example.core.designsystem.theme.LocalGlassStyle
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

/**
 * Frosted glass: whatever is drawn into [hazeState] behind this element shows through, blurred and
 * tinted with [tint]. With glass turned off it becomes a plain opaque surface of the same tint.
 */
@Composable
fun Modifier.glass(
  hazeState: HazeState,
  shape: Shape,
  tint: Color,
  style: GlassStyle = LocalGlassStyle.current,
  outline: Color = Color.Unspecified
): Modifier {
  val blurStyle = remember(style.blurRadius, style.tintAlpha, tint) {
    HazeBlurStyle {
      blurRadius(style.blurRadius.dp)
      backgroundColor(tint)
      noiseFactor(0.06f)
      colorEffects(listOf(HazeColorEffect.tint(tint.copy(alpha = style.tintAlpha))))
      // Shown where blur cannot run: keep text readable.
      fallbackColorEffect(HazeColorEffect.tint(tint.copy(alpha = maxOf(style.tintAlpha, 0.92f))))
    }
  }
  val base = clip(shape)
  val surface = if (style.enabled) {
    base.hazeBlur(input = HazeInput.Backdrop(hazeState), style = blurStyle)
  } else {
    base.background(tint, shape)
  }
  return if (outline.isSpecified) surface.border(1.dp, outline, shape) else surface
}

/** One destination of [FloatingNavBar]. */
data class NavBarItem(
  val key: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector
)

/**
 * The floating navigation pill. Content scrolls under it; see [glass]. With labels hidden the pill
 * shrinks from 67 to 56 dp, the indicator turns into a circle, and each icon carries its label as
 * content description.
 */
@Composable
fun FloatingNavBar(
  items: List<NavBarItem>,
  selectedKey: String?,
  onSelect: (NavBarItem) -> Unit,
  hazeState: HazeState,
  modifier: Modifier = Modifier,
  style: GlassStyle = LocalGlassStyle.current
) {
  val colors = MaterialTheme.colorScheme
  Row(
    modifier = modifier
      .widthIn(max = 480.dp)
      .fillMaxWidth()
      .then(if (style.enabled) Modifier else Modifier.shadow(8.dp, AppShapes.pill))
      .glass(
        hazeState = hazeState,
        shape = AppShapes.pill,
        tint = if (style.enabled) colors.surfaceContainer else colors.surfaceContainerHigh,
        style = style,
        outline = colors.outlineVariant.copy(alpha = if (style.enabled) 0.45f else 0f)
      )
      .padding(horizontal = 8.dp, vertical = if (style.showLabels) 8.dp else 4.dp)
      .animateContentSize()
      .selectableGroup()
      .testTag("app_bottom_nav"),
    horizontalArrangement = Arrangement.SpaceEvenly,
    verticalAlignment = Alignment.CenterVertically
  ) {
    items.forEach { item ->
      NavPillItem(
        item = item,
        selected = item.key == selectedKey,
        showLabel = style.showLabels,
        onClick = { onSelect(item) },
        modifier = Modifier.weight(1f)
      )
    }
  }
}

@Composable
private fun NavPillItem(
  item: NavBarItem,
  selected: Boolean,
  showLabel: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val colors = MaterialTheme.colorScheme
  val indicator by animateColorAsState(
    if (selected) colors.secondaryContainer else Color.Transparent,
    label = "navIndicator"
  )
  val content by animateColorAsState(
    if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
    label = "navContent"
  )
  // Labels on: a 32 dp pill above the label. Labels off: a 40 dp circle, so the bar can shrink.
  val indicatorHeight by animateDpAsState(if (showLabel) 32.dp else 40.dp, label = "navIndicatorHeight")
  val indicatorWidth by animateDpAsState(
    when {
      !showLabel -> 40.dp
      selected -> 60.dp
      else -> 48.dp
    },
    label = "navIndicatorWidth"
  )

  Column(
    modifier = modifier
      .heightIn(min = 48.dp)
      .clip(AppShapes.pill)
      .selectable(selected = selected, onClick = onClick, role = Role.Tab)
      .testTag("nav_${item.key}"),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center
  ) {
    Box(
      modifier = Modifier
        .height(indicatorHeight)
        .width(indicatorWidth)
        .background(indicator, AppShapes.pill),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
        contentDescription = if (showLabel) null else item.label,
        tint = content,
        modifier = Modifier.size(22.dp)
      )
    }
    AnimatedVisibility(
      visible = showLabel,
      enter = fadeIn() + expandVertically(),
      exit = fadeOut() + shrinkVertically()
    ) {
      Text(
        text = item.label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = content,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = 2.dp)
      )
    }
  }
}

/** Full-width glass strip behind the top app bar, so content scrolls under it too. */
@Composable
fun Modifier.glassTopBar(hazeState: HazeState): Modifier {
  val style = LocalGlassStyle.current
  return glass(
    hazeState = hazeState,
    shape = RectangleShape,
    tint = MaterialTheme.colorScheme.surface,
    style = style.copy(tintAlpha = maxOf(style.tintAlpha, 0.7f))
  )
}
