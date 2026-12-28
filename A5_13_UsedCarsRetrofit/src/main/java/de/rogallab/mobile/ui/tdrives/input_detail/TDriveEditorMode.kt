package de.rogallab.mobile.ui.tdrives.input_detail

sealed interface TDriveEditorMode {
   data object Loading : TDriveEditorMode
   data class LoadFailed(val failure: TDriveLoadFailure) : TDriveEditorMode
   data object Ready : TDriveEditorMode
   data object Saving : TDriveEditorMode

   // Welche Intents in diesem Zustand gelten.
   fun allows(intent: TDriveIntent): Boolean = when (intent) {
      TDriveIntent.Cancel -> this != Saving
      TDriveIntent.RetryLoad -> this is LoadFailed && failure is TDriveLoadFailure.Failed
      TDriveIntent.RetryPeople, TDriveIntent.RetryCars -> true
      else -> this == Ready
   }
}

/*
 * Didaktik
 * Ein Editor durchläuft wenige, klar getrennte Zustände. Mehrere Flags wie
 * isLoading und isSaving könnten das auch beschreiben. Sie erlauben aber auch
 * sinnlose Kombinationen. Der Editor könnte dann gleichzeitig laden und
 * speichern.
 *
 * TDriveEditorMode ist ein sealed interface. Loading, Ready und Saving
 * sind data objects. LoadFailed ist eine data class und trägt den Ladefehler.
 * Jeder Editor hat einen eigenen Modus mit seinem eigenen Fehlertyp.
 *
 * Der Screen wählt mit when die Darstellung. allows legt fest, welche
 * Intents in einem Zustand gelten. Die Regel steht damit beim Zustand. Ein
 * Unit-Test prüft sie ohne ViewModel.
 *
 * RetryLoad gilt nur bei Failed. Bei NotFound hilft ein neuer Versuch
 * nicht. Das ViewModel prüft Ladefehler der Auswahllisten separat.
 *
 * Einen Modus für das Schließen gibt es nicht. Der Screen zeigt bis zum
 * Ende der Animation den letzten Modus. Weitere Intents sperrt das
 * ViewModel mit isFinished.
 *
 * Lernziele
 * - Sie können den Ablauf eines Editors als Zustandsautomat beschreiben.
 * - Sie können begründen, warum hier ein sealed interface besser passt als
 *   eine Enum.
 */
