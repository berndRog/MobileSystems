package de.rogallab.mobile.ui.people.list

sealed interface PeopleEffect {

   // Eine kurze Informationsmeldung in der UI anzeigen.
   data class ShowMessage(val message: String) : PeopleEffect

   // Eine Fehlermeldung anzeigen, die bestätigt werden muss.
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
