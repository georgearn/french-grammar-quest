package com.example.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.data.appGraph
import com.example.core.data.session.SettingsStore
import com.example.core.model.Appearance
import kotlinx.coroutines.flow.StateFlow

internal class SettingsViewModel(private val settings: SettingsStore) : ViewModel() {

  val appearance: StateFlow<Appearance> = settings.appearance
  val geminiApiKey: StateFlow<String> = settings.geminiApiKey

  fun updateAppearance(transform: (Appearance) -> Appearance) = settings.updateAppearance(transform)
  fun setGeminiApiKey(key: String) = settings.setGeminiApiKey(key)

  companion object {
    val Factory = viewModelFactory {
      initializer { SettingsViewModel(appGraph().settings) }
    }
  }
}
