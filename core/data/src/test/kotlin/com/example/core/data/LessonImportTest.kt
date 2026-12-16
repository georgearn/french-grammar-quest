package com.example.core.data

import com.example.core.data.lessons.LessonJson
import com.example.core.model.GrammarRuleRepositoryAccess
import com.example.core.model.LessonBlock
import com.example.core.model.LessonLibrary
import com.example.core.model.RuleCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Checks the bundled `lessons.json`, so a bad re-import of the web guide fails here and not on a phone. */
class LessonImportTest {

  private val library: LessonLibrary =
    LessonJson.parse(File("src/main/assets/lessons.json").readText(Charsets.UTF_8))

  @Test
  fun `bundles every lesson of the guide`() {
    assertEquals(117, library.lessons.size)
    assertEquals(7, library.categories.size)
    assertEquals(library.lessons.size, library.lessons.map { it.id }.toSet().size)
  }

  @Test
  fun `every lesson has content and a known category`() {
    val categories = library.categories.map { it.id }.toSet()
    library.lessons.forEach { lesson ->
      assertTrue("${lesson.id} has no blocks", lesson.blocks.isNotEmpty())
      assertTrue("${lesson.id} has unknown category ${lesson.categoryId}", lesson.categoryId in categories)
    }
  }

  @Test
  fun `see-also links point at existing lessons`() {
    val broken = library.lessons.flatMap { lesson ->
      lesson.blocks.filterIsInstance<LessonBlock.XRef>().flatMap { it.items }
        .filter { library[it.lessonId] == null }
        .map { "${lesson.id} -> ${it.lessonId}" }
    }
    assertTrue("broken links: $broken", broken.isEmpty())
  }

  @Test
  fun `tables keep their cells and marks survive`() {
    val on = library["pronom-on"]!!
    val table = on.blocks.filterIsInstance<LessonBlock.Table>().single()
    assertEquals(4, table.rows.size)
    assertTrue(table.rows.first().all { it.header })
    val rule = on.blocks.filterIsInstance<LessonBlock.Rule>().first()
    assertTrue("bold marker kept", rule.fr!!.contains(''))
  }

  @Test
  fun `hand-authored rules with another id still find their lesson`() {
    assertNotNull(library.lessonFor("subjonctif-present"))
    assertNotNull(library.lessonFor("hypothese-si"))
    assertNotNull(library.lessonFor("pronoms-doubles"))
    assertNotNull(library.lessonFor("genre-noms"))
  }

  @Test
  fun `lessons without a hand-authored rule become lite rules`() {
    val catalog = RuleCatalog(lessons = library)
    val authored = GrammarRuleRepositoryAccess.authored()
    assertEquals(47, authored.size)
    assertEquals(117, catalog.rules.size)
    val lite = catalog.rules.filter { !catalog.isAuthored(it.id) }
    assertEquals(70, lite.size)
    lite.forEach { rule ->
      assertTrue("${rule.id} summary", rule.summaryFr.isNotBlank())
      assertFalse("${rule.id} level ${rule.level}", rule.level.contains('/'))
    }
  }

  @Test
  fun `the guide's see-also links reach the map`() {
    val catalog = RuleCatalog(lessons = library)
    assertTrue("genre-noms-pieges" in catalog.crossRefs("genre-noms"))
    // Linked both ways, and through the alias of a hand-authored rule.
    assertTrue("genre-noms" in catalog.crossRefs("genre-noms-pieges"))
  }
}
