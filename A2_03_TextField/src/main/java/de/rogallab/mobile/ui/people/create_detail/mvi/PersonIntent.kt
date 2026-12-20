package de.rogallab.mobile.ui.people.create_detail.mvi

// Jede Benutzeraktion wird zu einem Intent. Das ViewModel erhält nur diese
// Objekte.
sealed interface PersonIntent {
   data class FirstNameChange(val firstName: String) : PersonIntent
   data class LastNameChange(val lastName: String) : PersonIntent
   data object Save : PersonIntent
   data object Cancel : PersonIntent
}