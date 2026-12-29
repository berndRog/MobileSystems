package de.rogallab.mobile.ui.people.list

sealed interface PeopleIntent {
   data object Create : PeopleIntent
   data class Update(val personId: String) : PeopleIntent

   // RequestRemove fragt nur nach. Erst ConfirmRemove löscht die Person.
   data class RequestRemove(val personId: String) : PeopleIntent

   data class ConfirmRemove(val personId: String) : PeopleIntent
   data object RetryLoad : PeopleIntent
   data object Read : PeopleIntent
}
