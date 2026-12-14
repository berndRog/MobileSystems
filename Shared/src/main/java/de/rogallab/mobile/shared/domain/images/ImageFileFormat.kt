package de.rogallab.mobile.shared.domain.images

/**
 * Bestimmt das Bildformat beim Speichern einer Drawable-Ressource
 * in den privaten App-Dateien.
 */
enum class ImageFileFormat(
   val extension: String,
) {
   Jpeg(".jpg"),
   Png(".png"),
   Webp(".webp"),
}
