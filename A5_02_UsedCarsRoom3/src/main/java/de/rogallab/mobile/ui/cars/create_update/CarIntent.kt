package de.rogallab.mobile.ui.cars.create_update

import android.net.Uri

sealed interface CarIntent {
   data class ManufacturerChanged(val value: String) : CarIntent
   data class ModelChanged(val value: String) : CarIntent
   data class PriceChanged(val value: String) : CarIntent
   data class SellerChanged(val personId: String?) : CarIntent

   // Die Galerie liefert nur Verweise auf fremde Bilder. Das ViewModel kopiert
   // sie in das private Verzeichnis der App.
   data class GalleryImagesSelected(val sourceUris: List<Uri>) : CarIntent

   // Die Kamera hat das Foto schon im privaten Verzeichnis gespeichert.
   data class CameraImageTaken(val imagePath: String) : CarIntent

   data class ImageRemoved(val imagePath: String) : CarIntent
   data class ImageFailed(val message: String) : CarIntent

   data object RetryLoad : CarIntent
   data object RetryPeople : CarIntent
   data object Save : CarIntent
   data object Cancel : CarIntent
}
