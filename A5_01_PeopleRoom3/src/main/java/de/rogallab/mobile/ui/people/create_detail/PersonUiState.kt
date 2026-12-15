package de.rogallab.mobile.ui.people.create_detail

import androidx.compose.runtime.Immutable

/**
 * Hält Formular und Ablaufzustand für die Darstellung. Beim Schließen
 * bleiben Ladeanzeige und Fehler aus dem vorherigen Modus lesbar.
 */
@Immutable
data class PersonUiState(
   val form: PersonForm = PersonForm(),
   val isNew: Boolean = true,
   val mode: EditorMode = EditorMode.Ready,
) {
   private val displayMode: EditorMode
      get() = when (mode) {
         is EditorMode.Closing -> mode.from
         else -> mode
      }

   val isLoading: Boolean
      get() = displayMode == EditorMode.Loading

   val isSaving: Boolean
      get() = mode == EditorMode.Saving

   val isEditingImages: Boolean
      get() = mode == EditorMode.EditingImage

   val loadFailure: PersonLoadFailure?
      get() = (displayMode as? EditorMode.LoadFailed)?.failure

   val isClosing: Boolean
      get() = mode is EditorMode.Closing
}

/*
 * Didaktik und Lernziele
 *
 * UiState speichert den Ablaufzustand an einer Stelle. Compose liest die
 * abgeleiteten Properties und kann das Formular, Loading oder einen Ladefehler
 * auch nach akzeptiertem Abschluss weiterhin anzeigen. Einmalige Meldungen
 * und Navigation werden weiterhin über PersonEffect transportiert.
 */
