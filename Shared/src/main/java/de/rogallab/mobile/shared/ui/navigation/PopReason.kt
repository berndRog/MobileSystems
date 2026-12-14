package de.rogallab.mobile.shared.ui.navigation

/**
 * Wählt die Übergangsvariante für einen Pop.
 * [SAVE] steht für die von der Anwendung gemeldete Rückkehr nach dem Speichern.
 * [CANCEL] wird auch für System Back verwendet.
 */
enum class PopReason {
   SAVE,
   CANCEL,
}

/*
 * Didaktik und Lernziele
 *
 * Fachliches Speichern und Verwerfen sind Aufgaben des Features. Der PopReason
 * übermittelt dem NavDisplay die passende Rückwärtsanimation.
 */
