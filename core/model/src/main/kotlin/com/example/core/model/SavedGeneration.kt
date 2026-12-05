package com.example.core.model

/** A generated text or podcast the learner kept. */
data class SavedGeneration(
  val id: Long,
  val format: GenerationFormat,
  val level: String,
  val grammarPointTitle: String,
  val theme: String,
  val text: String,
  /** WAV file in app storage, only for saved podcasts with synthesized audio. */
  val audioPath: String?,
  val createdTimestamp: Long
)
