package de.rogallab.mobile.ui.people.create_detail

enum class EditorMode {
   Loading,
   LoadFailed,
   Ready,
   Saving,
}

/*
 * Didaktik
 * Ein Editor durchläuft wenige, klar getrennte Zustände. Mehrere Flags wie
 * isLoading und isSaving könnten das auch beschreiben. Sie erlauben aber auch
 * sinnlose Kombinationen. Der Editor könnte dann gleichzeitig laden und
 * speichern.
 *
 * Eine Enum hat immer genau einen Wert. Unzulässige Kombinationen gibt es
 * dadurch nicht. Der Modus bestimmt die Darstellung im Screen und die erlaubten
 * Intents im ViewModel.
 *
 * Nach dem Speichern bleibt der Editor geöffnet. Er kehrt von Saving zu Ready
 * zurück.
 *
 * Lernziele
 * - Sie können den Ablauf eines Editors als Zustandsautomat beschreiben.
 * - Sie können begründen, warum eine Enum besser passt als mehrere Flags.
 */
