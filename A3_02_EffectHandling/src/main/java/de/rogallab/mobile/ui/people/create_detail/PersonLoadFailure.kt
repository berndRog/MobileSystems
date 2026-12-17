package de.rogallab.mobile.ui.people.create_detail

// NotFound: Room kennt die ID nicht. Failed: Das Lesen ist gescheitert. Der
// Screen zeigt in beiden Fällen die Meldung und den Button für Retry.
sealed interface PersonLoadFailure {
   val message: String

   data class NotFound(override val message: String) : PersonLoadFailure
   data class Failed(override val message: String) : PersonLoadFailure
}
