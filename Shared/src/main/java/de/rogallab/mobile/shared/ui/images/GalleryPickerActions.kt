package de.rogallab.mobile.shared.ui.images

import androidx.compose.runtime.Stable

// öffnet den Photo Picker
@Stable
data class GalleryPickerActions(
   val selectFromGallery: () -> Unit
)
