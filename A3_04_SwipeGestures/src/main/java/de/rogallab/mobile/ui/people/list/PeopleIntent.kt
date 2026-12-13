package de.rogallab.mobile.ui.people.list

sealed interface PeopleIntent {
   data object Create : PeopleIntent
   data class Detail(val personId: String) : PeopleIntent

   // Löschen einer vorhandenen Person anfordern; das Repository bleibt zunächst unverändert.
   data class RequestRemove(val personId: String) : PeopleIntent
   // Eine zuvor angeforderte Löschung bestätigen und die Repository-Operation starten.
   data class ConfirmRemove(val personId: String) : PeopleIntent

   // RetryLoad startet einen neuen Ladevorgang.
   data object RetryLoad : PeopleIntent
}
