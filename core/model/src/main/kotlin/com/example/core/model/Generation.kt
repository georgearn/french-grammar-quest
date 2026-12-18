package com.example.core.model

enum class GenerationFormat {
  /** A reading text. Written on the device (Gemini Nano) when available, else in the cloud. */
  TEXT,
  /** A two-voice podcast: script and audio from the Gemini API. */
  PODCAST_SCRIPT,
  /** A single-voice audio overview of the rule: script and audio from the Gemini API. */
  OVERVIEW
}

/** Where a reading text is written. */
enum class GenerationEngine { ON_DEVICE, CLOUD }

/** The voice that reads an [GenerationFormat.OVERVIEW]; [voice] is the Gemini TTS voice name. */
enum class NarratorVoice(val voice: String) {
  KORE("Kore"),
  CHARON("Charon"),
  SULAFAT("Sulafat"),
  ACHIRD("Achird")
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
  /** The grammar structures the text must use; they shape the writing, they are never its subject. */
  val grammarPoints: List<String>,
  /** What the text is about. */
  val theme: String,
  val format: GenerationFormat,
  val voices: PodcastVoices = PodcastVoices.TWO_WOMEN,
  val narrator: NarratorVoice = NarratorVoice.KORE
)
