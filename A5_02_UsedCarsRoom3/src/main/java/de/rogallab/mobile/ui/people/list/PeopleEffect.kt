package de.rogallab.mobile.ui.people.list

sealed interface PeopleEffect {

   data class ShowMessage(val message: String) : PeopleEffect

   data class ShowError(val message: String) : PeopleEffect

   // Dieser Effect fragt nur nach. Er löscht noch nichts.
   data class ConfirmRemove(
      val message: String,
      val actionLabel: String,
      val personId: String,
   ) : PeopleEffect

   // Ohne personId öffnet sich ein leeres Formular.
   data class NavigateTo(
      val personId: String? = null,
   ) : PeopleEffect
}

/*
 * Didaktik
 * Ein Effect beschreibt ein einmaliges Ereignis für die UI. Das ViewModel
 * sagt, was geschehen soll. Wie das aussieht, entscheiden Adapter und
 * AppNavigation.
 *
 * ConfirmRemove zeigt diesen Ablauf besonders gut. Der Effect liefert Text
 * und ID für die Snackbar. Erst deren Aktion sendet einen Intent zurück.
 * Verschwindet die Snackbar von selbst, bleibt die Person erhalten.
 *
 * Lernziele
 * - Sie können eine Rückfrage als Effect und die Antwort als Intent umsetzen.
 */
