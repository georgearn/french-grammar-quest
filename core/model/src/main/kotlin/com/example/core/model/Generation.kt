package com.example.core.model

enum class GenerationFormat {
  TEXT,           // Court texte de lecture
  PODCAST_SCRIPT  // Script de "podcast" à deux voix, lu ensuite via la synthèse vocale de l'appareil
}

/** A podcast speaker: the name used in the script and the Gemini TTS voice that reads it. */
data class PodcastSpeaker(val name: String, val voice: String)

/**
 * Who speaks in a podcast. Kore + Puck is the original pairing, heard as two women. Gemini does
 * not label its prebuilt voices by gender; the men's voices below were picked by ear and can be
 * swapped here without touching anything else.
 */
enum class PodcastVoices(val first: PodcastSpeaker, val second: PodcastSpeaker) {
  TWO_WOMEN(PodcastSpeaker("Camille", "Kore"), PodcastSpeaker("Nadia", "Puck")),
  TWO_MEN(PodcastSpeaker("Julien", "Charon"), PodcastSpeaker("Karim", "Orus")),
  WOMAN_AND_MAN(PodcastSpeaker("Camille", "Kore"), PodcastSpeaker("Julien", "Charon"));

  val speakers: List<PodcastSpeaker> get() = listOf(first, second)
}

data class GenerationRequest(
  val level: String,
  val grammarPointTitle: String,
  val theme: String,
  val format: GenerationFormat,
  val voices: PodcastVoices = PodcastVoices.TWO_WOMEN
)
