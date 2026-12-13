package de.rogallab.mobile.ui.people.list

/**
 * Transient UI requests, collected by the adapter and forwarded to host callbacks.
 * Emission requests handling; it does not acknowledge that the UI has completed it.
 */
sealed interface PeopleEffect {

   // Shows a short informational message in the UI.
   data class ShowMessage(val message: String) : PeopleEffect

   // Requests a timed error Snackbar that the user may dismiss early.
   data class ShowError(val message: String) : PeopleEffect

   // Requests a confirmation Snackbar before deleting an existing person.
   data class ConfirmRemove(
      val message: String,
      val actionLabel: String,
      val personId: String,
   ) : PeopleEffect

   // Opens the person destination. A null id represents create mode.
   data class NavigateTo(
      val personId: String? = null,
   ) : PeopleEffect
}

/*
 * Didaktik und Lernziele
 *
 * ConfirmRemove transportiert Text, Action-Label und ID zur Action-Snackbar.
 * Erst deren bestätigte Aktion sendet PeopleIntent.ConfirmRemove zurück.
 * Ein Ablauf oder Verwerfen der Snackbar löscht keinen Datensatz.
 */
