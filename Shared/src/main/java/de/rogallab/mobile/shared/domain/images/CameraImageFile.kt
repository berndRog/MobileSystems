package de.rogallab.mobile.shared.domain.images

import android.net.Uri

/**
 * Ergebnis der Vorbereitung einer privaten Bilddatei für eine Kamera-App.
 *
 * @property imagePath Absoluter Pfad, der später in einer Entität oder im UiState gespeichert wird.
 * @property contentUri Temporäre FileProvider-Uri, die an die Kamera-App übergeben wird.
 */
data class CameraImageFile(
   val imagePath: String,
   val contentUri: Uri,
)
