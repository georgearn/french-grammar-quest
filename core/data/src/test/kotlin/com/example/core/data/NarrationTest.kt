package com.example.core.data

import com.example.core.data.gemini.GenerationPrompts
import com.example.core.data.podcast.DialogueScript
import com.example.core.model.GenerationFormat
import com.example.core.model.GenerationRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NarrationTest {

  @Test
  fun `paragraphs become narrator turns and the notes are not read`() {
    val script = """
      Bonjour **à tous**. Aujourd'hui, le passé composé.

      On l'utilise pour une action terminée.
      Par exemple : j'ai mangé.

      ---
      - Règle : avoir + participe passé
    """.trimIndent()
    val turns = DialogueScript.narration(script)
    assertEquals(2, turns.size)
    assertTrue(turns.all { it.speaker == DialogueScript.NARRATOR })
    assertEquals("Bonjour à tous. Aujourd'hui, le passé composé.", turns[0].text)
    assertEquals("On l'utilise pour une action terminée. Par exemple : j'ai mangé.", turns[1].text)
  }

  @Test
  fun `an empty script has no narration`() {
    assertTrue(DialogueScript.narration("---\n- notes").isEmpty())
  }

  @Test
  fun `on-device text asks for a shorter text than the cloud`() {
    val request = GenerationRequest("B1", "Le subjonctif", "voyage", GenerationFormat.TEXT)
    assertTrue(GenerationPrompts.build(request, onDevice = true).contains("350 à 450 mots"))
    assertTrue(GenerationPrompts.build(request, onDevice = false).contains("550 à 700 mots"))
  }

  @Test
  fun `overview prompt asks for one voice and no stage directions`() {
    val prompt = GenerationPrompts.build(GenerationRequest("A2", "L'imparfait", "cuisine", GenerationFormat.OVERVIEW))
    assertTrue(prompt.contains("une seule voix"))
    assertTrue(prompt.contains("ni nom de locuteur"))
    assertFalse(prompt.contains("deux voix"))
  }
}
