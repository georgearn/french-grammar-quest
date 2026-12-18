package com.example.feature.create

import com.example.core.data.podcast.PodcastTimeline
import com.example.core.model.GenerationEngine
import com.example.core.model.GenerationFormat
import com.example.core.model.NarratorVoice
import com.example.core.model.PodcastVoices

/** What the learner is about to generate. Lives in the ViewModel so it survives tab switches. */
internal data class GenerationForm(
  /** The structures to weave into the text; the first one sets the default level. */
  val ruleIds: List<String>,
  val level: String,
  val theme: String = "",
  val format: GenerationFormat = GenerationFormat.TEXT,
  val voices: PodcastVoices = PodcastVoices.TWO_WOMEN,
  /** True while the rule simply mirrors the one open in "Comprendre". */
  val followsExplore: Boolean = true,
  /** Where a reading text is written: Gemini Nano on the device, or the cloud. */
  val engine: GenerationEngine = GenerationEngine.ON_DEVICE,
  /** The voice of an audio overview. */
  val narrator: NarratorVoice = NarratorVoice.KORE
) {
  val ruleId: String get() = ruleIds.first()
}

internal data class GenerationUiState(
  val isLoading: Boolean = false,
  val resultText: String? = null,
  val error: String? = null,
  val format: GenerationFormat? = null,
  val isSynthesizingAudio: Boolean = false,
  val podcastAudioPath: String? = null,
  val audioError: String? = null,
  val level: String? = null,
  val grammarPointTitle: String? = null,
  val theme: String? = null,
  val isSaved: Boolean = false,
  /** Speakers of the generated podcast script; the audio must use the same ones. */
  val voices: PodcastVoices = PodcastVoices.TWO_WOMEN,
  val narrator: NarratorVoice = NarratorVoice.KORE,
  /** Where the displayed text was written. */
  val engine: GenerationEngine? = null,
  /** Shown while Gemini is being retried ("servers busy, retrying 2/3"). */
  val statusMessage: String? = null,
  /** Podcast audio chunks done / total while synthesizing. */
  val audioProgress: Pair<Int, Int>? = null,
  /** When each word of the synthesized podcast is spoken, for highlighting. */
  val podcastTimeline: PodcastTimeline? = null
)
