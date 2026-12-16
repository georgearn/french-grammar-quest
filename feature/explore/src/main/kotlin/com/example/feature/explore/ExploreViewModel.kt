package com.example.feature.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.data.GrammarRepository
import com.example.core.data.appGraph
import com.example.core.data.audio.AudioController
import com.example.core.data.audio.SpokenRange
import com.example.core.data.session.LearningSession
import com.example.core.model.LessonLibrary
import com.example.core.model.RuleCatalog
import com.example.core.model.StructuredRule
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** "Comprendre": one rule at a time, its neighbours, and reading it aloud. */
internal class ExploreViewModel(
  private val catalog: RuleCatalog,
  private val session: LearningSession,
  private val repository: GrammarRepository,
  private val audio: AudioController
) : ViewModel() {

  val rules: List<StructuredRule> get() = catalog.rules
  fun ruleById(id: String): StructuredRule = catalog[id]

  val exploreRuleId: StateFlow<String> = session.exploreRuleId
  val levelFilter: StateFlow<String?> = session.levelFilter
  val isSpeaking: StateFlow<Boolean> = audio.isSpeaking
  val spokenRange: StateFlow<SpokenRange?> = audio.spokenRange

  /** Rules on the map (opened here or added from the map). */
  val mapExploredIds: StateFlow<Set<String>> = repository.visitedRuleIds
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

  fun crossRefs(ruleId: String): Set<String> = catalog.crossRefs(ruleId)
  fun lessonOf(ruleId: String) = catalog.lessonOf(ruleId)
  fun isAuthored(ruleId: String): Boolean = catalog.isAuthored(ruleId)

  /** Whether a "see also" link of a lesson leads to a rule of the catalog. */
  fun canOpenLesson(lessonId: String): Boolean = LessonLibrary.ruleIdFor(lessonId) in catalog
  fun openLesson(lessonId: String) = session.selectExploreRule(LessonLibrary.ruleIdFor(lessonId))

  fun selectExploreRule(ruleId: String) = session.selectExploreRule(ruleId)
  fun setLevelFilter(level: String?) = session.setLevelFilter(level)

  /** Called whenever a rule is shown: it joins the map and becomes the map's focus. */
  fun markVisited(ruleId: String) {
    if (ruleId !in catalog) return
    viewModelScope.launch { repository.recordVisit(ruleId) }
    session.setMapFocus(ruleId)
  }

  fun prepareCreate(ruleId: String) = session.requestCreate(ruleId)
  fun focusOnMap(ruleId: String) = session.setMapFocus(ruleId)

  fun speakFrench(text: String) = audio.speak(text)
  fun stopAudio() = audio.stopSpeaking()

  companion object {
    val Factory = viewModelFactory {
      initializer {
        val graph = appGraph()
        ExploreViewModel(graph.catalog, graph.session, graph.repository, graph.audio)
      }
    }
  }
}
