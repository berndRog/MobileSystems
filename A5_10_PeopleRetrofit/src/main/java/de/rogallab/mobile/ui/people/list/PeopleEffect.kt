package de.rogallab.mobile.ui.people.list

/**
 * Flüchtige UI-Anforderungen, die der Adapter sammelt und an Host-Callbacks weitergibt
 * Eine Emission fordert Verarbeitung an; sie bestätigt nicht deren Abschluss in der UI.
 */
sealed interface PeopleEffect {

   // Eine kurze Informationsmeldung in der UI anzeigen.
   data class ShowMessage(val message: String) : PeopleEffect

   // Eine zeitlich begrenzte Fehler-Snackbar anfordern, die früher geschlossen werden kann.
   data class ShowError(val message: String) : PeopleEffect

   // Vor dem Löschen einer vorhandenen Person eine Bestätigungs-Snackbar anfordern.
   data class ConfirmRemove(
      val message: String,
      val actionLabel: String,
      val personId: String,
   ) : PeopleEffect

   // Personen-Destination öffnen; eine null-ID kennzeichnet den Anlegemodus.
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
