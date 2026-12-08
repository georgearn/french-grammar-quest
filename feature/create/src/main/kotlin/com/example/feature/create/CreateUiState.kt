package com.example.feature.create

import com.example.core.data.podcast.PodcastTimeline
import com.example.core.model.GenerationFormat
import com.example.core.model.PodcastVoices

/** What the learner is about to generate. Lives in the ViewModel so it survives tab switches. */
internal data class GenerationForm(
  val ruleId: String,
  val level: String,
  val theme: String = "",
  val format: GenerationFormat = GenerationFormat.TEXT,
  val voices: PodcastVoices = PodcastVoices.TWO_WOMEN,
  /** True while the rule simply mirrors the one open in "Comprendre". */
  val followsExplore: Boolean = true
)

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
  /** Shown while Gemini is being retried ("servers busy, retrying 2/3"). */
  val statusMessage: String? = null,
  /** Podcast audio chunks done / total while synthesizing. */
  val audioProgress: Pair<Int, Int>? = null,
  /** When each word of the synthesized podcast is spoken, for highlighting. */
  val podcastTimeline: PodcastTimeline? = null
)
