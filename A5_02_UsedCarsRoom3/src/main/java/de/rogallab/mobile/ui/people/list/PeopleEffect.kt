package de.rogallab.mobile.ui.people.list

sealed interface PeopleEffect {

   // Fordert eine kurze Informationsmeldung an.
   data class ShowMessage(val message: String) : PeopleEffect

   // Fordert eine Fehlermeldung als Snackbar an.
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
