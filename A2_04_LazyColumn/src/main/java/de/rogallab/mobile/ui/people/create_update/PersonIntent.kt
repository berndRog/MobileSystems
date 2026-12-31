package de.rogallab.mobile.ui.people.create_update

// jede Benutzeraktion als Intent; einziger Eingang ins ViewModel
sealed interface PersonIntent {
   data class FirstNameChange(val firstName: String) : PersonIntent
   data class LastNameChange(val lastName: String) : PersonIntent
   data object Save : PersonIntent
   data object Cancel : PersonIntent
}