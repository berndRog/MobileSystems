package de.rogallab.mobile.ui.people.list

sealed interface PeopleEffect {

   data class ShowMessage(val message: String) : PeopleEffect
   data class ShowError(val message: String) : PeopleEffect

   // Die Person ist nur ausgeblendet. In Room steht sie noch.
   data class ShowUndo(
      val message: String,
      val actionLabel: String,
      val personId: String,
   ) : PeopleEffect

   // Ohne personId öffnet sich ein leeres Formular.
   data class NavigateTo(val personId: String? = null) : PeopleEffect
}

/*
 * Didaktik
 * Ein Effect beschreibt ein einmaliges Ereignis für die UI. Das ViewModel sagt,
 * was geschehen soll. Wie das aussieht, entscheiden Adapter und AppNavigation.
 *
 * ShowUndo hat zwei mögliche Antworten. Tippt der Nutzer auf Rückgängig, kommt
 * der Intent UndoRemove zurück. Verschwindet die Snackbar ohne Undo, kommt
 * CommitRemove. In A3_04 war es umgekehrt: Dort löscht erst die Aktion der
 * Snackbar.
 *
 * Lernziele
 * - Sie können eine Meldung mit zwei möglichen Antworten als Effect
 *   modellieren.
 */
