package de.rogallab.mobile.ui.people.create_update

// Die zwei Arten, wie das Laden einer Person scheitern kann.
sealed interface PersonLoadFailure {
   // Text für den Screen, schon übersetzt.
   val message: String

   // Der Server kennt die ID nicht, etwa weil die Person gelöscht wurde.
   data class NotFound(override val message: String) : PersonLoadFailure
   // Die Anfrage ist gescheitert, etwa durch einen Netzwerkfehler.
   data class Failed(override val message: String) : PersonLoadFailure
}

/*
 * Didaktik
 * Beim Update lädt der Editor eine vorhandene Person. Dabei kann zweierlei
 * schiefgehen: Die Person existiert nicht mehr, oder das Lesen selbst
 * scheitert.
 * Bei Failed bietet der Screen Retry an. Bei NotFound hilft ein neuer
 * Versuch nicht, der Button schließt deshalb den Editor.
 *
 * Ein sealed interface legt fest, dass es genau diese Fälle gibt. Ein when
 * über PersonLoadFailure muss jeden Fall behandeln, das prüft der Compiler.
 * Beide Fälle tragen eine message. Der Screen braucht deshalb kein when, um
 * den Text anzuzeigen.
 *
 * Der Fehler steckt im Modus PersonEditorMode.LoadFailed des PersonUiState.
 *
 * Lernziele
 * - Sie können die beiden Ladefehler unterscheiden.
 * - Sie können erklären, wozu ein sealed interface hier dient.
 */
