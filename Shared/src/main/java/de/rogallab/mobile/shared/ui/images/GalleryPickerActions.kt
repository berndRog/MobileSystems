package de.rogallab.mobile.shared.ui.images

import androidx.compose.runtime.Stable

// Über diese Aktion kann der Adapter den Photo Picker öffnen.
@Stable
data class GalleryPickerActions(
   val selectFromGallery: () -> Unit
)
