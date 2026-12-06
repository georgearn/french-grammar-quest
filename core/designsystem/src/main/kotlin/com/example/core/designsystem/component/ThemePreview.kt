package com.example.core.designsystem.component

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.theme.resolveColorScheme

/** The four looks the learner can pick. [OLED] is dark with a true-black page. */
enum class ThemeChoice { SYSTEM, LIGHT, DARK, OLED }

/**
 * A theme option drawn as a miniature of the app (page, card, callout, floating bar) in that
 * theme's real colours, so the choice is seen rather than read. [dynamic] draws it with the
 * Material You palette when that switch is on.
 */
@Composable
fun ThemeChoiceTile(
  choice: ThemeChoice,
  label: String,
  selected: Boolean,
  dynamic: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val light = remember(dynamic, context) { resolveColorScheme(false, false, dynamic, context) }
  val dark = remember(dynamic, context) { resolveColorScheme(true, false, dynamic, context) }
  val oled = remember(dynamic, context) { resolveColorScheme(true, true, dynamic, context) }
  val colors = MaterialTheme.colorScheme
  val shape = RoundedCornerShape(20.dp)

  Column(
    modifier = modifier
      .clip(shape)
      .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
    verticalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .aspectRatio(1.25f)
        .clip(shape)
        .border(
          width = if (selected) 3.dp else 1.dp,
          color = if (selected) colors.primary else colors.outline.copy(alpha = 0.4f),
          shape = shape
        )
    ) {
      Canvas(Modifier.fillMaxSize()) {
        when (choice) {
          ThemeChoice.LIGHT -> miniScreen(light)
          ThemeChoice.DARK -> miniScreen(dark)
          ThemeChoice.OLED -> miniScreen(oled)
          ThemeChoice.SYSTEM -> {
            clipRect(right = size.width / 2) { miniScreen(light) }
            clipRect(left = size.width / 2) { miniScreen(dark) }
            drawLine(
              color = colors.outline.copy(alpha = 0.5f),
              start = Offset(size.width / 2, 0f),
              end = Offset(size.width / 2, size.height),
              strokeWidth = 1.dp.toPx()
            )
          }
        }
      }
      if (selected) {
        Box(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(8.dp)
            .size(24.dp)
            .background(colors.primary, CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Icon(Icons.Default.Check, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(16.dp))
        }
      }
    }
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      color = if (selected) colors.onSurface else colors.onSurfaceVariant,
      modifier = Modifier.padding(start = 4.dp)
    )
  }
}

/** The wallpaper palette Material You would use, as four dots; nothing on devices without it. */
@Composable
fun DynamicPaletteDots(dark: Boolean, modifier: Modifier = Modifier) {
  if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
  val context = LocalContext.current
  val scheme = remember(dark, context) { resolveColorScheme(dark, false, true, context) }
  Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
    listOf(scheme.primary, scheme.tertiary, scheme.secondary, scheme.primaryContainer).forEach { color ->
      Box(
        Modifier
          .size(22.dp)
          .background(color, CircleShape)
          .border(2.dp, MaterialTheme.colorScheme.surfaceContainerLow, CircleShape)
      )
    }
  }
}

private fun DrawScope.miniScreen(s: ColorScheme) {
  val w = size.width
  val h = size.height
  fun round(r: Float) = CornerRadius(r)
  drawRect(s.background)

  // Top bar: brand tile, title, language capsule.
  drawRoundRect(s.primary, Offset(.07f * w, .08f * h), Size(.09f * w, .09f * w), round(.025f * w))
  drawRoundRect(s.onSurface, Offset(.19f * w, .105f * h), Size(.26f * w, .045f * h), round(.02f * h))
  drawRoundRect(s.surfaceContainerHigh, Offset(.66f * w, .075f * h), Size(.27f * w, .1f * h), round(.05f * h))
  drawCircle(s.secondaryContainer, .038f * h, Offset(.725f * w, .125f * h))

  // Card with a title, a text line, a callout and an accent button.
  val cardTop = .25f * h
  val cardH = .46f * h
  drawRoundRect(s.surfaceContainerLow, Offset(.07f * w, cardTop), Size(.86f * w, cardH), round(.06f * w))
  drawRoundRect(
    s.outlineVariant.copy(alpha = .6f), Offset(.07f * w, cardTop), Size(.86f * w, cardH), round(.06f * w),
    style = Stroke(1f)
  )
  drawRoundRect(s.onSurface, Offset(.13f * w, cardTop + .05f * h), Size(.5f * w, .045f * h), round(.02f * h))
  drawRoundRect(
    s.onSurfaceVariant.copy(alpha = .6f), Offset(.13f * w, cardTop + .12f * h), Size(.36f * w, .03f * h), round(.015f * h)
  )
  drawRoundRect(s.surfaceContainerHigh, Offset(.13f * w, cardTop + .19f * h), Size(.74f * w, .1f * h), round(.03f * w))
  drawRoundRect(s.primary, Offset(.13f * w, cardTop + .33f * h), Size(.74f * w, .08f * h), round(.04f * h))

  // Floating navigation pill with the first tab selected.
  val navTop = .79f * h
  val navH = .13f * h
  drawRoundRect(s.surfaceContainerLow, Offset(.14f * w, navTop), Size(.72f * w, navH), round(navH / 2))
  drawRoundRect(
    s.outline.copy(alpha = .35f), Offset(.14f * w, navTop), Size(.72f * w, navH), round(navH / 2), style = Stroke(1f)
  )
  val cy = navTop + navH / 2
  drawRoundRect(s.secondaryContainer, Offset(.24f * w, cy - .04f * h), Size(.14f * w, .08f * h), round(.04f * h))
  drawCircle(s.onSecondaryContainer, .02f * h, Offset(.31f * w, cy))
  drawCircle(s.onSurfaceVariant, .02f * h, Offset(.5f * w, cy))
  drawCircle(s.onSurfaceVariant, .02f * h, Offset(.69f * w, cy))
}
