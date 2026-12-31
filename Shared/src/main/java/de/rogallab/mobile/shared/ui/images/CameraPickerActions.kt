package de.rogallab.mobile.shared.ui.images

import androidx.compose.runtime.Stable

// Aktionen und Busy-Zustand vom CameraPickerHandler
@Stable
data class CameraPickerActions(
   val isBusy: Boolean,
   val takePhoto: () -> Unit,
)