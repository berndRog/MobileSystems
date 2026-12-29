package de.rogallab.mobile.ui.tdrives.create_update

sealed interface TDriveEditorMode {
   data object Loading : TDriveEditorMode
   data class LoadFailed(val failure: TDriveLoadFailure) : TDriveEditorMode
   data object Ready : TDriveEditorMode
   data object Saving : TDriveEditorMode

   // Prüft, ob ein Intent im aktuellen Zustand erlaubt ist.
   fun allows(intent: TDriveIntent): Boolean = when (intent) {
      // Abbrechen: in jedem Zustand außer beim Speichern.
      TDriveIntent.Cancel -> this != Saving
      // Erneut laden: nur nach einem Lesefehler, nicht bei NotFound.
      TDriveIntent.RetryLoad -> this is LoadFailed && failure is TDriveLoadFailure.Failed
      // Fahrer- und Autoliste laden unabhängig vom Modus. Ob es einen
      // Fehler gibt, prüft das ViewModel.
      TDriveIntent.RetryPeople, TDriveIntent.RetryCars -> true
      // Alle anderen Intents: nur im Zustand Ready.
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
 * Jeder Editor hat einen eigenen Modus. Hier trägt LoadFailed einen
 * TDriveLoadFailure. Ein gemeinsamer Modus für alle drei Editoren bräuchte
 * einen Typparameter und wäre schwerer zu lesen.
 *
 * Der Screen wählt mit when die Darstellung. allows legt fest, welche
 * Intents in einem Zustand gelten. Die Regel steht damit beim Zustand. Ein
 * Unit-Test prüft sie ohne ViewModel.
 *
 * RetryLoad gilt nur bei Failed. Bei NotFound hilft ein neuer Versuch
 * nicht.
 *
 * Fahrer- und Autoliste laden unabhängig vom Formular. RetryPeople und
 * RetryCars gelten deshalb in jedem Modus. Ob es einen Ladefehler gibt,
 * prüft das ViewModel mit peopleLoadFailure und carsLoadFailure.
 *
 * Einen Modus für das Schließen gibt es nicht. Der Screen zeigt bis zum
 * Ende der Animation den letzten Modus. Weitere Intents sperrt das
 * ViewModel mit _isFinished.
 *
 * Lernziele
 * - Sie können den Ablauf eines Editors als Zustandsautomat beschreiben.
 * - Sie können begründen, warum hier ein sealed interface besser passt als
 *   eine Enum.
 * - Sie können begründen, warum jeder Editor einen eigenen Modus hat.
 */
