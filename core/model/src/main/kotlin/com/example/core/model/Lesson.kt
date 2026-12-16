package com.example.core.model

/**
 * A lesson of the French-grammar web guide, kept as blocks the app renders natively. The content is
 * imported by `tools/import-lessons.mjs` into `core/data/src/main/assets/lessons.json`.
 */
data class Lesson(
  val id: String,
  val categoryId: String,
  /** CEFR level or range as the guide gives it: "A1", "A2/B1", "C2". */
  val level: String,
  val titleFr: String,
  val titleEn: String,
  /** One-line English summary. */
  val description: String,
  val blocks: List<LessonBlock>
)

data class LessonCategory(
  val id: String,
  val label: String,
  val frLabel: String,
  val description: String,
  val levelRange: String
) {
  /** French name when the guide has one, else the English label without its "3. " number. */
  val displayName: String get() = frLabel.ifBlank { label.replace(Regex("^\\d+\\.\\s*"), "") }
}

sealed interface LessonBlock {
  /** The rule in French, and its English version; either can be missing. */
  data class Rule(val fr: String?, val en: String?) : LessonBlock
  data class Note(val fr: String?, val en: String?) : LessonBlock
  data class Table(val rows: List<List<TableCell>>) : LessonBlock
  data class Examples(val title: String, val items: List<Example>) : LessonBlock
  /** "See also" links to other lessons by lesson id. */
  data class XRef(val label: String, val items: List<Link>) : LessonBlock
  data class Heading(val text: String) : LessonBlock
  data class Text(val text: String) : LessonBlock
}

data class TableCell(val text: String, val header: Boolean, val french: Boolean, val span: Int)

data class Example(val fr: String?, val en: String?)

data class Link(val lessonId: String, val text: String)

/** Inline bold and italic travel as private-use characters inside plain strings. */
object RichText {
  const val BOLD_START = ''
  const val BOLD_END = ''
  const val ITALIC_START = ''
  const val ITALIC_END = ''

  data class Span(val text: String, val bold: Boolean, val italic: Boolean)

  fun spans(source: String): List<Span> {
    val out = mutableListOf<Span>()
    val buffer = StringBuilder()
    var bold = false
    var italic = false
    fun flush() {
      if (buffer.isNotEmpty()) out += Span(buffer.toString(), bold, italic)
      buffer.clear()
    }
    for (ch in source) {
      when (ch) {
        BOLD_START -> { flush(); bold = true }
        BOLD_END -> { flush(); bold = false }
        ITALIC_START -> { flush(); italic = true }
        ITALIC_END -> { flush(); italic = false }
        else -> buffer.append(ch)
      }
    }
    flush()
    return out
  }

  fun strip(source: String): String = source.filterNot { it in BOLD_START..ITALIC_END }
}
