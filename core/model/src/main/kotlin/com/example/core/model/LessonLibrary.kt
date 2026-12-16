package com.example.core.model

/**
 * All lessons of the web guide. Lessons that have no hand-authored [StructuredRule] become
 * "lite" rules ([toRules]) so every lesson can be opened, mapped and written about.
 */
class LessonLibrary(
  val categories: List<LessonCategory>,
  val lessons: List<Lesson>
) {
  private val byId: Map<String, Lesson> = lessons.associateBy { it.id }
  private val categoriesById: Map<String, LessonCategory> = categories.associateBy { it.id }

  operator fun get(lessonId: String): Lesson? = byId[lessonId]

  /** The lesson that explains [ruleId]; hand-authored rules sometimes use another id. */
  fun lessonFor(ruleId: String): Lesson? = byId[lessonIdFor(ruleId)]

  /** Lessons linked from [lessonId] or linking to it, by "See also" blocks. */
  fun linkedLessons(lessonId: String): Set<String> = links[lessonId].orEmpty()

  private val links: Map<String, Set<String>> = buildMap<String, MutableSet<String>> {
    lessons.forEach { lesson ->
      lesson.blocks.filterIsInstance<LessonBlock.XRef>().flatMap { it.items }.forEach { link ->
        if (link.lessonId in byId && link.lessonId != lesson.id) {
          getOrPut(lesson.id) { mutableSetOf() }.add(link.lessonId)
          getOrPut(link.lessonId) { mutableSetOf() }.add(lesson.id)
        }
      }
    }
  }

  /** Rules for the lessons that [authored] does not already cover. */
  fun toRules(authored: List<StructuredRule>): List<StructuredRule> {
    val covered = authored.map { lessonIdFor(it.id) }.toSet()
    return lessons.filter { it.id !in covered }.map { it.toRule() }
  }

  private fun Lesson.toRule(): StructuredRule {
    val firstRule = blocks.filterIsInstance<LessonBlock.Rule>().firstOrNull()
    val summaryFr = RichText.strip(firstRule?.fr ?: firstRule?.en ?: description)
    return StructuredRule(
      id = id,
      categoryId = categoryId,
      categoryName = categoriesById[categoryId]?.displayName ?: categoryId,
      level = level.substringBefore('/').trim(),
      titleFr = titleFr.replaceFirstChar { it.uppercase() },
      titleEn = titleEn,
      summaryFr = summaryFr,
      summaryEn = description,
      visualStructure = VisualStructure(emptyList(), diagramTitle = "", diagramDescription = ""),
      registerExamples = emptyList(),
      contextualPassage = ContextualPassage(title = "", fullTextFr = "", fullTextEn = "", annotations = emptyList()),
      workedExamples = emptyList(),
      commonMistakes = emptyList()
    )
  }

  companion object {
    val EMPTY = LessonLibrary(emptyList(), emptyList())

    /** Hand-authored rule id → lesson id, where the two differ. */
    private val RULE_TO_LESSON = mapOf(
      "hypothese-si" to "si-conditions",
      "pronoms-doubles" to "double-pronominalisation",
      "subjonctif-present" to "subjonctif"
    )
    private val LESSON_TO_RULE = RULE_TO_LESSON.entries.associate { it.value to it.key }

    fun lessonIdFor(ruleId: String): String = RULE_TO_LESSON[ruleId] ?: ruleId
    fun ruleIdFor(lessonId: String): String = LESSON_TO_RULE[lessonId] ?: lessonId
  }
}
