package de.rogallab.mobile.ui.people.create_detail

/**
 * Dauerhafte Detail-Ladeergebnisse mit bereits lokalisiertem Anzeigetext.
 * NotFound bietet das Verlassen des Editors an; Failed bietet Retry für dieselbe Personen-ID.
 */
sealed interface PersonLoadFailure {
   val message: String

   data class NotFound(override val message: String) : PersonLoadFailure
   data class Failed(override val message: String) : PersonLoadFailure
}