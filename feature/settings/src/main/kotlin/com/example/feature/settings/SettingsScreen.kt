package com.example.feature.settings

import androidx.compose.material3.SliderDefaults
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Dock
import androidx.compose.material.icons.filled.Palette
import com.example.core.designsystem.theme.AppColors
import com.example.core.designsystem.component.DynamicPaletteDots
import com.example.core.designsystem.component.ThemeChoiceTile
import com.example.core.designsystem.component.ThemeChoice
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.selection.toggleable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.feature.settings.R
import com.example.core.ui.R as UiR
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.designsystem.component.FloatingNavBar
import com.example.core.designsystem.component.NavBarItem
import com.example.core.designsystem.component.plus
import com.example.core.designsystem.theme.AppShapes
import com.example.core.model.Appearance
import com.example.core.model.GlassStyle
import com.example.core.model.ThemeMode
import com.example.core.designsystem.theme.isDark
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  modifier: Modifier = Modifier,
  contentPadding: PaddingValues = PaddingValues()
) {
  val viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory)
  val appearance by viewModel.appearance.collectAsStateWithLifecycle()
  val apiKey by viewModel.geminiApiKey.collectAsStateWithLifecycle()
  val update = viewModel::updateAppearance
  val choice = appearance.choice()

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(contentPadding + PaddingValues(16.dp))
      .navigationBarsPadding(),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    SettingsSection(
      icon = Icons.Default.Palette,
      title = stringResource(R.string.settings_appearance),
      subtitle = stringResource(R.string.settings_appearance_desc)
    ) {
      val options = listOf(
        ThemeChoice.SYSTEM to R.string.theme_system,
        ThemeChoice.LIGHT to R.string.theme_light,
        ThemeChoice.DARK to R.string.theme_dark,
        ThemeChoice.OLED to R.string.theme_oled
      )
      Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        options.chunked(2).forEach { row ->
          Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            row.forEach { (option, label) ->
              ThemeChoiceTile(
                choice = option,
                label = stringResource(label),
                selected = choice == option,
                dynamic = appearance.dynamicColor,
                onClick = { update { it.withChoice(option) } },
                modifier = Modifier.weight(1f)
              )
            }
          }
        }
      }
      SettingsGroup {
        if (choice == ThemeChoice.SYSTEM) {
          SwitchRow(
            title = stringResource(R.string.settings_pure_black),
            description = stringResource(R.string.settings_pure_black_desc),
            checked = appearance.pureBlack,
            onCheckedChange = { on -> update { it.copy(pureBlack = on) } }
          )
        }
        SwitchRow(
          title = stringResource(R.string.settings_dynamic_color),
          description = stringResource(R.string.settings_dynamic_color_desc),
          checked = appearance.dynamicColor,
          onCheckedChange = { on -> update { it.copy(dynamicColor = on) } },
          leading = { DynamicPaletteDots(dark = appearance.themeMode.isDark()) }
        )
      }
    }

    SettingsSection(
      icon = Icons.Default.Dock,
      title = stringResource(R.string.settings_nav_bar),
      subtitle = stringResource(R.string.settings_nav_bar_desc)
    ) {
      GlassSettings(glass = appearance.glass, onChange = { glass -> update { it.copy(glass = glass) } })
    }

    SettingsSection(
      icon = Icons.Default.Key,
      title = stringResource(R.string.settings_api_key),
      subtitle = null,
      trailing = if (apiKey.isNotBlank()) {
        {
          Surface(shape = AppShapes.pill, color = AppColors.successContainer) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                Icons.Default.CheckCircle,
                contentDescription = null,
                tint = AppColors.onSuccessContainer,
                modifier = Modifier.size(14.dp)
              )
              Spacer(Modifier.width(4.dp))
              Text(
                stringResource(R.string.settings_api_key_saved),
                style = MaterialTheme.typography.labelMedium,
                color = AppColors.onSuccessContainer
              )
            }
          }
        }
      } else {
        null
      }
    ) {
      ApiKeyEditor(apiKey = apiKey, onSave = viewModel::setGeminiApiKey)
    }

    OutlinedButton(
      onClick = { update { Appearance() } },
      modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
    ) {
      Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(8.dp))
      Text(stringResource(R.string.settings_reset_appearance))
    }
  }
}

