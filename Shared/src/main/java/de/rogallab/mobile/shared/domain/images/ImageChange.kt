package de.rogallab.mobile.shared.domain.images

/**
 * Ergebnis einer Änderung der Bildauswahl. [failedImports] zählt die beim
 * Galerieimport fehlgeschlagenen Kopiervorgänge.
 */
data class ImageChange(
   // null bedeutet, dass die Auswahl gleich bleibt. Eine leere Liste leert sie.
   val paths: List<String>? = null,
   val failedImports: Int = 0,
)
