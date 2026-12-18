package com.example.feature.create

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.GraphicEq
import com.example.core.data.ondevice.DownloadProgress
import com.example.core.data.ondevice.OnDeviceStatus
import com.example.core.model.NarratorVoice
import com.example.core.model.GenerationEngine
import com.example.core.data.audio.PlaybackState
import com.example.core.ui.highlightSpoken
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.theme.AppShapes
import com.example.feature.create.R
import com.example.core.ui.R as UiR
import com.example.core.model.GenerationFormat
import com.example.core.data.podcast.PodcastTimeline
import com.example.core.model.PodcastVoices
import com.example.core.data.audio.SpokenRange
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.model.SavedGeneration
import com.example.core.ui.CEFR_LEVELS
import com.example.core.ui.RulePickerSheet
import com.example.core.ui.RuleSelectorField
import com.example.core.designsystem.theme.AppColors
import java.text.DateFormat
import java.util.Date

/**
 * "Créer": a short form (rule, level, theme, format), one Generate button, the result right below
 * with its actions (listen, save, copy, share, regenerate), then the learner's library.
 * The Gemini key lives in Settings; this screen only points there when it is missing.
 */
@Composable
fun CreateScreen(
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
  contentPadding: PaddingValues = PaddingValues()
) {
  val viewModel: CreateViewModel = viewModel(factory = CreateViewModel.Factory)
  val form by viewModel.generationForm.collectAsStateWithLifecycle()
  val state by viewModel.generationState.collectAsStateWithLifecycle()
  val apiKey by viewModel.geminiApiKey.collectAsStateWithLifecycle()
  val nanoStatus by viewModel.nanoStatus.collectAsStateWithLifecycle()
  val nanoDownload by viewModel.nanoDownload.collectAsStateWithLifecycle()
  // The device model may have finished downloading, or updated, since the last visit.
  LaunchedEffect(Unit) { viewModel.refreshOnDevice() }
  val usesDevice = form.format == GenerationFormat.TEXT && form.engine == GenerationEngine.ON_DEVICE
  val needsKey = !usesDevice
  val saved by viewModel.savedGenerations.collectAsStateWithLifecycle()
  val levelFilter by viewModel.levelFilter.collectAsStateWithLifecycle()
  val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
  val playback by viewModel.playback.collectAsStateWithLifecycle()
  val spokenRange by viewModel.spokenRange.collectAsStateWithLifecycle()
  val rule = viewModel.ruleById(form.ruleId)
  var showPicker by rememberSaveable { mutableStateOf(false) }
  // The text field owns its text (synchronous updates keep the cursor stable); the ViewModel gets a copy.
  var theme by rememberSaveable { mutableStateOf(form.theme) }
  val setTheme: (String) -> Unit = { value ->
    theme = value
    viewModel.updateGenerationForm { it.copy(theme = value) }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .imePadding()
      .verticalScroll(rememberScrollState())
      .padding(contentPadding)
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    HeroHeader()

    if (needsKey && apiKey.isBlank()) {
      MissingKeyCard(onOpenSettings = onOpenSettings)
    }

    // --- Form ---
    FormCard {
      FieldLabel(stringResource(R.string.gen_rule))
      RuleSelectorField(
        rule = rule,
        supportingText = if (form.ruleIds.size > 1) {
          stringResource(R.string.gen_rules_more, form.ruleIds.size - 1, rule.categoryName)
        } else {
          rule.categoryName
        },
        onClick = { showPicker = true },
        modifier = Modifier.fillMaxWidth()
      )

      FieldLabel(stringResource(R.string.gen_level))
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        CEFR_LEVELS.forEach { level ->
          FilterChip(
            selected = form.level == level,
            onClick = { viewModel.updateGenerationForm { it.copy(level = level) } },
            label = { Text(level) }
          )
        }
      }

      FieldLabel(stringResource(R.string.gen_theme))
      OutlinedTextField(
        value = theme,
        onValueChange = setTheme,
        placeholder = { Text(stringResource(R.string.gen_theme_hint)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        modifier = Modifier.fillMaxWidth(),
        shape = AppShapes.callout
      )
      ThemeSuggestions(onPick = setTheme)

      FieldLabel(stringResource(R.string.gen_format))
      FormatPicker(
        format = form.format,
        engine = form.engine,
        onSelect = { f -> viewModel.updateGenerationForm { it.copy(format = f) } }
      )
      when (form.format) {
        GenerationFormat.TEXT -> {
          FieldLabel(stringResource(R.string.gen_where))
          EnginePanel(
            engine = form.engine,
            status = nanoStatus,
            download = nanoDownload,
            onEngine = viewModel::setEngine,
            onDownload = viewModel::downloadOnDevice
          )
        }
        GenerationFormat.PODCAST_SCRIPT -> {
          FieldLabel(stringResource(R.string.gen_voices))
          VoicesSelector(voices = form.voices, onSelect = viewModel::setPodcastVoices)
        }
        GenerationFormat.OVERVIEW -> {
          FieldLabel(stringResource(R.string.gen_narrator))
          NarratorSelector(narrator = form.narrator, onSelect = viewModel::setNarrator)
        }
      }

      Spacer(Modifier.height(4.dp))
      if (needsKey && apiKey.isBlank()) {
        OutlinedButton(
          onClick = onOpenSettings,
          modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
          shape = AppShapes.callout
        ) {
          Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(stringResource(R.string.gen_add_key))
        }
      } else {
        Button(
          onClick = viewModel::generateContent,
          enabled = !state.isLoading && (!usesDevice || nanoStatus == OnDeviceStatus.AVAILABLE),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag("generate_btn"),
          shape = AppShapes.callout
        ) {
          if (state.isLoading) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.gen_generating), fontWeight = FontWeight.Bold)
          } else {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.gen_generate), fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    // --- Result ---
    when {
      state.error != null -> ErrorCard(message = state.error.orEmpty(), onRetry = viewModel::generateContent, onDismiss = viewModel::dismissGeneration)
      // While streaming, the text grows inside the result card; actions appear once it's complete.
      state.resultText != null -> ResultCard(
        state = state,
        text = state.resultText.orEmpty(),
        isStreaming = state.isLoading,
        isSpeaking = isSpeaking,
        spokenRange = spokenRange,
        playback = playback,
        onSpeak = viewModel::speakFrench,
        onStopSpeaking = viewModel::stopAudio,
        onSave = viewModel::saveCurrentGeneration,
        onRegenerate = viewModel::generateContent,
        onClose = viewModel::dismissGeneration,
        onSynthesizeAudio = viewModel::synthesizeAudio,
        onTogglePlayback = viewModel::togglePlayback,
        onSeek = viewModel::seekPlayback,
        onExportAudio = viewModel::exportAudioToDevice
      )
      state.isLoading -> LoadingCard(state.format ?: form.format, state.engine, state.statusMessage)
    }

    // --- Library ---
    Library(
      items = saved,
      playback = playback,
      loadTimeline = viewModel::timelineFor,
      onTogglePlayback = viewModel::togglePlayback,
      onSeek = viewModel::seekPlayback,
      onExportAudio = viewModel::exportAudioToDevice,
      onDelete = viewModel::deleteSavedGeneration
    )

    Spacer(Modifier.height(16.dp))
  }

  if (showPicker) {
    RulePickerSheet(
      rules = viewModel.rules,
      selectedRuleId = rule.id,
      selectedRuleIds = form.ruleIds.toSet(),
      title = stringResource(R.string.gen_rules_picker_title, CreateViewModel.MAX_RULES),
      levelFilter = levelFilter,
      onLevelFilterChange = viewModel::setLevelFilter,
      onSelectRule = viewModel::toggleGenerationRule,
      onDismiss = { showPicker = false }
    )
  }
}

@Composable
private fun HeroHeader() {
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(
      stringResource(R.string.gen_hero_title),
      style = MaterialTheme.typography.headlineMedium,
      color = MaterialTheme.colorScheme.onSurface
    )
    Text(
      stringResource(R.string.gen_hero_subtitle),
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
  }
}

@Composable
private fun MissingKeyCard(onOpenSettings: () -> Unit) {
  Surface(
    onClick = onOpenSettings,
    shape = AppShapes.callout,
    color = AppColors.ochreContainer
  ) {
    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
      Icon(Icons.Default.Key, contentDescription = null, tint = AppColors.onOchreContainer)
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          stringResource(R.string.gen_missing_key_title),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = AppColors.onOchreContainer
        )
        Text(
          stringResource(R.string.gen_missing_key_desc),
          style = MaterialTheme.typography.bodySmall,
          color = AppColors.onOchreContainer
        )
      }
    }
  }
}

