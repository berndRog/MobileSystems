package de.rogallab.mobile.ui.people.create_detail

/**
 * Beschreibt den exklusiven Ablaufzustand des Person-Editors.
 * Beim Schließen bleibt der letzte darstellbare Modus erhalten.
 */
sealed interface EditorMode {

   sealed interface Closable : EditorMode

   data object Loading : Closable

   data class LoadFailed(
      val failure: PersonLoadFailure,
   ) : Closable

   data object Ready : Closable

   data object EditingImage : EditorMode
   data object Saving : EditorMode

   data class Closing(
      val from: Closable,
   ) : EditorMode
}
