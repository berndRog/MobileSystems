package de.rogallab.mobile.shared.ui.navigation

// Eine Pop-Animation wählen; dieser Wert führt weder Save noch Cancel aus.
enum class PopReason {
   SAVE,
   CANCEL,
}

/*
 * Didaktik und Lernziele
 *
 * PopReason beschreibt die Rückwärtsanimation nach fachlichem Closing.
 * SAVE und CANCEL führen selbst keine fachlichen Operationen aus.
 */
