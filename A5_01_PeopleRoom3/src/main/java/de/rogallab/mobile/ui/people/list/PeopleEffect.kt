package de.rogallab.mobile.ui.people.list

/**
 * Einmalige UI-Anforderungen, die der Adapter sammelt und an den Host
 * weitergibt. Der Versand bestätigt noch keine Verarbeitung
 * oder sichtbare Anzeige.
 */
sealed interface PeopleEffect {

   // Fordert eine kurze Informationsmeldung an.
   data class ShowMessage(val message: String) : PeopleEffect

   // Fordert eine Fehlermeldung an, die der Benutzer vorzeitig schließen kann.
   data class ShowError(val message: String) : PeopleEffect

   // Fordert eine Löschbestätigung über eine Snackbar mit Aktion an.
   data class ConfirmRemove(
      val message: String,
      val actionLabel: String,
      val personId: String,
   ) : PeopleEffect

   // Fordert die Navigation zum Personenformular an.
   // Ohne ID öffnet es sich zum Anlegen.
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
