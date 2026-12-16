package com.example.core.model

/** Lets tests in other modules count the hand-authored rules, which [GrammarRuleRepository] keeps internal. */
object GrammarRuleRepositoryAccess {
  fun authored(): List<StructuredRule> = GrammarRuleRepository.getAllRules()
}
