package com.example.core.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import com.example.core.data.audio.SpokenRange

/** [text] with the word the device voice is saying highlighted, when [range] belongs to it. */
@Composable
fun highlightSpoken(text: String, range: SpokenRange?): AnnotatedString {
  val highlight = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
  if (range == null || range.text != text || range.end > text.length || range.start >= range.end) {
    return AnnotatedString(text)
  }
  return buildAnnotatedString {
    append(text)
    addStyle(SpanStyle(background = highlight), range.start, range.end)
  }
}
