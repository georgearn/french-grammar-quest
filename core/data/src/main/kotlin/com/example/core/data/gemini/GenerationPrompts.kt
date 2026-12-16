package com.example.core.data.gemini

import com.example.core.model.GenerationFormat
import com.example.core.model.GenerationRequest

/** The French instructions behind each kind of creation, shared by the cloud and on-device writers. */
internal object GenerationPrompts {

  fun build(request: GenerationRequest, onDevice: Boolean = false): String {
    val (level, grammarPoint, theme) = Triple(request.level, request.grammarPointTitle, request.theme)
    val a = request.voices.first.name
    val b = request.voices.second.name

    return when (request.format) {
      GenerationFormat.TEXT -> {
        // The on-device model has a much smaller context and output budget: ask for less.
        val length = if (onDevice) "350 à 450 mots, l'équivalent d'une demi-page" else "550 à 700 mots, l'équivalent d'une page"
        """
        Tu es un rédacteur pédagogique de FLE (français langue étrangère).
        Écris un texte développé ($length), en français, calibré pour le niveau CECRL $level.
        Thème imposé : "$theme".
        Contrainte grammaticale : le texte doit illustrer naturellement, à plusieurs reprises, la règle suivante : "$grammarPoint".
        Style : naturel, jamais artificiel ; adapte le vocabulaire au niveau $level.
        Structure de la réponse :
        1. Le texte en français.
        2. Une ligne "---".
        3. 3 à 5 puces indiquant où et comment la règle "$grammarPoint" apparaît dans le texte (citer la phrase exacte).
        Réponds uniquement avec ce contenu, sans introduction ni conclusion méta.
        """.trimIndent()
      }

      GenerationFormat.PODCAST_SCRIPT -> """
        Tu es scénariste pour un podcast pédagogique de FLE (français langue étrangère).
        Écris le script d'un podcast à deux voix ($a et $b) d'environ 950 à 1100 mots
        (soit environ 7 à 8 minutes à l'oral), en français, calibré pour le niveau CECRL $level.
        Thème imposé : "$theme".
        Contrainte grammaticale : les deux voix doivent employer plusieurs fois, de façon naturelle
        et variée, la règle suivante : "$grammarPoint".
        Format de sortie :
        - Indique le nom du locuteur avant chaque réplique (ex. "$a :", "$b :").
        - Ton conversationnel, quelques hésitations naturelles, mais sans argot excessif si le niveau est bas.
        - Termine par une ligne "---" suivie de 3 puces expliquant où la règle grammaticale apparaît.
        Réponds uniquement avec ce script, sans introduction ni conclusion méta.
      """.trimIndent()

      GenerationFormat.OVERVIEW -> """
        Tu es narrateur d'un « aperçu audio » pédagogique de FLE (français langue étrangère).
        Écris le texte d'un aperçu parlé à une seule voix, d'environ 550 à 650 mots
        (soit environ 4 à 5 minutes à l'oral), en français, calibré pour le niveau CECRL $level.
        Sujet : la règle « $grammarPoint », illustrée avec des exemples tirés du thème « $theme ».
        Déroulé : une courte accroche ; la règle expliquée simplement, avec des exemples dits à voix haute ;
        les deux ou trois pièges fréquents ; un mini-récapitulatif en une phrase.
        Format de sortie :
        - Uniquement du texte à dire à voix haute, en paragraphes courts : ni titre, ni liste, ni balise,
          ni nom de locuteur, ni indication scénique.
        - Écris les exemples en toutes lettres et sans symboles (pas de flèches, pas de parenthèses explicatives).
        - Termine par une ligne "---" suivie de 3 puces résumant la règle (ces puces ne seront pas lues).
        Réponds uniquement avec ce texte, sans introduction ni conclusion méta.
      """.trimIndent()
    }
  }
}
