package com.example.feature.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.data.GrammarRepository
import com.example.core.data.appGraph
import com.example.core.data.session.LearningSession
import com.example.core.model.ForceLayout
import com.example.core.model.GrammarMapBuilder
import com.example.core.model.MapGraph
import com.example.core.model.RuleCatalog
import com.example.core.model.StructuredRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** "Carte": the learner's grammar map and the rule index. */
internal class MapViewModel(
  private val catalog: RuleCatalog,
  private val session: LearningSession,
  private val repository: GrammarRepository
) : ViewModel() {

  val rules: List<StructuredRule> get() = catalog.rules
  fun ruleById(id: String): StructuredRule = catalog[id]

  val levelFilter: StateFlow<String?> = session.levelFilter
  val mapFocus: StateFlow<String?> = session.mapFocus

  /** Rules on the map (opened in Comprendre or added from the map). */
  val mapExploredIds: StateFlow<Set<String>> = repository.visitedRuleIds
    .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

  /** Null until the first computation, so the screen can tell "loading" from "empty". */
  val mapGraph: StateFlow<MapGraph?> = combine(repository.visitedRuleIds, session.mapFocus) { visited, focus ->
    GrammarMapBuilder.build(catalog.rules, visited.filterTo(mutableSetOf()) { it in catalog }, focus, catalog::crossRefs)
  }
    .flowOn(Dispatchers.Default)
    .stateIn(viewModelScope, SharingStarted.Eagerly, null)

  private val positionCache = mutableMapOf<String, Pair<Float, Float>>()
  private val _mapPositions = MutableStateFlow<Map<String, Pair<Float, Float>>>(emptyMap())
  /** Node positions in dp around (0, 0), for the nodes of the current [mapGraph]. */
  val mapPositions: StateFlow<Map<String, Pair<Float, Float>>> = _mapPositions.asStateFlow()

  init {
    viewModelScope.launch {
      positionCache.putAll(repository.mapPositions())
      mapGraph.filterNotNull().collectLatest { graph ->
        val ids = graph.nodes.map { it.ruleId }
        val known = positionCache.filterKeys { it in ids }
        val laidOut = withContext(Dispatchers.Default) {
          ForceLayout.layout(ids, graph.edges.map { it.from to it.to }, known)
        }
        positionCache.putAll(laidOut)
        _mapPositions.value = laidOut
        if (laidOut.keys.any { it !in known }) repository.saveMapPositions(laidOut)
      }
    }
  }

  fun setLevelFilter(level: String?) = session.setLevelFilter(level)

  /** Adds a rule to the map without leaving it (ghost node or picker); it becomes the focus. */
  fun addToMap(ruleId: String) {
    if (ruleId !in catalog) return
    viewModelScope.launch { repository.recordVisit(ruleId) }
    session.setMapFocus(ruleId)
  }

  /** The learner dragged a node: keep it where they put it. */
  fun moveMapNode(ruleId: String, x: Float, y: Float) {
    positionCache[ruleId] = x to y
    _mapPositions.update { it + (ruleId to (x to y)) }
    viewModelScope.launch { repository.saveMapPositions(mapOf(ruleId to (x to y))) }
  }

  fun resetMap() {
    viewModelScope.launch {
      repository.clearMap()
      positionCache.clear()
      _mapPositions.value = emptyMap()
    }
    session.setMapFocus(null)
  }

  /** A few rules not on the map yet, closest to where the learner currently is. */
  fun mapSuggestions(onMap: Set<String>, count: Int = 3): List<StructuredRule> {
    val targetLevel = session.levelFilter.value ?: session.mapFocus.value?.let { catalog[it].level }
    val candidates = catalog.rules.filter { it.id !in onMap }
    val sameLevel = candidates.filter { targetLevel == null || it.level == targetLevel }
    return (sameLevel + candidates).distinct().take(count)
  }

  fun openInExplore(ruleId: String) = session.selectExploreRule(ruleId)
  fun prepareCreate(ruleId: String) = session.requestCreate(ruleId)

  companion object {
    val Factory = viewModelFactory {
      initializer {
        val graph = appGraph()
        MapViewModel(graph.catalog, graph.session, graph.repository)
      }
    }
  }
}
