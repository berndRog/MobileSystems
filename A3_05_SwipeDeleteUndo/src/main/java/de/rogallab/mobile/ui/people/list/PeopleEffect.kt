package de.rogallab.mobile.ui.people.list

sealed interface PeopleEffect {

   data class ShowMessage(val message: String) : PeopleEffect
   data class ShowError(val message: String) : PeopleEffect

   // Die Person bleibt bis zum Ende der Snackbar in der Datenbank.
   data class ShowUndo(
      val message: String,
      val actionLabel: String,
      val personId: String,
   ) : PeopleEffect

   data class NavigateTo(val personId: String? = null) : PeopleEffect
}