private fun Appearance.choice(): ThemeChoice = when {
  themeMode == ThemeMode.SYSTEM -> ThemeChoice.SYSTEM
  themeMode == ThemeMode.LIGHT -> ThemeChoice.LIGHT
  pureBlack -> ThemeChoice.OLED
  else -> ThemeChoice.DARK
}

private fun Appearance.withChoice(choice: ThemeChoice): Appearance = when (choice) {
  ThemeChoice.SYSTEM -> copy(themeMode = ThemeMode.SYSTEM)
  ThemeChoice.LIGHT -> copy(themeMode = ThemeMode.LIGHT)
  ThemeChoice.DARK -> copy(themeMode = ThemeMode.DARK, pureBlack = false)
  ThemeChoice.OLED -> copy(themeMode = ThemeMode.DARK, pureBlack = true)
}

/** A card with an icon disc, a serif title and an optional hint, like the sections of Comprendre. */
@Composable
private fun SettingsSection(
  icon: ImageVector,
  title: String,
  subtitle: String?,
  modifier: Modifier = Modifier,
  trailing: (@Composable () -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = AppShapes.card,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
  ) {
    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(44.dp)
            .background(MaterialTheme.colorScheme.secondaryContainer, AppShapes.pill),
          contentAlignment = Alignment.Center
        ) {
          Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(title, style = MaterialTheme.typography.titleLarge)
          if (subtitle != null) {
            Text(
              subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
        trailing?.invoke()
      }
      content()
    }
  }
}

/** Rows of one section on a tonal plate, so they read as a group inside the white card. */
@Composable
private fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
  Surface(shape = AppShapes.callout, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), content = content)
  }
}

@Composable
private fun SwitchRow(
  title: String,
  description: String?,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  enabled: Boolean = true,
  leading: (@Composable () -> Unit)? = null
) {
  ListItem(
    headlineContent = { Text(title) },
    supportingContent = description?.let { { Text(it) } },
    leadingContent = leading,
    trailingContent = { Switch(checked = checked, onCheckedChange = null, enabled = enabled) },
    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    modifier = Modifier.toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
  )
}

/**
 * Glass bar options with a live preview. Sliders preview while dragging and are saved when
 * released, so preferences are not rewritten on every frame.
 */
@Composable
private fun GlassSettings(glass: GlassStyle, onChange: (GlassStyle) -> Unit) {
  var blur by remember(glass.blurRadius) { mutableFloatStateOf(glass.blurRadius) }
  var tint by remember(glass.tintAlpha) { mutableFloatStateOf(glass.tintAlpha) }
  val preview = glass.copy(blurRadius = blur, tintAlpha = tint)

  GlassPreview(preview)
  SettingsGroup {
    SwitchRow(
      title = stringResource(R.string.settings_glass),
      description = stringResource(R.string.settings_glass_desc),
      checked = glass.enabled,
      onCheckedChange = { onChange(glass.copy(enabled = it)) }
    )
    SliderRow(
      label = stringResource(R.string.settings_glass_blur),
      valueText = "${blur.roundToInt()} dp",
      value = blur,
      range = GlassStyle.MIN_BLUR..GlassStyle.MAX_BLUR,
      enabled = glass.enabled,
      onValueChange = { blur = it },
      onValueChangeFinished = { onChange(preview) }
    )
    SliderRow(
      label = stringResource(R.string.settings_glass_tint),
      valueText = "${(tint * 100).roundToInt()} %",
      value = tint,
      range = GlassStyle.MIN_TINT..GlassStyle.MAX_TINT,
      enabled = glass.enabled,
      onValueChange = { tint = it },
      onValueChangeFinished = { onChange(preview) }
    )
    SwitchRow(
      title = stringResource(R.string.settings_nav_labels),
      description = null,
      checked = glass.showLabels,
      onCheckedChange = { onChange(glass.copy(showLabels = it)) }
    )
  }
}

