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
    val request = GenerationRequest("B1", listOf("Le subjonctif"), "voyage", GenerationFormat.TEXT)
    assertTrue(GenerationPrompts.build(request, onDevice = true).contains("350 à 450 mots"))
    assertTrue(GenerationPrompts.build(request, onDevice = false).contains("550 à 700 mots"))
  }

  @Test
  fun `overview prompt asks for one voice and no stage directions`() {
    val prompt = GenerationPrompts.build(GenerationRequest("A2", listOf("L'imparfait"), "cuisine", GenerationFormat.OVERVIEW))
    assertTrue(prompt.contains("une seule voix"))
    assertTrue(prompt.contains("ni nom de locuteur"))
    assertFalse(prompt.contains("deux voix"))
  }

  @Test
  fun `overview is about the theme and forbids greetings`() {
    val prompt = GenerationPrompts.build(GenerationRequest("A2", listOf("L'imparfait"), "cuisine", GenerationFormat.OVERVIEW))
    assertTrue(prompt.contains("Sujet du récit : \"cuisine\""))
    assertTrue(prompt.contains("toutes et tous"))
    assertTrue(prompt.contains("Interdit"))
    assertTrue(prompt.contains("ne parle jamais de grammaire"))
  }

  @Test
  fun `podcast opens with the show greeting`() {
    val prompt = GenerationPrompts.build(GenerationRequest("B1", listOf("Le futur simple"), "le travail", GenerationFormat.PODCAST_SCRIPT))
    assertTrue(prompt.contains("Bienvenue dans ce nouvel épisode de French Grammar Quest, aujourd'hui, nous allons parler de"))
    assertEquals(
      "Bienvenue dans ce nouvel épisode de French Grammar Quest, aujourd'hui, nous allons parler de la cuisine",
      GenerationPrompts.podcastOpening("la cuisine")
    )
  }

  @Test
  fun `several structures are all listed and none becomes the subject`() {
    val request = GenerationRequest("B2", listOf("Le subjonctif", "Le conditionnel passé", "Les pronoms y et en"), "la ville", GenerationFormat.TEXT)
    val prompt = GenerationPrompts.build(request)
    listOf("Le subjonctif", "Le conditionnel passé", "Les pronoms y et en").forEach { assertTrue(prompt.contains(it)) }
    assertTrue(prompt.contains("Sujet du texte : \"la ville\""))
    assertFalse(prompt.contains("---\n"))
  }
}
