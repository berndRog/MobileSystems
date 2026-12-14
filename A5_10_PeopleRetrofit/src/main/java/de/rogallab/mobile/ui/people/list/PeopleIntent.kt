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
 * Read und RetryLoad verwenden dieselbe Leseoperation. CancelRead beendet sie,
 * wenn der Adapter seine aktive Destination verlässt. RequestRemove fordert
 * eine Bestätigung an. Erst ConfirmRemove stößt die Löschung an.
 */
