package com.example.feature.explore

import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.ui.text.style.TextOverflow
import com.example.core.ui.LevelBadge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.feature.explore.R
import com.example.core.ui.R as UiR
import com.example.core.model.DecisionStep
import com.example.core.model.FormulaToken
import com.example.core.model.GrammarPillar
import com.example.core.model.RegisterExample
import com.example.core.model.RegisterType
import com.example.core.model.StructuredRule
import com.example.core.model.TokenCategory
import com.example.core.model.VisualStructure
import com.example.core.model.WorkedExample
import com.example.core.model.CommonMistake
import com.example.core.designsystem.component.Callout
import com.example.core.designsystem.theme.AppShapes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ReportGmailerrorred
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.ui.highlightSpoken
import com.example.core.data.audio.SpokenRange
import com.example.core.ui.CollapsibleSection
import com.example.core.ui.EnglishHelpText
import com.example.core.ui.RulePickerSheet
import com.example.core.ui.RuleSelectorField
import com.example.core.ui.filterRules
import com.example.core.ui.ruleTitle
import com.example.core.ui.isEnglish
import com.example.core.ui.localized
import com.example.core.designsystem.theme.AppColors

/**
 * "Comprendre": one rule at a time. The rule is picked from a compact field (or stepped through
 * with the arrows), its content is split into collapsible sections, and the next step — practising
 * the rule — stays visible at the bottom instead of at the end of a long scroll.
 */
