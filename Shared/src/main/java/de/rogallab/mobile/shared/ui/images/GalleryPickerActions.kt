package de.rogallab.mobile.shared.ui.images

import androidx.compose.runtime.Stable

// Von GalleryPickerHandler für den aufrufenden Adapter bereitgestellte Aktionen.
@Stable
data class GalleryPickerActions(
   val selectFromGallery: () -> Unit
)
