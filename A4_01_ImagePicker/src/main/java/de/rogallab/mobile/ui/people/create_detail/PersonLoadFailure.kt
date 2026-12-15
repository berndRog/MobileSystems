package de.rogallab.mobile.ui.people.create_detail

/**
 * Hält den Ladefehler samt lokalisiertem Text für die Darstellung im Editor.
 * Bei NotFound kann der Benutzer den Editor verlassen.
 * Failed erlaubt Retry mit derselben ID.
 */
sealed interface PersonLoadFailure {
   val message: String

   data class NotFound(override val message: String) : PersonLoadFailure
   data class Failed(override val message: String) : PersonLoadFailure
}