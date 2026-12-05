package com.example.feature.create

import android.app.Application
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.data.GrammarRepository
import com.example.core.data.appGraph
import com.example.core.data.application
import com.example.core.data.audio.AudioController
import com.example.core.data.audio.PlaybackState
import com.example.core.data.audio.SpokenRange
import com.example.core.data.gemini.GeminiErrorKind
import com.example.core.data.gemini.GeminiGenerationRepository
import com.example.core.data.gemini.GeminiHttp
import com.example.core.data.gemini.GeminiTtsRepository
import com.example.core.data.podcast.ExportException
import com.example.core.data.podcast.ExportFailure
import com.example.core.data.podcast.PodcastStorage
import com.example.core.data.podcast.PodcastTimeline
import com.example.core.data.session.LearningSession
import com.example.core.data.session.SettingsStore
import com.example.core.model.GenerationRequest
import com.example.core.model.PodcastVoices
import com.example.core.model.RuleCatalog
import com.example.core.model.SavedGeneration
import com.example.core.model.StructuredRule
import com.example.core.ui.StringResolver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** "Créer": the generation form, the Gemini text/podcast, its audio, and the learner's library. */
internal class CreateViewModel(
  private val app: Application,
  private val catalog: RuleCatalog,
  private val session: LearningSession,
  private val settings: SettingsStore,
  private val repository: GrammarRepository,
  private val generationRepository: GeminiGenerationRepository,
  private val ttsRepository: GeminiTtsRepository,
  private val audio: AudioController,
  private val podcasts: PodcastStorage,
  private val strings: StringResolver
) : ViewModel() {

  val rules: List<StructuredRule> get() = catalog.rules
  fun ruleById(id: String): StructuredRule = catalog[id]

  val levelFilter: StateFlow<String?> = session.levelFilter
  val geminiApiKey: StateFlow<String> = settings.geminiApiKey
  val isSpeaking: StateFlow<Boolean> = audio.isSpeaking
  val spokenRange: StateFlow<SpokenRange?> = audio.spokenRange
  val playback: StateFlow<PlaybackState> = audio.playback

  fun setLevelFilter(level: String?) = session.setLevelFilter(level)

  private val _generationForm = MutableStateFlow(
    session.exploreRuleId.value.let { id ->
      GenerationForm(ruleId = id, level = catalog[id].level, voices = settings.podcastVoices.value)
    }
  )
  val generationForm: StateFlow<GenerationForm> = _generationForm.asStateFlow()

  init {
    // The form mirrors the rule open in Comprendre until the learner picks one here.
    viewModelScope.launch {
      session.exploreRuleId.collect { id ->
        if (_generationForm.value.followsExplore) {
          _generationForm.update { it.copy(ruleId = id, level = catalog[id].level) }
        }
      }
    }
    // "Create on this rule" from Comprendre or the map.
    viewModelScope.launch {
      session.createRequest.filterNotNull().collect { id ->
        _generationForm.update {
          it.copy(ruleId = id, level = catalog[id].level, followsExplore = id == session.exploreRuleId.value)
        }
        session.consumeCreateRequest()
      }
    }
  }

  fun setPodcastVoices(voices: PodcastVoices) {
    settings.setPodcastVoices(voices)
    _generationForm.update { it.copy(voices = voices) }
  }

  fun updateGenerationForm(transform: (GenerationForm) -> GenerationForm) {
    _generationForm.update(transform)
  }

  /** Picking a rule inside Create detaches the form from the rule open in Explore. */
  fun selectGenerationRule(ruleId: String) {
    val id = catalog.validId(ruleId)
    _generationForm.update { it.copy(ruleId = id, level = catalog[id].level, followsExplore = false) }
  }

  private val _generationState = MutableStateFlow(GenerationUiState())
  val generationState: StateFlow<GenerationUiState> = _generationState.asStateFlow()

  val savedGenerations: StateFlow<List<SavedGeneration>> = repository.savedGenerations
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

  private var generationJob: Job? = null
  private var audioJob: Job? = null

  fun generateContent() {
    val form = _generationForm.value
    val rule = catalog[form.ruleId]
    val apiKey = settings.geminiApiKey.value
    if (apiKey.isBlank()) {
      _generationState.value = GenerationUiState(error = strings.get(R.string.gen_error_no_key))
      return
    }
    val theme = form.theme.trim().ifBlank { strings.get(R.string.gen_default_theme) }
    audio.stopPodcast()
    generationJob?.cancel()
    audioJob?.cancel()
    _generationState.value = GenerationUiState(
      isLoading = true,
      format = form.format,
      level = form.level,
      grammarPointTitle = rule.titleFr,
      theme = theme,
      voices = form.voices
    )
    generationJob = viewModelScope.launch {
      generationRepository.generate(
        GenerationRequest(
          level = form.level,
          grammarPointTitle = rule.titleFr,
          theme = theme,
          format = form.format,
          voices = form.voices
        ),
        apiKey = apiKey,
        // Text shows up on screen as it streams in.
        onPartial = { partial -> _generationState.update { it.copy(resultText = partial, statusMessage = null) } },
        onRetry = { attempt, max ->
          _generationState.update {
            it.copy(resultText = null, statusMessage = strings.get(R.string.gen_retrying, attempt, max))
          }
        }
      ).onSuccess { text ->
        _generationState.update { it.copy(isLoading = false, resultText = text, statusMessage = null, isSaved = false) }
      }.onFailure { err ->
        if (err is CancellationException) return@onFailure
        _generationState.update {
          it.copy(isLoading = false, resultText = null, statusMessage = null, error = errorMessage(err))
        }
      }
    }
  }

  fun dismissGeneration() {
    generationJob?.cancel()
    audioJob?.cancel()
    audio.stopPodcast()
    _generationState.value = GenerationUiState()
  }

  /** Saves the displayed text (and its podcast audio, moved out of the cache) to the library. */
  fun saveCurrentGeneration() {
    val state = _generationState.value
    val text = state.resultText ?: return
    val format = state.format ?: return
    val level = state.level ?: return
    val grammarPointTitle = state.grammarPointTitle ?: return
    if (state.isSaved) return

    viewModelScope.launch {
      val persistedAudioPath = state.podcastAudioPath?.let { podcasts.persist(it) }
      repository.saveGeneration(format, level, grammarPointTitle, state.theme.orEmpty(), text, persistedAudioPath)
      _generationState.update { it.copy(isSaved = true) }
    }
  }

  fun deleteSavedGeneration(id: Long) {
    val audioPath = savedGenerations.value.firstOrNull { it.id == id }?.audioPath
    if (audioPath != null && audioPath == audio.playback.value.path) audio.stopPodcast()
    viewModelScope.launch {
      repository.deleteSavedGeneration(id)
      audioPath?.let { podcasts.delete(it) }
    }
  }

  /** Copies a podcast WAV into Downloads/FrenchGrammarQuest so the learner can share it. */
  fun exportAudioToDevice(sourcePath: String) {
    viewModelScope.launch {
      val message = podcasts.exportToDownloads(sourcePath).fold(
        onSuccess = { strings.get(R.string.export_success) },
        onFailure = { err -> strings.get(R.string.export_error, exportMessage(err)) }
      )
      Toast.makeText(app, message, Toast.LENGTH_LONG).show()
    }
  }

  /**
   * Synthesizes a podcast script into real spoken audio via Gemini's TTS models (two distinct
   * voices), in chunks, with a timeline of when each word is spoken.
   */
  fun synthesizePodcastAudio(script: String) {
    val apiKey = settings.geminiApiKey.value
    if (apiKey.isBlank()) {
      _generationState.update { it.copy(isSynthesizingAudio = false, audioError = strings.get(R.string.gen_error_no_key)) }
      return
    }
    audio.stopPodcast()
    audioJob?.cancel()
    _generationState.update {
      it.copy(isSynthesizingAudio = true, audioError = null, podcastAudioPath = null, podcastTimeline = null, audioProgress = null)
    }
    audioJob = viewModelScope.launch {
      ttsRepository.synthesizePodcast(
        script = script,
        voices = _generationState.value.voices,
        apiKey = apiKey,
        onProgress = { done, total -> _generationState.update { it.copy(audioProgress = done to total, statusMessage = null) } },
        onRetry = { attempt, max -> _generationState.update { it.copy(statusMessage = strings.get(R.string.gen_retrying, attempt, max)) } }
      ).onSuccess { result ->
        val path = podcasts.writeFresh(result.wav, result.timeline)
        _generationState.update {
          it.copy(
            isSynthesizingAudio = false,
            podcastAudioPath = path,
            podcastTimeline = result.timeline,
            audioProgress = null,
            statusMessage = null
          )
        }
      }.onFailure { err ->
        if (err is CancellationException) return@onFailure
        _generationState.update {
          it.copy(isSynthesizingAudio = false, audioProgress = null, statusMessage = null, audioError = errorMessage(err))
        }
      }
    }
  }

  suspend fun timelineFor(audioPath: String): PodcastTimeline? = podcasts.timelineFor(audioPath)

  fun togglePlayback(path: String) = audio.togglePlayback(path)
  fun seekPlayback(path: String, positionMs: Long) = audio.seekPlayback(path, positionMs)
  fun speakFrench(text: String) = audio.speak(text)
  fun stopAudio() = audio.stopSpeaking()

  private fun exportMessage(err: Throwable): String = when ((err as? ExportException)?.failure) {
    ExportFailure.MISSING_FILE -> strings.get(R.string.export_error_missing)
    ExportFailure.CANNOT_CREATE -> strings.get(R.string.export_error_create)
    ExportFailure.CANNOT_WRITE -> strings.get(R.string.export_error_write)
    null -> errorMessage(err)
  }

  /** A message the learner can act on, instead of a raw "503 UNAVAILABLE". */
  private fun errorMessage(err: Throwable): String {
    val error = GeminiHttp.classify(err)
    return when (error.kind) {
      GeminiErrorKind.OVERLOADED -> strings.get(R.string.gen_error_overloaded)
      GeminiErrorKind.RATE_LIMITED -> strings.get(R.string.gen_error_rate_limited)
      GeminiErrorKind.DAILY_QUOTA -> strings.get(R.string.gen_error_daily_quota)
      GeminiErrorKind.INVALID_KEY -> strings.get(R.string.gen_error_invalid_key)
      GeminiErrorKind.MODEL_UNAVAILABLE -> strings.get(R.string.gen_error_model)
      GeminiErrorKind.SERVER -> strings.get(R.string.gen_error_server, error.httpCode ?: 500)
      GeminiErrorKind.TIMEOUT -> strings.get(R.string.gen_error_timeout)
      GeminiErrorKind.NETWORK -> strings.get(R.string.gen_error_network)
      GeminiErrorKind.BLOCKED -> strings.get(R.string.gen_error_blocked)
      GeminiErrorKind.EMPTY -> strings.get(R.string.gen_error_empty)
      // Some exceptions carry a null message; fall back to the class name so there is always
      // something to report.
      GeminiErrorKind.OTHER -> error.detail?.takeIf { it.isNotBlank() }
        ?: strings.get(R.string.error_unexpected, err::class.simpleName ?: "?")
    }
  }

  companion object {
    val Factory = viewModelFactory {
      initializer {
        val graph = appGraph()
        val app = application()
        CreateViewModel(
          app = app,
          catalog = graph.catalog,
          session = graph.session,
          settings = graph.settings,
          repository = graph.repository,
          generationRepository = graph.generation,
          ttsRepository = graph.tts,
          audio = graph.audio,
          podcasts = graph.podcasts,
          strings = StringResolver(app, graph.session.language)
        )
      }
    }
  }
}
