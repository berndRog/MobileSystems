package de.rogallab.mobile.ui.people.list

sealed interface PeopleEffect {

   data class ShowMessage(val message: String) : PeopleEffect
   data class ShowError(val message: String) : PeopleEffect

   // Vor dem Löschen einer vorhandenen Person eine Bestätigungs-Snackbar anfordern.
   data class ConfirmRemove(
      val message: String,
      val actionLabel: String,
      val personId: String,
   ) : PeopleEffect

   data class NavigateTo(val personId: String? = null) : PeopleEffect
}
