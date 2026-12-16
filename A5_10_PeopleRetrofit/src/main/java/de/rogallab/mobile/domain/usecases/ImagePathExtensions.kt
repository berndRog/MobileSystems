package de.rogallab.mobile.domain.usecases

// Jeder nicht leere Wert ohne HTTP(S)-Präfix gilt hier als lokaler Pfad.
// Die Klassifikation prüft weder die Existenz noch die Herkunft der Datei.
internal fun String?.isLocalImagePath(): Boolean =
   !isNullOrBlank() &&
      !startsWith("http://", ignoreCase = true) &&
      !startsWith("https://", ignoreCase = true)

/*
 * Didaktik und Lernziele
 *
 * - Das Prädikat ist die einzige Stelle, die einen lokalen Pfad von einer
 *   URL des Servers unterscheidet. PersonUcSave lädt nur lokale Dateien hoch.
 *
 * - HTTP(S)-URLs bezeichnen Ressourcen der PeopleApi; alle anderen nicht
 *   leeren Werte werden in diesem Beispiel als lokale App-Dateipfade behandelt.
 *
 * Lernziele:
 *
 * - Wiederholte fachliche Regeln an einer Stelle ausdrücken.
 * - Client-Dateien und Serverressourcen anhand ihrer Referenz unterscheiden.
 */
