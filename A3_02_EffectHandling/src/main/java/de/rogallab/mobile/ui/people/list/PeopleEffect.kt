package de.rogallab.mobile.ui.people.list

sealed interface PeopleEffect {
   data class ShowMessage(val message: String) : PeopleEffect
   data class ShowError(val message: String) : PeopleEffect
}

/*
 * Didaktik
 * Jedes Feature hat eigene Effects. Die Namen gleichen denen im Editor, die
 * Typen sind aber verschieden. So kann keine Meldung beim falschen Adapter
 * landen.
 *
 * Lernziele
 * - Sie können Effects je Feature in einem sealed interface festlegen.
 */
