package de.rogallab.mobile.ui.people.create_update

sealed interface PersonIntent {
   data class FirstNameChange(val firstName: String) : PersonIntent
   data class LastNameChange(val lastName: String) : PersonIntent
   data class EmailChange(val email: String) : PersonIntent
   data class PhoneChange(val phone: String) : PersonIntent
   data object Save : PersonIntent
   data object Cancel : PersonIntent
   data object RetryLoad : PersonIntent
}
