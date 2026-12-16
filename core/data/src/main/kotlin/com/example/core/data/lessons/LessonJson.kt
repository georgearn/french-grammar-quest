package com.example.core.data.lessons

import android.content.Context
import com.example.core.model.Example
import com.example.core.model.Lesson
import com.example.core.model.LessonBlock
import com.example.core.model.LessonCategory
import com.example.core.model.LessonLibrary
import com.example.core.model.Link
import com.example.core.model.TableCell
import org.json.JSONArray
import org.json.JSONObject

/** Reads `assets/lessons.json`, written by `tools/import-lessons.mjs`. */
object LessonJson {

  private const val ASSET = "lessons.json"

  /** The bundled lessons; an empty library (the hand-authored rules still work) if the file is bad. */
  fun load(context: Context): LessonLibrary = runCatching {
    parse(context.assets.open(ASSET).bufferedReader(Charsets.UTF_8).use { it.readText() })
  }.getOrDefault(LessonLibrary.EMPTY)

  fun parse(json: String): LessonLibrary {
    val root = JSONObject(json)
    val categories = root.getJSONArray("categories").objects().map {
      LessonCategory(
        id = it.getString("id"),
        label = it.optString("label"),
        frLabel = it.optString("frLabel"),
        description = it.optString("desc"),
        levelRange = it.optString("levelRange")
      )
    }
    val lessons = root.getJSONArray("lessons").objects().map {
      Lesson(
        id = it.getString("id"),
        categoryId = it.getString("cat"),
        level = it.optString("level"),
        titleFr = it.getString("fr"),
        titleEn = it.optString("en"),
        description = it.optString("desc"),
        blocks = it.getJSONArray("blocks").objects().mapNotNull(::block)
      )
    }
    return LessonLibrary(categories, lessons)
  }

  private fun block(o: JSONObject): LessonBlock? = when (o.getString("t")) {
    "rule" -> LessonBlock.Rule(o.text("fr"), o.text("en"))
    "note" -> LessonBlock.Note(o.text("fr"), o.text("en"))
    "text" -> LessonBlock.Text(o.getString("x"))
    "heading" -> LessonBlock.Heading(o.getString("x"))
    "table" -> LessonBlock.Table(
      o.getJSONArray("rows").arrays().map { row ->
        row.objects().map { c ->
          TableCell(
            text = c.getString("x"),
            header = c.optInt("h") == 1,
            french = c.optInt("fr") == 1,
            span = c.optInt("span", 1).coerceAtLeast(1)
          )
        }
      }
    )
    "examples" -> LessonBlock.Examples(
      title = o.optString("title"),
      items = o.getJSONArray("items").objects().map { Example(it.text("fr"), it.text("en")) }
    )
    "xref" -> LessonBlock.XRef(
      label = o.optString("label"),
      items = o.getJSONArray("items").objects().map { Link(it.getString("to"), it.getString("x")) }
    )
    else -> null
  }

  private fun JSONObject.text(key: String): String? = if (isNull(key)) null else optString(key).takeIf { it.isNotBlank() }

  private fun JSONArray.objects(): List<JSONObject> = List(length()) { getJSONObject(it) }
  private fun JSONArray.arrays(): List<JSONArray> = List(length()) { getJSONArray(it) }
}
