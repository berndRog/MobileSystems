package de.rogallab.mobile.ui.people.create_update

sealed interface EditorMode {
   data object Loading : EditorMode
   data class LoadFailed(val failure: PersonLoadFailure) : EditorMode
   data object Ready : EditorMode
   data object Saving : EditorMode

   // Prüft, ob ein Intent im aktuellen Zustand erlaubt ist.
   fun allows(intent: PersonIntent): Boolean =
      when (intent) {
         // Abbrechen: im Formular und nach einem Ladefehler.
         PersonIntent.Cancel -> this == Ready || this is LoadFailed
         // Erneut laden: nur nach einem Ladefehler.
         PersonIntent.RetryLoad -> this is LoadFailed
         // Alle übrigen Intents: nur im Zustand Ready.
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
 * EditorMode ist ein sealed interface. Loading, Ready und Saving sind data
 * objects ohne Daten. LoadFailed ist eine data class und trägt den
 * Ladefehler. Einen Zustand LoadFailed ohne Meldung gibt es deshalb nicht.
 * Eine einfache Enum könnte den Fehler nicht tragen.
 *
 * Der Screen wählt mit when die Darstellung. allows legt fest, welche
 * Intents in einem Zustand gelten. Die Regel steht damit beim Zustand. Ein
 * Unit-Test prüft sie ohne ViewModel.
 *
 * Nach dem Speichern bleibt der Editor geöffnet. Er kehrt von Saving zu
 * Ready zurück.
 *
 * Lernziele
 * - Sie können den Ablauf eines Editors als Zustandsautomat beschreiben.
 * - Sie können begründen, warum hier ein sealed interface besser passt als
 *   eine Enum.
 */
