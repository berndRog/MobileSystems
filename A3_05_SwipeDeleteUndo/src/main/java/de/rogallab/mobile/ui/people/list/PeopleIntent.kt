package de.rogallab.mobile.ui.people.list

import de.rogallab.mobile.domain.entities.Person

sealed interface PeopleIntent {
   data object Create : PeopleIntent
   data class Detail(val personId: String) : PeopleIntent

   // Person nur aus der sichtbaren Liste entfernen und das Undo-Zeitfenster starten.
   data class Remove(val person: Person) : PeopleIntent

   // Eine visuell entfernte Person bei noch gültiger Undo-Action wiederherstellen.
   data class UndoRemove(val personId: String) : PeopleIntent

   // Bestätigen, dass die UI das wiederhergestellte Element sichtbar gemacht hat.
   data object RestoreHandled : PeopleIntent

   // Erst nach ungenutzter Undo-Action die Löschung persistieren.
   data class CommitRemove(val personId: String) : PeopleIntent
   data object RetryLoad : PeopleIntent
}
