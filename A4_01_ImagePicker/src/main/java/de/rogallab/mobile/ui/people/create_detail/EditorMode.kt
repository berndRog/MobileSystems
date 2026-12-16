package de.rogallab.mobile.ui.people.create_detail

enum class EditorMode {
   Loading,
   LoadFailed,
   Ready,
   ImportingImage,
   Saving,
}

/*
 * Didaktik
 * Ein Editor durchläuft wenige, klar getrennte Zustände. Früher beschrieben
 * mehrere Flags wie isLoading und isSaving diesen Ablauf. Flags erlauben aber
 * auch sinnlose Kombinationen. Der Editor könnte dann gleichzeitig laden und
 * speichern.
 *
 * Eine Enum hat immer genau einen Wert. Unzulässige Kombinationen gibt es
 * dadurch nicht mehr. Der Modus bestimmt die Darstellung im Screen und die
 * erlaubten Intents im ViewModel.
 *
 * Einen Modus für das Schließen gibt es nicht. Der Screen zeigt bis zum Ende
 * der Animation den letzten Modus. Weitere Intents sperrt das ViewModel mit
 * isFinished.
 *
 * Lernziele
 * - Sie können den Ablauf eines Editors als Zustandsautomat beschreiben.
 * - Sie können begründen, warum eine Enum besser passt als mehrere Flags.
 */
