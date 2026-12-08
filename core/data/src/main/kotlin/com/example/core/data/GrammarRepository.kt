package com.example.core.data

import com.example.core.data.local.GrammarDao
import com.example.core.data.local.MapNodePositionEntity
import com.example.core.data.local.RuleVisitEntity
import com.example.core.data.local.SavedGenerationEntity
import com.example.core.model.GenerationFormat
import com.example.core.model.SavedGeneration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Local learner data: saved creations and the grammar map. */
class GrammarRepository internal constructor(private val dao: GrammarDao) {

  val savedGenerations: Flow<List<SavedGeneration>> = dao.getAllSavedGenerations().map { list ->
    list.map { it.toModel() }
  }

  /** Ids of the rules on the grammar map. */
  val visitedRuleIds: Flow<Set<String>> = dao.getAllRuleVisits().map { visits -> visits.map { it.ruleId }.toSet() }

  /** Puts [ruleId] on the grammar map (or refreshes its last-seen time). */
  suspend fun recordVisit(ruleId: String) {
    val now = System.currentTimeMillis()
    val existing = dao.getRuleVisit(ruleId)
    dao.upsertRuleVisit(existing?.copy(lastSeen = now) ?: RuleVisitEntity(ruleId, now, now))
  }

  suspend fun clearMap() {
    dao.clearRuleVisits()
    dao.clearMapNodePositions()
  }

  suspend fun mapPositions(): Map<String, Pair<Float, Float>> =
    dao.getMapNodePositions().associate { it.ruleId to (it.x to it.y) }

  suspend fun saveMapPositions(positions: Map<String, Pair<Float, Float>>) {
    dao.upsertMapNodePositions(positions.map { (id, p) -> MapNodePositionEntity(id, p.first, p.second) })
  }

  suspend fun saveGeneration(
    format: GenerationFormat,
    level: String,
    grammarPointTitle: String,
    theme: String,
    text: String,
    audioPath: String? = null
  ): Long = dao.insertSavedGeneration(
    SavedGenerationEntity(
      format = format.name,
      level = level,
      grammarPointTitle = grammarPointTitle,
      theme = theme,
      text = text,
      audioPath = audioPath
    )
  )

  suspend fun deleteSavedGeneration(id: Long) {
    dao.deleteSavedGeneration(id)
  }

  private fun SavedGenerationEntity.toModel() = SavedGeneration(
    id = id,
    format = GenerationFormat.entries.firstOrNull { it.name == format } ?: GenerationFormat.TEXT,
    level = level,
    grammarPointTitle = grammarPointTitle,
    theme = theme,
    text = text,
    audioPath = audioPath,
    createdTimestamp = createdTimestamp
  )
}
