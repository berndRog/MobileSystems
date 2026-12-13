package de.rogallab.mobile.ui.people.list

/** Listenaktionen übergeben IDs; Laden, Bestätigung und Persistenz bleiben im ViewModel. */
sealed interface PeopleIntent {
   data object Create : PeopleIntent
   data class Detail(val personId: String) : PeopleIntent

   // Löschen einer vorhandenen Person anfordern; das Repository bleibt zunächst unverändert.
   data class RequestRemove(val personId: String) : PeopleIntent

   // Eine zuvor angeforderte Löschung bestätigen und die Repository-Operation starten.
   data class ConfirmRemove(val personId: String) : PeopleIntent
   // Nach persistentem Fehler die Beobachtung ohne überlappende Collector neu starten.
   data object RetryLoad : PeopleIntent
}
