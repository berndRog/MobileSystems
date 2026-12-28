package de.rogallab.mobile.ui.people.create_detail

sealed interface PersonEditorMode {
   data object Loading : PersonEditorMode
   data class LoadFailed(val failure: PersonLoadFailure) : PersonEditorMode
   data object Ready : PersonEditorMode
   data object Saving : PersonEditorMode
   data object ImportingImage : PersonEditorMode

   // Welche Intents in diesem Zustand gelten.
   fun allows(intent: PersonIntent): Boolean = when (intent) {
      PersonIntent.Cancel -> this != Saving
      PersonIntent.RetryLoad -> this is LoadFailed && failure is PersonLoadFailure.Failed
      is PersonIntent.FirstNameChange,
      is PersonIntent.LastNameChange,
      is PersonIntent.EmailChange,
      is PersonIntent.PhoneChange -> this == Ready || this == ImportingImage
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
 * PersonEditorMode ist ein sealed interface. Loading, Ready, Saving und
 * ImportingImage sind data objects. LoadFailed ist eine data class und
 * trägt den Ladefehler. LoadFailed gibt es deshalb nur mit einer Meldung.
 * Jeder Editor hat einen eigenen Modus mit seinem eigenen Fehlertyp.
 *
 * Der Screen wählt mit when die Darstellung. allows legt fest, welche
 * Intents in einem Zustand gelten. Die Regel steht damit beim Zustand. Ein
 * Unit-Test prüft sie ohne ViewModel.
 *
 * RetryLoad gilt nur bei Failed. Bei NotFound hilft ein neuer Versuch
 * nicht.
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