@Composable
fun ExploreScreen(
  onNavigateToCreate: () -> Unit,
  onNavigateToMap: () -> Unit,
  modifier: Modifier = Modifier,
  contentPadding: PaddingValues = PaddingValues()
) {
  val viewModel: ExploreViewModel = viewModel(factory = ExploreViewModel.Factory)
  val ruleId by viewModel.exploreRuleId.collectAsStateWithLifecycle()
  val levelFilter by viewModel.levelFilter.collectAsStateWithLifecycle()
  val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
  val spokenRange by viewModel.spokenRange.collectAsStateWithLifecycle()
  val rule = viewModel.ruleById(ruleId)
  val lesson = viewModel.lessonOf(rule.id)
  val authored = viewModel.isAuthored(rule.id)
  val hasStructure = rule.visualStructure.formulaTokens.isNotEmpty() ||
    rule.visualStructure.decisionSteps.isNotEmpty() || rule.visualStructure.comparisonTableTitle != null

  val sequence = remember(levelFilter) { filterRules(viewModel.rules, levelFilter) }
  val position = sequence.indexOfFirst { it.id == rule.id }
  val previousRule = if (position > 0) sequence[position - 1] else null
  val nextRule = when {
    position < 0 -> sequence.firstOrNull()
    else -> sequence.getOrNull(position + 1)
  }

  val contrastPartner = remember(rule) {
    rule.contrastGroupId?.let { groupId ->
      viewModel.rules.firstOrNull { it.id != rule.id && it.contrastGroupId == groupId }
    }
  }

  val mapExploredIds by viewModel.mapExploredIds.collectAsStateWithLifecycle()
  val relatedRules = remember(rule) {
    (viewModel.crossRefs(rule.id) + listOfNotNull(contrastPartner?.id))
      .distinct()
      .map(viewModel::ruleById)
  }

  // Every rule shown here joins the grammar map.
  LaunchedEffect(rule.id) { viewModel.markVisited(rule.id) }

  var showPicker by rememberSaveable { mutableStateOf(false) }
  var relatedExpanded by rememberSaveable { mutableStateOf(true) }
  var structureExpanded by rememberSaveable { mutableStateOf(true) }
  var examplesExpanded by rememberSaveable { mutableStateOf(false) }
  var passageExpanded by rememberSaveable { mutableStateOf(false) }
  var workedExpanded by rememberSaveable { mutableStateOf(true) }
  var mistakesExpanded by rememberSaveable { mutableStateOf(false) }
  // A rule that only has its lesson opens on it; a fully guided one keeps the lesson folded at the end.
  var courseExpanded by rememberSaveable(rule.id) { mutableStateOf(!authored) }
  val courseSection: @Composable () -> Unit = {
    if (lesson != null) {
      CollapsibleSection(
        title = stringResource(R.string.section_course),
        subtitle = stringResource(R.string.section_course_subtitle),
        icon = Icons.AutoMirrored.Filled.MenuBook,
        expanded = courseExpanded,
        onToggle = { courseExpanded = !courseExpanded }
      ) {
        LessonBody(lesson = lesson, canOpen = viewModel::canOpenLesson, onOpenLesson = viewModel::openLesson)
      }
    }
  }

  // Back to the top when the rule changes, but not when the user merely comes back to this tab.
  val scrollState = rememberScrollState()
  var lastShownRuleId by rememberSaveable { mutableStateOf(rule.id) }
  LaunchedEffect(rule.id) {
    if (lastShownRuleId != rule.id) {
      scrollState.scrollTo(0)
      lastShownRuleId = rule.id
    }
  }

  Column(modifier = modifier.fillMaxSize().testTag("exploratory_screen")) {
    Column(
      modifier = Modifier
        .weight(1f)
        .verticalScroll(scrollState)
        .padding(contentPadding)
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      RuleMasthead(
        rule = rule,
        pillar = pillarLabel(rule.pillar),
        supportingText = positionText(position, sequence.size, levelFilter),
        onPrevious = previousRule?.let { { viewModel.selectExploreRule(it.id) } },
        onNext = nextRule?.let { { viewModel.selectExploreRule(it.id) } },
        onOpenPicker = { showPicker = true }
      )

      RuleOverviewCard(
        rule = rule,
        contrastPartner = contrastPartner,
        onJumpToContrastPartner = viewModel::selectExploreRule,
        onCreate = {
          viewModel.prepareCreate(rule.id)
          onNavigateToCreate()
        }
      )

      if (!authored) courseSection()

      CollapsibleSection(
        title = stringResource(R.string.explore_related),
        subtitle = stringResource(R.string.explore_related_subtitle),
        icon = Icons.Default.Hub,
        expanded = relatedExpanded,
        onToggle = { relatedExpanded = !relatedExpanded }
      ) {
        RelatedRulesContent(
          related = relatedRules,
          exploredIds = mapExploredIds,
          onOpenRule = viewModel::selectExploreRule,
          onShowOnMap = {
            viewModel.focusOnMap(rule.id)
            onNavigateToMap()
          }
        )
      }

      if (hasStructure) {
        CollapsibleSection(
          title = stringResource(R.string.section_structure),
        subtitle = rule.visualStructure.diagramTitle,
        icon = Icons.Default.AccountTree,
        expanded = structureExpanded,
        onToggle = { structureExpanded = !structureExpanded }
      ) {
          VisualStructureContent(structure = rule.visualStructure)
        }
      }

      if (rule.workedExamples.isNotEmpty()) {
        CollapsibleSection(
          title = stringResource(R.string.section_worked),
          subtitle = stringResource(R.string.section_worked_subtitle),
          icon = Icons.Default.EditNote,
          expanded = workedExpanded,
          onToggle = { workedExpanded = !workedExpanded }
        ) {
          WorkedExamplesContent(rule.workedExamples)
        }
      }

      if (rule.commonMistakes.isNotEmpty()) {
        CollapsibleSection(
          title = stringResource(R.string.section_mistakes),
          subtitle = stringResource(R.string.section_mistakes_subtitle),
          icon = Icons.Default.ReportGmailerrorred,
          expanded = mistakesExpanded,
          onToggle = { mistakesExpanded = !mistakesExpanded }
        ) {
          CommonMistakesContent(rule.commonMistakes)
        }
      }

      if (rule.registerExamples.isNotEmpty()) {
        CollapsibleSection(
          title = stringResource(R.string.section_examples),
          subtitle = stringResource(R.string.section_examples_subtitle),
          icon = Icons.Default.ChatBubbleOutline,
          expanded = examplesExpanded,
          onToggle = { examplesExpanded = !examplesExpanded }
        ) {
          RegisterExamplesContent(examples = rule.registerExamples, ruleId = rule.id)
        }
      }

      if (rule.contextualPassage.fullTextFr.isNotBlank()) {
        CollapsibleSection(
          title = stringResource(R.string.section_passage),
        subtitle = rule.contextualPassage.title,
        icon = Icons.AutoMirrored.Filled.MenuBook,
        expanded = passageExpanded,
        onToggle = { passageExpanded = !passageExpanded }
      ) {
        ContextualPassageContent(
          rule = rule,
          isSpeaking = isSpeaking,
          spokenRange = spokenRange,
          onSpeakFrench = viewModel::speakFrench,
            onStopAudio = viewModel::stopAudio
          )
        }
      }

      if (authored) courseSection()
    }
  }

  if (showPicker) {
    RulePickerSheet(
      rules = viewModel.rules,
      selectedRuleId = rule.id,
      levelFilter = levelFilter,
      onLevelFilterChange = viewModel::setLevelFilter,
      onSelectRule = viewModel::selectExploreRule,
      onDismiss = { showPicker = false }
    )
  }
}

