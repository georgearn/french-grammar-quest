package com.example.core.data.gemini

import com.example.core.model.GenerationFormat
import com.example.core.model.GenerationRequest

/** The French instructions behind each kind of creation, shared by the cloud and on-device writers. */
internal object GenerationPrompts {

  /** Opening line of every podcast: the first speaker says it, word for word. */
  fun podcastOpening(theme: String) =
    "Bienvenue dans ce nouvel épisode de French Grammar Quest, aujourd'hui, nous allons parler de $theme"

  fun build(request: GenerationRequest, onDevice: Boolean = false): String {
    val level = request.level
    val theme = request.theme
    val a = request.voices.first.name
    val b = request.voices.second.name

    return tidy(when (request.format) {
      GenerationFormat.TEXT -> {
        // The on-device model has a much smaller context and output budget: ask for less.
        val length = if (onDevice) "350 à 450 mots, l'équivalent d'une demi-page" else "550 à 700 mots, l'équivalent d'une page"
        """
        Tu es un rédacteur de FLE (français langue étrangère).
        Écris un texte développé ($length), en français, calibré pour le niveau CECRL $level.
        Sujet du texte : "$theme". Tout le texte parle de ce sujet, et de rien d'autre.
        ${structures(request)}
        Style : naturel, jamais artificiel ; adapte le vocabulaire au niveau $level.
        Format de sortie : uniquement le texte, sans titre, sans notes, sans ligne "---", sans introduction ni conclusion méta.
        """.trimIndent()
      }

      GenerationFormat.PODCAST_SCRIPT -> """
        Tu es scénariste d'un podcast de FLE (français langue étrangère) intitulé « French Grammar Quest ».
        Écris le script d'un épisode à deux voix ($a et $b) d'environ 950 à 1100 mots
        (soit environ 7 à 8 minutes à l'oral), en français, calibré pour le niveau CECRL $level.
        Sujet de l'épisode : "$theme". Tout l'épisode parle de ce sujet, et de rien d'autre.
        Ouverture obligatoire : la toute première réplique, dite par $a, commence mot pour mot par
        « ${podcastOpening("…")} » ; remplace « … » par le sujet, reformulé correctement
        (« de la cuisine », « du travail », « d'un voyage »). $b enchaîne ensuite naturellement.
        ${structures(request)}
        Format de sortie :
        - Indique le nom du locuteur avant chaque réplique (ex. "$a :", "$b :").
        - Ton conversationnel, quelques hésitations naturelles, mais sans argot excessif si le niveau est bas.
        - Uniquement le script : pas de titre, pas de notes, pas de ligne "---", pas de méta-commentaire.
      """.trimIndent()

      GenerationFormat.OVERVIEW -> """
        Tu es narrateur d'un récit audio de FLE (français langue étrangère), lu à une seule voix.
        Écris le texte d'un récit parlé d'environ 550 à 650 mots
        (soit environ 4 à 5 minutes à l'oral), en français, calibré pour le niveau CECRL $level.
        Sujet du récit : "$theme". Tout le récit parle de ce sujet, et de rien d'autre.
        ${structures(request)}
        Il n'y a qu'un seul auditeur : entre directement dans le sujet, dès la première phrase.
        Interdit : toute formule d'accueil ou d'adieu (bonjour, bonsoir, salut, bienvenue, au revoir),
        toute adresse à un groupe (« à tous », « toutes et tous », « chers auditeurs », « mesdames et messieurs »),
        toute présentation de toi-même ou de l'émission.
        Format de sortie :
        - Uniquement du texte à dire à voix haute, en paragraphes courts : ni titre, ni liste, ni balise,
          ni nom de locuteur, ni indication scénique, ni ligne "---".
        - Écris tout en toutes lettres et sans symboles (pas de flèches, pas de parenthèses explicatives).
        Réponds uniquement avec ce texte, sans introduction ni conclusion méta.
      """.trimIndent()
    })
  }

  /** Removes the indentation interpolated blocks leave behind, and any blank line. */
  private fun tidy(prompt: String): String =
    prompt.lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n")

  /**
   * The grammar brief. The structures are tools for writing about the subject: the model must
   * use them, several times and naturally, without ever naming, explaining or commenting them.
   */
  private fun structures(request: GenerationRequest): String {
    val points = request.grammarPoints.filter { it.isNotBlank() }
    if (points.isEmpty()) return ""
    val list = if (points.size == 1) "\"${points.first()}\"" else points.joinToString("") { "\n  - $it" }
    val intro = if (points.size == 1) "Structure grammaticale à employer" else "Structures grammaticales à employer toutes, mêlées dans le même texte"
    return """
      |$intro : $list
      |Elles servent uniquement à écrire sur le sujet : emploie-les plusieurs fois chacune, de façon naturelle et variée,
      |mais ne parle jamais de grammaire (ni règle, ni conjugaison, ni temps, ni exemple de langue) :
      |la grammaire doit rester invisible.
    """.trimMargin()
  }
}
