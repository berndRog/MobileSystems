package de.rogallab.mobile.shared.ui.images

import androidx.compose.runtime.Stable

// Von CameraPickerHandler für den aufrufenden Adapter bereitgestellte Aktionen.
@Stable
data class CameraPickerActions(
   val isBusy: Boolean,
   val takePhoto: () -> Unit,
)