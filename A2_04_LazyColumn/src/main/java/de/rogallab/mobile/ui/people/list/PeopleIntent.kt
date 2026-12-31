package de.rogallab.mobile.ui.people.list


sealed interface PeopleIntent {
   // Create/Update ohne Navigation noch wirkungslos; Remove löscht sofort
   data object Create : PeopleIntent
   data class Update(val personId: String) : PeopleIntent
   data class Remove(val personId: String) : PeopleIntent
}