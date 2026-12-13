package de.rogallab.mobile.ui.people.list

sealed interface PeopleEffect {

   data class ShowMessage(val message: String) : PeopleEffect
   data class ShowError(val message: String) : PeopleEffect

   // Eine Action-Snackbar für eine Person anfordern, die aktuell nur
   // im sichtbaren UI-State verborgen ist. Das Ergebnis bestimmt Undo oder CommitRemove.
   data class ShowUndo(
      val message: String,
      val actionLabel: String,
      val personId: String,
   ) : PeopleEffect

   data class NavigateTo(val personId: String? = null) : PeopleEffect
}
