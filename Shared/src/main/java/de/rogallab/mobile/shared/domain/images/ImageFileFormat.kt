package de.rogallab.mobile.shared.domain.images

/**
 * Dateiformat beim Schreiben einer Drawable-Ressource in den privaten App-Speicher.
 */
enum class ImageFileFormat(
   val extension: String,
) {
   Jpeg(".jpg"),
   Png(".png"),
   Webp(".webp"),
}
