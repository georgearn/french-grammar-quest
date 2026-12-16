package com.example.core.data.session

import com.example.core.data.prefs.AppPreferences
import com.example.core.model.Appearance
import com.example.core.model.GenerationEngine
import com.example.core.model.NarratorVoice
import com.example.core.model.PodcastVoices
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet

/** The learner's settings, observable and persisted. */
class SettingsStore internal constructor(private val prefs: AppPreferences) {

  private val _appearance = MutableStateFlow(prefs.appearance)
  val appearance: StateFlow<Appearance> = _appearance.asStateFlow()

  fun updateAppearance(transform: (Appearance) -> Appearance) {
    prefs.appearance = _appearance.updateAndGet(transform)
  }

  // User-supplied Google AI Studio (Gemini Developer API) key — kept only in local
  // SharedPreferences on this device, never bundled with the app or sent anywhere but
  // Google's own generativelanguage.googleapis.com endpoint.
  private val _geminiApiKey = MutableStateFlow(prefs.geminiApiKey)
  val geminiApiKey: StateFlow<String> = _geminiApiKey.asStateFlow()

  fun setGeminiApiKey(key: String) {
    val trimmed = key.trim()
    _geminiApiKey.value = trimmed
    prefs.geminiApiKey = trimmed
  }

  private val _podcastVoices = MutableStateFlow(prefs.podcastVoices)
  /** Voices last chosen for podcasts. */
  val podcastVoices: StateFlow<PodcastVoices> = _podcastVoices.asStateFlow()

  fun setPodcastVoices(voices: PodcastVoices) {
    _podcastVoices.value = voices
    prefs.podcastVoices = voices
  }

  private val _engine = MutableStateFlow(prefs.generationEngine)
  val engine: StateFlow<GenerationEngine> = _engine.asStateFlow()

  fun setEngine(engine: GenerationEngine) {
    _engine.value = engine
    prefs.generationEngine = engine
  }

  private val _narrator = MutableStateFlow(prefs.narrator)
  val narrator: StateFlow<NarratorVoice> = _narrator.asStateFlow()

  fun setNarrator(narrator: NarratorVoice) {
    _narrator.value = narrator
    prefs.narrator = narrator
  }
}
