package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.data.appGraph
import com.example.core.data.session.LearningSession
import com.example.core.data.session.SettingsStore
import com.example.core.model.AppLanguage
import com.example.core.model.Appearance
import kotlinx.coroutines.flow.StateFlow

/** App-wide chrome state: theme, glass bar and the EN help toggle. */
internal class MainViewModel(
  settings: SettingsStore,
  private val session: LearningSession
) : ViewModel() {

  val appearance: StateFlow<Appearance> = settings.appearance
  val language: StateFlow<AppLanguage> = session.language

  fun toggleLanguage() = session.toggleLanguage()

  companion object {
    val Factory = viewModelFactory {
      initializer {
        val graph = appGraph()
        MainViewModel(graph.settings, graph.session)
      }
    }
  }
}
