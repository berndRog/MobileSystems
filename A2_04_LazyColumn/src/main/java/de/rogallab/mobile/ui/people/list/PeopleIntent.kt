package de.rogallab.mobile.ui.people.list

import de.rogallab.mobile.domain.entities.Person

sealed interface PeopleIntent {
   // Create und Detail haben ohne Navigation noch keine Wirkung.
   // Remove löscht sofort und ohne Rückfrage.
   data object Create : PeopleIntent
   data class Detail(val person: Person) : PeopleIntent
   data class Remove(val person: Person) : PeopleIntent
}