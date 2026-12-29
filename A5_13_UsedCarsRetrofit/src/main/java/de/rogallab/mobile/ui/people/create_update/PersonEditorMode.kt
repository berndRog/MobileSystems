package de.rogallab.mobile.ui.people.create_update

sealed interface PersonEditorMode {
   data object Loading : PersonEditorMode
   data class LoadFailed(val failure: PersonLoadFailure) : PersonEditorMode
   data object Ready : PersonEditorMode
   data object Saving : PersonEditorMode
   data object ImportingImage : PersonEditorMode

   // Prüft, ob ein Intent im aktuellen Zustand erlaubt ist.
   fun allows(intent: PersonIntent): Boolean = when (intent) {
      // Abbrechen: in jedem Zustand außer beim Speichern.
      PersonIntent.Cancel -> this != Saving
      // Erneut laden: nur nach einem Lesefehler, nicht bei NotFound.
      PersonIntent.RetryLoad -> this is LoadFailed && failure is PersonLoadFailure.Failed
      // Texteingabe: auch während des Bildimports.
      is PersonIntent.FirstNameChange,
      is PersonIntent.LastNameChange,
      is PersonIntent.EmailChange,
      is PersonIntent.PhoneChange -> this == Ready || this == ImportingImage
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
 * PersonEditorMode ist ein sealed interface. Loading, Ready und Saving
 * sind data objects ohne Daten. LoadFailed ist eine data class und trägt den
 * Ladefehler. Einen Zustand LoadFailed ohne Meldung gibt es deshalb nicht.
 * Eine einfache Enum könnte den Fehler nicht tragen.
 * Jeder Editor hat einen eigenen Modus. Hier trägt LoadFailed einen
 * PersonLoadFailure. Ein gemeinsamer Modus für alle drei Editoren bräuchte
 * einen Typparameter und wäre schwerer zu lesen.
 *
 * Der Screen wählt mit when die Darstellung. allows legt fest, welche
 * Intents in einem Zustand gelten. Die Regel steht damit beim Zustand. Ein
 * Unit-Test prüft sie ohne ViewModel.
 *
 * RetryLoad gilt nur bei Failed. Bei NotFound hilft ein neuer Versuch
 * nicht.
 *
 * Einen Modus für das Schließen gibt es nicht. Der Screen zeigt bis zum
 * Ende der Animation den letzten Modus. Weitere Intents sperrt das
 * ViewModel mit _isFinished.
 *
 * Beim Bildimport darf der Nutzer weiter tippen, aber nicht speichern.
 *
 * Lernziele
 * - Sie können den Ablauf eines Editors als Zustandsautomat beschreiben.
 * - Sie können begründen, warum hier ein sealed interface besser passt als
 *   eine Enum.
 * - Sie können begründen, warum jeder Editor einen eigenen Modus hat.
 */