@Composable
private fun positionText(position: Int, total: Int, levelFilter: String?): String? {
  if (position < 0 || total == 0) return levelFilter?.let { stringResource(R.string.rule_outside_filter, it) }
  val base = stringResource(R.string.rule_position, position + 1, total)
  return if (levelFilter != null) "$base · $levelFilter" else base
}

/** Linked rules as chips (explored ones filled), plus the way to the grammar map. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RelatedRulesContent(
  related: List<StructuredRule>,
  exploredIds: Set<String>,
  onOpenRule: (String) -> Unit,
  onShowOnMap: () -> Unit
) {
  if (related.isEmpty()) {
    Text(
      text = stringResource(R.string.explore_no_related),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
  } else {
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      related.forEach { other ->
        val explored = other.id in exploredIds
        FilterChip(
          selected = explored,
          onClick = { onOpenRule(other.id) },
          label = { Text("${other.level} · ${ruleTitle(other)}") },
          leadingIcon = if (explored) {
            { Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
          } else {
            null
          }
        )
      }
    }
  }
  Spacer(Modifier.height(8.dp))
  TextButton(onClick = onShowOnMap) {
    Icon(Icons.Default.Hub, contentDescription = null, modifier = Modifier.size(18.dp))
    Spacer(Modifier.width(6.dp))
    Text(stringResource(R.string.explore_show_on_map))
  }
}

@Composable
private fun pillarLabel(pillar: GrammarPillar): String? = when (pillar) {
  GrammarPillar.AGREEMENT_ENGINE -> stringResource(R.string.pillar_agreement)
  GrammarPillar.VERB_SYSTEM -> stringResource(R.string.pillar_verb)
  GrammarPillar.PRONOUN_HIERARCHY -> stringResource(R.string.pillar_pronoun)
  GrammarPillar.PREPOSITIONAL_REGIME -> stringResource(R.string.pillar_preposition)
  GrammarPillar.REGISTER_NEGATION -> stringResource(R.string.pillar_register)
  GrammarPillar.OTHER -> null
}

@Composable
private fun RuleOverviewCard(
  rule: StructuredRule,
  contrastPartner: StructuredRule?,
  onJumpToContrastPartner: (String) -> Unit,
  onCreate: () -> Unit
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = AppShapes.card,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
  ) {
    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Callout(
        icon = Icons.AutoMirrored.Filled.MenuBook,
        container = MaterialTheme.colorScheme.surfaceContainerHigh,
        content = MaterialTheme.colorScheme.onSurface,
        body = localized(rule.summaryFr, rule.ruleExplanationEn.ifBlank { rule.summaryEn })
      )

      // Trigger-Action Pairing: surface the concrete trigger token instead of an abstract rule.
      rule.triggerToken?.let { trigger ->
        Callout(
          icon = Icons.Default.Bolt,
          container = AppColors.flameContainer,
          content = AppColors.onFlameContainer,
          title = "« $trigger » → ${localized(rule.triggerActionFr.orEmpty(), rule.triggerActionEn)}",
          body = stringResource(R.string.trigger_hint)
        )
      }

      // Mental Model Triads: point at the contrasting rule to learn as an opposing pair.
      contrastPartner?.let { partner ->
        val roleLabel = localized(rule.contrastRoleLabelFr.orEmpty(), rule.contrastRoleLabelEn)
        Callout(
          icon = Icons.AutoMirrored.Filled.CompareArrows,
          container = AppColors.ochreContainer,
          content = AppColors.onOchreContainer,
          title = roleLabel.takeIf { it.isNotBlank() }?.let { "$it : " }.orEmpty() +
            stringResource(R.string.contrast_with, ruleTitle(partner)),
          body = stringResource(R.string.contrast_hint),
          onClick = { onJumpToContrastPartner(partner.id) },
          trailing = { Icon(Icons.Default.ChevronRight, contentDescription = null, tint = AppColors.onOchreContainer) }
        )
      }

      Button(
        onClick = onCreate,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("explore_create_btn")
      ) {
        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.explore_create_text))
      }
    }
  }
}

/** Gap sentences shown solved: the form that fills the gap is highlighted, the why sits beneath. */
@Composable
private fun WorkedExamplesContent(examples: List<WorkedExample>) {
  val highlight = SpanStyle(
    color = MaterialTheme.colorScheme.primary,
    fontWeight = FontWeight.Bold,
    background = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
  )
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    examples.forEach { example ->
      val (sentence, answerRanges) = remember(example) { example.completed() }
      Surface(
        shape = AppShapes.callout,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = buildAnnotatedString {
              append(sentence)
              answerRanges.forEach { addStyle(highlight, it.first, it.last + 1) }
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
          )
          Text(
            text = example.explanation,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          if (example.hint.isNotBlank()) {
            Row(verticalAlignment = Alignment.Top) {
              Icon(
                Icons.Default.Lightbulb,
                contentDescription = null,
                tint = AppColors.ochre,
                modifier = Modifier.padding(top = 1.dp).size(14.dp)
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = example.hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }
    }
  }
}

/** The wrong sentence with the faulty word struck through in margin red, then the fix and the reason. */
@Composable
private fun CommonMistakesContent(mistakes: List<CommonMistake>) {
  val wrong = SpanStyle(
    color = MaterialTheme.colorScheme.error,
    textDecoration = TextDecoration.LineThrough,
    fontWeight = FontWeight.Bold
  )
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    mistakes.forEach { mistake ->
      Surface(
        shape = AppShapes.callout,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = buildAnnotatedString {
              append(mistake.passage)
              val start = mistake.passage.indexOf(mistake.errorWord)
              if (start >= 0) addStyle(wrong, start, start + mistake.errorWord.length)
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              Icons.Default.CheckCircle,
              contentDescription = null,
              tint = AppColors.success,
              modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = mistake.correction,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = AppColors.success
            )
          }
          Text(
            text = mistake.ruleExplanation,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VisualStructureContent(structure: VisualStructure) {
  var selectedTokenIndex by rememberSaveable(structure) { mutableStateOf<Int?>(null) }
  val selectedToken: FormulaToken? = selectedTokenIndex?.let { structure.formulaTokens.getOrNull(it) }

  Text(
    text = stringResource(R.string.structure_formula_hint),
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant
  )

  Spacer(modifier = Modifier.height(12.dp))

  FlowRow(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    structure.formulaTokens.forEachIndexed { index, token ->
      val isSelected = selectedTokenIndex == index
      val (badgeBg, badgeFg) = when (token.category) {
        TokenCategory.SUBJECT -> Pair(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
        TokenCategory.TRIGGER -> Pair(AppColors.flameContainer, AppColors.onFlameContainer)
        TokenCategory.CONNECTOR -> Pair(AppColors.ochreContainer, AppColors.onOchreContainer)
        TokenCategory.TARGET_VERB -> Pair(AppColors.successContainer, AppColors.onSuccessContainer)
        TokenCategory.OBJECT -> Pair(AppColors.tealContainer, AppColors.onTealContainer)
        TokenCategory.MODIFIER -> Pair(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
      }

      Surface(
        onClick = { selectedTokenIndex = if (isSelected) null else index },
        shape = AppShapes.chip,
        color = badgeBg,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) badgeFg else Color.Transparent),
        modifier = Modifier
          .heightIn(min = 48.dp)
          .animateContentSize()
          .semantics { contentDescription = "${token.text}, ${token.label}" }
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Text(text = token.text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = badgeFg)
          Text(text = token.label, style = MaterialTheme.typography.labelSmall, color = badgeFg.copy(alpha = 0.85f))
        }
      }
    }
  }

  AnimatedVisibility(visible = selectedToken != null) {
    selectedToken?.let { token ->
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 12.dp),
        shape = AppShapes.chip,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
      ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Column {
            Text(
              text = "${token.text} (${token.label})",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
            )
            Text(
              text = localized(token.explanation, token.explanationEn),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }
    }
  }

  Spacer(modifier = Modifier.height(16.dp))
  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
  Spacer(modifier = Modifier.height(12.dp))

  Text(
    text = structure.diagramTitle,
    style = MaterialTheme.typography.titleSmall,
    fontWeight = FontWeight.Bold,
    color = MaterialTheme.colorScheme.onSurface
  )
  Text(
    text = localized(structure.diagramDescription, structure.diagramDescriptionEn),
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant
  )

  Spacer(modifier = Modifier.height(10.dp))

  structure.decisionSteps.forEach { step ->
    DecisionStepItem(step = step)
    Spacer(modifier = Modifier.height(8.dp))
  }

  structure.comparisonTableTitle?.let { tableTitle ->
    Spacer(modifier = Modifier.height(8.dp))
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Spacer(modifier = Modifier.height(12.dp))

    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(
        imageVector = Icons.Default.TableChart,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(18.dp)
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(text = tableTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }

    Spacer(modifier = Modifier.height(10.dp))
    ComparisonTable(headers = structure.comparisonHeaders, rows = structure.comparisonRows)
  }
}

@Composable
private fun DecisionStepItem(step: DecisionStep) {
  Surface(
    shape = AppShapes.chip,
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(24.dp)
            .background(MaterialTheme.colorScheme.primary, CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = "${step.stepNumber}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimary
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = step.question,
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface
        )
      }

      Spacer(modifier = Modifier.height(8.dp))

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 32.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Surface(shape = AppShapes.chip, color = AppColors.successContainer, modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.decision_yes, step.ifYes),
            style = MaterialTheme.typography.bodySmall,
            color = AppColors.onSuccessContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
          )
        }
        Surface(shape = AppShapes.chip, color = AppColors.flameContainer, modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.decision_no, step.ifNo),
            style = MaterialTheme.typography.bodySmall,
            color = AppColors.onFlameContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
          )
        }
      }
    }
  }
}

