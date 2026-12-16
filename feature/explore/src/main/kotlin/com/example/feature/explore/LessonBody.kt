package com.example.feature.explore

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.component.Callout
import com.example.core.designsystem.theme.AppColors
import com.example.core.designsystem.theme.AppShapes
import com.example.core.model.Lesson
import com.example.core.model.LessonBlock
import com.example.core.model.RichText
import com.example.core.ui.isEnglish

/**
 * A lesson of the web guide, drawn natively: the rule, tables, notes, collapsible examples and
 * "see also" chips. French is shown first; the English version follows when the EN help is on, and
 * stands alone where the guide has no French for that block.
 */
@Composable
internal fun LessonBody(
  lesson: Lesson,
  canOpen: (lessonId: String) -> Boolean,
  onOpenLesson: (lessonId: String) -> Unit
) {
  var firstExamples = true
  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    lesson.blocks.forEachIndexed { index, block ->
      when (block) {
        is LessonBlock.Rule -> RuleBlock(block)
        is LessonBlock.Note -> Callout(
          icon = Icons.Default.Info,
          container = AppColors.ochreContainer,
          content = AppColors.onOchreContainer,
          body = RichText.strip(pick(block.fr, block.en))
        )
        is LessonBlock.Table -> TableBlock(block)
        is LessonBlock.Examples -> {
          ExamplesBlock(key = "${lesson.id}-$index", block = block, initiallyOpen = firstExamples)
          firstExamples = false
        }
        is LessonBlock.XRef -> XRefBlock(block, canOpen, onOpenLesson)
        is LessonBlock.Heading -> Text(
          text = RichText.strip(block.text),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface
        )
        is LessonBlock.Text -> Text(
          text = rich(block.text),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface
        )
      }
    }
  }
}

/** French when there is some, else English, even with the EN help off: never an empty block. */
private fun pick(fr: String?, en: String?): String = fr ?: en.orEmpty()

@Composable
private fun rich(text: String): AnnotatedString {
  val spans = remember(text) { RichText.spans(text) }
  return buildAnnotatedString {
    spans.forEach { span ->
      withStyle(
        SpanStyle(
          fontWeight = if (span.bold) FontWeight.Bold else null,
          fontStyle = if (span.italic) FontStyle.Italic else null
        )
      ) { append(span.text) }
    }
  }
}

/** A French line with its English version under it when the EN help is on. */
@Composable
private fun Bilingual(
  fr: String?,
  en: String?,
  frStyle: TextStyle = MaterialTheme.typography.bodyLarge,
  frColor: Color = MaterialTheme.colorScheme.onSurface
) {
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    if (fr != null) {
      Text(rich(fr), style = frStyle, color = frColor)
      if (en != null && isEnglish) {
        Text(rich(en), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    } else if (en != null) {
      Text(rich(en), style = frStyle, color = frColor)
    }
  }
}

@Composable
private fun RuleBlock(block: LessonBlock.Rule) {
  Surface(shape = AppShapes.callout, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
    Column(modifier = Modifier.padding(14.dp)) { Bilingual(block.fr, block.en) }
  }
}

@Composable
private fun TableBlock(block: LessonBlock.Table) {
  val colors = MaterialTheme.colorScheme
  val columns = block.rows.maxOfOrNull { row -> row.sumOf { it.span } } ?: return
  BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
    // Tables of up to four short columns fit the screen; wider ones keep a readable width and scroll.
    val fits = maxWidth / columns >= 80.dp
    val columnWidth = if (fits) maxWidth / columns else 140.dp
    Column(
      modifier = Modifier
        .clip(AppShapes.callout)
        .then(if (fits) Modifier.fillMaxWidth() else Modifier.horizontalScroll(rememberScrollState()))
    ) {
      block.rows.forEachIndexed { rowIndex, row ->
        val isHeader = row.all { it.header }
        Row(
          modifier = Modifier.background(
            when {
              isHeader -> colors.secondaryContainer
              rowIndex % 2 == 0 -> colors.surfaceContainerHigh
              else -> Color.Transparent
            }
          )
        ) {
          row.forEach { cell ->
            Text(
              text = rich(cell.text),
              style = if (cell.header) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
              fontWeight = if (cell.header) FontWeight.Bold else null,
              color = if (cell.header) colors.onSecondaryContainer else colors.onSurface,
              modifier = Modifier
                .width(columnWidth * cell.span)
                .padding(horizontal = 10.dp, vertical = 9.dp)
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ExamplesBlock(key: String, block: LessonBlock.Examples, initiallyOpen: Boolean) {
  var open by rememberSaveable(key) { mutableStateOf(initiallyOpen) }
  val colors = MaterialTheme.colorScheme
  Column {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(AppShapes.callout)
        .clickable(role = Role.Button) { open = !open }
        .heightIn(min = 48.dp)
        .padding(horizontal = 4.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = stringResource(R.string.lesson_examples, block.items.size),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.weight(1f)
      )
      Icon(
        Icons.Default.ExpandMore,
        contentDescription = null,
        tint = colors.onSurfaceVariant,
        modifier = Modifier.rotate(if (open) 180f else 0f)
      )
    }
    AnimatedVisibility(visible = open) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
        block.items.forEach { example ->
          Surface(shape = AppShapes.callout, color = colors.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
              Bilingual(example.fr, example.en, frStyle = MaterialTheme.typography.bodyMedium)
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun XRefBlock(block: LessonBlock.XRef, canOpen: (String) -> Boolean, onOpen: (String) -> Unit) {
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(
      text = stringResource(R.string.lesson_see_also),
      style = MaterialTheme.typography.labelLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      block.items.filter { canOpen(it.lessonId) }.forEach { link ->
        AssistChip(
          onClick = { onOpen(link.lessonId) },
          label = { Text(RichText.strip(link.text).removePrefix("→").trim()) },
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        )
      }
    }
  }
}
