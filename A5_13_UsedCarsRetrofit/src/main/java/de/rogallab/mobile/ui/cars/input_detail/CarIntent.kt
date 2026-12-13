package de.rogallab.mobile.ui.cars.input_detail

import android.net.Uri

sealed interface CarIntent {
   data class ManufacturerChanged(val value: String) : CarIntent
   data class ModelChanged(val value: String) : CarIntent
   data class PriceChanged(val value: String) : CarIntent
   data class SellerChanged(val personId: String?) : CarIntent

   // GalleryPickerHandlerMultiple liefert Content-URIs. Das ViewModel kopiert sie
   // über den gemeinsamen IImageFileStorage-Dienst in den privaten App-Speicher.
   data class GalleryImagesSelected(val sourceUris: List<Uri>) : CarIntent

   // CameraPickerHandler liefert bereits einen bestätigten privaten Bildpfad.
   data class CameraImageTaken(val imagePath: String) : CarIntent

   data class ImageRemoved(val imagePath: String) : CarIntent
   data class ImageFailed(val message: String) : CarIntent

   data object RetryLoad : CarIntent
   data object RetryPeople : CarIntent
   data object Save : CarIntent
   data object Cancel : CarIntent
}
