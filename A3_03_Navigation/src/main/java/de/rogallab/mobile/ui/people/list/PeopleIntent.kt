package de.rogallab.mobile.ui.people.list

sealed interface PeopleIntent {
   data object Create : PeopleIntent
   data class Detail(val personId: String) : PeopleIntent
   // Remove löscht sofort und ohne Rückfrage.
   data class Remove(val personId: String) : PeopleIntent
   data object RetryLoad : PeopleIntent
}
