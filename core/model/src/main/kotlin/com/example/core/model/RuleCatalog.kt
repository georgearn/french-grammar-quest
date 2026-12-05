package com.example.core.model

/** Every rule in curriculum order (A1 → C2, keeping the authoring order inside a level), with lookup by id. */
class RuleCatalog(all: List<StructuredRule> = GrammarRuleRepository.getAllRules()) {

  val rules: List<StructuredRule> = all.sortedBy { it.level }

  private val byId: Map<String, StructuredRule> = rules.associateBy { it.id }

  val defaultId: String = rules.first().id

  operator fun contains(id: String): Boolean = id in byId

  /** [id] when it names a rule, otherwise the first rule. */
  fun validId(id: String?): String = id?.takeIf { it in byId } ?: defaultId

  operator fun get(id: String): StructuredRule = byId[id] ?: rules.first()
}
