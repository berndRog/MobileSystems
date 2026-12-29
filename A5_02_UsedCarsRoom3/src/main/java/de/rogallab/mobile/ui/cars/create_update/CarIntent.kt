package de.rogallab.mobile.ui.cars.create_update

import android.net.Uri

sealed interface CarIntent {
   data class ManufacturerChange(val manufacturer: String) : CarIntent
   data class ModelChange(val model: String) : CarIntent
   data class PriceChange(val price: String) : CarIntent
   data class SellerChange(val personId: String?) : CarIntent

   // Die Galerie liefert nur Verweise auf fremde Bilder. Das ViewModel kopiert
   // sie in das private Verzeichnis der App.
   data class GalleryImagesSelected(val sourceUris: List<Uri>) : CarIntent

   // Die Kamera hat das Foto schon im privaten Verzeichnis gespeichert.
   data class CameraImageTaken(val imagePath: String) : CarIntent

   data class ImageFailed(val message: String) : CarIntent
   data class RemoveImage(val imagePath: String) : CarIntent
   data object Save : CarIntent
   data object Cancel : CarIntent
   data object RetryLoad : CarIntent
   data object RetryPeople : CarIntent
}