@Composable
private fun ComparisonTable(headers: List<String>, rows: List<List<String>>) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, AppShapes.chip)
      .horizontalScroll(rememberScrollState())
  ) {
    Row(
      modifier = Modifier
        .background(MaterialTheme.colorScheme.primaryContainer)
        .padding(vertical = 8.dp)
    ) {
      headers.forEach { header ->
        Text(
          text = header,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier
            .width(180.dp)
            .padding(horizontal = 8.dp)
        )
      }
    }

    rows.forEachIndexed { index, rowList ->
      Row(
        modifier = Modifier
          .background(
            if (index % 2 == 0) MaterialTheme.colorScheme.surface
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
          )
          .padding(vertical = 8.dp)
      ) {
        rowList.forEach { cell ->
          Text(
            text = cell,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
              .width(180.dp)
              .padding(horizontal = 8.dp)
          )
        }
      }
    }
  }
}

@Composable
private fun registerLabel(register: RegisterType): String = when (register) {
  RegisterType.COURANT -> stringResource(R.string.register_courant)
  RegisterType.SOUTENU -> stringResource(R.string.register_soutenu)
  RegisterType.FAMILIER -> stringResource(R.string.register_familier)
  RegisterType.PROFESSIONNEL -> stringResource(R.string.register_pro)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RegisterExamplesContent(examples: List<RegisterExample>, ruleId: String) {
  var selectedTabIdx by rememberSaveable(ruleId) { mutableStateOf(0) }
  val safeIndex = selectedTabIdx.coerceIn(0, examples.lastIndex)
  val activeExample = examples[safeIndex]

  PrimaryScrollableTabRow(
    selectedTabIndex = safeIndex,
    edgePadding = 0.dp,
    containerColor = Color.Transparent
  ) {
    examples.forEachIndexed { index, ex ->
      Tab(
        selected = safeIndex == index,
        onClick = { selectedTabIdx = index },
        text = { Text(registerLabel(ex.register)) }
      )
    }
  }

  Spacer(modifier = Modifier.height(14.dp))

  Surface(
    shape = AppShapes.callout,
    color = MaterialTheme.colorScheme.surfaceContainerHigh
  ) {
    Column(modifier = Modifier.padding(14.dp).fillMaxWidth()) {
      Text(
        text = "« ${activeExample.frenchSentence} »",
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
      )
      EnglishHelpText(activeExample.englishSentence, Modifier.padding(top = 4.dp))

      Spacer(modifier = Modifier.height(10.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
      Spacer(modifier = Modifier.height(10.dp))

      Row(verticalAlignment = Alignment.Top) {
        Icon(
          imageVector = Icons.Default.CheckCircle,
          contentDescription = null,
          tint = AppColors.success,
          modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = stringResource(R.string.register_nuance, activeExample.contextNote),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface
        )
      }
    }
  }
}

@Composable
private fun ContextualPassageContent(
  rule: StructuredRule,
  isSpeaking: Boolean,
  spokenRange: SpokenRange?,
  onSpeakFrench: (String) -> Unit,
  onStopAudio: () -> Unit
) {
  val passage = rule.contextualPassage
  var selectedAnnotationId by rememberSaveable(rule.id) { mutableStateOf<String?>(null) }
  val activeAnnotation = passage.annotations.find { it.id == selectedAnnotationId }

  FilledTonalButton(onClick = { if (isSpeaking) onStopAudio() else onSpeakFrench(passage.fullTextFr) }) {
    Icon(
      imageVector = if (isSpeaking) Icons.Default.Pause else Icons.AutoMirrored.Filled.VolumeUp,
      contentDescription = null,
      modifier = Modifier.size(18.dp)
    )
    Spacer(modifier = Modifier.width(6.dp))
    Text(stringResource(if (isSpeaking) UiR.string.action_stop else UiR.string.action_listen))
  }

  Spacer(modifier = Modifier.height(12.dp))

  Surface(
    shape = AppShapes.callout,
    color = MaterialTheme.colorScheme.surfaceContainerHigh
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Text(
        text = highlightSpoken(passage.fullTextFr, spokenRange),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface
      )
      EnglishHelpText(passage.fullTextEn, Modifier.padding(top = 10.dp))
    }
  }

  if (passage.annotations.isNotEmpty()) {
    Spacer(modifier = Modifier.height(14.dp))
    Text(
      text = stringResource(R.string.passage_annotations_hint),
      style = MaterialTheme.typography.labelLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.height(8.dp))
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      passage.annotations.forEach { ann ->
        val isSelected = selectedAnnotationId == ann.id
        FilterChip(
          selected = isSelected,
          onClick = { selectedAnnotationId = if (isSelected) null else ann.id },
          label = { Text("« ${ann.targetPhrase} »") }
        )
      }
    }
  }

  AnimatedVisibility(visible = activeAnnotation != null) {
    activeAnnotation?.let { ann ->
      Surface(
        shape = AppShapes.callout,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
        modifier = Modifier.padding(top = 12.dp)
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.Lightbulb,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.passage_analysis, ann.targetPhrase),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
            )
          }

          Spacer(modifier = Modifier.height(6.dp))

          Text(
            text = if (isEnglish) ann.explanationEn else ann.explanationFr,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
          )

          ann.commonPitfall?.let { pitfall ->
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Top) {
              Icon(
                imageVector = Icons.Default.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = stringResource(R.string.passage_pitfall, pitfall),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Medium
              )
            }
          }
        }
      }
    }
  }
}

