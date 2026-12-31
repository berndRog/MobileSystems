package de.rogallab.mobile.shared.ui.images

import androidx.compose.runtime.Stable

// Videoauswahl als Callback; kapselt den Launcher
@Stable
data class VideoPickerActions(
   val selectVideo: () -> Unit,
)