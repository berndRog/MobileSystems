package de.rogallab.mobile.ui.people.list

sealed interface PeopleIntent {
   data object Read : PeopleIntent
   data object CancelRead : PeopleIntent
   data object RetryLoad : PeopleIntent
   data object Create : PeopleIntent
   data class Detail(val personId: String) : PeopleIntent
   data class RequestRemove(val personId: String) : PeopleIntent
   data class ConfirmRemove(val personId: String) : PeopleIntent
}

/*
 * Didaktik und Lernziele
 *
 * Aktivierung und Retry verwenden dieselbe Leseoperation.
 * Eine Löschanforderung bleibt von ihrer Bestätigung getrennt.
 */
