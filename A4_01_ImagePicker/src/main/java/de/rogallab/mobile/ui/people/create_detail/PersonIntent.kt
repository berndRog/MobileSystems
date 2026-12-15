package de.rogallab.mobile.ui.people.create_detail

import android.net.Uri

/**
 * Beschreibt Benutzereingaben und Picker-Ergebnisse für den Editor.
 * Textänderungen enthalten Rohwerte. Bei Save normalisiert und validiert
 * das ViewModel. Verspätete Kameraergebnisse können am Guard
 * des ViewModels abgewiesen werden.
 */
sealed interface PersonIntent {
   data class FirstNameChange(val firstName: String) : PersonIntent
   data class LastNameChange(val lastName: String) : PersonIntent
   data class EmailChange(val email: String) : PersonIntent
   data class PhoneChange(val phone: String) : PersonIntent

   data class GalleryImageSelected(val sourceUri: Uri) : PersonIntent
   data class CameraImageTaken(val imagePath: String) : PersonIntent
   data class RemoveImage(val imagePath: String?) : PersonIntent

   data class ImageFailed(val message: String) : PersonIntent

   // Wiederholt einen fehlgeschlagenen Einzelabruf im bestehenden Editor.
   data object RetryLoad : PersonIntent
   data object Save : PersonIntent
   data object Cancel : PersonIntent
}
