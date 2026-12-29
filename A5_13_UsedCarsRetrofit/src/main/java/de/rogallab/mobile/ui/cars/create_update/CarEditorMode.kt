package de.rogallab.mobile.ui.cars.create_update

sealed interface CarEditorMode {
   data object Loading : CarEditorMode
   data class LoadFailed(val failure: CarLoadFailure) : CarEditorMode
   data object Ready : CarEditorMode
   data object Saving : CarEditorMode
   data object ImportingImage : CarEditorMode

   // Prüft, ob ein Intent im aktuellen Zustand erlaubt ist.
   fun allows(intent: CarIntent): Boolean = when (intent) {
      // Abbrechen: in jedem Zustand außer beim Speichern.
      CarIntent.Cancel -> this != Saving
      // Erneut laden: nur nach einem Lesefehler, nicht bei NotFound.
      CarIntent.RetryLoad -> this is LoadFailed && failure is CarLoadFailure.Failed
      // Die Verkäuferliste lädt unabhängig vom Modus. Ob es einen Fehler
      // gibt, prüft das ViewModel.
      CarIntent.RetryPeople -> true
      // Eingaben: auch während des Bildimports.
      is CarIntent.ManufacturerChanged,
      is CarIntent.ModelChanged,
      is CarIntent.PriceChanged,
      is CarIntent.SellerChanged -> this == Ready || this == ImportingImage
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
 * CarEditorMode ist ein sealed interface. Loading, Ready, Saving und
 * ImportingImage sind data objects. LoadFailed ist eine data class und
 * trägt den Ladefehler. LoadFailed gibt es deshalb nur mit einer Meldung.
 * Jeder Editor hat einen eigenen Modus. Hier trägt LoadFailed einen
 * CarLoadFailure. Ein gemeinsamer Modus für alle drei Editoren bräuchte
 * einen Typparameter und wäre schwerer zu lesen.
 *
 * Der Screen wählt mit when die Darstellung. allows legt fest, welche
 * Intents in einem Zustand gelten. Die Regel steht damit beim Zustand. Ein
 * Unit-Test prüft sie ohne ViewModel.
 *
 * RetryLoad gilt nur bei Failed. Bei NotFound hilft ein neuer Versuch
 * nicht.
 *
 * Die Verkäuferliste lädt unabhängig vom Formular. RetryPeople gilt deshalb
 * in jedem Modus. Ob es einen Ladefehler gibt, prüft das ViewModel mit
 * peopleLoadFailure.
 *
 * Beim Bildimport darf der Nutzer weiter tippen, aber nicht speichern.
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
