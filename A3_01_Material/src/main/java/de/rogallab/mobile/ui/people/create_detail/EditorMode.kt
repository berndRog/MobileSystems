package de.rogallab.mobile.ui.people.create_detail

sealed interface EditorMode {
   data object Loading : EditorMode
   data class LoadFailed(val failure: PersonLoadFailure) : EditorMode
   data object Ready : EditorMode
   data object Saving : EditorMode

   // Welche Intents in diesem Zustand gelten.
   fun allows(intent: PersonIntent): Boolean = when (intent) {
      PersonIntent.Cancel -> this == Ready || this is LoadFailed
      PersonIntent.RetryLoad -> this is LoadFailed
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
 * Der Editor hat genau einen Modus. LoadFailed trägt den Ladefehler.
 * Der Screen verwendet den Modus für die Darstellung. Das ViewModel fragt
 * den Modus, welche Intents er erlaubt.
 *
 * Nach dem Speichern bleibt der Editor geöffnet. Er kehrt von Saving zu Ready
 * zurück.
 *
 * Lernziele
 * - Sie können den Ablauf eines Editors als Zustandsautomat beschreiben.
 * - Sie können erklären, warum LoadFailed einen Ladefehler trägt.
 */
