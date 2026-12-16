package com.example.core.model

/**
 * Every rule in curriculum order (A1 → C2, keeping the authoring order inside a level): the
 * hand-authored rules first, then a lite rule for each lesson of the web guide that has none.
 */
class RuleCatalog(
  authored: List<StructuredRule> = GrammarRuleRepository.getAllRules(),
  val lessons: LessonLibrary = LessonLibrary.EMPTY
) {

  val rules: List<StructuredRule> = (authored + lessons.toRules(authored)).sortedBy { it.level }

  private val byId: Map<String, StructuredRule> = rules.associateBy { it.id }

  val defaultId: String = rules.first().id

  operator fun contains(id: String): Boolean = id in byId

  /** [id] when it names a rule, otherwise the first rule. */
  fun validId(id: String?): String = id?.takeIf { it in byId } ?: defaultId

  operator fun get(id: String): StructuredRule = byId[id] ?: rules.first()

  /** Whether [id] has the full guided structure (formula, decision steps, passage) or only its lesson. */
  fun isAuthored(id: String): Boolean = byId[id]?.let { it.visualStructure.formulaTokens.isNotEmpty() } == true

  /** The lesson text of a rule, if the web guide has one. */
  fun lessonOf(ruleId: String): Lesson? = lessons.lessonFor(ruleId)

  /** Rules a rule points to: the hand-made "see also" links plus the guide's own. */
  fun crossRefs(ruleId: String): Set<String> {
    val fromGuide = lessons.linkedLessons(LessonLibrary.lessonIdFor(ruleId)).map(LessonLibrary::ruleIdFor)
    return (RuleGraph.crossRefs(ruleId) + fromGuide).filterTo(mutableSetOf()) { it in byId && it != ruleId }
  }
}
