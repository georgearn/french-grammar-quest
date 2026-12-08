package com.example.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.designsystem.theme.AppShapes

/** The app's mark: a cedilla, the most French of letters, in an ink tile. */
@Composable
internal fun BrandMark(modifier: Modifier = Modifier) {
  Box(
    modifier = modifier
      .size(32.dp)
      .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp)),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = "ç",
      color = MaterialTheme.colorScheme.onPrimary,
      fontFamily = FontFamily.Serif,
      fontWeight = FontWeight.Bold,
      fontSize = 20.sp
    )
  }
}

/** FR/EN and Settings in one quiet capsule, instead of a chip next to a gear. */
@Composable
internal fun HeaderCapsule(
  isEnglish: Boolean,
  onToggleLanguage: () -> Unit,
  onOpenSettings: (() -> Unit)?,
  modifier: Modifier = Modifier
) {
  val colors = MaterialTheme.colorScheme
  Surface(
    shape = AppShapes.pill,
    color = colors.surfaceContainerHigh.copy(alpha = 0.72f),
    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.5f)),
    modifier = modifier.padding(end = 8.dp)
  ) {
    Row(
      modifier = Modifier
        .padding(4.dp)
        .testTag("language_toggle"),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
      Row(modifier = Modifier.selectableGroup()) {
        LanguageSegment(
          label = "FR",
          description = stringResource(R.string.language_back_to_french),
          selected = !isEnglish,
          onSelect = { if (isEnglish) onToggleLanguage() }
        )
        LanguageSegment(
          label = "EN",
          description = stringResource(R.string.language_show_english),
          selected = isEnglish,
          onSelect = { if (!isEnglish) onToggleLanguage() }
        )
      }
      if (onOpenSettings != null) {
        IconButton(onClick = onOpenSettings, modifier = Modifier.size(40.dp)) {
          Icon(
            Icons.Outlined.Settings,
            contentDescription = stringResource(R.string.settings_title),
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
          )
        }
      }
    }
  }
}

@Composable
private fun LanguageSegment(label: String, description: String, selected: Boolean, onSelect: () -> Unit) {
  val colors = MaterialTheme.colorScheme
  val background by animateColorAsState(
    if (selected) colors.secondaryContainer else Color.Transparent,
    label = "segment"
  )
  Box(
    modifier = Modifier
      .height(40.dp)
      .widthIn(min = 44.dp)
      .clip(AppShapes.pill)
      .background(background)
      .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton)
      .semantics { contentDescription = description }
      .padding(horizontal = 10.dp),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      color = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant
    )
  }
}
