package de.rogallab.mobile.ui.people.list

sealed interface PeopleIntent {
   data object Create : PeopleIntent
   data class Detail(val personId: String) : PeopleIntent
   data class Remove(val personId: String) : PeopleIntent
   data object RetryLoad : PeopleIntent
}
