package de.rogallab.mobile.ui.people.create_detail

sealed interface PersonEffect {

   // Eine kurze Meldung verschwindet von selbst.
   data class ShowMessage(val message: String) : PersonEffect

   // Eine Fehlermeldung bleibt länger und lässt sich schließen.
   data class ShowError(val message: String) : PersonEffect

}

/*
 * Didaktik
 * Ein Effect beschreibt ein einmaliges Ereignis für die UI. „Gespeichert“ soll
 * genau einmal erscheinen. Stünde der Text im UiState, käme er nach einer
 * Drehung des Geräts noch einmal.
 *
 * Das ViewModel sagt, was geschehen soll. Wie es aussieht, entscheidet die UI.
 * Hier zeigt sie eine Snackbar.
 *
 * Das sealed interface zählt alle Effects auf. Der Adapter behandelt sie mit
 * when. Fehlt ein Fall, meldet das der Compiler.
 *
 * Lernziele
 * - Sie können einmalige Ereignisse als Effects modellieren.
 * - Sie können Effects vom UiState abgrenzen.
 */
