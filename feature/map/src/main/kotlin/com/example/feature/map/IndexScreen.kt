package com.example.feature.map

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.feature.map.R
import com.example.core.ui.R as UiR
import com.example.core.model.StructuredRule
import com.example.core.ui.EnglishHelpText
import com.example.core.ui.LevelBadge
import com.example.core.ui.LevelFilterRow
import com.example.core.ui.RuleSearchField
import com.example.core.ui.filterRules
import com.example.core.designsystem.component.plus
import com.example.core.ui.localized
import com.example.core.designsystem.theme.AppShapes

/** "Index": search every rule, then open its explanation or write a text around it. */
@Composable
internal fun IndexScreen(
  viewModel: MapViewModel,
  onExploreRule: (String) -> Unit,
  onCreateForRule: (String) -> Unit,
  modifier: Modifier = Modifier,
  contentPadding: PaddingValues = PaddingValues()
) {
  val levelFilter by viewModel.levelFilter.collectAsStateWithLifecycle()
  var query by rememberSaveable { mutableStateOf("") }
  val visibleRules = remember(levelFilter, query) { filterRules(viewModel.rules, levelFilter, query) }

  Column(
    modifier = modifier
      .fillMaxSize()
      .imePadding()
      .testTag("codex_screen")
  ) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
      RuleSearchField(query = query, onQueryChange = { query = it })
      Spacer(Modifier.height(8.dp))
      LevelFilterRow(selected = levelFilter, onSelect = viewModel::setLevelFilter)
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp) + contentPadding,
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      item {
        Text(
          text = stringResource(R.string.index_count, visibleRules.size),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      if (visibleRules.isEmpty()) {
        item {
          Text(
            text = stringResource(UiR.string.rule_picker_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 32.dp)
          )
        }
      } else {
        items(visibleRules, key = { it.id }) { rule ->
          RuleCard(
            rule = rule,
            onExplore = { onExploreRule(rule.id) },
            onCreate = { onCreateForRule(rule.id) }
          )
        }
      }
    }
  }
}

@Composable
private fun RuleCard(
  rule: StructuredRule,
  onExplore: () -> Unit,
  onCreate: () -> Unit
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("codex_card_${rule.id}"),
    shape = AppShapes.card,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        LevelBadge(rule.level)
        Spacer(Modifier.width(10.dp))
        Text(
          text = rule.categoryName,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      Spacer(Modifier.height(8.dp))
      Text(rule.titleFr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      EnglishHelpText(rule.titleEn)
      Spacer(Modifier.height(6.dp))
      Text(
        text = localized(rule.summaryFr, rule.summaryEn),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis
      )

      Spacer(Modifier.height(12.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilledTonalButton(onClick = onExplore, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
          Icon(Icons.Default.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(stringResource(UiR.string.nav_explore))
        }
        OutlinedButton(onClick = onCreate, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
          Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(stringResource(UiR.string.nav_create))
        }
      }
    }
  }
}
