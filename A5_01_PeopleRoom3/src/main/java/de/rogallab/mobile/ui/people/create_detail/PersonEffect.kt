package de.rogallab.mobile.ui.people.create_detail

sealed interface PersonEffect {
   data class ShowError(val message: String) : PersonEffect
   data class Saved(val fullName: String) : PersonEffect
   data object Cancelled : PersonEffect
}
