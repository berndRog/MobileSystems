package de.rogallab.mobile.ui.people.list

sealed interface PeopleIntent {
   data object Create : PeopleIntent
   data class Detail(val personId: String) : PeopleIntent
   // Remove blendet die Person nur aus. Erst CommitRemove löscht sie.
   data class Remove(val personId: String) : PeopleIntent
   data class UndoRemove(val personId: String) : PeopleIntent
   data class CommitRemove(val personId: String) : PeopleIntent
   // Der Screen meldet: Die Person ist wieder sichtbar.
   data object RestoreHandled : PeopleIntent
   data object RetryLoad : PeopleIntent
}
