package de.rogallab.mobile.ui.cars.input_detail

sealed interface CarEditorMode {
   data object Loading : CarEditorMode
   data class LoadFailed(val failure: CarLoadFailure) : CarEditorMode
   data object Ready : CarEditorMode
   data object Saving : CarEditorMode
   data object ImportingImage : CarEditorMode

   // Welche Intents in diesem Zustand gelten.
   fun allows(intent: CarIntent): Boolean = when (intent) {
      CarIntent.Cancel -> this != Saving
      CarIntent.RetryLoad -> this is LoadFailed && failure is CarLoadFailure.Failed
      CarIntent.RetryPeople -> true
      is CarIntent.ManufacturerChanged,
      is CarIntent.ModelChanged,
      is CarIntent.PriceChanged,
      is CarIntent.SellerChanged -> this == Ready || this == ImportingImage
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
 * CarEditorMode ist ein sealed interface. Loading, Ready, Saving und
 * ImportingImage sind data objects. LoadFailed ist eine data class und
 * trägt den Ladefehler. LoadFailed gibt es deshalb nur mit einer Meldung.
 * Jeder Editor hat einen eigenen Modus mit seinem eigenen Fehlertyp.
 *
 * Der Screen wählt mit when die Darstellung. allows legt fest, welche
 * Intents in einem Zustand gelten. Die Regel steht damit beim Zustand. Ein
 * Unit-Test prüft sie ohne ViewModel.
 *
 * RetryLoad gilt nur bei Failed. Bei NotFound hilft ein neuer Versuch
 * nicht. Das ViewModel prüft Ladefehler der Auswahllisten separat.
 *
 * Beim Bildimport darf der Nutzer weiter tippen, aber nicht speichern.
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