/**
 * The page's masthead: level, family and position on one quiet line with previous/next, then the
 * rule title, set once and large. Tapping the title opens the rule picker.
 */
@Composable
private fun RuleMasthead(
  rule: StructuredRule,
  pillar: String?,
  supportingText: String?,
  onPrevious: (() -> Unit)?,
  onNext: (() -> Unit)?,
  onOpenPicker: () -> Unit
) {
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      LevelBadge(rule.level)
      Spacer(Modifier.width(10.dp))
      Text(
        text = listOfNotNull(rule.categoryName, supportingText).joinToString(" · "),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f)
      )
      FilledTonalIconButton(onClick = { onPrevious?.invoke() }, enabled = onPrevious != null) {
        Icon(Icons.Default.ChevronLeft, contentDescription = stringResource(R.string.rule_previous))
      }
      FilledTonalIconButton(onClick = { onNext?.invoke() }, enabled = onNext != null) {
        Icon(Icons.Default.ChevronRight, contentDescription = stringResource(R.string.rule_next))
      }
    }
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(AppShapes.callout)
        .clickable(role = Role.Button, onClickLabel = stringResource(UiR.string.rule_change), onClick = onOpenPicker)
        .padding(vertical = 4.dp),
      verticalAlignment = Alignment.Top
    ) {
      Text(
        text = rule.titleFr,
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.weight(1f)
      )
      Icon(
        Icons.Default.ExpandMore,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 8.dp, top = 6.dp)
      )
    }
    EnglishHelpText(rule.titleEn)
    pillar?.let {
      Surface(shape = AppShapes.pill, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Text(
          text = it,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
      }
    }
  }
}
