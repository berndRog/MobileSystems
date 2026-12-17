package de.rogallab.mobile.domain.usecases

// Jeder Wert ohne http:// oder https:// gilt als lokaler Pfad. Ob die Datei
// existiert, prüft erst der Upload.
internal fun String?.isLocalImagePath(): Boolean =
   !isNullOrBlank() &&
      !startsWith("http://", ignoreCase = true) &&
      !startsWith("https://", ignoreCase = true)

/*
 * Didaktik
 * Das Formular kennt nur einen Bildpfad. Er bezeichnet eine neue lokale Datei
 * oder ein Bild auf dem Server. Diese Funktion unterscheidet beide Fälle an
 * einer einzigen Stelle. Nur lokale Dateien müssen hochgeladen werden.
 *
 * Lernziele
 * - Sie können eine Regel mit mehreren Aufrufern an einer Stelle ausdrücken.
 */