@Composable
private fun FormCard(content: @Composable () -> Unit) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = AppShapes.card,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
  }
}

@Composable
private fun FieldLabel(text: String) {
  Text(
    text,
    style = MaterialTheme.typography.labelLarge,
    fontWeight = FontWeight.Bold,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier.padding(top = 4.dp)
  )
}

@Composable
private fun ThemeSuggestions(onPick: (String) -> Unit) {
  val suggestions = listOf(
    R.string.gen_theme_travel, R.string.gen_theme_work, R.string.gen_theme_food,
    R.string.gen_theme_city, R.string.gen_theme_nature, R.string.gen_theme_tech, R.string.gen_theme_family
  ).map { stringResource(it) }
  // Themes are sent to Gemini in French, whatever language the interface shows.
  val frenchValues = listOf("un voyage", "le travail", "la cuisine", "la vie en ville", "la nature", "la technologie", "la famille")
  Row(
    modifier = Modifier.horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    suggestions.forEachIndexed { index, label ->
      AssistChip(onClick = { onPick(frenchValues[index]) }, label = { Text(label) })
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
private fun formatIcon(format: GenerationFormat): ImageVector = when (format) {
  GenerationFormat.TEXT -> Icons.AutoMirrored.Filled.Article
  GenerationFormat.PODCAST_SCRIPT -> Icons.Default.Podcasts
  GenerationFormat.OVERVIEW -> Icons.Default.GraphicEq
}

/**
 * The three things Créer can make, as selectable rows: what it is, how long, and where it is made
 * (on the phone or in the cloud), so the choice explains itself.
 */
@Composable
private fun FormatPicker(format: GenerationFormat, engine: GenerationEngine, onSelect: (GenerationFormat) -> Unit) {
  val options = listOf(
    Triple(GenerationFormat.TEXT, R.string.gen_format_text, R.string.gen_format_text_desc),
    Triple(GenerationFormat.PODCAST_SCRIPT, R.string.gen_format_podcast, R.string.gen_format_podcast_desc),
    Triple(GenerationFormat.OVERVIEW, R.string.gen_format_overview, R.string.gen_format_overview_desc)
  )
  Column(modifier = Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    options.forEach { (option, title, description) ->
      val selected = format == option
      val onDevice = option == GenerationFormat.TEXT && engine == GenerationEngine.ON_DEVICE
      Surface(
        shape = AppShapes.callout,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
          .fillMaxWidth()
          .selectable(selected = selected, onClick = { onSelect(option) }, role = Role.RadioButton)
          .testTag("format_$option")
      ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(40.dp)
              .background(
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                AppShapes.pill
              ),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              formatIcon(option),
              contentDescription = null,
              tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.size(20.dp)
            )
          }
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
              stringResource(description),
              style = MaterialTheme.typography.bodySmall,
              color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          Spacer(Modifier.width(8.dp))
          Surface(shape = AppShapes.pill, color = MaterialTheme.colorScheme.surface.copy(alpha = if (selected) 0.7f else 1f)) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                if (onDevice) Icons.Default.PhoneAndroid else Icons.Default.Cloud,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Spacer(Modifier.width(4.dp))
              Text(
                stringResource(if (onDevice) R.string.gen_engine_device else R.string.gen_engine_cloud),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }
    }
  }
}

/** Device or cloud for a reading text, with the state of Gemini Nano and the download when it is needed. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EnginePanel(
  engine: GenerationEngine,
  status: OnDeviceStatus,
  download: DownloadProgress?,
  onEngine: (GenerationEngine) -> Unit,
  onDownload: () -> Unit
) {
  val deviceUnavailable = status == OnDeviceStatus.UNAVAILABLE
  SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
    SegmentedButton(
      selected = engine == GenerationEngine.ON_DEVICE,
      onClick = { onEngine(GenerationEngine.ON_DEVICE) },
      enabled = !deviceUnavailable,
      shape = SegmentedButtonDefaults.itemShape(0, 2),
      icon = { SegmentedButtonDefaults.Icon(active = engine == GenerationEngine.ON_DEVICE) { Icon(Icons.Default.PhoneAndroid, null, Modifier.size(18.dp)) } }
    ) { Text(stringResource(R.string.gen_engine_device), maxLines = 1) }
    SegmentedButton(
      selected = engine == GenerationEngine.CLOUD,
      onClick = { onEngine(GenerationEngine.CLOUD) },
      shape = SegmentedButtonDefaults.itemShape(1, 2),
      icon = { SegmentedButtonDefaults.Icon(active = engine == GenerationEngine.CLOUD) { Icon(Icons.Default.Cloud, null, Modifier.size(18.dp)) } }
    ) { Text(stringResource(R.string.gen_engine_cloud), maxLines = 1) }
  }
  if (engine == GenerationEngine.CLOUD) {
    Text(
      stringResource(if (deviceUnavailable) R.string.gen_device_unavailable else R.string.gen_cloud_hint),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    return
  }
  when (status) {
    OnDeviceStatus.UNKNOWN -> StatusLine(stringResource(R.string.gen_device_checking), busy = true)
    OnDeviceStatus.AVAILABLE -> StatusLine(stringResource(R.string.gen_device_ready), icon = Icons.Default.CheckCircle)
    OnDeviceStatus.UNAVAILABLE -> StatusLine(stringResource(R.string.gen_device_unavailable), icon = Icons.Default.ErrorOutline)
    OnDeviceStatus.DOWNLOADABLE -> {
      StatusLine(stringResource(R.string.gen_device_downloadable))
      FilledTonalButton(onClick = onDownload, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("nano_download")) {
        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.gen_device_download))
      }
    }
    OnDeviceStatus.DOWNLOADING -> {
      val fraction = download?.fraction
      StatusLine(
        if (fraction != null) stringResource(R.string.gen_device_downloading_pct, (fraction * 100).toInt())
        else stringResource(R.string.gen_device_downloading)
      )
      if (fraction != null) LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
      else LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    }
  }
}

@Composable
private fun StatusLine(text: String, icon: ImageVector? = null, busy: Boolean = false) {
  Row(verticalAlignment = Alignment.Top) {
    when {
      busy -> CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
      icon != null -> Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
    }
    if (busy || icon != null) Spacer(Modifier.width(8.dp))
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}

/** The four narrator voices of an overview, each with a one-word character. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NarratorSelector(narrator: NarratorVoice, onSelect: (NarratorVoice) -> Unit) {
  val labels = mapOf(
    NarratorVoice.KORE to R.string.narrator_kore,
    NarratorVoice.CHARON to R.string.narrator_charon,
    NarratorVoice.SULAFAT to R.string.narrator_sulafat,
    NarratorVoice.ACHIRD to R.string.narrator_achird
  )
  Row(
    modifier = Modifier.horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    NarratorVoice.entries.forEach { option ->
      FilterChip(
        selected = narrator == option,
        onClick = { onSelect(option) },
        label = { Text(stringResource(labels.getValue(option))) },
        leadingIcon = if (narrator == option) {
          { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
        } else null
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VoicesSelector(voices: PodcastVoices, onSelect: (PodcastVoices) -> Unit) {
  val options = listOf(
    PodcastVoices.TWO_WOMEN to R.string.gen_voices_two_women,
    PodcastVoices.TWO_MEN to R.string.gen_voices_two_men,
    PodcastVoices.WOMAN_AND_MAN to R.string.gen_voices_mixed
  )
  SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
    options.forEachIndexed { index, (option, label) ->
      SegmentedButton(
        selected = voices == option,
        onClick = { onSelect(option) },
        shape = SegmentedButtonDefaults.itemShape(index, options.size)
      ) { Text(stringResource(label), maxLines = 1) }
    }
  }
  Text(
    "${voices.first.name} & ${voices.second.name}",
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant
  )
}

@Composable
private fun LoadingCard(format: GenerationFormat, engine: GenerationEngine?, statusMessage: String?) {
  FormCard {
    Row(verticalAlignment = Alignment.CenterVertically) {
      CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
      Spacer(Modifier.width(14.dp))
      Column {
        Text(stringResource(R.string.gen_loading_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(
          statusMessage ?: stringResource(
            when {
              format == GenerationFormat.TEXT && engine == GenerationEngine.ON_DEVICE -> R.string.gen_loading_device
              format == GenerationFormat.TEXT -> R.string.gen_loading_text
              format == GenerationFormat.OVERVIEW -> R.string.gen_loading_overview
              else -> R.string.gen_loading_podcast
            }
          ),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
  }
}

@Composable
private fun ErrorCard(message: String, onRetry: () -> Unit, onDismiss: () -> Unit) {
  Surface(shape = AppShapes.callout, color = MaterialTheme.colorScheme.errorContainer) {
    Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
        Spacer(Modifier.width(10.dp))
        Text(
          stringResource(R.string.gen_error_title),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onErrorContainer,
          modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onDismiss) {
          Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_close), tint = MaterialTheme.colorScheme.onErrorContainer)
        }
      }
      Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
      TextButton(onClick = onRetry) {
        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.action_retry))
      }
    }
  }
}

@Composable
private fun ResultCard(
  state: GenerationUiState,
  text: String,
  isStreaming: Boolean,
  isSpeaking: Boolean,
  spokenRange: SpokenRange?,
  playback: PlaybackState,
  onSpeak: (String) -> Unit,
  onStopSpeaking: () -> Unit,
  onSave: () -> Unit,
  onRegenerate: () -> Unit,
  onClose: () -> Unit,
  onSynthesizeAudio: (String) -> Unit,
  onTogglePlayback: (String) -> Unit,
  onSeek: (String, Long) -> Unit,
  onExportAudio: (String) -> Unit
) {
  val isPodcast = state.format != GenerationFormat.TEXT // podcast and overview both have audio
  val (body, notes) = remember(text) { splitNotes(text) }
  val audioPath = state.podcastAudioPath
  val timeline = state.podcastTimeline

  Card(
    modifier = Modifier.fillMaxWidth().testTag("generation_result"),
    shape = AppShapes.card,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          formatIcon(state.format ?: GenerationFormat.TEXT),
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            stringResource(
              when (state.format) {
                GenerationFormat.PODCAST_SCRIPT -> R.string.gen_result_podcast
                GenerationFormat.OVERVIEW -> R.string.gen_result_overview
                else -> R.string.gen_result_text
              }
            ),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )
          if (state.engine == GenerationEngine.ON_DEVICE) {
            Text(
              stringResource(R.string.gen_written_on_device),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          Text(
            if (isStreaming) stringResource(R.string.gen_loading_title)
            else listOfNotNull(state.level, state.grammarPointTitle, state.theme).joinToString(" · "),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
        }
        if (isStreaming) {
          CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
        }
        IconButton(onClick = onClose) {
          Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_close))
        }
      }

      if (!isStreaming) {
        Spacer(Modifier.height(10.dp))
        ResultActions(
          text = text,
          isSaved = state.isSaved,
          listenButton = {
            if (!isPodcast) {
              FilledTonalButton(onClick = { if (isSpeaking) onStopSpeaking() else onSpeak(body) }) {
                Icon(if (isSpeaking) Icons.Default.Pause else Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(if (isSpeaking) UiR.string.action_stop else UiR.string.action_listen))
              }
            }
          },
          onSave = onSave,
          onRegenerate = onRegenerate
        )

        if (isPodcast) {
          Spacer(Modifier.height(10.dp))
          PodcastAudioRow(
            state = state,
            script = text,
            playback = playback,
            onSynthesize = onSynthesizeAudio,
            onToggle = onTogglePlayback,
            onSeek = onSeek,
            onExport = onExportAudio
          )
        }
      }

      HorizontalDivider(Modifier.padding(vertical = 14.dp))
      when {
        isPodcast && audioPath != null && timeline != null -> PodcastTranscript(
          timeline = timeline,
          positionMs = playback.positionMs.takeIf { playback.path == audioPath },
          isPlaying = playback.isPlaying && playback.path == audioPath,
          onSeek = { ms -> onSeek(audioPath, ms) }
        )
        else -> Text(
          text = if (isPodcast) podcastScript(body) else highlightSpoken(body, spokenRange),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurface
        )
      }

      if (notes.isNotBlank() && !isStreaming) {
        Spacer(Modifier.height(16.dp))
        Surface(shape = AppShapes.callout, color = MaterialTheme.colorScheme.surfaceVariant) {
          Column(modifier = Modifier.padding(14.dp).fillMaxWidth()) {
            Text(stringResource(R.string.gen_rule_in_text), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(notes, style = MaterialTheme.typography.bodyMedium)
          }
        }
      }
    }
  }
}

@Composable
private fun ResultActions(
  text: String,
  isSaved: Boolean,
  listenButton: @Composable () -> Unit,
  onSave: () -> Unit,
  onRegenerate: () -> Unit
) {
  val clipboard = LocalClipboardManager.current
  val context = LocalContext.current
  val shareTitle = stringResource(R.string.action_share)
  Row(
    modifier = Modifier.horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(4.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    listenButton()
    ActionIcon(
      icon = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
      label = stringResource(if (isSaved) R.string.gen_saved else UiR.string.action_save),
      enabled = !isSaved,
      onClick = onSave
    )
    ActionIcon(Icons.Default.ContentCopy, stringResource(R.string.action_copy)) {
      clipboard.setText(AnnotatedString(text))
    }
    ActionIcon(Icons.Default.Share, shareTitle) {
      val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
      }
      context.startActivity(Intent.createChooser(send, shareTitle))
    }
    ActionIcon(Icons.Default.Refresh, stringResource(R.string.gen_regenerate), onClick = onRegenerate)
  }
}

@Composable
private fun ActionIcon(icon: ImageVector, label: String, enabled: Boolean = true, onClick: () -> Unit) {
  IconButton(onClick = onClick, enabled = enabled) {
    Icon(icon, contentDescription = label)
  }
}

@Composable
private fun PodcastAudioRow(
  state: GenerationUiState,
  script: String,
  playback: PlaybackState,
  onSynthesize: (String) -> Unit,
  onToggle: (String) -> Unit,
  onSeek: (String, Long) -> Unit,
  onExport: (String) -> Unit
) {
  val audioPath = state.podcastAudioPath
  when {
    state.isSynthesizingAudio -> Column {
      Row(verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
        Spacer(Modifier.width(10.dp))
        AudioProgressText(state.audioProgress, state.statusMessage)
      }
      state.audioProgress?.let { (done, total) ->
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
          progress = { if (total == 0) 0f else done.toFloat() / total },
          modifier = Modifier.fillMaxWidth()
        )
      }
    }
    audioPath != null -> Row(verticalAlignment = Alignment.CenterVertically) {
      PodcastPlayerControls(
        path = audioPath,
        playback = playback,
        onToggle = onToggle,
        onSeek = onSeek,
        modifier = Modifier.weight(1f)
      )
      ActionIcon(Icons.Default.Download, stringResource(R.string.gen_export_audio)) { onExport(audioPath) }
    }
    else -> FilledTonalButton(onClick = { onSynthesize(script) }) {
      Icon(Icons.Default.Podcasts, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(6.dp))
      Text(stringResource(R.string.gen_audio_generate))
    }
  }
  state.audioError?.let { err ->
    Text(
      stringResource(R.string.gen_audio_error, err),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.error,
      modifier = Modifier.padding(top = 6.dp)
    )
    if (!state.isSynthesizingAudio && audioPath == null) {
      TextButton(onClick = { onSynthesize(script) }) {
        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.action_retry))
      }
    }
  }
}

@Composable
private fun Library(
  items: List<SavedGeneration>,
  playback: PlaybackState,
  loadTimeline: suspend (String) -> PodcastTimeline?,
  onTogglePlayback: (String) -> Unit,
  onSeek: (String, Long) -> Unit,
  onExportAudio: (String) -> Unit,
  onDelete: (Long) -> Unit
) {
  var pendingDelete by rememberSaveable { mutableStateOf<Long?>(null) }

  Text(
    stringResource(R.string.gen_library_title, items.size),
    style = MaterialTheme.typography.titleMedium,
    fontWeight = FontWeight.Bold
  )
  if (items.isEmpty()) {
    Text(
      stringResource(R.string.gen_library_empty),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    return
  }

  val dateFormat = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }
  items.forEach { item ->
    var expanded by rememberSaveable(item.id) { mutableStateOf(false) }
    Card(
      modifier = Modifier.fillMaxWidth().animateContentSize(),
      shape = AppShapes.callout,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
      Column(
        modifier = Modifier
          .clickable { expanded = !expanded }
          .padding(14.dp)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            formatIcon(item.format),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
          )
          Spacer(Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              "${item.level} · ${item.theme}",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              listOfNotNull(
                item.grammarPointTitle,
                item.createdTimestamp.takeIf { it > 0 }?.let { dateFormat.format(Date(it)) }
              ).joinToString(" · "),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
          item.audioPath?.let { audioPath ->
            val playing = playback.path == audioPath && playback.isPlaying
            ActionIcon(
              if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
              stringResource(if (playing) R.string.action_pause else UiR.string.action_listen)
            ) {
              // Opening the card shows the transcript that follows the audio.
              expanded = true
              onTogglePlayback(audioPath)
            }
          }
          ActionIcon(Icons.Default.Delete, stringResource(R.string.action_delete)) { pendingDelete = item.id }
        }
        Spacer(Modifier.height(8.dp))
        val audioPath = item.audioPath
        val timeline by produceState<PodcastTimeline?>(null, audioPath, expanded) {
          value = if (expanded && audioPath != null) loadTimeline(audioPath) else null
        }
        val currentTimeline = timeline
        if (expanded && audioPath != null) {
          PodcastPlayerControls(path = audioPath, playback = playback, onToggle = onTogglePlayback, onSeek = onSeek)
          Spacer(Modifier.height(8.dp))
        }
        if (expanded && audioPath != null && currentTimeline != null) {
          PodcastTranscript(
            timeline = currentTimeline,
            positionMs = playback.positionMs.takeIf { playback.path == audioPath },
            isPlaying = playback.isPlaying && playback.path == audioPath,
            onSeek = { ms -> onSeek(audioPath, ms) }
          )
        } else {
          Text(
            item.text,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = if (expanded) Int.MAX_VALUE else 3,
            overflow = TextOverflow.Ellipsis
          )
        }
        AnimatedVisibility(visible = expanded) {
          Column {
            Spacer(Modifier.height(8.dp))
            ResultActionsForSaved(item = item, onExportAudio = onExportAudio)
          }
        }
        Text(
          stringResource(if (expanded) R.string.action_show_less else R.string.action_show_more),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(top = 6.dp)
        )
      }
    }
  }

  pendingDelete?.let { id ->
    AlertDialog(
      onDismissRequest = { pendingDelete = null },
      title = { Text(stringResource(R.string.gen_delete_title)) },
      text = { Text(stringResource(R.string.gen_delete_message)) },
      confirmButton = {
        TextButton(onClick = { onDelete(id); pendingDelete = null }) {
          Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDelete = null }) { Text(stringResource(UiR.string.action_cancel)) }
      }
    )
  }
}

@Composable
private fun ResultActionsForSaved(item: SavedGeneration, onExportAudio: (String) -> Unit) {
  val clipboard = LocalClipboardManager.current
  val context = LocalContext.current
  val shareTitle = stringResource(R.string.action_share)
  Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
    ActionIcon(Icons.Default.ContentCopy, stringResource(R.string.action_copy)) {
      clipboard.setText(AnnotatedString(item.text))
    }
    ActionIcon(Icons.Default.Share, shareTitle) {
      val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, item.text)
      }
      context.startActivity(Intent.createChooser(send, shareTitle))
    }
    item.audioPath?.let { path ->
      ActionIcon(Icons.Default.Download, stringResource(R.string.gen_export_audio)) { onExportAudio(path) }
    }
  }
}

/** Splits Gemini's answer at its "---" line: the text itself, then the notes on where the rule appears. */
private fun splitNotes(text: String): Pair<String, String> {
  val lines = text.lines()
  val separator = lines.indexOfLast { it.trim() == "---" }
  if (separator < 0) return text.trim() to ""
  return lines.take(separator).joinToString("\n").trim() to lines.drop(separator + 1).joinToString("\n").trim()
}

/** Bolds the speaker names ("Camille :", "Nadia :") at the start of podcast lines. */
@Composable
private fun podcastScript(script: String): AnnotatedString {
  val speakerColor = MaterialTheme.colorScheme.primary
  return remember(script, speakerColor) {
    val speaker = Regex("^\\s*\\**([A-ZÀ-Ý][\\p{L}-]+)\\**\\s*:")
    buildAnnotatedString {
      script.lines().forEachIndexed { index, line ->
        if (index > 0) append("\n")
        val match = speaker.find(line)
        if (match != null) {
          withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = speakerColor)) {
            append("${match.groupValues[1]} :")
          }
          append(line.substring(match.range.last + 1))
        } else {
          append(line)
        }
      }
    }
  }
}
