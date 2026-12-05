package com.example.core.data.session

import com.example.core.data.prefs.AppPreferences
import com.example.core.model.AppLanguage
import com.example.core.model.RuleCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * "Where the learner is", shared by every feature: the rule open in Comprendre, the level filter,
 * the map focus, the help language, and a rule handed to Créer from another screen. Features talk
 * to each other only through this, never directly.
 */
class LearningSession internal constructor(
  private val prefs: AppPreferences,
  private val catalog: RuleCatalog
) {

  /** On-demand English help. Not persisted: every launch starts in French. */
  private val _language = MutableStateFlow(AppLanguage.FR)
  val language: StateFlow<AppLanguage> = _language.asStateFlow()

  fun toggleLanguage() {
    _language.update { if (it == AppLanguage.FR) AppLanguage.EN else AppLanguage.FR }
  }

  private val _levelFilter = MutableStateFlow(prefs.levelFilter)
  /** CEFR level the rule lists are filtered on; null means all levels. */
  val levelFilter: StateFlow<String?> = _levelFilter.asStateFlow()

  fun setLevelFilter(level: String?) {
    _levelFilter.value = level
    prefs.levelFilter = level
  }

  private val _exploreRuleId = MutableStateFlow(catalog.validId(prefs.exploreRuleId))
  val exploreRuleId: StateFlow<String> = _exploreRuleId.asStateFlow()

  fun selectExploreRule(ruleId: String) {
    val id = catalog.validId(ruleId)
    _exploreRuleId.value = id
    prefs.exploreRuleId = id
  }

  private val _mapFocus = MutableStateFlow(prefs.mapFocusRuleId)
  /** Rule the grammar map is focused on (shows its same-family neighbours). */
  val mapFocus: StateFlow<String?> = _mapFocus.asStateFlow()

  fun setMapFocus(ruleId: String?) {
    _mapFocus.value = ruleId
    prefs.mapFocusRuleId = ruleId
  }

  private val _createRequest = MutableStateFlow<String?>(null)
  /** A rule another screen asked Créer to write about; Créer consumes it. */
  val createRequest: StateFlow<String?> = _createRequest.asStateFlow()

  fun requestCreate(ruleId: String) {
    _createRequest.value = catalog.validId(ruleId)
  }

  fun consumeCreateRequest() {
    _createRequest.value = null
  }
}
