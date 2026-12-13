package de.rogallab.mobile.ui.people.create_detail

/**
 * Persistent detail-load outcomes with already localized presentation text.
 * NotFound offers leaving the editor; Failed offers retrying the same person id.
 */
sealed interface PersonLoadFailure {
   val message: String

   data class NotFound(override val message: String) : PersonLoadFailure
   data class Failed(override val message: String) : PersonLoadFailure
}