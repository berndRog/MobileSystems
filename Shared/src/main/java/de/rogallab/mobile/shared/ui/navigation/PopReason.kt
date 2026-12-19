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
 * Didaktik
 * Speichern und Verwerfen sind Aufgaben des Features. Die Navigation kennt
 * nur den Grund für den Rücksprung. Der PopReason sagt dem NavDisplay,
 * welche Animation passt.
 *
 * Lernziele
 * - Sie können fachliches Ergebnis und Animation voneinander trennen.
 */
