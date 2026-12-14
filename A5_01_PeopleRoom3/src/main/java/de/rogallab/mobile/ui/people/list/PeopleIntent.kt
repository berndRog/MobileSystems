package de.rogallab.mobile.ui.people.list

/**
 * Beschreibt Listenaktionen. Das ViewModel koordiniert Laden,
 * Bestätigung und Persistenz.
 */
sealed interface PeopleIntent {
   data object Create : PeopleIntent
   data class Detail(val personId: String) : PeopleIntent

   // Fordert die Bestätigung einer Löschung an.
   data class RequestRemove(val personId: String) : PeopleIntent

   // Bestätigt die Löschanforderung und stößt den Löschvorgang an.
   data class ConfirmRemove(val personId: String) : PeopleIntent
   // Startet die Beobachtung nach einem Ladefehler erneut.
   data object RetryLoad : PeopleIntent
}
