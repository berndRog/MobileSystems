package de.rogallab.mobile.shared.domain.images

import android.net.Uri

/**
 * Beschreibt eine private Datei, die für eine Kameraaufnahme vorbereitet wurde.
 *
 * @property imagePath Absoluter Pfad für den späteren UiState
 *    oder die gespeicherte Entität.
 * @property contentUri FileProvider-URI für den vorübergehenden Zugriff
 *    durch die Kamera-App.
 */
data class CameraImageFile(
   val imagePath: String,
   val contentUri: Uri,
)
