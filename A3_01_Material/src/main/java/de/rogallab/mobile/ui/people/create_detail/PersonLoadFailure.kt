package de.rogallab.mobile.ui.people.create_detail

// Die zwei Arten, wie das Laden einer Person scheitern kann.
sealed interface PersonLoadFailure {
   // Text für den Screen, schon übersetzt.
   val message: String

   // DB kennt die ID nicht, z. B. weil die Person inzwischen gelöscht wurde.
   data class NotFound(override val message: String) : PersonLoadFailure
   // Das Lesen ist gescheitert, z. B. durch einen Datenbankfehler.
   data class Failed(override val message: String) : PersonLoadFailure
}

/*
 * Didaktik
 * Beim Update lädt der Editor eine vorhandene Person. Dabei kann zweierlei
 * schiefgehen: Die Person existiert nicht mehr, oder das Lesen selbst
 * scheitert. Der Screen zeigt in beiden Fällen die Meldung und den Button
 * für Retry.
 *
 * Ein sealed interface legt fest, dass es genau diese Fälle gibt. Ein when
 * über PersonLoadFailure muss jeden Fall behandeln, das prüft der Compiler.
 * Beide Fälle tragen eine message. Der Screen braucht deshalb kein when, um
 * den Text anzuzeigen.
 *
 * Der Fehler steht im PersonUiState und kommt nicht als Effect. Er ersetzt das
 * Formular und bleibt sichtbar, bis der Nutzer reagiert.
 *
 * Lernziele
 * - Sie können die beiden Ladefehler unterscheiden.
 * - Sie können erklären, wozu ein sealed interface hier dient.
 */
