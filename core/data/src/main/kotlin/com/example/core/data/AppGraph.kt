package com.example.core.data

import android.app.Application
import android.content.Context
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.core.data.audio.AudioController
import com.example.core.data.gemini.GeminiGenerationRepository
import com.example.core.data.gemini.GeminiTtsRepository
import com.example.core.data.lessons.LessonJson
import com.example.core.data.local.GrammarDatabase
import com.example.core.data.ondevice.OnDeviceTextRepository
import com.example.core.data.podcast.PodcastStorage
import com.example.core.data.prefs.AppPreferences
import com.example.core.data.session.LearningSession
import com.example.core.data.session.SettingsStore
import com.example.core.model.RuleCatalog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * The app's long-lived objects, built once by the Application. Hand-wired: the graph is small
 * enough that a DI framework would add more than it saves. ViewModel factories reach it through
 * [appGraph].
 */
class AppGraph(context: Context) {
  private val app = context.applicationContext
  private val prefs = AppPreferences(app)

  /** Outlives every screen; used for work that must not stop with a ViewModel (audio ticker). */
  val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  val lessons = LessonJson.load(app)
  val catalog = RuleCatalog(lessons = lessons)
  val session = LearningSession(prefs, catalog)
  val settings = SettingsStore(prefs)
  val repository = GrammarRepository(GrammarDatabase.getDatabase(app).grammarDao())
  val generation = GeminiGenerationRepository()
  val onDevice = OnDeviceTextRepository()
  val tts = GeminiTtsRepository()
  val audio = AudioController(app, appScope)
  val podcasts = PodcastStorage(app)
}

/** Implemented by the Application. */
interface AppGraphProvider {
  val appGraph: AppGraph
}

/** The graph, from inside a `viewModelFactory { initializer { … } }`. */
fun CreationExtras.appGraph(): AppGraph = (this[APPLICATION_KEY] as AppGraphProvider).appGraph

/** The Application, from inside a `viewModelFactory { initializer { … } }`. */
fun CreationExtras.application(): Application = this[APPLICATION_KEY] as Application
