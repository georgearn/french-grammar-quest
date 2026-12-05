package com.example.core.model

import com.example.core.model.GrammarRuleRepository
import com.example.core.model.WorkedExample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class WorkedExampleTest {

  private fun example(prompt: String, answer: String) =
    WorkedExample(id = "x", basePrompt = prompt, targetAnswer = answer, hint = "", explanation = "")

  @Test
  fun `fills the gap and drops the infinitive cue`() {
    val (sentence, range) = example("Il est urgent que nous _____ (prendre) une décision.", "prenions").completed()
    assertEquals("Il est urgent que nous prenions une décision.", sentence)
    assertEquals("prenions", sentence.substring(range.single().first, range.single().last + 1))
  }

  @Test
  fun `keeps text after the gap when there is no cue`() {
    val (sentence, range) = example("Je pense _____ elle viendra.", "qu'").completed()
    assertEquals("Je pense qu' elle viendra.", sentence)
    assertEquals(1, range.size)
  }

  @Test
  fun `a parenthesis later in the sentence is not a cue`() {
    val (sentence, _) = example("Elle _____ partie (hier soir).", "est").completed()
    assertEquals("Elle est partie (hier soir).", sentence)
  }

  @Test
  fun `no gap leaves the sentence as is`() {
    val (sentence, range) = example("Pas de trou ici.", "rien").completed()
    assertEquals("Pas de trou ici.", sentence)
    assertEquals(emptyList<IntRange>(), range)
  }

  @Test
  fun `fills several gaps in order`() {
    val (sentence, ranges) = example(
      "Une fois qu'elle _____ (obtenir) son diplôme, elle _____ (chercher) un emploi.",
      "aura obtenu, cherchera"
    ).completed()
    assertEquals("Une fois qu'elle aura obtenu son diplôme, elle cherchera un emploi.", sentence)
    assertEquals(listOf("aura obtenu", "cherchera"), ranges.map { sentence.substring(it.first, it.last + 1) })
  }

  @Test
  fun `every authored example resolves to a sentence without a gap`() {
    GrammarRuleRepository.getAllRules().flatMap { it.workedExamples }.forEach { ex ->
      val (sentence, _) = ex.completed()
      assertFalse("${ex.id} still has a gap: $sentence", sentence.contains("__"))
    }
  }
}
