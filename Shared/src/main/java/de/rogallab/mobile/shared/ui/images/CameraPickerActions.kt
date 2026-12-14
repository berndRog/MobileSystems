package de.rogallab.mobile.shared.ui.images

import androidx.compose.runtime.Stable

// Diese Aktionen und den aktuellen Busy-Zustand erhält der Adapter
// vom CameraPickerHandler.
@Stable
data class CameraPickerActions(
   val isBusy: Boolean,
   val takePhoto: () -> Unit,
)