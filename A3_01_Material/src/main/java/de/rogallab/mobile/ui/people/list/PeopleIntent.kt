package de.rogallab.mobile.ui.people.list

sealed interface PeopleIntent {
   // Create und Update haben ohne Navigation noch keine Wirkung.
   // Remove löscht sofort und ohne Rückfrage.
   data object Create : PeopleIntent
   data class Update(val personId: String) : PeopleIntent
   data class Remove(val personId: String) : PeopleIntent
   data object RetryLoad : PeopleIntent
}
