package de.rogallab.mobile.ui.people.list

sealed interface PeopleIntent {
   // Der Adapter sendet Read, sobald die Liste aktiv wird.
   data object Read : PeopleIntent
   data object Create : PeopleIntent
   data class Detail(val personId: String) : PeopleIntent

   // RequestRemove fragt nur nach. Erst ConfirmRemove löscht die Person.
   data class RequestRemove(val personId: String) : PeopleIntent

   data class ConfirmRemove(val personId: String) : PeopleIntent
   data object RetryLoad : PeopleIntent
}
