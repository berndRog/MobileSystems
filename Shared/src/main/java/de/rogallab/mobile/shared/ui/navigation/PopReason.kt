package de.rogallab.mobile.shared.ui.navigation

// Choose a pop animation; this value does not execute Save or Cancel.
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