@Composable
private fun SliderRow(
  label: String,
  valueText: String,
  value: Float,
  range: ClosedFloatingPointRange<Float>,
  enabled: Boolean,
  onValueChange: (Float) -> Unit,
  onValueChangeFinished: () -> Unit
) {
  Column(modifier = Modifier.padding(horizontal = 16.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
      Text(valueText, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Slider(
      value = value,
      onValueChange = onValueChange,
      onValueChangeFinished = onValueChangeFinished,
      valueRange = range,
      enabled = enabled,
      colors = SliderDefaults.colors(inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant)
    )
  }
}

/** A strip of Seyès-ruled notebook paper with the bar floating over it, drawn with [style]. */
@Composable
private fun GlassPreview(style: GlassStyle, modifier: Modifier = Modifier) {
  val hazeState = rememberHazeState()
  val colors = MaterialTheme.colorScheme
  val items = listOf(
    NavBarItem("explore", stringResource(UiR.string.nav_explore), Icons.Filled.Lightbulb, Icons.Outlined.Lightbulb),
    NavBarItem("create", stringResource(UiR.string.nav_create), Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    NavBarItem("map", stringResource(UiR.string.nav_map), Icons.Filled.Hub, Icons.Outlined.Hub)
  )
  var selected by rememberSaveable { mutableStateOf("explore") }

  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(148.dp)
      .clip(AppShapes.callout)
  ) {
    Canvas(
      modifier = Modifier
        .fillMaxSize()
        .hazeSource(hazeState)
    ) {
      drawRect(colors.surface)
      val step = 8.dp.toPx()
      var y = step
      var i = 1
      while (y < size.height) {
        val major = i % 4 == 0
        drawLine(
          color = if (major) colors.primary.copy(alpha = 0.45f) else colors.outlineVariant,
          start = Offset(0f, y),
          end = Offset(size.width, y),
          strokeWidth = if (major) 1.5.dp.toPx() else 1.dp.toPx()
        )
        y += step
        i++
      }
      val margin = 36.dp.toPx()
      drawLine(colors.error, Offset(margin, 0f), Offset(margin, size.height), 2.dp.toPx())
      // A few bold "ink strokes" so the blur has something to chew on.
      val inks = listOf(colors.primary, colors.tertiary, colors.secondary)
      inks.forEachIndexed { index, ink ->
        drawRoundRect(
          color = ink,
          topLeft = Offset(margin + 16.dp.toPx() + index * 72.dp.toPx(), size.height - 54.dp.toPx()),
          size = androidx.compose.ui.geometry.Size(56.dp.toPx(), 22.dp.toPx()),
          cornerRadius = androidx.compose.ui.geometry.CornerRadius(11.dp.toPx())
        )
      }
    }
    FloatingNavBar(
      items = items,
      selectedKey = selected,
      onSelect = { selected = it.key },
      hazeState = hazeState,
      style = style,
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(10.dp)
    )
  }
}

@Composable
private fun ApiKeyEditor(apiKey: String, onSave: (String) -> Unit) {
  var draft by rememberSaveable(apiKey) { mutableStateOf(apiKey) }
  var visible by rememberSaveable { mutableStateOf(false) }
  val uriHandler = LocalUriHandler.current

  Text(
    stringResource(R.string.settings_api_key_desc),
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant
  )
  TextButton(onClick = { uriHandler.openUri("https://aistudio.google.com/apikey") }) {
    Text(stringResource(R.string.settings_api_key_get))
  }
  OutlinedTextField(
    value = draft,
    onValueChange = { draft = it },
    label = { Text(stringResource(R.string.settings_api_key)) },
    placeholder = { Text("AIza…") },
    singleLine = true,
    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
    trailingIcon = {
      IconButton(onClick = { visible = !visible }) {
        Icon(
          if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
          contentDescription = stringResource(if (visible) R.string.api_key_hide else R.string.api_key_show)
        )
      }
    },
    modifier = Modifier.fillMaxWidth(),
    shape = AppShapes.callout
  )
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    Button(onClick = { onSave(draft) }, enabled = draft.trim() != apiKey) {
      Text(stringResource(UiR.string.action_save))
    }
    if (apiKey.isNotBlank()) {
      TextButton(onClick = { draft = ""; onSave("") }) {
        Text(stringResource(R.string.action_remove), color = MaterialTheme.colorScheme.error)
      }
    }
  }
}
